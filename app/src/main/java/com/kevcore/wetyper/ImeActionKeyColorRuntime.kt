package com.kevcore.wetyper

import android.content.res.Configuration
import android.content.res.Resources
import android.view.inputmethod.EditorInfo
import com.xposed.wetypehook.wetype.settings.WeTypeSettings

/** Runtime color resolver for the shared enter/action key normal/pressed/shadow roles. */
object ImeActionKeyColorRuntime {
    data class Colors(val normal: Int, val pressed: Int, val shadow: Int)

    @Volatile
    private var currentEditorInfo: EditorInfo? = null

    @Volatile
    private var configuredFillAlphaCache: Int? = null

    fun update(editorInfo: EditorInfo?): Boolean {
        val old = currentEditorInfo
        if (editorInfo == null) return false
        currentEditorInfo = editorInfo.let { source ->
            EditorInfo().apply {
                imeOptions = source.imeOptions
                inputType = source.inputType
            }
        }
        return ImeActionKeyRolePolicy.shouldRefresh(old, currentEditorInfo)
    }

    fun currentRole(): ImeActionKeyRolePolicy.Role = ImeActionKeyRolePolicy.classifyEditorInfo(currentEditorInfo)

    fun currentImeOptionsForTest(): Int? = currentEditorInfo?.imeOptions

    fun resetForTest() {
        currentEditorInfo = null
        configuredFillAlphaCache = null
    }

    /** Invalidates the value read by the key drawing hot path after a config reload. */
    fun invalidateConfiguredFillAlphaCache() {
        configuredFillAlphaCache = null
    }

    fun applyConfiguredFillAlpha(color: Int): Int {
        val alpha = configuredFillAlphaCache ?: ActionConfig.getIntForHook(
            ActionConfig.KEY_UI_KEY_BG_ALPHA,
            WeTypeSettings.resolveKeyFillAlphaXposed()
        ).coerceIn(0, 255).also { configuredFillAlphaCache = it }
        return (color and 0x00FFFFFF) or (alpha shl 24)
    }

    fun colors(resources: Resources, role: ImeActionKeyRolePolicy.Role = currentRole()): Colors {
        val dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        return colors(dark, role, resources)
    }


    fun normalKeyPressedColor(dark: Boolean, resources: Resources? = null): Int = colorPref(
        if (dark) ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR else ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR,
        if (dark) ActionConfig.DEFAULT_UI_DARK_KEY_PRESSED_COLOR else ActionConfig.DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR,
        resources
    )

    fun functionKeyPressedColor(dark: Boolean, resources: Resources? = null): Int = colorPref(
        if (dark) ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR else ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR,
        if (dark) ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_PRESSED_COLOR else ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR,
        resources
    )

    fun actionKeyPressedColor(dark: Boolean, resources: Resources? = null): Int = actionKeyPressedColor(
        dark,
        ImeActionKeyRolePolicy.Role.SEND,
        resources
    )

    private fun actionKeyPressedColor(
        dark: Boolean,
        role: ImeActionKeyRolePolicy.Role,
        resources: Resources?
    ): Int = colorPref(
        configuredActionKey(dark, layer = Layer.Pressed, role = role),
        actionDefault(dark, layer = Layer.Pressed, role = role),
        resources
    )

    fun colors(dark: Boolean, role: ImeActionKeyRolePolicy.Role): Colors = colors(dark, role, null)

    private fun colors(dark: Boolean, role: ImeActionKeyRolePolicy.Role, resources: Resources?): Colors = when (role) {
        ImeActionKeyRolePolicy.Role.FUNCTION -> Colors(
            normal = functionKeyNormalColor(dark, resources),
            pressed = functionKeyPressedColor(dark, resources),
            shadow = colorPref(
                if (dark) ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
                if (dark) ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
                resources
            )
        )
        ImeActionKeyRolePolicy.Role.SEND -> Colors(
            normal = actionKeyNormalColor(dark, role, resources),
            pressed = actionKeyPressedColor(dark, role, resources),
            shadow = actionKeyShadowColor(dark, role, resources)
        )
        ImeActionKeyRolePolicy.Role.SEARCH -> Colors(
            normal = actionKeyNormalColor(dark, role, resources),
            pressed = actionKeyPressedColor(dark, role, resources),
            shadow = actionKeyShadowColor(dark, role, resources)
        )
    }

    private fun functionKeyNormalColor(dark: Boolean, resources: Resources?): Int = fillColorPref(
        if (dark) ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR else ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR,
        if (dark) ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR else ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR,
        resources
    )

