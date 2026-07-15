package com.kevcore.wetyper

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.os.Bundle
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.monet.apptracker.usage.MonetUsageProvider.MonetUsageReporter.pingOnce(applicationContext)
        configureEdgeToEdge()
        val prefs = ActionConfig.prefs(this)
        ensureDefaults(prefs)
        ActionConfig.makePrefsReadable(this)
        ActivationService.makePrefsReadable(this)
        ActivationService.syncActivationToHookConfig(this)
        syncPersonalizationPrefs(
            this,
            prefs,
            readAppearanceEnabled(this, prefs),
            prefs.getBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, ActionConfig.DEFAULT_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND)
        )
        ActionConfig.makePrefsReadable(this)
        broadcastCurrentConfig(prefs)
        setContent {
            WeTyperSettingsApp(prefs)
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
        val intent = Intent(ActionConfig.ACTION_RELOAD).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        ActionConfig.putConfigExtras(intent, prefs)
        ActionConfig.putPersonalizationExtras(intent, ActionConfig.personalizationPrefs(this))
        sendBroadcast(Intent(intent).setPackage(ActionConfig.TARGET_PACKAGE))
        sendBroadcast(intent)
    }

    private fun ensureDefaults(prefs: SharedPreferences) {
        val editor = prefs.edit()
        var changed = false
        ActionConfig.DEFAULT_KEYS.forEach { key ->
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
        if (!prefs.contains(ActionConfig.KEY_SWIPE_THRESHOLD_DP)) {
            editor.putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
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
        if (prefs.getBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, false)) {
            editor.putBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, false)
            changed = true
        }
        if (!prefs.getBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)) {
            editor.putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)
            changed = true
        }
        if (migrateAppearanceDefaults(prefs, editor)) {
            changed = true
        }
        if (changed) editor.commit()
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

    private fun migrateAppearanceDefaults(prefs: SharedPreferences, editor: SharedPreferences.Editor): Boolean {
        val versionKey = "ui_appearance_defaults_version"
        val currentVersion = prefs.getInt(versionKey, 0)
        if (currentVersion >= 14) {
            if (!prefs.contains(ActionConfig.KEY_UI_APPEARANCE_ENABLED)) {
                editor.putBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, readAppearanceEnabled(this, prefs))
                return true
            }
            return false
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
        migrateInt(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR)
        migrateInt(ActionConfig.KEY_UI_KEY_BG_ALPHA, ActionConfig.DEFAULT_UI_KEY_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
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

        editor.putInt(versionKey, 14)
        return changed || currentVersion != 14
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

@Composable
private fun WeTyperSettingsApp(prefs: SharedPreferences) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val colorScheme = remember(context, dark) {
        wearExpressiveColorScheme(context, dark)
    }
    val colors = remember(colorScheme, dark) {
        colorScheme.toM3Palette(dark)
    }
    MaterialTheme(colorScheme = colorScheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            WeTyperSettingsScreen(prefs, colors)
        }
    }
}

