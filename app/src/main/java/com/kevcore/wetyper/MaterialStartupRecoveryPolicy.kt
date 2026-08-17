package com.kevcore.wetyper

/**
 * Pure startup recovery policy for settings material effects.
 *
 * The settings UI must decide whether a material renderer is safe before Compose starts building
 * solid or frosted surfaces. A previous process death while the attempt marker is still set is
 * treated as an unsafe startup and recovered to an independent, stable Surface configuration.
 */
internal object MaterialStartupRecoveryPolicy {
    const val KEY_ATTEMPT_MARKER = "settings_material_startup_attempt_v272"
    const val KEY_ATTEMPT_REQUESTED_EFFECT = "settings_material_startup_attempt_requested_effect_v272"
    const val KEY_ATTEMPT_REASON = "settings_material_startup_attempt_reason_v272"
    const val KEY_ATTEMPT_STAGE = "settings_material_startup_attempt_stage_v272"
    const val KEY_LAST_KNOWN_GOOD_EFFECT = "settings_material_last_known_good_effect_v272"
    const val KEY_RECOVERED_REQUESTED_EFFECT = "settings_material_recovered_requested_effect_v272"
    const val KEY_RECOVERED_REASON = "settings_material_recovered_reason_v272"

    const val REASON_FIRST_START = "first_start"
    const val REASON_USER_REQUEST = "user_request"
    const val REASON_UNCLEARED_ATTEMPT = "uncleared_attempt"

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
            ?.let(SettingsSurfaceMaterialPolicy::sanitizeVisibleEffect)
            ?: SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID
        val lkg = snapshot.lastKnownGoodEffect?.let(SettingsSurfaceMaterialPolicy::sanitize)

        val recoverReason = when {
            snapshot.explicitUserAttempt -> null
            snapshot.hasAttemptMarker -> REASON_UNCLEARED_ATTEMPT
            else -> null
        }

        if (recoverReason != null) {
            val safeEffect = lkg ?: SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID
            return Decision(
                effectiveEffect = safeEffect,
                shouldRecover = true,
                recoveredRequestedEffect = requested,
                shouldSetAttemptMarker = false,
                attemptRequestedEffect = safeEffect,
                attemptReason = recoverReason,
                restoreLastKnownGood = lkg != null,
                logEvent = "settings_material_startup_recovered_$recoverReason"
            )
        }

        val reason = when {
            snapshot.explicitUserAttempt -> REASON_USER_REQUEST
            else -> REASON_FIRST_START
        }
        return Decision(
            effectiveEffect = requested,
            shouldRecover = false,
            recoveredRequestedEffect = snapshot.recoveredRequestedEffect
                ?.let(SettingsSurfaceMaterialPolicy::sanitizeVisibleEffect),
            shouldSetAttemptMarker = true,
            attemptRequestedEffect = requested,
            attemptReason = reason,
            restoreLastKnownGood = false,
            logEvent = "settings_material_startup_attempt_$reason"
        )
    }

    fun success(effect: Int): SuccessUpdate {
        val safeEffect = SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effect)
        return SuccessUpdate(
            clearAttemptMarker = true,
            lastKnownGoodEffect = safeEffect,
            clearRecoveredRequest = true
        )
    }
}
