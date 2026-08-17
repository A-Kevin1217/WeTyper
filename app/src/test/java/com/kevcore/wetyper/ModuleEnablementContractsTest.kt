package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: ModuleDisableAndHapticGateTest.kt
class ModuleDisableAndHapticGateTest {
    @Test fun shortcutBindingCannotEnableHapticByItself() {
        assertFalse(ModuleRuntimeGatePolicy.canRunCustomHaptic(true, false, false, false))
        assertFalse(ModuleRuntimeGatePolicy.canRunCustomHaptic(true, false, true, true))
        assertFalse(ModuleRuntimeGatePolicy.canRunCustomHaptic(true, true, true, false))
        assertTrue(ModuleRuntimeGatePolicy.canRunCustomHaptic(true, true, true, true))
    }
    @Test fun disabledModuleFailsClosedRegardlessOfActivation() {
        assertFalse(ModuleRuntimeGatePolicy.canInject(false, true))
        assertFalse(ModuleRuntimeGatePolicy.canRunCustomHaptic(false, true, true, true))
        assertTrue(ModuleRuntimeGatePolicy.canInject(true, true))
    }
    @Test fun runtimeSourcesApplyMasterAndUserEnabledGates() {
        val feedback = File("src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt").readText()
        val settings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
        val reload = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
        val swipe = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
        assertTrue(feedback.contains("if (!snapshot.hapticEnabled) return false"))
        assertTrue(feedback.contains("if (!stageSnapshot.hasNewType && slotSnapshot.slotEnabledExplicit && !slotSnapshot.slotEnabled) return false"))
        assertTrue(settings.contains("runtimeModuleActivated = userEnabled && preferences.getBoolean("))
        assertTrue(settings.contains("fun isModuleActivated(): Boolean = runtimeModuleActivated"))
        assertTrue(reload.contains("if (!activatedAfter && activationChanged)"))
        assertTrue(reload.contains("restored host originals"))
        assertTrue(swipe.contains("fun onModuleDisabled()"))
        val panels = File("src/main/java/com/kevcore/wetyper/ModernPanelHooks.kt").readText()
        val labels = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
        assertTrue(panels.contains("if (!ModernActionSettings.isPanelBehaviorEnabled()) return@hookAfter"))
        assertTrue(labels.contains("if (!ModernActionSettings.isModuleActivated() ||"))
    }

    @Test fun softReloadReconcilesFeatureHooksWithoutPermanentDefaultWork() {
        val reload = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
        val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        val action = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(reload.contains("private var featureHookInstaller: ((String) -> Unit)? = null"))
        assertTrue(reload.contains("fun setFeatureHookInstaller(installer: ((String) -> Unit)?)"))
        assertTrue(reload.contains("reconcileFeatureHooksAfterReload(\"config-reload\")"))
        assertTrue(reload.contains("installer(reason)"))
        assertTrue(mainHook.contains("ModernConfigReloadHooks.setFeatureHookInstaller { reloadReason ->"))
        assertTrue(mainHook.contains("installActivatedWeTypeFeatureHooks(sourcePackage, processName, reloadReason)"))
        assertTrue(mainHook.contains("installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.Swipe)"))
        assertFalse(mainHook.contains("if (activatedWeTypeFeatureHooksInstalled) return"))

        val gate = settings.substringAfter("fun SharedPreferences.Editor.putFeatureGate(")
            .substringBefore("\n\n")
        assertTrue(gate.contains("SharedPreferences.Editor = putBoolean(key, enabled)"))
        assertFalse(gate.contains("remove(key)"))
        assertFalse(settings.contains("cleanupBooleanDefault("))
        assertFalse(settings.contains("putBooleanOrRemoveDefault("))
        assertTrue(settings.contains(".putBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, swipeLabelEnabled)"))
        assertTrue(settings.contains("private fun SharedPreferences.settingsExpandedOrDefault(key: String): Boolean = if (contains(key)) getBoolean(key, false) else false"))
        assertTrue(settings.contains("prefs.edit().putBoolean(key, expanded).apply()"))
        assertTrue(settings.contains("ActionConfig.setSwipeLabelOffset(editor, true, true, ActionConfig.LABEL_LAYOUT_QWERTY"))
        assertTrue(action.contains("if (value == 0) {\n                editor.remove(scopedKey)"))
        assertTrue(action.contains("static boolean hasAnyKeyboardTouchOverrideForHook()"))
        assertTrue(action.contains("return hasAnyExplicitKeyActionOverrideForHook();"))
        assertFalse(action.contains("hasAnyQwertyUpSymbolForHook() ||\n                hasAnySwipeImageForHook()"))
        assertFalse(action.contains("isPunctOffsetEnabledForHook();\n    }\n\n    private static boolean hasExplicitDirectionalActionOverrideForHook"))
    }
}

