package com.xposed.wetypehook.wetype.hook

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.RoundedCorner
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.drawable.toDrawable
import com.kevcore.wetyper.ModernActionSettings
import com.kevcore.wetyper.ModernExpandedCandidateHooks
import com.kevcore.wetyper.NpResourceLifecyclePolicy
import com.kevcore.wetyper.PanelLayerIsolationPolicy
import com.kevcore.wetyper.TranslationOverlayLeasePolicy
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.getObjectAs
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.invokeMethodAs
import com.xposed.wetypehook.xposed.loadClassOrNull
import com.xposed.wetypehook.wetype.graphics.WeTypeBloomStrokeDrawable
import com.xposed.wetypehook.wetype.graphics.WeTypeCornerRadii
import com.xposed.wetypehook.wetype.graphics.createWeTypeContinuousRoundedPath
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import com.xposed.wetypehook.xposed.HookParam
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.HashMap
import java.lang.ref.WeakReference
import java.util.WeakHashMap
import java.util.IdentityHashMap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private const val WETYPE_BLUR_APPLY_MAX_RETRY = 10
private const val WETYPE_HLD_SERVICE_CLASS = "com.tencent.wetype.plugin.hld.WxHldService"
private const val WETYPE_BACKGROUND_SETTLE_RETRY = 3
private const val WETYPE_BACKGROUND_RETRY_DELAY_MS = 48L
private const val WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX = 2
private const val WETYPE_HARDWARE_VIEW_CLASS_PREFIX = "com.tencent.wetype.plugin.hld.hardware."
private const val WETYPE_FLOAT_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.float."
private const val WETYPE_FLOATVIEW_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.floatview."
private const val WETYPE_TRANSLATION_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.translatingwhilewriting."
private const val WETYPE_IME_CANDIDATE_VIEW_CLASS =
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
private const val WETYPE_TRANSLATING_VIEW_SIMPLE_NAME = "TranslatingCandidateTopView"
private const val WETYPE_PANEL_DIAG_TAG = "WeTyperDiag"
private const val WETYPE_PANEL_REFRESH_DEDUP_MS = 220L
private const val WETYPE_TOOLBAR_EDIT_SUPPRESS_GRACE_MS = 700L
private const val WETYPE_NUMERIC_OWNER_DIAG_LIMIT = 4
private const val WETYPE_PANEL_SURFACE_CLEAR_MAX_DEPTH = 8
private const val WETYPE_PANEL_SURFACE_CLEAR_MAX_NODES = 128
private const val WETYPE_WINDOW_BLUR_REFRESH_DEDUP_MS = 120L
private const val WETYPE_WINDOW_BLUR_COALESCE_DELAY_MS = 48L
private const val WETYPE_SETTING_OPAQUE_DIAG_DEDUP_MS = 900L
private val WETYPE_FLOAT_BOTTOM_HIDE_DELAYS_MS = longArrayOf(32L, 96L)
private const val WETYPE_FLOAT_REFRESH_DEDUP_MS = 96L
private const val WETYPE_FLOAT_REFRESH_SETTLE_DELAY_MS = 64L
private val WETYPE_FLOAT_REFRESH_INITIAL_DELAYS_MS = longArrayOf(0L, 48L, 112L, 220L, 360L)
private val WETYPE_FLOAT_REFRESH_REATTACH_DELAYS_MS = longArrayOf(0L, 16L, 48L, 112L, 220L, 360L)
private val WETYPE_FLOAT_REFRESH_ADD_VIEW_DELAYS_MS = longArrayOf(0L, 16L, 48L, 112L, 220L)
private val WETYPE_FLOAT_REFRESH_VISIBILITY_DELAYS_MS = longArrayOf(0L, 16L, 48L, 112L, 220L)
private val WETYPE_PANEL_KEYBOARD_RETURN_RESTORE_DELAYS_MS = longArrayOf(0L, 32L, 96L, 180L, 320L)

private val WETYPE_EXACT_CHROME_PANEL_ROOTS = setOf(
    "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard"
)

private val WETYPE_LANDSCAPE_NUMERIC_ROOTS = setOf(
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S12EnglishNumberSymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S13ChineseNumberSymbolKeyboard"
)

private val WETYPE_HARDWARE_VIEW_ID_NAMES = arrayOf(
    "hardware_keyboard_candidate_container_view",
    "hardware_keyboard_pending_container_view",
    "hardware_keyboard_alternative_container_view",
    "hardware_keyboard_candidate_recyclerview",
    "hardware_keyboard_candidate_right_container"
)

private const val WETYPE_CLIPBOARD_PANEL_CLASS =
    "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard"
private const val WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS =
    "com.tencent.wetype.plugin.hld.keyboard.S29ClipboardCleanRecordKeyboard"

private val WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES = setOf(
    WETYPE_CLIPBOARD_PANEL_CLASS,
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView",
    WETYPE_CLIPBOARD_CLEAR_PANEL_CLASS,
    "com.tencent.wetype.plugin.hld.keyboard.S34ClipboardBombKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"
)

private val WETYPE_PANEL_OVERLAY_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiPagerView",
    "com.tencent.wetype.plugin.hld.keyboard.S29ClipboardCleanRecordKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.S34ClipboardBombKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard"
)

private val WETYPE_PANEL_BACKGROUND_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.ai.CommonTipView",
    "com.tencent.wetype.plugin.hld.handwrite.ImeHandWriteKeyboardView",
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
    "com.tencent.wetype.plugin.hld.view.ImeRadiusImageView",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.HandWriteFullScreenKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.HandWriteKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S4NumberKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S5SymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S9DoublePinQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S8DoublePinT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S28HandwriteFindWordT26Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S27HandwriteFindWordT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S26PureNumberKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S17WuBiQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S13ChineseNumberSymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S12EnglishNumberSymbolKeyboard"
)

private val WETYPE_REFERENCE_PANEL_ALPHA_TARGET_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.handwrite.ImeHandWriteKeyboardView",
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingRecyclerView",
    "com.tencent.wetype.plugin.hld.view.ImeRadiusImageView",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.HandWriteFullScreenKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.HandWriteKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S4NumberKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S5SymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S9DoublePinQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S8DoublePinT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S28HandwriteFindWordT26Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S27HandwriteFindWordT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S26PureNumberKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S17WuBiQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S13ChineseNumberSymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S12EnglishNumberSymbolKeyboard"
)

private val WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiPagerView",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView",
    "com.tencent.wetype.plugin.hld.emoji.ImeSymbolEmojiTypeScrollView",
    "com.tencent.wetype.plugin.hld.sticker.customemoji.view.d",
    "com.tencent.wetype.plugin.hld.sticker.m",
    "com.tencent.wetype.plugin.hld.sticker.g",
    "com.tencent.wetype.plugin.hld.sticker.u",
    "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView",
    "com.tencent.wetype.plugin.hld.customphrase.ImeCustomPhraseScrollView",
    "com.tencent.wetype.plugin.hld.customphrase.ImeCustomPhraseItemScrollView"
)

private val WETYPE_EMOJI_PANEL_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiPagerView",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard"
)

private val WETYPE_SETTING_PANEL_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"
)

private val WETYPE_SETTING_PANEL_SURFACE_BACKGROUND_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingRecyclerView"
)

private const val WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView"

private const val WETYPE_SETTING_KEYBOARD_TYPE_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"

private const val WETYPE_SETTING_RECYCLER_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingRecyclerView"

private val WETYPE_CANDIDATE_VIEW_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
)

private val WETYPE_VERIFIED_PANEL_BACKGROUND_IDS = setOf(
    "t15_clipboard_list",
    "clipboard_scroll_view",
    "clipboard_content_scrollview",
    "clipboard_empty_bg",
    "s11_emoji_title_board",
    "s11_emoji_content_container",
    "s11_emoji_type_container",
    "emoji_show_container",
    "emoji_type_root"
)

private val FLOAT_KEYBOARD_VIEW_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S4NumberKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S5SymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S8DoublePinT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S9DoublePinQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S12EnglishNumberSymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S13ChineseNumberSymbolKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S17WuBiQwertyKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S26PureNumberKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S27HandwriteFindWordT9Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S28HandwriteFindWordT26Keyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.HandWriteKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.HandWriteFullScreenKeyboard",
    "com.tencent.wetype.plugin.hld.handwrite.ImeHandWriteKeyboardView"
)


private class WeTypeGradientTintDrawable(
    private val colors: IntArray,
    private val cornerRadii: WeTypeCornerRadii,
    private val effect: Int,
    private val angleDegrees: Int,
    private val centerXPct: Int,
    private val centerYPct: Int,
    private val radiusPct: Int,
    private val balancePct: Int
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var drawableAlpha: Int = 255

    override fun draw(canvas: Canvas) {
        val rect = bounds
        val width = rect.width().toFloat()
        val height = rect.height().toFloat()
        if (width <= 0f || height <= 0f) return

        val save = canvas.save()
        val clipPath = createWeTypeContinuousRoundedPath(width, height, cornerRadii).apply {
            offset(rect.left.toFloat(), rect.top.toFloat())
        }
        canvas.clipPath(clipPath)
        if (effect.coerceIn(0, 4) == 4) {
            drawDiamond(canvas, rect.left.toFloat(), rect.top.toFloat(), width, height)
        } else {
            paint.shader = createShader(rect.left.toFloat(), rect.top.toFloat(), width, height)
            paint.alpha = drawableAlpha
            canvas.drawRect(rect.left.toFloat(), rect.top.toFloat(), rect.right.toFloat(), rect.bottom.toFloat(), paint)
            paint.shader = null
        }
        canvas.restoreToCount(save)
    }

    override fun setAlpha(alpha: Int) {
        drawableAlpha = alpha.coerceIn(0, 255)
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private fun createShader(left: Float, top: Float, width: Float, height: Float): Shader {
        val safeColors = normalizedColors()
        val centerX = left + width * centerXPct.coerceIn(0, 100) / 100f
        val centerY = top + height * centerYPct.coerceIn(0, 100) / 100f
        return when (effect.coerceIn(0, 4)) {
            1 -> RadialGradient(
                centerX,
                centerY,
                radialRadius(left, top, width, height, centerX, centerY),
                safeColors,
                positionsFor(safeColors.size),
                Shader.TileMode.CLAMP
            )
            2 -> {
                val (shaderColors, shaderPositions) = mirroredColorsAndPositions(safeColors)
                val line = lineEndpoints(left, top, width, height)
                LinearGradient(
                    line[0], line[1], line[2], line[3],
                    shaderColors, shaderPositions, Shader.TileMode.CLAMP
                )
            }
            3 -> {
                val shaderColors = safeColors + safeColors.first()
                val shader = SweepGradient(centerX, centerY, shaderColors, positionsFor(shaderColors.size))
                val matrix = Matrix()
                matrix.setRotate(angleDegrees.coerceIn(0, 360).toFloat(), centerX, centerY)
                shader.setLocalMatrix(matrix)
                shader
            }
            else -> {
                val line = lineEndpoints(left, top, width, height)
                LinearGradient(
                    line[0], line[1], line[2], line[3],
                    safeColors, positionsFor(safeColors.size), Shader.TileMode.CLAMP
                )
            }
        }
    }

    private fun drawDiamond(canvas: Canvas, left: Float, top: Float, width: Float, height: Float) {
        val safeColors = normalizedColors()
        val centerX = left + width * centerXPct.coerceIn(0, 100) / 100f
        val centerY = top + height * centerYPct.coerceIn(0, 100) / 100f
        val maxRadius = maxOf(
            abs(left - centerX) + abs(top - centerY),
            abs(left + width - centerX) + abs(top - centerY),
            abs(left + width - centerX) + abs(top + height - centerY),
            abs(left - centerX) + abs(top + height - centerY)
        ) * (radiusPct.coerceIn(20, 200) / 100f)
        val positions = positionsFor(safeColors.size, balancePct.coerceIn(5, 95) / 100f)
        paint.shader = null
        paint.alpha = drawableAlpha
        val path = Path()
        val steps = 96
        for (step in steps downTo 0) {
            val t = step / steps.toFloat()
            val radius = maxRadius * t
            paint.color = colorAt(safeColors, positions, t)
            path.reset()
            path.moveTo(centerX, centerY - radius)
            path.lineTo(centerX + radius, centerY)
            path.lineTo(centerX, centerY + radius)
            path.lineTo(centerX - radius, centerY)
            path.close()
            canvas.drawPath(path, paint)
        }
    }

    private fun lineEndpoints(left: Float, top: Float, width: Float, height: Float): FloatArray {
        val radians = Math.toRadians(angleDegrees.coerceIn(0, 360).toDouble())
        val dx = cos(radians).toFloat()
        val dy = sin(radians).toFloat()
        val half = hypot(width.toDouble(), height.toDouble()).toFloat() / 2f
        val centerX = left + width / 2f
        val centerY = top + height / 2f
        return floatArrayOf(
            centerX - dx * half,
            centerY - dy * half,
            centerX + dx * half,
            centerY + dy * half
        )
    }

    private fun radialRadius(left: Float, top: Float, width: Float, height: Float, centerX: Float, centerY: Float): Float {
        val maxRadius = maxOf(
            hypot((left - centerX).toDouble(), (top - centerY).toDouble()),
            hypot((left + width - centerX).toDouble(), (top - centerY).toDouble()),
            hypot((left + width - centerX).toDouble(), (top + height - centerY).toDouble()),
            hypot((left - centerX).toDouble(), (top + height - centerY).toDouble())
        ).toFloat()
        return (maxRadius * (radiusPct.coerceIn(20, 200) / 100f)).coerceAtLeast(1f)
    }

    private fun normalizedColors(): IntArray = when {
        colors.size >= 2 -> colors
        colors.size == 1 -> intArrayOf(colors[0], colors[0])
        else -> intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT)
    }

    private fun positionsFor(size: Int, middle: Float = balancePct.coerceIn(5, 95) / 100f): FloatArray? {
        if (size <= 0) return null
        if (size == 1) return floatArrayOf(0f)
        if (size == 3) return floatArrayOf(0f, middle.coerceIn(0.05f, 0.95f), 1f)
        return FloatArray(size) { index -> index / (size - 1).toFloat() }
    }

    private fun mirroredColorsAndPositions(input: IntArray): Pair<IntArray, FloatArray> {
        val middle = balancePct.coerceIn(5, 95) / 100f
        return if (input.size >= 3) {
            intArrayOf(input[0], input[1], input[2], input[1], input[0]) to floatArrayOf(
                0f,
                (middle / 2f).coerceIn(0.025f, 0.475f),
                middle,
                ((1f + middle) / 2f).coerceIn(0.525f, 0.975f),
                1f
            )
        } else {
            intArrayOf(input[0], input[1], input[0]) to floatArrayOf(0f, middle, 1f)
        }
    }

    private fun colorAt(inputColors: IntArray, inputPositions: FloatArray?, value: Float): Int {
        val positions = inputPositions ?: positionsFor(inputColors.size, 0.5f) ?: return inputColors.last()
        val t = value.coerceIn(0f, 1f)
        if (t <= positions.first()) return inputColors.first()
        for (index in 1 until positions.size) {
            val end = positions[index]
            if (t <= end) {
                val start = positions[index - 1]
                val local = if (end == start) 0f else ((t - start) / (end - start)).coerceIn(0f, 1f)
                return blend(inputColors[index - 1], inputColors[index], local)
            }
        }
        return inputColors.last()
    }

    private fun blend(startColor: Int, endColor: Int, fraction: Float): Int {
        val inverse = 1f - fraction
        val a = (Color.alpha(startColor) * inverse + Color.alpha(endColor) * fraction).roundToInt().coerceIn(0, 255)
        val r = (Color.red(startColor) * inverse + Color.red(endColor) * fraction).roundToInt().coerceIn(0, 255)
        val g = (Color.green(startColor) * inverse + Color.green(endColor) * fraction).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(startColor) * inverse + Color.blue(endColor) * fraction).roundToInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }
}

private class WeTypeWallpaperDrawable(
    private val source: Drawable,
    alpha: Int
) : Drawable() {
    private var drawableAlpha: Int = alpha.coerceIn(0, 255)

    init {
        source.callback = object : Callback {
            override fun invalidateDrawable(who: Drawable) {
                invalidateSelf()
            }

            override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {
                scheduleSelf(what, `when`)
            }

            override fun unscheduleDrawable(who: Drawable, what: Runnable) {
                unscheduleSelf(what)
            }
        }
        source.alpha = drawableAlpha
        startAnimationIfNeeded(source)
    }

    override fun draw(canvas: Canvas) {
        if (source.bounds != bounds) {
            source.bounds = bounds
        }
        source.draw(canvas)
    }

    override fun onBoundsChange(bounds: android.graphics.Rect) {
        source.bounds = bounds
    }

    override fun setAlpha(alpha: Int) {
        drawableAlpha = alpha.coerceIn(0, 255)
        source.alpha = drawableAlpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        source.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private fun startAnimationIfNeeded(drawable: Drawable) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            drawable is android.graphics.drawable.AnimatedImageDrawable
        ) {
            drawable.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
        }
        (drawable as? Animatable)?.start()
    }
}

internal object WeTypeAppearanceHooks {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val wallpaperBitmapCache = mutableMapOf<String, Bitmap>()
    @Volatile
    private var wallpaperProviderRetryAfterUptimeMs: Long = 0L

    private data class WallpaperSource(
        val file: File,
        val identity: String
    )

    private data class FloatHiddenBottomViewState(
        val visibility: Int,
        val background: Drawable?,
        val layout: CollapsedBottomBarLayoutSnapshot?
    )

    private data class CollapsedBottomBarLayoutSnapshot(
        val height: Int,
        val topMargin: Int?,
        val bottomMargin: Int?
    )

    private data class WeTypeWindowState(
        var blurApplyToken: Int = 0,
        var blurEligible: Boolean = false,
        var windowVisible: Boolean = false,
        var backgroundCarrier: View? = null,
        var inputMethodService: Any? = null,
        var heightChangeListener: View.OnLayoutChangeListener? = null,
        var registeredViews: MutableList<View> = mutableListOf(),
        var computedVisibleImeHeightPx: Int? = null,
        var bottomLeftHardwareCornerRadius: Float? = null,
        var bottomRightHardwareCornerRadius: Float? = null,
        var hardwareViewIds: IntArray? = null,
        var floatPopupWindow: Any? = null,
        var floatPopupDecor: ViewGroup? = null,
        var floatPopupContent: View? = null,
        var floatPopupCarrier: View? = null,
        var floatPopupHighlight: View? = null,
        var floatPopupOriginalBg: Drawable? = null,
        var floatPopupRegisteredViews: MutableList<View> = mutableListOf(),
        var floatPopupHeightChangeListener: View.OnLayoutChangeListener? = null,
        var floatPopupBackgroundApplyToken: Int = 0,
        var floatPopupClearedBackgrounds: MutableMap<View, Drawable?> = IdentityHashMap(),
        var floatPopupClearedImages: MutableMap<ImageView, Drawable?> = IdentityHashMap(),
        var floatPopupSetterLogKeys: MutableSet<String> = LinkedHashSet(),
        var floatPopupOpaqueSnapshotLogged: Boolean = false,
        var floatPopupHiddenBottomViews: MutableMap<View, FloatHiddenBottomViewState> = IdentityHashMap(),
        var floatPopupLastRefreshUptimeMs: Long = 0L,
        var floatPopupLastRefreshReason: String? = null,
        var windowBackgroundLastScheduleUptimeMs: Long = 0L,
        var windowBackgroundPending: Boolean = false,
        var windowBackgroundLastApplyUptimeMs: Long = 0L,
        var windowBackgroundSignature: WindowBackgroundSignature? = null
    )

    private data class BackgroundDrawableResult(
        val drawable: Drawable,
        val hasBlur: Boolean
    )

    private data class WindowBackgroundSignature(
        val top: Int,
        val height: Int,
        val decorWidth: Int,
        val cornerRadii: WeTypeCornerRadii,
        val color: Int,
        val colorsHash: Int,
        val blurRadius: Int,
        val edgeHighlightEnabled: Boolean,
        val edgeHighlightIntensity: Int,
        val gradientEffect: Int,
        val gradientAngle: Int,
        val gradientCenterX: Int,
        val gradientCenterY: Int,
        val gradientRadius: Int,
        val gradientBalance: Int,
        val wallpaperTarget: String,
        val wallpaperEnabled: Boolean,
        val wallpaperPath: String,
        val wallpaperAlpha: Int
    )