private fun wearExpressiveColorScheme(context: Context, dark: Boolean): ColorScheme {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        materialColorScheme(blueFallbackPalette(dark), dark)
    }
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
    val context = LocalContext.current
    var feedback by remember { mutableStateOf("等待操作") }
    var actionResetToken by remember { mutableIntStateOf(0) }
    var actionKeyboardTab by remember { mutableIntStateOf(0) }
    var swipeLabelThemeTab by remember { mutableIntStateOf(0) }
    var appearanceThemeTab by remember { mutableIntStateOf(0) }
    var settingsPage by remember { mutableIntStateOf(0) }
    var selectedSettingsPage by remember { mutableIntStateOf(0) }
    var pageSwitchJob by remember { mutableStateOf<Job?>(null) }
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
    var swipeLabelOffsetX by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_OFFSET_X, ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_X))
    }
    var swipeLabelOffsetY by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y, ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_Y))
    }
    var swipeThreshold by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP))
    }
    var labelColorLight by remember {
        mutableStateOf(prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
    }
    var labelColorDark by remember {
        mutableStateOf(prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
    }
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
    var customLogoEnabled by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED))
    }
    var customLogoPath by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH)
    }
    var customLogoName by remember(appearanceResetToken) {
        mutableStateOf(prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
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
    var candidateFirstFollowBrand by remember(appearanceResetToken) {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, ActionConfig.DEFAULT_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND))
    }
    var showLauncherIcon by remember { mutableStateOf(prefs.getBoolean("show_launcher_icon", true)) }
    var debugText by remember { mutableStateOf(prefs.getString("debug_input", "") ?: "") }

    // 激活码状态
    val scope = rememberCoroutineScope()
    var isActivated by remember { mutableStateOf(ActivationManager.isActivated(context)) }
    var showActivationDialog by remember { mutableStateOf(false) }
    var activationLoading by remember { mutableStateOf(false) }
    var activationMessage by remember { mutableStateOf<String?>(null) }
    var activationInput by remember { mutableStateOf("") }
    var showResetAppearanceDialog by remember { mutableStateOf(false) }
    var showActivationInfoDialog by remember { mutableStateOf(false) }
    var pendingWallpaperTarget by remember { mutableStateOf(WallpaperTarget.MAIN) }
    var showLogoUrlDialog by remember { mutableStateOf(false) }
    var logoUrlInput by remember { mutableStateOf("") }
    var showWallpaperUrlDialog by remember { mutableStateOf(false) }
    var wallpaperUrlInput by remember { mutableStateOf("") }
    var wallpaperUrlTarget by remember { mutableStateOf(WallpaperTarget.MAIN) }
    var updatePrompt by remember { mutableStateOf<UpdateController.CheckResult?>(null) }
    var windowAppearanceExpanded by remember { mutableStateOf(true) }
    var backgroundAppearanceExpanded by remember { mutableStateOf(false) }
    var candidateAppearanceExpanded by remember { mutableStateOf(false) }
    var keyToolbarAppearanceExpanded by remember { mutableStateOf(false) }
    var logoFontAppearanceExpanded by remember { mutableStateOf(false) }
    var colorAppearanceExpanded by remember { mutableStateOf(false) }

    fun promptActivation() {
        activationMessage = "请先激活后再修改设置"
        showActivationDialog = true
    }

    fun requireActivated(): Boolean {
        if (isActivated) return true
        promptActivation()
        Toast.makeText(context, "请先激活后再修改设置", Toast.LENGTH_SHORT).show()
        return false
    }

    fun openUpdateUrl(updateInfo: UpdateController.UpdateInfo) {
        val url = updateInfo.downloadUrl.trim()
        if (url.isBlank()) {
            Toast.makeText(context, "更新链接为空", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, "无法打开更新链接", Toast.LENGTH_SHORT).show()
        }
    }

    fun bump(editor: SharedPreferences.Editor): SharedPreferences.Editor {
        val now = System.currentTimeMillis()
        val version = maxOf(now, prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, 0L) + 1L)
        return editor.putLong(ActionConfig.KEY_CONFIG_VERSION, version)
    }

    fun broadcast(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        ActionConfig.putConfigExtras(intent, prefs)
        ActionConfig.putPersonalizationExtras(intent, ActionConfig.personalizationPrefs(context))
        context.sendBroadcast(Intent(intent).setPackage(ActionConfig.TARGET_PACKAGE))
        context.sendBroadcast(intent)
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

    fun saveSettings(restartIme: Boolean = false) {
        if (!requireActivated()) return
        val saved = bump(
            prefs.edit()
                .putString("debug_input", debugText)
                .putBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, swipeLabelEnabled)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, swipeTextSize)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, swipeTextSizeQwerty)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, swipeTextSizeT9)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_OFFSET_X, swipeLabelOffsetX)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y, swipeLabelOffsetY)
                .putInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, swipeThreshold)
                .putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, labelColorLight)
                .putString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, labelColorDark)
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
                .putInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, backgroundColorCount.coerceIn(1, 3))
                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, backgroundGradientType.coerceIn(0, 3))
                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, backgroundGradientEffect.coerceIn(0, 4))
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED, wallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME, wallpaperName)
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, clipboardWallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, clipboardWallpaperName)
                .putBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, emojiWallpaperEnabled)
                .putString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, emojiWallpaperName)
                .putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, logoHideEnabled)
                .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, forcePLogoEnabled && !logoHideEnabled && !customLogoEnabled)
                .putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, !logoHideEnabled)
                .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, systemFontEnabled && !customFontEnabled)
                .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, customFontEnabled)
                .putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, customFontName)
                .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, customLogoEnabled)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, customLogoPath)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, customLogoName)
                .putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)
                .putBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, candidateFirstFollowBrand)
                .remove(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)
        ).commit()
        syncPersonalizationPrefs(context, prefs, appearanceEnabled, candidateFirstFollowBrand)
        ActionConfig.makePrefsReadable(context)
        broadcast(if (restartIme) ActionConfig.ACTION_RESTART_IME else ActionConfig.ACTION_RELOAD)
        feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  " +
            if (saved) {
                if (restartIme) "已保存并请求重载输入法" else "已保存并通知输入法刷新"
            } else {
                "保存失败"
            }
        Toast.makeText(context, feedback.substringAfter("  "), Toast.LENGTH_SHORT).show()
    }

    fun resetActions() {
        if (!requireActivated()) return
        val editor = prefs.edit()
        ActionConfig.DEFAULT_KEYS.forEach { key ->
            editor.putString(key[0], ActionConfig.defaultAction(key[0]))
        }
        bump(editor).commit()
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        actionResetToken++
        feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  已重置快捷操作"
    }

    fun saveAction(keyId: String, action: String) {
        if (!requireActivated()) return
        val saved = bump(prefs.edit().putString(keyId, action)).commit()
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  " +
            if (saved) "已保存快捷操作" else "保存失败"
    }

    fun resetSwipeLabels() {
        if (!requireActivated()) return
        swipeLabelEnabled = ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED
        swipeTextSize = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        swipeTextSizeQwerty = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        swipeTextSizeT9 = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        swipeLabelOffsetX = ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_X
        swipeLabelOffsetY = ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_Y
        labelColorLight = ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT
        labelColorDark = ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK
        saveSettings(false)
    }

    fun resetQwertyUpSymbols() {
        if (!requireActivated()) return
        val editor = prefs.edit()
        ActionConfig.DEFAULT_QWERTY_UP_SYMBOLS.forEach { item ->
            editor.putString(ActionConfig.qwertyUpSymbolKey(item[0]), item[1])
        }
        val saved = bump(editor).commit()
        ActionConfig.makePrefsReadable(context)
        broadcast(ActionConfig.ACTION_RELOAD)
        actionResetToken++
        feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  " +
            if (saved) "已重置上滑符号" else "保存失败"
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
        Toast.makeText(context, if (show) "图标已显示" else "图标已隐藏", Toast.LENGTH_SHORT).show()
    }

    fun refreshLocalStateFromPrefs() {
        swipeLabelEnabled = prefs.getBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED)
        swipeTextSize = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE)
        swipeTextSizeQwerty = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, swipeTextSize)
        swipeTextSizeT9 = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, swipeTextSize)
        swipeLabelOffsetX = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_OFFSET_X, ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_X)
        swipeLabelOffsetY = prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y, ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_Y)
        swipeThreshold = prefs.getInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
        labelColorLight = prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT
        labelColorDark = prefs.getString(ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK, ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK)
            ?: ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK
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
        forcePLogoEnabled = prefs.getBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED) && !logoHideEnabled
        customFontEnabled = prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED)
        systemFontEnabled = prefs.getBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED) && !customFontEnabled
        customFontName = prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME
        customLogoEnabled = prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED)
        customLogoPath = prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH
        customLogoName = prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME
        wallpaperEnabled = prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED)
        wallpaperName = prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_NAME
        clipboardWallpaperEnabled = prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED)
        clipboardWallpaperName = prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME
        emojiWallpaperEnabled = prefs.getBoolean(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED)
        emojiWallpaperName = prefs.getString(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_NAME, ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME) ?: ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME
        candidateFirstFollowBrand = prefs.getBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, ActionConfig.DEFAULT_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND)
        showLauncherIcon = prefs.getBoolean("show_launcher_icon", true)
        debugText = prefs.getString("debug_input", "") ?: ""
        actionResetToken++
        appearanceResetToken++
    }

    fun applyImportedConfig() {
        bump(prefs.edit()).commit()
        refreshLocalStateFromPrefs()
        val importedAppearance = readAppearanceEnabled(context, prefs)
        val importedFollowBrand = prefs.getBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, ActionConfig.DEFAULT_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND)
        syncPersonalizationPrefs(context, prefs, importedAppearance, importedFollowBrand)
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
            saveSettings(false)
            Toast.makeText(context, "已导入${target.title}壁纸：${copied.first}", Toast.LENGTH_SHORT).show()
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
        saveSettings(false)
    }

    val exportConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val ok = exportConfigToUri(context, uri)
        Toast.makeText(context, if (ok) "配置已导出" else "配置导出失败", Toast.LENGTH_SHORT).show()
    }

    val importConfigLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val ok = importConfigFromUri(context, uri)
        if (ok) {
            applyImportedConfig()
        }
        Toast.makeText(context, if (ok) "配置已导入并应用" else "配置导入失败", Toast.LENGTH_SHORT).show()
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val copied = copyCustomFontToInternalStorage(context, uri)
        if (copied == null) {
            Toast.makeText(context, "字体文件导入失败", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        customFontName = copied.first
        customFontEnabled = true
        systemFontEnabled = false
        val saved = prefs.edit()
            .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, true)
            .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, false)
            .putString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, copied.second)
            .putString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, copied.first)
            .commit()
        if (saved) {
            saveSettings(true)
            Toast.makeText(context, "已导入字体：${copied.first}", Toast.LENGTH_SHORT).show()
        }
    }


    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val target = pendingWallpaperTarget
        val copied = copyWallpaperToInternalStorage(context, uri, target)
        if (copied == null) {
            Toast.makeText(context, "壁纸导入失败", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        applyWallpaperImport(target, copied)
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (!requireActivated()) return@rememberLauncherForActivityResult
        val copied = copyToolbarLogoToInternalStorage(context, uri)
        if (copied == null) {
            Toast.makeText(context, "Logo 导入失败", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        customLogoName = copied.first
        customLogoPath = copied.second
        customLogoEnabled = true
        forcePLogoEnabled = false
        val saved = prefs.edit()
            .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, true)
            .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, false)
            .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, copied.second)
            .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, copied.first)
            .commit()
        if (saved) {
            saveSettings(false)
            Toast.makeText(context, "已导入 Logo：${copied.first}", Toast.LENGTH_SHORT).show()
        }
    }

    fun importLogoFromUrl(url: String) {
        if (!requireActivated()) return
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                copyToolbarLogoFromUrl(context, url)
            }
            if (copied == null) {
                Toast.makeText(context, "Logo URL 导入失败", Toast.LENGTH_SHORT).show()
                return@launch
            }
            customLogoName = copied.first
            customLogoPath = copied.second
            customLogoEnabled = true
            forcePLogoEnabled = false
            val saved = prefs.edit()
                .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, true)
                .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, false)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, copied.second)
                .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, copied.first)
                .commit()
            if (saved) {
                saveSettings(false)
                Toast.makeText(context, "已导入 Logo：${copied.first}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun importWallpaperFromUrl(target: WallpaperTarget, url: String) {
        if (!requireActivated()) return
        scope.launch {
            val copied = withContext(Dispatchers.IO) {
                copyWallpaperFromUrl(context, url, target)
            }
            if (copied == null) {
                Toast.makeText(context, "${target.title}壁纸 URL 导入失败", Toast.LENGTH_SHORT).show()
                return@launch
            }
            applyWallpaperImport(target, copied)
        }
    }

    LaunchedEffect(Unit) {
        val wasActivated = ActivationManager.isActivated(context)
        activationLoading = true
        val result = if (wasActivated) {
            ActivationManager.verifyStoredActivation(context, force = true)
        } else {
            ActivationManager.autoActivateByDeviceId(context)
        }
        activationLoading = false
        when (result) {
            is ActivationManager.ActivationResult.Success -> {
                isActivated = ActivationManager.isActivated(context)
                ActivationService.makePrefsReadable(context)
                ActivationService.syncActivationToHookConfig(context, isActivated)
                broadcast(ActionConfig.ACTION_RELOAD)
                if (!wasActivated || result.message != "已激活") {
                    feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  ${result.message}"
                }
            }
            is ActivationManager.ActivationResult.Invalid -> {
                isActivated = false
                ActivationService.syncActivationToHookConfig(context, false)
                broadcast(ActionConfig.ACTION_RELOAD)
                if (wasActivated) {
                    activationMessage = "❌ ${result.message}"
                    feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  ${result.message}"
                }
            }
            is ActivationManager.ActivationResult.InvalidFormat -> {
                isActivated = false
            }
            is ActivationManager.ActivationResult.Error -> {
                isActivated = false
                ActivationService.syncActivationToHookConfig(context, false)
                broadcast(ActionConfig.ACTION_RELOAD)
                if (wasActivated) {
                    activationMessage = "❌ ${result.message}"
                    feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  ${result.message}"
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        when (val result = UpdateController.checkForUpdate(context)) {
            is UpdateController.CheckResult.ForceUpdate,
            is UpdateController.CheckResult.OptionalUpdate -> updatePrompt = result
            else -> Unit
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
            shape = RoundedCornerShape(32.dp)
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
                    placeholder = { M3Text("https://example.com/wallpaper.jpg", colors.onSurfaceVariant, 14) }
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
            shape = RoundedCornerShape(32.dp)
        )
    }

    updatePrompt?.let { prompt ->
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val contentWidth = if (maxWidth >= 840.dp) 820.dp else maxWidth
        val listState = rememberLazyListState()
        val settingsPageLabels = listOf("快捷", "面板", "美化", "关于")
        val settingsBackdrop = rememberLayerBackdrop()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .layerBackdrop(settingsBackdrop)
                .width(contentWidth)
                .fillMaxHeight(),
            contentPadding = PaddingValues(top = 14.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Header(
                    colors = colors,
                    isActivated = isActivated,
                    feedback = feedback,
                    launcherIconVisible = showLauncherIcon,
                    onActivateClick = {
                        if (isActivated) {
                            showActivationInfoDialog = true
                        } else {
                            showActivationDialog = true
                        }
                    },
                    onToggleLauncherIcon = { setLauncherIconVisible(!showLauncherIcon) },
                    onApplyAndReload = { saveSettings(true) },
                    onResetActions = { resetActions() },
                    onResetSwipeLabels = { resetSwipeLabels() }
                )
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
            item {
                LockedSettingsGroup(locked = !isActivated, colors = colors, onLockedClick = ::promptActivation) {
                    Section("调试", colors) {
                        DebugField(
                            value = debugText,
                            onValueChange = {
                                if (requireActivated()) {
                                    debugText = it
                                    prefs.edit().putString("debug_input", it).commit()
                                }
                            },
                            colors = colors,
                            onSave = { saveSettings(false) }
                        )
                    }
                }
            }
            if (settingsPage in 0..2) {
                item {
                    LockedSettingsGroup(locked = !isActivated, colors = colors, onLockedClick = ::promptActivation) {
                        when (settingsPage) {
                            0 -> {
                Section("快捷下滑键位图", colors) {
                    val qwertyKeys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S2_") }
                    val t9Keys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S1_") }
                    val strokeKeys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S7_") }
                    SegmentedTabs(
                        labels = listOf("全键盘", "九键", "笔画"),
                        selectedIndex = actionKeyboardTab.coerceIn(0, 2),
                        colors = colors,
                        onSelect = { actionKeyboardTab = it }
                    )
                    M3Divider(colors)
                    when (actionKeyboardTab.coerceIn(0, 2)) {
                        0 -> ActionKeyboardMap(context, prefs, qwertyKeys, actionResetToken, colors, ::saveAction)
                        1 -> ActionKeyboardMap(context, prefs, t9Keys, actionResetToken, colors, ::saveAction)
                        else -> ActionKeyboardMap(context, prefs, strokeKeys, actionResetToken, colors, ::saveAction)
                    }
                    M3Divider(colors)
                    PreferenceRow("重置快捷下滑键位图", "恢复默认下滑动作映射", colors) {
                        resetActions()
                    }
                }
                Section("26键上滑符号", colors) {
                    M3Text(
                        "仅修改 26 个字母键，留空不覆盖。",
                        colors.onSurfaceVariant,
                        12,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        maxLines = 2
                    )
                    QwertyUpSymbolEditor(prefs, actionResetToken, colors) { keyId, symbol ->
                        if (!requireActivated()) return@QwertyUpSymbolEditor
                        val saved = bump(
                            prefs.edit().putString(
                                ActionConfig.qwertyUpSymbolKey(keyId),
                                ActionConfig.sanitizeQwertyUpSymbol(symbol)
                            )
                        ).commit()
                        ActionConfig.makePrefsReadable(context)
                        broadcast(ActionConfig.ACTION_RELOAD)
                        feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  " +
                            if (saved) "已保存上滑符号" else "保存失败"
                    }
                    M3Divider(colors)
                    PreferenceRow("重置上滑符号", "恢复 26 键默认上滑符号", colors) {
                        resetQwertyUpSymbols()
                    }
                }
                Section("快捷下滑键位图美化", colors) {
                    SwitchRow(
                        title = "下滑文本",
                        summary = "在按键底部显示当前快捷动作",
                        checked = swipeLabelEnabled,
                        colors = colors,
                        onCheckedChange = {
                            swipeLabelEnabled = it
                            saveSettings(false)
                        }
                    )
                    AnimatedVisibility(
                        visible = swipeLabelEnabled,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                    ) {
                        Column {
                            M3Divider(colors)
                            StepperRow("全键字号", "当前 ${swipeTextSizeQwerty}sp", swipeTextSizeQwerty, 1, 36, colors) {
                                swipeTextSizeQwerty = it
                                saveSettings(false)
                            }
                            M3Divider(colors)
                            StepperRow("九键字号", "当前 ${swipeTextSizeT9}sp", swipeTextSizeT9, 1, 36, colors) {
                                swipeTextSizeT9 = it
                                saveSettings(false)
                            }
                            M3Divider(colors)
                            StepperRow("文本左右偏移", "当前 ${swipeLabelOffsetX}dp", swipeLabelOffsetX, -40, 40, colors) {
                                swipeLabelOffsetX = it
                                saveSettings(false)
                            }
                            M3Divider(colors)
                            StepperRow("文本上下偏移", "当前 ${swipeLabelOffsetY}dp", swipeLabelOffsetY, -40, 40, colors) {
                                swipeLabelOffsetY = it
                                saveSettings(false)
                            }
                            M3Divider(colors)
                            SegmentedTabs(
                                labels = listOf("浅色", "深色"),
                                selectedIndex = swipeLabelThemeTab,
                                colors = colors,
                                onSelect = { swipeLabelThemeTab = it }
                            )
                            M3Divider(colors)
                            if (swipeLabelThemeTab == 0) {
                                TextInputRow("文本颜色", "浅色模式，例如 #D2181C22", labelColorLight, colors) {
                                    labelColorLight = it
                                    if (parseColorInt(it) != null) saveSettings(false)
                                }
                            } else {
                                TextInputRow("文本颜色", "深色模式，例如 #E6FFFFFF", labelColorDark, colors) {
                                    labelColorDark = it
                                    if (parseColorInt(it) != null) saveSettings(false)
                                }
                            }
                        }
                    }
                    M3Divider(colors)
                    PreferenceRow("重置美化设置", "恢复下滑文本显示、字号、偏移与颜色", colors) {
                        resetSwipeLabels()
                    }
                }
                            }
                            1 -> {
                Section("手势阈值", colors) {
                    StepperRow("快捷下滑阈值", "当前 ${swipeThreshold}dp", swipeThreshold, 20, 160, colors) {
                        swipeThreshold = it
                        saveSettings(false)
                    }
                }
                Section("面板行为", colors) {
                    SwitchPrefRow(
                        prefs,
                        ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED,
                        "剪贴板自动返回",
                        "点击一次剪贴板内容后回到主键盘",
                        actionResetToken,
                        colors
                    ) { saveSettings(false) }
                    M3Divider(colors)
                    SwitchPrefRow(
                        prefs,
                        ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
                        "剪贴板粘贴置顶",
                        "点击剪贴板内容粘贴后自动置顶",
                        actionResetToken,
                        colors
                    ) { saveSettings(false) }
                    M3Divider(colors)
                    SwitchPrefRow(
                        prefs,
                        ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED,
                        "表情自动返回",
                        "点击一次表情后回到主键盘",
                        actionResetToken,
                        colors
                    ) { saveSettings(false) }
                }
                Section("震动设置", colors) {
                    SwitchRow(
                        title = "自定义震动",
                        summary = "接管按键按下/抬起震动，可分别设置风格",
                        checked = hapticEnabled,
                        colors = colors,
                        onCheckedChange = {
                            hapticEnabled = it
                            saveSettings(true)
                        }
                    )
                    AnimatedVisibility(
                        visible = hapticEnabled,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                    ) {
                        Column {
                            M3Divider(colors)
                            HapticModeRow("按下震动", hapticDownMode, colors) {
                                hapticDownMode = it
                                saveSettings(false)
                            }
                            if (hapticDownMode == 1) {
                                M3Divider(colors)
                                HapticSystemStyleRow("按下系统风格", hapticDownSystemStyle, colors) {
                                    hapticDownSystemStyle = it
                                    saveSettings(false)
                                }
                            } else if (hapticDownMode == 2) {
                                M3Divider(colors)
                                StepperRow("按下时长", "当前 ${hapticDownDurationMs}ms", hapticDownDurationMs, 1, 200, colors) {
                                    hapticDownDurationMs = it
                                    saveSettings(false)
                                }
                                M3Divider(colors)
                                SliderRow("按下强度", "当前 ${hapticDownStrength}/255", hapticDownStrength, 1, 255, colors, onValueChange = {
                                    hapticDownStrength = it
                                }, onDragEnd = {
                                    saveSettings(false)
                                })
                            }
                            M3Divider(colors)
                            HapticModeRow("抬起震动", hapticUpMode, colors) {
                                hapticUpMode = it
                                saveSettings(false)
                            }
                            if (hapticUpMode == 1) {
                                M3Divider(colors)
                                HapticSystemStyleRow("抬起系统风格", hapticUpSystemStyle, colors) {
                                    hapticUpSystemStyle = it
                                    saveSettings(false)
                                }
                            } else if (hapticUpMode == 2) {
                                M3Divider(colors)
                                StepperRow("抬起时长", "当前 ${hapticUpDurationMs}ms", hapticUpDurationMs, 1, 200, colors) {
                                    hapticUpDurationMs = it
                                    saveSettings(false)
                                }
                                M3Divider(colors)
                                StepperRow("抬起强度", "当前 ${hapticUpStrength}/255", hapticUpStrength, 1, 255, colors) {
                                    hapticUpStrength = it
                                    saveSettings(false)
                                }
                            }
                            M3Divider(colors)
                            PreferenceRow("重置震动设置", "恢复默认按下/抬起震动参数", colors) {
                                resetHaptics()
                            }
                        }
                    }
                }
                            }
                            2 -> {
                Section("美化设置", colors) {
                    SwitchRow(
                        title = "美化功能总开关",
                        summary = "控制随包美化 Hook 是否启用",
                        checked = appearanceEnabled,
                        colors = colors,
                        onCheckedChange = {
                            appearanceEnabled = it
                            saveSettings(true)
                        }
                    )
                    AnimatedVisibility(
                        visible = appearanceEnabled,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                    ) {
                        Column {
                            ExpandableSettingsGroup(
                                title = "窗口背景",
                                summary = "模糊、高光、键盘外轮廓",
                                expanded = windowAppearanceExpanded,
                                colors = colors,
                                onToggle = { windowAppearanceExpanded = !windowAppearanceExpanded }
                            ) {
                                M3Divider(colors)
                                SwitchPrefRow(
                                    prefs = prefs,
                                    key = ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED,
                                    title = "背景模糊",
                                    summary = "模糊键盘背景与底栏",
                                    resetToken = appearanceResetToken,
                                    colors = colors,
                                    onChanged = { saveSettings(true) }
                                )
                                M3Divider(colors)
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, "模糊半径", "", 0, 100, appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                SwitchPrefRow(
                                    prefs = prefs,
                                    key = ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED,
                                    title = "边缘高光",
                                    summary = "绘制键盘轮廓高光",
                                    resetToken = appearanceResetToken,
                                    colors = colors,
                                    onChanged = { saveSettings(true) }
                                )
                                M3Divider(colors)
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY, "高光强度", "", 0, 200, appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, "键盘背景圆角", "dp", 0, 56, appearanceResetToken, colors) { saveSettings(false) }
                            }
                            ExpandableSettingsGroup(
                                title = "候选栏",
                                summary = "首选词背景、拼音栏间距",
                                expanded = candidateAppearanceExpanded,
                                colors = colors,
                                onToggle = { candidateAppearanceExpanded = !candidateAppearanceExpanded }
                            ) {
                            M3Divider(colors)
                            SegmentedTabs(
                                labels = listOf("浅色", "深色"),
                                selectedIndex = appearanceThemeTab,
                                colors = colors,
                                onSelect = { appearanceThemeTab = it }
                            )
                            M3Divider(colors)
                            if (appearanceThemeTab == 0) {
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT, "浅色首选词背景不透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT, "浅色首选词背景", appearanceResetToken, colors) { saveSettings(false) }
                            } else {
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK, "深色首选词背景不透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK, "深色首选词背景", appearanceResetToken, colors) { saveSettings(false) }
                            }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_CORNER, "首选词背景圆角", "dp", 0, 60, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, "首选词背景左边距", "dp", 0, 64, appearanceResetToken, colors) { saveSettings(false) }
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
                            ) { saveSettings(false) }
                            }
                            ExpandableSettingsGroup(
                                title = "按键与工具栏",
                                summary = "键帽圆角、按键与工具栏透明度",
                                expanded = keyToolbarAppearanceExpanded,
                                colors = colors,
                                onToggle = { keyToolbarAppearanceExpanded = !keyToolbarAppearanceExpanded }
                            ) {
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_KEY_CORNER_RADIUS, "按键圆角", "dp", 0, 60, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_KEY_BG_ALPHA, "按键背景不透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, "工具栏图标背景不透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                            }
                            ExpandableSettingsGroup(
                                title = "Logo 与字体",
                                summary = "无标、P 标、自定义 Logo 与字体",
                                expanded = logoFontAppearanceExpanded,
                                colors = colors,
                                onToggle = { logoFontAppearanceExpanded = !logoFontAppearanceExpanded }
                            ) {
                            M3Divider(colors)
                            SwitchRow(
                                title = "无标模式",
                                summary = "隐藏工具栏 Logo",
                                checked = logoHideEnabled,
                                colors = colors,
                                onCheckedChange = { enabled ->
                                    logoHideEnabled = enabled
                                    if (enabled) forcePLogoEnabled = false
                                    prefs.edit()
                                        .putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, enabled)
                                        .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, if (enabled) false else forcePLogoEnabled)
                                        .putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, !enabled)
                                        .commit()
                                    saveSettings(false)
                                }
                            )
                            M3Divider(colors)
                            SwitchRow(
                                title = "P 标模式",
                                summary = "无自定义 Logo 时显示 P 标",
                                checked = forcePLogoEnabled,
                                colors = colors,
                                onCheckedChange = { enabled ->
                                    forcePLogoEnabled = enabled
                                    if (enabled) logoHideEnabled = false
                                    if (enabled) customLogoEnabled = false
                                    prefs.edit()
                                        .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, enabled)
                                        .putBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, if (enabled) false else logoHideEnabled)
                                        .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, if (enabled) false else customLogoEnabled)
                                        .putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, if (enabled) true else !logoHideEnabled)
                                        .commit()
                                    saveSettings(false)
                                }
                            )
                            M3Divider(colors)
                            SwitchRow(
                                title = "自定义工具栏 Logo",
                                summary = if (customLogoEnabled) "当前：$customLogoName" else "支持图片、GIF",
                                checked = customLogoEnabled,
                                colors = colors,
                                onCheckedChange = { enabled ->
                                    customLogoEnabled = enabled
                                    if (enabled) forcePLogoEnabled = false
                                    prefs.edit()
                                        .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, enabled)
                                        .putBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, if (enabled) false else forcePLogoEnabled)
                                        .commit()
                                    saveSettings(false)
                                }
                            )
                            M3Divider(colors)
                            PairedPreferenceRow(
                                firstTitle = "选择 Logo 文件",
                                firstSummary = "导入本地图片或 GIF",
                                secondTitle = "从 URL 导入 Logo",
                                secondSummary = "粘贴图片或 GIF 链接",
                                colors = colors,
                                onFirstClick = {
                                    if (requireActivated()) {
                                        logoPickerLauncher.launch(arrayOf("image/*", "application/octet-stream"))
                                    }
                                },
                                onSecondClick = {
                                    if (requireActivated()) {
                                        logoUrlInput = ""
                                        showLogoUrlDialog = true
                                    }
                                }
                            )
                            if (customLogoPath.isNotBlank() || customLogoEnabled) {
                                M3Divider(colors)
                                PreferenceRow("清除自定义 Logo", "恢复原 Logo / P 标逻辑", colors) {
                                    customLogoEnabled = false
                                    customLogoPath = ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH
                                    customLogoName = ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME
                                    prefs.edit()
                                        .putBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, false)
                                        .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH)
                                        .putString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
                                        .commit()
                                    saveSettings(false)
                                }
                            }
                            M3Divider(colors)
                            SwitchRow(
                                title = "系统字体",
                                summary = "使用系统默认字体",
                                checked = systemFontEnabled,
                                colors = colors,
                                onCheckedChange = { enabled ->
                                    systemFontEnabled = enabled
                                    if (enabled) customFontEnabled = false
                                    prefs.edit()
                                        .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, enabled)
                                        .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, if (enabled) false else customFontEnabled)
                                        .commit()
                                    saveSettings(true)
                                }
                            )
                            M3Divider(colors)
                            SwitchRow(
                                title = "自定义字体",
                                summary = if (customFontEnabled) "当前：$customFontName" else "导入 ttf/otf 文件",
                                checked = customFontEnabled,
                                colors = colors,
                                onCheckedChange = { enabled ->
                                    customFontEnabled = enabled
                                    if (enabled) systemFontEnabled = false
                                    prefs.edit()
                                        .putBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, enabled)
                                        .putBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, if (enabled) false else systemFontEnabled)
                                        .commit()
                                    saveSettings(true)
                                }
                            )
                            M3Divider(colors)
                            PreferenceRow("选择字体文件", "选择 .ttf/.otf 文件", colors) {
                                if (requireActivated()) {
                                    fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                                }
                            }
                            }
                            ExpandableSettingsGroup(
                                title = "键盘背景",
                                summary = "壁纸、纯色、渐变",
                                expanded = backgroundAppearanceExpanded,
                                colors = colors,
                                onToggle = { backgroundAppearanceExpanded = !backgroundAppearanceExpanded }
                            ) {
                            M3Divider(colors)
                            ColorPrefRow(prefs, ActionConfig.KEY_UI_BRAND_COLOR, "品牌色", appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            WallpaperTarget.values().forEach { target ->
                                val enabled = wallpaperEnabledFor(target)
                                val currentName = wallpaperNameFor(target)
                                SwitchRow(
                                    title = "${target.title}壁纸",
                                    summary = if (enabled) "当前：$currentName" else "用于${target.title}背景",
                                    checked = enabled,
                                    colors = colors,
                                    onCheckedChange = { checked ->
                                        setWallpaperLocalState(target, checked, currentName)
                                        prefs.edit()
                                            .putBoolean(target.enabledKey, checked)
                                            .commit()
                                        saveSettings(false)
                                    }
                                )
                                M3Divider(colors)
                                PairedPreferenceRow(
                                    firstTitle = "选择${target.title}壁纸",
                                    firstSummary = "导入本地图片或 GIF",
                                    secondTitle = "从 URL 导入${target.title}壁纸",
                                    secondSummary = "粘贴图片或 GIF 链接",
                                    colors = colors,
                                    onFirstClick = {
                                        if (requireActivated()) {
                                            pendingWallpaperTarget = target
                                            wallpaperPickerLauncher.launch(arrayOf("image/*"))
                                        }
                                    },
                                    onSecondClick = {
                                        if (requireActivated()) {
                                            wallpaperUrlTarget = target
                                            wallpaperUrlInput = ""
                                            showWallpaperUrlDialog = true
                                        }
                                    }
                                )
                                if (enabled) {
                                    M3Divider(colors)
                                    PreferenceRow("清除${target.title}壁纸", "恢复颜色或渐变", colors) {
                                        clearWallpaper(target)
                                    }
                                }
                                M3Divider(colors)
                            }
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_WALLPAPER_ALPHA, "壁纸不透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SegmentedPreferenceRow(
                                title = "颜色数量",
                                summary = "当前：${backgroundColorCount} 色",
                                labels = listOf("单色", "双色", "三色"),
                                selectedIndex = backgroundColorCount - 1,
                                colors = colors,
                                onSelect = { index ->
                                    backgroundColorCount = index + 1
                                    prefs.edit().putInt(ActionConfig.KEY_UI_BG_COLOR_COUNT, backgroundColorCount).commit()
                                    saveSettings(false)
                                }
                            )
                            if (backgroundColorCount >= 2) {
                                M3Divider(colors)
                                val gradientEffectLabels = listOf("线性", "径向", "对称", "角度", "菱形")
                                PreferenceRow("渐变效果", gradientEffectLabels[backgroundGradientEffect.coerceIn(0, 4)], colors)
                                SegmentedTabs(
                                    labels = gradientEffectLabels,
                                    selectedIndex = backgroundGradientEffect.coerceIn(0, 4),
                                    colors = colors,
                                    onSelect = { index ->
                                        backgroundGradientEffect = index
                                        prefs.edit().putInt(ActionConfig.KEY_UI_BG_GRADIENT_EFFECT, index).commit()
                                        saveSettings(false)
                                    }
                                )
                                if (backgroundGradientEffect == 0 || backgroundGradientEffect == 2) {
                                    M3Divider(colors)
                                    PreferenceRow("渐变方向", gradientDirectionLabels[backgroundGradientType.coerceIn(0, 3)], colors)
                                    SegmentedTabs(
                                        labels = listOf("↓", "→", "↘", "↗"),
                                        selectedIndex = backgroundGradientType.coerceIn(0, 3),
                                        colors = colors,
                                        onSelect = { index ->
                                            backgroundGradientType = index
                                            val angle = angleForGradientDirection(index)
                                            prefs.edit()
                                                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_TYPE, index)
                                                .putInt(ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, angle)
                                                .commit()
                                            saveSettings(false)
                                            appearanceResetToken++
                                        }
                                    )
                                    M3Divider(colors)
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, "渐变角度", "°", 0, 360, appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundGradientEffect == 1 || backgroundGradientEffect == 3 || backgroundGradientEffect == 4) {
                                    M3Divider(colors)
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_GRADIENT_CENTER_X, "中心 X", "%", 0, 100, appearanceResetToken, colors) { saveSettings(false) }
                                    M3Divider(colors)
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_GRADIENT_CENTER_Y, "中心 Y", "%", 0, 100, appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundGradientEffect == 1 || backgroundGradientEffect == 4) {
                                    M3Divider(colors)
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_GRADIENT_RADIUS, "渐变半径", "%", 20, 200, appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundGradientEffect == 2 || backgroundGradientEffect == 4 || (backgroundGradientEffect == 1 && backgroundColorCount >= 3)) {
                                    M3Divider(colors)
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_GRADIENT_BALANCE, "过渡位置", "%", 5, 95, appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundGradientEffect == 3) {
                                    M3Divider(colors)
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_BG_GRADIENT_ANGLE, "起始角度", "°", 0, 360, appearanceResetToken, colors) { saveSettings(false) }
                                }
                            }
                            }
                            ExpandableSettingsGroup(
                                title = "颜色细调",
                                summary = "浅色/深色键帽、文字与边框",
                                expanded = colorAppearanceExpanded,
                                colors = colors,
                                onToggle = { colorAppearanceExpanded = !colorAppearanceExpanded }
                            ) {
                            M3Divider(colors)
                            SegmentedTabs(
                                labels = listOf("浅色", "深色"),
                                selectedIndex = appearanceThemeTab,
                                colors = colors,
                                onSelect = { appearanceThemeTab = it }
                            )
                            M3Divider(colors)
                            if (appearanceThemeTab == 0) {
                                if (backgroundColorCount == 1) {
                                    BackgroundColorPrefRow(
                                        prefs = prefs,
                                        colorKey = ActionConfig.KEY_UI_LIGHT_BG_COLOR,
                                        alphaKey = ActionConfig.KEY_UI_LIGHT_BG_ALPHA,
                                        title = "浅色键盘背景",
                                        resetToken = appearanceResetToken,
                                        colors = colors
                                    ) { saveSettings(false) }
                                } else {
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_BG_ALPHA, "键盘背景透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_BG_COLOR, "背景颜色 1", appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundColorCount >= 2) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_BG_COLOR_2, "背景颜色 2", appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundColorCount >= 3) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_BG_COLOR_3, "背景颜色 3", appearanceResetToken, colors) { saveSettings(false) }
                                }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, "候选词颜色", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_COLOR, "普通键背景", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, "功能键背景", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, "发送键背景", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, "按键边框", appearanceResetToken, colors) { saveSettings(false) }
                            } else {
                                if (backgroundColorCount == 1) {
                                    BackgroundColorPrefRow(
                                        prefs = prefs,
                                        colorKey = ActionConfig.KEY_UI_DARK_BG_COLOR,
                                        alphaKey = ActionConfig.KEY_UI_DARK_BG_ALPHA,
                                        title = "深色键盘背景",
                                        resetToken = appearanceResetToken,
                                        colors = colors
                                    ) { saveSettings(false) }
                                } else {
                                    SliderPrefRow(prefs, ActionConfig.KEY_UI_DARK_BG_ALPHA, "键盘背景透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_BG_COLOR, "背景颜色 1", appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundColorCount >= 2) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_BG_COLOR_2, "背景颜色 2", appearanceResetToken, colors) { saveSettings(false) }
                                }
                                if (backgroundColorCount >= 3) {
                                    M3Divider(colors)
                                    ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_BG_COLOR_3, "背景颜色 3", appearanceResetToken, colors) { saveSettings(false) }
                                }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, "候选词颜色", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_COLOR, "普通键背景", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, "功能键背景", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, "发送键背景", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, "按键边框", appearanceResetToken, colors) { saveSettings(false) }
                            }
                        }
                    }
                    if (appearanceEnabled) {
                        M3Divider(colors)
                        PreferenceRow("重置美化设置", "恢复圆角、颜色与 Logo 默认值", colors) {
                            showResetAppearanceDialog = true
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
                Section("关于", colors) {
                    ContributorCard(colors) { url ->
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                M3Divider(colors)
                PairedPreferenceRow(
                    firstTitle = "导出配置",
                    firstSummary = "备份/分享 JSON 方案",
                    secondTitle = "导入配置",
                    secondSummary = "选择 JSON 方案应用",
                    colors = colors,
                    onFirstClick = {
                        if (requireActivated()) {
                            val name = "WeTyper方案_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.json"
                            exportConfigLauncher.launch(name)
                        }
                    },
                    onSecondClick = {
                        if (requireActivated()) {
                            importConfigLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                        }
                    }
                )
                M3Divider(colors)
                Row(modifier = Modifier.fillMaxWidth()) {
                    ContactLinkTile(
                        title = "Telegram",
                        summary = "频道/群组",
                        iconRes = R.drawable.ic_telegram,
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    ) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/+l2kd07Hxy7s1Nzg1")))
                    }
                    ContactLinkTile(
                        title = "Q 群",
                        summary = "交流群",
                        iconRes = R.drawable.ic_qq,
                        colors = colors,
                        modifier = Modifier.weight(1f)
                    ) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://qm.qq.com/q/yFssFOHNeM")))
                    }
                }
                Spacer(Modifier.navigationBarsPadding())
            }
        }
        }
        }
        FloatingSettingsBottomBar(
            labels = settingsPageLabels,
            selectedIndex = selectedSettingsPage.coerceIn(0, settingsPageLabels.lastIndex),
            colors = colors,
            backdrop = settingsBackdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .width(if (maxWidth >= 520.dp) 480.dp else maxWidth - 32.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
            onSelect = { index ->
                val page = index.coerceIn(0, settingsPageLabels.lastIndex)
                selectedSettingsPage = page
                pageSwitchJob?.cancel()
                if (settingsPage != page) {
                    pageSwitchJob = scope.launch {
                        withFrameNanos { }
                        settingsPage = page
                        if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
                            withFrameNanos { }
                            listState.scrollToItem(0)
                        }
                    }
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
                candidateFirstFollowBrand = ActionConfig.DEFAULT_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND
                appearanceResetToken++
                saveSettings(false)
            }
        )
    }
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
                text = "重置美化设置",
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
        shape = RoundedCornerShape(32.dp)
    )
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
                shape = RoundedCornerShape(24.dp)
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
        shape = RoundedCornerShape(32.dp)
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
        shape = RoundedCornerShape(32.dp)
    )
}

