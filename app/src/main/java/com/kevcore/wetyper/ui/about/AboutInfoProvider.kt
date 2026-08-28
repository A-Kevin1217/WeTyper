package com.kevcore.wetyper.ui.about

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodInfo
import com.kevcore.wetyper.ActivationManager
import com.kevcore.wetyper.ModernXposedServiceBridge
import com.kevcore.wetyper.ShizukuImeRestartController
import com.kevcore.wetyper.UpdateController
import com.xposed.wetypehook.ModuleActivationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.util.Locale

internal object AboutInfoProvider {
    private const val MODULE_API = 102

    suspend fun load(context: Context): AboutUiState = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext ?: context
        runCatching {
            val moduleStatus = ModuleActivationTracker.readStatus(appContext)
            val hookHealth = ModuleActivationTracker.readHookHealth(appContext)
            val moduleUserEnabled = ModuleActivationTracker.isModuleUserEnabled(appContext)
            val serviceSnapshot = ModernXposedServiceBridge.serviceSnapshot()
            val inputMethodManager = inputMethodManager(appContext)
            val enabledServicesResult = runCatching {
                inputMethodManager?.enabledInputMethodList
            }
            val enabledServices = enabledServicesResult.getOrNull()
            val installedServices = runCatching {
                inputMethodManager?.inputMethodList
            }.getOrNull()
            val currentIme = queryCurrentIme(appContext, inputMethodManager)
            val currentImeComponent = currentIme.component
            val currentImePackage = currentImeComponent?.packageName
            val currentImeServiceClass = currentImeComponent?.className
            val hookHealthyThisBoot = hookHealth.healthy && hookHealth.lastSuccessAt > 0L
            val hookIssueThisBoot = hookHealth.observed && !hookHealth.healthy
            val detectedHostPackage = hookHealth.hostPackage
                ?.takeIf { hookHealthyThisBoot && it.isNotBlank() }
                ?: moduleStatus.sourcePackage?.takeIf(String::isNotBlank)
                ?: enabledServices
                    ?.firstOrNull(::isWeTypeInputMethod)
                    ?.packageName
            val targetIme = installedServices
                ?.asSequence()
                ?.filter { it.packageName == detectedHostPackage }
                ?.sortedWith(
                    compareByDescending<InputMethodInfo>(::isWeTypeInputMethod)
                        .thenBy { it.id }
                )
                ?.firstOrNull()
            val currentImeIsHost = currentImePackage != null &&
                currentImePackage == detectedHostPackage
            val targetImeEnabled = detectedHostPackage != null &&
                enabledServices?.any { it.packageName == detectedHostPackage } == true
            val targetImeInstalled = targetIme != null
            val shizukuRunning = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
            val shizukuAuthorized = shizukuRunning && runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
            // Root may be granted or revoked outside WeTyper while this page is open.
            // Do not let the short probe cache turn a previously denied result into a
            // persistent "未授权" label when the page is opened again.
            val rootGranted =
                ShizukuImeRestartController.rootPermissionGranted(forceRefresh = true)
            Log.i(
                "WeTyperRoot",
                "about root probe result=$rootGranted shizukuRunning=$shizukuRunning " +
                    "shizukuAuthorized=$shizukuAuthorized"
            )
            // Either the persisted activation heartbeat or the current-boot Hook heartbeat
            // proves that the module is running. Requiring both made a healthy injection look
            // inactive when the two broadcasts arrived through different processes.
            val moduleDetectedActive = moduleStatus.isActive || hookHealthyThisBoot
            // The heartbeat written by the injected runtime is authoritative. The service
            // snapshot is only a fallback because LSPosed/LSPatch may not expose XposedService.
            val frameworkName = when {
                hookHealth.frameworkName?.isNotBlank() == true ->
                    frameworkDisplayName(hookHealth.frameworkName.orEmpty())
                serviceSnapshot != null ->
                    frameworkDisplayName(serviceSnapshot)
                else -> null
            }?.takeIf(String::isNotBlank)
            val frameworkMode = hookHealth.frameworkMode
                ?.takeIf(String::isNotBlank)
            val frameworkVersion = formatFrameworkVersion(
                version = hookHealth.frameworkVersion
                    ?: serviceSnapshot?.frameworkVersion,
                versionCode = hookHealth.frameworkVersionCode
                    .takeIf { it > 0L }
                    ?: serviceSnapshot?.frameworkVersionCode
                    ?: 0L
            )
            val frameworkCoreVersion = formatFrameworkVersion(
                version = hookHealth.frameworkCoreVersion,
                versionCode = hookHealth.frameworkCoreVersionCode
            )
            val frameworkApi = hookHealth.frameworkApi
                .takeIf { it > 0 }
                ?: serviceSnapshot?.apiVersion
                ?: 0
            val loadingMethodState = when {
                frameworkName != null -> AboutDetectionState.Available(
                    frameworkLoadingLabel(frameworkName, frameworkMode)
                )
                hookHealth.healthy -> AboutDetectionState.Loaded
                !moduleUserEnabled -> AboutDetectionState.NotActivated
                else -> AboutDetectionState.NotActivated
            }
            val moduleState = when {
                !moduleUserEnabled -> AboutModuleState.Disabled
                hookIssueThisBoot -> AboutModuleState.Error
                hookHealthyThisBoot || moduleDetectedActive -> AboutModuleState.Active
                else -> AboutModuleState.Inactive
            }
            val currentPrivilege = when {
                rootGranted == true -> "Root · 已授权"
                shizukuAuthorized -> "Shizuku · Shell · 已授权"
                shizukuRunning -> "Shizuku · 未授权"
                else -> "普通应用权限"
            }
            val appVersionName = UpdateController.currentVersionName(appContext)
            val appVersionCode = UpdateController.currentVersionCode(appContext)
            val normalizedVersionName = normalizeAboutVersionName(appVersionName)
            AboutUiState(
                loading = false,
                moduleState = moduleState,
                appVersionName = appVersionName,
                appVersionCode = appVersionCode,
                moduleVersion = "v$normalizedVersionName ($appVersionCode)",
                hostVersion = formatPackageVersion(
                    detectedHostPackage?.let { packageInfo(appContext, it) }
                ),
                // The module API is the WeTyper module contract. Framework API is kept
                // separately so an injected framework version never masquerades as ours.
                moduleApi = MODULE_API.toString(),
                loadingMethodState = loadingMethodState,
                frameworkVersion = frameworkVersion,
                frameworkCoreVersion = frameworkCoreVersion,
                frameworkMode = frameworkMode,
                frameworkApi = frameworkApi.takeIf { it > 0 },
                deviceManufacturer = deviceManufacturer(),
                deviceModel = Build.MODEL.ifBlank { Build.DEVICE },
                systemVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                primaryArchitecture = primaryArchitecture(),
                supportedAbis = supportedAbis(),
                privilege = currentPrivilege,
                shizukuStatus = when {
                    shizukuAuthorized -> "服务运行中 · 已授权"
                    shizukuRunning -> "服务运行中 · 未授权"
                    else -> "服务未运行"
                },
                rootStatus = when (rootGranted) {
                    true -> "已获得 Root 权限"
                    false -> "当前未使用 Root 权限"
                    null -> null
                },
                moduleUserEnabled = moduleUserEnabled,
                hookObserved = hookHealth.observed,
                hookHealthy = hookHealth.healthy,
                hookErrorCount = hookHealth.errorCount,
                hookWarningCount = hookHealth.warningCount,
                hookHostPackage = hookHealth.hostPackage ?: detectedHostPackage,
                hookHostAppName = (hookHealth.hostPackage ?: detectedHostPackage)?.let {
                    applicationLabel(appContext, it)
                },
                hookFramework = frameworkName,
                imeState = when {
                    enabledServices == null || installedServices == null -> AboutImeState.Unknown
                    !targetImeInstalled -> AboutImeState.Disabled
                    currentImeIsHost -> AboutImeState.EnabledAndDefault
                    targetImeEnabled -> AboutImeState.Enabled
                    else -> AboutImeState.Disabled
                },
                imeEnabled = when {
                    enabledServices == null -> "状态未知"
                    targetImeEnabled -> "已启用"
                    else -> "未启用"
                },
                defaultIme = when {
                    currentIme.id == null -> "状态未知"
                    currentImeIsHost -> "已设为默认"
                    else -> "未设为默认"
                },
                currentImeId = currentIme.id,
                currentImePackage = currentImePackage,
                currentImeServiceClass = currentImeServiceClass,
                currentImeSource = currentIme.source,
                currentImeSecureId = currentIme.secureId,
                currentImeSourceConsistent = currentIme.sourceIdsConsistent,
                imeInstalled = when {
                    installedServices == null -> "状态未知"
                    targetImeInstalled -> "已安装"
                    else -> "未安装"
                },
                imeEnabledCount = enabledServices?.size,
                imeInstalledCount = installedServices?.size,
                targetImePackage = detectedHostPackage,
                targetImeInstalled = targetImeInstalled,
                targetImeEnabled = targetImeEnabled,
                targetImeSelected = currentImeIsHost,
                modulePackageName = appContext.packageName,
                // Android's public SDK does not expose the UserHandle helpers on every
                // compile SDK used by this project. App UIDs are partitioned per user.
                userId = (android.os.Process.myUid() / 100_000).coerceAtLeast(0),
                hookInstallStatus = hookHealth.installStatus,
                hookInstallAt = hookHealth.installAt,
                hookPoint = hookHealth.hookPoint,
                hookTargetProcess = hookHealth.targetProcess,
                hookTargetPid = hookHealth.targetPid,
                hookTargetUid = hookHealth.targetUid,
                hookLastSuccessAt = hookHealth.lastSuccessAt,
                hookLastIssueAt = hookHealth.lastIssueAt,
                hookLastMessage = hookHealth.lastMessage,
                sourcePackage = moduleStatus.sourcePackage
            )
        }.getOrElse { throwable ->
            AboutUiState(
                loading = false,
                moduleState = AboutModuleState.Error,
                appVersionName = runCatching { UpdateController.currentVersionName(appContext) }.getOrDefault(""),
                appVersionCode = runCatching { UpdateController.currentVersionCode(appContext) }.getOrDefault(0L),
                loadingMethodState = AboutDetectionState.Failed,
                deviceManufacturer = deviceManufacturer(),
                deviceModel = Build.MODEL.ifBlank { Build.DEVICE },
                systemVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                primaryArchitecture = primaryArchitecture(),
                supportedAbis = supportedAbis(),
                error = throwable.message ?: throwable.javaClass.simpleName
            )
        }
    }

    private fun packageInfo(context: Context, packageName: String): PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
        }
    }.getOrNull()

    private fun formatPackageVersion(info: PackageInfo?): String? {
        info ?: return null
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        return "${info.versionName.orEmpty().ifBlank { "未知版本" }} ($versionCode)"
    }

    private fun applicationLabel(context: Context, packageName: String): String? = runCatching {
        context.packageManager
            .getApplicationInfo(packageName, 0)
            .loadLabel(context.packageManager)
            .toString()
            .trim()
            .takeIf(String::isNotBlank)
    }.getOrNull()

    private fun formatFrameworkVersion(version: String?, versionCode: Long): String? {
        val value = version.orEmpty().trim()
        return buildString {
            if (value.isNotBlank()) append(value)
            if (versionCode > 0L) {
                if (isNotEmpty()) append(' ')
                append('(').append(versionCode).append(')')
            }
        }.takeIf(String::isNotBlank)
    }

    private fun inputMethodManager(context: Context): InputMethodManager? =
        context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager

    private fun queryCurrentIme(
        context: Context,
        inputMethodManager: InputMethodManager?
    ): CurrentImeSnapshot {
        val apiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching { inputMethodManager?.currentInputMethodInfo }.getOrNull()
        } else {
            null
        }
        val secureId = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            )
                ?.trim()
                ?.takeIf(String::isNotBlank)
        }.getOrNull()
        val component = apiInfo?.component ?: secureId?.let {
            ComponentName.unflattenFromString(it)
        }
        val id = component?.flattenToShortString()
            ?: apiInfo?.id?.trim()?.takeIf(String::isNotBlank)
            ?: secureId
        val apiId = apiInfo?.id?.trim()?.takeIf(String::isNotBlank)
        return CurrentImeSnapshot(
            id = id,
            component = component,
            secureId = secureId,
            sourceIdsConsistent = when {
                apiId != null && secureId != null -> apiId == secureId
                else -> null
            },
            source = when {
                apiInfo != null -> AboutImeSource.InputMethodManager
                secureId != null -> AboutImeSource.SettingsSecure
                else -> AboutImeSource.Unknown
            }
        )
    }

    private fun isWeTypeInputMethod(info: InputMethodInfo): Boolean =
        isWeTypeServiceName(info.serviceInfo?.name.orEmpty())

    private fun isWeTypeServiceName(serviceName: String): Boolean =
        serviceName == EXPECTED_IME_SERVICE || serviceName.endsWith(".WxHldService")

    private fun frameworkDisplayName(rawName: String): String {
        val name = rawName.trim()
        return when {
            name.contains("npatch", ignoreCase = true) -> "NPatch"
            name.contains("lspatch", ignoreCase = true) -> "LSPatch"
            name.contains("lsposed", ignoreCase = true) -> "LSPosed"
            else -> name
        }
    }

    private fun frameworkDisplayName(snapshot: ModernXposedServiceBridge.ServiceSnapshot): String =
        frameworkDisplayName(snapshot.frameworkName)

    private fun frameworkLoadingLabel(name: String, mode: String?): String =
        buildString {
            append(name)
            mode?.takeIf(String::isNotBlank)?.let {
                append(" · ").append(it)
            }
        }

    private fun deviceManufacturer(): String =
        Build.MANUFACTURER
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
            .ifBlank { "Android" }

    private fun primaryArchitecture(): String =
        Build.SUPPORTED_ABIS.firstOrNull(String::isNotBlank).orEmpty()

    private fun supportedAbis(): String =
        Build.SUPPORTED_ABIS.filter(String::isNotBlank).joinToString()

    private data class CurrentImeSnapshot(
        val id: String?,
        val component: ComponentName?,
        val secureId: String?,
        val sourceIdsConsistent: Boolean?,
        val source: AboutImeSource
    )

    private const val EXPECTED_IME_SERVICE = "com.tencent.wetype.plugin.hld.WxHldService"
}
