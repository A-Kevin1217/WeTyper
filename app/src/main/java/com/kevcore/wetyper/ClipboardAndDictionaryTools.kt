package com.kevcore.wetyper

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import com.topjohnwu.superuser.Shell
import rikka.shizuku.Shizuku
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

internal data class ClipboardExportEntry(val content: String, val time: Long, val type: String, val source: String)

internal object ClipboardPrivacyExport {
    const val SOURCE = "Android 当前主剪贴板（不是微信输入法完整历史）"

    private fun diagnosticSource(source: String): String =
        WeTyperExperimentalFeatures.forSource(source)?.let { "${it.title} [${it.label}]" } ?: source

    private fun diagnosticStatus(status: String, source: String): String {
        val message = status.ifBlank { "未读取到可导出的剪贴板历史" }
        return WeTyperExperimentalFeatures.forSource(source)?.status(message) ?: message
    }

    fun readCurrent(context: Context): List<ClipboardExportEntry> {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return emptyList()
        val clip = runCatching { manager.primaryClip }.getOrNull() ?: return emptyList()
        val description = clip.description
        val type = when {
            description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) -> "text/html"
            description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) -> "text/plain"
            description.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST) -> "text/uri-list"
            else -> description.getMimeType(0).orEmpty().ifBlank { "unknown" }
        }
        val now = System.currentTimeMillis()
        return (0 until clip.itemCount).mapNotNull { index ->
            val item = clip.getItemAt(index)
            val content = contentFromItem(context, item)
            content?.let { ClipboardExportEntry(it, now, type, SOURCE) }
        }
    }

    private fun contentFromItem(context: Context, item: ClipData.Item): String? =
        listOf(
            item.text?.toString(),
            item.htmlText,
            runCatching { item.coerceToText(context)?.toString() }.getOrNull(),
            item.uri?.toString(),
            item.intent?.toUri(0)
        ).firstOrNull { !it.isNullOrEmpty() }

    fun toText(entries: List<ClipboardExportEntry>): String = buildString {
        entries.firstOrNull()?.source?.let(WeTyperExperimentalFeatures::forSource)?.let { feature ->
            append("===== ").append(feature.title).append(" [").append(feature.label).append("] =====\n")
        }
        entries.forEachIndexed { index, entry ->
            if (index > 0 || startsWith("=====")) append("\n")
            append("===== ").append(formatTime(entry.time)).append(" · ").append(entry.type).append(" =====\n")
            append(entry.content)
        }
        if (entries.isNotEmpty()) append('\n')
    }

    fun emptyDiagnosticText(status: String, source: String): String = buildString {
        append("===== WeTyper clipboard export diagnostic =====\n")
        append("Source: ").append(diagnosticSource(source)).append('\n')
        append("Status: ").append(diagnosticStatus(status, source)).append('\n')
        append("Count: 0\n")
        append("Generated: ").append(formatTime(System.currentTimeMillis())).append('\n')
        append("Note: 这个文件用于确认二级导出菜单和手动保存位置流程可用；不包含剪贴板正文。\n")
    }

    fun toJson(entries: List<ClipboardExportEntry>): String {
        val source = entries.firstOrNull()?.source ?: SOURCE
        val feature = WeTyperExperimentalFeatures.forSource(source)
        return JSONObject()
        .put("schema", 1)
        .put("source", source)
        .put("experimental", feature?.experimental ?: false)
        .put("featureLabel", feature?.label ?: "")
        .put("count", entries.size)
        .put("items", JSONArray().apply { entries.forEach { put(JSONObject().put("content", it.content).put("time", it.time).put("type", it.type).put("source", it.source)) } })
        .toString(2)
    }

    fun emptyDiagnosticJson(status: String, source: String): String = JSONObject()
        .put("schema", 1)
        .put("source", source)
        .put("experimental", WeTyperExperimentalFeatures.forSource(source)?.experimental ?: false)
        .put("featureLabel", WeTyperExperimentalFeatures.forSource(source)?.label ?: "")
        .put("count", 0)
        .put("status", diagnosticStatus(status, source))
        .put("generated", System.currentTimeMillis())
        .put("items", JSONArray())
        .put("note", "这个文件用于确认二级导出菜单和手动保存位置流程可用；不包含剪贴板正文。")
        .toString(2)

    private fun formatTime(time: Long) = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()).format(Date(time))
}

internal data class UserDictionaryDir(
    val name: String,
    val ldbFiles: List<String>,
    val basePath: String = WeTypeDictionaryPolicy.BASE
)
internal data class DictionaryManifestFile(val name: String, val size: Long, val sha256: String, val mtime: Long, val mode: String, val uid: Int, val gid: Int)

