package com.kevcore.wetyper

/**
 * Places the host's default logical symbol into the grid slot nearest the pressed key and keeps
 * visual-slot ↔ logical-index mapping stable after safe-bound clamping.
 */
internal object LongPressPopupAnchorSlotPolicy {
    data class Mapping(
        val anchorColumn: Int,
        val anchorSlot: Int,
        val popupLeft: Int,
        val columns: Int,
        val rows: Int,
        val visualSlots: List<Int?>,
        val logicalToVisual: IntArray,
        val visualToLogical: IntArray
    )

    fun map(
        keyCenterX: Int,
        safeLeft: Int,
        safeRight: Int,
        popupWidth: Int,
        columns: Int,
        itemCount: Int = columns,
        hostDirection: LongPressPopupDirection? = null,
        rtl: Boolean = false
    ): Mapping? {
        if (safeRight <= safeLeft || popupWidth <= 0 || columns <= 0 || itemCount <= 0) return null
        val count = itemCount.coerceAtLeast(1)
        val cols = columns.coerceAtLeast(1)
        val rows = ((count + cols - 1) / cols).coerceAtLeast(1)
        val normalized = ((keyCenterX - safeLeft).toDouble() /
            (safeRight - safeLeft).toDouble()).coerceIn(0.0, 1.0)
        val anchorColumn = when (hostDirection) {
            LongPressPopupDirection.Left -> cols - 1
            LongPressPopupDirection.Right -> 0
            null -> when {
                cols == 1 -> 0
                normalized < 1.0 / 3.0 -> 0
                normalized > 2.0 / 3.0 -> cols - 1
                else -> ((normalized * cols).toInt()).coerceIn(0, cols - 1)
            }
        }.let { if (rtl && hostDirection == null) cols - 1 - it else it }
        val anchorSlot = anchorColumn // default logical item stays in the host/default first row
        val cellWidth = popupWidth.toDouble() / cols
        val rawLeft = (keyCenterX - (anchorColumn + 0.5) * cellWidth).toInt()
        val maxLeft = (safeRight - popupWidth).coerceAtLeast(safeLeft)
        val popupLeft = rawLeft.coerceIn(safeLeft, maxLeft)

        val visualSlots = MutableList<Int?>(rows * cols) { null }
        val logicalToVisual = IntArray(count) { -1 }
        val visualToLogical = IntArray(rows * cols) { -1 }

        fun assign(logical: Int, visual: Int) {
            if (logical !in 0 until count || visual !in visualSlots.indices || visualSlots[visual] != null) return
            visualSlots[visual] = logical
            logicalToVisual[logical] = visual
            visualToLogical[visual] = logical
        }

        // Default item is pinned to the anchor slot. Fill remaining first-row slots away from it,
        // retaining host logical order. Center anchors alternate right/left to avoid crowding one side.
        assign(0, anchorSlot)
        var logical = 1
        val firstRowColumns = fillColumnsAwayFromAnchor(anchorColumn, cols, hostDirection)
        firstRowColumns.forEach { column ->
            if (logical < count) assign(logical++, column)
        }
        for (row in 1 until rows) {
            val rowColumns = fillColumnsAwayFromAnchor(anchorColumn, cols, hostDirection)
            rowColumns.forEach { column ->
                if (logical < count) assign(logical++, row * cols + column)
            }
        }
        return Mapping(
            anchorColumn = anchorColumn,
            anchorSlot = anchorSlot,
            popupLeft = popupLeft,
            columns = cols,
            rows = rows,
            visualSlots = visualSlots,
            logicalToVisual = logicalToVisual,
            visualToLogical = visualToLogical
        )
    }

    private fun fillColumnsAwayFromAnchor(
        anchorColumn: Int,
        columns: Int,
        hostDirection: LongPressPopupDirection?
    ): List<Int> {
        if (columns <= 1) return emptyList()
        return when (hostDirection) {
            LongPressPopupDirection.Left -> (anchorColumn - 1 downTo 0).toList() +
                (anchorColumn + 1 until columns).toList()
            LongPressPopupDirection.Right -> (anchorColumn + 1 until columns).toList() +
                (anchorColumn - 1 downTo 0).toList()
            null -> buildList {
                var distance = 1
                while (size < columns - 1) {
                    val right = anchorColumn + distance
                    val left = anchorColumn - distance
                    if (right < columns) add(right)
                    if (left >= 0) add(left)
                    distance++
                }
            }
        }
    }

    fun visualColumn(
        logicalIndex: Int,
        itemCount: Int,
        columns: Int,
        anchorColumn: Int,
        rtl: Boolean
    ): Int {
        val safeWidth = columns * LongPressPopupPlacementPolicy.MIN_ITEM_PX
        val mapping = map(
            keyCenterX = ((anchorColumn + .5) * LongPressPopupPlacementPolicy.MIN_ITEM_PX).toInt(),
            safeLeft = 0,
            safeRight = safeWidth,
            popupWidth = safeWidth,
            columns = columns,
            itemCount = itemCount,
            rtl = rtl
        ) ?: return -1
        val visual = mapping.logicalToVisual.getOrNull(logicalIndex) ?: return -1
        return if (visual < 0) -1 else visual % columns
    }

    fun logicalIndex(
        row: Int,
        visualColumn: Int,
        itemCount: Int,
        columns: Int,
        anchorColumn: Int,
        rtl: Boolean
    ): Int? {
        if (row < 0 || visualColumn !in 0 until columns) return null
        val safeWidth = columns * LongPressPopupPlacementPolicy.MIN_ITEM_PX
        val mapping = map(
            keyCenterX = ((anchorColumn + .5) * LongPressPopupPlacementPolicy.MIN_ITEM_PX).toInt(),
            safeLeft = 0,
            safeRight = safeWidth,
            popupWidth = safeWidth,
            columns = columns,
            itemCount = itemCount,
            rtl = rtl
        ) ?: return null
        return mapping.visualToLogical.getOrNull(row * columns + visualColumn)
            ?.takeIf { it >= 0 }
    }

    fun hitLogicalIndex(mapping: Mapping, row: Int, column: Int): Int? {
        if (row !in 0 until mapping.rows || column !in 0 until mapping.columns) return null
        return mapping.visualToLogical[row * mapping.columns + column].takeIf { it >= 0 }
    }
}
