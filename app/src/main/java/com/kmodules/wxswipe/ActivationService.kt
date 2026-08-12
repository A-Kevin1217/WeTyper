package com.kevcore.wetyper

import android.content.Context
import android.media.MediaDrm
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
        private const val KEY_DEVICE_ID_CANDIDATES = "device_id_candidates"
        private const val KEY_ACTIVATION_TIME = "activation_time"
        private const val KEY_LAST_SERVER_VERIFIED_TIME = "last_server_verified_time"
        private const val KEY_LAST_SERVER_VERIFIED_ELAPSED = "last_server_verified_elapsed"
        private const val KEY_LAST_SERVER_VERIFIED_BOOT_COUNT = "last_server_verified_boot_count"
        private const val KEY_RANDOM_DEVICE_ID = "random_device_id"
        private const val KEY_EMBEDDED_HOST_ACTIVATED = "embedded_host_activated"
        private const val KEY_EMBEDDED_HOST_ACTIVATION_TIME = "embedded_host_activation_time"
        private const val EMBEDDED_HOST_ACTIVATION_TTL_MS = 15L * 60L * 1000L
        private const val MAX_UNVERIFIED_OFFLINE_MS = 30L * 24L * 60L * 60L * 1000L
        private const val INVALID_ANDROID_ID = "9774d56d682e549c"
        private const val PUBLIC_DEVICE_ID_DIR = ".wetyper"
        private const val PUBLIC_DEVICE_ID_FILE = "device_id"
        private val WIDEVINE_UUID: UUID = UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed")
        
        @Volatile
        private var embeddedPrefs: android.content.SharedPreferences? = null

        @JvmStatic
        fun bindEmbeddedPreferences(preferences: android.content.SharedPreferences?) {
            embeddedPrefs = preferences
        }

        private fun preferences(context: Context): android.content.SharedPreferences =
            embeddedPrefs ?: ActionConfig.namedPrefs(context, PREFS_NAME)

        /**
         * 获取设备唯一标识符
         * 优先使用 Widevine ID；失败后使用 ANDROID_ID + MODEL + BOARD；全部失败时生成并持久化随机 UUID。
         */
        @JvmStatic
        fun getDeviceId(context: Context): String {
            val prefs = preferences(context)
            prefs.getString(KEY_DEVICE_ID, null)
                ?.takeIf { it.isNotBlank() }
                ?.let { return it }
            readPublicRandomDeviceId()?.let { return it }
            return resolveWidevineDeviceId()
                ?: resolveAndroidBuildDeviceId(context)
                ?: resolvePersistentRandomDeviceId(context)
        }

        @JvmStatic
        fun getDeviceIdCandidates(context: Context): List<String> {
            val stableCandidates = getStableDeviceIdCandidates(context)
            return (listOf(getDeviceId(context)) + stableCandidates)
                .map(String::trim)
                .filter(String::isNotBlank)
                .distinct()
        }

        /**
         * Stable candidates that can be reproduced without minting a fresh
         * fallback UUID. Embedded NPatch restore uses this list so a backend
         * lookup is attempted with the exact IDs the standalone module could
         * have bound previously.
         */
        @JvmStatic
        fun getStableDeviceIdCandidates(context: Context): List<String> {
            val prefs = preferences(context)
            val storedCandidates = prefs.getStringSet(KEY_DEVICE_ID_CANDIDATES, emptySet())
                .orEmpty()
                .mapNotNull { it?.trim()?.takeIf(String::isNotBlank) }
            return (listOfNotNull(
                prefs.getString(KEY_DEVICE_ID, null)?.takeIf { it.isNotBlank() },
                readPublicRandomDeviceId(),
                resolveWidevineDeviceId(),
                resolveAndroidBuildDeviceId(context),
                getLegacyAndroidDeviceId(context),
                prefs.getString(KEY_RANDOM_DEVICE_ID, null)?.takeIf { it.isNotBlank() }
            ) + storedCandidates)
                .map(String::trim)
                .filter(String::isNotBlank)
                .distinct()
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
            val prefs = preferences(context)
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
        
        fun hasValidatedNetwork(context: Context): Boolean {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = manager.activeNetwork ?: return false
            val capabilities = manager.getNetworkCapabilities(network) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        @JvmStatic
        fun recordServerVerification(context: Context) {
            val verifiedTime = System.currentTimeMillis()
            val verifiedElapsed = android.os.SystemClock.elapsedRealtime()
            val bootCount = runCatching {
                Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
            }.getOrDefault(0)
            val prefs = preferences(context)
            val saved = runCatching {
                prefs.edit()
                    .putLong(KEY_LAST_SERVER_VERIFIED_TIME, verifiedTime)
                    .putLong(KEY_LAST_SERVER_VERIFIED_ELAPSED, verifiedElapsed)
                    .putInt(KEY_LAST_SERVER_VERIFIED_BOOT_COUNT, bootCount)
                    .commit()
            }.getOrDefault(false)
            if (!saved) {
                // Modern remote preferences exposed to the hook process can be read-only.
                // Verification success must never crash the IME; migration/settings paths
                // persist these timestamps in their writable preference owner.
                android.util.Log.w("WeTyperActivation", "Skip verification timestamp write: preferences are read-only")
            }
        }

        @JvmStatic
        fun isLongOfflineExpired(context: Context): Boolean {
            val prefs = preferences(context)
            val verifiedWall = prefs.getLong(
                KEY_LAST_SERVER_VERIFIED_TIME,
                prefs.getLong(KEY_ACTIVATION_TIME, 0L)
            )
            if (verifiedWall <= 0L) return true
            val nowWall = System.currentTimeMillis()
            if (nowWall < verifiedWall - 120_000L) return true
            val currentBoot = runCatching {
                Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
            }.getOrDefault(0)
            val savedBoot = prefs.getInt(KEY_LAST_SERVER_VERIFIED_BOOT_COUNT, currentBoot)
            val elapsed = if (savedBoot == currentBoot) {
                val verifiedElapsed = prefs.getLong(KEY_LAST_SERVER_VERIFIED_ELAPSED, 0L)
                val nowElapsed = android.os.SystemClock.elapsedRealtime()
                if (verifiedElapsed > 0L && nowElapsed >= verifiedElapsed) nowElapsed - verifiedElapsed
                else nowWall - verifiedWall
            } else {
                nowWall - verifiedWall
            }
            return elapsed < 0L || elapsed > MAX_UNVERIFIED_OFFLINE_MS
        }

        /**
         * 检查是否已激活
         */
        @JvmStatic
        fun isActivated(context: Context): Boolean {
            val prefs = preferences(context)
            if (prefs.getBoolean(KEY_ACTIVATED, false)) return true
            return isEmbeddedHostActivationActive(context)
        }

        @JvmStatic
        fun isEmbeddedHostActivationActive(context: Context): Boolean {
            val prefs = preferences(context)
            val mirroredAt = prefs.getLong(KEY_EMBEDDED_HOST_ACTIVATION_TIME, 0L)
            val fresh = mirroredAt > 0L &&
                System.currentTimeMillis() - mirroredAt <= EMBEDDED_HOST_ACTIVATION_TTL_MS
            return prefs.getBoolean(KEY_EMBEDDED_HOST_ACTIVATED, false) && fresh
        }
        
        /**
         * 获取激活码
         */
        @JvmStatic
        fun getLicenseKey(context: Context): String? {
            val prefs = preferences(context)
            return prefs.getString(KEY_LICENSE_KEY, null)
        }
        
        /**
         * 获取激活时间
         */
        @JvmStatic
        fun getActivationTime(context: Context): Long {
            val prefs = preferences(context)
            return prefs.getLong(KEY_ACTIVATION_TIME, 0)
        }

        @JvmStatic
        fun getLastVerifiedTime(context: Context): Long {
            return preferences(context).getLong(KEY_LAST_SERVER_VERIFIED_TIME, 0L)
        }

        @JvmStatic
        fun getLastVerifiedElapsed(context: Context): Long {
            return preferences(context).getLong(KEY_LAST_SERVER_VERIFIED_ELAPSED, 0L)
        }

        @JvmStatic
        fun getLastVerifiedBootCount(context: Context): Int {
            return preferences(context).getInt(KEY_LAST_SERVER_VERIFIED_BOOT_COUNT, 0)
        }

        /**
         * Save activation from bridge migration — includes all timestamp fields
         * so verification state carries over from the installed module.
         */
        @JvmStatic
        fun saveActivationFromBridge(
            context: Context,
            licenseKey: String,
            deviceId: String,
            activationTime: Long,
            verifiedTime: Long,
            verifiedElapsed: Long,
            verifiedBootCount: Int = runCatching {
                Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
            }.getOrDefault(0),
            deviceIdCandidates: List<String> = emptyList()
        ) {
            val prefs = preferences(context)
            val now = System.currentTimeMillis()
            val mergedCandidates = (listOf(deviceId) + deviceIdCandidates + getStableDeviceIdCandidates(context))
                .map(String::trim)
                .filter(String::isNotBlank)
                .distinct()
            val storedDeviceId = deviceId.trim().takeIf { it.isNotBlank() }
                ?: mergedCandidates.firstOrNull()
                ?: getDeviceId(context)
            prefs.edit().apply {
                putBoolean(KEY_ACTIVATED, true)
                putString(KEY_LICENSE_KEY, licenseKey)
                putString(KEY_DEVICE_ID, storedDeviceId)
                putStringSet(KEY_DEVICE_ID_CANDIDATES, (listOf(storedDeviceId) + mergedCandidates).toSet())
                putLong(KEY_ACTIVATION_TIME, activationTime.takeIf { it > 0L } ?: now)
                putLong(KEY_LAST_SERVER_VERIFIED_TIME, verifiedTime.takeIf { it > 0L }
                    ?: activationTime.takeIf { it > 0L } ?: now)
                putLong(KEY_LAST_SERVER_VERIFIED_ELAPSED, verifiedElapsed.takeIf { it > 0L }
                    ?: android.os.SystemClock.elapsedRealtime())
                putInt(KEY_LAST_SERVER_VERIFIED_BOOT_COUNT, verifiedBootCount)
            }.commit()
            storedDeviceId.takeIf { it.isNotBlank() }?.let(::writePublicRandomDeviceId)
            makePrefsReadable(context)
            syncActivationToHookConfig(context, true)
            setSystemProperty(context, true)
        }

        @JvmStatic
        fun saveActivationFromBackend(
            context: Context,
            licenseKey: String,
            deviceId: String,
            deviceIdCandidates: List<String> = emptyList()
        ) {
            val now = System.currentTimeMillis()
            saveActivationFromBridge(
                context = context,
                licenseKey = licenseKey,
                deviceId = deviceId,
                activationTime = now,
                verifiedTime = now,
                verifiedElapsed = android.os.SystemClock.elapsedRealtime(),
                verifiedBootCount = runCatching {
                    Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
                }.getOrDefault(0),
                deviceIdCandidates = deviceIdCandidates
            )
        }

        /**
         * 保存激活状态
         * @param context 上下文
         * @param licenseKey 激活码
         */
        @JvmStatic
        fun saveActivation(context: Context, licenseKey: String) {
            val prefs = preferences(context)
            val deviceId = getDeviceId(context)
            
            val now = System.currentTimeMillis()
            writePublicRandomDeviceId(deviceId)
            prefs.edit().apply {
                putBoolean(KEY_ACTIVATED, true)
                putString(KEY_LICENSE_KEY, licenseKey)
                putString(KEY_DEVICE_ID, deviceId)
                putStringSet(
                    KEY_DEVICE_ID_CANDIDATES,
                    (listOf(deviceId) + getStableDeviceIdCandidates(context)).toSet()
                )
                putLong(KEY_ACTIVATION_TIME, now)
                putLong(KEY_LAST_SERVER_VERIFIED_TIME, now)
                putLong(KEY_LAST_SERVER_VERIFIED_ELAPSED, android.os.SystemClock.elapsedRealtime())
                putInt(
                    KEY_LAST_SERVER_VERIFIED_BOOT_COUNT,
                    runCatching {
                        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
                    }.getOrDefault(0)
                )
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
            val prefs = preferences(context)
            prefs.edit().clear().commit()
            makePrefsReadable(context)
            syncActivationToHookConfig(context, false)
            
            // 清除系统属性
            setSystemProperty(context, false)
        }

        @JvmStatic
        fun syncEmbeddedHostActivation(context: Context, activated: Boolean) {
            val prefs = preferences(context)
            prefs.edit()
                .putBoolean(KEY_EMBEDDED_HOST_ACTIVATED, activated)
                .putLong(KEY_EMBEDDED_HOST_ACTIVATION_TIME, if (activated) System.currentTimeMillis() else 0L)
                .commit()
            makePrefsReadable(context)
            syncActivationToHookConfig(context, activated)
        }
        
        /**
         * 验证激活状态
         * 检查本地存储的激活信息是否有效
         */
        @JvmStatic
        fun validateActivation(context: Context): Boolean {
            val prefs = preferences(context)
            val isActivated = prefs.getBoolean(KEY_ACTIVATED, false)
            if (!isActivated && isEmbeddedHostActivationActive(context)) return true
            val deviceId = prefs.getString(KEY_DEVICE_ID, null)
            val currentDeviceId = getDeviceId(context)
            val deviceIdCandidates = getDeviceIdCandidates(context)
            
            if (!isActivated || deviceId !in deviceIdCandidates) {
                return false
            }
            deviceId?.takeIf { it.isNotBlank() }?.let(::writePublicRandomDeviceId)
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
         * 让宿主进程可以通过 Direct Boot/runtime preferences 读取模块自己的激活状态。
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
                val userEnabled = prefs.getBoolean(
                    ActionConfig.KEY_MODULE_USER_ENABLED,
                    ActionConfig.DEFAULT_MODULE_USER_ENABLED
                )
                val editor = prefs.edit()
                    .putBoolean(ActionConfig.KEY_MODULE_ACTIVATED, activated && userEnabled)
                    .putLong(ActionConfig.KEY_CONFIG_VERSION, version)
                editor.commit()
                ActionConfig.makePrefsReadable(context)
            } catch (e: Exception) {
                // Hook 侧还有其它兜底路径，忽略同步失败
            }
        }
    }
}
