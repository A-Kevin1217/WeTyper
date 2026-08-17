package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: PopupAppearanceCompletionContractTest.kt
class PopupAppearanceCompletionContractTest {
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
    @Test fun `popup foreground color prefs are legacy only and never consumed`() {
        val config = source("com/kmodules/wxswipe/ActionConfig.java")
        listOf("NORMAL", "FUNCTION", "SEND").forEach { role ->
            listOf("LIGHT", "DARK").forEach { mode ->
                assertTrue(config.contains("KEY_UI_POPUP_TEXT_${role}_ALPHA_$mode"))
            }
        }
        val settings = source("com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt")
        val resolver = settings.substring(
            settings.indexOf("fun resolvePopupTextArgbXposed"),
            settings.indexOf("fun resolveLegacyToolbarBackgroundAlphaXposed")
        )
        assertTrue(resolver.contains("return null"))
        assertFalse(resolver.contains("KEY_POPUP_TEXT"))
    }
    @Test fun `popup editor supports dynamic fixed copy restore reset search and bundles`() {
        val activity = source("com/kmodules/wxswipe/SettingsActivity.kt")
        assertTrue(activity.contains("按键显示与符号偏移"))
        assertFalse(activity.contains("KEY_UI_POPUP_TEXT"))
        assertTrue(activity.contains("KeyDisplayColorChip(\"按键背景色\""))
        assertTrue(activity.contains("KeyDisplayColorChip(\"按下反馈色\""))
        assertTrue(activity.contains("KeyDisplayColorChip(\"按键文本色\""))
        assertTrue(activity.contains("copyPopupAppearanceMode"))
        assertTrue(activity.contains("clearPopupAppearanceMode"))
        assertTrue(activity.contains("popupBackgroundAppearanceKeys"))
        assertTrue(activity.contains("includeToolbar = false"))
        assertTrue(activity.contains("DynamicColorExpression.expressionKey(target.first)"))
        assertTrue(activity.contains("popupAppearanceKeys(false).plus(popupAppearanceKeys(true))"))
        val search = source("com/kevcore/wetyper/SettingsSearchIndexPolicy.kt")
        assertTrue(search.contains("按键气泡"))
        assertFalse(search.contains("按键文字与图标"))
        val config = source("com/kmodules/wxswipe/ActionConfig.java")
        assertTrue(config.contains("putPrefsBundle"))
        assertTrue(config.contains("applyPrefsBundle"))
    }
    @Test fun `popup background replaces only first fill inside exact float view draw scope`() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val popupHook = hooks.substring(
            hooks.indexOf("private fun hookFloatViewOutlineScopedPaint"),
            hooks.indexOf("private fun hookImeButtonFloatTextAndLongPressByFeature"),
        )
        assertTrue(popupHook.contains("resolveFloatViewOutlineOwnerClass(classLoader)"))
        assertTrue(popupHook.contains("hostDexClassNames(packagePrefix)"))
        assertTrue(popupHook.contains("best.third >= 10 && best.third > secondScore"))
        assertTrue(popupHook.contains("method.name == \"onDraw\""))
        assertTrue(popupHook.contains("scope.fillApplied || paint.style != Paint.Style.FILL"))
        assertTrue(popupHook.contains("scope.fillApplied = true"))
        assertTrue(popupHook.contains("wetyper_outline_original_color"))
        assertTrue(popupHook.contains("if (original != null) paint.color = original"))
        assertFalse(popupHook.contains("resolveFloatPopupPathOwners"))
        assertFalse(popupHook.contains("FloatPopupPathOwnerPolicy"))
    }
}