@Composable
private fun Header(
    colors: M3Palette,
    isActivated: Boolean,
    feedback: String,
    launcherIconVisible: Boolean,
    onActivateClick: () -> Unit,
    onToggleLauncherIcon: () -> Unit,
    onApplyAndReload: () -> Unit,
    onResetActions: () -> Unit,
    onResetSwipeLabels: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.icon),
                contentDescription = "模块图标",
                modifier = Modifier.size(42.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                M3Text("WeTyper", colors.onSurface, 22, FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                ActivationChip(isActivated, colors, onActivateClick)
            }
            Box {
                TonalIconButton("⋮", colors) { menuOpen = true }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    modifier = Modifier.width(278.dp),
                    containerColor = colors.surface
                ) {
                    ModuleOverflowMenu(
                        colors = colors,
                        launcherIconVisible = launcherIconVisible,
                        feedback = feedback,
                        onToggleLauncherIcon = {
                            menuOpen = false
                            onToggleLauncherIcon()
                        },
                        onApplyAndReload = {
                            menuOpen = false
                            onApplyAndReload()
                        },
                        onResetActions = {
                            menuOpen = false
                            onResetActions()
                        },
                        onResetSwipeLabels = {
                            menuOpen = false
                            onResetSwipeLabels()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleOverflowMenu(
    colors: M3Palette,
    launcherIconVisible: Boolean,
    feedback: String,
    onToggleLauncherIcon: () -> Unit,
    onApplyAndReload: () -> Unit,
    onResetActions: () -> Unit,
    onResetSwipeLabels: () -> Unit
) {
    Column(
        modifier = Modifier
            .padding(vertical = 6.dp)
    ) {
        ModuleMenuItem(
            title = "显示桌面图标",
            summary = if (launcherIconVisible) "当前：显示" else "当前：隐藏",
            trailing = if (launcherIconVisible) "开" else "关",
            colors = colors,
            onClick = onToggleLauncherIcon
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
            title = "重置快捷操作",
            summary = "恢复默认下滑动作映射",
            trailing = "重置",
            colors = colors,
            onClick = onResetActions
        )
        M3Divider(colors)
        ModuleMenuItem(
            title = "重置下滑显示",
            summary = "恢复下滑文本显示和字号",
            trailing = "重置",
            colors = colors,
            onClick = onResetSwipeLabels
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
private fun SegmentedTabs(
    labels: List<String>,
    selectedIndex: Int,
    colors: M3Palette,
    onSelect: (Int) -> Unit
) {
    ToolboxItemSurface(colors = colors, soft = true) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            labels.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedIndex == index,
                    onClick = { onSelect(index) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = labels.size),
                    label = {
                        M3Text(
                            text = label,
                            color = if (selectedIndex == index) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            sizeSp = if (labels.size >= 5) 12 else 14,
                            weight = if (selectedIndex == index) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun FloatingSettingsBottomBar(
    labels: List<String>,
    selectedIndex: Int,
    colors: M3Palette,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    if (labels.isEmpty()) return
    val isLightTheme = colors.surface.luminance() >= 0.5f
    val contentColor = if (isLightTheme) Color.Black else Color.White
    val selectedContentColor = if (isLightTheme) Color(0xFF007AFF) else Color(0xFF4DA3FF)
    val containerColor = if (isLightTheme) {
        Color(0xFFFAFAFA).copy(alpha = 0.50f)
    } else {
        Color(0xFF121212).copy(alpha = 0.54f)
    }
    val clampedSelectedIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val tabsBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier = modifier.height(64.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val tabWidth = with(density) {
            ((constraints.maxWidth.toFloat() - 8.dp.toPx()) / labels.size)
                .coerceAtLeast(1f)
        }
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val fraction = (offsetAnimation.value / maxWidthPx).coerceIn(-1f, 1f)
                with(density) {
                    4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                }
            }
        }

        var currentIndex by remember(labels.size) { mutableIntStateOf(clampedSelectedIndex) }
        val dampedDragAnimation = remember(animationScope, labels.size) {
            SettingsDampedDragAnimation(
                animationScope = animationScope,
                initialValue = clampedSelectedIndex.toFloat(),
                valueRange = 0f..labels.lastIndex.toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = {},
                onDragStopped = {
                    val targetIndex = targetValue.roundToInt().coerceIn(0, labels.lastIndex)
                    currentIndex = targetIndex
                    animateToValue(targetIndex.toFloat())
                    currentOnSelect(targetIndex)
                    animationScope.launch {
                        offsetAnimation.animateTo(
                            0f,
                            spring(1f, 300f, 0.5f)
                        )
                    }
                },
                onDrag = { _, dragAmount ->
                    dragTo(
                        targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f
                    )
                    animationScope.launch {
                        offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                    }
                }
            )
        }
        LaunchedEffect(clampedSelectedIndex, labels.size) {
            currentIndex = clampedSelectedIndex
            if (dampedDragAnimation.targetValue.roundToInt().coerceIn(0, labels.lastIndex) != clampedSelectedIndex) {
                dampedDragAnimation.animateToValue(clampedSelectedIndex.toFloat())
            }
        }

        fun selectTab(index: Int) {
            val targetIndex = index.coerceIn(0, labels.lastIndex)
            if (currentIndex == targetIndex && clampedSelectedIndex == targetIndex) return
            currentIndex = targetIndex
            dampedDragAnimation.animateToValue(targetIndex.toFloat())
            currentOnSelect(targetIndex)
        }

        val visualSelectedIndex = dampedDragAnimation.value
            .roundToInt()
            .coerceIn(0, labels.lastIndex)

        val interactiveHighlight = remember(animationScope) {
            SettingsInteractiveHighlight(animationScope)
        }

        Row(
            Modifier
                .graphicsLayer {
                    translationX = panelOffset
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        vibrancy()
                        blur(12.dp.toPx())
                        lens(
                            24.dp.toPx(),
                            36.dp.toPx(),
                            depthEffect = true
                        )
                    },
                    highlight = {
                        Highlight.Default.copy(alpha = 0.70f)
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 5.dp,
                            alpha = 0.16f
                        )
                    },
                    layerBlock = {
                        val progress = dampedDragAnimation.pressProgress
                        val scale = 1f + 16.dp.toPx() / size.width * progress
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .then(interactiveHighlight.modifier)
                .height(64.dp)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                val iconKind = settingsBottomTabIconKind(index, label)
                val contentAlpha = ((abs(dampedDragAnimation.value - index) - 0.58f) / 0.18f)
                    .coerceIn(0f, 1f)
                SettingsBottomTab(
                    selected = visualSelectedIndex == index,
                    iconKind = iconKind,
                    label = label,
                    contentAlpha = contentAlpha,
                    contentColor = contentColor,
                    selectedContentColor = selectedContentColor,
                    onClick = {
                        selectTab(index)
                    }
                )
            }
        }

        Row(
            Modifier
                .clearAndSetSemantics {}
                .alpha(0f)
                .layerBackdrop(tabsBackdrop)
                .graphicsLayer {
                    translationX = panelOffset
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        vibrancy()
                        blur(8.dp.toPx())
                        lens(
                            24.dp.toPx() * progress,
                            24.dp.toPx() * progress
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(alpha = progress)
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .then(interactiveHighlight.modifier)
                .height(56.dp)
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .graphicsLayer(colorFilter = ColorFilter.tint(selectedContentColor)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { index, label ->
                val iconKind = settingsBottomTabIconKind(index, label)
                SettingsBottomTabGhost(
                    selected = visualSelectedIndex == index,
                    iconKind = iconKind,
                    label = label,
                    contentColor = contentColor,
                    selectedContentColor = selectedContentColor
                )
            }
        }

        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) {
                            dampedDragAnimation.value * tabWidth + panelOffset
                        } else {
                            size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                        }
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { Capsule() },
                    effects = {
                        val progress = dampedDragAnimation.pressProgress
                        val glassProgress = 0.22f + 0.78f * progress
                        lens(
                            7.dp.toPx() + 7.dp.toPx() * glassProgress,
                            10.dp.toPx() + 9.dp.toPx() * glassProgress,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(alpha = 0.30f + 0.42f * progress)
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(alpha = 0.08f + 0.92f * progress)
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 2.dp + 6.dp * progress,
                            alpha = 0.10f + 0.90f * progress
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).coerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).coerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = dampedDragAnimation.pressProgress
                        drawRect(
                            if (isLightTheme) {
                                Color.White.copy(alpha = 0.16f)
                            } else {
                                Color.White.copy(alpha = 0.08f)
                            },
                            alpha = 1f - progress
                        )
                        drawRect(
                            if (isLightTheme) {
                                Color.Black.copy(alpha = 0.04f * progress)
                            } else {
                                Color.White.copy(alpha = 0.06f * progress)
                            }
                        )
                    }
                )
                .height(56.dp)
                .fillMaxWidth(1f / labels.size)
        )

        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) {
                            dampedDragAnimation.value * tabWidth + panelOffset
                        } else {
                            size.width - (dampedDragAnimation.value + 1f) * tabWidth + panelOffset
                        }
                }
                .then(interactiveHighlight.gestureModifier)
                .then(dampedDragAnimation.modifier)
                .height(56.dp)
                .fillMaxWidth(1f / labels.size)
        )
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
    onClick: () -> Unit
) {
    val baseColor = if (selected) selectedContentColor else contentColor.copy(alpha = 0.72f)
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
            color = color,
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

@Composable
private fun RowScope.SettingsBottomTabGhost(
    selected: Boolean,
    iconKind: SettingsBottomTabIconKind,
    label: String,
    contentColor: Color,
    selectedContentColor: Color
) {
    val color = if (selected) selectedContentColor else contentColor.copy(alpha = 0.72f)
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        SettingsBottomTabIcon(
            kind = iconKind,
            color = color,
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
        "美化" -> SettingsBottomTabIconKind.Appearance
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
    private val onDragStarted: SettingsDampedDragAnimation.(position: Offset) -> Unit,
    private val onDragStopped: SettingsDampedDragAnimation.() -> Unit,
    private val onDrag: SettingsDampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit
) {
    private val valueAnimationSpec = spring(1f, 1000f, visibilityThreshold)
    private val velocityAnimationSpec = spring(0.5f, 300f, visibilityThreshold * 10f)
    private val pressProgressAnimationSpec = spring(1f, 1000f, 0.001f)
    private val scaleXAnimationSpec = spring(0.6f, 250f, 0.001f)
    private val scaleYAnimationSpec = spring(0.7f, 250f, 0.001f)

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
        inspectSettingsDragGestures(
            onDragStart = { down ->
                onDragStarted(down.position)
                press()
            },
            onDragEnd = {
                onDragStopped()
                release()
            },
            onDragCancel = {
                onDragStopped()
                release()
            }
        ) { _, dragAmount ->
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
            withFrameNanos { }
            if (value != targetValue) {
                val threshold = (valueRange.endInclusive - valueRange.start) * 0.025f
                snapshotFlow { valueAnimation.value }
                    .filter { abs(it - valueAnimation.targetValue) < threshold }
                    .first()
            }
            launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
            launch { scaleXAnimation.animateTo(initialScale, scaleXAnimationSpec) }
            launch { scaleYAnimation.animateTo(initialScale, scaleYAnimationSpec) }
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
                valueAnimation.animateTo(targetValue, valueAnimationSpec) {
                    if (pressProgress > 0f) updateVelocity()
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
                    var showDialog by remember(keyId, resetToken) { mutableStateOf(false) }
                    var value by remember(keyId, resetToken) {
                        mutableStateOf(
                            prefs.getString(ActionConfig.qwertyUpSymbolKey(keyId), ActionConfig.defaultQwertyUpSymbol(keyId))
                                ?: ActionConfig.defaultQwertyUpSymbol(keyId)
                        )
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
                            M3Text(value.ifBlank { "-" }, colors.primary, 10, FontWeight.SemiBold, maxLines = 1)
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
                                    M3Text("最多 4 个字符；留空表示不覆盖", colors.onSurfaceVariant, 14)
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = input,
                                        onValueChange = { input = ActionConfig.sanitizeQwertyUpSymbol(it) },
                                        singleLine = true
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
                            shape = RoundedCornerShape(32.dp)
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
    BoxWithConstraints(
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
            .height(if (compact) 52.dp else 62.dp)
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
    AssistChip(
        onClick = onClick,
        label = {
            M3Text(
            text = if (isActivated) "已激活 ✓" else "未激活 · 点击激活",
            color = if (isActivated) colors.success else colors.error,
            sizeSp = 12,
            weight = FontWeight.Medium
        )
        }
    )
}

@Composable
private fun ContributorCard(colors: M3Palette, onOpenUrl: (String) -> Unit) {
    ToolboxItemSurface(colors = colors) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContributorProfile(
                title = "作者：小丞",
                githubUrl = "https://github.com/A-Kevin1217",
                coolapkUrl = "https://www.coolapk.com/u/672348",
                colors = colors,
                modifier = Modifier.weight(1f),
                onOpenUrl = onOpenUrl
            )
            Spacer(Modifier.width(12.dp))
            ContributorProfile(
                title = "协作：尘诺岚",
                githubUrl = null,
                coolapkUrl = "https://www.coolapk.com/u/34879510",
                colors = colors,
                modifier = Modifier.weight(1f),
                onOpenUrl = onOpenUrl
            )
        }
    }
}

@Composable
private fun ContributorProfile(
    title: String,
    githubUrl: String?,
    coolapkUrl: String,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onOpenUrl: (String) -> Unit
) {
    val githubIcon = if (colors.surface.luminance() < 0.5f) {
        R.drawable.ic_github_white
    } else {
        R.drawable.ic_github_black
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        M3Text(
            text = title,
            color = colors.onSurface,
            sizeSp = 15,
            weight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (githubUrl != null) {
                LogoLinkButton(
                    iconRes = githubIcon,
                    contentDescription = "GitHub",
                    colors = colors,
                    onClick = { onOpenUrl(githubUrl) }
                )
            }
            LogoLinkButton(
                iconRes = R.drawable.ic_coolapk_round,
                contentDescription = "酷安",
                colors = colors,
                onClick = { onOpenUrl(coolapkUrl) }
            )
        }
    }
}

@Composable
private fun LogoLinkButton(
    iconRes: Int,
    contentDescription: String,
    colors: M3Palette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant.copy(alpha = 0.48f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(25.dp)
        )
    }
}

@Composable
private fun ContactLinkRow(
    title: String,
    summary: String,
    iconRes: Int,
    colors: M3Palette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 1)
        }
        M3Text("›", colors.onSurfaceVariant, 24, FontWeight.Normal)
    }
}

@Composable
private fun ContactLinkTile(
    title: String,
    summary: String,
    iconRes: Int,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ToolboxItemSurface(
        colors = colors,
        modifier = modifier.defaultMinSize(minHeight = 76.dp),
        onClick = onClick
    ) {
        ListItem(
            leadingContent = {
                Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp)
                    )
                }
            },
            headlineContent = { M3Text(title, colors.onSurface, 15, FontWeight.Medium, maxLines = 1) },
            supportingContent = { M3Text(summary, colors.onSurfaceVariant, 12, maxLines = 1) },
            trailingContent = { M3Text("›", colors.primary, 20, FontWeight.Normal) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun Section(title: String, colors: M3Palette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        M3Text(
            text = title,
            color = colors.onSurfaceVariant,
            sizeSp = 13,
            weight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 24.dp, bottom = 8.dp)
        )
        Column(content = content)
    }
}

@Composable
private fun ExpandableSettingsGroup(
    title: String,
    summary: String,
    expanded: Boolean,
    colors: M3Palette,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.animateContentSize()
    ) {
        ToolboxItemSurface(colors = colors, soft = !expanded, onClick = onToggle) {
            ListItem(
                headlineContent = { M3Text(title, colors.onSurface, 16, FontWeight.SemiBold) },
                supportingContent = { M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 1) },
                trailingContent = {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (expanded) colors.primaryContainer.copy(alpha = 0.86f) else colors.surfaceVariant.copy(alpha = 0.56f),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        M3Text(
                            text = if (expanded) "收起" else "展开",
                            color = if (expanded) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            sizeSp = 12,
                            weight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            Column(
                modifier = Modifier.padding(bottom = 4.dp),
                content = content
            )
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
                    .clip(RoundedCornerShape(36.dp))
                    .background(colors.background.copy(alpha = 0.82f))
                    .clickable(onClick = onLockedClick),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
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
private fun ToolboxItemSurface(
    colors: M3Palette,
    modifier: Modifier = Modifier,
    soft: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)),
        shape = RoundedCornerShape(32.dp),
        color = if (soft) colors.surfaceVariant.copy(alpha = 0.30f) else colors.surfaceContainer,
        tonalElevation = if (soft) 0.dp else 1.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = if (soft) 0.08f else 0.12f)),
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
        shape = RoundedCornerShape(28.dp),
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
                shape = RoundedCornerShape(18.dp),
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
                shape = RoundedCornerShape(16.dp),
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
        HapticChoiceDialog(
            title = title,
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
        shape = RoundedCornerShape(32.dp)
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
        shape = RoundedCornerShape(32.dp)
    )
}

@Composable
private fun PreferenceRow(
    title: String,
    summary: String,
    colors: M3Palette,
    onClick: (() -> Unit)? = null
) {
    ToolboxItemSurface(colors = colors, onClick = onClick) {
        ListItem(
            headlineContent = { M3Text(title, colors.onSurface, 16, FontWeight.Medium) },
            supportingContent = { M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2) },
            trailingContent = {
                if (onClick != null) {
                    M3Text("›", colors.primary, 24, FontWeight.Normal)
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
private fun PairedPreferenceRow(
    firstTitle: String,
    firstSummary: String,
    secondTitle: String,
    secondSummary: String,
    colors: M3Palette,
    onFirstClick: () -> Unit,
    onSecondClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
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

@Composable
private fun CompactPreferenceTile(
    title: String,
    summary: String,
    colors: M3Palette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        tonalElevation = 1.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.12f))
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
@OptIn(ExperimentalMaterial3Api::class)
private fun SegmentedPreferenceRow(
    title: String,
    summary: String,
    labels: List<String>,
    selectedIndex: Int,
    colors: M3Palette,
    onSelect: (Int) -> Unit
) {
    ToolboxItemSurface(colors = colors) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2)
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                labels.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedIndex == index,
                        onClick = { onSelect(index) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = labels.size),
                        label = {
                            M3Text(
                                text = label,
                                color = if (selectedIndex == index) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                sizeSp = 14,
                                weight = if (selectedIndex == index) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    )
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
        ListItem(
            headlineContent = { M3Text(title, colors.onSurface, 16, FontWeight.Medium) },
            supportingContent = { M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2) },
            trailingContent = {
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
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
                        .clip(CircleShape)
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
                    prefs.edit().putInt(sliderKey, it).apply()
                },
                onInteractionEnd = onSliderChanged
            )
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
                    TonalIconButton("-", colors) { onValueChange((value - 1).coerceAtLeast(min)) }
                    Spacer(Modifier.width(8.dp))
                    TonalIconButton("+", colors) { onValueChange((value + 1).coerceAtMost(max)) }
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
    onValueChange: (String) -> Unit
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
                singleLine = true,
                textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                modifier = Modifier
                    .fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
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
    Column {
        SliderPrefRow(
            prefs = prefs,
            key = firstKey,
            title = firstTitle,
            unit = firstUnit,
            min = firstMin,
            max = firstMax,
            resetToken = resetToken,
            colors = colors,
            onChanged = onChanged
        )
        M3Divider(colors)
        SliderPrefRow(
            prefs = prefs,
            key = secondKey,
            title = secondTitle,
            unit = secondUnit,
            min = secondMin,
            max = secondMax,
            resetToken = resetToken,
            colors = colors,
            onChanged = onChanged
        )
    }
}

@Composable
private fun CompactSliderPrefCard(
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
    Surface(
        modifier = modifier.defaultMinSize(minHeight = 126.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        tonalElevation = 1.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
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
                    prefs.edit().putInt(key, it).apply()
                },
                onInteractionEnd = onChanged
            )
        }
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
            prefs.edit().putInt(key, it).apply()
        },
        onDragEnd = { onChanged() }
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
    onDragEnd: () -> Unit = {}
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
                        .clip(CircleShape)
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
                                    onDragEnd()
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
                onInteractionEnd = onDragEnd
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
    onInteractionEnd: () -> Unit
) {
    val range = (max - min).coerceAtLeast(1)
    val fraction = ((value - min).toFloat() / range).coerceIn(0f, 1f)
    var widthPx by remember { mutableIntStateOf(1) }
    val hapticView = LocalView.current
    val density = LocalDensity.current
    val thumbSize = 38.dp
    val thumbSizePx = with(density) { thumbSize.toPx() }
    val thumbHitSlopPx = with(density) { 12.dp.toPx() }
    val currentFraction by rememberUpdatedState(fraction)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnInteractionEnd by rememberUpdatedState(onInteractionEnd)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            // 指针输入不要把 fraction 作为 key：拖动时数值变化会触发重组，
            // 若 pointerInput 被重启，手指一离开按钮区域就会丢失后续事件，表现为“不灵敏”。
            .pointerInput(min, max, widthPx, thumbSizePx, thumbHitSlopPx) {
                fun valueForOffset(x: Float): Int =
                    (min + (x.coerceIn(0f, widthPx.toFloat()) / widthPx * range).roundToInt()).coerceIn(min, max)

                fun isInThumb(x: Float, y: Float): Boolean {
                    val travel = (widthPx - thumbSizePx).coerceAtLeast(1f)
                    val left = travel * currentFraction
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
                    fun emitValue(x: Float) {
                        val newValue = valueForOffset(x)
                        if (newValue == lastValue) return
                        currentOnValueChange(newValue)
                        changed = true
                        lastValue = newValue
                        val now = System.currentTimeMillis()
                        if (now - lastHapticMs >= 24L) {
                            performSliderTick(hapticView)
                            lastHapticMs = now
                        }
                    }

                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!isInThumb(down.position.x, down.position.y)) {
                        return@awaitEachGesture
                    }
                    down.consume()
                    emitValue(down.position.x)
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) break
                        emitValue(change.position.x)
                        change.consume()
                    }
                    if (changed) currentOnInteractionEnd()
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val trackHeight = 42.dp
        val tickCount = 24
        val inactiveTrack = colors.surfaceVariant.copy(alpha = 0.86f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(inactiveTrack)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceAtLeast(0.001f))
                .height(trackHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(activeColor)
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
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (active) colors.onPrimaryContainer else colors.onSurfaceVariant.copy(alpha = 0.36f))
                )
            }
        }
        Box(
            modifier = Modifier
                .offset(x = (maxWidth - thumbSize) * fraction)
                .size(thumbSize)
                .clip(GearThumbShape)
                .background(thumbColor)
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
    val alpha = AndroidColor.alpha(colorInt).coerceIn(0, 255)

    fun saveColor(newColor: Int, notify: Boolean) {
        colorInt = newColor
        value = formatColor(newColor)
        prefs.edit().putInt(key, newColor).apply()
        if (notify) onChanged()
    }

    fun colorWithAlpha(newAlpha: Int): Int =
        (newAlpha.coerceIn(0, 255) shl 24) or (colorInt and 0x00FFFFFF)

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
                    M3Text("颜色代码 + 透明度：$alpha/255", colors.onSurfaceVariant, 13, maxLines = 2)
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(colorInt))
                        .border(1.dp, colors.outline.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = value,
                onValueChange = {
                    value = it
                    parseColorInt(it)?.let { parsed -> saveColor(parsed, true) }
                },
                singleLine = true,
                textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                placeholder = { M3Text(formatColor(defaultIntForPref(key)), colors.onSurfaceVariant, 14) }
            )
            Spacer(Modifier.height(10.dp))
            UnifiedSliderTrack(
                value = alpha,
                min = 0,
                max = 255,
                colors = colors,
                onValueChange = { newAlpha -> saveColor(colorWithAlpha(newAlpha), false) },
                onInteractionEnd = onChanged
            )
        }
    }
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
    fun currentColor(): Int = prefs.getInt(colorKey, defaultIntForPref(colorKey))
    var colorInt by remember(colorKey, resetToken) { mutableIntStateOf(currentColor()) }
    var value by remember(colorKey, resetToken) { mutableStateOf(formatColor(colorInt)) }
    var alpha by remember(alphaKey, resetToken) {
        mutableIntStateOf(prefs.getInt(alphaKey, defaultIntForPref(alphaKey)).coerceIn(0, 255))
    }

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
                    M3Text("颜色代码 + 键盘背景透明度：$alpha/255", colors.onSurfaceVariant, 13, maxLines = 2)
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(withAlpha(colorInt, alpha)))
                        .border(1.dp, colors.outline.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = value,
                onValueChange = {
                    value = it
                    parseColorInt(it)?.let { parsed -> saveColor(parsed, true) }
                },
                singleLine = true,
                textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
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
                    prefs.edit().putInt(alphaKey, it).apply()
                },
                onInteractionEnd = onChanged
            )
        }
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
        ActionConfig.KEY_UI_KEY_CORNER_RADIUS -> ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS
        ActionConfig.KEY_UI_KEY_BG_ALPHA -> ActionConfig.DEFAULT_UI_KEY_BG_ALPHA
        ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN
        ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN -> ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN
        ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING -> ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING
        ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING -> ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_BOTTOM_PADDING
        ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY -> ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY
        ActionConfig.KEY_UI_BRAND_COLOR -> ActionConfig.DEFAULT_UI_BRAND_COLOR
        ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT
        ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK -> ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK
        ActionConfig.KEY_UI_LIGHT_KEY_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR
        ActionConfig.KEY_UI_DARK_KEY_COLOR -> ActionConfig.DEFAULT_UI_DARK_KEY_COLOR
        ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR
        ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR -> ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR
        ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR
        ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR -> ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR
        ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR
        ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR -> ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR
        else -> 0
    }

