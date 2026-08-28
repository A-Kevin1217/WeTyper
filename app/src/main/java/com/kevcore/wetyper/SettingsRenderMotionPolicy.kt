package com.kevcore.wetyper

import android.content.SharedPreferences

/**
 * Fine-grained controls for the settings renderer and motion system.
 *
 * The two preset selectors remain the fast path. These parameters are independent controls
 * underneath them, with the legacy aggregate values used as a migration fallback.
 */
internal object SettingsRenderMotionPolicy {
    const val MIN_PERCENT = 60
    const val MAX_PERCENT = 140
    const val DEFAULT_PERCENT = 100

    const val KEY_RENDER_BLUR = "settings_render_blur_v1"
    const val KEY_RENDER_DETAIL = "settings_render_detail_v1"
    const val KEY_RENDER_REFRACTION = "settings_render_refraction_v1"
    const val KEY_RENDER_HIGHLIGHT = "settings_render_highlight_v1"
    const val KEY_MOTION_ENTRY = "settings_motion_entry_v1"
    const val KEY_MOTION_SETTLE = "settings_motion_settle_v1"
    const val KEY_MOTION_SPRING = "settings_motion_spring_v1"
    const val KEY_MOTION_STAGGER = "settings_motion_stagger_v1"

    data class Params(
        val renderBlur: Int = DEFAULT_PERCENT,
        val renderDetail: Int = DEFAULT_PERCENT,
        val renderRefraction: Int = DEFAULT_PERCENT,
        val renderHighlight: Int = DEFAULT_PERCENT,
        val motionEntry: Int = DEFAULT_PERCENT,
        val motionSettle: Int = DEFAULT_PERCENT,
        val motionSpring: Int = DEFAULT_PERCENT,
        val motionStagger: Int = DEFAULT_PERCENT
    )

    fun sanitize(params: Params): Params = params.copy(
        renderBlur = params.renderBlur.coerceIn(MIN_PERCENT, MAX_PERCENT),
        renderDetail = params.renderDetail.coerceIn(MIN_PERCENT, MAX_PERCENT),
        renderRefraction = params.renderRefraction.coerceIn(MIN_PERCENT, MAX_PERCENT),
        renderHighlight = params.renderHighlight.coerceIn(MIN_PERCENT, MAX_PERCENT),
        motionEntry = params.motionEntry.coerceIn(MIN_PERCENT, MAX_PERCENT),
        motionSettle = params.motionSettle.coerceIn(MIN_PERCENT, MAX_PERCENT),
        motionSpring = params.motionSpring.coerceIn(MIN_PERCENT, MAX_PERCENT),
        motionStagger = params.motionStagger.coerceIn(MIN_PERCENT, MAX_PERCENT)
    )

    fun read(prefs: SharedPreferences): Params {
        val legacyRender = prefs.getInt("settings_render_quality_fine_v1", DEFAULT_PERCENT)
            .coerceIn(MIN_PERCENT, MAX_PERCENT)
        val legacyMotion = prefs.getInt("settings_motion_fine_v1", DEFAULT_PERCENT)
            .coerceIn(MIN_PERCENT, MAX_PERCENT)
        return sanitize(
            Params(
                renderBlur = prefs.getInt(KEY_RENDER_BLUR, legacyRender),
                renderDetail = prefs.getInt(KEY_RENDER_DETAIL, legacyRender),
                renderRefraction = prefs.getInt(KEY_RENDER_REFRACTION, legacyRender),
                renderHighlight = prefs.getInt(KEY_RENDER_HIGHLIGHT, legacyRender),
                motionEntry = prefs.getInt(KEY_MOTION_ENTRY, legacyMotion),
                motionSettle = prefs.getInt(KEY_MOTION_SETTLE, legacyMotion),
                motionSpring = prefs.getInt(KEY_MOTION_SPRING, legacyMotion),
                motionStagger = prefs.getInt(KEY_MOTION_STAGGER, legacyMotion)
            )
        )
    }

    fun write(editor: SharedPreferences.Editor, params: Params): SharedPreferences.Editor {
        val safe = sanitize(params)
        return editor
            .putInt(KEY_RENDER_BLUR, safe.renderBlur)
            .putInt(KEY_RENDER_DETAIL, safe.renderDetail)
            .putInt(KEY_RENDER_REFRACTION, safe.renderRefraction)
            .putInt(KEY_RENDER_HIGHLIGHT, safe.renderHighlight)
            .putInt(KEY_MOTION_ENTRY, safe.motionEntry)
            .putInt(KEY_MOTION_SETTLE, safe.motionSettle)
            .putInt(KEY_MOTION_SPRING, safe.motionSpring)
            .putInt(KEY_MOTION_STAGGER, safe.motionStagger)
    }

    fun renderFine(params: Params): Int {
        val safe = sanitize(params)
        return weightedAverage(
            safe.renderBlur to 0.34f,
            safe.renderDetail to 0.26f,
            safe.renderRefraction to 0.22f,
            safe.renderHighlight to 0.18f
        )
    }

    fun motionFine(params: Params): Int {
        val safe = sanitize(params)
        return weightedAverage(
            safe.motionEntry to 0.28f,
            safe.motionSettle to 0.26f,
            safe.motionSpring to 0.28f,
            safe.motionStagger to 0.18f
        )
    }

    private fun weightedAverage(vararg values: Pair<Int, Float>): Int =
        values.sumOf { (value, weight) -> value * weight.toDouble() }
            .toInt()
            .coerceIn(MIN_PERCENT, MAX_PERCENT)
}
