package com.kevcore.wetyper

import java.io.File

internal enum class FontMode { DEFAULT, SYSTEM, CUSTOM }

internal object FontModePolicy {
    fun fromLegacy(systemEnabled: Boolean, customEnabled: Boolean, customPath: String?): FontMode = when {
        customEnabled && !customPath.isNullOrBlank() -> FontMode.CUSTOM
        systemEnabled -> FontMode.SYSTEM
        else -> FontMode.DEFAULT
    }
}

internal enum class LogoMode { DEFAULT, HIDDEN, FORCE_P, CUSTOM }

internal object LogoModePolicy {
    fun fromLegacy(
        logoEnabled: Boolean,
        hidden: Boolean,
        forceP: Boolean,
        customEnabled: Boolean,
        customPath: String?
    ): LogoMode = when {
        !logoEnabled || hidden -> LogoMode.HIDDEN
        customEnabled && !customPath.isNullOrBlank() && File(customPath).isFile -> LogoMode.CUSTOM
        forceP -> LogoMode.FORCE_P
        else -> LogoMode.DEFAULT
    }
}

internal enum class BottomBarMode { OFF, MIUI, OPPO }

internal object BottomBarModePolicy {
    fun fromLegacy(miuiEnabled: Boolean, oppoEnabled: Boolean): BottomBarMode = when {
        miuiEnabled -> BottomBarMode.MIUI
        oppoEnabled -> BottomBarMode.OPPO
        else -> BottomBarMode.OFF
    }
}
