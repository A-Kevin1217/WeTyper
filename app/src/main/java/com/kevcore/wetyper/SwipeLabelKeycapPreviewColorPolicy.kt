package com.kevcore.wetyper

import android.content.SharedPreferences
import android.content.res.Resources

/** Color contract for the single keycap inside SwipeLabelSquarePreview. */
object SwipeLabelKeycapPreviewColorPolicy {
    data class Resolved(
        val key: Int,
        val pressed: Int,
        val border: Int,
        val background: Int,
        val primaryText: Int,
        val primaryTextOutline: Int
    )

    fun resolve(resources: Resources?, prefs: SharedPreferences?, dark: Boolean): Resolved {
        val keyAlpha = prefs?.getInt(ActionConfig.KEY_UI_KEY_BG_ALPHA, ActionConfig.DEFAULT_UI_KEY_BG_ALPHA)
            ?.coerceIn(0, 255) ?: ActionConfig.DEFAULT_UI_KEY_BG_ALPHA
        val bgAlpha = prefs?.getInt(
            if (dark) ActionConfig.KEY_UI_DARK_BG_ALPHA else ActionConfig.KEY_UI_LIGHT_BG_ALPHA,
            if (dark) ActionConfig.DEFAULT_UI_DARK_BG_ALPHA else ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA
        )?.coerceIn(0, 255) ?: 255
        val key = resolveColor(
            resources, prefs,
            if (dark) ActionConfig.KEY_UI_DARK_KEY_COLOR else ActionConfig.KEY_UI_LIGHT_KEY_COLOR,
            if (dark) ActionConfig.DEFAULT_UI_DARK_KEY_COLOR else ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR,
            keyAlpha
        )
        val pressed = resolveColor(
            resources, prefs,
            if (dark) ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR else ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR,
            if (dark) ActionConfig.DEFAULT_UI_DARK_KEY_PRESSED_COLOR else ActionConfig.DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR,
            null
        )
        val border = resolveColor(
            resources, prefs,
            if (dark) ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR else ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR,
            if (dark) ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR else ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR,
            null
        )
        val background = resolveColor(
            resources, prefs,
            if (dark) ActionConfig.KEY_UI_DARK_BG_COLOR else ActionConfig.KEY_UI_LIGHT_BG_COLOR,
            if (dark) ActionConfig.DEFAULT_UI_DARK_BG_COLOR else ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR,
            bgAlpha
        )
        val primary = readableTextOn(key, background)
        val outline = if (primary == 0xFF000000.toInt()) 0x7AFFFFFF else 0x85000000.toInt()
        return Resolved(key, pressed, border, background, primary, outline)
    }

    fun readableTextOn(foreground: Int, behind: Int): Int {
        val surface = composite(foreground, behind)
        val whiteContrast = contrastRatio(0xFFFFFFFF.toInt(), surface)
        val blackContrast = contrastRatio(0xFF000000.toInt(), surface)
        return if (whiteContrast >= blackContrast) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
    }

    private fun resolveColor(
        resources: Resources?,
        prefs: SharedPreferences?,
        key: String,
        defaultValue: Int,
        alphaWhenExpressionHasNoAlpha: Int?
    ): Int {
        val fixed = prefs?.getInt(key, defaultValue) ?: defaultValue
        val expression = prefs?.getString(DynamicColorExpression.expressionKey(key), null)?.takeIf { it.isNotBlank() }
        val parsed = DynamicColorExpression.parse(expression)
        val resolved = if (parsed != null) DynamicColorExpression.resolveResources(resources, expression, fixed) else fixed
        return if ((parsed == null || parsed.alphaOverride == null) && alphaWhenExpressionHasNoAlpha != null) {
            withAlpha(resolved, alphaWhenExpressionHasNoAlpha)
        } else {
            resolved
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun composite(foreground: Int, background: Int): Int {
        val fa = ((foreground ushr 24) and 0xFF) / 255f
        val ba = ((background ushr 24) and 0xFF) / 255f
        val outA = fa + ba * (1f - fa)
        if (outA <= 0f) return 0x00000000
        fun channel(shift: Int): Int {
            val fc = ((foreground ushr shift) and 0xFF) / 255f
            val bc = ((background ushr shift) and 0xFF) / 255f
            return (((fc * fa + bc * ba * (1f - fa)) / outA) * 255f + 0.5f).toInt().coerceIn(0, 255)
        }
        return ((outA * 255f + 0.5f).toInt().coerceIn(0, 255) shl 24) or
            (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private fun contrastRatio(a: Int, b: Int): Float {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun relativeLuminance(color: Int): Float {
        fun channel(shift: Int): Float {
            val c = ((color ushr shift) and 0xFF) / 255f
            return if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        }
        return 0.2126f * channel(16) + 0.7152f * channel(8) + 0.0722f * channel(0)
    }
}
