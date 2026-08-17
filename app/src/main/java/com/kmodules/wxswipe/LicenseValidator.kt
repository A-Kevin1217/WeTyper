package com.kevcore.wetyper

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 激活码验证服务
 * 负责调用后端接口验证激活码有效性。
 */
object LicenseValidator {
    
    private const val TAG = "LicenseValidator"
    
    /**
     * 验证激活码
     * @param context 上下文
     * @param licenseKey 激活码字符串
     * @return 验证结果
     */
    suspend fun validateLicense(context: Context, licenseKey: String): ValidationResult {
        return withContext(Dispatchers.IO) {
            try {
                val body = buildDevicePayload(context).put("licenseKey", licenseKey)
                val response = BackendApiClient.postJson("/api/activate", body)
                return@withContext handleActivationResponse(context, response, licenseKey)
            } catch (e: BackendApiClient.ApiException) {
                Log.e(TAG, "验证激活码接口异常: code=${e.apiCode}, status=${e.statusCode}", e)
                return@withContext e.toValidationResult()
            } catch (e: Exception) {
                Log.e(TAG, "验证激活码失败", e)
                return@withContext ValidationResult.Error("验证过程发生错误，请检查网络后重试")
            }
        }
    }

    /**
     * 根据当前设备 ID 自动恢复已绑定的激活码。
     * 用于卸载重装后从后端恢复本地激活状态，无需用户再次输入卡密。
     */
    suspend fun restoreActivationByDeviceId(context: Context): ValidationResult {
        return withContext(Dispatchers.IO) {
            try {
                val response = BackendApiClient.postJsonQuick("/api/restore", buildDevicePayload(context))
                return@withContext handleActivationResponse(context, response)
            } catch (e: BackendApiClient.ApiException) {
                Log.e(TAG, "自动恢复激活接口异常: code=${e.apiCode}, status=${e.statusCode}", e)
                return@withContext e.toValidationResult()
            } catch (e: Exception) {
                Log.e(TAG, "自动恢复激活失败", e)
                ValidationResult.Error("自动恢复激活失败，请检查网络后重试")
            }
        }
    }

    /**
     * Restore using an explicit stable candidate list. This is used by NPatch
     * embedded settings before the Compose UI reads activation, so avoid
     * generating a new random fallback ID on a clean embedded host profile.
     */
    suspend fun restoreActivationByStableDeviceIds(
        context: Context,
        candidates: List<String>
    ): ValidationResult {
        return withContext(Dispatchers.IO) {
            try {
                val stableCandidates = candidates
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .distinct()
                if (stableCandidates.isEmpty()) {
                    return@withContext ValidationResult.Error("没有可用于恢复的稳定设备 ID")
                }
                val response = BackendApiClient.postJsonQuick(
                    "/api/restore",
                    buildDevicePayload(stableCandidates.first(), stableCandidates)
                )
                return@withContext handleActivationResponse(context, response)
            } catch (e: BackendApiClient.ApiException) {
                Log.e(TAG, "稳定设备 ID 自动恢复接口异常: code=${e.apiCode}, status=${e.statusCode}", e)
                return@withContext e.toValidationResult()
            } catch (e: Exception) {
                Log.e(TAG, "稳定设备 ID 自动恢复失败", e)
                ValidationResult.Error("自动恢复激活失败，请检查网络后重试")
            }
        }
    }

    /**
     * 检查当前本地激活码在服务端是否仍然有效。
     * 与 activate 不同，这里只校验状态，不会重新写入激活时间。
     */
    suspend fun checkLicense(context: Context, licenseKey: String): ValidationResult {
        return withContext(Dispatchers.IO) {
            try {
                val body = buildDevicePayload(context).put("licenseKey", licenseKey)
                val response = BackendApiClient.postJson("/api/check", body)
                val message = response.optString("message", "激活状态检查失败")
                if (response.optBoolean("ok", false) && response.optBoolean("activated", false)) {
                    return@withContext ValidationResult.Success(message.ifBlank { "激活状态有效" })
                }
                return@withContext ValidationResult.Invalid(message.ifBlank { "激活状态无效" })
            } catch (e: BackendApiClient.ApiException) {
                Log.e(TAG, "检查激活码接口异常: code=${e.apiCode}, status=${e.statusCode}", e)
                return@withContext e.toValidationResult()
            } catch (e: Exception) {
                Log.e(TAG, "检查激活码状态失败", e)
                return@withContext ValidationResult.Error("检查激活状态失败，请检查网络后重试")
            }
        }
    }
    
    /**
     * 检查指定激活码是否被拉黑
     * @return true 表示已拉黑，false 表示正常或网络异常（不影响使用）
     */
    suspend fun isLicenseBlacklisted(context: Context, licenseKey: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val body = buildDevicePayload(context).put("licenseKey", licenseKey)
                val response = BackendApiClient.postJson("/api/check", body)
                val code = response.optString("code")
                response.optBoolean("ok", false) == false && isBlacklistCode(code)
            } catch (e: BackendApiClient.ApiException) {
                isBlacklistCode(e.apiCode)
            } catch (e: Exception) {
                Log.e(TAG, "检查激活码状态失败", e)
                false
            }
        }
    }

    private fun buildDevicePayload(context: Context): JSONObject {
        val deviceId = ActivationService.getDeviceId(context)
        return buildDevicePayload(deviceId, ActivationService.getDeviceIdCandidates(context))
    }

    private fun buildDevicePayload(deviceId: String, deviceIdCandidates: List<String>): JSONObject {
        val candidates = JSONArray()
        deviceIdCandidates
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
            .forEach { candidates.put(it) }
        return JSONObject()
            .put("deviceId", deviceId)
            .put("deviceIdCandidates", candidates)
    }

    private fun handleActivationResponse(
        context: Context,
        response: JSONObject,
        fallbackLicenseKey: String = ""
    ): ValidationResult {
        val message = response.optString("message", "激活失败")
        if (response.optBoolean("ok", false) && response.optBoolean("activated", false)) {
            val licenseKey = response.optString("licenseKey", fallbackLicenseKey).trim()
            if (licenseKey.isBlank()) {
                return ValidationResult.Error("服务响应缺少激活码")
            }
            val responseDeviceId = response.optString("deviceId", "").trim()
            val deviceId = responseDeviceId.ifBlank { ActivationService.getDeviceId(context) }
            ActivationService.saveActivationFromBackend(
                context = context,
                licenseKey = licenseKey,
                deviceId = deviceId,
                deviceIdCandidates = ActivationService.getStableDeviceIdCandidates(context)
            )
            return ValidationResult.Success(message.ifBlank { "激活成功" })
        }
        return ValidationResult.Invalid(message.ifBlank { "激活失败" })
    }

    private fun BackendApiClient.ApiException.toValidationResult(): ValidationResult {
        return if (statusCode in 400..499) {
            ValidationResult.Invalid(apiMessage.ifBlank { "请求无效" })
        } else {
            ValidationResult.Error(apiMessage.ifBlank { "服务暂时不可用" })
        }
    }

    private fun isBlacklistCode(code: String): Boolean {
        return code == "license_blacklisted" || code == "device_blacklisted"
    }
    
    /**
     * 验证结果封装
     */
    sealed class ValidationResult {
        data class Success(val message: String) : ValidationResult()
        data class Invalid(val message: String) : ValidationResult()
        data class Error(val message: String) : ValidationResult()
    }
}
