package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: DownLabelOwnershipPolicyTest.kt
class DownLabelOwnershipPolicyTest {
    @Test fun apkVerifiedS1KeysUsePerKeyFloatDrawerOwner() {
        (1..9).forEach { number ->
            val keyId = "S1_key_$number"
            assertEquals(DownLabelOwnershipPolicy.KeyRole.S1T9FloatKey, DownLabelOwnershipPolicy.keyRole(keyId))
            assertEquals(DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.verifiedSource(keyId))
            assertTrue(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, keyId))
            assertFalse(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.KeyboardRootFallbackLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, keyId))
            assertFalse(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.T9KeyboardRootLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, keyId))
        }
    }
    @Test fun unknownOrHostOwnedSecondaryTextFailsClosed() {
        assertFalse(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.Unknown, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, "future_key"))
        assertFalse(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.KeyboardRootLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, "S1_key_2"))
        assertFalse(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.Unknown, "S1_key_2"))
        assertFalse(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.Present, "S1_key_2"))
        assertFalse(DownLabelOwnershipPolicy.shouldOverlay(false, DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, "S1_key_2"))
    }
    @Test fun qwertyAndStrokeRetainTheirVerifiedOwners() {
        assertEquals(DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.verifiedSource("S2_key_q"))
        assertEquals(DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.verifiedSource("S9_key_q"))
        assertEquals(DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas, DownLabelOwnershipPolicy.verifiedSource("S17_key_a"))
        assertEquals(DownLabelOwnershipPolicy.RenderSource.StrokeRootLocalCanvas, DownLabelOwnershipPolicy.verifiedSource("S7_key_1"))
        assertFalse(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.KeyboardRootFallbackLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, "S9_key_q"))
        assertTrue(DownLabelOwnershipPolicy.shouldOverlay(true, DownLabelOwnershipPolicy.RenderSource.StrokeRootLocalCanvas, DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent, "S7_key_1"))
    }
    @Test fun ownershipPolicyDoesNotClaimOrSkipRepeatedHostDrawerPasses() {
        val policy = File("src/main/java/com/kevcore/wetyper/DownLabelOwnershipPolicy.kt").readText()
        assertFalse(policy.contains("fun claim("))
        assertFalse(policy.contains("fun frameKey("))
        assertFalse(policy.contains("MutableSet<String>"))
    }
    @Test fun perKeyDownLabelsUseStableNativeSingleKeyDrawersOnly() {
        assertTrue(DownLabelOwnershipPolicy.isStablePerKeyDrawer("c"))
        assertTrue(DownLabelOwnershipPolicy.isStablePerKeyDrawer("d"))
        assertTrue(DownLabelOwnershipPolicy.isStablePerKeyDrawer("b"))
        assertTrue(DownLabelOwnershipPolicy.isStablePerKeyDrawer("l"))
        assertFalse(DownLabelOwnershipPolicy.isStablePerKeyDrawer("j"))
        val labels = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
        assertTrue(labels.contains("installButtonDrawerHook()"))
        assertTrue(labels.contains("val drawerCount = installDrawerHooks()"))
        assertTrue(labels.contains("val buttonDrawerCount = if (drawerCount > 0) 0 else installButtonDrawerHook()"))
        assertTrue(labels.contains("DownLabelOwnershipPolicy.stablePerKeyDrawerSimpleNames.forEach"))
        assertFalse(labels.contains("for (simpleName in 'b'..'l')"))
        assertFalse(labels.contains("shouldKeepStableRect"))
        assertTrue(labels.contains("if (rawRect != null)"))
        assertTrue(labels.indexOf("if (rawRect != null)") < labels.indexOf("if (cached != null && cached.signature == signature)"))
    }
}
// Source: EmojiKeyIdentityPolicyTest.kt
class EmojiKeyIdentityPolicyTest {
    @Test fun emojiIdentityWinsOverSharedNumericTextFields() {
        assertTrue(EmojiKeyIdentityPolicy.isEmoji("ime_click_emoji", "num", "KeyboardButton"))
        assertFalse(EmojiKeyIdentityPolicy.isNumberSwitch("ime_click_emoji", "num", "KeyboardButton"))
        assertEquals("😀", EmojiKeyIdentityPolicy.preserveEmojiLabel("ime_click_emoji", "num", "KeyboardButton", "😀"))
    }
    @Test fun confirmedNumberSwitchStillUsesNumberIdentity() {
        assertTrue(EmojiKeyIdentityPolicy.isNumberSwitch("ime_key_number_switch", "num", "QwertyKeyboard"))
        assertFalse(EmojiKeyIdentityPolicy.isEmoji("ime_key_number_switch", "num", "QwertyKeyboard"))
    }
    @Test fun resourceHookGuardsEmojiBeforeNumericDrawerReplacement() {
        val source = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        assertTrue(source.contains("EmojiKeyIdentityPolicy.isEmoji(resourceName, id, button.javaClass.name)"))
        assertTrue(source.contains("NumberSwitchIdentityPolicy.isReliableNumberSwitch("))
        val emojiGuard = source.indexOf("EmojiKeyIdentityPolicy.isEmoji(resourceName, id, button.javaClass.name)")
        val numericClassification = source.indexOf("NumberSwitchIdentityPolicy.isReliableNumberSwitch(", emojiGuard)
        assertTrue(emojiGuard >= 0 && numericClassification > emojiGuard)
        assertTrue(source.contains("if (!isReliableNumberSwitch(button) || !ModernVoiceUiHooks.isVoiceUiVisible()) return"))
        assertTrue(source.contains("suppressSelfDrawPaintsForNumberSwitch(button)"))
        assertTrue(source.contains("restorePaintAlphaStates(alphaStates)"))
        assertTrue(source.contains("paint.typeface = currentFontTypeface()"))
        assertTrue(source.contains("if (enableNumberSwitchJsonPatch) {\n                hookNumberSwitchKeyJsonResource()"))
        assertTrue(source.contains("FontLayoutCoveragePolicy.numberSwitchJsonAssetPrefixes"))
        assertTrue(source.contains("FontLayoutCoveragePolicy.selfDrawTextDrawerSimpleNames"))
        val coverage = File("src/main/java/com/kevcore/wetyper/FontLayoutCoveragePolicy.kt").readText()
        assertTrue(coverage.contains("jsonAssetPrefixes = setOf(\"s12\", \"s13\", \"s5\")"))
        assertTrue(source.contains("NUMBER_SWITCH_IMAGE_78"))
        assertTrue(source.contains("NUMBER_SWITCH_IMAGE_68"))
        assertTrue(source.contains("\\\"floatType\\\",\\\"floatType\\\",\\\"floatType\\\""))
    }
    @Test fun upwardSymbolGestureCannotArmDownMoveSelect() {
        val source = File("src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt").readText()
        assertTrue(source.contains("val verticalDistance = deltaY"))
        assertTrue(source.contains("if (deltaY <= 0f || deltaY > state.keyHeight * 4f) return false"))
        assertFalse(source.contains("val verticalDistance = if (moveSelectBinding) abs(deltaY) else deltaY"))
    }
}
// Source: NumberSwitchIdentityPolicyTest.kt
class NumberSwitchIdentityPolicyTest {
    @Test fun reliableNumberSwitchRequiresStrictResourceKeyboardAndKeyIdentity() {
        assertTrue(NumberSwitchIdentityPolicy.isReliableNumberSwitch(
            "ime_key_number_switch",
            "com.tencent.wetype.plugin.hld.keyboard.MainKeyboard",
            "num"
        ))
        assertTrue(NumberSwitchIdentityPolicy.isReliableNumberSwitch(
            null,
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
            "num",
            15
        ))
        assertFalse(NumberSwitchIdentityPolicy.isReliableNumberSwitch("ime_click_emoji", "com.tencent.wetype.keyboard.Keyboard", "num"))
        assertFalse(NumberSwitchIdentityPolicy.isReliableNumberSwitch("ime_key_number_switch", "com.tencent.wetype.plugin.hld.emoji.S11Keyboard", "num"))
        assertFalse(NumberSwitchIdentityPolicy.isReliableNumberSwitch("shared_xml_drawer", "com.tencent.wetype.keyboard.Keyboard", "num"))
        assertFalse(NumberSwitchIdentityPolicy.isReliableNumberSwitch(null, "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard", "num", 22))
        assertFalse(NumberSwitchIdentityPolicy.isReliableNumberSwitch(null, "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard", "num", null))
        assertFalse(NumberSwitchIdentityPolicy.isReliableNumberSwitch(null, null, null))
    }
}
// Source: PunctuationLanguageIdentityTest.kt
class PunctuationLanguageIdentityTest {
    @Test
    fun sameReusedKeyNamespaceIsSeparatedByCurrentKeyboardLanguageIdentity() {
        assertTrue(PunctuationLanguagePolicy.isConfirmedChineseKeyboardIdentity(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard"
        ))
        assertTrue(PunctuationLanguagePolicy.isConfirmedChineseKeyboardIdentity(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S9DoublePinQwertyKeyboard"
        ))
        assertFalse(PunctuationLanguagePolicy.isConfirmedChineseKeyboardIdentity(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard"
        ))
        assertFalse(PunctuationLanguagePolicy.isConfirmedChineseKeyboardIdentity(null))
    }
    @Test
    fun consecutiveChineseEnglishChineseSwitchesAreReevaluatedWithoutCachedLanguage() {
        val sequence = listOf(
            "S2ChineseQwertyKeyboard",
            "S3EnglishQwertyKeyboard",
            "S2ChineseQwertyKeyboard"
        ).map(PunctuationLanguagePolicy::isConfirmedChineseKeyboardIdentity)
        assertTrue(sequence[0])
        assertFalse(sequence[1])
        assertTrue(sequence[2])
    }
}
// Source: QwertyUpSymbolScopePolicyTest.kt
class QwertyUpSymbolScopePolicyTest {
    @Test fun qwertyMainLettersAreAllowedOnlyWithQwertyLayoutEvidence() {
        val allowed = QwertyUpSymbolScopePolicy.decide("S2_key_q", "S2ChineseQwertyKeyboard", "test")
        assertTrue(allowed.allowed)
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Qwerty, allowed.layout)
        assertEquals("allowed-qwerty-main-letter", allowed.reason)
        assertTrue(QwertyUpSymbolScopePolicy.decide("S9_key_q", "S9DoublePinQwertyKeyboard", "test").allowed)
        assertTrue(QwertyUpSymbolScopePolicy.decide("S17_key_a", "S17WuBiQwertyKeyboard", "test").allowed)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", "S4NumberKeyboard", "test").allowed)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", "HoverSymbolFloatView", "test").allowed)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", "S7StrokeT9Keyboard", "test").allowed)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", "S1ChineseT9Keyboard", "test").allowed)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", null, "test").allowed)
    }
    @Test fun qwertyNamespaceFallbackIsLimitedToKeyboardBindingSources() {
        val buttonSet = QwertyUpSymbolScopePolicy.decide("S2_key_q", null, "ime-button-set")
        assertTrue(buttonSet.allowed)
        assertEquals(QwertyUpSymbolScopePolicy.Layout.Qwerty, buttonSet.layout)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", null, "hover-holder").allowed)
        assertFalse(QwertyUpSymbolScopePolicy.decide("S2_key_q", null, "floating-draw").allowed)
    }
    @Test fun scopedBubbleTextChecksScopeBeforeExplicitTextCanApply() {
        val actionSettings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
        val scopedBubble = actionSettings.substring(
            actionSettings.indexOf("fun upBubbleTextInScope"),
            actionSettings.indexOf("/** Text shown by the host's upper hint/preview.")
        )
        assertTrue(scopedBubble.indexOf("QwertyUpSymbolScopePolicy.decide") < scopedBubble.indexOf("upText(scopedKeyId)"))
        assertTrue(scopedBubble.contains("if (!decision.allowed)"))
        assertFalse(scopedBubble.contains("return upText(keyId) ?: qwertyUpSymbolInScope"))
    }
    @Test fun nonLettersAndNonQwertyNamespacesAreRejected() {
        listOf("S1_key_1", "S4_key_1", "S7_key_symbol", "space", "dot", "S2_key_comma", "S2_key_1").forEach { keyId ->
            val decision = QwertyUpSymbolScopePolicy.decide(keyId, "S2ChineseQwertyKeyboard", "test")
            assertFalse("$keyId must not receive qwerty custom symbol", decision.allowed)
        }
    }
    @Test fun qwertyRuntimeFallbacksReadSharedSymbolDefaults() {
        val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        assertTrue(actionConfig.contains("S9_key_"))
        assertTrue(actionConfig.contains("S17_key_"))
        assertTrue(actionConfig.contains("normalizeKeyIdForSymbol(String keyId)"))
        assertTrue(actionConfig.contains("return keyId.replaceFirst(\"S9_key_\", \"S2_key_\")"))
        assertTrue(actionConfig.contains("return keyId.replaceFirst(\"S17_key_\", \"S2_key_\")"))
        assertTrue(actionConfig.contains("qwertyUpSymbolKey(String keyId)"))
        assertTrue(actionConfig.contains("defaultQwertyUpSymbol(String keyId)"))
    }
    @Test fun structuredDiagnosticContainsNoUserSymbolValue() {
        val decision = QwertyUpSymbolScopePolicy.decide("S3_key_a", "S3EnglishQwertyKeyboard", "ime-button-set")
        val text = decision.structuredLog()
        assertTrue(text.contains("layout=Qwerty"))
        assertTrue(text.contains("keyId=S3_key_a"))
        assertTrue(text.contains("source=ime-button-set"))
        assertTrue(text.contains("role=qwerty-main-letter"))
        assertTrue(text.contains("allowed=true"))
        assertFalse(text.contains("custom"))
        assertFalse(text.contains("symbol="))
        assertFalse(text.contains("value="))
    }
    @Test fun popupDrawHookNeverBlanksHostCanvasTextAfterCustomTextDrawn() {
        val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        val keyLabelHooks = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
        assertTrue(resourceHooks.contains("context.state.fullTextDrawn"))
        assertFalse(resourceHooks.contains("replaceCanvasTextArgs(method, param.args, textIndex, \"\")"))
        assertFalse(keyLabelHooks.contains("blanked at the host data boundary"))
    }
}
// Source: SymbolOpticalCenterPolicyTest.kt
class SymbolOpticalCenterPolicyTest {
    @Test fun referenceFullWidthPunctuationUsesDirectionalOpticalNudgeButDotCommaStayInkCentered() {
        assertFalse(SymbolOpticalCenterPolicy.shouldAdjust("。"))
        assertFalse(SymbolOpticalCenterPolicy.shouldAdjust("，"))
        assertEquals(0f, SymbolOpticalCenterPolicy.horizontalNudgePx("。"), 0.001f)
        assertEquals(0f, SymbolOpticalCenterPolicy.horizontalNudgePx("，"), 0.001f)
        assertTrue(SymbolOpticalCenterPolicy.horizontalNudgePx("【") < 0f)
        assertTrue(SymbolOpticalCenterPolicy.horizontalNudgePx("；") > 0f)
        assertEquals(0f, SymbolOpticalCenterPolicy.horizontalNudgePx("A"), 0.001f)
        assertEquals(0f, SymbolOpticalCenterPolicy.horizontalNudgePx(""), 0.001f)
        assertFalse(SymbolOpticalCenterPolicy.shouldAdjust("AB"))
    }
}
// Source: TwoLinePunctuationLayoutTest.kt
class TwoLinePunctuationLayoutTest {
    @Test
    fun periodIsAboveCommaOnOneSharedHorizontalCenter() {
        val result = layoutTwoLinePunctuation(
            10f, 20f, 110f, 140f,
            PunctuationLineMetrics(-14f, 4f),
            PunctuationLineMetrics(-12f, 5f),
            8f
        )
        assertEquals(60f, result.centerX, 0.001f)
        assertTrue(result.periodBaseline < result.commaBaseline)
    }
    @Test
    fun twoLineBlockIsCenteredAndStaysInsideBounds() {
        val period = PunctuationLineMetrics(-14f, 4f)
        val comma = PunctuationLineMetrics(-12f, 5f)
        val result = layoutTwoLinePunctuation(0f, 0f, 80f, 72f, period, comma, 6f)
        val periodTop = result.periodBaseline + period.ascent
        val commaBottom = result.commaBaseline + comma.descent
        val blockCenter = (periodTop + commaBottom) / 2f
        assertEquals(36f, blockCenter, 0.001f)
        assertTrue(periodTop >= 0f)
        assertTrue(commaBottom <= 72f)
    }
    @Test
    fun systemAndModuleFontMetricsBothKeepTheSameLayoutContracts() {
        val metricPairs = listOf(
            PunctuationLineMetrics(-15f, 4f) to PunctuationLineMetrics(-13f, 5f),
            PunctuationLineMetrics(-11f, 3f) to PunctuationLineMetrics(-17f, 6f)
        )
        metricPairs.forEach { (period, comma) ->
            val result = layoutTwoLinePunctuation(8f, 12f, 88f, 92f, period, comma, 5f)
            val periodTop = result.periodBaseline + period.ascent
            val commaBottom = result.commaBaseline + comma.descent
            assertEquals(48f, result.centerX, 0.001f)
            assertTrue(result.periodBaseline < result.commaBaseline)
            assertEquals(52f, (periodTop + commaBottom) / 2f, 0.001f)
            assertTrue(periodTop >= 12f)
            assertTrue(commaBottom <= 92f)
        }
    }
    @Test
    fun unequalSideBearingsStillProduceOneVisibleInkCenterAtEverySize() {
        listOf(12f, 18f, 30f).forEach { scale ->
            val period = PunctuationGlyphInkMetrics(-0.05f * scale, -0.7f * scale, 0.35f * scale, 0f)
            val comma = PunctuationGlyphInkMetrics(-0.22f * scale, -0.45f * scale, 0.12f * scale, 0.18f * scale)
            val result = layoutTwoLinePunctuationInk(10f, 20f, 110f, 140f, period, comma, 6f)
            val periodInkCenter = result.periodDrawX + period.centerX
            val commaInkCenter = result.commaDrawX + comma.centerX
            assertEquals(60f, periodInkCenter, 0.001f)
            assertEquals(60f, commaInkCenter, 0.001f)
            val blockTop = result.periodBaseline + period.top
            val blockBottom = result.commaBaseline + comma.bottom
            assertEquals(80f, (blockTop + blockBottom) / 2f, 0.001f)
        }
    }
}
// Source: UpDownLabelIsolationContractTest.kt
class UpDownLabelIsolationContractTest {
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val actionSettings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
    private val labels = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
    private val resources = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    @Test fun downLabelHasOverrideAndHiddenKeys() {
        assertTrue(actionConfig.contains("KEY_UP_LABEL_OVERRIDE_PREFIX"))
        assertTrue(actionConfig.contains("KEY_DOWN_LABEL_OVERRIDE_PREFIX"))
        assertTrue(actionConfig.contains("KEY_UP_LABEL_HIDDEN_PREFIX"))
        assertTrue(actionConfig.contains("KEY_DOWN_LABEL_HIDDEN_PREFIX"))
        assertTrue(actionConfig.contains("keyLabelOverrideKey(String keyId, boolean up)"))
        assertTrue(actionConfig.contains("keyLabelHiddenKey(String keyId, boolean up)"))
        assertTrue(actionConfig.contains("getKeyLabelOverrideForHook(String keyId, boolean up)"))
        assertTrue(actionConfig.contains("isKeyLabelHiddenForHook(String keyId, boolean up)"))
    }
    @Test fun upAndDownOwnershipAndAnchorsAreIndependent() {
        assertTrue(actionSettings.contains("if (override.isNotEmpty()) return true"))
        assertTrue(actionSettings.contains("ActionConfig.normalizeAction(value) != \"none\""))
        assertTrue(actionSettings.contains("it != ActionConfig.defaultQwertyUpSymbol(keyId)"))
        assertTrue(actionSettings.contains("configuredQwerty != ActionConfig.defaultQwertyUpSymbol(keyId)"))
        assertTrue(labels.contains("placeUpLabelInkInsideKey("))
        assertTrue(labels.contains("placeLabelInkInsideKey("))
        assertTrue(labels.contains("placeDownLabelInkInsideKey("))
    }
    @Test fun removingOverrideRestoresCachedHostFloatTextInsteadOfStickyBlank() {
        assertTrue(resources.contains("originalFloatTextsByKey"))
        assertTrue(resources.contains("imeButtonFloatTextCache"))
        assertTrue(resources.contains("ImeButtonMainTextSnapshot"))
        assertTrue(resources.contains("ImeButtonFloatTextSnapshot"))
        assertTrue(resources.contains("if (currentKeyId != null && cached?.keyId == currentKeyId) return cached.text"))
        assertTrue(resources.contains("if (cached.keyId == keyId) return cached.text"))
        assertTrue(resources.contains("imeButtonFloatTextCache.remove(button)"))
        assertTrue(resources.contains("val custom = ModernActionSettings.upBubbleTextInScope(keyId"))
        assertTrue(actionSettings.contains("fun upBubbleTextInScope(keyId: String?"))
        assertTrue(actionSettings.contains("fun upBubbleText(keyId: String?)"))
        assertTrue(actionSettings.contains("return upText(keyId) ?: qwertyUpSymbol(keyId)"))
        assertTrue(actionSettings.contains("ActionConfig.getQwertyUpSymbolForHook(keyId)?.takeIf { it.isNotEmpty() }"))
        assertTrue(actionSettings.contains("return value?.takeIf { it.isNotEmpty() }"))
        assertTrue(actionSettings.contains("isModuleActivated() && QwertyUpSymbolScopePolicy.isQwertyMainLetterKey(keyId)"))
        assertFalse(actionSettings.contains("isModuleActivated() && hostUpSymbolsEnabled()) ActionConfig.getQwertyUpSymbolForHook"))
        assertTrue(resources.contains("floatField.set(button, custom)"))
        assertTrue(resources.contains("hookUpperSlidePreviewTextByFeature()"))
        assertTrue(resources.contains("param.result = custom"))
        assertFalse(resources.contains("param.result = if (ModernActionSettings.hasConfiguredUpLabelOffset(keyId)) \"\" else custom"))
    }
    @Test fun perAxisOffsetKeysExistForAllLayouts() {
        assertTrue(actionConfig.contains("KEY_UP_SWIPE_LABEL_OFFSET_X"))
        assertTrue(actionConfig.contains("KEY_UP_SWIPE_LABEL_OFFSET_Y"))
        assertTrue(actionConfig.contains("KEY_DOWN_SWIPE_LABEL_OFFSET_X"))
        assertTrue(actionConfig.contains("KEY_DOWN_SWIPE_LABEL_OFFSET_Y"))
        assertTrue(actionConfig.contains("LABEL_LAYOUT_QWERTY"))
        assertTrue(actionConfig.contains("LABEL_LAYOUT_T9"))
        assertTrue(actionConfig.contains("LABEL_LAYOUT_STROKE"))
        assertTrue(actionConfig.contains("swipeLabelLayoutForKeyId"))
        assertTrue(actionConfig.contains("swipeLabelOffsetKey"))
        assertTrue(actionConfig.contains("getSwipeLabelOffsetForHook"))
    }
    @Test fun downLabelOwnershipPolicyLimitsOwnersButDoesNotSkipHostRedrawPasses() {
        assertTrue(labels.contains("DownLabelOwnershipPolicy.shouldOverlay"))
        assertFalse(labels.contains("DownLabelOwnershipPolicy.claim"))
        assertFalse(labels.contains("source != DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas"))
        assertTrue(labels.contains("DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas"))
        assertTrue(labels.contains("DownLabelOwnershipPolicy.RenderSource.StrokeRootLocalCanvas"))
        assertFalse(labels.contains("renderedDownLabels"))
        assertFalse(labels.contains("renderedFrameToken"))
        assertFalse(labels.contains("renderedFrameSequence"))
        assertFalse(labels.contains("beginDownLabelDrawPass()"))
        assertFalse(labels.contains("drawPassDepth"))
        assertFalse(labels.contains("ViewTreeObserver.OnPreDrawListener"))
        assertFalse(labels.contains("SystemClock.uptimeMillis() / 16L"))
    }
    @Test fun displayLabelUsesOverridePolicyForBothDirections() {
        assertTrue(actionSettings.contains("fun displayLabel(keyId: String?, up: Boolean"))
        assertTrue(actionSettings.contains("SwipeLabelOverridePolicy.resolve"))
        assertTrue(actionSettings.contains("ActionConfig.getKeyLabelOverrideForHook(keyId, up)"))
        assertTrue(actionSettings.contains("ActionConfig.isKeyLabelHiddenForHook(keyId, up)"))
    }
    @Test fun hostSymbolRestorationPublishesToBroadcastReceiver() {
        assertTrue(resources.contains("publishHostUpSymbol"))
        assertTrue(resources.contains("com.kevcore.wetyper.action.HOST_UP_SYMBOLS"))
        assertTrue(resources.contains("com.kevcore.wetyper.extra.HOST_UP_SYMBOLS"))
    }
    @Test fun runtimeBroadcastPrefsSupportsDirectHookConfig() {
        assertTrue(actionConfig.contains("runtimeBroadcastPrefs"))
        assertTrue(actionConfig.contains("SharedPreferences runtime = runtimeBroadcastPrefs;"))
        assertTrue(actionConfig.contains("if (runtime != null && runtime.contains(key))"))
    }
}

