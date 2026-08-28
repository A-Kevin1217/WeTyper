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

class AboutTopBarBlurTransitionTest {
    @Test fun blurRadiusOnlyChangesWhileLeavingThePageTop() {
        assertEquals(0f, aboutTopBarBlurTransition(0f), 0.0001f)
        assertEquals(0.5f, aboutTopBarBlurTransition(0.07f), 0.0001f)
        assertEquals(1f, aboutTopBarBlurTransition(0.14f), 0.0001f)
        assertEquals(1f, aboutTopBarBlurTransition(0.20f), 0.0001f)
        assertEquals(1f, aboutTopBarBlurTransition(0.30f), 0.0001f)
        assertEquals(1f, aboutTopBarBlurTransition(0.48f), 0.0001f)
        assertEquals(1f, aboutTopBarBlurTransition(0.65f), 0.0001f)
        assertEquals(1f, aboutTopBarBlurTransition(1f), 0.0001f)
    }

    @Test fun designStrengthMapsIntoTheProgressiveShaderEffectiveRange() {
        assertEquals(56f, aboutTopBarEffectiveBlurDp(350f, 3f), 0.0001f)
        assertEquals(56f, aboutTopBarEffectiveBlurDp(350f, 4f), 0.0001f)
        assertEquals(28f, aboutTopBarEffectiveBlurDp(175f, 3f), 0.0001f)
        assertEquals(0f, aboutTopBarEffectiveBlurDp(0f, 3f), 0.0001f)
    }

    @Test fun gaussianFalloffIsContinuousAndBiasedTowardTheLowerEdge() {
        assertEquals(0f, aboutTopBarGaussianFalloffProgress(0f), 0.0001f)
        assertTrue(aboutTopBarGaussianFalloffProgress(0.25f) < 0.10f)
        assertTrue(aboutTopBarGaussianFalloffProgress(0.50f) < 0.40f)
        assertTrue(aboutTopBarGaussianFalloffProgress(0.75f) > 0.65f)
        assertEquals(1f, aboutTopBarGaussianFalloffProgress(1f), 0.0001f)
    }

    @Test fun titleWaitsForTheNavigationMaterialBeforeTakingOver() {
        assertEquals(0f, aboutTopBarTitleTransition(0.66f), 0.0001f)
        assertTrue(aboutTopBarTitleTransition(0.84f) > 0f)
        assertTrue(aboutTopBarTitleTransition(0.94f) < 1f)
        assertEquals(1f, aboutTopBarTitleTransition(1f), 0.0001f)
    }
}