// Source: ModuleEnablementOperationTest.kt
class ModuleEnablementOperationTest {
    @Test fun operationDeduplicatesAndAcceptsOnlyMatchingReloadResult() {
        val persisting = ModuleEnablementOperation.begin(ModuleEnablementOperation.idle(true), false)
        assertTrue(persisting.showEdgeProgress)
        assertEquals(persisting, ModuleEnablementOperation.begin(persisting, true))
        val awaiting = ModuleEnablementOperation.awaitingReload(persisting, "request-a")
        assertTrue(awaiting.running)
        assertFalse(awaiting.showEdgeProgress)
        assertEquals(awaiting, ModuleEnablementOperation.reloadResult(awaiting, "stale", true, "stale"))
        val complete = ModuleEnablementOperation.reloadResult(awaiting, "request-a", true, "ready")
        assertEquals(ModuleEnablementOperation.Phase.Succeeded, complete.phase)
        assertFalse(complete.effectiveEnabled)
        assertFalse(complete.running)
        assertFalse(complete.showEdgeProgress)
    }
    @Test fun failedObservationDoesNotPretendCommittedPreferenceRolledBack() {
        val awaiting = ModuleEnablementOperation.awaitingReload(
            ModuleEnablementOperation.begin(ModuleEnablementOperation.idle(false), true),
            "request-b"
        )
        val failed = ModuleEnablementOperation.reloadResult(awaiting, "request-b", false, "not observed")
        assertEquals(ModuleEnablementOperation.Phase.Failed, failed.phase)
        assertTrue(failed.effectiveEnabled)
        assertFalse(failed.showEdgeProgress)
    }
    @Test fun enableAndDisableUseTheSameLongPressOperationTransitions() {
        val disable = ModuleEnablementOperation.begin(ModuleEnablementOperation.idle(true), false)
        val enable = ModuleEnablementOperation.begin(ModuleEnablementOperation.idle(false), true)
        assertEquals(ModuleEnablementOperation.Phase.Persisting, disable.phase)
        assertEquals(ModuleEnablementOperation.Phase.Persisting, enable.phase)
        assertTrue(disable.showEdgeProgress)
        assertTrue(enable.showEdgeProgress)
        assertEquals(false, disable.targetEnabled)
        assertEquals(true, enable.targetEnabled)
    }
    @Test fun capsuleCommitHapticIsSingleThresholdGuardedAndShortReleaseIsQuiet() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val capsule = settings.substringAfter("private fun TopbarStatusCapsule(")
            .substringBefore("private fun EdgeLoadingRing(")
        assertEquals(1, Regex("performHapticFeedback\\(HapticFeedbackConstants\\.LONG_PRESS\\)").findAll(capsule).count())
        assertTrue(capsule.contains("if (capsuleHoldProgress >= 1f && !commitAttempted)"))
        assertTrue(capsule.contains("fun commitCapsuleToggle()"))
        assertTrue(capsule.contains("commitAttempted = true"))
        assertTrue(capsule.contains("val accepted = onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(capsule.contains("if (!accepted)"))
        assertTrue(capsule.contains("Short tap/up/cancel is intentionally a no-op"))
        assertFalse(capsule.contains("FLAG_IGNORE_VIEW_SETTING"))
        assertFalse(capsule.contains("VibrationEffect"))
    }
    @Test fun ringMotionIsSeamContinuousAndDeterminateNeverRegresses() {
        val period = 1_320L
        val before = EdgeLoadingRingMotion.indeterminateFrame(period - 1, quality = 1, reduceMotion = false)
        val seam = EdgeLoadingRingMotion.indeterminateFrame(period, quality = 1, reduceMotion = false)
        assertTrue(kotlin.math.abs(before.sweepDegrees - seam.sweepDegrees) < 0.01f)
        assertEquals(0.72f, EdgeLoadingRingMotion.monotonicProgress(0.72f, 0.31f), 0f)
        assertEquals(0.81f, EdgeLoadingRingMotion.monotonicProgress(0.72f, 0.81f), 0f)
    }
    @Test fun holdProgressIsBoundedMonotonicAndHasExactCommitBoundary() {
        val threshold = 420L
        assertEquals(0f, EdgeLoadingRingMotion.boundedHoldProgress(-1L, threshold), 0f)
        val quarter = EdgeLoadingRingMotion.boundedHoldProgress(105_000_000L, threshold)
        val half = EdgeLoadingRingMotion.boundedHoldProgress(210_000_000L, threshold)
        assertEquals(0.25f, quarter, 0.0001f)
        assertEquals(0.5f, half, 0.0001f)
        assertTrue(half >= quarter)
        assertEquals(1f, EdgeLoadingRingMotion.boundedHoldProgress(420_000_000L, threshold), 0f)
        assertEquals(1f, EdgeLoadingRingMotion.boundedHoldProgress(900_000_000L, threshold), 0f)
    }
    @Test fun reloadCompletionIsAnAcknowledgementNotAFixedSuccessDelay() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val reload = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
        assertTrue(settings.contains("ActionConfig.ACTION_RELOAD_RESULT"))
        assertTrue(settings.contains("ModuleEnablementOperation.reloadResult"))
        assertTrue(settings.contains("imeRestartController.restart("))
        assertTrue(settings.contains("requestId = requestId"))
        assertTrue(reload.contains("Modern reload decision process="))
        assertTrue(reload.contains("Modern process reload requested"))
        assertFalse(reload.contains("markImeReady(\"module-disabled-host-restored\")"))
    }
}

