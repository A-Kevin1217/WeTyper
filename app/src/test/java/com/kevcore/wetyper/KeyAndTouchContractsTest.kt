package com.kevcore.wetyper

import java.io.File
import android.graphics.Paint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.zip.ZipFile

// Source: HostKeyboardTouchEntryPolicyTest.kt
class HostKeyboardTouchEntryPolicyTest {
    @Test fun exactClassesResolveInDeterministicOldNewCompatibleOrder() {
        val available = setOf(
            HostKeyboardTouchEntryPolicy.OLD_T9_BASE,
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard",
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
            HostKeyboardTouchEntryPolicy.NEW_KEYBOARD_BASE
        )
        val decision = HostKeyboardTouchEntryPolicy.decide(available, emptyList())
        assertTrue(decision.enabled)
        assertFalse(decision.ambiguous)
        assertEquals("exact", decision.reason)
        assertEquals(
            listOf(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard",
                HostKeyboardTouchEntryPolicy.NEW_KEYBOARD_BASE,
                HostKeyboardTouchEntryPolicy.OLD_T9_BASE
            ),
            decision.exactClassNames
        )
    }
    @Test fun singleStructuralFallbackIsAcceptedOnlyWhenBoundedAndViewLike() {
        val candidate = HostKeyboardTouchEntryPolicy.StructuralCandidate(
            className = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.n",
            methodNames = setOf("dispatchTouchEvent", "v1"),
            isViewSubclass = true
        )
        val decision = HostKeyboardTouchEntryPolicy.decide(emptySet(), listOf(candidate))
        assertTrue(decision.enabled)
        assertFalse(decision.ambiguous)
        assertEquals("structural", decision.reason)
        assertEquals(candidate.className, decision.structuralClassName)
    }
    @Test fun ambiguousOrTooBroadStructuralFallbackFailsClosed() {
        val a = HostKeyboardTouchEntryPolicy.StructuralCandidate(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.n",
            setOf("dispatchTouchEvent"),
            true
        )
        val b = HostKeyboardTouchEntryPolicy.StructuralCandidate(
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.KeyboardFuture",
            setOf("getActionButton"),
            true
        )
        val ambiguous = HostKeyboardTouchEntryPolicy.decide(emptySet(), listOf(a, b))
        assertFalse(ambiguous.enabled)
        assertTrue(ambiguous.ambiguous)
        assertEquals("ambiguous-structural", ambiguous.reason)
        val tooBroad = HostKeyboardTouchEntryPolicy.decide(
            emptySet(),
            List(9) { index ->
                HostKeyboardTouchEntryPolicy.StructuralCandidate(
                    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.Candidate$index",
                    setOf("dispatchTouchEvent"),
                    true
                )
            }
        )
        assertFalse(tooBroad.enabled)
        assertTrue(tooBroad.ambiguous)
        assertEquals("structural-scan-bounded", tooBroad.reason)
    }
    @Test fun nonKeyboardOrNonViewStructuralCandidatesAreRejected() {
        assertFalse(
            HostKeyboardTouchEntryPolicy.isPotentialStructuralKeyboard(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.future.Helper",
                setOf("dispatchTouchEvent"),
                false
            )
        )
        assertFalse(
            HostKeyboardTouchEntryPolicy.isPotentialStructuralKeyboard(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.future.Helper",
                setOf("dispatchTouchEvent"),
                true
            )
        )
        assertFalse(
            HostKeyboardTouchEntryPolicy.isPotentialStructuralKeyboard(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.KeyboardFuture\$Inner",
                setOf("dispatchTouchEvent"),
                true
            )
        )
    }
}

// Source: KeyLabelFitPolicyTest.kt
class KeyLabelFitPolicyTest {
    @Test fun landscapeShrinksSingleLineTextForShortKeys() {
        val portrait = fitSingleLineTextSize(20f, 80f, 50f, false, { it * 2.5f }, { it })
        val landscape = fitSingleLineTextSize(20f, 80f, 30f, true, { it * 2.5f }, { it })
        assertTrue(landscape < portrait)
        assertTrue(landscape <= 30f * 0.34f)
    }
    @Test fun fitHonorsBothWidthAndFontMetricHeight() {
        val fitted = fitSingleLineTextSize(22f, 44f, 28f, true, { it * 3f }, { it * 1.2f })
        assertTrue(fitted * 3f <= 44f * 0.78f + 0.01f)
        assertTrue(fitted * 1.2f <= 28f * 0.34f + 0.01f)
    }
}

// Source: KeyLabelPlacementTest.kt
class KeyLabelPlacementTest {
    @Test
    fun upZeroOffsetUsesRuntimePortraitAnchor() {
        val result = placeUpLabelInkInsideKey(
            10f, 20f, 110f, 80f,
            LabelInkBounds(-8f, -14f, 12f, 4f),
            0f, 0f, landscape = false
        )
        assertEquals(58f, result.drawX, 0.001f)
        assertEquals(40.6f, result.baseline, 0.001f)
    }
    @Test
    fun upLandscapeUsesRuntimeThirtyPercentAnchor() {
        val result = placeUpLabelInkInsideKey(
            0f, 0f, 100f, 60f,
            LabelInkBounds(-10f, -12f, 10f, 4f),
            0f, 0f, landscape = true
        )
        assertEquals(50f, result.drawX, 0.001f)
        assertEquals(22f, result.baseline, 0.001f)
    }
    @Test
    fun zeroOffsetUsesHostSecondaryLowerAnchor() {
        val result = placeLabelInkInsideKey(
            10f, 20f, 110f, 80f,
            LabelInkBounds(-8f, -14f, 12f, 4f),
            0f, 0f
        )
        assertEquals(58f, result.drawX, 0.001f)
        assertEquals(76f, result.baseline, 0.001f)
    }
    @Test
    fun zeroOffsetUsesDedicatedDownAnchor() {
        val result = placeDownLabelInkInsideKey(
            10f, 20f, 110f, 80f,
            LabelInkBounds(-8f, -14f, 12f, 4f),
            0f, 0f
        )
        assertEquals(58f, result.drawX, 0.001f)
        assertEquals(74.2f, result.baseline, 0.001f)
    }
    @Test
    fun requestedOffsetClampsActualInkInsideLocalKeyBounds() {
        val ink = LabelInkBounds(-6f, -12f, 14f, 5f)
        listOf(-1000f to -1000f, 1000f to 1000f).forEach { (x, y) ->
            val result = placeLabelInkInsideKey(0f, 0f, 80f, 50f, ink, x, y)
            assertTrue(result.drawX + ink.left >= 0f)
            assertTrue(result.drawX + ink.right <= 80f)
            assertTrue(result.baseline + ink.top >= 0f)
            assertTrue(result.baseline + ink.bottom <= 50f)
        }
    }
}

// Source: KeySurfaceOwnershipPolicyTest.kt
class KeySurfaceOwnershipPolicyTest {
    @Test
    fun moduleMayOverrideExistingFillColorButNeverAddBackgroundDrawable() {
        assertEquals(KeySurfaceOwnershipPolicy.Owner.Module, KeySurfaceOwnershipPolicy.owner(KeySurfaceOwnershipPolicy.Layer.Fill))
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.Fill))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.Fill))
        assertEquals(KeySurfaceOwnershipPolicy.Owner.Module, KeySurfaceOwnershipPolicy.owner(KeySurfaceOwnershipPolicy.Layer.Shadow))
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.Shadow))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.Shadow))
    }
    @Test
    fun moduleMayRetainConfiguredPressedRoleConfirmedBorderAndForeground() {
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.PressedFill))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.PressedFill))
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.Border))
        assertTrue(KeySurfaceOwnershipPolicy.shouldOverrideHostColor(KeySurfaceOwnershipPolicy.Layer.Foreground))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.Border))
        assertFalse(KeySurfaceOwnershipPolicy.permitsAdditionalBackgroundDrawable(KeySurfaceOwnershipPolicy.Layer.Foreground))
    }
}

// Source: KeyDisplayAndPunctuationPolicyTest.kt
class KeyDisplayAndPunctuationPolicyTest {
    @Test
    fun displayCustomizationSupportsAnyKnownKeyAndSanitizesText() {
        val replacement = KeyDisplayCustomizationPolicy.resolve(
            enabled = true,
            keyId = "S2_key_a",
            modeValue = "text",
            customText = "  Search\nKey123  ",
            iconType = "magnifier"
        )
        assertEquals("S2_key_a", replacement?.keyId)
        assertEquals(KeyDisplayCustomizationPolicy.Mode.Text, replacement?.mode)
        assertEquals("Search", replacement?.text)
        assertNull(
            KeyDisplayCustomizationPolicy.resolve(
                enabled = false,
                keyId = "S2_key_a",
                modeValue = "text",
                customText = "A",
                iconType = "magnifier"
            )
        )
    }

