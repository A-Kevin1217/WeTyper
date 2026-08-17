package com.kevcore.wetyper

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Process
import android.util.Log
import com.xposed.wetypehook.ModuleActivationTracker
import java.util.Locale

/**
 * Read-only bridge used by an embedded NPatch instance on the same device.
 *
 * Security: same-UID callers, the canonical host, and runtime-observed renamed
 * WeType hosts may query this provider. Calls without host evidence are rejected.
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

        private val STATIC_TRUSTED_PACKAGES = setOf(
            ActionConfig.MODULE_PACKAGE,
            WeTypeRuntimeIdentity.CANONICAL_PACKAGE
        )
        private val WETYPE_MANIFEST_MARKERS = setOf(
            "com.tencent.wetype.plugin.hld",
            "wxhldservice",
            "wetypeservice"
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

    /** Allow canonical, same-UID and runtime/evidence-backed renamed WeType callers. */
    private fun isTrustedCaller(ctx: Context): Boolean {
        val callingUid = Binder.getCallingUid()
        if (callingUid == Process.myUid()) return true
        val pm = ctx.packageManager
        val callerPackages = pm.getPackagesForUid(callingUid) ?: return false
        val runtimeTrustedPackages = runtimeTrustedCallerPackages(ctx)
        return callerPackages.any { callerPackage ->
            callerPackage in STATIC_TRUSTED_PACKAGES ||
                callerPackage in runtimeTrustedPackages ||
                callerLooksLikeWeType(pm, callerPackage)
        }
    }

    private fun runtimeTrustedCallerPackages(ctx: Context): Set<String> {
        val trusted = linkedSetOf<String>()
        fun addPackage(packageName: String?) {
            packageName?.trim()?.takeIf(String::isNotBlank)?.let(trusted::add)
        }
        addPackage(ctx.packageName)
        addPackage(ActionConfig.MODULE_PACKAGE)
        addPackage(WeTypeRuntimeIdentity.CANONICAL_PACKAGE)
        runCatching {
            ModuleActivationTracker.readStatus(ctx).sourcePackage
        }.getOrNull()?.let(::addPackage)
        runCatching {
            ActionConfig.statusPrefs(ctx)
                .getString(ActionConfig.KEY_LAST_ACTIVE_PACKAGE, null)
        }.getOrNull()?.let(::addPackage)
        return trusted
    }

    private fun callerLooksLikeWeType(pm: PackageManager, callerPackage: String): Boolean {
        val info = packageInfoFor(pm, callerPackage) ?: return false
        return manifestComponentNames(info).any(::isWeTypeComponentName)
    }

    private fun packageInfoFor(pm: PackageManager, packageName: String): PackageInfo? =
        runCatching {
            val flags = PackageManager.GET_SERVICES or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags)
            }
        }.getOrNull()

    private fun manifestComponentNames(info: PackageInfo): List<String> =
        buildList {
            info.applicationInfo?.className?.let(::add)
            info.services?.forEach { add(it.name) }
            info.activities?.forEach { add(it.name) }
            info.receivers?.forEach { add(it.name) }
            info.providers?.forEach { add(it.name) }
        }

    private fun isWeTypeComponentName(name: String): Boolean {
        val normalized = name.lowercase(Locale.ROOT)
        return WETYPE_MANIFEST_MARKERS.any(normalized::contains)
    }

    override fun getType(uri: Uri): String =
        "vnd.android.cursor.item/vnd.com.kevcore.wetyper.activation"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