private fun defaultBooleanForPref(key: String): Boolean =
    when (key) {
        ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED -> ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
        ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED -> ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED
        ActionConfig.KEY_UI_LOGO_ENABLED -> ActionConfig.DEFAULT_UI_LOGO_ENABLED
        ActionConfig.KEY_UI_LOGO_HIDE_ENABLED -> ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED
        ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED -> ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED
        ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_ENABLED -> ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED
        ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED -> ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED
        ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED -> ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED
        ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED -> ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED
        ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED -> ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED
        ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED -> ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED
        ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED -> ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED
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

private fun parseColorInt(value: String): Int? =
    runCatching { android.graphics.Color.parseColor(value.trim()) }.getOrNull()

private fun formatColor(value: Int): String =
    if (AndroidColor.alpha(value) == 255) {
        "#%06X".format(value and 0x00FFFFFF)
    } else {
        "#%08X".format(value)
    }

private fun resetAppearance(prefs: SharedPreferences) {
    prefs.edit()
        .putBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)
        .putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, ActionConfig.DEFAULT_UI_BRAND_COLOR_DIRECT)
        .putBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, ActionConfig.DEFAULT_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND)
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
        .putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING)
        .remove(ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)
        .putInt(ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.DEFAULT_UI_BRAND_COLOR)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
        .putInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR)
        .commit()
}

