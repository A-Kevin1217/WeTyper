package com.kevcore.wetyper

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = ActionConfig.prefs(this)
        ensureDefaults(prefs)
        ActionConfig.makePrefsReadable(this)
        setContent {
            WeTyperSettingsApp(prefs)
        }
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
        if (prefs.contains("keep_symbol_panel")) {
            editor.remove("keep_symbol_panel")
            changed = true
        }
        if (changed) editor.apply()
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

@Composable
private fun WeTyperSettingsApp(prefs: SharedPreferences) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val colors = remember(context, dark) {
        monetPalette(context, dark) ?: fallbackPalette(dark)
    }
    WeTyperSettingsScreen(prefs, colors)
}

private fun monetPalette(context: Context, dark: Boolean): M3Palette? {
    if (Build.VERSION.SDK_INT < 31) {
        return null
    }

    fun color(name: String): Color {
        val id = context.resources.getIdentifier(name, "color", "android")
        if (id == 0) {
            throw IllegalArgumentException("Missing system color: $name")
        }
        return Color(context.getColor(id))
    }

    return runCatching {
        if (dark) {
            M3Palette(
                background = color("system_neutral1_900"),
                surface = color("system_neutral1_800"),
                surfaceContainer = color("system_neutral2_800"),
                surfaceVariant = color("system_neutral2_700"),
                outline = color("system_neutral2_600"),
                primary = color("system_accent1_200"),
                onPrimary = color("system_accent1_800"),
                primaryContainer = color("system_accent1_700"),
                onPrimaryContainer = color("system_accent1_100"),
                onSurface = color("system_neutral1_100"),
                onSurfaceVariant = color("system_neutral2_200"),
                success = color("system_accent3_300"),
                error = Color(0xFFFFB4AB)
            )
        } else {
            M3Palette(
                background = color("system_neutral1_10"),
                surface = color("system_neutral1_0"),
                surfaceContainer = color("system_neutral1_50"),
                surfaceVariant = color("system_neutral2_100"),
                outline = color("system_neutral2_200"),
                primary = color("system_accent1_600"),
                onPrimary = color("system_accent1_0"),
                primaryContainer = color("system_accent1_100"),
                onPrimaryContainer = color("system_accent1_900"),
                onSurface = color("system_neutral1_900"),
                onSurfaceVariant = color("system_neutral2_700"),
                success = color("system_accent3_600"),
                error = Color(0xFFBA1A1A)
            )
        }
    }.getOrNull()
}

private fun fallbackPalette(dark: Boolean): M3Palette =
    if (dark) {
        M3Palette(
            background = Color(0xFF141218),
            surface = Color(0xFF211F26),
            surfaceContainer = Color(0xFF2B2930),
            surfaceVariant = Color(0xFF49454F),
            outline = Color(0xFF605D66),
            primary = Color(0xFFD0BCFF),
            onPrimary = Color(0xFF381E72),
            primaryContainer = Color(0xFF4F378B),
            onPrimaryContainer = Color(0xFFEADDFF),
            onSurface = Color(0xFFE6E0E9),
            onSurfaceVariant = Color(0xFFCAC4D0),
            success = Color(0xFF9DD6B5),
            error = Color(0xFFFFB4AB)
        )
    } else {
        M3Palette(
            background = Color(0xFFFFFBFE),
            surface = Color(0xFFFFFFFF),
            surfaceContainer = Color(0xFFF3EDF7),
            surfaceVariant = Color(0xFFE7E0EC),
            outline = Color(0xFFCAC4D0),
            primary = Color(0xFF6750A4),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEADDFF),
            onPrimaryContainer = Color(0xFF21005D),
            onSurface = Color(0xFF1C1B1F),
            onSurfaceVariant = Color(0xFF49454F),
            success = Color(0xFF1B7A45),
            error = Color(0xFFBA1A1A)
        )
    }

