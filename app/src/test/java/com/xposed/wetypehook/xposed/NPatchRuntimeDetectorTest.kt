package com.xposed.wetypehook.xposed

import java.io.File
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NPatchRuntimeDetectorTest {
    @Test
    fun parsesLocalModeAndNpatchVersions() {
        val info = NPatchRuntimeDetector.parseManifestMetadata(
            encode(
                """
                {
                  "useManager": true,
                  "managerPackageName": "top.example.npatch",
                  "newPackage": "com.tencent.wetype",
                  "lspConfig": {
                    "API_CODE": 102,
                    "VERSION_CODE": 820,
                    "VERSION_NAME": "2.4.1",
                    "CORE_VERSION_CODE": 19,
                    "CORE_VERSION_NAME": "core-19"
                  }
                }
                """.trimIndent()
            )
        )

        assertNotNull(info)
        assertEquals("本地模式", info?.mode)
        assertEquals("top.example.npatch", info?.managerPackageName)
        assertEquals("com.tencent.wetype", info?.targetPackageName)
        assertEquals("2.4.1", info?.versionName)
        assertEquals(820L, info?.versionCode)
        assertEquals(102, info?.apiCode)
        assertEquals("core-19", info?.coreVersionName)
        assertEquals(19L, info?.coreVersionCode)
    }

    @Test
    fun integratedModeUsesNpatchManagerDefaultOnlyForLocalMode() {
        val integrated = NPatchRuntimeDetector.parseConfigJson(
            """
            {
              "useManager": false,
              "managerPackageName": "ignored",
              "newPackage": "com.tencent.wetype",
              "lspConfig": {
                "API_CODE": 102,
                "VERSION_CODE": 821,
                "VERSION_NAME": "2.4.2"
              }
            }
            """.trimIndent()
        )
        val local = NPatchRuntimeDetector.parseConfigJson(
            """{"useManager":true,"lspConfig":{"VERSION_NAME":"2.4.2"}}"""
        )

        assertEquals("集成模式", integrated?.mode)
        assertNull(integrated?.managerPackageName)
        assertEquals("本地模式", local?.mode)
        assertEquals("top.nkbe.npatch", local?.managerPackageName)
    }

    @Test
    fun detectsEmbeddedModuleAsset() {
        val apk = File.createTempFile("npatch-detector-", ".apk")
        try {
            ZipOutputStream(apk.outputStream()).use { zip ->
                zip.putNextEntry(
                    ZipEntry("assets/npatch/modules/com.kevcore.wetyper.apk")
                )
                zip.write(byteArrayOf(1, 2, 3))
                zip.closeEntry()
            }

            assertTrue(NPatchRuntimeDetector.hasEmbeddedModule(apk.absolutePath))
            assertFalse(
                NPatchRuntimeDetector.hasEmbeddedModule(
                    apk.absolutePath,
                    "com.example.other"
                )
            )
        } finally {
            apk.delete()
        }
    }

    @Test
    fun integratedConfigCanBeEnrichedWithEmbeddedModuleState() {
        val apk = File.createTempFile("npatch-config-", ".apk")
        try {
            ZipOutputStream(apk.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("assets/npatch/modules/com.kevcore.wetyper.apk"))
                zip.write(byteArrayOf(0))
                zip.closeEntry()
            }
            val config = NPatchRuntimeDetector.parseConfigJson(
                """{"useManager":false,"lspConfig":{"VERSION_NAME":"2.4.0"}}"""
            )!!

            val enriched = NPatchRuntimeDetector.withEmbeddedModuleFallback(
                info = config,
                apkPath = apk.absolutePath
            )

            assertEquals("集成模式", enriched.mode)
            assertTrue(enriched.embeddedModule)
        } finally {
            apk.delete()
        }
    }

    @Test
    fun malformedMetadataIsIgnored() {
        assertNull(NPatchRuntimeDetector.parseManifestMetadata("not-base64"))
        assertNull(NPatchRuntimeDetector.parseConfigJson("{broken"))
    }

    @Test
    fun frameworkInfoKeepsRuntimePropertiesAndNpatchCoreVersion() {
        val fallback = HookFrameworkInfo(
            name = "Vector",
            version = "0.0",
            versionCode = 1L,
            apiVersion = 102,
            properties = 42L
        )
        val info = NPatchRuntimeDetector.parseConfigJson(
            """
            {
              "useManager": false,
              "lspConfig": {
                "API_CODE": 102,
                "VERSION_CODE": 820,
                "VERSION_NAME": "2.4.1",
                "CORE_VERSION_CODE": 19,
                "CORE_VERSION_NAME": "core-19"
              }
            }
            """.trimIndent()
        )!!

        val resolved = info.asFrameworkInfo(fallback)

        assertEquals("NPatch", resolved.name)
        assertEquals("2.4.1", resolved.version)
        assertEquals(820L, resolved.versionCode)
        assertEquals(102, resolved.apiVersion)
        assertEquals(42L, resolved.properties)
        assertEquals("集成模式", resolved.injectionMode)
        assertEquals("core-19", resolved.coreVersion)
        assertEquals(19L, resolved.coreVersionCode)
    }

    private fun encode(value: String): String =
        Base64.getEncoder().encodeToString(value.toByteArray())
}
