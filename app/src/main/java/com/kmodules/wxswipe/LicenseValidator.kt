package com.kevcore.wetyper

import android.content.Context
import android.util.Log
import com.tencent.cos.xml.CosXmlService
import com.tencent.cos.xml.CosXmlServiceConfig
import com.tencent.cos.xml.exception.CosXmlClientException
import com.tencent.cos.xml.exception.CosXmlServiceException
import com.tencent.cos.xml.model.`object`.GetObjectRequest
import com.tencent.cos.xml.model.`object`.PutObjectRequest
import com.tencent.qcloud.core.auth.ShortTimeCredentialProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * 激活码验证服务
 * 负责与腾讯云 COS 交互，验证激活码有效性
 */
object LicenseValidator {
    
    private const val TAG = "LicenseValidator"
    private const val CREDENTIAL_DURATION_SECONDS = 600L
    private const val LOCAL_LICENSE_FILE_NAME = "licenses.json"
    @Volatile
    private var cosXmlService: CosXmlService? = null
    
    /**
     * 验证激活码
     * @param context 上下文
     * @param licenseKey 激活码字符串
     * @return 验证结果
     */
    suspend fun validateLicense(context: Context, licenseKey: String): ValidationResult {
        return withContext(Dispatchers.IO) {
            try {
                val deviceId = ActivationService.getDeviceId(context)
                
                // 1. 从 COS 获取激活码列表
                val licenses = fetchLicensesFromCos(context)
                if (licenses == null) {
                    return@withContext ValidationResult.Error("无法获取激活码数据")
                }
                
                // 2. 检查激活码是否存在
                val licenseData = licenses.optJSONObject(licenseKey)
                if (licenseData == null) {
                    return@withContext ValidationResult.Invalid("激活码无效")
                }
                
                // 2.5 检查激活码是否被拉黑
                val isBlacklisted = licenseData.optBoolean("blacklisted", false)
                if (isBlacklisted) {
                    // 拉黑时扩散：把当前设备加入全局设备黑名单
                    blacklistDevice(context, licenses, deviceId)
                    return@withContext ValidationResult.Invalid("激活码已被禁用")
                }
                
                // 2.6 检查设备是否在全局黑名单中
                val deviceBlacklist = licenses.optJSONArray("device_blacklist")
                if (deviceBlacklist != null) {
                    for (i in 0 until deviceBlacklist.length()) {
                        if (deviceBlacklist.getString(i) == deviceId) {
                            return@withContext ValidationResult.Invalid("该设备已被禁用")
                        }
                    }
                }
                
                // 3. 检查激活码是否已被其他设备绑定
                val isUsed = licenseData.optBoolean("used", false)
                if (isUsed) {
                    val boundDevice = licenseData.optString("device_id", "")
                    if (boundDevice == deviceId) {
                        // 同一设备重新激活
                        ActivationService.saveActivation(context, licenseKey)
                        return@withContext ValidationResult.Success("激活码已在此设备激活")
                    } else {
                        return@withContext ValidationResult.Invalid("激活码已被其他设备使用")
                    }
                }
                
                // 4. 激活码有效且未绑定设备 → 绑定当前设备并激活
                val activationResult = activateLicense(context, licenseKey, deviceId)
                if (activationResult) {
                    ActivationService.saveActivation(context, licenseKey)
                    return@withContext ValidationResult.Success("激活成功")
                } else {
                    return@withContext ValidationResult.Error("激活失败，请稍后重试")
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "验证激活码失败", e)
                return@withContext ValidationResult.Error("验证过程发生错误: ${e.message}")
            }
        }
    }

