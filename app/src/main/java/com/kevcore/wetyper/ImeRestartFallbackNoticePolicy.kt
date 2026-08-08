package com.kevcore.wetyper

/**
 * Persistent one-time notice policy for the usable Root-missing/Shizuku-authorized reload state.
 *
 * The acknowledgement is deliberately invalidated only by permission transitions that establish a
 * different usable backend: Root becoming available, or Shizuku authorization being lost. A binder
 * outage alone does not prove authorization loss and therefore must not re-arm the informational
 * notice after the service reconnects.
 */
internal object ImeRestartFallbackNoticePolicy {
    data class Decision(
        val showFallbackNotice: Boolean,
        val acknowledged: Boolean
    )

    fun observe(
        acknowledged: Boolean,
        rootAvailable: Boolean,
        shizukuAuthorized: Boolean?
    ): Decision = when {
        rootAvailable || shizukuAuthorized == false -> Decision(
            showFallbackNotice = false,
            acknowledged = false
        )
        shizukuAuthorized == null -> Decision(
            showFallbackNotice = false,
            acknowledged = acknowledged
        )
        acknowledged -> Decision(
            showFallbackNotice = false,
            acknowledged = true
        )
        else -> Decision(
            showFallbackNotice = true,
            acknowledged = true
        )
    }
}
