package com.kevcore.wetyper

internal data class PunctuationLineMetrics(val ascent: Float, val descent: Float) {
    val height: Float get() = descent - ascent
}

internal data class TwoLinePunctuationPositions(
    val centerX: Float,
    val periodBaseline: Float,
    val commaBaseline: Float
)

internal data class PunctuationGlyphInkMetrics(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
}

internal data class TwoLinePunctuationInkPositions(
    val periodDrawX: Float,
    val commaDrawX: Float,
    val periodBaseline: Float,
    val commaBaseline: Float
)

/** Centers the actual visible glyph ink, not the font advance box or nominal baseline. */
internal fun layoutTwoLinePunctuationInk(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    period: PunctuationGlyphInkMetrics,
    comma: PunctuationGlyphInkMetrics,
    requestedGap: Float
): TwoLinePunctuationInkPositions {
    val keyCenterX = (left + right) / 2f
    val availableHeight = (bottom - top).coerceAtLeast(1f)
    val gap = requestedGap.coerceIn(
        0f,
        (availableHeight - period.height - comma.height).coerceAtLeast(0f)
    )
    val blockHeight = (period.height + gap + comma.height).coerceAtMost(availableHeight)
    val blockTop = top + (availableHeight - blockHeight) / 2f
    val periodBaseline = blockTop - period.top
    val commaBaseline = blockTop + period.height + gap - comma.top
    return TwoLinePunctuationInkPositions(
        periodDrawX = keyCenterX - period.centerX,
        commaDrawX = keyCenterX - comma.centerX,
        periodBaseline = periodBaseline,
        commaBaseline = commaBaseline
    )
}

/** Places 。 above ， as one vertically centered block inside the current key bounds. */
internal fun layoutTwoLinePunctuation(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    period: PunctuationLineMetrics,
    comma: PunctuationLineMetrics,
    requestedGap: Float
): TwoLinePunctuationPositions {
    val width = (right - left).coerceAtLeast(1f)
    val height = (bottom - top).coerceAtLeast(1f)
    val gap = requestedGap.coerceIn(0f, (height - period.height - comma.height).coerceAtLeast(0f))
    val blockHeight = (period.height + gap + comma.height).coerceAtMost(height)
    val blockTop = top + (height - blockHeight) / 2f
    val periodBaseline = (blockTop - period.ascent).coerceIn(top - period.ascent, bottom - period.descent)
    val commaTop = blockTop + period.height + gap
    val commaBaseline = (commaTop - comma.ascent).coerceIn(top - comma.ascent, bottom - comma.descent)
    return TwoLinePunctuationPositions(
        centerX = left + width / 2f,
        periodBaseline = periodBaseline,
        commaBaseline = commaBaseline
    )
}
