package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRenderMotionPolicyTest {
    @Test
    fun sanitizeKeepsFineControlsInsideIndependentRanges() {
        val safe = SettingsRenderMotionPolicy.sanitize(
            SettingsRenderMotionPolicy.Params(
                renderBlur = 0,
                renderDetail = 999,
                renderRefraction = -20,
                renderHighlight = 141,
                motionEntry = 59,
                motionSettle = 140,
                motionSpring = 141,
                motionStagger = 100
            )
        )

        assertEquals(SettingsRenderMotionPolicy.MIN_PERCENT, safe.renderBlur)
        assertEquals(SettingsRenderMotionPolicy.MAX_PERCENT, safe.renderDetail)
        assertEquals(SettingsRenderMotionPolicy.MIN_PERCENT, safe.renderRefraction)
        assertEquals(SettingsRenderMotionPolicy.MAX_PERCENT, safe.renderHighlight)
        assertEquals(SettingsRenderMotionPolicy.MIN_PERCENT, safe.motionEntry)
        assertEquals(SettingsRenderMotionPolicy.MAX_PERCENT, safe.motionSettle)
        assertEquals(SettingsRenderMotionPolicy.MAX_PERCENT, safe.motionSpring)
        assertEquals(100, safe.motionStagger)
    }

    @Test
    fun sourceUsesFineGroupsAndDoesNotExposeLegacyStrengthControl() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val card = settings.substringAfter("private fun SettingsInterfaceEffectCard(")
            .substringBefore("private fun SettingsRenderMotionControls(")
        val controls = settings.substringAfter("private fun SettingsRenderMotionControls(")
            .substringBefore("private fun SettingsIconMaterialPreview(")

        assertFalse(settings.contains("效果强度"))
        assertTrue(card.contains("SettingsRenderMotionControls("))
        assertTrue(controls.contains("var renderFineExpanded by rememberSaveable { mutableStateOf(false) }"))
        assertTrue(controls.contains("var motionFineExpanded by rememberSaveable { mutableStateOf(false) }"))
        assertTrue(controls.contains("SettingsPresetFineControl("))
        assertTrue(controls.contains("visible = expanded"))
        assertTrue(controls.contains("渲染细调"))
        assertTrue(controls.contains("动画细调"))
        assertTrue(controls.contains("采样精度、缓存、合成与刷新策略"))
        assertTrue(controls.contains("采样精度"))
        assertTrue(controls.contains("合成细节"))
        assertTrue(controls.contains("图层解析"))
        assertTrue(controls.contains("刷新响应"))
        assertFalse(controls.contains("\"模糊半径\""))
        assertFalse(controls.contains("\"细节噪声\""))
        assertFalse(controls.contains("\"折射层次\""))
        assertFalse(controls.contains("\"高光响应\""))
        assertTrue(controls.contains("弹性阻尼"))
        assertTrue(controls.contains("SettingsRenderFineGroup("))
        assertTrue(controls.contains("SettingsRenderMotionPolicy.MIN_PERCENT"))
        assertTrue(controls.contains("SettingsRenderMotionPolicy.MAX_PERCENT"))
    }
}