private fun syncPersonalizationPrefs(
    context: Context,
    prefs: SharedPreferences,
    appearanceEnabled: Boolean,
    candidateFirstFollowBrand: Boolean
) {
    val blurEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED,
        ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
    )
    val edgeHighlightEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED,
        ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED
    )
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
    val keyBgAlpha = prefs.getInt(ActionConfig.KEY_UI_KEY_BG_ALPHA, ActionConfig.DEFAULT_UI_KEY_BG_ALPHA)
        .coerceIn(0, 255)
    val lightKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR), keyBgAlpha)
    val darkKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR), keyBgAlpha)
    val lightFunctionKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_LIGHT_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR), keyBgAlpha)
    val darkFunctionKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_DARK_FUNCTION_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_FUNCTION_KEY_COLOR), keyBgAlpha)
    val lightSendKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_LIGHT_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_SEND_KEY_COLOR), keyBgAlpha)
    val darkSendKeyColor = withAlpha(prefs.getInt(ActionConfig.KEY_UI_DARK_SEND_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_SEND_KEY_COLOR), keyBgAlpha)
    val lightKeyBorderColor = prefs.getInt(ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_BORDER_COLOR)
    val darkKeyBorderColor = prefs.getInt(ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_BORDER_COLOR)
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
    val blurRadius = if (blurEnabled) {
        prefs.getInt(ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS)
    } else {
        0
    }
    val saved = ActionConfig.personalizationPrefs(context).edit()
        .putBoolean("appearance_enabled", appearanceEnabled)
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
        .putInt("candidate_pinyin_left_margin_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN))
        .putInt("candidate_pinyin_top_padding_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING))
        .putInt("candidate_pinyin_bottom_padding_dp", ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_BOTTOM_PADDING)
        .putInt("toolbar_icon_bg_opacity", prefs.getInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY))
        .putBoolean("panel_hide_enabled", prefs.getBoolean(ActionConfig.KEY_UI_PANEL_HIDE_ENABLED, ActionConfig.DEFAULT_UI_PANEL_HIDE_ENABLED))
        .putBoolean("system_font_enabled", prefs.getBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED))
        .putBoolean("brand_color_direct", brandColorDirect)
        .putBoolean("candidate_first_color_follow_brand", candidateFirstFollowBrand)
        .putBoolean("logo_enabled", !prefs.getBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED))
        .putBoolean("logo_hide_enabled", prefs.getBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED))
        .putBoolean(
            "force_p_logo_enabled",
            prefs.getBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED) &&
                !prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED)
        )
        .putBoolean("custom_logo_enabled", prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_LOGO_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_ENABLED))
        .putString("custom_logo_path", prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_PATH, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH)
        .putString("custom_logo_name", prefs.getString(ActionConfig.KEY_UI_CUSTOM_LOGO_NAME, ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_LOGO_NAME)
        .putBoolean("custom_font_enabled", prefs.getBoolean(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED, ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED))
        .putString("custom_font_path", prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_PATH, ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH)
        .putString("custom_font_name", prefs.getString(ActionConfig.KEY_UI_CUSTOM_FONT_NAME, ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME) ?: ActionConfig.DEFAULT_UI_CUSTOM_FONT_NAME)
        .putBoolean("disable_hot_update", true)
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
        .putBoolean("key_opacity_migrated", true)
        .putInt("appearance_color_theme_color", brandColor)
        .putInt("candidate_color_light", candidateColorLight)
        .putInt("candidate_color_dark", candidateColorDark)
        .putInt("appearance_color_transparent_h6", lightKeyColor)
        .putInt("appearance_color_transparent_l0", darkKeyColor)
        .putInt("appearance_color_function_key_light", lightFunctionKeyColor)
        .putInt("appearance_color_function_key_dark", darkFunctionKeyColor)
        .putInt("appearance_color_send_key_light", lightSendKeyColor)
        .putInt("appearance_color_send_key_dark", darkSendKeyColor)
        .putInt("appearance_color_key_border_light", lightKeyBorderColor)
        .putInt("appearance_color_key_border_dark", darkKeyBorderColor)
        .remove("key_opacity")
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
            " brand_color_direct=$brandColorDirect" +
            " logo_hide_enabled=${prefs.getBoolean(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED, ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED)}" +
            " force_p_logo_enabled=${prefs.getBoolean(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED, ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED)}"
    )
}

