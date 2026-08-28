package com.kevcore.wetyper

import android.content.SharedPreferences

/**
 * Independent controls for the floating bottom bar's sampled liquid-glass material.
 *
 * These values intentionally stay separate from the page-card and global renderer controls:
 * the bar is a moving overlay with its own blur, edge, highlight and interaction response.
 */
internal object FloatingBottomBarGlassPolicy {
    const val MIN_PERCENT = 0
    const val MAX_PERCENT = 100

    const val KEY_BLUR = "settings_bottom_bar_glass_blur_v1"
    const val KEY_TINT = "settings_bottom_bar_glass_tint_v1"
    const val KEY_COLOR = "settings_bottom_bar_glass_color_v1"
    const val KEY_HIGHLIGHT = "settings_bottom_bar_glass_highlight_v1"
    const val KEY_EDGE = "settings_bottom_bar_glass_edge_v1"
    const val KEY_SHADOW = "settings_bottom_bar_glass_shadow_v1"
    const val KEY_INDICATOR = "settings_bottom_bar_glass_indicator_v1"
    const val KEY_INDICATOR_SOFTNESS = "settings_bottom_bar_glass_indicator_softness_v1"
    const val KEY_REFRACTION = "settings_bottom_bar_glass_refraction_v1"
    const val KEY_CAPSULE_STRETCH = "settings_bottom_bar_glass_capsule_stretch_v1"
    const val KEY_CAPSULE_PRESS = "settings_bottom_bar_glass_capsule_press_v1"
    const val KEY_HIGHLIGHT_FOLLOW = "settings_bottom_bar_glass_highlight_follow_v1"
    const val KEY_PANEL_ELASTICITY = "settings_bottom_bar_glass_panel_elasticity_v1"
    const val KEY_RESPONSE = "settings_bottom_bar_glass_response_v1"
    const val KEY_DAMPING = "settings_bottom_bar_glass_damping_v1"

    const val DEFAULT_BLUR = 72
    const val DEFAULT_TINT = 18
    const val DEFAULT_COLOR = 12
    const val DEFAULT_HIGHLIGHT = 62
    const val DEFAULT_EDGE = 72
    const val DEFAULT_SHADOW = 22
    const val DEFAULT_INDICATOR = 78
    const val DEFAULT_INDICATOR_SOFTNESS = 54
    const val DEFAULT_REFRACTION = 46
    const val DEFAULT_CAPSULE_STRETCH = 58
    const val DEFAULT_CAPSULE_PRESS = 48
    const val DEFAULT_HIGHLIGHT_FOLLOW = 72
    const val DEFAULT_PANEL_ELASTICITY = 55
    const val DEFAULT_RESPONSE = 58
    const val DEFAULT_DAMPING = 100

    data class Params(
        val blur: Int = DEFAULT_BLUR,
        val tint: Int = DEFAULT_TINT,
        val color: Int = DEFAULT_COLOR,
        val highlight: Int = DEFAULT_HIGHLIGHT,
        val edge: Int = DEFAULT_EDGE,
        val shadow: Int = DEFAULT_SHADOW,
        val indicator: Int = DEFAULT_INDICATOR,
        val indicatorSoftness: Int = DEFAULT_INDICATOR_SOFTNESS,
        val refraction: Int = DEFAULT_REFRACTION,
        val capsuleStretch: Int = DEFAULT_CAPSULE_STRETCH,
        val capsulePress: Int = DEFAULT_CAPSULE_PRESS,
        val highlightFollow: Int = DEFAULT_HIGHLIGHT_FOLLOW,
        val panelElasticity: Int = DEFAULT_PANEL_ELASTICITY,
        val response: Int = DEFAULT_RESPONSE,
        val damping: Int = DEFAULT_DAMPING
    )

    fun sanitize(params: Params): Params = params.copy(
        blur = params.blur.coerceIn(MIN_PERCENT, MAX_PERCENT),
        tint = params.tint.coerceIn(MIN_PERCENT, MAX_PERCENT),
        color = params.color.coerceIn(MIN_PERCENT, MAX_PERCENT),
        highlight = params.highlight.coerceIn(MIN_PERCENT, MAX_PERCENT),
        edge = params.edge.coerceIn(MIN_PERCENT, MAX_PERCENT),
        shadow = params.shadow.coerceIn(MIN_PERCENT, MAX_PERCENT),
        indicator = params.indicator.coerceIn(MIN_PERCENT, MAX_PERCENT),
        indicatorSoftness = params.indicatorSoftness.coerceIn(MIN_PERCENT, MAX_PERCENT),
        refraction = params.refraction.coerceIn(MIN_PERCENT, MAX_PERCENT),
        capsuleStretch = params.capsuleStretch.coerceIn(MIN_PERCENT, MAX_PERCENT),
        capsulePress = params.capsulePress.coerceIn(MIN_PERCENT, MAX_PERCENT),
        highlightFollow = params.highlightFollow.coerceIn(MIN_PERCENT, MAX_PERCENT),
        panelElasticity = params.panelElasticity.coerceIn(MIN_PERCENT, MAX_PERCENT),
        response = params.response.coerceIn(MIN_PERCENT, MAX_PERCENT),
        damping = params.damping.coerceIn(MIN_PERCENT, MAX_PERCENT)
    )

