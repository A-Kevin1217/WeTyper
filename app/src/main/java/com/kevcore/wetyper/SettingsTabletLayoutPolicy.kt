package com.kevcore.wetyper

/** Pure responsive constraints for the settings shell, based on usable window width. */
internal object SettingsTabletLayoutPolicy {
    const val MEDIUM_WINDOW_MIN_WIDTH_DP = 600
    const val TWO_PANE_MIN_WIDTH_DP = 720
    const val LANDSCAPE_TWO_PANE_MIN_WIDTH_DP = 600
    const val WIDE_WINDOW_MIN_WIDTH_DP = 1200
    const val TABLET_CONTENT_MAX_WIDTH_DP = 1680
    const val TABLET_HEADER_MAX_WIDTH_DP = 1560
    const val READING_CONTENT_MAX_WIDTH_DP = 1120
    const val TABLET_BOTTOM_BAR_MAX_WIDTH_DP = 560
    const val TABLET_PANE_GAP_DP = 18

    fun isMediumOrLarger(widthDp: Int): Boolean = widthDp >= MEDIUM_WINDOW_MIN_WIDTH_DP

    /** Foldables and large portrait windows qualify exactly like landscape windows. */
    fun usesTwoPane(widthDp: Int, heightDp: Int): Boolean =
        widthDp >= TWO_PANE_MIN_WIDTH_DP ||
            (widthDp > heightDp && widthDp >= LANDSCAPE_TWO_PANE_MIN_WIDTH_DP)

    /** Appearance cards need a symmetric pair on phone landscape as well as tablets. */
    fun usesAppearanceLandscapePair(widthDp: Int, heightDp: Int): Boolean =
        widthDp > heightDp && widthDp >= 480

    fun appearancePaneGapDp(totalWidthDp: Int): Int =
        if (totalWidthDp < TWO_PANE_MIN_WIDTH_DP) 12 else TABLET_PANE_GAP_DP

    fun appearanceActionsStacked(paneWidthDp: Int): Boolean = paneWidthDp < 340

    fun horizontalGutterDp(widthDp: Int): Int = when {
        widthDp >= WIDE_WINDOW_MIN_WIDTH_DP -> 28
        widthDp >= TWO_PANE_MIN_WIDTH_DP -> 20
        widthDp >= MEDIUM_WINDOW_MIN_WIDTH_DP -> 16
        else -> 0
    }

    fun contentWidthDp(widthDp: Int): Int =
        (widthDp - horizontalGutterDp(widthDp) * 2)
            .coerceAtLeast(1)
            .coerceAtMost(TABLET_CONTENT_MAX_WIDTH_DP)

    fun headerWidthDp(widthDp: Int): Int =
        contentWidthDp(widthDp).coerceAtMost(TABLET_HEADER_MAX_WIDTH_DP)

    /** Keeps text-heavy single-column pages readable without shrinking the wide shell. */
    fun readingContentWidthDp(widthDp: Int): Int =
        contentWidthDp(widthDp).coerceAtMost(READING_CONTENT_MAX_WIDTH_DP)

    fun bottomBarWidthDp(widthDp: Int): Int =
        if (widthDp >= TWO_PANE_MIN_WIDTH_DP) {
            TABLET_BOTTOM_BAR_MAX_WIDTH_DP.coerceAtMost(widthDp - 48)
        } else {
            480.coerceAtMost(widthDp - 32)
        }
}
