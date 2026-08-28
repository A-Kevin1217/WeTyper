package com.kevcore.wetyper

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

internal const val SETTINGS_SKELETON_SHIMMER_START = -0.80f
internal const val SETTINGS_SKELETON_SHIMMER_END = 1.80f
internal const val SETTINGS_SKELETON_SHIMMER_DURATION_MS = 1_250

/**
 * Shared skeleton primitive for asynchronous settings content.
 *
 * Shimmer only changes paint inside a stable layout box. It never scales, translates, or changes
 * the placeholder dimensions, so loaded content can replace it without a layout jump. All
 * settings screens use the same sweep range and cadence through these shared constants.
 */
@Composable
internal fun SettingsSkeletonBlock(
    modifier: Modifier = Modifier,
    baseColor: Color,
    highlightColor: Color,
    shimmerX: Float,
    shape: Shape = RoundedCornerShape(6.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val startX = size.width * (shimmerX - 0.55f)
                val endX = startX + size.width * 0.65f
                val sweep = Brush.linearGradient(
                    colors = listOf(baseColor, highlightColor, baseColor),
                    start = Offset(startX, 0f),
                    end = Offset(endX, 0f)
                )
                onDrawBehind {
                    drawRect(baseColor)
                    drawRect(sweep)
                }
            }
    )
}
