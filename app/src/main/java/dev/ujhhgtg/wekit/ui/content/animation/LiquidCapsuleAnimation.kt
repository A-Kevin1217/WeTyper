package dev.ujhhgtg.wekit.ui.content.animation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Interruptible, velocity-preserving edge physics for the liquid capsule. */
class LiquidCapsuleAnimation(
    private val animationScope: CoroutineScope
 ) {
    var leftEdge by mutableFloatStateOf(0f)
        private set
    var rightEdge by mutableFloatStateOf(0f)
        private set
    var verticalScale by mutableFloatStateOf(1f)
        private set

    val edgeSpread: Float
        get() = (leftEdge + rightEdge).coerceAtLeast(0f)

    val edgeAsymmetry: Float
        get() = rightEdge - leftEdge

    val edgeVelocity: Float
        get() = max(abs(leftVelocity), abs(rightVelocity))

    private var responseStiffness = 900f
    private var dampingRatio = 1f
    private var targetLeftEdge = 0f
    private var targetRightEdge = 0f
    private var targetVerticalScale = 1f
    private var leftStiffnessFactor = 0.82f
    private var rightStiffnessFactor = 0.82f
    private var leftVelocity = 0f
    private var rightVelocity = 0f
    private var verticalVelocity = 0f
    private var animationJob: Job? = null

    fun updateConfig(stiffness: Float, damping: Float) {
        responseStiffness = stiffness.takeIf(Float::isFinite)?.coerceIn(120f, 1_800f) ?: 900f
        dampingRatio = damping.takeIf(Float::isFinite)?.coerceIn(0.5f, 1f) ?: 1f
    }

    fun updateTargets(
        visualValue: Float,
        tabWidthPx: Float,
        pointerVelocityPxPerSecond: Float,
        stretchScaleX: Float,
        pressedScaleY: Float,
        moving: Boolean
    ) {
        val width = tabWidthPx.takeIf { it.isFinite() && it > 0f } ?: 0f
        if (!moving || width == 0f) {
            settle()
            return
        }

        val safeValue = visualValue.takeIf(Float::isFinite) ?: 0f
        val segmentProgress = (safeValue - floor(safeValue)).coerceIn(0f, 1f)
        val bridgeProgress = sin(segmentProgress * PI).toFloat().coerceIn(0f, 1f)
        val extraWidth = (stretchScaleX - 1f).coerceIn(0f, 0.85f) * width * bridgeProgress
        val baseEdge = extraWidth * 0.5f
        val physicalVelocity = pointerVelocityPxPerSecond.takeIf(Float::isFinite) ?: 0f
        val speedExtension = min(width * 0.18f, abs(physicalVelocity) * 0.045f) * bridgeProgress
        val leadingExtension = speedExtension * 0.74f
        val trailingExtension = speedExtension * 0.32f

        if (physicalVelocity >= 0f) {
            targetLeftEdge = baseEdge + trailingExtension
            targetRightEdge = baseEdge + leadingExtension
            leftStiffnessFactor = 0.78f
            rightStiffnessFactor = 1.08f
        } else {
            targetLeftEdge = baseEdge + leadingExtension
            targetRightEdge = baseEdge + trailingExtension
            leftStiffnessFactor = 1.08f
            rightStiffnessFactor = 0.78f
        }

        val compression = (1f - pressedScaleY).coerceIn(0f, 0.2f) * bridgeProgress
        targetVerticalScale = 1f - compression
        ensureAnimation()
    }

    fun settle() {
        targetLeftEdge = 0f
        targetRightEdge = 0f
        targetVerticalScale = 1f
        leftStiffnessFactor = 0.9f
        rightStiffnessFactor = 0.9f
        ensureAnimation()
    }

    private fun ensureAnimation() {
        if (animationJob?.isActive == true) return
        animationJob = animationScope.launch {
            val owner = coroutineContext[Job]
            var lastFrameNanos = 0L
            try {
                while (true) {
                    val frameNanos = withFrameNanos { it }
                    val deltaSeconds = if (lastFrameNanos == 0L) {
                        1f / 120f
                    } else {
                        ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                            .coerceIn(1f / 240f, 1f / 30f)
                    }
                    lastFrameNanos = frameNanos

                    val leftStep = integrateCapsuleSpring(
                        leftEdge - targetLeftEdge, leftVelocity, deltaSeconds,
                        responseStiffness * leftStiffnessFactor, dampingRatio
                    )
                    val rightStep = integrateCapsuleSpring(
                        rightEdge - targetRightEdge, rightVelocity, deltaSeconds,
                        responseStiffness * rightStiffnessFactor, dampingRatio
                    )
                    val verticalStep = integrateCapsuleSpring(
                        verticalScale - targetVerticalScale, verticalVelocity, deltaSeconds,
                        responseStiffness * 0.82f, dampingRatio
                    )

                    leftEdge = (targetLeftEdge + leftStep.displacement).coerceAtLeast(0f)
                    leftVelocity = leftStep.velocity
                    rightEdge = (targetRightEdge + rightStep.displacement).coerceAtLeast(0f)
                    rightVelocity = rightStep.velocity
                    verticalScale = targetVerticalScale + verticalStep.displacement
                    verticalVelocity = verticalStep.velocity

                    val settled =
                        abs(leftEdge - targetLeftEdge) < 0.15f &&
                            abs(rightEdge - targetRightEdge) < 0.15f &&
                            abs(verticalScale - targetVerticalScale) < 0.001f &&
                            edgeVelocity < 1.5f &&
                            abs(verticalVelocity) < 0.01f
                    if (settled) {
                        leftEdge = targetLeftEdge
                        rightEdge = targetRightEdge
                        verticalScale = targetVerticalScale
                        leftVelocity = 0f
                        rightVelocity = 0f
                        verticalVelocity = 0f
                        break
                    }
                }
            } finally {
                if (animationJob == owner) animationJob = null
            }
        }
    }
}

