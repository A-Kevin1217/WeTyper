package com.xposed.wetypehook

import android.Manifest
import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.util.Collections
import java.util.WeakHashMap

/**
 * Identifies hookable targets from host capabilities. Results are cached per class loader so a
 * package-ready callback never performs repeated reflection or package-manager lookups.
 */
internal object RuntimeTargetClassifier {
    private const val ANDROID_PACKAGE = "android"
    private const val MIUI_PHRASE_PACKAGE = "com.miui.phrase"
    private const val MIUI_INPUT_PROVIDER = "com.miui.provider.InputProvider"
    private const val INPUT_METHOD_BOTTOM_MANAGER = "com.miui.inputmethod.InputMethodBottomManager"
    private const val INPUT_METHOD_SERVICE_INJECTOR =
        "android.inputmethodservice.InputMethodServiceInjector"
    private const val INPUT_METHOD_SERVICE_STUB =
        "android.inputmethodservice.InputMethodServiceStubImpl"
    private val WETYPE_RUNTIME_MARKERS = arrayOf(
        "com.tencent.wetype.plugin.hld.WxHldService",
        "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard"
    )

    data class Target(
        val isSystemServer: Boolean = false,
        val isPhraseHost: Boolean = false,
        val isWeTypeHost: Boolean = false,
        val isMiuiImeHost: Boolean = false,
        val requiresGenericMiuiCompatibility: Boolean = false,
        val reason: String = "unknown"
    ) {
        val isSupported: Boolean
            get() = isSystemServer || isPhraseHost || isWeTypeHost || isMiuiImeHost
    }

    private val cachedTargets = Collections.synchronizedMap(WeakHashMap<ClassLoader, Target>())

    fun classify(
        packageName: String,
        processName: String,
        applicationInfo: ApplicationInfo?,
        classLoader: ClassLoader
    ): Target {
        if (packageName == ANDROID_PACKAGE) {
            return Target(isSystemServer = true, reason = "system-server")
        }
        cachedTargets[classLoader]?.let { return it }

        val hostPackage = applicationInfo?.packageName
            ?.takeUnless(String::isBlank)
            ?: packageName
        val target = classifySignals(
            packageName = hostPackage,
            processName = processName,
            packageDeclaresInputMethod = packageDeclaresInputMethod(applicationInfo, hostPackage),
            classAvailable = { className -> classAvailable(className, classLoader) }
        )
        if (target.isSupported) {
            cachedTargets[classLoader] = target
        }
        return target
    }

    internal fun classifySignals(
        packageName: String,
        processName: String,
        packageDeclaresInputMethod: Boolean,
        classAvailable: (String) -> Boolean
    ): Target {
        if (packageName == ANDROID_PACKAGE) {
            return Target(isSystemServer = true, reason = "system-server")
        }

        val isPhraseHost = packageName == MIUI_PHRASE_PACKAGE ||
            classAvailable(MIUI_INPUT_PROVIDER)
        if (isPhraseHost) {
            return Target(isPhraseHost = true, reason = "phrase-provider")
        }

        val isWeTypeHost = WETYPE_RUNTIME_MARKERS.any(classAvailable)
        val hasMiuiRuntime = classAvailable(INPUT_METHOD_SERVICE_INJECTOR) ||
            classAvailable(INPUT_METHOD_SERVICE_STUB)
        val hasBottomManager = classAvailable(INPUT_METHOD_BOTTOM_MANAGER)
        val isMiuiImeHost = isWeTypeHost && packageDeclaresInputMethod && hasMiuiRuntime
        return Target(
            isWeTypeHost = isWeTypeHost,
            isMiuiImeHost = isMiuiImeHost,
            requiresGenericMiuiCompatibility = isMiuiImeHost && !hasBottomManager,
            reason = when {
                isWeTypeHost && isMiuiImeHost -> "wetype-miui-ime:$processName"
                isWeTypeHost -> "wetype-service:$processName"
                packageDeclaresInputMethod && hasMiuiRuntime -> "generic-miui-ime-skipped:$processName"
                else -> "no-supported-runtime-feature"
            }
        )
    }

    fun clearCache() {
        cachedTargets.clear()
    }

    private fun classAvailable(className: String, classLoader: ClassLoader): Boolean =
        runCatching { Class.forName(className, false, classLoader) }.isSuccess

    private fun packageDeclaresInputMethod(
        applicationInfo: ApplicationInfo?,
        packageName: String
    ): Boolean {
        val application = currentApplication() ?: return false
        val sourceDir = applicationInfo?.sourceDir?.takeUnless(String::isBlank) ?: return false
        return runCatching {
            val packageManager = application.packageManager
            val packageInfo = packageManager.getPackageArchiveInfo(
                sourceDir,
                PackageManager.GET_SERVICES
            ) ?: return false
            packageInfo.services.orEmpty().any { service ->
                service.enabled &&
                    service.permission == Manifest.permission.BIND_INPUT_METHOD &&
                    service.name.orEmpty().isNotBlank()
            }
        }.getOrDefault(false)
    }

    private fun currentApplication(): Application? = runCatching {
        val activityThread = Class.forName("android.app.ActivityThread")
        activityThread.getDeclaredMethod("currentApplication").invoke(null) as? Application
    }.getOrNull()
}
