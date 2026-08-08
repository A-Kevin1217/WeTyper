package com.xposed.wetypehook.wetype.graphics

import android.graphics.Path

internal data class WeTypeCornerRadii(
    val topLeft: Float,
    val topRight: Float,
    val bottomRight: Float,
    val bottomLeft: Float
) {
    fun inset(amount: Float): WeTypeCornerRadii = WeTypeCornerRadii(
        topLeft = (topLeft - amount).coerceAtLeast(0f),
        topRight = (topRight - amount).coerceAtLeast(0f),
        bottomRight = (bottomRight - amount).coerceAtLeast(0f),
        bottomLeft = (bottomLeft - amount).coerceAtLeast(0f)
    )

    fun outset(amount: Float): WeTypeCornerRadii = WeTypeCornerRadii(
        topLeft = topLeft + amount,
        topRight = topRight + amount,
        bottomRight = bottomRight + amount,
        bottomLeft = bottomLeft + amount
    )

    fun maxRadius(): Float = maxOf(topLeft, topRight, bottomRight, bottomLeft)

    fun toArray(): FloatArray = floatArrayOf(
        topLeft, topLeft,
        topRight, topRight,
        bottomRight, bottomRight,
        bottomLeft, bottomLeft
    )

    companion object {
        fun uniform(radius: Float): WeTypeCornerRadii = WeTypeCornerRadii(
            topLeft = radius,
            topRight = radius,
            bottomRight = radius,
            bottomLeft = radius
        )
    }
}

internal fun createWeTypeContinuousRoundedPath(
    width: Float,
    height: Float,
    cornerRadii: WeTypeCornerRadii
): Path = Path().apply {
    addRoundRect(
        0f,
        0f,
        width,
        height,
        cornerRadii.toArray(),
        Path.Direction.CW
    )
}

internal fun createWeTypeContinuousRoundedPath(
    width: Float,
    height: Float,
    radius: Float
): Path = createWeTypeContinuousRoundedPath(width, height, WeTypeCornerRadii.uniform(radius))
