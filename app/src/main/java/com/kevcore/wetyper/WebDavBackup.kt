package com.kevcore.wetyper

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.security.KeyStore
import javax.net.ssl.SSLHandshakeException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Non-secret WebDAV settings. Passwords are deliberately never stored in SharedPreferences. */
data class WebDavConfig(
    val address: String = "",
    val username: String = "",
    val remotePath: String = "/WeTyper/backup.json"
) {
    fun normalized(): WebDavConfig = copy(
        address = address.trim().trimEnd('/'),
        username = username.trim(),
        remotePath = normalizeWebDavPath(remotePath)
    )

    fun validate(): String? = when {
        address.isBlank() -> "请输入 WebDAV 地址"
        !address.startsWith("https://", true) && !address.startsWith("http://", true) -> "地址必须以 http:// 或 https:// 开头"
        runCatching { URI(address) }.getOrNull()?.host.isNullOrBlank() -> "WebDAV 地址格式无效"
        remotePath.isBlank() -> "请输入远端路径"
        else -> null
    }
}

fun normalizeWebDavPath(raw: String): String {
    val segments = raw.trim().replace('\\', '/').split('/').filter { it.isNotBlank() && it != "." }
    val safe = segments.fold(mutableListOf<String>()) { result, part ->
        if (part == "..") { if (result.isNotEmpty()) result.removeAt(result.lastIndex) } else result += part
        result
    }
    return "/" + safe.ifEmpty { listOf("WeTyper", "backup.json") }.joinToString("/")
}

fun webDavRemoteUrl(config: WebDavConfig, path: String = config.remotePath): String {
    val safe = normalizeWebDavPath(path).split('/').filter(String::isNotBlank)
        .joinToString("/") { java.net.URLEncoder.encode(it, Charsets.UTF_8.name()).replace("+", "%20") }
    return config.normalized().address + "/" + safe
}

data class WebDavResult(val success: Boolean, val message: String, val body: ByteArray? = null)

/** Injectable boundary. Production uses the standard client; tests may replace the factory. */
interface WebDavClient {
    suspend fun test(config: WebDavConfig, password: CharArray): WebDavResult
    suspend fun upload(config: WebDavConfig, password: CharArray, body: ByteArray): WebDavResult
    suspend fun download(config: WebDavConfig, password: CharArray): WebDavResult
}

class MockWebDavClient(
    private var remoteBody: ByteArray? = null,
    private val acceptedPassword: String? = null
) : WebDavClient {
    private fun accepted(password: CharArray): Boolean = acceptedPassword == null || acceptedPassword == password.concatToString()
    override suspend fun test(config: WebDavConfig, password: CharArray): WebDavResult =
        if (config.validate() != null) WebDavResult(false, config.validate()!!)
        else if (!accepted(password)) WebDavResult(false, "凭据无效")
        else WebDavResult(true, "Mock 连接测试通过（未发送真实请求）")

    override suspend fun upload(config: WebDavConfig, password: CharArray, body: ByteArray): WebDavResult =
        if (!accepted(password)) WebDavResult(false, "凭据无效") else {
            remoteBody = body.copyOf(); WebDavResult(true, "Mock 备份完成（未发送真实请求）")
        }

    override suspend fun download(config: WebDavConfig, password: CharArray): WebDavResult =
        if (!accepted(password)) WebDavResult(false, "凭据无效")
        else remoteBody?.copyOf()?.let { WebDavResult(true, "Mock 下载完成", it) }
            ?: WebDavResult(false, "Mock 远端暂无备份")
}

