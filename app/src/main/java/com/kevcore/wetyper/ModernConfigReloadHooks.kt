package com.kevcore.wetyper

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.xposed.wetypehook.ModuleRuntime
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import com.xposed.wetypehook.wetype.hook.WeTypeResourceHooks
import com.xposed.wetypehook.xposed.Log
import java.io.File

/**
 * Keeps each injected WeType process on one coherent config/module generation.
 * Processes restart themselves only when a startup-only decision changed or the
 * module APK backing the currently loaded code was replaced.
 */
object ModernConfigReloadHooks {
    private const val ACTION_RESTART_IME = "com.kevcore.wetyper.action.RESTART_IME"
    private const val ACTION_RELOAD = "com.kevcore.wetyper.action.RELOAD_CONFIG"

    @Volatile
    private var registeredContext: Context? = null

    @Volatile
    private var registeredBindingKey: String? = null

    @Volatile
    private var registeredPreferenceContext: Context? = null

    @Volatile
    private var registeredService: InputMethodService? = null

    @Volatile
    private var receiver: BroadcastReceiver? = null

    @Volatile
    private var featureHooksInstalled = false

    @Volatile
    private var lastRestartRequestUptimeMs = 0L

    @Volatile
    private var lastHandledRequestId: String? = null

    @Volatile
    private var pendingReloadIntent: Intent? = null

    private val reloadHandler = Handler(Looper.getMainLooper())
    private val applyPendingReload = Runnable {
        val intent = pendingReloadIntent ?: return@Runnable
        pendingReloadIntent = null
        handleReloadIntent(intent)
    }

    @Volatile
    private var pendingReadyRequestId: String? = null

    @Volatile
    private var pendingReadyRequestElapsedMs = 0L

    @Volatile
    private var pendingReadyOriginPid = 0

    @Volatile
    private var pendingReadyRequiresNewProcess = false

    @Volatile
    private var loadedModulePath: String? = null

    @Volatile
    private var loadedModuleStamp: String = "unavailable"

    @Volatile
    private var loadedModulePackageStamp: String = "unavailable"

    @Volatile
    private var processName: String = "unknown"

    @Volatile
    private var moduleResourceInvalidator: (() -> Unit)? = null

    @Volatile
    private var featureHookInstaller: ((String) -> Unit)? = null

    fun setFeatureHooksInstalled(installed: Boolean) {
        featureHooksInstalled = installed
    }

    fun setModuleResourceInvalidator(invalidator: (() -> Unit)?) {
        moduleResourceInvalidator = invalidator
    }

    fun setFeatureHookInstaller(installer: ((String) -> Unit)?) {
        featureHookInstaller = installer
    }

    fun onRemotePreferencesAvailable(activatedBefore: Boolean) {
        reloadHandler.post {
            runCatching {
                WeTypeSettings.reloadXposedPreferences()
                ModernActionSettings.invalidateRuntimeCaches()
                WeTypeResourceHooks.clearLightweightRuntimeCaches()
                ModernKeyLabelHooks.onConfigReload()
                ModernSwipeHooks.onConfigReload()

                val activatedAfter = ModernActionSettings.isModuleActivated()
                if (activatedAfter && (!activatedBefore || !featureHooksInstalled)) {
                    reconcileFeatureHooksAfterReload("remote-service-bind")
                }
                if (activatedAfter && ModernActionSettings.isAppearanceEnabled()) {
                    WeTypeResourceHooks.onAppearanceRuntimeReloaded()
                }
                Log.i(
                    "Success: Modern remote preferences rebound process=$processName " +
                        "activated=$activatedBefore->$activatedAfter hooks=$featureHooksInstalled"
                )
            }.onFailure { throwable ->
                Log.i("Failed: Apply late Modern remote preferences process=$processName")
                Log.i(throwable)
            }
        }
    }

