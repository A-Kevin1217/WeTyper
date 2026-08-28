package com.kevcore.wetyper

import android.content.SharedPreferences
import java.io.File
import org.junit.Assert.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: ActivationSuccessNotificationPolicyTest.kt
class ActivationSuccessNotificationPolicyTest {
    @Test fun notifiesOncePerInactiveToActiveTransition() {
        val prefs = MemoryPreferences()
        assertTrue(ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, true))
        assertFalse(ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, true))
        assertFalse(ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, false))
        assertTrue(ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, true))
        assertFalse(ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, true))
    }
    @Test fun persistedActiveStateSuppressesActivityReentryNotification() {
        val prefs = MemoryPreferences(mapOf(ActivationSuccessNotificationPolicy.KEY_LAST_EFFECTIVE_ACTIVE to true))
        assertFalse(ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, true))
    }
    private class MemoryPreferences(initial: Map<String, Any?> = emptyMap()) : SharedPreferences {
        private val values = initial.toMutableMap()
        override fun getAll(): MutableMap<String, *> = values
        override fun getString(key: String?, defValue: String?): String? = values[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = defValues
        override fun getInt(key: String?, defValue: Int): Int = values[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = values[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = values[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = values.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        private inner class Editor : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?): SharedPreferences.Editor = apply { if (key != null) pending[key] = null }
            override fun clear(): SharedPreferences.Editor = apply { values.clear(); pending.clear() }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() { pending.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }; pending.clear() }
        }
    }
}
// Source: DebugLogRetentionPolicyTest.kt
class DebugLogRetentionPolicyTest {
    @Test fun choicesIncludeBoundedSizesAndUnlimited() {
        assertTrue(DebugLogRetentionPolicy.choicesMb.contentEquals(intArrayOf(16, 32, 64, 128, 256, 0)))
        assertEquals("64 MB", DebugLogRetentionPolicy.label(64))
        assertEquals("无上限", DebugLogRetentionPolicy.label(0))
    }
    @Test fun cappedRetentionDeletesOldestArchivesUntilWithinLimit() {
        val mb = 1024L * 1024L
        val archives = listOf(
            "oldest.zip" to 20L * mb,
            "middle.zip" to 30L * mb,
            "latest.zip" to 40L * mb
        )
        assertEquals(listOf("oldest.zip", "middle.zip"), DebugLogRetentionPolicy.archivesToDelete(archives, 64))
    }
    @Test fun unlimitedRetentionNeverDeletesArchives() {
        assertTrue(DebugLogRetentionPolicy.archivesToDelete(listOf("a.zip" to Long.MAX_VALUE), 0).isEmpty())
    }
}
// Source: FloatingKeyboardLifecyclePolicyTest.kt
class FloatingKeyboardLifecyclePolicyTest {
    @Test fun firstAttachDetachSecondAttachWorksWithoutPermanentSuppress() {
        var snap = FloatingKeyboardLifecyclePolicy.Snapshot()
        assertTrue(FloatingKeyboardLifecyclePolicy.mayAttemptCreate(snap))
        snap = FloatingKeyboardLifecyclePolicy.creating(snap)
        assertEquals(FloatingKeyboardLifecyclePolicy.State.Creating, snap.state)
        snap = FloatingKeyboardLifecyclePolicy.shown(snap, snap.generation)
        assertEquals(FloatingKeyboardLifecyclePolicy.State.Visible, snap.state)
        snap = FloatingKeyboardLifecyclePolicy.detached(snap)
        assertEquals(FloatingKeyboardLifecyclePolicy.State.Detached, snap.state)
        assertTrue(FloatingKeyboardLifecyclePolicy.mayAttemptCreate(snap))
        snap = FloatingKeyboardLifecyclePolicy.creating(snap)
        snap = FloatingKeyboardLifecyclePolicy.shown(snap, snap.generation)
        assertEquals(FloatingKeyboardLifecyclePolicy.State.Visible, snap.state)
        assertFalse(FloatingKeyboardLifecyclePolicy.shouldSuppressPermanently(snap))
    }
    @Test fun partialInitRetriesAndProcessRestartClearsCache() {
        var snap = FloatingKeyboardLifecyclePolicy.creating(FloatingKeyboardLifecyclePolicy.Snapshot())
        snap = FloatingKeyboardLifecyclePolicy.partial(snap, snap.generation)
        assertTrue(FloatingKeyboardLifecyclePolicy.shouldRetryPartial(snap))
        assertTrue(snap.supported)
        snap = FloatingKeyboardLifecyclePolicy.failed(snap, snap.generation)
        assertTrue(snap.supported)
        snap = FloatingKeyboardLifecyclePolicy.processRestart()
        assertEquals(0L, snap.generation)
        assertEquals(FloatingKeyboardLifecyclePolicy.State.Detached, snap.state)
        assertEquals(0, FloatingKeyboardLifecyclePolicy.contentVisibility(true))
        assertEquals(-1, FloatingKeyboardLifecyclePolicy.contentVisibility(false))
        assertTrue(FloatingKeyboardLifecyclePolicy.contentAlpha(false).isNaN())
    }
    @Test fun generationGuardsStaleCallbacks() {
        val creating = FloatingKeyboardLifecyclePolicy.creating(FloatingKeyboardLifecyclePolicy.Snapshot())
        assertFalse(FloatingKeyboardLifecyclePolicy.accepts(creating, 0))
        assertTrue(FloatingKeyboardLifecyclePolicy.accepts(creating, creating.generation))
        val staleShown = FloatingKeyboardLifecyclePolicy.shown(creating, creating.generation - 1)
        assertEquals(FloatingKeyboardLifecyclePolicy.State.Creating, staleShown.state)
    }
}
// Source: ImeRestartFallbackNoticePolicyTest.kt
class ImeRestartFallbackNoticePolicyTest {
    @Test fun firstUsableFallbackShowsNoticeAndAcknowledges() {
        val decision = ImeRestartFallbackNoticePolicy.observe(
            acknowledged = false,
            rootAvailable = false,
            shizukuAuthorized = true
        )
        assertTrue(decision.showFallbackNotice)
        assertTrue(decision.acknowledged)
    }
    @Test fun repeatedUsableFallbackIsSilentWithoutSkippingStateProbe() {
        val decision = ImeRestartFallbackNoticePolicy.observe(
            acknowledged = true,
            rootAvailable = false,
            shizukuAuthorized = true
        )
        assertFalse(decision.showFallbackNotice)
        assertTrue(decision.acknowledged)
        val controller = controllerSource()
        val restart = controller.substringAfter("fun restart(").substringBefore("private fun probeShizuku")
        assertTrue(restart.contains("val shizukuFirst = probeShizuku()"))
        assertTrue(restart.contains("if (allowShizukuFallback && shizukuFirst.usable)"))
        assertTrue(restart.contains("val targetPackage = resolveRestartTargetPackage(currentImeId)"))
        assertTrue(restart.contains("val root = runRoot(plan.command)"))
        assertTrue(restart.contains("bindAndRun(currentImeId, targetPackage, diagnosticId)"))
    }
    @Test fun rootAvailabilityResetsAcknowledgementAndUsesRootSuccessPath() {
        val decision = ImeRestartFallbackNoticePolicy.observe(
            acknowledged = true,
            rootAvailable = true,
            shizukuAuthorized = true
        )
        assertFalse(decision.showFallbackNotice)
        assertFalse(decision.acknowledged)
        assertTrue(controllerSource().contains("Root 已执行进程重载；请重新打开微信输入法以应用配置"))
    }
    @Test fun revokedShizukuResetsAcknowledgementAndSurfacesCurrentAuthorizationError() {
        val decision = ImeRestartFallbackNoticePolicy.observe(
            acknowledged = true,
            rootAvailable = false,
            shizukuAuthorized = false
        )
        assertFalse(decision.showFallbackNotice)
        assertFalse(decision.acknowledged)
        assertTrue(controllerSource().contains("Shizuku 未授权（需要用户主动授权）"))
    }
    @Test fun binderOutageDoesNotRearmNoticeButStillSurfacesFailure() {
        val decision = ImeRestartFallbackNoticePolicy.observe(
            acknowledged = true,
            rootAvailable = false,
            shizukuAuthorized = null
        )
        assertFalse(decision.showFallbackNotice)
        assertTrue(decision.acknowledged)
        assertTrue(controllerSource().contains("Shizuku 未运行或服务未连接"))
    }
    @Test fun executionBindingAndHostAckFailuresRemainVisibleAndSuccessIsNotFailure() {
        val controller = controllerSource()
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(controller.contains("Shizuku 重载失败："))
        assertTrue(controller.contains("Root ${'$'}{root.failure.ifBlank { \"执行失败\" }}，正在改用 Shizuku 重载"))
        assertTrue(controller.contains("Shizuku UserService 连接超时"))
        assertTrue(controller.contains("Shizuku 已执行进程重载；请重新打开微信输入法以应用配置"))
        assertFalse(controller.contains("Shizuku 重载失败：${'$'}{result.removePrefix(\"OK:\")}"))
        assertTrue(settings.contains("imeRestartController.restart("))
        assertTrue(settings.contains("requestId = requestId"))
        assertTrue(settings.contains("delay(MODULE_RELOAD_RESULT_TIMEOUT_MS)"))
        assertTrue(settings.contains("未观测到输入法重载完成，请打开微信输入法后重试"))
    }
    @Test fun authorizationLossThenReturnReNoticesExactlyOnce() {
        val first = ImeRestartFallbackNoticePolicy.observe(false, false, true)
        val repeated = ImeRestartFallbackNoticePolicy.observe(first.acknowledged, false, true)
        val revoked = ImeRestartFallbackNoticePolicy.observe(repeated.acknowledged, false, false)
        val returned = ImeRestartFallbackNoticePolicy.observe(revoked.acknowledged, false, true)
        assertEquals(listOf(true, false, false, true), listOf(
            first.showFallbackNotice,
            repeated.showFallbackNotice,
            revoked.showFallbackNotice,
            returned.showFallbackNotice
        ))
    }
    @Test fun acknowledgementUsesDedicatedPersistentConsentPreference() {
        val controller = controllerSource()
        val consent = File("src/main/java/com/kevcore/wetyper/OptionalRestartConsentPolicy.kt").readText()
        assertTrue(consent.contains("KEY_ROOT_MISSING_SHIZUKU_FALLBACK_ACKNOWLEDGED"))
        assertTrue(controller.contains("consentPrefs.getBoolean("))
        assertTrue(controller.contains("KEY_ROOT_MISSING_SHIZUKU_FALLBACK_ACKNOWLEDGED"))
        assertTrue(controller.contains("decision.acknowledged"))
    }
    private fun controllerSource(): String =
        File("src/main/java/com/kevcore/wetyper/ShizukuImeRestartController.kt").readText()
}
// Source: LocalModeConfigPropagationPolicyTest.kt
class LocalModeConfigPropagationPolicyTest {
    @Test fun standaloneCommitMirrorsRemoteThenColdStartReadsRemote() {
        val local = LocalModeConfigPropagationPolicy.StoreSnapshot(
            values = mapOf("appearance_enabled" to true, "config_version" to 3L),
            revision = 3L
        )
        val remoteBefore = LocalModeConfigPropagationPolicy.StoreSnapshot(
            values = mapOf("appearance_enabled" to false),
            revision = 1L
        )
        val result = LocalModeConfigPropagationPolicy.endToEnd(
            local = local,
            remoteBefore = remoteBefore,
            serviceAvailable = true,
            lastAppliedRevision = 1L
        )
        assertTrue(result.remoteCommitted)
        assertTrue(result.applied)
        assertEquals(true, result.remote.values["appearance_enabled"])
        assertEquals(true, result.coldStart.values["appearance_enabled"])
        assertTrue(result.broadcastRevision > 1L)
        val coldOnly = LocalModeConfigPropagationPolicy.coldStartRead(
            remote = result.remote,
            broadcastOverride = LocalModeConfigPropagationPolicy.StoreSnapshot(mapOf("appearance_enabled" to false), revision = 999L)
        )
        assertEquals(true, coldOnly.values["appearance_enabled"])
    }
    @Test fun unavailableServiceDoesNotClaimRemoteCommit() {
        val result = LocalModeConfigPropagationPolicy.endToEnd(
            local = LocalModeConfigPropagationPolicy.StoreSnapshot(mapOf("k" to 1), 2L),
            remoteBefore = LocalModeConfigPropagationPolicy.StoreSnapshot(emptyMap(), 0L),
            serviceAvailable = false,
            lastAppliedRevision = 0L
        )
        assertFalse(result.remoteCommitted)
        assertFalse(result.applied)
    }
    @Test fun revisionIsMonotonicAndStaleBroadcastRejected() {
        assertEquals(5L, LocalModeConfigPropagationPolicy.nextRevision(4L))
        val remote = LocalModeConfigPropagationPolicy.StoreSnapshot(mapOf("a" to 1), 4L)
        val stale = LocalModeConfigPropagationPolicy.applyBroadcast(remote, 3L, lastAppliedRevision = 4L)
        assertFalse(stale.second)
        val fresh = LocalModeConfigPropagationPolicy.applyBroadcast(remote, 5L, lastAppliedRevision = 4L)
        assertTrue(fresh.second)
    }
}
// Source: MaterialStartupRecoveryPolicyTest.kt
class MaterialStartupRecoveryPolicyTest {
    private fun snap(
        marker: Boolean = false,
        requested: Int? = null,
        lkg: Int? = null,
        recovered: Int? = null,
        explicit: Boolean = false
    ) = MaterialStartupRecoveryPolicy.Snapshot(
        hasAttemptMarker = marker,
        requestedEffect = requested,
        lastKnownGoodEffect = lkg,
        recoveredRequestedEffect = recovered,
        explicitUserAttempt = explicit
    )
    @Test fun firstStartupSetsAttemptMarkerForSafeDefaultSurface() {
        val decision = MaterialStartupRecoveryPolicy.decide(snap())
        assertFalse(decision.shouldRecover)
        assertTrue(decision.shouldSetAttemptMarker)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, decision.effectiveEffect)
        assertEquals(MaterialStartupRecoveryPolicy.REASON_FIRST_START, decision.attemptReason)
    }
    @Test fun staleAttemptUsesSafeRendererAndPreservesRequestedSelection() {
        val decision = MaterialStartupRecoveryPolicy.decide(
            snap(marker = true, requested = SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        )
        assertTrue(decision.shouldRecover)
        assertFalse(decision.shouldSetAttemptMarker)
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL, decision.effectiveEffect)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, decision.recoveredRequestedEffect)
        assertTrue(decision.restoreLastKnownGood)
        assertEquals(MaterialStartupRecoveryPolicy.REASON_UNCLEARED_ATTEMPT, decision.attemptReason)
    }
    @Test fun persistedLiquidGlassStartsNormallyAndMarksTheMaterialAttempt() {
        val decision = MaterialStartupRecoveryPolicy.decide(
            snap(requested = SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS)
        )
        assertFalse(decision.shouldRecover)
        assertTrue(decision.shouldSetAttemptMarker)
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS, decision.effectiveEffect)
        assertEquals(
            SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS,
            decision.attemptRequestedEffect
        )
        assertEquals(MaterialStartupRecoveryPolicy.REASON_FIRST_START, decision.attemptReason)
    }
    @Test fun consecutiveStartupAfterRecoveryDoesNotRetryRecoveredMaterial() {
        val decision = MaterialStartupRecoveryPolicy.decide(
            snap(requested = SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, recovered = SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        )
        assertFalse(decision.shouldRecover)
        assertTrue(decision.shouldSetAttemptMarker)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, decision.effectiveEffect)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, decision.recoveredRequestedEffect)
    }
    @Test fun staleAttemptAlwaysFallsBackWithoutChangingTheRecoveredSelection() {
        val decision = MaterialStartupRecoveryPolicy.decide(
            snap(marker = true, requested = SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, lkg = SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        )
        assertTrue(decision.shouldRecover)
        assertTrue(decision.restoreLastKnownGood)
        assertFalse(decision.shouldSetAttemptMarker)
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL, decision.effectiveEffect)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, decision.recoveredRequestedEffect)
    }
    @Test fun recoveredMaterialIsNotRetriedOnTheNextColdStart() {
        val decision = MaterialStartupRecoveryPolicy.decide(
            snap(
                requested = SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS,
                recovered = SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS
            )
        )
        assertTrue(decision.shouldRecover)
        assertFalse(decision.shouldSetAttemptMarker)
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL, decision.effectiveEffect)
        assertEquals(SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS, decision.recoveredRequestedEffect)
        assertEquals(MaterialStartupRecoveryPolicy.REASON_PREVIOUS_RECOVERY, decision.attemptReason)
    }
    @Test fun successfulStableFrameClearsMarkerAndStoresLastKnownGood() {
        val update = MaterialStartupRecoveryPolicy.success(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS)
        assertTrue(update.clearAttemptMarker)
        assertTrue(update.clearRecoveredRequest)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, update.lastKnownGoodEffect)
    }
    @Test fun explicitUserAttemptAllowsRetryingRecoveredMaterialAndSetsFreshMarker() {
        val decision = MaterialStartupRecoveryPolicy.decide(
            snap(requested = SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, recovered = SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, explicit = true)
        )
        assertFalse(decision.shouldRecover)
        assertTrue(decision.shouldSetAttemptMarker)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, decision.effectiveEffect)
        assertEquals(MaterialStartupRecoveryPolicy.REASON_USER_REQUEST, decision.attemptReason)
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS, decision.recoveredRequestedEffect)
    }
    @Test fun invalidPersistedEffectFailsClosedThroughSanitization() {
        val decision = MaterialStartupRecoveryPolicy.decide(snap(requested = 99))
        assertEquals(SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID, decision.effectiveEffect)
        assertNull(decision.recoveredRequestedEffect)
    }
    @Test fun legacyRecoveryRestoresLiquidSelectionOnlyOnce() {
        assertEquals(
            SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS,
            MaterialStartupRecoveryPolicy.restoreLegacyRecoveredSelection(
                canonicalEffect = SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL,
                recoveredEffect = SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS,
                alreadyMigrated = false
            )
        )
        assertNull(
            MaterialStartupRecoveryPolicy.restoreLegacyRecoveredSelection(
                canonicalEffect = SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL,
                recoveredEffect = SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS,
                alreadyMigrated = true
            )
        )
        assertNull(
            MaterialStartupRecoveryPolicy.restoreLegacyRecoveredSelection(
                canonicalEffect = SettingsBottomBarMaterialPolicy.EFFECT_FROSTED_GLASS,
                recoveredEffect = SettingsBottomBarMaterialPolicy.EFFECT_LIQUID_GLASS,
                alreadyMigrated = false
            )
        )
    }
}
// Source: OptionalRestartConsentPolicyTest.kt
class OptionalRestartConsentPolicyTest {
    @Test fun authorizationIntroductionAppearsOnlyOnce() {
        assertEquals(OptionalRestartConsentPolicy.Prompt.ShowOnce,
            OptionalRestartConsentPolicy.prompt(false, false, false))
        assertEquals(OptionalRestartConsentPolicy.Prompt.Suppressed,
            OptionalRestartConsentPolicy.prompt(true, false, false))
        assertEquals(OptionalRestartConsentPolicy.Prompt.Suppressed,
            OptionalRestartConsentPolicy.prompt(true, true, false))
    }
    @Test fun permanentCancelSuppressesRequestsUntilManualRestore() {
        assertFalse(OptionalRestartConsentPolicy.shouldRequestAuthorization(true, true))
        assertFalse(OptionalRestartConsentPolicy.shouldRequestAuthorization(false, false))
        assertTrue(OptionalRestartConsentPolicy.shouldRequestAuthorization(true, false))
        assertEquals(OptionalRestartConsentPolicy.Prompt.ManualSettingsOnly,
            OptionalRestartConsentPolicy.prompt(true, true, true))
    }
    @Test fun ordinaryReloadAndPrivilegedRestartAreSeparate() {
        assertEquals(OptionalRestartConsentPolicy.ReloadMode.OrdinaryPartial,
            OptionalRestartConsentPolicy.mode(false, false))
        assertEquals(OptionalRestartConsentPolicy.ReloadMode.OrdinaryPartial,
            OptionalRestartConsentPolicy.mode(true, false))
        assertEquals(OptionalRestartConsentPolicy.ReloadMode.PrivilegedForceStop,
            OptionalRestartConsentPolicy.mode(true, true))
        assertTrue(OptionalRestartConsentPolicy.ordinaryReloadMessage().contains("部分效果"))
        assertTrue(OptionalRestartConsentPolicy.privilegedRequiredMessage(true).contains("不会再次弹出授权引导"))
    }
    @Test fun controllerPersistsDeclineAndRequestsOnlyFromExplicitReloadAction() {
        val source = File("src/main/java/com/kevcore/wetyper/ShizukuImeRestartController.kt").readText()
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(source.contains("KEY_DECLINED"))
        assertTrue(source.contains("declineOptionalAuthorization"))
        assertTrue(source.contains("restoreOptionalAuthorizationEntry"))
        assertTrue(source.contains("ordinaryReloadNotice"))
        assertTrue(source.contains("fun hasPermission(): Boolean"))
        assertFalse(source.contains("init { requestPermissionExplicitly()"))
        assertTrue(settings.contains("val controllerContext = context.applicationContext"))
        assertTrue(settings.contains("val imeRestartController = remember(controllerContext)"))
        assertTrue(settings.contains("fun applyAndReloadIme()"))
        assertTrue(settings.contains("saveSettings(true)"))
        assertTrue(settings.contains("Settings.Secure.DEFAULT_INPUT_METHOD"))
        assertTrue(settings.contains("imeRestartController.restart(") )
        assertFalse(settings.contains("imeRestartController.requestPermissionFromStatusCapsule(currentImeId)"))
        val applyBlock = settings.substring(
            settings.indexOf("fun applyAndReloadIme()"),
            settings.indexOf("fun swipeThresholdsAreDirty()")
        )
        assertFalse(applyBlock.contains("hasPermission()"))
        assertFalse(applyBlock.contains("requestPermission"))
        assertTrue(settings.contains("imeRestartController.restart(") )
        assertFalse(settings.contains("imeRestartController.requestPermissionFromStatusCapsule(currentImeId)"))
        assertTrue(settings.contains("onDispose { imeRestartController.release() }"))
        assertTrue(settings.contains("onApplyAndReload = { applyAndReloadIme() }"))
    }
}
// Source: PersistentDebugLoggerContractTest.kt
class PersistentDebugLoggerContractTest {
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()
    private val logger = File("src/main/java/com/kevcore/wetyper/PersistentDebugLogger.kt").readText()
    private val xposedCompat = File("src/main/java/com/xposed/wetypehook/xposed/XposedCompat.kt").readText()
    private val actionRuntimeLogger = File("src/main/java/com/kmodules/wxswipe/ActionRuntimeLogger.java").readText()
    private val reloadHooks = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    @Test fun debugLogSwitchExistsAndDefaultsOff() {
        assertTrue(actionConfig.contains("KEY_DEBUG_LOG_ENABLED = \"debug_log_enabled\""))
        assertTrue(actionConfig.contains("DEFAULT_DEBUG_LOG_ENABLED = false"))
    }
    @Test fun loggerUsesMediaStoreDownloadsWeTyperDirectoryWithoutBroadStorage() {
        assertTrue(logger.contains("MediaStore.Downloads.EXTERNAL_CONTENT_URI"))
        assertTrue(logger.contains("RELATIVE_PATH = \"Download/WeTyper\""))
        assertTrue(logger.contains("MediaStore.MediaColumns.RELATIVE_PATH"))
        assertFalse(manifest.contains("MANAGE_EXTERNAL_STORAGE"))
        assertFalse(manifest.contains("android:exported=\"true\"\n            android:authorities"))
    }
    @Test fun loggerIsAsyncBoundedRotatesAndArchivesTransactionally() {
        assertTrue(logger.contains("ArrayDeque<String>"))
        assertTrue(logger.contains("MAX_QUEUE_SIZE"))
        assertTrue(logger.contains("if (queue.size >= MAX_QUEUE_SIZE)"))
        assertTrue(logger.contains("Thread({ drainLoop() }"))
        assertTrue(logger.contains("MAX_SESSION_BYTES"))
        assertTrue(logger.contains("rotateLocked()"))
        assertTrue(logger.contains("MediaStore.MediaColumns.IS_PENDING, 1"))
        assertTrue(logger.contains("ZipOutputStream"))
        assertTrue(logger.contains("ZipInputStream"))
        assertTrue(logger.contains("check(actual == expected)"))
        assertTrue(logger.contains("MediaStore.MediaColumns.IS_PENDING, 0"))
        val publish = logger.indexOf("check(resolver.update(archiveUri, publish, null, null) == 1)")
        val cleanup = logger.indexOf("logs.forEach { resolver.delete(it.uri, null, null) }")
        assertTrue(publish >= 0 && cleanup > publish)
        assertTrue(logger.contains("if (!published) runCatching { resolver.delete(archiveUri, null, null) }"))
    }
    @Test fun loggerRedactsSensitiveAndClipboardContentBeforeWriting() {
        assertTrue(logger.contains("token|password|passwd|pwd|license|activation|activated|device|deviceId|clipboard|content"))
        assertTrue(logger.contains("<redacted>"))
        assertTrue(logger.contains("MAX_ENTRY_CHARS"))
        assertTrue(logger.contains("…<truncated>"))
        val sanitized = PersistentDebugLogger.sanitizeForTest(
            "token=abc password=secret license=paid activation=true deviceId=dev clipboard=hello content:world"
        )
        assertFalse(sanitized.contains("abc"))
        assertFalse(sanitized.contains("true"))
        assertFalse(sanitized.contains("secret"))
        assertFalse(sanitized.contains("paid"))
        assertFalse(sanitized.contains("=dev"))
        assertFalse(sanitized.contains("=hello"))
        assertFalse(sanitized.contains(":world"))
    }
    @Test fun outputLinesIncludeStructuredOriginFieldsAndFullStackTrace() {
        val throwable = IllegalStateException("outer token=secret", RuntimeException("inner"))
        val line = PersistentDebugLogger.formatLineForTest("e", "WeTyperDiag", "boom password=hunter2", throwable)
        assertTrue(line.contains("process="))
        assertTrue(line.contains("pid="))
        assertTrue(line.contains("thread="))
        assertTrue(line.contains("tid="))
        assertTrue(line.contains("level=ERROR"))
        assertTrue(line.contains("TAG=WeTyperDiag"))
        assertTrue(line.contains("message=boom password=<redacted>"))
        assertTrue(line.contains("throwable=java.lang.IllegalStateException: outer token=<redacted>"))
        assertTrue(line.contains("\\n\tat "))
        assertTrue(line.contains("Caused by: java.lang.RuntimeException: inner"))
        assertFalse(line.contains("hunter2"))
        assertFalse(line.contains("secret"))
        val longThrowable = RuntimeException("x".repeat(4_000))
        val longLine = PersistentDebugLogger.formatLineForTest("ERROR", "Stack", "short", longThrowable)
        assertTrue(longLine.contains("x".repeat(2_500)))
        assertFalse(longLine.contains("…<truncated>"))
    }
    @Test fun levelNormalizationContract() {
        assertTrue(PersistentDebugLogger.formatLineForTest("Diagnostic", "tag", "m").contains("level=DEBUG"))
        assertTrue(PersistentDebugLogger.formatLineForTest("Legacy", "tag", "m").contains("level=INFO"))
        assertTrue(PersistentDebugLogger.formatLineForTest("WARN", "tag", "m").contains("level=WARN"))
    }
    @Test fun xposedAndRuntimeLogsBridgeToPersistentBackend() {
        assertTrue(xposedCompat.contains("HookEnvironment.backend().log"))
        assertTrue(xposedCompat.contains("PersistentDebugLogger.append(level, tag, text, throwable)"))
        assertTrue(actionRuntimeLogger.contains("android.util.Log"))
        assertTrue(actionRuntimeLogger.contains("PersistentDebugLogger.append"))
        assertFalse(File("src/main/java/com/kmodules/wxswipe/HookEntry.java").exists())
    }
    @Test fun managedExceptionHandlerChainsAndAppliesPerConfiguredProcessOnly() {
        assertTrue(logger.contains("installUncaughtExceptionHandlerIfNeeded()"))
        assertTrue(logger.contains("previousCrashHandler = old"))
        assertTrue(logger.contains("previousCrashHandler?.uncaughtException(thread, throwable) ?: run { throw throwable }"))
        assertTrue(logger.contains("Thread.setDefaultUncaughtExceptionHandler(handler)"))
        assertTrue(logger.contains("archiveAfterCrash(throwable)"))
        assertTrue(logger.contains("printStackTrace(PrintWriter(writer))"))
    }
    @Test fun debugModeHelpAccuratelyScopesOutputLogSourcesAndExclusions() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(settings.contains("模块日志、生命周期与托管异常"))
        assertTrue(settings.contains("Java/Kotlin 未捕获异常"))
        assertTrue(settings.contains("不采集 android.util.Log/Logcat、native fatal signals 或系统 Tombstones"))
        assertFalse(logger.contains("android.util.Log"))
        assertFalse(logger.contains("logcat"))
        assertFalse(logger.contains("Runtime.getRuntime().exec"))
        assertFalse(logger.contains("signal"))
        assertFalse(logger.contains("Tombstone"))
    }
    @Test fun temporaryExpandedStructureDiagnosticsAlsoReachAppLogForValidationBuild() {
        val expanded = File("src/main/java/com/kevcore/wetyper/ModernExpandedCandidateHooks.kt").readText()
        assertTrue(expanded.contains("Diagnostic: ExpandedCandidateStructure"))
        assertTrue(expanded.contains("Log.i("))
        assertFalse(expanded.contains("PersistentDebugLogger.append"))
    }
    @Test fun reloadLifecycleConfiguresAndStopsBackend() {
        assertTrue(reloadHooks.contains("PersistentDebugLogger.configure"))
        assertTrue(reloadHooks.contains("ActionConfig.KEY_DEBUG_LOG_ENABLED"))
        assertTrue(reloadHooks.contains("ActionConfig.DEFAULT_DEBUG_LOG_ENABLED"))
        assertTrue(reloadHooks.contains("persistent logger follows debug switch"))
        val skipNonIme = reloadHooks.indexOf("Skip Modern config receiver outside IME process=")
        val configure = reloadHooks.indexOf("PersistentDebugLogger.configure")
        assertTrue(configure >= 0 && skipNonIme > configure)
    }
    @Test fun vectorIpcRulesAreKeptForNpatchCore102() {
        val proguard = File("proguard-rules.pro").readText()
        assertTrue(proguard.contains("-keep class org.matrix.vector.ipc.** { *; }"))
        assertTrue(proguard.contains("-dontwarn org.matrix.vector.ipc.**"))
    }
}
// Source: RemoteConfigSyncCoordinatorTest.kt
class RemoteConfigSyncCoordinatorTest {
    @Test fun copyMirrorsSupportedPreferenceTypesAndRemovesRemoteStaleKeys() {
        val local = MemoryPreferences(mapOf(
            "bool" to true,
            "int" to 7,
            "long" to 8L,
            "float" to 1.5f,
            "string" to "value",
            "set" to setOf("a", "b")
        ))
        val remote = MemoryPreferences(mapOf("stale" to "remove"))
        val copy = RemoteConfigSyncCoordinator::class.java.getDeclaredMethod(
            "copy",
            SharedPreferences::class.java,
            SharedPreferences::class.java
        ).apply { isAccessible = true }
        assertTrue(copy.invoke(RemoteConfigSyncCoordinator, local, remote) as Boolean)
        assertFalse(remote.contains("stale"))
        assertEquals(true, remote.getBoolean("bool", false))
        assertEquals(7, remote.getInt("int", 0))
        assertEquals(8L, remote.getLong("long", 0L))
        assertEquals(1.5f, remote.getFloat("float", 0f), 0.001f)
        assertEquals("value", remote.getString("string", ""))
        assertEquals(setOf("a", "b"), remote.getStringSet("set", emptySet<String>().toMutableSet()))
    }
    private class MemoryPreferences(initial: Map<String, Any?> = emptyMap()) : SharedPreferences {
        private val data = LinkedHashMap(initial)
        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        private inner class Editor : SharedPreferences.Editor {
            private val changes = LinkedHashMap<String, Any?>()
            private var clear = false
            override fun putString(key: String?, value: String?) = put(key, value)
            override fun putStringSet(key: String?, values: MutableSet<String>?) = put(key, values?.toSet())
            override fun putInt(key: String?, value: Int) = put(key, value)
            override fun putLong(key: String?, value: Long) = put(key, value)
            override fun putFloat(key: String?, value: Float) = put(key, value)
            override fun putBoolean(key: String?, value: Boolean) = put(key, value)
            override fun remove(key: String?) = put(key, REMOVED)
            override fun clear(): SharedPreferences.Editor = apply { clear = true; changes.clear() }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clear) data.clear()
                changes.forEach { (key, value) -> if (value === REMOVED) data.remove(key) else data[key] = value }
            }
            private fun put(key: String?, value: Any?): SharedPreferences.Editor = apply {
                if (key != null) changes[key] = value
            }
        }
        private companion object { val REMOVED = Any() }
    }
}

