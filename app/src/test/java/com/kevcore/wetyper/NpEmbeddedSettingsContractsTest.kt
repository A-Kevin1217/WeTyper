package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NpEmbeddedSettingsContractsTest {
    private val embeddedSettings = File(
        "src/main/java/com/xposed/wetypehook/WetyperEmbeddedSettings.kt"
    ).readText()
    private val mainHook = File(
        "src/main/java/com/xposed/wetypehook/MainHook.kt"
    ).readText()
    private val modernEntry = File(
        "src/main/java/com/kevcore/wetyper/ModernModuleEntry.kt"
    ).readText()
    private val moduleRuntime = File(
        "src/main/java/com/xposed/wetypehook/ModuleRuntime.kt"
    ).readText()
    private val xposedCompat = File(
        "src/main/java/com/xposed/wetypehook/xposed/XposedCompat.kt"
    ).readText()
    private val modernSwipeHooks = File(
        "src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt"
    ).readText()
    private val weTypeSettings = File(
        "src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt"
    ).readText()
    private val runtimeTargetClassifier = File(
        "src/main/java/com/xposed/wetypehook/RuntimeTargetClassifier.kt"
    ).readText()

    private fun block(start: String, end: String): String {
        val startIndex = embeddedSettings.indexOf(start)
        val endIndex = embeddedSettings.indexOf(end, startIndex + start.length)
        assertTrue("Missing block start: $start", startIndex >= 0)
        assertTrue("Missing block end: $end", endIndex > startIndex)
        return embeddedSettings.substring(startIndex, endIndex)
    }

    @Test fun npEmbeddedDialogOpenIsCrashGuardedOnAllPaths() {
        assertTrue(embeddedSettings.contains("private fun showDialogSafely("))

        val showFunction = block(
            "fun show(activity: Activity): Boolean",
            "private fun showDialogSafely("
        )
        assertTrue(showFunction.contains("return@runCatching showDialogSafely("))
        assertTrue(showFunction.contains("Handler(Looper.getMainLooper()).post"))
        assertTrue(showFunction.contains("showDialogSafely("))
        assertTrue(showFunction.contains("uncaughtExceptionHandler = Thread.UncaughtExceptionHandler"))
    }

    @Test fun npEmbeddedDialogFailureDoesNotEscapeAboutActivity() {
        val safeDialog = block(
            "private fun showDialogSafely(",
            "fun shouldPreferEmbedded(activity: Activity): Boolean"
        )
        assertTrue(safeDialog.contains("activity.isFinishing || activity.isDestroyed"))
        assertTrue(safeDialog.contains("return runCatching"))
        assertTrue(safeDialog.contains("showDialog(activity, moduleContext, prefs, resultOwner)"))
        assertTrue(safeDialog.contains("resultOwners.remove(activity)"))
        assertTrue(safeDialog.contains("getOrDefault(false)"))
    }

    @Test fun npEmbeddedDialogReleasesActivityOwnerOnDismiss() {
        val dialog = block(
            "private fun showDialog(",
            "private class EmbeddedResultOwner("
        )
        assertTrue(dialog.contains("activity: Activity"))
        assertTrue(dialog.contains("ComponentDialog(activity"))
        assertTrue(dialog.contains("dialog.setOnDismissListener"))
        assertTrue(dialog.contains("resultOwners.remove(activity)"))
        assertTrue(dialog.contains("dialog.show()"))
    }

    @Test fun npHomeEntryFollowsLateMountedReactHeader() {
        assertTrue(mainHook.contains("private fun hookWeTypeHomeModuleSettingsEntry()"))
        val sync = mainHook.substringAfter("private fun syncWeTypeHomeModuleEntry(activity: Activity)")
            .substringBefore("private fun findHomeModuleEntryView")
        assertTrue(sync.contains("createWeTypeHomeModuleEntry(activity)"))
        assertTrue(sync.contains("installHomeModuleEntryTracker(activity, content, entry)"))
        assertTrue(sync.contains("updateHomeModuleEntryOverlayPosition(activity, content, entry)"))
        assertTrue(sync.contains("Diagnostic: WeType home self-drawn module entry attached"))
        assertTrue(sync.contains("entry.bringToFront()"))

        val card = mainHook.substringAfter("private fun createWeTypeHomeModuleEntry(activity: Activity)")
            .substringBefore("private fun openWeTypeSettingsFromHome")
        assertTrue(card.contains("text = \"模块设置\""))
        assertTrue(card.contains("setOnClickListener { openWeTypeSettingsFromHome(activity) }"))
        assertTrue(card.contains("cornerRadius = dp(activity, 12f).toFloat()"))
        assertTrue(card.contains("Gravity.CENTER_VERTICAL"))
    }

    @Test fun npHomeEntryTracksCurrentHeaderAnchorInsideFixedOverlay() {
        val tracker = mainHook.substringAfter("private fun installHomeModuleEntryTracker(")
            .substringBefore("private fun removeHomeModuleEntryTracker")
        val update = mainHook.substringAfter("private fun updateHomeModuleEntryOverlayPosition(")
            .substringBefore("private fun refreshHomeModuleEntryAnchors")
        val anchors = mainHook.substringAfter("private fun refreshHomeModuleEntryAnchors(")
            .substringBefore("private fun resolveWeTypeHomeAnchorFrame")
        assertTrue(tracker.contains("updateHomeModuleEntryOverlayPosition(activity, root, entry)"))
        assertTrue(update.contains("if (entry.parent !== content) return"))
        assertTrue(update.contains("resolveWeTypeHomeAnchorFrame(content, tracker)"))
        assertTrue(update.contains("entry.translationX = 0f"))
        assertTrue(update.contains("entry.translationY = 0f"))
        assertTrue(anchors.contains("findWeTypeHomeHeaderAnchor(content, title)"))
        assertTrue(anchors.contains("tracker.headerAnchorReference = WeakReference(header)"))
        assertTrue(mainHook.contains("private fun findWeTypeHomeHeaderAnchor("))
        assertTrue(mainHook.contains("private fun describeHomeView(view: View?): String"))
    }

    @Test fun npApi101EntryAndResourcePathAreSafeWhenModulePathIsPresent() {
        assertTrue(modernEntry.contains("mainHook.initModern(moduleApplicationInfo.sourceDir)"))
        assertTrue(modernEntry.contains("mainHook.handleModernPackage("))
        assertTrue(runtimeTargetClassifier.contains("packageName == MIUI_PHRASE_PACKAGE"))
        assertTrue(runtimeTargetClassifier.contains("classAvailable(MIUI_INPUT_PROVIDER)"))
        assertTrue(mainHook.contains("fun initModern(moduleApkPath: String?)"))
        assertTrue(mainHook.contains("fun rememberEmbeddedModuleCandidate(apkPath: String?)"))
        assertTrue(mainHook.contains("private fun currentModulePathOrNull(): String?"))
        assertTrue(mainHook.contains("::modulePath.isInitialized && modulePath.isNotBlank()"))
        assertTrue(!mainHook.contains("modulePath.takeIf { ::modulePath.isInitialized }"))
        assertTrue(moduleRuntime.contains("fun updateModuleApkPathFromEmbeddedCandidate(path: String?)"))
        assertTrue(moduleRuntime.contains("configuredModuleApkPath?.takeIf(::isUsableModuleApkPath)"))
        assertTrue(moduleRuntime.contains("private fun isUsableModuleApkPath(path: String?): Boolean"))
        assertTrue(moduleRuntime.contains("META-INF/xposed/java_init.list"))
        assertFalse(moduleRuntime.contains("assets/xposed_init"))
        assertFalse(moduleRuntime.contains("WE-Regular.ttf"))
        assertTrue(mainHook.contains("private const val MIUI_PHRASE_PACKAGE = \"com.miui.phrase\""))
        assertTrue(mainHook.contains("private fun startPackageValidationHook(sourceDir: String?, classLoader: ClassLoader)"))
        assertTrue(mainHook.contains("DexKitBridge.create(sourceDir).use { bridge ->"))
        assertTrue(mainHook.contains("Binder.getCallingUid()"))
        assertTrue(embeddedSettings.contains("ModuleRuntime.updateModuleApkPathFromEmbeddedCandidate(activity.applicationInfo?.sourceDir)"))
    }

    @Test fun npEmbeddedStartupDoesNotRequireRemotePreferencesBridge() {
        assertTrue(xposedCompat.contains("fun remotePreferencesOrNull(name: String): SharedPreferences?"))
        assertTrue(xposedCompat.contains("runCatching { backend?.remotePreferences(name) }.getOrNull()"))

        val bindBlock = mainHook.substringAfter("private fun bindModernPreferences()")
            .substringBefore("private fun startHook(")
        assertTrue(bindBlock.contains("bindModernPreference(\"swipe_actions\")"))
        assertTrue(bindBlock.contains("bindModernPreference(\"wetype_settings\")"))
        assertTrue(bindBlock.contains("bindModernPreference(\"wetyper_activation\")"))
        assertTrue(bindBlock.contains("HookEnvironment.remotePreferencesOrNull(name)"))
        assertTrue(bindBlock.contains("continue startup"))
        assertTrue(!bindBlock.contains("HookEnvironment.remotePreferences(\""))
    }

    @Test fun npEmbeddedSettingsFallsBackToLocalPreferencesWhenRemoteIsUnavailable() {
        val prefsBlock = block(
            "private fun remoteOrLocalPreferences(\n        activity: Activity,\n        modulePreferencesContext: Context?,\n        name: String\n    ): SharedPreferences",
            "private fun showDialogSafely("
        )
        assertTrue(prefsBlock.contains("HookEnvironment.remotePreferencesOrNull(name)"))
        assertTrue(prefsBlock.contains("?: ActionConfig.namedPrefs(modulePreferencesContext ?: activity, name)"))
        assertTrue(!prefsBlock.contains("supportsRemoteResources()"))
        assertTrue(!prefsBlock.contains("HookEnvironment.remotePreferences(name)"))
    }

    @Test fun npEmbeddedImeHooksKeepInstallingWhenRemoteSettingsAreNotReady() {
        val featureInstallBlock = mainHook.substringAfter("private fun installActivatedWeTypeFeatureHooks(")
            .substringBefore("private fun installOppoTransparentNavigationBarHookIfEnabled()")
        assertTrue(featureInstallBlock.contains("activatedWeTypeFeatureHooksInstalled"))
        assertTrue(featureInstallBlock.contains("reason: String"))
        assertTrue(featureInstallBlock.contains("ModernActionSettings.isModuleActivated()"))
        assertTrue(mainHook.contains("installActivatedWeTypeFeatureHooks(sourcePackage, processName, \"application-attach\")"))
        assertTrue(mainHook.contains("installActivatedWeTypeFeatureHooks(sourcePackage, processName, \"onStartInputView\")"))

        val installBlock = modernSwipeHooks.substringAfter("fun install(classLoader: ClassLoader)")
            .substringBefore("private fun captureImeService")
        assertTrue(installBlock.contains("HookEnvironment.remotePreferencesOrNull(ActionConfig.PREFS_NAME)"))
        assertTrue(installBlock.contains("continue with host fallback"))
        assertTrue(installBlock.contains("captureImeService(classLoader)"))
        assertTrue(!installBlock.contains("HookEnvironment.remotePreferences(ActionConfig.PREFS_NAME)"))

        val reloadBlock = weTypeSettings.substringAfter("fun reloadXposedPreferences()")
            .substringBefore("fun configureStorage(")
        assertTrue(reloadBlock.contains("getRemotePrefsLocked() == null"))
        assertTrue(!reloadBlock.contains("supportsRemoteResources()"))

        val remoteBlock = weTypeSettings.substringAfter("private fun getRemotePrefsLocked(): SharedPreferences?")
            .substringBefore("private fun SharedPreferences.toSnapshot()")
        assertTrue(remoteBlock.contains("HookEnvironment.remotePreferencesOrNull(PREF_NAME) ?: return null"))
    }
}
