package com.kevcore.wetyper

import kotlin.math.min

/**
 * Resolves user-owned expanded-candidate corner settings against the measured host geometry.
 *
 * The default corner for each independent surface is its shape baseline. Values up to that
 * baseline retain the existing dp behavior; values above it interpolate toward the geometric
 * half-height/half-short-side cap. Consequently the maximum setting is an exact circle for a
 * square control and an exact capsule for a long row, without changing either view's bounds.
 */
internal object ExpandedCandidateCornerPolicy {
    const val MAX_SETTING = 128f

    enum class Shape { Fixed, CompactCircle, LongPill }

    data class Resolution(val radiusPx: Float, val shape: Shape, val measured: Boolean)

    fun resolve(
        region: ExpandedCandidateIdentityPolicy.Region?,
        configuredDp: Float,
        baselineDp: Float,
        density: Float,
        widthPx: Int,
        heightPx: Int
    ): Resolution {
        val safeDensity = density.takeIf { it.isFinite() && it > 0f } ?: 1f
        val configured = configuredDp.takeIf(Float::isFinite)?.coerceIn(0f, MAX_SETTING) ?: 0f
        val fixedRadius = configured * safeDensity
        if (!isAdaptiveRegion(region)) return Resolution(fixedRadius, Shape.Fixed, widthPx > 0 && heightPx > 0)
        if (widthPx <= 0 || heightPx <= 0) return Resolution(fixedRadius, Shape.Fixed, false)

        val cap = min(widthPx, heightPx) / 2f
        val baseline = baselineDp.takeIf(Float::isFinite)?.coerceIn(0f, MAX_SETTING) ?: 0f
        val baselinePx = min(baseline * safeDensity, cap)
        val radius = when {
            configured <= 0f -> 0f
            baseline <= 0f -> cap * (configured / MAX_SETTING)
            configured <= baseline -> min(configured * safeDensity, cap)
            else -> {
                val progress = ((configured - baseline) / (MAX_SETTING - baseline)).coerceIn(0f, 1f)
                baselinePx + (cap - baselinePx) * progress
            }
        }.coerceIn(0f, cap)
        val shape = if (maxOf(widthPx, heightPx).toFloat() / min(widthPx, heightPx).toFloat() <= 1.35f) {
            Shape.CompactCircle
        } else {
            Shape.LongPill
        }
        return Resolution(radius, shape, true)
    }

    fun isAdaptiveRegion(region: ExpandedCandidateIdentityPolicy.Region?): Boolean = region in setOf(
        ExpandedCandidateIdentityPolicy.Region.PinyinRail,
        ExpandedCandidateIdentityPolicy.Region.PinyinItem,
        ExpandedCandidateIdentityPolicy.Region.StrokeItem,
        ExpandedCandidateIdentityPolicy.Region.ModeControls,
        ExpandedCandidateIdentityPolicy.Region.DeleteKey
    )
}
