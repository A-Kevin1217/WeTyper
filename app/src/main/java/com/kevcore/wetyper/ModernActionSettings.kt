package com.kevcore.wetyper

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.xposed.wetypehook.xposed.HookEnvironment
import java.lang.reflect.Method
import java.lang.reflect.Modifier

object ModernActionSettings {
    private const val LEGACY_APPEARANCE_KEY = "appearance_enabled"

    @Volatile
    private var actionPreferences: SharedPreferences? = null

    @Volatile
    private var personalizationPreferences: SharedPreferences? = null

    @Volatile
    private var broadcastAppearanceOverride: Boolean? = null

    @Volatile
    private var runtimeModuleActivated = ActionConfig.DEFAULT_MODULE_ACTIVATED

    @Volatile
    private var runtimeAppearanceEnabled = ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED

    @Volatile
    private var hostSwipeModeOwner: Any? = null

    @Volatile
    private var hostSwipeModeGetter: Method? = null

    @Volatile
    private var hostSwipeModeResolved = false

    /**
     * The status receiver writes through ActionConfig's device/credential
     * precedence view. Readers in the injected process must use the same view.
     */
    fun hookStatusPreferences(context: Context): SharedPreferences =
        ActionConfig.statusPrefs(context)

    fun moduleUserEnabled(context: Context): Boolean {
        val preferences = ActionConfig.prefs(context)
        return preferences.getBoolean(
            ActionConfig.KEY_MODULE_USER_ENABLED,
            ActionConfig.DEFAULT_MODULE_USER_ENABLED
        )
    }

    @Volatile
    private var keyDisplayCustomizationEnabledCache: Boolean? = null

    @Volatile
    private var keyDisplayColorActiveCache: Boolean? = null

    private val keyDisplaySnapshotLock = Any()

    @Volatile
    private var keyLayoutCustomizationEnabledCache: Boolean? = null

    @Volatile
    private var keyTextStyleActiveCache: Boolean? = null

    @Volatile
    private var keyDisplayReplacementSnapshot: Map<String, KeyDisplayCustomizationPolicy.Replacement> = emptyMap()

    @Volatile
    private var keyDisplayColorSnapshot: Map<String, KeyDisplayKeyColorPolicy.Colors> = emptyMap()

    @Volatile
    private var keyLayoutPatchSnapshot: KeyLayoutCustomizationPolicy.PatchSet? = null

    @Volatile
    private var keyboardTouchRuntimeWorkCache: Boolean? = null

    @Volatile
    private var keyLabelDrawingRuntimeWorkCache: Boolean? = null

    @Volatile
    private var clickFeedbackRuntimeWorkCache: Boolean? = null

    fun bindRemotePreferences(preferences: SharedPreferences) {
        actionPreferences = preferences
        ActionConfig.bindRemoteHookPreferences(preferences)
        invalidateRuntimeCaches()
        val userEnabled = preferences.getBoolean(
            ActionConfig.KEY_MODULE_USER_ENABLED,
            ActionConfig.DEFAULT_MODULE_USER_ENABLED
        )
        runtimeModuleActivated = userEnabled && preferences.getBoolean(
            ActionConfig.KEY_MODULE_ACTIVATED,
            ActionConfig.DEFAULT_MODULE_ACTIVATED
        )
        runtimeAppearanceEnabled = runtimeModuleActivated && preferences.getBoolean(
            ActionConfig.KEY_UI_APPEARANCE_ENABLED,
            ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
        )
    }

    fun syncAppearanceRuntimeEnabled(snapshotAppearanceEnabled: Boolean) {
        runtimeAppearanceEnabled = runtimeModuleActivated && snapshotAppearanceEnabled
    }

    fun bindPersonalizationPreferences(preferences: SharedPreferences) {
        personalizationPreferences = preferences
    }

    fun refreshFromConfigIntent(intent: Intent, changedKeys: Set<String>? = null) {
        val bundle = intent.getBundleExtra(ActionConfig.EXTRA_CONFIG_BUNDLE) ?: return
        if (changedKeys == null) {
            invalidateRuntimeCaches()
        } else {
            invalidateRuntimeCaches(changedKeys)
        }
        if (bundle.containsKey(ActionConfig.KEY_MODULE_USER_ENABLED) ||
            bundle.containsKey(ActionConfig.KEY_MODULE_ACTIVATED)
        ) {
            val userEnabled = bundle.getBoolean(
                ActionConfig.KEY_MODULE_USER_ENABLED,
                ActionConfig.DEFAULT_MODULE_USER_ENABLED
            )
            runtimeModuleActivated = userEnabled && bundle.getBoolean(
                ActionConfig.KEY_MODULE_ACTIVATED,
                ActionConfig.DEFAULT_MODULE_ACTIVATED
            )
        }
        broadcastAppearanceOverride = if (bundle.containsKey(ActionConfig.KEY_UI_APPEARANCE_ENABLED)) {
            bundle.getBoolean(
                ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
            )
        } else {
            null
        }
        broadcastAppearanceOverride?.let {
            runtimeAppearanceEnabled = runtimeModuleActivated && it
        }
        if (changedKeys == null || changedKeys.any(::isSwipeImageKey)) {
            SwipeImageCache.stopAllAnimated()
        }
    }

