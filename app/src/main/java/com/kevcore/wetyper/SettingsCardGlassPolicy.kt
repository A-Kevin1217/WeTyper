package com.kevcore.wetyper

import android.content.SharedPreferences
import kotlin.math.roundToInt

/**
 * Independent optical controls for frosted settings cards.
 *
 * These values describe the material itself and deliberately do not inherit the global render
 * quality preset. Rendering quality controls sampling and scheduling; this policy controls what
 * the glass should look like.
 */
internal object SettingsCardGlassPolicy {
    const val MIN_PERCENT = 0
    const val MAX_PERCENT = 100

    const val KEY_BLUR = "settings_card_glass_blur_v1"
    const val KEY_TINT = "settings_card_glass_tint_v1"
    const val KEY_TEMPERATURE = "settings_card_glass_temperature_v1"
    const val KEY_BACKGROUND_SOFTNESS = "settings_card_glass_background_softness_v1"
    const val KEY_HIGHLIGHT = "settings_card_glass_highlight_v1"
    const val KEY_BORDER = "settings_card_glass_border_v1"
    const val KEY_SHADOW = "settings_card_glass_shadow_v1"
    const val KEY_NOISE = "settings_card_glass_noise_v1"

    data class Params(
        val blur: Int = 48,
        val tint: Int = 38,
        val temperature: Int = 42,
        val backgroundSoftness: Int = 30,
        val highlight: Int = 30,
        val border: Int = 34,
        val shadow: Int = 22,
        val noise: Int = 8
    )

    fun sanitize(params: Params): Params = params.copy(
        blur = params.blur.coerceIn(MIN_PERCENT, MAX_PERCENT),
        tint = params.tint.coerceIn(MIN_PERCENT, MAX_PERCENT),
        temperature = params.temperature.coerceIn(MIN_PERCENT, MAX_PERCENT),
        backgroundSoftness = params.backgroundSoftness.coerceIn(MIN_PERCENT, MAX_PERCENT),
        highlight = params.highlight.coerceIn(MIN_PERCENT, MAX_PERCENT),
        border = params.border.coerceIn(MIN_PERCENT, MAX_PERCENT),
        shadow = params.shadow.coerceIn(MIN_PERCENT, MAX_PERCENT),
        noise = params.noise.coerceIn(MIN_PERCENT, MAX_PERCENT)
    )

    fun read(prefs: SharedPreferences): Params = sanitize(
        Params(
            blur = prefs.getInt(KEY_BLUR, Params().blur),
            tint = prefs.getInt(KEY_TINT, Params().tint),
            temperature = prefs.getInt(KEY_TEMPERATURE, Params().temperature),
            backgroundSoftness = prefs.getInt(
                KEY_BACKGROUND_SOFTNESS,
                Params().backgroundSoftness
            ),
            highlight = prefs.getInt(KEY_HIGHLIGHT, Params().highlight),
            border = prefs.getInt(KEY_BORDER, Params().border),
            shadow = prefs.getInt(KEY_SHADOW, Params().shadow),
            noise = prefs.getInt(KEY_NOISE, Params().noise)
        )
    )

    fun write(
        editor: SharedPreferences.Editor,
        params: Params
    ): SharedPreferences.Editor {
        val safe = sanitize(params)
        return editor
            .putInt(KEY_BLUR, safe.blur)
            .putInt(KEY_TINT, safe.tint)
            .putInt(KEY_TEMPERATURE, safe.temperature)
            .putInt(KEY_BACKGROUND_SOFTNESS, safe.backgroundSoftness)
            .putInt(KEY_HIGHLIGHT, safe.highlight)
            .putInt(KEY_BORDER, safe.border)
            .putInt(KEY_SHADOW, safe.shadow)
            .putInt(KEY_NOISE, safe.noise)
    }

    fun blurRadiusDp(params: Params): Float =
        lerp(10f, 26f, sanitize(params).blur)

    fun tintAlpha(params: Params): Float =
        lerp(0.035f, 0.16f, sanitize(params).tint)

    fun temperatureBias(params: Params): Float =
        ((sanitize(params).temperature - 50) / 50f).coerceIn(-1f, 1f)

    fun backgroundSoftnessAlpha(params: Params): Float =
        lerp(0.04f, 0.18f, sanitize(params).backgroundSoftness)

    fun highlightAlpha(params: Params): Float =
        lerp(0f, 0.12f, sanitize(params).highlight)

    fun borderAlpha(params: Params): Float =
        lerp(0.025f, 0.16f, sanitize(params).border)

    fun shadowAlpha(params: Params): Float =
        lerp(0f, 0.20f, sanitize(params).shadow)

    fun shadowElevationDp(params: Params): Int =
        lerp(0f, 4f, sanitize(params).shadow).roundToInt()

    fun noiseFactor(params: Params): Float =
        lerp(0f, 0.012f, sanitize(params).noise)

    fun fallbackAlpha(params: Params): Float {
        val safe = sanitize(params)
        return (tintAlpha(safe) + backgroundSoftnessAlpha(safe) * 0.68f)
            .coerceIn(0.08f, 0.28f)
    }

    private fun lerp(start: Float, end: Float, percent: Int): Float =
        start + (end - start) * (percent.coerceIn(MIN_PERCENT, MAX_PERCENT) / 100f)
}
