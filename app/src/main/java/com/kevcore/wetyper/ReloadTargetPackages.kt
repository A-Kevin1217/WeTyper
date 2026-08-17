package com.kevcore.wetyper

import android.content.Context
import com.xposed.wetypehook.ModuleActivationTracker

internal object ReloadTargetPackages {
    fun resolve(context: Context, includeStaticFallback: Boolean = false): List<String> {
        val appContext = context.applicationContext ?: context
        val targets = linkedSetOf<String>()
        addRuntimePackage(targets, appContext.packageName)
        runCatching {
            ModuleActivationTracker.readStatus(appContext).sourcePackage
                ?.let { addRuntimePackage(targets, it) }
        }
        runCatching {
            ActionConfig.statusPrefs(appContext)
                .getString(ActionConfig.KEY_LAST_ACTIVE_PACKAGE, null)
                ?.let { addRuntimePackage(targets, it) }
        }
        if (includeStaticFallback) {
            addRuntimePackage(targets, ActionConfig.TARGET_PACKAGE)
        }
        return targets.toList()
    }

    private fun addRuntimePackage(targets: MutableSet<String>, packageName: String?) {
        val normalized = packageName?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (normalized == ActionConfig.MODULE_PACKAGE) return
        targets.add(normalized)
    }
}
