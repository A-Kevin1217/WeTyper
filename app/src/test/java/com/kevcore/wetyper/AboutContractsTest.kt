package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: AboutHeaderActionLayoutPolicyTest.kt
class AboutHeaderActionLayoutPolicyTest {
    @Test fun normalPortraitWidthsKeepAllThreeActionsInOneRow() {
        assertTrue(AboutHeaderActionLayoutPolicy.itemWidthDp(360) > 0)
        assertTrue(AboutHeaderActionLayoutPolicy.itemWidthDp(412) > 0)
        assertTrue(AboutHeaderActionLayoutPolicy.itemWidthDp(480) > 0)
    }
    @Test fun extremeWidthsStillProduceThreeBoundedRowCells() {
        val minimum = AboutHeaderActionLayoutPolicy.minimumSingleRowWidthDp
        assertEquals(1, AboutHeaderActionLayoutPolicy.itemWidthDp(0))
        assertTrue(AboutHeaderActionLayoutPolicy.itemWidthDp(minimum) >= AboutHeaderActionLayoutPolicy.MIN_ACTION_WIDTH_DP)
        assertTrue(minimum >= 3 * AboutHeaderActionLayoutPolicy.MIN_ACTION_WIDTH_DP)
    }
}

// Source: AboutPageHeaderResponsiveActionsContractTest.kt
class AboutPageHeaderResponsiveActionsContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun aboutHeaderOwnsSubtitleOnceAndActionsStayInOneCompleteRow() {
        val subtitles = Regex("val settingsPageSubtitles = remember \\{ listOf\\(([^)]*)\\) \\}")
            .find(settings)
            ?.groupValues
            ?.get(1)
            .orEmpty()
        assertTrue(subtitles.endsWith("\"\""))
        assertEquals(1, Regex("M3Text\\(\"WeTyper\"").findAll(settings).count())
        assertTrue(settings.contains("AboutTitleBarIdentityActions(colors, onOpenAboutUrl)"))
        assertTrue(settings.contains("if (maxWidth >= 760.dp)"))
        assertFalse(settings.contains("ModuleAuthorSection(colors)"))
        val header = settings.substring(
            settings.indexOf("private fun AboutTitleBarIdentityActions("),
            settings.indexOf("private fun openExternalUrlSafely(")
        )
        assertEquals(1, Regex("M3Text\\(\"WeTyper\"").findAll(header).count())
        assertEquals(1, Regex("微信输入法增强模块").findAll(header).count())
        val actions = settings.substring(
            settings.indexOf("private fun ProjectCommunityTextLinkGrid("),
            settings.indexOf("private fun ExperimentalFeaturesOverviewCard(")
        )
        listOf("项目主页", "酷安社区", "交流社群").forEach { title ->
            assertEquals("$title must appear exactly once in the about action model", 1, Regex("title = \\\"$title\\\"").findAll(actions).count())
        }
        assertTrue(actions.contains("modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)"))
        assertFalse(actions.contains("FlowRow("))
        assertFalse(actions.contains("EmergencyWrap"))
        assertTrue(settings.contains("softWrap = false"))
        assertTrue(settings.contains("overflow = TextOverflow.Visible"))
    }
}
