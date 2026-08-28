package com.kevcore.wetyper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCardGlassPolicyTest {
    @Test
    fun sanitizeKeepsEveryMaterialControlIndependentAndBounded() {
        val safe = SettingsCardGlassPolicy.sanitize(
            SettingsCardGlassPolicy.Params(
                blur = -1,
                tint = 101,
                temperature = 42,
                backgroundSoftness = 999,
                highlight = -20,
                border = 34,
                shadow = 22,
                noise = 108
            )
        )

        assertEquals(0, safe.blur)
        assertEquals(100, safe.tint)
        assertEquals(42, safe.temperature)
        assertEquals(100, safe.backgroundSoftness)
        assertEquals(0, safe.highlight)
        assertEquals(34, safe.border)
        assertEquals(22, safe.shadow)
        assertEquals(100, safe.noise)
    }

    @Test
    fun opticalMappingsStayInsideRestrainedGlassRanges() {
        val minimum = SettingsCardGlassPolicy.Params(
            blur = 0,
            tint = 0,
            temperature = 0,
            backgroundSoftness = 0,
            highlight = 0,
            border = 0,
            shadow = 0,
            noise = 0
        )
        val maximum = SettingsCardGlassPolicy.Params(
            blur = 100,
            tint = 100,
            temperature = 100,
            backgroundSoftness = 100,
            highlight = 100,
            border = 100,
            shadow = 100,
            noise = 100
        )

        assertEquals(10f, SettingsCardGlassPolicy.blurRadiusDp(minimum), 0.0001f)
        assertEquals(26f, SettingsCardGlassPolicy.blurRadiusDp(maximum), 0.0001f)
        assertEquals(0.035f, SettingsCardGlassPolicy.tintAlpha(minimum), 0.0001f)
        assertEquals(0.16f, SettingsCardGlassPolicy.tintAlpha(maximum), 0.0001f)
        assertEquals(-1f, SettingsCardGlassPolicy.temperatureBias(minimum), 0.0001f)
        assertEquals(1f, SettingsCardGlassPolicy.temperatureBias(maximum), 0.0001f)
        assertTrue(SettingsCardGlassPolicy.noiseFactor(maximum) <= 0.012f)
        assertTrue(SettingsCardGlassPolicy.highlightAlpha(maximum) <= 0.12f)
        assertTrue(SettingsCardGlassPolicy.shadowAlpha(maximum) <= 0.20f)
    }

    @Test
    fun defaultsAreCoolQuietAndLowNoise() {
        val defaults = SettingsCardGlassPolicy.Params()

        assertTrue(SettingsCardGlassPolicy.temperatureBias(defaults) < 0f)
        assertTrue(SettingsCardGlassPolicy.noiseFactor(defaults) < 0.002f)
        assertTrue(SettingsCardGlassPolicy.fallbackAlpha(defaults) < 0.20f)
    }
}
