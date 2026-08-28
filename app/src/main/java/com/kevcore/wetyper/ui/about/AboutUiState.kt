package com.kevcore.wetyper.ui.about

internal enum class AboutModuleState {
    Checking,
    Active,
    Inactive,
    Disabled,
    Error
}

internal enum class AboutImeState {
    Checking,
    EnabledAndDefault,
    Enabled,
    Disabled,
    Unknown
}

internal enum class AboutImeSource {
    InputMethodManager,
    SettingsSecure,
    Unknown;

    val label: String
        get() = when (this) {
            InputMethodManager -> "InputMethodManager"
            SettingsSecure -> "Settings.Secure"
            Unknown -> "未知"
        }
}

internal sealed interface AboutDetectionState {
    data object Detecting : AboutDetectionState
    data object NotInstalled : AboutDetectionState
    data object NotActivated : AboutDetectionState
    data object Loaded : AboutDetectionState
    data class Available(val value: String) : AboutDetectionState
    data object Failed : AboutDetectionState
}

internal fun normalizeAboutVersionName(rawValue: String): String {
    val value = rawValue.trim().removePrefix("v").removePrefix("V")
    return value.replace(
        Regex("(?i)(?<=\\d)(alpha|beta|rc)(?=\\d|$)")
    ) { match ->
        "-${match.value.lowercase()}"
    }
}

