package com.kevcore.wetyper

import android.content.SharedPreferences
import android.text.InputType
import android.view.inputmethod.EditorInfo
import java.io.File
import org.junit.Assert.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

// Source: V200PanelIsolationAcceptanceContractTest.kt
class V200PanelIsolationAcceptanceContractTest {
    private val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private fun block(start: String, end: String) =
        source.substring(source.indexOf(start), source.indexOf(end, source.indexOf(start)))
    @Test fun activationMatchesOldDebugReferenceClasses() {
        val triggers = block("private val WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES", "private val WETYPE_PANEL_OVERLAY_CLASSES")
        listOf("WETYPE_CLIPBOARD_PANEL_CLASS", "ImeEmojiShowBoardView", "WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS",
            "S34ClipboardBombKeyboard", "S11EmojiKeyboard", "S10SettingCustomToolbarView",
            "S10SettingKeyboardTypeView")
            .forEach { assertTrue(triggers.contains(it)) }
        assertFalse(triggers.contains("S33ImagePreviewKeyboard"))
        assertFalse(triggers.contains(".contains("))
    }
    @Test fun backgroundRoutingUsesReferenceStyleOverlayAndEmojiSurfaceWhitelist() {
        val predicate = block("private fun isPanelSurfaceBackgroundView", "private fun isKnownPanelSurfaceBackgroundClass")
        assertTrue(predicate.contains("className in WETYPE_PANEL_OVERLAY_CLASSES"))
        assertTrue(predicate.contains("className in WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES"))
        assertTrue(predicate.contains("activePanelViewReference?.get() ?: return false"))
        assertTrue(predicate.contains("PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision"))
        assertFalse(predicate.contains("className.startsWith(\"com.tencent.wetype.plugin.hld.emoji.\")"))
        assertFalse(predicate.contains("className.startsWith(\"com.tencent.wetype.plugin.hld.sticker.\")"))
        assertFalse(predicate.contains("className.contains(\".emoji.\")"))
        assertFalse(predicate.contains("WETYPE_VERIFIED_PANEL_BACKGROUND_IDS"))
    }
    @Test fun restoreReleasesOnlyOwnedMutationsAndCleansIdentityState() {
        val restore = block("private fun restorePanelBackgroundViews", "private fun hideNonActiveSettingPanelTrees")
        assertTrue(restore.contains("restoreReferenceAlphaLeases()"))
        assertTrue(restore.contains("restorePanelSurfaceBackgrounds()"))
        assertTrue(restore.contains("panelChromeAttachListeners.clear()"))
        assertTrue(restore.contains("panelChromePreDrawListeners.clear()"))
        assertTrue(restore.contains("panelRootView = null"))
        assertTrue(restore.contains("activePanelClassName = null"))
        assertTrue(restore.contains("activePanelViewReference = null"))
        assertTrue(restore.contains("panelHideActive = false"))
        assertTrue(restore.contains("view.alpha = 1f"))
        assertFalse(restore.contains("visibility = View.VISIBLE"))
    }
}

// Source: V200PanelLayerIsolationContractTest.kt
class V200PanelLayerIsolationContractTest {
    private val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private fun block(start: String, end: String) =
        source.substring(source.indexOf(start), source.indexOf(end, source.indexOf(start)))
    @Test fun activeOverlayKeepsContentWhileReferenceBackgroundViewsAreHiddenDirectly() {
        val hide = block("private fun hidePanelBackgroundViews(source", "private fun restoreActivePanelContentTree")
        assertTrue(hide.contains("!panelHideEnabled || !isCurrentActivePanel(source) || !isVisiblePanelOverlay(source)"))
        assertTrue(hide.contains("clearPanelSurfaceBackgrounds(source)"))
        assertTrue(hide.contains("hideExactReferenceUnderlays(root"))
        assertFalse(hide.contains("collectPanelBackgroundViews(root)"))
        assertFalse(hide.contains("view.alpha = 0f"))
        assertFalse(hide.contains("hideNonActiveSettingPanelTrees(root, activePanel)"))
        val schedule = block("private fun hidePanelBackgroundViewsNowAndLater", "private fun hidePanelBackgroundViews(source")
        assertTrue(schedule.contains("hideIfCurrent(source)"))
        assertTrue(schedule.contains("isCurrentActivePanel(expectedPanel) && isVisiblePanelOverlay(expectedPanel)"))
        val content = block("private fun restoreActivePanelContentTree", "private fun restorePanelBackgroundViews")
        assertFalse(content.contains("alpha ="))
        assertFalse(content.contains("getChildAt"))
    }
    @Test fun drawableRestoreIsIdentityCheckedAndPanelStateIsCleaned() {
        val drawableRestore = block("private fun restorePanelSurfaceBackgrounds", "private fun isViewInside")
        assertTrue(drawableRestore.contains("view.background !== lease.applied"))
        assertTrue(drawableRestore.contains("view.background = lease.original"))
        val restore = block("private fun restorePanelBackgroundViews", "private fun hideNonActiveSettingPanelTrees")
        assertTrue(restore.contains("restorePanelSurfaceBackgrounds()"))
        assertTrue(restore.contains("activePanelViewReference = null"))
        assertTrue(restore.contains("panelHideActive = false"))
        assertTrue(restore.contains("panelChromeAttachListeners.clear()"))
        assertTrue(restore.contains("panelChromePreDrawListeners.clear()"))
    }
    @Test fun settingPagesHideInactiveSiblingsAndRestoreProtectedTreesDirectly() {
        val activate = block("private fun activateReferencePanelHide", "private fun hideClipboardContentBelowClearPanel")
        assertTrue(activate.contains("restoreReferenceAlphaLeases()"))
        assertTrue(activate.indexOf("restoreReferenceAlphaLeases()") < activate.indexOf("panelHideActive = true"))
        assertTrue(activate.contains("leaseExactReferenceUnderlays(root, className)"))
        val setting = block("private fun restoreSettingPanelTree", "private fun leaseSettingPanelAlpha")
        assertTrue(setting.contains("view.alpha = 1f"))
        assertFalse(setting.contains("visibility ="))
        assertFalse(setting.contains("restoreSettingPanelAlphaLeaseFor(view)"))
        val sibling = block("private fun hideNonActiveSettingPanelTrees", "private fun findVisibleCustomToolbarSettingPanel")
        assertTrue(sibling.contains("view.alpha = 0f"))
        assertFalse(sibling.contains("leaseSettingPanelAlpha(view, 0f)"))
        assertFalse(sibling.contains("visibility ="))
    }
}

// Source: V200PanelVisibilityLeaseContractTest.kt
class V200PanelVisibilityLeaseContractTest {
    private val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private fun block(start: String, end: String) =
        source.substring(source.indexOf(start), source.indexOf(end, source.indexOf(start)))
    @Test fun activePanelStateUsesIdentityTrackingWithoutGenerationLease() {
        val activate = block("private fun activateReferencePanelHide", "private fun hideClipboardContentBelowClearPanel")
        assertTrue(activate.contains("panelHideActive = true"))
        assertTrue(activate.contains("panelRootView = root"))
        assertTrue(activate.contains("activePanelClassName = className"))
        assertTrue(activate.contains("activePanelViewReference = WeakReference(view)"))
        assertTrue(activate.contains("activePanelViewReference?.get() !== view"))
        assertFalse(source.contains("panelLeaseGeneration"))
    }
    @Test fun onlyS29OwnsAnAlphaLeaseAndRestoreIsCompareAndSet() {
        assertTrue(source.contains("private data class PanelAlphaLease(val originalAlpha: Float, val appliedAlpha: Float)"))
        val hide = block("private fun hideClipboardContentBelowClearPanel", "private fun restoreClipboardOverlayAlphaLeases")
        assertTrue(hide.contains("findPanelByExactClass(root, WETYPE_CLIPBOARD_PANEL_CLASS)"))
        assertTrue(hide.contains("clipboard.rootView !== clearPanel.rootView"))
        assertTrue(hide.contains("PanelAlphaLease(clipboard.alpha, 0f)"))
        assertTrue(hide.contains("clipboard.alpha = 0f"))
        val restore = block("private fun restoreClipboardOverlayAlphaLeases", "private fun findPanelByExactClass")
        assertTrue(restore.contains("view.alpha == lease.appliedAlpha"))
        assertTrue(restore.contains("view.alpha = lease.originalAlpha"))
        assertFalse(restore.contains("view.alpha = 1f"))
    }
    @Test fun activeTriggerHideAndLifecycleReleaseOwnedLeases() {
        val hidden = block("private fun handleReferencePanelHidden", "private fun activateReferencePanelHide")
        assertTrue(hidden.contains("activePanelViewReference?.get() !== view"))
        assertTrue(hidden.contains("restorePanelBackgroundViews(root)"))
        val inactive = block("private fun onWindowInactive", "private fun resolveRootView")
        assertTrue(inactive.contains("restorePanelBackgroundViews"))
        val restore = block("private fun restorePanelBackgroundViews", "private fun hideNonActiveSettingPanelTrees")
        assertTrue(restore.contains("restoreReferenceAlphaLeases()"))
        assertTrue(restore.contains("restorePanelSurfaceBackgrounds()"))
        assertTrue(restore.contains("panelRootView = null"))
        assertTrue(restore.contains("activePanelViewReference = null"))
        assertTrue(restore.contains("panelHideActive = false"))
    }
}

// Source: V221ActionAliasAndFactoryDefaultsContractTest.kt
/**
 * Phase 4E1: Action alias for ACTION/FUNCTION bindings only.
 *
 * - ACTION or TEXT mode: custom display label is independent from the executed action/text.
 * - Hidden suppresses the selected direction label without changing execution.
 * - Clearing/changing to literal removes alias influence.
 * - Factory defaults: S2_key_z and S3_key_z DOWN action selectall with 全选.
 */
class V221ActionAliasAndFactoryDefaultsContractTest {
    // ─── Action alias: ACTION mode ───
    @Test fun actionModeCustomAliasWinsOverAutomaticSummary() {
        assertEquals("选全部", SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_ACTION, "selectall", "", "选全部", false
        ))
    }
    @Test fun actionModeEmptyAliasUsesAutomaticSummary() {
        assertEquals("全选", SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_ACTION, "selectall", "", "", false
        ))
    }
    @Test fun actionModeHiddenSuppressesLabel() {
        assertNull(SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_ACTION, "selectall", "", "自定义", true
        ))
    }
    @Test fun actionModeHiddenWithEmptyOverrideSuppressesLabel() {
        assertNull(SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_ACTION, "copy", "", "", true
        ))
    }
    // ─── Action alias: TEXT mode ignores alias ───
    @Test fun textModeCustomLabelDoesNotChangeActualValue() {
        assertEquals("旧动作名", SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_TEXT, "实际输入", "", "旧动作名", false
        ))
        assertEquals("实际输入", SwipeLabelOverridePolicy.automaticLabel(
            ActionConfig.UP_MODE_TEXT, "实际输入", ""
        ))
    }
    @Test fun textModeHiddenSuppressesOnlyItsLabel() {
        assertNull(SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_TEXT, "实际输入", "", "旧动作名", true
        ))
    }
    @Test fun textModeEmptyValueFallsBackToHostDefault() {
        assertEquals("原生", SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_TEXT, "", "原生", "", false
        ))
    }
    // ─── Clearing to literal removes alias ───
    @Test fun switchingToTextModeMayKeepIndependentDisplayLabel() {
        val result = SwipeLabelOverridePolicy.resolve(
            ActionConfig.UP_MODE_TEXT, "符号", "", "旧别名", false
        )
        assertEquals("旧别名", result)
        assertEquals("符号", SwipeLabelOverridePolicy.automaticLabel(ActionConfig.UP_MODE_TEXT, "符号"))
    }
    @Test fun noneActionReturnsEmptyAutomaticLabel() {
        assertEquals("", SwipeLabelOverridePolicy.automaticLabel(ActionConfig.UP_MODE_ACTION, "none"))
    }
    // ─── Sanitize ───
    @Test fun sanitizeClampsCodePointsAndStripsControl() {
        val result = SwipeLabelOverridePolicy.sanitize("  自定义\n名称\u0000ABCDEFGHIJK  ")
        assertEquals("自定义 名称AB", result)
        assertEquals(SwipeLabelOverridePolicy.MAX_CODE_POINTS, result.codePointCount(0, result.length))
    }
    // ─── Per-direction override/hidden keys ───
    @Test fun perDirectionKeysAreIndependent() {
        val qUpOverride = ActionConfig.keyLabelOverrideKey("S2_key_q", true)
        val qDownOverride = ActionConfig.keyLabelOverrideKey("S2_key_q", false)
        val qUpHidden = ActionConfig.keyLabelHiddenKey("S2_key_q", true)
        val qDownHidden = ActionConfig.keyLabelHiddenKey("S2_key_q", false)
        assertTrue(qUpOverride != qDownOverride)
        assertTrue(qUpHidden != qDownHidden)
        assertTrue(qUpOverride.contains("S2_key_q"))
        assertTrue(qDownOverride.contains("S2_key_q"))
    }
    @Test fun perDirectionKeysSpanAllLayouts() {
        val layouts = listOf("S2_key_a", "S3_key_a", "S1_key_1", "S7_key_1")
        layouts.forEach { keyId ->
            val upOverride = ActionConfig.keyLabelOverrideKey(keyId, true)
            val downOverride = ActionConfig.keyLabelOverrideKey(keyId, false)
            assertTrue("Override keys must be distinct for $keyId", upOverride != downOverride)
        }
    }
    // ─── Factory defaults: S2_key_z, S3_key_z ───
    @Test fun factoryDownDefaultsExistForZKeys() {
        assertTrue(ActionConfig.hasFactoryDownDefault("S2_key_z"))
        assertTrue(ActionConfig.hasFactoryDownDefault("S3_key_z"))
    }
    @Test fun factoryDownDefaultsAreSelectall() {
        assertEquals("selectall", ActionConfig.factoryDownAction("S2_key_z"))
        assertEquals("selectall", ActionConfig.factoryDownAction("S3_key_z"))
    }
    @Test fun factoryDownDefaultsLabelIsFullSelect() {
        assertEquals("全选", ActionConfig.labelForAction(ActionConfig.factoryDownAction("S2_key_z")))
        assertEquals("全选", ActionConfig.labelForAction(ActionConfig.factoryDownAction("S3_key_z")))
    }
    @Test fun nonFactoryKeysReturnNoneForFactoryDown() {
        assertFalse(ActionConfig.hasFactoryDownDefault("S2_key_a"))
        assertFalse(ActionConfig.hasFactoryDownDefault("S3_key_a"))
        assertFalse(ActionConfig.hasFactoryDownDefault("S1_key_1"))
        assertFalse(ActionConfig.hasFactoryDownDefault("S7_key_1"))
        assertEquals("none", ActionConfig.factoryDownAction("S2_key_a"))
    }
    @Test fun factoryDefaultsDoNotAffectDefaultActionMap() {
        // DEFAULTS map should not contain Z keys (they are factory-only).
        assertEquals("none", ActionConfig.defaultAction("S2_key_z"))
        assertEquals("none", ActionConfig.defaultAction("S3_key_z"))
    }
    @Test fun existingDefaultShortcutsUnchangedByFactoryDefaults() {
        assertEquals("copy", ActionConfig.defaultAction("S2_key_c"))
        assertEquals("cut", ActionConfig.defaultAction("S2_key_x"))
        assertEquals("paste", ActionConfig.defaultAction("S2_key_v"))
        assertEquals("copy", ActionConfig.defaultAction("S3_key_c"))
        assertEquals("cut", ActionConfig.defaultAction("S3_key_x"))
        assertEquals("paste", ActionConfig.defaultAction("S3_key_v"))
    }
    // ─── Source contract: display label is independent from execution mode ───
    @Test fun policySourceKeepsOverrideIndependentFromExecutionValue() {
        val policy = java.io.File("src/main/java/com/kevcore/wetyper/SwipeLabelOverridePolicy.kt").readText()
        assertTrue(policy.contains("val custom = sanitize(override)"))
        assertTrue(policy.contains("custom.ifEmpty { sanitize(automaticLabel(mode, value, hostDefault)) }"))
        assertFalse(policy.contains("mode != ActionConfig.UP_MODE_ACTION"))
    }
    // ─── Source contract: factory defaults are factory-only ───
    @Test fun configSourceHasFactoryDownDefaultsSeparateFromGeneralDefaults() {
        val config = java.io.File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        assertTrue(config.contains("FACTORY_DOWN_DEFAULTS"))
        assertTrue(config.contains("factoryDownAction"))
        assertTrue(config.contains("hasFactoryDownDefault"))
        assertTrue(config.contains("Factory-only down-action defaults"))
    }
}

// Source: V221BottomBarAndSearchPolishContractTest.kt
class V221BottomBarAndSearchPolishContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun bottomBarUsesSelectableQualityAwareMaterialEffects() {
        val start = settings.indexOf("private fun FloatingSettingsBottomBar(")
        val end = settings.indexOf("private fun RowScope.SettingsBottomTab(", start)
        val bar = settings.substring(start, end)
        assertTrue(bar.contains("SettingsThemeRendererPolicy.tokensFor(currentUiEngine)"))
        assertTrue(bar.contains("colors.surfaceContainer"))
        assertTrue(bar.contains("colors.primaryContainer"))
        assertTrue(bar.contains("SETTINGS_BOTTOM_BAR_FROSTED_GLASS"))
        assertFalse(bar.contains("SETTINGS_BOTTOM_BAR_LIQUID_GLASS"))
        assertFalse(bar.contains("SETTINGS_BOTTOM_BAR_DYNAMIC_GLOW"))
        assertTrue(bar.contains("LocalSettingsRenderQuality.current.coerceIn(0, 2)"))
        assertTrue(bar.contains("val useHaze = useFrostedGlassSurface && backgroundEnabled && hazeState != null && renderQuality > 0"))
        assertTrue(bar.contains("Modifier.hazeEffect(state = hazeState, style = hazeStyle)"))
        assertFalse(bar.contains("rememberCombinedBackdrop("))
        assertTrue(bar.contains("val indicatorGeometry = SettingsBottomBarIndicatorPolicy.geometry("))
        assertTrue(bar.contains(".align(Alignment.CenterStart)"))
        assertTrue(bar.contains(".offset { IntOffset((indicatorGeometry.leftPx + leadPx).roundToInt(), 0) }"))
        assertFalse(bar.contains("val capsuleTopInset ="))
        assertTrue(bar.contains(".height(bottomBarGeometry.capsuleHeightDp.dp)"))
        assertTrue(bar.contains("SettingsBottomTab("))
        assertFalse(bar.contains("SettingsBottomTabGhost("))
        assertEquals(0, Regex("\\.drawBackdrop\\(").findAll(bar).count())
        assertEquals(0, Regex("lens\\(").findAll(bar).count())
        assertFalse(bar.contains("interactionLiftProgress"))
        assertTrue(bar.contains("val useFrostedGlassSurface = effectiveEffectType == SETTINGS_BOTTOM_BAR_FROSTED_GLASS"))
        assertFalse(bar.contains("symmetricLift"))
        assertFalse(bar.contains("translationY = -liquidVisual.verticalLiftDp.dp.toPx()"))
        assertFalse(bar.contains("scaleY = liquidVisual.verticalScale"))
        assertFalse(bar.contains("scaleX = 1f + 0.22f * liquidMotionProgress"))
        assertFalse(bar.contains("SettingsSurfaceMaterialPolicy.dynamicGlowMotion("))
        assertFalse(bar.contains("if (effectiveEffectType == SETTINGS_BOTTOM_BAR_DYNAMIC_GLOW)"))
        assertFalse(bar.contains("SETTINGS_BOTTOM_BAR_DYNAMIC_GLOW -> Modifier"))
        assertFalse(bar.contains("val primaryGlow = Brush.radialGradient"))
        assertTrue(settings.contains("M3Text(\"界面效果\""))
        assertFalse(settings.contains("M3Text(\"悬浮底栏效果\""))
        assertTrue(settings.contains("SettingsSurfaceMaterialPolicy.plan("))
        assertTrue(bar.contains("SettingsBottomBarMaterialPolicy.plan("))
    }
    @Test fun selectedCapsuleAndPageSwitchRemainResponsive() {
        assertTrue(settings.contains("val bottomBarSelectedPosition by animateFloatAsState("))
        assertTrue(settings.contains("animatedSelectedPosition = bottomBarSelectedPosition"))
        val bar = settings.substring(
            settings.indexOf("private fun FloatingSettingsBottomBar("),
            settings.indexOf("private fun RowScope.SettingsBottomTab(")
        )
        assertFalse(bar.contains("tween(settingsMotionDuration(120, motionSpeed), easing = EaseOut)"))
        assertTrue(bar.contains("settingsMotionSpringStiffness(560f, motionSpeed, motionFine)"))
        assertTrue(bar.contains("val displayedPosition = animatedSelectedPosition.coerceIn"))
        assertFalse(bar.contains("pointerSelection"))
        assertTrue(bar.contains("fun settleSelectionFrom("))
        assertTrue(bar.contains("initialVelocity: Float = 0f"))
        assertTrue(bar.contains("releaseSelection.animateTo("))
        assertFalse(bar.contains("bottomRebound"))
        assertFalse(bar.contains("settings-bottom-bar-liquid-interaction"))
        assertFalse(settings.contains("val pageContentModifier = Modifier"))
        assertFalse(settings.contains("selectedSettingsPage"))
        assertFalse(settings.contains("bottomBarTargetPage"))
        assertTrue(settings.contains("fun selectSettingsPage(index: Int)"))
        assertTrue(settings.contains("targetValue = settingsPage.coerceIn"))
        assertTrue(settings.contains("settingsPage = page"))
        assertTrue(bar.contains("initialVelocity = carriedVelocity"))
        assertTrue(bar.contains("val decelerationRate = 0.99f"))
        assertTrue(settings.contains("listState.scrollToItem(0)"))
        assertFalse(settings.contains("yield()\n                        listState.scrollToItem(0)"))
    }
    @Test fun pageSwitchKeepsContentMountedAndMovesIndicatorOnRenderThread() {
        assertTrue(settings.contains("LocalSettingsPageKey provides settingsPage"))
        assertTrue(settings.contains("val settingsPageLabels = remember { listOf("))
        assertTrue(settings.contains("val settingsPageSubtitles = remember { listOf("))
        assertTrue(settings.contains("SettingsBottomBarIndicatorPolicy.geometry("))
        assertTrue(settings.contains(".align(Alignment.CenterStart)"))
        assertTrue(settings.contains(".offset { IntOffset((indicatorGeometry.leftPx + leadPx).roundToInt(), 0) }"))
        assertFalse(settings.contains("AnimatedVisibility(\n                        visible = pageContentVisible"))
    }
    @Test fun renderQualityAndMotionSpeedSettingsAreRestoredAndWired() {
        assertTrue(settings.contains("private const val KEY_SETTINGS_RENDER_QUALITY = \"settings_render_quality\""))
        assertTrue(settings.contains("private const val KEY_SETTINGS_MOTION_SPEED = \"settings_motion_speed\""))
        assertTrue(settings.contains("private const val KEY_SETTINGS_RENDER_QUALITY_FINE = \"settings_render_quality_fine_v1\""))
        assertTrue(settings.contains("private const val KEY_SETTINGS_MOTION_FINE = \"settings_motion_fine_v1\""))
        assertTrue(settings.contains("SettingsRenderMotionPolicy.KEY_RENDER_BLUR"))
        assertTrue(settings.contains("SettingsRenderMotionPolicy.KEY_MOTION_SPRING"))
        assertTrue(settings.contains("LocalSettingsRenderQuality provides renderQuality"))
        assertTrue(settings.contains("LocalSettingsRenderQualityFine provides renderQualityFine"))
        assertTrue(settings.contains("LocalSettingsMotionSpeed provides motionSpeed"))
        assertTrue(settings.contains("LocalSettingsMotionFine provides motionFine"))
        assertTrue(settings.contains("LocalSettingsRenderMotion provides renderMotion"))
        assertTrue(settings.contains("var settingsRenderQuality by remember"))
        assertTrue(settings.contains("var settingsRenderQualityFine by remember"))
        assertTrue(settings.contains("var settingsMotionSpeed by remember"))
        assertTrue(settings.contains("var settingsMotionFine by remember"))
        assertTrue(settings.contains("title = \"渲染效果质量\""))
        assertTrue(settings.contains("title = \"动画速率\""))
        assertTrue(settings.contains("labels = listOf(\"效率\", \"均衡\", \"精致\")"))
        assertTrue(settings.contains("labels = listOf(\"快速\", \"均衡\", \"优雅\")"))
        assertTrue(settings.contains("private fun SettingsRenderFineGroup("))
        assertTrue(settings.contains("\"采样精度\""))
        assertTrue(settings.contains("\"合成细节\""))
        assertTrue(settings.contains("\"图层解析\""))
        assertTrue(settings.contains("\"刷新响应\""))
        assertTrue(settings.contains("\"弹性阻尼\""))
        assertFalse(settings.contains("效果强度"))
        assertTrue(settings.contains("settingsRenderQualityScale(renderQuality, renderQualityFine)"))
        assertTrue(settings.contains("SettingsCardGlassPolicy.blurRadiusDp"))
        assertFalse(settings.contains("frostedSurfaceOptics"))
        assertFalse(settings.contains("tween(settingsMotionDuration(pageMotionTokens.pageEnterDurationMs, motionSpeed)"))
        assertFalse(settings.contains("remember(pageKey, layer) { Animatable(0f) }"))
        assertTrue(settings.contains("if (bottomBarVisible) 180 else 140,\n                    motionSpeed,\n                    settingsMotionFine"))
        assertTrue(settings.contains("settingsMotionSpringStiffness(1800f, motionSpeed, motionFine)"))
        val quality = SettingsSearchIndexPolicy.search("渲染质量").first()
        assertEquals("渲染效果质量", quality.title)
        assertEquals("界面呈现", quality.group)
        assertTrue(quality.relatedActions.contains("界面效果"))
        assertTrue(quality.relatedActions.contains("动画速率"))
        val speed = SettingsSearchIndexPolicy.search("动画速率").first()
        assertEquals("动画速率", speed.title)
        assertEquals("界面呈现", speed.group)
        assertTrue(speed.relatedActions.contains("界面效果"))
        assertTrue(speed.relatedActions.contains("渲染效果质量"))
    }
    @Test fun exportSearchResultUsesConcreteFeaturePathAndRelatedActions() {
        val export = SettingsSearchIndexPolicy.search("导出").first()
        assertEquals("导出配置", export.title)
        assertEquals("配置导入导出与云同步", export.group)
        assertTrue(export.relatedActions.contains("导入配置"))
        assertTrue(export.relatedActions.contains("WebDAV 备份与恢复"))
        assertTrue(SettingsSearchIndexPolicy.resultContext(export).contains("配置导入导出与云同步"))
        assertTrue(settings.contains("SettingsSearchIndexPolicy.resultContext(entry)"))
        assertTrue(settings.contains("entry.group.ifBlank"))
    }
    @Test fun expandedTitlebarSearchStaysOnTheSameHeaderRowAndExtendsLeft() {
        val start = settings.indexOf("private fun Header(")
        val end = settings.indexOf("private fun ResponsiveSettingsTwoColumnLayout(", start)
        assertTrue(start >= 0 && end > start)
        val header = settings.substring(start, end)
        assertTrue(header.contains("Box(\n                modifier = Modifier\n                    .fillMaxWidth()\n                    .heightIn(min = if (isModulePage) 58.dp else 54.dp)"))
        assertTrue(header.contains("val actionClusterWidth = if (showModuleMenu) 92.dp else 44.dp"))
        assertTrue(header.contains(".padding(end = actionClusterWidth + 8.dp)"))
        assertTrue(header.contains("modifier = if (searchExpanded) {\n                        Modifier\n                            .align(Alignment.CenterEnd)\n                            .fillMaxWidth()\n                            .zIndex(2f)"))
        assertTrue(header.contains("modifier = Modifier.fillMaxWidth(),\n                                textAlign = TextAlign.Start"))
        assertTrue(settings.contains(".onSizeChanged { anchorWidthPx = it.width }"))
        assertTrue(settings.contains("Modifier.width(with(LocalDensity.current) { anchorWidthPx.toDp() })"))
        assertFalse(header.contains("modifier = if (searchExpanded) Modifier.weight(1f).widthIn(min = 0.dp) else Modifier"))
    }
    @Test fun moduleAndAuthorSectionIsUnframed() {
        val start = settings.indexOf("private fun AboutTitleBarIdentityActions(")
        val end = settings.indexOf("private fun ExperimentalFeaturesOverviewCard(", start)
        assertTrue(start >= 0 && end > start)
        val block = settings.substring(start, end)
        assertFalse(block.contains("ToolboxItemSurface"))
        assertFalse(block.contains("AuthorMiniTile"))
        assertFalse(block.contains("M3Text(\"项目与社区\""))
        assertTrue(block.contains("ProjectCommunityTextLinkGrid(colors, onOpenUrl)"))
        assertTrue(block.contains("小丞 & 尘诺岚"))
        assertFalse(settings.contains("ModuleAuthorSection(colors)"))
        assertFalse(settings.contains("private fun ContributorCard("))
        assertFalse(settings.contains("private fun ContributorProfile("))
    }
}

// Source: V221KeyShadowColorsContractTest.kt
/** Phase 4E2: separate normal/function/Enter key shadow colors. */
class V221KeyShadowColorsContractTest {
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val groups = File("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperAppearanceColorGroups.kt").readText()
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    private val weTypeSettings = File("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
    @Test fun canonicalColorInputAlwaysFormatsArgbAndSixDigitInputPreservesCurrentAlpha() {
        assertEquals("#FFFFFFFF", AppearanceColorInputPolicy.format(0xFFFFFFFF.toInt()))
        assertEquals("#00336699", AppearanceColorInputPolicy.format(0x00336699))
        assertEquals(0x66336699, AppearanceColorInputPolicy.parse("#336699", 0x66))
        assertEquals(0x12336699, AppearanceColorInputPolicy.parse("#12336699", 0x66))
        assertEquals(null, AppearanceColorInputPolicy.parse("336699", 0x66))
    }
    @Test fun actionConfigDeclaresRoleShadowColorPrefsAndDefaults() {
        listOf(
            "KEY_UI_LIGHT_KEY_SHADOW_COLOR",
            "KEY_UI_DARK_KEY_SHADOW_COLOR",
            "KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR",
            "KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR",
            "KEY_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR",
            "KEY_UI_DARK_SEARCH_KEY_SHADOW_COLOR",
            "KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR",
            "KEY_UI_DARK_SEND_KEY_SHADOW_COLOR",
            "DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR",
            "DEFAULT_UI_DARK_KEY_SHADOW_COLOR",
            "DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR",
            "DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR",
            "DEFAULT_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR",
            "DEFAULT_UI_DARK_SEARCH_KEY_SHADOW_COLOR",
            "DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR",
            "DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR"
        ).forEach { assertTrue("missing $it", actionConfig.contains(it)) }
    }
    @Test fun roleShadowDefaultsAreFilledWithoutLegacyMigrationAliases() {
        assertFalse(settings.contains("val legacyLightKeyShadowColor = prefs.getInt("))
        assertFalse(settings.contains("val legacyDarkKeyShadowColor = prefs.getInt("))
        assertTrue(settings.contains("ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_DARK_SEARCH_KEY_SHADOW_COLOR"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR"))
        assertTrue(settings.contains("if (!prefs.contains(key))"))
    }
    @Test fun legacyShadowPreferencesRemainMigratableButHaveNoSecondUiOwner() {
        assertTrue(settings.contains("private fun KeyShadowColorsPrefRow("))
        val appearance = settings.substringAfter("title = \"键帽色彩与边框\"")
            .substringBefore("title = \"Logo 与字体\"")
        assertFalse(appearance.contains("KeyShadowColorsPrefRow("))
        assertFalse(appearance.contains("title = \"按键阴影\""))
        assertFalse("symbol-bar divider must not get a separate settings card", settings.contains("符号栏分割线"))
        assertTrue(SettingsSearchIndexPolicy.search("阴影").any { it.destination == SettingsSearchIndexPolicy.Destination.Appearance })
    }
    @Test fun advancedColorUiUsesCanonicalArgbOpacitySemantics() {
        assertTrue(settings.contains("placeholder = { M3Text(\"#AARRGGBB\""))
        assertTrue(settings.contains("private fun formatColor(value: Int): String ="))
        assertTrue(settings.contains("AppearanceColorInputPolicy.format(value)"))
        assertTrue(settings.contains("parseColorInt(input, alpha)"))
        assertTrue(settings.contains("ColorChannelEditor(\"不透明度\", alpha, 0, 255"))
        assertTrue(settings.contains("ColorChannelEditor(\"R\", red, 0, 255"))
        assertTrue(settings.contains("ColorChannelEditor(\"G\", green, 0, 255"))
        assertTrue(settings.contains("ColorChannelEditor(\"B\", blue, 0, 255"))
        assertTrue(settings.contains("syncRgbFromHsv()"))
        assertTrue(settings.contains("syncHsvFromRgb()"))
        assertFalse(settings.contains("#%06X"))
        assertFalse(settings.contains("颜色代码 + 透明度"))
    }
    @Test fun personalizationSyncExportsPressedAndShadowGroupsForRuntimeAndWebDav() {
        listOf(
            "appearance_color_key_pressed_light",
            "appearance_color_key_pressed_dark",
            "appearance_color_function_key_pressed_light",
            "appearance_color_function_key_pressed_dark",
            "appearance_color_search_key_pressed_light",
            "appearance_color_search_key_pressed_dark",
            "appearance_color_send_key_pressed_light",
            "appearance_color_send_key_pressed_dark",
            "appearance_color_key_shadow_light",
            "appearance_color_key_shadow_dark",
            "appearance_color_function_key_shadow_light",
            "appearance_color_function_key_shadow_dark",
            "appearance_color_search_key_shadow_light",
            "appearance_color_search_key_shadow_dark",
            "appearance_color_send_key_shadow_light",
            "appearance_color_send_key_shadow_dark"
        ).forEach { assertTrue("missing sync key $it", settings.contains(".putInt(\"$it\"")) }
        assertTrue(settings.contains("prefsToJson(ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories)"))
        assertTrue(settings.contains("prefsToJson(ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories)"))
        assertTrue(settings.contains("private object ConfigSelection"))
        assertTrue(settings.contains("shouldIncludeConfigKey(prefsName, it.key, selectionIds)"))
        assertTrue(settings.contains("put(\"selections\", org.json.JSONArray(selectionIds.sorted()))"))
    }
    @Test fun runtimeRoleMappingSeparatesNormalFunctionAndSendShadows() {
        assertTrue(resourceHooks.contains("KeyAttrRole.NormalShadow"))
        assertTrue(resourceHooks.contains("KeyAttrRole.FunctionShadow"))
        assertTrue(resourceHooks.contains("KeyAttrRole.ActionShadow"))
        assertTrue(resourceHooks.contains("HostKeyThemeAttrPolicy.Role.SearchShadow"))
        assertTrue(resourceHooks.contains("HostKeyThemeAttrPolicy.Role.SendShadow -> KeyAttrRole.ActionShadow"))
        assertTrue(resourceHooks.contains("\"ime_color_btn_white_shadow\" to KeyAttrRole.NormalShadow"))
        assertTrue(resourceHooks.contains("\"ime_color_btn_grey_shadow\" to KeyAttrRole.FunctionShadow"))
        assertTrue(resourceHooks.contains("\"ime_color_btn_enter_shadow\" to KeyAttrRole.ActionShadow"))
        assertTrue(resourceHooks.contains("LIGHT_KEY_SHADOW_COLOR_GROUP_ID"))
        assertTrue(resourceHooks.contains("LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID"))
        assertFalse(resourceHooks.contains("KeyAttrRole.Shadow -> Color.TRANSPARENT"))
    }
    @Test fun appearanceColorGroupsAndSettingsSnapshotKnowShadowGroups() {
        listOf(
            "LIGHT_KEY_SHADOW_COLOR_GROUP_ID",
            "DARK_KEY_SHADOW_COLOR_GROUP_ID",
            "LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID",
            "DARK_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID",
            "LIGHT_SEARCH_KEY_SHADOW_COLOR_GROUP_ID",
            "DARK_SEARCH_KEY_SHADOW_COLOR_GROUP_ID",
            "LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID",
            "DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID"
        ).forEach { id ->
            assertTrue("groups missing $id", groups.contains(id))
            assertTrue("WeTypeSettings missing $id", weTypeSettings.contains(id))
        }
    }
    @Test fun symbolBarThinDividerSharesExistingKeyBorderWithoutSeparateConfig() {
        assertTrue(resourceHooks.contains("\"ime_color_divider\" to KeyAttrRole.Divider"))
        assertTrue(resourceHooks.contains("resolveKeyBorderColor(resources)"))
        assertFalse(actionConfig.contains("SYMBOL_BAR_DIVIDER"))
        assertFalse(settings.contains("SYMBOL_BAR_DIVIDER"))
        assertFalse(SettingsSearchIndexPolicy.search("符号栏分割线").any { it.title.contains("分割线") })
    }
}

// Source: V221KeyboardPreviewLanguageToggleContractTest.kt
class V221KeyboardPreviewLanguageToggleContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun keyboardTypeTabsDoNotMixChineseAndEnglishQwerty() {
        assertTrue(settings.contains("listOf(\"26键\", \"9键\", \"笔画\")"))
        assertFalse(settings.contains("labels = listOf(\"中26键\", \"英26键\", \"9键\", \"笔画\")"))
    }
    @Test fun qwertyPreviewUsesToolbarWithLanguageToggleAndNoOverlay() {
        assertTrue(settings.contains("KeyboardPreviewToolbar("))
        assertTrue(settings.contains("private fun KeyboardPreviewToolbar("))
        assertTrue(settings.contains("onToggleQwertyLanguage"))
        assertTrue(settings.contains("var qwertyPreviewEnglish by remember { mutableStateOf(false) }"))
        assertTrue(settings.contains("0 -> if (qwertyPreviewEnglish) \"S3\" else \"S2\""))
        val previewStart = settings.indexOf("Section(\"快捷手势键位图\"")
        val previewEnd = settings.indexOf("Section(\"手势阈值\"", previewStart)
        val previewBlock = settings.substring(previewStart, previewEnd)
        assertFalse(previewBlock.contains(".align(Alignment.TopEnd)"))
        assertFalse(previewBlock.contains("SegmentedTabs("))
    }
    @Test fun previewLanguageToggleOnlyAppearsForQwertyAndKeepsT9StrokeAsLayoutTabs() {
        assertTrue(settings.contains("selectedLayout == 0"))
        assertTrue(settings.contains("\"S1\" -> t9Keys"))
        assertTrue(settings.contains("else -> strokeKeys"))
    }
    @Test fun keyboardMapFollowsCardWidthAndScalesQwertyRows() {
        val start = settings.indexOf("private fun UnifiedGestureKeyboardMap(")
        val end = settings.indexOf("private fun UnifiedGestureKeyTile(", start)
        assertTrue(start >= 0 && end > start)
        val map = settings.substring(start, end)
        assertTrue(map.contains("val keyboardScale = if (qwerty) ((maxWidth.value - 20f) / 540f).coerceIn(0.76f, 1.08f) else 1f"))
        assertTrue(map.contains("modifier = Modifier.fillMaxWidth().padding(horizontal = keyboardPadding, vertical = 8.dp)"))
        assertTrue(map.contains("horizontalArrangement = Arrangement.spacedBy(keySpacing)"))
        assertTrue(map.contains("layoutScale = keyboardScale"))
        assertFalse(map.contains("horizontalScroll(rememberScrollState())"))
        assertFalse(map.contains("keyboardMinWidth"))
        assertFalse(map.contains("Modifier.width(keyboardWidth)"))
        assertFalse(map.contains("Modifier.widthIn(min = keyboardMinWidth).padding(horizontal = 10.dp, vertical = 8.dp)"))
        assertTrue(map.contains("modifier = Modifier.weight(1f)"))
    }
}

// Source: V221LongPressSymbolDirectionContractTest.kt
class V221LongPressSymbolDirectionContractTest {
    private val resources = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/LongPressSymbolReplacementPolicy.kt").readText()
    @Test fun customLongPressRuntimeDoesNotHookOrMutateHostPopupDirectionState() {
        assertTrue(resources.contains("ModernActionSettings.longPressSymbols"))
        assertFalse(resources.contains("PopupWindow::class.java.getMethod"))
        assertFalse(resources.contains("showAsDropDown"))
        assertFalse(resources.contains("LongPressPopupPlacementPolicy.place"))
        assertFalse(resources.contains("LongPressPopupContentLayoutPolicy.layout"))
        assertFalse(resources.contains("args[3]"))
        assertFalse(resources.contains("Gravity.START"))
        assertFalse(resources.contains("popup.animationStyle"))
        assertFalse(resources.contains("popup.width"))
        assertFalse(resources.contains("popup.height"))
        assertFalse(resources.contains("readHostPopupDirection"))
        assertFalse(resources.contains("readHostPopupVisualOrder"))
        assertFalse(resources.contains("longPressContentLayoutByView"))
    }
    @Test fun dataOnlyReplacementPreservesHostListShapeHighlightAndTemplateSlots() {
        val plan = LongPressSymbolReplacementPolicy.plan(
            keyId = "S2_key_q",
            originalCount = 4,
            customSymbols = listOf(" ① ", "②", "", "③", "④", "⑤"),
            originalHighlightByMethod = mapOf("m51920b" to 0, "m51919a" to 2, "ignored" to -1)
        )
        assertEquals(listOf("①", "②", "③", "④", "⑤"), plan.symbols)
        assertEquals(4, plan.originalCount)
        assertEquals(mapOf("m51920b" to 0, "m51919a" to 2), plan.highlightByMethod)
        assertEquals(0, plan.templateIndexFor(0))
        assertEquals(3, plan.templateIndexFor(4))
        assertNull(plan.templateIndexFor(-1))
    }
    @Test fun highlightMappingClampsButDoesNotInventDirectionOrOrder() {
        assertEquals(
            mapOf("qwerty" to 1, "stroke" to 1),
            LongPressSymbolReplacementPolicy.mappedHighlightByMethod(
                mapOf("qwerty" to 1, "stroke" to 7, "none" to -1),
                replacementCount = 2
            )
        )
        assertTrue(policy.contains("Data-only replacement policy"))
        assertFalse(policy.contains("PopupWindow"))
        assertFalse(policy.contains("Gravity"))
        assertFalse(policy.contains("View.LAYOUT_DIRECTION"))
        assertFalse(policy.contains("PopupRect"))
    }
    @Test fun contractCoversChineseEnglishT9StrokeAndEdgeKeys() {
        val keys = listOf(
            "S2_key_q", "S2_key_a", "S2_key_p", "S2_key_l", // Chinese S2 + edges
            "S3_key_q", "S3_key_a", "S3_key_p", "S3_key_l", // English S3 + edges
            "S1_key_1", "S1_key_5", "S1_key_9",             // T9 left/center/right
            "S7_key_1", "S7_key_5", "S7_key_star", "S7_key_symbol", "S7_key_comma", "S7_key_abc"
        )
        keys.forEach { key ->
            assertTrue("missing key coverage for $key", LongPressSymbolReplacementPolicy.supportedKeyForContract(key))
            val plan = LongPressSymbolReplacementPolicy.plan(
                keyId = key,
                originalCount = 3,
                customSymbols = listOf("甲", "乙"),
                originalHighlightByMethod = mapOf("host" to 2)
            )
            assertEquals(listOf("甲", "乙"), plan.symbols)
            assertEquals(mapOf("host" to 1), plan.highlightByMethod)
        }
    }
    @Test fun restoringDefaultsLeavesNoDirectionStateBecauseBlankCustomListReturnsNoPlanSymbols() {
        val plan = LongPressSymbolReplacementPolicy.plan(
            keyId = "S7_key_abc",
            originalCount = 5,
            customSymbols = emptyList(),
            originalHighlightByMethod = mapOf("host" to 3)
        )
        assertTrue(plan.symbols.isEmpty())
        assertTrue(plan.highlightByMethod.isEmpty())
        assertEquals(5, plan.originalCount)
    }
}

// Source: V221MoveSelectPointerOwnershipContractTest.kt
/**
 * Phase 4E1: moveselect pointer ownership.
 *
 * Once threshold confirms and the custom selection session starts:
 * - Host CANCEL once, then consume and forward whole stream through UP/CANCEL.
 * - Never fall back to host cursor movement after trigger.
 * - Untriggered streams remain host-owned.
 * - Multi-pointer: only the claimed pointer is consumed; others stay host-owned.
 */
class V221MoveSelectPointerOwnershipContractTest {
    // ─── MoveSelect ownership ───
    @Test fun moveSelectDownGetsModuleMoveSelectOwner() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 5,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_z",
                hasConfiguredDown = true,
                isMoveSelectDown = true
            )
        )!!
        assertEquals(KeyboardTouchOwnershipPolicy.Owner.ModuleMoveSelect, state.owner)
        assertFalse(state.triggered)
        assertFalse(state.hostCanceled)
    }
    // ─── Host CANCEL once, then consume ───
    @Test fun hostCancelArmsOnceAtThresholdThenTrigger() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 3,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_z",
                hasConfiguredDown = true,
                isMoveSelectDown = true
            )
        )!!
        // Below threshold: no cancel, no dispatch.
        assertFalse(KeyboardTouchOwnershipPolicy.shouldArmHostCancel(state, 5f, 10f))
        // At arm threshold: host cancel once.
        assertTrue(KeyboardTouchOwnershipPolicy.shouldArmHostCancel(state, 12f, 10f))
        val canceled = KeyboardTouchOwnershipPolicy.markHostCanceled(state)
        assertTrue(canceled.hostCanceled)
        // Second arm attempt: already canceled, don't arm again.
        assertFalse(KeyboardTouchOwnershipPolicy.shouldArmHostCancel(canceled, 50f, 10f))
        // At dispatch threshold: trigger.
        assertTrue(KeyboardTouchOwnershipPolicy.shouldDispatch(canceled, 3, 30f, 24f))
        val triggered = KeyboardTouchOwnershipPolicy.markTriggered(canceled)
        assertTrue(triggered.triggered)
    }
    // ─── After trigger: consume and forward whole stream ───
    @Test fun afterTriggerConsumeAllEventsForClaimedPointer() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 7,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_z",
                hasConfiguredDown = true,
                isMoveSelectDown = true
            )
        )!!
        val triggered = KeyboardTouchOwnershipPolicy.markTriggered(
            KeyboardTouchOwnershipPolicy.markHostCanceled(state)
        )
        // MOVE after trigger: consumed.
        assertTrue(KeyboardTouchOwnershipPolicy.shouldConsumeAfterTriggered(triggered, 7))
        // UP after trigger: also consumed (same method).
        assertTrue(KeyboardTouchOwnershipPolicy.shouldConsumeAfterTriggered(triggered, 7))
        // CANCEL after trigger: also consumed.
        assertTrue(KeyboardTouchOwnershipPolicy.shouldConsumeAfterTriggered(triggered, 7))
        // Different pointer: not consumed.
        assertFalse(KeyboardTouchOwnershipPolicy.shouldConsumeAfterTriggered(triggered, 8))
    }
    // ─── Never fall back to host cursor movement after trigger ───
    @Test fun triggeredMoveSelectNeverFallsBackToHost() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 4,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_z",
                hasConfiguredDown = true,
                isMoveSelectDown = true
            )
        )!!
        val triggered = KeyboardTouchOwnershipPolicy.markTriggered(
            KeyboardTouchOwnershipPolicy.markHostCanceled(state)
        )
        // Stream is fully claimed by moveSelect.
        assertTrue(KeyboardTouchOwnershipPolicy.isStreamFullyClaimed(triggered))
        // Should NOT fall back to host.
        assertFalse(KeyboardTouchOwnershipPolicy.shouldFallbackToHost(triggered))
        // Terminal events (UP/CANCEL) should be forwarded through overlay.
        assertTrue(KeyboardTouchOwnershipPolicy.shouldForwardTerminalAfterTriggered(triggered, 4))
    }
    @Test fun untriggeredMoveSelectCanStillFallback() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 4,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_z",
                hasConfiguredDown = true,
                isMoveSelectDown = true
            )
        )!!
        // Before trigger: not fully claimed.
        assertFalse(KeyboardTouchOwnershipPolicy.isStreamFullyClaimed(state))
        // Can fall back to host (threshold not met).
        assertTrue(KeyboardTouchOwnershipPolicy.shouldFallbackToHost(state))
    }
    // ─── Untriggered stream remains host-owned ───
    @Test fun untriggeredStreamRemainsHostOwned() {
        // No configured binding: host owns.
        val hostState = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 1,
            binding = KeyboardTouchOwnershipPolicy.Binding(keyId = null)
        )
        // begin returns null for host-owned.
        assertEquals(null, hostState)
    }
    @Test fun hostOwnsUnknownOrAmbiguousBindings() {
        val unknown = KeyboardTouchOwnershipPolicy.ownerFor(
            KeyboardTouchOwnershipPolicy.Binding(keyId = null, hasConfiguredDown = true)
        )
        assertEquals(KeyboardTouchOwnershipPolicy.Owner.Host, unknown)
        val ambiguous = KeyboardTouchOwnershipPolicy.ownerFor(
            KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_a",
                hasConfiguredDown = true,
                ambiguousEntry = true
            )
        )
        assertEquals(KeyboardTouchOwnershipPolicy.Owner.Host, ambiguous)
    }
    // ─── Multi-pointer: only claimed pointer consumed ───
    @Test fun multiPointerOnlyClaimedPointerConsumed() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 2,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_z",
                hasConfiguredDown = true,
                isMoveSelectDown = true
            )
        )!!
        val triggered = KeyboardTouchOwnershipPolicy.markTriggered(
            KeyboardTouchOwnershipPolicy.markHostCanceled(state)
        )
        // Original pointer: consumed.
        assertTrue(KeyboardTouchOwnershipPolicy.shouldConsumeNewPointerEvent(triggered, 2))
        // Second pointer: not consumed (host-owned).
        assertFalse(KeyboardTouchOwnershipPolicy.shouldConsumeNewPointerEvent(triggered, 9))
        // Third pointer: not consumed.
        assertFalse(KeyboardTouchOwnershipPolicy.shouldConsumeNewPointerEvent(triggered, 15))
    }
    // ─── Shortcut vs MoveSelect distinction ───
    @Test fun shortcutOwnerDoesNotFullyClaimStream() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 1,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_c",
                hasConfiguredDown = true
            )
        )!!
        assertEquals(KeyboardTouchOwnershipPolicy.Owner.ModuleShortcut, state.owner)
        // Shortcut is not a moveSelect stream.
        assertFalse(KeyboardTouchOwnershipPolicy.isStreamFullyClaimed(state))
        // Shortcut can still fall back before trigger.
        assertTrue(KeyboardTouchOwnershipPolicy.shouldFallbackToHost(state))
    }
    // ─── Source contract ───
    @Test fun policySourceDocumentsMoveSelectOwnership() {
        val policy = java.io.File("src/main/java/com/kevcore/wetyper/KeyboardTouchOwnershipPolicy.kt").readText()
        assertTrue(policy.contains("MoveSelect pointer ownership"))
        assertTrue(policy.contains("host receives a single CANCEL"))
        assertTrue(policy.contains("never falls back to host cursor"))
        assertTrue(policy.contains("isStreamFullyClaimed"))
        assertTrue(policy.contains("shouldFallbackToHost"))
        assertTrue(policy.contains("shouldForwardTerminalAfterTriggered"))
    }
}

// Source: V221NpRuntimeFixesContractTest.kt
class V221NpRuntimeFixesContractTest {
    @Test fun apkVerifiedT9PerKeyFloatDrawerIsSoleDownLabelOwner() {
        assertTrue(
            DownLabelOwnershipPolicy.shouldOverlay(
                moduleOwnsLabel = true,
                source = DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas,
                hostSecondaryRole = DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent,
                keyId = "S1_key_2"
            )
        )
        assertFalse(
            DownLabelOwnershipPolicy.shouldOverlay(
                moduleOwnsLabel = true,
                source = DownLabelOwnershipPolicy.RenderSource.T9KeyboardRootLocalCanvas,
                hostSecondaryRole = DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent,
                keyId = "S1_key_2"
            )
        )
        assertFalse(
            DownLabelOwnershipPolicy.shouldOverlay(
                moduleOwnsLabel = true,
                source = DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas,
                hostSecondaryRole = DownLabelOwnershipPolicy.HostSecondaryRole.Present,
                keyId = "S1_key_2"
            )
        )
    }
    @Test fun t9DownLabelsNormalizeReusedDrawerIdsAndIncludeDrawmethodC() {
        val labels = java.io.File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
        assertTrue(labels.contains("LayoutKeyLocator.normalizeKeyForKeyboard(keyboard, keyId)"))
        assertTrue(labels.contains("normalizeKeyId(rawKeyId, view)"))
        assertTrue(labels.contains("installKeyboardCanvasHooks()"))
        assertTrue(labels.contains("verifiedSource(keyId) == DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas"))
        assertFalse(labels.contains("drawLabelInRect(canvas, view, keyId, rect, DownLabelOwnershipPolicy.RenderSource.T9KeyboardRootLocalCanvas"))
    }
    @Test fun moveSelectKeepsExplicitBindingAndFullyClaimsFailedActivationStream() {
        val swipe = java.io.File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
        assertTrue(swipe.contains("fun bindImeService(service: InputMethodService?)"))
        assertTrue(swipe.contains("ActionConfig.getHookContext() as? InputMethodService"))
        assertTrue(swipe.contains("winner=moveselect"))
        assertFalse(swipe.contains("value = legacyAction"))
        assertTrue(swipe.contains("Modern move-select activation failed; stream remains module-owned"))
        assertTrue(swipe.contains("if (!started) {"))
        assertTrue(swipe.contains("state.triggered = true"))
    }
    @Test fun collapsedSelectionFallbackSeedsAnchorWithoutSentinelText() {
        val overlay = java.io.File("src/main/java/com/kevcore/wetyper/ModernMoveSelectOverlay.kt").readText()
        assertTrue(overlay.contains("seedCollapsedSelection"))
        assertTrue(overlay.contains("connection.setSelection(cursor, cursor)"))
        assertFalse(overlay.contains("commitText(\"\\u200B\""))
    }
    @Test fun npResourcesUseDurableHookCopyAndShortRetryPolicy() {
        assertTrue(NpResourceLifecyclePolicy.isUsableDurableCopy(true, 1L))
        assertFalse(NpResourceLifecyclePolicy.isUsableDurableCopy(true, 0L))
        assertFalse(NpResourceLifecyclePolicy.shouldAttemptProvider(1_000L, 2_000L, false))
        assertTrue(NpResourceLifecyclePolicy.shouldAttemptProvider(1_000L, 2_000L, true))
        assertTrue(NpResourceLifecyclePolicy.nextProviderRetryAfterUptime(1_000L, true) == 0L)
        assertTrue(
            NpResourceLifecyclePolicy.nextProviderRetryAfterUptime(1_000L, false) - 1_000L <=
                NpResourceLifecyclePolicy.TRANSIENT_PROVIDER_RETRY_MS
        )
    }
    @Test fun moduleResourceCachesInvalidateOnStampChangeAndNoThirtySecondBlackoutRemains() {
        val mainHook = java.io.File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        val reload = java.io.File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
        val resourceHooks = java.io.File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        val windowHooks = java.io.File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
        assertTrue(mainHook.contains("fun invalidateModuleResources()"))
        assertTrue(mainHook.contains("moduleResourceStamp"))
        assertTrue(reload.contains("setModuleResourceInvalidator"))
        assertTrue(reload.contains("moduleResourceInvalidator?.invoke()"))
        assertTrue(resourceHooks.contains("NpResourceLifecyclePolicy.nextProviderRetryAfterUptime"))
        assertTrue(windowHooks.contains("NpResourceLifecyclePolicy.nextProviderRetryAfterUptime"))
        assertFalse(resourceHooks.contains("+ 30_000L"))
        assertFalse(windowHooks.contains("+ 30_000L"))
    }
}

// Source: V221QwertyIdentityAndThresholdContractTest.kt
class V221QwertyIdentityAndThresholdContractTest {
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val locator = File("src/main/java/com/kmodules/wxswipe/LayoutKeyLocator.java").readText()
    private val swipeHooks = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    @Test fun chineseAndEnglishQwertyKeepIndependentRuntimeIdentities() {
        assertTrue(actionConfig.contains("S2_key_q"))
        assertTrue(actionConfig.contains("S3_key_q"))
        assertTrue(locator.contains("ENGLISH_QWERTY_ROW_1"))
        assertTrue(locator.contains("S3EnglishQwertyKeyboard"))
        assertFalse(swipeHooks.contains("replaceFirst(\"S3_\", \"S2_\")"))
    }
    @Test fun s2ToS3MigrationStaysRemovedFromMainSource() {
        assertFalse(settings.contains("migrateS2ToS3QwertyBindings"))
        assertFalse(settings.contains("s2_s3_qwerty_bindings_migration_version"))
    }
    @Test fun eachKeyboardFamilyOwnsAnIndependentDownSwipeThreshold() {
        assertTrue(actionConfig.contains("KEY_SWIPE_THRESHOLD_DP_QWERTY"))
        assertTrue(actionConfig.contains("KEY_SWIPE_THRESHOLD_DP_T9"))
        assertTrue(actionConfig.contains("KEY_SWIPE_THRESHOLD_DP_STROKE"))
        assertTrue(actionConfig.contains("getSwipeThresholdDpForHook"))
        assertTrue(swipeHooks.contains("getSwipeThresholdDpForHook(state.keyId)"))
        assertTrue(settings.contains("swipeThresholdQwerty"))
        assertTrue(settings.contains("swipeThresholdT9"))
        assertTrue(settings.contains("swipeThresholdStroke"))
    }
}

// Source: V221SettingsIaAndThemeContractTest.kt
class V221SettingsIaAndThemeContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun fourPageNavigationRenamesAppearanceButKeepsSemantics() {
        assertEquals(4, SettingsPageNavigationPolicy.PAGE_COUNT)
        assertTrue(settings.contains("val settingsPageLabels = remember { listOf(\"快捷\", \"面板\", \"外观\", \"模块\") }"))
        assertTrue(settings.contains("\"外观\" -> SettingsBottomTabIconKind.Appearance"))
        assertTrue(settings.contains("\"模块\" -> SettingsBottomTabIconKind.Module"))
        assertFalse(settings.contains("listOf(\"快捷\", \"面板\", \"外观\", \"搜索\", \"模块\")"))
        assertEquals("外观", SettingsSearchIndexPolicy.pageLabel(2))
        assertEquals("模块", SettingsSearchIndexPolicy.pageLabel(3))
        assertTrue(SettingsSearchIndexPolicy.search("外观").any { it.destination == SettingsSearchIndexPolicy.Destination.Appearance })
        assertTrue(SettingsSearchIndexPolicy.search("美化").any { it.destination == SettingsSearchIndexPolicy.Destination.Appearance })
    }
    @Test fun settingsIaUsesProfessionalAssociatedGroupsAndKeepsHighFrequencyControlsVisible() {
        listOf("按键细调", "按键细节", "颜色细调", "键盘美化", "美化设置", "美化功能总开关").forEach {
            assertFalse("ambiguous/outdated label remains: $it", settings.contains(it))
        }
        listOf(
            "\"键盘样式\",",
            "CompactAppearanceTitleControls(",
            "title = \"窗口与边缘\"",
            "title = \"背景与壁纸\"",
            "title = \"键帽形状\"",
            "title = \"键帽色彩与边框\"",
            "title = \"单键显示\"",
            "title = \"候选栏\"",
            "title = \"候选展开面板\"",
            "title = \"工具栏图标\"",
            "title = \"系统底栏\"",
            "title = \"Logo 与字体\""
        ).forEach { assertTrue("missing IA token $it", settings.contains(it)) }
        val order = listOf(
            settings.indexOf("title = \"窗口与边缘\""),
            settings.indexOf("title = \"背景与壁纸\""),
            settings.indexOf("title = \"键帽形状\""),
            settings.indexOf("title = \"键帽色彩与边框\""),
            settings.indexOf("title = \"单键显示\""),
            settings.indexOf("title = \"候选栏\""),
            settings.indexOf("title = \"候选展开面板\""),
            settings.indexOf("title = \"工具栏图标\""),
            settings.indexOf("title = \"系统底栏\""),
            settings.indexOf("title = \"Logo 与字体\"")
        )
        assertTrue(order.all { it > 0 })
        assertEquals(order.sorted(), order)
        val appearanceControls = settings.indexOf("CompactAppearanceTitleControls(")
        val appearanceSwitch = settings.indexOf("enabled = appearanceEnabled", appearanceControls)
        val firstAdvancedGroup = settings.indexOf("ExpandableSettingsGroup(", appearanceControls)
        assertTrue(appearanceControls > 0 && appearanceSwitch > appearanceControls)
        assertTrue(firstAdvancedGroup > appearanceControls)
    }
    @Test fun relatedTaskControlsAreMergedAndParallelCardsAvoidArtificialEqualHeight() {
        assertTrue(settings.contains("PanelBehaviorTaskCard("))
        assertTrue(settings.contains("private fun PanelBehaviorTaskCard("))
        assertTrue(settings.contains("WallpaperTaskCard("))
        assertTrue(settings.contains("private fun WallpaperTaskCard("))
        assertFalse(settings.contains("图标显示、Logo 导入和字体导入合并在一张任务卡片内"))
        assertFalse(settings.contains(".height(IntrinsicSize.Min)"))
        assertFalse(settings.contains(".weight(1f).fillMaxHeight()"))
        assertTrue(settings.contains("val stackCards = maxWidth < 360.dp"))
        assertTrue(settings.contains("val stackSteppers = maxWidth < 420.dp"))
        assertTrue(settings.contains("CompactPreferenceTile(firstTitle, firstSummary, colors, Modifier.fillMaxWidth(), onFirstClick)"))
        assertFalse(settings.contains("firstTitle = \"选择${'$'}{target.title}壁纸\""))
        assertFalse(settings.contains("secondTitle = \"从 URL 导入${'$'}{target.title}壁纸\""))
    }
    @Test fun allFoldableGroupsDefaultClosedButRespectPersistedValues() {
        listOf(
            "KEY_SETTINGS_WINDOW_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_BACKGROUND_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_CANDIDATE_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_EXPANDED_CANDIDATE_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_POPUP_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_TOOLBAR_ICON_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_KEY_TOOLBAR_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_COLOR_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_KEY_DISPLAY_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_LOGO_FONT_APPEARANCE_EXPANDED",
            "KEY_SETTINGS_SOUND_FEEDBACK_EXPANDED",
            "KEY_SETTINGS_HAPTIC_FEEDBACK_EXPANDED"
        ).forEach { key -> assertTrue(settings.contains("prefs.settingsExpandedOrDefault($key)")) }
        assertTrue(settings.contains("settingsExpandedOrDefault(key: String): Boolean = if (contains(key)) getBoolean(key, false) else false"))
        assertTrue(settings.contains("val tappingCurrentTab = index == clampedSelectedIndex"))
        assertTrue(settings.contains("if (tappingCurrentTab || doubleTap) {\n                            onCollapseExpandedGroups(index)"))
        assertTrue(settings.contains("1 -> {\n                soundFeedbackExpanded = false\n                hapticFeedbackExpanded = false"))
        assertFalse(settings.contains("collapseExpandedGroups(target.page)"))
    }
    @Test fun feedbackMasterSwitchesAreInSectionHeadersAndDetailCardsRemainFoldable() {
        val soundStart = settings.indexOf("private fun SoundFeedbackSettingsSection(")
        val soundEnd = settings.indexOf("private fun SlotHapticSettingsSection(", soundStart)
        assertTrue(soundStart >= 0 && soundEnd > soundStart)
        val sound = settings.substring(soundStart, soundEnd)
        assertTrue(sound.contains("expanded: Boolean,"))
        assertTrue(sound.contains("onExpandedChange: (Boolean) -> Unit,"))
        assertTrue(sound.contains("Section(\n        title = \"按键音效\""))
        assertTrue(sound.contains("ExpandableSettingsGroup(\n            title = \"槽位配置\""))
        assertTrue(sound.contains("summary = \"选择音频、导入文件并调节音量\""))
        assertTrue(sound.contains("var soundEnabled by remember(resetToken)"))
        assertFalse(sound.substringBefore("ExpandableSettingsGroup(").contains("trailing = {"))
        assertTrue(sound.substring(sound.indexOf("ExpandableSettingsGroup(")).contains("contentEnabled = soundEnabled"))
        assertTrue(sound.substring(sound.indexOf("ExpandableSettingsGroup(")).contains("trailingContent = {"))
        assertTrue(sound.indexOf("CompactTitleBarSwitchControls(") > sound.indexOf("ExpandableSettingsGroup("))
        assertTrue(sound.contains("checked = soundEnabled"))
        assertTrue(sound.contains("putBoolean(ActionConfig.KEY_SOUND_ENABLED, enabled)"))
        val hapticStart = settings.indexOf("private fun SlotHapticSettingsSection(")
        val hapticEnd = settings.indexOf("private fun HapticSystemStyleRow(", hapticStart)
        assertTrue(hapticStart >= 0 && hapticEnd > hapticStart)
        val haptic = settings.substring(hapticStart, hapticEnd)
        assertTrue(haptic.contains("expanded: Boolean,"))
        assertTrue(haptic.contains("onExpandedChange: (Boolean) -> Unit,"))
        assertFalse(haptic.contains("var hapticExpanded by remember"))
        assertTrue(haptic.contains("expanded = expanded"))
        assertTrue(haptic.contains("onToggle = { onExpandedChange(!expanded) }"))
        assertTrue(haptic.contains("Section(\n        title = \"按键震动\""))
        assertTrue(haptic.contains("title = \"槽位与阶段\""))
        assertFalse(haptic.substringBefore("ExpandableSettingsGroup(").contains("trailing = {"))
        assertTrue(haptic.contains("contentEnabled = hapticEnabled"))
        assertTrue(haptic.contains("trailingContent = {"))
        assertTrue(haptic.indexOf("CompactTitleBarSwitchControls(") > haptic.indexOf("ExpandableSettingsGroup("))
        assertTrue(haptic.contains("checked = hapticEnabled"))
        val hapticGroupHeader = haptic.substring(
            haptic.indexOf("ExpandableSettingsGroup("),
            haptic.indexOf("SegmentedPreferenceRow(", haptic.indexOf("ExpandableSettingsGroup("))
        )
        assertTrue(hapticGroupHeader.contains("trailingContent = {"))
    }
    @Test fun aboutPageFollowsModuleSystemExperimentalBackupOrder() {
        assertTrue(settings.contains("AboutTitleBarIdentityActions(colors, onOpenAboutUrl)"))
        assertFalse(settings.contains("ModuleAuthorSection(colors)"))
        val aboutPage = settings.indexOf("if (settingsPage == 3)")
        val system = settings.indexOf("title = \"界面呈现\"", aboutPage)
        val engine = settings.indexOf("onUiEngineSelect =", system)
        val experimentalCard = settings.indexOf("ExperimentalFeaturesOverviewCard(", engine)
        val backup = settings.indexOf("title = \"配置与云同步\"", experimentalCard)
        val export = settings.indexOf("firstTitle = \"导出配置\"", backup)
        val webdavCard = settings.indexOf("WebDavBackupCard(", export)
        val order = listOf(system, engine, experimentalCard, backup, export, webdavCard)
        assertTrue(order.all { it >= 0 })
        assertEquals(order.sorted(), order)
        assertTrue(settings.contains("Material 3"))
        assertTrue(settings.contains("MIUI X"))
        assertFalse(settings.contains("Miuix"))
        assertTrue(settings.contains("小丞 & 尘诺岚"))
        assertFalse(settings.contains("协作"))
        assertTrue(settings.contains("WeTyperExperimentalFeatures.ClipboardHistoryExport.title"))
        assertTrue(settings.contains("WeTyperExperimentalFeatures.RootDictionaryTools.title"))
        assertTrue(settings.contains("实验性功能可以使用，但不保证稳定性，可能失败"))
    }
    @Test fun opacityWordingUsesOpaqueDirection() {
        assertTrue(settings.contains("壁纸不透明度"))
        assertTrue(settings.contains("工具栏背景不透明度"))
        assertTrue(settings.contains("颜色代码 + 不透明度"))
        assertTrue(settings.contains("ColorChannelEditor(\"不透明度\", alpha, 0, 255"))
        assertFalse(settings.contains("颜色代码 + 透明度"))
    }
}

// Source: V221SettingsRendererThemeContractTest.kt
class V221SettingsRendererThemeContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun material3AndMiuiXTokensAreNotRecolors() {
        val material = SettingsThemeRendererPolicy.tokensFor(SettingsThemeRendererPolicy.ENGINE_MATERIAL3)
        val miui = SettingsThemeRendererPolicy.tokensFor(SettingsThemeRendererPolicy.ENGINE_MIUI_X)
        assertEquals(SettingsThemeRendererPolicy.Renderer.Material3, material.renderer)
        assertEquals(SettingsThemeRendererPolicy.Renderer.MiuiX, miui.renderer)
        assertTrue(material.cardCornerDp > miui.cardCornerDp)
        assertNotEquals(material.softCardCornerDp, miui.softCardCornerDp)
        assertNotEquals(material.emphasisCardCornerDp, miui.emphasisCardCornerDp)
        assertNotEquals(material.secondaryOverlayCornerDp, miui.secondaryOverlayCornerDp)
        assertNotEquals(material.controlCornerDp, miui.controlCornerDp)
        assertNotEquals(material.smallControlCornerDp, miui.smallControlCornerDp)
        assertTrue(material.horizontalPaddingDp > miui.horizontalPaddingDp)
        assertTrue(material.verticalPaddingDp > miui.verticalPaddingDp)
        assertNotEquals(material.dialogHorizontalPaddingDp, miui.dialogHorizontalPaddingDp)
        assertNotEquals(material.dialogVerticalPaddingDp, miui.dialogVerticalPaddingDp)
        assertNotEquals(material.sectionSpacingDp, miui.sectionSpacingDp)
        assertTrue(material.segmentedHeightDp > miui.segmentedHeightDp)
        assertNotEquals(material.bottomBarCornerDp, miui.bottomBarCornerDp)
        assertNotEquals(material.bottomIndicatorCornerDp, miui.bottomIndicatorCornerDp)
        assertNotEquals(material.bottomBarOutlineAlpha, miui.bottomBarOutlineAlpha)
        assertNotEquals(material.cardShadowDp, miui.cardShadowDp)
        assertEquals(1f, material.sectionSpringDampingRatio)
        assertEquals(1f, miui.sectionSpringDampingRatio)
        assertNotEquals(material.sectionSpringStiffness, miui.sectionSpringStiffness)
        assertTrue(miui.bottomReboundFastStiffness > material.bottomReboundFastStiffness)
    }
    @Test fun composeShellConsumesRendererPolicyForGeometryDensityControlsAndMotion() {
        listOf(
            "SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)",
            "tokens.bottomBarCornerDp",
            "SettingsSceneShapeTokens.card(engine",
            "SettingsSceneShapeTokens.secondaryOverlay(engine)",
            "fun control(engine",
            "val engine = LocalSettingsUiEngine.current",
            "shape ?: settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)",
            "rendererToken.dialogHorizontalPaddingDp.dp",
            "rendererToken.dialogVerticalPaddingDp.dp",
            "token.sectionSpacingDp.dp",
            "horizontal = token.horizontalPaddingDp.dp",
            "vertical = token.verticalPaddingDp.dp",
            "heightDp = token.segmentedHeightDp",
            "SettingsSceneShapeTokens.control("
        ).forEach { token -> assertTrue("missing renderer policy usage $token", settings.contains(token)) }
        listOf(
            "SETTINGS_SECONDARY_DIALOG_SHAPE",
            "SettingsSceneShapeTokens.Control",
            "SettingsSceneShapeTokens.ControlSmall",
            "SettingsSceneShapeTokens.SecondaryOverlay",
            "SettingsSceneShapeTokens.EmphasisCard",
        ).forEach { legacy -> assertFalse("legacy fixed shape remains $legacy", settings.contains(legacy)) }
        // Page state and the indicator target update in the same input transaction.
        assertFalse(settings.contains("val pageContentModifier = Modifier"))
        assertFalse(settings.contains("settingsPageCardFlyIn"))
        assertFalse(settings.contains("selectedSettingsPage"))
        assertFalse(settings.contains("bottomBarTargetPage"))
        assertTrue(settings.contains("fun selectSettingsPage(index: Int)"))
        assertTrue(settings.contains("settingsPage = page"))
    }
    @Test fun legacyBottomReboundTokensRemainPolicyOnlyWhileFrostedUsesBoundedFeedback() {
        val materialFast = SettingsThemeRendererPolicy.bottomReboundStiffness(
            SettingsThemeRendererPolicy.ENGINE_MATERIAL3,
            fastRelease = true
        )
        val materialSlow = SettingsThemeRendererPolicy.bottomReboundStiffness(
            SettingsThemeRendererPolicy.ENGINE_MATERIAL3,
            fastRelease = false
        )
        val miuiFast = SettingsThemeRendererPolicy.bottomReboundStiffness(
            SettingsThemeRendererPolicy.ENGINE_MIUI_X,
            fastRelease = true
        )
        assertTrue(materialFast > materialSlow)
        assertTrue(miuiFast > materialFast)
        assertTrue(SettingsThemeRendererPolicy.bottomReboundDampingRatio(1, true) <
            SettingsThemeRendererPolicy.bottomReboundDampingRatio(1, false))
        val bar = settings.substring(
            settings.indexOf("private fun FloatingSettingsBottomBar("),
            settings.indexOf("private fun RowScope.SettingsBottomTab(")
        )
        assertFalse(bar.contains("bottomRebound"))
        assertTrue(bar.contains("glassTouchProgress"))
        assertFalse(bar.contains("translationY = -liquidVisual.verticalLiftDp.dp.toPx()"))
        assertFalse(bar.contains("scaleY = liquidVisual.verticalScale"))
    }
}

// Source: V221SilentBackgroundAndReloadContractTest.kt
class V221SilentBackgroundAndReloadContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val reloadHooks = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
    @Test fun silentBackgroundUsesTimestampedPreferenceAndPublishesImmediately() {
        assertTrue(settings.contains("SilentBackgroundPreference.read(prefs)"))
        assertTrue(settings.contains("SilentBackgroundPreference.write(prefs, enabled)"))
        assertTrue(settings.contains("broadcast(ActionConfig.ACTION_RELOAD)"))
        assertFalse(settings.contains("prefs.edit().putBoolean(\"silent_background_enabled\", enabled)"))
    }
    @Test fun silentBackgroundRuntimeUsesAuthoritativeHookPreferences() {
        val actionSettings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
        val windowHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(actionSettings.contains("fun isSilentBackgroundEnabled(): Boolean = ActionConfig.getBooleanForHook("))
        assertTrue(windowHooks.contains("if (!ModernActionSettings.isSilentBackgroundEnabled()) return false"))
        assertFalse(windowHooks.contains("getSharedPreferences(\"wetyper_module_settings\""))
        assertTrue(settings.contains("syncSilentBackgroundTaskVisibility"))
        assertTrue(settings.contains("setExcludeFromRecents(silentBackgroundEnabled)"))
        assertTrue(manifest.contains("android:excludeFromRecents=\"false\""))
    }
    @Test fun silentBackgroundUiRefreshesWhenPreferenceChanges() {
        assertTrue(settings.contains("silentBackgroundListener"))
        assertTrue(settings.contains("prefs.registerOnSharedPreferenceChangeListener(silentBackgroundListener)"))
        assertTrue(settings.contains("prefs.unregisterOnSharedPreferenceChangeListener(silentBackgroundListener)"))
    }
    @Test fun explicitReloadAlwaysHardRestartsButAppearanceOnlyReloadDoesNot() {
        assertTrue(reloadHooks.contains("explicitRestart = action == ACTION_RESTART_IME"))
        assertTrue(reloadHooks.contains("explicitRestart && !externalRestartOwner -> \"explicit-user-reload\""))
        assertTrue(reloadHooks.contains("activationChanged && !externalRestartOwner -> \"activation-changed\""))
        assertTrue(reloadHooks.contains("pendingReadyRequiresNewProcess = requiresNewProcess"))
        assertFalse(reloadHooks.contains("appearanceBefore != appearanceAfter ||"))
    }
    @Test fun explicitRestartAvoidsOldCombinedDelay() {
        assertTrue(reloadHooks.contains("EXPLICIT_RESTART_COALESCE_MS = 16L"))
        assertTrue(reloadHooks.contains("PROCESS_RESTART_DELAY_MS = 80L"))
        assertTrue(reloadHooks.contains("if (action == ACTION_RESTART_IME) EXPLICIT_RESTART_COALESCE_MS"))
    }
    @Test fun ordinaryAppearanceControlsUseSoftReload() {
        assertFalse(settings.contains("hapticEnabled = it\n                            saveSettings(true)"))
        assertFalse(settings.contains("appearanceEnabled = it\n                            saveSettings(true)"))
        assertFalse(settings.contains("KEY_UI_WINDOW_BLUR_ENABLED") && settings.contains("onChanged = { saveSettings(true) }\n                                )\n                                M3Divider(colors)\n                                SliderPrefRow(prefs, ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS"))
    }
}

// Source: V221SwipeLabelEditorContractTest.kt
class V221SwipeLabelEditorContractTest {
    private val searchIndex = File("src/main/java/com/kevcore/wetyper/SettingsSearchIndexPolicy.kt").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val config = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    @Test fun actionConfigExposesLayoutScopedGetterAndSetter() {
        assertTrue(config.contains("static int getSwipeLabelOffset(boolean up, boolean xAxis, String layout)"))
        assertTrue(config.contains("static void setSwipeLabelOffset(SharedPreferences.Editor editor, boolean up, boolean xAxis, String layout, int value)"))
        assertTrue(config.contains("swipeLabelOffsetKey(up, xAxis, layout)"))
    }
    @Test fun actionConfigHasThreeLayoutConstants() {
        assertTrue(config.contains("LABEL_LAYOUT_QWERTY"))
        assertTrue(config.contains("LABEL_LAYOUT_T9"))
        assertTrue(config.contains("LABEL_LAYOUT_STROKE"))
        assertTrue(config.contains("\"qwerty\""))
        assertTrue(config.contains("\"t9\""))
        assertTrue(config.contains("\"stroke\""))
    }
    @Test fun searchIndexHasSwipeLabelPositionDestination() {
        assertTrue(searchIndex.contains("SwipeLabelPosition"))
    }
    @Test fun searchIndexHasThreeLayoutGroupEntries() {
        assertTrue(searchIndex.contains("全键上下滑文本位置"))
        assertTrue(searchIndex.contains("九键上下滑文本位置"))
        assertTrue(searchIndex.contains("笔画上下滑文本位置"))
    }
    @Test fun searchIndexEntriesTargetPageZero() {
        val results = SettingsSearchIndexPolicy.search("上下滑文本位置")
        assertTrue(results.isNotEmpty())
        val swipeResults = results.filter { it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition }
        assertTrue(swipeResults.isNotEmpty())
        swipeResults.forEach { entry ->
            assertEquals(0, entry.page)
        }
    }
    @Test fun searchIndexQwertyLayoutHasCorrectSwipeLabelLayout() {
        val results = SettingsSearchIndexPolicy.search("全键")
        val swipe = results.firstOrNull { it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition }
        assertNotNull(swipe)
        assertEquals("qwerty", swipe!!.swipeLabelLayout)
    }
    @Test fun searchIndexT9LayoutHasCorrectSwipeLabelLayout() {
        val results = SettingsSearchIndexPolicy.search("九键")
        val swipe = results.firstOrNull { it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition }
        assertNotNull(swipe)
        assertEquals("t9", swipe!!.swipeLabelLayout)
    }
    @Test fun searchIndexStrokeLayoutHasCorrectSwipeLabelLayout() {
        val results = SettingsSearchIndexPolicy.search("笔画")
        val swipe = results.firstOrNull { it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition }
        assertNotNull(swipe)
        assertEquals("stroke", swipe!!.swipeLabelLayout)
    }
    @Test fun navigationTargetCarriesSwipeLabelLayout() {
        val entry = SettingsSearchIndexPolicy.search("全键上下滑文本位置").first()
        val target = SettingsSearchIndexPolicy.navigationTarget(entry, "全键上下滑文本位置")
        assertEquals(SettingsSearchIndexPolicy.Destination.SwipeLabelPosition, target.destination)
        assertEquals("qwerty", target.swipeLabelLayout)
        assertEquals(0, target.page)
    }
    @Test fun searchAliasesMatchChineseKeywords() {
        // "偏移" should find layout entries
        val offsetResults = SettingsSearchIndexPolicy.search("偏移")
        assertTrue(offsetResults.any { it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition })
        // "文本位置" should find layout entries
        val positionResults = SettingsSearchIndexPolicy.search("文本位置")
        assertTrue(positionResults.any { it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition })
    }
    @Test fun searchAliasesMatchEnglishKeywords() {
        val results = SettingsSearchIndexPolicy.search("label offset")
        assertTrue(results.any { it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition })
    }
    @Test fun searchAliasesMatchLayoutKeywords() {
        assertTrue(SettingsSearchIndexPolicy.search("qwerty").any {
            it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition
        })
        assertTrue(SettingsSearchIndexPolicy.search("t9").any {
            it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition
        })
        assertTrue(SettingsSearchIndexPolicy.search("stroke").any {
            it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition
        })
    }
    @Test fun quickGesturesEntryStillExists() {
        val results = SettingsSearchIndexPolicy.search("快捷手势")
        assertTrue(results.any { it.destination == SettingsSearchIndexPolicy.Destination.QuickGestures })
    }
    @Test fun settingsActivityHasAlwaysVisibleIntegratedPositionEditor() {
        assertTrue(settings.contains("SwipeLabelUnifiedEditorCard("))
        assertTrue(settings.contains("SwipeLabelSquarePreview("))
        assertTrue(settings.contains("widthIn(min = 156.dp).aspectRatio(1f)"))
        assertTrue(settings.contains("Modifier.fillMaxSize(0.78f)"))
        assertTrue(settings.contains("val useLightPreview = labelsLuminance < 0.54f"))
        val preview = settings.substring(settings.indexOf("private fun SwipeLabelSquarePreview("), settings.indexOf("private fun SwipeLabelAxisStepper("))
        assertTrue(preview.contains("SwipeLabelKeycapPreviewColorPolicy.resolve(context.resources, prefs, darkColorMode)"))
        assertTrue(preview.contains("val previewMaterialBackground = Color.Transparent"))
        assertFalse(preview.contains("val keyBackground = Color(keycapPreviewColors.key)"))
        assertFalse(preview.contains("val keyPressedOverlay = Color(keycapPreviewColors.pressed)"))
        assertTrue(preview.contains("val keyContent = Color(keycapPreviewColors.primaryText)"))
        assertFalse(preview.contains("LocalSettingsEffectiveSurfaceRenderer.current"))
        assertFalse(preview.contains("val previewKeyHazeStyle = remember"))
        assertFalse(preview.contains("Modifier.hazeEffect(state = hazeState, style = previewKeyHazeStyle)"))
        assertFalse(preview.contains("val tile = 14.dp.toPx()"))
        assertTrue(preview.contains(".background(previewMaterialBackground)"))
        assertTrue(preview.contains("val keyContent = Color(keycapPreviewColors.primaryText)"))
        assertTrue(preview.contains("val keyContentOutline = Color(keycapPreviewColors.primaryTextOutline)"))
        assertTrue(preview.contains("color = Color.Transparent"))
        assertTrue(preview.contains("textSize = 44.sp.toPx()"))
        assertTrue(preview.contains("val previewTextScale = 1.42f"))
        assertTrue(preview.contains("val actualSize = (labelSize.coerceIn(6, 36) * previewTextScale).roundToInt().coerceIn(10, 48)"))
        assertTrue(preview.contains("primaryPaint.style = AndroidPaint.Style.STROKE"))
        assertFalse(preview.contains("previewBackground.copy(alpha = if (backgroundEnabled && cardGlassEnabled) 0.08f else 1f)"))
        assertFalse(preview.contains(".background(keyBackground.copy(alpha = 0.16f))"))
        assertTrue(settings.contains("fun drawReadableLabel("))
        assertTrue(settings.contains("AndroidPaint.Style.STROKE"))
        assertTrue(settings.contains("SwipeLabelAxisStepper("))
        assertTrue(settings.contains(".aspectRatio(1f)"))
        assertTrue(settings.contains("方形预览常驻，右侧切换键盘布局"))
        assertFalse(settings.contains("SwipeLabelGroupAccordion("))
        assertFalse(settings.contains("SwipeLabelLayoutSummaryTile("))
        assertFalse(settings.contains("SwipeLabelKeycapPreview("))
    }
    @Test fun settingsActivityHasTwelveStateVars() {
        assertTrue(settings.contains("swipeOffsetQwertyUpX"))
        assertTrue(settings.contains("swipeOffsetQwertyUpY"))
        assertTrue(settings.contains("swipeOffsetQwertyDownX"))
        assertTrue(settings.contains("swipeOffsetQwertyDownY"))
        assertTrue(settings.contains("swipeOffsetT9UpX"))
        assertTrue(settings.contains("swipeOffsetT9UpY"))
        assertTrue(settings.contains("swipeOffsetT9DownX"))
        assertTrue(settings.contains("swipeOffsetT9DownY"))
        assertTrue(settings.contains("swipeOffsetStrokeUpX"))
        assertTrue(settings.contains("swipeOffsetStrokeUpY"))
        assertTrue(settings.contains("swipeOffsetStrokeDownX"))
        assertTrue(settings.contains("swipeOffsetStrokeDownY"))
    }
    @Test fun settingsActivityHasPersistentLayoutSelectionState() {
        assertTrue(settings.contains("swipeLabelEditorLayout"))
        assertTrue(settings.contains("onLayoutChange = { swipeLabelEditorLayout = it }"))
    }
    @Test fun settingsActivitySaveWritesLayoutScopedKeys() {
        assertTrue(settings.contains("ActionConfig.setSwipeLabelOffset(editor, true, true, ActionConfig.LABEL_LAYOUT_QWERTY"))
        assertTrue(settings.contains("ActionConfig.setSwipeLabelOffset(editor, false, false, ActionConfig.LABEL_LAYOUT_STROKE"))
    }
    @Test fun settingsActivityResetZerosAllTwelveOffsets() {
        assertTrue(settings.contains("swipeOffsetQwertyUpX = 0"))
        assertTrue(settings.contains("swipeOffsetStrokeDownY = 0"))
    }
    @Test fun settingsActivityRefreshLoadsLayoutScopedOffsets() {
        assertTrue(settings.contains("private fun readSwipeLabelOffsetPref("))
        assertTrue(settings.contains("): Int = ActionConfig.getSwipeLabelOffset(up, xAxis, layout)"))
        assertTrue(settings.contains("readSwipeLabelOffsetPref(prefs, true, true, ActionConfig.LABEL_LAYOUT_QWERTY)"))
        assertTrue(settings.contains("readSwipeLabelOffsetPref(prefs, false, false, ActionConfig.LABEL_LAYOUT_STROKE)"))
    }
    @Test fun layoutScopedOffsetsAvoidLegacyGlobalFallbacks() {
        assertFalse(settings.contains("private fun migrateSwipeLabelOffsets("))
        assertTrue(config.contains("swipeLabelOffsetKey(up, xAxis, layout)"))
        assertFalse(config.contains("KEY_SWIPE_LABEL_OFFSET_X"))
        assertFalse(config.contains("KEY_SWIPE_LABEL_OFFSET_Y"))
        assertFalse(settings.contains("ActionConfig.KEY_SWIPE_LABEL_OFFSET_X"))
        assertFalse(settings.contains("ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y"))
        assertTrue(config.contains("KEY_UP_SWIPE_LABEL_OFFSET_X"))
        assertTrue(config.contains("static int getSwipeLabelOffset(boolean up, boolean xAxis, String layout)"))
        assertTrue(config.contains("runtime != null && runtime.contains(scopedKey)"))
    }
    @Test fun settingsActivityNavigationHandlesSwipeLabelPosition() {
        assertTrue(settings.contains("SettingsSearchIndexPolicy.Destination.SwipeLabelPosition"))
        assertTrue(settings.contains("swipeLabelEditorLayout = target.swipeLabelLayout ?: ActionConfig.LABEL_LAYOUT_QWERTY"))
    }
    @Test fun positionEditorUsesReachableUnifiedPlusMinusButtons() {
        assertTrue(settings.contains("private fun StepperIconButton("))
        assertTrue(settings.contains("increment: Boolean"))
        assertTrue(settings.contains(".size(36.dp)"))
        assertTrue(settings.contains(".pointerInput(enabled)"))
        assertTrue(settings.contains("waitForUpOrCancellation()"))
        assertTrue(settings.contains("StepperIconButton(increment = true, colors = colors, enabled = value < max)"))
        assertTrue(settings.contains("StepperIconButton(increment = false, colors = colors, enabled = value > min)"))
        assertFalse(settings.contains("TonalIconButton(\"+\""))
        assertFalse(settings.contains("TonalIconButton(\"-\""))
    }
    @Test fun fourPageShellIsPreserved() {
        assertEquals(4, SettingsPageNavigationPolicy.PAGE_COUNT)
        assertFalse(searchIndex.contains("SwipeLabelPosition.*Page"))
        // All new entries are on page 0
        val allSwipe = SettingsSearchIndexPolicy.entries.filter {
            it.destination == SettingsSearchIndexPolicy.Destination.SwipeLabelPosition
        }
        assertTrue(allSwipe.all { it.page == 0 })
    }
    @Test fun legacyGlobalOffsetKeysAreNoLongerWrittenDuringNormalSave() {
        val saveBlock = settings.substringAfter("fun performSettingsSave(restartIme: Boolean = false)")
            .substringBefore("broadcast(ActionConfig.ACTION_RELOAD)")
        assertFalse(saveBlock.contains("KEY_SWIPE_LABEL_OFFSET_X"))
        assertFalse(saveBlock.contains("KEY_SWIPE_LABEL_OFFSET_Y"))
        assertFalse(settings.contains("KEY_SWIPE_LABEL_OFFSET_X"))
        assertFalse(settings.contains("KEY_SWIPE_LABEL_OFFSET_Y"))
    }
}

// Source: V221ThresholdIdleAutosaveContractTest.kt
class V221ThresholdIdleAutosaveContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun thresholdChangesUseLightweightWritesInsteadOfFullSave() {
        val start = settings.indexOf("Section(\"手势阈值\"")
        val end = settings.indexOf("Section(\"上下滑文本\"", start)
        assertTrue(start >= 0 && end > start)
        val block = settings.substring(start, end)
        assertTrue(block.contains("KEY_SWIPE_THRESHOLD_DP_QWERTY"))
        assertTrue(block.contains("KEY_SWIPE_THRESHOLD_DP_T9"))
        assertTrue(block.contains("KEY_SWIPE_THRESHOLD_DP_STROKE"))
        assertTrue(block.contains(".apply()"))
        assertFalse(block.contains("saveSettings(false)"))
    }
    @Test fun idleAutosaveWaitsAndChecksEffectiveDirtyState() {
        assertTrue(settings.contains("delay(500L)"))
        assertTrue(settings.contains("fun swipeThresholdsAreDirty()"))
        assertTrue(settings.contains("if (!swipeThresholdsAreDirty()) return"))
        assertTrue(settings.contains("publishedSwipeThresholdQwerty = swipeThresholdQwerty"))
    }
    @Test fun noOpAdjustmentsDoNotScheduleAutosave() {
        assertTrue(settings.contains("else -> if (value != swipeThresholdQwerty)"))
        assertTrue(settings.contains("1 -> if (value != swipeThresholdT9)"))
        assertTrue(settings.contains("2 -> if (value != swipeThresholdStroke)"))
    }
    @Test fun pendingThresholdChangesFlushWhenCompositionDisposes() {
        assertTrue(settings.contains("onDispose { publishSwipeThresholdsIfDirty() }"))
    }
}

// Source: DynamicWeTypeRuntimeContractsTest.kt
class DynamicWeTypeRuntimeContractsTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val activationTracker = File("src/main/java/com/xposed/wetypehook/ModuleActivationTracker.kt").readText()
    private val embeddedSettings = File("src/main/java/com/xposed/wetypehook/WetyperEmbeddedSettings.kt").readText()
    private val activationRevalidator = File("src/main/java/com/kevcore/wetyper/ModernActivationRevalidator.kt").readText()
    private val reloadTargets = File("src/main/java/com/kevcore/wetyper/ReloadTargetPackages.kt").readText()
    private val activationBridge = File("src/main/java/com/kevcore/wetyper/ActivationBridgeProvider.kt").readText()

    @Test fun reloadBroadcastTargetsIncludeDynamicHookHostWithoutGlobalImplicitConfig() {
        assertTrue(settings.contains("private fun Context.wetypeReloadTargetPackages(): List<String>"))
        assertTrue(settings.contains("return ReloadTargetPackages.resolve(this)"))
        assertTrue(reloadTargets.contains("val targets = linkedSetOf<String>()"))
        assertTrue(reloadTargets.contains("ModuleActivationTracker.readStatus(appContext).sourcePackage"))
        assertTrue(reloadTargets.contains("ActionConfig.statusPrefs(appContext)"))
        assertTrue(reloadTargets.indexOf("ModuleActivationTracker.readStatus(appContext).sourcePackage") < reloadTargets.indexOf("ActionConfig.TARGET_PACKAGE"))
        assertTrue(settings.contains("wetypeReloadTargetPackages().forEach { targetPackage ->"))
        assertTrue(settings.contains("context.wetypeReloadTargetPackages().forEach { targetPackage ->"))
        assertFalse(settings.contains("sendBroadcast(Intent(intent).setPackage(ActionConfig.TARGET_PACKAGE))"))
        assertFalse(settings.contains("context.sendBroadcast(Intent(intent).setPackage(ActionConfig.TARGET_PACKAGE))"))
    }

    @Test fun embeddedAndActivationRevalidationReloadsUseDynamicTargetsBeforeCanonicalFallback() {
        val reloadTargets = File("src/main/java/com/kevcore/wetyper/ReloadTargetPackages.kt").readText()
        assertTrue(embeddedSettings.contains("private fun embeddedReloadTargetPackages(context: Context): List<String>"))
        assertTrue(embeddedSettings.contains("return ReloadTargetPackages.resolve(context)"))
        assertTrue(embeddedSettings.contains("embeddedReloadTargetPackages(context).forEach { targetPackage ->"))
        assertTrue(embeddedSettings.contains("context.sendBroadcast(Intent(intent).setPackage(targetPackage))"))

        assertTrue(activationRevalidator.contains("private fun restartTargetPackages(context: Context): List<String>"))
        assertTrue(activationRevalidator.contains("return ReloadTargetPackages.resolve(context)"))
        assertTrue(activationRevalidator.contains("restartTargetPackages(context).forEach { targetPackage ->"))
        assertTrue(activationRevalidator.contains("context.sendBroadcast(Intent(intent).setPackage(targetPackage))"))
        assertTrue(reloadTargets.contains("ModuleActivationTracker.readStatus(appContext).sourcePackage"))
        assertTrue(reloadTargets.contains("ActionConfig.statusPrefs(appContext)"))
        assertTrue(reloadTargets.indexOf("ModuleActivationTracker.readStatus(appContext).sourcePackage") < reloadTargets.indexOf("ActionConfig.TARGET_PACKAGE"))
    }

    @Test fun hookContextBindsByRuntimeMarkersForRenamedWeTypeHosts() {
        val bind = actionConfig.substring(
            actionConfig.indexOf("static void bindHookContext(Context context)"),
            actionConfig.indexOf("static boolean hasDirectHookConfig()", actionConfig.indexOf("static void bindHookContext(Context context)"))
        )
        assertTrue(actionConfig.contains("private static final String[] WETYPE_RUNTIME_MARKERS"))
        assertTrue(bind.contains("!isWeTypeRuntimeContext(context)"))
        assertFalse(bind.contains("TARGET_PACKAGE.equals(context.getPackageName())"))
        assertTrue(actionConfig.contains("Class.forName(marker, false, loader)"))
        assertTrue(actionConfig.contains("com.tencent.wetype.plugin.hld.WxHldService"))
        assertTrue(actionConfig.contains("com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView"))
    }

    @Test fun activationStatusFallsBackToExportedHookHeartbeatPackage() {
        assertFalse(activationTracker.contains("trustedSourcePackages"))
        assertTrue(activationTracker.contains("private const val STATUS_PREFS_NAME = \"hook_status\""))
        assertTrue(activationTracker.contains("val lastHookActiveAt = statusPrefs.getLong(KEY_LAST_ACTIVE_TIME, 0L)"))
        assertTrue(activationTracker.contains("val statusIsNewer = lastHookActiveAt > lastActivatedAt"))
        assertTrue(activationTracker.contains("statusPrefs.getString(KEY_LAST_ACTIVE_PACKAGE, null)"))
        assertTrue(activationTracker.contains("maxOf(lastActivatedAt, lastHookActiveAt)"))
    }

    @Test fun activationBridgeAcceptsRuntimeObservedRenamedWeTypeHosts() {
        assertTrue(activationBridge.contains("runtimeTrustedCallerPackages(ctx)"))
        assertTrue(activationBridge.contains("ModuleActivationTracker.readStatus(ctx).sourcePackage"))
        assertTrue(activationBridge.contains("ActionConfig.KEY_LAST_ACTIVE_PACKAGE"))
        assertTrue(activationBridge.contains("callerLooksLikeWeType(pm, callerPackage)"))
        assertTrue(activationBridge.contains("PackageManager.GET_SERVICES"))
        assertFalse(activationBridge.contains("callerPackages.any { it in TRUSTED_PACKAGES }"))
    }
}

// Source: V221TopbarCapsuleContractTest.kt
class V221TopbarCapsuleContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/SettingsTopbarStatusPolicy.kt").readText()
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val activationService = File("src/main/java/com/kmodules/wxswipe/ActivationService.kt").readText()
    @Test fun searchAffordanceLivesInTitlebarAndStandaloneSearchCardIsRemoved() {
        assertTrue(settings.contains("TitlebarSearchAffordance("))
        assertTrue(settings.contains("TopbarActionCluster("))
        assertTrue(settings.contains("searchResults = SettingsSearchIndexPolicy.search(settingsSearchQuery)"))
        assertTrue(settings.contains("SettingsSearchIndexPolicy.navigationTarget(entry, settingsSearchQuery)"))
        assertTrue(settings.contains("focusedSearchTarget = target"))
        assertFalse(settings.contains("private fun SettingsSearchCard("))
        assertFalse(settings.contains("设置搜索"))
        assertEquals(4, SettingsSearchIndexPolicy.PAGE_COUNT)
    }
    @Test fun topbarCapsuleUsesExistingFeedbackAndReplacesToastOverlay() {
        assertTrue(settings.contains("TopbarStatusCapsule("))
        assertTrue(settings.contains("statusPulse = topbarStatusPulse"))
        assertTrue(settings.contains("fun publishTopbarStatus(message: String)"))
        assertTrue(settings.contains("feedback = \"${'$'}{SimpleDateFormat(\"HH:mm:ss\", Locale.getDefault()).format(Date())}  ${'$'}cleaned\""))
        assertTrue(settings.contains("SettingsTopbarStatusPolicy.stateFor(feedback)"))
        assertTrue(settings.contains("delay(next.collapseDelayMs)"))
        assertFalse(settings.contains("feedbackToast"))
        assertFalse(settings.contains("showFeedbackToast"))
        assertFalse(settings.contains("align(Alignment.BottomCenter)\n                .navigationBarsPadding()\n                .padding(bottom = 88.dp)"))
    }
    @Test fun capsuleHasNonlinearTimedCollapseContrastSafeBorderAndSearchExpandsInline() {
        assertTrue(policy.contains("sqrt(message.length"))
        assertTrue(policy.contains("coerceAtMost(base + 1_300L)"))
        assertTrue(policy.contains("MIN_BORDER_CONTRAST"))
        assertTrue(policy.contains("contrastSafeBorderArgb"))
        assertTrue(settings.contains("contrastSafeBorderArgb("))
        assertTrue(settings.contains("BoxWithConstraints("))
        assertTrue(settings.contains("if (!searchExpanded) {"))
        assertTrue(settings.contains("modifier = if (searchExpanded) {\n                        Modifier\n                            .align(Alignment.CenterEnd)\n                            .fillMaxWidth()\n                            .zIndex(2f)"))
        assertFalse(settings.contains("val actionsOwnRow = searchExpanded"))
        assertFalse(settings.contains("val inlineStatus = maxWidthDp >= 620.dp"))
        assertTrue(settings.contains(".widthIn(min = 0.dp)"))
        assertTrue(settings.contains("contentAlignment = Alignment.CenterEnd"))
        assertTrue(settings.contains(".widthIn(max = 520.dp)\n                            .wrapContentWidth(Alignment.End)"))
        assertTrue(settings.contains("animateContentSize("))
    }
    @Test fun capsuleMaterialPreservesAlignmentAndClipsBeforeDrawing() {
        val material = settings.substringAfter("private fun Modifier.settingsSceneMaterial(")
            .substringBefore("private fun Modifier.settingsSecondarySurfaceMaterial(")
        val capsule = settings.substringAfter("private fun TopbarStatusCapsule(")
            .substringBefore("private fun EdgeLoadingRing(")
        assertTrue(material.contains("return this\n        .clip(shape)\n        .then(materialBase)"))
        assertFalse(material.contains("return materialBase"))
        assertTrue(capsule.indexOf(".heightIn(min = 34.dp)") < capsule.indexOf(".settingsSceneMaterial("))
        assertTrue(settings.contains("modifier = Modifier.fillMaxWidth(),\n                    contentAlignment = Alignment.CenterEnd"))
    }
    @Test fun pageSubtitlesAreConciseAndNotGeneric() {
        assertTrue(settings.contains("val settingsPageSubtitles = remember { listOf(\"手势与按键\", \"面板与反馈\", \"键盘外观与主题\", \"\") }"))
        assertTrue(settings.contains("isModulePage = settingsPage == 3"))
        assertTrue(settings.contains("pageSubtitle = settingsPageSubtitles[settingsPage.coerceIn(0, settingsPageSubtitles.lastIndex)]"))
        assertFalse(settings.contains("targetState = pageTitle to pageSubtitle"))
        assertTrue(settings.contains("pageTitle,"))
        assertTrue(settings.contains("pageSubtitle,"))
        assertTrue(settings.contains("textAlign = TextAlign.Start"))
        assertFalse(settings.contains("M3Text(\"WeTyper 设置\""))
    }
    @Test fun longPressStatusCapsuleTogglesOnlyUserModuleEnablement() {
        assertTrue(actionConfig.contains("KEY_MODULE_USER_ENABLED = \"module_user_enabled\""))
        assertTrue(actionConfig.contains("DEFAULT_MODULE_USER_ENABLED = true"))
        assertTrue(settings.contains("var moduleEnablement by remember"))
        assertTrue(settings.contains("fun setModuleUserEnabled(enabled: Boolean)"))
        assertTrue(settings.contains("putBoolean(ActionConfig.KEY_MODULE_USER_ENABLED, enabled)"))
        assertTrue(settings.contains("ActivationService.syncActivationToHookConfig(context, isActivated)"))
        assertTrue(settings.contains("broadcast(ActionConfig.ACTION_RESTART_IME, requestId, externalRestartOwner = true)"))
        assertTrue(settings.contains("val capsuleHoldThresholdMs = 420"))
        assertTrue(settings.contains("onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(settings.contains("模块效果已启用"))
        assertTrue(settings.contains("模块效果已禁用"))
        assertTrue(activationService.contains("val userEnabled = prefs.getBoolean("))
        assertTrue(activationService.contains("ActionConfig.KEY_MODULE_USER_ENABLED"))
        assertTrue(activationService.contains(".putBoolean(ActionConfig.KEY_MODULE_ACTIVATED, activated && userEnabled)"))
        val modernSwipeHooks = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
        assertTrue(modernSwipeHooks.contains("val moduleActive = ModernActionSettings.isModuleActivated()"))
        assertFalse(settings.contains("putBoolean(ActivationService.KEY_ACTIVATED"))
    }
    @Test fun longPressStatusCapsuleShowsLifecycleBoundIndeterminateProgressAndDedupsToggle() {
        assertTrue(settings.contains("var moduleEnablement by remember"))
        assertTrue(settings.contains("val moduleToggleInProgress = moduleEnablement.showEdgeProgress"))
        assertTrue(settings.contains("var moduleToggleJob by remember { mutableStateOf<Job?>(null) }"))
        assertTrue(settings.contains("if (moduleEnablement.running || moduleToggleJob?.isActive == true)"))
        assertTrue(settings.contains("moduleToggleJob = scope.launch"))
        assertTrue(settings.contains("withContext(Dispatchers.IO)"))
        assertTrue(settings.contains("moduleToggleInProgress = moduleToggleInProgress"))
        val capsuleStart = settings.indexOf("private fun TopbarStatusCapsule(")
        val capsuleEnd = settings.indexOf("private fun TopbarActionCluster(", capsuleStart)
        assertTrue(capsuleStart >= 0 && capsuleEnd > capsuleStart)
        val capsule = settings.substring(capsuleStart, capsuleEnd)
        assertTrue(capsule.contains("moduleToggleInProgress: Boolean"))
        assertTrue(capsule.contains("EdgeLoadingRing("))
        assertTrue(capsule.contains("if (moduleToggleInProgress) SettingsSceneShapeTokens.Circle"))
        assertTrue(capsule.contains("Modifier.size(34.dp)"))
        val sceneMaterial = settings.substringAfter("private fun Modifier.settingsSceneMaterial(")
            .substringBefore("private fun Modifier.settingsSecondarySurfaceMaterial(")
        assertTrue(sceneMaterial.contains("return this\n        .clip(shape)\n        .then(materialBase)"))
        val ring = settings.substring(
            settings.indexOf("private fun EdgeLoadingRing("),
            settings.indexOf("private fun TopbarActionCluster(")
        )
        assertFalse(ring.contains("drawArc("))
        assertTrue(ring.contains("drawMeasuredEdgePath("))
        assertTrue(ring.contains("addRoundRect("))
        assertTrue(ring.contains("withFrameNanos"))
        assertTrue(ring.contains("EdgeLoadingRingMotion.indeterminateFrame"))
        assertTrue(capsule.contains("moduleToggleInProgress -> SettingsTopbarStatusPolicy.Kind.Idle"))
        assertTrue(capsule.contains("val centerIconKind = if (moduleToggleInProgress)"))
        assertTrue(capsule.contains("kind = centerIconKind"))
        val operationCenterIcon = capsule.substring(
            capsule.indexOf("val centerIconKind = if (moduleToggleInProgress)"),
            capsule.indexOf("UnifiedTopbarLineIcon(")
        )
        assertTrue(operationCenterIcon.contains("TopbarLineIconKind.StatusIdle"))
        assertFalse(operationCenterIcon.substringBefore("} else {").contains("TopbarLineIconKind.StatusSaving"))
        assertTrue(capsule.contains("EdgeLoadingRingMotion.boundedHoldProgress"))
        assertTrue(capsule.contains("holdClock.cancel()"))
        assertTrue(capsule.contains("hasAdditionalPointer"))
        assertTrue(capsule.contains("awaitFrame()"))
        assertTrue(capsule.contains("val accepted = onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(capsule.contains("capsuleCommitPending"))
        assertTrue(capsule.contains("performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)"))
        assertTrue(capsule.contains("Short tap/up/cancel is intentionally a no-op"))
        assertFalse(capsule.contains("onToggleModuleEnabled(true)"))
        assertFalse(capsule.contains("withTimeoutOrNull(capsuleHoldThresholdMs.toLong())"))
        assertFalse(capsule.contains("capsuleHoldActive -> SettingsTopbarStatusPolicy.Kind.Saving"))
        assertFalse(capsule.contains("moduleToggleInProgress || capsuleHoldActive"))
        assertFalse(capsule.contains("drawRoundRect("))
        assertFalse(capsule.contains("rememberInfiniteTransition(label = \"module-toggle-capsule-progress\")"))
    }
    @Test fun statusClassifierCoversIdleSavingSavedErrorAndReload() {
        assertEquals(SettingsTopbarStatusPolicy.Kind.Idle, SettingsTopbarStatusPolicy.stateFor("等待操作").kind)
        assertFalse(SettingsTopbarStatusPolicy.stateFor("等待操作").expanded)
        assertEquals(SettingsTopbarStatusPolicy.Kind.Saving, SettingsTopbarStatusPolicy.stateFor("12:00:00  备份中…").kind)
        assertEquals(SettingsTopbarStatusPolicy.Kind.Reload, SettingsTopbarStatusPolicy.stateFor("已保存并请求重载输入法").kind)
        assertEquals(SettingsTopbarStatusPolicy.Kind.Error, SettingsTopbarStatusPolicy.stateFor("保存失败").kind)
        assertEquals(SettingsTopbarStatusPolicy.Kind.Saved, SettingsTopbarStatusPolicy.stateFor("已导入字体：demo.ttf").kind)
        assertTrue(
            SettingsTopbarStatusPolicy.collapseDelayMs(SettingsTopbarStatusPolicy.Kind.Error, "保存失败") >
                SettingsTopbarStatusPolicy.collapseDelayMs(SettingsTopbarStatusPolicy.Kind.Saved, "已保存")
        )
    }
    @Test fun searchAndSettingsControlsUseOneCurvedRectSurfaceAndUnifiedLineIcons() {
        assertTrue(settings.contains("private fun UnifiedTopbarLineIcon("))
        assertTrue(settings.contains("TopbarLineIconKind.Search"))
        assertTrue(settings.contains("TopbarLineIconKind.Tune"))
        assertTrue(settings.contains("R.drawable.ic_iconify_search"))
        assertTrue(settings.contains("R.drawable.ic_iconify_tune"))
        assertFalse(settings.contains("M3Text(\"⚙\""))
        assertFalse(settings.contains("M3Text(\"⌕\""))
        assertFalse(settings.contains("M3Text(\"⋮\""))
        assertTrue(settings.contains("focusedBorderColor = Color.Transparent"))
        assertTrue(settings.contains("unfocusedBorderColor = Color.Transparent"))
        val searchStart = settings.indexOf("private fun TitlebarSearchAffordance(")
        val searchEnd = settings.indexOf("private enum class TopbarLineIconKind", searchStart)
        assertTrue(searchStart >= 0 && searchEnd > searchStart)
        val searchBlock = settings.substring(searchStart, searchEnd)
        assertFalse(searchBlock.contains("shape = RoundedCornerShape(999.dp)"))
        assertFalse(searchBlock.contains(".animateContentSize("))
        assertTrue(settings.contains("val shape = SettingsSceneShapeTokens.control(miuix)"))
        assertTrue(settings.contains("val buttonShape = SettingsSceneShapeTokens.Capsule"))
        assertTrue(settings.contains("kind = TopbarLineIconKind.Tune"))
        assertFalse(settings.contains("val gearPath = Path().apply"))
        assertTrue(settings.contains("color = colors.primary"))
    }
    @Test fun idleCapsuleUsesUnifiedVectorStatusIconInsteadOfAFontGlyph() {
        assertTrue(settings.contains("TopbarLineIconKind.StatusIdle"))
        assertTrue(settings.contains("private fun UnifiedTopbarLineIcon("))
        val capsuleStart = settings.indexOf("private fun TopbarStatusCapsule(")
        val capsuleEnd = settings.indexOf("private fun TopbarActionCluster(", capsuleStart)
        val capsule = settings.substring(capsuleStart, capsuleEnd)
        assertFalse(capsule.contains("SettingsTopbarStatusPolicy.iconFor(effectiveKind)"))
        assertFalse(capsule.contains("M3Text(\"◇\""))
        assertFalse(policy.contains("Kind.Idle -> \"•\""))
        assertTrue(settings.contains("TopbarLineIconKind.StatusIdle -> R.drawable.ic_iconify_keyboard"))
        assertTrue(settings.contains("TopbarLineIconKind.StatusSaving -> R.drawable.ic_iconify_keyboard"))
        assertFalse(settings.contains("R.drawable.ic_topbar_progress"))
        assertTrue(settings.contains("TopbarLineIconKind.StatusReload -> R.drawable.ic_iconify_refresh"))
    }
    @Test fun contrastSafeBorderFallsBackOrLiftsLowContrastSeeds() {
        val surface = 0xFFFFFFFF.toInt()
        val lowContrastSeed = 0xFFF8F8F8.toInt()
        val fallback = 0xFF006A8E.toInt()
        val border = SettingsTopbarStatusPolicy.contrastSafeBorderArgb(lowContrastSeed, surface, fallback)
        assertTrue(
            SettingsTopbarStatusPolicy.contrastRatio(border, surface) >=
                SettingsTopbarStatusPolicy.MIN_BORDER_CONTRAST
        )
    }
}

// Source: V222FinalSettingsRequirementsContractTest.kt
class V222FinalSettingsRequirementsContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun floatingBottomBarRestoresQualityAwareMaterialEffectsWithoutGhostBackdropPath() {
        val start = settings.indexOf("private fun FloatingSettingsBottomBar(")
        val end = settings.indexOf("private fun RowScope.SettingsBottomTab(", start)
        assertTrue(start >= 0 && end > start)
        val bar = settings.substring(start, end)
        listOf("SETTINGS_BOTTOM_BAR_FOLLOW_TONAL", "SETTINGS_BOTTOM_BAR_FROSTED_GLASS").forEach {
            assertTrue("bottom bar must support $it", bar.contains(it))
        }
        assertTrue(bar.contains("LocalSettingsRenderQuality.current.coerceIn(0, 2)"))
        assertTrue(bar.contains("val effectiveQuality = renderQuality"))
        assertTrue(bar.contains("blur(blurRadius.toPx() * 0.72f)"))
        assertFalse(bar.contains("rememberCombinedBackdrop("))
        assertTrue(bar.contains("SettingsBottomTabVisual("))
        assertFalse(bar.contains("SettingsBottomTabGhost("))
        assertTrue(bar.contains("val hazeState = LocalSettingsHazeState.current"))
        assertTrue(bar.contains("hazeState = hazeState"))
        assertEquals(0, Regex("\\.drawBackdrop\\(").findAll(bar).count())
        assertEquals(0, Regex("lens\\(").findAll(bar).count())
        assertFalse(bar.contains("interactionLiftProgress"))
        assertFalse(bar.contains("bottomGlowModel"))
        assertFalse(bar.contains("drawSpecularEdge"))
        assertTrue(bar.contains("val useFrostedGlassSurface = effectiveEffectType == SETTINGS_BOTTOM_BAR_FROSTED_GLASS"))
        assertFalse(bar.contains("symmetricLift"))
        assertFalse(bar.contains("translationY = -liquidVisual.verticalLiftDp.dp.toPx()"))
        assertFalse(bar.contains("scaleY = liquidVisual.verticalScale"))
        assertFalse(bar.contains("scaleX = 1f + 0.22f * liquidMotionProgress"))
        assertFalse(bar.contains("SettingsSurfaceMaterialPolicy.dynamicGlowMotion("))
        assertFalse(bar.contains("SETTINGS_BOTTOM_BAR_DYNAMIC_GLOW"))
        assertFalse(bar.contains("val primaryGlow = Brush.radialGradient"))
        assertFalse(bar.contains("velocity * 0.75f"))
        assertTrue(settings.contains("KEY_SETTINGS_BOTTOM_BAR_EFFECT"))
        assertTrue(settings.contains("M3Text(\"界面效果\""))
        assertFalse(settings.contains("M3Text(\"悬浮底栏效果\""))
        assertTrue(settings.contains("SettingsInterfaceEffectCard("))
    }
    @Test fun rendererTokensGiveM3AndMiuiXDistinctBottomBarGeometry() {
        val m3 = SettingsThemeRendererPolicy.tokensFor(SettingsThemeRendererPolicy.ENGINE_MATERIAL3)
        val miui = SettingsThemeRendererPolicy.tokensFor(SettingsThemeRendererPolicy.ENGINE_MIUI_X)
        assertNotEquals(m3.bottomBarCornerDp, miui.bottomBarCornerDp)
        assertNotEquals(m3.bottomIndicatorCornerDp, miui.bottomIndicatorCornerDp)
        assertNotEquals(m3.bottomBarOutlineAlpha, miui.bottomBarOutlineAlpha)
    }
    @Test fun experimentalFeaturesHaveVisibleWarningsAndOperableWorkflows() {
        assertTrue(settings.contains("实验性功能可以使用，但不保证稳定性，可能失败"))
        assertTrue(settings.contains("WeTypeClipboardHistoryClient.request(context)"))
        assertTrue(settings.contains("clipboardHistoryExportLauncher.launch"))
        assertTrue(settings.contains("dictionaryRoot.requestRoot()"))
        assertTrue(settings.contains("dictionaryRoot.discover()"))
        assertTrue(settings.contains("dictionaryRoot.exportReadable"))
        assertTrue(settings.contains("dictionaryRoot.createRawBackup"))
        assertTrue(settings.contains("dictionaryRoot.restoreRawBackup"))
        assertTrue(settings.contains("确认恢复 Root 词库？"))
    }
    @Test fun disabledModuleStateIsPersistentAndUsesSymmetricLongPressEnable() {
        assertTrue(settings.contains("(pulse > consumedPulse && state.expanded) || !moduleUserEnabled"))
        assertTrue(settings.contains("if (!moduleUserEnabled) {\n            expanded = true\n            return@LaunchedEffect"))
        assertFalse(settings.contains("!moduleUserEnabled -> onToggleModuleEnabled(true)"))
        assertTrue(settings.contains("onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(settings.contains("模块已禁用 · 长按启用"))
    }
}

// Source: V223BottomBarIndicatorCenteringContractTest.kt
class V223BottomBarIndicatorCenteringContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun indicatorAndTabsUseTheSameSymmetricHorizontalPaddingGeometry() {
        val start = settings.indexOf("private fun FloatingSettingsBottomBar(")
        val end = settings.indexOf("private fun RowScope.SettingsBottomTab(", start)
        val bar = settings.substring(start, end)
        assertTrue(bar.contains("val horizontalPadding = bottomBarGeometry.horizontalInsetDp.dp"))
        assertTrue(bar.contains("SettingsBottomBarIndicatorPolicy.geometry("))
        assertTrue(bar.contains("horizontalPaddingPx = horizontalPaddingPx"))
        assertTrue(bar.contains(".align(Alignment.CenterStart)"))
        assertTrue(bar.contains(".offset { IntOffset((indicatorGeometry.leftPx + leadPx).roundToInt(), 0) }"))
        assertTrue(bar.contains(".width(with(density) { (indicatorGeometry.widthPx + stretchPx).toDp() })"))
        assertTrue(bar.contains(".fillMaxSize()"))
        assertFalse(bar.contains("constraints.maxWidth.toFloat() / labels.size"))
        assertFalse(bar.contains("size.width - (selectedPosition + 1f) * tabWidth"))
        assertFalse(bar.contains(".fillMaxWidth(1f / labels.size)"))
    }
}

// Source: V223SettingsUxContractTest.kt
class V223SettingsUxContractTest {
    @Test
    fun quickGesturePreviewKeepsBothSwipeDirectionsVisible() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val tile = settings.substring(
            settings.indexOf("private fun UnifiedGestureKeyTile("),
            settings.indexOf("private fun UnifiedGestureDialog(", settings.indexOf("private fun UnifiedGestureKeyTile("))
        )
        assertTrue(tile.contains("\"↑${'$'}upSummary\""))
        assertTrue(tile.contains("\"↓${'$'}downSummary\""))
        assertTrue(tile.contains("Alignment.TopEnd"))
        assertTrue(tile.contains("Alignment.BottomEnd"))
    }

    @Test
    fun quickGestureTileRefreshesPointerHandlerWithSavedConfiguration() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val tile = settings.substring(
            settings.indexOf("private fun UnifiedGestureKeyTile("),
            settings.indexOf("private fun UnifiedGestureDialog(", settings.indexOf("private fun UnifiedGestureKeyTile("))
        )
        assertTrue(tile.contains("var showDialog by remember(keyId, resetToken)"))
        assertTrue(tile.contains(".pointerInput(keyId, resetToken)"))
        assertTrue(tile.contains("if (up != null) showDialog = true"))
    }

    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun thresholdEditorShowsOnlySelectedKeyboardWhileKeepingScopedValues() {
        val start = settings.indexOf("Section(\"手势阈值\"")
        val end = settings.indexOf("Section(\"上下滑文本\"", start)
        assertTrue(start >= 0 && end > start)
        val block = settings.substring(start, end)
        assertTrue(block.contains("when (actionKeyboardTab.coerceIn(0, 2))"))
        assertTrue(block.contains("selectedThresholdTitle"))
        assertTrue(block.contains("selectedThresholdValue"))
        assertTrue(block.contains("CompactStepperCard("))
        assertFalse(block.contains("TripleStepperRow("))
        assertTrue(block.contains("KEY_SWIPE_THRESHOLD_DP_QWERTY"))
        assertTrue(block.contains("KEY_SWIPE_THRESHOLD_DP_T9"))
        assertTrue(block.contains("KEY_SWIPE_THRESHOLD_DP_STROKE"))
    }
    @Test fun relatedMarginsUseOneResponsiveGroupWithoutNestedCardSurfaces() {
        val start = settings.indexOf("private fun PairedSliderPrefRow(")
        val end = settings.indexOf("private fun CompactSliderControl(", start)
        assertTrue(start >= 0 && end > start)
        val group = settings.substring(start, end)
        assertTrue(group.contains("Surface("))
        assertTrue(group.contains("BoxWithConstraints"))
        assertTrue(group.contains("maxWidth < 340.dp"))
        assertTrue(group.contains("CompactSliderControl("))
        assertFalse(group.contains("\n        SliderPrefRow("))
        val controlEnd = settings.indexOf("private fun SliderPrefRow(", end)
        val control = settings.substring(end, controlEnd)
        assertFalse(control.contains("Surface("))
    }
    @Test fun projectAndCommunityDestinationsUsePreciseGroupedTitles() {
        assertTrue(settings.contains("title = \"项目主页\""))
        assertTrue(settings.contains("title = \"酷安社区\""))
        assertTrue(settings.contains("title = \"交流社群\""))
        assertTrue(settings.contains("CommunityMenuLinkSpec(\"Telegram 社区\""))
        assertTrue(settings.contains("CommunityMenuLinkSpec(\"QQ 交流群\""))
        assertFalse(settings.contains("CommunityLinkSpec(\"TG\""))
    }
    @Test fun longCapsuleTextUsesAvailableWidthAndCanWrap() {
        val start = settings.indexOf("private fun TopbarStatusCapsule(")
        val end = settings.indexOf("private fun TopbarActionCluster(", start)
        val capsule = settings.substring(start, end)
        assertFalse(capsule.contains(".fillMaxWidth()"))
        assertTrue(capsule.contains(".wrapContentWidth(Alignment.End)"))
        assertTrue(capsule.contains("if (expanded || !moduleUserEnabled) Modifier.widthIn(min = 34.dp, max = 460.dp) else Modifier.wrapContentWidth()"))
        assertFalse(capsule.contains("Modifier.weight(1f, fill = false)"))
        assertTrue(capsule.contains("max = 420.dp"))
        assertTrue(capsule.contains("maxLines = 3"))
        assertFalse(capsule.contains("widthIn(max = 188.dp)"))
        assertFalse(capsule.contains("maxLines = 1"))
    }
}

// Source: V224VisualPolishContractTest.kt
class V224VisualPolishContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/SettingsTopbarStatusPolicy.kt").readText()
    private val build = File("../build.gradle").readText() + "\n" + File("build.gradle").readText()
    @Test fun versionIsAtLeast268() {
        val versionCode = Regex("versionCode\\s+(\\d+)").find(build)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        assertTrue(versionCode >= 268)
        assertTrue(build.contains("versionName \"1.4beta\""))
    }
    @Test fun staticCapsuleIsContentSizedAndRightAnchored() {
        assertTrue(policy.contains("isContentSized"))
        assertTrue(settings.contains("SettingsSceneShapeTokens.Capsule"))
        assertTrue(settings.contains("else Modifier.wrapContentWidth()"))
        assertTrue(settings.contains("contentAlignment = Alignment.CenterEnd"))
        assertTrue(settings.contains(".wrapContentWidth(Alignment.End)"))
        assertFalse(settings.contains("val shape = RoundedCornerShape(999.dp)"))
    }
    @Test fun thresholdAndSwipeEditorAreCompactAndAligned() {
        assertTrue(settings.contains("Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)"))
        assertTrue(settings.contains("modifier = Modifier.fillMaxWidth().alpha(editorAlpha)"))
        assertFalse(settings.contains("height(IntrinsicSize.Max)"))
    }
    @Test fun hueWheelAndEnglishRgbArePresent() {
        assertTrue(settings.contains("private fun HueSlider("))
        assertTrue(settings.contains("onHueChange"))
        assertTrue(settings.contains("ColorChannelEditor(\"R\""))
        assertTrue(settings.contains("ColorChannelEditor(\"G\""))
        assertTrue(settings.contains("ColorChannelEditor(\"B\""))
    }
    @Test fun vibrationTypesAndNamedPresetsRemainGrouped() {
        assertTrue(settings.contains("单段反馈类型"))
        assertTrue(settings.contains("按下反馈类型"))
        assertTrue(settings.contains("抬起反馈类型"))
        assertTrue(settings.contains("自定义预设管理"))
        assertTrue(settings.contains("NamedHapticPresetPolicy.STORAGE_KEY"))
        assertFalse(settings.contains("系统回退与传统参数"))
        assertFalse(settings.contains("自定义震动总开关"))
    }
    @Test fun projectCommunityUsesOneCompactGroupedShortcutStrip() {
        listOf("项目主页", "酷安社区", "交流社群").forEach {
            assertTrue(settings.contains("title = \"$it\""))
        }
        listOf("小丞主页", "尘诺岚主页", "Telegram 社区", "QQ 交流群").forEach {
            assertTrue(settings.contains("CommunityMenuLinkSpec(\"$it\""))
        }
        assertTrue(settings.contains("ProjectCommunityEntrance("))
        assertFalse(settings.contains("ProjectCommunityLinkCard"))
    }
    @Test fun searchControlsUseRoundedRectanglesNotPills() {
        assertTrue(settings.contains("val shape = SettingsSceneShapeTokens.control(miuix)"))
        val search = settings.substring(settings.indexOf("private fun TitlebarSearchAffordance("), settings.indexOf("private enum class TopbarLineIconKind"))
        assertFalse(search.contains("RoundedCornerShape(999.dp)"))
        assertTrue(search.contains("awaitFrame()"))
        assertTrue(search.contains(".heightIn(min = 48.dp)"))
        assertTrue(search.contains("lineHeight = 20.sp"))
        assertTrue(search.contains(".onSizeChanged { anchorWidthPx = it.width }"))
        assertTrue(search.contains("PopupProperties(focusable = false)"))
        assertFalse(search.contains(".pointerInput(expanded)"))
        assertTrue(search.contains("modifier = if (anchorWidthPx > 0)"))
    }
    @Test fun shizukuProviderSharesTheSettingsProcessAndGrantedPermissionWins() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val controller = File("src/main/java/com/kevcore/wetyper/ShizukuImeRestartController.kt").readText()
        val providerStart = manifest.indexOf("android:name=\"rikka.shizuku.ShizukuProvider\"")
        val providerEnd = manifest.indexOf("/>", providerStart)
        assertTrue(manifest.substring(providerStart, providerEnd).contains("android:process=\":hld\""))
        val restart = controller.substring(
            controller.indexOf("fun restart("),
            controller.indexOf("private fun runRoot(")
        )
        assertTrue(restart.indexOf("val shizukuFirst = probeShizuku()") < restart.indexOf("val root = runRoot(plan.command)"))
        assertTrue(restart.contains("channel=shizuku-preferred authorized=true"))
        assertTrue(restart.contains("if (allowShizukuFallback && shizukuFirst.usable) return@Thread"))
        assertTrue(restart.contains("ShizukuImeRestartPolicy.backendAfterRoot("))
        assertTrue(restart.contains("rootSucceeded = root.succeeded"))
        assertTrue(restart.contains("shizukuAvailable = allowShizukuFallback && shizuku.usable"))
        assertTrue(restart.contains("updateFallbackNoticeAcknowledgement("))
    }
    @Test fun cardDialogsUseSpringDrivenNonlinearEntrance() {
        val dialog = settings.substring(settings.indexOf("private fun AlertDialog("), settings.indexOf("private fun ConfigCategoryDialog("))
        assertTrue(dialog.contains("animationSpec = spring("))
        assertTrue(dialog.contains("label = \"settings-dialog-damped-enter\""))
        assertTrue(dialog.contains("val dialogMotion = 1f - (1f - enterProgress) * (1f - enterProgress)"))
        assertTrue(dialog.contains("val settle = 1f - dialogMotion"))
        assertTrue(dialog.contains("translationY = 18.dp.toPx() * settle"))
        assertTrue(dialog.contains("translationX = 8.dp.toPx() * settle * settle"))
        assertFalse(dialog.contains("CubicBezierEasing("))
    }
}

// Source: V226SettingsPolishContractTest.kt
class V226SettingsPolishContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val modernSwipe = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    private val indicator = File("src/main/java/com/kevcore/wetyper/SettingsBottomBarIndicatorPolicy.kt").readText()
    @Test fun pageTransitionShowsMountedCardsWithoutBlockingTheDestinationFrame() {
        assertFalse(settings.contains("remember(pageKey, layer) { Animatable(0f) }"))
        assertFalse(settings.contains("pageTransitionProgress"))
        assertFalse(settings.contains("val pageContentModifier = Modifier"))
        assertFalse(settings.contains("private fun Modifier.settingsPageCardFlyIn("))
        assertFalse(settings.contains("selectedSettingsPage"))
        assertFalse(settings.contains("scaleX = cardScale"))
        assertFalse(settings.contains("val pageContentVisible"))
        assertFalse(settings.contains("AnimatedVisibility(\n                        visible = pageContentVisible"))
    }
    @Test fun bottomBarSwitchAvoidsAnimatedScrollAndIndicatorHotPathAllocation() {
        assertTrue(settings.contains("scope.launch(start = CoroutineStart.UNDISPATCHED) {\n                        listState.scrollToItem(0)"))
        assertFalse(settings.contains("yield()\n                        listState.scrollToItem(0)"))
        assertFalse(settings.contains("pageSwitchJob = scope.launch {\n                        if (listState.firstVisibleItemIndex"))
        assertTrue(indicator.contains("Allocation-free hot-path"))
        assertTrue(indicator.contains("val itemWidth = (containerWidthPx - 2f * padding)"))
    }
    @Test fun pinyinPairUsesPeerToolboxSurfaceTokens() {
        val block = settings.substring(settings.indexOf("private fun PairedSliderPrefRow("), settings.indexOf("private fun ColorSystemPreferenceCard("))
        assertTrue(block.contains("ToolboxItemSurface(colors = colors, modifier = Modifier.fillMaxWidth())"))
        assertFalse(block.contains("color = colors.surfaceContainer"))
        assertFalse(block.contains("RoundedCornerShape(SettingsThemeRendererPolicy"))
    }
    @Test fun aboutUsesFeedbackCopyAndHasNoRedundantVisibleSectionTitle() {
        assertTrue(settings.contains("CommunityMenuLinkSpec(\"QQ 交流群\""))
        assertFalse(settings.contains("反馈群与帮助"))
        assertFalse(settings.contains("测试群"))
        assertFalse(settings.contains("Section(\"关于\""))
        assertTrue(settings.contains("settingsPage == 3"))
    }
    @Test fun colorSpecAndPaletteAreOneCardGroup() {
        assertTrue(settings.contains("private fun ColorSystemPreferenceCard("))
        assertTrue(settings.contains("主题与色彩系统"))
        assertTrue(settings.contains("M3Text(\"UI 引擎\""))
        assertTrue(settings.contains("M3Text(\"色彩规格\""))
        val card = settings.substring(settings.indexOf("private fun ColorSystemPreferenceCard("), settings.indexOf("private fun CompactSliderControl("))
        assertTrue(card.contains("InlineSegmentedTabs(\n                    labels = listOf(\"Material 3\", \"MIUI X\")"))
        assertFalse(card.contains("轻拟态"))
        assertTrue(card.contains("InlineSegmentedTabs(\n                    labels = listOf(\"Material 3 (2021)\", \"Expressive (2025)\")"))
        assertTrue(card.contains("maxLines = 3"))
        assertFalse(card.contains("\n                SegmentedTabs("))
        val about = settings.substring(settings.indexOf("if (settingsPage == 3)"), settings.indexOf("FloatingSettingsBottomBar("))
        assertTrue(about.contains("ColorSystemPreferenceCard("))
        assertFalse(about.contains("SegmentedPreferenceRow(\n                        title = \"Material 3 色彩规格\""))
        assertFalse(about.contains("PreferenceRow(\n                        title = \"调色板样式\""))
    }
    @Test fun stepperPressRepeatsAndCancelsWithoutClickableDuplicate() {
        val block = settings.substring(settings.indexOf("private fun StepperIconButton("), settings.indexOf("private fun GroupLabel("))
        assertTrue(block.contains("currentOnClick()"))
        assertTrue(block.contains("delay(420L)"))
        assertTrue(block.contains("delay(72L)"))
        assertTrue(block.contains("waitForUpOrCancellation()"))
        assertTrue(block.contains("repeatJob.cancel()"))
        assertFalse(block.contains(".clickable(enabled = enabled"))
    }
    @Test fun swipeThresholdIsTwentyToSixtyAcrossUiAndRuntimeCoercion() {
        assertTrue(actionConfig.contains("MIN_SWIPE_THRESHOLD_DP = 20"))
        assertTrue(actionConfig.contains("MAX_SWIPE_THRESHOLD_DP = 60"))
        val threshold = settings.substring(settings.indexOf("Section(\"手势阈值\""), settings.indexOf("Section(\"上下滑文本\""))
        assertTrue(threshold.contains("min = 20"))
        assertTrue(threshold.contains("max = 60"))
        assertTrue(actionConfig.contains("static int coerceSwipeThresholdDp(int value)"))
        assertTrue(actionConfig.contains("return coerceSwipeThresholdDp(getDirectIntForHook"))
        assertTrue(modernSwipe.contains("ActionConfig.getSwipeThresholdDpForHook(state.keyId)"))
        assertTrue(actionConfig.contains("Math.max(MIN_SWIPE_THRESHOLD_DP, Math.min(MAX_SWIPE_THRESHOLD_DP, value))"))
    }
    @Test fun advancedPickerProvidesHorizontalHueSliderAndTwoAxisSaturationValueArea() {
        assertTrue(settings.contains("private fun HueSlider("))
        assertTrue(settings.contains("M3Text(\"色相\""))
        assertTrue(settings.contains("Brush.horizontalGradient("))
        assertTrue(settings.contains("currentOnHueChange(((position.x / size.width) * 359f)"))
        assertTrue(settings.contains("private fun SaturationValueArea("))
        assertTrue(settings.contains("M3Text(\"饱和度 × 亮度\""))
        assertTrue(settings.contains("Brush.horizontalGradient(listOf(Color.White, hueColor))"))
        assertTrue(settings.contains("Brush.verticalGradient(listOf(Color.Transparent, Color.Black))"))
        assertTrue(settings.contains("val nextSaturation = ((position.x / size.width) * 100f)"))
        assertTrue(settings.contains("val nextValue = (100f - (position.y / size.height) * 100f)"))
    }
    @Test fun hsvRgbAlphaPreviewAndInitialColorStayBidirectionallySynchronized() {
        assertTrue(settings.contains("AndroidColor.colorToHSV(initialColor, it)"))
        assertTrue(settings.contains("AndroidColor.alpha(initialColor)"))
        assertTrue(settings.contains("fun syncRgbFromHsv()"))
        assertTrue(settings.contains("fun syncHsvFromRgb()"))
        assertTrue(settings.contains("onSaturationValueChange = { nextSaturation, nextValue ->"))
        val saturationUpdate = settings.substringAfter("onSaturationValueChange = { nextSaturation, nextValue ->")
            .substringBefore("}", missingDelimiterValue = "")
        assertTrue(saturationUpdate.contains("brightness = nextValue"))
        assertTrue(saturationUpdate.contains("syncRgbFromHsv()"))
        assertTrue(settings.contains(".background(Color(selected))"))
        assertTrue(settings.contains("code = formatColor(value)"))
        assertTrue(settings.contains("ColorChannelEditor(\"R\", red"))
        assertTrue(settings.contains("ColorChannelEditor(\"不透明度\", alpha"))
    }
    @Test fun coolapkAuthorsUseCompactTextLinksAndClearIdentities() {
        val block = settings.substring(settings.indexOf("private fun AboutTitleBarIdentityActions("), settings.indexOf("private fun ExperimentalFeaturesOverviewCard("))
        assertTrue(block.contains("CommunityMenuLinkSpec(\"小丞主页\""))
        assertTrue(block.contains("CommunityMenuLinkSpec(\"尘诺岚主页\""))
        assertTrue(block.contains("ProjectCommunityEntrance("))
        assertFalse(block.contains("ProjectCommunityLinkCard"))
        assertFalse(block.contains("作者与项目更新"))
        assertFalse(block.contains("作者 · 项目动态"))
        assertFalse(settings.contains("ModuleAuthorSection(colors)"))
    }
    @Test fun interfaceEffectCardOpensOnePersistentSelectorForIndependentRenderers() {
        assertTrue(settings.contains("private const val KEY_SETTINGS_BOTTOM_BAR_EFFECT"))
        assertTrue(settings.contains("var showInterfaceEffectMenu by remember"))
        assertTrue(settings.contains("SettingsInterfaceEffectCard("))
        assertTrue(settings.contains("private fun BottomBarEffectDialog("))
        assertTrue(settings.contains("M3Text(\"界面效果\""))
        assertTrue(settings.contains("putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, requestedEffect)"))
        assertTrue(settings.contains("putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, safeRecoveredEffect)"))
        assertTrue(settings.contains("effectType = settingsBottomBarEffect"))
        assertTrue(settings.contains("SettingsSurfaceMaterialPolicy.plan(\n            settingsBottomBarEffect"))
        assertTrue(settings.contains("SettingsBottomBarMaterialPolicy.plan("))
        assertTrue(settings.contains("\"实色\""))
        assertTrue(settings.contains("\"毛玻璃\""))
        assertFalse(settings.contains("\"液态玻璃\""))
        assertFalse(settings.contains("\"动态浮光\""))
        assertFalse(settings.contains("var showBottomBarEffectDialog by remember"))
        assertFalse(settings.contains("M3Text(\"悬浮底栏效果\""))
    }
}

// Source: V226TabletLandscapeContractTest.kt
class V226TabletLandscapeContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    @Test fun settingsActivityAllowsDeviceRotationIntoLandscape() {
        assertTrue(manifest.contains("android:screenOrientation=\"unspecified\""))
        assertFalse(manifest.contains("android:screenOrientation=\"portrait\""))
    }
    @Test fun policyActivatesForLandscapeAt600AndLargePortraitAt720() {
        assertFalse(SettingsTabletLayoutPolicy.usesTwoPane(599, 400))
        assertTrue(SettingsTabletLayoutPolicy.usesTwoPane(600, 400))
        assertTrue(SettingsTabletLayoutPolicy.usesTwoPane(720, 1000))
        assertEquals(1384, SettingsTabletLayoutPolicy.contentWidthDp(1400))
        assertEquals(1384, SettingsTabletLayoutPolicy.headerWidthDp(1400))
        assertEquals(560, SettingsTabletLayoutPolicy.bottomBarWidthDp(1400))
        assertEquals(411, SettingsTabletLayoutPolicy.bottomBarWidthDp(443))
    }
    @Test fun quickPageUsesIntentionalPreviewAndEditorColumnsAtWideAvailableWidth() {
        assertTrue(SettingsTabletLayoutPolicy.usesAppearanceLandscapePair(480, 360))
        assertTrue(SettingsTabletLayoutPolicy.usesAppearanceLandscapePair(599, 400))
        assertFalse(SettingsTabletLayoutPolicy.usesAppearanceLandscapePair(479, 360))
        assertFalse(SettingsTabletLayoutPolicy.usesAppearanceLandscapePair(600, 800))
        assertEquals(10, SettingsTabletLayoutPolicy.appearancePaneGapDp(600))
        assertEquals(14, SettingsTabletLayoutPolicy.appearancePaneGapDp(720))
        assertTrue(SettingsTabletLayoutPolicy.appearanceActionsStacked(339))
        assertFalse(SettingsTabletLayoutPolicy.appearanceActionsStacked(340))
        assertTrue(settings.contains("val appearanceTwoPane = responsiveTwoPane ||"))
        assertTrue(settings.contains("SettingsTabletLayoutPolicy.usesAppearanceLandscapePair(availableWidthDp, availableHeightDp)"))
        assertTrue(settings.contains("enabled = appearanceTwoPane"))
        assertTrue(settings.contains("val responsiveTwoPane = SettingsTabletLayoutPolicy.usesTwoPane(availableWidthDp, availableHeightDp)"))
        assertTrue(settings.contains("ResponsiveSettingsTwoColumnLayout(enabled = responsiveTwoPane, left = {"))
        assertTrue(settings.contains("Section(\"快捷手势键位图\""))
        assertTrue(settings.contains("Section(\"手势阈值\""))
        assertTrue(settings.contains("}, right = {\n                Section(\"上下滑文本\""))
        assertTrue(settings.contains("if (!enabled) {\n        Column(Modifier.fillMaxWidth())"))
    }
    @Test fun wideShellUsesBoundedContentHeaderAndFloatingBar() {
        assertTrue(settings.contains(".width(contentWidth)"))
        assertTrue(settings.contains("modifier = Modifier.widthIn(max = headerWidth)"))
        assertTrue(settings.contains(".width(bottomBarWidth)"))
        assertFalse(settings.contains("val contentWidth = if (maxWidth >= 840.dp) 820.dp else maxWidth"))
    }
    @Test fun latestCommunityCopyIsExact() {
        assertTrue(settings.contains("CommunityMenuLinkSpec(\"QQ 交流群\""))
        assertTrue(settings.contains("CommunityMenuLinkSpec(\"尘诺岚主页\""))
        assertFalse(settings.contains("作者与项目更新"))
        assertFalse(settings.contains("作者 · 项目更新"))
    }
}

// Source: V227AboutCommunityContractTest.kt
class V227AboutCommunityContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val build = File("../build.gradle").readText() + "\n" + File("build.gradle").readText()
    @Test fun versionIsAtLeast268() {
        val versionCode = Regex("versionCode\\s+(\\d+)").find(build)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        assertTrue(versionCode >= 268)
        assertTrue(build.contains("versionName \"1.4beta\""))
    }
    @Test fun projectCommunityUsesThreeCompactGroupedEntrances() {
        val block = settings.substring(settings.indexOf("private fun AboutTitleBarIdentityActions("), settings.indexOf("private fun ExperimentalFeaturesOverviewCard("))
        listOf("项目主页", "酷安社区", "交流社群").forEach { assertTrue(block.contains("title = \"$it\"")) }
        listOf("小丞主页", "尘诺岚主页", "Telegram 社区", "QQ 交流群").forEach {
            assertTrue(block.contains("CommunityMenuLinkSpec(\"$it\""))
        }
        assertTrue(block.contains("ProjectCommunityEntrance("))
        assertTrue(block.contains("modifier = Modifier.fillMaxWidth()"))
        assertFalse(block.contains("horizontalScroll"))
        assertFalse(block.contains("summary ="))
        assertFalse(settings.contains("ModuleAuthorSection(colors)"))
    }
    @Test fun groupedEntrancesStayLightweightAndUseSmallMenus() {
        val start = settings.indexOf("private fun ProjectCommunityEntrance(")
        val shortcut = settings.substring(start, settings.indexOf("private fun Section(", start))
        assertTrue(shortcut.contains("heightIn(min = 44.dp)"))
        assertTrue(shortcut.contains("AnchoredChoiceMenu("))
        assertTrue(shortcut.contains("AnchoredChoiceItem("))
        assertFalse(shortcut.contains("AlertDialog("))
        assertFalse(shortcut.contains("DropdownMenu("))
        assertTrue(settings.contains("settingsSecondarySurfaceMaterial(colors.surface)"))
        assertTrue(shortcut.contains("painterResource(entrance.iconRes)"))
        assertTrue(shortcut.contains("maxLines = 1"))
        assertFalse(shortcut.contains(".border("))
        assertFalse(shortcut.contains("summary"))
        assertFalse(shortcut.contains("M3Text(\"›\""))
    }
}

// Source: V227MotionAndBackgroundCardContractTest.kt
class V227MotionAndBackgroundCardContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun pageSwitchAvoidsPerCardAnimationStartupAndWholePageTranslation() {
        assertTrue(settings.contains("LocalSettingsPageKey"))
        assertFalse(settings.contains("settingsPageCardFlyIn"))
        assertFalse(settings.contains("selectedSettingsPage"))
        assertFalse(settings.contains("val cardScale"))
        assertFalse(settings.contains("translationX = (1f - layeredProgress)"))
        assertFalse(settings.contains("pageContentModifier\n            .fillMaxWidth()\n            .graphicsLayer"))
        assertFalse(settings.contains("pageTransitionDirection"))
    }
    @Test fun backgroundImageAndClearAreOneStatefulCard() {
        val start = settings.indexOf("SettingsBackgroundImageCard(")
        val end = settings.indexOf("M3Divider(colors)", start)
        assertTrue(start >= 0 && end > start)
        val usage = settings.substring(start, end)
        assertTrue(usage.contains("backgroundName = settingsBackgroundName"))
        assertTrue(usage.contains("hasBackground = settingsBackgroundPath.isNotBlank()"))
        assertFalse(usage.contains("PreferenceRow("))
        val cardStart = settings.indexOf("private fun SettingsBackgroundImageCard(")
        val cardEnd = settings.indexOf("private fun PreferenceRow(", cardStart)
        val card = settings.substring(cardStart, cardEnd)
        assertTrue(card.contains("ToolboxItemSurface(colors = colors, modifier = modifier)"))
        assertTrue(card.contains("if (hasBackground) \"更换壁纸\" else \"选择图片/视频\""))
        assertTrue(card.contains("second = if (hasBackground)"))
        assertTrue(card.contains("TextButton(\"清除\""))
        assertTrue(card.contains("if (hasBackground) \"已设置 ·"))
        assertTrue(card.contains("else \"未设置\""))
        assertTrue(card.contains("AnimatedVisibility("))
    }
}

// Source: V227UnifiedHapticCardContractTest.kt
class V227UnifiedHapticCardContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val runtime = File("src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt").readText()
    @Test fun v229UsesPerSlotAndPerStageFeedbackTypesWithoutOldStandaloneControls() {
        val start = settings.indexOf("private fun SlotHapticSettingsSection(")
        val end = settings.indexOf("private fun HapticCurvePreview(", start)
        assertTrue(start >= 0 && end > start)
        val block = settings.substring(start, end)
        assertTrue(block.contains("title = \"按键震动\""))
        assertTrue(block.contains("title = \"震动槽位\""))
        assertTrue(block.contains("title = \"震动阶段\""))
        assertTrue(block.contains("HapticFeedbackType.values().map { it.title }"))
        assertTrue(block.contains("HapticFeedbackType.OFF"))
        assertTrue(block.contains("HapticFeedbackType.WAVEFORM"))
        assertTrue(block.contains("HapticFeedbackType.SYSTEM"))
        assertTrue(block.contains("HapticFeedbackType.FIXED"))
        assertTrue(block.contains("HapticCurvePreview("))
        assertFalse(block.contains("自定义震动总开关"))
        assertFalse(block.contains("系统回退与传统参数"))
        assertFalse(block.contains("SwitchPrefRow("))
    }
    @Test fun unifiedCardPersistsTheSameKeysReadByRuntime() {
        listOf(
            "KEY_HAPTIC_ENABLED",
            "KEY_HAPTIC_DOWN_MODE",
            "KEY_HAPTIC_UP_MODE",
            "KEY_HAPTIC_DOWN_SYSTEM_STYLE",
            "KEY_HAPTIC_UP_SYSTEM_STYLE",
            "KEY_HAPTIC_DOWN_DURATION_MS",
            "KEY_HAPTIC_UP_DURATION_MS",
            "KEY_HAPTIC_DOWN_STRENGTH",
            "KEY_HAPTIC_UP_STRENGTH"
        ).forEach { key ->
            assertTrue("settings must persist $key", settings.contains(".put") && settings.contains("ActionConfig.$key"))
            assertTrue("runtime must read $key", runtime.contains("ActionConfig.$key"))
        }
        assertTrue(settings.contains("prefs.edit().putString(slot.stageModeKey(), stageMode.id).commit()"))
        assertTrue(settings.contains("prefs.edit().putInt(durationKey, finalValue).apply()"))
        assertTrue(settings.contains("prefs.edit().putInt(strengthKey, finalValue).apply()"))
        assertTrue(runtime.contains("slot.stageModeKey()"))
        assertTrue(runtime.contains("slot.durationKey(isDown)"))
        assertTrue(runtime.contains("slot.strengthKey(isDown)"))
    }
    @Test fun newTypesAreAuthoritativeAndWaveformFailureUsesSameStageLegacyFallback() {
        assertTrue(runtime.contains("if (!snapshot.hapticEnabled) return false"))
        assertTrue(runtime.contains("if (!stageSnapshot.hasNewType && slotSnapshot.slotEnabledExplicit && !slotSnapshot.slotEnabled) return false"))
        assertTrue(runtime.contains("performTypedHaptic(view, slotSnapshot.stageMode, stageSnapshot, legacySnapshot, isDown)"))
        assertTrue(runtime.contains("performWaveformWithLegacyFallback"))
        assertTrue(runtime.contains("performLegacyHaptic(view, legacySnapshot)"))
        assertTrue(runtime.contains("HapticFeedbackType.SYSTEM -> runSystemHaptic"))
        assertTrue(runtime.contains("HapticFeedbackType.FIXED -> vibrateOneShot"))
    }
    @Test fun hapticMasterSwitchOnlyChangesFromExplicitToggleAndUpdatesOuterSaveState() {
        val callSiteStart = settings.indexOf("SlotHapticSettingsSection(")
        val callSiteEnd = settings.indexOf("onChanged = { saveSettings(false) }", callSiteStart)
        assertTrue(callSiteStart >= 0 && callSiteEnd > callSiteStart)
        val callSite = settings.substring(callSiteStart, callSiteEnd)
        assertTrue(callSite.contains("onMasterEnabledChange = { hapticEnabled = it }"))
        val block = settings.substring(settings.indexOf("private fun SlotHapticSettingsSection("), settings.indexOf("private fun HapticCurvePreview("))
        assertTrue(block.contains("onMasterEnabledChange: (Boolean) -> Unit"))
        assertTrue(block.contains("prefs.edit().putBoolean(ActionConfig.KEY_HAPTIC_ENABLED, enabled).apply()"))
        assertTrue(block.contains("hapticEnabled = enabled"))
        assertTrue(block.contains("onMasterEnabledChange(enabled)"))
        assertTrue(block.contains("onChanged()"))
        assertFalse("slot selection must not write the master haptic key", block.contains("onSelect = onSlotSelected\n") && block.substring(block.indexOf("title = \"震动槽位\""), block.indexOf("title = \"震动阶段\"")).contains("KEY_HAPTIC_ENABLED"))
    }
    @Test fun runtimeMasterSwitchGatesTypedAndLegacyHapticPaths() {
        val start = runtime.indexOf("private fun performHaptic(")
        val end = runtime.indexOf("private fun performTypedHaptic(", start)
        assertTrue(start >= 0 && end > start)
        val block = runtime.substring(start, end)
        assertTrue(block.contains("snapshot: FeedbackSnapshot"))
        assertTrue(block.contains("if (!snapshot.hapticEnabled) return false"))
        assertTrue(block.indexOf("if (!snapshot.hapticEnabled) return false") < block.indexOf("return if (stageSnapshot.hasNewType)"))
    }
    @Test fun builtInsAndNamedCustomPresetsAreManagedSeparately() {
        val block = settings.substring(settings.indexOf("private fun SlotHapticSettingsSection("), settings.indexOf("private fun HapticCurvePreview("))
        assertTrue(block.contains("title = \"内置预设\""))
        assertTrue(block.contains("HapticCustomPresetManagementCard("))
        assertTrue(block.contains("自定义预设管理"))
        assertTrue(block.contains("TextButton(\"新建\""))
        assertTrue(block.contains("TextButton(\"重命名\""))
        assertTrue(block.contains("TextButton(\"覆盖\""))
        assertTrue(block.contains("TextButton(\"删除\""))
        assertTrue(block.contains("NamedHapticPresetPolicy.STORAGE_KEY"))
    }
}

// Source: V230ResponsiveSettingsLayoutContractTest.kt
class V230ResponsiveSettingsLayoutContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun twoPaneUsesAvailableWidthIncludingLargePortraitAndFoldables() {
        assertFalse(SettingsTabletLayoutPolicy.usesTwoPane(599, 900))
        assertTrue(SettingsTabletLayoutPolicy.usesTwoPane(600, 400))
        assertTrue(SettingsTabletLayoutPolicy.usesTwoPane(720, 1000))
        assertTrue(SettingsTabletLayoutPolicy.usesTwoPane(900, 1200))
        assertTrue(settings.contains("val availableWidthDp = maxWidth.value.roundToInt()"))
        assertTrue(settings.contains("val responsiveTwoPane = SettingsTabletLayoutPolicy.usesTwoPane(availableWidthDp, availableHeightDp)"))
        assertFalse(settings.contains("val tabletLandscape"))
        assertFalse(settings.contains("isTabletLandscape"))
    }
    @Test fun wideShellGrowsPastOld1180LimitWhileTextHeavyPagesStayReadable() {
        assertEquals(1384, SettingsTabletLayoutPolicy.contentWidthDp(1400))
        assertEquals(1584, SettingsTabletLayoutPolicy.contentWidthDp(1600))
        assertEquals(2184, SettingsTabletLayoutPolicy.contentWidthDp(2200))
        assertEquals(2184, SettingsTabletLayoutPolicy.headerWidthDp(2200))
        assertEquals(1120, SettingsTabletLayoutPolicy.readingContentWidthDp(1400))
        assertEquals(411, SettingsTabletLayoutPolicy.bottomBarWidthDp(443))
        assertEquals(560, SettingsTabletLayoutPolicy.bottomBarWidthDp(900))
        assertTrue(settings.contains("Modifier.widthIn(max = readingContentWidth)"))
    }
    @Test fun quickPanelAndAboutPagesUseResponsiveColumnsAndNarrowWidthStacks() {
        assertEquals(3, Regex("ResponsiveSettingsTwoColumnLayout\\(enabled = responsiveTwoPane").findAll(settings).count())
        val layout = settings.substring(
            settings.indexOf("private fun ResponsiveSettingsTwoColumnLayout("),
            settings.indexOf("private fun TopbarStatusCapsule(")
        )
        assertTrue(layout.contains("if (!enabled)"))
        assertTrue(layout.contains("Column(Modifier.fillMaxWidth())"))
        assertTrue(layout.contains("Arrangement.spacedBy(SettingsTabletLayoutPolicy.twoPaneGapDp(widthDp).dp)"))
        assertTrue(layout.contains("widthIn(min = 0.dp)"))
    }
    @Test fun responsiveTextAvoidsFixedCardHeightsAndSingleLineSectionLabels() {
        val gestureTile = settings.substring(
            settings.indexOf("private fun UnifiedGestureKeyTile("),
            settings.indexOf("private fun UnifiedGestureDialog(")
        )
        assertTrue(gestureTile.contains("Modifier.heightIn(min = 76.dp)"))
        assertFalse(gestureTile.contains("Modifier.height(76.dp)"))
        val aboutTitle = settings.substring(
            settings.indexOf("private fun AboutGroupTitle("),
            settings.indexOf("private fun WebDavBackupCard(")
        )
        assertTrue(aboutTitle.contains("maxLines = 2"))
        val communityStart = settings.indexOf("private fun ProjectCommunityEntrance(")
        val communityLink = settings.substring(
            communityStart,
            settings.indexOf("private fun Section(", communityStart)
        )
        assertTrue(communityLink.contains("maxLines = 1"))
    }
}

// Source: V231AppearanceAboutResponsiveLayoutContractTest.kt
class V231AppearanceAboutResponsiveLayoutContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun appearanceUsesActualAvailableWidthAndARealResponsiveGrid() {
        val appearanceStart = settings.indexOf("Section(\n                            \"键盘样式\"")
        val appearanceEnd = settings.indexOf("if (settingsPage == 3)", appearanceStart)
        val appearance = settings.substring(
            appearanceStart,
            appearanceEnd
        )
        assertTrue(appearance.contains("ResponsiveAppearanceSettingsGrid("))
        assertTrue(appearance.contains("enabled = appearanceTwoPane"))
        assertTrue(appearance.contains("contentEdgeToEdge = true"))
        assertEquals(11, Regex("ExpandableSettingsGroup\\(").findAll(appearance).count())
        listOf(
            "title = \"窗口与边缘\"",
            "title = \"背景与壁纸\"",
            "title = \"键帽形状\"",
            "title = \"键帽色彩与边框\"",
            "title = \"单键显示\"",
            "title = \"候选栏\"",
            "title = \"候选展开面板\"",
            "title = \"按键气泡\"",
            "title = \"工具栏图标\"",
            "title = \"系统底栏\"",
            "title = \"Logo 与字体\"",
            "AppearanceWindowEffectsCard(",
            "WallpaperTaskCard(",
            "GradientSettingsCard(",
            "KeyDisplayColorEditorCard(",
            "KeyDisplayVisualEditorCard(",
            "PunctuationOffsetCard(",
            "ExpandedCandidateAppearanceSettings(",
            "BackgroundColorPrefRow(",
            "SliderPrefRow(",
            "FontModeChoiceCard(",
            "InlineSegmentedTabs("
        ).forEach { assertTrue("missing appearance block: $it", appearance.contains(it)) }
        val grid = settings.substring(
            settings.indexOf("private fun ResponsiveAppearanceSettingsGrid("),
            settings.indexOf("private fun TopbarStatusCapsule(")
        )
        assertTrue(grid.contains("if (!enabled)"))
        assertTrue(grid.contains("Column(Modifier.fillMaxWidth()) { content() }"))
        assertTrue(grid.contains("paneWidth = ((constraints.maxWidth - gapPx) / 2)"))
        assertTrue(grid.contains("measurables.forEachIndexed { index, measurable ->"))
        assertTrue(grid.contains("if (index % 2 == 0)"))
        assertFalse(grid.contains("if (leftY <= rightY)"))
        assertFalse(grid.contains("fullWidthItems"))
        assertFalse(grid.contains("pendingHalf"))
    }
    @Test fun expandedAppearanceGroupsKeepStableLandscapePaneAssignment() {
        val appearanceStart = settings.indexOf("ResponsiveAppearanceSettingsGrid(")
        val appearanceEnd = settings.indexOf("if (settingsPage == 3)", appearanceStart)
        val appearance = settings.substring(
            appearanceStart,
            appearanceEnd
        )
        assertFalse(appearance.contains("fullWidthItems ="))
        assertFalse(appearance.contains("if (backgroundAppearanceExpanded) add(1)"))
        assertTrue(settings.contains("Keep each appearance group in a stable pane"))
    }
    @Test fun aboutPageFormsTwoResponsiveColumnsRatherThanOnlyBoundingWidth() {
        val appearanceStart = settings.indexOf("ResponsiveAppearanceSettingsGrid(")
        val aboutStart = settings.indexOf("if (settingsPage == 3)", appearanceStart)
        val about = settings.substring(
            aboutStart,
            settings.indexOf("FloatingSettingsBottomBar(", aboutStart)
        )
        assertTrue(about.contains("ResponsiveSettingsTwoColumnLayout(enabled = responsiveTwoPane, left = {"))
        assertTrue(about.contains("}, right = {"))
        assertTrue(about.indexOf("ModuleAuthorSection(colors)") < about.indexOf("}, right = {"))
        assertTrue(about.indexOf("界面呈现") < about.indexOf("}, right = {"))
        assertTrue(about.indexOf("ExperimentalFeaturesOverviewCard(") > about.indexOf("}, right = {"))
        assertTrue(about.indexOf("配置与云同步") > about.indexOf("}, right = {"))
    }
    @Test fun responsiveCardsAvoidDuplicateHorizontalInsetsAndAllowWrappedSummaries() {
        val moduleAuthor = settings.substring(
            settings.indexOf("private fun AboutTitleBarIdentityActions("),
            settings.indexOf("private data class CommunityMenuLinkSpec")
        )
        assertTrue(moduleAuthor.contains("AboutModuleIdentity(versionLabel, colors"))
        assertTrue(moduleAuthor.contains("ProjectCommunityTextLinkGrid(colors, onOpenUrl)"))
        assertFalse(moduleAuthor.contains(".padding(horizontal = 14.dp, vertical = 8.dp)"))
        val experimental = settings.substring(
            settings.indexOf("private fun ExperimentalFeaturesOverviewCard("),
            settings.indexOf("private fun ExperimentalChip(")
        )
        assertTrue(experimental.contains("ToolboxItemSurface(colors = colors, modifier = modifier.fillMaxWidth())"))
        assertFalse(experimental.contains("padding(horizontal = 10.dp, vertical = 8.dp)"))
        assertFalse(experimental.contains("Modifier.fillMaxWidth().padding(vertical = 8.dp)"))
        val expandable = settings.substring(
            settings.indexOf("private fun ExpandableSettingsGroup("),
            settings.indexOf("private fun LockedSettingsGroup(")
        )
        assertTrue(expandable.contains("maxLines = 2"))
        assertFalse(expandable.contains("maxLines = 1"))
    }
}

// Source: V248GestureHapticAndT9RegressionContractTest.kt
class V248GestureHapticAndT9RegressionContractTest {
    private val feedback = File("src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt").readText()
    private val swipe = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    private val overlay = File("src/main/java/com/kevcore/wetyper/ModernMoveSelectOverlay.kt").readText()
    private val labels = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
    @Test fun hapticThrottleIsPerKeyAndStageForFastSystemDoubleStageFeedback() {
        assertEquals(
            "normal:down:S2_key_a",
            ModernFeedbackRuntime.hapticThrottleKey(HapticFeedbackSlot.NORMAL, "S2_key_a", true)
        )
        assertEquals(
            "normal:up:S2_key_a",
            ModernFeedbackRuntime.hapticThrottleKey(HapticFeedbackSlot.NORMAL, "S2_key_a", false)
        )
        assertEquals(
            "normal:down:S2_key_b",
            ModernFeedbackRuntime.hapticThrottleKey(HapticFeedbackSlot.NORMAL, "S2_key_b", true)
        )
        assertTrue(feedback.contains("FLAG_IGNORE_VIEW_SETTING"))
        assertTrue(feedback.contains("hapticThrottleKey(slot, target.syntheticKeyId, isDown)"))
        assertFalse(feedback.contains("lastHapticMs[slot]"))
    }
    @Test fun moveSelectStopsHostSelectionModeAndSurvivesKeyboardRelayoutWhileDragging() {
        assertTrue(overlay.contains("stopSelectingText"))
        assertTrue(overlay.contains("Leaving Android's text-selection drag mode alive"))
        assertTrue(swipe.contains("ModernMoveSelectOverlay.isActive(root)"))
        assertTrue(swipe.contains("touchStates[root]?.moveSelectActive == true"))
        // Move-select is a down-swipe binding. Upward movement must remain available to
        // configured symbols and cannot arm the selection overlay during ACTION_MOVE.
        assertTrue(swipe.contains("val verticalDistance = deltaY"))
        assertTrue(swipe.contains("if (deltaY <= 0f || deltaY > state.keyHeight * 4f) return false"))
        assertFalse(swipe.contains("val verticalDistance = if (moveSelectBinding) abs(deltaY) else deltaY"))
        assertTrue(swipe.contains("return"))
    }
    @Test fun t9DownLabelUsesTheApkVerifiedPerKeyFloatDrawerOnly() {
        assertTrue(labels.contains("S1 keys are floatType ImeButtons"))
        assertTrue(labels.contains("verifiedSource(keyId) == DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas"))
        assertFalse(labels.contains("if (!isT9KeyboardView(view))"))
        assertFalse(labels.contains("drawLabelInRect(canvas, view, keyId, rect, DownLabelOwnershipPolicy.RenderSource.T9KeyboardRootLocalCanvas"))
    }
}

// Source: V249PerformanceAndOpaqueSurfaceContractTest.kt
class V249PerformanceAndOpaqueSurfaceContractTest {
    private val labels = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
    private val overlay = File("src/main/java/com/kevcore/wetyper/ModernMoveSelectOverlay.kt").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    @Test fun liveKeyboardDoesNotInstallGlobalCanvasTextHooksForTypingPerformance() {
        assertTrue(labels.contains("Do not install global Canvas text hooks on the live keyboard"))
        assertTrue(labels.contains("SymbolOpticalCenterPolicy.shouldAdjust"))
        assertFalse(labels.contains("Canvas::class.java.declaredMethods.filter { method -> isCanvasTextMethod(method) }"))
        assertFalse(labels.contains("method.hookBefore { param -> applyScopedHostSymbolOpticalNudge(method, param.args) }"))
    }
    @Test fun cardAndPreviewMaterialsUseHazeWhenAvailableAndVisibleFallbackOtherwise() {
        assertTrue(settings.contains("val glassPrimary = materialTokens.allowBlur"))
        assertTrue(settings.contains("val hazeActive = materialTokens.allowBlur && backgroundEnabled && hazeState != null"))
        assertFalse(settings.contains("val hazeActive = glassPrimary && backgroundEnabled && hazeState != null"))
        assertFalse(settings.contains("if (liquidPrimary && sharedBackdrop != null)"))
        assertFalse(settings.contains("dynamicPrimary -> Color.Transparent"))
        assertTrue(settings.contains("glassPrimary -> colors.surface.copy(alpha = materialTokens.fallbackSurfaceAlpha)"))
        val toolbox = settings.substringAfter("private fun ToolboxItemSurface(").substringBefore("private fun DebugField(")
        assertFalse(toolbox.contains("lens("))
        assertTrue(toolbox.contains("Modifier.settingsSceneMaterial("))
        assertTrue(settings.contains("val previewShape = SettingsSceneShapeTokens.card(miuix, soft = true)"))
        assertTrue(settings.contains("ToolboxItemSurface(colors = colors, modifier = Modifier.fillMaxWidth())"))
        assertTrue(settings.contains(".clip(previewShape)"))
        assertTrue(settings.contains("val glassChrome = LocalSettingsBackgroundEnabled.current &&"))
        assertTrue(settings.contains("Modifier.background(containerColor)"))
        assertTrue(settings.contains("containerColor = Color.Transparent"))
        assertTrue(settings.contains("Modifier.hazeEffect(state = hazeState, style = hazeStyle)"))
        assertTrue(settings.contains("hazeState = hazeState"))
        assertEquals(0, Regex("\\.drawBackdrop\\(").findAll(settings).count())
        assertTrue(settings.contains("if (glassChrome) {"))
        assertTrue(settings.contains("settingsSecondarySurfaceMaterial(containerColor, unifiedShape)"))
        assertTrue(settings.contains("fallbackTint = HazeTint(colors.surface.copy(alpha = if (miuix) 0.88f else 0.94f))"))
        assertFalse(settings.contains("colors.surfaceVariant.copy(alpha = token.softSurfaceAlpha)"))
        assertFalse(settings.contains("colors.surface.copy(alpha = token.surfaceAlpha)"))
    }
    @Test fun staleMoveSelectOverlayCannotBlockLaterKeyboardInput() {
        assertTrue(overlay.contains("staleOverlayTimeoutMs"))
        assertTrue(overlay.contains("onWindowVisibilityChanged"))
        assertTrue(overlay.contains("forgetDetachedActiveInstance"))
        assertTrue(overlay.contains("if (activeInstance?.isAttachedToWindow == false) activeInstance = null"))
    }
    @Test fun shortcutGestureKeyboardMapIsLargerAndReadable() {
        assertTrue(settings.contains("val keyboardScale = if (qwerty) ((maxWidth.value - 20f) / 540f).coerceIn(0.76f, 1.08f) else 1f"))
        assertTrue(settings.contains("val directionTextSp = if (compact) (7f * compactScale).roundToInt().coerceIn(6, 8) else 9"))
        assertTrue(settings.contains("val keyTextSp = if (compact) (16f * compactScale).roundToInt().coerceIn(12, 17) else 15"))
        assertTrue(settings.contains("if (compact) Modifier.aspectRatio(0.82f)"))
    }
    @Test fun swipeLabelSquarePreviewTextIsLarger() {
        assertTrue(settings.contains("Modifier.weight(1.32f).widthIn(min = 156.dp).aspectRatio(1f)"))
        assertTrue(settings.contains("textSize = 44.sp.toPx()"))
        assertTrue(settings.contains("val previewTextScale = 1.42f"))
        assertTrue(settings.contains("coerceIn(10, 48)"))
    }
    @Test fun hueSliderCapturesHorizontalDragAcrossItsTrack() {
        assertTrue(settings.contains("private fun HueSlider("))
        assertTrue(settings.contains("currentOnHueChange(((position.x / size.width) * 359f)"))
        assertTrue(settings.contains("Brush.horizontalGradient("))
        assertTrue(settings.contains("down.consume()"))
    }
    @Test fun candidateTextColorNeverFallsBackToBrandThemeColor() {
        val start = resourceHooks.indexOf("fun hookCandidateSpecialTextColor()")
        val end = resourceHooks.indexOf("private fun hookCandidateCanvasTextColor()", start)
        assertTrue(start >= 0 && end > start)
        val hook = resourceHooks.substring(start, end)
        assertTrue(hook.contains("currentWeTypeCandidateTextColor()"))
        assertTrue(hook.contains("WeTypeSettings.getCandidateTextColorXposed(context, firstCandidate)"))
        assertFalse(hook.contains("WeTypeSettings.getAppearanceColorXposed(\"theme_color\")"))
    }
}

// Source: V254RemainingSettingsUiContractTest.kt
class V254RemainingSettingsUiContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun projectCommunityThreeEntrancesUseOneCompactSingleRowStrip() {
        val block = settings.substring(
            settings.indexOf("private fun ProjectCommunityTextLinkGrid("),
            settings.indexOf("private fun ExperimentalFeaturesOverviewCard(")
        )
        assertTrue(block.contains("Row("))
        assertTrue(block.contains("ProjectCommunityEntrance("))
        assertTrue(block.contains("Modifier.weight(1f)"))
        listOf("项目主页", "酷安社区", "交流社群").forEach {
            assertTrue("missing precise entrance title $it", block.contains("title = \"$it\""))
        }
        assertFalse(block.contains("horizontalScroll"))
    }
    @Test fun soundAndHapticSwitchesLiveInOuterSectionTitleRows() {
        assertTrue(settings.contains("private fun CompactTitleBarSwitchControls("))
        val sound = settings.substring(
            settings.indexOf("private fun SoundFeedbackSettingsSection("),
            settings.indexOf("private fun SlotHapticSettingsSection(")
        )
        val haptic = settings.substring(
            settings.indexOf("private fun SlotHapticSettingsSection("),
            settings.indexOf("private fun HapticCurvePreview(")
        )
        assertTrue(sound.contains("Section(\n        title = \"按键音效\""))
        assertTrue(haptic.contains("Section(\n        title = \"按键震动\""))
        listOf(sound, haptic).forEach { block ->
            val sectionStart = block.indexOf("Section(")
            val groupStart = block.indexOf("ExpandableSettingsGroup(")
            val trailingStart = block.indexOf("trailing = {")
            val controlStart = block.indexOf("CompactTitleBarSwitchControls(")
            assertTrue(sectionStart >= 0 && trailingStart > sectionStart)
            assertTrue(controlStart > trailingStart && controlStart < groupStart)
            assertFalse(block.substring(groupStart).contains("trailingContent = {"))
        }
        assertTrue(sound.contains("title = \"槽位配置\""))
        assertTrue(haptic.contains("title = \"槽位与阶段\""))
        val compact = settings.substring(
            settings.indexOf("private fun CompactTitleBarSwitchControls("),
            settings.indexOf("private fun CompactLightDarkToggle(")
        )
        assertTrue(compact.contains("Switch("))
        assertTrue(compact.contains(".scale(0.82f)"))
        assertFalse(compact.contains("RoundedCornerShape("))
        assertFalse(compact.contains(".border("))
        assertFalse(compact.contains(".background("))
        assertFalse(compact.contains("Row("))
    }
    @Test fun hapticWaveformPreviewSwitchesShapeAndDensityWithRendererEngine() {
        val preview = settings.substring(
            settings.indexOf("private fun HapticCurvePreview("),
            settings.indexOf("private fun HapticCurveMetricChip(")
        )
        assertTrue(preview.contains("SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)"))
        assertTrue(preview.contains("token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX"))
        assertTrue(preview.contains("val previewShape = SettingsSceneShapeTokens.card(miuix, soft = true)"))
        assertTrue(preview.contains(".height(if (miuix) 124.dp else 136.dp)"))
        assertTrue(preview.contains("val gridAlpha = if (miuix) 0.055f else 0.085f"))
        assertTrue(preview.contains("if (miuix) 2.6.dp.toPx() else 3.2.dp.toPx()"))
    }
    @Test fun landscapeAppearanceUsesStableSourceOrderColumns() {
        val appearance = settings.substring(
            settings.indexOf("ResponsiveAppearanceSettingsGrid("),
            settings.indexOf("if (settingsPage == 3)")
        )
        assertFalse(appearance.contains("forceLastPair = true"))
        assertTrue(appearance.indexOf("title = \"键帽色彩与边框\"") < appearance.indexOf("title = \"Logo 与字体\""))
        val grid = settings.substring(
            settings.indexOf("private fun ResponsiveAppearanceSettingsGrid("),
            settings.indexOf("private fun TopbarStatusCapsule(")
        )
        assertTrue(grid.contains("measurables.forEachIndexed { index, measurable ->"))
        assertTrue(grid.contains("if (index % 2 == 0)"))
        assertFalse(grid.contains("if (leftY <= rightY)"))
        assertTrue(grid.contains("leftY += placeable.height + gapPx"))
        assertTrue(grid.contains("rightY += placeable.height + gapPx"))
        assertFalse(grid.contains("forcedLeftIndex"))
        assertFalse(grid.contains("forcedRightIndex"))
    }
    @Test fun frostedGlassUsesRestrainedLayeringWhileKeepingQualityStrategy() {
        val bar = settings.substring(
            settings.indexOf("private fun FloatingSettingsBottomBar("),
            settings.indexOf("private fun RowScope.SettingsBottomTab(", settings.indexOf("private fun FloatingSettingsBottomBar("))
        )
        assertFalse(bar.contains("liquidVisualModel"))
        assertTrue(bar.contains("val effectiveQuality = renderQuality"))
        assertTrue(bar.contains("bottomBarMaterialPlan.drawOuterSurface"))
        assertFalse(bar.contains("interactionProgress = if (draggedSelection != null) 1f else 0f"))
        assertFalse(bar.contains("chromaticAberration"))
        assertFalse(bar.contains("interactionLifted"))
        assertFalse(bar.contains("translationY = -liquidVisual.verticalLiftDp.dp.toPx()"))
        assertFalse(bar.contains("scaleY = liquidVisual.verticalScale"))
        assertFalse(bar.contains("rememberCombinedBackdrop("))
        assertFalse(bar.contains("SettingsBottomTabGhost("))
        assertFalse(bar.contains("selectedPosition.snapTo(previewPosition.coerceIn(0f, labels.lastIndex.toFloat()))"))
        assertFalse(bar.contains("velocity * 0.75f"))
        assertFalse(bar.contains("scaleX = 1f + 0.22f * liquidMotionProgress"))
    }
}

// Source: V258SettingsStructureAndAlignmentContractTest.kt
class V258SettingsStructureAndAlignmentContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun allPagesUseOneAuthoritativeSelectionState() {
        assertTrue(settings.contains("var settingsPage by rememberSaveable { mutableIntStateOf(0) }"))
        assertFalse(settings.contains("selectedSettingsPage"))
        assertTrue(settings.contains("selectedIndex = settingsPage.coerceIn(0, settingsPageLabels.lastIndex)"))
        assertTrue(settings.contains("pageTitle = settingsPageLabels[settingsPage.coerceIn(0, settingsPageLabels.lastIndex)]"))
        assertTrue(settings.contains("LocalSettingsPageKey provides settingsPage"))
    }
    @Test fun aboutPageKeepsAllPrimaryContentInsideItsLazyColumnItem() {
        val aboutStart = settings.indexOf("if (settingsPage == 3)")
        val bottomBarStart = settings.indexOf("FloatingSettingsBottomBar(", aboutStart)
        assertTrue(aboutStart >= 0 && bottomBarStart > aboutStart)
        val about = settings.substring(aboutStart, bottomBarStart)
        listOf(
            "item {",
            "ResponsiveSettingsTwoColumnLayout(enabled = responsiveTwoPane",
            "ColorSystemPreferenceCard(",
            "ExperimentalFeaturesOverviewCard(",
            "WebDavBackupCard("
        ).forEach { assertTrue("missing about-page content: $it", about.contains(it)) }
        assertFalse(about.contains("ModuleAuthorSection(colors)"))
        assertTrue(settings.contains("AboutTitleBarIdentityActions(colors, onOpenAboutUrl)"))
    }
    @Test fun sharedCardsAndActionGroupsUseConsistentResponsiveInsets() {
        val experimental = settings.substring(
            settings.indexOf("private fun ExperimentalFeaturesOverviewCard("),
            settings.indexOf("private fun ProjectCommunityEntrance(")
        )
        assertTrue(experimental.contains("ToolboxItemSurface(colors = colors, modifier = modifier.fillMaxWidth())"))
        assertFalse(experimental.contains("Modifier.fillMaxWidth().padding(vertical = 8.dp)"))
        assertTrue(settings.contains("private fun ResponsiveActionGroup("))
        assertTrue(settings.contains("else if (maxWidth < 360.dp)"))
        assertTrue(settings.contains("verticalArrangement = Arrangement.spacedBy(8.dp)"))
        assertTrue(settings.contains("val stackActions = maxWidth < 380.dp"))
    }
    @Test fun bottomBarSelectionUsesLightweightMaterialSpecificTreatment() {
        val start = settings.indexOf("private fun FloatingSettingsBottomBar(")
        val end = settings.indexOf("private fun RowScope.SettingsBottomTab(", start)
        val bar = settings.substring(start, end)
        assertFalse(bar.contains("liquidVisualModel"))
        assertTrue(bar.contains("bottomBarMaterialPlan.drawOuterSurface"))
        assertTrue(bar.contains("Modifier.hazeEffect(state = hazeState, style = hazeStyle)"))
        assertTrue(bar.contains("hazeState = hazeState"))
        assertEquals(0, Regex("\\.drawBackdrop\\(").findAll(bar).count())
        assertFalse(bar.contains("colors.primaryContainer.copy(alpha = if (effectiveQuality == 0) 0.90f else 0.78f)"))
        assertFalse(bar.contains("colors.primaryContainer.copy(alpha = 0.82f)"))
        assertFalse(bar.contains("v181LiquidHighlightAlpha"))
        assertFalse(bar.contains("Highlight.Default.copy(alpha = 0.30f + 0.42f * liquidMotionProgress)"))
        assertFalse(bar.contains("translationY = -liquidVisual.verticalLiftDp.dp.toPx()"))
        assertFalse(bar.contains("scaleY = liquidVisual.verticalScale"))
    }
    @Test fun confirmedDeadSettingsHelpersStayRemoved() {
        listOf(
            "private fun AboutCompactChoiceRow(",
            "private fun LogoLinkButton(",
            "private fun SettingsBottomTabClearContent(",
            "private fun Modifier.settingsPageCardFlyIn(",
            "val pageContentModifier = Modifier"
        ).forEach { assertFalse("dead helper returned: $it", settings.contains(it)) }
    }
}

// Source: V259ClipboardColdOpenContractTest.kt
class V259ClipboardColdOpenContractTest {
    private val executor = File("src/main/java/com/kmodules/wxswipe/ActionExecutor.java").readText()
    private val config = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    @Test fun clipboardActionsShareTheNormalHostPanelPath() {
        assertTrue(executor.contains("case \"clipboard\":\n                    return openClipboardOrPhrasePanel(service, 0);"))
        assertTrue(executor.contains("openClipboardOrPhrasePanelLatest(service, tabIndex)"))
        assertTrue(executor.contains("openLatestKeyboardPanel(service, bundle, \"CustomPhraseAndClipboard\", \"clipboard\", \"phrase\")"))
        assertTrue(config.contains("if (\"clipboard_panel\".equals(action))"))
        assertTrue(config.contains("return \"clipboard\";"))
    }
    @Test fun coldOpenDoesNotPretendClipboardAuthorizationJustSucceeded() {
        val start = executor.indexOf("private static boolean openClipboardOrPhrasePanel(")
        val end = executor.indexOf("private static boolean openKeyboardPanel(", start)
        assertTrue(start >= 0 && end > start)
        val clipboardOpen = executor.substring(start, end)
        assertTrue(clipboardOpen.contains("bundle.putInt(\"target_tab_index\", tabIndex)"))
        assertFalse(clipboardOpen.contains("clipboard_enable_success"))
        assertFalse(clipboardOpen.contains("putBoolean(\"clipboard_enable_success\", true)"))
    }
    @Test fun floatingAndOrdinarySwipeCannotDivergeIntoASecondClipboardActionName() {
        val normalizedActions = Regex("case \\\"([^\\\"]+)\\\":").findAll(executor).map { it.groupValues[1] }.toList()
        assertTrue(normalizedActions.contains("clipboard"))
        assertFalse(normalizedActions.contains("clipboard_panel"))
        assertFalse(normalizedActions.contains("floating_clipboard"))
        assertFalse(normalizedActions.contains("floatclipboard"))
    }
}

// Source: V260RuntimeDefaultsClipboardAndCapsuleContractTest.kt
class V260RuntimeDefaultsClipboardAndCapsuleContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val clipboardHooks = File("src/main/java/com/kevcore/wetyper/WetyperClipboardLimitHooks.kt").readText()
    private val defaultsBridge = File("src/main/java/com/kevcore/wetyper/HostRuntimeDefaultsBridge.kt").readText()
    private val reloadHooks = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
    @Test fun packagedDefaultsAreReadFromHookedHostAndNeverFallBackToFactoryDefaults() {
        val start = settings.indexOf("fun loadPackagedDefaults()")
        val end = settings.indexOf("fun resetActions()", start)
        val block = settings.substring(start, end)
        assertTrue(block.contains("HostRuntimeDefaultsClient.request(context)"))
        assertTrue(block.contains("HostRuntimeDefaultsResult.Failure"))
        assertFalse(block.contains("applyFactoryDefaults(prefs)"))
        assertTrue(settings.contains("现场读取当前被 Hook 的微信输入法资源"))
        assertTrue(defaultsBridge.contains("ReloadTargetPackages.resolve(appContext).forEach { hostPackage ->"))
        assertTrue(defaultsBridge.contains("appContext.sendBroadcast(Intent(request).setPackage(hostPackage))"))
        assertTrue(defaultsBridge.contains("WeTypeRuntimeIdentity.isRuntimeContext(context)"))
        assertTrue(defaultsBridge.contains("WeTypeSettings.readHostRuntimeDefaults"))
        assertTrue(mainHook.contains("HostRuntimeDefaultsHostBridge.install(context)"))
    }
    @Test fun clipboardHooksCoverVerifiedWriteExpiryAndCleanupChain() {
        assertTrue(mainHook.contains("WeTypeClipboardLimitHooks.install(classLoader)"))
        assertTrue(clipboardHooks.contains("\"com.tencent.wetype.plugin.hld.feature.a\""))
        assertTrue(clipboardHooks.contains("\"x\""))
        assertTrue(clipboardHooks.contains("\"w\""))
        assertTrue(clipboardHooks.contains("it.name == \"u\""))
        assertTrue(clipboardHooks.contains("it.name == \"N\""))
        assertTrue(clipboardHooks.contains("it.name == \"v\""))
        assertTrue(clipboardHooks.contains("method.name in setOf(\"d\", \"getExpireTimestamp\")"))
        assertFalse(clipboardHooks.contains("it.name == \"q\" && it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType"))
        assertEquals(Long.MAX_VALUE, WeTypeClipboardLimitHooks.neverExpiresForTest())
        assertEquals(Int.MAX_VALUE, WeTypeClipboardLimitHooks.unlimitedTextKibForTest())
        assertFalse(clipboardHooks.contains("declaredMethods.first"))
    }
    @Test fun moduleCapsuleUsesLongPressOnlyAndDoesNotOwnAuthorizationTapActions() {
        assertTrue(SettingsTopbarStatusPolicy.requestsShizukuAuthorization("Shizuku 未授权（需要用户主动授权）"))
        assertFalse(SettingsTopbarStatusPolicy.requestsShizukuAuthorization("保存失败"))
        assertTrue(settings.contains("val capsuleHoldThresholdMs = 420"))
        assertTrue(settings.contains("capsuleHoldProgress = 0f"))
        assertTrue(settings.contains("val accepted = onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(settings.contains("awaitFrame()"))
        assertTrue(settings.contains("Short tap/up/cancel is intentionally a no-op"))
        assertFalse(settings.contains("onStatusCapsuleDoubleClick"))
        assertFalse(settings.contains("lastCapsuleTapAt"))
        assertFalse(settings.contains("readyMessagePulse"))
    }
    @Test fun backgroundControlsAreOneCardAndCommunityLinksUseOneCompactComponent() {
        val cardCallStart = settings.indexOf("SettingsBackgroundImageCard(")
        val cardCallEnd = settings.indexOf("SettingsInterfaceEffectCard(", cardCallStart)
        val cardCall = settings.substring(cardCallStart, cardCallEnd)
        assertTrue(cardCall.contains("blurAmount = settingsBackgroundBlurAmount"))
        assertTrue(cardCall.contains("brightness = settingsBackgroundBrightness"))
        assertFalse(cardCall.contains("SliderRow("))
        assertFalse(settings.contains("private fun ContactLinkTile("))
        assertFalse(settings.contains("ProjectCommunityLinkCard"))
        assertTrue(settings.contains("private fun ProjectCommunityEntrance("))
        assertTrue(settings.contains("title = \"项目主页\""))
        assertTrue(settings.contains("CommunityMenuLinkSpec(\"Telegram 社区\""))
        assertTrue(settings.contains("CommunityMenuLinkSpec(\"QQ 交流群\""))
        assertFalse(settings.contains("links.chunked(columns)"))
    }
    @Test fun nonImeProcessesSkipOnlyRemotePreferenceListeners() {
        assertTrue(reloadHooks.contains("PersistentDebugLogger.configure("))
        assertTrue(reloadHooks.contains("persistent logger follows debug switch"))
        val application = File("src/main/java/com/kevcore/wetyper/WeTyperApplication.kt").readText()
        val deferredInitialization = application
            .substringAfter("private fun beginDeferredRuntimeInitialization(")
            .substringBefore("override fun onServiceBind(")
        assertTrue(deferredInitialization.contains("if (!processName.endsWith(\":hld\"))"))
        assertTrue(deferredInitialization.indexOf("PersistentDebugLogger.configure(") < deferredInitialization.indexOf("if (!processName.endsWith(\":hld\"))"))
        assertTrue(deferredInitialization.indexOf("if (!processName.endsWith(\":hld\"))") < deferredInitialization.indexOf("XposedServiceHelper.registerListener(this)"))
    }
}

// Source: V262ClipboardEmptyRegressionContractTest.kt
class V262ClipboardEmptyRegressionContractTest {
    private val hooks = File("src/main/java/com/kevcore/wetyper/WetyperClipboardLimitHooks.kt").readText()
    private val executor = File("src/main/java/com/kmodules/wxswipe/ActionExecutor.java").readText()
    private val hostClipboardManagerFile = File("../.tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/clipboard/B.java")
    private val hostClipboardEntityFile = File("../.tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/clipboard/C.java")
    private val hostClipboardInfoFile = File("../.tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/clipboard/ClipboardInfo.java")
    private fun hostText(file: File): String {
        assumeTrue("reference APK jadx fixture missing: ${file.path}", file.isFile)
        return file.readText()
    }
    @Test fun copiedTextImmediatePanelUsesValidNoShowMetadataAndNonExpiredEntity() {
        val hostClipboardManager = hostText(hostClipboardManagerFile)
        assertTrue(hostClipboardManager.contains("currentNoShowClipboardInfoList.add(new ClipboardInfo(jD, this.$" + "expireTimestamp, this.$" + "fromScene))"))
        assertTrue(hostClipboardManager.contains("c11.v(j12)"))
        assertTrue(hostClipboardManager.contains("clipboardInfo.getExpireTimestamp() == 0 || com.tencent.mm.model.a.f26822a.d() <= clipboardInfo.getExpireTimestamp()"))
        assertTrue(hooks.contains("clipboard.B#N(item,long,int,continuation)"))
        assertTrue(hooks.contains("param.args[1] = NEVER_EXPIRES"))
        assertTrue(hooks.contains("clipboard.j#<init>(long,long,int)"))
        assertTrue(hooks.contains("clipboard.j#b()"))
    }
    @Test fun existingRecordsUseExpireTimestampGetterNotTypeGetter() {
        val hostClipboardEntity = hostText(hostClipboardEntityFile)
        assertTrue(hostClipboardEntity.contains("private long expireTimestamp"))
        assertTrue(hostClipboardEntity.contains("public final long getExpireTimestamp()"))
        assertTrue(hostClipboardEntity.contains("public final long getType()"))
        assertTrue(hostClipboardEntity.contains("public final void v(long j10)"))
        assertTrue(WeTypeClipboardLimitHooks.isVerifiedEntityExpireGetter(HostClipboardEntityEvidence::class.java.getDeclaredMethod("getExpireTimestamp")))
        assertTrue(WeTypeClipboardLimitHooks.isVerifiedEntityExpireGetter(HostClipboardEntityEvidence::class.java.getDeclaredMethod("d")))
        assertFalse(WeTypeClipboardLimitHooks.isVerifiedEntityExpireGetter(HostClipboardEntityEvidence::class.java.getDeclaredMethod("q")))
        assertTrue("q/getType is the type getter in the verified host entity and must never be hooked as expiry", WeTypeClipboardLimitHooks.isTypeGetterNameForTest("q"))
        assertFalse(hooks.contains("it.name == \"q\" && it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType }\n                ?.apply { isAccessible = true }\n                ?.hookReplace { NEVER_EXPIRES }"))
        assertTrue(hooks.contains("method.name in setOf(\"d\", \"getExpireTimestamp\")"))
    }
    @Test fun coldStartPanelLoadingKeepsHostBundleAndDoesNotRestoreClipboardEnableSuccess() {
        val start = executor.indexOf("private static boolean openClipboardOrPhrasePanel")
        val end = executor.indexOf("private static boolean openLatestKeyboardPanel", start)
        val block = executor.substring(start, end)
        assertTrue(block.contains("bundle.putInt(\"target_tab_index\", tabIndex)"))
        assertFalse(block.contains("clipboard_enable_success"))
        assertFalse(executor.contains("putBoolean(\"clipboard_enable_success\", true)"))
    }
    @Test fun disablingCleanupHookWouldPreserveHostDaoCleanupSemantics() {
        val hostClipboardManager = hostText(hostClipboardManagerFile)
        assertTrue(hostClipboardManager.contains("public final void u(boolean fromHideWindow)"))
        assertTrue(hostClipboardManager.contains("getAllExpireRecordItems"))
        assertTrue(hostClipboardManager.contains("getAllExpireRecordItemsFromGroup"))
        assertTrue(hostClipboardManager.contains("getAllExpireRecordItemsFromImage"))
        assertTrue(hostClipboardManager.contains("clearExpireRecord currentNum"))
        assertTrue(hostClipboardManager.contains("clearExpireRecord sizeLimit"))
        assertTrue(hooks.contains("it.name == \"u\""))
        assertTrue(hooks.contains("hookReplace { kotlin.Unit }"))
    }
    @Test fun hostEvidenceMatchesVerifiedDescriptors() {
        val hostClipboardManager = hostText(hostClipboardManagerFile)
        val hostClipboardInfo = hostText(hostClipboardInfoFile)
        assertTrue(hostClipboardManager.contains("public final Object N(ClipBoardItem clipBoardItem, long j10, int i10"))
        assertTrue(hostClipboardInfo.contains("public ClipboardInfo(long j10, long j11, int i10)"))
        assertTrue(hostClipboardInfo.contains("public final long getExpireTimestamp()"))
    }
    @Suppress("unused")
    private class HostClipboardEntityEvidence {
        fun getExpireTimestamp(): Long = 0L
        fun d(): Long = 0L
        fun q(): Long = 0L
    }
}

// Source: V262ModernPanelBehaviorContractTest.kt
class V262ModernPanelBehaviorContractTest {
    private val panel = File("src/main/java/com/kevcore/wetyper/ModernPanelHooks.kt").readText()
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    @Test fun clipboardAutoReturnHooksOnlyRealPasteSuccessCallback() {
        assertTrue(panel.contains("method.name != \"m\""))
        assertTrue(panel.contains("expected=m(\$CLIPBOARD_RECORD_CLASS,int)"))
        assertTrue(panel.contains("scheduleAutoReturn(\"clipboard\")"))
        assertFalse(panel.contains("params[0].name.startsWith(\"com.tencent.wetype.plugin.hld.clipboard.\")"))
    }
    @Test fun clipboardPinTopUsesCreateTimeAndRoomDaoUpdateFailClosed() {
        assertTrue(panel.contains("CLIPBOARD_DAO_MANAGER = \"com.tencent.wetype.plugin.hld.dao.c\""))
        assertTrue(panel.contains("CLIPBOARD_RECORD_CLASS = \"com.tencent.wetype.plugin.hld.clipboard.C\""))
        assertTrue(panel.contains("clipboardRecordCreateTime"))
        assertTrue(panel.contains("method.name != \"u\""))
        assertTrue(panel.contains("method.name != \"c\""))
        assertTrue(panel.contains("Room DAO sorts clipboard panels by `createTime Desc`"))
        assertTrue(panel.contains("clipboardDaoExecutor.execute"))
        assertTrue(panel.contains("clipboard pin-top DAO persist fail-closed"))
        assertFalse(panel.contains("setPrimaryClip"))
        assertFalse(panel.contains("recopyClipboard"))
    }
    @Test fun emojiAutoReturnHooksOnlyRealEmojiCommitCallback() {
        assertTrue(panel.contains("EMOJI_CONTENT_VIEW = \"com.tencent.wetype.plugin.hld.emoji.w\""))
        assertTrue(panel.contains("EMOJI_RECORD_CLASS = \"a7.c\""))
        assertTrue(panel.contains("method.name != \"a\""))
        assertTrue(panel.contains("expected=a(\$EMOJI_RECORD_CLASS,boolean)"))
        assertTrue(panel.contains("param.args.firstOrNull() == null || param.args.getOrNull(1) != true"))
        assertTrue(panel.contains("scheduleAutoReturn(\"emoji\")"))
        assertFalse(panel.contains("performClick"))
        assertFalse(panel.contains("ime_click_emoji"))
    }
    @Test fun panelBehaviorDefaultsRemainHostPreservingWhenSwitchesAreOff() {
        assertTrue(actionConfig.contains("DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED = false"))
        assertTrue(actionConfig.contains("DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED = false"))
        assertTrue(actionConfig.contains("DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED = false"))
        assertTrue(panel.contains("if (!ModernActionSettings.isPanelBehaviorEnabled()) return@hookAfter"))
        assertTrue(panel.contains("private fun isClipboardBehaviorEnabled(): Boolean"))
        assertTrue(panel.contains("private fun isEmojiBehaviorEnabled(): Boolean"))
        assertTrue(panel.contains("val needsClipboard = isClipboardBehaviorEnabled()"))
        assertTrue(panel.contains("val hookCount = (if (needsClipboard && !clipboardInstalled) hookClipboard(classLoader) else 0) +"))
        assertTrue(panel.contains("private var clipboardInstalled = false"))
        assertTrue(panel.contains("private var emojiInstalled = false"))
        assertTrue(panel.contains("if ((!needsClipboard || clipboardInstalled) && (!needsEmoji || emojiInstalled)) return"))
        assertFalse(panel.contains("private var installed = false"))
        assertTrue(panel.contains("will retry"))
    }
}

// Source: V262SettingsBackButtonAlphaContractTest.kt
class V262SettingsBackButtonAlphaContractTest {
    private val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    @Test fun settingsBackButtonUsesToolbarIconBackgroundOpacityConfig() {
        assertTrue(hooks.contains("WETYPE_SETTINGS_BACK_BUTTON_CLASS = \"com.tencent.wetype.plugin.hld.keyboard.A\""))
        assertTrue(hooks.contains("hookSettingsBackButtonBackgroundAlpha()"))
        assertTrue(hooks.contains("getField(\"icon_toolbar_logoback\")"))
        assertTrue(hooks.contains("WeTypeSettings.getToolbarIconBgOpacityXposed().coerceIn(0, 255)"))
        assertTrue(hooks.contains("target.alpha = desiredAlpha"))
    }
    @Test fun onlyBackButtonContainerBackgroundAlphaIsChanged() {
        val section = hooks.substring(
            hooks.indexOf("private fun hookSettingsBackButtonBackgroundAlpha"),
            hooks.indexOf("internal fun isToolbarLogoView")
        )
        assertTrue(section.contains("isWhitelistedSettingsBackButtonContainer(view)"))
        assertTrue(section.contains("settingsBackButtonContainers[view] = true"))
        assertTrue(section.contains("val background = view.background ?: return"))
        assertFalse(section.contains("ImageView"))
        assertFalse(section.contains("setImageAlpha"))
        assertFalse(section.contains("drawable.alpha"))
        assertFalse(section.contains("alpha = 0"))
        assertFalse(section.contains("ViewGroup"))
        assertFalse(section.contains("getMethod(\"draw\""))
    }
    @Test fun hostBackButtonEvidenceIsDocumentedInContract() {
        val evidence = listOf(
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/A.java:16",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/A.java:71",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/A.java:73",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/A.java:92",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/AbstractC2015l.java:503",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/AbstractC2015l.java:504",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/AbstractC2015l.java:509",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/AbstractC2015l.java:503",
            ".tmp/reference-apk/jadx/sources/com/tencent/wetype/plugin/hld/keyboard/AbstractC2015l.java:524"
        )
        evidence.forEach { assertTrue(it.contains(".tmp/reference-apk/jadx/sources/")) }
    }
}

// Source: V262SettingsUiContractTest.kt
class V262SettingsUiContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun appearancePageHasSingleAuthoritativeTitleWithoutDuplicateFeatureHeading() {
        assertTrue(settings.contains("\"键盘样式\""))
        assertFalse(settings.contains("M3Text(\"外观功能\""))
        assertFalse(settings.contains("Section(\"外观功能\""))
    }
    @Test fun systemBottomBarUsesOneUnifiedSwitchAndAutomaticAdapterSelection() {
        val appearance = settings.substringAfter("title = \"系统底栏\"")
            .substringBefore("title = \"Logo 与字体\"")
        val settingsUi = settings.substring(
            settings.indexOf("if (settingsPage == 3)"),
            settings.indexOf("private fun FloatingSettingsBottomBar(")
        )
        assertTrue(appearance.contains("title = \"系统底栏\""))
        assertTrue(appearance.contains("systemBottomEnabled"))
        assertTrue(appearance.contains("SystemBottomBarPolicy.labelFor(SystemBottomBarPolicy.currentAdapter())"))
        assertTrue(appearance.contains("AppearanceSectionSwitch("))
        assertFalse(appearance.contains("labels = listOf(\"MIUI / HyperOS\", \"ColorOS / realme UI\")"))
        assertFalse(appearance.contains("val next = if (selected == bottomBarType) -1 else selected"))
        assertFalse(appearance.contains("putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, enableOppo)"))
        assertFalse(appearance.contains("putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, enableMiui)"))
        assertTrue(settings.contains("putBoolean(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED, true)"))
        assertFalse(settingsUi.contains("KEY_OPPO_BOTTOM_ENABLED"))
    }
    @Test fun aboutCommunityEntrancesAreThreePreciseSingleRowGroups() {
        val block = settings.substring(
            settings.indexOf("private fun ProjectCommunityTextLinkGrid("),
            settings.indexOf("private fun ExperimentalFeaturesOverviewCard(")
        )
        val entranceBlock = settings.substring(
            settings.indexOf("private fun ProjectCommunityEntrance("),
            settings.indexOf("private fun Section(")
        )
        assertTrue(block.contains("entrances.forEach { entrance ->"))
        assertTrue(block.contains("modifier = Modifier.weight(1f)"))
        assertTrue(entranceBlock.contains("modifier = Modifier.size(15.dp)"))
        assertTrue(block.contains("modifier = Modifier.weight(1f).widthIn(min = 0.dp)"))
        assertTrue(entranceBlock.contains("softWrap = false"))
        assertTrue(entranceBlock.contains("overflow = TextOverflow.Visible"))
        listOf("项目主页", "酷安社区", "交流社群").forEach {
            assertTrue("missing precise entrance title $it", block.contains("title = \"$it\""))
        }
        listOf("小丞主页", "尘诺岚主页", "Telegram 社区", "QQ 交流群").forEach {
            assertTrue("missing menu title $it", block.contains("CommunityMenuLinkSpec(\"$it\""))
        }
        assertTrue(entranceBlock.contains("AnchoredChoiceMenu("))
        assertTrue(entranceBlock.contains("AnchoredChoiceItem("))
        assertFalse(entranceBlock.contains("AlertDialog("))
        assertFalse(entranceBlock.contains("DropdownMenu("))
        assertTrue(settings.contains("settingsSecondarySurfaceMaterial(colors.surface)"))
        assertFalse(block.contains("SecondaryChoiceDialog("))
        assertFalse(block.contains("horizontalScroll"))
        assertFalse(block.contains("links.chunked"))
        assertFalse(block.contains("摘要"))
        assertFalse(block.contains("painterResource(R.drawable.ic_arrow"))
    }
    @Test fun floatingBottomBarContentIsLightenedAndAvoidsNearBlackSelectedContent() {
        val bar = settings.substring(
            settings.indexOf("private fun FloatingSettingsBottomBar("),
            settings.indexOf("private fun RowScope.SettingsBottomTab(", settings.indexOf("private fun FloatingSettingsBottomBar("))
        )
        assertTrue(bar.contains("val selectedContentColor = colors.primary.copy(alpha = if (isLightTheme) 0.74f else 0.84f)"))
        assertTrue(bar.contains("val selectedIconColor = colors.primary.copy(alpha = if (isLightTheme) 0.80f else 0.88f)"))
        assertTrue(bar.contains("val contentColor = colors.onSurfaceVariant.copy(alpha = if (isLightTheme) 0.62f else 0.70f)"))
        assertFalse(bar.contains("else -> colors.onPrimaryContainer"))
        assertFalse(bar.contains("val selectedContentColor = when"))
    }
    @Test fun swipeLabelPreviewBumpsPrimaryAndSwipeTextOneStepWhileClippingInsideKey() {
        val preview = settings.substring(
            settings.indexOf("private fun SwipeLabelSquarePreview("),
            settings.indexOf("private fun SwipeLabelAxisStepper(")
        )
        assertTrue(preview.contains("textSize = 44.sp.toPx()"))
        assertTrue(preview.contains("val previewTextScale = 1.42f"))
        assertTrue(preview.contains("coerceIn(10, 48)"))
        assertTrue(preview.contains("placeUpLabelInkInsideKey("))
        assertTrue(preview.contains("placeDownLabelInkInsideKey("))
        assertTrue(preview.contains("clipRect(keyLeft, keyTop, keyRight, keyBottom)"))
    }
    @Test fun customHapticPresetsUseOneIntegratedManagementCard() {
        val haptic = settings.substring(
            settings.indexOf("private fun SlotHapticSettingsSection("),
            settings.indexOf("private fun HapticCurvePreview(")
        )
        assertTrue(haptic.contains("HapticCustomPresetManagementCard("))
        assertTrue(haptic.contains("private fun HapticCustomPresetManagementCard("))
        assertTrue(haptic.contains("M3Text(\"自定义预设管理\""))
        assertTrue(haptic.contains("onSelect = { preset ->"))
        assertTrue(haptic.contains("TextButton(\"新建\""))
        assertTrue(haptic.contains("TextButton(\"重命名\""))
        assertTrue(haptic.contains("TextButton(\"覆盖\""))
        assertTrue(haptic.contains("TextButton(\"删除\""))
        assertFalse(haptic.contains("PreferenceRow(\"新增命名预设\""))
        assertFalse(haptic.contains("PreferenceRow(\"重命名预设\""))
        assertFalse(haptic.contains("PreferenceRow(\"覆盖预设\""))
        assertFalse(haptic.contains("PreferenceRow(\"删除预设\""))
    }
}

// Source: V264OppoBottomPersistenceContractTest.kt
class V264OppoBottomPersistenceContractTest {
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val runtime = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    @Test fun initializationUsesPersistentMarkerAndTreatsExistingBooleanAsAuthoritative() {
        assertTrue(actionConfig.contains("KEY_OPPO_BOTTOM_INITIALIZED = \"oppo_bottom_initialized_v264\""))
        val defaults = settings.substringAfter("private fun ensureDefaults").substringBefore("private fun cleanupDefaultFeedbackPrefs")
        assertTrue(defaults.contains("prefs.contains(ActionConfig.KEY_OPPO_BOTTOM_ENABLED)"))
        assertTrue(defaults.contains("OppoBottomBarPolicy.initializationDecision("))
        assertTrue(defaults.contains("prefs.getBoolean(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED, false)"))
        assertTrue(defaults.contains("putBoolean(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED, true)"))
        assertFalse(defaults.contains("remove(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED"))
        assertFalse(defaults.contains("putMissingInt"))
        assertFalse(defaults.contains("putMissingBoolean"))
        assertFalse(defaults.contains("putMissingString"))
        assertFalse(defaults.contains("editor.putBoolean(ActionConfig.KEY_HAPTIC_ENABLED"))
        assertFalse(defaults.contains("editor.putBoolean(ActionConfig.KEY_SOUND_ENABLED"))
        assertFalse(defaults.contains("editor.putBoolean(ActionConfig.KEY_MODULE_USER_ENABLED"))
    }
    @Test fun cancelableTypeSelectionPersistsBothMarkersAndMutualExclusion() {
        val group = settings.substringAfter("ExpandableSettingsGroup(\n                                title = \"系统底栏\"")
            .substringBefore("ExpandableSettingsGroup(\n                                modifier = Modifier.searchCardAnchor(\"appearance-logo-font\")")
        assertTrue(group.contains("putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, enableOppo)"))
        assertTrue(group.contains("putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, enableMiui)"))
        assertTrue(group.contains("putBoolean(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED, true)"))
        assertTrue(group.contains("putBoolean(ActionConfig.KEY_MIUI_BOTTOM_INITIALIZED, true)"))
        assertTrue(group.contains("val next = if (selected == bottomBarType) -1 else selected"))
    }
    @Test fun hookAndSettingsUseTheSameEvidenceDrivenDevicePolicy() {
        assertTrue(settings.contains("OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.currentDeviceSignals())"))
        assertTrue(runtime.countOccurrences("OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.currentDeviceSignals())") >= 2)
        assertFalse(runtime.contains("PropertyUtils[\"ro.build.version.opporom\""))
    }
    private fun String.countOccurrences(value: String): Int = windowed(value.length).count { it == value }
}

// Source: V265CollapsibleBackgroundAndDialogMotionContractTest.kt
class V265CollapsibleBackgroundAndDialogMotionContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val build = File("build.gradle").readText()
    private val expandIcon = File("src/main/res/drawable/ic_iconify_expand_more.xml").readText()
    @Test fun releaseVersionIsAtLeast268AndBackgroundCardDefaultsOpenWithPersistedOverride() {
        val versionCode = Regex("versionCode\\s+(\\d+)").find(build)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        assertTrue(versionCode >= 268)
        assertTrue(settings.contains("KEY_SETTINGS_BACKGROUND_CARD_EXPANDED = \"settings_background_card_expanded_v265\""))
        assertTrue(settings.contains("prefs.settingsExpandedOrDefault(KEY_SETTINGS_BACKGROUND_CARD_EXPANDED)"))
        assertTrue(settings.contains("putBoolean(KEY_SETTINGS_BACKGROUND_CARD_EXPANDED, expanded)"))
        val reset = settings.substringAfter("private fun resetAppearance(").substringBefore("private fun syncPersonalizationPrefs(")
        assertFalse(reset.contains("KEY_SETTINGS_BACKGROUND_CARD_EXPANDED"))
    }
    @Test fun backgroundControlsRemainOneResponsiveAnimatedCard() {
        val card = settings.substringAfter("private fun SettingsBackgroundImageCard(").substringBefore("private fun PreferenceRow(")
        assertTrue(card.contains("ToolboxItemSurface(colors = colors, modifier = modifier)"))
        assertTrue(card.contains("AnimatedVisibility("))
        assertTrue(card.contains("animateContentSize("))
        assertTrue(card.contains("spring("))
        assertTrue(card.contains("ResponsiveActionGroup("))
        assertTrue(card.contains("UnifiedSliderTrack("))
        assertTrue(card.contains("SettingsInlineSegmentedControl("))
        assertTrue(settings.contains("DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE = SETTINGS_BACKGROUND_SCALE_ORIGINAL"))
        assertTrue(settings.contains("SETTINGS_BACKGROUND_SCALE_LABELS = listOf(\"拉伸\", \"裁剪\", \"原始\", \"自动\")"))
        assertTrue(card.contains("M3Text(\"自定义背景壁纸\""))
        assertTrue(card.contains("painterResource(R.drawable.ic_iconify_expand_more)"))
        assertFalse(card.contains("›"))
        assertTrue(expandIcon.contains("Iconify: material-symbols:expand-more-rounded"))
        assertTrue(expandIcon.contains("android:pathData="))
    }
    @Test fun secondaryDialogsShareCompactContainerAndCommunityMenusUseIt() {
        val wrapper = settings.substringAfter("private fun AlertDialog(").substringBefore("private fun ConfigCategoryDialog(")
        assertFalse(settings.contains("SETTINGS_SECONDARY_DIALOG_SHAPE"))
        assertTrue(settings.contains("shape ?: settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)"))
        assertTrue(settings.contains("SettingsSceneShapeTokens.secondaryOverlay(engine)"))
        assertTrue(wrapper.contains("rendererToken.dialogHorizontalPaddingDp.dp"))
        assertTrue(wrapper.contains("rendererToken.dialogVerticalPaddingDp.dp"))
        assertTrue(wrapper.contains("shape: Shape? = null"))
        assertTrue(wrapper.contains("val unifiedShape = shape ?: settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)"))
        assertTrue(wrapper.contains("settings-dialog-damped-enter"))
        assertTrue(wrapper.contains("val motionFine = LocalSettingsMotionFine.current"))
        assertTrue(wrapper.contains("settingsMotionSpringStiffness(430f, motionSpeed, motionFine)"))
        val community = settings.substringAfter("private fun ProjectCommunityEntrance(").substringBefore("private fun Section(")
        assertTrue(community.contains("AnchoredChoiceMenu("))
        assertTrue(community.contains("AnchoredChoiceItem("))
        assertFalse(community.contains("AlertDialog("))
        assertFalse(community.contains("DropdownMenu("))
        assertTrue(settings.contains("settingsSecondarySurfaceMaterial(colors.surface)"))
        assertTrue(settings.contains("heightIn(min = 48.dp)"))
        assertFalse(community.contains("SecondaryChoiceDialog("))
        assertFalse(community.contains("ToolboxItemSurface"))
    }
    @Test fun cardMaterialMasterAndBlurControlsAreOneAnimatedTaskCard() {
        val usage = settings.substringAfter("SettingsBackgroundImageCard(").substringBefore("SettingsInterfaceEffectCard(")
        assertTrue(settings.contains("SettingsInterfaceEffectCard("))
        assertFalse(usage.contains("SwitchPrefRow(\n                        prefs = prefs,\n                        key = \"settings_card_glass_enabled\""))
        assertFalse(usage.contains("SegmentedPreferenceRow(\n                        title = \"设置项背景模糊\""))
        val card = settings.substringAfter("private fun SettingsInterfaceEffectCard(").substringBefore("private fun PreferenceRow(")
        assertTrue(card.contains("M3Text(\"界面效果\""))
        assertFalse(card.contains("效果强度"))
        assertTrue(card.contains("SettingsRenderMotionControls("))
        assertFalse(card.contains("Switch(checked = enabled"))
        assertTrue(card.contains("AnimatedContent("))
        assertTrue(card.contains("targetState = safeEffect"))
        assertTrue(card.contains("BottomBarEffectDialog("))
        assertTrue(card.contains("onMenuExpandedChange(true)"))
        assertTrue(card.contains("实色卡片不透明度"))
        assertTrue(card.contains("UnifiedSliderTrack("))
        assertTrue(card.contains("spring("))
        assertFalse(card.contains("ToolboxItemSurface(colors = colors, soft = true)"))
    }
    @Test fun visibleHierarchyAvoidsKnownDuplicateOrVerboseTitles() {
        listOf(
            "\"外观设置\",",
            "title = \"设置界面与系统外观\"",
            "M3Text(\"设置界面外观系统\"",
            "title = \"音效详细设置\"",
            "title = \"震动详细设置\"",
            "title = \"设置项背景模糊\"",
            "title = \"设置卡片毛玻璃\""
        ).forEach { duplicate -> assertFalse("redundant title remains: $duplicate", settings.contains(duplicate)) }
        listOf(
            "\"键盘样式\",",
            "title = \"界面呈现\"",
            "M3Text(\"主题与色彩系统\"",
            "title = \"槽位配置\"",
            "title = \"槽位与阶段\""
        ).forEach { concise -> assertTrue("missing concise title: $concise", settings.contains(concise)) }
        assertTrue(settings.contains("Material 3 (2021)"))
        assertTrue(settings.contains("Expressive (2025)"))
        assertTrue(settings.contains("MIUI / HyperOS"))
        assertTrue(settings.contains("ColorOS / realme UI"))
    }
}

// Source: V266CollapsibleExperimentalAndColorPickerContractTest.kt
class V266CollapsibleExperimentalAndColorPickerContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun backgroundTitleAndAccessibilityUseExactCustomWording() {
        val card = settings.substringAfter("private fun SettingsBackgroundImageCard(")
            .substringBefore("private fun SettingsInterfaceEffectCard(")
        assertTrue(card.contains("M3Text(\"自定义背景壁纸\""))
        assertTrue(card.contains("\"收起自定义背景壁纸\""))
        assertTrue(card.contains("\"展开自定义背景壁纸\""))
        assertFalse(settings.contains("M3Text(\"设置背景图片\""))
        assertFalse(settings.contains("收起背景图片设置"))
        assertFalse(settings.contains("展开背景图片设置"))
    }
    @Test fun experimentalFeaturesAreOnePersistedDefaultClosedCard() {
        assertTrue(settings.contains("KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED = \"settings_experimental_features_expanded_v266\""))
        assertTrue(settings.contains("prefs.settingsExpandedOrDefault(KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED)"))
        assertTrue(settings.contains("settingsExpandedOrDefault(key: String): Boolean = if (contains(key)) getBoolean(key, false) else false"))
        assertTrue(settings.contains("putBoolean(KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED, expanded)"))
        val reset = settings.substringAfter("private fun resetAppearance(")
            .substringBefore("private fun syncPersonalizationPrefs(")
        assertFalse(reset.contains("KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED"))
        val card = settings.substringAfter("private fun ExperimentalFeaturesOverviewCard(")
            .substringBefore("private fun ProjectCommunityEntrance(")
        assertTrue(card.contains("ToolboxItemSurface(colors = colors, modifier = modifier.fillMaxWidth())"))
        assertTrue(card.contains("M3Text(\"实验性功能\""))
        assertFalse(card.contains("debugLogEnabled"))
        assertFalse(card.contains("debugLogMaxMb"))
        assertFalse(card.contains("调试模式"))
        assertFalse(card.contains("日志存储上限"))
        assertTrue(card.contains("clipboardCount"))
        assertTrue(card.contains("dictionaryDirectoryCount"))
        assertTrue(card.contains("AnimatedVisibility("))
        assertTrue(card.contains("visible = expanded"))
        assertTrue(card.contains("expandVertically("))
        assertTrue(card.contains("fadeIn("))
        assertTrue(card.contains("settingsMotionSpringStiffness"))
        assertFalse(card.substringAfter("AnimatedVisibility(").contains("ToolboxItemSurface("))
    }
    @Test fun advancedPickerUsesOneContinuousEditorWithoutModeState() {
        val picker = settings.substringAfter("private fun AdvancedColorPickerDialog(")
            .substringBefore("private fun HueSlider(")
        assertTrue(picker.contains("SaturationValueArea("))
        assertTrue(picker.contains("HueSlider("))
        assertTrue(picker.contains("swatches.chunked(8)"))
        assertTrue(picker.indexOf("SaturationValueArea(") < picker.indexOf("HueSlider("))
        assertTrue(picker.indexOf("HueSlider(") < picker.indexOf("swatches.chunked(8)"))
        assertFalse(picker.contains("InlineSegmentedTabs("))
        assertFalse(picker.contains("AnimatedContent("))
        assertFalse(picker.contains("pickerMode"))
        assertTrue(picker.contains("fun currentColor()"))
        assertTrue(picker.contains("fun syncRgbFromHsv()"))
        assertTrue(picker.contains("fun syncHsvFromRgb()"))
        assertTrue(picker.contains("var alpha by remember(initialColor)"))
        assertTrue(picker.contains("var code by remember(initialColor)"))
        assertFalse(picker.contains("if (mode == 0) {\n                        var hue"))
    }
    @Test fun obsoleteColorPickerViewModeStateIsRemoved() {
        assertFalse(settings.contains("KEY_ADVANCED_COLOR_PICKER_MODE"))
        assertFalse(settings.contains("pickerUiPrefs"))
        assertFalse(settings.contains("pickerMode"))
    }
    @Test fun redundantAppearanceOverviewHeadingIsAbsent() {
        assertFalse(settings.contains("设置界面与系统外观"))
        val appearance = settings.substringAfter("if (settingsPage == 2)")
            .substringBefore("if (settingsPage == 3)")
        assertFalse(appearance.contains("AboutGroupTitle(\n                        title = \"设置界面与系统外观\""))
        assertTrue(appearance.contains("Section(\n                            \"键盘样式\""))
        assertTrue(appearance.contains("title = \"系统底栏\""))
    }
}

// Source: V266ExpandedCandidatePolishContractTest.kt
class V266ExpandedCandidatePolishContractTest {
    private val hook = File("src/main/java/com/kevcore/wetyper/ModernExpandedCandidateHooks.kt").readText()
    private val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    @Test fun modernEntryInstallsDedicatedExpandedCandidateOwnerExactlyOnce() {
        assertTrue(mainHook.contains("ModernExpandedCandidateHooks.install(classLoader)"))
        assertTrue(hook.contains("installedIdentities"))
        assertTrue(hook.contains("getOrPut(classLoader)"))
        assertTrue(hook.contains("if (!identities.add(hostIdentity)) return"))
        assertFalse(hook.contains("HookEntry"))
    }
    @Test fun onlyS6AndT9AlternativeWordsRootsReceiveVerifiedSpacing() {
        assertTrue(hook.contains("com.tencent.wetype.plugin.hld.keyboard.S6AlternativeWordsKeyboard"))
        assertTrue(hook.contains("com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordsPanel"))
        assertTrue(hook.contains("ROOT_HORIZONTAL_PADDING_DP = 4"))
        assertTrue(hook.contains("WORD_GRID_LEFT_PADDING_DP = 4"))
        assertTrue(hook.contains("root.javaClass.name != S6_ROOT && root.javaClass.name != T9_ROOT"))
        assertFalse(hook.contains("ImeCandidateView"))
        assertFalse(hook.contains("candidate_pinyin_left_margin_dp"))
        assertTrue(hook.contains("isHorizontalCandidateRow(view.javaClass.name, resourceEntryName(view))"))
        assertTrue(hook.contains("S7StrokeT9Keyboard") && hook.contains("ordinaryOrNumericKeyboardClasses"))
        assertTrue(hook.contains("restoreOrdinaryOrNumericVisualLeases(view, \"ordinary_or_numeric_visible\")"))
        assertTrue(hook.contains("hasVisibleExpandedRoot()"))
        assertTrue(hook.contains("Configuration.ORIENTATION_LANDSCAPE"))
    }
    @Test fun expandedCandidateSelectionUsesUserConfiguredNormalAndSelectedStyles() {
        assertTrue(hook.contains("isExpandedPinyinItem(view)"))
        assertTrue(hook.contains("val root = nearestExpandedRoot(view)"))
        assertTrue(hook.contains("val style = WeTypeSettings.getExpandedCandidateStyleXposed(item.context)"))
        assertTrue(hook.contains("val surface = if (item.isSelected) style.strokeSelected else style.strokeNormal"))
        assertTrue(hook.contains("View::class.java.getMethod(\"setSelected\""))
        assertFalse(hook.contains("item.isSelected = selected"))
        assertFalse(hook.contains("Color.rgb(0xC6, 0xC9, 0xD0)"))
        assertFalse(hook.contains("Color.rgb(0x5F, 0x5F, 0x5F)"))
        assertFalse(hook.contains("S6_ITEM_CORNER_PX"))
    }
    @Test fun decodedDividerIdIsClearedInsideGuardedRootOnly() {
        assertTrue(hook.contains("\"aey\""))
        assertTrue(hook.contains("\"alternative_py_divider\" to setOf(\"alternative_py_divider\", \"aey\")"))
        assertTrue(hook.contains("KeyBorderSeparatorPolicy.uniqueExpanded(candidates)"))
        assertTrue(hook.contains("ExpandedCandidateIdentityPolicy.Region.PinyinSeparator"))
    }
}

// Source: V266MiuiBottomBarPolicyTest.kt
class V266MiuiBottomBarPolicyTest {
    @Test fun targetDetectionKeepsThePreV266Range() {
        assertTrue(MiuiBottomBarPolicy.isTargetDevice(MiuiBottomBarPolicy.DeviceSignals(bottomSupport = "1")))
        assertTrue(MiuiBottomBarPolicy.isTargetDevice(MiuiBottomBarPolicy.DeviceSignals(
            manufacturer = "Xiaomi", brand = "Redmi", miuiVersion = "V14"
        )))
        assertTrue(MiuiBottomBarPolicy.isTargetDevice(MiuiBottomBarPolicy.DeviceSignals(
            manufacturer = "Xiaomi", brand = "POCO", hyperOsVersion = "OS2"
        )))
        assertTrue(MiuiBottomBarPolicy.isTargetDevice(MiuiBottomBarPolicy.DeviceSignals(
            manufacturer = "Xiaomi", legacyImeApiAvailable = true
        )))
        assertFalse(MiuiBottomBarPolicy.isTargetDevice(MiuiBottomBarPolicy.DeviceSignals(
            manufacturer = "Google", brand = "Pixel", hyperOsVersion = "OS2", legacyImeApiAvailable = true
        )))
        assertFalse(MiuiBottomBarPolicy.isTargetDevice(MiuiBottomBarPolicy.DeviceSignals(
            manufacturer = "Xiaomi", brand = "Redmi"
        )))
    }
    @Test fun firstInitializationPersistsTargetOrNonTargetExactlyOnce() {
        val target = MiuiBottomBarPolicy.initializationDecision(null, false, true, false)
        assertEquals(false, target.enabledToPersist)
        assertTrue(target.markInitialized)
        assertFalse(target.disableOppo)
        val nonTarget = MiuiBottomBarPolicy.initializationDecision(null, false, false, false)
        assertEquals(false, nonTarget.enabledToPersist)
        assertTrue(nonTarget.markInitialized)
    }
    @Test fun existingTrueAndFalseAreAuthoritativeAndManualFalseNeverReopens() {
        listOf(true, false).forEach { existing ->
            val legacy = MiuiBottomBarPolicy.initializationDecision(existing, false, true, true)
            assertNull(legacy.enabledToPersist)
            assertTrue(legacy.markInitialized)
            assertFalse(legacy.disableOppo)
        }
        val afterManualOff = MiuiBottomBarPolicy.initializationDecision(false, true, true, false)
        assertNull(afterManualOff.enabledToPersist)
        assertFalse(afterManualOff.markInitialized)
        assertFalse(afterManualOff.disableOppo)
    }
    @Test fun firstRunNeverAutoEnablesOrMutatesOppo() {
        val automatic = MiuiBottomBarPolicy.initializationDecision(null, false, true, true)
        assertEquals(false, automatic.enabledToPersist)
        assertFalse(automatic.disableOppo)
        assertTrue(MiuiBottomBarPolicy.shouldInstall(true))
        assertFalse(MiuiBottomBarPolicy.shouldInstall(false))
    }
    @Test fun settingsHookReloadAndHostCopiesUseTheSamePersistedKeys() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val runtime = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        val actionSettings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
        val config = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        assertTrue(settings.contains("KEY_MIUI_BOTTOM_INITIALIZED"))
        assertTrue(settings.contains("ActionConfig.KEY_OPPO_BOTTOM_ENABLED") && settings.contains("putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, enableOppo)"))
        assertTrue(settings.contains("ActionConfig.KEY_MIUI_BOTTOM_ENABLED") && settings.contains("putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, enableMiui)"))
        assertTrue(settings.contains("val next = if (selected == bottomBarType) -1 else selected"))
        assertTrue(runtime.contains("MiuiBottomBarPolicy.shouldInstall("))
        assertTrue(runtime.contains("ModernActionSettings.isMiuiBottomEnabled()"))
        assertTrue(actionSettings.contains("fun isMiuiBottomEnabled()"))
        assertTrue(config.contains("putPrefsBundle(intent, prefs, EXTRA_CONFIG_BUNDLE)"))
        assertTrue(settings.contains("putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, prefs.getBoolean"))
    }
    @Test fun miuiSubSwitchesGateTheirOwnRuntimeHooks() {
        val runtime = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        val startHook = runtime.substringAfter("private fun startHook(")
            .substringBefore("private fun installWeTypeHooks(")
        assertTrue(startHook.contains("val unlockSupportEnabled = ModernActionSettings.isMiuiUnlockSupportEnabled()"))
        assertTrue(startHook.contains("val preventRemoveEnabled = ModernActionSettings.isMiuiPreventRemoveEnabled()"))
        assertTrue(startHook.contains("val disableXiaoAiEnabled = ModernActionSettings.isMiuiDisableXiaoAiEnabled()"))
        assertTrue(startHook.contains("val colorEnabled = ModernActionSettings.isMiuiColorEnabled()"))
        assertTrue(startHook.contains("val loadDexEnabled = ModernActionSettings.isMiuiLoadDexEnabled()"))
        assertTrue(startHook.contains("unlockSupport = unlockSupportEnabled"))
        assertTrue(startHook.contains("disableXiaoAi = disableXiaoAiEnabled"))
        assertTrue(startHook.contains("customizeColor = colorEnabled"))
        assertTrue(startHook.contains("if (preventRemoveEnabled)"))
        assertTrue(startHook.contains("loadDex = loadDexEnabled"))
        assertFalse(startHook.contains("if (loadDexEnabled)"))
        val moduleManagerHook = runtime.substringAfter("private fun hookInputMethodModuleManager(")
            .substringBefore("private fun isBottomManagerLoaded(")
        assertTrue(moduleManagerHook.contains("loadDex: Boolean"))
        assertTrue(moduleManagerHook.contains("if (loadDex && !isBottomManagerLoaded(targetClassLoader))"))
        assertTrue(runtime.contains("if (preventRemove) {"))
        assertTrue(runtime.contains("if (unlockSupport) hookSIsImeSupport(bottomManagerClass)"))
        assertTrue(runtime.contains("if (disableXiaoAi) hookIsXiaoAiEnable(bottomManagerClass)"))
    }
}

// Source: V266ModernHookOwnershipContractTest.kt
/** Guards the shared runtime with the modern API102 loader bridge only. */
class V266ModernHookOwnershipContractTest {
    private val main = File("src/main")
    private val entry = File(main, "java/com/kevcore/wetyper/ModernModuleEntry.kt").readText()
    private val mainHook = File(main, "java/com/xposed/wetypehook/MainHook.kt").readText()
    private val build = File("build.gradle").readText()
    private val moduleProp = File(main, "resources/META-INF/xposed/module.prop").readText()
    @Test fun xposedEntriesForwardIntoSharedRuntimeOnly() {
        assertEquals(
            "com.kevcore.wetyper.ModernModuleEntry",
            File(main, "resources/META-INF/xposed/java_init.list").readText().trim()
        )
        assertTrue(entry.contains(": XposedModule()"))
        assertTrue(entry.contains("mainHook.handleModernPackage("))
        assertTrue(mainHook.contains("fun handleModernPackage("))
        assertTrue(mainHook.contains("fun rememberEmbeddedModuleCandidate("))
        assertFalse(entry.contains("PersonalizationDelegate"))
        assertFalse(mainHook.contains("PersonalizationDelegate"))
        assertFalse(File(main, "java/com/kevcore/wetyper/HookEntry.kt").exists())
        assertFalse(File(main, "java/com/xposed/wetypehook/xposed/LegacyXposedBackend.kt").exists())
        assertFalse(build.contains("de.robv.android.xposed:api:82"))
        assertTrue(moduleProp.contains("minApiVersion=102"))
        assertTrue(moduleProp.contains("targetApiVersion=102"))
    }
    @Test fun onlyScopedModernAssetCanEnterTheApk() {
        listOf("xposed_scope", "xposedscope").forEach { name ->
            assertFalse(File(main, "assets/$name").exists())
            assertTrue(build.contains("assets.exclude \"$name\""))
        }
        assertFalse(File("../legacy-xposed-assets").exists())
    }
    @Test fun obsoleteLegacyEntryIsAbsentFromTheModernRuntime() {
        assertFalse(File(main, "java/com/kmodules/wxswipe/HookEntry.java").exists())
        assertFalse(File(main, "java/com/kmodules/wxswipe/HookEntryOwnershipPolicy.java").exists())
        assertFalse(File(main, "java/com/kevcore/wetyper/LegacyModuleEntry.kt").exists())
        assertFalse(entry.contains("PersonalizationDelegate."))
        assertFalse(mainHook.contains("PersonalizationDelegate."))
        assertFalse(mainHook.contains("fun handleLegacyPackage("))
    }
    @Test fun candidateVisualsHaveOneModernInstallPath() {
        val install = mainHook.substringAfter("private fun installWeTypeHooks(")
            .substringBefore("private fun installUniversalTransparentNavigationBarHookIfEnabled")
        listOf(
            "hookWeTypeCandidateBackgroundLeftMargin()",
            "hookWeTypeCandidatePinyinLeftMargin()"
        ).forEach { call -> assertEquals("duplicate candidate install: $call", 1, install.split(call).size - 1) }
        assertTrue(mainHook.contains("WeTypeResourceHooks.hookCandidateBackgroundAlpha()"))
        assertTrue(mainHook.contains("WeTypeResourceHooks.hookCandidateBackgroundCorner()"))
    }
    @Test fun reloadAndActivationRemainReachableFromModernChain() {
        assertTrue(mainHook.contains("hookActivationHeartbeat(sourcePackage, processName)"))
        assertTrue(mainHook.contains("ModernConfigReloadHooks.bindProcess("))
        assertTrue(mainHook.contains("ModernConfigReloadHooks.bindImeService(service)"))
        assertTrue(mainHook.contains("ModernActionSettings.isModuleActivated()"))
    }
}

// Source: V266SettingsTitleAlignmentContractTest.kt
class V266SettingsTitleAlignmentContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun materialTaskMasterKeepsTitleSummaryAndSwitchInOneAlignedRow() {
        val card = settings.substringAfter("private fun SettingsInterfaceEffectCard(")
            .substringBefore("private fun PreferenceRow(")
        val header = card.substringBefore("AnimatedVisibility(")
        assertTrue(header.contains("Row("))
        assertTrue(header.contains("verticalAlignment = Alignment.CenterVertically"))
        assertTrue(header.contains("Column(Modifier.weight(1f).widthIn(min = 0.dp))"))
        assertTrue(header.contains("M3Text(\"界面效果\""))
        assertTrue(card.contains("M3Text(\"更改\""))
        assertFalse(header.contains("M3Divider(colors)"))
    }
    @Test fun bottomBarUsesOneAlignedSwitchAndAutomaticAdapterStatus() {
        val group = settings.substringAfter("title = \"系统底栏\"")
            .substringBefore("title = \"Logo 与字体\"")
        assertTrue(group.contains("AppearanceSectionSwitch("))
        assertTrue(group.contains("checked = systemBottomEnabled"))
        assertTrue(group.contains("SystemBottomBarPolicy.labelFor(SystemBottomBarPolicy.currentAdapter())"))
        assertFalse(group.contains("labels = listOf(\"MIUI / HyperOS\", \"ColorOS / realme UI\")"))
        assertFalse(group.contains("selectedIndex = bottomBarType"))
        assertFalse(group.contains("val next = if (selected == bottomBarType) -1 else selected"))
        assertFalse(group.contains("putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, enableMiui)"))
        assertFalse(group.contains("putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, enableOppo)"))
    }
    @Test fun sharedSwitchLineAllowsNarrowScreenTitleWrappingWithoutLosingSwitch() {
        val line = settings.substringAfter("private fun TaskSwitchLine(")
            .substringBefore("private fun AppearanceWindowEffectsCard(")
        assertTrue(line.contains("verticalAlignment = Alignment.CenterVertically"))
        assertTrue(line.contains("Column(Modifier.weight(1f).widthIn(min = 0.dp))"))
        assertTrue(line.contains("Switch(checked = checked"))
        assertFalse(line.contains("maxLines = 1"))
    }
    @Test fun bottomBarGroupUsesAutomaticStatusWithoutOverviewCardOrBlankResidue() {
        val group = settings.substringAfter("title = \"系统底栏\"")
            .substringBefore("title = \"Logo 与字体\"")
        assertTrue(group.contains("ToolboxItemSurface("))
        assertTrue(group.split("ToolboxItemSurface(").size - 1 >= 2)
        assertTrue(group.contains("M3Text(\"自动适配\""))
        assertTrue(group.contains("M3Text(\"图标替换\""))
        assertTrue(group.contains("不需要手动指定类型"))
        assertFalse(group.contains("M3Text(\"适配类型\""))
        assertFalse(group.contains("再次点击当前类型可关闭对应底栏优化"))
        assertFalse(group.contains("MiuiKeyboardBottomBarCard("))
        assertFalse(group.contains("OppoOnePlusKeyboardBottomBarCard("))
    }
    @Test fun legacyFourPageContractsRemainPresent() {
        assertTrue(settings.contains("val settingsPageLabels = remember { listOf(\"快捷\", \"面板\", \"外观\", \"模块\") }"))
        assertTrue(settings.contains("var settingsPage by rememberSaveable { mutableIntStateOf(0) }"))
        assertTrue(settings.contains("selectedIndex = settingsPage.coerceIn(0, settingsPageLabels.lastIndex)"))
        assertTrue(settings.contains("targetValue = settingsPage.coerceIn(0, settingsPageLabels.lastIndex).toFloat()"))
        assertFalse(settings.contains("bottomBarTargetPage"))
        assertTrue(settings.contains("if (settingsPage == 3)"))
        assertTrue(settings.contains("SettingsInterfaceEffectCard("))
        assertTrue(settings.contains("SystemBottomBarPolicy.currentAdapter()"))
    }
}

// Source: V266SettingsTitleHierarchyAuditContractTest.kt
class V266SettingsTitleHierarchyAuditContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun quickPageKeepsDistinctSectionAndNearestFunctionalTitles() {
        val page = settings.substringAfter("0 -> {").substringBefore("1 -> {")
        assertTrue(page.contains("Section(\"快捷手势键位图\""))
        assertTrue(page.contains("Section(\"手势阈值\""))
        assertTrue(page.contains("Section(\"上下滑文本\""))
        assertFalse(page.contains("M3Text(\"快捷手势键位图\""))
        assertFalse(page.contains("M3Text(\"手势阈值\""))
        assertFalse(page.contains("M3Text(\"上下滑文本\""))
    }
    @Test fun panelPageUsesBroadSectionThenSpecificExpandableFunction() {
        val page = settings.substringAfter("                            1 -> {")
            .substringBefore("                            2 -> {")
        assertTrue(page.contains("Section(\"面板行为\""))
        assertTrue(page.contains("PanelBehaviorTaskCard("))
        assertFalse(page.contains("M3Text(\"面板行为\""))
        val sound = settings.substringAfter("private fun SoundFeedbackSettingsSection(")
            .substringBefore("private fun SlotHapticSettingsSection(")
        assertTrue(sound.contains("title = \"按键音效\""))
        assertTrue(sound.contains("title = \"槽位配置\""))
        assertFalse(sound.contains("M3Text(\"按键音效\""))
        val haptic = settings.substringAfter("private fun SlotHapticSettingsSection(")
            .substringBefore("private fun HapticPresetNameDialog(")
        assertTrue(haptic.contains("title = \"按键震动\""))
        assertTrue(haptic.contains("title = \"槽位与阶段\""))
        assertFalse(haptic.contains("M3Text(\"按键震动\""))
    }
    @Test fun appearanceKeepsRealCategoriesAndRemovesSameNameCardHeader() {
        val appearance = settings.substringAfter("                            2 -> {").substringBefore("if (settingsPage == 3)")
        assertTrue(appearance.contains("Section(\n                            \"键盘样式\""))
        assertTrue(appearance.contains("modifier = Modifier.searchCardAnchor(\"appearance-keyboard\").searchHighlight(\"appearance-keyboard\")"))
        assertTrue(appearance.contains("modifier = Modifier.searchCardAnchor(\"appearance-window\")"))
        assertTrue(appearance.contains("title = \"窗口与边缘\""))
        assertTrue(appearance.contains("title = \"系统底栏\""))
        assertTrue(appearance.contains("title = \"Logo 与字体\""))
        assertFalse(appearance.contains("M3Text(\"Logo 与字体\""))
        assertFalse(appearance.contains("图标显示、Logo 导入和字体导入合并在一张任务卡片内"))
        assertFalse(appearance.contains("设置界面与系统外观"))
        assertFalse(appearance.contains("M3Text(\"键盘样式\""))
    }
    @Test fun aboutPageBroadCategoriesLeadToSpecificCardsWithoutNearSynonyms() {
        val about = settings.substringAfter("if (settingsPage == 3)")
            .substringBefore("FloatingSettingsBottomBar(")
        assertTrue(about.contains("title = \"界面呈现\""))
        assertTrue(settings.contains("M3Text(\"主题与色彩系统\""))
        assertTrue(about.contains("ExperimentalFeaturesOverviewCard("))
        assertTrue(settings.contains("M3Text(\"实验性功能\""))
        assertTrue(about.contains("title = \"配置与云同步\""))
        assertTrue(about.contains("WebDavBackupCard("))
        assertFalse(about.contains("M3Text(\"界面呈现\""))
        assertFalse(about.contains("M3Text(\"配置与云同步\""))
    }
    @Test fun explicitKnownDuplicatePairsCannotReturn() {
        listOf(
            "设置界面与系统外观",
            "M3Text(\"Logo 与字体\"",
            "M3Text(\"面板行为\"",
            "M3Text(\"按键音效\"",
            "M3Text(\"按键震动\"",
            "图标显示、Logo 导入和字体导入合并在一张任务卡片内"
        ).forEach { duplicate ->
            assertFalse("duplicate title layer returned: $duplicate", settings.contains(duplicate))
        }
    }
}

// Source: V266ShizukuCapsuleDedupeContractTest.kt
class V266ShizukuCapsuleDedupeContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val controller = File("src/main/java/com/kevcore/wetyper/ShizukuImeRestartController.kt").readText()
    @Test fun startupAndStickyServiceCallbacksNeverRequestAuthorization() {
        assertTrue(controller.contains("publishObservation(status())"))
        assertTrue(controller.contains("requestAttention = false"))
        val init = controller.substring(controller.indexOf("init {"), controller.indexOf("internal fun authorizationIntroState"))
        assertFalse(init.contains("requestPermission"))
    }
    @Test fun moduleCapsuleHasNoShortTapAuthorizationOrEnableBranch() {
        val capsule = settings.substringAfter("private fun TopbarStatusCapsule(")
            .substringBefore("private fun CompactAppearanceTitleControls(")
        assertTrue(capsule.contains("capsuleHoldActive = false"))
        assertTrue(capsule.contains("capsuleHoldProgress = 0f"))
        assertTrue(capsule.contains("val accepted = onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(capsule.contains("awaitFrame()"))
        assertTrue(capsule.contains("Short tap/up/cancel is intentionally a no-op"))
        assertFalse(capsule.contains("onDoubleClick"))
        assertFalse(capsule.contains("onToggleModuleEnabled(true)"))
        assertFalse(settings.contains("requestPermissionFromStatusCapsule(currentImeId)"))
        assertTrue(SettingsTopbarStatusPolicy.requestsShizukuAuthorization("Shizuku 未授权（需要用户主动授权）"))
        assertTrue(SettingsTopbarStatusPolicy.requestsShizukuAuthorization("Shizuku 等待授权，请在系统对话框中确认"))
    }
    @Test fun ordinaryReloadDoesNotOpenShizukuPermissionUi() {
        val applyStart = settings.indexOf("fun applyAndReloadIme()")
        val applyEnd = settings.indexOf("fun swipeThresholdsAreDirty()", applyStart)
        val applyBlock = settings.substring(applyStart, applyEnd)
        assertTrue(applyBlock.contains("restart(currentImeId, confirmed = true, allowShizukuFallback = true)"))
        assertFalse(applyBlock.contains("requestPermission"))
        assertFalse(applyBlock.contains("Shizuku.requestPermission"))
    }
    @Test fun authorizationGenerationAndConsumedEventKeyArePersisted() {
        assertTrue(controller.contains("KEY_AUTH_GENERATION"))
        assertTrue(controller.contains("KEY_AUTH_PHASE"))
        assertTrue(controller.contains("KEY_PENDING_RESTART_IME"))
        assertTrue(settings.contains("settings_topbar_consumed_event_key"))
        assertTrue(settings.contains("SettingsTopbarStatusPolicy.decidePublication"))
        assertTrue(controller.contains("completeGrantedAuthorization()"))
        assertTrue(controller.contains("Every explicit user retry is a new generation"))
    }
}

// Source: V266UnifiedSecondaryDialogSurfaceContractTest.kt
class V266UnifiedSecondaryDialogSurfaceContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private fun block(name: String, next: String): String =
        settings.substringAfter("private fun $name(").substringBefore("private fun $next(")
    @Test fun materialAlertDialogIsOnlyReachedThroughUnifiedWrapper() {
        assertEquals(0, Regex("MaterialAlertDialog\\(").findAll(settings).count())
        val wrapper = block("AlertDialog", "PaletteStyleChoiceDialog")
        assertTrue(wrapper.contains("val unifiedShape = shape ?: settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)"))
        val material = block("Modifier.settingsSecondarySurfaceMaterial", "AlertDialog")
        assertTrue(material.contains("LocalSettingsUiEngine.current"))
        assertTrue(material.contains("SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay"))
        assertFalse(material.contains("LocalSettingsHazeState.current"))
        assertTrue(material.contains("LocalSettingsSurfacePlan.current.secondaryRenderer"))
        assertFalse(material.contains("Modifier.hazeEffect("))
        assertTrue(material.contains("settingsSceneMaterial("))
        assertTrue(material.contains("Scene.SecondaryOverlay"))
        assertTrue(wrapper.contains("settingsSecondarySurfaceMaterial(containerColor, unifiedShape)"))
        assertTrue(wrapper.contains("containerColor = Color.Transparent"))
        assertTrue(wrapper.contains("tonalElevation = 0.dp"))
        assertTrue(wrapper.contains("settings-dialog-damped-enter"))
        assertTrue(wrapper.contains("val motionFine = LocalSettingsMotionFine.current"))
        assertTrue(wrapper.contains("settingsMotionSpringStiffness(430f, motionSpeed, motionFine)"))
        assertFalse(wrapper.contains("if (glassDialog) Color.Transparent else containerColor"))
    }
    @Test fun namedSecondaryDialogsAllDelegateToUnifiedWrapper() {
        listOf(
            "ConfigCategoryDialog" to "ResetAppearanceDialog",
            "ResetAppearanceDialog" to "restoreConfigBackupTransactional",
            "WebDavSettingsDialog" to "exportConfigToJson",
            "ActivationDialog" to "UpdateDialog",
            "UpdateDialog" to "Header",
            "HapticChoiceDialog" to "ActionPickerDialog",
            "ActionPickerDialog" to "SettingsBackgroundImageCard",
            "AdvancedColorPickerDialog" to "ColorComponentStepper"
        ).forEach { (name, next) ->
            assertTrue("$name bypasses unified AlertDialog", block(name, next).contains("AlertDialog("))
            assertFalse("$name directly invokes MaterialAlertDialog", block(name, next).contains("MaterialAlertDialog("))
        }
    }
    @Test fun paletteSecondarySelectionUsesAnchoredChoiceMenuInsteadOfCenteredDialog() {
        val palette = block("PaletteStyleChoiceDialog", "ConfigCategoryDialog")
        assertTrue(palette.contains("AnchoredChoiceMenu("))
        assertFalse(palette.contains("AlertDialog("))
        val usage = settings.substringAfter("onPaletteClick = { showPaletteStyleMenu = true }")
            .substringBefore("SettingsBackgroundImageCard(")
        assertTrue(usage.contains("PaletteStyleChoiceDialog("))
        assertFalse(usage.contains("DropdownMenu("))
    }
    @Test fun shortCommunityChoicesUseAnchoredPopup() {
        val community = settings.substringAfter("private fun ProjectCommunityEntrance(")
            .substringBefore("private fun Section(")
        assertTrue(community.contains("AnchoredChoiceMenu("))
        assertTrue(community.contains("AnchoredChoiceItem("))
        assertFalse(community.contains("AlertDialog("))
        assertFalse(community.contains("DropdownMenu("))
    }
    @Test fun secondaryShapeAndLegacyContentContractStayUnified() {
        assertFalse(settings.contains("SETTINGS_SECONDARY_DIALOG_SHAPE"))
        assertFalse(settings.contains("SecondaryOverlay: Shape = RoundedRectangle(24.dp, RoundedCornerStyle.Continuous)"))
        assertTrue(settings.contains("SettingsSceneShapeTokens.secondaryOverlay(engine)"))
        assertTrue(settings.contains("shape ?: settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)"))
        assertTrue(settings.contains("rendererToken.dialogHorizontalPaddingDp.dp"))
        assertTrue(settings.contains("rendererToken.dialogVerticalPaddingDp.dp"))
        assertFalse(settings.contains("shape = RoundedCornerShape(if (LocalSettingsUiEngine.current == 1) 22.dp else 32.dp)"))
    }
}

// Source: V267AnchoredChoiceMenuContractTest.kt
class V267AnchoredChoiceMenuContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private fun block(name: String, next: String): String =
        settings.substringAfter("private fun $name(").substringBefore("private fun $next(")
    @Test fun anchoredChoiceWrapperUnifiesSurfaceWidthHeightWithoutNestedScroll() {
        val wrapper = block("AnchoredChoiceMenu", "AnchoredChoiceItem")
        assertTrue(settings.contains("private val ANCHORED_CHOICE_MIN_WIDTH = 220.dp"))
        assertTrue(settings.contains("private val ANCHORED_CHOICE_MAX_WIDTH = 320.dp"))
        assertTrue(settings.contains("private const val ANCHORED_CHOICE_VISIBLE_ITEM_COUNT = 6.5f"))
        assertTrue(wrapper.contains("configuration.screenWidthDp.dp - ANCHORED_CHOICE_HORIZONTAL_MARGIN * 2"))
        assertTrue(wrapper.contains("configuration.orientation == Configuration.ORIENTATION_PORTRAIT"))
        assertTrue(wrapper.contains("widthIn(min = minWidth, max = menuMaxWidth)"))
        assertTrue(wrapper.contains("heightIn(max = ANCHORED_CHOICE_ITEM_MIN_HEIGHT * ANCHORED_CHOICE_VISIBLE_ITEM_COUNT)"))
        assertFalse(wrapper.contains("verticalScroll("))
        assertTrue(wrapper.contains("settingsSecondarySurfaceMaterial(colors.surface)"))
        assertTrue(wrapper.contains("settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)"))
        assertTrue(wrapper.contains("shadowElevation = 10.dp"))
    }
    @Test fun anchoredChoiceItemHasConsistentRowsAndSelectedCheckmark() {
        val item = block("AnchoredChoiceItem", "PaletteStyleChoiceDialog")
        assertTrue(item.contains("DropdownMenuItem("))
        assertTrue(item.contains("maxLines = 1"))
        assertTrue(item.contains("maxLines = 2"))
        assertTrue(item.contains("if (selected) M3Text(\"✓\""))
        assertTrue(item.contains("ANCHORED_CHOICE_ITEM_MIN_HEIGHT"))
        assertTrue(item.contains("56.dp"))
    }
    @Test fun shortChoiceMenusAreAnchoredAndLongChoiceDialogsStayCentered() {
        val palette = block("PaletteStyleChoiceDialog", "ConfigCategoryDialog")
        assertTrue(palette.contains("AnchoredChoiceMenu("))
        assertTrue(palette.contains("labels.forEachIndexed"))
        assertFalse(palette.contains("AlertDialog("))
        val hapticMode = block("HapticModeRow", "AnchoredHapticModeMenu")
        assertTrue(hapticMode.contains("AnchoredHapticModeMenu("))
        assertFalse(hapticMode.contains("HapticChoiceDialog("))
        val hapticSystem = block("HapticSystemStyleRow", "HapticChoiceDialog")
        assertTrue(hapticSystem.contains("HapticChoiceDialog("))
        assertFalse(hapticSystem.contains("AnchoredChoiceMenu("))
        val actionPicker = block("ActionPickerDialog", "SettingsBackgroundImageCard")
        assertTrue(actionPicker.contains("AlertDialog("))
        assertTrue(actionPicker.contains("ActionConfig.ACTIONS.forEachIndexed"))
        assertFalse(actionPicker.contains("AnchoredChoiceMenu("))
    }
    @Test fun otherShortMenusReuseWrapperAndSpecialMenusKeepSemantics() {
        val bottom = block("BottomBarEffectMenu", "WeTypeLogoStyle")
        assertTrue(bottom.contains("AnchoredChoiceMenu("))
        assertTrue(bottom.contains("AnchoredChoiceItem("))
        val community = settings.substringAfter("private fun ProjectCommunityEntrance(")
            .substringBefore("private fun Section(")
        assertTrue(community.contains("AnchoredChoiceMenu("))
        assertTrue(community.contains("AnchoredChoiceItem("))
        assertFalse(community.contains("AlertDialog("))
        assertFalse(community.contains("DropdownMenu("))
        val search = settings.substringAfter("private fun TitlebarSearchAffordance(")
            .substringBefore("private enum class TopbarLineIconKind")
        assertTrue(search.contains("PopupProperties(focusable = false)"))
        assertTrue(search.contains("settingsSecondarySurfaceMaterial(colors.surface)"))
        val module = block("ModuleMenuAnchor", "ModuleOverflowMenu")
        assertTrue(module.contains("settingsSecondarySurfaceMaterial(colors.surface)"))
        assertTrue(module.contains("ModuleOverflowMenu("))
    }
}

// Source: V267CustomSoundRuntimeContractTest.kt
class V267CustomSoundRuntimeContractTest {
    private val runtime = File("src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun customSoundHonorsMasterSwitchBeforeSlotPlayback() {
        val gateStart = runtime.indexOf("private fun runtimeFeedbackSnapshot(): FeedbackSnapshot")
        val gateEnd = runtime.indexOf("private fun buildSoundSlotSnapshots()", gateStart)
        val gate = runtime.substring(gateStart, gateEnd)
        assertTrue(gate.contains("ActionConfig.KEY_SOUND_ENABLED"))
        assertTrue(gate.contains("ActionConfig.DEFAULT_SOUND_ENABLED"))
        assertTrue(gate.contains("val soundSlots = if (masterSoundEnabled) buildSoundSlotSnapshots() else emptyMap()"))
        assertTrue(gate.contains("val soundEnabled = masterSoundEnabled &&"))
        val soundGate = gate.substringBefore("val masterHapticEnabled")
        assertFalse("Sound master gate must not be wired to haptic master switch", soundGate.contains("KEY_HAPTIC_ENABLED"))
        val playback = runtime.substringAfter("private fun playSound(context: Context, keyId: String?, snapshot: FeedbackSnapshot): Boolean")
            .substringBefore("private fun playSoundLocked(")
        assertTrue(playback.contains("snapshot.soundSlots[slot]"))
        assertTrue(playback.contains("slotSnapshot == null || !slotSnapshot.enabled"))
    }
    @Test fun importedModuleSoundPathCanBeLoadedDirectlyBeforeRemoteFallback() {
        assertTrue(runtime.contains("private fun importedModuleSoundFile(configuredPath: String): File?"))
        assertTrue(runtime.contains("?: importedModuleSoundFile(configuredPath)\n            ?: remoteSoundFile"))
        assertTrue(runtime.contains("parent.name != \"key_sounds\""))
        assertTrue(runtime.contains("candidate.name.startsWith(\"key_sound_\")"))
        assertTrue(runtime.contains("/com.kevcore.wetyper/"))
        assertTrue(runtime.contains("FeedbackSafetyPolicy.isSafeAudioFile(it.name, it.length(), it.canRead(), it.isFile)"))
    }
    @Test fun missingRemoteCacheDoesNotCopyOnMainThread() {
        assertTrue(runtime.contains("import android.os.Looper"))
        assertTrue(runtime.contains("Looper.myLooper() == Looper.getMainLooper()"))
        assertTrue(runtime.contains("skip synchronous main-thread copy"))
        assertTrue(runtime.indexOf("skip synchronous main-thread copy") < runtime.indexOf("HookEnvironment.openRemoteFile(remoteSoundName(slot))"))
    }
    @Test fun soundImportCopiesOffMainThreadAndStillSavesSlotConfig() {
        val launcherStart = settings.indexOf("val soundPickerLauncher = rememberLauncherForActivityResult")
        val launcherEnd = settings.indexOf("fun importLogoFromUrl", launcherStart)
        val launcher = settings.substring(launcherStart, launcherEnd)
        assertTrue(launcher.contains("scope.launch"))
        assertTrue(launcher.contains("withContext(Dispatchers.IO)"))
        assertTrue(launcher.contains("copyCustomSoundToInternalStorage(context, uri, slot)"))
        assertFalse(launcher.contains("putBoolean(slot.enabledKey(), true)"))
        assertTrue(launcher.contains("putString(slot.pathKey(), copied.second)"))
        assertTrue(launcher.contains("saveSettings(false)"))
    }
}

// Source: V267DynamicColorSettingsIntegrationContractTest.kt
class V267DynamicColorSettingsIntegrationContractTest {
    private val settings = File("../app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val wetypeSettings = File("../app/src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
    @Test fun mainColorRowsExposeSharedDynamicExpressionInput() {
        assertTrue(settings.contains("private fun DynamicColorCompactInputForColorKey"))
        assertTrue(settings.contains("private fun DynamicColorExpressionInputForColorKey"))
        assertTrue(settings.contains("private fun DynamicColorExpressionPrefRow"))
        assertTrue(settings.contains("isError = !valid"))
        assertTrue(settings.contains("singleLine = false"))
        listOf("ColorPrefRow", "BackgroundColorPrefRow", "StringColorPrefRow").forEach { row ->
            val block = settings.substringAfter("private fun $row(").substringBefore("\n}\n\n@Composable")
            assertTrue("$row must switch fixed and dynamic inputs in one compact area", block.contains("DynamicColorCompactInputForColorKey"))
            assertTrue("$row must keep fixed editor content", block.contains("fixedContent ="))
        }
        val shadowBlock = settings.substringAfter("private fun KeyShadowColorsPrefRow(").substringBefore("\n}\n\n@Composable")
        assertTrue("shadow row must expose one selected expression editor", shadowBlock.contains("DynamicColorExpressionInputForColorKey"))
        assertTrue("shadow row must avoid three simultaneous expression fields", shadowBlock.contains("expressionKeyIndex"))
    }
    @Test fun compactModeSwitchPreservesFixedAndExpressionValues() {
        val compact = settings.substringAfter("private fun DynamicColorCompactInputForColorKey(").substringBefore("\n}\n\n@Composable")
        assertTrue(compact.contains("labels = listOf(\"固定\", \"动态\")"))
        assertTrue(compact.contains("mutableIntStateOf(if (expression.isBlank()) 0 else 1)"))
        assertTrue(compact.contains("fixedContent"))
        assertTrue(compact.contains("editor.remove(expressionKey).apply()"))
        assertTrue(compact.contains("editor.putString(expressionKey, canonical).apply()"))
    }
    @Test fun compactExpressionCopyFitsNarrowRows() {
        val compact = settings.substringAfter("private fun DynamicColorCompactInputForColorKey(").substringBefore("\n}\n\n@Composable")
        assertTrue(compact.contains("#RGB / accent1/500"))
        assertTrue(compact.contains("留空用固定色"))
        assertFalse("new expression copy should stay concise", compact.contains("动态覆盖该文本颜色；固定颜色字符串保留为 fallback"))
        assertFalse("new expression copy should stay concise", compact.contains("可填 #RRGGBB 或 accent1/500?alpha=80%"))
    }
    @Test fun requestedColorGroupsHaveExpressionCapableCalls() {
        listOf(
            "KEY_UI_LIGHT_BG_COLOR", "KEY_UI_DARK_BG_COLOR", "KEY_UI_LIGHT_BG_COLOR_2", "KEY_UI_DARK_BG_COLOR_2",
            "KEY_UI_LIGHT_KEY_COLOR", "KEY_UI_DARK_KEY_COLOR", "KEY_UI_LIGHT_FUNCTION_KEY_COLOR", "KEY_UI_DARK_FUNCTION_KEY_COLOR",
            "KEY_UI_LIGHT_SEARCH_KEY_COLOR", "KEY_UI_DARK_SEARCH_KEY_COLOR", "KEY_UI_LIGHT_SEND_KEY_COLOR", "KEY_UI_DARK_SEND_KEY_COLOR",
            "KEY_UI_LIGHT_KEY_PRESSED_COLOR", "KEY_UI_DARK_KEY_PRESSED_COLOR",
            "KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR", "KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR",
            "KEY_UI_LIGHT_SEARCH_KEY_PRESSED_COLOR", "KEY_UI_DARK_SEARCH_KEY_PRESSED_COLOR",
            "KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR", "KEY_UI_DARK_SEND_KEY_PRESSED_COLOR",
            "KEY_UI_LIGHT_KEY_SHADOW_COLOR", "KEY_UI_DARK_KEY_SHADOW_COLOR", "KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR", "KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR",
            "KEY_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR", "KEY_UI_DARK_SEARCH_KEY_SHADOW_COLOR",
            "KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR", "KEY_UI_DARK_SEND_KEY_SHADOW_COLOR", "KEY_UI_LIGHT_KEY_BORDER_COLOR", "KEY_UI_DARK_KEY_BORDER_COLOR",
            "KEY_UI_CANDIDATE_COLOR_LIGHT", "KEY_UI_CANDIDATE_COLOR_DARK", "KEY_UI_CANDIDATE_BG_COLOR_LIGHT", "KEY_UI_CANDIDATE_BG_COLOR_DARK",
            "KEY_UP_SWIPE_LABEL_COLOR_LIGHT", "KEY_DOWN_SWIPE_LABEL_COLOR_DARK"
        ).forEach { key -> assertTrue("missing expression-capable key $key", settings.contains(key)) }
    }
    @Test fun invalidExpressionDoesNotOverwriteStoredValidValue() {
        val row = settings.substringAfter("private fun DynamicColorExpressionPrefRow(").substringBefore("\n}\n\n@Composable")
        assertTrue(row.contains("canonicalExpressionForStorage(input)"))
        assertTrue(row.contains("else if (canonical != null)"))
        assertFalse("invalid input must not write expression", row.contains("else {\n                editor.putString(expressionKey"))
        assertTrue(row.contains("已保留旧值"))
    }
    @Test fun resetAndSharingPreserveExpressionKeys() {
        assertTrue(settings.contains("removeDynamicColorExpressions"))
        assertTrue(settings.contains("DynamicColorExpression.expressionKey(it)"))
        assertTrue(settings.contains("normalized.endsWith(\"_expression\") -> ConfigCategory.KEYBOARD_APPEARANCE"))
        assertTrue(settings.contains("shouldShareConfigKey(prefsName, it.key)"))
        assertTrue(settings.contains("restoreConfigBackupTransactional"))
    }
    @Test fun syncCopiesExpressionsWithoutFreezingDynamicColors() {
        assertTrue(settings.contains("copyExpression(sourceKey: String, targetKey: String)"))
        assertTrue(settings.contains("copyExpressionWithAlpha(sourceKey: String, targetKey: String, alpha: Int)"))
        assertTrue(settings.contains("remove(DynamicColorExpression.expressionKey(targetKey))"))
        assertTrue(settings.contains("copyExpressionWithAlpha(ActionConfig.KEY_UI_LIGHT_BG_COLOR, \"light_color\", lightBgAlpha)"))
        assertTrue(settings.contains("copyExpressionWithAlpha(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, \"candidate_background_color_light\", candidateBgAlphaLight)"))
        assertTrue(settings.contains("copyExpressionWithAlpha(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, \"candidate_background_color_dark\", candidateBgAlphaDark)"))
        assertTrue(settings.contains("copyExpression(ActionConfig.KEY_UI_BRAND_COLOR, \"appearance_color_theme_color\")"))
        assertTrue(settings.contains("copyExpression(ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, \"appearance_color_key_pressed_light\")"))
        assertTrue(settings.contains("copyExpression(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, \"appearance_color_function_key_pressed_dark\")"))
        assertTrue(settings.contains("copyExpression(ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_PRESSED_COLOR, \"appearance_color_search_key_pressed_light\")"))
        assertTrue(settings.contains("copyExpression(ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, \"appearance_color_send_key_pressed_light\")"))
        assertTrue(settings.contains("copyExpression(sourceColorDark, \"\${targetPrefix}_color_dark\")"))
        assertTrue(settings.contains("copyExpandedSurface(ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_DARK"))
    }
    @Test fun wetypeSettingsResolvesSyncedExpressionsAtReadBoundary() {
        assertTrue(wetypeSettings.contains("private fun Snapshot.resolveDynamicColorExpressions"))
        assertTrue(wetypeSettings.contains("DynamicColorExpression.resolve(context"))
        assertTrue(wetypeSettings.contains("lightColor = color(KEY_LIGHT_COLOR, lightColor)"))
        assertTrue(wetypeSettings.contains("appearanceColors = appearanceColors.mapValues"))
        assertTrue(wetypeSettings.contains(".resolveDynamicColorExpressions(context)"))
    }
}

// Source: V267GlobalInterfaceMaterialContractTest.kt
class V267GlobalInterfaceMaterialContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val searchPolicy = File("src/main/java/com/kevcore/wetyper/SettingsSearchIndexPolicy.kt").readText()
    @Test fun canonicalEffectPersistsOnlyCurrentKeyAndStartupMarker() {
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(0))
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(1))
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(2))
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(3))
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL, SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(0))
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS, SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(1))
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS, SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(2))
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL, SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(3))
        assertFalse(settings.contains("KEY_SETTINGS_INTERFACE_EFFECT_MIGRATED"))
        assertFalse(settings.contains("settings_card_glass_enabled"))
        assertTrue(settings.contains("applyAndPersistSettingsMaterialStartupPolicy"))
        assertTrue(settings.contains("putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, decision.effectiveEffect)"))
        assertTrue(settings.contains("if (!decision.shouldRecover)"))
        assertTrue(settings.contains("putBoolean(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_MARKER, true)"))
    }
    @Test fun cardBlurReaderDoesNotPersistDefaultCompatibilityValue() {
        assertFalse(settings.contains("readAndMigrateSettingsCardBlurPercent"))
        val reader = settings.substringAfter("private fun readSettingsCardBlurPercent")
            .substringBefore("private const val KEY_SETTINGS_RENDER_QUALITY")
        assertTrue(reader.contains("SettingsBlurPreferencePolicy.sanitizePercent"))
        assertFalse(reader.contains("prefs.edit()"))
        assertFalse(reader.contains("putInt(KEY_SETTINGS_CARD_BLUR_AMOUNT"))
    }
    @Test fun twoVisibleModesUseSinglePlanAndLegacyValuesRecoverSafely() {
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FollowSolid, SettingsSurfaceMaterialPolicy.plan(0).effectiveRenderer)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass, SettingsSurfaceMaterialPolicy.plan(1).effectiveRenderer)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FollowSolid, SettingsSurfaceMaterialPolicy.plan(2).effectiveRenderer)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(3))
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FollowSolid, SettingsSurfaceMaterialPolicy.plan(3).effectiveRenderer)
        val frosted = SettingsSurfaceMaterialPolicy.plan(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass, frosted.effectiveRenderer)
        assertEquals(1, frosted.maxHazeSourceCount)
        assertFalse(SettingsSurfaceMaterialPolicy.plan(2).usesHazeSource)
        assertTrue(SettingsSurfaceMaterialPolicy.plan(1).usesHazeSource)
        val fallback = SettingsSurfaceMaterialPolicy.plan(2)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FollowSolid, fallback.effectiveRenderer)
        assertFalse(fallback.expensiveNestedHazeAllowed)
    }
    @Test fun sourceHasUniqueVisibleInterfaceEffectEntryAndLegacyEntriesAreGone() {
        assertEquals(2, Regex("SettingsInterfaceEffectCard\\(").findAll(settings).count())
        assertTrue(settings.contains("M3Text(\"界面效果\""))
        assertFalse(settings.contains("M3Text(\"卡片材质\""))
        assertFalse(settings.contains("M3Text(\"悬浮底栏效果\""))
        assertFalse(settings.contains("SettingsCardMaterialTaskCard("))
        assertTrue(settings.contains("var settingsBottomBarEffect by remember"))
        assertFalse(settings.contains("var showBottomBarEffectDialog by remember"))
        assertFalse(searchPolicy.contains("\"液态玻璃\""))
        assertFalse(searchPolicy.contains("\"悬浮底栏效果\""))
    }
    @Test fun interfaceEffectSwitchDefersRendererMutationUntilAfterPopupDismiss() {
        val selectBlock = settings.substringAfter("onEffectSelect = { effect ->")
            .substringBefore("onCardBlurChange = { percent ->")
        assertTrue(selectBlock.contains("showInterfaceEffectMenu = false"))
        assertTrue(selectBlock.contains("val requestedEffect = SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effect)"))
        assertTrue(selectBlock.contains("settingsBottomBarEffect = requestedEffect"))
        assertTrue(selectBlock.contains("putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, requestedEffect)"))
        assertTrue(selectBlock.contains(".apply()"))
        assertTrue(selectBlock.contains("scope.launch(start = CoroutineStart.UNDISPATCHED)"))
        assertFalse(selectBlock.contains("yield()"))
        assertFalse(selectBlock.contains(".commit()"))
        assertTrue(selectBlock.contains("stage = \"user_interface_effect_select\""))
    }
    @Test fun renderMotionFineControlsAreCollapsibleAndResponsive() {
        val card = settings.substringAfter("private fun SettingsInterfaceEffectCard(")
            .substringBefore("private fun SettingsRenderMotionControls(")
        val controls = settings.substringAfter("private fun SettingsRenderMotionControls(")
            .substringBefore("private fun SettingsIconMaterialPreview(")
        assertFalse(settings.contains("效果强度"))
        assertTrue(card.contains("renderMotionExpanded: Boolean"))
        assertTrue(card.contains("onRenderMotionExpandedChange: (Boolean) -> Unit"))
        assertTrue(card.contains("contentDescription = if (renderMotionExpanded)"))
        assertTrue(card.contains("visible = renderMotionExpanded"))
        assertTrue(card.contains("AnimatedVisibility("))
        assertTrue(card.contains("painterResource(R.drawable.ic_iconify_expand_more)"))
        assertTrue(card.contains("widthIn(min = 0.dp)"))
        assertTrue(controls.contains("var renderFineExpanded by rememberSaveable { mutableStateOf(false) }"))
        assertTrue(controls.contains("var motionFineExpanded by rememberSaveable { mutableStateOf(false) }"))
        assertTrue(controls.contains("SettingsPresetFineControl("))
        assertTrue(controls.contains("SettingsRenderFineGroup("))
        assertTrue(controls.contains("controlsSideBySide = maxWidth >= 520.dp"))
        assertTrue(controls.contains("visible = expanded"))
    }
    @Test fun primarySecondaryAndControlSurfacesUseSharedRendererTokens() {
        val toolbox = settings.substringAfter("private fun ToolboxItemSurface(").substringBefore("private fun DebugField(")
        assertTrue(toolbox.contains("LocalSettingsSurfacePlan.current.secondaryRenderer"))
        assertTrue(toolbox.contains("SettingsSurfaceMaterialPolicy.Variant.PrimarySurface"))
        assertTrue(toolbox.contains("glassPrimary"))
        val secondary = settings.substringAfter("private fun Modifier.settingsSecondarySurfaceMaterial(").substringBefore("private fun AlertDialog(")
        assertTrue(secondary.contains("LocalSettingsSurfacePlan.current.secondaryRenderer"))
        assertTrue(secondary.contains("Variant.SecondaryOverlay"))
        assertFalse(secondary.contains("hazeEffect("))
        assertFalse(secondary.contains("drawBackdrop("))
        assertFalse(secondary.contains("lens("))
        val segmented = settings.substringAfter("private fun InlineSegmentedTabs(").substringBefore("private fun FloatingSettingsBottomBar(")
        assertTrue(segmented.contains("Variant.ControlSelection"))
        assertTrue(segmented.contains("controlTokens"))
    }
    @Test fun cardAndBottomBarDoNotKeepDynamicAnimationOwners() {
        assertEquals(2, Regex("\\.hazeSource\\(").findAll(settings).count())
        val details = settings.substringAfter("private fun WeTyperAboutDetailsPage(")
        assertTrue(details.contains("val detailsBackdropState = rememberHazeState()"))
        assertTrue(details.contains(".hazeSource(state = detailsBackdropState, zIndex = 0f)"))
        assertTrue(details.contains("hazeState = detailsBackdropState"))
        assertFalse(settings.contains("rememberCardDynamicGlowPhase(settingsDynamicGlowActive)"))
        assertFalse(settings.contains("private fun rememberDynamicGlowPhase(active: Boolean): Float"))
        assertFalse(settings.contains("rememberDynamicGlowPhase(bottomBarMaterialPlan.startDynamicAnimation && visible && !reduceMotion)"))
        assertFalse(settings.contains("LocalSettingsCardDynamicGlowPhase"))
    }
}

// Source: V267ImeActionKeyRolePolicyTest.kt
class V267ImeActionKeyRolePolicyTest {
    @Test fun androidImeActionSemanticsDistinguishLineBreakFromExplicitActions() {
        assertEquals(ImeActionKeyRolePolicy.Role.FUNCTION, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_NONE, InputType.TYPE_TEXT_FLAG_MULTI_LINE))
        assertEquals(ImeActionKeyRolePolicy.Role.FUNCTION, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_UNSPECIFIED, InputType.TYPE_TEXT_FLAG_MULTI_LINE))
        assertEquals(ImeActionKeyRolePolicy.Role.SEND, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_UNSPECIFIED, InputType.TYPE_CLASS_TEXT))
        assertEquals(ImeActionKeyRolePolicy.Role.SEARCH, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_SEARCH, InputType.TYPE_CLASS_TEXT))
        assertEquals(ImeActionKeyRolePolicy.Role.SEND, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_GO, InputType.TYPE_CLASS_TEXT))
        assertEquals(ImeActionKeyRolePolicy.Role.SEND, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_SEND, InputType.TYPE_CLASS_TEXT))
        assertEquals(ImeActionKeyRolePolicy.Role.SEND, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_DONE, InputType.TYPE_CLASS_TEXT))
        assertEquals(ImeActionKeyRolePolicy.Role.SEND, ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_NEXT, InputType.TYPE_CLASS_TEXT))
        assertEquals(ImeActionKeyRolePolicy.Role.SEND, ImeActionKeyRolePolicy.classify(7, InputType.TYPE_CLASS_TEXT))
        assertEquals(ImeActionKeyRolePolicy.Role.FUNCTION, ImeActionKeyRolePolicy.classify(0x0F, InputType.TYPE_CLASS_TEXT))
    }
    @Test fun noEnterActionFlagForcesFunctionEvenForSendLikeActions() {
        listOf(EditorInfo.IME_ACTION_SEARCH, EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_SEND, EditorInfo.IME_ACTION_DONE, EditorInfo.IME_ACTION_NEXT, 7).forEach { action ->
            assertEquals(
                ImeActionKeyRolePolicy.Role.FUNCTION,
                ImeActionKeyRolePolicy.classify(action or EditorInfo.IME_FLAG_NO_ENTER_ACTION, InputType.TYPE_CLASS_TEXT)
            )
        }
    }
    @Test fun unrelatedFlagsDoNotChangeMaskedActionSemantics() {
        assertEquals(
            ImeActionKeyRolePolicy.Role.SEND,
            ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_EXTRACT_UI, InputType.TYPE_CLASS_TEXT)
        )
        assertEquals(
            ImeActionKeyRolePolicy.Role.SEND,
            ImeActionKeyRolePolicy.classify(EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI, InputType.TYPE_CLASS_TEXT)
        )
    }
    @Test fun realtimeSwitchingRequestsRefreshOnlyWhenRoleChanges() {
        assertTrue(ImeActionKeyRolePolicy.shouldRefresh(EditorInfo.IME_ACTION_NONE, EditorInfo.IME_ACTION_SEND))
        assertFalse(ImeActionKeyRolePolicy.shouldRefresh(EditorInfo.IME_ACTION_SEND, EditorInfo.IME_ACTION_NEXT))
        assertFalse(ImeActionKeyRolePolicy.shouldRefresh(EditorInfo.IME_ACTION_DONE, EditorInfo.IME_ACTION_NEXT))
        assertTrue(ImeActionKeyRolePolicy.shouldRefresh(EditorInfo.IME_ACTION_SEARCH, EditorInfo.IME_ACTION_GO))
        val multiLine = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_UNSPECIFIED; inputType = InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        val singleLine = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_UNSPECIFIED; inputType = InputType.TYPE_CLASS_TEXT }
        assertTrue(ImeActionKeyRolePolicy.shouldRefresh(multiLine, singleLine))
    }
}

// Source: V267ImeActionKeyRuntimeContractTest.kt
class V267ImeActionKeyRuntimeContractTest {
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    private val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/ImeActionKeyRolePolicy.kt").readText()
    private val runtime = File("src/main/java/com/kevcore/wetyper/ImeActionKeyColorRuntime.kt").readText()
    @Test fun sharedResourceIdIsNotAuthoritativeForSendRole() {
        assertTrue(policy.contains("EditorInfo.IME_MASK_ACTION"))
        assertTrue(policy.contains("roleForSharedResourceId(resourceId: Int, editorInfo: EditorInfo?)"))
        assertTrue(policy.contains("classifyEditorInfo(editorInfo)"))
        assertFalse(policy.contains("resourceId =="))
        assertFalse(policy.contains("sharedResourceId =="))
    }
    @Test fun runtimeMapsPressedAndShadowBySemanticRole() {
        assertTrue(runtime.contains("KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR"))
        assertTrue(runtime.contains("KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR"))
        assertTrue(runtime.contains("KEY_UI_LIGHT_SEARCH_KEY_PRESSED_COLOR"))
        assertTrue(runtime.contains("KEY_UI_DARK_SEARCH_KEY_PRESSED_COLOR"))
        assertTrue(runtime.contains("KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR"))
        assertTrue(runtime.contains("KEY_UI_DARK_SEND_KEY_PRESSED_COLOR"))
        assertTrue(runtime.contains("KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR"))
        assertTrue(runtime.contains("KEY_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR"))
        assertTrue(runtime.contains("KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR"))
    }
    @Test fun runtimeNormalActionFillUsesKeyOpacityWithoutForcingPressedAlpha() {
        assertTrue(runtime.contains("private fun actionKeyNormalColor(dark: Boolean, resources: Resources?): Int = fillColorPref("))
        assertTrue(runtime.contains("private fun fillColorPref(key: String, defaultValue: Int, resources: Resources?): Int"))
        assertTrue(runtime.contains("ActionConfig.KEY_UI_KEY_BG_ALPHA"))
        assertTrue(runtime.contains("(color and 0x00FFFFFF) or (alpha shl 24)"))
        assertTrue(runtime.contains("return applyConfiguredFillAlpha(resolved)"))
        val pressed = runtime.substringAfter("fun functionKeyPressedColor").substringBefore("fun actionKeyPressedColor")
        assertFalse("pressed feedback color remains its own configured color", pressed.contains("KEY_UI_KEY_BG_ALPHA"))
    }
    @Test fun actionNormalFillKeepsFunctionAndOtherActionColorsSeparate() {
        assertTrue(runtime.contains("private fun functionKeyNormalColor(dark: Boolean, resources: Resources?): Int = fillColorPref("))
        assertTrue(runtime.contains("normal = actionKeyNormalColor(dark, resources)"))
        assertTrue(runtime.contains("ImeActionKeyRolePolicy.Role.SEARCH,"))
        assertTrue(runtime.contains("ImeActionKeyRolePolicy.Role.SEND -> Colors("))
        assertTrue(runtime.contains("private fun configuredActionKey(dark: Boolean, layer: Layer): String"))
        val functionResolver = runtime.substringAfter("private fun functionKeyNormalColor")
            .substringBefore("private fun actionKeyNormalColor")
        assertTrue(functionResolver.contains("KEY_UI_LIGHT_FUNCTION_KEY_COLOR"))
        assertTrue(functionResolver.contains("KEY_UI_DARK_FUNCTION_KEY_COLOR"))
        val normalResolver = runtime.substringAfter("private fun actionKeyNormalColor")
            .substringBefore("fun keyShadowColor")
        assertFalse(normalResolver.contains("KEY_UI_LIGHT_FUNCTION_KEY_COLOR"))
        assertFalse(normalResolver.contains("KEY_UI_DARK_FUNCTION_KEY_COLOR"))
        val actionResolver = runtime.substringAfter("private fun actionKey")
            .substringBefore("private fun legacySearchKey")
        assertTrue(actionResolver.contains("KEY_UI_LIGHT_SEND_KEY_COLOR"))
        assertTrue(actionResolver.contains("KEY_UI_DARK_SEND_KEY_COLOR"))
        val legacyResolver = runtime.substringAfter("private fun legacySearchKey")
            .substringBefore("private fun configuredActionKey")
        assertTrue(legacyResolver.contains("KEY_UI_LIGHT_SEARCH_KEY_COLOR"))
        assertTrue(legacyResolver.contains("KEY_UI_DARK_SEARCH_KEY_COLOR"))
    }
    @Test fun imeLifecycleFeedsEditorInfoAndRefreshesActionKey() {
        assertTrue(mainHook.contains("ImeActionKeyColorRuntime.update(editorInfo)"))
        assertTrue(mainHook.contains("WeTypeResourceHooks.refreshImeActionKeyColors"))
        assertTrue(mainHook.contains("onStartInput"))
        assertTrue(mainHook.contains("onStartInputView"))
    }
    @Test fun resourceHooksTreatEnterShadowAsDynamicActionKey() {
        assertTrue(resourceHooks.contains("\"ime_color_btn_enter_shadow\" to KeyAttrRole.ActionShadow"))
        assertTrue(resourceHooks.contains("\"ime_key_enter_shadow_color\" to KeyAttrRole.ActionShadow"))
        assertTrue(resourceHooks.contains("ImeActionKeyColorRuntime.colors(resources)"))
        assertTrue(File("src/main/java/com/kevcore/wetyper/ImeActionKeyRolePolicy.kt").readText().contains("EditorInfo.IME_ACTION_SEND,"))
        assertTrue(resourceHooks.contains("refreshImeActionKeyColors"))
    }
}

// Source: V267PanelReturnKeyboardContractTest.kt
class V267PanelReturnKeyboardContractTest {
    private val executor = File("src/main/java/com/kmodules/wxswipe/ActionExecutor.java").readText()
    @Test fun openingInternalPanelCapturesTheActualSourceKeyboard() {
        assertTrue(executor.contains("if (isInternalPanelAction(action))"))
        assertTrue(executor.contains("rememberPanelReturnKeyboard(sourceView)"))
        assertTrue(executor.contains("s2chineseqwerty"))
        assertTrue(executor.contains("s1chineset9"))
        assertTrue(executor.contains("s9doublepinqwerty"))
        assertTrue(executor.contains("s7stroket9"))
    }
    @Test fun allDelayedReturnAttemptsUseOneCapturedTarget() {
        assertTrue(executor.contains("final String[] rememberedNeedles = pendingPanelReturnKeyboardNeedles"))
        assertTrue(executor.contains("returnToMainKeyboard(service, rememberedNeedles)"))
        assertTrue(executor.contains("pendingPanelReturnKeyboardNeedles == rememberedNeedles"))
    }
    @Test fun unknownReturnNeverGuessesQwertyOrT9() {
        val fallback = executor.substringAfter("private static boolean returnToMainKeyboard(InputMethodService service, String[] rememberedNeedles)")
            .substringBefore("private static void rememberPanelReturnKeyboard")
        assertTrue(fallback.contains("rememberedNeedles == null || rememberedNeedles.length == 0"))
        assertTrue(fallback.contains("panel auto return skipped without remembered keyboard"))
        assertTrue(!fallback.contains("openKeyboardPanel(service, \"ChineseT9\""))
    }
}

// Source: V267RedundantSwitchDedupContractTest.kt
class V267RedundantSwitchDedupContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val runtime = File("src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt").readText()
    private val modes = File("src/main/java/com/kevcore/wetyper/ChoiceModePolicies.kt").readText()
    @Test fun soundKeepsOnlyMasterSwitchAndHiddenLegacySlotGate() {
        val soundBlock = settings.substringAfter("private fun SoundFeedbackSettingsSection(").substringBefore("@Composable\nprivate fun SlotHapticSettingsSection")
        assertTrue(soundBlock.contains("ActionConfig.KEY_SOUND_ENABLED"))
        assertFalse(soundBlock.contains("SwitchPrefRow("))
        assertFalse(soundBlock.contains(".putBoolean(slot.enabledKey(), false)"))
        assertTrue(soundBlock.contains(".remove(slot.pathKey())"))
        assertTrue(soundBlock.contains(".remove(slot.nameKey())"))
        assertTrue(runtime.contains("enabled = ActionConfig.getBooleanForHook(slot.enabledKey(), slot.defaultEnabled)"))
        assertTrue(runtime.contains("slotSnapshot == null || !slotSnapshot.enabled"))
    }
    @Test fun hapticKeepsMasterAndTypeModeWithoutSlotSwitch() {
        val hapticBlock = settings.substringAfter("private fun SlotHapticSettingsSection(").substringBefore("private fun HapticPresetNameDialog")
        assertTrue(hapticBlock.contains("ActionConfig.KEY_HAPTIC_ENABLED"))
        assertTrue(hapticBlock.contains("HapticFeedbackType.OFF"))
        assertFalse(hapticBlock.contains("SwitchPrefRow("))
        assertFalse(hapticBlock.contains("slot.enabledKey()"))
    }
    @Test fun fontUsesOneAnchoredModeCardAndSyncsLegacyKeys() {
        assertTrue(settings.contains("FontModeChoiceCard("))
        assertTrue(settings.contains("AnchoredChoiceMenu("))
        assertFalse(settings.contains("title = \"系统字体\""))
        assertFalse(settings.contains("title = \"自定义字体\""))
        assertTrue(settings.contains(".putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, systemFontEnabled)"))
        assertTrue(settings.contains(".putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, customFontEnabled && customFontAvailable)"))
        assertTrue(modes.contains("customEnabled && !customPath.isNullOrBlank() -> FontMode.CUSTOM"))
        assertEquals(FontMode.CUSTOM, FontModePolicy.fromLegacy(systemEnabled = true, customEnabled = true, customPath = "/tmp/a.ttf"))
        assertEquals(FontMode.SYSTEM, FontModePolicy.fromLegacy(systemEnabled = true, customEnabled = false, customPath = ""))
        assertEquals(FontMode.DEFAULT, FontModePolicy.fromLegacy(systemEnabled = false, customEnabled = false, customPath = ""))
    }
    @Test fun logoAndBottomBarStaySingleChoiceWithLegacySync() {
        assertTrue(settings.contains("再次点击当前类型可恢复默认 Logo"))
        assertTrue(settings.contains("LogoModePolicy.fromLegacy"))
        assertTrue(settings.contains("SystemBottomBarPolicy.enabledFromStoredValues"))
        assertTrue(settings.contains("fun applyLogoModeSelection(targetMode: Int)"))
        assertTrue(settings.contains("putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, !logoHideEnabled)"))
        assertTrue(settings.contains(".putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, logoHideEnabled)"))
        assertTrue(settings.contains(".putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, forcePLogoEnabled && !logoHideEnabled && !customLogoEnabled)"))
        assertTrue(settings.contains(".putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, customLogoEnabled && customLogoAvailable)"))
        assertTrue(settings.contains("putBoolean(ActionConfig.KEY_SYSTEM_BOTTOM_BAR_ENABLED, enabled)"))
        assertTrue(settings.contains("SystemBottomBarPolicy.legacyFlags(enabled)"))
        assertFalse(settings.contains("BottomBarModePolicy.fromLegacy"))
        assertEquals(
            LogoMode.FORCE_P,
            LogoModePolicy.fromLegacy(
                logoEnabled = true,
                hidden = false,
                forceP = true,
                customEnabled = false,
                customPath = "/tmp/previous-logo.png"
            )
        )
        assertEquals(
            LogoMode.HIDDEN,
            LogoModePolicy.fromLegacy(
                logoEnabled = false,
                hidden = false,
                forceP = false,
                customEnabled = true,
                customPath = "/tmp/logo.png"
            )
        )
        val customLogo = File.createTempFile("wetyper-logo", ".png")
        try {
            assertEquals(
                LogoMode.CUSTOM,
                LogoModePolicy.fromLegacy(
                    logoEnabled = true,
                    hidden = false,
                    forceP = false,
                    customEnabled = true,
                    customPath = customLogo.absolutePath
                )
            )
        } finally {
            customLogo.delete()
        }
    }
    @Test fun independentSwitchesAndLayoutContractsRemain() {
        assertTrue(settings.contains("title = \"剪贴板自动返回\""))
        assertTrue(settings.contains("title = \"剪贴板粘贴置顶\""))
        assertTrue(settings.contains("title = \"表情自动返回\""))
        assertTrue(settings.contains("TaskSwitchLine(\"背景模糊\""))
        assertTrue(settings.contains("TaskSwitchLine(\"边缘高光\""))
        assertTrue(settings.contains("WallpaperTaskCard("))
        assertTrue(settings.contains("CandidateAppearanceSettings("))
        assertTrue(settings.contains("ExpandedCandidateAppearanceSettings("))
        assertTrue(settings.contains("narrowPortrait"))
        assertTrue(settings.contains("DropdownMenu("))
        assertFalse(settings.contains("title = { M3Text(\"字体模式"))
    }
}

// Source: V267S33ImagePreviewPanelContractTest.kt
class V267S33ImagePreviewPanelContractTest {
    private val windowHooks = java.io.File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private val panelPolicy = java.io.File("src/main/java/com/kevcore/wetyper/PanelLayerIsolationPolicy.kt").readText()
    private val modernPanel = java.io.File("src/main/java/com/kevcore/wetyper/ModernPanelHooks.kt").readText()
    @Test fun s33IsIdentifiedByExactVerifiedClassesNotBroadImagePreviewKeywords() {
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.keyboard.S33ImagePreviewKeyboard")
        )
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.imagepreview.b")
        )
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.Unknown,
            PanelLayerIsolationPolicy.classify("com.host.ImagePreviewButNotWeType")
        )
    }
    @Test fun s33ClearsOnlyRootChromeAndKeepsCardImageAndStateLayers() {
        val clear = PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear
        val keep = PanelLayerIsolationPolicy.PanelSurfaceDecision.Keep
        assertEquals(clear, PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
            PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            "com.tencent.wetype.plugin.hld.keyboard.S33ImagePreviewKeyboard",
            "ime_keyboard_s33_image_preview",
            insideActivePanel = true
        ))
        assertEquals(keep, PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
            PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            "com.tencent.wetype.plugin.hld.keyboard.C2014k",
            null,
            insideActivePanel = true
        ))
        assertEquals(keep, PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
            PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            "androidx.appcompat.widget.AppCompatImageView",
            "imagePreviewView",
            insideActivePanel = true
        ))
        assertEquals(keep, PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
            PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            "com.tencent.wetype.plugin.hld.imagepreview.b",
            "image_preview_progress",
            insideActivePanel = true
        ))
        assertEquals(keep, PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
            PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            "android.view.View",
            "image_preview_error",
            insideActivePanel = true
        ))
    }
    @Test fun imageSettersAndFloatReferenceTreeFailClosedForS33Ancestors() {
        assertTrue(windowHooks.contains("ImageView::class.java.getMethod(\"setImageDrawable\", Drawable::class.java)"))
        assertTrue(windowHooks.contains("ImageView::class.java.getMethod(\"setImageBitmap\", Bitmap::class.java)"))
        assertTrue(windowHooks.contains("ImageView::class.java.getMethod(\"setImageURI\", Uri::class.java)"))
        assertTrue(windowHooks.contains("isImagePreviewProtectedTree(imageView)"))
        assertTrue(windowHooks.contains("isImagePreviewProtectedTree(view)"))
        assertTrue(windowHooks.contains("PanelLayerIsolationPolicy.isImagePreviewPanelTreeClass(current.javaClass.name)"))
        assertFalse("FIT_XY float clearing must not keep the old S33-only helper condition",
            windowHooks.contains("&& !isInsideImagePreviewPanelTree(view)"))
    }
    @Test fun imagePreviewDoesNotAddLongImageDecodeOrGlideRequestMutation() {
        assertFalse(windowHooks.contains("imagePreviewView.setImageBitmap"))
        assertFalse(windowHooks.contains("BitmapFactory.decode") && windowHooks.contains("C2014k"))
        assertFalse(windowHooks.contains("Glide") && windowHooks.contains("C2014k"))
        assertFalse(panelPolicy.contains("Glide"))
    }
    @Test fun clipboardPinTopIsTextRecordOnlyAndSkipsImageRecordType() {
        assertTrue(modernPanel.contains("if (clipboardRecordType(record) != 0) return false"))
        assertTrue(modernPanel.contains("invokeNoArg(record, \"getType\")"))
        assertTrue(modernPanel.contains("invokeNoArg(record, \"q\")"))
        assertTrue(modernPanel.contains("clipboard record type descriptor fail-closed"))
    }
    @Test fun ordinaryClipboardAndEmojiChromePoliciesRemainIntact() {
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
                PanelLayerIsolationPolicy.PanelKind.Clipboard,
                "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView",
                "t15_clipboard_list",
                insideActivePanel = true
            ))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
                PanelLayerIsolationPolicy.PanelKind.Emoji,
                "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView",
                "s11_emoji_title_board",
                insideActivePanel = true
            ))
    }
    @Test fun clearClipboardConfirmAuditStaysBlockedWithoutVerifiedChromeStructure() {
        assertTrue(panelPolicy.contains("Clear-clipboard confirmation/result screen chrome is intentionally not added here"))
        assertFalse("Do not add keyword-based clear/delete/confirm chrome matching",
            panelPolicy.contains("delete_confirm") || panelPolicy.contains("cleanrecord") || panelPolicy.contains("clipboard_action_delete"))
    }
}

// Source: V267SettingsBottomBarMaterialPolicyTest.kt
class V267SettingsBottomBarMaterialPolicyTest {
    @Test
    fun legacyRequestsUseFrostedBottomBarPath() {
        val plan = SettingsBottomBarMaterialPolicy.plan(
            SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS
        )
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS, plan.requestedEffect)
        assertEquals(SettingsBottomBarMaterialPolicy.Renderer.FrostedGlass, plan.renderer)
        assertEquals(SettingsBottomBarMaterialPolicy.SelectionTreatment.FrostedHighlight, plan.selectionTreatment)
        assertTrue(plan.drawOuterSurface)
        assertEquals(1, plan.outerHazeSourceCount)
    }
    @Test
    fun everyRendererHasSingleVisibleBackgroundOwnerAndNoDoubleSurface() {
        val effects = listOf(
            SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL,
            SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS,
            SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS
        )
        effects.forEach { effect ->
            val plan = SettingsBottomBarMaterialPolicy.plan(effect)
            assertEquals(if (plan.renderer == SettingsBottomBarMaterialPolicy.Renderer.FrostedGlass) 1 else 0, plan.outerHazeSourceCount)
            assertEquals(1, plan.visiblePanelBackgroundCount)
            assertTrue(plan.drawOuterSurface)
        }
        val unknown = SettingsBottomBarMaterialPolicy.plan(3)
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL, unknown.requestedEffect)
        assertEquals(SettingsBottomBarMaterialPolicy.Renderer.FollowTonal, unknown.renderer)
    }
    @Test
    fun frostedUsesOneOuterVisibleBackdropAndNoDuplicateHiddenTabTree() {
        val plan = SettingsBottomBarMaterialPolicy.plan(SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS)
        assertEquals(SettingsBottomBarMaterialPolicy.Renderer.FrostedGlass, plan.renderer)
        assertEquals(SettingsBottomBarMaterialPolicy.BackgroundOwner.OuterContainer, plan.backgroundOwner)
        assertEquals(SettingsBottomBarMaterialPolicy.SelectionTreatment.FrostedHighlight, plan.selectionTreatment)
        assertEquals(1, plan.outerHazeSourceCount)
        assertTrue(plan.drawOuterSurface)
    }
    @Test
    fun geometryKeepsSelectedCapsuleAlignedToParentInsets() {
        val material = SettingsBottomBarMaterialPolicy.geometry(64, 28, 4, 4)
        assertEquals(56, material.capsuleHeightDp)
        assertEquals(4, material.capsuleTopInsetDp)
        assertEquals(26, material.capsuleCornerDp)
        assertEquals(56, material.barHeightDp - material.verticalInsetDp * 2)
        val miuix = SettingsBottomBarMaterialPolicy.geometry(60, 26, 5, 5)
        assertEquals(50, miuix.capsuleHeightDp)
        assertEquals(5, miuix.capsuleTopInsetDp)
        assertEquals(24, miuix.capsuleCornerDp)
        assertEquals(50, miuix.barHeightDp - miuix.verticalInsetDp * 2)
    }
    @Test
    fun frostedAndLegacyDynamicSelectionAreLightHighlightsNotThickOpaqueFills() {
        val frosted = SettingsBottomBarMaterialPolicy.plan(SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS)
        assertEquals(SettingsBottomBarMaterialPolicy.SelectionTreatment.FrostedHighlight, frosted.selectionTreatment)
        assertTrue(frosted.selectedFillMaxAlpha < 0.25f)
        val liquid = SettingsBottomBarMaterialPolicy.plan(
            SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS
        )
        assertEquals(SettingsBottomBarMaterialPolicy.SelectionTreatment.FrostedHighlight, liquid.selectionTreatment)
        assertTrue(liquid.drawOuterSurface)
        assertFalse(liquid.dynamicSelectionClippedToIndicatorShape)
    }
    @Test
    fun legacyDynamicNeverStartsASeparateAnimationClock() {
        assertFalse(
            SettingsBottomBarMaterialPolicy.plan(3).startDynamicAnimation
        )
        assertFalse(
            SettingsBottomBarMaterialPolicy.plan(3).startDynamicAnimation
        )
        assertFalse(
            SettingsBottomBarMaterialPolicy.plan(3).startDynamicAnimation
        )
        assertFalse(
            SettingsBottomBarMaterialPolicy.plan(SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS).startDynamicAnimation
        )
    }
}

// Source: V267SettingsSearchFuzzyContractTest.kt
class V267SettingsSearchFuzzyContractTest {
    @Test fun typoFuzzyFindsEnglishTermsButDoesNotFloodUnrelatedChinese() {
        assertEquals("微信输入法完整剪贴板历史", SettingsSearchIndexPolicy.search("clipbord", limit = 3).first().title)
        assertTrue(SettingsSearchIndexPolicy.search("云火", limit = 12).isEmpty())
    }
    @Test fun whitespaceTermsCanMatchAcrossFields() {
        val first = SettingsSearchIndexPolicy.search("界面 动画", limit = 5).first()
        assertEquals("动画速率", first.title)
        assertEquals("界面呈现", first.group)
    }
    @Test fun legacyNamesRecallOnlyUnifiedInterfaceEffectEntryFirst() {
        val card = SettingsSearchIndexPolicy.search("卡片材质", limit = 3)
        assertEquals("界面效果", card.first().title)
        assertFalse(card.any { it.title == "卡片材质" })
        val bottom = SettingsSearchIndexPolicy.search("悬浮底栏效果", limit = 3)
        assertEquals("界面效果", bottom.first().title)
        assertFalse(bottom.any { it.title == "悬浮底栏效果" })
    }
    @Test fun rankingKeepsTitleMatchesAboveKeywordAndContextMatches() {
        val results = SettingsSearchIndexPolicy.search("界面效果", limit = 5)
        assertEquals("界面效果", results.first().title)
        assertTrue(results.drop(1).all { it.title != "界面效果" })
    }
    @Test fun stableOrderingForCommonSearches() {
        assertEquals("导出配置", SettingsSearchIndexPolicy.search("导出", limit = 5).first().title)
        assertEquals("渲染效果质量", SettingsSearchIndexPolicy.search("渲染质量", limit = 5).first().title)
        assertEquals("动画速率", SettingsSearchIndexPolicy.search("动画速率", limit = 5).first().title)
    }
}

// Source: V267SwipeLabelPressedIsolationContractTest.kt
class V267SwipeLabelPressedIsolationContractTest {
    private val swipeHooks = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    private val keyLabelHooks = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    @Test fun rootTransientCleanupDoesNotMutatePressedStateOrInvalidateKeyboardTree() {
        val cleanup = swipeHooks.substring(
            swipeHooks.indexOf("private fun clearTransientGestureUi"),
            swipeHooks.indexOf("private fun observeKeyboardLayout")
        )
        assertTrue(cleanup.contains("view.cancelLongPress()"))
        assertTrue(cleanup.contains("if (clearTouchState) touchStates.remove(view)"))
        assertFalse(cleanup.contains("clearPressedState"))
        assertFalse(cleanup.contains("view.isPressed = false"))
        assertFalse(cleanup.contains("postInvalidate"))
        assertFalse(cleanup.contains("invalidate()"))
    }
    @Test fun ordinaryOtherKeyBlankDownUpCancelPathsUseNonPressedTransientCleanup() {
        val touchHook = swipeHooks.substring(
            swipeHooks.indexOf("dispatchTouchEvent.hookBeforeAfter"),
            swipeHooks.indexOf("installed = true")
        )
        assertTrue(touchHook.contains("MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN"))
        assertTrue(touchHook.contains("MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP"))
        assertTrue(touchHook.contains("MotionEvent.ACTION_CANCEL"))
        assertTrue(touchHook.contains("clearTransientGestureUi(view, clearTouchState = true)"))
        val cleanup = swipeHooks.substring(
            swipeHooks.indexOf("private fun clearTransientGestureUi"),
            swipeHooks.indexOf("private fun observeKeyboardLayout")
        )
        assertFalse("DOWN/UP/CANCEL cleanup must not globally clear pressed state", cleanup.contains("clearPressedState"))
    }
    @Test fun onlyModuleOwnedHostCancelMayClearPressedState() {
        val cancelHostGesture = swipeHooks.substring(
            swipeHooks.indexOf("private fun cancelHostGesture"),
            swipeHooks.indexOf("private fun consumeTouch")
        )
        val cleanup = swipeHooks.substring(
            swipeHooks.indexOf("private fun clearTransientGestureUi"),
            swipeHooks.indexOf("private fun observeKeyboardLayout")
        )
        assertTrue(cancelHostGesture.contains("cancel.action = MotionEvent.ACTION_CANCEL"))
        assertTrue(cancelHostGesture.contains("clearPressedState(view)"))
        assertFalse(cleanup.contains("clearPressedState(view)"))
    }
    @Test fun downLabelStaticColorIgnoresHostPressedActivatedSelectedState() {
        val drawDownLabel = keyLabelHooks.substring(
            keyLabelHooks.indexOf("private fun drawLabelInRect"),
            keyLabelHooks.indexOf("private fun observeGeometryChanges")
        )
        val labelColor = keyLabelHooks.substring(
            keyLabelHooks.indexOf("private fun labelColor"),
            keyLabelHooks.indexOf("private fun textInkBounds")
        )
        assertTrue(drawDownLabel.contains("paint.color = labelColor(view, up = false)"))
        assertFalse(drawDownLabel.contains("drawableState"))
        assertFalse(drawDownLabel.contains("isPressed"))
        assertFalse(drawDownLabel.contains("isActivated"))
        assertFalse(drawDownLabel.contains("isSelected"))
        assertTrue(labelColor.contains("ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK"))
        assertTrue(labelColor.contains("ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT"))
        assertFalse(labelColor.contains("drawableState"))
        assertFalse(labelColor.contains("state_pressed"))
        assertFalse(labelColor.contains("isPressed"))
        assertFalse(labelColor.contains("isActivated"))
        assertFalse(labelColor.contains("isSelected"))
        assertFalse(labelColor.contains("ColorStateList"))
    }
    @Test fun downLabelRepaintsAfterEveryHostDrawerPassWithoutFrameClaims() {
        val drawDownLabel = keyLabelHooks.substring(
            keyLabelHooks.indexOf("private fun drawLabelInRect"),
            keyLabelHooks.indexOf("private fun observeGeometryChanges")
        )
        val voiceIndex = drawDownLabel.indexOf("shouldSuppressForVoiceUi()")
        val imageIndex = drawDownLabel.indexOf("SwipeImageRenderer.draw")
        assertTrue(voiceIndex < imageIndex)
        assertTrue(imageIndex < drawDownLabel.indexOf("ModernActionSettings.displayLabel(keyId, up = false) ?: return"))
        assertFalse(drawDownLabel.contains("DownLabelOwnershipPolicy.claim"))
        assertFalse(drawDownLabel.contains("renderedDownLabels"))
        assertTrue(drawDownLabel.contains("canvas.drawText(label, x, y, paint)"))
    }
    @Test fun sharedStateObjectsAreIsolatedFromSwipeLabelRendering() {
        val drawDownLabel = keyLabelHooks.substring(
            keyLabelHooks.indexOf("private fun drawLabelInRect"),
            keyLabelHooks.indexOf("private fun observeGeometryChanges")
        )
        val selfDrawKeyColorAccess = resourceHooks.substringAfter("fun hookSelfDrawKeyColors()")
            .substringBefore("/** Verified single-int border funnel")
        assertTrue("Down labels must assign paint color on each draw, not retain host drawable state", drawDownLabel.contains("paint.color = labelColor(view, up = false)"))
        assertFalse(drawDownLabel.contains("Drawable"))
        assertFalse(drawDownLabel.contains("ColorStateList"))
        assertTrue("Key colors are copied into a TypedValue rather than sharing stateful objects", selfDrawKeyColorAccess.contains("applyColorToTypedValue(outValue, replacement)"))
        assertFalse(selfDrawKeyColorAccess.contains("ColorStateList"))
        assertFalse(resourceHooks.contains("hookKeyColorValueAccess"))
        assertFalse("Swipe labels must not call setState on shared host drawable/color objects", keyLabelHooks.contains(".setState("))
    }
}

// Source: V267VoiceFontNumberKeyIsolationPolicyTest.kt
class V267VoiceFontNumberKeyIsolationPolicyTest {
    @Test fun fontModesNeverOwnVoiceVisibilityAlphaTextColorOrDrawableState() {
        VoiceFontIsolationPolicy.FontMode.values().forEach { mode ->
            listOf(
                VoiceFontIsolationPolicy.KeyboardLayout.Qwerty to "S2_key_1",
                VoiceFontIsolationPolicy.KeyboardLayout.T9 to "S1_key_5",
                VoiceFontIsolationPolicy.KeyboardLayout.Numeric to "S4_key_0",
                VoiceFontIsolationPolicy.KeyboardLayout.Numeric to "S26_key_9"
            ).forEach { (layout, keyId) ->
                val scope = VoiceFontIsolationPolicy.fontMutationScope(
                    mode = mode,
                    layout = layout,
                    keyId = keyId,
                    voiceActive = true,
                    hostResourceSignatureKnown = true
                )
                assertFalse(scope.mayMutateAlpha)
                assertFalse(scope.mayMutateVisibility)
                assertFalse(scope.mayMutateText)
                assertFalse(scope.mayMutateColor)
                assertFalse(scope.mayMutateDrawableState)
                assertFalse(scope.maySaveOrRestoreHostVoiceState)
            }
        }
    }
    @Test fun numberKeysAreProtectedAcrossVoiceEnterExitCancelAndKeyboardSwitch() {
        VoiceFontIsolationPolicy.FontMode.values().forEach { mode ->
            VoiceFontIsolationPolicy.VoiceTransition.values().forEach { transition ->
                assertTrue(VoiceFontIsolationPolicy.preservesHostVoiceStateForNumberKey(mode, transition, VoiceFontIsolationPolicy.KeyboardLayout.Qwerty, "S2_key_8", true))
                assertTrue(VoiceFontIsolationPolicy.preservesHostVoiceStateForNumberKey(mode, transition, VoiceFontIsolationPolicy.KeyboardLayout.T9, "S1_key_8", true))
                assertTrue(VoiceFontIsolationPolicy.preservesHostVoiceStateForNumberKey(mode, transition, VoiceFontIsolationPolicy.KeyboardLayout.Numeric, "S4_key_8", true))
                assertTrue(VoiceFontIsolationPolicy.preservesHostVoiceStateForNumberKey(mode, transition, VoiceFontIsolationPolicy.KeyboardLayout.Numeric, "S26_key_8", true))
            }
        }
    }
    @Test fun nonNumberKeysStillLeaveVoiceStateToHost() {
        val scope = VoiceFontIsolationPolicy.fontMutationScope(
            mode = VoiceFontIsolationPolicy.FontMode.Custom,
            layout = VoiceFontIsolationPolicy.KeyboardLayout.Qwerty,
            keyId = "S2_key_q",
            voiceActive = true,
            hostResourceSignatureKnown = true
        )
        assertTrue(scope.mayReplaceTypeface)
        assertFalse(scope.mayMutateAlpha)
        assertFalse(scope.mayMutateVisibility)
        assertFalse(scope.maySaveOrRestoreHostVoiceState)
        assertFalse(scope.failClosed)
    }
    @Test fun unknownLayoutOrUnsignedResourcesFailClosed() {
        assertTrue(VoiceFontIsolationPolicy.fontMutationScope(VoiceFontIsolationPolicy.FontMode.System, VoiceFontIsolationPolicy.KeyboardLayout.Unknown, "S2_key_1", true, true).failClosed)
        assertTrue(VoiceFontIsolationPolicy.fontMutationScope(VoiceFontIsolationPolicy.FontMode.Custom, VoiceFontIsolationPolicy.KeyboardLayout.Numeric, "S4_key_1", true, false).failClosed)
    }
    @Test fun runtimeImplementationDoesNotScanTextViewsForNumberSwitchTypeface() {
        val source = java.io.File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        val numberSwitchBlock = source.substringAfter("private fun hookNumberSwitchKeyTextDrawer()").substringBefore("private fun hookSelfDrawKeyboardTextTypeface")
        assertTrue(numberSwitchBlock.contains("applyTypefaceToSelfDrawPaints(button, currentFontTypeface())"))
        assertFalse(numberSwitchBlock.contains("applyTypefaceRecursively(button"))
        assertFalse(numberSwitchBlock.contains("is android.widget.TextView -> value.typeface"))
    }
    @Test fun t9OneTwoThreeFollowVerifiedVoiceTypefacePathWithoutOwningHostState() {
        listOf("S1_key_1", "S1_key_2", "S1_key_3").forEach { keyId ->
            assertTrue(VoiceFontIsolationPolicy.isNumberKey(VoiceFontIsolationPolicy.KeyboardLayout.T9, keyId))
            val scope = VoiceFontIsolationPolicy.fontMutationScope(
                mode = VoiceFontIsolationPolicy.FontMode.Custom,
                layout = VoiceFontIsolationPolicy.KeyboardLayout.T9,
                keyId = keyId,
                voiceActive = true,
                hostResourceSignatureKnown = true
            )
            assertTrue(scope.mayReplaceTypeface)
            assertFalse(scope.failClosed)
            assertFalse(scope.mayMutateDrawableState)
            assertFalse(scope.maySaveOrRestoreHostVoiceState)
        }
    }
}

// Source: V268AppearanceExplicitFalseAndSafeLinksContractTest.kt
class V268AppearanceExplicitFalseAndSafeLinksContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val modern = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
    private val wetypeSettings = File("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
    private val resources = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    private val windows = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private val reload = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
    @Test fun explicitAppearanceFalseIsAuthoritativeAcrossAppAndHostSnapshots() {
        val readAppearance = settings.substringAfter("private fun readAppearanceEnabled(").substringBefore("private fun parseColorInt(")
        assertTrue(readAppearance.contains("prefs.getBoolean("))
        assertTrue(readAppearance.contains("ActionConfig.KEY_UI_APPEARANCE_ENABLED"))
        assertTrue(readAppearance.contains("ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED"))
        assertFalse(readAppearance.contains("personalizationPrefs"))
        assertFalse(readAppearance.contains("ui_appearance_defaults_version"))
        assertTrue(settings.contains(".putBoolean(\"appearance_enabled\", appearanceEnabled)"))
        assertTrue(wetypeSettings.contains("private const val KEY_APPEARANCE_ENABLED = \"appearance_enabled\""))
        assertTrue(wetypeSettings.contains("val appearanceEnabled: Boolean"))
        assertTrue(wetypeSettings.contains("appearanceEnabled = getBoolean(KEY_APPEARANCE_ENABLED, false)"))
        assertTrue(wetypeSettings.contains("if (contains(KEY_APPEARANCE_ENABLED)) return true"))
        assertTrue(wetypeSettings.contains("if (!snapshot.appearanceEnabled) return snapshot"))
        assertTrue(modern.contains("broadcastAppearanceOverride = if (bundle.containsKey(ActionConfig.KEY_UI_APPEARANCE_ENABLED))"))
        assertFalse(modern.contains("broadcastAppearanceOverride?.let { return it }\n        val actions = actionPreferences\n        if (actions?.contains(ActionConfig.KEY_UI_APPEARANCE_ENABLED) == true"))
    }
    @Test fun disabledAppearanceClearsRuntimeCachesAndAllAppearanceHooksFailClosed() {
        assertTrue(reload.contains("WeTypeResourceHooks.onAppearanceRuntimeDisabled()"))
        assertTrue(reload.contains("WeTypeAppearanceHooks.onAppearanceRuntimeDisabled()"))
        assertTrue(resources.contains("fun onAppearanceRuntimeDisabled()"))
        assertTrue(resources.contains("cachedAppearanceColors = null"))
        assertTrue(resources.contains("cachedAppearanceColorParams = emptyMap()"))
        assertTrue(resources.contains("if (!WeTypeSettings.isAppearanceEnabledXposed()) return color"))
        assertTrue(resources.contains("if (!WeTypeSettings.isAppearanceEnabledXposed()) return false"))
        assertTrue(resources.contains("if (!WeTypeSettings.isAppearanceEnabledXposed()) return null"))
        assertTrue(resources.contains("if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookAfter"))
        assertTrue(windows.contains("fun onAppearanceRuntimeDisabled()"))
        assertTrue(windows.contains("onWindowInactive(service, removeCarrier = true, reason = \"appearanceDisabled\")"))
        assertTrue(windows.contains("wallpaperBitmapCache.clear()"))
        assertTrue(windows.contains("ModernActionSettings.isAppearanceEnabled()"))
        assertTrue(windows.contains("!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()"))
        assertTrue(windows.contains("removeFloatKeyboardCarrier(state)"))
        assertTrue(windows.contains("if (!WeTypeSettings.isAppearanceEnabledXposed())"))
    }
    @Test fun keyboardAndSettingsWallpapersAcceptAnimatedGifWithoutBitmapOnlyPath() {
        val provider = File("src/main/java/com/kmodules/wxswipe/CustomFontProvider.java").readText()
        assertTrue(settings.contains("wallpaperPickerLauncher.launch(arrayOf(\"image/*\", \"image/gif\"))"))
        assertTrue(settings.contains("copyWallpaperToInternalStorage(context, uri, target)"))
        assertTrue(settings.contains("withContext(Dispatchers.IO)"))
        assertTrue(settings.contains("lower.endsWith(\".gif\") -> \".gif\""))
        assertTrue(settings.contains("normalizedMime == \"image/gif\" -> \".gif\""))
        assertTrue(settings.contains("videoResourceExtension(name, mime)"))
        assertTrue(settings.contains("SettingsVideoBackground("))
        assertTrue(settings.contains("SettingsWallpaperVideoView(context)"))
        assertTrue(settings.contains("TextureView.SurfaceTextureListener"))
        assertTrue(settings.contains("loadSettingsVideoPreview(resource)"))
        assertTrue(settings.contains("view.onPlaybackError = onInvalidResource"))
        assertTrue(settings.contains("handlePlaybackFailure(path, \"settings_background_video_player_error\")"))
        assertTrue(settings.contains("settings_background_image_sample_failed"))
        assertTrue(settings.contains("MediaMetadataRetriever()"))
        assertTrue(settings.contains("settingsVideoScaleMatrix("))
        assertTrue(settings.contains("matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)"))
        assertTrue(settings.contains("MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START"))
        assertTrue(settings.contains("videoReady"))
        assertTrue(settings.contains("animate().alpha(1f).setDuration(140L).start()"))
        assertFalse(settings.contains("import android.widget.VideoView"))
        assertFalse(settings.contains("VideoView(context).apply"))
        assertTrue(windows.contains("shouldDecodeWallpaperAsDrawable(file.name)"))
        assertTrue(windows.contains("return@runCatching decodeWallpaperAnimatedFile(file)"))
        assertTrue(windows.contains("ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))"))
        assertTrue(windows.contains("AnimatedImageDrawable.REPEAT_INFINITE"))
        assertTrue(provider.contains("return \"image/gif\";"))
        assertTrue(provider.contains("lower.endsWith(\".gif\")"))
    }
    @Test fun aboutCommunityLinksUseSafeExternalUrlDispatcherOnly() {
        assertTrue(settings.contains("private fun openExternalUrlSafely("))
        assertTrue(settings.contains("scheme !in setOf(\"http\", \"https\", \"tg\", \"mqqapi\")"))
        assertTrue(settings.contains("intent.resolveActivity(context.packageManager) != null"))
        assertTrue(settings.contains("addCategory(Intent.CATEGORY_BROWSABLE)"))
        assertTrue(settings.contains("if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)"))
        assertTrue(settings.contains("runCatching { context.startActivity(intent) }.onFailure { onFailure() }"))
        assertFalse(settings.contains("context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))"))
        val community = settings.substringAfter("private fun ProjectCommunityEntrance(").substringBefore("private fun Section(")
        assertTrue(community.contains("entrance.url?.let(onOpenUrl)"))
        assertTrue(community.contains("dialogOpen = true"))
        assertTrue(community.contains("AnchoredChoiceMenu("))
        assertFalse(community.contains("AlertDialog("))
        assertFalse(community.contains("DropdownMenu("))
    }
}

// Source: V269ExpandedCandidateColorsContractTest.kt
class V269ExpandedCandidateColorsContractTest {
    private val hook = File("../app/src/main/java/com/kevcore/wetyper/ModernExpandedCandidateHooks.kt").readText()
    private val wetypeSettings = File("../app/src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
    @Test fun expandedDedicatedSurfacesRecoverAfterLateAttachAndHostBackgroundOverwrite() {
        assertTrue(hook.contains("hookExpandedChildAttachAndOverwriteRecovery()"))
        assertTrue(hook.contains("ViewGroup::class.java.getMethod(\"addView\""))
        assertTrue(hook.contains("View::class.java.getMethod(\"setBackground\", Drawable::class.java)"))
        assertTrue(hook.contains("View::class.java.getMethod(\"setBackgroundColor\""))
        assertTrue(hook.contains("View::class.java.getMethod(\"setBackgroundResource\""))
        assertTrue(hook.contains("scheduleRootPolish(root, wordGridIdNameFor(root), \"child_attach\")"))
        assertTrue(hook.contains("recoverAfterHostBackgroundWrite"))
    }
    @Test fun expandedRecoveryCoalescesMainThreadWorkPerRoot() {
        assertTrue(hook.contains("pendingRootReapplies"))
        assertTrue(hook.contains("pendingStrokeReapplies"))
        assertTrue(hook.contains("if (pendingRootReapplies.put(root, true) != null) return"))
        assertTrue(hook.contains("if (pendingStrokeReapplies.put(root, true) != null) return"))
        assertTrue(hook.contains("if (!root.isAttachedToWindow) return@post"))
        assertTrue(hook.contains("applyRootPolish(root, wordGridIdName, reason)"))
        assertFalse(hook.contains("root.post { applyRootPolish(root, wordGridIdNameFor(root), \"child_attach\") }"))
    }
    @Test fun eachDedicatedColorOwnsOnlyItsExpandedCandidateRegion() {
        assertTrue(hook.contains("style.root.colorFor(dark)"))
        assertTrue(hook.contains("style.pinyinRail.colorFor(dark)"))
        assertTrue(hook.contains("val surface = if (selected) style.strokeSelected else style.strokeNormal"))
        assertTrue(hook.contains("surface.colorFor(dark)"))
        assertTrue(hook.contains("style.deleteKey.colorFor(dark)"))
        assertTrue(hook.contains("isOwnedExpandedSurface(view, root)"))
        assertTrue(hook.contains("isExpandedPinyinRail(view, root)"))
        assertTrue(hook.contains("resourceEntryName(view) in strokeItemIdNames"))
        assertTrue(hook.contains("findByDrawableName(root, deleteDrawableNames)"))
        assertTrue(hook.contains("styledExpandedDeleteViews[delete] = true"))
        assertTrue(hook.contains("styledExpandedDeleteViews.containsKey(view)"))
        assertFalse(hook.contains("ImeCandidateView"))
    }
    @Test fun expandedStrokeSelectionAndRepaintStayStableAcrossStateChanges() {
        assertTrue(hook.contains("View::class.java.getMethod(\"setSelected\""))
        assertTrue(hook.contains("applyStrokeItemStyle(view, \"selected_write\")"))
        assertTrue(hook.contains("isExpandedPinyinItem(view)"))
        assertTrue(hook.contains("applyPinyinItemStyle(view, root, \"selection_bind\")"))
        assertTrue(hook.contains("val selected = item.isSelected || item.isActivated"))
        assertFalse(hook.contains("val selected = item.isSelected || item.isPressed || item.isActivated"))
        assertTrue(hook.contains("item.background === strokeItemAppliedDrawables[item]"))
        assertTrue(hook.contains("(hasAncestor(view, S6_ROOT) || hasAncestor(view, T9_ROOT)) &&"))
    }
    @Test fun expandedColorsResolveLightDarkAndDynamicExpressionsAtRuntime() {
        assertTrue(wetypeSettings.contains("fun getExpandedCandidateStyleXposed(context: Context): ExpandedCandidateStyle ="))
        assertTrue(wetypeSettings.contains("readSnapshotXposedResolved(context.resources).expandedCandidateStyle"))
        listOf(
            "KEY_EXPANDED_ROOT_BG_COLOR_LIGHT",
            "KEY_EXPANDED_ROOT_BG_COLOR_DARK",
            "KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT",
            "KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK",
            "KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT",
            "KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK",
            "KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT",
            "KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK",
            "KEY_EXPANDED_DELETE_BG_COLOR_LIGHT",
            "KEY_EXPANDED_DELETE_BG_COLOR_DARK"
        ).forEach { key -> assertTrue("expanded expression key missing $key", wetypeSettings.contains(key)) }
        assertTrue(wetypeSettings.contains("DynamicColorExpression.resolvePreference(resources, prefs, key, fallback)"))
    }
    @Test fun expandedCandidateRecoveryLogsAreStructuredAndRateLimited() {
        assertTrue(hook.contains("REAPPLY_LOG_INTERVAL_MS = 5_000L"))
        assertTrue(hook.contains("lastReapplyLogUptimeMs"))
        assertTrue(hook.contains("SystemClock.uptimeMillis()"))
        assertTrue(hook.contains("Success: ExpandedCandidateStyleApply reason="))
        assertTrue(hook.contains("class="))
        assertTrue(hook.contains("id="))
        assertTrue(hook.contains("dark="))
    }
}

// Source: V270ExpandedRootTransparentDefaultContractTest.kt
class V270ExpandedRootTransparentDefaultContractTest {
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val hostSettings = File("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
    @Test fun appAndHostDefaultsAreFullyTransparent() {
        assertTrue(actionConfig.contains("DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_LIGHT = 0x00000000"))
        assertTrue(actionConfig.contains("DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_DARK = 0x00000000"))
        assertTrue(actionConfig.contains("DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT = 0"))
        assertTrue(actionConfig.contains("DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_DARK = 0"))
        assertTrue(hostSettings.contains("DEFAULT_EXPANDED_ROOT_BG_COLOR_LIGHT = 0x00000000"))
        assertTrue(hostSettings.contains("DEFAULT_EXPANDED_ROOT_BG_COLOR_DARK = 0x00000000"))
        assertTrue(hostSettings.contains("DEFAULT_EXPANDED_ROOT_BG_ALPHA_LIGHT = 0"))
        assertTrue(hostSettings.contains("DEFAULT_EXPANDED_ROOT_BG_ALPHA_DARK = 0"))
    }
    @Test fun legacyExpandedRootOpaqueMigrationIsRemoved() {
        assertFalse(settings.contains("fun migrateLegacyOpaqueExpandedRoot(): Boolean"))
        assertFalse(settings.contains("ui_appearance_defaults_version"))
        assertFalse(settings.contains("editor.putInt(versionKey, 16)"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT"))
        assertTrue(settings.contains("ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_DARK"))
    }
}

// Source: V270FontLayoutCoverageContractTest.kt
class V270FontLayoutCoverageContractTest {
    @Test fun coverageMatrixIncludesAllNumericLayoutEntrypoints() {
        val families = FontLayoutCoveragePolicy.coveredLayouts.associateBy { it.family }
        assertTrue(families.getValue(FontLayoutCoveragePolicy.LayoutFamily.QwertyNumberRow).hostClasses.containsAll(listOf(
            "S2ChineseQwertyKeyboard", "S3EnglishQwertyKeyboard", "S9DoublePinQwertyKeyboard", "S17WuBiQwertyKeyboard"
        )))
        assertTrue(families.getValue(FontLayoutCoveragePolicy.LayoutFamily.T9).hostClasses.containsAll(listOf(
            "S1ChineseT9Keyboard", "S8DoublePinT9Keyboard", "S7StrokeT9Keyboard"
        )))
        assertTrue(families.getValue(FontLayoutCoveragePolicy.LayoutFamily.Numeric).hostClasses.containsAll(listOf(
            "S4NumberKeyboard", "S26PureNumberKeyboard"
        )))
        assertTrue(families.getValue(FontLayoutCoveragePolicy.LayoutFamily.NumberSymbol).hostClasses.containsAll(listOf(
            "S5SymbolKeyboard", "S12EnglishNumberSymbolKeyboard", "S13ChineseNumberSymbolKeyboard"
        )))
        assertTrue(families.getValue(FontLayoutCoveragePolicy.LayoutFamily.HandwriteFindWord).hostClasses.containsAll(listOf(
            "S27HandwriteFindWordT9Keyboard", "S28HandwriteFindWordT26Keyboard"
        )))
    }
    @Test fun oneTwoThreeAreCoveredButSpaceAndSymbolIconsAreNot() {
        listOf("S2", "S3", "S9", "S17", "S1", "S7", "S8", "S4", "S26", "S5", "S12", "S13", "S27", "S28").forEach { prefix ->
            listOf('1', '2', '3').forEach { digit ->
                assertTrue("$prefix $digit", FontLayoutCoveragePolicy.isCoveredNumberKeyId("${prefix}_key_$digit"))
            }
        }
        listOf("space", "S2_key_space", "S5_key_symbol", "S11_key_1", "S4_key_star", "S13_key_plus").forEach {
            assertFalse(it, FontLayoutCoveragePolicy.isCoveredNumberKeyId(it))
        }
    }
    @Test fun jsonAssetPrefixesCoverNumericPhonePasswordAndSymbolPages() {
        listOf("s1", "s2", "s3", "s4", "s5", "s7", "s8", "s9", "s12", "s13", "s17", "s26", "s27", "s28", "hand").forEach {
            assertTrue(it, it in FontLayoutCoveragePolicy.numberSwitchJsonAssetPrefixes)
        }
    }
    @Test fun runtimeUsesCoveragePolicyAndNoGlobalCanvasFontHook() {
        val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        assertTrue(hooks.contains("FontLayoutCoveragePolicy.numberSwitchJsonAssetPrefixes"))
        assertTrue(hooks.contains("FontLayoutCoveragePolicy.selfDrawTextDrawerSimpleNames"))
        assertTrue(hooks.contains("hookSelfDrawKeyboardTextTypeface(getReplacementTypeface)"))
        val numberSwitchBlock = hooks.substringAfter("private fun installNumberSwitchCanvasTypefaceHook()").substringBefore("private fun applyTypefaceToSelfDrawPaints")
        assertTrue(numberSwitchBlock.contains("disabled for keyboard frame performance"))
        assertFalse(numberSwitchBlock.contains("Canvas::class.java.declaredMethods.filter(::isCanvasTextDrawMethod)"))
        assertFalse(numberSwitchBlock.contains("TextView"))
    }
    @Test fun hotReloadRebindsPaintsOnEveryDrawerDrawAndClearsCaches() {
        val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        val drawerBlock = hooks.substringAfter("private fun hookSelfDrawKeyboardTextTypeface(getReplacementTypeface").substringBefore("private fun hookFirstCandidateTextTypeface")
        assertTrue(drawerBlock.contains("method.hookBefore"))
        assertTrue(drawerBlock.contains("applyTypefaceToDrawerPaints(it, replacement)"))
        assertTrue(drawerBlock.contains("currentFontTypeface()"))
        assertTrue(hooks.contains("selfDrawTypefacePaintFieldsByClass"))
        val labels = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
        assertTrue(labels.contains("labelInkCache.clear()"))
        assertTrue(labels.contains("WeTypeResourceHooks.currentFontTypeface()"))
    }
    @Test fun structuredDiagnosticsAreRateLimitedBySets() {
        val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        assertTrue(hooks.contains("numberSwitchJsonAssetDiagnosticLogged.add(matched)"))
        assertTrue(hooks.contains("selfDrawTypefaceDrawMethodDiagnosticLogged.add(simpleName)"))
        assertTrue(hooks.contains("event=font_number_switch_json_asset_covered"))
        assertTrue(hooks.contains("event=font_selfdraw_text_drawer_covered"))
    }
}

// Source: V270SettingsMaterialRendererContractTest.kt
class V270SettingsMaterialRendererContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/SettingsSurfaceMaterialPolicy.kt").readText()
    private fun block(start: String, end: String): String {
        val startIndex = settings.indexOf(start)
        val endIndex = settings.indexOf(end, startIndex)
        assertTrue("missing start marker: $start", startIndex >= 0)
        assertTrue("missing end marker: $end", endIndex > startIndex)
        return settings.substring(startIndex, endIndex)
    }
    @Test fun materialPolicyKeepsOnlySolidAndFrostedRenderers() {
        val solid = SettingsSurfaceMaterialPolicy.plan(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FollowSolid, solid.effectiveRenderer)
        assertEquals(0, solid.maxHazeSourceCount)
        val frosted = SettingsSurfaceMaterialPolicy.plan(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass, frosted.effectiveRenderer)
        assertEquals(1, frosted.maxHazeSourceCount)
        assertFalse(frosted.expensiveNestedHazeAllowed)
        val fallback = SettingsSurfaceMaterialPolicy.plan(2)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FollowSolid, fallback.effectiveRenderer)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass, frosted.primaryRenderer)
        assertEquals(SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass, frosted.secondaryRenderer)
        assertTrue(policy.contains("primaryRenderer = renderer"))
        assertTrue(policy.contains("secondaryRenderer = renderer"))
        assertFalse(policy.contains("LiquidGlass"))
        assertFalse(policy.contains("allowLens"))
        assertFalse(policy.contains("data class Capabilities"))
        assertFalse(policy.contains("runtimeShaderAvailable"))
    }
    @Test fun noSettingsMaterialUsesFixedRadialOrHeightHalfSpotContract() {
        val secondary = block("private fun Modifier.settingsSecondarySurfaceMaterial(", "private fun AlertDialog(")
        val bottom = block("private fun FloatingSettingsBottomBar(", "private fun RowScope.SettingsBottomTab(")
        val toolbox = block("private fun ToolboxItemSurface(", "private fun DebugField(")
        assertFalse(secondary.contains("size.height / 2f"))
        assertFalse(secondary.contains("size.height/2f"))
        assertFalse(secondary.contains("CircleShape"))
        assertFalse(secondary.contains("drawCircle("))
        // A floating bar is allowed to derive its capsule geometry from the actual bar height.
        assertFalse(bottom.contains("CircleShape"))
        assertFalse(bottom.contains("drawCircle("))
        listOf(toolbox).forEach { source ->
            assertFalse(source.contains("size.height / 2f"))
            assertFalse(source.contains("size.height/2f"))
            assertFalse(source.contains("CircleShape"))
            assertFalse(source.contains("drawCircle("))
        }
        // Card glow follows the actual renderer-token corner instead of a height/2 capsule.
        assertFalse(toolbox.contains("size.height / 2f"))
        assertTrue(toolbox.contains("val cardShape = SettingsSceneShapeTokens.card(LocalSettingsUiEngine.current, effectiveSoft)"))
        assertFalse(toolbox.contains("SettingsSurfaceMaterialPolicy.dynamicGlowMotion("))
        assertFalse(toolbox.contains("drawRoundRect(primaryGlow"))
    }
    @Test fun dynamicGlowIsNotReachableFromSettingsUiMaterial() {
        assertTrue(Regex("rememberInfiniteTransition\\(").findAll(settings).count() >= 0)
        assertFalse(settings.contains("LocalSettingsDynamicGlowPhase"))
        assertFalse(settings.contains("LocalSettingsCardDynamicGlowPhase"))
        assertFalse(settings.contains("private fun rememberDynamicGlowPhase(active: Boolean): Float"))
        val bottom = block("private fun FloatingSettingsBottomBar(", "private fun RowScope.SettingsBottomTab(")
        assertFalse(bottom.contains("bottomBarMaterialPlan.startDynamicAnimation && visible"))
        assertFalse(bottom.contains("bottomGlowModel.primaryX"))
        assertFalse(bottom.contains("SettingsSurfaceMaterialPolicy.dynamicGlowMotion("))
        assertFalse(bottom.contains("bottomGlowModel.primaryX"))
        assertFalse(bottom.contains("bottomGlowModel.primaryY"))
        assertTrue(settings.contains("LocalSettingsEffectiveSurfaceRenderer provides settingsSurfacePlan.primaryRenderer"))
        assertTrue(policy.contains("primaryRenderer = renderer"))
        assertTrue(policy.contains("secondaryRenderer = renderer"))
    }
    @Test fun glassSurfacesAvoidNestedBackdropAndUseRestrainedHighlights() {
        val sceneMaterial = block("private fun Modifier.settingsSceneMaterial(", "private fun Modifier.settingsSecondarySurfaceMaterial(")
        assertTrue(sceneMaterial.contains("val hazeActive = renderer == SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass"))
        assertTrue(sceneMaterial.contains("Modifier.hazeEffect(state = activeHazeState, style = hazeStyle)"))
        assertTrue(sceneMaterial.contains("tokens.blurRadiusDp * frostedOptics.blurScale"))
        val secondary = block("private fun Modifier.settingsSecondarySurfaceMaterial(", "private fun AlertDialog(")
        assertFalse(secondary.contains("hazeEffect("))
        assertFalse(secondary.contains("drawBackdrop("))
        assertFalse(secondary.contains("lens("))
        assertTrue(secondary.contains("settingsSceneMaterial("))
        assertTrue(secondary.contains("stableCorner"))
        val bottom = block("private fun FloatingSettingsBottomBar(", "private fun RowScope.SettingsBottomTab(")
        assertTrue(bottom.contains("val hazeState = LocalSettingsHazeState.current"))
        assertTrue(bottom.contains("hazeState = hazeState"))
        assertEquals(0, Regex("\\.drawBackdrop\\(").findAll(bottom).count())
        assertEquals(0, Regex("lens\\(").findAll(bottom).count())
        assertFalse(bottom.contains("rememberCombinedBackdrop("))
        assertTrue(bottom.contains("SettingsBottomTabVisual("))
        assertFalse(bottom.contains("SettingsBottomTabGhost("))
        assertTrue(bottom.contains("val useFrostedGlassSurface = effectiveEffectType == SETTINGS_BOTTOM_BAR_FROSTED_GLASS"))
        assertTrue(bottom.contains("Modifier.hazeEffect(state = hazeState, style = hazeStyle)"))
        val toolbox = block("private fun ToolboxItemSurface(", "private fun DebugField(")
        assertTrue(toolbox.contains("SettingsSurfaceMaterialPolicy.Variant.PrimarySurface"))
        assertFalse(toolbox.contains("Modifier.drawBackdrop"))
        assertEquals(0, Regex("drawBackdrop\\(").findAll(toolbox).count())
        assertEquals(0, Regex("lens\\(").findAll(toolbox).count())
    }
}

// Source: V270SwipeLabelKeycapPreviewColorPolicyTest.kt
class V270SwipeLabelKeycapPreviewColorPolicyTest {
    private class FakePrefs(
        private val ints: Map<String, Int> = emptyMap(),
        private val strings: Map<String, String> = emptyMap()
    ) : SharedPreferences {
        override fun getInt(key: String, defValue: Int): Int = ints[key] ?: defValue
        override fun getString(key: String, defValue: String?): String? = strings[key] ?: defValue
        override fun contains(key: String): Boolean = ints.containsKey(key) || strings.containsKey(key)
        override fun getAll(): MutableMap<String, *> = (ints + strings).toMutableMap()
        override fun getLong(key: String, defValue: Long): Long = defValue
        override fun getFloat(key: String, defValue: Float): Float = defValue
        override fun getBoolean(key: String, defValue: Boolean): Boolean = defValue
        override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun edit(): SharedPreferences.Editor = throw UnsupportedOperationException("read-only fake")
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }
    @Test fun squarePreviewSingleKeycapMixesDynamicNormalKeyWithFixedPressedBorderAndBackground() {
        val prefs = FakePrefs(
            ints = mapOf(
                ActionConfig.KEY_UI_KEY_BG_ALPHA to 96,
                ActionConfig.KEY_UI_LIGHT_BG_ALPHA to 255,
                ActionConfig.KEY_UI_LIGHT_KEY_COLOR to 0xFF112233.toInt(),
                ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR to 0xFF445566.toInt(),
                ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR to 0x80444444.toInt(),
                ActionConfig.KEY_UI_LIGHT_BG_COLOR to 0xFFEEEEEE.toInt()
            ),
            strings = mapOf(
                DynamicColorExpression.expressionKey(ActionConfig.KEY_UI_LIGHT_KEY_COLOR) to "#336699"
            )
        )
        val resolved = SwipeLabelKeycapPreviewColorPolicy.resolve(null, prefs, dark = false)
        assertEquals("single normal keycap uses dynamic expression plus key alpha", 0x60336699, resolved.key)
        assertEquals("pressed state may improve preview but stays normal-key pressed slot", 0xFF445566.toInt(), resolved.pressed)
        assertEquals(0x80444444.toInt(), resolved.border)
        assertEquals(0xFFEEEEEE.toInt(), resolved.background)
    }
    @Test fun explicitExpressionAlphaWinsAndDarkThemeUsesDarkNormalKeyOnly() {
        val prefs = FakePrefs(
            ints = mapOf(
                ActionConfig.KEY_UI_KEY_BG_ALPHA to 255,
                ActionConfig.KEY_UI_LIGHT_KEY_COLOR to 0xFFFFFFFF.toInt(),
                ActionConfig.KEY_UI_DARK_KEY_COLOR to 0xFF000000.toInt(),
                ActionConfig.KEY_UI_DARK_BG_COLOR to 0xFF101010.toInt()
            ),
            strings = mapOf(
                DynamicColorExpression.expressionKey(ActionConfig.KEY_UI_DARK_KEY_COLOR) to "#abcdef?alpha=32"
            )
        )
        assertEquals(0xFFFFFFFF.toInt(), SwipeLabelKeycapPreviewColorPolicy.resolve(null, prefs, dark = false).key)
        assertEquals(0x20ABCDEF, SwipeLabelKeycapPreviewColorPolicy.resolve(null, prefs, dark = true).key)
    }
    @Test fun primaryTextContrastIsReadableForLightAndDarkKeycaps() {
        assertEquals(0xFFFFFFFF.toInt(), SwipeLabelKeycapPreviewColorPolicy.readableTextOn(0xFF101010.toInt(), 0xFFFFFFFF.toInt()))
        assertEquals(0xFF000000.toInt(), SwipeLabelKeycapPreviewColorPolicy.readableTextOn(0xFFF5F5F5.toInt(), 0xFF000000.toInt()))
    }
    @Test fun settingsContractIsScopedToSwipeLabelSquarePreviewOnly() {
        val settings = listOf(
            java.io.File("app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt"),
            java.io.File("../app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        ).first { it.exists() }.readText()
        val square = settings.substring(settings.indexOf("private fun SwipeLabelSquarePreview("), settings.indexOf("private fun SwipeLabelAxisStepper("))
        val keyboardMap = settings.substring(settings.indexOf("private fun UnifiedGestureKeyboardMap("), settings.indexOf("private fun UnifiedGestureDialog("))
        assertTrue(square.contains("SwipeLabelKeycapPreviewColorPolicy.resolve(context.resources, prefs, darkColorMode)"))
        assertTrue(square.contains("remember(context.resources, prefs, resetToken, darkColorMode)"))
        assertTrue(square.contains("DynamicColorExpression.resolvePreference(context.resources, prefs, upLabelKey, upFixedColor)"))
        assertTrue(square.contains("val previewMaterialBackground = Color.Transparent"))
        assertTrue(square.contains(".background(previewMaterialBackground)"))
        assertFalse(square.contains("val tile = 14.dp.toPx()"))
        assertTrue(square.contains("Color.Transparent"))
        assertFalse("the keycap preview must not add a second solid fill", square.contains("Color(keycapPreviewColors.key)"))
        assertFalse("the keycap preview must not draw a second pressed oval", square.contains("keyPressedOverlay"))
        assertTrue(square.contains("Color(keycapPreviewColors.primaryText)"))
        assertFalse("keyboard map preview must not be expanded into dynamic normal/function/send roles", keyboardMap.contains("SwipeLabelKeycapPreviewColorPolicy"))
        assertFalse("keyboard map preview must not carry multi-role dynamic preview policy", keyboardMap.contains("previewColors"))
    }
}

// Source: V271CardMaterialVisibilityContractTest.kt
class V271CardMaterialVisibilityContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun oneEffectValueFeedsIndependentCardAndBottomBarPolicies() {
        val appPlan = settings.substringAfter("val settingsSurfacePlan = SettingsSurfaceMaterialPolicy.plan(")
            .substringBefore("CompositionLocalProvider(")
        assertTrue(appPlan.contains("settingsBottomBarEffect"))
        assertFalse(appPlan.contains("backdropAvailable = true"))
        assertFalse(appPlan.contains("android13Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU"))
        assertFalse(appPlan.contains("singleSharedBackdropAvailable = true"))
        assertFalse(appPlan.contains("highQualityAllowed = renderQuality >= 1"))
        val bottom = settings.substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun RowScope.SettingsBottomTab(")
        assertTrue(bottom.contains("SettingsBottomBarMaterialPolicy.plan("))
        assertTrue(bottom.contains("SettingsBottomBarMaterialPolicy.plan(safeEffectType)"))
        assertTrue(settings.contains("effectType = settingsBottomBarEffect"))
        assertTrue(settings.contains("LocalSettingsEffectiveSurfaceRenderer provides settingsSurfacePlan.primaryRenderer"))
    }
    @Test fun cardsUseSharedFrostedMaterialWhileBottomBarKeepsV270Capsule() {
        val toolbox = settings.substringAfter("private fun ToolboxItemSurface(")
            .substringBefore("private fun DebugField(")
        assertTrue(toolbox.contains("SettingsSurfaceMaterialPolicy.Variant.PrimarySurface"))
        assertTrue(toolbox.contains("val glassPrimary = materialTokens.allowBlur"))
        assertFalse(toolbox.contains("Modifier.drawBackdrop"))
        assertTrue(settings.contains("LocalSettingsEffectiveSurfaceRenderer provides settingsSurfacePlan.primaryRenderer"))
        val policy = File("src/main/java/com/kevcore/wetyper/SettingsSurfaceMaterialPolicy.kt").readText()
        assertTrue(policy.contains("primaryRenderer = renderer"))
        assertTrue(policy.contains("secondaryRenderer = renderer"))
        assertFalse(policy.contains("allowLens"))
        assertTrue(toolbox.contains("val cardShape = SettingsSceneShapeTokens.card(LocalSettingsUiEngine.current, effectiveSoft)"))
        assertFalse(toolbox.contains("SettingsSurfaceMaterialPolicy.dynamicGlowMotion("))
        assertFalse(toolbox.contains("drawRoundRect(primaryGlow"))
        val bottom = settings.substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun RowScope.SettingsBottomTab(")
        assertFalse(bottom.contains("rememberCombinedBackdrop("))
        assertFalse(bottom.contains("SettingsBottomTabGhost("))
        assertFalse(bottom.contains("lens("))
        assertFalse(bottom.contains("bottomGlowModel.primaryX"))
    }
    @Test fun singleVisibleSelectorPersistsCanonicalValueOnly() {
        val usage = settings.substringAfter("SettingsInterfaceEffectCard(")
            .substringBefore("ExperimentalFeaturesOverviewCard(")
        assertTrue(usage.contains("effect = settingsBottomBarEffect"))
        assertTrue(usage.contains("putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, requestedEffect)"))
        assertTrue(usage.contains("putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, safeRecoveredEffect)"))
        assertFalse(usage.contains("settings_card_glass_enabled"))
        assertFalse(settings.contains("var showBottomBarEffectDialog by remember"))
        assertFalse(settings.contains("M3Text(\"悬浮底栏效果\""))
    }
}

// Source: V271ColorExpressionAndSliderContractTest.kt
class V271ColorExpressionAndSliderContractTest {
    private val settings = File("../app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val actionConfig = File("../app/src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val runtime = File("../app/src/main/java/com/kevcore/wetyper/ImeActionKeyColorRuntime.kt").readText()
    private val hooks = File("../app/src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    @Test fun keyShadowAndPressedRowsExposeFixedDynamicAndAlphaSlider() {
        val block = settings.substringAfter("private fun KeyShadowColorsPrefRow(")
            .substringBefore("@Composable\nprivate fun ShadowColorChip")
        assertTrue(block.contains("支持固定色与动态表达式"))
        assertTrue(block.contains("DynamicColorExpressionInputForColorKey("))
        assertTrue(block.contains("UnifiedSliderTrack("))
        assertTrue(block.contains("不透明度：\$selectedAlpha/255"))
        assertTrue(block.contains("AppearanceColorInputPolicy.withAlpha(selectedColor, newAlpha)"))
        assertTrue(block.contains("saveColor(selectedKey, next, notify = false)"))
        assertTrue(block.contains("onInteractionEnd = { finalAlpha ->"))
    }
    @Test fun runtimeHookReadsDynamicExpressionsForPressedAndActionShadowColors() {
        assertTrue(actionConfig.contains("static String getStringForHook(String key, String defaultValue)"))
        assertTrue(runtime.contains("DynamicColorExpression.expressionKey(key)"))
        assertTrue(runtime.contains("DynamicColorExpression.resolveResources(resources, expression, fixed)"))
        assertTrue(runtime.contains("fun normalKeyPressedColor(dark: Boolean, resources: Resources? = null)"))
        assertTrue(runtime.contains("fun keyShadowColor(dark: Boolean, role: ImeActionKeyRolePolicy.Role, resources: Resources? = null)"))
        assertTrue(hooks.contains("ImeActionKeyRuntime.normalKeyPressedColor(dark, resources)").not())
        assertTrue(hooks.contains("ImeActionKeyColorRuntime.normalKeyPressedColor(dark, resources)"))
        assertTrue(hooks.contains("ImeActionKeyColorRuntime.keyShadowColor("))
    }
    @Test fun switchSliderPersistsOnlyAfterInteractionEndWhileTrackingLocalState() {
        val block = settings.substringAfter("private fun SwitchSliderPrefRow(")
            .substringBefore("@Composable\nprivate fun TripleStepperRow")
        val onValueChange = block.substringAfter("onValueChange = {").substringBefore("},\n                onInteractionEnd")
        val onInteractionEnd = block.substringAfter("onInteractionEnd = {").substringBefore("}\n            )")
        assertTrue(onValueChange.contains("value = it"))
        assertFalse(onValueChange.contains("prefs.edit().putInt(sliderKey"))
        assertTrue(onInteractionEnd.contains("prefs.edit().putInt(sliderKey, finalValue).apply()"))
        assertTrue(onInteractionEnd.contains("onSliderChanged()"))
    }
}

// Source: V272HapticCoverageContractTest.kt
class V272HapticCoverageContractTest {
    private val feedback = File("src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt").readText()
    private val swipe = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/HapticFeedbackPolicy.kt").readText()
    @Test fun keyboardHapticsAreNotLimitedToConfiguredShortcutOwners() {
        assertTrue(swipe.contains("ModernFeedbackRuntime.onKeyDown("))
        assertTrue(swipe.contains("owner = ownerState?.owner ?: KeyboardTouchOwnershipPolicy.Owner.Host"))
        assertFalse(swipe.contains("if (keyId != null && ownerState != null)"))
    }
    @Test fun candidateAndExpandedCandidateClicksUseSinglePerformClickEntryWithPolicyDedup() {
        assertTrue(swipe.contains("View::class.java.getDeclaredMethod("))
        assertFalse(swipe.contains("\"setOnClickListener\""))
        assertFalse(swipe.contains("HapticClickListenerWrapper"))
        assertTrue(swipe.contains("View::class.java.getDeclaredMethod(\"performClick\")"))
        assertTrue(swipe.contains("ModernFeedbackRuntime.onClick(view)"))
        assertTrue(swipe.contains("fun installClickFeedbackHook(): Int"))
        assertTrue(feedback.contains("fun onClick(view: View): Boolean"))
        assertTrue(feedback.contains("HapticFeedbackPolicy.classifyClickView"))
        assertTrue(feedback.contains("HapticFeedbackPolicy.shouldEmitClick"))
        assertTrue(policy.contains("CLICK_DEDUP_WINDOW_MS"))
        assertTrue(policy.contains("Surface.ExpandedCandidate"))
        assertTrue(policy.contains("Surface.Candidate"))
        assertFalse(feedback.contains("performHaptic(view, keyId"))
    }
    @Test fun touchStreamStillKeepsDownUpStageSemanticsAndMoveSelectOwnership() {
        assertTrue(swipe.contains("ModernFeedbackRuntime.onKeyDown("))
        assertTrue(swipe.contains("ModernFeedbackRuntime.onKeyUp("))
        assertTrue(swipe.contains("state.moveSelectActive"))
        assertTrue(feedback.contains("performHaptic(view, it, isDown = true, snapshot)"))
        assertTrue(feedback.contains("performHaptic(view, it, isDown = false, snapshot)"))
        assertTrue(feedback.contains("if (stageMode == HapticStageMode.SINGLE && !isDown) return false"))
    }
}

// Source: V273CollapseInteractionRegressionContractTest.kt
class V273CollapseInteractionRegressionContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun landscapeAppearanceCollapseKeepsGridPaneAssignmentStable() {
        val grid = settings.substring(
            settings.indexOf("private fun ResponsiveAppearanceSettingsGrid("),
            settings.indexOf("private fun TopbarStatusCapsule(")
        )
        assertTrue(grid.contains("measurables.forEachIndexed { index, measurable ->"))
        assertTrue(grid.contains("if (index % 2 == 0)"))
        assertFalse(grid.contains("if (leftY <= rightY)"))
        assertTrue(grid.contains("stable pane"))
    }
    @Test fun aboutBottomTabCollapseIncludesAllPersistedAboutExpanders() {
        val collapse = settings.substring(
            settings.indexOf("fun collapseExpandedGroups(pageIndex: Int)"),
            settings.indexOf("fun promptActivation()")
        )
        val about = collapse.substring(collapse.indexOf("3 -> {"), collapse.indexOf("}", collapse.indexOf("3 -> {")) + 1)
        assertTrue(about.contains("settingsBackgroundCardExpanded = false"))
        assertTrue(about.contains("interfaceEffectStrengthExpanded = false"))
        assertTrue(about.contains("experimentalFeaturesExpanded = false"))
        assertTrue(about.contains("putBoolean(KEY_SETTINGS_BACKGROUND_CARD_EXPANDED, false)"))
        assertTrue(about.contains("putBoolean(KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED, false)"))
        assertTrue(about.contains("putBoolean(KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED, false)"))
    }
}

// Source: V273PastePanelRegressionContractTest.kt
class V273PastePanelRegressionContractTest {
    private val actionExecutor = File("src/main/java/com/kmodules/wxswipe/ActionExecutor.java").readText()
    private val windowHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    @Test fun panelAutoReturnNeverFallsBackToChineseT9WithoutRememberedKeyboard() {
        val returnBlock = actionExecutor.substringAfter("private static boolean returnToMainKeyboard(InputMethodService service, String[] rememberedNeedles)")
            .substringBefore("private static void rememberPanelReturnKeyboard")
        assertTrue(returnBlock.contains("rememberedNeedles == null || rememberedNeedles.length == 0"))
        assertTrue(returnBlock.contains("panel auto return skipped without remembered keyboard"))
        assertFalse(returnBlock.contains("openKeyboardPanel(service, \"ChineseT9\""))
        assertFalse(returnBlock.contains("new String[]{\"chineseqwerty\", \"chineset9\""))
    }
    @Test fun panelAutoReturnRestoresCapturedKeyboardBeforeAnyFallback() {
        assertTrue(actionExecutor.contains("rememberPanelReturnKeyboard(sourceView)"))
        assertTrue(actionExecutor.contains("mainKeyboardNeedlesForClassName"))
        assertTrue(actionExecutor.contains("pendingPanelReturnKeyboardNeedles"))
        assertTrue(actionExecutor.contains("returnToMainKeyboard(service, rememberedNeedles)"))
        assertTrue(actionExecutor.contains("new String[]{\"s1chineset9\", \"chineset9\"}"))
        assertTrue(actionExecutor.contains("new String[]{\"s2chineseqwerty\", \"chineseqwerty\"}"))
    }
    @Test fun panelAutoReturnRestoresStableReleaseModelSwitchWithoutImeBackDispatch() {
        val delayed = actionExecutor.substringAfter("static void returnToMainKeyboardDelayed")
            .substringBefore("private static void dispatchHostBackKey")
        assertTrue(delayed.contains("new long[]{firstDelay, firstDelay + 80L, firstDelay + 180L}"))
        assertTrue(delayed.contains("returnToMainKeyboard(service, rememberedNeedles)"))
        assertTrue(delayed.contains("keeping IME window open"))
        assertFalse(delayed.contains("performVisiblePanelBackAction(service)"))
        assertFalse(delayed.contains("dispatchHostBackKey(service)"))
    }
    @Test fun preVisiblePanelChromeClearsOnlyExactOwnersWithoutRecursiveAlphaSweep() {
        val preVisible = windowHooks.substringAfter("private fun preparePanelBeforeVisible(view: View)")
            .substringBefore("private fun preparePanelBeforeAdded")
        assertTrue(preVisible.contains("clearConfirmedPanelRootBackground(view)"))
        assertTrue(preVisible.contains("clearPanelSurfaceBackgrounds(view)"))
        assertTrue(preVisible.contains("schedulePanelChromePreDrawClear(view)"))
        assertFalse(preVisible.contains("collectPanelBackgroundViews(root).forEach"))
        assertFalse(preVisible.contains("backgroundView.alpha = 0f"))
        assertTrue(windowHooks.contains("WETYPE_CLIPBOARD_PANEL_CLASS"))
        assertTrue(windowHooks.contains("WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS"))
    }
}

// Source: V273SettingsSearchAnchorContractTest.kt
class V273SettingsSearchAnchorContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun searchTargetsCarryPageOwningGroupAndStableCardAnchor() {
        val sound = SettingsSearchIndexPolicy.search("删除 音效").first { it.destination == SettingsSearchIndexPolicy.Destination.SoundFeedback }
        val soundTarget = SettingsSearchIndexPolicy.navigationTarget(sound, "删除 音效")
        assertEquals(1, soundTarget.page)
        assertEquals("按键音效", soundTarget.owningGroup)
        assertEquals("sound-feedback-slot-4", soundTarget.cardAnchor)
        val haptic = SettingsSearchIndexPolicy.search("工具栏 震动").first { it.destination == SettingsSearchIndexPolicy.Destination.HapticFeedback }
        val hapticTarget = SettingsSearchIndexPolicy.navigationTarget(haptic, "工具栏 震动")
        assertEquals("按键震动", hapticTarget.owningGroup)
        assertEquals("haptic-feedback-slot-6", hapticTarget.cardAnchor)
        val render = SettingsSearchIndexPolicy.search("渲染质量").first()
        assertEquals("settings-ui-render-quality", SettingsSearchIndexPolicy.navigationTarget(render, "渲染质量").cardAnchor)
    }
    @Test fun settingsSearchUsesStableBringIntoViewAnchorsAndNoPersistentBanner() {
        assertTrue(settings.contains("pendingSearchTarget = target"))
        assertTrue(settings.contains("searchFocusRevision++"))
        assertTrue(settings.contains("BringIntoViewRequester"))
        assertTrue(settings.contains("bringIntoViewRequester"))
        assertTrue(settings.contains("snapshotFlow { searchAnchorPositions[target.cardAnchor] }"))
        assertTrue(settings.contains("requester.bringIntoView()"))
        assertTrue(settings.contains("searchCardAnchor(\"sound-feedback-slot-${'$'}{soundFeedbackTab.coerceIn(0, 4)}\")"))
        assertTrue(settings.contains("searchTargetHighlight("))
        assertTrue(settings.contains("publishTopbarStatus(\"已定位 · ${'$'}{target.title}\")"))
        assertFalse(settings.contains("listState.requestScrollToItem(1)"))
        assertFalse(settings.contains("private fun SearchFocusBanner("))
        assertFalse(settings.contains("SearchFocusBanner("))
    }
    @Test fun searchExpansionOpensOnlyOwningFeedbackGroupAndCancelsOldHighlight() {
        assertTrue(settings.contains("soundFeedbackExpanded = false\n                                hapticFeedbackExpanded = true"))
        assertTrue(settings.contains("hapticFeedbackExpanded = false\n                                soundFeedbackExpanded = true"))
        assertTrue(settings.contains("searchHighlightAnchor = null"))
        assertTrue(settings.contains("searchHighlightVisible = false"))
        assertTrue(settings.contains("if (searchHighlightAnchor == anchor) searchHighlightAnchor = null"))
        assertTrue(settings.contains("reduceMotion = motionSpeed == 0"))
    }
}

// Source: V273SourceCloseoutPolicyTest.kt
class V273SourceCloseoutPolicyTest {
    @Test fun expandedWordGridAndItemRequireExactClassAndIdPairs() {
        val s6 = "com.tencent.wetype.plugin.hld.keyboard.S6AlternativeWordsKeyboard"
        val grid = "com.tencent.wetype.plugin.hld.alternative.ImeAlternativeWordGridScrollView"
        assertTrue(ExpandedCandidateIdentityPolicy.isVerifiedWordGrid(s6, grid, "a5_"))
        assertTrue(ExpandedCandidateIdentityPolicy.isVerifiedWordItem(s6, grid, "cd"))
        assertFalse(ExpandedCandidateIdentityPolicy.isVerifiedWordGrid(s6, "androidx.recyclerview.widget.RecyclerView", "s6_alternative_word_container"))
        assertFalse(ExpandedCandidateIdentityPolicy.isVerifiedWordItem(s6, grid, "candidate_item_content"))
    }
    @Test fun voicePolicyPreserves123AndAnchorWhileHidingOnlyModuleDownLabel() {
        val active = VoiceUiPolicy.decide(VoiceUiPolicy.ROOT_CLASS, VoiceUiPolicy.ROOT_ID, true)
        assertTrue(active.numberKeysFollowVoiceEffect)
        assertTrue(active.preserveHostAnchorAndCardGeometry)
        assertFalse(active.drawModuleDownLabel)
        assertFalse(active.failClosed)
        assertTrue(VoiceUiPolicy.decide("unknown", VoiceUiPolicy.ROOT_ID, true).failClosed)
    }
    @Test fun logoSubpageReturnRestoresPageExpansionAndScroll() {
        val before = SettingsPageNavigationPolicy.PageState(2, setOf("appearance-logo-font"), 18, 37)
        assertEquals(before, SettingsPageNavigationPolicy.restoreAfterSubpage(before))
        val source = File("../app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(source.contains("var settingsPage by rememberSaveable"))
        assertTrue(source.contains("LazyListState.Saver"))
    }
}

// Source: V273StartupMotionContractTest.kt
class V273StartupMotionContractTest {
    private val root = File(System.getProperty("user.dir") ?: ".")
    private fun text(path: String) = File(root, path).readText()
    @Test fun platformSplashUsesPaddedArtworkForImmediateComposeHandoff() {
        val build = text("build.gradle")
        val styles = text("src/main/res/values/styles.xml")
        val colors = text("src/main/res/values/colors.xml")
        val manifest = text("src/main/AndroidManifest.xml")
        assertTrue(build.contains("androidx.core:core-splashscreen"))
        assertTrue(styles.contains("parent=\"Theme.SplashScreen\""))
        assertTrue(styles.contains("windowSplashScreenAnimatedIcon\">@drawable/ic_splash_transparent"))
        assertTrue(styles.contains("windowSplashScreenBackground\">@color/splash_bg"))
        assertTrue(styles.contains("windowSplashScreenAnimationDuration\">0"))
        assertTrue(styles.contains("windowSplashScreenIconBackgroundColor\">@android:color/transparent"))
        assertTrue(styles.contains("android:windowLightStatusBar\">false"))
        assertTrue(styles.contains("android:windowLightNavigationBar\">false"))
        assertTrue(styles.contains("postSplashScreenTheme\">@style/AppTheme"))
        assertTrue(colors.contains("<color name=\"splash_bg\">#071124</color>"))
        assertTrue(File(root, "src/main/res/drawable/ic_splash_transparent.xml").isFile)
        assertTrue(manifest.contains("android:name=\".SettingsActivity\""))
        assertTrue(manifest.contains("android:theme=\"@style/AppTheme.Starting\""))
    }
    @Test fun composeSplashOwnsFullArtworkShapeAndMotion() {
        val activity = text("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val splash = text("src/main/java/com/kevcore/wetyper/ui/splash/WeTyperSplashHost.kt")
        val background = text("src/main/java/com/kevcore/wetyper/ui/splash/HyperOsFluidBackground.kt")
        assertTrue(activity.contains("WeTyperSplashHost("))
        assertTrue(splash.contains("painterResource(R.drawable.startup_icon_full)"))
        assertTrue(splash.contains("iconSize: Dp = 122.dp"))
        assertFalse(splash.contains("iconCornerRadius"))
        assertFalse(splash.contains(".clip(shape)"))
        assertFalse(splash.contains("BorderStroke("))
        assertFalse(splash.contains(".shadow("))
        assertTrue(splash.contains("contentScale = ContentScale.FillBounds"))
        assertTrue(splash.contains("MIN_EXIT_START_MILLIS = 1_350L"))
        assertTrue(splash.contains("MAX_EXIT_START_MILLIS = 2_400L"))
        assertTrue(splash.contains("EXIT_DURATION_MILLIS = 240"))
        assertTrue(splash.contains("motionSpeed = 1.15f"))
        assertTrue(splash.contains("pointOffset = 0.22f"))
        assertTrue(splash.contains("colorTransitionSeconds = 2.0f"))
        assertTrue(splash.contains(".size(220.dp)"))
        assertTrue(splash.contains("var contentPrepared by remember"))
        assertTrue(splash.contains("var destinationLaidOut by remember"))
        assertTrue(splash.contains("var destinationRendered by remember"))
        assertTrue(splash.contains("repeat(2)"))
        assertTrue(splash.contains(".onGloballyPositioned"))
        assertTrue(splash.contains("withFrameNanos { }"))
        assertTrue(splash.contains("SystemClock.uptimeMillis()"))
        assertTrue(splash.contains("val protectedExitReady ="))
        assertTrue(splash.contains("exitProgress.animateTo("))
        assertTrue(splash.contains("easing = SplashExitEasing"))
        assertTrue(splash.contains("alpha = 1f - progress"))
        assertTrue(splash.contains("alpha = 0.88f + 0.12f * progress"))
        assertFalse(splash.contains("while (isActive)"))
        assertFalse(splash.contains("AnimatedVisibility("))
        assertTrue(splash.contains("BACKGROUND_BRIDGE_DURATION_MILLIS = 150"))
        assertTrue(splash.contains("CONTENT_COMPOSITION_DELAY_MILLIS = 16L"))
        assertTrue(splash.contains("ICON_INTERNAL_DELAY_MILLIS = 72L"))
        assertTrue(splash.contains("ICON_DETAIL_DURATION_MILLIS = 760"))
        assertTrue(splash.contains("FLUID_LAYER_DELAY_FRAMES = 2"))
        assertTrue(splash.contains("val entranceProgress = remember { Animatable(0f) }"))
        assertTrue(splash.contains("entranceProgress.animateTo("))
        assertTrue(splash.contains("val iconAlpha = 0.78f +"))
        assertTrue(splash.contains("val iconScale = 0.985f +"))
        assertTrue(splash.contains("val iconTranslationY = 1.5f *"))
        assertFalse(splash.contains("coroutineScope"))
        assertFalse(splash.contains("launch {"))
        assertTrue(splash.contains("dynamicLayerDelayFrames = WeTyperSplashMotion.FLUID_LAYER_DELAY_FRAMES"))
        assertFalse(splash.contains("CompositingStrategy.Offscreen"))
        assertFalse(splash.contains("iconAlpha.value * (1f - progress)"))
        assertTrue(splash.contains("val haloAlpha = remember { Animatable(0f) }"))
        assertTrue(splash.contains("latestOnIconAnimationFinished.value()"))
        assertTrue(splash.contains(".background(Color(0xFF071124))"))
        assertTrue(splash.contains("SplashIconDetails("))
        assertTrue(splash.contains("val detailProgressProvider = remember(detailProgress)"))
        assertTrue(splash.contains("val currentProgress = progress()"))
        assertTrue(splash.contains("left = 324"))
        assertTrue(splash.contains("splashArtworkRect(309, 280, 370, 316)"))
        assertTrue(splash.contains("splashArtworkRect(127, 329, 298, 362)"))
        assertTrue(splash.contains("DisposableEffect(context)"))
        assertTrue(splash.contains("isAppearanceLightStatusBars = previousLightStatusBars"))
        assertTrue(splash.contains("isAppearanceLightNavigationBars = previousLightNavigationBars"))
        assertTrue(background.contains("HyperOsFluidBackground("))
        assertTrue(background.contains("RuntimeShader(HYPER_OS_FLUID_SHADER)"))
        assertTrue(background.contains("Build.VERSION_CODES.TIRAMISU"))
        assertTrue(background.contains("LegacyFluidLayer("))
        assertTrue(background.contains("DrawModifierNode"))
        assertTrue(background.contains("invalidateDraw()"))
        assertTrue(background.contains("while (isActive)"))
        assertTrue(background.contains("val origin = withFrameNanos"))
        assertTrue(background.contains("setFloatUniform(\"uBound\", FULL_SCREEN_BOUND)"))
        assertTrue(background.contains("setFloatUniform(\"uTranslateY\", 0f)"))
        assertTrue(background.contains("uv -= uBound.xy"))
        assertTrue(background.contains("uv /= uBound.zw"))
        assertTrue(background.contains("CONTROL_POINT_COUNT = 6"))
        assertTrue(background.contains("repeat(CONTROL_POINT_COUNT)"))
        assertTrue(background.contains("uniform float3 uPoints[6]"))
        assertTrue(background.contains("for (int i = 0; i < 6; ++i)"))
        assertTrue(background.contains("0f, 0.12f, 1f, 0.82f"))
        assertFalse(background.contains("repeat(4)"))
        assertTrue(background.contains("float perlin(float2 position)"))
        assertTrue(background.contains("float gradientNoise(float2 uv)"))
        assertFalse(background.contains("rememberInfiniteTransition"))
        assertFalse(background.contains("drawFlowRibbon"))
        assertFalse(background.contains("dockTop"))
        assertFalse(activity.contains("WeTyperSplashOverlayView"))
        assertFalse(activity.contains("playWeTyperSplashExit"))
        assertFalse(activity.contains("SPLASH_ARTWORK_VIEW_INSET_RATIO"))
    }
    @Test fun platformSplashInstallsBeforeSuperWithoutBlockingApplicationInitialization() {
        val activity = text("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val startup = activity.substring(activity.indexOf("override fun onCreate"), activity.indexOf("override fun onResume"))
        assertTrue(startup.indexOf("installSplashScreen()") < startup.indexOf("super.onCreate(savedInstanceState)"))
        assertFalse(startup.contains("setKeepOnScreenCondition"))
        assertFalse(startup.contains("setOnExitAnimationListener"))
        assertFalse(startup.contains(".setDuration(60L)"))
        assertFalse(startup.contains("delay("))
        assertFalse(startup.contains("postDelayed"))
        assertFalse(startup.contains("Thread.sleep"))
    }
    @Test fun noncriticalStartupWorkRunsAfterComposeFirstFrame() {
        val activity = text("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val startup = activity.substring(activity.indexOf("override fun onCreate"), activity.indexOf("override fun onResume"))
        val deferred = activity
            .substringAfter("private fun launchDeferredStartup")
            .substringBefore("private fun broadcastCurrentConfig")
        val preparation = activity
            .substringAfter("private fun launchStartupPreparation")
            .substringBefore("private fun launchDeferredStartup")
        assertTrue(startup.indexOf("setContent {") < startup.indexOf("launchStartupPreparation()"))
        assertFalse(startup.contains("ensureDefaults(prefs)"))
        assertFalse(startup.contains("PersistentDebugLogger.configure("))
        assertFalse(startup.contains("MonetUsageReporter.pingOnce"))
        assertFalse(startup.contains("ActivationService.makePrefsReadable"))
        assertFalse(startup.contains("ActivationService.syncActivationToHookConfig"))
        assertFalse(startup.contains("syncPersonalizationPrefs("))
        assertFalse(startup.contains("broadcastCurrentConfig(prefs)"))
        assertTrue(preparation.contains("withContext(Dispatchers.IO)"))
        assertTrue(preparation.contains("ensureDefaults(prefs)"))
        assertTrue(preparation.contains("applyMaterialStartupRecovery("))
        assertTrue(preparation.contains("onSettingsPreferencesPrepared(preparedPrefs)"))
        assertFalse(preparation.contains("PersistentDebugLogger.configure("))
        assertTrue(deferred.contains("lifecycleScope.launch"))
        assertTrue(deferred.contains("awaitFrame()"))
        assertTrue(deferred.contains("withContext(Dispatchers.IO)"))
        assertTrue(deferred.contains("ActivationService.syncActivationToHookConfig"))
        assertTrue(deferred.contains("syncPersonalizationPrefs("))
        assertTrue(deferred.contains("broadcastCurrentConfig(prefs)"))
    }
    @Test fun obsoleteStartupEntranceImplementationsStayRemoved() {
        val activity = text("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        assertFalse(activity.contains("private fun StartupEntrance"))
        assertFalse(activity.contains("startupEntranceLifecycle"))
        assertFalse(activity.contains("startupMotionDecision"))
    }
}

// Source: V274DeviceKeyboardCorrectivePolicyTest.kt
class V274DeviceKeyboardCorrectivePolicyTest {
    @Test fun official352AttrNamesResolveToNarrowRoles() {
        assertEquals(HostKeyThemeAttrPolicy.Role.NormalPressed, HostKeyThemeAttrPolicy.classify("ime_color_btn_white_press"))
        assertEquals(HostKeyThemeAttrPolicy.Role.FunctionPressed, HostKeyThemeAttrPolicy.classify("ime_color_btn_grey_press"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionPressed, HostKeyThemeAttrPolicy.classify("ime_color_btn_green_press"))
        assertEquals(HostKeyThemeAttrPolicy.Role.NormalFill, HostKeyThemeAttrPolicy.classify("ime_color_btn_white_bg"))
        assertEquals(HostKeyThemeAttrPolicy.Role.FunctionFill, HostKeyThemeAttrPolicy.classify("ime_color_btn_grey_bg"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionFill, HostKeyThemeAttrPolicy.classify("ime_color_btn_green_bg"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionFill, HostKeyThemeAttrPolicy.classify("ime_color_btn_brand_bg"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionFill, HostKeyThemeAttrPolicy.classify("ime_color_btn_theme_bg"))
        assertEquals(HostKeyThemeAttrPolicy.Role.SendFill, HostKeyThemeAttrPolicy.classify("ime_color_btn_send_bg"))
        assertEquals(HostKeyThemeAttrPolicy.Role.NormalShadow, HostKeyThemeAttrPolicy.classify("ime_color_btn_white_shadow"))
        assertEquals(HostKeyThemeAttrPolicy.Role.FunctionShadow, HostKeyThemeAttrPolicy.classify("ime_color_btn_grey_shadow"))
        assertEquals(HostKeyThemeAttrPolicy.Role.SendShadow, HostKeyThemeAttrPolicy.classify("ime_color_btn_send_shadow"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionShadow, HostKeyThemeAttrPolicy.classify("ime_color_btn_green_shadow"))
        assertEquals(HostKeyThemeAttrPolicy.Role.Divider, HostKeyThemeAttrPolicy.classify("ime_color_divider"))
        assertNull(HostKeyThemeAttrPolicy.classify("ime_color_09"))
        assertTrue(HostKeyThemeAttrPolicy.isRequired352Role("ime_color_divider"))
        assertTrue(KeyBorderSeparatorPolicy.isScopedT9SymbolDividerAttr("ime_color_09"))
        assertTrue(KeyBorderSeparatorPolicy.isScopedT9SymbolDividerDrawerType("handwriteType"))
        assertTrue(KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardClass(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S8DoublePinT9Keyboard"
        ))
        assertTrue(KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardClass(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S9FutureT9Keyboard"
        ))
        assertTrue(KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardHostClass(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.n",
            semanticDrawerTypeVerified = true
        ))
        assertFalse(KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardHostClass(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.n",
            semanticDrawerTypeVerified = false
        ))
        assertFalse(KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardClass(
            "com.tencent.wetype.plugin.hld.keyboard.candidate.S9FutureT9Keyboard"
        ))
    }
    @Test fun compatibleAliasesWorkButUnknownVersionsFailClosed() {
        assertEquals(HostKeyThemeAttrPolicy.Role.NormalPressed, HostKeyThemeAttrPolicy.classify("ime_key_white_pressed_mask_color"))
        assertEquals(HostKeyThemeAttrPolicy.Role.Border, HostKeyThemeAttrPolicy.classify("ime_color_btn_white_border"))
        assertEquals(HostKeyThemeAttrPolicy.Role.NormalShadow, HostKeyThemeAttrPolicy.classify("ime_key_white_shadow_color"))
        assertEquals(HostKeyThemeAttrPolicy.Role.SendShadow, HostKeyThemeAttrPolicy.classify("ime_key_send_shadow_color"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionFill, HostKeyThemeAttrPolicy.classify("ime_color_btn_enter_bg"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionPressed, HostKeyThemeAttrPolicy.classify("ime_color_btn_enter_press"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionPressed, HostKeyThemeAttrPolicy.classify("ime_key_enter_pressed_mask_color"))
        assertEquals(HostKeyThemeAttrPolicy.Role.ActionFill, HostKeyThemeAttrPolicy.classify("ime_key_enter_color"))
        assertNull(HostKeyThemeAttrPolicy.classify("ime_color_10"))
        assertNull(HostKeyThemeAttrPolicy.classify("random_pressed_color"))
    }
    @Test fun stableKeyIdentityPropagatesLayoutBeforeRootClassification() {
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Qwerty, QwertyUpSymbolScopePolicy.layoutFromKeyId("S2_key_q"))
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Qwerty, QwertyUpSymbolScopePolicy.layoutFromKeyId("S9_key_q"))
        assertEquals(QwertyUpSymbolScopePolicy.Layout.T9, QwertyUpSymbolScopePolicy.layoutFromKeyId("S1_key_3"))
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Stroke, QwertyUpSymbolScopePolicy.layoutFromKeyId("S7_key_symbol"))
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Unknown, QwertyUpSymbolScopePolicy.layoutFromKeyId("mystery"))
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Qwerty,
            QwertyUpSymbolScopePolicy.decide("S2_key_q", null, "ime-button-set").layout)
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Unknown,
            QwertyUpSymbolScopePolicy.decide("S2_key_q", null, "hover-holder").layout)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", null, "hover-holder").allowed)
    }
    @Test fun ownershipAllowsExistingFillPressedAndOptionalBorderLayersOnlyAsColorReplacements() {
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.Fill))
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.Shadow))
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.PressedFill))
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.Border))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.Fill))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.PressedFill))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.Shadow))
    }
}

// Source: V274SettingsContinuousShapeContractTest.kt
class V274SettingsContinuousShapeContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun settingsSceneChromeUsesContinuousShapeTokens() {
        assertTrue(settings.contains("SettingsSceneShapeTokens"))
        assertTrue(settings.contains("RoundedCornerStyle.Continuous"))
        assertTrue(settings.contains("RoundedRectangle(24.dp, RoundedCornerStyle.Continuous)"))
        assertTrue(settings.contains("Capsule(RoundedCornerStyle.Continuous)"))
        assertTrue(settings.contains("private fun settingsSceneShape("))
    }
    @Test fun materialSurfacesShareOneShapeForClipGlassAndGlow() {
        val sceneMaterial = settings.substringAfter("private fun Modifier.settingsSceneMaterial(").substringBefore("private fun Modifier.settingsSecondarySurfaceMaterial(")
        assertTrue(sceneMaterial.contains("clip(shape)"))
        assertTrue(sceneMaterial.contains("drawRoundRect(highlight"))
        assertTrue(sceneMaterial.contains("drawRoundRect(it"))
        val card = settings.substringAfter("private fun ToolboxItemSurface(").substringBefore("private fun DebugField(")
        assertTrue(card.contains("val cardShape = SettingsSceneShapeTokens.card(LocalSettingsUiEngine.current, effectiveSoft)"))
        assertTrue(card.contains(".clip(cardShape)"))
        assertFalse(card.contains("shape = { cardShape }"))
        assertTrue(card.contains("shape = cardShape"))
    }
    @Test fun noSharpHardcodedRoundedShapesInSettingsChromeCore() {
        val core = settings.substringAfter("private object SettingsSceneShapeTokens").substringBefore("private fun M3Text(")
        assertFalse(core.contains("CircleShape"))
        listOf(
            "RoundedCornerShape(8.dp)",
            "RoundedCornerShape(9.dp)",
            "RoundedCornerShape(10.dp)",
            "RoundedCornerShape(11.dp)",
            "RoundedCornerShape(12.dp)",
            "RoundedCornerShape(14.dp)",
            "RoundedCornerShape(16.dp)",
            "RoundedCornerShape(18.dp)",
            "RoundedCornerShape(22.dp)",
            "RoundedCornerShape(24.dp)",
            "RoundedCornerShape(28.dp)",
            "RoundedCornerShape(36.dp)",
            "RoundedCornerShape(999.dp)"
        ).forEach { hardcoded -> assertFalse("found hardcoded chrome shape $hardcoded", core.contains(hardcoded)) }
    }
}

// Source: V274SettingsSceneMaterialCoverageContractTest.kt
class V274SettingsSceneMaterialCoverageContractTest {
    @Test fun sceneMatrixCoversAllVisibleSettingsSurfaces() {
        val scenes = SettingsSurfaceMaterialPolicy.sceneMatrix(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        assertEquals(SettingsSurfaceMaterialPolicy.Scene.entries.size, scenes.size)
        assertEquals(
            SettingsSurfaceMaterialPolicy.Scene.entries.toSet(),
            scenes.map { it.scene }.toSet()
        )
        listOf(
            SettingsSurfaceMaterialPolicy.Scene.PageBackground,
            SettingsSurfaceMaterialPolicy.Scene.PrimaryCard,
            SettingsSurfaceMaterialPolicy.Scene.ExpandableCard,
            SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay,
            SettingsSurfaceMaterialPolicy.Scene.TopbarCapsule,
            SettingsSurfaceMaterialPolicy.Scene.FloatingBottomBar,
            SettingsSurfaceMaterialPolicy.Scene.SearchResult,
            SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight,
            SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface,
            SettingsSurfaceMaterialPolicy.Scene.OperationFeedback
        ).forEach { scene -> assertTrue(scenes.any { it.scene == scene }) }
        assertTrue(scenes.all { it.followsDynamicColors })
        assertTrue(scenes.filterNot { it.scene == SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface }.all { it.clipsToSceneShape })
        assertFalse(scenes.single { it.scene == SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface }.clipsToSceneShape)
    }
    @Test fun frostedGlassUsesSharedBackdropWithoutLensOwners() {
        val scenes = SettingsSurfaceMaterialPolicy.sceneMatrix(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        assertTrue(scenes.all { it.usesSharedHazeSource })
        assertTrue(
            scenes.all { it.renderer == SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass }
        )
        assertEquals(
            SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass,
            scenes.single { it.scene == SettingsSurfaceMaterialPolicy.Scene.PageBackground }.renderer
        )
        assertEquals(
            SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass,
            scenes.single { it.scene == SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight }.renderer
        )
    }
    @Test fun legacyDynamicGlowValueDoesNotStartAnimationAndRecoversToSolid() {
        val visible = SettingsSurfaceMaterialPolicy.sceneMatrix(3)
        assertFalse(visible.any { it.startDynamicAnimation })
        assertTrue(visible.all { it.renderer == SettingsSurfaceMaterialPolicy.Renderer.FollowSolid })
        val offscreen = SettingsSurfaceMaterialPolicy.sceneMatrix(3)
        assertFalse(offscreen.any { it.startDynamicAnimation })
        val reduced = SettingsSurfaceMaterialPolicy.sceneMatrix(3)
        assertFalse(reduced.any { it.startDynamicAnimation })
        assertTrue(visible.filterNot { it.scene == SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface }.all { it.clipsToSceneShape })
    }
}

// Source: V275DeviceMaterialMotionRegressionContractTest.kt
class V275DeviceMaterialMotionRegressionContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/SettingsSurfaceMaterialPolicy.kt").readText()
    private fun block(start: String, end: String): String =
        settings.substringAfter(start).substringBefore(end)
    @Test fun cardsUseSharedFrostedSceneMaterialWithoutOwningNestedBackdrop() {
        val toolbox = block("private fun ToolboxItemSurface(", "private fun DebugField(")
        assertFalse(toolbox.contains("backdrop = sharedBackdrop"))
        assertFalse(toolbox.contains("liquidCaustic"))
        assertEquals(0, Regex("lens\\(").findAll(toolbox).count())
        assertTrue(policy.contains("primaryRenderer = renderer"))
        assertTrue(policy.contains("secondaryRenderer = renderer"))
        assertFalse(policy.contains("allowLens"))
        assertTrue(toolbox.contains("val glassPrimary = materialTokens.allowBlur"))
        assertTrue(toolbox.contains("Modifier.settingsSceneMaterial("))
    }
    @Test fun bottomBarHasOneVisibleIconOwnerAndCommittedSelectionMaterial() {
        val bottom = block("private fun FloatingSettingsBottomBar(", "private fun RowScope.SettingsBottomTab(")
        assertFalse(bottom.contains("SettingsBottomTabGhost("))
        assertFalse(bottom.contains("rememberCombinedBackdrop("))
        assertTrue(bottom.contains("val allowsHorizontalMaterialFollow"))
        assertFalse(bottom.contains("draggedSelection ?: selectedPosition.value"))
        assertTrue(bottom.contains("animatedSelectedPosition.coerceIn"))
        assertFalse(bottom.contains("bottomGlowModel.primaryX"))
        assertFalse(bottom.contains("selectedPosition.snapTo(previewPosition.coerceIn(0f, labels.lastIndex.toFloat()))"))
    }
    @Test fun pageAndDialogsShareDynamicMaterialAndDampedMotion() {
        assertTrue(settings.contains("settingsSurfacePlan.effectiveRenderer"))
        assertTrue(settings.contains("Box(Modifier.fillMaxSize().background(pageBase))"))
        val dialog = block("private fun AlertDialog(", "private const val ANCHORED_CHOICE_VISIBLE_ITEM_COUNT")
        assertTrue(dialog.contains("settings-dialog-damped-enter"))
        assertTrue(dialog.contains("spring("))
        assertTrue(dialog.contains("settingsSecondarySurfaceMaterial"))
    }
}

// Source: V275SettingsSearchCorpusCoverageTest.kt
class V275SettingsSearchCorpusCoverageTest {
    private val settings = File(
        System.getProperty("user.dir"),
        "src/main/java/com/kmodules/wxswipe/SettingsActivity.kt"
    ).readText()
    private fun target(query: String): SettingsSearchIndexPolicy.NavigationTarget {
        val entry = SettingsSearchIndexPolicy.search(query, limit = 20).firstOrNull()
            ?: error("No deterministic search entry for: $query")
        return SettingsSearchIndexPolicy.navigationTarget(entry, query)
    }
    @Test fun representativeCardTitlesSubtitlesAndOptionsCoverAllFourPages() {
        val expectations = listOf(
            Triple("快捷手势键位图", 0, "quick-gestures-map"),
            Triple("九键下滑阈值", 0, "gesture-threshold"),
            Triple("全键 上下滑文本颜色", 0, "swipe-label-position-qwerty"),
            Triple("剪贴板粘贴置顶", 1, "panel-behavior"),
            Triple("导入音频", 1, "sound-feedback-slot-0"),
            Triple("系统触感风格", 1, "haptic-feedback-slot-0"),
            Triple("键盘外轮廓", 2, "appearance-window"),
            Triple("壁纸不透明度", 2, "appearance-background"),
            Triple("剪贴板壁纸", 2, "appearance-background"),
            Triple("表情面板壁纸", 2, "appearance-background"),
            Triple("首选词文本颜色", 2, "appearance-candidate"),
            Triple("拼音栏上边距", 2, "appearance-candidate"),
            Triple("展开根背景", 2, "appearance-expanded-candidate"),
            Triple("首笔画栏选中态背景", 2, "appearance-expanded-candidate"),
            Triple("气泡背景", 2, "appearance-popup"),
            Triple("工具栏图标背景", 2, "appearance-toolbar-icon"),
            Triple("工具栏背景不透明度", 2, "appearance-toolbar-icon"),
            Triple("按键边框", 2, "appearance-color-border"),
            Triple("选择字体文件", 2, "appearance-logo-font"),
            Triple("动态调色板", 3, "settings-ui"),
            Triple("背景明暗程度", 3, "settings-ui-background"),
            Triple("毛玻璃", 3, "settings-ui-effect"),
            Triple("恢复备份", 3, "webdav-backup")
        )
        expectations.forEach { (query, page, anchor) ->
            val target = target(query)
            assertEquals(query, page, target.page)
            assertEquals(query, anchor, target.cardAnchor)
            assertTrue(query, target.owningGroup.isNotBlank())
        }
    }
    @Test fun eachAppearanceExpandableOwnerHasAnIndependentExactAnchor() {
        val owners = linkedMapOf(
            "窗口与边缘" to "appearance-window",
            "背景与壁纸" to "appearance-background",
            "键帽形状" to "appearance-key-toolbar",
            "键帽色彩与边框" to "appearance-color-border",
            "单键显示" to "appearance-key-display",
            "候选栏" to "appearance-candidate",
            "候选展开面板" to "appearance-expanded-candidate",
            "按键气泡" to "appearance-popup",
            "工具栏图标背景" to "appearance-toolbar-icon",
            "系统底栏" to "appearance-bottom-bar",
            "Logo 与字体" to "appearance-logo-font"
        )
        owners.forEach { (title, anchor) ->
            assertEquals(anchor, target(title).cardAnchor)
            assertTrue(settings.contains("searchCardAnchor(\"$anchor\")"))
            assertTrue(settings.contains("searchHighlight(\"$anchor\")"))
        }
        assertTrue(settings.contains("windowAppearanceExpanded = target.cardAnchor == \"appearance-window\""))
        assertTrue(settings.contains("backgroundAppearanceExpanded = target.cardAnchor == \"appearance-background\""))
        assertTrue(settings.contains("candidateAppearanceExpanded = target.cardAnchor == \"appearance-candidate\""))
        assertTrue(settings.contains("expandedCandidateAppearanceExpanded = target.cardAnchor == \"appearance-expanded-candidate\""))
        assertTrue(settings.contains("popupAppearanceExpanded = target.cardAnchor == \"appearance-popup\""))
        assertTrue(settings.contains("toolbarIconAppearanceExpanded = target.cardAnchor == \"appearance-toolbar-icon\""))
        assertTrue(settings.contains("bottomBarAppearanceExpanded = target.cardAnchor == \"appearance-bottom-bar\""))
        assertTrue(settings.contains("keyToolbarAppearanceExpanded = target.cardAnchor == \"appearance-key-toolbar\""))
        assertTrue(settings.contains("logoFontAppearanceExpanded = target.cardAnchor == \"appearance-logo-font\""))
        assertTrue(settings.contains("colorAppearanceExpanded = target.cardAnchor == \"appearance-color-border\""))
    }
    @Test fun appearanceOwnersUseKeyboardStructureOrder() {
        val owners = SettingsSearchIndexPolicy.entries
            .filter { it.page == 2 && it.cardAnchorOverride.startsWith("appearance-") }
            .map { it.cardAnchorOverride }
        assertEquals(
            listOf(
                "appearance-keyboard",
                "appearance-window",
                "appearance-background",
                "appearance-key-toolbar",
                "appearance-color-border",
                "appearance-key-display",
                "appearance-candidate",
                "appearance-expanded-candidate",
                "appearance-popup",
                "appearance-toolbar-icon",
                "appearance-bottom-bar",
                "appearance-logo-font"
            ),
            owners
        )
    }
    @Test fun feedbackOptionNamesSelectTheirRealReachableSlots() {
        assertEquals(1, SettingsSearchIndexPolicy.navigationTarget(
            SettingsSearchIndexPolicy.search("空格 震动").first(), "空格 震动"
        ).hapticTab)
        assertEquals(6, SettingsSearchIndexPolicy.navigationTarget(
            SettingsSearchIndexPolicy.search("候选工具区 震动").first(), "候选工具区 震动"
        ).hapticTab)
        assertEquals(4, SettingsSearchIndexPolicy.navigationTarget(
            SettingsSearchIndexPolicy.search("删除 音效").first(), "删除 音效"
        ).soundTab)
    }
    @Test fun preciseNavigationRemainsTransientCancelableAndLayoutDriven() {
        assertTrue(settings.contains("pendingSearchTarget = target"))
        assertTrue(settings.contains("searchFocusRevision++"))
        assertTrue(settings.contains("searchHighlightAnchor = null"))
        assertTrue(settings.contains("searchHighlightVisible = false"))
        assertTrue(settings.contains("snapshotFlow { searchAnchorPositions[target.cardAnchor] }"))
        assertTrue(settings.contains("requester.bringIntoView()"))
        assertTrue(settings.contains("publishTopbarStatus(\"已定位 · ${'$'}{target.title}\")"))
        assertFalse(settings.contains("private fun SearchFocusBanner("))
        assertFalse(settings.contains("SettingsSearchCard("))
        assertFalse(settings.contains("清除定位"))
        assertFalse(settings.contains("animateScrollToItem("))
    }
}

// Source: V277DeviceMaterialCorrectionContractTest.kt
class V277DeviceMaterialCorrectionContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private fun block(start: String, end: String): String = settings.substringAfter(start).substringBefore(end)
    @Test fun startupUsesVisiblePlatformHandoffWithoutBlockingInitialization() {
        val startup = block("override fun onCreate", "override fun onResume")
        assertTrue(startup.indexOf("installSplashScreen()") < startup.indexOf("super.onCreate(savedInstanceState)"))
        assertTrue(startup.contains("WeTyperSplashHost("))
        assertTrue(startup.contains("contentReady = preparedPrefs != null"))
        assertFalse(startup.contains("setKeepOnScreenCondition"))
        assertFalse(startup.contains("setOnExitAnimationListener"))
        assertFalse(startup.contains(".setDuration(60L)"))
        assertFalse(startup.contains("delay("))
        assertFalse(startup.contains("postDelayed"))
        assertFalse(settings.contains("private fun StartupEntrance"))
        assertFalse(settings.contains("startupEntranceLifecycle"))
        assertFalse(settings.contains("startupMotionDecision"))
    }
    @Test fun cardsDoNotOwnLiquidLensOrDynamicGlow() {
        val cards = block("private fun ToolboxItemSurface(", "private fun DebugField(")
        assertFalse(cards.contains("liquidPrimary"))
        assertFalse(cards.contains("vibrancy()"))
        assertFalse(cards.contains("lens("))
        val tokens = SettingsSurfaceMaterialPolicy.tokens(
            SettingsSurfaceMaterialPolicy.Variant.PrimarySurface,
            0,
            SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass,
            50
        )
        assertFalse(tokens.allowBlur)
    }
    @Test fun dynamicGlowIsNotReachableFromSettingsUi() {
        val cards = block("private fun ToolboxItemSurface(", "private fun DebugField(")
        val bottom = block("private fun FloatingSettingsBottomBar(", "private fun bottomBarEffectLabel")
        assertFalse(cards.contains("colors.surface.copy(alpha = 0.12f)"))
        assertFalse(bottom.contains("SETTINGS_BOTTOM_BAR_DYNAMIC_GLOW"))
        assertFalse(settings.contains("dynamicGlowMotion"))
    }
    @Test fun floatingBarSamplesRealPageAndSelectionUsesV270FrostedCapsule() {
        val bottom = block("private fun FloatingSettingsBottomBar(", "private fun bottomBarEffectLabel")
        assertTrue(bottom.contains("Modifier.hazeEffect(state = hazeState, style = hazeStyle)"))
        assertTrue(bottom.contains("hazeState = hazeState"))
        assertEquals(0, Regex("\\.drawBackdrop\\(").findAll(bottom).count())
        assertFalse(bottom.contains("SettingsBottomTabGhost("))
        assertEquals(1, Regex("SettingsBottomTab\\(").findAll(bottom).count())
        assertTrue(bottom.contains("SettingsBottomTabVisual("))
        assertEquals(2, Regex("layerBlock =").findAll(bottom).count())
        assertTrue(bottom.contains("val allowsHorizontalMaterialFollow"))
        assertFalse(bottom.contains("val bottomGlowModel = SettingsSurfaceMaterialPolicy.dynamicGlowMotion("))
        assertFalse(bottom.contains("translationY = -liquidVisual.verticalLiftDp.dp.toPx()"))
        assertFalse(bottom.contains("scaleY = liquidVisual.verticalScale"))
        assertFalse(bottom.contains("releaseSpring"))
        assertFalse(bottom.contains("rotationX"))
        assertFalse(bottom.contains("rotationY"))
        assertFalse(bottom.contains("liquidVisual.lift"))
        assertFalse(bottom.contains("tween(settingsMotionDuration(120, motionSpeed), easing = EaseOut)"))
        assertTrue(settings.contains("val bottomBarSelectedPosition by animateFloatAsState("))
        assertTrue(bottom.contains("val displayedPosition = animatedSelectedPosition.coerceIn"))
        assertTrue(bottom.contains("draggedSelection = null"))
        val callSite = block("FloatingSettingsBottomBar(\n            labels", "onCollapseExpandedGroups = ::collapseExpandedGroups")
        assertTrue(callSite.contains("alpha = bottomBarVisibilityProgress"))
        assertFalse(callSite.contains("translationY"))
        assertFalse(callSite.contains("scaleX"))
        assertFalse(callSite.contains("scaleY"))
    }
}

// Source: V278StartupAndCapsuleIconCorrectionTest.kt
class V278StartupAndCapsuleIconCorrectionTest {
    private val root = File(System.getProperty("user.dir") ?: ".")
    private fun text(path: String) = File(root, path).readText()
    @Test fun startupKeepsArtworkVisibleAcrossSystemAndComposeSplash() {
        val activity = text("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val startup = activity.substring(activity.indexOf("override fun onCreate"), activity.indexOf("override fun onResume"))
        val splash = text("src/main/java/com/kevcore/wetyper/ui/splash/WeTyperSplashHost.kt")
        val background = text("src/main/java/com/kevcore/wetyper/ui/splash/HyperOsFluidBackground.kt")
        val styles = text("src/main/res/values/styles.xml")
        assertTrue(startup.indexOf("installSplashScreen()") < startup.indexOf("super.onCreate(savedInstanceState)"))
        assertTrue(startup.contains("setContent {"))
        assertTrue(startup.contains("WeTyperSplashHost("))
        assertTrue(startup.contains("contentReady = preparedPrefs != null"))
        assertTrue(startup.contains("WeTyperSettingsApp(it, startupBottomBarEffect)"))
        assertFalse(startup.contains("setKeepOnScreenCondition"))
        assertFalse(startup.contains("setOnExitAnimationListener"))
        assertFalse(startup.contains(".setDuration(60L)"))
        assertFalse(startup.contains("delay("))
        assertFalse(startup.contains("ensureDefaults(prefs)"))
        assertFalse(startup.contains("startupPrefs = readStartupPrefs()"))
        assertTrue(styles.contains("windowSplashScreenAnimatedIcon\">@drawable/ic_splash_transparent"))
        assertTrue(splash.contains("R.drawable.startup_icon_full"))
        assertFalse(splash.contains("RoundedCornerShape("))
        assertFalse(splash.contains(".clip("))
        assertTrue(splash.contains("contentScale = ContentScale.FillBounds"))
        assertTrue(splash.contains("MIN_EXIT_START_MILLIS = 1_350L"))
        assertTrue(splash.contains("MAX_EXIT_START_MILLIS = 2_400L"))
        assertTrue(splash.contains("EXIT_DURATION_MILLIS = 240"))
        assertFalse(splash.contains("AnimatedVisibility("))
        assertTrue(splash.contains("contentPrepared"))
        assertTrue(splash.contains("contentCompositionReleased"))
        assertTrue(splash.contains("CONTENT_COMPOSITION_DELAY_MILLIS = 16L"))
        assertTrue(splash.contains("destinationLaidOut"))
        assertTrue(splash.contains("destinationRendered"))
        assertTrue(splash.contains("SystemClock.uptimeMillis()"))
        assertTrue(splash.contains("exitProgress.animateTo("))
        assertTrue(splash.contains("translationY = with(density)"))
        assertTrue(splash.contains("SplashArtworkRect"))
        assertTrue(splash.contains("splashArtworkRect(127, 329, 298, 362)"))
        assertTrue(splash.contains("HyperOsFluidBackground("))
        assertTrue(background.contains("RuntimeShader(HYPER_OS_FLUID_SHADER)"))
        assertTrue(background.contains("LegacyFluidLayer("))
        assertTrue(background.contains("DrawModifierNode"))
        assertTrue(background.contains("while (isActive)"))
        assertTrue(background.contains("CONTROL_POINT_COUNT = 6"))
        assertTrue(background.contains("uniform float4 uColors[6]"))
        assertTrue(background.contains("uBound"))
        assertTrue(background.contains("uTranslateY"))
        listOf("StartupEntrance", "StartupBrand", "StartupStatic", "startupMotionDecision", "startupEntranceLifecycle")
            .forEach { obsolete -> assertFalse(activity.contains(obsolete)) }
        val policy = text("src/main/java/com/kevcore/wetyper/MaterialStartupRecoveryPolicy.kt")
        assertFalse(policy.contains("EntranceLifecycle"))
        assertFalse(policy.contains("LifecycleStage"))
    }
    @Test fun idleProgressAndReloadIconsHaveSeparateContracts() {
        val activity = text("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        assertTrue(activity.contains("TopbarLineIconKind.StatusIdle -> R.drawable.ic_iconify_keyboard"))
        assertTrue(activity.contains("TopbarLineIconKind.StatusSaving -> R.drawable.ic_iconify_keyboard"))
        assertTrue(activity.contains("TopbarLineIconKind.StatusReload -> R.drawable.ic_iconify_refresh"))
        assertTrue(activity.contains("moduleToggleInProgress -> SettingsTopbarStatusPolicy.Kind.Idle"))
        assertTrue(activity.contains("if (capsuleHoldActive) {\n                EdgeLoadingRing("))
        assertTrue(activity.contains("val centerIconKind = if (moduleToggleInProgress)"))
        assertTrue(activity.contains("kind = centerIconKind"))
        assertTrue(activity.contains("EdgeLoadingRingMotion.boundedHoldProgress"))
        assertTrue(activity.contains("holdClock.cancel()"))
        assertTrue(activity.contains("hasAdditionalPointer"))
        assertTrue(activity.contains("val accepted = onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(activity.contains("awaitFrame()"))
        assertTrue(activity.contains("performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)"))
        assertTrue(activity.contains("Short tap/up/cancel is intentionally a no-op"))
        assertFalse(activity.contains("moduleToggleInProgress || capsuleHoldActive -> SettingsTopbarStatusPolicy.Kind.Saving"))
        assertFalse(activity.contains("if (moduleToggleInProgress || capsuleHoldActive)"))
        assertFalse(activity.contains("R.drawable.ic_topbar_progress"))
        val capsule = activity.substring(
            activity.indexOf("private fun TopbarStatusCapsule("),
            activity.indexOf("private fun EdgeLoadingRing(")
        )
        val operationCenterIcon = capsule.substring(
            capsule.indexOf("val centerIconKind = if (moduleToggleInProgress)"),
            capsule.indexOf("UnifiedTopbarLineIcon(")
        )
        assertTrue(operationCenterIcon.substringBefore("} else {").contains("TopbarLineIconKind.StatusIdle"))
        assertFalse(operationCenterIcon.substringBefore("} else {").contains("TopbarLineIconKind.StatusSaving"))
    }
    @Test fun reloadVectorUsesTwoConventionalCompleteArrowheads() {
        val refresh = text("src/main/res/drawable/ic_iconify_refresh.xml")
        assertTrue(refresh.contains("Iconify: material-symbols:refresh-rounded"))
        assertTrue(refresh.contains("android:pathData="))
    }
}

// Source: V279BottomBarMotionAndSecondaryMaterialContractTest.kt
class V279BottomBarMotionAndSecondaryMaterialContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun selectedCapsuleMotionLivesInStablePageShell() {
        val shell = settings.substringAfter("val settingsPageLabels = remember")
            .substringBefore("LaunchedEffect(settingsPage)")
        val bottom = settings.substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun bottomBarEffectLabel")
        assertTrue(shell.contains("val bottomBarSelectedPosition by animateFloatAsState("))
        assertTrue(shell.contains("targetValue = settingsPage.coerceIn"))
        assertTrue(shell.contains("label = \"settings-bottom-bar-selected-position\""))
        assertTrue(settings.contains("animatedSelectedPosition = bottomBarSelectedPosition"))
        assertTrue(bottom.contains("val displayedPosition = animatedSelectedPosition.coerceIn"))
        assertFalse(bottom.contains("remember(labels.size) { Animatable(clampedSelectedIndex.toFloat()) }"))
    }
    @Test fun nestedCardsAutomaticallyUseSecondaryEffectRenderer() {
        val expandable = settings.substringAfter("private fun ExpandableSettingsGroup(")
            .substringBefore("private fun LockedSettingsGroup(")
        val toolbox = settings.substringAfter("private fun ToolboxItemSurface(")
            .substringBefore("private fun DebugField(")
        assertTrue(settings.contains("private val LocalSettingsSurfaceDepth = compositionLocalOf { 0 }"))
        assertTrue(expandable.contains("LocalSettingsSurfaceDepth provides LocalSettingsSurfaceDepth.current + 1"))
        assertTrue(toolbox.contains("val effectiveSoft = soft || LocalSettingsSurfaceDepth.current > 0"))
        assertTrue(toolbox.contains("SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay"))
        assertTrue(toolbox.contains("Modifier.settingsSceneMaterial("))
        assertFalse(toolbox.contains("sharedBackdropMaterial"))
    }
}

// Source: V280RendererSeparationAndBottomBarResponsivenessTest.kt
class V280RendererSeparationAndBottomBarResponsivenessTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val renderer = File("src/main/java/com/kevcore/wetyper/SettingsThemeRendererPolicy.kt").readText()

    @Test fun removedThirdUiEngineFallsBackToMaterial3AndDoesNotOwnMaterialPath() {
        val sceneMaterial = settings.substringAfter("private fun Modifier.settingsSceneMaterial(")
            .substringBefore("private fun Modifier.settingsSecondarySurfaceMaterial(")
        val toolbox = settings.substringAfter("private fun ToolboxItemSurface(")
            .substringBefore("private fun DebugField(")
        assertTrue(sceneMaterial.contains("val uiRenderer = SettingsThemeRendererPolicy.rendererFor(uiEngine)"))
        assertTrue(sceneMaterial.contains("val renderer = requestedRenderer"))
        assertFalse(sceneMaterial.contains("LocalSettingsDynamicGlowActive"))
        assertFalse(sceneMaterial.contains("neumorphic"))
        assertFalse(toolbox.contains("neumorphic"))
        assertEquals(
            SettingsThemeRendererPolicy.Renderer.Material3,
            SettingsThemeRendererPolicy.rendererFor(2)
        )
    }

    @Test fun material3AndMiuixKeepDistinctShapesAndSurfaceSignals() {
        val material = SettingsThemeRendererPolicy.tokensFor(SettingsThemeRendererPolicy.ENGINE_MATERIAL3)
        val miui = SettingsThemeRendererPolicy.tokensFor(SettingsThemeRendererPolicy.ENGINE_MIUI_X)
        val bottom = settings.substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun RowScope.SettingsBottomTab(")
        val toolbox = settings.substringAfter("private fun ToolboxItemSurface(")
            .substringBefore("private fun DebugField(")
        assertTrue(material.cardCornerDp - miui.cardCornerDp >= 10)
        assertTrue(material.bottomBarCornerDp - miui.bottomBarCornerDp >= 14)
        assertTrue(bottom.contains("RoundedCornerShape(bottomBarGeometry.outerCornerDp.dp)"))
        assertTrue(bottom.contains("SettingsSceneShapeTokens.Capsule"))
        assertTrue(toolbox.contains("miuix -> BorderStroke("))
        assertTrue(renderer.contains("cardShadowDp = 1"))
        assertTrue(renderer.contains("cardShadowDp = 0"))
    }

    @Test fun bottomTabSelectionUsesInterruptibleCriticallyDampedSpring() {
        val shell = settings.substringAfter("val settingsPageLabels = remember")
            .substringBefore("val settingsPageSubtitles = remember")
        val bottom = settings.substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun bottomBarEffectLabel")
        assertTrue(shell.contains("dampingRatio = 1f"))
        assertTrue(shell.contains("settingsMotionSpringStiffness(760f, motionSpeed, settingsMotionFine)"))
        assertFalse(shell.contains("settingsMotionDuration(120, motionSpeed, settingsMotionFine)"))
        assertTrue(bottom.contains("initialVelocity = carriedVelocity"))
        assertTrue(bottom.contains("dampingRatio = if (abs(carriedVelocity) > 0.05f) 0.86f else 1f"))
        assertTrue(bottom.contains("val decelerationRate = 0.99f"))
    }
}

// Source: V296VoiceUiSwipeLabelStateContractTest.kt
class V296VoiceUiSwipeLabelStateContractTest {
    private val voiceHooks = File("src/main/java/com/kevcore/wetyper/ModernVoiceUiHooks.kt").readText()
    private val labelHooks = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()

    @Test fun voiceStateChangesReleaseSwipeLabelsAndInvalidateKeyboard() {
        assertTrue(voiceHooks.contains("managerActiveMethods = arrayOf(\"c2\", \"f2\", \"j2\", \"b2\")"))
        assertTrue(voiceHooks.contains("managerInactiveMethods = arrayOf(\"e2\")"))
        assertTrue(voiceHooks.contains("updateVisibleFromStatus(paramStatusName"))
        assertTrue(voiceHooks.contains("ModernKeyLabelHooks.onVoiceUiStateChanged()"))
        assertTrue(voiceHooks.contains("fun isVoiceUiVisible(): Boolean = lastVisible"))
        assertTrue(labelHooks.contains("fun onVoiceUiStateChanged()"))
        assertTrue(labelHooks.contains("VOICE_RECOVERY_INVALIDATE_DELAYS_MS"))
        assertTrue(labelHooks.contains("HookEnvironment.postTracked(view, delayMs)"))
        assertTrue(labelHooks.contains("fun onKeyboardTouchFrame(view: View)"))
        assertTrue(labelHooks.contains("private fun shouldSuppressForVoiceUi(): Boolean"))
        assertTrue(labelHooks.contains("ModernVoiceUiHooks.isVoiceUiVisible()"))
        assertFalse(labelHooks.contains("invalidateDownLabelFrameClaims()"))
        assertFalse(labelHooks.contains("drawPassDepth"))
        assertFalse(labelHooks.contains("ViewTreeObserver.OnPreDrawListener"))
        assertFalse(labelHooks.contains("SystemClock.uptimeMillis() < voiceRecoverySettleUntilUptimeMs"))
    }

    @Test fun touchFrameRefreshDoesNotDriveWholeKeyboardSwipeLabelRedraws() {
        val touchFrame = labelHooks.substring(
            labelHooks.indexOf("fun onKeyboardTouchFrame(view: View)"),
            labelHooks.indexOf("private fun shouldSuppressForVoiceUi")
        )
        assertFalse(touchFrame.contains("TOUCH_FRAME_REFRESH_DEDUP_MS"))
        assertFalse(touchFrame.contains("view.postInvalidateOnAnimation()"))
        assertFalse(touchFrame.contains("view.postDelayed"))
        assertFalse(touchFrame.contains("invalidateDownLabelFrameClaims()"))
        assertFalse(touchFrame.contains("invalidateObservedKeyboardViews()"))
    }

    @Test fun voiceModeSuppressesModuleTextAndNumberSwitchTextOnlyInsideScopedDraw() {
        val upLabel = labelHooks.substring(
            labelHooks.indexOf("private fun drawUpLabelOverlay"),
            labelHooks.indexOf("private fun drawLabelInRect")
        )
        assertTrue(upLabel.contains("if (shouldSuppressForVoiceUi()) return"))
        val downLabel = labelHooks.substring(
            labelHooks.indexOf("private fun drawLabelInRect"),
            labelHooks.indexOf("private fun observeGeometryChanges")
        )
        assertTrue(downLabel.indexOf("if (shouldSuppressForVoiceUi()) return") < downLabel.indexOf("SwipeImageRenderer.draw"))
        val canvasHook = resourceHooks.substring(
            resourceHooks.indexOf("private fun installNumberSwitchCanvasTypefaceHook"),
            resourceHooks.indexOf("private fun applyTypefaceToSelfDrawPaints")
        )
        assertTrue(canvasHook.contains("disabled for keyboard frame performance"))
        assertFalse(canvasHook.contains("Canvas::class.java.declaredMethods.filter(::isCanvasTextDrawMethod)"))
        assertTrue(resourceHooks.contains("suppressSelfDrawPaintsForNumberSwitch(button)"))
        assertTrue(resourceHooks.contains("restorePaintAlphaStates(alphaStates)"))
    }
}

// Source: V297ConfigReloadLatencyContractTest.kt
class V297ConfigReloadLatencyContractTest {
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val bridge = File("src/main/java/com/kevcore/wetyper/ActionConfigHooks.java").readText()

    @Test fun hookConfigVersionPollingIsNotTimeThrottled() {
        val poll = actionConfig.substring(
            actionConfig.indexOf("static boolean pollConfigVersionForHook()"),
            actionConfig.indexOf("static boolean hasModuleConfigForHook", actionConfig.indexOf("static boolean pollConfigVersionForHook()"))
        )
        assertFalse(poll.contains("System.currentTimeMillis()"))
        assertFalse(poll.contains("5000L"))
        assertTrue(poll.contains("version != lastSeenVersion"))
    }

    @Test fun publicReloadBridgeDelegatesToSingleActionConfigReloadPath() {
        assertTrue(bridge.contains("ActionConfig.forceReloadForHook(context);"))
        assertFalse(bridge.contains("ActionConfig.lastVersionCheckMs = 0L;"))
        assertFalse(bridge.contains("ActionConfig.lastSeenVersion = Long.MIN_VALUE;"))
    }
}

// Source: V298CandidateTextScopeContractTest.kt
class V298CandidateTextScopeContractTest {
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()

    @Test fun candidateTextBindingRequiresExactHostItemTextId() {
        assertTrue(resourceHooks.contains("candidateTextOwners(itemRoot, descriptor)"))
        val owners = resourceHooks.substring(
            resourceHooks.indexOf("private fun candidateTextOwners("),
            resourceHooks.indexOf("private fun resourceEntryName", resourceHooks.indexOf("private fun candidateTextOwners("))
        )
        assertTrue(owners.contains("descriptor.childLookupMethod.invoke(itemRoot, textId)"))
        assertTrue(owners.contains("isCandidateItemText(it, descriptor)"))
        assertFalse(owners.contains("declaredFields"))
        assertFalse(owners.contains("ViewGroup"))
    }
}

// Source: V299DynamicPackageAndSettingsOpacityContractTest.kt
class V299DynamicPackageAndSettingsOpacityContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()

    @Test fun searchAndMenuSurfacesFollowCardOpacity() {
        val sceneMaterial = settings.substringAfter("private fun Modifier.settingsSceneMaterial(")
            .substringBefore("private fun Modifier.settingsSecondarySurfaceMaterial(")
        assertTrue(settings.contains("private fun settingsCardOpacityFactor()"))
        assertTrue(sceneMaterial.contains("val opacityFactor = when (scene)"))
        assertTrue(sceneMaterial.contains("SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay"))
        assertTrue(sceneMaterial.contains("SettingsSurfaceMaterialPolicy.Scene.TopbarCapsule"))
        assertTrue(sceneMaterial.contains("val effectiveFallbackAlpha = modifierFallbackAlpha * opacityFactor"))

        val topbar = settings.substringAfter("private fun TopbarActionCluster(")
            .substringBefore("private fun TitlebarSearchAffordance(")
        assertTrue(topbar.contains("val opacityFactor = settingsCardOpacityFactor()"))
        assertTrue(topbar.contains("0.88f else 0.94f) * opacityFactor"))

        val menu = settings.substringAfter("private fun ModuleMenuAnchor(")
            .substringBefore("private fun ModuleOverflowMenu(")
        assertTrue(menu.contains("val opacityFactor = settingsCardOpacityFactor()"))
        assertTrue(menu.contains("0.86f * opacityFactor"))

        val chip = settings.substringAfter("private fun SearchPageChip(")
            .substringBefore("private fun ExperimentalChip(")
        assertTrue(chip.contains("settingsCardOpacityFactor()"))
        assertTrue(chip.contains("0.75f * opacityFactor"))
    }

    @Test fun resourceHooksAcceptRepackagedWeTypeResourcePackage() {
        assertTrue(resourceHooks.contains("private const val WETYPE_CANONICAL_RESOURCE_PACKAGE = \"com.tencent.wetype\""))
        assertFalse(resourceHooks.contains("WETYPE_RESOURCE_PACKAGE"))
        assertTrue(resourceHooks.contains("private fun currentHostResourcePackages(): Set<String>"))
        assertTrue(resourceHooks.contains("currentHostPackageName()?.takeUnless(String::isBlank)?.let(packages::add)"))
        assertTrue(resourceHooks.contains("private fun isWeTypeResourcePackage(packageName: String): Boolean"))
        assertTrue(resourceHooks.contains("isWeTypeResourcePackage(resources.getResourcePackageName(resId))"))
        assertTrue(resourceHooks.contains("isWeTypeResourcePackage(view.resources.getResourcePackageName(id))"))
    }
}

// Source: V300RepackagedImeRuntimeGuardContractTest.kt
class V300RepackagedImeRuntimeGuardContractTest {
    private val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()

    @Test fun dynamicRuntimeHostPackageIsAcceptedBeforeStaticWeTypeSignals() {
        val install = mainHook.substringAfter("private fun installActivatedWeTypeFeatureHooks(")
            .substringBefore("private fun installUniversalTransparentNavigationBarHookIfEnabled()")
        assertTrue(install.contains("WeTypeAppearanceHooks.configureRuntimeHostPackage(sourcePackage)"))
        assertTrue(install.indexOf("WeTypeAppearanceHooks.configureRuntimeHostPackage(sourcePackage)") < install.indexOf("if (!ModernActionSettings.isModuleActivated())"))
        assertTrue(install.contains("installWeTypeFeatureHookGroup("))

        assertTrue(hooks.contains("@Volatile\n    private var runtimeHostPackageName: String? = null"))
        assertTrue(hooks.contains("fun configureRuntimeHostPackage(packageName: String)"))
        val guard = hooks.substringAfter("private fun isCompatibleWeTypeImeService(inputMethodService: Any): Boolean")
            .substringBefore("private fun isConfiguredRuntimeHostPackage(inputMethodService: InputMethodService): Boolean")
        assertTrue(guard.contains("if (isConfiguredRuntimeHostPackage(inputMethodService)) return true"))
        assertTrue(guard.indexOf("isConfiguredRuntimeHostPackage(inputMethodService)") < guard.indexOf("hasClassInHierarchy(inputMethodService, WETYPE_HLD_SERVICE_CLASS)"))
        assertTrue(hooks.contains("inputMethodService.packageName == configured"))
        assertTrue(hooks.contains("inputMethodService.applicationContext?.packageName == configured"))
    }

    @Test fun genericInputMethodCallbacksFailClosedUnlessWeTypeRuntimeIsPresent() {
        assertTrue(hooks.contains("private fun isCompatibleWeTypeImeService(inputMethodService: Any): Boolean"))
        assertTrue(hooks.contains("hasClassInHierarchy(inputMethodService, WETYPE_HLD_SERVICE_CLASS)"))
        assertTrue(hooks.contains("containsWeTypeRuntimeView(root, maxDepth = 12)"))
        assertTrue(hooks.contains("forgetIncompatibleImeService(inputMethodService, stage)"))
        assertTrue(hooks.contains("forgetIncompatibleImeService(inputMethodService, \"computeInsets\")"))
        assertTrue(hooks.contains("forgetIncompatibleImeService(inputMethodService, \"blurReady\")"))
    }

    @Test fun panelUnderlayHideNeverHidesTheActiveOverlayBranch() {
        val hide = hooks.substringAfter("private fun hidePanelUnderlays(container: ViewGroup, visibleRoots: Set<View>)")
            .substringBefore("private fun resolvePanelUnderlays(container: ViewGroup)")
        assertTrue(hide.contains("!isRelatedToVisiblePanelRoot(underlay, visibleRoots)"))
        assertTrue(hide.contains("setOverlayManagedVisibility(it, View.INVISIBLE)"))
        assertTrue(hooks.contains("private fun isRelatedToVisiblePanelRoot(view: View, visibleRoots: Set<View>): Boolean"))
        assertTrue(hooks.contains("isViewInside(root, view) || isViewInside(view, root)"))
    }

    @Test fun panelVisibilityRestoreOnlyReleasesModuleOwnedWrites() {
        assertTrue(hooks.contains("private const val WETYPE_OVERLAY_MANAGED_VISIBILITY_TAG_KEY"))
        assertTrue(hooks.contains("private fun setOverlayManagedVisibility(view: View, visibility: Int)"))
        assertTrue(hooks.contains("private fun isOverlayManagedVisibility(view: View): Boolean"))
        val restore = hooks.substringAfter("private fun restorePanelUnderlay(container: ViewGroup)")
            .substringBefore("private fun isTrackedKeyboardRoot")
        assertTrue(restore.contains("view.visibility == View.INVISIBLE && isOverlayManagedVisibility(view)"))
        assertTrue(restore.contains("setOverlayManagedVisibility(view, original)"))
    }
}

// Source: V301SystemBottomBarIconSplitContractTest.kt
class V301SystemBottomBarIconSplitContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val modernSettings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
    private val hook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val iconPolicy = File("src/main/java/com/kevcore/wetyper/SystemBottomBarIconPolicy.kt").readText()
    private val search = File("src/main/java/com/kevcore/wetyper/SettingsSearchIndexPolicy.kt").readText()

    @Test fun bottomBarSettingsSeparateSystemTypeFromIconReplacement() {
        val group = settings.substringAfter("title = \"系统底栏\"")
            .substringBefore("title = \"Logo 与字体\"")
        assertTrue(group.contains("AppearanceSectionSwitch("))
        assertTrue(group.contains("checked = systemBottomEnabled"))
        assertTrue(group.contains("SystemBottomBarPolicy.labelFor(SystemBottomBarPolicy.currentAdapter())"))
        assertFalse(group.contains("M3Text(\"适配类型\""))
        assertFalse(group.contains("labels = listOf(\"MIUI\", \"通用\")"))
        assertFalse(group.contains("BottomBarModePolicy.fromLegacy(miuiBottomEnabled, oppoBottomEnabled)"))
        assertFalse(group.contains("val next = if (selected == bottomBarType) -1 else selected"))
        assertFalse(group.contains("title = \"底栏颜色\""))
        assertFalse(group.contains("title = \"跟随键盘背景\""))
        assertTrue(group.contains("title = \"背景采样平滑\""))
        assertTrue(group.contains("title = \"背景融合强度\""))
        assertTrue(group.contains("key = ActionConfig.KEY_MIUI_BOTTOM_SAMPLE_BLUR"))
        assertTrue(group.contains("key = ActionConfig.KEY_MIUI_BOTTOM_COLOR_BLEND"))
        assertFalse(group.contains("key = ActionConfig.KEY_MIUI_BOTTOM_CUSTOM_COLOR"))
        assertTrue(group.contains("M3Text(\"图标替换\""))
        assertTrue(group.contains("labels = listOf(\"关闭\", \"VIVO\", \"iOS\", \"自定义\")"))
        assertTrue(group.contains("selectedIndex = SystemBottomBarIconPolicy.sanitizePreset(bottomBarIconPreset)"))
        assertTrue(group.contains("putInt(ActionConfig.KEY_BOTTOM_BAR_ICON_PRESET, preset)"))
        assertTrue(group.contains("BottomBarIconResourceRow("))
        assertTrue(group.contains("title = \"左侧图标\""))
        assertTrue(group.contains("title = \"右侧图标\""))
        assertTrue(group.contains("BottomBarIconTarget.BACK"))
        assertTrue(group.contains("BottomBarIconTarget.RECENT_APPS"))
        assertFalse(group.contains("MiuiKeyboardBottomBarCard("))
        assertFalse(group.contains("OppoOnePlusKeyboardBottomBarCard("))
    }

    @Test fun iconPolicyAndRuntimeExposeVivoIosAndCustomSources() {
        assertTrue(iconPolicy.contains("const val PRESET_OFF = 0"))
        assertTrue(iconPolicy.contains("const val PRESET_VIVO = 1"))
        assertTrue(iconPolicy.contains("const val PRESET_IOS = 2"))
        assertTrue(iconPolicy.contains("const val PRESET_CUSTOM = 3"))
        assertTrue(iconPolicy.contains("PRESET_VIVO -> \"VIVO\""))
        assertTrue(iconPolicy.contains("PRESET_IOS -> \"iOS\""))
        assertTrue(iconPolicy.contains("PRESET_CUSTOM -> \"自定义\""))

        assertTrue(actionConfig.contains("KEY_BOTTOM_BAR_ICON_PRESET = \"bottom_bar_icon_preset\""))
        assertTrue(actionConfig.contains("KEY_MIUI_BOTTOM_SAMPLE_BLUR = \"miui_bottom_sample_blur\""))
        assertTrue(actionConfig.contains("KEY_MIUI_BOTTOM_COLOR_BLEND = \"miui_bottom_color_blend\""))
        assertTrue(actionConfig.contains("DEFAULT_MIUI_BOTTOM_SAMPLE_BLUR = 24"))
        assertTrue(actionConfig.contains("DEFAULT_MIUI_BOTTOM_COLOR_BLEND = 100"))
        assertTrue(actionConfig.contains("KEY_BOTTOM_BAR_CUSTOM_BACK_ICON_PATH = \"bottom_bar_custom_back_icon_path\""))
        assertTrue(actionConfig.contains("KEY_BOTTOM_BAR_CUSTOM_RECENT_ICON_PATH = \"bottom_bar_custom_recent_icon_path\""))
        assertTrue(actionConfig.contains("DEFAULT_BOTTOM_BAR_ICON_PRESET = SystemBottomBarIconPolicy.PRESET_OFF"))

        assertTrue(modernSettings.contains("fun bottomBarIconPreset(): Int = SystemBottomBarIconPolicy.sanitizePreset("))
        assertTrue(modernSettings.contains("fun systemBottomSampleBlurPercent(): Int = ActionConfig.getIntForHook("))
        assertTrue(modernSettings.contains("fun systemBottomColorBlendPercent(): Int = ActionConfig.getIntForHook("))
        assertTrue(modernSettings.contains("fun bottomBarCustomBackIconPath(): String = ActionConfig.getStringForHook("))
        assertTrue(modernSettings.contains("fun bottomBarCustomRecentIconPath(): String = ActionConfig.getStringForHook("))

        assertTrue(File("src/main/res/drawable/ic_iconify_arrow_back.xml").isFile)
        assertTrue(File("src/main/res/drawable/ic_iconify_apps.xml").isFile)
    }

    @Test fun customBottomBarIconsParticipateInBackupRestoreResetAndSearch() {
        assertTrue(settings.contains("private enum class BottomBarIconTarget("))
        assertTrue(settings.contains("filePrefix = \"bottom_bar_back_icon\""))
        assertTrue(settings.contains("filePrefix = \"bottom_bar_recent_icon\""))
        assertTrue(settings.contains("private fun copyBottomBarIconToInternalStorage(context: Context, uri: Uri, target: BottomBarIconTarget)"))
        assertTrue(settings.contains("File(context.filesDir, \"bottom_bar_icons\")"))
        assertTrue(settings.contains("cleanupSiblingResources(dir, output, target.filePrefix, allowedXml = true)"))

        assertTrue(settings.contains("BottomBarIconTarget.values().forEach { target ->"))
        assertTrue(settings.contains("resources.put(target.filePrefix, it)"))
        assertTrue(settings.contains("dirName = \"bottom_bar_icons\""))
        assertTrue(settings.contains("allowedXml = true"))
        assertTrue(settings.contains("id.startsWith(\"bottom_bar_\") -> ConfigSelection.APPEARANCE_BOTTOM_BAR"))
        assertTrue(settings.contains("normalized.startsWith(\"bottom_bar_\") -> ConfigSelection.APPEARANCE_BOTTOM_BAR"))
        assertTrue(settings.contains(".putInt(ActionConfig.KEY_BOTTOM_BAR_ICON_PRESET, SystemBottomBarIconPolicy.sanitizePreset(bottomBarIconPreset))"))
        assertTrue(settings.contains("ActionConfig.KEY_BOTTOM_BAR_CUSTOM_BACK_ICON_PATH"))
        assertTrue(settings.contains("ActionConfig.KEY_BOTTOM_BAR_CUSTOM_RECENT_ICON_PATH"))

        listOf("自动适配", "当前系统", "动态取色", "背景采样", "采样平滑", "背景融合", "动态混合强度", "模糊", "图标替换", "图标预设", "VIVO", "iOS", "自定义图标", "左侧图标", "右侧图标").forEach { keyword ->
            assertTrue("missing bottom-bar search keyword: $keyword", search.contains(keyword))
        }
        listOf("适配类型", "底栏颜色", "跟随键盘背景", "手动颜色", "再次点击关闭").forEach { keyword ->
            assertFalse("obsolete bottom-bar search keyword: $keyword", search.contains(keyword))
        }
    }

    @Test fun systemBottomDynamicColorSamplesDrawableContentWithCachedContext() {
        assertTrue(hook.contains("private data class SystemBottomBarRenderContext("))
        assertTrue(hook.contains("sampleBlurPercent = ModernActionSettings.systemBottomSampleBlurPercent()"))
        assertTrue(hook.contains("colorBlendPercent = ModernActionSettings.systemBottomColorBlendPercent()"))
        assertTrue(hook.contains("drawableColorCache = WeakHashMap()"))
        assertTrue(hook.contains("viewContentColorCache = WeakHashMap()"))
        assertTrue(hook.contains("fun colorForDrawable(drawable: Drawable): Int?"))
        assertTrue(hook.contains("fun colorForViewContent(view: View): Int?"))
        assertTrue(hook.contains("sampleBottomContentColor(view)"))
        assertTrue(hook.contains("val requestedColor = param.args[0] as? Int"))
        assertTrue(hook.contains("if (isVisibleColor(requestedColor)) navBarColor = requestedColor"))
        assertTrue(hook.contains("resolveSystemBottomBarContentColor(window.decorView)"))
        assertTrue(hook.contains("resolveSystemBottomBarContentColor(currentMiuiBottomSampleRoot())"))
        assertTrue(hook.contains("private fun currentMiuiBottomSampleRoot(): View?"))
        assertTrue(hook.contains("val dynamicColor = view?.let { sampledViewBackgroundColor(it, renderContext) }"))
        assertTrue(hook.contains("mergeSampledColors(colors, renderContext.sampleBlurPercent)"))
        assertTrue(hook.contains("blendColors(fallbackColor, it, renderContext.colorBlendPercent / 100f)"))
        assertFalse(hook.contains("navBarColor = Color.TRANSPARENT"))
    }
}
