package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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

// Source: AppearanceSettingPropagationContractTest.kt
class AppearanceSettingPropagationContractTest {
    private val root = File("src/main/java")
    private fun source(path: String) = File(root, path).readText()

    @Test
    fun pressedKeyColorSettingsAreRegisteredAndUsedByRuntimeRoles() {
        val groups = source("com/xposed/wetypehook/wetype/settings/WeTypeAppearanceColorGroups.kt")
        val settings = source("com/kmodules/wxswipe/SettingsActivity.kt")
        val hooks = source("com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt")
        val runtime = source("com/kevcore/wetyper/ImeActionKeyColorRuntime.kt")

        listOf(
            "LIGHT_KEY_PRESSED_COLOR_GROUP_ID = \"key_pressed_light\"",
            "DARK_KEY_PRESSED_COLOR_GROUP_ID = \"key_pressed_dark\"",
            "LIGHT_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID = \"function_key_pressed_light\"",
            "DARK_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID = \"function_key_pressed_dark\"",
            "LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID = \"send_key_pressed_light\"",
            "DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID = \"send_key_pressed_dark\"",
            "id = LIGHT_KEY_PRESSED_COLOR_GROUP_ID",
            "id = DARK_KEY_PRESSED_COLOR_GROUP_ID",
            "id = LIGHT_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID",
            "id = DARK_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID",
            "id = LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID",
            "id = DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID"
        ).forEach { assertTrue(groups.contains(it)) }

        listOf(
            "appearance_color_key_pressed_light",
            "appearance_color_key_pressed_dark",
            "appearance_color_function_key_pressed_light",
            "appearance_color_function_key_pressed_dark",
            "appearance_color_send_key_pressed_light",
            "appearance_color_send_key_pressed_dark"
        ).forEach { assertTrue(settings.contains(it)) }

        assertTrue(hooks.contains("KeyAttrRole.NormalPressed -> return resolvePressedKeyFillColor(resources, normal = true)"))
        assertTrue(hooks.contains("KeyAttrRole.FunctionPressed -> return resolvePressedKeyFillColor(resources, normal = false)"))
        assertTrue(hooks.contains("KeyAttrRole.ActionPressed -> return ImeActionKeyColorRuntime.colors(resources).pressed"))
        assertTrue(runtime.contains("fun normalKeyPressedColor"))
        assertTrue(runtime.contains("fun functionKeyPressedColor"))
        assertTrue(runtime.contains("fun sendKeyPressedColor"))
    }

    @Test
    fun keyCornerAndOpacitySettingsHaveRuntimeFallbacks() {
        val hooks = source("com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt")
        val runtime = source("com/kevcore/wetyper/ImeActionKeyColorRuntime.kt")
        val settings = source("com/xposed/wetypehook/wetype/settings/WeTypeSettings.kt")

        listOf(
            "hookAllConstructors(keyDataClass)",
            "applyKeyboardKeyCornerField(param.thisObject)",
            "method.name == \"setBgCorner\"",
            "findKeyDataBgCornerField"
        ).forEach { assertTrue(hooks.contains(it)) }

        assertTrue(runtime.contains("WeTypeSettings.resolveKeyFillAlphaXposed()"))
        assertTrue(settings.contains("fun resolveKeyFillAlphaXposed()"))
        assertTrue(settings.contains("KEY_TOOLBAR_ICON_BG_OPACITY_UI"))
        assertTrue(settings.contains("resolveLegacyToolbarBackgroundAlphaXposed()"))
        assertTrue(settings.contains("configuredAlpha * opacity / 255f"))
    }
}