internal data class AboutUiState(
    val loading: Boolean = true,
    val moduleState: AboutModuleState = AboutModuleState.Checking,
    val appVersionName: String = "",
    val appVersionCode: Long = 0L,
    val moduleVersion: String = "",
    val hostVersion: String? = null,
    val moduleApi: String? = null,
    val loadingMethodState: AboutDetectionState = AboutDetectionState.Detecting,
    val frameworkVersion: String? = null,
    val frameworkCoreVersion: String? = null,
    val frameworkMode: String? = null,
    val frameworkApi: Int? = null,
    val deviceManufacturer: String = "",
    val deviceModel: String = "",
    val systemVersion: String = "",
    val primaryArchitecture: String = "",
    val supportedAbis: String = "",
    val privilege: String = "",
    val shizukuStatus: String = "",
    val rootStatus: String? = null,
    val moduleUserEnabled: Boolean = false,
    val hookObserved: Boolean = false,
    val hookHealthy: Boolean = false,
    val hookErrorCount: Int = 0,
    val hookWarningCount: Int = 0,
    val hookHostPackage: String? = null,
    val hookHostAppName: String? = null,
    val hookFramework: String? = null,
    val imeState: AboutImeState = AboutImeState.Checking,
    val imeEnabled: String = "",
    val defaultIme: String = "",
    val currentImeId: String? = null,
    val currentImePackage: String? = null,
    val currentImeServiceClass: String? = null,
    val currentImeSecureId: String? = null,
    val currentImeSourceConsistent: Boolean? = null,
    val currentImeSource: AboutImeSource = AboutImeSource.Unknown,
    val imeInstalled: String = "",
    val imeEnabledCount: Int? = null,
    val imeInstalledCount: Int? = null,
    val targetImePackage: String? = null,
    val targetImeInstalled: Boolean = false,
    val targetImeEnabled: Boolean = false,
    val targetImeSelected: Boolean = false,
    val modulePackageName: String = "com.kevcore.wetyper",
    val userId: Int = -1,
    val hookInstallStatus: String? = null,
    val hookInstallAt: Long = 0L,
    val hookPoint: String? = null,
    val hookTargetProcess: String? = null,
    val hookTargetPid: Int = 0,
    val hookTargetUid: Int = 0,
    val hookLastSuccessAt: Long = 0L,
    val hookLastIssueAt: Long = 0L,
    val hookLastMessage: String? = null,
    val sourcePackage: String? = null,
    val error: String? = null
) {
    val deviceLabel: String
        get() {
            val manufacturer = deviceManufacturer.trim()
            val model = deviceModel.trim()
            if (manufacturer.isBlank()) return model
            if (model.isBlank()) return manufacturer
            return if (model.startsWith(manufacturer, ignoreCase = true)) {
                model
            } else {
                "$manufacturer · $model"
            }
        }

    val loadingMethodLabel: String
        get() = when (val state = loadingMethodState) {
            AboutDetectionState.Detecting -> "检测中"
            AboutDetectionState.NotInstalled -> "未检测到"
            AboutDetectionState.NotActivated -> "未加载"
            AboutDetectionState.Loaded -> "已加载"
            is AboutDetectionState.Available -> state.value
            AboutDetectionState.Failed -> "状态未知"
        }

    val versionLabel: String
        get() = if (appVersionName.isBlank()) {
            "正在读取版本…"
        } else {
            "预览版 · v${normalizeAboutVersionName(appVersionName)} ($appVersionCode)"
        }

    val moduleStatusLabel: String
        get() = when (moduleState) {
            AboutModuleState.Checking -> "检测中"
            AboutModuleState.Active -> when {
                hookHealthy -> "已加载 · Hook 正常"
                hookObserved -> "已加载 · Hook 异常"
                else -> "已注入 · 待验证"
            }
            AboutModuleState.Inactive -> "未检测"
            AboutModuleState.Disabled -> "已关闭"
            AboutModuleState.Error -> "环境异常"
        }

    val moduleRuntimeLabel: String
        get() = when (moduleState) {
            AboutModuleState.Checking -> "检测中"
            AboutModuleState.Active -> when {
                hookHealthy -> "Hook 正常"
                hookObserved -> hookIssueLabel()
                else -> "等待 Hook"
            }
            AboutModuleState.Inactive -> "未生效"
            AboutModuleState.Disabled -> "已关闭"
            AboutModuleState.Error -> "状态未知"
        }

    val hookScopeLabel: String
        get() {
            val packageName = hookHostPackage
                ?.trim()
                ?.takeIf(String::isNotBlank)
                ?: sourcePackage?.trim()?.takeIf(String::isNotBlank)
            val appName = hookHostAppName?.trim()?.takeIf(String::isNotBlank)
            return when {
                appName != null && packageName != null &&
                    !appName.equals(packageName, ignoreCase = true) ->
                    "$appName · $packageName"
                packageName != null -> packageName
                appName != null -> appName
                else -> "未检测到"
            }
        }

    val imeRuntimeLabel: String
        get() = when {
            hookHealthy && hookScopeLabel != "未检测到" -> hookScopeLabel
            hookErrorCount > 0 || hookWarningCount > 0 -> hookIssueLabel()
            hookHealthy -> "Hook 正常"
            hookObserved -> "Hook 异常"
            else -> "未检测到 Hook"
        }

    val imeSummaryLabel: String
        get() = when (imeState) {
            AboutImeState.Checking -> "检测中"
            AboutImeState.EnabledAndDefault -> "已启用并设为默认"
            AboutImeState.Enabled -> "已启用"
            AboutImeState.Disabled -> "未启用"
            AboutImeState.Unknown -> "状态未知"
        }

    val apiVersionLabel: String?
        get() = diagnosticApiLabel()

    fun diagnosticText(): String = buildString {
        append("WeTyper")
        normalizeAboutVersionName(appVersionName).takeIf(String::isNotBlank)?.let {
            append(" v").append(it)
        }
        if (appVersionCode > 0L) {
            append(" (").append(appVersionCode).append(')')
        }
        appendLine()
        appendLine("运行状态：$diagnosticRuntimeLabel")
        diagnosticApiLabel()?.let { appendLine("API 版本：$it") }

        appendLine("诊断格式：v2")
        if (userId >= 0) appendLine("用户空间：User $userId")
        appendLine("模块包名：$modulePackageName")

        appendLine()
        appendLine("加载环境")
        appendLine("框架：$diagnosticFrameworkLabel")
        frameworkCoreVersion?.takeIf(String::isNotBlank)?.let {
            appendLine("框架核心：$it")
        }
        frameworkMode?.takeIf(String::isNotBlank)?.let {
            appendLine("加载方式：$it")
        }
        diagnosticHookTarget?.let {
            appendLine("当前 Hook 作用域：$it")
        }
        appendLine("模块加载：${debugModuleLoadLabel()}")
        hookInstallStatus?.takeIf(String::isNotBlank)?.let {
            appendLine("Hook 安装：${formatHookInstallStatus(it)}")
        }
        if (!hookHealthy && (hookObserved || hookErrorCount > 0 || hookWarningCount > 0)) {
            appendLine("Hook 状态：$imeRuntimeLabel")
        }

        appendLine()
        appendLine("宿主信息")
        hostVersion?.takeIf(String::isNotBlank)?.let {
            appendLine("宿主版本：$it")
        }
        currentImeId?.takeIf(String::isNotBlank)?.let {
            appendLine("当前选中输入法：$it")
        }
        appendLine("输入法状态：$diagnosticImeStatus")
        currentImeSecureId?.takeIf(String::isNotBlank)?.let {
            appendLine("Secure 设置值：$it")
        }
        currentImeSourceConsistent?.let {
            appendLine("输入法来源校验：${if (it) "一致" else "不一致"}")
        }
        if (targetImeInstalled || targetImeEnabled || targetImeSelected) {
            appendLine(
                "目标输入法：已安装 ${booleanLabel(targetImeInstalled)} · " +
                    "已启用 ${booleanLabel(targetImeEnabled)} · " +
                    "当前选中 ${booleanLabel(targetImeSelected)}"
            )
        }

        appendLine()
        appendLine("设备环境")
        appendLine("系统：$systemVersion")
        appendLine("设备：$diagnosticDeviceLabel")
        appendLine("主架构：$primaryArchitecture")
        diagnosticSupportedAbis?.let {
            appendLine("兼容 ABI：$it")
        }

        appendLine()
        appendLine("权限状态")
        appendLine("Shizuku：$diagnosticShizukuStatus")
        diagnosticRootStatus?.let {
            appendLine("Root：$it")
        }

        error?.takeIf(String::isNotBlank)?.let {
            appendLine()
            appendLine("检测错误：$it")
        }
    }

    fun debugDiagnosticText(): String = buildString {
        append(diagnosticText().trimEnd())
        appendLine()
        appendLine()
        appendLine("调试上下文")
        appendLine("诊断格式：v2")
        if (userId >= 0) {
            appendLine("用户空间：User $userId")
        }
        appendLine("模块包名：$modulePackageName")
        targetImePackage?.takeIf(String::isNotBlank)?.let {
            appendLine("目标包名：$it")
        }
        sourcePackage?.takeIf(String::isNotBlank)?.let {
            appendLine("激活包：$it")
        }
        hookTargetProcess?.takeIf(String::isNotBlank)?.let {
            appendLine("目标进程：$it")
        }
        if (hookTargetPid > 0) appendLine("目标 PID：$hookTargetPid")
        if (hookTargetUid > 0) appendLine("目标 UID：$hookTargetUid")

        appendLine()
        appendLine("Hook 诊断")
        appendLine("模块加载：${debugModuleLoadLabel()}")
        hookInstallStatus?.takeIf(String::isNotBlank)?.let {
            appendLine("Hook 安装：${formatHookInstallStatus(it)}")
        }
        hookPoint?.takeIf(String::isNotBlank)?.let {
            appendLine("Hook 点：$it")
        }
        if (hookInstallAt > 0L) appendLine("安装时间：$hookInstallAt")
        // Healthy heartbeats are kept internally for status evaluation. The debug report
        // only needs actionable failures and warnings, otherwise normal activity becomes
        // an ever-changing, low-value diagnostic field.
        if (hookLastIssueAt > 0L) appendLine("最近问题：$hookLastIssueAt")
        appendLine("错误次数：$hookErrorCount")
        appendLine("警告次数：$hookWarningCount")
        hookLastMessage?.takeIf(String::isNotBlank)?.let {
            appendLine("最后错误：$it")
        }

        appendLine()
        appendLine("输入法校验")
        currentImeSecureId?.takeIf(String::isNotBlank)?.let {
            appendLine("Secure 设置值：$it")
        }
        appendLine(
            "来源一致性：${
                when (currentImeSourceConsistent) {
                    true -> "一致"
                    false -> "不一致"
                    null -> "未完成双来源校验"
                }
            }"
        )
        appendLine("目标输入法：${booleanLabel(targetImeInstalled)} · 已启用 ${booleanLabel(targetImeEnabled)} · 当前选中 ${booleanLabel(targetImeSelected)}")
        imeInstalledCount?.let { appendLine("已安装输入法数量：$it") }
        imeEnabledCount?.let { appendLine("已启用输入法数量：$it") }
    }

    private val diagnosticRuntimeLabel: String
        get() {
            val runtime = when {
                moduleState == AboutModuleState.Active && hookHealthy -> "正常"
                moduleState == AboutModuleState.Active && hookObserved -> "异常"
                moduleState == AboutModuleState.Active -> "待验证"
                else -> moduleStatusLabel
            }
            val switch = if (moduleUserEnabled) "已开启" else "已关闭"
            return if (runtime == switch || (!moduleUserEnabled && runtime == "已关闭")) {
                runtime
            } else {
                "$runtime · $switch"
            }
        }

    private val diagnosticFrameworkLabel: String
        get() {
            val name = hookFramework
                ?.trim()
                ?.takeIf(String::isNotBlank)
                ?: (loadingMethodState as? AboutDetectionState.Available)
                    ?.value
                    ?.substringBefore(" · ")
                    ?.trim()
                    ?.takeIf(String::isNotBlank)
            val version = frameworkVersion?.trim()?.takeIf(String::isNotBlank)
            return when {
                name == null -> loadingMethodLabel
                version == null -> name
                version.startsWith(name, ignoreCase = true) -> version
                else -> "$name $version"
            }
        }

    private val diagnosticHookTarget: String?
        get() = hookScopeLabel.takeIf { it != "未检测到" }

    private val diagnosticImeStatus: String
        get() {
            val states = listOf(imeEnabled, defaultIme)
                .map(String::trim)
                .filter(String::isNotBlank)
                .distinct()
            return states.joinToString(" · ").ifBlank { imeSummaryLabel }
        }

    private val diagnosticDeviceLabel: String
        get() {
            val manufacturer = deviceManufacturer.trim()
            val model = deviceModel.trim()
            if (manufacturer.isBlank()) return model
            if (model.isBlank()) return manufacturer
            return if (model.startsWith(manufacturer, ignoreCase = true)) {
                model
            } else {
                "$manufacturer $model"
            }
        }

    private val diagnosticSupportedAbis: String?
        get() = supportedAbis
            .split(Regex("[,，、]"))
            .map(String::trim)
            .filter(String::isNotBlank)
            .distinct()
            .joinToString("、")
            .takeIf(String::isNotBlank)

    private val diagnosticShizukuStatus: String
        get() {
            val status = shizukuStatus.trim()
            val shellAuthorized = privilege.contains("Shizuku", ignoreCase = true) &&
                privilege.contains("Shell", ignoreCase = true) &&
                privilege.contains("已授权")
            if (!shellAuthorized || !status.contains("已授权")) return status
            return "${status.substringBefore(" · 已授权")} · Shell 已授权"
        }

    private val diagnosticRootStatus: String?
        get() = rootStatus?.trim()?.takeIf(String::isNotBlank)?.let { status ->
            when {
                status.contains("未使用") -> "未使用"
                status.contains("已获得") || status.contains("已授权") -> "已授权"
                status.contains("未授权") -> "未授权"
                else -> status
            }
        }

    private fun diagnosticApiLabel(): String? {
        val module = moduleApi?.trim()?.takeIf(String::isNotBlank)
        val framework = frameworkApi?.takeIf { it > 0 }?.toString()
        return when {
            module == null -> framework
            framework == null || framework == module -> module
            else -> "模块 $module · 框架 $framework"
        }
    }

    private fun hookIssueLabel(): String =
        "错误 $hookErrorCount · 警告 $hookWarningCount"

    private fun debugModuleLoadLabel(): String = when {
        moduleState == AboutModuleState.Disabled -> "已关闭"
        hookHealthy -> "已加载"
        hookObserved -> "已加载但异常"
        moduleState == AboutModuleState.Active -> "已注入 · 待验证"
        moduleState == AboutModuleState.Inactive -> "未检测"
        else -> moduleStatusLabel
    }

    private fun formatHookInstallStatus(value: String): String = when (value.lowercase()) {
        "success", "已安装", "成功" -> "成功"
        "failed", "error", "失败" -> "失败"
        "warning", "警告" -> "警告"
        else -> value
    }

    private fun booleanLabel(value: Boolean): String = if (value) "是" else "否"
}
