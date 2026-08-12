package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: PanelClipboardEmojiSurfaceWhitelistTest.kt
class PanelClipboardEmojiSurfaceWhitelistTest {
    private fun decision(kind: PanelLayerIsolationPolicy.PanelKind, className: String?, id: String?, inside: Boolean = true) =
        PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(kind, className, id, inside)
    @Test fun clipboardClearsOnlyVerifiedBackgroundSurfaces() {
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
                "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard", null))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
                "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView", "t15_clipboard_list"))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
                "com.tencent.wetype.plugin.hld.customphrase.ImeCustomPhraseScrollView", null))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
                "android.widget.ScrollView", "clipboard_scroll_view"))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
                "android.widget.FrameLayout", "clipboard_content_scrollview"))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
                "android.view.View", "clipboard_empty_bg"))
    }
    @Test fun emojiClearsOnlyVerifiedBackgroundSurfaces() {
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard", null))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
                "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView", "s11_emoji_title_board"))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
                "com.tencent.wetype.plugin.hld.emoji.ImeEmojiPagerView", "s11_emoji_content_container"))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
                "android.widget.LinearLayout", "s11_emoji_type_container"))
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear,
            decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
                "android.widget.FrameLayout", "emoji_type_root"))
    }
    @Test fun nonTargetLayersAreKept() {
        val keep = PanelLayerIsolationPolicy.PanelSurfaceDecision.Keep
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
            "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardRecordItem", "clipboard_record_item"))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
            "com.tencent.mm.ui.widget.imageview.WeImageView", "custom_btn_iv"))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
            "com.tencent.wetype.plugin.hld.sticker.customemoji.view.d", "custom_emoji_button"))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
            "com.tencent.wetype.plugin.hld.view.ImeRadiusFrameLayout", null, inside = false))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector,
            "com.tencent.wetype.plugin.hld.view.ImeRadiusLinearLayout", null))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
            "com.tencent.wetype.plugin.hld.floatview.p", "hover_symbol_popup"))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Unknown,
            "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView", "s11_emoji_title_board"))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
            "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView", "s11_emoji_title_board", inside = false))
    }
    @Test fun radiusChromeClearsOnlyInsideRealOverlayPanels() {
        val clear = PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear
        val keep = PanelLayerIsolationPolicy.PanelSurfaceDecision.Keep
        assertEquals(clear, decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
            "com.tencent.wetype.plugin.hld.view.ImeRadiusLinearLayout", null))
        assertEquals(clear, decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
            "com.tencent.wetype.plugin.hld.view.ImeRadiusConstraintLayout", null))
        assertEquals(clear, decision(PanelLayerIsolationPolicy.PanelKind.ImagePreview,
            "com.tencent.wetype.plugin.hld.view.ImeRadiusFrameLayout", null))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.SettingPanel,
            "com.tencent.wetype.plugin.hld.view.ImeRadiusRelativeLayout", null))
        assertEquals(keep, decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
            "com.tencent.wetype.plugin.hld.view.ImeRadiusLinearLayout", null, inside = false))
    }
    @Test fun repeatedBindingAndThemeRefreshStayIdempotent() {
        val first = decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
            "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView", "t15_clipboard_list")
        val rebound = decision(PanelLayerIsolationPolicy.PanelKind.Clipboard,
            "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView", "t15_clipboard_list")
        val afterThemeSwitch = decision(PanelLayerIsolationPolicy.PanelKind.Emoji,
            "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView", "emoji_show_container")
        assertEquals(first, rebound)
        assertEquals(PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear, afterThemeSwitch)
    }
}
// Source: PanelExactPathOrderingTest.kt
/**
 * Exact-path ordering contract: the PanelLayerIsolationPolicy.classify() must resolve
 * class name substrings in a deterministic order. If a name matches multiple patterns,
 * the first matching rule wins.
 */
