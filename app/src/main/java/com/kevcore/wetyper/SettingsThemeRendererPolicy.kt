package com.kevcore.wetyper

/**
 * Renderer-level acceptance tokens for the settings shell.
 *
 * The values are intentionally not just color aliases: Material 3 keeps roomier,
 * rounder cards while MIUI X uses denser, flatter cards with quicker rebound.
 * This pure policy lets unit tests protect the dual renderer contract without
 * depending on Compose runtime.
 */
internal object SettingsThemeRendererPolicy {
    const val ENGINE_MATERIAL3 = 0
    const val ENGINE_MIUI_X = 1

    enum class Renderer { Material3, MiuiX }

    data class Tokens(
        val renderer: Renderer,
        val cardCornerDp: Int,
        val softCardCornerDp: Int,
        val emphasisCardCornerDp: Int,
        val secondaryOverlayCornerDp: Int,
        val controlCornerDp: Int,
        val smallControlCornerDp: Int,
        val horizontalPaddingDp: Int,
        val verticalPaddingDp: Int,
        val dialogHorizontalPaddingDp: Int,
        val dialogVerticalPaddingDp: Int,
        val sectionSpacingDp: Int,
        val sectionTitleStartPaddingDp: Int,
        val sectionTitleTopPaddingDp: Int,
        val sectionTitleBottomPaddingDp: Int,
        val sectionTitleSizeSp: Int,
        val segmentedHeightDp: Int,
        val segmentedCornerDp: Int,
        val segmentedHorizontalPaddingDp: Int,
        val segmentedVerticalPaddingDp: Int,
        val surfaceAlpha: Float,
        val softSurfaceAlpha: Float,
        val glassTintAlpha: Float,
        val glassFallbackAlpha: Float,
        val glassBlurDp: Int,
        val bottomBarCornerDp: Int,
        val bottomIndicatorCornerDp: Int,
        val bottomBarOutlineAlpha: Float,
        val cardShadowDp: Int,
        val sectionSpringDampingRatio: Float,
        val sectionSpringStiffness: Float,
        val pageEnterDurationMs: Int,
        val pageEnterOffsetDivisor: Int,
        val sectionStaggerMs: Int,
        val sectionInitialScale: Float,
        val bottomReboundFastDampingRatio: Float,
        val bottomReboundFastStiffness: Float,
        val bottomReboundSlowDampingRatio: Float,
        val bottomReboundSlowStiffness: Float
    )

    fun rendererFor(engine: Int): Renderer =
        when (engine) {
            ENGINE_MIUI_X -> Renderer.MiuiX
            else -> Renderer.Material3
        }

    fun tokensFor(engine: Int): Tokens = when (rendererFor(engine)) {
        Renderer.Material3 -> Tokens(
            renderer = Renderer.Material3,
            cardCornerDp = 28,
            softCardCornerDp = 22,
            emphasisCardCornerDp = 32,
            secondaryOverlayCornerDp = 24,
            controlCornerDp = 18,
            smallControlCornerDp = 12,
            horizontalPaddingDp = 12,
            verticalPaddingDp = 5,
            dialogHorizontalPaddingDp = 20,
            dialogVerticalPaddingDp = 16,
            sectionSpacingDp = 14,
            sectionTitleStartPaddingDp = 24,
            sectionTitleTopPaddingDp = 0,
            sectionTitleBottomPaddingDp = 8,
            sectionTitleSizeSp = 13,
            segmentedHeightDp = 42,
            segmentedCornerDp = 14,
            segmentedHorizontalPaddingDp = 12,
            segmentedVerticalPaddingDp = 10,
            surfaceAlpha = 1.0f,
            softSurfaceAlpha = 0.30f,
            glassTintAlpha = 0.46f,
            glassFallbackAlpha = 0.88f,
            glassBlurDp = 20,
            bottomBarCornerDp = 32,
            bottomIndicatorCornerDp = 28,
            bottomBarOutlineAlpha = 0.10f,
            cardShadowDp = 1,
            sectionSpringDampingRatio = 0.86f,
            sectionSpringStiffness = 360f,
            pageEnterDurationMs = 210,
            pageEnterOffsetDivisor = 9,
            sectionStaggerMs = 22,
            sectionInitialScale = 0.972f,
            bottomReboundFastDampingRatio = 0.50f,
            bottomReboundFastStiffness = 980f,
            bottomReboundSlowDampingRatio = 0.86f,
            bottomReboundSlowStiffness = 900f
        )
        Renderer.MiuiX -> Tokens(
            renderer = Renderer.MiuiX,
            cardCornerDp = 16,
            softCardCornerDp = 14,
            emphasisCardCornerDp = 20,
            secondaryOverlayCornerDp = 14,
            controlCornerDp = 12,
            smallControlCornerDp = 8,
            horizontalPaddingDp = 8,
            verticalPaddingDp = 2,
            dialogHorizontalPaddingDp = 16,
            dialogVerticalPaddingDp = 14,
            sectionSpacingDp = 10,
            sectionTitleStartPaddingDp = 20,
            sectionTitleTopPaddingDp = 4,
            sectionTitleBottomPaddingDp = 10,
            sectionTitleSizeSp = 15,
            segmentedHeightDp = 38,
            segmentedCornerDp = 12,
            segmentedHorizontalPaddingDp = 10,
            segmentedVerticalPaddingDp = 8,
            surfaceAlpha = 0.98f,
            softSurfaceAlpha = 0.56f,
            glassTintAlpha = 0.10f,
            glassFallbackAlpha = 0.46f,
            glassBlurDp = 14,
            bottomBarCornerDp = 18,
            bottomIndicatorCornerDp = 12,
            bottomBarOutlineAlpha = 0.24f,
            cardShadowDp = 0,
            sectionSpringDampingRatio = 0.78f,
            sectionSpringStiffness = 460f,
            pageEnterDurationMs = 175,
            pageEnterOffsetDivisor = 12,
            sectionStaggerMs = 16,
            sectionInitialScale = 0.985f,
            bottomReboundFastDampingRatio = 0.40f,
            bottomReboundFastStiffness = 1280f,
            bottomReboundSlowDampingRatio = 0.74f,
            bottomReboundSlowStiffness = 1080f
        )
    }

    fun bottomReboundDampingRatio(engine: Int, fastRelease: Boolean): Float =
        tokensFor(engine).let { if (fastRelease) it.bottomReboundFastDampingRatio else it.bottomReboundSlowDampingRatio }

    fun bottomReboundStiffness(engine: Int, fastRelease: Boolean): Float =
        tokensFor(engine).let { if (fastRelease) it.bottomReboundFastStiffness else it.bottomReboundSlowStiffness }

}
