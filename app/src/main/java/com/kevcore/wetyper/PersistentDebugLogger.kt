package com.kevcore.wetyper

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.MediaStore
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.regex.Pattern
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.min

/**
 * Best-effort persistent hook diagnostics for Android 31+.
 *
 * The logger is intentionally fail-closed: callers only enqueue sanitized text into a bounded
 * in-memory queue and all storage errors disable the current writer without throwing back into
 * Xposed hook paths.
 */
object PersistentDebugLogger {
    internal const val RELATIVE_PATH = "Download/WeTyper"
    internal const val DISPLAY_NAME_PREFIX = "wetyper-debug-"
    internal const val MIME_TYPE = "text/plain"
    internal const val ARCHIVE_MIME_TYPE = "application/zip"
    internal const val ARCHIVE_PREFIX = "wetyper-debug-session-"
    private const val TEMP_ARCHIVE_PREFIX = ".wetyper-debug-pending-"
    internal const val MAX_QUEUE_SIZE = 256
    internal const val MAX_ENTRY_CHARS = 2_000
    internal const val MAX_SESSION_BYTES = 512 * 1024
    internal const val ROTATE_KEEP_BYTES = 48 * 1024
    private const val WORKER_IDLE_MS = 1_500L

    private val redactionPattern: Pattern = Pattern.compile(
        "(?i)\\b(token|password|passwd|pwd|license|activation|activated|device|deviceId|clipboard|content|secret|auth|key)\\b\\s*[:=]\\s*([^\\s,;)}\\]]+|\\\"[^\\\"]*\\\")"
    )
    private val queue = ArrayDeque<String>()
    private val lock = Object()
    private val workerRunning = AtomicBoolean(false)

    @Volatile
    private var enabled = false

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var writer: OutputStreamWriter? = null

    @Volatile
    private var writerDisplayName: String? = null

    @Volatile
    private var sessionBytes = 0

    @Volatile
    private var sessionIndex = 0

    @Volatile
    private var maxStorageMb = DebugLogRetentionPolicy.sanitizeMaxMb(64)

    @Volatile
    private var maintenanceStarted = false

    @Volatile
    private var crashHandlerInstalled = false

    @Volatile
    private var previousCrashHandler: Thread.UncaughtExceptionHandler? = null

    @JvmStatic
    fun configure(context: Context?, debugLogEnabled: Boolean, storageLimitMb: Int = 64) {
        val shouldEnable = debugLogEnabled && context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        maxStorageMb = DebugLogRetentionPolicy.sanitizeMaxMb(storageLimitMb)
        if (!shouldEnable) {
            stopAndArchive("debug-disabled")
            appContext = null
        } else {
            appContext = context.applicationContext
            enabled = true
            installUncaughtExceptionHandlerIfNeeded()
            startMaintenanceIfNeeded()
            append("INFO", "Diagnostic", "persistent debug logger configured process=${safeProcessName()} sdk=${Build.VERSION.SDK_INT} limit=${DebugLogRetentionPolicy.label(maxStorageMb)}")
        }
    }

    @JvmStatic
    fun stop() {
        stopAndArchive("logger-stop")
    }

    /** Flushes and transactionally archives the completed session before disabling the logger. */
    @JvmStatic
    fun stopAndArchive(reason: String) {
        if (appContext == null) {
            enabled = false
            synchronized(lock) {
                queue.clear()
                closeWriterLocked()
            }
            return
        }
        synchronized(lock) {
            if (enabled) {
                queue.addLast(formatLine("INFO", "Diagnostic", "persistent debug session ending reason=$reason"))
            }
            while (queue.isNotEmpty()) {
                writeLineLocked(queue.removeFirst())
            }
            closeWriterLocked()
            enabled = false
        }
        // Source logs are deleted only after the zip is closed, read back, verified and published.
        // Any failure therefore leaves the original .log files available for manual recovery.
        runCatching { archivePreviousSessionsTransactional() }
    }

    /** Best effort for managed crashes; native process death is archived on the next startup. */
    @JvmStatic
    fun archiveAfterCrash(throwable: Throwable?) {
        if (!enabled) return
        synchronized(lock) {
            queue.addLast(formatLine("ERROR", "Crash", "uncaught managed exception", throwable))
        }
        stopAndArchive("uncaught-exception")
    }

    /**
     * Flushes the current session and publishes it as a zip without disabling future logging.
     *
     * This is user initiated from the module details page and is expected to run on an I/O
     * dispatcher. Holding the logger lock keeps a new writer from being opened while the closed
     * session is being collected.
     */
    @JvmStatic
    fun archiveCurrentSession(): Boolean {
        if (appContext == null) return false
        return synchronized(lock) {
            if (enabled) {
                queue.addLast(formatLine("INFO", "Diagnostic", "manual debug archive requested"))
            }
            while (queue.isNotEmpty()) {
                writeLineLocked(queue.removeFirst())
            }
            closeWriterLocked()
            archivePreviousSessionsTransactional()
        }
    }

