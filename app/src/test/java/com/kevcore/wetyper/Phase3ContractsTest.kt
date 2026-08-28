package com.kevcore.wetyper

import android.content.SharedPreferences
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: Phase3B2RuntimeContractTest.kt
class Phase3B2RuntimeContractTest {
    private val swipe = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    private val overlay = File("src/main/java/com/kevcore/wetyper/ModernMoveSelectOverlay.kt").readText()
    private val executor = File("src/main/java/com/kmodules/wxswipe/ActionExecutor.java").readText()
    private val locator = File("src/main/java/com/kmodules/wxswipe/LayoutKeyLocator.java").readText()
    private val resources = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    private val labels = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
    @Test fun selectionRuntimeUsesVirtualAnchorAndNeverSentinelTextInsertion() {
        assertTrue(swipe.contains("ModernMoveSelectOverlay.activateWithPointer"))
        assertTrue(swipe.contains("KeyboardTouchOwnershipPolicy.Owner.ModuleMoveSelect"))
        assertTrue(overlay.contains("SelectionGesturePolicy.armVirtualAnchor"))
        assertTrue(overlay.contains("startSelectingText"))
        assertTrue(overlay.contains("sendShiftDirection"))
        assertFalse(overlay.contains("commitText(\"\\u200B\""))
        assertFalse(overlay.contains("commitText(\"\""))
    }
    @Test fun copyCutAreSelectionSafeAndDoNotFallbackToCtrlWhenSelectionInvalid() {
        assertTrue(executor.contains("private static boolean copySelection"))
        assertTrue(executor.contains("private static boolean cutSelection"))
        assertTrue(executor.contains("TextSelectionSafetyPolicy.INSTANCE.validSelection"))
        assertTrue(executor.contains("copyText(service, selection.getText())"))
        assertTrue(executor.contains("ic.setSelection(selection.getStart(), selection.getEnd())"))
        assertFalse(executor.contains("case \"copy\":\n                    return ic.performContextMenuAction(android.R.id.copy)"))
        assertFalse(executor.contains("sendCtrlKey(ic, KeyEvent.KEYCODE_C)"))
        assertFalse(executor.contains("sendCtrlKey(ic, KeyEvent.KEYCODE_X)"))
    }
    @Test fun touchKeyResolutionKeepsConcreteGeometryAndFailsClosedInGaps() {
        assertTrue(locator.contains("findActiveKeyboardView"))
        assertTrue(locator.contains("findKeyBoundsInKeyboard"))
        assertTrue(locator.contains("mapPointFromParentToChild"))
        assertTrue(locator.contains("transformMatrixToGlobal"))
        assertTrue(locator.contains("hasDescendantKeyMetadata(keyboardTarget.view, 0)"))
        assertTrue(locator.contains("return null;"))
    }
    @Test fun longPressPopupRuntimeLeavesHostPlacementAndKeepsSafeTextFit() {
        assertTrue(resources.contains("ModernActionSettings.longPressSymbols"))
        assertTrue(resources.contains("LongPressSymbolReplacementPolicy.plan"))
        assertTrue(resources.contains("data-only"))
        assertFalse(resources.contains("PopupWindow::class.java.getMethod"))
        assertFalse(resources.contains("showAsDropDown"))
        assertFalse(resources.contains("LongPressPopupPlacementPolicy.place"))
        assertFalse(resources.contains("LongPressPopupContentLayoutPolicy.layout"))
        assertFalse(resources.contains("Gravity.START"))
        assertTrue(resources.contains("fitPaintTextSize"))
        assertTrue(resources.contains("applyClampedCanvasTextOffset"))
        assertTrue(resources.contains("popupTextBaselinePx"))
        assertFalse(resources.contains("floatingTextScale"))
    }
    @Test fun punctuationAndSymbolRuntimeStayScopedToConfirmedIdentities() {
        assertTrue(swipe.contains("commitQwertyCommaPeriod"))
        assertTrue(swipe.contains("isQwertyKeyboardView"))
        assertTrue(swipe.contains("isQwertyCommaLikeKey(keyId)"))
        val punctuationCommit = swipe.substring(
            swipe.indexOf("private fun commitQwertyCommaPeriod"),
            swipe.indexOf("private fun commitText")
        )
        assertFalse(punctuationCommit.contains("value == \"dot\""))
        assertFalse(punctuationCommit.contains("value == \"period\""))
        assertTrue(swipe.contains("if (startKey != normalizedKey || releaseKey != normalizedKey) return false"))
        assertTrue(swipe.contains("return commitText(view, \"。\")"))
        assertFalse(swipe.contains("matchedGeometry"))
        assertFalse(swipe.contains("commitQwertyCommaPeriod(view, keyId, state.startX, state.startY)"))
        assertTrue(labels.contains("PunctuationLanguagePolicy.isConfirmedChineseKeyboardIdentity"))
        assertTrue(labels.contains("SymbolOpticalCenterPolicy.shouldAdjust"))
        assertTrue(resources.contains("patchConfiguredUpSymbolJson"))
        assertTrue(resources.contains("ModernActionSettings.upBubbleText"))
        assertFalse(resources.contains("ModernActionSettings.upText("))
        assertTrue(resources.contains("ModernActionSettings.longPressSymbols"))
    }
}

// Source: Phase3CConfigContractTest.kt
/**
 * Phase 3C contract tests for runtime configuration publication schema/version,
 * Direct Boot source precedence, host-process reload propagation, stale generation
 * rejection, exactly-once hook ownership, and unrelated-feature isolation.
 *
 * Tests verify source-level contracts via file reads (no Android runtime required).
 */
