package com.xposed.wetypehook

import java.io.File
import java.util.zip.ZipFile

object ModuleRuntime {
    @Volatile
    private var configuredModuleApkPath: String? = null

    fun updateModuleApkPath(path: String?) {
        if (path.isNullOrBlank()) return
        if (hasModuleMarker(path)) {
            configuredModuleApkPath = path
        }
    }

    fun updateModuleApkPathFromEmbeddedCandidate(path: String?) {
        if (path.isNullOrBlank()) return
        if (hasModuleMarker(path)) {
            configuredModuleApkPath = path
        }
    }

    fun resolveModuleApkPath(anchorClass: Class<*> = MainHook::class.java): String? {
        configuredModuleApkPath?.takeIf(::isUsableModuleApkPath)?.let { return it }

        val resolvedFromCodeSource = runCatching {
            anchorClass.protectionDomain?.codeSource?.location?.toURI()?.let { File(it).absolutePath }
        }.getOrNull()
        if (isUsableModuleApkPath(resolvedFromCodeSource)) {
            configuredModuleApkPath = resolvedFromCodeSource
            return resolvedFromCodeSource
        }

        val resolvedFromResource = runCatching {
            anchorClass.getResource("${anchorClass.simpleName}.class")
                ?.toString()
                ?.substringAfter("file:")
                ?.substringBefore("!/")
                ?.takeIf(::isUsableModuleApkPath)
        }.getOrNull()
        if (isUsableModuleApkPath(resolvedFromResource)) {
            configuredModuleApkPath = resolvedFromResource
            return resolvedFromResource
        }

        return null
    }

    private fun isUsableApkPath(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return runCatching { File(path).exists() && File(path).isFile }.getOrDefault(false)
    }

    private fun isUsableModuleApkPath(path: String?): Boolean =
        !path.isNullOrBlank() && hasModuleMarker(path)

    private fun hasModuleMarker(path: String): Boolean {
        if (!isUsableApkPath(path)) return false
        return runCatching {
            ZipFile(path).use { zip ->
                zip.getEntry("META-INF/xposed/java_init.list") != null
            }
        }.getOrDefault(false)
    }
}
