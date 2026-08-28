// InstallerX-Revived
// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
//
// Portions of this file are derived from weishu/KernelSU
// (https://github.com/tiann/KernelSU)
// Copyright (C) KernelSU contributors
// Licensed under GPL-3.0
package dev.ujhhgtg.wekit.ui.content.animation

import android.annotation.SuppressLint
import android.graphics.RuntimeShader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.util.fastCoerceIn
import dev.ujhhgtg.wekit.ui.content.liquid.LiquidShaderRuntime
import dev.ujhhgtg.wekit.ui.content.inspectDragGestures
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language

@SuppressLint("NewApi")
class InteractiveHighlight(
    val animationScope: CoroutineScope,
    val intensity: Float = 1f,
    val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset }
) {

    private val pressProgressAnimationSpec =
        spring(0.5f, 300f, 0.001f)
    private val positionAnimationSpec =
        spring(0.5f, 300f, Offset.VisibilityThreshold)

    private val pressProgressAnimation =
        Animatable(0f, 0.001f)
    private val positionAnimation =
        Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    private var directPosition by mutableStateOf(Offset.Zero)
    private var isInteracting by mutableStateOf(false)
    private var motionJob: Job? = null
    val offset: Offset get() = positionAnimation.value - startPosition

    private var shader: RuntimeShader? = null

    val modifier: Modifier =
        Modifier.drawWithContent {
            val progress = pressProgressAnimation.value
            if (progress > 0f) {
                val safeIntensity = intensity.coerceIn(0f, 1.5f)
                drawRect(
                    Color.White.copy(0.06f * progress * safeIntensity),
                    blendMode = BlendMode.Plus
                )
                val activeShader = acquireShader()
                if (activeShader != null) {
                    LiquidShaderRuntime.run("interactive_highlight_draw") {
                        activeShader.apply {
                            val highlightPosition = position(
                                size,
                                if (isInteracting) directPosition else positionAnimation.value
                            )
                            setFloatUniform("size", size.width, size.height)
                            setColorUniform(
                                "color",
                                Color.White.copy(0.12f * progress * safeIntensity).toArgb()
                            )
                            setFloatUniform("radius", size.minDimension * 1.2f)
                            setFloatUniform(
                                "position",
                                highlightPosition.x.fastCoerceIn(0f, size.width),
                                highlightPosition.y.fastCoerceIn(0f, size.height)
                            )
                        }
                        drawRect(
                            ShaderBrush(activeShader),
                            blendMode = BlendMode.Plus
                        )
                    }
                }
            }

            drawContent()
        }

    val gestureModifier: Modifier =
        Modifier.pointerInput(animationScope) {
            inspectDragGestures(
                onDragStart = { down ->
                    startPosition = down.position
                    motionJob?.cancel()
                    motionJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        directPosition = startPosition
                        isInteracting = true
                        launch {
                            pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec)
                        }
                        positionAnimation.snapTo(startPosition)
                    }
                },
                onDragEnd = { settle() },
                onDragCancel = { settle() }
            ) { change, _ ->
                directPosition = change.position
            }
        }

    private fun settle() {
        motionJob?.cancel()
        val releasePosition = directPosition
        motionJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            positionAnimation.snapTo(releasePosition)
            isInteracting = false
            launch {
                pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec)
            }
            launch {
                positionAnimation.animateTo(startPosition, positionAnimationSpec)
            }
        }
    }

    private fun acquireShader(): RuntimeShader? {
        if (!LiquidShaderRuntime.isAvailable()) return null
        shader?.let { return it }
        var created: RuntimeShader? = null
        LiquidShaderRuntime.run("interactive_highlight_init") {
            created = RuntimeShader(INTERACTIVE_HIGHLIGHT_SHADER)
        }
        return created?.also { shader = it }
    }

    private companion object {
        @Language("AGSL")
        const val INTERACTIVE_HIGHLIGHT_SHADER = """
uniform float2 size;
layout(color) uniform half4 color;
uniform float radius;
uniform float2 position;

half4 main(float2 coord) {
    float dist = distance(coord, position);
    float intensity = smoothstep(radius, radius * 0.5, dist);
    return color * intensity;
}
"""
    }
}
