package com.xposed.wetypehook.xposed

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LSPatchRuntimeDetectorTest {
    @Test
    fun parsesManagerModeAndFrameworkVersion() {
        val info = LSPatchRuntimeDetector.parseManifestMetadata(
            encode(
                """
                {
                  "useManager": true,
                  "managerPackageName": "org.example.lspatch",
                  "lspConfig": {
                    "API_CODE": 102,
                    "VERSION_CODE": 348,
                    "VERSION_NAME": "0.8.1",
                    "CORE_VERSION_CODE": 12,
                    "CORE_VERSION_NAME": "Vector",
                    "CORE_VERSION_HASH": "abc"
                  }
                }
                """.trimIndent()
            )
        )

        assertNotNull(info)
        assertEquals("0.8.1", info?.versionName)
        assertEquals(348L, info?.versionCode)
        assertEquals(102, info?.apiCode)
        assertEquals("管理器模式", info?.mode)
        assertEquals("org.example.lspatch", info?.managerPackageName)
        assertEquals("Vector", info?.coreVersionName)
        assertEquals(12L, info?.coreVersionCode)
    }

    @Test
    fun parsesIntegratedModeAndUsesDefaultManagerFallbackOnlyForManagerMode() {
        val integrated = LSPatchRuntimeDetector.parseConfigJson(
            """
            {
              "useManager": false,
              "managerPackageName": "ignored",
              "lspConfig": {
                "API_CODE": 102,
                "VERSION_CODE": 400,
                "VERSION_NAME": "0.9.0"
              }
            }
            """.trimIndent()
        )
        val manager = LSPatchRuntimeDetector.parseConfigJson(
            """{"useManager":true,"lspConfig":{"VERSION_NAME":"0.9.0"}}"""
        )

        assertEquals("集成模式", integrated?.mode)
        assertNull(integrated?.managerPackageName)
        assertEquals("管理器模式", manager?.mode)
        assertEquals("org.lsposed.lspatch", manager?.managerPackageName)
    }

    @Test
    fun validConfigWithoutLspConfigStillIdentifiesPatchMode() {
        val info = LSPatchRuntimeDetector.parseConfigJson("""{"useManager":false}""")

        assertNotNull(info)
        assertEquals("集成模式", info?.mode)
        assertEquals("", info?.versionName)
        assertEquals(0L, info?.versionCode)
    }

    @Test
    fun malformedMetadataIsIgnored() {
        assertNull(LSPatchRuntimeDetector.parseManifestMetadata("not-base64"))
        assertNull(LSPatchRuntimeDetector.parseConfigJson("{broken"))
    }

    @Test
    fun lspatchIdentityOverridesVectorFallbackButKeepsRuntimeProperties() {
        val fallback = HookFrameworkInfo(
            name = "Vector",
            version = "0.0",
            versionCode = 1L,
            apiVersion = 102,
            properties = 42L
        )
        val lspatch = LSPatchRuntimeDetector.parseConfigJson(
            """
            {
              "useManager": false,
              "lspConfig": {
                "API_CODE": 102,
                "VERSION_CODE": 348,
                "VERSION_NAME": "0.8.1"
              }
            }
            """.trimIndent()
        )!!

        val resolved = lspatch.asFrameworkInfo(fallback)

        assertEquals("LSPatch", resolved.name)
        assertEquals("0.8.1", resolved.version)
        assertEquals(348L, resolved.versionCode)
        assertEquals(102, resolved.apiVersion)
        assertEquals(42L, resolved.properties)
        assertEquals("集成模式", resolved.injectionMode)
    }

    @Test
    fun acceptsUrlSafeAndWhitespaceSeparatedBase64() {
        val json = """{"useManager":true,"lspConfig":{"VERSION_NAME":"0.8.1"}}"""
        val encoded = Base64.getUrlEncoder().encodeToString(json.toByteArray())
        val split = encoded.chunked(7).joinToString("\n")

        val info = LSPatchRuntimeDetector.parseManifestMetadata(split)

        assertTrue(info != null)
        assertEquals("管理器模式", info?.mode)
    }

    private fun encode(value: String): String =
        Base64.getEncoder().encodeToString(value.toByteArray())
}
