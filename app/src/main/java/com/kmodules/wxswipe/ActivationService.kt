package com.kevcore.wetyper

import android.content.Context
import android.provider.Settings
import java.io.File
import java.security.MessageDigest

/**
 * 激活码服务
 * 用于管理应用的激活状态，支持设备绑定
 * 激活状态使用 SharedPreferences 存储，确保卸载后重新安装仍可保持
 */
class ActivationService {
    
    companion object {
        private const val PREFS_NAME = "wetyper_activation"
        private const val KEY_ACTIVATED = "is_activated"
        private const val KEY_LICENSE_KEY = "license_key"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_ACTIVATION_TIME = "activation_time"
        
        /**
         * 获取设备唯一标识符
         * 使用 Android ID 作为基础，确保每台设备唯一
         */
        @JvmStatic
        fun getDeviceId(context: Context): String {
            val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            return generateDeviceHash(androidId)
        }
        
        /**
         * 生成设备哈希值
         * 使用 SHA-256 对 Android ID 进行哈希，确保安全性
         */
        private fun generateDeviceHash(androidId: String): String {
            val bytes = androidId.toByteArray()
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(bytes)
            return digest.fold("") { str, it -> str + "%02x".format(it) }
        }
        
        /**
         * 检查是否已激活
         */
        @JvmStatic
        fun isActivated(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_ACTIVATED, false)
        }
        
        /**
         * 获取激活码
         */
        @JvmStatic
        fun getLicenseKey(context: Context): String? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_LICENSE_KEY, null)
        }
        
        /**
         * 获取激活时间
         */
        @JvmStatic
        fun getActivationTime(context: Context): Long {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getLong(KEY_ACTIVATION_TIME, 0)
        }
        
        /**
         * 保存激活状态
         * @param context 上下文
         * @param licenseKey 激活码
         */
        @JvmStatic
        fun saveActivation(context: Context, licenseKey: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val deviceId = getDeviceId(context)
            
            prefs.edit().apply {
                putBoolean(KEY_ACTIVATED, true)
                putString(KEY_LICENSE_KEY, licenseKey)
                putString(KEY_DEVICE_ID, deviceId)
                putLong(KEY_ACTIVATION_TIME, System.currentTimeMillis())
            }.commit()
            makePrefsReadable(context)
            syncActivationToHookConfig(context, true)
            
            // 设置系统属性，供 Xposed 模块读取
            setSystemProperty(context, true)
        }
        
        /**
         * 清除激活状态
         * 用于测试或重置
         */
        @JvmStatic
        fun clearActivation(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().clear().commit()
            makePrefsReadable(context)
            syncActivationToHookConfig(context, false)
            
            // 清除系统属性
            setSystemProperty(context, false)
        }
        
        /**
         * 验证激活状态
         * 检查本地存储的激活信息是否有效
         */
        @JvmStatic
        fun validateActivation(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val isActivated = prefs.getBoolean(KEY_ACTIVATED, false)
            val deviceId = prefs.getString(KEY_DEVICE_ID, null)
            val currentDeviceId = getDeviceId(context)
            
            // 检查是否已激活且设备ID匹配
            return isActivated && deviceId == currentDeviceId
        }
        
        /**
         * 设置系统属性（用于 Xposed 模块激活状态检查）
         * 需要 root 权限或系统权限
         */
        @JvmStatic
        fun setSystemProperty(context: Context, activated: Boolean) {
            try {
                val process = Runtime.getRuntime().exec(arrayOf(
                    "setprop", "persist.wetyper.activated", activated.toString()
                ))
                process.waitFor()
            } catch (e: Exception) {
                // 忽略设置系统属性失败
            }
        }

        /**
         * 让 Xposed 进程可以通过 XSharedPreferences 读取模块自己的激活状态。
         */
        @JvmStatic
        fun makePrefsReadable(context: Context) {
            try {
                val dataDir = File(context.applicationInfo.dataDir)
                if (dataDir.exists()) {
                    dataDir.setExecutable(true, false)
                    dataDir.setReadable(true, false)
                }
                val prefsFile = File(context.applicationInfo.dataDir + "/shared_prefs/" + PREFS_NAME + ".xml")
                if (prefsFile.exists()) {
                    prefsFile.setReadable(true, false)
                    val parent = prefsFile.parentFile
                    if (parent != null) {
                        parent.setExecutable(true, false)
                        parent.setReadable(true, false)
                    }
                }
            } catch (e: Exception) {
                // 忽略权限调整失败，Hook 侧仍会尝试系统属性兜底
            }
        }

        @JvmStatic
        fun syncActivationToHookConfig(context: Context, activated: Boolean = isActivated(context)) {
            try {
                val prefs = ActionConfig.prefs(context)
                val now = System.currentTimeMillis()
                val version = maxOf(now, prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, 0L) + 1L)
                prefs.edit()
                    .putBoolean(ActionConfig.KEY_MODULE_ACTIVATED, activated)
                    .putLong(ActionConfig.KEY_CONFIG_VERSION, version)
                    .commit()
                ActionConfig.makePrefsReadable(context)
            } catch (e: Exception) {
                // Hook 侧还有其它兜底路径，忽略同步失败
            }
        }
    }
}
