package com.xposed.wetypehook.xposed

import java.io.File
import com.kevcore.wetyper.DynamicImeScopeController
import com.xposed.wetypehook.RuntimeTargetClassifier
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModernApi102ContractsTest {
    @Test fun readOnlyArgumentsKeepTheApiChainSourceUntouched() {
        val source = listOf<Any?>("candidate", 7)
        val args = HookArguments.from(source)

        assertEquals("candidate", args[0])
        assertEquals(7, args[1])
        assertFalse(args.wasModified())
        assertArrayEquals(arrayOf<Any?>("candidate", 7), args.toProceedArgs())
    }

    @Test fun changedArgumentsUseAnIsolatedProceedArray() {
        val source = listOf<Any?>("candidate", 7)
        val args = HookArguments.from(source)

        args[0] = "preferred"

        assertTrue(args.wasModified())
        assertEquals("candidate", source[0])
        assertArrayEquals(arrayOf<Any?>("preferred", 7), args.toProceedArgs())
    }

    @Test fun api102ScopeIsFrameworkOwnedAndArgumentsAreLazy() {
        val moduleProp = File("src/main/resources/META-INF/xposed/module.prop").readText()
        val entry = File("src/main/java/com/kevcore/wetyper/ModernModuleEntry.kt").readText()
        val backend = File("src/main/java/com/xposed/wetypehook/xposed/ModernXposedBackend.kt").readText()
        val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        val modernEntry = File("src/main/java/com/kevcore/wetyper/ModernModuleEntry.kt").readText()
        val scopeController = File("src/main/java/com/kevcore/wetyper/DynamicImeScopeController.kt").readText()
        val application = File("src/main/java/com/kevcore/wetyper/WeTyperApplication.kt").readText()

        assertFalse(moduleProp.contains("staticScope="))
        assertFalse(entry.contains("isScopedPackage("))
        assertFalse(File("src/main/resources/META-INF/xposed/scope.list").exists())
        assertFalse(mainHook.contains("miuiImeList"))
        assertTrue(modernEntry.contains("onSystemServerStarting"))
        assertTrue(scopeController.contains("recommendedScopes("))
        assertTrue(application.contains("reportDynamicImeScopeRecommendations("))
        assertFalse(scopeController.contains("requestScope("))
        assertTrue(backend.contains("args = HookArguments.from(args)"))
        assertTrue(backend.contains("if (args.wasModified())"))
        assertTrue(backend.contains("chain.proceed()"))
    }

    @Test fun dynamicScopeAddsOnlyMissingEnabledImeTargets() {
        val missing = DynamicImeScopeController.DynamicImeScopePolicy.missingScopes(
            currentScope = listOf("com.tencent.wetype", "system"),
            enabledImePackages = listOf("com.tencent.wetype", "com.example.ime"),
            includeSystemServer = true
        )

        assertEquals(listOf("com.miui.phrase", "com.example.ime"), missing)
    }

    @Test fun runtimeClassifierRequiresConcreteHostFeatures() {
        val classifierSource = File("src/main/java/com/xposed/wetypehook/RuntimeTargetClassifier.kt").readText()
        val unknown = RuntimeTargetClassifier.classifySignals(
            packageName = "com.example.app",
            processName = "com.example.app",
            packageDeclaresInputMethod = false,
            classAvailable = { false }
        )
        val system = RuntimeTargetClassifier.classifySignals(
            packageName = "android",
            processName = "system",
            packageDeclaresInputMethod = false,
            classAvailable = { false }
        )
        val wetype = RuntimeTargetClassifier.classifySignals(
            packageName = "renamed.wetype.host",
            processName = "renamed.wetype.host:hld",
            packageDeclaresInputMethod = true,
            classAvailable = { name ->
                name == "com.tencent.wetype.plugin.hld.WxHldService" ||
                    name == "android.inputmethodservice.InputMethodServiceInjector"
            }
        )
        val miuiIme = RuntimeTargetClassifier.classifySignals(
            packageName = "com.example.ime",
            processName = "com.example.ime",
            packageDeclaresInputMethod = true,
            classAvailable = { name ->
                name == "android.inputmethodservice.InputMethodServiceStubImpl"
            }
        )

        assertFalse(unknown.isSupported)
        assertTrue(system.isSystemServer)
        assertTrue(wetype.isWeTypeHost)
        assertTrue(wetype.isMiuiImeHost)
        assertFalse(miuiIme.isSupported)
        assertFalse(miuiIme.isMiuiImeHost)
        assertFalse(miuiIme.requiresGenericMiuiCompatibility)
        assertTrue(miuiIme.reason.startsWith("generic-miui-ime-skipped"))
        assertTrue(classifierSource.contains("service.permission == Manifest.permission.BIND_INPUT_METHOD"))
        assertFalse(classifierSource.contains("service.packageName == packageName"))
    }

    @Test fun api102PackageReadyUsesDynamicRuntimeClassification() {
        val entry = File("src/main/java/com/kevcore/wetyper/ModernModuleEntry.kt").readText()
        assertFalse(entry.contains("if (!param.isFirstPackage)"))
        assertTrue(entry.contains("val target = mainHook.handleModernPackage("))
        assertTrue(entry.contains("if (target.isSupported)"))
        assertTrue(entry.contains("removeActiveTarget(param.packageName)"))
    }

    @Test fun runtimeReloadAndHeavyFeatureHooksStayNarrowlyGated() {
        val reload = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
        val settings = File("src/main/java/com/kevcore/wetyper/ModernActionSettings.kt").readText()
        val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
        val action = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()

        assertTrue(action.contains("EXTRA_PREFS_BUNDLE_FULL_SNAPSHOT_SUFFIX"))
        assertTrue(action.contains("intent.putExtra(fullSnapshotExtraName(extraName), true)"))
        assertTrue(action.contains("prefsBundleEquals(bundle, existingPrefs)"))
        assertTrue(action.contains("prefsBundleEntriesEqual(bundle, existingPrefs)"))
        assertTrue(reload.contains("ActionConfig.isPrefsBundleFullSnapshot(intent, extraName)"))
        assertFalse(reload.contains("key.startsWith(\"ui_\") &&"))

        val voiceGate = settings.substringAfter("fun shouldInstallVoiceUiObserver(): Boolean =")
            .substringBefore("fun isModuleUserEnabled()")
        assertTrue(voiceGate.contains("hasKeyLabelDrawingRuntimeWork()"))
        assertFalse(voiceGate.contains("shouldInstallPopupHooks()"))
        assertFalse(voiceGate.contains("shouldInstallLogoFontHooks()"))

        val keyLabelRuntimeGate = settings.substringAfter("fun hasKeyLabelDrawingRuntimeWork(): Boolean {")
            .substringBefore("fun shouldInstallSwipeTouchHooks(): Boolean")
        assertTrue(keyLabelRuntimeGate.contains("if (!isSwipeLabelEnabled()) return false"))

        val fallbackGate = settings.substringAfter("fun shouldInstallResourceFallbackHooks(): Boolean =")
            .substringBefore("fun shouldInstallKeyboardJsonResourceHooks()")
        assertFalse(fallbackGate.contains("hasKeyboardJsonPatchActive()"))
        assertFalse(fallbackGate.contains("hasConfiguredQwertyUpSymbols()"))
        assertFalse(fallbackGate.contains("shouldInstallKeyCornerHooks()"))
        assertTrue(settings.contains("fun shouldInstallKeyboardPreloadFastFailHooks(): Boolean =\n        isKeyLayoutCustomizationActive()"))
        assertTrue(mainHook.contains("WeTypeFeatureHookGroup.KeyboardJsonResource"))
        assertTrue(mainHook.contains("installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyboardJsonResource)"))
        assertFalse(mainHook.contains("installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyDisplayCustomization) {\n                WeTypeResourceHooks.hookNumberSwitchKeyJsonResource()"))

        val keyDisplayGate = action.substringAfter("static boolean isKeyDisplayCustomizationEnabledForHook() {")
            .substringBefore("static boolean isKeyDisplayColorEnabledForHook()")
        assertTrue(keyDisplayGate.contains("getBooleanForHook(KEY_KEY_DISPLAY_ENABLED, DEFAULT_KEY_DISPLAY_ENABLED)"))
        assertFalse(keyDisplayGate.contains("hasAnyKeyDisplayReplacementForHook()"))

        val keyDisplayColorGate = action.substringAfter("static boolean isKeyDisplayColorEnabledForHook() {")
            .substringBefore("static boolean isKeyLayoutCustomizationEnabledForHook()")
        assertTrue(keyDisplayColorGate.contains("getBooleanForHook(KEY_KEY_DISPLAY_COLOR_ENABLED, DEFAULT_KEY_DISPLAY_COLOR_ENABLED)"))
        assertFalse(keyDisplayColorGate.contains("hasAnyKeyDisplayColorForHook()"))

        val keyLayoutGate = action.substringAfter("static boolean isKeyLayoutCustomizationEnabledForHook() {")
            .substringBefore("static String getKeyLayoutJsonForHook()")
        assertTrue(keyLayoutGate.contains("getBooleanForHook(KEY_KEY_LAYOUT_ENABLED, DEFAULT_KEY_LAYOUT_ENABLED)"))
        assertFalse(keyLayoutGate.contains("getKeyLayoutJsonForHook()"))

        val punctGate = action.substringAfter("static boolean isPunctOffsetEnabledForHook() {")
            .substringBefore("static int getPunctOffsetXForHook()")
        assertTrue(punctGate.contains("return getBooleanForHook(KEY_PUNCT_OFFSET_ENABLED, DEFAULT_PUNCT_OFFSET_ENABLED);"))
        assertFalse(punctGate.contains("hasOffsetOverride"))
        assertFalse(punctGate.contains("getPunctOffsetXForHook()"))
        assertFalse(punctGate.contains("getPunctOffsetYForHook()"))
    }
}
