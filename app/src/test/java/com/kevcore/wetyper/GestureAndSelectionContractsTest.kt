package com.kevcore.wetyper

import android.content.res.Configuration
import java.io.File
import org.junit.Assert.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: HapticFeedbackPolicyTest.kt
class HapticFeedbackPolicyTest {
    @Test fun keyboardKeyAreasCoverOrdinaryFunctionSpaceDeleteAndSend() {
        assertEquals(HapticFeedbackPolicy.KeyArea.Ordinary, HapticFeedbackPolicy.classifyKeyboardKey("S2_key_a")?.area)
        assertEquals(HapticFeedbackPolicy.KeyArea.Ordinary, HapticFeedbackPolicy.classifyKeyboardKey("S4_key_5")?.area)
        assertEquals(HapticFeedbackPolicy.KeyArea.Function, HapticFeedbackPolicy.classifyKeyboardKey("S2_key_shift")?.area)
        assertEquals(HapticFeedbackPolicy.KeyArea.Function, HapticFeedbackPolicy.classifyKeyboardKey("symbol_switch")?.area)
        assertEquals(HapticFeedbackPolicy.KeyArea.Space, HapticFeedbackPolicy.classifyKeyboardKey("space")?.area)
        assertEquals(HapticFeedbackPolicy.KeyArea.Delete, HapticFeedbackPolicy.classifyKeyboardKey("backspace_delete")?.area)
        assertEquals(HapticFeedbackPolicy.KeyArea.Send, HapticFeedbackPolicy.classifyKeyboardKey("send_enter")?.area)
        assertNull(HapticFeedbackPolicy.classifyKeyboardKey(""))
    }
    @Test fun clickSurfacesCoverCandidateExpandedCandidateAndToolbarButRejectKeyboardDuplicates() {
        val candidate = HapticFeedbackPolicy.classifyClickView(
            "com.tencent.wetype.plugin.hld.candidate.selfdraw.selfview.d",
            listOf("com.tencent.wetype.plugin.hld.candidate.ImeCandidateView")
        )
        assertEquals(HapticFeedbackPolicy.Surface.Candidate, candidate?.surface)
        assertEquals(HapticFeedbackPolicy.KeyArea.Candidate, candidate?.area)
        val expanded = HapticFeedbackPolicy.classifyClickView(
            "android.widget.TextView",
            listOf("com.tencent.wetype.plugin.hld.alternative.g", "com.tencent.wetype.plugin.hld.keyboard.S6AlternativeWordsKeyboard")
        )
        assertEquals(HapticFeedbackPolicy.Surface.ExpandedCandidate, expanded?.surface)
        assertEquals(HapticFeedbackPolicy.KeyArea.ExpandedCandidate, expanded?.area)
        val toolbar = HapticFeedbackPolicy.classifyClickView(
            "com.tencent.wetype.plugin.hld.toolbar.ImeToolbarItemView",
            emptyList()
        )
        assertEquals(HapticFeedbackPolicy.Surface.Toolbar, toolbar?.surface)
        assertEquals(HapticFeedbackPolicy.KeyArea.Toolbar, toolbar?.area)
        assertNull(HapticFeedbackPolicy.classifyClickView(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
            emptyList()
        ))
    }
    @Test fun clickDedupSuppressesOnlySameBurstAndSurvivesClockRollback() {
        assertFalse(HapticFeedbackPolicy.shouldEmitClick(1_050, 1_000))
        assertTrue(HapticFeedbackPolicy.shouldEmitClick(1_072, 1_000))
        assertTrue(HapticFeedbackPolicy.shouldEmitClick(999, 1_000))
        assertTrue(HapticFeedbackPolicy.shouldEmitClick(1_000, 0))
    }
    @Test fun hapticSlotsMapCandidateAndExpandedClicksToFunctionCurveWithoutTouchingToolbarSlot() {
        val normal = HapticFeedbackPolicy.classifyKeyboardKey("S2_key_a")!!
        val space = HapticFeedbackPolicy.classifyKeyboardKey("space")!!
        val delete = HapticFeedbackPolicy.classifyKeyboardKey("delete")!!
        val candidate = HapticFeedbackPolicy.classifyClickView(
            "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
            emptyList()
        )!!
        val expanded = HapticFeedbackPolicy.classifyClickView(
            "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordsPanel",
            emptyList()
        )!!
        val toolbar = HapticFeedbackPolicy.classifyClickView(
            "com.tencent.wetype.plugin.hld.toolbar.Item",
            emptyList()
        )!!
        assertEquals(HapticFeedbackSlot.NORMAL, HapticFeedbackSlot.classifyTarget(normal))
        assertEquals(HapticFeedbackSlot.SPACE, HapticFeedbackSlot.classifyTarget(space))
        assertEquals(HapticFeedbackSlot.DELETE, HapticFeedbackSlot.classifyTarget(delete))
        assertEquals(HapticFeedbackSlot.CANDIDATE, HapticFeedbackSlot.classifyTarget(candidate))
        assertEquals(HapticFeedbackSlot.CANDIDATE, HapticFeedbackSlot.classifyTarget(expanded))
        assertEquals(HapticFeedbackSlot.CANDIDATE, HapticFeedbackSlot.classifyTarget(toolbar))
    }
    @Test fun feedbackRuntimeCachesParentClassWalksAndDetectsFloatingKeysDirectly() {
        val runtime = File("src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt").readText()
        assertTrue(runtime.contains("viewAncestorClassCache"))
        assertTrue(runtime.contains("AncestorClassSnapshot"))
        assertTrue(runtime.contains("FloatingKeySnapshot"))
        assertTrue(runtime.contains("floating = isFloatingKeyboardView(view)"))
        assertFalse(runtime.contains("surface == HapticFeedbackPolicy.Surface.FloatingKeyboard"))
    }
}

