package com.xposed.wetypehook.wetype.hook

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.content.res.AssetManager
import android.content.res.ColorStateList
import android.content.res.Resources
import android.content.res.TypedArray
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.util.Xml
import android.view.InflateException
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.kevcore.wetyper.LongPressSymbolReplacementPolicy
import com.kevcore.wetyper.ModernActionSettings
import com.kevcore.wetyper.FontLayoutCoveragePolicy
import com.kevcore.wetyper.ImeActionKeyColorRuntime
import com.kevcore.wetyper.ImeActionKeyRolePolicy
import com.kevcore.wetyper.KeySurfaceOwnershipPolicy
import com.kevcore.wetyper.HostKeyThemeAttrPolicy
import com.kevcore.wetyper.KeyBorderSeparatorPolicy
import com.kevcore.wetyper.ModernVoiceUiHooks
import com.kevcore.wetyper.EmojiKeyIdentityPolicy
import com.kevcore.wetyper.ModernSwipeHooks
import com.kevcore.wetyper.NpResourceLifecyclePolicy
import com.kevcore.wetyper.NumberSwitchIdentityPolicy
import com.kevcore.wetyper.QwertyUpSymbolScopePolicy
import com.kevcore.wetyper.FloatPopupPathOwnerPolicy
import com.kevcore.wetyper.ToolbarDrawableTintPolicy
import com.kevcore.wetyper.ToolbarHostLogoPolicy
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.HookParam
import com.xposed.wetypehook.xposed.HookExceptionMode
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.findMethod
import com.xposed.wetypehook.xposed.findMethodInHierarchy
import com.xposed.wetypehook.xposed.getIntField
import com.xposed.wetypehook.xposed.getObjectAs
import com.xposed.wetypehook.xposed.getObjectField
import com.xposed.wetypehook.xposed.getStaticObject
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.hookAllConstructors
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.hookBeforeAfter
import com.xposed.wetypehook.xposed.hookReplace
import com.xposed.wetypehook.xposed.hookReturnConstant
import com.xposed.wetypehook.xposed.invokeMethodAs
import com.xposed.wetypehook.xposed.loadClassOrNull
import com.xposed.wetypehook.xposed.setBooleanField
import com.xposed.wetypehook.xposed.setFloatField
import com.xposed.wetypehook.xposed.setObjectField
import dalvik.system.DexFile
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorGroup
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorMode
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorGroups
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_FUNCTION_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEND_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_FUNCTION_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEND_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_SHADOW_COLOR_GROUP_ID
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.IdentityHashMap
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt
import com.xposed.wetypehook.xposed.invokeOriginal

internal object WeTypeResourceHooks {
    private const val WETYPE_RESOURCE_PACKAGE = "com.tencent.wetype"
    private const val WETYPE_DRAWABLE_R_CLASS = "com.tencent.wetype.plugin.hld.r"
    private const val WETYPE_COLOR_R_CLASS = "com.tencent.wetype.plugin.hld.p"
    private const val WETYPE_ATTR_R_CLASS = "com.tencent.wetype.plugin.hld.o"
    private const val WETYPE_ID_R_CLASS = "com.tencent.wetype.plugin.hld.s"
    private const val KEY_DATA_CLASS =
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.bean.KeyData"
    private const val WETYPE_KEYBOARD_SELFDRAW_PREFIX =
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw."
    private const val WETYPE_FLOAT_KEY_DIMEN_CONFIG_CLASS = "com.tencent.wetype.plugin.hld.floatview.l"
    private const val WETYPE_FLOAT_KEY_OUTLINE_CLASS = "com.tencent.wetype.plugin.hld.floatview.n"
    private const val WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS = "com.tencent.wetype.plugin.hld.floatview.p"
    private const val WETYPE_SETTINGS_BACK_BUTTON_CLASS = "com.tencent.wetype.plugin.hld.keyboard.A"
    private const val WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS = "com.tencent.wetype.plugin.hld.floatview.q"
    private const val WETYPE_RESOURCE_DIAG_TAG = "WeTyperDiag"
    // KeyData.bgCorner renders ~10dp smaller than its numeric value; offset the stored dp radius.
    private const val KEY_CORNER_BGCORNER_OFFSET = 10
    private const val KEY_NEAR_TRANSPARENT_ALPHA = 1
    private const val FLOAT_POPUP_CORNER_SAFE_INSET_PX = 0.5f

    // Background opacity fraction applied to the synthesized logo drawable. Dark logo variants use a
    // much lighter background so the white backing circle stays subtle against dark keyboards.
    private const val LOGO_LIGHT_BG_ALPHA_FRACTION = 0.9f
    private const val LOGO_DARK_BG_ALPHA_FRACTION = 0.2f
    private const val CANDIDATE_SELF_VIEW_PACKAGE =
        "com.tencent.wetype.plugin.hld.candidate.selfdraw.selfview."
    private const val CANDIDATE_WITH_EXTRA_COMPANION_CLASS =
        "com.tencent.wetype.plugin.hld.candidate.b\$a"
    private const val CANDIDATE_SCROLL_VIEW_CLASS =
        "com.tencent.wetype.plugin.hld.candidate.selfdraw.scrollview.SelfDrawScrollView"
    private const val CANDIDATE_VIEW_CLASS =
        "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
    private const val CANDIDATE_MODEL_CLASS =
        "com.tencent.wetype.plugin.hld.candidate.b"
    private const val CANDIDATE_PINYIN_CONTAINER_ID_NAME = "strike_container_rl"
    private val typedArrayAttributeCache = Collections.synchronizedMap(
        WeakHashMap<TypedArray, IntArray>()
    )
    private val keyTypedArrayAttributeCache = Collections.synchronizedMap(
        WeakHashMap<TypedArray, IntArray>()
    )
    private val resourcePackageCache = Collections.synchronizedMap(
        WeakHashMap<Resources, MutableMap<Int, Boolean>>()
    )
    private val candidatePinyinMarginListeners = Collections.synchronizedMap(
        WeakHashMap<View, View.OnLayoutChangeListener>()
    )
    private val candidatePinyinBaseTopPaddingPx = Collections.synchronizedMap(
        WeakHashMap<View, Int>()
    )
    private val candidatePinyinBaseBottomPaddingPx = Collections.synchronizedMap(
        WeakHashMap<View, Int>()
    )
    @Volatile
    private var candidateBackgroundCornerCacheDp: Float = Float.NaN
    @Volatile
    private var candidateBackgroundCornerCachePx: Float = 0f
    private val candidateItemRootBaseLeftPaddingPx = Collections.synchronizedMap(
        WeakHashMap<Any, Int>()
    )
    private val candidateItemRootAppliedLeftPaddingPx = Collections.synchronizedMap(
        WeakHashMap<Any, Int>()
    )
    private val candidateMarginInsetWriteDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    @Volatile
    private var resolvedCandidateItemRootClass: Class<*>? = null
    @Volatile
    private var resolvedCandidateSelfViewBaseClass: Class<*>? = null
    private val customLogoSetDepth = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private val customLogoTintDepth = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private val toolbarDrawableTintDepth = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    @Volatile
    private var toolbarLogoViewId: Int = ToolbarHostLogoPolicy.LOGO_VIEW_ID
    @Volatile
    private var toolbarLogoParentId: Int = ToolbarHostLogoPolicy.LOGO_PARENT_ID
    @Volatile
    private var settingKeyboardOpaqueBackgroundHookInstalled = false
    private val nativeToolbarHostLogoDrawables = Collections.synchronizedMap(
        WeakHashMap<android.widget.ImageView, Boolean>()
    )
    private val tintedToolbarHostLogoForegrounds = Collections.synchronizedMap(
        WeakHashMap<android.widget.ImageView, Boolean>()
    )
    private val tintedToolbarHostLogoBackgrounds = Collections.synchronizedMap(
        WeakHashMap<View, Boolean>()
    )
    @Volatile
    private var customLogoProviderRetryAfterUptimeMs: Long = 0L
    private val firstCandidateTextDrawDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val selfDrawTextDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val selfDrawButtonDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val numberSwitchDrawDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    @Volatile
    private var numberSwitchCanvasTypefaceHookInstalled = false
    @Volatile
    private var numberSwitchTextDrawerHookInstalled = false
    private val candidateTextDrawDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val candidateTextDrawContext = object : ThreadLocal<Context?>() {
        override fun initialValue(): Context? = null
    }
    @Volatile
    private var firstCandidateTypefaceHookInstalled = false
    @Volatile
    private var candidateTextColorHookInstalled = false
    @Volatile
    private var candidateTextDrawScopeHookInstalled = false
    @Volatile
    private var transparentKeyDrawHookInstalled = false
    @Volatile
    private var selfDrawButtonScopeHookInstalled = false
    private val appearanceColorParamsLock = Any()
    private val hsvScratchThreadLocal = object : ThreadLocal<FloatArray>() {
        override fun initialValue(): FloatArray = FloatArray(3)
    }
    private val fontReplacementGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private val candidateBackgroundDrawDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val candidateBackgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    @Volatile
    private var createFromAssetFontAppliedLogged = false
    private var fontTypefaceResolver: (() -> Typeface?)? = null
    @Volatile
    private var lastResolvedFontTypeface: Typeface? = null
    private const val NUMBER_SWITCH_IMAGE_78 =
        "\"drawerType\":[\"imageType\",\"imageType\",\"imageType\"],\"iconWidth\":[78,78,78],\"iconHeight\":[78,78,78],\"imgSrc\":[\"@drawable/icon_keys_123\",\"@drawable/icon_keys_123\",\"@drawable/icon_keys_123\"]"
    private const val NUMBER_SWITCH_IMAGE_68 =
        "\"drawerType\":[\"imageType\",\"imageType\",\"imageType\"],\"iconWidth\":[78,68,78],\"iconHeight\":[78,68,78],\"imgSrc\":[\"@drawable/icon_keys_123\",\"@drawable/icon_keys_123\",\"@drawable/icon_keys_123\"]"
    private const val NUMBER_SWITCH_FLOAT_TEXT =
        "\"mainText\":[\"123\",\"123\",\"123\"],\"drawerType\":[\"floatType\",\"floatType\",\"floatType\"]"
    private val numberSwitchKeyboardAssetPrefixes = FontLayoutCoveragePolicy.numberSwitchJsonAssetPrefixes
    @Volatile
    private var numberSwitchJsonHookInstalled = false
    @Volatile
    private var numberSwitchJsonPatchLogged = false
    private val numberSwitchJsonAssetDiagnosticLogged = Collections.synchronizedSet(mutableSetOf<String>())
    private val selfDrawTypefaceDrawMethodDiagnosticLogged = Collections.synchronizedSet(mutableSetOf<String>())
    private val selfDrawTypefacePaintFieldsByClass = ConcurrentHashMap<Class<*>, List<Field>>()
    private val keyThemeActualHits = ConcurrentHashMap<KeyAttrRole, AtomicInteger>()
    private val keyThemeHitLogs = AtomicInteger(0)
    private val numberSwitchBindHits = AtomicInteger(0)
    private val numberSwitchDrawHits = AtomicInteger(0)
    private val t9DividerHits = AtomicInteger(0)
    @Volatile
    private var qwertySymbolJsonDiagnosticLogged = false
    @Volatile
    private var qwertySymbolJsonPatchLogged = false
    @Volatile
    private var hoverSymbolDiagnosticLogged = false
    @Volatile
    private var hoverSymbolTextSyncLogged = false
    @Volatile
    private var floatingPopupCanvasDiagnosticLogged = false
    @Volatile
    private var upperSlidePreviewTextSyncLogged = false
    @Volatile
    private var upperSlidePreviewTextFallbackLogged = false
    @Volatile
    private var floatviewMethodDiagnosticCount = 0
    private val floatviewMethodDiagnosticSignatures = Collections.synchronizedSet(mutableSetOf<String>())
    private val originalFloatTextsByKey = Collections.synchronizedMap(mutableMapOf<String, Set<String>>())
    private data class ImeButtonMainTextSnapshot(val keyId: String?, val text: String)
    private data class ImeButtonFloatTextSnapshot(val keyId: String, val text: String)
    private val imeButtonMainTextCache =
        Collections.synchronizedMap(WeakHashMap<Any, ImeButtonMainTextSnapshot>())
    private val imeButtonFloatTextCache =
        Collections.synchronizedMap(WeakHashMap<Any, ImeButtonFloatTextSnapshot>())
    private data class HoverSymbolSelectedStyle(val text: String, val radius: Float)
    private val hoverSymbolSelectedStyleCache = Collections.synchronizedMap(WeakHashMap<View, HoverSymbolSelectedStyle>())
    private val desiredMoreSymbolHighlightByList =
        Collections.synchronizedMap(WeakHashMap<Any, Map<String, Int>>())
    private val settingsBackButtonContainers =
        Collections.synchronizedMap(WeakHashMap<View, Boolean>())
    @Volatile
    private var imeButtonFloatTextSyncLogged = false
    @Volatile
    private var moreSymbolListSyncLogged = false
    private val moreSymbolMissLoggedKeys = Collections.synchronizedSet(mutableSetOf<String>())
    private val popupTextBaselinePx = Collections.synchronizedMap(WeakHashMap<android.widget.TextView, Float>())
    private val popupTextHostColors = Collections.synchronizedMap(WeakHashMap<android.widget.TextView, ColorStateList>())
    private val popupTextColorRestoreDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    @Volatile
    private var popupTextColorGuardLogged = false
    private val publishedHostSymbols = Collections.synchronizedMap(mutableMapOf<String, String>())
    private class FloatingPopupDrawState {
        var fullTextDrawn: Boolean = false
    }
    private data class FloatingPopupDrawContext(
        val keyId: String,
        val depth: Int,
        val state: FloatingPopupDrawState,
        val bounds: RectF?
    )
    private val floatingPopupDrawContext = object : ThreadLocal<FloatingPopupDrawContext?>() {
        override fun initialValue(): FloatingPopupDrawContext? = null
    }
    private data class FloatViewOutlineDrawScope(
        val hostClass: String,
        val pathOwners: Map<Int, FloatPopupPathOwnerPolicy.OwnerField>,
        val owner: FloatPopupPathOwnerPolicy.Scope = FloatPopupPathOwnerPolicy.Scope(),
        var order: Int = 0
    )
    private val floatViewOutlineDrawScope = object : ThreadLocal<FloatViewOutlineDrawScope?>() {
        override fun initialValue(): FloatViewOutlineDrawScope? = null
    }
    @Volatile
    private var floatViewOutlineDiagnosticCount = 0
    @Volatile
    private var zeroResourceIdColorFallbackInstalled = false
    @Volatile
    private var zeroResourceIdColorFallbackLogged = false
    private val failedAsyncKeyboardPreloadLoggedLayouts = Collections.synchronizedSet(mutableSetOf<String>())
    @Volatile
    private var failedAsyncKeyboardPreloadFastFailInstalled = false
    private val asyncKeyboardPreloadDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    @Volatile
    private var cachedAppearanceColors: Map<String, Int>? = null

    @Volatile
    private var cachedAppearanceColorParams: Map<String, AppearanceColorParams> = emptyMap()

    private data class AppearanceColorParams(
        val mode: WeTypeAppearanceColorMode,
        val userColor: Int,
        val targetHue: Float = 0f,
        val deltaSaturation: Float = 0f,
        val deltaValue: Float = 0f
    )

    private class IntrinsicLogoDrawable(
        private val source: Drawable,
        private val fallbackSizePx: Int
    ) : Drawable() {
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
        }

        override fun draw(canvas: Canvas) {
            if (source.bounds != bounds) {
                source.bounds = bounds
            }
            source.draw(canvas)
        }

        override fun onBoundsChange(bounds: Rect) {
            source.bounds = bounds
        }

        override fun setAlpha(alpha: Int) {
            source.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            source.colorFilter = colorFilter
            invalidateSelf()
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        override fun getIntrinsicWidth(): Int =
            source.intrinsicWidth.takeIf { it > 0 } ?: fallbackSizePx

        override fun getIntrinsicHeight(): Int =
            source.intrinsicHeight.takeIf { it > 0 } ?: fallbackSizePx
    }

    private class CustomToolbarLogoDrawable(
        private val source: Drawable,
        val identity: String,
        private val fallbackSizePx: Int
    ) : Drawable() {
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
            startAnimation()
        }

        override fun draw(canvas: Canvas) {
            if (source.bounds != bounds) {
                source.bounds = bounds
            }
            source.draw(canvas)
        }

        override fun onBoundsChange(bounds: Rect) {
            source.bounds = bounds
        }