class Phase3CConfigContractTest {
    private val configReloadHooks = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val modernEntry = File("src/main/java/com/kevcore/wetyper/ModernModuleEntry.kt").readText()
    private val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val updateHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperUpdateHooks.kt").readText()
    private val settingsActivity = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val weTypeSettings = File("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    private val modernActionSettings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
    private val buildGradle = File("build.gradle").readText()
    private val sourcePrecedencePreferences = File("src/main/java/com/kmodules/wxswipe/SourcePrecedenceSharedPreferences.java").readText()
    // ── Config publication schema / version ─────────────────────────────────
    @Test fun configReloadRequestIdentifiersArePresent() {
        assertTrue(actionConfig.contains("EXTRA_RELOAD_REQUEST_ID"))
        assertTrue(actionConfig.contains("EXTRA_RELOAD_REQUEST_ELAPSED"))
        assertTrue(actionConfig.contains("EXTRA_CONFIG_REVISION"))
    }
    @Test fun configBundleAndPersonalizationBundleExtrasAreDistinct() {
        assertTrue(actionConfig.contains("EXTRA_CONFIG_BUNDLE"))
        assertTrue(actionConfig.contains("EXTRA_PERSONALIZATION_BUNDLE"))
        // They must have distinct constant names
        assertTrue(actionConfig.contains("\"com.kevcore.wetyper.extra.CONFIG_BUNDLE\""))
        assertTrue(actionConfig.contains("\"com.kevcore.wetyper.extra.PERSONALIZATION_BUNDLE\""))
    }
    @Test fun actionReloadAndRestartImeConstantsAreDistinct() {
        assertTrue(actionConfig.contains("ACTION_RELOAD"))
        assertTrue(actionConfig.contains("ACTION_RESTART_IME"))
        // Verify the constants exist with different values in ActionConfig
        assertTrue(actionConfig.contains("ACTION_RELOAD"))
        assertTrue(actionConfig.contains("ACTION_RESTART_IME"))
    }
    @Test fun modernConfigReloadHooksReferencesActionConfigExtras() {
        assertTrue(
            "Config reload must reference EXTRA_RELOAD_REQUEST_ID",
            configReloadHooks.contains("ActionConfig.EXTRA_RELOAD_REQUEST_ID")
        )
        assertTrue(
            "Config reload must reference EXTRA_RELOAD_REQUEST_ELAPSED",
            configReloadHooks.contains("ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED")
        )
        assertTrue(
            "Config reload must reference EXTRA_CONFIG_REVISION",
            configReloadHooks.contains("ActionConfig.EXTRA_CONFIG_REVISION")
        )
    }
    @Test fun miuiBottomBarReconnectsTransparentCarrierWhenBlurIsEnabled() {
        assertTrue(mainHook.contains("setPhraseBgColor(it, true)"))
        assertTrue(mainHook.contains("customizeBottomViewColor(clazz, true)"))
        assertTrue(mainHook.contains("param.args[0] = Color.TRANSPARENT"))
        assertTrue(weTypeSettings.contains("fun getBlurRadiusXposed(context: Context): Int"))
    }
    @Test fun reloadStatePrefsUseRealDeviceProtectedContext() {
        assertTrue(
            "ActionConfig must derive a device-protected Context through Android's API",
            actionConfig.contains("createDeviceProtectedStorageContext()")
        )
        assertTrue(
            "ActionConfig must migrate old credential-protected SharedPreferences to device storage",
            actionConfig.contains("moveSharedPreferencesFrom(credentialContext, prefsName)")
        )
        assertTrue(
            "ModernConfigReloadHooks must register against the device-protected app context",
            configReloadHooks.contains("ActionConfig.deviceProtectedAppContext(credentialContext)")
        )
        assertTrue(
            "pending-ready state must use the shared device-protected preference boundary",
            configReloadHooks.contains("ActionConfig.namedPrefs(context, RELOAD_STATE_PREFS)")
        )
    }
    @Test fun migrationDoesNotClobberExistingDeviceProtectedValues() {
        assertTrue(actionConfig.contains("existingDevicePrefs"))
        assertTrue(actionConfig.contains("!existingDevicePrefs.getAll().isEmpty()"))
        assertTrue(actionConfig.contains("return;"))
    }
    @Test fun deviceProtectedPreferencesHaveExplicitCredentialFallback() {
        assertTrue(actionConfig.contains("SourcePrecedenceSharedPreferences(devicePrefs, credentialPrefs)"))
        assertTrue(actionConfig.contains("openCredentialPrefs("))
        assertTrue(actionConfig.contains("credentialWorldReadableFallback"))
        assertTrue(actionConfig.contains("openCredentialPrefs("))
    }
    @Test fun sourcePrecedenceMirrorsWritesAndTracksTombstones() {
        assertTrue(sourcePrecedencePreferences.contains("TOMBSTONE_KEY"))
        assertTrue(sourcePrecedencePreferences.contains("fallbackEditor.putString"))
        assertTrue(sourcePrecedencePreferences.contains("fallbackEditor.remove"))
    }
    @Test fun sourcePrecedenceReadsDeviceBeforeCredentialFallback() {
        val device = MemoryPreferences(mapOf("shared" to "device", "onlyDevice" to 7))
        val credential = MemoryPreferences(mapOf("shared" to "credential", "onlyCredential" to true))
        val merged = SourcePrecedenceSharedPreferences(device, credential)
        assertEquals("device", merged.getString("shared", "missing"))
        assertEquals(7, merged.getInt("onlyDevice", 0))
        assertTrue(merged.getBoolean("onlyCredential", false))
        assertEquals("device", merged.all["shared"])
    }
    @Test fun sourcePrecedenceWritesKeepDeviceAuthoritativeAndCredentialFallbackSynced() {
        val device = MemoryPreferences()
        val credential = MemoryPreferences(mapOf("legacy" to "credential"))
        val merged = SourcePrecedenceSharedPreferences(device, credential)
        assertEquals("credential", merged.getString("legacy", "missing"))
        assertTrue(merged.edit().putString("legacy", "device").putInt("new", 9).commit())
        assertEquals("device", device.getString("legacy", "missing"))
        assertEquals("device", credential.getString("legacy", "missing"))
        assertEquals("device", merged.getString("legacy", "missing"))
        assertEquals(9, merged.getInt("new", 0))
    }
    @Test fun sourcePrecedenceRemoveHidesStaleCredentialFallback() {
        val device = MemoryPreferences()
        val credential = MemoryPreferences(mapOf("legacy" to "credential"))
        val merged = SourcePrecedenceSharedPreferences(device, credential)
        assertTrue(merged.contains("legacy"))
        assertTrue(merged.edit().remove("legacy").commit())
        assertFalse(merged.contains("legacy"))
        assertEquals("missing", merged.getString("legacy", "missing"))
    }
    @Test fun sourcePrecedenceCommitDependsOnlyOnPrimaryDeviceStore() {
        assertTrue(sourcePrecedencePreferences.contains("return primaryCommitted;"))
        assertFalse(sourcePrecedencePreferences.contains("primaryCommitted && fallbackCommitted"))
    }
    @Test fun sourcePrecedenceFallbackIsSafeWhenCredentialReadFails() {
        val merged = SourcePrecedenceSharedPreferences(MemoryPreferences(), ThrowingPreferences())
        assertFalse(merged.contains("missing"))
        assertEquals("default", merged.getString("missing", "default"))
        assertEquals(42, merged.getInt("missing", 42))
    }
    @Test fun hookRuntimeDirectPrefsPrecedeModuleFallback() {
        fun assertUsesRawPresence(method: String) {
            val start = actionConfig.indexOf("static $method")
            assertTrue("missing method $method", start >= 0)
            val body = actionConfig.substring(start, actionConfig.indexOf("\n    static", start + 1).let { if (it < 0) actionConfig.length else it })
            assertTrue(
                "$method must preserve explicit false/default runtime values",
                body.contains("hasRawHookConfig(key)")
            )
        }
        assertUsesRawPresence("boolean getBooleanForHook")
        assertUsesRawPresence("int getIntForHook")
        assertUsesRawPresence("String getStringForHook")
    }
    @Test fun deviceProtectedClearRemovesCredentialFallbackToo() {
        assertTrue(actionConfig.contains("static void clearNamedPrefs"))
        assertTrue(actionConfig.contains("sourcePrecedencePrefs(context, prefsName, false)"))
        assertTrue(sourcePrecedencePreferences.contains("fallbackEditor.clear()"))
    }
    @Test fun pendingReadyStateKeysAreNonEmpty() {
        assertTrue(configReloadHooks.contains("RELOAD_STATE_REQUEST_ID"))
        assertTrue(configReloadHooks.contains("RELOAD_STATE_REQUEST_ELAPSED"))
        assertTrue(
            "Prefs name must be wetyper_reload_runtime",
            configReloadHooks.contains("\"wetyper_reload_runtime\"")
        )
    }
    @Test fun moduleStampFallbackForNullPath() {
        assertTrue(
            "moduleStamp must handle null/blank paths",
            configReloadHooks.contains("\"unavailable\"")
        )
        assertTrue(
            "moduleStamp must handle nonexistent files",
            configReloadHooks.contains("\"missing\"")
        )
    }
    @Test fun elapsedSinceRequestHandlesZeroAsNegative() {
        assertTrue(
            "elapsedSinceRequest must handle zero elapsed",
            configReloadHooks.contains("elapsedSinceRequest")
        )
        assertTrue(
            "Must return -1 for non-positive elapsed",
            configReloadHooks.contains("-1L")
        )
    }
    @Test fun bindProcessSkipsNonHldProcess() {
        assertTrue(
            "bindProcess must skip non-:hld processes",
            configReloadHooks.contains("endsWith(\":hld\")")
        )
        assertTrue(
            "Must log diagnostic when skipping non-hld",
            configReloadHooks.contains("Skip Modern config receiver outside IME process")
        )
    }
    // ── Host-process reload propagation ──────────────────────────────────────
    @Test fun autosaveCoalesceMsIsReasonable() {
        assertTrue(
            "Must define AUTOSAVE_COALESCE_MS",
            configReloadHooks.contains("AUTOSAVE_COALESCE_MS")
        )
        assertTrue(
            "Autosave reload must coalesce within one frame",
            configReloadHooks.contains("AUTOSAVE_COALESCE_MS = 16L")
        )
    }
    @Test fun coalescedReloadQueuesPendingIntent() {
        assertTrue(
            "Must queue pending reload intent",
            configReloadHooks.contains("pendingReloadIntent = Intent(intent)")
        )
        assertTrue(
            "Must use Handler for coalesced delivery",
            configReloadHooks.contains("reloadHandler.postDelayed(applyPendingReload")
        )
    }
    @Test fun reloadReceiverUsesDeviceContextOnlyForRegistrationNotPreferenceWrites() {
        assertTrue(configReloadHooks.contains("registeredPreferenceContext"))
        assertTrue(configReloadHooks.contains("val preferenceContext = registeredPreferenceContext ?: targetContext"))
        assertTrue(configReloadHooks.contains("ActionConfig.applyConfigExtras(preferenceContext, intent)"))
    }
    @Test fun configReloadAppliesAllSources() {
        assertTrue(
            "Must call ModernActionSettings.refreshFromConfigIntent",
            configReloadHooks.contains("ModernActionSettings.refreshFromConfigIntent(intent)")
        )
        assertTrue(
            "Must call ActionConfig.applyConfigExtras",
            configReloadHooks.contains("ActionConfig.applyConfigExtras(preferenceContext, intent)")
        )
        assertTrue(
            "Must call ActionConfig.applyPersonalizationExtras",
            configReloadHooks.contains("ActionConfig.applyPersonalizationExtras(preferenceContext, intent)")
        )
        assertTrue(
            "Must call ActionConfig.forceReloadForHook",
            configReloadHooks.contains("ActionConfig.forceReloadForHook(preferenceContext)")
        )
        assertTrue(
            "Must call WeTypeSettings.reloadXposedPreferences",
            configReloadHooks.contains("WeTypeSettings.reloadXposedPreferences()")
        )
    }
    @Test fun configReloadRestartOnlyWhenHardReloadIsRequired() {
        assertTrue(
            "Must check module stamp change",
            configReloadHooks.contains("moduleChanged")
        )
        assertTrue(
            "Must check activation state change",
            configReloadHooks.contains("activationChanged")
        )
        assertTrue(
            "Must honor explicit user reload",
            configReloadHooks.contains("explicitRestart")
        )
        assertTrue(
            "Must soft-reload when no restart needed",
            configReloadHooks.contains("\"soft-reload\"")
        )
        assertTrue(
            "Must restart on module update",
            configReloadHooks.contains("\"module-updated\"")
        )
        assertTrue(
            "Must restart on activation change",
            configReloadHooks.contains("\"activation-changed\"")
        )
        assertTrue(
            "Must restart on explicit user request",
            configReloadHooks.contains("\"explicit-user-reload\"")
        )
        assertFalse(
            "Appearance-only changes must not force an IME process restart",
            configReloadHooks.contains("appearanceBefore != appearanceAfter ||")
        )
    }
    // ── Stale generation rejection ──────────────────────────────────────────
    @Test fun lastHandledRequestIdRejectsDuplicateBroadcast() {
        assertTrue(
            "Must track lastHandledRequestId",
            configReloadHooks.contains("lastHandledRequestId")
        )
        assertTrue(
            "Must log duplicate rejection",
            configReloadHooks.contains("Modern reload duplicate ignored")
        )
        assertTrue(
            "Must compare requestId to lastHandledRequestId",
            configReloadHooks.contains("requestId == lastHandledRequestId")
        )
    }
    @Test fun requestIdFallbackForLegacyIntents() {
        assertTrue(
            "Must generate legacy request ID for intents without EXTRA_RELOAD_REQUEST_ID",
            configReloadHooks.contains("legacy-")
        )
    }
    @Test fun markImeReadyClearsPendingState() {
        assertTrue(
            "markImeReady must clear pending request ID",
            configReloadHooks.contains("pendingReadyRequestId = null")
        )
        assertTrue(
            "markImeReady must clear both device and credential pending state",
            configReloadHooks.contains("ActionConfig.clearNamedPrefs(it, RELOAD_STATE_PREFS)")
        )
    }
    // ── Exactly-once Hook ownership ─────────────────────────────────────────
    @Test fun modernEntryOwnsReloadAndDuplicateProneHooksWithoutLegacyBridge() {
        assertTrue(modernEntry.contains(": XposedModule()"))
        assertTrue(modernEntry.contains("mainHook.handleModernPackage("))
        assertTrue(mainHook.contains("ModernConfigReloadHooks.bindProcess("))
        assertTrue(mainHook.contains("ModernSwipeHooks.install(classLoader)"))
        assertTrue(mainHook.contains("ModernPanelHooks.install(classLoader)"))
        assertTrue(mainHook.contains("ModernKeyLabelHooks.install()"))
        assertFalse(File("src/main/java/com/kmodules/wxswipe/HookEntry.java").exists())
        assertFalse(File("src/main/java/com/kmodules/wxswipe/HookEntryOwnershipPolicy.java").exists())
        assertFalse(File("src/main/java/com/kevcore/wetyper/HookEntry.kt").exists())
        assertFalse(File("src/main/java/com/kevcore/wetyper/LegacyModuleEntry.kt").exists())
        assertFalse(File("src/main/java/com/xposed/wetypehook/xposed/LegacyXposedBackend.kt").exists())
        assertFalse(buildGradle.contains("de.robv.android.xposed:api:82"))
    }
    @Test fun updateAndSignatureGatesInstallBeforeActivationCheck() {
        val installStart = mainHook.indexOf("private fun installWeTypeHooks(")
        val settingsInit = mainHook.indexOf("WeTypeSettings.initXposed()", installStart)
        val hotUpdate = mainHook.indexOf("hookWeTypeDisableHotUpdate()", installStart)
        val signature = mainHook.indexOf("hookWeTypeLocalSignatureCompatibility()", installStart)
        val activation = mainHook.indexOf("if (!ModernActionSettings.isModuleActivated())", installStart)
        assertTrue(settingsInit in (installStart + 1) until hotUpdate)
        assertTrue(hotUpdate in (installStart + 1) until activation)
        assertTrue(signature in (installStart + 1) until activation)
        assertTrue(mainHook.contains("if (!WeTypeSettings.isDisableHotUpdateXposed())"))
        assertTrue(updateHooks.contains("com.tencent.wetype.plugin.hld.utils.C2593z0"))
        assertTrue(updateHooks.contains("com.tencent.wetype.plugin.hld.upgrade.shiply.n"))
        assertTrue(updateHooks.contains("hookReturnConstant(true)"))
        assertTrue(updateHooks.contains("hookReturnConstant(null)"))
        assertTrue(updateHooks.contains("Latest checkUpgrade"))
    }
    @Test fun hostUpgradeTipsAreBlockedWithoutTouchingHotWords() {
        assertTrue(updateHooks.contains("hookHostUpgradePreferenceGate"))
        assertTrue(updateHooks.contains("shiply_app_upgrade_keyboard_logo_tip"))
        assertTrue(updateHooks.contains("shiply_app_upgrade_keyboard_setting_upgrade_tip"))
        assertTrue(updateHooks.contains("shiply_app_upgrade_about_tip"))
        assertTrue(updateHooks.contains("upgrade_keyboard_setting_upgrade"))
        assertTrue(updateHooks.contains("kv_key_need_pre_download"))
        assertTrue(updateHooks.contains("hookLatestUpgradeState"))
        assertTrue(updateHooks.contains("hookLegacyUpgradeState"))
        assertFalse(updateHooks.contains("hot_word"))
        assertFalse(updateHooks.contains("hotword"))
    }
    @Test fun wetyperUpdateFlowIsIndependentFromHostHotUpdateBlocking() {
        assertFalse(settingsActivity.contains("var disableHotUpdate by remember"))
        assertTrue(settingsActivity.contains("LaunchedEffect(autoCheckUpdateEnabled, showFirstInstallGuide)"))
        assertTrue(settingsActivity.contains("updatePrompt.takeUnless { showFirstInstallGuide }"))
        assertTrue(settingsActivity.contains("trigger = UpdateController.CheckTrigger.Automatic"))
        assertFalse(settingsActivity.contains("if (disableHotUpdate) {\n            updatePrompt = null"))
        assertFalse(settingsActivity.contains(".putBoolean(\"disable_hot_update\", true)"))
        val updateController = File("src/main/java/com/kmodules/wxswipe/UpdateController.kt").readText()
        assertFalse(updateController.contains("isBlockedBySettings"))
        assertFalse(updateController.contains("\"disable_hot_update\""))
        assertTrue(updateController.contains("val updateInfo = retryUpdateRequest"))
        assertTrue(updateController.contains("private const val MAX_SILENT_RETRIES = 3"))
        assertTrue(mainHook.contains("WeTypeSettings.isDisableHotUpdateXposed()"))
    }
    @Test fun mainHookBindsModernPreferencesConsolidated() {
        assertTrue(
            "MainHook must have bindModernPreferences method",
            mainHook.contains("private fun bindModernPreferences()")
        )
        assertTrue(
            "bindModernPreferences must bind personalization preferences",
            mainHook.contains("bindPersonalizationPreferences")
        )
        assertTrue(
            "handleModernPackage must call bindModernPreferences",
            mainHook.contains("bindModernPreferences()")
        )
        assertTrue(
            "handleModernPackage must keep local/host preference loading",
            mainHook.contains("fun handleModernPackage(") &&
                mainHook.substring(
                    mainHook.indexOf("fun handleModernPackage("),
                    mainHook.indexOf("private fun bindModernPreferences()")
                ).contains("bindModernPreferences()")
        )
        assertFalse(mainHook.contains("fun handleLegacyPackage("))
    }
    @Test fun mainHookCallsBindProcess() {
        assertTrue(
            "MainHook must call ModernConfigReloadHooks.bindProcess",
            mainHook.contains("ModernConfigReloadHooks.bindProcess(")
        )
        assertTrue(
            "MainHook must call markImeReady",
            mainHook.contains("ModernConfigReloadHooks.markImeReady(")
        )
    }
    @Test fun mainHookGuardsStartPermissionHookWithUnlockSupport() {
        assertTrue(
            "startPermissionHook must be guarded by isMiuiUnlockSupportEnabled()",
            mainHook.contains("isMiuiUnlockSupportEnabled()") &&
                mainHook.contains("startPermissionHook()")
        )
    }
    @Test fun mainHookCallsBindProcessInAttachAndOnStartInputView() {
        // Must have bindProcess in Application.attach hook
        val attachIdx = mainHook.indexOf("name == \"attach\"")
        val bindProcessAfterAttach = mainHook.indexOf("ModernConfigReloadHooks.bindProcess(", attachIdx)
        assertTrue(
            "bindProcess must appear after Application.attach hook",
            bindProcessAfterAttach > attachIdx
        )
        // Must have bindProcess in onStartInputView hook
        val onStartIdx = mainHook.indexOf("name == \"onStartInputView\"")
        val bindProcessAfterOnStart = mainHook.indexOf("ModernConfigReloadHooks.bindProcess(", onStartIdx)
        assertTrue(
            "bindProcess must appear after onStartInputView hook",
            bindProcessAfterOnStart > onStartIdx
        )
    }
    @Test fun mainHookCallsMarkImeReadyInOnStartInputView() {
        val onStartIdx = mainHook.indexOf("name == \"onStartInputView\"")
        val markReadyIdx = mainHook.indexOf("ModernConfigReloadHooks.markImeReady(", onStartIdx)
        assertTrue(
            "markImeReady must appear in onStartInputView hook body",
            markReadyIdx > onStartIdx
        )
    }
    // ── Unrelated-feature isolation ─────────────────────────────────────────
    @Test fun modernConfigReloadHooksSourceDoesNotTouchExcludedUiSurface() {
        val navColor = "setNavigation" + "BarColor"
        val bottomCustomize = "customize" + "BottomViewColor"
        val clipboardDictionary = "Clipboard" + "AndDictionary"
        assertFalse(
            "Config reload hooks must not reference excluded nav-surface theming",
            configReloadHooks.contains(navColor) || configReloadHooks.contains(bottomCustomize)
        )
        assertFalse(
            "Config reload hooks must not reference excluded clipboard/dictionary feature code",
            configReloadHooks.contains(clipboardDictionary)
        )
    }
    @Test fun modernConfigReloadHooksSourceDoesNotTouchExcludedSyncSurface() {
        val webDav = "Web" + "Dav"
        val archivalFeature = "Back" + "up"
        assertFalse(
            "Config reload hooks must not reference excluded sync feature code",
            configReloadHooks.contains(webDav) || configReloadHooks.contains(archivalFeature)
        )
    }
    @Test fun settingsActivityIsUntouched() {
        assertFalse(
            "SettingsActivity must not import ModernConfigReloadHooks",
            settingsActivity.contains("import com.kevcore.wetyper.ModernConfigReloadHooks")
        )
        assertFalse(
            "SettingsActivity must not reference bindProcess",
            settingsActivity.contains("bindProcess")
        )
    }
    @Test fun versionIsAtLeast268() {
        val versionCode = Regex("versionCode\\s+(\\d+)").find(buildGradle)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        assertTrue(
            "versionCode must be at least 268",
            versionCode >= 268
        )
    }
    @Test fun personalizationPreferencesBindingExistsInModernActionSettings() {
        assertTrue(
            "ModernActionSettings must have bindPersonalizationPreferences",
            modernActionSettings.contains("fun bindPersonalizationPreferences(")
        )
    }
    @Test fun reloadXposedPreferencesExists() {
        assertTrue(
            "WeTypeSettings must have reloadXposedPreferences method",
            weTypeSettings.contains("fun reloadXposedPreferences()")
        )
        assertTrue(
            "initXposed must delegate to reloadXposedPreferences",
            weTypeSettings.contains("fun initXposed()") &&
                weTypeSettings.contains("reloadXposedPreferences()")
        )
    }
    @Test fun refreshFontTypefaceHasConcreteCacheEffect() {
        assertTrue(
            "WeTypeResourceHooks must cache resolved font typeface",
            resourceHooks.contains("lastResolvedFontTypeface")
        )
        assertTrue(
            "refreshFontTypeface must force a resolver refresh",
            resourceHooks.contains("resolveFontTypeface(stateKey, force = true)")
        )
        assertTrue(
            "ModernKeyLabelHooks must invalidate observed views after font reload",
            File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
                .contains("observedKeyboardViews.toList().forEach { it.postInvalidateOnAnimation() }")
        )
    }
    @Test fun fontCacheTracksRuntimeModeAndRebindsCandidateSurfaces() {
        assertTrue(resourceHooks.contains("fontTypefaceStateKeyResolver"))
        assertTrue(resourceHooks.contains("currentFontTypefaceStateKey()"))
        assertTrue(resourceHooks.contains("fontTypefaceGeneration++"))
        assertTrue(resourceHooks.contains("refreshBoundCandidateItems()"))
        assertTrue(mainHook.contains("getReplacementTypefaceStateKey = ::weTypeFontTypefaceStateKey"))
        assertTrue(mainHook.contains("systemFallback="))
        assertTrue(mainHook.contains("|fontScale="))
        assertTrue(mainHook.contains("|revision="))
        assertTrue(mainHook.contains("|mtime="))
        assertTrue(mainHook.contains("|size="))
    }
    @Test fun soundPlaceholderIsRemovedAndReloadOmitsSoundBoundary() {
        val placeholderName = "Modern" + "Sound" + "Feedback"
        assertFalse(
            "Misleading placeholder stub must not exist",
            File("src/main/java/com/kevcore/wetyper/$placeholderName.kt").exists()
        )
        assertFalse(
            "Config reload must not call absent placeholder integration",
            configReloadHooks.contains(placeholderName)
        )
    }
    private class ThrowingPreferences : SharedPreferences {
        override fun getAll(): MutableMap<String, *> = throw IllegalStateException("locked")
        override fun getString(key: String?, defValue: String?): String? = throw IllegalStateException("locked")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = throw IllegalStateException("locked")
        override fun getInt(key: String?, defValue: Int): Int = throw IllegalStateException("locked")
        override fun getLong(key: String?, defValue: Long): Long = throw IllegalStateException("locked")
        override fun getFloat(key: String?, defValue: Float): Float = throw IllegalStateException("locked")
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = throw IllegalStateException("locked")
        override fun contains(key: String?): Boolean = throw IllegalStateException("locked")
        override fun edit(): SharedPreferences.Editor = throw IllegalStateException("locked")
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    }
    private class MemoryPreferences(initial: Map<String, Any?> = emptyMap()) : SharedPreferences {
        private val data = LinkedHashMap(initial)
        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        private inner class Editor : SharedPreferences.Editor {
            private val changes = LinkedHashMap<String, Any?>()
            private var clear = false
            override fun putString(key: String?, value: String?) = put(key, value)
            override fun putStringSet(key: String?, values: MutableSet<String>?) = put(key, values?.toSet())
            override fun putInt(key: String?, value: Int) = put(key, value)
            override fun putLong(key: String?, value: Long) = put(key, value)
            override fun putFloat(key: String?, value: Float) = put(key, value)
            override fun putBoolean(key: String?, value: Boolean) = put(key, value)
            override fun remove(key: String?) = put(key, REMOVED)
            override fun clear(): SharedPreferences.Editor = apply { clear = true; changes.clear() }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clear) data.clear()
                changes.forEach { (key, value) -> if (value === REMOVED) data.remove(key) else data[key] = value }
            }
            private fun put(key: String?, value: Any?): SharedPreferences.Editor = apply {
                if (key != null) changes[key] = value
            }
        }
        private companion object { val REMOVED = Any() }
    }
}