    fun invalidateRuntimeCaches() {
        ImeActionKeyColorRuntime.invalidateConfiguredFillAlphaCache()
        keyDisplayCustomizationEnabledCache = null
        keyDisplayColorActiveCache = null
        keyLayoutCustomizationEnabledCache = null
        keyTextStyleActiveCache = null
        keyDisplayReplacementSnapshot = emptyMap()
        keyDisplayColorSnapshot = emptyMap()
        keyLayoutPatchSnapshot = null
        keyboardTouchRuntimeWorkCache = null
        keyLabelDrawingRuntimeWorkCache = null
        clickFeedbackRuntimeWorkCache = null
    }

    fun invalidateRuntimeCaches(changedKeys: Set<String>) {
        val runtimeKeys = changedKeys.filterNot { it == ActionConfig.KEY_CONFIG_VERSION }
        if (runtimeKeys.isEmpty()) return
        if (runtimeKeys.any { it == ActionConfig.KEY_UI_KEY_BG_ALPHA }) {
            ImeActionKeyColorRuntime.invalidateConfiguredFillAlphaCache()
        }
        if (runtimeKeys.any(::isGlobalRuntimeGateKey)) {
            invalidateRuntimeCaches()
            return
        }
        if (runtimeKeys.any(::isKeyDisplayReplacementKey)) {
            keyDisplayCustomizationEnabledCache = null
            keyDisplayReplacementSnapshot = emptyMap()
        }
        if (runtimeKeys.any(::isKeyDisplayColorKey)) {
            keyDisplayColorActiveCache = null
            keyDisplayColorSnapshot = emptyMap()
        }
        if (runtimeKeys.any(::isKeyLayoutKey)) {
            keyLayoutCustomizationEnabledCache = null
            keyLayoutPatchSnapshot = null
        }
        if (runtimeKeys.any(::isKeyTextStyleKey)) {
            keyTextStyleActiveCache = null
        }
        if (runtimeKeys.any(::isKeyboardTouchKey)) {
            keyboardTouchRuntimeWorkCache = null
        }
        if (runtimeKeys.any(::isKeyLabelDrawingKey)) {
            keyLabelDrawingRuntimeWorkCache = null
        }
        if (runtimeKeys.any(::isFeedbackKey)) {
            clickFeedbackRuntimeWorkCache = null
        }
    }

