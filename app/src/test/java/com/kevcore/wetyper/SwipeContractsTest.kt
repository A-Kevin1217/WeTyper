package com.kevcore.wetyper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: SwipeActionDisplayLabelOverrideTest.kt
class SwipeActionDisplayLabelOverrideTest {
    @Test fun actionOverrideWinsWithoutChangingActionIdentity() {
        assertEquals(
            "全选呀",
            SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_ACTION, "selectall", "", "全选呀", false)
        )
        assertEquals("全选", SwipeLabelOverridePolicy.automaticLabel(ActionConfig.UP_MODE_ACTION, "selectall"))
    }
    @Test fun hiddenSuppressesAnyExplicitSwipeLabel() {
        assertNull(SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_ACTION, "copy", "", "", true))
        assertNull(SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_TEXT, "实际输入", "", "旧动作名", true))
    }
    @Test fun labelIsSingleLineControlSafeAndCodePointLimited() {
        val sanitized = SwipeLabelOverridePolicy.sanitize("  自定义\n名称\u0000ABCDEFGHIJK  ")
        assertEquals("自定义 名称AB", sanitized)
        assertEquals(SwipeLabelOverridePolicy.MAX_CODE_POINTS, sanitized.codePointCount(0, sanitized.length))
    }
    @Test fun configHasPerDirectionOverrideAndHiddenKeys() {
        val config = java.io.File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        assertTrue(config.contains("KEY_UP_LABEL_OVERRIDE_PREFIX"))
        assertTrue(config.contains("KEY_DOWN_LABEL_OVERRIDE_PREFIX"))
        assertTrue(config.contains("KEY_UP_LABEL_HIDDEN_PREFIX"))
        assertTrue(config.contains("KEY_DOWN_LABEL_HIDDEN_PREFIX"))
        assertTrue(config.contains("keyLabelOverrideKey(String keyId, boolean up)"))
        assertTrue(config.contains("isKeyLabelHiddenForHook(String keyId, boolean up)"))
    }
}

// Source: SwipeImageRuntimeContractTest.kt
class SwipeImageRuntimeContractTest {
    @Test
    fun resolvesSupportedTypesWithoutLargeDependencies() {
        assertEquals(SwipeImageCache.ImageType.PNG, SwipeImageCache.resolveType("/tmp/a.png", ""))
        assertEquals(SwipeImageCache.ImageType.JPEG, SwipeImageCache.resolveType("/tmp/a.jpeg", ""))
        assertEquals(SwipeImageCache.ImageType.STATIC_WEBP, SwipeImageCache.resolveType("/tmp/a.webp", ""))
        assertEquals(SwipeImageCache.ImageType.GIF, SwipeImageCache.resolveType("/tmp/a.bin", "image/gif"))
        assertEquals(SwipeImageCache.ImageType.ANIMATED_WEBP, SwipeImageCache.resolveType("/tmp/a.bin", "animated_webp"))
        assertEquals(SwipeImageCache.ImageType.VECTOR_XML, SwipeImageCache.resolveType("/tmp/a.xml", ""))
        assertEquals(SwipeImageCache.ImageType.SVG, SwipeImageCache.resolveType("/tmp/a.svg", ""))
        assertEquals(SwipeImageCache.ImageType.UNSUPPORTED, SwipeImageCache.resolveType("/tmp/a.bmp", ""))
    }
    @Test
    fun placementPreservesAspectRatioAndStaysInsideKeycap() {
        val config = SwipeImageRenderer.Config("/tmp/a.png", "png", 80, offsetXPx = 100f, offsetYPx = -100f)
        val placed = SwipeImageRenderer.placement(
            left = 10,
            top = 20,
            right = 110,
            bottom = 70,
            intrinsicWidth = 200,
            intrinsicHeight = 100,
            config = config
        )
        assertTrue(placed.left >= 10)
        assertTrue(placed.top >= 20)
        assertTrue(placed.right <= 110)
        assertTrue(placed.bottom <= 70)
        assertEquals(2f, (placed.right - placed.left) / (placed.bottom - placed.top), 0.01f)
    }
}

// Source: SwipeLabelOffsetContractTest.kt
class SwipeLabelOffsetContractTest {
    @Test
    fun fourAxesAreLayoutScopedInConfigAndUsedAtRuntime() {
        val config = java.io.File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        val runtime = java.io.File("src/main/java/com/kevcore/wetyper/ModernKeyLabelHooks.kt").readText()
        assertTrue(config.contains("KEY_DOWN_SWIPE_LABEL_OFFSET_X"))
        assertTrue(config.contains("KEY_DOWN_SWIPE_LABEL_OFFSET_Y"))
        assertTrue(config.contains("LABEL_LAYOUT_QWERTY"))
        assertTrue(config.contains("LABEL_LAYOUT_T9"))
        assertTrue(config.contains("LABEL_LAYOUT_STROKE"))
        assertTrue(config.contains("return base + \"_\" + layout"))
        assertFalse(config.contains("Compatibility fallback only"))
        assertTrue(runtime.contains("downLabelOffsetX(keyId)"))
        assertTrue(runtime.contains("upLabelOffsetX(keyId)"))
        assertTrue(runtime.contains("placeDownLabelInkInsideKey("))
        assertFalse(java.io.File("src/main/java/com/kmodules/wxswipe/HookEntry.java").exists())
        val actionSettings = java.io.File(
            "src/main/java/com/kevcore/wetyper/ModernActionSettings.kt"
        ).readText()
        assertTrue(actionSettings.contains("hasConfiguredUpLabelOffset"))
        assertTrue(actionSettings.contains("ActionConfig.getSwipeLabelOffsetForHook(\n        true, true, keyId"))
        assertTrue(actionSettings.contains("ActionConfig.getSwipeLabelOffsetForHook(\n        true, false, keyId"))
        assertTrue(actionSettings.contains("fun downLabelOffsetX"))
        assertTrue(actionSettings.contains("fun downLabelOffsetY"))
        assertTrue(actionSettings.contains("fun upLabelOffsetX"))
        assertTrue(actionSettings.contains("fun upLabelOffsetY"))
    }