    @Test
    fun builtinIconModeUsesLightweightTextFallback() {
        val replacement = KeyDisplayCustomizationPolicy.resolve(
            enabled = true,
            keyId = "S7_key_symbol",
            modeValue = "icon",
            customText = "",
            iconType = "delete"
        )
        assertEquals(KeyDisplayCustomizationPolicy.Mode.Icon, replacement?.mode)
        assertEquals("⌫", replacement?.text)
    }

    @Test
    fun punctuationOffsetIsClosedWhenDisabledOrZero() {
        assertNull(PunctuationOffsetPolicy.activeContext(false, "S7_key_symbol", 8, 0, 3f))
        assertNull(PunctuationOffsetPolicy.activeContext(true, "S7_key_symbol", 0, 0, 3f))
        val active = PunctuationOffsetPolicy.activeContext(true, "S7_key_symbol", 2, -3, 2f)
        assertEquals(4f, active?.dxPx ?: 0f, 0.001f)
        assertEquals(-6f, active?.dyPx ?: 0f, 0.001f)
    }

    @Test
    fun punctuationOffsetTargetsOnlyShortSymbolsNotOrdinaryT9Letters() {
        assertTrue(PunctuationOffsetPolicy.shouldOffset("@", "S7_key_symbol"))
        assertTrue(PunctuationOffsetPolicy.shouldOffset("，", "S7_key_comma"))
        assertFalse(PunctuationOffsetPolicy.shouldOffset("@", "S1_key_7"))
        assertFalse(PunctuationOffsetPolicy.shouldOffset("ABC", "S1_key_2"))
        assertFalse(PunctuationOffsetPolicy.shouldOffset("A", "S2_key_a"))
        assertFalse(PunctuationOffsetPolicy.shouldOffset("文字", "S7_key_symbol"))
    }

    @Test
    fun keyDisplayNormalizesBySharedLayoutStructureAndCommonFunctionRole() {
        assertEquals("S2_key_a", ActionConfig.normalizeKeyIdForKeyDisplay("S3_key_a"))
        assertEquals("S2_key_a", ActionConfig.normalizeKeyIdForKeyDisplay("S9_key_a"))
        assertEquals("S2_key_a", ActionConfig.normalizeKeyIdForKeyDisplay("S17_key_a"))
        assertEquals("S1_key_2", ActionConfig.normalizeKeyIdForKeyDisplay("S8_key_2"))
        assertEquals("S4_key_8", ActionConfig.normalizeKeyIdForKeyDisplay("S26_key_8"))
        assertEquals("S1_key_2", ActionConfig.normalizeKeyIdForKeyDisplay("S27_key_2"))
        assertEquals("S28_key_q", ActionConfig.normalizeKeyIdForKeyDisplay("S28_key_q"))
        assertEquals("S1_recycleview", ActionConfig.normalizeKeyIdForKeyDisplay("S1_recycleview"))
        assertEquals("S7_recycleview", ActionConfig.normalizeKeyIdForKeyDisplay("S7_recycleview"))
        assertEquals("S7_key_symbol", ActionConfig.normalizeKeyIdForKeyDisplay("S7_key_7"))
        assertEquals("S2_key_delete", ActionConfig.normalizeKeyIdForKeyDisplay("S4_key_backspace"))
        assertEquals("S2_key_search", ActionConfig.normalizeKeyIdForKeyDisplay("S1_key_search"))
        assertEquals("S2_key_send", ActionConfig.normalizeKeyIdForKeyDisplay("S7_key_send"))
        assertEquals("S2_key_space", ActionConfig.normalizeKeyIdForKeyDisplay("S4_key_spacebar"))
        assertTrue(ActionConfig.keyDisplaySupportedKeyIdsForHook().contains("S28_key_q"))
        assertTrue(ActionConfig.keyDisplaySupportedKeyIdsForHook().contains("S4_key_0"))
        assertTrue(ActionConfig.keyDisplaySupportedKeyIdsForHook().contains("S7_recycleview"))
    }

    @Test
    fun canvasOffsetMethodRecognitionIsScopedToTextPaintMethods() {
        val drawText = android.graphics.Canvas::class.java.getMethod(
            "drawText",
            String::class.java,
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType,
            Paint::class.java
        )
        val drawColor = android.graphics.Canvas::class.java.getMethod("drawColor", Int::class.javaPrimitiveType)
        assertTrue(PunctuationOffsetPolicy.isCanvasTextDrawMethod(drawText))
        assertFalse(PunctuationOffsetPolicy.isCanvasTextDrawMethod(drawColor))
    }

    @Test
    fun hookUsesThreadLocalScopeAndSemanticSymbolRailOwnership() {
        val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        val action = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertFalse(action.contains("strokeActionAliases"))
        assertFalse(action.contains("isLegacyStrokeAliasOverride"))
        assertFalse(action.contains("return new String[]{\"S1_key_7\", \"S2_key_z\", \"S2_key_c\"}"))
        assertFalse(action.contains("return new String[]{\"S1_recycleview\", \"S1_key_7\""))
        assertFalse(action.contains("\"S1_recycleview\".equalsIgnoreCase(keyId) || \"S7_key_7\".equalsIgnoreCase(keyId)"))
        assertTrue(action.contains("\"S1_recycleview\".equalsIgnoreCase(keyId)"))
        assertTrue(action.contains("return \"S7_key_symbol\""))
        assertTrue(action.contains("static String normalizeKeyIdForKeyDisplay(String keyId)"))
        assertTrue(action.contains("normalized.startsWith(\"S3_key_\")"))
        assertTrue(action.contains("return normalized.replaceFirst(\"S3_key_\", \"S2_key_\")"))
        assertTrue(action.contains("private static String normalizeCommonFunctionKeyForDisplay(String keyId)"))
        assertTrue(action.contains("return \"S2_key_delete\""))
        assertTrue(action.contains("return \"S2_key_search\""))
        assertTrue(action.contains("return \"S2_key_space\""))
        assertTrue(action.contains("if (keyId != null && \"S1_recycleview\".equalsIgnoreCase(keyId))"))
        assertTrue(action.contains("if (keyId != null && \"S7_recycleview\".equalsIgnoreCase(keyId))"))
        assertTrue(action.contains("return \"S1_recycleview\""))
        assertTrue(action.contains("KEY_KEY_DISPLAY_MODE_PREFIX + normalizeKeyIdForKeyDisplay(keyId)"))
        assertTrue(action.contains("private static boolean isSupportedKeyDisplayKey(String keyId)"))
        assertTrue(action.contains("if (!isSupportedKeyDisplayKey(keyId)) return false;"))
        assertTrue(settings.contains("\"S7_key_symbol\" -> \"S1_key_7\""))
        assertFalse(settings.contains("\"S7_key_symbol\" -> \"S1_recycleview\""))
        assertTrue(settings.contains("var keyDisplaySelectedKeyId by rememberSaveable { mutableStateOf(\"S2_key_a\") }"))
        assertTrue(settings.contains("var keyDisplayColorSelectedKeyId by rememberSaveable { mutableStateOf(\"S2_key_a\") }"))
        assertTrue(settings.contains("var keyLayoutSelectedKeyId by rememberSaveable { mutableStateOf(\"S2_key_a\") }"))
        assertTrue(settings.contains("keyChoice(\"S1_key_1\", \"@#\", \"九键符号键\")"))
        assertTrue(settings.contains("keyChoice(\"S1_recycleview\", \"符号栏\", \"九键左侧符号栏\", 1f)"))
        assertTrue(settings.contains("keyDisplayQwertyRows(\"S2\", \"同结构字母区\", includeNumberRow = false)"))
        assertTrue(settings.contains("keyChoice(\"S2_key_return\", \"返回键\", \"功能键\""))
        assertFalse(settings.contains("KeyDisplayLayoutTab(\"双拼\""))
        assertFalse(settings.contains("KeyDisplayLayoutTab(\"五笔\""))
        assertFalse(settings.contains("headlineContent = { M3Text(\"目标按键\""))
        assertFalse(settings.contains("keyMenuExpanded"))
        assertTrue(hooks.contains("\"删除\", \"删除键\", \"delete\", \"del\", \"backspace\" -> return \"S2_key_delete\""))
        assertTrue(hooks.contains("\"搜索\", \"搜索键\", \"search\" -> return \"S2_key_search\""))
        assertTrue(hooks.contains("\"space\", \"空格\", \"空格键\" -> return \"S2_key_space\""))
        assertTrue(hooks.contains("Diagnostic: punctuation Canvas text offset disabled for keyboard frame performance"))
        assertFalse(hooks.contains("PunctuationOffsetPolicy.applyOffset(args, method, context, text)"))
        assertFalse(hooks.contains("punctuationOffsetContext.set(context)"))
        assertFalse(hooks.contains("hookAllMethods(Canvas::class.java"))
    }

