package com.kevcore.wetyper

internal object ShizukuImeRestartPolicy {
    const val WETYPE_PACKAGE = WeTypeRuntimeIdentity.CANONICAL_PACKAGE

    data class Plan(val allowed: Boolean, val command: List<String>, val reason: String)
    enum class Backend { ROOT, SHIZUKU, NONE }
    data class BackendDecision(val backend: Backend, val message: String)

    fun resolveTargetPackage(currentImeId: String?, dynamicHostPackage: String?): String {
        val imePackage = currentImeId.orEmpty()
            .trim()
            .substringBefore('/', missingDelimiterValue = "")
            .takeIf(::isRestartablePackageName)
        if (!imePackage.isNullOrBlank()) return imePackage
        val dynamicPackage = dynamicHostPackage.orEmpty().trim().takeIf(::isRestartablePackageName)
        return dynamicPackage ?: WETYPE_PACKAGE
    }

    fun plan(currentImeId: String?, targetPackage: String? = null): Plan {
        val explicitTarget = targetPackage?.trim()
        val resolvedTarget = when {
            explicitTarget.isNullOrBlank() -> resolveTargetPackage(currentImeId, null)
            isRestartablePackageName(explicitTarget) -> explicitTarget
            else -> ""
        }
        if (!isRestartablePackageName(resolvedTarget)) {
            return Plan(false, emptyList(), "未解析到可重载的输入法包名；未执行任何操作")
        }
        return Plan(true, listOf("/system/bin/am", "force-stop", resolvedTarget), "")
    }

    private fun isRestartablePackageName(packageName: String): Boolean =
        packageName.isNotBlank() &&
            packageName.indexOf('/') < 0 &&
            packageName.indexOf(' ') < 0 &&
            packageName.any { it == '.' }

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