private data class CapsuleSpringFrame(val displacement: Float, val velocity: Float)

private fun integrateCapsuleSpring(
    displacement: Float,
    velocity: Float,
    deltaSeconds: Float,
    stiffness: Float,
    dampingRatio: Float
 ): CapsuleSpringFrame {
    if (!displacement.isFinite() || !velocity.isFinite()) {
        return CapsuleSpringFrame(0f, 0f)
    }

    val angularFrequency = sqrt(stiffness.coerceAtLeast(1f).toDouble())
    val damping = dampingRatio.coerceIn(0.01f, 1f).toDouble()
    val elapsed = deltaSeconds.coerceIn(0f, 1f / 30f).toDouble()
    val x = displacement.toDouble()
    val v = velocity.toDouble()

    if (damping >= 0.9995) {
        val coefficient = v + angularFrequency * x
        val decay = exp(-angularFrequency * elapsed)
        return CapsuleSpringFrame(
            ((x + coefficient * elapsed) * decay).toFloat(),
            ((v - angularFrequency * coefficient * elapsed) * decay).toFloat()
        )
    }

    val dampedFrequency = angularFrequency * sqrt((1.0 - damping * damping).coerceAtLeast(1e-6))
    val coefficient = (damping * angularFrequency * x + v) / dampedFrequency
    val phase = dampedFrequency * elapsed
    val decay = exp(-damping * angularFrequency * elapsed)
    val cosine = cos(phase)
    val sine = sin(phase)
    val nextDisplacement = decay * (x * cosine + coefficient * sine)
    val nextVelocity = (
        -damping * angularFrequency * (x * cosine + coefficient * sine) -
            x * dampedFrequency * sine +
            coefficient * dampedFrequency * cosine
        ) * decay
    return CapsuleSpringFrame(nextDisplacement.toFloat(), nextVelocity.toFloat())
}