internal object WeTypeDictionaryPolicy {
    val EXPERIMENTAL: ExperimentalFeatureMetadata = WeTyperExperimentalFeatures.RootDictionaryTools
    const val PACKAGE = "com.tencent.wetype"
    const val MAX_READABLE_EXPORT_FILE_BYTES = 32L * 1024L * 1024L
    const val MAX_RAW_BACKUP_FILE_BYTES = 64L * 1024L * 1024L
    const val MAX_RAW_BACKUP_TOTAL_BYTES = 256L * 1024L * 1024L
    const val DATA_DATA_WXIME_ROOT = "/data/data/com.tencent.wetype/MicroMsg/wxime"
    const val DATA_USER_0_WXIME_ROOT = "/data/user/0/com.tencent.wetype/MicroMsg/wxime"
    const val DATA_DATA_USERDICT_ROOT = "$DATA_DATA_WXIME_ROOT/common/userdict"
    const val DATA_USER_0_USERDICT_ROOT = "$DATA_USER_0_WXIME_ROOT/common/userdict"
    const val BASE = "/data/data/com.tencent.wetype/MicroMsg/wxime/common/userdict/v5"
    const val BASE_USER_0 = "/data/user/0/com.tencent.wetype/MicroMsg/wxime/common/userdict/v5"
    const val BASE_V4 = "/data/data/com.tencent.wetype/MicroMsg/wxime/common/userdict/v4"
    const val BASE_V4_USER_0 = "/data/user/0/com.tencent.wetype/MicroMsg/wxime/common/userdict/v4"
    const val BASE_LEGACY_EXTERNAL = "/sdcard/Android/data/com.tencent.wetype/files/userdict"
    const val BASE_LEGACY_EXTERNAL_CANONICAL = "/storage/emulated/0/Android/data/com.tencent.wetype/files/userdict"
    val DISCOVERY_ROOTS = listOf(DATA_DATA_WXIME_ROOT, DATA_USER_0_WXIME_ROOT)
    val BASE_CANDIDATES = listOf(
        BASE,
        BASE_USER_0,
        BASE_V4,
        BASE_V4_USER_0,
        BASE_LEGACY_EXTERNAL,
        BASE_LEGACY_EXTERNAL_CANONICAL
    )
    val KNOWN_LEGACY_RESTORE_BASES = listOf(BASE_LEGACY_EXTERNAL, BASE_LEGACY_EXTERNAL_CANONICAL)
    val numericDir = Regex("^[0-9]+$")
    val versionDir = Regex("^v[0-9]+$")
    val safeFile = Regex("^[A-Za-z0-9._-]+\\.(ldb|db|dict)$")
    private val dataDataBase = Regex(
        "^${Regex.escape(DATA_DATA_WXIME_ROOT)}/(?:common|[A-Za-z0-9_-]{1,128})/userdict/v[0-9]+$"
    )
    private val dataUser0Base = Regex(
        "^${Regex.escape(DATA_USER_0_WXIME_ROOT)}/(?:common|[A-Za-z0-9_-]{1,128})/userdict/v[0-9]+$"
    )

    fun parseDiscovery(lines: List<String>): List<UserDictionaryDir> {
        val result = linkedMapOf<Pair<String, String>, MutableList<String>>()
        lines.forEach { raw ->
            val parts = raw.trim().split('\t')
            val (base, directory, file) = when (parts.size) {
                2 -> Triple(canonicalBaseOrNull(BASE) ?: return@forEach, parts[0], parts[1])
                3 -> Triple(canonicalBaseOrNull(parts[0]) ?: return@forEach, parts[1], parts[2])
                4 -> if (parts[0] == "FILE") Triple(canonicalBaseOrNull(parts[1]) ?: return@forEach, parts[2], parts[3]) else return@forEach
                else -> return@forEach
            }
            if (!numericDir.matches(directory) || !safeFile.matches(file) || file.contains("..")) return@forEach
            result.getOrPut(base to directory) { mutableListOf() }.add(file)
        }
        return result.map { UserDictionaryDir(it.key.second, it.value.distinct().sorted(), it.key.first) }
    }

    fun parseDiscoveredBases(lines: List<String>): Set<String> = buildSet {
        lines.forEach { raw ->
            val parts = raw.trim().split('\t')
            val base = when {
                parts.size == 2 && parts[0] == "BASE" -> parts[1]
                parts.size == 4 && parts[0] == "FILE" -> parts[1]
                parts.size == 3 -> parts[0]
                parts.size == 2 -> BASE
                else -> return@forEach
            }
            canonicalBaseOrNull(base)?.let(::add)
        }
    }