    private fun actionKeyNormalColor(
        dark: Boolean,
        role: ImeActionKeyRolePolicy.Role,
        resources: Resources?
    ): Int = fillColorPref(
        configuredActionKey(dark, layer = Layer.Normal, role = role),
        actionDefault(dark, layer = Layer.Normal, role = role),
        resources
    )

    fun keyShadowColor(dark: Boolean, role: ImeActionKeyRolePolicy.Role, resources: Resources? = null): Int = when (role) {
        ImeActionKeyRolePolicy.Role.SEARCH,
        ImeActionKeyRolePolicy.Role.SEND -> actionKeyShadowColor(dark, role, resources)
        ImeActionKeyRolePolicy.Role.FUNCTION -> colorPref(
            if (dark) ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
            if (dark) ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
            resources
        )
    }

    private fun actionKeyShadowColor(
        dark: Boolean,
        role: ImeActionKeyRolePolicy.Role,
        resources: Resources?
    ): Int = colorPref(
        configuredActionKey(dark, layer = Layer.Shadow, role = role),
        actionDefault(dark, layer = Layer.Shadow, role = role),
        resources
    )

    private enum class Layer { Normal, Pressed, Shadow }

    private fun actionKey(dark: Boolean, layer: Layer): String = when (layer) {
        Layer.Normal -> if (dark) ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR else ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR
        Layer.Pressed -> if (dark) ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR else ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR
        Layer.Shadow -> if (dark) ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR
    }

    private fun searchKey(dark: Boolean, layer: Layer): String = when (layer) {
        Layer.Normal -> if (dark) ActionConfig.KEY_UI_DARK_SEARCH_KEY_COLOR else ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_COLOR
        Layer.Pressed -> if (dark) ActionConfig.KEY_UI_DARK_SEARCH_KEY_PRESSED_COLOR else ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_PRESSED_COLOR
        Layer.Shadow -> if (dark) ActionConfig.KEY_UI_DARK_SEARCH_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR
    }

    private fun configuredActionKey(
        dark: Boolean,
        layer: Layer,
        role: ImeActionKeyRolePolicy.Role
    ): String {
        val primary = when (role) {
            ImeActionKeyRolePolicy.Role.SEARCH -> searchKey(dark, layer)
            else -> actionKey(dark, layer)
        }
        if (hasConfiguredColor(primary)) return primary
        val legacy = when (role) {
            ImeActionKeyRolePolicy.Role.SEARCH -> actionKey(dark, layer)
            else -> searchKey(dark, layer)
        }
        return if (hasConfiguredColor(legacy)) legacy else primary
    }

    private fun hasConfiguredColor(key: String): Boolean =
        ActionConfig.hasDirectHookConfig(key) ||
            ActionConfig.getStringForHook(DynamicColorExpression.expressionKey(key), null)
                ?.isNotBlank() == true

    private fun actionDefault(
        dark: Boolean,
        layer: Layer,
        role: ImeActionKeyRolePolicy.Role
    ): Int = when (role) {
        ImeActionKeyRolePolicy.Role.SEARCH -> when (layer) {
            Layer.Normal -> if (dark) ActionConfig.DEFAULT_UI_DARK_SEARCH_KEY_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEARCH_KEY_COLOR
            Layer.Pressed -> if (dark) ActionConfig.DEFAULT_UI_DARK_SEARCH_KEY_PRESSED_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEARCH_KEY_PRESSED_COLOR
            Layer.Shadow -> if (dark) ActionConfig.DEFAULT_UI_DARK_SEARCH_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR
        }
        else -> when (layer) {
            Layer.Normal -> if (dark) ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR
            Layer.Pressed -> if (dark) ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR
            Layer.Shadow -> if (dark) ActionConfig.DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR
        }
    }

    private fun intPref(key: String, defaultValue: Int): Int =
        ActionConfig.getIntForHook(key, defaultValue)

    private fun colorPref(key: String, defaultValue: Int, resources: Resources?): Int {
        val fixed = intPref(key, defaultValue)
        val expression = ActionConfig.getStringForHook(DynamicColorExpression.expressionKey(key), null)
        return DynamicColorExpression.resolveResources(resources, expression, fixed)
    }

    private fun fillColorPref(key: String, defaultValue: Int, resources: Resources?): Int {
        val resolved = colorPref(key, defaultValue, resources)
        return applyConfiguredFillAlpha(resolved)
    }
}
