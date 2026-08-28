package com.kevcore.wetyper

import kotlin.math.roundToInt

/** Pure responsive constraints for the settings shell, based on usable window width. */
internal object SettingsTabletLayoutPolicy {
    const val MEDIUM_WINDOW_MIN_WIDTH_DP = 600
    const val TWO_PANE_MIN_WIDTH_DP = 720
    const val LANDSCAPE_TWO_PANE_MIN_WIDTH_DP = 600
    const val WIDE_WINDOW_MIN_WIDTH_DP = 1200
    const val TABLET_CONTENT_MAX_WIDTH_DP = 4096
    const val TABLET_HEADER_MAX_WIDTH_DP = 4096
    const val READING_CONTENT_MAX_WIDTH_DP = 1120
    const val TABLET_BOTTOM_BAR_MAX_WIDTH_DP = 560
    const val TABLET_PANE_GAP_DP = 14
    const val MODULE_DETAILS_CONTENT_MAX_WIDTH_DP = 1280
    const val MODULE_DETAILS_TWO_PANE_MIN_WIDTH_DP = 720
    const val MODULE_DETAILS_MIN_PANE_WIDTH_DP = 320
    const val MODULE_DETAILS_COMPACT_HEIGHT_DP = 520
    const val MODULE_DETAILS_HERO_TOP_SPACING_DP = 10
    const val MODULE_DETAILS_COMPACT_HERO_TOP_SPACING_DP = 4
    const val DETAIL_DRAWER_MIN_WIDTH_DP = 360
    const val DETAIL_DRAWER_MAX_WIDTH_DP = 560

    fun isMediumOrLarger(widthDp: Int): Boolean = widthDp >= MEDIUM_WINDOW_MIN_WIDTH_DP

    fun usesDetailDrawer(widthDp: Int): Boolean =
        widthDp >= MEDIUM_WINDOW_MIN_WIDTH_DP

    fun detailDrawerWidthDp(widthDp: Int): Int =
        (widthDp * 0.60f)
            .roundToInt()
            .coerceIn(DETAIL_DRAWER_MIN_WIDTH_DP, DETAIL_DRAWER_MAX_WIDTH_DP)

    /** Foldables and large portrait windows qualify exactly like landscape windows. */
    fun usesTwoPane(widthDp: Int, heightDp: Int): Boolean =
        widthDp >= TWO_PANE_MIN_WIDTH_DP ||
            (widthDp > heightDp && widthDp >= LANDSCAPE_TWO_PANE_MIN_WIDTH_DP)

    /** Appearance cards need a symmetric pair on phone landscape as well as tablets. */
    fun usesAppearanceLandscapePair(widthDp: Int, heightDp: Int): Boolean =
        widthDp > heightDp && widthDp >= 480

    fun appearancePaneGapDp(totalWidthDp: Int): Int =
        if (totalWidthDp < TWO_PANE_MIN_WIDTH_DP) 10 else TABLET_PANE_GAP_DP

    fun twoPaneGapDp(totalWidthDp: Int): Int =
        if (totalWidthDp < TWO_PANE_MIN_WIDTH_DP) 10 else TABLET_PANE_GAP_DP

    fun appearanceActionsStacked(paneWidthDp: Int): Boolean = paneWidthDp < 340

    fun horizontalGutterDp(widthDp: Int): Int = when {
        widthDp >= WIDE_WINDOW_MIN_WIDTH_DP -> 8
        widthDp >= TWO_PANE_MIN_WIDTH_DP -> 6
        widthDp >= MEDIUM_WINDOW_MIN_WIDTH_DP -> 4
        else -> 0
    }

    fun pageHorizontalPaddingDp(widthDp: Int): Int = when {
        widthDp >= WIDE_WINDOW_MIN_WIDTH_DP -> 6
        widthDp >= TWO_PANE_MIN_WIDTH_DP -> 6
        widthDp >= MEDIUM_WINDOW_MIN_WIDTH_DP -> 4
        else -> 4
    }

    fun listVerticalSpacingDp(widthDp: Int): Int =
        if (widthDp >= TWO_PANE_MIN_WIDTH_DP) 14 else 12

    fun bottomContentPaddingDp(widthDp: Int): Int =
        if (widthDp >= TWO_PANE_MIN_WIDTH_DP) 144 else 132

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
            (widthDp - 32).coerceAtLeast(1).coerceAtMost(TABLET_BOTTOM_BAR_MAX_WIDTH_DP)
        } else {
            (widthDp - 32).coerceAtLeast(1).coerceAtMost(480)
        }

    fun moduleDetailsContentWidthDp(widthDp: Int): Int =
        widthDp.coerceAtLeast(1).coerceAtMost(MODULE_DETAILS_CONTENT_MAX_WIDTH_DP)

    fun moduleDetailsHorizontalPaddingDp(widthDp: Int): Int = when {
        widthDp < 360 -> 14
        widthDp < MODULE_DETAILS_TWO_PANE_MIN_WIDTH_DP -> 18
        widthDp < WIDE_WINDOW_MIN_WIDTH_DP -> 20
        else -> 24
    }

    fun moduleDetailsPaneGapDp(widthDp: Int): Int = when {
        widthDp < 840 -> 8
        widthDp < WIDE_WINDOW_MIN_WIDTH_DP -> 16
        else -> 20
    }

    fun moduleDetailsPaneWidthDp(widthDp: Int): Int {
        val contentWidth = moduleDetailsContentWidthDp(widthDp)
        val horizontalPadding = moduleDetailsHorizontalPaddingDp(contentWidth)
        val gap = moduleDetailsPaneGapDp(contentWidth)
        return ((contentWidth - horizontalPadding * 2 - gap) / 2).coerceAtLeast(1)
    }

    /**
     * Text-heavy module details only split when both panes keep a readable minimum width.
     * Large portrait windows opt in at 720dp; landscape may opt in slightly earlier when its
     * actual pane width is already sufficient.
     */
    fun usesModuleDetailsTwoPane(widthDp: Int, heightDp: Int): Boolean {
        val paneWidth = moduleDetailsPaneWidthDp(widthDp)
        val orientationEligible =
            widthDp >= MODULE_DETAILS_TWO_PANE_MIN_WIDTH_DP || widthDp > heightDp
        return orientationEligible && paneWidth >= MODULE_DETAILS_MIN_PANE_WIDTH_DP
    }

    fun usesCompactModuleDetailsHero(heightDp: Int): Boolean =
        heightDp < MODULE_DETAILS_COMPACT_HEIGHT_DP

    fun moduleDetailsHeroTopSpacingDp(heightDp: Int): Int =
        if (usesCompactModuleDetailsHero(heightDp)) {
            MODULE_DETAILS_COMPACT_HERO_TOP_SPACING_DP
        } else {
            MODULE_DETAILS_HERO_TOP_SPACING_DP
        }
}
