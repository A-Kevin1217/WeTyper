package com.kevcore.wetyper

import java.util.IdentityHashMap

/**
 * Single compare-and-set owner for expanded-candidate background/outline mutations.
 * Identity, rather than Drawable equality, is intentional: host replacement drawables must win.
 */
internal class ExpandedCandidateVisualLeasePolicy<V : Any, B : Any, R : Any>(
    private val readBackground: (V) -> B?,
    private val writeBackground: (V, B?) -> Unit,
    private val readClipToOutline: (V) -> Boolean,
    private val writeClipToOutline: (V, Boolean) -> Unit
) {
    data class Counts(val backgrounds: Int, val clips: Int, val leases: Int)

    private data class Lease<B : Any, R : Any>(
        val root: Any,
        val region: R,
        val originalBackground: B?,
        val originalClip: Boolean,
        var appliedBackground: B,
        var appliedClip: Boolean,
        var clipWritten: Boolean
    )

    private val leases = IdentityHashMap<V, Lease<B, R>>()

    @Synchronized
    fun apply(view: V, root: Any, region: R, background: B, clipToOutline: Boolean? = null): Counts {
        var lease = leases[view]
        val sameClaim = lease != null && lease.root === root && lease.region == region
        val moduleStateStillPresent = lease != null &&
            readBackground(view) === lease.appliedBackground &&
            (!lease.clipWritten || readClipToOutline(view) == lease.appliedClip)
        if (!sameClaim || !moduleStateStillPresent) {
            if (lease != null) restoreLocked(view, lease)
            lease = Lease(
                root = root,
                region = region,
                originalBackground = readBackground(view),
                originalClip = readClipToOutline(view),
                appliedBackground = background,
                appliedClip = clipToOutline ?: readClipToOutline(view),
                clipWritten = clipToOutline != null
            )
            leases[view] = lease
        } else {
            lease.appliedBackground = background
            if (clipToOutline != null) {
                lease.appliedClip = clipToOutline
                lease.clipWritten = true
            }
        }
        writeBackground(view, background)
        clipToOutline?.let { writeClipToOutline(view, it) }
        return Counts(backgrounds = 1, clips = if (clipToOutline != null) 1 else 0, leases = leases.size)
    }

    @Synchronized
    fun restore(view: V): Counts {
        val lease = leases.remove(view) ?: return Counts(0, 0, leases.size)
        val restored = restoreLocked(view, lease)
        return Counts(restored.first, restored.second, leases.size)
    }

    @Synchronized
    fun restoreRoot(root: Any): Counts {
        var backgrounds = 0
        var clips = 0
        val targets = leases.entries.filter { it.value.root === root }.map { it.key }
        targets.forEach { view ->
            val lease = leases.remove(view) ?: return@forEach
            val restored = restoreLocked(view, lease)
            backgrounds += restored.first
            clips += restored.second
        }
        return Counts(backgrounds, clips, leases.size)
    }

    @Synchronized
    fun restoreAll(): Counts {
        var backgrounds = 0
        var clips = 0
        val snapshot = leases.entries.map { it.key to it.value }
        leases.clear()
        snapshot.forEach { (view, lease) ->
            val restored = restoreLocked(view, lease)
            backgrounds += restored.first
            clips += restored.second
        }
        return Counts(backgrounds, clips, 0)
    }

    @Synchronized fun size(): Int = leases.size

    private fun restoreLocked(view: V, lease: Lease<B, R>): Pair<Int, Int> {
        var backgrounds = 0
        var clips = 0
        if (readBackground(view) === lease.appliedBackground) {
            writeBackground(view, lease.originalBackground)
            backgrounds++
        }
        if (lease.clipWritten && readClipToOutline(view) == lease.appliedClip) {
            writeClipToOutline(view, lease.originalClip)
            clips++
        }
        return backgrounds to clips
    }
}
