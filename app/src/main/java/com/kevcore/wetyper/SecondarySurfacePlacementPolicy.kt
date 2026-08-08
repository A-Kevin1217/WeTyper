package com.kevcore.wetyper

import kotlin.math.max
import kotlin.math.min

internal object SecondarySurfacePlacementPolicy {
    enum class ContentKind { ShortChoice, ComplexForm, LongList, DangerousConfirmation, ColorEditor }
    enum class Presentation { AnchoredPopover, CenteredModal }
    enum class Direction { Above, Below }

    data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = (right - left).coerceAtLeast(0)
        val height: Int get() = (bottom - top).coerceAtLeast(0)
    }

    data class Placement(
        val presentation: Presentation,
        val direction: Direction,
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int
    )

    fun decide(
        kind: ContentKind,
        anchor: Bounds?,
        viewportWidth: Int,
        viewportHeight: Int,
        desiredWidth: Int,
        desiredHeight: Int,
        edgeMargin: Int,
        topInset: Int,
        bottomInset: Int,
        narrowWidthThreshold: Int,
        maxAnchoredHeight: Int
    ): Placement {
        val safeTop = topInset + edgeMargin
        val safeBottom = viewportHeight - bottomInset - edgeMargin
        val clampedWidth = min(desiredWidth, (viewportWidth - edgeMargin * 2).coerceAtLeast(0))
        val clampedHeight = min(desiredHeight, (safeBottom - safeTop).coerceAtLeast(0))
        val modal = kind != ContentKind.ShortChoice || anchor == null ||
            viewportWidth < narrowWidthThreshold || desiredHeight > maxAnchoredHeight
        if (modal) {
            return Placement(
                Presentation.CenteredModal,
                Direction.Below,
                ((viewportWidth - clampedWidth) / 2).coerceAtLeast(edgeMargin),
                (safeTop + (safeBottom - safeTop - clampedHeight) / 2).coerceAtLeast(safeTop),
                clampedWidth,
                clampedHeight
            )
        }

        val below = safeBottom - anchor.bottom
        val above = anchor.top - safeTop
        val direction = if (below >= desiredHeight || below >= above) Direction.Below else Direction.Above
        val available = if (direction == Direction.Below) below else above
        if (available < desiredHeight) {
            return decide(
                ContentKind.LongList, anchor, viewportWidth, viewportHeight, desiredWidth,
                desiredHeight, edgeMargin, topInset, bottomInset, narrowWidthThreshold, maxAnchoredHeight
            )
        }
        val left = (anchor.left + (anchor.width - clampedWidth) / 2)
            .coerceIn(edgeMargin, max(edgeMargin, viewportWidth - edgeMargin - clampedWidth))
        val top = if (direction == Direction.Below) anchor.bottom else anchor.top - desiredHeight
        return Placement(
            Presentation.AnchoredPopover,
            direction,
            left,
            top.coerceIn(safeTop, max(safeTop, safeBottom - clampedHeight)),
            clampedWidth,
            clampedHeight
        )
    }
}
