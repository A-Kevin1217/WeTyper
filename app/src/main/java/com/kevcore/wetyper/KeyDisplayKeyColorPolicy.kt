package com.kevcore.wetyper

object KeyDisplayKeyColorPolicy {
    data class Colors(
        val backgroundLight: Int?,
        val backgroundDark: Int?,
        val pressedLight: Int?,
        val pressedDark: Int?,
        val textLight: Int?,
        val textDark: Int?
    ) {
        val hasAnyConfigured: Boolean
            get() = backgroundLight != null ||
                backgroundDark != null ||
                pressedLight != null ||
                pressedDark != null ||
                textLight != null ||
                textDark != null

        fun background(dark: Boolean): Int? = if (dark) backgroundDark else backgroundLight

        fun pressed(dark: Boolean): Int? = if (dark) pressedDark else pressedLight

        fun text(dark: Boolean): Int? = if (dark) textDark else textLight
    }
}
