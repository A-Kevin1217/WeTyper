package com.kevcore.wetyper.ui.splash

import android.app.Activity
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

internal object WeTyperSplashMotion {
    const val MIN_EXIT_START_MILLIS = 1_350L
    const val MAX_EXIT_START_MILLIS = 2_400L
    const val EXIT_DURATION_MILLIS = 240
    const val BACKGROUND_BRIDGE_DURATION_MILLIS = 150
    const val CONTENT_COMPOSITION_DELAY_MILLIS = 16L
    const val ICON_START_DELAY_MILLIS = 0L
    const val ICON_INTERNAL_DELAY_MILLIS = 72L
    const val ICON_ALPHA_DURATION_MILLIS = 180
    const val ICON_SCALE_DURATION_MILLIS = 280
    const val ICON_TRANSLATION_DURATION_MILLIS = 260
    const val ICON_HALO_DURATION_MILLIS = 300
    const val ICON_DETAIL_DURATION_MILLIS = 760
    const val FLUID_LAYER_DELAY_FRAMES = 2
}

private val SplashEntranceEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SplashExitEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
internal fun WeTyperSplashHost(
    modifier: Modifier = Modifier,
    contentReady: Boolean = true,
    onSplashFirstFrame: () -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    // Splash visibility belongs to this Activity instance. Restoring an old true value
    // after the destination has already been composed can resurrect a stale splash layer.
    var splashMounted by remember { mutableStateOf(true) }
    var splashVisible by remember { mutableStateOf(true) }
    var contentPrepared by remember { mutableStateOf(false) }
    var contentCompositionReleased by remember { mutableStateOf(false) }
    var destinationLaidOut by remember { mutableStateOf(false) }
    var destinationRendered by remember { mutableStateOf(false) }
    var iconAnimationFinished by remember { mutableStateOf(false) }
    var exitStarted by remember { mutableStateOf(false) }
    val exitProgress = remember { Animatable(0f) }
    val splashStartedAt = remember { SystemClock.uptimeMillis() }
    val latestOnSplashFirstFrame = rememberUpdatedState(onSplashFirstFrame)
    val latestContentReady = rememberUpdatedState(contentReady)
    val density = LocalDensity.current
    val destinationStartOffsetPx = with(density) { 10.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        if (splashMounted) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF071124))
            )
        }

        LaunchedEffect(Unit) {
            withFrameNanos { }
            latestOnSplashFirstFrame.value()
            delay(WeTyperSplashMotion.CONTENT_COMPOSITION_DELAY_MILLIS)
            contentCompositionReleased = true

            // Keep all exit conditions in one frame-driven coordinator. This avoids a
            // reactive effect returning on an intermediate state and never being resumed.
            var maximumReleaseFrames = 0
            while (splashMounted && !exitStarted) {
                val elapsed = SystemClock.uptimeMillis() - splashStartedAt
                val maximumReached =
                    elapsed >= WeTyperSplashMotion.MAX_EXIT_START_MILLIS

                // Compose the destination as soon as the first frame is released. Its data
                // readiness controls the normal exit path, but must not prevent the destination
                // from establishing a measured layer underneath the splash.
                if (!contentPrepared && contentCompositionReleased) {
                    contentPrepared = true
                }
                if (maximumReached) {
                    maximumReleaseFrames++
                }

                val minimumDurationReached =
                    elapsed >= WeTyperSplashMotion.MIN_EXIT_START_MILLIS
                val normalExitReady =
                    destinationRendered && latestContentReady.value && iconAnimationFinished
                val protectedExitReady =
                    maximumReached && maximumReleaseFrames >= 2
                if (
                    minimumDurationReached &&
                    (normalExitReady || protectedExitReady)
                ) {
                    break
                }
                withFrameNanos { }
            }

            if (!splashMounted || exitStarted) return@LaunchedEffect

            exitStarted = true
            exitProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = WeTyperSplashMotion.EXIT_DURATION_MILLIS,
                    easing = SplashExitEasing
                )
            )
            // Keep one fully transparent frame before removing the layer so the icon
            // bitmap cannot remain as a faint retained surface.
            exitProgress.snapTo(1f)
            splashVisible = false
            withFrameNanos { }
            splashMounted = false
            contentCompositionReleased = true
        }

        LaunchedEffect(destinationLaidOut) {
            if (!destinationLaidOut) return@LaunchedEffect
            repeat(2) {
                withFrameNanos { }
            }
            destinationRendered = true
        }

        if (contentPrepared || !splashMounted) {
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

        if (splashMounted) {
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
    val entranceProgress = remember { Animatable(0f) }
    val detailProgressProvider = remember(entranceProgress) {
        {
            val detailStart = WeTyperSplashMotion.ICON_INTERNAL_DELAY_MILLIS /
                WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS.toFloat()
            val progress = entranceProgress.value
            ((progress - detailStart) / (1f - detailStart)).coerceIn(0f, 1f)
        }
    }
    val density = LocalDensity.current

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
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS,
                easing = SplashEntranceEasing
            )
        )
        latestOnIconAnimationFinished.value()
    }

    HyperOsFluidBackground(
        modifier = modifier,
        playing = true,
        motionSpeed = 1.15f,
        pointOffset = 0.22f,
        colorTransitionSeconds = 2.0f,
        dynamicLayerDelayFrames = WeTyperSplashMotion.FLUID_LAYER_DELAY_FRAMES
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val entrance = entranceProgress.value
            val bridgeProgress = (
                entrance /
                    (
                        WeTyperSplashMotion.BACKGROUND_BRIDGE_DURATION_MILLIS /
                            WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS.toFloat()
                        )
                ).coerceIn(0f, 1f)
            val haloProgress = (
                entrance /
                    (
                        WeTyperSplashMotion.ICON_HALO_DURATION_MILLIS /
                            WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS.toFloat()
                        )
                ).coerceIn(0f, 1f)
            val iconAlpha = 0.78f + 0.22f * (
                entrance /
                    (
                        WeTyperSplashMotion.ICON_ALPHA_DURATION_MILLIS /
                            WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS.toFloat()
                        )
                ).coerceIn(0f, 1f)
            val iconScale = 0.985f + 0.015f * (
                entrance /
                    (
                        WeTyperSplashMotion.ICON_SCALE_DURATION_MILLIS /
                            WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS.toFloat()
                        )
                ).coerceIn(0f, 1f)
            val iconTranslationY = 1.5f * (
                1f - (
                    entrance /
                        (
                            WeTyperSplashMotion.ICON_TRANSLATION_DURATION_MILLIS /
                                WeTyperSplashMotion.ICON_DETAIL_DURATION_MILLIS.toFloat()
                            )
                    ).coerceIn(0f, 1f)
                )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = 1f - SplashEntranceEasing.transform(bridgeProgress)
                    }
                    .background(Color(0xFF071124))
            )

            Box(
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer {
                        val halo = SplashEntranceEasing.transform(haloProgress)
                        alpha = halo
                        scaleX = 0.92f + 0.08f * halo
                        scaleY = 0.92f + 0.08f * halo
                    }
                    .drawWithCache {
                        val haloBrush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF4B93ED).copy(alpha = 0.10f),
                                Color(0xFF6969D8).copy(alpha = 0.045f),
                                Color(0xFF405B9A).copy(alpha = 0.018f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.5f
                        )
                        onDrawBehind {
                            drawCircle(
                                brush = haloBrush,
                                radius = size.minDimension * 0.5f
                            )
                        }
                    }
            )

            SplashAppIcon(
                size = iconSize,
                detailProgress = detailProgressProvider,
                modifier = Modifier.graphicsLayer {
                    val exit = exitProgress().coerceIn(0f, 1f)
                    val exitScale = 1f - 0.035f * exit
                    scaleX = iconScale * exitScale
                    scaleY = iconScale * exitScale
                    translationY = with(density) {
                        (iconTranslationY - 8f * exit).dp.toPx()
                    }
                    alpha = iconAlpha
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
