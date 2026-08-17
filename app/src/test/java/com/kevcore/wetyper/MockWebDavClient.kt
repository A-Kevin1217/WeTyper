package com.kevcore.wetyper

class MockWebDavClient(
    private var remoteBody: ByteArray? = null,
    private val acceptedPassword: String? = null
) : WebDavClient {
    private fun accepted(password: CharArray): Boolean =
        acceptedPassword == null || acceptedPassword == password.concatToString()

    override suspend fun test(config: WebDavConfig, password: CharArray): WebDavResult =
        when {
            config.validate() != null -> WebDavResult(false, config.validate()!!)
            !accepted(password) -> WebDavResult(false, "凭据无效")
            else -> WebDavResult(true, "Mock 连接测试通过（未发送真实请求）")
        }

    override suspend fun upload(config: WebDavConfig, password: CharArray, body: ByteArray): WebDavResult =
        if (!accepted(password)) {
            WebDavResult(false, "凭据无效")
        } else {
            remoteBody = body.copyOf()
            WebDavResult(true, "Mock 备份完成（未发送真实请求）")
        }

    override suspend fun download(config: WebDavConfig, password: CharArray): WebDavResult =
        if (!accepted(password)) {
            WebDavResult(false, "凭据无效")
        } else {
            remoteBody?.copyOf()?.let { WebDavResult(true, "Mock 下载完成", it) }
                ?: WebDavResult(false, "Mock 远端暂无备份")
        }
}
