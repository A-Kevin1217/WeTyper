// InstallerX-Revived
// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2025-2026 InstallerX Revived contributors
package dev.ujhhgtg.wekit.ui.content

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import androidx.compose.material3.LocalContentColor as M3LocalContentColor

val LocalFloatingBottomBarContentColor = staticCompositionLocalOf { Color.Unspecified }
val LocalFloatingBottomBarTabScale = staticCompositionLocalOf { { 1f } }

@Immutable
class FloatingBottomBarColors(
    val containerColor: Color,
    val indicatorColor: Color,
    val contentColor: Color,
    val activeContentColor: Color
)
object FloatingBottomBarDefaults {
    @Composable
    fun colors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
        indicatorColor: Color = MaterialTheme.colorScheme.primary,
        contentColor: Color = MaterialTheme.colorScheme.outline,
        activeContentColor: Color = indicatorColor
    ): FloatingBottomBarColors = FloatingBottomBarColors(
        containerColor = containerColor,
        indicatorColor = indicatorColor,
        contentColor = contentColor,
        activeContentColor = activeContentColor
    )
}

enum class FloatingBottomBarMode {
    LiquidGlass,
    Blur,
    None
}

@Composable
fun <T> FloatingBottomBar(
    items: List<T>,
    selectedIndex: () -> Int,
    onSelected: (index: Int) -> Unit,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    mode: FloatingBottomBarMode = FloatingBottomBarMode.LiquidGlass,
    colors: FloatingBottomBarColors = FloatingBottomBarDefaults.colors(),
    iconContent: @Composable (item: T, index: Int, selected: Boolean) -> Unit,
    labelContent: @Composable (item: T, index: Int, selected: Boolean) -> Unit,
    onSelectedTabTap: ((index: Int) -> Unit)? = null,
    onTabLongPress: ((index: Int) -> Boolean)? = null,
    liquidGlassBlurRadius: Dp = 24.dp,
    liquidGlassTintAlpha: Float = 0.4f,
    liquidGlassHighlightAlpha: Float = 0.72f,
    liquidGlassEdgeAlpha: Float = 0.68f,
    liquidGlassShadowAlpha: Float = 0.12f,
    liquidGlassColorBlendAlpha: Float = 0.08f,
    liquidGlassIndicatorAlpha: Float = 0.08f,
    liquidGlassIndicatorSoftness: Float = 1f,
    liquidGlassRefraction: Float = 0.46f,
    liquidGlassCapsuleStretchScaleX: Float = 1.09f,
    liquidGlassCapsulePressedScaleY: Float = 0.96f,
    liquidGlassHighlightFollow: Float = 0.72f,
    liquidGlassPanelElasticity: Float = 0.55f,
    liquidGlassResponseStiffness: Float = 1000f,
    liquidGlassDampingRatio: Float = 1f,
 ) {
    if (items.isEmpty()) return

    val tabsCount = items.size
    val lastIndex = tabsCount - 1
    val requestedIndex = selectedIndex().fastCoerceIn(0, lastIndex)
    val panelShape = remember { CircleShape }
    val isLiquidGlassMode = mode == FloatingBottomBarMode.LiquidGlass
    val isBlurMode = mode == FloatingBottomBarMode.Blur
    val safeBlurRadius = liquidGlassBlurRadius.coerceAtLeast(0.dp)
    val tintAlpha = liquidGlassTintAlpha.coerceIn(0f, 1f)
    val highlightAlpha = liquidGlassHighlightAlpha.coerceIn(0f, 1f)
    val edgeAlpha = liquidGlassEdgeAlpha.coerceIn(0f, 1f)
    val shadowAlpha = liquidGlassShadowAlpha.coerceIn(0f, 1f)
    val colorBlendAlpha = liquidGlassColorBlendAlpha.coerceIn(0f, 1f)
    val indicatorAlpha = liquidGlassIndicatorAlpha.coerceIn(0f, 1f)
    val indicatorSoftness = liquidGlassIndicatorSoftness.coerceIn(0f, 1f)
    val refraction = liquidGlassRefraction.coerceIn(0f, 1f)
    val capsuleStretchScaleX = liquidGlassCapsuleStretchScaleX.coerceIn(1f, 1.3f)
    val capsulePressedScaleY = liquidGlassCapsulePressedScaleY.coerceIn(0.9f, 1f)
    val highlightFollow = liquidGlassHighlightFollow.coerceIn(0f, 1f)
    val panelElasticity = liquidGlassPanelElasticity.coerceIn(0f, 1f)
    val responseStiffness = liquidGlassResponseStiffness.coerceIn(120f, 1800f)
    val dampingRatio = liquidGlassDampingRatio.coerceIn(0.5f, 1f)
    val isGlassTransparent = isLiquidGlassMode && safeBlurRadius <= 0.dp
    val containerColor = when {
        isGlassTransparent -> Color.Transparent
        isLiquidGlassMode -> colors.containerColor.copy(
            alpha = colors.containerColor.alpha * tintAlpha
        )
        else -> colors.containerColor
    }
    val liquidHazeActive = isLiquidGlassMode && !isGlassTransparent && hazeState != null
    val liquidHazeStyle = remember(
        safeBlurRadius,
        containerColor,
        colorBlendAlpha,
        edgeAlpha
    ) {
        HazeStyle(
            blurRadius = safeBlurRadius,
            tint = HazeTint(containerColor),
            noiseFactor = (0.006f + edgeAlpha * 0.01f).coerceIn(0f, 0.02f),
            fallbackTint = HazeTint(
                colors.containerColor.copy(
                    alpha = (0.68f + colorBlendAlpha * 0.18f).coerceIn(0.68f, 0.88f),
                ),
            ),
        )
    }

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val onSelectedUpdated by rememberUpdatedState(onSelected)
    val onSelectedTabTapUpdated by rememberUpdatedState(onSelectedTabTap)
    val onTabLongPressUpdated by rememberUpdatedState(onTabLongPress)

    var currentIndex by remember(tabsCount) { mutableIntStateOf(requestedIndex) }
    var targetPosition by remember(tabsCount) { mutableFloatStateOf(requestedIndex.toFloat()) }
    var dragRawPosition by remember(tabsCount) { mutableFloatStateOf(requestedIndex.toFloat()) }
    var dragStartIndex by remember(tabsCount) { mutableIntStateOf(requestedIndex) }
    var isDragging by remember { mutableStateOf(false) }
    var tabWidthPx by remember { mutableFloatStateOf(0f) }

    fun commitSelection(index: Int) {
        val safeIndex = index.fastCoerceIn(0, lastIndex)
        currentIndex = safeIndex
        targetPosition = safeIndex.toFloat()
        onSelectedUpdated(safeIndex)
    }

    fun activateTab(index: Int) {
        val safeIndex = index.fastCoerceIn(0, lastIndex)
        if (safeIndex == currentIndex) {
            onSelectedTabTapUpdated?.invoke(safeIndex)
        } else {
            commitSelection(safeIndex)
        }
    }

    LaunchedEffect(requestedIndex, isDragging) {
        if (!isDragging && requestedIndex != currentIndex) {
            currentIndex = requestedIndex
            targetPosition = requestedIndex.toFloat()
        }
    }

    val indicatorPosition by animateFloatAsState(
        targetValue = targetPosition,
        animationSpec = if (isDragging) {
            snap()
        } else {
            spring(
                dampingRatio = dampingRatio,
                stiffness = responseStiffness,
                visibilityThreshold = 0.001f,
            )
        },
        label = "floating-bottom-bar-indicator",
    )

    val interactionSources = remember(tabsCount) {
        List(tabsCount) { MutableInteractionSource() }
    }
    val pressedStates = interactionSources.map { it.collectIsPressedAsState() }
    val selectedTabPressed = pressedStates.getOrNull(currentIndex)?.value == true
    val indicatorPressScaleY by animateFloatAsState(
        targetValue = if (selectedTabPressed) capsulePressedScaleY else 1f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = responseStiffness),
        label = "floating-bottom-bar-press",
    )

    val panelSurfaceModifier = when {
        liquidHazeActive -> Modifier.hazeEffect(
            state = requireNotNull(hazeState),
            style = liquidHazeStyle,
        )
        isLiquidGlassMode -> Modifier.background(containerColor, panelShape)
        isBlurMode -> Modifier.background(containerColor.copy(alpha = 0.68f), panelShape)
        else -> Modifier.background(containerColor, panelShape)
    }

    Box(
        modifier = modifier
            .width(IntrinsicSize.Min)
            .height(58.dp)
            .shadow(
                elevation = 8.dp,
                shape = panelShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = shadowAlpha * 0.55f),
                spotColor = Color.Black.copy(alpha = shadowAlpha * 0.85f),
            )
            .clip(panelShape)
            .then(panelSurfaceModifier)
            .drawWithCache {
                val corner = size.height / 2f
                val surfaceSheen = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = highlightAlpha * 0.16f),
                        Color.Transparent,
                        colors.indicatorColor.copy(alpha = colorBlendAlpha * 0.08f),
                        Color.Transparent,
                    ),
                    start = Offset(size.width * 0.04f, 0f),
                    end = Offset(size.width * 0.92f, size.height),
                )
                val panelEdge = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = edgeAlpha * 0.34f),
                        Color.White.copy(alpha = edgeAlpha * 0.08f),
                        Color.Black.copy(alpha = edgeAlpha * 0.1f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                onDrawWithContent {
                    if (isLiquidGlassMode) {
                        drawRoundRect(
                            brush = surfaceSheen,
                            cornerRadius = CornerRadius(corner, corner),
                        )
                    }
                    drawContent()
                    if (isLiquidGlassMode) {
                        drawRoundRect(
                            brush = panelEdge,
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(0.8.dp.toPx()),
                        )
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .onSizeChanged { size ->
                    tabWidthPx = size.width.toFloat() / tabsCount
                }
                .pointerInput(tabsCount, tabWidthPx, isLtr, panelElasticity) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (tabWidthPx <= 0f) return@detectHorizontalDragGestures
                            dragStartIndex = currentIndex
                            dragRawPosition = indicatorPosition
                            targetPosition = indicatorPosition
                            isDragging = true
                        },
                        onDragCancel = {
                            isDragging = false
                            currentIndex = dragStartIndex
                            targetPosition = dragStartIndex.toFloat()
                        },
                        onDragEnd = {
                            if (!isDragging) return@detectHorizontalDragGestures
                            val targetIndex = dragRawPosition.roundToInt().fastCoerceIn(0, lastIndex)
                            isDragging = false
                            if (targetIndex != currentIndex) {
                                commitSelection(targetIndex)
                            } else {
                                targetPosition = currentIndex.toFloat()
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (!isDragging || tabWidthPx <= 0f) {
                                return@detectHorizontalDragGestures
                            }
                            change.consume()
                            val direction = if (isLtr) 1f else -1f
                            dragRawPosition = (
                                dragRawPosition + dragAmount / tabWidthPx * direction
                                ).coerceIn(-1f, lastIndex + 1f)
                            targetPosition = elasticIndicatorPosition(
                                rawPosition = dragRawPosition,
                                lastIndex = lastIndex.toFloat(),
                                elasticity = panelElasticity,
                            )
                        },
                    )
                },
        ) {
            if (tabWidthPx > 0f) {
                val tabWidthDp = with(density) { tabWidthPx.toDp() }
                val indicatorWidth = (tabWidthDp - 4.dp).coerceAtLeast(44.dp)
                val logicalPosition = indicatorPosition.fastCoerceIn(
                    -0.15f,
                    lastIndex + 0.15f,
                )
                val physicalPosition = if (isLtr) logicalPosition else -logicalPosition
                val motionProgress = (
                    abs(indicatorPosition - indicatorPosition.roundToInt()) * 2f
                    ).coerceIn(0f, 1f)
                val motionScaleX = 1f +
                    (capsuleStretchScaleX - 1f) * motionProgress * 0.45f

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(indicatorWidth)
                        .height(46.dp)
                        .graphicsLayer {
                            translationX = physicalPosition * tabWidthPx +
                                with(density) { 2.dp.toPx() }
                            scaleX = motionScaleX
                            scaleY = indicatorPressScaleY
                        }
                        .clip(panelShape)
                        .drawWithCache {
                            val corner = size.height / 2f
                            val indicatorFill = when {
                                isGlassTransparent -> Color.Transparent
                                isLiquidGlassMode -> colors.indicatorColor.copy(
                                    alpha = (indicatorAlpha * 0.72f).coerceIn(0.05f, 0.26f),
                                )
                                else -> colors.indicatorColor.copy(alpha = 0.15f)
                            }
                            val lightStart = (
                                0.08f + highlightFollow * 0.16f + refraction * 0.04f
                                ).coerceIn(0f, 0.32f)
                            val indicatorLight = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0f to Color.White.copy(alpha = highlightAlpha * 0.28f),
                                    lightStart to Color.White.copy(
                                        alpha = highlightAlpha * 0.12f * indicatorSoftness,
                                    ),
                                    0.62f to colors.indicatorColor.copy(
                                        alpha = colorBlendAlpha * 0.18f,
                                    ),
                                    1f to Color.Transparent,
                                ),
                                start = Offset(size.width * refraction * 0.04f, 0f),
                                end = Offset(size.width, size.height),
                            )
                            val indicatorEdge = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = edgeAlpha * 0.46f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = edgeAlpha * 0.1f),
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height),
                            )
                            onDrawBehind {
                                drawRoundRect(
                                    color = indicatorFill,
                                    cornerRadius = CornerRadius(corner, corner),
                                )
                                if (isLiquidGlassMode) {
                                    drawRoundRect(
                                        brush = indicatorLight,
                                        cornerRadius = CornerRadius(corner, corner),
                                    )
                                    drawRoundRect(
                                        brush = indicatorEdge,
                                        cornerRadius = CornerRadius(corner, corner),
                                        style = Stroke(0.8.dp.toPx()),
                                    )
                                }
                            }
                        },
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val selected = index == currentIndex
                    val interactionSource = interactionSources[index]
                    val tabScale = LocalFloatingBottomBarTabScale.current
                    val contentColor = if (selected) {
                        colors.activeContentColor
                    } else {
                        colors.contentColor
                    }
                    Column(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 68.dp)
                            .fillMaxHeight()
                            .weight(1f)
                            .combinedClickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onLongClick = if (onTabLongPress != null) {
                                    { onTabLongPressUpdated?.invoke(index) }
                                } else {
                                    null
                                },
                                onClick = { activateTab(index) },
                            )
                            .semantics(mergeDescendants = true) {
                                this.selected = selected
                                role = Role.Tab
                            }
                            .onKeyEvent { event ->
                                val activationKey = event.key == Key.Enter ||
                                    event.key == Key.NumPadEnter ||
                                    event.key == Key.Spacebar
                                if (activationKey) {
                                    if (event.type == KeyEventType.KeyUp) activateTab(index)
                                    true
                                } else {
                                    false
                                }
                            }
                            .focusable()
                            .graphicsLayer {
                                val scale = tabScale()
                                scaleX = scale
                                scaleY = scale
                            },
                        verticalArrangement = Arrangement.spacedBy(
                            1.dp,
                            Alignment.CenterVertically,
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CompositionLocalProvider(
                            LocalFloatingBottomBarContentColor provides contentColor,
                            M3LocalContentColor provides contentColor,
                        ) {
                            iconContent(item, index, selected)
                            labelContent(item, index, selected)
                        }
                    }
                }
            }
        }
    }
}

private fun elasticIndicatorPosition(
    rawPosition: Float,
    lastIndex: Float,
    elasticity: Float,
): Float {
    val clamped = rawPosition.coerceIn(0f, lastIndex)
    val overshoot = rawPosition - clamped
    if (overshoot == 0f || elasticity <= 0f) return clamped
    val limit = 0.14f * elasticity
    val easedOvershoot = abs(overshoot) / (1f + abs(overshoot))
    return clamped + sign(overshoot) * easedOvershoot * limit
}
