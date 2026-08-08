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
    @Test fun referenceTriggersMatchOldDebugPackage() {
        val triggers = block("private val WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES", "private val WETYPE_PANEL_OVERLAY_CLASSES")
        listOf("WETYPE_CLIPBOARD_PANEL_CLASS", "ImeEmojiShowBoardView", "WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS",
            "S34ClipboardBombKeyboard", "S11EmojiKeyboard", "S10SettingCustomToolbarView",
            "S10SettingKeyboardTypeView")
            .forEach { assertTrue(triggers.contains(it)) }
        assertTrue(source.contains("WETYPE_CLIPBOARD_PANEL_CLASS =\n    \"com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard\""))
        assertTrue(source.contains("WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS =\n    \"com.tencent.wetype.plugin.hld.keyboard.S29ClipboardCleanRecordKeyboard\""))
        assertFalse(triggers.contains("S33ImagePreviewKeyboard"))
        assertFalse(triggers.contains(".contains("))
    }
    @Test fun exactReferenceUnderlaysUseWholeViewCompareAndSetAlphaLeases() {
        val apply = block("private fun hidePanelBackgroundViews", "private fun collectReferencePanelAlphaTargets(root: View)")
        assertTrue(apply.contains("triggerClassName !in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES"))
        assertTrue(apply.contains("collectReferencePanelAlphaTargets(root)"))
        assertTrue(apply.contains("PanelAlphaLease(view.alpha, 0f)"))
        assertTrue(apply.contains("view.alpha = lease.appliedAlpha"))
        val restore = block("private fun restoreReferenceUnderlayAlphaLeases", "private fun restoreReferenceAlphaLeases")
        assertTrue(restore.contains("view.alpha == lease.appliedAlpha"))
        assertTrue(restore.contains("view.alpha = lease.originalAlpha"))
    }
    @Test fun settingContentAndKeyboardTypeSelectionUseSiblingOnlyAlphaLeases() {
        assertFalse(source.contains("settingPanelAlphaLeases"))
        assertFalse(source.contains("hideNonActiveSettingPanelTrees"))
        assertFalse(source.contains("leaseSettingPanelAlpha"))
        val added = block("private fun handlePanelViewAdded", "private fun handlePanelVisibilityChanged")
        assertTrue(added.contains("className in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES"))
        assertTrue(added.contains("takeoverReferencePanelOverlay(view, \"added\")"))
        assertTrue(added.contains("hidePanelBackgroundViewsNowAndLater(view)"))
        val visible = block("private fun handlePanelVisibilityChanged", "private fun handlePanelVisibilityHidden")
        assertTrue(visible.contains("takeoverReferencePanelOverlay(view, \"visible\")"))
        assertTrue(visible.contains("hidePanelBackgroundViewsNowAndLater(view)"))
        assertTrue(visible.contains("className in WETYPE_REFERENCE_PANEL_ALPHA_TARGET_CLASSES"))
        assertTrue(visible.contains("restorePanelBackgroundViews(view)"))
        val collect = block("private fun collectReferencePanelAlphaTargets(view: View", "private fun restoreActivePanelContentTree")
        assertTrue(collect.contains("activePanelClassName in WETYPE_SETTING_PANEL_CLASSES"))
        assertTrue(collect.contains("className in WETYPE_CANDIDATE_VIEW_CLASSES"))
        assertTrue(collect.contains("if (!skipForSettingPanel)"))
    }
    @Test fun clipboardAndEmojiChromeNeverLeaseReferenceUnderlays() {
        assertFalse(source.contains("shouldLeaseReferenceUnderlays"))
        val hide = block("private fun hidePanelBackgroundViews", "private fun collectReferencePanelAlphaTargets(root: View)")
        assertTrue(hide.contains("triggerClassName !in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES"))
        assertTrue(hide.contains("collectReferencePanelAlphaTargets(root)"))
        assertFalse(source.contains("WETYPE_PANEL_BACKGROUND_CLASSES"))
        val transientCarrier = block(
            "private fun keepBackgroundCarrierDuringTransientLayout",
            "private fun removeBackgroundCarrier"
        )
        assertTrue(transientCarrier.contains("carrier.visibility = View.VISIBLE"))
        assertTrue(transientCarrier.contains("carrier.visibility = View.INVISIBLE"))
    }
    @Test fun s29MayHideOnlySameRootS15AndRestoresExactOwnedAlpha() {
        val triggers = block("private val WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES", "private val WETYPE_PANEL_OVERLAY_CLASSES")
        assertTrue(triggers.contains("WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS"))
        assertFalse(source.contains("hideClipboardContentBelowClearPanel"))
        assertFalse(source.contains("clipboardOverlayAlphaLeases"))
        val restore = block("private fun restoreReferenceUnderlayAlphaLeases", "private fun restoreReferenceAlphaLeases")
        assertTrue(restore.contains("view.alpha == lease.appliedAlpha"))
        assertTrue(restore.contains("view.alpha = lease.originalAlpha"))
    }
    @Test fun lifecycleAndOrdinaryKeyboardReleaseOnlyOwnedLeases() {
        val start = block("private fun onWindowStage", "private fun scheduleWindowBlur")
        assertTrue(start.contains("onStartInputView"))
        val inactive = block("private fun onWindowInactive", "private fun resolveCornerRadii")
        assertTrue(inactive.contains("if (panelHideActive)"))
        assertTrue(inactive.contains("restorePanelBackgroundViews(resolveRootView(inputMethodService) ?: panelRootView)"))
        val added = block("private fun handlePanelViewAdded", "private fun handlePanelVisibilityChanged")
        assertTrue(added.contains("scheduleKeyboardReturnRestore(view, \"keyboardAdded\")"))
        assertTrue(added.contains("hidePanelBackgroundViewsNowAndLater(view)"))
        val visible = block("private fun handlePanelVisibilityChanged", "private fun handlePanelVisibilityHidden")
        assertTrue(visible.contains("takeoverReferencePanelOverlay(view, \"visible\")"))
        assertTrue(visible.contains("hidePanelBackgroundViewsNowAndLater(view)"))
        val settle = block("private fun hidePanelBackgroundViewsNowAndLater", "private fun collectReferencePanelAlphaTargets(root: View)")
        assertTrue(source.contains("WETYPE_PANEL_HIDE_SETTLE_DELAYS_MS = longArrayOf(16L, 48L, 112L, 220L)"))
        assertTrue(settle.contains("source.post { hideIfCurrent(source) }"))
        assertTrue(settle.contains("source.postDelayed({ hideIfCurrent(source) }, delay)"))
        val hidden = block("private fun handlePanelVisibilityHidden", "private fun scheduleKeyboardReturnRestore")
        assertTrue(hidden.contains("activePanelViewReference?.get() !== view"))
        assertTrue(hidden.contains("view.post { restorePanelBackgroundViews(view) }"))
        assertTrue(source.contains("onWindowStage(inputMethodService, \"onStartInputView\")"))
        listOf("onWindowHidden", "hideWindow", "onDestroy")
            .forEach { assertTrue(source.contains("reason = \"$it\"")) }
    }
    @Test fun clipboardAndEmojiColorBackgroundWritesAreClearedInsideExactChromeRoot() {
        val color = block("private fun clearPanelSurfaceColorBackground", "private fun hookViewGroupAddView")
        assertTrue(color.contains("isPanelSurfaceBackgroundView(view, view.javaClass.name)"))
        assertTrue(color.contains("param.args[0] = Color.TRANSPARENT"))
        assertTrue(color.contains("view.post { applyPanelBackgroundLease(view) }"))
        val windowBlur = block("fun hookWindowBlur", "fun onAppearanceRuntimeDisabled")
        assertTrue(windowBlur.contains("hookPanelSurfaceBackgroundSetters()"))
        assertTrue(windowBlur.contains("hookViewGroupAddView()"))
        assertTrue(windowBlur.indexOf("hookPanelSurfaceBackgroundSetters()") < windowBlur.indexOf("hookPanelVisibilityChanges()"))
        assertTrue(windowBlur.indexOf("hookViewGroupAddView()") < windowBlur.indexOf("hookPanelVisibilityChanges()"))
        val owner = block("private fun isPanelSurfaceBackgroundView", "private fun isEmojiPanelActive")
        assertTrue(owner.contains("className in WETYPE_PANEL_OVERLAY_CLASSES"))
        assertTrue(owner.contains("className in WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES"))
        assertTrue(owner.contains("PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision"))
        assertFalse(owner.contains("com.tencent.wetype.plugin.hld.view.ImeRadius"))
        assertFalse(owner.contains("className.startsWith(\"com.tencent.wetype.plugin.hld.emoji.\")"))
        assertFalse(owner.contains("className.startsWith(\"com.tencent.wetype.plugin.hld.sticker.\")"))
        assertFalse(owner.contains("className.contains(\".emoji.\")"))
        assertFalse(owner.contains("activePanelClassName in WETYPE_EXACT_CHROME_PANEL_ROOTS"))
    }
    @Test fun floatPanelBackgroundRefreshIsDedupedAndSettledOnce() {
        assertTrue(source.contains("WETYPE_FLOAT_REFRESH_DEDUP_MS = 96L"))
        assertTrue(source.contains("WETYPE_FLOAT_REFRESH_SETTLE_DELAY_MS = 64L"))
        assertTrue(source.contains("WETYPE_FLOAT_REFRESH_INITIAL_DELAYS_MS = longArrayOf(0L, 48L, 112L, 220L, 360L)"))
        assertTrue(source.contains("WETYPE_FLOAT_REFRESH_REATTACH_DELAYS_MS = longArrayOf(0L, 16L, 48L, 112L, 220L, 360L)"))
        assertTrue(source.contains("WETYPE_FLOAT_REFRESH_ADD_VIEW_DELAYS_MS = longArrayOf(0L, 16L, 48L, 112L, 220L)"))
        assertTrue(source.contains("WETYPE_FLOAT_REFRESH_VISIBILITY_DELAYS_MS = longArrayOf(0L, 16L, 48L, 112L, 220L)"))
        assertTrue(source.contains("floatPopupLastRefreshUptimeMs"))
        assertTrue(source.contains("floatPopupLastRefreshReason"))
        assertTrue(source.contains("longArrayOf(32L, 96L)"))
        assertFalse(source.contains("longArrayOf(16L, 64L, 160L)"))
        assertFalse(source.contains("longArrayOf(0L, 80L, 220L)"))

        val refresh = block("private fun scheduleFloatKeyboardBackgroundRefresh", "private fun clearFloatKeyboardReferenceTree")
        assertTrue(refresh.contains("SystemClock.uptimeMillis()"))
        assertTrue(refresh.contains("quickRepeat"))
        assertTrue(refresh.contains("val mustRefresh = reason == \"addView\" || reason == \"setter\" || reason == \"visibility\""))
        assertTrue(refresh.contains("!mustRefresh"))
        assertTrue(refresh.contains("ensureFloatPopupWindowTransparent(state)"))
        assertTrue(refresh.contains("if (!isViewInside(content, decor)) clearFloatKeyboardReferenceTree(content, state)"))
        assertTrue(refresh.contains("state.floatPopupLastRefreshReason == reason"))
        assertTrue(refresh.contains("\"initial\" -> WETYPE_FLOAT_REFRESH_INITIAL_DELAYS_MS"))
        assertTrue(refresh.contains("\"addView\" -> WETYPE_FLOAT_REFRESH_ADD_VIEW_DELAYS_MS"))
        assertTrue(refresh.contains("\"visibility\", \"setter\" -> WETYPE_FLOAT_REFRESH_VISIBILITY_DELAYS_MS"))
        assertTrue(refresh.contains("else -> WETYPE_FLOAT_REFRESH_REATTACH_DELAYS_MS"))
    }
    @Test fun floatKeyboardClearsNewlyAddedDragBackgroundViews() {
        val addView = block("private fun hookViewGroupAddView", "private fun hookPanelVisibilityChanges")
        assertTrue(addView.contains("handleFloatPopupViewAdded(parent, view)"))

        val handler = block("private fun handleFloatPopupViewAdded", "private fun findActiveFloatStateForView")
        assertTrue(handler.contains("isActiveFloatPopupView(parent, candidate)"))
        assertTrue(handler.contains("isActiveFloatPopupView(child, candidate)"))
        assertTrue(handler.contains("clearFloatKeyboardReferenceTree(parent, state)"))
        assertTrue(handler.contains("clearFloatKeyboardReferenceTree(child, state)"))
        assertTrue(handler.contains("scheduleFloatKeyboardBackgroundRefresh("))
        assertTrue(addView.contains("prepareFloatPopupViewBeforeAdded(parent, view)"))
        val visibility = block("private fun hookPanelVisibilityChanges", "private fun handlePanelViewAdded")
        assertTrue(visibility.contains("refreshFloatPopupViewVisibility(view)"))

        val finder = block("private fun findActiveFloatStateForView", "private fun clearPanelSurfaceDrawableBackground")
        assertTrue(finder.contains("private fun isActiveFloatPopupView"))
        assertTrue(finder.contains("state.floatPopupClearedBackgrounds.containsKey(view)"))
        assertTrue(finder.contains("state.floatPopupDecor === view"))
        assertTrue(finder.contains("state.floatPopupContent === view"))
        assertTrue(finder.contains("isInsideActiveFloatPopupTree(view, state)"))
        assertTrue(finder.contains("sharesActiveFloatPopupWindow(view, state)"))
        assertTrue(finder.contains("sharesActiveFloatPopupWindow(parent, state)"))
        assertTrue(finder.contains("view.windowToken != null && view.windowToken === decor.windowToken"))
        assertTrue(finder.contains("viewRoot === decor.rootView"))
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
    @Test fun unknownsFailClosedAndNoRecursiveAlphaOrBroadGone() {
        val clear = block("private fun clearPanelSurfaceBackgrounds", "private fun exactChromePanelRoot")
        assertFalse(clear.contains("alpha ="))
        assertFalse(clear.contains("visibility ="))
        val content = block("private fun restoreActivePanelContentTree", "private fun findTranslatingCandidateTopView")
        assertFalse(content.contains("alpha ="))
        assertFalse(content.contains("getChildAt"))
        assertFalse(source.contains("hideModulePanelForToolbarEdit"))
        assertFalse(source.contains("restoreCustomToolbarIfVisible"))
        assertFalse(source.contains("leaseSettingPanelAlpha(view, 0f)"))
        assertTrue(source.contains("clearPanelSurfaceBackgrounds"))
        assertFalse(source.contains("setOnTouchListener"))
        assertTrue(source.contains("PanelTransition: "))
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
        "src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeAppearanceHooks.kt"
    ).readText()
    private val resourceHooks = File(
        "src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt"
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
