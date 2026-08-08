package com.kevcore.wetyper

/**
 * One operation model for the user-facing module enable/disable switch.
 * Success is accepted only from the matching injected-process reload acknowledgement.
 */
internal object ModuleEnablementOperation {
    enum class Phase { Idle, Persisting, AwaitingReload, Succeeded, Failed }

    data class State(
        val phase: Phase,
        val effectiveEnabled: Boolean,
        val targetEnabled: Boolean? = null,
        val requestId: String? = null,
        val message: String? = null
    ) {
        val running: Boolean
            get() = phase == Phase.Persisting || phase == Phase.AwaitingReload

        /**
         * Running changes only the capsule's edge treatment. The center action icon is owned by
         * the capsule and must remain identical to its idle icon for the whole operation.
         */
        val showEdgeProgress: Boolean
            get() = phase == Phase.Persisting
    }

    fun idle(enabled: Boolean): State = State(Phase.Idle, effectiveEnabled = enabled)

    fun begin(current: State, targetEnabled: Boolean): State =
        if (current.running) current
        else State(
            phase = Phase.Persisting,
            effectiveEnabled = current.effectiveEnabled,
            targetEnabled = targetEnabled
        )

    fun awaitingReload(current: State, requestId: String): State =
        if (current.phase != Phase.Persisting || current.targetEnabled == null) current
        else current.copy(phase = Phase.AwaitingReload, requestId = requestId)

    fun persistenceFailed(current: State, message: String): State =
        if (current.phase != Phase.Persisting) current
        else current.copy(phase = Phase.Failed, targetEnabled = null, message = message)

    fun reloadResult(current: State, requestId: String, success: Boolean, message: String): State {
        if (current.phase != Phase.AwaitingReload || current.requestId != requestId) return current
        val target = current.targetEnabled ?: return current
        return if (success) {
            State(
                phase = Phase.Succeeded,
                effectiveEnabled = target,
                message = message
            )
        } else {
            State(
                phase = Phase.Failed,
                // Persistence already crossed its commit boundary. A negative/missing reload ACK
                // means application is unverified, not that the stored user choice was rolled back.
                effectiveEnabled = target,
                message = message
            )
        }
    }
}
