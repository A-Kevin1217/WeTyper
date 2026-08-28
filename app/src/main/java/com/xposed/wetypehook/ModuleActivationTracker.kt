package com.xposed.wetypehook

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.SystemClock
import com.kevcore.wetyper.ModernActionSettings
import com.kevcore.wetyper.ModernXposedServiceBridge
import com.monet.apptracker.usage.MonetUsageProvider
import com.xposed.wetypehook.xposed.HookFrameworkInfo
import kotlin.math.abs

object ModuleActivationTracker {
    private const val MODULE_PACKAGE_NAME = "com.kevcore.wetyper"
    private const val PREF_NAME = "module_activation_status"
    private const val KEY_LAST_ACTIVATED_AT = "last_activated_at"
    private const val KEY_LAST_SOURCE_PACKAGE = "last_source_package"
    private const val KEY_LAST_SOURCE_PROCESS = "last_source_process"

    const val ACTION_RECORD_ACTIVATION = "$MODULE_PACKAGE_NAME.action.RECORD_ACTIVATION"
    const val EXTRA_SOURCE_PACKAGE = "source_package"
    const val EXTRA_SOURCE_PROCESS = "source_process"

    const val ACTION_HOOK_ACTIVE = "$MODULE_PACKAGE_NAME.action.HOOK_ACTIVE"
    private const val KEY_LAST_ACTIVE_TIME = "last_active_time"
    private const val KEY_LAST_ACTIVE_PACKAGE = "last_active_package"
    private const val KEY_LAST_ACTIVE_STAGE = "last_active_stage"
    private const val STATUS_PREFS_NAME = "hook_status"
    private const val KEY_HOOK_BOOT_EPOCH = "hook_boot_epoch"
    private const val KEY_HOOK_HEALTHY = "hook_healthy"
    private const val KEY_HOOK_ERROR_COUNT = "hook_error_count"
    private const val KEY_HOOK_WARNING_COUNT = "hook_warning_count"
    private const val KEY_HOOK_HOST_PACKAGE = "hook_host_package"
    private const val KEY_HOOK_FRAMEWORK = "hook_framework"
    private const val KEY_HOOK_FRAMEWORK_VERSION = "hook_framework_version"
    private const val KEY_HOOK_FRAMEWORK_VERSION_CODE = "hook_framework_version_code"
    private const val KEY_HOOK_FRAMEWORK_MODE = "hook_framework_mode"
    private const val KEY_HOOK_FRAMEWORK_API = "hook_framework_api"
    private const val KEY_HOOK_FRAMEWORK_PROPERTIES = "hook_framework_properties"
    private const val KEY_HOOK_FRAMEWORK_CORE_VERSION = "hook_framework_core_version"
    private const val KEY_HOOK_FRAMEWORK_CORE_VERSION_CODE = "hook_framework_core_version_code"
    private const val KEY_HOOK_INSTALL_STATUS = "hook_install_status"
    private const val KEY_HOOK_INSTALL_AT = "hook_install_at"
    private const val KEY_HOOK_POINT = "hook_point"
    private const val KEY_HOOK_TARGET_PROCESS = "hook_target_process"
    private const val KEY_HOOK_TARGET_PID = "hook_target_pid"
    private const val KEY_HOOK_TARGET_UID = "hook_target_uid"
    private const val KEY_LAST_HOOK_RESULT = "last_hook_result"
    private const val KEY_LAST_HOOK_SUCCESS_AT = "last_hook_success_at"
    private const val KEY_LAST_HOOK_ISSUE_AT = "last_hook_issue_at"
    private const val KEY_LAST_HOOK_MESSAGE = "last_hook_message"

