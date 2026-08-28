package com.kevcore.wetyper

/**
 * Pure startup recovery policy for settings material effects.
 *
 * A stale attempt marker means the last selected material was involved in a process death before
 * the first stable frame. Recovery renders a stable tonal surface without replacing the user's
 * selected renderer. The selected renderer is retried only after an explicit user action.
 */
internal object MaterialStartupRecoveryPolicy {
    const val KEY_ATTEMPT_MARKER = "settings_material_startup_attempt_v522"
    const val KEY_ATTEMPT_REQUESTED_EFFECT = "settings_material_startup_attempt_requested_effect_v522"
    const val KEY_ATTEMPT_REASON = "settings_material_startup_attempt_reason_v522"
    const val KEY_ATTEMPT_STAGE = "settings_material_startup_attempt_stage_v522"
    const val KEY_LAST_KNOWN_GOOD_EFFECT = "settings_material_last_known_good_effect_v522"
    const val KEY_RECOVERED_REQUESTED_EFFECT = "settings_material_recovered_requested_effect_v522"
    const val KEY_RECOVERED_REASON = "settings_material_recovered_reason_v522"
    const val KEY_LEGACY_RECOVERY_MIGRATED = "settings_material_legacy_recovery_migrated_v522"

    const val REASON_FIRST_START = "first_start"
    const val REASON_USER_REQUEST = "user_request"
    const val REASON_UNCLEARED_ATTEMPT = "uncleared_attempt"
    const val REASON_PREVIOUS_RECOVERY = "previous_recovery"

    data class Snapshot(
        val hasAttemptMarker: Boolean,
        val requestedEffect: Int?,
        val lastKnownGoodEffect: Int?,
        val recoveredRequestedEffect: Int?,
        val explicitUserAttempt: Boolean = false
    )

    data class Decision(
        val effectiveEffect: Int,
        val shouldRecover: Boolean,
        val recoveredRequestedEffect: Int?,
        val shouldSetAttemptMarker: Boolean,
        val attemptRequestedEffect: Int,
        val attemptReason: String,
        val restoreLastKnownGood: Boolean,
        val logEvent: String
    )

    data class SuccessUpdate(
        val clearAttemptMarker: Boolean,
        val lastKnownGoodEffect: Int,
        val clearRecoveredRequest: Boolean
    )

    fun decide(snapshot: Snapshot): Decision {
        val requested = snapshot.requestedEffect
            ?.let(SettingsBottomBarMaterialPolicy::sanitizeVisibleEffect)
            ?: SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL
        val recovered = snapshot.recoveredRequestedEffect
            ?.let(SettingsBottomBarMaterialPolicy::sanitizeVisibleEffect)

        val recoverReason = when {
            snapshot.explicitUserAttempt -> null
            snapshot.hasAttemptMarker -> REASON_UNCLEARED_ATTEMPT
            recovered == requested &&
                requested != SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL ->
                REASON_PREVIOUS_RECOVERY
            else -> null
        }

        if (recoverReason != null) {
            return Decision(
                effectiveEffect = SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL,
                shouldRecover = true,
                recoveredRequestedEffect = requested,
                shouldSetAttemptMarker = false,
                attemptRequestedEffect = requested,
                attemptReason = recoverReason,
                restoreLastKnownGood = true,
                logEvent = "settings_material_startup_recovered_safe_tonal_$recoverReason"
            )
        }

        val reason = when {
            snapshot.explicitUserAttempt -> REASON_USER_REQUEST
            else -> REASON_FIRST_START
        }
        return Decision(
            effectiveEffect = requested,
            shouldRecover = false,
            recoveredRequestedEffect = recovered,
            shouldSetAttemptMarker = true,
            attemptRequestedEffect = requested,
            attemptReason = reason,
            restoreLastKnownGood = false,
            logEvent = "settings_material_startup_attempt_$reason"
        )
    }

    fun success(effect: Int): SuccessUpdate {
        val safeEffect = SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(effect)
        return SuccessUpdate(
            clearAttemptMarker = true,
            lastKnownGoodEffect = safeEffect,
            clearRecoveredRequest = true
        )
    }

    fun restoreLegacyRecoveredSelection(
        canonicalEffect: Int?,
        recoveredEffect: Int?,
        alreadyMigrated: Boolean
    ): Int? {
        if (alreadyMigrated || recoveredEffect == null) return null
        val canonical = canonicalEffect
            ?.let(SettingsBottomBarMaterialPolicy::sanitizeVisibleEffect)
            ?: SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL
        val recovered =
            SettingsBottomBarMaterialPolicy.sanitizeVisibleEffect(recoveredEffect)
        return recovered.takeIf {
            canonical == SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL &&
                recovered != SettingsBottomBarMaterialPolicy.EFFECT_FOLLOW_TONAL
        }
    }
}
