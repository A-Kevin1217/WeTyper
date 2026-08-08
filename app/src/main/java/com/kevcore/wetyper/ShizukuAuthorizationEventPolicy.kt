package com.kevcore.wetyper

/** Pure generation/transition policy for explicit Shizuku authorization operations. */
internal object ShizukuAuthorizationEventPolicy {
    enum class Phase { Idle, Requesting, Granted, Denied, TimedOut }

    data class State(val generation: Long = 0L, val phase: Phase = Phase.Idle)

    data class Transition(val state: State, val eventKey: String?)

    fun begin(previous: State): Transition {
        val next = State(previous.generation + 1L, Phase.Requesting)
        return Transition(next, key(next))
    }

    fun finish(previous: State, outcome: Phase): Transition {
        require(outcome == Phase.Granted || outcome == Phase.Denied || outcome == Phase.TimedOut)
        if (previous.phase != Phase.Requesting) return Transition(previous, null)
        val next = previous.copy(phase = outcome)
        return Transition(next, key(next))
    }

    fun key(state: State): String = "shizuku-auth:${state.generation}:${state.phase.name.lowercase()}"
}
