package com.kevcore.wetyper

/** Pure state/range policy for 滑选 with an immutable zero-width logical anchor. */
internal object SelectionGesturePolicy {
    enum class Phase {
        Idle,
        PressPendingSelection,
        ArmedWithVirtualAnchor,
        SelectionEstablished,
        DragSelecting,
        Finished,
        Cancelled
    }

    enum class RivalClaim { None, SpaceCursorSlide, LongPressSymbolPopup, OrdinaryUpDownSwipe }

    data class RangeState(
        val anchor: Int,
        val extent: Int,
        val textStart: Int,
        val textEnd: Int,
        val active: Boolean
    ) {
        val collapsed: Boolean get() = anchor == extent
        val hasSelection: Boolean get() = active && !collapsed
    }

    data class GestureState(
        val phase: Phase = Phase.Idle,
        val downX: Float = 0f,
        val downY: Float = 0f,
        val touchSlopPx: Float = 0f,
        /** True once a valid cursor was captured. It may still be a collapsed logical anchor. */
        val selectionConfirmed: Boolean = false,
        val rival: RivalClaim = RivalClaim.None,
        val exclusiveAfterEstablish: Boolean = false
    )

    data class MoveDecision(
        val next: GestureState,
        val consumeMove: Boolean,
        val allowDrag: Boolean,
        val passThroughToHost: Boolean
    )

    /** Captures cursor as an immutable logical anchor. Never modifies editor text. */
    fun begin(textLength: Int, startOffset: Int, selectionStart: Int, selectionEnd: Int): RangeState? {
        if (textLength < 0 || startOffset < 0 || selectionStart < 0 || selectionEnd < 0) return null
        if (selectionStart > textLength || selectionEnd > textLength) return null
        // Existing selection uses its active end as the new immutable anchor; collapsed cursor is normal.
        val cursor = startOffset.toLong() + selectionEnd.toLong()
        val absoluteEnd = startOffset.toLong() + textLength.toLong()
        if (cursor !in 0..Int.MAX_VALUE.toLong() || absoluteEnd !in 0..Int.MAX_VALUE.toLong()) return null
        return RangeState(cursor.toInt(), cursor.toInt(), startOffset, absoluteEnd.toInt(), active = true)
    }

    /** Moves only extent; anchor is immutable and crossing it is allowed. */
    fun step(state: RangeState, delta: Int): RangeState {
        if (!state.active || delta == 0) return state
        val target = (state.extent.toLong() + delta)
            .coerceIn(state.textStart.toLong(), state.textEnd.toLong())
            .toInt()
        return state.copy(extent = target)
    }

    fun cancel(state: RangeState?): RangeState? = state?.copy(active = false)

    fun onDown(downX: Float, downY: Float, touchSlopPx: Float, rival: RivalClaim = RivalClaim.None): GestureState {
        val blocked = rival == RivalClaim.SpaceCursorSlide || rival == RivalClaim.LongPressSymbolPopup
        return GestureState(
            phase = if (blocked) Phase.Cancelled else Phase.PressPendingSelection,
            downX = downX,
            downY = downY,
            touchSlopPx = touchSlopPx.coerceAtLeast(0f),
            rival = rival
        )
    }

    /** Arms the gesture after runtime captures a valid cursor, including start==end. */
    fun armVirtualAnchor(state: GestureState, anchorCaptured: Boolean): GestureState {
        if (state.phase != Phase.PressPendingSelection || !anchorCaptured) return state
        return state.copy(phase = Phase.ArmedWithVirtualAnchor, selectionConfirmed = true)
    }

    fun onMove(state: GestureState, selectionConfirmed: Boolean, distanceFromDownPx: Float): MoveDecision {
        if (state.phase in setOf(Phase.Idle, Phase.Cancelled, Phase.Finished)) {
            return MoveDecision(state, false, false, true)
        }
        if (state.phase == Phase.PressPendingSelection) {
            // No trustworthy cursor: fail closed and leave MOVE/UP to host.
            return MoveDecision(state.copy(selectionConfirmed = false), false, false, true)
        }
        if (!selectionConfirmed) {
            return MoveDecision(state.copy(selectionConfirmed = false), false, false, true)
        }
        if (state.phase == Phase.ArmedWithVirtualAnchor && distanceFromDownPx <= state.touchSlopPx) {
            // A zero-width anchor is internal only; a stationary press remains an ordinary press.
            return MoveDecision(state, false, false, true)
        }
        if (state.phase == Phase.ArmedWithVirtualAnchor) {
            return MoveDecision(
                state.copy(phase = Phase.DragSelecting, exclusiveAfterEstablish = true),
                consumeMove = true,
                allowDrag = true,
                passThroughToHost = false
            )
        }
        return MoveDecision(
            state.copy(phase = Phase.DragSelecting, selectionConfirmed = true, exclusiveAfterEstablish = true),
            consumeMove = true,
            allowDrag = true,
            passThroughToHost = false
        )
    }

    fun markSelectionEstablished(state: GestureState, hasNonEmptySelection: Boolean): GestureState =
        if (hasNonEmptySelection && state.phase == Phase.DragSelecting) {
            state.copy(phase = Phase.SelectionEstablished, selectionConfirmed = true, exclusiveAfterEstablish = true)
        } else state

    fun onUp(state: GestureState): GestureState = when (state.phase) {
        Phase.Idle, Phase.Cancelled, Phase.Finished -> state
        Phase.PressPendingSelection, Phase.ArmedWithVirtualAnchor ->
            state.copy(phase = Phase.Finished, exclusiveAfterEstablish = false)
        Phase.SelectionEstablished, Phase.DragSelecting ->
            state.copy(phase = Phase.Finished, exclusiveAfterEstablish = state.exclusiveAfterEstablish)
    }

    fun onCancel(state: GestureState): GestureState =
        state.copy(phase = Phase.Cancelled, exclusiveAfterEstablish = false, selectionConfirmed = false)

    fun canConsumeMoveBeforeConfirmation(state: GestureState): Boolean = false
    fun shouldSuppressOrdinarySwipe(state: GestureState): Boolean =
        state.phase == Phase.SelectionEstablished || state.phase == Phase.DragSelecting
    fun shouldSuppressSpaceCursor(state: GestureState): Boolean = shouldSuppressOrdinarySwipe(state)
    fun shouldSuppressLongPressPopup(state: GestureState): Boolean = shouldSuppressOrdinarySwipe(state)
}
