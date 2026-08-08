package com.kevcore.wetyper

/** Independent persisted blur domains for Settings wallpaper and material surfaces. */
internal object SettingsBlurPreferencePolicy {
    const val DEFAULT_BACKGROUND_BLUR_PERCENT = 0
    const val DEFAULT_CARD_BLUR_PERCENT = 50

    fun sanitizePercent(value: Int): Int = value.coerceIn(0, 100)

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
}
