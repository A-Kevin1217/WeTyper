package com.kevcore.wetyper

/**
 * Canonical material policy for every visible settings surface.
 *
 * The legacy bottom-bar key is intentionally still the persisted canonical key;
 * card glass is now derived compatibility state only.
 */
internal object SettingsSurfaceMaterialPolicy {
    const val EFFECT_FOLLOW_SOLID = 0
    const val EFFECT_FROSTED_GLASS = 1
    const val EFFECT_LIQUID_GLASS = 2
    const val EFFECT_DYNAMIC_GLOW = 3

    enum class Renderer { FollowSolid, FrostedGlass, LiquidGlass, DynamicGlow }
    enum class Variant { PrimarySurface, SecondaryOverlay, ControlSelection, PageBackground, OperationFeedback }
    enum class SurfaceLayer { Background, Primary, Secondary, Control, Feedback }
    enum class Scene {
        PageBackground,
        PrimaryCard,
        ExpandableCard,
        SecondaryOverlay,
        TopbarCapsule,
        FloatingBottomBar,
        SearchResult,
        SearchLocationHighlight,
        StartupLoadingSurface,
        OperationFeedback
    }

    enum class ContentRole {
        Title,
        Body,
        SupportingText,
        Icon,
        Button,
        Switch,
        Slider,
        SegmentedOption,
        TextInput,
        Divider,
        SelectedState,
        DisabledState,
        PressedState,
        Preview,
        ProgressRing,
        SearchResult,
        SearchHighlight
    }

    data class Capabilities(
        val backdropAvailable: Boolean,
        val renderEffectAvailable: Boolean,
        val runtimeShaderAvailable: Boolean,
        val highQualityAllowed: Boolean,
        val singleSharedBackdropAvailable: Boolean = false,
        val interacting: Boolean = false,
        val scrolling: Boolean = false
    )

    data class Plan(
        val requestedEffect: Int,
        val effectiveRenderer: Renderer,
        val degradedFromLiquid: Boolean,
        val usesHazeSource: Boolean,
        val usesLiquidLens: Boolean,
        val usesDynamicPhase: Boolean,
        val maxBackdropSourceCount: Int,
        val expensiveNestedBackdropAllowed: Boolean,
        val primaryRenderer: Renderer,
        val secondaryRenderer: Renderer,
        val controlRenderer: Renderer
    )

    data class SceneDecision(
        val scene: Scene,
        val renderer: Renderer,
        val variant: Variant,
        val usesSharedBackdrop: Boolean,
        val mayOwnLiquidLens: Boolean,
        val startDynamicAnimation: Boolean,
        val followsDynamicColors: Boolean,
        val clipsToSceneShape: Boolean,
        val safeEquivalent: Boolean
    )

    data class ContentDecision(
        val scene: Scene,
        val role: ContentRole,
        val renderer: Renderer,
        val foregroundArgb: Int,
        val containerArgb: Int,
        val contrastRatio: Double,
        val usesFixedWhite: Boolean,
        val usesFixedBlack: Boolean,
        val blurOrDistortCriticalContent: Boolean,
        val disabledStillDiscernible: Boolean,
        val respondsToMaterialEffect: Boolean
    )

    data class Tokens(
        val variant: Variant,
        val layer: SurfaceLayer,
        val cornerRadiusDp: Int,
        val borderAlpha: Float,
        val highlightAlpha: Float,
        val shadowDp: Int,
        val fallbackSurfaceAlpha: Float,
        val blurRadiusDp: Int,
        val allowBlur: Boolean,
        val allowLens: Boolean
    )

    data class DynamicGlowMotion(
        val active: Boolean,
        val primaryX: Float,
        val primaryY: Float,
        val secondaryX: Float,
        val secondaryY: Float,
        val ambientAlpha: Float,
        val secondaryTintAlpha: Float,
        val capsuleAlpha: Float,
        val drawSecondary: Boolean,
        val drawSpecularEdge: Boolean
    )