/** Standard-library WebDAV implementation used by the settings UI. */
class StandardWebDavClient(
    private val connectTimeoutMs: Int = 12_000,
    private val readTimeoutMs: Int = 20_000
) : WebDavClient {
    override suspend fun test(config: WebDavConfig, password: CharArray): WebDavResult = request(
        config, password, config.address, "PROPFIND", headers = mapOf("Depth" to "0")
    ) { code, _ -> if (code in 200..299 || code == 207) WebDavResult(true, "WebDAV 连接与认证成功") else httpError(code) }

    override suspend fun upload(config: WebDavConfig, password: CharArray, body: ByteArray): WebDavResult {
        val target = webDavRemoteUrl(config)
        val temporary = "$target.wetyper-uploading"
        val put = request(config, password, temporary, "PUT", body) { code, _ ->
            if (code in 200..299) WebDavResult(true, "临时备份已上传") else httpError(code)
        }
        if (!put.success) return put
        val move = request(config, password, temporary, "MOVE", headers = mapOf("Destination" to target, "Overwrite" to "T")) { code, _ ->
            if (code in 200..299) WebDavResult(true, "WebDAV 备份完成") else httpError(code)
        }
        if (move.success) return move
        return request(config, password, target, "PUT", body) { code, _ ->
            if (code in 200..299) WebDavResult(true, "WebDAV 备份完成（安全 PUT）") else httpError(code)
        }
    }

    override suspend fun download(config: WebDavConfig, password: CharArray): WebDavResult =
        request(config, password, webDavRemoteUrl(config), "GET") { code, bytes ->
            if (code in 200..299) WebDavResult(true, "备份下载完成", bytes) else httpError(code)
        }

    private suspend fun request(
        config: WebDavConfig,
        password: CharArray,
        url: String,
        method: String,
        body: ByteArray? = null,
        headers: Map<String, String> = emptyMap(),
        result: (Int, ByteArray) -> WebDavResult
    ): WebDavResult = withContext(Dispatchers.IO) {
        val validation = config.normalized().validate()
        if (validation != null) return@withContext WebDavResult(false, validation)
        var connection: HttpURLConnection? = null
        try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.requestMethod = method
            connection.connectTimeout = connectTimeoutMs
            connection.readTimeout = readTimeoutMs
            connection.instanceFollowRedirects = false
            val credentials = "${config.username}:${password.concatToString()}".toByteArray(Charsets.UTF_8)
            try { connection.setRequestProperty("Authorization", "Basic " + Base64.encodeToString(credentials, Base64.NO_WRAP)) }
            finally { credentials.fill(0) }
            headers.forEach(connection::setRequestProperty)
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body) }
            }
            val code = connection.responseCode
            val bytes = (if (code in 200..299) connection.inputStream else connection.errorStream)?.use { it.readBytes() } ?: ByteArray(0)
            result(code, bytes)
        } catch (_: SocketTimeoutException) {
            WebDavResult(false, "连接超时，请检查网络或服务器地址")
        } catch (_: SSLHandshakeException) {
            WebDavResult(false, "TLS 证书验证失败，请检查服务器证书")
        } catch (error: java.net.UnknownHostException) {
            WebDavResult(false, "无法解析 WebDAV 服务器地址")
        } catch (error: Throwable) {
            WebDavResult(false, error.message?.take(120) ?: "WebDAV 请求失败")
        } finally {
            connection?.disconnect()
        }
    }

    private fun httpError(code: Int): WebDavResult = WebDavResult(false, when (code) {
        401, 403 -> "认证失败，请检查用户名和应用密码"
        404 -> "远程路径不存在"
        409 -> "远程目录不存在或路径冲突"
        413, 507 -> "服务器空间或配额不足"
        423 -> "远程文件已被锁定"
        in 500..599 -> "WebDAV 服务器暂时不可用（$code）"
        else -> "WebDAV 请求失败（HTTP $code）"
    })
}

object WebDavClientProvider {
    @Volatile var factory: () -> WebDavClient = { StandardWebDavClient() }
}

class WebDavConfigStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("webdav_config", Context.MODE_PRIVATE)
    private val secretStore = WebDavKeystoreSecretStore(context)

    fun load(): WebDavConfig = WebDavConfig(
        prefs.getString("address", "").orEmpty(),
        prefs.getString("username", "").orEmpty(),
        prefs.getString("remote_path", "/WeTyper/backup.json").orEmpty()
    )

    fun save(config: WebDavConfig, password: CharArray) {
        val safe = config.normalized()
        prefs.edit().putString("address", safe.address).putString("username", safe.username)
            .putString("remote_path", safe.remotePath).apply()
        secretStore.save(password)
    }

    fun loadPassword(): CharArray = secretStore.load()
}

/** AES/GCM key lives in Android Keystore; ciphertext lives in noBackupFilesDir, never prefs/export/logs. */
class WebDavKeystoreSecretStore(private val context: Context) {
    private val alias = "wetyper.webdav.password.v1"
    private val file get() = File(context.noBackupFilesDir, "webdav_secret_v1.bin")

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build())
            generateKey()
        }
    }

    fun save(password: CharArray) {
        if (password.isEmpty()) { file.delete(); return }
        val bytes = password.concatToString().toByteArray(Charsets.UTF_8)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
            val payload = JSONObject().put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .put("ciphertext", Base64.encodeToString(cipher.doFinal(bytes), Base64.NO_WRAP)).toString()
            file.parentFile?.mkdirs(); file.writeText(payload, Charsets.UTF_8)
        } finally {
            bytes.fill(0); password.fill('\u0000')
        }
    }

    fun load(): CharArray = runCatching {
        if (!file.isFile) return@runCatching CharArray(0)
        val payload = JSONObject(file.readText(Charsets.UTF_8))
        val iv = Base64.decode(payload.getString("iv"), Base64.NO_WRAP)
        val encrypted = Base64.decode(payload.getString("ciphertext"), Base64.NO_WRAP)
        val clear = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        }.doFinal(encrypted)
        try { clear.toString(Charsets.UTF_8).toCharArray() } finally { clear.fill(0) }
    }.getOrDefault(CharArray(0))
}

/** Defense in depth for both local export and WebDAV restore. */
object WebDavBackupPolicy {
    private val forbidden = Regex("activation|license|device[_-]?id|verified|verification|security|webdav|password|secret|token", RegexOption.IGNORE_CASE)

    fun sanitize(raw: String): String {
        val root = JSONObject(raw)
        sanitizeObject(root)
        root.put("schema", root.optInt("schema", 1))
        root.put("app", "WeTyper")
        return root.toString(2)
    }

    fun validate(raw: String): String? = runCatching {
        val root = JSONObject(raw)
        when {
            root.optString("app") != "WeTyper" -> "不是 WeTyper 备份"
            root.optInt("schema", -1) !in 1..2 -> "不支持的备份版本"
            else -> null
        }
    }.getOrElse { "备份 JSON 损坏" }

    fun categories(raw: String): Set<String> = runCatching {
        val root = JSONObject(raw)
        buildSet {
            if (root.has("swipe_actions")) add("快捷与模块")
            if (root.has("personalization")) add("键盘外观")
            if (root.has("resources")) add("资源文件")
            root.keys().asSequence().filter { it.startsWith("settings_") }.forEach { add("设置页界面") }
        }
    }.getOrDefault(emptySet())

    fun summary(raw: String): String = categories(raw).sorted().joinToString("、").ifBlank { "基础配置" }

    private fun sanitizeObject(value: JSONObject) {
        val keys = value.keys().asSequence().toList()
        keys.forEach { key ->
            if (forbidden.containsMatchIn(key)) value.remove(key) else when (val child = value.opt(key)) {
                is JSONObject -> sanitizeObject(child)
                is JSONArray -> sanitizeArray(child)
            }
        }
    }

    private fun sanitizeArray(value: JSONArray) {
        for (i in 0 until value.length()) when (val child = value.opt(i)) {
            is JSONObject -> sanitizeObject(child)
            is JSONArray -> sanitizeArray(child)
        }
    }
}