// Source: OppoBottomBarPolicyTest.kt
class OppoBottomBarPolicyTest {
    @Test fun deviceBrandAndModelNeverEnableWithoutSupportedSystemEvidence() {
        listOf("OPPO", "One Plus", "ONEPLUS", "一加", "realme", "Real-Me", "真我").forEach { brand ->
            assertFalse(brand, OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(
                productBrand = brand,
                buildBrand = brand,
                manufacturer = brand
            )))
        }
        assertFalse(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(
            productBrand = "realme",
            manufacturer = "realme Mobile Telecommunications (Shenzhen) Co., Ltd."
        )))
    }
    @Test fun detectsExplicitColorOsAndOplusPropertiesWithoutFuzzyDisplayFalsePositives() {
        assertTrue(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(oppoRom = "V15.0")))
        assertTrue(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(oplusRom = "V15.0.0")))
        assertTrue(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(realmeUi = "6.0")))
        assertTrue(OppoBottomBarPolicy.isUniversalFamily(OppoBottomBarPolicy.DeviceSignals(harmonyVersion = "HarmonyOS 5.0")))
        assertTrue(OppoBottomBarPolicy.isUniversalFamily(OppoBottomBarPolicy.DeviceSignals(magicVersion = "MagicOS 9.0")))
        assertTrue(OppoBottomBarPolicy.isUniversalFamily(OppoBottomBarPolicy.DeviceSignals(emuiVersion = "EmotionUI_14.0")))
        assertFalse(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(oppoRom = "unknown")))
        assertFalse(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(oplusRom = "null")))
        assertTrue(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(display = "CPH2609_15.0.0 ColorOS15")))
        assertTrue(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(display = "RMX3999 realme UI 6.0")))
        assertTrue(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(display = "OPLUS_14.0")))
        assertTrue(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(
            productBrand = "unknown", manufacturer = "unknown", fingerprint = "oplus/ossi/ossi:15/OPLUS_15.0"
        )))
        assertFalse(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(display = "mycoloroshelper")))
        assertFalse(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(
            productBrand = "Xiaomi", buildBrand = "Redmi", manufacturer = "Xiaomi", display = "HyperOS 3"
        )))
    }
    @Test fun oppoFamilyBrandDoesNotEnableKnownNonColorOsRom() {
        listOf("HyperOS 3", "MIUI 15", "lineageos 23", "crDroid 12").forEach { foreignRom ->
            assertFalse(foreignRom, OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(
                productBrand = "OnePlus",
                manufacturer = "OnePlus",
                display = foreignRom
            )))
        }
        assertFalse(OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.DeviceSignals(
            productBrand = "OPPO",
            manufacturer = "Google"
        )))
    }
    @Test fun firstInitializationPersistsOneDecisionAndNeverOverwritesExistingChoice() {
        val firstTarget = OppoBottomBarPolicy.initializationDecision(null, false, true, false)
        assertEquals(true, firstTarget.enabledToPersist)
        assertTrue(firstTarget.markInitialized)
        assertFalse(firstTarget.disableMiui)
        val firstNonTarget = OppoBottomBarPolicy.initializationDecision(null, false, false, false)
        assertEquals(false, firstNonTarget.enabledToPersist)
        assertTrue(firstNonTarget.markInitialized)
        listOf(true, false).forEach { existing ->
            val legacyChoice = OppoBottomBarPolicy.initializationDecision(existing, false, true, false)
            assertEquals(null, legacyChoice.enabledToPersist)
            assertTrue(legacyChoice.markInitialized)
        }
        val afterExplicitOff = OppoBottomBarPolicy.initializationDecision(false, true, true, false)
        assertEquals(null, afterExplicitOff.enabledToPersist)
        assertFalse(afterExplicitOff.markInitialized)
        assertFalse(afterExplicitOff.disableMiui)
    }
    @Test fun automaticEnableDisablesMiuiButExistingChoiceNeverMutatesMiui() {
        val automatic = OppoBottomBarPolicy.initializationDecision(null, false, true, true)
        assertEquals(true, automatic.enabledToPersist)
        assertTrue(automatic.disableMiui)
        val existingTrue = OppoBottomBarPolicy.initializationDecision(true, false, true, true)
        assertEquals(null, existingTrue.enabledToPersist)
        assertFalse(existingTrue.disableMiui)
    }
    @Test fun independentGateIsDefaultOffAndRejectsMiuiConflict() {
        assertFalse(OppoBottomBarPolicy.shouldInstall(true, false, false, true))
        assertFalse(OppoBottomBarPolicy.shouldInstall(true, true, true, true))
        assertFalse(OppoBottomBarPolicy.shouldInstall(false, true, false, true))
        assertFalse(OppoBottomBarPolicy.shouldInstall(true, true, false, false))
        assertTrue(OppoBottomBarPolicy.shouldInstall(true, true, false, true))
    }
    @Test fun targetIdsAreWhitelistOnlyAndMappedToReferenceIcons() {
        assertEquals(OppoBottomBarPolicy.IconRole.BACK, OppoBottomBarPolicy.iconRoleForViewId(16909191))
        assertEquals(OppoBottomBarPolicy.IconRole.RECENT_APPS, OppoBottomBarPolicy.iconRoleForViewId(16909197))
        assertEquals(null, OppoBottomBarPolicy.iconRoleForViewId(16909192))
        assertEquals(null, OppoBottomBarPolicy.iconRoleForViewId(16909198))
    }
    @Test fun iconTintFollowsUiModeOnly() {
        assertEquals(
            OppoBottomBarPolicy.DARK_MODE_ICON_TINT,
            OppoBottomBarPolicy.iconTintForUiMode(Configuration.UI_MODE_NIGHT_YES)
        )
        assertEquals(
            OppoBottomBarPolicy.LIGHT_MODE_ICON_TINT,
            OppoBottomBarPolicy.iconTintForUiMode(Configuration.UI_MODE_NIGHT_NO)
        )
    }
    @Test fun moduleVectorResourcesExistWithReferenceNames() {
        val back = File("src/main/res/drawable/back.xml").readText()
        val recentApps = File("src/main/res/drawable/recent_apps.xml").readText()
        assertTrue(back.contains("android:viewportWidth=\"1024\""))
        assertTrue(back.contains("android:height=\"48dp\""))
        assertTrue(recentApps.contains("android:viewportWidth=\"1024\""))
        assertTrue(recentApps.contains("android:height=\"48dp\""))
    }
    @Test fun runtimeSeparatesTransparentNavigationAndFunctionalIconHooks() {
        val source = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        val transparentBlock = source.substringAfter("private fun installUniversalTransparentNavigationBarHookIfEnabled").substringBefore("private fun installUniversalFunctionalBottomBarIconHookIfEnabled", "")
        val iconBlock = source.substringAfter("private fun installUniversalFunctionalBottomBarIconHookIfEnabled").substringBefore("private fun throttledSystemBottomIconLogger", "")
        assertTrue(source.contains("installUniversalTransparentNavigationBarHookIfEnabled()"))
        assertTrue(source.contains("installUniversalFunctionalBottomBarIconHookIfEnabled()"))
        assertTrue(transparentBlock.contains("universalBottom:PhoneWindow#setNavigationBarColor"))
        assertTrue(transparentBlock.contains("param.args[0] = Color.TRANSPARENT"))
        assertTrue(transparentBlock.contains("APPEARANCE_LIGHT_NAVIGATION_BARS"))
        assertTrue(iconBlock.contains("universalBottom:functionIcons"))
        assertTrue(iconBlock.contains("ViewGroup"))
        assertTrue(iconBlock.contains("addView"))
        assertTrue(iconBlock.contains("HookEnvironment.postTracked"))
        assertTrue(iconBlock.contains("onStartInputView"))
        assertTrue(iconBlock.contains("setVisibility"))
        assertTrue(iconBlock.contains("view.foreground = icon"))
        assertTrue(iconBlock.contains("view.background?.alpha = 0"))
        assertTrue(iconBlock.contains("android.widget.ImageView") && iconBlock.contains("drawable?.alpha = 0"))
        assertTrue(iconBlock.contains("SystemBottomBarIconPolicy.isReplacementActive(preset)"))
        assertTrue(iconBlock.contains("SystemBottomBarIconPolicy.PRESET_CUSTOM"))
        assertTrue(iconBlock.contains("SystemBottomBarIconPolicy.isCustomAvailable("))
        assertTrue(iconBlock.contains("ModernActionSettings.bottomBarIconPreset()"))
        assertTrue(iconBlock.contains("ModernActionSettings.bottomBarCustomBackIconPath()"))
        assertTrue(iconBlock.contains("ModernActionSettings.bottomBarCustomRecentIconPath()"))
        assertTrue(iconBlock.contains("R.drawable.back"))
        assertTrue(iconBlock.contains("R.drawable.recent_apps"))
        assertTrue(iconBlock.contains("R.drawable.ic_bottom_bar_ios_back"))
        assertTrue(iconBlock.contains("R.drawable.ic_bottom_bar_ios_recent_apps"))
        assertTrue(iconBlock.contains("Drawable.createFromPath(config.path)"))
        assertTrue(iconBlock.contains("SYSTEM_BOTTOM_BAR_ICON_TAG_KEY"))
        assertTrue(iconBlock.contains("SystemBottomBarRenderContext.fromSettings()"))
        assertTrue(iconBlock.contains("sampledViewBackgroundColor(it, renderContext)"))
        assertTrue(iconBlock.contains("drawableColorCache = WeakHashMap()"))
        assertTrue(iconBlock.contains("viewContentColorCache = WeakHashMap()"))
        val scanBlock = source.substringAfter("private fun scanSystemBottomBarIcons").substringBefore("private fun isSystemBottomBarIconReplacementEnabled", "")
        assertFalse(scanBlock.contains("OppoBottomBarPolicy.currentDeviceSignals()"))
        assertFalse(iconBlock.contains("INPUT_METHOD_BOTTOM_MANAGER"))
        assertFalse(iconBlock.contains("InputMethodBottomManager"))
        assertFalse(iconBlock.contains("ORIENTATION_LANDSCAPE"))
        assertFalse(iconBlock.contains("ORIENTATION_PORTRAIT"))
    }
    @Test fun bottomBarSwitchesAreOwnedByTheModernRuntimeOnly() {
        val legacyDelegate = File("src/main/java/com/kmodules/wxswipe/PersonalizationDelegate.java")
        val modern = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        assertFalse(legacyDelegate.exists())
        assertTrue(modern.contains("OppoBottomBarPolicy.shouldInstall("))
        assertTrue(modern.contains("MiuiBottomBarPolicy.shouldInstall("))
    }
}

