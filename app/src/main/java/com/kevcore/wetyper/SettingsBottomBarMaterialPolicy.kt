package com.kevcore.wetyper

/** Compatibility facade for the global settings interface material policy. */
internal object SettingsBottomBarMaterialPolicy {
    const val EFFECT_FOLLOW_TONAL = 0
    const val EFFECT_FROSTED_GLASS = 1
    const val EFFECT_LIQUID_GLASS = 2

    enum class Renderer { FollowTonal, FrostedGlass, LiquidGlass }
    enum class BackgroundOwner { OuterContainer }
    enum class SelectionTreatment { Tonal, FrostedHighlight }

    data class Plan(
        val requestedEffect: Int,
        val renderer: Renderer,
        val backgroundOwner: BackgroundOwner,
        val selectionTreatment: SelectionTreatment,
        val drawOuterSurface: Boolean,
        val startDynamicAnimation: Boolean,
        val outerHazeSourceCount: Int,
        val visiblePanelBackgroundCount: Int,
        val selectedFillMaxAlpha: Float,
        val dynamicSelectionClippedToIndicatorShape: Boolean
    )

    data class GeometryTokens(
        val barHeightDp: Int,
        val outerCornerDp: Int,
        val horizontalInsetDp: Int,
        val verticalInsetDp: Int,
        val capsuleTopInsetDp: Int,
        val capsuleHeightDp: Int,
        val capsuleCornerDp: Int
    )

    fun sanitizeVisibleEffect(effect: Int): Int = when (effect) {
        EFFECT_FOLLOW_TONAL -> EFFECT_FOLLOW_TONAL
        EFFECT_FROSTED_GLASS -> EFFECT_FROSTED_GLASS
        EFFECT_LIQUID_GLASS -> EFFECT_LIQUID_GLASS
        else -> EFFECT_FOLLOW_TONAL
    }

    fun plan(effect: Int): Plan {
        val requested = sanitizeVisibleEffect(effect)
        val renderer = when (requested) {
            EFFECT_FROSTED_GLASS -> Renderer.FrostedGlass
            EFFECT_LIQUID_GLASS -> Renderer.LiquidGlass
            else -> Renderer.FollowTonal
        }
        return Plan(
            requestedEffect = requested,
            renderer = renderer,
            backgroundOwner = BackgroundOwner.OuterContainer,
            selectionTreatment = when (renderer) {
                Renderer.FollowTonal -> SelectionTreatment.Tonal
                Renderer.FrostedGlass -> SelectionTreatment.FrostedHighlight
                Renderer.LiquidGlass -> SelectionTreatment.FrostedHighlight
            },
            drawOuterSurface = true,
            startDynamicAnimation = false,
            outerHazeSourceCount = if (renderer == Renderer.FrostedGlass) 1 else 0,
            visiblePanelBackgroundCount = 1,
            selectedFillMaxAlpha = if (renderer == Renderer.FrostedGlass) 0.16f else 1f,
            dynamicSelectionClippedToIndicatorShape = false
        )
    }

    fun geometry(barHeightDp: Int, outerCornerDp: Int, horizontalInsetDp: Int, verticalInsetDp: Int): GeometryTokens {
        val safeBarHeight = barHeightDp.coerceAtLeast(1)
        val safeVerticalInset = verticalInsetDp.coerceIn(0, safeBarHeight / 2)
        val capsuleHeight = (safeBarHeight - 2 * safeVerticalInset).coerceAtLeast(1)
        val capsuleTopInset = safeVerticalInset
        val radiusByHeight = capsuleHeight / 2
        val radiusByParent = (outerCornerDp - safeVerticalInset / 2).coerceAtLeast(1)
        return GeometryTokens(
            barHeightDp = safeBarHeight,
            outerCornerDp = outerCornerDp.coerceAtLeast(1),
            horizontalInsetDp = horizontalInsetDp.coerceAtLeast(0),
            verticalInsetDp = safeVerticalInset,
            capsuleTopInsetDp = capsuleTopInset,
            capsuleHeightDp = capsuleHeight,
            capsuleCornerDp = minOf(radiusByHeight, radiusByParent).coerceAtLeast(1)
        )
    }
}
