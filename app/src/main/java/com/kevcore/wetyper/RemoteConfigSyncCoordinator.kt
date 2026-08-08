package com.kevcore.wetyper

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.UserManager
import android.util.Log
import io.github.libxposed.service.XposedService

/** Explicit commit boundary between standalone settings, remote preferences and reload broadcast. */
internal object RemoteConfigSyncCoordinator {
    data class Result(val revision: Long, val requestId: String, val remoteCommitted: Boolean)

    @Volatile private var service: XposedService? = null
    private val groups = listOf("wetype_settings", "swipe_actions", "wetyper_activation")

    fun bind(bound: XposedService) { service = bound }
    fun unbind(dead: XposedService) { if (service === dead) service = null }
    fun isBound(): Boolean = service != null

    fun sync(context: Context, revision: Long, requestId: String): Result {
        val effectiveRevision = maxOf(revision, 1L)
        if (!isUserUnlocked(context)) {
            Log.i(
                "WeTyperRemotePrefs",
                "skip remote commit before user unlock revision=$effectiveRevision id=$requestId"
            )
            return Result(effectiveRevision, requestId, false)
        }
        val remote = service ?: return Result(effectiveRevision, requestId, false).also {
            Log.i(
                "WeTyperRemotePrefs",
                "send fallback-extras revision=$effectiveRevision id=$requestId service=unavailable"
            )
        }
        val committed = groups.all { group ->
            val local = ActionConfig.namedPrefs(context, group)
            if (group == "swipe_actions") {
                local.edit().putLong("config_version", effectiveRevision).commit()
            }
            copy(local, remote.getRemotePreferences(group))
        }
        Log.i("WeTyperRemotePrefs", "remote commit=$committed revision=$effectiveRevision id=$requestId")
        return Result(effectiveRevision, requestId, committed)
    }

    private fun isUserUnlocked(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return true
        return runCatching {
            context.getSystemService(UserManager::class.java)?.isUserUnlocked == true
        }.getOrDefault(true)
    }

    private fun copy(local: SharedPreferences, remote: SharedPreferences): Boolean = runCatching {
        val editor = remote.edit()
        val localKeys = local.all.keys
        remote.all.keys.filterNot(localKeys::contains).forEach(editor::remove)
        local.all.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        editor.commit()
    }.getOrDefault(false)
}