// Source: Api102RemoteConfigLifecycleContractTest.kt
class Api102RemoteConfigLifecycleContractTest {
    @Test fun applicationBindsOnlySupportedRemoteServiceAndRequestsStaleHotReload() {
        val application = File("src/main/java/com/kevcore/wetyper/WeTyperApplication.kt").readText()
        val coordinator = File("src/main/java/com/kevcore/wetyper/RemoteConfigSyncCoordinator.kt").readText()
        assertTrue(application.contains("RemoteConfigSyncCoordinator.bind(service)"))
        assertTrue(application.contains("RemoteConfigSyncCoordinator.unbind(service)"))
        assertTrue(application.contains("reloadStaleTargets(service)"))
        assertTrue(application.contains("HookedTarget.State.STALE"))
        assertTrue(application.contains("service.hotReloadModule(target, null)"))
        assertTrue(coordinator.contains("XposedService.API_102"))
        assertTrue(coordinator.contains("XposedService.PROP_CAP_REMOTE"))
    }

    @Test fun settingsSyncsRemoteStateOffMainBeforeSendingReloadBroadcast() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val broadcastStart = settings.indexOf("fun broadcast(\n")
        val broadcastEnd = settings.indexOf("\n    fun setWallpaperLocalState", broadcastStart)
        val broadcast = settings.substring(broadcastStart, broadcastEnd)
        assertTrue(
            broadcast.indexOf("app.syncRemoteConfigurationAsync(\"settings-action-broadcast\"") <
                broadcast.indexOf("sendReload()")
        )
        assertTrue(settings.contains("app.syncRemoteConfigurationAsync(\"settings-startup-broadcast\""))
        assertTrue(settings.contains("withContext(Dispatchers.IO)"))
    }

    @Test fun coordinatorUsesDeltaPreferencesAndResourceFingerprints() {
        val coordinator = File("src/main/java/com/kevcore/wetyper/RemoteConfigSyncCoordinator.kt").readText()
        assertTrue(coordinator.contains("preferenceValuesEqual"))
        assertTrue(coordinator.contains("resourceFingerprints"))
        assertTrue(coordinator.contains("syncRemoteResources(context, remote)"))
        assertTrue(coordinator.contains("output.fd.sync()"))
    }
}
// Source: SilentBackgroundPreferenceTest.kt
class SilentBackgroundPreferenceTest {
    @Test fun readDefaultsToSilentBackgroundDisabledAndWriteStoresTimestamp() {
        val prefs = MemoryPreferences()
        assertFalse(SilentBackgroundPreference.read(prefs))
        assertTrue(SilentBackgroundPreference.write(prefs, enabled = false, updatedAt = 42L))
        assertFalse(SilentBackgroundPreference.read(prefs))
        assertEquals(42L, prefs.getLong(SilentBackgroundPreference.UPDATED_AT_KEY, 0L))
    }
    @Test fun reconcileUsesNewestExplicitValueAcrossStores() {
        val local = MemoryPreferences(mapOf(
            SilentBackgroundPreference.KEY to true,
            SilentBackgroundPreference.UPDATED_AT_KEY to 10L
        ))
        val remote = MemoryPreferences(mapOf(
            SilentBackgroundPreference.KEY to false,
            SilentBackgroundPreference.UPDATED_AT_KEY to 20L
        ))
        assertEquals(SilentBackgroundPreference.ReconcileResult.REMOTE_TO_LOCAL, SilentBackgroundPreference.reconcile(local, remote))
        assertFalse(local.getBoolean(SilentBackgroundPreference.KEY, true))
        val newerLocal = MemoryPreferences(mapOf(
            SilentBackgroundPreference.KEY to true,
            SilentBackgroundPreference.UPDATED_AT_KEY to 30L
        ))
        val olderRemote = MemoryPreferences(mapOf(
            SilentBackgroundPreference.KEY to false,
            SilentBackgroundPreference.UPDATED_AT_KEY to 20L
        ))
        assertEquals(SilentBackgroundPreference.ReconcileResult.LOCAL_TO_REMOTE, SilentBackgroundPreference.reconcile(newerLocal, olderRemote))
        assertTrue(olderRemote.getBoolean(SilentBackgroundPreference.KEY, false))
    }
    private class MemoryPreferences(initial: Map<String, Any?> = emptyMap()) : SharedPreferences {
        private val data = LinkedHashMap(initial)
        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        private inner class Editor : SharedPreferences.Editor {
            private val changes = LinkedHashMap<String, Any?>()
            private var clear = false
            override fun putString(key: String?, value: String?) = put(key, value)
            override fun putStringSet(key: String?, values: MutableSet<String>?) = put(key, values?.toSet())
            override fun putInt(key: String?, value: Int) = put(key, value)
            override fun putLong(key: String?, value: Long) = put(key, value)
            override fun putFloat(key: String?, value: Float) = put(key, value)
            override fun putBoolean(key: String?, value: Boolean) = put(key, value)
            override fun remove(key: String?) = put(key, REMOVED)
            override fun clear(): SharedPreferences.Editor = apply { clear = true; changes.clear() }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clear) data.clear()
                changes.forEach { (key, value) -> if (value === REMOVED) data.remove(key) else data[key] = value }
            }
            private fun put(key: String?, value: Any?): SharedPreferences.Editor = apply {
                if (key != null) changes[key] = value
            }
        }
        private companion object { val REMOVED = Any() }
    }
}
// Source: StartupMotionPolicyTest.kt
class StartupMotionPolicyTest {
    private fun decide(
        render: Int = 2,
        motion: Int = 2,
        reduce: Boolean = false,
        enabled: Boolean = true,
        capable: Boolean = true,
        cold: Boolean = true
    ) = StartupMotionPolicy.decide(
        StartupMotionPolicy.Input(render, motion, reduce, enabled, capable, cold)
    )
    @Test fun highestRealRenderAndMotionSettingsAllowFullEntrance() {
        assertEquals(StartupMotionPolicy.Mode.Full, decide())
    }
    @Test fun balancedQualityUsesSimplifiedEntrance() {
        assertEquals(StartupMotionPolicy.Mode.Simplified, decide(render = 1, motion = 1))
    }
    @Test fun lowRenderOrLowMotionUsesFiniteFade() {
        assertEquals(StartupMotionPolicy.Mode.Fade, decide(render = 0))
        assertEquals(StartupMotionPolicy.Mode.Fade, decide(motion = 0))
    }
    @Test fun accessibilityAndCapabilityConstraintsDegradeToFade() {
        assertEquals(StartupMotionPolicy.Mode.Fade, decide(reduce = true))
        assertEquals(StartupMotionPolicy.Mode.Fade, decide(capable = false))
    }
    @Test fun rebuildResumeAndDisabledSystemAnimationsDoNotReplay() {
        assertEquals(StartupMotionPolicy.Mode.None, decide(cold = false))
        assertEquals(StartupMotionPolicy.Mode.None, decide(enabled = false))
    }

