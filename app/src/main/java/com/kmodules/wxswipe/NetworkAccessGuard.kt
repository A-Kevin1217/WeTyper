package com.kevcore.wetyper

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log

object NetworkAccessGuard {
    const val BLOCKED_MESSAGE = "APK 联网权限已被禁用，已禁用所有功能"

    private const val TAG = "NetworkAccessGuard"
    private const val OPSTR_INTERNET_FALLBACK = "android:internet"

    fun isAppNetworkBlocked(context: Context): Boolean {
        return getBlockReason(context) != null
    }

    fun getBlockReason(context: Context): String? {
        val appContext = context.applicationContext ?: context
        val packageName = appContext.packageName
        val packageManager = appContext.packageManager

        if (packageManager.checkPermission(Manifest.permission.INTERNET, packageName) != PackageManager.PERMISSION_GRANTED) {
            return BLOCKED_MESSAGE
        }

        val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return null
        val op = AppOpsManager.permissionToOp(Manifest.permission.INTERNET) ?: OPSTR_INTERNET_FALLBACK
        val mode = try {
            appOps.checkOpNoThrow(op, appContext.applicationInfo.uid, packageName)
        } catch (throwable: Throwable) {
            Log.d(TAG, "Internet app-op is not queryable on this system", throwable)
            return null
        }

        return if (isBlockedMode(mode)) BLOCKED_MESSAGE else null
    }

    private fun isBlockedMode(mode: Int): Boolean {
        if (mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mode == AppOpsManager.MODE_FOREGROUND) {
            return false
        }
        return true
    }
}
