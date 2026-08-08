package com.kevcore.wetyper

/** Pure geometry for the floating settings bottom-bar indicator. */
internal object SettingsBottomBarIndicatorPolicy {
    data class Geometry(
        val leftPx: Float,
        val widthPx: Float,
        val centerPx: Float,
        val rightPx: Float
    )

    fun geometry(
        containerWidthPx: Float,
        horizontalPaddingPx: Float,
        itemCount: Int,
        selectedPosition: Float,
        isLtr: Boolean
    ): Geometry {
        if (itemCount <= 0 || containerWidthPx <= 0f) return Geometry(0f, 0f, 0f, 0f)
        val itemWidth = itemWidthPx(containerWidthPx, horizontalPaddingPx, itemCount)
        val left = leftPx(containerWidthPx, horizontalPaddingPx, itemCount, selectedPosition, isLtr)
        return Geometry(
            leftPx = left,
            widthPx = itemWidth,
            centerPx = left + itemWidth / 2f,
            rightPx = left + itemWidth
        )
    }

    fun itemWidthPx(containerWidthPx: Float, horizontalPaddingPx: Float, itemCount: Int): Float {
        if (itemCount <= 0 || containerWidthPx <= 0f) return 0f
        val padding = horizontalPaddingPx.coerceIn(0f, containerWidthPx / 2f)
        return (containerWidthPx - 2f * padding).coerceAtLeast(0f) / itemCount
    }

    /** Allocation-free hot-path used from graphicsLayer while the spring is running. */
    fun leftPx(
        containerWidthPx: Float,
        horizontalPaddingPx: Float,
        itemCount: Int,
        selectedPosition: Float,
        isLtr: Boolean
    ): Float {
        if (itemCount <= 0 || containerWidthPx <= 0f) return 0f
        val padding = horizontalPaddingPx.coerceIn(0f, containerWidthPx / 2f)
        // Inline the stable width calculation here: calling itemWidthPx for every spring frame
        // repeated coercion and arithmetic in the render hot path.
        val itemWidth = (containerWidthPx - 2f * padding).coerceAtLeast(0f) / itemCount
        val clamped = selectedPosition.coerceIn(0f, (itemCount - 1).toFloat())
        val visualPosition = if (isLtr) clamped else (itemCount - 1).toFloat() - clamped
        return padding + visualPosition * itemWidth
    }
}
