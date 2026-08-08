package com.kevcore.wetyper

/**
 * Per-complex-card lock / local reset scope.
 * Lock disables value mutation only; inspect/scroll/copy/expand remain allowed.
 * Local reset restores only declared keys. Global reset clears all locks.
 */
internal object SettingsGroupLockPolicy {
    data class ComplexCardSpec(
        val id: String,
        val resetKeys: List<String>,
        val lockKey: String = "settings_group_lock_$id"
    )

    data class MutationDecision(
        val allowWrite: Boolean,
        val reason: String
    )

    fun mutationAllowed(locked: Boolean): MutationDecision =
        if (locked) MutationDecision(false, "locked") else MutationDecision(true, "unlocked")

    fun localResetKeys(spec: ComplexCardSpec): List<String> = spec.resetKeys.distinct()

    fun lockKeysClearedByGlobalReset(specs: Collection<ComplexCardSpec>): List<String> =
        specs.map { it.lockKey }.distinct()

    fun localResetPreservesLock(): Boolean = true

    fun minActionHitTargetDp(): Int = 48
}
