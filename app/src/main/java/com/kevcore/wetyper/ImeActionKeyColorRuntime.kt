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

    fun resetForTest() { currentEditorInfo = null }

    fun applyConfiguredFillAlpha(color: Int): Int {
        val alpha = ActionConfig.getIntForHook(
            ActionConfig.KEY_UI_KEY_BG_ALPHA,
            WeTypeSettings.resolveKeyFillAlphaXposed()
        ).coerceIn(0, 255)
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

    fun sendKeyPressedColor(dark: Boolean, resources: Resources? = null): Int = colorPref(
        if (dark) ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR else ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR,
        if (dark) ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR,
        resources
    )

    fun colors(dark: Boolean, role: ImeActionKeyRolePolicy.Role): Colors = colors(dark, role, null)

    private fun colors(dark: Boolean, role: ImeActionKeyRolePolicy.Role, resources: Resources?): Colors = when (role) {
        ImeActionKeyRolePolicy.Role.SEND -> Colors(
            normal = fillColorPref(
                if (dark) ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR else ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR,
                if (dark) ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR,
                resources
            ),
            pressed = sendKeyPressedColor(dark, resources),
            shadow = colorPref(
                if (dark) ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR,
                if (dark) ActionConfig.DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR,
                resources
            )
        )
        ImeActionKeyRolePolicy.Role.FUNCTION -> Colors(
            normal = fillColorPref(
                if (dark) ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR else ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR,
                if (dark) ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR else ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR,
                resources
            ),
            pressed = functionKeyPressedColor(dark, resources),
            shadow = colorPref(
                if (dark) ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
                if (dark) ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
                resources
            )
        )
    }

    fun keyShadowColor(dark: Boolean, role: ImeActionKeyRolePolicy.Role, resources: Resources? = null): Int = when (role) {
        ImeActionKeyRolePolicy.Role.SEND -> colorPref(
            if (dark) ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR,
            if (dark) ActionConfig.DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR,
            resources
        )
        ImeActionKeyRolePolicy.Role.FUNCTION -> colorPref(
            if (dark) ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
            if (dark) ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR else ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
            resources
        )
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