class PanelExactPathOrderingTest {
    @Test fun keyboardTypePrecedesGenericSettingKeyboard() {
        // "settingkeyboard" substring matches KeyboardLayoutSelector, not KeyboardManager
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.settingkeyboard.KeyboardTypeView")
        )
    }
    @Test fun keyboardManagerMatchesExactly() {
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.KeyboardManager,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.KeyboardManagerPanel")
        )
    }
    @Test fun clipboardMatchesCaseInsensitive() {
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.Clipboard,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.CLIPBOARD.MainView")
        )
    }
    @Test fun emojiAndStickerMatchInOrder() {
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.Emoji,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.emoji.EmojiBoard")
        )
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.Emoji,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.sticker.StickerView")
        )
    }
    @Test fun classNameOrderingIsDeterministicAcrossMultipleCalls() {
        val names = listOf(
            "com.tencent.wetype.plugin.hld.clipboard.View",
            "com.tencent.wetype.plugin.hld.emoji.Board",
            "com.tencent.wetype.plugin.hld.translatingwhilewriting.TranslateOverlayView",
            "com.tencent.wetype.plugin.hld.KeyboardManagerPanel",
            "com.tencent.wetype.plugin.hld.settingkeyboard.TypeView",
            "com.unknown.host.SomeView"
        )
        val first = names.map { PanelLayerIsolationPolicy.classify(it) }
        val second = names.map { PanelLayerIsolationPolicy.classify(it) }
        assertEquals(first, second)
    }
    @Test fun nullClassNameFallsBackToUnknown() {
        assertEquals(PanelLayerIsolationPolicy.PanelKind.Unknown, PanelLayerIsolationPolicy.classify(null))
    }
    @Test fun emptyClassNameFallsBackToUnknown() {
        assertEquals(PanelLayerIsolationPolicy.PanelKind.Unknown, PanelLayerIsolationPolicy.classify(""))
    }
    @Test fun translationOverlayDoesNotMatchBasePanelKinds() {
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.TranslationOverlay,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.translatingwhilewriting.TranslatePanel")
        )
    }
}
// Source: PanelFailClosedAmbiguousTest.kt
/**
 * Fail-closed contract: unknown, ambiguous, or unconfirmed panels must be rejected
 * with Scope.None and all mutation flags false. Ambiguity disables only panel features.
 */