    @Test fun batterySaverNeverChangesAnimationRenderingOrMaterialPolicies() {
        val sourcePaths = listOf(
            "src/main/java/com/kevcore/wetyper/StartupMotionPolicy.kt",
            "src/main/java/com/kevcore/wetyper/ui/splash/HyperOsFluidBackground.kt",
            "src/main/java/com/kevcore/wetyper/ui/splash/WeTyperSplashHost.kt",
            "src/main/java/com/kmodules/wxswipe/SettingsActivity.kt"
        )
        val forbiddenSignals = listOf(
            "PowerManager",
            "isPowerSaveMode",
            "ACTION_POWER_SAVE_MODE_CHANGED",
            "BatteryManager",
            "batterySaver",
            "powerSaveMode"
        )

        sourcePaths.forEach { path ->
            val source = File(path).readText()
            forbiddenSignals.forEach { signal ->
                assertFalse("$path must not auto-degrade visuals for $signal", source.contains(signal))
            }
        }
    }
}

class DebouncedSharedPreferencesContractTest {
    @Test fun rapidEditsAreQueuedAndManualFlushCommitsOnce() {
        val source = File("src/main/java/com/kevcore/wetyper/DebouncedSharedPreferences.kt").readText()
        assertTrue(source.contains("pending.putAll(changes)"))
        assertTrue(source.contains("handler.removeCallbacks(flushRunnable)"))
        assertTrue(source.contains("handler.postDelayed(flushRunnable, debounceMs)"))
        assertTrue(source.contains("val editor = delegate.edit()"))
        assertTrue(source.contains("val saved = editor.commit()"))
        assertTrue(source.contains("flushListener?.invoke(saved)"))
    }
}
