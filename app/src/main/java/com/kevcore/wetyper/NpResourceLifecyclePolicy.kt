package com.kevcore.wetyper

/**
 * Pure policy for NP/local-mode resources that are bridged into the hook process.
 *
 * Provider reads are only a bootstrap path. Once a font/wallpaper/logo has been copied into the
 * hook process, the module app process may die without making that resource unusable. Provider
 * failures should therefore back off enough to keep keyboard input paths free of repeated IO.
 */
internal object NpResourceLifecyclePolicy {
    const val TRANSIENT_PROVIDER_RETRY_MS: Long = 30_000L

    fun isUsableDurableCopy(exists: Boolean, length: Long): Boolean = exists && length > 0L

    fun nextProviderRetryAfterUptime(nowUptimeMs: Long, hasUsableDurableCopy: Boolean): Long =
        if (hasUsableDurableCopy) 0L else nowUptimeMs + TRANSIENT_PROVIDER_RETRY_MS

    fun shouldAttemptProvider(nowUptimeMs: Long, retryAfterUptimeMs: Long, hasUsableDurableCopy: Boolean): Boolean =
        hasUsableDurableCopy || nowUptimeMs >= retryAfterUptimeMs
}