    private data class WeTypeViewSnapshot(
        val locationY: Int,
        val top: Int,
        val height: Int,
        val measuredHeight: Int,
        val visibility: Int,
        val isShown: Boolean
    ) {
        fun hasVisibleHeight(): Boolean = visibility == View.VISIBLE && isShown && height > 0
    }

    private data class WeTypeWindowSnapshot(
        val decorView: WeTypeViewSnapshot?,
        val candidatesFrame: WeTypeViewSnapshot?,
        val inputFrame: WeTypeViewSnapshot?,
        val inputView: WeTypeViewSnapshot?
    ) {
        fun isLayoutReady(): Boolean {
            val decorReady = (decorView?.height ?: 0) > 0
            val contentReady = listOf(candidatesFrame, inputFrame, inputView)
                .any { snapshot -> snapshot != null && (snapshot.height > 0 || snapshot.measuredHeight > 0) }
            return decorReady && contentReady
        }

        fun backgroundTop(visibleImeHeightPx: Int?): Int? =
            resolvedBackgroundTop(visibleImeHeightPx)

        fun hasResolvedBackgroundBounds(visibleImeHeightPx: Int?): Boolean =
            resolvedBackgroundTop(visibleImeHeightPx) != null

        private fun resolvedBackgroundTop(visibleImeHeightPx: Int?): Int? {
            val decorHeight = decorView?.height ?: return null
            if (decorHeight <= 0) return null
            if (visibleImeHeightPx != null &&
                visibleImeHeightPx > WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX &&
                visibleImeHeightPx < decorHeight
            ) {
                return (decorHeight - visibleImeHeightPx).coerceIn(0, decorHeight)
            }

            val bounds = visibleContentBounds() ?: return null
            val top = bounds.first
            val bottom = bounds.second.coerceIn(0, decorHeight)
            val contentSpan = (bottom - top).coerceAtLeast(0)
            if (contentSpan <= WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX) return null
            if (top <= 0 || top >= decorHeight) return null
            return top.coerceIn(0, decorHeight)
        }

        private fun visibleContentBounds(): Pair<Int, Int>? {
            val bounds = listOf(candidatesFrame, inputFrame, inputView)
                .filter { snapshot -> snapshot?.hasVisibleHeight() == true }
                .mapNotNull { snapshot ->
                    val resolved = snapshot ?: return@mapNotNull null
                    val top = resolved.locationY.takeIf { it > 0 }
                        ?: resolved.top.takeIf { it > 0 }
                        ?: 0
                    top to (top + resolved.height)
                }
            if (bounds.isEmpty()) return null
            return bounds.minOf { it.first } to bounds.maxOf { it.second }
        }
    }

    private val weTypeWindowStates = WeakHashMap<Any, WeTypeWindowState>()

    @Volatile
    private var panelHideEnabled = false

    @Volatile
    private var panelHideActive = false

    @Volatile
    private var panelRootView: View? = null

    @Volatile
    private var activePanelClassName: String? = null

    @Volatile
    private var activePanelViewReference: WeakReference<View>? = null

    @Volatile
    private var activePanelActivatedUptimeMs = 0L

    @Volatile
    private var hostToolbarEditViewReference: WeakReference<View>? = null

    @Volatile
    private var hostToolbarEditSuppressUntilMs = 0L

    private data class PanelAlphaLease(val originalAlpha: Float, val appliedAlpha: Float)
    private data class ReparentedTranslatingView(
        val translatingView: View,
        val originalParent: ViewGroup,
        val originalIndex: Int,
        val originalLayoutParams: ViewGroup.LayoutParams
    )
    private val referenceUnderlayAlphaLeases = WeakHashMap<View, PanelAlphaLease>()
    private val clipboardOverlayAlphaLeases = WeakHashMap<View, PanelAlphaLease>()
    private val settingPanelAlphaLeases = WeakHashMap<View, PanelAlphaLease>()
    private val reparentedTranslatingViews = mutableListOf<ReparentedTranslatingView>()

    private val panelTransitionLogUptimeMs = HashMap<String, Long>()
    private val settingOpaqueDiagLastUptimeMs = HashMap<String, Long>()

    @Volatile
    private var translationOverlayLease: TranslationOverlayLeasePolicy.Lease? = null

    @Volatile
    private var translationOverlayViewReference: WeakReference<View>? = null

    @Volatile
    private var translationOverlayGeneration = 0L

    @Volatile
    private var lastPanelRefreshViewReference: WeakReference<View>? = null

    @Volatile
    private var lastPanelRefreshUptimeMs = 0L

    @Volatile
    private var lastPanelRefreshWasReady = false

    @Volatile
    private var panelAddViewHookInstalled = false

    @Volatile
    private var panelVisibilityHookInstalled = false

    @Volatile
    private var currentInputMethodService: Any? = null

