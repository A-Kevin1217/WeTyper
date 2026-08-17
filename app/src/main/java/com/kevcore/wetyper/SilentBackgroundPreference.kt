package com.kevcore.wetyper

import android.content.SharedPreferences

/** Keeps the user-owned silent-background choice stable across local and embedded stores. */
object SilentBackgroundPreference {
    const val KEY = "silent_background_enabled"
    const val UPDATED_AT_KEY = "silent_background_updated_at"
    const val DEFAULT = false

    fun read(preferences: SharedPreferences): Boolean =
        preferences.getBoolean(KEY, DEFAULT)

    fun write(
        preferences: SharedPreferences,
        enabled: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    ): Boolean = preferences.edit()
        .putBoolean(KEY, enabled)
        .putLong(UPDATED_AT_KEY, updatedAt.coerceAtLeast(1L))
        .commit()

    /**
     * Reconciles installed-module and API-101 remote stores before a full mirror.
     * The newest explicit write wins; an existing legacy value beats an absent value.
     */
    fun reconcile(local: SharedPreferences, remote: SharedPreferences): ReconcileResult {
        val localPresent = local.contains(KEY)
        val remotePresent = remote.contains(KEY)
        val localUpdatedAt = local.getLong(UPDATED_AT_KEY, 0L)
        val remoteUpdatedAt = remote.getLong(UPDATED_AT_KEY, 0L)

        return when {
            remotePresent && (!localPresent || remoteUpdatedAt > localUpdatedAt) -> {
                val value = remote.getBoolean(KEY, DEFAULT)
                local.edit()
                    .putBoolean(KEY, value)
                    .putLong(UPDATED_AT_KEY, remoteUpdatedAt)
                    .commit()
                ReconcileResult.REMOTE_TO_LOCAL
            }
            localPresent && (!remotePresent || localUpdatedAt > remoteUpdatedAt) -> {
                val value = local.getBoolean(KEY, DEFAULT)
                remote.edit()
                    .putBoolean(KEY, value)
                    .putLong(UPDATED_AT_KEY, localUpdatedAt)
                    .commit()
                ReconcileResult.LOCAL_TO_REMOTE
            }
            else -> ReconcileResult.UNCHANGED
        }
    }

    enum class ReconcileResult {
        UNCHANGED,
        LOCAL_TO_REMOTE,
        REMOTE_TO_LOCAL
    }
}
