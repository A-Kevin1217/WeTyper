package com.kevcore.wetyper

import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorMode
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorGroups

// Source: AppearanceMutationGateTest.kt
class AppearanceMutationGateTest {
    @Before fun reset() {
        AppearanceMutationGate.resetForTests()
    }
    @Test fun disabledReturnsHostOriginalAndRequestsCleanup() {
        val decision = AppearanceMutationGate.decide(false)
        assertFalse(decision.mutate)
        assertTrue(decision.clearCaches)
        assertTrue(decision.invalidateLiveViews)
        assertEquals("host", AppearanceMutationGate.value(false, "host") { "mutated" })
        assertFalse(AppearanceMutationGate.allowsMutation(false))
        assertTrue(AppearanceMutationGate.allowsMutation(true))
    }
    @Test fun miuiUnlockRemainsIndependent() {
        assertTrue(AppearanceMutationGate.decide(false, miuiUnlockOnly = true).mutate)
    }
    @Test fun registryRestoresHostOriginalsWhenDisabled() {
        var restored = false
        AppearanceMutationGate.registerRestore("color-a") { restored = true }
        AppearanceMutationGate.rememberOriginal(
            "color-a",
            AppearanceMutationGate.HostOriginalSnapshot(textColor = 0xFF112233.toInt())
        )
        assertEquals(1, AppearanceMutationGate.registeredRestoreCount())
        assertEquals(1, AppearanceMutationGate.restoreAllHostOriginals())
        assertTrue(restored)
        assertEquals(0, AppearanceMutationGate.registeredRestoreCount())
        assertEquals(null, AppearanceMutationGate.original("color-a"))
    }
}

// Source: DynamicColorExpressionTest.kt
class DynamicColorExpressionTest {
    @Test fun staticHexFormsParseAndCanonicalizeToArgb() {
        assertEquals("#FFAABBCC", DynamicColorExpression.canonicalize("#abc"))
        assertEquals("#DDAABBCC", DynamicColorExpression.canonicalize("#dabc"))
        assertEquals("#FF336699", DynamicColorExpression.canonicalize("#336699"))
        assertEquals("#12336699", DynamicColorExpression.canonicalize("#12336699"))
        assertEquals(0xFF336699.toInt(), DynamicColorExpression.resolveResources(null, "#369", 0))
        assertEquals(0x12336699, DynamicColorExpression.resolveResources(null, "#12336699", 0))
    }
    @Test fun androidSystemExpressionsValidateAndCanonicalize() {
        val canonical = "@android:color/system_accent1_500"
        assertEquals(canonical, DynamicColorExpression.canonicalize("@android:color/system_accent1_500"))
        assertEquals(canonical, DynamicColorExpression.canonicalize("system_accent1_500"))
        assertEquals(canonical, DynamicColorExpression.canonicalize("accent1/500"))
        assertEquals("@android:color/system_accent2_1000", DynamicColorExpression.canonicalize("accent2/1000"))
        assertEquals("@android:color/system_accent3_0", DynamicColorExpression.canonicalize("accent3/0"))
        assertEquals("@android:color/system_neutral1_10", DynamicColorExpression.canonicalize("neutral1/10"))
        assertEquals("@android:color/system_neutral2_900", DynamicColorExpression.canonicalize("neutral2/900"))
    }
    @Test fun alphaSyntaxIsExplicitAndCanonical() {
        assertEquals("#FF336699?alpha=127", DynamicColorExpression.canonicalize("#336699?alpha=50%"))
        assertEquals("#FF336699?alpha=127", DynamicColorExpression.canonicalize("#336699?alpha=0.5"))
        assertEquals("#FF336699?alpha=128", DynamicColorExpression.canonicalize("#336699?alpha=128"))
        assertEquals(0x80336699.toInt(), DynamicColorExpression.resolveResources(null, "#336699?alpha=128", 0))
        assertEquals(0x00336699, DynamicColorExpression.resolveResources(null, "#336699?alpha=0", 0))
        assertEquals("@android:color/system_accent1_500?alpha=204", DynamicColorExpression.canonicalize("accent1/500?alpha=80%"))
    }
    @Test fun invalidOrUnsafeExpressionsFailValidation() {
        listOf(
            null,
            "",
            "336699",
            "#12",
            "#12345",
            "#GGGGGG",
            "@com.evil:color/system_accent1_500",
            "@android:string/system_accent1_500",
            "android:color/../../system_accent1_500",
            "system_accent4_500",
            "accent4/500",
            "accent1/-1",
            "accent1/1001",
            "accent1/500?alpha=-1",
            "accent1/500?alpha=256",
            "accent1/500?alpha=101%",
            "accent1/500?alpha=0.5&package=evil"
        ).forEach { expression ->
            assertFalse("should reject $expression", DynamicColorExpression.isValid(expression))
            assertNull("canonical should be null for $expression", DynamicColorExpression.canonicalize(expression))
        }
    }
    @Test fun androidSystemColorsReturnFallbackWithoutResourcesOrBeforeDynamicResolution() {
        val fallback = 0xFF010203.toInt()
        assertEquals(fallback, DynamicColorExpression.resolveResources(null, "accent1/500", fallback))
        assertEquals(fallback, DynamicColorExpression.resolveResources(null, "@android:color/system_neutral2_100", fallback))
        assertEquals(0xFFABCDEF.toInt(), DynamicColorExpression.resolveResources(null, "#abcdef", fallback))
    }
    @Test fun parseReturnsTypedResults() {
        assertTrue(DynamicColorExpression.parse("#fff") is DynamicColorExpression.Parsed.Static)
        val parsed = DynamicColorExpression.parse("neutral2/700?alpha=64")
        assertTrue(parsed is DynamicColorExpression.Parsed.AndroidSystemColor)
        assertEquals("@android:color/system_neutral2_700?alpha=64", parsed?.canonical)
        assertNotNull(parsed)
    }
    @Test fun persistenceConventionUsesExpressionSuffix() {
        assertEquals("appearance_color_theme_color_expression", DynamicColorExpression.expressionKey("appearance_color_theme_color"))
        assertEquals("#FF112233", DynamicColorExpression.canonicalExpressionForStorage("#123"))
    }