private fun exportConfigToUri(context: Context, uri: Uri): Boolean =
    runCatching {
        val json = JSONObject()
            .put("schema", 1)
            .put("app", "WeTyper")
            .put("exported_at", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
            .put(ActionConfig.PREFS_NAME, prefsToJson(ActionConfig.prefs(context), ActionConfig.PREFS_NAME))
            .put(ActionConfig.PERSONALIZATION_PREFS_NAME, prefsToJson(ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME))
            .put("resources", exportResourceBundle(context))
        context.contentResolver.openOutputStream(uri)?.use { output ->
            output.write(json.toString(2).toByteArray(Charsets.UTF_8))
        } ?: return@runCatching false
        true
    }.getOrDefault(false)

private fun importConfigFromUri(context: Context, uri: Uri): Boolean =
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
                ActionConfig.PREFS_NAME
            ) || changed
        }
        if (json.has(ActionConfig.PERSONALIZATION_PREFS_NAME)) {
            changed = applyJsonToPrefs(
                json.getJSONObject(ActionConfig.PERSONALIZATION_PREFS_NAME),
                ActionConfig.personalizationPrefs(context),
                ActionConfig.PERSONALIZATION_PREFS_NAME
            ) || changed
        }
        if (!changed && json.has("swipe_actions")) {
            changed = applyJsonToPrefs(json.getJSONObject("swipe_actions"), ActionConfig.prefs(context), ActionConfig.PREFS_NAME)
        }
        if (!changed && json.has("wetype_settings")) {
            changed = applyJsonToPrefs(json.getJSONObject("wetype_settings"), ActionConfig.personalizationPrefs(context), ActionConfig.PERSONALIZATION_PREFS_NAME)
        }
        if (json.has("resources")) {
            changed = restoreResourceBundle(context, json.getJSONObject("resources")) || changed
        }
        changed
    }.getOrDefault(false)