// Source: SelectionGesturePolicyTest.kt
class SelectionGesturePolicyTest {
    @Test fun collapsedVirtualAnchorFirstMoveCreatesNonEmptyExtent() {
        val start = SelectionGesturePolicy.begin(5, 10, 2, 2)!!
        assertTrue(start.collapsed)
        assertEquals(12, start.anchor)
        assertEquals(12, start.extent)
        val right = SelectionGesturePolicy.step(start, 1)
        assertEquals(12, right.anchor)
        assertEquals(13, right.extent)
        assertTrue(right.hasSelection)
    }
    @Test fun anchorImmutableAcrossReverseAndBounds() {
        val start = SelectionGesturePolicy.begin(5, 10, 2, 2)!!
        val right = SelectionGesturePolicy.step(start, 1)
        val crossed = SelectionGesturePolicy.step(right, -2)
        assertEquals(12, crossed.anchor)
        assertEquals(11, crossed.extent)
        assertEquals(10, SelectionGesturePolicy.step(crossed, -99).extent)
        assertEquals(15, SelectionGesturePolicy.step(crossed, 99).extent)
    }
    @Test fun multipleStepsAndNoMoveLeaveCursor() {
        var state = SelectionGesturePolicy.begin(4, 0, 1, 1)!!
        state = SelectionGesturePolicy.step(state, 1)
        state = SelectionGesturePolicy.step(state, 1)
        assertEquals(1, state.anchor)
        assertEquals(3, state.extent)
        assertEquals(state, SelectionGesturePolicy.step(state, 0))
    }
    @Test fun invalidSelectionCannotArm() {
        assertNull(SelectionGesturePolicy.begin(1, 0, -1, 0))
        assertNull(SelectionGesturePolicy.begin(1, 0, 0, -1))
        assertNull(SelectionGesturePolicy.begin(1, -1, 0, 0))
    }
    @Test fun armVirtualAnchorThenDragPastSlopWithoutPriorNonEmptySelection() {
        val pending = SelectionGesturePolicy.onDown(0f, 0f, 8f)
        assertEquals(SelectionGesturePolicy.Phase.PressPendingSelection, pending.phase)
        val armed = SelectionGesturePolicy.armVirtualAnchor(pending, anchorCaptured = true)
        assertEquals(SelectionGesturePolicy.Phase.ArmedWithVirtualAnchor, armed.phase)
        assertTrue(armed.selectionConfirmed)
        val still = SelectionGesturePolicy.onMove(armed, true, 2f)
        assertFalse(still.consumeMove)
        assertTrue(still.passThroughToHost)
        val drag = SelectionGesturePolicy.onMove(armed, true, 20f)
        assertTrue(drag.consumeMove)
        assertTrue(drag.allowDrag)
        assertEquals(SelectionGesturePolicy.Phase.DragSelecting, drag.next.phase)
    }
    @Test fun uncapturedAnchorFailsClosed() {
        val pending = SelectionGesturePolicy.onDown(1f, 1f, 8f)
        val move = SelectionGesturePolicy.onMove(pending, selectionConfirmed = false, distanceFromDownPx = 40f)
        assertFalse(move.consumeMove)
        assertTrue(move.passThroughToHost)
        val notArmed = SelectionGesturePolicy.armVirtualAnchor(pending, anchorCaptured = false)
        assertEquals(SelectionGesturePolicy.Phase.PressPendingSelection, notArmed.phase)
    }
    @Test fun upFromArmedCollapsedDoesNotClaimExclusiveSelection() {
        val pending = SelectionGesturePolicy.onDown(0f, 0f, 8f)
        val armed = SelectionGesturePolicy.armVirtualAnchor(pending, true)
        val finished = SelectionGesturePolicy.onUp(armed)
        assertEquals(SelectionGesturePolicy.Phase.Finished, finished.phase)
        assertFalse(finished.exclusiveAfterEstablish)
    }
    @Test fun upAfterDragPreservesExclusive() {
        val pending = SelectionGesturePolicy.onDown(0f, 0f, 8f)
        val armed = SelectionGesturePolicy.armVirtualAnchor(pending, true)
        val drag = SelectionGesturePolicy.onMove(armed, true, 30f).next
        val established = SelectionGesturePolicy.markSelectionEstablished(drag, true)
        val finished = SelectionGesturePolicy.onUp(established)
        assertEquals(SelectionGesturePolicy.Phase.Finished, finished.phase)
        assertTrue(finished.exclusiveAfterEstablish)
    }
    @Test fun cancelResetsFlags() {
        val pending = SelectionGesturePolicy.onDown(0f, 0f, 8f)
        val drag = SelectionGesturePolicy.onMove(
            SelectionGesturePolicy.armVirtualAnchor(pending, true),
            true,
            40f
        ).next
        val cancelled = SelectionGesturePolicy.onCancel(drag)
        assertEquals(SelectionGesturePolicy.Phase.Cancelled, cancelled.phase)
        assertFalse(cancelled.exclusiveAfterEstablish)
        assertFalse(cancelled.selectionConfirmed)
        assertFalse(SelectionGesturePolicy.cancel(SelectionGesturePolicy.begin(2, 0, 0, 0))!!.active)
    }
    @Test fun rivalArbitrationBlocksSpaceAndLongPress() {
        assertEquals(
            SelectionGesturePolicy.Phase.Cancelled,
            SelectionGesturePolicy.onDown(0f, 0f, 8f, SelectionGesturePolicy.RivalClaim.SpaceCursorSlide).phase
        )
        assertEquals(
            SelectionGesturePolicy.Phase.Cancelled,
            SelectionGesturePolicy.onDown(0f, 0f, 8f, SelectionGesturePolicy.RivalClaim.LongPressSymbolPopup).phase
        )
        assertEquals(
            SelectionGesturePolicy.Phase.PressPendingSelection,
            SelectionGesturePolicy.onDown(0f, 0f, 8f, SelectionGesturePolicy.RivalClaim.OrdinaryUpDownSwipe).phase
        )
    }
}

