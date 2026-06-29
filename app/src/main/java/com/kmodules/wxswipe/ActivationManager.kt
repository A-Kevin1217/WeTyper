package com.kevcore.wetyper

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 激活码管理器
 * 整合激活服务和验证服务，提供统一的激活管理接口
 */
object ActivationManager {
    
    private const val PREFS_NAME = "wetyper_activation_prefs"
    private const val KEY_FIRST_INSTALL_TIME = "first_install_time"
    private const val KEY_LAST_VALIDATION_TIME = "last_validation_time"
    
    /**
     * 初始化激活管理器
     * 在应用启动时调用，检查激活状态
     */
    fun initialize(context: Context) {
        // 记录首次安装时间
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_FIRST_INSTALL_TIME)) {
            prefs.edit().putLong(KEY_FIRST_INSTALL_TIME, System.currentTimeMillis()).apply()
        }
        
        // 验证激活状态
        validateActivationOnStartup(context)
    }
    
    /**
     * 启动时验证激活状态
     * 确保激活状态与设备绑定一致，且激活码未被拉黑
     */
    private fun validateActivationOnStartup(context: Context) {
        if (ActivationService.isActivated(context)) {
            val isValid = ActivationService.validateActivation(context)
            if (!isValid) {
                ActivationService.clearActivation(context)
                return
            }
            // 检查激活码是否被拉黑（网络异常时不影响使用）
            val licenseKey = ActivationService.getLicenseKey(context)
            if (licenseKey != null) {
                kotlinx.coroutines.runBlocking {
                    val blacklisted = LicenseValidator.isLicenseBlacklisted(context, licenseKey)
                    if (blacklisted) {
                        ActivationService.clearActivation(context)
                    }
                }
            }
        }
    }
    
    /**
     * 激活激活码
     * @param context 上下文
     * @param licenseKey 激活码字符串
     * @param callback 激活结果回调
     */
    suspend fun activate(context: Context, licenseKey: String): ActivationResult {
        // 验证激活码格式
        if (!isValidLicenseFormat(licenseKey)) {
            return ActivationResult.InvalidFormat("激活码格式无效")
        }
        
        // 调用验证服务
        val validationResult = LicenseValidator.validateLicense(context, licenseKey)
        
        return when (validationResult) {
            is LicenseValidator.ValidationResult.Success -> {
                // 记录验证时间
                recordValidationTime(context)
                ActivationResult.Success(validationResult.message)
            }
            is LicenseValidator.ValidationResult.Invalid -> {
                ActivationResult.Invalid(validationResult.message)
            }
            is LicenseValidator.ValidationResult.Error -> {
                ActivationResult.Error(validationResult.message)
            }
        }
    }

    /**
     * 根据设备 ID 自动恢复激活状态。
     */
    suspend fun autoActivateByDeviceId(context: Context): ActivationResult {
        if (isActivated(context)) {
            return ActivationResult.Success("已激活")
        }

        val validationResult = LicenseValidator.restoreActivationByDeviceId(context)
        return when (validationResult) {
            is LicenseValidator.ValidationResult.Success -> {
                recordValidationTime(context)
                ActivationResult.Success(validationResult.message)
            }
            is LicenseValidator.ValidationResult.Invalid -> {
                ActivationResult.Invalid(validationResult.message)
            }
            is LicenseValidator.ValidationResult.Error -> {
                ActivationResult.Error(validationResult.message)
            }
        }
    }
    
    /**
     * 检查是否已激活
     */
    fun isActivated(context: Context): Boolean {
        return ActivationService.isActivated(context) && ActivationService.validateActivation(context)
    }
    
    /**
     * 获取激活信息
     */
    fun getActivationInfo(context: Context): ActivationInfo? {
        if (!isActivated(context)) {
            return null
        }
        
        return ActivationInfo(
            licenseKey = ActivationService.getLicenseKey(context),
            deviceId = ActivationService.getDeviceId(context),
            activationTime = ActivationService.getActivationTime(context),
            firstInstallTime = getFirstInstallTime(context)
        )
    }
    
    /**
     * 重置激活状态
     * 用于测试或特殊情况
     */
    fun resetActivation(context: Context) {
        ActivationService.clearActivation(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
    
    /**
     * 验证激活码格式
     * 激活码格式：XXXX-XXXX-XXXX-XXXX（4组4位字母数字）
     */
    private fun isValidLicenseFormat(licenseKey: String): Boolean {
        val regex = Regex("^[A-Za-z0-9]{4}-[A-Za-z0-9]{4}-[A-Za-z0-9]{4}-[A-Za-z0-9]{4}$")
        return regex.matches(licenseKey)
    }
    
    /**
     * 记录验证时间
     */
    private fun recordValidationTime(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_VALIDATION_TIME, System.currentTimeMillis()).apply()
    }
    
    /**
     * 获取首次安装时间
     */
    private fun getFirstInstallTime(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_FIRST_INSTALL_TIME, 0L)
    }
    
    /**
     * 格式化时间
     */
    fun formatTime(timestamp: Long): String {
        if (timestamp == 0L) return "未知"
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
    
    /**
     * 激活结果
     */
    sealed class ActivationResult {
        data class Success(val message: String) : ActivationResult()
        data class Invalid(val message: String) : ActivationResult()
        data class InvalidFormat(val message: String) : ActivationResult()
        data class Error(val message: String) : ActivationResult()
    }
    
    /**
     * 激活信息
     */
    data class ActivationInfo(
        val licenseKey: String?,
        val deviceId: String,
        val activationTime: Long,
        val firstInstallTime: Long
    )
}
