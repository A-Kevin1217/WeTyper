package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Np107CompatibilityContractsTest {
    private val modernEntry = File(
        "src/main/java/com/kevcore/wetyper/ModernModuleEntry.kt"
    ).readText()
    private val serviceBridge = File(
        "src/main/java/com/kevcore/wetyper/ModernXposedServiceBridge.kt"
    ).readText()
    private val xposedCompat = File(
        "src/main/java/com/xposed/wetypehook/xposed/XposedCompat.kt"
    ).readText()
    private val coordinator = File(
        "src/main/java/com/kevcore/wetyper/RemoteConfigSyncCoordinator.kt"
    ).readText()
    private val application = File(
        "src/main/java/com/kevcore/wetyper/WeTyperApplication.kt"
    ).readText()
    private val settings = File(
        "src/main/java/com/kmodules/wxswipe/SettingsActivity.kt"
    ).readText()
    private val mainHook = File(
        "src/main/java/com/xposed/wetypehook/MainHook.kt"
    ).readText()

    @Test fun modernLifecycleSeparatesDefaultAndRuntimeClassLoaders() {
        val loaded = modernEntry.substringAfter("override fun onPackageLoaded(")
            .substringBefore("override fun onPackageReady(")
        val ready = modernEntry.substringAfter("override fun onPackageReady(")
            .substringBefore("override fun onSystemServerStarting(")

        assertTrue(loaded.contains("defaultClassLoaders[param.packageName] = param.defaultClassLoader"))
        assertFalse(loaded.contains("mainHook.handleModernPackage("))
        assertTrue(ready.contains("runtimeClassLoaders[param.packageName] = param.classLoader"))
        assertTrue(ready.contains("param.defaultClassLoader"))
        assertTrue(ready.contains("param.classLoader"))
        assertTrue(ready.contains("mainHook.handleModernPackage("))
    }

    @Test fun hotReloadPreservesSplitApkApplicationInfo() {
        assertTrue(modernEntry.contains("publicSourceDir = param.applicationInfo.publicSourceDir"))
        assertTrue(modernEntry.contains("splitSourceDirs = param.applicationInfo.splitSourceDirs?.clone()"))
        assertTrue(modernEntry.contains("splitPublicSourceDirs = param.applicationInfo.splitPublicSourceDirs?.clone()"))
        assertTrue(modernEntry.contains("putStringArray(\"\$STATE_SPLIT_SOURCE_DIRS.\$index\""))
        assertTrue(modernEntry.contains("putStringArray(\"\$STATE_SPLIT_PUBLIC_SOURCE_DIRS.\$index\""))
        assertTrue(modernEntry.contains("splitSourceDirs = target.splitSourceDirs?.clone()"))
        assertTrue(modernEntry.contains("splitPublicSourceDirs = target.splitPublicSourceDirs?.clone()"))
        assertTrue(
            modernEntry.indexOf("currentApplicationClassLoader(target)") <
                modernEntry.indexOf("defaultClassLoaders[target.packageName]")
        )
    }

    @Test fun embeddedServiceBridgeHandlesLateBinderAndDeathOffMainThread() {
        assertTrue(serviceBridge.contains("XposedServiceHelper.OnServiceListener"))
        assertTrue(serviceBridge.contains("XposedService.API_102"))
        assertTrue(serviceBridge.contains("XposedService.PROP_CAP_REMOTE"))
        assertTrue(serviceBridge.contains("Executors.newSingleThreadExecutor"))
        assertTrue(serviceBridge.contains("PREFERENCE_GROUPS.forEach"))
        assertTrue(serviceBridge.contains("dispatchReady(currentGeneration)"))
        assertTrue(serviceBridge.contains("override fun onServiceDied("))
        assertTrue(serviceBridge.contains("preferenceCache.clear()"))
        assertTrue(modernEntry.contains("ModernXposedServiceBridge.register("))
    }

    @Test fun embeddedRemoteStorePrecedesOrdinaryModuleFallback() {
        val remotePreferences = xposedCompat.substringAfter(
            "fun remotePreferencesOrNull(name: String): SharedPreferences?"
        ).substringBefore("fun openRemoteFile(")
        val remoteFiles = xposedCompat.substringAfter(
            "fun openRemoteFile(name: String): ParcelFileDescriptor"
        ).substringBefore("fun prepareForHotReload()")

        assertTrue(
            remotePreferences.indexOf("ModernXposedServiceBridge.remotePreferencesOrNull(name)") <
                remotePreferences.indexOf("backend?.remotePreferences(name)")
        )
        assertTrue(
            remoteFiles.indexOf("ModernXposedServiceBridge.openRemoteFileOrNull(name)") <
                remoteFiles.indexOf("backend?.openRemoteFile(name)")
        )
        assertTrue(remoteFiles.contains("ModernXposedServiceBridge.listRemoteFilesOrNull()"))
    }

    @Test fun remoteSyncIsIncrementalAndTruncatesReplacedResources() {
        assertTrue(coordinator.contains("requestedGroups: Set<String>"))
        assertTrue(coordinator.contains("\"swipe_actions\" !in selectedGroups"))
        assertTrue(coordinator.contains("REMOTE_RESOURCE_STATE_PREFS"))
        assertTrue(coordinator.contains("remote.listRemoteFiles().toSet()"))
        assertTrue(coordinator.contains("output.channel.truncate(0L)"))
        assertTrue(coordinator.contains("output.channel.position(0L)"))
        assertTrue(coordinator.contains("output.fd.sync()"))
    }

    @Test fun settingsRemoteIoRunsOnTheApplicationWorker() {
        assertTrue(application.contains("Executors.newSingleThreadExecutor"))
        assertTrue(application.contains("fun syncRemoteConfigurationAsync("))
        assertTrue(application.contains("remoteWorker.execute"))
        assertTrue(application.contains("mainHandler.post(onComplete)"))
        assertTrue(settings.contains("app.syncRemoteConfigurationAsync(\"settings-startup-broadcast\""))
        assertTrue(settings.contains("app.syncRemoteConfigurationAsync(\"settings-action-broadcast\""))
        assertTrue(settings.contains("withContext(Dispatchers.IO)"))
    }

    @Test fun lateActivationCanInstallFeatureHooksAtImeStart() {
        assertTrue(
            mainHook.contains(
                "installActivatedWeTypeFeatureHooks(sourcePackage, processName, \"onStartInputView\")"
            )
        )
    }
}
