package com.kevcore.wetyper

import java.util.Locale
import java.net.URLDecoder
import java.net.URLEncoder

/** Stable feedback categories shared by the settings UI and the host runtime. */
internal enum class KeyFeedbackSlot(val id: String, val title: String) {
    NORMAL("normal", "普通键"),
    FUNCTION("function", "功能键"),
    SPACE("space", "空格"),
    SEND("send", "发送键"),
    DELETE("delete", "删除");

    fun enabledKey() = "sound_slot_${id}_enabled"
    fun pathKey() = "sound_slot_${id}_path"
    fun nameKey() = "sound_slot_${id}_name"
    fun volumeKey() = "sound_slot_${id}_volume"

    companion object {
        fun classify(keyId: String?): KeyFeedbackSlot {
            val key = keyId.orEmpty().trim().lowercase(Locale.ROOT)
            return when {
                key.contains("delete") || key.contains("backspace") || key == "del" || key.endsWith("_del") -> DELETE
                key.contains("space") || key == " " -> SPACE
                key.contains("send") || key.contains("enter") || key.contains("return") ||
                    key.contains("newline") || key.contains("linefeed") || key.contains("confirm") ||
                    key.contains("done") -> SEND
                key.contains("shift") || key.contains("symbol") || key.contains("number") ||
                    key.contains("language") || key.contains("switch") || key.contains("mode") ||
                    key.contains("comma") || key.contains("dot") || key.contains("period") -> FUNCTION
                else -> NORMAL
            }
        }
    }
}

internal enum class HapticFeedbackSlot(val id: String, val title: String, val defaultEnabled: Boolean) {
    NORMAL("normal", "普通键", true),
    SPACE("space", "空格", true),
    DELETE("delete", "删除", true),
    CONFIRM("confirm", "发送/回车", true),
    MODE_SWITCH("mode_switch", "模式切换", true),
    PUNCTUATION("punctuation", "标点", true),
    CANDIDATE("candidate", "候选/工具区", false);

    fun enabledKey() = "haptic_slot_${id}_enabled"
    fun presetKey() = "haptic_slot_${id}_preset"
    fun durationKey() = "haptic_slot_${id}_duration_ms"
    fun durationKey(isDown: Boolean) = "haptic_slot_${id}_${if (isDown) "down" else "up"}_duration_ms"
    fun strengthKey() = "haptic_slot_${id}_strength"
    fun strengthKey(isDown: Boolean) = "haptic_slot_${id}_${if (isDown) "down" else "up"}_strength"
    fun curveKey() = "haptic_slot_${id}_curve"
    fun curveKey(isDown: Boolean) = "haptic_slot_${id}_${if (isDown) "down" else "up"}_curve"
    fun stageModeKey() = "haptic_slot_${id}_stage_mode"
    fun typeKey() = "haptic_slot_${id}_type"
    fun typeKey(isDown: Boolean) = "haptic_slot_${id}_${if (isDown) "down" else "up"}_type"
    fun systemStyleKey() = "haptic_slot_${id}_system_style"
    fun systemStyleKey(isDown: Boolean) = "haptic_slot_${id}_${if (isDown) "down" else "up"}_system_style"

    companion object {
        fun classify(keyId: String?): HapticFeedbackSlot {
            val key = keyId.orEmpty().trim().lowercase(Locale.ROOT)
            return when {
                key.contains("delete") || key.contains("backspace") || key == "del" || key.endsWith("_del") -> DELETE
                key.contains("space") || key == " " -> SPACE
                key.contains("send") || key.contains("enter") || key.contains("return") ||
                    key.contains("newline") || key.contains("linefeed") || key.contains("confirm") ||
                    key.contains("done") -> CONFIRM
                key.contains("shift") || key.contains("symbol") || key.contains("number") ||
                    key.contains("language") || key.contains("switch") || key.contains("mode") -> MODE_SWITCH
                key.contains("comma") || key.contains("dot") || key.contains("period") || key.contains("punct") -> PUNCTUATION
                else -> NORMAL
            }
        }

        fun classifyTarget(target: HapticFeedbackPolicy.Target): HapticFeedbackSlot = when (target.area) {
            HapticFeedbackPolicy.KeyArea.Ordinary -> NORMAL
            HapticFeedbackPolicy.KeyArea.Space -> SPACE
            HapticFeedbackPolicy.KeyArea.Delete -> DELETE
            HapticFeedbackPolicy.KeyArea.Send -> CONFIRM
            HapticFeedbackPolicy.KeyArea.Function -> classify(target.syntheticKeyId)
            HapticFeedbackPolicy.KeyArea.Candidate,
            HapticFeedbackPolicy.KeyArea.ExpandedCandidate,
            HapticFeedbackPolicy.KeyArea.Toolbar -> CANDIDATE
            HapticFeedbackPolicy.KeyArea.Unknown -> NORMAL
        }
    }
}

