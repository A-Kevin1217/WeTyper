package com.kevcore.wetyper

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.UserManager
import android.util.Log
import io.github.libxposed.service.XposedService
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/** Explicit commit boundary between standalone settings, remote preferences and reload broadcast. */
internal object RemoteConfigSyncCoordinator {
    data class Result(
        val revision: Long,
        val requestId: String,
        val remoteCommitted: Boolean,
        val resourcesCommitted: Boolean = remoteCommitted
    )

    @Volatile private var service: XposedService? = null
    private val syncLock = Any()
    private val resourceFingerprints = HashMap<String, String>()
    private val groups = linkedSetOf("wetype_settings", "swipe_actions", "wetyper_activation")

    fun bind(bound: XposedService): Boolean = synchronized(syncLock) {
        if (!supportsRemoteConfig(bound)) {
            service = null
            resourceFingerprints.clear()
            return@synchronized false
        }
        if (service !== bound) resourceFingerprints.clear()
        service = bound
        true
    }

    fun unbind(dead: XposedService) = synchronized(syncLock) {
        if (service === dead) {
            service = null
            resourceFingerprints.clear()
        }
    }

    fun isBound(): Boolean = service != null

    fun sync(context: Context, revision: Long, requestId: String): Result =
        sync(context, revision, requestId, groups)

    fun sync(
        context: Context,
        revision: Long,
        requestId: String,
        requestedGroups: Set<String>
    ): Result {
        val effectiveRevision = maxOf(revision, 1L)
        val selectedGroups = requestedGroups.filterTo(linkedSetOf()) { it in groups }
            .ifEmpty { groups }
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

        return synchronized(syncLock) {
            if (service !== remote || !supportsRemoteConfig(remote)) {
                Log.i(
                    "WeTyperRemotePrefs",
                    "send fallback-extras revision=$effectiveRevision id=$requestId service=stale"
                )
                return@synchronized Result(effectiveRevision, requestId, false)
            }
            runCatching {
                val committed = selectedGroups.all { group ->
                    val local = ActionConfig.namedPrefs(context, group)
                    if (group == "swipe_actions" &&
                        !local.edit().putLong("config_version", effectiveRevision).commit()
                    ) {
                        return@all false
                    }
                    copy(local, remote.getRemotePreferences(group))
                }
                val resourcesCommitted = committed &&
                    ("swipe_actions" !in selectedGroups || syncRemoteResources(context, remote))
                Log.i(
                    "WeTyperRemotePrefs",
                    "remote commit=$committed resources=$resourcesCommitted " +
                        "groups=${selectedGroups.joinToString()} revision=$effectiveRevision id=$requestId"
                )
                Result(effectiveRevision, requestId, committed, resourcesCommitted)
            }.getOrElse { throwable ->
                Log.e(
                    "WeTyperRemotePrefs",
                    "remote commit failed revision=$effectiveRevision id=$requestId",
                    throwable
                )
                Result(effectiveRevision, requestId, false)
            }
        }
    }

    private fun isUserUnlocked(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return true
        return runCatching {
            context.getSystemService(UserManager::class.java)?.isUserUnlocked == true
        }.getOrDefault(true)
    }