    const val EXTRA_HOOK_RESULT = "hook_result"
    const val EXTRA_HOOK_ERROR_MESSAGE = "hook_error_message"
    const val EXTRA_HOOK_FRAMEWORK = "hook_framework"
    const val EXTRA_HOOK_FRAMEWORK_VERSION = "hook_framework_version"
    const val EXTRA_HOOK_FRAMEWORK_VERSION_CODE = "hook_framework_version_code"
    const val EXTRA_HOOK_FRAMEWORK_MODE = "hook_framework_mode"
    const val EXTRA_HOOK_FRAMEWORK_API = "hook_framework_api"
    const val EXTRA_HOOK_FRAMEWORK_PROPERTIES = "hook_framework_properties"
    const val EXTRA_HOOK_FRAMEWORK_CORE_VERSION = "hook_framework_core_version"
    const val EXTRA_HOOK_FRAMEWORK_CORE_VERSION_CODE = "hook_framework_core_version_code"
    const val EXTRA_HOOK_PHASE = "hook_phase"
    const val EXTRA_HOOK_POINT = "hook_point"
    const val EXTRA_HOOK_PROCESS = "hook_process"
    const val EXTRA_HOOK_PID = "hook_pid"
    const val EXTRA_HOOK_UID = "hook_uid"
    const val EXTRA_HOOK_BOOT_EPOCH = "hook_boot_epoch"
    const val EXTRA_HOOK_WARNING = "hook_warning"
    const val HOOK_RESULT_SUCCESS = "success"
    const val HOOK_RESULT_ERROR = "error"
    const val HOOK_RESULT_WARNING = "warning"
    const val HOOK_PHASE_INSTALL = "install"
    const val HOOK_PHASE_RUNTIME = "runtime"
    const val BOOT_EPOCH_TOLERANCE_MILLIS = 120_000L

    data class ActivationStatus(
        val isActive: Boolean,
        val sourcePackage: String?,
        val sourceProcess: String?,
        val lastActivatedAt: Long
    )

    data class HookHealthStatus(
        val observed: Boolean,
        val healthy: Boolean,
        val errorCount: Int,
        val warningCount: Int,
        val hostPackage: String?,
        val frameworkName: String?,
        val frameworkVersion: String?,
        val frameworkVersionCode: Long,
        val frameworkMode: String?,
        val frameworkApi: Int,
        val frameworkProperties: Long,
        val frameworkCoreVersion: String?,
        val frameworkCoreVersionCode: Long,
        val installStatus: String?,
        val installAt: Long,
        val hookPoint: String?,
        val targetProcess: String?,
        val targetPid: Int,
        val targetUid: Int,
        val lastSuccessAt: Long,
        val lastIssueAt: Long,
        val lastMessage: String?,
        val lastResult: String?
    )

    fun resolveStatusForUi(context: Context): ActivationStatus {
        val appContext = context.applicationContext ?: context
        if (appContext.packageName == MODULE_PACKAGE_NAME) {
            return readStatus(appContext)
        }
        return ActivationStatus(
            isActive = true,
            sourcePackage = appContext.packageName,
            sourceProcess = resolveProcessName(appContext),
            lastActivatedAt = System.currentTimeMillis()
        )
    }

    fun syncActivationFromUiContext(context: Context) {
        val appContext = context.applicationContext ?: context
        if (appContext.packageName == MODULE_PACKAGE_NAME) return
        notifyActivationFromHook(
            context = appContext,
            sourcePackage = appContext.packageName,
            sourceProcess = resolveProcessName(appContext)
        )
    }

    fun notifyActivationFromHook(
        context: Context,
        sourcePackage: String,
        sourceProcess: String?,
        hookPoint: String = "runtime heartbeat",
        frameworkName: String? = null,
        frameworkInfo: HookFrameworkInfo? = null
    ) {
        val appContext = context.applicationContext ?: context
        val resolvedFramework = frameworkInfo ?: frameworkName
            ?.takeIf(String::isNotBlank)
            ?.let { HookFrameworkInfo(name = it) }
            ?: serviceFrameworkInfo()
        val intent = Intent(ACTION_RECORD_ACTIVATION)
            .setClassName(MODULE_PACKAGE_NAME, ModuleActivationReceiver::class.java.name)
            .putExtra(EXTRA_SOURCE_PACKAGE, sourcePackage)
            .putExtra(EXTRA_SOURCE_PROCESS, sourceProcess)
        runCatching {
            appContext.sendBroadcast(intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND))
        }

