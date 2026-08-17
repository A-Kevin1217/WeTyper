/*
 * Portions of this implementation are adapted from the OS3 background effect
 * in compose-miuix-ui / InstallerX-Revived.
 *
 * Copyright 2026 compose-miuix-ui contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package com.kevcore.wetyper.ui.splash

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private val SplashSurface = Color(0xFF071124)
private const val CONTROL_POINT_COUNT = 6
private const val FLUID_FRAME_RATE = 30L
private const val FLUID_FRAME_INTERVAL_NANOS = 1_000_000_000L / FLUID_FRAME_RATE

/**
 * HyperOS-style fluid background used by app-owned surfaces such as the splash
 * screen and the module details page.
 *
 * Android 13+ uses an independently invalidated AGSL draw node so icon
 * animation completion cannot pause the background. Android 12 keeps a Canvas
 * fallback driven for the full lifetime of the splash composition.
 */
@Composable
internal fun HyperOsFluidBackground(
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    motionSpeed: Float = 1.20f,
    pointOffset: Float = 0.22f,
    colorTransitionSeconds: Float = 2.0f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SplashSurface)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF101C33),
                        SplashSurface,
                        Color(0xFF050914)
                    )
                )
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RuntimeShaderFluidLayer(
                playing = playing,
                motionSpeed = motionSpeed,
                pointOffset = pointOffset,
                colorTransitionSeconds = colorTransitionSeconds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LegacyFluidLayer(
                playing = playing,
                motionSpeed = motionSpeed,
                pointOffset = pointOffset,
                colorTransitionSeconds = colorTransitionSeconds,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxRadius = maxOf(size.width, size.height)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.10f),
                        Color.Black.copy(alpha = 0.34f)
                    ),
                    center = Offset(
                        x = size.width * 0.5f,
                        y = size.height * 0.46f
                    ),
                    radius = maxRadius * 0.88f
                )
            )
        }

        content()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun RuntimeShaderFluidLayer(
    playing: Boolean,
    motionSpeed: Float,
    pointOffset: Float,
    colorTransitionSeconds: Float,
    modifier: Modifier = Modifier
) {
    val painter = remember {
        runCatching { RuntimeFluidPainter() }.getOrNull()
    }

    if (painter == null) {
        LegacyFluidLayer(
            playing = playing,
            motionSpeed = motionSpeed,
            pointOffset = pointOffset,
            colorTransitionSeconds = colorTransitionSeconds,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier.then(
            RuntimeFluidElement(
                painter = painter,
                playing = playing,
                motionSpeed = motionSpeed,
                pointOffset = pointOffset,
                colorTransitionSeconds = colorTransitionSeconds
            )
        )
    )
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private data class RuntimeFluidElement(
    val painter: RuntimeFluidPainter,
    val playing: Boolean,
    val motionSpeed: Float,
    val pointOffset: Float,
    val colorTransitionSeconds: Float
) : ModifierNodeElement<RuntimeFluidNode>() {
    override fun create(): RuntimeFluidNode {
        return RuntimeFluidNode(
            painter = painter,
            playing = playing,
            motionSpeed = motionSpeed,
            pointOffset = pointOffset,
            colorTransitionSeconds = colorTransitionSeconds
        )
    }

    override fun update(node: RuntimeFluidNode) {
        node.update(
            painter = painter,
            playing = playing,
            motionSpeed = motionSpeed,
            pointOffset = pointOffset,
            colorTransitionSeconds = colorTransitionSeconds
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class RuntimeFluidNode(
    private var painter: RuntimeFluidPainter,
    private var playing: Boolean,
    private var motionSpeed: Float,
    private var pointOffset: Float,
    private var colorTransitionSeconds: Float
) : Modifier.Node(), DrawModifierNode {
    private var animationJob: Job? = null
    private var elapsedSeconds = 0f
    private var startOffset = 0f

    override fun onAttach() {
        if (playing) startAnimation()
    }

    override fun onDetach() {
        animationJob?.cancel()
        animationJob = null
    }

    fun update(
        painter: RuntimeFluidPainter,
        playing: Boolean,
        motionSpeed: Float,
        pointOffset: Float,
        colorTransitionSeconds: Float
    ) {
        this.painter = painter
        this.motionSpeed = motionSpeed
        this.pointOffset = pointOffset
        this.colorTransitionSeconds = colorTransitionSeconds

        if (this.playing != playing) {
            this.playing = playing
            if (playing) {
                startAnimation()
            } else {
                animationJob?.cancel()
                animationJob = null
            }
        }
        invalidateDraw()
    }

    private fun startAnimation() {
        animationJob?.cancel()
        startOffset = elapsedSeconds
        animationJob = coroutineScope.launch {
            val origin = withFrameNanos { it }
            var lastFrame = origin - FLUID_FRAME_INTERVAL_NANOS

            while (isActive) {
                val now = withFrameNanos { it }
                if (now - lastFrame < FLUID_FRAME_INTERVAL_NANOS) continue
                lastFrame = now
                elapsedSeconds = startOffset + (now - origin) / 1_000_000_000f
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        painter.updateFrame(
            elapsedSeconds = elapsedSeconds,
            motionSpeed = motionSpeed,
            pointOffset = pointOffset,
            colorTransitionSeconds = colorTransitionSeconds
        )
        drawRect(brush = painter.brush)
        drawContent()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class RuntimeFluidPainter {
    private val runtimeShader = RuntimeShader(HYPER_OS_FLUID_SHADER).apply {
        setFloatUniform("uAlphaMulti", 0.90f)
        setFloatUniform("uNoiseScale", 1.5f)
        setFloatUniform("uPointRadiusMulti", 1f)
        setFloatUniform("uSaturateOffset", 0.24f)
        setFloatUniform("uLightOffset", 0f)
        setFloatUniform("uTranslateY", 0f)
        setFloatUniform("uBound", FULL_SCREEN_BOUND)
        setFloatUniform("uPoints", OS3_DARK_POINTS)
    }
    val brush = RuntimeShaderBrush(runtimeShader)

    private val animatedPoints = FloatArray(CONTROL_POINT_COUNT * 2)
    private val colors = FloatArray(CONTROL_POINT_COUNT * 4)

    fun updateFrame(
        elapsedSeconds: Float,
        motionSpeed: Float,
        pointOffset: Float,
        colorTransitionSeconds: Float
    ) {
        val pointTime = elapsedSeconds * motionSpeed
        fillAnimatedPoints(
            time = pointTime,
            pointOffset = pointOffset.coerceIn(0f, 0.45f),
            destination = animatedPoints
        )
        fillInterpolatedColors(
            elapsedSeconds = elapsedSeconds,
            transitionSeconds = colorTransitionSeconds,
            destination = colors
        )
        runtimeShader.setFloatUniform("uAnimTime", pointTime)
        runtimeShader.setFloatUniform("uPointsAnim", animatedPoints)
        runtimeShader.setFloatUniform("uColors", colors)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class RuntimeShaderBrush(
    private val runtimeShader: RuntimeShader
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        runtimeShader.setFloatUniform(
            "uResolution",
            size.width,
            size.height
        )
        return runtimeShader
    }
}

@Composable
private fun LegacyFluidLayer(
    playing: Boolean,
    motionSpeed: Float,
    pointOffset: Float,
    colorTransitionSeconds: Float,
    modifier: Modifier = Modifier
) {
    var elapsedSeconds by remember {
        mutableFloatStateOf(if (playing) 0f else 0.42f)
    }
    val animatedPoints = remember { FloatArray(CONTROL_POINT_COUNT * 2) }
    val colors = remember { FloatArray(CONTROL_POINT_COUNT * 4) }

    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        val startOffset = elapsedSeconds
        val origin = withFrameNanos { it }
        var lastFrame = origin - FLUID_FRAME_INTERVAL_NANOS
        while (isActive) {
            withFrameNanos { now ->
                if (now - lastFrame < FLUID_FRAME_INTERVAL_NANOS) {
                    return@withFrameNanos
                }
                lastFrame = now
                elapsedSeconds = startOffset + (now - origin) / 1_000_000_000f
            }
        }
    }

    Canvas(modifier = modifier) {
        fillAnimatedPoints(
            time = elapsedSeconds * motionSpeed,
            pointOffset = pointOffset.coerceIn(0f, 0.45f),
            destination = animatedPoints
        )
        fillInterpolatedColors(
            elapsedSeconds = elapsedSeconds,
            transitionSeconds = colorTransitionSeconds,
            destination = colors
        )

        val maxRadius = maxOf(size.width, size.height)
        repeat(CONTROL_POINT_COUNT) { index ->
            val colorIndex = index * 4
            val pointIndex = index * 2
            val sourceIndex = index * 3
            val pointColor = Color(
                red = colors[colorIndex],
                green = colors[colorIndex + 1],
                blue = colors[colorIndex + 2],
                alpha = colors[colorIndex + 3]
            )
            val center = Offset(
                x = (
                    FULL_SCREEN_BOUND[0] +
                        animatedPoints[pointIndex] * FULL_SCREEN_BOUND[2]
                    ) * size.width,
                y = (
                    1f - (
                        FULL_SCREEN_BOUND[1] +
                            animatedPoints[pointIndex + 1] * FULL_SCREEN_BOUND[3]
                        )
                    ) * size.height
            )
            val radius = OS3_DARK_POINTS[sourceIndex + 2] * maxRadius

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        pointColor,
                        pointColor.copy(alpha = pointColor.alpha * 0.64f),
                        pointColor.copy(alpha = pointColor.alpha * 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                center = center,
                radius = radius
            )
        }
    }
}

private fun fillAnimatedPoints(
    time: Float,
    pointOffset: Float,
    destination: FloatArray
) {
    repeat(CONTROL_POINT_COUNT) { index ->
        val sourceIndex = index * 3
        val outputIndex = index * 2
        val sourceX = OS3_DARK_POINTS[sourceIndex]
        val sourceY = OS3_DARK_POINTS[sourceIndex + 1]
        val speed = 0.82f + index * 0.055f
        val animatedX = sourceX +
            sin((time * speed + sourceY + index * 0.41f).toDouble()).toFloat() *
            pointOffset
        val animatedY = sourceY +
            cos(
                (
                    time * (speed * 0.86f) +
                        animatedX +
                        index * 0.29f
                    ).toDouble()
            ).toFloat() * pointOffset

        destination[outputIndex] = animatedX
        destination[outputIndex + 1] = animatedY
    }
}

private fun fillInterpolatedColors(
    elapsedSeconds: Float,
    transitionSeconds: Float,
    destination: FloatArray
) {
    val safeDuration = transitionSeconds.coerceAtLeast(0.5f)
    val stage = elapsedSeconds / safeDuration
    val baseIndex = floor(stage).toInt()
    val rawFraction = stage - baseIndex
    val fraction = rawFraction * rawFraction * (3f - 2f * rawFraction)
    val start = paletteForCycleIndex(baseIndex)
    val end = paletteForCycleIndex(baseIndex + 1)

    repeat(CONTROL_POINT_COUNT * 4) { index ->
        destination[index] = start[index] + (end[index] - start[index]) * fraction
    }
}

private fun paletteForCycleIndex(index: Int): FloatArray {
    return when (index.mod(3)) {
        0 -> OS3_DARK_COLORS_1
        1 -> OS3_DARK_COLORS_2
        else -> OS3_DARK_COLORS_3
    }
}

private val FULL_SCREEN_BOUND = floatArrayOf(
    0f, 0.12f, 1f, 0.82f
)

private val OS3_DARK_POINTS = floatArrayOf(
    0.78f, 0.18f, 0.74f,
    0.86f, 0.78f, 0.68f,
    0.20f, 0.86f, 0.76f,
    0.14f, 0.24f, 0.72f,
    0.44f, 0.34f, 0.58f,
    0.58f, 0.68f, 0.60f
)

private val OS3_DARK_COLORS_1 = floatArrayOf(
    0.20f, 0.06f, 0.88f, 0.38f,
    0.30f, 0.14f, 0.55f, 0.34f,
    0.00f, 0.64f, 0.96f, 0.38f,
    0.11f, 0.16f, 0.83f, 0.46f,
    0.22f, 0.10f, 0.68f, 0.30f,
    0.02f, 0.42f, 0.72f, 0.24f
)

private val OS3_DARK_COLORS_2 = floatArrayOf(
    0.07f, 0.15f, 0.79f, 0.46f,
    0.46f, 0.18f, 0.62f, 0.30f,
    0.06f, 0.25f, 0.84f, 0.42f,
    0.00f, 0.20f, 0.78f, 0.50f,
    0.28f, 0.12f, 0.66f, 0.28f,
    0.00f, 0.38f, 0.66f, 0.24f
)

private val OS3_DARK_COLORS_3 = floatArrayOf(
    0.48f, 0.24f, 0.72f, 0.34f,
    0.27f, 0.18f, 0.60f, 0.40f,
    0.16f, 0.40f, 0.76f, 0.36f,
    0.12f, 0.16f, 0.70f, 0.48f,
    0.36f, 0.16f, 0.66f, 0.28f,
    0.05f, 0.34f, 0.62f, 0.22f
)

private const val HYPER_OS_FLUID_SHADER = """
    uniform float2 uResolution;
    uniform float uAnimTime;
    uniform float4 uBound;
    uniform float uTranslateY;

    uniform float3 uPoints[6];
    uniform float2 uPointsAnim[6];
    uniform float4 uColors[6];

    uniform float uAlphaMulti;
    uniform float uNoiseScale;
    uniform float uPointRadiusMulti;
    uniform float uSaturateOffset;
    uniform float uLightOffset;

    float3 rgb2hsv(float3 c) {
        float4 K = float4(0.0, -1.0 / 3.0, 2.0 / 3.0, -1.0);
        float4 p = mix(
            float4(c.bg, K.wz),
            float4(c.gb, K.xy),
            step(c.b, c.g)
        );
        float4 q = mix(
            float4(p.xyw, c.r),
            float4(c.r, p.yzx),
            step(p.x, c.r)
        );
        float d = q.x - min(q.w, q.y);
        float e = 1.0e-10;
        return float3(
            abs(q.z + (q.w - q.y) / (6.0 * d + e)),
            d / (q.x + e),
            q.x
        );
    }

    float3 hsv2rgb(float3 c) {
        float4 K = float4(1.0, 2.0 / 3.0, 1.0 / 3.0, 3.0);
        float3 p = abs(fract(c.xxx + K.xyz) * 6.0 - K.www);
        return c.z * mix(
            K.xxx,
            clamp(p - K.xxx, 0.0, 1.0),
            c.y
        );
    }

    float hash(float2 p) {
        float3 p3 = fract(float3(p.x, p.y, p.x) * 0.13);
        p3 += dot(p3, p3.yzx + 3.333);
        return fract((p3.x + p3.y) * p3.z);
    }

    float perlin(float2 position) {
        float2 i = floor(position);
        float2 f = fract(position);
        float a = hash(i);
        float b = hash(i + float2(1.0, 0.0));
        float c = hash(i + float2(0.0, 1.0));
        float d = hash(i + float2(1.0, 1.0));
        float2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) +
               (c - a) * u.y * (1.0 - u.x) +
               (d - b) * u.x * u.y;
    }

    float gradientNoise(float2 uv) {
        return fract(
            52.9829189 *
            fract(dot(uv, float2(0.06711056, 0.00583715)))
        );
    }

    half4 main(float2 fragCoord) {
        float2 viewportUv = fragCoord / uResolution;
        viewportUv.y = 1.0 - viewportUv.y;
        float2 uv = viewportUv;
        uv -= float2(0.0, uTranslateY);
        uv -= uBound.xy;
        uv /= uBound.zw;

        float4 color = float4(0.0);
        float noiseValue = perlin(
            viewportUv * uNoiseScale + float2(-uAnimTime, -uAnimTime)
        );

        for (int i = 0; i < 6; ++i) {
            float4 pointColor = uColors[i];
            pointColor.rgb *= pointColor.a;
            float2 point = uPointsAnim[i];
            float radius = uPoints[i].z * uPointRadiusMulti;
            float distanceToPoint = distance(uv, point);
            float weight = 1.0 - smoothstep(0.0, radius, distanceToPoint);
            color.rgb = mix(color.rgb, pointColor.rgb, weight);
            color.a = mix(color.a, pointColor.a, weight);
        }

        float safeAlpha = max(color.a, 0.0001);
        color.rgb /= safeAlpha;
        float oppositeNoise = smoothstep(0.0, 1.0, noiseValue);
        float3 hsv = rgb2hsv(color.rgb);
        hsv.y = mix(hsv.y, 0.0, oppositeNoise * uSaturateOffset);
        color.rgb = hsv2rgb(hsv);
        color.rgb += oppositeNoise * uLightOffset;
        color.a = clamp(color.a, 0.0, 1.0) * uAlphaMulti;

        float grain =
            (10.0 / 255.0) * gradientNoise(fragCoord) -
            (5.0 / 255.0);
        color.rgb = clamp(color.rgb + grain, 0.0, 1.0);
        return half4(color.rgb * color.a, color.a);
    }
"""