    /**
     * Removes raw logs, completed archives, and interrupted pending archives.
     *
     * Callers run this on an I/O dispatcher. Appends briefly wait on [lock], so clearing cannot
     * race a writer and leave a partially deleted session behind.
     */
    @JvmStatic
    fun clearStoredLogs(): Boolean {
        val context = appContext ?: return false
        val cleared = synchronized(lock) {
            queue.clear()
            closeWriterLocked()
            runCatching {
                val resolver = context.contentResolver
                val entries = buildList {
                    addAll(queryMedia(resolver, "$DISPLAY_NAME_PREFIX%", MIME_TYPE))
                    addAll(queryMedia(resolver, "$ARCHIVE_PREFIX%", ARCHIVE_MIME_TYPE))
                    addAll(queryMedia(resolver, "$TEMP_ARCHIVE_PREFIX%", ARCHIVE_MIME_TYPE))
                }.distinctBy { it.uri }
                entries.forEach { entry ->
                    check(resolver.delete(entry.uri, null, null) >= 1) {
                        "Unable to delete ${entry.name}"
                    }
                }
                sessionIndex = 0
                true
            }.getOrDefault(false)
        }
        return cleared
    }

    @JvmStatic
    fun append(level: String, message: Any?) {
        append(level, level, message, null)
    }

    @JvmStatic
    fun append(level: String, tag: String, message: Any?) {
        append(level, tag, message, null)
    }

    @JvmStatic
    fun append(level: String, tag: String, message: Any?, throwable: Throwable?) {
        if (!enabled) return
        val line = formatLine(level, tag, message, throwable)
        synchronized(lock) {
            if (!enabled) return
            if (queue.size >= MAX_QUEUE_SIZE) {
                queue.removeFirst()
            }
            queue.addLast(line)
        }
        startWorkerIfNeeded()
    }

    @JvmStatic
    fun append(level: String, message: String?, throwable: Throwable?) {
        append(level, level, message, throwable)
    }

    @JvmStatic
    fun event(
        tag: String,
        name: String,
        fields: Map<String, Any?> = emptyMap(),
        level: String = "INFO"
    ) {
        val normalizedTag = normalizeEventToken(tag, fallback = "wetyper", maxChars = 64)
        val normalizedName = normalizeEventToken(name, fallback = "event", maxChars = 80)
        val payload = buildString {
            append("event=")
            append(normalizedName)
            fields.toSortedMap().forEach { (key, value) ->
                append(' ')
                append(normalizeEventToken(key, fallback = "field", maxChars = 64))
                append('=')
                append(sanitizeAtom(value?.toString() ?: "null", 160))
            }
        }
        append(level, normalizedTag, payload)
    }

    internal fun sanitizeForTest(value: Any?): String = sanitize(value)

    internal fun formatLineForTest(level: String, tag: String, message: Any?, throwable: Throwable? = null): String =
        formatLine(level, tag, message, throwable, processName = "test.process", pid = 1234, tid = 5678)

    private fun installUncaughtExceptionHandlerIfNeeded() {
        synchronized(lock) {
            if (crashHandlerInstalled) return
            val old = Thread.getDefaultUncaughtExceptionHandler()
            previousCrashHandler = old
            val handler = Thread.UncaughtExceptionHandler { thread, throwable ->
                runCatching { archiveAfterCrash(throwable) }
                previousCrashHandler?.uncaughtException(thread, throwable) ?: run { throw throwable }
            }
            Thread.setDefaultUncaughtExceptionHandler(handler)
            crashHandlerInstalled = true
        }
    }

    private fun startMaintenanceIfNeeded() {
        synchronized(lock) {
            if (maintenanceStarted) return
            maintenanceStarted = true
        }
        Thread({
            runCatching { archivePreviousSessionsTransactional() }
            synchronized(lock) { maintenanceStarted = false }
        }, "WeTyperDebugArchive").apply {
            isDaemon = true
            start()
        }
    }

    private data class MediaLog(val uri: Uri, val name: String, val size: Long, val modified: Long)

