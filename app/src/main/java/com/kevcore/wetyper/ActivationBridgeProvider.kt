package com.kevcore.wetyper

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.Process
import android.util.Log

/**
 * Read-only bridge used by an embedded NPatch instance on the same device.
 *
 * Security: only the WeTyper module package and the WeType host package may
 * query this provider. Calls from any other UID are rejected.
 *
 * Exposed columns:
 *  - activated          (int, 0/1)
 *  - license_key        (string)
 *  - device_id          (string)
 *  - device_id_candidates (string, newline separated)
 *  - activation_time    (long, epoch ms)
 *  - verified_time      (long, last successful server verification wall-clock ms)
 *  - verified_elapsed   (long, last successful server verification elapsed ms)
 *  - verified_boot_count (int, boot count at last successful server verification)
 */
class ActivationBridgeProvider : ContentProvider() {

    companion object {
        private const val TAG = "ActivationBridgeProvider"
        const val AUTHORITY = "com.kevcore.wetyper.activation-bridge"
        val URI: Uri = Uri.parse("content://$AUTHORITY/activation")
        private const val MATCH_ACTIVATION = 1
        private val MATCHER = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "activation", MATCH_ACTIVATION)
        }

        private val TRUSTED_PACKAGES = setOf(
            "com.kevcore.wetyper",
            "com.tencent.wetype"
        )
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val ctx = context ?: return null
        if (MATCHER.match(uri) != MATCH_ACTIVATION) return null
        if (!isTrustedCaller(ctx)) {
            Log.w(TAG, "Rejected query from untrusted UID=${Binder.getCallingUid()}")
            return null
        }
        val columns = arrayOf(
            "activated",
            "license_key",
            "device_id",
            "device_id_candidates",
            "activation_time",
            "verified_time",
            "verified_elapsed",
            "verified_boot_count"
        )
        val activated = ActivationService.isActivated(ctx)
        val licenseKey = ActivationService.getLicenseKey(ctx).orEmpty()
        val candidates = ActivationService.getStableDeviceIdCandidates(ctx)
        return MatrixCursor(columns, 1).apply {
            addRow(
                arrayOf<Any?>(
                    if (activated) 1 else 0,
                    licenseKey,
                    ActivationService.getDeviceId(ctx),
                    candidates.joinToString("\n"),
                    ActivationService.getActivationTime(ctx),
                    ActivationService.getLastVerifiedTime(ctx),
                    ActivationService.getLastVerifiedElapsed(ctx),
                    ActivationService.getLastVerifiedBootCount(ctx)
                )
            )
        }
    }

    /** Only allow callers from WeTyper or WeType package UIDs. */
    private fun isTrustedCaller(ctx: Context): Boolean {
        val callingUid = Binder.getCallingUid()
        // Same-process / same-UID calls are always trusted
        if (callingUid == Process.myUid()) return true
        val pm = ctx.packageManager
        val callerPackages = pm.getPackagesForUid(callingUid) ?: return false
        return callerPackages.any { it in TRUSTED_PACKAGES }
    }

    override fun getType(uri: Uri): String =
        "vnd.android.cursor.item/vnd.com.kevcore.wetyper.activation"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
