package com.kevcore.wetyper

internal object ToolbarHitGeometry {
    /** Half-open rectangles make a shared right/left boundary belong to the adjacent next item. */
    fun containsHalfOpen(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        x: Float,
        y: Float
    ): Boolean = right > left && bottom > top &&
        x >= left && x < right && y >= top && y < bottom

    fun firstRealChildHit(rects: List<FloatArray>, x: Float, y: Float): Int? =
        rects.indexOfFirst { rect ->
            rect.size >= 4 && containsHalfOpen(rect[0], rect[1], rect[2], rect[3], x, y)
        }.takeIf { it >= 0 }
}