    /** Allocation-free visual state for bounded, non-directional material drift. */
    fun dynamicGlowMotion(
        phaseRadians: Float,
        quality: Int,
        visible: Boolean,
        reduceMotion: Boolean,
        secondarySurface: Boolean = false
    ): DynamicGlowMotion {
        val tier = quality.coerceIn(0, 2)
        val active = visible && !reduceMotion && tier > 0
        val phase = if (active) phaseRadians else (Math.PI * 0.42).toFloat()
        return DynamicGlowMotion(
            active = active,
            primaryX = (0.50f + 0.31f * kotlin.math.sin(phase * 0.83f)).coerceIn(0.12f, 0.88f),
            primaryY = (0.46f + 0.22f * kotlin.math.cos(phase * 1.13f)).coerceIn(0.18f, 0.78f),
            secondaryX = (0.50f + 0.34f * kotlin.math.cos(phase * 0.61f + 1.2f)).coerceIn(0.12f, 0.88f),
            secondaryY = (0.54f + 0.20f * kotlin.math.sin(phase * 1.37f + 0.7f)).coerceIn(0.22f, 0.82f),
            ambientAlpha = when (tier) { 0 -> 0.12f; 1 -> 0.18f; else -> 0.23f },
            // Secondary surfaces retain a stronger sampled surface tint to protect text contrast
            // while the two moving highlights remain visible above it.
            secondaryTintAlpha = if (secondarySurface) 0.36f else 0.15f,
            capsuleAlpha = when (tier) { 0 -> 0.40f; 1 -> 0.47f; else -> 0.53f },
            drawSecondary = tier >= 1,
            drawSpecularEdge = tier == 2
        )
    }

    fun sanitize(effect: Int): Int = effect.coerceIn(EFFECT_FOLLOW_SOLID, EFFECT_DYNAMIC_GLOW)

    fun sanitizeVisibleEffect(effect: Int): Int = when (sanitize(effect)) {
        EFFECT_FOLLOW_SOLID -> EFFECT_FOLLOW_SOLID
        else -> EFFECT_FROSTED_GLASS
    }

    fun migrateCanonicalEffect(legacyBottomEffect: Int?, legacyCardGlassEnabled: Boolean?): Int {
        legacyBottomEffect?.let { return sanitizeVisibleEffect(it) }
        return if (legacyCardGlassEnabled == true) EFFECT_FROSTED_GLASS else EFFECT_FOLLOW_SOLID
    }

    fun legacyCardGlassEnabledFor(effect: Int): Boolean = sanitizeVisibleEffect(effect) != EFFECT_FOLLOW_SOLID

    fun plan(effect: Int, capabilities: Capabilities): Plan {
        val requested = sanitizeVisibleEffect(effect)
        val renderer = when (requested) {
            EFFECT_FROSTED_GLASS -> Renderer.FrostedGlass
            else -> Renderer.FollowSolid
        }
        val haze = renderer == Renderer.FrostedGlass
        return Plan(
            requestedEffect = requested,
            effectiveRenderer = renderer,
            degradedFromLiquid = false,
            usesHazeSource = haze,
            usesLiquidLens = false,
            usesDynamicPhase = false,
            maxBackdropSourceCount = if (haze) 1 else 0,
            expensiveNestedBackdropAllowed = false,
            primaryRenderer = renderer,
            secondaryRenderer = renderer,
            controlRenderer = renderer
        )
    }

    fun sceneDecision(
        scene: Scene,
        effect: Int,
        capabilities: Capabilities,
        visible: Boolean = true,
        reduceMotion: Boolean = false
    ): SceneDecision {
        val plan = plan(effect, capabilities)
        val (renderer, variant, mayOwnLens) = when (scene) {
            Scene.PageBackground -> Triple(plan.effectiveRenderer, Variant.PageBackground, false)
            Scene.PrimaryCard, Scene.ExpandableCard, Scene.SearchResult -> Triple(
                plan.primaryRenderer,
                Variant.PrimarySurface,
                false
            )
            Scene.SecondaryOverlay, Scene.TopbarCapsule, Scene.StartupLoadingSurface, Scene.OperationFeedback -> Triple(plan.secondaryRenderer, Variant.SecondaryOverlay, false)
            Scene.SearchLocationHighlight -> Triple(plan.controlRenderer, Variant.OperationFeedback, false)
            Scene.FloatingBottomBar -> Triple(plan.effectiveRenderer, Variant.ControlSelection, false)
        }
        val sharedBackdrop = renderer == Renderer.FrostedGlass
        return SceneDecision(
            scene = scene,
            renderer = renderer,
            variant = variant,
            usesSharedBackdrop = sharedBackdrop,
            mayOwnLiquidLens = mayOwnLens,
            startDynamicAnimation = false,
            followsDynamicColors = true,
            // The platform/startup logo keeps its complete safe-zone artwork. Card/dialog scenes
            // clip their own material, but the loading artwork must never inherit a card mask.
            clipsToSceneShape = scene != Scene.StartupLoadingSurface,
            safeEquivalent = sanitize(effect) != sanitizeVisibleEffect(effect)
        )
    }

