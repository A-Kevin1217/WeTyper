package com.kevcore.wetyper

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.xposed.wetypehook.wetype.settings.DARK_FUNCTION_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEARCH_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEARCH_KEY_PRESSED_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEARCH_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEND_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_FUNCTION_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEARCH_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEARCH_KEY_PRESSED_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEARCH_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEND_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.math.roundToInt

internal object HostRuntimeDefaultsProtocol {
    const val ACTION_REQUEST = "com.kevcore.wetyper.action.REQUEST_HOST_RUNTIME_DEFAULTS"
    const val PERMISSION = WeTypeClipboardHistoryProtocol.PERMISSION_REQUEST
    const val HOST_PACKAGE = WeTypeRuntimeIdentity.CANONICAL_PACKAGE
    const val EXTRA_VERSION = "protocol_version"
    const val EXTRA_REQUEST_ID = "request_id"
    const val EXTRA_REPLY = "reply"
    const val EXTRA_DEFAULTS = "runtime_defaults"
    const val EXTRA_ERROR = "error"
    const val VERSION = 1
    const val TIMEOUT_MS = 5_000L
}

internal sealed class HostRuntimeDefaultsResult {
    data class Success(val defaults: Bundle) : HostRuntimeDefaultsResult()
    data class Failure(val reason: String) : HostRuntimeDefaultsResult()
}

internal object HostRuntimeDefaultsClient {
    private val pending = ConcurrentHashMap<String, (HostRuntimeDefaultsResult) -> Unit>()
    private val handler = Handler(Looper.getMainLooper())

    suspend fun request(context: Context): HostRuntimeDefaultsResult = suspendCoroutine { continuation ->
        val appContext = context.applicationContext ?: context
        val requestId = UUID.randomUUID().toString()
        val completed = AtomicBoolean(false)
        val finish: (HostRuntimeDefaultsResult) -> Unit = { result ->
            if (completed.compareAndSet(false, true)) {
                pending.remove(requestId)
                continuation.resume(result)
            }
        }
        pending[requestId] = finish
        val callback = PendingIntent.getBroadcast(
            appContext,
            requestId.hashCode(),
            Intent(appContext, HostRuntimeDefaultsReceiver::class.java)
                .putExtra(HostRuntimeDefaultsProtocol.EXTRA_REQUEST_ID, requestId),
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val request = Intent(HostRuntimeDefaultsProtocol.ACTION_REQUEST)
            .putExtra(HostRuntimeDefaultsProtocol.EXTRA_VERSION, HostRuntimeDefaultsProtocol.VERSION)
            .putExtra(HostRuntimeDefaultsProtocol.EXTRA_REQUEST_ID, requestId)
            .putExtra(HostRuntimeDefaultsProtocol.EXTRA_REPLY, callback)
        runCatching {
            ReloadTargetPackages.resolve(appContext).forEach { hostPackage ->
                appContext.sendBroadcast(Intent(request).setPackage(hostPackage))
            }
        }
            .onFailure { finish(HostRuntimeDefaultsResult.Failure("无法请求当前微信输入法运行时默认参数")) }
        handler.postDelayed({
            pending[requestId]?.invoke(HostRuntimeDefaultsResult.Failure("读取当前微信输入法运行时默认参数超时"))
        }, HostRuntimeDefaultsProtocol.TIMEOUT_MS)
    }

    fun receive(intent: Intent) {
        val requestId = intent.getStringExtra(HostRuntimeDefaultsProtocol.EXTRA_REQUEST_ID) ?: return
        val finish = pending[requestId] ?: return
        intent.getStringExtra(HostRuntimeDefaultsProtocol.EXTRA_ERROR)?.takeIf { it.isNotBlank() }?.let {
            finish(HostRuntimeDefaultsResult.Failure(it))
            return
        }
        val defaults = intent.getBundleExtra(HostRuntimeDefaultsProtocol.EXTRA_DEFAULTS) ?: return
        finish(HostRuntimeDefaultsResult.Success(defaults))
    }
}

class HostRuntimeDefaultsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent != null) HostRuntimeDefaultsClient.receive(intent)
    }
}