    @Test
    fun customKeyDisplayIconUsesSharedImageCacheAndSkipsAbstractHoverHooks() {
        val hooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
        val cache = File("src/main/java/com/kevcore/wetyper/SwipeImageCache.kt").readText()
        val action = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val policy = File("src/main/java/com/kevcore/wetyper/KeyDisplayCustomizationPolicy.kt").readText()
        assertTrue(hooks.contains("fun hookKeyDisplayCustomizationResources()"))
        assertTrue(hooks.contains("Resources::class.java.getMethod("))
        assertTrue(hooks.contains("\"getIdentifier\""))
        assertTrue(hooks.contains("private val keyDisplayVirtualIconByName = ConcurrentHashMap<String, KeyDisplayIconConfig>()"))
        assertTrue(hooks.contains("private val keyDisplayDrawableCache = object : LruCache<String, Drawable>"))
        assertTrue(hooks.contains("private val keyDisplayIconConfigCache = ConcurrentHashMap<String, KeyDisplayIconConfig>()"))
        assertTrue(hooks.contains("private val numberSwitchPaintTargets"))
        assertTrue(hooks.contains("fun clearLightweightRuntimeCaches()"))
        assertTrue(hooks.contains("numberSwitchPaintTargets.clear()"))
        assertTrue(hooks.contains("refreshKeyDisplayVirtualIconRegistry()"))
        assertTrue(hooks.contains("normalizeKeyDisplayVirtualResourceLookupName"))
        assertTrue(hooks.contains("resolveCustomKeyDisplayIconConfig(replacement)"))
        assertTrue(hooks.contains("private val keyDisplayIconByNormalizedKey = ConcurrentHashMap<String, KeyDisplayIconConfig>()"))
        assertTrue(hooks.contains("ensureKeyDisplayVirtualIconRegistryFresh()"))
        assertFalse(hooks.contains("keyDisplayVirtualIconLastCheckMs"))
        assertTrue(hooks.contains("keyDisplayVirtualIconSnapshotSignature = signature"))
        assertTrue(hooks.contains("if (replacement.hasCustomIcon) resolveCustomKeyDisplayIconConfig(replacement)"))
        assertTrue(hooks.contains("ensureKeyDisplayVirtualIconRegistryFresh()\n                return keyDisplayIconByNormalizedKey"))
        assertTrue(hooks.contains("cachedCustomKeyDisplayIconConfig(keyId)"))
        assertTrue(hooks.contains("val iconConfig = keyDisplayIconByNormalizedKey[cacheKey] ?: return null"))
        assertTrue(hooks.contains("resourceRef = \"@drawable/\$resourceName\""))
        assertTrue(hooks.contains("putRepeatedString(node, \"imgSrc\", iconConfig.resourceRef)"))
        assertTrue(hooks.contains("putRepeatedString(node, \"imgSrcPressed\", iconConfig.resourceRef)"))
        assertTrue(hooks.contains("File(context.filesDir, \"key_display_icons\")"))
        assertTrue(hooks.contains("private fun keyDisplayIconSourceForGetter(getter: Method, iconConfig: KeyDisplayIconConfig): String"))
        assertTrue(hooks.contains("\"path\" in name || \"file\" in name || name == \"n\" -> iconConfig.path"))
        assertTrue(hooks.contains("\"name\" in name || name == \"m\" -> iconConfig.resourceName"))
        assertTrue(hooks.contains("else -> iconConfig.resourceRef"))
        assertTrue(hooks.contains("Base64.decode(data, Base64.DEFAULT)"))
        assertTrue(hooks.contains("if (result.animated)"))
        val imeButtonHook = hooks.substringAfter("private fun hookImeButtonFloatTextAndLongPressByFeature()")
            .substringBefore("private fun hookMoreSymbolUtilByFeature")
        val mainGetterHook = imeButtonHook.substringAfter("mainGetter.hookAfter")
            .substringBefore("drawerTypeGetters.forEach")
        assertFalse(mainGetterHook.contains("resolveCustomKeyDisplayIconConfig(replacement)"))
        assertTrue(hooks.contains("ModernActionSettings.isKeyDisplayCustomizationActive()"))
        assertTrue(hooks.contains("hookBefore(::replaceDrawable)"))
        assertFalse(hooks.contains("button.overlay.add(overlay)"))
        assertFalse(hooks.contains("private class KeyDisplayIconOverlay"))
        assertFalse(hooks.contains("mayHaveCustomKeyDisplayIcon"))
        assertTrue(cache.contains("ImageType.VECTOR_XML"))
        assertTrue(cache.contains("private val failedKeys"))
        assertTrue(cache.contains("rootName != \"vector\""))
        assertTrue(hooks.contains("!Modifier.isAbstract(method.modifiers)"))
        assertTrue(hooks.contains("!Modifier.isNative(method.modifiers)"))
        assertTrue(hooks.contains("!method.isSynthetic"))
        assertTrue(action.contains("KEY_KEY_DISPLAY_CUSTOM_ICON_DATA_PREFIX"))
        assertTrue(action.contains("getKeyDisplayCustomIconDataForHook"))
        assertTrue(action.contains("getKeyDisplayCustomIconExtForHook"))
        assertTrue(settings.contains("MAX_KEY_DISPLAY_ICON_BYTES"))
        assertTrue(settings.contains("\"*/*\""))
        assertTrue(settings.contains("sniffKeyDisplayIconExtension"))
        assertFalse(settings.contains("Intent.EXTRA_MIME_TYPES, mimeTypes"))
        assertTrue(settings.contains("putExtra("))
        assertTrue(settings.contains("Intent.EXTRA_MIME_TYPES,"))
        assertTrue(settings.contains("\"image/svg+xml\""))
        assertTrue(settings.contains("\"application/xml\""))
        assertTrue(settings.contains("\"image/*\""))
        assertTrue(settings.contains("sniffKeyDisplayIconExtension"))
        assertTrue(settings.contains("head.startsWith(\"<svg\") || head.contains(\"<svg\")"))
        assertTrue(settings.contains("head.startsWith(\"<vector\")"))
        assertTrue(settings.contains("Base64.encodeToString(iconBytes, Base64.NO_WRAP)"))
        assertTrue(settings.contains("var keyDisplayCustomIconData by remember(keyDisplaySelectedKeyId, actionResetToken)"))
        assertTrue(settings.contains("var keyDisplayCustomIconExt by remember(keyDisplaySelectedKeyId, actionResetToken)"))
        assertTrue(settings.contains("fun keyDisplayPreferenceKeyIds(keyId: String): List<String>"))
        assertTrue(settings.contains("putKeyDisplayColorForAllAliases(keyDisplayColorSelectedKeyId)"))
        assertTrue(settings.contains("putKeyDisplayReplacementForAllAliases(keyDisplaySelectedKeyId)"))
        assertTrue(settings.contains("KEY_KEY_LAYOUT_ENABLED"))
        assertTrue(settings.contains("KEY_KEY_LAYOUT_JSON"))
        assertTrue(settings.contains("KeyLayoutOpenDocumentContract"))
        assertTrue(settings.contains("copyKeyLayoutJsonFromUri"))
        assertTrue(settings.contains("sanitizeKeyLayoutJsonForPrefs"))
        assertTrue(settings.contains("KeyLayoutCustomizationPolicy.MAX_JSON_CHARS"))
        assertTrue(settings.contains("自定义键位布局"))
        assertTrue(hooks.contains("keyLayoutJsonPatchLogged"))
        assertTrue(hooks.contains("ModernActionSettings.hasKeyboardJsonPatchActive()"))
        assertTrue(hooks.contains("patchKeyLayoutCustomizationJson(assetPath, patched)"))
        assertTrue(settings.contains("remove(ActionConfig.keyDisplayCustomIconDataKey(alias))"))
        assertTrue(settings.contains("remove(ActionConfig.keyDisplayCustomIconExtKey(alias))"))
        assertTrue(settings.contains("keyDisplayCustomIconData = copied.data"))
        assertTrue(settings.contains("keyDisplayCustomIconExt = copied.extension"))
        assertTrue(policy.contains("customIconData: String = \"\""))
        assertTrue(policy.contains("customIconPath.isNotBlank() || customIconData.isNotBlank()"))
        assertTrue(hooks.contains("private fun normalizeKeyDisplayRuntimeKeyId(value: String?): String"))
        assertTrue(hooks.contains("\"send\" -> return \"S2_key_send\""))
        assertTrue(hooks.contains("if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return null"))
        assertTrue(hooks.contains("val cacheKey = normalizeKeyDisplayRuntimeKeyId(keyId)"))
        assertTrue(hooks.contains("fun semanticGetterScore(method: Method, semanticName: String): Int"))
        assertTrue(hooks.contains("semanticGetterScore(method, \"getImgSrc\")"))
    }

