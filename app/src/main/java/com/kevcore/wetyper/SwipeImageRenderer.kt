package com.kevcore.wetyper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.View
import java.util.Collections
import java.util.WeakHashMap
import kotlin.math.roundToInt

object SwipeImageRenderer {
    private const val ANIMATED_INVALIDATE_INTERVAL_MS = 64L
    private val lastAnimatedInvalidates = Collections.synchronizedMap(WeakHashMap<View, Long>())

    data class Config(
        val path: String,
        val type: String,
        val sizePercent: Int,
        val offsetXPx: Float,
        val offsetYPx: Float
    ) {
        val enabled: Boolean get() = path.isNotBlank() && sizePercent > 0
    }

    data class Placement(val left: Float, val top: Float, val right: Float, val bottom: Float)

    fun draw(
        canvas: Canvas,
        view: View?,
        context: Context?,
        keyId: String,
        up: Boolean,
        keyRect: Rect,
        config: Config,
        animatedAllowed: Boolean
    ): Boolean {
        if (!config.enabled || keyRect.width() <= 0 || keyRect.height() <= 0) return false
        val box = placement(keyRect, intrinsicWidth = 1, intrinsicHeight = 1, config)
        val targetW = (box.right - box.left).roundToInt().coerceAtLeast(1)
        val targetH = (box.bottom - box.top).roundToInt().coerceAtLeast(1)
        val result = SwipeImageCache.getOrDecode(
            context,
            SwipeImageCache.Request(keyId, up, config.path, config.type, targetW, targetH)
        ) ?: return false
        val drawable = result.drawable
        val placed = placement(
            keyRect,
            drawable.intrinsicWidth.takeIf { it > 0 } ?: targetW,
            drawable.intrinsicHeight.takeIf { it > 0 } ?: targetH,
            config
        )
        val save = canvas.save()
        canvas.clipRect(keyRect)
        drawable.setBounds(
            placed.left.roundToInt(), placed.top.roundToInt(),
            placed.right.roundToInt(), placed.bottom.roundToInt()
        )
        if (result.animated) {
            if (animatedAllowed && view?.isShown != false) {
                SwipeImageCache.start(drawable)
                postAnimatedInvalidateThrottled(view)
            } else {
                SwipeImageCache.stop(drawable)
            }
        }
        drawable.draw(canvas)
        canvas.restoreToCount(save)
        return true
    }

    private fun postAnimatedInvalidateThrottled(view: View?) {
        view ?: return
        val now = SystemClock.uptimeMillis()
        synchronized(lastAnimatedInvalidates) {
            val previous = lastAnimatedInvalidates[view] ?: 0L
            if (now - previous < ANIMATED_INVALIDATE_INTERVAL_MS) return
            lastAnimatedInvalidates[view] = now
        }
        view.postInvalidateOnAnimation()
    }

    fun placement(keyRect: Rect, intrinsicWidth: Int, intrinsicHeight: Int, config: Config): Placement =
        placement(
            left = keyRect.left,
            top = keyRect.top,
            right = keyRect.right,
            bottom = keyRect.bottom,
            intrinsicWidth = intrinsicWidth,
            intrinsicHeight = intrinsicHeight,
            config = config
        )

    fun placement(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        intrinsicWidth: Int,
        intrinsicHeight: Int,
        config: Config
    ): Placement {
        val keyWidth = (right - left).coerceAtLeast(0)
        val keyHeight = (bottom - top).coerceAtLeast(0)
        val maxW = keyWidth * (config.sizePercent.coerceIn(1, 100) / 100f)
        val maxH = keyHeight * (config.sizePercent.coerceIn(1, 100) / 100f)
        val sourceW = intrinsicWidth.coerceAtLeast(1).toFloat()
        val sourceH = intrinsicHeight.coerceAtLeast(1).toFloat()
        val scale = minOf(maxW / sourceW, maxH / sourceH)
        val drawW = (sourceW * scale).coerceAtMost(keyWidth.toFloat())
        val drawH = (sourceH * scale).coerceAtMost(keyHeight.toFloat())
        val cx = (left + right) / 2f + config.offsetXPx
        val cy = (top + bottom) / 2f + config.offsetYPx
        var placedLeft = cx - drawW / 2f
        var placedTop = cy - drawH / 2f
        var placedRight = cx + drawW / 2f
        var placedBottom = cy + drawH / 2f
        if (placedLeft < left) {
            val delta = left - placedLeft
            placedLeft += delta
            placedRight += delta
        }
        if (placedRight > right) {
            val delta = placedRight - right
            placedLeft -= delta
            placedRight -= delta
        }
        if (placedTop < top) {
            val delta = top - placedTop
            placedTop += delta
            placedBottom += delta
        }
        if (placedBottom > bottom) {
            val delta = placedBottom - bottom
            placedTop -= delta
            placedBottom -= delta
        }
        return Placement(placedLeft, placedTop, placedRight, placedBottom)
    }
}
