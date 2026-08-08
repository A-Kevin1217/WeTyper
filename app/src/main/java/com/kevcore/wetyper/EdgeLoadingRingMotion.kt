package com.kevcore.wetyper

import kotlin.math.PI
import kotlin.math.cos

/** Allocation-free frame math for the small edge progress ring. */
internal object EdgeLoadingRingMotion {
    data class Frame(val startDegrees: Float, val sweepDegrees: Float)

    fun indeterminateFrame(elapsedMillis: Long, quality: Int, reduceMotion: Boolean): Frame {
        if (reduceMotion) return Frame(startDegrees = -90f, sweepDegrees = 96f)
        val period = when (quality.coerceIn(0, 2)) {
            0 -> 1_520L
            1 -> 1_320L
            else -> 1_180L
        }
        val phase = ((elapsedMillis % period).toDouble() / period.toDouble()).toFloat()
        // Raised-cosine phase is value- and slope-continuous at the loop seam. The second harmonic
        // changes angular velocity while the same phase expands and contracts the visible arc.
        val pulse = (0.5 - 0.5 * cos(phase * 2.0 * PI)).toFloat()
        val easedPulse = pulse * pulse * (3f - 2f * pulse)
        val sweep = 54f + 212f * easedPulse
        val rotation = 360f * phase + 25f * kotlin.math.sin(phase * 2f * PI.toFloat())
        return Frame(startDegrees = rotation - sweep * 0.18f - 90f, sweepDegrees = sweep)
    }

    fun monotonicProgress(previous: Float, reported: Float): Float =
        maxOf(previous.coerceIn(0f, 1f), reported.coerceIn(0f, 1f))

    fun fingerBoundProgress(reported: Float): Float = reported.coerceIn(0f, 1f)

    fun boundedHoldProgress(elapsedNanos: Long, thresholdMillis: Long): Float {
        if (thresholdMillis <= 0L) return 1f
        return (elapsedNanos.coerceAtLeast(0L).toDouble() /
            (thresholdMillis * 1_000_000L).toDouble()).toFloat().coerceIn(0f, 1f)
    }
}