        override fun setAlpha(alpha: Int) {
            source.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            source.colorFilter = colorFilter
            invalidateSelf()
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        override fun getIntrinsicWidth(): Int =
            source.intrinsicWidth.takeIf { it > 0 } ?: fallbackSizePx

        override fun getIntrinsicHeight(): Int =
            source.intrinsicHeight.takeIf { it > 0 } ?: fallbackSizePx

        fun startAnimation() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                source is android.graphics.drawable.AnimatedImageDrawable
            ) {
                source.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
            }
            (source as? Animatable)?.start()
        }
    }

    fun hookFont(
        fontAsset: String,
        enableNumberSwitchJsonPatch: Boolean = true,
        getReplacementTypeface: () -> Typeface?
    ) {
        fontTypefaceResolver = getReplacementTypeface
        lastResolvedFontTypeface = null
        runCatching {
            Typeface::class.java.getDeclaredMethod(
                "createFromAsset",
                AssetManager::class.java,
                String::class.java
            ).hookBefore { param ->
                if (fontReplacementGuard.get() == true) return@hookBefore
                val requestedAsset = param.args.getOrNull(1) as? String ?: return@hookBefore
                if (requestedAsset != fontAsset) return@hookBefore
                fontReplacementGuard.set(true)
                try {
                    val replacement = getReplacementTypeface() ?: return@hookBefore
                    if (!createFromAssetFontAppliedLogged) {
                        createFromAssetFontAppliedLogged = true
                        Log.i("Success: Apply strict reference font replacement asset=$requestedAsset")
                    }
                    param.result = replacement
                } finally {
                    fontReplacementGuard.set(false)
                }
            }
            if (enableNumberSwitchJsonPatch) {
                hookNumberSwitchKeyJsonResource()
            } else {
                Log.i("Diagnostic: num/123 keyboard JSON patch disabled")
            }
            hookNumberSwitchKeyTextDrawer()
            hookSelfDrawKeyboardTextTypeface(getReplacementTypeface)
            Log.i("Success: Hook strict reference font replacement + scoped 123 drawer + layout key text drawers")
        }.onFailure {
            Log.i("Failed: Hook WeType font replacement")
            Log.i(it)
        }
    }

    fun currentFontTypeface(): Typeface =
        lastResolvedFontTypeface
            ?: runCatching { fontTypefaceResolver?.invoke()?.also { lastResolvedFontTypeface = it } }
                .getOrNull()
            ?: Typeface.DEFAULT

    fun onAppearanceRuntimeDisabled() {
        cachedAppearanceColors = null
        cachedAppearanceColorParams = emptyMap()
        lastResolvedFontTypeface = null
        candidateBackgroundCornerCacheDp = Float.NaN
        candidateBackgroundCornerCachePx = 0f
        originalFloatTextsByKey.clear()
        imeButtonMainTextCache.clear()
        imeButtonFloatTextCache.clear()
        publishedHostSymbols.clear()
        Log.i("Success: WeType appearance runtime disabled — resource caches cleared")
    }

    /**
     * Config-reload boundary for font changes.  It re-resolves the active typeface after
     * WeTypeSettings.reloadXposedPreferences(), stores that result in the shared resolver cache,
     * and invalidates observed key-label views through ModernKeyLabelHooks.onFontConfigReload().
     */
    fun refreshFontTypeface() {
        val before = lastResolvedFontTypeface
        lastResolvedFontTypeface = runCatching { fontTypefaceResolver?.invoke() }.getOrNull()
        Log.i(
            "Success: Refresh WeType font typeface resolved=${lastResolvedFontTypeface != null} " +
                "changed=${before !== lastResolvedFontTypeface}"
        )
    }

    @Volatile
    private var numberSwitchTypefaceAppliedLogged = false

    fun hookNumberSwitchKeyJsonResource() {
        if (numberSwitchJsonHookInstalled) return
        numberSwitchJsonHookInstalled = true
        runCatching {
            listOf(
                AssetManager::class.java.getDeclaredMethod(
                    "open",
                    String::class.java
                ),
                AssetManager::class.java.getDeclaredMethod(
                    "open",
                    String::class.java,
                    Int::class.javaPrimitiveType
                )
            ).forEach { method ->
                method.isAccessible = true
                method.hookAfter { param ->
                    val assetPath = param.args.getOrNull(0) as? String ?: return@hookAfter
                    if (!shouldPatchNumberSwitchKeyboardAsset(assetPath)) return@hookAfter
                    val source = param.result as? InputStream ?: return@hookAfter
                    param.result = patchNumberSwitchKeyboardJson(assetPath, source)
                }
            }
            Log.i("Success: Hook reference num/123 keyboard JSON resource")
        }.onFailure {
            numberSwitchJsonHookInstalled = false
            Log.i("Failed: Hook reference num/123 keyboard JSON resource")
            Log.i(it)
        }
    }

    private fun shouldPatchNumberSwitchKeyboardAsset(assetPath: String): Boolean {
        if (!assetPath.startsWith("keyboard/output/", ignoreCase = true)) return false
        val fileName = assetPath.substringAfterLast('/').lowercase(Locale.ROOT)
        val matched = numberSwitchKeyboardAssetPrefixes.firstOrNull(fileName::startsWith) ?: return false
        if (numberSwitchJsonAssetDiagnosticLogged.add(matched)) {
            Log.i(
                "Diagnostic: {event=font_number_switch_json_asset_covered,prefix=$matched," +
                    "layout=${FontLayoutCoveragePolicy.layoutForAssetPrefix(matched)}}"
            )
        }
        return true
    }

    private fun patchNumberSwitchKeyboardJson(
        assetPath: String,
        source: InputStream
    ): InputStream {
        val original = runCatching { source.use(InputStream::readBytes) }
            .getOrElse {
                Log.i("Failed: Read num/123 keyboard JSON asset=$assetPath")
                Log.i(it)
                return source
            }
        return runCatching {
            val text = String(original, StandardCharsets.UTF_8)
            val patched = text
                .replace(NUMBER_SWITCH_IMAGE_78, NUMBER_SWITCH_FLOAT_TEXT)
                .replace(NUMBER_SWITCH_IMAGE_68, NUMBER_SWITCH_FLOAT_TEXT)
            if (patched != text && !numberSwitchJsonPatchLogged) {
                numberSwitchJsonPatchLogged = true
                Log.i("Success: Apply exact tutorial num/123 JSON patch asset=$assetPath")
            }
            if (patched == text) ByteArrayInputStream(original)
            else ByteArrayInputStream(patched.toByteArray(StandardCharsets.UTF_8))
        }.getOrElse {
            Log.i("Failed: Apply reference num/123 JSON patch asset=$assetPath")
            Log.i(it)
            ByteArrayInputStream(original)
        }
    }

    private fun patchConfiguredUpSymbolJson(assetPath: String, text: String): String {
        if (!assetPath.contains("S1ChineseT9") &&
            !assetPath.contains("S2ChineseQwerty") &&
            !assetPath.contains("S3EnglishQwerty") &&
            !assetPath.contains("S7StrokeT9") &&
            !assetPath.contains("S8DoublePinT9") &&
            !assetPath.contains("S9DoublePinQwerty") &&
            !assetPath.contains("S17WuBiQwerty")
        ) return text
        val root = JSONObject(text)
        var patchedCount = 0

        fun normalizeKey(rawKeyId: String): String = when {
            assetPath.contains("S7StrokeT9") && rawKeyId.startsWith("S1_key_") -> when (rawKeyId) {
                "S1_key_1" -> "S7_key_1"
                "S1_key_2" -> "S7_key_2"
                "S1_key_3" -> "S7_key_3"
                "S1_key_4" -> "S7_key_4"
                "S1_key_5" -> "S7_key_5"
                "S1_key_6" -> "S7_key_star"
                "S1_key_7" -> "S7_key_symbol"
                "S1_key_8" -> "S7_key_comma"
                "S1_key_9", "S1_key_0" -> "S7_key_abc"
                else -> rawKeyId
            }
            rawKeyId.startsWith("S9_key_") -> rawKeyId.replaceFirst("S9_key_", "S2_key_")
            rawKeyId.startsWith("S17_key_") -> rawKeyId.replaceFirst("S17_key_", "S2_key_")
            else -> rawKeyId
        }

        fun patchNode(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val keyId = normalizeKey(node.optJSONArray("id")?.optString(0).orEmpty())
                    val custom = ModernActionSettings.upBubbleTextInScope(keyId, assetPath, "keyboard-json", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)).orEmpty()
                    val floatText = node.optJSONArray("floatText")
                    if (custom.isEmpty() && floatText != null && floatText.length() > 0) {
                        val original = floatText.optString(0)
                        if (keyId.isNotEmpty() && original.isNotEmpty()) publishHostUpSymbol(keyId, original)
                    }
                    if (custom.isNotEmpty() && floatText != null && floatText.length() > 0) {
                        val originalTexts = buildSet {
                            for (index in 0 until floatText.length()) {
                                floatText.optString(index).takeIf { it.isNotEmpty() }?.let(::add)
                            }
                        }
                        if (originalTexts.isNotEmpty()) {
                            originalFloatTextsByKey[keyId] = originalTexts
                            publishHostUpSymbol(keyId, originalTexts.first())
                        }
                        var changed = false
                        for (index in 0 until floatText.length()) {
                            if (floatText.optString(index) != custom) {
                                floatText.put(index, custom)
                                changed = true
                            }
                        }
                        if (adaptFloatTextMetrics(node, custom, assetPath)) changed = true
                        if (changed) patchedCount++
                    }
                    val keys = node.keys()
                    while (keys.hasNext()) patchNode(node.opt(keys.next()))
                }
                is JSONArray -> {
                    for (index in 0 until node.length()) patchNode(node.opt(index))
                }
            }
        }

        patchNode(root)
        if (patchedCount == 0) return text
        if (!qwertySymbolJsonPatchLogged) {
            qwertySymbolJsonPatchLogged = true
            Log.i("Success: Sync keyboard floatText with configured up text asset=$assetPath keys=$patchedCount")
        }
        return root.toString()
    }

    private fun publishHostUpSymbol(keyId: String, value: String) {
        if (keyId.isEmpty() || value.isEmpty() || publishedHostSymbols[keyId] == value) return
        publishedHostSymbols[keyId] = value
        val application = runCatching {
            val activityThread = Class.forName("android.app.ActivityThread")
            activityThread.getMethod("currentApplication").invoke(null) as? android.app.Application
        }.getOrNull() ?: return
        val bundle = android.os.Bundle().apply { putString(keyId, value) }
        val intent = android.content.Intent("com.kevcore.wetyper.action.HOST_UP_SYMBOLS")
            .setPackage("com.kevcore.wetyper")
            .addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra("com.kevcore.wetyper.extra.HOST_UP_SYMBOLS", bundle)
        runCatching { application.sendBroadcast(intent) }
    }

    private fun adaptFloatTextMetrics(
        node: JSONObject,
        text: String,
        assetPath: String
    ): Boolean {
        if (text.length <= 1) return false
        val sizes = node.optJSONArray("floatTextSize") ?: return false
        val keyWidths = node.optJSONArray("width")
        val defaultAvailableWidth = when {
            assetPath.contains("S1ChineseT9") || assetPath.contains("S7StrokeT9") ||
                assetPath.contains("S8DoublePinT9") -> 250.0
            else -> 90.0
        }
        val measurePaint = Paint()
        var changed = false
        for (index in 0 until sizes.length()) {
            val original = sizes.optDouble(index, Double.NaN)
            if (original.isNaN()) continue
            val keyWidth = keyWidths?.optDouble(index, Double.NaN)
            val availableWidth = if (keyWidth != null && !keyWidth.isNaN() && keyWidth > 0) {
                keyWidth * 0.82
            } else {
                defaultAvailableWidth
            }
            measurePaint.textSize = original.toFloat()
            val measuredWidth = measurePaint.measureText(text).toDouble().coerceAtLeast(1.0)
            val fitted = if (measuredWidth <= availableWidth) {
                original.roundToInt()
            } else {
                (original * availableWidth / measuredWidth).roundToInt()
                    .coerceAtLeast((original * 0.72).roundToInt().coerceAtLeast(10))
            }.coerceAtMost(original.roundToInt())
            if (sizes.optInt(index) != fitted) {
                sizes.put(index, fitted)
                changed = true
            }
        }
        return changed
    }

    private fun logQwertySymbolJsonDiagnostic(assetPath: String, text: String) {
        if (qwertySymbolJsonDiagnosticLogged || !assetPath.contains("S2ChineseQwerty")) return
        val marker = "S2_key_q"
        val index = text.indexOf(marker)
        if (index < 0) return
        qwertySymbolJsonDiagnosticLogged = true
        val start = (index - 600).coerceAtLeast(0)
        val end = (index + marker.length + 1_200).coerceAtMost(text.length)
        val excerpt = text.substring(start, end)
            .replace(Regex("\\s+"), " ")
            .take(1_800)
        Log.i("Diagnostic: Qwerty S2_key_q JSON schema=$excerpt")
    }

    fun hookZeroResourceIdColorFallback() {
        if (zeroResourceIdColorFallbackInstalled) return
        zeroResourceIdColorFallbackInstalled = true

        fun isWxImeUiOptionalColorLookup(): Boolean {
            var hasResourceHelper = false
            var hasWxImeUiUtil = false
            Throwable().stackTrace.forEach { frame ->
                when {
                    frame.className == "b7.e" && frame.methodName == "d" -> {
                        hasResourceHelper = true
                    }
                    frame.className == "com.tencent.wetype.plugin.hld.utils.l1\$f" &&
                        frame.methodName == "h" -> {
                        hasWxImeUiUtil = true
                    }
                }
            }
            return hasResourceHelper && hasWxImeUiUtil
        }

        val methods = listOf(
            Resources::class.java.getMethod("getColor", Int::class.javaPrimitiveType),
            Resources::class.java.getMethod(
                "getColor",
                Int::class.javaPrimitiveType,
                Resources.Theme::class.java
            )
        )
        methods.forEach { method ->
            method.hookBefore { param ->
                if ((param.args.firstOrNull() as? Int) != 0) return@hookBefore
                if (!isWxImeUiOptionalColorLookup()) return@hookBefore
                param.result = Color.TRANSPARENT
                if (!zeroResourceIdColorFallbackLogged) {
                    zeroResourceIdColorFallbackLogged = true
                    Log.i(
                        "Success: Return transparent for WxImeUIUtil optional getColor(0) " +
                            "signature=${method.parameterTypes.size}"
                    )
                }
            }
        }
        Log.i("Success: Hook scoped zero color resource fallback count=${methods.size}")
    }

    fun hookFailedAsyncKeyboardPreloadFastFail() {
        if (failedAsyncKeyboardPreloadFastFailInstalled) return
        failedAsyncKeyboardPreloadFastFailInstalled = true

        var hooked = 0
        val taskClass = loadClassOrNull("l7.b\$c")
        if (taskClass != null) {
            runCatching {
                val runMethod = taskClass.getDeclaredMethod("run").apply { isAccessible = true }
                runMethod.hookBeforeAfter(
                    before = {
                        asyncKeyboardPreloadDepth.set((asyncKeyboardPreloadDepth.get() ?: 0) + 1)
                    },
                    after = {
                        val depth = (asyncKeyboardPreloadDepth.get() ?: 0) - 1
                        if (depth > 0) {
                            asyncKeyboardPreloadDepth.set(depth)
                        } else {
                            asyncKeyboardPreloadDepth.remove()
                        }
                    }
                )
                hooked++
            }.onFailure {
                Log.i("Failed: Hook WxAsyncLayoutInflater task run for preload fast-fail")
                Log.i(it)
            }
        } else {
            Log.i("Failed: Class not found: l7.b\$c")
        }

        runCatching {
            val inflateMethod = LayoutInflater::class.java.getMethod(
                "inflate",
                Int::class.javaPrimitiveType,
                ViewGroup::class.java,
                Boolean::class.javaPrimitiveType
            )
            inflateMethod.hookBefore(HookExceptionMode.PASSTHROUGH) { param ->
                if ((asyncKeyboardPreloadDepth.get() ?: 0) <= 0) return@hookBefore
                val inflater = param.thisObject as? LayoutInflater ?: return@hookBefore
                val resourceId = param.args.getOrNull(0) as? Int ?: return@hookBefore
                val resourceName = runCatching {
                    inflater.context.resources.getResourceName(resourceId)
                }.getOrElse { "0x${Integer.toHexString(resourceId)}" }
                if (!isKnownBrokenAsyncKeyboardPreloadLayout(resourceName)) return@hookBefore
                if (failedAsyncKeyboardPreloadLoggedLayouts.add(resourceName)) {
                    Log.i("Success: Fast-fail known-broken async keyboard preload layout=$resourceName")
                }
                param.throwable = InflateException(
                    "WeTyper fast-fail known-broken async keyboard preload: $resourceName"
                )
            }
            hooked++
        }.onFailure {
            Log.i("Failed: Hook LayoutInflater for preload fast-fail")
            Log.i(it)
        }

        Log.i("Success: Hook async keyboard preload fast-fail count=$hooked")
    }

    private fun isKnownBrokenAsyncKeyboardPreloadLayout(resourceName: String): Boolean =
        resourceName in setOf(
            "com.tencent.wetype:layout/e0",
            "com.tencent.wetype:layout/e1",
            "com.tencent.wetype:layout/e2",
            "com.tencent.wetype:layout/ef",
            "com.tencent.wetype:layout/et",
            "com.tencent.wetype:layout/ev"
        )

    private fun hookNumberSwitchKeyTextDrawer() {
        if (numberSwitchTextDrawerHookInstalled) return
        val buttonClass = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.j")
            ?: return
        numberSwitchTextDrawerHookInstalled = true
        fun methodsInHierarchy(predicate: (Method) -> Boolean): List<Method> {
            val seen = mutableSetOf<String>()
            val methods = mutableListOf<Method>()
            var current: Class<*>? = buttonClass
            while (current != null && current != Any::class.java) {
                current.declaredMethods.filter(predicate).forEach { method ->
                    val signature = method.name + method.parameterTypes.joinToString { it.name }
                    if (seen.add(signature)) methods += method
                }
                current = current.superclass
            }
            return methods
        }
        val setterMethods = methodsInHierarchy { method ->
            method.returnType == Void.TYPE &&
                method.parameterTypes.contentEquals(arrayOf(String::class.java))
        }
        check(setterMethods.isNotEmpty()) { "num key String bind methods not found" }

        fun isReliableNumberSwitch(button: Any): Boolean {
            val id = runCatching {
                button.getObjectField("e") as? String
            }.getOrNull()
            val keyboardClassName = runCatching {
                val keyboard = runCatching { button.javaClass.getMethod("B").invoke(button) as? android.view.View }
                    .getOrNull()
                keyboard?.javaClass?.name ?: button.javaClass.name
            }.getOrElse { button.javaClass.name }
            val touchFunctionCode = runCatching {
                button.getIntField("d0")
            }.getOrNull()
            val resourceName = runCatching {
                val view = button as? android.view.View
                val idValue = view?.id ?: android.view.View.NO_ID
                if (view != null && idValue != android.view.View.NO_ID) view.resources.getResourceEntryName(idValue) else null
            }.getOrNull()
            if (EmojiKeyIdentityPolicy.isEmoji(resourceName, id, button.javaClass.name)) return false
            return NumberSwitchIdentityPolicy.isReliableNumberSwitch(
                resourceName,
                keyboardClassName,
                id,
                touchFunctionCode
            )
        }

        fun enforceTextDrawer(button: Any) {
            val id = runCatching {
                button.getObjectField("e") as? String
            }.getOrNull()
            val mainText = runCatching {
                button.getObjectField("p") as? String
            }.getOrNull()
            val keyboardClassName = runCatching {
                val keyboard = runCatching { button.javaClass.getMethod("B").invoke(button) as? android.view.View }
                    .getOrNull()
                keyboard?.javaClass?.name ?: button.javaClass.name
            }.getOrElse { button.javaClass.name }
            val touchFunctionCode = runCatching {
                button.getIntField("d0")
            }.getOrNull()
            val resourceName = runCatching {
                val view = button as? android.view.View
                val idValue = view?.id ?: android.view.View.NO_ID
                if (view != null && idValue != android.view.View.NO_ID) view.resources.getResourceEntryName(idValue) else null
            }.getOrNull()
            val className = button.javaClass.name
            if (!isReliableNumberSwitch(button) || !ModernVoiceUiHooks.isVoiceUiVisible()) return
            // The host voice state owns visibility/placement; this changes only the proven numeric
            // switch drawer at bind/draw time while the ImeVoiceView state is active.
            runCatching { button.setObjectField("m", "normalType") }
            runCatching { button.setObjectField("p", "123") }
            runCatching { button.setBooleanField("n", true) }
            // Font replacement is intentionally limited to Paint.typeface. TextView trees can be
            // host-owned voice-mode labels whose alpha/visibility/text are saved/restored by WeType;
            // scanning them here makes decimal keys follow the generic dim/hidden voice state.
            applyTypefaceToSelfDrawPaints(button, currentFontTypeface())
            if (!numberSwitchTypefaceAppliedLogged) {
                numberSwitchTypefaceAppliedLogged = true
                Log.i("Success: Force 123 number-switch key to normal text drawer")
            }
        }

        setterMethods.forEach { method ->
            method.isAccessible = true
            method.hookAfter { param ->
                param.thisObject?.let {
                    enforceTextDrawer(it)
                    if (ModernVoiceUiHooks.isVoiceUiVisible() && isReliableNumberSwitch(it)) {
                        val count = numberSwitchBindHits.incrementAndGet()
                        if (count <= 3) Log.i("Diagnostic: voiceNumberSwitchBindActualHit count=$count")
                    }
                }
            }
        }
        val drawMethods = methodsInHierarchy { method ->
            method.parameterTypes.any { it == Canvas::class.java }
        }
        drawMethods.forEach { method ->
            method.isAccessible = true
            method.hookBefore { param ->
                val button = param.thisObject ?: return@hookBefore
                enforceTextDrawer(button)
                if (!ModernVoiceUiHooks.isVoiceUiVisible() || !isReliableNumberSwitch(button)) return@hookBefore
                val count = numberSwitchDrawHits.incrementAndGet()
                if (count <= 3) Log.i("Diagnostic: voiceNumberSwitchDrawActualHit count=$count")
                numberSwitchDrawDepth.set((numberSwitchDrawDepth.get() ?: 0) + 1)
                param.setObjectExtra("wetyper_number_switch_draw", true)
            }
            method.hookAfter { param ->
                if (param.getObjectExtra("wetyper_number_switch_draw") != true) return@hookAfter
                val next = ((numberSwitchDrawDepth.get() ?: 1) - 1).coerceAtLeast(0)
                if (next == 0) numberSwitchDrawDepth.remove() else numberSwitchDrawDepth.set(next)
            }
        }
        installNumberSwitchCanvasTypefaceHook()
        Log.i("Success: Hook 123 number-switch key setup count=${setterMethods.size} draw=${drawMethods.size}")
    }

    private fun installNumberSwitchCanvasTypefaceHook() {
        if (numberSwitchCanvasTypefaceHookInstalled) return
        numberSwitchCanvasTypefaceHookInstalled = true
        Canvas::class.java.declaredMethods.filter(::isCanvasTextDrawMethod).forEach { method ->
            method.isAccessible = true
            method.hookBefore { param ->
                if ((numberSwitchDrawDepth.get() ?: 0) <= 0) return@hookBefore
                val paint = findPaintArg(param.args) ?: return@hookBefore
                param.setObjectExtra("wetyper_number_switch_typeface_set", true)
                param.setObjectExtra("wetyper_number_switch_typeface", paint.typeface)
                param.setObjectExtra("wetyper_number_switch_alpha", paint.alpha)
                paint.typeface = currentFontTypeface()
                paint.alpha = 0
            }
            method.hookAfter { param ->
                if (param.getObjectExtra("wetyper_number_switch_typeface_set") != true) return@hookAfter
                findPaintArg(param.args)?.let { paint ->
                    paint.typeface = param.getObjectExtra("wetyper_number_switch_typeface") as? Typeface
                    paint.alpha = param.getObjectExtra("wetyper_number_switch_alpha") as? Int ?: paint.alpha
                }
            }
        }
        Log.i("Success: Hook scoped 123 Canvas text typeface")
    }

    private fun applyTypefaceToSelfDrawPaints(target: Any, replacement: Typeface, depth: Int = 0) {
        if (depth > 4) return
        var currentClass: Class<*>? = target.javaClass
        while (currentClass != null && currentClass != Any::class.java) {
            currentClass.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers)) return@forEach
                val value = runCatching {
                    field.isAccessible = true
                    field.get(target)
                }.getOrNull() ?: return@forEach
                when (value) {
                    is Paint -> value.typeface = replacement
                    else -> if (value.javaClass.name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw")) {
                        applyTypefaceToSelfDrawPaints(value, replacement, depth + 1)
                    }
                }
            }
            currentClass = currentClass.superclass
        }
    }

    private fun hookSelfDrawKeyboardTextTypeface(getReplacementTypeface: () -> Typeface?) {
        // Bind every concrete self-draw text drawer class used by the known keyboard families.
        // This intentionally stays on host-owned drawer/button roles instead of a global Canvas
        // hook: QWERTY number row, Chinese/English T9, number/phone/password, symbol-number pages
        // and floating/panel hosts all pass through these drawmethod classes, while space/icon
        // keys keep their own non-text drawables.
        var hookedConstructors = 0
        var reapplyMethods = 0
        FontLayoutCoveragePolicy.selfDrawTextDrawerSimpleNames.forEach { simpleName ->
            val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.$simpleName")
                ?: return@forEach
            runCatching {
                hookAllConstructors(clazz) { param ->
                    val replacement = getReplacementTypeface() ?: return@hookAllConstructors
                    param.thisObject?.let { applyTypefaceToDrawerPaints(it, replacement) }
                }
                hookedConstructors++
                clazz.declaredMethods.filter { method ->
                    method.returnType == Void.TYPE && method.parameterTypes.any { it == Canvas::class.java }
                }.forEach { method ->
                    method.isAccessible = true
                    method.hookBefore { param ->
                        val replacement = currentFontTypeface()
                        param.thisObject?.let { applyTypefaceToDrawerPaints(it, replacement) }
                    }
                    reapplyMethods++
                }
                if (selfDrawTypefaceDrawMethodDiagnosticLogged.add(simpleName)) {
                    Log.i(
                        "Diagnostic: {event=font_selfdraw_text_drawer_covered,drawer=$simpleName," +
                            "layouts=${FontLayoutCoveragePolicy.layoutsForDrawer(simpleName).joinToString("|")}}"
                    )
                }
            }.onFailure { throwable ->
                Log.i("Failed: Hook self-draw keyboard text typeface drawer=$simpleName")
                Log.i(throwable)
            }
        }
        if (hookedConstructors > 0 || reapplyMethods > 0) {
            Log.i(
                "Success: Hook self-draw keyboard text typeface constructors=$hookedConstructors " +
                    "reapplyMethods=$reapplyMethods coverage=${FontLayoutCoveragePolicy.layoutCoverageSummary()}"
            )
        }
    }

    private fun applyTypefaceToDrawerPaints(drawer: Any, replacement: Typeface) {
        drawerPaintFields(drawer.javaClass).forEach { field ->
            val paint = runCatching { field.get(drawer) as? Paint }.getOrNull() ?: return@forEach
            if (paint.typeface != replacement) {
                paint.typeface = replacement
            }
        }
    }

    private fun drawerPaintFields(clazz: Class<*>): List<Field> =
        selfDrawTypefacePaintFieldsByClass.getOrPut(clazz) {
            val fields = mutableListOf<Field>()
            var currentClass: Class<*>? = clazz
            while (currentClass != null &&
                currentClass.name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.")
            ) {
                currentClass.declaredFields.forEach { field ->
                    if (!Modifier.isStatic(field.modifiers) && Paint::class.java.isAssignableFrom(field.type)) {
                        field.isAccessible = true
                        fields += field
                    }
                }
                currentClass = currentClass.superclass
            }
            fields
        }

    private fun hookFirstCandidateTextTypeface(getReplacementTypeface: () -> Typeface?) {
        if (firstCandidateTypefaceHookInstalled) return
        firstCandidateTypefaceHookInstalled = true
        runCatching {
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            var guardCount = 0
            generateSequence(candidateViewClass as Class<*>?) { it.superclass }
                .flatMap { it.declaredMethods.asSequence() }
                .filter { method ->
                    method.returnType == Void.TYPE &&
                        method.parameterTypes.size == 3 &&
                        method.parameterTypes[0] == Context::class.java &&
                        method.parameterTypes[1] == android.graphics.Canvas::class.java &&
                        method.parameterTypes[2] == android.graphics.Rect::class.java &&
                        (method.name == "P" || method.name == "J" || method.name == "c")
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookBefore { param ->
                        if (!isFirstCandidateSelfDrawItem(param.thisObject)) return@hookBefore
                        firstCandidateTextDrawDepth.set((firstCandidateTextDrawDepth.get() ?: 0) + 1)
                    }
                    method.hookAfter {
                        val currentDepth = firstCandidateTextDrawDepth.get() ?: return@hookAfter
                        val depth = (currentDepth - 1).coerceAtLeast(0)
                        if (depth == 0) {
                            firstCandidateTextDrawDepth.remove()
                        } else {
                            firstCandidateTextDrawDepth.set(depth)
                        }
                    }
                    guardCount++
                }
            if (guardCount <= 0) error("Failed to find first candidate text draw methods")

            // Global Canvas drawText hooks removed in v79 for performance.
            // The companion class font pipeline handles first candidate typeface.
            Log.i("Success: Hook first candidate text typeface guard count=$guardCount")
        }.onFailure {
            firstCandidateTypefaceHookInstalled = false
            Log.i("Failed: Hook first candidate text typeface")
            Log.i(it)
        }
    }

    private fun isCanvasTextDrawMethod(method: java.lang.reflect.Method): Boolean {
        val name = method.name
        if (name != "drawText" && name != "drawTextRun") return false
        val params = method.parameterTypes
        return params.isNotEmpty() && params.last() == Paint::class.java
    }

    private fun findPaintArg(args: Array<Any?>?): Paint? {
        args ?: return null
        for (index in args.indices.reversed()) {
            val value = args[index]
            if (value is Paint) return value
        }
        return null
    }


    private fun <T> resolveResourceIds(
        nameToValueMap: Map<String, T>,
        vararg classNames: String
    ): Map<Int, T> {
        val result = mutableMapOf<Int, T>()
        val unresolvedNames = nameToValueMap.keys.toMutableSet()
        for (className in classNames) {
            if (unresolvedNames.isEmpty()) break
            val clazz = loadClassOrNull(className) ?: continue
            val iterator = unresolvedNames.iterator()
            while (iterator.hasNext()) {
                val name = iterator.next()
                val field = runCatching { clazz.getField(name) }.getOrNull()
                if (field != null) {
                    val id = runCatching { field.getInt(null) }.getOrNull()
                    if (id != null) {
                        result[id] = nameToValueMap[name]!!
                        iterator.remove()
                    }
                }
            }
        }
        if (unresolvedNames.isNotEmpty()) {
            Log.i("Failed to resolve resource IDs for: $unresolvedNames")
        }
        return result
    }

    fun hookTransparentDrawables(vararg resourceNames: String) {
        runCatching {
            val replacements = resourceNames.associateWith { Unit }
            val resolved = resolveResourceIds(
                replacements,
                "com.tencent.wetype.plugin.hld.r",
                "com.tencent.wetype.plugin.hld.u",
                "com.tencent.wetype.plugin.hld.s"
            ).keys
            if (resolved.isEmpty()) return@runCatching

            fun replace(param: HookParam) {
                val resources = when (val owner = param.thisObject) {
                    is Resources -> owner
                    is TypedArray -> owner.resources
                    else -> return
                }
                val resId = if (param.thisObject is TypedArray) {
                    val index = param.args.getOrNull(0) as? Int ?: return
                    (param.thisObject as TypedArray).getResourceId(index, 0)
                } else {
                    param.args.getOrNull(0) as? Int ?: return
                }
                if (resId !in resolved || !isWeTypeResource(resources, resId)) return
                param.result = ColorDrawable(Color.TRANSPARENT)
            }

            Resources::class.java.getMethod("getDrawable", Int::class.javaPrimitiveType)
                .hookAfter(::replace)
            Resources::class.java.getMethod(
                "getDrawable",
                Int::class.javaPrimitiveType,
                Resources.Theme::class.java
            ).hookAfter(::replace)
            runCatching {
                Resources::class.java.getMethod(
                    "getDrawableForDensity",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType
                ).hookAfter(::replace)
            }
            runCatching {
                Resources::class.java.getMethod(
                    "getDrawableForDensity",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Resources.Theme::class.java
                ).hookAfter(::replace)
            }
            TypedArray::class.java.getMethod("getDrawable", Int::class.javaPrimitiveType)
                .hookAfter(::replace)
            Log.i("Success: Hook transparent drawables: ${resourceNames.joinToString()}")
        }.onFailure {
            Log.i("Failed: Hook transparent drawables")
            Log.i(it)
        }
    }

    fun hookXmlDrawables(
        drawableReplacements: Map<String, Int>,
        getModuleResources: (Resources) -> Resources
    ) {
        runCatching {
            val resolvedReplacements = resolveResourceIds(drawableReplacements, "com.tencent.wetype.plugin.hld.r", "com.tencent.wetype.plugin.hld.s")
            Resources::class.java.getMethod("getDrawable", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val resources = param.thisObject as? Resources ?: return@hookAfter
                    val resId = param.args[0] as? Int ?: return@hookAfter
                    if (!shouldReplaceDrawable(resources, resId, resolvedReplacements)) return@hookAfter
                    replaceDrawable(resources, resId, null, resolvedReplacements, getModuleResources)
                        ?.also { param.result = it }
                }
            Resources::class.java.getMethod(
                "getDrawable",
                Int::class.javaPrimitiveType,
                Resources.Theme::class.java
            ).hookAfter { param ->
                val resources = param.thisObject as? Resources ?: return@hookAfter
                val resId = param.args[0] as? Int ?: return@hookAfter
                if (!shouldReplaceDrawable(resources, resId, resolvedReplacements)) return@hookAfter
                val theme = param.args[1] as? Resources.Theme
                replaceDrawable(resources, resId, theme, resolvedReplacements, getModuleResources)
                    ?.also { param.result = it }
            }
            runCatching {
                Resources::class.java.getMethod(
                    "getDrawableForDensity",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType
                ).hookAfter { param ->
                    val resources = param.thisObject as? Resources ?: return@hookAfter
                    val resId = param.args[0] as? Int ?: return@hookAfter
                    if (!shouldReplaceDrawable(resources, resId, resolvedReplacements)) return@hookAfter
                    replaceDrawable(resources, resId, null, resolvedReplacements, getModuleResources)
                        ?.also { param.result = it }
                }
            }
            runCatching {
                Resources::class.java.getMethod(
                    "getDrawableForDensity",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Resources.Theme::class.java
                ).hookAfter { param ->
                    val resources = param.thisObject as? Resources ?: return@hookAfter
                    val resId = param.args[0] as? Int ?: return@hookAfter
                    if (!shouldReplaceDrawable(resources, resId, resolvedReplacements)) return@hookAfter
                    val theme = param.args[2] as? Resources.Theme
                    replaceDrawable(resources, resId, theme, resolvedReplacements, getModuleResources)
                        ?.also { param.result = it }
                }
            }
            TypedArray::class.java.getMethod("getDrawable", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                    val index = param.args[0] as? Int ?: return@hookAfter
                    val resId = typedArray.getResourceId(index, 0)
                    if (resId == 0) return@hookAfter
                    if (!shouldReplaceDrawable(typedArray.resources, resId, resolvedReplacements)) return@hookAfter
                    replaceDrawable(typedArray.resources, resId, null, resolvedReplacements, getModuleResources)
                        ?.also { param.result = it }
                }
            Log.i("Success: Hook WeType xml drawables")
        }.onFailure {
            Log.i("Failed: Hook WeType xml drawables")
            Log.i(it)
        }
    }

    fun hookAppearanceColors(staticColorReplacements: Map<String, Int>) {
        runCatching {
            val resolvedStatic = resolveResourceIds(staticColorReplacements, "com.tencent.wetype.plugin.hld.p", "com.tencent.wetype.plugin.hld.s")
            val dynamicMap = mutableMapOf<String, WeTypeAppearanceColorGroup>()
            WeTypeAppearanceColorGroups.groups.forEach { group ->
                group.colorResourceNames.forEach { name -> dynamicMap[name] = group }
            }
            val resolvedDynamic = resolveResourceIds(dynamicMap, "com.tencent.wetype.plugin.hld.p", "com.tencent.wetype.plugin.hld.s")
            
            val themeAttrMap = mutableMapOf<String, WeTypeAppearanceColorGroup>()
            WeTypeAppearanceColorGroups.groups.forEach { group ->
                group.themeAttributeNames.forEach { name -> themeAttrMap[name] = group }
            }
            val resolvedThemeAttrs = resolveResourceIds(themeAttrMap, "com.tencent.wetype.plugin.hld.o", "com.tencent.wetype.plugin.hld.s")

            hookThemeStyledAttributes(resolvedThemeAttrs)
            hookColorValueAccess(resolvedStatic, resolvedDynamic, resolvedThemeAttrs)
            Resources::class.java.getMethod("getColor", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val colorResId = param.args[0] as? Int ?: return@hookAfter
                    val resources = param.thisObject as? Resources ?: return@hookAfter
                    if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
                    if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                    param.result = replaceColor(colorResId, param.result as Int, resolvedStatic, resolvedDynamic)
                }
            Resources::class.java.getMethod(
                "getColor",
                Int::class.javaPrimitiveType,
                Resources.Theme::class.java
            ).hookAfter { param ->
                val colorResId = param.args[0] as? Int ?: return@hookAfter
                val resources = param.thisObject as? Resources ?: return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
                if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                param.result = replaceColor(colorResId, param.result as Int, resolvedStatic, resolvedDynamic)
            }
            Resources::class.java.getMethod("getColorStateList", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val colorResId = param.args[0] as? Int ?: return@hookAfter
                    val resources = param.thisObject as? Resources ?: return@hookAfter
                    if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
                    if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                    param.result = replaceColorStateList(
                        colorResId,
                        param.result as ColorStateList,
                        resolvedStatic,
                        resolvedDynamic
                    )
                }
            Resources::class.java.getMethod(
                "getColorStateList",
                Int::class.javaPrimitiveType,
                Resources.Theme::class.java
            ).hookAfter { param ->
                val colorResId = param.args[0] as? Int ?: return@hookAfter
                val resources = param.thisObject as? Resources ?: return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
                if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                param.result = replaceColorStateList(
                    colorResId,
                    param.result as ColorStateList,
                    resolvedStatic,
                    resolvedDynamic
                )
            }
            TypedArray::class.java.getMethod(
                "getColor",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            ).hookAfter { param ->
                val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                val index = param.args[0] as? Int ?: return@hookAfter
                val colorResId = typedArray.getResourceId(index, 0)
                if (colorResId != 0) {
                    if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, colorResId)) return@hookAfter
                    if (!shouldReplaceColor(typedArray.resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                    param.result = replaceColor(
                        colorResId,
                        param.result as Int,
                        resolvedStatic,
                        resolvedDynamic
                    )
                    return@hookAfter
                }
                if (shouldPreserveFloatingPopupTextColorAttribute(typedArray, index, resolvedThemeAttrs)) return@hookAfter
                replaceThemeAttributeColor(
                    typedArray,
                    index,
                    param.result as Int,
                    resolvedThemeAttrs
                )?.also { param.result = it }
            }
            TypedArray::class.java.getMethod("getColorStateList", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                    val index = param.args[0] as? Int ?: return@hookAfter
                    val colorResId = typedArray.getResourceId(index, 0)
                    val colorStateList = param.result as? ColorStateList ?: return@hookAfter
                    if (colorResId != 0) {
                        if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, colorResId)) return@hookAfter
                        if (!shouldReplaceColor(typedArray.resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                        param.result = replaceColorStateList(
                            colorResId,
                            colorStateList,
                            resolvedStatic,
                            resolvedDynamic
                        )
                        return@hookAfter
                    }
                    if (shouldPreserveFloatingPopupTextColorAttribute(typedArray, index, resolvedThemeAttrs)) return@hookAfter
                    replaceThemeAttributeColor(
                        typedArray,
                        index,
                        colorStateList.defaultColor,
                        resolvedThemeAttrs
                    )
                        ?.also { param.result = ColorStateList.valueOf(it) }
                }
            Log.i("Success: Hook WeType appearance colors")
        }.onFailure {
            Log.i("Failed: Hook WeType appearance colors")
            Log.i(it)
        }
    }

    private fun hookColorValueAccess(
        resolvedStatic: Map<Int, Int>,
        resolvedDynamic: Map<Int, WeTypeAppearanceColorGroup>,
        resolvedThemeAttrs: Map<Int, WeTypeAppearanceColorGroup>
    ) {
        Resources::class.java.getMethod(
            "getValue",
            Int::class.javaPrimitiveType,
            TypedValue::class.java,
            Boolean::class.javaPrimitiveType
        ).hookAfter { param ->
            val resources = param.thisObject as? Resources ?: return@hookAfter
            val outValue = param.args[1] as? TypedValue ?: return@hookAfter
            if (shouldPreserveFloatingPopupTextColorResource(resources, outValue.resourceId)) return@hookAfter
            if (!shouldReplaceTypedValue(resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
            replaceTypedValue(outValue, resolvedStatic, resolvedDynamic)
        }
        runCatching {
            Resources::class.java.getMethod(
                "getValueForDensity",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                TypedValue::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                val resources = param.thisObject as? Resources ?: return@hookAfter
                val outValue = param.args[2] as? TypedValue ?: return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(resources, outValue.resourceId)) return@hookAfter
                if (!shouldReplaceTypedValue(resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
                replaceTypedValue(outValue, resolvedStatic, resolvedDynamic)
            }
        }
        TypedArray::class.java.getMethod(
            "getValue",
            Int::class.javaPrimitiveType,
            TypedValue::class.java
        ).hookAfter { param ->
            if (param.result != true) return@hookAfter
            val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
            val outValue = param.args[1] as? TypedValue ?: return@hookAfter
            if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, outValue.resourceId)) return@hookAfter
            if (!shouldReplaceTypedValue(typedArray.resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
            replaceTypedValue(outValue, resolvedStatic, resolvedDynamic)
        }
        TypedArray::class.java.getMethod("peekValue", Int::class.javaPrimitiveType)
            .hookAfter { param ->
                val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                val outValue = param.result as? TypedValue ?: return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, outValue.resourceId)) return@hookAfter
                if (!shouldReplaceTypedValue(typedArray.resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
                replaceTypedValue(outValue, resolvedStatic, resolvedDynamic)
            }
        runCatching {
            Resources.Theme::class.java.getMethod(
                "resolveAttribute",
                Int::class.javaPrimitiveType,
                TypedValue::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                if (param.result != true) return@hookAfter
                val theme = param.thisObject as? Resources.Theme ?: return@hookAfter
                val resources = theme.resources
                val outValue = param.args[1] as? TypedValue ?: return@hookAfter
                val attrResId = param.args[0] as Int
                if (
                    shouldPreserveFloatingPopupTextColorResource(resources, outValue.resourceId) ||
                    shouldPreserveFloatingPopupTextColorAttribute(resources, attrResId)
                ) return@hookAfter
                if (
                    !isTargetWeTypeTypedValue(resources, outValue, resolvedStatic, resolvedDynamic) &&
                    !isTargetWeTypeThemeAttr(resources, attrResId, resolvedThemeAttrs)
                ) return@hookAfter
                if (replaceTypedValue(outValue, resolvedStatic, resolvedDynamic)) {
                    return@hookAfter
                }
                replaceThemeAttributeTypedValue(attrResId, outValue, resolvedThemeAttrs)
            }
        }
    }

    /**
     * Recolors the self-draw keyboard keys by intercepting the host's theme-attribute color
     * resolution (`Resources.Theme.resolveAttribute`), the single funnel every self-draw key
     * fill/shadow/border color is resolved through — both the layout-JSON `@attr/?attr` button
     * colors (the bulk of keys) and the few programmatically-styled keys.
     *
     * Scoping is done purely by the stable R.attr field names of the key background attributes
     * (resolved via the positionally-stable R.attr class, never by version-specific method/entry
     * names). The "white" attributes cover normal/QWERTY keys and the "grey" attributes cover
     * special/function keys (backspace, "123", symbols, caps lock, ...). Accent keys (the green
     * "搜索"/enter button, `ime_color_btn_green_*`) and every non-key surface are intentionally left
     * untouched. The light/dark variants share the same attribute id and are disambiguated at
     * resolve time from the theme's night-mode configuration, matching the background color's
     * light/dark handling. Matching on the attribute id (rather than the resolved resource id) is
     * what makes this robust: the skin frequently resolves these attributes to inline colors whose
     * `TypedValue.resourceId` is 0.
     */
    fun hookSelfDrawKeyColors() {
        runCatching {
            val keyAttrRoles = resolveResourceIds(
                mapOf(
                    // Skin-layout button backgrounds (the bulk of keys: QWERTY/normal -> "white",
                    // special keys such as backspace/"123"/symbols -> "grey"). These are what the
                    // keyboard JSON references via @attr/?attr and are resolved through
                    // Resources.Theme.resolveAttribute.
                    "ime_color_btn_white_bg" to KeyAttrRole.NormalFill,
                    "ime_color_btn_grey_bg" to KeyAttrRole.FunctionFill,
                    "ime_color_btn_green_bg" to KeyAttrRole.SendFill,
                    "ime_color_btn_brand_bg" to KeyAttrRole.SendFill,
                    "ime_color_btn_theme_bg" to KeyAttrRole.SendFill,
                    "ime_color_btn_enter_bg" to KeyAttrRole.SendFill,
                    "ime_color_btn_send_bg" to KeyAttrRole.ActionFill,
                    "ime_color_btn_white_press" to KeyAttrRole.NormalPressed,
                    "ime_color_btn_grey_press" to KeyAttrRole.FunctionPressed,
                    "ime_color_btn_green_press" to KeyAttrRole.ActionPressed,
                    "ime_color_btn_brand_press" to KeyAttrRole.ActionPressed,
                    "ime_color_btn_theme_press" to KeyAttrRole.ActionPressed,
                    "ime_color_btn_enter_press" to KeyAttrRole.ActionPressed,
                    "ime_color_btn_send_press" to KeyAttrRole.ActionPressed,
                    "ime_key_white_pressed_mask_color" to KeyAttrRole.NormalPressed,
                    "ime_key_grey_pressed_mask_color" to KeyAttrRole.FunctionPressed,
                    "ime_key_green_pressed_mask_color" to KeyAttrRole.ActionPressed,
                    "ime_key_brand_pressed_mask_color" to KeyAttrRole.ActionPressed,
                    "ime_key_theme_pressed_mask_color" to KeyAttrRole.ActionPressed,
                    "ime_key_enter_pressed_mask_color" to KeyAttrRole.ActionPressed,
                    "ime_key_send_pressed_mask_color" to KeyAttrRole.ActionPressed,
                    "ime_color_btn_white_shadow" to KeyAttrRole.NormalShadow,
                    "ime_color_btn_grey_shadow" to KeyAttrRole.FunctionShadow,
                    "ime_color_btn_green_shadow" to KeyAttrRole.SendShadow,
                    "ime_color_btn_brand_shadow" to KeyAttrRole.SendShadow,
                    "ime_color_btn_theme_shadow" to KeyAttrRole.SendShadow,
                    "ime_color_btn_enter_shadow" to KeyAttrRole.FunctionShadow,
                    "ime_color_btn_send_shadow" to KeyAttrRole.SendShadow,
                    // Dark-mode key shadow: the layout color arrays use this shared black-50%
                    // attribute as their dark slot for both white and grey keys. It is referenced
                    // exclusively by key shadowColor entries (verified: no code/other-resource use),
                    // so neutralizing the attribute resolution is safe and key-scoped.
                    "UN_BW_0_Alpha_0_5" to KeyAttrRole.NormalShadow,
                    "ime_color_btn_white_border" to KeyAttrRole.Border,
                    "ime_color_btn_grey_border" to KeyAttrRole.Border,
                    "ime_color_btn_green_border" to KeyAttrRole.Border,
                    "ime_color_btn_brand_border" to KeyAttrRole.Border,
                    "ime_color_btn_theme_border" to KeyAttrRole.Border,
                    "ime_color_btn_enter_border" to KeyAttrRole.Border,
                    "ime_color_btn_send_border" to KeyAttrRole.Border,
                    // Programmatically-styled keys (e.g. caps lock / enter / separator) that read the
                    // key colors directly instead of from the layout JSON.
                    "ime_key_white_color" to KeyAttrRole.NormalFill,
                    "ime_key_grey_color" to KeyAttrRole.FunctionFill,
                    "ime_key_green_color" to KeyAttrRole.SendFill,
                    "ime_key_brand_color" to KeyAttrRole.SendFill,
                    "ime_key_theme_color" to KeyAttrRole.SendFill,
                    "ime_key_enter_color" to KeyAttrRole.SendFill,
                    "ime_key_send_color" to KeyAttrRole.ActionFill,
                    "ime_key_white_press_color" to KeyAttrRole.NormalPressed,
                    "ime_key_grey_press_color" to KeyAttrRole.FunctionPressed,
                    "ime_key_green_press_color" to KeyAttrRole.ActionPressed,
                    "ime_key_brand_press_color" to KeyAttrRole.ActionPressed,
                    "ime_key_theme_press_color" to KeyAttrRole.ActionPressed,
                    "ime_key_enter_press_color" to KeyAttrRole.ActionPressed,
                    "ime_key_send_press_color" to KeyAttrRole.ActionPressed,
                    "ime_key_white_pressed_color" to KeyAttrRole.NormalPressed,
                    "ime_key_grey_pressed_color" to KeyAttrRole.FunctionPressed,
                    "ime_key_green_pressed_color" to KeyAttrRole.ActionPressed,
                    "ime_key_brand_pressed_color" to KeyAttrRole.ActionPressed,
                    "ime_key_theme_pressed_color" to KeyAttrRole.ActionPressed,
                    "ime_key_enter_pressed_color" to KeyAttrRole.ActionPressed,
                    "ime_key_send_pressed_color" to KeyAttrRole.ActionPressed,
                    "ime_key_white_shadow_color" to KeyAttrRole.NormalShadow,
                    "ime_key_grey_shadow_color" to KeyAttrRole.FunctionShadow,
                    "ime_key_green_shadow_color" to KeyAttrRole.SendShadow,
                    "ime_key_brand_shadow_color" to KeyAttrRole.SendShadow,
                    "ime_key_theme_shadow_color" to KeyAttrRole.SendShadow,
                    "ime_key_enter_shadow_color" to KeyAttrRole.FunctionShadow,
                    "ime_key_send_shadow_color" to KeyAttrRole.SendShadow,
                    "ime_key_white_border_color" to KeyAttrRole.Border,
                    "ime_key_grey_border_color" to KeyAttrRole.Border,
                    "ime_key_green_border_color" to KeyAttrRole.Border,
                    "ime_key_brand_border_color" to KeyAttrRole.Border,
                    "ime_key_theme_border_color" to KeyAttrRole.Border,
                    "ime_key_enter_border_color" to KeyAttrRole.Border,
                    "ime_key_send_border_color" to KeyAttrRole.Border,
                    // The symbol-bar hairline divider is not a separate setting: it follows the
                    // existing key-border color so transparent borders keep it hidden too.
                    "ime_color_divider" to KeyAttrRole.Divider
                ),
                WETYPE_ATTR_R_CLASS,
                WETYPE_COLOR_R_CLASS,
                WETYPE_ID_R_CLASS
            ).toMutableMap()
            // Resource entry names are obfuscated across host versions, but R.attr field names are
            // retained. Enumerate the actual host class and classify only verified key roles.
            enumerateHostKeyThemeAttrs().forEach { (id, role) -> keyAttrRoles.putIfAbsent(id, role) }
            check(keyAttrRoles.values.any { it == KeyAttrRole.NormalPressed || it == KeyAttrRole.FunctionPressed }) {
                "Failed to resolve pressed key theme attributes"
            }

            hookKeyThemeStyledAttributes(keyAttrRoles)
            hookKeyColorValueAccess(keyAttrRoles)
            hookSelfDrawButtonCanvasScope()
            hookTransparentKeyBackgroundDrawSkip()

            Resources.Theme::class.java.getMethod(
                "resolveAttribute",
                Int::class.javaPrimitiveType,
                TypedValue::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                if (param.result != true) return@hookAfter
                if (isFloatingPopupTextOrSymbolStack()) return@hookAfter
                val attrResId = param.args[0] as? Int ?: return@hookAfter
                val role = keyAttrRoles[attrResId] ?: return@hookAfter
                val outValue = param.args[1] as? TypedValue ?: return@hookAfter
                val theme = param.thisObject as? Resources.Theme ?: return@hookAfter
                if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookAfter
                val replacement = resolveKeyReplacement(theme.resources, role) ?: return@hookAfter
                applyColorToTypedValue(outValue, replacement)
                recordKeyThemeActualHit(role, attrResId)
            }

            Log.i("Success: Hook WeType self-draw key colors")
        }.onFailure {
            Log.i("Failed: Hook WeType self-draw key colors")
            Log.i(it)
        }
    }

    /** Verified single-int border funnel for the S1/S7 `symbol` ImeButton only. */
    fun hookT9SymbolRailBorder() {
        runCatching {
            val buttonClass = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.j") ?: return
            val setter = buttonClass.declaredMethods.singleOrNull { method ->
                method.returnType == Void.TYPE &&
                    method.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType)) &&
                    (method.name == "y0" || method.name == "m43143y0")
            } ?: return
            setter.isAccessible = true
            setter.hookBefore { param ->
                val button = param.thisObject ?: return@hookBefore
                val id = runCatching { button.invokeMethodAs<Any>("K") as? String }.getOrNull()
                    ?: runCatching { button.invokeMethodAs<Any>("getId") as? String }.getOrNull()
                    ?: return@hookBefore
                if (id != "symbol") return@hookBefore
                var owner: View? = runCatching { button.invokeMethodAs<Any>("W") as? View }.getOrNull()
                    ?: runCatching { button.invokeMethodAs<Any>("getParent") as? View }.getOrNull()
                var depth = 0
                while (owner != null && depth++ < 2 && owner.javaClass.name !in setOf(
                    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
                    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard"
                )) owner = owner.parent as? View
                if (owner?.javaClass?.name !in setOf(
                    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
                    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard"
                )) return@hookBefore
                val exactOwner = owner ?: return@hookBefore
                param.args[0] = resolveKeyBorderColor(exactOwner.resources)
            }
        }
    }

    private enum class KeyAttrRole {
        NormalFill,
        FunctionFill,
        SendFill,
        ActionFill,
        NormalPressed,
        FunctionPressed,
        SendPressed,
        ActionPressed,
        NormalShadow,
        FunctionShadow,
        SendShadow,
        ActionShadow,
        Border,
        Divider
    }

    fun refreshImeActionKeyColors(root: View?) {
        root ?: return
        runCatching { refreshImeActionKeyColorsRecursive(root) }
    }

    private fun refreshImeActionKeyColorsRecursive(view: View) {
        view.refreshDrawableState()
        view.invalidate()
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) refreshImeActionKeyColorsRecursive(view.getChildAt(index))
        }
    }

    private fun hookSelfDrawButtonCanvasScope() {
        if (selfDrawButtonScopeHookInstalled) return
        selfDrawButtonScopeHookInstalled = true
        runCatching {
            var scopedMethods = 0
            FontLayoutCoveragePolicy.selfDrawTextDrawerSimpleNames.forEach { simpleName ->
                val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.$simpleName")
                    ?: return@forEach
                clazz.declaredMethods.filter { method ->
                    method.returnType == Void.TYPE &&
                        method.parameterTypes.size == 2 &&
                        method.parameterTypes[0] == Canvas::class.java &&
                        method.parameterTypes[1] != Canvas::class.java
                }.forEach { method ->
                    method.isAccessible = true
                    method.hookBeforeAfter(
                        before = { param ->
                            if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookBeforeAfter
                            selfDrawButtonDepth.set((selfDrawButtonDepth.get() ?: 0) + 1)
                            param.setObjectExtra("wetyper_selfdraw_button_scope", true)
                        },
                        after = { param ->
                            if (param.getObjectExtra("wetyper_selfdraw_button_scope") != true) return@hookBeforeAfter
                            val depth = ((selfDrawButtonDepth.get() ?: 0) - 1).coerceAtLeast(0)
                            if (depth == 0) selfDrawButtonDepth.remove() else selfDrawButtonDepth.set(depth)
                        }
                    )
                    scopedMethods++
                }
            }
            check(scopedMethods > 0) { "Failed to find self-draw button Canvas draw methods" }
            Log.i("Success: Hook self-draw button Canvas scope methods=$scopedMethods")
        }.onFailure {
            selfDrawButtonScopeHookInstalled = false
            Log.i("Failed: Hook self-draw button Canvas scope")
            Log.i(it)
        }
    }

    private fun hookTransparentKeyBackgroundDrawSkip() {
        if (transparentKeyDrawHookInstalled) return
        transparentKeyDrawHookInstalled = true
        runCatching {
            Canvas::class.java.getMethod(
                "drawRoundRect",
                RectF::class.java,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Paint::class.java
            ).hookBefore { param ->
                val paint = param.args.getOrNull(3) as? Paint ?: return@hookBefore
                if (!shouldSkipTransparentKeyShapeDraw(paint)) return@hookBefore
                param.result = null
            }
            Canvas::class.java.getMethod(
                "drawRoundRect",
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Paint::class.java
            ).hookBefore { param ->
                val paint = param.args.getOrNull(6) as? Paint ?: return@hookBefore
                if (!shouldSkipTransparentKeyShapeDraw(paint)) return@hookBefore
                param.result = null
            }
            Canvas::class.java.getMethod(
                "drawRect",
                Rect::class.java,
                Paint::class.java
            ).hookBefore { param ->
                val paint = param.args.getOrNull(1) as? Paint ?: return@hookBefore
                if (!shouldSkipTransparentKeyShapeDraw(paint)) return@hookBefore
                param.result = null
            }
            Canvas::class.java.getMethod(
                "drawRect",
                RectF::class.java,
                Paint::class.java
            ).hookBefore { param ->
                val paint = param.args.getOrNull(1) as? Paint ?: return@hookBefore
                if (!shouldSkipTransparentKeyShapeDraw(paint)) return@hookBefore
                param.result = null
            }
            Canvas::class.java.getMethod(
                "drawRect",
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Float::class.javaPrimitiveType,
                Paint::class.java
            ).hookBefore { param ->
                val paint = param.args.getOrNull(4) as? Paint ?: return@hookBefore
                if (!shouldSkipTransparentKeyShapeDraw(paint)) return@hookBefore
                param.result = null
            }
            Log.i("Success: Hook transparent key background draw skip")
        }.onFailure {
            transparentKeyDrawHookInstalled = false
            Log.i("Failed: Hook transparent key background draw skip")
            Log.i(it)
        }
    }

    private fun shouldSkipTransparentKeyShapeDraw(paint: Paint): Boolean {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return false
        if ((selfDrawButtonDepth.get() ?: 0) <= 0) return false
        if (Color.alpha(paint.color) > KEY_NEAR_TRANSPARENT_ALPHA) return false
        return paint.style == Paint.Style.FILL || paint.style == Paint.Style.FILL_AND_STROKE
    }

    private fun isFloatingPopupTextOrSymbolStack(): Boolean {
        if (floatingPopupDrawContext.get() != null || floatViewOutlineDrawScope.get() != null) return true
        return Thread.currentThread().stackTrace.any { frame ->
            val name = frame.className
            name.startsWith("com.tencent.wetype.plugin.hld.floatview.") ||
                name.startsWith("com.tencent.wetype.plugin.hld.popup.") ||
                name.contains("MoreSymbol", ignoreCase = true) ||
                name.contains("HoverSymbol", ignoreCase = true) ||
                name.contains("FloatView", ignoreCase = true)
        }
    }

    private fun shouldPreserveFloatingPopupTextColorResource(resources: Resources?, resId: Int): Boolean {
        if (resources == null || resId == 0 || !isFloatingPopupTextOrSymbolStack()) return false
        val name = runCatching { resources.getResourceEntryName(resId) }.getOrNull().orEmpty()
        return isFloatingPopupTextColorName(name)
    }

    private fun shouldPreserveFloatingPopupTextColorAttribute(
        typedArray: TypedArray,
        index: Int,
        resolvedThemeAttrs: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean {
        if (!isFloatingPopupTextOrSymbolStack()) return false
        val attrs = typedArrayAttributeCache[typedArray] ?: return false
        val attrResId = attrs.getOrNull(index) ?: return false
        if (attrResId !in resolvedThemeAttrs) return false
        return shouldPreserveFloatingPopupTextColorAttribute(typedArray.resources, attrResId)
    }

    private fun shouldPreserveFloatingPopupTextColorAttribute(resources: Resources?, attrResId: Int): Boolean {
        if (resources == null || attrResId == 0 || !isFloatingPopupTextOrSymbolStack()) return false
        val name = runCatching { resources.getResourceEntryName(attrResId) }.getOrNull().orEmpty()
        return isFloatingPopupTextColorName(name)
    }

    private fun isFloatingPopupTextColorName(name: String): Boolean {
        val normalized = name.lowercase(Locale.ROOT)
        return "text" in normalized ||
            "font" in normalized ||
            "foreground" in normalized ||
            normalized.endsWith("_fg") ||
            normalized.endsWith("_content_color")
    }

    private fun hookKeyThemeStyledAttributes(keyAttrRoles: Map<Int, KeyAttrRole>) {
        fun rememberIfNeeded(theme: Resources.Theme?, typedArray: TypedArray?, attrs: IntArray?) {
            if (theme == null || typedArray == null || attrs == null) return
            val resources = theme.resources
            if (attrs.any { attrResId -> attrResId in keyAttrRoles && isWeTypeResource(resources, attrResId) }) {
                keyTypedArrayAttributeCache[typedArray] = attrs.copyOf()
            }
        }

        runCatching {
            Resources.Theme::class.java.getMethod("obtainStyledAttributes", IntArray::class.java)
                .hookAfter { param ->
                    rememberIfNeeded(
                        param.thisObject as? Resources.Theme,
                        param.result as? TypedArray,
                        param.args.getOrNull(0) as? IntArray
                    )
                }
        }
        runCatching {
            Resources.Theme::class.java.getMethod(
                "obtainStyledAttributes",
                Int::class.javaPrimitiveType,
                IntArray::class.java
            ).hookAfter { param ->
                rememberIfNeeded(
                    param.thisObject as? Resources.Theme,
                    param.result as? TypedArray,
                    param.args.getOrNull(1) as? IntArray
                )
            }
        }
        runCatching {
            Resources.Theme::class.java.getMethod(
                "obtainStyledAttributes",
                android.util.AttributeSet::class.java,
                IntArray::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            ).hookAfter { param ->
                rememberIfNeeded(
                    param.thisObject as? Resources.Theme,
                    param.result as? TypedArray,
                    param.args.getOrNull(1) as? IntArray
                )
            }
        }
    }

    private fun hookKeyColorValueAccess(keyAttrRoles: Map<Int, KeyAttrRole>) {
        fun replacementFor(resources: Resources, resId: Int): Int? {
            if (isFloatingPopupTextOrSymbolStack()) return null
            val role = keyAttrRoles[resId] ?: return null
            if (!isWeTypeResource(resources, resId)) return null
            return resolveKeyReplacement(resources, role)
        }

        fun replacementForTypedArray(typedArray: TypedArray, index: Int): Int? {
            if (isFloatingPopupTextOrSymbolStack()) return null
            val attrs = keyTypedArrayAttributeCache[typedArray]
            val attrResId = attrs?.getOrNull(index)
            val role = attrResId?.let { keyAttrRoles[it] }
            if (role != null && isWeTypeResource(typedArray.resources, attrResId)) {
                return resolveKeyReplacement(typedArray.resources, role)
            }
            val resourceId = typedArray.getResourceId(index, 0)
            if (resourceId != 0) {
                replacementFor(typedArray.resources, resourceId)?.let { return it }
            }
            return null
        }

        Resources::class.java.getMethod("getColor", Int::class.javaPrimitiveType)
            .hookAfter { param ->
                val resources = param.thisObject as? Resources ?: return@hookAfter
                val resId = param.args.getOrNull(0) as? Int ?: return@hookAfter
                replacementFor(resources, resId)?.also { param.result = it }
            }
        Resources::class.java.getMethod(
            "getColor",
            Int::class.javaPrimitiveType,
            Resources.Theme::class.java
        ).hookAfter { param ->
            val resources = param.thisObject as? Resources ?: return@hookAfter
            val resId = param.args.getOrNull(0) as? Int ?: return@hookAfter
            replacementFor(resources, resId)?.also { param.result = it }
        }
        Resources::class.java.getMethod("getColorStateList", Int::class.javaPrimitiveType)
            .hookAfter { param ->
                val resources = param.thisObject as? Resources ?: return@hookAfter
                val resId = param.args.getOrNull(0) as? Int ?: return@hookAfter
                replacementFor(resources, resId)?.also { param.result = ColorStateList.valueOf(it) }
            }
        Resources::class.java.getMethod(
            "getColorStateList",
            Int::class.javaPrimitiveType,
            Resources.Theme::class.java
        ).hookAfter { param ->
            val resources = param.thisObject as? Resources ?: return@hookAfter
            val resId = param.args.getOrNull(0) as? Int ?: return@hookAfter
            replacementFor(resources, resId)?.also { param.result = ColorStateList.valueOf(it) }
        }
        Resources::class.java.getMethod(
            "getValue",
            Int::class.javaPrimitiveType,
            TypedValue::class.java,
            Boolean::class.javaPrimitiveType
        ).hookAfter { param ->
            val resources = param.thisObject as? Resources ?: return@hookAfter
            val resId = param.args.getOrNull(0) as? Int ?: return@hookAfter
            val outValue = param.args.getOrNull(1) as? TypedValue ?: return@hookAfter
            replacementFor(resources, resId)?.also { applyColorToTypedValue(outValue, it) }
        }
        TypedArray::class.java.getMethod(
            "getColor",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType
        ).hookAfter { param ->
            val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
            val index = param.args.getOrNull(0) as? Int ?: return@hookAfter
            replacementForTypedArray(typedArray, index)?.also { param.result = it }
        }
        TypedArray::class.java.getMethod("getColorStateList", Int::class.javaPrimitiveType)
            .hookAfter { param ->
                val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                val index = param.args.getOrNull(0) as? Int ?: return@hookAfter
                replacementForTypedArray(typedArray, index)?.also {
                    param.result = ColorStateList.valueOf(it)
                }
            }
        TypedArray::class.java.getMethod(
            "getValue",
            Int::class.javaPrimitiveType,
            TypedValue::class.java
        ).hookAfter { param ->
            if (param.result != true) return@hookAfter
            val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
            val index = param.args.getOrNull(0) as? Int ?: return@hookAfter
            val outValue = param.args.getOrNull(1) as? TypedValue ?: return@hookAfter
            replacementForTypedArray(typedArray, index)?.also { applyColorToTypedValue(outValue, it) }
        }
        TypedArray::class.java.getMethod("peekValue", Int::class.javaPrimitiveType)
            .hookAfter { param ->
                val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                val index = param.args.getOrNull(0) as? Int ?: return@hookAfter
                val outValue = param.result as? TypedValue ?: return@hookAfter
                replacementForTypedArray(typedArray, index)?.also { applyColorToTypedValue(outValue, it) }
            }
    }

    /**
     * Overrides the per-key background corner radius. The host reads [KeyData.bgCorner] (a design-unit
     * value, default 16) for every key and scales it together with the key size, so returning the
     * user's configured value here applies a uniform, size-proportional corner to all keys. Hooked on
     * the readable, serialization-stable bean class/getter rather than any obfuscated identifier.
     */
    fun hookKeyboardKeyCorner() {
        runCatching {
            val keyDataClass = loadClassOrNull(KEY_DATA_CLASS)
                ?: error("Failed to load KeyData")
            keyDataClass.getMethod("getBgCorner").hookAfter { param ->
                if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookAfter
                param.result = resolveKeyboardKeyCornerDesignRadius().toFloat()
            }
            hookAllConstructors(keyDataClass) { param ->
                if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookAllConstructors
                applyKeyboardKeyCornerField(param.thisObject)
            }
            keyDataClass.declaredMethods
                .filter { method ->
                    method.name == "setBgCorner" &&
                        method.parameterTypes.size == 1 &&
                        (method.parameterTypes[0] == Float::class.javaPrimitiveType ||
                            method.parameterTypes[0] == java.lang.Float::class.java ||
                            method.parameterTypes[0] == Int::class.javaPrimitiveType ||
                            method.parameterTypes[0] == Integer::class.java)
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookBefore { param ->
                        if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookBefore
                        val radius = resolveKeyboardKeyCornerDesignRadius()
                        param.args[0] = when (method.parameterTypes[0]) {
                            Float::class.javaPrimitiveType, java.lang.Float::class.java -> radius.toFloat()
                            else -> radius
                        }
                    }
                }
            Log.i("Success: Hook WeType keyboard key corner")
        }.onFailure {
            Log.i("Failed: Hook WeType keyboard key corner")
            Log.i(it)
        }
    }

    private fun applyKeyboardKeyCornerField(keyData: Any?) {
        keyData ?: return
        val radius = resolveKeyboardKeyCornerDesignRadius()
        findKeyDataBgCornerField(keyData.javaClass)?.let { field ->
            runCatching {
                when (field.type) {
                    Float::class.javaPrimitiveType, java.lang.Float::class.java -> field.set(keyData, radius.toFloat())
                    Int::class.javaPrimitiveType, Integer::class.java -> field.set(keyData, radius)
                }
            }
        }
    }

    private fun findKeyDataBgCornerField(clazz: Class<*>): Field? {
        return generateSequence(clazz as Class<*>?) { it.superclass }
            .flatMap { it.declaredFields.asSequence() }
            .firstOrNull { field ->
                field.name == "bgCorner" &&
                    (field.type == Float::class.javaPrimitiveType ||
                        field.type == java.lang.Float::class.java ||
                        field.type == Int::class.javaPrimitiveType ||
                        field.type == Integer::class.java)
            }
            ?.apply { isAccessible = true }
    }

    /**
     * Applies the configured key radius to the pressed-key / long-press popup background.
     * The rounded lower half that covers the key is drawn from `floatview.f`; keeping this hook
     * scoped to that class matches the host's single hard-coded corner constant.
     */
    fun hookFloatingKeyPopupCorner() {
        runCatching {
            hookFloatViewOutlineScopedPaint()
            hookFloatingKeyPopupOutlineConfig()
            hookFloatingKeyPopupDimenConfigCorner()
            hookHoverSymbolFloatViewOutlineClip()
            hookHoverSymbolSelectedItemCorner()
            hookImeButtonFloatTextAndLongPressByFeature()
            hookUpperSlidePreviewTextByFeature()
            // Match the v162 path: configure the complete text and its metrics before the host
            // creates ImeButton/floatview instances. Runtime hooks only keep long-press data synced.
            hookNineKeyFloatingTextClip()
            Log.i("Success: Hook WeType floating key popup background corner")
        }.onFailure {
            Log.i("Failed: Hook WeType floating key popup background corner")
            Log.i(it)
        }
    }

    /** FloatView-only owner scope; the Canvas hook is inert for every other drawing call. */
    private fun hookFloatViewOutlineScopedPaint() {
        val classLoader = HookEnvironment.resolveClassLoader(null)
            ?: error("Host class loader unavailable")
        val ownerClass = findShortNamedClassByFeature(
            classLoader,
            WETYPE_FLOAT_KEY_OUTLINE_CLASS.substringBeforeLast('.'),
            knownNames = listOf("com.tencent.wetype.plugin.hld.floatview.u")
        ) { clazz ->
            View::class.java.isAssignableFrom(clazz) && clazz.declaredMethods.any { method ->
                method.name == "onDraw" && method.parameterTypes.contentEquals(arrayOf(Canvas::class.java))
            }
        } ?: error("FloatView outline draw owner not found")
        val onDraw = ownerClass.getDeclaredMethod("onDraw", Canvas::class.java).apply { isAccessible = true }
        onDraw.hookBeforeAfter(
            before = { param ->
                val previous = floatViewOutlineDrawScope.get()
                param.setObjectExtra("wetyper_previous_outline_scope", previous)
                if (previous == null) {
                    val pathOwners = resolveFloatPopupPathOwners(param.thisObject)
                    floatViewOutlineDrawScope.set(FloatViewOutlineDrawScope(ownerClass.name, pathOwners))
                    param.setObjectExtra("wetyper_entered_outline_scope", true)
                }
            },
            after = { param ->
                if (param.getObjectExtra("wetyper_entered_outline_scope") == true) {
                    floatViewOutlineDrawScope.set(
                        param.getObjectExtra("wetyper_previous_outline_scope") as? FloatViewOutlineDrawScope
                    )
                }
            }
        )
        Canvas::class.java.getMethod("drawPath", Path::class.java, Paint::class.java).hookBeforeAfter(
            before = { param ->
                val scope = floatViewOutlineDrawScope.get() ?: return@hookBeforeAfter
                val path = param.args[0] as? Path ?: return@hookBeforeAfter
                val paint = param.args[1] as? Paint ?: return@hookBeforeAfter
                val bounds = RectF().also(path::computeBounds)
                val signature = FloatPopupPathOwnerPolicy.DrawSignature(
                    System.identityHashCode(path),
                    paint.color,
                    paint.style.name,
                    scope.pathOwners[System.identityHashCode(path)]
                        ?: FloatPopupPathOwnerPolicy.OwnerField.UNKNOWN
                )
                val layer = scope.owner.classify(signature)
                scope.order++
                if (floatViewOutlineDiagnosticCount < 6) {
                    floatViewOutlineDiagnosticCount++
                    Log.i(
                        "Diagnostic: FloatViewOutline host=${scope.hostClass} order=${scope.order} " +
                            "argb=${String.format("%08X", paint.color)} style=${paint.style} " +
                            "bounds=${bounds.left},${bounds.top},${bounds.right},${bounds.bottom} layer=$layer"
                    )
                }
                if (layer == FloatPopupPathOwnerPolicy.Layer.COVER) {
                    param.result = null
                    return@hookBeforeAfter
                }
                if (layer == FloatPopupPathOwnerPolicy.Layer.BODY ||
                    layer == FloatPopupPathOwnerPolicy.Layer.SELECTED_OR_STROKE
                ) {
                    val background = WeTypeSettings.resolvePopupBackgroundArgbXposed(isSystemDarkMode())
                    if (background != null) {
                        param.setObjectExtra("wetyper_outline_original_color", paint.color)
                        paint.color = background
                    }
                }
            },
            after = { param ->
                val paint = param.args.getOrNull(1) as? Paint ?: return@hookBeforeAfter
                val original = param.getObjectExtra("wetyper_outline_original_color") as? Int
                if (original != null) paint.color = original
            }
        )
        Log.i("Success: Hook FloatViewOutline scoped Path owner=${ownerClass.name}")
    }

    /**
     * Resolve only the verified c/d/e Path fields on the concrete FloatView owner hierarchy.
     * Unknown layouts deliberately remain UNKNOWN: they are logged but never recolored or skipped.
     */
    private fun resolveFloatPopupPathOwners(owner: Any?): Map<Int, FloatPopupPathOwnerPolicy.OwnerField> {
        if (owner == null) return emptyMap()
        val result = mutableMapOf<Int, FloatPopupPathOwnerPolicy.OwnerField>()
        var clazz: Class<*>? = owner.javaClass
        while (clazz != null && View::class.java.isAssignableFrom(clazz)) {
            clazz.declaredFields.forEach { field ->
                val role = when (field.name) {
                    "c" -> FloatPopupPathOwnerPolicy.OwnerField.C_BODY
                    "d" -> FloatPopupPathOwnerPolicy.OwnerField.D_COVER
                    "e" -> FloatPopupPathOwnerPolicy.OwnerField.E_SELECTED
                    else -> null
                } ?: return@forEach
                if (!Path::class.java.isAssignableFrom(field.type)) return@forEach
                runCatching {
                    field.isAccessible = true
                    (field.get(owner) as? Path)?.let { result[System.identityHashCode(it)] = role }
                }
            }
            clazz = clazz.superclass
        }
        return result
    }

    private fun hookImeButtonFloatTextAndLongPressByFeature() {
        runCatching {
            val classLoader = HookEnvironment.resolveClassLoader(null)
                ?: error("Host class loader unavailable")
            val buttonClass = findShortNamedClassByFeature(
                classLoader,
                WETYPE_KEYBOARD_SELFDRAW_PREFIX.removeSuffix("."),
                knownNames = listOf(
                    "${WETYPE_KEYBOARD_SELFDRAW_PREFIX}j",
                    "${WETYPE_KEYBOARD_SELFDRAW_PREFIX}a",
                    "${WETYPE_KEYBOARD_SELFDRAW_PREFIX}b"
                )
            ) { clazz ->
                !Modifier.isAbstract(clazz.modifiers) &&
                    clazz.declaredMethods.count {
                        it.parameterTypes.isEmpty() && it.returnType == String::class.java
                    } >= 2 &&
                    clazz.declaredMethods.any {
                        it.parameterTypes.contentEquals(arrayOf(String::class.java)) &&
                            it.returnType == Void.TYPE
                    }
            } ?: error("ImeButton feature class not found")

            val stringGetters = buttonClass.declaredMethods.filter {
                !Modifier.isStatic(it.modifiers) && it.parameterTypes.isEmpty() &&
                    it.returnType == String::class.java
            }.onEach { it.isAccessible = true }
            val mainGetter = buttonClass.declaredMethods.firstOrNull {
                it.name == "R" || it.name == "getMainText"
            }?.apply { isAccessible = true } ?: stringGetters.first()
            val keyGetter = buttonClass.declaredMethods.firstOrNull {
                it.name == "K" || it.name == "getKeyId" || it.name == "getId"
            }?.apply { isAccessible = true }
            val floatGetter = buttonClass.declaredMethods.firstOrNull {
                it.name == "v" || it.name == "getFloatText"
            }?.apply { isAccessible = true }
                ?: stringGetters.firstOrNull { it != mainGetter }
                ?: error("ImeButton floatText getter not found")
            val floatSetter = buttonClass.declaredMethods.firstOrNull {
                it.name == "H0" || it.name == "setFloatText"
            }?.apply { isAccessible = true }
                ?: buttonClass.declaredMethods.firstOrNull {
                    !Modifier.isStatic(it.modifiers) &&
                        it.parameterTypes.contentEquals(arrayOf(String::class.java)) &&
                        it.returnType == Void.TYPE
                }?.apply { isAccessible = true }
                ?: error("ImeButton floatText setter not found")
            val floatField = buttonClass.declaredFields.firstOrNull {
                it.type == String::class.java && (it.name == "v" || it.name.equals("floatText", true))
            }?.apply { isAccessible = true }

            fun rawKeyId(button: Any): String? = keyGetter?.let { getter ->
                runCatching { getter.invoke(button) as? String }.getOrNull()
            }?.let(::normalizeHostConfiguredKeyId)

            fun mainText(button: Any): String? {
                val currentKeyId = rawKeyId(button)
                val cached = imeButtonMainTextCache[button]
                if (currentKeyId != null && cached?.keyId == currentKeyId) return cached.text
                return runCatching { mainGetter.invoke(button) as? String }.getOrNull()?.also {
                    imeButtonMainTextCache[button] = ImeButtonMainTextSnapshot(currentKeyId, it)
                }
            }

            fun keyId(button: Any): String? {
                val raw = rawKeyId(button)
                val main = mainText(button)
                val className = button.javaClass.name
                // Emoji/function keys can transiently share the number drawer's text fields while
                // the host rebinds layouts. Never infer a numeric key from "123" when the concrete
                // identity says emoji; keep it outside every number-key label replacement path.
                if (EmojiKeyIdentityPolicy.isEmoji(null, raw, className) ||
                    EmojiKeyIdentityPolicy.isEmoji(null, main, className)
                ) return null
                return raw
                    ?: main?.let(::configuredKeyIdForMainText)
            }

            fun keyboardClass(button: Any): String? =
                runCatching { button.javaClass.getMethod("B").invoke(button)?.javaClass?.name }.getOrNull()

            fun cachedFloatText(button: Any, keyId: String): String? {
                val cached = imeButtonFloatTextCache[button] ?: return null
                if (cached.keyId == keyId) return cached.text
                imeButtonFloatTextCache.remove(button)
                return null
            }

            floatSetter.hookBeforeAfter(
                before = { param ->
                    val button = param.thisObject ?: return@hookBeforeAfter
                    val original = param.args.firstOrNull() as? String ?: return@hookBeforeAfter
                    val keyId = keyId(button) ?: return@hookBeforeAfter
                    if (original.isNotEmpty()) {
                        originalFloatTextsByKey[keyId] =
                            originalFloatTextsByKey[keyId].orEmpty() + original
                    }
                    val custom = ModernActionSettings.upBubbleTextInScope(keyId, keyboardClass(button), "ime-button-set", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId))
                    if (custom == null) {
                        imeButtonFloatTextCache.remove(button)
                        return@hookBeforeAfter
                    }
                    imeButtonFloatTextCache[button] = ImeButtonFloatTextSnapshot(keyId, custom)
                    param.args[0] = custom
                    if (floatField != null) runCatching { floatField.set(button, custom) }
                    if (!imeButtonFloatTextSyncLogged) {
                        imeButtonFloatTextSyncLogged = true
                        Log.i("Success: Sync complete ImeButton setFloatText before bind key=$keyId original=$original custom=$custom")
                    }
                },
                after = { param ->
                    val button = param.thisObject ?: return@hookBeforeAfter
                    val keyId = keyId(button) ?: return@hookBeforeAfter
                    val custom = cachedFloatText(button, keyId) ?: return@hookBeforeAfter
                    if (floatField != null) runCatching { floatField.set(button, custom) }
                }
            )
            floatGetter.hookAfter { param ->
                val button = param.thisObject ?: return@hookAfter
                val keyId = keyId(button) ?: return@hookAfter
                val custom = cachedFloatText(button, keyId)
                    ?: ModernActionSettings.upBubbleTextInScope(keyId, keyboardClass(button), "ime-button-get", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId))?.also {
                        imeButtonFloatTextCache[button] = ImeButtonFloatTextSnapshot(keyId, it)
                    }
                if (custom == null) {
                    imeButtonFloatTextCache.remove(button)
                    return@hookAfter
                }
                param.result = custom
            }

            hookMoreSymbolUtilByFeature(classLoader, buttonClass, ::mainText, ::keyId)
            Log.i(
                "Success: Hook ImeButton floatText class=${buttonClass.name} " +
                    "id=${keyGetter?.name ?: "none"} main=${mainGetter.name} set=${floatSetter.name} get=${floatGetter.name} " +
                    "field=${floatField?.name ?: "none"}"
            )
        }.onFailure {
            Log.i("Failed: Hook ImeButton floatText and long press by feature")
            Log.i(it)
        }
    }

    private fun hookMoreSymbolUtilByFeature(
        classLoader: ClassLoader,
        buttonClass: Class<*>,
        mainTextForButton: (Any) -> String?,
        keyIdForButton: (Any) -> String?
    ) {
        val utilClass = findShortNamedClassByFeature(
            classLoader,
            "com.tencent.wetype.plugin.hld.utils",
            knownNames = listOf(
                "com.tencent.wetype.plugin.hld.utils.j0",
                "com.tencent.wetype.plugin.hld.utils.a",
                "com.tencent.wetype.plugin.hld.utils.b"
            )
        ) { clazz ->
            !Modifier.isAbstract(clazz.modifiers) &&
                clazz.declaredFields.any { Modifier.isStatic(it.modifiers) && it.type == clazz } &&
                clazz.declaredMethods.count { method ->
                    method.returnType == java.util.List::class.java &&
                        method.parameterCount == 1 &&
                        method.parameterTypes.firstOrNull()?.let { parameter ->
                            parameter.isAssignableFrom(buttonClass) || buttonClass.isAssignableFrom(parameter)
                        } == true
                } >= 2
        } ?: error("MoreSymbolUtil feature class not found")
        val utilSingleton = utilClass.declaredFields.firstOrNull {
            Modifier.isStatic(it.modifiers) && it.type == utilClass
        }?.apply { isAccessible = true }?.get(null)
        val listMethods = utilClass.declaredMethods.filter { method ->
            !Modifier.isStatic(method.modifiers) &&
                method.returnType == java.util.List::class.java &&
                method.parameterCount == 1 &&
                method.parameterTypes.firstOrNull()?.let { parameter ->
                    parameter.isAssignableFrom(buttonClass) || buttonClass.isAssignableFrom(parameter)
                } == true
        }.onEach { it.isAccessible = true }
        check(listMethods.isNotEmpty()) { "MoreSymbolUtil list methods not found" }

        val symbolClass = findShortNamedClassByFeature(
            classLoader,
            "com.tencent.wetype.plugin.hld.floatview",
            knownNames = listOf(
                "com.tencent.wetype.plugin.hld.floatview.C",
                "com.tencent.wetype.plugin.hld.floatview.a",
                "com.tencent.wetype.plugin.hld.floatview.b"
            )
        ) { clazz ->
            !Modifier.isAbstract(clazz.modifiers) &&
                clazz.declaredConstructors.any { it.parameterCount == 8 || it.parameterCount == 10 } &&
                clazz.declaredFields.any { it.type == String::class.java }
        } ?: error("SymbolFloatData feature class not found")
        val constructor = symbolClass.declaredConstructors.firstOrNull { it.parameterCount == 8 }
            ?: symbolClass.declaredConstructors.first { it.parameterCount == 10 }
        constructor.isAccessible = true
        val instanceFields = symbolClass.declaredFields
            .filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }
            .onEach { it.isAccessible = true }
        val stringFields = instanceFields.filter { it.type == String::class.java }
        val textField = stringFields.firstOrNull()
            ?: error("SymbolFloatData text field not found")
        fun symbolText(item: Any): String? = runCatching { textField.get(item) as? String }.getOrNull()
        fun fieldString(item: Any?, index: Int, fallback: String): String =
            item?.let { runCatching { stringFields.getOrNull(index)?.get(it) as? String }.getOrNull() }
                ?: fallback
        fun newSymbolData(symbol: String, template: Any?, mainText: String): Any {
            val oriText = fieldString(template, 1, mainText)
            return if (constructor.parameterCount == 8) {
                constructor.newInstance(
                    symbol, oriText, false, "",
                    -1, false, false, null
                )
            } else {
                constructor.newInstance(
                    symbol, oriText, false, "",
                    -1, false, false, null, 252, null
                )
            }
        }
        val highlightSet = runCatching {
            val method = utilClass.declaredMethods.firstOrNull {
                it.parameterCount == 0 && it.returnType == java.util.HashSet::class.java
            }?.apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            method?.invoke(utilSingleton) as? HashSet<String>
        }.getOrNull()
        val highlightMethods = utilClass.declaredMethods.filter { method ->
            !Modifier.isStatic(method.modifiers) &&
                method.returnType == Int::class.javaPrimitiveType &&
                method.parameterCount == 1 &&
                java.util.List::class.java.isAssignableFrom(method.parameterTypes.first())
        }.onEach { it.isAccessible = true }
        hookMoreSymbolHighlightIndex(highlightMethods)
        fun hostHighlights(originalList: List<*>): Map<String, Int> {
            val owner = utilSingleton ?: return emptyMap()
            return highlightMethods.mapNotNull { method ->
                val value = runCatching { (method.invoke(owner, originalList) as? Number)?.toInt() }
                    .getOrNull()
                value?.let { method.name to it }
            }.toMap()
        }

        listMethods.forEach { method ->
            method.hookAfter { param ->
                val button = param.args.firstOrNull() ?: return@hookAfter
                val originalList = param.result as? List<*> ?: return@hookAfter
                val mainText = mainTextForButton(button) ?: return@hookAfter
                val keyId = keyIdForButton(button) ?: configuredKeyIdForMainText(mainText) ?: return@hookAfter
                val customLongPress = ModernActionSettings.longPressSymbols(keyId)
                if (!customLongPress.isNullOrEmpty()) {
                    val plan = LongPressSymbolReplacementPolicy.plan(
                        keyId = keyId,
                        originalCount = originalList.size,
                        customSymbols = customLongPress,
                        originalHighlightByMethod = hostHighlights(originalList)
                    )
                    val replacement = ArrayList<Any>(plan.symbols.size)
                    plan.symbols.forEachIndexed { index, symbol ->
                        val template = plan.templateIndexFor(index)?.let(originalList::getOrNull)
                        replacement += newSymbolData(symbol, template, mainText)
                    }
                    if (plan.highlightByMethod.isNotEmpty()) {
                        desiredMoreSymbolHighlightByList[replacement] = plan.highlightByMethod
                    }
                    // Do not mutate the host's global highLightSymbol set, dimen config, anchor,
                    // gravity, layout direction, connect-anchor, or order state. The replacement
                    // list is the only custom object we hand back to the host pipeline.
                    param.result = replacement
                    if (!moreSymbolListSyncLogged) {
                        moreSymbolListSyncLogged = true
                        Log.i(
                            "Success: Replace MoreSymbol long press data-only key=$keyId method=${method.name} " +
                                "symbols=${plan.symbols.joinToString()} preservedHighlight=${plan.highlightByMethod}"
                        )
                    }
                    return@hookAfter
                }

                val custom = ModernActionSettings.upBubbleTextInScope(keyId, "float-runtime", "float-runtime", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)) ?: return@hookAfter
                val knownOriginals = originalFloatTextsByKey[keyId].orEmpty()
                if (custom in knownOriginals) return@hookAfter
                val modified = originalList.toMutableList()
                val originalHighlights = hostHighlights(originalList)
                val candidateIndexes = modified.indices.filter { index ->
                    val item = modified[index] ?: return@filter false
                    val text = symbolText(item) ?: return@filter false
                    text in knownOriginals
                }
                val replacementIndex = candidateIndexes.firstOrNull()
                    ?: modified.indices.firstOrNull { index ->
                        val item = modified[index] ?: return@firstOrNull false
                        val text = symbolText(item) ?: return@firstOrNull false
                        highlightSet?.contains(text) == true
                    }
                    ?: return@hookAfter
                val previousItem = modified[replacementIndex] ?: return@hookAfter
                val previousText = symbolText(previousItem).orEmpty()
                modified[replacementIndex] = newSymbolData(custom, previousItem, mainText)
                val highlightByMethod = LongPressSymbolReplacementPolicy.mappedHighlightByMethod(
                    originalHighlightByMethod = originalHighlights,
                    replacementCount = modified.size
                )
                if (highlightByMethod.isNotEmpty()) {
                    desiredMoreSymbolHighlightByList[modified] = highlightByMethod
                }
                param.result = modified
                if (!moreSymbolListSyncLogged) {
                    moreSymbolListSyncLogged = true
                    Log.i(
                        "Success: Sync MoreSymbol default selection data-only key=$keyId " +
                            "method=${method.name} original=$previousText custom=$custom index=$replacementIndex " +
                            "preservedHighlight=$highlightByMethod"
                    )
                }
            }
        }
        Log.i(
            "Success: Hook MoreSymbolUtil class=${utilClass.name} methods=${listMethods.joinToString { it.name }} " +
                "item=${symbolClass.name} highlightMethods=${highlightMethods.joinToString { it.name }}"
        )
    }

    private fun hookMoreSymbolHighlightIndex(highlightMethods: List<Method>) {
        highlightMethods.forEach { method ->
            method.hookAfter { param ->
                val list = param.args.firstOrNull() ?: return@hookAfter
                val desired = desiredMoreSymbolHighlightByList[list] ?: return@hookAfter
                desired[method.name]?.let { param.result = it }
            }
        }
    }

    private fun normalizeHostConfiguredKeyId(value: String): String? = when {
        value == "abc" -> "S7_key_abc"
        value == "S7_key_6" -> "S7_key_star"
        value == "S7_key_7" -> "S7_key_symbol"
        value == "S7_key_8" -> "S7_key_comma"
        value.startsWith("S7_key_") -> normalizeConfiguredKeyId(value)
        else -> normalizeConfiguredKeyId(value)
    }

    private fun configuredKeyIdForMainText(mainText: String): String? {
        val value = mainText.trim()
        if (value.length == 1 && value[0].isLetter()) {
            return "S2_key_${value.lowercase()}"
        }
        return when (value) {
            "一" -> "S7_key_1"
            "丨" -> "S7_key_2"
            "丿" -> "S7_key_3"
            "丶" -> "S7_key_4"
            "乛", "ㄥ" -> "S7_key_5"
            "DEF" -> "S1_key_3"
            "GHI" -> "S1_key_4"
            "JKL" -> "S1_key_5"
            "MNO" -> "S1_key_6"
            "PQRS" -> "S1_key_7"
            "TUV" -> "S1_key_8"
            "WXYZ" -> "S1_key_9"
            "*" -> "S7_key_star"
            "@#" -> "S7_key_symbol"
            "，", "," -> "S7_key_comma"
            "ABC", "abc" -> "S7_key_abc"
            else -> value.toIntOrNull()?.takeIf { it in 1..9 }?.let { "S1_key_$it" }
        }
    }

    private fun findShortNamedClassByFeature(
        classLoader: ClassLoader,
        packagePrefix: String,
        knownNames: List<String>,
        feature: (Class<*>) -> Boolean
    ): Class<*>? {
        knownNames.forEach { name ->
            loadClassOrNull(name, classLoader)?.takeIf(feature)?.let { return it }
        }
        val chars = ('a'..'z').map(Char::toString) + ('0'..'9').map(Char::toString)
        val names = sequence {
            chars.forEach { yield(it) }
            chars.forEach { first -> chars.forEach { second -> yield(first + second) } }
        }
        names.forEach { shortName ->
            loadClassOrNull("$packagePrefix.$shortName", classLoader)?.takeIf(feature)?.let { return it }
        }
        return null
    }

    private fun normalizeConfiguredKeyId(value: String): String? {
        if (value == "abc") return "S7_key_abc"
        if (value == "S7_key_6") return "S7_key_star"
        if (value == "S7_key_7") return "S7_key_symbol"
        if (value == "S7_key_8") return "S7_key_comma"
        if (value.startsWith("S2_key_") || value.startsWith("S3_key_") || value.startsWith("S1_key_") ||
            value.startsWith("S7_key_")
        ) return value
        if (value.startsWith("S9_key_")) return value.replaceFirst("S9_key_", "S2_key_")
        if (value.startsWith("S17_key_")) return value.replaceFirst("S17_key_", "S2_key_")
        return null
    }

    private fun hookFloatviewRuntimeBindingByFeature() {
        runCatching {
            val owners = listOfNotNull(
                loadClassOrNull(WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS),
                loadClassOrNull(WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS)
            ).distinctBy { it.name }
            val methods = owners.flatMap { owner -> owner.declaredMethods.asList() }
                .filter { method ->
                    !Modifier.isStatic(method.modifiers) &&
                        !Modifier.isAbstract(method.modifiers) &&
                        !Modifier.isNative(method.modifiers) &&
                        method.parameterTypes.size <= 5
                }
                .distinctBy { it.declaringClass.name + "#" + it.toGenericString() }
            methods.forEach { method ->
                method.isAccessible = true
                method.hookBeforeAfter(
                    before = { param ->
                        val keyId = ModernSwipeHooks.currentDownKeyIdForDiagnostics()
                            ?: return@hookBeforeAfter
                        if (floatviewMethodDiagnosticCount >= 32) return@hookBeforeAfter
                        val signature = method.declaringClass.name + "#" + method.toGenericString()
                        if (!floatviewMethodDiagnosticSignatures.add(signature)) return@hookBeforeAfter
                        floatviewMethodDiagnosticCount++
                        val args = param.args.joinToString(limit = 6) { summarizeDiagnosticValue(it) }
                        val fields = param.thisObject?.let(::summarizeDiagnosticFields)?.take(1_600).orEmpty()
                        Log.i(
                            "Diagnostic: Floatview runtime call key=$keyId " +
                                "method=${method.declaringClass.name}#${method.name} args=$args fields=$fields"
                        )
                    },
                    after = {}
                )
            }
            Log.i("Success: Hook floatview runtime binding diagnostics count=${methods.size}")
        }.onFailure {
            Log.i("Failed: Hook floatview runtime binding diagnostics")
            Log.i(it)
        }
    }

    private fun summarizeDiagnosticValue(value: Any?): String = when (value) {
        null -> "null"
        is String -> "String(${value.take(120)})"
        is CharSequence -> "CharSequence(${value.toString().take(120)})"
        is Collection<*> -> "${value.javaClass.simpleName}(size=${value.size},first=${value.firstOrNull()?.toString()?.take(100)})"
        is Array<*> -> "Array(size=${value.size},first=${value.firstOrNull()?.toString()?.take(100)})"
        is IntArray -> "IntArray(size=${value.size},first=${value.firstOrNull()})"
        is Boolean, is Number, is Enum<*> -> value.toString()
        is View -> "View(${value.javaClass.name},id=${value.id},size=${value.width}x${value.height})"
        else -> value.javaClass.name + "{" + summarizeDiagnosticFields(value).take(700) + "}"
    }

    private fun hookHoverSymbolSelectedItemCorner() {
        runCatching {
            val candidates = resolveHoverSymbolSelectionMethods()
            check(candidates.isNotEmpty()) { "HoverSymbol feature method not found" }
            candidates.forEach { candidate ->
                candidate.method.hookBeforeAfter(
                    before = { param ->
                        if (param.args.getOrNull(2) == true) {
                            param.args.getOrNull(0)?.let { syncHoverSymbolHolderData(it, candidate.viewGetter) }
                        }
                    },
                    after = { param ->
                        if (param.args.getOrNull(2) != true) return@hookBeforeAfter
                        val holder = param.args.getOrNull(0) ?: return@hookBeforeAfter
                        val itemView = runCatching { candidate.viewGetter.invoke(holder) as? View }.getOrNull()
                            ?: return@hookBeforeAfter
                        logHoverSymbolDiagnostic(param.thisObject, holder, itemView, param.args.getOrNull(1))
                        val custom = syncHoverSymbolSelectedText(itemView)
                        val radius = resolveFloatingKeyPopupBottomCornerPx()
                            .coerceAtMost(itemView.height.takeIf { it > 0 }?.div(2f) ?: Float.MAX_VALUE)
                        val previousStyle = hoverSymbolSelectedStyleCache[itemView]
                        if (previousStyle?.text == custom && previousStyle?.radius == radius && itemView.clipToOutline) {
                            return@hookBeforeAfter
                        }
                        val drawable = itemView.background?.current ?: itemView.background
                        (drawable as? GradientDrawable)?.cornerRadius = radius
                        itemView.clipToOutline = true
                        hoverSymbolSelectedStyleCache[itemView] = HoverSymbolSelectedStyle(custom.orEmpty(), radius)
                        itemView.invalidateOutline()
                        itemView.invalidate()
                    }
                )
            }
            val methodNames = candidates.joinToString { candidate ->
                candidate.method.declaringClass.simpleName + "#" + candidate.method.name
            }
            Log.i(
                "Success: Hook HoverSymbol selection by feature count=${candidates.size} " +
                    "methods=$methodNames"
            )
        }.onFailure {
            Log.i("Failed: Hook HoverSymbol selection by feature")
            Log.i(it)
        }
    }

    private data class HoverSymbolSelectionCandidate(
        val method: Method,
        val viewGetter: Method
    )

    private fun resolveHoverSymbolSelectionMethods(): List<HoverSymbolSelectionCandidate> {
        val classNames = linkedSetOf<String>()
        val appInfo = runCatching {
            val activityThread = Class.forName("android.app.ActivityThread")
            val application = activityThread.getMethod("currentApplication").invoke(null) as? android.app.Application
            application?.applicationInfo
        }.getOrNull()
        val paths = buildList {
            appInfo?.sourceDir?.let(::add)
            appInfo?.splitSourceDirs?.let(::addAll)
        }
        paths.forEach { path ->
            runCatching {
                val dex = DexFile(path)
                try {
                    val entries = dex.entries()
                    while (entries.hasMoreElements()) {
                        val name = entries.nextElement()
                        if (name.startsWith("com.tencent.wetype.plugin.hld.floatview.")) classNames += name
                    }
                } finally {
                    runCatching { dex.close() }
                }
            }
        }
        classNames += WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS
        classNames += WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS

        return classNames.mapNotNull { loadClassOrNull(it) }
            .flatMap { owner ->
                owner.declaredMethods.mapNotNull { method ->
                    val params = method.parameterTypes
                    if (Modifier.isStatic(method.modifiers) || method.returnType != Void.TYPE ||
                        params.size != 3 || params[1] != Int::class.javaPrimitiveType ||
                        params[2] != Boolean::class.javaPrimitiveType || params[0].isPrimitive
                    ) return@mapNotNull null
                    val getter = (params[0].methods.asSequence() + params[0].declaredMethods.asSequence())
                        .firstOrNull { candidate ->
                            !Modifier.isStatic(candidate.modifiers) &&
                                candidate.parameterTypes.isEmpty() &&
                                View::class.java.isAssignableFrom(candidate.returnType)
                        } ?: return@mapNotNull null
                    method.isAccessible = true
                    getter.isAccessible = true
                    HoverSymbolSelectionCandidate(method, getter)
                }
            }
            .distinctBy { it.method.declaringClass.name + "#" + it.method.toGenericString() }
    }

    private fun syncHoverSymbolHolderData(holder: Any, viewGetter: Method) {
        val keyId = ModernSwipeHooks.currentDownKeyIdForDiagnostics() ?: return
        val custom = ModernActionSettings.upBubbleTextInScope(keyId, "hover-symbol", "hover-holder", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)).orEmpty()
        if (custom.isEmpty()) return
        val itemView = runCatching { viewGetter.invoke(holder) as? View }.getOrNull()
        val visibleText = itemView?.let { collectViewText(it, 0).firstOrNull() }
        var clazz: Class<*>? = holder.javaClass
        while (clazz != null) {
            clazz.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers) || field.type != String::class.java) return@forEach
                runCatching {
                    field.isAccessible = true
                    val current = field.get(holder) as? String
                    if (!current.isNullOrEmpty() && current.length <= 4 &&
                        (visibleText == null || current == visibleText)
                    ) field.set(holder, custom)
                }
            }
            clazz = clazz.superclass
        }
    }

    private fun logHoverSymbolDiagnostic(hover: Any?, holder: Any, itemView: View, index: Any?) {
        if (hoverSymbolDiagnosticLogged) return
        hoverSymbolDiagnosticLogged = true
        val activeKey = ModernSwipeHooks.currentDownKeyIdForDiagnostics()
        val itemText = collectViewText(itemView, 0).joinToString("|").take(300)
        val holderFields = summarizeDiagnosticFields(holder).take(700)
        val hoverFields = hover?.let(::summarizeDiagnosticFields)?.take(1_000).orEmpty()
        Log.i(
            "Diagnostic: HoverSymbol selected activeKey=$activeKey index=$index " +
                "itemClass=${itemView.javaClass.name} itemText=$itemText " +
                "holderFields=$holderFields hoverFields=$hoverFields"
        )
    }

    private fun syncHoverSymbolSelectedText(itemView: View): String? {
        val keyId = ModernSwipeHooks.currentDownKeyIdForDiagnostics() ?: return null
        val custom = ModernActionSettings.upBubbleTextInScope(keyId, "hover-symbol", "hover-holder", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)).orEmpty()
        if (custom.isEmpty()) return null
        val textViews = collectTextViews(itemView, 0)
        val target = textViews.firstOrNull { !it.text.isNullOrEmpty() && it.text.length <= 4 }
            ?: textViews.firstOrNull()
            ?: return custom
        rememberAndRestoreFloatingPopupTextColor(target)
        if (target.text?.toString() == custom) return custom
        target.text = custom
        fitFloatingPopupText(target, custom, keyId)
        if (!hoverSymbolTextSyncLogged) {
            hoverSymbolTextSyncLogged = true
            Log.i("Success: Sync HoverSymbol selected text key=$keyId value=$custom")
        }
        return custom
    }

    private fun hookFloatingPopupDrawTextByFeature() {
        runCatching {
            val drawMethod = View::class.java.getDeclaredMethod("draw", Canvas::class.java)
                .apply { isAccessible = true }
            drawMethod.hookBeforeAfter(
                before = { param ->
                    val view = param.thisObject as? View ?: return@hookBeforeAfter
                    val previous = floatingPopupDrawContext.get()
                    if (!hasFloatViewAncestor(view)) return@hookBeforeAfter
                    val keyId = previous?.keyId
                        ?: ModernSwipeHooks.currentDownKeyIdForDiagnostics()
                        ?: return@hookBeforeAfter
                    param.setObjectExtra("previousFloatDrawContext", previous)
                    param.setObjectExtra("enteredFloatDrawContext", true)
                    floatingPopupDrawContext.set(
                        FloatingPopupDrawContext(
                            keyId = keyId,
                            depth = (previous?.depth ?: 0) + 1,
                            state = previous?.state ?: FloatingPopupDrawState(),
                            bounds = previous?.bounds ?: RectF(
                                0f,
                                0f,
                                view.width.toFloat(),
                                view.height.toFloat()
                            ).takeIf { it.width() > 1f && it.height() > 1f }
                        )
                    )
                },
                after = { param ->
                    if (param.getObjectExtra("enteredFloatDrawContext") == true) {
                        floatingPopupDrawContext.set(
                            param.getObjectExtra("previousFloatDrawContext") as? FloatingPopupDrawContext
                        )
                    }
                }
            )

            val drawTextMethods = Canvas::class.java.declaredMethods.filter { method ->
                (method.name == "drawText" || method.name == "drawTextRun") &&
                    method.parameterTypes.any {
                        it == String::class.java ||
                            CharSequence::class.java.isAssignableFrom(it) ||
                            it == CharArray::class.java
                    } &&
                    method.parameterTypes.lastOrNull() == Paint::class.java
            }
            drawTextMethods.forEach { method ->
                method.isAccessible = true
                method.hookBeforeAfter(
                    before = { param ->
                        val context = floatingPopupDrawContext.get() ?: return@hookBeforeAfter
                        if (!QwertyUpSymbolScopePolicy.isQwertyMainLetterKey(context.keyId)) return@hookBeforeAfter
                        val custom = ModernActionSettings.upBubbleTextInScope(context.keyId, "floating-popup", "floating-draw", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(context.keyId)) ?: return@hookBeforeAfter
                        if (custom.length < 2) return@hookBeforeAfter
                        val textIndex = param.args.indexOfFirst {
                            it is String || it is CharSequence || it is CharArray
                        }
                        if (textIndex < 0) return@hookBeforeAfter
                        val source = when (val value = param.args[textIndex]) {
                            is CharArray -> String(value)
                            else -> value.toString()
                        }
                        val range = resolveCanvasTextRange(method, param.args, textIndex, source.length)
                        val original = source.substring(range.first, range.last + 1)
                        val knownDefaults = originalFloatTextsByKey[context.keyId].orEmpty()
                        val isCustomFragment = original.isNotEmpty() &&
                            original.length < custom.length && custom.contains(original)
                        val shouldReplace = original in knownDefaults || isCustomFragment
                        if (original == custom) {
                            context.state.fullTextDrawn = true
                        } else if (!shouldReplace) {
                            return@hookBeforeAfter
                        } else if (context.state.fullTextDrawn) {
                            return@hookBeforeAfter
                        } else {
                            replaceCanvasTextArgs(method, param.args, textIndex, custom)
                            context.state.fullTextDrawn = true
                        }
                        val paint = param.args.lastOrNull() as? Paint
                        if (paint != null) {
                            val originalPopupTextSize = paint.textSize.coerceAtLeast(1f)
                            val fitPaintTextSize = originalPopupTextSize
                            val availableWidth = context.bounds?.width()?.times(0.88f)
                                ?: popupTextAvailableWidth(context.keyId, fitPaintTextSize)
                            applyClampedCanvasTextOffset(
                                method,
                                param.args,
                                paint,
                                custom,
                                availableWidth,
                                context.bounds?.height()
                            )
                        }
                        if (!floatingPopupCanvasDiagnosticLogged) {
                            floatingPopupCanvasDiagnosticLogged = true
                            Log.i(
                                "Success: Sync floatview draw text key=${context.keyId} " +
                                    "original=$original custom=$custom method=${method.toGenericString()}"
                            )
                        }
                    },
                    after = {}
                )
            }
            Log.i("Success: Hook scoped floatview text draw methods count=${drawTextMethods.size}")
        }.onFailure {
            Log.i("Failed: Hook scoped floatview drawText methods")
            Log.i(it)
        }
    }

    private fun applyClampedCanvasTextOffset(
        method: Method,
        args: Array<Any?>,
        paint: Paint,
        text: String,
        availableWidth: Float,
        availableHeight: Float?
    ) {
        val floatIndexes = method.parameterTypes.indices.filter { index ->
            method.parameterTypes[index] == Float::class.javaPrimitiveType
        }
        if (floatIndexes.size < 2) return
        val xIndex = floatIndexes[floatIndexes.size - 2]
        val yIndex = floatIndexes.last()
        val density = Resources.getSystem().displayMetrics.density
        val maxX = ((availableWidth - paint.measureText(text)) / 2f).coerceAtLeast(0f)
        val textHeight = paint.fontMetrics.descent - paint.fontMetrics.ascent
        val maxY = availableHeight?.let { ((it - textHeight) / 2f).coerceAtLeast(0f) }
            ?: (paint.textSize * 0.6f)
        val keyId = floatingPopupDrawContext.get()?.keyId
        if (!ModernActionSettings.hasModuleCustomUpLabel(keyId)) return
        val offsetX = (ModernActionSettings.upLabelOffsetX(keyId) * density).coerceIn(-maxX, maxX)
        val offsetY = (ModernActionSettings.upLabelOffsetY(keyId) * density).coerceIn(-maxY, maxY)
        args[xIndex] = (args[xIndex] as? Float ?: return) + offsetX
        args[yIndex] = (args[yIndex] as? Float ?: return) + offsetY
    }

    private fun popupTextAvailableWidth(keyId: String, baselinePx: Float): Float {
        val multiplier = when {
            keyId.startsWith("S1_") || keyId.startsWith("S7_") -> 4.6f
            else -> 2.8f
        }
        return baselinePx * multiplier
    }

    private fun resolveCanvasTextRange(
        method: Method,
        args: Array<Any?>,
        textIndex: Int,
        sourceLength: Int
    ): IntRange {
        if (sourceLength <= 0) return IntRange.EMPTY
        val ints = method.parameterTypes.indices
            .filter { it > textIndex && method.parameterTypes[it] == Int::class.javaPrimitiveType }
        if (ints.size < 2) return 0 until sourceLength
        val start = (args[ints[0]] as? Int ?: 0).coerceIn(0, sourceLength)
        val second = args[ints[1]] as? Int ?: sourceLength
        val endExclusive = if (method.parameterTypes[textIndex] == CharArray::class.java && method.name == "drawText") {
            (start + second).coerceIn(start, sourceLength)
        } else {
            second.coerceIn(start, sourceLength)
        }
        return if (start < endExclusive) start until endExclusive else 0 until sourceLength
    }

    private fun replaceCanvasTextArgs(
        method: Method,
        args: Array<Any?>,
        textIndex: Int,
        custom: String
    ) {
        args[textIndex] = if (method.parameterTypes[textIndex] == CharArray::class.java) {
            custom.toCharArray()
        } else {
            custom
        }
        val ints = method.parameterTypes.indices
            .filter { it > textIndex && method.parameterTypes[it] == Int::class.javaPrimitiveType }
        if (ints.size < 2) return
        args[ints[0]] = 0
        args[ints[1]] = custom.length
        if (method.name == "drawTextRun" && ints.size >= 4) {
            args[ints[2]] = 0
            args[ints[3]] = custom.length
        }
    }

    private fun hasFloatViewAncestor(view: View): Boolean {
        var current: View? = view
        repeat(12) {
            val candidate = current ?: return false
            if (candidate.javaClass.name.startsWith("com.tencent.wetype.plugin.hld.floatview.")) {
                return true
            }
            current = candidate.parent as? View
        }
        return false
    }

    private fun hookUpperSlidePreviewTextByFeature() {
        runCatching {
            val classLoader = HookEnvironment.resolveClassLoader(null)
                ?: run {
                    Log.i("Skip: upper-slide preview text host class loader unavailable")
                    return
                }
            val buttonClass = loadClassOrNull(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.j",
                classLoader
            ) ?: run {
                Log.i("Skip: upper-slide preview text ImeButton class not found")
                return
            }
            fun isButtonParameter(parameter: Class<*>): Boolean =
                parameter.isAssignableFrom(buttonClass) || buttonClass.isAssignableFrom(parameter)
            fun isExactUpperSlidePreviewMethod(method: Method): Boolean =
                method.returnType == Boolean::class.javaPrimitiveType &&
                    method.parameterCount == 2 &&
                    method.parameterTypes.any(::isButtonParameter) &&
                    method.parameterTypes.any { it == android.view.MotionEvent::class.java }
            fun isFallbackUpperSlidePreviewMethod(method: Method): Boolean =
                method.returnType == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes.any { it == android.view.MotionEvent::class.java } &&
                    method.parameterCount in 1..3
            val previewClass = findShortNamedClassByFeature(
                classLoader,
                "com.tencent.wetype.plugin.hld.floatview",
                knownNames = listOf(
                    "com.tencent.wetype.plugin.hld.floatview.u",
                    "com.tencent.wetype.plugin.hld.floatview.v",
                    "com.tencent.wetype.plugin.hld.floatview.w"
                )
            ) { clazz ->
                View::class.java.isAssignableFrom(clazz) &&
                    clazz.declaredMethods.any(::isExactUpperSlidePreviewMethod)
            } ?: findShortNamedClassByFeature(
                classLoader,
                "com.tencent.wetype.plugin.hld.floatview",
                knownNames = listOf(
                    "com.tencent.wetype.plugin.hld.floatview.u",
                    "com.tencent.wetype.plugin.hld.floatview.v",
                    "com.tencent.wetype.plugin.hld.floatview.w"
                )
            ) { clazz ->
                View::class.java.isAssignableFrom(clazz) &&
                    clazz.name != WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS &&
                    clazz.name != WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS &&
                    clazz.declaredMethods.any(::isFallbackUpperSlidePreviewMethod)
            } ?: run {
                Log.i("Skip: upper-slide preview text feature class not found")
                return
            }
            val previewMethods = previewClass.declaredMethods
                .filter(::isExactUpperSlidePreviewMethod)
                .ifEmpty { previewClass.declaredMethods.filter(::isFallbackUpperSlidePreviewMethod) }
            if (previewMethods.isEmpty()) {
                Log.i("Skip: upper-slide preview text method not found class=${previewClass.name}")
                return
            }
            val keyGetter = buttonClass.declaredMethods.firstOrNull {
                (it.name == "K" || it.name == "getKeyId" || it.name == "getId") &&
                    it.parameterTypes.isEmpty() && it.returnType == String::class.java
            }?.apply { isAccessible = true }

            previewMethods.forEach { method ->
                method.isAccessible = true
                method.hookAfter { param ->
                    val preview = param.thisObject as? View ?: return@hookAfter
                    if (param.result != true && !preview.isShown) return@hookAfter
                    val button = param.args.firstOrNull { buttonClass.isInstance(it) }
                    val keyId = button
                        ?.let { runCatching { keyGetter?.invoke(it) as? String }.getOrNull() }
                        ?.let(::normalizeHostConfiguredKeyId)
                        ?: ModernSwipeHooks.currentDownKeyIdForDiagnostics()
                        ?: return@hookAfter
                    val custom = ModernActionSettings.upBubbleTextInScope(keyId, "hover-symbol", "hover-holder", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)).orEmpty()
                    val synced = syncUpperSlidePreviewText(preview, keyId, custom)
                    preview.post { syncUpperSlidePreviewText(preview, keyId, custom) }
                    if (synced) {
                        if (!upperSlidePreviewTextSyncLogged) {
                            upperSlidePreviewTextSyncLogged = true
                            Log.i(
                                "Success: Sync upper-slide preview text class=${previewClass.name} " +
                                    "method=${method.name} key=$keyId value=$custom"
                            )
                        }
                    }
                }
            }
            Log.i(
                "Success: Hook upper-slide preview text class=${previewClass.name} " +
                    "methods=${previewMethods.joinToString { it.name }}"
            )
        }.onFailure {
            Log.i("Failed: Hook upper-slide preview text by feature")
            Log.i(it)
        }
    }

    private fun syncUpperSlidePreviewText(preview: View, keyId: String, custom: String): Boolean {
        if (!QwertyUpSymbolScopePolicy.isQwertyMainLetterKey(keyId)) return false
        if (custom.length < 2) return false
        @SuppressLint("ResourceType")
        val upperText = preview.findViewById<android.widget.TextView>(4)
            ?.takeIf { isLikelyUpperSlidePreviewTree(it) }
            ?: selectUpperSlidePreviewTextView(preview, custom)
            ?: return false
        rememberAndRestoreFloatingPopupTextColor(upperText)
        upperText.text = custom
        fitFloatingPopupText(upperText, custom, keyId)
        return true
    }

    private fun selectUpperSlidePreviewTextView(preview: View, custom: String): android.widget.TextView? =
        collectTextViews(preview, 0)
            .filter { isUpperSlidePreviewTextView(it, custom) }
            .maxWithOrNull(
                compareBy<android.widget.TextView> { it.width * it.height }
                    .thenBy { it.text?.length ?: 0 }
            )

    private fun isUpperSlidePreviewTextView(textView: android.widget.TextView, custom: String): Boolean {
        if (textView.visibility != View.VISIBLE) return false
        if (!isLikelyUpperSlidePreviewTree(textView)) return false
        val current = textView.text?.toString().orEmpty()
        return current == custom || current.length <= 3 || current.isBlank()
    }

    private fun hookFloatingPopupTextAutoFitByFeature() {
        runCatching {
            val onLayout = android.widget.TextView::class.java.getDeclaredMethod(
                "onLayout",
                Boolean::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            ).apply { isAccessible = true }
            onLayout.hookAfter { param ->
                val textView = param.thisObject as? android.widget.TextView ?: return@hookAfter
                val keyId = ModernSwipeHooks.currentDownKeyIdForDiagnostics() ?: return@hookAfter
                val custom = ModernActionSettings.upBubbleTextInScope(keyId, "hover-symbol", "hover-holder", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)).orEmpty()
                if (custom.length < 2 || !QwertyUpSymbolScopePolicy.isQwertyMainLetterKey(keyId)) return@hookAfter
                if (!isInsideFloatingPopupTree(textView)) return@hookAfter
                if (textView.text?.toString() != custom) {
                    if (!isUpperSlidePreviewTextView(textView, custom)) return@hookAfter
                    rememberAndRestoreFloatingPopupTextColor(textView)
                    textView.text = custom
                    if (!upperSlidePreviewTextFallbackLogged) {
                        upperSlidePreviewTextFallbackLogged = true
                        Log.i("Success: Fallback sync upper-slide preview text key=$keyId value=$custom")
                    }
                }
                fitFloatingPopupText(textView, custom, keyId)
            }
            Log.i("Success: Hook floating popup text auto-fit by feature")
        }.onFailure {
            Log.i("Failed: Hook floating popup text auto-fit by feature")
            Log.i(it)
        }
    }

    private fun hookScopedFloatingPopupTextColorGuard() {
        runCatching {
            val methods = android.widget.TextView::class.java.declaredMethods.filter { method ->
                method.name == "setTextColor" &&
                    (method.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType)) ||
                        method.parameterTypes.contentEquals(arrayOf(ColorStateList::class.java)))
            }
            methods.forEach { method ->
                method.isAccessible = true
                method.hookBeforeAfter(
                    before = { param ->
                        val textView = param.thisObject as? android.widget.TextView ?: return@hookBeforeAfter
                        if (!shouldProtectFloatingPopupTextColor(textView)) return@hookBeforeAfter
                        val hostColors = textView.textColors ?: return@hookBeforeAfter
                        popupTextHostColors.putIfAbsent(textView, hostColors)
                        param.setObjectExtra("restoreFloatingPopupTextColor", true)
                    },
                    after = { param ->
                        if (param.getObjectExtra("restoreFloatingPopupTextColor") != true) return@hookBeforeAfter
                        val textView = param.thisObject as? android.widget.TextView ?: return@hookBeforeAfter
                        restoreFloatingPopupTextColor(textView)
                        if (!popupTextColorGuardLogged) {
                            popupTextColorGuardLogged = true
                            Log.i("Success: Preserve host floating popup TextView colors")
                        }
                    }
                )
            }
            Log.i("Success: Hook floating popup TextView color guard count=${methods.size}")
        }.onFailure {
            Log.i("Failed: Hook floating popup TextView color guard")
            Log.i(it)
        }
    }

    private fun shouldProtectFloatingPopupTextColor(textView: android.widget.TextView): Boolean {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return false
        if ((popupTextColorRestoreDepth.get() ?: 0) > 0) return false
        if (textView.isPressed || textView.isSelected || textView.isActivated) return false
        return isInsideFloatingPopupTree(textView) || isFloatingPopupTextOrSymbolStack()
    }

    private fun isInsideFloatingPopupTree(view: View): Boolean {
        var current: Any? = view
        repeat(8) {
            val currentView = current as? View ?: return false
            val className = currentView.javaClass.name
            if (className.startsWith("com.tencent.wetype.plugin.hld.floatview.")) return true
            current = currentView.parent
        }
        return false
    }

    private fun isLikelyUpperSlidePreviewTree(view: View): Boolean {
        var current: Any? = view
        repeat(8) {
            val currentView = current as? View ?: return false
            val className = currentView.javaClass.name
            if (className == WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS ||
                className == WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS ||
                className.contains("HoverSymbol", ignoreCase = true) ||
                className.contains("SymbolSelector", ignoreCase = true)
            ) {
                return false
            }
            if (className.startsWith("com.tencent.wetype.plugin.hld.floatview.")) return true
            current = currentView.parent
        }
        return false
    }

    private fun fitFloatingPopupText(textView: android.widget.TextView, text: String, keyId: String? = null) {
        if (text.isEmpty()) {
            textView.translationX = 0f
            textView.translationY = 0f
            textView.invalidate()
            return
        }
        restoreFloatingPopupTextColor(textView)
        if (!ModernActionSettings.hasModuleCustomUpLabel(keyId)) {
            textView.translationX = 0f
            textView.translationY = 0f
            return
        }
        val baselinePx = popupTextBaselinePx.getOrPut(textView) {
            textView.textSize.coerceAtLeast(1f)
        }
        textView.translationX = 0f
        textView.translationY = 0f
        val availableWidth = (textView.width - textView.paddingLeft - textView.paddingRight).toFloat()
        if (availableWidth <= 1f) {
            textView.post { fitFloatingPopupText(textView, text, keyId) }
            return
        }
        val measurePaint = Paint(textView.paint)
        measurePaint.textSize = baselinePx
        val textWidth = measurePaint.measureText(text)
        val maxX = ((availableWidth - textWidth) / 2f).coerceAtLeast(0f)
        val availableHeight = (textView.height - textView.paddingTop - textView.paddingBottom).toFloat()
        val textHeight = measurePaint.fontMetrics.descent - measurePaint.fontMetrics.ascent
        val maxY = ((availableHeight - textHeight) / 2f).coerceAtLeast(0f)
        val density = textView.resources.displayMetrics.density
        textView.translationX = (ModernActionSettings.upLabelOffsetX(keyId) * density).coerceIn(-maxX, maxX)
        textView.translationY = (ModernActionSettings.upLabelOffsetY(keyId) * density).coerceIn(-maxY, maxY)
        textView.invalidate()
    }

    private fun rememberAndRestoreFloatingPopupTextColor(textView: android.widget.TextView) {
        textView.textColors?.let { popupTextHostColors.putIfAbsent(textView, it) }
        restoreFloatingPopupTextColor(textView)
    }

    private fun restoreFloatingPopupTextColor(textView: android.widget.TextView) {
        val original = popupTextHostColors[textView] ?: return
        if (textView.textColors !== original) {
            popupTextColorRestoreDepth.set((popupTextColorRestoreDepth.get() ?: 0) + 1)
            try {
                textView.setTextColor(original)
            } finally {
                popupTextColorRestoreDepth.set(((popupTextColorRestoreDepth.get() ?: 1) - 1).coerceAtLeast(0))
            }
        }
    }

    private fun collectTextViews(view: View, depth: Int): List<android.widget.TextView> {
        if (depth > 4) return emptyList()
        val result = mutableListOf<android.widget.TextView>()
        if (view is android.widget.TextView) result += view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                result += collectTextViews(view.getChildAt(index), depth + 1)
            }
        }
        return result
    }

    private fun collectViewText(view: View, depth: Int): List<String> {
        if (depth > 4) return emptyList()
        val result = mutableListOf<String>()
        if (view is android.widget.TextView) {
            view.text?.toString()?.takeIf { it.isNotEmpty() }?.let(result::add)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                result += collectViewText(view.getChildAt(index), depth + 1)
            }
        }
        return result
    }

    private fun summarizeDiagnosticFields(receiver: Any): String {
        val parts = mutableListOf<String>()
        var clazz: Class<*>? = receiver.javaClass
        while (clazz != null && parts.size < 24) {
            clazz.declaredFields.forEach { field ->
                if (parts.size >= 24 || Modifier.isStatic(field.modifiers)) return@forEach
                val value = runCatching {
                    field.isAccessible = true
                    field.get(receiver)
                }.getOrNull()
                val summary = when (value) {
                    null -> "null"
                    is String -> "String(${value.take(80)})"
                    is CharSequence -> "CharSequence(${value.toString().take(80)})"
                    is Collection<*> -> "${value.javaClass.simpleName}(size=${value.size},first=${value.firstOrNull()?.toString()?.take(80)})"
                    is Array<*> -> "Array(size=${value.size},first=${value.firstOrNull()?.toString()?.take(80)})"
                    is Number, is Boolean, is Enum<*> -> value.toString()
                    else -> value.javaClass.name
                }
                parts += "${clazz.simpleName}.${field.name}=$summary"
            }
            clazz = clazz.superclass
        }
        return parts.joinToString(";")
    }

    private fun hookQwertyUpSymbols() {
        runCatching {
            val keyDataClass = loadClassOrNull(KEY_DATA_CLASS)
                ?: error("Failed to load KeyData")
            var count = 0
            keyDataClass.declaredMethods
                .filter { method ->
                    !Modifier.isStatic(method.modifiers) &&
                        method.parameterTypes.isEmpty() &&
                        method.returnType == String::class.java
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookAfter { param ->
                        val original = param.result as? String ?: return@hookAfter
                        val keyId = readKeyDataIdForSymbol(param.thisObject, original) ?: return@hookAfter
                        val custom = ModernActionSettings.qwertyUpSymbolInScope(keyId, param.thisObject?.javaClass?.name, "keydata-getter", QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)) ?: return@hookAfter
                        if (shouldReplaceQwertyUpSymbol(keyId, original)) {
                            param.result = custom
                        }
                    }
                    count++
                }
            check(count > 0) { "No KeyData string getter found" }
            Log.i("Success: Hook Modern qwerty up symbols count=$count")
        }.onFailure {
            Log.i("Failed: Hook Modern qwerty up symbols")
            Log.i(it)
        }
    }

    private fun shouldReplaceQwertyUpSymbol(keyId: String, original: String): Boolean {
        val normalized = keyId
        if (!ModernActionSettings.isQwertyLetterKeyId(normalized)) return false
        val value = ModernActionSettings.sanitizeQwertyUpSymbol(original)
        if (value.isEmpty() || value.startsWith("S") && value.contains("_key_") || value.length > 4) return false
        val keyName = normalized.substringAfter("_key_")
        if (value.equals(keyName, ignoreCase = true)) return false
        return value == ModernActionSettings.defaultQwertyUpSymbol(normalized)
    }

    private fun readKeyDataIdForSymbol(keyData: Any?, currentValue: String): String? {
        keyData ?: return null
        if (currentValue.startsWith("S") && currentValue.contains("_key_")) return currentValue
        var clazz: Class<*>? = keyData.javaClass
        while (clazz != null) {
            clazz.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers) || field.type != String::class.java) return@forEach
                val value = runCatching { field.isAccessible = true; field.get(keyData) as? String }.getOrNull()
                if (value != null && value.startsWith("S") && value.contains("_key_")) return value
            }
            clazz = clazz.superclass
        }
        return null
    }

    private fun hookNineKeyFloatingTextClip() {
        runCatching {
            val drawClass = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.e")
                ?: error("Failed to load float-text draw method")
            val buttonClass = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.j")
                ?: error("Failed to load self-draw button")
            val method = drawClass.getDeclaredMethod("b", Canvas::class.java, buttonClass)
            method.hookBeforeAfter(
                before = { param ->
                    val canvas = param.args.getOrNull(0) as? Canvas ?: return@hookBeforeAfter
                    val button = param.args.getOrNull(1) ?: return@hookBeforeAfter
                    val rect = runCatching { button.invokeMethodAs<Any>("t") as? Rect }.getOrNull()
                        ?: return@hookBeforeAfter
                    val radius = runCatching {
                        (button.invokeMethodAs<Any>("j") as Number).toFloat()
                    }.getOrDefault(0f).coerceAtMost(minOf(rect.width(), rect.height()) / 2f)
                    val saveCount = canvas.save()
                    val clipPath = Path().apply {
                        addRoundRect(RectF(rect), radius, radius, Path.Direction.CW)
                    }
                    canvas.clipPath(clipPath)
                    param.setObjectExtra("wetyper_float_text_clip_save", saveCount)
                },
                after = { param ->
                    val canvas = param.args.getOrNull(0) as? Canvas ?: return@hookBeforeAfter
                    val saveCount = param.getObjectExtra("wetyper_float_text_clip_save") as? Int
                        ?: return@hookBeforeAfter
                    canvas.restoreToCount(saveCount)
                }
            )
            Log.i("Success: Clip nine-key floating text to key corner")
        }.onFailure {
            Log.i("Failed: Clip nine-key floating text to key corner")
            Log.i(it)
        }
    }

    private fun hookHoverSymbolFloatViewOutlineClip() {
        runCatching {
            val hoverSymbolClass = loadClassOrNull(WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS)
                ?: error("Failed to load HoverSymbolFloatView")
            hookAllConstructors(hoverSymbolClass) { param ->
                val view = param.thisObject as? View ?: return@hookAllConstructors
                // The host installs a Path-backed OutlineProvider but leaves clipping disabled,
                // allowing the first/last selected item to paint beyond the symbol-bar edge.
                view.clipToOutline = true
                (view as? ViewGroup)?.clipChildren = true
            }
            Log.i("Success: Clip HoverSymbolFloatView selected background to outline")
        }.onFailure {
            Log.i("Failed: Clip HoverSymbolFloatView selected background")
            Log.i(it)
        }
    }

    /**
     * 3.5.2 builds the white preview as a Path in FloatViewOutline subclasses (Ha.g/Ha.o).
     * The base outline receives FloatViewDimenConfig before it lazily builds that Path, so updating
     * the config at this boundary also covers a config instance cached before our constructor hook.
     */
    private fun hookFloatingKeyPopupOutlineConfig() {
        runCatching {
            val configClass = loadClassOrNull(WETYPE_FLOAT_KEY_DIMEN_CONFIG_CLASS)
                ?: error("Failed to load float view dimen config")
            val outlineClass = loadClassOrNull(WETYPE_FLOAT_KEY_OUTLINE_CLASS)
                ?: error("Failed to load float view outline")
            val constructors = outlineClass.declaredConstructors.filter { constructor ->
                constructor.parameterTypes.any { configClass.isAssignableFrom(it) }
            }
            check(constructors.isNotEmpty()) { "FloatViewOutline config constructor not found" }
            constructors.forEach { constructor ->
                constructor.hookBefore { param ->
                    val config = param.args.firstOrNull { configClass.isInstance(it) }
                        ?: return@hookBefore
                    val anchor = param.args.firstOrNull { it is Rect } as? Rect
                    applyFloatingKeyPopupCornerFields(
                        config,
                        maxSmallRadiusPx = anchor?.width()?.takeIf { it > 0 }?.div(2f)
                    )
                }
            }
            Log.i("Success: Hook Preview Path config boundary count=${constructors.size}")
        }.onFailure {
            Log.i("Failed: Hook Preview Path config boundary; using config fallback")
            Log.i(it)
        }
    }

    private fun applyFloatingKeyPopupCornerFields(
        config: Any,
        maxSmallRadiusPx: Float? = null
    ) {
        runCatching {
            val requestedRadius = resolveFloatingKeyPopupBottomCornerPx()
            val smallRadius = clampFloatingKeyPopupCornerPx(requestedRadius, maxSmallRadiusPx)
            // `d` controls the lower cover. Preserve `c` (body) and `e` (selected layer).
            config.setFloatField("d", smallRadius)
        }.onFailure {
            Log.i("Failed: Apply preview radius fields")
            Log.i(it)
        }
    }

    private fun hookFloatingKeyPopupDimenConfigCorner() {
        runCatching {
            val configClass = loadClassOrNull(WETYPE_FLOAT_KEY_DIMEN_CONFIG_CLASS)
                ?: error("Failed to load float view dimen config")
            val coverCornerGetters = configClass.declaredMethods.filter { method ->
                method.parameterTypes.isEmpty() &&
                    method.returnType == Float::class.javaPrimitiveType &&
                    method.name == "i"
            }
            val cornerFields = arrayOf("d")
            val fieldsAvailable = cornerFields.all { fieldName ->
                runCatching {
                    configClass.getDeclaredField(fieldName).type == Float::class.javaPrimitiveType
                }.getOrDefault(false)
            }
            if (fieldsAvailable) {
                hookAllConstructors(configClass) { param ->
                    param.thisObject?.let(::applyFloatingKeyPopupCornerFields)
                }
                // Some host builds recalculate the lower-cover radius lazily from i() after the
                // constructor/outline boundary. Keep the verified getter tied to the same key
                // radius as well, otherwise the popup silently falls back to its stock bottom arc.
                coverCornerGetters.forEach { method ->
                    method.hookAfter { it.result = clampFloatingKeyPopupCornerPx(resolveFloatingKeyPopupBottomCornerPx()) }
                }
                Log.i("Success: Hook FloatViewDimenConfig cover field=d getters=${coverCornerGetters.size}; preserve c/e")
            } else {
                var getterCount = 0
                coverCornerGetters.forEach { method ->
                        method.hookAfter { it.result = clampFloatingKeyPopupCornerPx(resolveFloatingKeyPopupBottomCornerPx()) }
                        getterCount++
                }
                check(getterCount > 0) { "FloatViewDimenConfig cover corner field not found" }
                Log.i("Success: Hook FloatViewDimenConfig getter compatibility count=$getterCount")
            }
        }.onFailure {
            Log.i("Failed: Hook WeType floating key popup dimen corner")
            Log.i(it)
        }
    }

    private fun clampFloatingKeyPopupCornerPx(requestedRadius: Float, maxSmallRadiusPx: Float? = null): Float {
        val maxRadius = maxSmallRadiusPx
            ?.let { (it - FLOAT_POPUP_CORNER_SAFE_INSET_PX).coerceAtLeast(0f) }
            ?: return requestedRadius.coerceAtLeast(0f)
        return requestedRadius.coerceIn(0f, maxRadius)
    }

    private fun resolveFloatingKeyPopupBottomCornerPx(): Float {
        // KeyData.bgCorner is not a dp value. The host converts its 1080-wide design coordinate
        // through WxImeUIUtil.A1() before drawing a key. Reuse that exact conversion so Preview and
        // key caps receive the same physical radius; treating the preference as dp produced a
        // 180px radius from the value 60 and made the Path self-intersect.
        val designRadius = resolveKeyboardKeyCornerDesignRadius()
        return runCatching {
            val utilClass = loadClassOrNull("com.tencent.wetype.plugin.hld.utils.l1")
                ?: error("Failed to load WxImeUIUtil")
            val instance = utilClass.getStaticObject("a") ?: error("WxImeUIUtil singleton missing")
            (instance.invokeMethodAs<Any>("A1", designRadius) as Number).toFloat()
        }.getOrElse {
            // Raw design units are a safer fallback than density conversion because the keyboard
            // itself also treats this setting as a design-space value.
            designRadius.toFloat()
        }
    }

    private fun resolveKeyboardKeyCornerDesignRadius(): Int =
        WeTypeSettings.getKeyCornerRadiusXposed() + KEY_CORNER_BGCORNER_OFFSET

    fun hookCanvasTextOffset() {
        // Global Canvas drawText hook removed in v79 for performance.
        // Text offset feature temporarily disabled.
    }

    private fun enumerateHostKeyThemeAttrs(): Map<Int, KeyAttrRole> {
        val clazz = loadClassOrNull(WETYPE_ATTR_R_CLASS) ?: return emptyMap()
        val result = mutableMapOf<Int, KeyAttrRole>()
        clazz.fields.forEach { field ->
            if (!Modifier.isStatic(field.modifiers) || field.type != Int::class.javaPrimitiveType) return@forEach
            val semantic = HostKeyThemeAttrPolicy.classify(field.name) ?: return@forEach
            val role = when (semantic) {
                HostKeyThemeAttrPolicy.Role.NormalFill -> KeyAttrRole.NormalFill
                HostKeyThemeAttrPolicy.Role.FunctionFill -> KeyAttrRole.FunctionFill
                HostKeyThemeAttrPolicy.Role.ActionFill -> KeyAttrRole.ActionFill
                HostKeyThemeAttrPolicy.Role.NormalPressed -> KeyAttrRole.NormalPressed
                HostKeyThemeAttrPolicy.Role.FunctionPressed -> KeyAttrRole.FunctionPressed
                HostKeyThemeAttrPolicy.Role.ActionPressed -> KeyAttrRole.ActionPressed
                HostKeyThemeAttrPolicy.Role.NormalShadow -> KeyAttrRole.NormalShadow
                HostKeyThemeAttrPolicy.Role.FunctionShadow -> KeyAttrRole.FunctionShadow
                HostKeyThemeAttrPolicy.Role.ActionShadow -> KeyAttrRole.SendShadow
                HostKeyThemeAttrPolicy.Role.Border -> KeyAttrRole.Border
                HostKeyThemeAttrPolicy.Role.Divider -> KeyAttrRole.Divider
            }
            runCatching { field.getInt(null) }.getOrNull()?.let { result[it] = role }
        }
        Log.i("Diagnostic: host R.attr key-role enumeration count=${result.size}")
        return result
    }

    private fun recordKeyThemeActualHit(role: KeyAttrRole, attrResId: Int) {
        val count = keyThemeActualHits.getOrPut(role) { AtomicInteger() }.incrementAndGet()
        if (count <= 3 && keyThemeHitLogs.incrementAndGet() <= 12) {
            if (role == KeyAttrRole.Divider) t9DividerHits.incrementAndGet()
            Log.i("Diagnostic: keyThemeActualHit role=$role attr=0x${attrResId.toString(16)} count=$count")
        }
    }

    private fun resolveKeyColor(theme: Resources.Theme, role: KeyAttrRole): Int {
        return resolveKeyColor(theme.resources, role)
    }

    private fun resolveKeyColor(resources: Resources, role: KeyAttrRole): Int {
        val isDarkMode = resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val groupId = when (role) {
            KeyAttrRole.NormalFill -> if (isDarkMode) DARK_KEY_COLOR_GROUP_ID else LIGHT_KEY_COLOR_GROUP_ID
            KeyAttrRole.FunctionFill -> if (isDarkMode) DARK_FUNCTION_KEY_COLOR_GROUP_ID else LIGHT_FUNCTION_KEY_COLOR_GROUP_ID
            KeyAttrRole.SendFill -> if (isDarkMode) DARK_SEND_KEY_COLOR_GROUP_ID else LIGHT_SEND_KEY_COLOR_GROUP_ID
            KeyAttrRole.ActionFill -> return ImeActionKeyColorRuntime.colors(resources).normal
            KeyAttrRole.NormalPressed -> return resolvePressedKeyFillColor(resources, normal = true)
            KeyAttrRole.FunctionPressed -> return resolvePressedKeyFillColor(resources, normal = false)
            KeyAttrRole.SendPressed -> return resolveSendKeyPressedColor(resources)
            KeyAttrRole.ActionPressed -> return ImeActionKeyColorRuntime.colors(resources).pressed
            KeyAttrRole.ActionShadow -> return resolveKeyShadowColor(resources, role)
            KeyAttrRole.NormalShadow,
            KeyAttrRole.FunctionShadow,
            KeyAttrRole.SendShadow,
            KeyAttrRole.Border,
            KeyAttrRole.Divider -> if (isDarkMode) DARK_KEY_COLOR_GROUP_ID else LIGHT_KEY_COLOR_GROUP_ID
        }
        return WeTypeSettings.getAppearanceColorXposed(groupId)
    }

    private fun resolvePressedKeyFillColor(resources: Resources, normal: Boolean): Int {
        val dark = isDarkMode(resources)
        return if (normal) {
            ImeActionKeyColorRuntime.normalKeyPressedColor(dark, resources)
        } else {
            ImeActionKeyColorRuntime.functionKeyPressedColor(dark, resources)
        }
    }

    private fun resolveSendKeyPressedColor(resources: Resources): Int =
        ImeActionKeyColorRuntime.sendKeyPressedColor(isDarkMode(resources), resources)

    private fun resolveKeyShadowColor(resources: Resources, role: KeyAttrRole): Int {
        val isDarkMode = resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        return when (role) {
            KeyAttrRole.FunctionShadow -> ImeActionKeyColorRuntime.keyShadowColor(
                isDarkMode,
                ImeActionKeyRolePolicy.Role.FUNCTION,
                resources
            )
            KeyAttrRole.SendShadow -> ImeActionKeyColorRuntime.keyShadowColor(
                isDarkMode,
                ImeActionKeyRolePolicy.Role.SEND,
                resources
            )
            else -> {
                val groupId = if (isDarkMode) DARK_KEY_SHADOW_COLOR_GROUP_ID else LIGHT_KEY_SHADOW_COLOR_GROUP_ID
                WeTypeSettings.getAppearanceColorXposed(groupId)
            }
        }
    }

    private fun resolveKeyBorderColor(theme: Resources.Theme): Int {
        return resolveKeyBorderColor(theme.resources)
    }

    private fun resolveKeyBorderColor(resources: Resources): Int {
        val isDarkMode = resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val light = WeTypeSettings.getAppearanceColorXposed(LIGHT_KEY_BORDER_COLOR_GROUP_ID)
        val dark = WeTypeSettings.getAppearanceColorXposed(DARK_KEY_BORDER_COLOR_GROUP_ID)
        return KeyBorderSeparatorPolicy.configuredColor(isDarkMode, light, dark)
    }

    private fun resolveKeyReplacement(resources: Resources, role: KeyAttrRole): Int? {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return null
        val layer = when (role) {
            KeyAttrRole.NormalFill,
            KeyAttrRole.FunctionFill,
            KeyAttrRole.SendFill,
            KeyAttrRole.ActionFill -> KeySurfaceOwnershipPolicy.Layer.Fill
            KeyAttrRole.NormalPressed,
            KeyAttrRole.FunctionPressed,
            KeyAttrRole.SendPressed,
            KeyAttrRole.ActionPressed -> KeySurfaceOwnershipPolicy.Layer.PressedFill
            KeyAttrRole.NormalShadow,
            KeyAttrRole.FunctionShadow,
            KeyAttrRole.SendShadow,
            KeyAttrRole.ActionShadow -> KeySurfaceOwnershipPolicy.Layer.Shadow
            KeyAttrRole.Border,
            KeyAttrRole.Divider -> KeySurfaceOwnershipPolicy.Layer.Border
        }
        // Replace only colors already requested by the host. No extra background drawable is added,
        // so the host remains the shape/state-list/shadow owner while configured fill alpha works.
        if (!KeySurfaceOwnershipPolicy.shouldOverrideHostColor(layer)) return null
        val resolved = when {
            role == KeyAttrRole.Divider -> resolveKeyBorderColor(resources)
            layer == KeySurfaceOwnershipPolicy.Layer.Shadow -> resolveKeyShadowColor(resources, role)
            else -> resolveKeyColor(resources, role)
        }
        return normalizeTransparentKeyColorForHost(resources, role, resolved)
    }

    private fun normalizeTransparentKeyColorForHost(
        resources: Resources,
        role: KeyAttrRole,
        color: Int
    ): Int {
        if (Color.alpha(color) != 0) return color
        val rgb = color and 0x00FFFFFF
        val fallbackRgb = when {
            rgb != 0 -> rgb
            role == KeyAttrRole.NormalShadow ||
                role == KeyAttrRole.FunctionShadow ||
                role == KeyAttrRole.SendShadow ||
                role == KeyAttrRole.ActionShadow -> 0x000000
            isDarkMode(resources) -> 0x474747
            else -> 0xFFFFFF
        }
        return (KEY_NEAR_TRANSPARENT_ALPHA shl 24) or fallbackRgb
    }

    private fun isDarkMode(resources: Resources): Boolean =
        resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun applyColorToTypedValue(outValue: TypedValue, color: Int) {
        outValue.type = if (Color.alpha(color) == 0xFF) {
            TypedValue.TYPE_INT_COLOR_RGB8
        } else {
            TypedValue.TYPE_INT_COLOR_ARGB8
        }
        outValue.data = color
        outValue.assetCookie = 0
        outValue.resourceId = 0
        outValue.string = null
    }

    fun hookCandidateSpecialTextColor() {
        hookCandidateTextDrawScope()
        if (candidateTextColorHookInstalled) return
        runCatching {
            val candidateWithExtraCompanionClass =
                loadClassOrNull(CANDIDATE_WITH_EXTRA_COMPANION_CLASS)
                    ?: error("Failed to load CandidateWithExtra companion")
            candidateWithExtraCompanionClass.findMethod {
                name == "s" &&
                    parameterTypes.size == 1 &&
                    parameterTypes[0] == Int::class.javaPrimitiveType &&
                    returnType == Int::class.javaPrimitiveType
            }.hookAfter { param ->
                param.result = currentWeTypeCandidateTextColor()
                    ?: WeTypeSettings.getCandidateTextColorXposed(isSystemDarkMode())
            }
            candidateTextColorHookInstalled = true
            Log.i("Success: Hook candidate special text color")
        }.onFailure {
            Log.i("Failed: Hook candidate special text color")
            Log.i(it)
        }
    }

    private fun hookCandidateTextDrawScope() {
        if (candidateTextDrawScopeHookInstalled) return
        runCatching {
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            val drawMethod = findCandidateDrawMethod(candidateViewClass, "P", requirePrivate = false)
                ?: findCandidateDrawMethod(candidateViewClass, "e", requirePrivate = true)
                ?: error("Failed to find candidate text draw scope method")
            drawMethod.hookBeforeAfter(
                before = { param ->
                    val context = param.args.getOrNull(0) as? Context
                        ?: return@hookBeforeAfter
                    candidateTextDrawDepth.set((candidateTextDrawDepth.get() ?: 0) + 1)
                    candidateTextDrawContext.set(context)
                    param.setObjectExtra("wetyper_candidate_text_scope", true)
                },
                after = { param ->
                    if (param.getObjectExtra("wetyper_candidate_text_scope") != true) {
                        return@hookBeforeAfter
                    }
                    val nextDepth = ((candidateTextDrawDepth.get() ?: 1) - 1).coerceAtLeast(0)
                    if (nextDepth == 0) {
                        candidateTextDrawDepth.remove()
                        candidateTextDrawContext.remove()
                    } else {
                        candidateTextDrawDepth.set(nextDepth)
                    }
                }
            )
            candidateTextDrawScopeHookInstalled = true
            Log.i("Success: Hook candidate text draw scope")
        }.onFailure {
            Log.i("Failed: Hook candidate text draw scope")
            Log.i(it)
        }
    }

    private fun hookCandidateCanvasTextColor() {
        // Global Canvas drawText hook removed in v79 for performance.
        // The companion class s(int) hook in hookCandidateSpecialTextColor() handles
        // candidate text color for the standard candidate view pipeline.
    }

    private fun currentWeTypeCandidateTextColor(): Int? {
        val context = if ((candidateTextDrawDepth.get() ?: 0) > 0) {
            candidateTextDrawContext.get()
        } else {
            null
        } ?: return null
        return WeTypeSettings.getCandidateTextColorXposed(context)
    }

    private fun isSystemDarkMode(): Boolean =
        Resources.getSystem().configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    fun hookCandidateBackgroundCorner() {
        hookCandidateBackgroundCornerField()
        // Do not replace/guard the main horizontal candidate draw pipeline. Its self-draw base
        // class is shared with ordinary candidate rows and caused the primary strip to be styled
        // as an expanded surface. Expanded panels are owned by ModernExpandedCandidateHooks.
        hookCandidateBackgroundDrawableCorner()
        hookCandidateBackgroundCanvasCorner()
        runCatching {
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            var hookCount = 0
            generateSequence(candidateViewClass as Class<*>?) { it.superclass }
                .flatMap { it.declaredMethods.asSequence() }
                .filter { method ->
                    method.name == "g" &&
                        method.parameterTypes.size == 3 &&
                        (method.returnType == Int::class.javaPrimitiveType || method.returnType == Integer::class.java)
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookAfter { param ->
                        if (isFirstCandidateSelfDrawItem(param.thisObject)) {
                            param.result = resolveCandidateBackgroundCornerRadiusPx().roundToInt()
                        }
                    }
                    hookCount++
                }
            Log.i("Success: Hook candidate background corner fallback count=$hookCount")
        }.onFailure {
            Log.i("Failed: Hook candidate background corner fallback")
            Log.i(it)
        }
    }

    private fun hookCandidateBackgroundCornerField() {
        runCatching {
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            val cornerSetter = resolveKotlinPropertySetter(candidateViewClass, "cornerSize")
            if (cornerSetter != null) {
                cornerSetter.hookBefore { param ->
                    param.args[0] = WeTypeSettings.getCandidateBackgroundCornerXposed().roundToInt()
                }
            } else {
                val legacyCornerField = candidateViewClass.getDeclaredField("g").also {
                    it.isAccessible = true
                }
                resolveCandidateBackgroundDrawMethod(candidateViewClass).hookBefore { param ->
                    legacyCornerField.setInt(
                        param.thisObject,
                        WeTypeSettings.getCandidateBackgroundCornerXposed().roundToInt()
                    )
                }
            }
            Log.i("Success: Hook candidate background corner property")
        }.onFailure {
            Log.i("Failed: Hook candidate background corner field")
            Log.i(it)
        }
    }

    private fun hookCandidateBackgroundDrawReplacement() {
        runCatching {
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            val publicDraw = findCandidateDrawMethod(candidateViewClass, "P", requirePrivate = false)
            if (publicDraw != null) {
                publicDraw.hookReplace { param ->
                    if (!isFirstCandidateSelfDrawItem(param.thisObject)) {
                        return@hookReplace invokeOriginalCandidateDraw(param)
                    }
                    val context = param.args.getOrNull(0) as? Context
                    val canvas = param.args.getOrNull(1) as? Canvas
                    val rect = param.args.getOrNull(2) as? Rect
                    drawCandidateBackground(param.thisObject, context, canvas, rect)
                    callCandidateDrawStage(param.thisObject, "J", context, canvas, rect)
                    callCandidateDrawStage(param.thisObject, "c", context, canvas, rect)
                    null
                }
                Log.i("Success: Hook candidate background public draw replacement")
                return@runCatching
            }

            val privateDraw = findCandidateDrawMethod(candidateViewClass, "e", requirePrivate = true)
                ?: error("Failed to find candidate background draw method")
            privateDraw.hookReplace { param ->
                if (!isFirstCandidateSelfDrawItem(param.thisObject)) {
                    return@hookReplace invokeOriginalCandidateDraw(param)
                }
                val context = param.args.getOrNull(0) as? Context
                val canvas = param.args.getOrNull(1) as? Canvas
                val rect = param.args.getOrNull(2) as? Rect
                drawCandidateBackground(param.thisObject, context, canvas, rect)
                null
            }
            Log.i("Success: Hook candidate background private draw replacement")
        }.onFailure {
            Log.i("Failed: Hook candidate background draw replacement")
            Log.i(it)
        }
    }

    private fun findCandidateDrawMethod(
        candidateViewClass: Class<*>,
        methodName: String,
        requirePrivate: Boolean
    ): java.lang.reflect.Method? =
        generateSequence(candidateViewClass as Class<*>?) { it.superclass }
            .flatMap { it.declaredMethods.asSequence() }
            .firstOrNull { method ->
                method.name == methodName &&
                    method.returnType == Void.TYPE &&
                    method.parameterTypes.size == 3 &&
                    method.parameterTypes[0] == Context::class.java &&
                    method.parameterTypes[1] == Canvas::class.java &&
                    method.parameterTypes[2] == Rect::class.java &&
                    (!requirePrivate || Modifier.isPrivate(method.modifiers))
            }
            ?.apply { isAccessible = true }

    private fun invokeOriginalCandidateDraw(param: HookParam): Any? =
        runCatching {
            invokeOriginal(param)
        }.onFailure {
            Log.i("Failed: Invoke original candidate draw")
            Log.i(it)
        }.getOrNull()

    private fun callCandidateDrawStage(
        candidateView: Any?,
        methodName: String,
        context: Context?,
        canvas: Canvas?,
        rect: Rect?
    ) {
        if (candidateView == null || context == null || canvas == null || rect == null) return
        runCatching {
            candidateView.invokeMethodAs<Any?>(methodName, context, canvas, rect)
        }.onFailure {
            Log.i("Failed: Call candidate draw stage $methodName")
            Log.i(it)
        }
    }

    private fun drawCandidateBackground(
        candidateView: Any?,
        context: Context?,
        canvas: Canvas?,
        parentRect: Rect?
    ) {
        if (candidateView == null || canvas == null || parentRect == null) return
        if (!isFirstCandidateSelfDrawItem(candidateView)) return
        val color = configuredCandidateBackgroundColor(candidateView, context)
        if (Color.alpha(color) == 0) return
        val rect = candidateBackgroundRect(candidateView, parentRect)
        if (rect.isEmpty) return
        candidateBackgroundPaint.color = color
        val radius = resolveCandidateBackgroundCornerRadiusPx()
        canvas.drawRoundRect(RectF(rect), radius, radius, candidateBackgroundPaint)
    }

    private fun configuredCandidateBackgroundColor(candidateView: Any, context: Context?): Int {
        val originalColor = runCatching {
            candidateView.invokeMethodAs<Int>("g")
        }.getOrNull()
        if (originalColor != null && Color.alpha(originalColor) == 0) {
            return originalColor
        }
        val candidateContext = context
            ?: runCatching { candidateView.invokeMethodAs<Context>("k") }.getOrNull()
            ?: runCatching { candidateView.invokeMethodAs<View>("t")?.context }.getOrNull()
        val customColor = candidateContext
            ?.let { WeTypeSettings.getCandidateBackgroundColorXposed(it) }
            ?.takeIf { Color.alpha(it) != 0 }
        val baseColor = customColor ?: originalColor ?: Color.TRANSPARENT
        if (Color.alpha(baseColor) == 0) return baseColor
        return withForcedAlpha(
            baseColor,
            candidateContext?.let { WeTypeSettings.getCandidateBackgroundAlphaXposed(it) }
                ?: WeTypeSettings.getCandidateBackgroundAlphaXposed()
        )
    }

    private fun candidateBackgroundRect(candidateView: Any, parentRect: Rect): Rect {
        return runCatching {
            candidateView.invokeMethodAs<Rect>("v", parentRect)
        }.getOrNull()?.let(::Rect) ?: Rect(parentRect)
    }

    private fun hookCandidateBackgroundDrawGuard() {
        runCatching {
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            var hookCount = 0
            generateSequence(candidateViewClass as Class<*>?) { it.superclass }
                .flatMap { it.declaredMethods.asSequence() }
                .filter { method ->
                    method.returnType == Void.TYPE &&
                        method.parameterTypes.size == 3 &&
                        method.parameterTypes[0] == android.content.Context::class.java &&
                        method.parameterTypes[1] == android.graphics.Canvas::class.java &&
                        method.parameterTypes[2] == android.graphics.Rect::class.java &&
                        method.name == "e"
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookBefore { param ->
                        if (!isFirstCandidateSelfDrawItem(param.thisObject)) return@hookBefore
                        candidateBackgroundDrawDepth.set((candidateBackgroundDrawDepth.get() ?: 0) + 1)
                    }
                    method.hookAfter {
                        val currentDepth = candidateBackgroundDrawDepth.get() ?: return@hookAfter
                        val depth = (currentDepth - 1).coerceAtLeast(0)
                        if (depth == 0) {
                            candidateBackgroundDrawDepth.remove()
                        } else {
                            candidateBackgroundDrawDepth.set(depth)
                        }
                    }
                    hookCount++
                }
            if (hookCount <= 0) error("Failed to find candidate background draw method")
            Log.i("Success: Hook candidate background draw guard count=$hookCount")
        }.onFailure {
            Log.i("Failed: Hook candidate background draw guard")
            Log.i(it)
        }
    }

    private fun hookCandidateBackgroundDrawableCorner() {
        runCatching {
            GradientDrawable::class.java.getMethod(
                "setCornerRadius",
                Float::class.javaPrimitiveType
            ).hookBefore { param ->
                if (!isCandidateBackgroundDrawActive()) return@hookBefore
                param.args[0] = resolveCandidateBackgroundCornerRadiusPx()
            }
            GradientDrawable::class.java.getMethod(
                "setCornerRadii",
                FloatArray::class.java
            ).hookBefore { param ->
                if (!isCandidateBackgroundDrawActive()) return@hookBefore
                val radius = resolveCandidateBackgroundCornerRadiusPx()
                param.args[0] = FloatArray(8) { radius }
            }
        }.onFailure {
            Log.i("Failed: Hook candidate background drawable corner fallback")
            Log.i(it)
        }
    }

    private fun hookCandidateBackgroundCanvasCorner() {
        // Global Canvas drawRoundRect hook removed in v79 for performance.
        // The GradientDrawable.setCornerRadii hook handles candidate background corners.
    }

    private fun isCandidateBackgroundDrawActive(): Boolean =
        (candidateBackgroundDrawDepth.get() ?: 0) > 0

    private fun isFirstCandidateSelfDrawItem(candidateView: Any?): Boolean =
        findCandidateItemRoot(candidateView)?.let(::isFirstCandidateItemRoot) == true

    private fun findCandidateItemRoot(candidateView: Any?): Any? {
        var current = candidateView ?: return null
        repeat(8) {
            candidateItemPosition(current)?.let {
                return current
            }
            val parent = findCandidateSelfDrawParent(current) ?: return null
            if (parent === current) return null
            current = parent
        }
        return null
    }

    private fun isFirstCandidateItemRoot(itemRoot: Any?): Boolean {
        itemRoot ?: return false
        return candidateItemPosition(itemRoot) == 0 &&
            isNormalCandidateItemRoot(itemRoot) &&
            (isCandidateContainerItemRoot(itemRoot) || resolveCandidateItemRootClass().isInstance(itemRoot))
    }

    private fun isNormalCandidateItemRoot(itemRoot: Any): Boolean {
        val holder = runCatching { itemRoot.invokeMethodAs<Any>("p0") }.getOrNull() ?: return true
        val candidate = findBoundImeCandidate(holder) ?: return true
        val special = runCatching { candidate.invokeMethodAs<Boolean>("t") }.getOrNull()
            ?: return true
        return !special
    }

    private fun findBoundImeCandidate(holder: Any): Any? = runCatching {
        generateSequence(holder.javaClass as Class<*>?) { it.superclass }
            .flatMap { it.declaredFields.asSequence() }
            .firstNotNullOfOrNull { field ->
                if (field.type.name != CANDIDATE_MODEL_CLASS) return@firstNotNullOfOrNull null
                field.isAccessible = true
                field.get(holder)
            }
    }.getOrNull()

    private fun isCandidateContainerItemRoot(itemRoot: Any): Boolean {
        val rootView = runCatching { itemRoot.invokeMethodAs<View>("t") }.getOrNull()
            ?: return false
        return isViewResourceEntryName(
            rootView,
            "candidate_container_rv",
            "hardware_keyboard_candidate_recyclerview"
        )
    }

    private fun isViewResourceEntryName(view: View, vararg names: String): Boolean = runCatching {
        val id = view.id
        if (id == View.NO_ID) return@runCatching false
        val entryName = view.resources.getResourceEntryName(id) ?: return@runCatching false
        names.any { it == entryName }
    }.getOrDefault(false)

    private fun candidateItemPosition(candidateView: Any): Int? {
        val itemRootClass = runCatching { resolveCandidateItemRootClass() }.getOrNull() ?: return null
        if (!itemRootClass.isInstance(candidateView)) return null
        val positionMethod = runCatching {
            itemRootClass.findMethod {
                parameterTypes.isEmpty() && returnType == Int::class.javaPrimitiveType
            }
        }.getOrNull() ?: return null
        return runCatching { positionMethod.invoke(candidateView) as Int }.getOrNull()
    }

    private fun findCandidateSelfDrawParent(candidateView: Any): Any? = runCatching {
        generateSequence(candidateView.javaClass as Class<*>?) { it.superclass }
            .flatMap { it.declaredFields.asSequence() }
            .firstNotNullOfOrNull { field ->
                field.isAccessible = true
                val value = field.get(candidateView)?.takeIf { it !== candidateView }
                    ?: return@firstNotNullOfOrNull null
                when {
                    candidateItemPosition(value) != null -> value
                    isCandidateSelfDrawClass(field.type) -> value
                    isCandidateSelfDrawClass(value.javaClass) -> value
                    else -> null
                }
            }
    }.getOrNull()

    private fun isCandidateSelfDrawClass(clazz: Class<*>?): Boolean =
        generateSequence(clazz) { it.superclass }.any {
            it.name.startsWith(CANDIDATE_SELF_VIEW_PACKAGE)
        }

    private fun resolveCandidateBackgroundCornerRadiusPx(): Float {
        val cornerDp = WeTypeSettings.getCandidateBackgroundCornerXposed()
        val cachedDp = candidateBackgroundCornerCacheDp
        if (cachedDp == cornerDp && !candidateBackgroundCornerCachePx.isNaN()) {
            return candidateBackgroundCornerCachePx
        }
        val px = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            cornerDp,
            Resources.getSystem().displayMetrics
        )
        candidateBackgroundCornerCacheDp = cornerDp
        candidateBackgroundCornerCachePx = px
        return px
    }

    fun hookCandidateBackgroundAlpha() {
        runCatching {
            // WeType 3.5.x obfuscates the concrete class and resolver name. Resolve the actual
            // self-draw base from SelfDrawScrollView, then hook every private no-arg Int resolver.
            // Transparent helper layers remain untouched; opaque color results receive only the
            // configured alpha so the host keeps ownership of light/dark base colors.
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            val colorMethods = candidateViewClass.declaredMethods.filter { method ->
                Modifier.isPrivate(method.modifiers) &&
                    method.parameterTypes.isEmpty() &&
                    method.returnType == Int::class.javaPrimitiveType
            }
            check(colorMethods.isNotEmpty()) {
                "Failed to find candidate background color resolver"
            }
            colorMethods.forEach { method ->
                method.isAccessible = true
                method.hookAfter { param ->
                    val color = param.result as? Int ?: return@hookAfter
                    if (Color.alpha(color) == 0) return@hookAfter
                    param.result = withForcedAlpha(
                        color,
                        WeTypeSettings.getCandidateBackgroundAlphaXposed()
                    )
                }
            }
            Log.i(
                "Success: Hook candidate background alpha dynamicClass=${candidateViewClass.name} " +
                    "methods=${colorMethods.size}"
            )
        }.onFailure {
            Log.i("Failed: Hook candidate background alpha")
            Log.i(it)
        }
    }

    fun hookCandidateBackgroundLeftMargin() {
        runCatching {
            val scrollViewClass = loadClassOrNull(CANDIDATE_SCROLL_VIEW_CLASS)
                ?: error("Failed to load candidate scroll view")
            val candidateItemRootClass = resolveCandidateItemRootClass(scrollViewClass)
            val setInsetMethod = candidateItemRootClass.findMethodInHierarchy {
                parameterTypes.contentEquals(arrayOf(
                    Int::class.javaObjectType, Int::class.javaObjectType,
                    Int::class.javaObjectType, Int::class.javaObjectType
                )) && returnType == Void.TYPE
            }
            val positionMethod = candidateItemRootClass.findMethod {
                parameterTypes.isEmpty() && returnType == Int::class.javaPrimitiveType
            }
            val contextMethod = candidateItemRootClass.findMethodInHierarchy {
                parameterTypes.isEmpty() && returnType == Context::class.java
            }
            val holderClass = candidateItemRootClass.declaredFields.map { it.type }
                .firstOrNull { it.enclosingClass == scrollViewClass }
                ?: error("Failed to resolve candidate holder class")
            val holderItemRootMethod = holderClass.findMethod {
                parameterTypes.isEmpty() && candidateItemRootClass.isAssignableFrom(returnType)
            }
            val bindMethod = scrollViewClass.declaredClasses.asSequence()
                .flatMap { it.declaredMethods.asSequence() }
                .firstOrNull { method ->
                    !Modifier.isAbstract(method.modifiers) && method.returnType == Void.TYPE &&
                        method.parameterTypes.contentEquals(
                            arrayOf(holderClass, Int::class.javaPrimitiveType)
                        )
                }?.also { it.isAccessible = true }
                ?: error("Failed to resolve candidate holder bind method")

            setInsetMethod.hookBefore { param ->
                if (candidateMarginInsetWriteDepth.get() != 0) return@hookBefore
                val itemRoot = param.thisObject ?: return@hookBefore
                val leftPadding = param.args[0] as? Int ?: return@hookBefore
                candidateItemRootBaseLeftPaddingPx[itemRoot] = leftPadding
                candidateItemRootAppliedLeftPaddingPx.remove(itemRoot)
            }
            setInsetMethod.hookAfter { param ->
                if (candidateMarginInsetWriteDepth.get() != 0) return@hookAfter
                val itemRoot = param.thisObject ?: return@hookAfter
                val position = runCatching { positionMethod.invoke(itemRoot) as Int }.getOrNull()
                    ?: return@hookAfter
                applyCandidateBackgroundLeftMargin(itemRoot, position, setInsetMethod, contextMethod)
            }
            bindMethod.hookAfter { param ->
                val holder = param.args[0] ?: return@hookAfter
                val position = param.args[1] as? Int ?: return@hookAfter
                val itemRoot = runCatching { holderItemRootMethod.invoke(holder) }.getOrNull()
                    ?: return@hookAfter
                applyCandidateBackgroundLeftMargin(itemRoot, position, setInsetMethod, contextMethod)
            }
            Log.i("Success: Hook candidate background left margin")
        }.onFailure {
            Log.i("Failed: Hook candidate background left margin")
            Log.i(it)
        }
    }

    fun hookCandidatePinyinLeftMargin() {
        runCatching {
            val candidateViewClass = loadClassOrNull(CANDIDATE_VIEW_CLASS)
                ?: error("Failed to load ImeCandidateView")
            val containerId = loadClassOrNull(WETYPE_ID_R_CLASS)
                ?.getField(CANDIDATE_PINYIN_CONTAINER_ID_NAME)?.getInt(null)
                ?: error("Failed to resolve $CANDIDATE_PINYIN_CONTAINER_ID_NAME")
            candidateViewClass.getDeclaredMethod("onAttachedToWindow").hookAfter { param ->
                val candidateView = param.thisObject as? View ?: return@hookAfter
                val container = runCatching {
                    candidateViewClass.getDeclaredMethod("getStrikeContainerRl").also {
                        it.isAccessible = true
                    }.invoke(candidateView) as? View
                }.getOrNull() ?: candidateView.findViewById<View>(containerId) ?: return@hookAfter
                applyCandidatePinyinLeftMargin(container)
                ensureCandidatePinyinMarginSync(container)
            }
            Log.i("Success: Hook candidate pinyin left margin")
        }.onFailure {
            Log.i("Failed: Hook candidate pinyin left margin")
            Log.i(it)
        }
    }

    fun hookKeyboardLogo() {
        runCatching {
            val sClass = loadClassOrNull("com.tencent.wetype.plugin.hld.s") ?: return
            val logoIvId = sClass.getField("logo_iv").getInt(null)
            val logoContainerId = sClass.getField("logo_container_rl").getInt(null)
            toolbarLogoViewId = logoIvId
            toolbarLogoParentId = logoContainerId

            // Resolve the resource IDs of the "dark" logo variants up-front from the host's R
            // drawable class. The R field names (e.g. ime_logo_green_dark) are stable source
            // identifiers that survive across host versions, whereas the obfuscated resource
            // *entry* names returned by getResourceEntryName (e.g. "j3" in 3.3.0, "j1" in 3.4.0)
            // change between releases. Matching on those entry-name strings is what previously
            // broke the dark-logo detection on 3.4.0 and left the background fully opaque.
            val darkLogoResIds = resolveDarkLogoResIds()
            val hostLogoResIds = resolveHostLogoResIds()

            val replaceLogo: (HookParam) -> Unit = replaceLogo@{ param ->
                val imageView = param.thisObject as? android.widget.ImageView
                    ?: return@replaceLogo
                if (!isToolbarHostLogoView(imageView) || customLogoSetDepth.get() == true) {
                    return@replaceLogo
                }

                if (param.method.name == "setImageResource") {
                    val resId = param.args.getOrNull(0) as? Int
                    if (resId in hostLogoResIds) {
                        nativeToolbarHostLogoDrawables[imageView] = true
                        scheduleToolbarLogoReapply(imageView)
                    } else {
                        nativeToolbarHostLogoDrawables.remove(imageView)
                        clearToolbarHostLogoForegroundTint(imageView)
                    }
                } else if (param.args.getOrNull(0) !is WeTypeIconDrawable) {
                    nativeToolbarHostLogoDrawables.remove(imageView)
                    clearToolbarHostLogoForegroundTint(imageView)
                }

                if (!WeTypeSettings.isAppearanceEnabledXposed()) return@replaceLogo
                if (WeTypeSettings.isLogoHideEnabledXposed()) {
                    imageView.visibility = View.INVISIBLE
                    if (param.method.name == "setImageDrawable") {
                        param.args[0] = ColorDrawable(Color.TRANSPARENT)
                    }
                    param.result = null
                    return@replaceLogo
                }

                imageView.visibility = View.VISIBLE
                if (ensureCustomToolbarLogoApplied(imageView)) {
                    param.result = null
                    return@replaceLogo
                }

                if (!WeTypeSettings.isForcePLogoEnabledXposed()) return@replaceLogo
                val drawableArg = param.args.getOrNull(0)
                if (drawableArg is WeTypeIconDrawable) return@replaceLogo

                var alpha = LOGO_LIGHT_BG_ALPHA_FRACTION
                if (param.method.name == "setImageResource") {
                    (param.args[0] as? Int)?.let { resId ->
                        if (isDarkLogoResource(resId, darkLogoResIds, imageView.resources)) {
                            alpha = LOGO_DARK_BG_ALPHA_FRACTION
                        }
                    }
                } else {
                    val uiMode = imageView.resources.configuration.uiMode and
                        android.content.res.Configuration.UI_MODE_NIGHT_MASK
                    if (uiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                        alpha = LOGO_DARK_BG_ALPHA_FRACTION
                    }
                }
                if (param.method.name == "setImageDrawable") {
                    param.args[0] = WeTypeIconDrawable(alpha)
                } else {
                    customLogoSetDepth.set(true)
                    try {
                        imageView.setImageDrawable(WeTypeIconDrawable(alpha))
                    } finally {
                        customLogoSetDepth.set(false)
                    }
                    param.result = null
                }
            }

            android.widget.ImageView::class.java.getMethod(
                "setImageResource",
                Int::class.javaPrimitiveType
            ).hookBefore(replaceLogo)
            android.widget.ImageView::class.java.getMethod(
                "setImageDrawable",
                android.graphics.drawable.Drawable::class.java
            ).hookBefore(replaceLogo)
            android.widget.ImageView::class.java.getMethod(
                "setImageBitmap",
                Bitmap::class.java
            ).hookBefore(replaceLogo)
            android.widget.ImageView::class.java.getMethod(
                "setImageURI",
                Uri::class.java
            ).hookBefore(replaceLogo)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching {
                    android.widget.ImageView::class.java.getMethod(
                        "setImageIcon",
                        android.graphics.drawable.Icon::class.java
                    ).hookBefore(replaceLogo)
                }
            }
            val skipCustomLogoTint: (HookParam) -> Unit = skipCustomLogoTint@{ param ->
                if (customLogoTintDepth.get() == true) return@skipCustomLogoTint
                val imageView = param.thisObject as? android.widget.ImageView
                    ?: return@skipCustomLogoTint
                if (!isToolbarHostLogoView(imageView) || !WeTypeSettings.isCustomLogoEnabledXposed()) {
                    return@skipCustomLogoTint
                }
                if (WeTypeSettings.isLogoHideEnabledXposed()) return@skipCustomLogoTint
                prepareCustomToolbarLogoView(imageView)
                param.result = null
            }
            runCatching {
                android.widget.ImageView::class.java.getMethod(
                    "setImageTintList",
                    ColorStateList::class.java
                ).hookBefore(skipCustomLogoTint)
            }
            runCatching {
                android.widget.ImageView::class.java.getMethod(
                    "setColorFilter",
                    android.graphics.ColorFilter::class.java
                ).hookBefore(skipCustomLogoTint)
            }
            runCatching {
                android.widget.ImageView::class.java.getMethod(
                    "setColorFilter",
                    Int::class.javaPrimitiveType
                ).hookBefore(skipCustomLogoTint)
            }
            runCatching {
                android.widget.ImageView::class.java.getMethod(
                    "setColorFilter",
                    Int::class.javaPrimitiveType,
                    android.graphics.PorterDuff.Mode::class.java
                ).hookBefore(skipCustomLogoTint)
            }
            runCatching {
                android.view.View::class.java.getMethod(
                    "draw",
                    Canvas::class.java
                ).hookBefore { param ->
                    val imageView = param.thisObject as? android.widget.ImageView
                        ?: return@hookBefore
                    if (isToolbarHostLogoView(imageView)) ensureToolbarLogoBeforeDraw(imageView)
                }
            }
            runCatching {
                android.view.View::class.java.getDeclaredMethod("onAttachedToWindow").apply {
                    isAccessible = true
                }.hookAfter { param ->
                    val imageView = param.thisObject as? android.widget.ImageView
                        ?: return@hookAfter
                    if (isToolbarHostLogoView(imageView)) scheduleToolbarLogoReapply(imageView)
                }
            }
            runCatching {
                android.view.View::class.java.getDeclaredMethod(
                    "onVisibilityChanged",
                    View::class.java,
                    Int::class.javaPrimitiveType
                ).apply { isAccessible = true }.hookAfter { param ->
                    val imageView = param.thisObject as? android.widget.ImageView
                        ?: return@hookAfter
                    if (isToolbarHostLogoView(imageView)) scheduleToolbarLogoReapply(imageView)
                }
            }
            runCatching {
                android.view.View::class.java.getDeclaredMethod(
                    "onConfigurationChanged",
                    android.content.res.Configuration::class.java
                ).apply { isAccessible = true }.hookAfter { param ->
                    val imageView = param.thisObject as? android.widget.ImageView
                        ?: return@hookAfter
                    if (isToolbarHostLogoView(imageView)) scheduleToolbarLogoReapply(imageView)
                }
            }
            runCatching {
                android.view.ViewGroup::class.java.getDeclaredMethod(
                    "onViewAdded",
                    View::class.java
                ).apply { isAccessible = true }.hookAfter { param ->
                    scheduleToolbarLogoReapplyInTree(param.args.getOrNull(0) as? View)
                }
            }
            runCatching {
                android.view.View::class.java.getDeclaredMethod(
                    "onLayout",
                    Boolean::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType
                ).apply { isAccessible = true }.hookAfter { param ->
                    val imageView = param.thisObject as? android.widget.ImageView
                        ?: return@hookAfter
                    if (isToolbarHostLogoView(imageView)) scheduleToolbarLogoReapply(imageView)
                }
            }
            Log.i("Success: Hook WeType keyboard logo")
        }.onFailure {
            Log.i("Failed: Hook WeType keyboard logo")
            Log.i(it)
        }
    }


    private fun hookSettingsBackButtonBackgroundAlpha() {
        runCatching {
            val backButtonClass = loadClassOrNull(WETYPE_SETTINGS_BACK_BUTTON_CLASS)
                ?: return@runCatching
            val drawableClass = loadClassOrNull(WETYPE_DRAWABLE_R_CLASS)
                ?: error("WeType drawable resources unavailable")
            val logoBackResId = drawableClass.getField("icon_toolbar_logoback").getInt(null)
            val setImageResource = backButtonClass.getMethod(
                "setImageResource",
                Int::class.javaPrimitiveType
            )
            setImageResource.hookBeforeAfter(
                before = { param ->
                    val view = param.thisObject as? View ?: return@hookBeforeAfter
                    if (param.args.getOrNull(0) == logoBackResId) {
                        settingsBackButtonContainers[view] = true
                    } else {
                        settingsBackButtonContainers.remove(view)
                    }
                },
                after = { param ->
                    scheduleSettingsBackButtonBackgroundAlpha(param.thisObject as? View)
                }
            )
            // AbstractC2015l.z0() installs ime_color_16 on this FrameLayout and then calls A.a().
            // Applying after A.a() therefore runs after the host background exists, while the
            // dedicated foreground child (the readable icon) remains untouched.
            backButtonClass.getMethod("a").hookAfter { param ->
                scheduleSettingsBackButtonBackgroundAlpha(param.thisObject as? View)
            }
            Log.i("Success: Hook settings back button background alpha")
        }.onFailure {
            Log.i("Failed: Hook settings back button background alpha")
            Log.i(it)
        }
    }

    private fun scheduleSettingsBackButtonBackgroundAlpha(view: View?) {
        view ?: return
        if (!isWhitelistedSettingsBackButtonContainer(view)) return
        view.post { applySettingsBackButtonBackgroundAlpha(view) }
        view.postDelayed({ applySettingsBackButtonBackgroundAlpha(view) }, 80L)
        view.postDelayed({ applySettingsBackButtonBackgroundAlpha(view) }, 240L)
    }

    private fun applySettingsBackButtonBackgroundAlpha(view: View) {
        if (!isWhitelistedSettingsBackButtonContainer(view)) return
        val background = view.background ?: return
        val desiredAlpha = WeTypeSettings.getToolbarIconBgOpacityXposed().coerceIn(0, 255)
        val target = runCatching { background.mutate() }.getOrElse { background }
        if (target.alpha == desiredAlpha) return
        target.alpha = desiredAlpha
        view.invalidate()
    }

    private fun isWhitelistedSettingsBackButtonContainer(view: View): Boolean =
        view.javaClass.name == WETYPE_SETTINGS_BACK_BUTTON_CLASS &&
            settingsBackButtonContainers[view] == true

    internal fun isToolbarLogoView(view: View?): Boolean = isToolbarHostLogoView(view)

    private fun isToolbarHostLogoView(view: View?): Boolean {
        val imageView = view as? android.widget.ImageView ?: return false
        val parent = imageView.parent as? View
        val ancestors = ArrayList<String>()
        var current = parent
        while (current != null) {
            ancestors += current.javaClass.name
            current = current.parent as? View
        }
        return ToolbarHostLogoPolicy.isExactHostLogo(
            ToolbarHostLogoPolicy.Identity(imageView.id, parent?.id, ancestors),
            expectedViewId = toolbarLogoViewId,
            expectedParentId = toolbarLogoParentId
        )
    }

    internal fun scheduleToolbarLogoReapplyInTree(root: View?) {
        root ?: return
        if (isToolbarLogoView(root)) {
            scheduleToolbarLogoReapply(root as android.widget.ImageView)
            return
        }
        val group = root as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            scheduleToolbarLogoReapplyInTree(group.getChildAt(index))
        }
    }

    private fun scheduleToolbarLogoReapply(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView)) return
        imageView.post { reapplyToolbarLogo(imageView) }
        imageView.postDelayed({ reapplyToolbarLogo(imageView) }, 80L)
        imageView.postDelayed({ reapplyToolbarLogo(imageView) }, 240L)
    }

    private fun reapplyToolbarLogo(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView)) return
        applyToolbarHostLogoTints(imageView)
        if (customLogoSetDepth.get() == true) return
        if (!WeTypeSettings.isAppearanceEnabledXposed()) {
            imageView.visibility = View.VISIBLE
            return
        }
        if (WeTypeSettings.isLogoHideEnabledXposed()) {
            imageView.visibility = View.INVISIBLE
            return
        }
        imageView.visibility = View.VISIBLE
        if (ensureCustomToolbarLogoApplied(imageView)) return
        if (WeTypeSettings.isForcePLogoEnabledXposed()) {
            applyForcePToolbarLogo(imageView)
        }
    }

    private fun ensureToolbarLogoBeforeDraw(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView)) return
        applyToolbarHostLogoTints(imageView)
        if (customLogoSetDepth.get() == true) return
        if (!WeTypeSettings.isAppearanceEnabledXposed()) {
            imageView.visibility = View.VISIBLE
            return
        }
        if (WeTypeSettings.isLogoHideEnabledXposed()) {
            imageView.visibility = View.INVISIBLE
            return
        }
        imageView.visibility = View.VISIBLE
        if (ensureCustomToolbarLogoApplied(imageView)) return
        if (WeTypeSettings.isForcePLogoEnabledXposed() && imageView.drawable !is WeTypeIconDrawable) {
            applyForcePToolbarLogo(imageView)
        }
    }

    private fun ensureCustomToolbarLogoApplied(imageView: android.widget.ImageView): Boolean {
        if (!isToolbarHostLogoView(imageView)) return false
        if (customLogoSetDepth.get() == true) return false
        val path = customToolbarLogoPath() ?: return false
        val identity = customToolbarLogoIdentity(path)
        val current = imageView.drawable as? CustomToolbarLogoDrawable
        if (current?.identity == identity) {
            if (!hasUsableCustomToolbarLogoDurableCopy(imageView.context, identity)) {
                Log.i("Diagnostic: Custom toolbar logo durable cache missing; re-resolving")
            } else {
                prepareCustomToolbarLogoView(imageView)
                current.startAnimation()
                return true
            }
        }
        val customLogo = createCustomToolbarLogoDrawable(imageView, path, identity) ?: return false
        applyCustomToolbarLogo(imageView, customLogo)
        return true
    }

    private fun applyCustomToolbarLogo(
        imageView: android.widget.ImageView,
        drawable: CustomToolbarLogoDrawable
    ) {
        if (!isToolbarHostLogoView(imageView)) return
        nativeToolbarHostLogoDrawables.remove(imageView)
        prepareCustomToolbarLogoView(imageView)
        customLogoSetDepth.set(true)
        try {
            imageView.setImageDrawable(drawable)
            drawable.startAnimation()
            startLogoAnimation(imageView, imageView.drawable ?: drawable)
        } finally {
            customLogoSetDepth.set(false)
        }
    }

    private fun applyForcePToolbarLogo(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView)) return
        nativeToolbarHostLogoDrawables.remove(imageView)
        val uiMode = imageView.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK
        val alpha = if (uiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
            LOGO_DARK_BG_ALPHA_FRACTION
        } else {
            LOGO_LIGHT_BG_ALPHA_FRACTION
        }
        customLogoSetDepth.set(true)
        try {
            imageView.visibility = View.VISIBLE
            imageView.setImageDrawable(WeTypeIconDrawable(alpha))
        } finally {
            customLogoSetDepth.set(false)
        }
    }

    private fun prepareCustomToolbarLogoView(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView)) return
        runCatching {
            imageView.visibility = View.VISIBLE
            imageView.alpha = 1f
            customLogoTintDepth.set(true)
            try {
                imageView.clearColorFilter()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    imageView.imageTintList = null
                    imageView.imageTintMode = null
                }
            } finally {
                customLogoTintDepth.set(false)
            }
            imageView.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        }
    }

    private fun toolbarHostLogoTintList(argb: Int): ColorStateList {
        val states = arrayOf(
            intArrayOf(-android.R.attr.state_enabled),
            intArrayOf(android.R.attr.state_pressed),
            intArrayOf(android.R.attr.state_selected),
            intArrayOf(android.R.attr.state_activated),
            intArrayOf(android.R.attr.state_enabled),
            intArrayOf()
        )
        return ColorStateList(states, ToolbarHostLogoPolicy.stateTintColors(argb))
    }

    private fun clearToolbarHostLogoForegroundTint(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView) || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return
        if (tintedToolbarHostLogoForegrounds.remove(imageView) == true) imageView.imageTintList = null
    }

    private fun applyToolbarHostLogoTints(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView) || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return
        val darkMode = isSystemDarkMode()
        val foregroundArgb = WeTypeSettings.resolveToolbarDrawableArgbXposed(darkMode, background = false)
        val isCustomForeground = imageView.drawable is CustomToolbarLogoDrawable ||
            imageView.drawable is WeTypeIconDrawable ||
            WeTypeSettings.isCustomLogoEnabledXposed()
        if (foregroundArgb != null && !isCustomForeground && nativeToolbarHostLogoDrawables[imageView] == true) {
            imageView.imageTintList = toolbarHostLogoTintList(foregroundArgb)
            tintedToolbarHostLogoForegrounds[imageView] = true
        } else if (foregroundArgb == null || isCustomForeground || nativeToolbarHostLogoDrawables[imageView] != true) {
            clearToolbarHostLogoForegroundTint(imageView)
        }
        val directParent = imageView.parent as? View ?: return
        val backgroundArgb = WeTypeSettings.resolveToolbarDrawableArgbXposed(darkMode, background = true)
        if (backgroundArgb != null) {
            directParent.backgroundTintList = toolbarHostLogoTintList(backgroundArgb)
            tintedToolbarHostLogoBackgrounds[directParent] = true
        } else if (tintedToolbarHostLogoBackgrounds.remove(directParent) == true) {
            directParent.backgroundTintList = null
        }
    }

    private fun customToolbarLogoPath(): String? {
        if (!WeTypeSettings.isCustomLogoEnabledXposed()) return null
        return WeTypeSettings.getCustomLogoPathXposed().takeIf { it.isNotBlank() }
    }

    private fun customToolbarLogoIdentity(path: String): String {
        val file = File(path)
        val length = runCatching { if (file.isFile) file.length() else -1L }.getOrDefault(-1L)
        val modified = runCatching { if (file.isFile) file.lastModified() else -1L }.getOrDefault(-1L)
        return "$path|${WeTypeSettings.getCustomLogoNameXposed()}|$length|$modified"
    }

    private fun createCustomToolbarLogoDrawable(
        imageView: android.widget.ImageView,
        path: String,
        identity: String
    ): CustomToolbarLogoDrawable? {
        val directFile = File(path)
        val direct = decodeCustomToolbarLogoFile(directFile, imageView.resources)?.also {
            copyCustomToolbarLogoToDurableCache(imageView.context, directFile, identity)
        }
        val decoded = direct
            ?: decodeCustomToolbarLogoFromRemoteFile(imageView.context, imageView.resources, identity)
            ?: decodeCustomToolbarLogoFromProvider(imageView.context, imageView.resources, identity)
            ?: return null
        return wrapCustomToolbarLogoDrawable(decoded, imageView.resources, identity)
    }

    private fun decodeCustomToolbarLogoFile(file: File, resources: Resources): Drawable? = runCatching {
        if (!file.isFile || !file.canRead()) return@runCatching null
        decodeCustomToolbarLogoDrawable(file, resources)
    }.onFailure {
        Log.i("Failed: Load custom toolbar logo directly")
        Log.i(it)
    }.getOrNull()

    private fun decodeCustomToolbarLogoFromRemoteFile(
        context: Context,
        resources: Resources,
        identity: String
    ): Drawable? {
        val cacheFile = File(
            context.filesDir,
            "wetyper_toolbar_logo_${java.lang.Integer.toHexString(identity.hashCode())}${customLogoCacheExtension(identity)}"
        )
        if (!cacheFile.isFile || cacheFile.length() <= 0L) {
            val copied = runCatching {
                HookEnvironment.openRemoteFile("toolbar_logo").use { descriptor ->
                    FileInputStream(descriptor.fileDescriptor).use { input ->
                        val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
                        FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
                        if (tempFile.length() <= 0L) return@runCatching false
                        if (cacheFile.exists()) cacheFile.delete()
                        tempFile.renameTo(cacheFile)
                    }
                }
            }.onFailure {
                Log.i("Failed: Refresh custom toolbar logo from remote file; using host cache")
                Log.i(it)
            }.getOrDefault(false)
            if (!copied && (!cacheFile.isFile || cacheFile.length() <= 0L)) return null
        }
        return runCatching { decodeCustomToolbarLogoDrawable(cacheFile, resources) }.getOrNull()
    }

    private fun decodeCustomToolbarLogoFromProvider(
        context: Context,
        resources: Resources,
        identity: String
    ): Drawable? {
        val uri = Uri.parse("content://com.kevcore.wetyper.font-provider/toolbar_logo")
        val cacheFile = File(
            context.filesDir,
            "wetyper_toolbar_logo_${java.lang.Integer.toHexString(identity.hashCode())}${customLogoCacheExtension(identity)}"
        )
        if (cacheFile.isFile && cacheFile.length() > 0L) {
            return runCatching { decodeCustomToolbarLogoDrawable(cacheFile, resources) }.getOrNull()
        }
        val now = SystemClock.uptimeMillis()
        if (!NpResourceLifecyclePolicy.shouldAttemptProvider(now, customLogoProviderRetryAfterUptimeMs, false)) return null
        val refreshed = runCatching {
            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            if (tempFile.length() <= 0L) return@runCatching false
            if (cacheFile.exists()) cacheFile.delete()
            tempFile.renameTo(cacheFile)
        }.onFailure {
            customLogoProviderRetryAfterUptimeMs = NpResourceLifecyclePolicy.nextProviderRetryAfterUptime(
                SystemClock.uptimeMillis(),
                hasUsableCustomToolbarLogoDurableCopy(context, identity)
            )
            Log.i("Failed: Refresh custom toolbar logo from provider; using host cache")
            Log.i(it)
        }.getOrDefault(false)
        if (refreshed) customLogoProviderRetryAfterUptimeMs = 0L
        if (!refreshed && (!cacheFile.isFile || cacheFile.length() <= 0L)) return null
        return runCatching { decodeCustomToolbarLogoDrawable(cacheFile, resources) }.getOrNull()
    }

    private fun decodeCustomToolbarLogoDrawable(file: File, resources: Resources): Drawable? {
        if (file.name.endsWith(".xml", ignoreCase = true)) {
            return decodeCustomToolbarLogoXml(file, resources)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        return BitmapDrawable(resources, bitmap).apply { setDither(true) }
    }

    private fun decodeCustomToolbarLogoXml(file: File, resources: Resources): Drawable? = runCatching {
        decodeCustomToolbarLogoXmlAttempt(file, resources, preferVector = true)
            ?: decodeCustomToolbarLogoXmlAttempt(file, resources, preferVector = false)
            ?: decodeCustomToolbarLogoXmlAttempt(file, Resources.getSystem(), preferVector = true)
            ?: decodeCustomToolbarLogoXmlAttempt(file, Resources.getSystem(), preferVector = false)
    }.onFailure {
        Log.i("Failed: Decode custom toolbar logo xml")
        Log.i(it)
    }.getOrNull()

    private fun decodeCustomToolbarLogoXmlAttempt(
        file: File,
        resources: Resources,
        preferVector: Boolean
    ): Drawable? = runCatching {
        file.inputStream().use { input ->
            val parser = Xml.newPullParser()
            parser.setInput(input, null)
            var type = parser.next()
            while (type != org.xmlpull.v1.XmlPullParser.START_TAG &&
                type != org.xmlpull.v1.XmlPullParser.END_DOCUMENT
            ) {
                type = parser.next()
            }
            if (type != org.xmlpull.v1.XmlPullParser.START_TAG) return@runCatching null
            val rootName = parser.name.orEmpty()
            val attrs = Xml.asAttributeSet(parser)
            val drawable = (if (preferVector && rootName == "vector" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                android.graphics.drawable.VectorDrawable
                    .createFromXmlInner(resources, parser, attrs, null)
            } else {
                Drawable.createFromXmlInner(resources, parser, attrs, null)
            }).mutate()
            wrapToolbarLogoDrawable(drawable, resources)
        }
    }.onFailure {
        Log.i("Failed: Decode custom toolbar logo xml attempt preferVector=$preferVector")
        Log.i(it)
    }.getOrNull()

    private fun wrapToolbarLogoDrawable(drawable: Drawable, resources: Resources): Drawable {
        if (drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) return drawable
        return IntrinsicLogoDrawable(drawable, toolbarLogoFallbackSizePx(resources))
    }

    private fun wrapCustomToolbarLogoDrawable(
        drawable: Drawable,
        resources: Resources,
        identity: String
    ): CustomToolbarLogoDrawable =
        CustomToolbarLogoDrawable(
            drawable.mutate(),
            identity,
            toolbarLogoFallbackSizePx(resources)
        )

    private fun toolbarLogoFallbackSizePx(resources: Resources): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            24f,
            resources.displayMetrics
        ).roundToInt()
    }

    private fun customLogoCacheExtension(identity: String): String {
        val lower = identity.lowercase()
        return when {
            lower.contains(".gif") -> ".gif"
            lower.contains(".png") -> ".png"
            lower.contains(".webp") -> ".webp"
            lower.contains(".xml") -> ".xml"
            lower.contains(".jpg") || lower.contains(".jpeg") -> ".jpg"
            else -> ".img"
        }
    }

    private fun copyCustomToolbarLogoToDurableCache(context: Context, source: File, identity: String) {
        if (!source.isFile || source.length() <= 0L) return
        val cacheFile = File(
            context.filesDir,
            "wetyper_toolbar_logo_${java.lang.Integer.toHexString(identity.hashCode())}${customLogoCacheExtension(identity)}"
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
            Log.i("Failed: Persist custom toolbar logo durable host cache")
            Log.i(it)
        }
    }

    private fun hasUsableCustomToolbarLogoDurableCopy(context: Context, identity: String): Boolean {
        val file = File(
            context.filesDir,
            "wetyper_toolbar_logo_${java.lang.Integer.toHexString(identity.hashCode())}${customLogoCacheExtension(identity)}"
        )
        return NpResourceLifecyclePolicy.isUsableDurableCopy(file.isFile, file.length())
    }

    private fun startLogoAnimation(imageView: android.widget.ImageView, drawable: Drawable?) {
        val animatable = drawable as? Animatable ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && drawable is android.graphics.drawable.AnimatedImageDrawable) {
                drawable.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
            }
            animatable.start()
            imageView.invalidate()
            imageView.postDelayed({
                runCatching {
                    (imageView.drawable as? Animatable)?.start()
                    imageView.invalidate()
                }
            }, 120L)
        }
    }

    /**
     * Resolves the resource IDs of every "dark" keyboard-logo drawable from the host's R drawable
     * class by their stable source field names (e.g. ime_logo_green_dark, icon_logo_grey_dark).
     *
     * This is deliberately version-agnostic: it enumerates the R fields whose names identify a dark
     * logo variant rather than relying on the obfuscated resource entry names, which differ between
     * host releases (e.g. "j3" on 3.3.0 vs "j1" on 3.4.0). Returns an empty set if the class or
     * fields cannot be resolved, in which case the caller falls back to name/uiMode heuristics.
     */
    private fun resolveDarkLogoResIds(): Set<Int> {
        val rClass = loadClassOrNull(WETYPE_DRAWABLE_R_CLASS) ?: return emptySet()
        return rClass.declaredFields.asSequence()
            .filter { field ->
                val name = field.name.lowercase()
                Modifier.isStatic(field.modifiers) &&
                    field.type == Int::class.javaPrimitiveType &&
                    name.contains("logo") &&
                    name.endsWith("_dark")
            }
            .mapNotNull { field ->
                runCatching {
                    field.isAccessible = true
                    field.getInt(null)
                }.getOrNull()
            }
            .toSet()
    }

    private fun resolveHostLogoResIds(): Set<Int> {
        val rClass = loadClassOrNull(WETYPE_DRAWABLE_R_CLASS) ?: return emptySet()
        return rClass.declaredFields.asSequence()
            .filter { field ->
                Modifier.isStatic(field.modifiers) &&
                    field.type == Int::class.javaPrimitiveType &&
                    ToolbarHostLogoPolicy.isHostLogoDrawable(field.name)
            }
            .mapNotNull { field ->
                runCatching {
                    field.isAccessible = true
                    field.getInt(null)
                }.getOrNull()
            }
            .toSet()
    }

    private fun isDarkLogoResource(
        resId: Int,
        darkLogoResIds: Set<Int>,
        resources: Resources
    ): Boolean {
        if (resId in darkLogoResIds) return true
        // Fallback for host builds that keep readable resource entry names (the dark variants then
        // literally contain "dark", e.g. icon_logo_grey_dark).
        val resName = runCatching { resources.getResourceEntryName(resId) }.getOrNull().orEmpty()
        return resName.contains("dark", ignoreCase = true)
    }

    fun hookToolbarIconBackground() {
        runCatching {
            hookSettingsBackButtonBackgroundAlpha()
            val sClass = loadClassOrNull("com.tencent.wetype.plugin.hld.s") ?: return
            val containerId = sClass.getField("custom_toolbar_item_container_view").getInt(null)

            fun toolbarIdentity(resources: Resources, resId: Int): ToolbarDrawableTintPolicy.ResourceIdentity? {
                if (resId == 0) return null
                return runCatching {
                    val value = android.util.TypedValue()
                    resources.getValue(resId, value, true)
                    ToolbarDrawableTintPolicy.ResourceIdentity(
                        type = resources.getResourceTypeName(resId),
                        entryName = resources.getResourceEntryName(resId),
                        xmlPath = value.string?.toString(),
                        resourceName = resources.getResourceName(resId)
                    )
                }.getOrNull()
            }

            fun inToolbarScope(view: View?): Boolean {
                var current = view
                while (current != null) {
                    if (current.id == containerId) return true
                    current = current.parent as? View
                }
                return false
            }

            fun applyStateSafeTint(drawable: Drawable?, argb: Int?): Drawable? {
                if (drawable == null || argb == null) return drawable
                val wrapped = androidx.core.graphics.drawable.DrawableCompat.wrap(drawable.mutate())
                val colors = ToolbarDrawableTintPolicy.stateTintColors(argb)
                val states = arrayOf(
                    intArrayOf(-android.R.attr.state_enabled),
                    intArrayOf(android.R.attr.state_pressed),
                    intArrayOf()
                )
                androidx.core.graphics.drawable.DrawableCompat.setTintList(
                    wrapped,
                    android.content.res.ColorStateList(states, colors)
                )
                return wrapped
            }

            fun applyToolbarIconForeground(image: android.widget.ImageView) {
                if (toolbarDrawableTintDepth.get()) return
                if (!inToolbarScope(image) || isToolbarHostLogoView(image)) return
                val argb = WeTypeSettings.resolveToolbarDrawableArgbXposed(isSystemDarkMode(), background = false)
                    ?: return
                val tinted = applyStateSafeTint(image.drawable, argb) ?: return
                if (image.drawable === tinted) return
                toolbarDrawableTintDepth.set(true)
                try {
                    image.setImageDrawable(tinted)
                } finally {
                    toolbarDrawableTintDepth.set(false)
                }
            }

            fun applyToolbarIconBackground(view: View) {
                if (toolbarDrawableTintDepth.get()) return
                if (view.id != containerId) return
                val argb = WeTypeSettings.resolveToolbarDrawableArgbXposed(isSystemDarkMode(), background = true)
                if (argb == null) {
                    val legacyAlpha = WeTypeSettings.resolveLegacyToolbarBackgroundAlphaXposed() ?: return
                    view.background?.mutate()?.alpha = legacyAlpha
                    view.invalidate()
                    return
                }
                val tinted = applyStateSafeTint(view.background, argb) ?: return
                if (view.background === tinted) return
                toolbarDrawableTintDepth.set(true)
                try {
                    view.background = tinted
                } finally {
                    toolbarDrawableTintDepth.set(false)
                }
            }

            android.widget.ImageView::class.java.getMethod(
                "setImageResource", Int::class.javaPrimitiveType
            ).hookAfter { param ->
                if (toolbarDrawableTintDepth.get()) return@hookAfter
                val image = param.thisObject as? android.widget.ImageView ?: return@hookAfter
                val resId = param.args.getOrNull(0) as? Int ?: return@hookAfter
                val identity = toolbarIdentity(image.resources, resId) ?: return@hookAfter
                if (!ToolbarDrawableTintPolicy.shouldTint(identity, inToolbarScope(image), targetLayerConfirmed = true)) return@hookAfter
                applyToolbarIconForeground(image)
            }

            android.widget.ImageView::class.java.getMethod(
                "setImageDrawable", Drawable::class.java
            ).hookAfter { param ->
                val image = param.thisObject as? android.widget.ImageView ?: return@hookAfter
                applyToolbarIconForeground(image)
            }

            android.view.View::class.java.getMethod(
                "setBackgroundResource", Int::class.javaPrimitiveType
            ).hookAfter { param ->
                if (toolbarDrawableTintDepth.get()) return@hookAfter
                val view = param.thisObject as? View ?: return@hookAfter
                if (view.id != containerId) return@hookAfter
                val resId = param.args.getOrNull(0) as? Int ?: return@hookAfter
                val identity = toolbarIdentity(view.resources, resId) ?: return@hookAfter
                if (!ToolbarDrawableTintPolicy.shouldTint(identity, inToolbarScope(view), targetLayerConfirmed = true)) return@hookAfter
                applyToolbarIconBackground(view)
            }

            android.view.View::class.java.getMethod(
                "setBackground", Drawable::class.java
            ).hookAfter { param ->
                val view = param.thisObject as? View ?: return@hookAfter
                applyToolbarIconBackground(view)
            }

            // Drawable-only setters carry no trustworthy host resource identity. Keep them unchanged;
            // setBackgroundResource/setImageResource above are the fail-closed XML ownership boundary.
            Log.i("Success: Hook scoped WeType toolbar XML drawable tint")
        }.onFailure {
            Log.i("Failed: Hook scoped WeType toolbar XML drawable tint")
            Log.i(it)
        }
    }

    fun hookSettingKeyboardOpaqueBackground() {
    }

    private fun ensureCandidatePinyinMarginSync(view: View) {
        if (candidatePinyinMarginListeners.containsKey(view)) return
        val layoutListener = View.OnLayoutChangeListener { changedView, _, _, _, _, _, _, _, _ ->
            applyCandidatePinyinLeftMargin(changedView)
        }
        val attachStateListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                applyCandidatePinyinLeftMargin(v)
            }

            override fun onViewDetachedFromWindow(v: View) {
                candidatePinyinMarginListeners.remove(v)?.also { v.removeOnLayoutChangeListener(it) }
                candidatePinyinBaseTopPaddingPx.remove(v)
                candidatePinyinBaseBottomPaddingPx.remove(v)
                v.removeOnAttachStateChangeListener(this)
            }
        }
        view.addOnLayoutChangeListener(layoutListener)
        view.addOnAttachStateChangeListener(attachStateListener)
        candidatePinyinMarginListeners[view] = layoutListener
    }

    private fun resolveCandidateItemRootClass(
        scrollViewClass: Class<*> = loadClassOrNull(CANDIDATE_SCROLL_VIEW_CLASS)
            ?: error("Failed to load candidate scroll view")
    ): Class<*> {
        resolvedCandidateItemRootClass?.let { return it }
        return scrollViewClass.declaredClasses.firstOrNull { nestedClass ->
            nestedClass.superclass?.name?.startsWith(CANDIDATE_SELF_VIEW_PACKAGE) == true &&
                nestedClass.declaredConstructors.any { constructor ->
                    constructor.parameterTypes.contentEquals(arrayOf(Context::class.java))
                } &&
                nestedClass.declaredFields.any { field ->
                    field.type.enclosingClass == scrollViewClass
                }
        }?.also { resolvedCandidateItemRootClass = it }
            ?: error("Failed to resolve candidate item root class")
    }

    private fun resolveCandidateSelfViewBaseClass(): Class<*> {
        resolvedCandidateSelfViewBaseClass?.let { return it }
        val itemRootClass = resolveCandidateItemRootClass()
        return generateSequence(itemRootClass as Class<*>?) { it.superclass }
            .firstOrNull { candidateClass ->
                candidateClass.name.startsWith(CANDIDATE_SELF_VIEW_PACKAGE) &&
                    runCatching { resolveCandidateBackgroundDrawMethod(candidateClass) }.isSuccess
            }?.also { resolvedCandidateSelfViewBaseClass = it }
            ?: error("Failed to resolve candidate self view base class")
    }

    private fun resolveCandidateBackgroundDrawMethod(owner: Class<*>): Method = owner.findMethod {
        Modifier.isPrivate(modifiers) && returnType == Void.TYPE &&
            parameterTypes.contentEquals(
                arrayOf(Context::class.java, Canvas::class.java, Rect::class.java)
            )
    }

    private fun resolveKotlinPropertySetter(owner: Class<*>, propertyName: String): Method? {
        owner.declaredMethods.firstOrNull { method ->
            method.name == "set${propertyName.replaceFirstChar { it.uppercase() }}" &&
                method.returnType == Void.TYPE &&
                method.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType))
        }?.let { method ->
            method.isAccessible = true
            return method
        }
        val metadata = owner.declaredAnnotations.firstOrNull {
            it.annotationClass.java.name == "kotlin.Metadata"
        } ?: return null
        val data2 = runCatching {
            @Suppress("UNCHECKED_CAST")
            metadata.annotationClass.java.getMethod("d2").invoke(metadata) as Array<String>
        }.getOrNull() ?: return null
        val propertyIndex = data2.indexOf(propertyName)
        if (propertyIndex < 0) return null
        return (propertyIndex - 1 downTo maxOf(0, propertyIndex - 4)).asSequence()
            .map { data2[it] }
            .flatMap { methodName ->
                owner.declaredMethods.asSequence().filter { method ->
                    method.name == methodName && method.returnType == Void.TYPE &&
                        method.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType))
                }
            }.firstOrNull()?.also { it.isAccessible = true }
    }

    private fun applyCandidateBackgroundLeftMargin(
        itemRoot: Any,
        position: Int,
        setInsetMethod: Method,
        contextMethod: Method
    ) {
        if (position < 0 || !isNormalCandidateItemRoot(itemRoot)) return
        val baseLeftPaddingPx = candidateItemRootBaseLeftPaddingPx[itemRoot] ?: 0
        val context = runCatching { contextMethod.invoke(itemRoot) as? Context }.getOrNull()
            ?: return
        val targetLeftPaddingPx = baseLeftPaddingPx + if (position == 0) {
            resolveCandidateBackgroundLeftMarginPx(context)
        } else 0
        if (candidateItemRootAppliedLeftPaddingPx[itemRoot] == targetLeftPaddingPx) return
        candidateMarginInsetWriteDepth.set((candidateMarginInsetWriteDepth.get() ?: 0) + 1)
        try {
            setInsetMethod.invoke(itemRoot, targetLeftPaddingPx, null, null, null)
            candidateItemRootAppliedLeftPaddingPx[itemRoot] = targetLeftPaddingPx
        } finally {
            candidateMarginInsetWriteDepth.set((candidateMarginInsetWriteDepth.get() ?: 1) - 1)
        }
    }

    private fun applyCandidatePinyinLeftMargin(view: View) {
        val startPadding = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCandidatePinyinLeftMarginDpXposed().toFloat(),
            view.resources.displayMetrics
        ).roundToInt()
        val baseTopPadding = candidatePinyinBaseTopPaddingPx.getOrPut(view) { view.paddingTop }
        val baseBottomPadding = candidatePinyinBaseBottomPaddingPx.getOrPut(view) { view.paddingBottom }
        val topPadding = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCandidatePinyinTopPaddingDpXposed().toFloat(),
            view.resources.displayMetrics
        ).roundToInt() + baseTopPadding
        val bottomPadding = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCandidatePinyinBottomPaddingDpXposed().toFloat(),
            view.resources.displayMetrics
        ).roundToInt() + baseBottomPadding
        if (view.paddingStart == startPadding && view.paddingTop == topPadding && view.paddingBottom == bottomPadding) return
        view.setPaddingRelative(
            startPadding,
            topPadding,
            view.paddingEnd,
            bottomPadding
        )
    }

    private fun resolveCandidateBackgroundLeftMarginPx(context: Context): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCandidateBackgroundLeftMarginDpXposed().toFloat(),
            context.resources.displayMetrics
        ).roundToInt()
    }

    private fun replaceColor(
        colorResId: Int,
        color: Int,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Int {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return color
        staticColorReplacements[colorResId]?.let { return it }
        val group = dynamicColorReplacements[colorResId] ?: return color
        return resolvedGroupColor(group, color)
    }

    private fun replaceTypedValue(
        typedValue: TypedValue,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return false
        val colorResId = typedValue.resourceId.takeIf { it != 0 } ?: return false
        val replacementColor = staticColorReplacements[colorResId]
            ?: dynamicColorReplacements[colorResId]?.let { group ->
                resolvedGroupColor(group, typedValue.data)
            }
            ?: return false

        typedValue.type = when (Color.alpha(replacementColor)) {
            0xFF -> TypedValue.TYPE_INT_COLOR_RGB8
            else -> TypedValue.TYPE_INT_COLOR_ARGB8
        }
        typedValue.data = replacementColor
        typedValue.assetCookie = 0
        typedValue.resourceId = 0
        typedValue.string = null
        return true
    }

    private fun replaceDrawable(
        resources: Resources,
        drawableResId: Int,
        theme: Resources.Theme?,
        drawableReplacements: Map<Int, Int>,
        getModuleResources: (Resources) -> Resources
    ): Drawable? {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return null
        val replacementResId = drawableReplacements[drawableResId] ?: return null
        val replacementDrawable = runCatching {
            getModuleResources(resources).getDrawable(replacementResId, null)
        }.getOrElse {
            Log.i("Fallback: create WeType gradient drawable in code")
            Log.i(it)
            createFallbackGradientDrawable(resources, drawableResId)
        }
        return replacementDrawable.constantState?.newDrawable(resources, theme)?.mutate()
            ?: replacementDrawable.mutate()
    }

    private fun createFallbackGradientDrawable(resources: Resources, drawableResId: Int): Drawable {
        val resName = runCatching { resources.getResourceEntryName(drawableResId) }.getOrNull().orEmpty()
        val isDark = resName.contains("dark", ignoreCase = true)
        return if (isDark) {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF202020.toInt(), 0xFF202020.toInt())
            )
        } else {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFFE5E6EB.toInt(), 0xFFD5D7DD.toInt())
            )
        }
    }

    private fun replaceColorStateList(
        colorResId: Int,
        colorStateList: ColorStateList,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): ColorStateList {
        val replacedColor = replaceColor(colorResId, colorStateList.defaultColor, staticColorReplacements, dynamicColorReplacements)
        if (replacedColor == colorStateList.defaultColor) return colorStateList
        return ColorStateList.valueOf(replacedColor)
    }

    private fun shouldReplaceDrawable(
        resources: Resources,
        drawableResId: Int,
        drawableReplacements: Map<Int, Int>
    ): Boolean = drawableResId in drawableReplacements && isWeTypeResource(resources, drawableResId)

    private fun shouldReplaceColor(
        resources: Resources,
        colorResId: Int,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean = isTargetColorResource(
        colorResId,
        staticColorReplacements,
        dynamicColorReplacements
    ) && isWeTypeResource(resources, colorResId)

    private fun shouldReplaceTypedValue(
        resources: Resources,
        typedValue: TypedValue,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean = isTargetWeTypeTypedValue(
        resources,
        typedValue,
        staticColorReplacements,
        dynamicColorReplacements
    )

    private fun isTargetWeTypeTypedValue(
        resources: Resources,
        typedValue: TypedValue,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean {
        val colorResId = typedValue.resourceId.takeIf { it != 0 } ?: return false
        return isTargetColorResource(colorResId, staticColorReplacements, dynamicColorReplacements) &&
            isWeTypeResource(resources, colorResId)
    }

    private fun isTargetColorResource(
        colorResId: Int,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean = colorResId in staticColorReplacements || colorResId in dynamicColorReplacements

    private fun hookThemeStyledAttributes(
        resolvedThemeAttrs: Map<Int, WeTypeAppearanceColorGroup>
    ) {
        runCatching {
            Resources.Theme::class.java.getMethod("obtainStyledAttributes", IntArray::class.java)
                .hookAfter { param ->
                    val theme = param.thisObject as? Resources.Theme ?: return@hookAfter
                    val resources = theme.resources
                    val typedArray = param.result as? TypedArray ?: return@hookAfter
                    val attrs = param.args[0] as? IntArray ?: return@hookAfter
                    if (!containsTargetWeTypeThemeAttr(resources, attrs, resolvedThemeAttrs)) return@hookAfter
                    typedArrayAttributeCache[typedArray] = attrs.copyOf()
                }
        }
        runCatching {
            Resources.Theme::class.java.getMethod(
                "obtainStyledAttributes",
                Int::class.javaPrimitiveType,
                IntArray::class.java
            ).hookAfter { param ->
                val theme = param.thisObject as? Resources.Theme ?: return@hookAfter
                val resources = theme.resources
                val typedArray = param.result as? TypedArray ?: return@hookAfter
                val attrs = param.args[1] as? IntArray ?: return@hookAfter
                if (!containsTargetWeTypeThemeAttr(resources, attrs, resolvedThemeAttrs)) return@hookAfter
                typedArrayAttributeCache[typedArray] = attrs.copyOf()
            }
        }
        runCatching {
            Resources.Theme::class.java.getMethod(
                "obtainStyledAttributes",
                android.util.AttributeSet::class.java,
                IntArray::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            ).hookAfter { param ->
                val theme = param.thisObject as? Resources.Theme ?: return@hookAfter
                val resources = theme.resources
                val typedArray = param.result as? TypedArray ?: return@hookAfter
                val attrs = param.args[1] as? IntArray ?: return@hookAfter
                if (!containsTargetWeTypeThemeAttr(resources, attrs, resolvedThemeAttrs)) return@hookAfter
                typedArrayAttributeCache[typedArray] = attrs.copyOf()
            }
        }
    }

    private fun replaceThemeAttributeTypedValue(
        attrResId: Int,
        typedValue: TypedValue,
        resolvedThemeAttrs: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return false
        val group = resolvedThemeAttrs[attrResId] ?: return false
        val replacementColor = resolvedGroupColor(group, typedValue.data)
        typedValue.type = when (Color.alpha(replacementColor)) {
            0xFF -> TypedValue.TYPE_INT_COLOR_RGB8
            else -> TypedValue.TYPE_INT_COLOR_ARGB8
        }
        typedValue.data = replacementColor
        typedValue.assetCookie = 0
        typedValue.resourceId = 0
        typedValue.string = null
        return true
    }

    private fun replaceThemeAttributeColor(
        typedArray: TypedArray, 
        index: Int,
        color: Int,
        resolvedThemeAttrs: Map<Int, WeTypeAppearanceColorGroup>
    ): Int? {
        if (!WeTypeSettings.isAppearanceEnabledXposed()) return null
        val attrIds = typedArrayAttributeCache[typedArray] ?: return null
        val attrResId = attrIds.getOrNull(index) ?: return null
        val group = resolvedThemeAttrs[attrResId] ?: return null
        return resolvedGroupColor(group, color)
    }

    private fun resolvedGroupColor(group: WeTypeAppearanceColorGroup, sourceColor: Int): Int {
        val params = appearanceColorParams(group)
        return when (params.mode) {
            WeTypeAppearanceColorMode.Direct -> params.userColor
            WeTypeAppearanceColorMode.HueShift -> tintToAccent(
                sourceColor = sourceColor,
                params = params
            )
        }
    }

    private fun appearanceColorParams(group: WeTypeAppearanceColorGroup): AppearanceColorParams {
        val appearanceColors = WeTypeSettings.getAppearanceColorsXposed()
        val cachedColors = cachedAppearanceColors
        if (appearanceColors === cachedColors) {
            cachedAppearanceColorParams[group.id]?.let { return it }
        }

        synchronized(appearanceColorParamsLock) {
            if (appearanceColors !== cachedAppearanceColors) {
                cachedAppearanceColorParams = buildAppearanceColorParams(appearanceColors)
                cachedAppearanceColors = appearanceColors
            }
            cachedAppearanceColorParams[group.id]?.let { return it }

            val params = buildAppearanceColorParam(
                group = group,
                userColor = appearanceColors[group.id] ?: group.defaultColor
            )
            cachedAppearanceColorParams = cachedAppearanceColorParams + (group.id to params)
            return params
        }
    }

    private fun buildAppearanceColorParams(
        appearanceColors: Map<String, Int>
    ): Map<String, AppearanceColorParams> {
        return WeTypeAppearanceColorGroups.groups.associate { group ->
            group.id to buildAppearanceColorParam(
                group = group,
                userColor = appearanceColors[group.id] ?: group.defaultColor
            )
        }
    }

    private fun buildAppearanceColorParam(
        group: WeTypeAppearanceColorGroup,
        userColor: Int
    ): AppearanceColorParams {
        if (group.colorMode == WeTypeAppearanceColorMode.Direct) {
            return AppearanceColorParams(
                mode = group.colorMode,
                userColor = userColor
            )
        }

        val defaultHsv = FloatArray(3)
        val targetHsv = FloatArray(3)
        Color.colorToHSV(group.defaultColor, defaultHsv)
        Color.colorToHSV(userColor, targetHsv)
        return AppearanceColorParams(
            mode = group.colorMode,
            userColor = userColor,
            targetHue = targetHsv[0],
            deltaSaturation = targetHsv[1] - defaultHsv[1],
            deltaValue = targetHsv[2] - defaultHsv[2]
        )
    }

    private fun tintToAccent(sourceColor: Int, params: AppearanceColorParams): Int {
        val sourceHsv = obtainHsvScratch()
        Color.colorToHSV(sourceColor, sourceHsv)

        sourceHsv[0] = params.targetHue
        sourceHsv[1] = (sourceHsv[1] + params.deltaSaturation).coerceIn(0f, 1f)
        sourceHsv[2] = (sourceHsv[2] + params.deltaValue).coerceIn(0f, 1f)
        return Color.HSVToColor(Color.alpha(sourceColor), sourceHsv)
    }

    private fun obtainHsvScratch(): FloatArray {
        return hsvScratchThreadLocal.get()!!
    }

    private fun containsTargetWeTypeThemeAttr(
        resources: Resources,
        attrs: IntArray,
        resolvedThemeAttrs: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean {
        return attrs.any { attrResId ->
            isTargetWeTypeThemeAttr(resources, attrResId, resolvedThemeAttrs)
        }
    }

    private fun isTargetWeTypeThemeAttr(
        resources: Resources,
        attrResId: Int,
        resolvedThemeAttrs: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean {
        return attrResId in resolvedThemeAttrs && isWeTypeResource(resources, attrResId)
    }

    private fun isWeTypeResource(resources: Resources, resId: Int): Boolean {
        if (resId == 0) return false
        val cache = synchronized(resourcePackageCache) {
            resourcePackageCache.getOrPut(resources) { mutableMapOf() }
        }
        synchronized(cache) {
            cache[resId]
        }?.let { return it }

        val isWeTypeResource = runCatching {
            resources.getResourcePackageName(resId) == WETYPE_RESOURCE_PACKAGE
        }.getOrDefault(false)
        synchronized(cache) {
            cache[resId] = isWeTypeResource
        }
        return isWeTypeResource
    }

    private fun withForcedAlpha(color: Int, alpha: Int): Int = Color.argb(
        alpha.coerceIn(0, 255),
        Color.red(color),
        Color.green(color),
        Color.blue(color)
    )
}
