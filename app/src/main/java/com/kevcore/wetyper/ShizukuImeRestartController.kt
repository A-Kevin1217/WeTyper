package com.kevcore.wetyper

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.xposed.wetypehook.ModuleActivationTracker
import com.topjohnwu.superuser.Shell
import rikka.shizuku.Shizuku
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val ROOT_PROBE_ATTEMPTS = 3
private const val ROOT_PROBE_RETRY_DELAY_MS = 120L
private const val ROOT_SHELL_TIMEOUT_SECONDS = 3L
private const val ROOT_COMMAND_TIMEOUT_SECONDS = 2L
private const val ROOT_PROBE_CACHE_TTL_MS = 1_500L
private val ROOT_EXECUTABLE_CANDIDATES = listOf(
    "su",
    "/system/bin/su",
    "/system/xbin/su",
    "/sbin/su",
    "/vendor/bin/su",
    "/data/adb/ksu/bin/su",
    "/data/adb/magisk/su"
)
private val ROOT_COMMAND_ARGUMENTS = listOf("-c", "id -u")

private fun outputProvesRoot(output: String): Boolean =
    output.lineSequence().any { line ->
        val value = line.trim()
        value == "0" ||
            value.startsWith("uid=0") ||
            value.substringBefore(' ').endsWith("=0") ||
            value.contains(" uid=0")
    }

private fun compactProbeOutput(output: String): String =
    output.replace('\n', ' ').replace('\r', ' ').trim().take(120)

private fun newRootShell(): Shell? {
    val shell = runCatching {
        // Build a fresh auto-root shell instead of putting `su` into a normal shell's
        // initialization command list. The latter can leave libsu with a non-root cached
        // shell on providers that expose a delayed or daemon-backed su implementation.
        Shell.Builder.create()
            .setTimeout(ROOT_SHELL_TIMEOUT_SECONDS)
            .build()
    }.getOrNull() ?: return null
    if (shell.isRoot) return shell
    runCatching { shell.close() }
    return null
}

private fun shellHasRootUid(shell: Shell): Boolean {
    val result = shell.newJob().add("id -u").exec()
    val output = (result.out + result.err).joinToString("\n")
    val commandConfirmsRoot = result.isSuccess && outputProvesRoot(output)
    val libsuConfirmsRoot = shell.isRoot
    Log.i(
        "WeTyperRoot",
        "libsu uid probe shellRoot=$libsuConfirmsRoot commandSuccess=${result.isSuccess} " +
            "output=${compactProbeOutput(output)}"
    )
    return libsuConfirmsRoot && (commandConfirmsRoot || output.isBlank())
}

private sealed interface RootCommandProbe {
    data object Granted : RootCommandProbe
    data object Denied : RootCommandProbe
    data object Unknown : RootCommandProbe
}

private fun directSuProbe(): RootCommandProbe {
    var startedCommand = false
    var completedCommand = false
    for (executable in ROOT_EXECUTABLE_CANDIDATES) {
        // File.canExecute() is not reliable for Android system partitions when called from an
        // app UID. Let ProcessBuilder perform the real access check instead.
        if (executable != "su" && !File(executable).exists()) {
            continue
        }
        val process = runCatching {
            ProcessBuilder(listOf(executable) + ROOT_COMMAND_ARGUMENTS)
                .redirectErrorStream(true)
                .start()
        }.getOrElse {
            Log.d(
                "WeTyperRoot",
                "su probe start failed executable=$executable type=${it.javaClass.simpleName}"
            )
            continue
        }
        startedCommand = true
        try {
            val completed = process.waitFor(ROOT_COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!completed) {
                process.destroyForcibly()
                Log.w("WeTyperRoot", "su probe timed out executable=$executable")
                continue
            }
            completedCommand = true
            val output = runCatching {
                process.inputStream.bufferedReader().use { it.readText() }
            }.getOrDefault("")
            val uidIsRoot = outputProvesRoot(output)
            val exitCode = process.exitValue()
            Log.i(
                "WeTyperRoot",
                "su probe executable=$executable args=$ROOT_COMMAND_ARGUMENTS exit=$exitCode " +
                    "rootUid=$uidIsRoot output=${compactProbeOutput(output)}"
            )
            if (exitCode == 0 && uidIsRoot) {
                return RootCommandProbe.Granted
            }
        } finally {
            runCatching { process.inputStream.close() }
            runCatching { process.destroy() }
        }
    }
    return when {
        completedCommand -> RootCommandProbe.Denied
        startedCommand -> RootCommandProbe.Unknown
        else -> RootCommandProbe.Unknown
    }
}