    fun canonicalBaseOrNull(base: String): String? {
        val normalized = base.trim().trimEnd('/')
        if (!isSafeAbsolutePathSyntax(normalized)) return null
        if (normalized == BASE_LEGACY_EXTERNAL || normalized == BASE_LEGACY_EXTERNAL_CANONICAL) return BASE_LEGACY_EXTERNAL
        if (dataUser0Base.matches(normalized)) return normalized
        if (dataDataBase.matches(normalized)) return DATA_USER_0_WXIME_ROOT + normalized.removePrefix(DATA_DATA_WXIME_ROOT)
        return null
    }

    fun isKnownOrDiscoveredBase(base: String, discoveredBases: Set<String>): Boolean {
        val canonical = canonicalBaseOrNull(base) ?: return false
        return canonical in discoveredBases || canonical in KNOWN_LEGACY_RESTORE_BASES.mapNotNull(::canonicalBaseOrNull)
    }

    fun discoveredOrKnownRestoreBases(discoveredBases: Set<String>): Set<String> =
        (discoveredBases.mapNotNull(::canonicalBaseOrNull) + KNOWN_LEGACY_RESTORE_BASES.mapNotNull(::canonicalBaseOrNull)).toSet()

    fun sameBase(left: String, right: String): Boolean = canonicalBaseOrNull(left) == canonicalBaseOrNull(right)

    fun safePath(base: String, directory: String, file: String): String? =
        canonicalBaseOrNull(base)?.takeIf { numericDir.matches(directory) && safeFile.matches(file) && !file.contains("..") }
            ?.let { "$it/$directory/$file" }

    fun safeEntry(directory: String, file: String): String? =
        if (numericDir.matches(directory) && safeFile.matches(file) && !file.contains("..")) "dirs/$directory/$file" else null

    fun validateZipEntry(name: String): Boolean {
        if (name.startsWith('/') || name.contains('\\') || name.split('/').any { it == ".." || it.isBlank() }) return false
        if (name == "manifest.json") return true
        val parts = name.split('/')
        return parts.size == 3 && parts[0] == "dirs" && numericDir.matches(parts[1]) && safeFile.matches(parts[2])
    }

    fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
    fun stringsCommand(path: String): String = "toybox strings -- ${shellQuote(path)}"
    fun canonicalizeShellCommand(path: String): String =
        "c=\$(toybox readlink -f -- ${shellQuote(path)} 2>/dev/null || readlink -f -- ${shellQuote(path)} 2>/dev/null || realpath ${shellQuote(path)} 2>/dev/null || printf '%s\\n' ${shellQuote(path)}); printf '%s\\n' \"\$c\""

    fun discoveryCommand(includeFiles: Boolean = true): String {
        fun emitFiles(baseRef: String, canonicalRef: String): String = if (!includeFiles) "" else
            "for d in \"$baseRef\"/*; do " +
                "[ -d \"\$d\" ] || continue; n=\${d##*/}; case \"\$n\" in *[!0-9]*|'') continue;; esac; " +
                "for f in \"\$d\"/*.ldb \"\$d\"/*.db \"\$d\"/*.dict; do [ -f \"\$f\" ] || continue; b=\${f##*/}; printf 'FILE\\t%s\\t%s\\t%s\\n' \"$canonicalRef\" \"\$n\" \"\$b\"; done; done; "

        val dynamic = DISCOVERY_ROOTS.joinToString(" ") { root ->
            // WxImeDictUtil chooses either common/userdict or a runtime I0() directory
            // (<safe hash>/userdict). Scan exactly those two bounded layouts, never recursively.
            "for userdict in ${shellQuote(root)}/common/userdict ${shellQuote(root)}/*/userdict; do " +
                "[ -d \"\$userdict\" ] || continue; segment=\${userdict%/userdict}; segment=\${segment##*/}; " +
                "case \"\$segment\" in common|*[!A-Za-z0-9_-]*|'') case \"\$segment\" in common) :;; *) continue;; esac;; esac; " +
                "for base in \"\$userdict\"/v[0-9]*; do " +
                "[ -d \"\$base\" ] || continue; v=\${base##*/}; case \"\$v\" in v|v*[!0-9]*) continue;; esac; " +
                "canon=\$(toybox readlink -f -- \"\$base\" 2>/dev/null || readlink -f -- \"\$base\" 2>/dev/null || realpath \"\$base\" 2>/dev/null || printf '%s\\n' \"\$base\"); " +
                "printf 'BASE\\t%s\\n' \"\$canon\"; " + emitFiles("\$base", "\$canon") +
                "done; done;"
        }
        // Scan exact known directories as well as their parents. Some root providers allow a
        // direct child path but deny or incompletely enumerate the userdict parent, which made
        // existing v4/v5 files invisible even though the user could open the path manually.
        val known = BASE_CANDIDATES.joinToString(" ") { candidate ->
            "base=${shellQuote(candidate)}; if [ -d \"\$base\" ]; then " +
                "canon=\$(toybox readlink -f -- \"\$base\" 2>/dev/null || readlink -f -- \"\$base\" 2>/dev/null || realpath \"\$base\" 2>/dev/null || printf '%s\\n' \"\$base\"); " +
                "printf 'BASE\\t%s\\n' \"\$canon\"; " + emitFiles("\$base", "\$canon") + "fi;"
        }
        return "$dynamic $known"
    }

