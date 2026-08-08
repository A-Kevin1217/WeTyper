package com.kevcore.wetyper

/**
 * Pure decisions for local-mode (no-root / API 102) config propagation.
 * Settings write local -> commit remote authoritative store -> broadcast revision -> cold start reads remote.
 */
internal object LocalModeConfigPropagationPolicy {
    data class StoreSnapshot(
        val values: Map<String, Any?>,
        val revision: Long
    )

    data class PropagationResult(
        val remote: StoreSnapshot,
        val broadcastRevision: Long,
        val coldStart: StoreSnapshot,
        val remoteCommitted: Boolean,
        val applied: Boolean
    )

    fun nextRevision(previous: Long): Long = maxOf(previous + 1L, 1L)

    fun mirrorLocalToRemote(
        local: StoreSnapshot,
        remote: StoreSnapshot,
        serviceAvailable: Boolean
    ): Pair<StoreSnapshot, Boolean> {
        if (!serviceAvailable) return remote to false
        // Local is authoritative at commit time for standalone settings.
        return StoreSnapshot(local.values, maxOf(local.revision, remote.revision, local.revision)) to true
    }

    fun applyBroadcast(
        remote: StoreSnapshot,
        broadcastRevision: Long,
        lastAppliedRevision: Long
    ): Pair<StoreSnapshot, Boolean> {
        if (broadcastRevision < 0L) return remote to false
        if (broadcastRevision <= lastAppliedRevision) return remote to false
        return remote.copy(revision = maxOf(remote.revision, broadcastRevision)) to true
    }

    fun coldStartRead(remote: StoreSnapshot, broadcastOverride: StoreSnapshot?): StoreSnapshot {
        // Cold start must read remote; broadcast extras are non-authoritative cache only.
        return remote
    }

    fun endToEnd(
        local: StoreSnapshot,
        remoteBefore: StoreSnapshot,
        serviceAvailable: Boolean,
        lastAppliedRevision: Long
    ): PropagationResult {
        val revision = nextRevision(maxOf(local.revision, remoteBefore.revision, lastAppliedRevision))
        val localAtCommit = local.copy(revision = revision)
        val (remote, committed) = mirrorLocalToRemote(localAtCommit, remoteBefore, serviceAvailable)
        val (afterBroadcast, applied) = if (committed) {
            applyBroadcast(remote, revision, lastAppliedRevision)
        } else {
            remote to false
        }
        val cold = coldStartRead(afterBroadcast, broadcastOverride = afterBroadcast)
        return PropagationResult(
            remote = afterBroadcast,
            broadcastRevision = revision,
            coldStart = cold,
            remoteCommitted = committed,
            applied = applied && committed
        )
    }
}
