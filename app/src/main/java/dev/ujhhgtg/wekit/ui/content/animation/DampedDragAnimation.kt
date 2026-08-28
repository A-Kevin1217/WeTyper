// SPDX-License-Identifier: GPL-3.0-only
package dev.ujhhgtg.wekit.ui.content.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** Display-synchronised, interruptible spring used by the liquid-glass capsule. */
class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    private val valueRange: ClosedRange<Float>,
    private val visibilityThreshold: Float,
    private val initialScale: Float,
    private val pressedScale: Float,
    responseStiffness: Float = 1000f,
    dampingRatio: Float = 1f,
    private val canDrag: (Offset) -> Boolean = { true },
    private val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit,
    private val onDragStopped: DampedDragAnimation.() -> Unit,
    private val onDragCancelled: DampedDragAnimation.() -> Unit = onDragStopped,
    private val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit,
    private val onTap: DampedDragAnimation.() -> Unit = {},
    private val onLongPress: DampedDragAnimation.() -> Boolean = { false }
 ) {
    private val safeResponseStiffness = responseStiffness.coerceIn(120f, 1800f)
    private val safeDampingRatio = dampingRatio.coerceIn(0.5f, 1f)
    private val pressSpec = spring<Float>(
        dampingRatio = 1f,
        stiffness = (safeResponseStiffness * 1.15f).coerceIn(700f, 1200f),
        visibilityThreshold = 0.001f
    )
    private val scaleXSpec = spring<Float>(
        dampingRatio = 0.6f,
        stiffness = (safeResponseStiffness * 0.33f).coerceIn(220f, 360f),
        visibilityThreshold = 0.001f
    )
    private val scaleYSpec = spring<Float>(
        dampingRatio = 0.7f,
        stiffness = (safeResponseStiffness * 0.33f).coerceIn(220f, 360f),
        visibilityThreshold = 0.001f
    )

    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private var positionJob: Job? = null
    private var pressJob: Job? = null
    private var releaseJob: Job? = null
    private var positionValue by mutableFloatStateOf(initialValue.coerceIn(valueRange))
    private var visualVelocityValue by mutableFloatStateOf(0f)
    private var pointerVelocityValue by mutableFloatStateOf(0f)
    private var releaseVelocityValue by mutableFloatStateOf(0f)
    private var positionVelocity = 0f
    private var visualVelocityRate = 0f
    @Volatile
    private var requestedTargetValue = positionValue

    var isDragging by mutableStateOf(false)
        private set

    val value: Float get() = positionValue
    val targetValue: Float get() = requestedTargetValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = visualVelocityValue
    val positionVelocityPerSecond: Float get() = positionVelocity
    val pointerVelocityPxPerSecond: Float get() = pointerVelocityValue
    val releaseVelocityPxPerSecond: Float get() = releaseVelocityValue

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop
        val touchSlopSquared = touchSlop * touchSlop
        val longPressTimeoutMillis = viewConfiguration.longPressTimeoutMillis
        val inputSize = size

        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            val trackedPointerId = down.id
            val downPosition = down.position
            val velocityTracker = VelocityTracker().apply {
                addPosition(down.uptimeMillis, down.position)
            }
            var movedBeyondTouchSlop = false
            var longPressTriggered = false
            var longPressConsumed = false
            var pointerIsActive = true
            var gestureCancelled = false

            beginGesture()
            pointerVelocityValue = 0f
            releaseVelocityValue = 0f
            isDragging = true
            onDragStarted(down.position)
            press()

            val longPressJob = animationScope.launch {
                delay(longPressTimeoutMillis)
                if (!movedBeyondTouchSlop && pointerIsActive) {
                    longPressTriggered = true
                    longPressConsumed = onLongPress()
                }
            }

            try {
                while (pointerIsActive) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    // Keep the gesture bound to the first pointer. Transferring to a second
                    // finger produces a discontinuous position and stale release velocity.
                    val change = event.changes.firstOrNull { it.id == trackedPointerId }
                    if (change == null) {
                        gestureCancelled = true
                        break
                    }

                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    pointerVelocityValue = velocityTracker.calculateVelocity().x

                    if (change.changedToUpIgnoreConsumed()) {
                        releaseVelocityValue = pointerVelocityValue
                        pointerIsActive = false
                        break
                    }

                    val displacement = change.position - downPosition
                    if (!movedBeyondTouchSlop) {
                        movedBeyondTouchSlop =
                            displacement.x * displacement.x + displacement.y * displacement.y >
                                touchSlopSquared
                        if (movedBeyondTouchSlop) longPressJob.cancel()
                    }

                    if (!longPressConsumed && movedBeyondTouchSlop) {
                        val dragAmount = change.positionChange()
                        if (dragAmount != Offset.Zero &&
                            canDrag(change.position) &&
                            canDrag(change.previousPosition)
                        ) {
                            onDrag(inputSize, dragAmount)
                            change.consume()
                        }
                    }
                }

                longPressJob.cancel()
                isDragging = false
                if (gestureCancelled) {
                    releaseVelocityValue = 0f
                    onDragCancelled()
                } else if (!longPressConsumed) {
                    onDragStopped()
                    if (!longPressTriggered && !movedBeyondTouchSlop) onTap()
                }
                release()
            } catch (_: CancellationException) {
                longPressJob.cancel()
                isDragging = false
                releaseVelocityValue = 0f
                if (!longPressConsumed) onDragCancelled()
                release()
            }
        }
    }

    fun press() {
        releaseJob?.cancel()
        pressJob?.cancel()
        pressJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            launch(start = CoroutineStart.UNDISPATCHED) {
                pressProgressAnimation.animateTo(1f, pressSpec)
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                scaleXAnimation.animateTo(pressedScale, scaleXSpec)
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                scaleYAnimation.animateTo(pressedScale, scaleYSpec)
            }
        }
    }

    /** Captures the presented value so a new gesture can interrupt an active spring. */
    fun beginGesture() {
        releaseJob?.cancel()
        releaseJob = null
        positionJob?.cancel()
        positionJob = null
        positionValue = positionValue.coerceIn(valueRange)
        positionVelocity = positionVelocity.takeIf(Float::isFinite) ?: 0f
        requestedTargetValue = positionValue
    }

    /** Position, press, and both scale axes start settling on the same frame. */
    fun release() {
        pressJob?.cancel()
        releaseJob?.cancel()
        releaseJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            launch(start = CoroutineStart.UNDISPATCHED) {
                pressProgressAnimation.animateTo(0f, pressSpec)
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                scaleXAnimation.animateTo(initialScale, scaleXSpec)
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                scaleYAnimation.animateTo(initialScale, scaleYSpec)
            }
        }
    }

    fun updateValue(value: Float) {
        requestedTargetValue = value.coerceIn(valueRange)
        ensurePositionAnimation()
    }

    /** Direct manipulation path used while the capsule is attached to the pointer. */
    fun snapToValue(value: Float, velocityPerSecond: Float = 0f) {
        positionJob?.cancel()
        positionJob = null
        val safeValue = value.takeIf(Float::isFinite)?.coerceIn(valueRange) ?: positionValue
        val safeVelocity = velocityPerSecond.takeIf(Float::isFinite) ?: 0f
        requestedTargetValue = safeValue
        positionValue = safeValue
        positionVelocity = safeVelocity
        visualVelocityValue = safeVelocity.coerceIn(-12f, 12f)
        visualVelocityRate = 0f
    }

    fun animateToValue(
        value: Float,
        initialVelocity: Float? = null,
        animatePress: Boolean = true,
    ) {
        requestedTargetValue = value.coerceIn(valueRange)
        if (initialVelocity != null) {
            positionVelocity = initialVelocity.takeIf(Float::isFinite) ?: 0f
        }
        if (animatePress) press()
        ensurePositionAnimation()
        if (animatePress) release()
    }

    private fun ensurePositionAnimation() {
        if (positionJob?.isActive == true) return
        positionJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            val owner = coroutineContext[Job]
            var lastFrameNanos = 0L
            try {
                while (true) {
                    val frameNanos = awaitFrame()
                    val deltaSeconds = if (lastFrameNanos == 0L) {
                        1f / 120f
                    } else {
                        ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                            .coerceIn(1f / 240f, 1f / 30f)
                    }
                    lastFrameNanos = frameNanos

                    val frameTarget = requestedTargetValue
                    val positionStep = integrateSpring(
                        displacement = positionValue - frameTarget,
                        velocity = positionVelocity,
                        deltaSeconds = deltaSeconds,
                        stiffness = safeResponseStiffness,
                        dampingRatio = safeDampingRatio,
                    )
                    positionValue = frameTarget + positionStep.displacement
                    positionVelocity = positionStep.velocity

                    val rangeSpan =
                        (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
                    val visualVelocityTarget =
                        (positionVelocity / rangeSpan).coerceIn(-12f, 12f)
                    val velocityStep = integrateSpring(
                        displacement = visualVelocityValue - visualVelocityTarget,
                        velocity = visualVelocityRate,
                        deltaSeconds = deltaSeconds,
                        stiffness = 300f,
                        dampingRatio = safeDampingRatio.coerceAtLeast(0.82f),
                    )
                    visualVelocityValue = visualVelocityTarget + velocityStep.displacement
                    visualVelocityRate = velocityStep.velocity

                    val positionSettled =
                        abs(positionValue - frameTarget) <= visibilityThreshold &&
                            abs(positionVelocity) <= visibilityThreshold * 20f
                    val velocitySettled =
                        abs(visualVelocityValue) <= 0.005f &&
                            abs(visualVelocityRate) <= 0.05f
                    if (positionSettled) {
                        positionValue = frameTarget
                        positionVelocity = 0f
                    }
                    if (positionSettled && velocitySettled) {
                        visualVelocityValue = 0f
                        visualVelocityRate = 0f
                        break
                    }
                }
            } finally {
                if (positionJob === owner) positionJob = null
            }
        }
    }
}

