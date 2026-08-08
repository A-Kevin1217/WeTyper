package com.kevcore.wetyper

/** One-way ownership contract for the settings wallpaper and its consumers. */
internal object SettingsBackgroundSamplingPolicy {
    const val DEFAULT_BLUR_PERCENT = 0

    enum class Layer { PristineWallpaper, PageBlurOutput, MaterialConsumer }

    fun sanitizeBlurPercent(value: Int): Int = value.coerceIn(0, 100)

    fun shouldRenderPageBlur(explicitOrDefaultPercent: Int, hasWallpaper: Boolean): Boolean =
        hasWallpaper && sanitizeBlurPercent(explicitOrDefaultPercent) > 0

    /** Only pristine wallpaper can feed page blur; composed material is a terminal consumer. */
    fun maySample(source: Layer, consumer: Layer): Boolean = when (consumer) {
        Layer.PageBlurOutput -> source == Layer.PristineWallpaper
        Layer.MaterialConsumer -> source == Layer.PageBlurOutput || source == Layer.PristineWallpaper
        Layer.PristineWallpaper -> false
    }
}
