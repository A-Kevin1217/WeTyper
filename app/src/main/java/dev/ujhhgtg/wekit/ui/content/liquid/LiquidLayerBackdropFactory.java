package dev.ujhhgtg.wekit.ui.content.liquid;

import androidx.compose.ui.graphics.layer.GraphicsLayer;
import kotlin.Unit;
import top.yukonga.miuix.kmp.blur.LayerBackdrop;

/** Java bridge for the bytecode-public LayerBackdrop constructor hidden by Kotlin metadata. */
final class LiquidLayerBackdropFactory {
    private LiquidLayerBackdropFactory() {}

    static LayerBackdrop create(GraphicsLayer graphicsLayer) {
        return new LayerBackdrop(
                graphicsLayer,
                scope -> {
                    scope.drawContent();
                    return Unit.INSTANCE;
                }
        );
    }
}
