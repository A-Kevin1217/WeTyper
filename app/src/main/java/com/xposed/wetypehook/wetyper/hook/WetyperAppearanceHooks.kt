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
import android.os.Bundle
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
import android.widget.LinearLayout
import androidx.core.graphics.drawable.toDrawable
import com.kevcore.wetyper.ModernActionSettings
import com.kevcore.wetyper.ModernExpandedCandidateHooks
import com.kevcore.wetyper.NpResourceLifecyclePolicy
import com.kevcore.wetyper.PanelLayerIsolationPolicy
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.findMethodInHierarchy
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private const val WETYPE_BLUR_APPLY_MAX_RETRY = 5
private const val WETYPE_HLD_SERVICE_CLASS = "com.tencent.wetype.plugin.hld.WxHldService"
private const val WETYPE_BACKGROUND_SETTLE_RETRY = 3
private const val WETYPE_BACKGROUND_RETRY_DELAY_MS = 32L
private const val WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX = 2
private const val WETYPE_HARDWARE_VIEW_CLASS_PREFIX = "com.tencent.wetype.plugin.hld.hardware."
private const val WETYPE_FLOAT_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.float."
private const val WETYPE_FLOATVIEW_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.floatview."
private const val WETYPE_TRANSLATION_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.translatingwhilewriting."
private const val WETYPE_IME_CANDIDATE_VIEW_CLASS =
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
private const val WETYPE_PANEL_DIAG_TAG = "WeTyperDiag"
private const val WETYPE_NUMERIC_OWNER_DIAG_LIMIT = 4
private const val WETYPE_WINDOW_BLUR_REFRESH_DEDUP_MS = 120L
private const val WETYPE_WINDOW_BLUR_COALESCE_DELAY_MS = 48L
private const val WETYPE_WINDOW_STAGE_DEDUP_MS = 24L
private const val WETYPE_WALLPAPER_RETRY_DELAY_MS = 2_000L
private const val WETYPE_OVERLAY_MANAGED_VISIBILITY_TAG_KEY = 0x57545901
private const val WETYPE_KEYBOARD_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.keyboard."
private const val WETYPE_TOOLBAR_PACKAGE_PREFIX = "com.tencent.wetype.plugin.hld.toolbar."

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
private const val WETYPE_SETTINGS_KEYBOARD_CLASS =
    "com.tencent.wetype.plugin.hld.keyboard.S10SettingsKeyboard"

private val WETYPE_TRANSPARENT_PANEL_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard",
    WETYPE_CLIPBOARD_PANEL_CLASS,
    "com.tencent.wetype.plugin.hld.keyboard.S34ClipboardBombKeyboard",
    "com.tencent.wetype.plugin.hld.keyboard.S35RequestAIKeyboard"
)

private val WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"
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

private const val WETYPE_SETTING_CUSTOM_TOOLBAR_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView"

private const val WETYPE_SETTING_KEYBOARD_TYPE_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"

private const val WETYPE_SETTING_RECYCLER_VIEW =
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingRecyclerView"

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