    @Test fun alphaOverrideReplacesExistingExpressionAlpha() {
        assertEquals(
            "#FF336699?alpha=128",
            DynamicColorExpression.withAlphaOverride("#336699?alpha=32", 128)
        )
        assertEquals(
            "@android:color/system_accent1_500?alpha=64",
            DynamicColorExpression.withAlphaOverride("accent1/500?alpha=80%", 64)
        )
    }
}

class BrandAppearanceColorGroupContractTest {
    @Test fun brandAccentUsesHueShiftAndCoversHostAccentResources() {
        val group = requireNotNull(WeTypeAppearanceColorGroups.findById("theme_color"))
        assertEquals(WeTypeAppearanceColorMode.HueShift, group.colorMode)
        listOf(
            "ime_candidate_content_select_bg_color_light",
            "ime_skin_dark_Brand_90",
            "ime_skin_color_14",
            "toasterro"
        ).forEach { name ->
            assertTrue("missing brand accent resource: $name", name in group.colorResourceNames)
        }
    }
}

class KeyboardBackgroundAppearanceGateContractTest {
    private val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()

    @Test fun keyboardBackgroundStaticAndDrawableReplacementsRespectBackgroundSwitchAtRuntime() {
        val transparentDrawables = hooks.substringAfter("fun hookTransparentDrawables")
            .substringBefore("fun hookXmlDrawables")
        val staticColorReplace = hooks.substringAfter("private fun replaceColor(")
            .substringBefore("private fun replaceTypedValue(")
        val typedValueReplace = hooks.substringAfter("private fun replaceTypedValue(")
            .substringBefore("private fun replaceDrawable(")
        val drawableReplace = hooks.substringAfter("private fun replaceDrawable(")
            .substringBefore("private fun createFallbackGradientDrawable")

        assertTrue(transparentDrawables.contains("if (!shouldReplaceKeyboardBackgroundDrawable()) return"))
        assertTrue(staticColorReplace.contains("if (shouldReplaceKeyboardBackgroundDrawable()) it else color"))
        assertTrue(typedValueReplace.contains("shouldReplaceKeyboardBackgroundDrawable()"))
        assertTrue(drawableReplace.contains("if (!shouldReplaceKeyboardBackgroundDrawable()) return null"))
        assertTrue(hooks.contains("private fun shouldReplaceKeyboardBackgroundDrawable(): Boolean"))
        assertTrue(hooks.contains("ModernActionSettings.isWindowBlurEnabled() ||"))
        assertTrue(hooks.contains("WeTypeSettings.isBackgroundWallpaperEnabledXposed()"))
    }
}