@Composable
private fun WeTyperSettingsScreen(prefs: SharedPreferences, colors: M3Palette) {
    val context = LocalContext.current
    var feedback by remember { mutableStateOf("等待操作") }
    var activeTick by remember { mutableIntStateOf(0) }
    var actionResetToken by remember { mutableIntStateOf(0) }
    var swipeLabelEnabled by remember {
        mutableStateOf(prefs.getBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED))
    }
    var swipeTextSize by remember {
        mutableIntStateOf(prefs.getInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE))
    }
    var debugText by remember { mutableStateOf(prefs.getString("debug_input", "") ?: "") }

    fun bump(editor: SharedPreferences.Editor): SharedPreferences.Editor {
        val now = System.currentTimeMillis()
        val version = maxOf(now, prefs.getLong(ActionConfig.KEY_CONFIG_VERSION, 0L) + 1L)
        return editor.putLong(ActionConfig.KEY_CONFIG_VERSION, version)
    }

    fun broadcast(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        ActionConfig.putConfigExtras(intent, prefs)
        context.sendBroadcast(Intent(intent).setPackage(ActionConfig.TARGET_PACKAGE))
        context.sendBroadcast(intent)
    }

    fun saveSettings(restartIme: Boolean = false) {
        val saved = bump(
            prefs.edit()
                .putString("debug_input", debugText)
                .putBoolean(ActionConfig.KEY_SWIPE_LABEL_ENABLED, swipeLabelEnabled)
                .putInt(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE, swipeTextSize)
        ).commit()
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

    fun resetSwipeLabels() {
        swipeLabelEnabled = ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED
        swipeTextSize = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        saveSettings(false)
    }

    LaunchedEffect(Unit) {
        activeTick++
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Header(
                prefs = prefs,
                tick = activeTick,
                colors = colors,
                onSave = { saveSettings(false) }
            )
        }
        item {
            Section("调试", colors) {
                DebugField(
                    value = debugText,
                    onValueChange = {
                        debugText = it
                        prefs.edit().putString("debug_input", it).apply()
                    },
                    colors = colors
                )
            }
        }
        item {
            Section("快捷操作", colors) {
                val qwertyKeys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S2_") }
                val t9Keys = ActionConfig.DEFAULT_KEYS.filter { it[0].startsWith("S1_") }
                GroupLabel("全键盘", colors)
                qwertyKeys.forEachIndexed { index, key ->
                    ActionRow(context, prefs, key[0], key[1], actionResetToken, colors) { saveSettings(false) }
                    if (index != qwertyKeys.lastIndex) M3Divider(colors)
                }
                M3Divider(colors)
                GroupLabel("九宫格", colors)
                t9Keys.forEachIndexed { index, key ->
                    ActionRow(context, prefs, key[0], key[1], actionResetToken, colors) { saveSettings(false) }
                    if (index != t9Keys.lastIndex) M3Divider(colors)
                }
            }
        }
        item {
            Section("下滑显示", colors) {
                SwitchRow(
                    title = "下滑文本",
                    summary = "在按键底部显示当前快捷动作",
                    checked = swipeLabelEnabled,
                    colors = colors,
                    onCheckedChange = { swipeLabelEnabled = it }
                )
                M3Divider(colors)
                StepperRow(
                    title = "文本大小",
                    summary = "当前 ${swipeTextSize}sp",
                    value = swipeTextSize,
                    min = 8,
                    max = 24,
                    colors = colors,
                    onValueChange = { swipeTextSize = it }
                )
            }
        }
        item {
            Section("模块控制", colors) {
                PreferenceRow("保存配置", feedback, colors) { saveSettings(false) }
                M3Divider(colors)
                PreferenceRow("保存并重载输入法", "请求输入法隐藏并刷新窗口", colors) { saveSettings(true) }
                M3Divider(colors)
                PreferenceRow("重置快捷操作", "恢复默认下滑动作映射", colors) { resetActions() }
                M3Divider(colors)
                PreferenceRow("重置下滑显示", "恢复下滑文本显示和字号", colors) { resetSwipeLabels() }
            }
        }
        item {
            Section("关于", colors) {
                PreferenceRow("作者", "小丞", colors)
                M3Divider(colors)
                PreferenceRow("GitHub", "https://github.com/A-Kevin1217/", colors) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/A-Kevin1217/")))
                }
                M3Divider(colors)
                PreferenceRow("酷安", "http://www.coolapk.com/u/672348", colors) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("http://www.coolapk.com/u/672348")))
                }
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun Header(prefs: SharedPreferences, tick: Int, colors: M3Palette, onSave: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.icon),
            contentDescription = "模块图标",
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            M3Text("WeTyper", colors.onSurface, 28, FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            ActivationChip(prefs, tick, colors)
        }
        FilledButton("保存", colors, onSave)
    }
}

