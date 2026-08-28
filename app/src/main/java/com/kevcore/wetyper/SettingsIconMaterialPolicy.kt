package com.kevcore.wetyper

import android.content.SharedPreferences

/**
 * Independent material contract for decorative/settings icons.
 *
 * Icon material intentionally has its own selector and parameters. It must not inherit the
 * card or floating bottom-bar selector because those surfaces have different density and
 * performance requirements.
 */
internal object SettingsIconMaterialPolicy {
    const val EFFECT_SOLID = 0
    const val EFFECT_FROSTED_GLASS = 1
    const val COLOR_MODE_CUSTOM = 0
    const val COLOR_MODE_DYNAMIC = 1

    const val KEY_EFFECT = "settings_icon_material_effect_v1"
    const val KEY_COLOR_MODE = "settings_icon_material_color_mode_v1"
    const val KEY_GRADIENT_START = "settings_icon_material_gradient_start_v1"
    const val KEY_GRADIENT_END = "settings_icon_material_gradient_end_v1"
    const val KEY_GLASS_ALPHA = "settings_icon_material_glass_alpha_v1"
    const val KEY_BLUR_PERCENT = "settings_icon_material_blur_percent_v1"
    const val KEY_BORDER_ALPHA = "settings_icon_material_border_alpha_v1"
    const val KEY_SHADOW_ALPHA = "settings_icon_material_shadow_alpha_v1"
    const val KEY_SHADOW_BLUR_DP = "settings_icon_material_shadow_blur_dp_v1"
    const val KEY_SHADOW_OFFSET_DP = "settings_icon_material_shadow_offset_dp_v1"

    const val DEFAULT_GRADIENT_START = 0xFF65C7FF.toInt()
    const val DEFAULT_GRADIENT_END = 0xFF4F64EA.toInt()
    const val DEFAULT_GLASS_ALPHA = 30
    const val DEFAULT_BLUR_PERCENT = 45
    const val DEFAULT_BORDER_ALPHA = 72
    const val DEFAULT_SHADOW_ALPHA = 18
    const val DEFAULT_SHADOW_BLUR_DP = 14
    const val DEFAULT_SHADOW_OFFSET_DP = 4

    data class Params(
        val effect: Int = EFFECT_SOLID,
        val colorMode: Int = COLOR_MODE_DYNAMIC,
        val gradientStart: Int = DEFAULT_GRADIENT_START,
        val gradientEnd: Int = DEFAULT_GRADIENT_END,
        val glassAlpha: Int = DEFAULT_GLASS_ALPHA,
        val blurPercent: Int = DEFAULT_BLUR_PERCENT,
        val borderAlpha: Int = DEFAULT_BORDER_ALPHA,
        val shadowAlpha: Int = DEFAULT_SHADOW_ALPHA,
        val shadowBlurDp: Int = DEFAULT_SHADOW_BLUR_DP,
        val shadowOffsetDp: Int = DEFAULT_SHADOW_OFFSET_DP
    )

    fun sanitizeEffect(value: Int): Int =
        value.coerceIn(EFFECT_SOLID, EFFECT_FROSTED_GLASS)

    fun sanitizeColorMode(value: Int): Int =
        value.coerceIn(COLOR_MODE_CUSTOM, COLOR_MODE_DYNAMIC)

    private fun sanitizeOpaqueColor(value: Int): Int = 0xFF000000.toInt() or (value and 0x00FFFFFF)

    fun sanitize(params: Params): Params = params.copy(
        effect = sanitizeEffect(params.effect),
        colorMode = sanitizeColorMode(params.colorMode),
        gradientStart = sanitizeOpaqueColor(params.gradientStart),
        gradientEnd = sanitizeOpaqueColor(params.gradientEnd),
        glassAlpha = params.glassAlpha.coerceIn(0, 60),
        blurPercent = params.blurPercent.coerceIn(0, 100),
        borderAlpha = params.borderAlpha.coerceIn(0, 100),
        shadowAlpha = params.shadowAlpha.coerceIn(0, 50),
        shadowBlurDp = params.shadowBlurDp.coerceIn(0, 28),
        shadowOffsetDp = params.shadowOffsetDp.coerceIn(0, 12)
    )

    fun read(prefs: SharedPreferences): Params = sanitize(
        Params(
            effect = prefs.getInt(KEY_EFFECT, EFFECT_SOLID),
            colorMode = prefs.getInt(KEY_COLOR_MODE, COLOR_MODE_DYNAMIC),
            gradientStart = prefs.getInt(KEY_GRADIENT_START, DEFAULT_GRADIENT_START),
            gradientEnd = prefs.getInt(KEY_GRADIENT_END, DEFAULT_GRADIENT_END),
            glassAlpha = prefs.getInt(KEY_GLASS_ALPHA, DEFAULT_GLASS_ALPHA),
            blurPercent = prefs.getInt(KEY_BLUR_PERCENT, DEFAULT_BLUR_PERCENT),
            borderAlpha = prefs.getInt(KEY_BORDER_ALPHA, DEFAULT_BORDER_ALPHA),
            shadowAlpha = prefs.getInt(KEY_SHADOW_ALPHA, DEFAULT_SHADOW_ALPHA),
            shadowBlurDp = prefs.getInt(KEY_SHADOW_BLUR_DP, DEFAULT_SHADOW_BLUR_DP),
            shadowOffsetDp = prefs.getInt(KEY_SHADOW_OFFSET_DP, DEFAULT_SHADOW_OFFSET_DP)
        )
    )

    fun write(editor: SharedPreferences.Editor, params: Params): SharedPreferences.Editor {
        val safe = sanitize(params)
        return editor
            .putInt(KEY_EFFECT, safe.effect)
            .putInt(KEY_COLOR_MODE, safe.colorMode)
            .putInt(KEY_GRADIENT_START, safe.gradientStart)
            .putInt(KEY_GRADIENT_END, safe.gradientEnd)
            .putInt(KEY_GLASS_ALPHA, safe.glassAlpha)
            .putInt(KEY_BLUR_PERCENT, safe.blurPercent)
            .putInt(KEY_BORDER_ALPHA, safe.borderAlpha)
            .putInt(KEY_SHADOW_ALPHA, safe.shadowAlpha)
            .putInt(KEY_SHADOW_BLUR_DP, safe.shadowBlurDp)
            .putInt(KEY_SHADOW_OFFSET_DP, safe.shadowOffsetDp)
    }

    fun resolvedGradientColors(
        params: Params,
        dynamicStart: Int,
        dynamicEnd: Int
    ): Pair<Int, Int> {
        val safe = sanitize(params)
        return if (safe.colorMode == COLOR_MODE_DYNAMIC) {
            sanitizeOpaqueColor(dynamicStart) to sanitizeOpaqueColor(dynamicEnd)
        } else {
            safe.gradientStart to safe.gradientEnd
        }
    }
}