// Source: ExperimentalFeatureMetadataTest.kt
class ExperimentalFeatureMetadataTest {
    @Test fun onlyFullClipboardHistoryAndRootDictionaryToolsAreExperimental() {
        assertEquals(
            listOf("wetype_clipboard_history_export", "wetype_root_dictionary_tools"),
            WeTyperExperimentalFeatures.all.map { it.id }
        )
        assertTrue(WeTyperExperimentalFeatures.all.all { it.experimental })
        assertSame(
            WeTyperExperimentalFeatures.ClipboardHistoryExport,
            WeTyperExperimentalFeatures.byId("wetype_clipboard_history_export")
        )
        assertSame(
            WeTyperExperimentalFeatures.RootDictionaryTools,
            WeTypeDictionaryPolicy.EXPERIMENTAL
        )
    }
    @Test fun ordinarySystemClipboardIsNotClassifiedExperimental() {
        assertNull(WeTyperExperimentalFeatures.forSource(ClipboardPrivacyExport.SOURCE))
        val ordinary = ClipboardPrivacyExport.toText(
            listOf(ClipboardExportEntry("ordinary", 1_700_000_000_000, "text/plain", ClipboardPrivacyExport.SOURCE))
        )
        assertFalse(ordinary.contains(WeTyperExperimentalFeatures.LABEL))
        val ordinaryJson = JSONObject(ClipboardPrivacyExport.toJson(
            listOf(ClipboardExportEntry("ordinary", 1_700_000_000_000, "text/plain", ClipboardPrivacyExport.SOURCE))
        ))
        assertFalse(ordinaryJson.getBoolean("experimental"))
    }
    @Test fun fullHistoryExportDiagnosticsExposeExperimentalMetadataWithoutChangingContentPrivacy() {
        assertSame(
            WeTyperExperimentalFeatures.ClipboardHistoryExport,
            WeTyperExperimentalFeatures.forSource(WeTypeClipboardHistoryProtocol.SOURCE)
        )
        val text = ClipboardPrivacyExport.emptyDiagnosticText("未找到接口", WeTypeClipboardHistoryProtocol.SOURCE)
        assertTrue(text.contains("Experimental"))
        assertTrue(text.contains("实验性"))
        assertTrue(text.contains("不包含剪贴板正文"))
        val json = JSONObject(ClipboardPrivacyExport.emptyDiagnosticJson("未找到接口", WeTypeClipboardHistoryProtocol.SOURCE))
        assertTrue(json.getBoolean("experimental"))
        assertTrue(json.getString("featureLabel").contains("实验性"))
        assertEquals(0, json.getInt("count"))
        assertEquals(0, json.getJSONArray("items").length())
        assertTrue(json.getString("note").contains("不包含剪贴板正文"))
    }
    @Test fun fullHistorySuccessfulExportCarriesExperimentalMarkerButStillExportsRequestedBody() {
        val entry = ClipboardExportEntry("body", 1_700_000_000_000, "text/plain", WeTypeClipboardHistoryProtocol.SOURCE)
        val text = ClipboardPrivacyExport.toText(listOf(entry))
        assertTrue(text.contains(WeTyperExperimentalFeatures.LABEL))
        assertTrue(text.contains("body"))
        val json = JSONObject(ClipboardPrivacyExport.toJson(listOf(entry)))
        assertTrue(json.getBoolean("experimental"))
        assertTrue(json.getString("featureLabel").contains("Experimental"))
        assertEquals("body", json.getJSONArray("items").getJSONObject(0).getString("content"))
    }
    @Test fun protocolAndDictionaryStatusesUseSharedExperimentalLabel() {
        assertTrue(WeTypeClipboardHistoryProtocol.experimentalStatus("超时").contains(WeTyperExperimentalFeatures.LABEL))
        assertTrue(WeTypeDictionaryPolicy.EXPERIMENTAL.status("Root 未授权").contains(WeTyperExperimentalFeatures.LABEL))
    }
}

// Source: FontSourcePolicyTest.kt
class FontSourcePolicyTest {
    @Test fun systemAndCustomTogglesSelectTheCorrectRuntimeSource() {
        assertEquals(RuntimeFontSource.SYSTEM, runtimeFontSource(systemEnabled = true, customEnabled = false))
        assertEquals(RuntimeFontSource.HOST_OR_MODULE, runtimeFontSource(systemEnabled = false, customEnabled = false))
        assertEquals(RuntimeFontSource.CUSTOM, runtimeFontSource(systemEnabled = true, customEnabled = true))
    }
}

