package com.kevcore.wetyper.ui.about

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import com.kevcore.wetyper.ActivationManager
import com.kevcore.wetyper.ModernXposedServiceBridge
import com.kevcore.wetyper.RemoteConfigSyncCoordinator
import com.kevcore.wetyper.ShizukuImeRestartController
import com.kevcore.wetyper.UpdateController
import com.xposed.wetypehook.ModuleActivationTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.util.Locale

internal object AboutInfoProvider {
    private const val HOST_PACKAGE = "com.tencent.wetype"
    private const val MODULE_API = 102

    suspend fun load(context: Context): AboutUiState = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext ?: context
        runCatching {
            val moduleStatus = ModuleActivationTracker.readStatus(appContext)
            val serviceSnapshot = ModernXposedServiceBridge.serviceSnapshot()
            val hostInfo = packageInfo(appContext, HOST_PACKAGE)
            val inputMethodManager = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val enabledServices = runCatching {
                inputMethodManager?.enabledInputMethodList.orEmpty()
            }.getOrDefault(emptyList())
            val hostIme = enabledServices.firstOrNull { it.packageName == HOST_PACKAGE }
            val defaultImeId = runCatching {
                Settings.Secure.getString(
                    appContext.contentResolver,
                    Settings.Secure.DEFAULT_INPUT_METHOD
                ).orEmpty()
            }.getOrDefault("")
            val shizukuRunning = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
            val shizukuAuthorized = shizukuRunning && runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
            val rootGranted = ShizukuImeRestartController.rootPermissionGranted()
            val frameworkName = serviceSnapshot?.frameworkName.orEmpty()
            val moduleDetectedActive =
                moduleStatus.isActive || serviceSnapshot != null || RemoteConfigSyncCoordinator.isBound()
            val frameworkVersion = serviceSnapshot?.let { snapshot ->
                formatFrameworkVersion(
                    name = snapshot.frameworkName,
                    version = snapshot.frameworkVersion,
                    versionCode = snapshot.frameworkVersionCode
                )
            }
            val loadingMethodState = when {
                serviceSnapshot != null && frameworkName.contains("npatch", ignoreCase = true) ->
                    AboutDetectionState.Available("NPatch / libxposed")
                serviceSnapshot != null -> AboutDetectionState.Available(
                    serviceSnapshot.frameworkName.ifBlank { "libxposed API ${serviceSnapshot.apiVersion}" }
                )
                RemoteConfigSyncCoordinator.isBound() ->
                    AboutDetectionState.Available("libxposed API $MODULE_API")
                moduleDetectedActive -> AboutDetectionState.Available("LSPosed / Xposed")
                else -> AboutDetectionState.NotActivated
            }
            val currentPrivilege = when {
                shizukuAuthorized -> "Shizuku · Shell · 已授权"
                rootGranted == true -> "Root · 已授权"
                shizukuRunning -> "Shizuku · 未授权"
                else -> "普通应用权限"
            }
            val appVersionName = UpdateController.currentVersionName(appContext)
            val appVersionCode = UpdateController.currentVersionCode(appContext)
            val normalizedVersionName = normalizeAboutVersionName(appVersionName)
            AboutUiState(
                loading = false,
                moduleState = if (moduleDetectedActive) AboutModuleState.Active else AboutModuleState.Inactive,
                appVersionName = appVersionName,
                appVersionCode = appVersionCode,
                moduleVersion = "v$normalizedVersionName ($appVersionCode)",
                hostVersion = formatPackageVersion(hostInfo),
                moduleApi = serviceSnapshot?.apiVersion?.toString()
                    ?: MODULE_API.toString().takeIf { RemoteConfigSyncCoordinator.isBound() },
                loadingMethodState = loadingMethodState,
                frameworkVersion = frameworkVersion,
                npatchVersion = serviceSnapshot
                    ?.takeIf { it.frameworkName.contains("npatch", ignoreCase = true) }
                    ?.let {
                        it.frameworkVersion.ifBlank { it.frameworkVersionCode.toString() }
                            .let { version -> if (it.frameworkVersionCode > 0L) "$version (${it.frameworkVersionCode})" else version }
                    },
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
                imeEnabled = if (hostIme != null) "已启用" else "未启用",
                defaultIme = if (defaultImeId.startsWith("$HOST_PACKAGE/")) "已设为默认" else "未设为默认",
                imeService = hostIme?.id ?: defaultImeId.takeIf { it.startsWith("$HOST_PACKAGE/") },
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

    private fun formatFrameworkVersion(name: String, version: String, versionCode: Long): String? {
        val prefix = name.trim()
        val value = version.trim()
        return buildString {
            if (prefix.isNotBlank()) append(prefix)
            if (value.isNotBlank()) {
                if (isNotEmpty()) append(' ')
                append(value)
            }
            if (versionCode > 0L) {
                if (isNotEmpty()) append(' ')
                append('(').append(versionCode).append(')')
            }
        }.takeIf(String::isNotBlank)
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
}
