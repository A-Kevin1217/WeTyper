package com.kevcore.wetyper

import com.kevcore.wetyper.ActionConfig

/** Pure policy shared by settings preview and runtime drawing. */
object SwipeLabelOverridePolicy {
    const val MAX_CODE_POINTS = 8

    @JvmStatic
    fun sanitize(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        val normalized = buildString {
            value.forEach { char ->
                when {
                    char == '\n' || char == '\r' || char == '\t' -> append(' ')
                    !char.isISOControl() -> append(char)
                }
            }
        }.trim().replace(Regex("\\s+"), " ")
        if (normalized.isEmpty()) return ""
        return normalized.codePoints().limit(MAX_CODE_POINTS.toLong()).toArray()
            .let { String(it, 0, it.size) }
    }

    fun automaticLabel(mode: String, value: String, hostDefault: String = ""): String {
        return if (mode == ActionConfig.UP_MODE_ACTION) {
            val action = ActionConfig.normalizeAction(value)
            if (action == "none") "" else ActionConfig.labelForAction(action)
        } else value.ifBlank { hostDefault }
    }

    fun resolve(mode: String, value: String, hostDefault: String, override: String?, hidden: Boolean): String? {
        if (hidden) return null
        val custom = sanitize(override)
        return custom.ifEmpty { sanitize(automaticLabel(mode, value, hostDefault)) }.takeIf { it.isNotEmpty() }
    }
}
