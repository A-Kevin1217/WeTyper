package com.tencent.wetype.plugin.hld.dao

import com.tencent.wetype.plugin.hld.clipboard.C

object c {
    @JvmStatic
    var daoInvocationCount: Int = 0

    fun a(): ClipboardDao {
        daoInvocationCount += 1
        return ClipboardDao
    }
}

object ClipboardDao {
    @JvmStatic
    var snapshotInvocationCount: Int = 0

    fun k(): List<C> {
        snapshotInvocationCount += 1
        return listOf(C("direct dao descriptor", 1_700_000_003_000L))
    }

    fun malformed(): String = "not a snapshot"
}
