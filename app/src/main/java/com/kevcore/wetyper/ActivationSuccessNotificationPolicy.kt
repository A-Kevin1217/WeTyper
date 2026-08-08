package com.kevcore.wetyper

import android.content.SharedPreferences

/** Durable inactive -> active transition latch for the settings activation-success capsule. */
internal object ActivationSuccessNotificationPolicy {
    const val KEY_LAST_EFFECTIVE_ACTIVE = "settings_activation_success_last_effective_active"

    /**
     * Returns true exactly once for each effective inactive -> active transition.
     * The latch is persisted, so recomposition, activity re-entry and background verification do not
     * repeat the same success message. Recording an inactive state re-arms the next activation.
     */
    fun recordEffectiveState(prefs: SharedPreferences, active: Boolean): Boolean {
        val previous = prefs.getBoolean(KEY_LAST_EFFECTIVE_ACTIVE, false)
        if (previous != active) {
            prefs.edit().putBoolean(KEY_LAST_EFFECTIVE_ACTIVE, active).apply()
        }
        return active && !previous
    }
}