class PanelFailClosedAmbiguousTest {
    @Test fun unknownPanelKindWithConfirmedFlagFailsClosed() {
        val decision = PanelIsolationAcceptancePolicy.decision(
            PanelLayerIsolationPolicy.PanelKind.Unknown, panelConfirmed = true
        )
        assertEquals(PanelIsolationAcceptancePolicy.Scope.None, decision.scope)
        assertFalse(decision.mayApplyPanelBackground)
        assertFalse(decision.mayHideUnderlayMainKeyboard)
        assertFalse(decision.mayMutateWindowOrParent)
    }
    @Test fun anyKnownKindWithUnconfirmedFlagFailsClosed() {
        PanelLayerIsolationPolicy.PanelKind.entries.filter { it != PanelLayerIsolationPolicy.PanelKind.Unknown }.forEach { kind ->
            val decision = PanelIsolationAcceptancePolicy.decision(kind, panelConfirmed = false)
            assertEquals(PanelIsolationAcceptancePolicy.Scope.None, decision.scope)
            assertFalse(decision.mayApplyPanelBackground)
            assertFalse(decision.mayHideUnderlayMainKeyboard)
            assertFalse(decision.mayMutateWindowOrParent)
        }
    }
    @Test fun unknownAndUnconfirmedCombinedFailsClosed() {
        val decision = PanelIsolationAcceptancePolicy.decision(
            PanelLayerIsolationPolicy.PanelKind.Unknown, panelConfirmed = false
        )
        assertEquals(PanelIsolationAcceptancePolicy.Scope.None, decision.scope)
        assertFalse(decision.mayApplyPanelBackground)
        assertFalse(decision.mayHideUnderlayMainKeyboard)
        assertFalse(decision.mayMutateWindowOrParent)
    }
    @Test fun unknownPanelCannotMutatePanelRootOrUnderlay() {
        assertFalse(PanelLayerIsolationPolicy.mayMutatePanelRoot(PanelLayerIsolationPolicy.PanelKind.Unknown))
        assertFalse(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.Unknown))
    }
    @Test fun ambiguousClassNameResolvesToUnknown() {
        // A name that doesn't match any known pattern
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.Unknown,
            PanelLayerIsolationPolicy.classify("com.host.random.View")
        )
        // A partially matching name that shouldn't match
        assertEquals(
            PanelLayerIsolationPolicy.PanelKind.Unknown,
            PanelLayerIsolationPolicy.classify("com.host.keyboard.View")
        )
    }
    @Test fun failClosedScopeDoesNotPermitAnyBackgroundOperations() {
        val decision = PanelIsolationAcceptancePolicy.decision(
            PanelLayerIsolationPolicy.PanelKind.Unknown, panelConfirmed = true
        )
        // Even with panelConfirmed=true, Unknown kind must deny all panel operations
        assertFalse(decision.mayApplyPanelBackground)
        assertFalse(decision.mayHideUnderlayMainKeyboard)
        assertFalse(decision.mayMutateWindowOrParent)
        assertEquals(PanelIsolationAcceptancePolicy.Scope.None, decision.scope)
    }
}
// Source: PanelIsolationAcceptancePolicyTest.kt
class PanelIsolationAcceptancePolicyTest {
    @Test fun fullScreenAndContentPanelsOnlyRouteThroughConfirmedRoot() {
        listOf(
            PanelLayerIsolationPolicy.PanelKind.Clipboard,
            PanelLayerIsolationPolicy.PanelKind.Emoji
        ).forEach { kind ->
            val decision = PanelIsolationAcceptancePolicy.decision(kind, panelConfirmed = true)
            assertTrue(decision.mayApplyPanelBackground)
            assertTrue(decision.mayHideUnderlayMainKeyboard)
            assertFalse(decision.mayMutateWindowOrParent)
            assertEquals(PanelIsolationAcceptancePolicy.Scope.ConfirmedActiveRootOnly, decision.scope)
        }
        listOf(
            PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector,
            PanelLayerIsolationPolicy.PanelKind.KeyboardManager
        ).forEach { kind ->
            val decision = PanelIsolationAcceptancePolicy.decision(kind, panelConfirmed = true)
            assertTrue(decision.mayApplyPanelBackground)
            assertFalse(decision.mayHideUnderlayMainKeyboard)
            assertFalse(decision.mayMutateWindowOrParent)
            assertEquals(PanelIsolationAcceptancePolicy.Scope.ConfirmedActiveRootOnly, decision.scope)
        }
    }
    @Test fun unknownOrUnconfirmedPanelFailsClosed() {
        val unknown = PanelIsolationAcceptancePolicy.decision(PanelLayerIsolationPolicy.PanelKind.Unknown, true)
        val unconfirmed = PanelIsolationAcceptancePolicy.decision(PanelLayerIsolationPolicy.PanelKind.Clipboard, false)
        listOf(unknown, unconfirmed).forEach { decision ->
            assertFalse(decision.mayApplyPanelBackground)
            assertFalse(decision.mayHideUnderlayMainKeyboard)
            assertFalse(decision.mayMutateWindowOrParent)
            assertEquals(PanelIsolationAcceptancePolicy.Scope.None, decision.scope)
        }
    }
}

class PanelInstanceHideRuntimeContractTest {
    private val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()

    @Test fun ordinaryPanelHideUsesCoalescedInstanceSyncWithReferenceSettleChecks() {
        val schedule = hooks.substringAfter("private fun schedulePanelUnderlaySync(container: ViewGroup)")
            .substringBefore("private fun syncPanelUnderlay(container: ViewGroup)")
        assertTrue(schedule.contains("syncPanelUnderlay(container)"))
        assertTrue(schedule.contains("48L) { syncPanelUnderlay(container)"))
        assertTrue(schedule.contains("144L) { syncPanelUnderlay(container)"))

        val internalSchedule = hooks.substringAfter("private fun scheduleInternalSettingUnderlaySync(container: ViewGroup)")
            .substringBefore("private fun syncInternalSettingUnderlay(container: ViewGroup)")
        assertTrue(internalSchedule.contains("syncInternalSettingUnderlay(container)"))
        assertTrue(internalSchedule.contains("48L) { syncInternalSettingUnderlay(container)"))
        assertTrue(internalSchedule.contains("144L) { syncInternalSettingUnderlay(container)"))
    }

    @Test fun internalSettingOverlayReconcileUsesSingleImmediatePost() {
        val schedule = hooks.substringAfter("private fun scheduleInternalSettingOverlayReconcile(overlay: View)")
            .substringBefore("private fun reconcileInternalSettingPanelInstance(view: View?)")
        assertTrue(schedule.contains("HookEnvironment.postTracked(overlay, action = reconcile)"))
        assertTrue(schedule.contains("reconcile()"))
        assertFalse(schedule.contains("48L"))
        assertFalse(schedule.contains("144L"))
    }

