package com.kevcore.wetyper

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Process
import android.os.SystemClock
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

internal object SettingsCrashDiagnostics {
    private val handlingCrash = AtomicBoolean(false)
    private val eventRing = SettingsCrashDiagnosticsPolicy.EventRing()
    private val performanceRing = SettingsCrashDiagnosticsPolicy.EventRing(
        capacity = SettingsCrashDiagnosticsPolicy.MAX_PERFORMANCE_EVENT_COUNT,
        minDuplicateIntervalMs = SettingsCrashDiagnosticsPolicy.MIN_DUPLICATE_EVENT_INTERVAL_MS
    )

    @Volatile private var installed = false
    @Volatile private var previousHandler: Thread.UncaughtExceptionHandler? = null
    @Volatile private var appContext: Context? = null
    @Volatile private var prefs: SharedPreferences? = null
    @Volatile private var lifecycleStage: String = "created"
    @Volatile private var currentPage: String = "unknown"
    @Volatile private var startupUptimeMs: Long = SystemClock.uptimeMillis()
    @Volatile private var lastLifecycleUptimeMs: Long = startupUptimeMs
    @Volatile private var lastFrameUptimeMs: Long = 0L
    @Volatile private var lastMainStallProbeUptimeMs: Long = 0L
    private val slowLifecycleStages = AtomicInteger(0)
    private val slowFrames = AtomicInteger(0)
    private val jankFrames = AtomicInteger(0)
    private val mainThreadStalls = AtomicInteger(0)
    private val memoryPressureEvents = AtomicInteger(0)
    private val duplicateMaterialInitializations = AtomicInteger(0)
    private val materialRetryEvents = AtomicInteger(0)
    private val materialInitializationKeys = linkedSetOf<String>()