private fun exportResourceBundle(context: Context): JSONObject {
    val prefs = ActionConfig.prefs(context)
    val resources = JSONObject()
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

private fun restoreResourceBundle(context: Context, resources: JSONObject): Boolean {
    var changed = false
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

private fun prefsToJson(prefs: SharedPreferences, prefsName: String): JSONObject {
    val json = JSONObject()
    prefs.all.entries
        .filter { it.key != null && it.value != null && shouldShareConfigKey(prefsName, it.key) }
        .sortedBy { it.key }
        .forEach { (key, value) ->
            when (value) {
                is String, is Int, is Long, is Boolean, is Float, is Double -> json.put(key, value)
            }
        }
    return json
}

private fun applyJsonToPrefs(json: JSONObject, prefs: SharedPreferences, prefsName: String): Boolean {
    val editor = prefs.edit()
    var changed = false
    val keys = json.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        if (!shouldShareConfigKey(prefsName, key)) continue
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
    "candidate_background_corner"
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
    return !key.startsWith("activation_") && !key.startsWith("last_active_")
}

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
        shape = RoundedCornerShape(999.dp),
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
        shape = RoundedCornerShape(999.dp)
    ) {
        M3Text(text, colors.primary, 14, FontWeight.SemiBold)
    }
}

@Composable
private fun TonalIconButton(text: String, colors: M3Palette, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = CircleShape
    ) {
        M3Text(text, colors.onPrimaryContainer, 22, FontWeight.Medium)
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
private fun M3Divider(colors: M3Palette) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 2.dp)
            .height(1.dp)
            .background(colors.outline.copy(alpha = 0.10f))
    )
}

@Composable
private fun M3Text(
    text: String,
    color: Color,
    sizeSp: Int,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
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
            letterSpacing = 0.sp
        )
    )
}