    @Test fun activePanelRootIsRestoredOnlyFromModuleOwnedOriginals() {
        val hide = hooks.substringAfter("private fun hidePanelUnderlays(container: ViewGroup, visibleRoots: Set<View>)")
            .substringBefore("private fun resolvePanelUnderlays(container: ViewGroup)")
        assertTrue(hide.contains("val rootsToRestore = mutableListOf<Pair<View, Int>>()"))
        assertTrue(hide.contains("originals.remove(root)?.let { original ->"))
        assertTrue(hide.contains("rootsToRestore += root to original"))
        assertTrue(hide.contains("if (!originals.containsKey(underlay))"))
    }
}
// Source: PanelLayerIsolationPolicyTest.kt
class PanelLayerIsolationPolicyTest {
    @Test fun knownPanelsMayHideOnlyConfirmedUnderlay() {
        assertEquals(PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.settingkeyboard.KeyboardTypeView"))
        assertEquals(PanelLayerIsolationPolicy.PanelKind.KeyboardManager,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.KeyboardManagerPanel"))
        assertFalse(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector))
        assertFalse(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.KeyboardManager))
        assertTrue(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.Clipboard))
        assertTrue(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.Emoji))
    }
    @Test fun translationOverlayIsTrackedButNeverMutatedAsBasePanel() {
        assertEquals(PanelLayerIsolationPolicy.PanelKind.TranslationOverlay,
            PanelLayerIsolationPolicy.classify("com.tencent.wetype.plugin.hld.translatingwhilewriting.TranslateOverlayView"))
        assertFalse(PanelLayerIsolationPolicy.mayMutatePanelRoot(PanelLayerIsolationPolicy.PanelKind.TranslationOverlay))
        assertFalse(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.TranslationOverlay))
    }
    @Test fun unknownPanelFailsClosed() {
        assertEquals(PanelLayerIsolationPolicy.PanelKind.Unknown, PanelLayerIsolationPolicy.classify("host.UnknownView"))
        assertFalse(PanelLayerIsolationPolicy.mayMutatePanelRoot(PanelLayerIsolationPolicy.PanelKind.Unknown))
        assertFalse(PanelLayerIsolationPolicy.mayMutateUnderlay(PanelLayerIsolationPolicy.PanelKind.Unknown))
    }
}
// Source: PanelOwnerCorrectiveContractTest.kt
class PanelOwnerCorrectiveContractTest {
    private val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private fun block(start: String, end: String) = source.substring(source.indexOf(start), source.indexOf(end, source.indexOf(start)))
    @Test fun ordinaryPanelsUseInstanceScopedLifecycleAndVisibleRootOwnership() {
        assertTrue(source.contains("private fun hookPanelInstanceLifecycle()"))
        assertTrue(source.contains("hookPanelInstanceLifecycle()"))
        assertTrue(source.contains("panelRootsByContainer"))
        assertTrue(source.contains("panelContainerByRoot"))
        assertTrue(source.contains("panelAttachListeners"))
        assertTrue(source.contains("panelLayoutRegistrations"))
        assertTrue(source.contains("ensurePanelAttachListener(panelRoot)"))
        assertTrue(source.contains("ensurePanelLayoutRegistration(container)"))
        assertTrue(source.contains("panelUnderlaysByContainer"))
        assertTrue(source.contains("panelUnderlayStructureTokens"))
        assertTrue(source.contains("resolvePanelUnderlays(container)"))
        assertTrue(source.contains("root.isAttachedToWindow && root.isShown"))
        assertFalse(source.contains("private fun hookViewGroupAddView"))
        assertFalse(source.contains("private fun hookPanelVisibilityChanges"))
        assertFalse(source.contains("private fun handlePanelViewAdded"))
        assertFalse(source.contains("private fun handlePanelVisibilityChanged"))
        val panelSchedule = block("private fun schedulePanelUnderlaySync", "private fun syncPanelUnderlay")
        val settingSchedule = block(
            "private fun scheduleInternalSettingUnderlaySync",
            "private fun syncInternalSettingUnderlay"
        )
        assertFalse(panelSchedule.contains("postDelayed"))
        assertFalse(settingSchedule.contains("postDelayed"))
        assertTrue(panelSchedule.contains("HookEnvironment.postTracked(container, 48L)"))
        assertTrue(panelSchedule.contains("HookEnvironment.postTracked(container, 144L)"))
        assertTrue(settingSchedule.contains("HookEnvironment.postTracked(container, 48L)"))
        assertTrue(settingSchedule.contains("HookEnvironment.postTracked(container, 144L)"))
    }
    @Test fun lifecycleBoundaryRestoresOnlyOwnedPanelState() {
        val inactive = block("private fun onWindowInactive", "private fun resolveCornerRadii")
        assertTrue(inactive.contains("panelWindowVisible = false"))
        assertTrue(inactive.contains("restoreAllPanelInstanceUnderlays(clearTrackedOverlays = true)"))
        assertTrue(source.contains("private fun restoreAllPanelInstanceUnderlays(clearTrackedOverlays: Boolean)"))
        val restore = block("private fun restorePanelUnderlay", "private fun isTrackedKeyboardRoot")
        assertTrue(restore.contains("isOverlayManagedVisibility(view)"))
        assertTrue(restore.contains("setOverlayManagedVisibility(view, original)"))
        val settingRestore = block("private fun restoreInternalSettingUnderlay", "private fun containsDescendantClass")
        assertTrue(settingRestore.contains("isOverlayManagedVisibility(view)"))
        assertTrue(settingRestore.contains("setOverlayManagedVisibility(view, original)"))
    }
    @Test fun internalSettingsUnderlaySupportsModernWrappersWithoutHidingOverlayBranches() {
        val resolver = block(
            "private fun resolveInternalSettingUnderlays",
            "private fun restoreInternalSettingUnderlay"
        )
        assertTrue(resolver.contains("internalSettingContainerStructureToken(container)"))
        assertTrue(resolver.contains("collectInternalSettingUnderlayRoots"))
        assertTrue(resolver.contains("containsInternalSettingOverlay(root)"))
        assertTrue(resolver.contains("WETYPE_SETTINGS_KEYBOARD_CLASS"))
        assertTrue(resolver.contains("WETYPE_SETTING_RECYCLER_VIEW"))
        assertFalse(resolver.contains("child is LinearLayout"))
    }
    @Test fun transparentPanelBackgroundDoesNotUseGlobalViewBackgroundSetters() {
        val windowBlur = block("fun hookWindowBlur", "fun onAppearanceRuntimeDisabled")
        assertTrue(windowBlur.contains("hookPanelInstanceLifecycle()"))
        assertFalse(windowBlur.contains("hookPanelSurfaceBackgroundSetters()"))
        assertFalse(source.contains("private fun hookPanelSurfaceBackgroundSetters()"))
        assertFalse(source.contains("private fun clearPanelSurfaceDrawableBackground"))
        assertFalse(source.contains("private fun clearPanelSurfaceColorBackground"))
    }
    @Test fun transparentPanelBackgroundClearsInsideConfirmedPanelInstances() {
        val reconcile = block("private fun reconcilePanelInstance", "private fun registerPanelRoot")
        val sync = block("private fun syncPanelUnderlay", "private fun hidePanelUnderlays")
        val clear = block("private fun clearActivePanelBackgroundSurfaces", "private fun isTransparentBackground")
        assertTrue(reconcile.contains("clearActivePanelBackgroundSurfaces(panelRoot)"))
        assertTrue(sync.contains("visibleRoots.forEach(::clearActivePanelBackgroundSurfaces)"))
        assertTrue(clear.contains("PanelLayerIsolationPolicy.classify(panelRoot.javaClass.name)"))
        assertTrue(clear.contains("PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision"))
        assertTrue(clear.contains("insideActivePanel = true"))
        assertTrue(clear.contains("view.setBackgroundColor(Color.TRANSPARENT)"))
        assertTrue(clear.contains("view.background = null"))
    }
    @Test fun floatPanelUsesInstanceScopedLifecycleReconciliation() {
        assertTrue(source.contains("floatPopupObservedView"))
        assertTrue(source.contains("floatPopupGlobalLayoutListener"))
        assertTrue(source.contains("floatPopupPreDrawListener"))
        assertTrue(source.contains("floatPopupAttachListener"))
        assertTrue(source.contains("floatPopupReconcilePending"))
        assertTrue(source.contains("private fun registerFloatPopupInstanceListeners"))
        assertTrue(source.contains("private fun unregisterFloatPopupInstanceListeners"))

        val apply = block("private fun applyFloatKeyboardBlur", "private fun createFloatOverlayView")
        assertTrue(apply.contains("registerFloatPopupInstanceListeners(state, decorGroup)"))
        assertTrue(apply.contains("state.floatPopupReconcilePending = true"))
        assertFalse(apply.contains("scheduleFloatKeyboardBackgroundRefresh("))
        assertFalse(source.contains("private fun hookViewGroupAddView"))
        assertFalse(source.contains("private fun hookPanelVisibilityChanges"))
        assertFalse(source.contains("handleFloatPopupViewAdded"))
        assertFalse(source.contains("prepareFloatPopupViewBeforeAdded"))

        val listeners = block("private fun registerFloatPopupInstanceListeners", "private fun unregisterFloatPopupInstanceListeners")
        assertTrue(listeners.contains("decor.viewTreeObserver"))
        assertTrue(listeners.contains("addOnGlobalLayoutListener"))
        assertTrue(listeners.contains("addOnPreDrawListener"))
        assertTrue(listeners.contains("decor.addOnAttachStateChangeListener"))
        assertTrue(listeners.contains("clearFloatKeyboardReferenceTree(currentDecor, state)"))
        assertTrue(listeners.contains("updateFloatOverlayLayout(state.floatPopupCarrier, height)"))

        val remove = block("private fun removeFloatKeyboardCarrier", "private fun registerFloatPopupInstanceListeners")
        assertTrue(remove.contains("unregisterFloatPopupInstanceListeners(state)"))
        assertTrue(remove.contains("restoreFloatKeyboardBackgrounds(state)"))
    }
    @Test fun floatKeyboardBackgroundClearingIsScopedToBackgroundSurfaces() {
        val clear = block("private fun clearFloatKeyboardReferenceTreeInternal", "private fun logFloatPopupOpaqueSnapshot")
        assertTrue(clear.contains("mayClearFloatKeyboardBackgroundView(view, state)"))
        assertTrue(clear.contains("if (!hadSavedValue) state.floatPopupClearedBackgrounds[view] = view.background"))
        assertTrue(clear.contains("view.setBackgroundColor(Color.TRANSPARENT)"))
        assertTrue(clear.contains("view is ImageView && view.scaleType == ImageView.ScaleType.FIT_XY"))
        assertTrue(clear.contains("view.setImageDrawable(null)"))
        assertFalse("do not clear every hld leaf view during float keyboard transitions", clear.contains("className.startsWith(\"com.tencent.wetype.plugin.hld.\") ||"))

        val gate = block("private fun mayClearFloatKeyboardBackgroundView", "private fun restoreFloatKeyboardBackgrounds")
        assertTrue(gate.contains("isFloatOverlayView(view)"))
        assertTrue(gate.contains("isImagePreviewProtectedTree(view)"))
        assertTrue(gate.contains("className.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX)"))
        assertTrue(gate.contains("className.startsWith(WETYPE_FLOATVIEW_PACKAGE_PREFIX)"))
        assertTrue(gate.contains("isLargeFloatNativeSurface(view, state)"))
        assertTrue(gate.contains("view is ViewGroup"))
        assertTrue(gate.contains("view.background != null"))
    }
    @Test fun panelBackgroundSettersAreNotInstalledForOrdinaryPanels() {
        assertFalse(source.contains("isInsideVisibleRegisteredPanel(view)"))
        assertFalse(source.contains("PanelBackgroundLease"))
        assertFalse(source.contains("panelSurfaceBackgrounds"))
        assertFalse(source.contains("setOnTouchListener"))
    }
}
// Source: PanelOwnershipContractTest.kt
/**
 * Focused contract tests for panel ownership: each known panel kind must be routed
 * through exactly one acceptance scope, and unknown kinds must be rejected.
 */
