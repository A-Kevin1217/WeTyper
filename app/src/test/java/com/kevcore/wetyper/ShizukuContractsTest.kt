package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: ShizukuAuthorizationEventPolicyTest.kt
class ShizukuAuthorizationEventPolicyTest {
    @Test fun duplicateWaitingAndTerminalCallbacksDoNotCreateNewEvents() {
        val waiting = ShizukuAuthorizationEventPolicy.begin(ShizukuAuthorizationEventPolicy.State())
        assertEquals("shizuku-auth:1:requesting", waiting.eventKey)
        val granted = ShizukuAuthorizationEventPolicy.finish(
            waiting.state,
            ShizukuAuthorizationEventPolicy.Phase.Granted
        )
        assertEquals("shizuku-auth:1:granted", granted.eventKey)
        assertNull(ShizukuAuthorizationEventPolicy.finish(granted.state, ShizukuAuthorizationEventPolicy.Phase.Granted).eventKey)
        assertNull(ShizukuAuthorizationEventPolicy.finish(granted.state, ShizukuAuthorizationEventPolicy.Phase.Denied).eventKey)
    }
    @Test fun deniedOperationCanBeRetriedWithANewGeneration() {
        val first = ShizukuAuthorizationEventPolicy.begin(ShizukuAuthorizationEventPolicy.State())
        val denied = ShizukuAuthorizationEventPolicy.finish(first.state, ShizukuAuthorizationEventPolicy.Phase.Denied)
        val retry = ShizukuAuthorizationEventPolicy.begin(denied.state)
        assertNotEquals(first.eventKey, retry.eventKey)
        assertEquals(2L, retry.state.generation)
    }
    @Test fun explicitRetryWhileWaitingAlsoGetsANewGeneration() {
        val first = ShizukuAuthorizationEventPolicy.begin(ShizukuAuthorizationEventPolicy.State())
        val retry = ShizukuAuthorizationEventPolicy.begin(first.state)
        assertEquals(2L, retry.state.generation)
        assertNotEquals(first.eventKey, retry.eventKey)
    }
    @Test fun requestingMayReachEachTerminalStateOnce() {
        ShizukuAuthorizationEventPolicy.Phase.values()
            .filter { it == ShizukuAuthorizationEventPolicy.Phase.Granted || it == ShizukuAuthorizationEventPolicy.Phase.Denied || it == ShizukuAuthorizationEventPolicy.Phase.TimedOut }
            .forEach { terminal ->
                val request = ShizukuAuthorizationEventPolicy.begin(ShizukuAuthorizationEventPolicy.State())
                val result = ShizukuAuthorizationEventPolicy.finish(request.state, terminal)
                assertTrue(result.eventKey!!.endsWith(terminal.name.lowercase()))
                assertNull(ShizukuAuthorizationEventPolicy.finish(result.state, terminal).eventKey)
            }
    }
    @Test fun persistedSemanticKeyPreventsActivityRecreationAndHotReloadReplay() {
        val publication = SettingsTopbarStatusPolicy.Publication(
            "Shizuku 授权成功",
            "shizuku-auth:7:granted"
        )
        val first = SettingsTopbarStatusPolicy.decidePublication(publication, null)
        assertTrue(first.pulse)
        val recreated = SettingsTopbarStatusPolicy.decidePublication(publication, first.consumedEventKey)
        assertFalse(recreated.pulse)
        assertTrue(recreated.updateMessage)
    }
    @Test fun repeatedObservationUpdatesCapsuleWithoutExpandingIt() {
        val observation = SettingsTopbarStatusPolicy.Publication(
            "Shizuku 未授权（需要用户主动授权）",
            "shizuku-observation:unauthorized",
            requestAttention = false
        )
        val decision = SettingsTopbarStatusPolicy.decidePublication(observation, null)
        assertTrue(decision.updateMessage)
        assertFalse(decision.pulse)
    }
}