internal object WeTypeAppearanceHooks {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val wallpaperBitmapCache = mutableMapOf<String, Bitmap>()
    private val wallpaperDrawableStateCache = mutableMapOf<String, Drawable.ConstantState>()
    private val wallpaperLoadsInFlight = ConcurrentHashMap.newKeySet<String>()
    private val wallpaperLoadRetryAfterByIdentity = ConcurrentHashMap<String, Long>()
    private val wallpaperGenerationCounter = AtomicLong(0L)
    private val wallpaperGenerationByTarget = ConcurrentHashMap<String, Long>()
    private val wallpaperDecodeExecutor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "WeTyper-Wallpaper").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
        }
    }
    private val wallpaperProviderRetryAfterByIdentity = ConcurrentHashMap<String, Long>()
    @Volatile
    private var runtimeHostPackageName: String? = null

    fun configureRuntimeHostPackage(packageName: String) {
        val normalized = packageName.trim().takeIf(String::isNotEmpty) ?: return
        runtimeHostPackageName = normalized
    }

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
        var floatPopupObservedView: View? = null,
        var floatPopupGlobalLayoutListener: ViewTreeObserver.OnGlobalLayoutListener? = null,
        var floatPopupPreDrawListener: ViewTreeObserver.OnPreDrawListener? = null,
        var floatPopupAttachListener: View.OnAttachStateChangeListener? = null,
        var floatPopupReconcilePending: Boolean = false,
        var floatPopupBackgroundApplyToken: Int = 0,
        var floatPopupClearedBackgrounds: MutableMap<View, Drawable?> = IdentityHashMap(),
        var floatPopupClearedImages: MutableMap<ImageView, Drawable?> = IdentityHashMap(),
        var floatPopupOpaqueSnapshotLogged: Boolean = false,
        var windowBackgroundLastScheduleUptimeMs: Long = 0L,
        var windowBackgroundPending: Boolean = false,
        var windowBackgroundLastApplyUptimeMs: Long = 0L,
        var windowBackgroundSignature: WindowBackgroundSignature? = null,
        var ownedBackgroundDrawable: Drawable? = null,
        var ownedBlurDrawable: Drawable? = null,
        var floatPopupOwnedBackgroundDrawable: Drawable? = null,
        var floatPopupOwnedBlurDrawable: Drawable? = null,
        var floatPopupBackgroundSignature: WindowBackgroundSignature? = null,
        var lastWindowStage: String? = null,
        var lastWindowStageUptimeMs: Long = 0L
    )

    private data class BackgroundDrawableResult(
        val drawable: Drawable,
        val hasBlur: Boolean,
        val blurDrawable: Drawable?
    )

    private data class WindowBackgroundSignature(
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

    private data class PanelLayoutRegistration(
        val observer: WeakReference<ViewTreeObserver>,
        val listener: ViewTreeObserver.OnGlobalLayoutListener
    )
    private val panelInstanceLock = Any()
    private val panelRootsByContainer = WeakHashMap<ViewGroup, MutableMap<View, Boolean>>()
    private val panelContainerByRoot = WeakHashMap<View, WeakReference<ViewGroup>>()
    private val panelUnderlayOriginalVisibilities =
        WeakHashMap<ViewGroup, MutableMap<View, Int>>()
    private val panelUnderlaysByContainer = WeakHashMap<ViewGroup, List<WeakReference<View>>>()
    private val panelUnderlayStructureTokens = WeakHashMap<ViewGroup, Int>()
    private val internalSettingUnderlayOriginalVisibilities =
        WeakHashMap<ViewGroup, MutableMap<View, Int>>()
    private val internalSettingUnderlaysByContainer = WeakHashMap<ViewGroup, List<WeakReference<View>>>()
    private val internalSettingUnderlayStructureTokens = WeakHashMap<ViewGroup, Int>()
    private val internalSettingContainers = WeakHashMap<ViewGroup, Boolean>()
    private val internalSettingContainerByOverlay = WeakHashMap<View, WeakReference<ViewGroup>>()
    private val panelAttachListeners = WeakHashMap<View, View.OnAttachStateChangeListener>()
    private val internalSettingAttachListeners = WeakHashMap<View, View.OnAttachStateChangeListener>()
    private val panelLayoutRegistrations = WeakHashMap<ViewGroup, PanelLayoutRegistration>()
    private val internalSettingLayoutRegistrations = WeakHashMap<ViewGroup, PanelLayoutRegistration>()
    private val panelSyncPosted = WeakHashMap<ViewGroup, Boolean>()
    private val internalSettingSyncPosted = WeakHashMap<ViewGroup, Boolean>()
    private var panelKeyboardBaseClasses: Set<Class<*>> = emptySet()
    private var panelCandidateViewClass: Class<*>? = null
    @Volatile
    private var panelWindowVisible = false

    @Volatile
    private var currentPanelWallpaperTarget: String? = null
    @Volatile
    private var currentInputMethodService: Any? = null

    private var numericOwnerDiagCount = 0
    private val floatPopupContentSetterGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private val floatPopupWindowBackgroundGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }

    private fun shouldRunWindowBackgroundRuntime(): Boolean {
        if (!ModernActionSettings.isAppearanceEnabled()) return false
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return false
        return ModernActionSettings.isWindowAppearanceEnabled() ||
            ModernActionSettings.isBackgroundAppearanceEnabled()
    }

    private fun shouldRunPanelUnderlayRuntime(): Boolean =
        panelWindowVisible &&
            panelHideEnabled &&
            shouldRunWindowBackgroundRuntime()

    private fun hookPanelInstanceLifecycle() {
        val hookedMethods = mutableSetOf<java.lang.reflect.Method>()
        val externalPanels = WETYPE_TRANSPARENT_PANEL_CLASSES.mapNotNull { className ->
            runCatching {
                val panelClass = loadClassOrNull(className) ?: return@runCatching null
                val showMethod = panelClass.declaredMethods.firstOrNull { method ->
                    method.returnType == Void.TYPE &&
                        method.parameterTypes.size == 2 &&
                        method.parameterTypes[1] == Bundle::class.java
                } ?: return@runCatching null
                panelClass to showMethod.apply { isAccessible = true }
            }.onFailure { error ->
                Log.i("Failed: Resolve panel instance lifecycle for $className")
                Log.i(error)
            }.getOrNull()
        }

        panelKeyboardBaseClasses = externalPanels.mapNotNull { (panelClass, _) ->
            runCatching { findPanelKeyboardBaseClass(panelClass) }.getOrNull()
        }.toSet()
        panelCandidateViewClass = loadClassOrNull(WETYPE_IME_CANDIDATE_VIEW_CLASS)

        externalPanels.forEach { (panelClass, showMethod) ->
            if (!hookedMethods.add(showMethod)) return@forEach
            showMethod.hookAfter { param -> reconcilePanelInstance(param.thisObject as? View) }
            Log.i("Success: Hook panel instance lifecycle for ${panelClass.name}")
        }
        hookInternalSettingPanelInstances(hookedMethods)
    }

    private fun reconcilePanelInstances(inputMethodService: Any) {
        if (!shouldRunPanelUnderlayRuntime()) return
        if (!isCompatibleWeTypeImeService(inputMethodService)) {
            forgetIncompatibleImeService(inputMethodService, "panelReconcile")
            return
        }
        val root = resolveRootView(inputMethodService) ?: return
        fun visit(view: View) {
            when (view.javaClass.name) {
                in WETYPE_TRANSPARENT_PANEL_CLASSES -> reconcilePanelInstance(view)
                in WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES -> reconcileInternalSettingPanelInstance(view)
            }
            if (view is ViewGroup) {
                repeat(view.childCount) { index -> visit(view.getChildAt(index)) }
            }
        }
        visit(root)
        synchronized(panelInstanceLock) {
            panelRootsByContainer.keys.toList()
        }.forEach(::schedulePanelUnderlaySync)
        synchronized(panelInstanceLock) {
            internalSettingContainers.keys.toList()
        }.forEach(::scheduleInternalSettingUnderlaySync)
    }

    private fun reconcilePanelInstance(view: View?) {
        if (!shouldRunPanelUnderlayRuntime()) return
        val panelRoot = view?.takeIf { it.javaClass.name in WETYPE_TRANSPARENT_PANEL_CLASSES } ?: return
        clearActivePanelBackgroundSurfaces(panelRoot)
        ensurePanelAttachListener(panelRoot)
        fun registerWhenAttached(retriesRemaining: Int) {
            val container = findPanelContainer(panelRoot)
            if (container != null) {
                registerPanelRoot(container, panelRoot)
                schedulePanelUnderlaySync(container)
            } else if (retriesRemaining > 0) {
                HookEnvironment.postTracked(panelRoot, 32L) {
                    registerWhenAttached(retriesRemaining - 1)
                }
            }
        }
        registerWhenAttached(retriesRemaining = 5)
    }

    private fun registerPanelRoot(container: ViewGroup, panelRoot: View) {
        if (!shouldRunPanelUnderlayRuntime()) return
        synchronized(panelInstanceLock) {
            panelRootsByContainer.getOrPut(container) { WeakHashMap() }[panelRoot] = true
            panelContainerByRoot[panelRoot] = WeakReference(container)
        }
        currentPanelWallpaperTarget = panelWallpaperTarget(panelRoot.javaClass.name)
        ensurePanelLayoutRegistration(container)
    }

    private fun ensurePanelAttachListener(panelRoot: View) {
        val listener = synchronized(panelInstanceLock) {
            if (panelAttachListeners.containsKey(panelRoot)) {
                null
            } else {
                object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: View) {
                        reconcilePanelInstance(view)
                    }

                    override fun onViewDetachedFromWindow(view: View) {
                        val container = synchronized(panelInstanceLock) {
                            panelContainerByRoot[view]?.get()
                        }
                        container?.let(::schedulePanelUnderlaySync)
                    }
                }.also { panelAttachListeners[panelRoot] = it }
            }
        } ?: return
        panelRoot.addOnAttachStateChangeListener(listener)
    }

    private fun findPanelContainer(view: View): ViewGroup? {
        val overlayHost = view.parent as? ViewGroup ?: return null
        return overlayHost.parent as? ViewGroup
    }

    private fun findPanelKeyboardBaseClass(panelClass: Class<*>): Class<*> {
        var candidate = panelClass
        while (true) {
            val superclass = candidate.superclass ?: break
            val hasKeyboardType = superclass.methods.any { method ->
                method.name == "getKeyboardType" && method.parameterCount == 0
            }
            if (!View::class.java.isAssignableFrom(superclass) || !hasKeyboardType) break
            candidate = superclass
        }
        check(
            View::class.java.isAssignableFrom(candidate) &&
                candidate != View::class.java &&
                candidate != ViewGroup::class.java &&
                candidate.methods.any { it.name == "getKeyboardType" && it.parameterCount == 0 }
        ) { "Invalid WeType keyboard base: ${candidate.name}" }
        return candidate
    }

    private fun ensurePanelLayoutRegistration(container: ViewGroup) {
        if (!shouldRunPanelUnderlayRuntime()) return
        val observer = container.viewTreeObserver
        if (!observer.isAlive) return
        var previous: PanelLayoutRegistration? = null
        val registration = synchronized(panelInstanceLock) {
            panelLayoutRegistrations[container]?.let { current ->
                if (current.observer.get() === observer) return@synchronized null
                previous = current
            }
            val reference = WeakReference(container)
            val listener = ViewTreeObserver.OnGlobalLayoutListener {
                reference.get()?.let(::syncPanelUnderlay)
            }
            PanelLayoutRegistration(WeakReference(observer), listener).also {
                panelLayoutRegistrations[container] = it
            }
        } ?: return
        previous?.let { old ->
            old.observer.get()?.takeIf { it.isAlive }
                ?.removeOnGlobalLayoutListener(old.listener)
        }
        observer.addOnGlobalLayoutListener(registration.listener)
    }

    private fun removePanelLayoutRegistration(container: ViewGroup) {
        val registration = synchronized(panelInstanceLock) {
            panelLayoutRegistrations.remove(container)
        } ?: return
        registration.observer.get()?.takeIf { it.isAlive }
            ?.removeOnGlobalLayoutListener(registration.listener)
    }

    private fun schedulePanelUnderlaySync(container: ViewGroup) {
        if (!shouldRunPanelUnderlayRuntime()) {
            restorePanelUnderlay(container)
            removePanelLayoutRegistration(container)
            return
        }
        ensurePanelLayoutRegistration(container)
        val shouldPost = synchronized(panelInstanceLock) {
            if (panelSyncPosted[container] == true) {
                false
            } else {
                panelSyncPosted[container] = true
                true
            }
        }
        if (!shouldPost) return
        val posted = HookEnvironment.postTracked(container) {
            synchronized(panelInstanceLock) { panelSyncPosted.remove(container) }
            syncPanelUnderlay(container)
            if (shouldRunPanelUnderlayRuntime()) {
                HookEnvironment.postTracked(container, 48L) { syncPanelUnderlay(container) }
                HookEnvironment.postTracked(container, 144L) { syncPanelUnderlay(container) }
            }
        }
        if (!posted) {
            synchronized(panelInstanceLock) { panelSyncPosted.remove(container) }
            syncPanelUnderlay(container)
        }
    }

    private fun syncPanelUnderlay(container: ViewGroup) {
        if (!shouldRunPanelUnderlayRuntime()) {
            restorePanelUnderlay(container)
            removePanelLayoutRegistration(container)
            return
        }
        val visibleRoots = synchronized(panelInstanceLock) {
            panelRootsByContainer[container]
                ?.keys
                ?.filter { root ->
                    root.isAttachedToWindow && root.isShown && isDescendantOf(root, container)
                }
                ?.toSet()
                .orEmpty()
        }
        if (visibleRoots.isEmpty()) {
            restorePanelUnderlay(container)
            removePanelLayoutRegistration(container)
            return
        }
        visibleRoots.forEach(::clearActivePanelBackgroundSurfaces)
        hidePanelUnderlays(container, visibleRoots)
    }

    private fun clearActivePanelBackgroundSurfaces(panelRoot: View) {
        val kind = PanelLayerIsolationPolicy.classify(panelRoot.javaClass.name)
        if (!PanelLayerIsolationPolicy.mayMutateUnderlay(kind)) return

        fun visit(view: View) {
            val decision = PanelLayerIsolationPolicy.panelBackgroundSurfaceDecision(
                kind,
                view.javaClass.name,
                resourceEntryName(view),
                insideActivePanel = true
            )
            if (decision == PanelLayerIsolationPolicy.PanelSurfaceDecision.Clear &&
                !isTransparentBackground(view.background)
            ) {
                if (view is ViewGroup) {
                    view.setBackgroundColor(Color.TRANSPARENT)
                } else {
                    view.background = null
                }
            }
            if (view is ViewGroup) {
                repeat(view.childCount) { index -> visit(view.getChildAt(index)) }
            }
        }
        visit(panelRoot)
    }

    private fun isTransparentBackground(background: Drawable?): Boolean {
        if (background == null) return true
        return (background as? ColorDrawable)?.color == Color.TRANSPARENT
    }

    private fun hidePanelUnderlays(container: ViewGroup, visibleRoots: Set<View>) {
        val underlays = resolvePanelUnderlays(container)
        val rootsToRestore = mutableListOf<Pair<View, Int>>()
        val toHide = mutableListOf<View>()
        synchronized(panelInstanceLock) {
            val originals = panelUnderlayOriginalVisibilities
                .getOrPut(container) { WeakHashMap() }
            visibleRoots.forEach { root ->
                originals.remove(root)?.let { original ->
                    rootsToRestore += root to original
                }
            }
            underlays.forEach { underlay ->
                if (underlay !in visibleRoots &&
                    !isRelatedToVisiblePanelRoot(underlay, visibleRoots) &&
                    underlay.visibility == View.VISIBLE &&
                    underlay.isShown
                ) {
                    if (!originals.containsKey(underlay)) {
                        originals[underlay] = underlay.visibility
                    }
                    toHide += underlay
                }
            }
        }
        rootsToRestore.forEach { (view, original) ->
            if (view.visibility == View.INVISIBLE && isOverlayManagedVisibility(view)) {
                setOverlayManagedVisibility(view, original)
            }
        }
        toHide.forEach { setOverlayManagedVisibility(it, View.INVISIBLE) }
    }

    private fun resolvePanelUnderlays(container: ViewGroup): List<View> {
        val structureToken = panelContainerStructureToken(container)
        synchronized(panelInstanceLock) {
            val cached = panelUnderlaysByContainer[container]
                ?.mapNotNull(WeakReference<View>::get)
                ?.takeIf { underlays ->
                    panelUnderlayStructureTokens[container] == structureToken &&
                        underlays.all { isDescendantOf(it, container) }
                }
            if (cached != null) return cached
        }
        val resolved = mutableListOf<View>()
        fun visit(view: View) {
            if (isTrackedKeyboardRoot(view) || isTrackedCandidateView(view)) {
                resolved += view
                return
            }
            if (view is ViewGroup) {
                repeat(view.childCount) { index -> visit(view.getChildAt(index)) }
            }
        }
        visit(container)
        synchronized(panelInstanceLock) {
            panelUnderlaysByContainer[container] = resolved.map(::WeakReference)
            panelUnderlayStructureTokens[container] = structureToken
        }
        return resolved
    }

    private fun panelContainerStructureToken(container: ViewGroup): Int {
        var token = container.childCount
        repeat(container.childCount) { index ->
            val child = container.getChildAt(index)
            token = 31 * token + System.identityHashCode(child)
            token = 31 * token + child.javaClass.name.hashCode()
            token = 31 * token + ((child as? ViewGroup)?.childCount ?: 0)
        }
        return token
    }

    private fun restorePanelUnderlay(container: ViewGroup) {
        val originals = synchronized(panelInstanceLock) {
            panelUnderlayOriginalVisibilities.remove(container)
                ?.entries
                ?.toList()
                .orEmpty()
        }
        originals.forEach { (view, original) ->
            if (view.visibility == View.INVISIBLE && isOverlayManagedVisibility(view)) {
                setOverlayManagedVisibility(view, original)
            }
        }
    }

    private fun isTrackedKeyboardRoot(view: View): Boolean =
        panelKeyboardBaseClasses.any { it.isInstance(view) }

    private fun isTrackedCandidateView(view: View): Boolean =
        panelCandidateViewClass?.isInstance(view) == true

    private fun isDescendantOf(view: View, ancestor: ViewGroup): Boolean {
        var current: View? = view
        while (current != null) {
            if (current === ancestor) return true
            current = current.parent as? View
        }
        return false
    }

    private fun hookInternalSettingPanelInstances(hookedMethods: MutableSet<java.lang.reflect.Method>) {
        WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES.forEach { className ->
            runCatching {
                val overlayClass = loadClassOrNull(className) ?: return@runCatching
                val renderMethod = overlayClass.findMethodInHierarchy {
                    returnType == Void.TYPE &&
                        parameterTypes.contentEquals(
                            arrayOf(
                                View::class.java,
                                Bundle::class.java,
                                Boolean::class.javaPrimitiveType,
                            ),
                        )
                }.apply { isAccessible = true }
                if (hookedMethods.add(renderMethod)) {
                    renderMethod.hookBefore { param ->
                        registerInternalSettingPanel(param.thisObject as? View)
                    }
                    renderMethod.hookAfter { param ->
                        (param.thisObject as? View)?.let { overlay ->
                            reconcileInternalSettingPanelInstance(overlay)
                            scheduleInternalSettingOverlayReconcile(overlay)
                        }
                    }
                }
                Log.i("Success: Hook internal setting panel for $className")
            }.onFailure { error ->
                Log.i("Failed: Hook internal setting panel for $className")
                Log.i(error)
            }
        }
    }

    private fun registerInternalSettingPanel(view: View?) {
        if (!shouldRunPanelUnderlayRuntime()) return
        val overlay = view?.takeIf {
            it.javaClass.name in WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES &&
                hasAncestorClass(it, WETYPE_SETTINGS_KEYBOARD_CLASS)
        } ?: return
        val container = overlay.parent as? ViewGroup ?: return
        synchronized(panelInstanceLock) {
            internalSettingContainerByOverlay[overlay] = WeakReference(container)
            internalSettingContainers[container] = true
        }
        currentPanelWallpaperTarget = panelWallpaperTarget(overlay.javaClass.name)
        ensureInternalSettingAttachListener(overlay)
        ensureInternalSettingLayoutRegistration(container)
        hideInternalSettingUnderlay(container)
    }

    private fun scheduleInternalSettingOverlayReconcile(overlay: View) {
        if (!shouldRunPanelUnderlayRuntime()) return
        val reconcile = {
            reconcileInternalSettingPanelInstance(overlay)
            Unit
        }
        if (!HookEnvironment.postTracked(overlay, action = reconcile)) reconcile()
    }

    private fun reconcileInternalSettingPanelInstance(view: View?) {
        if (!shouldRunPanelUnderlayRuntime()) return
        val overlay = view?.takeIf {
            it.javaClass.name in WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES
        } ?: return
        registerInternalSettingPanel(overlay)
        val container = (overlay.parent as? ViewGroup) ?: synchronized(panelInstanceLock) {
            internalSettingContainerByOverlay[overlay]?.get()
        } ?: return
        scheduleInternalSettingUnderlaySync(container)
    }

    private fun ensureInternalSettingAttachListener(overlay: View) {
        val listener = synchronized(panelInstanceLock) {
            if (internalSettingAttachListeners.containsKey(overlay)) {
                null
            } else {
                object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(view: View) {
                        reconcileInternalSettingPanelInstance(view)
                    }

                    override fun onViewDetachedFromWindow(view: View) {
                        reconcileInternalSettingPanelInstance(view)
                    }
                }.also { internalSettingAttachListeners[overlay] = it }
            }
        } ?: return
        overlay.addOnAttachStateChangeListener(listener)
    }

    private fun ensureInternalSettingLayoutRegistration(container: ViewGroup) {
        if (!shouldRunPanelUnderlayRuntime()) return
        val observer = container.viewTreeObserver
        if (!observer.isAlive) return
        var previous: PanelLayoutRegistration? = null
        val registration = synchronized(panelInstanceLock) {
            internalSettingLayoutRegistrations[container]?.let { current ->
                if (current.observer.get() === observer) return@synchronized null
                previous = current
            }
            val reference = WeakReference(container)
            val listener = ViewTreeObserver.OnGlobalLayoutListener {
                reference.get()?.let(::syncInternalSettingUnderlay)
            }
            PanelLayoutRegistration(WeakReference(observer), listener).also {
                internalSettingLayoutRegistrations[container] = it
            }
        } ?: return
        previous?.let { old ->
            old.observer.get()?.takeIf { it.isAlive }
                ?.removeOnGlobalLayoutListener(old.listener)
        }
        observer.addOnGlobalLayoutListener(registration.listener)
    }

    private fun removeInternalSettingLayoutRegistration(container: ViewGroup) {
        val registration = synchronized(panelInstanceLock) {
            internalSettingLayoutRegistrations.remove(container)
        } ?: return
        registration.observer.get()?.takeIf { it.isAlive }
            ?.removeOnGlobalLayoutListener(registration.listener)
    }

    private fun scheduleInternalSettingUnderlaySync(container: ViewGroup) {
        if (!shouldRunPanelUnderlayRuntime()) {
            restoreInternalSettingUnderlay(container)
            removeInternalSettingLayoutRegistration(container)
            return
        }
        ensureInternalSettingLayoutRegistration(container)
        val shouldPost = synchronized(panelInstanceLock) {
            if (internalSettingSyncPosted[container] == true) {
                false
            } else {
                internalSettingSyncPosted[container] = true
                true
            }
        }
        if (!shouldPost) return
        val posted = HookEnvironment.postTracked(container) {
            synchronized(panelInstanceLock) { internalSettingSyncPosted.remove(container) }
            syncInternalSettingUnderlay(container)
            if (shouldRunPanelUnderlayRuntime()) {
                HookEnvironment.postTracked(container, 48L) { syncInternalSettingUnderlay(container) }
                HookEnvironment.postTracked(container, 144L) { syncInternalSettingUnderlay(container) }
            }
        }
        if (!posted) {
            synchronized(panelInstanceLock) { internalSettingSyncPosted.remove(container) }
            syncInternalSettingUnderlay(container)
        }
    }

    private fun syncInternalSettingUnderlay(container: ViewGroup) {
        if (!shouldRunPanelUnderlayRuntime()) {
            restoreInternalSettingUnderlay(container)
            removeInternalSettingLayoutRegistration(container)
            return
        }
        val hasVisibleOverlay = buildList {
            repeat(container.childCount) { index -> add(container.getChildAt(index)) }
        }.any { child ->
            child.javaClass.name in WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES &&
                child.isAttachedToWindow && child.isShown
        }
        if (!hasVisibleOverlay) {
            restoreInternalSettingUnderlay(container)
            removeInternalSettingLayoutRegistration(container)
            return
        }
        hideInternalSettingUnderlay(container)
    }

    private fun hideInternalSettingUnderlay(container: ViewGroup) {
        val underlays = resolveInternalSettingUnderlays(container)
        val toHide = synchronized(panelInstanceLock) {
            val originals = internalSettingUnderlayOriginalVisibilities
                .getOrPut(container) { WeakHashMap() }
            underlays.filter { underlay ->
                if (underlay.visibility != View.VISIBLE || !underlay.isShown) return@filter false
                if (!originals.containsKey(underlay)) originals[underlay] = underlay.visibility
                true
            }
        }
        toHide.forEach { setOverlayManagedVisibility(it, View.INVISIBLE) }
    }

    private fun resolveInternalSettingUnderlays(container: ViewGroup): List<View> {
        val structureToken = internalSettingContainerStructureToken(container)
        synchronized(panelInstanceLock) {
            val cached = internalSettingUnderlaysByContainer[container]
                ?.mapNotNull(WeakReference<View>::get)
                ?.takeIf { underlays ->
                    internalSettingUnderlayStructureTokens[container] == structureToken &&
                        underlays.all { isDescendantOf(it, container) }
                }
            if (cached != null) return cached
        }
        val resolved = LinkedHashSet<View>()
        repeat(container.childCount) { index ->
            collectInternalSettingUnderlayRoots(container.getChildAt(index), resolved)
        }
        synchronized(panelInstanceLock) {
            internalSettingUnderlaysByContainer[container] = resolved.map(::WeakReference)
            internalSettingUnderlayStructureTokens[container] = structureToken
        }
        return resolved.toList()
    }

    /**
     * The settings surface has changed wrappers across WeType releases: older builds used a
     * LinearLayout containing S10SettingRecyclerView, while newer variants place the settings
     * keyboard itself below a FrameLayout/constraint wrapper. Only hide a branch which is wholly
     * below the known overlay; a common parent that also owns the overlay must remain visible.
     */
    private fun collectInternalSettingUnderlayRoots(root: View, resolved: MutableSet<View>) {
        if (containsInternalSettingOverlay(root)) {
            (root as? ViewGroup)?.let { group ->
                repeat(group.childCount) { index ->
                    collectInternalSettingUnderlayRoots(group.getChildAt(index), resolved)
                }
            }
            return
        }
        if (isInternalSettingUnderlayRoot(root)) {
            resolved += root
            return
        }
        (root as? ViewGroup)?.let { group ->
            repeat(group.childCount) { index ->
                collectInternalSettingUnderlayRoots(group.getChildAt(index), resolved)
            }
        }
    }

    private fun containsInternalSettingOverlay(root: View): Boolean {
        if (root.javaClass.name in WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES) return true
        if (root !is ViewGroup) return false
        repeat(root.childCount) { index ->
            if (containsInternalSettingOverlay(root.getChildAt(index))) return true
        }
        return false
    }

    private fun isInternalSettingUnderlayRoot(root: View): Boolean {
        if (root.javaClass.name == WETYPE_SETTINGS_KEYBOARD_CLASS) return true
        if (containsDescendantClass(root, WETYPE_SETTINGS_KEYBOARD_CLASS)) return true
        return containsDescendantClass(root, WETYPE_SETTING_RECYCLER_VIEW)
    }

    private fun internalSettingContainerStructureToken(container: ViewGroup): Int {
        fun token(view: View, remainingDepth: Int): Int {
            var value = 17
            value = 31 * value + System.identityHashCode(view)
            value = 31 * value + view.javaClass.name.hashCode()
            value = 31 * value + view.visibility
            val group = view as? ViewGroup ?: return value
            value = 31 * value + group.childCount
            if (remainingDepth <= 0) return value
            repeat(group.childCount) { index ->
                value = 31 * value + token(group.getChildAt(index), remainingDepth - 1)
            }
            return value
        }
        // Settings overlays are shallow in practice. Six levels covers wrapper churn while keeping
        // the global-layout reconciliation bounded.
        return token(container, remainingDepth = 6)
    }

    private fun restoreInternalSettingUnderlay(container: ViewGroup) {
        val originals = synchronized(panelInstanceLock) {
            internalSettingUnderlayOriginalVisibilities.remove(container)
                ?.entries
                ?.toList()
                .orEmpty()
        }
        originals.forEach { (view, original) ->
            if (view.visibility == View.INVISIBLE && isOverlayManagedVisibility(view)) {
                setOverlayManagedVisibility(view, original)
            }
        }
    }

    private fun containsDescendantClass(root: View, className: String): Boolean {
        if (root.javaClass.name == className) return true
        if (root !is ViewGroup) return false
        repeat(root.childCount) { index ->
            if (containsDescendantClass(root.getChildAt(index), className)) return true
        }
        return false
    }

    private fun setOverlayManagedVisibility(view: View, visibility: Int) {
        view.visibility = visibility
        view.setTag(
            WETYPE_OVERLAY_MANAGED_VISIBILITY_TAG_KEY,
            if (visibility == View.INVISIBLE) true else null
        )
    }

    private fun isOverlayManagedVisibility(view: View): Boolean =
        view.getTag(WETYPE_OVERLAY_MANAGED_VISIBILITY_TAG_KEY) == true

    private fun isRelatedToVisiblePanelRoot(view: View, visibleRoots: Set<View>): Boolean =
        visibleRoots.any { root -> isViewInside(root, view) || isViewInside(view, root) }

    private fun hasAncestorClass(view: View, className: String): Boolean {
        var current = view.parent as? View
        while (current != null) {
            if (current.javaClass.name == className) return true
            current = current.parent as? View
        }
        return false
    }

    private fun restoreAllPanelInstanceUnderlays(clearTrackedOverlays: Boolean) {
        val panelContainers = synchronized(panelInstanceLock) {
            panelUnderlayOriginalVisibilities.keys.toList()
        }
        panelContainers.forEach(::restorePanelUnderlay)
        val settingContainers = synchronized(panelInstanceLock) {
            internalSettingUnderlayOriginalVisibilities.keys.toList()
        }
        settingContainers.forEach(::restoreInternalSettingUnderlay)

        synchronized(panelInstanceLock) { panelLayoutRegistrations.keys.toList() }
            .forEach(::removePanelLayoutRegistration)
        synchronized(panelInstanceLock) { internalSettingLayoutRegistrations.keys.toList() }
            .forEach(::removeInternalSettingLayoutRegistration)

        if (!clearTrackedOverlays) return
        val panelListeners = synchronized(panelInstanceLock) {
            panelAttachListeners.entries.map { it.key to it.value }.also { panelAttachListeners.clear() }
        }
        panelListeners.forEach { (view, listener) -> view.removeOnAttachStateChangeListener(listener) }
        val settingListeners = synchronized(panelInstanceLock) {
            internalSettingAttachListeners.entries.map { it.key to it.value }
                .also { internalSettingAttachListeners.clear() }
        }
        settingListeners.forEach { (view, listener) -> view.removeOnAttachStateChangeListener(listener) }
        synchronized(panelInstanceLock) {
            panelRootsByContainer.clear()
            panelContainerByRoot.clear()
            panelUnderlaysByContainer.clear()
            panelUnderlayStructureTokens.clear()
            internalSettingContainers.clear()
            internalSettingContainerByOverlay.clear()
            internalSettingUnderlaysByContainer.clear()
            internalSettingUnderlayStructureTokens.clear()
            panelSyncPosted.clear()
            internalSettingSyncPosted.clear()
        }
        currentPanelWallpaperTarget = null
    }



    fun hookWindowBlur() {
        runCatching {
            val inputMethodService = loadClassOrNull("android.inputmethodservice.InputMethodService")
                ?: error("Failed to load InputMethodService")

            runCatching {
                Window::class.java.getMethod(
                    "setBackgroundBlurRadius",
                    Int::class.javaPrimitiveType
                ).hookBefore { param ->
                    val window = param.thisObject as? Window ?: return@hookBefore
                    val requestedRadius = param.args.getOrNull(0) as? Int ?: return@hookBefore
                    if (requestedRadius <= 0 ||
                        !shouldRunWindowBackgroundRuntime() ||
                        !isManagedWeTypeWindow(window)
                    ) {
                        return@hookBefore
                    }
                    // The module owns one clipped BackgroundBlurDrawable on its carrier.
                    // Suppress the host's full-window pass so SurfaceFlinger never renders
                    // both the configured radius and the carrier radius on the same frame.
                    param.args[0] = 0
                }
            }.onFailure {
                Log.i("Failed: Hook host window background blur suppression")
                Log.i(it)
            }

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
            hookPanelInstanceLifecycle()
            Log.i("Success: Hook WeType window blur")
        }.onFailure {
            Log.i("Failed: Hook WeType window blur")
            Log.i(it)
        }
    }

    fun onAppearanceRuntimeDisabled() {
        if (!isMainThread()) {
            mainHandler.post { onAppearanceRuntimeDisabled() }
            return
        }
        val services = synchronized(weTypeWindowStates) {
            weTypeWindowStates.entries.map { (service, state) ->
                state.blurApplyToken++
                state.floatPopupBackgroundApplyToken++
                state.windowBackgroundPending = false
                state.windowVisible = false
                state.blurEligible = false
                service
            }
        }
        services.forEach { service ->
            onWindowInactive(service, removeCarrier = true, reason = "appearanceDisabled")
        }
        currentInputMethodService?.takeIf { service -> service !in services }?.let { service ->
            onWindowInactive(service, removeCarrier = true, reason = "appearanceDisabled")
        }
        synchronized(weTypeWindowStates) { weTypeWindowStates.clear() }
        currentInputMethodService = null
        wallpaperBitmapCache.clear()
        synchronized(wallpaperDrawableStateCache) {
            wallpaperDrawableStateCache.clear()
        }
        wallpaperLoadsInFlight.clear()
        wallpaperLoadRetryAfterByIdentity.clear()
        wallpaperGenerationByTarget.clear()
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
        if (!isCompatibleWeTypeImeService(inputMethodService)) {
            forgetIncompatibleImeService(inputMethodService, "computeInsets")
            return
        }
        runCatching {
            if (!shouldRunWindowBackgroundRuntime()) {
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
        if (!isCompatibleWeTypeImeService(inputMethodService)) {
            forgetIncompatibleImeService(inputMethodService, stage)
            return
        }
        if (stage == "onStartInputView") {
            ModernExpandedCandidateHooks.onImeLifecycleBoundary(stage)
        }
        if (!shouldRunWindowBackgroundRuntime()) {
            onWindowInactive(inputMethodService, removeCarrier = true, reason = "appearanceDisabled")
            return
        }
        runCatching {
            currentInputMethodService = inputMethodService
            val state = getWindowState(inputMethodService)
            val now = SystemClock.uptimeMillis()
            if (state.lastWindowStage == stage &&
                now - state.lastWindowStageUptimeMs in 0..WETYPE_WINDOW_STAGE_DEDUP_MS
            ) {
                return@runCatching
            }
            state.lastWindowStage = stage
            state.lastWindowStageUptimeMs = now
            when (stage) {
                "onStartInputView" -> {
                    panelHideEnabled = WeTypeSettings.isPanelHideEnabledXposed()
                    state.computedVisibleImeHeightPx = null
                    state.blurEligible = state.windowVisible
                }
                "onWindowShown" -> {
                    panelWindowVisible = true
                    state.windowVisible = true
                    state.blurEligible = true
                    state.computedVisibleImeHeightPx = null
                    reconcilePanelInstances(inputMethodService)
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
        if (!shouldRunWindowBackgroundRuntime()) return
        if (!isCompatibleWeTypeImeService(inputMethodService)) return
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
                        if (!shouldRunWindowBackgroundRuntime()) return@postDelayed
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
        if (!shouldRunWindowBackgroundRuntime()) return
        if (!isCompatibleWeTypeImeService(inputMethodService)) {
            forgetIncompatibleImeService(inputMethodService, "blurReady")
            return
        }
        if (!isMainThread()) {
            mainHandler.post { applyWindowBlurWhenReady(inputMethodService, token, attempt) }
            return
        }
        runCatching {
            val state = getWindowState(inputMethodService)
            if (!shouldRunWindowBackgroundRuntime()) {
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
                    val effectiveRadius = effectiveWindowBlurRadius(
                        context,
                        decorView.width,
                        snapshot.decorView?.height ?: decorView.height
                    )
                    Log.i(
                        "Success: Apply WeType window background radius=$effectiveRadius"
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
        if (!shouldRunWindowBackgroundRuntime()) return
        if (!isCompatibleWeTypeImeService(inputMethodService)) return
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
                    if (!shouldRunWindowBackgroundRuntime()) return@runCatching
                    val latestState = getWindowState(inputMethodService)
                    if (latestState.blurApplyToken != token) return@runCatching
                    if (!latestState.windowVisible || !latestState.blurEligible) return@runCatching

                    val latestSoftInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return@runCatching
                    val latestWindow = latestSoftInputWindow.invokeMethodAs<Window>("getWindow") ?: return@runCatching
                    val latestDecorView = latestWindow.decorView
                    val snapshot = collectWindowSnapshot(inputMethodService) ?: return@runCatching
                    if (shouldHideBackground(inputMethodService, latestDecorView, latestState)) {
                        hideBackgroundCarrier(latestState)
                        return@runCatching
                    }
                    if (!snapshot.isLayoutReady() ||
                        !snapshot.hasResolvedBackgroundBounds(latestState.computedVisibleImeHeightPx)
                    ) {
                        keepBackgroundCarrierDuringTransientLayout(latestState)
                        scheduleBackgroundSettle(inputMethodService, token, remaining - 1)
                        return@runCatching
                    }
                    val changed = applyBackgroundCarrier(
                        inputMethodService,
                        latestWindow,
                        latestDecorView,
                        context,
                        latestState,
                        snapshot
                    )
                    if (changed) {
                        scheduleBackgroundSettle(inputMethodService, token, remaining - 1)
                    }
                }.onFailure {
                    Log.i("Failed: Settle WeType background carrier")
                    Log.i(it)
                }
            }, WETYPE_BACKGROUND_RETRY_DELAY_MS)
        }
    }

    private fun applyWindowCorner(inputMethodService: Any) {
        if (!ModernActionSettings.isAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) return
        if (!ModernActionSettings.isWindowAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) return
        if (!isCompatibleWeTypeImeService(inputMethodService)) return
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
        if (!ModernActionSettings.isWindowAppearanceEnabled() || !WeTypeSettings.isAppearanceEnabledXposed()) {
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
            state.floatPopupReconcilePending = true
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
        applyFloatCarrierBackground(state, carrier, decorGroup, context, cornerRadii)
        applyFloatHighlightBackground(highlight, context, cornerRadii)
        carrier.visibility = View.VISIBLE
        highlight.visibility = View.VISIBLE
        registerFloatPopupInstanceListeners(state, decorGroup)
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
        state: WeTypeWindowState,
        carrier: View,
        decorGroup: ViewGroup,
        context: Context,
        cornerRadii: WeTypeCornerRadii
    ) {
        val signature = buildWindowBackgroundSignature(
            context = context,
            targetWidth = decorGroup.width.takeIf { it > 0 }
                ?: carrier.width.takeIf { it > 0 }
                ?: context.resources.displayMetrics.widthPixels,
            targetHeight = resolveFloatPopupHeight(
                decorGroup,
                state.floatPopupContent ?: carrier
            ),
            cornerRadii = cornerRadii,
            wallpaperTarget = "main"
        )
        if (state.floatPopupBackgroundSignature == signature &&
            carrier.background != null &&
            carrier.visibility == View.VISIBLE &&
            carrier.isAttachedToWindow
        ) {
            return
        }
        val result = createFloatBackgroundDrawableResult(
            targetView = decorGroup,
            context = context,
            cornerRadii = cornerRadii
        )
        releaseOwnedBackgroundDrawable(
            targetView = carrier,
            backgroundDrawable = state.floatPopupOwnedBackgroundDrawable,
            blurDrawable = state.floatPopupOwnedBlurDrawable
        )
        carrier.background = result.drawable
        state.floatPopupOwnedBackgroundDrawable = result.drawable
        state.floatPopupOwnedBlurDrawable = result.blurDrawable
        state.floatPopupBackgroundSignature = signature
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
        unregisterFloatPopupInstanceListeners(state)
        state.floatPopupRegisteredViews.forEach { view ->
            state.floatPopupHeightChangeListener?.let { view.removeOnLayoutChangeListener(it) }
        }
        state.floatPopupRegisteredViews.clear()

        state.floatPopupHighlight?.let { highlight ->
            runCatching { (highlight.parent as? ViewGroup)?.removeView(highlight) }
        }
        state.floatPopupCarrier?.let { carrier ->
            releaseOwnedBackgroundDrawable(
                targetView = carrier,
                backgroundDrawable = state.floatPopupOwnedBackgroundDrawable,
                blurDrawable = state.floatPopupOwnedBlurDrawable
            )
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
        state.floatPopupOwnedBackgroundDrawable = null
        state.floatPopupOwnedBlurDrawable = null
        state.floatPopupBackgroundSignature = null
        state.floatPopupOriginalBg = null
        state.floatPopupHeightChangeListener = null
        state.floatPopupObservedView = null
        state.floatPopupGlobalLayoutListener = null
        state.floatPopupPreDrawListener = null
        state.floatPopupAttachListener = null
        state.floatPopupReconcilePending = false
        state.floatPopupOpaqueSnapshotLogged = false
    }

    private fun registerFloatPopupInstanceListeners(state: WeTypeWindowState, decor: ViewGroup) {
        unregisterFloatPopupInstanceListeners(state)
        val observer = runCatching { decor.viewTreeObserver }.getOrNull() ?: return
        if (!observer.isAlive) return
        val globalLayout = ViewTreeObserver.OnGlobalLayoutListener {
            if (!state.windowVisible || state.floatPopupWindow == null) return@OnGlobalLayoutListener
            state.floatPopupReconcilePending = true
        }
        val preDraw = object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!state.windowVisible || state.floatPopupWindow == null) return true
                if (!state.floatPopupReconcilePending) return true
                state.floatPopupReconcilePending = false
                runCatching {
                    val currentDecor = state.floatPopupDecor ?: return@runCatching
                    val currentContent = state.floatPopupContent ?: return@runCatching
                    clearFloatKeyboardReferenceTree(currentDecor, state)
                    if (!isViewInside(currentContent, currentDecor)) {
                        clearFloatKeyboardReferenceTree(currentContent, state)
                    }
                    val height = resolveFloatPopupHeight(currentDecor, currentContent)
                    updateFloatOverlayLayout(state.floatPopupCarrier, height)
                    updateFloatOverlayLayout(state.floatPopupHighlight, height)
                }.onFailure { error ->
                    Log.i("Failed: Reconcile float keyboard instance")
                    Log.i(error)
                }
                return true
            }
        }
        observer.addOnGlobalLayoutListener(globalLayout)
        observer.addOnPreDrawListener(preDraw)
        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                if (state.floatPopupWindow != null) state.floatPopupReconcilePending = true
            }

            override fun onViewDetachedFromWindow(view: View) {
                if (state.floatPopupObservedView === view) state.floatPopupReconcilePending = false
            }
        }
        decor.addOnAttachStateChangeListener(attachListener)
        state.floatPopupObservedView = decor
        state.floatPopupGlobalLayoutListener = globalLayout
        state.floatPopupPreDrawListener = preDraw
        state.floatPopupAttachListener = attachListener
        state.floatPopupReconcilePending = true
    }

    private fun unregisterFloatPopupInstanceListeners(state: WeTypeWindowState) {
        val observed = state.floatPopupObservedView
        val globalLayout = state.floatPopupGlobalLayoutListener
        val preDraw = state.floatPopupPreDrawListener
        if (observed != null) {
            state.floatPopupAttachListener?.let { listener ->
                runCatching { observed.removeOnAttachStateChangeListener(listener) }
            }
            val observer = runCatching { observed.viewTreeObserver }.getOrNull()
            if (observer != null && observer.isAlive) {
                globalLayout?.let { listener -> runCatching { observer.removeOnGlobalLayoutListener(listener) } }
                preDraw?.let { listener -> runCatching { observer.removeOnPreDrawListener(listener) } }
            }
        }
        state.floatPopupObservedView = null
        state.floatPopupGlobalLayoutListener = null
        state.floatPopupPreDrawListener = null
        state.floatPopupAttachListener = null
        state.floatPopupReconcilePending = false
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
                        applyFloatCarrierBackground(state, carrier, decor, context, cornerRadii)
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

        if (mayClearFloatKeyboardBackgroundView(view, state)) {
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
                val current = view.background
                if (current == null || isTransparentColorDrawable(current)) {
                    view.background = background
                }
            }
            state.floatPopupClearedImages.forEach { (imageView, drawable) ->
                if (imageView.drawable == null) imageView.setImageDrawable(drawable)
            }
        } finally {
            floatPopupContentSetterGuard.set(previousGuard)
            state.floatPopupClearedBackgrounds.clear()
            state.floatPopupClearedImages.clear()
        }
    }

    private fun shouldKeepKeyboardBackgroundsHidden(): Boolean {
        if (!shouldRunWindowBackgroundRuntime()) {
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

    private fun isCompatibleWeTypeImeService(inputMethodService: Any): Boolean {
        if (inputMethodService !is InputMethodService) return false
        if (isConfiguredRuntimeHostPackage(inputMethodService)) return true
        if (hasClassInHierarchy(inputMethodService, WETYPE_HLD_SERVICE_CLASS)) return true
        val root = resolveRootView(inputMethodService) ?: return false
        return containsWeTypeRuntimeView(root, maxDepth = 12)
    }

    private fun isConfiguredRuntimeHostPackage(inputMethodService: InputMethodService): Boolean {
        val configured = runtimeHostPackageName?.takeIf(String::isNotBlank) ?: return false
        if (inputMethodService.packageName == configured) return true
        val contextPackage = (inputMethodService as? Context)?.packageName
        if (contextPackage == configured) return true
        return inputMethodService.applicationContext?.packageName == configured
    }

    private fun hasClassInHierarchy(instance: Any, className: String): Boolean {
        var current: Class<*>? = instance.javaClass
        while (current != null) {
            if (current.name == className) return true
            current = current.superclass
        }
        return false
    }

    private fun containsWeTypeRuntimeView(view: View, maxDepth: Int): Boolean {
        val className = view.javaClass.name
        if (isWeTypeRuntimeViewClass(className)) return true
        if (maxDepth <= 0) return false
        val group = view as? ViewGroup ?: return false
        for (index in 0 until group.childCount) {
            if (containsWeTypeRuntimeView(group.getChildAt(index), maxDepth - 1)) return true
        }
        return false
    }

    private fun isWeTypeRuntimeViewClass(className: String): Boolean =
        className == WETYPE_IME_CANDIDATE_VIEW_CLASS ||
            className in FLOAT_KEYBOARD_VIEW_CLASSES ||
            className in WETYPE_TRANSPARENT_PANEL_CLASSES ||
            className in WETYPE_INTERNAL_SETTING_OVERLAY_CLASSES ||
            className.startsWith(WETYPE_KEYBOARD_PACKAGE_PREFIX) ||
            className.startsWith(WETYPE_TOOLBAR_PACKAGE_PREFIX) ||
            className.startsWith(WETYPE_FLOATVIEW_PACKAGE_PREFIX) ||
            className.startsWith(WETYPE_TRANSLATION_PACKAGE_PREFIX)

    private fun forgetIncompatibleImeService(inputMethodService: Any, reason: String) {
        if (!isMainThread()) {
            mainHandler.post { forgetIncompatibleImeService(inputMethodService, reason) }
            return
        }
        val state = synchronized(weTypeWindowStates) {
            weTypeWindowStates.remove(inputMethodService)
        } ?: return
        state.windowVisible = false
        state.blurEligible = false
        state.computedVisibleImeHeightPx = null
        state.blurApplyToken++
        hideBackgroundCarrier(state)
        removeBackgroundCarrier(state)
        removeFloatKeyboardCarrier(state)
        restoreAllPanelInstanceUnderlays(clearTrackedOverlays = true)
        if (currentInputMethodService === inputMethodService) {
            currentInputMethodService = null
        }
        Log.i("Diagnostic: Skip incompatible IME service for WeType appearance reason=$reason class=${inputMethodService.javaClass.name}")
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
            panelWindowVisible = false
            restoreAllPanelInstanceUnderlays(clearTrackedOverlays = true)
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
        if (window.decorView.background !is ColorDrawable ||
            (window.decorView.background as? ColorDrawable)?.color != Color.TRANSPARENT
        ) {
            window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        }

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
            targetWidth = decorGroup.width.takeIf { it > 0 } ?: decorView.width,
            targetHeight = backgroundHeight,
            cornerRadii = cornerRadii
        )
        if (state.windowBackgroundSignature == signature &&
            carrier.background != null &&
            carrier.visibility == View.VISIBLE &&
            carrier.isAttachedToWindow
        ) {
            return false
        }

        carrier.visibility = View.VISIBLE
        applyContinuousCornerOutline(carrier, cornerRadii)
        releaseOwnedBackgroundDrawable(
            targetView = carrier,
            backgroundDrawable = state.ownedBackgroundDrawable,
            blurDrawable = state.ownedBlurDrawable
        )
        val result = createBackgroundDrawableResult(
            targetView = carrier,
            context = context,
            cornerRadii = cornerRadii,
            includeEdgeHighlight = true,
            includeTint = true,
            includeWallpaper = true
        )
        carrier.background = result.drawable
        state.ownedBackgroundDrawable = result.drawable
        state.ownedBlurDrawable = result.blurDrawable
        state.windowBackgroundSignature = signature
        setupHeightChangeListeners(inputMethodService, context, state)
        return true
    }

    private fun buildWindowBackgroundSignature(
        context: Context,
        targetWidth: Int,
        targetHeight: Int,
        cornerRadii: WeTypeCornerRadii,
        wallpaperTarget: String = resolveActiveWallpaperTarget()
    ): WindowBackgroundSignature {
        return WindowBackgroundSignature(
            cornerRadii = cornerRadii,
            color = WeTypeSettings.getCurrentBackgroundColorXposed(context),
            colorsHash = runCatching {
                WeTypeSettings.getCurrentBackgroundColorsXposed(context).contentHashCode()
            }.getOrDefault(0),
            blurRadius = effectiveWindowBlurRadius(context, targetWidth, targetHeight),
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

    private fun effectiveWindowBlurRadius(context: Context, targetWidth: Int, targetHeight: Int): Int {
        // Keep the configured visual value consistent across devices and window sizes. The platform
        // renderer handles the cost; silently reducing it made the setting ineffective on large
        // IME windows.
        return WeTypeSettings.getBlurRadiusXposed(context).coerceIn(0, 32)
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

    private fun isManagedWeTypeWindow(window: Window): Boolean {
        val expectedPackage = runtimeHostPackageName ?: return false
        return runCatching {
            window.context.packageName == expectedPackage
        }.getOrDefault(false)
    }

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
        releaseOwnedBackgroundDrawable(
            targetView = carrier,
            backgroundDrawable = state.ownedBackgroundDrawable,
            blurDrawable = state.ownedBlurDrawable
        )
        state.ownedBackgroundDrawable = null
        state.ownedBlurDrawable = null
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
        releaseOwnedBackgroundDrawable(
            targetView = carrier,
            backgroundDrawable = state.ownedBackgroundDrawable,
            blurDrawable = state.ownedBlurDrawable
        )
        (carrier.parent as? ViewGroup)?.removeView(carrier)
        state.backgroundCarrier = null
        state.ownedBackgroundDrawable = null
        state.ownedBlurDrawable = null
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
        val blurRadius = effectiveWindowBlurRadius(
            context,
            targetView.width.takeIf { it > 0 } ?: targetView.resources.displayMetrics.widthPixels,
            targetView.height.takeIf { it > 0 } ?: targetView.resources.displayMetrics.heightPixels
        )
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
            hasBlur = blurDrawable != null,
            blurDrawable = blurDrawable
        )
    }

    private fun releaseOwnedBackgroundDrawable(
        targetView: View,
        backgroundDrawable: Drawable?,
        blurDrawable: Drawable?
    ) {
        blurDrawable?.let { drawable ->
            runCatching {
                drawable.javaClass.getMethod("setBlurRadius", Int::class.javaPrimitiveType)
                    .invoke(drawable, 0)
            }
            drawable.callback = null
        }
        if (targetView.background === backgroundDrawable) {
            targetView.background = null
        }
        backgroundDrawable?.callback = null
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
        val path = WeTypeSettings.getBackgroundWallpaperPathXposed(target)
            .takeIf { it.isNotBlank() }
            ?: run {
                clearWallpaperBitmapCache(target)
                return null
            }
        val identity = wallpaperLoadIdentity(target, path)
        val drawable = synchronized(wallpaperDrawableStateCache) {
            wallpaperDrawableStateCache[identity]?.newDrawable(context.resources)
        }
        if (drawable == null) {
            scheduleWallpaperLoad(context, target, path, identity)
            return null
        }
        return WeTypeWallpaperDrawable(
            drawable.mutate(),
            WeTypeSettings.getBackgroundWallpaperAlphaXposed()
        )
    }

    private fun scheduleWallpaperLoad(
        context: Context,
        target: String,
        path: String,
        identity: String
    ) {
        val now = SystemClock.uptimeMillis()
        val retryAfter = wallpaperLoadRetryAfterByIdentity[identity] ?: 0L
        if (now < retryAfter || !wallpaperLoadsInFlight.add(identity)) return
        val generation = wallpaperGenerationCounter.incrementAndGet().also { value ->
            wallpaperGenerationByTarget[target] = value
        }
        val appContext = context.applicationContext ?: context
        wallpaperDecodeExecutor.execute {
            val constantState = runCatching {
                loadWallpaperDrawable(appContext, path, target)?.constantState
            }.onFailure {
                Log.i("Failed: Decode keyboard wallpaper asynchronously")
                Log.i(it)
            }.getOrNull()
            mainHandler.post {
                wallpaperLoadsInFlight.remove(identity)
                val stillCurrent =
                    WeTypeSettings.isBackgroundWallpaperEnabledXposed(target) &&
                        WeTypeSettings.getBackgroundWallpaperPathXposed(target) == path
                if (!stillCurrent || wallpaperGenerationByTarget[target] != generation) return@post
                if (constantState == null) {
                    wallpaperLoadRetryAfterByIdentity[identity] =
                        SystemClock.uptimeMillis() + WETYPE_WALLPAPER_RETRY_DELAY_MS
                    return@post
                }
                wallpaperLoadRetryAfterByIdentity.remove(identity)
                synchronized(wallpaperDrawableStateCache) {
                    wallpaperDrawableStateCache.keys
                        .filter { it.startsWith("$target|") && it != identity }
                        .forEach { wallpaperDrawableStateCache.remove(it) }
                    wallpaperDrawableStateCache[identity] = constantState
                }
                refreshVisibleWallpaperBackgrounds(target)
            }
        }
    }

    private fun refreshVisibleWallpaperBackgrounds(target: String) {
        val activeStates = synchronized(weTypeWindowStates) {
            weTypeWindowStates.entries.mapNotNull { (service, state) ->
                state.windowBackgroundSignature = null
                if (target == "main") {
                    state.floatPopupBackgroundSignature = null
                }
                service.takeIf { state.windowVisible && state.blurEligible }?.let {
                    service to state
                }
            }
        }
        activeStates.forEach { (service, state) ->
            scheduleWindowBlur(service)
            if (target != "main") return@forEach
            val carrier = state.floatPopupCarrier ?: return@forEach
            val decor = state.floatPopupDecor ?: return@forEach
            val context = carrier.context
            val cornerRadiusPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                WeTypeSettings.getCornerRadiusXposed(context).toFloat(),
                context.resources.displayMetrics
            )
            val cornerRadii = WeTypeCornerRadii.uniform(cornerRadiusPx)
            applyFloatCarrierBackground(state, carrier, decor, context, cornerRadii)
            state.floatPopupHighlight?.let { highlight ->
                applyFloatHighlightBackground(highlight, context, cornerRadii)
            }
        }
    }

    private fun wallpaperLoadIdentity(target: String, path: String): String =
        "$target|$path"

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
        val retryAfter = wallpaperProviderRetryAfterByIdentity[baseIdentity] ?: 0L
        if (!NpResourceLifecyclePolicy.shouldAttemptProvider(now, retryAfter, false)) return null
        val refreshed = runCatching {
            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            if (tempFile.length() <= 0L) return@runCatching false
            if (cacheFile.exists()) cacheFile.delete()
            tempFile.renameTo(cacheFile)
        }.onFailure {
            wallpaperProviderRetryAfterByIdentity[baseIdentity] = NpResourceLifecyclePolicy.nextProviderRetryAfterUptime(
                SystemClock.uptimeMillis(),
                NpResourceLifecyclePolicy.isUsableDurableCopy(cacheFile.isFile, cacheFile.length())
            )
            Log.i("Failed: Refresh keyboard wallpaper from provider; using host cache")
            Log.i(it)
        }.getOrDefault(false)
        if (refreshed) wallpaperProviderRetryAfterByIdentity.remove(baseIdentity)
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
        wallpaperGenerationByTarget[target] = wallpaperGenerationCounter.incrementAndGet()
        synchronized(wallpaperBitmapCache) {
            clearWallpaperBitmapCacheLocked(target)
        }
        synchronized(wallpaperDrawableStateCache) {
            val prefix = "$target|"
            wallpaperDrawableStateCache.keys
                .filter { it.startsWith(prefix) }
                .forEach { wallpaperDrawableStateCache.remove(it) }
        }
        wallpaperLoadRetryAfterByIdentity.keys
            .filter { it.startsWith("$target|") }
            .forEach { wallpaperLoadRetryAfterByIdentity.remove(it) }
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

    private fun resourceEntryName(view: View): String? = runCatching {
        if (view.id != View.NO_ID) view.resources.getResourceEntryName(view.id) else null
    }.getOrNull()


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

    private fun isViewInside(view: View, ancestor: View): Boolean {
        var current: View? = view
        while (current != null) {
            if (current === ancestor) return true
            current = current.parent as? View
        }
        return false
    }
    private fun resolveActiveWallpaperTarget(): String {
        return currentPanelWallpaperTarget ?: "main"
    }

    private fun panelWallpaperTarget(className: String): String {
        return when {
            isEmojiPanelClass(className) -> "emoji"
            className.contains("ImagePreview", ignoreCase = true) ||
                className == "com.tencent.wetype.plugin.hld.keyboard.S33ImagePreviewKeyboard" -> "clipboard"
            className.contains("Clipboard", ignoreCase = true) -> "clipboard"
            className == "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard" -> "clipboard"
            else -> "main"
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

}