// Source: ModuleEnablementRuntimeIntegrationContractTest.kt
class ModuleEnablementRuntimeIntegrationContractTest {
    private fun source(path: String) = File("src/main/java/$path").readText()
    private val settings = source("com/kmodules/wxswipe/SettingsActivity.kt")
    private val activation = source("com/kmodules/wxswipe/ActivationService.kt")
    private val reload = source("com/kevcore/wetyper/ModernConfigReloadHooks.kt")
    private val restart = source("com/kevcore/wetyper/ShizukuImeRestartController.kt")
    private val expanded = source("com/kevcore/wetyper/ModernExpandedCandidateHooks.kt")
    @Test fun disablePersistsEffectiveGateBeforeUniqueRootFirstReload() {
        val toggle = settings.substringAfter("fun setModuleUserEnabled(enabled: Boolean): Boolean")
            .substringBefore("fun refreshLocalStateFromPrefs()")
        assertTrue(toggle.contains("putBoolean(ActionConfig.KEY_MODULE_USER_ENABLED, enabled)"))
        assertTrue(toggle.contains("ActivationService.syncActivationToHookConfig(context, isActivated)"))
        assertTrue(toggle.contains("ActionConfig.makePrefsReadable(context)"))
        assertTrue(toggle.contains("val requestId = \"${'$'}{SystemClock.elapsedRealtime()}-${'$'}{java.util.UUID.randomUUID()}\""))
        assertTrue(toggle.indexOf("broadcast(ActionConfig.ACTION_RESTART_IME, requestId)") < toggle.indexOf("imeRestartController.restart("))
        assertTrue(toggle.contains("requestId = requestId"))
        assertTrue(activation.contains("putBoolean(ActionConfig.KEY_MODULE_ACTIVATED, activated && userEnabled)"))
    }
    @Test fun importedAndRestoredConfigRecomputesTheEffectiveActivationGate() {
        val imported = settings.substringAfter("fun applyImportedConfig()")
            .substringBefore("fun applyWallpaperImport")
        val webDav = settings.substringAfter("private fun WebDavBackupCard(")
            .substringBefore("private fun WebDavSettingsDialog(")
        assertTrue(imported.contains("isActivated = ActivationManager.isActivated(context)"))
        assertTrue(imported.contains("refreshActivationRuntimeState(isActivated)"))
        val refresh = settings.substringAfter("fun refreshActivationRuntimeState(")
            .substringBefore("fun submitActivationCode")
        assertTrue(refresh.contains("ActivationService.syncActivationToHookConfig(context, activated)"))
        assertTrue(refresh.indexOf("ActivationService.syncActivationToHookConfig") < refresh.indexOf("broadcast(ActionConfig.ACTION_RELOAD)"))
        assertTrue(webDav.contains("onRestoreApplied: () -> Unit"))
        assertTrue(webDav.contains("if (ok) onRestoreApplied()"))
    }
    @Test fun liveProcessClosesEveryKnownRuntimeOwnerAndRestoresHostMutations() {
        val disabled = reload.substringAfter("if (!activatedAfter) {").substringBefore("} else if (!appearanceAfter)")
        listOf(
            "ModernFeedbackRuntime.release()",
            "ModernSwipeHooks.onModuleDisabled()",
            "ModernPanelHooks.bindImeService(null)"
        ).forEach { assertTrue("missing disable cleanup: $it", disabled.contains(it)) }
        listOf(
            "ModernExpandedCandidateHooks.onThemeConfigReload()",
            "ModernKeyLabelHooks.onFontConfigReload()",
            "WeTypeResourceHooks.onAppearanceRuntimeDisabled()",
            "WeTypeAppearanceHooks.onAppearanceRuntimeDisabled()",
            "AppearanceMutationGate.restoreAllHostOriginals()"
        ).forEach { assertTrue("missing appearance cleanup: $it", reload.contains(it)) }
        assertTrue(expanded.contains("if (!ModernActionSettings.isModuleActivated())"))
        assertTrue(expanded.contains("restoreRootVisualLeases(root, \"module_disabled\")"))
    }
    @Test fun transportPrefersAuthorizedShizukuThenFallsBackToRoot() {
        val block = restart.substringAfter("fun restart(").substringBefore("private fun probeShizuku")
        val shizuku = block.indexOf("val shizukuFirst = probeShizuku()")
        val preferred = block.indexOf("channel=shizuku-preferred target=")
        val root = block.indexOf("val root = runRoot(plan.command)")
        assertTrue(shizuku >= 0 && preferred > shizuku && root > preferred)
        assertTrue(block.contains("if (allowShizukuFallback && shizukuFirst.usable) return@Thread"))
        assertTrue(block.contains("bindAndRun(currentImeId, targetPackage, diagnosticId)"))
        assertTrue(block.indexOf("val targetPackage = resolveRestartTargetPackage(currentImeId)") in 0 until shizuku)
        assertTrue(restart.contains("exit=${'$'}{root.exitCode ?: -1}"))
        assertTrue(restart.contains("output=${'$'}{root.output.take(96)}"))
    }
    @Test fun dispatchIsNeverSuccessAndOnlyMatchingPostRestartAckCompletes() {
        assertTrue(restart.contains("请重新打开微信输入法以应用配置"))
        assertFalse(restart.contains("Root 重载成功：微信输入法进程已停止"))
        assertFalse(reload.contains("markImeReady(\"module-disabled-host-restored\")"))
        assertTrue(reload.contains("persistPendingReady("))
        assertTrue(reload.contains("pendingReadyOriginPid"))
        assertTrue(reload.contains("pendingReadyRequiresNewProcess"))
        assertTrue(reload.contains("restorePendingReady(credentialContext)"))
        assertTrue(reload.contains("markImeReady(\"onStartInputView\")") ||
            source("com/xposed/wetypehook/MainHook.kt").contains("markImeReady(\"onStartInputView\")"))
        assertTrue(settings.contains("ModuleEnablementOperation.reloadResult(moduleEnablement, requestId"))
        assertTrue(settings.contains("delay(MODULE_RELOAD_RESULT_TIMEOUT_MS)"))
    }
    @Test fun newProcessAndEveryInstalledCallbackFailClosedWhenDisabled() {
        val main = source("com/xposed/wetypehook/MainHook.kt")
        assertTrue(main.contains("if (!ModernActionSettings.isModuleActivated())"))
        assertTrue(main.contains("Skip: WeTyper feature hooks disabled because module is not activated"))
        val action = source("com/kevcore/wetyper/ModernActionSettings.kt")
        assertTrue(action.contains("runtimeModuleActivated = userEnabled && preferences.getBoolean("))
        assertTrue(action.contains("fun isModuleActivated(): Boolean = runtimeModuleActivated"))
        assertTrue(action.contains("fun isPanelBehaviorEnabled(): Boolean = isModuleActivated() &&"))
        assertTrue(reload.contains("ActionConfig.forceReloadForHook(preferenceContext)"))
        assertTrue(reload.contains("WeTypeSettings.reloadXposedPreferences()"))
    }
}