    /**
     * 根据当前设备 ID 自动恢复已绑定的激活码。
     * 用于卸载重装后从 COS 恢复本地激活状态，无需用户再次输入卡密。
     */
    suspend fun restoreActivationByDeviceId(context: Context): ValidationResult {
        return withContext(Dispatchers.IO) {
            try {
                val deviceId = ActivationService.getDeviceId(context)
                val licenses = fetchLicensesFromCos(context)
                    ?: return@withContext ValidationResult.Error("无法获取激活码数据")

                // 检查设备是否在全局黑名单中
                val deviceBlacklist = licenses.optJSONArray("device_blacklist")
                if (deviceBlacklist != null) {
                    for (i in 0 until deviceBlacklist.length()) {
                        if (deviceBlacklist.getString(i) == deviceId) {
                            return@withContext ValidationResult.Invalid("该设备已被禁用")
                        }
                    }
                }

                val keys = licenses.keys()
                while (keys.hasNext()) {
                    val licenseKey = keys.next()
                    val licenseData = licenses.optJSONObject(licenseKey) ?: continue
                    // 跳过已拉黑的激活码
                    if (licenseData.optBoolean("blacklisted", false)) continue
                    val boundDevice = licenseData.optString("device_id", "")
                    val isUsed = licenseData.optBoolean("used", false)
                    if (boundDevice == deviceId && isUsed) {
                        ActivationService.saveActivation(context, licenseKey)
                        return@withContext ValidationResult.Success("已根据设备ID自动恢复激活")
                    }
                }

                ValidationResult.Invalid("当前设备没有已绑定的激活码")
            } catch (e: Exception) {
                Log.e(TAG, "自动恢复激活失败", e)
                ValidationResult.Error("自动恢复激活失败: ${e.message}")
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
                val licenses = fetchLicensesFromCos(context)
                val licenseData = licenses?.optJSONObject(licenseKey)
                licenseData?.optBoolean("blacklisted", false) == true
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * 将设备加入全局黑名单（写入 licenses.json 的 device_blacklist 数组）
     */
    private fun blacklistDevice(context: Context?, licenses: JSONObject, deviceId: String) {
        val list = licenses.optJSONArray("device_blacklist") ?: org.json.JSONArray()
        for (i in 0 until list.length()) {
            if (list.getString(i) == deviceId) return // 已在黑名单中
        }
        list.put(deviceId)
        licenses.put("device_blacklist", list)
        if (context != null) saveLicensesToCos(context, licenses)
    }

    /**
     * 从 COS 获取激活码列表
     */
    private fun fetchLicensesFromCos(context: Context): JSONObject? {
        return try {
            val file = downloadLicenseFile(context)
            JSONObject(file.readText())
        } catch (e: CosXmlClientException) {
            Log.e(TAG, "获取激活码文件客户端异常: ${e.message}", e)
            null
        } catch (e: CosXmlServiceException) {
            Log.e(
                TAG,
                "获取激活码文件服务端异常: status=${e.statusCode}, code=${e.errorCode}, requestId=${e.requestId}, message=${e.message}",
                e
            )
            null
        } catch (e: Exception) {
            Log.e(TAG, "解析激活码文件异常", e)
            null
        }
    }
    
    /**
     * 激活激活码并绑定设备
     */
    private fun activateLicense(context: Context, licenseKey: String, deviceId: String): Boolean {
        return try {
            // 读取当前激活码数据
            val licenses = fetchLicensesFromCos(context) ?: JSONObject()
            
            // 更新激活码状态
            val licenseData = licenses.optJSONObject(licenseKey) ?: JSONObject()
            licenseData.put("used", true)
            licenseData.put("device_id", deviceId)
            licenseData.put("activated_at", System.currentTimeMillis())
            // 记录激活历史（保留每次的时间）
            val history = licenseData.optJSONArray("activation_history") ?: org.json.JSONArray()
            val record = JSONObject()
            record.put("device_id", deviceId)
            record.put("time", System.currentTimeMillis())
            history.put(record)
            licenseData.put("activation_history", history)
            licenseData.put("activation_count", history.length())
            licenses.put(licenseKey, licenseData)
            
            // 保存回 COS
            saveLicensesToCos(context, licenses)
        } catch (e: CosXmlClientException) {
            Log.e(TAG, "激活激活码客户端异常: ${e.message}", e)
            false
        } catch (e: CosXmlServiceException) {
            Log.e(
                TAG,
                "激活激活码服务端异常: status=${e.statusCode}, code=${e.errorCode}, requestId=${e.requestId}, message=${e.message}",
                e
            )
            false
        } catch (e: Exception) {
            Log.e(TAG, "激活激活码失败", e)
            false
        }
    }
    
    /**
     * 保存激活码数据到 COS
     */
    private fun saveLicensesToCos(context: Context, licenses: JSONObject): Boolean {
        return try {
            val putRequest = PutObjectRequest(
                CosConfig.BUCKET_NAME,
                CosConfig.LICENSE_FILE_PATH,
                licenses.toString().toByteArray(Charsets.UTF_8)
            )
            getCosService(context).putObject(putRequest)
            true
        } catch (e: CosXmlClientException) {
            Log.e(TAG, "保存激活码文件客户端异常: ${e.message}", e)
            false
        } catch (e: CosXmlServiceException) {
            Log.e(
                TAG,
                "保存激活码文件服务端异常: status=${e.statusCode}, code=${e.errorCode}, requestId=${e.requestId}, message=${e.message}",
                e
            )
            false
        } catch (e: Exception) {
            Log.e(TAG, "保存激活码文件异常", e)
            false
        }
    }
    
    private fun getCosService(context: Context): CosXmlService {
        return cosXmlService ?: synchronized(this) {
            cosXmlService ?: createCosService(context.applicationContext).also {
                cosXmlService = it
            }
        }
    }

    private fun createCosService(context: Context): CosXmlService {
        val serviceConfig = CosXmlServiceConfig.Builder()
            .setRegion(CosConfig.REGION)
            .isHttps(true)
            .builder()
        val credentialProvider = ShortTimeCredentialProvider(
            CosConfig.SECRET_ID,
            CosConfig.SECRET_KEY,
            CREDENTIAL_DURATION_SECONDS
        )
        return CosXmlService(context, serviceConfig, credentialProvider)
    }

    private fun downloadLicenseFile(context: Context): File {
        val cacheDir = File(context.cacheDir, "cos_licenses").apply {
            if (!exists()) {
                mkdirs()
            }
        }
        val file = File(cacheDir, LOCAL_LICENSE_FILE_NAME)
        if (file.exists()) {
            file.delete()
        }

        val getRequest = GetObjectRequest(
            CosConfig.BUCKET_NAME,
            CosConfig.LICENSE_FILE_PATH,
            cacheDir.absolutePath,
            LOCAL_LICENSE_FILE_NAME
        )
        getCosService(context).getObject(getRequest)
        return file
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
