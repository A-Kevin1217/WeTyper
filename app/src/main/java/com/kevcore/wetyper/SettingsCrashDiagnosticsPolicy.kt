package com.kevcore.wetyper

import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern
import kotlin.math.max
import kotlin.math.min

internal object SettingsCrashDiagnosticsPolicy {
    const val REPORT_FILE_NAME = "settings-crash-last.log"
    const val TEMP_FILE_NAME = "settings-crash-last.tmp"
    const val MAX_REPORT_BYTES = 96 * 1024
    const val MAX_EVENT_COUNT = 32
    const val MAX_FIELD_CHARS = 320
    const val MAX_PERFORMANCE_EVENT_COUNT = 24
    const val MAX_EVENT_BYTES = 512
    const val MIN_DUPLICATE_EVENT_INTERVAL_MS = 2_000L
    const val SLOW_FRAME_MS = 48L
    const val JANK_FRAME_MS = 96L
    const val MAIN_STALL_MS = 700L
    const val SLOW_LIFECYCLE_STAGE_MS = 300L

    private val sensitivePattern: Pattern = Pattern.compile(
        "(?i)(https?://\\S+|/[A-Za-z0-9._~:@%+-]+(?:/[A-Za-z0-9._~:@%+-]+)+|\\b(?:token|password|passwd|pwd|secret|credential|auth|license|clipboard|content|url|path)\\b\\s*[:=]\\s*(?:\\\"[^\\\"]*\\\"|[^\\s,;)}\\]]+))"
    )

    data class MaterialState(
        val lifecycleStage: String,
        val page: String,
        val attemptActive: Boolean,
        val attemptStage: String,
        val attemptReason: String?,
        val recoveredByCircuitBreaker: Boolean,
        val recoveredReason: String?,
        val paletteKind: String,
        val backgroundPresent: Boolean,
        val cardGlassEnabled: Boolean,
        val cardSolidOpacity: Int,
        val bottomBarEffect: Int,
        val renderQuality: Int,
        val recentEvents: List<String>,
        val performance: PerformanceState = PerformanceState()
    )

    data class PerformanceState(
        val startupUptimeMs: Long = 0L,
        val slowLifecycleStages: Int = 0,
        val slowFrames: Int = 0,
        val jankFrames: Int = 0,
        val mainThreadStalls: Int = 0,
        val memoryPressureEvents: Int = 0,
        val duplicateMaterialInitializations: Int = 0,
        val materialRetryEvents: Int = 0,
        val droppedEvents: Int = 0,
        val recentPerformanceEvents: List<String> = emptyList()
    )

    data class PerformanceDecision(
        val accepted: Boolean,
        val key: String,
        val sanitizedEvent: String,
        val droppedDuplicate: Boolean = false,
        val droppedOversize: Boolean = false
    )

    data class AppInfo(val packageName: String, val versionCode: Long, val versionName: String)

    data class CrashReportInput(
        val timestampMillis: Long,
        val appInfo: AppInfo,
        val processName: String,
        val pid: Int,
        val threadName: String,
        val throwable: Throwable,
        val materialState: MaterialState
    )

    data class RenderedReport(val text: String, val truncated: Boolean)

    data class StartupSummary(val found: Boolean, val timestamp: String = "", val exceptionClass: String = "", val circuitBreaker: String = "")

    class EventRing(
        private val capacity: Int = MAX_EVENT_COUNT,
        private val minDuplicateIntervalMs: Long = 0L,
        private val maxEventBytes: Int = MAX_EVENT_BYTES
    ) {
        private val events = ArrayDeque<String>()
        private val lastAcceptedByKey = mutableMapOf<String, Long>()
        @get:Synchronized var droppedEvents: Int = 0
            private set

        @Synchronized fun add(event: String) {
            add(event, nowMillis = 0L)
        }

        @Synchronized fun add(event: String, nowMillis: Long) {
            val decision = decideEvent(event, nowMillis, lastAcceptedByKey[eventKey(event)], minDuplicateIntervalMs, maxEventBytes)
            if (!decision.accepted) {
                droppedEvents++
                return
            }
            lastAcceptedByKey[decision.key] = nowMillis
            if (events.size >= capacity) events.removeFirst()
            events.addLast(decision.sanitizedEvent)
        }

        @Synchronized fun snapshot(): List<String> = events.toList()
    }

