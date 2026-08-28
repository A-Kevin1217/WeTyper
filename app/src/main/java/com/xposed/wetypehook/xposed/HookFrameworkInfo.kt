package com.xposed.wetypehook.xposed

/**
 * Framework metadata exposed by the active libxposed runtime.
 *
 * The injected runtime is the authoritative source for this information. A remote
 * XposedService is optional and is only available in some NPatch configurations.
 */
data class HookFrameworkInfo(
    val name: String,
    val version: String = "",
    val versionCode: Long = 0L,
    val apiVersion: Int = 0,
    val properties: Long = 0L,
    val injectionMode: String? = null,
    val coreVersion: String = "",
    val coreVersionCode: Long = 0L
) {
    val hasIdentity: Boolean
        get() = name.isNotBlank()

    fun withMode(mode: String?): HookFrameworkInfo =
        copy(injectionMode = mode?.trim()?.takeIf(String::isNotBlank))
}
