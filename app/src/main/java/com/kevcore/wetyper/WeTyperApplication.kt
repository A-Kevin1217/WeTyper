package com.kevcore.wetyper

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import io.github.libxposed.service.HookedTarget
import io.github.libxposed.service.HotReloadResult
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class WeTyperApplication : Application(), XposedServiceHelper.OnServiceListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val runtimeInitializationStarted = AtomicBoolean(false)
    private val serviceGeneration = AtomicLong(0L)
    private val remoteWorker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "WeTyper-Remote-Sync").apply { isDaemon = true }
    }
    private val preferenceGroups = Collections.synchronizedMap(
        IdentityHashMap<SharedPreferences, String>()
    )
    private val pendingSyncGroups = linkedSetOf<String>()

    @Volatile
    private var xposedService: XposedService? = null

    private var processName: String = ""

    private val syncRunnable = Runnable {
        val selectedGroups = synchronized(pendingSyncGroups) {
            pendingSyncGroups.toSet().also { pendingSyncGroups.clear() }
        }
        if (selectedGroups.isEmpty()) return@Runnable
        enqueueRemoteConfigurationSync("preference-observer", selectedGroups)
    }
    private val fallbackInitialization = Runnable {
        beginDeferredRuntimeInitialization("application-fallback")
    }
    private val localPreferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { preferences, _ ->
            val group = synchronized(preferenceGroups) { preferenceGroups[preferences] }
            synchronized(pendingSyncGroups) {
                if (group == null) {
                    pendingSyncGroups.addAll(PREFERENCE_GROUPS)
                } else {
                    pendingSyncGroups += group
                }
            }
            mainHandler.removeCallbacks(syncRunnable)
            mainHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_MS)
        }

    override fun onCreate() {
        super.onCreate()
        processName = currentProcessName()
        if (processName.endsWith(":hld")) {
            // Let SettingsActivity draw its first Splash frame before opening and migrating all
            // preference groups. The fallback still initializes provider/receiver-only launches.
            mainHandler.postDelayed(fallbackInitialization, HLD_INITIALIZATION_FALLBACK_MS)
        } else {
            beginDeferredRuntimeInitialization("non-settings-process")
        }
    }

    fun onSettingsSplashFirstFrame() {
        if (!processName.endsWith(":hld")) return
        mainHandler.removeCallbacks(fallbackInitialization)
        mainHandler.postDelayed(fallbackInitialization, HLD_INITIALIZATION_AFTER_SPLASH_FRAME_MS)
    }

    fun onSettingsPreferencesPrepared(preparedPrefs: SharedPreferences) {
        if (!processName.endsWith(":hld")) return
        mainHandler.removeCallbacks(fallbackInitialization)
        beginDeferredRuntimeInitialization("settings-preferences-ready", preparedPrefs)
    }

    private fun beginDeferredRuntimeInitialization(
        origin: String,
        preparedPrefs: SharedPreferences? = null
    ) {
        if (!runtimeInitializationStarted.compareAndSet(false, true)) return
        Thread({
            runCatching {
                val prefs = preparedPrefs ?: ActionConfig.prefs(this)
                PersistentDebugLogger.configure(
                    this,
                    prefs.getBoolean(ActionConfig.KEY_DEBUG_LOG_ENABLED, ActionConfig.DEFAULT_DEBUG_LOG_ENABLED),
                    prefs.getInt(ActionConfig.KEY_DEBUG_LOG_MAX_MB, ActionConfig.DEFAULT_DEBUG_LOG_MAX_MB)
                )
                if (!processName.endsWith(":hld")) {
                    Log.i(
                        TAG,
                        "Skip remote preference listeners outside module :hld process=$processName; " +
                            "persistent logger follows debug switch"
                    )
                    return@runCatching
                }
                PREFERENCE_GROUPS.forEach { group ->
                    ActionConfig.namedPrefs(this, group).also { preferences ->
                        preferenceGroups[preferences] = group
                        preferences.registerOnSharedPreferenceChangeListener(localPreferenceListener)
                    }
                }
                mainHandler.post {
                    XposedServiceHelper.registerListener(this)
                    Log.i(TAG, "Deferred :hld runtime initialized origin=$origin")
                }
            }.onFailure { failure ->
                Log.e(TAG, "Deferred runtime initialization failed origin=$origin", failure)
            }
        }, "WeTyper-Startup").apply {
            isDaemon = true
            start()
        }
    }

    override fun onServiceBind(service: XposedService) {
        val generation = serviceGeneration.incrementAndGet()
        xposedService = service
        remoteWorker.execute {
            if (!isCurrentService(service, generation)) return@execute
            reportDynamicImeScopeRecommendations("service-bind", service)
            if (!RemoteConfigSyncCoordinator.bind(service)) return@execute
            if (!isCurrentService(service, generation)) {
                RemoteConfigSyncCoordinator.unbind(service)
                return@execute
            }
            syncRemoteConfiguration("service-bind", PREFERENCE_GROUPS)
            if (isCurrentService(service, generation)) {
                reloadStaleTargets(service)
            }
        }
    }

    override fun onServiceDied(service: XposedService) {
        serviceGeneration.incrementAndGet()
        RemoteConfigSyncCoordinator.unbind(service)
        if (xposedService === service) {
            xposedService = null
        }
    }

    private fun currentProcessName(): String = if (android.os.Build.VERSION.SDK_INT >= 28) {
        getProcessName()
    } else {
        val pid = android.os.Process.myPid()
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        manager?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName.orEmpty()
    }

    fun syncRemoteConfigurationAsync(origin: String, onComplete: () -> Unit) {
        enqueueRemoteConfigurationSync(origin, PREFERENCE_GROUPS, onComplete)
    }

    private fun enqueueRemoteConfigurationSync(
        origin: String,
        groups: Set<String>,
        onComplete: (() -> Unit)? = null
    ) {
        val selectedGroups = groups.toSet()
        remoteWorker.execute {
            try {
                syncRemoteConfiguration(origin, selectedGroups)
            } finally {
                if (onComplete != null) {
                    mainHandler.post(onComplete)
                }
            }
        }
    }

    private fun syncRemoteConfiguration(origin: String, groups: Set<String>) {
        if (xposedService == null) return
        val revision = ActionConfig.namedPrefs(this, "swipe_actions")
            .getLong(ActionConfig.KEY_CONFIG_VERSION, 0L)
        val result = RemoteConfigSyncCoordinator.sync(
            this,
            revision,
            "$origin-${SystemClock.elapsedRealtime()}",
            groups
        )
        if (!result.remoteCommitted || !result.resourcesCommitted) {
            Log.w(
                TAG,
                "Remote config sync incomplete origin=$origin prefs=${result.remoteCommitted} " +
                    "resources=${result.resourcesCommitted}"
            )
        }
    }

    private fun reportDynamicImeScopeRecommendations(origin: String, service: XposedService) {
        runCatching {
            DynamicImeScopeController.recommendedScopes(this, service)
        }.onFailure { throwable ->
            Log.w(TAG, "Failed to refresh dynamic IME scope recommendation origin=$origin", throwable)
        }
    }

    private fun reloadStaleTargets(service: XposedService) {
        val targets = runCatching { service.runningTargets }
            .onFailure { Log.e(TAG, "Failed to inspect API 102 running targets", it) }
            .getOrDefault(emptyList())
        targets
            .filter { target -> target.state == HookedTarget.State.STALE }
            .forEach { target ->
                runCatching {
                    service.hotReloadModule(target, null) { reloadedTarget, result ->
                        when (result.status) {
                            HotReloadResult.Status.SUCCEEDED ->
                                Log.i(TAG, "API 102 hot reloaded ${reloadedTarget.processName}")
                            else -> Log.w(
                                TAG,
                                "API 102 hot reload ${reloadedTarget.processName}: " +
                                    "${result.status} ${result.message.orEmpty()}"
                            )
                        }
                    }
                }.onFailure { throwable ->
                    Log.e(TAG, "Failed API 102 hot reload target=${target.processName}", throwable)
                }
            }
    }

    private fun isCurrentService(service: XposedService, generation: Long): Boolean =
        serviceGeneration.get() == generation && xposedService === service

    private companion object {
        const val TAG = "WeTyperRemotePrefs"
        val PREFERENCE_GROUPS = linkedSetOf("wetype_settings", "swipe_actions", "wetyper_activation")
        const val SYNC_DEBOUNCE_MS = 120L
        const val HLD_INITIALIZATION_FALLBACK_MS = 1_500L
        const val HLD_INITIALIZATION_AFTER_SPLASH_FRAME_MS = 160L
    }
}