    fun decideEvent(
        rawEvent: String,
        nowMillis: Long,
        lastAcceptedMillis: Long?,
        minDuplicateIntervalMs: Long = MIN_DUPLICATE_EVENT_INTERVAL_MS,
        maxEventBytes: Int = MAX_EVENT_BYTES
    ): PerformanceDecision {
        val key = eventKey(rawEvent)
        val sanitized = sanitize(rawEvent).byteLimited(maxEventBytes)
        if (rawEvent.toByteArray(Charsets.UTF_8).size > maxEventBytes * 8) {
            return PerformanceDecision(false, key, sanitized, droppedOversize = true)
        }
        val duplicateTooSoon = lastAcceptedMillis != null && minDuplicateIntervalMs > 0 &&
            nowMillis - lastAcceptedMillis < minDuplicateIntervalMs
        return if (duplicateTooSoon) {
            PerformanceDecision(false, key, sanitized, droppedDuplicate = true)
        } else {
            PerformanceDecision(true, key, sanitized)
        }
    }

    fun lifecycleEvent(stage: String, durationMs: Long, sinceStartupMs: Long): String? {
        val safeStage = stage.take(64)
        return if (durationMs >= SLOW_LIFECYCLE_STAGE_MS) {
            "perf.lifecycle_slow stage=$safeStage durationMs=${durationMs.coerceAtLeast(0)} sinceStartupMs=${sinceStartupMs.coerceAtLeast(0)}"
        } else null
    }

    fun frameEvent(frameDeltaMs: Long, slowFrameCount: Int, jankFrameCount: Int): String? = when {
        frameDeltaMs >= JANK_FRAME_MS -> "perf.frame_jank deltaMs=${frameDeltaMs.coerceAtLeast(0)} slowFrames=$slowFrameCount jankFrames=$jankFrameCount"
        frameDeltaMs >= SLOW_FRAME_MS -> "perf.frame_slow deltaMs=${frameDeltaMs.coerceAtLeast(0)} slowFrames=$slowFrameCount jankFrames=$jankFrameCount"
        else -> null
    }

    fun mainThreadStallEvent(delayMs: Long, stallCount: Int): String? =
        if (delayMs >= MAIN_STALL_MS) "perf.main_stall delayMs=${delayMs.coerceAtLeast(0)} stalls=$stallCount" else null

    fun memoryPressureEvent(level: Int, count: Int): String =
        "perf.memory_pressure level=${level.coerceIn(0, 100)} count=${count.coerceAtLeast(0)}"

    fun materialRetryEvent(stage: String, retryCount: Int): String =
        "perf.material_retry stage=${stage.take(64)} retries=${retryCount.coerceAtLeast(0)}"

    fun duplicateMaterialEvent(effect: Int, count: Int): String =
        "perf.material_duplicate_init effect=${SettingsSurfaceMaterialPolicy.sanitize(effect)} duplicates=${count.coerceAtLeast(0)}"

