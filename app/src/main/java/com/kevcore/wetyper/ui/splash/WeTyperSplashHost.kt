package com.kevcore.wetyper.ui.splash

import android.app.Activity
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.kevcore.wetyper.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

internal object WeTyperSplashMotion {
    const val MIN_EXIT_START_MILLIS = 1_350L
    const val MAX_EXIT_START_MILLIS = 2_400L
    const val EXIT_DURATION_MILLIS = 340
    const val BACKGROUND_BRIDGE_DURATION_MILLIS = 180
    const val CONTENT_COMPOSITION_DELAY_MILLIS = 800L
    const val ICON_INTERNAL_DELAY_MILLIS = 72L
    const val ICON_HALO_DURATION_MILLIS = 320
    const val ICON_DETAIL_DURATION_MILLIS = 880
}

private val SplashExitEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
internal fun WeTyperSplashHost(
    modifier: Modifier = Modifier,
    contentReady: Boolean = true,
    onSplashFirstFrame: () -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    var splashVisible by rememberSaveable { mutableStateOf(true) }
    var contentPrepared by remember { mutableStateOf(!splashVisible) }
    var contentCompositionReleased by remember { mutableStateOf(!splashVisible) }
    var destinationLaidOut by remember { mutableStateOf(false) }
    var destinationRendered by remember { mutableStateOf(false) }
    var iconAnimationFinished by remember { mutableStateOf(false) }
    var exitStarted by remember { mutableStateOf(false) }
    val exitProgress = remember { Animatable(if (splashVisible) 0f else 1f) }
    val splashStartedAt = remember { SystemClock.uptimeMillis() }
    val latestOnSplashFirstFrame = rememberUpdatedState(onSplashFirstFrame)
    val density = LocalDensity.current
    val destinationStartOffsetPx = with(density) { 10.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        if (!destinationRendered) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF071124))
            )
        }

        LaunchedEffect(splashVisible) {
            if (!splashVisible) {
                contentCompositionReleased = true
                return@LaunchedEffect
            }
            withFrameNanos { }
            latestOnSplashFirstFrame.value()
            delay(WeTyperSplashMotion.CONTENT_COMPOSITION_DELAY_MILLIS)
            contentCompositionReleased = true
        }

        LaunchedEffect(contentReady, contentCompositionReleased, splashVisible) {
            if (!contentPrepared && contentReady && (contentCompositionReleased || !splashVisible)) {
                contentPrepared = true
            }
        }

        LaunchedEffect(destinationLaidOut) {
            if (!destinationLaidOut) return@LaunchedEffect
            repeat(2) {
                withFrameNanos { }
            }
            destinationRendered = true
        }

        LaunchedEffect(destinationRendered, iconAnimationFinished, splashVisible) {
            if (!splashVisible || !destinationRendered || exitStarted) {
                return@LaunchedEffect
            }

            val exitDeadline = if (iconAnimationFinished) {
                WeTyperSplashMotion.MIN_EXIT_START_MILLIS
            } else {
                WeTyperSplashMotion.MAX_EXIT_START_MILLIS
            }
            val elapsed = SystemClock.uptimeMillis() - splashStartedAt
            delay((exitDeadline - elapsed).coerceAtLeast(0L))

            val maximumReached =
                SystemClock.uptimeMillis() - splashStartedAt >=
                    WeTyperSplashMotion.MAX_EXIT_START_MILLIS
            if (!destinationRendered || exitStarted || (!iconAnimationFinished && !maximumReached)) {
                return@LaunchedEffect
            }

            exitStarted = true
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = WeTyperSplashMotion.EXIT_DURATION_MILLIS,
                    easing = SplashExitEasing
                )
            )
            splashVisible = false
        }

        if (contentPrepared || !splashVisible) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val progress = if (splashVisible) exitProgress.value else 1f
                        alpha = 0.88f + 0.12f * progress
                        translationY = destinationStartOffsetPx * (1f - progress)
                        scaleX = 0.996f + 0.004f * progress
                        scaleY = 0.996f + 0.004f * progress
                    }
                    .onGloballyPositioned {
                        if (!destinationLaidOut) {
                            destinationLaidOut = true
                        }
                    },
                content = content
            )
        }

        if (splashVisible) {
            WeTyperSplashScreen(
                exitProgress = { exitProgress.value },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = exitProgress.value
                        alpha = 1f - progress
                        val scale = 1f + 0.008f * progress
                        scaleX = scale
                        scaleY = scale
                    },
                onIconAnimationFinished = {
                    iconAnimationFinished = true
                }
            )
        }
    }
}

