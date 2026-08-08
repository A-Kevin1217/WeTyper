package com.kevcore.wetyper

internal object ShizukuImeRestartPolicy {
    const val WETYPE_PACKAGE = "com.tencent.wetype"
    private const val WETYPE_IME_PREFIX = "$WETYPE_PACKAGE/"

    data class Plan(val allowed: Boolean, val command: List<String>, val reason: String)
    enum class Backend { ROOT, SHIZUKU, NONE }
    data class BackendDecision(val backend: Backend, val message: String)

    fun plan(currentImeId: String?): Plan {
        val ime = currentImeId.orEmpty().trim()
        if (!ime.startsWith(WETYPE_IME_PREFIX) || ime.length <= WETYPE_IME_PREFIX.length) {
            return Plan(false, emptyList(), "当前默认输入法不是微信输入法；未执行任何操作")
        }
        return Plan(true, listOf("/system/bin/am", "force-stop", WETYPE_PACKAGE), "")
    }

    fun permissionState(binderReady: Boolean, granted: Boolean, deniedPermanently: Boolean): String = when {
        !binderReady -> "Shizuku 未运行或服务未连接"
        granted -> "已授权"
        deniedPermanently -> "授权被拒绝，请在 Shizuku 中重新授权"
        else -> "等待授权"
    }

    fun backendAfterRoot(
        rootSucceeded: Boolean,
        rootFailure: String?,
        shizukuAvailable: Boolean,
        allowFallback: Boolean
    ): BackendDecision = when {
        rootSucceeded -> BackendDecision(Backend.ROOT, "Root 重载成功")
        allowFallback && shizukuAvailable -> BackendDecision(
            Backend.SHIZUKU,
            "Root ${rootFailure.orEmpty().ifBlank { "不可用" }}，正在降级使用 Shizuku"
        )
        else -> BackendDecision(
            Backend.NONE,
            "Root ${rootFailure.orEmpty().ifBlank { "不可用" }}；${if (allowFallback) "Shizuku 不可用" else "未允许 Shizuku 降级"}"
        )
    }
}