    fun read(prefs: SharedPreferences): Params = sanitize(
        Params(
            blur = prefs.getInt(KEY_BLUR, DEFAULT_BLUR),
            tint = prefs.getInt(KEY_TINT, DEFAULT_TINT),
            color = prefs.getInt(KEY_COLOR, DEFAULT_COLOR),
            highlight = prefs.getInt(KEY_HIGHLIGHT, DEFAULT_HIGHLIGHT),
            edge = prefs.getInt(KEY_EDGE, DEFAULT_EDGE),
            shadow = prefs.getInt(KEY_SHADOW, DEFAULT_SHADOW),
            indicator = prefs.getInt(KEY_INDICATOR, DEFAULT_INDICATOR),
            indicatorSoftness = prefs.getInt(KEY_INDICATOR_SOFTNESS, DEFAULT_INDICATOR_SOFTNESS),
            refraction = prefs.getInt(KEY_REFRACTION, DEFAULT_REFRACTION),
            capsuleStretch = prefs.getInt(KEY_CAPSULE_STRETCH, DEFAULT_CAPSULE_STRETCH),
            capsulePress = prefs.getInt(KEY_CAPSULE_PRESS, DEFAULT_CAPSULE_PRESS),
            highlightFollow = prefs.getInt(KEY_HIGHLIGHT_FOLLOW, DEFAULT_HIGHLIGHT_FOLLOW),
            panelElasticity = prefs.getInt(KEY_PANEL_ELASTICITY, DEFAULT_PANEL_ELASTICITY),
            response = prefs.getInt(KEY_RESPONSE, DEFAULT_RESPONSE),
            damping = prefs.getInt(KEY_DAMPING, DEFAULT_DAMPING)
        )
    )

    fun write(editor: SharedPreferences.Editor, params: Params): SharedPreferences.Editor {
        val safe = sanitize(params)
        return editor
            .putInt(KEY_BLUR, safe.blur)
            .putInt(KEY_TINT, safe.tint)
            .putInt(KEY_COLOR, safe.color)
            .putInt(KEY_HIGHLIGHT, safe.highlight)
            .putInt(KEY_EDGE, safe.edge)
            .putInt(KEY_SHADOW, safe.shadow)
            .putInt(KEY_INDICATOR, safe.indicator)
            .putInt(KEY_INDICATOR_SOFTNESS, safe.indicatorSoftness)
            .putInt(KEY_REFRACTION, safe.refraction)
            .putInt(KEY_CAPSULE_STRETCH, safe.capsuleStretch)
            .putInt(KEY_CAPSULE_PRESS, safe.capsulePress)
            .putInt(KEY_HIGHLIGHT_FOLLOW, safe.highlightFollow)
            .putInt(KEY_PANEL_ELASTICITY, safe.panelElasticity)
            .putInt(KEY_RESPONSE, safe.response)
            .putInt(KEY_DAMPING, safe.damping)
    }

    fun blurRadiusDp(params: Params): Float =
        lerp(8f, 36f, sanitize(params).blur / 100f)

    fun tintAlpha(params: Params): Float =
        lerp(0.12f, 0.48f, sanitize(params).tint / 100f)

    fun colorBlendAlpha(params: Params): Float =
        lerp(0f, 0.24f, sanitize(params).color / 100f)

    fun highlightAlpha(params: Params): Float =
        lerp(0.18f, 0.86f, sanitize(params).highlight / 100f)

    fun edgeAlpha(params: Params): Float =
        lerp(0.24f, 0.88f, sanitize(params).edge / 100f)

    fun shadowAlpha(params: Params): Float =
        lerp(0.04f, 0.28f, sanitize(params).shadow / 100f)

    fun indicatorAlpha(params: Params): Float =
        lerp(0.08f, 0.34f, sanitize(params).indicator / 100f)

    fun indicatorSoftnessAlpha(params: Params): Float =
        lerp(0.35f, 1f, sanitize(params).indicatorSoftness / 100f)

    fun refractionFactor(params: Params): Float =
        lerp(0f, 1f, sanitize(params).refraction / 100f)

    fun capsuleStretchScaleX(params: Params): Float =
        lerp(1.04f, 1.30f, sanitize(params).capsuleStretch / 100f)

    fun capsulePressedScaleY(params: Params): Float =
        lerp(0.99f, 0.93f, sanitize(params).capsulePress / 100f)

    fun highlightFollowFactor(params: Params): Float =
        lerp(0.25f, 1f, sanitize(params).highlightFollow / 100f)

    fun panelElasticityFactor(params: Params): Float =
        sanitize(params).panelElasticity / 100f

    fun responseStiffness(params: Params): Float =
        lerp(560f, 1320f, sanitize(params).response / 100f)

    fun dampingRatio(params: Params): Float =
        lerp(0.82f, 1f, sanitize(params).damping / 100f)

    private fun lerp(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction.coerceIn(0f, 1f)
}
