package dev.ujhhgtg.wekit.ui.content.liquid

import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow

/** Process-wide circuit breakers for the optional AGSL and sampled-backdrop pipelines. */
internal object LiquidShaderRuntime {
    private val disabled = AtomicBoolean(false)
    private val backdropDisabled = AtomicBoolean(false)
    private val backdropAvailable = MutableStateFlow(true)

    fun isAvailable(): Boolean =
        isBackdropAvailable() && !disabled.get()

    fun isBackdropAvailable(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            backdropAvailable.value && !backdropDisabled.get()

    @Composable
    fun rememberBackdropAvailability(): State<Boolean> = backdropAvailable.collectAsState()

    inline fun run(effect: String, block: () -> Unit): Boolean {
        if (!isAvailable()) return false
        return try {
            block()
            true
        } catch (throwable: Throwable) {
            disable(effect, throwable)
            false
        }
    }

    fun disable(effect: String, throwable: Throwable) {
        if (disabled.compareAndSet(false, true)) {
            try {
                Log.e(
                    "WeTyperLiquidGlass",
                    "AGSL disabled after $effect failure; sampled blur fallback remains active",
                    throwable
                )
            } catch (_: Throwable) {
                // Renderer failure handling must remain terminal even if platform logging fails.
            }
        }
    }

    fun disableBackdrop(stage: String, throwable: Throwable) {
        val firstFailure = backdropDisabled.compareAndSet(false, true)
        try {
            backdropAvailable.value = false
        } catch (_: Throwable) {
            // The atomic flag above still prevents any further sampled-backdrop work.
        }
        if (firstFailure) {
            try {
                Log.e(
                    "WeTyperLiquidGlass",
                    "Liquid backdrop disabled after $stage failure; stable solid fallback will be used",
                    throwable
                )
            } catch (_: Throwable) {
                // A circuit breaker must never rethrow while handling a renderer failure.
            }
        }
    }

    fun dispatchBackdropFailure(
        onFailure: (stage: String, throwable: Throwable) -> Unit,
        stage: String,
        throwable: Throwable,
    ) {
        try {
            onFailure(stage, throwable)
        } catch (_: Throwable) {
            disableBackdrop(stage, throwable)
        }
    }

    @JvmStatic
    fun disableBackdropFromDependency(stage: String, throwable: Throwable) {
        try {
            disableBackdrop(stage, throwable)
        } catch (_: Throwable) {
            // Dependency exception handlers must remain terminal even if fallback state fails.
        }
    }

    inline fun guardBackdropStage(
        stage: String,
        noinline onFailure: (stage: String, throwable: Throwable) -> Unit = ::disableBackdrop,
        block: () -> Unit,
    ): Boolean {
        if (!isBackdropAvailable()) return false
        return try {
            block()
            true
        } catch (throwable: Throwable) {
            dispatchBackdropFailure(onFailure, stage, throwable)
            false
        }
    }
}