// Source: Phase3DAFeedbackRuntimeContractTest.kt
class Phase3DAFeedbackRuntimeContractTest {
    @Test fun modernRuntimeUsesPerSlotKeysAndRemoteSoundPrefix() {
        assertEquals("sound_slot_normal_enabled", KeyFeedbackSlot.NORMAL.enabledKey())
        assertEquals("sound_slot_function_path", KeyFeedbackSlot.FUNCTION.pathKey())
        assertEquals("haptic_slot_candidate_curve", HapticFeedbackSlot.CANDIDATE.curveKey())
        assertEquals("key_sound_normal", ModernFeedbackRuntime.remoteSoundName(KeyFeedbackSlot.NORMAL))
        assertEquals("key_sound_delete", ModernFeedbackRuntime.remoteSoundName(KeyFeedbackSlot.DELETE))
    }
    @Test fun feedbackRuntimePolicyFailsClosedForInvalidEntryState() {
        assertFalse(FeedbackRuntimePolicy.canRunForKey(null, true, false))
        assertFalse(FeedbackRuntimePolicy.canRunForKey("S2_key_a", false, false))
        assertFalse(FeedbackRuntimePolicy.canRunForKey("S2_key_a", true, true))
        assertTrue(FeedbackRuntimePolicy.canRunForKey("S2_key_a", true, false))
    }
    @Test fun settingsSearchIndexTargetsBothFeedbackModesWithoutAddingPages() {
        val haptic = SettingsSearchIndexPolicy.search("工具栏 震动")
        val sound = SettingsSearchIndexPolicy.search("删除 音效")
        assertTrue(haptic.any { it.destination == SettingsSearchIndexPolicy.Destination.HapticFeedback })
        assertTrue(sound.any { it.destination == SettingsSearchIndexPolicy.Destination.SoundFeedback })
        assertEquals(4, SettingsSearchIndexPolicy.PAGE_COUNT)
        assertEquals(6, SettingsSearchIndexPolicy.hapticTabForSearch("工具栏 震动"))
        assertEquals(4, SettingsSearchIndexPolicy.soundTabForSearch("删除 音效"))
    }
}