    @Test
    fun keyDisplayReplacementHotPathUsesSnapshotOnly() {
        val source = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
        val body = Regex(
            "fun keyDisplayReplacement\\(keyId: String\\?\\): KeyDisplayCustomizationPolicy\\.Replacement\\?[\\s\\S]*?\\n    fun isKeyDisplayCustomizationActive"
        ).find(source)?.value.orEmpty()
        assertTrue(body.contains("rawKeyId?.let { keyDisplayReplacementSnapshot[it]?.let { replacement -> return replacement } }"))
        assertTrue(body.contains("return keyDisplayReplacementSnapshot[normalizedKeyId]"))
        assertFalse(body.contains("getKeyDisplayModeForHook"))
        assertFalse(body.contains("getKeyDisplayTextForHook"))
        assertFalse(body.contains("getKeyDisplayIconForHook"))
        assertFalse(body.contains("getKeyDisplayCustomIconPathForHook"))
        assertFalse(body.contains("getKeyDisplayCustomIconDataForHook"))
        assertFalse(body.contains("getKeyDisplayCustomIconExtForHook"))
        assertTrue(source.contains("ActionConfig.keyDisplaySupportedKeyIdsForHook().forEach"))
    }

    @Test
    fun consolidatedKeyVisualCardKeepsFineGrainedGates() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val action = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        val runtime = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
        assertTrue(action.contains("KEY_KEY_DISPLAY_COLOR_ENABLED"))
        assertTrue(action.contains("static boolean isKeyDisplayColorEnabledForHook()"))
        assertTrue(action.contains("return getBooleanForHook(KEY_KEY_DISPLAY_COLOR_ENABLED, DEFAULT_KEY_DISPLAY_COLOR_ENABLED);"))
        assertTrue(action.contains("private static boolean hasChangedIntForHook(String key, int defaultValue)"))
        assertTrue(action.contains("static boolean hasKeyDisplayReplacementForHook(String keyId)"))
        assertTrue(action.contains("return getBooleanForHook(KEY_KEY_DISPLAY_ENABLED, DEFAULT_KEY_DISPLAY_ENABLED);"))
        assertTrue(runtime.contains("if (!ActionConfig.isKeyDisplayColorEnabledForHook())"))
        assertTrue(runtime.contains("keyDisplayColorSnapshot = emptyMap()"))
        assertTrue(runtime.contains("val snapshot = buildKeyDisplayReplacementSnapshot()"))
        assertTrue(runtime.contains("keyDisplayCustomizationEnabledCache = true"))
        assertTrue(runtime.contains("keyDisplayColorActiveCache = true"))
        assertFalse(runtime.contains("val enabled = snapshot.isNotEmpty()"))
        assertTrue(settings.contains("var keyDisplayColorEnabled by remember"))
        assertTrue(settings.contains("fun SharedPreferences.Editor.putFeatureGate("))
        assertFalse(settings.contains("fun SharedPreferences.Editor.putFeatureGateForDiff("))
        assertFalse(settings.contains("currentKeyDisplayReplacementChanged()"))
        assertFalse(settings.contains("currentKeyDisplayColorChanged()"))
        assertTrue(settings.contains("ActionConfig.KEY_KEY_DISPLAY_COLOR_ENABLED,"))
        assertTrue(settings.contains("title = \"文本/图标替换\""))
        assertTrue(settings.contains("title = \"单键颜色覆盖\""))
        assertTrue(settings.contains("title = \"符号栏微调\""))
        assertTrue(settings.contains("title = \"布局互换\""))
        val colorGroup = settings.substringAfter("title = \"键帽色彩与边框\"")
            .substringBefore("title = \"单键显示\"")
        assertTrue(colorGroup.contains("KeyDisplayColorEditorCard("))
        assertTrue(colorGroup.contains("ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_COLOR, \"搜索键背景\""))
        assertTrue(colorGroup.contains("ActionConfig.KEY_UI_DARK_SEARCH_KEY_COLOR, \"搜索键背景\""))
        val keyVisualGroup = settings.substringAfter("modifier = Modifier.searchCardAnchor(\"appearance-key-display\")")
            .substringBefore("title = \"候选栏\"")
        listOf(
            "KeyDisplayVisualEditorCard(",
            "PunctuationOffsetCard("
        ).forEach { assertTrue("missing visual editor block: $it", keyVisualGroup.contains(it)) }
        assertFalse(keyVisualGroup.contains("KeyDisplayColorEditorCard("))
        assertFalse(keyVisualGroup.contains("KeySwapLayoutEditorCard("))
        val quickLayoutGroup = settings.substringAfter("Section(\"键位布局互换\"")
            .substringBefore("})\n                            }\n                            1 ->")
        assertTrue(quickLayoutGroup.contains("KeySwapLayoutEditorCard("))
        listOf(
            "private fun KeyDisplayVisualEditorCard(",
            "private fun KeyDisplayColorEditorCard(",
            "private fun PunctuationOffsetCard(",
            "private fun KeySwapLayoutEditorCard(",
            "private fun KeySwapLayoutMap(",
            "private fun KeyPreviewKeyboard("
        ).forEach { assertTrue("missing visual preview function: $it", settings.contains(it)) }
        listOf(
            "private fun KeyDisplayAndPunctuationOffsetCard(",
            "private fun KeyDisplayInlineEditor(",
            "private fun KeyDisplayCurrentKeyLine(",
            "private fun KeyLayoutVisualEditorControls(",
            "private fun KeyLayoutPatchTextField(",
            "private fun KeyDisplayEditDialog("
        ).forEach { assertFalse("stale visual editor remained: $it", settings.contains(it)) }
        val visualCard = settings.substringAfter("private fun KeyDisplayVisualEditorCard(")
            .substringBefore("@Composable\nprivate fun KeyDisplayColorEditorCard(")
        assertTrue(visualCard.contains("TaskSwitchLine("))
        assertTrue(visualCard.contains("KeyDisplayKeyboardMap("))
        assertTrue(visualCard.contains("KeyDisplayReplacementEditor("))
        assertTrue(visualCard.contains("showReplacementPreview = displayEnabled"))
        assertFalse(visualCard.contains("CompactLightDarkToggle("))
        assertFalse(visualCard.contains("KeyDisplayColorChip("))
        val colorCard = settings.substringAfter("private fun KeyDisplayColorEditorCard(")
            .substringBefore("@Composable\nprivate fun PunctuationOffsetCard(")
        assertTrue(colorCard.contains("CompactLightDarkToggle("))
        assertTrue(colorCard.contains("showReplacementPreview = false"))
        assertTrue(colorCard.contains("alpha(if (colorEnabled) 1f else 0.56f)"))
        assertTrue(colorCard.contains("KeyDisplayColorChip(\"按键背景色\""))
        assertTrue(colorCard.contains("KeyDisplayColorChip(\"按下反馈色\""))
        assertTrue(colorCard.contains("KeyDisplayColorChip(\"按键文本色\""))
        assertFalse(settings.contains("private fun KeyDisplayReplacementCard("))
        assertFalse(settings.contains("private fun KeyDisplayColorCard("))
        val layoutCard = settings.substringAfter("private fun KeySwapLayoutEditorCard(")
            .substringBefore("private fun keyDisplayReplacementPreviewText")
        assertTrue(layoutCard.contains("summary = \"自定义键位布局：拖动两个键生成预览，点应用后写入；开关只控制应用\""))
        assertTrue(layoutCard.contains("onUseSelectedAsSource = {"))
        assertTrue(layoutCard.contains("onClearSource = {"))
        assertTrue(layoutCard.contains("if (source == null) {\n                        pendingSwap = null"))
        assertTrue(layoutCard.contains("stageSwap(layoutScope, source, target, confirmImmediately = false)"))
        assertFalse(layoutCard.contains("confirmImmediately = true"))
        assertTrue(settings.contains("private fun KeySwapStatusPill("))
        assertTrue(settings.contains("private fun KeySwapStatusAction("))
        assertTrue(settings.contains("private fun KeySwapLayoutUtilityRow("))
        assertTrue(layoutCard.contains("KeySwapLayoutUtilityRow("))
        assertFalse(layoutCard.contains("TaskActionButton("))
        assertTrue(settings.contains("当前只是预览，应用后才保存"))
        val savedPairChip = settings.substringAfter("private fun KeySwapSavedPairChip(")
            .substringBefore("@Composable\nprivate fun KeyPreviewKeyboard(")
        assertTrue(savedPairChip.contains("contentDescription = \"移除互换\""))
        assertTrue(savedPairChip.contains(".size(24.dp)"))
        assertTrue(savedPairChip.contains(".settingsNoRippleClickable(onClick = onRemove)"))
        assertTrue(settings.contains("KEY_LAYOUT_SWAP_VISIBLE_LIMIT"))
        assertTrue(settings.contains("keyLayoutPreviewSwaps(swaps, pendingPair)"))
        assertTrue(settings.contains("KeySwapSavedPairsFlow(swaps, colors, onRemoveSwap)"))
        assertTrue(settings.contains("swaps.takeLast(KEY_LAYOUT_SWAP_VISIBLE_LIMIT).asReversed()"))
        assertTrue(settings.contains("KEY_PREVIEW_DROP_HIT_INSET_FRACTION"))
        assertTrue(settings.contains("KEY_PREVIEW_DRAG_SLOP_MULTIPLIER"))
        assertTrue(settings.contains("keyPreviewHitTest(keyBounds, releaseRoot, excludedKeyId = source)"))
        assertTrue(settings.contains("bounds.containsOffsetWithInset(rootPosition, KEY_PREVIEW_DROP_HIT_INSET_FRACTION)"))
        assertTrue(settings.contains("viewConfiguration.touchSlop * KEY_PREVIEW_DRAG_SLOP_MULTIPLIER"))
        assertTrue(settings.contains("sideRail = currentTab.sideRail"))
        assertTrue(settings.contains("keyPreviewHitTest(keyBounds, hoverRoot, excludedKeyId = source)"))
        assertTrue(settings.contains("targetKeyId = hoverTarget"))
        assertTrue(settings.contains("dragPosition = latestPosition"))
        assertTrue(settings.contains("KeyPreviewDragShadow("))
        assertTrue(settings.contains("KeyboardPreviewFrameChrome("))
        val keyPreviewBody = settings.substringAfter("private fun KeyPreviewKeyboard(")
            .substringBefore("private data class KeyPreviewDragState(")
        assertTrue(keyPreviewBody.contains("LinkedHashMap<String, Rect>()"))
        assertFalse(keyPreviewBody.contains("mutableStateMapOf<String, Rect>()"))
        assertFalse(keyPreviewBody.contains("KeyPreviewDragState(normalized, dragging = false)"))
        assertTrue(keyPreviewBody.contains("Modifier.pointerInput(rows, sideRail, keyboardRootOffset"))
        assertTrue(keyPreviewBody.contains("keyBounds = keyBounds"))
        val colorSaveBody = settings.substringAfter("fun SharedPreferences.Editor.putKeyDisplayColorForAllAliases")
            .substringBefore("fun SharedPreferences.Editor.putKeyDisplayReplacementForAllAliases")
        assertTrue(colorSaveBody.contains("putIntOrRemoveDefault("))
        assertFalse(colorSaveBody.contains("remove(ActionConfig.keyDisplayModeKey(alias))"))
        val saveBody = settings.substringAfter("fun SharedPreferences.Editor.putKeyDisplayReplacementForAllAliases")
            .substringBefore("fun performSettingsSave")
        assertTrue(saveBody.contains("remove(ActionConfig.keyDisplayModeKey(alias))"))
        assertFalse(saveBody.contains("putIntOrRemoveDefault("))
        assertTrue(saveBody.contains("putString(ActionConfig.keyDisplayModeKey(alias), KeyDisplayCustomizationPolicy.Mode.Text.id)"))
        assertTrue(saveBody.contains("putString(ActionConfig.keyDisplayTextKey(alias), cleanText)"))
        assertFalse(saveBody.contains("if (keyDisplayEnabled)"))
    }
}

