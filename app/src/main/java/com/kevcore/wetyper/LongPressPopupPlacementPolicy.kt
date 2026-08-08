package com.kevcore.wetyper

enum class LongPressPopupDirection { Left, Right }
enum class LongPressPopupDirectionSource { Host, KeyHalfFallback }

data class PopupRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    fun contains(other: PopupRect): Boolean = other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom
}

data class LongPressPopupPlacement(
    val bounds: PopupRect,
    val direction: LongPressPopupDirection,
    val preferredDirection: LongPressPopupDirection,
    val directionSource: LongPressPopupDirectionSource,
    val columns: Int,
    val rows: Int
)

/**
 * Preserves the host keyboard's horizontal popup convention: keys on the right open left and
 * keys on the left open right. Long lists wrap into rows while keeping that same direction; there
 * is deliberately no vertical/fallback direction.
 */
object LongPressPopupPlacementPolicy {
    const val MIN_ITEM_PX = 48
    const val GAP_PX = 8

    fun place(
        anchor: PopupRect,
        safe: PopupRect,
        desiredWidth: Int,
        desiredHeight: Int,
        itemCount: Int,
        rtl: Boolean = false,
        hostDirection: LongPressPopupDirection? = null
    ): LongPressPopupPlacement {
        val availableWidth = safe.width.coerceAtLeast(MIN_ITEM_PX)
        val availableHeight = safe.height.coerceAtLeast(MIN_ITEM_PX)
        val leftSpace = (anchor.left - safe.left - GAP_PX).coerceAtLeast(0)
        val rightSpace = (safe.right - anchor.right - GAP_PX).coerceAtLeast(0)
        val safeCenter = safe.left + safe.width / 2
        val anchorCenter = anchor.left + anchor.width / 2
        // Prefer the host's real long-press expansion direction. Only fall back to keyboard-half
        // inference when the host exposes no direction signal.
        val fallbackDirection = if (anchorCenter >= safeCenter) LongPressPopupDirection.Left
            else LongPressPopupDirection.Right
        val preferredDirection = hostDirection ?: fallbackDirection
        val directionSource = if (hostDirection != null) LongPressPopupDirectionSource.Host
            else LongPressPopupDirectionSource.KeyHalfFallback
        val preferredSpace = if (preferredDirection == LongPressPopupDirection.Left) leftSpace else rightSpace
        val direction = preferredDirection
        val directionalWidth = preferredSpace.coerceAtLeast(MIN_ITEM_PX).coerceAtMost(availableWidth)
        val width = desiredWidth.coerceIn(MIN_ITEM_PX, directionalWidth)
        val columns = (width / MIN_ITEM_PX).coerceAtLeast(1).coerceAtMost(itemCount.coerceAtLeast(1))
        val rows = ((itemCount.coerceAtLeast(1) + columns - 1) / columns).coerceAtLeast(1)
        val wrappedHeight = maxOf(desiredHeight, rows * MIN_ITEM_PX)
        val height = wrappedHeight.coerceIn(MIN_ITEM_PX, availableHeight)
        val rawLeft = if (direction == LongPressPopupDirection.Left) {
            anchor.left - GAP_PX - width
        } else {
            anchor.right + GAP_PX
        }
        val rawTop = anchor.top + (anchor.height - height) / 2
        val x = rawLeft.coerceIn(safe.left, safe.right - width)
        val y = rawTop.coerceIn(safe.top, safe.bottom - height)
        return LongPressPopupPlacement(
            PopupRect(x, y, x + width, y + height),
            direction,
            preferredDirection,
            directionSource,
            columns,
            rows
        )
    }
}
