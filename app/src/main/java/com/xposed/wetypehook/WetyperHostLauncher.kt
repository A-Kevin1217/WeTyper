package com.xposed.wetypehook

import android.app.Activity
import android.content.ComponentName
import android.content.Intent

internal object WeTypeHostLauncher {
    private const val MODULE_PACKAGE = "com.kevcore.wetyper"
    private const val SETTINGS_ACTIVITY = "com.kevcore.wetyper.SettingsActivity"

    fun show(activity: Activity) {
        tryShow(activity)
    }

    fun tryShow(activity: Activity): Boolean {
        if (activity.isFinishing || activity.isDestroyed) {
            return false
        }
        val intent = Intent().apply {
            component = ComponentName(MODULE_PACKAGE, SETTINGS_ACTIVITY)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (activity.packageManager.resolveActivity(intent, 0) == null) {
            return false
        }
        activity.startActivity(intent)
        return true
    }
}
