package com.kevcore.wetyper

import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object UpdateController {
    private const val TAG = "UpdateController"

    suspend fun checkForUpdate(context: Context): CheckResult = withContext(Dispatchers.IO) {
        if (isBlockedBySettings(context)) {
            Log.i(TAG, "Skip update check: disabled by settings")
            return@withContext CheckResult.UpToDate
        }
        runCatching {
            val updateInfo = fetchUpdateInfo()
            val currentVersionCode = currentVersionCode(context)
            if (!updateInfo.enabled) {
                CheckResult.UpToDate
            } else if (currentVersionCode < updateInfo.minSupportedVersionCode.toLong()) {
                CheckResult.ForceUpdate(updateInfo)
            } else if (updateInfo.forceUpdate &&
                updateInfo.latestVersionCode > 0 &&
                currentVersionCode < updateInfo.latestVersionCode.toLong()
            ) {
                CheckResult.ForceUpdate(updateInfo)
            } else if (updateInfo.latestVersionCode > 0 &&
                currentVersionCode < updateInfo.latestVersionCode.toLong()
            ) {
                CheckResult.OptionalUpdate(updateInfo)
            } else {
                CheckResult.UpToDate
            }
        }.getOrElse { throwable ->
            Log.e(TAG, "检查更新失败", throwable)
            CheckResult.Error(throwable.message ?: "检查更新失败")
        }
    }

    fun isBlockedBySettings(context: Context): Boolean =
        ActionConfig.prefs(context).getBoolean("disable_hot_update", false)

    fun currentVersionCode(context: Context): Long {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }
    }

    fun currentVersionName(context: Context): String {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return packageInfo.versionName ?: ""
    }

    private fun fetchUpdateInfo(): UpdateInfo {
        val json = BackendApiClient.getJson("/api/update")
        if (json.optBoolean("ok", true) == false) {
            throw IllegalStateException(json.optString("message", "版本配置加载失败"))
        }
        return UpdateInfo(
            enabled = json.optBoolean("enabled", true),
            forceUpdate = json.optBoolean(
                "forceUpdate",
                json.optBoolean(
                    "force",
                    json.optBoolean(
                        "mandatory",
                        json.optBoolean("required", false)
                    )
                )
            ),
            minSupportedVersionCode = json.optInt(
                "minSupportedVersionCode",
                json.optInt("minVersionCode", 0)
            ),
            latestVersionCode = json.optInt(
                "latestVersionCode",
                json.optInt("versionCode", 0)
            ),
            latestVersionName = json.optString(
                "latestVersionName",
                json.optString("versionName", "")
            ),
            downloadUrl = json.optString(
                "downloadUrl",
                json.optString("url", "")
            ),
            message = json.optString("message", ""),
            changelog = json.optString(
                "changelog",
                json.optString("releaseNotes", "")
            )
        )
    }

    data class UpdateInfo(
        val enabled: Boolean,
        val forceUpdate: Boolean,
        val minSupportedVersionCode: Int,
        val latestVersionCode: Int,
        val latestVersionName: String,
        val downloadUrl: String,
        val message: String,
        val changelog: String
    )

    sealed class CheckResult {
        data object UpToDate : CheckResult()
        data class ForceUpdate(val updateInfo: UpdateInfo) : CheckResult()
        data class OptionalUpdate(val updateInfo: UpdateInfo) : CheckResult()
        data class Error(val message: String) : CheckResult()
    }
}
