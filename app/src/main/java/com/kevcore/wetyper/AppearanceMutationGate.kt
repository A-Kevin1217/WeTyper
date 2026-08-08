package com.kevcore.wetyper

/**
 * Single runtime gate for color / drawable / logo / font / window / panel / toolbar /
 * candidate / key appearance mutations. MIUI bottom unlock may stay independent, but any
 * color beautification must pass this gate on every mutation — not only at hook install.
 */
internal object AppearanceMutationGate {
    data class Decision(
        val mutate: Boolean,
        val clearCaches: Boolean,
        val invalidateLiveViews: Boolean
    )

    data class HostOriginalSnapshot(
        val visibility: Int? = null,
        val alpha: Float? = null,
        val background: Any? = null,
        val colorFilter: Any? = null,
        val textColor: Int? = null,
        val imageDrawable: Any? = null
    )

    private val restoreRegistry = LinkedHashMap<String, () -> Unit>()
    private val originalSnapshots = LinkedHashMap<String, HostOriginalSnapshot>()

    fun decide(enabled: Boolean, miuiUnlockOnly: Boolean = false): Decision = when {
        miuiUnlockOnly -> Decision(mutate = true, clearCaches = false, invalidateLiveViews = false)
        enabled -> Decision(mutate = true, clearCaches = false, invalidateLiveViews = false)
        else -> Decision(mutate = false, clearCaches = true, invalidateLiveViews = true)
    }

    fun allowsMutation(enabled: Boolean): Boolean = decide(enabled).mutate

    fun <T> value(enabled: Boolean, hostOriginal: T, mutated: () -> T): T =
        if (enabled) mutated() else hostOriginal

    fun registerRestore(token: String, restore: () -> Unit) {
        restoreRegistry[token] = restore
    }

    fun rememberOriginal(token: String, snapshot: HostOriginalSnapshot) {
        originalSnapshots.putIfAbsent(token, snapshot)
    }

    fun original(token: String): HostOriginalSnapshot? = originalSnapshots[token]

    fun clearOriginal(token: String) {
        originalSnapshots.remove(token)
    }

    /**
     * When appearance is disabled or reloaded to false, restore every registered host original
     * and drop mutated drawable/live-view state. Callers still need to invalidate/recreate
     * views they own after this returns.
     */
    fun restoreAllHostOriginals(): Int {
        val count = restoreRegistry.size
        restoreRegistry.values.toList().forEach { action ->
            runCatching { action.invoke() }
        }
        restoreRegistry.clear()
        originalSnapshots.clear()
        return count
    }

    fun registeredRestoreCount(): Int = restoreRegistry.size

    fun resetForTests() {
        restoreRegistry.clear()
        originalSnapshots.clear()
    }
}
