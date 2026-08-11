package com.kevcore.wetyper

/** Independent persisted blur domains for Settings wallpaper and material surfaces. */
internal object SettingsBlurPreferencePolicy {
    const val DEFAULT_BACKGROUND_BLUR_PERCENT = 0
    const val DEFAULT_CARD_BLUR_PERCENT = 50

    fun sanitizePercent(value: Int): Int = value.coerceIn(0, 100)

    private fun qualityScale(quality: Int): Float = when (quality.coerceIn(0, 2)) {
        0 -> 0.72f
        1 -> 1.0f
        else -> 1.18f
    }

    private fun blurCeiling(quality: Int): Int = when (quality.coerceIn(0, 2)) {
        0 -> 14
        1 -> 24
        else -> 30
    }

    /** One-time compatibility mapping from the former three-level card blur preset. */
    fun cardPercentFromLegacyPreset(preset: Int): Int = when (preset.coerceIn(0, 2)) {
        0 -> 25
        2 -> 85
        else -> DEFAULT_CARD_BLUR_PERCENT
    }

    fun cardBlurDp(baseBlurDp: Int, percent: Int, qualityScale: Float = 1f): Int {
        if (percent <= 0) return 0
        val normalized = sanitizePercent(percent) / 50f
        return (baseBlurDp.coerceAtLeast(1) * normalized * qualityScale.coerceAtLeast(0.25f))
            .toInt().coerceIn(1, 72)
    }

    fun materialBlurDp(baseBlurDp: Int, percent: Int, renderQuality: Int): Int {
        if (percent <= 0) return 0
        val normalized = sanitizePercent(percent) / 50f
        val perceptual = if (normalized <= 1f) normalized else 1f + ((normalized - 1f) * 0.42f)
        return (baseBlurDp.coerceAtLeast(1) * perceptual * qualityScale(renderQuality))
            .toInt().coerceIn(1, blurCeiling(renderQuality))
    }

    fun chromeBlurDp(baseBlurDp: Int, renderQuality: Int): Int =
        (baseBlurDp.coerceAtLeast(1) * qualityScale(renderQuality))
            .toInt().coerceIn(1, blurCeiling(renderQuality))
}