@Composable
private fun ActivationChip(prefs: SharedPreferences, tick: Int, colors: M3Palette) {
    val activeWindowMs = 10 * 60 * 1000L
    val lastActive = prefs.getLong(ActionConfig.KEY_LAST_ACTIVE_TIME, 0L)
    val active = lastActive > 0L && System.currentTimeMillis() - lastActive in 0L..activeWindowMs
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) colors.success.copy(alpha = 0.18f) else colors.error.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        M3Text(
            text = if (active) "已激活" else "未激活",
            color = if (active) colors.success else colors.error,
            sizeSp = 12,
            weight = FontWeight.Medium
        )
    }
}

@Composable
private fun Section(title: String, colors: M3Palette, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        M3Text(
            text = title,
            color = colors.onSurfaceVariant,
            sizeSp = 13,
            weight = FontWeight.Medium,
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surface)
                .border(1.dp, colors.outline.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                .padding(vertical = 4.dp),
            content = content
        )
    }
}

@Composable
private fun DebugField(value: String, onValueChange: (String) -> Unit, colors: M3Palette) {
    Box(modifier = Modifier.padding(16.dp)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = false,
            textStyle = TextStyle(color = colors.onSurface, fontSize = 16.sp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 96.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surfaceContainer)
                .padding(16.dp),
            decorationBox = { innerTextField ->
                if (value.isEmpty()) {
                    M3Text("输入调试内容", colors.onSurfaceVariant, 16)
                }
                innerTextField()
            }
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
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surface)
                .border(1.dp, colors.outline.copy(alpha = 0.42f), RoundedCornerShape(28.dp))
                .padding(top = 22.dp, bottom = 10.dp)
        ) {
            M3Text(
                text = "选择 $keyLabel 的下滑动作",
                color = colors.onSurface,
                sizeSp = 20,
                weight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 24.dp),
                maxLines = 2
            )
            Spacer(Modifier.height(12.dp))
            ActionConfig.ACTIONS.forEachIndexed { index, item ->
                val action = item[0]
                val label = item[1]
                val selected = normalized == action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(action) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = if (selected) colors.primary else colors.outline,
                                shape = CircleShape
                            )
                            .padding(5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(colors.primary)
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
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
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton("取消", colors, onDismiss)
            }
        }
    }
}

@Composable
private fun PreferenceRow(
    title: String,
    summary: String,
    colors: M3Palette,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 13, maxLines = 2)
        }
        if (onClick != null) {
            M3Text("›", colors.onSurfaceVariant, 24, FontWeight.Normal)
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 13)
        }
        M3Switch(checked, colors)
    }
}

@Composable
private fun M3Switch(checked: Boolean, colors: M3Palette) {
    Box(
        modifier = Modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) colors.primary else colors.surfaceVariant)
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = if (checked) 20.dp else 0.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) Color.White else colors.outline)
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            M3Text(title, colors.onSurface, 16, FontWeight.Medium)
            Spacer(Modifier.height(3.dp))
            M3Text(summary, colors.onSurfaceVariant, 13)
        }
        TonalIconButton("-", colors) { onValueChange((value - 1).coerceAtLeast(min)) }
        Spacer(Modifier.width(8.dp))
        TonalIconButton("+", colors) { onValueChange((value + 1).coerceAtMost(max)) }
    }
}

@Composable
private fun FilledButton(text: String, colors: M3Palette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.primary)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        M3Text(text, colors.onPrimary, 14, FontWeight.SemiBold)
    }
}

@Composable
private fun TextButton(text: String, colors: M3Palette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        M3Text(text, colors.primary, 14, FontWeight.SemiBold)
    }
}

@Composable
private fun TonalIconButton(text: String, colors: M3Palette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.primaryContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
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
            .padding(start = 20.dp)
            .height(1.dp)
            .background(colors.outline.copy(alpha = 0.32f))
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
    BasicText(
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