    private fun archivePreviousSessionsTransactional(): Boolean {
        val context = appContext ?: return false
        val resolver = context.contentResolver
        val currentName = synchronized(lock) { writerDisplayName }
        val logs = queryMedia(resolver, "$DISPLAY_NAME_PREFIX%", MIME_TYPE)
            .filter { it.name.endsWith(".log") && it.name != currentName }
        if (logs.isEmpty()) {
            enforceArchiveLimit(resolver)
            return true
        }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val tempName = "$TEMP_ARCHIVE_PREFIX$stamp.zip"
        val finalName = "$ARCHIVE_PREFIX$stamp.zip"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, tempName)
            put(MediaStore.MediaColumns.MIME_TYPE, ARCHIVE_MIME_TYPE)
            put(MediaStore.MediaColumns.RELATIVE_PATH, RELATIVE_PATH)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val archiveUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        var published = false
        return try {
            resolver.openOutputStream(archiveUri, "w")?.use { output ->
                ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                    logs.forEach { log ->
                        zip.putNextEntry(ZipEntry(log.name))
                        resolver.openInputStream(log.uri)?.use { input -> BufferedInputStream(input).copyTo(zip) }
                            ?: error("Unable to read ${log.name}")
                        zip.closeEntry()
                    }
                }
            } ?: error("Unable to create archive")
            val expected = logs.map { it.name }.toSet()
            val actual = mutableSetOf<String>()
            resolver.openInputStream(archiveUri)?.use { input ->
                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        actual += entry.name
                        while (zip.read() != -1) Unit
                        zip.closeEntry()
                    }
                }
            } ?: error("Unable to verify archive")
            check(actual == expected) { "Archive entries incomplete" }
            val publish = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, finalName)
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            check(resolver.update(archiveUri, publish, null, null) == 1) { "Archive publish failed" }
            published = true
            // Cleanup is deliberately after successful close, verification, and publication.
            logs.forEach { resolver.delete(it.uri, null, null) }
            cleanupPendingArchives(resolver, except = archiveUri)
            enforceArchiveLimit(resolver)
            true
        } catch (_: Throwable) {
            if (!published) runCatching { resolver.delete(archiveUri, null, null) }
            published
        }
    }

    private fun queryMedia(resolver: ContentResolver, displayLike: String, mime: String): List<MediaLog> {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND ${MediaStore.MediaColumns.MIME_TYPE} = ?"
        val args = arrayOf("$RELATIVE_PATH%", displayLike, mime)
        return buildList {
            resolver.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, projection, selection, args, "${MediaStore.MediaColumns.DATE_MODIFIED} ASC")?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    add(MediaLog(
                        Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id.toString()),
                        cursor.getString(1).orEmpty(),
                        cursor.getLong(2),
                        cursor.getLong(3)
                    ))
                }
            }
        }
    }

    private fun cleanupPendingArchives(resolver: ContentResolver, except: Uri) {
        queryMedia(resolver, "$TEMP_ARCHIVE_PREFIX%", ARCHIVE_MIME_TYPE)
            .filter { it.uri != except }
            .forEach { resolver.delete(it.uri, null, null) }
    }

    private fun enforceArchiveLimit(resolver: ContentResolver) {
        val archives = queryMedia(resolver, "$ARCHIVE_PREFIX%", ARCHIVE_MIME_TYPE)
        val deleteNames = DebugLogRetentionPolicy.archivesToDelete(archives.map { it.name to it.size }, maxStorageMb).toSet()
        archives.filter { it.name in deleteNames }.forEach { resolver.delete(it.uri, null, null) }
    }

    private fun startWorkerIfNeeded() {
        if (!workerRunning.compareAndSet(false, true)) return
        Thread({ drainLoop() }, "WeTyperPersistentDebugLogger").apply {
            isDaemon = true
            start()
        }
    }

    private fun drainLoop() {
        try {
            while (true) {
                val item = synchronized(lock) { queue.pollFirst() }
                if (item == null) {
                    Thread.sleep(WORKER_IDLE_MS)
                    synchronized(lock) {
                        if (queue.isEmpty()) {
                            workerRunning.set(false)
                            if (queue.isEmpty() || !workerRunning.compareAndSet(false, true)) return
                        }
                    }
                    continue
                }
                writeLineBestEffort(item)
            }
        } catch (_: InterruptedException) {
            workerRunning.set(false)
        } catch (_: Throwable) {
            workerRunning.set(false)
        }
    }

    private fun writeLineBestEffort(line: String) {
        runCatching {
            synchronized(lock) {
                if (!enabled) return
                writeLineLocked(line)
            }
        }.onFailure {
            synchronized(lock) {
                closeWriterLocked()
                queue.clear()
            }
        }
    }

    private fun writeLineLocked(line: String) {
        ensureWriterLocked()
        if (writer == null) return
        val bytes = line.toByteArray(StandardCharsets.UTF_8).size + 1
        if (sessionBytes + bytes > MAX_SESSION_BYTES) {
            rotateLocked()
            ensureWriterLocked()
        }
        writer?.let {
            it.write(line)
            it.write('\n'.code)
            it.flush()
            sessionBytes += bytes
        }
    }

    private fun ensureWriterLocked() {
        if (writer != null) return
        val context = appContext ?: return
        val resolver = context.contentResolver ?: return
        val displayName = sessionDisplayName()
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, MIME_TYPE)
            put(MediaStore.MediaColumns.RELATIVE_PATH, RELATIVE_PATH)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
        writer = OutputStreamWriter(resolver.openOutputStream(uri, "w"), StandardCharsets.UTF_8)
        writerDisplayName = displayName
        sessionBytes = 0
        writeHeaderLocked(resolver, uri)
    }

    private fun writeHeaderLocked(@Suppress("UNUSED_PARAMETER") resolver: ContentResolver, @Suppress("UNUSED_PARAMETER") uri: Uri) {
        val header = "# WeTyper persistent debug log process=${safeProcessName()} pid=${Process.myPid()} sdk=${Build.VERSION.SDK_INT}"
        writer?.write(header)
        writer?.write('\n'.code)
        sessionBytes += header.toByteArray(StandardCharsets.UTF_8).size + 1
    }

    private fun rotateLocked() {
        closeWriterLocked()
        sessionIndex++
        sessionBytes = 0
        if (queue.size > MAX_QUEUE_SIZE / 2) {
            while (queue.size > MAX_QUEUE_SIZE / 2) queue.removeFirst()
        }
        val marker = formatLine("INFO", "Diagnostic", "persistent debug logger rotated keepBytes=$ROTATE_KEEP_BYTES index=$sessionIndex")
        queue.addFirst(marker)
    }

    private fun closeWriterLocked() {
        runCatching { writer?.flush() }
        runCatching { writer?.close() }
        writer = null
        writerDisplayName = null
        sessionBytes = 0
    }

    private fun formatLine(
        level: String,
        tag: String,
        message: Any?,
        throwable: Throwable? = null,
        processName: String = safeProcessName(),
        pid: Int = Process.myPid(),
        tid: Int = Process.myTid()
    ): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val safeProcessName = sanitizeAtom(processName, 80)
        val threadName = sanitizeAtom(Thread.currentThread().name, 80)
        val normalizedLevel = normalizeLevel(level)
        val normalizedTag = sanitizeAtom(tag.ifBlank { "WeTyper" }, 64)
        val text = sanitize(message)
        val stack = throwable?.let { " throwable=${sanitizeThrowable(it)}" }.orEmpty()
        return "$timestamp process=$safeProcessName pid=$pid thread=$threadName tid=$tid level=$normalizedLevel TAG=$normalizedTag message=$text$stack"
    }

    private fun normalizeLevel(level: String): String = when (level.trim().uppercase(Locale.US)) {
        "V", "VERBOSE" -> "VERBOSE"
        "D", "DEBUG", "DIAGNOSTIC" -> "DEBUG"
        "I", "INFO", "LEGACY" -> "INFO"
        "W", "WARN", "WARNING" -> "WARN"
        "E", "ERROR", "CRASH" -> "ERROR"
        else -> "INFO"
    }

    private fun sanitizeAtom(value: String, maxChars: Int): String =
        sanitize(value).replace(' ', '_').take(maxChars)

    private fun normalizeEventToken(value: String, fallback: String, maxChars: Int): String =
        value.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { fallback }
            .take(maxChars)

    private fun sanitizeThrowable(throwable: Throwable): String {
        val writer = StringWriter()
        throwable.printStackTrace(PrintWriter(writer))
        return sanitize(writer.toString(), truncate = false)
    }

    private fun sanitize(value: Any?, truncate: Boolean = true): String {
        var text = when (value) {
            null -> "null"
            is Throwable -> "${value.javaClass.name}: ${value.message ?: ""}"
            else -> value.toString()
        }
        text = text.replace("\r\n", "\\n").replace('\n'.toString(), "\\n").replace('\r'.toString(), "\\n")
        text = redactionPattern.matcher(text).replaceAll("$1=<redacted>")
        text = text.replace(Regex("(?i)(clipboard|content)[A-Za-z0-9_ .:-]{0,24}([=:\"])[^,;)}\\]]+"), "$1$2<redacted>")
        if (truncate && text.length > MAX_ENTRY_CHARS) {
            text = text.substring(0, min(text.length, MAX_ENTRY_CHARS)) + "…<truncated>"
        }
        return text
    }

    private fun sessionDisplayName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val process = safeProcessName().replace(Regex("[^A-Za-z0-9._-]"), "_").take(48)
        return "$DISPLAY_NAME_PREFIX$stamp-p${Process.myPid()}-$process-$sessionIndex.log"
    }

    private fun safeProcessName(): String = runCatching {
        if (Build.VERSION.SDK_INT >= 28) android.app.Application.getProcessName() else "pid-${Process.myPid()}"
    }.getOrDefault("pid-${Process.myPid()}")
}