// Source: ShizukuImeRestartPolicyTest.kt
class ShizukuImeRestartPolicyTest {
    @Test fun restartTargetPackageIsResolvedDynamically() {
        val plan = ShizukuImeRestartPolicy.plan("com.repacked.wetype/com.tencent.wetype.plugin.hld.WxHldService")
        assertTrue(plan.allowed)
        assertEquals(listOf("/system/bin/am", "force-stop", "com.repacked.wetype"), plan.command)
        assertEquals(
            "com.dynamic.host",
            ShizukuImeRestartPolicy.resolveTargetPackage("", "com.dynamic.host")
        )
        assertEquals(
            listOf("/system/bin/am", "force-stop", "com.dynamic.host"),
            ShizukuImeRestartPolicy.plan("", "com.dynamic.host").command
        )
        assertFalse(ShizukuImeRestartPolicy.plan("", "bad package").allowed)
    }
    @Test fun permissionStatesFailClosed() {
        assertEquals("Shizuku 未运行或服务未连接", ShizukuImeRestartPolicy.permissionState(false, false, false))
        assertEquals("等待授权", ShizukuImeRestartPolicy.permissionState(true, false, false))
        assertEquals("已授权", ShizukuImeRestartPolicy.permissionState(true, true, false))
        assertEquals("授权被拒绝，请在 Shizuku 中重新授权", ShizukuImeRestartPolicy.permissionState(true, false, true))
    }
    @Test fun rootSuccessWinsAndFallbackMessagesNameTheActualBackend() {
        val root = ShizukuImeRestartPolicy.backendAfterRoot(true, null, false, true)
        assertEquals(ShizukuImeRestartPolicy.Backend.ROOT, root.backend)
        assertTrue(root.message.contains("Root"))
        assertFalse(root.message.contains("Shizuku 不可用"))
        val fallback = ShizukuImeRestartPolicy.backendAfterRoot(false, "执行失败", true, true)
        assertEquals(ShizukuImeRestartPolicy.Backend.SHIZUKU, fallback.backend)
        assertTrue(fallback.message.contains("Root 执行失败"))
        assertTrue(fallback.message.contains("Shizuku"))
        val failed = ShizukuImeRestartPolicy.backendAfterRoot(false, "未授权", false, true)
        assertEquals(ShizukuImeRestartPolicy.Backend.NONE, failed.backend)
        assertTrue(failed.message.contains("Root 未授权"))
        assertTrue(failed.message.contains("Shizuku 不可用"))
    }
    @Test fun privilegeSelectionIsOptionalRootThenShizukuWithoutOrdinaryPermissionFallback() {
        assertEquals(OptionalImeRestartPrivilegePolicy.Backend.Root,
            OptionalImeRestartPrivilegePolicy.choose(true, true).backend)
        assertEquals(OptionalImeRestartPrivilegePolicy.Backend.Shizuku,
            OptionalImeRestartPrivilegePolicy.choose(false, true).backend)
        val unavailable = OptionalImeRestartPrivilegePolicy.choose(false, false)
        assertEquals(OptionalImeRestartPrivilegePolicy.Backend.Unavailable, unavailable.backend)
        assertTrue(unavailable.message.contains("其他模块功能不受影响"))
        assertFalse(OptionalImeRestartPrivilegePolicy.mayExecute(false, true, OptionalImeRestartPrivilegePolicy.Backend.Root))
        assertFalse(OptionalImeRestartPrivilegePolicy.mayExecute(true, false, OptionalImeRestartPrivilegePolicy.Backend.Shizuku))
        assertTrue(OptionalImeRestartPrivilegePolicy.confirmationText(
            OptionalImeRestartPrivilegePolicy.Backend.Shizuku,
            "com.dynamic.host"
        ).contains("com.dynamic.host"))
    }
    @Test fun manifestAndDependenciesExposeOptionalShizukuOnly() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val gradle = File("build.gradle").readText()
        assertTrue(manifest.contains("moe.shizuku.manager.permission.API_V23"))
        assertTrue(manifest.contains("rikka.shizuku.ShizukuProvider"))
        assertTrue(gradle.contains("dev.rikka.shizuku:api:13.1.5"))
        assertFalse(manifest.contains("android.permission.WRITE_SECURE_SETTINGS"))
    }
    @Test fun sourceUsesUserServiceAndDoesNotUseOrdinaryShellOrLoop() {
        val source = File("src/main/java/com/kevcore/wetyper/ShizukuImeRestartUserService.kt").readText()
        assertTrue(source.contains("ProcessBuilder(plan.command)"))
        assertTrue(source.contains("force-stop"))
        assertFalse(source.contains("Runtime.getRuntime().exec"))
        assertFalse(source.contains("while (true)"))
        val controller = File("src/main/java/com/kevcore/wetyper/ShizukuImeRestartController.kt").readText()
        assertTrue(controller.contains("requestPermissionExplicitly"))
        assertTrue(controller.contains("if (!confirmed)"))
        assertTrue(controller.contains("val root = runRoot(plan.command)"))
        assertTrue(controller.contains("backendAfterRoot"))
        assertTrue(controller.contains("Root 已执行进程重载；请重新打开微信输入法以应用配置"))
        assertTrue(controller.contains("Shizuku 已执行进程重载；请重新打开微信输入法以应用配置"))
        assertTrue(controller.contains("channel=shizuku-preferred target=${'$'}targetPackage"))
        assertTrue(controller.contains("Shizuku.bindUserService"))
        assertFalse(controller.contains("requestPermissionExplicitly() // auto"))
    }
}
