package com.kevcore.wetyper

import android.content.Context
import android.content.SharedPreferences

/** Public Kotlin boundary for code outside com.kevcore.wetyper that needs the
 * same device-protected preference resolution as ActionConfig without exposing
 * ActionConfig's broader package-private surface.
 */
object DeviceProtectedPreferences {
    @JvmStatic
    fun named(context: Context, prefsName: String): SharedPreferences =
        ActionConfig.namedPrefs(context, prefsName)
}
