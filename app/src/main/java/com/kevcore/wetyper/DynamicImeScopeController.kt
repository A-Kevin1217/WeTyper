package com.kevcore.wetyper

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.util.Log
import android.view.inputmethod.InputMethodManager
import io.github.libxposed.service.XposedService

/** Reports only the recommended active IME hosts instead of changing API 102 scope itself. */
internal object DynamicImeScopeController {
    private const val TAG = "WeTyperScope"
    private const val SYSTEM_SCOPE = "system"
    private const val MIUI_PHRASE_SCOPE = "com.miui.phrase"

    fun recommendedScopes(context: Context, service: XposedService): List<String> {
        val current = runCatching { service.scope }
            .onFailure { Log.w(TAG, "Failed to read current dynamic scope", it) }
            .getOrDefault(emptyList())
        val missing = DynamicImeScopePolicy.missingScopes(
            currentScope = current,
            enabledImePackages = enabledImePackages(context),
            includeSystemServer = isMiuiBottomEnabled(context)
        )
        if (missing.isNotEmpty()) {
            Log.i(TAG, "Recommended dynamic scopes=${missing.joinToString()}")
        }
        return missing
    }

    private fun enabledImePackages(context: Context): Set<String> {
        val packages = LinkedHashSet<String>()
        context.getSystemService(InputMethodManager::class.java)
            ?.enabledInputMethodList
            ?.mapNotNullTo(packages) { info -> info.packageName.takeUnless(String::isBlank) }
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.let(ComponentName::unflattenFromString)
            ?.packageName
            ?.takeUnless(String::isBlank)
            ?.let(packages::add)
        return packages
    }

    private fun isMiuiBottomEnabled(context: Context): Boolean {
        val prefs = ActionConfig.prefs(context)
        val enabled = SystemBottomBarPolicy.enabledFromStoredValues(
            hasUnifiedValue = prefs.contains(ActionConfig.KEY_SYSTEM_BOTTOM_BAR_ENABLED),
            unifiedValue = prefs.getBoolean(
                ActionConfig.KEY_SYSTEM_BOTTOM_BAR_ENABLED,
                ActionConfig.DEFAULT_SYSTEM_BOTTOM_BAR_ENABLED
            ),
            legacyMiuiValue = prefs.getBoolean(
                ActionConfig.KEY_MIUI_BOTTOM_ENABLED,
                ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED
            ),
            legacyUniversalValue = prefs.getBoolean(
                ActionConfig.KEY_OPPO_BOTTOM_ENABLED,
                ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED
            )
        )
        return enabled &&
            SystemBottomBarPolicy.currentAdapter() == SystemBottomBarAdapter.MIUI
    }

    internal object DynamicImeScopePolicy {
        fun missingScopes(
            currentScope: Collection<String>,
            enabledImePackages: Collection<String>,
            includeSystemServer: Boolean
        ): List<String> {
            val existing = currentScope.filter(String::isNotBlank).toHashSet()
            val requested = LinkedHashSet<String>()
            if (includeSystemServer) requested += SYSTEM_SCOPE
            requested += MIUI_PHRASE_SCOPE
            enabledImePackages
                .asSequence()
                .filter(String::isNotBlank)
                .forEach(requested::add)
            return requested.filterNot(existing::contains)
        }
    }
}
