package com.kevcore.wetyper

/** Compatibility facade for the global settings interface material policy. */
internal object SettingsBottomBarMaterialPolicy {
    const val EFFECT_FOLLOW_TONAL = 0
    const val EFFECT_FROSTED_GLASS = 1
    const val EFFECT_LIQUID_GLASS = 2
    const val EFFECT_DYNAMIC_GLOW = 3

    enum class Renderer { FollowTonal, FrostedGlass, LiquidGlass, DynamicGlow }
    enum class BackgroundOwner { OuterContainer, LiquidRenderer }
    enum class SelectionTreatment { Tonal, FrostedHighlight, LiquidLens, ClippedGlow }

    data class Capabilities(
        val backdropAvailable: Boolean,
        val renderEffectAvailable: Boolean,
        val runtimeShaderAvailable: Boolean,
        val highQualityAllowed: Boolean
    ) {
        constructor(
            backdropAvailable: Boolean,
            refractionAvailable: Boolean,
            highQualityAllowed: Boolean
        ) : this(
            backdropAvailable = backdropAvailable,
            renderEffectAvailable = refractionAvailable,
            runtimeShaderAvailable = refractionAvailable,
            highQualityAllowed = highQualityAllowed
        )
    }

    data class Plan(
        val requestedEffect: Int,
        val renderer: Renderer,
        val backgroundOwner: BackgroundOwner,
        val selectionTreatment: SelectionTreatment,
        val drawOuterSurface: Boolean,
        val drawLiquidSurface: Boolean,
        val startDynamicAnimation: Boolean,
        val degradedFromLiquid: Boolean,
        val liquidBackdropOwnerCount: Int,
        val outerBackdropOwnerCount: Int,
        val visiblePanelBackgroundCount: Int,
        val usesHiddenTabsSamplingBackdrop: Boolean,
        val selectedFillMaxAlpha: Float,
        val dynamicSelectionClippedToIndicatorShape: Boolean
    )

    data class GeometryTokens(
        val barHeightDp: Int,
        val outerCornerDp: Int,
        val horizontalInsetDp: Int,
        val verticalInsetDp: Int,
        val capsuleCornerDp: Int
    )

    fun plan(effect: Int, capabilities: Capabilities, visible: Boolean, enabled: Boolean): Plan {
        val requested = effect.coerceIn(EFFECT_FOLLOW_TONAL, EFFECT_DYNAMIC_GLOW)
        val liquidSupported = capabilities.backdropAvailable &&
            capabilities.renderEffectAvailable &&
            capabilities.runtimeShaderAvailable &&
            capabilities.highQualityAllowed
        val renderer = when (requested) {
            EFFECT_FROSTED_GLASS -> Renderer.FrostedGlass
            EFFECT_LIQUID_GLASS -> if (liquidSupported) Renderer.LiquidGlass else Renderer.FrostedGlass
            EFFECT_DYNAMIC_GLOW -> Renderer.DynamicGlow
            else -> Renderer.FollowTonal
        }
        val liquid = renderer == Renderer.LiquidGlass
        val dynamic = renderer == Renderer.DynamicGlow
        return Plan(
            requestedEffect = requested,
            renderer = renderer,
            backgroundOwner = if (liquid) BackgroundOwner.LiquidRenderer else BackgroundOwner.OuterContainer,
            selectionTreatment = when (renderer) {
                Renderer.FollowTonal -> SelectionTreatment.Tonal
                Renderer.FrostedGlass -> SelectionTreatment.FrostedHighlight
                Renderer.LiquidGlass -> SelectionTreatment.LiquidLens
                Renderer.DynamicGlow -> SelectionTreatment.ClippedGlow
            },
            drawOuterSurface = !liquid,
            drawLiquidSurface = liquid,
            startDynamicAnimation = dynamic && visible && enabled,
            degradedFromLiquid = requested == EFFECT_LIQUID_GLASS && !liquidSupported,
            liquidBackdropOwnerCount = if (liquid) 1 else 0,
            outerBackdropOwnerCount = if (liquid) 0 else 1,
            visiblePanelBackgroundCount = 1,
            // Selection samples the same visible bar backdrop directly; no hidden duplicate tab
            // content tree is required, so there is exactly one icon/text owner.
            usesHiddenTabsSamplingBackdrop = false,
            selectedFillMaxAlpha = when (renderer) {
                Renderer.FrostedGlass -> 0.16f
                Renderer.DynamicGlow -> 0.00f
                Renderer.LiquidGlass -> 0.10f
                Renderer.FollowTonal -> 1f
            },
            dynamicSelectionClippedToIndicatorShape = dynamic
        )
    }

    data class LiquidVisualModel(
        val active: Boolean,
        val blurDp: Float,
        val curvatureDp: Float,
        val chromaticAberration: Boolean,
        val edgeAlpha: Float,
        val innerHighlightAlpha: Float
    )

    fun liquidVisualModel(
        velocityItemsPerSecond: Float,
        interactionProgress: Float,
        quality: Int,
        visible: Boolean,
        reduceMotion: Boolean
    ): LiquidVisualModel {
        val tier = quality.coerceIn(0, 2)
        val active = visible && !reduceMotion
        // Selection response is rendered only as bounded horizontal position plus optical edge
        // energy. No out-of-plane rotation, scale lift, or vertical response exists.
        val progress = if (active) interactionProgress.coerceIn(0f, 1f) else 0f
        val horizontalSpeed = if (active) kotlin.math.abs(velocityItemsPerSecond.coerceIn(-4f, 4f)) / 4f else 0f
        val edgeResponse = progress * horizontalSpeed
        return LiquidVisualModel(
            active = active,
            blurDp = when (tier) { 0 -> 7f; 1 -> 11f; else -> 14f },
            curvatureDp = when (tier) { 0 -> 14f; 1 -> 22f; else -> 28f },
            chromaticAberration = tier >= 1,
            edgeAlpha = (when (tier) { 0 -> 0.34f; 1 -> 0.46f; else -> 0.56f } + 0.06f * edgeResponse).coerceAtMost(0.62f),
            innerHighlightAlpha = (when (tier) { 0 -> 0.12f; 1 -> 0.18f; else -> 0.24f } + 0.04f * edgeResponse).coerceAtMost(0.28f)
        )
    }

    fun geometry(barHeightDp: Int, outerCornerDp: Int, horizontalInsetDp: Int, verticalInsetDp: Int): GeometryTokens {
        val safeBarHeight = barHeightDp.coerceAtLeast(1)
        val safeVerticalInset = verticalInsetDp.coerceIn(0, safeBarHeight / 2)
        val innerHeight = (safeBarHeight - 2 * safeVerticalInset).coerceAtLeast(1)
        val radiusByHeight = innerHeight / 2
        val radiusByParent = (outerCornerDp - safeVerticalInset / 2).coerceAtLeast(1)
        return GeometryTokens(
            barHeightDp = safeBarHeight,
            outerCornerDp = outerCornerDp.coerceAtLeast(1),
            horizontalInsetDp = horizontalInsetDp.coerceAtLeast(0),
            verticalInsetDp = safeVerticalInset,
            capsuleCornerDp = minOf(radiusByHeight, radiusByParent).coerceAtLeast(1)
        )
    }
}