class PanelOwnershipContractTest {
    @Test fun clipboardPanelsAreOwnedByConfirmedActiveRoot() {
        val decision = PanelIsolationAcceptancePolicy.decision(
            PanelLayerIsolationPolicy.PanelKind.Clipboard, panelConfirmed = true
        )
        assertEquals(PanelIsolationAcceptancePolicy.Scope.ConfirmedActiveRootOnly, decision.scope)
        assertTrue(decision.mayApplyPanelBackground)
        assertTrue(decision.mayHideUnderlayMainKeyboard)
        assertFalse(decision.mayMutateWindowOrParent)
    }
    @Test fun emojiPanelsAreOwnedByConfirmedActiveRoot() {
        val decision = PanelIsolationAcceptancePolicy.decision(
            PanelLayerIsolationPolicy.PanelKind.Emoji, panelConfirmed = true
        )
        assertEquals(PanelIsolationAcceptancePolicy.Scope.ConfirmedActiveRootOnly, decision.scope)
        assertTrue(decision.mayApplyPanelBackground)
        assertTrue(decision.mayHideUnderlayMainKeyboard)
    }
    @Test fun keyboardLayoutSelectorPanelsAreOwnedByConfirmedActiveRoot() {
        val decision = PanelIsolationAcceptancePolicy.decision(
            PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector, panelConfirmed = true
        )
        assertEquals(PanelIsolationAcceptancePolicy.Scope.ConfirmedActiveRootOnly, decision.scope)
        assertTrue(decision.mayApplyPanelBackground)
        assertFalse(decision.mayHideUnderlayMainKeyboard)
    }
    @Test fun keyboardManagerPanelsAreOwnedByConfirmedActiveRoot() {
        val decision = PanelIsolationAcceptancePolicy.decision(
            PanelLayerIsolationPolicy.PanelKind.KeyboardManager, panelConfirmed = true
        )
        assertEquals(PanelIsolationAcceptancePolicy.Scope.ConfirmedActiveRootOnly, decision.scope)
        assertTrue(decision.mayApplyPanelBackground)
        assertFalse(decision.mayHideUnderlayMainKeyboard)
    }
    @Test fun allKnownPanelKindsHaveSameOwnershipScope() {
        val confirmedKinds = listOf(
            PanelLayerIsolationPolicy.PanelKind.Clipboard,
            PanelLayerIsolationPolicy.PanelKind.Emoji,
            PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector,
            PanelLayerIsolationPolicy.PanelKind.KeyboardManager
        )
        val scopes = confirmedKinds.map {
            PanelIsolationAcceptancePolicy.decision(it, panelConfirmed = true).scope
        }.toSet()
        assertEquals(1, scopes.size)
        assertEquals(PanelIsolationAcceptancePolicy.Scope.ConfirmedActiveRootOnly, scopes.single())
    }
    @Test fun noPanelKindMayMutateWindowOrParent() {
        PanelLayerIsolationPolicy.PanelKind.entries.forEach { kind ->
            val decision = PanelIsolationAcceptancePolicy.decision(kind, panelConfirmed = true)
            assertFalse(
                "Kind $kind should not allow window/parent mutation",
                decision.mayMutateWindowOrParent
            )
        }
    }
}
// Source: PanelVisibilityLeasePolicyTest.kt
class PanelVisibilityLeasePolicyTest {
    private val a = mapOf("underlay" to PanelVisibilityLeasePolicy.OriginalState(0, .7f, "bg-a"))
    private val b = mapOf("toolbar" to PanelVisibilityLeasePolicy.OriginalState(4, .4f, "bg-b"))
    @Test fun openAndCloseRestoresExactOriginals() {
        val lease = PanelVisibilityLeasePolicy.activate(null, 1L, "A", a)
        assertEquals(a, PanelVisibilityLeasePolicy.release(lease))
        assertEquals(0, lease.originals.getValue("underlay").visibility)
        assertEquals(.7f, lease.originals.getValue("underlay").alpha)
    }
    @Test fun switchingGenerationsMakesOldCallbacksStale() {
        val first = PanelVisibilityLeasePolicy.activate(null, 1L, "A", a)
        val second = PanelVisibilityLeasePolicy.activate(first, 2L, "B", b)
        assertFalse(PanelVisibilityLeasePolicy.acceptsCallback(second, 1L))
        assertTrue(PanelVisibilityLeasePolicy.acceptsCallback(second, 2L))
        assertEquals(b, PanelVisibilityLeasePolicy.release(second))
    }
    @Test fun unknownPanelLeaseTouchesNothingAndTeardownCanReleaseAll() {
        val unknown = PanelVisibilityLeasePolicy.unknownPanelLease(3L, "unknown")
        assertTrue(PanelVisibilityLeasePolicy.release(unknown).isEmpty())
    }
}

