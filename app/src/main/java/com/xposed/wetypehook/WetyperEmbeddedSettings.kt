package com.kevcore.wetyper

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Resources
import android.database.Cursor
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import androidx.activity.ComponentDialog
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.ActivityOptionsCompat
import com.xposed.wetypehook.ModuleRuntime
import com.xposed.wetypehook.ModuleActivationTracker
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import java.io.File
import java.security.MessageDigest
import java.util.WeakHashMap
import java.util.UUID

object WeTypeEmbeddedSettings {
    private val resultOwners = WeakHashMap<Activity, EmbeddedResultOwner>()

    fun show(activity: Activity): Boolean {
        return runCatching {
            val modulePreferencesContext = createModulePreferencesContext(activity)
            val swipePreferences = remoteOrLocalPreferences(
                activity,
                modulePreferencesContext,
                ActionConfig.PREFS_NAME
            )
            val personalizationPreferences = remoteOrLocalPreferences(
                activity,
                modulePreferencesContext,
                ActionConfig.PERSONALIZATION_PREFS_NAME
            )
            val activationPreferences = remoteOrLocalPreferences(
                activity,
                modulePreferencesContext,
                "wetyper_activation"
            )
            ActionConfig.bindEmbeddedPreferences(swipePreferences, personalizationPreferences)
            ActivationService.bindEmbeddedPreferences(activationPreferences)
            refreshHostEmbeddedActivationState(activity, swipePreferences)
            val moduleContext = createModuleResourceContext(activity)
            val resultOwner = synchronized(resultOwners) {
                resultOwners.getOrPut(activity) { EmbeddedResultOwner(activity, moduleContext) }
            }
            val migration = migrateInstalledActivationIfAvailable(activity)
            if (migration.alreadyActivated || migration.migrated || migration.providerAvailable) {
                return@runCatching showDialogSafely(
                    activity,
                    moduleContext,
                    swipePreferences,
                    resultOwner,
                    "activation-ready"
                )
            } else {
                Thread {
                    runCatching {
                        tryAutomaticRestoreByStableDeviceIds(activity)
                    }.onFailure {
                        Log.i("Diagnostic: Embedded activation restore worker failed before UI: ${it.message}")
                    }
                    Handler(Looper.getMainLooper()).post {
                        showDialogSafely(
                            activity,
                            moduleContext,
                            swipePreferences,
                            resultOwner,
                            "activation-restore-finished"
                        )
                    }
                }.apply {
                    uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { _, throwable ->
                        Log.e("Failed: NPatch embedded settings restore worker")
                        Log.i(throwable)
                    }
                }.start()
            }
            true
        }.onFailure {
            Log.e("Failed: Open NPatch embedded WeTyper settings")
            Log.i(it)
        }.getOrDefault(false)
    }

    private fun remoteOrLocalPreferences(
        activity: Activity,
        modulePreferencesContext: Context?,
        name: String
    ): SharedPreferences =
        HookEnvironment.remotePreferencesOrNull(name)
            ?.takeIf(::isWritablePreferences)
            ?: ActionConfig.namedPrefs(modulePreferencesContext ?: activity, name)

    private fun createModulePreferencesContext(activity: Activity): Context? {
        return runCatching {
            activity.createPackageContext(
                ActionConfig.MODULE_PACKAGE,
                Context.CONTEXT_INCLUDE_CODE or Context.CONTEXT_IGNORE_SECURITY
            )
        }.onFailure {
            Log.i("Diagnostic: Module package prefs context unavailable for embedded settings: ${it.message}")
        }.getOrNull()
    }

    private fun isWritablePreferences(preferences: SharedPreferences): Boolean =
        runCatching { preferences.edit() }.isSuccess

    private fun showDialogSafely(
        activity: Activity,
        moduleContext: Context,
        prefs: SharedPreferences,
        resultOwner: ActivityResultRegistryOwner,
        reason: String
    ): Boolean {
        if (activity.isFinishing || activity.isDestroyed) {
            synchronized(resultOwners) { resultOwners.remove(activity) }
            Log.i("Diagnostic: Skip NPatch embedded settings; about activity already finishing reason=$reason")
            return false
        }
        return runCatching {
            showDialog(activity, moduleContext, prefs, resultOwner)
            true
        }.onFailure {
            synchronized(resultOwners) { resultOwners.remove(activity) }
            Log.e("Failed: Show NPatch embedded WeTyper settings reason=$reason")
            Log.i(it)
        }.getOrDefault(false)
    }

