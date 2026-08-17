package com.kevcore.wetyper

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object BackendApiClient {
    private const val BASE_URL = "https://wetyper.kevcore.cn"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val QUICK_CONNECT_TIMEOUT_MS = 1_500
    private const val QUICK_READ_TIMEOUT_MS = 2_000

    fun getJson(path: String): JSONObject {
        return request("GET", path)
    }

    fun postJson(path: String, body: JSONObject): JSONObject {
        return request("POST", path, body)
    }

    fun postJsonQuick(path: String, body: JSONObject): JSONObject {
        return request(
            method = "POST",
            path = path,
            body = body,
            connectTimeoutMs = QUICK_CONNECT_TIMEOUT_MS,
            readTimeoutMs = QUICK_READ_TIMEOUT_MS
        )
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        connectTimeoutMs: Int = CONNECT_TIMEOUT_MS,
        readTimeoutMs: Int = READ_TIMEOUT_MS
    ): JSONObject {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("X-WeTyper-Client", "android")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        return try {
            if (body != null) {
                connection.outputStream.use { output ->
                    output.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }

            val statusCode = connection.responseCode
            val responseText = readResponseText(connection, statusCode)
            val json = if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
            if (statusCode !in 200..299) {
                throw ApiException(
                    statusCode = statusCode,
                    apiCode = json.optString("code", "http_error"),
                    apiMessage = json.optString("message", "HTTP $statusCode")
                )
            }
            json
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            throw IOException("无法连接服务：${e.message}", e)
        } finally {
            connection.disconnect()
        }
    }

    private fun readResponseText(connection: HttpURLConnection, statusCode: Int): String {
        val stream = if (statusCode in 200..299) {
            runCatching { connection.inputStream }.getOrNull()
        } else {
            connection.errorStream ?: runCatching { connection.inputStream }.getOrNull()
        }
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    class ApiException(
        val statusCode: Int,
        val apiCode: String,
        val apiMessage: String
    ) : IOException(apiMessage)
}
