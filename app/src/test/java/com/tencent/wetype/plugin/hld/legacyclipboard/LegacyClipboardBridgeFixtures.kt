package com.tencent.wetype.plugin.hld.legacyclipboard

class b {
    @Suppress("FunctionName")
    fun A(refresh: Boolean, callback: Function1<Any?, Unit>) {
        invocationCountA += 1
        callback.invoke(listOf(com.tencent.wetype.plugin.hld.clipboard.b0("legacy descriptor A", 1_700_000_001_000L)))
    }

    fun a(refresh: Boolean, callback: Function1<Any?, Unit>) {
        invocationCountLower += 1
        callback.invoke(listOf(com.tencent.wetype.plugin.hld.clipboard.b0("legacy descriptor a", 1_700_000_002_000L)))
    }

    companion object {
        @JvmField
        val a = b()

        @JvmStatic
        var invocationCountA: Int = 0

        @JvmStatic
        var invocationCountLower: Int = 0
    }
}