internal object HostRuntimeDefaultsHostBridge {
    @Volatile private var installed = false

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    fun install(context: Context) {
        if (installed || !WeTypeRuntimeIdentity.isRuntimeContext(context)) return
        synchronized(this) {
            if (installed) return
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(receiverContext: Context, intent: Intent) {
                    if (intent.action != HostRuntimeDefaultsProtocol.ACTION_REQUEST ||
                        intent.getIntExtra(HostRuntimeDefaultsProtocol.EXTRA_VERSION, -1) != HostRuntimeDefaultsProtocol.VERSION
                    ) return
                    val requestId = intent.getStringExtra(HostRuntimeDefaultsProtocol.EXTRA_REQUEST_ID) ?: return
                    val reply = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(HostRuntimeDefaultsProtocol.EXTRA_REPLY, PendingIntent::class.java)
                    } else {
                        @Suppress("DEPRECATION") intent.getParcelableExtra(HostRuntimeDefaultsProtocol.EXTRA_REPLY)
                    } ?: return
                    val response = Intent().putExtra(HostRuntimeDefaultsProtocol.EXTRA_REQUEST_ID, requestId)
                    val defaults = WeTypeSettings.readHostRuntimeDefaults(receiverContext)
                    if (defaults == null) response.putExtra(HostRuntimeDefaultsProtocol.EXTRA_ERROR, "当前输入法包体未提供可读取的默认资源")
                    else response.putExtra(HostRuntimeDefaultsProtocol.EXTRA_DEFAULTS, defaults.toActionDefaultsBundle(receiverContext))
                    runCatching { reply.send(receiverContext, 0, response) }
                }
            }
            val filter = IntentFilter(HostRuntimeDefaultsProtocol.ACTION_REQUEST)
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(receiver, filter, HostRuntimeDefaultsProtocol.PERMISSION, null, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION") context.registerReceiver(receiver, filter, HostRuntimeDefaultsProtocol.PERMISSION, null)
            }
            installed = true
        }
    }

    private fun WeTypeSettings.Snapshot.toActionDefaultsBundle(context: Context): Bundle = Bundle().apply {
        putString("host_package", context.packageName)
        putString("host_version", runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty())
        putInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, lightColor)
        putInt(ActionConfig.KEY_UI_DARK_BG_COLOR, darkColor)
        putInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, lightColor2)
        putInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, lightColor3)
        putInt(ActionConfig.KEY_UI_DARK_BG_COLOR_2, darkColor2)
        putInt(ActionConfig.KEY_UI_DARK_BG_COLOR_3, darkColor3)
        putInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, backgroundColorCount)
        putInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, keyCornerRadius)
        putInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, candidateBackgroundAlpha)
        putInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT, candidateBackgroundAlphaLight)
        putInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK, candidateBackgroundAlphaDark)
        putInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, candidateBackgroundColorLight)
        putInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, candidateBackgroundColorDark)
        putInt(ActionConfig.KEY_UI_CANDIDATE_BG_CORNER, candidateBackgroundCorner.roundToInt())
        putInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, candidateBackgroundLeftMarginDp)
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT, normalCandidateBackgroundAlphaLight)
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK, normalCandidateBackgroundAlphaDark)
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT, normalCandidateBackgroundColorLight)
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK, normalCandidateBackgroundColorDark)
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_CORNER, normalCandidateBackgroundCorner.roundToInt())
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN, normalCandidateBackgroundLeftMarginDp)
        putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, candidatePinyinLeftMarginDp)
        putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING, candidatePinyinTopPaddingDp)
        putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING, candidatePinyinBottomPaddingDp)
        putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, candidateTextColorLight)
        putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, candidateTextColorDark)
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT, normalCandidateTextColorLight)
        putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK, normalCandidateTextColorDark)
        putInt(ActionConfig.KEY_UI_BRAND_COLOR, appearanceColors["theme_color"] ?: ActionConfig.DEFAULT_UI_BRAND_COLOR)
        putInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, appearanceColors[LIGHT_KEY_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
        putInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, appearanceColors[DARK_KEY_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
        putInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, appearanceColors[LIGHT_FUNCTION_KEY_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR)
        putInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, appearanceColors[DARK_FUNCTION_KEY_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR)
        val lightActionKeyColor = appearanceColors[LIGHT_SEND_KEY_COLOR_GROUP_ID] ?: appearanceColors[LIGHT_SEARCH_KEY_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR
        val darkActionKeyColor = appearanceColors[DARK_SEND_KEY_COLOR_GROUP_ID] ?: appearanceColors[DARK_SEARCH_KEY_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR
        val lightActionKeyPressedColor = appearanceColors[LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID] ?: appearanceColors[LIGHT_SEARCH_KEY_PRESSED_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR
        val darkActionKeyPressedColor = appearanceColors[DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID] ?: appearanceColors[DARK_SEARCH_KEY_PRESSED_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR
        putInt(ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_COLOR, lightActionKeyColor)
        putInt(ActionConfig.KEY_UI_DARK_SEARCH_KEY_COLOR, darkActionKeyColor)
        putInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, lightActionKeyColor)
        putInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, darkActionKeyColor)
        putInt(ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_PRESSED_COLOR, lightActionKeyPressedColor)
        putInt(ActionConfig.KEY_UI_DARK_SEARCH_KEY_PRESSED_COLOR, darkActionKeyPressedColor)
        putInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, lightActionKeyPressedColor)
        putInt(ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, darkActionKeyPressedColor)
        putInt(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, appearanceColors[LIGHT_KEY_BORDER_COLOR_GROUP_ID] ?: 0)
        putInt(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, appearanceColors[DARK_KEY_BORDER_COLOR_GROUP_ID] ?: 0)
        val lightActionKeyShadowColor = appearanceColors[LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID] ?: appearanceColors[LIGHT_SEARCH_KEY_SHADOW_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR
        val darkActionKeyShadowColor = appearanceColors[DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID] ?: appearanceColors[DARK_SEARCH_KEY_SHADOW_COLOR_GROUP_ID] ?: ActionConfig.DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR
        putInt(ActionConfig.KEY_UI_LIGHT_SEARCH_KEY_SHADOW_COLOR, lightActionKeyShadowColor)
        putInt(ActionConfig.KEY_UI_DARK_SEARCH_KEY_SHADOW_COLOR, darkActionKeyShadowColor)
        putInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR, lightActionKeyShadowColor)
        putInt(ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR, darkActionKeyShadowColor)
    }
}