/**
 * Hook deduplication contract: PanelVisibilityLeasePolicy ensures that stale
 * generation callbacks are rejected and that lease switching invalidates old leases.
 * The runtime WeTypeAppearanceHooks uses identity-bound tracking (isCurrentActivePanel)
 * rather than generation counters, so the lease policy is a pure logic verification.
 */
class HookDeduplicationContractTest {
    @Test fun staleGenerationCallbackIsRejected() {
        val first = PanelVisibilityLeasePolicy.activate(null, 1L, "panel-A", emptyMap())
        val second = PanelVisibilityLeasePolicy.activate(first, 2L, "panel-B", emptyMap())
        assertFalse(PanelVisibilityLeasePolicy.acceptsCallback(second, 1L))
        assertTrue(PanelVisibilityLeasePolicy.acceptsCallback(second, 2L))
    }
    @Test fun releasingOldLeaseReturnsEmptyAfterSwitch() {
        val originals = mapOf("view1" to PanelVisibilityLeasePolicy.OriginalState(0, 0.5f, "bg"))
        val first = PanelVisibilityLeasePolicy.activate(null, 1L, "A", originals)
        val second = PanelVisibilityLeasePolicy.activate(first, 2L, "B", emptyMap())
        // Releasing the second lease returns its own originals (empty), not the first's
        assertEquals(emptyMap<String, PanelVisibilityLeasePolicy.OriginalState>(),
            PanelVisibilityLeasePolicy.release(second))
        // The first lease's originals are still accessible
        assertEquals(originals, PanelVisibilityLeasePolicy.release(first))
    }
    @Test fun unknownPanelLeaseIsStaleImmediately() {
        val unknown = PanelVisibilityLeasePolicy.unknownPanelLease(5L, "unknown-panel")
        assertTrue(PanelVisibilityLeasePolicy.release(unknown).isEmpty())
        assertEquals("unknown-panel", unknown.panelId)
        assertEquals(5L, unknown.generation)
    }
    @Test fun sameGenerationCallbackIsAccepted() {
        val lease = PanelVisibilityLeasePolicy.activate(null, 42L, "panel", emptyMap())
        assertTrue(PanelVisibilityLeasePolicy.acceptsCallback(lease, 42L))
    }
    @Test fun nullLeaseRejectsAnyCallback() {
        assertFalse(PanelVisibilityLeasePolicy.acceptsCallback(null, 1L))
    }
    @Test fun multipleGenerationsOnlyAcceptLatest() {
        var lease: PanelVisibilityLeasePolicy.Lease? = null
        for (gen in 1L..10L) {
            lease = PanelVisibilityLeasePolicy.activate(lease, gen, "panel-$gen", emptyMap())
        }
        // Only the latest generation is accepted
        assertTrue(PanelVisibilityLeasePolicy.acceptsCallback(lease, 10L))
        assertFalse(PanelVisibilityLeasePolicy.acceptsCallback(lease, 9L))
        assertFalse(PanelVisibilityLeasePolicy.acceptsCallback(lease, 1L))
    }
}