// Source: KeySurfaceSingleOwnerContractTest.kt
class KeySurfaceSingleOwnerContractTest {
    private val hookSource = File("src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt").readText()
    private val settingsSource = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test
    fun normalFillUsesHostColorLayerWithoutSecondBackgroundDrawable() {
        val resolver = hookSource.substringAfter("private fun resolveKeyReplacement(")
            .substringBefore("private fun normalizeTransparentKeyColorForHost(")
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Fill"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.PressedFill"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Shadow"))
        assertTrue(resolver.contains("if (!WeTypeSettings.isAppearanceEnabledXposed()) return null"))
        assertTrue(resolver.contains("if (!KeySurfaceOwnershipPolicy.shouldOverrideHostColor(layer)) return null"))
        assertTrue(resolver.contains("configured fill alpha works"))
        assertTrue(resolver.contains("KeySurfaceOwnershipPolicy.Layer.Border"))
        assertTrue(resolver.contains("layer == KeySurfaceOwnershipPolicy.Layer.Shadow -> resolveKeyShadowColor(resources, role)"))
        assertTrue(resolver.contains("resolveKeyColor(resources, role)"))
    }
    @Test
    fun settingsDoNotOfferASecondKeyFillOrPressedBackgroundOwner() {
        val group = settingsSource.substringAfter("title = \"键盘色彩与按键边框\"")
            .substringBefore("title = \"Logo 与字体\"")
        assertTrue(group.contains("ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR"))
        assertTrue(group.contains("ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR"))
        assertFalse(group.contains("title = \"普通键背景\""))
        assertFalse(group.contains("title = \"功能键背景\""))
        assertFalse(group.contains("title = \"发送键背景\""))
        assertFalse(group.contains("title = \"按下反馈色\""))
        assertFalse(group.contains("title = \"按键阴影\""))
    }
    @Test
    fun keyToolbarGroupExposesKeyOpacityWithoutMergingItIntoToolbarOpacity() {
        val group = settingsSource.substringAfter("title = \"按键与工具栏\"")
            .substringBefore("title = \"键盘色彩与按键边框\"")
        assertTrue(group.contains("ActionConfig.KEY_UI_KEY_CORNER_RADIUS, \"按键圆角\""))
        assertTrue(group.contains("ActionConfig.KEY_UI_KEY_BG_ALPHA, \"按键不透明度\""))
        assertTrue(group.contains("ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, \"工具栏背景不透明度\""))
        assertTrue(group.indexOf("ActionConfig.KEY_UI_KEY_BG_ALPHA") < group.indexOf("ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY"))
    }
    @Test
    fun popupForegroundPreferencesAreNotPresentedAsKeyContentControls() {
        val group = settingsSource.substringAfter("SectionCaption(\"按键气泡\"")
            .substringBefore("SectionCaption(\"工具栏图标\"")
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
        val settings = File("src/main/java/com/xposed/wetypehook/wetype/settings/WeTypeSettings.kt").readText()
        val merge = settings.substringAfter("private fun applyHostOriginalDefaults(snapshot: Snapshot): Snapshot")
            .substringBefore("return snapshot.copy(")
        assertTrue(merge.contains("replaceKeyFillDefaultButPreserveCustomAlpha"))
        assertTrue(merge.contains("defaults.any { value == it }"))
        assertTrue(merge.contains("defaults.any { (value and 0x00FFFFFF) == (it and 0x00FFFFFF) }"))
        assertTrue(merge.contains("LIGHT_FUNCTION_KEY_COLOR_GROUP_ID"))
        assertTrue(merge.contains("DARK_SEND_KEY_COLOR_GROUP_ID"))
    }
    @Test
    fun transparentKeyDrawSkipIsBoundToSelfDrawButtonScope() {
        val keyColorHook = hookSource.substringAfter("fun hookSelfDrawKeyColors()")
            .substringBefore("/** Verified single-int border funnel")
        assertTrue(keyColorHook.contains("hookSelfDrawButtonCanvasScope()"))
        assertTrue(keyColorHook.contains("hookTransparentKeyBackgroundDrawSkip()"))

        val scopeHook = hookSource.substringAfter("private fun hookSelfDrawButtonCanvasScope()")
            .substringBefore("private fun hookTransparentKeyBackgroundDrawSkip()")
        assertTrue(scopeHook.contains("selfDrawButtonScopeHookInstalled"))
        assertTrue(scopeHook.contains("FontLayoutCoveragePolicy.selfDrawTextDrawerSimpleNames"))
        assertTrue(scopeHook.contains("method.parameterTypes[0] == Canvas::class.java"))
        assertTrue(scopeHook.contains("selfDrawButtonDepth.set((selfDrawButtonDepth.get() ?: 0) + 1)"))
        assertTrue(scopeHook.contains("selfDrawButtonDepth.remove()"))

        val skipHook = hookSource.substringAfter("private fun shouldSkipTransparentKeyShapeDraw(paint: Paint): Boolean")
            .substringBefore("private fun hookKeyThemeStyledAttributes")
        assertTrue(skipHook.contains("if (!WeTypeSettings.isAppearanceEnabledXposed()) return false"))
        assertTrue(skipHook.contains("if ((selfDrawButtonDepth.get() ?: 0) <= 0) return false"))
        assertTrue(skipHook.contains("Color.alpha(paint.color) > KEY_NEAR_TRANSPARENT_ALPHA"))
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