private data class SpringFrame(val displacement: Float, val velocity: Float)

private fun integrateSpring(
    displacement: Float,
    velocity: Float,
    deltaSeconds: Float,
    stiffness: Float,
    dampingRatio: Float,
): SpringFrame {
    if (!displacement.isFinite() || !velocity.isFinite()) return SpringFrame(0f, 0f)
    val angularFrequency = sqrt(stiffness.coerceAtLeast(1f).toDouble())
    val damping = dampingRatio.coerceIn(0.01f, 1f).toDouble()
    val elapsed = deltaSeconds.coerceIn(0f, 1f / 30f).toDouble()
    val x = displacement.toDouble()
    val v = velocity.toDouble()

    if (damping >= 0.9995) {
        val coefficient = v + angularFrequency * x
        val decay = exp(-angularFrequency * elapsed)
        return SpringFrame(
            ((x + coefficient * elapsed) * decay).toFloat(),
            ((v - angularFrequency * coefficient * elapsed) * decay).toFloat(),
        )
    }

    val dampedFrequency =
        angularFrequency * sqrt((1.0 - damping * damping).coerceAtLeast(0.000001))
    val coefficient = (v + damping * angularFrequency * x) / dampedFrequency
    val phase = dampedFrequency * elapsed
    val decay = exp(-damping * angularFrequency * elapsed)
    val cosine = cos(phase)
    val sine = sin(phase)
    val nextDisplacement = decay * (x * cosine + coefficient * sine)
    val nextVelocity = decay * (
        -damping * angularFrequency * (x * cosine + coefficient * sine) +
            (-x * dampedFrequency * sine + coefficient * dampedFrequency * cosine)
        )
    return SpringFrame(nextDisplacement.toFloat(), nextVelocity.toFloat())
}