// Source: NarrowImeArtifactMigrationContractTest.kt
class NarrowImeArtifactMigrationContractTest {
    private val window = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private val resource = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    @Test fun panelChromeUsesExactBoundedAncestorsAndIdentityLeases() {
        assertTrue(window.contains("WETYPE_EXACT_CHROME_PANEL_ROOTS"))
        assertTrue(window.contains("panelUnderlaysByContainer[container]"))
        assertTrue(window.contains("panelUnderlayStructureTokens[container] == structureToken"))
        assertTrue(window.contains("underlays.all { isDescendantOf(it, container) }"))
        assertTrue(window.contains("panelContainerStructureToken(container)"))
    }
    @Test fun numericRepairOwnsOnlyLandscapeS12S13CarrierState() {
        val start = window.indexOf("private fun ensureBackgroundCarrier")
        val end = window.indexOf("\n    private fun isMainThread", start + 10)
        val block = window.substring(start, end)
        assertTrue(block.contains("backgroundCarrier"))
        assertTrue(block.contains("state.inputMethodService = inputMethodService"))
        assertTrue(block.contains("state.backgroundCarrier = null"))
        assertFalse(block.contains("BackgroundCarrierGeometryPolicy"))
        assertFalse(block.contains("symbol"))
        assertFalse(block.contains("return key"))
    }
    @Test fun verifiedSymbolSetterFailsClosedToS1S7AndConfiguredBorderArgb() {
        val start = resource.indexOf("fun hookT9SymbolRailBorder")
        val end = resource.indexOf("private enum class KeyAttrRole", start)
        val block = resource.substring(start, end)
        assertTrue(block.contains("hookScopedT9SymbolDividerPaint()"))
        assertTrue(block.contains("declaredMethods.singleOrNull"))
        assertTrue(resource.contains("resolveImeButtonMainTextPreferred(button)"))
        assertTrue(resource.contains("resolveImeButtonSemanticKeyIdPreferred(button)"))
        assertTrue(resource.contains("resolveImeButtonObfuscatedKeyIdFallback(button)"))
        assertTrue(resource.contains("private fun isT9SymbolRailMainText(value: String?): Boolean"))
        assertTrue(resource.contains("private fun isT9SymbolRailSemanticId(value: String?): Boolean"))
        assertTrue(resource.contains("private fun isT9SymbolRailFallbackId(value: String?, owner: View): Boolean"))
        assertTrue(resource.contains("private fun isOrdinaryT9SevenKeyId(value: String?): Boolean"))
        assertTrue(resource.contains("configuredKeyIdForMainText(main.orEmpty()) == \"S1_key_7\""))
        assertTrue(resource.contains("if (isOrdinaryT9SevenKeyId(semantic)) return false"))
        assertTrue(resource.contains("normalized == \"s1_recycleview\""))
        assertTrue(resource.contains("if (!isOrdinaryT9SevenKeyId(value)) return false"))
        assertTrue(resource.contains("value.equals(\"S1_recycleview\", ignoreCase = true) -> \"S1_recycleview\""))
        assertTrue(resource.contains("owner.javaClass.name.contains(\"StrokeT9Keyboard\")"))
        assertTrue(resource.contains("normalized == \"s7_key_symbol\""))
        assertTrue(block.contains("KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardHostClass"))
        assertTrue(block.contains("resolveKeyBorderColor(owner.resources)"))
    }
    @Test fun scopedT9SymbolDividerUsesSemanticDrawerAndDoesNotPromoteObfuscatedColors() {
        val start = resource.indexOf("private fun hookScopedT9SymbolDividerPaint")
        val end = resource.indexOf("private enum class KeyAttrRole", start)
        val block = resource.substring(start, end)
        assertTrue(block.contains("scopedT9SymbolDividerDrawerClassNames(drawMethodPackage, classLoader)"))
        assertTrue(block.contains("t9SymbolDividerCandidateClassNames("))
        assertTrue(block.contains("includeStructuralFallback = semanticClassNames.isEmpty()"))
        assertTrue(block.contains("generatedShortDrawMethodClassNames(drawMethodPackage)"))
        assertTrue(block.contains("DexKitBridge.create(sourcePath).use { bridge ->"))
        assertTrue(block.contains("findSemanticHostAttrField"))
        assertTrue(block.contains("KeyBorderSeparatorPolicy.T9_SYMBOL_DIVIDER_ATTR"))
        assertTrue(block.contains("attrField.readers"))
        assertTrue(block.contains("isPotentialSemanticDividerDrawerClass"))
        assertTrue(block.contains("paintFields !in 1..8"))
        assertTrue(block.contains("!Modifier.isAbstract(method.modifiers)"))
        assertTrue(block.contains("!Modifier.isStatic(method.modifiers)"))
        assertTrue(block.contains(".sortedByDescending(::isSelfDrawDrawerButtonDrawMethod)"))
        assertTrue(block.contains("private fun isSelfDrawDrawerButtonDrawMethod(method: Method): Boolean"))
        assertTrue(block.contains("method.parameterTypes.firstOrNull() == Canvas::class.java"))
        assertTrue(block.contains("type.name == KEY_DATA_CLASS"))
        assertTrue(block.contains("resolveT9SymbolDividerKeyboardHint(param.args)"))
        assertTrue(block.contains("mapNotNull(::findT9SymbolRailOwner)"))
        assertTrue(block.contains("val verifiedDrawerType = KeyBorderSeparatorPolicy.isScopedT9SymbolDividerDrawerType("))
        assertTrue(block.contains("selfDrawDrawerType(drawer)"))
        assertTrue(block.contains("Paint.Style.STROKE"))
        assertTrue(block.contains("resolveKeyBorderColor(keyboard.resources)"))
        assertTrue(block.contains("ModernActionSettings.isColorBorderAppearanceEnabled()"))
        assertTrue(block.contains("val hookCount = constructorHooks + drawHooks"))
        assertTrue(block.contains("if (hookCount > 0)"))
        assertTrue(block.contains("t9SymbolDividerPaintHookInstalled = true"))
        assertFalse(block.contains("\"gv\""))
        assertFalse(block.contains("\"ku\""))
    }
}

