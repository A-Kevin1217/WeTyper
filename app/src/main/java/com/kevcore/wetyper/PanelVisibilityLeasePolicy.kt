package com.kevcore.wetyper

internal object PanelVisibilityLeasePolicy {
    data class OriginalState(val visibility: Int, val alpha: Float, val backgroundToken: String?)
    data class Lease(val generation: Long, val panelId: String, val originals: Map<String, OriginalState>)

    fun activate(previous: Lease?, generation: Long, panelId: String, conflicts: Map<String, OriginalState>): Lease =
        Lease(generation, panelId, conflicts)

    fun acceptsCallback(lease: Lease?, generation: Long): Boolean = lease?.generation == generation

    fun release(lease: Lease?): Map<String, OriginalState> = lease?.originals.orEmpty()

    fun unknownPanelLease(generation: Long, panelId: String): Lease = Lease(generation, panelId, emptyMap())
}
