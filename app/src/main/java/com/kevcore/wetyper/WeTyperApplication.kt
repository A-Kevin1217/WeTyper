package com.kevcore.wetyper

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

class WeTyperApplication : Application(), XposedServiceHelper.OnServiceListener {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var xposedService: XposedService? = null
    private val localPreferences = LinkedHashMap<String, SharedPreferences>()

    private val syncRunnable = Runnable { syncRemotePreferences() }
    private val localPreferenceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            mainHandler.removeCallbacks(syncRunnable)
            mainHandler.postDelayed(syncRunnable, SYNC_DEBOUNCE_MS)
        }

    override fun onCreate() {
        super.onCreate()
        val processName = currentProcessName()
        if (!processName.endsWith(":hld")) {
            PersistentDebugLogger.stop()
            Log.i(TAG, "Skip remote preference listeners outside module :hld process=$processName")
            return
        }
        val prefs = ActionConfig.prefs(this)
        PersistentDebugLogger.configure(
            this,
            prefs.getBoolean(ActionConfig.KEY_DEBUG_LOG_ENABLED, ActionConfig.DEFAULT_DEBUG_LOG_ENABLED),
            prefs.getInt(ActionConfig.KEY_DEBUG_LOG_MAX_MB, ActionConfig.DEFAULT_DEBUG_LOG_MAX_MB)
        )
        PREFERENCE_GROUPS.forEach { group ->
            ActionConfig.namedPrefs(this, group).also { preferences ->
                localPreferences[group] = preferences
                preferences.registerOnSharedPreferenceChangeListener(localPreferenceListener)
            }
        }
        XposedServiceHelper.registerListener(this)
    }

    override fun onServiceBind(service: XposedService) {
        xposedService = service
        syncRemotePreferences()
    }

    override fun onServiceDied(service: XposedService) {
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

    private fun syncRemotePreferences() {
        val service = xposedService ?: return
        localPreferences.forEach { (group, preferences) ->
            runCatching {
                val remotePreferences = service.getRemotePreferences(group)
                val editor = remotePreferences.edit().clear()
                preferences.all.forEach { (key, value) ->
                    when (value) {
                        is Boolean -> editor.putBoolean(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Float -> editor.putFloat(key, value)
                        is String -> editor.putString(key, value)
                        is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                    }
                }
                check(editor.commit()) { "Remote preference commit returned false" }
                Log.i(TAG, "Synced $group to Xposed remote preferences keys=${preferences.all.size}")
            }.onFailure { throwable ->
                Log.e(TAG, "Failed to sync Xposed remote preferences group=$group", throwable)
            }
        }
        syncRemoteResources(service)
    }

    private fun syncRemoteResources(service: XposedService) {
        val preferences = localPreferences["swipe_actions"] ?: return
        REMOTE_RESOURCES.forEach { resource ->
            runCatching {
                val path = preferences.getString(resource.pathKey, null).orEmpty()
                val source = File(path)
                if (!source.isFile || source.length() <= 0L) {
                    service.deleteRemoteFile(resource.remoteName)
                    return@runCatching
                }
                if (resource.sound && !FeedbackSafetyPolicy.isSafeAudioFile(
                        source.name,
                        source.length(),
                        source.canRead(),
                        source.isFile
                    )
                ) {
                    service.deleteRemoteFile(resource.remoteName)
                    return@runCatching
                }
                service.openRemoteFile(resource.remoteName).use { descriptor ->
                    FileInputStream(source).use { input ->
                        FileOutputStream(descriptor.fileDescriptor).use { output ->
                            input.copyTo(output)
                            output.fd.sync()
                        }
                    }
                }
                Log.i(TAG, "Synced remote resource ${resource.remoteName} bytes=${source.length()}")
            }.onFailure { throwable ->
                Log.e(TAG, "Failed to sync remote resource ${resource.remoteName}", throwable)
            }
        }
    }

    private data class RemoteResource(val remoteName: String, val pathKey: String, val sound: Boolean = false)

    private companion object {
        const val TAG = "WeTyperRemotePrefs"
        val PREFERENCE_GROUPS = listOf("wetype_settings", "swipe_actions", "wetyper_activation")
        val REMOTE_RESOURCES = listOf(
            RemoteResource("custom_font", ActionConfig.KEY_UI_CUSTOM_FONT_PATH),
            RemoteResource("toolbar_logo", ActionConfig.KEY_UI_CUSTOM_LOGO_PATH),
            RemoteResource("wallpaper_main", ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_PATH),
            RemoteResource("wallpaper_clipboard", ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH),
            RemoteResource("wallpaper_emoji", ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH)
        ) + KeyFeedbackSlot.values().map { slot ->
            RemoteResource(ModernFeedbackRuntime.remoteSoundName(slot), slot.pathKey(), sound = true)
        }
        const val SYNC_DEBOUNCE_MS = 100L
    }
}
