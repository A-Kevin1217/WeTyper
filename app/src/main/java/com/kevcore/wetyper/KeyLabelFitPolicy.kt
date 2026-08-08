package com.kevcore.wetyper

internal fun fitSingleLineTextSize(
    configuredPx: Float,
    keyWidth: Float,
    keyHeight: Float,
    landscape: Boolean,
    measureWidth: (Float) -> Float,
    measureHeight: (Float) -> Float
): Float {
    val widthLimit = keyWidth * if (landscape) 0.78f else 0.82f
    val heightLimit = keyHeight * if (landscape) 0.34f else 0.42f
    var size = minOf(configuredPx, heightLimit.coerceAtLeast(1f)).coerceAtLeast(1f)
    while (size > 1f && (measureWidth(size) > widthLimit || measureHeight(size) > heightLimit)) {
        size = (size - 0.5f).coerceAtLeast(1f)
    }
    return size
}