    fun sceneMatrix(effect: Int, capabilities: Capabilities, visible: Boolean = true, reduceMotion: Boolean = false): List<SceneDecision> =
        Scene.entries.map { sceneDecision(it, effect, capabilities, visible, reduceMotion) }


    fun contentDecision(
        scene: Scene,
        role: ContentRole,
        effect: Int,
        capabilities: Capabilities,
        surfaceArgb: Int,
        onSurfaceArgb: Int,
        onSurfaceVariantArgb: Int,
        primaryArgb: Int,
        errorArgb: Int = primaryArgb,
        visible: Boolean = true,
        reduceMotion: Boolean = false
    ): ContentDecision {
        val sceneDecision = sceneDecision(scene, effect, capabilities, visible, reduceMotion)
        val base = when (role) {
            ContentRole.Title, ContentRole.Body, ContentRole.TextInput, ContentRole.Preview -> onSurfaceArgb
            ContentRole.SupportingText, ContentRole.Icon, ContentRole.Divider -> onSurfaceVariantArgb
            ContentRole.Button, ContentRole.Switch, ContentRole.Slider, ContentRole.SegmentedOption,
            ContentRole.SelectedState, ContentRole.PressedState, ContentRole.ProgressRing, ContentRole.SearchHighlight -> primaryArgb
            ContentRole.DisabledState -> blendArgb(onSurfaceVariantArgb, surfaceArgb, 0.46)
            ContentRole.SearchResult -> onSurfaceArgb
        }
        val minimum = when (role) {
            ContentRole.DisabledState, ContentRole.Divider -> 2.25
            ContentRole.Icon, ContentRole.SupportingText -> 3.0
            else -> 4.5
        }
        val foreground = ensureContrastArgb(base, surfaceArgb, minimum)
        return ContentDecision(
            scene = scene,
            role = role,
            renderer = sceneDecision.renderer,
            foregroundArgb = foreground,
            containerArgb = surfaceArgb,
            contrastRatio = contrastRatio(foreground, surfaceArgb),
            usesFixedWhite = (foreground and 0x00FFFFFF) == 0x00FFFFFF,
            usesFixedBlack = (foreground and 0x00FFFFFF) == 0x000000,
            blurOrDistortCriticalContent = false,
            disabledStillDiscernible = role != ContentRole.DisabledState || contrastRatio(foreground, surfaceArgb) >= 2.25,
            respondsToMaterialEffect = sanitize(effect) == EFFECT_FOLLOW_SOLID || sceneDecision.renderer != Renderer.FollowSolid
        )
    }

    fun contentMatrix(
        effect: Int,
        capabilities: Capabilities,
        surfaceArgb: Int,
        onSurfaceArgb: Int,
        onSurfaceVariantArgb: Int,
        primaryArgb: Int,
        errorArgb: Int = primaryArgb,
        visible: Boolean = true,
        reduceMotion: Boolean = false
    ): List<ContentDecision> = Scene.entries.flatMap { scene ->
        ContentRole.entries.map { role ->
            contentDecision(scene, role, effect, capabilities, surfaceArgb, onSurfaceArgb, onSurfaceVariantArgb, primaryArgb, errorArgb, visible, reduceMotion)
        }
    }

    private fun channel(value: Int, shift: Int): Double {
        val c = ((value shr shift) and 0xFF) / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }

    private fun luminanceArgb(argb: Int): Double = 0.2126 * channel(argb, 16) + 0.7152 * channel(argb, 8) + 0.0722 * channel(argb, 0)

