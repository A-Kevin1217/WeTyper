package com.kevcore.wetyper

/**
 * Canonical material policy for every visible settings surface.
 *
 * The bottom-bar effect key is the only persisted selector; card glass is derived at runtime.
 */
internal object SettingsSurfaceMaterialPolicy {
    const val EFFECT_FOLLOW_SOLID = 0
    const val EFFECT_FROSTED_GLASS = 1

    enum class Renderer { FollowSolid, FrostedGlass }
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

    data class Plan(
        val requestedEffect: Int,
        val effectiveRenderer: Renderer,
        val usesHazeSource: Boolean,
        val usesDynamicPhase: Boolean,
        val maxHazeSourceCount: Int,
        val expensiveNestedHazeAllowed: Boolean,
        val primaryRenderer: Renderer,
        val secondaryRenderer: Renderer,
        val controlRenderer: Renderer
    )

    data class SceneDecision(
        val scene: Scene,
        val renderer: Renderer,
        val variant: Variant,
        val usesSharedHazeSource: Boolean,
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
        val allowBlur: Boolean
    )

    data class FrostedSurfaceOptics(
        val blurScale: Float,
        val surfaceTintAlpha: Float,
        val highlightAlpha: Float,
        val innerShadowRadiusDp: Float,
        val innerShadowAlpha: Float,
        val rimAlpha: Float,
        val sheenAlpha: Float,
        val touchBloomAlpha: Float
    )

    fun sanitize(effect: Int): Int = when (effect) {
        EFFECT_FROSTED_GLASS -> EFFECT_FROSTED_GLASS
        else -> EFFECT_FOLLOW_SOLID
    }

    fun sanitizeVisibleEffect(effect: Int): Int = sanitize(effect)

    fun cardGlassEnabledFor(effect: Int): Boolean = sanitizeVisibleEffect(effect) != EFFECT_FOLLOW_SOLID

    fun plan(effect: Int): Plan {
        val requested = sanitizeVisibleEffect(effect)
        val renderer = when (requested) {
            EFFECT_FROSTED_GLASS -> Renderer.FrostedGlass
            else -> Renderer.FollowSolid
        }
        val haze = renderer == Renderer.FrostedGlass
        return Plan(
            requestedEffect = requested,
            effectiveRenderer = renderer,
            usesHazeSource = haze,
            usesDynamicPhase = false,
            maxHazeSourceCount = if (haze) 1 else 0,
            expensiveNestedHazeAllowed = false,
            primaryRenderer = renderer,
            secondaryRenderer = renderer,
            controlRenderer = renderer
        )
    }

    fun sceneDecision(
        scene: Scene,
        effect: Int
    ): SceneDecision {
        val plan = plan(effect)
        val (renderer, variant) = when (scene) {
            Scene.PageBackground -> plan.effectiveRenderer to Variant.PageBackground
            Scene.PrimaryCard, Scene.ExpandableCard, Scene.SearchResult -> plan.primaryRenderer to Variant.PrimarySurface
            Scene.SecondaryOverlay, Scene.TopbarCapsule, Scene.StartupLoadingSurface -> plan.secondaryRenderer to Variant.SecondaryOverlay
            Scene.OperationFeedback, Scene.SearchLocationHighlight -> plan.controlRenderer to Variant.OperationFeedback
            Scene.FloatingBottomBar -> plan.effectiveRenderer to Variant.ControlSelection
        }
        return SceneDecision(
            scene = scene,
            renderer = renderer,
            variant = variant,
            usesSharedHazeSource = renderer == Renderer.FrostedGlass,
            startDynamicAnimation = false,
            followsDynamicColors = true,
            clipsToSceneShape = scene != Scene.StartupLoadingSurface,
            safeEquivalent = false
        )
    }

    fun sceneMatrix(effect: Int): List<SceneDecision> =
        Scene.entries.map { sceneDecision(it, effect) }

    fun contentDecision(
        scene: Scene,
        role: ContentRole,
        effect: Int,
        surfaceArgb: Int,
        onSurfaceArgb: Int,
        onSurfaceVariantArgb: Int,
        primaryArgb: Int,
        errorArgb: Int = primaryArgb
    ): ContentDecision {
        val sceneDecision = sceneDecision(scene, effect)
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
        surfaceArgb: Int,
        onSurfaceArgb: Int,
        onSurfaceVariantArgb: Int,
        primaryArgb: Int,
        errorArgb: Int = primaryArgb
    ): List<ContentDecision> = Scene.entries.flatMap { scene ->
        ContentRole.entries.map { role ->
            contentDecision(scene, role, effect, surfaceArgb, onSurfaceArgb, onSurfaceVariantArgb, primaryArgb, errorArgb)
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
            },
            shadowDp = if (variant == Variant.SecondaryOverlay || variant == Variant.PageBackground) 0 else theme.cardShadowDp,
            fallbackSurfaceAlpha = when (renderer) {
                Renderer.FollowSolid -> 1.00f
                Renderer.FrostedGlass -> if (variant == Variant.SecondaryOverlay) minOf(0.46f, theme.glassFallbackAlpha) else theme.glassFallbackAlpha
            }.coerceIn(0f, 1f),
            blurRadiusDp = blurRadiusDp,
            allowBlur = renderer == Renderer.FrostedGlass && blurRadiusDp > 0
        )
    }

    fun frostedSurfaceOptics(
        tokens: Tokens,
        quality: Int,
        isLight: Boolean,
        interactionProgress: Float = 0f
    ): FrostedSurfaceOptics {
        val tier = quality.coerceIn(0, 2)
        val interaction = interactionProgress.coerceIn(0f, 1f)
        val secondary = tokens.variant == Variant.SecondaryOverlay || tokens.variant == Variant.OperationFeedback
        return FrostedSurfaceOptics(
            blurScale = when (tier) {
                0 -> 0.82f
                1 -> 0.88f
                else -> 0.94f
            },
            surfaceTintAlpha = ((if (secondary) 0.116f else 0.092f) + interaction * 0.010f)
                .coerceAtMost(if (isLight) 0.142f else 0.174f),
            highlightAlpha = (tokens.highlightAlpha + when (tier) {
                0 -> 0.022f
                1 -> 0.040f
                else -> 0.054f
            }).coerceAtMost(if (isLight) 0.235f else 0.175f),
            innerShadowRadiusDp = if (secondary) 3.4f else 4.2f,
            innerShadowAlpha = (if (isLight) 0.095f else 0.150f) + interaction * 0.010f,
            rimAlpha = (when (tier) {
                0 -> 0.070f
                1 -> 0.100f
                else -> 0.128f
            } + interaction * 0.020f).coerceAtMost(if (isLight) 0.160f else 0.135f),
            sheenAlpha = (when (tier) {
                0 -> 0.038f
                1 -> 0.056f
                else -> 0.072f
            } + interaction * 0.016f).coerceAtMost(if (isLight) 0.092f else 0.070f),
            touchBloomAlpha = if (tier == 0) 0.040f else 0.064f
        )
    }
}
