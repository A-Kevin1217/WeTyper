package com.kevcore.wetyper

/** Pure fail-closed policy shared by regression tests for runtime module and haptic gating. */
internal object ModuleRuntimeGatePolicy {
    fun canInject(userEnabled: Boolean, activated: Boolean): Boolean = userEnabled && activated

    fun canRunCustomHaptic(
        moduleEnabled: Boolean,
        masterEnabled: Boolean,
        slotConfigured: Boolean,
        slotEnabled: Boolean
    ): Boolean {
        if (!moduleEnabled || !masterEnabled) return false
        return !slotConfigured || slotEnabled
    }
}
