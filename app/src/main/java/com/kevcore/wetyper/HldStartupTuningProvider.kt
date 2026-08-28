package com.kevcore.wetyper

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import rikka.shizuku.ShizukuProvider

/**
 * Runs before ShizukuProvider in the settings process so cold startup does not synchronously
 * probe Sui before Android can draw the platform splash.
 */
class HldStartupTuningProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        runCatching {
            ShizukuProvider.disableAutomaticSuiInitialization()
        }.onFailure { failure ->
            // Provider startup must stay non-fatal; Shizuku is optional for the settings UI.
            android.util.Log.w(
                "WeTyperStartup",
                "Unable to disable automatic Sui initialization",
                failure
            )
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0
}