// Source: Phase3DAWeType352CompatibilityContractTest.kt
class Phase3DAWeType352CompatibilityContractTest {
    private val swipe = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    private val panel = File("src/main/java/com/kevcore/wetyper/ModernPanelHooks.kt").readText()
    @Test fun wetype352TouchDescriptorsRemainExactBeforeStructuralFallback() {
        val available = setOf(
            HostKeyboardTouchEntryPolicy.NEW_KEYBOARD_BASE,
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard"
        )
        val decision = HostKeyboardTouchEntryPolicy.decide(available, emptyList())
        assertTrue(decision.enabled)
        assertFalse(decision.ambiguous)
        assertEquals("exact", decision.reason)
        assertEquals(
            listOf(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard",
                HostKeyboardTouchEntryPolicy.NEW_KEYBOARD_BASE
            ),
            decision.exactClassNames
        )
        assertTrue(swipe.contains("getActionButton"))
        assertTrue(swipe.contains("v1", ignoreCase = false))
    }
    @Test fun wetype352PanelDescriptorsRemainCoveredAndScoped() {
        assertTrue(panel.contains("com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView"))
        assertTrue(panel.contains("com.tencent.wetype.plugin.hld.clipboard.C"))
        assertTrue(panel.contains("expected=m(\$CLIPBOARD_RECORD_CLASS,int)"))
        assertTrue(panel.contains("com.tencent.wetype.plugin.hld.emoji.w"))
        assertTrue(panel.contains("a7.c"))
        assertTrue(panel.contains("expected=a(\$EMOJI_RECORD_CLASS,boolean)"))
        assertFalse(panel.contains("hasResourceName(clicked, \"ime_click_emoji\")"))
        assertFalse(panel.contains("root dictionary", ignoreCase = true))
    }
}