/** Source slot used when copying the old normal/function/toolbar preferences into new slots. */
internal object HapticSlotMigrationPolicy {
    fun legacySourceId(slot: HapticFeedbackSlot): String = when (slot) {
        HapticFeedbackSlot.NORMAL, HapticFeedbackSlot.SPACE -> "normal"
        HapticFeedbackSlot.DELETE, HapticFeedbackSlot.CONFIRM,
        HapticFeedbackSlot.MODE_SWITCH, HapticFeedbackSlot.PUNCTUATION -> "function"
        HapticFeedbackSlot.CANDIDATE -> "toolbar"
    }
}

internal enum class HapticFeedbackType(val id: String, val title: String) {
    OFF("off", "关闭"),
    WAVEFORM("waveform", "自定义波形"),
    SYSTEM("system", "系统触感"),
    FIXED("fixed", "固定时长震动");

    companion object {
        fun normalize(raw: String?): HapticFeedbackType = values().firstOrNull {
            it.id == raw.orEmpty().trim().lowercase(Locale.ROOT)
        } ?: OFF
    }
}

internal enum class HapticStageMode(val id: String, val title: String, val summary: String) {
    SINGLE("single", "Single-stage", "每次按键触发播放一段自定义曲线"),
    DOUBLE("double", "Double-stage", "按下与抬起分别播放独立曲线");

    companion object {
        fun normalize(raw: String?): HapticStageMode {
            val value = raw.orEmpty().trim().lowercase(Locale.ROOT)
            return when (value) {
                "single", "one", "down", "press", "press_only", "press-only" -> SINGLE
                "double", "dual", "two", "both", "press_release", "press-release", "up" -> DOUBLE
                else -> DOUBLE
            }
        }

        fun fromLegacyInt(value: Int): HapticStageMode = when (value) {
            0 -> SINGLE
            1, 2 -> DOUBLE
            else -> DOUBLE
        }
    }
}

internal enum class HapticStage(val isDown: Boolean, val title: String, val detailTitle: String) {
    PRESS(true, "Press", "按下段"),
    RELEASE(false, "Release", "抬起段")
}

internal object FeedbackCurvePolicy {
    const val MAX_EDITOR_POINTS = 8
    const val CURVE_HIT_TOLERANCE_FRACTION = 0.085f
    const val DEFAULT_CURVE = "0:0,8:72,18:220,38:0"
    val PRESETS = listOf(
        "0:0,5:52,12:145,28:0",   // 轻触
        DEFAULT_CURVE,             // 清脆
        "0:0,12:55,28:155,62:0",  // 柔和
        "0:0,10:210,24:72,68:0"   // 回弹
    )

    fun sanitize(raw: String?): String {
        val points = raw.orEmpty().split(',').mapNotNull { token ->
            val pieces = token.trim().split(':')
            if (pieces.size != 2) return@mapNotNull null
            val time = pieces[0].toIntOrNull()?.coerceIn(0, 200) ?: return@mapNotNull null
            val amplitude = pieces[1].toIntOrNull()?.coerceIn(0, 255) ?: return@mapNotNull null
            time to amplitude
        }.distinctBy { it.first }.sortedBy { it.first }
        if (points.size < 2) return DEFAULT_CURVE
        return points.joinToString(",") { "${it.first}:${it.second}" }
    }

    fun timings(raw: String?): LongArray {
        val points = parse(raw)
        val result = LongArray(points.size)
        points.forEachIndexed { index, point ->
            result[index] = if (index == 0) point.first.toLong().coerceAtLeast(1L)
            else (point.first - points[index - 1].first).toLong().coerceAtLeast(1L)
        }
        return result
    }

    fun amplitudes(raw: String?): IntArray = parse(raw).map { it.second }.toIntArray()

    fun points(raw: String?): List<Pair<Int, Int>> = parse(raw)

    fun editorPoints(raw: String?): List<Pair<Int, Int>> {
        val source = parse(raw)
        if (source.size >= 4) return source.take(MAX_EDITOR_POINTS)
        val end = source.last()
        val peak = source.maxByOrNull { it.second } ?: source[1]
        val attackTime = (peak.first * 0.45f).toInt().coerceIn(1, (peak.first - 1).coerceAtLeast(1))
        return listOf(0 to 0, attackTime to (peak.second * 0.34f).toInt(), peak, end.first.coerceAtLeast(peak.first + 1) to 0)
            .distinctBy { it.first }.sortedBy { it.first }
    }

