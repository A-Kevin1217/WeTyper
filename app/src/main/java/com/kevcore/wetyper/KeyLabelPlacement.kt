package com.kevcore.wetyper

import kotlin.math.max
import kotlin.math.min

data class LabelInkBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class LabelPlacement(val drawX: Float, val baseline: Float)

internal fun placeUpLabelInkInsideKey(
    keyLeft: Float,
    keyTop: Float,
    keyRight: Float,
    keyBottom: Float,
    ink: LabelInkBounds,
    requestedOffsetX: Float,
    requestedOffsetY: Float,
    landscape: Boolean
): LabelPlacement {
    val anchorX = (keyLeft + keyRight) / 2f - (ink.left + ink.right) / 2f
    val targetInkCenterY = keyTop + (keyBottom - keyTop) * if (landscape) .30f else .26f
    val anchorBaseline = targetInkCenterY - (ink.top + ink.bottom) / 2f
    return clampLabelInkInsideKey(
        keyLeft, keyTop, keyRight, keyBottom, ink,
        anchorX + requestedOffsetX,
        anchorBaseline + requestedOffsetY
    )
}

internal fun clampLabelInkInsideKey(
    keyLeft: Float,
    keyTop: Float,
    keyRight: Float,
    keyBottom: Float,
    ink: LabelInkBounds,
    requestedDrawX: Float,
    requestedBaseline: Float
): LabelPlacement {
    val minX = keyLeft - ink.left
    val maxX = keyRight - ink.right
    val minBaseline = keyTop - ink.top
    val maxBaseline = keyBottom - ink.bottom
    return LabelPlacement(
        drawX = requestedDrawX.coerceIn(min(minX, maxX), max(minX, maxX)),
        baseline = requestedBaseline.coerceIn(min(minBaseline, maxBaseline), max(minBaseline, maxBaseline))
    )
}

internal fun placeLabelInkInsideKey(
    keyLeft: Float,
    keyTop: Float,
    keyRight: Float,
    keyBottom: Float,
    ink: LabelInkBounds,
    requestedOffsetX: Float,
    requestedOffsetY: Float
): LabelPlacement {
    val anchorX = (keyLeft + keyRight) / 2f - (ink.left + ink.right) / 2f
    // Zero offset follows host secondary/down-hint semantics: centered in the lower content
    // region, not centered over the primary glyph. Callers pass true local-canvas key bounds.
    // Leave a little more air below the primary key glyph at the default position.
    val targetInkCenterY = keyTop + (keyBottom - keyTop) * .85f
    val anchorBaseline = targetInkCenterY - (ink.top + ink.bottom) / 2f
    return clampLabelInkInsideKey(
        keyLeft, keyTop, keyRight, keyBottom, ink,
        anchorX + requestedOffsetX,
        anchorBaseline + requestedOffsetY
    )
}

internal fun placeDownLabelInkInsideKey(
    keyLeft: Float,
    keyTop: Float,
    keyRight: Float,
    keyBottom: Float,
    ink: LabelInkBounds,
    requestedOffsetX: Float,
    requestedOffsetY: Float
): LabelPlacement {
    val anchorX = (keyLeft + keyRight) / 2f - (ink.left + ink.right) / 2f
    // Down labels are visually centered in the lower content band, not pinned to the key bottom.
    val targetInkCenterY = keyTop + (keyBottom - keyTop) * .82f
    val anchorBaseline = targetInkCenterY - (ink.top + ink.bottom) / 2f
    return clampLabelInkInsideKey(
        keyLeft, keyTop, keyRight, keyBottom, ink,
        anchorX + requestedOffsetX,
        anchorBaseline + requestedOffsetY
    )
}