    fun permissionCommands(path: String, uid: Int, gid: Int, mode: String, mtime: Long): List<String> = listOf(
        "chown $uid:$gid -- ${shellQuote(path)}",
        "chmod ${mode.filter { it in '0'..'7' }.takeLast(4).ifBlank { "600" }} -- ${shellQuote(path)}",
        "touch -m -d @${(mtime / 1000L).coerceAtLeast(0L)} -- ${shellQuote(path)}"
    )

    private fun isSafeAbsolutePathSyntax(path: String): Boolean {
        if (!path.startsWith('/') || path.contains('\u0000') || path.contains('\\')) return false
        val segments = path.removePrefix("/").split('/')
        return segments.none { it.isBlank() || it == "." || it == ".." }
    }
}

internal data class UnicodeDictionaryCandidate(val text: String, val encoding: String, val category: String)

internal object UnicodeDictionaryExtractor {
    fun extract(bytes: ByteArray): List<UnicodeDictionaryCandidate> =
        (scanStrictUtf8(bytes) + scanUtf16(bytes, true) + scanUtf16(bytes, false))
            .filter { it.text.codePointCount(0, it.text.length) >= 2 }

    fun deduplicate(candidates: List<UnicodeDictionaryCandidate>): List<UnicodeDictionaryCandidate> {
        val seen = linkedSetOf<String>()
        return candidates.filter { seen.add(it.text) }
    }

    fun render(candidates: List<UnicodeDictionaryCandidate>, includeBom: Boolean = false): ByteArray {
        val body = buildString {
            candidates.forEach { append('[').append(it.category).append(" · ").append(it.encoding).append("] ")
                .append(it.text.replace("\r\n", "\n").replace('\r', '\n')).append('\n') }
        }.toByteArray(Charsets.UTF_8)
        return if (includeBom) byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + body else body
    }

    private fun scanStrictUtf8(bytes: ByteArray): List<UnicodeDictionaryCandidate> {
        val result = mutableListOf<UnicodeDictionaryCandidate>(); var start = 0
        fun flush(end: Int) {
            if (end <= start) return
            val decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            val text = runCatching { decoder.decode(ByteBuffer.wrap(bytes, start, end - start)).toString() }.getOrNull() ?: return
            splitReadable(text).forEach { result += candidate(it, "UTF-8") }
        }
        bytes.indices.forEach { if (bytes[it] == 0.toByte()) { flush(it); start = it + 1 } }
        flush(bytes.size); return result
    }

    private fun scanUtf16(bytes: ByteArray, littleEndian: Boolean): List<UnicodeDictionaryCandidate> {
        val result = mutableListOf<UnicodeDictionaryCandidate>(); val charset = if (littleEndian) Charsets.UTF_16LE else Charsets.UTF_16BE
        for (alignment in 0..1) {
            var start = alignment; var index = alignment
            fun flush(end: Int) {
                val evenEnd = end - ((end - start) and 1); if (evenEnd - start < 4) return
                val decoder = charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
                val text = runCatching { decoder.decode(ByteBuffer.wrap(bytes, start, evenEnd - start)).toString() }.getOrNull() ?: return
                splitReadable(text).forEach { result += candidate(it, if (littleEndian) "UTF-16LE" else "UTF-16BE") }
            }
            while (index + 1 < bytes.size) { if (bytes[index] == 0.toByte() && bytes[index + 1] == 0.toByte()) { flush(index); start = index + 2; index += 2 } else index += 2 }
            flush(bytes.size)
        }
        return result
    }

    private fun splitReadable(text: String): List<String> {
        val output = mutableListOf<String>(); val current = StringBuilder(); var offset = 0
        while (offset < text.length) {
            val cp = text.codePointAt(offset); offset += Character.charCount(cp)
            if (isReadable(cp)) current.appendCodePoint(cp) else { current.toString().trim().takeIf(String::isNotEmpty)?.let(output::add); current.setLength(0) }
        }
        current.toString().trim().takeIf(String::isNotEmpty)?.let(output::add); return output
    }