// Source: NonRegressionSurfaceTest.kt
class NonRegressionSurfaceTest {
    private val bridge = File("src/main/java/com/kevcore/wetyper/WetyperClipboardHistoryBridge.kt").readText()
    private val tools = File("src/main/java/com/kevcore/wetyper/ClipboardAndDictionaryTools.kt").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val panel = File("src/main/java/com/kevcore/wetyper/ModernPanelHooks.kt").readText()
    @Test fun clipboardPrivacyAndExperimentalLabelingRemainAdditive() {
        assertNull(WeTyperExperimentalFeatures.forSource(ClipboardPrivacyExport.SOURCE))
        assertTrue(WeTyperExperimentalFeatures.forSource(WeTypeClipboardHistoryProtocol.SOURCE) != null)
        val diagnostic = ClipboardPrivacyExport.emptyDiagnosticText("未找到接口", WeTypeClipboardHistoryProtocol.SOURCE)
        assertTrue(diagnostic.contains(WeTyperExperimentalFeatures.LABEL))
        assertFalse(diagnostic.contains("body"))
        assertFalse(ClipboardPrivacyExport.toText(
            listOf(ClipboardExportEntry("ordinary", 1_700_000_000_000, "text/plain", ClipboardPrivacyExport.SOURCE))
        ).contains(WeTyperExperimentalFeatures.LABEL))
    }
    @Test fun dictionaryBridgeAndPermissionPathsRemainPresentWithoutReplacingOldKnownGoodContracts() {
        assertTrue(tools.contains(WeTypeDictionaryPolicy.BASE))
        assertTrue(tools.contains(WeTypeDictionaryPolicy.BASE_V4))
        assertTrue(tools.contains(WeTypeDictionaryPolicy.BASE_LEGACY_EXTERNAL))
        assertTrue(tools.contains("BASE_CANDIDATES"))
        assertTrue(tools.contains("DISCOVERY_ROOTS"))
        assertTrue(bridge.contains("com.tencent.wetype.plugin.hld.clipboard.B"))
        assertTrue(bridge.contains("com.tencent.wetype.plugin.hld.clipboard.b"))
        assertTrue(bridge.contains("DirectDaoSnapshotDescriptor(\"com.tencent.wetype.plugin.hld.dao.c\", \"a\", \"k\", \"wetype-3.5.2-54204\""))
        assertTrue(bridge.contains("MAX_ENDPOINT_SCAN_CLASSES"))
        assertTrue(bridge.contains("MAX_DIRECT_DAO_CANDIDATES"))
        assertTrue(manifest.contains("com.kevcore.wetyper.permission.REQUEST_CLIPBOARD_HISTORY"))
        assertTrue(manifest.contains("android:protectionLevel=\"signature\""))
        assertTrue(manifest.contains("android:exported=\"false\""))
        assertTrue(manifest.contains("android:process=\":hld\""))
    }
    @Test fun experimentalSettingsAndClipboardPinningPathsStayBodySafe() {
        assertTrue(settings.contains("WeTypeClipboardHistoryClient.request(context)"))
        assertTrue(settings.contains("WeTypeDictionaryRoot(context)"))
        assertFalse(settings.contains("showClipboardExportDialog"))
        assertTrue(panel.contains("updateClipboardRecordCreateTime(record, now)"))
        assertTrue(panel.contains("updateClipboardRecordInDao(record)"))
        assertFalse(panel.contains("clearPrimaryClip"))
        assertFalse(panel.contains("setPrimaryClip"))
        assertFalse(panel.contains("recopyClipboard"))
        assertFalse(bridge.contains("Log.i(entry.content"))
        assertFalse(bridge.contains("Log.i(content"))
    }
}

