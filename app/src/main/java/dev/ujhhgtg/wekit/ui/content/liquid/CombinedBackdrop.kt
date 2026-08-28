// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0

package dev.ujhhgtg.wekit.ui.content.liquid

// Adapted from Kyant0/AndroidLiquidGlass — https://github.com/Kyant0/AndroidLiquidGlass (Apache 2.0).
// Vendored from InstallerX-Revived's ui/library/liquid package.

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import top.yukonga.miuix.kmp.blur.Backdrop

/**
 * A [Backdrop] that draws [first] then [second] in order, allowing a tinted/overlay
 * backdrop to be sampled on top of a base backdrop. Mirrors Kyant's `CombinedBackdrop`
 * pattern used in `LiquidBottomTabs` to layer a recorded "tinted tabs" pass over the
 * underlying app background as a single sampling source for an indicator.
 */
@Stable
class CombinedBackdrop(
    val first: Backdrop,
    val second: Backdrop,
    private val onFailure: (stage: String, throwable: Throwable) -> Unit =
        LiquidShaderRuntime::disableBackdrop,
) : Backdrop {

    override val isCoordinatesDependent: Boolean
        get() = guardedValue("combined_backdrop_coordinates", false) {
            first.isCoordinatesDependent || second.isCoordinatesDependent
        }

    override val offsetResidualX: Float
        get() = guardedValue("combined_backdrop_offset_x", 0f) { first.offsetResidualX }
    override val offsetResidualY: Float
        get() = guardedValue("combined_backdrop_offset_y", 0f) { first.offsetResidualY }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Int,
    ) {
        if (!LiquidShaderRuntime.isBackdropAvailable()) return
        if (!drawChild("combined_backdrop_first", first, density, coordinates, layerBlock, downscaleFactor)) {
            return
        }
        drawChild("combined_backdrop_second", second, density, coordinates, layerBlock, downscaleFactor)
    }

    private fun DrawScope.drawChild(
        stage: String,
        backdrop: Backdrop,
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Int,
    ): Boolean = try {
            with(backdrop) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
            true
        } catch (throwable: Throwable) {
            LiquidShaderRuntime.dispatchBackdropFailure(onFailure, stage, throwable)
            false
        }

    private inline fun <T> guardedValue(stage: String, fallback: T, block: () -> T): T = try {
        block()
    } catch (throwable: Throwable) {
        LiquidShaderRuntime.dispatchBackdropFailure(onFailure, stage, throwable)
        fallback
    }
}

@Composable
fun rememberCombinedBackdrop(
    first: Backdrop,
    second: Backdrop,
    onFailure: (stage: String, throwable: Throwable) -> Unit = LiquidShaderRuntime::disableBackdrop,
): Backdrop = remember(first, second, onFailure) { CombinedBackdrop(first, second, onFailure) }

@Stable
private class CircuitBreakingBackdrop(
    private val source: Backdrop,
    private val stage: String,
    private val onFailure: (stage: String, throwable: Throwable) -> Unit,
): Backdrop {
    override val isCoordinatesDependent: Boolean
        get() = guardedValue("${stage}_coordinates", false) { source.isCoordinatesDependent }
    override val offsetResidualX: Float
        get() = guardedValue("${stage}_offset_x", 0f) { source.offsetResidualX }
    override val offsetResidualY: Float
        get() = guardedValue("${stage}_offset_y", 0f) { source.offsetResidualY }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Int,
    ) {
        if (!LiquidShaderRuntime.isBackdropAvailable()) return
        try {
            with(source) { drawBackdrop(density, coordinates, layerBlock, downscaleFactor) }
        } catch (throwable: Throwable) {
            LiquidShaderRuntime.dispatchBackdropFailure(onFailure, stage, throwable)
        }
    }

    private inline fun <T> guardedValue(propertyStage: String, fallback: T, block: () -> T): T = try {
        block()
    } catch (throwable: Throwable) {
        LiquidShaderRuntime.dispatchBackdropFailure(onFailure, propertyStage, throwable)
        fallback
    }
}

@Composable
fun rememberCircuitBreakingBackdrop(
    source: Backdrop,
    stage: String,
    onFailure: (stage: String, throwable: Throwable) -> Unit,
): Backdrop = remember(source, stage, onFailure) {
    CircuitBreakingBackdrop(source, stage, onFailure)
}
