package com.kevcore.wetyper

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.Log
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Receives the libxposed service delivered into the module ClassLoader by NPatch embedded mode.
 *
 * The regular API backend remains the primary source. This bridge covers the late Binder delivery
 * used by NPatch and keeps the Binder-backed preference construction away from the host main thread.
 */
object ModernXposedServiceBridge : XposedServiceHelper.OnServiceListener {
    data class ServiceSnapshot(
        val apiVersion: Int,
        val frameworkName: String,
        val frameworkVersion: String,
        val frameworkVersionCode: Long,
        val frameworkProperties: Long
    )

    private val registered = AtomicBoolean(false)
    private val generation = AtomicLong(0L)
    private val preferenceCache = ConcurrentHashMap<String, SharedPreferences>()
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "WeTyper-NPatch-Service").apply { isDaemon = true }
    }

    @Volatile
    private var service: XposedService? = null

    @Volatile
    private var remoteAccessAvailable: Boolean = false

    @Volatile
    private var readyCallback: (() -> Unit)? = null

    fun register(onReady: () -> Unit) {
        readyCallback = onReady
        if (registered.compareAndSet(false, true)) {
            XposedServiceHelper.registerListener(this)
        } else if (service != null) {
            dispatchReady(generation.get())
        }
    }

    override fun onServiceBind(boundService: XposedService) {
        val currentGeneration = generation.incrementAndGet()
        preferenceCache.clear()
        service = boundService
        remoteAccessAvailable = supportsRemoteAccess(boundService)
        if (remoteAccessAvailable) {
            worker.execute {
                PREFERENCE_GROUPS.forEach { group ->
                    remotePreferencesOrNull(group)
                }
                dispatchReady(currentGeneration)
            }
        } else {
            // NPatch local mode may expose framework metadata without remote
            // preferences. Keep the service for diagnostics and activation
            // detection even when remote configuration is unavailable.
            dispatchReady(currentGeneration)
        }
    }

    override fun onServiceDied(deadService: XposedService) {
        if (service !== deadService) return
        generation.incrementAndGet()
        service = null
        remoteAccessAvailable = false
        preferenceCache.clear()
    }

    fun remotePreferencesOrNull(name: String): SharedPreferences? {
        preferenceCache[name]?.let { return it }
        if (!remoteAccessAvailable) return null
        val currentService = service ?: return null
        return runCatching {
            currentService.getRemotePreferences(name)
        }.onSuccess { preferences ->
            preferenceCache.putIfAbsent(name, preferences)
        }.onFailure { throwable ->
            Log.w(TAG, "Failed to obtain NPatch remote preferences group=$name", throwable)
        }.getOrNull()
    }

    fun openRemoteFileOrNull(name: String): ParcelFileDescriptor? {
        if (!remoteAccessAvailable) return null
        val currentService = service ?: return null
        return runCatching {
            currentService.openRemoteFile(name)
        }.onFailure { throwable ->
            Log.w(TAG, "Failed to open NPatch remote file name=$name", throwable)
        }.getOrNull()
    }

    fun listRemoteFilesOrNull(): Array<String>? {
        if (!remoteAccessAvailable) return null
        val currentService = service ?: return null
        return runCatching {
            currentService.listRemoteFiles()
        }.onFailure { throwable ->
            Log.w(TAG, "Failed to list NPatch remote files", throwable)
        }.getOrNull()
    }

    fun isRemoteAccessAvailable(): Boolean =
        service != null && remoteAccessAvailable

    fun serviceSnapshot(): ServiceSnapshot? {
        val currentService = service ?: return null
        return runCatching {
            ServiceSnapshot(
                apiVersion = currentService.apiVersion,
                frameworkName = currentService.frameworkName.orEmpty(),
                frameworkVersion = currentService.frameworkVersion.orEmpty(),
                frameworkVersionCode = currentService.frameworkVersionCode,
                frameworkProperties = currentService.frameworkProperties
            )
        }.onFailure { throwable ->
            Log.w(TAG, "Failed to inspect the active XposedService", throwable)
        }.getOrNull()
    }

    private fun dispatchReady(expectedGeneration: Long) {
        Handler(Looper.getMainLooper()).post {
            if (generation.get() == expectedGeneration && service != null) {
                readyCallback?.invoke()
            }
        }
    }

    private fun supportsRemoteAccess(candidate: XposedService): Boolean = runCatching {
        candidate.apiVersion >= XposedService.API_102 &&
            candidate.frameworkProperties and XposedService.PROP_CAP_REMOTE != 0L
    }.onFailure { throwable ->
        Log.w(TAG, "Failed to inspect NPatch XposedService capabilities", throwable)
    }.getOrDefault(false)

    private const val TAG = "WeTyperNPatch"
    private val PREFERENCE_GROUPS = arrayOf(
        "swipe_actions",
        "wetype_settings",
        "wetyper_activation"
    )
}
