package com.kevcore.wetyper

import android.content.Context

internal object WeTypeRuntimeIdentity {
    const val CANONICAL_PACKAGE = "com.tencent.wetype"

    private val runtimeMarkers = arrayOf(
        "com.tencent.wetype.plugin.hld.WxHldService",
        "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
        "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard"
    )

    fun isRuntimeContext(context: Context, classLoader: ClassLoader? = context.classLoader): Boolean {
        if (classLoader != null && runtimeMarkers.any { classAvailable(it, classLoader) }) {
            return true
        }
        return false
    }

    private fun classAvailable(className: String, classLoader: ClassLoader): Boolean =
        runCatching { Class.forName(className, false, classLoader) }.isSuccess
}
