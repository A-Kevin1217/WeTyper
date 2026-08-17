package com.kevcore.wetyper

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.util.Log
import com.xposed.wetypehook.MainHook
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.ModernXposedBackend
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.HotReloadingParam
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.libxposed.api.XposedModuleInterface.SystemServerStartingParam
import java.util.concurrent.ConcurrentHashMap

/**
 * Native libxposed API 102 entry.
 */
class ModernModuleEntry : XposedModule() {
    private val mainHook = MainHook()
    private val activeTargets = LinkedHashMap<String, ActiveTargetState>()
    private val defaultClassLoaders = ConcurrentHashMap<String, ClassLoader>()
    private val runtimeClassLoaders = ConcurrentHashMap<String, ClassLoader>()
    private var processName: String? = null

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        processName = param.processName
        HookEnvironment.attach(ModernXposedBackend(this))
        mainHook.initModern(moduleApplicationInfo.sourceDir)
        ModernXposedServiceBridge.register(mainHook::onModernRemotePreferencesAvailable)
        log(Log.INFO, TAG, "API 102 module loaded process=$processName")
    }

    override fun onPackageLoaded(param: PackageLoadedParam) {
        defaultClassLoaders[param.packageName] = param.defaultClassLoader
        log(
            Log.INFO,
            TAG,
            "API 101/102 package loaded package=${param.packageName} " +
                "defaultLoader=${param.defaultClassLoader.javaClass.name}"
        )
    }

    override fun onPackageReady(param: PackageReadyParam) {
        try {
            defaultClassLoaders[param.packageName] = param.defaultClassLoader
            runtimeClassLoaders[param.packageName] = param.classLoader
            val readyProcessName = processName
                ?.takeUnless { it.isBlank() }
                ?: Application.getProcessName()
            val target = mainHook.handleModernPackage(
                param.packageName,
                readyProcessName,
                param.applicationInfo,
                param.classLoader
            )
            if (target.isSupported) {
                recordActiveTarget(param, readyProcessName)
            } else {
                removeActiveTarget(param.packageName)
                runtimeClassLoaders.remove(param.packageName)
            }
            log(Log.INFO, TAG, "Native package=${param.packageName} process=$readyProcessName reason=${target.reason}")
        } catch (throwable: Throwable) {
            log(Log.ERROR, TAG, "Failed native package=${param.packageName}", throwable)
        }
    }

    override fun onSystemServerStarting(param: SystemServerStartingParam) {
        try {
            recordActiveTarget(
                ActiveTargetState(
                    packageName = ANDROID_PACKAGE,
                    processName = ANDROID_PACKAGE,
                    sourceDir = null,
                    publicSourceDir = null,
                    splitSourceDirs = null,
                    splitPublicSourceDirs = null
                )
            )
            runtimeClassLoaders[ANDROID_PACKAGE] = param.classLoader
            mainHook.handleModernPackage(
                ANDROID_PACKAGE,
                ANDROID_PACKAGE,
                null,
                param.classLoader
            )
            log(Log.INFO, TAG, "Native system server ready")
        } catch (throwable: Throwable) {
            log(Log.ERROR, TAG, "Failed native system server", throwable)
        }
    }

    override fun onHotReloading(param: HotReloadingParam): Boolean {
        param.setSavedInstanceState(activeTargetsBundle())
        mainHook.prepareForHotReload()
        HookEnvironment.prepareForHotReload()
        log(Log.INFO, TAG, "API 102 hot reload prepared targets=${activeTargets.size}")
        return true
    }

    override fun onHotReloaded(param: HotReloadedParam) {
        processName = param.processName
        HookEnvironment.attach(ModernXposedBackend(this))
        mainHook.initModern(moduleApplicationInfo.sourceDir)
        ModernXposedServiceBridge.register(mainHook::onModernRemotePreferencesAvailable)

        val targets = (param.savedInstanceState as? Bundle).toActiveTargets()
        synchronized(activeTargets) {
            activeTargets.clear()
            targets.forEach { target -> activeTargets[target.packageName] = target }
        }
        if (targets.isEmpty()) {
            HookEnvironment.finishHotReload(param.oldHookHandles)
            log(Log.INFO, TAG, "API 102 hot reload completed without active targets")
            return
        }

        targets.forEach { target ->
            runCatching {
                val classLoader = resolveHotReloadClassLoader(target, param.oldHookHandles)
                runtimeClassLoaders[target.packageName] = classLoader
                mainHook.handleModernPackage(
                    target.packageName,
                    target.processName.ifBlank { param.processName },
                    target.applicationInfo(),
                    classLoader
                )
            }.onFailure { throwable ->
                log(Log.ERROR, TAG, "Failed hot reload target=${target.packageName}", throwable)
            }
        }
        HookEnvironment.finishHotReload(param.oldHookHandles)
        log(Log.INFO, TAG, "API 102 hot reload completed targets=${targets.size}")
    }

    private fun recordActiveTarget(target: ActiveTargetState) {
        synchronized(activeTargets) {
            activeTargets[target.packageName] = target
        }
    }

    private fun removeActiveTarget(packageName: String) {
        synchronized(activeTargets) {
            activeTargets.remove(packageName)
        }
    }

    private fun recordActiveTarget(param: PackageReadyParam, targetProcessName: String) {
        recordActiveTarget(
            ActiveTargetState(
                packageName = param.packageName,
                processName = targetProcessName,
                sourceDir = param.applicationInfo.sourceDir,
                publicSourceDir = param.applicationInfo.publicSourceDir,
                splitSourceDirs = param.applicationInfo.splitSourceDirs?.clone(),
                splitPublicSourceDirs = param.applicationInfo.splitPublicSourceDirs?.clone()
            )
        )
    }

    private fun activeTargetsBundle(): Bundle {
        val snapshot = synchronized(activeTargets) { activeTargets.values.toList() }
        return Bundle(snapshot.size * 7 + 1).apply {
            putInt(STATE_TARGET_COUNT, snapshot.size)
            snapshot.forEachIndexed { index, target ->
                putString("$STATE_PACKAGE_NAME.$index", target.packageName)
                putString("$STATE_PROCESS_NAME.$index", target.processName)
                putString("$STATE_SOURCE_DIR.$index", target.sourceDir)
                putString("$STATE_PUBLIC_SOURCE_DIR.$index", target.publicSourceDir)
                putStringArray("$STATE_SPLIT_SOURCE_DIRS.$index", target.splitSourceDirs)
                putStringArray("$STATE_SPLIT_PUBLIC_SOURCE_DIRS.$index", target.splitPublicSourceDirs)
            }
        }
    }

    private fun Bundle?.toActiveTargets(): List<ActiveTargetState> {
        if (this == null) return emptyList()
        val count = getInt(STATE_TARGET_COUNT, 0)
        return (0 until count).mapNotNull { index ->
            val packageName = getString("$STATE_PACKAGE_NAME.$index")?.takeUnless { it.isBlank() }
                ?: return@mapNotNull null
            ActiveTargetState(
                packageName = packageName,
                processName = getString("$STATE_PROCESS_NAME.$index").orEmpty(),
                sourceDir = getString("$STATE_SOURCE_DIR.$index"),
                publicSourceDir = getString("$STATE_PUBLIC_SOURCE_DIR.$index"),
                splitSourceDirs = getStringArray("$STATE_SPLIT_SOURCE_DIRS.$index"),
                splitPublicSourceDirs = getStringArray("$STATE_SPLIT_PUBLIC_SOURCE_DIRS.$index")
            )
        }
    }

    private fun ActiveTargetState.applicationInfo(): ApplicationInfo? {
        val target = this
        if (sourceDir.isNullOrBlank() &&
            publicSourceDir.isNullOrBlank() &&
            splitSourceDirs.isNullOrEmpty() &&
            splitPublicSourceDirs.isNullOrEmpty()
        ) {
            return null
        }
        return ApplicationInfo().apply {
            packageName = target.packageName
            sourceDir = target.sourceDir
            publicSourceDir = target.publicSourceDir ?: target.sourceDir
            splitSourceDirs = target.splitSourceDirs?.clone()
            splitPublicSourceDirs = target.splitPublicSourceDirs?.clone()
        }
    }

    private fun resolveHotReloadClassLoader(
        target: ActiveTargetState,
        oldHandles: List<XposedInterface.HookHandle>
    ): ClassLoader {
        currentApplicationClassLoader(target)?.let { return it }
        runtimeClassLoaders[target.packageName]?.let { return it }

        val targetPrefix = target.packageName.takeIf { it != ANDROID_PACKAGE }
        val matchedLoader = oldHandles.asSequence()
            .map { handle -> handle.executable.declaringClass }
            .firstOrNull { clazz ->
                targetPrefix != null && clazz.name.startsWith(targetPrefix)
            }
            ?.classLoader
        if (matchedLoader != null) return matchedLoader

        defaultClassLoaders[target.packageName]?.let { return it }
        Thread.currentThread().contextClassLoader?.let { loader ->
            if (!loader.javaClass.name.contains("BootClassLoader")) return loader
        }

        val appLoader = oldHandles.asSequence()
            .mapNotNull { handle -> handle.executable.declaringClass.classLoader }
            .firstOrNull { loader ->
                val name = loader.javaClass.name
                !name.contains("BootClassLoader") && !name.contains("PathClassLoader[DexPathList[]")
            }
        return appLoader ?: ClassLoader.getSystemClassLoader()
    }

    private fun currentApplicationClassLoader(target: ActiveTargetState): ClassLoader? {
        if (target.packageName == ANDROID_PACKAGE) return null
        val application = runCatching {
            val activityThread = Class.forName("android.app.ActivityThread")
            val currentApplication = activityThread.getDeclaredMethod("currentApplication")
            currentApplication.isAccessible = true
            currentApplication.invoke(null) as? Application
        }.getOrNull() ?: return null
        if (application.packageName != target.packageName) return null
        return application.classLoader
    }

    private data class ActiveTargetState(
        val packageName: String,
        val processName: String,
        val sourceDir: String?,
        val publicSourceDir: String?,
        val splitSourceDirs: Array<String>?,
        val splitPublicSourceDirs: Array<String>?
    )

    private companion object {
        const val TAG = "WeTyperModern"
        const val ANDROID_PACKAGE = "android"
        const val STATE_TARGET_COUNT = "target_count"
        const val STATE_PACKAGE_NAME = "package_name"
        const val STATE_PROCESS_NAME = "process_name"
        const val STATE_SOURCE_DIR = "source_dir"
        const val STATE_PUBLIC_SOURCE_DIR = "public_source_dir"
        const val STATE_SPLIT_SOURCE_DIRS = "split_source_dirs"
        const val STATE_SPLIT_PUBLIC_SOURCE_DIRS = "split_public_source_dirs"
    }
}