    fun contrastRatio(foregroundArgb: Int, backgroundArgb: Int): Double {
        val a = luminanceArgb(foregroundArgb)
        val b = luminanceArgb(backgroundArgb)
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun blendArgb(foregroundArgb: Int, backgroundArgb: Int, foregroundFraction: Double): Int {
        val f = foregroundFraction.coerceIn(0.0, 1.0)
        fun mix(shift: Int): Int {
            val fg = (foregroundArgb shr shift) and 0xFF
            val bg = (backgroundArgb shr shift) and 0xFF
            return (bg + (fg - bg) * f).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }

    fun ensureContrastArgb(preferredArgb: Int, backgroundArgb: Int, minimumRatio: Double): Int {
        if (contrastRatio(preferredArgb, backgroundArgb) >= minimumRatio) return preferredArgb
        val bgLum = luminanceArgb(backgroundArgb)
        val target = if (bgLum >= 0.5) 0xFF111214.toInt() else 0xFFF4F7FA.toInt()
        var best = preferredArgb
        for (step in 1..12) {
            val candidate = blendArgb(target, preferredArgb, step / 12.0)
            best = candidate
            if (contrastRatio(candidate, backgroundArgb) >= minimumRatio) break
        }
        return best
    }

    fun tokens(
        variant: Variant,
        engine: Int,
        renderer: Renderer,
        heightDp: Int = 0,
        materialBlurPercent: Int = SettingsBlurPreferencePolicy.DEFAULT_CARD_BLUR_PERCENT,
        renderQuality: Int = 1
    ): Tokens {
        val theme = SettingsThemeRendererPolicy.tokensFor(engine)
        val radiusByHeight = if (heightDp > 0) (heightDp / 2).coerceAtLeast(1) else Int.MAX_VALUE
        val baseRadius = when (variant) {
            Variant.PageBackground -> 1
            Variant.PrimarySurface -> theme.cardCornerDp
            Variant.SecondaryOverlay -> theme.secondaryOverlayCornerDp
            Variant.ControlSelection -> minOf(theme.controlCornerDp, radiusByHeight)
            Variant.OperationFeedback -> minOf(theme.controlCornerDp, radiusByHeight)
        }.coerceAtLeast(1)
        val layer = when (variant) {
            Variant.PageBackground -> SurfaceLayer.Background
            Variant.PrimarySurface -> SurfaceLayer.Primary
            Variant.SecondaryOverlay -> SurfaceLayer.Secondary
            Variant.ControlSelection -> SurfaceLayer.Control
            Variant.OperationFeedback -> SurfaceLayer.Feedback
        }
        val blurRadiusDp = SettingsBlurPreferencePolicy.materialBlurDp(when (variant) {
            Variant.PageBackground -> theme.glassBlurDp
            Variant.PrimarySurface -> theme.glassBlurDp
            // Primary cards, expanded content, and secondary/dialog surfaces deliberately
            // consume one material-strength token. Geometry may differ; material may not.
            Variant.SecondaryOverlay -> theme.glassBlurDp
            Variant.ControlSelection -> (theme.glassBlurDp * 0.35f).toInt().coerceAtLeast(1)
            Variant.OperationFeedback -> (theme.glassBlurDp * 0.45f).toInt().coerceAtLeast(1)
        }, materialBlurPercent, renderQuality)
        return Tokens(
            variant = variant,
            layer = layer,
            cornerRadiusDp = baseRadius,
            borderAlpha = when (variant) {
                Variant.PageBackground -> 0.00f
                Variant.PrimarySurface -> 0.12f
                Variant.SecondaryOverlay -> 0.10f
                Variant.ControlSelection -> 0.16f
                Variant.OperationFeedback -> 0.18f
            },
            highlightAlpha = when (renderer) {
                Renderer.FollowSolid -> 0.00f
                Renderer.FrostedGlass -> if (variant == Variant.SecondaryOverlay || variant == Variant.OperationFeedback) 0.08f else 0.14f
                Renderer.LiquidGlass -> if (variant == Variant.SecondaryOverlay || variant == Variant.OperationFeedback) 0.08f else 0.14f
                Renderer.DynamicGlow -> 0.00f
            },
            shadowDp = if (variant == Variant.SecondaryOverlay || variant == Variant.PageBackground) 0 else theme.cardShadowDp,
            fallbackSurfaceAlpha = when (renderer) {
                Renderer.FollowSolid -> 1.00f
                Renderer.FrostedGlass -> if (variant == Variant.SecondaryOverlay) minOf(0.46f, theme.glassFallbackAlpha) else theme.glassFallbackAlpha
                Renderer.LiquidGlass -> if (variant == Variant.SecondaryOverlay) minOf(0.46f, theme.glassFallbackAlpha) else theme.glassFallbackAlpha
                Renderer.DynamicGlow -> 1.00f
            }.coerceIn(0f, 1f),
            blurRadiusDp = blurRadiusDp,
            allowBlur = renderer == Renderer.FrostedGlass && blurRadiusDp > 0,
            allowLens = false
        )
    }
}