// Source: PopupKeyPaintPolicyTest.kt
class PopupKeyPaintPolicyTest {
    @Test fun `independent c d e paths retain explicit ownership`() {
        val scope = FloatPopupPathOwnerPolicy.Scope()
        val body = FloatPopupPathOwnerPolicy.DrawSignature(7, 0xFFFFFFFF.toInt(), "FILL", FloatPopupPathOwnerPolicy.OwnerField.C_BODY)
        val cover = body.copy(pathIdentity = 8, ownerField = FloatPopupPathOwnerPolicy.OwnerField.D_COVER)
        val selected = body.copy(pathIdentity = 9, ownerField = FloatPopupPathOwnerPolicy.OwnerField.E_SELECTED)
        assertEquals(FloatPopupPathOwnerPolicy.Layer.BODY, scope.classify(body))
        assertEquals(FloatPopupPathOwnerPolicy.Layer.COVER, scope.classify(cover))
        assertEquals(FloatPopupPathOwnerPolicy.Layer.SELECTED_OR_STROKE, scope.classify(selected))
        assertEquals(FloatPopupPathOwnerPolicy.Layer.SELECTED_OR_STROKE, scope.classify(body.copy(style = "STROKE")))
        assertEquals(FloatPopupPathOwnerPolicy.Layer.UNKNOWN, scope.classify(body.copy(ownerField = FloatPopupPathOwnerPolicy.OwnerField.UNKNOWN)))
    }
    @Test fun `owner scopes are isolated`() {
        val body = FloatPopupPathOwnerPolicy.DrawSignature(7, 1, "FILL", FloatPopupPathOwnerPolicy.OwnerField.C_BODY)
        val first = FloatPopupPathOwnerPolicy.Scope()
        val second = FloatPopupPathOwnerPolicy.Scope()
        first.classify(body)
        assertEquals(FloatPopupPathOwnerPolicy.Layer.BODY, second.classify(body))
    }
    @Test fun `first unknown fill path is a bounded body fallback`() {
        val unknown = FloatPopupPathOwnerPolicy.DrawSignature(
            7,
            1,
            "FILL",
            FloatPopupPathOwnerPolicy.OwnerField.UNKNOWN
        )
        val scope = FloatPopupPathOwnerPolicy.Scope()
        assertEquals(FloatPopupPathOwnerPolicy.Layer.BODY, scope.classify(unknown, 1))
        assertEquals(FloatPopupPathOwnerPolicy.Layer.UNKNOWN, scope.classify(unknown.copy(pathIdentity = 8), 2))
    }
    @Test fun `real key ids classify normal function and send action keys`() {
        assertEquals(PopupKeyPaintPolicy.TextRole.NORMAL, PopupKeyPaintPolicy.classifyTextRole("S2_key_a"))
        assertEquals(PopupKeyPaintPolicy.TextRole.FUNCTION, PopupKeyPaintPolicy.classifyTextRole("S2_key_backspace"))
        assertEquals(PopupKeyPaintPolicy.TextRole.FUNCTION, PopupKeyPaintPolicy.classifyTextRole("S2_key_enter"))
        assertEquals(PopupKeyPaintPolicy.TextRole.SEND_ENTER, PopupKeyPaintPolicy.classifyTextRole("S2_key_send"))
        assertEquals(PopupKeyPaintPolicy.TextRole.SEND_ENTER, PopupKeyPaintPolicy.classifyTextRole("S2_key_search"))
        assertEquals(PopupKeyPaintPolicy.TextRole.SEND_ENTER, PopupKeyPaintPolicy.classifyTextRole("S2_key_done"))
        assertNotEquals(PopupKeyPaintPolicy.TextRole.NORMAL, PopupKeyPaintPolicy.classifyTextRole("S2_key_shift"))
    }
}

