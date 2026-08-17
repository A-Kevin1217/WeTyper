package com.kevcore.wetyper

import android.os.Build
import com.xposed.wetypehook.PropertyUtils

/**
 * Fail-closed ownership and one-time initialization rules for the generic system
 * bottom-bar unlock path. Historical preference keys still use "oppo" for
 * migration compatibility, but this policy now covers ColorOS/realme UI and
 * Honor/HarmonyOS style system bottom bars.
 */
internal object OppoBottomBarPolicy {
    const val BACK_VIEW_ID = 16909191
    const val RECENT_APPS_VIEW_ID = 16909197
    const val DARK_MODE_ICON_TINT = 0xFFF5F5F5.toInt()
    const val LIGHT_MODE_ICON_TINT = 0xFF202020.toInt()

    data class DeviceSignals(
        val oppoRom: String? = null,
        val oplusRom: String? = null,
        val realmeUi: String? = null,
        val emuiVersion: String? = null,
        val harmonyVersion: String? = null,
        val magicVersion: String? = null,
        val hwSystemVersion: String? = null,
        val productBrand: String? = null,
        val buildBrand: String? = null,
        val manufacturer: String? = null,
        val display: String? = null,
        val fingerprint: String? = null
    )

    data class InitializationDecision(
        val enabledToPersist: Boolean?,
        val disableMiui: Boolean,
        val markInitialized: Boolean
    )

    enum class IconRole { BACK, RECENT_APPS }

    fun currentDeviceSignals(): DeviceSignals = DeviceSignals(
        oppoRom = PropertyUtils["ro.build.version.opporom", ""],
        oplusRom = PropertyUtils["ro.build.version.oplusrom", ""],
        realmeUi = PropertyUtils["ro.build.version.realmeui", ""],
        emuiVersion = PropertyUtils["ro.build.version.emui", ""],
        harmonyVersion = PropertyUtils["hw_sc.build.platform.version", ""],
        magicVersion = PropertyUtils["ro.build.version.magic", ""],
        hwSystemVersion = PropertyUtils["ro.config.hw_systemversion", ""],
        productBrand = PropertyUtils["ro.product.brand", ""],
        buildBrand = Build.BRAND,
        manufacturer = Build.MANUFACTURER,
        display = Build.DISPLAY,
        fingerprint = Build.FINGERPRINT
    )

    fun isOppoFamily(signals: DeviceSignals): Boolean {
        // Compatibility alias retained for old tests and callers.
        return isUniversalFamily(signals)
    }

    fun isUniversalFamily(signals: DeviceSignals): Boolean {
        // System identity is the authority. Brand alone must not enable this path, while ports
        // exposing a supported system bottom-bar ROM marker remain supported.
        if (
            hasMeaningfulRomProperty(signals.oppoRom) ||
            hasMeaningfulRomProperty(signals.oplusRom) ||
            hasMeaningfulRomProperty(signals.realmeUi) ||
            hasMeaningfulRomProperty(signals.emuiVersion) ||
            hasMeaningfulRomProperty(signals.harmonyVersion) ||
            hasMeaningfulRomProperty(signals.magicVersion) ||
            hasMeaningfulRomProperty(signals.hwSystemVersion)
        ) return true
        return listOf(signals.display, signals.fingerprint).any(::hasExplicitRomMarker)
    }

    /** Compatibility overload retained for older callers/tests; brand arguments are ignored. */
    fun isOppoFamily(oppoRom: String?, productBrand: String?, buildBrand: String?): Boolean =
        isOppoFamily(DeviceSignals(oppoRom = oppoRom))

    private fun hasExplicitRomMarker(value: String?): Boolean {
        val normalized = value.orEmpty().trim().lowercase()
        if (normalized.isEmpty()) return false
        return Regex(
            "(?:^|[^a-z0-9])(coloros|oplus|realme[ _-]?ui|harmony[ _-]?os|magic[ _-]?os|magic[ _-]?ui|emui)(?=$|[^a-z0-9]|v?\\d)"
        ).containsMatchIn(normalized)
    }

    private fun hasMeaningfulRomProperty(value: String?): Boolean {
        val normalized = value.orEmpty().trim().lowercase()
        return normalized.isNotEmpty() && normalized !in setOf("unknown", "null", "none", "n/a")
    }

    /**
     * Decides the only write allowed during startup initialization.
     * An existing switch value is authoritative, including explicit false.
     */
    fun initializationDecision(
        existingEnabled: Boolean?,
        alreadyInitialized: Boolean,
        targetDevice: Boolean,
        miuiEnabled: Boolean
    ): InitializationDecision {
        if (alreadyInitialized) return InitializationDecision(null, false, false)
        if (existingEnabled != null) return InitializationDecision(null, false, true)
        return InitializationDecision(
            enabledToPersist = targetDevice,
            disableMiui = targetDevice && miuiEnabled,
            markInitialized = true
        )
    }

    fun shouldInstall(
        moduleActivated: Boolean,
        oppoEnabled: Boolean,
        miuiEnabled: Boolean,
        oppoFamily: Boolean
    ): Boolean = moduleActivated && oppoEnabled && !miuiEnabled && oppoFamily

    fun iconRoleForViewId(viewId: Int): IconRole? = when (viewId) {
        BACK_VIEW_ID -> IconRole.BACK
        RECENT_APPS_VIEW_ID -> IconRole.RECENT_APPS
        else -> null
    }

    fun iconTintForUiMode(uiMode: Int): Int =
        if (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        ) {
            DARK_MODE_ICON_TINT
        } else {
            LIGHT_MODE_ICON_TINT
        }
}
