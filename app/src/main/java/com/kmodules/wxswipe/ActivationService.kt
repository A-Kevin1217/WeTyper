package com.kevcore.wetyper

import android.content.Context
import android.media.MediaDrm
import android.os.Build
import android.os.Environment
import android.provider.Settings
import java.io.File
import java.security.MessageDigest
import java.util.UUID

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
        private const val KEY_RANDOM_DEVICE_ID = "random_device_id"
        private const val INVALID_ANDROID_ID = "9774d56d682e549c"
        private const val PUBLIC_DEVICE_ID_DIR = ".wetyper"
        private const val PUBLIC_DEVICE_ID_FILE = "device_id"
        private val WIDEVINE_UUID: UUID = UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed")
        
        /**
         * 获取设备唯一标识符
         * 优先使用 Widevine ID；失败后使用 ANDROID_ID + MODEL + BOARD；全部失败时生成并持久化随机 UUID。
         */
        @JvmStatic
        fun getDeviceId(context: Context): String {
            return resolveWidevineDeviceId()
                ?: resolveAndroidBuildDeviceId(context)
                ?: resolvePersistentRandomDeviceId(context)
        }

        @JvmStatic
        fun getDeviceIdCandidates(context: Context): List<String> {
            return listOfNotNull(
                getDeviceId(context),
                getLegacyAndroidDeviceId(context)
            ).distinct()
        }
        
        /**
         * 旧版本仅使用 Android ID 的 SHA-256。保留为候选值，避免已有激活绑定无法迁移。
         */
        private fun getLegacyAndroidDeviceId(context: Context): String? {
            val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?.takeIf { it.isNotBlank() && it != INVALID_ANDROID_ID }
                ?: return null
            return sha256Hex(androidId)
        }

        private fun resolveWidevineDeviceId(): String? {
            val drm = runCatching { MediaDrm(WIDEVINE_UUID) }.getOrNull() ?: return null
            return try {
                val deviceId = drm.getPropertyByteArray(MediaDrm.PROPERTY_DEVICE_UNIQUE_ID)
                if (deviceId.isEmpty()) null else sha256Hex(deviceId)
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { closeMediaDrm(drm) }
            }
        }

        private fun closeMediaDrm(drm: MediaDrm) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                drm.close()
            } else {
                @Suppress("DEPRECATION")
                drm.release()
            }
        }

        private fun resolveAndroidBuildDeviceId(context: Context): String? {
            val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?.takeIf { it.isNotBlank() && it != INVALID_ANDROID_ID }
                ?: return null
            val model = Build.MODEL.orEmpty()
            val board = Build.BOARD.orEmpty()
            val source = listOf(androidId, model, board).joinToString("|")
            return sha256Hex(source)
        }

        private fun resolvePersistentRandomDeviceId(context: Context): String {
            readPublicRandomDeviceId()?.let { return it }
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getString(KEY_RANDOM_DEVICE_ID, null)
                ?.takeIf { it.isNotBlank() }
                ?.let { return it }

            val generated = UUID.randomUUID().toString()
            writePublicRandomDeviceId(generated)
            prefs.edit().putString(KEY_RANDOM_DEVICE_ID, generated).commit()
            return generated
        }

        @Suppress("DEPRECATION")
        private fun readPublicRandomDeviceId(): String? {
            return runCatching {
                val file = File(File(Environment.getExternalStorageDirectory(), PUBLIC_DEVICE_ID_DIR), PUBLIC_DEVICE_ID_FILE)
                file.takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        @Suppress("DEPRECATION")
        private fun writePublicRandomDeviceId(deviceId: String) {
            runCatching {
                val dir = File(Environment.getExternalStorageDirectory(), PUBLIC_DEVICE_ID_DIR)
                if (!dir.exists()) {
                    dir.mkdirs()
                }
                File(dir, PUBLIC_DEVICE_ID_FILE).writeText(deviceId)
            }
        }

        private fun sha256Hex(value: String): String = sha256Hex(value.toByteArray(Charsets.UTF_8))

        private fun sha256Hex(value: ByteArray): String {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(value)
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
            val deviceIdCandidates = getDeviceIdCandidates(context)
            
            if (!isActivated || deviceId !in deviceIdCandidates) {
                return false
            }
            if (deviceId != currentDeviceId) {
                prefs.edit().putString(KEY_DEVICE_ID, currentDeviceId).commit()
                makePrefsReadable(context)
            }
            return true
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
        fun syncActivationToHookConfig(
            context: Context,
            activated: Boolean = isActivated(context) && !NetworkAccessGuard.isAppNetworkBlocked(context)
        ) {
            try {
                val prefs = ActionConfig.prefs(context)
                val now = System.currentTimeMillis()
                val version = maxOf(now, prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, 0L) + 1L)
                val editor = prefs.edit()
                    .putBoolean(ActionConfig.KEY_MODULE_ACTIVATED, activated)
                    .putLong(ActionConfig.KEY_CONFIG_VERSION, version)
                editor.commit()
                ActionConfig.makePrefsReadable(context)
            } catch (e: Exception) {
                // Hook 侧还有其它兜底路径，忽略同步失败
            }
        }
    }
}
