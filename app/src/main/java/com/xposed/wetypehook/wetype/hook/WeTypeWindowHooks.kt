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
import android.os.Looper
import android.os.SystemClock
import android.util.TypedValue
import android.view.RoundedCorner
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.drawable.toDrawable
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
import de.robv.android.xposed.XC_MethodHook
import java.io.File
import java.io.FileOutputStream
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
private const val WETYPE_BACKGROUND_SETTLE_RETRY = 6
private const val WETYPE_BACKGROUND_RETRY_DELAY_MS = 48L
private const val WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX = 2
private const val WETYPE_HARDWARE_VIEW_CLASS_PREFIX = "com.tencent.wetype.plugin.hld.hardware."
private const val WETYPE_FLOAT_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.float."
private const val WETYPE_FLOATVIEW_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.floatview."
private const val WETYPE_PANEL_DIAG_TAG = "WeTyperDiag"
private const val WETYPE_PANEL_REFRESH_DEDUP_MS = 220L
private const val WETYPE_PANEL_RESTORE_GRACE_MS = 520L

private val WETYPE_HARDWARE_VIEW_ID_NAMES = arrayOf(
    "hardware_keyboard_candidate_container_view",
    "hardware_keyboard_pending_container_view",
    "hardware_keyboard_alternative_container_view",
    "hardware_keyboard_candidate_recyclerview",
    "hardware_keyboard_candidate_right_container"
)

private val WETYPE_PANEL_OVERLAY_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard",
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView",
    "com.tencent.wetype.plugin.hld.keyboard.S29ClipboardCleanRecordKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.S34ClipboardBombKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard"
)

private val WETYPE_PANEL_BACKGROUND_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.handwrite.ImeHandWriteKeyboardView",
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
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
    "com.tencent.wetype.plugin.hld.customphrase.ImeCustomPhraseItemScrollView",
    "com.tencent.wetype.plugin.hld.view.ImeRadiusLinearLayout",
    "com.tencent.wetype.plugin.hld.view.ImeRadiusConstraintLayout",
    "com.tencent.wetype.plugin.hld.view.ImeRadiusFrameLayout",
    "com.tencent.wetype.plugin.hld.view.ImeRadiusRelativeLayout"
)

private val WETYPE_EMOJI_PANEL_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView",
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard"
)

private val WETYPE_SETTING_PANEL_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"
)

private const val WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView"

private const val WETYPE_SETTING_KEYBOARD_TYPE_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"

private val WETYPE_CANDIDATE_VIEW_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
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

internal object WeTypeWindowHooks {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val wallpaperBitmapCache = mutableMapOf<String, Bitmap>()
    @Volatile
    private var wallpaperProviderRetryAfterUptimeMs: Long = 0L

    private data class WallpaperSource(
        val file: File,
        val identity: String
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
        var floatPopupSetterLogKeys: MutableSet<String> = LinkedHashSet(),
        var floatPopupOpaqueSnapshotLogged: Boolean = false
    )

    private data class BackgroundDrawableResult(
        val drawable: Drawable,
        val hasBlur: Boolean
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

        fun hasResolvedBackgroundBounds(visibleImeHeightPx: Int?): Boolean {
            return resolvedBackgroundTop(visibleImeHeightPx) != null
        }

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
            if (top <= 0) return null
            if (top >= decorHeight) return null
            return top.coerceIn(0, decorHeight)
        }

        fun backgroundBottom(): Int? =
            visibleContentBounds()?.second