// Source: AppearanceSettingPropagationContractTest.kt
class AppearanceSettingPropagationContractTest {
    private val root = File("src/main/java")
    private fun source(path: String): String {
        val direct = File(root, path)
        if (direct.exists()) return direct.readText()
        return File(
            root,
            path
                .replace("com/xposed/wetypehook/wetype/hook/WeType", "com/xposed/wetypehook/wetyper/hook/Wetyper")
                .replace("com/xposed/wetypehook/wetype/settings/WeType", "com/xposed/wetypehook/wetyper/settings/Wetyper")
        ).readText()
    }

    @Test
    fun pressedKeyColorSettingsAreRegisteredAndUsedByRuntimeRoles() {
        val groups = source("com/xposed/wetypehook/wetyper/settings/WetyperAppearanceColorGroups.kt")
        val settings = source("com/kmodules/wxswipe/SettingsActivity.kt")
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val runtime = source("com/kevcore/wetyper/ImeActionKeyColorRuntime.kt")

        listOf(
            "LIGHT_KEY_PRESSED_COLOR_GROUP_ID = \"key_pressed_light\"",
            "DARK_KEY_PRESSED_COLOR_GROUP_ID = \"key_pressed_dark\"",
            "LIGHT_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID = \"function_key_pressed_light\"",
            "DARK_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID = \"function_key_pressed_dark\"",
            "LIGHT_SEARCH_KEY_PRESSED_COLOR_GROUP_ID = \"search_key_pressed_light\"",
            "DARK_SEARCH_KEY_PRESSED_COLOR_GROUP_ID = \"search_key_pressed_dark\"",
            "LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID = \"send_key_pressed_light\"",
            "DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID = \"send_key_pressed_dark\"",
            "id = LIGHT_KEY_PRESSED_COLOR_GROUP_ID",
            "id = DARK_KEY_PRESSED_COLOR_GROUP_ID",
            "id = LIGHT_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID",
            "id = DARK_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID",
            "id = LIGHT_SEARCH_KEY_PRESSED_COLOR_GROUP_ID",
            "id = DARK_SEARCH_KEY_PRESSED_COLOR_GROUP_ID",
            "id = LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID",
            "id = DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID"
        ).forEach { assertTrue(groups.contains(it)) }

        listOf(
            "appearance_color_key_pressed_light",
            "appearance_color_key_pressed_dark",
            "appearance_color_function_key_pressed_light",
            "appearance_color_function_key_pressed_dark",
            "appearance_color_search_key_pressed_light",
            "appearance_color_search_key_pressed_dark",
            "appearance_color_send_key_pressed_light",
            "appearance_color_send_key_pressed_dark"
        ).forEach { assertTrue(settings.contains(it)) }

        assertTrue(hooks.contains("KeyAttrRole.NormalPressed -> return resolvePressedKeyFillColor(resources, normal = true)"))
        assertTrue(hooks.contains("KeyAttrRole.FunctionPressed -> return resolvePressedKeyFillColor(resources, normal = false)"))
        assertTrue(hooks.contains("KeyAttrRole.ActionPressed -> return ImeActionKeyColorRuntime.colors(resources).pressed"))
        assertTrue(runtime.contains("fun normalKeyPressedColor"))
        assertTrue(runtime.contains("fun functionKeyPressedColor"))
        assertTrue(runtime.contains("fun actionKeyPressedColor"))
        assertTrue(runtime.contains("ImeActionKeyRolePolicy.Role.SEARCH,"))
        assertTrue(runtime.contains("ImeActionKeyRolePolicy.Role.SEND -> Colors("))
    }

    @Test
    fun keyCornerAndOpacitySettingsUseReferenceProjectOwners() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val runtime = source("com/kevcore/wetyper/ImeActionKeyColorRuntime.kt")
        val settings = source("com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt")