@Composable
private fun WeTyperSplashScreen(
    exitProgress: () -> Float,
    onIconAnimationFinished: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 122.dp
) {
    val latestOnIconAnimationFinished = rememberUpdatedState(onIconAnimationFinished)
    val context = LocalContext.current
    val bridgeAlpha = remember { Animatable(1f) }
    val haloAlpha = remember { Animatable(0f) }
    val haloScale = remember { Animatable(0.92f) }
    val detailProgress = remember { Animatable(0f) }
    val detailProgressProvider = remember(detailProgress) {
        { detailProgress.value }
    }
    val density = LocalDensity.current
    val iconExitDistancePx = with(density) { 8.dp.toPx() }

    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        if (window == null) {
            onDispose {}
        } else {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            val previousLightStatusBars = insetsController.isAppearanceLightStatusBars
            val previousLightNavigationBars = insetsController.isAppearanceLightNavigationBars
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
            onDispose {
                insetsController.isAppearanceLightStatusBars = previousLightStatusBars
                insetsController.isAppearanceLightNavigationBars = previousLightNavigationBars
            }
        }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        bridgeAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = WeTyperSplashMotion.BACKGROUND_BRIDGE_DURATION_MILLIS,
                easing = FastOutSlowInEasing
            )
        )
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        coroutineScope {
            launch {
                haloAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = WeTyperSplashMotion.ICON_HALO_DURATION_MILLIS
                    )
                )
            }
            launch {
                haloScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = WeTyperSplashMotion.ICON_HALO_DURATION_MILLIS,
                        easing = FastOutSlowInEasing
                    )
                )
            }
            launch {
                delay(WeTyperSplashMotion.ICON_INTERNAL_DELAY_MILLIS)
                detailProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS,
                        easing = LinearEasing
                    )
                )
                latestOnIconAnimationFinished.value()
            }
        }
    }

    HyperOsFluidBackground(
        modifier = modifier,
        playing = true,
        motionSpeed = 1.15f,
        pointOffset = 0.22f,
        colorTransitionSeconds = 2.0f
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = bridgeAlpha.value
                    }
                    .background(Color(0xFF071124))
            )

            Canvas(
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer {
                        alpha = haloAlpha.value
                        scaleX = haloScale.value
                        scaleY = haloScale.value
                    }
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF4B93ED).copy(alpha = 0.10f),
                            Color(0xFF6969D8).copy(alpha = 0.045f),
                            Color(0xFF405B9A).copy(alpha = 0.018f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension * 0.5f
                    ),
                    radius = size.minDimension * 0.5f
                )
            }

            SplashAppIcon(
                size = iconSize,
                detailProgress = detailProgressProvider,
                modifier = Modifier.graphicsLayer {
                    val progress = exitProgress()
                    val scale = 1f - 0.035f * progress
                    scaleX = scale
                    scaleY = scale
                    translationY = -iconExitDistancePx * progress
                    alpha = 1f - 0.08f * progress
                }
            )
        }
    }
}

@Composable
private fun SplashAppIcon(
    size: Dp,
    detailProgress: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.startup_icon_full),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
        SplashIconDetails(
            progress = detailProgress,
            modifier = Modifier.matchParentSize()
        )
    }
}

@Composable
private fun SplashIconDetails(
    progress: () -> Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val currentProgress = progress()
        val cursorPulse = maxOf(
            splashPulse(currentProgress, 0.00f, 0.18f),
            splashPulse(currentProgress, 0.62f, 0.78f)
        )
        if (cursorPulse > 0f) {
            val cursorRect = splashCursorRect.resolve(size)
            val centerY = cursorRect.center.y
            val halfHeight = cursorRect.height * 0.5f * (1f + 0.045f * cursorPulse)
            val top = centerY - halfHeight
            val cursorSize = Size(cursorRect.width, halfHeight * 2f)
            val radius = cursorRect.width * 0.5f

            drawRoundRect(
                color = Color(0xFF75B7FF).copy(alpha = 0.38f * cursorPulse),
                topLeft = Offset(cursorRect.left, top),
                size = cursorSize,
                cornerRadius = CornerRadius(radius, radius)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f * cursorPulse),
                topLeft = Offset(
                    x = cursorRect.left + cursorRect.width * 0.28f,
                    y = top + cursorSize.height * 0.08f
                ),
                size = Size(
                    width = cursorRect.width * 0.22f,
                    height = cursorSize.height * 0.84f
                ),
                cornerRadius = CornerRadius(radius, radius)
            )
        }

        splashKeyRects.forEach { key ->
            val keyPulse = splashPulse(currentProgress, key.start, key.end)
            if (keyPulse <= 0f) return@forEach
            val keyRect = key.bounds.resolve(size)
            val left = keyRect.left
            val top = keyRect.top
            val width = keyRect.width
            val height = keyRect.height
            val insetX = width * 0.04f * keyPulse
            val insetY = height * 0.08f * keyPulse
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f * keyPulse),
                topLeft = Offset(left + insetX, top + insetY),
                size = Size(width - insetX * 2f, height - insetY * 2f),
                cornerRadius = CornerRadius(height * 0.24f, height * 0.24f)
            )
        }
    }
}

private fun splashPulse(progress: Float, start: Float, end: Float): Float {
    if (progress <= start || progress >= end) return 0f
    val normalized = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return sin(PI * normalized).toFloat()
}

private const val SPLASH_ARTWORK_REFERENCE_SIZE = 432f

private data class SplashArtworkRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun resolve(canvasSize: Size): Rect {
        return Rect(
            left = canvasSize.width * left,
            top = canvasSize.height * top,
            right = canvasSize.width * right,
            bottom = canvasSize.height * bottom
        )
    }
}

private fun splashArtworkRect(
    left: Int,
    top: Int,
    right: Int,
    bottom: Int
): SplashArtworkRect {
    return SplashArtworkRect(
        left = left / SPLASH_ARTWORK_REFERENCE_SIZE,
        top = top / SPLASH_ARTWORK_REFERENCE_SIZE,
        right = right / SPLASH_ARTWORK_REFERENCE_SIZE,
        bottom = bottom / SPLASH_ARTWORK_REFERENCE_SIZE
    )
}

private data class SplashKeyRect(
    val bounds: SplashArtworkRect,
    val start: Float,
    val end: Float
)

private val splashCursorRect = splashArtworkRect(
    left = 324,
    top = 85,
    right = 340,
    bottom = 211
)

private val splashKeyRects = listOf(
    SplashKeyRect(splashArtworkRect(59, 232, 94, 268), 0.18f, 0.34f),
    SplashKeyRect(splashArtworkRect(197, 232, 230, 268), 0.28f, 0.44f),
    SplashKeyRect(splashArtworkRect(309, 280, 370, 316), 0.38f, 0.54f),
    SplashKeyRect(splashArtworkRect(127, 329, 298, 362), 0.48f, 0.66f)
)
