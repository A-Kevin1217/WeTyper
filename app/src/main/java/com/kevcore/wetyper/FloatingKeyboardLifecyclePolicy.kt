package com.kevcore.wetyper

/**
 * Lifecycle decisions for floating keyboard / MIUI bottom recreation.
 * Never latches a one-shot "unsupported" flag; detach/recreate always re-arms.
 */
internal object FloatingKeyboardLifecyclePolicy {
    enum class State { Detached, Creating, Visible, Failed, Partial }

    data class Snapshot(
        val state: State = State.Detached,
        val generation: Long = 0L,
        val supported: Boolean = true,
        val partialRetries: Int = 0
    )

    fun creating(previous: Snapshot): Snapshot =
        Snapshot(State.Creating, previous.generation + 1, supported = true, partialRetries = 0)

    fun shown(current: Snapshot, generation: Long): Snapshot =
        if (current.generation == generation) {
            current.copy(state = State.Visible, supported = true, partialRetries = 0)
        } else current

    fun partial(current: Snapshot, generation: Long): Snapshot =
        if (current.generation == generation) {
            current.copy(state = State.Partial, supported = true, partialRetries = current.partialRetries + 1)
        } else current

    fun detached(current: Snapshot): Snapshot =
        Snapshot(State.Detached, current.generation + 1, supported = true, partialRetries = 0)

    fun failed(current: Snapshot, generation: Long): Snapshot =
        if (current.generation == generation) {
            // Failure is non-terminal: supported remains true so next attach may retry.
            current.copy(state = State.Failed, supported = true)
        } else current

    fun processRestart(): Snapshot = Snapshot()

    fun accepts(current: Snapshot, generation: Long): Boolean = current.generation == generation

    fun shouldRetryPartial(current: Snapshot, maxRetries: Int = 5): Boolean =
        current.state == State.Partial && current.partialRetries <= maxRetries

    fun mayAttemptCreate(current: Snapshot): Boolean =
        current.supported && current.state != State.Creating

    /** 0 = leave host alone; 1 = may mutate confirmed content. Unknown content is fail-closed. */
    fun contentVisibility(confirmedContent: Boolean): Int = if (confirmedContent) 0 else -1

    fun contentAlpha(confirmedContent: Boolean): Float = if (confirmedContent) 1f else Float.NaN

    fun shouldSuppressPermanently(current: Snapshot): Boolean = false
}

/** MIUI bottom bar recreation: each attach is independent; missing views never mark permanent fail. */
internal object MiuiBottomRecreationPolicy {
    data class AttachState(
        val attached: Boolean = false,
        val generation: Long = 0L,
        val fullyInitialized: Boolean = false,
        val missingViews: Set<String> = emptySet()
    )

    fun onAttach(previous: AttachState, foundViews: Set<String>, required: Set<String>): AttachState {
        val missing = required - foundViews
        return AttachState(
            attached = true,
            generation = previous.generation + 1,
            fullyInitialized = missing.isEmpty(),
            missingViews = missing
        )
    }

    fun onDetach(current: AttachState): AttachState =
        AttachState(attached = false, generation = current.generation + 1, fullyInitialized = false)

    fun onHostRecreate(current: AttachState): AttachState = onDetach(current)

    fun shouldApplyFullLayout(state: AttachState): Boolean = state.attached

    fun shouldRetryMissing(state: AttachState): Boolean =
        state.attached && !state.fullyInitialized

    fun permanentlyUnsupported(state: AttachState): Boolean = false
}