    private fun copy(local: SharedPreferences, remote: SharedPreferences): Boolean = runCatching {
        val localValues = local.all
        val remoteValues = remote.all
        val editor = remote.edit()
        var changed = false
        remoteValues.keys.filterNot(localValues::contains).forEach { key ->
            editor.remove(key)
            changed = true
        }
        localValues.forEach { (key, value) ->
            if (preferenceValuesEqual(remoteValues[key], value)) return@forEach
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                else -> return@forEach
            }
            changed = true
        }
        !changed || editor.commit()
    }.getOrDefault(false)

    private fun preferenceValuesEqual(remote: Any?, local: Any?): Boolean = when {
        remote is Set<*> && local is Set<*> ->
            remote.filterIsInstance<String>().toSet() == local.filterIsInstance<String>().toSet()
        else -> remote == local
    }

    private fun supportsRemoteConfig(candidate: XposedService): Boolean = runCatching {
        if (candidate.apiVersion < XposedService.API_102) {
            Log.w(
                "WeTyperRemotePrefs",
                "Skip remote config: framework API ${candidate.apiVersion} is below ${XposedService.API_102}"
            )
            false
        } else {
            val supported = candidate.frameworkProperties and XposedService.PROP_CAP_REMOTE != 0L
            if (!supported) {
                Log.w("WeTyperRemotePrefs", "Skip remote config: framework has no remote capability")
            }
            supported
        }
    }.getOrElse { throwable ->
        Log.e("WeTyperRemotePrefs", "Failed to inspect framework remote capability", throwable)
        false
    }

    private fun syncRemoteResources(context: Context, remote: XposedService): Boolean {
        val preferences = ActionConfig.namedPrefs(context, "swipe_actions")
        val syncState = ActionConfig.namedPrefs(context, REMOTE_RESOURCE_STATE_PREFS)
        val remoteFiles = runCatching { remote.listRemoteFiles().toSet() }
            .onFailure { throwable ->
                Log.w("WeTyperRemotePrefs", "Failed to inspect existing remote resources", throwable)
            }
            .getOrNull()
        return REMOTE_RESOURCES.all { resource ->
            val source = File(preferences.getString(resource.pathKey, null).orEmpty())
            val fingerprint = resourceFingerprint(resource, source)
            val cachedFingerprint = resourceFingerprints[resource.remoteName]
                ?: syncState.getString(resourceFingerprintKey(resource.remoteName), null)
            val expectsFile = fingerprint.startsWith("file:")
            val remoteStateMatches = remoteFiles?.let { files ->
                if (expectsFile) resource.remoteName in files else resource.remoteName !in files
            } ?: false
            if (cachedFingerprint == fingerprint && remoteStateMatches) {
                resourceFingerprints[resource.remoteName] = fingerprint
                return@all true
            }
            val synced = runCatching {
                if (!source.isFile || source.length() <= 0L || !source.canRead() ||
                    (resource.sound && !FeedbackSafetyPolicy.isSafeAudioFile(
                        source.name,
                        source.length(),
                        source.canRead(),
                        source.isFile
                    ))
                ) {
                    remote.deleteRemoteFile(resource.remoteName)
                } else {
                    remote.openRemoteFile(resource.remoteName).use { descriptor ->
                        FileInputStream(source).use { input ->
                            FileOutputStream(descriptor.fileDescriptor).use { output ->
                                output.channel.truncate(0L)
                                output.channel.position(0L)
                                input.copyTo(output)
                                output.flush()
                                output.fd.sync()
                            }
                        }
                    }
                }
                true
            }.onFailure { throwable ->
                Log.e(
                    "WeTyperRemotePrefs",
                    "Failed to sync remote resource ${resource.remoteName}",
                    throwable
                )
            }.getOrDefault(false)
            if (synced) {
                resourceFingerprints[resource.remoteName] = fingerprint
                syncState.edit()
                    .putString(resourceFingerprintKey(resource.remoteName), fingerprint)
                    .apply()
            }
            synced
        }
    }

    private fun resourceFingerprintKey(remoteName: String): String =
        "resource.$remoteName"

    private fun resourceFingerprint(resource: RemoteResource, source: File): String = when {
        !source.isFile || source.length() <= 0L || !source.canRead() -> "absent"
        resource.sound && !FeedbackSafetyPolicy.isSafeAudioFile(
            source.name,
            source.length(),
            source.canRead(),
            source.isFile
        ) -> "invalid:${source.absolutePath}:${source.length()}:${source.lastModified()}"
        else -> "file:${source.absolutePath}:${source.length()}:${source.lastModified()}"
    }

    private data class RemoteResource(
        val remoteName: String,
        val pathKey: String,
        val sound: Boolean = false
    )

    private val REMOTE_RESOURCES = listOf(
        RemoteResource("custom_font", ActionConfig.KEY_UI_CUSTOM_FONT_PATH),
        RemoteResource("toolbar_logo", ActionConfig.KEY_UI_CUSTOM_LOGO_PATH),
        RemoteResource("wallpaper_main", ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_PATH),
        RemoteResource("wallpaper_clipboard", ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH),
        RemoteResource("wallpaper_emoji", ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH)
    ) + KeyFeedbackSlot.values().map { slot ->
        RemoteResource(ModernFeedbackRuntime.remoteSoundName(slot), slot.pathKey(), sound = true)
    }

    private const val REMOTE_RESOURCE_STATE_PREFS = "wetyper_remote_resource_state"
}