// Source: PopupPaintIntegrationContractTest.kt
class PopupPaintIntegrationContractTest {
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
    @Test fun `popup path hook is scoped to first fill and preserves host stroke`() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val popupPathHook = hooks.substring(
            hooks.indexOf("private fun hookFloatViewOutlineScopedPaint"),
            hooks.indexOf("private fun hookImeButtonFloatTextAndLongPressByFeature")
        )
        assertTrue(hooks.contains("floatViewOutlineDrawScope"))
        assertTrue(hooks.contains("Canvas::class.java.getMethod(\"drawPath\", Path::class.java, Paint::class.java)"))
        assertTrue(popupPathHook.contains("paint.style != Paint.Style.FILL"))
        assertTrue(popupPathHook.contains("scope.fillApplied"))
        assertFalse(popupPathHook.contains("Paint.Style.STROKE"))
        assertFalse(popupPathHook.contains("param.result = null"))
        assertTrue(hooks.contains("cornerFields.forEach { field -> field.setFloat(config, smallRadius) }"))
        assertTrue(hooks.contains("floatingKeyPopupSemanticBottomCornerFields(configClass).ifEmpty"))
        assertTrue(hooks.contains("floatingKeyPopupObfuscatedBottomCornerFallbackFields(configClass)"))
        assertTrue(hooks.contains("coverCornerGetters.forEach"))
        assertTrue(hooks.contains("it.result = clampFloatingKeyPopupCornerPx(resolveFloatingKeyPopupBottomCornerPx())"))
        assertTrue(hooks.contains("FLOAT_POPUP_CORNER_SAFE_INSET_PX"))
        assertFalse(popupPathHook.contains("paint.alpha ="))
        assertFalse(popupPathHook.contains("view.alpha ="))
    }
    @Test fun `popup lower cover keeps following configured key corner after lazy host recalculation`() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        assertTrue(hooks.contains("floatingKeyPopupObfuscatedBottomCornerFallbackGetters(configClass)"))
        assertTrue(hooks.contains("coverCornerGetters.forEach"))
        assertTrue(hooks.contains("resolveFloatingKeyPopupBottomCornerPx()"))
        assertTrue(hooks.contains("clampFloatingKeyPopupCornerPx(requestedRadius, maxSmallRadiusPx)"))
        assertTrue(hooks.contains("coerceIn(0f, maxRadius)"))
        assertTrue(hooks.contains("resolveKeyboardKeyCornerDesignRadius()"))
        assertTrue(hooks.contains("param.result = resolveKeyboardKeyCornerDesignRadius().toFloat()"))
        assertTrue(hooks.contains("return resolveKeyboardKeyVisualCornerPx().toFloat()"))
        assertTrue(hooks.contains("convertKeyboardDesignCornerToPx(WeTypeSettings.getKeyCornerRadiusXposed())"))
        assertTrue(hooks.contains("WeTypeSettings.getKeyCornerRadiusXposed() + KEY_CORNER_BGCORNER_OFFSET"))
        assertTrue(hooks.contains("cornerFields.forEach { field -> field.setFloat(config, smallRadius) }"))
        assertTrue(hooks.contains("floatingKeyPopupBottomCornerFields(configClass)"))
        assertTrue(hooks.contains("floatingKeyPopupBottomCornerGetters(configClass)"))
        assertTrue(hooks.contains("private fun floatingKeyPopupSemanticBottomCornerFields(configClass: Class<*>): List<Field>"))
        assertTrue(hooks.contains("private fun floatingKeyPopupObfuscatedBottomCornerFallbackFields(configClass: Class<*>): List<Field>"))
        assertTrue(hooks.contains("val fallbackNames = setOf(\"d\", \"e\")"))
        assertTrue(hooks.contains("private fun floatingKeyPopupObfuscatedBottomCornerFallbackGetters(configClass: Class<*>): List<Method>"))
        assertTrue(hooks.contains("val names = setOf(\"i\")"))
        assertTrue(hooks.contains("\"getCoverCorner\""))
        assertTrue(hooks.contains("\"getBottomCorner\""))
    }
    @Test fun `configured argb is restored and cannot leak into foreground`() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        assertTrue(hooks.contains("wetyper_outline_original_color"))
        assertTrue(hooks.contains("if (original != null) paint.color = original"))
        val drawTextHook = hooks.substring(
            hooks.indexOf("private fun hookFloatingPopupDrawTextByFeature()"),
            hooks.indexOf("private fun applyClampedCanvasTextOffset")
        )
        assertTrue(drawTextHook.contains("QwertyUpSymbolScopePolicy.isQwertyMainLetterKey(context.keyId)"))
        assertTrue(drawTextHook.contains("if (!hasFloatViewAncestor(view)) return@hookBeforeAfter"))
        assertFalse(drawTextHook.contains("previous == null && !hasFloatViewAncestor(view)"))
        assertFalse(drawTextHook.contains("context.keyId.startsWith(\"S7_key_\")"))
        assertFalse(drawTextHook.contains("resolvePopupTextArgbXposed"))
        assertFalse(drawTextHook.contains("originalPopupTextColor"))
        assertFalse(drawTextHook.contains("paint.color ="))
        assertTrue(drawTextHook.contains("originalPopupTextSize"))
        assertTrue(drawTextHook.contains("fitPaintTextSize"))
    }
    @Test fun `light dark expressions and host default null are wired through bundle`() {
        val config = source("com/kmodules/wxswipe/ActionConfig.java")
        val settings = source("com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt")
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        assertTrue(config.contains("KEY_UI_POPUP_BG_COLOR_LIGHT"))
        assertTrue(config.contains("KEY_UI_POPUP_BG_COLOR_DARK"))
        assertTrue(config.contains("DEFAULT_UI_POPUP_COLOR_EXPRESSION = \"\""))
        assertTrue(config.contains("putPrefsBundle"))
        assertTrue(config.contains("applyPrefsBundle"))
        assertTrue(settings.contains("parseDynamicColorExpression"))
        assertTrue(settings.contains("parseDynamicAlphaExpression"))
        assertTrue(settings.contains("?: return null"))
        assertTrue(settings.contains("resolveOptionalPopupPaintArgb"))
        assertTrue(settings.contains("fun resolvePopupBackgroundArgbXposed(darkMode: Boolean, resources: Resources? = null): Int?"))
        assertTrue(settings.contains("resources ?: Resources.getSystem()"))
        assertTrue(hooks.contains("scope.resources"))
        assertTrue(settings.contains("popupDefaultColor(colorKey)"))
        assertTrue(settings.contains("alpha == null || alpha == 255"))
        val resolver = settings.substring(
            settings.indexOf("fun resolvePopupBackgroundArgbXposed("),
            settings.indexOf("fun resolvePopupTextArgbXposed(")
        )
        assertTrue(resolver.contains("val snapshot = readSnapshotXposedResolved(resources)"))
        assertTrue(resolver.contains("snapshot.popupBackground"))
        assertFalse(resolver.contains("getRemotePrefsLocked()"))
        assertFalse(resolver.contains("prefs.all"))
        assertFalse(resolver.contains("resolveOptionalPopupPaintArgb("))
        val activity = source("com/kmodules/wxswipe/SettingsActivity.kt")
        val popupKeys = activity.substring(
            activity.indexOf("private fun popupAppearanceKeys"),
            activity.indexOf("private fun copyPopupAppearanceMode")
        )
        assertFalse(popupKeys.contains("KEY_UI_POPUP_TEXT"))
    }
    @Test fun `upper slide preview hook fails soft and has layout fallback`() {
        val hooks = source("com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        val previewHook = hooks.substring(
            hooks.indexOf("private fun hookUpperSlidePreviewTextByFeature()"),
            hooks.indexOf("private fun syncUpperSlidePreviewText")
        )
        assertTrue(previewHook.contains("Skip: upper-slide preview text feature class not found"))
        assertFalse(previewHook.contains("SingleSymbolFloatView feature class not found"))
        assertTrue(previewHook.contains("ModernSwipeHooks.currentDownKeyIdForDiagnostics()"))
        assertTrue(hooks.contains("private fun isLikelyUpperSlidePreviewTree"))
        assertTrue(hooks.contains("Success: Fallback sync upper-slide preview text"))
        assertTrue(hooks.contains("className == WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS"))
    }
}
