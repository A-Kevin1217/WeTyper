package com.kevcore.wetyper.ui.about

internal enum class AboutModuleState {
    Checking,
    Active,
    Inactive,
    Error
}

internal sealed interface AboutDetectionState {
    data object Detecting : AboutDetectionState
    data object NotInstalled : AboutDetectionState
    data object NotActivated : AboutDetectionState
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
    val npatchVersion: String? = null,
    val deviceManufacturer: String = "",
    val deviceModel: String = "",
    val systemVersion: String = "",
    val primaryArchitecture: String = "",
    val supportedAbis: String = "",
    val privilege: String = "",
    val shizukuStatus: String = "",
    val rootStatus: String? = null,
    val imeEnabled: String = "",
    val defaultIme: String = "",
    val imeService: String? = null,
    val sourcePackage: String? = null,
    val error: String? = null
) {
    val loadingMethodLabel: String
        get() = when (val state = loadingMethodState) {
            AboutDetectionState.Detecting -> "正在检测…"
            AboutDetectionState.NotInstalled -> "未检测到兼容框架"
            AboutDetectionState.NotActivated -> "模块激活后可检测"
            is AboutDetectionState.Available -> state.value
            AboutDetectionState.Failed -> "检测失败"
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
            AboutModuleState.Active -> "运行正常"
            AboutModuleState.Inactive -> "未激活"
            AboutModuleState.Error -> "环境异常"
        }

    val moduleRuntimeLabel: String
        get() = when (moduleState) {
            AboutModuleState.Checking -> "正在检测模块运行环境…"
            AboutModuleState.Active -> when (val state = loadingMethodState) {
                is AboutDetectionState.Available -> "已通过 ${state.value} 生效"
                else -> "已在兼容框架中生效"
            }
            AboutModuleState.Inactive -> "未在兼容框架中生效"
            AboutModuleState.Error -> "运行环境检测失败"
        }

    val imeSummaryLabel: String
        get() = when {
            imeEnabled == "已启用" && defaultIme == "已设为默认" -> "已启用并设为默认"
            imeEnabled == "已启用" -> "已启用，未设为默认"
            else -> "未启用"
        }

    fun diagnosticText(): String = buildString {
        appendLine("WeTyper：v${normalizeAboutVersionName(appVersionName)} ($appVersionCode)")
        appendLine("模块状态：$moduleStatusLabel")
        appendLine("模块版本：$moduleVersion")
        moduleApi?.let { appendLine("模块 API：$it") }
        appendLine("加载方式：$loadingMethodLabel")
        frameworkVersion?.let { appendLine("框架版本：$it") }
        npatchVersion?.let { appendLine("NPatch 版本：$it") }
        hostVersion?.let { appendLine("宿主版本：$it") }
        appendLine("系统：$systemVersion")
        appendLine("设备厂商：$deviceManufacturer")
        appendLine("设备型号：$deviceModel")
        appendLine("主架构：$primaryArchitecture")
        supportedAbis.takeIf(String::isNotBlank)?.let { appendLine("支持的 ABI：$it") }
        appendLine("特权：$privilege")
        appendLine("Shizuku：$shizukuStatus")
        rootStatus?.let { appendLine("Root：$it") }
        appendLine("输入法启用：$imeEnabled")
        appendLine("默认输入法：$defaultIme")
        imeService?.let { append("输入法服务：$it") }
    }
}
