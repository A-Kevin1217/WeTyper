package com.kevcore.wetyper

import android.os.Build
import com.xposed.wetypehook.PropertyUtils

/** One-time preference initialization and runtime ownership for MIUI/HyperOS bottom-bar hooks. */
internal object MiuiBottomBarPolicy {
    data class DeviceSignals(
        val bottomSupport: String? = null,
        val manufacturer: String? = null,
        val brand: String? = null,
        val miuiVersion: String? = null,
        val hyperOsVersion: String? = null,
        val legacyImeApiAvailable: Boolean = false
    )

    data class InitializationDecision(
        val enabledToPersist: Boolean?,
        val disableOppo: Boolean,
        val markInitialized: Boolean
    )

    fun currentDeviceSignals(): DeviceSignals = DeviceSignals(
        bottomSupport = PropertyUtils["ro.miui.support_miui_ime_bottom", "0"],
        manufacturer = Build.MANUFACTURER,
        brand = Build.BRAND,
        miuiVersion = PropertyUtils["ro.miui.ui.version.name", ""],
        hyperOsVersion = PropertyUtils["ro.mi.os.version.name", ""],
        legacyImeApiAvailable = listOf(
            "android.inputmethodservice.InputMethodServiceInjector",
            "android.inputmethodservice.InputMethodServiceStubImpl",
            "android.inputmethodservice.InputMethodModuleManager"
        ).any { className -> runCatching { Class.forName(className) }.isSuccess }
    )

    /** Exact pre-v266 target range; this result is used only for the first persisted default. */
    fun isTargetDevice(signals: DeviceSignals): Boolean {
        if (signals.bottomSupport == "1") return true
        val manufacturer = signals.manufacturer.orEmpty().lowercase()
        val brand = signals.brand.orEmpty().lowercase()
        val xiaomiFamily = manufacturer.contains("xiaomi") || brand.contains("xiaomi") ||
            brand.contains("redmi") || brand.contains("poco")
        if (!xiaomiFamily) return false
        if (!signals.miuiVersion.isNullOrBlank() || !signals.hyperOsVersion.isNullOrBlank()) return true
        return signals.legacyImeApiAvailable
    }

    fun initializationDecision(
        existingEnabled: Boolean?,
        alreadyInitialized: Boolean,
        targetDevice: Boolean,
        oppoEnabled: Boolean
    ): InitializationDecision {
        if (alreadyInitialized) return InitializationDecision(null, false, false)
        if (existingEnabled != null) return InitializationDecision(null, false, true)
        return InitializationDecision(
            enabledToPersist = targetDevice,
            disableOppo = targetDevice && oppoEnabled,
            markInitialized = true
        )
    }

    /** Device detection deliberately does not participate after first initialization. */
    fun shouldInstall(miuiEnabled: Boolean): Boolean = miuiEnabled
}
