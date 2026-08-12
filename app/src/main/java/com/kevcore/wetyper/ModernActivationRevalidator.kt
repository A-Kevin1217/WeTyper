package com.kevcore.wetyper

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.xposed.wetypehook.ModuleActivationTracker
import com.xposed.wetypehook.xposed.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Revalidates the current cloud binding when a genuinely validated network returns. */
object ModernActivationRevalidator {
    private const val MIN_CHECK_INTERVAL_MS = 10L * 60L * 1000L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var registered = false

    @Volatile
    private var checking = false

    @Volatile
    private var lastCheckElapsed = 0L

    fun bind(context: Context) {
        if (registered) return
        val appContext = context.applicationContext ?: context
        val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        synchronized(this) {
            if (registered) return
            runCatching {
                manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities
                    ) {
                        if (!networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                            !networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                        ) return
                        revalidate(appContext)
                    }
                })
                registered = true
                Log.i("Success: Register activation network revalidator")
            }.onFailure {
                Log.e("Failed: Register activation network revalidator: ${it.message}")
            }
        }
    }

    private fun revalidate(context: Context) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (checking || now - lastCheckElapsed in 0 until MIN_CHECK_INTERVAL_MS) return
        if (!ActivationService.isActivated(context)) return
        checking = true
        lastCheckElapsed = now
        scope.launch {
            try {
                when (val result = ActivationManager.verifyStoredActivation(context, force = true)) {
                    is ActivationManager.ActivationResult.Success -> {
                        ActivationService.recordServerVerification(context)
                        Log.i("Success: Activation binding revalidated after network recovery")
                    }
                    is ActivationManager.ActivationResult.Invalid,
                    is ActivationManager.ActivationResult.InvalidFormat -> {
                        revokeAndRestart(context, result.toString())
                    }
                    is ActivationManager.ActivationResult.Error -> {
                        Log.i("Deferred: Activation backend unreachable after network recovery")
                    }
                }
            } finally {
                checking = false
            }
        }
    }

    private fun revokeAndRestart(context: Context, reason: String) {
        ActivationService.clearActivation(context)
        ActivationService.syncActivationToHookConfig(context, false)
        val intent = Intent(ActionConfig.ACTION_RESTART_IME)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        restartTargetPackages(context).forEach { targetPackage ->
            runCatching { context.sendBroadcast(Intent(intent).setPackage(targetPackage)) }
        }
        Log.i("Success: Revoke old-device activation after cloud binding changed reason=$reason")
    }

    private fun restartTargetPackages(context: Context): List<String> {
        val targets = linkedSetOf<String>()
        runCatching {
            ModuleActivationTracker.readStatus(context).sourcePackage
                ?.takeIf { it.isNotBlank() }
                ?.let(targets::add)
        }
        targets += ActionConfig.TARGET_PACKAGE
        return targets.toList()
    }
}
