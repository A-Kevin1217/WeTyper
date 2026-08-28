package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBottomBarPolicyTest {
    @Test
    fun miuiAdapterWinsWhenBothFamiliesExposeSignals() {
        val adapter = SystemBottomBarPolicy.selectAdapter(
            miuiSignals = MiuiBottomBarPolicy.DeviceSignals(bottomSupport = "1"),
            universalSignals = OppoBottomBarPolicy.DeviceSignals(oplusRom = "ColorOS 15")
        )

        assertEquals(SystemBottomBarAdapter.MIUI, adapter)
    }

    @Test
    fun supportedNonMiuiRomUsesUniversalAdapter() {
        val adapter = SystemBottomBarPolicy.selectAdapter(
            miuiSignals = MiuiBottomBarPolicy.DeviceSignals(
                manufacturer = "samsung",
                brand = "samsung"
            ),
            universalSignals = OppoBottomBarPolicy.DeviceSignals(
                harmonyVersion = "HarmonyOS 5"
            )
        )

        assertEquals(SystemBottomBarAdapter.UNIVERSAL, adapter)
    }

    @Test
    fun unknownRomDoesNotInstallAnAdapter() {
        val adapter = SystemBottomBarPolicy.selectAdapter(
            miuiSignals = MiuiBottomBarPolicy.DeviceSignals(
                manufacturer = "samsung",
                brand = "samsung"
            ),
            universalSignals = OppoBottomBarPolicy.DeviceSignals(
                display = "generic-userdebug",
                fingerprint = "generic/test"
            )
        )

        assertEquals(SystemBottomBarAdapter.NONE, adapter)
    }

    @Test
    fun explicitUnifiedValueOverridesLegacyMirrors() {
        assertFalse(
            SystemBottomBarPolicy.enabledFromStoredValues(
                hasUnifiedValue = true,
                unifiedValue = false,
                legacyMiuiValue = true,
                legacyUniversalValue = true
            )
        )
        assertTrue(
            SystemBottomBarPolicy.enabledFromStoredValues(
                hasUnifiedValue = true,
                unifiedValue = true,
                legacyMiuiValue = false,
                legacyUniversalValue = false
            )
        )
    }

    @Test
    fun legacyValuesAreOnlyUsedWhenUnifiedValueIsMissing() {
        assertTrue(
            SystemBottomBarPolicy.enabledFromStoredValues(
                hasUnifiedValue = false,
                unifiedValue = false,
                legacyMiuiValue = true,
                legacyUniversalValue = false
            )
        )
        assertFalse(
            SystemBottomBarPolicy.enabledFromStoredValues(
                hasUnifiedValue = false,
                unifiedValue = false,
                legacyMiuiValue = false,
                legacyUniversalValue = false
            )
        )
    }

    @Test
    fun disabledUnifiedSwitchClearsBothLegacyMirrors() {
        assertEquals(
            SystemBottomBarPolicy.LegacyFlags(false, false),
            SystemBottomBarPolicy.legacyFlags(enabled = false, adapter = SystemBottomBarAdapter.MIUI)
        )
        assertEquals(
            SystemBottomBarPolicy.LegacyFlags(false, false),
            SystemBottomBarPolicy.legacyFlags(enabled = false, adapter = SystemBottomBarAdapter.UNIVERSAL)
        )
    }

    @Test
    fun sourceExposesOneSwitchAndNoVisibleColorSwitch() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val group = settings.substringAfter("title = \"系统底栏\"")
            .substringBefore("title = \"Logo 与字体\"")
        val systemControls = group.substringBefore("M3Text(\"图标替换\"")

        assertTrue(systemControls.contains("AppearanceSectionSwitch("))
        assertTrue(systemControls.contains("checked = systemBottomEnabled"))
        assertTrue(systemControls.contains("SystemBottomBarPolicy.currentAdapter()"))
        assertFalse(systemControls.contains("InlineSegmentedTabs("))
        assertFalse(systemControls.contains("title = \"底栏颜色\""))
        assertFalse(systemControls.contains("title = \"跟随键盘背景\""))
        assertFalse(systemControls.contains("title = \"手动颜色\""))
    }

    @Test
    fun searchIndexUsesAutomaticSemantics() {
        val search = File("src/main/java/com/kevcore/wetyper/SettingsSearchIndexPolicy.kt").readText()

        listOf(
            "自动适配",
            "当前系统",
            "动态取色",
            "背景采样",
            "背景融合",
            "图标替换"
        ).forEach { keyword ->
            assertTrue("missing automatic bottom-bar search keyword: $keyword", search.contains(keyword))
        }
        listOf(
            "适配类型",
            "底栏颜色",
            "跟随键盘背景",
            "手动颜色",
            "再次点击关闭"
        ).forEach { keyword ->
            assertFalse("obsolete bottom-bar search keyword: $keyword", search.contains(keyword))
        }
    }
}
