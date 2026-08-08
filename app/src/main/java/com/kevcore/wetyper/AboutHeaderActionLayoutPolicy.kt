package com.kevcore.wetyper

internal object AboutHeaderActionLayoutPolicy {
    const val ACTION_COUNT = 3
    const val MIN_ACTION_WIDTH_DP = 56
    const val ACTION_GAP_DP = 4

    val minimumSingleRowWidthDp: Int
        get() = ACTION_COUNT * MIN_ACTION_WIDTH_DP + (ACTION_COUNT - 1) * ACTION_GAP_DP

    /** Actions remain a single header-owned row; labels scale within equal-width cells. */
    fun itemWidthDp(availableWidthDp: Int): Int =
        ((availableWidthDp - (ACTION_COUNT - 1) * ACTION_GAP_DP) / ACTION_COUNT).coerceAtLeast(1)
}
