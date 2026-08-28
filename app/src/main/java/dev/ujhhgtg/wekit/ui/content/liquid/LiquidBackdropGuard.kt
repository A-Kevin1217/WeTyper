package dev.ujhhgtg.wekit.ui.content.liquid

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

/** Catches vendor GPU draw failures so Compose can replace the material on the next frame. */
internal fun Modifier.guardLiquidBackdropDraw(
    stage: String,
    onFailure: (stage: String, throwable: Throwable) -> Unit,
): Modifier = drawWithContent {
    try {
        drawContent()
    } catch (throwable: Throwable) {
        LiquidShaderRuntime.disableBackdrop(stage, throwable)
        LiquidShaderRuntime.dispatchBackdropFailure(onFailure, stage, throwable)
    }
}

@Composable
internal fun rememberSafeLayerBackdrop(stage: String): LayerBackdrop? {
    if (!LiquidShaderRuntime.isBackdropAvailable()) return null
    return rememberLayerBackdrop {
        try {
            drawContent()
        } catch (throwable: Throwable) {
            LiquidShaderRuntime.disableBackdrop(stage, throwable)
        }
    }
}
