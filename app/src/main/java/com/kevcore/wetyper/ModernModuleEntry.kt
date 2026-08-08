package com.kevcore.wetyper

import android.app.Application
import android.util.Log
import com.xposed.wetypehook.MainHook
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.ModernXposedBackend
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/**
 * Native libxposed API 102 entry.
 */
class ModernModuleEntry : XposedModule() {
    private val mainHook = MainHook()
    private var processName: String? = null

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        processName = param.processName
        HookEnvironment.attach(ModernXposedBackend(this))
        mainHook.initModern(moduleApplicationInfo.sourceDir)
        log(Log.INFO, TAG, "API 102 module loaded process=$processName")
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!isScopedPackage(param.packageName)) return
        try {
            val readyProcessName = processName
                ?.takeUnless { it.isBlank() }
                ?: Application.getProcessName()
            mainHook.handleModernPackage(
                param.packageName,
                readyProcessName,
                param.applicationInfo,
                param.classLoader
            )
            log(Log.INFO, TAG, "Native package=${param.packageName} process=$readyProcessName")
        } catch (throwable: Throwable) {
            log(Log.ERROR, TAG, "Failed native package=${param.packageName}", throwable)
        }
    }

    private companion object {
        const val TAG = "WeTyperModern"

        fun isScopedPackage(packageName: String): Boolean =
            packageName == "android" ||
                packageName == "com.monet.wetype" ||
                packageName == "com.google.weboard" ||
                packageName == "com.miui.phrase" ||
                packageName == "com.tencent.wetype" ||
                packageName == "com.apple.wetype" ||
                packageName == "com.miku.wetype" ||
                packageName == "com.xiaomi.hyper"
    }
}