        val cornerHook = hooks.substringAfter("fun hookKeyboardKeyCorner()")
            .substringBefore("fun hookFloatingKeyPopupCorner()")
        assertTrue(cornerHook.contains("resolveKeyDataBgCornerGetter()"))
        assertTrue(cornerHook.contains("bgCornerGetter.hookAfter"))
        assertTrue(cornerHook.contains("resolveKeyboardKeyCornerDesignRadius()"))
        assertTrue(cornerHook.contains("hookT9SymbolRailFinalCorner()"))
        assertTrue(cornerHook.contains("method.name == \"getBgCorner\""))
        assertTrue(cornerHook.contains("resolveKotlinPropertyGetter(this, \"bgCorner\")"))
        assertFalse(cornerHook.contains("isT9SymbolRailButton(param.thisObject"))
        assertTrue(cornerHook.contains("param.result = resolveKeyboardKeyVisualCornerPx()"))
        assertTrue(cornerHook.contains("every layout,"))
        assertTrue(hooks.contains("t9SymbolRailButtonCache"))
        assertTrue(hooks.contains("cachedKeyboardKeyCornerPx"))
        assertTrue(hooks.contains("cachedKeyboardKeyCornerPx = UNRESOLVED_KEY_CORNER_PX"))
        assertTrue(hooks.contains("cachedKeyboardKeyVisualCornerPx"))
        assertTrue(hooks.contains("cachedKeyboardKeyVisualCornerPx = UNRESOLVED_KEY_CORNER_PX"))
        assertTrue(hooks.contains("resolveImeButtonMainTextPreferred(button)"))
        assertTrue(hooks.contains("resolveImeButtonSemanticKeyIdPreferred(button)"))
        assertTrue(hooks.contains("resolveImeButtonObfuscatedKeyIdFallback(button)"))
        assertTrue(hooks.contains("private fun isT9SymbolRailMainText(value: String?): Boolean"))
        assertTrue(hooks.contains("private fun isT9SymbolRailSemanticId(value: String?): Boolean"))
        assertTrue(hooks.contains("private fun isT9SymbolRailFallbackId(value: String?, owner: View): Boolean"))
        assertTrue(hooks.contains("private fun isOrdinaryT9SevenKeyId(value: String?): Boolean"))
        assertTrue(hooks.contains("configuredKeyIdForMainText(main.orEmpty()) == \"S1_key_7\""))
        assertTrue(hooks.contains("if (isOrdinaryT9SevenKeyId(semantic)) return false"))
        assertTrue(hooks.contains("normalized == \"s1_recycleview\""))
        assertTrue(hooks.contains("normalized == \"symbol\""))
        assertTrue(hooks.contains("normalized == \"s1_recycleview\""))
        assertTrue(hooks.contains("normalized == \"s7_key_symbol\""))
        assertTrue(hooks.contains("if (!isOrdinaryT9SevenKeyId(value)) return false"))
        assertTrue(hooks.contains("value.equals(\"S1_recycleview\", ignoreCase = true) -> \"S1_recycleview\""))
        assertTrue(hooks.contains("\"PQRS\" -> \"S1_key_7\""))
        assertTrue(hooks.contains("owner.javaClass.name.contains(\"StrokeT9Keyboard\")"))
        assertTrue(hooks.contains("KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardClass"))
        assertTrue(hooks.contains("clazz.name in semanticClassNames || isPotentialSemanticDividerDrawerClass(clazz)"))
        assertFalse(hooks.contains("T9_SYMBOL_RAIL_OWNER_CLASSES"))
        assertTrue(hooks.contains("t9SymbolRailButtonCache[button] = true"))
        assertTrue(hooks.contains("private fun resolveKeyDataBgCornerGetter(): Method?"))
        assertTrue(hooks.contains("resolveKotlinPropertyGetter(this, \"bgCorner\")"))
        assertTrue(hooks.contains("hostDexClassNames(\"\$WETYPE_KEYBOARD_SELFDRAW_PREFIX\")"))
        assertFalse(cornerHook.contains("hookAllConstructors"))
        assertFalse(cornerHook.contains("setBgCorner"))
        assertFalse(hooks.contains("findKeyDataBgCornerField"))

