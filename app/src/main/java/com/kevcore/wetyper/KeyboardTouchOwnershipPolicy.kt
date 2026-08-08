package com.kevcore.wetyper

/**
 * Pure owner/dedup state for shortcut and selection touch streams.
 * Runtime owns a pointer only after the host DOWN has identified a supported key and configured
 * work exists; MOVE/UP are consumed at most once for that pointer. Unknown or ambiguous touch
 * entries fail closed and pass through to the host.
 *
 * MoveSelect pointer ownership: once the threshold confirms and the custom selection session
 * starts, the host receives a single CANCEL. The module then consumes and forwards the whole
 * stream (MOVE, UP, CANCEL) through the overlay. The stream never falls back to host cursor
 * movement after trigger. Untriggered streams remain host-owned.
 */
internal object KeyboardTouchOwnershipPolicy {
    enum class Owner { Host, ModuleShortcut, ModuleMoveSelect }

    data class Binding(
        val keyId: String?,
        val hasConfiguredDown: Boolean = false,
        val hasConfiguredUp: Boolean = false,
        val isMoveSelectDown: Boolean = false,
        val isPunctuationUpFallback: Boolean = false,
        val entryValidated: Boolean = true,
        val ambiguousEntry: Boolean = false
    ) {
        val moduleRelevant: Boolean
            get() = keyId != null && entryValidated && !ambiguousEntry &&
                (hasConfiguredDown || hasConfiguredUp || isMoveSelectDown || isPunctuationUpFallback)
    }

    data class StreamState(
        val pointerId: Int,
        val keyId: String,
        val owner: Owner,
        val triggered: Boolean = false,
        val hostCanceled: Boolean = false
    )

    fun ownerFor(binding: Binding): Owner = when {
        !binding.moduleRelevant -> Owner.Host
        binding.isMoveSelectDown -> Owner.ModuleMoveSelect
        else -> Owner.ModuleShortcut
    }

    fun begin(pointerId: Int, binding: Binding): StreamState? {
        val owner = ownerFor(binding)
        val keyId = binding.keyId ?: return null
        return if (owner == Owner.Host) null else StreamState(pointerId, keyId, owner)
    }

    fun shouldArmHostCancel(state: StreamState, distancePx: Float, armThresholdPx: Float): Boolean =
        !state.hostCanceled && !state.triggered && state.owner != Owner.Host && distancePx >= armThresholdPx

    fun markHostCanceled(state: StreamState): StreamState = state.copy(hostCanceled = true)

    fun shouldDispatch(state: StreamState, pointerId: Int, distancePx: Float, thresholdPx: Float): Boolean =
        state.pointerId == pointerId && !state.triggered && state.owner != Owner.Host && distancePx >= thresholdPx

    fun markTriggered(state: StreamState): StreamState = state.copy(triggered = true)

    fun shouldConsumeAfterTriggered(state: StreamState, pointerId: Int): Boolean =
        state.pointerId == pointerId && state.triggered && state.owner != Owner.Host

    /**
     * Once a moveSelect stream is triggered, the module owns the entire remaining stream.
     * All MOVE, UP, and CANCEL events for this pointer must be forwarded through the
     * overlay. The host never regains cursor movement for this pointer.
     */
    fun isStreamFullyClaimed(state: StreamState): Boolean =
        state.triggered && state.owner == Owner.ModuleMoveSelect

    /**
     * Whether the stream should fall back to host cursor movement.
     * Returns false once the moveSelect session is triggered — the overlay owns it.
     * Untriggered streams (including ModuleShortcut) may still fall back.
     */
    fun shouldFallbackToHost(state: StreamState): Boolean =
        !state.triggered || state.owner == Owner.Host

    /**
     * Whether UP/CANCEL should be forwarded through the overlay after trigger.
     * This is the companion to shouldConsumeAfterTriggered for terminal events.
     */
    fun shouldForwardTerminalAfterTriggered(state: StreamState, pointerId: Int): Boolean =
        state.pointerId == pointerId && state.triggered && state.owner != Owner.Host

    /**
     * Whether a new pointer event should be consumed when the stream is already claimed.
     * Multi-pointer: only events from the original claimed pointer are consumed.
     * Other pointers remain host-owned.
     */
    fun shouldConsumeNewPointerEvent(state: StreamState, pointerId: Int): Boolean =
        state.pointerId == pointerId && state.triggered && state.owner != Owner.Host
}
