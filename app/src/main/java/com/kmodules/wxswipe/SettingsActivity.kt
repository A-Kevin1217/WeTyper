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
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureEdgeToEdge()
        val prefs = ActionConfig.prefs(this)
        ensureDefaults(prefs)
        ActionConfig.makePrefsReadable(this)
        ActivationService.makePrefsReadable(this)
        ActivationService.syncActivationToHookConfig(this)
        syncPersonalizationPrefs(
            this,
            prefs,
            prefs.getBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED),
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

    private fun migrateAppearanceDefaults(prefs: SharedPreferences, editor: SharedPreferences.Editor): Boolean {
        val versionKey = "ui_appearance_defaults_version"
        val currentVersion = prefs.getInt(versionKey, 0)
        if (currentVersion >= 3) {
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

        fun updateOldDefaultInt(key: String, oldValue: Int, newValue: Int) {
            if (prefs.contains(key) && prefs.getInt(key, newValue) == oldValue) {
                editor.putInt(key, newValue)
                changed = true
            }
        }

        migrateInt(ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.DEFAULT_UI_BRAND_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_BG_COLOR, ActionConfig.DEFAULT_UI_DARK_BG_COLOR)
        migrateInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
        migrateInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN)
        migrateInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
        migrateInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY)
        migrateBoolean(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED, ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED)
        migrateBoolean(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED, ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED)

        if (currentVersion < 3) {
            updateOldDefaultInt(ActionConfig.KEY_SWIPE_THRESHOLD_DP, 60, ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)
            updateOldDefaultInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, 28, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)
            updateOldDefaultInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, 17, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, 4, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, 14, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
            updateOldDefaultInt(ActionConfig.KEY_UI_BRAND_COLOR, 0xFF006A4E.toInt(), ActionConfig.DEFAULT_UI_BRAND_COLOR)
        }

        editor.putInt(versionKey, 3)
        return changed || currentVersion != 3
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