        assertTrue(runtime.contains("WeTypeSettings.resolveKeyFillAlphaXposed()"))
        assertTrue(settings.contains("fun resolveKeyFillAlphaXposed("))
        assertTrue(settings.contains("KEY_TOOLBAR_ICON_BG_OPACITY_UI"))
        assertTrue(settings.contains("resolveLegacyToolbarBackgroundAlphaXposed()"))
        assertTrue(settings.contains("Color.alpha(color) * opacity / 255f"))
    }

    @Test
    fun keyColorsCoverThemeResolutionAndFinalImeButtonCacheThenReloadViews() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val reload = source("com/kevcore/wetyper/ModernConfigReloadHooks.kt")
        val colorHook = hooks.substringAfter("fun hookSelfDrawKeyColors()")
            .substringBefore("/** Verified single-int border funnel")

        assertTrue(colorHook.contains("Resources.Theme::class.java.getMethod("))
        assertTrue(colorHook.contains("\"resolveAttribute\""))
        assertTrue(colorHook.contains("resolveKeyReplacement(theme.resources, role)"))
        assertTrue(colorHook.contains("applyColorToTypedValue(outValue, replacement)"))
        assertTrue(colorHook.contains("hookFinalImeButtonFillColor()"))
        assertTrue(colorHook.contains("private fun hookFinalImeButtonFillColor()"))
        assertTrue(colorHook.contains("resolveSelfDrawButtonClass()"))
        assertTrue(colorHook.contains("getter=\${bgColorGetter.name}"))
        assertTrue(colorHook.contains("setter=\${bgColorSetter?.name ?: \"none\"}"))
        assertTrue(colorHook.contains("imeButtonFillRoleCache"))
        assertTrue(colorHook.contains("resolveImeButtonFillSnapshot("))
        assertTrue(colorHook.contains("private fun refreshImeButtonFillSnapshot("))
        assertTrue(colorHook.contains("imeButtonFillRoleCache[button] = snapshot"))
        assertTrue(hooks.contains("private data class ImeButtonFillSnapshot(val role: KeyAttrRole?, val keyId: String?)"))
        assertTrue(colorHook.contains("readKeyDataIdForDisplayColor(keyData)"))
        assertTrue(colorHook.contains("resolveKeyDisplayFillReplacement(resources, it)"))
        assertTrue(colorHook.contains("ModernActionSettings.keyDisplayColors(keyId)"))
        assertTrue(colorHook.contains("method.name in setOf(\"setBgColor\", \"w0\")"))
        assertTrue(colorHook.contains("bgColorSetter?.hookAfter"))
        assertTrue(colorHook.contains("if (originalColor == Color.TRANSPARENT) return@hookAfter"))
        assertTrue(colorHook.contains("recordImeButtonFillDiagnostic("))
        assertTrue(colorHook.contains("resolveKeyReplacement(resources, role)"))
        assertTrue(colorHook.contains("\"white\" in semantic -> KeyAttrRole.NormalFill"))
        assertTrue(colorHook.contains("\"grey\" in semantic || \"gray\" in semantic"))
        assertFalse(colorHook.contains("ImeButtonFillRoleSnapshot"))
        assertFalse(hooks.contains("hookKeyColorValueAccess"))
        assertFalse(hooks.contains("hookKeyThemeStyledAttributes"))
        assertFalse(hooks.contains("FinalKeyRole"))
        assertTrue(reload.contains("WeTypeResourceHooks.refreshImeActionKeyColors"))
        assertTrue(reload.contains("registeredService?.window?.window?.decorView"))
    }

    @Test
    fun everySelfDrawFillRoleUsesConfiguredKeyOpacity() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val resolver = hooks.substringAfter("private fun resolveKeyColor(resources: Resources, role: KeyAttrRole)")
            .substringBefore("private fun resolvePressedKeyFillColor")
        assertTrue(resolver.contains("KeyAttrRole.NormalFill"))
        assertTrue(resolver.contains("KeyAttrRole.FunctionFill"))
        assertTrue(resolver.contains("KeyAttrRole.ActionFill"))
        assertTrue(resolver.contains("ImeActionKeyColorRuntime.applyConfiguredFillAlpha(resolved)"))
    }

    @Test
    fun staticSendResourcesStayDedicatedAndAccentResourcesKeepActionColor() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val colorHook = hooks.substringAfter("fun hookSelfDrawKeyColors()")
            .substringBefore("/** Verified single-int border funnel")

        assertTrue(colorHook.contains("\"ime_color_btn_white_bg\" to KeyAttrRole.NormalFill"))
        assertTrue(colorHook.contains("\"ime_color_btn_grey_bg\" to KeyAttrRole.FunctionFill"))
        assertTrue(colorHook.contains("\"ime_color_btn_green_bg\" to KeyAttrRole.ActionFill"))
        assertTrue(colorHook.contains("\"ime_color_btn_brand_bg\" to KeyAttrRole.ActionFill"))
        assertTrue(colorHook.contains("\"ime_color_btn_theme_bg\" to KeyAttrRole.ActionFill"))
        assertTrue(colorHook.contains("\"ime_color_btn_send_bg\" to KeyAttrRole.ActionFill"))
        assertTrue(colorHook.contains("\"search\" in semantic -> KeyAttrRole.ActionFill"))
        assertTrue(colorHook.contains("\"ime_color_btn_send_press\" to KeyAttrRole.ActionPressed"))
        assertTrue(colorHook.contains("\"ime_key_send_pressed_mask_color\" to KeyAttrRole.ActionPressed"))
        assertTrue(colorHook.contains("\"ime_key_green_color\" to KeyAttrRole.ActionFill"))
        assertTrue(colorHook.contains("\"ime_key_send_color\" to KeyAttrRole.ActionFill"))
        assertTrue(colorHook.contains("\"ime_key_send_press_color\" to KeyAttrRole.ActionPressed"))
        assertTrue(colorHook.contains("\"ime_key_send_pressed_color\" to KeyAttrRole.ActionPressed"))
        assertFalse(colorHook.contains("KeyAttrRole.SendFill"))
        assertFalse(colorHook.contains("KeyAttrRole.SearchFill"))
        assertTrue(hooks.contains("\"send\" in semantic -> KeyAttrRole.ActionFill"))
        assertTrue(hooks.contains("listOf(\"green\", \"brand\", \"theme\").any(semantic::contains) -> KeyAttrRole.ActionFill"))
        assertFalse(hooks.contains("\"ime_color_btn_enter_bg\" to KeyAttrRole.SendFill"))
        assertFalse(hooks.contains("\"ime_color_btn_enter_bg\" to KeyAttrRole.FunctionFill"))
        assertTrue(hooks.contains("\"ime_color_btn_enter_bg\" to KeyAttrRole.ActionFill"))
    }

    @Test
    fun selfDrawButtonUsesCachedStructuralResolutionAcrossHostVersions() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val resolver = hooks.substringAfter("private fun resolveSelfDrawButtonClass()")
            .substringBefore("fun refreshImeActionKeyColors(")
        assertTrue(hooks.contains("private var selfDrawButtonClassResolutionAttempted = false"))
        assertTrue(hooks.contains("private var resolvedSelfDrawButtonClass: Class<*>? = null"))
        assertTrue(resolver.contains("if (selfDrawButtonClassResolutionAttempted) return resolvedSelfDrawButtonClass"))
        assertTrue(resolver.contains("findSelfDrawButtonClassByFeature"))
        assertTrue(resolver.contains("WETYPE_KEYBOARD_SELFDRAW_PREFIX"))
        assertTrue(resolver.contains("loadClassOrNull(KEY_DATA_CLASS, classLoader)"))
        assertTrue(resolver.contains("keyDataClass.isAssignableFrom(it.returnType)"))
        assertTrue(resolver.contains("View::class.java.isAssignableFrom(it.returnType)"))
        assertTrue(resolver.contains("it.returnType == String::class.java"))
        assertTrue(resolver.contains("intGetters.size >= 8"))
        assertTrue(resolver.contains("colorGetterEvidence >= 3"))
        assertTrue(resolver.contains("Ambiguous known ImeButton classes"))
        assertTrue(resolver.contains("Ambiguous structural ImeButton classes"))
        assertFalse(resolver.contains("versionName"))
        assertFalse(resolver.contains("versionCode"))
        assertTrue(
            hooks.substringAfter("private fun hookImeButtonFloatTextAndLongPressByFeature()")
                .substringBefore("private fun hookUpperSlidePreviewTextByFeature")
                .contains("resolveSelfDrawButtonClass()")
        )
    }
}