    fun install(context: Context, sharedPreferences: SharedPreferences? = null) {
        appContext = context.applicationContext ?: context
        if (sharedPreferences != null) {
            prefs = sharedPreferences
        }
        startupUptimeMs = SystemClock.uptimeMillis()
        lastLifecycleUptimeMs = startupUptimeMs
        if (installed) return
        val old = Thread.getDefaultUncaughtExceptionHandler()
        previousHandler = old
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            handle(thread, throwable)
            old?.uncaughtException(thread, throwable) ?: run {
                throw throwable
            }
        }
        installed = true
    }

    fun attachPreferences(sharedPreferences: SharedPreferences) {
        prefs = sharedPreferences
    }

    fun recordEvent(event: String) {
        eventRing.add(event)
    }

    fun updateLifecycle(stage: String) {
        val now = SystemClock.uptimeMillis()
        val duration = now - lastLifecycleUptimeMs
        lastLifecycleUptimeMs = now
        lifecycleStage = stage.take(64)
        recordEvent("lifecycle=$lifecycleStage")
        SettingsCrashDiagnosticsPolicy.lifecycleEvent(stage, duration, now - startupUptimeMs)?.let {
            slowLifecycleStages.incrementAndGet()
            recordPerformanceEvent(it, now)
        }
    }

    fun updatePage(page: String) {
        currentPage = page.take(64)
        recordEvent("page=$currentPage")
    }

    fun recordFrame(frameUptimeMs: Long = SystemClock.uptimeMillis()) {
        val previous = lastFrameUptimeMs
        lastFrameUptimeMs = frameUptimeMs
        if (previous <= 0L) return
        val delta = frameUptimeMs - previous
        if (delta >= SettingsCrashDiagnosticsPolicy.SLOW_FRAME_MS) slowFrames.incrementAndGet()
        if (delta >= SettingsCrashDiagnosticsPolicy.JANK_FRAME_MS) jankFrames.incrementAndGet()
        SettingsCrashDiagnosticsPolicy.frameEvent(delta, slowFrames.get(), jankFrames.get())?.let {
            recordPerformanceEvent(it, frameUptimeMs)
        }
    }

    fun recordMainThreadProbe(expectedDelayMs: Long, startedUptimeMs: Long, nowUptimeMs: Long = SystemClock.uptimeMillis()) {
        val delay = nowUptimeMs - startedUptimeMs - expectedDelayMs
        if (nowUptimeMs - lastMainStallProbeUptimeMs < SettingsCrashDiagnosticsPolicy.MIN_DUPLICATE_EVENT_INTERVAL_MS) return
        SettingsCrashDiagnosticsPolicy.mainThreadStallEvent(delay, mainThreadStalls.incrementAndGet())?.let {
            lastMainStallProbeUptimeMs = nowUptimeMs
            recordPerformanceEvent(it, nowUptimeMs)
        } ?: mainThreadStalls.decrementAndGet()
    }

    fun recordMemoryPressure(level: Int) {
        recordPerformanceEvent(
            SettingsCrashDiagnosticsPolicy.memoryPressureEvent(level, memoryPressureEvents.incrementAndGet()),
            SystemClock.uptimeMillis()
        )
    }

    fun recordMaterialInitialization(effect: Int, stage: String) {
        val key = "${SettingsSurfaceMaterialPolicy.sanitize(effect)}:${stage.take(64)}"
        synchronized(materialInitializationKeys) {
            if (!materialInitializationKeys.add(key)) {
                recordPerformanceEvent(
                    SettingsCrashDiagnosticsPolicy.duplicateMaterialEvent(effect, duplicateMaterialInitializations.incrementAndGet()),
                    SystemClock.uptimeMillis()
                )
            }
        }
    }

    fun recordMaterialRetry(stage: String) {
        recordPerformanceEvent(
            SettingsCrashDiagnosticsPolicy.materialRetryEvent(stage, materialRetryEvents.incrementAndGet()),
            SystemClock.uptimeMillis()
        )
    }

    fun consumeStartupSummary(context: Context): SettingsCrashDiagnosticsPolicy.StartupSummary {
        return runCatching {
            val file = reportFile(context)
            if (!file.isFile) return SettingsCrashDiagnosticsPolicy.StartupSummary(found = false)
            SettingsCrashDiagnosticsPolicy.summarize(file.readText(Charsets.UTF_8))
        }.getOrDefault(SettingsCrashDiagnosticsPolicy.StartupSummary(found = false))
    }

    internal fun handle(thread: Thread, throwable: Throwable) {
        if (!handlingCrash.compareAndSet(false, true)) return
        try {
            val context = appContext ?: return
            val report = SettingsCrashDiagnosticsPolicy.render(
                SettingsCrashDiagnosticsPolicy.CrashReportInput(
                    timestampMillis = System.currentTimeMillis(),
                    appInfo = appInfo(context),
                    processName = safeProcessName(),
                    pid = Process.myPid(),
                    threadName = thread.name,
                    throwable = throwable,
                    materialState = materialState(prefs)
                )
            )
            writeAtomic(context, report.text)
        } catch (_: Throwable) {
            // Crash diagnostics must never mask or replace the original crash.
        } finally {
            // Managed crashes can flush and archive before Android terminates the process. Native
            // crashes cannot run Kotlin cleanup, so their completed log is archived on next start.
            runCatching { PersistentDebugLogger.archiveAfterCrash(throwable) }
        }
    }

    private fun materialState(prefs: SharedPreferences?): SettingsCrashDiagnosticsPolicy.MaterialState {
        val p = prefs
        val paletteStyle = p?.getInt("settings_palette_style", 0)?.coerceIn(0, 8) ?: 0
        val colorSpec = p?.getInt("settings_color_spec", 1)?.coerceIn(0, 1) ?: 1
        val dynamicPalette = paletteStyle == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val bottomBarEffect = p?.getInt(
            "settings_bottom_bar_effect",
            SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID
        ) ?: SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID
        val cardEffect = p?.getInt(
            "settings_card_effect_v1",
            bottomBarEffect
        ) ?: bottomBarEffect
        return SettingsCrashDiagnosticsPolicy.MaterialState(
            lifecycleStage = lifecycleStage,
            page = currentPage,
            attemptActive = p?.getBoolean(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_MARKER, false) ?: false,
            attemptStage = p?.getString(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_STAGE, "unknown") ?: "unknown",
            attemptReason = p?.getString(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_REASON, null),
            recoveredByCircuitBreaker = p?.contains(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REQUESTED_EFFECT) ?: false,
            recoveredReason = p?.getString(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REASON, null),
            paletteKind = if (dynamicPalette) "dynamic spec=$colorSpec" else "static style=$paletteStyle spec=$colorSpec",
            backgroundPresent = p?.getString("settings_page_background_path", "").orEmpty().isNotBlank(),
            cardGlassEnabled = SettingsSurfaceMaterialPolicy.cardGlassEnabledFor(cardEffect),
            cardSolidOpacity = p?.getInt("settings_card_solid_opacity", 255)?.coerceIn(0, 255) ?: 255,
            bottomBarEffect = bottomBarEffect,
            renderQuality = p?.getInt("settings_render_quality", 1)?.coerceIn(0, 2) ?: 1,
            recentEvents = eventRing.snapshot(),
            performance = SettingsCrashDiagnosticsPolicy.PerformanceState(
                startupUptimeMs = (SystemClock.uptimeMillis() - startupUptimeMs).coerceAtLeast(0),
                slowLifecycleStages = slowLifecycleStages.get(),
                slowFrames = slowFrames.get(),
                jankFrames = jankFrames.get(),
                mainThreadStalls = mainThreadStalls.get(),
                memoryPressureEvents = memoryPressureEvents.get(),
                duplicateMaterialInitializations = duplicateMaterialInitializations.get(),
                materialRetryEvents = materialRetryEvents.get(),
                droppedEvents = performanceRing.droppedEvents,
                recentPerformanceEvents = performanceRing.snapshot()
            )
        )
    }

    private fun recordPerformanceEvent(event: String, nowUptimeMs: Long) {
        performanceRing.add(event, nowUptimeMs)
    }

    private fun writeAtomic(context: Context, text: String) {
        val dir = context.filesDir ?: return
        val tmp = File(dir, SettingsCrashDiagnosticsPolicy.TEMP_FILE_NAME)
        val out = File(dir, SettingsCrashDiagnosticsPolicy.REPORT_FILE_NAME)
        tmp.writeText(text, Charsets.UTF_8)
        if (!tmp.renameTo(out)) {
            out.writeText(text, Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun reportFile(context: Context): File = File(context.filesDir, SettingsCrashDiagnosticsPolicy.REPORT_FILE_NAME)

    private fun appInfo(context: Context): SettingsCrashDiagnosticsPolicy.AppInfo = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        SettingsCrashDiagnosticsPolicy.AppInfo(context.packageName, code, info.versionName.orEmpty())
    }.getOrDefault(SettingsCrashDiagnosticsPolicy.AppInfo(context.packageName, -1, "unknown"))

    private fun safeProcessName(): String = runCatching {
        if (Build.VERSION.SDK_INT >= 28) android.app.Application.getProcessName() else "pid-${Process.myPid()}"
    }.getOrDefault("pid-${Process.myPid()}")
}
