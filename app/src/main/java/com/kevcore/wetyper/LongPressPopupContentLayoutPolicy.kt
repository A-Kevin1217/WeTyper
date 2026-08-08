package com.kevcore.wetyper

/**
 * Direction-aware long-press symbol list layout.
 *
 * Host WeType keeps the primary/default symbol next to the pressed key and grows the remaining
 * symbols away from that key. The module must mirror only the *visual* order; logical indices,
 * hit testing and commit still return the host's original symbols.
 */
data class LongPressPopupContentLayout(
    val visualOrder: List<Int>,
    val logicalToVisual: IntArray,
    val visualToLogical: IntArray,
    val defaultVisualIndex: Int,
    val columns: Int,
    val rows: Int,
    val direction: LongPressPopupDirection
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LongPressPopupContentLayout) return false
        return visualOrder == other.visualOrder &&
            logicalToVisual.contentEquals(other.logicalToVisual) &&
            visualToLogical.contentEquals(other.visualToLogical) &&
            defaultVisualIndex == other.defaultVisualIndex &&
            columns == other.columns &&
            rows == other.rows &&
            direction == other.direction
    }

    override fun hashCode(): Int {
        var result = visualOrder.hashCode()
        result = 31 * result + logicalToVisual.contentHashCode()
        result = 31 * result + visualToLogical.contentHashCode()
        result = 31 * result + defaultVisualIndex
        result = 31 * result + columns
        result = 31 * result + rows
        result = 31 * result + direction.hashCode()
        return result
    }
}

object LongPressPopupContentLayoutPolicy {
    /**
     * @param itemCount host logical item count (index 0 is the preferred/default symbol)
     * @param columns measured column capacity after bounds placement
     * @param direction popup expansion direction relative to the anchor key
     * @param defaultLogicalIndex host preferred symbol (usually 0)
     * @param hostVisualOrder optional host-provided visual order; when present it wins
     */
    fun layout(
        itemCount: Int,
        columns: Int,
        direction: LongPressPopupDirection,
        defaultLogicalIndex: Int = 0,
        hostVisualOrder: List<Int>? = null
    ): LongPressPopupContentLayout {
        val count = itemCount.coerceAtLeast(0)
        val cols = columns.coerceAtLeast(1)
        val rows = if (count == 0) 0 else ((count + cols - 1) / cols).coerceAtLeast(1)
        val defaultLogical = defaultLogicalIndex.coerceIn(0, (count - 1).coerceAtLeast(0))

        val visualOrder = when {
            count == 0 -> emptyList()
            hostVisualOrder != null && hostVisualOrder.size == count &&
                hostVisualOrder.toSet() == (0 until count).toSet() -> hostVisualOrder
            direction == LongPressPopupDirection.Right -> (0 until count).toList()
            else -> buildLeftExpandingOrder(count, cols, rows)
        }

        val logicalToVisual = IntArray(count) { -1 }
        val visualToLogical = IntArray(count) { -1 }
        visualOrder.forEachIndexed { visual, logical ->
            logicalToVisual[logical] = visual
            visualToLogical[visual] = logical
        }
        val defaultVisual = if (count == 0) 0 else logicalToVisual[defaultLogical].coerceAtLeast(0)
        return LongPressPopupContentLayout(
            visualOrder = visualOrder,
            logicalToVisual = logicalToVisual,
            visualToLogical = visualToLogical,
            defaultVisualIndex = defaultVisual,
            columns = cols,
            rows = rows,
            direction = direction
        )
    }

    /**
     * Convert a visual hit index (row-major left→right, top→bottom in the popup frame) back to
     * the host logical symbol index.
     */
    fun logicalIndexAtVisual(layout: LongPressPopupContentLayout, visualIndex: Int): Int {
        if (layout.visualToLogical.isEmpty()) return -1
        if (visualIndex !in layout.visualToLogical.indices) return -1
        return layout.visualToLogical[visualIndex]
    }

    /**
     * Hit-test using local popup coordinates. Cell size is uniform; incomplete last rows stay
     * packed against the anchor side (right for Left direction, left for Right).
     */
    fun hitLogicalIndex(
        layout: LongPressPopupContentLayout,
        localX: Float,
        localY: Float,
        popupWidth: Float,
        popupHeight: Float
    ): Int {
        if (layout.visualOrder.isEmpty() || popupWidth <= 0f || popupHeight <= 0f) return -1
        val cols = layout.columns.coerceAtLeast(1)
        val rows = layout.rows.coerceAtLeast(1)
        val cellW = popupWidth / cols
        val cellH = popupHeight / rows
        val col = (localX / cellW).toInt().coerceIn(0, cols - 1)
        val row = (localY / cellH).toInt().coerceIn(0, rows - 1)
        val rowStart = row * cols
        val remaining = layout.visualOrder.size - rowStart
        if (remaining <= 0) return -1
        val rowCount = remaining.coerceAtMost(cols)
        val visualInRow = when (layout.direction) {
            LongPressPopupDirection.Left -> {
                // Incomplete last row is right-aligned toward the anchor key.
                val leadingEmpty = cols - rowCount
                val visualCol = col - leadingEmpty
                if (visualCol !in 0 until rowCount) return -1
                visualCol
            }
            LongPressPopupDirection.Right -> {
                if (col !in 0 until rowCount) return -1
                col
            }
        }
        return logicalIndexAtVisual(layout, rowStart + visualInRow)
    }

    /**
     * Left expansion: logical[0] sits at the visual right of the first row (against the key),
     * then items fill leftward; subsequent rows repeat the same right-first packing.
     */
    private fun buildLeftExpandingOrder(count: Int, cols: Int, rows: Int): List<Int> {
        // Produce left→right visual order for filled cells. Each row is right-aligned so the
        // preferred logical item (0, cols, 2*cols, ...) sits against the anchor on the right.
        val order = ArrayList<Int>(count)
        var logical = 0
        for (row in 0 until rows) {
            val remaining = count - logical
            val rowCount = remaining.coerceAtMost(cols)
            val rowLogical = (0 until rowCount).map { logical + it }
            // Right-first assignment: reverse so logical0 is rightmost in the packed row.
            order.addAll(rowLogical.asReversed())
            logical += rowCount
        }
        return order
    }
}