        private fun visibleContentBounds(): Pair<Int, Int>? {
            val bounds = listOf(candidatesFrame, inputFrame, inputView)
                .filter { snapshot -> snapshot?.hasVisibleHeight() == true }
                .mapNotNull { snapshot ->
                    val resolved = snapshot ?: return@mapNotNull null
                    val top = resolved.locationY.takeIf { it > 0 } ?: resolved.top.takeIf { it > 0 } ?: 0
                    top to (top + resolved.height)
                }
            if (bounds.isEmpty()) return null
            val minTop = bounds.minOf { it.first }
            val maxBottom = bounds.maxOf { it.second }
            return minTop to maxBottom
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
    private var lastPanelRefreshViewReference: WeakReference<View>? = null

    @Volatile
    private var lastPanelRefreshUptimeMs = 0L

    @Volatile
    private var lastPanelRefreshWasReady = false

    @Volatile
    private var currentInputMethodService: Any? = null

    private val panelSurfaceBackgrounds = WeakHashMap<View, Drawable?>()
    private val panelSurfaceBackgroundGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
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
                onWindowStage(param.thisObject, "onStartInputView")
            }
            runCatching {
                inputMethodService.getMethod("onWindowShown").hookAfter { param ->
                    onWindowStage(param.thisObject, "onWindowShown")
                }
            }
            runCatching {
                inputMethodService.getMethod("updateFullscreenMode").hookAfter { param ->
                    onWindowStage(param.thisObject, "updateFullscreenMode")
                }
            }
            inputMethodService.getMethod(
                "onComputeInsets",
                InputMethodService.Insets::class.java
            ).hookAfter { param ->
                onComputeInsets(param.thisObject, param.args.getOrNull(0) as? InputMethodService.Insets)
            }
            runCatching {
                inputMethodService.getMethod("onWindowHidden").hookAfter { param ->
                    onWindowInactive(param.thisObject, removeCarrier = false)
                }
            }
            runCatching {
                inputMethodService.getMethod("hideWindow").hookAfter { param ->
                    onWindowInactive(param.thisObject, removeCarrier = false)
                }
            }
            runCatching {
                inputMethodService.getMethod("onDestroy").hookAfter { param ->
                    onWindowInactive(param.thisObject, removeCarrier = true)
                }
            }
            hookPanelHide()
            Log.i("Success: Hook WeType window blur")
        }.onFailure {
            Log.i("Failed: Hook WeType window blur")
            Log.i(it)
        }
    }

    fun hookWindowCorner() {
        runCatching {
            val inputMethodService = loadClassOrNull("android.inputmethodservice.InputMethodService")
                ?: error("Failed to load InputMethodService")

            inputMethodService.getMethod("onCreate").hookAfter { param ->
                applyWindowCorner(param.thisObject)
            }
            inputMethodService.getMethod(
                "onStartInputView",
                EditorInfo::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                applyWindowCorner(param.thisObject)
            }
            runCatching {
                inputMethodService.getMethod("onWindowShown").hookAfter { param ->
                    applyWindowCorner(param.thisObject)
                }
            }
            Log.i("Success: Hook WeType window corner")
        }.onFailure {
            Log.i("Failed: Hook WeType window corner")
            Log.i(it)
        }
    }

    private fun onComputeInsets(inputMethodService: Any, insets: InputMethodService.Insets?) {
        runCatching {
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
        runCatching {
            currentInputMethodService = inputMethodService
            val state = getWindowState(inputMethodService)
            when (stage) {
                "onStartInputView" -> {
                    panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
                    if (panelHideActive) {
                        restorePanelBackgroundViews(resolveRootView(inputMethodService))
                    }
                    schedulePanelOverlayValidation(inputMethodService)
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
        val token = ++state.blurApplyToken
        applyWindowBlurWhenReady(inputMethodService, token, 0)
    }

    private fun applyWindowBlurWhenReady(inputMethodService: Any, token: Int, attempt: Int) {
        if (!isMainThread()) {
            mainHandler.post { applyWindowBlurWhenReady(inputMethodService, token, attempt) }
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
            val snapshot = collectWindowSnapshot(inputMethodService) ?: return

            if (shouldHideBackground(inputMethodService, decorView, state)) {
                hideBackgroundCarrier(state)
                return
            }

            if (snapshot.isLayoutReady() && snapshot.hasResolvedBackgroundBounds(state.computedVisibleImeHeightPx)) {
                applyBackgroundCarrier(inputMethodService, window, decorView, context, state, snapshot)
                scheduleBackgroundSettle(inputMethodService, token, WETYPE_BACKGROUND_SETTLE_RETRY)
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
            if (popupWindowClass != null) {
                val hookedSignatures = LinkedHashSet<String>()
                val popupMethods = (popupWindowClass.declaredMethods.asSequence() + popupWindowClass.methods.asSequence())
                    .filter { method ->
                        method.name == "showAtLocation" ||
                            method.name == "showAsDropDown" ||
                            method.name == "invokePopup" ||
                            method.name == "dismiss"
                    }
                    .distinctBy { method ->
                        method.name + method.parameterTypes.joinToString(prefix = "(", postfix = ")") { it.name }
                    }
                    .toList()
                popupMethods.forEach { method ->
                    runCatching {
                        method.isAccessible = true
                        if (method.name == "dismiss") {
                            method.hookAfter { param -> onFloatingPopupDismissed(param.thisObject) }
                        } else {
                            method.hookAfter { param -> onFloatingPopupShown(param.thisObject) }
                        }
                        hookedSignatures.add(
                            method.name + method.parameterTypes.joinToString(prefix = "(", postfix = ")") { it.simpleName }
                        )
                    }
                }
                runCatching {
                    popupWindowClass.getMethod("setBackgroundDrawable", Drawable::class.java)
                        .hookBefore { param -> keepFloatPopupWindowBackgroundTransparent(param) }
                }
                Log.i("Success: Hook WeType float keyboard blur popupMethods=${hookedSignatures.size}")
            }
        }.onFailure {
            Log.i("Failed: Hook WeType float keyboard blur")
            Log.i(it)
        }

        runCatching {
            val hookedWindowManagerMethods = LinkedHashSet<String>()
            listOf("android.view.WindowManagerGlobal", "android.view.WindowManagerImpl").forEach { className ->
                val windowManagerClass = loadClassOrNull(className) ?: return@forEach
                (windowManagerClass.declaredMethods.asSequence() + windowManagerClass.methods.asSequence())
                    .filter { method ->
                        method.name == "addView" &&
                            method.parameterTypes.isNotEmpty() &&
                            View::class.java.isAssignableFrom(method.parameterTypes[0])
                    }
                    .distinctBy { method ->
                        method.name + method.parameterTypes.joinToString(prefix = "(", postfix = ")") { it.name }
                    }
                    .forEach { method ->
                        runCatching {
                            method.isAccessible = true
                            method.hookAfter { param ->
                                val view = param.args.getOrNull(0) as? View ?: return@hookAfter
                                onFloatingPopupViaWindowManager(view)
                            }
                            hookedWindowManagerMethods.add(
                                "$className#" + method.name +
                                    method.parameterTypes.joinToString(prefix = "(", postfix = ")") { it.simpleName }
                            )
                        }
                    }
            }
            Log.i("Success: Hook WeType float keyboard WindowManager entries=${hookedWindowManagerMethods.size}")
        }.onFailure {
            Log.i("Failed: Hook WeType float keyboard WindowManager entries")
            Log.i(it)
        }
    }

    private fun keepFloatPopupWindowBackgroundTransparent(param: XC_MethodHook.MethodHookParam) {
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
            Log.i("$WETYPE_PANEL_DIAG_TAG: float popup show content=${contentView.javaClass.name} rootMatches=$rootMatches keyboardMatches=$keyboardMatches")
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
        val decorGroup = contentView.parent as? ViewGroup ?: return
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

        runCatching { popupWindow.invokeMethodAs<Any>("setBackgroundDrawable", ColorDrawable(Color.TRANSPARENT)) }
        clearFloatKeyboardReferenceTree(decorGroup, state)
        clearFloatKeyboardReferenceTree(contentView, state)
        Log.i("$WETYPE_PANEL_DIAG_TAG: float popup tree cleared saved=${state.floatPopupClearedBackgrounds.size} content=${contentView.javaClass.name} decor=${decorGroup.javaClass.name}")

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
        Log.i("$WETYPE_PANEL_DIAG_TAG: float carrier background hasBlur=${result.hasBlur} target=${decorGroup.javaClass.name} size=${decorGroup.width}x${decorGroup.height}")
        if (result.hasBlur) {
            logFloatPopupOpaqueSnapshot(decorGroup)
        }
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

    private fun removeFloatKeyboardCarrier(state: WeTypeWindowState) {
        state.floatPopupBackgroundApplyToken++
        if (state.floatPopupWindow != null && state.floatPopupOriginalBg != null) {
            val previousGuard = floatPopupWindowBackgroundGuard.get() == true
            floatPopupWindowBackgroundGuard.set(true)
            try {
                runCatching {
                    state.floatPopupWindow?.invokeMethodAs<Any>(
                        "setBackgroundDrawable",
                        state.floatPopupOriginalBg
                    )
                }
            } finally {
                floatPopupWindowBackgroundGuard.set(previousGuard)
            }
        }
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
        restoreFloatKeyboardBackgrounds(state)
        state.floatPopupWindow = null
        state.floatPopupDecor = null
        state.floatPopupContent = null
        state.floatPopupCarrier = null
        state.floatPopupHighlight = null
        state.floatPopupOriginalBg = null
        state.floatPopupHeightChangeListener = null
        state.floatPopupSetterLogKeys.clear()
        state.floatPopupOpaqueSnapshotLogged = false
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
            if (!hadSavedValue) state.floatPopupClearedBackgrounds[view] = view.drawable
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
        val key = "$setter:${view.javaClass.name}:${System.identityHashCode(view)}"
        if (!state.floatPopupSetterLogKeys.add(key)) return
        Log.i(
            "$WETYPE_PANEL_DIAG_TAG: float setter blocked setter=$setter" +
                " view=${view.javaClass.name}" +
                " value=${value?.javaClass?.name ?: value}" +
                " size=${view.width}x${view.height}"
        )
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

    private fun restoreFloatKeyboardBackgrounds(state: WeTypeWindowState) {
        if (state.floatPopupClearedBackgrounds.isEmpty()) return
        val previousGuard = floatPopupContentSetterGuard.get() == true
        floatPopupContentSetterGuard.set(true)
        try {
            state.floatPopupClearedBackgrounds.forEach { (view, drawable) ->
                runCatching {
                    if (view is ImageView && view.scaleType == ImageView.ScaleType.FIT_XY) {
                        view.setImageDrawable(drawable)
                    } else {
                        view.background = drawable
                    }
                }
            }
            state.floatPopupClearedBackgrounds.clear()
        } finally {
            floatPopupContentSetterGuard.set(previousGuard)
        }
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

    private fun onWindowInactive(inputMethodService: Any, removeCarrier: Boolean) {
        if (!isMainThread()) {
            mainHandler.post { onWindowInactive(inputMethodService, removeCarrier) }
            return
        }
        runCatching {
            val state = getWindowState(inputMethodService)
            state.windowVisible = false
            state.blurEligible = false
            state.computedVisibleImeHeightPx = null
            state.blurApplyToken++
            if (panelHideActive) {
                restorePanelBackgroundViews(resolveRootView(inputMethodService))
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
    ) {
        window.setBackgroundBlurRadius(0)
        window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())

        if (shouldHideBackground(inputMethodService, decorView, state)) {
            hideBackgroundCarrier(state)
            return
        }

        val decorGroup = decorView as? ViewGroup ?: return
        if (!snapshot.hasResolvedBackgroundBounds(state.computedVisibleImeHeightPx)) {
            keepBackgroundCarrierDuringTransientLayout(state)
            return
        }
        val decorHeight = snapshot.decorView?.height ?: decorGroup.height
        val backgroundTop = snapshot.backgroundTop(state.computedVisibleImeHeightPx)
            ?.coerceIn(0, decorHeight)
            ?: run {
                keepBackgroundCarrierDuringTransientLayout(state)
                return
            }
        val backgroundBottom = decorHeight
        val backgroundHeight = (backgroundBottom - backgroundTop).coerceAtLeast(0)
        val carrier = ensureBackgroundCarrier(context, decorGroup, state, inputMethodService)
        val layoutParams = (carrier.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, backgroundHeight)
        layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
        layoutParams.height = backgroundHeight
        layoutParams.topMargin = backgroundTop
        carrier.layoutParams = layoutParams

        val cornerRadii = resolveCornerRadii(decorView, context, state)
        if (backgroundHeight < cornerRadii.maxRadius()) {
            keepBackgroundCarrierDuringTransientLayout(state)
            return
        }

        carrier.visibility = View.VISIBLE
        applyContinuousCornerOutline(carrier, cornerRadii)
        carrier.background = createBackgroundDrawable(carrier, context, cornerRadii)
        setupHeightChangeListeners(inputMethodService, context, state)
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
        if (existing != null) return existing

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
        (carrier.layoutParams as? FrameLayout.LayoutParams)?.let { layoutParams ->
            layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
            layoutParams.height = 0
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
        val carrier = state.backgroundCarrier ?: return
        (carrier.parent as? ViewGroup)?.removeView(carrier)
        state.backgroundCarrier = null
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
        includeWallpaper = false,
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
        return decodeWallpaperDrawableDirect(context, directSource)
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
                gravity = Gravity.FILL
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
        if (SystemClock.uptimeMillis() < wallpaperProviderRetryAfterUptimeMs) return null
        val refreshed = runCatching {
            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            if (tempFile.length() <= 0L) return@runCatching false
            if (cacheFile.exists()) cacheFile.delete()
            tempFile.renameTo(cacheFile)
        }.onFailure {
            wallpaperProviderRetryAfterUptimeMs = SystemClock.uptimeMillis() + 30_000L
            Log.i("Failed: Refresh keyboard wallpaper from provider; using host cache")
            Log.i(it)
        }.getOrDefault(false)
        if (refreshed) wallpaperProviderRetryAfterUptimeMs = 0L
        if (!refreshed && (!cacheFile.isFile || cacheFile.length() <= 0L)) return null
        return decodeWallpaperProviderCache(context, target, path, cacheFile)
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

    private fun hookPanelHide() {
        runCatching {
            hookViewGroupAddView()
            hookPanelSurfaceBackgroundSetters()
            View::class.java.getMethod("setVisibility", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val view = param.thisObject as? View ?: return@hookAfter
                    val visibility = param.args.getOrNull(0) as? Int ?: return@hookAfter
                    if (visibility == View.VISIBLE) {
                        handlePanelVisibilityChanged(view)
                    } else {
                        handlePanelVisibilityHidden(view)
                    }
                }
            View::class.java.getMethod("setAlpha", Float::class.javaPrimitiveType)
                .hookAfter { param ->
                    val view = param.thisObject as? View ?: return@hookAfter
                    restoreProtectedPanelContentAlpha(view)
                }
            Log.i("Success: Hook WeType panel hide")
        }.onFailure {
            Log.i("Failed: Hook WeType panel hide")
            Log.i(it)
        }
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

    private fun clearFloatPopupDrawableBackground(param: XC_MethodHook.MethodHookParam): Boolean {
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

    private fun clearFloatPopupColorBackground(param: XC_MethodHook.MethodHookParam): Boolean {
        if (floatPopupContentSetterGuard.get() == true) return false
        val view = param.thisObject as? View ?: return false
        val state = findActiveFloatStateForView(view) ?: return false
        if (isFloatOverlayView(view)) return false
        state.floatPopupClearedBackgrounds.putIfAbsent(view, view.background)
        logFloatPopupSetterHit(state, view, "backgroundColor", param.args.getOrNull(0))
        param.args[0] = Color.TRANSPARENT
        return true
    }

    private fun clearFloatPopupImageDrawable(param: XC_MethodHook.MethodHookParam) {
        if (floatPopupContentSetterGuard.get() == true) return
        val imageView = param.thisObject as? ImageView ?: return
        if (imageView.scaleType != ImageView.ScaleType.FIT_XY) return
        val state = findActiveFloatStateForView(imageView) ?: return
        state.floatPopupClearedBackgrounds.putIfAbsent(imageView, imageView.drawable)
        logFloatPopupSetterHit(state, imageView, "imageDrawable", param.args.getOrNull(0))
        param.args[0] = null
    }

    private fun findActiveFloatStateForView(view: View): WeTypeWindowState? =
        synchronized(weTypeWindowStates) {
            weTypeWindowStates.values.firstOrNull { state ->
                state.floatPopupWindow != null && state.floatPopupClearedBackgrounds.containsKey(view)
            }
        }

    private fun clearPanelSurfaceDrawableBackground(param: XC_MethodHook.MethodHookParam) {
        if (panelSurfaceBackgroundGuard.get() == true) return
        if (!panelHideEnabled || !panelHideActive) return
        val view = param.thisObject as? View ?: return
        if (isInsideProtectedPanelTree(view)) return
        if (!isPanelSurfaceBackgroundView(view, view.javaClass.name)) return
        if (!panelSurfaceBackgrounds.containsKey(view)) {
            panelSurfaceBackgrounds[view] = param.args.getOrNull(0) as? Drawable
        }
        param.args[0] = Color.TRANSPARENT.toDrawable()
    }

    private fun clearPanelSurfaceColorBackground(param: XC_MethodHook.MethodHookParam) {
        if (panelSurfaceBackgroundGuard.get() == true) return
        if (!panelHideEnabled || !panelHideActive) return
        val view = param.thisObject as? View ?: return
        if (isInsideProtectedPanelTree(view)) return
        if (!isPanelSurfaceBackgroundView(view, view.javaClass.name)) return
        if (!panelSurfaceBackgrounds.containsKey(view)) {
            panelSurfaceBackgrounds[view] = view.background
        }
        param.args[0] = Color.TRANSPARENT
    }

    private fun hookViewGroupAddView() {
        runCatching {
            ViewGroup::class.java.getMethod(
                "addView",
                View::class.java,
                Int::class.javaPrimitiveType!!,
                ViewGroup.LayoutParams::class.java
            )
                .hookAfter { param ->
                    val view = param.args.getOrNull(0) as? View ?: return@hookAfter
                    handlePanelViewAdded(view)
                }
        }.onFailure {
            Log.i("Failed: Hook WeType panel addView")
            Log.i(it)
        }
    }

    private fun handlePanelViewAdded(view: View) {
        panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
        if (!panelHideEnabled) {
            if (panelHideActive) restorePanelBackgroundViews(view.rootView ?: panelRootView)
            return
        }
        val className = view.javaClass.name
        if (shouldLogPanelView(className)) {
            diagPanel("add ${panelViewState(view)} active=$activePanelClassName hide=$panelHideActive")
        }
        if (shouldProtectSettingPanelContent(view, className)) {
            scheduleSettingPanelContentRestore(view)
        }
        if (shouldRestoreForSettingPanel(view, className)) {
            diagPanel("restoreForSetting add ${panelViewState(view)} active=$activePanelClassName")
            restoreForSettingPanel(view)
            return
        }
        val isOverlay = isPanelOverlayView(view, className)
        val isKeyboardContainer = isWeTypeKeyboardContainer(view, className)
        if (isOverlay && view.visibility == View.VISIBLE) {
            diagPanel("activateByAdd ${panelViewState(view)} active=$activePanelClassName")
            activatePanelHideForOverlay(view, className)
            return
        }

        if (panelHideActive && isPanelSurfaceBackgroundView(view, className)) {
            diagPanel("clearSurfaceByAdd ${panelViewState(view)} active=$activePanelClassName")
            clearPanelSurfaceBackgrounds(view)
        }

        if (!isKeyboardContainer) return
        if (panelHideActive && !isOverlay) {
            val root = view.rootView ?: panelRootView ?: view
            val activeOverlay = activePanelViewReference?.get()
            if (activeOverlay != null && isVisiblePanelOverlay(activeOverlay)) {
                // 3.5.2 can recreate the underlying Chinese/English keyboard while a clipboard,
                // emoji or translation surface is still open. Restoring here exposes that new
                // keyboard through the panel and also starts another expensive blur pass.
                diagPanel("keyboard added keep overlay ${panelViewState(view)} active=${panelViewState(activeOverlay)}")
                view.alpha = 0f
            } else {
                diagPanel("keyboard added validate ${panelViewState(view)} active=$activePanelClassName")
                restorePanelBackgroundViewsIfNoPanelOverlay(root, "keyboard added")
            }
        } else if (!panelHideActive) {
            restorePanelBackgroundViews(view.rootView ?: panelRootView)
        }
    }

    private fun handlePanelVisibilityChanged(view: View) {
        panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
        if (!panelHideEnabled) {
            if (panelHideActive) restorePanelBackgroundViews(view.rootView ?: panelRootView)
            return
        }
        val className = view.javaClass.name
        if (shouldLogPanelView(className)) {
            diagPanel("visible ${panelViewState(view)} active=$activePanelClassName hide=$panelHideActive")
        }
        if (shouldProtectSettingPanelContent(view, className)) {
            scheduleSettingPanelContentRestore(view)
        }
        if (shouldRestoreForSettingPanel(view, className)) {
            diagPanel("restoreForSetting visible ${panelViewState(view)} active=$activePanelClassName")
            restoreForSettingPanel(view)
            return
        }
        val isOverlay = isPanelOverlayView(view, className)
        val isBackground = isPanelBackgroundView(view, className)
        if (isOverlay && view.visibility == View.VISIBLE) {
            diagPanel("activateByVisible ${panelViewState(view)} active=$activePanelClassName")
            activatePanelHideForOverlay(view, className)
            return
        }

        if (panelHideActive &&
            isBackground &&
            view.visibility == View.VISIBLE
        ) {
            diagPanel("restoreIfNoOverlay background ${panelViewState(view)} active=$activePanelClassName")
            restorePanelBackgroundViewsIfNoPanelOverlay(
                view.rootView ?: panelRootView ?: view,
                "background visible"
            )
        }
    }

    private fun handlePanelVisibilityHidden(view: View) {
        val className = view.javaClass.name
        if (!panelHideActive || !isPanelOverlayView(view, className)) return
        val activePanel = activePanelViewReference?.get()
        if (activePanel != null && activePanel !== view && isVisiblePanelOverlay(activePanel)) {
            diagPanel("hiddenIgnore inactive=${panelViewState(view)} active=${panelViewState(activePanel)}")
            return
        }
        val root = view.rootView ?: panelRootView ?: view
        if (restoreCustomToolbarIfVisible(root, "hidden")) return
        scheduleCustomToolbarRestoreIfVisible(root)
        scheduleRestoreIfNoPanelOverlay(root)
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

    private fun restoreCustomToolbarIfVisible(root: View?, reason: String): Boolean {
        val toolbar = findVisibleCustomToolbarSettingPanel(root) ?: return false
        if (toolbar === activePanelViewReference?.get() && isVisiblePanelOverlay(toolbar)) return true
        diagPanel("$reason switchToToolbar ${panelViewState(toolbar)} active=$activePanelClassName")
        restoreSettingPanelTree(toolbar)
        activatePanelHideForOverlay(toolbar, toolbar.javaClass.name)
        return true
    }

    private fun activatePanelHideForOverlay(view: View, className: String) {
        val preferredOverlay = if (isSettingPanelClass(className)) {
            // 设置页之间切换时，以当前触发的面板为准；旧面板可能还处于 VISIBLE，
            // 继续按优先级选择会把工具栏页/键盘选择页互相盖住。
            view
        } else {
            choosePreferredPanelOverlay(
                findVisiblePanelOverlay(view.rootView),
                view
            ) ?: view
        }
        diagPanel("activate requested=${shortPanelClassName(className)} preferred=${panelViewState(preferredOverlay)}")
        if (shouldSkipDuplicatePanelRefresh(preferredOverlay)) {
            diagPanel("activateSkipDuplicate preferred=${panelViewState(preferredOverlay)} active=$activePanelClassName")
            rememberActivePanelOverlay(preferredOverlay)
            refreshPanelWindowSurface(preferredOverlay)
            stabilizeSettingPanelOverlay(preferredOverlay)
            return
        }
        rememberActivePanelOverlay(preferredOverlay)
        refreshPanelWindowSurface(preferredOverlay)
        stabilizeSettingPanelOverlay(preferredOverlay)
        hidePanelBackgroundViewsNowAndLater(preferredOverlay)
    }

    private fun rememberActivePanelOverlay(view: View) {
        val currentActivePanel = activePanelViewReference?.get()
        if (currentActivePanel !== view || activePanelClassName != view.javaClass.name) {
            activePanelActivatedUptimeMs = SystemClock.uptimeMillis()
        }
        panelHideActive = true
        panelRootView = view.rootView
        activePanelClassName = view.javaClass.name
        activePanelViewReference = WeakReference(view)
        currentInputMethodService?.let { inputMethodService ->
            view.post { scheduleWindowBlur(inputMethodService) }
            view.postDelayed({ scheduleWindowBlur(inputMethodService) }, 96L)
        }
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
            applyWindowCorner(inputMethodService)
            scheduleWindowBlur(inputMethodService)
            source.post {
                applyWindowCorner(inputMethodService)
                scheduleWindowBlur(inputMethodService)
            }
        }
    }

    private fun hidePanelBackgroundViewsNowAndLater(source: View) {
        diagPanel("hideSchedule source=${panelViewState(source)}")
        hidePanelBackgroundViews(source)
        source.post { hidePanelBackgroundViews(source) }
        source.postDelayed({ hidePanelBackgroundViews(source) }, 32L)
        source.postDelayed({ hidePanelBackgroundViews(source) }, 96L)
        source.postDelayed({ hidePanelBackgroundViews(source) }, 180L)
    }

    private fun hidePanelBackgroundViews(source: View) {
        if (!panelHideEnabled) return
        val root = source.rootView ?: panelRootView ?: return
        panelRootView = root
        if (!isSettingPanelClass(activePanelClassName)) {
            clearPanelSurfaceBackgrounds(source)
        }
        val targets = collectPanelBackgroundViews(root)
        if (targets.isNotEmpty()) {
            diagPanel("hideNow source=${panelViewState(source)} targets=${targets.joinToString(limit = 6) { shortPanelClassName(it.javaClass.name) }}")
        }
        targets.forEach { view ->
            view.alpha = 0f
        }
        val activePanel = activePanelViewReference?.get()
        if (activePanel != null) {
            if (isSettingPanelClass(activePanel.javaClass.name)) {
                restoreSettingPanelTree(activePanel)
            }
            hideNonActiveSettingPanelTrees(root, activePanel)
        }
    }

    private fun restorePanelBackgroundViews(rootCandidate: View?) {
        val root = rootCandidate ?: panelRootView ?: return
        val targets = collectPanelBackgroundViews(root)
        if (targets.isNotEmpty()) {
            diagPanel("restore backgrounds=${targets.joinToString(limit = 6) { shortPanelClassName(it.javaClass.name) }} active=$activePanelClassName")
        }
        targets.forEach { view ->
            view.alpha = 1f
        }
        restorePanelSurfaceBackgrounds()
        panelRootView = null
        activePanelClassName = null
        activePanelViewReference = null
        activePanelActivatedUptimeMs = 0L
        lastPanelRefreshViewReference = null
        lastPanelRefreshUptimeMs = 0L
        lastPanelRefreshWasReady = false
        panelHideActive = false
        restoreSettingPanelTree(root)
        currentInputMethodService?.let { scheduleWindowBlur(it) }
    }

    private fun hideNonActiveSettingPanelTrees(root: View?, activePanel: View) {
        val view = root ?: return
        if (view !== activePanel &&
            isSettingPanelClass(view.javaClass.name) &&
            !isViewInside(view, activePanel) &&
            !isViewInside(activePanel, view)
        ) {
            if (view.alpha != 0f) {
                view.alpha = 0f
                view.invalidate()
            }
            return
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            hideNonActiveSettingPanelTrees(group.getChildAt(index), activePanel)
        }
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
    }

    private fun scheduleSettingPanelContentRestore(view: View) {
        restoreSettingPanelTree(view)
        view.post { restoreSettingPanelTree(view) }
        view.postDelayed({ restoreSettingPanelTree(view) }, 32L)
        view.postDelayed({ restoreSettingPanelTree(view) }, 96L)
        view.postDelayed({ restoreSettingPanelTree(view) }, 180L)
        view.postDelayed({ restoreSettingPanelTree(view) }, 320L)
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

    private fun restoreSettingPanelTree(view: View, insideSettingPanel: Boolean = false) {
        if (isInInactiveSettingPanelTree(view)) return
        val className = view.javaClass.name
        val isProtectedPanel = insideSettingPanel || isProtectedPanelContentClass(className)
        if (isProtectedPanel) {
            if (view.alpha != 1f) {
                view.alpha = 1f
                view.invalidate()
            }
        }
        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            restoreSettingPanelTree(group.getChildAt(index), isProtectedPanel)
        }
    }

    private fun clearPanelSurfaceBackgrounds(view: View) {
        if (isInsideProtectedPanelTree(view)) return
        val className = view.javaClass.name
        if (isPanelSurfaceBackgroundView(view, className) && view.background != null) {
            if (!panelSurfaceBackgrounds.containsKey(view)) {
                panelSurfaceBackgrounds[view] = view.background
            }
            panelSurfaceBackgroundGuard.set(true)
            try {
                view.background = Color.TRANSPARENT.toDrawable()
                view.invalidate()
            } finally {
                panelSurfaceBackgroundGuard.set(false)
            }
        }

        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            clearPanelSurfaceBackgrounds(group.getChildAt(index))
        }
    }

    private fun restorePanelSurfaceBackgrounds() {
        val entries = panelSurfaceBackgrounds.entries.toList()
        panelSurfaceBackgrounds.clear()
        entries.forEach { (view, background) ->
            panelSurfaceBackgroundGuard.set(true)
            try {
                view.background = background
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
        if (isPanelBackgroundView(view, className) &&
            shouldHidePanelBackgroundView(view, className)
        ) {
            result.add(view)
        }

        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            collectPanelBackgroundViews(group.getChildAt(index), result)
        }
    }

    private fun shouldHidePanelBackgroundView(view: View, className: String): Boolean {
        if (isSettingPanelClass(activePanelClassName)) {
            val activePanel = activePanelViewReference?.get()
            if (activePanel != null && isViewInside(view, activePanel)) return false
            return className !in WETYPE_CANDIDATE_VIEW_CLASSES
        }
        return true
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
        if (view.visibility != View.VISIBLE) return
        if (!isInsideProtectedPanelTree(view)) return
        if (isInInactiveSettingPanelTree(view)) return
        if (view.alpha == 1f) return
        view.alpha = 1f
        view.invalidate()
    }

    private fun isInInactiveSettingPanelTree(view: View): Boolean {
        val activePanel = activePanelViewReference?.get() ?: return false
        if (!isInsideProtectedPanelTree(view)) return false
        return !isViewInside(view, activePanel) && !isViewInside(activePanel, view)
    }

    private fun isWeTypeKeyboardContainer(view: View, className: String): Boolean {
        return className.startsWith("com.tencent.wetype.plugin.hld") &&
            view is ViewGroup &&
            className.contains("Keyboard") &&
            !isPanelOverlayView(view, className)
    }

    private fun isPanelOverlayView(view: View, className: String): Boolean {
        // WeType 3.5.2 manages keyboard-setting pages and their delayed animations itself.
        // Treating them as transparent overlays races the host and hides the toolbar/header.
        if (isSettingPanelClass(className)) return false
        return className in WETYPE_PANEL_OVERLAY_CLASSES &&
            !isSettingPanelClass(className)
    }

    private fun isPanelBackgroundView(view: View, className: String): Boolean {
        return className in WETYPE_PANEL_BACKGROUND_CLASSES
    }

    private fun isPanelSurfaceBackgroundView(view: View, className: String): Boolean {
        return className in WETYPE_PANEL_OVERLAY_CLASSES ||
            className in WETYPE_PANEL_SURFACE_BACKGROUND_CLASSES ||
            (isEmojiPanelActive() &&
                (className.startsWith("com.tencent.wetype.plugin.hld.emoji.") ||
                    className.startsWith("com.tencent.wetype.plugin.hld.sticker.") ||
                    className.contains(".emoji.")))
    }

    private fun isEmojiPanelActive(): Boolean {
        val className = activePanelClassName ?: return false
        return isEmojiPanelClass(className)
    }

    private fun resolveActiveWallpaperTarget(): String {
        val className = activePanelClassName ?: return "main"
        return when {
            isEmojiPanelClass(className) -> "emoji"
            className.contains("Clipboard", ignoreCase = true) -> "clipboard"
            className == "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard" -> "clipboard"
            else -> "main"
        }
    }

    private fun isSettingPanelClass(className: String?): Boolean {
        className ?: return false
        return className in WETYPE_SETTING_PANEL_CLASSES ||
            className.contains(".settingkeyboard.")
    }

    private fun isProtectedPanelContentClass(className: String?): Boolean =
        isSettingPanelClass(className) ||
            className?.startsWith("com.tencent.wetype.plugin.hld.translatingwhilewriting.") == true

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
        if (className?.contains(".settingkeyboard.") == true && containsKeyboardTypePanel(view.rootView ?: panelRootView)) {
            diagPanel("restoreForSetting skip keyboardTypePreparing ${panelViewState(view)} active=$activePanelClassName")
            return false
        }
        if (activePanelClassName == WETYPE_SETTING_KEYBOARD_TYPE_VIEW) {
            if (className?.contains(".settingkeyboard.") == true) return false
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
            if (shouldDelayPanelBackgroundRestore(root, reason)) return
            diagPanel("$reason restore noOverlay active=$activePanelClassName")
            restorePanelBackgroundViews(root)
        } else {
            diagPanel("$reason keep overlay=${panelViewState(activeOverlay)} active=$activePanelClassName")
            activatePanelHideForOverlay(activeOverlay, activeOverlay.javaClass.name)
        }
    }

    private fun shouldDelayPanelBackgroundRestore(root: View, reason: String): Boolean {
        val activePanel = activePanelViewReference?.get() ?: return false
        if (activePanel.rootView != root && activePanel.rootView != panelRootView) return false
        val elapsed = SystemClock.uptimeMillis() - activePanelActivatedUptimeMs
        if (elapsed !in 0 until WETYPE_PANEL_RESTORE_GRACE_MS) return false
        val delayMs = (WETYPE_PANEL_RESTORE_GRACE_MS - elapsed).coerceAtLeast(48L)
        diagPanel("$reason delayRestore elapsed=$elapsed delay=$delayMs active=$activePanelClassName remembered=${panelViewState(activePanel)}")
        root.postDelayed({
            restorePanelBackgroundViewsIfNoPanelOverlay(root, "$reason grace")
        }, delayMs)
        return true
    }

    private fun containsVisiblePanelOverlay(view: View?): Boolean {
        return findVisiblePanelOverlay(view) != null
    }

    private fun findVisiblePanelOverlay(view: View?): View? {
        val remembered = activePanelViewReference?.get()
            ?.takeIf { active ->
                isVisiblePanelOverlay(active) &&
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

    private fun isVisiblePanelOverlay(view: View): Boolean {
        return isPanelOverlayView(view, view.javaClass.name) &&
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

    private fun resolveRootView(inputMethodService: Any): View? {
        return runCatching {
            val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return@runCatching null
            val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return@runCatching null
            window.decorView.rootView ?: window.decorView
        }.getOrNull()
    }

    private fun shouldLogPanelView(className: String): Boolean {
        return isSettingPanelClass(className) ||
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
        android.util.Log.d(WETYPE_PANEL_DIAG_TAG, "panel $message")
    }
}
