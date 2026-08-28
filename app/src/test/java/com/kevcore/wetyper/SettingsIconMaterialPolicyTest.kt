package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsIconMaterialPolicyTest {
    @Test
    fun sanitizeKeepsIconMaterialInsideItsIndependentRanges() {
        val safe = SettingsIconMaterialPolicy.sanitize(
            SettingsIconMaterialPolicy.Params(
                effect = 99,
                colorMode = 99,
                gradientStart = 0x12345678,
                gradientEnd = 0x80445566.toInt(),
                glassAlpha = 99,
                blurPercent = -1,
                borderAlpha = 140,
                shadowAlpha = 90,
                shadowBlurDp = 80,
                shadowOffsetDp = -4
            )
        )

        assertEquals(SettingsIconMaterialPolicy.EFFECT_FROSTED_GLASS, safe.effect)
        assertEquals(SettingsIconMaterialPolicy.COLOR_MODE_DYNAMIC, safe.colorMode)
        assertEquals(0xFF345678.toInt(), safe.gradientStart)
        assertEquals(0xFF445566.toInt(), safe.gradientEnd)
        assertEquals(60, safe.glassAlpha)
        assertEquals(0, safe.blurPercent)
        assertEquals(100, safe.borderAlpha)
        assertEquals(50, safe.shadowAlpha)
        assertEquals(28, safe.shadowBlurDp)
        assertEquals(0, safe.shadowOffsetDp)
    }

    @Test
    fun dynamicColorModeUsesThemeColorsAndCustomModeKeepsStoredColors() {
        val custom = SettingsIconMaterialPolicy.Params(
            colorMode = SettingsIconMaterialPolicy.COLOR_MODE_CUSTOM,
            gradientStart = 0xFF112233.toInt(),
            gradientEnd = 0xFF445566.toInt()
        )
        val dynamic = custom.copy(colorMode = SettingsIconMaterialPolicy.COLOR_MODE_DYNAMIC)

        assertEquals(
            0xFF112233.toInt() to 0xFF445566.toInt(),
            SettingsIconMaterialPolicy.resolvedGradientColors(
                custom,
                0xFFABCDEF.toInt(),
                0xFF123456.toInt()
            )
        )
        assertEquals(
            0xFFABCDEF.toInt() to 0xFF123456.toInt(),
            SettingsIconMaterialPolicy.resolvedGradientColors(
                dynamic,
                0xFFABCDEF.toInt(),
                0xFF123456.toInt()
            )
        )
    }

    @Test
    fun iconMaterialUsesTheSettingsGlyphMaskWithoutAddingALogoCard() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val materialIcon = settings.substringAfter("private fun SettingsMaterialIcon(")
            .substringBefore("private fun loadSettingsMaterialIconMask(")
        val aboutIcon = settings.substringAfter("private fun AboutModuleIcon(")
            .substringBefore("private fun AboutModuleIdentity(")

        assertEquals(1, Regex("private fun SettingsMaterialIcon\\(").findAll(settings).count())
        assertTrue(settings.contains("iconMaterial = settingsIconMaterial"))
        assertTrue(settings.contains("params = safeIconMaterial"))
        assertTrue(materialIcon.contains("@DrawableRes drawableRes: Int"))
        assertTrue(materialIcon.contains("painterResource(drawableRes)"))
        assertTrue(materialIcon.contains("CompositingStrategy.Offscreen"))
        assertTrue(materialIcon.contains("BlendMode.DstIn"))
        assertTrue(settings.contains("private fun loadSettingsMaterialIconMask("))
        assertFalse(materialIcon.contains(".hazeSource("))
        assertFalse(materialIcon.contains("cornerRadiusDp"))
        assertFalse(settings.contains("LegacySettingsIconMaterialPreview"))
        assertTrue(aboutIcon.contains("painterResource(R.drawable.icon)"))
        assertFalse(aboutIcon.contains("SettingsMaterialIcon("))
    }

    @Test
    fun bottomTabsUseTheRequestedIconifySelectedAndUnselectedGlyphs() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()

        assertTrue(settings.contains("listOf(\"快捷\", \"面板\", \"外观\", \"模块\")"))
        assertTrue(settings.contains("\"模块\" -> SettingsBottomTabIconKind.Module"))
        listOf(
            "ic_iconify_lightning_line.xml" to "Iconify: si:lightning-line",
            "ic_iconify_lightning_fill.xml" to "Iconify: si:lightning-fill",
            "ic_iconify_keyboard_rounded.xml" to "Iconify: material-symbols:keyboard-rounded",
            "ic_iconify_keyboard_outline_rounded.xml" to
                "Iconify: material-symbols:keyboard-outline-rounded",
            "ic_iconify_color_filter_outline.xml" to "Iconify: ion:color-filter-outline",
            "ic_iconify_color_filter_sharp.xml" to "Iconify: ion:color-filter-sharp",
            "ic_iconify_home_line_duotone.xml" to "Iconify: solar:home-line-duotone",
            "ic_iconify_home_bold.xml" to "Iconify: solar:home-bold"
        ).forEach { (fileName, source) ->
            val vector = File("src/main/res/drawable/$fileName").readText()
            assertTrue(vector.contains(source))
            assertTrue(vector.contains("android:pathData="))
        }
        assertTrue(settings.contains("SettingsBottomTabIconKind.Quick -> if (selected)"))
        assertTrue(settings.contains("SettingsBottomTabIconKind.Panel -> if (selected)"))
        assertTrue(settings.contains("SettingsBottomTabIconKind.Appearance -> if (selected)"))
        assertTrue(settings.contains("SettingsBottomTabIconKind.Module -> if (selected)"))
    }

    @Test
    fun utilityActionsUseTheRequestedIconifyGlyphs() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val expectedSources = listOf(
            "ic_iconify_search.xml" to "Iconify: material-symbols:search-rounded",
            "ic_iconify_community.xml" to "Iconify: boxicons:community",
            "ic_iconify_refresh.xml" to "Iconify: ic:round-refresh",
            "ic_iconify_expand_more.xml" to "Iconify: mingcute:down-line",
            "ic_iconify_arrow_back.xml" to "Iconify: line-md:arrow-left"
        )

        expectedSources.forEach { (fileName, source) ->
            assertTrue(File("src/main/res/drawable/$fileName").readText().contains(source))
        }
        assertTrue(
            settings.contains(
                "TopbarLineIconKind.Search -> R.drawable.ic_iconify_search"
            )
        )
        assertTrue(
            settings.substringAfter("title = \"酷安社区\"")
                .substringBefore("title = \"交流社群\"")
                .contains("iconRes = R.drawable.ic_iconify_community")
        )
        assertFalse(File("src/main/res/drawable/ic_topbar_search.xml").exists())
    }
}
