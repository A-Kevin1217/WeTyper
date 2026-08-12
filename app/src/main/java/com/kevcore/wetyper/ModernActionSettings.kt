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
    private var runtimeModuleActivated = false

    @Volatile
    private var runtimeAppearanceEnabled = ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED

    @Volatile
    private var hostSwipeModeOwner: Any? = null

    @Volatile
    private var hostSwipeModeGetter: Method? = null

    @Volatile
    private var hostSwipeModeResolved = false

    fun bindRemotePreferences(preferences: SharedPreferences) {
        actionPreferences = preferences
        ActionConfig.bindRemoteHookPreferences(preferences)
        val userEnabled = preferences.getBoolean(
            ActionConfig.KEY_MODULE_USER_ENABLED,
            ActionConfig.DEFAULT_MODULE_USER_ENABLED
        )
        runtimeModuleActivated = userEnabled && preferences.getBoolean(
            ActionConfig.KEY_MODULE_ACTIVATED,
            false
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

    fun refreshFromConfigIntent(intent: Intent) {
        val bundle = intent.getBundleExtra(ActionConfig.EXTRA_CONFIG_BUNDLE) ?: return
        if (bundle.containsKey(ActionConfig.KEY_MODULE_USER_ENABLED) ||
            bundle.containsKey(ActionConfig.KEY_MODULE_ACTIVATED)
        ) {
            val userEnabled = bundle.getBoolean(
                ActionConfig.KEY_MODULE_USER_ENABLED,
                ActionConfig.DEFAULT_MODULE_USER_ENABLED
            )
            runtimeModuleActivated = userEnabled && bundle.getBoolean(
                ActionConfig.KEY_MODULE_ACTIVATED,
                false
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
        SwipeImageCache.stopAllAnimated()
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

    fun isPanelBehaviorEnabled(): Boolean = isModuleActivated() &&
        (ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED,
            ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED
        ) ||
            ActionConfig.getBooleanForHook(
                ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
                ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED
            ) ||
            ActionConfig.getBooleanForHook(
                ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED,
                ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED
            ))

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
            ActionConfig.getBooleanForHook(slot.enabledKey(), false) &&
                ActionConfig.getStringForHook(slot.pathKey(), "").orEmpty().isNotBlank()
        }

    fun isFeedbackEnabled(): Boolean = isHapticFeedbackEnabled() || isSoundFeedbackEnabled()

    fun shouldInstallVoiceUiObserver(): Boolean = isModuleActivated() &&
        (isSwipeLabelEnabled() ||
            isPopupAppearanceEnabled() ||
            isLogoFontAppearanceEnabled())

    fun isModuleUserEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MODULE_USER_ENABLED,
        ActionConfig.DEFAULT_MODULE_USER_ENABLED
    )

    fun isModuleActivated(): Boolean = isModuleUserEnabled() && runtimeModuleActivated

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

    fun isLogoFontAppearanceEnabled(): Boolean = isAppearanceSectionEnabled(
        ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_LOGO_FONT_ENABLED
    )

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

    fun isMiuiBottomEnabled(): Boolean = isBottomBarAppearanceEnabled() &&
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_MIUI_BOTTOM_ENABLED,
            ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED
        )

    fun isOppoBottomEnabled(): Boolean = isBottomBarAppearanceEnabled() &&
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_OPPO_BOTTOM_ENABLED,
            ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED
        )

    fun isMiuiUnlockSupportEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MIUI_BOTTOM_UNLOCK_SUPPORT,
        ActionConfig.DEFAULT_MIUI_BOTTOM_UNLOCK_SUPPORT
    )

    fun isMiuiPreventRemoveEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MIUI_BOTTOM_PREVENT_REMOVE,
        ActionConfig.DEFAULT_MIUI_BOTTOM_PREVENT_REMOVE
    )

    fun isMiuiColorEnabled(): Boolean = ActionConfig.getBooleanForHook(
        ActionConfig.KEY_MIUI_BOTTOM_COLOR_ENABLED,
        ActionConfig.DEFAULT_MIUI_BOTTOM_COLOR_ENABLED
    )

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