    private fun isReadable(cp: Int): Boolean = Character.getType(cp) in setOf(
        Character.UPPERCASE_LETTER.toInt(), Character.LOWERCASE_LETTER.toInt(), Character.TITLECASE_LETTER.toInt(), Character.MODIFIER_LETTER.toInt(), Character.OTHER_LETTER.toInt(),
        Character.DECIMAL_DIGIT_NUMBER.toInt(), Character.LETTER_NUMBER.toInt(), Character.OTHER_NUMBER.toInt(), Character.SPACE_SEPARATOR.toInt(), Character.LINE_SEPARATOR.toInt(), Character.PARAGRAPH_SEPARATOR.toInt(),
        Character.CONNECTOR_PUNCTUATION.toInt(), Character.DASH_PUNCTUATION.toInt(), Character.START_PUNCTUATION.toInt(), Character.END_PUNCTUATION.toInt(), Character.INITIAL_QUOTE_PUNCTUATION.toInt(), Character.FINAL_QUOTE_PUNCTUATION.toInt(), Character.OTHER_PUNCTUATION.toInt(),
        Character.MATH_SYMBOL.toInt(), Character.CURRENCY_SYMBOL.toInt(), Character.MODIFIER_SYMBOL.toInt(), Character.OTHER_SYMBOL.toInt(), Character.NON_SPACING_MARK.toInt(), Character.COMBINING_SPACING_MARK.toInt(), Character.ENCLOSING_MARK.toInt()
    ) || cp == '\t'.code || cp == '\n'.code || cp == '\r'.code

    private fun candidate(text: String, encoding: String) = UnicodeDictionaryCandidate(text, encoding, category(text))
    private fun category(text: String): String {
        var han = false; var latin = false; var alnum = false; var symbol = false; var offset = 0
        while (offset < text.length) { val cp = text.codePointAt(offset); offset += Character.charCount(cp); val script = Character.UnicodeScript.of(cp)
            han = han || script == Character.UnicodeScript.HAN; latin = latin || script == Character.UnicodeScript.LATIN; alnum = alnum || Character.isLetterOrDigit(cp); symbol = symbol || (!Character.isLetterOrDigit(cp) && !Character.isWhitespace(cp)) }
        return when { han && latin -> "混合"; han -> "中文/东亚"; latin && !symbol -> "英文/拉丁"; !alnum && symbol -> "标点/符号"; else -> "短语/其他" }
    }
}

internal class WeTypeDictionaryRoot(private val context: Context) {
    @Volatile var lastStatus: String = WeTypeDictionaryPolicy.EXPERIMENTAL.status("尚未执行")
        private set

    fun requestRoot(): Boolean = runCatching {
        val shell = Shell.getShell()
        shell.isRoot.also { granted ->
            lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status(if (granted) "Root 已授权" else "Root 未授权或 su 被拒绝")
        }
    }.getOrElse {
        lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("Root Shell 创建失败：${it.javaClass.simpleName}")
        false
    }

    fun discover(): List<UserDictionaryDir> {
        val shell = runCatching { Shell.getShell() }.getOrElse {
            lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("Root Shell 创建失败：${it.javaClass.simpleName}")
            return emptyList()
        }
        if (!shell.isRoot) {
            lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("Root 未授权或 su 被拒绝")
            return emptyList()
        }
        val result = shell.newJob().add(WeTypeDictionaryPolicy.discoveryCommand(includeFiles = true)).exec()
        if (!result.isSuccess) {
            lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("词库扫描命令失败（退出码 ${result.code}）${result.err.firstOrNull()?.let { "：$it" }.orEmpty()}")
            return emptyList()
        }
        val discoveredBases = WeTypeDictionaryPolicy.parseDiscoveredBases(result.out)
        val found = WeTypeDictionaryPolicy.parseDiscovery(result.out)
        lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status(when {
            found.isNotEmpty() -> "发现 ${discoveredBases.size} 个词库版本目录、${found.size} 个数字目录、${found.sumOf { it.ldbFiles.size }} 个 .ldb"
            discoveredBases.isNotEmpty() -> "发现 ${discoveredBases.size} 个词库版本目录，但未发现数字目录下的 .ldb"
            else -> "Root 已授权，但未发现安全的 userdict/v[0-9]+ 目录或已知外部词库目录"
        })
        return found
    }

