package com.kevcore.wetyper

/** Pure retention policy for persistent debug log archives. */
internal object DebugLogRetentionPolicy {
    const val UNLIMITED_MB = 0
    val choicesMb = intArrayOf(16, 32, 64, 128, 256, UNLIMITED_MB)

    fun sanitizeMaxMb(value: Int): Int = if (value == UNLIMITED_MB) UNLIMITED_MB else choicesMb
        .filter { it > 0 }
        .minByOrNull { kotlin.math.abs(it - value.coerceAtLeast(1)) }
        ?: 64

    fun label(value: Int): String = if (sanitizeMaxMb(value) == UNLIMITED_MB) "无上限" else "${sanitizeMaxMb(value)} MB"

    /** Returns oldest-first archive names to delete after a new archive was published. */
    fun archivesToDelete(archivesOldestFirst: List<Pair<String, Long>>, maxMb: Int): List<String> {
        val safe = sanitizeMaxMb(maxMb)
        if (safe == UNLIMITED_MB) return emptyList()
        val limit = safe * 1024L * 1024L
        var total = archivesOldestFirst.sumOf { it.second.coerceAtLeast(0L) }
        val result = mutableListOf<String>()
        for ((name, size) in archivesOldestFirst) {
            if (total <= limit) break
            result += name
            total -= size.coerceAtLeast(0L)
        }
        return result
    }
}