    fun render(input: CrashReportInput): RenderedReport {
        val out = StringBuilder()
        line(out, "timestamp", formatTimestamp(input.timestampMillis))
        line(out, "app", "${input.appInfo.packageName} versionCode=${input.appInfo.versionCode} versionName=${input.appInfo.versionName}")
        line(out, "process", "${input.processName} pid=${input.pid}")
        line(out, "thread", input.threadName)
        line(out, "exception", "${input.throwable.javaClass.name}: ${input.throwable.message.orEmpty()}")
        appendThrowable(out, input.throwable)
        val state = input.materialState
        line(out, "lifecycle", "stage=${state.lifecycleStage} page=${state.page}")
        line(out, "materialAttempt", "active=${state.attemptActive} stage=${state.attemptStage} reason=${state.attemptReason.orEmpty()}")
        line(out, "circuitBreaker", "recovered=${state.recoveredByCircuitBreaker} reason=${state.recoveredReason.orEmpty()}")
        line(out, "palette", state.paletteKind)
        line(out, "background", "present=${state.backgroundPresent}")
        line(out, "card", "glass=${state.cardGlassEnabled} solidOpacity=${state.cardSolidOpacity.coerceIn(32, 255)}")
        line(out, "bottomBar", "effect=${SettingsSurfaceMaterialPolicy.sanitize(state.bottomBarEffect)}")
        line(out, "renderQuality", state.renderQuality.coerceIn(0, 2).toString())
        val perf = state.performance
        line(out, "performance", "startupUptimeMs=${perf.startupUptimeMs.coerceAtLeast(0)} slowLifecycleStages=${perf.slowLifecycleStages.coerceAtLeast(0)} slowFrames=${perf.slowFrames.coerceAtLeast(0)} jankFrames=${perf.jankFrames.coerceAtLeast(0)} mainThreadStalls=${perf.mainThreadStalls.coerceAtLeast(0)} memoryPressureEvents=${perf.memoryPressureEvents.coerceAtLeast(0)} duplicateMaterialInitializations=${perf.duplicateMaterialInitializations.coerceAtLeast(0)} materialRetryEvents=${perf.materialRetryEvents.coerceAtLeast(0)} droppedEvents=${perf.droppedEvents.coerceAtLeast(0)}")
        out.append("recentPerformanceEvents:\n")
        perf.recentPerformanceEvents.takeLast(MAX_PERFORMANCE_EVENT_COUNT).forEachIndexed { index, event ->
            out.append("  ").append(index).append(". ").append(sanitize(event).byteLimited(MAX_EVENT_BYTES)).append('\n')
        }
        out.append("recentMaterialEvents:\n")
        state.recentEvents.takeLast(MAX_EVENT_COUNT).forEachIndexed { index, event ->
            out.append("  ").append(index).append(". ").append(sanitize(event)).append('\n')
        }
        var text = sanitize(out.toString())
        var truncated = false
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_REPORT_BYTES) {
            truncated = true
            val keep = max(0, MAX_REPORT_BYTES - 64)
            text = String(bytes.copyOfRange(0, min(bytes.size, keep)), Charsets.UTF_8) + "\n<truncated>\n"
        }
        return RenderedReport(text, truncated)
    }

    fun summarize(report: String): StartupSummary {
        if (report.isBlank()) return StartupSummary(found = false)
        fun value(prefix: String) = report.lineSequence().firstOrNull { it.startsWith("$prefix=") }?.substringAfter('=')?.take(MAX_FIELD_CHARS).orEmpty()
        val exceptionClass = value("exception").substringBefore(':').trim()
        val circuit = value("circuitBreaker")
        return StartupSummary(
            found = true,
            timestamp = value("timestamp"),
            exceptionClass = exceptionClass,
            circuitBreaker = circuit
        )
    }

    fun sanitizeForTest(value: String): String = sanitize(value)

    private fun appendThrowable(out: StringBuilder, throwable: Throwable) {
        var current: Throwable? = throwable
        var depth = 0
        while (current != null && depth < 16) {
            line(out, "cause[$depth]", "${current.javaClass.name}: ${current.message.orEmpty()}")
            current.suppressed.forEachIndexed { index, suppressed ->
                line(out, "suppressed[$depth.$index]", "${suppressed.javaClass.name}: ${suppressed.message.orEmpty()}")
                out.append(stackTrace(suppressed))
            }
            out.append(stackTrace(current))
            current = current.cause
            depth++
        }
    }

    private fun stackTrace(throwable: Throwable): String = StringWriter().also { sw ->
        throwable.printStackTrace(PrintWriter(sw))
    }.toString()

    private fun line(out: StringBuilder, key: String, value: String) {
        out.append(key).append('=').append(sanitize(value)).append('\n')
    }

    private fun sanitize(value: String): String {
        var text = value.replace('\u0000', ' ').replace('\r', '\n')
        text = sensitivePattern.matcher(text).replaceAll("<redacted>")
        text = text.lineSequence().joinToString("\n") { line ->
            if (line.length > MAX_FIELD_CHARS && !line.trimStart().startsWith("at ")) {
                line.take(MAX_FIELD_CHARS) + "…<truncated>"
            } else {
                line
            }
        }
        return text
    }

    private fun eventKey(event: String): String = sanitize(event)
        .replace(Regex("\\d+"), "#")
        .take(96)

    private fun String.byteLimited(maxBytes: Int): String {
        val bytes = toByteArray(Charsets.UTF_8)
        if (bytes.size <= maxBytes) return this
        return String(bytes.copyOfRange(0, max(0, maxBytes - 32)), Charsets.UTF_8) + "…<truncated>"
    }

    private fun formatTimestamp(timestampMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date(timestampMillis))
}