// Source: AboutDetailsDebugAndPlaceholderContractTest.kt
class AboutDetailsDebugAndPlaceholderContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val provider = File("src/main/java/com/kevcore/wetyper/ui/about/AboutInfoProvider.kt").readText()
    private val state = File("src/main/java/com/kevcore/wetyper/ui/about/AboutUiState.kt").readText()
    private val styles = File("src/main/res/values/styles.xml").readText()
    private val logger = File("src/main/java/com/kevcore/wetyper/PersistentDebugLogger.kt").readText()
    private val activationTracker = File("src/main/java/com/xposed/wetypehook/ModuleActivationTracker.kt").readText()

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

    @Test fun loadingKeepsStableSkeletonRowsAndCompletedDataKeepsFallbackRows() {
        val row = settings.substringAfter("private fun AboutDetailsInfoRow(")
            .substringBefore("private fun AboutDetailsCopyButton(")

        assertFalse(row.contains("暂不可用"))
        assertFalse(provider.contains("已连接，版本暂不可用"))
        assertFalse(provider.contains("ifBlank { \"暂不可用\" }"))
        assertTrue(settings.contains("if (uiState.loading) {"))
        assertTrue(settings.contains("AboutDetailsSkeletonStatusCard(pageColors)"))
        assertTrue(settings.contains("AboutDetailsSkeletonInfoCard(pageColors, rowCount = 6)"))
        assertTrue(settings.contains("AboutDetailsSkeletonInfoCard(pageColors, rowCount = 3)"))
        assertTrue(settings.contains("AboutDetailsSkeletonActionCard("))
        assertTrue(settings.contains("rowCount = 3"))
        assertTrue(settings.contains("footerRow = true"))
        assertTrue(settings.contains("AboutDetailsSkeletonDebugCard(pageColors)"))
        assertTrue(settings.contains("rows = versionRows.ifEmpty {"))
        assertTrue(settings.contains("rows = deviceRows.ifEmpty {"))
        assertTrue(settings.contains("AboutDetailsInfoSpec(\"版本信息\", \"未检测到\")"))
        assertTrue(settings.contains("AboutDetailsInfoSpec(\"设备信息\", \"未检测到\")"))
        assertTrue(settings.contains("private val AboutDetailsStatusRowHeight = 80.dp"))
        assertTrue(settings.contains("private val AboutDetailsInfoRowHeight = 88.dp"))
        assertTrue(settings.contains(".height(AboutDetailsStatusRowHeight)"))
        assertTrue(settings.contains(".height(AboutDetailsInfoRowHeight)"))
        assertTrue(settings.contains("rememberInfiniteTransition(label = \"about-details-skeleton-shimmer\")"))
        assertTrue(settings.contains("animateFloat("))
        assertTrue(settings.contains("LinearEasing"))
        assertTrue(settings.contains("shimmerX"))
        assertTrue(settings.contains("Brush.linearGradient("))
        assertTrue(settings.contains("label = \"about-details-skeleton-shimmer-x\""))
        assertFalse(settings.contains("about-status-skeleton-shimmer"))
        assertFalse(settings.contains("about-info-skeleton-shimmer"))
        assertFalse(settings.contains("about-action-skeleton-shimmer"))
        assertFalse(settings.contains("about-debug-skeleton-shimmer"))
        assertTrue(settings.contains("AboutDetailsActionSkeletonRowHeight"))
        assertTrue(settings.contains("AboutDetailsDebugSkeletonHeight"))
        assertFalse(settings.contains("about-status-skeleton-shimmer-progress"))
        assertFalse(settings.contains("scaleX = shimmer"))
        assertFalse(settings.contains("scaleY = shimmer"))
        assertFalse(settings.contains("translationY = shimmer"))
        assertFalse(settings.contains("permissionRows"))
    }

    @Test fun detailsPageOwnsFullWindowBackgroundAndCollapsedBarMask() {
        val details = settings.substringAfter("private fun WeTyperAboutDetailsPage(")
            .substringBefore("@Composable\nprivate fun AboutDetailsTopBar(")
        val topBar = settings.substringAfter("private fun AboutDetailsTopBar(")
            .substringBefore("@Composable\nprivate fun AboutDetailsBackButton(")
        val backButton = settings.substringAfter("private fun AboutDetailsBackButton(")
            .substringBefore("@Composable\nprivate fun AboutDetailsHero(")

        assertTrue(styles.contains("android:windowIsTranslucent\">false"))
        assertTrue(styles.contains("android:windowShowWallpaper\">false"))
        assertTrue(settings.contains("WindowCompat.setDecorFitsSystemWindows(window, false)"))
        assertTrue(settings.contains("window.statusBarColor = AndroidColor.TRANSPARENT"))
        assertTrue(settings.contains("window?.statusBarColor = AndroidColor.TRANSPARENT"))
        assertFalse(settings.contains("window?.statusBarColor = AboutDetailsBackground.toArgb()"))
        assertTrue(Regex("\\.fillMaxSize\\(\\)\\s*\\.zIndex\\(20f\\)").containsMatchIn(settings))
        assertTrue(settings.contains(".statusBarsPadding()"))
        assertTrue(details.contains("val blurProgress = aboutTopBarBlurTransition(collapseProgress)"))
        assertTrue(settings.contains("internal fun aboutTopBarBlurTransition(collapseProgress: Float): Float"))
        assertTrue(settings.contains("start = 0f"))
        assertTrue(settings.contains("end = 0.14f"))
        assertTrue(details.contains("val titleProgress = aboutTopBarTitleTransition(collapseProgress)"))
        assertTrue(settings.contains("internal fun aboutTopBarTitleTransition(collapseProgress: Float): Float"))
        assertTrue(settings.contains("private const val AboutDetailsTopBarDesignBlurStrength = 350f"))
        assertTrue(settings.contains("private const val AboutDetailsTopBarMaxBlurDp = 56f"))
        assertTrue(details.contains("val topBarDesignBlurStrength = AboutDetailsTopBarDesignBlurStrength"))
        assertTrue(details.contains("val topBarEffectiveMaxBlurDp = aboutTopBarEffectiveBlurDp("))
        assertTrue(details.contains("val topBarBlurDp = topBarEffectiveMaxBlurDp * blurProgress"))
        assertTrue(details.contains("backgroundColor = AboutDetailsBackground"))
        assertTrue(details.contains("alpha = 0.032f * blurProgress"))
        assertTrue(details.contains("noiseFactor = 0.012f * blurProgress"))
        assertTrue(details.contains("alpha = 0.90f * blurProgress"))
        assertTrue(details.contains("val detailsBackdropState = rememberHazeState()"))
        assertTrue(details.contains("LocalSettingsHazeState provides detailsBackdropState"))
        assertTrue(details.contains(".hazeSource(state = detailsBackdropState, zIndex = 0f)"))
        assertTrue(details.contains(".matchParentSize()\n                        .background(AboutDetailsBackground)"))
        assertTrue(details.contains("HyperOsFluidBackground("))
        assertTrue(details.contains("profile = HyperOsFluidBackgroundProfile.About"))
        assertTrue(details.contains("motionSpeed = fluidMotionSpeed"))
        assertTrue(details.contains("val fluidMotionSpeed = if (settingsMotionSpeed == 0) 0f else 0.72f"))
        assertFalse(details.contains("powerSaveMode"))
        assertTrue(details.contains("colorTransitionSeconds = 4.8f"))
        assertTrue(details.contains("val aboutBackgroundAlpha"))
        assertFalse(details.contains("backgroundPath"))
        assertFalse(details.contains("backgroundResource"))
        assertTrue(details.contains("hazeState = detailsBackdropState"))
        assertTrue(settings.contains("AboutDetailsFluidBrandTitle("))
        assertTrue(details.contains("brandMotionPlaying = lifecycleStarted && fluidMotionSpeed > 0f"))
        assertTrue(settings.contains("brush = titleBrush"))
        assertTrue(settings.contains("phase = (phase + deltaSeconds / 5.8f) % 1f"))

        assertTrue(settings.contains("private val AboutDetailsToolbarHeight = 56.dp"))
        assertTrue(settings.contains("private val AboutDetailsTopBarFeatherHeight = 72.dp"))
        assertTrue(settings.contains("private val AboutDetailsTopBarFeatherOverlap = 12.dp"))
        assertTrue(settings.contains("private val AboutDetailsTopBarTransparentTail = 14.dp"))
        assertTrue(details.contains(".moduleDetailsHeroTopSpacingDp(detailsHeightDp)"))
        assertTrue(
            details.contains(
                "top = statusBarInset +\n" +
                    "                                AboutDetailsToolbarHeight +\n" +
                    "                                AboutDetailsTopBarFeatherHeight +\n" +
                    "                                16.dp +\n" +
                    "                                heroTopSpacing"
            )
        )
        assertTrue(topBar.contains("statusBarInset + AboutDetailsToolbarHeight + AboutDetailsTopBarFeatherHeight"))
        assertTrue(
            topBar.contains(
                "val blurLayerHeightPx = with(density) {\n" +
                    "        blurLayerHeight.toPx()\n" +
                    "    }.coerceAtLeast(1f)"
            )
        )
        assertTrue(topBar.contains("val coreHeightPx = with(density)"))
        assertTrue(topBar.contains("val featherStartYpx = with(density)"))
        assertTrue(topBar.contains("val featherEndYpx = with(density)"))
        assertTrue(topBar.contains("coreHeightPx / blurLayerHeightPx"))
        assertTrue(topBar.contains("featherStartYpx / blurLayerHeightPx"))
        assertTrue(topBar.contains("featherEndYpx / blurLayerHeightPx"))
        assertTrue(topBar.contains("val blurGradientStartY = 0f"))
        assertTrue(topBar.contains("val blurGradientEndY = blurLayerHeightPx * featherEndFraction"))
        assertTrue(topBar.contains("aboutTopBarGaussianFalloffProgress(fraction)"))
        assertTrue(topBar.contains("AboutDetailsTopBarFeatherHeight -"))
        assertTrue(topBar.contains("AboutDetailsTopBarTransparentTail"))
        assertTrue(topBar.contains(".height(blurLayerHeight)"))
        assertTrue(topBar.contains("compositingStrategy = CompositingStrategy.Offscreen"))
        assertTrue(topBar.contains("blendMode = BlendMode.DstIn"))
        assertTrue(topBar.contains("featherMask"))
        assertFalse(topBar.contains("if (clampedBlurProgress > 0.001f)"))
        assertTrue(topBar.contains("Modifier.hazeEffect(state = hazeState, style = hazeStyle)"))
        assertTrue(topBar.contains("blurEnabled = visualBlurProgress > 0.001f"))
        val hazeEffectBlock = topBar
            .substringAfter("Modifier.hazeEffect(state = hazeState, style = hazeStyle) {")
            .substringBefore("                        }")
        assertFalse(hazeEffectBlock.contains("alpha = visualBlurProgress"))
        assertFalse(topBar.contains("mask = blurMask"))
        assertTrue(topBar.contains("progressive = HazeProgressive.verticalGradient("))
        assertTrue(topBar.contains("easing = gaussianFalloffEasing"))
        assertTrue(topBar.contains("startY = blurGradientStartY"))
        assertTrue(topBar.contains("startIntensity = 1f"))
        assertTrue(topBar.contains("endY = blurGradientEndY"))
        assertTrue(topBar.contains("endIntensity = 0f"))
        assertTrue(topBar.contains("preferPerformance = false"))
        assertTrue(topBar.contains("expandLayerBounds = true"))
        assertTrue(topBar.contains("clipToAreasBounds = false"))
        assertTrue(topBar.contains("forceInvalidateOnPreDraw = true"))
        assertTrue(topBar.contains(".width(contentWidth)"))
        assertTrue(topBar.contains(".padding(horizontal = contentHorizontalPadding)"))
        assertTrue(
            topBar.indexOf("Modifier.hazeEffect(") <
                topBar.indexOf("Box(\n            modifier = Modifier\n                .fillMaxWidth()\n                .padding(top = statusBarInset)")
        )
        assertFalse(topBar.contains("protectionAlpha"))
        assertTrue(topBar.contains("Brush.verticalGradient("))
        assertTrue(topBar.contains("0f to Color(0xFF081A2E).copy(alpha = 0.10f)"))
        assertTrue(topBar.contains("Color(0xFF081A2E).copy(alpha = 0.066f)"))
        assertTrue(topBar.contains("Color(0xFF081A2E).copy(alpha = 0.038f)"))
        assertTrue(topBar.contains("featherEndFraction to Color.Transparent"))
        assertTrue(topBar.contains("1f to Color.Transparent"))
        assertFalse(topBar.contains("blurMask"))
        assertFalse(topBar.contains("Float.POSITIVE_INFINITY"))
        assertFalse(topBar.contains("Surface("))
        assertFalse(topBar.contains(".border("))
        assertFalse(topBar.contains(".shadow("))
        assertFalse(topBar.contains("AboutDetailsDivider("))
        assertFalse(topBar.contains(".background(Color("))
        assertTrue(topBar.contains("alpha = visualTitleProgress"))
        assertTrue(topBar.contains("(1f - visualTitleProgress) * 10.dp.toPx()"))
        assertTrue(topBar.contains("0.965f + visualTitleProgress * 0.035f"))

        assertTrue(backButton.contains(".size(48.dp)"))
        assertTrue(backButton.contains("targetValue = if (pressed) 0.94f else 1f"))
        assertTrue(backButton.contains("dampingRatio = 1f"))
        assertTrue(backButton.contains(".background(Color.White.copy(alpha = if (pressed) 0.10f else 0f))"))
        assertFalse(settings.contains("scrollProgress == 1f"))
    }

    @Test fun serviceAndEnvironmentRowsKeepReadableAndSynchronizedSemantics() {
        assertTrue(settings.contains("fontFamily = if (row.monospace) FontFamily.Monospace else FontFamily.Default"))
        assertTrue(settings.contains("maxLines = row.maxLines"))
        assertTrue(settings.contains("AboutDetailsStatusSpec(\"模块状态\", uiState.moduleRuntimeLabel)"))
        assertTrue(settings.contains("AboutDetailsStatusSpec(\"当前 Hook 作用域\", uiState.imeRuntimeLabel)"))
        assertTrue(settings.contains("AboutDetailsStatusSpec(\"当前特权\", uiState.privilege)"))
        assertEquals(1, Regex("AboutDetailsStatusSpec\\(\"加载框架\"").findAll(settings).count())
        assertTrue(settings.contains("AboutDetailsSectionBlock(\"调试\", pageColors)"))
        assertFalse(settings.contains("AboutDetailsStatusSpec(\"运行权限\""))
        assertFalse(settings.contains("AboutDetailsInfoSpec(\"启用状态\", it)"))
        assertFalse(settings.contains("AboutDetailsInfoSpec(\"默认状态\", it)"))
        assertFalse(settings.contains("formatAboutServiceDisplayValue(it)"))
        assertFalse(settings.contains("AboutDetailsSectionBlock(\"输入法服务\", pageColors)"))
        assertFalse(settings.contains("输入法与权限"))
        assertTrue(settings.contains("AboutDetailsSectionBlock(\"版本与宿主\", pageColors)"))
        assertTrue(settings.contains("AboutDetailsInfoSpec(\n                        title = \"当前选中输入法\""))
        assertFalse(settings.contains("title = \"输入法服务类\""))
        assertTrue(settings.contains("AboutDetailsStatusSpec(\"当前 Hook 作用域\", uiState.imeRuntimeLabel)"))
        assertTrue(settings.contains("add(AboutDetailsInfoSpec(\"主架构\", it))"))
        assertFalse(settings.contains("add(AboutDetailsInfoSpec(\"支持的 ABI\", it))"))
        assertTrue(state.contains("appendLine(\"兼容 ABI：\$it\")"))
        assertTrue(provider.contains("moduleDetectedActive"))
        assertTrue(provider.contains("val moduleDetectedActive = moduleStatus.isActive || hookHealthyThisBoot"))
        assertFalse(provider.contains("serviceSnapshot != null || RemoteConfigSyncCoordinator.isBound()"))
        assertTrue(provider.contains("ComponentName.unflattenFromString"))
        assertTrue(provider.contains("AboutDetectionState.Loaded"))
        assertTrue(provider.contains("frameworkDisplayName(serviceSnapshot)"))
        assertFalse(provider.contains("moduleDetectedActive -> AboutDetectionState.Available(\"libxposed\")"))
        assertFalse(provider.contains("snapshot.apiVersion > 0 -> \"libxposed API"))
        assertFalse(provider.contains("else -> \"libxposed\""))
        assertTrue(provider.contains("currentInputMethodInfo"))
        assertTrue(provider.contains("val currentIme = queryCurrentIme"))
        assertTrue(provider.contains("currentImePackage == detectedHostPackage"))
        assertTrue(provider.contains("isWeTypeInputMethod"))
        assertTrue(provider.contains("AboutImeSource.InputMethodManager"))
        assertTrue(provider.contains("AboutImeSource.SettingsSecure"))
        assertTrue(provider.contains("Settings.Secure.DEFAULT_INPUT_METHOD"))
        assertFalse(provider.contains("hostIme.id == defaultImeId"))
        assertTrue(activationTracker.contains("isActive = maxOf(lastActivatedAt, lastHookActiveAt) >= bootEpoch"))
        assertFalse(activationTracker.contains("bootEpoch - 5_000L"))
        assertTrue(state.contains("AboutImeState.EnabledAndDefault"))
        assertTrue(state.contains("AboutImeState.Unknown"))
        assertTrue(state.contains("当前选中输入法："))
        assertFalse(state.contains("输入法数据来源："))
        assertFalse(state.contains("输入法服务类："))
        assertTrue(state.contains("AboutDetectionState.Loaded -> \"已加载\""))
        assertTrue(state.contains("appendLine(\"框架：\$diagnosticFrameworkLabel\")"))
        assertFalse(settings.contains("AboutDetailsInfoSpec(\"检测信息\""))
        assertFalse(settings.contains("AboutDetailsInfoSpec(\"激活来源\""))
    }

    @Test fun runtimeHeartbeatsDoNotBecomeAnInvocationCounter() {
        val receiver = File("src/main/java/com/kmodules/wxswipe/StatusReceiver.java").readText()
        val runtimeSuccess = receiver.substringAfter(
            "if (ModuleActivationTracker.HOOK_RESULT_SUCCESS.equals(result))"
        ).substringBefore(
            "} else if (ModuleActivationTracker.HOOK_RESULT_ERROR.equals(result)"
        )
        assertTrue(runtimeSuccess.contains("HOOK_PHASE_INSTALL.equals(phase)"))
        assertTrue(runtimeSuccess.contains("putLong(\"last_hook_success_at\", eventTime)"))
        assertFalse(runtimeSuccess.contains("hook_success_count"))
        assertFalse(runtimeSuccess.contains("hook_trigger_count"))
        assertTrue(receiver.contains("putInt(countKey, (sameBoot ? status.getInt(countKey, 0) : 0) + 1)"))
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

    @Test fun updateLoadingUsesAStableProgressRingInsteadOfRotatingTheArrow() {
        val icon = settings.substringAfter("private fun AboutDetailsActionTrailingIcon(")
            .substringBefore("private fun AboutDetailsDivider()")
        assertTrue(icon.contains("val showProgress = loading && icon == AboutDetailsActionIcon.Refresh"))
        assertTrue(icon.contains("AnimatedContent("))
        assertTrue(icon.contains("CircularProgressIndicator("))
        assertTrue(icon.contains("label = \"about-update-status-icon\""))
        assertFalse(icon.contains("refreshRotation"))
        assertFalse(icon.contains("rotationZ"))
    }

    @Test fun updateUsesTheIconifyRefreshAsset() {
        val icon = settings.substringAfter("private fun AboutDetailsActionTrailingIcon(")
            .substringBefore("private fun AboutDetailsDivider()")

        assertTrue(icon.contains("AboutDetailsActionIcon.Refresh -> R.drawable.ic_iconify_refresh"))
        assertTrue(icon.contains("IconifyImage("))
        assertTrue(icon.contains("tint = if (icon == AboutDetailsActionIcon.Check)"))
        assertFalse(icon.contains("val endAngleRadians"))
        assertFalse(icon.contains("AboutDetailsActionIcon.Refresh -> {"))
    }
}

class AboutDetailsRefreshContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()

    @Test fun openingAboutDetailsCreatesAnExplicitRefreshRevision() {
        assertTrue(settings.contains("var aboutDetailsOpenRevision by rememberSaveable"))
        assertTrue(settings.contains("aboutDetailsOpenRevision++"))
        assertTrue(settings.contains("openRevision = aboutDetailsOpenRevision"))
        assertTrue(settings.contains("LaunchedEffect(openRevision, resumeRevision, lifecycleStarted)"))
        assertTrue(settings.contains("suspend fun refreshAboutState(attempt: Int)"))
        assertTrue(settings.contains("runCatching { AboutInfoProvider.load(context) }"))
        assertTrue(settings.contains("uiState = it"))
        assertTrue(settings.contains("var refreshed = refreshAboutState(attempt = 0)"))
        assertTrue(settings.contains("retryAttempt < 2"))
        assertFalse(settings.contains("repeat(5) { index ->"))
    }
}

class AboutUpdateDestinationContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()

    @Test fun manualChangelogAndUpdatePromptUseSeparateDestinations() {
        assertTrue(
            settings.contains(
                "private const val ABOUT_SOURCE_URL = \"https://github.com/A-Kevin1217/WeTyper\""
            )
        )
        assertTrue(
            settings.contains(
                "private const val ABOUT_FEEDBACK_URL = \"https://support.qq.com/product/1221\""
            )
        )
        assertTrue(
            settings.contains(
                "private const val ABOUT_CHANGELOG_URL = \"https://www.coolapk.com/u/34879510\""
            )
        )
        assertTrue(settings.contains("onClick = { onOpenUrl(ABOUT_SOURCE_URL) }"))
        assertTrue(settings.contains("onClick = { onOpenUrl(ABOUT_FEEDBACK_URL) }"))
        assertTrue(settings.contains("onClick = { onOpenUrl(ABOUT_CHANGELOG_URL) }"))

        val updateDownload = settings
            .substringAfter("fun openUpdateDownloadUrl(updateInfo: UpdateController.UpdateInfo)")
            .substringBefore("fun bump(")
        assertTrue(updateDownload.contains("val url = updateInfo.downloadUrl.trim()"))
        assertFalse(updateDownload.contains("ABOUT_CHANGELOG_URL"))
        assertTrue(settings.contains("openUpdateDownloadUrl(updateInfo)"))
    }
}
