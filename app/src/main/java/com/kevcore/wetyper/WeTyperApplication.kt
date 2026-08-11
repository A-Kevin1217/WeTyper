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

class WeTyperApplication : Application(), XposedServiceHelper.OnServiceListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var xposedService: XposedService? = null

    private val syncRunnable = Runnable {
        syncRemoteConfiguration("preference-observer")
        reportDynamicImeScopeRecommendations("preference-observer")
    }
    private val localPreferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            mainHandler.removeCallbacks(syncRunnable)
            mainHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_MS)
        }

    override fun onCreate() {
        super.onCreate()
        val processName = currentProcessName()
        val prefs = ActionConfig.prefs(this)
        PersistentDebugLogger.configure(
            this,
            prefs.getBoolean(ActionConfig.KEY_DEBUG_LOG_ENABLED, ActionConfig.DEFAULT_DEBUG_LOG_ENABLED),
            prefs.getInt(ActionConfig.KEY_DEBUG_LOG_MAX_MB, ActionConfig.DEFAULT_DEBUG_LOG_MAX_MB)
        )
        if (!processName.endsWith(":hld")) {
            Log.i(TAG, "Skip remote preference listeners outside module :hld process=$processName; persistent logger follows debug switch")
            return
        }
        PREFERENCE_GROUPS.forEach { group ->
            ActionConfig.namedPrefs(this, group)
                .registerOnSharedPreferenceChangeListener(localPreferenceListener)
        }
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        xposedService = service
        reportDynamicImeScopeRecommendations("service-bind")
        if (!RemoteConfigSyncCoordinator.bind(service)) {
            return
        }
        syncRemoteConfiguration("service-bind")
        reloadStaleTargets(service)
    }

    override fun onServiceDied(service: XposedService) {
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

    private fun syncRemoteConfiguration(origin: String) {
        val service = xposedService ?: return
        val revision = ActionConfig.namedPrefs(this, "swipe_actions")
            .getLong(ActionConfig.KEY_CONFIG_VERSION, 0L)
        val result = RemoteConfigSyncCoordinator.sync(
            this,
            revision,
            "$origin-${SystemClock.elapsedRealtime()}"
        )
        if (!result.remoteCommitted || !result.resourcesCommitted) {
            Log.w(
                TAG,
                "Remote config sync incomplete origin=$origin prefs=${result.remoteCommitted} " +
                    "resources=${result.resourcesCommitted}"
            )
        }
    }

    private fun reportDynamicImeScopeRecommendations(origin: String) {
        val service = xposedService ?: return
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

    private companion object {
        const val TAG = "WeTyperRemotePrefs"
        val PREFERENCE_GROUPS = listOf("wetype_settings", "swipe_actions", "wetyper_activation")
        const val SYNC_DEBOUNCE_MS = 120L
    }
}