    fun exportReadable(selected: List<UserDictionaryDir>, destination: Uri, deduplicate: Boolean): Boolean = runDictionaryAction("可读词库导出失败") {
        val shell = Shell.getShell()
        check(shell.isRoot) { "没有 Root 权限" }
        val candidates = mutableListOf<UnicodeDictionaryCandidate>()
        selected.forEach { dir -> dir.ldbFiles.forEach { file ->
            val path = WeTypeDictionaryPolicy.safePath(dir.basePath, dir.name, file) ?: error("不安全词库路径")
            val stat = statDictionaryFile(shell, path, file)
            check(stat.size in 1..WeTypeDictionaryPolicy.MAX_READABLE_EXPORT_FILE_BYTES) { "$file 过大或为空，无法安全转换为可读词库" }
            val result = shell.newJob().add("base64 -- ${WeTypeDictionaryPolicy.shellQuote(path)}").exec()
            check(result.isSuccess) { "读取 $file 失败（退出码 ${result.code}）" }
            val encoded = result.out.joinToString("")
            check(encoded.isNotEmpty()) { "$file 读取结果为空" }
            candidates += UnicodeDictionaryExtractor.extract(android.util.Base64.decode(encoded, android.util.Base64.DEFAULT))
        } }
        val output = if (deduplicate) UnicodeDictionaryExtractor.deduplicate(candidates) else candidates
        context.contentResolver.openOutputStream(destination, "wt")!!.use { it.write(UnicodeDictionaryExtractor.render(output)) }
        lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("已导出可读词库 ${output.size} 条")
        true
    }