// Source: SecondarySurfacePlacementPolicyTest.kt
class SecondarySurfacePlacementPolicyTest {
    private val anchor = SecondarySurfacePlacementPolicy.Bounds(400, 500, 600, 560)
    @Test fun shortChoiceUsesAnchorWhenSpaceIsAvailable() {
        val result = decide(SecondarySurfacePlacementPolicy.ContentKind.ShortChoice, anchor)
        assertEquals(SecondarySurfacePlacementPolicy.Presentation.AnchoredPopover, result.presentation)
        assertEquals(SecondarySurfacePlacementPolicy.Direction.Below, result.direction)
        assertEquals(anchor.bottom, result.top)
    }
    @Test fun complexLongDangerousAndColorContentStayModal() {
        listOf(
            SecondarySurfacePlacementPolicy.ContentKind.ComplexForm,
            SecondarySurfacePlacementPolicy.ContentKind.LongList,
            SecondarySurfacePlacementPolicy.ContentKind.DangerousConfirmation,
            SecondarySurfacePlacementPolicy.ContentKind.ColorEditor
        ).forEach { kind ->
            assertEquals(SecondarySurfacePlacementPolicy.Presentation.CenteredModal, decide(kind, anchor).presentation)
        }
    }
    @Test fun narrowScreenMissingAnchorTallContentAndInsufficientSpaceFallback() {
        assertEquals(
            SecondarySurfacePlacementPolicy.Presentation.CenteredModal,
            decide(SecondarySurfacePlacementPolicy.ContentKind.ShortChoice, anchor, width = 700).presentation
        )
        assertEquals(
            SecondarySurfacePlacementPolicy.Presentation.CenteredModal,
            decide(SecondarySurfacePlacementPolicy.ContentKind.ShortChoice, null).presentation
        )
        assertEquals(
            SecondarySurfacePlacementPolicy.Presentation.CenteredModal,
            decide(SecondarySurfacePlacementPolicy.ContentKind.ShortChoice, anchor, desiredHeight = 800).presentation
        )
        val squeezed = SecondarySurfacePlacementPolicy.Bounds(400, 540, 600, 600)
        assertEquals(
            SecondarySurfacePlacementPolicy.Presentation.CenteredModal,
            decide(SecondarySurfacePlacementPolicy.ContentKind.ShortChoice, squeezed, height = 760, desiredHeight = 500).presentation
        )
    }
    @Test fun placementClampsToInsetsAndScreenEdgesAndCanOpenAbove() {
        val edgeAnchor = SecondarySurfacePlacementPolicy.Bounds(1040, 2050, 1120, 2110)
        val result = decide(SecondarySurfacePlacementPolicy.ContentKind.ShortChoice, edgeAnchor, desiredWidth = 500, desiredHeight = 300)
        assertEquals(SecondarySurfacePlacementPolicy.Presentation.AnchoredPopover, result.presentation)
        assertEquals(SecondarySurfacePlacementPolicy.Direction.Above, result.direction)
        assertTrue(result.left >= 24)
        assertTrue(result.left + result.width <= 1176)
        assertTrue(result.top >= 104)
        assertTrue(result.top + result.height <= 2276)
    }
    private fun decide(
        kind: SecondarySurfacePlacementPolicy.ContentKind,
        anchor: SecondarySurfacePlacementPolicy.Bounds?,
        width: Int = 1200,
        height: Int = 2400,
        desiredWidth: Int = 420,
        desiredHeight: Int = 320
    ) = SecondarySurfacePlacementPolicy.decide(
        kind, anchor, width, height, desiredWidth, desiredHeight,
        edgeMargin = 24, topInset = 80, bottomInset = 100,
        narrowWidthThreshold = 720, maxAnchoredHeight = 700
    )
}
