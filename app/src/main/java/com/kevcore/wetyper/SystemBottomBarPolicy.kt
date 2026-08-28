package com.kevcore.wetyper

/**
 * Single user-facing system bottom-bar switch with ROM-specific runtime selection.
 *
 * The MIUI and universal preference keys remain as compatibility mirrors for older
 * hook processes. New code reads the unified switch and selects the adapter from
 * the current device signals.
 */
internal enum class SystemBottomBarAdapter {
    NONE,
    MIUI,
    UNIVERSAL
}

internal object SystemBottomBarPolicy {
    data class LegacyFlags(
        val miuiEnabled: Boolean,
        val universalEnabled: Boolean
    )

    fun currentAdapter(): SystemBottomBarAdapter = selectAdapter(
        miuiSignals = MiuiBottomBarPolicy.currentDeviceSignals(),
        universalSignals = OppoBottomBarPolicy.currentDeviceSignals()
    )

    fun selectAdapter(
        miuiSignals: MiuiBottomBarPolicy.DeviceSignals,
        universalSignals: OppoBottomBarPolicy.DeviceSignals
    ): SystemBottomBarAdapter = when {
        MiuiBottomBarPolicy.isTargetDevice(miuiSignals) -> SystemBottomBarAdapter.MIUI
        OppoBottomBarPolicy.isUniversalFamily(universalSignals) -> SystemBottomBarAdapter.UNIVERSAL
        else -> SystemBottomBarAdapter.NONE
    }

    fun adapterForEnabled(enabled: Boolean): SystemBottomBarAdapter =
        if (enabled) currentAdapter() else SystemBottomBarAdapter.NONE

    fun legacyFlags(
        enabled: Boolean,
        adapter: SystemBottomBarAdapter = adapterForEnabled(enabled)
    ): LegacyFlags = when {
        !enabled -> LegacyFlags(false, false)
        adapter == SystemBottomBarAdapter.MIUI -> LegacyFlags(true, false)
        adapter == SystemBottomBarAdapter.UNIVERSAL -> LegacyFlags(false, true)
        else -> LegacyFlags(false, false)
    }

    fun enabledFromStoredValues(
        hasUnifiedValue: Boolean,
        unifiedValue: Boolean,
        legacyMiuiValue: Boolean,
        legacyUniversalValue: Boolean
    ): Boolean = if (hasUnifiedValue) {
        unifiedValue
    } else {
        legacyMiuiValue || legacyUniversalValue
    }

    fun labelFor(adapter: SystemBottomBarAdapter): String = when (adapter) {
        SystemBottomBarAdapter.MIUI -> "MIUI / HyperOS"
        SystemBottomBarAdapter.UNIVERSAL -> "通用系统适配"
        SystemBottomBarAdapter.NONE -> "当前系统未匹配"
    }
}
