package com.kevcore.wetyper

/** Pure navigation rules for the settings screen's mutually exclusive content pages. */
internal object SettingsPageNavigationPolicy {
    const val PAGE_COUNT = 4
    const val HOME_PAGE = 0

    fun normalize(page: Int): Int = page.coerceIn(0, PAGE_COUNT - 1)

    fun visiblePages(selectedPage: Int): Set<Int> = setOf(normalize(selectedPage))

    fun pageAfterBack(selectedPage: Int): Int =
        if (normalize(selectedPage) == HOME_PAGE) HOME_PAGE else HOME_PAGE

    data class PageState(val page: Int, val expandedKeys: Set<String>, val firstVisibleItem: Int, val scrollOffset: Int)

    fun restoreAfterSubpage(previous: PageState): PageState = previous.copy(
        page = normalize(previous.page),
        firstVisibleItem = previous.firstVisibleItem.coerceAtLeast(0),
        scrollOffset = previous.scrollOffset.coerceAtLeast(0)
    )
}