    fun panelBehaviorDiagnostic(): String = buildString {
        append("clipboardReturn=")
        append(ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED,
            ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED
        ))
        append(" clipboardPin=")
        append(ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
            ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED
        ))
        append(" emojiReturn=")
        append(ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED,
            ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED
        ))
    }

    fun isSilentBackgroundEnabled(): Boolean = ActionConfig.getBooleanForHook(
        SilentBackgroundPreference.KEY,
        SilentBackgroundPreference.DEFAULT
    )

    fun isDebugLogEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_DEBUG_LOG_ENABLED,
        ActionConfig.DEFAULT_DEBUG_LOG_ENABLED
    )

    fun isPanelBehaviorEnabled(): Boolean = isModuleActivated() &&
        ActionConfig.hasPanelBehaviorOverrideForHook()

    fun isSwipeLabelEnabled(): Boolean = isModuleActivated() &&
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_SWIPE_LABEL_ENABLED,
            ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED
        )

    fun isHapticFeedbackEnabled(): Boolean = isModuleActivated() &&
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_HAPTIC_ENABLED,
            ActionConfig.DEFAULT_HAPTIC_ENABLED
        )

    fun isSoundFeedbackEnabled(): Boolean = isModuleActivated() &&
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_SOUND_ENABLED,
            ActionConfig.DEFAULT_SOUND_ENABLED
        ) &&
        KeyFeedbackSlot.entries.any { slot ->
            ActionConfig.getBooleanForHook(slot.enabledKey(), slot.defaultEnabled) &&
                ActionConfig.getStringForHook(slot.pathKey(), "").orEmpty().isNotBlank()
        }

    fun isFeedbackEnabled(): Boolean = isHapticFeedbackEnabled() || isSoundFeedbackEnabled()

    fun hasKeyboardTouchRuntimeWork(): Boolean {
        if (!isModuleActivated()) return false
        keyboardTouchRuntimeWorkCache?.let { return it }
        val enabled = ActionConfig.hasAnyKeyboardTouchOverrideForHook()
        keyboardTouchRuntimeWorkCache = enabled
        return enabled
    }

    fun hasKeyLabelDrawingRuntimeWork(): Boolean {
        if (!isSwipeLabelEnabled()) return false
        keyLabelDrawingRuntimeWorkCache?.let { return it }
        val enabled = ActionConfig.hasAnySwipeLabelDrawingOverrideForHook()
        keyLabelDrawingRuntimeWorkCache = enabled
        return enabled
    }

    fun shouldInstallSwipeTouchHooks(): Boolean = hasKeyboardTouchRuntimeWork()

    fun shouldInstallKeyLabelHooks(): Boolean = hasKeyLabelDrawingRuntimeWork()

    fun shouldInstallClickFeedbackHook(): Boolean {
        if (!isModuleActivated()) return false
        clickFeedbackRuntimeWorkCache?.let { return it }
        val enabled = isHapticFeedbackEnabled() && ActionConfig.hasCandidateClickHapticForHook()
        clickFeedbackRuntimeWorkCache = enabled
        return enabled
    }

    fun shouldInstallVoiceUiObserver(): Boolean = hasKeyLabelDrawingRuntimeWork()

    fun isModuleUserEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MODULE_USER_ENABLED,
        ActionConfig.DEFAULT_MODULE_USER_ENABLED
    )

    fun isModuleActivated(): Boolean = runtimeModuleActivated

    /**
     * The swipe_actions value is authoritative. The copied wetype_settings value
     * is only a legacy fallback for installs that predate ui_appearance_enabled.
     */
    fun isAppearanceEnabled(): Boolean = isModuleActivated() && runtimeAppearanceEnabled

    private fun isAppearanceSectionEnabled(key: String, defaultValue: Boolean): Boolean =
        isAppearanceEnabled() &&
            ActionConfig.getBooleanForHook(key, defaultValue)

    fun isWindowAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_WINDOW_ENABLED
    )

    fun isBackgroundAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_BACKGROUND_ENABLED
    )

    fun isCandidateAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_CANDIDATE_ENABLED
    )

    fun isExpandedCandidateAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED
    )

    fun isPopupAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_POPUP_ENABLED
    )

    fun isToolbarIconAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_TOOLBAR_ICON_ENABLED
    )

    fun isBottomBarAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_BOTTOM_BAR_ENABLED
    )

    fun isKeyToolbarAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_KEY_TOOLBAR_ENABLED
    )

    fun isColorBorderAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_COLOR_BORDER_ENABLED
    )

    fun isKeyDisplayAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_KEY_DISPLAY_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_KEY_DISPLAY_ENABLED
    )

    fun isLogoFontAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_LOGO_FONT_ENABLED
    )

    fun shouldInstallWindowHooks(): Boolean = isWindowAppearanceEnabled() &&
        ActionConfig.hasWindowAppearanceOverrideForHook()

    fun shouldInstallBackgroundHooks(): Boolean = isBackgroundAppearanceEnabled() &&
        ActionConfig.hasBackgroundAppearanceOverrideForHook()

    fun shouldInstallCandidateHooks(): Boolean = isCandidateAppearanceEnabled() &&
        ActionConfig.hasCandidateAppearanceOverrideForHook()

    fun shouldInstallExpandedCandidateHooks(): Boolean = isExpandedCandidateAppearanceEnabled() &&
        ActionConfig.hasExpandedCandidateAppearanceOverrideForHook()

    fun shouldInstallPopupHooks(): Boolean = isPopupAppearanceEnabled() &&
        ActionConfig.hasPopupAppearanceOverrideForHook()

    fun shouldInstallToolbarIconHooks(): Boolean = isToolbarIconAppearanceEnabled() &&
        ActionConfig.hasToolbarIconAppearanceOverrideForHook()

    fun shouldInstallLogoFontHooks(): Boolean = isLogoFontAppearanceEnabled() &&
        ActionConfig.hasLogoFontAppearanceOverrideForHook()

    fun shouldInstallKeyColorHooks(): Boolean =
        (isKeyToolbarAppearanceEnabled() || isColorBorderAppearanceEnabled()) &&
            ActionConfig.hasKeyColorAppearanceOverrideForHook()

    fun shouldTrackImeActionKeyColors(): Boolean = shouldInstallKeyColorHooks()

    fun shouldInstallKeyCornerHooks(): Boolean =
        (isKeyToolbarAppearanceEnabled() || isColorBorderAppearanceEnabled()) &&
            ActionConfig.hasKeyCornerAppearanceOverrideForHook()

    fun shouldInstallResourceFallbackHooks(): Boolean =
        shouldInstallWindowHooks() ||
            shouldInstallBackgroundHooks() ||
            shouldInstallCandidateHooks() ||
            shouldInstallExpandedCandidateHooks() ||
            shouldInstallPopupHooks() ||
            shouldInstallToolbarIconHooks() ||
            shouldInstallLogoFontHooks() ||
            shouldInstallKeyColorHooks()

    fun shouldInstallKeyboardJsonResourceHooks(): Boolean =
        hasKeyboardJsonPatchActive() || hasConfiguredQwertyUpSymbols()

    fun shouldInstallKeyboardPreloadFastFailHooks(): Boolean =
        isKeyLayoutCustomizationActive()

    fun shouldInstallClipboardLimitHooks(): Boolean = isModuleActivated() &&
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
            ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED
        )

    fun hasAnyInstallableHookWork(): Boolean =
        isModuleActivated() &&
            (isMiuiBottomEnabled() ||
                isOppoBottomEnabled() ||
                shouldInstallSwipeTouchHooks() ||
                shouldInstallClickFeedbackHook() ||
                isPanelBehaviorEnabled() ||
                shouldInstallVoiceUiObserver() ||
                shouldInstallResourceFallbackHooks() ||
                shouldInstallKeyboardJsonResourceHooks() ||
                shouldInstallKeyboardPreloadFastFailHooks() ||
                shouldInstallExpandedCandidateHooks() ||
                shouldInstallLogoFontHooks() ||
                shouldInstallKeyColorHooks() ||
                shouldInstallKeyCornerHooks() ||
                shouldInstallPopupHooks() ||
                shouldInstallCandidateHooks() ||
                shouldInstallWindowHooks() ||
                shouldInstallBackgroundHooks() ||
                shouldInstallToolbarIconHooks() ||
                isKeyDisplayCustomizationActive() ||
                shouldInstallKeyLabelHooks() ||
                shouldInstallClipboardLimitHooks())

    fun isWindowBlurEnabled(): Boolean = isWindowAppearanceEnabled() &&
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED,
            ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
        )

    fun appearanceDiagnostic(): String {
        val actions = actionPreferences
        val personalization = personalizationPreferences
        val actionPresent = actions?.contains(ActionConfig.KEY_UI_APPEARANCE_ENABLED) == true
        val actionValue = actions?.getBoolean(
            ActionConfig.KEY_UI_APPEARANCE_ENABLED,
            ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
        )
        val hostCopyPresent = personalization?.contains(LEGACY_APPEARANCE_KEY) == true
        val hostCopyValue = personalization?.getBoolean(
            LEGACY_APPEARANCE_KEY,
            ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
        )
        return "authoritative=${isAppearanceEnabled()} source=${if (broadcastAppearanceOverride != null) "reload-broadcast" else if (actionPresent) "swipe_actions" else if (hostCopyPresent) "wetype_settings-legacy" else "default"} " +
            "swipePresent=$actionPresent swipeValue=$actionValue " +
            "hostCopyPresent=$hostCopyPresent hostCopyValue=$hostCopyValue"
    }

    fun bindHookContext(context: Context) {
        ActionConfig.bindHookContext(context)
    }

    fun isSystemBottomEnabled(): Boolean = isBottomBarAppearanceEnabled() &&
        SystemBottomBarPolicy.enabledFromStoredValues(
            hasUnifiedValue = ActionConfig.hasRawHookConfig(ActionConfig.KEY_SYSTEM_BOTTOM_BAR_ENABLED),
            unifiedValue = ActionConfig.getBooleanForHook(
                ActionConfig.KEY_SYSTEM_BOTTOM_BAR_ENABLED,
                ActionConfig.DEFAULT_SYSTEM_BOTTOM_BAR_ENABLED
            ),
            legacyMiuiValue = ActionConfig.getBooleanForHook(
                ActionConfig.KEY_MIUI_BOTTOM_ENABLED,
                ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED
            ),
            legacyUniversalValue = ActionConfig.getBooleanForHook(
                ActionConfig.KEY_OPPO_BOTTOM_ENABLED,
                ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED
            )
        )

    fun isMiuiBottomEnabled(): Boolean =
        isSystemBottomEnabled() &&
            SystemBottomBarPolicy.currentAdapter() == SystemBottomBarAdapter.MIUI

    fun isOppoBottomEnabled(): Boolean =
        isSystemBottomEnabled() &&
            SystemBottomBarPolicy.currentAdapter() == SystemBottomBarAdapter.UNIVERSAL

    fun bottomBarIconPreset(): Int = SystemBottomBarIconPolicy.sanitizePreset(
        ActionConfig.getIntForHook(
            ActionConfig.KEY_BOTTOM_BAR_ICON_PRESET,
            ActionConfig.DEFAULT_BOTTOM_BAR_ICON_PRESET
        )
    )

    fun bottomBarCustomBackIconPath(): String = ActionConfig.getStringForHook(
        ActionConfig.KEY_BOTTOM_BAR_CUSTOM_BACK_ICON_PATH,
        ActionConfig.DEFAULT_BOTTOM_BAR_CUSTOM_ICON_PATH
    )

    fun bottomBarCustomRecentIconPath(): String = ActionConfig.getStringForHook(
        ActionConfig.KEY_BOTTOM_BAR_CUSTOM_RECENT_ICON_PATH,
        ActionConfig.DEFAULT_BOTTOM_BAR_CUSTOM_ICON_PATH
    )

    fun isMiuiUnlockSupportEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MIUI_BOTTOM_UNLOCK_SUPPORT,
        ActionConfig.DEFAULT_MIUI_BOTTOM_UNLOCK_SUPPORT
    )

    fun isMiuiPreventRemoveEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MIUI_BOTTOM_PREVENT_REMOVE,
        ActionConfig.DEFAULT_MIUI_BOTTOM_PREVENT_REMOVE
    )

    fun isMiuiColorEnabled(): Boolean = isMiuiBottomEnabled()

    fun isSystemBottomColorEnabled(): Boolean = isSystemBottomEnabled()

    fun isSystemBottomAutoColorEnabled(): Boolean = isSystemBottomEnabled()

    fun systemBottomCustomColor(): Int = ActionConfig.getIntForHook(
        ActionConfig.KEY_MIUI_BOTTOM_CUSTOM_COLOR,
        ActionConfig.DEFAULT_MIUI_BOTTOM_CUSTOM_COLOR
    )

    fun systemBottomSampleBlurPercent(): Int = ActionConfig.getIntForHook(
        ActionConfig.KEY_MIUI_BOTTOM_SAMPLE_BLUR,
        ActionConfig.DEFAULT_MIUI_BOTTOM_SAMPLE_BLUR
    ).coerceIn(0, 100)

    fun systemBottomColorBlendPercent(): Int = ActionConfig.getIntForHook(
        ActionConfig.KEY_MIUI_BOTTOM_COLOR_BLEND,
        ActionConfig.DEFAULT_MIUI_BOTTOM_COLOR_BLEND
    ).coerceIn(0, 100)

    fun isMiuiDisableXiaoAiEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MIUI_BOTTOM_DISABLE_XIAOAI,
        ActionConfig.DEFAULT_MIUI_BOTTOM_DISABLE_XIAOAI
    )

    fun isMiuiLoadDexEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MIUI_BOTTOM_LOAD_DEX,
        ActionConfig.DEFAULT_MIUI_BOTTOM_LOAD_DEX
    )

    fun hostUpSymbolsEnabled(): Boolean {
        if (!hostSwipeModeResolved) resolveHostSwipeModeGetter()
        val getter = hostSwipeModeGetter ?: return false
        val owner = if (Modifier.isStatic(getter.modifiers)) null else hostSwipeModeOwner ?: return false
        // WeType SwipeUpInputMode: 0=symbols+numbers, 1=numbers, 2=off.
        return runCatching { (getter.invoke(owner) as? Number)?.toInt() != 2 }.getOrDefault(false)
    }

    private fun resolveHostSwipeModeGetter() {
        synchronized(this) {
            if (hostSwipeModeResolved) return
            hostSwipeModeResolved = true
            val classLoader = HookEnvironment.resolveClassLoader(null)
                ?: Thread.currentThread().contextClassLoader
                ?: javaClass.classLoader
            val settingsClass = runCatching {
                Class.forName("com.tencent.wetype.plugin.hld.utils.a3", false, classLoader)
            }.getOrNull() ?: return
            val getter = settingsClass.declaredMethods.firstOrNull {
                it.name == "D1" && it.parameterTypes.isEmpty() &&
                    it.returnType == Int::class.javaPrimitiveType
            }?.apply { isAccessible = true } ?: return
            val owner = if (Modifier.isStatic(getter.modifiers)) null else {
                settingsClass.declaredFields.firstOrNull {
                    Modifier.isStatic(it.modifiers) && settingsClass.isAssignableFrom(it.type)
                }?.runCatching {
                    isAccessible = true
                    get(null)
                }?.getOrNull()
            }
            if (!Modifier.isStatic(getter.modifiers) && owner == null) return
            hostSwipeModeOwner = owner
            hostSwipeModeGetter = getter
        }
    }

    /** Explicit module symbols must work even when the host's own swipe-up hints are disabled. */
    fun qwertyUpSymbol(keyId: String?): String? =
        if (isModuleActivated() && QwertyUpSymbolScopePolicy.isQwertyMainLetterKey(keyId)) {
            ActionConfig.getQwertyUpSymbolForHook(keyId)?.takeIf { it.isNotEmpty() }
        } else {
            null
        }

    fun qwertyUpSymbolInScope(
        keyId: String?,
        layoutHint: String?,
        source: String,
        role: String = QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)
    ): String? {
        if (!isModuleActivated()) {
            QwertyUpSymbolScopePolicy.logDecision(
                QwertyUpSymbolScopePolicy.decide(keyId, layoutHint, source, role),
                "module-disabled"
            )
            return null
        }
        val decision = QwertyUpSymbolScopePolicy.decide(keyId, layoutHint, source, role)
        if (!decision.allowed) {
            QwertyUpSymbolScopePolicy.logDecision(decision, "rejected")
            return null
        }
        val value = ActionConfig.getQwertyUpSymbolForHook(decision.normalizedKeyId)
        QwertyUpSymbolScopePolicy.logDecision(decision, if (value.isNullOrEmpty()) "empty" else "applied")
        return value?.takeIf { it.isNotEmpty() }
    }

    fun upText(keyId: String?): String? {
        if (!isModuleActivated()) return null
        keyId ?: return null
        if (ActionConfig.getKeyUpModeForHook(keyId) != ActionConfig.UP_MODE_TEXT) return null
        val value = ActionConfig.getKeyUpValueForHook(keyId)
        // Older editors copied the host's own QWERTY floatText into key_up_value while saving an
        // unrelated down binding. Treat that identical value as host-owned so native preview and
        // execution are restored instead of blanking/re-drawing it as a module override.
        return value.takeIf {
            it.isNotEmpty() &&
                (!ActionConfig.isQwertyLetterKeyIdForHook(keyId) ||
                    it != ActionConfig.defaultQwertyUpSymbol(keyId))
        }
    }

    /** Actual text shown by the host swipe bubble; never substitute a display-label override. */
    fun upBubbleText(keyId: String?): String? {
        if (!isModuleActivated()) return null
        keyId ?: return null
        val mode = ActionConfig.getKeyUpModeForHook(keyId)
        if (mode != ActionConfig.UP_MODE_TEXT) return null
        return upText(keyId) ?: qwertyUpSymbol(keyId)
    }

    fun upBubbleTextInScope(keyId: String?, layoutHint: String?, source: String, role: String = QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)): String? {
        if (!isModuleActivated()) return null
        keyId ?: return null
        val mode = ActionConfig.getKeyUpModeForHook(keyId)
        if (mode != ActionConfig.UP_MODE_TEXT) return null
        val decision = QwertyUpSymbolScopePolicy.decide(keyId, layoutHint, source, role)
        if (!decision.allowed) {
            QwertyUpSymbolScopePolicy.logDecision(decision, "rejected")
            return null
        }
        val scopedKeyId = decision.normalizedKeyId ?: keyId
        val value = upText(scopedKeyId) ?: ActionConfig.getQwertyUpSymbolForHook(scopedKeyId)
        QwertyUpSymbolScopePolicy.logDecision(decision, if (value.isNullOrEmpty()) "empty" else "applied")
        return value?.takeIf { it.isNotEmpty() }
    }

    fun keyDisplayReplacement(keyId: String?): KeyDisplayCustomizationPolicy.Replacement? {
        if (!isModuleActivated()) return null
        if (!isKeyDisplayCustomizationActive()) return null
        val rawKeyId = keyId?.trim()?.takeIf { it.isNotEmpty() }
        rawKeyId?.let { keyDisplayReplacementSnapshot[it]?.let { replacement -> return replacement } }
        val normalizedKeyId = ActionConfig.normalizeKeyIdForKeyDisplay(keyId) ?: return null
        return keyDisplayReplacementSnapshot[normalizedKeyId]
    }

    fun keyDisplayReplacementSnapshot(): Map<String, KeyDisplayCustomizationPolicy.Replacement> {
        if (!isModuleActivated()) return emptyMap()
        if (!isKeyDisplayCustomizationActive()) return emptyMap()
        return keyDisplayReplacementSnapshot
    }

    fun keyDisplayColors(keyId: String?): KeyDisplayKeyColorPolicy.Colors? {
        if (!isModuleActivated()) return null
        if (!isKeyDisplayColorActive()) return null
        val rawKeyId = keyId?.trim()?.takeIf { it.isNotEmpty() }
        rawKeyId?.let { keyDisplayColorSnapshot[it]?.let { colors -> return colors } }
        val normalizedKeyId = ActionConfig.normalizeKeyIdForKeyDisplay(keyId) ?: return null
        return keyDisplayColorSnapshot[normalizedKeyId]
    }

    fun keyDisplayColorSnapshot(): Map<String, KeyDisplayKeyColorPolicy.Colors> {
        if (!isModuleActivated()) return emptyMap()
        if (!isKeyDisplayColorActive()) return emptyMap()
        return keyDisplayColorSnapshot
    }

    fun isKeyDisplayCustomizationActive(): Boolean {
        if (!isModuleActivated() || !isKeyDisplayAppearanceEnabled()) return false
        keyDisplayCustomizationEnabledCache?.let { return it }
        return synchronized(keyDisplaySnapshotLock) {
            keyDisplayCustomizationEnabledCache?.let { return@synchronized it }
            if (!ActionConfig.isKeyDisplayCustomizationEnabledForHook()) {
                keyDisplayReplacementSnapshot = emptyMap()
                keyDisplayCustomizationEnabledCache = false
                return@synchronized false
            }
            val snapshot = buildKeyDisplayReplacementSnapshot()
            keyDisplayReplacementSnapshot = snapshot
            keyDisplayCustomizationEnabledCache = true
            true
        }
    }

    fun isKeyDisplayColorActive(): Boolean {
        if (!isModuleActivated() || !isKeyDisplayAppearanceEnabled()) return false
        keyDisplayColorActiveCache?.let { return it }
        return synchronized(keyDisplaySnapshotLock) {
            keyDisplayColorActiveCache?.let { return@synchronized it }
            if (!ActionConfig.isKeyDisplayColorEnabledForHook()) {
                keyDisplayColorSnapshot = emptyMap()
                keyDisplayColorActiveCache = false
                return@synchronized false
            }
            val snapshot = buildKeyDisplayColorSnapshot()
            keyDisplayColorSnapshot = snapshot
            keyDisplayColorActiveCache = true
            true
        }
    }

    fun isKeyLayoutCustomizationActive(): Boolean {
        if (!isModuleActivated() || !isKeyDisplayAppearanceEnabled()) return false
        keyLayoutCustomizationEnabledCache?.let { return it }
        val enabled = ActionConfig.isKeyLayoutCustomizationEnabledForHook()
        keyLayoutCustomizationEnabledCache = enabled
        return enabled
    }

    fun isKeyTextStyleActive(): Boolean {
        if (!isModuleActivated() || !isKeyDisplayAppearanceEnabled()) return false
        keyTextStyleActiveCache?.let { return it }
        val enabled = ActionConfig.hasKeyTextStyleOverrideForHook()
        keyTextStyleActiveCache = enabled
        return enabled
    }

    fun keyTextSizePercent(): Int =
        ActionConfig.getKeyTextSizePercentForHook()

    fun keyTextWeight(): Int =
        ActionConfig.getKeyTextWeightForHook()

    fun isKeyTextSizeOverrideActive(): Boolean =
        keyTextSizePercent() != ActionConfig.DEFAULT_UI_KEY_TEXT_SIZE_PERCENT

    fun isKeyTextWeightOverrideActive(): Boolean =
        keyTextWeight() != ActionConfig.DEFAULT_UI_KEY_TEXT_WEIGHT

    fun hasKeyCornerOverride(): Boolean =
        ActionConfig.hasKeyCornerOverrideForHook()


    fun keyLayoutPatchSnapshot(): KeyLayoutCustomizationPolicy.PatchSet? {
        if (!isModuleActivated() || !isKeyDisplayAppearanceEnabled()) return null
        keyLayoutPatchSnapshot?.let { return it }
        if (!ActionConfig.isKeyLayoutCustomizationEnabledForHook()) return null
        val patchSet = KeyLayoutCustomizationPolicy.parse(ActionConfig.getKeyLayoutJsonForHook())
        keyLayoutPatchSnapshot = patchSet
        return patchSet
    }

    fun hasKeyboardJsonPatchActive(): Boolean =
        isModuleActivated() && (
            isKeyDisplayCustomizationActive() ||
                isKeyDisplayColorActive() ||
                isKeyLayoutCustomizationActive() ||
                isKeyTextStyleActive()
            )

    fun hasConfiguredQwertyUpSymbols(): Boolean =
        isModuleActivated() && ActionConfig.hasAnyQwertyUpSymbolForHook()

    private fun buildKeyDisplayReplacementSnapshot(): Map<String, KeyDisplayCustomizationPolicy.Replacement> {
        val replacements = LinkedHashMap<String, KeyDisplayCustomizationPolicy.Replacement>()
        ActionConfig.keyDisplaySupportedKeyIdsForHook().forEach { keyId ->
            val replacement = KeyDisplayCustomizationPolicy.resolve(
                enabled = true,
                keyId = keyId,
                modeValue = ActionConfig.getKeyDisplayModeForHook(keyId),
                customText = ActionConfig.getKeyDisplayTextForHook(keyId),
                iconType = ActionConfig.getKeyDisplayIconForHook(keyId),
                customIconPath = ActionConfig.getKeyDisplayCustomIconPathForHook(keyId),
                customIconData = ActionConfig.getKeyDisplayCustomIconDataForHook(keyId),
                customIconExtension = ActionConfig.getKeyDisplayCustomIconExtForHook(keyId)
            )
            if (replacement != null) {
                replacements[replacement.keyId] = replacement
            }
        }
        return replacements
    }

    private fun buildKeyDisplayColorSnapshot(): Map<String, KeyDisplayKeyColorPolicy.Colors> {
        val colors = LinkedHashMap<String, KeyDisplayKeyColorPolicy.Colors>()
        ActionConfig.keyDisplaySupportedKeyIdsForHook().forEach { keyId ->
            val keyColors = ActionConfig.getKeyDisplayColorsForHook(keyId)
            if (keyColors?.hasAnyConfigured == true) {
                val normalized = ActionConfig.normalizeKeyIdForKeyDisplay(keyId) ?: keyId
                colors[normalized] = keyColors
            }
        }
        return colors
    }

    private fun isGlobalRuntimeGateKey(key: String): Boolean =
        key == ActionConfig.KEY_MODULE_USER_ENABLED ||
            key == ActionConfig.KEY_MODULE_ACTIVATED ||
            key == ActionConfig.KEY_UI_APPEARANCE_ENABLED ||
            key.startsWith("ui_appearance_")

    private fun isKeyDisplayReplacementKey(key: String): Boolean =
        key == ActionConfig.KEY_KEY_DISPLAY_ENABLED ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_MODE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_TEXT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_ICON_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_CUSTOM_ICON_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_CUSTOM_ICON_DATA_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_CUSTOM_ICON_EXT_PREFIX)

    private fun isKeyDisplayColorKey(key: String): Boolean =
        key == ActionConfig.KEY_KEY_DISPLAY_COLOR_ENABLED ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_BG_COLOR_LIGHT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_BG_COLOR_DARK_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_PRESSED_COLOR_LIGHT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_PRESSED_COLOR_DARK_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_TEXT_COLOR_LIGHT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_KEY_DISPLAY_TEXT_COLOR_DARK_PREFIX)

    private fun isKeyLayoutKey(key: String): Boolean =
        key == ActionConfig.KEY_KEY_LAYOUT_ENABLED ||
            key == ActionConfig.KEY_KEY_LAYOUT_JSON

    private fun isKeyTextStyleKey(key: String): Boolean =
        key == ActionConfig.KEY_UI_KEY_TEXT_SIZE_PERCENT ||
            key == ActionConfig.KEY_UI_KEY_TEXT_WEIGHT

    private fun isKeyboardTouchKey(key: String): Boolean =
        key.startsWith(ActionConfig.KEY_UP_MODE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_UP_VALUE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_DOWN_MODE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_DOWN_VALUE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_LONG_PRESS_PREFIX) ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9 ||
            key == ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE

    private fun isKeyLabelDrawingKey(key: String): Boolean =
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
            isSwipeImageKey(key)

    private fun isSwipeImageKey(key: String): Boolean =
        key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_PATH_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_TYPE_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_SIZE_PERCENT_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_OFFSET_X_PREFIX) ||
            key.startsWith(ActionConfig.KEY_SWIPE_IMAGE_OFFSET_Y_PREFIX)

    private fun isFeedbackKey(key: String): Boolean =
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

    fun punctuationOffsetContext(keyId: String?, density: Float): PunctuationOffsetPolicy.Context? {
        if (!isModuleActivated() || !isKeyDisplayAppearanceEnabled()) return null
        return PunctuationOffsetPolicy.activeContext(
            enabled = ActionConfig.isPunctOffsetEnabledForHook(),
            keyId = keyId,
            dxDp = ActionConfig.getPunctOffsetXForHook(),
            dyDp = ActionConfig.getPunctOffsetYForHook(),
            density = density
        )
    }

    /** Text shown by the host's upper hint/preview. Execution remains bound to the action id. */
    fun upDisplayText(keyId: String?, hostDefault: String = ""): String? {
        keyId ?: return null
        val hasExplicitModuleValue = ActionConfig.getKeyUpValueForHook(keyId).isNotEmpty() ||
            ActionConfig.getKeyLabelOverrideForHook(keyId, true).isNotEmpty() ||
            qwertyUpSymbol(keyId) != null
        if (!hasExplicitModuleValue && !hostUpSymbolsEnabled()) return null
        return displayLabel(keyId, up = true, hostDefault = hostDefault)
    }

    fun keyboardWindowCornerRadiusDp(): Int = ActionConfig.getIntForHook(
        ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS,
        ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS
    ).coerceIn(0, 60)

    fun shouldDrawUpLabelOverlay(keyId: String?): Boolean {
        if (!isModuleActivated()) return false
        keyId ?: return false
        if (ActionConfig.isKeyLabelHiddenForHook(keyId, true)) return false
        if (ActionConfig.getKeyLabelOverrideForHook(keyId, true).isNotEmpty()) return true
        if (isQwertyLetterKeyId(keyId) && hasConfiguredUpLabelOffset(keyId)) return true
        return ActionConfig.getKeyUpModeForHook(keyId) == ActionConfig.UP_MODE_ACTION &&
            ActionConfig.normalizeAction(ActionConfig.getKeyUpValueForHook(keyId)) != "none"
    }

    fun hasConfiguredUpLabelOffset(keyId: String?): Boolean = keyId != null &&
        (ActionConfig.getSwipeLabelOffsetForHook(true, true, keyId) != 0 ||
            ActionConfig.getSwipeLabelOffsetForHook(true, false, keyId) != 0)

    fun hasModuleCustomUpLabel(keyId: String?): Boolean {
        if (!isModuleActivated()) return false
        keyId ?: return false
        val mode = ActionConfig.getKeyUpModeForHook(keyId)
        if (mode == ActionConfig.UP_MODE_ACTION) {
            return ActionConfig.isKeyLabelHiddenForHook(keyId, true) ||
                ActionConfig.getKeyLabelOverrideForHook(keyId, true).isNotEmpty() ||
                ActionConfig.normalizeAction(ActionConfig.getKeyUpValueForHook(keyId)) != "none"
        }
        val configuredQwerty = qwertyUpSymbol(keyId)
        return upText(keyId) != null ||
            (configuredQwerty != null && configuredQwerty != ActionConfig.defaultQwertyUpSymbol(keyId))
    }

    fun hasModuleOwnedDownLabel(keyId: String?): Boolean {
        if (!isModuleActivated()) return false
        keyId ?: return false
        if (!SwipeRuntimePolicy.keyAllowsSwipeAndDisplay(keyId)) return false
        if (ActionConfig.hasSwipeImageForHook(keyId, false)) return true
        val mode = ActionConfig.getKeyDownModeForHook(keyId)
        val value = ActionConfig.getKeyDownValueForHook(keyId)
        val override = ActionConfig.getKeyLabelOverrideForHook(keyId, false)
        if (ActionConfig.isKeyLabelHiddenForHook(keyId, false)) return false
        if (override.isNotEmpty()) return true
        return if (mode == ActionConfig.UP_MODE_ACTION) {
            ActionConfig.normalizeAction(value) != "none"
        } else {
            value.isNotBlank()
        }
    }

    fun displayLabel(keyId: String?, up: Boolean, hostDefault: String = ""): String? {
        if (!isModuleActivated()) return null
        keyId ?: return null
        if (!SwipeRuntimePolicy.keyAllowsSwipeAndDisplay(keyId)) return null
        val mode = if (up) ActionConfig.getKeyUpModeForHook(keyId) else ActionConfig.getKeyDownModeForHook(keyId)
        val value = if (up) ActionConfig.getKeyUpValueForHook(keyId) else ActionConfig.getKeyDownValueForHook(keyId)
        return SwipeLabelOverridePolicy.resolve(
            mode, value, hostDefault,
            ActionConfig.getKeyLabelOverrideForHook(keyId, up),
            ActionConfig.isKeyLabelHiddenForHook(keyId, up)
        )
    }

    fun swipeImageConfig(keyId: String?, up: Boolean, density: Float): SwipeImageRenderer.Config? {
        if (!isModuleActivated()) return null
        keyId ?: return null
        if (!SwipeRuntimePolicy.keyAllowsSwipeAndDisplay(keyId)) return null
        val path = ActionConfig.getSwipeImagePathForHook(keyId, up)
        if (path.isBlank()) return null
        return SwipeImageRenderer.Config(
            path = path,
            type = ActionConfig.getSwipeImageTypeForHook(keyId, up),
            sizePercent = ActionConfig.getSwipeImageSizePercentForHook(keyId, up),
            offsetXPx = ActionConfig.getSwipeImageOffsetXForHook(keyId, up) * density,
            offsetYPx = ActionConfig.getSwipeImageOffsetYForHook(keyId, up) * density
        )
    }

    fun upLabelOffsetX(keyId: String? = null): Int = ActionConfig.getSwipeLabelOffsetForHook(
        true, true, keyId
    ).coerceIn(-40, 40)

    fun upLabelOffsetY(keyId: String? = null): Int = ActionConfig.getSwipeLabelOffsetForHook(
        true, false, keyId
    ).coerceIn(-40, 40)

    fun downLabelOffsetX(keyId: String?): Int = ActionConfig.getSwipeLabelOffsetForHook(
        false, true, keyId
    ).coerceIn(-40, 40)

    fun downLabelOffsetY(keyId: String?): Int = ActionConfig.getSwipeLabelOffsetForHook(
        false, false, keyId
    ).coerceIn(-40, 40)

    fun longPressSymbols(keyId: String?): List<String>? {
        if (!isModuleActivated()) return null
        keyId ?: return null
        val value = ActionConfig.getKeyLongPressForHook(keyId)
        if (value.isBlank()) return null
        return value.split(',', '，', '\n')
            .map(String::trim)
            .filter(String::isNotEmpty)
            .takeIf(List<String>::isNotEmpty)
    }

    fun isQwertyLetterKeyId(keyId: String?): Boolean = ActionConfig.isQwertyLetterKeyIdForHook(keyId)

    fun defaultQwertyUpSymbol(keyId: String?): String = ActionConfig.defaultQwertyUpSymbol(keyId)

    fun sanitizeQwertyUpSymbol(value: String?): String = ActionConfig.sanitizeQwertyUpSymbol(value)
}