// Source: TabletNumericGapArtifactRegressionContractTest.kt
/** Regression contract: do not inject a numeric-only pill or content-bound the window carrier. */
class TabletNumericGapArtifactRegressionContractTest {
    private val sourceRoot = File("src/main/java")
    private val main = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val windowHooks = File(
        "src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt"
    ).readText()
    private val source = sourceRoot.walkTopDown()
        .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
        .joinToString("\n") { it.readText() }
    @Test fun noTabletNumericGapRailHookIsInstalledOrRetained() {
        assertFalse(main.contains("ModernTabletNumericBottomRailHooks"))
        assertFalse(File("src/main/java/com/kevcore/wetyper/ModernTabletNumericBottomRailHooks.kt").exists())
        assertFalse(File("src/main/java/com/kevcore/wetyper/TabletNumericBottomRailPolicy.kt").exists())
    }
    @Test fun moduleDoesNotInjectAViewOrTranslucentBlackCapsuleIntoTheNumericGap() {
        assertFalse(source.contains("TabletNumericBottomRail"))
        assertFalse(source.contains("s4_symbol_key_container") && source.contains("0x66000000"))
        assertFalse(source.contains("s4_symbol_key_container") && source.contains("drawRoundRect"))
    }
    @Test fun legitimateSymbolAndReturnKeySurfacesAreNotMutatedByGapCleanup() {
        // The removed implementation never leases/tints either neighbor; this must stay true.
        assertFalse(source.contains("SYMBOL_RAIL_ID"))
        assertFalse(source.contains("BACK_KEY_ID"))
        assertFalse(source.contains("s4_symbol_key_container") && source.contains("setBackgroundColor"))
        assertFalse(source.contains("s4_symbol_key_container") && source.contains("background ="))
    }
    @Test fun noLifecycleOrRebindPathCanRecreateTheArtifact() {
        assertFalse(source.contains("setOf(\"f0\", \"i0\", \"a3\")"))
        assertFalse(source.contains("tablet landscape numeric bottom capsule"))
        assertTrue(main.contains("ModernVoiceUiHooks.install(classLoader)"))
        assertTrue(main.contains("ModernKeyLabelHooks.install()"))
    }
    @Test fun wholeWindowCarrierKeepsHostOwnedFullWidthAndDecorBottomGeometry() {
        assertFalse(windowHooks.contains("BackgroundCarrierGeometryPolicy"))
        assertFalse(File("src/main/java/com/kevcore/wetyper/BackgroundCarrierGeometryPolicy.kt").exists())
        assertFalse(windowHooks.contains("snapshot.backgroundBounds()"))
        assertFalse(windowHooks.contains("layoutParams.width = bounds.width"))
        assertFalse(windowHooks.contains("layoutParams.height = bounds.height"))
        assertTrue(windowHooks.contains("layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT"))
        assertTrue(windowHooks.contains("val backgroundBottom = decorHeight"))
        assertTrue(windowHooks.contains("val backgroundHeight = (backgroundBottom - backgroundTop)"))
        assertTrue(windowHooks.contains("layoutParams.leftMargin = 0"))
        assertTrue(windowHooks.contains("decorGroup.addView(\n            carrier,\n            0,"))
    }
    @Test fun miuiBottomCompatibilityKeepsHostInsetPaddingAndBoundedReconcileOwner() {
        assertTrue(main.contains("hookMiuiBottomInsetCompatibility(bottomManagerClass)"))
        assertTrue(main.contains("registerMiuiBottomFrame(fullscreenArea, inputFrame, rootView, bottomArea)"))
        assertTrue(main.contains("rootView.rootWindowInsets"))
        assertTrue(main.contains("WindowInsets.Type.navigationBars()"))
        assertTrue(main.contains("contentView.setPadding("))
        assertTrue(main.contains("expandFullscreenArea(fullscreenArea, navigationInset)"))
        assertTrue(main.contains("restoreMiuiBottomFrame(inputFrame, fullscreenArea)"))
        assertTrue(main.contains("reconcileMiuiBottomFrame(inputFrame)"))
        assertTrue(main.contains("postDelayed({ reconcileMiuiBottomFrame(inputFrame) }, 100L)"))
        assertTrue(main.contains("private fun canAdjustMiuiContentInset("))
        assertTrue(main.contains("coerceIn(2, 16)"))
        assertFalse(main.contains("contentView.bottom == inputFrame.height"))
    }
    @Test fun currentFrameApplyAndBoundedDelayedReconcileDoNotDropKnownGoodCarrier() {
        assertTrue(windowHooks.contains("applyWindowBlurWhenReady(inputMethodService, token, 0)"))
        assertTrue(windowHooks.contains("WETYPE_BACKGROUND_SETTLE_RETRY = 3"))
        assertTrue(windowHooks.contains("WETYPE_BACKGROUND_RETRY_DELAY_MS = 48L"))
        assertTrue(windowHooks.contains("scheduleBackgroundSettle(inputMethodService, token, WETYPE_BACKGROUND_SETTLE_RETRY)"))
        assertTrue(windowHooks.contains("keepBackgroundCarrierDuringTransientLayout(latestState)"))
        assertTrue(windowHooks.contains("latestState.blurApplyToken != token"))
    }
}