// Source: KeySurfaceSingleOwnerContractTest.kt
class KeySurfaceSingleOwnerContractTest {
    private val hookSource = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()
    private val settingsSource = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test
    fun normalFillUsesHostColorLayerWithoutSecondBackgroundDrawable() {
        val resolver = hookSource.substringAfter("private fun resolveKeyReplacement(")
            .substringBefore("private fun isDarkMode(")
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Fill"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.PressedFill"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Shadow"))
        assertTrue(resolver.contains("!ModernActionSettings.isAppearanceEnabled()"))
        assertTrue(resolver.contains("!WeTypeSettings.isAppearanceEnabledXposed()"))
        assertTrue(resolver.contains("!isKeyReplacementSectionEnabled(layer)"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Fill,"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.PressedFill,"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Shadow -> ModernActionSettings.isKeyToolbarAppearanceEnabled()"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Border -> ModernActionSettings.isColorBorderAppearanceEnabled()"))
        assertTrue(resolver.contains("if (!KeySurfaceOwnershipPolicy.shouldOverrideHostColor(layer)) return null"))
        assertTrue(resolver.contains("configured fill alpha works"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Border"))
        assertTrue(resolver.contains("layer == KeySurfaceOwnershipPolicy.Layer.Shadow -> resolveKeyShadowColor(resources, role)"))
        assertTrue(resolver.contains("resolveKeyColor(resources, role)"))
        assertTrue(resolver.contains("return resolved"))
        assertFalse(hookSource.contains("normalizeTransparentKeyColorForHost"))
    }
    @Test
    fun settingsUseOneVisualKeyDisplayOwnerForPerKeyColorTextAndIcon() {
        val group = settingsSource.substringAfter("title = \"键帽色彩与边框\"")
            .substringBefore("title = \"单键显示\"")
        listOf(
            "ActionConfig.KEY_UI_LIGHT_KEY_COLOR, \"普通键背景\"",
            "ActionConfig.KEY_UI_DARK_KEY_COLOR, \"普通键背景\"",
            "ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, \"功能键背景\"",
            "ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, \"功能键背景\"",
            "ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_COLOR, \"搜索键背景\"",
            "ActionConfig.KEY_UI_DARK_SEARCH_KEY_COLOR, \"搜索键背景\"",
            "ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, \"动作键背景\"",
            "ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, \"动作键背景\"",
            "ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, \"普通键按下色\"",
            "ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, \"普通键按下色\"",
            "ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, \"键帽边框\"",
            "ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, \"键帽边框\"",
            "ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, \"普通键阴影\"",
            "ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, \"普通键阴影\""
        ).forEach { assertTrue("missing key color setting: $it", group.contains(it)) }
        assertFalse(group.contains("普通键前景"))
        assertFalse(group.contains("功能键前景"))
        assertFalse(group.contains("发送/回车前景"))
        assertFalse(group.contains("按键文字与图标"))
        assertTrue(group.contains("KeyDisplayColorEditorCard("))
        assertTrue(group.contains("单键颜色覆盖"))
        assertTrue(group.contains("selectedKeyId = keyDisplayColorSelectedKeyId"))
        assertTrue(group.contains("onSelectedKeyChange = { keyDisplayColorSelectedKeyId = it }"))
        val keyDisplayGroup = settingsSource.substringAfter("modifier = Modifier.searchCardAnchor(\"appearance-key-display\")")
            .substringBefore("title = \"候选栏\"")
        assertTrue(keyDisplayGroup.contains("文本/图标替换、符号栏微调"))
        assertTrue(keyDisplayGroup.contains("KeyDisplayVisualEditorCard("))
        assertTrue(keyDisplayGroup.contains("PunctuationOffsetCard("))
        assertFalse(keyDisplayGroup.contains("KeyDisplayColorEditorCard("))
        assertFalse(keyDisplayGroup.contains("KeySwapLayoutEditorCard("))
        assertTrue(settingsSource.contains("KeyDisplayKeyboardMap("))
        assertTrue(settingsSource.contains("KeySwapLayoutMap("))
        assertTrue(settingsSource.contains("KeyPreviewKeyboard("))
        val keyLayoutGroup = settingsSource.substringAfter("Section(\"键位布局互换\"")
            .substringBefore("})\n                            }\n                            1 ->")
        assertTrue(keyLayoutGroup.contains("selectedKeyId = keyLayoutSelectedKeyId"))
        assertTrue(keyLayoutGroup.contains("onSelectedKeyChange = { keyLayoutSelectedKeyId = it }"))
        assertFalse(keyLayoutGroup.contains("keyDisplaySelectedKeyId"))
        assertFalse(settingsSource.contains("KeyDisplayAndPunctuationOffsetCard("))
        assertFalse(settingsSource.contains("KeyDisplayEditDialog("))
        assertTrue(settingsSource.contains("KeyDisplayColorChip(\"按键背景色\""))
        assertTrue(settingsSource.contains("KeyDisplayColorChip(\"按下反馈色\""))
        assertTrue(settingsSource.contains("KeyDisplayColorChip(\"按键文本色\""))
        assertTrue(settingsSource.contains("onCustomIconPick"))
    }
    @Test
    fun keyToolbarGroupExposesKeyOpacityWithoutMergingItIntoToolbarOpacity() {
        val group = settingsSource.substringAfter("title = \"键帽形状\"")
            .substringBefore("title = \"键帽色彩与边框\"")
        val toolbarGroup = settingsSource.substringAfter("title = \"工具栏图标\"")
            .substringBefore("title = \"系统底栏\"")
        assertTrue(group.contains("ActionConfig.KEY_UI_KEY_CORNER_RADIUS, \"键帽圆角\""))
        assertTrue(group.contains("ActionConfig.KEY_UI_KEY_BG_ALPHA, \"键帽不透明度\""))
        assertFalse(group.contains("ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY"))
        assertTrue(toolbarGroup.contains("ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, \"工具栏背景不透明度\""))
    }
    @Test
    fun popupForegroundPreferencesAreNotPresentedAsKeyContentControls() {
        val group = settingsSource.substringAfter("title = \"按键气泡\"")
            .substringBefore("title = \"工具栏图标\"")
        assertFalse(group.contains("按键文字与图标"))
        listOf(
            "KEY_UI_POPUP_TEXT_NORMAL_LIGHT", "KEY_UI_POPUP_TEXT_NORMAL_DARK",
            "KEY_UI_POPUP_TEXT_FUNCTION_LIGHT", "KEY_UI_POPUP_TEXT_FUNCTION_DARK",
            "KEY_UI_POPUP_TEXT_SEND_LIGHT", "KEY_UI_POPUP_TEXT_SEND_DARK"
        ).forEach { assertFalse(group.contains(it)) }
        assertFalse(group.contains("普通键前景"))
        assertFalse(group.contains("功能键前景"))
        assertFalse(group.contains("发送/回车前景"))
    }
    @Test
    fun keycapPreviewUsesNoAdditionalSolidOrPressedOval() {
        val preview = settingsSource.substringAfter("private fun SwipeLabelSquarePreview(")
            .substringBefore("private fun resolveSwipeLabelPreviewOffset")
        assertTrue(preview.contains("color = Color.Transparent"))
        assertFalse(preview.contains("keyPressedOverlay"))
        assertFalse(preview.contains("else -> keyBackground.copy"))
        assertFalse(preview.contains("drawRoundRect(keyPressedOverlay"))
        assertTrue(preview.contains("border = BorderStroke"))
    }
    @Test
    fun hostDefaultMergePreservesConfiguredKeyFillAlpha() {
        val settings = File("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
        val merge = settings.substringAfter("private fun applyHostOriginalDefaults(snapshot: Snapshot): Snapshot")
            .substringBefore("return snapshot.copy(")
        assertTrue(merge.contains("replaceKeyFillDefaultButPreserveCustomAlpha"))
        assertTrue(merge.contains("defaults.any { value == it }"))
        assertTrue(merge.contains("defaults.any { (value and 0x00FFFFFF) == (it and 0x00FFFFFF) }"))
        assertTrue(merge.contains("LIGHT_FUNCTION_KEY_COLOR_GROUP_ID"))
        assertTrue(merge.contains("LIGHT_SEARCH_KEY_COLOR_GROUP_ID"))
        assertTrue(merge.contains("DARK_SEND_KEY_COLOR_GROUP_ID"))
    }
    @Test
    fun transparentKeyColorsRemainOwnedByHostAttributePipeline() {
        val keyColorHook = hookSource.substringAfter("fun hookSelfDrawKeyColors()")
            .substringBefore("/** Verified single-int border funnel")
        assertTrue(keyColorHook.contains("applyColorToTypedValue(outValue, replacement)"))
        assertFalse(hookSource.contains("hookSelfDrawButtonCanvasScope"))
        assertFalse(hookSource.contains("hookTransparentKeyBackgroundDrawSkip"))
        assertFalse(hookSource.contains("KEY_NEAR_TRANSPARENT_ALPHA"))
        assertFalse(hookSource.contains("Canvas::class.java.getMethod(\"drawRect\""))
    }
}

// Source: KeyboardTouchOwnershipPolicyTest.kt
class KeyboardTouchOwnershipPolicyTest {
    @Test fun hostOwnsUnknownAmbiguousOrUnconfiguredStreams() {
        assertEquals(
            KeyboardTouchOwnershipPolicy.Owner.Host,
            KeyboardTouchOwnershipPolicy.ownerFor(
                KeyboardTouchOwnershipPolicy.Binding(keyId = null, hasConfiguredDown = true)
            )
        )
        assertEquals(
            KeyboardTouchOwnershipPolicy.Owner.Host,
            KeyboardTouchOwnershipPolicy.ownerFor(
                KeyboardTouchOwnershipPolicy.Binding(
                    keyId = "S2_key_a",
                    hasConfiguredDown = true,
                    entryValidated = false
                )
            )
        )
        assertEquals(
            KeyboardTouchOwnershipPolicy.Owner.Host,
            KeyboardTouchOwnershipPolicy.ownerFor(
                KeyboardTouchOwnershipPolicy.Binding(
                    keyId = "S2_key_a",
                    hasConfiguredDown = true,
                    ambiguousEntry = true
                )
            )
        )
        assertNull(KeyboardTouchOwnershipPolicy.begin(0, KeyboardTouchOwnershipPolicy.Binding("S2_key_a")))
    }
    @Test fun configuredShortcutOwnsPointerAndDispatchesOnlyAtThresholdOnce() {
        val state = KeyboardTouchOwnershipPolicy.begin(
            pointerId = 7,
            binding = KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_c",
                hasConfiguredDown = true
            )
        )!!
        assertEquals(KeyboardTouchOwnershipPolicy.Owner.ModuleShortcut, state.owner)
        assertTrue(KeyboardTouchOwnershipPolicy.shouldArmHostCancel(state, 12f, 10f))
        assertFalse(KeyboardTouchOwnershipPolicy.shouldDispatch(state, pointerId = 8, distancePx = 30f, thresholdPx = 24f))
        assertFalse(KeyboardTouchOwnershipPolicy.shouldDispatch(state, pointerId = 7, distancePx = 18f, thresholdPx = 24f))
        assertTrue(KeyboardTouchOwnershipPolicy.shouldDispatch(state, pointerId = 7, distancePx = 30f, thresholdPx = 24f))
        val triggered = KeyboardTouchOwnershipPolicy.markTriggered(state)
        assertFalse(KeyboardTouchOwnershipPolicy.shouldDispatch(triggered, pointerId = 7, distancePx = 60f, thresholdPx = 24f))
        assertTrue(KeyboardTouchOwnershipPolicy.shouldConsumeAfterTriggered(triggered, 7))
        assertFalse(KeyboardTouchOwnershipPolicy.shouldConsumeAfterTriggered(triggered, 8))
    }
    @Test fun moveSelectHasSpecificOwnerAndPunctuationFallbackIsModuleRelevant() {
        val move = KeyboardTouchOwnershipPolicy.begin(
            1,
            KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_v",
                hasConfiguredDown = true,
                isMoveSelectDown = true
            )
        )!!
        assertEquals(KeyboardTouchOwnershipPolicy.Owner.ModuleMoveSelect, move.owner)
        val comma = KeyboardTouchOwnershipPolicy.begin(
            2,
            KeyboardTouchOwnershipPolicy.Binding(
                keyId = "S2_key_comma",
                isPunctuationUpFallback = true
            )
        )!!
        assertEquals(KeyboardTouchOwnershipPolicy.Owner.ModuleShortcut, comma.owner)
    }
}