// Source: SettingKeyboardOpaqueBackgroundContractTest.kt
class SettingKeyboardOpaqueBackgroundContractTest {
    private val windowHooks = File(
        "src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt"
    ).readText()
    private val resourceHooks = File(
        "src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt"
    ).readText()

    @Test fun settingKeyboardOpaqueBackgroundHasDedicatedLeasePath() {
        assertTrue(windowHooks.contains("WETYPE_SETTING_PANEL_SURFACE_BACKGROUND_CLASSES"))
        assertTrue(windowHooks.contains("stabilizeSettingKeyboardOpaqueBackground(view"))
        assertTrue(windowHooks.contains("clearSettingPanelBackgroundWithLease(view)"))
        assertTrue(windowHooks.contains("private fun isSettingKeyboardOpaqueBackgroundView("))
    }

    @Test fun settingKeyboardOpaqueBackgroundHooksSetterAfterCallbacks() {
        assertTrue(resourceHooks.contains("hookSettingKeyboardOpaqueBackground()"))
        assertTrue(resourceHooks.contains("WeTypeAppearanceHooks.stabilizeSettingKeyboardOpaqueBackground(view, \"setBackground\")"))
        assertTrue(resourceHooks.contains("WeTypeAppearanceHooks.stabilizeSettingKeyboardOpaqueBackground(view, \"setBackgroundDrawable\")"))
        assertTrue(resourceHooks.contains("WeTypeAppearanceHooks.stabilizeSettingKeyboardOpaqueBackground(view, \"setBackgroundColor\")"))
    }
}