    fun insertPoint(raw: String?, time: Int, amplitude: Int): String {
        val points = editorPoints(raw).toMutableList()
        if (points.size >= MAX_EDITOR_POINTS) return sanitize(raw)
        val clampedTime = time.coerceIn(1, 199)
        if (points.any { kotlin.math.abs(it.first - clampedTime) <= 1 }) return sanitize(raw)
        points += clampedTime to amplitude.coerceIn(0, 255)
        return sanitize(points.sortedBy { it.first }.joinToString(",") { "${it.first}:${it.second}" })
    }

    fun totalDuration(raw: String?): Int = parse(raw).last().first

    fun peakAmplitude(raw: String?): Int = parse(raw).maxOf { it.second }

    fun withTotalDuration(raw: String?, durationMs: Int): String {
        val points = editorPoints(raw)
        val oldDuration = points.last().first.coerceAtLeast(1)
        val target = durationMs.coerceIn(8, 200)
        return sanitize(points.mapIndexed { index, point ->
            val time = if (index == points.lastIndex) target else (point.first * target.toFloat() / oldDuration).toInt()
            time to point.second
        }.joinToString(",") { "${it.first}:${it.second}" })
    }

    fun withPeakAmplitude(raw: String?, amplitude: Int): String {
        val points = editorPoints(raw).toMutableList()
        val peakIndex = points.indices.maxByOrNull { points[it].second } ?: 2
        points[peakIndex] = points[peakIndex].first to amplitude.coerceIn(1, 255)
        return sanitize(points.joinToString(",") { "${it.first}:${it.second}" })
    }

    private fun parse(raw: String?): List<Pair<Int, Int>> = sanitize(raw).split(',').map {
        val parts = it.split(':')
        parts[0].toInt() to parts[1].toInt()
    }
}

internal data class NamedHapticPreset(val name: String, val curve: String)

/** Compact SharedPreferences representation for user presets; built-ins are intentionally separate. */
internal object NamedHapticPresetPolicy {
    const val STORAGE_KEY = "haptic_custom_presets_v1"
    private const val MAX_PRESETS = 24

    fun decode(raw: String?): List<NamedHapticPreset> = raw.orEmpty().lineSequence().mapNotNull { line ->
        val separator = line.indexOf('|')
        if (separator <= 0) return@mapNotNull null
        val name = decodePart(line.substring(0, separator)).trim().take(24)
        if (name.isBlank()) return@mapNotNull null
        NamedHapticPreset(name, FeedbackCurvePolicy.sanitize(decodePart(line.substring(separator + 1))))
    }.distinctBy { it.name.lowercase(Locale.ROOT) }.take(MAX_PRESETS).toList()

    fun encode(presets: List<NamedHapticPreset>): String = presets
        .filter { it.name.isNotBlank() }
        .distinctBy { it.name.trim().lowercase(Locale.ROOT) }
        .take(MAX_PRESETS)
        .joinToString("\n") {
            "${encodePart(it.name.trim().take(24))}|${encodePart(FeedbackCurvePolicy.sanitize(it.curve))}"
        }

    fun add(presets: List<NamedHapticPreset>, name: String, curve: String): List<NamedHapticPreset>? {
        val cleanName = name.trim().take(24)
        if (cleanName.isBlank() || presets.any { it.name.equals(cleanName, ignoreCase = true) } || presets.size >= MAX_PRESETS) return null
        return presets + NamedHapticPreset(cleanName, FeedbackCurvePolicy.sanitize(curve))
    }

    fun rename(presets: List<NamedHapticPreset>, oldName: String, newName: String): List<NamedHapticPreset>? {
        val cleanName = newName.trim().take(24)
        if (cleanName.isBlank() || presets.any { !it.name.equals(oldName, true) && it.name.equals(cleanName, true) }) return null
        if (presets.none { it.name.equals(oldName, true) }) return null
        return presets.map { if (it.name.equals(oldName, true)) it.copy(name = cleanName) else it }
    }

    fun overwrite(presets: List<NamedHapticPreset>, name: String, curve: String): List<NamedHapticPreset>? =
        if (presets.none { it.name.equals(name, true) }) null
        else presets.map { if (it.name.equals(name, true)) it.copy(curve = FeedbackCurvePolicy.sanitize(curve)) else it }

    fun delete(presets: List<NamedHapticPreset>, name: String): List<NamedHapticPreset> =
        presets.filterNot { it.name.equals(name, true) }

    private fun encodePart(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun decodePart(value: String): String = runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault("")
}