    fun createRawBackup(selected: List<UserDictionaryDir>, destination: Uri): Boolean = runDictionaryAction("原始词库备份失败") {
        val shell = Shell.getShell()
        check(shell.isRoot) { "没有 Root 权限" }
        val manifestFiles = JSONArray()
        var totalBytes = 0L
        val output = context.contentResolver.openOutputStream(destination, "wt") ?: error("无法打开备份输出文件")
        ZipOutputStream(output.buffered()).use { zip ->
            selected.forEach { dir -> dir.ldbFiles.forEach { file ->
                val path = WeTypeDictionaryPolicy.safePath(dir.basePath, dir.name, file) ?: error("unsafe dictionary path")
                val canonicalBase = WeTypeDictionaryPolicy.canonicalBaseOrNull(dir.basePath) ?: error("unsafe dictionary base")
                val entryName = WeTypeDictionaryPolicy.safeEntry(dir.name, file) ?: error("unsafe dictionary path")
                val stat = statDictionaryFile(shell, path, file)
                check(stat.size in 1..WeTypeDictionaryPolicy.MAX_RAW_BACKUP_FILE_BYTES) { "$file 过大或为空，无法安全备份" }
                totalBytes += stat.size
                check(totalBytes <= WeTypeDictionaryPolicy.MAX_RAW_BACKUP_TOTAL_BYTES) { "词库总大小过大，已停止备份" }
                val temp = File.createTempFile("dict_", ".ldb", context.cacheDir)
                try {
                    val readResult = shell.newJob().add("base64 -- ${WeTypeDictionaryPolicy.shellQuote(path)}").exec()
                    check(readResult.isSuccess) { "读取 $file 失败（退出码 ${readResult.code}）" }
                    val bytes = android.util.Base64.decode(readResult.out.joinToString(""), android.util.Base64.DEFAULT)
                    check(bytes.isNotEmpty()) { "$file 读取结果为空" }
                    temp.writeBytes(bytes)
                    check(temp.isFile)
                    val fileBytes = temp.readBytes(); val hash = sha256(fileBytes)
                    zip.putNextEntry(ZipEntry(entryName)); zip.write(fileBytes); zip.closeEntry()
                    manifestFiles.put(JSONObject().put("directory", dir.name).put("name", file).put("base", canonicalBase).put("size", fileBytes.size)
                        .put("sha256", hash).put("mtime", stat.mtimeMs).put("mode", stat.mode).put("uid", stat.uid).put("gid", stat.gid))
                } finally { temp.delete() }
            } }
            val manifest = JSONObject().put("schema", 1).put("package", WeTypeDictionaryPolicy.PACKAGE)
                .put("createdAt", System.currentTimeMillis()).put("files", manifestFiles).toString(2).toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry("manifest.json")); zip.write(manifest); zip.closeEntry()
        }
        lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("已创建原始词库备份 ${manifestFiles.length()} 个文件")
        true
    }

    /**
     * Destructive restore. The caller must show the second confirmation first. This method
     * validates every archive path/hash, checks free space, snapshots the current directories,
     * writes a sibling temporary tree, and rolls back when any replacement step fails.
     */
    fun restoreRawBackup(source: Uri, rollbackDestination: Uri): Boolean = runCatching {
        check(Shell.getShell().isRoot) { "没有 Root 权限" }
        val archive = context.contentResolver.openInputStream(source)!!.use { it.readBytes() }
        val manifest = validateBackup(archive)
        val baseDiscovery = Shell.getShell().newJob().add(WeTypeDictionaryPolicy.discoveryCommand(includeFiles = false)).exec()
        check(baseDiscovery.isSuccess) { "词库目录校验失败（退出码 ${baseDiscovery.code}）" }
        val restoreBases = WeTypeDictionaryPolicy.discoveredOrKnownRestoreBases(
            WeTypeDictionaryPolicy.parseDiscoveredBases(baseDiscovery.out)
        )
        val selected = mutableListOf<UserDictionaryDir>()
        val files = manifest.getJSONArray("files")
        val grouped = linkedMapOf<Pair<String, String>, MutableList<String>>()
        val targetBases = linkedSetOf<String>()
        var required = 0L
        for (index in 0 until files.length()) {
            val item = files.getJSONObject(index)
            val base = WeTypeDictionaryPolicy.canonicalBaseOrNull(item.optString("base", WeTypeDictionaryPolicy.BASE))
                ?: error("不支持的词库目录")
            check(base in restoreBases) { "词库目录未在当前设备发现或不属于保留的已知目录" }
            targetBases += base
            grouped.getOrPut(base to item.getString("directory")) { mutableListOf() }.add(item.getString("name"))
            required += item.getLong("size")
        }
        check(targetBases.size == 1) { "暂不支持同时恢复多个词库目录" }
        val targetBase = targetBases.singleOrNull() ?: error("缺少可恢复词库目录")
        grouped.forEach { selected += UserDictionaryDir(it.key.second, it.value, it.key.first) }
        // Automatic recoverable snapshot requested by policy; abort rather than restore without it.
        check(createRawBackup(discover().filter { WeTypeDictionaryPolicy.sameBase(it.basePath, targetBase) && (WeTypeDictionaryPolicy.canonicalBaseOrNull(it.basePath) to it.name) in grouped.keys }, rollbackDestination)) { "无法创建当前词库回滚备份" }
        val available = Shell.cmd("toybox df -k ${WeTypeDictionaryPolicy.shellQuote(targetBase)} | tail -n 1 | awk '{print \$4}'").exec().out.firstOrNull()?.trim()?.toLongOrNull()?.times(1024L) ?: 0L
        check(available > required * 3L + 4L * 1024 * 1024) { "词库分区剩余空间不足" }

        val staging = "/data/local/tmp/wetyper_dict_restore_${System.currentTimeMillis()}"
        val rollback = "${targetBase}.wetyper_rollback"
        check(Shell.cmd("rm -rf -- ${WeTypeDictionaryPolicy.shellQuote(staging)} && mkdir -p -- ${WeTypeDictionaryPolicy.shellQuote(staging)}").exec().isSuccess)
        val entries = unzipEntries(archive)
        try {
            for (index in 0 until files.length()) {
                val item = files.getJSONObject(index)
                val directory = item.getString("directory"); val name = item.getString("name")
                val base = WeTypeDictionaryPolicy.canonicalBaseOrNull(item.optString("base", targetBase)) ?: error("不支持的词库目录")
                check(base == targetBase) { "备份词库目录不一致" }
                val entry = WeTypeDictionaryPolicy.safeEntry(directory, name) ?: error("不安全文件名")
                val local = File.createTempFile("restore_", ".ldb", context.cacheDir)
                try {
                    val bytes = entries[entry] ?: error("缺少 $entry")
                    local.writeBytes(bytes)
                    val remoteDir = "$staging/$directory"; val remote = "$remoteDir/$name"
                    check(Shell.cmd("mkdir -p -- ${WeTypeDictionaryPolicy.shellQuote(remoteDir)}").exec().isSuccess)
                    val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    check(Shell.cmd("printf %s ${WeTypeDictionaryPolicy.shellQuote(encoded)} | base64 -d > ${WeTypeDictionaryPolicy.shellQuote(remote)}").exec().isSuccess)
                    val remoteHash = Shell.cmd("sha256sum -- ${WeTypeDictionaryPolicy.shellQuote(remote)}").exec().out.firstOrNull()?.substringBefore(' ')
                    check(remoteHash == item.getString("sha256")) { "$name 写入校验失败" }
                    WeTypeDictionaryPolicy.permissionCommands(remote, item.getInt("uid"), item.getInt("gid"), item.getString("mode"), item.getLong("mtime"))
                        .forEach { check(Shell.cmd(it).exec().isSuccess) }
                } finally { local.delete() }
            }
            // The UI instructs the user to stop WeType; force-stop again immediately before swap.
            check(Shell.cmd("am force-stop ${WeTypeDictionaryPolicy.PACKAGE}").exec().isSuccess)
            val swap = "rm -rf -- ${WeTypeDictionaryPolicy.shellQuote(rollback)} && " +
                "mv -- ${WeTypeDictionaryPolicy.shellQuote(targetBase)} ${WeTypeDictionaryPolicy.shellQuote(rollback)} && " +
                "mv -- ${WeTypeDictionaryPolicy.shellQuote(staging)} ${WeTypeDictionaryPolicy.shellQuote(targetBase)}"
            check(Shell.cmd(swap).exec().isSuccess) { "原子替换失败" }
            val restored = Shell.cmd("restorecon -RF -- ${WeTypeDictionaryPolicy.shellQuote(targetBase)}").exec()
            check(restored.isSuccess || restored.code == 127) { "SELinux 上下文修复失败" }
            Shell.cmd("rm -rf -- ${WeTypeDictionaryPolicy.shellQuote(rollback)}").exec()
            lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("词库恢复完成，已校验 ${files.length()} 个文件")
            true
        } catch (error: Throwable) {
            Shell.cmd("if [ -d ${WeTypeDictionaryPolicy.shellQuote(rollback)} ]; then rm -rf -- ${WeTypeDictionaryPolicy.shellQuote(targetBase)}; mv -- ${WeTypeDictionaryPolicy.shellQuote(rollback)} ${WeTypeDictionaryPolicy.shellQuote(targetBase)}; restorecon -RF -- ${WeTypeDictionaryPolicy.shellQuote(targetBase)} 2>/dev/null || true; fi; rm -rf -- ${WeTypeDictionaryPolicy.shellQuote(staging)}").exec()
            throw error
        }
    }.getOrElse {
        lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("原始词库恢复失败：${it.message ?: it.javaClass.simpleName}")
        false
    }

    private data class DictionaryFileStat(val size: Long, val mtimeMs: Long, val mode: String, val uid: Int, val gid: Int)

    private fun statDictionaryFile(shell: Shell, path: String, label: String): DictionaryFileStat {
        val result = shell.newJob().add("toybox stat -c '%s\\t%Y\\t%a\\t%u\\t%g' -- ${WeTypeDictionaryPolicy.shellQuote(path)}").exec()
        check(result.isSuccess) { "读取 $label 文件信息失败（退出码 ${result.code}）" }
        val stat = result.out.firstOrNull()?.trim().orEmpty().split('\t')
        check(stat.size == 5) { "读取 $label 文件信息失败" }
        return DictionaryFileStat(
            size = stat[0].toLongOrNull() ?: error("读取 $label 文件大小失败"),
            mtimeMs = (stat[1].toLongOrNull() ?: 0L) * 1000L,
            mode = stat[2],
            uid = stat[3].toIntOrNull() ?: error("读取 $label 所有者失败"),
            gid = stat[4].toIntOrNull() ?: error("读取 $label 所属组失败")
        )
    }

    private fun runDictionaryAction(label: String, block: () -> Boolean): Boolean = runCatching(block).getOrElse {
        // Keep root dictionary actions fail-closed like the old getOrDefault(false) path,
        // but preserve a user-visible failure reason in lastStatus.
        lastStatus = WeTypeDictionaryPolicy.EXPERIMENTAL.status("$label：${it.message ?: it.javaClass.simpleName}")
        false
    }

    companion object {
        fun validateBackup(bytes: ByteArray): JSONObject {
            val entries = unzipEntries(bytes)
            val manifest = JSONObject(entries["manifest.json"]?.toString(Charsets.UTF_8) ?: error("缺少 manifest"))
            require(manifest.optString("package") == WeTypeDictionaryPolicy.PACKAGE) { "目标包不匹配" }
            val files = manifest.getJSONArray("files")
            for (index in 0 until files.length()) {
                val item = files.getJSONObject(index)
                val base = WeTypeDictionaryPolicy.canonicalBaseOrNull(item.optString("base", WeTypeDictionaryPolicy.BASE))
                require(base != null) { "不支持的词库目录" }
                item.put("base", base)
                val name = WeTypeDictionaryPolicy.safeEntry(item.getString("directory"), item.getString("name")) ?: error("不安全文件名")
                val data = entries[name] ?: error("缺少 $name")
                require(data.size.toLong() == item.getLong("size") && sha256(data) == item.getString("sha256")) { "$name 校验失败" }
            }
            return manifest
        }

        private fun unzipEntries(bytes: ByteArray): Map<String, ByteArray> {
            val entries = linkedMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    require(!entry.isDirectory && WeTypeDictionaryPolicy.validateZipEntry(entry.name)) { "备份包含不安全路径" }
                    require(entry.name !in entries) { "备份包含重复文件" }
                    entries[entry.name] = zip.readBytesLimited(128L * 1024 * 1024)
                }
            }
            return entries
        }

        internal fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        private fun ZipInputStream.readBytesLimited(limit: Long): ByteArray {
            val output = ByteArrayOutputStream(); val buffer = ByteArray(8192); var total = 0L
            while (true) { val count = read(buffer); if (count < 0) break; total += count; require(total <= limit) { "文件过大" }; output.write(buffer, 0, count) }
            return output.toByteArray()
        }
    }
}