    fun shouldPreferEmbedded(activity: Activity): Boolean {
        val loadedApkPath = ModuleRuntime.resolveModuleApkPath(WeTypeEmbeddedSettings::class.java)
        val installedApkPath = installedModuleSourceDir(activity)
        val preferEmbedded = when {
            installedApkPath.isNullOrBlank() -> true
            loadedApkPath.isNullOrBlank() -> false
            else -> !sameFilePath(loadedApkPath, installedApkPath)
        }
        Log.i(
            "Diagnostic: Embedded settings runtime " +
                "standaloneVisible=${!installedApkPath.isNullOrBlank()} " +
                "preferEmbedded=$preferEmbedded " +
                "loaded=${loadedApkPath?.let(::pathTail).orEmpty()} " +
                "installed=${installedApkPath?.let(::pathTail).orEmpty()}"
        )
        return preferEmbedded
    }

    private fun migrateInstalledActivationIfAvailable(activity: Activity): MigrationResult {
        if (ActivationService.isActivated(activity)) {
            refreshEmbeddedActivationState(activity, "already-active")
            Log.i("Diagnostic: Embedded activation already present before bridge migration")
            return MigrationResult(alreadyActivated = true, providerAvailable = true)
        }
        return runCatching {
            var migrated = false
            val providerVisible = isActivationBridgeVisible(activity)
            Log.i("Diagnostic: Activation bridge provider visible=$providerVisible")
            val cursor = activity.contentResolver.query(
                ActivationBridgeProvider.URI,
                null,
                null,
                null,
                null
            )
            if (cursor == null) {
                Log.i("Diagnostic: Activation bridge query returned no cursor")
                return@runCatching MigrationResult(providerAvailable = false)
            }
            cursor.use { cursor ->
                if (!cursor.moveToFirst()) {
                    Log.i("Diagnostic: Activation bridge returned no rows")
                    return@use
                }
                val activated = cursor.getInt(cursor.getColumnIndexOrThrow("activated")) == 1
                val licenseKey = cursor.getString(cursor.getColumnIndexOrThrow("license_key")).orEmpty()
                if (!activated || licenseKey.isBlank()) {
                    Log.i(
                        "Diagnostic: Activation bridge has no migratable activation " +
                            "activated=$activated licensePresent=${licenseKey.isNotBlank()}"
                    )
                    return@use
                }
                val deviceId = cursor.getString(cursor.getColumnIndexOrThrow("device_id")).orEmpty()
                val bridgedCandidates = cursor.getOptionalString("device_id_candidates")
                    .split('\n', ',', ';')
                    .map(String::trim)
                    .filter(String::isNotBlank)
                val activationTime = cursor.getLong(cursor.getColumnIndexOrThrow("activation_time"))
                val verifiedTime = cursor.getOptionalLong("verified_time")
                val verifiedElapsed = cursor.getOptionalLong("verified_elapsed")
                val verifiedBootCount = cursor.getOptionalInt("verified_boot_count")
                ActivationService.saveActivationFromBridge(
                    context = activity,
                    licenseKey = licenseKey,
                    deviceId = deviceId,
                    activationTime = activationTime,
                    verifiedTime = verifiedTime,
                    verifiedElapsed = verifiedElapsed,
                    verifiedBootCount = verifiedBootCount,
                    deviceIdCandidates = bridgedCandidates
                )
                migrated = ActivationService.isActivated(activity)
                refreshEmbeddedActivationState(activity, "bridge-migration")
                Log.i(
                    "Success: Migrate installed-module activation into embedded remote preferences " +
                        "device=${fingerprint(deviceId)} candidates=${fingerprints(bridgedCandidates)}"
                )
            }
            MigrationResult(migrated = migrated, providerAvailable = true)
        }.onFailure {
            Log.i("Diagnostic: Installed-module activation bridge unavailable; stable device restore will run before UI: ${it.message}")
        }.getOrDefault(MigrationResult(providerAvailable = false))
    }