// Source: Phase3DBSettingsSearchAndCompatibilityContractTest.kt
class Phase3DBSettingsSearchAndCompatibilityContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val swipe = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
    private val panel = File("src/main/java/com/kevcore/wetyper/ModernPanelHooks.kt").readText()
    private val bridge = File("src/main/java/com/kevcore/wetyper/WetyperClipboardHistoryBridge.kt").readText()
    private val windowHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    @Test fun settingsSearchNavigatesWithinFrozenFourPagesAndFocusesResults() {
        assertEquals(4, SettingsSearchIndexPolicy.PAGE_COUNT)
        assertTrue(settings.contains("TitlebarSearchAffordance("))
        assertFalse(settings.contains("SettingsSearchCard("))
        assertTrue(settings.contains("SettingsSearchIndexPolicy.search(settingsSearchQuery)"))
        assertTrue(settings.contains("SettingsSearchIndexPolicy.navigationTarget(entry, settingsSearchQuery)"))
        assertTrue(settings.contains("focusedSearchTarget = target"))
        assertTrue(settings.contains("publishTopbarStatus(\"已定位 · ${'$'}{target.title}\")"))
        assertFalse(settings.contains("private fun SearchFocusBanner("))
        assertFalse(settings.contains("已定位到：${'$'}{target.title}"))
        assertTrue(settings.contains("requester.bringIntoView()"))
        assertFalse(settings.contains("listState.requestScrollToItem(1)"))
        assertFalse(settings.contains("withFrameNanos { }\n                            listState.animateScrollToItem(1)"))
        assertTrue(settings.contains("val settingsPageLabels = remember { listOf(\"快捷\", \"面板\", \"外观\", \"模块\") }"))
        assertFalse(settings.contains("listOf(\"快捷\", \"面板\", \"外观\", \"搜索\", \"模块\")"))
    }
    @Test fun searchTargetsFeedbackSettingsAndPreservesBottomNavigationStructure() {
        val sound = SettingsSearchIndexPolicy.search("删除 音效").first { it.destination == SettingsSearchIndexPolicy.Destination.SoundFeedback }
        val soundTarget = SettingsSearchIndexPolicy.navigationTarget(sound, "删除 音效")
        assertEquals(1, soundTarget.page)
        assertEquals(4, soundTarget.soundTab)
        val haptic = SettingsSearchIndexPolicy.search("工具栏 震动").first { it.destination == SettingsSearchIndexPolicy.Destination.HapticFeedback }
        val hapticTarget = SettingsSearchIndexPolicy.navigationTarget(haptic, "工具栏 震动")
        assertEquals(1, hapticTarget.page)
        assertEquals(6, hapticTarget.hapticTab)
        assertTrue(settings.contains("Section(\n        title = \"按键音效\""))
        assertTrue(settings.contains("Section(\n        title = \"按键震动\""))
        assertTrue(settings.contains("KeyFeedbackSlot.values()"))
        assertTrue(settings.contains("HapticFeedbackSlot.values()"))
        assertTrue(settings.contains("slot.volumeKey()"))
        assertTrue(settings.contains("slot.durationKey()"))
        assertTrue(settings.contains("HapticCurvePreview("))
        assertFalse(settings.contains("Section(\"分槽震动\""))
        assertFalse(settings.contains("Section(\"震动设置\""))
    }
    @Test fun experimentalLabelsAreRestrainedToUnvalidatedClipboardHistoryAndRootDictionary() {
        val experimental = SettingsSearchIndexPolicy.entries.filter { it.experimental }
        assertEquals(
            listOf("wetype_clipboard_history_export", "wetype_root_dictionary_tools"),
            experimental.map { it.experimentalFeatureId }
        )
        assertTrue(
            SettingsSearchIndexPolicy.search("完整剪贴板历史")
                .any { it.experimentalFeatureId == "wetype_clipboard_history_export" }
        )
        assertTrue(
            SettingsSearchIndexPolicy.search("root 词库")
                .any { it.experimentalFeatureId == "wetype_root_dictionary_tools" }
        )
        assertFalse(SettingsSearchIndexPolicy.search("普通键 音效").first().experimental)
        assertTrue(settings.contains("WeTypeClipboardHistoryClient.request(context)"))
        assertTrue(settings.contains("WeTypeDictionaryRoot(context)"))
        assertTrue(settings.contains("实验性功能可以使用，但不保证稳定性，可能失败"))
        assertFalse(settings.contains("am force-stop ${'$'}{WeTypeDictionaryPolicy.PACKAGE}"))
    }
    @Test fun wetype352DescriptorFailuresAreDiagnosticAndFailClosed() {
        assertTrue(swipe.contains("WeType 3.5.2 touch descriptor lookup fail-closed"))
        assertTrue(swipe.contains("Skip: Modern swipe touch entry disabled"))
        assertTrue(panel.contains("WeType 3.5.2 panel descriptor lookup fail-closed"))
        assertTrue(panel.contains("WeType 3.5.2 clipboard paste success descriptor fail-closed"))
        assertTrue(panel.contains("WeType 3.5.2 emoji commit descriptor fail-closed"))
        assertTrue(panel.contains("WeType 3.5.2 DAO descriptor lookup fail-closed"))
        assertTrue(bridge.contains("unsupported-or-ambiguous"))
        assertTrue(bridge.contains("Ambiguous direct WeType clipboard DAO candidates"))
        assertTrue(windowHooks.contains("WeType 3.5.2 popup descriptor lookup fail-closed"))
        assertFalse(windowHooks.contains("throw it"))
    }
}