    @Synchronized
    fun bindProcess(context: Context, moduleApkPath: String?, currentProcessName: String) {
        val credentialContext = context.applicationContext ?: context
        val appContext = ActionConfig.deviceProtectedAppContext(credentialContext)
        val bindingKey = "${appContext.packageName}|${appContext.applicationInfo.uid}|$currentProcessName"
        if (currentProcessName.endsWith(":hld") &&
            registeredBindingKey == bindingKey &&
            receiver != null
        ) {
            if (registeredPreferenceContext == null) {
                registeredPreferenceContext = credentialContext
            }
            return
        }
        val resolvedModulePath = ModuleRuntime.resolveModuleApkPath() ?: moduleApkPath
        loadedModulePath = resolvedModulePath
        loadedModuleStamp = moduleStamp(resolvedModulePath)
        loadedModulePackageStamp = modulePackageStamp(credentialContext)
        processName = currentProcessName
        PersistentDebugLogger.configure(
            appContext,
            ActionConfig.getBooleanForHook(
                ActionConfig.KEY_DEBUG_LOG_ENABLED,
                ActionConfig.DEFAULT_DEBUG_LOG_ENABLED
            ),
            ActionConfig.getIntForHook(
                ActionConfig.KEY_DEBUG_LOG_MAX_MB,
                ActionConfig.DEFAULT_DEBUG_LOG_MAX_MB
            )
        )
        if (!currentProcessName.endsWith(":hld")) {
            Log.i("Diagnostic: Skip Modern config receiver outside IME process=$currentProcessName; persistent logger follows debug switch")
            return
        }
        registeredContext?.let(::unregister)
        registeredContext = appContext
        registeredBindingKey = bindingKey
        registeredPreferenceContext = credentialContext
        restorePendingReady(credentialContext)
        register(appContext)
    }

    fun bindImeService(service: InputMethodService?) {
        registeredService = service
        if (service != null && receiver == null) {
            bindProcess(service, loadedModulePath, processName)
        }
    }