        val statusIntent = Intent(ACTION_HOOK_ACTIVE)
            .setClassName(MODULE_PACKAGE_NAME, "com.kevcore.wetyper.StatusReceiver")
            .putExtra(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())
            .putExtra(KEY_LAST_ACTIVE_PACKAGE, sourcePackage)
            .putExtra(KEY_LAST_ACTIVE_STAGE, "wetype hook active")
            .putExtra(EXTRA_HOOK_RESULT, HOOK_RESULT_SUCCESS)
            .putExtra(EXTRA_HOOK_PHASE, HOOK_PHASE_RUNTIME)
            .putExtra(EXTRA_HOOK_POINT, hookPoint)
            .putExtra(EXTRA_HOOK_PROCESS, sourceProcess.orEmpty())
            .putExtra(EXTRA_HOOK_PID, android.os.Process.myPid())
            .putExtra(EXTRA_HOOK_UID, android.os.Process.myUid())
            .putExtra(EXTRA_HOOK_BOOT_EPOCH, currentBootEpoch())
            .putExtra(
                EXTRA_HOOK_FRAMEWORK,
                resolvedFramework?.name.orEmpty()
            )
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION, resolvedFramework?.version.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION_CODE, resolvedFramework?.versionCode ?: 0L)
            .putExtra(EXTRA_HOOK_FRAMEWORK_MODE, resolvedFramework?.injectionMode.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_API, resolvedFramework?.apiVersion ?: 0)
            .putExtra(EXTRA_HOOK_FRAMEWORK_PROPERTIES, resolvedFramework?.properties ?: 0L)
            .putExtra(EXTRA_HOOK_FRAMEWORK_CORE_VERSION, resolvedFramework?.coreVersion.orEmpty())
            .putExtra(
                EXTRA_HOOK_FRAMEWORK_CORE_VERSION_CODE,
                resolvedFramework?.coreVersionCode ?: 0L
            )
        runCatching {
            appContext.sendBroadcast(statusIntent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND))
        }
    }

    fun notifyHookInstallation(
        context: Context,
        sourcePackage: String,
        sourceProcess: String?,
        hookPoint: String,
        success: Boolean,
        frameworkInfo: HookFrameworkInfo? = null,
        message: String? = null
    ) {
        val appContext = context.applicationContext ?: context
        val resolvedFramework = frameworkInfo ?: serviceFrameworkInfo()
        val statusIntent = Intent(ACTION_HOOK_ACTIVE)
            .setClassName(MODULE_PACKAGE_NAME, "com.kevcore.wetyper.StatusReceiver")
            .putExtra(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())
            .putExtra(KEY_LAST_ACTIVE_PACKAGE, sourcePackage)
            .putExtra(KEY_LAST_ACTIVE_STAGE, "hook installation")
            .putExtra(EXTRA_HOOK_RESULT, if (success) HOOK_RESULT_SUCCESS else HOOK_RESULT_ERROR)
            .putExtra(EXTRA_HOOK_PHASE, HOOK_PHASE_INSTALL)
            .putExtra(EXTRA_HOOK_POINT, hookPoint)
            .putExtra(EXTRA_HOOK_PROCESS, sourceProcess.orEmpty())
            .putExtra(EXTRA_HOOK_PID, android.os.Process.myPid())
            .putExtra(EXTRA_HOOK_UID, android.os.Process.myUid())
            .putExtra(EXTRA_HOOK_BOOT_EPOCH, currentBootEpoch())
            .putExtra(EXTRA_HOOK_ERROR_MESSAGE, message.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK, resolvedFramework?.name.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION, resolvedFramework?.version.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION_CODE, resolvedFramework?.versionCode ?: 0L)
            .putExtra(EXTRA_HOOK_FRAMEWORK_MODE, resolvedFramework?.injectionMode.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_API, resolvedFramework?.apiVersion ?: 0)
            .putExtra(EXTRA_HOOK_FRAMEWORK_PROPERTIES, resolvedFramework?.properties ?: 0L)
            .putExtra(EXTRA_HOOK_FRAMEWORK_CORE_VERSION, resolvedFramework?.coreVersion.orEmpty())
            .putExtra(
                EXTRA_HOOK_FRAMEWORK_CORE_VERSION_CODE,
                resolvedFramework?.coreVersionCode ?: 0L
            )
        runCatching {
            appContext.sendBroadcast(statusIntent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND))
        }
    }

    fun notifyFrameworkDetected(
        context: Context,
        sourcePackage: String,
        sourceProcess: String?,
        frameworkInfo: HookFrameworkInfo?
    ) {
        val resolvedFramework = frameworkInfo
            ?.takeIf { it.hasIdentity }
            ?: serviceFrameworkInfo()
            ?: return
        val appContext = context.applicationContext ?: context
        val statusIntent = Intent(ACTION_HOOK_ACTIVE)
            .setClassName(MODULE_PACKAGE_NAME, "com.kevcore.wetyper.StatusReceiver")
            .putExtra(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())
            .putExtra(KEY_LAST_ACTIVE_PACKAGE, sourcePackage)
            .putExtra(KEY_LAST_ACTIVE_STAGE, "framework detected")
            .putExtra(EXTRA_HOOK_PHASE, HOOK_PHASE_INSTALL)
            .putExtra(EXTRA_HOOK_POINT, "framework metadata")
            .putExtra(EXTRA_HOOK_PROCESS, sourceProcess.orEmpty())
            .putExtra(EXTRA_HOOK_PID, android.os.Process.myPid())
            .putExtra(EXTRA_HOOK_UID, android.os.Process.myUid())
            .putExtra(EXTRA_HOOK_BOOT_EPOCH, currentBootEpoch())
            .putExtra(EXTRA_HOOK_FRAMEWORK, resolvedFramework.name)
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION, resolvedFramework.version)
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION_CODE, resolvedFramework.versionCode)
            .putExtra(EXTRA_HOOK_FRAMEWORK_MODE, resolvedFramework.injectionMode.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_API, resolvedFramework.apiVersion)
            .putExtra(EXTRA_HOOK_FRAMEWORK_PROPERTIES, resolvedFramework.properties)
            .putExtra(EXTRA_HOOK_FRAMEWORK_CORE_VERSION, resolvedFramework.coreVersion)
            .putExtra(EXTRA_HOOK_FRAMEWORK_CORE_VERSION_CODE, resolvedFramework.coreVersionCode)
        runCatching {
            appContext.sendBroadcast(statusIntent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND))
        }
    }

    fun notifyHookIssue(
        context: Context,
        sourcePackage: String,
        sourceProcess: String?,
        message: String?,
        warning: Boolean,
        frameworkName: String? = null,
        frameworkInfo: HookFrameworkInfo? = null
    ) {
        val appContext = context.applicationContext ?: context
        val resolvedFramework = frameworkInfo ?: frameworkName
            ?.takeIf(String::isNotBlank)
            ?.let { HookFrameworkInfo(name = it) }
            ?: serviceFrameworkInfo()
        val result = if (warning) HOOK_RESULT_WARNING else HOOK_RESULT_ERROR
        val statusIntent = Intent(ACTION_HOOK_ACTIVE)
            .setClassName(MODULE_PACKAGE_NAME, "com.kevcore.wetyper.StatusReceiver")
            .putExtra(KEY_LAST_ACTIVE_TIME, System.currentTimeMillis())
            .putExtra(KEY_LAST_ACTIVE_PACKAGE, sourcePackage)
            .putExtra(KEY_LAST_ACTIVE_STAGE, "wetype hook issue")
            .putExtra(EXTRA_HOOK_RESULT, result)
            .putExtra(EXTRA_HOOK_PHASE, HOOK_PHASE_INSTALL)
            .putExtra(EXTRA_HOOK_POINT, "hook installation")
            .putExtra(EXTRA_HOOK_PROCESS, sourceProcess.orEmpty())
            .putExtra(EXTRA_HOOK_PID, android.os.Process.myPid())
            .putExtra(EXTRA_HOOK_UID, android.os.Process.myUid())
            .putExtra(EXTRA_HOOK_WARNING, warning)
            .putExtra(EXTRA_HOOK_BOOT_EPOCH, currentBootEpoch())
            .putExtra(EXTRA_HOOK_ERROR_MESSAGE, message.orEmpty())
            .putExtra(
                EXTRA_HOOK_FRAMEWORK,
                resolvedFramework?.name.orEmpty()
            )
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION, resolvedFramework?.version.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_VERSION_CODE, resolvedFramework?.versionCode ?: 0L)
            .putExtra(EXTRA_HOOK_FRAMEWORK_MODE, resolvedFramework?.injectionMode.orEmpty())
            .putExtra(EXTRA_HOOK_FRAMEWORK_API, resolvedFramework?.apiVersion ?: 0)
            .putExtra(EXTRA_HOOK_FRAMEWORK_PROPERTIES, resolvedFramework?.properties ?: 0L)
            .putExtra(EXTRA_HOOK_FRAMEWORK_CORE_VERSION, resolvedFramework?.coreVersion.orEmpty())
            .putExtra(
                EXTRA_HOOK_FRAMEWORK_CORE_VERSION_CODE,
                resolvedFramework?.coreVersionCode ?: 0L
            )
        runCatching {
            appContext.sendBroadcast(statusIntent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND))
        }
    }

    fun readStatus(context: Context): ActivationStatus {
        val prefs = preferences(context)
        val lastActivatedAt = prefs.getLong(KEY_LAST_ACTIVATED_AT, 0L)
        val statusPrefs = statusPreferences(context)
        val lastHookActiveAt = statusPrefs.getLong(KEY_LAST_ACTIVE_TIME, 0L)
        val statusIsNewer = lastHookActiveAt > lastActivatedAt
        val sourcePackage = if (statusIsNewer) {
            statusPrefs.getString(KEY_LAST_ACTIVE_PACKAGE, null)
        } else {
            prefs.getString(KEY_LAST_SOURCE_PACKAGE, null)
        }
        val bootEpoch = System.currentTimeMillis() - SystemClock.elapsedRealtime()
        return ActivationStatus(
            // A heartbeat received during this boot remains valid while the process is alive.
            // A short wall-clock window made the about page report "inactive" a few seconds
            // after a successful hook, even though nothing had changed.
            isActive = maxOf(lastActivatedAt, lastHookActiveAt) >= bootEpoch,
            sourcePackage = sourcePackage,
            sourceProcess = prefs.getString(KEY_LAST_SOURCE_PROCESS, null),
            lastActivatedAt = maxOf(lastActivatedAt, lastHookActiveAt)
        )
    }

    fun readHookHealth(context: Context): HookHealthStatus {
        val prefs = statusPreferences(context)
        val bootEpoch = currentBootEpoch()
        val storedBootEpoch = prefs.getLong(KEY_HOOK_BOOT_EPOCH, 0L)
        if (!isSameBoot(storedBootEpoch, bootEpoch)) {
            return HookHealthStatus(
                observed = false,
                healthy = false,
                errorCount = 0,
                warningCount = 0,
                hostPackage = null,
                frameworkName = null,
                frameworkVersion = null,
                frameworkVersionCode = 0L,
                frameworkMode = null,
                frameworkApi = 0,
                frameworkProperties = 0L,
                frameworkCoreVersion = null,
                frameworkCoreVersionCode = 0L,
                installStatus = null,
                installAt = 0L,
                hookPoint = null,
                targetProcess = null,
                targetPid = 0,
                targetUid = 0,
                lastSuccessAt = 0L,
                lastIssueAt = 0L,
                lastMessage = null,
                lastResult = null
            )
        }
        val errorCount = prefs.getInt(KEY_HOOK_ERROR_COUNT, 0).coerceAtLeast(0)
        val warningCount = prefs.getInt(KEY_HOOK_WARNING_COUNT, 0).coerceAtLeast(0)
        val lastSuccessAt = prefs.getLong(KEY_LAST_HOOK_SUCCESS_AT, 0L)
        val lastIssueAt = prefs.getLong(KEY_LAST_HOOK_ISSUE_AT, 0L)
        val lastResult = prefs.getString(KEY_LAST_HOOK_RESULT, null)
        return HookHealthStatus(
            observed = prefs.contains(KEY_LAST_HOOK_RESULT),
            healthy = lastSuccessAt > 0L && lastSuccessAt >= lastIssueAt,
            errorCount = errorCount,
            warningCount = warningCount,
            hostPackage = prefs.getString(KEY_HOOK_HOST_PACKAGE, null),
            frameworkName = prefs.getString(KEY_HOOK_FRAMEWORK, null)
                ?.takeIf(String::isNotBlank),
            frameworkVersion = prefs.getString(KEY_HOOK_FRAMEWORK_VERSION, null)
                ?.takeIf(String::isNotBlank),
            frameworkVersionCode = prefs.getLong(KEY_HOOK_FRAMEWORK_VERSION_CODE, 0L),
            frameworkMode = prefs.getString(KEY_HOOK_FRAMEWORK_MODE, null)
                ?.takeIf(String::isNotBlank),
            frameworkApi = prefs.getInt(KEY_HOOK_FRAMEWORK_API, 0),
            frameworkProperties = prefs.getLong(KEY_HOOK_FRAMEWORK_PROPERTIES, 0L),
            frameworkCoreVersion = prefs.getString(KEY_HOOK_FRAMEWORK_CORE_VERSION, null)
                ?.takeIf(String::isNotBlank),
            frameworkCoreVersionCode = prefs.getLong(KEY_HOOK_FRAMEWORK_CORE_VERSION_CODE, 0L),
            installStatus = prefs.getString(KEY_HOOK_INSTALL_STATUS, null)
                ?.takeIf(String::isNotBlank),
            installAt = prefs.getLong(KEY_HOOK_INSTALL_AT, 0L),
            hookPoint = prefs.getString(KEY_HOOK_POINT, null)
                ?.takeIf(String::isNotBlank),
            targetProcess = prefs.getString(KEY_HOOK_TARGET_PROCESS, null)
                ?.takeIf(String::isNotBlank),
            targetPid = prefs.getInt(KEY_HOOK_TARGET_PID, 0),
            targetUid = prefs.getInt(KEY_HOOK_TARGET_UID, 0),
            lastSuccessAt = lastSuccessAt,
            lastIssueAt = lastIssueAt,
            lastMessage = prefs.getString(KEY_LAST_HOOK_MESSAGE, null)
                ?.takeIf(String::isNotBlank),
            lastResult = lastResult
        )
    }

    fun isModuleUserEnabled(context: Context): Boolean {
        return ModernActionSettings.moduleUserEnabled(context)
    }

    fun registerStatusListener(
        context: Context,
        onStatusChanged: (ActivationStatus) -> Unit
    ): SharedPreferences.OnSharedPreferenceChangeListener {
        val prefs = preferences(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (
                key == KEY_LAST_ACTIVATED_AT ||
                key == KEY_LAST_SOURCE_PACKAGE ||
                key == KEY_LAST_SOURCE_PROCESS
            ) {
                onStatusChanged(readStatus(context))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return listener
    }

    fun unregisterStatusListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) {
        preferences(context).unregisterOnSharedPreferenceChangeListener(listener)
    }

    internal fun recordActivation(
        context: Context,
        sourcePackage: String,
        sourceProcess: String?
    ) {
        if (sourcePackage.isBlank()) return
        preferences(context)
            .edit()
            .putLong(KEY_LAST_ACTIVATED_AT, System.currentTimeMillis())
            .putString(KEY_LAST_SOURCE_PACKAGE, sourcePackage)
            .putString(KEY_LAST_SOURCE_PROCESS, sourceProcess)
            .apply()
        MonetUsageProvider.MonetUsageReporter.pingOnce(context.applicationContext ?: context)
    }

    private fun preferences(context: Context): SharedPreferences {
        val appContext = context.applicationContext ?: context
        return appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    private fun statusPreferences(context: Context): SharedPreferences {
        return ModernActionSettings.hookStatusPreferences(context)
    }

    private fun currentBootEpoch(): Long =
        System.currentTimeMillis() - SystemClock.elapsedRealtime()

    private fun serviceFrameworkInfo(): HookFrameworkInfo? =
        ModernXposedServiceBridge.serviceSnapshot()?.let { snapshot ->
            HookFrameworkInfo(
                name = snapshot.frameworkName,
                version = snapshot.frameworkVersion,
                versionCode = snapshot.frameworkVersionCode,
                apiVersion = snapshot.apiVersion,
                properties = snapshot.frameworkProperties
            )
        }?.takeIf { it.hasIdentity }

    private fun isSameBoot(storedBootEpoch: Long, currentBootEpoch: Long): Boolean =
        storedBootEpoch > 0L &&
            abs(storedBootEpoch - currentBootEpoch) <= BOOT_EPOCH_TOLERANCE_MILLIS

    private fun resolveProcessName(context: Context): String? = runCatching {
        context.applicationInfo.processName ?: context.packageName
    }.getOrNull()

}

class ModuleActivationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ModuleActivationTracker.ACTION_RECORD_ACTIVATION) return
        val sourcePackage = intent.getStringExtra(ModuleActivationTracker.EXTRA_SOURCE_PACKAGE)
            ?: return
        ModuleActivationTracker.recordActivation(
            context = context,
            sourcePackage = sourcePackage,
            sourceProcess = intent.getStringExtra(ModuleActivationTracker.EXTRA_SOURCE_PROCESS)
        )
    }
}