/** Locks the owner/key-role facts recovered from official WeChat Input 3.5.2 build 1268_32. */
class WeChat352T9SecondaryLabelContractTest {
    private val hook = File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
    private val policy = File("src/main/java/com/kevcore/wetyper/DownLabelOwnershipPolicy.kt").readText()
    @Test fun s1SecondaryOwnerIsPerKeyFloatDrawerNotASecondRootOverlay() {
        assertTrue(policy.contains("S1 keys use drawerType=floatType"))
        assertTrue(policy.contains("ButtonDrawer once per visible ImeButton"))
        assertTrue(hook.contains("private fun installButtonDrawerHook()"))
        assertTrue(hook.contains("readButtonDrawerCanvas(param.thisObject)"))
        assertTrue(hook.contains("S1 keys are floatType ImeButtons"))
        assertTrue(hook.contains("DownLabelOwnershipPolicy.verifiedSource(keyId)"))
        assertFalse(hook.contains("drawLabelInRect(canvas, view, keyId, rect, DownLabelOwnershipPolicy.RenderSource.T9KeyboardRootLocalCanvas"))
    }
    @Test fun ownershipDoesNotGuessFromHostTextColourOrTransientStatus() {
        val ownerBlock = hook.substring(
            hook.indexOf("WeChat Input 3.5.2 evidence"),
            hook.indexOf("drawUpLabelOverlay(canvas, view, keyId, rect)", hook.indexOf("WeChat Input 3.5.2 evidence"))
        )
        assertFalse(ownerBlock.contains("getFloatText"))
        assertFalse(ownerBlock.contains("labelColor"))
        assertFalse(ownerBlock.contains("status"))
        assertFalse(ownerBlock.contains("isContentVisible"))
    }
}
