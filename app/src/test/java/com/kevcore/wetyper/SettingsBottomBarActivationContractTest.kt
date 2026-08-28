package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBottomBarActivationContractTest {
    private val settings = File(
        "src/main/java/com/kmodules/wxswipe/SettingsActivity.kt"
    ).readText()

    @Test
    fun startupRecoveryRunsOnlyAtTheOuterColdStartBoundary() {
        assertEquals(
            0,
            Regex("""mutableIntStateOf\(applyAndPersistSettingsMaterialStartupPolicy\(prefs\)\)""")
                .findAll(settings)
                .count()
        )
        assertTrue(settings.contains("applyAndPersistSettingsMaterialStartupPolicy(prefs)"))
        assertTrue(settings.contains("startupBottomBarEffect = preparedBottomBarEffect"))
        assertTrue(settings.contains("WeTyperSettingsApp(it, startupBottomBarEffect)"))
        assertTrue(settings.contains("withContext(Dispatchers.IO)"))
    }

    @Test
    fun pageConsumesTheAppOwnedEffectAndRefreshesItThroughTheSetter() {
        assertTrue(
            settings.contains(
                "val settingsBottomBarEffect = LocalSettingsInterfaceEffect.current"
            )
        )
        assertTrue(
            settings.contains(
                "interfaceEffectSetter(readSettingsBottomBarEffect(prefs))"
            )
        )
        val screen = settings.substringAfter("private fun WeTyperSettingsScreen(")
        assertFalse(screen.contains("var settingsBottomBarEffect by remember"))
        val app = settings.substringAfter("internal fun WeTyperSettingsApp(")
        assertFalse(app.contains("applyAndPersistSettingsMaterialStartupPolicy(prefs)"))
    }

    @Test
    fun liquidSelectionReachesTheHazeRendererAndReportsFallbackState() {
        val renderer = settings
            .substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun LiquidGlassSettingsBottomBar(")

        assertTrue(renderer.contains("renderer=\$renderer"))
        assertTrue(renderer.contains("\"legacy\""))
        assertTrue(renderer.contains("\"liquid_haze\""))
        assertTrue(renderer.contains("\"liquid_haze_fallback\""))
        assertTrue(
            renderer.contains(
                "if (hasHazeSource) \"liquid_haze\" else \"liquid_haze_fallback\""
            )
        )
        assertTrue(renderer.contains("val hasHazeSource = hazeState != null"))
        assertTrue(renderer.contains("haze=\$hasHazeSource"))
        assertTrue(renderer.contains("LiquidGlassSettingsBottomBar("))
        assertTrue(renderer.contains("safeEffect == SETTINGS_BOTTOM_BAR_LIQUID_GLASS"))
        assertTrue(renderer.contains("hazeState = hazeState"))
        assertFalse(renderer.contains("legacy_fallback_api"))
        assertFalse(renderer.contains("backdrop"))
    }

    @Test
    fun startupMarkerUsesTheStableSharedHazeGraph() {
        assertTrue(settings.contains("val hazeState = rememberHazeState()"))
        assertTrue(
            settings.contains(
                "LaunchedEffect(settingsBottomBarEffect)"
            )
        )
        assertTrue(settings.contains("repeat(30) { awaitFrame() }"))
        assertTrue(settings.contains("markSettingsMaterialStartupSuccess(prefs, settingsBottomBarEffect)"))
        assertTrue(settings.contains("hazeState = hazeState"))
        assertFalse(settings.contains("bottomBarHazeConsumerReady"))
        assertFalse(settings.contains("bottomBarSamplingEnabled"))
    }
}
