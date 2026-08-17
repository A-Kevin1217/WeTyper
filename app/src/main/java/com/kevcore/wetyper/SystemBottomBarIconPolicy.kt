package com.kevcore.wetyper

import java.io.File

internal object SystemBottomBarIconPolicy {
    const val PRESET_OFF = 0
    const val PRESET_VIVO = 1
    const val PRESET_IOS = 2
    const val PRESET_CUSTOM = 3

    val presetValues: IntRange = PRESET_OFF..PRESET_CUSTOM

    fun sanitizePreset(value: Int): Int =
        if (value in presetValues) value else PRESET_OFF

    fun labelForPreset(value: Int): String = when (sanitizePreset(value)) {
        PRESET_VIVO -> "VIVO"
        PRESET_IOS -> "iOS"
        PRESET_CUSTOM -> "自定义"
        else -> "关闭"
    }

    fun isReplacementActive(value: Int): Boolean =
        sanitizePreset(value) != PRESET_OFF

    fun isCustomAvailable(backPath: String?, recentPath: String?): Boolean =
        backPath.orEmpty().isNotBlank() &&
            recentPath.orEmpty().isNotBlank() &&
            File(backPath.orEmpty()).isFile &&
            File(recentPath.orEmpty()).isFile
}