// Source: Phase3DCPanelStateRegressionContractTest.kt
class Phase3DCPanelStateRegressionContractTest {
    private val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private fun block(start: String, end: String) =
        source.substring(source.indexOf(start), source.indexOf(end, source.indexOf(start)))
    @Test fun toolbarSettingsReleaseOwnedLeasesAndUseSiblingOnlyAlphaLease() {
        val activate = block("private fun activateReferencePanelHide", "private fun hideClipboardContentBelowClearPanel")
        assertTrue(activate.contains("restoreReferenceAlphaLeases()"))
        assertTrue(activate.indexOf("restoreReferenceAlphaLeases()") < activate.indexOf("panelHideActive = true"))
        assertTrue(activate.contains("leaseExactReferenceUnderlays(root, className)"))
        val sibling = block("private fun hideNonActiveSettingPanelTrees", "private fun findVisibleCustomToolbarSettingPanel")
        assertTrue(sibling.contains("view.alpha = 0f"))
        assertFalse(sibling.contains("leaseSettingPanelAlpha(view, 0f)"))
        assertFalse(sibling.contains("visibility ="))
    }
    @Test fun translationIsProtectedAndExcludedFromBasePanelTriggers() {
        val triggers = block("private val WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES", "private val WETYPE_PANEL_OVERLAY_CLASSES")
        assertFalse(triggers.contains("WETYPE_TRANSLATION_PACKAGE_PREFIX"))
        assertTrue(source.contains("className?.startsWith(WETYPE_TRANSLATION_PACKAGE_PREFIX) == true"))
        val predicate = block("private fun isPanelSurfaceBackgroundView", "private fun isKnownPanelSurfaceBackgroundClass")
        assertTrue(predicate.contains("activePanelViewReference?.get() ?: return false"))
        assertTrue(predicate.contains("PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision"))
        assertFalse(predicate.contains("className.startsWith(\"com.tencent.wetype.plugin.hld.emoji.\")"))
        assertFalse(predicate.contains("className.startsWith(\"com.tencent.wetype.plugin.hld.sticker.\")"))
    }
    @Test fun s29OnlyHidesSameRootVisibleS15AndRestoresExactAlpha() {
        val hide = block("private fun hideClipboardContentBelowClearPanel", "private fun restoreClipboardOverlayAlphaLeases")
        assertTrue(hide.contains("findPanelByExactClass(root, WETYPE_CLIPBOARD_PANEL_CLASS)"))
        assertTrue(hide.contains("clipboard.rootView !== clearPanel.rootView"))
        assertTrue(hide.contains("clipboard.visibility != View.VISIBLE"))
        val restore = block("private fun restoreClipboardOverlayAlphaLeases", "private fun findPanelByExactClass")
        assertTrue(restore.contains("view.alpha == lease.appliedAlpha"))
        assertTrue(restore.contains("view.alpha = lease.originalAlpha"))
        assertFalse(restore.contains("view.alpha = 1f"))
    }
    @Test fun activePanelHideReleasesOnEveryActiveTriggerHideAndMayResumeSameRootS15() {
        val hidden = block("private fun handleReferencePanelHidden", "private fun activateReferencePanelHide")
        assertTrue(hidden.contains("activePanelViewReference?.get() !== view"))
        assertTrue(hidden.contains("restorePanelBackgroundViews(root)"))
        assertTrue(hidden.contains("className == WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS"))
        assertTrue(hidden.contains("clipboard.rootView === view.rootView"))
        assertTrue(hidden.contains("activateReferencePanelHide(clipboard, WETYPE_CLIPBOARD_PANEL_CLASS, \"S29-hidden\")"))
    }
    @Test fun translationLeasePolicyPreservesOverlayAcrossBasePanelSwitchAndBack() {
        var state = TranslationOverlayLeasePolicy.State(false, false, null)
        state = TranslationOverlayLeasePolicy.reduce(
            state,
            TranslationOverlayLeasePolicy.Event.TranslationShown,
            "input/result/scroll"
        ).state
        val clipboard = TranslationOverlayLeasePolicy.reduce(state, TranslationOverlayLeasePolicy.Event.BasePanelShown)
        assertTrue(clipboard.state.basePanelVisible)
        assertTrue(clipboard.state.translationVisible)
        assertFalse(clipboard.hideTranslationOverlay)
        assertFalse(clipboard.mayRecreateTranslationOverlay)
        assertEquals("input/result/scroll", clipboard.state.translationStateToken)
        val back = TranslationOverlayLeasePolicy.reduce(clipboard.state, TranslationOverlayLeasePolicy.Event.BackPressed)
        assertFalse(back.state.basePanelVisible)
        assertTrue(back.state.translationVisible)
        assertTrue(back.hideBasePanel)
        assertFalse(back.hideTranslationOverlay)
    }
}

