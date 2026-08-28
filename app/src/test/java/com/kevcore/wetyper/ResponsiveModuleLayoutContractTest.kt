package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsiveModuleLayoutContractTest {
    private val settings = File(
        "src/main/java/com/kmodules/wxswipe/SettingsActivity.kt"
    ).readText()

    @Test
    fun floatingBarKeepsFourReadableSingleLineTargetsAcrossWindowWidths() {
        assertEquals(288, SettingsTabletLayoutPolicy.bottomBarWidthDp(320))
        assertEquals(411, SettingsTabletLayoutPolicy.bottomBarWidthDp(443))
        assertEquals(480, SettingsTabletLayoutPolicy.bottomBarWidthDp(600))
        assertEquals(560, SettingsTabletLayoutPolicy.bottomBarWidthDp(720))
        assertEquals(560, SettingsTabletLayoutPolicy.bottomBarWidthDp(900))
        assertEquals(560, SettingsTabletLayoutPolicy.bottomBarWidthDp(1400))

        val bottomBar = settings.substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun bottomBarEffectLabel")
        val bottomTab = settings.substringAfter("private fun RowScope.SettingsBottomTab(")
            .substringBefore("private enum class SettingsBottomTabIconKind")
        val bottomIcon = settings.substringAfter("private fun SettingsBottomTabIcon(")
            .substringBefore("private fun UnifiedGestureKeyboardMap(")
        assertTrue(settings.contains("listOf(\"快捷\", \"面板\", \"外观\", \"模块\")"))
        assertTrue(bottomBar.contains("labels.forEachIndexed"))
        assertTrue(bottomTab.contains(".weight(1f)"))
        assertTrue(bottomTab.contains("maxLines = 1"))
        assertTrue(bottomIcon.contains(".size(22.dp)"))
    }

    @Test
    fun moduleDetailsUseReadableBalancedColumnsOnlyWhenBothSidesHaveRoom() {
        assertFalse(SettingsTabletLayoutPolicy.usesModuleDetailsTwoPane(320, 720))
        assertFalse(SettingsTabletLayoutPolicy.usesModuleDetailsTwoPane(443, 900))
        assertFalse(SettingsTabletLayoutPolicy.usesModuleDetailsTwoPane(600, 400))
        assertTrue(SettingsTabletLayoutPolicy.usesModuleDetailsTwoPane(700, 400))
        assertTrue(SettingsTabletLayoutPolicy.usesModuleDetailsTwoPane(720, 1000))
        assertTrue(SettingsTabletLayoutPolicy.usesModuleDetailsTwoPane(900, 1200))
        assertEquals(1280, SettingsTabletLayoutPolicy.moduleDetailsContentWidthDp(1400))
        assertEquals(14, SettingsTabletLayoutPolicy.moduleDetailsHorizontalPaddingDp(320))
        assertEquals(18, SettingsTabletLayoutPolicy.moduleDetailsHorizontalPaddingDp(443))
        assertEquals(20, SettingsTabletLayoutPolicy.moduleDetailsHorizontalPaddingDp(720))
        assertEquals(24, SettingsTabletLayoutPolicy.moduleDetailsHorizontalPaddingDp(1400))
        assertTrue(SettingsTabletLayoutPolicy.moduleDetailsPaneWidthDp(720) >= 320)

        val details = settings.substringAfter("private fun WeTyperAboutDetailsPage(")
            .substringBefore("private fun AboutDetailsTopBar(")
        assertTrue(details.contains("SettingsTabletLayoutPolicy.usesModuleDetailsTwoPane("))
        assertTrue(details.contains(".moduleDetailsContentWidthDp(detailsWidthDp)"))
        assertTrue(details.contains("AboutDetailsBalancedColumns("))
        assertTrue(details.contains("runtimeSection()"))
        assertTrue(details.contains("versionSection()"))
        assertTrue(details.contains("deviceSection()"))
        assertTrue(details.contains("projectSection()"))
        assertTrue(details.contains("supportSection()"))
        assertTrue(details.contains("debugSection()"))
        assertTrue(
            details.contains(
                "left = {\n                                runtimeSection()\n                                supportSection()\n                                debugSection()"
            )
        )
        assertTrue(
            details.contains(
                "right = {\n                                versionSection()\n                                deviceSection()\n                                projectSection()"
            )
        )
        assertFalse(details.contains("permissionSection()"))
        assertFalse(details.contains("val debugTwoPane = maxWidth >= 640.dp"))
        assertFalse(details.contains("horizontalArrangement = Arrangement.spacedBy(20.dp)"))

        val topBar = settings.substringAfter("private fun AboutDetailsTopBar(")
            .substringBefore("private fun AboutDetailsBackButton(")
        assertTrue(details.contains("contentWidth = topBarContentWidth"))
        assertTrue(details.contains("contentHorizontalPadding = topBarHorizontalPadding"))
        assertTrue(topBar.contains(".width(contentWidth)"))
        assertTrue(topBar.contains(".padding(horizontal = contentHorizontalPadding)"))
        assertFalse(topBar.contains(".widthIn(max = 760.dp)"))
    }

    @Test
    fun detailedSettingsUseDrawerOnlyOnMediumWindows() {
        assertFalse(SettingsTabletLayoutPolicy.usesDetailDrawer(599))
        assertTrue(SettingsTabletLayoutPolicy.usesDetailDrawer(600))
        assertEquals(360, SettingsTabletLayoutPolicy.detailDrawerWidthDp(600))
        assertEquals(480, SettingsTabletLayoutPolicy.detailDrawerWidthDp(800))
        assertEquals(560, SettingsTabletLayoutPolicy.detailDrawerWidthDp(1200))
    }

    @Test
    fun shortLandscapeCompactsOnlyHeroSpacingWhileKeepingTypographyStable() {
        assertTrue(SettingsTabletLayoutPolicy.usesCompactModuleDetailsHero(400))
        assertFalse(SettingsTabletLayoutPolicy.usesCompactModuleDetailsHero(520))
        assertFalse(SettingsTabletLayoutPolicy.usesCompactModuleDetailsHero(900))
        assertEquals(4, SettingsTabletLayoutPolicy.moduleDetailsHeroTopSpacingDp(400))
        assertEquals(10, SettingsTabletLayoutPolicy.moduleDetailsHeroTopSpacingDp(520))
        assertEquals(10, SettingsTabletLayoutPolicy.moduleDetailsHeroTopSpacingDp(900))

        val hero = settings.substringAfter("private fun AboutDetailsHero(")
            .substringBefore("private fun AboutDetailsStatusPill(")
        assertTrue(hero.contains("modifier = Modifier.size(if (compact) 72.dp else 88.dp)"))
        assertTrue(hero.contains("text = \"WeTyper\""))
        assertTrue(hero.contains("fontSize = 32.sp"))
        assertFalse(hero.contains("if (compact) 28"))
    }
}
