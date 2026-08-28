package com.kevcore.wetyper.ui.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutUiStateDiagnosticTest {
    @Test
    fun diagnosticTextGroupsEnvironmentAndRemovesDuplicateFields() {
        val state = AboutUiState(
            loading = false,
            moduleState = AboutModuleState.Active,
            appVersionName = "1.4beta",
            appVersionCode = 474,
            moduleVersion = "v1.4-beta (474)",
            hostVersion = "3.5.3 (55201)",
            moduleApi = "102",
            loadingMethodState = AboutDetectionState.Available("NPatch · 本地模式"),
            frameworkVersion = "1.0.7 (757)",
            frameworkCoreVersion = "v2.2-core (3101)",
            frameworkMode = "本地模式",
            frameworkApi = 102,
            deviceManufacturer = "Xiaomi",
            deviceModel = "23113RKC6C",
            systemVersion = "Android 16 (API 36)",
            primaryArchitecture = "arm64-v8a",
            supportedAbis = "arm64-v8a, armeabi-v7a, armeabi",
            privilege = "Shizuku · Shell · 已授权",
            shizukuStatus = "服务运行中 · 已授权",
            rootStatus = "当前未使用 Root 权限",
            moduleUserEnabled = true,
            hookObserved = true,
            hookHealthy = true,
            hookHostPackage = "com.tencent.wetype",
            hookHostAppName = "微信输入法",
            hookFramework = "NPatch",
            imeState = AboutImeState.EnabledAndDefault,
            imeEnabled = "已启用",
            defaultIme = "已设为默认",
            currentImeId = "com.tencent.wetype/.plugin.hld.WxHldService",
            currentImePackage = "com.tencent.wetype",
            currentImeServiceClass = "com.tencent.wetype.plugin.hld.WxHldService",
            currentImeSource = AboutImeSource.InputMethodManager,
            sourcePackage = "com.tencent.wetype"
        )

        val text = state.diagnosticText().trimEnd()

        assertEquals(
            """
            WeTyper v1.4-beta (474)
            运行状态：正常 · 已开启
            API 版本：102
            诊断格式：v2
            模块包名：com.kevcore.wetyper

            加载环境
            框架：NPatch 1.0.7 (757)
            框架核心：v2.2-core (3101)
            加载方式：本地模式
            当前 Hook 作用域：微信输入法 · com.tencent.wetype
            模块加载：已加载

            宿主信息
            宿主版本：3.5.3 (55201)
            当前选中输入法：com.tencent.wetype/.plugin.hld.WxHldService
            输入法状态：已启用 · 已设为默认

            设备环境
            系统：Android 16 (API 36)
            设备：Xiaomi 23113RKC6C
            主架构：arm64-v8a
            兼容 ABI：arm64-v8a、armeabi-v7a、armeabi

            权限状态
            Shizuku：服务运行中 · Shell 已授权
            Root：未使用
            """.trimIndent(),
            text
        )
        assertFalse(text.contains("目标包名："))
        listOf(
            "模块版本：",
            "模块开关：",
            "加载状态：",
            "注入方式：",
            "框架 API：",
            "Hook 框架：",
            "激活来源：",
            "特权："
        ).forEach { duplicateLabel ->
            assertFalse(text.contains(duplicateLabel))
        }
    }

    @Test
    fun diagnosticTextPreservesDifferentModuleAndFrameworkApisAndHookErrors() {
        val text = AboutUiState(
            moduleState = AboutModuleState.Error,
            appVersionName = "1.4beta",
            appVersionCode = 474,
            moduleApi = "102",
            frameworkApi = 101,
            loadingMethodState = AboutDetectionState.Available("LSPatch · 集成模式"),
            frameworkVersion = "0.7 (99)",
            frameworkMode = "集成模式",
            moduleUserEnabled = true,
            hookObserved = true,
            hookHealthy = false,
            hookErrorCount = 2,
            hookWarningCount = 1,
            hookHostPackage = "com.tencent.wetype",
            hookHostAppName = "微信输入法",
            imeEnabled = "已启用",
            defaultIme = "未设为默认",
            systemVersion = "Android 16 (API 36)",
            deviceManufacturer = "Xiaomi",
            deviceModel = "23113RKC6C",
            primaryArchitecture = "arm64-v8a",
            shizukuStatus = "服务未运行"
        ).diagnosticText()

        assertTrue(text.contains("API 版本：模块 102 · 框架 101"))
        assertTrue(text.contains("Hook 状态：错误 2 · 警告 1"))
        assertTrue(text.contains("当前 Hook 作用域：微信输入法 · com.tencent.wetype"))
    }

    @Test
    fun debugDiagnosticTextContainsRuntimeEvidenceWithoutDuplicatingTheCompactReport() {
        val state = AboutUiState(
            moduleState = AboutModuleState.Active,
            moduleUserEnabled = true,
            hookObserved = true,
            hookHealthy = true,
            hookInstallStatus = "success",
            hookPoint = "InputMethodService.onCreate",
            hookTargetProcess = "com.tencent.wetype",
            hookTargetPid = 12345,
            hookTargetUid = 10123,
            hookLastSuccessAt = 1000L,
            currentImeId = "com.tencent.wetype/.plugin.hld.WxHldService",
            currentImeSecureId = "com.tencent.wetype/.plugin.hld.WxHldService",
            currentImeSourceConsistent = true,
            targetImeInstalled = true,
            targetImeEnabled = true,
            targetImeSelected = true,
            userId = 0
        )

        val compact = state.diagnosticText()
        val debug = state.debugDiagnosticText()

        assertTrue(debug.contains("用户空间：User 0"))
        assertTrue(debug.contains("目标进程：com.tencent.wetype"))
        assertTrue(debug.contains("目标 PID：12345"))
        assertTrue(debug.contains("Hook 安装：成功"))
        assertTrue(debug.contains("Hook 点：InputMethodService.onCreate"))
        assertTrue(debug.contains("来源一致性：一致"))
        assertFalse(debug.contains("最近成功："))
        assertTrue(compact.contains("诊断格式：v2"))
        assertTrue(compact.contains("模块包名：com.kevcore.wetyper"))
        assertTrue(compact.contains("用户空间：User 0"))
        assertFalse(compact.contains("Hook 点："))
        assertFalse(compact.contains("来源一致性："))
    }

    @Test
    fun compactDiagnosticShowsOnlyProblemsWhenHookIsNotHealthy() {
        val text = AboutUiState(
            moduleState = AboutModuleState.Error,
            moduleUserEnabled = true,
            hookObserved = true,
            hookHealthy = false,
            hookErrorCount = 2,
            hookWarningCount = 1,
            hookHostPackage = "com.tencent.wetype"
        ).diagnosticText()

        assertTrue(text.contains("Hook 状态：错误 2 · 警告 1"))
        assertFalse(text.contains("触发次数"))
        assertFalse(text.contains("最近成功"))
    }

    @Test
    fun hookScopeFallsBackToPackageWhenApplicationNameIsMissing() {
        val state = AboutUiState(
            hookHealthy = true,
            hookHostPackage = "com.tencent.wetype"
        )

        assertEquals("com.tencent.wetype", state.hookScopeLabel)
        assertEquals("com.tencent.wetype", state.imeRuntimeLabel)
    }
}
