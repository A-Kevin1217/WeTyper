package com.kevcore.wetyper

internal enum class RuntimeFontSource { SYSTEM, CUSTOM, HOST_OR_MODULE }

internal fun runtimeFontSource(systemEnabled: Boolean, customEnabled: Boolean): RuntimeFontSource =
    when {
        customEnabled -> RuntimeFontSource.CUSTOM
        systemEnabled -> RuntimeFontSource.SYSTEM
        else -> RuntimeFontSource.HOST_OR_MODULE
    }
