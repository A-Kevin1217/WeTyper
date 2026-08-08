package com.kevcore.wetyper

/**
 * Canonical ARGB color input contract for settings color controls.
 *
 * - Display is always #AARRGGBB.
 * - #RRGGBB input preserves the current opacity by prepending the current AA.
 * - #AARRGGBB input edits both RGB and opacity.
 */
internal object AppearanceColorInputPolicy {
    private val rgbPattern = Regex("^#([0-9a-fA-F]{6})$")
    private val argbPattern = Regex("^#([0-9a-fA-F]{8})$")

    fun parse(input: String, currentAlpha: Int): Int? {
        val trimmed = input.trim()
        argbPattern.matchEntire(trimmed)?.let { match ->
            return java.lang.Long.parseLong(match.groupValues[1], 16).toInt()
        }
        rgbPattern.matchEntire(trimmed)?.let { match ->
            return (currentAlpha.coerceIn(0, 255) shl 24) or java.lang.Long.parseLong(match.groupValues[1], 16).toInt()
        }
        return null
    }

    fun format(color: Int): String = "#%08X".format(color)

    fun withAlpha(color: Int, alpha: Int): Int =
        (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
}
