package com.tencent.wetype.plugin.hld.clipboard

object B {
    @JvmField
    var lastFlag: Boolean? = null

    @JvmField
    var invocationCount: Int = 0

    @Suppress("FunctionName")
    fun A(refresh: Boolean, callback: Function1<Any?, Unit>) {
        lastFlag = refresh
        invocationCount += 1
        callback.invoke(listOf(C("new descriptor", 1_700_000_000_000L)))
    }
}

class C(private val content: String, private val createTime: Long) {
    fun a(): String = content
    fun c(): Long = createTime
    fun q(): Int = 0
    fun n(): Int = 0
}

class b0(private val content: String, private val createTime: Long) {
    fun a(): String = content
    fun c(): Long = createTime
    fun q(): Int = 0
    fun n(): Int = 0
}
