package com.kevcore.wetyper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: WebDavBackupPolicyTest.kt
class WebDavBackupPolicyTest {
    @Test fun sanitizeExcludesActivationCredentialsAndWebDavSecrets() {
        val raw = """{
          "schema":1,"app":"WeTyper",
          "swipe_actions":{"theme":"blue","activation_code":"ABC","device_id":"D","webdav_password":"P"},
          "nested":{"license":"L","safe":true}
        }"""
        val sanitized = WebDavBackupPolicy.sanitize(raw)
        assertTrue(sanitized.contains("theme"))
        assertTrue(sanitized.contains("safe"))
        assertFalse(sanitized.contains("ABC"))
        assertFalse(sanitized.contains("device_id"))
        assertFalse(sanitized.contains("webdav_password"))
        assertFalse(sanitized.contains("license"))
    }
    @Test fun validationRejectsForeignAndDamagedBackups() {
        assertEquals(null, WebDavBackupPolicy.validate("""{"schema":1,"app":"WeTyper"}"""))
        assertEquals("不是 WeTyper 备份", WebDavBackupPolicy.validate("""{"schema":1,"app":"Other"}"""))
        assertEquals("备份 JSON 损坏", WebDavBackupPolicy.validate("not-json"))
    }
    @Test fun mockClientProvidesNoNetworkBackupRoundTrip() = kotlinx.coroutines.runBlocking {
        val client = MockWebDavClient(acceptedPassword = "secret")
        val config = WebDavConfig("https://dav.example.com/", "kevin", "WeTyper/test.json").normalized()
        assertEquals("https://dav.example.com", config.address)
        assertEquals("/WeTyper/test.json", config.remotePath)
        assertTrue(client.test(config, "secret".toCharArray()).success)
        assertTrue(client.upload(config, "secret".toCharArray(), "payload".toByteArray()).success)
        assertEquals("payload", client.download(config, "secret".toCharArray()).body!!.toString(Charsets.UTF_8))
        assertFalse(client.test(config, "wrong".toCharArray()).success)
    }
    @Test fun urlAndPathNormalizationSupportCommonDavLayouts() {
        val nutstore = WebDavConfig(" https://dav.jianguoyun.com/dav/ ", " user ", "WeTyper/../WeTyper/备份.json").normalized()
        assertEquals("https://dav.jianguoyun.com/dav", nutstore.address)
        assertEquals("/WeTyper/备份.json", nutstore.remotePath)
        assertEquals("https://dav.jianguoyun.com/dav/WeTyper/%E5%A4%87%E4%BB%BD.json", webDavRemoteUrl(nutstore))
        assertEquals("/WeTyper/backup.json", normalizeWebDavPath(""))
        assertEquals("地址必须以 http:// 或 https:// 开头", WebDavConfig("dav.example.com", "", "a.json").validate())
    }
    @Test fun policyReportsRestoreCategoriesWithoutSecrets() {
        val raw = """{"schema":1,"app":"WeTyper","swipe_actions":{},"wetype_settings":{},"resources":{},"webdav_password":"x"}"""
        val safe = WebDavBackupPolicy.sanitize(raw)
        assertTrue(WebDavBackupPolicy.categories(safe).contains("快捷与模块"))
        assertTrue(WebDavBackupPolicy.summary(safe).contains("键盘外观"))
        assertFalse(safe.contains("webdav_password"))
    }
}

// Source: WebDavSettingsUiContractTest.kt
class WebDavSettingsUiContractTest {
    private val settings = java.io.File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val webdav = java.io.File("src/main/java/com/kevcore/wetyper/WebDavBackup.kt").readText()
    @Test fun aboutHasOperationCardAndDedicatedMaterialDialog() {
        assertTrue(settings.contains("WebDavBackupCard("))
        assertTrue(settings.contains("WebDAV 备份与恢复"))
        assertTrue(settings.contains("立即备份"))
        assertTrue(settings.contains("恢复备份"))
        assertTrue(settings.contains("private fun WebDavSettingsDialog("))
        assertTrue(settings.contains("AlertDialog("))
        assertTrue(settings.contains("private fun continuousShape(): Shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)"))
        assertTrue(settings.contains("val fieldShape = continuousShape()"))
    }
    @Test fun requiredFieldsAndConnectionConfigurationActionsExist() {
        listOf("WebDAV 地址", "用户名", "密码", "远端路径", "测试连接", "保存配置").forEach {
            assertTrue("missing WebDAV configuration label $it", settings.contains("\"$it\""))
        }
        val dialog = settings.substringAfter("private fun WebDavSettingsDialog(")
            .substringBefore("private fun exportConfigToJson")
        assertFalse(dialog.contains("M3Text(\"备份\""))
        assertFalse(dialog.contains("M3Text(\"恢复\""))
        assertTrue(settings.contains("PasswordVisualTransformation()"))
        assertTrue(settings.contains("VisualTransformation.None"))
        assertTrue(settings.contains("passwordVisible = !passwordVisible"))
    }
    @Test fun restoreRequiresValidationConfirmationAndRollback() {
        assertTrue(settings.contains("pendingRestore = WebDavBackupPolicy.sanitize(raw)"))
        assertFalse(settings.contains("确认恢复设置"))
        assertTrue(settings.contains("确认恢复 WebDAV 备份"))
        assertTrue(settings.contains("WebDavBackupPolicy.summary(raw)"))
        assertTrue(settings.contains("webdav_restore_rollback.json"))
        assertTrue(settings.contains("restoreConfigBackupTransactional"))
        assertTrue(settings.contains("已自动回滚"))
    }
    @Test fun networkBoundaryUsesIoTimeoutsAndReadableErrorsWithoutDefaultExternalCalls() {
        assertTrue(webdav.contains("class StandardWebDavClient"))
        assertFalse(webdav.contains("class MockWebDavClient"))
        assertTrue(webdav.contains("withContext(Dispatchers.IO)"))
        assertTrue(webdav.contains("connectTimeoutMs"))
        assertTrue(webdav.contains("readTimeoutMs"))
        assertTrue(webdav.contains("TLS 证书验证失败"))
        assertTrue(webdav.contains("认证失败"))
        assertTrue(webdav.contains("远程路径不存在"))
        assertTrue(webdav.contains("路径冲突"))
        assertTrue(webdav.contains("配额不足"))
        assertTrue(webdav.contains("\"PROPFIND\""))
        assertTrue(webdav.contains("\"MOVE\""))
        assertTrue(webdav.contains("\"PUT\""))
        assertTrue(webdav.contains("@Volatile var factory: () -> WebDavClient = { StandardWebDavClient() }"))
        assertFalse(settings.contains("MockWebDavClient()"))
    }
    @Test fun secretStorageAndExportExclusionRemainExplicit() {
        assertTrue(webdav.contains("AndroidKeyStore"))
        assertTrue(webdav.contains("AES/GCM/NoPadding"))
        assertTrue(webdav.contains("noBackupFilesDir"))
        assertTrue(webdav.contains("password.fill('\\u0000')"))
        assertTrue(webdav.contains("webdav|password|secret|token"))
    }
}