// Source: TextSelectionSafetyPolicyTest.kt
class TextSelectionSafetyPolicyTest {
    @Test fun rejectsEmptyNullMinusOneCollapsedAndReversed() {
        assertNull(TextSelectionSafetyPolicy.validSelection(null, 0, 0, 1))
        assertNull(TextSelectionSafetyPolicy.validSelection("", 0, 0, 0))
        assertNull(TextSelectionSafetyPolicy.validSelection("abc", 0, -1, -1))
        assertNull(TextSelectionSafetyPolicy.validSelection("abc", 0, -1, 2))
        assertNull(TextSelectionSafetyPolicy.validSelection("abc", 0, 1, 1))
        assertNull(TextSelectionSafetyPolicy.validSelection("abc", 0, 2, 1))
        assertNull(TextSelectionSafetyPolicy.validSelection("abc", 0, 0, 4))
        assertEquals("-1", TextSelectionSafetyPolicy.validSelection("-1", 0, 0, 2)!!.text)
        assertFalse(TextSelectionSafetyPolicy.isSafeClipboardPayload(null))
        assertFalse(TextSelectionSafetyPolicy.isSafeClipboardPayload(""))
        assertTrue(TextSelectionSafetyPolicy.isSafeClipboardPayload("-1"))
    }
    @Test fun acceptsValidUnicodeRanges() {
        val text = "A😀中"
        val selected = TextSelectionSafetyPolicy.validSelection(text, 0, 0, 3)
        assertNotNull(selected)
        assertEquals(0, selected!!.start)
        assertEquals(3, selected.end)
        assertEquals("A😀", selected.text)
        assertTrue(TextSelectionSafetyPolicy.hasNonEmptyText(text))
        assertTrue(TextSelectionSafetyPolicy.isSafeClipboardPayload(selected.text))
    }
}
