package com.kevcore.wetyper

import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

object UpdateController {
    private const val TAG = "UpdateController"
    private const val MAX_SILENT_RETRIES = 3
    private const val RETRY_BASE_DELAY_MS = 350L

    enum class CheckTrigger {
        Automatic,
        Manual
    }

    suspend fun checkForUpdate(context: Context): CheckResult = withContext(Dispatchers.IO) {
        PersistentDebugLogger.event(
            tag = TAG,
            name = "update_check",
            fields = mapOf("phase" to "start")
        )
        try {
            val updateInfo = retryUpdateRequest {
                fetchUpdateInfo()
            }
            val currentVersionCode = currentVersionCode(context)
            val result = if (!updateInfo.enabled) {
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
            PersistentDebugLogger.event(
                tag = TAG,
                name = "update_check",
                fields = mapOf(
                    "phase" to "result",
                    "result" to when (result) {
                        is CheckResult.ForceUpdate -> "force_update"
                        is CheckResult.OptionalUpdate -> "optional_update"
                        CheckResult.UpToDate -> "up_to_date"
                        is CheckResult.Error -> "error"
                    },
                    "current_version_code" to currentVersionCode,
                    "latest_version_code" to updateInfo.latestVersionCode,
                    "enabled" to updateInfo.enabled
                )
            )
            result
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Log.e(TAG, "检测更新失败", throwable)
            PersistentDebugLogger.event(
                tag = TAG,
                name = "update_check",
                fields = mapOf(
                    "phase" to "failure",
                    "error_type" to throwable.javaClass.simpleName
                ),
                level = "ERROR"
            )
            CheckResult.Error(throwable.message ?: "检测更新失败")
        }
    }

    internal suspend fun <T> retryUpdateRequest(
        maxRetries: Int = MAX_SILENT_RETRIES,
        waitBeforeRetry: suspend (Long) -> Unit = { delay(it) },
        onRetry: (attempt: Int, maxRetries: Int, failure: Exception) -> Unit =
            { attempt, retryLimit, failure ->
                Log.w(
                    TAG,
                    "Update request failed; silent retry $attempt/$retryLimit",
                    failure
                )
                PersistentDebugLogger.event(
                    tag = TAG,
                    name = "update_check",
                    fields = mapOf(
                        "phase" to "retry",
                        "attempt" to attempt,
                        "max_retries" to retryLimit,
                        "error_type" to failure.javaClass.simpleName
                    ),
                    level = "WARN"
                )
            },
        request: () -> T
    ): T {
        require(maxRetries >= 0)
        var lastFailure: Exception? = null
        for (attempt in 0..maxRetries) {
            try {
                return request()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                lastFailure = failure
                if (attempt == maxRetries) break
                onRetry(attempt + 1, maxRetries, failure)
                val retryDelayMs = RETRY_BASE_DELAY_MS * (1L shl attempt.coerceAtMost(2))
                waitBeforeRetry(retryDelayMs)
            }
        }
        throw checkNotNull(lastFailure)
    }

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

    fun shouldShowPrompt(
        result: CheckResult,
        automaticCheckEnabled: Boolean,
        trigger: CheckTrigger
    ): Boolean = when (result) {
        is CheckResult.ForceUpdate -> true
        is CheckResult.OptionalUpdate ->
            trigger == CheckTrigger.Manual || automaticCheckEnabled
        CheckResult.UpToDate,
        is CheckResult.Error -> false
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