    private fun tryAutomaticRestoreByStableDeviceIds(activity: Activity): Boolean {
        val candidates = ActivationService.getStableDeviceIdCandidates(activity)
        Log.i(
            "Diagnostic: Embedded activation stable restore candidates " +
                "count=${candidates.size} ids=${fingerprints(candidates)}"
        )
        if (candidates.isEmpty()) {
            Log.i("Diagnostic: Skip embedded activation restore; no stable device ID candidates")
            return false
        }
        runCatching {
            val result = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { LicenseValidator.restoreActivationByStableDeviceIds(activity, candidates) }
                    .getOrElse { LicenseValidator.ValidationResult.Error(it.message ?: "restore failed") }
            }
            when (result) {
                is LicenseValidator.ValidationResult.Success -> {
                    refreshEmbeddedActivationState(activity, "stable-device-restore")
                    Log.i("Success: Auto-restored embedded activation by stable device ID before UI")
                    return ActivationService.isActivated(activity)
                }
                is LicenseValidator.ValidationResult.Invalid -> {
                    Log.i("Diagnostic: Server rejected embedded stable-device restore without local invalidation: ${result.message}")
                }
                is LicenseValidator.ValidationResult.Error -> {
                    Log.i("Diagnostic: Embedded stable-device restore unavailable; preserving current state: ${result.message}")
                }
            }
        }.onFailure {
            Log.i("Diagnostic: Embedded stable-device restore attempt failed; preserving current state: ${it.message}")
        }
        return false
    }

    private fun refreshHostEmbeddedActivationState(context: Context, hookPrefs: SharedPreferences) {
        if ((context.applicationContext ?: context).packageName == ActionConfig.MODULE_PACKAGE) return
        val locallyActive = ActivationService.isActivated(context) && ActivationService.validateActivation(context)
        val hostActive = ModuleActivationTracker.resolveStatusForUi(context).isActive
        val activatedForHook = (locallyActive || hostActive) && !NetworkAccessGuard.isAppNetworkBlocked(context)
        if (!activatedForHook) return
        val version = maxOf(
            System.currentTimeMillis(),
            hookPrefs.getLong(ActionConfig.KEY_CONFIG_VERSION, 0L) + 1L
        )
        val userEnabled = hookPrefs.getBoolean(
            ActionConfig.KEY_MODULE_USER_ENABLED,
            ActionConfig.DEFAULT_MODULE_USER_ENABLED
        )
        hookPrefs.edit()
            .putBoolean(ActionConfig.KEY_MODULE_ACTIVATED, userEnabled)
            .putLong(ActionConfig.KEY_CONFIG_VERSION, version)
            .commit()
        if (hostActive && userEnabled) {
            ActivationService.syncEmbeddedHostActivation(context, true)
        }
        ActionConfig.makePrefsReadable(context)
        ModuleActivationTracker.syncActivationFromUiContext(context)
        Log.i(
            "Success: Embedded host activation synced " +
                "locallyActive=$locallyActive hostActive=$hostActive userEnabled=$userEnabled"
        )
    }

    private fun refreshEmbeddedActivationState(context: Context, reason: String) {
        val locallyValid = ActivationService.isActivated(context) && ActivationService.validateActivation(context)
        val activatedForHook = locallyValid && !NetworkAccessGuard.isAppNetworkBlocked(context)
        ActivationService.syncActivationToHookConfig(context, activatedForHook)
        val requestedAt = SystemClock.elapsedRealtime()
        val intent = Intent(ActionConfig.ACTION_RELOAD)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ID, "$requestedAt-${UUID.randomUUID()}")
            .putExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED, requestedAt)
            .putExtra(
                ActionConfig.EXTRA_CONFIG_REVISION,
                ActionConfig.prefs(context).getLong(ActionConfig.KEY_CONFIG_VERSION, -1L)
            )
        ActionConfig.putConfigExtras(intent, ActionConfig.prefs(context))
        ActionConfig.putPersonalizationExtras(intent, ActionConfig.personalizationPrefs(context))
        embeddedReloadTargetPackages(context).forEach { targetPackage ->
            runCatching { context.sendBroadcast(Intent(intent).setPackage(targetPackage)) }
        }
        Log.i("Success: Refresh embedded activation gate reason=$reason activated=$activatedForHook")
    }

    private fun embeddedReloadTargetPackages(context: Context): List<String> {
        val targets = linkedSetOf<String>()
        runCatching {
            ModuleActivationTracker.readStatus(context).sourcePackage
                ?.takeIf { it.isNotBlank() }
                ?.let(targets::add)
        }
        runCatching {
            ActionConfig.statusPrefs(context).getString(ActionConfig.KEY_LAST_ACTIVE_PACKAGE, null)
                ?.takeIf { it.isNotBlank() }
                ?.let(targets::add)
        }
        targets += ActionConfig.TARGET_PACKAGE
        return targets.toList()
    }

    fun dispatchActivityResult(
        activity: Activity,
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ): Boolean = synchronized(resultOwners) {
        resultOwners[activity]?.activityResultRegistry?.dispatchResult(requestCode, resultCode, data) == true
    }

    private fun createModuleResourceContext(activity: Activity): Context {
        ModuleRuntime.updateModuleApkPathFromEmbeddedCandidate(activity.applicationInfo?.sourceDir)
        val moduleApkPath = ModuleRuntime.resolveModuleApkPath(WeTypeEmbeddedSettings::class.java)
        if (!moduleApkPath.isNullOrBlank()) {
            return createApkResourceContext(activity, moduleApkPath)
        }

        val modulePackageContext = runCatching {
            activity.createPackageContext(
                ActionConfig.MODULE_PACKAGE,
                Context.CONTEXT_INCLUDE_CODE or Context.CONTEXT_IGNORE_SECURITY
            )
        }.getOrNull()
        if (modulePackageContext != null) {
            Log.i("Diagnostic: Falling back to installed module package resources for embedded settings")
            return ContextThemeWrapper(modulePackageContext, R.style.AppTheme)
        }

        error("Embedded module APK path unavailable")
    }

    private fun createApkResourceContext(activity: Activity, moduleApkPath: String): Context {
        val assetManager = AssetManager::class.java.getDeclaredConstructor().newInstance()
        val cookie = AssetManager::class.java
            .getMethod("addAssetPath", String::class.java)
            .invoke(assetManager, moduleApkPath) as Int
        check(cookie != 0) { "Cannot attach embedded module APK resources" }
        val resources = Resources(
            assetManager,
            activity.resources.displayMetrics,
            activity.resources.configuration
        )
        return object : ContextWrapper(activity) {
            private val moduleTheme by lazy {
                resources.newTheme().apply {
                    setTo(activity.theme)
                    applyStyle(R.style.AppTheme, true)
                }
            }

            override fun getAssets(): AssetManager = assetManager
            override fun getResources(): Resources = resources
            override fun getTheme(): Resources.Theme = moduleTheme
            override fun getClassLoader(): ClassLoader = WeTypeEmbeddedSettings::class.java.classLoader!!
            override fun getPackageName(): String = activity.packageName
            override fun getApplicationContext(): Context = this
        }
    }

    @Suppress("DEPRECATION")
    private fun installedModuleSourceDir(context: Context): String? {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getApplicationInfo(
                    ActionConfig.MODULE_PACKAGE,
                    PackageManager.ApplicationInfoFlags.of(0)
                )
            } else {
                context.packageManager.getApplicationInfo(ActionConfig.MODULE_PACKAGE, 0)
            }
            info.sourceDir
        }.getOrNull()
    }

    @Suppress("DEPRECATION")
    private fun isActivationBridgeVisible(context: Context): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.resolveContentProvider(
                    ActivationBridgeProvider.AUTHORITY,
                    PackageManager.ComponentInfoFlags.of(0)
                ) != null
            } else {
                context.packageManager.resolveContentProvider(ActivationBridgeProvider.AUTHORITY, 0) != null
            }
        }.getOrDefault(false)
    }

    private fun sameFilePath(left: String, right: String): Boolean {
        return runCatching { File(left).canonicalPath == File(right).canonicalPath }
            .getOrElse { left == right }
    }

    private fun pathTail(path: String): String = path.substringAfterLast('/')

    private fun Cursor.getOptionalString(column: String): String {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index).orEmpty() else ""
    }

    private fun Cursor.getOptionalLong(column: String): Long {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else 0L
    }

    private fun Cursor.getOptionalInt(column: String): Int {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getInt(index) else 0
    }

    private fun fingerprints(values: List<String>): String =
        values.take(8).joinToString(prefix = "[", postfix = "]") { fingerprint(it) }

    private fun fingerprint(value: String): String {
        if (value.isBlank()) return "blank"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return digest.take(4).joinToString("") { "%02x".format(it) }
    }

    private data class MigrationResult(
        val migrated: Boolean = false,
        val providerAvailable: Boolean,
        val alreadyActivated: Boolean = false
    )

    private fun showDialog(
        activity: Activity,
        moduleContext: Context,
        prefs: SharedPreferences,
        resultOwner: ActivityResultRegistryOwner
    ) {
        val dialog = ComponentDialog(activity, android.R.style.Theme_Material_Light_NoActionBar)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val composeView = ComposeView(moduleContext).apply {
            setContent {
                CompositionLocalProvider(
                    androidx.activity.compose.LocalActivityResultRegistryOwner provides resultOwner
                ) {
                    WeTyperSettingsApp(prefs)
                }
            }
        }
        dialog.setContentView(
            composeView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        dialog.setOnDismissListener {
            synchronized(resultOwners) { resultOwners.remove(activity) }
        }
        dialog.setOnShowListener {
            dialog.window?.let { window ->
                window.setBackgroundDrawableResource(android.R.color.transparent)
                window.setGravity(Gravity.CENTER)
                window.attributes = window.attributes.apply {
                    width = ViewGroup.LayoutParams.MATCH_PARENT
                    height = ViewGroup.LayoutParams.MATCH_PARENT
                    dimAmount = 0f
                }
                window.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        }
        dialog.show()
        Log.i("Success: Open NPatch embedded settings with module resources")
    }

    private class EmbeddedResultOwner(
        private val activity: Activity,
        private val moduleContext: Context
    ) : ActivityResultRegistryOwner {
        override val activityResultRegistry: ActivityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) {
                val synchronous = contract.getSynchronousResult(moduleContext, input)
                if (synchronous != null) {
                    Handler(Looper.getMainLooper()).post {
                        dispatchResult(requestCode, synchronous.value)
                    }
                    return
                }
                val intent = contract.createIntent(moduleContext, input)
                activity.startActivityForResult(intent, requestCode, options?.toBundle())
            }
        }
    }
}
