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
        assertTrue(settings.contains("M3Text(\"WeTyper\""))
        assertTrue(settings.contains("AboutTitleBarIdentityActions("))
        assertTrue(settings.contains("onLogoDoubleClick = onAboutLogoDoubleClick"))
        assertTrue(settings.contains(".combinedClickable("))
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

// Source: AboutDetailsDebugAndPlaceholderContractTest.kt
class AboutDetailsDebugAndPlaceholderContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val provider = File("src/main/java/com/kevcore/wetyper/ui/about/AboutInfoProvider.kt").readText()
    private val state = File("src/main/java/com/kevcore/wetyper/ui/about/AboutUiState.kt").readText()
    private val styles = File("src/main/res/values/styles.xml").readText()
    private val logger = File("src/main/java/com/kevcore/wetyper/PersistentDebugLogger.kt").readText()

    @Test fun debugControlsLiveOnlyInAboutDetailsPage() {
        val details = settings.substringAfter("private fun WeTyperAboutDetailsPage(")
            .substringBefore("private fun AboutDetailsHero(")
        val experimental = settings.substringAfter("private fun ExperimentalFeaturesOverviewCard(")
            .substringBefore("private fun ProjectCommunityEntrance(")

        assertTrue(details.contains("title = \"调试模式\""))
        assertTrue(details.contains("title = \"日志存储上限\""))
        assertTrue(details.contains("onDebugLogEnabledChange"))
        assertTrue(details.contains("onDebugLogMaxMbChange"))
        assertFalse(experimental.contains("调试模式"))
        assertFalse(experimental.contains("日志存储上限"))
        assertFalse(experimental.contains("debugLogEnabled"))
        assertFalse(experimental.contains("debugLogMaxMb"))
    }

    @Test fun unavailableDataDoesNotCreatePlaceholderRows() {
        val row = settings.substringAfter("private fun AboutDetailsInfoRow(")
            .substringBefore("private fun AboutDetailsCopyButton(")

        assertFalse(row.contains("暂不可用"))
        assertFalse(provider.contains("已连接，版本暂不可用"))
        assertFalse(provider.contains("ifBlank { \"暂不可用\" }"))
        assertTrue(settings.contains("if (!uiState.loading && versionRows.isNotEmpty()) item"))
        assertTrue(settings.contains("if (!uiState.loading && deviceRows.isNotEmpty()) item"))
        assertTrue(settings.contains("if (!uiState.loading && permissionRows.isNotEmpty()) item"))
    }

    @Test fun detailsPageOwnsFullWindowBackgroundAndCollapsedBarMask() {
        assertTrue(styles.contains("android:windowIsTranslucent\">false"))
        assertTrue(styles.contains("android:windowShowWallpaper\">false"))
        assertTrue(settings.contains("WindowCompat.setDecorFitsSystemWindows(window, false)"))
        assertTrue(settings.contains("window.statusBarColor = AndroidColor.TRANSPARENT"))
        assertTrue(settings.contains("window?.statusBarColor = AndroidColor.TRANSPARENT"))
        assertFalse(settings.contains("window?.statusBarColor = AboutDetailsBackground.toArgb()"))
        assertTrue(settings.contains(".fillMaxSize()\n            .zIndex(20f)"))
        assertTrue(settings.contains(".statusBarsPadding()"))
        assertTrue(settings.contains("val barProgress = ((collapseProgress - 0.08f) / 0.35f).coerceIn(0f, 1f)"))
        assertTrue(settings.contains("val titleProgress = ((collapseProgress - 0.65f) / 0.35f).coerceIn(0f, 1f)"))
        assertTrue(settings.contains(".hazeEffect(state = hazeState, style = hazeStyle)"))
        assertTrue(settings.contains("fallbackTint = HazeTint(Color(0xFF0B1628).copy(alpha = 0.88f))"))
        assertFalse(settings.contains("Color(0xFF0B1628).copy(alpha = 0.34f)"))
        assertTrue(settings.contains("// In the expanded state the status bar must remain part of the details page background."))
        assertTrue(settings.contains(".zIndex(10f)"))
        assertFalse(settings.contains("scrollProgress == 1f"))
    }

    @Test fun serviceAndEnvironmentRowsKeepReadableAndSynchronizedSemantics() {
        assertTrue(settings.contains("formatAboutServiceDisplayValue(it)"))
        assertTrue(settings.contains("fontFamily = if (row.monospace) FontFamily.Monospace else FontFamily.Default"))
        assertTrue(settings.contains("maxLines = row.maxLines"))
        assertTrue(settings.contains("AboutDetailsStatusSpec(\"模块状态\", uiState.moduleRuntimeLabel)"))
        assertTrue(settings.contains("AboutDetailsStatusSpec(\"当前特权\", uiState.privilege)"))
        assertTrue(settings.contains("AboutDetailsStatusSpec(\"输入法状态\", uiState.imeSummaryLabel)"))
        assertEquals(1, Regex("AboutDetailsStatusSpec\\(\"当前特权\"").findAll(settings).count())
        assertEquals(1, Regex("AboutDetailsStatusSpec\\(\"加载方式\"").findAll(settings).count())
        assertTrue(settings.contains("add(AboutDetailsInfoSpec(\"主架构\", it))"))
        assertFalse(settings.contains("add(AboutDetailsInfoSpec(\"支持的 ABI\", it))"))
        assertTrue(state.contains("appendLine(\"支持的 ABI：\$it\")"))
        assertTrue(provider.contains("moduleDetectedActive"))
        assertTrue(provider.contains("serviceSnapshot != null || RemoteConfigSyncCoordinator.isBound()"))
    }

    @Test fun detailActionsUseImmediateOperationIconsAndDebugActionsStayOffUntilEnabled() {
        assertTrue(settings.contains("AboutDetailsActionIcon.Copy"))
        assertTrue(settings.contains("AboutDetailsActionIcon.Refresh"))
        assertTrue(settings.contains("AboutDetailsActionIcon.Archive"))
        assertTrue(settings.contains("AboutDetailsActionIcon.Delete"))
        assertTrue(settings.contains("title = \"复制完整环境信息\""))
        assertTrue(settings.contains("title = \"导出日志\""))
        assertTrue(settings.contains("title = \"清除日志\""))
        assertTrue(settings.contains("visible = debugLogEnabled"))
        assertTrue(settings.contains("PersistentDebugLogger.archiveCurrentSession()"))
        assertTrue(settings.contains("PersistentDebugLogger.clearStoredLogs()"))
        assertTrue(settings.contains("withContext(Dispatchers.IO)"))
        assertTrue(logger.contains("fun archiveCurrentSession(): Boolean"))
        assertTrue(logger.contains("fun clearStoredLogs(): Boolean"))
    }
}