    @Test
    fun punctuationOffsetHookIsActiveOnlyWhenOffsetDiffersFromHostDefaults() {
        val config = java.io.File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
        val method = config.substring(
            config.indexOf("static boolean isPunctOffsetEnabledForHook()"),
            config.indexOf("static int getPunctOffsetXForHook()")
        )
        assertTrue(method.contains("boolean hasOffsetOverride = getPunctOffsetXForHook() != DEFAULT_PUNCT_OFFSET_X"))
        assertTrue(method.contains("getPunctOffsetYForHook() != DEFAULT_PUNCT_OFFSET_Y"))
        assertTrue(method.contains("getBooleanForHook(KEY_PUNCT_OFFSET_ENABLED, DEFAULT_PUNCT_OFFSET_ENABLED) &&"))
        assertTrue(method.contains("hasOffsetOverride"))
        assertFalse(method.contains("return getBooleanForHook(KEY_PUNCT_OFFSET_ENABLED, DEFAULT_PUNCT_OFFSET_ENABLED);"))
    }
}

// Source: SwipeLabelOverridePolicyTest.kt
class SwipeLabelOverridePolicyTest {
    @Test fun emptyOverrideUsesAutomaticActionOrTextLabel() {
        assertEquals("全选", SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_ACTION, "selectall", "", "", false))
        assertEquals("！", SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_TEXT, "！", "", null, false))
        assertEquals("原生", SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_TEXT, "", "原生", "", false))
    }
    @Test fun customLabelIsIndependentFromActionAndHideIsExplicit() {
        val action = "selectall"
        assertEquals("选全部", SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_ACTION, action, "", "选全部", false))
        assertEquals("selectall", action)
        assertNull(SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_ACTION, action, "", "选全部", true))
        assertEquals("全选", SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_ACTION, action, "", "", false))
        assertEquals("旧动作名", SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_TEXT, "实际输入", "", "旧动作名", false))
        assertNull(SwipeLabelOverridePolicy.resolve(ActionConfig.UP_MODE_TEXT, "实际输入", "", "旧动作名", true))
    }
    @Test fun sanitizesWhitespaceControlCharactersNewlinesAndLength() {
        assertEquals("你好 世界", SwipeLabelOverridePolicy.sanitize("  你好\n\t世界\u0000 "))
        val value = SwipeLabelOverridePolicy.sanitize("123456789ABCDEFG")
        assertEquals(SwipeLabelOverridePolicy.MAX_CODE_POINTS, value.codePointCount(0, value.length))
        assertFalse(value.contains('\n'))
        assertFalse(value.any(Char::isISOControl))
    }
    @Test fun keyNamesAreDirectionAndLayoutScopedWithoutAliasing() {
        val qUp = ActionConfig.keyLabelOverrideKey("S2_key_q", true)
        val qDown = ActionConfig.keyLabelOverrideKey("S2_key_q", false)
        val t9Up = ActionConfig.keyLabelOverrideKey("S1_key_1", true)
        val strokeUp = ActionConfig.keyLabelOverrideKey("S7_key_1", true)
        assertTrue(listOf(qUp, qDown, t9Up, strokeUp).distinct().size == 4)
        assertTrue(qUp.contains("S2_key_q"))
        assertTrue(t9Up.contains("S1_key_1"))
        assertTrue(strokeUp.contains("S7_key_1"))
    }
}

// Source: SwipeRuntimePolicyTest.kt
class SwipeRuntimePolicyTest {
    @Test
    fun handwritingS27AndS28FailClosedForExecutionAndDisplay() {
        listOf("S27_key_a", "S28_key_1").forEach { keyId ->
            val decision = SwipeRuntimePolicy.decide(
                keyId = keyId,
                view = null,
                moduleActive = true,
                keyboardVisible = true,
                voiceUiVisible = false
            )
            assertFalse(decision.swipeExecutionEnabled)
            assertFalse(decision.externalDisplayEnabled)
            assertFalse(decision.animatedImagesEnabled)
            assertTrue(decision.touchPassthroughOnly)
            assertEquals("handwriting", decision.reason)
        }
    }
    @Test
    fun voiceUiHidesDisplayAndDoesNotOwnTouch() {
        val decision = SwipeRuntimePolicy.decide(
            keyId = "S2_key_q",
            view = null,
            moduleActive = true,
            keyboardVisible = true,
            voiceUiVisible = true
        )
        assertFalse(decision.swipeExecutionEnabled)
        assertFalse(decision.externalDisplayEnabled)
        assertTrue(decision.touchPassthroughOnly)
        assertEquals("voice-ui", decision.reason)
    }
    @Test
    fun normalKeyboardEnablesSwipeDisplayAndAnimation() {
        val decision = SwipeRuntimePolicy.decide(
            keyId = "S2_key_q",
            view = null,
            moduleActive = true,
            keyboardVisible = true,
            voiceUiVisible = false
        )
        assertTrue(decision.swipeExecutionEnabled)
        assertTrue(decision.externalDisplayEnabled)
        assertTrue(decision.animatedImagesEnabled)
        assertFalse(decision.touchPassthroughOnly)
    }
}