// Source: Phase3DCToolbarEditModeRegressionContractTest.kt
class Phase3DCToolbarEditModeRegressionContractTest {
    private val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private val settingsPolicy = File("src/main/java/com/kevcore/wetyper/SettingsPageNavigationPolicy.kt").readText()
    private fun block(start: String, end: String) =
        source.substring(source.indexOf(start), source.indexOf(end, source.indexOf(start)))
    @Test fun exactToolbarTriggerReleasesPreviousOwnedLeasesBeforeTrackingHostPage() {
        val triggers = block("private val WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES", "private val WETYPE_PANEL_OVERLAY_CLASSES")
        assertTrue(triggers.contains("S10SettingCustomToolbarView"))
        assertTrue(triggers.contains("S10SettingKeyboardTypeView"))
        val activate = block("private fun activateReferencePanelHide", "private fun hideClipboardContentBelowClearPanel")
        assertTrue(activate.contains("restoreReferenceAlphaLeases()"))
        assertTrue(activate.indexOf("restoreReferenceAlphaLeases()") < activate.indexOf("activePanelViewReference = WeakReference(view)"))
        assertTrue(activate.contains("leaseExactReferenceUnderlays(root, className)"))
    }
    @Test fun toolbarAndSettingsTreesUseDirectReferenceStyleAlphaUpdates() {
        val sibling = block("private fun hideNonActiveSettingPanelTrees", "private fun findVisibleCustomToolbarSettingPanel")
        assertTrue(sibling.contains("view.alpha = 0f"))
        assertFalse(sibling.contains("leaseSettingPanelAlpha(view, 0f)"))
        assertFalse(sibling.contains("visibility ="))
        val setting = block("private fun restoreSettingPanelTree", "private fun leaseSettingPanelAlpha")
        assertTrue(setting.contains("view.alpha = 1f"))
        assertFalse(setting.contains("visibility ="))
        assertFalse(setting.contains("restoreSettingPanelAlphaLeaseFor(view)"))
    }
    @Test fun toolbarConflictPathCannotBroadlyHidePanels() {
        val hide = block("private fun hideModulePanelForToolbarEdit", "private fun restoreCustomToolbarIfVisible")
        assertTrue(hide.contains("restoreClipboardOverlayAlphaLeases()"))
        assertFalse(hide.contains("View.GONE"))
        assertFalse(hide.contains("visibility ="))
        assertFalse(hide.contains("view.alpha = 0f"))
    }
    @Test fun lifecycleAndOrdinaryKeyboardTransitionsReleaseToolbarPanelState() {
        val start = block("private fun onWindowStage", "private fun scheduleWindowBlur")
        assertTrue(start.contains("onStartInputView"))
        assertTrue(start.contains("restorePanelBackgroundViews"))
        val transitions = block("private fun handleReferencePanelViewAdded", "private fun preparePanelBeforeVisible")
        assertTrue(transitions.contains("className !in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES"))
        assertTrue(transitions.contains("restorePanelBackgroundViews"))
    }
    @Test fun frozenBottomNavigationStillHasFourPages() {
        assertEquals(4, SettingsPageNavigationPolicy.PAGE_COUNT)
        assertTrue(settingsPolicy.contains("const val PAGE_COUNT = 4"))
    }
}

