package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingBottomBarGlassPolicyTest {
    @Test
    fun defaultsDescribeAVisibleSampledGlassSurface() {
        val params = FloatingBottomBarGlassPolicy.Params()

        assertEquals(FloatingBottomBarGlassPolicy.DEFAULT_BLUR, params.blur)
        assertTrue(FloatingBottomBarGlassPolicy.blurRadiusDp(params) > 8f)
        assertTrue(FloatingBottomBarGlassPolicy.tintAlpha(params) > 0f)
        assertTrue(FloatingBottomBarGlassPolicy.indicatorAlpha(params) > 0f)
    }

    @Test
    fun sanitizeKeepsAllControlsInRange() {
        val safe = FloatingBottomBarGlassPolicy.sanitize(
            FloatingBottomBarGlassPolicy.Params(
                blur = -10,
                tint = 200,
                color = -1,
                highlight = 101,
                edge = -4,
                shadow = 999,
                indicator = -2,
                indicatorSoftness = 101,
                refraction = -15,
                capsuleStretch = 400,
                capsulePress = -50,
                highlightFollow = 130,
                panelElasticity = -30,
                response = -20,
                damping = 200
            )
        )

        listOf(
            safe.blur,
            safe.tint,
            safe.color,
            safe.highlight,
            safe.edge,
            safe.shadow,
            safe.indicator,
            safe.indicatorSoftness,
            safe.refraction,
            safe.capsuleStretch,
            safe.capsulePress,
            safe.highlightFollow,
            safe.panelElasticity,
            safe.response,
            safe.damping
        ).forEach { value ->
            assertTrue(value in FloatingBottomBarGlassPolicy.MIN_PERCENT..FloatingBottomBarGlassPolicy.MAX_PERCENT)
        }
    }

    @Test
    fun mappedValuesRemainStableAndNonNegative() {
        val values = listOf(
            FloatingBottomBarGlassPolicy.Params(blur = 0, tint = 0, highlight = 0, edge = 0, shadow = 0),
            FloatingBottomBarGlassPolicy.Params(),
            FloatingBottomBarGlassPolicy.Params(blur = 100, tint = 100, highlight = 100, edge = 100, shadow = 100)
        )

        values.forEach { params ->
            assertTrue(FloatingBottomBarGlassPolicy.blurRadiusDp(params) >= 0f)
            assertTrue(FloatingBottomBarGlassPolicy.tintAlpha(params) >= 0f)
            assertTrue(FloatingBottomBarGlassPolicy.colorBlendAlpha(params) >= 0f)
            assertTrue(FloatingBottomBarGlassPolicy.highlightAlpha(params) >= 0f)
            assertTrue(FloatingBottomBarGlassPolicy.edgeAlpha(params) >= 0f)
            assertTrue(FloatingBottomBarGlassPolicy.shadowAlpha(params) >= 0f)
            assertTrue(FloatingBottomBarGlassPolicy.capsuleStretchScaleX(params) in 1.04f..1.30f)
            assertTrue(FloatingBottomBarGlassPolicy.capsulePressedScaleY(params) in 0.93f..0.99f)
            assertTrue(FloatingBottomBarGlassPolicy.highlightFollowFactor(params) in 0.25f..1f)
            assertTrue(FloatingBottomBarGlassPolicy.panelElasticityFactor(params) in 0f..1f)
            assertTrue(FloatingBottomBarGlassPolicy.dampingRatio(params) in 0f..1f)
        }
    }

    @Test
    fun sourceContainsIndependentMaterialKeys() {
        val source = File("src/main/java/com/kevcore/wetyper/FloatingBottomBarGlassPolicy.kt").readText()

        listOf(
            "KEY_BLUR",
            "KEY_TINT",
            "KEY_COLOR",
            "KEY_HIGHLIGHT",
            "KEY_EDGE",
            "KEY_INDICATOR_SOFTNESS",
            "KEY_REFRACTION",
            "KEY_CAPSULE_STRETCH",
            "KEY_CAPSULE_PRESS",
            "KEY_HIGHLIGHT_FOLLOW",
            "KEY_PANEL_ELASTICITY",
            "KEY_RESPONSE",
            "KEY_DAMPING"
        ).forEach { key ->
            assertTrue("missing liquid glass key: $key", source.contains(key))
        }
    }
}
