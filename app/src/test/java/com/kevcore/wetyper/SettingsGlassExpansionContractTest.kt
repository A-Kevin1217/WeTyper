package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsGlassExpansionContractTest {
    private val source = File(
        "src/main/java/com/kmodules/wxswipe/SettingsActivity.kt"
    ).readText()

    @Test
    fun toolboxGlassKeepsOneStableHazeBoundaryWithOneShapeClippedOffscreenLayer() {
        val toolbox = source
            .substringAfter("private fun ToolboxItemSurface(")
            .substringBefore("@Composable\nprivate fun DebugField")

        assertTrue(
            toolbox.split("compositingStrategy = CompositingStrategy.Offscreen").size - 1 == 1
        )
        assertTrue(toolbox.contains("compositingStrategy = CompositingStrategy.Offscreen"))
        assertTrue(toolbox.contains("clip = true"))
        assertTrue(toolbox.contains("shape = cardShape"))
        assertTrue(toolbox.contains("blurredEdgeTreatment = BlurredEdgeTreatment(cardShape)"))
        assertTrue(toolbox.contains("if (hazeActive)"))
        assertTrue(
            toolbox.split("Modifier.hazeEffect(state = hazeState, style = hazeStyle)").size - 1 == 1
        )
        assertFalse(toolbox.contains("expandLayerBounds"))
        assertFalse(toolbox.contains("clipToAreasBounds"))
        assertFalse(toolbox.contains("forceInvalidateOnPreDraw"))
    }

    @Test
    fun expandableGroupDoesNotSwitchMaterialOrAddASecondSizeAnimation() {
        val group = source
            .substringAfter("private fun ExpandableSettingsGroup(")
            .substringBefore("@Composable\nprivate fun LockedSettingsGroup")

        assertFalse(group.contains("animateContentSize"))
        assertFalse(group.contains("soft = !expanded"))
        assertTrue(group.contains("ToolboxItemSurface(colors = colors)"))
        assertTrue(group.contains("enter = expandVertically"))
        assertTrue(group.contains("exit = shrinkVertically"))
    }

    @Test
    fun nestedExpandableCardsUseOnlyAnimatedVisibilityForHeightChanges() {
        val experimental = source
            .substringAfter("private fun ExperimentalFeaturesOverviewCard(")
            .substringBefore("@Composable\nprivate fun ProjectCommunityEntrance")
        val background = source
            .substringAfter("private fun SettingsBackgroundImageCard(")
            .substringBefore("@Composable\nprivate fun SectionCaption")
        val interfaceEffects = source
            .substringAfter("private fun SettingsInterfaceEffectCard(")
            .substringBefore("@Composable\nprivate fun SettingsRenderMotionControls")

        assertFalse(experimental.contains("animateContentSize"))
        assertFalse(background.contains("animateContentSize"))
        assertFalse(interfaceEffects.contains("stiffness = settingsMotionSpringStiffness(\n                                    620f"))
        assertTrue(experimental.contains("enter = expandVertically"))
        assertTrue(background.contains("enter = expandVertically"))
        assertTrue(interfaceEffects.contains("enter = expandVertically"))
    }

    @Test
    fun floatingBottomBarKeepsLegacyModesAndAddsLiquidGlassAsAnIndependentRenderer() {
        val bottomBar = source
            .substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun bottomBarEffectLabel")
        val liquidBar = source
            .substringAfter("private fun LiquidGlassSettingsBottomBar(")
            .substringBefore("private fun LegacyFloatingSettingsBottomBar")
        val legacyBar = source
            .substringAfter("private fun LegacyFloatingSettingsBottomBar(")
            .substringBefore("private fun bottomBarEffectLabel")

        assertTrue(bottomBar.contains("SETTINGS_BOTTOM_BAR_LIQUID_GLASS"))
        assertTrue(bottomBar.contains("LiquidGlassSettingsBottomBar("))
        assertTrue(bottomBar.contains("LegacyFloatingSettingsBottomBar("))
        assertTrue(bottomBar.contains("SETTINGS_BOTTOM_BAR_FROSTED_GLASS"))
        assertTrue(bottomBar.contains("val hazeState = LocalSettingsHazeState.current"))
        assertTrue(bottomBar.contains("val hasHazeSource = hazeState != null"))
        assertFalse(bottomBar.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU"))
        assertFalse(bottomBar.contains("backdrop"))
        assertTrue(liquidBar.contains("FloatingBottomBarMode.LiquidGlass"))
        assertTrue(liquidBar.contains("hazeState: HazeState?"))
        assertTrue(liquidBar.contains("hazeState = hazeState"))
        assertFalse(liquidBar.contains("backdrop"))
        assertTrue(liquidBar.contains("liquidGlassCapsuleStretchScaleX"))
        assertTrue(liquidBar.contains("liquidGlassCapsulePressedScaleY"))
        assertTrue(liquidBar.contains("liquidGlassHighlightFollow"))
        assertTrue(liquidBar.contains("liquidGlassPanelElasticity"))
        assertTrue(legacyBar.contains("useFrostedGlassSurface"))
        assertTrue(legacyBar.contains("hazeEffect(state = hazeState"))
        assertFalse(legacyBar.contains("backdrop"))
        assertFalse(legacyBar.contains("FloatingBottomBar("))
    }

    @Test
    fun liquidGlassSettingsExposeTheFourCapsuleInteractionControls() {
        assertTrue(source.contains("\"胶囊形变\" to safe.capsuleStretch"))
        assertTrue(source.contains("\"拖动压缩\" to safe.capsulePress"))
        assertTrue(source.contains("\"高光跟随\" to safe.highlightFollow"))
        assertTrue(source.contains("\"边界弹性\" to safe.panelElasticity"))
    }
}