@Composable
private fun WeTyperSettingsScreen(prefs: SharedPreferences, colors: M3Palette) {
    val context = LocalContext.current
    var feedback by remember { mutableStateOf("等待操作") }
    var actionResetToken by remember { mutableIntStateOf(0) }
    var actionKeyboardTab by remember { mutableIntStateOf(0) }
    var swipeLabelThemeTab by remember { mutableIntStateOf(0) }
    var appearanceThemeTab by remember { mutableIntStateOf(0) }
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
    var appearanceEnabled by remember {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED))
    }
    var candidateFirstFollowBrand by remember { mutableStateOf(false) }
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
                .putBoolean(ActionConfig.KEY_UI_APPEARANCE_ENABLED, appearanceEnabled)
                .putBoolean(ActionConfig.KEY_UI_BRAND_COLOR_DIRECT, true)
                .putBoolean(ActionConfig.KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND, candidateFirstFollowBrand)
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

    LaunchedEffect(Unit) {
        if (!ActivationManager.isActivated(context)) {
            activationLoading = true
            val result = ActivationManager.autoActivateByDeviceId(context)
            activationLoading = false
            when (result) {
                is ActivationManager.ActivationResult.Success -> {
                    isActivated = true
                    ActivationService.makePrefsReadable(context)
                    ActivationService.syncActivationToHookConfig(context, true)
                    broadcast(ActionConfig.ACTION_RELOAD)
                    feedback = "${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}  ${result.message}"
                }
                is ActivationManager.ActivationResult.Invalid -> {
                    isActivated = false
                    ActivationService.syncActivationToHookConfig(context, false)
                    broadcast(ActionConfig.ACTION_RELOAD)
                }
                is ActivationManager.ActivationResult.InvalidFormat -> {
                    isActivated = false
                }
                is ActivationManager.ActivationResult.Error -> {
                    isActivated = false
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 32.dp),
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
                            if (!requireActivated()) return@DebugField
                            debugText = it
                            prefs.edit().putString("debug_input", it).commit()
                        },
                        colors = colors
                    )
                }
                Section("快捷操作", colors) {
                    val qwertyKeys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S2_") }
                    val t9Keys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S1_") }
                    SegmentedTabs(
                        labels = listOf("全键盘", "九键"),
                        selectedIndex = actionKeyboardTab,
                        colors = colors,
                        onSelect = { actionKeyboardTab = it }
                    )
                    M3Divider(colors)
                    if (actionKeyboardTab == 0) {
                        ActionKeyboardMap(context, prefs, qwertyKeys, actionResetToken, colors, ::saveAction)
                    } else {
                        ActionKeyboardMap(context, prefs, t9Keys, actionResetToken, colors, ::saveAction)
                    }
                }
                Section("下滑显示", colors) {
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
                }
                Section("手势阈值", colors) {
                    StepperRow("快捷下滑阈值", "当前 ${swipeThreshold}dp", swipeThreshold, 20, 160, colors) {
                        swipeThreshold = it
                        saveSettings(false)
                    }
                }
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
                    M3Divider(colors)
                    PreferenceRow("保存并重载输入法", "应用当前美化配置并重启输入法", colors) {
                        saveSettings(true)
                    }
                    AnimatedVisibility(
                        visible = appearanceEnabled,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                    ) {
                        Column {
                            M3Divider(colors)
                            CombinedVisualEffectRow(prefs, appearanceResetToken, colors) { saveSettings(true) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, "模糊半径", "", 0, 100, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY, "高光强度", "", 0, 200, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, "键盘圆角", "dp", 0, 56, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, "候选词背景透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_KEY_CORNER_RADIUS, "按键圆角", "dp", 0, 40, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SwitchPrefRow(prefs, ActionConfig.KEY_UI_LOGO_ENABLED, "显示左上角 Logo", "关闭后隐藏键盘左上角 P 标", appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SwitchPrefRow(prefs, ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, "跟随系统字体", "开启后使用系统默认字体代替内置字体", appearanceResetToken, colors) { saveSettings(true) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, "候选词左边距", "dp", 0, 64, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SliderPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, "拼音栏左边距", "dp", 0, 64, appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            ColorPrefRow(prefs, ActionConfig.KEY_UI_BRAND_COLOR, "品牌强调色", appearanceResetToken, colors) { saveSettings(false) }
                            M3Divider(colors)
                            SegmentedTabs(
                                labels = listOf("浅色", "深色"),
                                selectedIndex = appearanceThemeTab,
                                colors = colors,
                                onSelect = { appearanceThemeTab = it }
                            )
                            M3Divider(colors)
                            if (appearanceThemeTab == 0) {
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_BG_ALPHA, "键盘背景不透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, "候选词颜色", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_COLOR, "按键背景", appearanceResetToken, colors) { saveSettings(false) }
                            } else {
                                SliderPrefRow(prefs, ActionConfig.KEY_UI_DARK_BG_ALPHA, "键盘背景不透明度", "", 0, 255, appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, "候选词颜色", appearanceResetToken, colors) { saveSettings(false) }
                                M3Divider(colors)
                                ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_COLOR, "按键背景", appearanceResetToken, colors) { saveSettings(false) }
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
        item {
            Section("关于", colors) {
                    ContributorCard(colors) { url ->
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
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
        shape = RoundedCornerShape(36.dp),
        color = colors.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.icon),
                contentDescription = "模块图标",
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                M3Text("WeTyper", colors.onSurface, 26, FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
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
                            sizeSp = 14,
                            weight = if (selectedIndex == index) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                )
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
        val rows = remember(keys, isT9) {
            if (isT9) {
                keys.chunked(3)
            } else {
                listOf(
                    keys.take(10),
                    keys.drop(10).take(9),
                    keys.drop(19).take(7)
                ).filter { it.isNotEmpty() }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            rows.forEachIndexed { rowIndex, row ->
                val sideWeight = if (isT9) 0f else when (rowIndex) {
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
                            compact = !isT9,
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
    Surface(
        modifier = modifier
            .height(if (compact) 48.dp else 58.dp)
            .clickable { pickerOpen = true },
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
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
            M3Text(summary, colors.onSurfaceVariant, if (compact) 8 else 11, maxLines = 1)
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
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .animateContentSize()
    ) {
        M3Text(
            text = title,
            color = colors.primary,
            sizeSp = 13,
            weight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 24.dp, bottom = 8.dp)
        )
        Column(content = content)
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
        shape = RoundedCornerShape(28.dp),
        color = if (soft) colors.surfaceVariant.copy(alpha = 0.34f) else colors.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = if (soft) 0.10f else 0.20f)),
        content = content
    )
}

@Composable
private fun DebugField(value: String, onValueChange: (String) -> Unit, colors: M3Palette) {
    ToolboxItemSurface(colors = colors, soft = true) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = false,
            textStyle = TextStyle(color = colors.onSurface, fontSize = 16.sp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 96.dp)
                .padding(10.dp),
            placeholder = { M3Text("输入调试内容", colors.onSurfaceVariant, 16) },
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary.copy(alpha = 0.40f),
                unfocusedBorderColor = colors.outline.copy(alpha = 0.16f),
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            )
        )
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
            supportingContent = { M3Text(summary, colors.onSurfaceVariant, 13) },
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
private fun StepperRow(
    title: String,
    summary: String,
    value: Int,
    min: Int,
    max: Int,
    colors: M3Palette,
    onValueChange: (Int) -> Unit
) {
    ToolboxItemSurface(colors = colors) {
        ListItem(
            headlineContent = { M3Text(title, colors.onSurface, 16, FontWeight.Medium) },
            supportingContent = { M3Text(summary, colors.onSurfaceVariant, 13) },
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
            M3Text(summary, colors.onSurfaceVariant, 13)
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
    val range = (max - min).coerceAtLeast(1)
    val fraction = ((value - min).toFloat() / range).coerceIn(0f, 1f)
    var widthPx by remember { mutableIntStateOf(1) }

    fun valueForOffset(x: Float): Int {
        return (min + (x.coerceIn(0f, widthPx.toFloat()) / widthPx * range).roundToInt()).coerceIn(min, max)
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
                M3Text(summary, colors.onSurfaceVariant, 13)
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
                                onValueChange = { inputText = it.filter { c -> c.isDigit() } },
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(min, max, widthPx) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            onValueChange(valueForOffset(offset.x))
                        },
                        onDrag = { change, _ ->
                            onValueChange(valueForOffset(change.position.x))
                            change.consume()
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val trackHeight = 42.dp
            val thumbSize = 38.dp
            val tickCount = 24
            val activeTrack = colors.primaryContainer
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
                    .background(activeTrack)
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
                    .background(colors.primary)
            )
        }
        }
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
private fun CombinedVisualEffectRow(
    prefs: SharedPreferences,
    resetToken: Int,
    colors: M3Palette,
    onChanged: () -> Unit
) {
    var checked by remember(resetToken) {
        mutableStateOf(
            prefs.getBoolean(
                ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED,
                ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
            ) && prefs.getBoolean(
                ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED,
                ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED
            )
        )
    }
    SwitchRow(
        title = "模糊与高光效果",
        summary = if (checked) "输入法窗口模糊与高光条已启用" else "输入法窗口模糊与高光条已关闭",
        checked = checked,
        colors = colors
    ) {
        if (prefs.edit()
            .putBoolean(ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED, it)
            .putBoolean(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED, it)
            .commit()
        ) {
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
    var value by remember(key, resetToken) {
        mutableStateOf(formatColor(prefs.getInt(key, defaultIntForPref(key))))
    }
    TextInputRow(title, "十六进制颜色，原版 ${formatColor(defaultIntForPref(key))}", value, colors) {
        value = it
        parseColorInt(it)?.let { parsed ->
            if (prefs.edit().putInt(key, parsed).commit()) {
                onChanged()
            }
        }
    }
}

private fun defaultIntForPref(key: String): Int =
    when (key) {
        ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS -> ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS
        ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY -> ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_INTENSITY
        ActionConfig.KEY_UI_LIGHT_BG_ALPHA -> ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA
        ActionConfig.KEY_UI_DARK_BG_ALPHA -> ActionConfig.DEFAULT_UI_DARK_BG_ALPHA
        ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS -> ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS
        ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA
        ActionConfig.KEY_UI_KEY_CORNER_RADIUS -> ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS
        ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN -> ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN
        ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN -> ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN
        ActionConfig.KEY_UI_BRAND_COLOR -> ActionConfig.DEFAULT_UI_BRAND_COLOR
        ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT -> ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT
        ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK -> ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK
        ActionConfig.KEY_UI_LIGHT_KEY_COLOR -> ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR
        ActionConfig.KEY_UI_DARK_KEY_COLOR -> ActionConfig.DEFAULT_UI_DARK_KEY_COLOR
        else -> 0
    }

private fun defaultBooleanForPref(key: String): Boolean =
    when (key) {
        ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED -> ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
        ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED -> ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED
        ActionConfig.KEY_UI_LOGO_ENABLED -> ActionConfig.DEFAULT_UI_LOGO_ENABLED
        else -> false
    }

private fun parseColorInt(value: String): Int? =
    runCatching { android.graphics.Color.parseColor(value.trim()) }.getOrNull()

private fun formatColor(value: Int): String =
    "#%08X".format(value)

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
        .putInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)
        .putInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)
        .putBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, ActionConfig.DEFAULT_UI_LOGO_ENABLED)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN)
        .putInt(ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.DEFAULT_UI_BRAND_COLOR)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
        .putInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
        .putInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
        .putInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
        .commit()
}

private fun syncPersonalizationPrefs(
    context: Context,
    prefs: SharedPreferences,
    appearanceEnabled: Boolean,
    candidateFirstFollowBrand: Boolean
) {
    val visualEffectsEnabled = appearanceEnabled && prefs.getBoolean(
        ActionConfig.KEY_UI_WINDOW_BLUR_ENABLED,
        ActionConfig.DEFAULT_UI_WINDOW_BLUR_ENABLED
    ) && prefs.getBoolean(
        ActionConfig.KEY_UI_EDGE_HIGHLIGHT_ENABLED,
        ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED
    )
    val lightBgAlpha = if (visualEffectsEnabled) {
        opacitySliderToAlpha(prefs.getInt(ActionConfig.KEY_UI_LIGHT_BG_ALPHA, ActionConfig.DEFAULT_UI_LIGHT_BG_ALPHA))
    } else {
        255
    }
    val darkBgAlpha = if (visualEffectsEnabled) {
        opacitySliderToAlpha(prefs.getInt(ActionConfig.KEY_UI_DARK_BG_ALPHA, ActionConfig.DEFAULT_UI_DARK_BG_ALPHA))
    } else {
        255
    }
    val lightBg = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_LIGHT_BG_COLOR, ActionConfig.DEFAULT_UI_LIGHT_BG_COLOR),
        lightBgAlpha
    )
    val darkBg = withAlpha(
        prefs.getInt(ActionConfig.KEY_UI_DARK_BG_COLOR, ActionConfig.DEFAULT_UI_DARK_BG_COLOR),
        darkBgAlpha
    )
    val customBrandColor = prefs.getInt(ActionConfig.KEY_UI_BRAND_COLOR, ActionConfig.DEFAULT_UI_BRAND_COLOR)
    val brandColorDirect = true
    val brandColor = customBrandColor
    val candidateColorLight = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT)
    val candidateColorDark = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK, ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK)
    val lightKeyColor = prefs.getInt(ActionConfig.KEY_UI_LIGHT_KEY_COLOR, ActionConfig.DEFAULT_UI_LIGHT_KEY_COLOR)
    val darkKeyColor = prefs.getInt(ActionConfig.KEY_UI_DARK_KEY_COLOR, ActionConfig.DEFAULT_UI_DARK_KEY_COLOR)
    val candidateBgAlpha = prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA, ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)
        .coerceIn(0, 255)
    val blurRadius = if (visualEffectsEnabled) {
        prefs.getInt(ActionConfig.KEY_UI_WINDOW_BLUR_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_BLUR_RADIUS)
    } else {
        0
    }
    val edgeHighlightEnabled = visualEffectsEnabled
    val saved = ActionConfig.personalizationPrefs(context).edit()
        .putBoolean("appearance_enabled", appearanceEnabled)
        .putInt("light_color", lightBg)
        .putInt("dark_color", darkBg)
        .putInt("blur_radius", blurRadius)
        .putInt("corner_radius", prefs.getInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS))
        .putInt("key_corner_radius", prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS))
        .putBoolean("edge_highlight_enabled", edgeHighlightEnabled)
        .putInt(
            "edge_highlight_intensity",
            if (visualEffectsEnabled) {
                prefs.getInt(ActionConfig.KEY_UI_EDGE_HIGHLIGHT_INTENSITY, ActionConfig.DEFAULT_UI_EDGE_HIGHLIGHT_INTENSITY)
            } else {
                0
            }
        )
        .putInt("key_color_hook_alpha", candidateBgAlpha)
        .putInt("candidate_background_left_margin_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN))
        .putInt("candidate_pinyin_left_margin_dp", prefs.getInt(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN, ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN))
        .putInt("toolbar_icon_bg_opacity", prefs.getInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY, ActionConfig.DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY))
        .putBoolean("panel_hide_enabled", prefs.getBoolean(ActionConfig.KEY_UI_PANEL_HIDE_ENABLED, ActionConfig.DEFAULT_UI_PANEL_HIDE_ENABLED))
        .putBoolean("system_font_enabled", prefs.getBoolean(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED, ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED))
        .putBoolean("brand_color_direct", brandColorDirect)
        .putBoolean("candidate_first_color_follow_brand", candidateFirstFollowBrand)
        .putBoolean("logo_enabled", prefs.getBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, ActionConfig.DEFAULT_UI_LOGO_ENABLED))
        .putBoolean("disable_hot_update", prefs.getBoolean(ActionConfig.KEY_UI_DISABLE_HOT_UPDATE, ActionConfig.DEFAULT_UI_DISABLE_HOT_UPDATE))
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
        .remove("key_opacity")
        .commit()
    Log.d(
        "WeTyperDiag",
        "syncPersonalizationPrefs saved=$saved" +
            " appearance_enabled=$appearanceEnabled" +
            " light_color=$lightBg" +
            " dark_color=$darkBg" +
            " blur_radius=$blurRadius" +
            " edge_highlight_enabled=$edgeHighlightEnabled" +
            " corner_radius=${prefs.getInt(ActionConfig.KEY_UI_WINDOW_CORNER_RADIUS, ActionConfig.DEFAULT_UI_WINDOW_CORNER_RADIUS)}" +
            " key_corner_radius=${prefs.getInt(ActionConfig.KEY_UI_KEY_CORNER_RADIUS, ActionConfig.DEFAULT_UI_KEY_CORNER_RADIUS)}" +
            " candidate_background_alpha=$candidateBgAlpha" +
            " brand_color_direct=$brandColorDirect" +
            " logo_enabled=${prefs.getBoolean(ActionConfig.KEY_UI_LOGO_ENABLED, ActionConfig.DEFAULT_UI_LOGO_ENABLED)}"
    )
}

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
    Spacer(Modifier.height(2.dp))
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
