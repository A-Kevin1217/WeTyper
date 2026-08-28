package com.kevcore.wetyper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBottomBarMaterialPolicyTest {
    @Test
    fun legacySolidAndFrostedValuesRemainStable() {
        assertEquals(
            SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL,
            SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(0)
        )
        assertEquals(
            SettingsBottomBarMaterialPolicy.Renderer.FollowTonal,
            SettingsBottomBarMaterialPolicy.plan(0).renderer
        )
        assertEquals(
            SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS,
            SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(1)
        )
        assertEquals(
            SettingsBottomBarMaterialPolicy.Renderer.FrostedGlass,
            SettingsBottomBarMaterialPolicy.plan(1).renderer
        )
    }

    @Test
    fun liquidGlassIsASeparateThirdMode() {
        assertEquals(
            SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS,
            SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(2)
        )
        val plan = SettingsBottomBarMaterialPolicy.plan(
            SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS
        )
        assertEquals(SettingsBottomBarMaterialPolicy.Renderer.LiquidGlass, plan.renderer)
        assertEquals(
            SettingsBottomBarMaterialPolicy.SelectionTreatment.FrostedHighlight,
            plan.selectionTreatment
        )
        assertTrue(plan.drawOuterSurface)
        assertEquals(0, plan.outerHazeSourceCount)
    }

    @Test
    fun unknownValuesFallBackToTheOriginalSolidMode() {
        assertEquals(
            SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL,
            SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(-1)
        )
        assertEquals(
            SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL,
            SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(99)
        )
    }
}
