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
}