private fun libsuPermissionProbe(): RootCommandProbe {
    val appGranted = runCatching { Shell.isAppGrantedRoot() }.getOrNull()
    Log.i(
        "WeTyperRoot",
        "libsu permission probe appGranted=$appGranted appUid=${android.os.Process.myUid()}"
    )
    if (appGranted == true) return RootCommandProbe.Granted

    val commandResult = runCatching {
        Shell.cmd("id -u").exec()
    }.getOrNull()
    if (commandResult != null) {
        val output = (commandResult.out + commandResult.err).joinToString("\n")
        val uidIsRoot = commandResult.isSuccess && outputProvesRoot(output)
        Log.i(
            "WeTyperRoot",
            "libsu command probe success=${commandResult.isSuccess} code=${commandResult.code} " +
                "rootUid=$uidIsRoot output=${compactProbeOutput(output)}"
        )
        if (uidIsRoot) return RootCommandProbe.Granted
    } else {
        Log.w("WeTyperRoot", "libsu command probe returned no result")
    }

    return when (appGranted) {
        false -> RootCommandProbe.Denied
        else -> RootCommandProbe.Unknown
    }
}

/** Explicit, optional Shizuku controller. It never asks for permission until requestPermission is called. */
class ShizukuImeRestartController(
    private val context: Context,
    private val onStatus: (SettingsTopbarStatusPolicy.Publication) -> Unit
) {
    data class PermissionSnapshot(
        val serviceRunning: Boolean,
        val authorized: Boolean,
        val error: String? = null
    )

    companion object {
        const val REQUEST_CODE = 2241
        private const val KEY_AUTH_GENERATION = "shizuku_auth_generation"
        private const val KEY_AUTH_PHASE = "shizuku_auth_phase"
        private const val KEY_PENDING_RESTART_IME = "shizuku_pending_restart_ime"
        private val rootProbeLock = Any()
        private val rootPrewarmInFlight = AtomicBoolean(false)
        @Volatile
        private var cachedRootPermission: Boolean? = null
        @Volatile
        private var cachedRootPermissionAt: Long = 0L

        /**
         * Reads the actual ability of this app UID to obtain uid 0.
         *
         * The short cache prevents the guide from launching several expensive su probes during
         * one recomposition, while forceRefresh keeps the explicit "重新检测" action truthful.
         */
        fun rootPermissionGranted(forceRefresh: Boolean = false): Boolean? {
            synchronized(rootProbeLock) {
                val now = SystemClock.elapsedRealtime()
                val cached = cachedRootPermission
                if (!forceRefresh &&
                    cached != null &&
                    now - cachedRootPermissionAt <= ROOT_PROBE_CACHE_TTL_MS
                ) {
                    Log.i(
                        "WeTyperRoot",
                        "root probe cache result=$cached age=${now - cachedRootPermissionAt}ms " +
                            "process=${runCatching { android.app.Application.getProcessName() }.getOrDefault("")}"
                    )
                    return cached
                }
                var sawDenied = false
                var sawUnknown = false
                repeat(ROOT_PROBE_ATTEMPTS) { attempt ->
                    // Direct su is the source of truth for the permission shown in the guide.
                    // KernelSU grants this exact command to the app UID even when libsu's
                    // cached PATH state is still null or false.
                    when (directSuProbe()) {
                        RootCommandProbe.Granted -> {
                            Log.i(
                                "WeTyperRoot",
                                "root probe granted source=direct-su attempt=${attempt + 1} " +
                                    "uid=${android.os.Process.myUid()} " +
                                    "process=${runCatching { android.app.Application.getProcessName() }.getOrDefault("")}"
                            )
                            cachedRootPermission = true
                            cachedRootPermissionAt = SystemClock.elapsedRealtime()
                            return true
                        }
                        RootCommandProbe.Denied -> sawDenied = true
                        RootCommandProbe.Unknown -> sawUnknown = true
                    }

                    when (libsuPermissionProbe()) {
                        RootCommandProbe.Granted -> {
                        Log.i(
                            "WeTyperRoot",
                            "root probe granted source=libsu-permission attempt=${attempt + 1} " +
                                "uid=${android.os.Process.myUid()} " +
                                "process=${runCatching { android.app.Application.getProcessName() }.getOrDefault("")}"
                            )
                            cachedRootPermission = true
                            cachedRootPermissionAt = SystemClock.elapsedRealtime()
                            return true
                        }
                        RootCommandProbe.Denied -> sawDenied = true
                        RootCommandProbe.Unknown -> sawUnknown = true
                    }

                    val libsuResult = runCatching {
                        val shell = newRootShell() ?: return@runCatching null
                        try {
                            shellHasRootUid(shell)
                        } finally {
                            runCatching { shell.close() }
                        }
                    }.getOrElse {
                        sawUnknown = true
                        Log.w(
                            "WeTyperRoot",
                            "libsu probe failed attempt=${attempt + 1} type=${it.javaClass.simpleName}"
                        )
                        null
                    }
                    if (libsuResult == true) {
                        Log.i(
                            "WeTyperRoot",
                            "root probe granted source=libsu attempt=${attempt + 1} " +
                            "uid=${android.os.Process.myUid()} " +
                            "process=${runCatching { android.app.Application.getProcessName() }.getOrDefault("")}"
                        )
                        cachedRootPermission = true
                        cachedRootPermissionAt = SystemClock.elapsedRealtime()
                        return true
                    }
                    if (libsuResult == null) {
                        sawUnknown = true
                    }
                    if (attempt < ROOT_PROBE_ATTEMPTS - 1) {
                        runCatching { Thread.sleep(ROOT_PROBE_RETRY_DELAY_MS) }
                    }
                }
                val result = when {
                    sawDenied && !sawUnknown -> false
                    sawDenied || sawUnknown -> null
                    else -> false
                }
                cachedRootPermission = result
                cachedRootPermissionAt = SystemClock.elapsedRealtime()
                Log.i(
                    "WeTyperRoot",
                    "root probe finished result=$result denied=$sawDenied unknown=$sawUnknown"
                )
                return result
            }
        }

        /**
         * Creates a fresh root shell using the same path as the visible Root probe.
         * Callers own the returned shell and must close it.
         */
        internal fun rootShellOrNull(): Shell? = newRootShell()

        fun prewarmRootPermissionProbe() {
            if (!rootPrewarmInFlight.compareAndSet(false, true)) return
            Thread(
                {
                    runCatching {
                        rootPermissionGranted(forceRefresh = true)
                    }.onFailure {
                        Log.w(
                            "WeTyperRoot",
                            "root probe prewarm failed type=${it.javaClass.simpleName}"
                        )
                    }.also {
                        rootPrewarmInFlight.set(false)
                    }
                },
                "WeTyper-RootProbe"
            ).apply {
                isDaemon = true
                start()
            }
        }
    }

    private data class RootAttempt(
        val available: Boolean,
        val succeeded: Boolean,
        val failure: String,
        val exitCode: Int? = null,
        val output: String = ""
    )

    private data class ShizukuProbe(
        val binderReady: Boolean,
        val authorized: Boolean?,
        val error: String? = null
    ) {
        val usable: Boolean get() = binderReady && authorized == true && error == null
    }

    private val consentPrefs = context.getSharedPreferences(
        OptionalRestartConsentPolicy.PREFS,
        Context.MODE_PRIVATE
    )
    private var connection: ServiceConnection? = null
    private var args: Shizuku.UserServiceArgs? = null
    private var service: IShizukuImeRestartService? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var bindTimeout: Runnable? = null
    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        val authorization = readAuthorizationState()
        if (authorization.phase == ShizukuAuthorizationEventPolicy.Phase.Requesting) {
            if (hasPermission()) {
                completeGrantedAuthorization()
            } else {
                // Sticky delivery after Activity recreation restores the current status but keeps
                // the already-consumed generation quiet and never reopens system permission UI.
                publish(
                    "Shizuku 等待授权，请在系统对话框中确认",
                    ShizukuAuthorizationEventPolicy.key(authorization),
                    requestAttention = false
                )
            }
        } else {
            publishObservation(status())
        }
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        if (readAuthorizationState().phase == ShizukuAuthorizationEventPolicy.Phase.Requesting) {
            finishAuthorization(ShizukuAuthorizationEventPolicy.Phase.TimedOut, "Shizuku 服务已断开")
        } else {
            publishObservation("Shizuku 服务已断开")
        }
    }
    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode != REQUEST_CODE) return@OnRequestPermissionResultListener
        val outcome = if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            ShizukuAuthorizationEventPolicy.Phase.Granted
        } else {
            ShizukuAuthorizationEventPolicy.Phase.Denied
        }
        val transition = ShizukuAuthorizationEventPolicy.finish(readAuthorizationState(), outcome)
        val eventKey = transition.eventKey ?: return@OnRequestPermissionResultListener
        val pendingIme = consentPrefs.getString(KEY_PENDING_RESTART_IME, null)
        writeAuthorizationState(transition.state, pendingImeId = null)
        if (outcome == ShizukuAuthorizationEventPolicy.Phase.Granted) {
            consentPrefs.edit().putBoolean(OptionalRestartConsentPolicy.KEY_DECLINED, false).apply()
            publish("Shizuku 授权成功", eventKey)
            if (!pendingIme.isNullOrBlank()) restart(pendingIme, confirmed = true)
        } else {
            publish("Shizuku 授权被拒绝", eventKey)
        }
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener, mainHandler)
        Shizuku.addBinderDeadListener(binderDeadListener, mainHandler)
        Shizuku.addRequestPermissionResultListener(permissionResultListener, mainHandler)
    }

    internal fun authorizationIntroState(userExplicitlyOpenedSettings: Boolean = false): OptionalRestartConsentPolicy.Prompt =
        OptionalRestartConsentPolicy.prompt(
            introShown = consentPrefs.getBoolean(OptionalRestartConsentPolicy.KEY_INTRO_SHOWN, false),
            declined = consentPrefs.getBoolean(OptionalRestartConsentPolicy.KEY_DECLINED, false),
            userExplicitlyOpenedSettings = userExplicitlyOpenedSettings
        )

    fun markAuthorizationIntroShown() {
        consentPrefs.edit().putBoolean(OptionalRestartConsentPolicy.KEY_INTRO_SHOWN, true).apply()
    }

    fun declineOptionalAuthorization() {
        consentPrefs.edit()
            .putBoolean(OptionalRestartConsentPolicy.KEY_INTRO_SHOWN, true)
            .putBoolean(OptionalRestartConsentPolicy.KEY_DECLINED, true)
            .apply()
        publishNew("已记住取消选择；后续不再弹出授权引导，普通重载仍可使用")
    }

    fun restoreOptionalAuthorizationEntry() {
        consentPrefs.edit().putBoolean(OptionalRestartConsentPolicy.KEY_DECLINED, false).apply()
        publishNew("已恢复可选授权入口；仍只会在你主动点击时申请")
    }

    fun ordinaryReloadNotice() {
        publishNew(OptionalRestartConsentPolicy.ordinaryReloadMessage())
    }

    fun hasPermission(): Boolean =
        runCatching {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

    fun status(): String = when {
        !runCatching { Shizuku.pingBinder() }.getOrDefault(false) -> "Shizuku 未运行或服务未连接"
        runCatching { Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED }.getOrDefault(false) -> "Shizuku 已授权"
        else -> "Shizuku 未授权（需要用户主动授权）"
    }

    fun permissionSnapshot(): PermissionSnapshot {
        val probe = probeShizuku()
        return PermissionSnapshot(
            serviceRunning = probe.binderReady,
            authorized = probe.usable,
            error = probe.error
        )
    }

    fun requestPermissionFromStatusCapsule(pendingImeId: String? = null) {
        // A capsule double tap is an explicit manual retry, so an earlier optional-intro decline
        // must not suppress the system authorization dialog forever.
        consentPrefs.edit().putBoolean(OptionalRestartConsentPolicy.KEY_DECLINED, false).apply()
        requestPermissionExplicitly(pendingImeId)
    }

    fun requestPermissionExplicitly(pendingImeId: String? = null) {
        val declined = consentPrefs.getBoolean(OptionalRestartConsentPolicy.KEY_DECLINED, false)
        if (!OptionalRestartConsentPolicy.shouldRequestAuthorization(true, declined)) {
            return publishNew(OptionalRestartConsentPolicy.privilegedRequiredMessage(true))
        }
        // Every explicit user retry is a new generation, including a deliberate double tap while
        // the previous generation is still waiting. Passive/sticky callbacks never call here.
        val begin = ShizukuAuthorizationEventPolicy.begin(readAuthorizationState())
        writeAuthorizationState(begin.state, pendingImeId)
        markAuthorizationIntroShown()
        runCatching {
            if (!Shizuku.pingBinder()) {
                finishAuthorization(ShizukuAuthorizationEventPolicy.Phase.TimedOut, "Shizuku 未运行，请先启动 Shizuku")
                return
            }
            if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                finishAuthorization(ShizukuAuthorizationEventPolicy.Phase.Granted, "Shizuku 已授权")
                if (!pendingImeId.isNullOrBlank()) restart(pendingImeId, confirmed = true)
            } else {
                Shizuku.requestPermission(REQUEST_CODE)
                publish("Shizuku 等待授权，请在系统对话框中确认", begin.eventKey!!)
            }
        }.onFailure {
            finishAuthorization(
                ShizukuAuthorizationEventPolicy.Phase.TimedOut,
                "Shizuku 权限检查失败：${it.message ?: "未知错误"}"
            )
        }
    }

    fun restart(
        currentImeId: String,
        confirmed: Boolean,
        allowShizukuFallback: Boolean = true,
        requestId: String? = null
    ) {
        if (!confirmed) return publishNew("已取消，未执行任何操作")
        val targetPackage = resolveRestartTargetPackage(currentImeId)
        val plan = ShizukuImeRestartPolicy.plan(currentImeId, targetPackage)
        if (!plan.allowed) return publishNew(plan.reason)
        val diagnosticId = requestId?.takeLast(12) ?: "manual"
        publishNew(if (hasPermission()) "正在使用已授权 Shizuku 重载输入法…" else "正在检测 Root/Shizuku 重载通道…")
        Thread {
            val shizukuFirst = probeShizuku()
            mainHandler.post {
                if (allowShizukuFallback && shizukuFirst.usable) {
                    updateFallbackNoticeAcknowledgement(rootAvailable = false, shizukuAuthorized = true)
                    android.util.Log.i(
                        "WeTyperReload",
                        "restart transport id=$diagnosticId channel=shizuku-preferred target=$targetPackage " +
                            "authorized=true channel=shizuku-preferred authorized=true"
                    )
                    bindAndRun(currentImeId, targetPackage, diagnosticId)
                    return@post
                }
            }
            if (allowShizukuFallback && shizukuFirst.usable) return@Thread
            val root = runRoot(plan.command)
            mainHandler.post {
                android.util.Log.i(
                    "WeTyperReload",
                    "restart transport id=$diagnosticId channel=root available=${root.available} " +
                        "target=$targetPackage exit=${root.exitCode ?: -1} dispatched=${root.succeeded} output=${root.output.take(96)}"
                )
                if (root.succeeded) {
                    updateFallbackNoticeAcknowledgement(rootAvailable = true, shizukuAuthorized = null)
                    publishNew("Root 已执行进程重载；请重新打开微信输入法以应用配置")
                    return@post
                }
                val shizuku = if (allowShizukuFallback && shizukuFirst.usable) shizukuFirst else probeShizuku()
                val decision = ShizukuImeRestartPolicy.backendAfterRoot(
                    rootSucceeded = root.succeeded,
                    rootFailure = root.failure,
                    shizukuAvailable = allowShizukuFallback && shizuku.usable,
                    allowFallback = allowShizukuFallback
                )
                val fallbackNotice = updateFallbackNoticeAcknowledgement(
                    rootAvailable = root.available,
                    shizukuAuthorized = shizuku.authorized
                )
                if (decision.backend == ShizukuImeRestartPolicy.Backend.NONE && !allowShizukuFallback) {
                    publishNew("Root ${root.failure.ifBlank { "不可用" }}；未允许 Shizuku 降级")
                    return@post
                }
                if (!shizuku.usable) {
                    publishNew("Root ${root.failure.ifBlank { "不可用" }}；${shizuku.error ?: when {
                        !shizuku.binderReady -> "Shizuku 未运行或服务未连接"
                        shizuku.authorized == false -> "Shizuku 未授权（需要用户主动授权）"
                        else -> "Shizuku 权限检查失败"
                    }}")
                    return@post
                }
                if (fallbackNotice) {
                    publishNew("Root ${root.failure.ifBlank { "不可用" }}，本次将改用已授权的 Shizuku 重载")
                } else if (root.available) {
                    // Root exists but this command failed: unlike the acknowledged no-Root state,
                    // this is a current execution failure and must remain visible before fallback.
                    publishNew("Root ${root.failure.ifBlank { "执行失败" }}，正在改用 Shizuku 重载")
                }
                android.util.Log.i(
                    "WeTyperReload",
                    "restart fallback id=$diagnosticId channel=shizuku target=$targetPackage authorized=${shizuku.authorized == true}"
                )
                bindAndRun(currentImeId, targetPackage, diagnosticId)
            }
        }.start()
    }

    private fun resolveRestartTargetPackage(currentImeId: String): String {
        val dynamicHost = runCatching {
            ModuleActivationTracker.readStatus(context).sourcePackage
        }.getOrNull()
        return ShizukuImeRestartPolicy.resolveTargetPackage(currentImeId, dynamicHost)
    }

    private fun probeShizuku(): ShizukuProbe {
        val binderReady = runCatching { Shizuku.pingBinder() }
            .getOrElse {
                return ShizukuProbe(
                    binderReady = false,
                    authorized = null,
                    error = "Shizuku 服务检查失败：${it.message ?: it.javaClass.simpleName}"
                )
            }
        if (!binderReady) return ShizukuProbe(binderReady = false, authorized = null)
        return runCatching {
            ShizukuProbe(
                binderReady = true,
                authorized = Shizuku.checkSelfPermission() ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED
            )
        }.getOrElse {
            ShizukuProbe(
                binderReady = true,
                authorized = null,
                error = "Shizuku 权限检查失败：${it.message ?: it.javaClass.simpleName}"
            )
        }
    }

    private fun updateFallbackNoticeAcknowledgement(
        rootAvailable: Boolean,
        shizukuAuthorized: Boolean?
    ): Boolean {
        val previous = consentPrefs.getBoolean(
            OptionalRestartConsentPolicy.KEY_ROOT_MISSING_SHIZUKU_FALLBACK_ACKNOWLEDGED,
            false
        )
        val decision = ImeRestartFallbackNoticePolicy.observe(
            acknowledged = previous,
            rootAvailable = rootAvailable,
            shizukuAuthorized = shizukuAuthorized
        )
        if (decision.acknowledged != previous) {
            consentPrefs.edit().putBoolean(
                OptionalRestartConsentPolicy.KEY_ROOT_MISSING_SHIZUKU_FALLBACK_ACKNOWLEDGED,
                decision.acknowledged
            ).apply()
        }
        return decision.showFallbackNotice
    }

    private fun runRoot(command: List<String>): RootAttempt = runCatching {
        val shell = newRootShell() ?: return@runCatching RootAttempt(
            available = false,
            succeeded = false,
            failure = "未授权或 su 被拒绝"
        )
        try {
            if (!shellHasRootUid(shell)) {
                return@runCatching RootAttempt(
                    available = false,
                    succeeded = false,
                    failure = "su 未返回 Root UID"
                )
            }
            val result = shell.newJob().add(command.joinToString(" ") { shellQuote(it) }).exec()
            val output = (result.out + result.err).joinToString(" ").take(180)
            if (result.isSuccess) {
                RootAttempt(available = true, succeeded = true, failure = "", exitCode = result.code, output = output)
            } else {
                RootAttempt(
                    available = true,
                    succeeded = false,
                    failure = "force-stop 失败（退出码 ${result.code}）${result.err.firstOrNull()?.let { "：$it" }.orEmpty()}",
                    exitCode = result.code,
                    output = output
                )
            }
        } finally {
            runCatching { shell.close() }
        }
    }.getOrElse {
        RootAttempt(
            available = false,
            succeeded = false,
            failure = "执行异常：${it.message ?: it.javaClass.simpleName}"
        )
    }

    private fun shellQuote(value: String): String = "'${value.replace("'", "'\\''")}'"

    private fun bindAndRun(currentImeId: String, targetPackage: String, diagnosticId: String = "manual") {
        val shizuku = probeShizuku()
        if (!shizuku.usable) {
            updateFallbackNoticeAcknowledgement(
                rootAvailable = false,
                shizukuAuthorized = shizuku.authorized
            )
            return publishNew(shizuku.error ?: when {
                !shizuku.binderReady -> "Shizuku 未运行或服务未连接"
                shizuku.authorized == false -> "Shizuku 授权已失效，请重新授权后重试"
                else -> "Shizuku 权限检查失败"
            })
        }
        val userServiceArgs = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuImeRestartUserService::class.java.name)
        ).processNameSuffix("wetyper_ime_restart")
            .daemon(false)
            .debuggable(false)
            .version(252)
        val serviceConnection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                bindTimeout?.let(mainHandler::removeCallbacks)
                bindTimeout = null
                service = IShizukuImeRestartService.Stub.asInterface(binder)
                val result = runCatching { service?.restartWeType(currentImeId, targetPackage) ?: "ERROR:服务连接为空" }
                    .getOrElse { "ERROR:${it.message ?: "调用失败"}" }
                android.util.Log.i(
                    "WeTyperReload",
                    "restart transport id=$diagnosticId channel=shizuku dispatched=${result.startsWith("OK:")} " +
                        "target=$targetPackage result=${result.take(120)}"
                )
                publishNew(if (result.startsWith("OK:")) {
                    "Shizuku 已执行进程重载；请重新打开微信输入法以应用配置"
                } else {
                    "Shizuku 重载失败：${result.removePrefix("ERROR:")}"
                })
                runCatching { Shizuku.unbindUserService(userServiceArgs, this, true) }
                clearConnectionState(this)
            }
            override fun onServiceDisconnected(name: ComponentName) {
                service = null
                publishNew("Shizuku UserService 已断开，请重试")
            }
            override fun onBindingDied(name: ComponentName) {
                bindTimeout?.let(mainHandler::removeCallbacks)
                publishNew("Shizuku UserService 启动失败，连接已失效，请重试")
                clearConnectionState(this)
            }
            override fun onNullBinding(name: ComponentName) {
                bindTimeout?.let(mainHandler::removeCallbacks)
                publishNew("Shizuku UserService 未返回服务，请重试")
                clearConnectionState(this)
            }
        }
        args = userServiceArgs
        connection = serviceConnection
        val timeout = Runnable {
            if (service == null && connection === serviceConnection) {
                publishNew("Shizuku UserService 连接超时，请确认 Shizuku 正在运行后重试")
                runCatching { Shizuku.unbindUserService(userServiceArgs, serviceConnection, true) }
                clearConnectionState(serviceConnection)
            }
        }
        bindTimeout = timeout
        mainHandler.postDelayed(timeout, 8_000L)
        runCatching { Shizuku.bindUserService(userServiceArgs, serviceConnection) }
            .onFailure {
                mainHandler.removeCallbacks(timeout)
                clearConnectionState(serviceConnection)
                publishNew("Shizuku UserService 启动失败：${it.message ?: "未知错误"}")
            }
    }

    private fun clearConnectionState(expected: ServiceConnection) {
        if (connection !== expected) return
        bindTimeout = null
        args = null
        connection = null
        service = null
    }

    private fun readAuthorizationState(): ShizukuAuthorizationEventPolicy.State {
        val phase = runCatching {
            ShizukuAuthorizationEventPolicy.Phase.valueOf(
                consentPrefs.getString(KEY_AUTH_PHASE, null) ?: ShizukuAuthorizationEventPolicy.Phase.Idle.name
            )
        }.getOrDefault(ShizukuAuthorizationEventPolicy.Phase.Idle)
        return ShizukuAuthorizationEventPolicy.State(
            generation = consentPrefs.getLong(KEY_AUTH_GENERATION, 0L),
            phase = phase
        )
    }

    private fun writeAuthorizationState(state: ShizukuAuthorizationEventPolicy.State, pendingImeId: String?) {
        consentPrefs.edit()
            .putLong(KEY_AUTH_GENERATION, state.generation)
            .putString(KEY_AUTH_PHASE, state.phase.name)
            .apply {
                if (pendingImeId.isNullOrBlank()) remove(KEY_PENDING_RESTART_IME)
                else putString(KEY_PENDING_RESTART_IME, pendingImeId)
            }
            .apply()
    }

    private fun finishAuthorization(outcome: ShizukuAuthorizationEventPolicy.Phase, message: String) {
        val transition = ShizukuAuthorizationEventPolicy.finish(readAuthorizationState(), outcome)
        val eventKey = transition.eventKey ?: return
        writeAuthorizationState(transition.state, pendingImeId = null)
        publish(message, eventKey)
    }

    private fun completeGrantedAuthorization() {
        val transition = ShizukuAuthorizationEventPolicy.finish(
            readAuthorizationState(),
            ShizukuAuthorizationEventPolicy.Phase.Granted
        )
        val eventKey = transition.eventKey ?: return
        val pendingIme = consentPrefs.getString(KEY_PENDING_RESTART_IME, null)
        writeAuthorizationState(transition.state, pendingImeId = null)
        consentPrefs.edit().putBoolean(OptionalRestartConsentPolicy.KEY_DECLINED, false).apply()
        publish("Shizuku 授权成功", eventKey)
        if (!pendingIme.isNullOrBlank()) restart(pendingIme, confirmed = true)
    }

    private fun publishObservation(message: String) {
        val key = "shizuku-observation:${SettingsTopbarStatusPolicy.visibleMessage(message).lowercase()}"
        publish(message, key, requestAttention = false)
    }

    private fun publishNew(message: String) {
        publish(message, "shizuku-action:${java.util.UUID.randomUUID()}")
    }

    private fun publish(message: String, eventKey: String, requestAttention: Boolean = true) {
        onStatus(SettingsTopbarStatusPolicy.Publication(message, eventKey, requestAttention))
    }

    fun release() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        bindTimeout?.let(mainHandler::removeCallbacks)
        bindTimeout = null
        val a = args ?: return
        val c = connection ?: return
        runCatching { Shizuku.unbindUserService(a, c, true) }
        clearConnectionState(c)
    }
}
