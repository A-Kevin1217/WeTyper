package com.xposed.wetypehook.xposed

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject
import java.io.InputStream
import java.util.Base64
import java.util.zip.ZipFile

/**
 * Reads the patch metadata written by JingMatrix/LSPatch.
 *
 * LSPatch places the same PatchConfig in the patched application's manifest and in
 * assets/lspatch/config.json. The manifest is the preferred source because the loader can
 * replace ApplicationInfo.sourceDir with the recovered original APK at runtime.
 */
internal object LSPatchRuntimeDetector {
    private const val METADATA_KEY = "lspatch"
    private const val CONFIG_ASSET_PATH = "assets/lspatch/config.json"
    private const val CONFIG_CONTEXT_ASSET_PATH = "lspatch/config.json"
    private const val DEFAULT_MANAGER_PACKAGE = "org.lsposed.lspatch"

    internal data class RuntimeInfo(
        val versionName: String = "",
        val versionCode: Long = 0L,
        val apiCode: Int = 0,
        val mode: String,
        val managerPackageName: String? = null,
        val coreVersionName: String = "",
        val coreVersionCode: Long = 0L,
        val coreVersionHash: String = ""
    ) {
        fun asFrameworkInfo(fallback: HookFrameworkInfo? = null): HookFrameworkInfo =
            HookFrameworkInfo(
                name = "LSPatch",
                version = versionName.takeIf(String::isNotBlank) ?: fallback?.version.orEmpty(),
                versionCode = versionCode.takeIf { it > 0L } ?: fallback?.versionCode ?: 0L,
                apiVersion = apiCode.takeIf { it > 0 } ?: fallback?.apiVersion ?: 0,
                properties = fallback?.properties ?: 0L,
                injectionMode = mode,
                coreVersion = coreVersionName.takeIf(String::isNotBlank)
                    ?: fallback?.coreVersion.orEmpty(),
                coreVersionCode = coreVersionCode.takeIf { it > 0L }
                    ?: fallback?.coreVersionCode
                    ?: 0L
            )
    }

    /**
     * Detects the patch configuration from the running host application.
     *
     * The package manager lookup comes first intentionally. In LSPatch's loader process the
     * host's sourceDir may point at the original APK, while the installed package metadata still
     * belongs to the patched APK.
     */
    fun detect(context: Context, apkPath: String? = null): RuntimeInfo? {
        val metadataCandidates = buildList {
            add(
                runCatching {
                    val flags = PackageManager.GET_META_DATA.toLong()
                    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.packageManager.getApplicationInfo(
                            context.packageName,
                            PackageManager.ApplicationInfoFlags.of(flags)
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        context.packageManager.getApplicationInfo(
                            context.packageName,
                            flags.toInt()
                        )
                    }
                    info.metaData?.getString(METADATA_KEY)
                }.getOrNull()
            )
            add(runCatching { context.applicationInfo.metaData?.getString(METADATA_KEY) }.getOrNull())
        }
        metadataCandidates.asSequence()
            .filterNotNull()
            .mapNotNull(::parseManifestMetadata)
            .firstOrNull()
            ?.let { return it }

        val assetCandidates = buildList {
            add(
                runCatching {
                    context.assets.open(CONFIG_CONTEXT_ASSET_PATH).use(InputStream::readBytes)
                        .toString(Charsets.UTF_8)
                }.getOrNull()
            )
            add(
                runCatching {
                    context.classLoader
                        ?.getResourceAsStream(CONFIG_CONTEXT_ASSET_PATH)
                        ?.use(InputStream::readBytes)
                        ?.toString(Charsets.UTF_8)
                }.getOrNull()
            )
        }
        assetCandidates.asSequence()
            .filterNotNull()
            .mapNotNull(::parseConfigJson)
            .firstOrNull()
            ?.let { return it }

        val apkCandidates = buildList {
            add(apkPath)
            add(runCatching { context.applicationInfo.sourceDir }.getOrNull())
            add(runCatching { context.packageCodePath }.getOrNull())
        }
        apkCandidates.asSequence()
            .filterNotNull()
            .filter(String::isNotBlank)
            .distinct()
            .mapNotNull(::readConfigFromApk)
            .firstOrNull()
            ?.let { return it }

        return null
    }

    internal fun parseManifestMetadata(base64: String): RuntimeInfo? =
        decodeBase64(base64)?.let(::parseConfigJson)

    internal fun parseConfigJson(json: String): RuntimeInfo? = runCatching {
        val root = JSONObject(json)
        val useManager = root.optBoolean("useManager", false)
        val managerPackageName = root.optString("managerPackageName")
            .trim()
            .takeIf { useManager && it.isNotBlank() }
            ?: DEFAULT_MANAGER_PACKAGE.takeIf { useManager }
        val lspConfig = root.optJSONObject("lspConfig")
        RuntimeInfo(
            versionName = lspConfig?.optString("VERSION_NAME").orEmpty().trim(),
            versionCode = lspConfig?.optLong("VERSION_CODE", 0L) ?: 0L,
            apiCode = lspConfig?.optInt("API_CODE", 0) ?: 0,
            mode = if (useManager) "管理器模式" else "集成模式",
            managerPackageName = managerPackageName,
            coreVersionName = lspConfig?.optString("CORE_VERSION_NAME").orEmpty().trim(),
            coreVersionCode = lspConfig?.optLong("CORE_VERSION_CODE", 0L) ?: 0L,
            coreVersionHash = lspConfig?.optString("CORE_VERSION_HASH").orEmpty().trim()
        )
    }.getOrNull()

    private fun decodeBase64(value: String): String? {
        val normalized = value.trim().replace(Regex("\\s+"), "")
        if (normalized.isBlank()) return null
        val decoders = listOf(
            Base64.getDecoder(),
            Base64.getUrlDecoder(),
            Base64.getMimeDecoder()
        )
        return decoders.asSequence()
            .mapNotNull { decoder ->
                runCatching {
                    decoder.decode(normalized).toString(Charsets.UTF_8)
                }.getOrNull()
            }
            .firstOrNull()
    }

    private fun readConfigFromApk(path: String): RuntimeInfo? = runCatching {
        ZipFile(path).use { zip ->
            val entry = zip.getEntry(CONFIG_ASSET_PATH) ?: return@use null
            zip.getInputStream(entry).use(InputStream::readBytes)
                .toString(Charsets.UTF_8)
                .let(::parseConfigJson)
        }
    }.getOrNull()
}