    fun markImeReady(stage: String) {
        val requestId = pendingReadyRequestId ?: return
        if (pendingReadyRequiresNewProcess && pendingReadyOriginPid == android.os.Process.myPid()) {
            Log.i(
                "Diagnostic: Modern reload ACK deferred process=$processName id=$requestId " +
                    "stage=$stage originPid=$pendingReadyOriginPid currentPid=${android.os.Process.myPid()}"
            )
            return
        }
        val elapsed = elapsedSinceRequest(pendingReadyRequestElapsedMs)
        Log.i(
            "Diagnostic: Modern reload ready process=$processName id=$requestId " +
                "stage=$stage elapsedMs=$elapsed"
        )
        pendingReadyRequestId = null
        pendingReadyRequestElapsedMs = 0L
        pendingReadyOriginPid = 0
        pendingReadyRequiresNewProcess = false
        publishReloadResult(requestId, success = true, message = "输入法重载已就绪")
        (registeredPreferenceContext ?: registeredContext)
            ?.let { ActionConfig.clearNamedPrefs(it, RELOAD_STATE_PREFS) }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun register(context: Context) {
        if (receiver != null) return
        val reloadReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (action != ACTION_RESTART_IME && action != ACTION_RELOAD) return
                receiverContext ?: registeredContext ?: return
                val requestId = intent.getStringExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ID)
                    ?: "legacy-${intent.getLongExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED, 0L)}"
                val requestElapsed = intent.getLongExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED, 0L)
                if (requestId == lastHandledRequestId) {
                    Log.i(
                        "Diagnostic: Modern reload duplicate ignored process=$processName " +
                            "id=$requestId action=$action"
                    )
                    return
                }
                Log.i(
                    "Diagnostic: Modern reload queued process=$processName id=$requestId " +
                        "action=$action elapsedMs=${elapsedSinceRequest(requestElapsed)}"
                )
                pendingReloadIntent = Intent(intent)
                reloadHandler.removeCallbacks(applyPendingReload)
                val delayMs = if (action == ACTION_RESTART_IME) EXPLICIT_RESTART_COALESCE_MS else AUTOSAVE_COALESCE_MS
                reloadHandler.postDelayed(applyPendingReload, delayMs)
            }
        }
        runCatching {
            val filter = IntentFilter().apply {
                addAction(ACTION_RESTART_IME)
                addAction(ACTION_RELOAD)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(reloadReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(reloadReceiver, filter)
            }
            receiver = reloadReceiver
            Log.i(
                "Success: Register Modern process config receiver process=$processName " +
                    "module=$loadedModuleStamp appearance=${ModernActionSettings.isAppearanceEnabled()}"
            )
        }.onFailure {
            Log.e("Failed: Register Modern process config receiver: ${it.message}")
        }
    }

    private fun handleReloadIntent(intent: Intent) {
        val targetContext = registeredContext ?: return
        val preferenceContext = registeredPreferenceContext ?: targetContext
        val action = intent.action ?: return
        val requestId = intent.getStringExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ID)
            ?: "legacy-${intent.getLongExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED, 0L)}"
        val requestElapsed = intent.getLongExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED, 0L)
        val revision = intent.getLongExtra(ActionConfig.EXTRA_CONFIG_REVISION, -1L)
        if (requestId == lastHandledRequestId) return
        lastHandledRequestId = requestId
        Log.i(
            "Diagnostic: Modern reload receive process=$processName id=$requestId revision=$revision " +
                "action=$action elapsedMs=${elapsedSinceRequest(requestElapsed)}"
        )

        val configChangedKeys = changedPrefsKeys(
            intent,
            ActionConfig.EXTRA_CONFIG_BUNDLE,
            ActionConfig.prefs(preferenceContext)
        )
        val personalizationChangedKeys = changedPrefsKeys(
            intent,
            ActionConfig.EXTRA_PERSONALIZATION_BUNDLE,
            ActionConfig.personalizationPrefs(preferenceContext)
        )
        val changedKeys = linkedSetOf<String>().apply {
            addAll(configChangedKeys)
            addAll(personalizationChangedKeys)
        }
        val runtimeChangedKeys = changedKeys.filterNotTo(linkedSetOf()) {
            it == ActionConfig.KEY_CONFIG_VERSION
        }
        val appearanceBefore = ModernActionSettings.isAppearanceEnabled()
        val activatedBefore = ModernActionSettings.isModuleActivated()
        val configSaved = ActionConfig.applyConfigExtras(preferenceContext, intent)
        val personalizationSaved = ActionConfig.applyPersonalizationExtras(preferenceContext, intent)
        val hasPrefsChange = configChangedKeys.isNotEmpty() || personalizationChangedKeys.isNotEmpty()
        if (hasPrefsChange) {
            ActionConfig.forceReloadForHook(preferenceContext)
            WeTypeSettings.reloadXposedPreferences()
        }
        ModernActionSettings.refreshFromConfigIntent(intent, changedKeys)
        val keyDisplayRuntimeChanged = runtimeChangedKeys.any(::isKeyDisplayRuntimeKey)
        val keyLabelRuntimeChanged = runtimeChangedKeys.any(::isKeyLabelRuntimeKey)
        val touchRuntimeChanged = runtimeChangedKeys.any(::isTouchRuntimeKey)
        val feedbackRuntimeChanged = runtimeChangedKeys.any(::isFeedbackRuntimeKey)
        val appearanceRuntimeChanged = runtimeChangedKeys.any(::isAppearanceRuntimeKey)
        val expandedCandidateRuntimeChanged = runtimeChangedKeys.any(::isExpandedCandidateRuntimeKey)
        val logoFontRuntimeChanged = runtimeChangedKeys.any(::isLogoFontRuntimeKey)
        if (keyDisplayRuntimeChanged) {
            WeTypeResourceHooks.clearLightweightRuntimeCaches()
        }
        if (keyLabelRuntimeChanged) {
            ModernKeyLabelHooks.onConfigReload()
        }
        if (touchRuntimeChanged) {
            ModernSwipeHooks.onConfigReload()
        }
        if (touchRuntimeChanged && !ModernActionSettings.hasKeyboardTouchRuntimeWork()) {
            ModernSwipeHooks.clearRuntimeTouchCaches()
        }
        if (keyLabelRuntimeChanged && !ModernActionSettings.hasKeyLabelDrawingRuntimeWork()) {
            ModernKeyLabelHooks.clearRuntimeLabelCaches()
        }
        PersistentDebugLogger.configure(
            targetContext,
            ActionConfig.getBooleanForHook(
                ActionConfig.KEY_DEBUG_LOG_ENABLED,
                ActionConfig.DEFAULT_DEBUG_LOG_ENABLED
            ),
            ActionConfig.getIntForHook(
                ActionConfig.KEY_DEBUG_LOG_MAX_MB,
                ActionConfig.DEFAULT_DEBUG_LOG_MAX_MB
            )
        )
        if (feedbackRuntimeChanged) {
            ModernFeedbackRuntime.onConfigReload()
        }
        val appearanceAfter = ModernActionSettings.isAppearanceEnabled()
        val activatedAfter = ModernActionSettings.isModuleActivated()
        val activationChanged = activatedBefore != activatedAfter
        if (activatedAfter && shouldReconcileFeatureHooks(runtimeChangedKeys, activationChanged)) {
            reconcileFeatureHooksAfterReload("config-reload")
        }
        if (activatedAfter && (logoFontRuntimeChanged || appearanceRuntimeChanged || activationChanged)) {
            if (ModernActionSettings.isLogoFontAppearanceEnabled()) {
                WeTypeResourceHooks.refreshFontTypeface()
                ModernKeyLabelHooks.onFontConfigReload()
            } else {
                WeTypeResourceHooks.onDisabledAppearanceSectionsReloaded()
            }
        }
        if (appearanceAfter && (appearanceRuntimeChanged || activationChanged || appearanceBefore != appearanceAfter)) {
            WeTypeResourceHooks.onAppearanceRuntimeReloaded()
            reloadHandler.post {
                if (!ModernActionSettings.isKeyToolbarAppearanceEnabled()) return@post
                WeTypeResourceHooks.refreshImeActionKeyColors(
                    registeredService?.window?.window?.decorView
                )
            }
            if (ModernActionSettings.isExpandedCandidateAppearanceEnabled() && expandedCandidateRuntimeChanged) {
                ModernExpandedCandidateHooks.onThemeConfigReload()
            }
        } else if (appearanceBefore && !appearanceAfter) {
            com.xposed.wetypehook.wetype.hook.WeTypeResourceHooks.onAppearanceRuntimeDisabled()
            com.xposed.wetypehook.wetype.hook.WeTypeAppearanceHooks.onAppearanceRuntimeDisabled()
            val restored = AppearanceMutationGate.restoreAllHostOriginals()
            Log.i("Success: Appearance disabled — caches cleared and restored host originals count=$restored")
        } else if (appearanceAfter && expandedCandidateRuntimeChanged && ModernActionSettings.isExpandedCandidateAppearanceEnabled()) {
            ModernExpandedCandidateHooks.onThemeConfigReload()
        }
        if (!activatedAfter && activationChanged) {
            PersistentDebugLogger.stop()
            ModernFeedbackRuntime.release()
            ModernSwipeHooks.onModuleDisabled()
            ModernKeyLabelHooks.clearRuntimeLabelCaches()
            ModernPanelHooks.bindImeService(null)
        }
        val currentModulePath = ModuleRuntime.resolveModuleApkPath() ?: loadedModulePath
        val currentModuleStamp = moduleStamp(currentModulePath)
        val currentModulePackageStamp =
            intent.getStringExtra(ActionConfig.EXTRA_MODULE_PACKAGE_STAMP)
                ?.takeIf { it.isNotBlank() }
                ?: modulePackageStamp(preferenceContext)
        val moduleChanged =
            currentModulePath != loadedModulePath ||
                currentModuleStamp != loadedModuleStamp ||
                currentModulePackageStamp != loadedModulePackageStamp
        val explicitRestart = action == ACTION_RESTART_IME
        val externalRestartOwner = intent.getBooleanExtra(ActionConfig.EXTRA_EXTERNAL_RESTART_OWNER, false)
        if (moduleChanged || explicitRestart || !activatedAfter) {
            moduleResourceInvalidator?.invoke()
        }
        Log.i(
            "Diagnostic: Modern config reload process=$processName action=$action revision=$revision " +
                "configSaved=$configSaved personalizationSaved=$personalizationSaved " +
                "changed=${runtimeChangedKeys.size}/${changedKeys.size} " +
                "panel=${ModernActionSettings.panelBehaviorDiagnostic()} " +
                "appearance=$appearanceBefore->$appearanceAfter " +
                "activated=$activatedBefore->$activatedAfter hooks=$featureHooksInstalled " +
                "moduleLoadedPath=${loadedModulePath ?: "unavailable"} " +
                "moduleCurrentPath=${currentModulePath ?: "unavailable"} " +
                "moduleLoaded=$loadedModuleStamp moduleCurrent=$currentModuleStamp " +
                "moduleLoadedPackage=$loadedModulePackageStamp " +
                "moduleCurrentPackage=$currentModulePackageStamp moduleChanged=$moduleChanged"
        )

        val restartReason = when {
            moduleChanged -> "module-updated"
            explicitRestart && !externalRestartOwner -> "explicit-user-reload"
            activationChanged && !externalRestartOwner -> "activation-changed"
            else -> null
        }
        val requiresNewProcess = restartReason != null || externalRestartOwner
        pendingReadyRequestId = requestId
        pendingReadyRequestElapsedMs = requestElapsed
        pendingReadyOriginPid = android.os.Process.myPid()
        pendingReadyRequiresNewProcess = requiresNewProcess
        if (requiresNewProcess) {
            persistPendingReady(
                preferenceContext,
                requestId,
                requestElapsed,
                pendingReadyOriginPid,
                pendingReadyRequiresNewProcess
            )
        }
        Log.i(
            "Diagnostic: Modern reload decision process=$processName id=$requestId " +
                "restart=$requiresNewProcess owner=${if (externalRestartOwner) "external" else "injected"} " +
                "reason=${restartReason ?: if (externalRestartOwner) "external-force-stop" else "soft-reload"} " +
                "elapsedMs=${elapsedSinceRequest(requestElapsed)}"
        )

        if (restartReason != null) {
            requestProcessRestart(
                reason = restartReason,
                requestId = requestId,
                requestElapsed = requestElapsed
            )
        } else if (!externalRestartOwner) {
            markImeReady("config-applied")
        }
    }

    private fun changedPrefsKeys(
        intent: Intent,
        extraName: String,
        preferences: SharedPreferences
    ): Set<String> {
        val bundle = intent.getBundleExtra(extraName) ?: return emptySet()
        val existing = preferences.all
        val changed = linkedSetOf<String>()
        if (ActionConfig.isPrefsBundleFullSnapshot(intent, extraName)) {
            existing.keys.forEach { key ->
                if (key != null && !bundle.containsKey(key)) changed += key
            }
        }
        bundle.keySet().forEach { key ->
            val newValue = bundle.get(key)
            if (!existing.containsKey(key) || !preferenceValuesEqual(newValue, existing[key])) {
                changed += key
            }
        }
        return changed
    }

    private fun preferenceValuesEqual(left: Any?, right: Any?): Boolean =
        when {
            left === right -> true
            left == null || right == null -> false
            left is Float && right is Float -> left.compareTo(right) == 0
            else -> left == right
        }

    private fun shouldReconcileFeatureHooks(keys: Set<String>, activationChanged: Boolean): Boolean {
        if (!ModernActionSettings.hasAnyInstallableHookWork()) return false
        return activationChanged ||
            !featureHooksInstalled ||
            keys.any(::isFeatureHookGateKey)
    }

    private fun isFeatureHookGateKey(key: String): Boolean =
            key == ActionConfig.KEY_MODULE_USER_ENABLED ||
            key == ActionConfig.KEY_MODULE_ACTIVATED ||
            key == ActionConfig.KEY_UI_APPEARANCE_ENABLED ||
            key.startsWith("ui_appearance_") ||
            isAppearanceRuntimeKey(key) ||
            isBottomBarRuntimeKey(key) ||
            isTouchRuntimeKey(key) ||
            isKeyLabelRuntimeKey(key) ||
            isFeedbackRuntimeKey(key) ||
            isKeyDisplayRuntimeKey(key)

    private fun isAppearanceRuntimeKey(key: String): Boolean =
        key == ActionConfig.KEY_UI_APPEARANCE_ENABLED ||
            key.startsWith("ui_appearance_") ||
            key == ActionConfig.KEY_UI_BRAND_COLOR ||
            key == ActionConfig.KEY_UI_BRAND_COLOR_DIRECT ||
            key == ActionConfig.KEY_UI_KEY_BG_ALPHA ||
            key == ActionConfig.KEY_UI_KEY_CORNER_RADIUS ||
            key == ActionConfig.KEY_UI_PANEL_HIDE_ENABLED ||
            key.startsWith("ui_light_") ||
            key.startsWith("ui_dark_") ||
            key.startsWith("ui_bg_") ||
            key.startsWith("ui_candidate_") ||
            key.startsWith("ui_normal_candidate_") ||
            key.startsWith("ui_expanded_") ||
            key.startsWith("ui_popup_") ||
            key.startsWith("ui_toolbar_icon_") ||
            key.startsWith("ui_logo_") ||
            key.startsWith("ui_custom_logo_") ||
            key.startsWith("ui_system_font") ||
            key.startsWith("ui_custom_font_") ||
            key.startsWith("ui_window_") ||
            key.startsWith("ui_edge_")

    private fun isBottomBarRuntimeKey(key: String): Boolean =
        key.startsWith("miui_bottom_") ||
            key.startsWith("oppo_bottom_") ||
            key.startsWith("bottom_bar_")

    private fun isExpandedCandidateRuntimeKey(key: String): Boolean =
        key == ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED ||
            key.contains("expanded_candidate", ignoreCase = true)

    private fun isLogoFontRuntimeKey(key: String): Boolean =
        key == ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED ||
            key.contains("font", ignoreCase = true) ||
            key.contains("logo", ignoreCase = true)

    private fun isKeyDisplayRuntimeKey(key: String): Boolean =
        key == ActionConfig.KEY_UI_APPEARANCE_KEY_DISPLAY_ENABLED ||
        key == ActionConfig.KEY_KEY_DISPLAY_ENABLED ||
            key == ActionConfig.KEY_KEY_DISPLAY_COLOR_ENABLED ||
            key == ActionConfig.KEY_KEY_LAYOUT_ENABLED ||
            key == ActionConfig.KEY_KEY_LAYOUT_JSON ||
            key == ActionConfig.KEY_PUNCT_OFFSET_ENABLED ||
            key == ActionConfig.KEY_PUNCT_OFFSET_X ||
            key == ActionConfig.KEY_PUNCT_OFFSET_Y ||
            key == ActionConfig.KEY_UI_KEY_TEXT_SIZE_PERCENT ||
            key == ActionConfig.KEY_UI_KEY_TEXT_WEIGHT ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_MODE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_TEXT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_ICON_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_CUSTOM_ICON_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_CUSTOM_ICON_DATA_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_CUSTOM_ICON_EXT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_BG_COLOR_LIGHT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_BG_COLOR_DARK_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_PRESSED_COLOR_LIGHT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_PRESSED_COLOR_DARK_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_TEXT_COLOR_LIGHT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_TEXT_COLOR_DARK_PREFIX)

    private fun isKeyLabelRuntimeKey(key: String): Boolean =
        key == ActionConfig.KEY_SWIPE_LABEL_ENABLED ||
            key == ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE ||
            key == ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY ||
            key == ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9 ||
            key == ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE ||
            key == ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_SPECIAL ||
            key == ActionConfig.KEY_UP_SWIPE_LABEL_OFFSET_X ||
            key == ActionConfig.KEY_UP_SWIPE_LABEL_OFFSET_Y ||
            key == ActionConfig.KEY_DOWN_SWIPE_LABEL_OFFSET_X ||
            key == ActionConfig.KEY_DOWN_SWIPE_LABEL_OFFSET_Y ||
            key == ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT ||
            key == ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK ||
            key == ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT ||
            key == ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK ||
            key == ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT ||
            key == ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK ||
            key.startsWith(ActionConfig.KEY_UP_LABEL_OVERRIDE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_DOWN_LABEL_OVERRIDE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_UP_LABEL_HIDDEN_PREFIX) ||
            key.startsWith(ActionConfig.KEY_DOWN_LABEL_HIDDEN_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_PATH_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_TYPE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_SIZE_PERCENT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_OFFSET_X_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_OFFSET_Y_PREFIX)

    private fun isTouchRuntimeKey(key: String): Boolean =
        key.startsWith(ActionConfig.KEY_UP_MODE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_UP_VALUE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_DOWN_MODE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_DOWN_VALUE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_LONG_PRESS_PREFIX) ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9 ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE ||
            key == ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED ||
            key == ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED ||
            key == ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED

    private fun isFeedbackRuntimeKey(key: String): Boolean =
        key == ActionConfig.KEY_HAPTIC_ENABLED ||
            key == ActionConfig.KEY_HAPTIC_DOWN_MODE ||
            key == ActionConfig.KEY_HAPTIC_UP_MODE ||
            key == ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE ||
            key == ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE ||
            key == ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS ||
            key == ActionConfig.KEY_HAPTIC_UP_DURATION_MS ||
            key == ActionConfig.KEY_HAPTIC_DOWN_STRENGTH ||
            key == ActionConfig.KEY_HAPTIC_UP_STRENGTH ||
            key == ActionConfig.KEY_SOUND_ENABLED ||
            key.startsWith(ActionConfig.KEY_SOUND_SLOT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_HAPTIC_SLOT_PREFIX)

    private fun reconcileFeatureHooksAfterReload(reason: String) {
        val installer = featureHookInstaller ?: return
        runCatching {
            installer(reason)
        }.onFailure {
            Log.i(
                "Failed: Reconcile Modern feature hooks after config reload " +
                    "process=$processName hooks=$featureHooksInstalled"
            )
            Log.i(it)
        }
    }

    private fun requestProcessRestart(reason: String, requestId: String, requestElapsed: Long) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastRestartRequestUptimeMs in 0..999L) return
        lastRestartRequestUptimeMs = now
        Log.i(
            "Success: Modern process reload requested process=$processName reason=$reason " +
                "id=$requestId appearance=${ModernActionSettings.isAppearanceEnabled()} " +
                "elapsedMs=${elapsedSinceRequest(requestElapsed)}"
        )
        runCatching { registeredService?.requestHideSelf(0) }
        Handler(Looper.getMainLooper()).postDelayed({
            android.os.Process.killProcess(android.os.Process.myPid())
        }, PROCESS_RESTART_DELAY_MS)
    }

    private fun publishReloadResult(requestId: String, success: Boolean, message: String) {
        val context = registeredContext ?: return
        context.sendBroadcast(
            Intent(ActionConfig.ACTION_RELOAD_RESULT)
                .setPackage(ActionConfig.MODULE_PACKAGE)
                .putExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ID, requestId)
                .putExtra(ActionConfig.EXTRA_RELOAD_SUCCESS, success)
                .putExtra(ActionConfig.EXTRA_RELOAD_MESSAGE, message)
        )
    }

    private fun unregister(context: Context) {
        val currentReceiver = receiver ?: return
        PersistentDebugLogger.stop()
        runCatching { context.unregisterReceiver(currentReceiver) }
        reloadHandler.removeCallbacks(applyPendingReload)
        pendingReloadIntent = null
        receiver = null
        registeredBindingKey = null
    }

    private fun moduleStamp(path: String?): String {
        if (path.isNullOrBlank()) return "unavailable"
        val file = File(path)
        return if (file.isFile) "${file.length()}:${file.lastModified()}" else "missing"
    }

    private fun modulePackageStamp(context: Context): String {
        return runCatching {
            val info = context.packageManager.getPackageInfo(ActionConfig.MODULE_PACKAGE, 0)
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            "$versionCode:${info.lastUpdateTime}:${info.applicationInfo?.sourceDir.orEmpty()}"
        }.getOrDefault("unavailable")
    }

    private fun elapsedSinceRequest(requestElapsed: Long): Long =
        if (requestElapsed <= 0L) -1L
        else (android.os.SystemClock.elapsedRealtime() - requestElapsed).coerceAtLeast(0L)

    private fun persistPendingReady(
        context: Context,
        requestId: String,
        requestElapsed: Long,
        originPid: Int,
        requiresNewProcess: Boolean
    ) {
        ActionConfig.migrateSharedPreferencesToDeviceProtected(
            ActionConfig.deviceProtectedAppContext(context),
            context.applicationContext ?: context,
            RELOAD_STATE_PREFS
        )
        ActionConfig.namedPrefs(context, RELOAD_STATE_PREFS)
            .edit()
            .putString(RELOAD_STATE_REQUEST_ID, requestId)
            .putLong(RELOAD_STATE_REQUEST_ELAPSED, requestElapsed)
            .putInt(RELOAD_STATE_ORIGIN_PID, originPid)
            .putBoolean(RELOAD_STATE_REQUIRES_NEW_PROCESS, requiresNewProcess)
            .apply()
    }

    private fun restorePendingReady(context: Context) {
        ActionConfig.migrateSharedPreferencesToDeviceProtected(
            ActionConfig.deviceProtectedAppContext(context),
            context.applicationContext ?: context,
            RELOAD_STATE_PREFS
        )
        val preferences = ActionConfig.namedPrefs(context, RELOAD_STATE_PREFS)
        pendingReadyRequestId = preferences.getString(RELOAD_STATE_REQUEST_ID, null)
        pendingReadyRequestElapsedMs = preferences.getLong(RELOAD_STATE_REQUEST_ELAPSED, 0L)
        pendingReadyOriginPid = preferences.getInt(RELOAD_STATE_ORIGIN_PID, 0)
        pendingReadyRequiresNewProcess = preferences.getBoolean(RELOAD_STATE_REQUIRES_NEW_PROCESS, false)
    }

    internal const val AUTOSAVE_COALESCE_MS = 16L
    internal const val EXPLICIT_RESTART_COALESCE_MS = 16L
    internal const val PROCESS_RESTART_DELAY_MS = 80L
    internal const val RELOAD_STATE_PREFS = "wetyper_reload_runtime"
    internal const val RELOAD_STATE_REQUEST_ID = "request_id"
    internal const val RELOAD_STATE_REQUEST_ELAPSED = "request_elapsed"
    internal const val RELOAD_STATE_ORIGIN_PID = "origin_pid"
    internal const val RELOAD_STATE_REQUIRES_NEW_PROCESS = "requires_new_process"
}
