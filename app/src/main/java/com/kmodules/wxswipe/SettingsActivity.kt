package com.kevcore.wetyper

import android.content.ComponentName
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.PathMeasure
import android.graphics.Path as AndroidPath
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.OpenableColumns
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Base64
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.TextureView
import android.view.View
import kotlinx.coroutines.android.awaitFrame
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.xposed.wetypehook.ModuleActivationTracker
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton as MaterialTextButton
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.Rectangle
import com.kyant.shapes.RoundedCornerStyle
import com.kyant.shapes.RoundedRectangle
import com.kevcore.wetyper.AboutHeaderActionLayoutPolicy
import com.kevcore.wetyper.ActivationSuccessNotificationPolicy
import com.kevcore.wetyper.BottomBarMode
import com.kevcore.wetyper.BottomBarModePolicy
import com.kevcore.wetyper.FontMode
import com.kevcore.wetyper.FontModePolicy
import com.kevcore.wetyper.LogoModePolicy
import com.kevcore.wetyper.DynamicColorExpression
import com.kevcore.wetyper.HostRuntimeDefaultsClient
import com.kevcore.wetyper.HostRuntimeDefaultsResult
import com.kevcore.wetyper.LabelInkBounds
import com.kevcore.wetyper.placeDownLabelInkInsideKey
import com.kevcore.wetyper.placeUpLabelInkInsideKey
import com.kevcore.wetyper.SettingsBottomBarIndicatorPolicy
import com.kevcore.wetyper.SettingsBackgroundSamplingPolicy
import com.kevcore.wetyper.SettingsBlurPreferencePolicy
import com.kevcore.wetyper.MaterialStartupRecoveryPolicy
import com.kevcore.wetyper.SettingsCrashDiagnostics
import com.kevcore.wetyper.SettingsSurfaceMaterialPolicy
import com.kevcore.wetyper.SettingsTabletLayoutPolicy
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

private fun readSwipeLabelOffsetPref(
    prefs: SharedPreferences,
    up: Boolean,
    xAxis: Boolean,
    layout: String
): Int {
    val scopedKey = ActionConfig.swipeLabelOffsetKey(up, xAxis, layout)
    val legacyKey = if (up) {
        if (xAxis) ActionConfig.KEY_UP_SWIPE_LABEL_OFFSET_X else ActionConfig.KEY_UP_SWIPE_LABEL_OFFSET_Y
    } else {
        if (xAxis) ActionConfig.KEY_SWIPE_LABEL_OFFSET_X else ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y
    }
    val fallback = prefs.getInt(legacyKey, 0)
    return if (scopedKey != null) prefs.getInt(scopedKey, fallback) else fallback
}

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep startup entirely platform-owned: the safe-zone icon is declared by AppStartupTheme.
        // There is no Compose loading/entrance layer and no condition that artificially extends it.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val prefs = ActionConfig.prefs(this)
        PersistentDebugLogger.configure(
            this,
            prefs.getBoolean(ActionConfig.KEY_DEBUG_LOG_ENABLED, ActionConfig.DEFAULT_DEBUG_LOG_ENABLED),
            prefs.getInt(ActionConfig.KEY_DEBUG_LOG_MAX_MB, ActionConfig.DEFAULT_DEBUG_LOG_MAX_MB)
        )
        try {
            com.monet.apptracker.usage.MonetUsageProvider.MonetUsageReporter.pingOnce(applicationContext)
            configureEdgeToEdge()
            SettingsCrashDiagnostics.install(this, prefs)
            SettingsCrashDiagnostics.updateLifecycle("onCreate_before_defaults")
            ensureDefaults(prefs)
            val crashSummary = SettingsCrashDiagnostics.consumeStartupSummary(this)
            if (crashSummary.found) {
                SettingsCrashDiagnostics.recordEvent("previous_crash_report_found exception=${crashSummary.exceptionClass} circuit=${crashSummary.circuitBreaker}")
                Log.w("WeTyperSettings", "settings_previous_crash_report_found exception=${crashSummary.exceptionClass} circuit=${crashSummary.circuitBreaker}")
            }
            // Material recovery must finish before Compose can construct haze/backdrop surfaces.
            applyMaterialStartupRecovery(prefs, explicitUserAttempt = false, stage = "onCreate_preCompose")
            SettingsCrashDiagnostics.updateLifecycle("onCreate_before_setContent")
            syncSilentBackgroundTaskVisibility(SilentBackgroundPreference.read(prefs))
            ActionConfig.makePrefsReadable(this)
            ActivationService.makePrefsReadable(this)
            ActivationService.syncActivationToHookConfig(this)
            syncPersonalizationPrefs(
                this,
                prefs,
                readAppearanceEnabled(this, prefs)
            )
            ActionConfig.makePrefsReadable(this)
            broadcastCurrentConfig(prefs)
            setContent {
                SettingsCrashDiagnostics.updateLifecycle("compose_content")
                WeTyperSettingsApp(prefs)
            }
        } catch (startupFailure: Throwable) {
            Log.e("WeTyperSettings", "settings_startup_initialization_recovered", startupFailure)
            runCatching {
                setContent { WeTyperSettingsApp(prefs) }
            }.onFailure { composeFailure ->
                Log.e("WeTyperSettings", "settings_startup_recovery_compose_failed", composeFailure)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SettingsCrashDiagnostics.updateLifecycle("onResume")
        syncSilentBackgroundTaskVisibility(
            SilentBackgroundPreference.read(ActionConfig.prefs(this))
        )
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        SettingsCrashDiagnostics.recordMemoryPressure(level)
    }

    fun syncSilentBackgroundTaskVisibility(silentBackgroundEnabled: Boolean) {
        // Keep the task itself available when silent background is disabled. The old manifest-only
        // excludeFromRecents flag permanently removed the card and could not react to the switch.
        runCatching {
            val manager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            manager.appTasks.firstOrNull { it.taskInfo?.taskId == taskId }
                ?.setExcludeFromRecents(silentBackgroundEnabled)
        }
    }

    private fun configureEdgeToEdge() {
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.navigationBarDividerColor = AndroidColor.TRANSPARENT
        }

        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        var flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        if (!isDark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        }
        if (!isDark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        window.decorView.systemUiVisibility = flags
    }

    private fun broadcastCurrentConfig(prefs: SharedPreferences) {
        val requestedAt = SystemClock.elapsedRealtime()
        val requestId = "$requestedAt-${java.util.UUID.randomUUID()}"
        RemoteConfigSyncCoordinator.sync(
            this,
            prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, -1L),
            requestId
        )
        val intent = Intent(ActionConfig.ACTION_RELOAD)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ID, requestId)
            .putExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED, requestedAt)
            .putExtra(ActionConfig.EXTRA_CONFIG_REVISION, prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, -1L))
            .putExtra(ActionConfig.EXTRA_MODULE_PACKAGE_STAMP, modulePackageStamp())
        ActionConfig.putConfigExtras(intent, prefs)
        ActionConfig.putPersonalizationExtras(intent, ActionConfig.personalizationPrefs(this))
        wetypeReloadTargetPackages().forEach { targetPackage ->
            sendBroadcast(Intent(intent).setPackage(targetPackage))
        }
    }

    private fun modulePackageStamp(): String {
        return runCatching {
            val info = packageManager.getPackageInfo(packageName, 0)
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            "$versionCode:${info.lastUpdateTime}:${info.applicationInfo?.sourceDir.orEmpty()}"
        }.getOrDefault("unavailable")
    }

    private fun ensureDefaults(prefs: SharedPreferences) {
        val editor = prefs.edit()
        var changed = false
        val miuiDecision = MiuiBottomBarPolicy.initializationDecision(
            existingEnabled = if (prefs.contains(ActionConfig.KEY_MIUI_BOTTOM_ENABLED)) {
                prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED)
            } else {
                null
            },
            alreadyInitialized = prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_INITIALIZED, false),
            targetDevice = MiuiBottomBarPolicy.isTargetDevice(MiuiBottomBarPolicy.currentDeviceSignals()),
            oppoEnabled = prefs.getBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED)
        )
        var effectiveMiuiEnabled = prefs.getBoolean(
            ActionConfig.KEY_MIUI_BOTTOM_ENABLED,
            ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED
        )
        if (miuiDecision.enabledToPersist != null) {
            effectiveMiuiEnabled = miuiDecision.enabledToPersist
            editor.putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, miuiDecision.enabledToPersist)
            if (miuiDecision.disableOppo) {
                editor.putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, false)
            }
            changed = true
        }
        if (miuiDecision.markInitialized) {
            editor.putBoolean(ActionConfig.KEY_MIUI_BOTTOM_INITIALIZED, true)
            changed = true
        }
        val oppoDecision = OppoBottomBarPolicy.initializationDecision(
            existingEnabled = if (prefs.contains(ActionConfig.KEY_OPPO_BOTTOM_ENABLED)) {
                if (miuiDecision.disableOppo) false else prefs.getBoolean(
                    ActionConfig.KEY_OPPO_BOTTOM_ENABLED,
                    ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED
                )
            } else {
                null
            },
            alreadyInitialized = prefs.getBoolean(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED, false),
            targetDevice = OppoBottomBarPolicy.isOppoFamily(OppoBottomBarPolicy.currentDeviceSignals()) &&
                !effectiveMiuiEnabled,
            miuiEnabled = effectiveMiuiEnabled
        )
        if (oppoDecision.enabledToPersist != null) {
            editor.putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, oppoDecision.enabledToPersist)
            if (oppoDecision.disableMiui) {
                editor.putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, false)
            }
            changed = true
        }
        if (oppoDecision.markInitialized) {
            editor.putBoolean(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED, true)
            changed = true
        }
        ActionConfig.DEFAULT_KEYS
            .filter { !it[0].startsWith("S3_key_") }
            .forEach { key ->
                val keyId = key[0]
                val value = prefs.getString(keyId, null)
                if (value == null) {
                    editor.putString(keyId, ActionConfig.defaultAction(keyId))
                    changed = true
                } else {
                    val normalized = ActionConfig.normalizeAction(value)
                    if (normalized != value) {
                        editor.putString(keyId, normalized)
                        changed = true
                    }
                }
            }
        if (migrateActionDefaults(prefs, editor)) {
            changed = true
        }
        if (migrateS2ToS3QwertyBindings(prefs, editor)) {
            changed = true
        }
        ActionConfig.DEFAULT_KEYS
            .filter { it[0].startsWith("S3_key_") }
            .forEach { key ->
                val keyId = key[0]
                val value = prefs.getString(keyId, null)
                if (value == null) {
                    editor.putString(keyId, ActionConfig.defaultAction(keyId))
                    changed = true
                } else {
                    val normalized = ActionConfig.normalizeAction(value)
                    if (normalized != value) {
                        editor.putString(keyId, normalized)
                        changed = true
                    }
                }
            }
        if (migrateLegacyUpSymbolDefaults(prefs, editor)) {
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE)) {
            editor.putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY)) {
            editor.putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9)) {
            editor.putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_SPECIAL)) {
            editor.putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_SPECIAL, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE)) {
            editor.putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
            changed = true
        }
        val migratedSwipeThreshold = migratedLegacySwipeThreshold(prefs)
        if (!prefs.contains(ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY)) {
            editor.putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY, migratedSwipeThreshold)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9)) {
            editor.putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9, migratedSwipeThreshold)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE)) {
            editor.putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE, migratedSwipeThreshold)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_THRESHOLD_DP)) {
            editor.putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
            changed = true
        }
        listOf(
            ActionConfig.KEY_SWIPE_THRESHOLD_DP,
            ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY,
            ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9,
            ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE
        ).forEach { key ->
            if (prefs.contains(key)) {
                val stored = prefs.getInt(key, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
                val coerced = ActionConfig.coerceSwipeThresholdDp(stored)
                if (stored != coerced) {
                    editor.putInt(key, coerced)
                    changed = true
                }
            }
        }
        if (migrateSwipeLabelOffsets(prefs, editor)) {
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT)) {
            editor.putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK)) {
            editor.putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT)) {
            editor.putString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_UP_SWIPE_LABEL_COLOR_LIGHT))
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK)) {
            editor.putString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK, prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_UP_SWIPE_LABEL_COLOR_DARK))
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT)) {
            editor.putString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_COLOR_LIGHT))
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK)) {
            editor.putString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK, prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_COLOR_DARK))
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_HAPTIC_ENABLED, ActionConfig.DEFAULT_HAPTIC_ENABLED)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_DOWN_MODE)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_DOWN_MODE, ActionConfig.DEFAULT_HAPTIC_DOWN_MODE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_UP_MODE)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_UP_MODE, ActionConfig.DEFAULT_HAPTIC_UP_MODE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_UP_DURATION_MS)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_UP_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_DOWN_STRENGTH)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_DOWN_STRENGTH, ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_HAPTIC_UP_STRENGTH)) {
            editor.putInt(ActionConfig.KEY_HAPTIC_UP_STRENGTH, ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_SOUND_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_SOUND_ENABLED, ActionConfig.DEFAULT_SOUND_ENABLED)
            changed = true
        }
        KeyFeedbackSlot.values().forEach { slot ->
            if (!prefs.contains(slot.enabledKey())) {
                editor.putBoolean(slot.enabledKey(), slot == KeyFeedbackSlot.NORMAL)
                changed = true
            }
            if (!prefs.contains(slot.volumeKey())) {
                editor.putInt(slot.volumeKey(), 100)
                changed = true
            }
            if (!prefs.contains(slot.pathKey())) {
                editor.putString(slot.pathKey(), "")
                changed = true
            }
            if (!prefs.contains(slot.nameKey())) {
                editor.putString(slot.nameKey(), "")
                changed = true
            }
        }
        if (migrateLegacyHapticSlots(prefs, editor)) {
            changed = true
        }
        HapticFeedbackSlot.values().forEach { slot ->
            if (!prefs.contains(slot.enabledKey())) {
                editor.putBoolean(slot.enabledKey(), slot.defaultEnabled)
                changed = true
            }
            if (!prefs.contains(slot.presetKey())) {
                editor.putInt(slot.presetKey(), 1)
                changed = true
            }
            if (!prefs.contains(slot.durationKey())) {
                editor.putInt(slot.durationKey(), 24)
                changed = true
            }
            if (!prefs.contains(slot.strengthKey())) {
                editor.putInt(slot.strengthKey(), 120)
                changed = true
            }
            val stageModeValue = prefs.all[slot.stageModeKey()]
            if (stageModeValue is Number) {
                editor.putString(slot.stageModeKey(), HapticStageMode.fromLegacyInt(stageModeValue.toInt()).id)
                changed = true
            } else if (!prefs.contains(slot.stageModeKey())) {
                editor.putString(slot.stageModeKey(), HapticStageMode.DOUBLE.id)
                changed = true
            }
            if (!prefs.contains(slot.curveKey())) {
                editor.putString(slot.curveKey(), FeedbackCurvePolicy.DEFAULT_CURVE)
                changed = true
            }
            HapticStage.values().forEach { stage ->
                if (!prefs.contains(slot.durationKey(stage.isDown))) {
                    editor.putInt(slot.durationKey(stage.isDown), prefs.getInt(slot.durationKey(), 24))
                    changed = true
                }
                if (!prefs.contains(slot.strengthKey(stage.isDown))) {
                    editor.putInt(slot.strengthKey(stage.isDown), prefs.getInt(slot.strengthKey(), 120))
                    changed = true
                }
                if (!prefs.contains(slot.curveKey(stage.isDown))) {
                    editor.putString(
                        slot.curveKey(stage.isDown),
                        prefs.getString(slot.curveKey(), FeedbackCurvePolicy.DEFAULT_CURVE)
                            ?: FeedbackCurvePolicy.DEFAULT_CURVE
                    )
                    changed = true
                }
            }
        }
        if (!prefs.contains(ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED, ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED, ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED, ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UI_LOGO_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, ActionConfig.DEFAULT_UI_LOGO_ENABLED)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED)
            changed = true
        }
        if (prefs.contains("keep_symbol_panel")) {
            editor.remove("keep_symbol_panel")
            changed = true
        }
        if (!prefs.getBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)) {
            editor.putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)
            changed = true
        }
        if (migrateAppearanceDefaults(prefs, editor)) {
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_MODULE_USER_ENABLED)) {
            editor.putBoolean(ActionConfig.KEY_MODULE_USER_ENABLED, ActionConfig.DEFAULT_MODULE_USER_ENABLED)
            changed = true
        }
        if (changed) editor.commit()
    }

    private fun migrateLegacyHapticSlots(
        prefs: SharedPreferences,
        editor: SharedPreferences.Editor
    ): Boolean {
        var changed = false
        val suffixes = listOf(
            "enabled", "preset", "duration_ms", "strength", "curve", "stage_mode", "type", "system_style",
            "down_duration_ms", "up_duration_ms", "down_strength", "up_strength", "down_curve", "up_curve",
            "down_type", "up_type", "down_system_style", "up_system_style"
        )
        HapticFeedbackSlot.values().forEach { slot ->
            val legacyId = HapticSlotMigrationPolicy.legacySourceId(slot)
            if (legacyId == slot.id) return@forEach
            suffixes.forEach { suffix ->
                val oldKey = "haptic_slot_${legacyId}_$suffix"
                val newKey = "haptic_slot_${slot.id}_$suffix"
                if (prefs.contains(newKey) || !prefs.contains(oldKey)) return@forEach
                when (val value = prefs.all[oldKey]) {
                    is Boolean -> editor.putBoolean(newKey, value)
                    is Int -> editor.putInt(newKey, value)
                    is Long -> editor.putLong(newKey, value)
                    is Float -> editor.putFloat(newKey, value)
                    is String -> editor.putString(newKey, value)
                    is Set<*> -> editor.putStringSet(newKey, value.filterIsInstance<String>().toSet())
                    else -> return@forEach
                }
                changed = true
            }
        }
        return changed
    }

    private fun migrateActionDefaults(prefs: SharedPreferences, editor: SharedPreferences.Editor): Boolean {
        val versionKey = "swipe_action_defaults_version"
        val currentVersion = prefs.getInt(versionKey, 0)
        if (currentVersion >= 1) return false
        var changed = false

        fun updateOldDefaultAction(keyId: String, oldAction: String, newAction: String) {
            if (prefs.getString(keyId, null) == oldAction) {
                editor.putString(keyId, newAction)
                changed = true
            }
        }

        updateOldDefaultAction("S2_key_c", "copyall", ActionConfig.defaultAction("S2_key_c"))
        updateOldDefaultAction("S2_key_x", "cutall", ActionConfig.defaultAction("S2_key_x"))
        updateOldDefaultAction("S1_key_4", "copyall", ActionConfig.defaultAction("S1_key_4"))
        updateOldDefaultAction("S1_key_5", "cutall", ActionConfig.defaultAction("S1_key_5"))
        editor.putInt(versionKey, 1)
        if (changed) {
            editor.putLong(ActionConfig.KEY_CONFIG_VERSION, System.currentTimeMillis())
        }
        return true
    }

    private fun migrateS2ToS3QwertyBindings(
        prefs: SharedPreferences,
        editor: SharedPreferences.Editor
    ): Boolean {
        val versionKey = "s2_s3_qwerty_bindings_migration_version"
        if (prefs.getInt(versionKey, 0) >= 1) return false
        fun s3KeyFor(s2Key: String) = s2Key.replaceFirst("S2_key_", "S3_key_")

        fun copyStringIfAbsent(sourceKey: String, destKey: String, skipDefaultSymbol: String? = null): Boolean {
            if (prefs.contains(destKey)) return false
            val value = prefs.getString(sourceKey, null) ?: return false
            if (skipDefaultSymbol != null && value == skipDefaultSymbol) return false
            editor.putString(destKey, value)
            return true
        }

        fun copyBooleanIfAbsent(sourceKey: String, destKey: String): Boolean {
            if (prefs.contains(destKey) || !prefs.contains(sourceKey)) return false
            editor.putBoolean(destKey, prefs.getBoolean(sourceKey, false))
            return true
        }

        var copied = false
        ActionConfig.DEFAULT_KEYS
            .filter { it[0].startsWith("S2_key_") }
            .forEach { item ->
                val sourceKeyId = item[0]
                val destKeyId = s3KeyFor(sourceKeyId)
                copied = copyStringIfAbsent(sourceKeyId, destKeyId) || copied
                copied = copyStringIfAbsent(ActionConfig.keyUpModeKey(sourceKeyId), ActionConfig.keyUpModeKey(destKeyId)) || copied
                copied = copyStringIfAbsent(
                    ActionConfig.keyUpValueKey(sourceKeyId),
                    ActionConfig.keyUpValueKey(destKeyId),
                    skipDefaultSymbol = ActionConfig.defaultQwertyUpSymbol(sourceKeyId)
                ) || copied
                copied = copyStringIfAbsent(ActionConfig.keyDownModeKey(sourceKeyId), ActionConfig.keyDownModeKey(destKeyId)) || copied
                copied = copyStringIfAbsent(ActionConfig.keyDownValueKey(sourceKeyId), ActionConfig.keyDownValueKey(destKeyId)) || copied
                copied = copyStringIfAbsent(ActionConfig.keyLongPressKey(sourceKeyId), ActionConfig.keyLongPressKey(destKeyId)) || copied
                copied = copyStringIfAbsent(
                    ActionConfig.qwertyUpSymbolKey(sourceKeyId),
                    ActionConfig.qwertyUpSymbolKey(destKeyId),
                    skipDefaultSymbol = ActionConfig.defaultQwertyUpSymbol(sourceKeyId)
                ) || copied
                copied = copyStringIfAbsent(
                    ActionConfig.keyLabelOverrideKey(sourceKeyId, true),
                    ActionConfig.keyLabelOverrideKey(destKeyId, true)
                ) || copied
                copied = copyStringIfAbsent(
                    ActionConfig.keyLabelOverrideKey(sourceKeyId, false),
                    ActionConfig.keyLabelOverrideKey(destKeyId, false)
                ) || copied
                copied = copyBooleanIfAbsent(
                    ActionConfig.keyLabelHiddenKey(sourceKeyId, true),
                    ActionConfig.keyLabelHiddenKey(destKeyId, true)
                ) || copied
                copied = copyBooleanIfAbsent(
                    ActionConfig.keyLabelHiddenKey(sourceKeyId, false),
                    ActionConfig.keyLabelHiddenKey(destKeyId, false)
                ) || copied
            }
        editor.putInt(versionKey, 1)
        if (copied) editor.putLong(ActionConfig.KEY_CONFIG_VERSION, System.currentTimeMillis())
        return true
    }

    private fun migratedLegacySwipeThreshold(prefs: SharedPreferences): Int {
        val legacy = prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        val appearanceDefaultsVersion = prefs.getInt("ui_appearance_defaults_version", 0)
        return if (appearanceDefaultsVersion < 3 && legacy == 60) {
            ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP
        } else {
            legacy
        }.coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP)
    }

    private fun migrateSwipeLabelOffsets(
        prefs: SharedPreferences,
        editor: SharedPreferences.Editor
    ): Boolean {
        var changed = false
        fun migrate(up: Boolean, xAxis: Boolean, layout: String, fallbackKey: String, defaultValue: Int) {
            val scopedKey = ActionConfig.swipeLabelOffsetKey(up, xAxis, layout) ?: return
            if (prefs.contains(scopedKey)) return
            editor.putInt(scopedKey, prefs.getInt(fallbackKey, defaultValue))
            changed = true
        }
        val layouts = arrayOf(
            ActionConfig.LABEL_LAYOUT_QWERTY,
            ActionConfig.LABEL_LAYOUT_T9,
            ActionConfig.LABEL_LAYOUT_STROKE
        )
        layouts.forEach { layout ->
            migrate(true, true, layout, ActionConfig.KEY_UP_SWIPE_LABEL_OFFSET_X, ActionConfig.DEFAULT_UP_SWIPE_LABEL_OFFSET_X)
            migrate(true, false, layout, ActionConfig.KEY_UP_SWIPE_LABEL_OFFSET_Y, ActionConfig.DEFAULT_UP_SWIPE_LABEL_OFFSET_Y)
            migrate(false, true, layout, ActionConfig.KEY_SWIPE_LABEL_OFFSET_X, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_OFFSET_X)
            migrate(false, false, layout, ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_OFFSET_Y)
        }
        return changed
    }

    private fun migrateLegacyUpSymbolDefaults(
        prefs: SharedPreferences,
        editor: SharedPreferences.Editor
    ): Boolean {
        val versionKey = "up_symbol_defaults_version"
        if (prefs.getInt(versionKey, 0) >= 1) return false
        ActionConfig.DEFAULT_QWERTY_UP_SYMBOLS.forEach { item ->
            val keyId = item[0]
            val legacyDefault = item[1]
            if (prefs.getString(ActionConfig.keyUpValueKey(keyId), null) == legacyDefault) {
                editor.remove(ActionConfig.keyUpValueKey(keyId))
                editor.remove(ActionConfig.keyUpModeKey(keyId))
            }
            if (prefs.getString(ActionConfig.qwertyUpSymbolKey(keyId), null) == legacyDefault) {
                editor.remove(ActionConfig.qwertyUpSymbolKey(keyId))
            }
        }
        editor.putInt(versionKey, 1)
        editor.putLong(ActionConfig.KEY_CONFIG_VERSION, System.currentTimeMillis())
        return true
    }

    private fun migrateAppearanceDefaults(prefs: SharedPreferences, editor: SharedPreferences.Editor): Boolean {
        val versionKey = "ui_appearance_defaults_version"
        val currentVersion = prefs.getInt(versionKey, 0)
        fun migrateLegacyOpaqueExpandedRoot(): Boolean {
            val lightExpressionKey = DynamicColorExpression.expressionKey(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT)
            val darkExpressionKey = DynamicColorExpression.expressionKey(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK)
            val hasDynamicOverride = prefs.getString(lightExpressionKey, null)?.isNotBlank() == true ||
                prefs.getString(darkExpressionKey, null)?.isNotBlank() == true
            val stillLegacyDefault =
                prefs.getInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT, 0xFFDEDFE3.toInt()) == 0xFFDEDFE3.toInt() &&
                prefs.getInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK, 0xFF1F1F1F.toInt()) == 0xFF1F1F1F.toInt() &&
                prefs.getInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT, 255) == 255 &&
                prefs.getInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_DARK, 255) == 255
            if (currentVersion >= 16 || hasDynamicOverride || !stillLegacyDefault) return false
            editor
                .putInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_LIGHT)
                .putInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_DARK)
                .putInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT)
                .putInt(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_DARK)
            return true
        }
        if (currentVersion >= 15) {
            var changed = false
            if (!prefs.contains(ActionConfig.KEY_UI_APPEARANCE_ENABLED)) {
                editor.putBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, readAppearanceEnabled(this, prefs))
                changed = true
            }
            val legacyLightKeyShadowColor = prefs.getInt(
                ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR,
                ActionConfig.DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR
            )
            val legacyDarkKeyShadowColor = prefs.getInt(
                ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR,
                ActionConfig.DEFAULT_UI_DARK_KEY_SHADOW_COLOR
            )
            fun migrateShadowInt(key: String, newValue: Int) {
                if (!prefs.contains(key)) {
                    editor.putInt(key, newValue)
                    changed = true
                }
            }
            migrateShadowInt(ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR)
            migrateShadowInt(ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_SHADOW_COLOR)
            migrateShadowInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR, legacyLightKeyShadowColor)
            migrateShadowInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR, legacyDarkKeyShadowColor)
            migrateShadowInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR, legacyLightKeyShadowColor)
            migrateShadowInt(ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR, legacyDarkKeyShadowColor)
            migrateShadowInt(ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR)
            migrateShadowInt(ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_PRESSED_COLOR)
            migrateShadowInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR)
            migrateShadowInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_PRESSED_COLOR)
            migrateShadowInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR)
            migrateShadowInt(ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR)
            if (migrateLegacyOpaqueExpandedRoot()) changed = true
            editor.putInt(versionKey, 16)
            return changed || currentVersion != 16
        }
        var changed = false

        fun migrateInt(key: String, newValue: Int) {
            if (!prefs.contains(key)) {
                editor.putInt(key, newValue)
                changed = true
            }
        }

        fun migrateBoolean(key: String, newValue: Boolean) {
            if (!prefs.contains(key)) {
                editor.putBoolean(key, newValue)
                changed = true
            }
        }

        if (!prefs.contains(ActionConfig.KEY_UI_APPEARANCE_ENABLED)) {
            val legacyAppearanceEnabled =
                ActionConfig.personalizationPrefs(this).getBoolean("appearance_enabled", false) ||
                    currentVersion in 1..8 ||
                    prefs.contains(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED) ||
                    prefs.contains(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED) ||
                    prefs.contains(ActionConfig.KEY_UI_LIGHT_BG_ALPHA) ||
                    prefs.contains(ActionConfig.KEY_UI_DARK_BG_ALPHA)
            editor.putBoolean(
                ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                legacyAppearanceEnabled || ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
            )
            changed = true
        }

        fun updateOldDefaultInt(key: String, oldValue: Int, newValue: Int) {
            if (prefs.contains(key) && prefs.getInt(key, newValue) == oldValue) {
                editor.putInt(key, newValue)
                changed = true
            }
        }

        fun updateOldDefaultBoolean(key: String, oldValue: Boolean, newValue: Boolean) {
            if (prefs.contains(key) && prefs.getBoolean(key, newValue) == oldValue) {
                editor.putBoolean(key, newValue)
                changed = true
            }
        }

        migrateInt(ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.DEFAULT_UI_BRAND_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_BG_COLOR, ActionConfig.DEFAULT_UI_DARK_BG_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, ActionConfig.DEFAULT_UI_BG_COLOR_COUNT)
        migrateInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, ActionConfig.DEFAULT_UI_BG_GRADIENT_TYPE)
        migrateInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, ActionConfig.DEFAULT_UI_BG_GRADIENT_EFFECT)
        if (!prefs.contains(ActionConfig.KEY_UI_BG_GRADIENT_ANGLE)) {
            editor.putInt(
                ActionConfig.KEY_UI_BG_GRADIENT_ANGLE,
                angleForGradientDirection(prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, ActionConfig.DEFAULT_UI_BG_GRADIENT_TYPE))
            )
            changed = true
        }
        migrateInt(ActionConfig.KEY_UI_BG_GRADIENT_CENTER_X, ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_X)
        migrateInt(ActionConfig.KEY_UI_BG_GRADIENT_CENTER_Y, ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_Y)
        migrateInt(ActionConfig.KEY_UI_BG_GRADIENT_RADIUS, ActionConfig.DEFAULT_UI_BG_GRADIENT_RADIUS)
        migrateInt(ActionConfig.KEY_UI_BG_GRADIENT_BALANCE, ActionConfig.DEFAULT_UI_BG_GRADIENT_BALANCE)
        migrateInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_2)
        migrateInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_3)
        migrateInt(ActionConfig.KEY_UI_DARK_BG_COLOR_2, ActionConfig.DEFAULT_UI_DARK_BG_COLOR_2)
        migrateInt(ActionConfig.KEY_UI_DARK_BG_COLOR_3, ActionConfig.DEFAULT_UI_DARK_BG_COLOR_3)
        migrateInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_PRESSED_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_PRESSED_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_SHADOW_COLOR)
        val legacyLightKeyShadowColor = prefs.getInt(
            ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR,
            ActionConfig.DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR
        )
        val legacyDarkKeyShadowColor = prefs.getInt(
            ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR,
            ActionConfig.DEFAULT_UI_DARK_KEY_SHADOW_COLOR
        )
        migrateInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR, legacyLightKeyShadowColor)
        migrateInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR, legacyDarkKeyShadowColor)
        migrateInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR, legacyLightKeyShadowColor)
        migrateInt(ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR, legacyDarkKeyShadowColor)
        migrateInt(ActionConfig.KEY_UI_KEY_BG_ALPHA, ActionConfig.DEFAULT_UI_KEY_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
        migrateInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_COLOR_LIGHT)
        migrateInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_COLOR_DARK)
        migrateInt(ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS)
        migrateInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)
        migrateInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
        val legacyCandidateBgAlpha = prefs.getInt(
            ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA,
            ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA
        ).let { value ->
            if (currentVersion < 9 && value == 150) ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA else value
        }
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT, legacyCandidateBgAlpha)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK, legacyCandidateBgAlpha)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_DARK)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_CORNER, ActionConfig.DEFAULT_UI_CANDIDATE_BG_CORNER)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING)
        migrateInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY)
        migrateBoolean(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED, ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED, ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED, ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED, ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED, ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED)
        if (!prefs.contains(ActionConfig.KEY_UI_CUSTOM_FONT_NAME)) {
            editor.putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UI_CUSTOM_FONT_PATH)) {
            editor.putString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH)
            changed = true
        }
        migrateBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED)
        if (!prefs.contains(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME)) {
            editor.putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
            changed = true
        }
        if (!prefs.contains(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH)) {
            editor.putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH)
            changed = true
        }

        if (currentVersion < 3) {
            updateOldDefaultInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, 60, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
            updateOldDefaultInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, 28, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)
            updateOldDefaultInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, 17, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, 4, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, 14, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_BRAND_COLOR, 0xFF006A4E.toInt(), ActionConfig.DEFAULT_UI_BRAND_COLOR)
        }

        if (currentVersion < 7) {
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, 0xFFDFDFE0.toInt(), ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_COLOR, 0xFF2E2C28.toInt(), ActionConfig.DEFAULT_UI_DARK_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, 94, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, 94, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, 30, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)
            updateOldDefaultInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, 28, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, 8, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, 205, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY)
        }


        if (currentVersion < 9) {
            updateOldDefaultInt(ActionConfig.KEY_UI_BRAND_COLOR, 0x9F3D85FE.toInt(), ActionConfig.DEFAULT_UI_BRAND_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, 0xFFD4D4D4.toInt(), ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, 0xDDD4D4D4.toInt(), ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, 0xBDD4D4D4.toInt(), ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_COLOR, 0xFF000000.toInt(), ActionConfig.DEFAULT_UI_DARK_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_COLOR, 0x80000000.toInt(), ActionConfig.DEFAULT_UI_DARK_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_COLOR, 0x40000000, ActionConfig.DEFAULT_UI_DARK_BG_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, 221, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, 128, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, 0xCDFFFFFF.toInt(), ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, 0xCD474747.toInt(), ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, 0xCDFFFFFF.toInt(), ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, 0xCD474747.toInt(), ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, 0xFF23C891.toInt(), ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, 0xFF23C891.toInt(), ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_KEY_BG_ALPHA, 205, ActionConfig.DEFAULT_UI_KEY_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, 0xFF000000.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, 0xFFFFFFFF.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
            updateOldDefaultInt(ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, 0, ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, 150, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, 0x00FFFFFF, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, 0x00FFFFFF, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_DARK)
        }

        if (currentVersion < 11) {
            updateOldDefaultInt(ActionConfig.KEY_UI_BRAND_COLOR, 0xFF07C160.toInt(), ActionConfig.DEFAULT_UI_BRAND_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_BRAND_COLOR, 0xFF23C891.toInt(), ActionConfig.DEFAULT_UI_BRAND_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, 0xFF00878D.toInt(), ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, 0xFF00878D.toInt(), ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, 0xFF23C891.toInt(), ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, 0xFF23C891.toInt(), ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, 0xCD23C891.toInt(), ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, 0xCD23C891.toInt(), ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, 0xE6000000.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, 0xFF000000.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, 0xE6FFFFFF.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, 0xFFFFFFFF.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, 6, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, 16, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, 14, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, 8, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
            updateOldDefaultBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, true, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED)
        }

        if (currentVersion < 12) {
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, 255, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, 255, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, 221, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, 128, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, 94, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
            updateOldDefaultInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, 94, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
        }

        if (currentVersion < 13) {
            updateOldDefaultBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, false, ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED)
        }

        if (currentVersion < 14) {
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, 0xFFFFFFFF.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, 0xFF000000.toInt(), ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
        }

        if (currentVersion < 6 && prefs.contains(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)) {
            editor.remove(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)
            changed = true
        }

        if (migrateLegacyOpaqueExpandedRoot()) changed = true
        editor.putInt(versionKey, 16)
        return changed || currentVersion != 16
    }
}

private data class M3Palette(
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val success: Color,
    val error: Color
)

private val GearThumbShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outer = minOf(size.width, size.height) / 2f
    val inner = outer * 0.88f
    for (index in 0 until 24) {
        val angle = -PI / 2.0 + index * PI / 12.0
        val radius = if (index % 2 == 0) outer else inner
        val x = cx + cos(angle).toFloat() * radius
        val y = cy + sin(angle).toFloat() * radius
        if (index == 0) {
            moveTo(x, y)
        } else {
            lineTo(x, y)
        }
    }
    close()
}

private val LocalSettingsHazeState = compositionLocalOf<HazeState?> { null }
private val LocalSettingsBackdrop = compositionLocalOf<Backdrop?> { null }
private val LocalSettingsUiEngine = compositionLocalOf { 0 }
private val LocalSettingsBackgroundEnabled = compositionLocalOf { false }
private val LocalSettingsCardBlurPercent = compositionLocalOf { SettingsBlurPreferencePolicy.DEFAULT_CARD_BLUR_PERCENT }
private val LocalSettingsInterfaceEffect = compositionLocalOf { SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID }
private val LocalSettingsInterfaceEffectSetter = compositionLocalOf<(Int) -> Unit> { {} }
private val LocalSettingsSurfacePlan = compositionLocalOf {
    SettingsSurfaceMaterialPolicy.plan(
        SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID,
        SettingsSurfaceMaterialPolicy.Capabilities(
            backdropAvailable = false,
            renderEffectAvailable = false,
            runtimeShaderAvailable = false,
            highQualityAllowed = false
        )
    )
}
private val LocalSettingsEffectiveSurfaceRenderer = compositionLocalOf { SettingsSurfaceMaterialPolicy.Renderer.FollowSolid }
private val LocalSettingsCardDynamicGlowPhase = compositionLocalOf { 0.5f }
private val LocalSettingsSurfaceDepth = compositionLocalOf { 0 }
private val LocalSettingsDynamicGlowActive = compositionLocalOf { false }
private val LocalSettingsCardGlassEnabled = compositionLocalOf { true }
private val LocalSettingsCardSolidOpacity = compositionLocalOf { 255 }
private val LocalSettingsRenderQuality = compositionLocalOf { 1 }
private val LocalSettingsMotionSpeed = compositionLocalOf { 1 }
private val LocalSettingsPageKey = compositionLocalOf { 0 }
private val LocalSettingsPageMotionLayer = compositionLocalOf { 0 }

private const val KEY_SETTINGS_CARD_BLUR_AMOUNT = "settings_card_blur_amount"
private const val KEY_SETTINGS_CARD_BLUR_MIGRATED = "settings_card_blur_amount_migrated_v276"

private fun readAndMigrateSettingsCardBlurPercent(prefs: SharedPreferences): Int {
    if (prefs.contains(KEY_SETTINGS_CARD_BLUR_AMOUNT)) {
        return SettingsBlurPreferencePolicy.sanitizePercent(
            prefs.getInt(KEY_SETTINGS_CARD_BLUR_AMOUNT, SettingsBlurPreferencePolicy.DEFAULT_CARD_BLUR_PERCENT)
        )
    }
    val migrated = if (prefs.contains("settings_background_blur_preset")) {
        SettingsBlurPreferencePolicy.cardPercentFromLegacyPreset(
            prefs.getInt("settings_background_blur_preset", 1)
        )
    } else {
        SettingsBlurPreferencePolicy.DEFAULT_CARD_BLUR_PERCENT
    }
    // Only seed the new independent card domain once. The old preset remains readable by older
    // builds but never aliases the wallpaper blur amount.
    prefs.edit()
        .putInt(KEY_SETTINGS_CARD_BLUR_AMOUNT, migrated)
        .putBoolean(KEY_SETTINGS_CARD_BLUR_MIGRATED, true)
        .apply()
    return migrated
}

private const val KEY_SETTINGS_RENDER_QUALITY = "settings_render_quality"
private const val KEY_SETTINGS_MOTION_SPEED = "settings_motion_speed"
private const val MODULE_RELOAD_RESULT_TIMEOUT_MS = 15_000L
private const val KEY_SETTINGS_CARD_SOLID_OPACITY = "settings_card_solid_opacity"
private const val KEY_SETTINGS_BOTTOM_BAR_EFFECT = "settings_bottom_bar_effect"
private const val KEY_SETTINGS_THEME_MODE = "settings_theme_mode"
private const val SETTINGS_THEME_MODE_SYSTEM = 0
private const val SETTINGS_THEME_MODE_LIGHT = 1
private const val SETTINGS_THEME_MODE_DARK = 2
private const val KEY_SETTINGS_INTERFACE_EFFECT_MIGRATED = "settings_interface_effect_migrated_v267"
private const val KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT = "settings_background_blur_amount"
private const val KEY_SETTINGS_BACKGROUND_BRIGHTNESS = "settings_background_brightness"
private const val KEY_SETTINGS_BACKGROUND_SCALE_MODE = "settings_background_scale_mode"
private const val KEY_SETTINGS_BACKGROUND_CARD_EXPANDED = "settings_background_card_expanded_v265"
private const val KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED = "settings_interface_effect_strength_expanded_v268"
private const val KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED = "settings_experimental_features_expanded_v266"
private const val KEY_SETTINGS_SOUND_FEEDBACK_EXPANDED = "settings_sound_feedback_expanded_v270"
private const val KEY_SETTINGS_HAPTIC_FEEDBACK_EXPANDED = "settings_haptic_feedback_expanded_v270"
private const val KEY_SETTINGS_WINDOW_APPEARANCE_EXPANDED = "settings_window_appearance_expanded_v270"
private const val KEY_SETTINGS_BACKGROUND_APPEARANCE_EXPANDED = "settings_background_appearance_expanded_v270"
private const val KEY_SETTINGS_CANDIDATE_APPEARANCE_EXPANDED = "settings_candidate_appearance_expanded_v270"
private const val KEY_SETTINGS_EXPANDED_CANDIDATE_APPEARANCE_EXPANDED = "settings_expanded_candidate_appearance_expanded_v289"
private const val KEY_SETTINGS_POPUP_APPEARANCE_EXPANDED = "settings_popup_appearance_expanded_v289"
private const val KEY_SETTINGS_TOOLBAR_ICON_APPEARANCE_EXPANDED = "settings_toolbar_icon_appearance_expanded_v289"
private const val KEY_SETTINGS_BOTTOM_BAR_APPEARANCE_EXPANDED = "settings_bottom_bar_appearance_expanded_v270"
private const val KEY_SETTINGS_KEY_TOOLBAR_APPEARANCE_EXPANDED = "settings_key_toolbar_appearance_expanded_v270"
private const val KEY_SETTINGS_COLOR_APPEARANCE_EXPANDED = "settings_color_appearance_expanded_v270"
private const val KEY_SETTINGS_LOGO_FONT_APPEARANCE_EXPANDED = "settings_logo_font_appearance_expanded_v270"
private val APPEARANCE_SECTION_GATE_KEYS = listOf(
    ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED,
    ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED
)
private val SETTINGS_EXPANDABLE_DEFAULT_OPEN_KEYS = listOf(
    KEY_SETTINGS_BACKGROUND_CARD_EXPANDED,
    KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED,
    KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED,
    KEY_SETTINGS_SOUND_FEEDBACK_EXPANDED,
    KEY_SETTINGS_HAPTIC_FEEDBACK_EXPANDED,
    KEY_SETTINGS_WINDOW_APPEARANCE_EXPANDED,
    KEY_SETTINGS_BACKGROUND_APPEARANCE_EXPANDED,
    KEY_SETTINGS_CANDIDATE_APPEARANCE_EXPANDED,
    KEY_SETTINGS_EXPANDED_CANDIDATE_APPEARANCE_EXPANDED,
    KEY_SETTINGS_POPUP_APPEARANCE_EXPANDED,
    KEY_SETTINGS_TOOLBAR_ICON_APPEARANCE_EXPANDED,
    KEY_SETTINGS_BOTTOM_BAR_APPEARANCE_EXPANDED,
    KEY_SETTINGS_KEY_TOOLBAR_APPEARANCE_EXPANDED,
    KEY_SETTINGS_COLOR_APPEARANCE_EXPANDED,
    KEY_SETTINGS_LOGO_FONT_APPEARANCE_EXPANDED
)
private fun SharedPreferences.settingsExpandedOrDefault(key: String): Boolean = if (contains(key)) getBoolean(key, true) else true
private object SettingsSceneShapeTokens {
    val Page: Shape = Rectangle
    val Capsule: Shape = Capsule(RoundedCornerStyle.Continuous)
    val Circle: Shape = Capsule(RoundedCornerStyle.Continuous)

    fun card(engine: Int, soft: Boolean = false, emphasized: Boolean = false): Shape {
        val token = SettingsThemeRendererPolicy.tokensFor(engine)
        val radius = when {
            emphasized -> token.emphasisCardCornerDp
            soft -> token.softCardCornerDp
            else -> token.cardCornerDp
        }
        return RoundedRectangle(radius.dp, RoundedCornerStyle.Continuous)
    }

    fun secondaryOverlay(engine: Int): Shape {
        val radius = SettingsThemeRendererPolicy.tokensFor(engine).secondaryOverlayCornerDp
        return RoundedRectangle(radius.dp, RoundedCornerStyle.Continuous)
    }

    fun control(engine: Int, small: Boolean = false): Shape {
        val token = SettingsThemeRendererPolicy.tokensFor(engine)
        val radius = if (small) token.smallControlCornerDp else token.controlCornerDp
        return RoundedRectangle(radius.dp, RoundedCornerStyle.Continuous)
    }
}

private const val SETTINGS_INTERFACE_EFFECT_FOLLOW_SOLID = SettingsSurfaceMaterialPolicy.EFFECT_FOLLOW_SOLID
private const val SETTINGS_INTERFACE_EFFECT_FROSTED_GLASS = SettingsSurfaceMaterialPolicy.EFFECT_FROSTED_GLASS
private const val SETTINGS_BOTTOM_BAR_FOLLOW_TONAL = SETTINGS_INTERFACE_EFFECT_FOLLOW_SOLID
private const val SETTINGS_BOTTOM_BAR_FROSTED_GLASS = SETTINGS_INTERFACE_EFFECT_FROSTED_GLASS

private val SETTINGS_RENDER_QUALITY_SUMMARIES = listOf("效率 · 降低模糊与折射", "均衡 · 保持默认视觉", "精致 · 提升玻璃与光效")
private val SETTINGS_MOTION_SPEED_SUMMARIES = listOf("快速 · 缩短过渡", "均衡 · 默认节奏", "优雅 · 延长动效")
private const val SETTINGS_BACKGROUND_SCALE_STRETCH = 0
private const val SETTINGS_BACKGROUND_SCALE_CROP = 1
private const val SETTINGS_BACKGROUND_SCALE_ORIGINAL = 2
private const val SETTINGS_BACKGROUND_SCALE_AUTO = 3
private const val DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE = SETTINGS_BACKGROUND_SCALE_ORIGINAL
private val SETTINGS_BACKGROUND_SCALE_LABELS = listOf("拉伸", "裁剪", "原始", "自动")
private val SETTINGS_BACKGROUND_SCALE_SUMMARIES = listOf(
    "铺满容器，可能改变比例",
    "铺满容器，保持比例并裁掉边缘",
    "按资源原始尺寸居中显示",
    "等比例完整显示"
)

private fun sanitizeSettingsBackgroundScaleMode(mode: Int): Int = when (mode) {
    SETTINGS_BACKGROUND_SCALE_STRETCH,
    SETTINGS_BACKGROUND_SCALE_CROP,
    SETTINGS_BACKGROUND_SCALE_ORIGINAL,
    SETTINGS_BACKGROUND_SCALE_AUTO -> mode
    else -> DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE
}

private fun settingsWallpaperContentScale(mode: Int): ContentScale = when (sanitizeSettingsBackgroundScaleMode(mode)) {
    SETTINGS_BACKGROUND_SCALE_STRETCH -> ContentScale.FillBounds
    SETTINGS_BACKGROUND_SCALE_CROP -> ContentScale.Crop
    SETTINGS_BACKGROUND_SCALE_ORIGINAL -> ContentScale.None
    else -> ContentScale.Fit
}

private fun settingsRenderQualityScale(quality: Int): Float = when (quality.coerceIn(0, 2)) {
    0 -> 0.55f
    1 -> 1.0f
    else -> 1.24f
}

private fun settingsMotionScale(speed: Int): Float = when (speed.coerceIn(0, 2)) {
    0 -> 0.68f
    1 -> 1.0f
    else -> 1.20f
}

private fun settingsMotionDuration(baseMs: Int, speed: Int): Int =
    (baseMs * settingsMotionScale(speed)).roundToInt().coerceAtLeast(18)

private fun settingsMotionSpringStiffness(base: Float, speed: Int): Float =
    (base / settingsMotionScale(speed)).coerceAtLeast(50f)

private fun materialStartupSnapshot(prefs: SharedPreferences, explicitUserAttempt: Boolean): MaterialStartupRecoveryPolicy.Snapshot {
    val hasCanonical = prefs.contains(KEY_SETTINGS_BOTTOM_BAR_EFFECT)
    val hasLegacyCardGlass = prefs.contains("settings_card_glass_enabled")
    return MaterialStartupRecoveryPolicy.Snapshot(
        hasAttemptMarker = prefs.getBoolean(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_MARKER, false),
        requestedEffect = if (hasCanonical) prefs.getInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, SETTINGS_INTERFACE_EFFECT_FOLLOW_SOLID) else null,
        legacyCardGlassEnabled = if (hasLegacyCardGlass) prefs.getBoolean("settings_card_glass_enabled", false) else null,
        migrated = prefs.getBoolean(KEY_SETTINGS_INTERFACE_EFFECT_MIGRATED, false),
        lastKnownGoodEffect = if (prefs.contains(MaterialStartupRecoveryPolicy.KEY_LAST_KNOWN_GOOD_EFFECT)) {
            prefs.getInt(MaterialStartupRecoveryPolicy.KEY_LAST_KNOWN_GOOD_EFFECT, SETTINGS_INTERFACE_EFFECT_FOLLOW_SOLID)
        } else {
            null
        },
        lastKnownGoodCardGlassEnabled = if (prefs.contains(MaterialStartupRecoveryPolicy.KEY_LAST_KNOWN_GOOD_CARD_GLASS_ENABLED)) {
            prefs.getBoolean(MaterialStartupRecoveryPolicy.KEY_LAST_KNOWN_GOOD_CARD_GLASS_ENABLED, false)
        } else {
            null
        },
        recoveredRequestedEffect = if (prefs.contains(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REQUESTED_EFFECT)) {
            prefs.getInt(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REQUESTED_EFFECT, SETTINGS_INTERFACE_EFFECT_FOLLOW_SOLID)
        } else {
            null
        },
        explicitUserAttempt = explicitUserAttempt
    )
}

private fun applyMaterialStartupRecovery(
    prefs: SharedPreferences,
    explicitUserAttempt: Boolean,
    stage: String = "policy",
    logger: (String) -> Unit = { event -> Log.i("WeTyperSettings", event) }
): Int {
    val decision = MaterialStartupRecoveryPolicy.decide(materialStartupSnapshot(prefs, explicitUserAttempt))
    prefs.edit().apply {
        putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, decision.effectiveEffect)
        putBoolean("settings_card_glass_enabled", decision.cardGlassEnabled)
        putBoolean(KEY_SETTINGS_INTERFACE_EFFECT_MIGRATED, true)
        if (decision.shouldSetAttemptMarker) {
            putBoolean(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_MARKER, true)
            putInt(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_REQUESTED_EFFECT, decision.attemptRequestedEffect)
            putString(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_REASON, decision.attemptReason)
            putString(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_STAGE, stage)
        } else {
            remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_MARKER)
            remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_REQUESTED_EFFECT)
            remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_REASON)
            remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_STAGE)
        }
        if (decision.shouldRecover && decision.recoveredRequestedEffect != null) {
            putInt(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REQUESTED_EFFECT, decision.recoveredRequestedEffect)
            putString(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REASON, decision.attemptReason)
        }
    }.apply()
    SettingsCrashDiagnostics.recordEvent("${decision.logEvent} stage=$stage recovered=${decision.shouldRecover}")
    if (decision.shouldRecover) {
        SettingsCrashDiagnostics.recordMaterialRetry(stage)
    }
    logger(decision.logEvent)
    return decision.effectiveEffect
}

private fun migrateAndPersistSettingsMaterialSettings(prefs: SharedPreferences): Int =
    applyMaterialStartupRecovery(prefs, explicitUserAttempt = false, stage = "startup_migration")

private fun markSettingsMaterialStartupSuccess(prefs: SharedPreferences, effect: Int) {
    val update = MaterialStartupRecoveryPolicy.success(effect)
    prefs.edit()
        .remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_MARKER)
        .remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_REQUESTED_EFFECT)
        .remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_REASON)
        .remove(MaterialStartupRecoveryPolicy.KEY_ATTEMPT_STAGE)
        .putInt(MaterialStartupRecoveryPolicy.KEY_LAST_KNOWN_GOOD_EFFECT, update.lastKnownGoodEffect)
        .putBoolean(MaterialStartupRecoveryPolicy.KEY_LAST_KNOWN_GOOD_CARD_GLASS_ENABLED, update.lastKnownGoodCardGlassEnabled)
        .remove(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REQUESTED_EFFECT)
        .remove(MaterialStartupRecoveryPolicy.KEY_RECOVERED_REASON)
        .apply()
    SettingsCrashDiagnostics.recordEvent("settings_material_startup_success effect=${update.lastKnownGoodEffect}")
    Log.i("WeTyperSettings", "settings_material_startup_success")
}

private fun settingsQualityDp(baseDp: Int, quality: Int): Int =
    (baseDp * settingsRenderQualityScale(quality)).roundToInt().coerceAtLeast(if (baseDp <= 0) 0 else 1)

@Composable
internal fun WeTyperSettingsApp(
    prefs: SharedPreferences
) {
    val context = LocalContext.current
    val settingsPrefs = remember(prefs, context) {
        GuardedSharedPreferences(prefs) {
            ActivationManager.isActivated(context) &&
                !NetworkAccessGuard.isAppNetworkBlocked(context) &&
                !ActivationService.hasValidatedNetwork(context)
        }
    }
    val systemDark = isSystemInDarkTheme()
    var themeRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(settingsPrefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "settings_color_spec" || key == "settings_palette_style" ||
                key == "settings_ui_engine" || key == "settings_page_background_path" ||
                key == "settings_page_background_name" ||
                key == "settings_background_blur_preset" || key == "settings_card_glass_enabled" ||
                key == KEY_SETTINGS_CARD_SOLID_OPACITY || key == KEY_SETTINGS_CARD_BLUR_AMOUNT ||
                key == KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT || key == KEY_SETTINGS_BACKGROUND_BRIGHTNESS ||
                key == KEY_SETTINGS_BACKGROUND_SCALE_MODE ||
                key == KEY_SETTINGS_RENDER_QUALITY || key == KEY_SETTINGS_MOTION_SPEED ||
                key == KEY_SETTINGS_BOTTOM_BAR_EFFECT || key == KEY_SETTINGS_THEME_MODE
            ) {
                themeRevision++
            }
        }
        settingsPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { settingsPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val backgroundPath = settingsPrefs.getString("settings_page_background_path", "").orEmpty()
    val backgroundIsVideo = remember(backgroundPath) { isVideoResourcePath(backgroundPath) }
    val backgroundBitmap = remember(backgroundPath, backgroundIsVideo) {
        if (backgroundIsVideo) {
            null
        } else {
            backgroundPath.takeIf { it.isNotBlank() }?.let { path ->
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    val wallpaperSeed = remember(backgroundPath) {
        backgroundPath.takeIf(String::isNotBlank)?.let(::extractSettingsWallpaperSeed)
    }
    val settingsThemeMode = settingsPrefs.getInt(KEY_SETTINGS_THEME_MODE, SETTINGS_THEME_MODE_SYSTEM)
        .coerceIn(SETTINGS_THEME_MODE_SYSTEM, SETTINGS_THEME_MODE_DARK)
    val effectiveDark = when (settingsThemeMode) {
        SETTINGS_THEME_MODE_LIGHT -> false
        SETTINGS_THEME_MODE_DARK -> true
        else -> wallpaperSeed?.let { it.luminance() < 0.46f } ?: systemDark
    }
    val colorScheme = remember(context, effectiveDark, wallpaperSeed, themeRevision) {
        wallpaperSeed?.let { wallpaperSettingsColorScheme(it, effectiveDark) }
            ?: settingsColorScheme(context, effectiveDark, settingsPrefs)
    }
    val colors = remember(colorScheme, effectiveDark) {
        colorScheme.toM3Palette(effectiveDark)
    }
    val activity = context as? Activity
    SideEffect {
        activity?.applySettingsSystemBarAppearance(effectiveDark)
    }
    val hazeState = rememberHazeState()
    val cardBlurPercent = readAndMigrateSettingsCardBlurPercent(settingsPrefs)
    val backgroundBlurAmount = SettingsBackgroundSamplingPolicy.sanitizeBlurPercent(
        settingsPrefs.getInt(
            KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT,
            SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT
        )
    )
    val backgroundBrightness = settingsPrefs.getInt(KEY_SETTINGS_BACKGROUND_BRIGHTNESS, 50).coerceIn(0, 100)
    val backgroundScaleMode = sanitizeSettingsBackgroundScaleMode(
        settingsPrefs.getInt(KEY_SETTINGS_BACKGROUND_SCALE_MODE, DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE)
    )
    var settingsBottomBarEffect by remember(settingsPrefs) {
        mutableIntStateOf(migrateAndPersistSettingsMaterialSettings(prefs))
    }
    SideEffect {
        SettingsCrashDiagnostics.recordMaterialInitialization(settingsBottomBarEffect, "compose_material_surface")
    }
    LaunchedEffect(Unit) {
        var sampledFrames = 0
        while (isActive && sampledFrames < 180) {
            awaitFrame()
            SettingsCrashDiagnostics.recordFrame(SystemClock.uptimeMillis())
            sampledFrames++
        }
    }
    LaunchedEffect(Unit) {
        val expectedDelayMs = 1_000L
        while (isActive) {
            val started = SystemClock.uptimeMillis()
            delay(expectedDelayMs)
            SettingsCrashDiagnostics.recordMainThreadProbe(expectedDelayMs, started, SystemClock.uptimeMillis())
        }
    }
    LaunchedEffect(settingsPrefs, settingsBottomBarEffect) {
        awaitFrame()
        awaitFrame()
        SettingsCrashDiagnostics.recordEvent("settings_material_stable_frame effect=$settingsBottomBarEffect")
        markSettingsMaterialStartupSuccess(prefs, settingsBottomBarEffect)
    }
    // The legacy boolean remains persisted only for migration/recovery. The visible selector is
    // canonical; card and bottom-bar renderers consume the same value through separate policies.
    val cardGlassEnabled = settingsBottomBarEffect != SETTINGS_INTERFACE_EFFECT_FOLLOW_SOLID
    val cardSolidOpacity = settingsPrefs.getInt(KEY_SETTINGS_CARD_SOLID_OPACITY, 255).coerceIn(0, 255)
    val uiEngine = settingsPrefs.getInt("settings_ui_engine", 0).coerceIn(0, 1)
    val renderQuality = settingsPrefs.getInt(KEY_SETTINGS_RENDER_QUALITY, 1).coerceIn(0, 2)
    val motionSpeed = settingsPrefs.getInt(KEY_SETTINGS_MOTION_SPEED, 1).coerceIn(0, 2)
    val backgroundHazeStyle = remember(colorScheme, backgroundBlurAmount, renderQuality) {
        HazeStyle(
            backgroundColor = colorScheme.background,
            tint = HazeTint(
                colorScheme.surfaceVariant.copy(
                    alpha = (0.035f + 0.105f * (backgroundBlurAmount / 100f)).coerceIn(0.035f, 0.14f)
                )
            ),
            blurRadius = SettingsBlurPreferencePolicy.materialBlurDp(20, backgroundBlurAmount, renderQuality).dp,
            noiseFactor = (0.04f * settingsRenderQualityScale(renderQuality) * if (backgroundBlurAmount <= 0) 0f else 1f)
                .coerceIn(0.0f, 0.08f),
            fallbackTint = HazeTint(
                colorScheme.surfaceVariant.copy(alpha = 0.42f)
            )
        )
    }
    MaterialTheme(colorScheme = colorScheme) {
        val settingsSurfacePlan = SettingsSurfaceMaterialPolicy.plan(
            settingsBottomBarEffect,
            SettingsSurfaceMaterialPolicy.Capabilities(
                // The settings list always owns one shared LayerBackdrop. Liquid/frosted cards do
                // not require a custom wallpaper; the backdrop samples the real page beneath them.
                backdropAvailable = true,
                renderEffectAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                runtimeShaderAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                highQualityAllowed = renderQuality >= 1,
                singleSharedBackdropAvailable = true
            )
        )
        val settingsDynamicGlowActive = settingsSurfacePlan.usesDynamicPhase && renderQuality > 0
        val settingsCardDynamicGlowPhase = rememberCardDynamicGlowPhase(settingsDynamicGlowActive)
        val pristineSettingsBackdrop = rememberLayerBackdrop()
        CompositionLocalProvider(
            LocalSettingsBackdrop provides pristineSettingsBackdrop,
            LocalSettingsHazeState provides hazeState,
            LocalSettingsUiEngine provides uiEngine,
            LocalSettingsBackgroundEnabled provides (backgroundBitmap != null || backgroundIsVideo),
            LocalSettingsCardBlurPercent provides cardBlurPercent,
            LocalSettingsInterfaceEffect provides settingsBottomBarEffect,
            LocalSettingsInterfaceEffectSetter provides { effect ->
                settingsBottomBarEffect = SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effect)
            },
            LocalSettingsSurfacePlan provides settingsSurfacePlan,
            LocalSettingsEffectiveSurfaceRenderer provides settingsSurfacePlan.primaryRenderer,
            LocalSettingsCardDynamicGlowPhase provides settingsCardDynamicGlowPhase,
            LocalSettingsDynamicGlowActive provides settingsDynamicGlowActive,
            LocalSettingsCardGlassEnabled provides cardGlassEnabled,
            LocalSettingsCardSolidOpacity provides cardSolidOpacity,
            LocalSettingsRenderQuality provides renderQuality,
            LocalSettingsMotionSpeed provides motionSpeed
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Only this sibling is a backdrop source. The composed settings Surface below is
                // outside it, so cards/dialogs/bars can never be captured back into the source.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(pristineSettingsBackdrop)
                ) {
                val pageBase = when (settingsSurfacePlan.effectiveRenderer) {
                    SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass ->
                        lerp(colorScheme.background, colorScheme.surface, 0.16f)
                    else -> colorScheme.background
                }
                Box(Modifier.fillMaxSize().background(pageBase))
                if (settingsSurfacePlan.effectiveRenderer != SettingsSurfaceMaterialPolicy.Renderer.FollowSolid) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val ambient = Brush.linearGradient(
                                    listOf(
                                        colorScheme.primary.copy(alpha = if (effectiveDark) 0.055f else 0.075f),
                                        Color.Transparent,
                                        colorScheme.tertiary.copy(alpha = if (effectiveDark) 0.045f else 0.065f)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                )
                                onDrawBehind { drawRect(ambient) }
                            }
                    )
                }
                if (backgroundBitmap != null || backgroundIsVideo) {
                    // This private Haze source contains only the pristine wallpaper. It is placed
                    // before every card/dialog/bar and never receives composed UI, preventing the
                    // page blur slider from feeding material consumers back into their own source.
                    Box(Modifier.fillMaxSize()) {
                        val wallpaperHazeModifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState, zIndex = 0f)
                        if (backgroundBitmap != null) {
                            Image(
                                bitmap = backgroundBitmap,
                                contentDescription = null,
                                contentScale = settingsWallpaperContentScale(backgroundScaleMode),
                                modifier = wallpaperHazeModifier
                            )
                        } else {
                            SettingsVideoBackground(
                                path = backgroundPath,
                                scaleMode = backgroundScaleMode,
                                modifier = wallpaperHazeModifier
                            )
                        }
                        if (backgroundBitmap != null && SettingsBackgroundSamplingPolicy.shouldRenderPageBlur(backgroundBlurAmount, true)) {
                            key(backgroundPath, backgroundBlurAmount, renderQuality, backgroundScaleMode) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .hazeEffect(state = hazeState, style = backgroundHazeStyle)
                                )
                            }
                        }
                    }
                    val brightnessOffset = (backgroundBrightness - 50) / 50f
                    if (brightnessOffset != 0f) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    if (brightnessOffset < 0f) Color.Black.copy(alpha = -brightnessOffset * 0.72f)
                                    else Color.White.copy(alpha = brightnessOffset * 0.42f)
                                )
                        )
                    }
                }
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent
                ) {
                    // Material card/bottom-bar sampling is owned inside WeTyperSettingsScreen and
                    // can only consume the already-rendered clean page. It never feeds hazeState.
                    WeTyperSettingsScreen(settingsPrefs, colors)
                }
            }
        }
    }
}

private fun extractSettingsWallpaperSeed(path: String): Color? = runCatching {
    if (isVideoResourcePath(path)) return@runCatching null
    val options = BitmapFactory.Options().apply { inSampleSize = 8 }
    val bitmap = BitmapFactory.decodeFile(path, options) ?: return@runCatching null
    try {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return@runCatching null
        val xSteps = 8
        val ySteps = 10
        var totalWeight = 0.0
        var red = 0.0
        var green = 0.0
        var blue = 0.0
        for (yi in 0 until ySteps) {
            val y = ((yi + 0.5f) * height / ySteps).toInt().coerceIn(0, height - 1)
            val verticalWeight = 0.8 + (yi.toDouble() / (ySteps - 1).coerceAtLeast(1)) * 1.2
            for (xi in 0 until xSteps) {
                val x = ((xi + 0.5f) * width / xSteps).toInt().coerceIn(0, width - 1)
                val pixel = bitmap.getPixel(x, y)
                val alpha = AndroidColor.alpha(pixel) / 255.0
                val weight = verticalWeight * alpha
                red += AndroidColor.red(pixel) * weight
                green += AndroidColor.green(pixel) * weight
                blue += AndroidColor.blue(pixel) * weight
                totalWeight += weight
            }
        }
        if (totalWeight <= 0.0) null else Color(
            red = (red / totalWeight / 255.0).toFloat().coerceIn(0f, 1f),
            green = (green / totalWeight / 255.0).toFloat().coerceIn(0f, 1f),
            blue = (blue / totalWeight / 255.0).toFloat().coerceIn(0f, 1f),
            alpha = 1f
        )
    } finally {
        bitmap.recycle()
    }
}.getOrNull()

@Composable
private fun SettingsVideoBackground(
    path: String,
    scaleMode: Int,
    modifier: Modifier = Modifier
) {
    var preview by remember(path) {
        mutableStateOf(settingsVideoPreviewCache[path])
    }
    val fallbackColor = MaterialTheme.colorScheme.surfaceVariant
    LaunchedEffect(path) {
        if (preview == null) {
            val loaded = withContext(Dispatchers.IO) {
                loadSettingsVideoPreview(path)
            }
            if (loaded != null) {
                settingsVideoPreviewCache[path] = loaded
                preview = loaded
            }
        }
    }
    Box(modifier = modifier.background(fallbackColor)) {
        preview?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = settingsWallpaperContentScale(scaleMode),
                modifier = Modifier.fillMaxSize()
            )
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                SettingsWallpaperVideoView(context)
            },
            update = { view ->
                view.play(path, scaleMode)
            }
        )
    }
}

private val settingsVideoPreviewCache = Collections.synchronizedMap(
    object : LinkedHashMap<String, ImageBitmap>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean =
            size > 3
    }
)

private fun loadSettingsVideoPreview(path: String): ImageBitmap? = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(path)
        val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            ?.toIntOrNull()
            ?.takeIf { it > 0 }
        val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            ?.toIntOrNull()
            ?.takeIf { it > 0 }
        val maxSide = 1280
        val frame = if (width != null && height != null) {
            val scale = minOf(1f, maxSide.toFloat() / maxOf(width, height))
            retriever.getScaledFrameAtTime(
                0L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                (width * scale).roundToInt().coerceAtLeast(1),
                (height * scale).roundToInt().coerceAtLeast(1)
            )
        } else {
            null
        }
        (frame ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC))
            ?.asImageBitmap()
    } finally {
        runCatching { retriever.release() }
    }
}.getOrNull()

private data class SettingsVideoSize(
    val width: Int,
    val height: Int
)

private fun settingsVideoScaleMatrix(
    viewWidth: Int,
    viewHeight: Int,
    videoWidth: Int,
    videoHeight: Int,
    scaleMode: Int
): Matrix {
    val matrix = Matrix()
    if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) return matrix
    if (sanitizeSettingsBackgroundScaleMode(scaleMode) == SETTINGS_BACKGROUND_SCALE_STRETCH) return matrix
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val (scaleX, scaleY) = when (sanitizeSettingsBackgroundScaleMode(scaleMode)) {
        SETTINGS_BACKGROUND_SCALE_CROP -> if (videoRatio > viewRatio) {
            videoRatio / viewRatio to 1f
        } else {
            1f to viewRatio / videoRatio
        }
        SETTINGS_BACKGROUND_SCALE_ORIGINAL ->
            videoWidth.toFloat() / viewWidth.toFloat() to videoHeight.toFloat() / viewHeight.toFloat()
        else -> if (videoRatio > viewRatio) {
            1f to viewRatio / videoRatio
        } else {
            videoRatio / viewRatio to 1f
        }
    }
    matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    return matrix
}

private class SettingsWallpaperVideoView(context: Context) : TextureView(context),
    TextureView.SurfaceTextureListener {
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSurface: Surface? = null
    private var pendingPath: String? = null
    private var preparedPath: String? = null
    private var videoSize: SettingsVideoSize? = null
    private var scaleMode: Int = DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE
    private var generation = 0
    private var videoReady = false

    init {
        surfaceTextureListener = this
        isOpaque = false
        alpha = 0f
    }

    fun play(path: String, requestedScaleMode: Int) {
        val nextScaleMode = sanitizeSettingsBackgroundScaleMode(requestedScaleMode)
        val scaleChanged = nextScaleMode != scaleMode
        scaleMode = nextScaleMode
        if (pendingPath == path && preparedPath == path) {
            if (scaleChanged) updateScaleTransform()
            mediaPlayer?.takeUnless { it.isPlaying }?.let { runCatching { it.start() } }
            return
        }
        pendingPath = path
        preparedPath = null
        videoSize = null
        videoReady = false
        animate().cancel()
        alpha = 0f
        if (isAvailable) preparePlayer(path)
    }

    private fun preparePlayer(path: String) {
        val texture = surfaceTexture ?: return
        releasePlayer()
        generation += 1
        val currentGeneration = generation
        val surface = mediaSurface ?: Surface(texture).also { mediaSurface = it }
        runCatching {
            MediaPlayer().also { player ->
                mediaPlayer = player
                player.setSurface(surface)
                player.setDataSource(path)
                player.isLooping = true
                player.setVolume(0f, 0f)
                player.setOnInfoListener { mp, what, _ ->
                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                        revealWhenCurrent(mp, path, currentGeneration)
                        true
                    } else {
                        false
                    }
                }
                player.setOnPreparedListener { mp ->
                    if (pendingPath != path || currentGeneration != generation) return@setOnPreparedListener
                    preparedPath = path
                    videoSize = SettingsVideoSize(mp.videoWidth, mp.videoHeight)
                    updateScaleTransform()
                    runCatching { mp.start() }
                    postDelayed({ revealWhenCurrent(mp, path, currentGeneration) }, 220L)
                }
                player.setOnErrorListener { mp, _, _ ->
                    if (mp === mediaPlayer) {
                        preparedPath = null
                        videoReady = false
                        alpha = 0f
                    }
                    true
                }
                player.prepareAsync()
            }
        }.onFailure {
            preparedPath = null
            videoReady = false
            alpha = 0f
        }
    }

    private fun revealWhenCurrent(player: MediaPlayer, path: String, playerGeneration: Int) {
        if (videoReady ||
            player !== mediaPlayer ||
            pendingPath != path ||
            playerGeneration != generation
        ) return
        videoReady = true
        animate().alpha(1f).setDuration(140L).start()
    }

    private fun releasePlayer() {
        mediaPlayer?.let { player ->
            runCatching { player.setOnPreparedListener(null) }
            runCatching { player.setOnInfoListener(null) }
            runCatching { player.setOnErrorListener(null) }
            runCatching { player.stop() }
            runCatching { player.release() }
        }
        mediaPlayer = null
    }

    private fun updateScaleTransform() {
        val size = videoSize ?: return
        setTransform(settingsVideoScaleMatrix(width, height, size.width, size.height, scaleMode))
    }

    private fun releaseAll() {
        releasePlayer()
        mediaSurface?.release()
        mediaSurface = null
        preparedPath = null
        videoSize = null
        videoReady = false
        alpha = 0f
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        pendingPath?.let(::preparePlayer)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        updateScaleTransform()
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        releaseAll()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        releaseAll()
        super.onDetachedFromWindow()
    }
}

private fun wallpaperSettingsColorScheme(seed: Color, dark: Boolean): ColorScheme {
    val base = if (dark) blueFallbackPalette(true) else blueFallbackPalette(false)
    val readableSeed = if (dark) lerp(seed, Color.White, 0.42f) else lerp(seed, Color.Black, 0.28f)
    val surface = if (dark) lerp(seed, Color.Black, 0.72f) else lerp(seed, Color.White, 0.84f)
    val surfaceContainer = if (dark) lerp(seed, Color.Black, 0.61f) else lerp(seed, Color.White, 0.72f)
    val surfaceVariant = if (dark) lerp(seed, Color.Black, 0.50f) else lerp(seed, Color.White, 0.58f)
    val primaryContainer = if (dark) lerp(seed, Color.Black, 0.38f) else lerp(seed, Color.White, 0.62f)
    val onSurface = if (dark) Color(0xFFF7F7F8) else Color(0xFF171719)
    val palette = base.copy(
        background = surface,
        surface = surface,
        surfaceContainer = surfaceContainer,
        surfaceVariant = surfaceVariant,
        primary = readableSeed,
        onPrimary = if (readableSeed.luminance() >= 0.52f) Color.Black else Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = if (primaryContainer.luminance() >= 0.52f) Color.Black else Color.White,
        onSurface = onSurface,
        onSurfaceVariant = if (dark) Color(0xFFD5D0D4) else Color(0xFF474247),
        outline = lerp(readableSeed, onSurface, 0.42f)
    )
    return materialColorScheme(palette, dark)
}

private fun Activity.applySettingsSystemBarAppearance(dark: Boolean) {
    var flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    if (!dark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
    }
    if (!dark && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        flags = flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }
    window.decorView.systemUiVisibility = flags
}

private fun settingsColorScheme(
    context: Context,
    dark: Boolean,
    prefs: SharedPreferences
): ColorScheme {
    val paletteStyle = prefs.getInt("settings_palette_style", 0).coerceIn(0, 8)
    val requestedColorSpec = prefs.getInt("settings_color_spec", 1).coerceIn(0, 1)
    val colorSpec = if (requestedColorSpec == 1 && paletteStyle in 4..8) 0 else requestedColorSpec
    val uiEngine = prefs.getInt("settings_ui_engine", 0).coerceIn(0, 1)
    if (paletteStyle == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamic = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (colorSpec == 0) return dynamic
        val expressiveDynamic = dynamic.copy(
            primary = dynamic.tertiary,
            onPrimary = dynamic.onTertiary,
            primaryContainer = dynamic.tertiaryContainer,
            onPrimaryContainer = dynamic.onTertiaryContainer,
            secondary = dynamic.primary,
            onSecondary = dynamic.onPrimary,
            secondaryContainer = dynamic.primaryContainer,
            onSecondaryContainer = dynamic.onPrimaryContainer,
            tertiary = dynamic.secondary,
            onTertiary = dynamic.onSecondary,
            tertiaryContainer = dynamic.secondaryContainer,
            onTertiaryContainer = dynamic.onSecondaryContainer,
            surfaceContainer = if (dark) dynamic.surfaceContainerHigh else dynamic.surfaceContainerLow,
            surfaceVariant = dynamic.secondaryContainer.copy(alpha = 0.72f)
        )
        return expressiveDynamic
    }
    val palette = when (paletteStyle) {
        0 -> tonalSpotSettingsPalette(dark)
        1 -> neutralSettingsPalette(dark)
        2 -> vibrantSettingsPalette(dark)
        3 -> expressiveSettingsPalette(dark)
        4 -> rainbowSettingsPalette(dark)
        5 -> fruitSaladSettingsPalette(dark)
        6 -> monochromeSettingsPalette(dark)
        7 -> fidelitySettingsPalette(dark)
        else -> contentSettingsPalette(dark)
    }
    val expressive = if (colorSpec == 1) palette.copy(
        primary = palette.primaryContainer,
        onPrimary = palette.onPrimaryContainer,
        primaryContainer = palette.primary,
        onPrimaryContainer = palette.onPrimary,
        surfaceContainer = palette.surfaceVariant,
        surfaceVariant = palette.primaryContainer.copy(alpha = 0.74f),
        outline = palette.primary.copy(alpha = 0.58f)
    ) else palette.copy(
        primaryContainer = palette.primaryContainer.copy(alpha = 0.82f)
    )
    val adjusted = when (uiEngine) {
        SettingsThemeRendererPolicy.ENGINE_MIUI_X -> expressive.copy(
            surfaceContainer = if (dark) Color(0xFF202124) else Color(0xFFF2F2F4),
            surfaceVariant = if (colorSpec == 1) expressive.surfaceVariant
            else if (dark) Color(0xFF2B2C30) else Color(0xFFE5E5E9)
        )
        else -> expressive
    }
    return materialColorScheme(adjusted, dark)
}

private fun settingsUiEngineLabel(engine: Int): String = when (engine) {
    SettingsThemeRendererPolicy.ENGINE_MIUI_X -> "MIUI X"
    else -> "Material 3"
}

private fun tonalSpotSettingsPalette(dark: Boolean): M3Palette = blueFallbackPalette(dark)

private fun vibrantSettingsPalette(dark: Boolean): M3Palette = blueFallbackPalette(dark).copy(
    primary = if (dark) Color(0xFF7FDBFF) else Color(0xFF00658A),
    primaryContainer = if (dark) Color(0xFF004C69) else Color(0xFFBCE9FF),
    surfaceVariant = if (dark) Color(0xFF20343D) else Color(0xFFDCECF3)
)

private fun expressiveSettingsPalette(dark: Boolean): M3Palette = blueFallbackPalette(dark).copy(
    primary = if (dark) Color(0xFFFFB1C8) else Color(0xFF9B405F),
    onPrimary = if (dark) Color(0xFF5E1232) else Color.White,
    primaryContainer = if (dark) Color(0xFF7B2947) else Color(0xFFFFD9E3),
    onPrimaryContainer = if (dark) Color(0xFFFFD9E3) else Color(0xFF3E001D),
    surfaceVariant = if (dark) Color(0xFF3A2931) else Color(0xFFF2DEE4)
)

private fun rainbowSettingsPalette(dark: Boolean): M3Palette = blueFallbackPalette(dark).copy(
    primary = if (dark) Color(0xFFC6B5FF) else Color(0xFF6650A4),
    primaryContainer = if (dark) Color(0xFF4E378B) else Color(0xFFE9DDFF),
    surfaceVariant = if (dark) Color(0xFF303044) else Color(0xFFE7E2F2)
)

private fun fruitSaladSettingsPalette(dark: Boolean): M3Palette = blueFallbackPalette(dark).copy(
    primary = if (dark) Color(0xFFFFB77C) else Color(0xFF8A4F00),
    primaryContainer = if (dark) Color(0xFF673800) else Color(0xFFFFDCC1),
    surfaceVariant = if (dark) Color(0xFF3D3025) else Color(0xFFF2E4D7),
    success = if (dark) Color(0xFFB6E69E) else Color(0xFF326B20)
)

private fun monochromeSettingsPalette(dark: Boolean): M3Palette = neutralSettingsPalette(dark).copy(
    primary = if (dark) Color.White else Color.Black,
    onPrimary = if (dark) Color.Black else Color.White,
    primaryContainer = if (dark) Color(0xFF3A3A3A) else Color(0xFFE2E2E2),
    onPrimaryContainer = if (dark) Color.White else Color.Black
)

private fun fidelitySettingsPalette(dark: Boolean): M3Palette = blueFallbackPalette(dark).copy(
    primary = if (dark) Color(0xFF8ED9C3) else Color(0xFF006B58),
    primaryContainer = if (dark) Color(0xFF005142) else Color(0xFFA9F2DA),
    surfaceVariant = if (dark) Color(0xFF263B35) else Color(0xFFD9EAE4)
)

private fun contentSettingsPalette(dark: Boolean): M3Palette = blueFallbackPalette(dark).copy(
    primary = if (dark) Color(0xFFFFB4A2) else Color(0xFF9C4232),
    primaryContainer = if (dark) Color(0xFF7D2B1D) else Color(0xFFFFDAD2),
    surfaceVariant = if (dark) Color(0xFF40302D) else Color(0xFFF4DFDA)
)

private fun neutralSettingsPalette(dark: Boolean): M3Palette = if (dark) {
    blueFallbackPalette(true).copy(
        background = Color(0xFF101112), surface = Color(0xFF171819),
        surfaceContainer = Color(0xFF202122), surfaceVariant = Color(0xFF2A2B2D),
        primary = Color(0xFFC7C9CC), primaryContainer = Color(0xFF3B3D40)
    )
} else {
    blueFallbackPalette(false).copy(
        background = Color(0xFFF8F8F9), surface = Color.White,
        surfaceContainer = Color(0xFFF0F0F2), surfaceVariant = Color(0xFFE4E4E7),
        primary = Color(0xFF55575B), primaryContainer = Color(0xFFE1E2E5)
    )
}

private fun highContrastSettingsPalette(dark: Boolean): M3Palette = if (dark) {
    blueFallbackPalette(true).copy(
        background = Color.Black, surface = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF151515), primary = Color(0xFF66D5FF),
        onSurface = Color.White, outline = Color(0xFFB7C9D1)
    )
} else {
    blueFallbackPalette(false).copy(
        background = Color.White, surface = Color.White,
        surfaceContainer = Color(0xFFF1F6F8), primary = Color(0xFF00506B),
        onSurface = Color.Black, outline = Color(0xFF425A65)
    )
}

private fun materialColorScheme(colors: M3Palette, dark: Boolean) =
    if (dark) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primaryContainer,
            onPrimaryContainer = colors.onPrimaryContainer,
            inversePrimary = colors.primary,
            secondary = colors.primary,
            onSecondary = colors.onPrimary,
            secondaryContainer = colors.primaryContainer,
            onSecondaryContainer = colors.onPrimaryContainer,
            tertiary = colors.primary,
            onTertiary = colors.onPrimary,
            tertiaryContainer = colors.primaryContainer,
            onTertiaryContainer = colors.onPrimaryContainer,
            background = colors.background,
            surface = colors.surface,
            surfaceContainer = colors.surfaceContainer,
            surfaceVariant = colors.surfaceVariant,
            outline = colors.outline,
            onSurface = colors.onSurface,
            onSurfaceVariant = colors.onSurfaceVariant,
            error = colors.error
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primaryContainer,
            onPrimaryContainer = colors.onPrimaryContainer,
            inversePrimary = colors.primary,
            secondary = colors.primary,
            onSecondary = colors.onPrimary,
            secondaryContainer = colors.primaryContainer,
            onSecondaryContainer = colors.onPrimaryContainer,
            tertiary = colors.primary,
            onTertiary = colors.onPrimary,
            tertiaryContainer = colors.primaryContainer,
            onTertiaryContainer = colors.onPrimaryContainer,
            background = colors.background,
            surface = colors.surface,
            surfaceContainer = colors.surfaceContainer,
            surfaceVariant = colors.surfaceVariant,
            outline = colors.outline,
            onSurface = colors.onSurface,
            onSurfaceVariant = colors.onSurfaceVariant,
            error = colors.error
        )
    }

private fun ColorScheme.toM3Palette(dark: Boolean): M3Palette =
    M3Palette(
        background = background,
        surface = surface,
        surfaceContainer = surfaceContainer,
        surfaceVariant = surfaceVariant,
        outline = outline,
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        success = if (dark) Color(0xFFA5D6A7) else Color(0xFF2E7D32),
        error = error
    )

private fun blueFallbackPalette(dark: Boolean): M3Palette =
    if (dark) {
        M3Palette(
            background = Color(0xFF050607),
            surface = Color(0xFF101316),
            surfaceContainer = Color(0xFF171B20),
            surfaceVariant = Color(0xFF263036),
            outline = Color(0xFF52626B),
            primary = Color(0xFF8FD8FF),
            onPrimary = Color(0xFF003547),
            primaryContainer = Color(0xFF064C62),
            onPrimaryContainer = Color(0xFFC3ECFF),
            onSurface = Color(0xFFE9EEF2),
            onSurfaceVariant = Color(0xFFB9C6CC),
            success = Color(0xFF9FE2B2),
            error = Color(0xFFFFB4AB)
        )
    } else {
        M3Palette(
            background = Color(0xFFF5FAFD),
            surface = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFEAF3F8),
            surfaceVariant = Color(0xFFD9E7EF),
            outline = Color(0xFFB5C7D0),
            primary = Color(0xFF006A8E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFC3ECFF),
            onPrimaryContainer = Color(0xFF001F2A),
            onSurface = Color(0xFF171C20),
            onSurfaceVariant = Color(0xFF435159),
            success = Color(0xFF236C3A),
            error = Color(0xFFBA1A1A)
        )
    }

private enum class ConfigCategory(val id: String, val title: String, val summary: String) {
    QUICK_GESTURES("quick_gestures", "快捷手势", "上滑、下滑、长按、手势阈值与下滑文字"),
    PANELS("panels", "面板功能", "剪贴板、表情面板及自动返回行为"),
    HAPTICS("haptics", "震动反馈", "按下与抬起的震动风格、时长和强度"),
    KEYBOARD_APPEARANCE("keyboard_appearance", "键盘外观", "背景与壁纸、候选栏、键帽色彩、底栏、Logo 与字体"),
    SETTINGS_UI("settings_ui", "设置界面", "Material 3、MIUI X、调色板与统一界面效果"),
    MODULE_BEHAVIOR("module_behavior", "模块行为", "桌面图标、静默后台与调试内容");

    companion object {
        val allIds: Set<String> = values().mapTo(linkedSetOf()) { it.id }
    }
}

private fun configCategoryForKey(key: String): ConfigCategory {
    val normalized = key.lowercase(Locale.ROOT)
    return when {
        normalized.endsWith("_expression") -> ConfigCategory.KEYBOARD_APPEARANCE
        normalized.startsWith("settings_") -> ConfigCategory.SETTINGS_UI
        normalized == "show_launcher_icon" || normalized == "silent_background_enabled" ||
            normalized == "debug_input" || normalized == ActionConfig.KEY_MODULE_USER_ENABLED -> ConfigCategory.MODULE_BEHAVIOR
        normalized.startsWith("haptic_") || normalized.startsWith(ActionConfig.KEY_HAPTIC_SLOT_PREFIX) -> ConfigCategory.HAPTICS
        normalized == ActionConfig.KEY_SOUND_ENABLED || normalized.startsWith(ActionConfig.KEY_SOUND_SLOT_PREFIX) -> ConfigCategory.HAPTICS
        normalized.startsWith("key_up_") || normalized.startsWith("key_down_") ||
            normalized.startsWith("key_long_press_") || normalized.startsWith("qwerty_up_symbol_") ||
            normalized.startsWith("host_up_symbols") || normalized.startsWith("swipe_") ||
            Regex("^s[0-9]+_key_").containsMatchIn(normalized) -> ConfigCategory.QUICK_GESTURES
        normalized.contains("wallpaper") || normalized.startsWith("ui_bg_") ||
            normalized.startsWith("ui_candidate_") || normalized.startsWith("candidate_") ||
            normalized.startsWith("ui_key_") || normalized.startsWith("ui_light_") ||
            normalized.startsWith("ui_dark_") || normalized.startsWith("ui_logo_") ||
            normalized.startsWith("ui_custom_") || normalized.startsWith("ui_system_font") ||
            normalized.startsWith("appearance_") || normalized.startsWith("background_") ||
            normalized.startsWith("custom_") || normalized.startsWith("logo_") ||
            normalized.startsWith("blur_") || normalized.startsWith("corner_") ||
            normalized.contains("color") -> ConfigCategory.KEYBOARD_APPEARANCE
        normalized.startsWith("ui_clipboard_") || normalized.startsWith("ui_emoji_") ||
            normalized.startsWith("ui_panel_") || normalized.startsWith("clipboard_") ||
            normalized.startsWith("emoji_") || normalized.startsWith("panel_") -> ConfigCategory.PANELS
        normalized.startsWith("ui_") -> ConfigCategory.KEYBOARD_APPEARANCE
        else -> ConfigCategory.MODULE_BEHAVIOR
    }
}

private enum class WallpaperTarget(
    val id: String,
    val title: String,
    val enabledKey: String,
    val pathKey: String,
    val nameKey: String,
    val defaultEnabled: Boolean,
    val defaultPath: String,
    val defaultName: String,
    val providerSegment: String,
    val filePrefix: String
) {
    MAIN(
        id = "main",
        title = "主键盘",
        enabledKey = ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED,
        pathKey = ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_PATH,
        nameKey = ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME,
        defaultEnabled = ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED,
        defaultPath = ActionConfig.DEFAULT_UI_BG_WALLPAPER_PATH,
        defaultName = ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME,
        providerSegment = "wallpaper",
        filePrefix = "keyboard_wallpaper_main"
    ),
    CLIPBOARD(
        id = "clipboard",
        title = "剪切板",
        enabledKey = ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED,
        pathKey = ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH,
        nameKey = ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME,
        defaultEnabled = ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED,
        defaultPath = ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_PATH,
        defaultName = ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME,
        providerSegment = "wallpaper_clipboard",
        filePrefix = "keyboard_wallpaper_clipboard"
    ),
    EMOJI(
        id = "emoji",
        title = "表情面板",
        enabledKey = ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED,
        pathKey = ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH,
        nameKey = ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME,
        defaultEnabled = ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED,
        defaultPath = ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_PATH,
        defaultName = ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME,
        providerSegment = "wallpaper_emoji",
        filePrefix = "keyboard_wallpaper_emoji"
    )
}

@Composable
private fun WeTyperSettingsScreen(prefs: SharedPreferences, colors: M3Palette) {
    val interfaceEffectSetter = LocalSettingsInterfaceEffectSetter.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var feedback by remember { mutableStateOf("等待操作") }
    var actionResetToken by remember { mutableIntStateOf(0) }
    var actionKeyboardTab by remember { mutableIntStateOf(0) }
    var qwertyPreviewEnglish by remember { mutableStateOf(false) }
    var globalThemeTab by remember { mutableIntStateOf(0) }
    // Keep the selected page across Logo picker/settings subpages instead of rebuilding page 0.
    var settingsPage by rememberSaveable { mutableIntStateOf(0) }
    var settingsSearchQuery by remember { mutableStateOf("") }
    val settingsSearchResults = remember(settingsSearchQuery) {
        SettingsSearchIndexPolicy.search(settingsSearchQuery)
    }
    // searchResults = SettingsSearchIndexPolicy.search(settingsSearchQuery)
    var settingsSearchExpanded by remember { mutableStateOf(false) }
    var focusedSearchTarget by remember { mutableStateOf<SettingsSearchIndexPolicy.NavigationTarget?>(null) }
    var pendingSearchTarget by remember { mutableStateOf<SettingsSearchIndexPolicy.NavigationTarget?>(null) }
    var searchFocusRevision by remember { mutableIntStateOf(0) }
    var searchHighlightAnchor by remember { mutableStateOf<String?>(null) }
    var searchHighlightRevision by remember { mutableIntStateOf(0) }
    var searchHighlightVisible by remember { mutableStateOf(false) }
    var hapticFeedbackTab by remember { mutableIntStateOf(0) }
    var soundFeedbackTab by remember { mutableIntStateOf(0) }
    var pendingSoundSlot by remember { mutableStateOf(KeyFeedbackSlot.NORMAL) }
    var appearanceResetToken by remember { mutableIntStateOf(0) }
    var swipeLabelEnabled by remember {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED))
    }
    var swipeTextSize by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE))
    }
    var swipeTextSizeQwerty by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, swipeTextSize))
    }
    var swipeTextSizeT9 by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, swipeTextSize))
    }
    var swipeTextSizeStroke by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE, swipeTextSize))
    }
    // v221: 12 layout-scoped offsets (qwerty/t9/stroke × up/down × x/y)
    var swipeOffsetQwertyUpX by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, true, true, ActionConfig.LABEL_LAYOUT_QWERTY))
    }
    var swipeOffsetQwertyUpY by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, true, false, ActionConfig.LABEL_LAYOUT_QWERTY))
    }
    var swipeOffsetQwertyDownX by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, false, true, ActionConfig.LABEL_LAYOUT_QWERTY))
    }
    var swipeOffsetQwertyDownY by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, false, false, ActionConfig.LABEL_LAYOUT_QWERTY))
    }
    var swipeOffsetT9UpX by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, true, true, ActionConfig.LABEL_LAYOUT_T9))
    }
    var swipeOffsetT9UpY by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, true, false, ActionConfig.LABEL_LAYOUT_T9))
    }
    var swipeOffsetT9DownX by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, false, true, ActionConfig.LABEL_LAYOUT_T9))
    }
    var swipeOffsetT9DownY by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, false, false, ActionConfig.LABEL_LAYOUT_T9))
    }
    var swipeOffsetStrokeUpX by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, true, true, ActionConfig.LABEL_LAYOUT_STROKE))
    }
    var swipeOffsetStrokeUpY by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, true, false, ActionConfig.LABEL_LAYOUT_STROKE))
    }
    var swipeOffsetStrokeDownX by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, false, true, ActionConfig.LABEL_LAYOUT_STROKE))
    }
    var swipeOffsetStrokeDownY by remember {
        mutableIntStateOf(readSwipeLabelOffsetPref(prefs, false, false, ActionConfig.LABEL_LAYOUT_STROKE))
    }
    var swipeLabelEditorLayout by remember { mutableStateOf(ActionConfig.LABEL_LAYOUT_QWERTY) }
    var swipeThresholdQwerty by remember {
        mutableIntStateOf(prefs.getInt(
            ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY,
            prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        ).coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP))
    }
    var swipeThresholdT9 by remember {
        mutableIntStateOf(prefs.getInt(
            ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9,
            prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        ).coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP))
    }
    var swipeThresholdStroke by remember {
        mutableIntStateOf(prefs.getInt(
            ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE,
            prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        ).coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP))
    }
    var publishedSwipeThresholdQwerty by remember { mutableIntStateOf(swipeThresholdQwerty) }
    var publishedSwipeThresholdT9 by remember { mutableIntStateOf(swipeThresholdT9) }
    var publishedSwipeThresholdStroke by remember { mutableIntStateOf(swipeThresholdStroke) }
    var swipeThresholdAutosaveRevision by remember { mutableIntStateOf(0) }
    var labelColorLight by remember {
        mutableStateOf(prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
    }
    var labelColorDark by remember {
        mutableStateOf(prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
    }
    var upLabelColorLight by remember { mutableStateOf(prefs.getString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, labelColorLight) ?: labelColorLight) }
    var upLabelColorDark by remember { mutableStateOf(prefs.getString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK, labelColorDark) ?: labelColorDark) }
    var downLabelColorLight by remember { mutableStateOf(prefs.getString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, labelColorLight) ?: labelColorLight) }
    var downLabelColorDark by remember { mutableStateOf(prefs.getString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK, labelColorDark) ?: labelColorDark) }
    var hapticEnabled by remember {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_HAPTIC_ENABLED, ActionConfig.DEFAULT_HAPTIC_ENABLED))
    }
    var hapticDownMode by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_MODE, ActionConfig.DEFAULT_HAPTIC_DOWN_MODE))
    }
    var hapticUpMode by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_UP_MODE, ActionConfig.DEFAULT_HAPTIC_UP_MODE))
    }
    var hapticDownSystemStyle by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE))
    }
    var hapticUpSystemStyle by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE))
    }
    var hapticDownDurationMs by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS))
    }
    var hapticUpDurationMs by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_UP_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS))
    }
    var hapticDownStrength by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_STRENGTH, ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH))
    }
    var hapticUpStrength by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_HAPTIC_UP_STRENGTH, ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH))
    }
    var appearanceEnabled by remember {
        mutableStateOf(readAppearanceEnabled(context, prefs))
    }
    val appearanceSectionEnabled = remember(appearanceResetToken) {
        mutableStateMapOf<String, Boolean>().apply {
            APPEARANCE_SECTION_GATE_KEYS.forEach { key ->
                put(key, prefs.getBoolean(key, true))
            }
        }
    }
    var miuiBottomEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED))
    }
    var oppoBottomEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED))
    }
    var backgroundColorCount by remember(appearanceResetToken) {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, ActionConfig.DEFAULT_UI_BG_COLOR_COUNT).coerceIn(1, 3))
    }
    var backgroundGradientType by remember(appearanceResetToken) {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, ActionConfig.DEFAULT_UI_BG_GRADIENT_TYPE).coerceIn(0, 3))
    }
    var backgroundGradientEffect by remember(appearanceResetToken) {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, ActionConfig.DEFAULT_UI_BG_GRADIENT_EFFECT).coerceIn(0, 4))
    }
    var logoHideEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED))
    }
    var forcePLogoEnabled by remember(appearanceResetToken) {
        mutableStateOf(
            prefs.getBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED) &&
                !prefs.getBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED) &&
                !prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED)
        )
    }
    var systemFontEnabled by remember(appearanceResetToken) {
        mutableStateOf(
            prefs.getBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED) &&
                !prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED)
        )
    }
    var customFontEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED))
    }
    var customFontName by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME)
    }
    var customFontPath by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH)
    }
    var customLogoEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED))
    }
    var customLogoPath by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH)
    }
    var customLogoName by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
    }
    val customLogoAvailable by remember(customLogoPath) {
        derivedStateOf { customLogoPath.isNotBlank() && File(customLogoPath).isFile }
    }
    val customFontAvailable by remember(customFontPath) {
        derivedStateOf { customFontPath.isNotBlank() && File(customFontPath).isFile }
    }
    var wallpaperEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED))
    }
    var wallpaperName by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME)
    }
    var clipboardWallpaperEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED))
    }
    var clipboardWallpaperName by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME)
    }
    var emojiWallpaperEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED))
    }
    var emojiWallpaperName by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME)
    }
    var showLauncherIcon by remember { mutableStateOf(prefs.getBoolean("show_launcher_icon", true)) }
    var silentBackgroundEnabled by remember {
        mutableStateOf(SilentBackgroundPreference.read(prefs))
    }
    var disableHotUpdate by remember {
        mutableStateOf(prefs.getBoolean("disable_hot_update", true))
    }
    DisposableEffect(prefs) {
        val silentBackgroundListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SilentBackgroundPreference.KEY || key == SilentBackgroundPreference.UPDATED_AT_KEY) {
                silentBackgroundEnabled = SilentBackgroundPreference.read(prefs)
            }
            if (key == "disable_hot_update") {
                disableHotUpdate = prefs.getBoolean("disable_hot_update", true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(silentBackgroundListener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(silentBackgroundListener) }
    }
    var settingsColorSpec by remember {
        mutableIntStateOf(prefs.getInt("settings_color_spec", 1).coerceIn(0, 1))
    }
    var settingsPaletteStyle by remember {
        mutableIntStateOf(prefs.getInt("settings_palette_style", 0).coerceIn(0, 8))
    }
    var settingsUiEngine by remember {
        mutableIntStateOf(prefs.getInt("settings_ui_engine", 0).coerceIn(0, 1))
    }
    var settingsThemeMode by remember {
        mutableIntStateOf(
            prefs.getInt(KEY_SETTINGS_THEME_MODE, SETTINGS_THEME_MODE_SYSTEM)
                .coerceIn(SETTINGS_THEME_MODE_SYSTEM, SETTINGS_THEME_MODE_DARK)
        )
    }
    var settingsRenderQuality by remember {
        mutableIntStateOf(prefs.getInt(KEY_SETTINGS_RENDER_QUALITY, 1).coerceIn(0, 2))
    }
    var settingsMotionSpeed by remember {
        mutableIntStateOf(prefs.getInt(KEY_SETTINGS_MOTION_SPEED, 1).coerceIn(0, 2))
    }
    var settingsBottomBarEffect by remember {
        mutableIntStateOf(migrateAndPersistSettingsMaterialSettings(prefs))
    }
    var settingsBackgroundPath by remember {
        mutableStateOf(prefs.getString("settings_page_background_path", "").orEmpty())
    }
    var settingsBackgroundName by remember {
        mutableStateOf(prefs.getString("settings_page_background_name", "").orEmpty())
    }
    var settingsBackgroundScaleMode by remember {
        mutableIntStateOf(
            sanitizeSettingsBackgroundScaleMode(
                prefs.getInt(KEY_SETTINGS_BACKGROUND_SCALE_MODE, DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE)
            )
        )
    }
    var settingsCardBlurPercent by remember {
        mutableIntStateOf(readAndMigrateSettingsCardBlurPercent(prefs))
    }
    var settingsCardSolidOpacity by remember {
        mutableIntStateOf(prefs.getInt(KEY_SETTINGS_CARD_SOLID_OPACITY, 255).coerceIn(0, 255))
    }
    var settingsBackgroundBlurAmount by remember {
        mutableIntStateOf(
            SettingsBackgroundSamplingPolicy.sanitizeBlurPercent(
                prefs.getInt(
                    KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT,
                    SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT
                )
            )
        )
    }
    var settingsBackgroundBrightness by remember {
        mutableIntStateOf(prefs.getInt(KEY_SETTINGS_BACKGROUND_BRIGHTNESS, 50).coerceIn(0, 100))
    }
    var settingsBackgroundCardExpanded by remember {
        mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_BACKGROUND_CARD_EXPANDED))
    }
    var experimentalFeaturesExpanded by remember {
        mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED))
    }
    var debugText by remember { mutableStateOf(prefs.getString("debug_input", "") ?: "") }
    var debugLogEnabled by remember {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_DEBUG_LOG_ENABLED, ActionConfig.DEFAULT_DEBUG_LOG_ENABLED))
    }
    var debugLogMaxMb by remember {
        mutableIntStateOf(DebugLogRetentionPolicy.sanitizeMaxMb(
            prefs.getInt(ActionConfig.KEY_DEBUG_LOG_MAX_MB, ActionConfig.DEFAULT_DEBUG_LOG_MAX_MB)
        ))
    }
    val scope = rememberCoroutineScope()
    var topbarStatusPulse by remember { mutableIntStateOf(0) }
    var consumedTopbarStatusPulse by remember { mutableIntStateOf(0) }
    var consumedTopbarEventKey by remember {
        mutableStateOf(prefs.getString("settings_topbar_consumed_event_key", null))
    }

    fun publishTopbarPublication(
        message: String,
        eventKey: String = "settings-action:${java.util.UUID.randomUUID()}",
        requestAttention: Boolean = true
    ) {
        val publication = SettingsTopbarStatusPolicy.Publication(message, eventKey, requestAttention)
        val decision = SettingsTopbarStatusPolicy.decidePublication(publication, consumedTopbarEventKey)
        if (!decision.updateMessage) return
        val cleaned = publication.message.trim().ifBlank { "等待操作" }
        feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  $cleaned"
        if (decision.pulse) {
            topbarStatusPulse++
            consumedTopbarEventKey = decision.consumedEventKey
            prefs.edit().putString("settings_topbar_consumed_event_key", consumedTopbarEventKey).apply()
        }
    }

    fun publishTopbarStatus(message: String) {
        publishTopbarPublication(message)
    }

    val controllerContext = context.applicationContext
    val imeRestartController = remember(controllerContext) {
        ShizukuImeRestartController(controllerContext) { publication ->
            publishTopbarPublication(
                publication.message,
                publication.eventKey,
                publication.requestAttention
            )
        }
    }
    DisposableEffect(imeRestartController) {
        onDispose { imeRestartController.release() }
    }
    var isActivated by remember { mutableStateOf(ActivationManager.isActivated(context)) }
    var moduleEnablement by remember {
        mutableStateOf(
            ModuleEnablementOperation.idle(
                prefs.getBoolean(ActionConfig.KEY_MODULE_USER_ENABLED, ActionConfig.DEFAULT_MODULE_USER_ENABLED)
            )
        )
    }
    val moduleUserEnabled = moduleEnablement.targetEnabled ?: moduleEnablement.effectiveEnabled
    val moduleToggleInProgress = moduleEnablement.showEdgeProgress
    var moduleToggleJob by remember { mutableStateOf<Job?>(null) }
    var softSaveJob by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                if (intent?.action != ActionConfig.ACTION_RELOAD_RESULT) return
                val requestId = intent.getStringExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ID) ?: return
                val success = intent.getBooleanExtra(ActionConfig.EXTRA_RELOAD_SUCCESS, false)
                val message = intent.getStringExtra(ActionConfig.EXTRA_RELOAD_MESSAGE)
                    ?: if (success) "输入法重载已就绪" else "输入法重载失败"
                val next = ModuleEnablementOperation.reloadResult(moduleEnablement, requestId, success, message)
                if (next === moduleEnablement) return
                moduleEnablement = next
                moduleToggleJob?.cancel()
                moduleToggleJob = null
                publishTopbarStatus(
                    if (success) {
                        if (next.effectiveEnabled) "模块效果已启用" else "模块效果已禁用"
                    } else message
                )
            }
        }
        val filter = IntentFilter(ActionConfig.ACTION_RELOAD_RESULT)
        if (Build.VERSION.SDK_INT >= 33) {
            // Result originates in the separately-UIDed injected WeType process. The unguessable
            // per-operation request id is still required before the state machine accepts it.
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    var settingsReadOnly by remember {
        mutableStateOf(
            isActivated && !NetworkAccessGuard.isAppNetworkBlocked(context) &&
                !ActivationService.hasValidatedNetwork(context)
        )
    }
    var showActivationDialog by remember { mutableStateOf(false) }
    var activationLoading by remember { mutableStateOf(false) }
    var activationMessage by remember { mutableStateOf<String?>(null) }
    var activationInput by remember { mutableStateOf("") }
    var showResetAppearanceDialog by remember { mutableStateOf(false) }
    var showActivationInfoDialog by remember { mutableStateOf(false) }
    var showPaletteStyleMenu by remember { mutableStateOf(false) }
    var showExportCategoryDialog by remember { mutableStateOf(false) }
    var showImportCategoryDialog by remember { mutableStateOf(false) }
    var showWebDavDialog by remember { mutableStateOf(false) }
    var showInterfaceEffectMenu by remember { mutableStateOf(false) }
    var interfaceEffectStrengthExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED)) }
    var clipboardHistoryEntries by remember { mutableStateOf<List<ClipboardExportEntry>>(emptyList()) }
    var clipboardHistoryBusy by remember { mutableStateOf(false) }
    val dictionaryRoot = remember(context) { WeTypeDictionaryRoot(context) }
    var dictionaryDirs by remember { mutableStateOf<List<UserDictionaryDir>>(emptyList()) }
    var dictionaryBusy by remember { mutableStateOf(false) }
    var pendingDictionaryRestore by remember { mutableStateOf<Uri?>(null) }
    var showDictionaryRestoreConfirm by remember { mutableStateOf(false) }
    var exportCategories by remember { mutableStateOf(ConfigCategory.allIds) }
    var importCategories by remember { mutableStateOf(ConfigCategory.allIds) }
    var pendingWallpaperTarget by remember { mutableStateOf(WallpaperTarget.MAIN) }
    var showLogoUrlDialog by remember { mutableStateOf(false) }
    var logoUrlInput by remember { mutableStateOf("") }
    var showWallpaperUrlDialog by remember { mutableStateOf(false) }
    var wallpaperUrlInput by remember { mutableStateOf("") }
    var wallpaperUrlTarget by remember { mutableStateOf(WallpaperTarget.MAIN) }
    var updatePrompt by remember { mutableStateOf<UpdateController.CheckResult?>(null) }
    var windowAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_WINDOW_APPEARANCE_EXPANDED)) }
    var backgroundAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_BACKGROUND_APPEARANCE_EXPANDED)) }
    var candidateAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_CANDIDATE_APPEARANCE_EXPANDED)) }
    var expandedCandidateAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_EXPANDED_CANDIDATE_APPEARANCE_EXPANDED)) }
    var popupAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_POPUP_APPEARANCE_EXPANDED)) }
    var toolbarIconAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_TOOLBAR_ICON_APPEARANCE_EXPANDED)) }
    var bottomBarAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_BOTTOM_BAR_APPEARANCE_EXPANDED)) }
    var keyToolbarAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_KEY_TOOLBAR_APPEARANCE_EXPANDED)) }
    var logoFontAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_LOGO_FONT_APPEARANCE_EXPANDED)) }
    var colorAppearanceExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_COLOR_APPEARANCE_EXPANDED)) }
    var soundFeedbackExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_SOUND_FEEDBACK_EXPANDED)) }
    var hapticFeedbackExpanded by remember { mutableStateOf(prefs.settingsExpandedOrDefault(KEY_SETTINGS_HAPTIC_FEEDBACK_EXPANDED)) }

    fun publishActivationSuccessIfTransitioned(message: String, effectiveActive: Boolean) {
        if (ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, effectiveActive)) {
            publishTopbarStatus(message.ifBlank { "激活已生效" })
        }
    }

    fun setExpandedPreference(key: String, expanded: Boolean, applyState: (Boolean) -> Unit) {
        applyState(expanded)
        prefs.edit().putBoolean(key, expanded).apply()
    }

    fun persistAppearanceExpandedStates() {
        prefs.edit()
            .putBoolean(KEY_SETTINGS_WINDOW_APPEARANCE_EXPANDED, windowAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_BACKGROUND_APPEARANCE_EXPANDED, backgroundAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_CANDIDATE_APPEARANCE_EXPANDED, candidateAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_EXPANDED_CANDIDATE_APPEARANCE_EXPANDED, expandedCandidateAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_POPUP_APPEARANCE_EXPANDED, popupAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_TOOLBAR_ICON_APPEARANCE_EXPANDED, toolbarIconAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_BOTTOM_BAR_APPEARANCE_EXPANDED, bottomBarAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_KEY_TOOLBAR_APPEARANCE_EXPANDED, keyToolbarAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_COLOR_APPEARANCE_EXPANDED, colorAppearanceExpanded)
            .putBoolean(KEY_SETTINGS_LOGO_FONT_APPEARANCE_EXPANDED, logoFontAppearanceExpanded)
            .apply()
    }

    fun collapseExpandedGroups(pageIndex: Int) {
        when (pageIndex) {
            1 -> {
                soundFeedbackExpanded = false
                hapticFeedbackExpanded = false
                prefs.edit()
                    .putBoolean(KEY_SETTINGS_SOUND_FEEDBACK_EXPANDED, false)
                    .putBoolean(KEY_SETTINGS_HAPTIC_FEEDBACK_EXPANDED, false)
                    .apply()
            }
            2 -> {
                windowAppearanceExpanded = false
                backgroundAppearanceExpanded = false
                candidateAppearanceExpanded = false
                expandedCandidateAppearanceExpanded = false
                popupAppearanceExpanded = false
                toolbarIconAppearanceExpanded = false
                bottomBarAppearanceExpanded = false
                keyToolbarAppearanceExpanded = false
                colorAppearanceExpanded = false
                logoFontAppearanceExpanded = false
                persistAppearanceExpandedStates()
            }
            3 -> {
                settingsBackgroundCardExpanded = false
                interfaceEffectStrengthExpanded = false
                experimentalFeaturesExpanded = false
                prefs.edit()
                    .putBoolean(KEY_SETTINGS_BACKGROUND_CARD_EXPANDED, false)
                    .putBoolean(KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED, false)
                    .putBoolean(KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED, false)
                    .apply()
            }
        }
    }

    fun promptActivation() {
        activationMessage = "请先激活后再修改设置"
        showActivationDialog = true
    }

    fun requireActivated(): Boolean {
        if (!isActivated) {
            promptActivation()
            publishTopbarStatus("请先激活后再修改设置")
            return false
        }
        if (settingsReadOnly) {
            publishTopbarStatus("当前无可验证网络，已保留 Hook；设置为只读")
            return false
        }
        return true
    }

    fun openUpdateUrl(updateInfo: UpdateController.UpdateInfo) {
        if (disableHotUpdate) {
            updatePrompt = null
            publishTopbarStatus("更新检查已屏蔽")
            return
        }
        val url = updateInfo.downloadUrl.trim()
        if (url.isBlank()) {
            publishTopbarStatus("更新链接为空")
            return
        }
        openExternalUrlSafely(context, url) { publishTopbarStatus("无法打开更新链接") }
    }

    fun bump(editor: SharedPreferences.Editor): SharedPreferences.Editor {
        val now = System.currentTimeMillis()
        val version = maxOf(now, prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, 0L) + 1L)
        return editor.putLong(ActionConfig.KEY_CONFIG_VERSION, version)
    }

    fun broadcast(
        action: String,
        requestId: String = "${SystemClock.elapsedRealtime()}-${java.util.UUID.randomUUID()}",
        externalRestartOwner: Boolean = false
    ): String {
        val requestedAt = SystemClock.elapsedRealtime()
        val revision = prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, -1L)
        RemoteConfigSyncCoordinator.sync(context, revision, requestId)
        val intent = Intent(action)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ID, requestId)
            .putExtra(ActionConfig.EXTRA_EXTERNAL_RESTART_OWNER, externalRestartOwner)
            .putExtra(ActionConfig.EXTRA_RELOAD_REQUEST_ELAPSED, requestedAt)
            .putExtra(
                ActionConfig.EXTRA_CONFIG_REVISION,
                revision
            )
            .putExtra(ActionConfig.EXTRA_MODULE_PACKAGE_STAMP, modulePackageStamp(context))
        ActionConfig.putConfigExtras(intent, prefs)
        ActionConfig.putPersonalizationExtras(intent, ActionConfig.personalizationPrefs(context))
        context.wetypeReloadTargetPackages().forEach { targetPackage ->
            context.sendBroadcast(Intent(intent).setPackage(targetPackage))
        }
        return requestId
    }

    fun setWallpaperLocalState(target: WallpaperTarget, enabled: Boolean, name: String) {
        when (target) {
            WallpaperTarget.MAIN -> {
                wallpaperEnabled = enabled
                wallpaperName = name
            }
            WallpaperTarget.CLIPBOARD -> {
                clipboardWallpaperEnabled = enabled
                clipboardWallpaperName = name
            }
            WallpaperTarget.EMOJI -> {
                emojiWallpaperEnabled = enabled
                emojiWallpaperName = name
            }
        }
    }

    fun wallpaperEnabledFor(target: WallpaperTarget): Boolean =
        when (target) {
            WallpaperTarget.MAIN -> wallpaperEnabled
            WallpaperTarget.CLIPBOARD -> clipboardWallpaperEnabled
            WallpaperTarget.EMOJI -> emojiWallpaperEnabled
        }

    fun wallpaperNameFor(target: WallpaperTarget): String =
        when (target) {
            WallpaperTarget.MAIN -> wallpaperName
            WallpaperTarget.CLIPBOARD -> clipboardWallpaperName
            WallpaperTarget.EMOJI -> emojiWallpaperName
        }

    fun performSettingsSave(restartIme: Boolean = false) {
        if (!requireActivated()) return
        val saved = bump(
            prefs.edit()
                .putString("debug_input", debugText)
                .putBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, swipeLabelEnabled)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, swipeTextSize)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, swipeTextSizeQwerty)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, swipeTextSizeT9)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE, swipeTextSizeStroke)
                .remove(ActionConfig.KEY_SWIPE_LABEL_OFFSET_X)
                .remove(ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y)
                .let { editor ->
                    ActionConfig.setSwipeLabelOffset(editor, true, true, ActionConfig.LABEL_LAYOUT_QWERTY, swipeOffsetQwertyUpX)
                    ActionConfig.setSwipeLabelOffset(editor, true, false, ActionConfig.LABEL_LAYOUT_QWERTY, swipeOffsetQwertyUpY)
                    ActionConfig.setSwipeLabelOffset(editor, false, true, ActionConfig.LABEL_LAYOUT_QWERTY, swipeOffsetQwertyDownX)
                    ActionConfig.setSwipeLabelOffset(editor, false, false, ActionConfig.LABEL_LAYOUT_QWERTY, swipeOffsetQwertyDownY)
                    ActionConfig.setSwipeLabelOffset(editor, true, true, ActionConfig.LABEL_LAYOUT_T9, swipeOffsetT9UpX)
                    ActionConfig.setSwipeLabelOffset(editor, true, false, ActionConfig.LABEL_LAYOUT_T9, swipeOffsetT9UpY)
                    ActionConfig.setSwipeLabelOffset(editor, false, true, ActionConfig.LABEL_LAYOUT_T9, swipeOffsetT9DownX)
                    ActionConfig.setSwipeLabelOffset(editor, false, false, ActionConfig.LABEL_LAYOUT_T9, swipeOffsetT9DownY)
                    ActionConfig.setSwipeLabelOffset(editor, true, true, ActionConfig.LABEL_LAYOUT_STROKE, swipeOffsetStrokeUpX)
                    ActionConfig.setSwipeLabelOffset(editor, true, false, ActionConfig.LABEL_LAYOUT_STROKE, swipeOffsetStrokeUpY)
                    ActionConfig.setSwipeLabelOffset(editor, false, true, ActionConfig.LABEL_LAYOUT_STROKE, swipeOffsetStrokeDownX)
                    ActionConfig.setSwipeLabelOffset(editor, false, false, ActionConfig.LABEL_LAYOUT_STROKE, swipeOffsetStrokeDownY)
                    editor
                }
                .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, swipeThresholdQwerty)
                .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY, swipeThresholdQwerty)
                .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9, swipeThresholdT9)
                .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE, swipeThresholdStroke)
                .putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, labelColorLight)
                .putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, labelColorDark)
                .putString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, upLabelColorLight)
                .putString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK, upLabelColorDark)
                .putString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, downLabelColorLight)
                .putString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK, downLabelColorDark)
                .putBoolean(ActionConfig.KEY_HAPTIC_ENABLED, hapticEnabled)
                .putInt(ActionConfig.KEY_HAPTIC_DOWN_MODE, hapticDownMode)
                .putInt(ActionConfig.KEY_HAPTIC_UP_MODE, hapticUpMode)
                .putInt(ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE, hapticDownSystemStyle)
                .putInt(ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE, hapticUpSystemStyle)
                .putInt(ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS, hapticDownDurationMs)
                .putInt(ActionConfig.KEY_HAPTIC_UP_DURATION_MS, hapticUpDurationMs)
                .putInt(ActionConfig.KEY_HAPTIC_DOWN_STRENGTH, hapticDownStrength)
                .putInt(ActionConfig.KEY_HAPTIC_UP_STRENGTH, hapticUpStrength)
                .putBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, appearanceEnabled)
                .also { editor ->
                    APPEARANCE_SECTION_GATE_KEYS.forEach { key ->
                        editor.putBoolean(key, appearanceSectionEnabled[key] ?: true)
                    }
                }
                .putInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, backgroundColorCount.coerceIn(1, 3))
                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, backgroundGradientType.coerceIn(0, 3))
                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, backgroundGradientEffect.coerceIn(0, 4))
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED, wallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME, wallpaperName)
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, clipboardWallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, clipboardWallpaperName)
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, emojiWallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, emojiWallpaperName)
                .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, miuiBottomEnabled && !oppoBottomEnabled)
                .putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, oppoBottomEnabled && !miuiBottomEnabled)
                .putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, logoHideEnabled)
                .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, forcePLogoEnabled && !logoHideEnabled && !customLogoEnabled)
                .putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, !logoHideEnabled)
                .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, systemFontEnabled && !customFontEnabled)
                .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, customFontEnabled && customFontAvailable)
                .putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, customFontName)
                .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, customLogoEnabled && customLogoAvailable)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, customLogoPath)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, customLogoName)
                .putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)
                .remove(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)
        ).commit()
        syncPersonalizationPrefs(context, prefs, appearanceEnabled)
        ActionConfig.makePrefsReadable(context)
        broadcast(if (restartIme) ActionConfig.ACTION_RESTART_IME else ActionConfig.ACTION_RELOAD)
        publishTopbarStatus(
            if (saved) {
                if (restartIme) "已保存并请求重载输入法" else "已保存并通知输入法刷新"
            } else {
                "保存失败"
            }
        )
    }

    fun saveSettings(restartIme: Boolean = false) {
        if (restartIme) {
            softSaveJob?.cancel()
            softSaveJob = null
            performSettingsSave(true)
            return
        }
        softSaveJob?.cancel()
        softSaveJob = scope.launch {
            delay(16L)
            performSettingsSave(false)
            softSaveJob = null
        }
    }

    fun saveAppearanceRuntimeSettings() {
        if (!requireActivated()) return
        softSaveJob?.cancel()
        softSaveJob = null
        val saved = bump(
            prefs.edit()
                .putBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, appearanceEnabled)
                .also { editor ->
                    APPEARANCE_SECTION_GATE_KEYS.forEach { key ->
                        editor.putBoolean(key, appearanceSectionEnabled[key] ?: true)
                    }
                }
                .putInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, backgroundColorCount.coerceIn(1, 3))
                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, backgroundGradientType.coerceIn(0, 3))
                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, backgroundGradientEffect.coerceIn(0, 4))
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED, wallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME, wallpaperName)
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, clipboardWallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, clipboardWallpaperName)
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, emojiWallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, emojiWallpaperName)
                .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, miuiBottomEnabled && !oppoBottomEnabled)
                .putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, oppoBottomEnabled && !miuiBottomEnabled)
                .putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, logoHideEnabled)
                .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, forcePLogoEnabled && !logoHideEnabled && !customLogoEnabled)
                .putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, !logoHideEnabled)
                .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, systemFontEnabled && !customFontEnabled)
                .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, customFontEnabled && customFontAvailable)
                .putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, customFontName)
                .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, customLogoEnabled && customLogoAvailable)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, customLogoPath)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, customLogoName)
                .putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)
                .remove(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)
        ).commit()
        syncPersonalizationPrefs(context, prefs, appearanceEnabled)
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        if (!saved) publishTopbarStatus("外观设置保存失败")
    }

    fun setAppearanceSectionEnabled(key: String, enabled: Boolean) {
        if (appearanceSectionEnabled[key] == enabled) return
        appearanceSectionEnabled[key] = enabled
        saveAppearanceRuntimeSettings()
    }

    fun applyLogoModeSelection(targetMode: Int) {
        val normalizedMode = targetMode.takeIf { it in -1..2 } ?: -1
        logoHideEnabled = normalizedMode == 0
        forcePLogoEnabled = normalizedMode == 1
        customLogoEnabled = normalizedMode == 2 && customLogoAvailable
        saveAppearanceRuntimeSettings()
    }

    fun applyAndReloadIme() {
        // Always send the authenticated in-process reload first. This path requires neither Root
        // nor Shizuku and refreshes config before any optional process-level restart.
        saveSettings(true)
        val currentImeId = runCatching {
            android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.DEFAULT_INPUT_METHOD
            ).orEmpty()
        }.getOrDefault("")
        // Controller owns the observable Root-first attempt and uses Shizuku only after Root
        // reports unavailable/failure. It never reports missing Shizuku after Root success.
        imeRestartController.restart(currentImeId, confirmed = true, allowShizukuFallback = true)
    }

    fun swipeThresholdsAreDirty(): Boolean =
        swipeThresholdQwerty != publishedSwipeThresholdQwerty ||
            swipeThresholdT9 != publishedSwipeThresholdT9 ||
            swipeThresholdStroke != publishedSwipeThresholdStroke

    fun publishSwipeThresholdsIfDirty() {
        if (!swipeThresholdsAreDirty()) return
        saveSettings(false)
        publishedSwipeThresholdQwerty = swipeThresholdQwerty
        publishedSwipeThresholdT9 = swipeThresholdT9
        publishedSwipeThresholdStroke = swipeThresholdStroke
    }

    LaunchedEffect(swipeThresholdAutosaveRevision) {
        if (swipeThresholdAutosaveRevision == 0) return@LaunchedEffect
        delay(500L)
        publishSwipeThresholdsIfDirty()
    }

    DisposableEffect(Unit) {
        onDispose { publishSwipeThresholdsIfDirty() }
    }

    fun resetAllSettings() {
        if (!requireActivated()) return
        applyFactoryDefaults(prefs)
        moduleEnablement = ModuleEnablementOperation.idle(ActionConfig.DEFAULT_MODULE_USER_ENABLED)
        actionResetToken++
        appearanceResetToken++
        syncPersonalizationPrefs(
            context,
            prefs,
            ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
        )
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        publishTopbarStatus("已重置全部设置")
        (context as? Activity)?.recreate()
    }

    fun loadPackagedDefaults() {
        if (!requireActivated()) return
        publishTopbarStatus("正在现场读取当前微信输入法包体默认参数")
        scope.launch {
            when (val result = HostRuntimeDefaultsClient.request(context)) {
                is HostRuntimeDefaultsResult.Failure -> publishTopbarStatus(result.reason)
                is HostRuntimeDefaultsResult.Success -> {
                    val defaults = result.defaults
                    val editor = prefs.edit()
                    defaults.keySet().forEach { key ->
                        if (key != "host_package" && key != "host_version") {
                            editor.putInt(key, defaults.getInt(key))
                        }
                    }
                    if (!editor.commit()) {
                        publishTopbarStatus("宿主默认参数保存失败")
                        return@launch
                    }
                    actionResetToken++
                    appearanceResetToken++
                    syncPersonalizationPrefs(
                        context,
                        prefs,
                        appearanceEnabled,
                    )
                    ActionConfig.makePrefsReadable(context)
                    broadcast(ActionConfig.ACTION_RELOAD)
                    val hostVersion = defaults.getString("host_version").orEmpty()
                    publishTopbarStatus(
                        "已现场读取微信输入法${hostVersion.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()}包体默认参数"
                    )
                    (context as? Activity)?.recreate()
                }
            }
        }
    }

    fun resetActions() {
        if (!requireActivated()) return
        val editor = prefs.edit()
        ActionConfig.DEFAULT_KEYS.forEach { key ->
            editor.putString(key[0], ActionConfig.defaultAction(key[0]))
        }
        // Apply factory-only down defaults (S2_key_z, S3_key_z → selectall).
        // Ordinary installs are never migrated; only explicit reset applies these.
        ActionConfig.DEFAULT_KEYS.forEach { key ->
            val keyId = key[0]
            if (ActionConfig.hasFactoryDownDefault(keyId)) {
                editor.putString(ActionConfig.keyDownModeKey(keyId), ActionConfig.UP_MODE_ACTION)
                editor.putString(ActionConfig.keyDownValueKey(keyId), ActionConfig.factoryDownAction(keyId))
            }
        }
        // Clear all per-direction label overrides and hidden flags.
        ActionConfig.DEFAULT_KEYS.forEach { key ->
            editor.remove(ActionConfig.keyLabelOverrideKey(key[0], true))
            editor.remove(ActionConfig.keyLabelOverrideKey(key[0], false))
            editor.remove(ActionConfig.keyLabelHiddenKey(key[0], true))
            editor.remove(ActionConfig.keyLabelHiddenKey(key[0], false))
        }
        bump(editor).commit()
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        actionResetToken++
        publishTopbarStatus("已重置快捷操作")
    }

    fun saveAction(keyId: String, action: String) {
        if (!requireActivated()) return
        val saved = bump(prefs.edit().putString(keyId, action)).commit()
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        publishTopbarStatus(if (saved) "已保存快捷操作" else "保存失败")
    }

    fun resetSwipeLabels() {
        if (!requireActivated()) return
        swipeLabelEnabled = ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED
        swipeTextSize = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        swipeTextSizeQwerty = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        swipeTextSizeT9 = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        swipeTextSizeStroke = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        swipeOffsetQwertyUpX = 0
        swipeOffsetQwertyUpY = 0
        swipeOffsetQwertyDownX = 0
        swipeOffsetQwertyDownY = 0
        swipeOffsetT9UpX = 0
        swipeOffsetT9UpY = 0
        swipeOffsetT9DownX = 0
        swipeOffsetT9DownY = 0
        swipeOffsetStrokeUpX = 0
        swipeOffsetStrokeUpY = 0
        swipeOffsetStrokeDownX = 0
        swipeOffsetStrokeDownY = 0
        labelColorLight = ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT
        labelColorDark = ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK
        upLabelColorLight = ActionConfig.DEFAULT_UP_SWIPE_LABEL_COLOR_LIGHT
        upLabelColorDark = ActionConfig.DEFAULT_UP_SWIPE_LABEL_COLOR_DARK
        downLabelColorLight = ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_COLOR_LIGHT
        downLabelColorDark = ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_COLOR_DARK
        saveSettings(false)
    }

    fun resetQwertyUpSymbols() {
        if (!requireActivated()) return
        val editor = prefs.edit()
        ActionConfig.DEFAULT_QWERTY_UP_SYMBOLS.forEach { item ->
            editor.remove(ActionConfig.qwertyUpSymbolKey(item[0]))
            editor.remove(ActionConfig.keyUpModeKey(item[0]))
            editor.remove(ActionConfig.keyUpValueKey(item[0]))
        }
        val saved = bump(editor).commit()
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        actionResetToken++
        publishTopbarStatus(if (saved) "已重置上滑符号" else "保存失败")
    }

    fun resetHaptics() {
        if (!requireActivated()) return
        hapticEnabled = ActionConfig.DEFAULT_HAPTIC_ENABLED
        hapticDownMode = ActionConfig.DEFAULT_HAPTIC_DOWN_MODE
        hapticUpMode = ActionConfig.DEFAULT_HAPTIC_UP_MODE
        hapticDownSystemStyle = ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE
        hapticUpSystemStyle = ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE
        hapticDownDurationMs = ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS
        hapticUpDurationMs = ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS
        hapticDownStrength = ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH
        hapticUpStrength = ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH
        val editor = prefs.edit()
        HapticFeedbackSlot.values().forEach { slot ->
            editor.remove(slot.typeKey())
                .remove(slot.typeKey(true))
                .remove(slot.typeKey(false))
                .remove(slot.systemStyleKey())
                .remove(slot.systemStyleKey(true))
                .remove(slot.systemStyleKey(false))
                .remove(slot.stageModeKey())
                .remove(slot.curveKey())
                .remove(slot.curveKey(true))
                .remove(slot.curveKey(false))
                .remove(slot.durationKey())
                .remove(slot.durationKey(true))
                .remove(slot.durationKey(false))
                .remove(slot.strengthKey())
                .remove(slot.strengthKey(true))
                .remove(slot.strengthKey(false))
        }
        editor.commit()
        saveSettings(false)
    }

    fun setLauncherIconVisible(show: Boolean) {
        if (!requireActivated()) return
        showLauncherIcon = show
        prefs.edit().putBoolean("show_launcher_icon", show).commit()
        val state = if (show) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, "${context.packageName}.LauncherAlias"),
            state,
            PackageManager.DONT_KILL_APP
        )
        publishTopbarStatus(if (show) "图标已显示" else "图标已隐藏")
    }

    fun setSilentBackgroundEnabled(enabled: Boolean) {
        if (SilentBackgroundPreference.read(prefs) == enabled) return
        val saved = SilentBackgroundPreference.write(prefs, enabled)
        if (saved) {
            silentBackgroundEnabled = enabled
            (context as? SettingsActivity)?.syncSilentBackgroundTaskVisibility(enabled)
            ActionConfig.makePrefsReadable(context)
            broadcast(ActionConfig.ACTION_RELOAD)
        }
        publishTopbarStatus(
            if (!saved) "静默后台保存失败"
            else if (enabled) "静默后台已开启"
            else "静默后台已关闭"
        )
    }

    fun setModuleUserEnabled(enabled: Boolean): Boolean {
        if (!isActivated) {
            promptActivation()
            publishTopbarStatus("请先激活后再启用模块")
            return false
        }
        if (moduleEnablement.running || moduleToggleJob?.isActive == true) {
            publishTopbarPublication("模块开关处理中…", eventKey = "module-toggle:busy", requestAttention = false)
            return false
        }
        moduleEnablement = ModuleEnablementOperation.begin(moduleEnablement, enabled)
        publishTopbarPublication(
            if (enabled) "正在启用模块效果…" else "正在禁用模块效果…",
            eventKey = "module-toggle:${SystemClock.uptimeMillis()}",
            requestAttention = true
        )
        moduleToggleJob = scope.launch {
            val saved = runCatching {
                withContext(Dispatchers.IO) {
                    val committed = bump(prefs.edit().putBoolean(ActionConfig.KEY_MODULE_USER_ENABLED, enabled)).commit()
                    if (committed) {
                        ActivationService.syncActivationToHookConfig(context, isActivated)
                        ActionConfig.makePrefsReadable(context)
                    }
                    committed
                }
            }.getOrDefault(false)
            if (!saved) {
                moduleEnablement = ModuleEnablementOperation.persistenceFailed(moduleEnablement, "模块开关保存失败")
                publishTopbarStatus("模块开关保存失败")
                return@launch
            }
            val requestId = "${SystemClock.elapsedRealtime()}-${java.util.UUID.randomUUID()}"
            moduleEnablement = ModuleEnablementOperation.awaitingReload(moduleEnablement, requestId)
            // The live injected process owns only immediate gate closure/restoration. Root/Shizuku
            // is the single process-restart owner for this operation, avoiding competing kills.
            broadcast(ActionConfig.ACTION_RESTART_IME, requestId, externalRestartOwner = true)
            val currentImeId = runCatching {
                android.provider.Settings.Secure.getString(
                    context.contentResolver,
                    android.provider.Settings.Secure.DEFAULT_INPUT_METHOD
                ).orEmpty()
            }.getOrDefault("")
            // Broadcast closes gates/restores owned mutations in the live process immediately.
            // Root then force-stops WeType; Shizuku is consulted only if Root fails. Neither
            // transport dispatch is completion: the matching new-process/config ACK below is.
            imeRestartController.restart(
                currentImeId = currentImeId,
                confirmed = true,
                allowShizukuFallback = true,
                requestId = requestId
            )
            // Failure boundary only: success is never inferred from elapsed time. The injected
            // process must ACK after config application or its restarted onStartInputView.
            delay(MODULE_RELOAD_RESULT_TIMEOUT_MS)
            if (moduleEnablement.phase == ModuleEnablementOperation.Phase.AwaitingReload &&
                moduleEnablement.requestId == requestId
            ) {
                moduleEnablement = ModuleEnablementOperation.reloadResult(
                    moduleEnablement,
                    requestId,
                    success = false,
                    message = "未观测到输入法重载完成，请打开微信输入法后重试"
                )
                publishTopbarStatus("未观测到输入法重载完成，请打开微信输入法后重试")
            }
        }
        return true
    }

    fun refreshLocalStateFromPrefs() {
        swipeLabelEnabled = prefs.getBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED)
        swipeTextSize = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
        swipeTextSizeQwerty = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, swipeTextSize)
        swipeTextSizeT9 = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, swipeTextSize)
        swipeTextSizeStroke = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE, swipeTextSize)
        swipeOffsetQwertyUpX = readSwipeLabelOffsetPref(prefs, true, true, ActionConfig.LABEL_LAYOUT_QWERTY)
        swipeOffsetQwertyUpY = readSwipeLabelOffsetPref(prefs, true, false, ActionConfig.LABEL_LAYOUT_QWERTY)
        swipeOffsetQwertyDownX = readSwipeLabelOffsetPref(prefs, false, true, ActionConfig.LABEL_LAYOUT_QWERTY)
        swipeOffsetQwertyDownY = readSwipeLabelOffsetPref(prefs, false, false, ActionConfig.LABEL_LAYOUT_QWERTY)
        swipeOffsetT9UpX = readSwipeLabelOffsetPref(prefs, true, true, ActionConfig.LABEL_LAYOUT_T9)
        swipeOffsetT9UpY = readSwipeLabelOffsetPref(prefs, true, false, ActionConfig.LABEL_LAYOUT_T9)
        swipeOffsetT9DownX = readSwipeLabelOffsetPref(prefs, false, true, ActionConfig.LABEL_LAYOUT_T9)
        swipeOffsetT9DownY = readSwipeLabelOffsetPref(prefs, false, false, ActionConfig.LABEL_LAYOUT_T9)
        swipeOffsetStrokeUpX = readSwipeLabelOffsetPref(prefs, true, true, ActionConfig.LABEL_LAYOUT_STROKE)
        swipeOffsetStrokeUpY = readSwipeLabelOffsetPref(prefs, true, false, ActionConfig.LABEL_LAYOUT_STROKE)
        swipeOffsetStrokeDownX = readSwipeLabelOffsetPref(prefs, false, true, ActionConfig.LABEL_LAYOUT_STROKE)
        swipeOffsetStrokeDownY = readSwipeLabelOffsetPref(prefs, false, false, ActionConfig.LABEL_LAYOUT_STROKE)
        val legacySwipeThreshold = prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
            .coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP)
        swipeThresholdQwerty = prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY, legacySwipeThreshold)
            .coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP)
        swipeThresholdT9 = prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9, legacySwipeThreshold)
            .coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP)
        swipeThresholdStroke = prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE, legacySwipeThreshold)
            .coerceIn(ActionConfig.MIN_SWIPE_THRESHOLD_DP, ActionConfig.MAX_SWIPE_THRESHOLD_DP)
        labelColorLight = prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT
        labelColorDark = prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK
        upLabelColorLight = prefs.getString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, labelColorLight) ?: labelColorLight
        upLabelColorDark = prefs.getString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK, labelColorDark) ?: labelColorDark
        downLabelColorLight = prefs.getString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, labelColorLight) ?: labelColorLight
        downLabelColorDark = prefs.getString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK, labelColorDark) ?: labelColorDark
        hapticEnabled = prefs.getBoolean(ActionConfig.KEY_HAPTIC_ENABLED, ActionConfig.DEFAULT_HAPTIC_ENABLED)
        hapticDownMode = prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_MODE, ActionConfig.DEFAULT_HAPTIC_DOWN_MODE)
        hapticUpMode = prefs.getInt(ActionConfig.KEY_HAPTIC_UP_MODE, ActionConfig.DEFAULT_HAPTIC_UP_MODE)
        hapticDownSystemStyle = prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE)
        hapticUpSystemStyle = prefs.getInt(ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE)
        hapticDownDurationMs = prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS)
        hapticUpDurationMs = prefs.getInt(ActionConfig.KEY_HAPTIC_UP_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS)
        hapticDownStrength = prefs.getInt(ActionConfig.KEY_HAPTIC_DOWN_STRENGTH, ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH)
        hapticUpStrength = prefs.getInt(ActionConfig.KEY_HAPTIC_UP_STRENGTH, ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH)
        appearanceEnabled = readAppearanceEnabled(context, prefs)
        backgroundColorCount = prefs.getInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, ActionConfig.DEFAULT_UI_BG_COLOR_COUNT).coerceIn(1, 3)
        backgroundGradientType = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, ActionConfig.DEFAULT_UI_BG_GRADIENT_TYPE).coerceIn(0, 3)
        backgroundGradientEffect = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, ActionConfig.DEFAULT_UI_BG_GRADIENT_EFFECT).coerceIn(0, 4)
        logoHideEnabled = prefs.getBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED)
        val reloadedCustomLogoPath = prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH
        val reloadedCustomLogoAvailable = reloadedCustomLogoPath.isNotBlank() && File(reloadedCustomLogoPath).isFile
        val reloadedCustomLogoEnabled = prefs.getBoolean(
            ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED,
            ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED
        ) && reloadedCustomLogoAvailable
        forcePLogoEnabled = prefs.getBoolean(
            ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED,
            ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED
        ) && !logoHideEnabled && !reloadedCustomLogoEnabled
        customFontEnabled = prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED)
        systemFontEnabled = prefs.getBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED) && !customFontEnabled
        customFontName = prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME
        customFontPath = prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH
        customLogoEnabled = reloadedCustomLogoEnabled
        customLogoPath = reloadedCustomLogoPath
        customLogoName = prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME
        wallpaperEnabled = prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED)
        wallpaperName = prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME
        clipboardWallpaperEnabled = prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED)
        clipboardWallpaperName = prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME
        emojiWallpaperEnabled = prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED)
        emojiWallpaperName = prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME
        miuiBottomEnabled = prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED)
        oppoBottomEnabled = prefs.getBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED) && !miuiBottomEnabled
        moduleEnablement = ModuleEnablementOperation.idle(
            prefs.getBoolean(ActionConfig.KEY_MODULE_USER_ENABLED, ActionConfig.DEFAULT_MODULE_USER_ENABLED)
        )
        showLauncherIcon = prefs.getBoolean("show_launcher_icon", true)
        silentBackgroundEnabled = SilentBackgroundPreference.read(prefs)
        settingsColorSpec = prefs.getInt("settings_color_spec", 1).coerceIn(0, 1)
        settingsPaletteStyle = prefs.getInt("settings_palette_style", 0).coerceIn(0, 8)
        settingsUiEngine = prefs.getInt("settings_ui_engine", 0).coerceIn(0, 1)
        settingsThemeMode = prefs.getInt(KEY_SETTINGS_THEME_MODE, SETTINGS_THEME_MODE_SYSTEM)
            .coerceIn(SETTINGS_THEME_MODE_SYSTEM, SETTINGS_THEME_MODE_DARK)
        settingsRenderQuality = prefs.getInt(KEY_SETTINGS_RENDER_QUALITY, 1).coerceIn(0, 2)
        settingsMotionSpeed = prefs.getInt(KEY_SETTINGS_MOTION_SPEED, 1).coerceIn(0, 2)
        settingsBackgroundPath = prefs.getString("settings_page_background_path", "").orEmpty()
        settingsBackgroundName = prefs.getString("settings_page_background_name", "").orEmpty()
        settingsBackgroundScaleMode = sanitizeSettingsBackgroundScaleMode(
            prefs.getInt(KEY_SETTINGS_BACKGROUND_SCALE_MODE, DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE)
        )
        settingsCardBlurPercent = readAndMigrateSettingsCardBlurPercent(prefs)
        settingsBottomBarEffect = migrateAndPersistSettingsMaterialSettings(prefs)
        settingsBackgroundBlurAmount = SettingsBackgroundSamplingPolicy.sanitizeBlurPercent(
            prefs.getInt(
                KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT,
                SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT
            )
        )
        settingsBackgroundBrightness = prefs.getInt(KEY_SETTINGS_BACKGROUND_BRIGHTNESS, 50).coerceIn(0, 100)
        debugText = prefs.getString("debug_input", "") ?: ""
        debugLogEnabled = prefs.getBoolean(ActionConfig.KEY_DEBUG_LOG_ENABLED, ActionConfig.DEFAULT_DEBUG_LOG_ENABLED)
        actionResetToken++
        appearanceResetToken++
    }

    fun applyImportedConfig() {
        bump(prefs.edit()).commit()
        refreshLocalStateFromPrefs()
        interfaceEffectStrengthExpanded = prefs.settingsExpandedOrDefault(KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED)
        val importedAppearance = readAppearanceEnabled(context, prefs)
        syncPersonalizationPrefs(context, prefs, importedAppearance)
        isActivated = ActivationManager.isActivated(context)
        ActivationService.syncActivationToHookConfig(context, isActivated)
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
    }

    fun applyWallpaperImport(target: WallpaperTarget, copied: Pair<String, String>) {
        setWallpaperLocalState(target, true, copied.first)
        val saved = prefs.edit()
            .putBoolean(target.enabledKey, true)
            .putString(target.pathKey, copied.second)
            .putString(target.nameKey, copied.first)
            .commit()
        if (saved) {
            saveAppearanceRuntimeSettings()
            publishTopbarStatus("已导入${target.title}壁纸：${copied.first}")
        }
    }

    fun clearWallpaper(target: WallpaperTarget) {
        if (!requireActivated()) return
        setWallpaperLocalState(target, false, target.defaultName)
        prefs.edit()
            .putBoolean(target.enabledKey, false)
            .putString(target.pathKey, target.defaultPath)
            .putString(target.nameKey, target.defaultName)
            .commit()
        saveAppearanceRuntimeSettings()
    }

    val clipboardHistoryExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val payload = ClipboardPrivacyExport.toJson(clipboardHistoryEntries)
        val ok = runCatching {
            context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(payload) }
            true
        }.getOrDefault(false)
        publishTopbarStatus(if (ok) "完整剪贴板历史已导出" else "完整剪贴板历史导出失败")
    }

    val dictionaryReadableExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        dictionaryBusy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { dictionaryRoot.exportReadable(dictionaryDirs, uri, deduplicate = true) }
            dictionaryBusy = false
            publishTopbarStatus(if (ok) "Root 词库可读文本已导出" else "Root 词库导出失败")
        }
    }

    val dictionaryRawBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        dictionaryBusy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { dictionaryRoot.createRawBackup(dictionaryDirs, uri) }
            dictionaryBusy = false
            publishTopbarStatus(if (ok) "Root 词库备份已创建" else "Root 词库备份失败")
        }
    }

    val dictionaryRestoreRollbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { rollbackUri: Uri? ->
        val source = pendingDictionaryRestore
        if (rollbackUri == null || source == null) return@rememberLauncherForActivityResult
        pendingDictionaryRestore = null
        dictionaryBusy = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { dictionaryRoot.restoreRawBackup(source, rollbackUri) }
            dictionaryBusy = false
            publishTopbarStatus(if (ok) "Root 词库已恢复，请重新打开微信输入法" else "Root 词库恢复失败，未应用或已回滚")
        }
    }

    val dictionaryRestorePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingDictionaryRestore = uri
            showDictionaryRestoreConfirm = true
        }
    }

    val exportConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val ok = exportConfigToUri(context, uri, exportCategories)
        publishTopbarStatus(if (ok) "配置已导出" else "配置导出失败")
    }

    val importConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val ok = importConfigFromUri(context, uri, importCategories)
        if (ok) {
            applyImportedConfig()
        }
        publishTopbarStatus(if (ok) "配置已导入并应用" else "配置导入失败")
    }

    val settingsBackgroundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val copied = copySettingsBackgroundToInternalStorage(context, uri)
        if (copied == null) {
            publishTopbarStatus("设置页背景导入失败")
            return@rememberLauncherForActivityResult
        }
        settingsBackgroundName = copied.first
        settingsBackgroundPath = copied.second
        prefs.edit()
            .putString("settings_page_background_name", copied.first)
            .putString("settings_page_background_path", copied.second)
            .commit()
        publishTopbarStatus("已导入设置页背景：${copied.first}")
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val copied = copyCustomFontToInternalStorage(context, uri)
        if (copied == null) {
            publishTopbarStatus("字体文件导入失败")
            return@rememberLauncherForActivityResult
        }
        customFontName = copied.first
        customFontPath = copied.second
        customFontEnabled = true
        systemFontEnabled = false
        val saved = prefs.edit()
            .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, true)
            .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, false)
            .putString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, copied.second)
            .putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, copied.first)
            .commit()
        if (saved) {
            saveSettings(false)
            publishTopbarStatus("已导入字体：${copied.first}")
        }
    }


    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val target = pendingWallpaperTarget
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                copyWallpaperToInternalStorage(context, uri, target)
            }
            if (copied == null) {
                publishTopbarStatus("壁纸导入失败，请选择 png/jpg/webp/gif")
                return@launch
            }
            applyWallpaperImport(target, copied)
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val copied = copyToolbarLogoToInternalStorage(context, uri)
        if (copied == null) {
            publishTopbarStatus("Logo 导入失败")
            return@rememberLauncherForActivityResult
        }
        customLogoName = copied.first
        customLogoPath = copied.second
        applyLogoModeSelection(2)
        publishTopbarStatus("已导入 Logo：${copied.first}")
    }

    val soundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val slot = pendingSoundSlot
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                copyCustomSoundToInternalStorage(context, uri, slot)
            }
            if (copied == null) {
                publishTopbarStatus("音效导入失败，请选择 2MB 内的 wav/ogg/mp3/m4a/aac/flac")
                return@launch
            }
            val saved = prefs.edit()
                .putBoolean(slot.enabledKey(), true)
                .putString(slot.pathKey(), copied.second)
                .putString(slot.nameKey(), copied.first)
                .commit()
            if (saved) {
                saveSettings(false)
                actionResetToken++
                publishTopbarStatus("已导入${slot.title}音效：${copied.first}")
            }
        }
    }

    fun importLogoFromUrl(url: String) {
        if (!requireActivated()) return
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                copyToolbarLogoFromUrl(context, url)
            }
            if (copied == null) {
                publishTopbarStatus("Logo URL 导入失败")
                return@launch
            }
            customLogoName = copied.first
            customLogoPath = copied.second
            applyLogoModeSelection(2)
            publishTopbarStatus("已导入 Logo：${copied.first}")
        }
    }

    fun importWallpaperFromUrl(target: WallpaperTarget, url: String) {
        if (!requireActivated()) return
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                copyWallpaperFromUrl(context, url, target)
            }
            if (copied == null) {
                publishTopbarStatus("${target.title}壁纸 URL 导入失败")
                return@launch
            }
            applyWallpaperImport(target, copied)
        }
    }

    LaunchedEffect(Unit) {
        val wasActivated = ActivationManager.isActivated(context)
        ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, wasActivated)
        activationLoading = true
        val result = if (wasActivated) {
            ActivationManager.verifyStoredActivation(context, force = true)
        } else {
            ActivationManager.autoActivateByDeviceId(context)
        }
        activationLoading = false
        settingsReadOnly = ActivationManager.isActivated(context) &&
            !NetworkAccessGuard.isAppNetworkBlocked(context) &&
            !ActivationService.hasValidatedNetwork(context)
        when (result) {
            is ActivationManager.ActivationResult.Success -> {
                isActivated = ActivationManager.isActivated(context)
                ActivationService.makePrefsReadable(context)
                ActivationService.syncActivationToHookConfig(context, isActivated)
                broadcast(ActionConfig.ACTION_RELOAD)
                publishActivationSuccessIfTransitioned(result.message, isActivated)
            }
            is ActivationManager.ActivationResult.Invalid -> {
                isActivated = false
                ActivationService.syncActivationToHookConfig(context, false)
                broadcast(ActionConfig.ACTION_RELOAD)
                if (wasActivated) {
                    activationMessage = "❌ ${result.message}"
                    publishTopbarStatus(result.message)
                }
                ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, false)
            }
            is ActivationManager.ActivationResult.InvalidFormat -> {
                isActivated = false
                ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, false)
            }
            is ActivationManager.ActivationResult.Error -> {
                isActivated = wasActivated
                ActivationService.syncActivationToHookConfig(context, wasActivated)
                broadcast(ActionConfig.ACTION_RELOAD)
                if (wasActivated) {
                    activationMessage = "❌ ${result.message}"
                    publishTopbarStatus(result.message)
                }
                ActivationSuccessNotificationPolicy.recordEffectiveState(prefs, false)
            }
        }
    }

    LaunchedEffect(silentBackgroundEnabled, disableHotUpdate) {
        if (disableHotUpdate) {
            updatePrompt = null
            return@LaunchedEffect
        }
        if (silentBackgroundEnabled && !disableHotUpdate) {
            when (val result = UpdateController.checkForUpdate(context)) {
                is UpdateController.CheckResult.ForceUpdate,
                is UpdateController.CheckResult.OptionalUpdate -> updatePrompt = result
                else -> Unit
            }
        }
    }

    if (showLogoUrlDialog) {
        AlertDialog(
            onDismissRequest = { showLogoUrlDialog = false },
            title = { M3Text("从 URL 导入 Logo", colors.onSurface, 18, FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = logoUrlInput,
                    onValueChange = { logoUrlInput = it },
                    singleLine = true,
                    placeholder = { M3Text("https://example.com/logo.png", colors.onSurfaceVariant, 14) }
                )
            },
            confirmButton = {
                TextButton("导入", colors) {
                    val url = logoUrlInput.trim()
                    showLogoUrlDialog = false
                    if (url.isNotBlank()) importLogoFromUrl(url)
                }
            },
            dismissButton = { TextButton("取消", colors) { showLogoUrlDialog = false } },
            containerColor = colors.surface,
            shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
        )
    }

    if (showWallpaperUrlDialog) {
        AlertDialog(
            onDismissRequest = { showWallpaperUrlDialog = false },
            title = { M3Text("从 URL 导入${wallpaperUrlTarget.title}壁纸", colors.onSurface, 18, FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = wallpaperUrlInput,
                    onValueChange = { wallpaperUrlInput = it },
                    singleLine = true,
                    placeholder = { M3Text("https://example.com/wallpaper.gif", colors.onSurfaceVariant, 14) }
                )
            },
            confirmButton = {
                TextButton("导入", colors) {
                    val url = wallpaperUrlInput.trim()
                    val target = wallpaperUrlTarget
                    showWallpaperUrlDialog = false
                    if (url.isNotBlank()) importWallpaperFromUrl(target, url)
                }
            },
            dismissButton = { TextButton("取消", colors) { showWallpaperUrlDialog = false } },
            containerColor = colors.surface,
            shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
        )
    }

    updatePrompt.takeUnless { disableHotUpdate }?.let { prompt ->
        val forceUpdate = prompt is UpdateController.CheckResult.ForceUpdate
        val updateInfo = when (prompt) {
            is UpdateController.CheckResult.ForceUpdate -> prompt.updateInfo
            is UpdateController.CheckResult.OptionalUpdate -> prompt.updateInfo
            else -> return@let
        }
        UpdateDialog(
            colors = colors,
            forceUpdate = forceUpdate,
            currentVersionName = UpdateController.currentVersionName(context),
            currentVersionCode = UpdateController.currentVersionCode(context),
            updateInfo = updateInfo,
            onDismiss = {
                if (!forceUpdate) updatePrompt = null
            },
            onUpdate = {
                openUpdateUrl(updateInfo)
                if (!forceUpdate) updatePrompt = null
            }
        )
    }

    val settingsBackdrop = requireNotNull(LocalSettingsBackdrop.current) {
        "settings clean backdrop must be provided above composed settings content"
    }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // The coordinated page background is rendered exactly once by WeTyperSettingsApp.
            // This content root stays transparent so it cannot add a second tint/blur/material
            // pass over the raw wallpaper before cards and dialogs sample the shared backdrop.
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (settingsReadOnly) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .settingsSceneMaterial(
                        SettingsSurfaceMaterialPolicy.Scene.OperationFeedback,
                        colors.primaryContainer,
                        SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current),
                        modifierFallbackAlpha = 0.92f
                    ),
                color = Color.Transparent,
                shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
            ) {
                M3Text(
                    "当前无可验证网络：保留现有 Hook，设置只读",
                    colors.onPrimaryContainer,
                    13,
                    FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    maxLines = 2
                )
            }
        }
        val availableWidthDp = maxWidth.value.roundToInt()
        val availableHeightDp = maxHeight.value.roundToInt()
        val responsiveTwoPane = SettingsTabletLayoutPolicy.usesTwoPane(availableWidthDp, availableHeightDp)
        // Appearance cards need the requested symmetric landscape pairing even on phones whose
        // usable width falls just below the general tablet threshold after system insets/scaling.
        val appearanceTwoPane = responsiveTwoPane ||
            SettingsTabletLayoutPolicy.usesAppearanceLandscapePair(availableWidthDp, availableHeightDp)
        val contentWidth = SettingsTabletLayoutPolicy.contentWidthDp(availableWidthDp).dp
        val headerWidth = SettingsTabletLayoutPolicy.headerWidthDp(availableWidthDp).dp
        val readingContentWidth = if (responsiveTwoPane) contentWidth else SettingsTabletLayoutPolicy.readingContentWidthDp(availableWidthDp).dp
        val bottomBarWidth = SettingsTabletLayoutPolicy.bottomBarWidthDp(availableWidthDp).dp
        val motionSpeed = LocalSettingsMotionSpeed.current
        // LazyListState's saver preserves the exact page scroll anchor while an external Logo
        // picker or configuration subpage temporarily stops/recreates this activity.
        val listState = rememberSaveable(saver = androidx.compose.foundation.lazy.LazyListState.Saver) {
            androidx.compose.foundation.lazy.LazyListState()
        }
        val searchAnchorRequesters = remember { mutableMapOf<String, BringIntoViewRequester>() }
        val searchAnchorPositions = remember { mutableStateMapOf<String, Float>() }
        fun clearSearchHighlight() {
            searchHighlightAnchor = null
            searchHighlightVisible = false
        }
        fun requestSearchHighlight(target: SettingsSearchIndexPolicy.NavigationTarget) {
            clearSearchHighlight()
            pendingSearchTarget = target
            searchFocusRevision++
        }
        val reduceMotion = motionSpeed == 0
        fun Modifier.searchCardAnchor(anchor: String): Modifier = this
            .bringIntoViewRequester(searchAnchorRequesters.getOrPut(anchor) { BringIntoViewRequester() })
            .onGloballyPositioned { coordinates ->
                searchAnchorPositions[anchor] = coordinates.positionInRoot().y
            }
        fun Modifier.searchHighlight(anchor: String): Modifier = this.then(
            if (searchHighlightAnchor == anchor) {
                Modifier.searchTargetHighlight(colors, searchHighlightVisible, searchHighlightRevision, reduceMotion)
            } else Modifier
        )
        LaunchedEffect(searchHighlightAnchor, searchHighlightRevision) {
            val anchor = searchHighlightAnchor ?: return@LaunchedEffect
            searchHighlightVisible = true
            if (reduceMotion) {
                yield()
                searchHighlightVisible = false
                if (searchHighlightAnchor == anchor) searchHighlightAnchor = null
            } else {
                delay(settingsMotionDuration(1_150, motionSpeed).toLong())
                searchHighlightVisible = false
                delay(settingsMotionDuration(220, motionSpeed).toLong())
                if (searchHighlightAnchor == anchor) searchHighlightAnchor = null
            }
        }
        LaunchedEffect(searchFocusRevision, pendingSearchTarget) {
            val target = pendingSearchTarget ?: return@LaunchedEffect
            val requester = searchAnchorRequesters.getOrPut(target.cardAnchor) { BringIntoViewRequester() }
            snapshotFlow { searchAnchorPositions[target.cardAnchor] }
                .filter { it != null }
                .first()
            if (pendingSearchTarget?.cardAnchor != target.cardAnchor) return@LaunchedEffect
            requester.bringIntoView()
            if (pendingSearchTarget?.cardAnchor != target.cardAnchor) return@LaunchedEffect
            searchHighlightAnchor = target.cardAnchor
            searchHighlightVisible = true
            searchHighlightRevision++
            pendingSearchTarget = null
        }
        LaunchedEffect(settingsPage, settingsSearchExpanded, settingsSearchQuery) {
            if (pendingSearchTarget == null && !settingsSearchExpanded && settingsSearchQuery.isBlank()) {
                clearSearchHighlight()
            }
        }
        LaunchedEffect(listState, settingsSearchExpanded) {
            if (!settingsSearchExpanded) return@LaunchedEffect
            snapshotFlow { listState.isScrollInProgress }
                .collect { scrolling ->
                    if (scrolling) {
                        settingsSearchExpanded = false
                        focusManager.clearFocus(force = true)
                        if (pendingSearchTarget == null) clearSearchHighlight()
                    }
                }
        }
        val bottomBarVisible by remember(listState) {
            derivedStateOf { !listState.isScrollInProgress || !listState.lastScrolledForward }
        }
        val bottomBarVisibilityProgress by animateFloatAsState(
            targetValue = if (bottomBarVisible) 1f else 0f,
            animationSpec = tween(
                durationMillis = settingsMotionDuration(if (bottomBarVisible) 180 else 140, motionSpeed),
                easing = EaseOut
            ),
            label = "settings-bottom-bar-visibility"
        )
        val settingsPageLabels = remember { listOf("快捷", "面板", "外观", "关于") }
        val bottomBarSelectedPosition by animateFloatAsState(
            targetValue = settingsPage.coerceIn(0, settingsPageLabels.lastIndex).toFloat(),
            animationSpec = if (motionSpeed == 0) {
                snap()
            } else {
                tween(
                    durationMillis = settingsMotionDuration(90, motionSpeed),
                    easing = EaseOut
                )
            },
            label = "settings-bottom-bar-selected-position"
        )
        val settingsPageSubtitles = remember { listOf("手势与按键", "面板与反馈", "键盘外观与主题", "") }
        LaunchedEffect(settingsPage) {
            SettingsCrashDiagnostics.updatePage(settingsPageLabels[settingsPage.coerceIn(0, settingsPageLabels.lastIndex)])
        }
        CompositionLocalProvider(
            LocalSettingsPageKey provides settingsPage,
            LocalSettingsBackdrop provides settingsBackdrop
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .width(contentWidth)
                .fillMaxHeight(),
            contentPadding = PaddingValues(top = 14.dp, bottom = 176.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Header(
                        modifier = Modifier.widthIn(max = headerWidth),
                        colors = colors,
                        pageTitle = settingsPageLabels[settingsPage.coerceIn(0, settingsPageLabels.lastIndex)],
                        pageSubtitle = settingsPageSubtitles[settingsPage.coerceIn(0, settingsPageSubtitles.lastIndex)],
                        isActivated = isActivated,
                        moduleUserEnabled = moduleUserEnabled,
                        moduleToggleInProgress = moduleToggleInProgress,
                        feedback = feedback,
                        statusPulse = topbarStatusPulse,
                        consumedStatusPulse = consumedTopbarStatusPulse,
                        onStatusConsumed = { pulse ->
                            if (pulse > consumedTopbarStatusPulse) consumedTopbarStatusPulse = pulse
                        },
                    searchQuery = settingsSearchQuery,
                    searchResults = settingsSearchResults,
                    searchExpanded = settingsSearchExpanded,
                    launcherIconVisible = showLauncherIcon,
                    silentBackgroundEnabled = silentBackgroundEnabled,
                    showModuleMenu = true,
                    onSearchExpandedChange = { expanded ->
                        settingsSearchExpanded = expanded
                        if (!expanded && settingsSearchQuery.isBlank()) focusedSearchTarget = null
                    },
                    onSearchQueryChange = { settingsSearchQuery = it },
                    onSearchResultClick = { entry ->
                        val target = SettingsSearchIndexPolicy.navigationTarget(entry, settingsSearchQuery)
                        settingsPage = target.page
                        focusedSearchTarget = target
                        requestSearchHighlight(target)
                        when (target.destination) {
                            SettingsSearchIndexPolicy.Destination.HapticFeedback -> {
                                soundFeedbackExpanded = false
                                hapticFeedbackExpanded = true
                                hapticFeedbackTab = target.hapticTab
                            }
                            SettingsSearchIndexPolicy.Destination.SoundFeedback -> {
                                hapticFeedbackExpanded = false
                                soundFeedbackExpanded = true
                                soundFeedbackTab = target.soundTab
                            }
                            SettingsSearchIndexPolicy.Destination.Panels -> {
                                soundFeedbackExpanded = false
                                hapticFeedbackExpanded = false
                            }
                            SettingsSearchIndexPolicy.Destination.Appearance -> {
                                windowAppearanceExpanded = target.cardAnchor == "appearance-window"
                                backgroundAppearanceExpanded = target.cardAnchor == "appearance-background"
                                candidateAppearanceExpanded = target.cardAnchor == "appearance-candidate"
                                expandedCandidateAppearanceExpanded = target.cardAnchor == "appearance-expanded-candidate"
                                popupAppearanceExpanded = target.cardAnchor == "appearance-popup"
                                toolbarIconAppearanceExpanded = target.cardAnchor == "appearance-toolbar-icon"
                                bottomBarAppearanceExpanded = target.cardAnchor == "appearance-bottom-bar"
                                keyToolbarAppearanceExpanded = target.cardAnchor == "appearance-key-toolbar"
                                logoFontAppearanceExpanded = target.cardAnchor == "appearance-logo-font"
                                colorAppearanceExpanded = target.cardAnchor == "appearance-color-border"
                            }
                            SettingsSearchIndexPolicy.Destination.SettingsUi -> {
                                settingsBackgroundCardExpanded = target.cardAnchor == "settings-ui-background"
                                interfaceEffectStrengthExpanded = target.cardAnchor == "settings-ui-effect"
                            }
                            SettingsSearchIndexPolicy.Destination.ExperimentalClipboardHistory,
                            SettingsSearchIndexPolicy.Destination.ExperimentalRootDictionary -> {
                                experimentalFeaturesExpanded = true
                            }
                            SettingsSearchIndexPolicy.Destination.SwipeLabelPosition -> {
                                swipeLabelEditorLayout = target.swipeLabelLayout ?: ActionConfig.LABEL_LAYOUT_QWERTY
                            }
                            else -> Unit
                        }
                        settingsSearchExpanded = false
                        publishTopbarStatus("已定位 · ${target.title}")
                    },
                    onSearchClearFocus = {
                        focusedSearchTarget = null
                        if (pendingSearchTarget == null) clearSearchHighlight()
                    },
                    onActivateClick = {
                        if (isActivated) {
                            showActivationInfoDialog = true
                        } else {
                            showActivationDialog = true
                        }
                    },
                    onToggleLauncherIcon = { setLauncherIconVisible(!showLauncherIcon) },
                    onToggleSilentBackground = {
                        setSilentBackgroundEnabled(!silentBackgroundEnabled)
                    },
                    onToggleModuleEnabled = { setModuleUserEnabled(it) },
                    onApplyAndReload = { applyAndReloadIme() },
                    onResetAllSettings = { resetAllSettings() },
                    onLoadPackagedDefaults = { loadPackagedDefaults() },
                    onOpenAboutUrl = { url ->
                        openExternalUrlSafely(context, url) { publishTopbarStatus("无法打开链接") }
                    }
                )
                    }
            }
            // 激活信息对话框
            if (showActivationInfoDialog) {
                item {
                    val info = ActivationManager.getActivationInfo(context)
                    AlertDialog(
                        onDismissRequest = { showActivationInfoDialog = false },
                        title = { M3Text("激活信息", colors.onSurface, 20, FontWeight.SemiBold) },
                        text = {
                            Column {
                                M3Text("状态：已激活 ✅", colors.success, 15)
                                Spacer(Modifier.height(8.dp))
                                if (info?.licenseKey != null) {
                                    M3Text("激活码：${info.licenseKey}", colors.onSurface, 14)
                                    Spacer(Modifier.height(4.dp))
                                }
                                M3Text("设备ID：${info?.deviceId ?: "未知"}", colors.onSurfaceVariant, 13)
                                Spacer(Modifier.height(4.dp))
                                M3Text("激活时间：${ActivationManager.formatTime(info?.activationTime ?: 0)}", colors.onSurfaceVariant, 13)
                                Spacer(Modifier.height(4.dp))
                                M3Text("首次安装：${ActivationManager.formatTime(info?.firstInstallTime ?: 0)}", colors.onSurfaceVariant, 13)
                            }
                        },
                        confirmButton = {
                            TextButton("关闭", colors) { showActivationInfoDialog = false }
                        }
                    )
                }
            }
            // 激活码输入对话框
            if (showActivationDialog) {
                item {
                    ActivationDialog(
                        colors = colors,
                        input = activationInput,
                        loading = activationLoading,
                        message = activationMessage,
                        onInputChange = { activationInput = it.uppercase() },
                        onDismiss = {
                            showActivationDialog = false
                            activationInput = ""
                            activationMessage = null
                        },
                        onActivate = {
                            if (activationInput.isBlank() || activationLoading) return@ActivationDialog
                            activationLoading = true
                            activationMessage = null
                            scope.launch {
                                val result = ActivationManager.activate(context, activationInput.trim())
                                activationLoading = false
                                activationMessage = when (result) {
                                    is ActivationManager.ActivationResult.Success -> {
                                        isActivated = true
                                        ActivationService.makePrefsReadable(context)
                                        ActivationService.syncActivationToHookConfig(context, true)
                                        broadcast(ActionConfig.ACTION_RELOAD)
                                        publishActivationSuccessIfTransitioned(result.message, true)
                                        activationInput = ""
                                        showActivationDialog = false
                                        null
                                    }
                                    is ActivationManager.ActivationResult.Invalid -> "❌ " + result.message
                                    is ActivationManager.ActivationResult.InvalidFormat -> "❌ " + result.message
                                    is ActivationManager.ActivationResult.Error -> "❌ " + result.message
                                }
                            }
                        }
                    )
                }
            }
            if (settingsPage in 0..2) {
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .pointerInput(settingsSearchExpanded) {
                                if (settingsSearchExpanded) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                        settingsSearchExpanded = false
                                        focusManager.clearFocus(force = true)
                                    }
                                }
                            }
                    ) {
                    LockedSettingsGroup(locked = !isActivated, colors = colors, onLockedClick = ::promptActivation) {
                        when (settingsPage) {
                            0 -> {
                ResponsiveSettingsTwoColumnLayout(enabled = responsiveTwoPane, left = {
                Section("快捷手势键位图", colors, index = 0, focused = focusedSearchTarget?.page == 0) {
                    val chineseQwertyKeys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S2_") }
                    val englishQwertyKeys = ActionConfig.DEFAULT_KEYS
                        .filter { it[0].startsWith("S3_") }
                        .map { arrayOf(it[0], it[1].lowercase(Locale.ROOT)) }
                    val t9Keys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S1_") }
                    val strokeKeys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S7_") }
                    KeyboardPreviewToolbar(
                        modifier = Modifier.searchCardAnchor("quick-gestures-map").searchHighlight("quick-gestures-map"),
                        selectedLayout = actionKeyboardTab.coerceIn(0, 2),
                        qwertyEnglish = qwertyPreviewEnglish,
                        colors = colors,
                        onLayoutSelect = { actionKeyboardTab = it },
                        onToggleQwertyLanguage = { qwertyPreviewEnglish = !qwertyPreviewEnglish }
                    )
                    Spacer(Modifier.height(6.dp))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedContent(
                            targetState = when (actionKeyboardTab.coerceIn(0, 2)) {
                                0 -> if (qwertyPreviewEnglish) "S3" else "S2"
                                1 -> "S1"
                                else -> "S7"
                            },
                            transitionSpec = {
                                (slideInHorizontally(initialOffsetX = { it / 7 }) + fadeIn(tween(settingsMotionDuration(150, motionSpeed)))) togetherWith
                                    (slideOutHorizontally(targetOffsetX = { -it / 8 }) + fadeOut(tween(settingsMotionDuration(100, motionSpeed))))
                            },
                            label = "keyboard-preview-layout"
                        ) { previewLayout ->
                            UnifiedGestureKeyboardMap(
                                context = context,
                                prefs = prefs,
                                keys = when (previewLayout) {
                                    "S2" -> chineseQwertyKeys
                                    "S3" -> englishQwertyKeys
                                    "S1" -> t9Keys
                                    else -> strokeKeys
                                },
                                resetToken = actionResetToken,
                                colors = colors
                            ) { keyId, upMode, upValue, downMode, downValue, longPress ->
                        if (!requireActivated()) return@UnifiedGestureKeyboardMap
                        val editor = prefs.edit()
                            .putString(ActionConfig.keyUpModeKey(keyId), upMode)
                            .putString(ActionConfig.keyUpValueKey(keyId), upValue)
                            .putString(ActionConfig.keyDownModeKey(keyId), downMode)
                            .putString(ActionConfig.keyDownValueKey(keyId), downValue)
                        if (downMode == ActionConfig.UP_MODE_ACTION) {
                            editor.putString(keyId, ActionConfig.normalizeAction(downValue))
                        }
                        if (longPress.isBlank()) editor.remove(ActionConfig.keyLongPressKey(keyId))
                        else editor.putString(ActionConfig.keyLongPressKey(keyId), longPress)
                        if ((keyId.startsWith("S2_") || keyId.startsWith("S3_")) &&
                            upMode == ActionConfig.UP_MODE_TEXT
                        ) {
                            editor.putString(ActionConfig.qwertyUpSymbolKey(keyId), upValue)
                        }
                        val saved = bump(editor).commit()
                        ActionConfig.makePrefsReadable(context)
                        broadcast(ActionConfig.ACTION_RELOAD)
                        actionResetToken++
                            publishTopbarStatus(if (saved) "已保存快捷手势" else "保存失败")
                        }
                        }
                    }
                }
                Section("手势阈值", colors, index = 1, focused = focusedSearchTarget?.page == 0) {
                    val selectedThresholdTitle = when (actionKeyboardTab.coerceIn(0, 2)) {
                        1 -> "九键下滑阈值"
                        2 -> "笔画下滑阈值"
                        else -> "26键下滑阈值"
                    }
                    val selectedThresholdValue = when (actionKeyboardTab.coerceIn(0, 2)) {
                        1 -> swipeThresholdT9
                        2 -> swipeThresholdStroke
                        else -> swipeThresholdQwerty
                    }
                    CompactStepperCard(
                        title = selectedThresholdTitle,
                        value = selectedThresholdValue,
                        min = 20,
                        max = 60,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth().searchCardAnchor("gesture-threshold").searchHighlight("gesture-threshold"),
                        unit = "dp",
                        onValueChange = { value ->
                            when (actionKeyboardTab.coerceIn(0, 2)) {
                                1 -> if (value != swipeThresholdT9) {
                                    swipeThresholdT9 = value
                                    prefs.edit().putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9, value).apply()
                                    swipeThresholdAutosaveRevision++
                                }
                                2 -> if (value != swipeThresholdStroke) {
                                    swipeThresholdStroke = value
                                    prefs.edit().putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE, value).apply()
                                    swipeThresholdAutosaveRevision++
                                }
                                else -> if (value != swipeThresholdQwerty) {
                                    swipeThresholdQwerty = value
                                    prefs.edit()
                                        .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, value)
                                        .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY, value)
                                        .apply()
                                    swipeThresholdAutosaveRevision++
                                }
                            }
                        }
                    )
                }
                }, right = {
                Section("快捷下滑标签外观", colors, index = 2, focused = focusedSearchTarget?.page == 0) {
                    when (swipeLabelEditorLayout) {
                        ActionConfig.LABEL_LAYOUT_T9 -> SwipeLabelUnifiedEditorCard(
                            modifier = Modifier.searchCardAnchor("swipe-label-position-t9").searchHighlight("swipe-label-position-t9"),
                            checked = swipeLabelEnabled,
                            selectedLayout = swipeLabelEditorLayout,
                            qwertySize = swipeTextSizeQwerty,
                            t9Size = swipeTextSizeT9,
                            strokeSize = swipeTextSizeStroke,
                            upX = swipeOffsetT9UpX, upY = swipeOffsetT9UpY,
                            downX = swipeOffsetT9DownX, downY = swipeOffsetT9DownY,
                            darkColorMode = globalThemeTab == 1,
                            upColor = if (globalThemeTab == 1) upLabelColorDark else upLabelColorLight,
                            downColor = if (globalThemeTab == 1) downLabelColorDark else downLabelColorLight,
                            colors = colors,
                            prefs = prefs,
                            resetToken = appearanceResetToken,
                            onExpressionChanged = { saveSettings(false) },
                            onCheckedChange = { swipeLabelEnabled = it; saveSettings(false) },
                            onLayoutChange = { swipeLabelEditorLayout = it },
                            onQwertySizeChange = { swipeTextSizeQwerty = it; saveSettings(false) },
                            onT9SizeChange = { swipeTextSizeT9 = it; saveSettings(false) },
                            onStrokeSizeChange = { swipeTextSizeStroke = it; saveSettings(false) },
                            onUpXChange = { swipeOffsetT9UpX = it; saveSettings(false) },
                            onUpYChange = { swipeOffsetT9UpY = it; saveSettings(false) },
                            onDownXChange = { swipeOffsetT9DownX = it; saveSettings(false) },
                            onDownYChange = { swipeOffsetT9DownY = it; saveSettings(false) },
                            onDarkColorModeChange = { globalThemeTab = if (it) 1 else 0 },
                            onUpColorChange = { if (globalThemeTab == 1) upLabelColorDark = it else upLabelColorLight = it; saveSettings(false) },
                            onDownColorChange = { if (globalThemeTab == 1) downLabelColorDark = it else downLabelColorLight = it; saveSettings(false) },
                            onReset = { resetSwipeLabels() }
                        )
                        ActionConfig.LABEL_LAYOUT_STROKE -> SwipeLabelUnifiedEditorCard(
                            modifier = Modifier.searchCardAnchor("swipe-label-position-stroke").searchHighlight("swipe-label-position-stroke"),
                            checked = swipeLabelEnabled,
                            selectedLayout = swipeLabelEditorLayout,
                            qwertySize = swipeTextSizeQwerty,
                            t9Size = swipeTextSizeT9,
                            strokeSize = swipeTextSizeStroke,
                            upX = swipeOffsetStrokeUpX, upY = swipeOffsetStrokeUpY,
                            downX = swipeOffsetStrokeDownX, downY = swipeOffsetStrokeDownY,
                            darkColorMode = globalThemeTab == 1,
                            upColor = if (globalThemeTab == 1) upLabelColorDark else upLabelColorLight,
                            downColor = if (globalThemeTab == 1) downLabelColorDark else downLabelColorLight,
                            colors = colors,
                            prefs = prefs,
                            resetToken = appearanceResetToken,
                            onExpressionChanged = { saveSettings(false) },
                            onCheckedChange = { swipeLabelEnabled = it; saveSettings(false) },
                            onLayoutChange = { swipeLabelEditorLayout = it },
                            onQwertySizeChange = { swipeTextSizeQwerty = it; saveSettings(false) },
                            onT9SizeChange = { swipeTextSizeT9 = it; saveSettings(false) },
                            onStrokeSizeChange = { swipeTextSizeStroke = it; saveSettings(false) },
                            onUpXChange = { swipeOffsetStrokeUpX = it; saveSettings(false) },
                            onUpYChange = { swipeOffsetStrokeUpY = it; saveSettings(false) },
                            onDownXChange = { swipeOffsetStrokeDownX = it; saveSettings(false) },
                            onDownYChange = { swipeOffsetStrokeDownY = it; saveSettings(false) },
                            onDarkColorModeChange = { globalThemeTab = if (it) 1 else 0 },
                            onUpColorChange = { if (globalThemeTab == 1) upLabelColorDark = it else upLabelColorLight = it; saveSettings(false) },
                            onDownColorChange = { if (globalThemeTab == 1) downLabelColorDark = it else downLabelColorLight = it; saveSettings(false) },
                            onReset = { resetSwipeLabels() }
                        )
                        else -> SwipeLabelUnifiedEditorCard(
                            modifier = Modifier.searchCardAnchor("swipe-label-position-qwerty").searchHighlight("swipe-label-position-qwerty"),
                            checked = swipeLabelEnabled,
                            selectedLayout = swipeLabelEditorLayout,
                            qwertySize = swipeTextSizeQwerty,
                            t9Size = swipeTextSizeT9,
                            strokeSize = swipeTextSizeStroke,
                            upX = swipeOffsetQwertyUpX, upY = swipeOffsetQwertyUpY,
                            downX = swipeOffsetQwertyDownX, downY = swipeOffsetQwertyDownY,
                            darkColorMode = globalThemeTab == 1,
                            upColor = if (globalThemeTab == 1) upLabelColorDark else upLabelColorLight,
                            downColor = if (globalThemeTab == 1) downLabelColorDark else downLabelColorLight,
                            colors = colors,
                            prefs = prefs,
                            resetToken = appearanceResetToken,
                            onExpressionChanged = { saveSettings(false) },
                            onCheckedChange = { swipeLabelEnabled = it; saveSettings(false) },
                            onLayoutChange = { swipeLabelEditorLayout = it },
                            onQwertySizeChange = { swipeTextSizeQwerty = it; saveSettings(false) },
                            onT9SizeChange = { swipeTextSizeT9 = it; saveSettings(false) },
                            onStrokeSizeChange = { swipeTextSizeStroke = it; saveSettings(false) },
                            onUpXChange = { swipeOffsetQwertyUpX = it; saveSettings(false) },
                            onUpYChange = { swipeOffsetQwertyUpY = it; saveSettings(false) },
                            onDownXChange = { swipeOffsetQwertyDownX = it; saveSettings(false) },
                            onDownYChange = { swipeOffsetQwertyDownY = it; saveSettings(false) },
                            onDarkColorModeChange = { globalThemeTab = if (it) 1 else 0 },
                            onUpColorChange = { if (globalThemeTab == 1) upLabelColorDark = it else upLabelColorLight = it; saveSettings(false) },
                            onDownColorChange = { if (globalThemeTab == 1) downLabelColorDark = it else downLabelColorLight = it; saveSettings(false) },
                            onReset = { resetSwipeLabels() }
                        )
                    }
                }
                })
                            }
                            1 -> {
                ResponsiveSettingsTwoColumnLayout(enabled = responsiveTwoPane, left = {
                Section("面板行为", colors, index = 0, focused = focusedSearchTarget?.page == 1) {
                    PanelBehaviorTaskCard(
                        modifier = Modifier.searchCardAnchor("panel-behavior").searchHighlight("panel-behavior"),
                        prefs = prefs,
                        resetToken = actionResetToken,
                        colors = colors,
                        onChanged = { saveSettings(false) }
                    )
                }
                SoundFeedbackSettingsSection(
                    modifier = Modifier.searchCardAnchor("sound-feedback-slot-${soundFeedbackTab.coerceIn(0, 4)}").searchHighlight("sound-feedback-slot-${soundFeedbackTab.coerceIn(0, 4)}"),
                    prefs = prefs,
                    selectedSlotIndex = soundFeedbackTab,
                    resetToken = actionResetToken,
                    colors = colors,
                    expanded = soundFeedbackExpanded,
                    onExpandedChange = { expanded -> setExpandedPreference(KEY_SETTINGS_SOUND_FEEDBACK_EXPANDED, expanded) { soundFeedbackExpanded = it } },
                    onSlotSelected = { soundFeedbackTab = it },
                    onImportSound = { slot ->
                        pendingSoundSlot = slot
                        soundPickerLauncher.launch(arrayOf("audio/*", "application/octet-stream"))
                    },
                    onChanged = { saveSettings(false) },
                    onReloadChanged = { saveSettings(false) }
                )
                }, right = {
                SlotHapticSettingsSection(
                    modifier = Modifier.searchCardAnchor("haptic-feedback-slot-${hapticFeedbackTab.coerceIn(0, 6)}").searchHighlight("haptic-feedback-slot-${hapticFeedbackTab.coerceIn(0, 6)}"),
                    prefs = prefs,
                    selectedSlotIndex = hapticFeedbackTab,
                    resetToken = actionResetToken,
                    colors = colors,
                    expanded = hapticFeedbackExpanded,
                    onExpandedChange = { expanded -> setExpandedPreference(KEY_SETTINGS_HAPTIC_FEEDBACK_EXPANDED, expanded) { hapticFeedbackExpanded = it } },
                    onSlotSelected = { hapticFeedbackTab = it },
                    onResetHaptics = { resetHaptics() },
                    onMasterEnabledChange = { hapticEnabled = it },
                    onChanged = { saveSettings(false) }
                )
                })
                            }
                            2 -> {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = readingContentWidth)) {
                        Section(
                            "键盘样式",
                            colors,
                            index = 0,
                            modifier = Modifier.searchCardAnchor("appearance-keyboard").searchHighlight("appearance-keyboard"),
                            contentEdgeToEdge = true,
                            trailing = {
                                CompactAppearanceTitleControls(
                                    enabled = appearanceEnabled,
                                    dark = globalThemeTab == 1,
                                    colors = colors,
                                    onEnabledChange = {
                                        appearanceEnabled = it
                                        saveAppearanceRuntimeSettings()
                                    },
                                    onDarkChange = { dark ->
                                        globalThemeTab = if (dark) 1 else 0
                                        saveAppearanceRuntimeSettings()
                                    }
                                )
                            }
                        ) {
                            AnimatedVisibility(
                                visible = true,
                                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                            ) {
                        ResponsiveAppearanceSettingsGrid(
                            enabled = appearanceTwoPane
                        ) {
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-window").searchHighlight("appearance-window"),
                                title = "窗口与边缘",
                                summary = "模糊、高光、键盘外轮廓",
                                expanded = windowAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_WINDOW_APPEARANCE_EXPANDED, !windowAppearanceExpanded) { windowAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED] ?: true,
                                        title = "窗口与边缘",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED, it) }
                                }
                            ) {
                                M3Divider(colors)
                                AppearanceWindowEffectsCard(
                                    prefs = prefs,
                                    backgroundAlphaKey = if (globalThemeTab == 1) ActionConfig.KEY_UI_DARK_BG_ALPHA else ActionConfig.KEY_UI_LIGHT_BG_ALPHA,
                                    resetToken = appearanceResetToken,
                                    colors = colors,
                                    onChanged = { saveAppearanceRuntimeSettings() }
                                )
                                M3Divider(colors)
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, "键盘背景圆角", "dp", 0, 56, appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                            }
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-background").searchHighlight("appearance-background"),
                                title = "背景与壁纸",
                                summary = "壁纸、纯色、渐变",
                                expanded = backgroundAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_BACKGROUND_APPEARANCE_EXPANDED, !backgroundAppearanceExpanded) { backgroundAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED] ?: true,
                                        title = "背景与壁纸",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED, it) }
                                }
                            ) {
                            M3Divider(colors)
                            ColorPrefRow(prefs, ActionConfig.KEY_UI_BRAND_COLOR, "品牌色", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                            M3Divider(colors)
                            WallpaperTarget.values().forEach { target ->
                                val enabled = wallpaperEnabledFor(target)
                                val currentName = wallpaperNameFor(target)
                                WallpaperTaskCard(
                                    target = target,
                                    enabled = enabled,
                                    currentName = currentName,
                                    colors = colors,
                                    onCheckedChange = { checked ->
                                        setWallpaperLocalState(target, checked, currentName)
                                        prefs.edit()
                                            .putBoolean(target.enabledKey, checked)
                                            .commit()
                                        saveAppearanceRuntimeSettings()
                                    },
                                    onImportLocal = {
                                        if (requireActivated()) {
                                            pendingWallpaperTarget = target
                                            wallpaperPickerLauncher.launch(arrayOf("image/*", "image/gif"))
                                        }
                                    },
                                    onImportUrl = {
                                        if (requireActivated()) {
                                            wallpaperUrlTarget = target
                                            wallpaperUrlInput = ""
                                            showWallpaperUrlDialog = true
                                        }
                                    },
                                    onClear = {
                                        clearWallpaper(target)
                                    }
                                )
                                M3Divider(colors)
                            }
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_WALLPAPER_ALPHA, "壁纸不透明度", "", 0, 255, appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                            M3Divider(colors)
                            SegmentedPreferenceRow(
                                title = "颜色数量",
                                summary = "当前：${backgroundColorCount} 色",
                                labels = listOf("单色", "双色", "三色"),
                                selectedIndex = backgroundColorCount - 1,
                                colors = colors,
                                onSelect = { index ->
                                    backgroundColorCount = index + 1
                                    prefs.edit().putInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, backgroundColorCount).apply()
                                    saveAppearanceRuntimeSettings()
                                }
                            )
                            if (backgroundColorCount >= 2) {
                                M3Divider(colors)
                                GradientSettingsCard(
                                    prefs = prefs,
                                    colorCount = backgroundColorCount,
                                    effect = backgroundGradientEffect,
                                    direction = backgroundGradientType,
                                    resetToken = appearanceResetToken,
                                    colors = colors,
                                    onEffectChange = { index ->
                                        backgroundGradientEffect = index
                                        prefs.edit().putInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, index).apply()
                                        saveAppearanceRuntimeSettings()
                                    },
                                    onDirectionChange = { index ->
                                        backgroundGradientType = index
                                        prefs.edit()
                                            .putInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, index)
                                            .putInt(ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, angleForGradientDirection(index))
                                            .apply()
                                        saveAppearanceRuntimeSettings()
                                        appearanceResetToken++
                                    },
                                    onChanged = { saveAppearanceRuntimeSettings() }
                                )
                            }
                            }
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-key-toolbar").searchHighlight("appearance-key-toolbar"),
                                title = "键帽形状",
                                summary = "键帽圆角、键帽不透明度",
                                expanded = keyToolbarAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_KEY_TOOLBAR_APPEARANCE_EXPANDED, !keyToolbarAppearanceExpanded) { keyToolbarAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED] ?: true,
                                        title = "键帽形状",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED, it) }
                                }
                            ) {
                            PairedSliderPrefRow(
                                prefs,
                                ActionConfig.KEY_UI_KEY_CORNER_RADIUS, "键帽圆角", "dp", 0, 60,
                                ActionConfig.KEY_UI_KEY_BG_ALPHA, "键帽不透明度", "", 0, 255,
                                appearanceResetToken, colors
                            ) { saveAppearanceRuntimeSettings() }
                            }
                            ExpandableSettingsGroup(
                                title = "键帽色彩与边框",
                                summary = "浅深色背景、键帽边框与键帽填充",
                                expanded = colorAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_COLOR_APPEARANCE_EXPANDED, !colorAppearanceExpanded) { colorAppearanceExpanded = it } },
                                modifier = Modifier.layoutId("appearance-color-border").searchCardAnchor("appearance-color-border").searchHighlight("appearance-color-border"),
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED] ?: true,
                                        title = "键帽色彩与边框",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED, it) }
                                }
                            ) {
                            M3Divider(colors)
                            if (globalThemeTab == 0) {
                                if (backgroundColorCount == 1) {
                                    BackgroundColorPrefRow(
                                        prefs = prefs,
                                        colorKey = ActionConfig.KEY_UI_LIGHT_BG_COLOR,
                                        alphaKey = ActionConfig.KEY_UI_LIGHT_BG_ALPHA,
                                        title = "浅色键盘背景",
                                        resetToken = appearanceResetToken,
                                        colors = colors
                                    ) { saveAppearanceRuntimeSettings() }
                                } else {
                                    BackgroundColorPrefRow(
                                        prefs = prefs,
                                        colorKey = ActionConfig.KEY_UI_LIGHT_BG_COLOR,
                                        alphaKey = ActionConfig.KEY_UI_LIGHT_BG_ALPHA,
                                        title = "浅色键盘背景颜色 1",
                                        resetToken = appearanceResetToken,
                                        colors = colors
                                    ) { saveAppearanceRuntimeSettings() }
                                }
                                if (backgroundColorCount >= 2) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, "背景颜色 2", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                }
                                if (backgroundColorCount >= 3) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, "背景颜色 3", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_COLOR, "普通键背景", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, "功能键背景", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, "搜索/发送键背景", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, "普通键按下色", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR, "功能键按下色", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, "搜索/发送键按下色", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, "键帽边框", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, "普通键阴影", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR, "功能键阴影", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR, "搜索/发送键阴影", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                            } else {
                                if (backgroundColorCount == 1) {
                                    BackgroundColorPrefRow(
                                        prefs = prefs,
                                        colorKey = ActionConfig.KEY_UI_DARK_BG_COLOR,
                                        alphaKey = ActionConfig.KEY_UI_DARK_BG_ALPHA,
                                        title = "深色键盘背景",
                                        resetToken = appearanceResetToken,
                                        colors = colors
                                    ) { saveAppearanceRuntimeSettings() }
                                } else {
                                    BackgroundColorPrefRow(
                                        prefs = prefs,
                                        colorKey = ActionConfig.KEY_UI_DARK_BG_COLOR,
                                        alphaKey = ActionConfig.KEY_UI_DARK_BG_ALPHA,
                                        title = "深色键盘背景颜色 1",
                                        resetToken = appearanceResetToken,
                                        colors = colors
                                    ) { saveAppearanceRuntimeSettings() }
                                }
                                if (backgroundColorCount >= 2) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_BG_COLOR_2, "背景颜色 2", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                }
                                if (backgroundColorCount >= 3) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_BG_COLOR_3, "背景颜色 3", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_COLOR, "普通键背景", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, "功能键背景", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, "搜索/发送键背景", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, "普通键按下色", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, "功能键按下色", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, "搜索/发送键按下色", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, "键帽边框", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, "普通键阴影", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR, "功能键阴影", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR, "搜索/发送键阴影", appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                            }
                        }
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-candidate").searchHighlight("appearance-candidate"),
                                title = "候选栏",
                                summary = "首选词、普通候选词、拼音栏",
                                expanded = candidateAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_CANDIDATE_APPEARANCE_EXPANDED, !candidateAppearanceExpanded) { candidateAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED] ?: true,
                                        title = "候选栏",
                                        colors = colors,
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED, it) }
                                }
                            ) {
                            M3Divider(colors)
                            if (globalThemeTab == 0) {
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, "首选词文本颜色", appearanceResetToken, colors) {
                                    saveAppearanceRuntimeSettings()
                                }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT, "普通候选词文本颜色", appearanceResetToken, colors) {
                                    saveAppearanceRuntimeSettings()
                                }
                            } else {
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, "首选词文本颜色", appearanceResetToken, colors) {
                                    saveAppearanceRuntimeSettings()
                                }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK, "普通候选词文本颜色", appearanceResetToken, colors) {
                                    saveAppearanceRuntimeSettings()
                                }
                            }
                            M3Divider(colors)
                            if (globalThemeTab == 0) {
                                BackgroundColorPrefRow(
                                    prefs = prefs,
                                    colorKey = ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT,
                                    alphaKey = ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT,
                                    title = "浅色首选词背景",
                                    resetToken = appearanceResetToken,
                                    colors = colors
                                ) { saveAppearanceRuntimeSettings() }
                            } else {
                                BackgroundColorPrefRow(
                                    prefs = prefs,
                                    colorKey = ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK,
                                    alphaKey = ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK,
                                    title = "深色首选词背景",
                                    resetToken = appearanceResetToken,
                                    colors = colors
                                ) { saveAppearanceRuntimeSettings() }
                            }
                            M3Divider(colors)
                            if (globalThemeTab == 0) {
                                BackgroundColorPrefRow(
                                    prefs = prefs,
                                    colorKey = ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT,
                                    alphaKey = ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT,
                                    title = "浅色普通候选词背景",
                                    resetToken = appearanceResetToken,
                                    colors = colors
                                ) { saveAppearanceRuntimeSettings() }
                            } else {
                                BackgroundColorPrefRow(
                                    prefs = prefs,
                                    colorKey = ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK,
                                    alphaKey = ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK,
                                    title = "深色普通候选词背景",
                                    resetToken = appearanceResetToken,
                                    colors = colors
                                ) { saveAppearanceRuntimeSettings() }
                            }
                            M3Divider(colors)
                            PairedSliderPrefRow(
                                prefs,
                                ActionConfig.KEY_UI_CANDIDATE_BG_CORNER, "首选词背景圆角", "dp", 0, 60,
                                ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, "首选词背景左边距", "dp", 0, 64,
                                appearanceResetToken, colors
                            ) { saveAppearanceRuntimeSettings() }
                            M3Divider(colors)
                            PairedSliderPrefRow(
                                prefs = prefs,
                                firstKey = ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_CORNER,
                                firstTitle = "普通候选词背景圆角",
                                firstUnit = "dp",
                                firstMin = 0,
                                firstMax = 60,
                                secondKey = ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN,
                                secondTitle = "普通候选词背景左边距",
                                secondUnit = "dp",
                                secondMin = 0,
                                secondMax = 64,
                                resetToken = appearanceResetToken,
                                colors = colors
                            ) { saveAppearanceRuntimeSettings() }
                            M3Divider(colors)
                            PairedSliderPrefRow(
                                prefs = prefs,
                                firstKey = ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN,
                                firstTitle = "拼音栏左边距",
                                firstUnit = "dp",
                                firstMin = 0,
                                firstMax = 64,
                                secondKey = ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING,
                                secondTitle = "拼音栏上边距",
                                secondUnit = "dp",
                                secondMin = 0,
                                secondMax = 40,
                                resetToken = appearanceResetToken,
                                colors = colors
                            ) { saveAppearanceRuntimeSettings() }
                            }
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-expanded-candidate").searchHighlight("appearance-expanded-candidate"),
                                title = "候选展开面板",
                                summary = "展开根背景、拼音栏、首笔画和删除键",
                                expanded = expandedCandidateAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_EXPANDED_CANDIDATE_APPEARANCE_EXPANDED, !expandedCandidateAppearanceExpanded) { expandedCandidateAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED] ?: true,
                                        title = "候选展开面板",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED, it) }
                                }
                            ) {
                            ExpandedCandidateAppearanceSettings(
                                prefs = prefs,
                                darkMode = globalThemeTab != 0,
                                resetToken = appearanceResetToken,
                                colors = colors
                            ) { saveAppearanceRuntimeSettings() }
                            }
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-popup").searchHighlight("appearance-popup"),
                                title = "按键气泡",
                                summary = "只改气泡背景；文本颜色始终交还宿主",
                                expanded = popupAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_POPUP_APPEARANCE_EXPANDED, !popupAppearanceExpanded) { popupAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED] ?: true,
                                        title = "按键气泡",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED, it) }
                                }
                            ) {
                            val popupDark = globalThemeTab == 1
                            val popupBackgroundRow = if (popupDark) {
                                Triple(ActionConfig.KEY_UI_POPUP_BG_COLOR_DARK, ActionConfig.KEY_UI_POPUP_BG_ALPHA_DARK, "气泡背景")
                            } else {
                                Triple(ActionConfig.KEY_UI_POPUP_BG_COLOR_LIGHT, ActionConfig.KEY_UI_POPUP_BG_ALPHA_LIGHT, "气泡背景")
                            }
                            M3Divider(colors)
                            BackgroundColorPrefRow(prefs, popupBackgroundRow.first, popupBackgroundRow.second, popupBackgroundRow.third, appearanceResetToken, colors) { saveAppearanceRuntimeSettings() }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TaskActionButton(
                                    title = if (popupDark) "浅色复制到深色" else "深色复制到浅色",
                                    summary = "复制气泡背景及独立不透明度",
                                    colors = colors,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    copyPopupAppearanceMode(prefs, fromDark = !popupDark, toDark = popupDark, includeToolbar = false)
                                    appearanceResetToken++
                                    saveAppearanceRuntimeSettings()
                                }
                                TaskActionButton(
                                    title = "恢复宿主默认",
                                    summary = "移除当前浅/深模式的气泡覆盖",
                                    colors = colors,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    clearPopupAppearanceMode(prefs, popupDark, includeToolbar = false)
                                    appearanceResetToken++
                                    saveAppearanceRuntimeSettings()
                                }
                            }
                            }
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-toolbar-icon").searchHighlight("appearance-toolbar-icon"),
                                title = "工具栏图标",
                                summary = "候选工具区图标背景与透明度",
                                expanded = toolbarIconAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_TOOLBAR_ICON_APPEARANCE_EXPANDED, !toolbarIconAppearanceExpanded) { toolbarIconAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED] ?: true,
                                        title = "工具栏图标",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED, it) }
                                }
                            ) {
                            val toolbarDark = globalThemeTab == 1
                            M3Divider(colors)
                            BackgroundColorPrefRow(
                                prefs,
                                if (toolbarDark) ActionConfig.KEY_UI_TOOLBAR_ICON_BG_COLOR_DARK else ActionConfig.KEY_UI_TOOLBAR_ICON_BG_COLOR_LIGHT,
                                if (toolbarDark) ActionConfig.KEY_UI_TOOLBAR_ICON_BG_ALPHA_DARK else ActionConfig.KEY_UI_TOOLBAR_ICON_BG_ALPHA_LIGHT,
                                "工具栏图标背景",
                                appearanceResetToken,
                                colors
                            ) { saveAppearanceRuntimeSettings() }
                            M3Divider(colors)
                            SliderPrefRow(
                                prefs,
                                ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, "工具栏背景不透明度", "", 0, 255,
                                appearanceResetToken, colors
                            ) { saveAppearanceRuntimeSettings() }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TaskActionButton(
                                    title = if (toolbarDark) "浅色复制到深色" else "深色复制到浅色",
                                    summary = "复制工具栏图标背景与不透明度",
                                    colors = colors,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    copyToolbarIconAppearanceMode(prefs, fromDark = !toolbarDark, toDark = toolbarDark)
                                    appearanceResetToken++
                                    saveAppearanceRuntimeSettings()
                                }
                                TaskActionButton(
                                    title = "恢复宿主默认",
                                    summary = "移除当前浅/深模式的图标覆盖",
                                    colors = colors,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    clearToolbarIconAppearanceMode(prefs, toolbarDark)
                                    appearanceResetToken++
                                    saveAppearanceRuntimeSettings()
                                }
                            }
                            }
                            ExpandableSettingsGroup(
                                modifier = Modifier.searchCardAnchor("appearance-bottom-bar").searchHighlight("appearance-bottom-bar"),
                                title = "系统底栏",
                                summary = when {
                                    miuiBottomEnabled -> "当前：MIUI / HyperOS"
                                    oppoBottomEnabled -> "当前：ColorOS / realme UI"
                                    else -> "当前：关闭"
                                },
                                expanded = bottomBarAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_BOTTOM_BAR_APPEARANCE_EXPANDED, !bottomBarAppearanceExpanded) { bottomBarAppearanceExpanded = it } },
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED] ?: true,
                                        title = "系统底栏",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED, it) }
                                }
                            ) {
                                M3Divider(colors)
                                ToolboxItemSurface(colors = colors) {
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                        M3Text("适配类型", colors.onSurface, 15, FontWeight.SemiBold)
                                        Spacer(Modifier.height(3.dp))
                                        M3Text("再次点击当前类型可关闭对应底栏优化", colors.onSurfaceVariant, 12, maxLines = 2)
                                        Spacer(Modifier.height(10.dp))
                                        val bottomBarType = when (BottomBarModePolicy.fromLegacy(miuiBottomEnabled, oppoBottomEnabled)) {
                                            BottomBarMode.MIUI -> 0
                                            BottomBarMode.OPPO -> 1
                                            BottomBarMode.OFF -> -1
                                        }
                                        InlineSegmentedTabs(
                                            labels = listOf("MIUI / HyperOS", "ColorOS / realme UI"),
                                            selectedIndex = bottomBarType,
                                            colors = colors,
                                            onSelect = { selected ->
                                                val next = if (selected == bottomBarType) -1 else selected
                                                val enableMiui = next == 0
                                                val enableOppo = next == 1
                                                if (prefs.edit()
                                                        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, enableMiui)
                                                        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_INITIALIZED, true)
                                                        .putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, enableOppo)
                                                        .putBoolean(ActionConfig.KEY_OPPO_BOTTOM_INITIALIZED, true)
                                                        .commit()
                                                ) {
                                                    miuiBottomEnabled = enableMiui
                                                    oppoBottomEnabled = enableOppo
                                                    saveAppearanceRuntimeSettings()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            ExpandableSettingsGroup(
                                title = "Logo 与字体",
                                summary = "无标、P 标、自定义 Logo 与字体",
                                expanded = logoFontAppearanceExpanded,
                                colors = colors,
                                contentEnabled = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED] ?: true,
                                onToggle = { setExpandedPreference(KEY_SETTINGS_LOGO_FONT_APPEARANCE_EXPANDED, !logoFontAppearanceExpanded) { logoFontAppearanceExpanded = it } },
                                modifier = Modifier.layoutId("appearance-logo-font").searchCardAnchor("appearance-logo-font").searchHighlight("appearance-logo-font"),
                                trailingContent = {
                                    AppearanceSectionSwitch(
                                        checked = appearanceSectionEnabled[ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED] ?: true,
                                        title = "Logo 与字体",
                                        colors = colors
                                    ) { setAppearanceSectionEnabled(ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED, it) }
                                }
                            ) {
                            M3Divider(colors)
                            ToolboxItemSurface(colors = colors) {
                                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                    val logoMode = when (LogoModePolicy.fromLegacy(
                                        prefs.getBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, ActionConfig.DEFAULT_UI_LOGO_ENABLED),
                                        logoHideEnabled,
                                        forcePLogoEnabled,
                                        customLogoEnabled,
                                        customLogoPath
                                    )) {
                                        com.kevcore.wetyper.LogoMode.HIDDEN -> 0
                                        com.kevcore.wetyper.LogoMode.FORCE_P -> 1
                                        com.kevcore.wetyper.LogoMode.CUSTOM -> 2
                                        com.kevcore.wetyper.LogoMode.DEFAULT -> -1
                                    }
                                    M3Text("工具栏 Logo 类型", colors.onSurface, 15, FontWeight.SemiBold)
                                    Spacer(Modifier.height(3.dp))
                                    M3Text("再次点击当前类型可恢复默认 Logo", colors.onSurfaceVariant, 12, maxLines = 2)
                                    Spacer(Modifier.height(10.dp))
                                    InlineSegmentedTabs(
                                        labels = listOf("无标", "P 标", "自定义"),
                                        selectedIndex = logoMode,
                                        colors = colors,
                                        onSelect = { selected ->
                                            val next = if (selected == logoMode) -1 else selected
                                            if (next == 2 && customLogoPath.isBlank()) {
                                                if (requireActivated()) logoPickerLauncher.launch(arrayOf("image/*", "application/octet-stream"))
                                            } else {
                                                applyLogoModeSelection(next)
                                            }
                                        }
                                    )
                                    AnimatedVisibility(visible = customLogoEnabled && customLogoAvailable) {
                                        Column(Modifier.fillMaxWidth()) {
                                    Spacer(Modifier.height(10.dp))
                                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                                        val stackActions = SettingsTabletLayoutPolicy.appearanceActionsStacked(maxWidth.value.roundToInt())
                                        if (stackActions) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                TaskActionButton(
                                                    title = "选择 Logo 文件",
                                                    summary = "导入本地图片或 GIF",
                                                    colors = colors,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    onClick = {
                                                        if (requireActivated()) {
                                                            logoPickerLauncher.launch(arrayOf("image/*", "application/octet-stream"))
                                                        }
                                                    }
                                                )
                                                TaskActionButton(
                                                    title = "从 URL 导入 Logo",
                                                    summary = "粘贴图片或 GIF 链接",
                                                    colors = colors,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    onClick = {
                                                        if (requireActivated()) {
                                                            logoUrlInput = ""
                                                            showLogoUrlDialog = true
                                                        }
                                                    }
                                                )
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                TaskActionButton(
                                                    title = "选择 Logo 文件",
                                                    summary = "导入本地图片或 GIF",
                                                    colors = colors,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        if (requireActivated()) {
                                                            logoPickerLauncher.launch(arrayOf("image/*", "application/octet-stream"))
                                                        }
                                                    }
                                                )
                                                TaskActionButton(
                                                    title = "从 URL 导入 Logo",
                                                    summary = "粘贴图片或 GIF 链接",
                                                    colors = colors,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = {
                                                        if (requireActivated()) {
                                                            logoUrlInput = ""
                                                            showLogoUrlDialog = true
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    if (customLogoPath.isNotBlank() || customLogoEnabled) {
                                        Spacer(Modifier.height(8.dp))
                                        TaskActionButton(
                                            title = "清除自定义 Logo",
                                            summary = "恢复原 Logo / P 标逻辑",
                                            colors = colors,
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = {
                                                customLogoPath = ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH
                                                customLogoName = ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME
                                                applyLogoModeSelection(-1)
                                            }
                                        )
                                    }
                                        }
                                    }
                                    M3Divider(colors)
                                    FontModeChoiceCard(
                                        mode = FontModePolicy.fromLegacy(systemFontEnabled, customFontEnabled, customFontPath),
                                        customFontName = customFontName,
                                        colors = colors,
                                        onSelect = { mode ->
                                            if (mode == FontMode.CUSTOM && !customFontAvailable) {
                                                if (requireActivated()) fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                                            } else {
                                                systemFontEnabled = mode == FontMode.SYSTEM
                                                customFontEnabled = mode == FontMode.CUSTOM
                                                prefs.edit()
                                                    .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, systemFontEnabled)
                                                    .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, customFontEnabled && customFontAvailable)
                                                    .commit()
                                                saveSettings(false)
                                            }
                                        }
                                    )
                                    AnimatedVisibility(visible = customFontEnabled && customFontAvailable) {
                                        Column(Modifier.fillMaxWidth()) {
                                            Spacer(Modifier.height(10.dp))
                                            TaskActionButton(
                                                title = "选择字体文件",
                                                summary = "选择 .ttf/.otf 文件",
                                                colors = colors,
                                                modifier = Modifier.fillMaxWidth(),
                                                onClick = {
                                                    if (requireActivated()) {
                                                        fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                                                    }
                                                }
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            TaskActionButton(
                                                title = "清除自定义字体",
                                                summary = "恢复默认 / 系统字体模式",
                                                colors = colors,
                                                modifier = Modifier.fillMaxWidth(),
                                                onClick = {
                                                    customFontEnabled = false
                                                    customFontPath = ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH
                                                    customFontName = ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME
                                                    prefs.edit()
                                                        .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, false)
                                                        .putString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH)
                                                        .putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME)
                                                        .commit()
                                                    saveSettings(false)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                    if (appearanceEnabled) {
                        M3Divider(colors)
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.End) {
                            TextButton("重置外观设置", colors) { showResetAppearanceDialog = true }
                        }
                    }
                            }
                        }
                        }
                    }
                }
            }
        }
        }
        }
        if (settingsPage == 3) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(settingsSearchExpanded) {
                        if (settingsSearchExpanded) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                settingsSearchExpanded = false
                                focusManager.clearFocus(force = true)
                            }
                        }
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = readingContentWidth)) {
                Column(Modifier.fillMaxWidth()) {
                    AboutGroupTitle(
                        title = "界面呈现",
                        summary = "主题、渲染与动画",
                        colors = colors
                    )
                ResponsiveSettingsTwoColumnLayout(enabled = responsiveTwoPane, left = {
                    Column(Modifier.fillMaxWidth()) {
                    ColorSystemPreferenceCard(
                        modifier = Modifier.searchCardAnchor("settings-ui").searchHighlight("settings-ui"),
                        uiEngine = settingsUiEngine,
                        themeMode = settingsThemeMode,
                        colorSpec = settingsColorSpec,
                        paletteStyle = settingsPaletteStyle,
                        colors = colors,
                        onUiEngineSelect = { index ->
                            settingsUiEngine = index.coerceIn(0, 1)
                            prefs.edit().putInt("settings_ui_engine", settingsUiEngine).apply()
                        },
                        onThemeModeSelect = { index ->
                            settingsThemeMode = when (index.coerceIn(0, 2)) {
                                0 -> SETTINGS_THEME_MODE_LIGHT
                                1 -> SETTINGS_THEME_MODE_DARK
                                else -> SETTINGS_THEME_MODE_SYSTEM
                            }
                            prefs.edit().putInt(KEY_SETTINGS_THEME_MODE, settingsThemeMode).apply()
                        },
                        onColorSpecSelect = { index ->
                            settingsColorSpec = if (index == 1 && settingsPaletteStyle in 4..8) 0 else index.coerceIn(0, 1)
                            prefs.edit().putInt("settings_color_spec", settingsColorSpec).apply()
                            if (index == 1 && settingsPaletteStyle in 4..8) {
                                publishTopbarStatus("当前调色板不支持 2025，已回退到 Material 3 (2021)")
                            }
                        },
                        onPaletteClick = { showPaletteStyleMenu = true }
                    )
                    if (showPaletteStyleMenu) {
                        PaletteStyleChoiceDialog(
                            selectedIndex = settingsPaletteStyle,
                            colors = colors,
                            onDismiss = { showPaletteStyleMenu = false },
                            onSelect = { index ->
                                settingsPaletteStyle = index
                                if (settingsColorSpec == 1 && index in 4..8) settingsColorSpec = 0
                                prefs.edit()
                                    .putInt("settings_palette_style", settingsPaletteStyle)
                                    .putInt("settings_color_spec", settingsColorSpec)
                                    .apply()
                                showPaletteStyleMenu = false
                            }
                        )
                    }
                    M3Divider(colors)
                    SettingsBackgroundImageCard(
                        modifier = Modifier.searchCardAnchor("settings-ui-background").searchHighlight("settings-ui-background"),
                        backgroundName = settingsBackgroundName,
                        hasBackground = settingsBackgroundPath.isNotBlank(),
                        expanded = settingsBackgroundCardExpanded,
                        blurAmount = settingsBackgroundBlurAmount,
                        brightness = settingsBackgroundBrightness,
                        scaleMode = settingsBackgroundScaleMode,
                        colors = colors,
                        onExpandedChange = { expanded ->
                            settingsBackgroundCardExpanded = expanded
                            prefs.edit().putBoolean(KEY_SETTINGS_BACKGROUND_CARD_EXPANDED, expanded).apply()
                        },
                        onChoose = {
                            if (requireActivated()) settingsBackgroundPickerLauncher.launch(arrayOf("image/*", "video/*"))
                        },
                        onClear = {
                            if (requireActivated() && settingsBackgroundPath.isNotBlank()) {
                                runCatching { File(settingsBackgroundPath).delete() }
                                settingsBackgroundPath = ""
                                settingsBackgroundName = ""
                                prefs.edit()
                                    .remove("settings_page_background_path")
                                    .remove("settings_page_background_name")
                                    .commit()
                            }
                        },
                        onBlurChange = { settingsBackgroundBlurAmount = it },
                        onBlurDragEnd = {
                            prefs.edit().putInt(KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT, settingsBackgroundBlurAmount).apply()
                        },
                        onBrightnessChange = { settingsBackgroundBrightness = it },
                        onBrightnessDragEnd = {
                            prefs.edit().putInt(KEY_SETTINGS_BACKGROUND_BRIGHTNESS, settingsBackgroundBrightness).apply()
                        },
                        onScaleModeSelect = { index ->
                            val next = sanitizeSettingsBackgroundScaleMode(index)
                            if (next != settingsBackgroundScaleMode) {
                                settingsBackgroundScaleMode = next
                                prefs.edit().putInt(KEY_SETTINGS_BACKGROUND_SCALE_MODE, next).apply()
                            }
                        }
                    )
                    M3Divider(colors)
                    SettingsInterfaceEffectCard(
                        modifier = Modifier
                            .searchCardAnchor("settings-ui-effect")
                            .searchCardAnchor("settings-ui-render-quality")
                            .searchCardAnchor("settings-ui-motion-speed")
                            .searchHighlight("settings-ui-effect")
                            .searchHighlight("settings-ui-render-quality")
                            .searchHighlight("settings-ui-motion-speed"),
                        effect = settingsBottomBarEffect,
                        effectiveRenderer = LocalSettingsSurfacePlan.current.effectiveRenderer,
                        uiEngine = settingsUiEngine,
                        cardBlurPercent = settingsCardBlurPercent,
                        solidOpacity = settingsCardSolidOpacity,
                        renderQuality = settingsRenderQuality,
                        motionSpeed = settingsMotionSpeed,
                        colors = colors,
                        menuExpanded = showInterfaceEffectMenu,
                        strengthExpanded = interfaceEffectStrengthExpanded,
                        onMenuExpandedChange = { showInterfaceEffectMenu = it },
                        onStrengthExpandedChange = { expanded ->
                            interfaceEffectStrengthExpanded = expanded
                            prefs.edit().putBoolean(KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED, expanded).apply()
                        },
                        onEffectSelect = { effect ->
                            showInterfaceEffectMenu = false
                            scope.launch {
                                yield()
                                settingsBottomBarEffect = SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effect)
                                prefs.edit()
                                    .putInt(KEY_SETTINGS_BOTTOM_BAR_EFFECT, settingsBottomBarEffect)
                                    .putBoolean(
                                        "settings_card_glass_enabled",
                                        SettingsSurfaceMaterialPolicy.legacyCardGlassEnabledFor(settingsBottomBarEffect)
                                    )
                                    .commit()
                                settingsBottomBarEffect = applyMaterialStartupRecovery(
                                    prefs,
                                    explicitUserAttempt = true,
                                    stage = "user_interface_effect_select"
                                )
                                interfaceEffectSetter(settingsBottomBarEffect)
                                publishTopbarStatus(
                                    "已应用界面效果：${bottomBarEffectLabel(settingsBottomBarEffect, settingsUiEngine)}"
                                )
                            }
                        },
                        onCardBlurChange = { percent ->
                            settingsCardBlurPercent = SettingsBlurPreferencePolicy.sanitizePercent(percent)
                        },
                        onCardBlurDragEnd = {
                            prefs.edit().putInt(KEY_SETTINGS_CARD_BLUR_AMOUNT, settingsCardBlurPercent).apply()
                        },
                        onSolidOpacityChange = { settingsCardSolidOpacity = it.coerceIn(0, 255) },
                        onSolidOpacityDragEnd = {
                            prefs.edit().putInt(KEY_SETTINGS_CARD_SOLID_OPACITY, settingsCardSolidOpacity).apply()
                        },
                        onRenderQualitySelect = { index ->
                            val next = index.coerceIn(0, 2)
                            if (next != settingsRenderQuality) {
                                settingsRenderQuality = next
                                prefs.edit().putInt(KEY_SETTINGS_RENDER_QUALITY, next).apply()
                            }
                        },
                        onMotionSpeedSelect = { index ->
                            val next = index.coerceIn(0, 2)
                            if (next != settingsMotionSpeed) {
                                settingsMotionSpeed = next
                                prefs.edit().putInt(KEY_SETTINGS_MOTION_SPEED, next).apply()
                            }
                        }
                    )
                    M3Divider(colors)
                    }
                }, right = {
                    Column(Modifier.fillMaxWidth()) {
                    ExperimentalFeaturesOverviewCard(
                        modifier = Modifier.searchCardAnchor("experimental-clipboard-history").searchCardAnchor("experimental-root-dictionary").searchHighlight("experimental-clipboard-history").searchHighlight("experimental-root-dictionary"),
                        expanded = experimentalFeaturesExpanded,
                        onExpandedChange = { expanded ->
                            experimentalFeaturesExpanded = expanded
                            prefs.edit().putBoolean(KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED, expanded).apply()
                        },
                        colors = colors,
                        clipboardBusy = clipboardHistoryBusy,
                        clipboardCount = clipboardHistoryEntries.size,
                        dictionaryBusy = dictionaryBusy,
                        dictionaryStatus = dictionaryRoot.lastStatus,
                        dictionaryDirectoryCount = dictionaryDirs.size,
                        debugLogEnabled = debugLogEnabled,
                        debugLogMaxMb = debugLogMaxMb,
                        onDebugLogMaxMbChange = { selected ->
                            val sanitized = DebugLogRetentionPolicy.sanitizeMaxMb(selected)
                            if (bump(prefs.edit().putInt(ActionConfig.KEY_DEBUG_LOG_MAX_MB, sanitized)).commit()) {
                                debugLogMaxMb = sanitized
                                PersistentDebugLogger.configure(context, debugLogEnabled, debugLogMaxMb)
                                ActionConfig.makePrefsReadable(context)
                                broadcast(ActionConfig.ACTION_RELOAD)
                            }
                        },
                        onDebugLogEnabledChange = { enabled ->
                            if (!requireActivated()) return@ExperimentalFeaturesOverviewCard
                            val saved = bump(
                                prefs.edit().putBoolean(ActionConfig.KEY_DEBUG_LOG_ENABLED, enabled)
                            ).commit()
                            if (saved) {
                                debugLogEnabled = enabled
                                PersistentDebugLogger.configure(context, enabled, debugLogMaxMb)
                                ActionConfig.makePrefsReadable(context)
                                broadcast(ActionConfig.ACTION_RELOAD)
                                publishTopbarStatus(
                                    if (enabled) "调试模式已开启：Download/WeTyper"
                                    else "调试模式已关闭"
                                )
                            } else {
                                publishTopbarStatus("调试日志设置保存失败")
                            }
                        },
                        onRequestClipboardHistory = {
                            if (!requireActivated() || clipboardHistoryBusy) return@ExperimentalFeaturesOverviewCard
                            clipboardHistoryBusy = true
                            scope.launch {
                                when (val result = WeTypeClipboardHistoryClient.request(context)) {
                                    is WeTypeClipboardHistoryResult.Success -> {
                                        clipboardHistoryEntries = result.entries
                                        publishTopbarStatus("已读取 ${result.entries.size} 条完整剪贴板历史")
                                    }
                                    is WeTypeClipboardHistoryResult.Failure -> publishTopbarStatus(result.reason)
                                }
                                clipboardHistoryBusy = false
                            }
                        },
                        onExportClipboardHistory = {
                            if (clipboardHistoryEntries.isNotEmpty()) {
                                clipboardHistoryExportLauncher.launch("WeTyper_完整剪贴板历史_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.json")
                            }
                        },
                        onRequestRootAndDiscover = {
                            if (!requireActivated() || dictionaryBusy) return@ExperimentalFeaturesOverviewCard
                            dictionaryBusy = true
                            scope.launch {
                                dictionaryDirs = withContext(Dispatchers.IO) {
                                    if (dictionaryRoot.requestRoot()) dictionaryRoot.discover() else emptyList()
                                }
                                dictionaryBusy = false
                                publishTopbarStatus(dictionaryRoot.lastStatus)
                            }
                        },
                        onExportDictionaryText = {
                            if (dictionaryDirs.isNotEmpty()) dictionaryReadableExportLauncher.launch("WeTyper_词库_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.txt")
                        },
                        onBackupDictionary = {
                            if (dictionaryDirs.isNotEmpty()) dictionaryRawBackupLauncher.launch("WeTyper_词库备份_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.zip")
                        },
                        onRestoreDictionary = {
                            if (requireActivated()) dictionaryRestorePickerLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                        }
                    )
                    M3Divider(colors)
                    AboutGroupTitle(
                        title = "配置与云同步",
                        summary = "JSON、WebDAV 备份与恢复",
                        colors = colors
                    )
                    LockedSettingsGroup(
                        locked = !isActivated,
                        colors = colors,
                        onLockedClick = ::promptActivation
                    ) {
                        PairedPreferenceRow(
                            modifier = Modifier.searchCardAnchor("config-export").searchCardAnchor("config-import").searchHighlight("config-export").searchHighlight("config-import"),
                            firstTitle = "导出配置",
                            firstSummary = "选择分类备份 JSON",
                            secondTitle = "导入配置",
                            secondSummary = "选择分类应用 JSON",
                            colors = colors,
                            onFirstClick = {
                                exportCategories = ConfigCategory.allIds
                                showExportCategoryDialog = true
                            },
                            onSecondClick = {
                                importCategories = ConfigCategory.allIds
                                showImportCategoryDialog = true
                            }
                        )
                        M3Divider(colors)
                        WebDavBackupCard(
                            modifier = Modifier.searchCardAnchor("webdav-backup").searchHighlight("webdav-backup"),
                            colors = colors,
                            onOpenConfig = { showWebDavDialog = true },
                            onRestoreApplied = ::applyImportedConfig,
                            onShowToast = { publishTopbarStatus(it) }
                        )
                    }
                    Spacer(Modifier.navigationBarsPadding())
                    }
                })
                }
            }
            }
        }
        }
        }
        FloatingSettingsBottomBar(
            labels = settingsPageLabels,
            selectedIndex = settingsPage.coerceIn(0, settingsPageLabels.lastIndex),
            animatedSelectedPosition = bottomBarSelectedPosition,
            colors = colors,
            backdrop = settingsBackdrop,
            effectType = settingsBottomBarEffect,
            visible = bottomBarVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(bottomBarWidth)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
                .graphicsLayer {
                    // Visibility may fade, but the floating bar never lifts, drops, or scales.
                    // Selection/material response is owned below and remains strictly planar.
                    alpha = bottomBarVisibilityProgress
                },
            onCollapseExpandedGroups = ::collapseExpandedGroups,
            onSelect = { index ->
                val page = index.coerceIn(0, settingsPageLabels.lastIndex)
                if (settingsSearchExpanded) {
                    settingsSearchExpanded = false
                    focusManager.clearFocus(force = true)
                }
                if (settingsPage != page) {
                    settingsPage = page
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        yield()
                        listState.scrollToItem(0)
                    }
                }
            }
        )
    }
    if (showDictionaryRestoreConfirm) {
        AlertDialog(
            onDismissRequest = {
                showDictionaryRestoreConfirm = false
                pendingDictionaryRestore = null
            },
            title = { M3Text("确认恢复 Root 词库？", colors.onSurface, 19, FontWeight.SemiBold) },
            text = {
                M3Text(
                    "实验性功能可能失败。恢复会强制停止微信输入法，并在替换前要求保存当前词库回滚备份；路径、哈希、空间或权限校验任一失败都会停止操作。",
                    colors.onSurfaceVariant,
                    13,
                    maxLines = 8
                )
            },
            confirmButton = {
                FilledButton("继续并选择回滚备份位置", colors) {
                    showDictionaryRestoreConfirm = false
                    dictionaryRestoreRollbackLauncher.launch("WeTyper_恢复前回滚_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.zip")
                }
            },
            dismissButton = {
                TextButton("取消", colors) {
                    showDictionaryRestoreConfirm = false
                    pendingDictionaryRestore = null
                }
            },
            containerColor = colors.surface
        )
    }
    if (showExportCategoryDialog) {
        ConfigCategoryDialog(
            title = "选择导出内容",
            selected = exportCategories,
            colors = colors,
            onSelectedChange = { exportCategories = it },
            onDismiss = { showExportCategoryDialog = false },
            onConfirm = {
                if (exportCategories.isNotEmpty()) {
                    showExportCategoryDialog = false
                    val name = "WeTyper方案_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.json"
                    exportConfigLauncher.launch(name)
                }
            }
        )
    }
    if (showImportCategoryDialog) {
        ConfigCategoryDialog(
            title = "选择导入内容",
            selected = importCategories,
            colors = colors,
            onSelectedChange = { importCategories = it },
            onDismiss = { showImportCategoryDialog = false },
            onConfirm = {
                if (importCategories.isNotEmpty()) {
                    showImportCategoryDialog = false
                    importConfigLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                }
            }
        )
    }
    if (showResetAppearanceDialog) {
        ResetAppearanceDialog(
            colors = colors,
            onDismiss = { showResetAppearanceDialog = false },
            onConfirm = {
                if (!requireActivated()) {
                    showResetAppearanceDialog = false
                    return@ResetAppearanceDialog
                }
                showResetAppearanceDialog = false
                resetAppearance(prefs)
                appearanceEnabled = ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
                APPEARANCE_SECTION_GATE_KEYS.forEach { key ->
                    appearanceSectionEnabled[key] = true
                }
                appearanceResetToken++
                saveSettings(false)
            }
        )
    }
    if (showWebDavDialog) {
        WebDavSettingsDialog(
            colors = colors,
            prefs = prefs,
            onDismiss = { showWebDavDialog = false },
            onShowToast = { publishTopbarStatus(it) }
        )
    }
}
}


@Composable
private fun settingsCardOpacityFactor(): Float =
    LocalSettingsCardSolidOpacity.current.coerceIn(0, 255) / 255f

@Composable
private fun Modifier.settingsSceneMaterial(
    scene: SettingsSurfaceMaterialPolicy.Scene,
    containerColor: Color,
    shape: Shape,
    modifierFallbackAlpha: Float = 1f,
    dynamicGlowAlpha: Float = 1f
): Modifier {
    val plan = LocalSettingsSurfacePlan.current
    val uiEngine = LocalSettingsUiEngine.current
    val uiRenderer = SettingsThemeRendererPolicy.rendererFor(uiEngine)
    val material3Ui = uiRenderer == SettingsThemeRendererPolicy.Renderer.Material3
    val miuixUi = uiRenderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val requestedRenderer = when (scene) {
        SettingsSurfaceMaterialPolicy.Scene.PageBackground -> plan.effectiveRenderer
        SettingsSurfaceMaterialPolicy.Scene.PrimaryCard,
        SettingsSurfaceMaterialPolicy.Scene.ExpandableCard,
        SettingsSurfaceMaterialPolicy.Scene.SearchResult -> plan.primaryRenderer
        SettingsSurfaceMaterialPolicy.Scene.FloatingBottomBar -> plan.effectiveRenderer
        SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight -> plan.controlRenderer
        SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay,
        SettingsSurfaceMaterialPolicy.Scene.TopbarCapsule,
        SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface,
        SettingsSurfaceMaterialPolicy.Scene.OperationFeedback -> plan.secondaryRenderer
    }
    val renderer = requestedRenderer
    val variant = when (scene) {
        SettingsSurfaceMaterialPolicy.Scene.PageBackground -> SettingsSurfaceMaterialPolicy.Variant.PageBackground
        SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight,
        SettingsSurfaceMaterialPolicy.Scene.OperationFeedback -> SettingsSurfaceMaterialPolicy.Variant.OperationFeedback
        SettingsSurfaceMaterialPolicy.Scene.FloatingBottomBar -> SettingsSurfaceMaterialPolicy.Variant.ControlSelection
        SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay,
        SettingsSurfaceMaterialPolicy.Scene.TopbarCapsule,
        SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface -> SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay
        else -> SettingsSurfaceMaterialPolicy.Variant.PrimarySurface
    }
    val tokens = SettingsSurfaceMaterialPolicy.tokens(
        variant,
        uiEngine,
        renderer,
        materialBlurPercent = LocalSettingsCardBlurPercent.current,
        renderQuality = LocalSettingsRenderQuality.current
    )
    val phase = LocalSettingsCardDynamicGlowPhase.current
    val activeGlow = LocalSettingsDynamicGlowActive.current &&
        renderer == SettingsSurfaceMaterialPolicy.Renderer.DynamicGlow
    val glowModel = SettingsSurfaceMaterialPolicy.dynamicGlowMotion(
        phaseRadians = phase,
        quality = LocalSettingsRenderQuality.current,
        visible = activeGlow,
        reduceMotion = LocalSettingsMotionSpeed.current == 0,
        secondarySurface = variant == SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay
    )
    val isLight = MaterialTheme.colorScheme.surface.luminance() >= 0.5f
    val outlineColor = MaterialTheme.colorScheme.outline
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceTintColor = MaterialTheme.colorScheme.surfaceTint
    val sharedBackdrop = LocalSettingsBackdrop.current
    val opacityFactor = when (scene) {
        SettingsSurfaceMaterialPolicy.Scene.PrimaryCard,
        SettingsSurfaceMaterialPolicy.Scene.ExpandableCard,
        SettingsSurfaceMaterialPolicy.Scene.SearchResult,
        SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay,
        SettingsSurfaceMaterialPolicy.Scene.TopbarCapsule,
        SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface -> settingsCardOpacityFactor()
        SettingsSurfaceMaterialPolicy.Scene.PageBackground,
        SettingsSurfaceMaterialPolicy.Scene.FloatingBottomBar,
        SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight,
        SettingsSurfaceMaterialPolicy.Scene.OperationFeedback -> 1f
    }
    val effectiveFallbackAlpha = modifierFallbackAlpha * opacityFactor
    val fallback = when (renderer) {
        SettingsSurfaceMaterialPolicy.Renderer.FollowSolid -> containerColor.copy(alpha = effectiveFallbackAlpha)
        SettingsSurfaceMaterialPolicy.Renderer.DynamicGlow -> if (variant == SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay) {
            containerColor.copy(alpha = glowModel.secondaryTintAlpha * effectiveFallbackAlpha)
        } else Color.Transparent
        SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass,
        SettingsSurfaceMaterialPolicy.Renderer.LiquidGlass -> containerColor.copy(alpha = tokens.fallbackSurfaceAlpha * effectiveFallbackAlpha)
    }
    val materialBase = clip(shape)
        .then(
            when {
                renderer == SettingsSurfaceMaterialPolicy.Renderer.LiquidGlass && sharedBackdrop != null -> {
                    Modifier.drawBackdrop(
                        backdrop = sharedBackdrop,
                        shape = { shape },
                        effects = {
                            vibrancy()
                            blur(tokens.blurRadiusDp.dp.toPx())
                        },
                        highlight = { Highlight.Default.copy(alpha = tokens.highlightAlpha.coerceAtLeast(0.20f)) },
                        innerShadow = { InnerShadow(radius = 4.dp, alpha = if (isLight) 0.14f else 0.20f) },
                        onDrawSurface = {
                            val neutralSurface = if (isLight) Color.White else Color.Black
                            drawRect(neutralSurface.copy(alpha = (if (variant == SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay) 0.10f else 0.075f) * opacityFactor))
                        }
                    )
                }
                renderer == SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass && sharedBackdrop != null -> {
                    Modifier.drawBackdrop(
                        backdrop = sharedBackdrop,
                        shape = { shape },
                        effects = { blur(tokens.blurRadiusDp.dp.toPx()) },
                        highlight = { Highlight.Default.copy(alpha = tokens.highlightAlpha.coerceAtLeast(0.14f)) },
                        innerShadow = { InnerShadow(radius = 3.dp, alpha = if (isLight) 0.10f else 0.16f) },
                        onDrawSurface = {
                            val neutralSurface = if (isLight) Color.White else Color.Black
                            drawRect(
                                neutralSurface.copy(
                                    alpha = (if (variant == SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay) 0.12f else 0.095f) * opacityFactor
                                )
                            )
                        }
                    )
                }
                else -> Modifier.background(fallback)
            }
        )
    return materialBase
        .drawWithCache {
            val radius = tokens.cornerRadiusDp.dp.toPx()
            val highlight = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = tokens.highlightAlpha), Color.Transparent)
            )
            val primary = containerColor
            val tertiary = if (containerColor.luminance() >= 0.5f) lerp(containerColor, Color.Black, 0.34f) else lerp(containerColor, Color.White, 0.34f)
            val border = when (renderer) {
                SettingsSurfaceMaterialPolicy.Renderer.DynamicGlow -> primary.copy(alpha = tokens.borderAlpha.coerceAtLeast(0.18f))
                SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass,
                SettingsSurfaceMaterialPolicy.Renderer.LiquidGlass -> Color.White.copy(alpha = if (isLight) 0.16f else 0.09f)
                SettingsSurfaceMaterialPolicy.Renderer.FollowSolid -> outlineColor.copy(alpha = tokens.borderAlpha)
            }
            val material3Tonal = if (material3Ui && renderer == SettingsSurfaceMaterialPolicy.Renderer.FollowSolid &&
                variant != SettingsSurfaceMaterialPolicy.Variant.PageBackground
            ) {
                Brush.verticalGradient(
                    listOf(
                        surfaceTintColor.copy(alpha = if (isLight) 0.070f else 0.105f),
                        primaryColor.copy(alpha = if (isLight) 0.035f else 0.060f),
                        Color.Transparent
                    )
                )
            } else null
            val miuixTonal = if (miuixUi && renderer == SettingsSurfaceMaterialPolicy.Renderer.FollowSolid &&
                variant != SettingsSurfaceMaterialPolicy.Variant.PageBackground
            ) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.18f else 0.055f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (isLight) 0.020f else 0.10f)
                    )
                )
            } else null
            val glow = if (activeGlow) Brush.radialGradient(
                listOf(
                    Color.White.copy(alpha = glowModel.ambientAlpha * 0.64f * dynamicGlowAlpha),
                    primary.copy(alpha = glowModel.ambientAlpha * dynamicGlowAlpha),
                    Color.Transparent
                ),
                center = Offset(size.width * glowModel.primaryX, size.height * glowModel.primaryY),
                radius = size.maxDimension * 0.92f
            ) else null
            val secondaryGlow = if (activeGlow && glowModel.drawSecondary) Brush.radialGradient(
                listOf(
                    tertiary.copy(alpha = glowModel.ambientAlpha * 0.58f * dynamicGlowAlpha),
                    Color.Transparent
                ),
                center = Offset(size.width * glowModel.secondaryX, size.height * glowModel.secondaryY),
                radius = size.maxDimension * 0.68f
            ) else null
            val liquidCaustic = if (renderer == SettingsSurfaceMaterialPolicy.Renderer.LiquidGlass) {
                Brush.linearGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isLight) 0.18f else 0.10f),
                        primary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    start = Offset(-size.width * 0.12f, -size.height * 0.18f),
                    end = Offset(size.width * 0.76f, size.height * 1.08f)
                )
            } else null
            onDrawBehind {
                drawRoundRect(highlight, cornerRadius = CornerRadius(radius, radius))
                material3Tonal?.let { drawRoundRect(it, cornerRadius = CornerRadius(radius, radius)) }
                miuixTonal?.let { drawRoundRect(it, cornerRadius = CornerRadius(radius, radius)) }
                liquidCaustic?.let {
                    drawRoundRect(it, cornerRadius = CornerRadius(radius, radius), blendMode = BlendMode.Plus)
                }
                glow?.let { drawRoundRect(it, cornerRadius = CornerRadius(radius, radius), blendMode = BlendMode.Plus) }
                secondaryGlow?.let { drawRoundRect(it, cornerRadius = CornerRadius(radius, radius), blendMode = BlendMode.Plus) }
                drawRoundRect(border, style = Stroke(width = 1.dp.toPx()), cornerRadius = CornerRadius(radius, radius))
            }
        }
}

@Composable
private fun Modifier.settingsSecondarySurfaceMaterial(
    containerColor: Color,
    shape: Shape? = null
): Modifier {
    val resolvedShape = shape ?: settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    val renderer = LocalSettingsSurfacePlan.current.secondaryRenderer
    val tokens = SettingsSurfaceMaterialPolicy.tokens(
        SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay,
        LocalSettingsUiEngine.current,
        renderer,
        materialBlurPercent = LocalSettingsCardBlurPercent.current,
        renderQuality = LocalSettingsRenderQuality.current
    )
    val stableCorner = tokens.cornerRadiusDp
    // Secondary popups/menus share the scene renderer: frosted/liquid use a light shared-backdrop
    // equivalent, dynamic glow uses the single page clock, and no popup creates its own backdrop/lens.
    // Brush.verticalGradient is applied inside settingsSceneMaterial with stableCorner-token geometry.
    return settingsSceneMaterial(
        scene = SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay,
        containerColor = containerColor,
        shape = resolvedShape
    )
}

@Composable
private fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shape: Shape? = null
) {
    val rendererToken = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    val miuix = rendererToken.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val unifiedShape = shape ?: settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    var dialogEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { dialogEntered = true }
    val enterProgress by animateFloatAsState(
        targetValue = if (dialogEntered) 1f else 0f,
        animationSpec = spring(
            dampingRatio = if (LocalSettingsMotionSpeed.current == 0) 1f else 0.78f,
            stiffness = settingsMotionSpringStiffness(430f, LocalSettingsMotionSpeed.current),
            visibilityThreshold = 0.001f
        ),
        label = "settings-dialog-damped-enter"
    )
    val dialogMotion = 1f - (1f - enterProgress) * (1f - enterProgress)
    val dialogModifier = Modifier
        .fillMaxWidth()
        .widthIn(min = 280.dp, max = 560.dp)
        .graphicsLayer {
            val settle = 1f - dialogMotion
            translationY = 18.dp.toPx() * settle
            translationX = 8.dp.toPx() * settle * settle * (if (miuix) -1f else 1f)
            scaleX = 0.972f + 0.028f * dialogMotion
            scaleY = 0.962f + 0.038f * dialogMotion
            alpha = 0.66f + 0.34f * dialogMotion
        }
        .settingsSecondarySurfaceMaterial(containerColor, unifiedShape)
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = dialogModifier,
            shape = unifiedShape,
            color = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = rendererToken.dialogHorizontalPaddingDp.dp,
                    vertical = rendererToken.dialogVerticalPaddingDp.dp
                )
            ) {
                title?.invoke()
                if (title != null && text != null) {
                    Spacer(Modifier.height((rendererToken.dialogVerticalPaddingDp / 2).dp))
                }
                text?.invoke()
                if (title != null || text != null) {
                    Spacer(Modifier.height(rendererToken.dialogVerticalPaddingDp.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dismissButton?.invoke()
                    if (dismissButton != null) Spacer(Modifier.width(8.dp))
                    confirmButton()
                }
            }
        }
    }
}

private const val ANCHORED_CHOICE_VISIBLE_ITEM_COUNT = 6.5f
private val ANCHORED_CHOICE_MIN_WIDTH = 220.dp
private val ANCHORED_CHOICE_MAX_WIDTH = 320.dp
private val ANCHORED_CHOICE_HORIZONTAL_MARGIN = 16.dp
private val ANCHORED_CHOICE_ITEM_MIN_HEIGHT = 48.dp

@Composable
private fun AnchoredChoiceMenu(
    expanded: Boolean,
    colors: M3Palette,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    minWidth: Dp = ANCHORED_CHOICE_MIN_WIDTH,
    maxWidth: Dp = ANCHORED_CHOICE_MAX_WIDTH,
    content: @Composable ColumnScope.() -> Unit
) {
    val configuration = LocalConfiguration.current
    val menuShape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    val narrowPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
        configuration.screenWidthDp < 360
    val menuMaxWidth = if (narrowPortrait) {
        (configuration.screenWidthDp.dp - ANCHORED_CHOICE_HORIZONTAL_MARGIN * 2)
            .coerceAtLeast(minWidth)
            .coerceAtMost(maxWidth)
    } else {
        maxWidth
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier
            .widthIn(min = minWidth, max = menuMaxWidth)
            .heightIn(max = ANCHORED_CHOICE_ITEM_MIN_HEIGHT * ANCHORED_CHOICE_VISIBLE_ITEM_COUNT)
            .settingsSecondarySurfaceMaterial(colors.surface, menuShape),
        shape = menuShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp
    ) {
        // DropdownMenu already owns its bounded vertical scroll container. Wrapping its content in
        // another menu column caused two ScrollNodes to be measured through Popup with an infinite
        // height constraint on Android 16 and crashed as soon as an interface effect was chosen.
        content()
    }
}

@Composable
private fun AnchoredChoiceItem(
    title: String,
    colors: M3Palette,
    selected: Boolean = false,
    summary: String? = null,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Column(Modifier.fillMaxWidth()) {
                M3Text(
                    title,
                    if (selected) colors.primary else colors.onSurface,
                    14,
                    if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
                if (!summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 2)
                }
            }
        },
        trailingIcon = {
            if (selected) M3Text("✓", colors.primary, 18, FontWeight.Bold)
        },
        onClick = onClick,
        modifier = Modifier.heightIn(min = if (summary.isNullOrBlank()) ANCHORED_CHOICE_ITEM_MIN_HEIGHT else 56.dp)
    )
}

@Composable
private fun PaletteStyleChoiceDialog(
    selectedIndex: Int,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val labels = listOf(
        "Tonal Spot", "Neutral", "Vibrant", "Expressive", "Rainbow",
        "Fruit Salad", "Monochrome", "Fidelity", "Content"
    )
    AnchoredChoiceMenu(
        expanded = true,
        colors = colors,
        onDismiss = onDismiss
    ) {
        labels.forEachIndexed { index, label ->
            AnchoredChoiceItem(
                title = label,
                colors = colors,
                selected = selectedIndex == index,
                onClick = { onSelect(index) }
            )
        }
    }
}

@Composable
private fun ConfigCategoryDialog(
    title: String,
    selected: Set<String>,
    colors: M3Palette,
    onSelectedChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { M3Text(title, colors.onSurface, 20, FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                ConfigCategory.values().forEach { category ->
                    val checked = category.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectedChange(
                                    if (checked) selected - category.id else selected + category.id
                                )
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { value ->
                                onSelectedChange(
                                    if (value) selected + category.id else selected - category.id
                                )
                            }
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            M3Text(category.title, colors.onSurface, 15, FontWeight.Medium)
                            M3Text(category.summary, colors.onSurfaceVariant, 12, maxLines = 2)
                        }
                    }
                }
                M3Text(
                    "激活码、设备标识和验证时间始终不会导出或覆盖。",
                    colors.onSurfaceVariant,
                    12,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        dismissButton = { TextButton("取消", colors, onDismiss) },
        confirmButton = { FilledButton("继续", colors, onConfirm) },
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
}

@Composable
private fun ResetAppearanceDialog(
    colors: M3Palette,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            M3Text(
                text = "重置外观设置",
                color = colors.onSurface,
                sizeSp = 20,
                weight = FontWeight.SemiBold
            )
        },
        text = {
            M3Text(
                text = "圆角、颜色、模糊、高光与 Logo 设置将恢复默认值。",
                color = colors.onSurfaceVariant,
                sizeSp = 13,
                maxLines = 3
            )
        },
        dismissButton = { TextButton("取消", colors, onDismiss) },
        confirmButton = { FilledButton("重置", colors, onConfirm) },
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
}

@Composable
private fun continuousShape(): Shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)

@Composable
private fun settingsSceneShape(scene: SettingsSurfaceMaterialPolicy.Scene, emphasized: Boolean = false): Shape {
    val engine = LocalSettingsUiEngine.current
    return when (scene) {
    SettingsSurfaceMaterialPolicy.Scene.PageBackground -> SettingsSceneShapeTokens.Page
    SettingsSurfaceMaterialPolicy.Scene.PrimaryCard,
    SettingsSurfaceMaterialPolicy.Scene.ExpandableCard,
    SettingsSurfaceMaterialPolicy.Scene.SearchResult -> SettingsSceneShapeTokens.card(engine, emphasized = emphasized)
    SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay,
    SettingsSurfaceMaterialPolicy.Scene.StartupLoadingSurface -> SettingsSceneShapeTokens.secondaryOverlay(engine)
    SettingsSurfaceMaterialPolicy.Scene.TopbarCapsule,
    SettingsSurfaceMaterialPolicy.Scene.FloatingBottomBar,
    SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight,
    SettingsSurfaceMaterialPolicy.Scene.OperationFeedback -> SettingsSceneShapeTokens.Capsule
}
}

/** Transactional restore: rollback file → apply → auto-rollback on failure. */
private fun restoreConfigBackupTransactional(
    context: Context,
    sanitizedJson: String,
    categories: Set<String>
): Boolean {
    val rollbackFile = File(context.noBackupFilesDir, "webdav_restore_rollback.json")
    try {
        val rollbackJson = JSONObject()
            .put("schema", 1)
            .put("app", "WeTyper")
            .put(ActionConfig.PREFS_NAME, prefsToJson(ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories))
            .put(ActionConfig.PERSONALIZATION_PREFS_NAME, prefsToJson(ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories))
        rollbackFile.writeText(rollbackJson.toString(2), Charsets.UTF_8)
    } catch (_: Throwable) { /* best-effort rollback snapshot */ }

    return try {
        val json = JSONObject(sanitizedJson)
        var changed = false
        if (json.has(ActionConfig.PREFS_NAME)) {
            changed = applyJsonToPrefs(
                json.getJSONObject(ActionConfig.PREFS_NAME),
                ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories
            ) || changed
        }
        if (json.has(ActionConfig.PERSONALIZATION_PREFS_NAME)) {
            changed = applyJsonToPrefs(
                json.getJSONObject(ActionConfig.PERSONALIZATION_PREFS_NAME),
                ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories
            ) || changed
        }
        if (!changed && json.has("swipe_actions")) {
            changed = applyJsonToPrefs(
                json.getJSONObject("swipe_actions"),
                ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories
            )
        }
        if (!changed && json.has("wetype_settings")) {
            changed = applyJsonToPrefs(
                json.getJSONObject("wetype_settings"),
                ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories
            )
        }
        if (json.has("resources")) {
            changed = restoreResourceBundle(context, json.getJSONObject("resources"), categories) || changed
        }
        if (changed) {
            // Config applied through SharedPreferences; reload will be triggered on next access.
        }
        true
    } catch (e: Throwable) {
        try {
            if (rollbackFile.isFile) {
                val rollback = JSONObject(rollbackFile.readText(Charsets.UTF_8))
                if (rollback.has(ActionConfig.PREFS_NAME)) {
                    applyJsonToPrefs(
                        rollback.getJSONObject(ActionConfig.PREFS_NAME),
                        ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories
                    )
                }
                if (rollback.has(ActionConfig.PERSONALIZATION_PREFS_NAME)) {
                    applyJsonToPrefs(
                        rollback.getJSONObject(ActionConfig.PERSONALIZATION_PREFS_NAME),
                        ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories
                    )
                }
                // Config restored through SharedPreferences
            }
        } catch (_: Throwable) { /* rollback itself failed */ }
        false
    }
}

@Composable
private fun AboutGroupTitle(
    title: String,
    summary: String,
    colors: M3Palette
) {
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = token.sectionTitleStartPaddingDp.dp,
                end = token.sectionTitleStartPaddingDp.dp,
                top = 2.dp,
                bottom = 8.dp
            )
    ) {
        M3Text(title, colors.onSurface, 15, FontWeight.SemiBold, maxLines = 2)
        Spacer(Modifier.height(2.dp))
        M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 2)
    }
}

@Composable
private fun WebDavBackupCard(
    modifier: Modifier = Modifier,
    colors: M3Palette,
    onOpenConfig: () -> Unit,
    onRestoreApplied: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { WebDavConfigStore(context) }
    val config = store.load().normalized()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var showConfirm by remember { mutableStateOf(false) }
    val configured = config.address.isNotBlank()
    ToolboxItemSurface(colors = colors) {
        Column(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    M3Text("WebDAV 备份与恢复", colors.onSurface, 16, FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    M3Text(
                        if (configured) "${config.remotePath} · ${config.address}" else "未配置远端，先填写地址与账号",
                        colors.onSurfaceVariant,
                        12,
                        maxLines = 2
                    )
                }
                Surface(
                    shape = SettingsSceneShapeTokens.Capsule,
                    color = if (configured) colors.primary.copy(alpha = 0.13f) else colors.error.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, if (configured) colors.primary.copy(alpha = 0.20f) else colors.error.copy(alpha = 0.22f))
                ) {
                    M3Text(if (configured) "已配置" else "待配置", if (configured) colors.primary else colors.error, 11, FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MaterialButton(
                    onClick = {
                        if (!configured || busy) return@MaterialButton
                        busy = true
                        status = "备份中…"
                        onShowToast("WebDAV 备份中…")
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                WebDavClientProvider.factory().upload(
                                    config,
                                    store.loadPassword(),
                                    exportConfigToJson(context).toByteArray(Charsets.UTF_8)
                                )
                            }
                            status = result.message
                            busy = false
                            onShowToast(if (result.success) "WebDAV 备份完成" else result.message)
                        }
                    },
                    enabled = configured && !busy,
                    modifier = Modifier.weight(1f),
                    shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                ) { M3Text(if (busy && status?.contains("备份") == true) "备份中" else "立即备份", colors.onPrimary, 13, FontWeight.SemiBold) }
                MaterialButton(
                    onClick = {
                        if (!configured || busy) return@MaterialButton
                        busy = true
                        status = "下载备份中…"
                        onShowToast("WebDAV 下载备份中…")
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                WebDavClientProvider.factory().download(config, store.loadPassword())
                            }
                            if (result.success && result.body != null) {
                                val raw = String(result.body!!, Charsets.UTF_8)
                                val validation = WebDavBackupPolicy.validate(raw)
                                if (validation != null) {
                                    status = validation
                                    onShowToast(validation)
                                } else {
                                    pendingRestore = WebDavBackupPolicy.sanitize(raw)
                                    showConfirm = true
                                    status = "已下载备份，等待确认恢复"
                                }
                            } else {
                                status = result.message
                                onShowToast(result.message)
                            }
                            busy = false
                        }
                    },
                    enabled = configured && !busy,
                    modifier = Modifier.weight(1f),
                    shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer)
                ) { M3Text("恢复备份", colors.onPrimaryContainer, 13, FontWeight.SemiBold) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                M3Text(status ?: "恢复前会显示备份摘要，并自动创建回滚文件。", colors.onSurfaceVariant, 12, modifier = Modifier.weight(1f), maxLines = 2)
                MaterialTextButton(onClick = onOpenConfig, enabled = !busy) {
                    M3Text("配置", colors.primary, 13, FontWeight.SemiBold)
                }
            }
        }
    }
    if (showConfirm && pendingRestore != null) {
        val raw = pendingRestore!!
        AlertDialog(
            onDismissRequest = { showConfirm = false; pendingRestore = null },
            title = { M3Text("确认恢复 WebDAV 备份", colors.onSurface, 18, FontWeight.SemiBold) },
            text = {
                M3Text(
                    "将恢复：${WebDavBackupPolicy.summary(raw)}\n恢复前会写入 webdav_restore_rollback.json，失败会自动回滚。",
                    colors.onSurfaceVariant,
                    13,
                    maxLines = 5
                )
            },
            dismissButton = { TextButton("取消", colors) { showConfirm = false; pendingRestore = null } },
            confirmButton = {
                FilledButton("确认恢复", colors) {
                    val sanitized = pendingRestore!!
                    showConfirm = false
                    pendingRestore = null
                    busy = true
                    status = "恢复中…"
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            restoreConfigBackupTransactional(context, sanitized, ConfigCategory.allIds)
                        }
                        if (ok) onRestoreApplied()
                        status = if (ok) "恢复完成" else "恢复失败，已自动回滚"
                        busy = false
                        onShowToast(status ?: "WebDAV 恢复完成")
                    }
                }
            },
            containerColor = colors.surface,
            shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
        )
    }
}

@Composable
private fun WebDavSettingsDialog(
    colors: M3Palette,
    prefs: SharedPreferences,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configStore = remember { WebDavConfigStore(context) }
    val initialConfig = remember { configStore.load() }

    var address by remember { mutableStateOf(initialConfig.address) }
    var username by remember { mutableStateOf(initialConfig.username) }
    var password by remember { mutableStateOf("") }
    var remotePath by remember { mutableStateOf(initialConfig.remotePath.ifBlank { "/WeTyper/backup.json" }) }
    var passwordVisible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val fieldShape = continuousShape()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { M3Text("WebDAV 配置与同步", colors.onSurface, 20, FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("WebDAV 地址") },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline
                    )
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("用户名") },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline
                    )
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = fieldShape,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        MaterialTextButton(onClick = { passwordVisible = !passwordVisible }) {
                            M3Text(
                                if (passwordVisible) "隐藏" else "显示",
                                colors.primary, 12, FontWeight.Medium
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline
                    )
                )
                OutlinedTextField(
                    value = remotePath,
                    onValueChange = { remotePath = it },
                    label = { Text("远端路径") },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline
                    )
                )
                if (statusMsg != null) {
                    M3Text(statusMsg!!, colors.onSurfaceVariant, 12, maxLines = 3)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cfg = WebDavConfig(address, username, remotePath).normalized()
                    val pw = password.toCharArray()
                    MaterialButton(
                        onClick = {
                            if (busy) return@MaterialButton
                            busy = true; statusMsg = "测试中…"
                            scope.launch {
                                val result = WebDavClientProvider.factory().test(cfg, pw)
                                statusMsg = result.message; busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = fieldShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer)
                    ) { M3Text("测试连接", colors.onPrimaryContainer, 13, FontWeight.Medium) }
                    MaterialButton(
                        onClick = {
                            if (busy) return@MaterialButton
                            busy = true
                            val cfg2 = WebDavConfig(address, username, remotePath).normalized()
                            if (password.isNotEmpty()) {
                                configStore.save(cfg2, password.toCharArray())
                            } else {
                                val existing = configStore.loadPassword()
                                if (existing.isNotEmpty()) configStore.save(cfg2, existing)
                                else configStore.save(cfg2, CharArray(0))
                            }
                            statusMsg = "配置已保存"; busy = false
                            onShowToast("WebDAV 配置已保存")
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = fieldShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                    ) { M3Text("保存配置", colors.onPrimary, 13, FontWeight.Medium) }
                }
            }
        },
        dismissButton = { TextButton("关闭", colors) { if (!busy) onDismiss() } },
        confirmButton = {},
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
}

private fun exportConfigToJson(context: Context): String {
    val categories = ConfigCategory.allIds
    return JSONObject()
        .put("schema", 1)
        .put("app", "WeTyper")
        .put("exported_at", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
        .put("categories", org.json.JSONArray(categories.sorted()))
        .put(ActionConfig.PREFS_NAME, prefsToJson(ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories))
        .put(ActionConfig.PERSONALIZATION_PREFS_NAME, prefsToJson(ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories))
        .put("resources", exportResourceBundle(context, categories))
        .toString(2)
}

@Composable
private fun ActivationDialog(
    colors: M3Palette,
    input: String,
    loading: Boolean,
    message: String?,
    onInputChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onActivate: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            M3Text(
                text = "输入激活码",
                color = colors.onSurface,
                sizeSp = 20,
                weight = FontWeight.SemiBold
            )
        },
        text = {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            M3Text(
                text = "格式：XXXX-XXXX-XXXX-XXXX",
                color = colors.onSurfaceVariant,
                sizeSp = 13
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { onInputChange(it.replace(Regex("[^A-Za-z0-9-]"), "")) },
                singleLine = true,
                textStyle = TextStyle(
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp),
                placeholder = { M3Text("请输入激活码", colors.onSurfaceVariant, 16) },
                shape = SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current)
            )
            if (message != null) {
                Spacer(Modifier.height(10.dp))
                M3Text(
                    text = message,
                    color = if (message.startsWith("✅")) colors.success else colors.error,
                    sizeSp = 13,
                    maxLines = 3
                )
            }
        }
        },
        dismissButton = { TextButton("取消", colors, onDismiss) },
        confirmButton = { FilledButton(if (loading) "验证中..." else "激活", colors, onActivate) },
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
}

@Composable
private fun UpdateDialog(
    colors: M3Palette,
    forceUpdate: Boolean,
    currentVersionName: String,
    currentVersionCode: Long,
    updateInfo: UpdateController.UpdateInfo,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit
) {
    val latestLabel = updateInfo.latestVersionName.ifBlank {
        updateInfo.latestVersionCode.takeIf { it > 0 }?.toString().orEmpty()
    }
    val currentLabel = currentVersionName.ifBlank { currentVersionCode.toString() }
    AlertDialog(
        onDismissRequest = {
            if (!forceUpdate) onDismiss()
        },
        title = {
            M3Text(
                text = if (forceUpdate) "需要更新" else "发现新版本",
                color = colors.onSurface,
                sizeSp = 20,
                weight = FontWeight.SemiBold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                M3Text(
                    text = "当前版本：$currentLabel",
                    color = colors.onSurfaceVariant,
                    sizeSp = 13
                )
                if (latestLabel.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    M3Text(
                        text = "最新版本：$latestLabel",
                        color = colors.onSurface,
                        sizeSp = 14,
                        weight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(12.dp))
                M3Text(
                    text = updateInfo.message.ifBlank {
                        if (forceUpdate) "当前版本已不再支持，请更新后继续使用。" else "新版本已可用。"
                    },
                    color = if (forceUpdate) colors.error else colors.onSurfaceVariant,
                    sizeSp = 13,
                    maxLines = 4
                )
                if (updateInfo.changelog.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    M3Text(
                        text = updateInfo.changelog,
                        color = colors.onSurfaceVariant,
                        sizeSp = 13,
                        maxLines = 10
                    )
                }
            }
        },
        dismissButton = if (forceUpdate) null else {
            { TextButton("稍后", colors, onDismiss) }
        },
        confirmButton = {
            FilledButton("立即更新", colors, onUpdate)
        },
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
}

@Composable
private fun Header(
    modifier: Modifier = Modifier,
    colors: M3Palette,
    pageTitle: String,
    pageSubtitle: String,
    isActivated: Boolean,
    moduleUserEnabled: Boolean,
    moduleToggleInProgress: Boolean,
    feedback: String,
    statusPulse: Int,
    consumedStatusPulse: Int,
    onStatusConsumed: (Int) -> Unit,
    searchQuery: String,
    searchResults: List<SettingsSearchIndexPolicy.Entry>,
    searchExpanded: Boolean,
    launcherIconVisible: Boolean,
    silentBackgroundEnabled: Boolean,
    showModuleMenu: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchResultClick: (SettingsSearchIndexPolicy.Entry) -> Unit,
    onSearchClearFocus: () -> Unit,
    onActivateClick: () -> Unit,
    onToggleModuleEnabled: (Boolean) -> Boolean,
    onToggleLauncherIcon: () -> Unit,
    onToggleSilentBackground: () -> Unit,
    onApplyAndReload: () -> Unit,
    onResetAllSettings: () -> Unit,
    onLoadPackagedDefaults: () -> Unit,
    onOpenAboutUrl: (String) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val miuix = LocalSettingsUiEngine.current == 1
    val horizontalPadding = if (miuix) 22.dp else 26.dp
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = if (miuix) 6.dp else 8.dp)
    ) {
        val availableHeaderWidth = maxWidth
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (miuix) 6.dp else 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (pageTitle == "关于") 58.dp else 54.dp)
            ) {
                val actionClusterWidth = if (showModuleMenu) 92.dp else 44.dp
                if (!searchExpanded) {
                    Column(
                        modifier = Modifier
                            .align(if (pageTitle == "关于") Alignment.TopStart else Alignment.CenterStart)
                            .fillMaxWidth()
                            .padding(end = actionClusterWidth + 8.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        if (pageTitle == "关于") {
                            AboutTitleBarIdentityActions(colors, onOpenAboutUrl)
                        } else {
                            // Keep the title stack measurement stable. Animating both its size and
                            // content delayed the destination title's first frame and caused a brief
                            // vertical jitter while the header and action row remeasured each other.
                            M3Text(
                                pageTitle,
                                colors.onSurface,
                                if (miuix) 28 else 26,
                                FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Spacer(Modifier.height(3.dp))
                            M3Text(
                                pageSubtitle,
                                colors.onSurfaceVariant,
                                12,
                                FontWeight.Medium,
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }
                TopbarActionCluster(
                    colors = colors,
                    menuOpen = menuOpen,
                    onMenuOpenChange = { menuOpen = it },
                    searchQuery = searchQuery,
                    searchResults = searchResults,
                    searchExpanded = searchExpanded,
                    launcherIconVisible = launcherIconVisible,
                    silentBackgroundEnabled = silentBackgroundEnabled,
                    showModuleMenu = showModuleMenu,
                    feedback = feedback,
                    onSearchExpandedChange = onSearchExpandedChange,
                    onSearchQueryChange = onSearchQueryChange,
                    onSearchResultClick = onSearchResultClick,
                    onSearchClearFocus = onSearchClearFocus,
                    onToggleLauncherIcon = onToggleLauncherIcon,
                    onToggleSilentBackground = onToggleSilentBackground,
                    onApplyAndReload = onApplyAndReload,
                    onResetAllSettings = onResetAllSettings,
                    onLoadPackagedDefaults = onLoadPackagedDefaults,
                    modifier = if (searchExpanded) {
                        Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxWidth()
                            .zIndex(2f)
                    } else {
                        Modifier
                            .align(if (pageTitle == "关于") Alignment.TopEnd else Alignment.CenterEnd)
                            .width(actionClusterWidth)
                    }
                )
            }
            if (pageTitle == "关于") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActivationChip(isActivated, colors, onActivateClick)
                    Spacer(Modifier.weight(1f).widthIn(min = 8.dp))
                    TopbarStatusCapsule(
                        feedback = feedback,
                        pulse = statusPulse,
                        consumedPulse = consumedStatusPulse,
                        colors = colors,
                        moduleUserEnabled = moduleUserEnabled,
                        moduleToggleInProgress = moduleToggleInProgress,
                        onConsumed = onStatusConsumed,
                        onToggleModuleEnabled = onToggleModuleEnabled,
                        modifier = Modifier.widthIn(max = 520.dp).wrapContentWidth(Alignment.End)
                    )
                }
            }
            if (pageTitle != "关于") {
                TopbarStatusCapsule(
                    feedback = feedback,
                    pulse = statusPulse,
                    consumedPulse = consumedStatusPulse,
                    colors = colors,
                    moduleUserEnabled = moduleUserEnabled,
                    moduleToggleInProgress = moduleToggleInProgress,
                    onConsumed = onStatusConsumed,
                    onToggleModuleEnabled = onToggleModuleEnabled,
                    modifier = Modifier.widthIn(max = 520.dp).wrapContentWidth(Alignment.End).align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun ResponsiveSettingsTwoColumnLayout(
    enabled: Boolean,
    left: @Composable () -> Unit,
    right: @Composable () -> Unit
) {
    if (!enabled) {
        Column(Modifier.fillMaxWidth()) {
            left()
            right()
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SettingsTabletLayoutPolicy.TABLET_PANE_GAP_DP.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            Modifier.weight(1f).widthIn(min = 0.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) { left() }
        Column(
            Modifier.weight(1f).widthIn(min = 0.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) { right() }
    }
}

@Composable
private fun ResponsiveAppearanceSettingsGrid(
    enabled: Boolean,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        Column(Modifier.fillMaxWidth()) { content() }
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = SettingsTabletLayoutPolicy.appearancePaneGapDp(maxWidth.value.roundToInt()).dp
        Layout(
        modifier = Modifier.fillMaxWidth(),
        content = content
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val paneWidth = ((constraints.maxWidth - gapPx) / 2).coerceAtLeast(1)
        val paneConstraints = constraints.copy(minWidth = paneWidth, maxWidth = paneWidth, minHeight = 0)
        val placements = ArrayList<Triple<androidx.compose.ui.layout.Placeable, Int, Int>>(measurables.size)
        var leftY = 0
        var rightY = 0

        // Keep each appearance group in a stable pane for the whole expand/collapse animation.
        // A height-balanced masonry pass re-sorted items while multiple cards collapsed at once
        // in landscape, making the page visibly twitch as intermediate measured heights changed.
        measurables.forEachIndexed { index, measurable ->
            val placeable = measurable.measure(paneConstraints)
            if (index % 2 == 0) {
                placements += Triple(placeable, 0, leftY)
                leftY += placeable.height + gapPx
            } else {
                placements += Triple(placeable, paneWidth + gapPx, rightY)
                rightY += placeable.height + gapPx
            }
        }
        val height = (maxOf(leftY, rightY) - gapPx).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            placements.forEach { (placeable, x, y) -> placeable.placeRelative(x, y) }
        }
    }
    }
}

@Composable
private fun TopbarStatusCapsule(
    feedback: String,
    pulse: Int,
    consumedPulse: Int,
    colors: M3Palette,
    moduleUserEnabled: Boolean,
    moduleToggleInProgress: Boolean,
    onConsumed: (Int) -> Unit,
    onToggleModuleEnabled: (Boolean) -> Boolean,
    modifier: Modifier = Modifier
) {
    val capsuleHoldThresholdMs = 420
    val state = remember(feedback) { SettingsTopbarStatusPolicy.stateFor(feedback) }
    var capsuleHoldActive by remember { mutableStateOf(false) }
    var capsuleHoldProgress by remember { mutableFloatStateOf(0f) }
    var capsuleCommitPending by remember { mutableStateOf(false) }
    val capsuleToggleScope = rememberCoroutineScope()
    val capsuleView = LocalView.current
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    var lifecycleStarted by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            lifecycleStarted = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (!lifecycleStarted) {
                capsuleHoldActive = false
                capsuleHoldProgress = 0f
                capsuleCommitPending = false
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            capsuleHoldActive = false
            capsuleHoldProgress = 0f
            capsuleCommitPending = false
        }
    }
    var expanded by remember { mutableStateOf((pulse > consumedPulse && state.expanded) || !moduleUserEnabled || moduleToggleInProgress) }
    LaunchedEffect(feedback, pulse, moduleUserEnabled, moduleToggleInProgress) {
        if (moduleToggleInProgress) {
            // A module operation deliberately stays the default circular control. Progress is
            // carried only by its edge ring, never by expanding/recomposing the status text.
            expanded = false
            return@LaunchedEffect
        }
        if (!moduleUserEnabled) {
            expanded = true
            return@LaunchedEffect
        }
        val next = SettingsTopbarStatusPolicy.stateFor(feedback)
        val unseen = pulse > consumedPulse
        expanded = unseen && next.expanded
        if (expanded) {
            delay(next.collapseDelayMs)
            expanded = false
            onConsumed(pulse)
        }
    }
    val displayedState = state
    val effectiveKind = when {
        // Module progress is edge-only: preserve the complete idle capsule presentation, including
        // center icon, tint and material, while Persisting/AwaitingReload updates the outer ring.
        moduleToggleInProgress -> SettingsTopbarStatusPolicy.Kind.Idle
        !moduleUserEnabled -> SettingsTopbarStatusPolicy.Kind.Error
        expanded -> displayedState.kind
        else -> SettingsTopbarStatusPolicy.Kind.Idle
    }
    val borderSeed = remember(colors) {
        Color(
            SettingsTopbarStatusPolicy.contrastSafeBorderArgb(
                seedArgb = colors.primary.toArgb(),
                surfaceArgb = colors.surface.toArgb(),
                fallbackArgb = colors.outline.toArgb()
            )
        )
    }
    // Static/loading state is circular; only ordinary feedback grows.
    val shape = if (moduleToggleInProgress) SettingsSceneShapeTokens.Circle else SettingsSceneShapeTokens.Capsule
    Surface(
        modifier = modifier
            .settingsSceneMaterial(
                SettingsSurfaceMaterialPolicy.Scene.TopbarCapsule,
                when (effectiveKind) {
                    SettingsTopbarStatusPolicy.Kind.Error -> colors.error
                    SettingsTopbarStatusPolicy.Kind.Reload -> colors.primaryContainer
                    SettingsTopbarStatusPolicy.Kind.Saving -> colors.surfaceVariant
                    SettingsTopbarStatusPolicy.Kind.Saved -> colors.primary
                    SettingsTopbarStatusPolicy.Kind.Idle -> if (moduleUserEnabled) colors.surface else colors.error
                },
                shape,
                modifierFallbackAlpha = 0.52f,
                dynamicGlowAlpha = 0.55f
            )
            .heightIn(min = 34.dp)
            .widthIn(min = 34.dp)
            .then(if (moduleToggleInProgress) Modifier.size(34.dp) else if (expanded || !moduleUserEnabled) Modifier.widthIn(min = 34.dp, max = 460.dp) else Modifier.wrapContentWidth())
            .clip(shape)
            .semantics { role = Role.Button }
            .pointerInput(moduleToggleInProgress, moduleUserEnabled, feedback, lifecycleStarted) {
                val pointerCoroutineScope = CoroutineScope(currentCoroutineContext())
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (moduleToggleInProgress || capsuleCommitPending || !lifecycleStarted) {
                        waitForUpOrCancellation()
                        return@awaitEachGesture
                    }
                    var committed = false
                    var commitAttempted = false
                    fun commitCapsuleToggle() {
                        if (commitAttempted) return
                        commitAttempted = true
                        committed = true
                        capsuleCommitPending = true
                        // Paint the completed hold ring before changing operation state. Mutating
                        // module state from inside the threshold frame made that same frame perform
                        // the capsule-to-circle remeasure and caused the visible startup hitch.
                        capsuleHoldProgress = 1f
                        capsuleView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        capsuleToggleScope.launch {
                            awaitFrame()
                            val accepted = onToggleModuleEnabled(!moduleUserEnabled)
                            capsuleCommitPending = false
                            if (!accepted) {
                                committed = false
                                capsuleHoldActive = false
                                capsuleHoldProgress = 0f
                            }
                        }
                    }
                    capsuleHoldActive = true
                    capsuleHoldProgress = 0f
                    val holdClock = pointerCoroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            var startedAtNanos = 0L
                            while (isActive && !commitAttempted && lifecycleStarted) {
                                withFrameNanos { frameNanos ->
                                    if (startedAtNanos == 0L) startedAtNanos = frameNanos
                                    capsuleHoldProgress = EdgeLoadingRingMotion.boundedHoldProgress(
                                        elapsedNanos = frameNanos - startedAtNanos,
                                        thresholdMillis = capsuleHoldThresholdMs.toLong()
                                    )
                                }
                                if (capsuleHoldProgress >= 1f && !commitAttempted) {
                                    commitCapsuleToggle()
                                    break
                                }
                            }
                    }
                    try {
                        while (lifecycleStarted) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val owner = event.changes.firstOrNull { it.id == down.id }
                            val hasAdditionalPointer = event.changes.any { it.id != down.id && it.pressed }
                            val ownerInside = owner != null &&
                                owner.position.x >= 0f && owner.position.x <= size.width.toFloat() &&
                                owner.position.y >= 0f && owner.position.y <= size.height.toFloat()
                            when {
                                hasAdditionalPointer || owner == null || !ownerInside || owner.isConsumed -> break
                                !owner.pressed -> {
                                    owner.consume()
                                    break
                                }
                            }
                        }
                    } finally {
                        // ACTION_UP/CANCEL, pointer loss, bounds exit, multi-pointer takeover,
                        // lifecycle stop and disposal all synchronously restore idle hold UI. A
                        // successful commit keeps the completed ring until Persisting replaces it.
                        holdClock.cancel()
                        if (!committed) {
                            capsuleHoldActive = false
                            capsuleHoldProgress = 0f
                        }
                    }
                    // Short tap/up/cancel is intentionally a no-op for both enable and disable.
                }
            }
            .then(
                Modifier.animateContentSize(animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f))
            ),
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderSeed.copy(alpha = if (expanded) 0.70f else 0.36f))
    ) {
        Box {
        Row(
            modifier = Modifier
                .heightIn(min = 34.dp)
                .wrapContentWidth(Alignment.End)
                .padding(horizontal = if (expanded) 11.dp else 8.dp, vertical = if (moduleToggleInProgress) 8.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // A real module operation animates only EdgeLoadingRing. Its center icon deliberately
            // remains the exact idle/action resource throughout Persisting and AwaitingReload.
            val centerIconKind = if (moduleToggleInProgress) {
                TopbarLineIconKind.StatusIdle
            } else {
                when (effectiveKind) {
                    SettingsTopbarStatusPolicy.Kind.Idle -> TopbarLineIconKind.StatusIdle
                    SettingsTopbarStatusPolicy.Kind.Saving -> TopbarLineIconKind.StatusSaving
                    SettingsTopbarStatusPolicy.Kind.Saved -> TopbarLineIconKind.StatusSaved
                    SettingsTopbarStatusPolicy.Kind.Error -> TopbarLineIconKind.StatusError
                    SettingsTopbarStatusPolicy.Kind.Reload -> TopbarLineIconKind.StatusReload
                }
            }
            UnifiedTopbarLineIcon(
                kind = centerIconKind,
                color = when (effectiveKind) {
                    SettingsTopbarStatusPolicy.Kind.Error -> colors.error
                    SettingsTopbarStatusPolicy.Kind.Saved -> colors.success
                    SettingsTopbarStatusPolicy.Kind.Reload -> colors.primary
                    SettingsTopbarStatusPolicy.Kind.Idle -> if (moduleUserEnabled) colors.onSurfaceVariant else colors.error
                    else -> colors.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            AnimatedVisibility(
                visible = expanded,
                enter = expandHorizontally(expandFrom = Alignment.Start, animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f)) +
                    fadeIn(tween(160, easing = EaseOut)) + scaleIn(tween(180, easing = EaseOut), initialScale = 0.96f),
                exit = shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = tween(210, easing = EaseOut)) +
                    fadeOut(tween(120))
            ) {
                M3Text(
                    when {
                        moduleToggleInProgress -> displayedState.message
                        !moduleUserEnabled -> "模块已禁用 · 长按启用"
                        else -> displayedState.message
                    },
                    if (effectiveKind == SettingsTopbarStatusPolicy.Kind.Error) colors.error else colors.onSurface,
                    12,
                    FontWeight.Medium,
                    modifier = Modifier.widthIn(min = 0.dp, max = 420.dp),
                    maxLines = 3
                )
            }
        }
            if (capsuleHoldActive) {
                EdgeLoadingRing(
                    active = true,
                    progress = capsuleHoldProgress,
                    color = colors.primary,
                    modifier = Modifier.matchParentSize()
                )
            } else if (moduleToggleInProgress) {
                EdgeLoadingRing(
                    active = true,
                    progress = null,
                    color = colors.primary,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

/**
 * Small reusable edge-only progress indicator. A single frame clock drives only this Canvas;
 * stopping/removing the task cancels it immediately. [progress] is optional and monotonic.
 */
@Composable
private fun EdgeLoadingRing(
    active: Boolean,
    progress: Float?,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (!active) return
    val context = LocalContext.current
    val view = LocalView.current
    val quality = LocalSettingsRenderQuality.current.coerceIn(0, 2)
    val reduceMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) <= 0f
        }.getOrDefault(false)
    }
    var elapsedMillis by remember { mutableStateOf(0L) }
    var smoothedProgress by remember { mutableStateOf(0f) }
    val targetProgress = progress?.coerceIn(0f, 1f)
    LaunchedEffect(active, targetProgress, reduceMotion, view) {
        var lastFrame = 0L
        while (active && isActive) {
            if (!view.isShown || !view.hasWindowFocus()) {
                // Keep no frame clock while the window is invisible; retain only a low-frequency
                // visibility probe so the same operation can resume if the Activity returns.
                lastFrame = 0L
                delay(250L)
                continue
            }
            withFrameNanos { frameNanos ->
                if (lastFrame != 0L) elapsedMillis += (frameNanos - lastFrame) / 1_000_000L
                lastFrame = frameNanos
                if (targetProgress != null) {
                    smoothedProgress = EdgeLoadingRingMotion.fingerBoundProgress(targetProgress)
                }
            }
            if (reduceMotion && targetProgress == null) break
        }
    }
    val frame = if (targetProgress == null) {
        EdgeLoadingRingMotion.indeterminateFrame(elapsedMillis, quality, reduceMotion)
    } else {
        EdgeLoadingRingMotion.Frame(-90f, 360f * smoothedProgress)
    }
    val density = LocalDensity.current
    val stroke = remember(quality, density) {
        with(density) {
            Stroke(
                width = when (quality) { 0 -> 1.5.dp; 1 -> 1.8.dp; else -> 2.dp }.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
    Canvas(modifier) {
        val inset = stroke.width * 0.5f
        val radius = ((size.height - stroke.width) * 0.5f).coerceAtLeast(0f)
        val edgePath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = inset,
                    top = inset,
                    right = size.width - inset,
                    bottom = size.height - inset,
                    radiusX = radius,
                    radiusY = radius
                )
            )
        }
        if (quality > 0) {
            drawPath(
                edgePath,
                color = color.copy(alpha = if (quality == 2) 0.18f else 0.12f),
                style = stroke
            )
        }
        drawMeasuredEdgePath(
            path = edgePath,
            startFraction = ((frame.startDegrees + 90f) / 360f).floorModOne(),
            sweepFraction = (frame.sweepDegrees / 360f).coerceIn(0f, 1f),
            color = color,
            stroke = stroke
        )
    }
}

private fun Float.floorModOne(): Float = ((this % 1f) + 1f) % 1f

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMeasuredEdgePath(
    path: Path,
    startFraction: Float,
    sweepFraction: Float,
    color: Color,
    stroke: Stroke
) {
    if (sweepFraction <= 0f) return
    val measure = PathMeasure(path.asAndroidPath(), false)
    val length = measure.length
    if (length <= 0f) return
    val start = startFraction.floorModOne() * length
    val sweep = (sweepFraction.coerceIn(0f, 1f) * length).coerceAtMost(length)
    val out = AndroidPath()
    fun addSegment(from: Float, to: Float) {
        if (to > from) measure.getSegment(from, to, out, true)
    }
    val end = start + sweep
    if (end <= length) {
        addSegment(start, end)
    } else {
        addSegment(start, length)
        addSegment(0f, end - length)
    }
    drawPath(out.asComposePath(), color = color, style = stroke)
}

@Composable
private fun CompactAppearanceTitleControls(
    enabled: Boolean,
    dark: Boolean,
    colors: M3Palette,
    onEnabledChange: (Boolean) -> Unit,
    onDarkChange: (Boolean) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Switch(
            checked = enabled,
            onCheckedChange = onEnabledChange,
            modifier = Modifier.scale(0.82f)
        )
        Row(
            modifier = Modifier
                .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                .border(1.dp, colors.outline.copy(alpha = 0.28f), SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("浅" to false, "深" to true).forEach { (label, value) ->
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 26.dp)
                        .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                        .background(if (dark == value) colors.primaryContainer else Color.Transparent)
                        .clickable { onDarkChange(value) },
                    contentAlignment = Alignment.Center
                ) {
                    M3Text(
                        label,
                        if (dark == value) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        12,
                        FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTitleBarSwitchControls(
    checked: Boolean,
    colors: M3Palette,
    contentDescription: String,
    onCheckedChange: (Boolean) -> Unit
) {
    @Suppress("UNUSED_VARIABLE") val retainedPalette = colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier
            .scale(0.82f)
            .semantics { this.contentDescription = contentDescription }
    )
}

@Composable
private fun AppearanceSectionSwitch(
    checked: Boolean,
    title: String,
    colors: M3Palette,
    onCheckedChange: (Boolean) -> Unit
) {
    CompactTitleBarSwitchControls(
        checked = checked,
        colors = colors,
        contentDescription = "$title 美化开关",
        onCheckedChange = onCheckedChange
    )
}

@Composable
private fun CompactLightDarkToggle(
    dark: Boolean,
    colors: M3Palette,
    onDarkChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
            .border(1.dp, colors.outline.copy(alpha = 0.28f), SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("浅" to false, "深" to true).forEach { (label, value) ->
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 26.dp)
                    .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                    .background(if (dark == value) colors.primaryContainer else Color.Transparent)
                    .clickable { onDarkChange(value) },
                contentAlignment = Alignment.Center
            ) {
                M3Text(
                    label,
                    if (dark == value) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    12,
                    FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TopbarActionCluster(
    colors: M3Palette,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    searchQuery: String,
    searchResults: List<SettingsSearchIndexPolicy.Entry>,
    searchExpanded: Boolean,
    launcherIconVisible: Boolean,
    silentBackgroundEnabled: Boolean,
    showModuleMenu: Boolean,
    feedback: String,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchResultClick: (SettingsSearchIndexPolicy.Entry) -> Unit,
    onSearchClearFocus: () -> Unit,
    onToggleLauncherIcon: () -> Unit,
    onToggleSilentBackground: () -> Unit,
    onApplyAndReload: () -> Unit,
    onResetAllSettings: () -> Unit,
    onLoadPackagedDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val miuix = LocalSettingsUiEngine.current == 1
    val renderQuality = LocalSettingsRenderQuality.current
    val glassChrome = LocalSettingsBackgroundEnabled.current &&
        LocalSettingsEffectiveSurfaceRenderer.current == SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
    val opacityFactor = settingsCardOpacityFactor()
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .then(
                if (searchExpanded) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier.width(if (showModuleMenu) 92.dp else 44.dp)
                }
            )
            .clip(shape)
            .then(
                if (glassChrome) {
                    Modifier.hazeEffect(
                        state = LocalSettingsHazeState.current,
                        style = HazeStyle(
                            backgroundColor = colors.surface,
                            tint = HazeTint(colors.surface.copy(alpha = (if (miuix) 0.28f else 0.42f) * opacityFactor)),
                            blurRadius = SettingsBlurPreferencePolicy.chromeBlurDp(if (miuix) 18 else 24, renderQuality).dp,
                            noiseFactor = (0.04f * settingsRenderQualityScale(renderQuality)).coerceIn(0.0f, 0.08f),
                            fallbackTint = HazeTint(colors.surface.copy(alpha = (if (miuix) 0.88f else 0.94f) * opacityFactor))
                        )
                    )
                } else {
                    Modifier.settingsSecondarySurfaceMaterial(colors.surface, shape)
                }
            )
            .then(
                if (glassChrome) {
                    Modifier.border(1.dp, Color.White.copy(alpha = if (miuix) 0.12f else 0.14f), shape)
                } else {
                    Modifier.border(1.dp, colors.outline.copy(alpha = 0.12f), shape)
                }
            )
            .animateContentSize(animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TitlebarSearchAffordance(
            query = searchQuery,
            results = searchResults,
            expanded = searchExpanded,
            colors = colors,
            onExpandedChange = onSearchExpandedChange,
            onQueryChange = onSearchQueryChange,
            onResultClick = onSearchResultClick,
            onClearFocus = onSearchClearFocus,
            modifier = if (searchExpanded) Modifier.weight(1f) else Modifier
        )
        if (!searchExpanded) {
            if (showModuleMenu) {
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .width(1.dp)
                        .background(colors.outline.copy(alpha = 0.16f))
                )
                ModuleMenuAnchor(
                    menuOpen = menuOpen,
                    onMenuOpenChange = onMenuOpenChange,
                    colors = colors,
                    launcherIconVisible = launcherIconVisible,
                    silentBackgroundEnabled = silentBackgroundEnabled,
                    feedback = feedback,
                    onToggleLauncherIcon = onToggleLauncherIcon,
                    onToggleSilentBackground = onToggleSilentBackground,
                    onApplyAndReload = onApplyAndReload,
                    onResetAllSettings = onResetAllSettings,
                    onLoadPackagedDefaults = onLoadPackagedDefaults,
                    embedded = true
                )
            }
        }
    }
}

@Composable
private fun TitlebarSearchAffordance(
    query: String,
    results: List<SettingsSearchIndexPolicy.Entry>,
    expanded: Boolean,
    colors: M3Palette,
    onExpandedChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onResultClick: (SettingsSearchIndexPolicy.Entry) -> Unit,
    onClearFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(expanded) {
        if (expanded) {
            // Wait until the expanded field is measured and attached. Reusing the same
            // FocusRequester without this frame boundary made the second expansion miss focus.
            awaitFrame()
            focusRequester.requestFocus()
            keyboardController?.show()
        } else {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .onSizeChanged { anchorWidthPx = it.width }
            .animateContentSize(animationSpec = spring())
    ) {
        if (expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UnifiedTopbarLineIcon(
                    kind = TopbarLineIconKind.Search,
                    color = colors.primary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(6.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .focusRequester(focusRequester),
                    shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true),
                    placeholder = { M3Text("搜索设置", colors.onSurfaceVariant, 12) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent,
                        errorBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                        .clickable {
                            if (query.isBlank()) {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onExpandedChange(false)
                            } else {
                                onQueryChange("")
                                focusRequester.requestFocus()
                                keyboardController?.show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    M3Text("×", colors.onSurfaceVariant, 18, FontWeight.Medium)
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                    .clickable { onExpandedChange(true) },
                contentAlignment = Alignment.Center
            ) {
                UnifiedTopbarLineIcon(
                    kind = TopbarLineIconKind.Search,
                    color = colors.primary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded && query.isNotBlank(),
            onDismissRequest = {
                // Non-focusable result popup may receive dismiss callbacks while the user edits
                // or moves the cursor in the anchored text field. Keep search open; only the
                // explicit close button or result navigation may collapse it.
            },
            modifier = if (anchorWidthPx > 0) {
                Modifier.width(with(LocalDensity.current) { anchorWidthPx.toDp() })
            } else {
                Modifier.fillMaxWidth()
            },
            properties = PopupProperties(focusable = false),
            containerColor = Color.Transparent,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsSecondarySurfaceMaterial(colors.surface),
                shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay),
                color = Color.Transparent,
                tonalElevation = 0.dp,
                shadowElevation = 8.dp
            ) {
                if (results.isEmpty()) {
                    M3Text(
                        "没有匹配到结果",
                        colors.onSurfaceVariant,
                        13,
                        FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        maxLines = 2
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 520.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp)
                    ) {
                        results.take(12).forEach { entry ->
                            SearchResultRow(
                                entry = entry,
                                colors = colors,
                                focused = false
                            ) {
                                onResultClick(entry)
                            }
                        }
                    }
                }
            }
        }
    }
}


private enum class TopbarLineIconKind {
    Search,
    Tune,
    StatusIdle,
    StatusSaving,
    StatusSaved,
    StatusError,
    StatusReload
}

@Composable
private fun UnifiedTopbarLineIcon(
    kind: TopbarLineIconKind,
    color: Color,
    modifier: Modifier = Modifier
) {
    val iconRes = when (kind) {
        TopbarLineIconKind.Search -> R.drawable.ic_topbar_search
        TopbarLineIconKind.Tune -> R.drawable.ic_topbar_tune
        TopbarLineIconKind.StatusIdle -> R.drawable.ic_topbar_keyboard
        // Saving/loading has no center glyph of its own. Real operation progress is edge-only.
        TopbarLineIconKind.StatusSaving -> R.drawable.ic_topbar_keyboard
        TopbarLineIconKind.StatusSaved -> R.drawable.ic_topbar_done
        TopbarLineIconKind.StatusError -> R.drawable.ic_topbar_warning
        TopbarLineIconKind.StatusReload -> R.drawable.ic_topbar_refresh
    }
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier
    )
}

@Composable
private fun ModuleMenuAnchor(
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    colors: M3Palette,
    launcherIconVisible: Boolean,
    silentBackgroundEnabled: Boolean,
    feedback: String,
    onToggleLauncherIcon: () -> Unit,
    onToggleSilentBackground: () -> Unit,
    onApplyAndReload: () -> Unit,
    onResetAllSettings: () -> Unit,
    onLoadPackagedDefaults: () -> Unit,
    embedded: Boolean = false
) {
    val buttonShape = SettingsSceneShapeTokens.Capsule
    val renderQuality = LocalSettingsRenderQuality.current
    val useStandaloneGlass = !embedded && LocalSettingsEffectiveSurfaceRenderer.current == SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass
    val opacityFactor = settingsCardOpacityFactor()
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(buttonShape)
            .then(
                when {
                    embedded -> Modifier
                    useStandaloneGlass -> Modifier
                        .hazeEffect(
                            state = LocalSettingsHazeState.current,
                            style = HazeStyle(
                                backgroundColor = colors.surface,
                                tint = HazeTint(colors.surface.copy(alpha = 0.34f * opacityFactor)),
                                blurRadius = SettingsBlurPreferencePolicy.chromeBlurDp(22, renderQuality).dp,
                                noiseFactor = (0.04f * settingsRenderQualityScale(renderQuality)).coerceIn(0.0f, 0.08f),
                                fallbackTint = HazeTint(colors.surface.copy(alpha = 0.86f * opacityFactor))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.13f), buttonShape)
                    else -> Modifier.settingsSecondarySurfaceMaterial(colors.surface, buttonShape)
                }
            )
            .clickable { onMenuOpenChange(true) },
        contentAlignment = Alignment.Center
    ) {
        UnifiedTopbarLineIcon(
            kind = TopbarLineIconKind.Tune,
            color = colors.primary,
            modifier = Modifier.size(22.dp)
        )
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { onMenuOpenChange(false) },
            modifier = Modifier
                .width(278.dp)
                .settingsSecondarySurfaceMaterial(colors.surface),
            shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay),
            shadowElevation = 12.dp,
            tonalElevation = 0.dp,
            containerColor = Color.Transparent
        ) {
            ModuleOverflowMenu(
                colors = colors,
                launcherIconVisible = launcherIconVisible,
                silentBackgroundEnabled = silentBackgroundEnabled,
                feedback = feedback,
                onToggleLauncherIcon = { onMenuOpenChange(false); onToggleLauncherIcon() },
                onToggleSilentBackground = { onMenuOpenChange(false); onToggleSilentBackground() },
                onApplyAndReload = { onMenuOpenChange(false); onApplyAndReload() },
                onResetAllSettings = { onMenuOpenChange(false); onResetAllSettings() },
                onLoadPackagedDefaults = { onMenuOpenChange(false); onLoadPackagedDefaults() }
            )
        }
    }
}

@Composable
private fun ModuleOverflowMenu(
    colors: M3Palette,
    launcherIconVisible: Boolean,
    silentBackgroundEnabled: Boolean,
    feedback: String,
    onToggleLauncherIcon: () -> Unit,
    onToggleSilentBackground: () -> Unit,
    onApplyAndReload: () -> Unit,
    onResetAllSettings: () -> Unit,
    onLoadPackagedDefaults: () -> Unit
) {
    Column(
        modifier = Modifier
            .padding(vertical = 6.dp)
    ) {
        ModuleMenuItem(
            title = "显示桌面图标",
            summary = if (launcherIconVisible) "当前：显示" else "当前：隐藏",
            trailing = if (launcherIconVisible) "开启" else "关闭",
            colors = colors,
            onClick = onToggleLauncherIcon
        )
        M3Divider(colors)
        ModuleMenuItem(
            title = "静默后台",
            summary = if (silentBackgroundEnabled) "当前：开启" else "当前：关闭",
            trailing = if (silentBackgroundEnabled) "开启" else "关闭",
            colors = colors,
            onClick = onToggleSilentBackground
        )
        M3Divider(colors)
        ModuleMenuItem(
            title = "应用并重载输入法",
            summary = feedback,
            trailing = "重载",
            colors = colors,
            onClick = onApplyAndReload
        )
        M3Divider(colors)
        ModuleMenuItem(
            title = "重置全部设置",
            summary = "恢复当前包体内置的全部配置参数",
            trailing = "重置",
            colors = colors,
            onClick = onResetAllSettings
        )
        M3Divider(colors)
        ModuleMenuItem(
            title = "读取宿主包体默认参数",
            summary = "现场读取当前被 Hook 的微信输入法资源，不使用 WeTyper 编译默认值",
            trailing = "读取",
            colors = colors,
            onClick = onLoadPackagedDefaults
        )
    }
}

@Composable
private fun ModuleMenuItem(
    title: String,
    summary: String,
    trailing: String,
    colors: M3Palette,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Column {
                M3Text(title, colors.onSurface, 15, FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 1)
            }
        },
        trailingIcon = { M3Text(trailing, colors.primary, 13, FontWeight.SemiBold, maxLines = 1) },
        onClick = onClick
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun KeyboardPreviewToolbar(
    modifier: Modifier = Modifier,
    selectedLayout: Int,
    qwertyEnglish: Boolean,
    colors: M3Palette,
    onLayoutSelect: (Int) -> Unit,
    onToggleQwertyLanguage: () -> Unit
) {
    ToolboxItemSurface(colors = colors, modifier = modifier, soft = true) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("26键", "9键", "笔画").forEachIndexed { index, label ->
                val selected = selectedLayout == index
                val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(shape)
                        .background(if (selected) colors.primary.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.035f))
                        .border(1.dp, if (selected) colors.primary.copy(alpha = 0.30f) else colors.outline.copy(alpha = 0.09f), shape)
                        .clickable { onLayoutSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    M3Text(label, if (selected) colors.primary else colors.onSurfaceVariant, 13, FontWeight.SemiBold)
                }
            }
            AnimatedVisibility(
                visible = selectedLayout == 0,
                enter = expandHorizontally(expandFrom = Alignment.End, animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f)) + fadeIn(tween(120)),
                exit = shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = tween(120)) + fadeOut(tween(90))
            ) {
                val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .width(74.dp)
                        .clip(shape)
                        .background(colors.primaryContainer.copy(alpha = 0.82f))
                        .border(1.dp, colors.primary.copy(alpha = 0.22f), shape)
                        .clickable(onClick = onToggleQwertyLanguage)
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                            .background(if (!qwertyEnglish) colors.primary.copy(alpha = 0.18f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        M3Text("中", if (!qwertyEnglish) colors.primary else colors.onPrimaryContainer, 12, FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                            .background(if (qwertyEnglish) colors.primary.copy(alpha = 0.18f) else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        M3Text("EN", if (qwertyEnglish) colors.primary else colors.onPrimaryContainer, 11, FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    colors: M3Palette,
    onSelect: (Int) -> Unit
) {
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    ToolboxItemSurface(colors = colors, soft = true) {
        InlineSegmentedTabs(
            labels = labels,
            selectedIndex = selectedIndex,
            colors = colors,
            onSelect = onSelect,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = token.segmentedHorizontalPaddingDp.dp,
                    vertical = token.segmentedVerticalPaddingDp.dp
                )
        )
    }
}

@Composable
private fun InlineSegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    val controlTokens = SettingsSurfaceMaterialPolicy.tokens(
        SettingsSurfaceMaterialPolicy.Variant.ControlSelection,
        LocalSettingsUiEngine.current,
        LocalSettingsEffectiveSurfaceRenderer.current,
        heightDp = token.segmentedHeightDp,
        renderQuality = LocalSettingsRenderQuality.current
    )
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            if (token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX) 6.dp else 8.dp
        )
    ) {
        labels.forEachIndexed { index, label ->
            val selected = selectedIndex == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = token.segmentedHeightDp.dp)
                    .clip(shape)
                    .background(
                        if (selected) {
                            colors.primary.copy(alpha = controlTokens.highlightAlpha.coerceAtLeast(0.10f))
                        } else {
                            Color.White.copy(
                                alpha = if (token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX) 0.018f else 0.035f
                            )
                        }
                    )
                    .border(
                        1.dp,
                        if (selected) {
                            colors.primary.copy(alpha = controlTokens.borderAlpha.coerceAtLeast(0.24f))
                        } else {
                            Color.White.copy(
                                alpha = if (token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX) 0.05f else 0.08f
                            )
                        },
                        shape
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                M3Text(
                    text = if (selected) "✓  $label" else label,
                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                    sizeSp = if (labels.size >= 5) 12 else if (token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX) 13 else 14,
                    weight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun rememberCardDynamicGlowPhase(active: Boolean): Float {
    if (!active) return (PI * 0.42).toFloat()
    val motionSpeed = LocalSettingsMotionSpeed.current
    val transition = rememberInfiniteTransition(label = "settings-card-glow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(settingsMotionDuration(7_200, motionSpeed), easing = LinearEasing)
        ),
        label = "settings-card-glow-phase"
    )
    return phase
}

@Composable
private fun rememberDynamicGlowPhase(active: Boolean): Float {
    if (!active) return (PI * 0.42).toFloat()
    val motionSpeed = LocalSettingsMotionSpeed.current
    val transition = rememberInfiniteTransition(label = "settings-bottom-glow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(settingsMotionDuration(6_400, motionSpeed), easing = LinearEasing)
        ),
        label = "settings-bottom-glow-phase"
    )
    return phase
}

@Composable
private fun FloatingSettingsBottomBar(
    labels: List<String>,
    selectedIndex: Int,
    animatedSelectedPosition: Float,
    colors: M3Palette,
    backdrop: Backdrop,
    effectType: Int,
    visible: Boolean,
    modifier: Modifier = Modifier,
    onCollapseExpandedGroups: (Int) -> Unit,
    onSelect: (Int) -> Unit
) {
    if (labels.isEmpty()) return
    val currentUiEngine = LocalSettingsUiEngine.current
    val tokens = SettingsThemeRendererPolicy.tokensFor(currentUiEngine)
    val miuix = tokens.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val motionSpeed = LocalSettingsMotionSpeed.current
    val renderQuality = LocalSettingsRenderQuality.current.coerceIn(0, 2)
    val safeEffectType = SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effectType)
    val barHeight = if (miuix) 60 else 64
    val horizontalInset = if (miuix) 5 else 4
    val verticalInset = if (miuix) 5 else 4
    val bottomBarGeometry = SettingsBottomBarMaterialPolicy.geometry(
        barHeightDp = barHeight,
        outerCornerDp = tokens.bottomBarCornerDp,
        horizontalInsetDp = horizontalInset,
        verticalInsetDp = verticalInset
    )
    val bottomBarMaterialPlan = SettingsBottomBarMaterialPolicy.plan(
        effect = safeEffectType,
        capabilities = SettingsBottomBarMaterialPolicy.Capabilities(
            // The settings page always owns a real LayerBackdrop. Wallpaper presence must not
            // decide whether refraction is available: the backdrop samples the rendered page.
            backdropAvailable = safeEffectType != SETTINGS_BOTTOM_BAR_FOLLOW_TONAL,
            renderEffectAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            runtimeShaderAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            highQualityAllowed = renderQuality >= 1
        ),
        visible = visible,
        // Efficiency quality and hidden bars intentionally freeze decorative glow while
        // preserving the selected indicator and every input/accessibility path.
        enabled = renderQuality > 0
    )
    val effectiveEffectType = when (bottomBarMaterialPlan.renderer) {
        SettingsBottomBarMaterialPolicy.Renderer.FrostedGlass -> SETTINGS_BOTTOM_BAR_FROSTED_GLASS
        else -> SETTINGS_BOTTOM_BAR_FOLLOW_TONAL
    }
    val clampedSelectedIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    val bottomBarScope = rememberCoroutineScope()
    var draggedSelection by remember { mutableStateOf<Float?>(null) }
    var lastTapIndex by remember { mutableIntStateOf(-1) }
    var lastTapUptime by remember { mutableStateOf(0L) }
    val allowsHorizontalMaterialFollow = false
    // Keep the V270 selection spring in the stable page shell. The bar itself may recompose while
    // the page changes, but the animated position must never be recreated at the destination.
    val displayedPosition = animatedSelectedPosition.coerceIn(0f, labels.lastIndex.toFloat())
    val effectiveQuality = renderQuality
    val isLightTheme = colors.surface.luminance() >= 0.5f
    val containerColor = when (effectiveEffectType) {
        SETTINGS_BOTTOM_BAR_FROSTED_GLASS -> colors.surface.copy(alpha = if (isLightTheme) 0.58f else 0.66f)
        else -> if (miuix) colors.surfaceContainer else colors.surface
    }
    val selectedContentColor = colors.primary.copy(alpha = if (isLightTheme) 0.72f else 0.82f)
    // Keep both selected and unselected bottom-tab content intentionally light; selection is only a small contrast lift.
    val selectedIconColor = colors.primary.copy(alpha = if (isLightTheme) 0.78f else 0.86f)
    val contentColor = colors.onSurfaceVariant.copy(alpha = if (isLightTheme) 0.62f else 0.70f)
    val shape: Shape = if (miuix) {
        RoundedRectangle(bottomBarGeometry.outerCornerDp.dp, RoundedCornerStyle.Continuous)
    } else {
        SettingsSceneShapeTokens.Capsule
    }
    val blurRadius = SettingsBlurPreferencePolicy.chromeBlurDp(22, effectiveQuality).dp
    val useGlassSurface = effectiveEffectType == SETTINGS_BOTTOM_BAR_FROSTED_GLASS

    BoxWithConstraints(
        modifier = modifier
            .height(bottomBarGeometry.barHeightDp.dp)
            .clip(shape)
            .then(
                when {
                    bottomBarMaterialPlan.drawOuterSurface && useGlassSurface -> Modifier.drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = { blur(blurRadius.toPx()) },
                        highlight = { Highlight.Default.copy(alpha = if (isLightTheme) 0.20f else 0.12f) },
                        innerShadow = { InnerShadow(radius = 4.dp, alpha = if (isLightTheme) 0.12f else 0.18f) },
                        onDrawSurface = { drawRect(containerColor.copy(alpha = 0.22f)) }
                    )
                    bottomBarMaterialPlan.drawOuterSurface -> Modifier.background(containerColor)
                    else -> Modifier
                }
            )
            .border(1.dp, colors.outline.copy(alpha = tokens.bottomBarOutlineAlpha), shape),
        contentAlignment = Alignment.CenterStart
    ) {
        val horizontalPadding = bottomBarGeometry.horizontalInsetDp.dp
        val verticalPadding = bottomBarGeometry.verticalInsetDp.dp
        val capsuleCorner = bottomBarGeometry.capsuleCornerDp.dp
        val horizontalPaddingPx = with(LocalDensity.current) { horizontalPadding.toPx() }
        val containerWidthPx = constraints.maxWidth.toFloat()
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val indicatorGeometry = SettingsBottomBarIndicatorPolicy.geometry(
            containerWidthPx = containerWidthPx,
            horizontalPaddingPx = horizontalPaddingPx,
            itemCount = labels.size,
            selectedPosition = displayedPosition,
            isLtr = isLtr
        )
        val indicatorShape: Shape = if (miuix) {
            RoundedRectangle(bottomBarGeometry.capsuleCornerDp.dp, RoundedCornerStyle.Continuous)
        } else {
            SettingsSceneShapeTokens.Capsule
        }
        val visualSelectedIndex = displayedPosition.roundToInt().coerceIn(0, labels.lastIndex)
        val indicatorBase = Modifier
            .padding(vertical = verticalPadding)
            .graphicsLayer {
                translationX = SettingsBottomBarIndicatorPolicy.leftPx(
                    containerWidthPx = containerWidthPx,
                    horizontalPaddingPx = horizontalPaddingPx,
                    itemCount = labels.size,
                    selectedPosition = displayedPosition,
                    isLtr = isLtr
                )
                // Selection motion is strictly horizontal. No material may lift/drop the capsule.
            }
            .height((bottomBarGeometry.barHeightDp - bottomBarGeometry.verticalInsetDp * 2).dp)
            .width(with(LocalDensity.current) { indicatorGeometry.widthPx.toDp() })
        Box(
            indicatorBase.then(
                when (effectiveEffectType) {
                    SETTINGS_BOTTOM_BAR_FROSTED_GLASS -> Modifier
                        .clip(indicatorShape)
                        .drawWithCache {
                            val highlight = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isLightTheme) 0.18f else 0.10f),
                                    colors.primary.copy(alpha = if (isLightTheme) 0.075f else 0.105f),
                                    Color.Transparent
                                )
                            )
                            onDrawBehind {
                                val corner = bottomBarGeometry.capsuleCornerDp.dp.toPx()
                                drawRoundRect(highlight, cornerRadius = CornerRadius(corner, corner))
                                drawRoundRect(
                                    colors.primary.copy(alpha = if (isLightTheme) 0.28f else 0.34f),
                                    style = Stroke(1.dp.toPx()),
                                    cornerRadius = CornerRadius(corner, corner)
                                )
                                drawRoundRect(
                                    Color.White.copy(alpha = if (isLightTheme) 0.12f else 0.06f),
                                    style = Stroke(0.5.dp.toPx()),
                                    cornerRadius = CornerRadius(corner, corner)
                                )
                            }
                        }
                    else -> Modifier
                        .clip(indicatorShape)
                        .background(colors.primaryContainer)
                        .border(1.dp, colors.primary.copy(alpha = 0.24f), indicatorShape)
                }
            )
        )
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding)
                .pointerInput(labels.size, containerWidthPx, horizontalPaddingPx, isLtr) {
                    val itemWidth = ((containerWidthPx - horizontalPaddingPx * 2f) / labels.size)
                        .coerceAtLeast(1f)
                    fun pointerPosition(x: Float): Float {
                        val physical = ((x - horizontalPaddingPx) / itemWidth - 0.5f)
                            .coerceIn(0f, labels.lastIndex.toFloat())
                        return if (isLtr) physical else labels.lastIndex.toFloat() - physical
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dragged = false
                        var previewPosition = pointerPosition(down.position.x)
                        var latestIndex = previewPosition.roundToInt().coerceIn(0, labels.lastIndex)
                        // Tonal/frosted keep their committed indicator stationary until the lightweight tab commit.
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                dragged = true
                            }
                            previewPosition = pointerPosition(change.position.x)
                            latestIndex = previewPosition.roundToInt().coerceIn(0, labels.lastIndex)
                            if (dragged) change.consume()
                        } while (change.pressed)
                        bottomBarScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            if (dragged) onSelect(latestIndex)
                            draggedSelection = null
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                SettingsBottomTab(
                    selected = visualSelectedIndex == index,
                    iconKind = settingsBottomTabIconKind(index, label),
                    label = label,
                    contentAlpha = 1f,
                    contentColor = contentColor,
                    selectedContentColor = selectedContentColor,
                    selectedIconColor = selectedIconColor,
                    onClick = {
                        val now = SystemClock.uptimeMillis()
                        val doubleTap = index == lastTapIndex && now - lastTapUptime <= 320L
                        val tappingCurrentTab = index == clampedSelectedIndex
                        onSelect(index)
                        if (tappingCurrentTab || doubleTap) {
                            onCollapseExpandedGroups(index)
                            lastTapIndex = -1
                            lastTapUptime = 0L
                        } else {
                            lastTapIndex = index
                            lastTapUptime = now
                        }
                    }
                )
            }
        }
    }
}

private fun bottomBarEffectLabel(effect: Int, uiEngine: Int): String = when (SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effect)) {
    SETTINGS_BOTTOM_BAR_FROSTED_GLASS -> "毛玻璃"
    else -> when (uiEngine.coerceIn(0, 1)) {
        SettingsThemeRendererPolicy.ENGINE_MIUI_X -> "跟随 UI / 实色（MIUI X tonal）"
        else -> "跟随 UI / 实色（Material 3 tonal）"
    }
}

@Composable
private fun BottomBarEffectDialog(
    expanded: Boolean,
    selected: Int,
    uiEngine: Int,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    if (!expanded) return
    val options = listOf(
        "跟随 UI / 实色 tonal" to "自动使用当前 Material 3 / MIUI X 实色动态取色",
        "毛玻璃" to "背景模糊、柔和高光"
    )
    val menuProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(
            settingsMotionDuration(220, LocalSettingsMotionSpeed.current),
            easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
        ),
        label = "settings-bottom-bar-dialog"
    )
    AnchoredChoiceMenu(
        expanded = expanded,
        colors = colors,
        onDismiss = onDismiss,
        minWidth = 260.dp,
        maxWidth = 340.dp,
        modifier = Modifier.graphicsLayer {
            val settle = 1f - menuProgress
            translationY = 12.dp.toPx() * settle * settle
            scaleX = 0.968f + 0.032f * menuProgress
            scaleY = 0.970f + 0.030f * menuProgress
            alpha = 0.70f + 0.30f * menuProgress
        }
    ) {
        options.forEachIndexed { index, (title, summary) ->
            AnchoredChoiceItem(
                title = title,
                summary = summary,
                colors = colors,
                selected = selected == index,
                onClick = { onSelect(index) }
            )
            if (index != options.lastIndex) M3Divider(colors)
        }
    }
}

@Composable
private fun RowScope.SettingsBottomTab(
    selected: Boolean,
    iconKind: SettingsBottomTabIconKind,
    label: String,
    contentAlpha: Float,
    contentColor: Color,
    selectedContentColor: Color,
    selectedIconColor: Color,
    onClick: () -> Unit
) {
    val baseColor = if (selected) selectedContentColor else contentColor
    val color = baseColor.copy(alpha = baseColor.alpha * contentAlpha.coerceIn(0f, 1f))
    Column(
        modifier = Modifier
            .clip(Capsule())
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .fillMaxHeight()
            .weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SettingsBottomTabIcon(
            kind = iconKind,
            color = if (selected) selectedIconColor else color,
            selected = selected
        )
        Spacer(Modifier.height(4.dp))
        M3Text(
            text = label,
            color = color,
            sizeSp = 12,
            weight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

private enum class SettingsBottomTabIconKind {
    Quick,
    Panel,
    Appearance,
    About
}

private fun settingsBottomTabIconKind(index: Int, label: String): SettingsBottomTabIconKind =
    when (label) {
        "快捷" -> SettingsBottomTabIconKind.Quick
        "面板" -> SettingsBottomTabIconKind.Panel
        "外观" -> SettingsBottomTabIconKind.Appearance
        "关于" -> SettingsBottomTabIconKind.About
        else -> SettingsBottomTabIconKind.entries[index % SettingsBottomTabIconKind.entries.size]
    }

@Composable
private fun SettingsBottomTabIcon(
    kind: SettingsBottomTabIconKind,
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    if (kind == SettingsBottomTabIconKind.Appearance) {
        Image(
            painter = painterResource(R.drawable.ic_settings_appearance),
            contentDescription = null,
            colorFilter = ColorFilter.tint(color),
            modifier = modifier.size(22.dp)
        )
        return
    }

    val strokeWidth = if (selected) 2.2.dp else 1.8.dp
    Canvas(modifier.size(22.dp)) {
        val width = size.width
        val height = size.height
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        when (kind) {
            SettingsBottomTabIconKind.Quick -> {
                val path = Path().apply {
                    moveTo(width * 0.58f, height * 0.08f)
                    lineTo(width * 0.26f, height * 0.52f)
                    lineTo(width * 0.49f, height * 0.52f)
                    lineTo(width * 0.40f, height * 0.92f)
                    lineTo(width * 0.75f, height * 0.43f)
                    lineTo(width * 0.53f, height * 0.43f)
                }
                drawPath(path, color = color, style = stroke)
            }

            SettingsBottomTabIconKind.Panel -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(width * 0.12f, height * 0.18f),
                    size = Size(width * 0.76f, height * 0.64f),
                    cornerRadius = CornerRadius(width * 0.12f, height * 0.12f),
                    style = stroke
                )
                val keyRadius = width * 0.035f
                listOf(0.32f, 0.50f, 0.68f).forEach { x ->
                    drawCircle(color, keyRadius, Offset(width * x, height * 0.40f))
                }
                listOf(0.38f, 0.62f).forEach { x ->
                    drawCircle(color, keyRadius, Offset(width * x, height * 0.58f))
                }
            }

            SettingsBottomTabIconKind.Appearance -> Unit

            SettingsBottomTabIconKind.About -> {
                drawCircle(
                    color = color,
                    radius = width * 0.36f,
                    center = Offset(width * 0.50f, height * 0.50f),
                    style = stroke
                )
                drawLine(
                    color = color,
                    start = Offset(width * 0.50f, height * 0.47f),
                    end = Offset(width * 0.50f, height * 0.66f),
                    strokeWidth = strokeWidth.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = color,
                    radius = width * 0.035f,
                    center = Offset(width * 0.50f, height * 0.34f)
                )
            }
        }
    }
}

private class SettingsInteractiveHighlight(
    private val animationScope: kotlinx.coroutines.CoroutineScope
) {
    private val pressProgressAnimationSpec = spring(0.5f, 300f, 0.001f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)

    val modifier: Modifier =
        Modifier.drawWithContent {
            val progress = pressProgressAnimation.value
            if (progress > 0f) {
                drawRect(
                    Color.White.copy(alpha = 0.20f * progress),
                    blendMode = BlendMode.Plus
                )
            }
            drawContent()
        }

    val gestureModifier: Modifier =
        Modifier.pointerInput(animationScope) {
            inspectSettingsDragGestures(
                onDragStart = {
                    animationScope.launch {
                        launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
                    }
                },
                onDragEnd = {
                    animationScope.launch {
                        launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    }
                },
                onDragCancel = {
                    animationScope.launch {
                        launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    }
                }
            ) { _, _ -> }
        }
}

private class SettingsDampedDragAnimation(
    private val animationScope: kotlinx.coroutines.CoroutineScope,
    initialValue: Float,
    private val valueRange: ClosedRange<Float>,
    visibilityThreshold: Float,
    private val initialScale: Float,
    private val pressedScale: Float,
    private val motionSpeed: Int = 1,
    private val onDragStarted: SettingsDampedDragAnimation.(position: Offset) -> Unit,
    private val onDoubleTap: SettingsDampedDragAnimation.() -> Unit,
    private val onDragStopped: SettingsDampedDragAnimation.() -> Unit,
    private val onDrag: SettingsDampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit
) {
    private val valueAnimationSpec = spring(0.92f, settingsMotionSpringStiffness(1800f, motionSpeed), visibilityThreshold)
    private val velocityAnimationSpec = spring(0.85f, settingsMotionSpringStiffness(900f, motionSpeed), visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, settingsMotionSpringStiffness(1000f, motionSpeed), 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, settingsMotionSpringStiffness(250f, motionSpeed), 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, settingsMotionSpringStiffness(250f, motionSpeed), 0.001f)
    private val releaseProgressAnimationSpec = spring(1f, settingsMotionSpringStiffness(1900f, motionSpeed), 0.001f)
    private val releaseScaleAnimationSpec = spring(0.92f, settingsMotionSpringStiffness(1500f, motionSpeed), 0.001f)

    private val valueAnimation = Animatable(initialValue, visibilityThreshold)
    private val velocityAnimation = Animatable(0f, 5f)
    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val scaleXAnimation = Animatable(initialScale, 0.001f)
    private val scaleYAnimation = Animatable(initialScale, 0.001f)

    private val mutatorMutex = MutatorMutex()
    private val velocityTracker = VelocityTracker()
    private var dragJob: Job? = null
    private var requestedValue = initialValue

    val value: Float get() = valueAnimation.value
    val targetValue: Float get() = requestedValue
    val pressProgress: Float get() = pressProgressAnimation.value
    val scaleX: Float get() = scaleXAnimation.value
    val scaleY: Float get() = scaleYAnimation.value
    val velocity: Float get() = velocityAnimation.value

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        var gestureTravel = 0f
        var lastTapUptime = 0L
        inspectSettingsDragGestures(
            onDragStart = { down ->
                gestureTravel = 0f
                onDragStarted(down.position)
                press()
            },
            onDragEnd = {
                if (gestureTravel <= viewConfiguration.touchSlop) {
                    val now = SystemClock.uptimeMillis()
                    if (now - lastTapUptime <= viewConfiguration.doubleTapTimeoutMillis) {
                        lastTapUptime = 0L
                        onDoubleTap()
                    } else {
                        lastTapUptime = now
                    }
                } else {
                    lastTapUptime = 0L
                }
                onDragStopped()
                release()
            },
            onDragCancel = {
                lastTapUptime = 0L
                onDragStopped()
                release()
            }
        ) { _, dragAmount ->
            gestureTravel += dragAmount.getDistance()
            onDrag(size, dragAmount)
        }
    }

    fun press() {
        velocityTracker.resetTracking()
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(pressedScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(pressedScale, scaleYAnimationSpec) }
        }
    }

    fun release() {
        animationScope.launch {
            launch { pressProgressAnimation.animateTo(0f, releaseProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, releaseScaleAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, releaseScaleAnimationSpec) }
        }
    }

    fun dragTo(value: Float) {
        val targetValue = value.coerceIn(valueRange)
        requestedValue = targetValue
        dragJob?.cancel()
        dragJob = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            valueAnimation.snapTo(targetValue)
            updateVelocity()
        }
    }

    fun animateToValue(value: Float, liquidPress: Boolean = true) {
        animationScope.launch {
            mutatorMutex.mutate {
                dragJob?.cancel()
                if (liquidPress) press()
                val targetValue = value.coerceIn(valueRange)
                requestedValue = targetValue
                valueAnimation.animateTo(
                    targetValue,
                    tween(durationMillis = settingsMotionDuration(105, motionSpeed), easing = EaseOut)
                )
                val sway = 0.045f
                when {
                    targetValue <= valueRange.start -> {
                        valueAnimation.animateTo(
                            (targetValue + sway).coerceIn(valueRange),
                            spring(dampingRatio = 0.68f, stiffness = 1150f, visibilityThreshold = 0.001f)
                        )
                        valueAnimation.animateTo(
                            targetValue,
                            spring(dampingRatio = 1f, stiffness = 1350f, visibilityThreshold = 0.001f)
                        )
                    }
                    targetValue >= valueRange.endInclusive -> {
                        valueAnimation.animateTo(
                            (targetValue - sway).coerceIn(valueRange),
                            spring(dampingRatio = 0.68f, stiffness = 1150f, visibilityThreshold = 0.001f)
                        )
                        valueAnimation.animateTo(
                            targetValue,
                            spring(dampingRatio = 1f, stiffness = 1350f, visibilityThreshold = 0.001f)
                        )
                    }
                    else -> {
                        valueAnimation.animateTo(
                            targetValue + sway,
                            tween(durationMillis = settingsMotionDuration(20, motionSpeed), easing = LinearEasing)
                        )
                        valueAnimation.animateTo(
                            targetValue,
                            spring(dampingRatio = 0.72f, stiffness = 1250f, visibilityThreshold = 0.001f)
                        )
                    }
                }
                if (velocity != 0f) {
                    velocityAnimation.animateTo(0f, velocityAnimationSpec)
                }
                if (liquidPress) release()
            }
        }
    }

    private fun updateVelocity() {
        velocityTracker.addPosition(
            SystemClock.uptimeMillis(),
            Offset(value, 0f)
        )
        val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
        val targetVelocity = velocityTracker.calculateVelocity().x / range
        animationScope.launch { velocityAnimation.animateTo(targetVelocity, velocityAnimationSpec) }
    }
}

private suspend fun PointerInputScope.inspectSettingsDragGestures(
    onDragStart: (down: PointerInputChange) -> Unit = {},
    onDragEnd: (change: PointerInputChange) -> Unit = {},
    onDragCancel: () -> Unit = {},
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        val initialDown = awaitFirstDown(false, PointerEventPass.Initial)
        val down = awaitFirstDown(false)

        onDragStart(down)
        onDrag(initialDown, Offset.Zero)
        val upEvent = dragSettingsPointer(
            pointerId = initialDown.id,
            onDrag = { onDrag(it, it.positionChange()) }
        )
        if (upEvent == null) {
            onDragCancel()
        } else {
            onDragEnd(upEvent)
        }
    }
}

private suspend fun AwaitPointerEventScope.dragSettingsPointer(
    pointerId: PointerId,
    onDrag: (PointerInputChange) -> Unit
): PointerInputChange? {
    val isPointerUp = currentEvent.changes.firstOrNull { it.id == pointerId }?.pressed != true
    if (isPointerUp) {
        return null
    }
    var pointer = pointerId
    while (true) {
        val change = awaitSettingsDragOrUp(pointer) ?: return null
        if (change.isConsumed) {
            return null
        }
        if (change.changedToUpIgnoreConsumed()) {
            return change
        }
        onDrag(change)
        pointer = change.id
    }
}

private suspend fun AwaitPointerEventScope.awaitSettingsDragOrUp(
    pointerId: PointerId
): PointerInputChange? {
    var pointer = pointerId
    while (true) {
        val event = awaitPointerEvent()
        val dragEvent = event.changes.firstOrNull { it.id == pointer } ?: return null
        if (dragEvent.changedToUpIgnoreConsumed()) {
            val otherDown = event.changes.firstOrNull { it.pressed }
            if (otherDown == null) {
                return dragEvent
            }
            pointer = otherDown.id
        } else {
            val hasDragged = dragEvent.previousPosition != dragEvent.position
            if (hasDragged) {
                return dragEvent
            }
        }
    }
}

@Composable
private fun UnifiedGestureKeyboardMap(
    context: Context,
    prefs: SharedPreferences,
    keys: List<Array<String>>,
    resetToken: Int,
    colors: M3Palette,
    onChanged: (String, String, String, String, String, String) -> Unit
) {
    val qwerty = keys.all { it[0].startsWith("S2_") || it[0].startsWith("S3_") }
    val rows = if (qwerty) {
        listOf(keys.take(10), keys.drop(10).take(9), keys.drop(19).take(7)).filter { it.isNotEmpty() }
    } else keys.chunked(3)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val keyboardScale = if (qwerty) ((maxWidth.value - 20f) / 540f).coerceIn(0.76f, 1.08f) else 1f
    val keyboardPadding = if (qwerty) (10f * keyboardScale).dp else 10.dp
    val keySpacing = if (qwerty) (5f * keyboardScale).dp else 5.dp
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = keyboardPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(keySpacing)
    ) {
        rows.forEachIndexed { rowIndex, row ->
            val sideWeight = if (qwerty) when (rowIndex) { 1 -> 0.5f; 2 -> 1.5f; else -> 0f } else 0f
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(keySpacing)) {
                if (sideWeight > 0f) Spacer(Modifier.weight(sideWeight))
                row.forEach { item ->
                    UnifiedGestureKeyTile(
                        context = context,
                        prefs = prefs,
                        keyId = item[0],
                        keyLabel = item[1],
                        resetToken = resetToken,
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        compact = qwerty,
                        layoutScale = keyboardScale,
                        onChanged = onChanged
                    )
                }
                if (sideWeight > 0f) Spacer(Modifier.weight(sideWeight))
            }
        }
    }
    }
}

@Composable
private fun UnifiedGestureKeyTile(
    context: Context,
    prefs: SharedPreferences,
    keyId: String,
    keyLabel: String,
    resetToken: Int,
    colors: M3Palette,
    modifier: Modifier,
    compact: Boolean,
    layoutScale: Float = 1f,
    onChanged: (String, String, String, String, String, String) -> Unit
) {
    val hostDefault = hostUpSymbol(context, keyId)
    var showDialog by remember(keyId, resetToken) { mutableStateOf(false) }
    val upMode = prefs.getString(ActionConfig.keyUpModeKey(keyId), ActionConfig.UP_MODE_TEXT) ?: ActionConfig.UP_MODE_TEXT
    val upValue = prefs.getString(ActionConfig.keyUpValueKey(keyId), null).orEmpty()
    val downMode = prefs.getString(ActionConfig.keyDownModeKey(keyId), ActionConfig.UP_MODE_ACTION) ?: ActionConfig.UP_MODE_ACTION
    val downValue = prefs.getString(ActionConfig.keyDownValueKey(keyId), null)
        ?: prefs.getString(keyId, ActionConfig.defaultAction(keyId)).orEmpty()
    val longPress = prefs.getString(ActionConfig.keyLongPressKey(keyId), "").orEmpty()
    val upOverride = prefs.getString(ActionConfig.keyLabelOverrideKey(keyId, true), "").orEmpty()
    val upHidden = prefs.getBoolean(ActionConfig.keyLabelHiddenKey(keyId, true), false)
    val downOverride = prefs.getString(ActionConfig.keyLabelOverrideKey(keyId, false), "").orEmpty()
    val downHidden = prefs.getBoolean(ActionConfig.keyLabelHiddenKey(keyId, false), false)
    // Use SwipeLabelOverridePolicy to resolve the display label with overrides.
    val upSummary = SwipeLabelOverridePolicy.resolve(upMode, upValue, hostDefault, upOverride, upHidden)
        ?: if (upHidden) "隐藏" else "原生"
    val downSummary = SwipeLabelOverridePolicy.resolve(downMode, downValue, "", downOverride, downHidden)
        ?: if (downHidden) "隐藏" else "未设置"
    val longSummary = longPress.split(',', '，', '\n').map(String::trim).filter(String::isNotEmpty)
        .take(2).joinToString(" ").ifBlank { "原生" }
    val compactScale = if (compact) layoutScale.coerceIn(0.76f, 1.08f) else 1f
    val directionTextSp = if (compact) (7f * compactScale).roundToInt().coerceIn(6, 8) else 9
    val keyTextSp = if (compact) (16f * compactScale).roundToInt().coerceIn(12, 17) else 15
    fun compactLabel(prefix: String, value: String): String {
        val maxCharacters = if (compactScale < 0.78f) 2 else 3
        return prefix + if (value.length <= maxCharacters) value else value.take(maxCharacters - 1) + "…"
    }
    val keyCornerDp = prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
        .coerceIn(0, 60)
    val safeHorizontalPadding = if (compact) ((4 + keyCornerDp / 10) * compactScale).roundToInt().coerceIn(2, 8).dp else (7 + keyCornerDp / 8).coerceAtMost(14).dp
    val safeVerticalPadding = if (compact) ((3 + keyCornerDp / 14) * compactScale).roundToInt().coerceIn(2, 7).dp else (5 + keyCornerDp / 10).coerceAtMost(11).dp
    Surface(
        modifier = modifier
            .then(
                if (compact) Modifier.aspectRatio(0.82f)
                else Modifier.heightIn(min = 76.dp)
            )
            .semantics {
                role = Role.Button
                onClick {
                    showDialog = true
                    true
                }
            }
            .pointerInput(keyId) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val up = waitForUpOrCancellation()
                    up?.consume()
                    if (up != null) showDialog = true
                }
            },
        shape = RoundedCornerShape(keyCornerDp.dp),
        color = colors.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.12f))
    ) {
        Box(
            Modifier.fillMaxSize().padding(horizontal = safeHorizontalPadding, vertical = safeVerticalPadding)
        ) {
            // Keep both swipe directions pinned to separate corners. The old four-line Column could
            // clip the last (down-swipe) line on narrow QWERTY keys, making the preview appear to
            // support only swipe-up even though the binding was present.
            M3Text(
                if (compact) compactLabel("↑", upSummary) else "↑$upSummary",
                colors.primary,
                directionTextSp,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd)
            )
            M3Text(
                keyLabel,
                colors.onSurface,
                keyTextSp,
                FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )
            if (!compact) {
                M3Text(
                    longSummary,
                    colors.onSurfaceVariant.copy(alpha = 0.76f),
                    8,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomStart)
                )
            }
            M3Text(
                if (compact) compactLabel("↓", downSummary) else "↓$downSummary",
                colors.onSurfaceVariant,
                directionTextSp,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
    if (showDialog) {
        UnifiedGestureDialog(
            keyId = keyId,
            prefs = prefs,
            keyLabel = keyLabel,
            upMode = upMode,
            upValue = upValue.ifBlank { hostDefault },
            downMode = downMode,
            downValue = downValue,
            longPress = longPress,
            upLabelOverride = upOverride,
            upLabelHidden = upHidden,
            downLabelOverride = downOverride,
            downLabelHidden = downHidden,
            colors = colors,
            onDismiss = { showDialog = false },
            onSave = { newUpMode, newUpValue, newDownMode, newDownValue, newLongPress ->
                onChanged(keyId, newUpMode, newUpValue, newDownMode, newDownValue, newLongPress)
                showDialog = false
            }
        )
    }
}

@Composable
private fun UnifiedGestureDialog(
    keyId: String,
    prefs: SharedPreferences,
    keyLabel: String,
    upMode: String,
    upValue: String,
    downMode: String,
    downValue: String,
    longPress: String,
    upLabelOverride: String,
    upLabelHidden: Boolean,
    downLabelOverride: String,
    downLabelHidden: Boolean,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var editUpMode by remember { mutableStateOf(upMode) }
    var editUpValue by remember { mutableStateOf(upValue) }
    var editDownMode by remember { mutableStateOf(downMode) }
    var editDownValue by remember { mutableStateOf(downValue) }
    var editLong by remember { mutableStateOf(longPress) }
    var editUpOverride by remember { mutableStateOf(upLabelOverride) }
    var editUpHidden by remember { mutableStateOf(upLabelHidden) }
    var editDownOverride by remember { mutableStateOf(downLabelOverride) }
    var editDownHidden by remember { mutableStateOf(downLabelHidden) }
    var actionTarget by remember { mutableIntStateOf(-1) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { M3Text("$keyLabel 快捷手势", colors.onSurface, 18, FontWeight.SemiBold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                GestureBindingEditor("上滑", editUpMode, editUpValue, colors, {
                    editUpMode = it
                }, { editUpValue = it }, { actionTarget = 0 })
                // Label override/hidden controls for ACTION mode (up direction).
                if (editUpMode == ActionConfig.UP_MODE_ACTION) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = editUpHidden,
                            onCheckedChange = { editUpHidden = it },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        M3Text("隐藏上滑标签", colors.onSurfaceVariant, 12)
                    }
                    if (!editUpHidden) {
                        OutlinedTextField(
                            value = editUpOverride,
                            onValueChange = { editUpOverride = SwipeLabelOverridePolicy.sanitize(it) },
                            singleLine = true,
                            label = { M3Text("自定义显示名称（留空自动）", colors.onSurfaceVariant, 12) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                M3Text(
                    "长按列表（逗号或换行分隔；留空跟随输入法）",
                    colors.onSurfaceVariant,
                    13,
                    maxLines = 2
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = editLong,
                    onValueChange = { editLong = it },
                    minLines = 1,
                    maxLines = 3,
                    label = { M3Text("长按符号", colors.onSurfaceVariant, 13) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                GestureBindingEditor("下滑", editDownMode, editDownValue, colors, {
                    editDownMode = it
                }, { editDownValue = it }, { actionTarget = 1 })
                // Label override/hidden controls for ACTION mode (down direction).
                if (editDownMode == ActionConfig.UP_MODE_ACTION) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = editDownHidden,
                            onCheckedChange = { editDownHidden = it },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        M3Text("隐藏下滑标签", colors.onSurfaceVariant, 12)
                    }
                    if (!editDownHidden) {
                        OutlinedTextField(
                            value = editDownOverride,
                            onValueChange = { editDownOverride = SwipeLabelOverridePolicy.sanitize(it) },
                            singleLine = true,
                            label = { M3Text("自定义显示名称（留空自动）", colors.onSurfaceVariant, 12) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton("保存", colors) {
                val normalizedLong = editLong.split(',', '，', '\n')
                    .map(String::trim).filter(String::isNotEmpty).distinct().joinToString(",")
                // Persist label override and hidden flags directly.
                val editor = prefs.edit()
                if (editUpMode == ActionConfig.UP_MODE_ACTION) {
                    val sanitizedUpOverride = SwipeLabelOverridePolicy.sanitize(editUpOverride)
                    if (sanitizedUpOverride.isNotEmpty()) editor.putString(ActionConfig.keyLabelOverrideKey(keyId, true), sanitizedUpOverride)
                    else editor.remove(ActionConfig.keyLabelOverrideKey(keyId, true))
                    editor.putBoolean(ActionConfig.keyLabelHiddenKey(keyId, true), editUpHidden)
                } else {
                    // Clearing to literal mode removes alias and hidden.
                    editor.remove(ActionConfig.keyLabelOverrideKey(keyId, true))
                    editor.remove(ActionConfig.keyLabelHiddenKey(keyId, true))
                }
                if (editDownMode == ActionConfig.UP_MODE_ACTION) {
                    val sanitizedDownOverride = SwipeLabelOverridePolicy.sanitize(editDownOverride)
                    if (sanitizedDownOverride.isNotEmpty()) editor.putString(ActionConfig.keyLabelOverrideKey(keyId, false), sanitizedDownOverride)
                    else editor.remove(ActionConfig.keyLabelOverrideKey(keyId, false))
                    editor.putBoolean(ActionConfig.keyLabelHiddenKey(keyId, false), editDownHidden)
                } else {
                    editor.remove(ActionConfig.keyLabelOverrideKey(keyId, false))
                    editor.remove(ActionConfig.keyLabelHiddenKey(keyId, false))
                }
                editor.commit()
                onSave(
                    editUpMode,
                    if (editUpMode == ActionConfig.UP_MODE_ACTION) ActionConfig.normalizeAction(editUpValue)
                    else ActionConfig.sanitizeQwertyUpSymbol(editUpValue),
                    editDownMode,
                    if (editDownMode == ActionConfig.UP_MODE_ACTION) ActionConfig.normalizeAction(editDownValue)
                    else ActionConfig.sanitizeQwertyUpSymbol(editDownValue),
                    normalizedLong
                )
            }
        },
        dismissButton = { TextButton("取消", colors, onDismiss) },
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
    if (actionTarget >= 0) {
        val current = if (actionTarget == 0) editUpValue else editDownValue
        ActionPickerDialog(
            keyLabel = if (actionTarget == 0) "$keyLabel 上滑" else "$keyLabel 下滑",
            currentAction = current,
            colors = colors,
            onDismiss = { actionTarget = -1 },
            onSelect = {
                if (actionTarget == 0) editUpValue = it else editDownValue = it
                actionTarget = -1
            }
        )
    }
}

@Composable
private fun GestureBindingEditor(
    title: String,
    mode: String,
    value: String,
    colors: M3Palette,
    onModeChange: (String) -> Unit,
    onValueChange: (String) -> Unit,
    onPickAction: () -> Unit
) {
    M3Text(title, colors.onSurface, 15, FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    SegmentedTabs(
        labels = listOf("文本/符号", "功能动作"),
        selectedIndex = if (mode == ActionConfig.UP_MODE_ACTION) 1 else 0,
        colors = colors,
        onSelect = { onModeChange(if (it == 1) ActionConfig.UP_MODE_ACTION else ActionConfig.UP_MODE_TEXT) }
    )
    Spacer(Modifier.height(6.dp))
    if (mode == ActionConfig.UP_MODE_ACTION) {
        PreferenceRow("$title 功能", "当前：${ActionConfig.labelForAction(value)}", colors, onPickAction)
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            label = { M3Text("$title 输入内容", colors.onSurfaceVariant, 13) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun KeyUpEditor(
    prefs: SharedPreferences,
    keys: List<Array<String>>,
    resetToken: Int,
    colors: M3Palette,
    onChanged: (String, String, String) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        val qwerty = keys.all { it[0].startsWith("S2_") || it[0].startsWith("S3_") }
        val rows = if (qwerty) {
            listOf(keys.take(10), keys.drop(10).take(9), keys.drop(19).take(7)).filter { it.isNotEmpty() }
        } else keys.chunked(3)
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            rows.forEachIndexed { rowIndex, row ->
                val sideWeight = if (qwerty) when (rowIndex) { 1 -> 0.5f; 2 -> 1.5f; else -> 0f } else 0f
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (sideWeight > 0f) Spacer(Modifier.weight(sideWeight))
                    row.forEach { item ->
                        KeyUpTile(
                            prefs = prefs,
                            keyId = item[0],
                            keyLabel = item[1],
                            resetToken = resetToken,
                            colors = colors,
                            modifier = Modifier.weight(1f),
                            onChanged = onChanged
                        )
                    }
                    if (sideWeight > 0f) Spacer(Modifier.weight(sideWeight))
                }
            }
        }
    }
}

private fun hostUpSymbol(context: Context, keyId: String): String =
    ActionConfig.hostSymbolPrefs(context).getString(keyId, "").orEmpty()

private fun strokeHostKeyId(keyId: String): String = when (keyId) {
    "S7_key_1" -> "S1_key_1"
    "S7_key_2" -> "S1_key_2"
    "S7_key_3" -> "S1_key_3"
    "S7_key_4" -> "S1_key_4"
    "S7_key_5" -> "S1_key_5"
    "S7_key_star" -> "S1_key_6"
    "S7_key_symbol" -> "S1_key_7"
    "S7_key_comma" -> "S1_key_8"
    "S7_key_abc" -> "S1_key_9"
    else -> ""
}

private fun findHostFloatText(node: Any?, keyIds: Set<String>): String? {
    when (node) {
        is JSONObject -> {
            val ids = node.optJSONArray("id")
            if (ids != null && (0 until ids.length()).any { ids.optString(it) in keyIds }) {
                val floatText = node.optJSONArray("floatText")
                if (floatText != null) {
                    for (index in 0 until floatText.length()) {
                        floatText.optString(index).takeIf { it.isNotEmpty() }?.let { return it }
                    }
                }
            }
            val keys = node.keys()
            while (keys.hasNext()) {
                findHostFloatText(node.opt(keys.next()), keyIds)?.let { return it }
            }
        }
        is org.json.JSONArray -> {
            for (index in 0 until node.length()) {
                findHostFloatText(node.opt(index), keyIds)?.let { return it }
            }
        }
    }
    return null
}

@Composable
private fun KeyUpTile(
    prefs: SharedPreferences,
    keyId: String,
    keyLabel: String,
    resetToken: Int,
    colors: M3Palette,
    modifier: Modifier,
    onChanged: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val hostPrefs = remember { ActionConfig.hostSymbolPrefs(context) }
    var hostDefault by remember(keyId, resetToken) { mutableStateOf(hostUpSymbol(context, keyId)) }
    DisposableEffect(hostPrefs, keyId) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            if (changedKey == keyId) hostDefault = hostUpSymbol(context, keyId)
        }
        hostPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { hostPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var dialogOpen by remember(keyId, resetToken) { mutableStateOf(false) }
    var mode by remember(keyId, resetToken) {
        mutableStateOf(prefs.getString(ActionConfig.keyUpModeKey(keyId), ActionConfig.UP_MODE_TEXT) ?: ActionConfig.UP_MODE_TEXT)
    }
    var value by remember(keyId, resetToken) {
        mutableStateOf(prefs.getString(ActionConfig.keyUpValueKey(keyId), null).orEmpty())
    }
    val summary = if (mode == ActionConfig.UP_MODE_ACTION) {
        ActionConfig.labelForAction(value)
    } else {
        value.ifBlank { hostDefault.ifBlank { "未设置" } }
    }
    Surface(
        modifier = modifier.heightIn(min = 58.dp).clickable { dialogOpen = true },
        shape = RoundedCornerShape(prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS).coerceIn(0, 60).dp),
        color = colors.surfaceVariant.copy(alpha = 0.38f),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.12f))
    ) {
        Column(Modifier.fillMaxSize().padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            M3Text(keyLabel, colors.onSurface, 14, FontWeight.SemiBold, maxLines = 1)
            Text(
                text = "↑$summary",
                color = colors.primary,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (dialogOpen) {
        var editingMode by remember { mutableStateOf(mode) }
        var input by remember { mutableStateOf(value.ifBlank { hostDefault }) }
        var actionPickerOpen by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = { M3Text("$keyLabel 快捷上划", colors.onSurface, 18, FontWeight.SemiBold) },
            text = {
                Column {
                    SegmentedTabs(
                        labels = listOf("文本/符号", "功能动作"),
                        selectedIndex = if (editingMode == ActionConfig.UP_MODE_ACTION) 1 else 0,
                        colors = colors,
                        onSelect = {
                            editingMode = if (it == 1) ActionConfig.UP_MODE_ACTION else ActionConfig.UP_MODE_TEXT
                            if (editingMode == ActionConfig.UP_MODE_ACTION && ActionConfig.normalizeAction(input) == "none") input = "none"
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    if (editingMode == ActionConfig.UP_MODE_ACTION) {
                        PreferenceRow("上划功能", "当前：${ActionConfig.labelForAction(input)}", colors) { actionPickerOpen = true }
                    } else {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = ActionConfig.sanitizeQwertyUpSymbol(it) },
                            singleLine = true,
                            label = { M3Text("上划输入内容", colors.onSurfaceVariant, 13) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton("保存", colors) {
                    mode = editingMode
                    value = if (editingMode == ActionConfig.UP_MODE_ACTION) ActionConfig.normalizeAction(input) else ActionConfig.sanitizeQwertyUpSymbol(input)
                    onChanged(keyId, mode, value)
                    dialogOpen = false
                }
            },
            dismissButton = { TextButton("取消", colors) { dialogOpen = false } },
            containerColor = colors.surface,
            shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
        )
        if (actionPickerOpen) {
            ActionPickerDialog(
                keyLabel = "$keyLabel 上划",
                currentAction = input,
                colors = colors,
                onDismiss = { actionPickerOpen = false },
                onSelect = { input = it; actionPickerOpen = false }
            )
        }
    }
}

@Composable
private fun QwertyUpSymbolEditor(
    prefs: SharedPreferences,
    resetToken: Int,
    colors: M3Palette,
    onSymbolChanged: (String, String) -> Unit
) {
    val all = remember { ActionConfig.DEFAULT_QWERTY_UP_SYMBOLS.toList() }
    val rows = remember(all) {
        listOf(
            all.take(10),
            all.drop(10).take(9),
            all.drop(19).take(7)
        ).filter { it.isNotEmpty() }
    }
    val keyCorner = prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
        .coerceIn(0, 60)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEachIndexed { rowIndex, row ->
            val sideWeight = when (rowIndex) {
                1 -> 0.5f
                2 -> 1.5f
                else -> 0f
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (sideWeight > 0f) Spacer(Modifier.weight(sideWeight))
                row.forEach { item ->
                    val keyId = item[0]
                    val keyName = keyId.substringAfterLast('_').uppercase(Locale.ROOT)
                    val context = LocalContext.current
                    val hostPrefs = remember { ActionConfig.hostSymbolPrefs(context) }
                    var hostDefault by remember(keyId, resetToken) {
                        mutableStateOf(hostUpSymbol(context, keyId))
                    }
                    DisposableEffect(hostPrefs, keyId) {
                        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
                            if (changedKey == keyId) hostDefault = hostUpSymbol(context, keyId)
                        }
                        hostPrefs.registerOnSharedPreferenceChangeListener(listener)
                        onDispose { hostPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
                    }
                    var showDialog by remember(keyId, resetToken) { mutableStateOf(false) }
                    var value by remember(keyId, resetToken) {
                        mutableStateOf(prefs.getString(ActionConfig.qwertyUpSymbolKey(keyId), null).orEmpty())
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { showDialog = true },
                        shape = RoundedCornerShape(keyCorner.dp),
                        color = colors.surfaceVariant.copy(alpha = 0.34f),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.10f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 1.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            M3Text(value.ifBlank { hostDefault.ifBlank { "-" } }, colors.primary, 10, FontWeight.SemiBold, maxLines = 1)
                            Spacer(Modifier.height(1.dp))
                            M3Text(keyName, colors.onSurfaceVariant, 11, FontWeight.Medium, maxLines = 1)
                        }
                    }
                    if (showDialog) {
                        var input by remember { mutableStateOf(value) }
                        AlertDialog(
                            onDismissRequest = { showDialog = false },
                            title = { M3Text("$keyName 上滑符号", colors.onSurface, 18, FontWeight.SemiBold) },
                            text = {
                                Column {
                                    M3Text(
                                        "最多 4 个字符；留空表示不覆盖。当前键盘默认：${hostDefault.ifBlank { "等待输入法上报" }}",
                                        colors.onSurfaceVariant,
                                        14
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = input,
                                        onValueChange = { input = ActionConfig.sanitizeQwertyUpSymbol(it) },
                                        singleLine = true,
                                        placeholder = {
                                            M3Text(hostDefault.ifBlank { "使用键盘默认符号" }, colors.onSurfaceVariant, 13)
                                        }
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton("保存", colors) {
                                    value = ActionConfig.sanitizeQwertyUpSymbol(input)
                                    onSymbolChanged(keyId, value)
                                    showDialog = false
                                }
                            },
                            dismissButton = {
                                TextButton("取消", colors) { showDialog = false }
                            },
                            containerColor = colors.surface,
                            shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
                        )
                    }
                }
                if (sideWeight > 0f) Spacer(Modifier.weight(sideWeight))
            }
        }
    }
}

@Composable
private fun ActionKeyboardMap(
    context: Context,
    prefs: SharedPreferences,
    keys: List<Array<String>>,
    resetToken: Int,
    colors: M3Palette,
    onActionChanged: (String, String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        val isT9 = keys.all { it[0].startsWith("S1_") }
        val isStroke = keys.all { it[0].startsWith("S7_") }
        val rows = remember(keys, isT9, isStroke) {
            when {
                isT9 || isStroke -> keys.chunked(3)
                else -> listOf(
                    keys.take(10),
                    keys.drop(10).take(9),
                    keys.drop(19).take(7)
                ).filter { it.isNotEmpty() }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            rows.forEachIndexed { rowIndex, row ->
                val sideWeight = if (isT9 || isStroke) 0f else when (rowIndex) {
                    1 -> 0.5f
                    2 -> 1.5f
                    else -> 0f
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (sideWeight > 0f) {
                        Spacer(Modifier.weight(sideWeight))
                    }
                    row.forEach { key ->
                        ActionKeyTile(
                            context = context,
                            prefs = prefs,
                            keyId = key[0],
                            keyLabel = key[1],
                            resetToken = resetToken,
                            colors = colors,
                            modifier = Modifier.weight(1f),
                            compact = !(isT9 || isStroke),
                            onActionChanged = onActionChanged
                        )
                    }
                    if (sideWeight > 0f) {
                        Spacer(Modifier.weight(sideWeight))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionKeyTile(
    context: Context,
    prefs: SharedPreferences,
    keyId: String,
    keyLabel: String,
    resetToken: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onActionChanged: (String, String) -> Unit
) {
    var summary by remember {
        mutableStateOf(ActionConfig.labelForAction(prefs.getString(keyId, ActionConfig.defaultAction(keyId))))
    }
    LaunchedEffect(resetToken) {
        summary = ActionConfig.labelForAction(prefs.getString(keyId, ActionConfig.defaultAction(keyId)))
    }
    var pickerOpen by remember { mutableStateOf(false) }
    val keyCorner = prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
        .coerceIn(0, 60)
    Surface(
        modifier = modifier
            .heightIn(min = if (compact) 52.dp else 62.dp)
            .clickable { pickerOpen = true },
        shape = RoundedCornerShape(keyCorner.dp),
        color = colors.surfaceVariant.copy(alpha = 0.42f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 2.dp else 8.dp, vertical = if (compact) 4.dp else 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            M3Text(keyLabel, colors.onSurface, if (compact) 17 else 15, FontWeight.SemiBold)
            Spacer(Modifier.height(if (compact) 1.dp else 2.dp))
            M3Text(summary, colors.onSurfaceVariant, if (compact) 9 else 11, maxLines = 2)
        }
    }
    if (pickerOpen) {
        ActionPickerDialog(
            keyLabel = keyLabel,
            currentAction = prefs.getString(keyId, ActionConfig.defaultAction(keyId)),
            colors = colors,
            onDismiss = { pickerOpen = false },
            onSelect = { action ->
                summary = ActionConfig.labelForAction(action)
                onActionChanged(keyId, action)
                pickerOpen = false
            }
        )
    }
}

@Composable
private fun ActivationChip(isActivated: Boolean, colors: M3Palette, onClick: () -> Unit) {
    val chipContainer = if (isActivated) {
        colors.surface.copy(alpha = 0.16f)
    } else {
        colors.surfaceVariant.copy(alpha = 0.34f)
    }
    val chipContent = if (isActivated) colors.primary else colors.error
    val chipBorder = if (isActivated) colors.primary.copy(alpha = 0.28f) else colors.error.copy(alpha = 0.30f)
    AssistChip(
        onClick = onClick,
        label = {
            M3Text(
                text = if (isActivated) "已激活 ✓" else "未激活 · 点击激活",
                color = chipContent,
                sizeSp = 12,
                weight = FontWeight.Medium
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = chipContainer,
            labelColor = chipContent
        ),
        border = AssistChipDefaults.assistChipBorder(
            enabled = true,
            borderColor = chipBorder
        )
    )
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun AboutTitleBarIdentityActions(colors: M3Palette, onOpenUrl: (String) -> Unit) {
    val context = LocalContext.current
    val versionLabel = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            "v${info.versionName.orEmpty()} ($code)"
        }.getOrDefault("v2.0beta (244)")
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val identity: @Composable () -> Unit = {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AboutModuleIcon()
                Spacer(Modifier.width(12.dp))
                AboutModuleIdentity(versionLabel, colors, Alignment.Start, TextAlign.Start, Modifier.weight(1f))
            }
        }
        if (maxWidth >= 760.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { identity() }
                Box(Modifier.widthIn(max = 430.dp)) { ProjectCommunityTextLinkGrid(colors, onOpenUrl) }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                identity()
                Spacer(Modifier.height(6.dp))
                ProjectCommunityTextLinkGrid(colors, onOpenUrl)
            }
        }
    }
}

@Composable
private fun AboutModuleIcon() {
    Image(
        painter = painterResource(R.drawable.icon),
        contentDescription = "模块图标",
        modifier = Modifier.size(52.dp).clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
    )
}

@Composable
private fun AboutModuleIdentity(
    versionLabel: String,
    colors: M3Palette,
    horizontalAlignment: Alignment.Horizontal,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    Column(modifier, horizontalAlignment = horizontalAlignment) {
        M3Text("WeTyper", colors.onSurface, 20, FontWeight.SemiBold, modifier = Modifier.fillMaxWidth(), maxLines = 1, textAlign = textAlign)
        Spacer(Modifier.height(2.dp))
        M3Text("$versionLabel · 微信输入法增强模块", colors.onSurfaceVariant, 12, modifier = Modifier.fillMaxWidth(), maxLines = 2, textAlign = textAlign)
        Spacer(Modifier.height(6.dp))
        M3Text("作者：小丞 & 尘诺岚", colors.onSurfaceVariant, 12, FontWeight.Medium, modifier = Modifier.fillMaxWidth(), maxLines = 1, textAlign = textAlign)
    }
}

private fun openExternalUrlSafely(context: Context, rawUrl: String, onFailure: () -> Unit) {
    val url = rawUrl.trim()
    val uri = runCatching { Uri.parse(url) }.getOrNull()
    val scheme = uri?.scheme?.lowercase(Locale.ROOT)
    if (uri == null || url.isBlank() || scheme !in setOf("http", "https", "tg", "mqqapi")) {
        onFailure()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val canHandle = runCatching { intent.resolveActivity(context.packageManager) != null }.getOrDefault(false)
    if (!canHandle) {
        onFailure()
        return
    }
    runCatching { context.startActivity(intent) }.onFailure { onFailure() }
}

private data class CommunityMenuLinkSpec(val title: String, val url: String)

private data class CommunityEntranceSpec(
    val title: String,
    val iconRes: Int,
    val url: String? = null,
    val menuLinks: List<CommunityMenuLinkSpec> = emptyList()
)

@Composable
private fun ProjectCommunityTextLinkGrid(colors: M3Palette, onOpenUrl: (String) -> Unit) {
    val entrances = listOf(
        CommunityEntranceSpec(
            title = "项目主页",
            iconRes = R.drawable.ic_about_project,
            url = "https://github.com/A-Kevin1217/WeTyper"
        ),
        CommunityEntranceSpec(
            title = "酷安社区",
            iconRes = R.drawable.ic_about_coolapk,
            menuLinks = listOf(
                CommunityMenuLinkSpec("小丞主页", "https://www.coolapk.com/u/672348"),
                CommunityMenuLinkSpec("尘诺岚主页", "https://www.coolapk.com/u/34879510")
            )
        ),
        CommunityEntranceSpec(
            title = "交流社群",
            iconRes = R.drawable.ic_about_community,
            menuLinks = listOf(
                CommunityMenuLinkSpec("Telegram 社区", "https://t.me/+l2kd07Hxy7s1Nzg1"),
                CommunityMenuLinkSpec("QQ 交流群", "https://qm.qq.com/q/yFssFOHNeM")
            )
        )
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(AboutHeaderActionLayoutPolicy.ACTION_GAP_DP.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        entrances.forEach { entrance ->
            ProjectCommunityEntrance(
                entrance = entrance,
                colors = colors,
                modifier = Modifier.weight(1f).widthIn(min = 0.dp),
                onOpenUrl = onOpenUrl
            )
        }
    }
}

@Composable
private fun ExperimentalFeaturesOverviewCard(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    colors: M3Palette,
    clipboardBusy: Boolean,
    clipboardCount: Int,
    dictionaryBusy: Boolean,
    dictionaryStatus: String,
    dictionaryDirectoryCount: Int,
    debugLogEnabled: Boolean,
    debugLogMaxMb: Int,
    onDebugLogMaxMbChange: (Int) -> Unit,
    onDebugLogEnabledChange: (Boolean) -> Unit,
    onRequestClipboardHistory: () -> Unit,
    onExportClipboardHistory: () -> Unit,
    onRequestRootAndDiscover: () -> Unit,
    onExportDictionaryText: () -> Unit,
    onBackupDictionary: () -> Unit,
    onRestoreDictionary: () -> Unit
) {
    val motionSpeed = LocalSettingsMotionSpeed.current
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = settingsMotionSpringStiffness(520f, motionSpeed)),
        label = "settings-experimental-card-chevron"
    )
    ToolboxItemSurface(colors = colors, modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = settingsMotionSpringStiffness(430f, motionSpeed)
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                    .clickable { onExpandedChange(!expanded) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                    M3Text("实验性功能", colors.onSurface, 16, FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    M3Text(
                        buildString {
                            append(if (debugLogEnabled) "日志开" else "日志关")
                            append(" · 剪贴板")
                            append(if (clipboardBusy) "读取中" else "${clipboardCount} 条")
                            append(" · Root ")
                            append(
                                when {
                                    dictionaryBusy -> "处理中"
                                    dictionaryDirectoryCount > 0 -> "${dictionaryDirectoryCount} 个词库"
                                    else -> dictionaryStatus.ifBlank { "未扫描" }.take(12)
                                }
                            )
                        },
                        colors.onSurfaceVariant,
                        12,
                        maxLines = 2
                    )
                }
                Spacer(Modifier.width(10.dp))
                ExperimentalChip(WeTyperExperimentalFeatures.LABEL, colors)
                Spacer(Modifier.width(8.dp))
                Image(
                    painter = painterResource(R.drawable.ic_expand_line),
                    contentDescription = if (expanded) "收起实验性功能" else "展开实验性功能",
                    colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = iconRotation }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = settingsMotionSpringStiffness(400f, motionSpeed)
                    )
                ) + fadeIn(tween(settingsMotionDuration(180, motionSpeed), easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = 0.90f,
                        stiffness = settingsMotionSpringStiffness(500f, motionSpeed)
                    )
                ) + fadeOut(tween(settingsMotionDuration(120, motionSpeed), easing = EaseOut))
            ) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                    M3Divider(colors)
                    Spacer(Modifier.height(12.dp))
                    M3Text("实验性功能可以使用，但不保证稳定性，可能失败；敏感操作只在你明确点击后执行。", colors.error, 12, FontWeight.Medium, maxLines = 3)
                    Spacer(Modifier.height(14.dp))
            TaskSwitchLine(
                title = "调试模式",
                summary = "记录模块日志、生命周期与托管异常，保存至 Download/WeTyper",
                checked = debugLogEnabled,
                colors = colors,
                onCheckedChange = onDebugLogEnabledChange
            )
            M3Text(
                "覆盖 WeTyper/Xposed 模块日志、Hook 生命周期、主应用和 package:* 子进程 Java/Kotlin 未捕获异常；不采集 android.util.Log/Logcat、native fatal signals 或系统 Tombstones。日志异步写入并自动轮转；剪贴板正文、激活码、令牌、密码和设备标识默认脱敏。",
                colors.onSurfaceVariant,
                11,
                maxLines = 6
            )
            Spacer(Modifier.height(10.dp))
            var storageMenuExpanded by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                PreferenceRow(
                    title = "日志存储上限",
                    summary = "当前 ${DebugLogRetentionPolicy.label(debugLogMaxMb)} · 封存成功后清理原日志",
                    colors = colors,
                    onClick = { storageMenuExpanded = true }
                )
                AnchoredChoiceMenu(
                    expanded = storageMenuExpanded,
                    colors = colors,
                    onDismiss = { storageMenuExpanded = false }
                ) {
                    DebugLogRetentionPolicy.choicesMb.forEach { choice ->
                        AnchoredChoiceItem(
                            title = DebugLogRetentionPolicy.label(choice),
                            summary = if (choice == DebugLogRetentionPolicy.UNLIMITED_MB) "不自动清理历史压缩包" else "超限后按最旧压缩包清理",
                            colors = colors,
                            selected = debugLogMaxMb == choice,
                            onClick = {
                                storageMenuExpanded = false
                                onDebugLogMaxMbChange(choice)
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            M3Text(WeTyperExperimentalFeatures.ClipboardHistoryExport.title, colors.onSurface, 14, FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(3.dp))
            M3Text(
                if (clipboardCount > 0) "已安全读取 $clipboardCount 条，可导出 JSON" else "通过签名权限与一次性回调向微信输入法 :hld 请求完整历史",
                colors.onSurfaceVariant, 12, maxLines = 3
            )
            Spacer(Modifier.height(9.dp))
            ResponsiveActionGroup(
                first = { FilledButton(if (clipboardBusy) "读取中…" else "读取完整历史", colors, onRequestClipboardHistory) },
                second = if (clipboardCount > 0) ({ TextButton("导出 JSON", colors, onExportClipboardHistory) }) else null
            )
            Spacer(Modifier.height(14.dp))
            M3Divider(colors)
            Spacer(Modifier.height(14.dp))
            M3Text(WeTyperExperimentalFeatures.RootDictionaryTools.title, colors.onSurface, 14, FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(3.dp))
            M3Text(
                if (dictionaryDirectoryCount > 0) "已发现 $dictionaryDirectoryCount 个安全词库目录" else dictionaryStatus,
                colors.onSurfaceVariant, 12, maxLines = 4
            )
            Spacer(Modifier.height(9.dp))
            ResponsiveActionGroup(
                first = { FilledButton(if (dictionaryBusy) "处理中…" else "授权 Root 并扫描", colors, onRequestRootAndDiscover) },
                second = { TextButton("恢复备份", colors, onRestoreDictionary) }
            )
            if (dictionaryDirectoryCount > 0) {
                Spacer(Modifier.height(8.dp))
                ResponsiveActionGroup(
                    first = { TextButton("导出可读文本", colors, onExportDictionaryText) },
                    second = { TextButton("创建原始备份", colors, onBackupDictionary) }
                )
            }
                }
            }
        }
    }
}

@Composable
private fun ProjectCommunityEntrance(
    entrance: CommunityEntranceSpec,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onOpenUrl: (String) -> Unit
) {
    var dialogOpen by remember(entrance.title) { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .semantics { contentDescription = entrance.title }
                .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                .clickable {
                    entrance.url?.let(onOpenUrl) ?: run { dialogOpen = true }
                }
                .padding(horizontal = 2.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(entrance.iconRes),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = entrance.title,
                color = colors.onSurfaceVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                textAlign = TextAlign.Start
            )
        }
        AnchoredChoiceMenu(
            expanded = dialogOpen,
            colors = colors,
            onDismiss = { dialogOpen = false }
        ) {
            entrance.menuLinks.forEach { link ->
                AnchoredChoiceItem(
                    title = link.title,
                    colors = colors,
                    onClick = {
                        dialogOpen = false
                        onOpenUrl(link.url)
                    }
                )
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    index: Int = 0,
    contentEdgeToEdge: Boolean = false,
    focused: Boolean = false,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = token.sectionSpacingDp.dp)
            .then(
                if (focused) Modifier.settingsSceneMaterial(
                    SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight,
                    colors.primaryContainer,
                    SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current),
                    modifierFallbackAlpha = 0.72f,
                    dynamicGlowAlpha = 0.65f
                ) else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = token.horizontalPaddingDp.dp,
                    vertical = 0.dp
                )
                .padding(top = token.sectionTitleTopPaddingDp.dp, bottom = token.sectionTitleBottomPaddingDp.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            M3Text(
                text = title,
                color = if (token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX) colors.onSurface else colors.onSurfaceVariant,
                sizeSp = token.sectionTitleSizeSp,
                weight = if (token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            trailing()
        }
        CompositionLocalProvider(LocalSettingsPageMotionLayer provides index.coerceIn(0, 3)) {
            Column(
                modifier = if (contentEdgeToEdge) Modifier.fillMaxWidth()
                else Modifier.padding(horizontal = token.horizontalPaddingDp.dp),
                content = content
            )
        }
    }
}

private fun Modifier.searchTargetHighlight(
    colors: M3Palette,
    visible: Boolean,
    revision: Int,
    reduceMotion: Boolean
): Modifier = then(Modifier.composed {
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    val shape = RoundedCornerShape(token.cardCornerDp.dp)
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduceMotion) tween(18) else tween(220),
        label = "settings-search-card-highlight-$revision"
    )
    drawWithContent {
        drawContent()
        if (alpha > 0.01f) {
            drawRoundRect(
                color = colors.primary.copy(alpha = 0.16f * alpha),
                cornerRadius = CornerRadius(token.cardCornerDp.dp.toPx(), token.cardCornerDp.dp.toPx())
            )
            drawRoundRect(
                color = colors.primary.copy(alpha = 0.38f * alpha),
                style = Stroke(width = 1.25.dp.toPx()),
                cornerRadius = CornerRadius(token.cardCornerDp.dp.toPx(), token.cardCornerDp.dp.toPx())
            )
        }
    }.clip(shape)
})

private fun Modifier.settingsNoRippleClickable(
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        role = role,
        onClick = onClick
    )
}

@Composable
private fun SearchResultRow(
    entry: SettingsSearchIndexPolicy.Entry,
    colors: M3Palette,
    focused: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .then(
                if (focused) Modifier.settingsSceneMaterial(
                    SettingsSurfaceMaterialPolicy.Scene.SearchLocationHighlight,
                    colors.primaryContainer,
                    SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current),
                    modifierFallbackAlpha = 0.82f,
                    dynamicGlowAlpha = 0.75f
                ) else Modifier
            )
            .padding(if (focused) 2.dp else 0.dp)
    ) {
    ToolboxItemSurface(colors = colors, soft = true, onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    M3Text(entry.title, colors.onSurface, 15, FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    M3Text(SettingsSearchIndexPolicy.resultContext(entry), colors.primary, 12, FontWeight.Medium, maxLines = 2)
                    Spacer(Modifier.height(2.dp))
                    M3Text(entry.summary, colors.onSurfaceVariant, 11, maxLines = 2)
                }
                Spacer(Modifier.width(8.dp))
                SearchPageChip(label = entry.group.ifBlank { SettingsSearchIndexPolicy.pageLabel(entry.page) }, colors = colors)
            }
            if (entry.experimental) {
                Spacer(Modifier.height(8.dp))
                ExperimentalChip(label = SettingsSearchIndexPolicy.experimentalLabel(entry) ?: WeTyperExperimentalFeatures.LABEL, colors = colors)
            }
        }
    }
    }
}

@Composable
private fun SearchPageChip(label: String, colors: M3Palette) {
    val opacityFactor = settingsCardOpacityFactor()
    Surface(
        shape = SettingsSceneShapeTokens.Capsule,
        color = colors.surfaceVariant.copy(alpha = (0.75f * opacityFactor).coerceAtLeast(0.12f)),
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.08f))
    ) {
        M3Text(label, colors.onSurfaceVariant, 11, FontWeight.Medium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun ExperimentalChip(label: String, colors: M3Palette) {
    Surface(
        shape = SettingsSceneShapeTokens.Capsule,
        color = colors.primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.18f))
    ) {
        M3Text(label, colors.primary, 11, FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun SoundFeedbackSettingsSection(
    modifier: Modifier = Modifier,
    prefs: SharedPreferences,
    selectedSlotIndex: Int,
    resetToken: Int,
    colors: M3Palette,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSlotSelected: (Int) -> Unit,
    onImportSound: (KeyFeedbackSlot) -> Unit,
    onChanged: () -> Unit,
    onReloadChanged: () -> Unit
) {
    val slots = KeyFeedbackSlot.values()
    val slot = slots[selectedSlotIndex.coerceIn(0, slots.lastIndex)]
    var soundEnabled by remember(resetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_SOUND_ENABLED, ActionConfig.DEFAULT_SOUND_ENABLED))
    }
    var path by remember(slot.pathKey(), resetToken) {
        mutableStateOf(prefs.getString(slot.pathKey(), "").orEmpty())
    }
    var importedName by remember(slot.nameKey(), resetToken) {
        mutableStateOf(prefs.getString(slot.nameKey(), "").orEmpty())
    }
    Section(
        title = "按键音效",
        modifier = modifier,
        colors = colors,
        index = 1
    ) {
        ExpandableSettingsGroup(
            title = "槽位配置",
            summary = "选择音频、导入文件并调节音量",
            expanded = expanded,
            colors = colors,
            contentEnabled = soundEnabled,
            onToggle = { onExpandedChange(!expanded) },
            trailingContent = {
                CompactTitleBarSwitchControls(
                    checked = soundEnabled,
                    colors = colors,
                    contentDescription = "按键音效总开关",
                    onCheckedChange = { enabled ->
                        if (enabled != soundEnabled) {
                            soundEnabled = enabled
                            prefs.edit().putBoolean(ActionConfig.KEY_SOUND_ENABLED, enabled).apply()
                            onReloadChanged()
                        }
                    }
                )
            }
        ) {
            SegmentedPreferenceRow(
                title = "音效槽位",
                summary = "当前：${slot.title} · ${importedName.ifBlank { "未导入自定义音频" }}",
                labels = slots.map { it.title },
                selectedIndex = selectedSlotIndex.coerceIn(0, slots.lastIndex),
                colors = colors,
                onSelect = onSlotSelected
            )
            M3Divider(colors)
            PreferenceRow(
                title = "${slot.title}音效",
                summary = if (path.isBlank()) "未导入：运行时按缺失失败闭合" else "使用：${importedName.ifBlank { path.substringAfterLast('/') }}",
                colors = colors
            )
            M3Divider(colors)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MaterialButton(
                    onClick = { onImportSound(slot) },
                    modifier = Modifier.weight(1f),
                    shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                ) {
                    M3Text("导入音频", colors.onPrimary, 13, FontWeight.SemiBold)
                }
            MaterialButton(
                onClick = {
                    path = ""
                    importedName = ""
                    prefs.edit()
                        .remove(slot.pathKey())
                        .remove(slot.nameKey())
                        .apply()
                    onChanged()
                },
                    enabled = path.isNotBlank() || importedName.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant, contentColor = colors.onSurfaceVariant)
                ) {
                    M3Text("清除", colors.onSurfaceVariant, 13, FontWeight.SemiBold)
                }
            }
            if (path.isNotBlank()) {
                M3Text(
                    "已导入：${importedName.ifBlank { path.substringAfterLast('/') }}",
                    colors.onSurfaceVariant,
                    12,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    maxLines = 1
                )
            }
            M3Divider(colors)
            SliderPrefRow(
                prefs = prefs,
                key = slot.volumeKey(),
                title = "${slot.title}音量",
                unit = "%",
                min = 1,
                max = 100,
                resetToken = resetToken,
                colors = colors,
                onChanged = onChanged
            )
        }
    }
}

@Composable
private fun SlotHapticSettingsSection(
    modifier: Modifier = Modifier,
    prefs: SharedPreferences,
    selectedSlotIndex: Int,
    resetToken: Int,
    colors: M3Palette,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSlotSelected: (Int) -> Unit,
    onResetHaptics: () -> Unit,
    onMasterEnabledChange: (Boolean) -> Unit,
    onChanged: () -> Unit
) {
    val slots = HapticFeedbackSlot.values()
    val slot = slots[selectedSlotIndex.coerceIn(0, slots.lastIndex)]
    var hapticEnabled by remember(resetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_HAPTIC_ENABLED, ActionConfig.DEFAULT_HAPTIC_ENABLED))
    }
    var stageMode by remember(slot.stageModeKey(), resetToken) {
        mutableStateOf(HapticStageMode.normalize(prefs.getString(slot.stageModeKey(), HapticStageMode.DOUBLE.id)))
    }
    var editDownStage by remember(slot.id, resetToken) { mutableStateOf(true) }
    val editingDown = stageMode == HapticStageMode.SINGLE || editDownStage
    val curveKey = if (stageMode == HapticStageMode.DOUBLE) slot.curveKey(editingDown) else slot.curveKey()
    val durationKey = if (stageMode == HapticStageMode.DOUBLE) slot.durationKey(editingDown) else slot.durationKey()
    val strengthKey = if (stageMode == HapticStageMode.DOUBLE) slot.strengthKey(editingDown) else slot.strengthKey()
    val typeKey = if (stageMode == HapticStageMode.DOUBLE) slot.typeKey(editingDown) else slot.typeKey()
    val systemStyleKey = if (stageMode == HapticStageMode.DOUBLE) slot.systemStyleKey(editingDown) else slot.systemStyleKey()
    val fallbackCurve = prefs.getString(slot.curveKey(), FeedbackCurvePolicy.DEFAULT_CURVE) ?: FeedbackCurvePolicy.DEFAULT_CURVE
    var feedbackType by remember(typeKey, resetToken) {
        mutableStateOf(HapticFeedbackType.normalize(prefs.getString(typeKey, null) ?: legacyHapticType(prefs, editingDown).id))
    }
    var curve by remember(curveKey, resetToken) { mutableStateOf(prefs.getString(curveKey, fallbackCurve) ?: fallbackCurve) }
    var hapticDuration by remember(durationKey, resetToken) {
        mutableIntStateOf(prefs.getInt(durationKey, defaultIntForPref(durationKey)).coerceIn(1, 200))
    }
    var hapticStrength by remember(strengthKey, resetToken) {
        mutableIntStateOf(prefs.getInt(strengthKey, defaultIntForPref(strengthKey)).coerceIn(1, 255))
    }
    var systemStyle by remember(systemStyleKey, resetToken) {
        mutableIntStateOf(prefs.getInt(systemStyleKey, if (editingDown) ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE else ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE))
    }
    var customPresets by remember(resetToken) {
        mutableStateOf(NamedHapticPresetPolicy.decode(prefs.getString(NamedHapticPresetPolicy.STORAGE_KEY, "")))
    }
    var selectedCustomName by remember(slot.id, curveKey, resetToken) { mutableStateOf("") }
    var presetDialogAction by remember { mutableStateOf<String?>(null) }
    val previewCurve = remember(curve, hapticDuration, hapticStrength) {
        FeedbackCurvePolicy.withPeakAmplitude(FeedbackCurvePolicy.withTotalDuration(curve, hapticDuration), hapticStrength)
    }
    fun persistCustomPresets(next: List<NamedHapticPreset>) {
        customPresets = next
        prefs.edit().putString(NamedHapticPresetPolicy.STORAGE_KEY, NamedHapticPresetPolicy.encode(next)).apply()
        onChanged()
    }

    Section(
        title = "按键震动",
        modifier = modifier,
        colors = colors,
        index = 2
    ) {
        ExpandableSettingsGroup(
            title = "槽位与阶段",
            summary = "选择波形、系统触感或固定震动",
            expanded = expanded,
            colors = colors,
            contentEnabled = hapticEnabled,
            onToggle = { onExpandedChange(!expanded) },
            trailingContent = {
                CompactTitleBarSwitchControls(
                    checked = hapticEnabled,
                    colors = colors,
                    contentDescription = "按键震动总开关",
                    onCheckedChange = { enabled ->
                        if (enabled != hapticEnabled) {
                            prefs.edit().putBoolean(ActionConfig.KEY_HAPTIC_ENABLED, enabled).apply()
                            hapticEnabled = enabled
                            onMasterEnabledChange(enabled)
                            onChanged()
                        }
                    }
                )
            }
        ) {
            SegmentedPreferenceRow(
                title = "震动槽位",
                summary = "当前：${slot.title}",
                labels = slots.map { it.title },
                selectedIndex = selectedSlotIndex.coerceIn(0, slots.lastIndex),
                horizontalScrollable = true,
                colors = colors,
                onSelect = onSlotSelected
            )
            M3Divider(colors)
            SegmentedPreferenceRow(
                title = "震动阶段",
                summary = if (stageMode == HapticStageMode.SINGLE) "单段：仅按下时执行" else "双段：按下与抬起分别执行",
                labels = listOf("单段", "双段"),
                selectedIndex = if (stageMode == HapticStageMode.SINGLE) 0 else 1,
                colors = colors,
                onSelect = { index ->
                    stageMode = if (index == 0) HapticStageMode.SINGLE else HapticStageMode.DOUBLE
                    // prefs.edit().putString(slot.stageModeKey(), stageMode.id).commit()
                    prefs.edit().putString(slot.stageModeKey(), stageMode.id).apply()
                    onChanged()
                }
            )
            if (stageMode == HapticStageMode.DOUBLE) {
                M3Divider(colors)
                SegmentedPreferenceRow(
                    title = "编辑阶段",
                    summary = if (editDownStage) "正在设置按下反馈" else "正在设置抬起反馈",
                    labels = listOf("按下", "抬起"),
                    selectedIndex = if (editDownStage) 0 else 1,
                    colors = colors,
                    onSelect = { editDownStage = it == 0 }
                )
            }
            M3Divider(colors)
            SegmentedPreferenceRow(
                title = if (stageMode == HapticStageMode.SINGLE) "单段反馈类型" else if (editDownStage) "按下反馈类型" else "抬起反馈类型",
                summary = "当前：${feedbackType.title}",
                labels = HapticFeedbackType.values().map { it.title },
                selectedIndex = feedbackType.ordinal,
                colors = colors,
                onSelect = { index ->
                    feedbackType = HapticFeedbackType.values()[index.coerceIn(0, HapticFeedbackType.values().lastIndex)]
                    prefs.edit().putString(typeKey, feedbackType.id).apply()
                    onChanged()
                }
            )
            when (feedbackType) {
                HapticFeedbackType.OFF -> Unit
                HapticFeedbackType.SYSTEM -> {
                    M3Divider(colors)
                    HapticSystemStyleRow("系统触感风格", systemStyle, colors) {
                        systemStyle = it
                        prefs.edit().putInt(systemStyleKey, it).apply()
                        onChanged()
                    }
                }
                HapticFeedbackType.FIXED -> {
                    M3Divider(colors)
                    SliderRow("固定震动时长", "当前 ${hapticDuration}ms", hapticDuration, 1, 200, colors, {
                        hapticDuration = it
                    }, { finalValue ->
                        hapticDuration = finalValue
                        prefs.edit().putInt(durationKey, finalValue).apply()
                        onChanged()
                    })
                    M3Divider(colors)
                    SliderRow("固定震动强度", "当前 ${hapticStrength}/255", hapticStrength, 1, 255, colors, {
                        hapticStrength = it
                    }, { finalValue ->
                        hapticStrength = finalValue
                        prefs.edit().putInt(strengthKey, finalValue).apply()
                        onChanged()
                    })
                }
                HapticFeedbackType.WAVEFORM -> {
                    M3Divider(colors)
                    HapticCurvePreview(
                        if (stageMode == HapticStageMode.SINGLE) "单段自定义波形" else if (editDownStage) "按下自定义波形" else "抬起自定义波形",
                        previewCurve,
                        colors
                    )
                    M3Divider(colors)
                    SegmentedPreferenceRow(
                        title = "内置预设",
                        summary = "内置预设不会被重命名、覆盖或删除",
                        labels = listOf("轻触", "清脆", "柔和", "回弹"),
                        selectedIndex = FeedbackCurvePolicy.PRESETS.indexOf(curve).coerceAtLeast(0),
                        colors = colors,
                        onSelect = { index ->
                            curve = FeedbackCurvePolicy.PRESETS[index.coerceIn(0, FeedbackCurvePolicy.PRESETS.lastIndex)]
                            selectedCustomName = ""
                            prefs.edit().putString(curveKey, curve).apply()
                            onChanged()
                        }
                    )
                    M3Divider(colors)
                    HapticCustomPresetManagementCard(
                        customPresets = customPresets,
                        selectedCustomName = selectedCustomName,
                        colors = colors,
                        onSelect = { preset ->
                            selectedCustomName = preset.name
                            curve = preset.curve
                            prefs.edit().putString(curveKey, curve).apply()
                            onChanged()
                        },
                        onAdd = { presetDialogAction = "add" },
                        onRename = { presetDialogAction = "rename" },
                        onOverwrite = {
                            NamedHapticPresetPolicy.overwrite(customPresets, selectedCustomName, previewCurve)?.let(::persistCustomPresets)
                        },
                        onDelete = {
                            persistCustomPresets(NamedHapticPresetPolicy.delete(customPresets, selectedCustomName))
                            selectedCustomName = ""
                        }
                    )
                    M3Divider(colors)
                    SliderRow("波形时长", "当前 ${hapticDuration}ms", hapticDuration, 1, 200, colors, {
                        hapticDuration = it
                    }, { finalValue ->
                        hapticDuration = finalValue
                        prefs.edit().putInt(durationKey, finalValue).apply()
                        onChanged()
                    })
                    M3Divider(colors)
                    SliderRow("波形强度", "当前 ${hapticStrength}/255", hapticStrength, 1, 255, colors, {
                        hapticStrength = it
                    }, { finalValue ->
                        hapticStrength = finalValue
                        prefs.edit().putInt(strengthKey, finalValue).apply()
                        onChanged()
                    })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton("重置按键震动", colors, onResetHaptics)
            }
        }
    }
    presetDialogAction?.let { action ->
        HapticPresetNameDialog(
            title = if (action == "rename") "重命名自定义预设" else "新增自定义预设",
            initialName = if (action == "rename") selectedCustomName else "",
            colors = colors,
            onDismiss = { presetDialogAction = null },
            onConfirm = { name ->
                val next = if (action == "rename") NamedHapticPresetPolicy.rename(customPresets, selectedCustomName, name)
                else NamedHapticPresetPolicy.add(customPresets, name, previewCurve)
                next?.let {
                    persistCustomPresets(it); selectedCustomName = name.trim().take(24)
                }
                presetDialogAction = null
            }
        )
    }
}

private fun legacyHapticType(prefs: SharedPreferences, isDown: Boolean): HapticFeedbackType {
    if (prefs.getBoolean(ActionConfig.KEY_HAPTIC_ENABLED, ActionConfig.DEFAULT_HAPTIC_ENABLED)) return HapticFeedbackType.WAVEFORM
    return when (prefs.getInt(
        if (isDown) ActionConfig.KEY_HAPTIC_DOWN_MODE else ActionConfig.KEY_HAPTIC_UP_MODE,
        if (isDown) ActionConfig.DEFAULT_HAPTIC_DOWN_MODE else ActionConfig.DEFAULT_HAPTIC_UP_MODE
    )) {
        1 -> HapticFeedbackType.SYSTEM
        2 -> HapticFeedbackType.FIXED
        else -> HapticFeedbackType.OFF
    }
}

@Composable
private fun HapticPresetNameDialog(
    title: String,
    initialName: String,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { M3Text(title, colors.onSurface, 20, FontWeight.SemiBold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(24) },
                singleLine = true,
                label = { M3Text("预设名称", colors.onSurfaceVariant, 12) },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            MaterialTextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                M3Text("保存", colors.primary, 14, FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton("取消", colors, onClick = onDismiss) }
    )
}

@Composable
private fun HapticCustomPresetManagementCard(
    customPresets: List<NamedHapticPreset>,
    selectedCustomName: String,
    colors: M3Palette,
    onSelect: (NamedHapticPreset) -> Unit,
    onAdd: () -> Unit,
    onRename: () -> Unit,
    onOverwrite: () -> Unit,
    onDelete: () -> Unit
) {
    ToolboxItemSurface(colors = colors) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            M3Text("自定义预设管理", colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(
                if (selectedCustomName.isBlank()) "选择、创建和维护命名波形预设" else "当前：$selectedCustomName",
                colors.onSurfaceVariant,
                13,
                maxLines = 2
            )
            if (customPresets.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    customPresets.take(4).forEach { preset ->
                        val selected = preset.name == selectedCustomName
                        val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(shape)
                                .background(if (selected) colors.primary.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.03f))
                                .border(1.dp, if (selected) colors.primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.07f), shape)
                                .clickable { onSelect(preset) },
                            contentAlignment = Alignment.Center
                        ) {
                            M3Text(
                                if (selected) "✓ ${preset.name.take(4)}" else preset.name.take(5),
                                if (selected) colors.primary else colors.onSurfaceVariant,
                                12,
                                if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val stackActions = maxWidth < 380.dp
                val canManageSelected = selectedCustomName.isNotBlank()
                if (stackActions) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton("新建", colors, onAdd)
                        if (canManageSelected) {
                            TextButton("重命名", colors, onRename)
                            TextButton("覆盖", colors, onOverwrite)
                            TextButton("删除", colors, onDelete)
                        }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.weight(1f)) { TextButton("新建", colors, onAdd) }
                        if (canManageSelected) {
                            Box(Modifier.weight(1f)) { TextButton("重命名", colors, onRename) }
                            Box(Modifier.weight(1f)) { TextButton("覆盖", colors, onOverwrite) }
                            Box(Modifier.weight(1f)) { TextButton("删除", colors, onDelete) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HapticCurvePreview(
    title: String,
    curve: String,
    colors: M3Palette
) {
    val points = remember(curve) { FeedbackCurvePolicy.points(curve) }
    val total = points.lastOrNull()?.first?.coerceAtLeast(1) ?: 1
    val peak = points.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val peakTime = points.maxByOrNull { it.second }?.first ?: 0
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    val miuix = token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val previewShape = SettingsSceneShapeTokens.card(LocalSettingsUiEngine.current, soft = true)
    val previewSurface = if (miuix) colors.surfaceContainer.copy(alpha = 0.62f) else colors.surfaceVariant.copy(alpha = 0.24f)
    val gridAlpha = if (miuix) 0.055f else 0.085f
    ToolboxItemSurface(colors = colors, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    M3Text(title, colors.onSurface, 15, FontWeight.SemiBold, maxLines = 1)
                    Spacer(Modifier.height(2.dp))
                    M3Text("自定义振动曲线预览", colors.onSurfaceVariant, 11, FontWeight.Medium, maxLines = 1)
                }
                HapticCurveMetricChip("${total}ms", colors)
                Spacer(Modifier.width(6.dp))
                HapticCurveMetricChip("${peak}/255", colors)
            }
            Spacer(Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (miuix) 124.dp else 136.dp)
                    .clip(previewShape)
                    .background(previewSurface)
                    .border(1.dp, colors.outline.copy(alpha = if (miuix) 0.16f else 0.10f), previewShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                val graphWidth = size.width.coerceAtLeast(1f)
                val graphHeight = size.height.coerceAtLeast(1f)
                val mapped = points.map { point ->
                    val x = point.first.toFloat() / total * graphWidth
                    val y = graphHeight - (point.second.toFloat() / 255f * graphHeight)
                    Offset(x.coerceIn(0f, graphWidth), y.coerceIn(0f, graphHeight))
                }
                for (i in 0..4) {
                    val x = graphWidth * i / 4f
                    drawLine(colors.outline.copy(alpha = gridAlpha), Offset(x, 0f), Offset(x, graphHeight), strokeWidth = if (miuix) 0.8.dp.toPx() else 1.dp.toPx())
                }
                for (i in 0..4) {
                    val y = graphHeight * i / 4f
                    drawLine(colors.outline.copy(alpha = gridAlpha), Offset(0f, y), Offset(graphWidth, y), strokeWidth = if (miuix) 0.8.dp.toPx() else 1.dp.toPx())
                }
                val fillPath = Path().apply {
                    moveTo(0f, graphHeight)
                    mapped.forEachIndexed { index, point ->
                        if (index == 0) lineTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                    lineTo(graphWidth, graphHeight)
                    close()
                }
                drawPath(
                    fillPath,
                    Brush.verticalGradient(
                        0f to colors.primary.copy(alpha = 0.28f),
                        1f to colors.primary.copy(alpha = 0.03f)
                    )
                )
                val linePath = Path().apply {
                    mapped.forEachIndexed { index, point ->
                        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                }
                drawPath(linePath, color = colors.primary.copy(alpha = if (miuix) 0.88f else 0.94f), style = Stroke(width = if (miuix) 2.6.dp.toPx() else 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                mapped.getOrNull(points.indexOfFirst { it.first == peakTime })?.let { peakPoint ->
                    drawLine(colors.primary.copy(alpha = 0.20f), Offset(peakPoint.x, peakPoint.y), Offset(peakPoint.x, graphHeight), strokeWidth = 1.5.dp.toPx())
                }
                mapped.forEach { point ->
                    drawCircle(colors.surface, radius = 6.dp.toPx(), center = point)
                    drawCircle(colors.primary, radius = 4.2.dp.toPx(), center = point)
                    drawCircle(colors.surface.copy(alpha = 0.82f), radius = 1.8.dp.toPx(), center = point)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                M3Text("起始 0ms", colors.onSurfaceVariant, 11, FontWeight.Medium)
                M3Text("峰值 ${peakTime}ms", colors.primary, 11, FontWeight.SemiBold)
                M3Text("收束 ${total}ms", colors.onSurfaceVariant, 11, FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun HapticCurveMetricChip(label: String, colors: M3Palette) {
    Surface(
        shape = SettingsSceneShapeTokens.Capsule,
        color = colors.primary.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.14f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        M3Text(label, colors.primary, 11, FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun ExpandableSettingsGroup(
    title: String,
    summary: String,
    expanded: Boolean,
    colors: M3Palette,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentEnabled: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    Column(
        modifier = modifier.then(Modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = token.sectionSpringDampingRatio,
                stiffness = token.sectionSpringStiffness
            )
        ))
    ) {
        ToolboxItemSurface(colors = colors, soft = !expanded) {
            ListItem(
                modifier = Modifier.fillMaxWidth(),
                headlineContent = {
                    Column(
                        modifier = Modifier
                            .settingsNoRippleClickable(role = Role.Button, onClick = onToggle)
                            .padding(vertical = 2.dp)
                    ) {
                        M3Text(
                            title,
                            colors.onSurface,
                            if (token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX) 15 else 16,
                            FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2)
                    }
                },
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        trailingContent?.invoke()
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onToggle
                                )
                                .semantics {
                                    contentDescription = if (expanded) "收起$title" else "展开$title"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_expand_line),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
                                modifier = Modifier
                                    .size(36.dp)
                                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f }
                            )
                        }
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(expandFrom = Alignment.Top) +
                fadeIn(tween(token.pageEnterDurationMs, easing = EaseOut)) +
                scaleIn(tween(token.pageEnterDurationMs, easing = EaseOut), initialScale = token.sectionInitialScale),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(tween(90))
        ) {
            CompositionLocalProvider(
                LocalSettingsSurfaceDepth provides LocalSettingsSurfaceDepth.current + 1
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .alpha(if (contentEnabled) 1f else 0.46f),
                        content = content
                    )
                    if (!contentEnabled) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .settingsNoRippleClickable(onClick = {})
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedSettingsGroup(
    locked: Boolean,
    colors: M3Palette,
    onLockedClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content
        )
        if (locked) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 12.dp)
                    .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                    .background(colors.background.copy(alpha = 0.82f))
                    .settingsNoRippleClickable(onClick = onLockedClick),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = SettingsSceneShapeTokens.Capsule,
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    tonalElevation = 2.dp,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.18f))
                ) {
                    M3Text(
                        text = "未激活 · 点击激活后修改",
                        color = colors.onPrimaryContainer,
                        sizeSp = 13,
                        weight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberSettingsCardHazeStyle(
    colors: M3Palette,
    token: SettingsThemeRendererPolicy.Tokens
): HazeStyle {
    val miuix = token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val cardBlurPercent = LocalSettingsCardBlurPercent.current
    val renderQuality = LocalSettingsRenderQuality.current
    return remember(colors, cardBlurPercent, renderQuality, token) {
        val strength = SettingsBlurPreferencePolicy.sanitizePercent(cardBlurPercent) / 50f
        val qualityScale = settingsRenderQualityScale(renderQuality)
        HazeStyle(
            backgroundColor = if (miuix) Color.Transparent else colors.surface,
            tint = HazeTint(colors.surface.copy(alpha = settingsCardGlassTintAlpha(token, strength))),
            blurRadius = SettingsBlurPreferencePolicy.materialBlurDp(
                token.glassBlurDp,
                cardBlurPercent,
                renderQuality
            ).dp,
            noiseFactor = ((if (miuix) 0.022f else 0.045f) * qualityScale *
                if (cardBlurPercent <= 0) 0f else 1f).coerceIn(0.0f, 0.08f),
            fallbackTint = HazeTint(colors.surface.copy(alpha = settingsCardGlassFallbackAlpha(token, strength)))
        )
    }
}

private fun settingsCardGlassTintAlpha(
    token: SettingsThemeRendererPolicy.Tokens,
    strength: Float
): Float {
    val miuix = token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val minimum = if (miuix) 0.58f else 0.52f
    val maximum = if (miuix) 1.58f else 1.48f
    return (token.glassTintAlpha * (minimum + (maximum - minimum) * (strength / 2f)))
        .coerceIn(0f, 1f)
}

private fun settingsCardGlassFallbackAlpha(
    token: SettingsThemeRendererPolicy.Tokens,
    strength: Float
): Float {
    val miuix = token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val minimum = if (miuix) 0.74f else 0.88f
    val maximum = if (miuix) 1.36f else 1.08f
    return (token.glassFallbackAlpha * (minimum + (maximum - minimum) * (strength / 2f)))
        .coerceIn(0f, 1f)
}

@Composable
private fun ToolboxItemSurface(
    colors: M3Palette,
    modifier: Modifier = Modifier,
    soft: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    val miuix = token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val backgroundEnabled = LocalSettingsBackgroundEnabled.current
    val effectiveSoft = soft || LocalSettingsSurfaceDepth.current > 0
    val renderer = if (effectiveSoft) LocalSettingsSurfacePlan.current.secondaryRenderer else LocalSettingsSurfacePlan.current.primaryRenderer
    val materialTokens = SettingsSurfaceMaterialPolicy.tokens(
        if (effectiveSoft) SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay else SettingsSurfaceMaterialPolicy.Variant.PrimarySurface,
        LocalSettingsUiEngine.current,
        renderer,
        materialBlurPercent = LocalSettingsCardBlurPercent.current,
        renderQuality = LocalSettingsRenderQuality.current
    )
    val hazeState = LocalSettingsHazeState.current
    val glassPrimary = materialTokens.allowBlur
    val hazeActive = glassPrimary && backgroundEnabled && hazeState != null
    val solidOpacity = settingsCardOpacityFactor()
    val hazeStyle = rememberSettingsCardHazeStyle(colors, token)
    val cardShape = SettingsSceneShapeTokens.card(LocalSettingsUiEngine.current, effectiveSoft)
    val scene = if (effectiveSoft) {
        SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay
    } else {
        SettingsSurfaceMaterialPolicy.Scene.PrimaryCard
    }
    val sharedBackdropMaterial = glassPrimary && LocalSettingsBackdrop.current != null
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .padding(
                horizontal = token.horizontalPaddingDp.dp,
                vertical = token.verticalPaddingDp.dp
            )
            .clip(cardShape)
            .then(
                if (sharedBackdropMaterial) {
                    Modifier.settingsSceneMaterial(
                        scene = scene,
                        containerColor = colors.surface,
                        shape = cardShape,
                        modifierFallbackAlpha = materialTokens.fallbackSurfaceAlpha
                    )
                } else if (hazeActive) Modifier.hazeEffect(state = hazeState, style = hazeStyle)
                else Modifier
            )
            .then(if (onClick == null) Modifier else Modifier.settingsNoRippleClickable(onClick = onClick)),
        shape = cardShape,
        color = when {
            sharedBackdropMaterial -> Color.Transparent
            hazeActive -> Color.Transparent
            glassPrimary -> colors.surface.copy(alpha = materialTokens.fallbackSurfaceAlpha)
            backgroundEnabled -> colors.surface.copy(alpha = (if (miuix) 0.82f else 0.76f) * solidOpacity)
            effectiveSoft -> colors.surfaceVariant.copy(alpha = solidOpacity)
            miuix -> colors.surface.copy(alpha = solidOpacity)
            else -> colors.surfaceContainer.copy(alpha = solidOpacity)
        },
        tonalElevation = if (effectiveSoft || miuix || backgroundEnabled) 0.dp else 1.dp,
        shadowElevation = if (!effectiveSoft && !backgroundEnabled) token.cardShadowDp.dp else 0.dp,
        border = when {
            sharedBackdropMaterial -> null
            backgroundEnabled && miuix -> BorderStroke(
                1.dp,
                Color.White.copy(alpha = if (effectiveSoft) 0.08f else 0.13f)
            )
            miuix -> BorderStroke(
                0.8.dp,
                colors.onSurface.copy(alpha = if (effectiveSoft) 0.08f else 0.12f)
            )
            else -> BorderStroke(1.dp, colors.outline.copy(alpha = if (effectiveSoft) 0.08f else 0.12f))
        },
        content = content
    )
}

@Composable
private fun DebugField(
    value: String,
    onValueChange: (String) -> Unit,
    colors: M3Palette,
    onSave: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = SettingsSceneShapeTokens.card(LocalSettingsUiEngine.current, emphasized = true),
        color = colors.primaryContainer.copy(alpha = 0.46f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(54.dp),
                verticalArrangement = Arrangement.Center
            ) {
                M3Text("调试", colors.onPrimaryContainer, 15, FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                M3Text("预览", colors.onPrimaryContainer.copy(alpha = 0.72f), 12)
            }
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                placeholder = { M3Text("输入调试内容", colors.onSurfaceVariant, 15) },
                shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary.copy(alpha = 0.52f),
                    unfocusedBorderColor = colors.outline.copy(alpha = 0.18f),
                    focusedContainerColor = colors.surface.copy(alpha = 0.52f),
                    unfocusedContainerColor = colors.surface.copy(alpha = 0.36f),
                    disabledContainerColor = Color.Transparent
                )
            )
            Spacer(Modifier.width(10.dp))
            MaterialButton(
                onClick = onSave,
                modifier = Modifier
                    .height(46.dp)
                    .width(66.dp),
                shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current),
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                M3Text("保存", colors.onPrimary, 14, FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ActionRow(
    context: Context,
    prefs: SharedPreferences,
    keyId: String,
    keyLabel: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    var summary by remember {
        mutableStateOf(ActionConfig.labelForAction(prefs.getString(keyId, ActionConfig.defaultAction(keyId))))
    }
    LaunchedEffect(resetToken) {
        summary = ActionConfig.labelForAction(prefs.getString(keyId, ActionConfig.defaultAction(keyId)))
    }
    var pickerOpen by remember { mutableStateOf(false) }
    PreferenceRow(
        title = keyLabel,
        summary = "下滑动作：$summary",
        colors = colors
    ) {
        pickerOpen = true
    }
    if (pickerOpen) {
        ActionPickerDialog(
            keyLabel = keyLabel,
            currentAction = prefs.getString(keyId, ActionConfig.defaultAction(keyId)),
            colors = colors,
            onDismiss = { pickerOpen = false },
            onSelect = { action ->
                prefs.edit()
                    .putString(keyId, action)
                    .putLong(ActionConfig.KEY_CONFIG_VERSION, System.currentTimeMillis())
                    .commit()
                summary = ActionConfig.labelForAction(action)
                ActionConfig.makePrefsReadable(context)
                onChanged()
                pickerOpen = false
            }
        )
    }
}

@Composable
private fun HapticModeRow(
    title: String,
    value: Int,
    colors: M3Palette,
    onValueChange: (Int) -> Unit
) {
    var dialogOpen by remember { mutableStateOf(false) }
    PreferenceRow(
        title = title,
        summary = "当前：${ActionConfig.hapticModeLabel(value)}",
        colors = colors
    ) {
        dialogOpen = true
    }
    if (dialogOpen) {
        AnchoredHapticModeMenu(
            expanded = dialogOpen,
            items = ActionConfig.HAPTIC_MODES,
            selectedValue = value,
            colors = colors,
            onDismiss = { dialogOpen = false },
            onSelect = {
                onValueChange(it)
                dialogOpen = false
            }
        )
    }
}

@Composable
private fun AnchoredHapticModeMenu(
    expanded: Boolean,
    items: Array<Array<String>>,
    selectedValue: Int,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    AnchoredChoiceMenu(
        expanded = expanded,
        colors = colors,
        onDismiss = onDismiss
    ) {
        items.forEachIndexed { index, item ->
            val intValue = item[0].toIntOrNull() ?: 0
            AnchoredChoiceItem(
                title = item[1],
                colors = colors,
                selected = selectedValue == intValue,
                onClick = { onSelect(intValue) }
            )
            if (index != items.lastIndex) M3Divider(colors)
        }
    }
}

@Composable
private fun HapticSystemStyleRow(
    title: String,
    value: Int,
    colors: M3Palette,
    onValueChange: (Int) -> Unit
) {
    var dialogOpen by remember { mutableStateOf(false) }
    PreferenceRow(
        title = title,
        summary = "当前：${ActionConfig.hapticSystemStyleLabel(value)}",
        colors = colors
    ) {
        dialogOpen = true
    }
    if (dialogOpen) {
        HapticChoiceDialog(
            title = title,
            items = ActionConfig.HAPTIC_SYSTEM_STYLES,
            selectedValue = value,
            colors = colors,
            onDismiss = { dialogOpen = false },
            onSelect = {
                onValueChange(it)
                dialogOpen = false
            }
        )
    }
}

@Composable
private fun HapticChoiceDialog(
    title: String,
    items: Array<Array<String>>,
    selectedValue: Int,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            M3Text(
                text = title,
                color = colors.onSurface,
                sizeSp = 20,
                weight = FontWeight.SemiBold,
                maxLines = 2
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                items.forEachIndexed { index, item ->
                    val intValue = item[0].toIntOrNull() ?: 0
                    val label = item[1]
                    val selected = selectedValue == intValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(intValue) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(intValue) }
                        )
                        Spacer(Modifier.width(12.dp))
                        M3Text(
                            text = label,
                            color = if (selected) colors.primary else colors.onSurface,
                            sizeSp = 16,
                            weight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (index != items.lastIndex) {
                        M3Divider(colors)
                    }
                }
            }
        },
        confirmButton = { TextButton("取消", colors, onDismiss) },
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
}

@Composable
private fun ActionPickerDialog(
    keyLabel: String,
    currentAction: String?,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val normalized = ActionConfig.normalizeAction(currentAction)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            M3Text(
                text = "选择 $keyLabel 的下滑动作",
                color = colors.onSurface,
                sizeSp = 20,
                weight = FontWeight.SemiBold,
                maxLines = 2
            )
        },
        text = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(rememberScrollState())
        ) {
            ActionConfig.ACTIONS.forEachIndexed { index, item ->
                val action = item[0]
                val label = item[1]
                val selected = normalized == action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(action) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelect(action) }
                    )
                    Spacer(Modifier.width(12.dp))
                    M3Text(
                        text = label,
                        color = if (selected) colors.primary else colors.onSurface,
                        sizeSp = 16,
                        weight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (index != ActionConfig.ACTIONS.lastIndex) {
                    M3Divider(colors)
                }
            }
        }
        },
        confirmButton = { TextButton("取消", colors, onDismiss) },
        containerColor = colors.surface,
        shape = settingsSceneShape(SettingsSurfaceMaterialPolicy.Scene.SecondaryOverlay)
    )
}

@Composable
private fun SettingsBackgroundImageCard(
    modifier: Modifier = Modifier,
    backgroundName: String,
    hasBackground: Boolean,
    expanded: Boolean,
    blurAmount: Int,
    brightness: Int,
    scaleMode: Int,
    colors: M3Palette,
    onExpandedChange: (Boolean) -> Unit,
    onChoose: () -> Unit,
    onClear: () -> Unit,
    onBlurChange: (Int) -> Unit,
    onBlurDragEnd: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onBrightnessDragEnd: () -> Unit,
    onScaleModeSelect: (Int) -> Unit
) {
    val motionSpeed = LocalSettingsMotionSpeed.current
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = settingsMotionSpringStiffness(520f, motionSpeed)
        ),
        label = "settings-background-card-chevron"
    )
    ToolboxItemSurface(colors = colors, modifier = modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = settingsMotionSpringStiffness(430f, motionSpeed)
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                    .clickable { onExpandedChange(!expanded) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    M3Text("自定义背景壁纸", colors.onSurface, 16, FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    M3Text(
                        if (hasBackground) "已设置 · ${backgroundName.ifBlank { "背景壁纸" }}" else "未设置",
                        colors.onSurfaceVariant,
                        12,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(12.dp))
                Image(
                    painter = painterResource(R.drawable.ic_expand_line),
                    contentDescription = if (expanded) "收起自定义背景壁纸" else "展开自定义背景壁纸",
                    colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = iconRotation }
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = settingsMotionSpringStiffness(400f, motionSpeed)
                    )
                ) + fadeIn(
                    tween(settingsMotionDuration(180, motionSpeed), easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
                ),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = 0.90f,
                        stiffness = settingsMotionSpringStiffness(500f, motionSpeed)
                    )
                ) + fadeOut(tween(settingsMotionDuration(120, motionSpeed), easing = EaseOut))
            ) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                    M3Divider(colors)
                    Spacer(Modifier.height(12.dp))
                    ResponsiveActionGroup(
                        first = { FilledButton(if (hasBackground) "更换壁纸" else "选择图片/视频", colors, onChoose) },
                        second = if (hasBackground) ({ TextButton("清除", colors, onClear) }) else null
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingsInlineSegmentedControl(
                        title = "显示比例",
                        summary = SETTINGS_BACKGROUND_SCALE_SUMMARIES[
                            sanitizeSettingsBackgroundScaleMode(scaleMode)
                        ],
                        labels = SETTINGS_BACKGROUND_SCALE_LABELS,
                        selectedIndex = sanitizeSettingsBackgroundScaleMode(scaleMode),
                        colors = colors,
                        modifier = Modifier.fillMaxWidth(),
                        onSelect = onScaleModeSelect
                    )
                    Spacer(Modifier.height(12.dp))
                    M3Text("背景模糊程度 · $blurAmount%", colors.onSurface, 14, FontWeight.Medium)
                    UnifiedSliderTrack(
                        value = blurAmount,
                        min = 0,
                        max = 100,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth(),
                        onValueChange = onBlurChange,
                        onInteractionEnd = { onBlurDragEnd() }
                    )
                    Spacer(Modifier.height(8.dp))
                    M3Text("背景明暗程度 · $brightness%", colors.onSurface, 14, FontWeight.Medium)
                    M3Text("50% 为原图", colors.onSurfaceVariant, 11)
                    UnifiedSliderTrack(
                        value = brightness,
                        min = 0,
                        max = 100,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth(),
                        onValueChange = onBrightnessChange,
                        onInteractionEnd = { onBrightnessDragEnd() }
                    )
                }
            }
        }
    }
}

private fun interfaceEffectStrengthSummary(
    effect: Int,
    effectiveRenderer: SettingsSurfaceMaterialPolicy.Renderer,
    cardBlurPercent: Int,
    solidOpacity: Int,
    renderQuality: Int
): String = when (SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effect)) {
    SETTINGS_INTERFACE_EFFECT_FROSTED_GLASS -> "卡片与对话框模糊 $cardBlurPercent%"
    else -> "实色卡片不透明度 $solidOpacity/255"
}

@Composable
private fun SettingsInterfaceEffectCard(
    modifier: Modifier = Modifier,
    effect: Int,
    effectiveRenderer: SettingsSurfaceMaterialPolicy.Renderer,
    uiEngine: Int,
    cardBlurPercent: Int,
    solidOpacity: Int,
    renderQuality: Int,
    motionSpeed: Int,
    colors: M3Palette,
    menuExpanded: Boolean,
    strengthExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onStrengthExpandedChange: (Boolean) -> Unit,
    onEffectSelect: (Int) -> Unit,
    onCardBlurChange: (Int) -> Unit,
    onCardBlurDragEnd: () -> Unit,
    onSolidOpacityChange: (Int) -> Unit,
    onSolidOpacityDragEnd: () -> Unit,
    onRenderQualitySelect: (Int) -> Unit,
    onMotionSpeedSelect: (Int) -> Unit
) {
    val motionSpeed = LocalSettingsMotionSpeed.current
    val safeEffect = SettingsSurfaceMaterialPolicy.sanitizeVisibleEffect(effect)
    ToolboxItemSurface(colors = colors, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = settingsMotionSpringStiffness(440f, motionSpeed)
                    )
                )
        ) {
            Box(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onMenuExpandedChange(true) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                        M3Text("界面效果", colors.onSurface, 16, FontWeight.SemiBold)
                        Spacer(Modifier.height(3.dp))
                        M3Text(bottomBarEffectLabel(safeEffect, uiEngine), colors.onSurfaceVariant, 12, maxLines = 2)
                    }
                    M3Text("更改", colors.primary, 13, FontWeight.SemiBold, maxLines = 1)
                }
                BottomBarEffectDialog(
                    expanded = menuExpanded,
                    selected = safeEffect,
                    uiEngine = uiEngine,
                    colors = colors,
                    onDismiss = { onMenuExpandedChange(false) },
                    onSelect = onEffectSelect
                )
            }
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                M3Divider(colors)
                Spacer(Modifier.height(12.dp))
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val controlsSideBySide = maxWidth >= 520.dp
                    if (controlsSideBySide) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            SettingsInlineSegmentedControl(
                                title = "渲染效果质量",
                                summary = SETTINGS_RENDER_QUALITY_SUMMARIES[renderQuality.coerceIn(0, 2)],
                                labels = listOf("效率", "均衡", "精致"),
                                selectedIndex = renderQuality,
                                colors = colors,
                                modifier = Modifier.weight(1f),
                                onSelect = onRenderQualitySelect
                            )
                            SettingsInlineSegmentedControl(
                                title = "动画速率",
                                summary = SETTINGS_MOTION_SPEED_SUMMARIES[motionSpeed.coerceIn(0, 2)],
                                labels = listOf("快速", "均衡", "优雅"),
                                selectedIndex = motionSpeed,
                                colors = colors,
                                modifier = Modifier.weight(1f),
                                onSelect = onMotionSpeedSelect
                            )
                        }
                    } else {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SettingsInlineSegmentedControl("渲染效果质量", SETTINGS_RENDER_QUALITY_SUMMARIES[renderQuality.coerceIn(0, 2)], listOf("效率", "均衡", "精致"), renderQuality, colors, Modifier.fillMaxWidth(), onRenderQualitySelect)
                            SettingsInlineSegmentedControl("动画速率", SETTINGS_MOTION_SPEED_SUMMARIES[motionSpeed.coerceIn(0, 2)], listOf("快速", "均衡", "优雅"), motionSpeed, colors, Modifier.fillMaxWidth(), onMotionSpeedSelect)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                M3Divider(colors)
                Spacer(Modifier.height(8.dp))
                val iconRotation by animateFloatAsState(
                    targetValue = if (strengthExpanded) 180f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = settingsMotionSpringStiffness(520f, motionSpeed)
                    ),
                    label = "settings-interface-effect-strength-chevron"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                        .clickable { onStrengthExpandedChange(!strengthExpanded) }
                        .semantics {
                            role = Role.Button
                            contentDescription = if (strengthExpanded) "收起效果强度" else "展开效果强度"
                        }
                        .padding(horizontal = 2.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                        M3Text("效果强度", colors.onSurface, 14, FontWeight.SemiBold, maxLines = 1)
                        Spacer(Modifier.height(2.dp))
                        M3Text(interfaceEffectStrengthSummary(safeEffect, effectiveRenderer, cardBlurPercent, solidOpacity, renderQuality), colors.onSurfaceVariant, 12, maxLines = 2)
                    }
                    Image(
                        painter = painterResource(R.drawable.ic_expand_line),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.onSurfaceVariant),
                        modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = iconRotation }
                    )
                }
                AnimatedVisibility(
                    visible = strengthExpanded,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(tween(settingsMotionDuration(160, motionSpeed), easing = EaseOut)),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(tween(settingsMotionDuration(100, motionSpeed), easing = EaseOut))
                ) {
                    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        AnimatedContent(targetState = safeEffect, label = "settings-interface-effect-controls") { mode ->
                            when (mode) {
                                SETTINGS_INTERFACE_EFFECT_FROSTED_GLASS -> Column(Modifier.fillMaxWidth()) {
                                    M3Text("卡片与对话框模糊 · $cardBlurPercent%", colors.onSurface, 14, FontWeight.Medium)
                                    Spacer(Modifier.height(3.dp))
                                    M3Text("只作用于主卡片、展开内容和二级对话框；不改变原始背景图或底栏。", colors.onSurfaceVariant, 12, maxLines = 2)
                                    Spacer(Modifier.height(10.dp))
                                    UnifiedSliderTrack(
                                        value = cardBlurPercent,
                                        min = 0,
                                        max = 100,
                                        colors = colors,
                                        modifier = Modifier.fillMaxWidth(),
                                        onValueChange = onCardBlurChange,
                                        onInteractionEnd = { onCardBlurDragEnd() }
                                    )
                                }
                                else -> Column(Modifier.fillMaxWidth()) {
                                    M3Text("实色卡片不透明度 · $solidOpacity/255", colors.onSurface, 14, FontWeight.Medium)
                                    Spacer(Modifier.height(6.dp))
                                    UnifiedSliderTrack(
                                        value = solidOpacity,
                                        min = 0,
                                        max = 255,
                                        colors = colors,
                                        modifier = Modifier.fillMaxWidth(),
                                        onValueChange = onSolidOpacityChange,
                                        onInteractionEnd = { onSolidOpacityDragEnd() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsInlineSegmentedControl(
    title: String,
    summary: String,
    labels: List<String>,
    selectedIndex: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    Column(modifier) {
        M3Text(title, colors.onSurface, 14, FontWeight.SemiBold)
        Spacer(Modifier.height(2.dp))
        M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 2)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            labels.forEachIndexed { index, label ->
                val selected = selectedIndex == index
                val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true)
                Box(
                    Modifier.weight(1f).heightIn(min = 40.dp).clip(shape)
                        .background(if (selected) colors.primary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.035f))
                        .border(1.dp, if (selected) colors.primary.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f), shape)
                        .clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    M3Text(if (selected) "✓ $label" else label, if (selected) colors.primary else colors.onSurfaceVariant, 12, if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun PreferenceRow(
    title: String,
    summary: String,
    colors: M3Palette,
    onClick: () -> Unit
) = PreferenceRow(
    title = title,
    summary = summary,
    colors = colors,
    trailing = null,
    onClick = onClick
)

@Composable
private fun PreferenceRow(
    title: String,
    summary: String,
    colors: M3Palette,
    onClick: (() -> Unit)? = null,
    trailing: String? = null
) {
    ToolboxItemSurface(colors = colors, onClick = onClick) {
        ListItem(
            headlineContent = { M3Text(title, colors.onSurface, 16, FontWeight.Medium) },
            supportingContent = { M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2) },
            trailingContent = {
                when {
                    trailing != null -> M3Text(trailing, colors.primary, 13, FontWeight.SemiBold, maxLines = 1)
                    onClick != null -> M3Text("›", colors.primary, 24, FontWeight.Normal)
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun PairedPreferenceRow(
    modifier: Modifier = Modifier,
    firstTitle: String,
    firstSummary: String,
    secondTitle: String,
    secondSummary: String,
    colors: M3Palette,
    onFirstClick: () -> Unit,
    onSecondClick: () -> Unit
) {
    ToolboxItemSurface(colors = colors, modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            val stackCards = maxWidth < 360.dp
            if (stackCards) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompactPreferenceTile(firstTitle, firstSummary, colors, Modifier.fillMaxWidth(), onFirstClick)
                    CompactPreferenceTile(secondTitle, secondSummary, colors, Modifier.fillMaxWidth(), onSecondClick)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactPreferenceTile(
                        title = firstTitle,
                        summary = firstSummary,
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = onFirstClick
                    )
                    CompactPreferenceTile(
                        title = secondTitle,
                        summary = secondSummary,
                        colors = colors,
                        modifier = Modifier.weight(1f),
                        onClick = onSecondClick
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPreferenceTile(
    title: String,
    summary: String,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 72.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.035f))
            .border(1.dp, colors.outline.copy(alpha = 0.10f), shape)
            .settingsNoRippleClickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            M3Text(title, colors.onSurface, 14, FontWeight.Medium, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 2)
        }
    }
}

@Composable
private fun PanelBehaviorTaskCard(
    modifier: Modifier = Modifier,
    prefs: SharedPreferences,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    var clipboardAutoReturn by remember(resetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED, defaultBooleanForPref(ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED)))
    }
    var clipboardPinTop by remember(resetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED, defaultBooleanForPref(ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED)))
    }
    var emojiAutoReturn by remember(resetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED, defaultBooleanForPref(ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED)))
    }

    fun save(key: String, value: Boolean, applyLocal: (Boolean) -> Unit) {
        applyLocal(value)
        prefs.edit().putBoolean(key, value).apply()
        onChanged()
    }

    ToolboxItemSurface(colors = colors, modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            TaskSwitchLine(
                title = "剪贴板自动返回",
                summary = "点击一次剪贴板内容后回到主键盘",
                checked = clipboardAutoReturn,
                colors = colors,
                onCheckedChange = { save(ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED, it) { next -> clipboardAutoReturn = next } }
            )
            M3Divider(colors)
            TaskSwitchLine(
                title = "剪贴板粘贴置顶",
                summary = "点击剪贴板内容粘贴后自动置顶",
                checked = clipboardPinTop,
                colors = colors,
                onCheckedChange = { save(ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED, it) { next -> clipboardPinTop = next } }
            )
            M3Divider(colors)
            TaskSwitchLine(
                title = "表情自动返回",
                summary = "点击一次表情后回到主键盘",
                checked = emojiAutoReturn,
                colors = colors,
                onCheckedChange = { save(ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED, it) { next -> emojiAutoReturn = next } }
            )
        }
    }
}

@Composable
private fun WallpaperTaskCard(
    target: WallpaperTarget,
    enabled: Boolean,
    currentName: String,
    colors: M3Palette,
    onCheckedChange: (Boolean) -> Unit,
    onImportLocal: () -> Unit,
    onImportUrl: () -> Unit,
    onClear: () -> Unit
) {
    ToolboxItemSurface(colors = colors) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    M3Text("${target.title}壁纸", colors.onSurface, 16, FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    M3Text(if (enabled) "当前：$currentName" else "用于${target.title}背景", colors.onSurfaceVariant, 13, maxLines = 2)
                }
                Switch(checked = enabled, onCheckedChange = onCheckedChange)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskActionButton(
                    title = "选择本地文件",
                    summary = "导入图片或 GIF",
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = onImportLocal
                )
                TaskActionButton(
                    title = "从 URL 导入",
                    summary = "粘贴图片或 GIF 链接",
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    onClick = onImportUrl
                )
            }
            if (enabled) {
                Spacer(Modifier.height(8.dp))
                TaskActionButton(
                    title = "清除${target.title}壁纸",
                    summary = "恢复颜色或渐变",
                    colors = colors,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onClear
                )
            }
        }
    }
}

@Composable
private fun TaskSwitchLine(
    title: String,
    summary: String,
    checked: Boolean,
    colors: M3Palette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
            .settingsNoRippleClickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
            M3Text(title, colors.onSurface, 14, FontWeight.Medium, maxLines = 2)
            Spacer(Modifier.height(2.dp))
            M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 2)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AppearanceWindowEffectsCard(
    prefs: SharedPreferences,
    backgroundAlphaKey: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    var blurEnabled by remember(resetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED, defaultBooleanForPref(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED)))
    }
    var highlightEnabled by remember(resetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED, defaultBooleanForPref(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED)))
    }
    ToolboxItemSurface(colors = colors) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            TaskSwitchLine("背景模糊", "模糊键盘背景与底栏", blurEnabled, colors) { enabled ->
                if (blurEnabled != enabled) {
                    blurEnabled = enabled
                    prefs.edit().putBoolean(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED, enabled).apply()
                    onChanged()
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactSliderControl(
                    prefs, ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, "模糊半径", "", 0, 100,
                    resetToken, colors, Modifier.weight(1f).alpha(if (blurEnabled) 1f else 0.45f), onChanged
                )
                CompactSliderControl(
                    prefs, backgroundAlphaKey, "背景透明度", "", 0, 255,
                    resetToken, colors, Modifier.weight(1f), onChanged
                )
            }
            M3Divider(colors)
            TaskSwitchLine("边缘高光", "绘制键盘轮廓高光", highlightEnabled, colors) { enabled ->
                if (highlightEnabled != enabled) {
                    highlightEnabled = enabled
                    prefs.edit().putBoolean(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED, enabled).apply()
                    onChanged()
                }
            }
            CompactSliderControl(
                prefs, ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY, "高光强度", "", 0, 200,
                resetToken, colors, Modifier.fillMaxWidth().alpha(if (highlightEnabled) 1f else 0.45f), onChanged
            )
        }
    }
}

@Composable
private fun GradientSettingsCard(
    prefs: SharedPreferences,
    colorCount: Int,
    effect: Int,
    direction: Int,
    resetToken: Int,
    colors: M3Palette,
    onEffectChange: (Int) -> Unit,
    onDirectionChange: (Int) -> Unit,
    onChanged: () -> Unit
) {
    val effects = listOf("线性", "径向", "对称", "角度", "菱形")
    ToolboxItemSurface(colors = colors) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            M3Text("渐变设置", colors.onSurface, 15, FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            SegmentedTabs(effects, effect.coerceIn(0, 4), colors, onEffectChange)
            if (effect == 0 || effect == 2) {
                Spacer(Modifier.height(12.dp))
                M3Text("方向", colors.onSurfaceVariant, 12, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                SegmentedTabs(listOf("↓", "→", "↘", "↗"), direction.coerceIn(0, 3), colors, onDirectionChange)
                Spacer(Modifier.height(8.dp))
                CompactSliderControl(
                    prefs, ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, "渐变角度", "°", 0, 360,
                    resetToken, colors, Modifier.fillMaxWidth(), onChanged
                )
            }
            if (effect == 1 || effect == 3 || effect == 4) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CompactSliderControl(
                        prefs, ActionConfig.KEY_UI_BG_GRADIENT_CENTER_X, "中心 X", "%", 0, 100,
                        resetToken, colors, Modifier.weight(1f), onChanged
                    )
                    CompactSliderControl(
                        prefs, ActionConfig.KEY_UI_BG_GRADIENT_CENTER_Y, "中心 Y", "%", 0, 100,
                        resetToken, colors, Modifier.weight(1f), onChanged
                    )
                }
            }
            val showRadius = effect == 1 || effect == 4
            val showBalance = effect == 2 || effect == 4 || (effect == 1 && colorCount >= 3)
            if (showRadius || showBalance) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (showRadius) {
                        CompactSliderControl(
                            prefs, ActionConfig.KEY_UI_BG_GRADIENT_RADIUS, "渐变半径", "%", 20, 200,
                            resetToken, colors, Modifier.weight(1f), onChanged
                        )
                    }
                    if (showBalance) {
                        CompactSliderControl(
                            prefs, ActionConfig.KEY_UI_BG_GRADIENT_BALANCE, "过渡位置", "%", 5, 95,
                            resetToken, colors, Modifier.weight(1f), onChanged
                        )
                    }
                }
            }
            if (effect == 3) {
                Spacer(Modifier.height(8.dp))
                CompactSliderControl(
                    prefs, ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, "起始角度", "°", 0, 360,
                    resetToken, colors, Modifier.fillMaxWidth(), onChanged
                )
            }
        }
    }
}

@Composable
private fun ResponsiveActionGroup(
    first: @Composable () -> Unit,
    second: (@Composable () -> Unit)? = null
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (second == null) {
            Row(Modifier.fillMaxWidth()) { first() }
        } else if (maxWidth < 360.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                first()
                second()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                first()
                second()
            }
        }
    }
}

@Composable
private fun TaskActionButton(
    title: String,
    summary: String,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 66.dp)
            .clip(shape)
            .background(colors.surfaceVariant.copy(alpha = 0.20f))
            .border(1.dp, colors.outline.copy(alpha = 0.11f), shape)
            .settingsNoRippleClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(verticalArrangement = Arrangement.Center) {
            M3Text(title, colors.onSurface, 14, FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 2)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SegmentedPreferenceRow(
    modifier: Modifier = Modifier,
    title: String,
    summary: String,
    labels: List<String>,
    selectedIndex: Int,
    horizontalScrollable: Boolean = false,
    colors: M3Palette,
    onSelect: (Int) -> Unit
) {
    ToolboxItemSurface(colors = colors, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (horizontalScrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = selectedIndex == index
                    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
                    Box(
                        modifier = Modifier
                            .then(if (horizontalScrollable) Modifier.width(IntrinsicSize.Max) else Modifier.weight(1f))
                            .defaultMinSize(minHeight = if (horizontalScrollable) 48.dp else 42.dp)
                            .clip(shape)
                            .background(
                                if (selected) colors.primary.copy(alpha = 0.14f)
                                else Color.White.copy(alpha = 0.035f)
                            )
                            .border(
                                1.dp,
                                if (selected) colors.primary.copy(alpha = 0.30f)
                                else Color.White.copy(alpha = 0.08f),
                                shape
                            )
                            .clickable { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (horizontalScrollable) {
                            Text(
                                text = if (selected) "✓  $label" else label,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                style = TextStyle(
                                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            )
                        } else {
                            M3Text(
                                text = if (selected) "✓  $label" else label,
                                color = if (selected) colors.primary else colors.onSurfaceVariant,
                                sizeSp = 14,
                                weight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    colors: M3Palette,
    onCheckedChange: (Boolean) -> Unit
) {
    ToolboxItemSurface(colors = colors, onClick = { onCheckedChange(!checked) }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 66.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp), horizontalAlignment = Alignment.Start) {
                M3Text(
                    title,
                    colors.onSurface,
                    16,
                    FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(3.dp))
                M3Text(
                    summary,
                    colors.onSurfaceVariant,
                    13,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2,
                    textAlign = TextAlign.Start
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun SwitchSliderPrefRow(
    prefs: SharedPreferences,
    switchKey: String,
    sliderKey: String,
    title: String,
    summary: String,
    valueLabel: String,
    unit: String,
    min: Int,
    max: Int,
    resetToken: Int,
    colors: M3Palette,
    onSwitchChanged: () -> Unit,
    onSliderChanged: () -> Unit
) {
    var checked by remember(switchKey, resetToken) {
        mutableStateOf(prefs.getBoolean(switchKey, defaultBooleanForPref(switchKey)))
    }
    var value by remember(sliderKey, resetToken) {
        mutableIntStateOf(prefs.getInt(sliderKey, defaultIntForPref(sliderKey)).coerceIn(min, max))
    }
    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    M3Text(title, colors.onSurface, 16, FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2)
                }
                Switch(
                    checked = checked,
                    onCheckedChange = { enabled ->
                        if (prefs.edit().putBoolean(switchKey, enabled).commit()) {
                            checked = enabled
                            onSwitchChanged()
                        }
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    M3Text(valueLabel, colors.onSurface, 14, FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    M3Text("当前 $value$unit", colors.onSurfaceVariant, 12, maxLines = 1)
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(SettingsSceneShapeTokens.Circle)
                        .background(colors.primaryContainer.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    M3Text(value.toString(), colors.onSurfaceVariant, 18, FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(8.dp))
            UnifiedSliderTrack(
                value = value,
                min = min,
                max = max,
                colors = colors,
                onValueChange = {
                    value = it
                },
                onInteractionEnd = { finalValue ->
                    value = finalValue
                    prefs.edit().putInt(sliderKey, finalValue).apply()
                    onSliderChanged()
                }
            )
        }
    }
}

@Composable
private fun TripleStepperRow(
    firstTitle: String,
    firstValue: Int,
    secondTitle: String,
    secondValue: Int,
    thirdTitle: String,
    thirdValue: Int,
    min: Int,
    max: Int,
    unit: String,
    colors: M3Palette,
    onFirstChange: (Int) -> Unit,
    onSecondChange: (Int) -> Unit,
    onThirdChange: (Int) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stackSteppers = maxWidth < 420.dp
        if (stackSteppers) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactStepperCard(firstTitle, firstValue, min, max, colors, Modifier.fillMaxWidth(), unit, onFirstChange)
                CompactStepperCard(secondTitle, secondValue, min, max, colors, Modifier.fillMaxWidth(), unit, onSecondChange)
                CompactStepperCard(thirdTitle, thirdValue, min, max, colors, Modifier.fillMaxWidth(), unit, onThirdChange)
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompactStepperCard(firstTitle, firstValue, min, max, colors, Modifier.weight(1f), unit, onFirstChange)
                CompactStepperCard(secondTitle, secondValue, min, max, colors, Modifier.weight(1f), unit, onSecondChange)
                CompactStepperCard(thirdTitle, thirdValue, min, max, colors, Modifier.weight(1f), unit, onThirdChange)
            }
        }
    }
}

@Composable
private fun PairedStepperRow(
    firstTitle: String,
    firstValue: Int,
    firstMin: Int,
    firstMax: Int,
    secondTitle: String,
    secondValue: Int,
    secondMin: Int,
    secondMax: Int,
    colors: M3Palette,
    onFirstChange: (Int) -> Unit,
    onSecondChange: (Int) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stackSteppers = maxWidth < 360.dp
        if (stackSteppers) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactStepperCard(firstTitle, firstValue, firstMin, firstMax, colors, Modifier.fillMaxWidth(), "dp", onFirstChange)
                CompactStepperCard(secondTitle, secondValue, secondMin, secondMax, colors, Modifier.fillMaxWidth(), "dp", onSecondChange)
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactStepperCard(firstTitle, firstValue, firstMin, firstMax, colors, Modifier.weight(1f), "dp", onFirstChange)
                CompactStepperCard(secondTitle, secondValue, secondMin, secondMax, colors, Modifier.weight(1f), "dp", onSecondChange)
            }
        }
    }
}

@Composable
private fun SwipeLabelUnifiedEditorCard(
    modifier: Modifier = Modifier,
    checked: Boolean,
    selectedLayout: String,
    qwertySize: Int,
    t9Size: Int,
    strokeSize: Int,
    upX: Int,
    upY: Int,
    downX: Int,
    downY: Int,
    darkColorMode: Boolean,
    upColor: String,
    downColor: String,
    colors: M3Palette,
    prefs: SharedPreferences,
    resetToken: Int,
    onExpressionChanged: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onLayoutChange: (String) -> Unit,
    onQwertySizeChange: (Int) -> Unit,
    onT9SizeChange: (Int) -> Unit,
    onStrokeSizeChange: (Int) -> Unit,
    onUpXChange: (Int) -> Unit,
    onUpYChange: (Int) -> Unit,
    onDownXChange: (Int) -> Unit,
    onDownYChange: (Int) -> Unit,
    onDarkColorModeChange: (Boolean) -> Unit,
    onUpColorChange: (String) -> Unit,
    onDownColorChange: (String) -> Unit,
    onReset: () -> Unit
) {
    val layouts = listOf(
        ActionConfig.LABEL_LAYOUT_QWERTY to "26键",
        ActionConfig.LABEL_LAYOUT_T9 to "9键",
        ActionConfig.LABEL_LAYOUT_STROKE to "笔画"
    )
    val activeSize = when (selectedLayout) {
        ActionConfig.LABEL_LAYOUT_T9 -> t9Size
        ActionConfig.LABEL_LAYOUT_STROKE -> strokeSize
        else -> qwertySize
    }
    val onActiveSizeChange: (Int) -> Unit = when (selectedLayout) {
        ActionConfig.LABEL_LAYOUT_T9 -> onT9SizeChange
        ActionConfig.LABEL_LAYOUT_STROKE -> onStrokeSizeChange
        else -> onQwertySizeChange
    }
    val editorAlpha = if (checked) 1f else 0.56f
    Column(modifier.fillMaxWidth()) {
        ToolboxItemSurface(colors = colors) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    M3Text("上下滑文本位置", colors.onSurface, 15, FontWeight.SemiBold)
                    M3Text("方形预览常驻，右侧切换键盘布局", colors.onSurfaceVariant, 12, maxLines = 1)
                }
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().alpha(editorAlpha),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                SwipeLabelSquarePreview(
                    selectedLayout = selectedLayout,
                    labelSize = activeSize,
                    labelsEnabled = checked,
                    upX = upX,
                    upY = upY,
                    downX = downX,
                    downY = downY,
                    upColor = upColor,
                    downColor = downColor,
                    colors = colors,
                    prefs = prefs,
                    resetToken = resetToken,
                    darkColorMode = darkColorMode,
                    modifier = Modifier.weight(1.32f).widthIn(min = 156.dp).aspectRatio(1f)
                )
                Column(
                    modifier = Modifier.weight(0.68f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    M3Text("键盘布局", colors.onSurfaceVariant, 11, FontWeight.SemiBold, maxLines = 1)
                    layouts.forEach { (layout, label) ->
                        val selected = selectedLayout == layout
                        val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(shape)
                                .background(if (selected) colors.primary.copy(alpha = 0.14f) else colors.surfaceVariant.copy(alpha = 0.24f))
                                .border(
                                    1.dp,
                                    if (selected) colors.primary.copy(alpha = 0.34f) else colors.outline.copy(alpha = 0.11f),
                                    shape
                                )
                                .clickable { onLayoutChange(layout) }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            M3Text(label, if (selected) colors.primary else colors.onSurfaceVariant, 13, FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (selected) M3Text("已选", colors.primary, 11, FontWeight.Bold, maxLines = 1)
                        }
                    }
                    SwipeLabelAxisStepper(
                        title = "字号",
                        value = activeSize,
                        min = 1,
                        max = 36,
                        unit = "sp",
                        colors = colors,
                        modifier = Modifier.fillMaxWidth(),
                        onValueChange = onActiveSizeChange
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            M3Text("位置微调", colors.onSurfaceVariant, 11, FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SwipeLabelAxisStepper("上滑 X", upX, -48, 48, "", colors, Modifier.weight(1f), onUpXChange)
                SwipeLabelAxisStepper("上滑 Y", upY, -48, 48, "", colors, Modifier.weight(1f), onUpYChange)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SwipeLabelAxisStepper("下滑 X", downX, -48, 48, "", colors, Modifier.weight(1f), onDownXChange)
                SwipeLabelAxisStepper("下滑 Y", downY, -48, 48, "", colors, Modifier.weight(1f), onDownYChange)
            }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                M3Text("上下滑文本颜色", colors.onSurface, 15, FontWeight.SemiBold)
                M3Text("分别设置上滑与下滑标签的浅色、深色", colors.onSurfaceVariant, 12, maxLines = 2)
            }
            CompactLightDarkToggle(darkColorMode, colors, onDarkColorModeChange)
        }
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 520.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) { StringColorPrefRow("上滑文本颜色", upColor, colors, expressionPrefs = prefs, expressionIntKey = if (darkColorMode) ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK else ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, resetToken = resetToken, onExpressionChanged = onExpressionChanged, onChanged = onUpColorChange) }
                    Box(Modifier.weight(1f)) { StringColorPrefRow("下滑文本颜色", downColor, colors, expressionPrefs = prefs, expressionIntKey = if (darkColorMode) ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK else ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, resetToken = resetToken, onExpressionChanged = onExpressionChanged, onChanged = onDownColorChange) }
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StringColorPrefRow("上滑文本颜色", upColor, colors, expressionPrefs = prefs, expressionIntKey = if (darkColorMode) ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK else ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, resetToken = resetToken, onExpressionChanged = onExpressionChanged, onChanged = onUpColorChange)
                    StringColorPrefRow("下滑文本颜色", downColor, colors, expressionPrefs = prefs, expressionIntKey = if (darkColorMode) ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK else ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, resetToken = resetToken, onExpressionChanged = onExpressionChanged, onChanged = onDownColorChange)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton("重置文本外观", colors, onReset)
        }
    }
}

@Composable
private fun SwipeLabelSquarePreview(
    upX: Int,
    upY: Int,
    downX: Int,
    downY: Int,
    colors: M3Palette,
    prefs: SharedPreferences,
    resetToken: Int,
    darkColorMode: Boolean,
    modifier: Modifier = Modifier,
    selectedLayout: String = ActionConfig.LABEL_LAYOUT_QWERTY,
    labelSize: Int = 10,
    labelsEnabled: Boolean = true,
    upColor: String = ActionConfig.DEFAULT_UP_SWIPE_LABEL_COLOR_LIGHT,
    downColor: String = ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_COLOR_LIGHT
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val token = SettingsThemeRendererPolicy.tokensFor(LocalSettingsUiEngine.current)
    val miuix = token.renderer == SettingsThemeRendererPolicy.Renderer.MiuiX
    val backgroundEnabled = LocalSettingsBackgroundEnabled.current
    val shape = SettingsSceneShapeTokens.card(LocalSettingsUiEngine.current, soft = true)
    val keycapPreviewColors = remember(context.resources, prefs, resetToken, darkColorMode) {
        SwipeLabelKeycapPreviewColorPolicy.resolve(context.resources, prefs, darkColorMode)
    }
    val upLabelKey = if (darkColorMode) ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK else ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT
    val downLabelKey = if (darkColorMode) ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK else ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT
    val upFixedColor = parseColorInt(upColor) ?: colors.primary.toArgb()
    val downFixedColor = parseColorInt(downColor) ?: colors.primary.toArgb()
    val upPreviewColor = Color(remember(context.resources, prefs, resetToken, darkColorMode, upColor) {
        DynamicColorExpression.resolvePreference(context.resources, prefs, upLabelKey, upFixedColor)
    })
    val downPreviewColor = Color(remember(context.resources, prefs, resetToken, darkColorMode, downColor) {
        DynamicColorExpression.resolvePreference(context.resources, prefs, downLabelKey, downFixedColor)
    })
    val labelsLuminance = (upPreviewColor.copy(alpha = 1f).luminance() + downPreviewColor.copy(alpha = 1f).luminance()) / 2f
    val useLightPreview = labelsLuminance < 0.54f
    val previewGrid = if (useLightPreview) Color(0xFFCDD2D8) else Color(0xFF454A52)
    val keyContent = Color(keycapPreviewColors.primaryText)
    val keyContentOutline = Color(keycapPreviewColors.primaryTextOutline)
    // The preview is transparent by design: its keycap samples/inherits the material already
    // owned by SwipeLabelUnifiedEditorCard instead of constructing a nested glass/glow surface.
    val previewMaterialBackground = Color.Transparent
    val previewBorder = colors.outline.copy(alpha = if (backgroundEnabled) 0.12f else 0.14f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(previewMaterialBackground)
            .border(1.dp, previewBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(0.78f),
            shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current),
            // Preview the same single-owner contract as the keyboard: the surrounding host skin
            // supplies the key surface; WeTyper contributes only the optional border/content.
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(keycapPreviewColors.border).copy(alpha = Color(keycapPreviewColors.border).alpha.coerceAtLeast(if (backgroundEnabled) 0.18f else 0.16f))),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Canvas(
                Modifier.fillMaxSize()
            ) {
                val keyLeft = 0f
                val keyTop = 0f
                val keyRight = size.width
                val keyBottom = size.height
                val primaryPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = keyContent.toArgb()
                    textAlign = AndroidPaint.Align.CENTER
                    textSize = 44.sp.toPx()
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                val primaryMetrics = primaryPaint.fontMetrics
                val primaryBaseline = size.height / 2f - (primaryMetrics.ascent + primaryMetrics.descent) / 2f
                primaryPaint.style = AndroidPaint.Style.STROKE
                primaryPaint.strokeWidth = 1.8f * density
                primaryPaint.color = keyContentOutline.toArgb()
                drawContext.canvas.nativeCanvas.drawText("A", size.width / 2f, primaryBaseline, primaryPaint)
                primaryPaint.style = AndroidPaint.Style.FILL
                primaryPaint.color = keyContent.toArgb()
                drawContext.canvas.nativeCanvas.drawText("A", size.width / 2f, primaryBaseline, primaryPaint)
                if (labelsEnabled) {
                    val previewTextScale = 1.42f
                    val actualSize = (labelSize.coerceIn(6, 36) * previewTextScale).roundToInt().coerceIn(10, 48)
                    val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = upPreviewColor.toArgb()
                        textSize = actualSize.sp.toPx()
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    fun drawReadableLabel(text: String, x: Float, baseline: Float, color: Color) {
                        val outline = if (color.copy(alpha = 1f).luminance() < 0.52f) AndroidColor.WHITE else AndroidColor.BLACK
                        labelPaint.style = AndroidPaint.Style.STROKE
                        labelPaint.strokeWidth = 2.2f * density
                        labelPaint.color = outline
                        labelPaint.alpha = 210
                        drawContext.canvas.nativeCanvas.drawText(text, x, baseline, labelPaint)
                        labelPaint.style = AndroidPaint.Style.FILL
                        labelPaint.color = color.toArgb()
                        labelPaint.alpha = 255
                        drawContext.canvas.nativeCanvas.drawText(text, x, baseline, labelPaint)
                    }
                    fun inkBounds(text: String): LabelInkBounds {
                        val bounds = android.graphics.Rect()
                        labelPaint.getTextBounds(text, 0, text.length, bounds)
                        return LabelInkBounds(
                            bounds.left.toFloat(), bounds.top.toFloat(),
                            bounds.right.toFloat(), bounds.bottom.toFloat()
                        )
                    }
                    val upText = "上滑"
                    val downText = "下滑"
                    val upPlacement = placeUpLabelInkInsideKey(
                        keyLeft, keyTop, keyRight, keyBottom, inkBounds(upText),
                        upX * density, upY * density, landscape = false
                    )
                    val downPlacement = placeDownLabelInkInsideKey(
                        keyLeft, keyTop, keyRight, keyBottom, inkBounds(downText),
                        downX * density, downY * density
                    )
                    drawContext.canvas.nativeCanvas.save()
                    drawContext.canvas.nativeCanvas.clipRect(keyLeft, keyTop, keyRight, keyBottom)
                    drawReadableLabel(upText, upPlacement.drawX, upPlacement.baseline, upPreviewColor)
                    drawReadableLabel(downText, downPlacement.drawX, downPlacement.baseline, downPreviewColor)
                    drawContext.canvas.nativeCanvas.restore()
                }
            }
        }
    }
}

@Composable
private fun SwipeLabelAxisStepper(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    unit: String,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit
) {
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(colors.surfaceVariant.copy(alpha = 0.22f))
            .border(1.dp, colors.outline.copy(alpha = 0.10f), shape)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepperIconButton(increment = false, colors = colors, enabled = value > min) { onValueChange((value - 1).coerceAtLeast(min)) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            M3Text(title, colors.onSurfaceVariant, 10, FontWeight.Medium, maxLines = 1)
            val display = if (unit.isNotEmpty()) "$value$unit" else value.toString()
            M3Text(display, colors.primary, 13, FontWeight.SemiBold, maxLines = 1)
        }
        StepperIconButton(increment = true, colors = colors, enabled = value < max) { onValueChange((value + 1).coerceAtMost(max)) }
    }
}

@Composable
private fun FontModeChoiceCard(
    mode: FontMode,
    customFontName: String,
    colors: M3Palette,
    onSelect: (FontMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = when (mode) {
        FontMode.DEFAULT -> "默认"
        FontMode.SYSTEM -> "系统"
        FontMode.CUSTOM -> "自定义"
    }
    Box(Modifier.fillMaxWidth()) {
        ToolboxItemSurface(colors = colors, onClick = { expanded = true }) {
            ListItem(
                headlineContent = { M3Text("字体模式", colors.onSurface, 16, FontWeight.Medium) },
                supportingContent = {
                    M3Text(
                        when (mode) {
                            FontMode.DEFAULT -> "跟随微信输入法 / 模块默认字体"
                            FontMode.SYSTEM -> "使用 Android 系统默认字体"
                            FontMode.CUSTOM -> "当前：$customFontName"
                        },
                        colors.onSurfaceVariant,
                        13,
                        maxLines = 2
                    )
                },
                trailingContent = { M3Text(label, colors.primary, 13, FontWeight.SemiBold) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
        AnchoredChoiceMenu(
            expanded = expanded,
            colors = colors,
            onDismiss = { expanded = false }
        ) {
            listOf(
                FontMode.DEFAULT to ("默认" to "跟随宿主与模块默认"),
                FontMode.SYSTEM to ("系统" to "使用 Android 系统字体"),
                FontMode.CUSTOM to ("自定义" to "导入并使用 ttf/otf 文件")
            ).forEach { (candidate, texts) ->
                AnchoredChoiceItem(
                    title = texts.first,
                    summary = texts.second,
                    colors = colors,
                    selected = mode == candidate,
                    onClick = {
                        expanded = false
                        onSelect(candidate)
                    }
                )
            }
        }
    }
}

@Composable
private fun CompactStepperCard(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    colors: M3Palette,
    modifier: Modifier,
    unit: String,
    onValueChange: (Int) -> Unit
) {
    ToolboxItemSurface(colors = colors, modifier = modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                M3Text(title, colors.onSurface, 13, FontWeight.Medium, maxLines = 1)
                M3Text("$value$unit", colors.primary, 14, FontWeight.SemiBold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                StepperIconButton(increment = false, colors = colors, enabled = value > min) {
                    onValueChange((value - 1).coerceAtLeast(min))
                }
                Spacer(Modifier.width(8.dp))
                StepperIconButton(increment = true, colors = colors, enabled = value < max) {
                    onValueChange((value + 1).coerceAtMost(max))
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    title: String,
    summary: String,
    value: Int,
    min: Int,
    max: Int,
    colors: M3Palette,
    onValueChange: (Int) -> Unit
) {
    if (max - min > 40) {
        SliderRow(
            title = title,
            summary = summary,
            value = value,
            min = min,
            max = max,
            colors = colors,
            onValueChange = onValueChange,
            onDragEnd = {}
        )
        return
    }
    ToolboxItemSurface(colors = colors) {
        ListItem(
            headlineContent = { M3Text(title, colors.onSurface, 16, FontWeight.Medium) },
            supportingContent = { M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepperIconButton(increment = false, colors = colors, enabled = value > min) {
                        onValueChange((value - 1).coerceAtLeast(min))
                    }
                    Spacer(Modifier.width(8.dp))
                    StepperIconButton(increment = true, colors = colors, enabled = value < max) {
                        onValueChange((value + 1).coerceAtMost(max))
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun TextInputRow(
    title: String,
    summary: String,
    value: String,
    colors: M3Palette,
    onValueChange: (String) -> Unit,
    isError: Boolean = false,
    singleLine: Boolean = true
) {
    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                isError = isError,
                textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                modifier = Modifier
                    .fillMaxWidth(),
                shape = SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current)
            )
        }
    }
}

@Composable
private fun StepperPrefRow(
    prefs: SharedPreferences,
    key: String,
    title: String,
    unit: String,
    min: Int,
    max: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    var value by remember { mutableIntStateOf(prefs.getInt(key, defaultIntForPref(key))) }
    StepperRow(
        title = title,
        summary = "当前 $value$unit",
        value = value,
        min = min,
        max = max,
        colors = colors,
        onValueChange = {
            prefs.edit().putInt(key, it).apply()
            value = it
            onChanged()
        }
    )
}

@Composable
private fun SingleSliderPrefRow(
    prefs: SharedPreferences,
    key: String,
    title: String,
    unit: String,
    min: Int,
    max: Int,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    ToolboxItemSurface(colors = colors, modifier = Modifier.fillMaxWidth()) {
        CompactSliderControl(
            prefs = prefs,
            key = key,
            title = title,
            unit = unit,
            min = min,
            max = max,
            resetToken = resetToken,
            colors = colors,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            onChanged = onChanged
        )
    }
}

@Composable
private fun PairedSliderPrefRow(
    prefs: SharedPreferences,
    firstKey: String,
    firstTitle: String,
    firstUnit: String,
    firstMin: Int,
    firstMax: Int,
    secondKey: String,
    secondTitle: String,
    secondUnit: String,
    secondMin: Int,
    secondMax: Int,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    // Use the exact same outer surface tokens, padding, corner hierarchy and background behavior
    // as peer setting cards; only the two compact controls remain paired inside it.
    ToolboxItemSurface(colors = colors, modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp)) {
            val stack = maxWidth < 340.dp
            if (stack) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CompactSliderControl(prefs, firstKey, firstTitle, firstUnit, firstMin, firstMax, resetToken, colors, Modifier.fillMaxWidth(), onChanged)
                    CompactSliderControl(prefs, secondKey, secondTitle, secondUnit, secondMin, secondMax, resetToken, colors, Modifier.fillMaxWidth(), onChanged)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CompactSliderControl(prefs, firstKey, firstTitle, firstUnit, firstMin, firstMax, resetToken, colors, Modifier.weight(1f), onChanged)
                    CompactSliderControl(prefs, secondKey, secondTitle, secondUnit, secondMin, secondMax, resetToken, colors, Modifier.weight(1f), onChanged)
                }
            }
        }
    }
}

@Composable
private fun ColorSystemPreferenceCard(
    modifier: Modifier = Modifier,
    uiEngine: Int,
    themeMode: Int,
    colorSpec: Int,
    paletteStyle: Int,
    colors: M3Palette,
    onUiEngineSelect: (Int) -> Unit,
    onThemeModeSelect: (Int) -> Unit,
    onColorSpecSelect: (Int) -> Unit,
    onPaletteClick: () -> Unit
) {
    val paletteLabel = listOf(
        "Tonal Spot", "Neutral", "Vibrant", "Expressive", "Rainbow",
        "Fruit Salad", "Monochrome", "Fidelity", "Content"
    )[paletteStyle.coerceIn(0, 8)]
    val themeModeLabel = when (themeMode) {
        SETTINGS_THEME_MODE_LIGHT -> "浅色"
        SETTINGS_THEME_MODE_DARK -> "深色"
        else -> "跟随系统"
    }
    val themeModeTab = when (themeMode) {
        SETTINGS_THEME_MODE_LIGHT -> 0
        SETTINGS_THEME_MODE_DARK -> 1
        else -> 2
    }
    ToolboxItemSurface(colors = colors, modifier = modifier) {
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                M3Text("主题与色彩系统", colors.onSurface, 16, FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                M3Text(
                    "${settingsUiEngineLabel(uiEngine)} · $themeModeLabel · ${if (colorSpec == 0) "Material 3 (2021)" else "Expressive (2025)"} · $paletteLabel",
                    colors.onSurfaceVariant,
                    13,
                    maxLines = 3
                )
                Spacer(Modifier.height(12.dp))
                M3Text("UI 引擎", colors.onSurfaceVariant, 12, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                InlineSegmentedTabs(
                    labels = listOf("Material 3", "MIUI X"),
                    selectedIndex = uiEngine.coerceIn(0, 1),
                    colors = colors,
                    onSelect = onUiEngineSelect
                )
                Spacer(Modifier.height(12.dp))
                M3Text("主题模式", colors.onSurfaceVariant, 12, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                InlineSegmentedTabs(
                    labels = listOf("浅色", "深色", "跟随系统"),
                    selectedIndex = themeModeTab,
                    colors = colors,
                    onSelect = onThemeModeSelect
                )
                Spacer(Modifier.height(12.dp))
                M3Text("色彩规格", colors.onSurfaceVariant, 12, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                InlineSegmentedTabs(
                    labels = listOf("Material 3 (2021)", "Expressive (2025)"),
                    selectedIndex = colorSpec.coerceIn(0, 1),
                    colors = colors,
                    onSelect = onColorSpecSelect
                )
            }
            M3Divider(colors)
            ListItem(
                headlineContent = { M3Text("调色板样式", colors.onSurface, 15, FontWeight.Medium) },
                supportingContent = { M3Text(paletteLabel, colors.onSurfaceVariant, 13) },
                trailingContent = { M3Text("›", colors.primary, 24) },
                modifier = Modifier.settingsNoRippleClickable(onClick = onPaletteClick),
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
    }
}

@Composable
private fun CompactSliderControl(
    prefs: SharedPreferences,
    key: String,
    title: String,
    unit: String,
    min: Int,
    max: Int,
    resetToken: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onChanged: () -> Unit
) {
    var value by remember(key, resetToken) {
        mutableIntStateOf(prefs.getInt(key, defaultIntForPref(key)).coerceIn(min, max))
    }
    Column(modifier = modifier.defaultMinSize(minHeight = 104.dp).padding(horizontal = 4.dp, vertical = 4.dp)) {
        M3Text(title, colors.onSurface, 14, FontWeight.Medium, maxLines = 2)
        Spacer(Modifier.height(3.dp))
        M3Text("当前 $value$unit", colors.onSurfaceVariant, 12, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        UnifiedSliderTrack(
            value = value,
            min = min,
            max = max,
            colors = colors,
            onValueChange = {
                value = it
            },
            onInteractionEnd = { finalValue ->
                value = finalValue
                prefs.edit().putInt(key, finalValue).apply()
                onChanged()
            }
        )
    }
}

@Composable
private fun SliderPrefRow(
    prefs: SharedPreferences,
    key: String,
    title: String,
    unit: String,
    min: Int,
    max: Int,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    var value by remember(key, resetToken) {
        mutableIntStateOf(prefs.getInt(key, defaultIntForPref(key)).coerceIn(min, max))
    }
    SliderRow(
        title = title,
        summary = "当前 $value$unit",
        value = value,
        min = min,
        max = max,
        colors = colors,
        onValueChange = {
            value = it
        },
        onDragEnd = { finalValue ->
            value = finalValue
            prefs.edit().putInt(key, finalValue).apply()
            onChanged()
        }
    )
}

@Composable
private fun SliderRow(
    title: String,
    summary: String,
    value: Int,
    min: Int,
    max: Int,
    colors: M3Palette,
    onValueChange: (Int) -> Unit,
    onDragEnd: (Int) -> Unit = {}
) {
    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    M3Text(title, colors.onSurface, 16, FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2)
                }
                var showInputDialog by remember { mutableStateOf(false) }
                var inputText by remember { mutableStateOf("") }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(SettingsSceneShapeTokens.Circle)
                        .background(colors.primaryContainer.copy(alpha = 0.78f))
                        .clickable {
                            inputText = value.toString()
                            showInputDialog = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    M3Text(value.toString(), colors.onSurfaceVariant, 22, FontWeight.Medium)
                }
                if (showInputDialog) {
                    AlertDialog(
                        onDismissRequest = { showInputDialog = false },
                        title = { M3Text(title, colors.onSurface, 18, FontWeight.Medium) },
                        text = {
                            Column {
                                M3Text("请输入数值 ($min ~ $max)", colors.onSurfaceVariant, 14)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = { raw ->
                                        inputText = raw.filterIndexed { index, c ->
                                            c.isDigit() || (c == '-' && index == 0 && min < 0)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                        },
                        confirmButton = {
                            TextButton("确定", colors) {
                                val parsed = inputText.toIntOrNull()
                                if (parsed != null) {
                                    onValueChange(parsed.coerceIn(min, max))
                                    onDragEnd(parsed.coerceIn(min, max))
                                }
                                showInputDialog = false
                            }
                        },
                        dismissButton = {
                            TextButton("取消", colors) { showInputDialog = false }
                        }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            UnifiedSliderTrack(
                value = value,
                min = min,
                max = max,
                colors = colors,
                onValueChange = onValueChange,
                onInteractionEnd = { onDragEnd(it) }
            )
        }
    }
}

@Composable
private fun UnifiedSliderTrack(
    value: Int,
    min: Int,
    max: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    activeColor: Color = colors.primaryContainer,
    thumbColor: Color = colors.primary,
    onValueChange: (Int) -> Unit,
    onInteractionEnd: (Int) -> Unit
) {
    val range = (max - min).coerceAtLeast(1)
    var visualValue by remember(min, max) { mutableIntStateOf(value.coerceIn(min, max)) }
    var dragging by remember { mutableStateOf(false) }
    var awaitingEchoValue by remember { mutableStateOf<Int?>(null) }
    val fraction = ((visualValue - min).toFloat() / range).coerceIn(0f, 1f)
    var widthPx by remember { mutableIntStateOf(1) }
    val hapticView = LocalView.current
    val density = LocalDensity.current
    val thumbSize = 38.dp
    val thumbSizePx = with(density) { thumbSize.toPx() }
    val thumbHitSlopPx = with(density) { 8.dp.toPx() }
    val currentFraction by rememberUpdatedState(fraction)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnInteractionEnd by rememberUpdatedState(onInteractionEnd)

    // External preference/import updates are accepted while idle. During a gesture they are held
    // back so a stale preference echo cannot snap the thumb away from the finger. The user's final
    // release wins; its parent echo clears the guard, with a bounded fallback reconciliation.
    LaunchedEffect(value, min, max, dragging) {
        val incoming = value.coerceIn(min, max)
        if (dragging) return@LaunchedEffect
        val awaiting = awaitingEchoValue
        when {
            awaiting == null -> visualValue = incoming
            incoming == awaiting -> {
                visualValue = incoming
                awaitingEchoValue = null
            }
            else -> {
                delay(500L)
                if (!dragging && awaitingEchoValue == awaiting) {
                    visualValue = value.coerceIn(min, max)
                    awaitingEchoValue = null
                }
            }
        }
    }
    // Visual state changes immediately on every pointer event. Runtime/material callbacks are
    // conflated to at most one value per display frame; no coroutine/job is launched per event.
    LaunchedEffect(Unit) {
        snapshotFlow { if (dragging) visualValue else null }
            .filter { it != null }
            .collect {
                withFrameNanos { }
                if (dragging) currentOnValueChange(visualValue)
            }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = visualValue.toFloat(),
                    range = min.toFloat()..max.toFloat()
                )
                setProgress { requested ->
                    val next = requested.roundToInt().coerceIn(min, max)
                    visualValue = next
                    currentOnValueChange(next)
                    awaitingEchoValue = next
                    currentOnInteractionEnd(next)
                    true
                }
            }
            .pointerInput(min, max, widthPx, thumbSizePx, thumbHitSlopPx) {
                val travel = (widthPx - thumbSizePx).coerceAtLeast(1f)
                fun valueForThumbLeft(left: Float): Int =
                    (min + (left.coerceIn(0f, travel) / travel * range).roundToInt()).coerceIn(min, max)

                fun thumbLeft(): Float = travel * currentFraction

                fun isInThumb(x: Float, y: Float): Boolean {
                    val left = thumbLeft()
                    val right = left + thumbSizePx
                    val top = (size.height - thumbSizePx) / 2f
                    val bottom = top + thumbSizePx
                    return x >= left - thumbHitSlopPx &&
                        x <= right + thumbHitSlopPx &&
                        y >= top - thumbHitSlopPx &&
                        y <= bottom + thumbHitSlopPx
                }

                awaitEachGesture {
                    var changed = false
                    var lastValue = Int.MIN_VALUE
                    var lastHapticMs = 0L
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startedOnThumb = isInThumb(down.position.x, down.position.y)
                    // First-touch ownership is strict: the expanded hit target belongs to the
                    // thumb, while the visible track is inert and remains available to scrolling.
                    if (!startedOnThumb) return@awaitEachGesture
                    val grabOffset = down.position.x - thumbLeft()
                    dragging = true
                    awaitingEchoValue = null
                    down.consume()

                    fun emitValue(pointerX: Float) {
                        val newValue = valueForThumbLeft(pointerX - grabOffset)
                        if (newValue == lastValue) return
                        visualValue = newValue
                        changed = true
                        lastValue = newValue
                        val now = SystemClock.uptimeMillis()
                        if (now - lastHapticMs >= 48L) {
                            performSliderTick(hapticView)
                            lastHapticMs = now
                        }
                    }

                    // A captured thumb follows the pointer continuously from the exact grab offset.
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: break
                        if (!change.pressed) break
                        emitValue(change.position.x)
                        change.consume()
                    }
                    if (changed) {
                        val finalValue = visualValue.coerceIn(min, max)
                        currentOnValueChange(finalValue)
                        awaitingEchoValue = finalValue
                        currentOnInteractionEnd(finalValue)
                    }
                    dragging = false
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val trackHeight = 14.dp
        val tickCount = 12
        val inactiveTrack = Color.White.copy(alpha = 0.07f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(SettingsSceneShapeTokens.Capsule)
                .background(inactiveTrack)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceAtLeast(0.001f))
                .height(trackHeight)
                .clip(SettingsSceneShapeTokens.Capsule)
                .background(activeColor.copy(alpha = 0.62f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .padding(horizontal = 28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(tickCount) { index ->
                val tickFraction = if (tickCount <= 1) 0f else index.toFloat() / (tickCount - 1)
                val active = tickFraction <= fraction
                Box(
                    modifier = Modifier
                        .size(3.dp)
                        .clip(SettingsSceneShapeTokens.Circle)
                        .background(if (active) colors.primary.copy(alpha = 0.74f) else colors.onSurfaceVariant.copy(alpha = 0.20f))
                )
            }
        }
        Box(
            modifier = Modifier
                .offset(x = (maxWidth - thumbSize) * fraction)
                .size(thumbSize)
                .clip(SettingsSceneShapeTokens.Circle)
                .background(colors.surface.copy(alpha = 0.72f))
                .border(2.dp, thumbColor, SettingsSceneShapeTokens.Circle)
        )
    }
}

private fun performSliderTick(view: View) {
    val flags = HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
    val ok = runCatching {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK, flags)
    }.getOrDefault(false)
    if (!ok) {
        runCatching { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, flags) }
    }
}

@Composable
private fun SwitchPrefRow(
    prefs: SharedPreferences,
    key: String,
    title: String,
    summary: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    var checked by remember(key, resetToken) {
        mutableStateOf(prefs.getBoolean(key, defaultBooleanForPref(key)))
    }
    SwitchRow(title, summary, checked, colors) {
        if (prefs.edit().putBoolean(key, it).commit()) {
            checked = it
            onChanged()
        }
    }
}

@Composable
private fun StringColorPrefRow(
    title: String,
    value: String,
    colors: M3Palette,
    expressionPrefs: SharedPreferences? = null,
    expressionIntKey: String? = null,
    resetToken: Int = 0,
    onExpressionChanged: () -> Unit = {},
    onChanged: (String) -> Unit
) {
    var editing by remember(value) { mutableStateOf(parseColorInt(value)?.let(::formatColor) ?: value) }
    var colorPickerOpen by remember { mutableStateOf(false) }
    val baseAlpha = parseColorInt(value)?.let { AndroidColor.alpha(it) } ?: 255
    val parsed = parseColorInt(editing, baseAlpha) ?: parseColorInt(value) ?: AndroidColor.WHITE
    val alpha = AndroidColor.alpha(parsed).coerceIn(0, 255)

    fun updateColor(color: Int, notify: Boolean = true) {
        val formatted = formatColor(color)
        editing = formatted
        if (notify) onChanged(formatted)
    }

    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    M3Text(title, colors.onSurface, 16, FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    M3Text("颜色代码 + 不透明度：$alpha/255", colors.onSurfaceVariant, 13)
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                        .background(Color(parsed))
                        .border(1.dp, colors.outline.copy(alpha = 0.22f), SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                        .clickable { colorPickerOpen = true }
                )
            }
            if (expressionPrefs != null && expressionIntKey != null) {
                DynamicColorCompactInputForColorKey(
                    prefs = expressionPrefs,
                    intKey = expressionIntKey,
                    resetToken = resetToken,
                    colors = colors,
                    onChanged = onExpressionChanged,
                    summary = "留空用固定色",
                    fixedContent = {
                        OutlinedTextField(
                            value = editing,
                            onValueChange = { input ->
                                editing = input
                                parseColorInt(input, alpha)?.let { onChanged(formatColor(it)) }
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                            modifier = Modifier.fillMaxWidth(),
                            shape = SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current),
                            placeholder = { M3Text("#AARRGGBB", colors.onSurfaceVariant, 14) }
                        )
                        Spacer(Modifier.height(10.dp))
                        UnifiedSliderTrack(
                            value = alpha,
                            min = 0,
                            max = 255,
                            colors = colors,
                            onValueChange = { newAlpha ->
                                updateColor(AppearanceColorInputPolicy.withAlpha(parsed, newAlpha), notify = false)
                            },
                            onInteractionEnd = { onChanged(editing) }
                        )
                    }
                )
            } else {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = editing,
                    onValueChange = { input ->
                        editing = input
                        parseColorInt(input, alpha)?.let { onChanged(formatColor(it)) }
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                    modifier = Modifier.fillMaxWidth(),
                    shape = SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current),
                    placeholder = { M3Text("#AARRGGBB", colors.onSurfaceVariant, 14) }
                )
                Spacer(Modifier.height(10.dp))
                UnifiedSliderTrack(
                    value = alpha,
                    min = 0,
                    max = 255,
                    colors = colors,
                    onValueChange = { newAlpha ->
                        updateColor(AppearanceColorInputPolicy.withAlpha(parsed, newAlpha), notify = false)
                    },
                    onInteractionEnd = { onChanged(editing) }
                )
            }
        }
    }
    if (colorPickerOpen) {
        AdvancedColorPickerDialog(
            title = title,
            initialColor = parsed,
            colors = colors,
            onDismiss = { colorPickerOpen = false },
            onConfirm = {
                updateColor(it)
                colorPickerOpen = false
            }
        )
    }
}

@Composable
private fun KeyShadowColorsPrefRow(
    prefs: SharedPreferences,
    normalKey: String,
    functionKey: String,
    enterKey: String,
    title: String,
    resetToken: Int,
    colors: M3Palette,
    kindLabel: String = "阴影",
    onChanged: () -> Unit
) {
    fun currentColor(key: String): Int = prefs.getInt(key, defaultIntForPref(key))
    var normalColor by remember(normalKey, resetToken) { mutableIntStateOf(currentColor(normalKey)) }
    var functionColor by remember(functionKey, resetToken) { mutableIntStateOf(currentColor(functionKey)) }
    var enterColor by remember(enterKey, resetToken) { mutableIntStateOf(currentColor(enterKey)) }
    var editingKey by remember { mutableStateOf<String?>(null) }

    fun colorFor(key: String): Int = when (key) {
        normalKey -> normalColor
        functionKey -> functionColor
        enterKey -> enterColor
        else -> AndroidColor.TRANSPARENT
    }

    fun labelFor(key: String): String = when (key) {
        normalKey -> "普通键$kindLabel"
        functionKey -> "功能键$kindLabel"
        enterKey -> "发送键$kindLabel"
        else -> title
    }

    fun updateColorState(key: String, color: Int) {
        when (key) {
            normalKey -> normalColor = color
            functionKey -> functionColor = color
            enterKey -> enterColor = color
        }
    }

    fun saveColor(key: String, color: Int, notify: Boolean) {
        updateColorState(key, color)
        if (notify) {
            prefs.edit().putInt(key, color).apply()
            onChanged()
        }
    }

    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text("普通 / 功能 / 发送键独立$kindLabel，支持固定色与动态表达式", colors.onSurfaceVariant, 13, maxLines = 2)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShadowColorChip(
                    label = "普通",
                    color = normalColor,
                    colors = colors,
                    modifier = Modifier.weight(1f)
                ) { editingKey = normalKey }
                ShadowColorChip(
                    label = "功能",
                    color = functionColor,
                    colors = colors,
                    modifier = Modifier.weight(1f)
                ) { editingKey = functionKey }
                ShadowColorChip(
                    label = "发送",
                    color = enterColor,
                    colors = colors,
                    modifier = Modifier.weight(1f)
                ) { editingKey = enterKey }
            }
            val expressionKeys = remember(normalKey, functionKey, enterKey) { listOf(normalKey, functionKey, enterKey) }
            var expressionKeyIndex by remember(normalKey, functionKey, enterKey, resetToken) { mutableIntStateOf(0) }
            val selectedKey = expressionKeys[expressionKeyIndex.coerceIn(0, 2)]
            val selectedColor = colorFor(selectedKey)
            val selectedAlpha = AndroidColor.alpha(selectedColor).coerceIn(0, 255)
            Spacer(Modifier.height(10.dp))
            InlineSegmentedTabs(
                labels = listOf("普通", "功能", "发送"),
                selectedIndex = expressionKeyIndex.coerceIn(0, 2),
                colors = colors,
                onSelect = { index -> expressionKeyIndex = index.coerceIn(0, 2) }
            )
            Spacer(Modifier.height(8.dp))
            M3Text("${labelFor(selectedKey)}不透明度：$selectedAlpha/255", colors.onSurfaceVariant, 12, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            UnifiedSliderTrack(
                value = selectedAlpha,
                min = 0,
                max = 255,
                colors = colors,
                onValueChange = { newAlpha ->
                    val next = AppearanceColorInputPolicy.withAlpha(selectedColor, newAlpha)
                    saveColor(selectedKey, next, notify = false)
                },
                onInteractionEnd = { finalAlpha ->
                    val committed = AppearanceColorInputPolicy.withAlpha(colorFor(selectedKey), finalAlpha)
                    saveColor(selectedKey, committed, notify = true)
                }
            )
            DynamicColorExpressionInputForColorKey(
                prefs,
                selectedKey,
                labelFor(selectedKey),
                resetToken,
                colors,
                onChanged,
                summary = "留空用固定色；可追加 ?alpha=0..255 覆盖透明度"
            )
        }
    }

    editingKey?.let { key ->
        AdvancedColorPickerDialog(
            title = labelFor(key),
            initialColor = colorFor(key),
            colors = colors,
            onDismiss = { editingKey = null },
            onConfirm = { selected ->
                saveColor(key, selected, notify = true)
                editingKey = null
            }
        )
    }
}

@Composable
private fun ShadowColorChip(
    label: String,
    color: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainer.copy(alpha = 0.72f))
            .border(1.dp, colors.outline.copy(alpha = 0.16f), shape)
            .settingsNoRippleClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(30.dp)
                .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                .background(Color(color)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .width(42.dp)
                    .height(20.dp)
                    .offset(y = (-2).dp)
                    .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                    .background(colors.surface)
                    .border(1.dp, colors.outline.copy(alpha = 0.12f), SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
            )
        }
        Spacer(Modifier.height(6.dp))
        M3Text(label, colors.onSurface, 12, FontWeight.Medium)
        M3Text(formatColor(color), colors.onSurfaceVariant, 10, maxLines = 1)
    }
}

@Composable
private fun ColorPrefRow(
    prefs: SharedPreferences,
    key: String,
    title: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    fun currentColor(): Int = prefs.getInt(key, defaultIntForPref(key))
    var colorInt by remember(key, resetToken) { mutableIntStateOf(currentColor()) }
    var value by remember(key, resetToken) { mutableStateOf(formatColor(colorInt)) }
    var colorPickerOpen by remember { mutableStateOf(false) }
    val alpha = AndroidColor.alpha(colorInt).coerceIn(0, 255)

    fun saveColor(newColor: Int, notify: Boolean) {
        colorInt = newColor
        value = formatColor(newColor)
        prefs.edit().putInt(key, newColor).apply()
        if (notify) onChanged()
    }

    fun colorWithAlpha(newAlpha: Int): Int =
        AppearanceColorInputPolicy.withAlpha(colorInt, newAlpha)

    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    M3Text(title, colors.onSurface, 16, FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    M3Text("颜色代码 + 不透明度：$alpha/255", colors.onSurfaceVariant, 13, maxLines = 2)
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                        .background(Color(colorInt))
                        .border(1.dp, colors.outline.copy(alpha = 0.22f), SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                        .clickable { colorPickerOpen = true }
                )
            }
            Spacer(Modifier.height(8.dp))
            DynamicColorCompactInputForColorKey(
                prefs = prefs,
                intKey = key,
                resetToken = resetToken,
                colors = colors,
                onChanged = onChanged,
                summary = "留空用固定色",
                fixedContent = {
                    OutlinedTextField(
                        value = value,
                        onValueChange = {
                            value = it
                            parseColorInt(it, alpha)?.let { parsed -> saveColor(parsed, true) }
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                        modifier = Modifier.fillMaxWidth(),
                        shape = SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current),
                        placeholder = { M3Text(formatColor(defaultIntForPref(key)), colors.onSurfaceVariant, 14) }
                    )
                    Spacer(Modifier.height(10.dp))
                    UnifiedSliderTrack(
                        value = alpha,
                        min = 0,
                        max = 255,
                        colors = colors,
                        onValueChange = { newAlpha ->
                            colorInt = colorWithAlpha(newAlpha)
                            value = formatColor(colorInt)
                        },
                        onInteractionEnd = { finalAlpha ->
                            saveColor(colorWithAlpha(finalAlpha), true)
                        }
                    )
                }
            )
        }
    }
    if (colorPickerOpen) {
        AdvancedColorPickerDialog(
            title = title,
            initialColor = colorInt,
            colors = colors,
            onDismiss = { colorPickerOpen = false },
            onConfirm = {
                saveColor(it, true)
                colorPickerOpen = false
            }
        )
    }
}


private data class ExpandedCandidateSurfacePref(
    val title: String,
    val colorLightKey: String,
    val colorDarkKey: String,
    val alphaLightKey: String,
    val alphaDarkKey: String,
    val cornerKey: String,
    val summary: String
)

private val expandedCandidateSurfacePrefs = listOf(
    ExpandedCandidateSurfacePref(
        "展开根背景",
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK,
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_DARK,
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_CORNER,
        "仅作用 S6AlternativeWordsKeyboard / ImeAlternativeWordsPanel 展开根容器"
    ),
    ExpandedCandidateSurfacePref(
        "左侧选拼音栏背景",
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK,
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK,
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_CORNER,
        "独立于主候选栏拼音间距"
    ),
    ExpandedCandidateSurfacePref(
        "首笔画栏普通态背景",
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK,
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK,
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_CORNER,
        "仅 ImeStrokeFilterView 展开候选首笔画条"
    ),
    ExpandedCandidateSurfacePref(
        "首笔画栏选中态背景",
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK,
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK,
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_CORNER,
        "选中/按下态，不影响九键主键盘首笔画键"
    ),
    ExpandedCandidateSurfacePref(
        "展开界面删除键背景",
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_DARK,
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_ALPHA_LIGHT,
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_ALPHA_DARK,
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_CORNER,
        "仅匹配 ime_key_alternative_delete_bg / _pressed"
    )
)

@Composable
private fun ExpandedCandidateAppearanceSettings(
    prefs: SharedPreferences,
    darkMode: Boolean,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        SectionCaption(
            title = "展开界面",
            summary = "S6 候选词展开 / T9 横屏候选面板专属；浅色/深色分开配置，支持动态颜色表达式。",
            colors = colors
        )
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 620.dp
            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    expandedCandidateSurfacePrefs.forEach { spec ->
                        ExpandedCandidateSurfacePrefCard(prefs, spec, darkMode, resetToken, colors, onChanged)
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        expandedCandidateSurfacePrefs.take(3).forEach { spec ->
                            ExpandedCandidateSurfacePrefCard(prefs, spec, darkMode, resetToken, colors, onChanged)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        expandedCandidateSurfacePrefs.drop(3).forEach { spec ->
                            ExpandedCandidateSurfacePrefCard(prefs, spec, darkMode, resetToken, colors, onChanged)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedCandidateSurfacePrefCard(
    prefs: SharedPreferences,
    spec: ExpandedCandidateSurfacePref,
    darkMode: Boolean,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    val colorKey = if (darkMode) spec.colorDarkKey else spec.colorLightKey
    val alphaKey = if (darkMode) spec.alphaDarkKey else spec.alphaLightKey
    Column(Modifier.fillMaxWidth()) {
        BackgroundColorPrefRow(
            prefs = prefs,
            colorKey = colorKey,
            alphaKey = alphaKey,
            title = if (darkMode) "深色${spec.title}" else "浅色${spec.title}",
            resetToken = resetToken,
            colors = colors
        ) { onChanged() }
        SliderPrefRow(
            prefs = prefs,
            key = spec.cornerKey,
            title = "${spec.title}圆角",
            unit = "dp",
            min = 0,
            max = ActionConfig.MAX_UI_EXPANDED_BG_CORNER,
            resetToken = resetToken,
            colors = colors,
            onChanged = onChanged
        )
    }
}

@Composable
private fun SectionCaption(title: String, summary: String, colors: M3Palette) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        M3Text(title, colors.onSurface, 15, FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 3)
    }
}

@Composable
private fun DynamicColorExpressionPrefRow(
    prefs: SharedPreferences,
    intKey: String,
    title: String,
    summary: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    val expressionKey = DynamicColorExpression.expressionKey(intKey)
    var value by remember(expressionKey, resetToken) { mutableStateOf(prefs.getString(expressionKey, "") ?: "") }
    val valid = value.isBlank() || DynamicColorExpression.isValid(value)
    TextInputRow(
        title = title,
        summary = if (valid) summary else "表达式无效，已保留旧值。",
        value = value,
        colors = colors,
        onValueChange = { input ->
            value = input
            val canonical = DynamicColorExpression.canonicalExpressionForStorage(input)
            val editor = prefs.edit()
            if (input.isBlank()) {
                editor.remove(expressionKey).apply()
                onChanged()
            } else if (canonical != null) {
                value = canonical
                editor.putString(expressionKey, canonical).apply()
                onChanged()
            }
        },
        isError = !valid,
        singleLine = false
    )
}

@Composable
private fun DynamicColorCompactInputForColorKey(
    prefs: SharedPreferences,
    intKey: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit,
    summary: String = "留空用固定色",
    fixedContent: @Composable ColumnScope.() -> Unit = {}
) {
    val expressionKey = DynamicColorExpression.expressionKey(intKey)
    var expression by remember(expressionKey, resetToken) { mutableStateOf(prefs.getString(expressionKey, "") ?: "") }
    var mode by remember(expressionKey, resetToken) { mutableIntStateOf(if (expression.isBlank()) 0 else 1) }
    val valid = expression.isBlank() || DynamicColorExpression.isValid(expression)
    Spacer(Modifier.height(8.dp))
    InlineSegmentedTabs(
        labels = listOf("固定", "动态"),
        selectedIndex = mode,
        colors = colors,
        onSelect = { mode = it.coerceIn(0, 1) }
    )
    Spacer(Modifier.height(8.dp))
    if (mode == 0) {
        Column(Modifier.fillMaxWidth(), content = fixedContent)
    } else {
        OutlinedTextField(
            value = expression,
            onValueChange = { input ->
                expression = input
                val canonical = DynamicColorExpression.canonicalExpressionForStorage(input)
                val editor = prefs.edit()
                if (input.isBlank()) {
                    editor.remove(expressionKey).apply()
                    onChanged()
                } else if (canonical != null) {
                    expression = canonical
                    editor.putString(expressionKey, canonical).apply()
                    onChanged()
                }
            },
            singleLine = false,
            isError = !valid,
            textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp),
            modifier = Modifier.fillMaxWidth(),
            shape = SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current),
            placeholder = { M3Text("#RGB / accent1/500", colors.onSurfaceVariant, 13) },
            supportingText = { M3Text(if (valid) summary else "表达式无效，已保留旧值。", colors.onSurfaceVariant, 12, maxLines = 2) }
        )
    }
}

@Composable
private fun DynamicColorExpressionInputForColorKey(
    prefs: SharedPreferences,
    intKey: String,
    title: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit,
    summary: String = "留空用固定色"
) {
    DynamicColorExpressionPrefRow(
        prefs = prefs,
        intKey = intKey,
        title = "动态表达式",
        summary = summary,
        resetToken = resetToken,
        colors = colors,
        onChanged = onChanged
    )
}

@Composable
private fun BackgroundColorPrefRow(
    prefs: SharedPreferences,
    colorKey: String,
    alphaKey: String,
    title: String,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    fun currentAlpha(): Int = prefs.getInt(alphaKey, defaultIntForPref(alphaKey)).coerceIn(0, 255)
    fun currentColor(): Int = AppearanceColorInputPolicy.withAlpha(
        prefs.getInt(colorKey, defaultIntForPref(colorKey)),
        currentAlpha()
    )
    var colorInt by remember(colorKey, alphaKey, resetToken) { mutableIntStateOf(currentColor()) }
    var value by remember(colorKey, alphaKey, resetToken) { mutableStateOf(formatColor(colorInt)) }
    var alpha by remember(alphaKey, resetToken) { mutableIntStateOf(AndroidColor.alpha(colorInt).coerceIn(0, 255)) }
    var colorPickerOpen by remember { mutableStateOf(false) }

    fun saveColor(newColor: Int, notify: Boolean) {
        colorInt = newColor
        value = formatColor(newColor)
        prefs.edit().putInt(colorKey, newColor).apply()
        if (notify) onChanged()
    }

    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    M3Text(title, colors.onSurface, 16, FontWeight.Medium)
                    Spacer(Modifier.height(3.dp))
                    M3Text("颜色代码 + 键盘背景不透明度：$alpha/255", colors.onSurfaceVariant, 13, maxLines = 2)
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                        .background(Color(withAlpha(colorInt, alpha)))
                        .border(1.dp, colors.outline.copy(alpha = 0.22f), SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                        .clickable { colorPickerOpen = true }
                )
            }
            Spacer(Modifier.height(8.dp))
            DynamicColorCompactInputForColorKey(
                prefs = prefs,
                intKey = colorKey,
                resetToken = resetToken,
                colors = colors,
                onChanged = onChanged,
                summary = "留空用固定色",
                fixedContent = {
                    OutlinedTextField(
                        value = value,
                        onValueChange = {
                            value = it
                            parseColorInt(it, alpha)?.let { parsed ->
                                val parsedAlpha = AndroidColor.alpha(parsed).coerceIn(0, 255)
                                alpha = parsedAlpha
                                prefs.edit().putInt(alphaKey, parsedAlpha).apply()
                                saveColor(parsed, true)
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                        modifier = Modifier.fillMaxWidth(),
                        shape = SettingsSceneShapeTokens.secondaryOverlay(LocalSettingsUiEngine.current),
                        placeholder = { M3Text(formatColor(defaultIntForPref(colorKey)), colors.onSurfaceVariant, 14) }
                    )
                    Spacer(Modifier.height(10.dp))
                    UnifiedSliderTrack(
                        value = alpha,
                        min = 0,
                        max = 255,
                        colors = colors,
                        onValueChange = {
                            alpha = it
                            val nextColor = AppearanceColorInputPolicy.withAlpha(colorInt, it)
                            colorInt = nextColor
                            value = formatColor(nextColor)
                        },
                        onInteractionEnd = { finalAlpha ->
                            alpha = finalAlpha
                            val committed = AppearanceColorInputPolicy.withAlpha(colorInt, finalAlpha)
                            colorInt = committed
                            value = formatColor(committed)
                            prefs.edit()
                                .putInt(alphaKey, finalAlpha)
                                .putInt(colorKey, committed)
                                .apply()
                            onChanged()
                        }
                    )
                }
            )
        }
    }
    if (colorPickerOpen) {
        AdvancedColorPickerDialog(
            title = title,
            initialColor = withAlpha(colorInt, alpha),
            colors = colors,
            onDismiss = { colorPickerOpen = false },
            onConfirm = { selected ->
                alpha = AndroidColor.alpha(selected)
                prefs.edit().putInt(alphaKey, alpha).apply()
                saveColor(selected, true)
                colorPickerOpen = false
            }
        )
    }
}

@Composable
private fun AdvancedColorPickerDialog(
    title: String,
    initialColor: Int,
    colors: M3Palette,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val initialHsv = remember(initialColor) { FloatArray(3).also { AndroidColor.colorToHSV(initialColor, it) } }
    var hue by remember(initialColor) { mutableIntStateOf(initialHsv[0].roundToInt().coerceIn(0, 360)) }
    var saturation by remember(initialColor) { mutableIntStateOf((initialHsv[1] * 100f).roundToInt().coerceIn(0, 100)) }
    var brightness by remember(initialColor) { mutableIntStateOf((initialHsv[2] * 100f).roundToInt().coerceIn(0, 100)) }
    var alpha by remember(initialColor) { mutableIntStateOf(AndroidColor.alpha(initialColor).coerceIn(0, 255)) }
    var red by remember(initialColor) { mutableIntStateOf(AndroidColor.red(initialColor).coerceIn(0, 255)) }
    var green by remember(initialColor) { mutableIntStateOf(AndroidColor.green(initialColor).coerceIn(0, 255)) }
    var blue by remember(initialColor) { mutableIntStateOf(AndroidColor.blue(initialColor).coerceIn(0, 255)) }
    var code by remember(initialColor) { mutableStateOf(formatColor(initialColor)) }

    fun currentColor(): Int = AndroidColor.argb(alpha, red, green, blue)

    fun syncRgbFromHsv() {
        val value = AndroidColor.HSVToColor(
            alpha,
            floatArrayOf(hue.toFloat(), saturation / 100f, brightness / 100f)
        )
        red = AndroidColor.red(value).coerceIn(0, 255)
        green = AndroidColor.green(value).coerceIn(0, 255)
        blue = AndroidColor.blue(value).coerceIn(0, 255)
        code = formatColor(value)
    }

    fun syncHsvFromRgb() {
        val value = currentColor()
        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(value, it) }
        hue = hsv[0].roundToInt().coerceIn(0, 360)
        saturation = (hsv[1] * 100f).roundToInt().coerceIn(0, 100)
        brightness = (hsv[2] * 100f).roundToInt().coerceIn(0, 100)
        code = formatColor(value)
    }

    fun setColor(value: Int) {
        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(value, it) }
        hue = hsv[0].roundToInt().coerceIn(0, 360)
        saturation = (hsv[1] * 100f).roundToInt().coerceIn(0, 100)
        brightness = (hsv[2] * 100f).roundToInt().coerceIn(0, 100)
        alpha = AndroidColor.alpha(value).coerceIn(0, 255)
        red = AndroidColor.red(value).coerceIn(0, 255)
        green = AndroidColor.green(value).coerceIn(0, 255)
        blue = AndroidColor.blue(value).coerceIn(0, 255)
        code = formatColor(value)
    }

    val selected = currentColor()
    val motionSpeed = LocalSettingsMotionSpeed.current
    val swatches = remember(colors) {
        listOf(
            colors.primary, colors.primaryContainer, colors.onPrimaryContainer,
            colors.success, colors.error, Color.White, Color.Black,
            Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00),
            Color(0xFF34C759), Color(0xFF00C7BE), Color(0xFF007AFF),
            Color(0xFF5856D6), Color(0xFFAF52DE), Color(0xFFFF2D55)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { M3Text("$title · 取色", colors.onSurface, 19, FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(58.dp)
                            .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                            .background(Color(selected))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current))
                    )
                    Spacer(Modifier.width(12.dp))
                    OutlinedTextField(
                        value = code,
                        onValueChange = { input ->
                            code = input
                            parseColorInt(input, alpha)?.let(::setColor)
                        },
                        singleLine = true,
                        label = { M3Text("颜色代码", colors.onSurfaceVariant, 12) },
                        placeholder = { M3Text("#AARRGGBB", colors.onSurfaceVariant, 13) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                M3Text("饱和度 × 亮度", colors.onSurface, 14, FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                SaturationValueArea(
                    hue = hue,
                    saturation = saturation,
                    value = brightness,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    onSaturationValueChange = { nextSaturation, nextValue ->
                        saturation = nextSaturation
                        brightness = nextValue
                        syncRgbFromHsv()
                    }
                )
                Spacer(Modifier.height(14.dp))
                M3Text("色相", colors.onSurface, 14, FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                HueSlider(
                    hue = hue,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    onHueChange = {
                        hue = it
                        syncRgbFromHsv()
                    }
                )
                Spacer(Modifier.height(14.dp))
                M3Text("预设色板", colors.onSurface, 14, FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.chunked(8).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { swatch ->
                                val argb = swatch.toArgb()
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true))
                                        .background(swatch)
                                        .border(
                                            if ((argb and 0x00FFFFFF) == (selected and 0x00FFFFFF)) 2.dp else 1.dp,
                                            if ((argb and 0x00FFFFFF) == (selected and 0x00FFFFFF)) colors.primary else Color.White.copy(alpha = 0.16f),
                                            SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true)
                                        )
                                        .clickable { setColor(((alpha shl 24) or (argb and 0x00FFFFFF.toInt()))) }
                                )
                            }
                            repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                ColorChannelEditor("色相", hue, 0, 360, "°", colors) {
                    hue = it
                    syncRgbFromHsv()
                }
                ColorChannelEditor("饱和度", saturation, 0, 100, "%", colors) {
                    saturation = it
                    syncRgbFromHsv()
                }
                ColorChannelEditor("亮度", brightness, 0, 100, "%", colors) {
                    brightness = it
                    syncRgbFromHsv()
                }
                Spacer(Modifier.height(6.dp))
                ColorChannelEditor("R", red, 0, 255, "", colors) {
                    red = it
                    syncHsvFromRgb()
                }
                ColorChannelEditor("G", green, 0, 255, "", colors) {
                    green = it
                    syncHsvFromRgb()
                }
                ColorChannelEditor("B", blue, 0, 255, "", colors) {
                    blue = it
                    syncHsvFromRgb()
                }
                ColorChannelEditor("不透明度", alpha, 0, 255, "", colors) {
                    alpha = it
                    code = formatColor(currentColor())
                }
            }
        },
        dismissButton = { TextButton("取消", colors, onDismiss) },
        confirmButton = { FilledButton("应用", colors) { onConfirm(currentColor()) } }
    )
}

@Composable
private fun HueSlider(
    hue: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onHueChange: (Int) -> Unit
) {
    val currentOnHueChange by rememberUpdatedState(onHueChange)
    fun updateFromPosition(position: Offset, size: IntSize) {
        if (size.width <= 0) return
        currentOnHueChange(((position.x / size.width) * 359f).roundToInt().coerceIn(0, 359))
    }
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true)
    Canvas(
        modifier = modifier
            .clip(shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    updateFromPosition(down.position, size)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        updateFromPosition(change.position, size)
                        change.consume()
                    }
                }
            }
    ) {
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Red,
                    Color.Yellow,
                    Color.Green,
                    Color.Cyan,
                    Color.Blue,
                    Color.Magenta,
                    Color.Red
                )
            )
        )
        drawRoundRect(
            color = colors.outline.copy(alpha = 0.28f),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
        val markerX = size.width * hue.coerceIn(0, 359) / 359f
        drawCircle(Color.Black.copy(alpha = 0.52f), 10.dp.toPx(), Offset(markerX, size.height / 2f))
        drawCircle(Color.White, 7.dp.toPx(), Offset(markerX, size.height / 2f), style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
private fun SaturationValueArea(
    hue: Int,
    saturation: Int,
    value: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onSaturationValueChange: (Int, Int) -> Unit
) {
    val currentOnSaturationValueChange by rememberUpdatedState(onSaturationValueChange)

    fun updateFromPosition(position: Offset, size: IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        val nextSaturation = ((position.x / size.width) * 100f).roundToInt().coerceIn(0, 100)
        val nextValue = (100f - (position.y / size.height) * 100f).roundToInt().coerceIn(0, 100)
        currentOnSaturationValueChange(nextSaturation, nextValue)
    }

    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current)
    Canvas(
        modifier = modifier
            .clip(shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    updateFromPosition(down.position, size)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        updateFromPosition(change.position, size)
                        change.consume()
                    }
                }
            }
    ) {
        val hueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0, 359).toFloat(), 1f, 1f)))
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.White, hueColor))
        )
        drawRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
        )
        drawRect(
            color = colors.outline.copy(alpha = 0.28f),
            style = Stroke(width = 1.dp.toPx())
        )

        val marker = Offset(
            x = size.width * saturation.coerceIn(0, 100) / 100f,
            y = size.height * (100 - value.coerceIn(0, 100)) / 100f
        )
        drawCircle(Color.Black.copy(alpha = 0.55f), 8.dp.toPx(), marker)
        drawCircle(Color.White, 6.dp.toPx(), marker, style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
private fun ColorChannelEditor(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    unit: String,
    colors: M3Palette,
    onValueChange: (Int) -> Unit
) {
    var input by remember(value) { mutableStateOf(value.toString()) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        M3Text(title, colors.onSurface, 13, FontWeight.Medium, modifier = Modifier.width(64.dp))
        UnifiedSliderTrack(
            value = value,
            min = min,
            max = max,
            colors = colors,
            modifier = Modifier.weight(1f),
            activeColor = if (title == "色相") Color(AndroidColor.HSVToColor(floatArrayOf(value.toFloat(), 1f, 1f))) else colors.primary,
            onValueChange = onValueChange,
            onInteractionEnd = { _ -> }
        )
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { raw ->
                input = raw.filter(Char::isDigit).take(3)
                input.toIntOrNull()?.let { onValueChange(it.coerceIn(min, max)) }
            },
            singleLine = true,
            suffix = { if (unit.isNotEmpty()) M3Text(unit, colors.onSurfaceVariant, 11) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(82.dp)
        )
    }
}

private val gradientDirectionLabels = listOf("上下", "左右", "左上→右下", "左下→右上")

private fun angleForGradientDirection(type: Int): Int =
    when (type.coerceIn(0, 3)) {
        1 -> 0
        2 -> 45
        3 -> 315
        else -> 90
    }

private fun modulePackageStamp(context: Context): String {
    return runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        "$versionCode:${info.lastUpdateTime}:${info.applicationInfo?.sourceDir.orEmpty()}"
    }.getOrDefault("unavailable")
}

private fun Context.wetypeReloadTargetPackages(): List<String> {
    val targets = linkedSetOf<String>()
    runCatching {
        ModuleActivationTracker.readStatus(this).sourcePackage
            ?.takeIf { it.isNotBlank() }
            ?.let(targets::add)
    }
    runCatching {
        ActionConfig.statusPrefs(this).getString(ActionConfig.KEY_LAST_ACTIVE_PACKAGE, null)
            ?.takeIf { it.isNotBlank() }
            ?.let(targets::add)
    }
    targets += ActionConfig.TARGET_PACKAGE
    return targets.toList()
}

private fun defaultIntForPref(key: String): Int =
    when (key) {
        ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS -> ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS
        ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY -> ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_INTENSITY
        ActionConfig.KEY_UI_LIGHT_BG_ALPHA -> ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA
        ActionConfig.KEY_UI_DARK_BG_ALPHA -> ActionConfig.DEFAULT_UI_DARK_BG_ALPHA
        ActionConfig.KEY_UI_BG_COLOR_COUNT -> ActionConfig.DEFAULT_UI_BG_COLOR_COUNT
        ActionConfig.KEY_UI_BG_GRADIENT_TYPE -> ActionConfig.DEFAULT_UI_BG_GRADIENT_TYPE
        ActionConfig.KEY_UI_BG_GRADIENT_EFFECT -> ActionConfig.DEFAULT_UI_BG_GRADIENT_EFFECT
        ActionConfig.KEY_UI_BG_GRADIENT_ANGLE -> ActionConfig.DEFAULT_UI_BG_GRADIENT_ANGLE
        ActionConfig.KEY_UI_BG_GRADIENT_CENTER_X -> ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_X
        ActionConfig.KEY_UI_BG_GRADIENT_CENTER_Y -> ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_Y
        ActionConfig.KEY_UI_BG_GRADIENT_RADIUS -> ActionConfig.DEFAULT_UI_BG_GRADIENT_RADIUS
        ActionConfig.KEY_UI_BG_GRADIENT_BALANCE -> ActionConfig.DEFAULT_UI_BG_GRADIENT_BALANCE
        ActionConfig.KEY_UI_LIGHT_BG_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR
        ActionConfig.KEY_UI_DARK_BG_COLOR -> ActionConfig.DEFAULT_UI_DARK_BG_COLOR
        ActionConfig.KEY_UI_LIGHT_BG_COLOR_2 -> ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_2
        ActionConfig.KEY_UI_LIGHT_BG_COLOR_3 -> ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_3
        ActionConfig.KEY_UI_DARK_BG_COLOR_2 -> ActionConfig.DEFAULT_UI_DARK_BG_COLOR_2
        ActionConfig.KEY_UI_DARK_BG_COLOR_3 -> ActionConfig.DEFAULT_UI_DARK_BG_COLOR_3
        ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS -> ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS
        ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA
        ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA_LIGHT
        ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA_DARK
        ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT
        ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_DARK
        ActionConfig.KEY_UI_CANDIDATE_BG_CORNER -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_CORNER
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_COLOR_DARK
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_CORNER -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_CORNER
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN
        ActionConfig.KEY_UI_KEY_CORNER_RADIUS -> ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS
        ActionConfig.KEY_UI_KEY_BG_ALPHA -> ActionConfig.DEFAULT_UI_KEY_BG_ALPHA
        ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN
        ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN -> ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN
        ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING -> ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING
        ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING -> ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_BOTTOM_PADDING
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_LIGHT
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_DARK
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_DARK
        ActionConfig.KEY_UI_EXPANDED_ROOT_BG_CORNER -> ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_CORNER
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK
        ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_CORNER -> ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_CORNER
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK
        ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_CORNER -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_CORNER
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK
        ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_CORNER -> ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_CORNER
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_COLOR_LIGHT
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_COLOR_DARK
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_ALPHA_LIGHT -> ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_ALPHA_LIGHT
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_ALPHA_DARK -> ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_ALPHA_DARK
        ActionConfig.KEY_UI_EXPANDED_DELETE_BG_CORNER -> ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_CORNER
        ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY -> ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY
        ActionConfig.KEY_UI_BRAND_COLOR -> ActionConfig.DEFAULT_UI_BRAND_COLOR
        ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT
        ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK -> ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_COLOR_LIGHT
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK -> ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_COLOR_DARK
        ActionConfig.KEY_UI_LIGHT_KEY_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR
        ActionConfig.KEY_UI_DARK_KEY_COLOR -> ActionConfig.DEFAULT_UI_DARK_KEY_COLOR
        ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR
        ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR -> ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR
        ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR
        ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR -> ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR
        ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR
        ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR -> ActionConfig.DEFAULT_UI_DARK_KEY_PRESSED_COLOR
        ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR
        ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR -> ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_PRESSED_COLOR
        ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR
        ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR -> ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR
        ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR
        ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR -> ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR
        ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR
        ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR -> ActionConfig.DEFAULT_UI_DARK_KEY_SHADOW_COLOR
        ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR
        ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR -> ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR
        ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR
        ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR -> ActionConfig.DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR
        ActionConfig.KEY_UI_POPUP_BG_ALPHA_LIGHT,
        ActionConfig.KEY_UI_POPUP_BG_ALPHA_DARK,
        ActionConfig.KEY_UI_TOOLBAR_ICON_BG_ALPHA_LIGHT,
        ActionConfig.KEY_UI_TOOLBAR_ICON_BG_ALPHA_DARK -> 255
        ActionConfig.KEY_UI_POPUP_BG_COLOR_LIGHT -> 0xFFFFFFFF.toInt()
        ActionConfig.KEY_UI_POPUP_BG_COLOR_DARK -> 0xFF333333.toInt()
        ActionConfig.KEY_UI_TOOLBAR_ICON_BG_COLOR_LIGHT,
        ActionConfig.KEY_UI_TOOLBAR_ICON_BG_COLOR_DARK -> 0x33000000
        else -> when {
            key.startsWith(ActionConfig.KEY_SOUND_SLOT_PREFIX) && key.endsWith("_volume") -> 100
            key.startsWith(ActionConfig.KEY_HAPTIC_SLOT_PREFIX) && key.endsWith("_preset") -> 1
            key.startsWith(ActionConfig.KEY_HAPTIC_SLOT_PREFIX) && key.endsWith("_duration_ms") -> 24
            key.startsWith(ActionConfig.KEY_HAPTIC_SLOT_PREFIX) && key.endsWith("_strength") -> 120
            else -> 0
        }
    }

private fun defaultBooleanForPref(key: String): Boolean =
    when {
        key == ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED -> ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
        key == ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED -> ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED
        key == ActionConfig.KEY_UI_LOGO_ENABLED -> ActionConfig.DEFAULT_UI_LOGO_ENABLED
        key == ActionConfig.KEY_UI_LOGO_HIDE_ENABLED -> ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED
        key == ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED -> ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED
        key == ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED -> ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED
        key == ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED -> ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED
        key == ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED -> ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED
        key == ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED -> ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED
        key == ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED -> ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED
        key == ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED -> ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED
        key == ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED -> ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED
        key == ActionConfig.KEY_SOUND_ENABLED -> ActionConfig.DEFAULT_SOUND_ENABLED
        key == KeyFeedbackSlot.NORMAL.enabledKey() -> true
        key == KeyFeedbackSlot.FUNCTION.enabledKey() -> false
        key == KeyFeedbackSlot.SPACE.enabledKey() -> false
        key == KeyFeedbackSlot.SEND.enabledKey() -> false
        key == KeyFeedbackSlot.DELETE.enabledKey() -> false
        key.startsWith(ActionConfig.KEY_HAPTIC_SLOT_PREFIX) -> when {
            key.endsWith("normal_enabled") -> HapticFeedbackSlot.NORMAL.defaultEnabled
            key.endsWith("space_enabled") -> HapticFeedbackSlot.SPACE.defaultEnabled
            key.endsWith("delete_enabled") -> HapticFeedbackSlot.DELETE.defaultEnabled
            key.endsWith("confirm_enabled") -> HapticFeedbackSlot.CONFIRM.defaultEnabled
            key.endsWith("mode_switch_enabled") -> HapticFeedbackSlot.MODE_SWITCH.defaultEnabled
            key.endsWith("punctuation_enabled") -> HapticFeedbackSlot.PUNCTUATION.defaultEnabled
            key.endsWith("candidate_enabled") -> HapticFeedbackSlot.CANDIDATE.defaultEnabled
            else -> false
        }
        else -> false
    }

private fun readAppearanceEnabled(context: Context, prefs: SharedPreferences): Boolean {
    if (prefs.contains(ActionConfig.KEY_UI_APPEARANCE_ENABLED)) {
        return prefs.getBoolean(
            ActionConfig.KEY_UI_APPEARANCE_ENABLED,
            ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED
        )
    }
    val personalizationPrefs = ActionConfig.personalizationPrefs(context)
    if (personalizationPrefs.getBoolean("appearance_enabled", false)) {
        return true
    }
    val defaultsVersion = prefs.getInt("ui_appearance_defaults_version", 0)
    return ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED ||
        defaultsVersion in 1..8 ||
        prefs.contains(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED) ||
        prefs.contains(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED) ||
        prefs.contains(ActionConfig.KEY_UI_LIGHT_BG_ALPHA) ||
        prefs.contains(ActionConfig.KEY_UI_DARK_BG_ALPHA)
}

private fun parseColorInt(value: String, currentAlpha: Int = 255): Int? =
    AppearanceColorInputPolicy.parse(value, currentAlpha)

private fun formatColor(value: Int): String =
    AppearanceColorInputPolicy.format(value)

private fun applyFactoryDefaults(prefs: SharedPreferences) {
    val preservedLauncher = prefs.getBoolean("show_launcher_icon", true)
    val preservedDebug = prefs.getString("debug_input", "").orEmpty()
    val preservedActivation = prefs.getBoolean(ActionConfig.KEY_MODULE_ACTIVATED, false)
    val editor = prefs.edit().clear()
    ActionConfig.DEFAULT_KEYS.forEach { key -> editor.putString(key[0], ActionConfig.defaultAction(key[0])) }
    // Apply factory-only down defaults (S2_key_z, S3_key_z → selectall).
    // These are only set during factory reset or explicit resetActions();
    // ordinary installs and upgrades are never migrated or refilled.
    ActionConfig.DEFAULT_KEYS.forEach { key ->
        val keyId = key[0]
        if (ActionConfig.hasFactoryDownDefault(keyId)) {
            editor.putString(ActionConfig.keyDownModeKey(keyId), ActionConfig.UP_MODE_ACTION)
            editor.putString(ActionConfig.keyDownValueKey(keyId), ActionConfig.factoryDownAction(keyId))
        }
    }
    ActionConfig.DEFAULT_QWERTY_UP_SYMBOLS.forEach { item ->
        editor.remove(ActionConfig.qwertyUpSymbolKey(item[0]))
        editor.remove(ActionConfig.keyUpModeKey(item[0]))
        editor.remove(ActionConfig.keyUpValueKey(item[0]))
    }
    ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S1_") || it[0].startsWith("S7_") }.forEach { key ->
        editor.remove(ActionConfig.keyUpModeKey(key[0]))
        editor.remove(ActionConfig.keyUpValueKey(key[0]))
    }
    editor
        .putBoolean("show_launcher_icon", preservedLauncher)
        .putString("debug_input", preservedDebug)
        .putBoolean(ActionConfig.KEY_MODULE_ACTIVATED, preservedActivation)
        .putBoolean(ActionConfig.KEY_MODULE_USER_ENABLED, ActionConfig.DEFAULT_MODULE_USER_ENABLED)
        .putBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED)
        .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
        .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
        .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
        .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
        .remove(ActionConfig.KEY_SWIPE_LABEL_OFFSET_X)
        .remove(ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y)
        .let { scopedOffsetEditor ->
            arrayOf(
                ActionConfig.LABEL_LAYOUT_QWERTY,
                ActionConfig.LABEL_LAYOUT_T9,
                ActionConfig.LABEL_LAYOUT_STROKE
            ).forEach { layout ->
                ActionConfig.setSwipeLabelOffset(scopedOffsetEditor, true, true, layout, ActionConfig.DEFAULT_UP_SWIPE_LABEL_OFFSET_X)
                ActionConfig.setSwipeLabelOffset(scopedOffsetEditor, true, false, layout, ActionConfig.DEFAULT_UP_SWIPE_LABEL_OFFSET_Y)
                ActionConfig.setSwipeLabelOffset(scopedOffsetEditor, false, true, layout, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_OFFSET_X)
                ActionConfig.setSwipeLabelOffset(scopedOffsetEditor, false, false, layout, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_OFFSET_Y)
            }
            scopedOffsetEditor
        }
        .putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
        .putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
        .putString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_UP_SWIPE_LABEL_COLOR_LIGHT)
        .putString(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_UP_SWIPE_LABEL_COLOR_DARK)
        .putString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_COLOR_LIGHT)
        .putString(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_DOWN_SWIPE_LABEL_COLOR_DARK)
        .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_QWERTY, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_T9, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP_STROKE, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        .putBoolean(ActionConfig.KEY_HAPTIC_ENABLED, ActionConfig.DEFAULT_HAPTIC_ENABLED)
        .putInt(ActionConfig.KEY_HAPTIC_DOWN_MODE, ActionConfig.DEFAULT_HAPTIC_DOWN_MODE)
        .putInt(ActionConfig.KEY_HAPTIC_UP_MODE, ActionConfig.DEFAULT_HAPTIC_UP_MODE)
        .putInt(ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE)
        .putInt(ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE, ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE)
        .putInt(ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS)
        .putInt(ActionConfig.KEY_HAPTIC_UP_DURATION_MS, ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS)
        .putInt(ActionConfig.KEY_HAPTIC_DOWN_STRENGTH, ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH)
        .putInt(ActionConfig.KEY_HAPTIC_UP_STRENGTH, ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH)
        .putBoolean(ActionConfig.KEY_SOUND_ENABLED, ActionConfig.DEFAULT_SOUND_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED, ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED, ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED, ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_INITIALIZED, true)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_UNLOCK_SUPPORT, ActionConfig.DEFAULT_MIUI_BOTTOM_UNLOCK_SUPPORT)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_PREVENT_REMOVE, ActionConfig.DEFAULT_MIUI_BOTTOM_PREVENT_REMOVE)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_WHITELIST, ActionConfig.DEFAULT_MIUI_BOTTOM_WHITELIST)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_COLOR_ENABLED, ActionConfig.DEFAULT_MIUI_BOTTOM_COLOR_ENABLED)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_AUTO_COLOR, ActionConfig.DEFAULT_MIUI_BOTTOM_AUTO_COLOR)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_DISABLE_XIAOAI, ActionConfig.DEFAULT_MIUI_BOTTOM_DISABLE_XIAOAI)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_LOAD_DEX, ActionConfig.DEFAULT_MIUI_BOTTOM_LOAD_DEX)
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_PHONE_WINDOW, ActionConfig.DEFAULT_MIUI_BOTTOM_PHONE_WINDOW)
        .putInt(ActionConfig.KEY_MIUI_BOTTOM_CUSTOM_COLOR, ActionConfig.DEFAULT_MIUI_BOTTOM_CUSTOM_COLOR)
        .putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED)
        .putInt(KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT, SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT)
        .putInt(KEY_SETTINGS_BACKGROUND_SCALE_MODE, DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE)
        .putLong(ActionConfig.KEY_CONFIG_VERSION, System.currentTimeMillis())
        .commit()
    resetAppearance(prefs)
}

private fun SharedPreferences.Editor.removeDynamicColorExpressions(vararg keys: String): SharedPreferences.Editor = apply {
    keys.forEach { remove(DynamicColorExpression.expressionKey(it)) }
}

private fun popupBackgroundAppearanceKeys(dark: Boolean): List<Pair<String, String>> = if (dark) listOf(
    ActionConfig.KEY_UI_POPUP_BG_COLOR_DARK to ActionConfig.KEY_UI_POPUP_BG_ALPHA_DARK
) else listOf(
    ActionConfig.KEY_UI_POPUP_BG_COLOR_LIGHT to ActionConfig.KEY_UI_POPUP_BG_ALPHA_LIGHT
)

private fun toolbarIconAppearanceKeys(dark: Boolean): List<Pair<String, String>> = if (dark) listOf(
    ActionConfig.KEY_UI_TOOLBAR_ICON_BG_COLOR_DARK to ActionConfig.KEY_UI_TOOLBAR_ICON_BG_ALPHA_DARK
) else listOf(
    ActionConfig.KEY_UI_TOOLBAR_ICON_BG_COLOR_LIGHT to ActionConfig.KEY_UI_TOOLBAR_ICON_BG_ALPHA_LIGHT
)

private fun popupAppearanceKeys(dark: Boolean): List<Pair<String, String>> =
    popupBackgroundAppearanceKeys(dark) + toolbarIconAppearanceKeys(dark)

private fun copyAppearanceKeyPairs(prefs: SharedPreferences, from: List<Pair<String, String>>, to: List<Pair<String, String>>) {
    val editor = prefs.edit()
    from.zip(to).forEach { (source, target) ->
        val sourceColor = prefs.all[source.first]
        when (sourceColor) {
            is Int -> editor.putInt(target.first, sourceColor)
            is String -> editor.putString(target.first, sourceColor)
            else -> editor.remove(target.first)
        }
        val sourceAlpha = prefs.all[source.second]
        when (sourceAlpha) {
            is Int -> editor.putInt(target.second, sourceAlpha)
            is String -> editor.putString(target.second, sourceAlpha)
            else -> editor.remove(target.second)
        }
        val expression = prefs.getString(DynamicColorExpression.expressionKey(source.first), null)
        if (expression.isNullOrBlank()) editor.remove(DynamicColorExpression.expressionKey(target.first))
        else editor.putString(DynamicColorExpression.expressionKey(target.first), expression)
    }
    editor.commit()
}

private fun copyPopupAppearanceMode(
    prefs: SharedPreferences,
    fromDark: Boolean,
    toDark: Boolean,
    includeToolbar: Boolean = true
) {
    val source = if (includeToolbar) popupAppearanceKeys(fromDark) else popupBackgroundAppearanceKeys(fromDark)
    val target = if (includeToolbar) popupAppearanceKeys(toDark) else popupBackgroundAppearanceKeys(toDark)
    copyAppearanceKeyPairs(prefs, source, target)
}

private fun copyToolbarIconAppearanceMode(prefs: SharedPreferences, fromDark: Boolean, toDark: Boolean) {
    copyAppearanceKeyPairs(prefs, toolbarIconAppearanceKeys(fromDark), toolbarIconAppearanceKeys(toDark))
}

private fun clearAppearanceKeyPairs(prefs: SharedPreferences, keys: List<Pair<String, String>>) {
    val editor = prefs.edit()
    keys.forEach { (colorKey, alphaKey) ->
        editor.remove(colorKey).remove(alphaKey).remove(DynamicColorExpression.expressionKey(colorKey))
    }
    editor.commit()
}

private fun clearPopupAppearanceMode(prefs: SharedPreferences, dark: Boolean, includeToolbar: Boolean = true) {
    clearAppearanceKeyPairs(prefs, if (includeToolbar) popupAppearanceKeys(dark) else popupBackgroundAppearanceKeys(dark))
}

private fun clearToolbarIconAppearanceMode(prefs: SharedPreferences, dark: Boolean) {
    clearAppearanceKeyPairs(prefs, toolbarIconAppearanceKeys(dark))
}

private fun resetAppearance(prefs: SharedPreferences) {
    prefs.edit()
        .putInt(KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT, SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT)
        .putInt(KEY_SETTINGS_BACKGROUND_SCALE_MODE, DEFAULT_SETTINGS_BACKGROUND_SCALE_MODE)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_WINDOW_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_BACKGROUND_ENABLED)
        .putBoolean(
            ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED,
            ActionConfig.DEFAULT_UI_APPEARANCE_CANDIDATE_ENABLED
        )
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_POPUP_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_TOOLBAR_ICON_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_BOTTOM_BAR_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_KEY_TOOLBAR_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_COLOR_BORDER_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_LOGO_FONT_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, ActionConfig.DEFAULT_UI_BRAND_COLOR_DIRECT)
        .putBoolean(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED, ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED)
        .putInt(ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS)
        .putBoolean(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED, ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED)
        .putInt(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY, ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_INTENSITY)
        .putInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_BG_COLOR, ActionConfig.DEFAULT_UI_DARK_BG_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
        .putInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
        .putInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, ActionConfig.DEFAULT_UI_BG_COLOR_COUNT)
        .putInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, ActionConfig.DEFAULT_UI_BG_GRADIENT_TYPE)
        .putInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, ActionConfig.DEFAULT_UI_BG_GRADIENT_EFFECT)
        .putInt(ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, ActionConfig.DEFAULT_UI_BG_GRADIENT_ANGLE)
        .putInt(ActionConfig.KEY_UI_BG_GRADIENT_CENTER_X, ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_X)
        .putInt(ActionConfig.KEY_UI_BG_GRADIENT_CENTER_Y, ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_Y)
        .putInt(ActionConfig.KEY_UI_BG_GRADIENT_RADIUS, ActionConfig.DEFAULT_UI_BG_GRADIENT_RADIUS)
        .putInt(ActionConfig.KEY_UI_BG_GRADIENT_BALANCE, ActionConfig.DEFAULT_UI_BG_GRADIENT_BALANCE)
        .putInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_2)
        .putInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_3)
        .putInt(ActionConfig.KEY_UI_DARK_BG_COLOR_2, ActionConfig.DEFAULT_UI_DARK_BG_COLOR_2)
        .putInt(ActionConfig.KEY_UI_DARK_BG_COLOR_3, ActionConfig.DEFAULT_UI_DARK_BG_COLOR_3)
        .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED)
        .putString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_PATH, ActionConfig.DEFAULT_UI_BG_WALLPAPER_PATH)
        .putString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME)
        .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED)
        .putString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_PATH)
        .putString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME)
        .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED)
        .putString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_PATH)
        .putString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME)
        .putInt(ActionConfig.KEY_UI_BG_WALLPAPER_ALPHA, ActionConfig.DEFAULT_UI_BG_WALLPAPER_ALPHA)
        .putInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA_LIGHT)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA_DARK)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_DARK)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_CORNER, ActionConfig.DEFAULT_UI_CANDIDATE_BG_CORNER)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_COLOR_DARK)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_CORNER, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_CORNER)
        .putInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
        .putInt(ActionConfig.KEY_UI_KEY_BG_ALPHA, ActionConfig.DEFAULT_UI_KEY_BG_ALPHA)
        .putInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY)
        .putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, ActionConfig.DEFAULT_UI_LOGO_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED)
        .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH)
        .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
        .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED)
        .putString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH)
        .putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING)
        .remove(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)
        .putInt(ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.DEFAULT_UI_BRAND_COLOR)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_COLOR_LIGHT)
        .putInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_COLOR_DARK)
        .putInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_PRESSED_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_PRESSED_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_SHADOW_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR)
        .also { editor ->
            popupAppearanceKeys(false).plus(popupAppearanceKeys(true)).forEach { (colorKey, alphaKey) ->
                editor.remove(colorKey).remove(alphaKey).remove(DynamicColorExpression.expressionKey(colorKey))
            }
        }
        .removeDynamicColorExpressions(ActionConfig.KEY_UI_LIGHT_BG_COLOR, ActionConfig.KEY_UI_DARK_BG_COLOR, ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, ActionConfig.KEY_UI_DARK_BG_COLOR_2, ActionConfig.KEY_UI_DARK_BG_COLOR_3, ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT, ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK, ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT, ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK, ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR, ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR, ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR, ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR, ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_DARK, ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK, ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK)
        .commit()
}

private fun syncPersonalizationPrefs(
    context: Context,
    prefs: SharedPreferences,
    appearanceEnabled: Boolean
) {
    val windowAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_WINDOW_ENABLED
    )
    val backgroundAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_BACKGROUND_ENABLED
    )
    val candidateAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_CANDIDATE_ENABLED
    )
    val expandedCandidateAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED
    )
    val popupAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_POPUP_ENABLED
    )
    val toolbarIconAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_TOOLBAR_ICON_ENABLED
    )
    val bottomBarAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_BOTTOM_BAR_ENABLED
    )
    val keyToolbarAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_KEY_TOOLBAR_ENABLED
    )
    val colorBorderAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_COLOR_BORDER_ENABLED
    )
    val logoFontAppearanceEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED,
        ActionConfig.DEFAULT_UI_APPEARANCE_LOGO_FONT_ENABLED
    )
    val blurEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED,
        ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
    ) && windowAppearanceEnabled
    val edgeHighlightEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED,
        ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED
    ) && windowAppearanceEnabled
    val lightBgAlpha = if (appearanceEnabled) {
        opacitySliderToAlpha(prefs.getInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA))
    } else {
        255
    }
    val darkBgAlpha = if (appearanceEnabled) {
        opacitySliderToAlpha(prefs.getInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA))
    } else {
        255
    }
    val backgroundColorCount = prefs.getInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, ActionConfig.DEFAULT_UI_BG_COLOR_COUNT).coerceIn(1, 3)
    val backgroundGradientType = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, ActionConfig.DEFAULT_UI_BG_GRADIENT_TYPE).coerceIn(0, 3)
    val backgroundGradientEffect = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, ActionConfig.DEFAULT_UI_BG_GRADIENT_EFFECT).coerceIn(0, 4)
    val backgroundGradientAngle = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, angleForGradientDirection(backgroundGradientType)).coerceIn(0, 360)
    val backgroundGradientCenterX = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_CENTER_X, ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_X).coerceIn(0, 100)
    val backgroundGradientCenterY = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_CENTER_Y, ActionConfig.DEFAULT_UI_BG_GRADIENT_CENTER_Y).coerceIn(0, 100)
    val backgroundGradientRadius = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_RADIUS, ActionConfig.DEFAULT_UI_BG_GRADIENT_RADIUS).coerceIn(20, 200)
    val backgroundGradientBalance = prefs.getInt(ActionConfig.KEY_UI_BG_GRADIENT_BALANCE, ActionConfig.DEFAULT_UI_BG_GRADIENT_BALANCE).coerceIn(5, 95)
    val lightBg = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR),
        lightBgAlpha
    )
    val lightBg2 = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_2),
        lightBgAlpha
    )
    val lightBg3 = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR_3),
        lightBgAlpha
    )
    val darkBg = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_DARK_BG_COLOR, ActionConfig.DEFAULT_UI_DARK_BG_COLOR),
        darkBgAlpha
    )
    val darkBg2 = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_DARK_BG_COLOR_2, ActionConfig.DEFAULT_UI_DARK_BG_COLOR_2),
        darkBgAlpha
    )
    val darkBg3 = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_DARK_BG_COLOR_3, ActionConfig.DEFAULT_UI_DARK_BG_COLOR_3),
        darkBgAlpha
    )
    val customBrandColor = prefs.getInt(ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.DEFAULT_UI_BRAND_COLOR)
    val brandColorDirect = true
    val brandColor = customBrandColor
    val candidateColorLight = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
    val candidateColorDark = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
    val normalCandidateColorLight = prefs.getInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT, candidateColorLight)
    val normalCandidateColorDark = prefs.getInt(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK, candidateColorDark)
    val keyBgAlpha = prefs.getInt(ActionConfig.KEY_UI_KEY_BG_ALPHA, ActionConfig.DEFAULT_UI_KEY_BG_ALPHA)
        .coerceIn(0, 255)
    val lightKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR), keyBgAlpha)
    val darkKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR), keyBgAlpha)
    val lightFunctionKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR), keyBgAlpha)
    val darkFunctionKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR), keyBgAlpha)
    fun resolveSendKeyColor(key: String, defaultValue: Int): Int {
        val stored = prefs.getInt(key, defaultValue)
        val expression = prefs.getString(DynamicColorExpression.expressionKey(key), null)
        val shouldFollowBrand = expression.isNullOrBlank() && (!prefs.contains(key) || stored == defaultValue)
        return withAlpha(if (shouldFollowBrand) brandColor else stored, keyBgAlpha)
    }
    val lightSendKeyColor = resolveSendKeyColor(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
    val darkSendKeyColor = resolveSendKeyColor(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
    val lightKeyPressedColor = prefs.getInt(ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR)
    val darkKeyPressedColor = prefs.getInt(ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_PRESSED_COLOR)
    val lightFunctionKeyPressedColor = prefs.getInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR)
    val darkFunctionKeyPressedColor = prefs.getInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_PRESSED_COLOR)
    val lightSendKeyPressedColor = prefs.getInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR)
    val darkSendKeyPressedColor = prefs.getInt(ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR)
    val lightKeyBorderColor = prefs.getInt(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR)
    val darkKeyBorderColor = prefs.getInt(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR)
    val lightKeyShadowColor = prefs.getInt(ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR)
    val darkKeyShadowColor = prefs.getInt(ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_SHADOW_COLOR)
    val lightFunctionKeyShadowColor = prefs.getInt(
        ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR,
        lightKeyShadowColor
    )
    val darkFunctionKeyShadowColor = prefs.getInt(
        ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR,
        darkKeyShadowColor
    )
    val lightSendKeyShadowColor = prefs.getInt(
        ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR,
        lightKeyShadowColor
    )
    val darkSendKeyShadowColor = prefs.getInt(
        ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR,
        darkKeyShadowColor
    )
    val candidateBgAlpha = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)
        .coerceIn(0, 255)
    val candidateBgAlphaLight = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT, candidateBgAlpha)
        .coerceIn(0, 255)
    val candidateBgAlphaDark = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK, candidateBgAlpha)
        .coerceIn(0, 255)
    val candidateBgColorLight = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT)
    val candidateBgColorDark = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_DARK)
    val candidateBgCorner = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_CORNER, ActionConfig.DEFAULT_UI_CANDIDATE_BG_CORNER)
        .coerceIn(0, 60)
    val normalCandidateBgAlphaLight = prefs.getInt(
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT,
        candidateBgAlphaLight
    ).coerceIn(0, 255)
    val normalCandidateBgAlphaDark = prefs.getInt(
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK,
        candidateBgAlphaDark
    ).coerceIn(0, 255)
    val normalCandidateBgColorLight = prefs.getInt(
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT,
        candidateBgColorLight
    )
    val normalCandidateBgColorDark = prefs.getInt(
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK,
        candidateBgColorDark
    )
    val normalCandidateBgCorner = prefs.getInt(
        ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_CORNER,
        ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_CORNER
    ).coerceIn(0, 60)
    val logoEnabled = prefs.getBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, ActionConfig.DEFAULT_UI_LOGO_ENABLED)
    val logoHideEnabled = prefs.getBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED)
    val forcePLogoEnabled = prefs.getBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED)
    val customLogoEnabled = prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED)
    val customLogoPath = prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH)
        ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH
    val customLogoName = prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
        ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME
    val customLogoAvailable = customLogoPath.isNotBlank()
    val effectiveLogoEnabled = logoEnabled && !logoHideEnabled
    val effectiveCustomLogoEnabled = effectiveLogoEnabled && customLogoEnabled && customLogoAvailable
    val effectiveForcePLogoEnabled = effectiveLogoEnabled && forcePLogoEnabled && !effectiveCustomLogoEnabled
    val blurRadius = if (blurEnabled) {
        prefs.getInt(ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS)
    } else {
        0
    }
    fun SharedPreferences.Editor.copyExpression(sourceKey: String, targetKey: String): SharedPreferences.Editor = apply {
        val expression = prefs.getString(DynamicColorExpression.expressionKey(sourceKey), null)?.takeIf { it.isNotBlank() }
        if (expression == null) remove(DynamicColorExpression.expressionKey(targetKey)) else putString(DynamicColorExpression.expressionKey(targetKey), expression)
    }
    fun SharedPreferences.Editor.copyRawPreference(key: String): SharedPreferences.Editor = apply {
        when (val value = prefs.all[key]) {
            is Int -> putInt(key, value)
            is String -> putString(key, value)
            is Long -> putLong(key, value)
            is Float -> putFloat(key, value)
            is Boolean -> putBoolean(key, value)
            else -> remove(key)
        }
        val expressionKey = DynamicColorExpression.expressionKey(key)
        val expression = prefs.getString(expressionKey, null)
        if (expression.isNullOrBlank()) remove(expressionKey) else putString(expressionKey, expression)
    }
    fun SharedPreferences.Editor.copyExpressionWithAlpha(sourceKey: String, targetKey: String, alpha: Int): SharedPreferences.Editor = apply {
        val expression = prefs.getString(DynamicColorExpression.expressionKey(sourceKey), null)?.takeIf { it.isNotBlank() }
        val expressionWithAlpha = DynamicColorExpression.withAlphaOverride(expression, alpha)
        if (expressionWithAlpha == null) {
            remove(DynamicColorExpression.expressionKey(targetKey))
        } else {
            putString(DynamicColorExpression.expressionKey(targetKey), expressionWithAlpha)
        }
    }
    fun SharedPreferences.Editor.copyExpandedSurface(
        sourceColorLight: String,
        sourceColorDark: String,
        sourceAlphaLight: String,
        sourceAlphaDark: String,
        sourceCorner: String,
        targetPrefix: String,
        defaultLight: Int,
        defaultDark: Int,
        defaultAlphaLight: Int,
        defaultAlphaDark: Int,
        defaultCorner: Int
    ): SharedPreferences.Editor = apply {
        putInt("${targetPrefix}_color_light", prefs.getInt(sourceColorLight, defaultLight))
        putInt("${targetPrefix}_color_dark", prefs.getInt(sourceColorDark, defaultDark))
        putInt("${targetPrefix}_alpha_light", prefs.getInt(sourceAlphaLight, defaultAlphaLight).coerceIn(0, 255))
        putInt("${targetPrefix}_alpha_dark", prefs.getInt(sourceAlphaDark, defaultAlphaDark).coerceIn(0, 255))
        putFloat("${targetPrefix}_corner", prefs.getInt(sourceCorner, defaultCorner).coerceIn(0, ActionConfig.MAX_UI_EXPANDED_BG_CORNER).toFloat())
        copyExpression(sourceColorLight, "${targetPrefix}_color_light")
        copyExpression(sourceColorDark, "${targetPrefix}_color_dark")
    }
    val saved = ActionConfig.personalizationPrefs(context).edit()
        .putBoolean("appearance_enabled", appearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_WINDOW_ENABLED, windowAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_BACKGROUND_ENABLED, backgroundAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_CANDIDATE_ENABLED, candidateAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED, expandedCandidateAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_POPUP_ENABLED, popupAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED, toolbarIconAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED, bottomBarAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED, keyToolbarAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED, colorBorderAppearanceEnabled)
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_LOGO_FONT_ENABLED, logoFontAppearanceEnabled)
        .putBoolean("candidate_appearance_enabled", candidateAppearanceEnabled)
        .putInt("light_color", lightBg)
        .putInt("dark_color", darkBg)
        .putInt("background_color_count", backgroundColorCount)
        .putInt("background_gradient_type", backgroundGradientType)
        .putInt("background_gradient_effect", backgroundGradientEffect)
        .putInt("background_gradient_angle", backgroundGradientAngle)
        .putInt("background_gradient_center_x", backgroundGradientCenterX)
        .putInt("background_gradient_center_y", backgroundGradientCenterY)
        .putInt("background_gradient_radius", backgroundGradientRadius)
        .putInt("background_gradient_balance", backgroundGradientBalance)
        .putInt("light_color_2", lightBg2)
        .putInt("light_color_3", lightBg3)
        .putInt("dark_color_2", darkBg2)
        .putInt("dark_color_3", darkBg3)
        .putBoolean("background_wallpaper_enabled", prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED))
        .putString("background_wallpaper_path", prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_PATH, ActionConfig.DEFAULT_UI_BG_WALLPAPER_PATH) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_PATH)
        .putString("background_wallpaper_name", prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME)
        .putInt("background_wallpaper_alpha", prefs.getInt(ActionConfig.KEY_UI_BG_WALLPAPER_ALPHA, ActionConfig.DEFAULT_UI_BG_WALLPAPER_ALPHA).coerceIn(0, 255))
        .putBoolean("background_wallpaper_clipboard_enabled", prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED))
        .putString("background_wallpaper_clipboard_path", prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_PATH) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_PATH)
        .putString("background_wallpaper_clipboard_name", prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME)
        .putBoolean("background_wallpaper_emoji_enabled", prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED))
        .putString("background_wallpaper_emoji_path", prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_PATH) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_PATH)
        .putString("background_wallpaper_emoji_name", prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME)
        .putInt("blur_radius", blurRadius)
        .putInt("corner_radius", prefs.getInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS))
        .putInt("key_corner_radius", prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS))
        .putBoolean("edge_highlight_enabled", edgeHighlightEnabled)
        .putInt(
            "edge_highlight_intensity",
            if (edgeHighlightEnabled) {
                prefs.getInt(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY, ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_INTENSITY)
            } else {
                0
            }
        )
        .putInt("key_color_hook_alpha", maxOf(candidateBgAlphaLight, candidateBgAlphaDark))
        .putInt("candidate_background_alpha_light", candidateBgAlphaLight)
        .putInt("candidate_background_alpha_dark", candidateBgAlphaDark)
        .putInt("candidate_background_color_light", candidateBgColorLight)
        .putInt("candidate_background_color_dark", candidateBgColorDark)
        .putFloat("candidate_background_corner", candidateBgCorner.toFloat())
        .putInt("candidate_background_left_margin_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN))
        .putInt("normal_candidate_background_alpha_light", normalCandidateBgAlphaLight)
        .putInt("normal_candidate_background_alpha_dark", normalCandidateBgAlphaDark)
        .putInt("normal_candidate_background_color_light", normalCandidateBgColorLight)
        .putInt("normal_candidate_background_color_dark", normalCandidateBgColorDark)
        .putFloat("normal_candidate_background_corner", normalCandidateBgCorner.toFloat())
        .putInt(
            "normal_candidate_background_left_margin_dp",
            prefs.getInt(
                ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN,
                ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN
            )
        )
        .putInt("candidate_pinyin_left_margin_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN))
        .putInt("candidate_pinyin_top_padding_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING))
        .putInt("candidate_pinyin_bottom_padding_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_BOTTOM_PADDING))
        .putInt("toolbar_icon_bg_opacity", prefs.getInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY))
        .putInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, prefs.getInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY))
        .putBoolean("panel_hide_enabled", prefs.getBoolean(ActionConfig.KEY_UI_PANEL_HIDE_ENABLED, ActionConfig.DEFAULT_UI_PANEL_HIDE_ENABLED))
        .putBoolean("system_font_enabled", prefs.getBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED))
        .putBoolean("brand_color_direct", brandColorDirect)
        .putBoolean("logo_enabled", effectiveLogoEnabled)
        .putBoolean("logo_hide_enabled", !effectiveLogoEnabled)
        .putBoolean("force_p_logo_enabled", effectiveForcePLogoEnabled)
        .putBoolean("custom_logo_enabled", effectiveCustomLogoEnabled)
        .putString("custom_logo_path", customLogoPath)
        .putString("custom_logo_name", customLogoName)
        .putBoolean("custom_font_enabled", prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED))
        .putString("custom_font_path", prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH)
        .putString("custom_font_name", prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME)
        .putBoolean("disable_hot_update", prefs.getBoolean("disable_hot_update", true))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_ENABLED, ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_UNLOCK_SUPPORT, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_UNLOCK_SUPPORT, ActionConfig.DEFAULT_MIUI_BOTTOM_UNLOCK_SUPPORT))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_PREVENT_REMOVE, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_PREVENT_REMOVE, ActionConfig.DEFAULT_MIUI_BOTTOM_PREVENT_REMOVE))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_WHITELIST, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_WHITELIST, ActionConfig.DEFAULT_MIUI_BOTTOM_WHITELIST))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_COLOR_ENABLED, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_COLOR_ENABLED, ActionConfig.DEFAULT_MIUI_BOTTOM_COLOR_ENABLED))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_AUTO_COLOR, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_AUTO_COLOR, ActionConfig.DEFAULT_MIUI_BOTTOM_AUTO_COLOR))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_DISABLE_XIAOAI, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_DISABLE_XIAOAI, ActionConfig.DEFAULT_MIUI_BOTTOM_DISABLE_XIAOAI))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_LOAD_DEX, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_LOAD_DEX, ActionConfig.DEFAULT_MIUI_BOTTOM_LOAD_DEX))
        .putBoolean(ActionConfig.KEY_MIUI_BOTTOM_PHONE_WINDOW, prefs.getBoolean(ActionConfig.KEY_MIUI_BOTTOM_PHONE_WINDOW, ActionConfig.DEFAULT_MIUI_BOTTOM_PHONE_WINDOW))
        .putInt(ActionConfig.KEY_MIUI_BOTTOM_CUSTOM_COLOR, prefs.getInt(ActionConfig.KEY_MIUI_BOTTOM_CUSTOM_COLOR, ActionConfig.DEFAULT_MIUI_BOTTOM_CUSTOM_COLOR))
        .putBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, prefs.getBoolean(ActionConfig.KEY_OPPO_BOTTOM_ENABLED, ActionConfig.DEFAULT_OPPO_BOTTOM_ENABLED))
        .putBoolean("key_opacity_migrated", true)
        .putInt("appearance_color_theme_color", brandColor)
        .putInt("candidate_color_light", candidateColorLight)
        .putInt("candidate_color_dark", candidateColorDark)
        .putInt("normal_candidate_color_light", normalCandidateColorLight)
        .putInt("normal_candidate_color_dark", normalCandidateColorDark)
        .putInt("appearance_color_transparent_h6", lightKeyColor)
        .putInt("appearance_color_transparent_l0", darkKeyColor)
        .putInt("appearance_color_function_key_light", lightFunctionKeyColor)
        .putInt("appearance_color_function_key_dark", darkFunctionKeyColor)
        .putInt("appearance_color_send_key_light", lightSendKeyColor)
        .putInt("appearance_color_send_key_dark", darkSendKeyColor)
        .putInt("appearance_color_key_pressed_light", lightKeyPressedColor)
        .putInt("appearance_color_key_pressed_dark", darkKeyPressedColor)
        .putInt("appearance_color_function_key_pressed_light", lightFunctionKeyPressedColor)
        .putInt("appearance_color_function_key_pressed_dark", darkFunctionKeyPressedColor)
        .putInt("appearance_color_send_key_pressed_light", lightSendKeyPressedColor)
        .putInt("appearance_color_send_key_pressed_dark", darkSendKeyPressedColor)
        .putInt("appearance_color_key_border_light", lightKeyBorderColor)
        .putInt("appearance_color_key_border_dark", darkKeyBorderColor)
        .putInt("appearance_color_key_shadow_light", lightKeyShadowColor)
        .putInt("appearance_color_key_shadow_dark", darkKeyShadowColor)
        .putInt("appearance_color_function_key_shadow_light", lightFunctionKeyShadowColor)
        .putInt("appearance_color_function_key_shadow_dark", darkFunctionKeyShadowColor)
        .putInt("appearance_color_send_key_shadow_light", lightSendKeyShadowColor)
        .putInt("appearance_color_send_key_shadow_dark", darkSendKeyShadowColor)
        .remove("key_opacity")
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_LIGHT_BG_COLOR, "light_color", lightBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_DARK_BG_COLOR, "dark_color", darkBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, "light_color_2", lightBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, "light_color_3", lightBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_DARK_BG_COLOR_2, "dark_color_2", darkBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_DARK_BG_COLOR_3, "dark_color_3", darkBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, "candidate_background_color_light", candidateBgAlphaLight)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, "candidate_background_color_dark", candidateBgAlphaDark)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT, "normal_candidate_background_color_light", normalCandidateBgAlphaLight)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK, "normal_candidate_background_color_dark", normalCandidateBgAlphaDark)
        .copyExpression(ActionConfig.KEY_UI_BRAND_COLOR, "appearance_color_theme_color")
        .copyExpression(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, "candidate_color_light")
        .copyExpression(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, "candidate_color_dark")
        .copyExpression(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT, "normal_candidate_color_light")
        .copyExpression(ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK, "normal_candidate_color_dark")
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, "appearance_color_transparent_h6", keyBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_DARK_KEY_COLOR, "appearance_color_transparent_l0", keyBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, "appearance_color_function_key_light", keyBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, "appearance_color_function_key_dark", keyBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, "appearance_color_send_key_light", keyBgAlpha)
        .copyExpressionWithAlpha(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, "appearance_color_send_key_dark", keyBgAlpha)
        .copyExpression(ActionConfig.KEY_UI_LIGHT_KEY_PRESSED_COLOR, "appearance_color_key_pressed_light")
        .copyExpression(ActionConfig.KEY_UI_DARK_KEY_PRESSED_COLOR, "appearance_color_key_pressed_dark")
        .copyExpression(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR, "appearance_color_function_key_pressed_light")
        .copyExpression(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR, "appearance_color_function_key_pressed_dark")
        .copyExpression(ActionConfig.KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR, "appearance_color_send_key_pressed_light")
        .copyExpression(ActionConfig.KEY_UI_DARK_SEND_KEY_PRESSED_COLOR, "appearance_color_send_key_pressed_dark")
        .copyExpression(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, "appearance_color_key_border_light")
        .copyExpression(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, "appearance_color_key_border_dark")
        .copyExpression(ActionConfig.KEY_UI_LIGHT_KEY_SHADOW_COLOR, "appearance_color_key_shadow_light")
        .copyExpression(ActionConfig.KEY_UI_DARK_KEY_SHADOW_COLOR, "appearance_color_key_shadow_dark")
        .copyExpression(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR, "appearance_color_function_key_shadow_light")
        .copyExpression(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR, "appearance_color_function_key_shadow_dark")
        .copyExpression(ActionConfig.KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR, "appearance_color_send_key_shadow_light")
        .copyExpression(ActionConfig.KEY_UI_DARK_SEND_KEY_SHADOW_COLOR, "appearance_color_send_key_shadow_dark")
        .also { editor ->
            popupAppearanceKeys(false).plus(popupAppearanceKeys(true)).forEach { (colorKey, alphaKey) ->
                editor.copyRawPreference(colorKey).copyRawPreference(alphaKey)
            }
            toolbarIconAppearanceKeys(false).plus(toolbarIconAppearanceKeys(true)).forEach { (colorKey, alphaKey) ->
                editor.copyRawPreference(colorKey).copyRawPreference(alphaKey)
            }
        }
        .copyExpandedSurface(ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT, ActionConfig.KEY_UI_EXPANDED_ROOT_BG_ALPHA_DARK, ActionConfig.KEY_UI_EXPANDED_ROOT_BG_CORNER, "expanded_root_bg", ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_EXPANDED_ROOT_BG_CORNER)
        .copyExpandedSurface(ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT, ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK, ActionConfig.KEY_UI_EXPANDED_PINYIN_RAIL_BG_CORNER, "expanded_pinyin_rail_bg", ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_CORNER)
        .copyExpandedSurface(ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT, ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK, ActionConfig.KEY_UI_EXPANDED_STROKE_NORMAL_BG_CORNER, "expanded_stroke_normal_bg", ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_CORNER)
        .copyExpandedSurface(ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT, ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK, ActionConfig.KEY_UI_EXPANDED_STROKE_SELECTED_BG_CORNER, "expanded_stroke_selected_bg", ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_CORNER)
        .copyExpandedSurface(ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_LIGHT, ActionConfig.KEY_UI_EXPANDED_DELETE_BG_COLOR_DARK, ActionConfig.KEY_UI_EXPANDED_DELETE_BG_ALPHA_LIGHT, ActionConfig.KEY_UI_EXPANDED_DELETE_BG_ALPHA_DARK, ActionConfig.KEY_UI_EXPANDED_DELETE_BG_CORNER, "expanded_delete_bg", ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_COLOR_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_COLOR_DARK, ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_ALPHA_LIGHT, ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_ALPHA_DARK, ActionConfig.DEFAULT_UI_EXPANDED_DELETE_BG_CORNER)
        .commit()
    Log.d(
        "WeTyperDiag",
        "syncPersonalizationPrefs saved=$saved" +
            " appearance_enabled=$appearanceEnabled" +
            " light_color=$lightBg" +
            " dark_color=$darkBg" +
            " background_color_count=$backgroundColorCount" +
            " background_gradient_type=$backgroundGradientType" +
            " background_gradient_effect=$backgroundGradientEffect" +
            " background_gradient_angle=$backgroundGradientAngle" +
            " blur_radius=$blurRadius" +
            " edge_highlight_enabled=$edgeHighlightEnabled" +
            " key_bg_alpha=$keyBgAlpha" +
            " corner_radius=${prefs.getInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)}" +
            " key_corner_radius=${prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)}" +
            " candidate_background_alpha_light=$candidateBgAlphaLight" +
            " candidate_background_alpha_dark=$candidateBgAlphaDark" +
            " normal_candidate_background_alpha_light=$normalCandidateBgAlphaLight" +
            " normal_candidate_background_alpha_dark=$normalCandidateBgAlphaDark" +
            " brand_color_direct=$brandColorDirect" +
            " candidate_pinyin_bottom_padding=${prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)}" +
            " logo_enabled=$effectiveLogoEnabled" +
            " logo_hide_enabled=${!effectiveLogoEnabled}" +
            " custom_logo_enabled=$effectiveCustomLogoEnabled" +
            " force_p_logo_enabled=$effectiveForcePLogoEnabled"
    )
}

private fun exportConfigToUri(context: Context, uri: Uri, categories: Set<String>): Boolean =
    runCatching {
        val json = JSONObject()
            .put("schema", 1)
            .put("app", "WeTyper")
            .put("exported_at", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
            .put("categories", org.json.JSONArray(categories.sorted()))
            .put(ActionConfig.PREFS_NAME, prefsToJson(ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories))
            .put(ActionConfig.PERSONALIZATION_PREFS_NAME, prefsToJson(ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories))
            .put("resources", exportResourceBundle(context, categories))
        context.contentResolver.openOutputStream(uri)?.use { output ->
            output.write(json.toString(2).toByteArray(Charsets.UTF_8))
        } ?: return@runCatching false
        true
    }.getOrDefault(false)

private fun importConfigFromUri(context: Context, uri: Uri, categories: Set<String>): Boolean =
    runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: return@runCatching false
        val json = JSONObject(text)
        var changed = false
        if (json.has(ActionConfig.PREFS_NAME)) {
            changed = applyJsonToPrefs(
                json.getJSONObject(ActionConfig.PREFS_NAME),
                ActionConfig.prefs(context),
                ActionConfig.PREFS_NAME,
                categories
            ) || changed
        }
        if (json.has(ActionConfig.PERSONALIZATION_PREFS_NAME)) {
            changed = applyJsonToPrefs(
                json.getJSONObject(ActionConfig.PERSONALIZATION_PREFS_NAME),
                ActionConfig.personalizationPrefs(context),
                ActionConfig.PERSONALIZATION_PREFS_NAME,
                categories
            ) || changed
        }
        if (!changed && json.has("swipe_actions")) {
            changed = applyJsonToPrefs(json.getJSONObject("swipe_actions"), ActionConfig.prefs(context), ActionConfig.PREFS_NAME, categories)
        }
        if (!changed && json.has("wetype_settings")) {
            changed = applyJsonToPrefs(json.getJSONObject("wetype_settings"), ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME, categories)
        }
        if (json.has("resources")) {
            changed = restoreResourceBundle(context, json.getJSONObject("resources"), categories) || changed
        }
        changed
    }.getOrDefault(false)

private fun exportResourceBundle(context: Context, categories: Set<String>): JSONObject {
    val prefs = ActionConfig.prefs(context)
    val resources = JSONObject()
    if (ConfigCategory.KEYBOARD_APPEARANCE.id in categories) {
        resourceFileToJson(
            prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH).orEmpty(),
            prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
                ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME
        )?.let { resources.put("custom_logo", it) }
        WallpaperTarget.values().forEach { target ->
            resourceFileToJson(
                prefs.getString(target.pathKey, target.defaultPath).orEmpty(),
                prefs.getString(target.nameKey, target.defaultName) ?: target.defaultName
            )?.let { resources.put("wallpaper_${target.id}", it) }
        }
    }
    if (ConfigCategory.SETTINGS_UI.id in categories) {
        resourceFileToJson(
            prefs.getString("settings_page_background_path", "").orEmpty(),
            prefs.getString("settings_page_background_name", "settings_background.jpg")
                ?: "settings_background.jpg"
        )?.let { resources.put("settings_background", it) }
    }
    return resources
}

private fun resourceFileToJson(path: String, displayName: String): JSONObject? =
    runCatching {
        val file = File(path)
        if (!file.isFile || file.length() <= 0L) return@runCatching null
        JSONObject()
            .put("name", displayName.ifBlank { file.name })
            .put("extension", file.extension.lowercase(Locale.ROOT))
            .put("data", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
    }.getOrNull()

private fun restoreResourceBundle(context: Context, resources: JSONObject, categories: Set<String>): Boolean {
    var changed = false
    if (ConfigCategory.KEYBOARD_APPEARANCE.id in categories) {
        resources.optJSONObject("custom_logo")?.let { json ->
            changed = restoreBase64Resource(
                context = context,
                json = json,
                dirName = "logos",
                filePrefix = "toolbar_logo",
                defaultName = "toolbar_logo.png",
                allowedXml = false,
                pathKey = ActionConfig.KEY_UI_CUSTOM_LOGO_PATH,
                nameKey = ActionConfig.KEY_UI_CUSTOM_LOGO_NAME
            ) || changed
        }
        WallpaperTarget.values().forEach { target ->
            resources.optJSONObject("wallpaper_${target.id}")?.let { json ->
                changed = restoreBase64Resource(
                    context = context,
                    json = json,
                    dirName = "wallpapers",
                    filePrefix = target.filePrefix,
                    defaultName = "keyboard_wallpaper.jpg",
                    allowedXml = false,
                    pathKey = target.pathKey,
                    nameKey = target.nameKey
                ) || changed
            }
        }
    }
    if (ConfigCategory.SETTINGS_UI.id in categories) {
        resources.optJSONObject("settings_background")?.let { json ->
            changed = restoreBase64Resource(
                context = context,
                json = json,
                dirName = "settings_backgrounds",
                filePrefix = "settings_background",
                defaultName = "settings_background.jpg",
                allowedXml = false,
                pathKey = "settings_page_background_path",
                nameKey = "settings_page_background_name"
            ) || changed
        }
    }
    return changed
}

private fun restoreBase64Resource(
    context: Context,
    json: JSONObject,
    dirName: String,
    filePrefix: String,
    defaultName: String,
    allowedXml: Boolean,
    pathKey: String,
    nameKey: String
): Boolean = runCatching {
    val data = json.optString("data")
    if (data.isBlank()) return@runCatching false
    val displayName = json.optString("name").ifBlank { defaultName }.substringAfterLast('/')
    val extension = resourceExtension(displayName, allowedXml, null)
        ?: json.optString("extension").takeIf { it.isNotBlank() }?.let {
            if (it.startsWith(".")) it else ".$it"
        }
            ?.takeIf { isAllowedResourceExtension(it, allowedXml) }
        ?: return@runCatching false
    val bytes = Base64.decode(data, Base64.DEFAULT)
    if (bytes.isEmpty()) return@runCatching false
    val dir = File(context.filesDir, dirName).apply { if (!exists()) mkdirs() }
    val output = File(dir, "${filePrefix}_${System.currentTimeMillis()}$extension")
    FileOutputStream(output, false).use { it.write(bytes) }
    if (!output.isFile || output.length() <= 0L) return@runCatching false
    cleanupSiblingResources(dir, output, filePrefix, allowedXml)
    makeResourceReadable(context, dir, output)
    ActionConfig.prefs(context).edit()
        .putString(pathKey, output.absolutePath)
        .putString(nameKey, displayName.ifBlank { output.name })
        .commit()
}.getOrDefault(false)

private fun prefsToJson(prefs: SharedPreferences, prefsName: String, categories: Set<String>): JSONObject {
    val json = JSONObject()
    prefs.all.entries
        .filter {
            it.key != null && it.value != null &&
                shouldShareConfigKey(prefsName, it.key) &&
                configCategoryForKey(it.key).id in categories
        }
        .sortedBy { it.key }
        .forEach { (key, value) ->
            when (value) {
                is String, is Int, is Long, is Boolean, is Float, is Double -> json.put(key, value)
            }
        }
    return json
}

private fun applyJsonToPrefs(
    json: JSONObject,
    prefs: SharedPreferences,
    prefsName: String,
    categories: Set<String>
): Boolean {
    val editor = prefs.edit()
    var changed = false
    val keys = json.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (!shouldShareConfigKey(prefsName, key) || configCategoryForKey(key).id !in categories) continue
        val value = json.opt(key)
        if (value == null || value == JSONObject.NULL) continue
        val wrote = when (value) {
            is Boolean -> {
                editor.putBoolean(key, value)
                true
            }
            is String -> {
                editor.putString(key, value)
                true
            }
            is Int -> {
                editor.putInt(key, value)
                true
            }
            is Long -> {
                if (key in floatPreferenceKeys) {
                    editor.putFloat(key, value.toFloat())
                } else if (value >= Int.MIN_VALUE && value <= Int.MAX_VALUE) {
                    editor.putInt(key, value.toInt())
                } else {
                    editor.putLong(key, value)
                }
                true
            }
            is Float -> {
                editor.putFloat(key, value)
                true
            }
            is Double -> {
                if (key in floatPreferenceKeys || value % 1.0 != 0.0) {
                    editor.putFloat(key, value.toFloat())
                } else if (value >= Int.MIN_VALUE && value <= Int.MAX_VALUE) {
                    editor.putInt(key, value.toInt())
                } else {
                    editor.putLong(key, value.toLong())
                }
                true
            }
            else -> false
        }
        changed = changed || wrote
    }
    if (changed) editor.commit()
    return changed
}

private val floatPreferenceKeys = setOf(
    "candidate_background_corner",
    "normal_candidate_background_corner"
)

private fun resourceExtension(name: String, allowedXml: Boolean, mime: String?): String? {
    val lower = name.lowercase(Locale.ROOT).substringBefore('?').substringBefore('#')
    val normalizedMime = mime?.lowercase(Locale.ROOT).orEmpty()
    return when {
        lower.endsWith(".png") -> ".png"
        lower.endsWith(".webp") -> ".webp"
        lower.endsWith(".gif") -> ".gif"
        lower.endsWith(".jpeg") -> ".jpg"
        lower.endsWith(".jpg") -> ".jpg"
        allowedXml && lower.endsWith(".xml") -> ".xml"
        normalizedMime == "image/gif" -> ".gif"
        normalizedMime == "image/png" -> ".png"
        normalizedMime == "image/webp" -> ".webp"
        normalizedMime == "image/jpeg" -> ".jpg"
        allowedXml && (normalizedMime == "application/xml" || normalizedMime == "text/xml") -> ".xml"
        else -> null
    }
}

private fun settingsBackgroundExtension(name: String, mime: String?): String? =
    resourceExtension(name, allowedXml = false, mime = mime)
        ?: videoResourceExtension(name, mime)

private fun videoResourceExtension(name: String, mime: String?): String? {
    val lower = name.lowercase(Locale.ROOT).substringBefore('?').substringBefore('#')
    val normalizedMime = mime?.lowercase(Locale.ROOT).orEmpty()
    return when {
        lower.endsWith(".mp4") -> ".mp4"
        lower.endsWith(".webm") -> ".webm"
        lower.endsWith(".mkv") -> ".mkv"
        lower.endsWith(".mov") -> ".mov"
        lower.endsWith(".m4v") -> ".m4v"
        normalizedMime == "video/mp4" -> ".mp4"
        normalizedMime == "video/webm" -> ".webm"
        normalizedMime == "video/x-matroska" -> ".mkv"
        normalizedMime == "video/quicktime" -> ".mov"
        normalizedMime == "video/x-m4v" -> ".m4v"
        else -> null
    }
}

private fun isVideoResourcePath(path: String): Boolean =
    videoResourceExtension(path.substringAfterLast('/'), null) != null

private fun isAllowedResourceExtension(extension: String, allowedXml: Boolean): Boolean {
    val lower = extension.lowercase(Locale.ROOT).let { if (it.startsWith(".")) it else ".$it" }
    return lower in setOf(".png", ".jpg", ".jpeg", ".webp", ".gif") || (allowedXml && lower == ".xml")
}

private fun cleanupSiblingResources(dir: File, output: File, filePrefix: String, allowedXml: Boolean) {
    dir.listFiles()?.forEach { file ->
        if (file == output || !file.name.startsWith(filePrefix)) return@forEach
        if (isAllowedResourceExtension(file.extension, allowedXml)) {
            runCatching { file.delete() }
        }
    }
}

private fun cleanupSettingsBackgroundResources(dir: File, output: File) {
    dir.listFiles()?.forEach { file ->
        if (file == output || !file.name.startsWith("settings_background")) return@forEach
        val extension = ".${file.extension.lowercase(Locale.ROOT)}"
        if (isAllowedResourceExtension(extension, allowedXml = false) || videoResourceExtension(extension, null) != null) {
            runCatching { file.delete() }
        }
    }
}

private fun makeResourceReadable(context: Context, dir: File, output: File) {
    output.setReadable(true, false)
    File(context.applicationInfo.dataDir).setExecutable(true, false)
    File(context.applicationInfo.dataDir).setReadable(true, false)
    dir.setExecutable(true, false)
    dir.setReadable(true, false)
    context.filesDir.setExecutable(true, false)
    context.filesDir.setReadable(true, false)
}

private fun shouldShareConfigKey(prefsName: String, key: String): Boolean {
    if (key == ActionConfig.KEY_CONFIG_VERSION ||
        key == ActionConfig.KEY_MODULE_ACTIVATED ||
        key == ActionConfig.KEY_LAST_ACTIVE_TIME ||
        key == ActionConfig.KEY_LAST_ACTIVE_PACKAGE ||
        key == ActionConfig.KEY_LAST_ACTIVE_STAGE
    ) {
        return false
    }
    if (prefsName == ActionConfig.STATUS_PREFS_NAME) return false
    val normalized = key.lowercase(Locale.ROOT)
    val sensitive = listOf(
        "activation", "license", "device_id", "deviceid", "verified", "verification",
        "server_check", "boot_count", "random_device_id", "last_active", "security"
    )
    return sensitive.none { normalized.contains(it) }
}

private fun copySettingsBackgroundToInternalStorage(context: Context, uri: Uri): Pair<String, String>? =
    runCatching {
        val resolver = context.contentResolver
        val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        } ?: "settings_background.jpg"
        val safeName = displayName.substringAfterLast('/').ifBlank { "settings_background.jpg" }
        val mime = resolver.getType(uri)
        val extension = settingsBackgroundExtension(safeName, mime)
            ?: return@runCatching null
        val dir = File(context.filesDir, "settings_backgrounds").apply { if (!exists()) mkdirs() }
        val output = File(dir, "settings_background_${System.currentTimeMillis()}$extension")
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(output, false).use { out -> input.copyTo(out) }
        } ?: return@runCatching null
        val video = videoResourceExtension(output.name, mime) != null
        if (!output.isFile || output.length() <= 0L || (!video && BitmapFactory.decodeFile(output.absolutePath) == null)) {
            runCatching { output.delete() }
            return@runCatching null
        }
        cleanupSettingsBackgroundResources(dir, output)
        makeResourceReadable(context, dir, output)
        Pair(safeName, output.absolutePath)
    }.getOrNull()

private fun copyCustomFontToInternalStorage(context: Context, uri: Uri): Pair<String, String>? =
    runCatching {
        val resolver = context.contentResolver
        val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        } ?: "custom_font.ttf"
        val safeName = displayName.substringAfterLast('/').ifBlank { "custom_font.ttf" }
        val lower = safeName.lowercase(Locale.ROOT)
        if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
            return@runCatching null
        }
        val dir = File(context.filesDir, "fonts").apply { if (!exists()) mkdirs() }
        val extension = if (lower.endsWith(".otf")) ".otf" else ".ttf"
        val output = File(dir, "custom_font_${System.currentTimeMillis()}$extension")
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(output, false).use { out -> input.copyTo(out) }
        } ?: return@runCatching null
        dir.listFiles()?.forEach { file ->
            if (file != output && file.name.startsWith("custom_font") && (file.name.endsWith(".ttf") || file.name.endsWith(".otf"))) {
                runCatching { file.delete() }
            }
        }
        output.setReadable(true, false)
        File(context.applicationInfo.dataDir).setExecutable(true, false)
        File(context.applicationInfo.dataDir).setReadable(true, false)
        dir.setExecutable(true, false)
        dir.setReadable(true, false)
        context.filesDir.setExecutable(true, false)
        context.filesDir.setReadable(true, false)
        Pair(safeName, output.absolutePath)
    }.getOrNull()

private fun copyCustomSoundToInternalStorage(context: Context, uri: Uri, slot: KeyFeedbackSlot): Pair<String, String>? =
    runCatching {
        val resolver = context.contentResolver
        var declaredSize = -1L
        val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) declaredSize = cursor.getLong(sizeIndex)
                if (nameIndex >= 0) cursor.getString(nameIndex) else null
            } else null
        } ?: "key_sound_${slot.id}.ogg"
        val safeName = displayName.substringAfterLast('/').ifBlank { "key_sound_${slot.id}.ogg" }
        if (!FeedbackSafetyPolicy.isSupportedAudioName(safeName)) return@runCatching null
        if (declaredSize > FeedbackSafetyPolicy.MAX_CUSTOM_SOUND_BYTES) return@runCatching null
        val extension = "." + safeName.substringAfterLast('.', "ogg").lowercase(Locale.ROOT)
        val dir = File(context.filesDir, "key_sounds").apply { if (!exists()) mkdirs() }
        val output = File(dir, "key_sound_${slot.id}_${System.currentTimeMillis()}$extension")
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(output, false).use { out -> input.copyTo(out) }
        } ?: return@runCatching null
        if (!FeedbackSafetyPolicy.isSafeAudioFile(output.name, output.length(), output.canRead(), output.isFile)) {
            runCatching { output.delete() }
            return@runCatching null
        }
        dir.listFiles()?.forEach { file ->
            if (file != output && file.name.startsWith("key_sound_${slot.id}_") && FeedbackSafetyPolicy.isSupportedAudioName(file.name)) {
                runCatching { file.delete() }
            }
        }
        makeResourceReadable(context, dir, output)
        Pair(safeName, output.absolutePath)
    }.getOrNull()

private fun copyToolbarLogoToInternalStorage(context: Context, uri: Uri): Pair<String, String>? =
    runCatching {
        val resolver = context.contentResolver
        val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        } ?: "toolbar_logo.png"
        val safeName = displayName.substringAfterLast('/').ifBlank { "toolbar_logo.png" }
        val extension = resourceExtension(safeName, allowedXml = false, mime = resolver.getType(uri))
            ?: return@runCatching null
        val dir = File(context.filesDir, "logos").apply { if (!exists()) mkdirs() }
        val output = File(dir, "toolbar_logo_${System.currentTimeMillis()}$extension")
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(output, false).use { out -> input.copyTo(out) }
        } ?: return@runCatching null
        if (!output.isFile || output.length() <= 0L) return@runCatching null
        cleanupSiblingResources(dir, output, "toolbar_logo", allowedXml = false)
        makeResourceReadable(context, dir, output)
        Pair(safeName, output.absolutePath)
    }.getOrNull()

private fun copyWallpaperToInternalStorage(context: Context, uri: Uri, target: WallpaperTarget): Pair<String, String>? =
    runCatching {
        val resolver = context.contentResolver
        val displayName = resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex >= 0) cursor.getString(nameIndex) else null
        } ?: "keyboard_wallpaper.jpg"
        val safeName = displayName.substringAfterLast('/').ifBlank { "keyboard_wallpaper.jpg" }
        val extension = resourceExtension(safeName, allowedXml = false, mime = resolver.getType(uri))
            ?: return@runCatching null
        val dir = File(context.filesDir, "wallpapers").apply { if (!exists()) mkdirs() }
        val output = File(dir, "${target.filePrefix}_${System.currentTimeMillis()}$extension")
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(output, false).use { out -> input.copyTo(out) }
        } ?: return@runCatching null
        if (!output.isFile || output.length() <= 0L) return@runCatching null
        cleanupSiblingResources(dir, output, target.filePrefix, allowedXml = false)
        makeResourceReadable(context, dir, output)
        Pair(safeName, output.absolutePath)
    }.getOrNull()

private fun copyToolbarLogoFromUrl(context: Context, url: String): Pair<String, String>? =
    copyRemoteResourceToInternalStorage(
        context = context,
        url = url,
        dirName = "logos",
        filePrefix = "toolbar_logo",
        defaultName = "toolbar_logo.png",
        allowedXml = false
    )

private fun copyWallpaperFromUrl(context: Context, url: String, target: WallpaperTarget): Pair<String, String>? =
    copyRemoteResourceToInternalStorage(
        context = context,
        url = url,
        dirName = "wallpapers",
        filePrefix = target.filePrefix,
        defaultName = "keyboard_wallpaper.jpg",
        allowedXml = false
    )

private fun copyRemoteResourceToInternalStorage(
    context: Context,
    url: String,
    dirName: String,
    filePrefix: String,
    defaultName: String,
    allowedXml: Boolean
): Pair<String, String>? = runCatching {
    val parsedUrl = URL(url.trim())
    val connection = (parsedUrl.openConnection() as? HttpURLConnection)
        ?: return@runCatching null
    connection.connectTimeout = 10_000
    connection.readTimeout = 15_000
    connection.instanceFollowRedirects = true
    connection.setRequestProperty("User-Agent", "WeTyper/1.0")
    try {
        val code = connection.responseCode
        if (code !in 200..299) return@runCatching null
        val pathName = Uri.parse(url).lastPathSegment
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
            ?: defaultName
        val mime = connection.contentType?.substringBefore(';')?.trim()
        val extension = resourceExtension(pathName, allowedXml, mime)
            ?: return@runCatching null
        val safeName = if (resourceExtension(pathName, allowedXml, mime) != null) {
            pathName
        } else {
            defaultName
        }
        val dir = File(context.filesDir, dirName).apply { if (!exists()) mkdirs() }
        val output = File(dir, "${filePrefix}_${System.currentTimeMillis()}$extension")
        connection.inputStream.use { input ->
            FileOutputStream(output, false).use { out -> input.copyTo(out) }
        }
        if (!output.isFile || output.length() <= 0L) return@runCatching null
        cleanupSiblingResources(dir, output, filePrefix, allowedXml)
        makeResourceReadable(context, dir, output)
        Pair(safeName, output.absolutePath)
    } finally {
        connection.disconnect()
    }
}.getOrNull()

private fun withAlpha(color: Int, alpha: Int): Int =
    (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)

private fun opacitySliderToAlpha(value: Int): Int {
    val fraction = value.coerceIn(0, 255) / 255f
    return (fraction * fraction * 255f).roundToInt().coerceIn(0, 255)
}

@Composable
private fun FilledButton(text: String, colors: M3Palette, onClick: () -> Unit) {
    MaterialButton(
        onClick = onClick,
        shape = SettingsSceneShapeTokens.Capsule,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary
        )
    ) {
        M3Text(text, colors.onPrimary, 14, FontWeight.SemiBold)
    }
}

@Composable
private fun TextButton(text: String, colors: M3Palette, onClick: () -> Unit) {
    MaterialTextButton(
        onClick = onClick,
        shape = SettingsSceneShapeTokens.Capsule
    ) {
        M3Text(text, colors.primary, 14, FontWeight.SemiBold)
    }
}

@Composable
private fun StepperIconButton(
    increment: Boolean,
    colors: M3Palette,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val shape = SettingsSceneShapeTokens.control(LocalSettingsUiEngine.current, small = true)
    val iconColor = if (enabled) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.32f)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(shape)
            .background(if (enabled) colors.primary.copy(alpha = 0.08f) else colors.surfaceVariant.copy(alpha = 0.16f))
            .border(1.dp, iconColor.copy(alpha = if (enabled) 0.24f else 0.10f), shape)
            .semantics {
                role = Role.Button
                if (!enabled) disabled()
                onClick {
                    if (enabled) currentOnClick()
                    enabled
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false).consume()
                        currentOnClick()
                        val repeatJob = launch {
                            delay(420L)
                            while (isActive) {
                                currentOnClick()
                                delay(72L)
                            }
                        }
                        waitForUpOrCancellation()
                        repeatJob.cancel()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(16.dp)) {
            val strokeWidth = 2.dp.toPx()
            drawLine(
                color = iconColor,
                start = Offset(size.width * 0.20f, size.height * 0.50f),
                end = Offset(size.width * 0.80f, size.height * 0.50f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            if (increment) {
                drawLine(
                    color = iconColor,
                    start = Offset(size.width * 0.50f, size.height * 0.20f),
                    end = Offset(size.width * 0.50f, size.height * 0.80f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String, colors: M3Palette) {
    M3Text(
        text = text,
        color = colors.primary,
        sizeSp = 13,
        weight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun M3Divider(@Suppress("UNUSED_PARAMETER") colors: M3Palette) = Unit

@Composable
private fun M3Text(
    text: String,
    color: Color,
    sizeSp: Int,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    textAlign: TextAlign = TextAlign.Unspecified
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = color,
            fontSize = sizeSp.sp,
            fontWeight = weight,
            textAlign = textAlign,
            letterSpacing = 0.sp
        )
    )
}