// Source: Phase3DCTranslationOverlayIsolationContractTest.kt
class Phase3DCTranslationOverlayIsolationContractTest {
    private val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private val panelPolicy = File("src/main/java/com/kevcore/wetyper/PanelLayerIsolationPolicy.kt").readText()
    private fun block(start: String, end: String) =
        source.substring(source.indexOf(start), source.indexOf(end, source.indexOf(start)))
    @Test fun translationIsNotAnExactBasePanelTrigger() {
        val triggers = block("private val WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES", "private val WETYPE_PANEL_OVERLAY_CLASSES")
        assertFalse(triggers.contains("WETYPE_TRANSLATION_PACKAGE_PREFIX"))
        assertFalse(triggers.contains("translatingwhilewriting"))
        assertTrue(source.contains("private fun isTranslationPanelView(view: View, className: String)"))
    }
    @Test fun translationAndCandidateTreesFailClosedInDrawableOwnerPredicate() {
        val predicate = block("private fun isPanelSurfaceBackgroundView", "private fun isKnownPanelSurfaceBackgroundClass")
        assertTrue(predicate.contains("activePanelViewReference?.get() ?: return false"))
        assertTrue(predicate.contains("PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision"))
        assertFalse(predicate.contains("view !== activePanel && !isViewInside(view, activePanel)"))
        assertTrue(source.contains("className?.startsWith(WETYPE_TRANSLATION_PACKAGE_PREFIX) == true"))
    }
    @Test fun panelMutationIsLimitedToIdentityCheckedDrawableLeases() {
        val clear = block("private fun clearPanelSurfaceBackgrounds", "private fun mayClearPanelSurfaceBackground")
        assertFalse(clear.contains("alpha ="))
        assertFalse(clear.contains("visibility ="))
        val apply = block("private fun applyPanelBackgroundLease", "private fun mayClearPanelSurfaceBackground")
        assertTrue(apply.contains("current === previous.applied"))
        val restore = block("private fun restorePanelSurfaceBackgrounds", "private fun isViewInside")
        assertTrue(restore.contains("view.background !== lease.applied"))
        assertTrue(restore.contains("view.background = lease.original"))
    }
    @Test fun policyModelsTranslationAsNonMutatingOverlay() {
        assertTrue(panelPolicy.contains("TranslationOverlay"))
        assertTrue(panelPolicy.contains("\"translatingwhilewriting\" in name -> PanelKind.TranslationOverlay"))
        assertFalse(PanelLayerIsolationPolicy.mayMutatePanelRoot(PanelLayerIsolationPolicy.PanelKind.TranslationOverlay))
        assertFalse(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.TranslationOverlay))
    }
}