    private data class PanelBackgroundLease(
        var original: Drawable?,
        var applied: Drawable
    )
    private val panelSurfaceBackgrounds = WeakHashMap<View, PanelBackgroundLease>()
    private val panelChromeAttachListeners = WeakHashMap<View, View.OnAttachStateChangeListener>()
    private val panelChromePreDrawListeners = WeakHashMap<View, ViewTreeObserver.OnPreDrawListener>()
    private val panelSurfaceBackgroundGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private val settingKeyboardOpaqueBackgroundGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private var numericOwnerDiagCount = 0
    private val floatPopupContentSetterGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private val floatPopupWindowBackgroundGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }



    fun hookWindowBlur() {
        runCatching {
            val inputMethodService = loadClassOrNull("android.inputmethodservice.InputMethodService")
                ?: error("Failed to load InputMethodService")

            inputMethodService.getMethod(
                "onStartInputView",
                EditorInfo::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                val inputMethodService = param.thisObject ?: return@hookAfter
                onWindowStage(inputMethodService, "onStartInputView")
            }
            runCatching {
                inputMethodService.getMethod("onWindowShown").hookAfter { param ->
                    val service = param.thisObject ?: return@hookAfter
                    onWindowStage(service, "onWindowShown")
                }
            }
            runCatching {
                inputMethodService.getMethod("updateFullscreenMode").hookAfter { param ->
                    val service = param.thisObject ?: return@hookAfter
                    onWindowStage(service, "updateFullscreenMode")
                }
            }
            inputMethodService.getMethod(
                "onComputeInsets",
                InputMethodService.Insets::class.java
            ).hookAfter { param ->
                val service = param.thisObject ?: return@hookAfter
                onComputeInsets(service, param.args.getOrNull(0) as? InputMethodService.Insets)
            }
            runCatching {
                inputMethodService.getMethod("onWindowHidden").hookAfter { param ->
                    val service = param.thisObject ?: return@hookAfter
                    onWindowInactive(service, removeCarrier = false, reason = "onWindowHidden")
                }
            }
            runCatching {
                inputMethodService.getMethod("hideWindow").hookAfter { param ->
                    val service = param.thisObject ?: return@hookAfter
                    onWindowInactive(service, removeCarrier = false, reason = "hideWindow")
                }
            }
            runCatching {
                inputMethodService.getMethod("onDestroy").hookAfter { param ->
                    val service = param.thisObject ?: return@hookAfter
                    onWindowInactive(service, removeCarrier = true, reason = "onDestroy")
                }
            }
            hookConcreteImeServiceWindowLifecycle()
            hookPanelSurfaceBackgroundSetters()
            hookViewGroupAddView()
            hookPanelVisibilityChanges()
            Log.i("Success: Hook WeType window blur")
        }.onFailure {
            Log.i("Failed: Hook WeType window blur")
            Log.i(it)
        }
    }

    fun onAppearanceRuntimeDisabled() {
        currentInputMethodService?.let { service ->
            onWindowInactive(service, removeCarrier = true, reason = "appearanceDisabled")
        }
        wallpaperBitmapCache.clear()
        Log.i("Success: WeType appearance runtime disabled — window caches cleared")
    }

    fun hookWindowCorner() {
        runCatching {
            val inputMethodService = loadClassOrNull("android.inputmethodservice.InputMethodService")
                ?: error("Failed to load InputMethodService")

            inputMethodService.getMethod("onCreate").hookAfter { param ->
                val service = param.thisObject ?: return@hookAfter
                applyWindowCorner(service)
            }
            inputMethodService.getMethod(
                "onStartInputView",
                EditorInfo::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                val service = param.thisObject ?: return@hookAfter
                applyWindowCorner(service)
            }
            runCatching {
                inputMethodService.getMethod("onWindowShown").hookAfter { param ->
                    val service = param.thisObject ?: return@hookAfter
                    applyWindowCorner(service)
                }
            }
            hookConcreteImeServiceCornerLifecycle()
            Log.i("Success: Hook WeType window corner")
        }.onFailure {
            Log.i("Failed: Hook WeType window corner")
            Log.i(it)
        }
    }

    private fun hookConcreteImeServiceWindowLifecycle() {
        val serviceClass = loadClassOrNull(WETYPE_HLD_SERVICE_CLASS)
            ?: error("Failed to load $WETYPE_HLD_SERVICE_CLASS")
        var hookCount = 0

        serviceClass.declaredMethods.forEach { method ->
            when {
                method.name == "onStartInputView" &&
                    method.parameterTypes.contentEquals(
                        arrayOf(EditorInfo::class.java, Boolean::class.javaPrimitiveType)
                    ) -> {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        param.thisObject?.let { onWindowStage(it, "onStartInputView") }
                    }
                    hookCount++
                }
                method.name == "onWindowShown" && method.parameterTypes.isEmpty() -> {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        param.thisObject?.let { onWindowStage(it, "onWindowShown") }
                    }
                    hookCount++
                }
                method.name == "updateFullscreenMode" && method.parameterTypes.isEmpty() -> {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        param.thisObject?.let { onWindowStage(it, "updateFullscreenMode") }
                    }
                    hookCount++
                }
                method.name == "onComputeInsets" &&
                    method.parameterTypes.contentEquals(arrayOf(InputMethodService.Insets::class.java)) -> {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        val service = param.thisObject ?: return@hookAfter
                        onComputeInsets(
                            service,
                            param.args.getOrNull(0) as? InputMethodService.Insets
                        )
                    }
                    hookCount++
                }
                method.name == "onWindowHidden" && method.parameterTypes.isEmpty() -> {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        param.thisObject?.let { onWindowInactive(it, removeCarrier = false, reason = "onWindowHidden") }
                    }
                    hookCount++
                }
                method.name == "hideWindow" && method.parameterTypes.isEmpty() -> {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        param.thisObject?.let { onWindowInactive(it, removeCarrier = false, reason = "hideWindow") }
                    }
                    hookCount++
                }
                method.name == "onDestroy" && method.parameterTypes.isEmpty() -> {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        param.thisObject?.let { onWindowInactive(it, removeCarrier = true, reason = "onDestroy") }
                    }
                    hookCount++
                }
            }
        }
        Log.i("Success: Hook concrete WxHldService window lifecycle count=$hookCount")
    }

    private fun hookConcreteImeServiceCornerLifecycle() {
        val serviceClass = loadClassOrNull(WETYPE_HLD_SERVICE_CLASS)
            ?: error("Failed to load $WETYPE_HLD_SERVICE_CLASS")
        var hookCount = 0
        serviceClass.declaredMethods.forEach { method ->
            val matches = (method.name == "onCreate" && method.parameterTypes.isEmpty()) ||
                (method.name == "onWindowShown" && method.parameterTypes.isEmpty()) ||
                (method.name == "onStartInputView" &&
                    method.parameterTypes.contentEquals(
                        arrayOf(EditorInfo::class.java, Boolean::class.javaPrimitiveType)
                    ))
            if (!matches) return@forEach
            method.isAccessible = true
            method.hookAfter { param -> param.thisObject?.let(::applyWindowCorner) }
            hookCount++
        }
        Log.i("Success: Hook concrete WxHldService corner lifecycle count=$hookCount")
    }

    private fun onComputeInsets(inputMethodService: Any, insets: InputMethodService.Insets?) {
                runCatching {
                    if (!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) {
                        onWindowInactive(inputMethodService, removeCarrier = true, reason = "appearanceDisabled")
                        return@runCatching
                    }
                    val state = getWindowState(inputMethodService)
                    val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return@runCatching
            val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return@runCatching
            val rootHeight = window.decorView.rootView?.height?.takeIf { it > 0 }
                ?: window.decorView.height.takeIf { it > 0 }
                ?: return@runCatching
            val visibleTopInsets = insets?.visibleTopInsets ?: return@runCatching
            val visibleImeHeight = (rootHeight - visibleTopInsets).coerceAtLeast(0)
            val previousVisibleImeHeight = state.computedVisibleImeHeightPx
            state.computedVisibleImeHeightPx = visibleImeHeight

            if (!state.windowVisible) return@runCatching
            if (visibleImeHeight <= WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX) {
                if (hasUsableImeContentBounds(inputMethodService)) {
                    state.computedVisibleImeHeightPx = null
                    if (state.blurEligible) scheduleWindowBlur(inputMethodService)
                    return@runCatching
                }
                val wasExpanded = previousVisibleImeHeight
                    ?.let { it > WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX } != false
                if (wasExpanded) state.blurApplyToken++
                hideBackgroundCarrier(state)
                return@runCatching
            }
            if (visibleImeHeight == previousVisibleImeHeight) return@runCatching
            if (state.blurEligible) scheduleWindowBlur(inputMethodService)
        }.onFailure {
            Log.i("Failed: Track WeType visible IME height")
            Log.i(it)
        }
    }

    private fun onWindowStage(inputMethodService: Any, stage: String) {
        if (stage == "onStartInputView") {
            ModernExpandedCandidateHooks.onImeLifecycleBoundary(stage)
        }
        if (!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) {
            onWindowInactive(inputMethodService, removeCarrier = true, reason = "appearanceDisabled")
            return
        }
        runCatching {
            currentInputMethodService = inputMethodService
            val state = getWindowState(inputMethodService)
            when (stage) {
                "onStartInputView" -> {
                    panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
                    state.computedVisibleImeHeightPx = null
                    state.blurEligible = state.windowVisible
                }
                "onWindowShown" -> {
                    state.windowVisible = true
                    state.blurEligible = true
                    state.computedVisibleImeHeightPx = null
                }
                "updateFullscreenMode" -> {
                    if (!state.windowVisible) return@runCatching
                    state.blurEligible = true
                }
            }

            if (!state.blurEligible) return@runCatching
            scheduleWindowBlur(inputMethodService)
        }.onFailure {
            Log.i("Failed: Handle WeType window stage")
            Log.i(it)
        }
    }

    private fun scheduleWindowBlur(inputMethodService: Any) {
        val state = getWindowState(inputMethodService)
        if (!state.windowVisible) return
        val now = SystemClock.uptimeMillis()
        val quickRepeat = now - state.windowBackgroundLastScheduleUptimeMs in 0..WETYPE_WINDOW_BLUR_REFRESH_DEDUP_MS
        state.windowBackgroundLastScheduleUptimeMs = now
        if (quickRepeat && hasStableWindowBackgroundCarrier(state)) {
            if (!state.windowBackgroundPending) {
                state.windowBackgroundPending = true
                val token = ++state.blurApplyToken
                mainHandler.postDelayed(
                    {
                        val latestState = getWindowState(inputMethodService)
                        latestState.windowBackgroundPending = false
                        applyWindowBlurWhenReady(inputMethodService, token, 0)
                    },
                    WETYPE_WINDOW_BLUR_COALESCE_DELAY_MS
                )
            }
            return
        }
        state.windowBackgroundPending = false
        val token = ++state.blurApplyToken
        applyWindowBlurWhenReady(inputMethodService, token, 0)
    }

    private fun hasStableWindowBackgroundCarrier(state: WeTypeWindowState): Boolean {
        val carrier = state.backgroundCarrier ?: return false
        return carrier.isAttachedToWindow &&
            carrier.visibility == View.VISIBLE &&
            carrier.background != null
    }

    private fun applyWindowBlurWhenReady(inputMethodService: Any, token: Int, attempt: Int) {
        if (!isMainThread()) {
            mainHandler.post { applyWindowBlurWhenReady(inputMethodService, token, attempt) }
            return
        }
        runCatching {
            val state = getWindowState(inputMethodService)
            if (!WeTypeSettings.isAppearanceEnabledXposed()) {
                onWindowInactive(inputMethodService, removeCarrier = true, reason = "appearanceDisabled")
                return
            }
            if (state.blurApplyToken != token) return
            if (!state.windowVisible || !state.blurEligible) return

            val context = inputMethodService as? Context ?: return
            val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return
            val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return
            val decorView = window.decorView
            val snapshot = collectWindowSnapshot(inputMethodService) ?: return

            if (shouldHideBackground(inputMethodService, decorView, state)) {
                hideBackgroundCarrier(state)
                return
            }

            if (snapshot.isLayoutReady() && snapshot.hasResolvedBackgroundBounds(state.computedVisibleImeHeightPx)) {
                val applied = applyBackgroundCarrier(inputMethodService, window, decorView, context, state, snapshot)
                if (applied) {
                    state.windowBackgroundLastApplyUptimeMs = SystemClock.uptimeMillis()
                    Log.i(
                        "Success: Apply WeType window background radius=" +
                            WeTypeSettings.getBlurRadiusXposed(context)
                    )
                    scheduleBackgroundSettle(inputMethodService, token, WETYPE_BACKGROUND_SETTLE_RETRY)
                }
                return
            }

            keepBackgroundCarrierDuringTransientLayout(state)
            if (attempt >= WETYPE_BLUR_APPLY_MAX_RETRY) return
            decorView.postDelayed(
                { applyWindowBlurWhenReady(inputMethodService, token, attempt + 1) },
                WETYPE_BACKGROUND_RETRY_DELAY_MS * (attempt + 1)
            )
        }.onFailure {
            Log.i("Failed: Apply WeType window blur")
            Log.i(it)
        }
    }

    private fun scheduleBackgroundSettle(inputMethodService: Any, token: Int, remaining: Int) {
        if (remaining <= 0) return
        if (!isMainThread()) {
            mainHandler.post { scheduleBackgroundSettle(inputMethodService, token, remaining) }
            return
        }
        runCatching {
            val state = getWindowState(inputMethodService)
            if (state.blurApplyToken != token) return
            if (!state.windowVisible || !state.blurEligible) return

            val context = inputMethodService as? Context ?: return
            val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return
            val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return
            val decorView = window.decorView

            decorView.postDelayed({
                runCatching {
                    val latestState = getWindowState(inputMethodService)
                    if (latestState.blurApplyToken != token) return@runCatching
                    if (!latestState.windowVisible || !latestState.blurEligible) return@runCatching

                    val latestSoftInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return@runCatching
                    val latestWindow = latestSoftInputWindow.invokeMethodAs<Window>("getWindow") ?: return@runCatching
                    val latestDecorView = latestWindow.decorView
                    val snapshot = collectWindowSnapshot(inputMethodService) ?: return@runCatching
                    if (shouldHideBackground(inputMethodService, latestDecorView, latestState)) {
                        hideBackgroundCarrier(latestState)
                        scheduleBackgroundSettle(inputMethodService, token, remaining - 1)
                        return@runCatching
                    }
                    if (!snapshot.isLayoutReady() ||
                        !snapshot.hasResolvedBackgroundBounds(latestState.computedVisibleImeHeightPx)
                    ) {
                        keepBackgroundCarrierDuringTransientLayout(latestState)
                        scheduleBackgroundSettle(inputMethodService, token, remaining - 1)
                        return@runCatching
                    }
                    applyBackgroundCarrier(inputMethodService, latestWindow, latestDecorView, context, latestState, snapshot)
                    scheduleBackgroundSettle(inputMethodService, token, remaining - 1)
                }.onFailure {
                    Log.i("Failed: Settle WeType background carrier")
                    Log.i(it)
                }
            }, WETYPE_BACKGROUND_RETRY_DELAY_MS)
        }
    }

    private fun applyWindowCorner(inputMethodService: Any) {
        if (!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) return
        if (!isMainThread()) {
            mainHandler.post { applyWindowCorner(inputMethodService) }
            return
        }
        runCatching {
            val state = getWindowState(inputMethodService)
            val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return
            val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return
            val decorView = window.decorView
            val cornerRadii = resolveCornerRadii(decorView, decorView.context, state)
            applyContinuousCornerOutline(decorView, cornerRadii)
        }
    }

    fun hookFloatKeyboardBlur() {
        runCatching {
            val popupWindowClass = loadClassOrNull("android.widget.PopupWindow")
                ?: error("PopupWindow unavailable")
            var popupMethods = 0

            fun hookPopupShow(name: String, vararg parameterTypes: Class<*>) {
                runCatching {
                    popupWindowClass.getMethod(name, *parameterTypes).hookAfter { param ->
                        val popup = param.thisObject ?: return@hookAfter
                        onFloatingPopupShown(popup)
                    }
                    popupMethods++
                }
            }

            // Match the reference APK exactly: four public show overloads and dismiss.
            hookPopupShow(
                "showAtLocation",
                View::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!
            )
            hookPopupShow(
                "showAtLocation",
                IBinder::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!
            )
            hookPopupShow(
                "showAsDropDown",
                View::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!
            )
            hookPopupShow(
                "showAsDropDown",
                View::class.java,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!,
                Int::class.javaPrimitiveType!!
            )
            runCatching {
                popupWindowClass.getMethod("dismiss").hookAfter { param ->
                    val popup = param.thisObject ?: return@hookAfter
                    onFloatingPopupDismissed(popup)
                }
                popupMethods++
            }
            if (popupMethods == 0) {
                Log.i("Diagnostic: WeType 3.5.2 popup descriptor lookup fail-closed no PopupWindow hooks")
            }
            Log.i("Success: Hook WeType float keyboard blur reference popupMethods=$popupMethods")
        }.onFailure {
            Log.i("Diagnostic: WeType 3.5.2 popup descriptor lookup fail-closed ${it.message.orEmpty()}")
            Log.i("Failed: Hook WeType float keyboard blur")
            Log.i(it)
        }

        runCatching {
            // Keep only WindowManagerGlobal, but resolve the platform's actual addView signature.
            // Some ROMs add extra parameters (v80's exact 4-arg lookup failed on this device).
            val windowManagerGlobal = loadClassOrNull("android.view.WindowManagerGlobal")
                ?: error("WindowManagerGlobal unavailable")
            val method = (windowManagerGlobal.declaredMethods.asSequence() + windowManagerGlobal.methods.asSequence())
                .firstOrNull { candidate ->
                    candidate.name == "addView" &&
                        candidate.parameterTypes.size >= 2 &&
                        View::class.java.isAssignableFrom(candidate.parameterTypes[0]) &&
                        ViewGroup.LayoutParams::class.java.isAssignableFrom(candidate.parameterTypes[1])
                } ?: error("WindowManagerGlobal.addView(View, LayoutParams, ...) not found")
            method.isAccessible = true
            method.hookAfter { param ->
                val view = param.args.getOrNull(0) as? View ?: return@hookAfter
                onFloatingPopupViaWindowManager(view)
            }
            Log.i(
                "Success: Hook WeType float keyboard WindowManagerGlobal " +
                    method.parameterTypes.joinToString(prefix = "addView(", postfix = ")") { it.simpleName }
            )
        }.onFailure {
            Log.i("Diagnostic: WeType 3.5.2 popup descriptor lookup fail-closed ${it.message.orEmpty()}")
            Log.i("Failed: Hook WeType float keyboard WindowManagerGlobal entry")
            Log.i(it)
        }
    }

    private fun keepFloatPopupWindowBackgroundTransparent(param: HookParam) {
        if (floatPopupWindowBackgroundGuard.get() == true) return
        val popupWindow = param.thisObject ?: return
        val state = synchronized(weTypeWindowStates) {
            weTypeWindowStates.values.firstOrNull { it.floatPopupWindow === popupWindow }
        } ?: return
        if (state.floatPopupDecor == null || state.floatPopupContent == null) return
        param.args[0] = ColorDrawable(Color.TRANSPARENT)
    }

    private fun onFloatingPopupViaWindowManager(view: View) {
        runCatching {
            if (!containsFloatPackageView(view) || !containsFloatKeyboardView(view)) return@runCatching
            val contentView = if (view is ViewGroup && view.childCount > 0) view.getChildAt(0) else view
            synchronized(weTypeWindowStates) {
                for ((inputMethodService, state) in weTypeWindowStates) {
                    if (!state.windowVisible) continue
                    applyFloatKeyboardBlur(inputMethodService, view, contentView, state)
                    break
                }
            }
        }.onFailure {
            Log.i("Failed: Process floating keyboard WindowManager view")
            Log.i(it)
        }
    }

    private fun onFloatingPopupShown(popupWindow: Any) {
        runCatching {
            val contentView = popupWindow.invokeMethodAs<View>("getContentView") ?: return@runCatching
            val rootMatches = contentView.javaClass.name.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX)
            val keyboardMatches = containsFloatKeyboardView(contentView)
            if (!rootMatches) return@runCatching
            if (!keyboardMatches) return@runCatching
            synchronized(weTypeWindowStates) {
                for ((inputMethodService, state) in weTypeWindowStates) {
                    if (!state.windowVisible) continue
                    applyFloatKeyboardBlur(inputMethodService, popupWindow, contentView, state)
                    break
                }
            }
        }.onFailure {
            Log.i("Failed: Process floating keyboard popup")
            Log.i(it)
        }
    }

    private fun onFloatingPopupDismissed(popupWindow: Any) {
        runCatching {
            synchronized(weTypeWindowStates) {
                for (state in weTypeWindowStates.values) {
                    if (state.floatPopupWindow === popupWindow) {
                        removeFloatKeyboardCarrier(state)
                        break
                    }
                }
            }
        }
    }

    private fun applyFloatKeyboardBlur(
        inputMethodService: Any,
        popupWindow: Any,
        contentView: View,
        state: WeTypeWindowState
    ) {
        if (!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) {
            removeFloatKeyboardCarrier(state)
            return
        }
        val decorGroup = contentView.parent as? ViewGroup ?: return
        if (state.floatPopupDecor === decorGroup || state.floatPopupContent === contentView) {
            // PopupWindow and WindowManager hooks can report the same popup through different
            // wrapper objects. Keep the real PopupWindow for dismiss/background restoration,
            // but never tear down and rebuild the blur tree twice.
            if (runCatching { popupWindow.invokeMethodAs<View>("getContentView") }.getOrNull() != null) {
                state.floatPopupWindow = popupWindow
            }
            return
        }
        if (state.floatPopupWindow === popupWindow) return
        removeFloatKeyboardCarrier(state)

        val context = contentView.context
        val originalBg = runCatching { popupWindow.invokeMethodAs<Drawable>("getBackground") }.getOrNull()
        state.floatPopupBackgroundApplyToken++

        state.floatPopupWindow = popupWindow
        state.floatPopupDecor = decorGroup
        state.floatPopupContent = contentView
        state.floatPopupOriginalBg = originalBg
        state.floatPopupSetterLogKeys.clear()
        state.floatPopupOpaqueSnapshotLogged = false
        state.inputMethodService = inputMethodService

        ensureFloatPopupWindowTransparent(state, popupWindow)
        clearFloatKeyboardReferenceTree(decorGroup, state)
        clearFloatKeyboardReferenceTree(contentView, state)

        val cornerRadiusPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCornerRadiusXposed(context).toFloat(),
            context.resources.displayMetrics
        )
        val cornerRadii = WeTypeCornerRadii.uniform(cornerRadiusPx)
        val initialHeight = resolveFloatPopupHeight(decorGroup, contentView)
        val carrier = createFloatOverlayView(context, "WeTypeBlurCarrier_Float")
        val highlight = createFloatOverlayView(context, "WeTypeBlurHighlight_Float")

        decorGroup.addView(
            carrier,
            0,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                initialHeight
            )
        )
        decorGroup.addView(
            highlight,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                initialHeight
            )
        )

        state.floatPopupCarrier = carrier
        state.floatPopupHighlight = highlight

        applyContinuousCornerOutline(carrier, cornerRadii)
        applyContinuousCornerOutline(highlight, cornerRadii)
        applyFloatCarrierBackground(carrier, decorGroup, context, cornerRadii)
        applyFloatHighlightBackground(highlight, context, cornerRadii)
        carrier.visibility = View.VISIBLE
        highlight.visibility = View.VISIBLE
        setupFloatKeyboardHeightListener(inputMethodService, context, state, contentView, cornerRadii)
        Log.i(
            "Success: Apply WeType float keyboard blur content=${contentView.javaClass.name} " +
                "decor=${decorGroup.javaClass.name} radius=${WeTypeSettings.getBlurRadiusXposed(context)}"
        )
    }

    private fun createFloatOverlayView(context: Context, tagValue: String): View = View(context).apply {
        tag = tagValue
        isClickable = false
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun resolveFloatPopupHeight(decorGroup: ViewGroup, contentView: View): Int =
        listOf(
            decorGroup.height,
            decorGroup.measuredHeight,
            contentView.height,
            contentView.measuredHeight
        ).firstOrNull { it > 0 } ?: 1

    private fun applyFloatCarrierBackground(
        carrier: View,
        decorGroup: ViewGroup,
        context: Context,
        cornerRadii: WeTypeCornerRadii
    ) {
        val result = createFloatBackgroundDrawableResult(
            targetView = decorGroup,
            context = context,
            cornerRadii = cornerRadii
        )
        carrier.background = result.drawable
    }

    private fun applyFloatHighlightBackground(
        highlight: View,
        context: Context,
        cornerRadii: WeTypeCornerRadii
    ) {
        if (!WeTypeSettings.isEdgeHighlightEnabledXposed(context)) return
        val color = WeTypeSettings.getCurrentBackgroundColorXposed(context)
        val edgeHighlightIntensity = WeTypeSettings.getEdgeHighlightIntensityXposed(context)
        highlight.background = WeTypeBloomStrokeDrawable(
            context = context,
            cornerRadii = cornerRadii,
            surfaceColor = color,
            intensityScale = edgeHighlightIntensity / 100f
        )
        highlight.invalidate()
    }

    private fun ensureFloatPopupWindowTransparent(state: WeTypeWindowState, popupWindow: Any? = state.floatPopupWindow) {
        popupWindow ?: return
        val previousGuard = floatPopupWindowBackgroundGuard.get() == true
        floatPopupWindowBackgroundGuard.set(true)
        try {
            runCatching { popupWindow.invokeMethodAs<Any>("setBackgroundDrawable", ColorDrawable(Color.TRANSPARENT)) }
        } finally {
            floatPopupWindowBackgroundGuard.set(previousGuard)
        }
    }

    private fun removeFloatKeyboardCarrier(
        state: WeTypeWindowState,
        restoreHostBackgrounds: Boolean = true
    ) {
        state.floatPopupBackgroundApplyToken++
        state.floatPopupRegisteredViews.forEach { view ->
            state.floatPopupHeightChangeListener?.let { view.removeOnLayoutChangeListener(it) }
        }
        state.floatPopupRegisteredViews.clear()

        state.floatPopupHighlight?.let { highlight ->
            runCatching { (highlight.parent as? ViewGroup)?.removeView(highlight) }
        }
        state.floatPopupCarrier?.let { carrier ->
            runCatching { (carrier.parent as? ViewGroup)?.removeView(carrier) }
        }
        if (restoreHostBackgrounds) {
            restoreFloatKeyboardBackgrounds(state)
        } else {
            state.floatPopupClearedBackgrounds.clear()
            state.floatPopupClearedImages.clear()
        }
        state.floatPopupWindow = null
        state.floatPopupDecor = null
        state.floatPopupContent = null
        state.floatPopupCarrier = null
        state.floatPopupHighlight = null
        state.floatPopupOriginalBg = null
        state.floatPopupHeightChangeListener = null
        state.floatPopupSetterLogKeys.clear()
        state.floatPopupOpaqueSnapshotLogged = false
        state.floatPopupLastRefreshUptimeMs = 0L
        state.floatPopupLastRefreshReason = null
    }

    private fun setupFloatKeyboardHeightListener(
        inputMethodService: Any,
        context: Context,
        state: WeTypeWindowState,
        contentView: View,
        cornerRadii: WeTypeCornerRadii
    ) {
        state.floatPopupRegisteredViews.forEach { view ->
            state.floatPopupHeightChangeListener?.let { view.removeOnLayoutChangeListener(it) }
        }
        state.floatPopupRegisteredViews.clear()

        val listener = View.OnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            val oldHeight = oldBottom - oldTop
            val newHeight = bottom - top

            runCatching {
                if (!state.windowVisible) return@runCatching
                if (state.floatPopupWindow == null) {
                    removeFloatKeyboardCarrier(state)
                    return@runCatching
                }
                val decor = state.floatPopupDecor ?: return@runCatching
                val content = state.floatPopupContent ?: contentView
                val heightChanged = oldHeight != newHeight
                clearFloatKeyboardReferenceTree(decor, state)
                clearFloatKeyboardReferenceTree(content, state)
                if (heightChanged) {
                    val decorHeight = resolveFloatPopupHeight(decor, content)
                    updateFloatOverlayLayout(state.floatPopupCarrier, decorHeight)
                    updateFloatOverlayLayout(state.floatPopupHighlight, decorHeight)
                    state.floatPopupCarrier?.let { carrier ->
                        applyFloatCarrierBackground(carrier, decor, context, cornerRadii)
                    }
                    state.floatPopupHighlight?.let { highlight ->
                        applyFloatHighlightBackground(highlight, context, cornerRadii)
                    }
                }
                state.inputMethodService = inputMethodService
            }.onFailure {
                Log.i("Failed: Resize float keyboard carrier on height change")
                Log.i(it)
            }
        }
        state.floatPopupHeightChangeListener = listener
        contentView.addOnLayoutChangeListener(listener)
        state.floatPopupRegisteredViews.add(contentView)
        (contentView.parent as? View)?.also { parent ->
            parent.addOnLayoutChangeListener(listener)
            state.floatPopupRegisteredViews.add(parent)
        }
    }

    private fun scheduleFloatKeyboardBackgroundRefresh(
        state: WeTypeWindowState,
        decor: ViewGroup,
        content: View,
        context: Context,
        cornerRadii: WeTypeCornerRadii,
        reason: String
    ) {
        val now = SystemClock.uptimeMillis()
        val quickRepeat = now - state.floatPopupLastRefreshUptimeMs in 0..WETYPE_FLOAT_REFRESH_DEDUP_MS
        ensureFloatPopupWindowTransparent(state)
        val mustRefresh = reason == "addView" || reason == "setter" || reason == "visibility"
        if (state.floatPopupDecor === decor &&
            state.floatPopupContent === content &&
            quickRepeat &&
            !mustRefresh &&
            state.floatPopupLastRefreshReason == reason
        ) return
        state.floatPopupLastRefreshUptimeMs = now
        state.floatPopupLastRefreshReason = reason
        val token = ++state.floatPopupBackgroundApplyToken
        val passes = when (reason) {
            "initial" -> WETYPE_FLOAT_REFRESH_INITIAL_DELAYS_MS
            "addView" -> WETYPE_FLOAT_REFRESH_ADD_VIEW_DELAYS_MS
            "visibility", "setter" -> WETYPE_FLOAT_REFRESH_VISIBILITY_DELAYS_MS
            else -> WETYPE_FLOAT_REFRESH_REATTACH_DELAYS_MS
        }
        passes.forEach { delay ->
            mainHandler.postDelayed({
                if (state.floatPopupBackgroundApplyToken != token) return@postDelayed
                if (state.floatPopupWindow == null || state.floatPopupDecor !== decor) return@postDelayed
                runCatching {
                    if (!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) {
                        removeFloatKeyboardCarrier(state)
                        return@runCatching
                    }
                    ensureFloatPopupWindowTransparent(state)
                    clearFloatKeyboardReferenceTree(decor, state)
                    if (!isViewInside(content, decor)) clearFloatKeyboardReferenceTree(content, state)
                    val height = resolveFloatPopupHeight(decor, content)
                    updateFloatOverlayLayout(state.floatPopupCarrier, height)
                    updateFloatOverlayLayout(state.floatPopupHighlight, height)
                    state.floatPopupCarrier?.let { applyFloatCarrierBackground(it, decor, context, cornerRadii) }
                    state.floatPopupHighlight?.let { applyFloatHighlightBackground(it, context, cornerRadii) }
                }.onFailure {
                    Log.i("Failed: Refresh float keyboard background after $reason")
                    Log.i(it)
                }
            }, delay)
        }
    }

    private fun scheduleFloatKeyboardBackgroundRefreshForView(
        state: WeTypeWindowState,
        view: View,
        reason: String
    ) {
        val decor = state.floatPopupDecor ?: return
        val content = state.floatPopupContent ?: view
        val context = content.context
        val cornerRadiusPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCornerRadiusXposed(context).toFloat(),
            context.resources.displayMetrics
        )
        scheduleFloatKeyboardBackgroundRefresh(
            state,
            decor,
            content,
            context,
            WeTypeCornerRadii.uniform(cornerRadiusPx),
            reason
        )
    }

    private fun updateFloatOverlayLayout(view: View?, height: Int) {
        view ?: return
        val layoutParams = view.layoutParams ?: FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            height
        )
        layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
        layoutParams.height = height
        view.layoutParams = layoutParams
    }

    private fun clearFloatKeyboardReferenceTree(view: View, state: WeTypeWindowState) {
        if (isFloatOverlayView(view)) return

        val previousGuard = floatPopupContentSetterGuard.get() == true
        floatPopupContentSetterGuard.set(true)
        try {
            clearFloatKeyboardReferenceTreeInternal(view, state)
        } finally {
            floatPopupContentSetterGuard.set(previousGuard)
        }
    }

    private fun clearFloatKeyboardReferenceTreeInternal(view: View, state: WeTypeWindowState) {
        if (isFloatOverlayView(view)) return

        val hadSavedValue = state.floatPopupClearedBackgrounds.containsKey(view)
        val className = view.javaClass.name
        val isHostView = className.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX) ||
            className.startsWith(WETYPE_FLOATVIEW_PACKAGE_PREFIX) ||
            className.startsWith("com.tencent.wetype.plugin.hld.") ||
            className in FLOAT_KEYBOARD_VIEW_CLASSES
        val isLargeNativeSurface = isLargeFloatNativeSurface(view, state)

        if (isHostView || isLargeNativeSurface) {
            if (!hadSavedValue) state.floatPopupClearedBackgrounds[view] = view.background
            if (view is ViewGroup || className in FLOAT_KEYBOARD_VIEW_CLASSES) {
                view.setBackgroundColor(Color.TRANSPARENT)
            } else {
                view.background = null
            }
        }

        if (view is ImageView && view.scaleType == ImageView.ScaleType.FIT_XY) {
            if (!state.floatPopupClearedImages.containsKey(view)) {
                state.floatPopupClearedImages[view] = view.drawable
            }
            view.setImageDrawable(null)
        }

        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                clearFloatKeyboardReferenceTreeInternal(view.getChildAt(index), state)
            }
        }
    }

    private fun logFloatPopupOpaqueSnapshot(decorGroup: ViewGroup) {
        val state = synchronized(weTypeWindowStates) {
            weTypeWindowStates.values.firstOrNull { it.floatPopupDecor === decorGroup }
        } ?: return
        if (state.floatPopupOpaqueSnapshotLogged) return
        state.floatPopupOpaqueSnapshotLogged = true
        val rows = ArrayList<String>()
        collectFloatPopupSnapshot(decorGroup, state, rows, 0)
        Log.i("$WETYPE_PANEL_DIAG_TAG: float opaque snapshot count=${rows.size} ${rows.joinToString(" | ")}")
    }

    private fun collectFloatPopupSnapshot(
        view: View,
        state: WeTypeWindowState,
        rows: MutableList<String>,
        depth: Int
    ) {
        if (rows.size >= 80 || isFloatOverlayView(view)) return
        val tracked = state.floatPopupClearedBackgrounds.containsKey(view)
        val background = view.background
        val imageDrawable = (view as? ImageView)?.drawable
        val className = view.javaClass.name
        if (tracked || background != null || imageDrawable != null) {
            rows.add(
                "$depth:${className.substringAfterLast('.')}" +
                    "#${Integer.toHexString(System.identityHashCode(view))}" +
                    " bg=${background?.javaClass?.name?.substringAfterLast('.') ?: "null"}" +
                    " img=${imageDrawable?.javaClass?.name?.substringAfterLast('.') ?: "null"}" +
                    " alpha=${view.alpha} size=${view.width}x${view.height}" +
                    " tracked=$tracked"
            )
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            collectFloatPopupSnapshot(group.getChildAt(index), state, rows, depth + 1)
        }
    }

    private fun logFloatPopupSetterHit(state: WeTypeWindowState, view: View, setter: String, value: Any?) {
        // Setter diagnostics are intentionally disabled in normal builds. They were useful for
        // locating the two native float surfaces, but formatting/logging them during keyboard
        // transitions adds avoidable main-thread work.
    }

    private fun isLargeFloatNativeSurface(view: View, state: WeTypeWindowState): Boolean {
        if (view.javaClass != View::class.java || view.background == null) return false
        val content = state.floatPopupContent ?: return false
        val contentWidth = listOf(content.width, content.measuredWidth).firstOrNull { it > 0 } ?: return false
        val contentHeight = listOf(content.height, content.measuredHeight).firstOrNull { it > 0 } ?: return false
        val viewWidth = listOf(view.width, view.measuredWidth).firstOrNull { it > 0 } ?: return false
        val viewHeight = listOf(view.height, view.measuredHeight).firstOrNull { it > 0 } ?: return false
        return viewWidth >= (contentWidth * 3 / 4) && viewHeight >= (contentHeight / 8)
    }

    private fun isFloatPopupChromeSurface(view: View, state: WeTypeWindowState): Boolean {
        if (view.javaClass != View::class.java || view.background == null) return false
        val parent = view.parent as? View ?: return false
        if (parent === state.floatPopupDecor || parent === state.floatPopupContent) return true
        val parentClass = parent.javaClass.name
        if (parentClass.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX) ||
            parentClass.startsWith(WETYPE_FLOATVIEW_PACKAGE_PREFIX) ||
            parentClass in FLOAT_KEYBOARD_VIEW_CLASSES
        ) return true
        val viewWidth = listOf(view.width, view.measuredWidth).firstOrNull { it > 0 } ?: 0
        val viewHeight = listOf(view.height, view.measuredHeight).firstOrNull { it > 0 } ?: 0
        if (viewWidth == 0 || viewHeight == 0) return false
        val decor = state.floatPopupDecor
        val baseWidth = listOfNotNull(
            state.floatPopupContent?.width,
            state.floatPopupContent?.measuredWidth,
            decor?.width,
            decor?.measuredWidth
        ).firstOrNull { it > 0 } ?: return false
        return viewWidth >= baseWidth * 3 / 4
    }

    private fun mayClearFloatKeyboardBackgroundView(view: View, state: WeTypeWindowState): Boolean {
        if (isFloatOverlayView(view) || isImagePreviewProtectedTree(view)) return false
        val className = view.javaClass.name
        if (className.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX) ||
            className.startsWith(WETYPE_FLOATVIEW_PACKAGE_PREFIX) ||
            className in FLOAT_KEYBOARD_VIEW_CLASSES
        ) return true
        if (isFloatPopupChromeSurface(view, state)) return true
        if (isLargeFloatNativeSurface(view, state)) return true
        return view is ViewGroup &&
            className.startsWith("com.tencent.wetype.plugin.hld.") &&
            view.background != null
    }

    private fun clearFloatKeyboardTransitionSurfaceTree(
        view: View,
        state: WeTypeWindowState,
        assumeFloatTree: Boolean = false
    ) {
        if (isFloatOverlayView(view) || isImagePreviewProtectedTree(view)) return
        val previousGuard = floatPopupContentSetterGuard.get() == true
        floatPopupContentSetterGuard.set(true)
        try {
            clearFloatKeyboardTransitionSurfaceTreeInternal(view, state, 0, assumeFloatTree)
        } finally {
            floatPopupContentSetterGuard.set(previousGuard)
        }
    }

    private fun clearFloatKeyboardTransitionSurfaceTreeInternal(
        view: View,
        state: WeTypeWindowState,
        depth: Int,
        insideFloatTree: Boolean
    ) {
        if (depth > 8 || isFloatOverlayView(view) || isImagePreviewProtectedTree(view)) return
        val className = view.javaClass.name
        val isFloatTree = insideFloatTree ||
            className.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX) ||
            className.startsWith(WETYPE_FLOATVIEW_PACKAGE_PREFIX) ||
            className in FLOAT_KEYBOARD_VIEW_CLASSES ||
            isActiveFloatPopupView(view, state)

        if (isFloatTree) {
            val background = view.background
            if (background != null && !isTransparentColorDrawable(background)) {
                state.floatPopupClearedBackgrounds.putIfAbsent(view, background)
                view.setBackgroundColor(Color.TRANSPARENT)
            }
            if (view is ImageView &&
                view.scaleType == ImageView.ScaleType.FIT_XY &&
                view.drawable != null
            ) {
                state.floatPopupClearedImages.putIfAbsent(view, view.drawable)
                view.setImageDrawable(null)
            }
        }

        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            clearFloatKeyboardTransitionSurfaceTreeInternal(group.getChildAt(index), state, depth + 1, isFloatTree)
        }
    }

    private fun isTransparentColorDrawable(drawable: Drawable): Boolean =
        drawable is ColorDrawable && drawable.color == Color.TRANSPARENT

    private fun restoreFloatKeyboardBackgrounds(state: WeTypeWindowState) {
        if (state.floatPopupClearedBackgrounds.isEmpty() && state.floatPopupClearedImages.isEmpty()) return
        if (shouldKeepKeyboardBackgroundsHidden()) {
            // Float layouts are recycled while switching pages. While wallpaper or window blur is
            // active, restoring native opaque surfaces here makes the recycled tree flash.
            state.floatPopupClearedBackgrounds.clear()
            state.floatPopupClearedImages.clear()
            return
        }
        val previousGuard = floatPopupContentSetterGuard.get() == true
        floatPopupContentSetterGuard.set(true)
        try {
            state.floatPopupClearedBackgrounds.forEach { (view, background) ->
                if (view is ImageView && view.scaleType == ImageView.ScaleType.FIT_XY) {
                    view.setImageDrawable(background)
                } else {
                    view.background = background
                }
            }
            state.floatPopupClearedImages.forEach { (imageView, drawable) ->
                imageView.setImageDrawable(drawable)
            }
        } finally {
            floatPopupContentSetterGuard.set(previousGuard)
            state.floatPopupClearedBackgrounds.clear()
            state.floatPopupClearedImages.clear()
        }
    }

    private fun shouldKeepKeyboardBackgroundsHidden(): Boolean {
        if (!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) {
            return false
        }
        return ModernActionSettings.isWindowBlurEnabled() ||
            WeTypeSettings.isBackgroundWallpaperEnabledXposed(resolveActiveWallpaperTarget())
    }

    private fun isFloatOverlayView(view: View): Boolean {
        return view.tag == "WeTypeBlurCarrier_Float" || view.tag == "WeTypeBlurHighlight_Float"
    }

    private fun containsFloatKeyboardView(view: View): Boolean {
        val className = view.javaClass.name
        if (className in FLOAT_KEYBOARD_VIEW_CLASSES) return true
        val group = view as? ViewGroup ?: return false
        for (index in 0 until group.childCount) {
            if (containsFloatKeyboardView(group.getChildAt(index))) return true
        }
        return false
    }

    private fun containsFloatPackageView(view: View): Boolean {
        val className = view.javaClass.name
        if (className.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX)) return true
        val group = view as? ViewGroup ?: return false
        for (index in 0 until group.childCount) {
            if (containsFloatPackageView(group.getChildAt(index))) return true
        }
        return false
    }

    private fun getWindowState(inputMethodService: Any): WeTypeWindowState =
        synchronized(weTypeWindowStates) {
            weTypeWindowStates.getOrPut(inputMethodService) { WeTypeWindowState() }
        }

    private fun onWindowInactive(inputMethodService: Any, removeCarrier: Boolean, reason: String) {
        if (!isMainThread()) {
            mainHandler.post { onWindowInactive(inputMethodService, removeCarrier, reason) }
            return
        }
        runCatching {
            ModernExpandedCandidateHooks.onImeLifecycleBoundary(reason)
            val state = getWindowState(inputMethodService)
            state.windowVisible = false
            state.blurEligible = false
            state.computedVisibleImeHeightPx = null
            state.blurApplyToken++
            if (panelHideActive) {
                restorePanelBackgroundViews(resolveRootView(inputMethodService) ?: panelRootView)
            }
            panelHideEnabled = false
            hideBackgroundCarrier(state)
            removeFloatKeyboardCarrier(state)
            if (removeCarrier) {
                removeBackgroundCarrier(state)
                synchronized(weTypeWindowStates) {
                    weTypeWindowStates.remove(inputMethodService)
                }
                if (currentInputMethodService === inputMethodService) {
                    currentInputMethodService = null
                }
            }
        }.onFailure {
            Log.i("Failed: Cleanup WeType window background")
            Log.i(it)
        }
    }

    private fun resolveCornerRadii(targetView: View, context: Context, state: WeTypeWindowState): WeTypeCornerRadii {
        val topRadius = android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCornerRadiusXposed(context).toFloat(),
            context.resources.displayMetrics
        )
        val insets = targetView.rootWindowInsets
        if (insets != null) {
            state.bottomLeftHardwareCornerRadius = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat()
            state.bottomRightHardwareCornerRadius = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius?.toFloat()
        }
        return WeTypeCornerRadii(
            topLeft = topRadius,
            topRight = topRadius,
            bottomRight = state.bottomRightHardwareCornerRadius ?: topRadius,
            bottomLeft = state.bottomLeftHardwareCornerRadius ?: topRadius
        )
    }

    private fun collectWindowSnapshot(inputMethodService: Any): WeTypeWindowSnapshot? {
        val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return null
        val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return null
        return WeTypeWindowSnapshot(
            decorView = window.decorView.toViewSnapshot(),
            candidatesFrame = readViewField(inputMethodService, "mCandidatesFrame")?.toViewSnapshot(),
            inputFrame = readViewField(inputMethodService, "mInputFrame")?.toViewSnapshot(),
            inputView = runCatching { inputMethodService.invokeMethodAs<View>("getInputView") }.getOrNull()?.toViewSnapshot()
        )
    }

    private fun readViewField(inputMethodService: Any, fieldName: String): View? =
        runCatching { inputMethodService.getObjectAs<View>(fieldName) }.getOrNull()

    private fun View.toViewSnapshot(): WeTypeViewSnapshot {
        val location = IntArray(2)
        runCatching { getLocationInWindow(location) }
        return WeTypeViewSnapshot(
            locationY = location[1],
            top = top,
            height = height,
            measuredHeight = measuredHeight,
            visibility = visibility,
            isShown = isShown
        )
    }

    private fun applyBackgroundCarrier(
        inputMethodService: Any,
        window: Window,
        decorView: View,
        context: Context,
        state: WeTypeWindowState,
        snapshot: WeTypeWindowSnapshot
    ): Boolean {
        window.setBackgroundBlurRadius(0)
        window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        if (shouldHideBackground(inputMethodService, decorView, state)) {
            hideBackgroundCarrier(state)
            return false
        }

        val decorGroup = decorView as? ViewGroup ?: return false
        if (!snapshot.hasResolvedBackgroundBounds(state.computedVisibleImeHeightPx)) {
            keepBackgroundCarrierDuringTransientLayout(state)
            return false
        }
        val decorHeight = snapshot.decorView?.height ?: decorGroup.height
        val backgroundTop = snapshot.backgroundTop(state.computedVisibleImeHeightPx)
            ?.coerceIn(0, decorHeight)
            ?: run {
                keepBackgroundCarrierDuringTransientLayout(state)
                return false
            }
        // The host window/decor owns the MIUI/Oppo bottom region, including navigation inset
        // padding. Keep the carrier full-width and extend it to decor bottom rather than clipping
        // it to whichever keyboard child happened to report the current frame.
        val backgroundBottom = decorHeight
        val backgroundHeight = (backgroundBottom - backgroundTop).coerceAtLeast(0)
        val carrier = ensureBackgroundCarrier(context, decorGroup, state, inputMethodService)
        val layoutParams = (carrier.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, backgroundHeight)
        layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
        layoutParams.height = backgroundHeight
        layoutParams.leftMargin = 0
        layoutParams.topMargin = backgroundTop
        carrier.layoutParams = layoutParams

        val cornerRadii = resolveCornerRadii(decorView, context, state)
        if (backgroundHeight < cornerRadii.maxRadius()) {
            keepBackgroundCarrierDuringTransientLayout(state)
            return false
        }

        val signature = buildWindowBackgroundSignature(
            context = context,
            decorWidth = decorGroup.width.takeIf { it > 0 } ?: decorView.width,
            backgroundTop = backgroundTop,
            backgroundHeight = backgroundHeight,
            cornerRadii = cornerRadii
        )
        if (state.windowBackgroundSignature == signature &&
            carrier.background != null &&
            carrier.visibility == View.VISIBLE &&
            carrier.isAttachedToWindow
        ) {
            carrier.invalidate()
            return false
        }

        carrier.visibility = View.VISIBLE
        applyContinuousCornerOutline(carrier, cornerRadii)
        carrier.background = createBackgroundDrawable(carrier, context, cornerRadii)
        state.windowBackgroundSignature = signature
        setupHeightChangeListeners(inputMethodService, context, state)
        return true
    }

    private fun buildWindowBackgroundSignature(
        context: Context,
        decorWidth: Int,
        backgroundTop: Int,
        backgroundHeight: Int,
        cornerRadii: WeTypeCornerRadii
    ): WindowBackgroundSignature {
        val wallpaperTarget = resolveActiveWallpaperTarget()
        return WindowBackgroundSignature(
            top = backgroundTop,
            height = backgroundHeight,
            decorWidth = decorWidth,
            cornerRadii = cornerRadii,
            color = WeTypeSettings.getCurrentBackgroundColorXposed(context),
            colorsHash = runCatching {
                WeTypeSettings.getCurrentBackgroundColorsXposed(context)?.contentHashCode() ?: 0
            }.getOrDefault(0),
            blurRadius = WeTypeSettings.getBlurRadiusXposed(context),
            edgeHighlightEnabled = WeTypeSettings.isEdgeHighlightEnabledXposed(context),
            edgeHighlightIntensity = WeTypeSettings.getEdgeHighlightIntensityXposed(context),
            gradientEffect = WeTypeSettings.getBackgroundGradientEffectXposed(),
            gradientAngle = WeTypeSettings.getBackgroundGradientAngleXposed(),
            gradientCenterX = WeTypeSettings.getBackgroundGradientCenterXXposed(),
            gradientCenterY = WeTypeSettings.getBackgroundGradientCenterYXposed(),
            gradientRadius = WeTypeSettings.getBackgroundGradientRadiusXposed(),
            gradientBalance = WeTypeSettings.getBackgroundGradientBalanceXposed(),
            wallpaperTarget = wallpaperTarget,
            wallpaperEnabled = WeTypeSettings.isBackgroundWallpaperEnabledXposed(wallpaperTarget),
            wallpaperPath = WeTypeSettings.getBackgroundWallpaperPathXposed(wallpaperTarget),
            wallpaperAlpha = WeTypeSettings.getBackgroundWallpaperAlphaXposed()
        )
    }

    private fun setupHeightChangeListeners(inputMethodService: Any, context: Context, state: WeTypeWindowState) {
        state.registeredViews.forEach { view ->
            state.heightChangeListener?.let { view.removeOnLayoutChangeListener(it) }
        }
        state.registeredViews.clear()

        val listener = View.OnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            val oldHeight = oldBottom - oldTop
            val newHeight = bottom - top
            if (oldHeight == newHeight) return@OnLayoutChangeListener

            runCatching {
                if (!state.windowVisible || !state.blurEligible) return@runCatching
                val ims = state.inputMethodService ?: return@runCatching
                val softInputWindow = ims.invokeMethodAs<Any>("getWindow") ?: return@runCatching
                val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return@runCatching
                val decorView = window.decorView
                val snapshot = collectWindowSnapshot(ims) ?: return@runCatching
                if (shouldHideBackground(ims, decorView, state)) {
                    hideBackgroundCarrier(state)
                    return@runCatching
                }
                if (snapshot.isLayoutReady() && snapshot.hasResolvedBackgroundBounds(state.computedVisibleImeHeightPx)) {
                    applyBackgroundCarrier(ims, window, decorView, context, state, snapshot)
                } else {
                    keepBackgroundCarrierDuringTransientLayout(state)
                    decorView.postDelayed({ scheduleWindowBlur(ims) }, WETYPE_BACKGROUND_RETRY_DELAY_MS)
                }
            }.onFailure {
                Log.i("Failed: Reapply background on height change")
                Log.i(it)
            }
        }
        state.heightChangeListener = listener

        readViewField(inputMethodService, "mCandidatesFrame")?.also {
            it.addOnLayoutChangeListener(listener)
            state.registeredViews.add(it)
        }
        readViewField(inputMethodService, "mInputFrame")?.also {
            it.addOnLayoutChangeListener(listener)
            state.registeredViews.add(it)
        }
        runCatching { inputMethodService.invokeMethodAs<View>("getInputView") }.getOrNull()?.also {
            it.addOnLayoutChangeListener(listener)
            state.registeredViews.add(it)
        }
    }

    private fun ensureBackgroundCarrier(
        context: Context,
        decorGroup: ViewGroup,
        state: WeTypeWindowState,
        inputMethodService: Any
    ): View {
        val existing = state.backgroundCarrier?.takeIf { it.parent === decorGroup }
        if (existing != null) {
            state.inputMethodService = inputMethodService
            return existing
        }
        state.backgroundCarrier?.let { stale ->
            (stale.parent as? ViewGroup)?.removeView(stale)
        }
        state.backgroundCarrier = null

        val carrier = View(context).apply {
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        decorGroup.addView(
            carrier,
            0,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0)
        )
        state.backgroundCarrier = carrier
        state.inputMethodService = inputMethodService
        return carrier
    }

    private fun isMainThread(): Boolean = Looper.myLooper() == Looper.getMainLooper()

    private fun shouldHideBackground(
        inputMethodService: Any,
        decorView: View,
        state: WeTypeWindowState
    ): Boolean {
        // Read the authoritative remote/runtime configuration. The host-process local copy can
        // remain stale across app background/foreground transitions and used to hide the card
        // again even after the user explicitly disabled silent background.
        if (!ModernActionSettings.isSilentBackgroundEnabled()) return false

        val collapsedByInsets = state.computedVisibleImeHeightPx
            ?.let { it <= WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX } == true
        if (collapsedByInsets && !hasUsableImeContentBounds(inputMethodService)) return true

        val inputView = runCatching { inputMethodService.invokeMethodAs<View>("getInputView") }.getOrNull()
        if (inputView != null && containsWeTypeHardwareView(inputView, state)) return true
        return containsWeTypeHardwareView(decorView, state)
    }

    private fun hasUsableImeContentBounds(inputMethodService: Any): Boolean {
        val snapshot = collectWindowSnapshot(inputMethodService) ?: return false
        return snapshot.isLayoutReady() && snapshot.hasResolvedBackgroundBounds(null)
    }

    private fun containsWeTypeHardwareView(view: View, state: WeTypeWindowState): Boolean {
        val className = view.javaClass.name
        if (className.startsWith(WETYPE_HARDWARE_VIEW_CLASS_PREFIX)) return true

        val hardwareViewIds = state.hardwareViewIds ?: resolveHardwareViewIds(view.context)
            .also { state.hardwareViewIds = it }
        if (view.id != View.NO_ID && hardwareViewIds.contains(view.id)) return true

        val group = view as? ViewGroup ?: return false
        for (index in 0 until group.childCount) {
            if (containsWeTypeHardwareView(group.getChildAt(index), state)) return true
        }
        return false
    }

    private fun resolveHardwareViewIds(context: Context): IntArray =
        WETYPE_HARDWARE_VIEW_ID_NAMES.mapNotNull { name ->
            context.resources.getIdentifier(name, "id", context.packageName)
                .takeIf { it != 0 }
        }.toIntArray()

    private fun hideBackgroundCarrier(state: WeTypeWindowState) {
        state.registeredViews.forEach { view ->
            state.heightChangeListener?.let { view.removeOnLayoutChangeListener(it) }
        }
        state.registeredViews.clear()

        val carrier = state.backgroundCarrier ?: return
        carrier.visibility = View.GONE
        carrier.background = null
        state.windowBackgroundSignature = null
        (carrier.layoutParams as? FrameLayout.LayoutParams)?.let { layoutParams ->
            layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            layoutParams.height = 0
            layoutParams.leftMargin = 0
            layoutParams.topMargin = 0
            carrier.layoutParams = layoutParams
        }
    }

    private fun keepBackgroundCarrierDuringTransientLayout(state: WeTypeWindowState) {
        val carrier = state.backgroundCarrier ?: return
        val layoutHeight = (carrier.layoutParams as? FrameLayout.LayoutParams)?.height ?: carrier.height
        if (carrier.background != null && layoutHeight > WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX) {
            carrier.visibility = View.VISIBLE
            carrier.invalidate()
        } else {
            carrier.visibility = View.INVISIBLE
        }
    }

    private fun removeBackgroundCarrier(state: WeTypeWindowState) {
        state.registeredViews.forEach { view ->
            state.heightChangeListener?.let { view.removeOnLayoutChangeListener(it) }
        }
        state.registeredViews.clear()
        state.heightChangeListener = null
        val carrier = state.backgroundCarrier ?: return
        (carrier.parent as? ViewGroup)?.removeView(carrier)
        state.backgroundCarrier = null
        state.windowBackgroundSignature = null
        state.inputMethodService = null
    }

    private fun createFloatBackgroundDrawableResult(
        targetView: View,
        context: Context,
        cornerRadii: WeTypeCornerRadii
    ): BackgroundDrawableResult = createBackgroundDrawableResult(
        targetView = targetView,
        context = context,
        cornerRadii = cornerRadii,
        includeEdgeHighlight = false,
        includeTint = true,
        includeWallpaper = true,
        wallpaperTarget = "main"
    )

    private fun createBackgroundDrawable(
        targetView: View,
        context: Context,
        cornerRadii: WeTypeCornerRadii
    ): Drawable = createBackgroundDrawableResult(
        targetView = targetView,
        context = context,
        cornerRadii = cornerRadii,
        includeEdgeHighlight = true,
        includeTint = true,
        includeWallpaper = true
    ).drawable

    private fun createBackgroundDrawableResult(
        targetView: View,
        context: Context,
        cornerRadii: WeTypeCornerRadii,
        includeEdgeHighlight: Boolean,
        includeTint: Boolean = true,
        includeWallpaper: Boolean = true,
        wallpaperTarget: String = resolveActiveWallpaperTarget()
    ): BackgroundDrawableResult {
        val color = WeTypeSettings.getCurrentBackgroundColorXposed(context)
        val blurRadius = WeTypeSettings.getBlurRadiusXposed(context)
        val edgeHighlightEnabled = includeEdgeHighlight && WeTypeSettings.isEdgeHighlightEnabledXposed(context)
        val edgeHighlightIntensity = WeTypeSettings.getEdgeHighlightIntensityXposed(context)
        val tintDrawable = if (includeTint) createTintDrawable(context, color, cornerRadii) else null
        val blurDrawable = createInternalBackgroundBlurDrawable(targetView, blurRadius, cornerRadii)
        val wallpaperDrawable = if (includeWallpaper) createWallpaperDrawable(context, wallpaperTarget) else null
        val layers = buildList {
            blurDrawable?.also(::add)
            tintDrawable?.also(::add)
            wallpaperDrawable?.also(::add)
            if (isEmpty()) {
                add(ColorDrawable(Color.TRANSPARENT))
            }
            if (edgeHighlightEnabled) {
                add(
                    WeTypeBloomStrokeDrawable(
                        context = context,
                        cornerRadii = cornerRadii,
                        surfaceColor = color,
                        intensityScale = edgeHighlightIntensity / 100f
                    )
                )
            }
        }
        return BackgroundDrawableResult(
            drawable = if (layers.size == 1) layers.first() else LayerDrawable(layers.toTypedArray()),
            hasBlur = blurDrawable != null
        )
    }

    private fun createInternalBackgroundBlurDrawable(targetView: View, blurRadius: Int, cornerRadii: WeTypeCornerRadii): Drawable? {
        if (blurRadius <= 0) return null
        val viewRootImpl = runCatching { targetView.invokeMethodAs<Any>("getViewRootImpl") }.getOrNull() ?: return null
        val blurDrawable = runCatching { viewRootImpl.invokeMethodAs<Drawable>("createBackgroundBlurDrawable") }.getOrNull() ?: return null
        runCatching { blurDrawable.javaClass.getMethod("setBlurRadius", Int::class.javaPrimitiveType).invoke(blurDrawable, blurRadius) }
        runCatching { blurDrawable.javaClass.getMethod("setColor", Int::class.javaPrimitiveType).invoke(blurDrawable, Color.TRANSPARENT) }
        runCatching {
            blurDrawable.javaClass.getMethod(
                "setCornerRadius",
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType
            ).invoke(
                blurDrawable,
                cornerRadii.topLeft,
                cornerRadii.topRight,
                cornerRadii.bottomRight,
                cornerRadii.bottomLeft
            )
        }.recoverCatching {
            blurDrawable.javaClass.getMethod("setCornerRadius", Float::class.javaPrimitiveType)
                .invoke(blurDrawable, cornerRadii.maxRadius())
        }
        return blurDrawable
    }

    private fun createWallpaperDrawable(context: Context, target: String): Drawable? {
        if (!WeTypeSettings.isBackgroundWallpaperEnabledXposed(target)) {
            clearWallpaperBitmapCache(target)
            return null
        }
        val path = WeTypeSettings.getBackgroundWallpaperPathXposed(target).takeIf { it.isNotBlank() } ?: return null
        val drawable = loadWallpaperDrawable(context, path, target) ?: return null
        return WeTypeWallpaperDrawable(
            drawable.mutate(),
            WeTypeSettings.getBackgroundWallpaperAlphaXposed()
        )
    }

    private fun loadWallpaperDrawable(context: Context, path: String, target: String): Drawable? {
        val directSource = wallpaperSource(target, path, File(path), "direct")
        return decodeWallpaperDrawableDirect(context, directSource)?.also {
            copyWallpaperToDurableCache(context, target, path, directSource.file)
        }
            ?: decodeWallpaperDrawableFromRemoteFile(context, target, path)
            ?: decodeWallpaperDrawableFromProvider(context, target, path)
    }

    private fun decodeWallpaperDrawableDirect(
        context: Context,
        source: WallpaperSource
    ): Drawable? = runCatching {
        val file = source.file
        if (!file.isFile || !file.canRead()) return@runCatching null
        if (shouldDecodeWallpaperAsDrawable(file.name)) {
            return@runCatching decodeWallpaperAnimatedFile(file)
        }
        loadWallpaperBitmap(context, source)?.let { bitmap ->
            BitmapDrawable(context.resources, bitmap).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                setDither(true)
            }
        }
    }.onFailure {
        Log.i("Failed: Load keyboard wallpaper directly")
        Log.i(it)
    }.getOrNull()

    private fun loadWallpaperBitmap(context: Context, source: WallpaperSource): Bitmap? {
        synchronized(wallpaperBitmapCache) {
            wallpaperBitmapCache[source.identity]?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        val bitmap = decodeWallpaperDirect(source.file)
        if (bitmap != null) {
            synchronized(wallpaperBitmapCache) {
                clearWallpaperBitmapCacheLocked(source.identity.substringBefore('|'))
                wallpaperBitmapCache[source.identity] = bitmap
            }
        }
        return bitmap
    }

    private fun decodeWallpaperDirect(file: File): Bitmap? = runCatching {
        if (!file.isFile || !file.canRead()) return@runCatching null
        BitmapFactory.decodeFile(file.absolutePath, wallpaperDecodeOptions())
    }.onFailure {
        Log.i("Failed: Load keyboard wallpaper directly")
        Log.i(it)
    }.getOrNull()

    private fun decodeWallpaperDrawableFromRemoteFile(
        context: Context,
        target: String,
        path: String
    ): Drawable? {
        val remoteName = when (target) {
            "clipboard" -> "wallpaper_clipboard"
            "emoji" -> "wallpaper_emoji"
            else -> "wallpaper_main"
        }
        val baseIdentity = "$target|remote|$path"
        val cacheFile = File(
            context.filesDir,
            "wetyper_keyboard_wallpaper_${java.lang.Integer.toHexString(baseIdentity.hashCode())}${wallpaperCacheExtension(path)}"
        )
        if (!cacheFile.isFile || cacheFile.length() <= 0L) {
            val copied = runCatching {
                HookEnvironment.openRemoteFile(remoteName).use { descriptor ->
                    FileInputStream(descriptor.fileDescriptor).use { input ->
                        val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
                        FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
                        if (tempFile.length() <= 0L) return@runCatching false
                        if (cacheFile.exists()) cacheFile.delete()
                        tempFile.renameTo(cacheFile)
                    }
                }
            }.onFailure {
                Log.i("Failed: Refresh keyboard wallpaper from remote file; using host cache")
                Log.i(it)
            }.getOrDefault(false)
            if (!copied && (!cacheFile.isFile || cacheFile.length() <= 0L)) return null
        }
        return decodeWallpaperProviderCache(context, target, path, cacheFile)
    }

    private fun decodeWallpaperDrawableFromProvider(
        context: Context,
        target: String,
        path: String
    ): Drawable? {
        val segment = when (target) {
            "clipboard" -> "wallpaper_clipboard"
            "emoji" -> "wallpaper_emoji"
            else -> "wallpaper"
        }
        val uri = Uri.parse("content://com.kevcore.wetyper.font-provider/$segment")
        val baseIdentity = "$target|provider|$path"
        val cacheFile = File(
            context.filesDir,
            "wetyper_keyboard_wallpaper_${java.lang.Integer.toHexString(baseIdentity.hashCode())}${wallpaperCacheExtension(path)}"
        )
        if (cacheFile.isFile && cacheFile.length() > 0L) {
            return decodeWallpaperProviderCache(context, target, path, cacheFile)
        }
        val now = SystemClock.uptimeMillis()
        if (!NpResourceLifecyclePolicy.shouldAttemptProvider(now, wallpaperProviderRetryAfterUptimeMs, false)) return null
        val refreshed = runCatching {
            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            if (tempFile.length() <= 0L) return@runCatching false
            if (cacheFile.exists()) cacheFile.delete()
            tempFile.renameTo(cacheFile)
        }.onFailure {
            wallpaperProviderRetryAfterUptimeMs = NpResourceLifecyclePolicy.nextProviderRetryAfterUptime(
                SystemClock.uptimeMillis(),
                NpResourceLifecyclePolicy.isUsableDurableCopy(cacheFile.isFile, cacheFile.length())
            )
            Log.i("Failed: Refresh keyboard wallpaper from provider; using host cache")
            Log.i(it)
        }.getOrDefault(false)
        if (refreshed) wallpaperProviderRetryAfterUptimeMs = 0L
        if (!refreshed && (!cacheFile.isFile || cacheFile.length() <= 0L)) return null
        return decodeWallpaperProviderCache(context, target, path, cacheFile)
    }

    private fun copyWallpaperToDurableCache(context: Context, target: String, path: String, source: File) {
        if (!source.isFile || source.length() <= 0L) return
        val baseIdentity = "$target|remote|$path"
        val cacheFile = File(
            context.filesDir,
            "wetyper_keyboard_wallpaper_${java.lang.Integer.toHexString(baseIdentity.hashCode())}${wallpaperCacheExtension(path)}"
        )
        if (source.absolutePath == cacheFile.absolutePath) return
        if (cacheFile.isFile && cacheFile.length() == source.length()) return
        runCatching {
            cacheFile.parentFile?.mkdirs()
            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            FileInputStream(source).use { input ->
                FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
            }
            if (tempFile.length() > 0L) {
                if (cacheFile.exists()) cacheFile.delete()
                tempFile.renameTo(cacheFile)
            } else {
                tempFile.delete()
            }
        }.onFailure {
            Log.i("Failed: Persist keyboard wallpaper durable host cache")
            Log.i(it)
        }
    }

    private fun decodeWallpaperProviderCache(
        context: Context,
        target: String,
        path: String,
        cacheFile: File
    ): Drawable? = if (shouldDecodeWallpaperAsDrawable(cacheFile.name)) {
            runCatching { decodeWallpaperAnimatedFile(cacheFile) }.getOrNull()
        } else {
            loadWallpaperBitmap(context, wallpaperSource(target, path, cacheFile, "provider-cache"))
                ?.let { bitmap ->
                    BitmapDrawable(context.resources, bitmap).apply {
                        gravity = Gravity.FILL
                        setDither(true)
                    }
                }
        }

    private fun wallpaperSource(target: String, path: String, file: File, source: String): WallpaperSource {
        val length = runCatching { if (file.isFile) file.length() else -1L }.getOrDefault(-1L)
        val modified = runCatching { if (file.isFile) file.lastModified() else -1L }.getOrDefault(-1L)
        return WallpaperSource(
            file = file,
            identity = "$target|$source|$path|$length|$modified"
        )
    }

    private fun clearWallpaperBitmapCache(target: String) {
        synchronized(wallpaperBitmapCache) {
            clearWallpaperBitmapCacheLocked(target)
        }
    }

    private fun clearWallpaperBitmapCacheLocked(target: String) {
        val prefix = "$target|"
        wallpaperBitmapCache.keys
            .filter { it.startsWith(prefix) }
            .forEach { wallpaperBitmapCache.remove(it) }
    }

    private fun shouldDecodeWallpaperAsDrawable(name: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        val lower = name.lowercase()
        return lower.endsWith(".gif") || lower.endsWith(".webp")
    }

    private fun decodeWallpaperAnimatedFile(file: File): Drawable? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
    }

    private fun wallpaperCacheExtension(identity: String): String {
        val lower = identity.lowercase()
        return when {
            lower.contains(".gif") -> ".gif"
            lower.contains(".webp") -> ".webp"
            lower.contains(".png") -> ".png"
            lower.contains(".jpg") || lower.contains(".jpeg") -> ".jpg"
            else -> ".img"
        }
    }

    private fun wallpaperDecodeOptions(): BitmapFactory.Options = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }

    private fun createTintDrawable(context: Context, color: Int, cornerRadii: WeTypeCornerRadii): Drawable {
        val colors = runCatching { WeTypeSettings.getCurrentBackgroundColorsXposed(context) }.getOrNull()
        if (colors == null || colors.size < 2) {
            return GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                this.cornerRadii = cornerRadii.toArray()
                setColor(color)
            }
        }
        return WeTypeGradientTintDrawable(
            colors = colors,
            cornerRadii = cornerRadii,
            effect = WeTypeSettings.getBackgroundGradientEffectXposed(),
            angleDegrees = WeTypeSettings.getBackgroundGradientAngleXposed(),
            centerXPct = WeTypeSettings.getBackgroundGradientCenterXXposed(),
            centerYPct = WeTypeSettings.getBackgroundGradientCenterYXposed(),
            radiusPct = WeTypeSettings.getBackgroundGradientRadiusXposed(),
            balancePct = WeTypeSettings.getBackgroundGradientBalanceXposed()
        )
    }

    private fun applyContinuousCornerOutline(view: View, cornerRadii: WeTypeCornerRadii) {
        view.clipToOutline = true
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(target: View, outline: Outline) {
                val width = target.width
                val height = target.height
                if (width <= 0 || height <= 0) return
                val path = createWeTypeContinuousRoundedPath(width.toFloat(), height.toFloat(), cornerRadii)
                runCatching {
                    Outline::class.java.getMethod("setPath", android.graphics.Path::class.java)
                        .invoke(outline, path)
                }.onFailure {
                    outline.setRoundRect(0, 0, width, height, cornerRadii.maxRadius())
                }
            }
        }
        view.invalidateOutline()
    }

    private fun activateReferencePanelHide(view: View, className: String, source: String) {
        val root = view.rootView ?: view
        panelHideActive = true
        panelRootView = root
        activePanelClassName = className
        activePanelViewReference = WeakReference(view)
        view.post { hidePanelBackgroundViews(view) }
    }

    private fun leaseExactReferenceUnderlays(
        view: View,
        triggerClassName: String,
        protectedPanel: View? = null
    ) {
        if (protectedPanel != null && (view === protectedPanel || isViewInside(view, protectedPanel))) {
            return
        }
        val className = view.javaClass.name
        val keepCandidateForS10 = triggerClassName == WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW ||
            triggerClassName == WETYPE_SETTING_KEYBOARD_TYPE_VIEW ||
            triggerClassName in WETYPE_SETTING_PANEL_CLASSES &&
            triggerClassName.contains("settingkeyboard", ignoreCase = true) &&
            triggerClassName.contains("toolbar", ignoreCase = true).not() &&
            triggerClassName.contains("type", ignoreCase = true).not()
        if (triggerClassName in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES &&
            className in WETYPE_REFERENCE_PANEL_ALPHA_TARGET_CLASSES &&
            !(keepCandidateForS10 && className in WETYPE_CANDIDATE_VIEW_CLASSES)
        ) {
            if (className == WETYPE_IME_CANDIDATE_VIEW_CLASS) {
                detachTranslatingCandidateTopView(view)
            }
            val existing = referenceUnderlayAlphaLeases[view]
            if (existing == null) {
                val lease = PanelAlphaLease(view.alpha, 0f)
                referenceUnderlayAlphaLeases[view] = lease
                view.alpha = lease.appliedAlpha
                view.invalidate()
            }
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            leaseExactReferenceUnderlays(group.getChildAt(index), triggerClassName, protectedPanel)
        }
    }

    private fun hideClipboardContentBelowClearPanel(root: View, clearPanel: View) {
        val clipboard = findPanelByExactClass(root, WETYPE_CLIPBOARD_PANEL_CLASS) ?: return
        if (clipboard === clearPanel || clipboard.rootView !== clearPanel.rootView ||
            clipboard.visibility != View.VISIBLE
        ) return
        clipboardOverlayAlphaLeases.putIfAbsent(clipboard, PanelAlphaLease(clipboard.alpha, 0f))
        clipboard.alpha = 0f
        clipboard.invalidate()
    }

    private fun restoreClipboardOverlayAlphaLeases() {
        val leases = clipboardOverlayAlphaLeases.entries.toList()
        clipboardOverlayAlphaLeases.clear()
        leases.forEach { (view, lease) ->
            // Restore only while the exact value applied by this module is still present.
            if (view.alpha == lease.appliedAlpha) {
                view.alpha = lease.originalAlpha
                view.invalidate()
            }
        }
    }

    private fun restoreReferenceUnderlayAlphaLeases() {
        val leases = referenceUnderlayAlphaLeases.entries.toList()
        referenceUnderlayAlphaLeases.clear()
        leases.forEach { (view, lease) ->
            if (view.alpha == lease.appliedAlpha) {
                view.alpha = lease.originalAlpha
                view.invalidate()
            }
        }
    }

    private fun restoreReferenceAlphaLeases() {
        restoreReferenceUnderlayAlphaLeases()
        restoreClipboardOverlayAlphaLeases()
    }

    private fun shouldLeaseReferenceUnderlays(triggerClassName: String): Boolean {
        val kind = PanelLayerIsolationPolicy.classify(triggerClassName)
        return PanelLayerIsolationPolicy.mayMutateUnderlay(kind)
    }

    private fun findPanelByExactClass(view: View, className: String): View? {
        if (view.javaClass.name == className) return view
        val group = view as? ViewGroup ?: return null
        for (index in 0 until group.childCount) {
            findPanelByExactClass(group.getChildAt(index), className)?.let { return it }
        }
        return null
    }

    private fun restorePanelContentLeases() {
        // Host visibility stays untouched. Only undo alpha mutations created by this module.
        restoreReferenceAlphaLeases()
    }

    private fun restoreExactReferenceBackgroundViews(root: View) {
        restorePanelContentLeases()
    }

    private fun restoreReferencePanelState(root: View, reason: String) {
        logPanelTransition("restore:$reason") {
            "restore reason=$reason trigger=${shortPanelClassName(activePanelClassName)} leases=${referenceUnderlayAlphaLeases.size + clipboardOverlayAlphaLeases.size}"
        }
        restoreExactReferenceBackgroundViews(root)
        reattachTranslatingCandidateTopViews()
        panelChromeAttachListeners.forEach { (view, listener) ->
            view.removeOnAttachStateChangeListener(listener)
        }
        panelChromeAttachListeners.clear()
        panelChromePreDrawListeners.forEach { (view, listener) ->
            runCatching { view.viewTreeObserver.removeOnPreDrawListener(listener) }
        }
        panelChromePreDrawListeners.clear()
        panelRootView = null
        activePanelClassName = null
        activePanelViewReference = null
        activePanelActivatedUptimeMs = 0L
        lastPanelRefreshViewReference = null
        lastPanelRefreshUptimeMs = 0L
        lastPanelRefreshWasReady = false
        panelHideActive = false
        restoreActiveTranslationOverlay()
    }

    private fun preparePanelBeforeVisible(view: View) {
        panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
        val className = view.javaClass.name
        if (isCustomToolbarSettingPanelClass(className)) {
            prepareHostToolbarEditMode(view, "preVisible")
            return
        }
        prepareTranslationPanelOwnership(view, className, "preVisible")
        if (!panelHideEnabled) return
        if (shouldSuppressModulePanelDuringToolbarEdit(view, className)) return
        if (isSettingKeyboardTypePanel(view, className)) {
            activateSettingKeyboardTypePanel(view)
            return
        }
        if (!isPanelOverlayView(view, className)) return

        rememberActivePanelOverlay(view)
        // Clear opaque host chrome before the first paint so clipboard/emoji open does not
        // flash the default white/black square. Content cells stay host-owned.
        clearConfirmedPanelRootBackground(view)
        clearPanelSurfaceBackgrounds(view)
        val root = view.rootView ?: panelRootView ?: view
        panelRootView = root
        restoreActivePanelContentTree(view)
        schedulePanelChromePreDrawClear(view)
        refreshPanelWindowSurface(view)
    }

    private fun preparePanelBeforeAdded(view: View) {
        panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
        val className = view.javaClass.name
        if (isCustomToolbarSettingPanelClass(className)) {
            prepareHostToolbarEditMode(view, "preAdd")
            return
        }
        prepareTranslationPanelOwnership(view, className, "preAdd")
        if (!panelHideEnabled) return
        if (shouldSuppressModulePanelDuringToolbarEdit(view, className)) return
        if (isPanelOverlayView(view, className)) {
            // Some clipboard/emoji panels are created already-visible and never call
            // setVisibility(VISIBLE). Clear their chrome before ViewGroup.addView attaches
            // them, then use pre-draw as the last guard before the first frame.
            preparePanelBeforeVisible(view)
            return
        }
        if (panelHideActive && isPanelSurfaceBackgroundView(view, className)) {
            clearPanelSurfaceBackgrounds(view)
        }
    }

    private fun schedulePanelChromePreDrawClear(view: View) {
        if (!view.isAttachedToWindow) {
            if (panelChromeAttachListeners.containsKey(view)) return
            val attachListener = object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(attached: View) {
                    panelChromeAttachListeners.remove(attached)
                    attached.removeOnAttachStateChangeListener(this)
                    if (panelHideEnabled && isPanelOverlayView(attached, attached.javaClass.name)) {
                        clearConfirmedPanelRootBackground(attached)
                        clearPanelSurfaceBackgrounds(attached)
                        restoreActivePanelContentTree(attached)
                        schedulePanelChromePreDrawClear(attached)
                    }
                }

                override fun onViewDetachedFromWindow(detached: View) {
                    panelChromeAttachListeners.remove(detached)
                    detached.removeOnAttachStateChangeListener(this)
                }
            }
            panelChromeAttachListeners[view] = attachListener
            view.addOnAttachStateChangeListener(attachListener)
            return
        }
        if (panelChromePreDrawListeners.containsKey(view)) return
        val observer = runCatching { view.viewTreeObserver }.getOrNull() ?: return
        if (!observer.isAlive) return
        val listener = object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                panelChromePreDrawListeners.remove(view)
                runCatching { view.viewTreeObserver.removeOnPreDrawListener(this) }
                if (panelHideEnabled && isPanelOverlayView(view, view.javaClass.name)) {
                    clearConfirmedPanelRootBackground(view)
                    clearPanelSurfaceBackgrounds(view)
                    restoreActivePanelContentTree(view)
                    if (isCurrentActivePanel(view) && isVisiblePanelOverlay(view)) {
                        hidePanelBackgroundViews(view)
                    }
                }
                return true
            }
        }
        panelChromePreDrawListeners[view] = listener
        observer.addOnPreDrawListener(listener)
    }

    private fun isSettingKeyboardTypePanel(view: View, className: String): Boolean {
        return className == WETYPE_SETTING_KEYBOARD_TYPE_VIEW ||
            (className.contains("SettingKeyboardType", ignoreCase = true) && view is ViewGroup)
    }

    private fun activateSettingKeyboardTypePanel(view: View) {
        activateReferencePanelHide(view, view.javaClass.name, "settingKeyboardType")
    }

    private fun hookPanelSurfaceBackgroundSetters() {
        runCatching {
            View::class.java.getMethod("setBackground", Drawable::class.java)
                .hookBefore { param ->
                    if (!clearFloatPopupDrawableBackground(param)) {
                        clearPanelSurfaceDrawableBackground(param)
                    }
                }
        }
        runCatching {
            View::class.java.getMethod("setBackgroundDrawable", Drawable::class.java)
                .hookBefore { param ->
                    if (!clearFloatPopupDrawableBackground(param)) {
                        clearPanelSurfaceDrawableBackground(param)
                    }
                }
        }
        runCatching {
            View::class.java.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
                .hookBefore { param ->
                    if (!clearFloatPopupColorBackground(param)) {
                        clearPanelSurfaceColorBackground(param)
                    }
                }
        }
        runCatching {
            ImageView::class.java.getMethod("setImageDrawable", Drawable::class.java)
                .hookBefore { param -> clearFloatPopupImageDrawable(param) }
        }
    }

    private fun clearFloatPopupDrawableBackground(param: HookParam): Boolean {
        if (floatPopupContentSetterGuard.get() == true) return false
        val view = param.thisObject as? View ?: return false
        val state = findActiveFloatStateForView(view) ?: return false
        if (isFloatOverlayView(view)) return false
        val className = view.javaClass.name
        if (view is ViewGroup || className in FLOAT_KEYBOARD_VIEW_CLASSES) {
            param.args[0] = Color.TRANSPARENT.toDrawable()
        } else {
            param.args[0] = null
        }
        state.floatPopupClearedBackgrounds.putIfAbsent(view, view.background)
        logFloatPopupSetterHit(state, view, "background", param.args.getOrNull(0))
        return true
    }

    private fun clearFloatPopupColorBackground(param: HookParam): Boolean {
        if (floatPopupContentSetterGuard.get() == true) return false
        val view = param.thisObject as? View ?: return false
        val state = findActiveFloatStateForView(view) ?: return false
        if (isFloatOverlayView(view)) return false
        state.floatPopupClearedBackgrounds.putIfAbsent(view, view.background)
        logFloatPopupSetterHit(state, view, "backgroundColor", param.args.getOrNull(0))
        param.args[0] = Color.TRANSPARENT
        return true
    }

    private fun clearFloatPopupImageDrawable(param: HookParam) {
        if (floatPopupContentSetterGuard.get() == true) return
        val imageView = param.thisObject as? ImageView ?: return
        if (imageView.scaleType != ImageView.ScaleType.FIT_XY) return
        val state = findActiveFloatStateForView(imageView) ?: return
        state.floatPopupClearedImages.putIfAbsent(imageView, imageView.drawable)
        logFloatPopupSetterHit(state, imageView, "imageDrawable", param.args.getOrNull(0))
        param.args[0] = null
    }

    private fun handleFloatPopupViewAdded(parent: ViewGroup, child: View) {
        if (isFloatOverlayView(child)) return
        val state = synchronized(weTypeWindowStates) {
            weTypeWindowStates.values.firstOrNull { candidate ->
                isActiveFloatPopupView(parent, candidate) ||
                    isActiveFloatPopupView(child, candidate)
            }
        } ?: return
        clearFloatKeyboardTransitionSurfaceTree(parent, state)
        clearFloatKeyboardTransitionSurfaceTree(
            child,
            state,
            assumeFloatTree = isActiveFloatPopupView(parent, state)
        )
        clearFloatKeyboardReferenceTree(parent, state)
        clearFloatKeyboardReferenceTree(child, state)
        val decor = state.floatPopupDecor ?: parent
        val content = state.floatPopupContent ?: child
        val context = content.context
        val cornerRadiusPx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCornerRadiusXposed(context).toFloat(),
            context.resources.displayMetrics
        )
        scheduleFloatKeyboardBackgroundRefresh(
            state,
            decor,
            content,
            context,
            WeTypeCornerRadii.uniform(cornerRadiusPx),
            "addView"
        )
    }

    private fun prepareFloatPopupViewBeforeAdded(parent: ViewGroup, child: View) {
        if (isFloatOverlayView(child)) return
        val state = synchronized(weTypeWindowStates) {
            weTypeWindowStates.values.firstOrNull { candidate ->
                isActiveFloatPopupView(parent, candidate) ||
                    isActiveFloatPopupView(child, candidate)
            }
        } ?: return
        // Clear before attachment so a page transition cannot expose the host's opaque
        // background for one frame between addView and the after-hook.
        ensureFloatPopupWindowTransparent(state)
        clearFloatKeyboardTransitionSurfaceTree(parent, state)
        clearFloatKeyboardTransitionSurfaceTree(
            child,
            state,
            assumeFloatTree = isActiveFloatPopupView(parent, state)
        )
        clearFloatKeyboardReferenceTree(parent, state)
        clearFloatKeyboardReferenceTree(child, state)
    }

    private fun refreshFloatPopupViewVisibility(view: View) {
        val state = findActiveFloatStateForView(view) ?: return
        clearFloatKeyboardReferenceTree(view, state)
        scheduleFloatKeyboardBackgroundRefreshForView(state, view, "visibility")
    }

    private fun findActiveFloatStateForView(view: View): WeTypeWindowState? =
        synchronized(weTypeWindowStates) {
            weTypeWindowStates.values.firstOrNull { state ->
                state.floatPopupWindow != null && state.floatPopupClearedBackgrounds.containsKey(view)
            }
        }

    private fun isActiveFloatPopupView(view: View, state: WeTypeWindowState): Boolean {
        if (state.floatPopupWindow == null) return false
        if (state.floatPopupClearedBackgrounds.containsKey(view)) return true
        if (view is ImageView && state.floatPopupClearedImages.containsKey(view)) return true
        if (state.floatPopupDecor === view || state.floatPopupContent === view) return true
        if (isInsideActiveFloatPopupTree(view, state)) return true
        if (sharesActiveFloatPopupWindow(view, state)) return true
        val parent = view.parent as? View
        if (parent != null && sharesActiveFloatPopupWindow(parent, state)) return true
        return false
    }

    private fun isInsideActiveFloatPopupTree(view: View, state: WeTypeWindowState): Boolean {
        val decor = state.floatPopupDecor
        val content = state.floatPopupContent
        if (decor != null && (view === decor || isViewInside(view, decor))) return true
        if (content != null && (view === content || isViewInside(view, content))) return true
        val className = view.javaClass.name
        return className.startsWith(WETYPE_FLOAT_PACKAGE_PREFIX) ||
            className.startsWith(WETYPE_FLOATVIEW_PACKAGE_PREFIX) ||
            className in FLOAT_KEYBOARD_VIEW_CLASSES ||
            isLargeFloatNativeSurface(view, state)
    }

    private fun sharesActiveFloatPopupWindow(view: View, state: WeTypeWindowState): Boolean {
        val decor = state.floatPopupDecor
        val content = state.floatPopupContent
        val viewRoot = view.rootView
        if (decor != null) {
            if (viewRoot != null && viewRoot === decor.rootView) return true
            if (view.windowToken != null && view.windowToken === decor.windowToken) return true
        }
        if (content != null) {
            if (viewRoot != null && viewRoot === content.rootView) return true
            if (view.windowToken != null && view.windowToken === content.windowToken) return true
        }
        return false
    }

    private fun clearPanelSurfaceDrawableBackground(param: HookParam) {
        if (panelSurfaceBackgroundGuard.get() == true || !panelHideEnabled || !panelHideActive) return
        val view = param.thisObject as? View ?: return
        if (!isPanelSurfaceBackgroundView(view, view.javaClass.name)) return
        val requested = param.args.getOrNull(0) as? Drawable
        val previous = panelSurfaceBackgrounds[view]
        if (previous != null) {
            if (requested !== previous.applied && !(requested is ColorDrawable && requested.color == Color.TRANSPARENT)) {
                previous.original = requested
            }
            param.args[0] = previous.applied
            return
        }
        val applied = Color.TRANSPARENT.toDrawable()
        panelSurfaceBackgrounds[view] = PanelBackgroundLease(requested, applied)
        param.args[0] = applied
    }

    private fun clearPanelSurfaceColorBackground(param: HookParam) {
        if (panelSurfaceBackgroundGuard.get() == true || !panelHideEnabled || !panelHideActive) return
        val view = param.thisObject as? View ?: return
        if (!isPanelSurfaceBackgroundView(view, view.javaClass.name)) return
        val previous = panelSurfaceBackgrounds[view]
        if (previous != null) {
            if (view.background !== previous.applied) previous.original = view.background
            param.args[0] = Color.TRANSPARENT
            view.post { applyPanelBackgroundLease(view) }
            return
        }
        val applied = Color.TRANSPARENT.toDrawable()
        panelSurfaceBackgrounds[view] = PanelBackgroundLease(view.background, applied)
        param.args[0] = Color.TRANSPARENT
        view.post { applyPanelBackgroundLease(view) }
    }

    private fun hookViewGroupAddView() {
        if (panelAddViewHookInstalled) return
        runCatching {
            val addView = ViewGroup::class.java.getMethod(
                "addView",
                View::class.java,
                Int::class.javaPrimitiveType!!,
                ViewGroup.LayoutParams::class.java
            )
            addView.hookAfter { param ->
                val view = param.args.getOrNull(0) as? View ?: return@hookAfter
                handlePanelViewAdded(view)
            }
            panelAddViewHookInstalled = true
            Log.i("Success: Hook WeType panel addView")
        }.onFailure {
            Log.i("Failed: Hook WeType panel addView")
            Log.i(it)
        }
    }

    private fun hookPanelVisibilityChanges() {
        if (panelVisibilityHookInstalled) return
        runCatching {
            val setVisibility = View::class.java.getMethod("setVisibility", Int::class.javaPrimitiveType)
            setVisibility.hookAfter { param ->
                val view = param.thisObject as? View ?: return@hookAfter
                val visibility = param.args.getOrNull(0) as? Int ?: return@hookAfter
                if (visibility == View.VISIBLE) {
                    handlePanelVisibilityChanged(view)
                } else {
                    handlePanelVisibilityHidden(view)
                }
            }
            panelVisibilityHookInstalled = true
            Log.i("Success: Hook WeType panel visibility changes")
        }.onFailure {
            Log.i("Failed: Hook WeType panel visibility changes")
            Log.i(it)
        }
    }

    private fun handlePanelViewAdded(view: View) {
        panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
        val className = view.javaClass.name
        repairStaleModuleCarrierForLandscapeNumeric(view, className, "added")
        prepareTranslationPanelOwnership(view, className, "added")
        if (isWeTypeKeyboardContainer(view, className)) {
            if (panelHideActive) {
                scheduleKeyboardReturnRestore(view, "keyboardAdded")
            }
            return
        }
        if (className in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES) {
            if (!panelHideEnabled || panelHideActive) return
            panelHideActive = true
            panelRootView = view.rootView
            activePanelClassName = className
            activePanelViewReference = WeakReference(view)
            view.post { hidePanelBackgroundViews(view) }
            return
        }
    }

    private fun handlePanelVisibilityChanged(view: View) {
        panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
        val className = view.javaClass.name
        repairStaleModuleCarrierForLandscapeNumeric(view, className, "visible")
        prepareTranslationPanelOwnership(view, className, "visible")
        if (isWeTypeKeyboardContainer(view, className) && view.visibility == View.VISIBLE) {
            scheduleKeyboardReturnRestore(view, "keyboardVisible")
            return
        }
        if (panelHideEnabled &&
            panelHideActive &&
            className in WETYPE_REFERENCE_PANEL_ALPHA_TARGET_CLASSES &&
            view.visibility == View.VISIBLE
        ) {
            restorePanelBackgroundViews(view)
            return
        }
        if (!panelHideEnabled || panelHideActive) return
        if (className !in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES) return
        if (view.visibility != View.VISIBLE) return
        panelHideActive = true
        panelRootView = view.rootView
        activePanelClassName = className
        activePanelViewReference = WeakReference(view)
        hidePanelBackgroundViews(view)
    }

    private fun handlePanelVisibilityHidden(view: View) {
        val className = view.javaClass.name
        if (isTranslationPanelView(view, className)) {
            releaseTranslationOverlayLease(view)
            return
        }
        if (!panelHideActive) return
        if (className !in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES) return
        view.post { restorePanelBackgroundViews(view) }
    }

    private fun scheduleKeyboardReturnRestore(view: View, reason: String) {
        val root = view.rootView ?: panelRootView ?: view
        fun restoreOnce(stage: String) {
            if (panelHideActive) {
                restorePanelBackgroundViews(root)
            } else {
                restoreReferenceAlphaLeases()
                reattachTranslatingCandidateTopViews()
                restoreActiveTranslationOverlay()
            }
            diagPanel("$reason restore stage=$stage root=${panelViewState(root)}")
        }
        WETYPE_PANEL_KEYBOARD_RETURN_RESTORE_DELAYS_MS.forEach { delay ->
            if (delay == 0L) {
                view.post { restoreOnce("post") }
            } else {
                view.postDelayed({ restoreOnce("${delay}ms") }, delay)
            }
        }
    }

    private fun scheduleCustomToolbarRestoreIfVisible(root: View) {
        root.post { restoreCustomToolbarIfVisible(root, "hidden post") }
        root.postDelayed({ restoreCustomToolbarIfVisible(root, "hidden 64") }, 64L)
        root.postDelayed({ restoreCustomToolbarIfVisible(root, "hidden 180") }, 180L)
        // 首次进入键盘选择页返回时，宿主还会继续执行一批延迟的面板稳定回调；
        // 多补两次恢复，避免工具栏页已经回到前台后又被旧回调置为透明。
        root.postDelayed({ restoreCustomToolbarIfVisible(root, "hidden 360") }, 360L)
        root.postDelayed({ restoreCustomToolbarIfVisible(root, "hidden 620") }, 620L)
    }

    private fun prepareHostToolbarEditMode(view: View, reason: String) {
        hostToolbarEditViewReference = WeakReference(view)
        hostToolbarEditSuppressUntilMs = 0L
        val root = view.rootView ?: panelRootView ?: view
        // The host toolbar editor is a normal setting page, not a module overlay. Restore its own
        // tree and let sibling setting pages keep their own visibility state.
        if (panelHideActive) restorePanelBackgroundViews(root)
        restoreSettingPanelTree(view)
        scheduleSettingPanelContentRestore(view)
        diagPanel("toolbarEdit hostOwned reason=$reason panel=${panelViewState(view)}")
    }

    private fun finishHostToolbarEditMode(root: View, reason: String) {
        hostToolbarEditViewReference = null
        hostToolbarEditSuppressUntilMs = SystemClock.uptimeMillis() + WETYPE_TOOLBAR_EDIT_SUPPRESS_GRACE_MS
        restoreSettingPanelAlphaLeases()
        if (!panelHideActive) return
        if (!isCustomToolbarSettingPanelClass(activePanelClassName)) return
        diagPanel("$reason release active=$activePanelClassName")
        restorePanelBackgroundViews(root)
    }

    private fun prepareTranslationPanelOwnership(view: View, className: String, reason: String) {
        if (isTranslationPanelView(view, className)) {
            // Translation is an upward host overlay, not a mutually-exclusive base keyboard panel.
            // Track it separately so clipboard/common-phrase/emoji base-panel leases never clear
            // its input, translated text, scroll, or visibility state.
            translationOverlayLease = TranslationOverlayLeasePolicy.activate(
                previous = translationOverlayLease,
                generation = ++translationOverlayGeneration,
                overlayId = className,
                stateToken = translationStateToken(view)
            )
            translationOverlayViewReference = WeakReference(view)
            diagPanel("translation overlayLease reason=$reason panel=${panelViewState(view)}")
        }
    }

    private fun releaseTranslationOverlayLease(view: View) {
        if (translationOverlayViewReference?.get() === view) {
            translationOverlayViewReference = null
            translationOverlayLease = null
        }
    }

    private fun translationStateToken(view: View): String =
        "${view.javaClass.name}@${System.identityHashCode(view)}"

    private fun restoreActiveTranslationOverlay() {
        // Translation content is host-owned; panel code holds no lease on it.
    }

    private fun shouldSuppressModulePanelDuringToolbarEdit(view: View, className: String): Boolean {
        if (!isToolbarEditConflictPanel(view, className)) return false
        val now = SystemClock.uptimeMillis()
        val toolbarView = hostToolbarEditViewReference?.get()
        if (toolbarView != null && isSameToolbarEditTree(view, toolbarView)) return false
        val toolbarActive = toolbarView
            ?.let { toolbar -> toolbar.visibility == View.VISIBLE && toolbar.isShown } == true
        if (!toolbarActive && now > hostToolbarEditSuppressUntilMs) return false
        diagPanel("toolbarEdit suppressConflict ${panelViewState(view)} active=$toolbarActive")
        hideModulePanelForToolbarEdit(view)
        toolbarView?.let { toolbar ->
            val root = view.rootView ?: panelRootView ?: toolbar.rootView
            restoreSettingPanelTree(toolbar)
            hideNonActiveSettingPanelTrees(root, toolbar)
        }
        if (panelHideActive && activePanelViewReference?.get() === view) {
            restorePanelBackgroundViews(view.rootView ?: panelRootView ?: view)
        }
        return true
    }

    private fun activeToolbarEditConflictPanel(root: View?): View? {
        val remembered = activePanelViewReference?.get()
            ?.takeIf { isToolbarEditConflictPanel(it, it.javaClass.name) && it.visibility == View.VISIBLE && it.isShown }
        val visible = findVisibleToolbarEditConflictPanel(root)
        return choosePreferredPanelOverlay(visible, remembered)
            ?.takeIf { isToolbarEditConflictPanel(it, it.javaClass.name) }
    }

    private fun scheduleToolbarEditConflictSuppression(root: View, toolbar: View) {
        fun suppressConflicts() {
            val activeToolbar = hostToolbarEditViewReference?.get()
            if (activeToolbar !== toolbar) return
            if (toolbar.visibility != View.VISIBLE || !toolbar.isShown) return
            hideVisibleToolbarEditConflicts(root, toolbar, "delayedSuppress")
            restoreSettingPanelTree(toolbar)
        }
        suppressConflicts()
        toolbar.post(::suppressConflicts)
        toolbar.postDelayed(::suppressConflicts, 64L)
        toolbar.postDelayed(::suppressConflicts, 180L)
        toolbar.postDelayed(::suppressConflicts, 360L)
        toolbar.postDelayed(::suppressConflicts, WETYPE_TOOLBAR_EDIT_SUPPRESS_GRACE_MS)
    }

    private fun isToolbarEditConflictPanel(view: View, className: String): Boolean =
        isModulePanelForToolbarEdit(view) ||
            isSettingKeyboardTypePanel(view, className) ||
            isSettingKeyboardMenuConflictPanel(view, className)

    private fun isSettingKeyboardMenuConflictPanel(view: View, className: String): Boolean =
        className == WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW ||
            className == WETYPE_SETTING_KEYBOARD_TYPE_VIEW ||
            (className.contains("SettingKeyboardType", ignoreCase = true) && view is ViewGroup)

    private fun isSameToolbarEditTree(view: View, toolbar: View): Boolean =
        view === toolbar || isViewInside(view, toolbar) || isViewInside(toolbar, view)

    private fun hideVisibleToolbarEditConflicts(root: View?, toolbar: View, reason: String): Int {
        var hidden = 0
        repeat(8) {
            val conflict = findVisibleToolbarEditConflictPanel(root) ?: return hidden
            if (isSameToolbarEditTree(conflict, toolbar)) return hidden
            diagPanel("toolbarEdit $reason ${panelViewState(conflict)}")
            hideModulePanelForToolbarEdit(conflict)
            hidden++
        }
        return hidden
    }

    private fun isModulePanelForToolbarEdit(view: View): Boolean =
        isPanelOverlayView(view, view.javaClass.name) &&
            !isSettingPanelClass(view.javaClass.name) &&
            !isTranslationPanelView(view, view.javaClass.name)

    private fun hideModulePanelForToolbarEdit(view: View) {
        restoreClipboardOverlayAlphaLeases()
    }

    private fun restoreCustomToolbarIfVisible(root: View?, reason: String): Boolean {
        val toolbar = findVisibleCustomToolbarSettingPanel(root) ?: return false
        if (toolbar == activePanelViewReference?.get() && isVisiblePanelOverlay(toolbar)) return true
        diagPanel("$reason switchToToolbar ${panelViewState(toolbar)} active=$activePanelClassName")
        restoreSettingPanelTree(toolbar)
        activatePanelHideForOverlay(toolbar, toolbar.javaClass.name)
        return true
    }

    private fun activatePanelHideForOverlay(view: View, className: String) {
        val preferredOverlay = choosePreferredPanelOverlay(
            findVisiblePanelOverlay(view.rootView),
            view
        )
            ?.let { if (isVisiblePanelOverlay(view)) view else it }
            ?: view
        if (isCurrentActivePanel(preferredOverlay) && shouldSkipDuplicatePanelRefresh(preferredOverlay)) return
        restoreActiveTranslationOverlay()
        rememberActivePanelOverlay(preferredOverlay)
        hidePanelBackgroundViewsNowAndLater(preferredOverlay)
        restoreActiveTranslationOverlay()
        refreshPanelWindowSurface(preferredOverlay)
    }

    private fun rememberActivePanelOverlay(view: View) {
        if (activePanelViewReference?.get() !== view || activePanelClassName != view.javaClass.name) {
            activePanelActivatedUptimeMs = SystemClock.uptimeMillis()
        }
        panelHideActive = true
        panelRootView = view.rootView
        activePanelClassName = view.javaClass.name
        activePanelViewReference = WeakReference(view)
    }

    private fun isCurrentActivePanel(view: View?): Boolean {
        view ?: return false
        return panelHideActive && activePanelViewReference?.get() === view
    }

    private fun shouldSkipDuplicatePanelRefresh(view: View): Boolean {
        val now = SystemClock.uptimeMillis()
        val ready = isPanelOverlayReadyForRefresh(view)
        val lastView = lastPanelRefreshViewReference?.get()
        val skip = lastView === view &&
            activePanelClassName == view.javaClass.name &&
            now - lastPanelRefreshUptimeMs in 0..WETYPE_PANEL_REFRESH_DEDUP_MS &&
            !(ready && !lastPanelRefreshWasReady)
        lastPanelRefreshViewReference = WeakReference(view)
        lastPanelRefreshUptimeMs = now
        lastPanelRefreshWasReady = ready || (skip && lastPanelRefreshWasReady)
        return skip
    }

    private fun isPanelOverlayReadyForRefresh(view: View): Boolean {
        return view.visibility == View.VISIBLE &&
            view.isShown &&
            view.width > 0 &&
            view.height > 0
    }

    private fun refreshPanelWindowSurface(source: View) {
        val inputMethodService = currentInputMethodService ?: return
        runCatching {
            val exactRoot = exactChromePanelRoot(source)
            if (exactRoot != null) {
                clearPanelBackgroundWithLease(exactRoot)
                applyWindowCorner(inputMethodService)
                source.post {
                    clearPanelBackgroundWithLease(exactRoot)
                    applyWindowCorner(inputMethodService)
                }
                return@runCatching
            }
            applyWindowCorner(inputMethodService)
            scheduleWindowBlur(inputMethodService)
            source.post {
                applyWindowCorner(inputMethodService)
                scheduleWindowBlur(inputMethodService)
            }
        }
    }

    private fun repairStaleModuleCarrierForLandscapeNumeric(view: View, className: String, reason: String) {
        if (className !in WETYPE_LANDSCAPE_NUMERIC_ROOTS || view.visibility != View.VISIBLE) return
        if (view.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE) return
        val service = currentInputMethodService ?: return
        val carrier = getWindowState(service).backgroundCarrier ?: return
        val stale = carrier.clipToOutline || carrier.outlineProvider != ViewOutlineProvider.BACKGROUND
        if (!stale) return
        carrier.background = null
        getWindowState(service).windowBackgroundSignature = null
        carrier.clipToOutline = false
        carrier.outlineProvider = ViewOutlineProvider.BACKGROUND
        carrier.invalidateOutline()
        if (numericOwnerDiagCount < WETYPE_NUMERIC_OWNER_DIAG_LIMIT) {
            numericOwnerDiagCount++
            Log.i("Diagnostic: Numeric carrier reset reason=$reason root=${shortPanelClassName(className)}")
        }
        view.post { scheduleWindowBlur(service) }
    }

    private fun hidePanelBackgroundViewsNowAndLater(source: View) {
        fun hideIfCurrent(expectedPanel: View) {
            if (isCurrentActivePanel(expectedPanel)) {
                hidePanelBackgroundViews(expectedPanel)
            }
        }
        diagPanel("hideSchedule source=${panelViewState(source)}")
        hideIfCurrent(source)
        source.post { hideIfCurrent(source) }
    }

    private fun hidePanelBackgroundViews(source: View) {
        if (!panelHideEnabled || !isCurrentActivePanel(source)) return
        if (source.visibility != View.VISIBLE) return
        val root = source.rootView ?: panelRootView ?: source
        val triggerClassName = activePanelClassName ?: source.javaClass.name
        if (triggerClassName !in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES) return
        panelRootView = root
        val before = referenceUnderlayAlphaLeases.size
        collectReferencePanelAlphaTargets(root).forEach { view ->
            if (view.javaClass.name == WETYPE_IME_CANDIDATE_VIEW_CLASS) {
                detachTranslatingCandidateTopView(view)
            }
            val lease = referenceUnderlayAlphaLeases.getOrPut(view) {
                PanelAlphaLease(view.alpha, 0f)
            }
            if (view.alpha != lease.appliedAlpha) {
                view.alpha = lease.appliedAlpha
                view.invalidate()
            }
        }
        if (referenceUnderlayAlphaLeases.size != before) {
            logPanelTransition("hide:referenceTargets:$triggerClassName") {
                "hide referenceTargets trigger=${shortPanelClassName(triggerClassName)} " +
                    "targets=${referenceUnderlayAlphaLeases.size}"
            }
        }
    }

    private fun hideExactReferenceUnderlays(root: View, triggerClassName: String) {
        if (triggerClassName !in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES) return
        val before = referenceUnderlayAlphaLeases.size
        val protectedPanel = activePanelViewReference?.get()
            ?.takeIf { isSettingPanelClass(triggerClassName) }
        leaseExactReferenceUnderlays(root, triggerClassName, protectedPanel)
        if (referenceUnderlayAlphaLeases.size != before) {
            logPanelTransition("hide:referenceUnderlay:$triggerClassName") {
                "hide referenceUnderlay trigger=${shortPanelClassName(triggerClassName)} " +
                    "underlays=${referenceUnderlayAlphaLeases.size}"
            }
        }
    }

    private fun collectReferencePanelAlphaTargets(root: View): List<View> {
        val result = ArrayList<View>()
        collectReferencePanelAlphaTargets(root, result)
        return result
    }

    private fun collectReferencePanelAlphaTargets(view: View, result: MutableList<View>) {
        val className = view.javaClass.name
        if (className in WETYPE_REFERENCE_PANEL_ALPHA_TARGET_CLASSES) {
            val skipForSettingPanel = activePanelClassName in WETYPE_SETTING_PANEL_CLASSES &&
                className in WETYPE_CANDIDATE_VIEW_CLASSES
            if (!skipForSettingPanel) {
                result.add(view)
            }
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            collectReferencePanelAlphaTargets(group.getChildAt(index), result)
        }
    }

    private fun restoreActivePanelContentTree(view: View) {
        restoreSettingPanelTree(view)
        view.invalidate()
        (view as? ViewGroup)?.invalidate()
    }

    private fun findTranslatingCandidateTopView(parent: ViewGroup): View? {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            if (child.javaClass.simpleName == WETYPE_TRANSLATING_VIEW_SIMPLE_NAME) return child
            if (child is ViewGroup) {
                findTranslatingCandidateTopView(child)?.let { return it }
            }
        }
        return null
    }

    private fun detachTranslatingCandidateTopView(candidateView: View) {
        if (candidateView !is ViewGroup) return
        val translatingView = findTranslatingCandidateTopView(candidateView) ?: return
        if (reparentedTranslatingViews.any { it.translatingView === translatingView }) return
        if (translatingView.parent == candidateView.parent) return
        val originalParent = translatingView.parent as? ViewGroup ?: return
        val originalIndex = originalParent.indexOfChild(translatingView)
        val originalLayoutParams = translatingView.layoutParams
        val grandParent = candidateView.parent as? ViewGroup ?: return
        originalParent.removeView(translatingView)
        val insertIndex = (grandParent.indexOfChild(candidateView) + 1).coerceIn(0, grandParent.childCount)
        grandParent.addView(
            translatingView,
            insertIndex,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        reparentedTranslatingViews.add(
            ReparentedTranslatingView(
                translatingView = translatingView,
                originalParent = originalParent,
                originalIndex = originalIndex,
                originalLayoutParams = originalLayoutParams
            )
        )
    }

    private fun reattachTranslatingCandidateTopViews() {
        val entries = reparentedTranslatingViews.toList()
        reparentedTranslatingViews.clear()
        entries.forEach { info ->
            runCatching {
                val currentParent = info.translatingView.parent as? ViewGroup ?: return@runCatching
                currentParent.removeView(info.translatingView)
                val index = info.originalIndex.coerceIn(0, info.originalParent.childCount)
                info.originalParent.addView(info.translatingView, index, info.originalLayoutParams)
            }
        }
    }

    private fun restorePanelBackgroundViews(rootCandidate: View?) {
        val root = rootCandidate?.rootView ?: panelRootView ?: rootCandidate ?: return
        restoreReferencePanelState(root, "restorePanelBackgroundViews")
        panelChromeAttachListeners.forEach { (view, listener) ->
            view.removeOnAttachStateChangeListener(listener)
        }
        panelChromeAttachListeners.clear()
        panelChromePreDrawListeners.forEach { (view, listener) ->
            runCatching { view.viewTreeObserver.removeOnPreDrawListener(listener) }
        }
        panelChromePreDrawListeners.clear()
        currentInputMethodService?.let { scheduleWindowBlur(it) }
    }

    private fun hideNonActiveSettingPanelTrees(root: View?, activePanel: View) {
        // Reference behavior only hides the fixed underlay target set. It does not hide
        // sibling setting panel trees, so leave host-owned setting content untouched.
    }

    private fun findVisibleCustomToolbarSettingPanel(view: View?): View? {
        view ?: return null
        if (view.javaClass.name == WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW &&
            view.visibility == View.VISIBLE &&
            view.isShown &&
            view.width > 0 &&
            view.height > 0
        ) {
            return view
        }
        val group = view as? ViewGroup ?: return null
        for (index in 0 until group.childCount) {
            val child = findVisibleCustomToolbarSettingPanel(group.getChildAt(index))
            if (child != null) return child
        }
        return null
    }

    private fun stabilizeSettingPanelOverlay(view: View) {
        if (!isSettingPanelClass(view.javaClass.name)) return
        val root = view.rootView ?: panelRootView ?: view
        restoreSettingPanelTree(view)
        hideNonActiveSettingPanelTrees(root, view)
        view.post {
            if (!isCurrentActivePanel(view)) return@post
            restoreSettingPanelTree(view)
            hideNonActiveSettingPanelTrees(root, view)
        }
        view.postDelayed({
            if (!isCurrentActivePanel(view)) return@postDelayed
            restoreSettingPanelTree(view)
            hideNonActiveSettingPanelTrees(root, view)
        }, 64L)
        view.postDelayed({
            if (!isCurrentActivePanel(view)) return@postDelayed
            restoreSettingPanelTree(view)
            hideNonActiveSettingPanelTrees(root, view)
        }, 180L)
        scheduleSettingPanelContentRestore(view)
    }

    private fun scheduleSettingPanelContentRestore(view: View) {
        fun restoreCurrentOnly() {
            restoreSettingPanelTree(view)
        }
        restoreCurrentOnly()
        view.post(::restoreCurrentOnly)
        view.postDelayed(::restoreCurrentOnly, 32L)
        view.postDelayed(::restoreCurrentOnly, 96L)
        view.postDelayed(::restoreCurrentOnly, 180L)
        view.postDelayed(::restoreCurrentOnly, 320L)
    }

    private fun restoreForSettingPanel(view: View) {
        val root = view.rootView ?: panelRootView ?: view
        val activePanel = activePanelViewReference?.get()
            ?.takeIf { isSettingPanelClass(it.javaClass.name) }
        if (panelHideActive && activePanel != null) {
            restoreSettingPanelTree(activePanel)
            hideNonActiveSettingPanelTrees(root, activePanel)
            view.post {
                if (isCurrentActivePanel(activePanel)) {
                    hideNonActiveSettingPanelTrees(root, activePanel)
                }
            }
            view.postDelayed({
                if (isCurrentActivePanel(activePanel)) {
                    hideNonActiveSettingPanelTrees(root, activePanel)
                }
            }, 64L)
            return
        }
        restoreSettingPanelTree(root)
        view.post { restoreSettingPanelTree(root) }
        view.postDelayed({ restoreSettingPanelTree(root) }, 32L)
        view.postDelayed({ restoreSettingPanelTree(root) }, 96L)
        view.postDelayed({ restoreSettingPanelTree(root) }, 180L)
        view.postDelayed({ restoreSettingPanelTree(root) }, 320L)
    }

    private fun restoreSettingPanelTree(view: View) {
        restoreSettingPanelAlphaLeaseFor(view)
    }

    private fun leaseSettingPanelAlpha(view: View, alpha: Float) {
        val existing = settingPanelAlphaLeases[view]
        if (existing == null) {
            settingPanelAlphaLeases[view] = PanelAlphaLease(view.alpha, alpha)
        }
        if (view.alpha != alpha) {
            view.alpha = alpha
            view.invalidate()
        }
    }

    private fun restoreSettingPanelAlphaLeaseFor(view: View) {
        val lease = settingPanelAlphaLeases.remove(view)
        if (lease != null && view.alpha == lease.appliedAlpha) {
            view.alpha = lease.originalAlpha
            view.invalidate()
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            restoreSettingPanelAlphaLeaseFor(group.getChildAt(index))
        }
    }

    private fun restoreSettingPanelAlphaLeases() {
        val leases = settingPanelAlphaLeases.entries.toList()
        settingPanelAlphaLeases.clear()
        leases.forEach { (view, lease) ->
            if (view.alpha == lease.appliedAlpha) {
                view.alpha = lease.originalAlpha
                view.invalidate()
            }
        }
    }

    private fun clearConfirmedPanelRootBackground(view: View) {
        if (!isPanelSurfaceBackgroundView(view, view.javaClass.name)) return
        applyPanelBackgroundLease(view)
    }

    private fun clearPanelSurfaceBackgrounds(view: View) {
        // Traversal discovers owners only; it never changes alpha, visibility, content, click,
        // touch or state layers. Unknown classes/ids fail closed in the exact-owner predicate.
        clearPanelSurfaceBackgrounds(view, 0, intArrayOf(0))
    }

    private fun clearPanelSurfaceBackgrounds(view: View, depth: Int, visited: IntArray) {
        if (depth > WETYPE_PANEL_SURFACE_CLEAR_MAX_DEPTH) return
        if (visited[0]++ >= WETYPE_PANEL_SURFACE_CLEAR_MAX_NODES) return
        if (isPanelSurfaceBackgroundView(view, view.javaClass.name)) {
            applyPanelBackgroundLease(view)
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            if (visited[0] >= WETYPE_PANEL_SURFACE_CLEAR_MAX_NODES) return
            clearPanelSurfaceBackgrounds(group.getChildAt(index), depth + 1, visited)
        }
    }

    private fun exactChromePanelRoot(trigger: View): View? {
        var current: View? = trigger
        var depth = 0
        while (current != null && depth++ < 8) {
            if (current.javaClass.name in WETYPE_EXACT_CHROME_PANEL_ROOTS) return current
            current = current.parent as? View
        }
        return null
    }

    private fun clearPanelBackgroundWithLease(view: View) {
        if (isInsideProtectedPanelTree(view)) return
        val current = view.background ?: return
        val existing = panelSurfaceBackgrounds[view]
        if (existing != null) {
            if (current !== existing.applied) return
            return
        }
        val applied = Color.TRANSPARENT.toDrawable()
        panelSurfaceBackgrounds[view] = PanelBackgroundLease(current, applied)
        val previousSettingGuard = settingKeyboardOpaqueBackgroundGuard.get() == true
        settingKeyboardOpaqueBackgroundGuard.set(true)
        panelSurfaceBackgroundGuard.set(true)
        try {
            view.background = applied
            view.invalidate()
        } finally {
            panelSurfaceBackgroundGuard.set(false)
            settingKeyboardOpaqueBackgroundGuard.set(previousSettingGuard)
        }
    }

    private fun clearSettingPanelBackgroundWithLease(view: View) {
        if (!isSettingKeyboardOpaqueBackgroundView(view, view.javaClass.name)) return
        val current = view.background ?: return
        val existing = panelSurfaceBackgrounds[view]
        if (existing != null) {
            if (current === existing.applied) return
            if (!(current is ColorDrawable && current.color == Color.TRANSPARENT)) {
                existing.original = current
            }
            val previousSettingGuard = settingKeyboardOpaqueBackgroundGuard.get() == true
            settingKeyboardOpaqueBackgroundGuard.set(true)
            panelSurfaceBackgroundGuard.set(true)
            try {
                view.background = existing.applied
                view.invalidate()
                diagSettingOpaque(
                    methodName = "clearSettingPanelBackgroundWithLease",
                    view = view,
                    keyword = "lease-reuse",
                    reason = "existing"
                )
            } finally {
                panelSurfaceBackgroundGuard.set(false)
                settingKeyboardOpaqueBackgroundGuard.set(previousSettingGuard)
            }
            return
        }
        val applied = Color.TRANSPARENT.toDrawable()
        panelSurfaceBackgrounds[view] = PanelBackgroundLease(current, applied)
        val previousSettingGuard = settingKeyboardOpaqueBackgroundGuard.get() == true
        settingKeyboardOpaqueBackgroundGuard.set(true)
        panelSurfaceBackgroundGuard.set(true)
        try {
            view.background = applied
            view.invalidate()
            diagSettingOpaque(
                methodName = "clearSettingPanelBackgroundWithLease",
                view = view,
                keyword = "lease-create",
                reason = "first"
            )
        } finally {
            panelSurfaceBackgroundGuard.set(false)
            settingKeyboardOpaqueBackgroundGuard.set(previousSettingGuard)
        }
    }

    private fun applyPanelBackgroundLease(view: View) {
        val current = view.background ?: return
        val previous = panelSurfaceBackgrounds[view]
        if (previous != null) {
            if (current === previous.applied) return
            if (!(current is ColorDrawable && current.color == Color.TRANSPARENT)) {
                previous.original = current
            }
            panelSurfaceBackgroundGuard.set(true)
            try {
                view.background = previous.applied
            } finally {
                panelSurfaceBackgroundGuard.set(false)
            }
            return
        }
        if (current is ColorDrawable && current.color == Color.TRANSPARENT) return
        val applied = Color.TRANSPARENT.toDrawable()
        panelSurfaceBackgrounds[view] = PanelBackgroundLease(current, applied)
        panelSurfaceBackgroundGuard.set(true)
        try {
            view.background = applied
        } finally {
            panelSurfaceBackgroundGuard.set(false)
        }
    }

    private fun mayClearPanelSurfaceBackground(
        view: View,
        className: String,
        insideActivePanel: Boolean
    ): Boolean {
        if (!insideActivePanel) return isKnownPanelSurfaceBackgroundClass(className)
        val decision = PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
            activePanelKind = PanelLayerIsolationPolicy.classify(activePanelClassName),
            className = className,
            resourceEntryName = resourceEntryName(view),
            insideActivePanel = true
        )
        return decision == PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear
    }

    private fun resourceEntryName(view: View): String? = runCatching {
        if (view.id != View.NO_ID) view.resources.getResourceEntryName(view.id) else null
    }.getOrNull()


    private fun isInsideImagePreviewPanelTree(view: View): Boolean = isImagePreviewProtectedTree(view)

    private fun isImagePreviewProtectedTree(view: View): Boolean {
        var current: View? = view
        while (current != null) {
            if (PanelLayerIsolationPolicy.isImagePreviewPanelTreeClass(current.javaClass.name) ||
                PanelLayerIsolationPolicy.isProtectedImagePreviewContent(current.javaClass.name, resourceEntryName(current))
            ) return true
            current = current.parent as? View
        }
        return false
    }

    private fun isImagePreviewProtectedContent(view: View): Boolean =
        PanelLayerIsolationPolicy.isProtectedImagePreviewContent(view.javaClass.name, resourceEntryName(view)) ||
            isImagePreviewProtectedTree(view) && view is ImageView

    private fun restorePanelSurfaceBackgrounds() {
        val entries = panelSurfaceBackgrounds.entries.toList()
        panelSurfaceBackgrounds.clear()
        if (shouldKeepKeyboardBackgroundsHidden()) {
            // These views are recycled between normal keyboard, toolbar and logo pages. Keeping
            // their native opaque drawables cleared prevents a one-frame flash while content
            // alpha leases above are still being released.
            return
        }
        entries.forEach { (view, lease) ->
            if (view.background !== lease.applied) return@forEach
            panelSurfaceBackgroundGuard.set(true)
            try {
                view.background = lease.original
                view.invalidate()
            } finally {
                panelSurfaceBackgroundGuard.set(false)
            }
        }
    }

    private fun collectPanelBackgroundViews(root: View): List<View> {
        val result = ArrayList<View>()
        collectPanelBackgroundViews(root, result)
        return result
    }

    private fun collectPanelBackgroundViews(view: View, result: MutableList<View>) {
        val className = view.javaClass.name
        if (isPanelBackgroundView(view, className) && shouldHidePanelBackgroundView(view, className)) {
            result.add(view)
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            collectPanelBackgroundViews(group.getChildAt(index), result)
        }
    }

    private fun shouldHidePanelBackgroundView(view: View, className: String): Boolean {
        val activePanelKind = PanelLayerIsolationPolicy.classify(activePanelClassName)
        if (!PanelLayerIsolationPolicy.mayMutateUnderlay(activePanelKind)) return false
        val activePanel = activePanelViewReference?.get()
        if (activePanel == null) return false
        if (isViewInside(view, activePanel)) return false
        return className in WETYPE_PANEL_BACKGROUND_CLASSES
    }

    private fun isViewInside(view: View, ancestor: View): Boolean {
        var current: View? = view
        while (current != null) {
            if (current === ancestor) return true
            current = current.parent as? View
        }
        return false
    }

    private fun isInsideProtectedPanelTree(view: View): Boolean {
        var current: View? = view
        while (current != null) {
            if (isProtectedPanelContentClass(current.javaClass.name)) return true
            current = current.parent as? View
        }
        return false
    }

    private fun restoreProtectedPanelContentAlpha(view: View) {
        // No module-owned lease exists for protected content; never normalize host alpha.
    }

    private fun isInInactiveSettingPanelTree(view: View): Boolean {
        val activePanel = activePanelViewReference?.get() ?: return false
        if (!isInsideProtectedPanelTree(view)) return false
        return !isViewInside(view, activePanel) && !isViewInside(activePanel, view)
    }

    private fun isConfirmedPanelChromeTarget(view: View, activePanel: View): Boolean {
        val className = view.javaClass.name
        if (view === activePanel) return true
        if (!isViewInside(view, activePanel)) return false
        return className in WETYPE_PANEL_OVERLAY_CLASSES ||
            className in WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES
    }

    private fun isWeTypeKeyboardContainer(view: View, className: String): Boolean {
        return className.startsWith("com.tencent.wetype.plugin.hld") &&
            view is ViewGroup &&
            className.contains("Keyboard") &&
            !isPanelOverlayView(view, className)
    }

    private fun isPanelOverlayView(view: View, className: String): Boolean {
        return className in WETYPE_REFERENCE_PANEL_TRIGGER_CLASSES &&
            !isSettingPanelClass(className)
    }

    private fun isTranslationPanelView(view: View, className: String): Boolean =
        view is ViewGroup && className.startsWith(WETYPE_TRANSLATION_PACKAGE_PREFIX)

    private fun isPanelBackgroundView(view: View, className: String): Boolean {
        return className in WETYPE_PANEL_BACKGROUND_CLASSES
    }

    private fun isPanelSurfaceBackgroundView(view: View, className: String): Boolean {
        if (className in WETYPE_PANEL_OVERLAY_CLASSES ||
            className in WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES
        ) {
            return true
        }
        if (isSettingKeyboardOpaqueBackgroundView(view, className)) return true
        val activePanel = activePanelViewReference?.get() ?: return false
        val insideActivePanel = view === activePanel || isViewInside(view, activePanel)
        val decision = PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
            activePanelKind = PanelLayerIsolationPolicy.classify(activePanelClassName),
            className = className,
            resourceEntryName = resourceEntryName(view),
            insideActivePanel = insideActivePanel
        )
        return decision == PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear
    }

    private fun isKnownPanelSurfaceBackgroundClass(className: String): Boolean =
        className in WETYPE_PANEL_OVERLAY_CLASSES ||
            className in WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES ||
            className in WETYPE_SETTING_PANEL_SURFACE_BACKGROUND_CLASSES

    private fun isExactPanelAnonymousChromeContainer(view: View, activePanel: View): Boolean {
        if (view === activePanel) return false
        if (resourceEntryName(view) != null) return false
        if (view !is ViewGroup) return false
        val className = view.javaClass.name
        if (className.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.")) return false
        if (isInsideProtectedPanelTree(view)) return false
        var current: View? = view.parent as? View
        var depth = 1
        while (current != null && current !== activePanel && depth++ <= 3) {
            current = current.parent as? View
        }
        if (current !== activePanel || depth > 4) return false
        return className == "android.widget.FrameLayout" ||
            className == "android.widget.LinearLayout" ||
            className == "android.widget.RelativeLayout" ||
            className == "androidx.constraintlayout.widget.ConstraintLayout"
    }

    private fun isEmojiPanelActive(): Boolean {
        val className = activePanelClassName ?: return false
        return isEmojiPanelClass(className)
    }

    private fun resolveActiveWallpaperTarget(): String {
        val className = activePanelClassName ?: return "main"
        return when {
            isEmojiPanelClass(className) -> "emoji"
            className.contains("ImagePreview", ignoreCase = true) ||
                className == "com.tencent.wetype.plugin.hld.keyboard.S33ImagePreviewKeyboard" -> "clipboard"
            className.contains("Clipboard", ignoreCase = true) -> "clipboard"
            className == "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard" -> "clipboard"
            else -> "main"
        }
    }

    private fun isSettingPanelClass(className: String?): Boolean {
        className ?: return false
        return className in WETYPE_SETTING_PANEL_CLASSES
    }

    private fun isProtectedPanelContentClass(className: String?): Boolean =
        isSettingPanelClass(className) ||
            className?.startsWith(WETYPE_TRANSLATION_PACKAGE_PREFIX) == true

    private fun shouldProtectSettingPanelContent(view: View, className: String?): Boolean {
        if (!isSettingPanelClass(className)) return false
        if (className == WETYPE_SETTING_KEYBOARD_TYPE_VIEW) return true
        if (activePanelClassName == WETYPE_SETTING_KEYBOARD_TYPE_VIEW) {
            val activePanel = activePanelViewReference?.get()
            if (activePanel != null && !isViewInside(view, activePanel)) return false
        }
        return true
    }

    private fun shouldRestoreForSettingPanel(view: View, className: String?): Boolean {
        if (!isSettingPanelClass(className)) return false
        if (className in WETYPE_SETTING_PANEL_CLASSES) return false
        if (activePanelClassName == WETYPE_SETTING_KEYBOARD_TYPE_VIEW) {
            val activePanel = activePanelViewReference?.get()
            if (activePanel != null && isViewInside(view, activePanel)) return false
        }
        return true
    }

    private fun containsKeyboardTypePanel(view: View?): Boolean {
        view ?: return false
        if (view.javaClass.name == WETYPE_SETTING_KEYBOARD_TYPE_VIEW && view.parent != null) return true
        val group = view as? ViewGroup ?: return false
        for (index in 0 until group.childCount) {
            if (containsKeyboardTypePanel(group.getChildAt(index))) return true
        }
        return false
    }

    private fun isCustomToolbarSettingPanelClass(className: String?): Boolean {
        className ?: return false
        return className == WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW
    }

    internal fun stabilizeSettingKeyboardOpaqueBackground(view: View, reason: String = "setter") {
        if (settingKeyboardOpaqueBackgroundGuard.get() == true) return
        val className = view.javaClass.name
        if (!isSettingKeyboardOpaqueBackgroundView(view, className)) return
        diagSettingOpaque(
            methodName = "stabilizeSettingKeyboardOpaqueBackground",
            view = view,
            keyword = "panel-hooks-own-visibility",
            reason = reason,
            stage = "skip"
        )
    }

    private fun isSettingKeyboardOpaqueBackgroundView(view: View, className: String): Boolean {
        if (className !in WETYPE_SETTING_PANEL_SURFACE_BACKGROUND_CLASSES) return false
        return view is ViewGroup || className == WETYPE_SETTING_KEYBOARD_TYPE_VIEW
    }

    private fun schedulePanelOverlayValidation(inputMethodService: Any) {
        val root = resolveRootView(inputMethodService) ?: panelRootView ?: return
        root.postDelayed({ restorePanelBackgroundViewsIfNoPanelOverlay(root, "validate") }, 120L)
    }

    private fun scheduleRestoreIfNoPanelOverlay(root: View) {
        root.postDelayed({ restorePanelBackgroundViewsIfNoPanelOverlay(root, "hidden") }, 32L)
    }

    private fun restorePanelBackgroundViewsIfNoPanelOverlay(root: View, reason: String = "validate") {
        if (!panelHideActive) return
        val activeOverlay = findVisiblePanelOverlay(root)
        if (activeOverlay == null) {
            diagPanel("$reason restore noOverlay active=$activePanelClassName")
            restorePanelBackgroundViews(root)
        } else {
            diagPanel("$reason keep overlay=${panelViewState(activeOverlay)} active=$activePanelClassName")
            activatePanelHideForOverlay(activeOverlay, activeOverlay.javaClass.name)
        }
    }

    private fun containsVisiblePanelOverlay(view: View?): Boolean {
        return findVisiblePanelOverlay(view) != null
    }

    private fun findVisiblePanelOverlay(view: View?): View? {
        val remembered = activePanelViewReference?.get()
            ?.takeIf { active ->
                isPanelOverlayView(active, active.javaClass.name) &&
                    (view == null ||
                        active.rootView == view ||
                        active.rootView == panelRootView)
            }
        return collectVisiblePanelOverlays(view, choosePreferredPanelOverlay(null, remembered))
    }

    private fun collectVisiblePanelOverlays(view: View?, initialBest: View?): View? {
        view ?: return initialBest
        var best = initialBest
        if (isVisiblePanelOverlay(view)) {
            best = choosePreferredPanelOverlay(best, view)
        }
        val group = view as? ViewGroup ?: return best
        for (index in 0 until group.childCount) {
            best = collectVisiblePanelOverlays(group.getChildAt(index), best)
        }
        return best
    }

    private fun findVisibleModulePanelOverlay(view: View?): View? {
        view ?: return null
        var best: View? = null
        if (isVisiblePanelOverlay(view) && isModulePanelForToolbarEdit(view)) {
            best = choosePreferredPanelOverlay(best, view)
        }
        val group = view as? ViewGroup ?: return best
        for (index in 0 until group.childCount) {
            best = choosePreferredPanelOverlay(best, findVisibleModulePanelOverlay(group.getChildAt(index)))
        }
        return best
    }

    private fun findVisibleToolbarEditConflictPanel(view: View?): View? {
        view ?: return null
        var best: View? = null
        if (isVisibleToolbarEditConflictPanel(view)) {
            best = choosePreferredPanelOverlay(best, view)
        }
        val group = view as? ViewGroup ?: return best
        for (index in 0 until group.childCount) {
            best = choosePreferredPanelOverlay(best, findVisibleToolbarEditConflictPanel(group.getChildAt(index)))
        }
        return best
    }

    private fun isVisibleToolbarEditConflictPanel(view: View): Boolean {
        val className = view.javaClass.name
        if (!isToolbarEditConflictPanel(view, className)) return false
        val toolbar = hostToolbarEditViewReference?.get()
        if (toolbar != null && isSameToolbarEditTree(view, toolbar)) return false
        return view.visibility == View.VISIBLE &&
            view.isShown &&
            view.alpha > 0.01f &&
            view.width > 0 &&
            view.height > 0
    }

    private fun isVisiblePanelOverlay(view: View): Boolean {
        val className = view.javaClass.name
        return isPanelOverlayView(view, className) &&
            view.visibility == View.VISIBLE &&
            view.isShown &&
            view.alpha > 0.01f &&
            view.width > 0 &&
            view.height > 0
    }

    private fun choosePreferredPanelOverlay(current: View?, candidate: View?): View? {
        candidate ?: return current
        current ?: return candidate
        return if (panelOverlayPriority(candidate.javaClass.name) >=
            panelOverlayPriority(current.javaClass.name)
        ) {
            candidate
        } else {
            current
        }
    }

    private fun panelOverlayPriority(className: String): Int {
        return when {
            isEmojiPanelClass(className) -> 300
            className.contains("CustomPhrase") || className.contains("Clipboard") -> 200
            className == WETYPE_SETTING_KEYBOARD_TYPE_VIEW -> 130
            className == WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW -> 120
            isSettingPanelClass(className) -> 100
            else -> 0
        }
    }

    private fun isEmojiPanelClass(className: String): Boolean {
        return className in WETYPE_EMOJI_PANEL_CLASSES ||
            className.startsWith("com.tencent.wetype.plugin.hld.emoji.") ||
            className.contains("Emoji")
    }

    private fun isClipboardOrEmojiChromeClass(className: String?): Boolean {
        val kind = PanelLayerIsolationPolicy.classify(className)
        return kind == PanelLayerIsolationPolicy.PanelKind.Clipboard ||
            kind == PanelLayerIsolationPolicy.PanelKind.Emoji
    }

    private fun isTranslationPanelClass(className: String?): Boolean =
        className?.startsWith(WETYPE_TRANSLATION_PACKAGE_PREFIX) == true

    private fun resolveRootView(inputMethodService: Any): View? {
        return runCatching {
            val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return@runCatching null
            val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return@runCatching null
            window.decorView.rootView ?: window.decorView
        }.getOrNull()
    }

    private fun shouldLogPanelView(className: String): Boolean {
        return isSettingPanelClass(className) ||
            isTranslationPanelClass(className) ||
            className in WETYPE_PANEL_OVERLAY_CLASSES ||
            className in WETYPE_PANEL_BACKGROUND_CLASSES ||
            className in WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES
    }

    private fun panelViewState(view: View): String {
        return "${shortPanelClassName(view.javaClass.name)} vis=${view.visibility} shown=${view.isShown} size=${view.width}x${view.height} alpha=${view.alpha}"
    }

    private fun shortPanelClassName(className: String?): String {
        className ?: return "null"
        return className.substringAfterLast('.')
    }

    private fun diagPanel(message: String) {
        // High-frequency panel diagnostics were useful while locating the hidden surfaces, but
        // logging every add/visibility callback stalls keyboard inflation on the main thread.
    }

    private fun diagSettingOpaque(
        methodName: String,
        view: View,
        keyword: String,
        reason: String,
        stage: String = "hit"
    ) {
        val className = view.javaClass.name
        val key = "$methodName|$className|$keyword|$reason|$stage"
        val now = SystemClock.uptimeMillis()
        val previous = settingOpaqueDiagLastUptimeMs[key] ?: Long.MIN_VALUE
        if (previous != Long.MIN_VALUE && now - previous < WETYPE_SETTING_OPAQUE_DIAG_DEDUP_MS) return
        settingOpaqueDiagLastUptimeMs[key] = now
        val background = view.background
        val backgroundDesc = when (background) {
            null -> "bg=null"
            is ColorDrawable -> "bg=ColorDrawable#${Integer.toHexString(background.color)}"
            else -> "bg=${background.javaClass.simpleName}"
        }
        Log.i(
            "$WETYPE_PANEL_DIAG_TAG: method=$methodName keyword=$keyword reason=$reason stage=$stage " +
                "className=$className shortClass=${shortPanelClassName(className)} entry=${resourceEntryName(view)} " +
                "state=${panelViewState(view)} $backgroundDesc " +
                "panelHideEnabled=$panelHideEnabled panelHideActive=$panelHideActive"
        )
    }

    private fun logPanelTransition(key: String, message: () -> String) {
        val now = SystemClock.uptimeMillis()
        val previous = panelTransitionLogUptimeMs[key] ?: Long.MIN_VALUE
        if (previous != Long.MIN_VALUE && now - previous < 750L) return
        panelTransitionLogUptimeMs[key] = now
        Log.i("PanelTransition: ${message()}")
    }
}
