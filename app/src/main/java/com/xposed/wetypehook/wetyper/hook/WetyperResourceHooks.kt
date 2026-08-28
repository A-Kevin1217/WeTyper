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
import android.util.Base64
import android.util.LruCache
import android.util.TypedValue
import android.util.Xml
import android.view.InflateException
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import com.kevcore.wetyper.CandidateAppearanceScopePolicy
import com.kevcore.wetyper.LongPressSymbolReplacementPolicy
import com.kevcore.wetyper.ModernActionSettings
import com.kevcore.wetyper.FontLayoutCoveragePolicy
import com.kevcore.wetyper.ImeActionKeyColorRuntime
import com.kevcore.wetyper.ImeActionKeyRolePolicy
import com.kevcore.wetyper.KeyDisplayCustomizationPolicy
import com.kevcore.wetyper.KeyLayoutCustomizationPolicy
import com.kevcore.wetyper.KeySurfaceOwnershipPolicy
import com.kevcore.wetyper.HostKeyThemeAttrPolicy
import com.kevcore.wetyper.KeyBorderSeparatorPolicy
import com.kevcore.wetyper.ModernVoiceUiHooks
import com.kevcore.wetyper.EmojiKeyIdentityPolicy
import com.kevcore.wetyper.ModernSwipeHooks
import com.kevcore.wetyper.NpResourceLifecyclePolicy
import com.kevcore.wetyper.NumberSwitchIdentityPolicy
import com.kevcore.wetyper.QwertyUpSymbolScopePolicy
import com.kevcore.wetyper.SwipeImageCache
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
import com.xposed.wetypehook.xposed.hookReturnConstant
import com.xposed.wetypehook.xposed.invokeMethodAs
import com.xposed.wetypehook.xposed.loadClassOrNull
import com.xposed.wetypehook.xposed.setBooleanField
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
import com.xposed.wetypehook.wetype.settings.DARK_SEARCH_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_FUNCTION_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEARCH_KEY_SHADOW_COLOR_GROUP_ID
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
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.result.FieldData
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

internal object WeTypeResourceHooks {
    private const val WETYPE_CANONICAL_RESOURCE_PACKAGE = "com.tencent.wetype"
    private const val WETYPE_DRAWABLE_R_CLASS = "com.tencent.wetype.plugin.hld.r"
    private const val WETYPE_COLOR_R_CLASS = "com.tencent.wetype.plugin.hld.p"
    private const val WETYPE_ATTR_R_CLASS = "com.tencent.wetype.plugin.hld.o"
    private const val WETYPE_ID_R_CLASS = "com.tencent.wetype.plugin.hld.s"
    private const val KEY_DATA_CLASS =
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.bean.KeyData"
    private const val WETYPE_KEYBOARD_SELFDRAW_PREFIX =
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw."
    private const val DRAWMETHOD_PACKAGE_SUFFIX = "drawmethod."
    private const val WETYPE_FLOAT_KEY_DIMEN_CONFIG_CLASS = "com.tencent.wetype.plugin.hld.floatview.l"
    private const val WETYPE_FLOAT_KEY_OUTLINE_CLASS = "com.tencent.wetype.plugin.hld.floatview.n"
    private const val WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS = "com.tencent.wetype.plugin.hld.floatview.p"
    private const val WETYPE_SETTINGS_BACK_BUTTON_CLASS = "com.tencent.wetype.plugin.hld.keyboard.A"
    private const val WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS = "com.tencent.wetype.plugin.hld.floatview.q"
    private const val WETYPE_RESOURCE_DIAG_TAG = "WeTyperDiag"
    // KeyData.bgCorner renders ~10dp smaller than its numeric value; offset the stored dp radius.
    private const val KEY_CORNER_BGCORNER_OFFSET = 10
    private const val FLOAT_POPUP_CORNER_SAFE_INSET_PX = 0.5f
    private const val UNRESOLVED_KEY_CORNER_PX = Int.MIN_VALUE
    // Background opacity fraction applied to the synthesized logo drawable. Dark logo variants use a
    // much lighter background so the white backing circle stays subtle against dark keyboards.
    private const val LOGO_LIGHT_BG_ALPHA_FRACTION = 0.9f
    private const val LOGO_DARK_BG_ALPHA_FRACTION = 0.2f
    private const val CANDIDATE_SELF_VIEW_PACKAGE =
        "com.tencent.wetype.plugin.hld.candidate.selfdraw.selfview."
    private const val CANDIDATE_SCROLL_VIEW_CLASS =
        "com.tencent.wetype.plugin.hld.candidate.selfdraw.scrollview.SelfDrawScrollView"
    private const val CANDIDATE_VIEW_CLASS =
        "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
    private const val CANDIDATE_ITEM_CONTAINER_ID_NAME = "candidate_item_container_rl"
    private const val CANDIDATE_ITEM_TEXT_ID_NAME = "candidate_item_text"
    private const val CANDIDATE_PINYIN_CONTAINER_ID_NAME = "strike_container_rl"
    private const val TOOLBAR_ITEM_CONTAINER_ID_NAME = "custom_toolbar_item_container_view"
    private const val TOOLBAR_ITEM_CLASS_HINT = ".toolbar."
    private const val HOST_RESOURCE_CLASS_PREFIX = "com.tencent.wetype.plugin.hld."
    private const val HOST_RESOURCE_CLASS_MAX_SIMPLE_NAME = 3
    private const val HOST_RESOURCE_CLASS_MIN_STATIC_INT_FIELDS = 8
    private val typedArrayAttributeCache = Collections.synchronizedMap(
        WeakHashMap<TypedArray, IntArray>()
    )
    private val resourcePackageCache = Collections.synchronizedMap(
        WeakHashMap<Resources, MutableMap<Int, Boolean>>()
    )
    @Volatile
    private var hostRuntimeResourcesCache: Resources? = null
    private val candidatePinyinMarginListeners = Collections.synchronizedMap(
        WeakHashMap<View, View.OnLayoutChangeListener>()
    )
    private val candidatePinyinAttachListeners = Collections.synchronizedMap(
        WeakHashMap<View, View.OnAttachStateChangeListener>()
    )
    private val candidatePinyinBaseTopPaddingPx = Collections.synchronizedMap(
        WeakHashMap<View, Int>()
    )
    private val candidatePinyinBaseBottomPaddingPx = Collections.synchronizedMap(
        WeakHashMap<View, Int>()
    )
    private val candidatePinyinBaseStartPaddingPx = Collections.synchronizedMap(
        WeakHashMap<View, Int>()
    )
    private val candidatePinyinBaseEndPaddingPx = Collections.synchronizedMap(
        WeakHashMap<View, Int>()
    )
    private data class CandidatePinyinPadding(
        val start: Int,
        val top: Int,
        val end: Int,
        val bottom: Int
    )
    private val candidatePinyinAppliedPaddingPx = Collections.synchronizedMap(
        WeakHashMap<View, CandidatePinyinPadding>()
    )
    private val candidateItemRootBaseLeftPaddingPx = Collections.synchronizedMap(
        WeakHashMap<Any, Int>()
    )
    private val candidateItemRootAppliedLeftPaddingPx = Collections.synchronizedMap(
        WeakHashMap<Any, Int>()
    )
    private data class CandidateBackgroundStyle(
        val firstCandidate: Boolean,
        val darkMode: Boolean,
        val observedHostColor: Int?,
        val settingsRevision: Long,
        val color: Int,
        val corner: Int
    )
    private data class CandidateTextStyle(
        val firstCandidate: Boolean,
        val darkMode: Boolean,
        val settingsRevision: Long,
        val color: Int
    )
    private val candidateBackgroundStyles = Collections.synchronizedMap(
        WeakHashMap<Any, CandidateBackgroundStyle>()
    )
    private val candidateTextStyles = Collections.synchronizedMap(
        WeakHashMap<Any, CandidateTextStyle>()
    )
    private val candidateStyleResources = Collections.synchronizedMap(
        WeakHashMap<Any, Resources>()
    )
    private val candidateBoundItemPositions = Collections.synchronizedMap(
        WeakHashMap<Any, Int>()
    )
    private val candidateFallbackFirstState = Collections.synchronizedMap(
        WeakHashMap<Any, Boolean>()
    )
    private val candidateOriginalCorners = Collections.synchronizedMap(
        WeakHashMap<Any, Int>()
    )
    private val candidateAppliedCorners = Collections.synchronizedMap(
        WeakHashMap<Any, Int>()
    )
    private val candidateCornerWriteDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private data class CandidateBindingDescriptor(
        val scrollViewClass: Class<*>,
        val itemRootClass: Class<*>,
        val selfViewBaseClass: Class<*>,
        val holderClass: Class<*>,
        val setInsetMethod: Method?,
        val positionMethod: Method?,
        val contextMethod: Method?,
        val holderItemRootMethod: Method,
        val bindingMethods: List<Method>,
        val attachItemMethods: List<Method>,
        val holderLookupMethods: List<Method>,
        val childLookupMethod: Method,
        val containerId: Int,
        val textId: Int?,
        val textClass: Class<*>?,
        val textColorGetter: Method?,
        val hostViewGetter: Method?,
        val cornerSetter: Method?,
        val legacyCornerField: Field?
    )
    private val candidateMarginInsetWriteDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    @Volatile
    private var resolvedCandidateItemRootClass: Class<*>? = null
    @Volatile
    private var resolvedCandidateSelfViewBaseClass: Class<*>? = null
    @Volatile
    private var resolvedCandidateBindingDescriptor: CandidateBindingDescriptor? = null
    @Volatile
    private var candidateBindingHookInstalled = false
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
    private data class ToolbarHostLogoState(
        val resourceId: Int? = null,
        val drawable: Drawable? = null
    )
    private val nativeToolbarHostLogoStates = Collections.synchronizedMap(
        WeakHashMap<android.widget.ImageView, ToolbarHostLogoState>()
    )
    private val tintedToolbarHostLogoForegrounds = Collections.synchronizedMap(
        WeakHashMap<android.widget.ImageView, Boolean>()
    )
    private val tintedToolbarHostLogoBackgrounds = Collections.synchronizedMap(
        WeakHashMap<View, Boolean>()
    )
    private val boundToolbarContainers = Collections.synchronizedMap(
        WeakHashMap<View, Boolean>()
    )
    private val tintedToolbarContainers = Collections.synchronizedMap(
        WeakHashMap<View, Boolean>()
    )
    @Volatile
    private var toolbarItemContainerId: Int = View.NO_ID
    private val hostDexClassNamesCache = ConcurrentHashMap<String, Set<String>>()
    private val shortNamedFeatureClassCache = ConcurrentHashMap<String, String>()
    private val floatViewOutlineOwnerClassCache = ConcurrentHashMap<String, String>()
    private val hoverSymbolSelectionMethodsCache =
        ConcurrentHashMap<String, List<HoverSymbolSelectionCandidate>>()
    private val t9SymbolDividerSemanticDrawerClassNamesBySource =
        ConcurrentHashMap<String, Set<String>>()
    @Volatile
    private var hostResourceClassCandidatesCache: List<Class<*>>? = null
    private val hostResourceFieldIdCache = ConcurrentHashMap<String, Int>()
    private val customLogoProviderRetryAfterByIdentity = ConcurrentHashMap<String, Long>()
    private val firstCandidateTextDrawDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val selfDrawTextDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    @Volatile
    private var numberSwitchCanvasTypefaceHookInstalled = false
    @Volatile
    private var punctuationOffsetCanvasHookInstalled = false
    @Volatile
    private var numberSwitchTextDrawerHookInstalled = false
    @Volatile
    private var firstCandidateTypefaceHookInstalled = false
    @Volatile
    private var candidateTextColorHookInstalled = false
    @Volatile
    private var candidateBackgroundAlphaHookInstalled = false
    @Volatile
    private var candidateBackgroundCornerHookInstalled = false
    @Volatile
    private var candidateBackgroundLeftMarginHookInstalled = false
    @Volatile
    private var candidatePinyinLeftMarginHookInstalled = false
    private val appearanceColorParamsLock = Any()
    private val hsvScratchThreadLocal = object : ThreadLocal<FloatArray>() {
        override fun initialValue(): FloatArray = FloatArray(3)
    }
    private val fontReplacementGuard = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    @Volatile
    private var createFromAssetFontAppliedLogged = false
    private var fontTypefaceResolver: (() -> Typeface?)? = null
    private var fontTypefaceStateKeyResolver: (() -> String)? = null
    @Volatile
    private var lastResolvedFontTypeface: Typeface? = null
    @Volatile
    private var lastResolvedFontTypefaceStateKey: String? = null
    @Volatile
    private var fontTypefaceGeneration: Long = 0L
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
    private val numberSwitchPaintTargets =
        Collections.synchronizedMap(WeakHashMap<Any, List<Paint>>())
    private val t9SymbolDividerPaintFieldsByClass = ConcurrentHashMap<Class<*>, List<Field>>()
    private val selfDrawDrawerTypeMethodByClass = ConcurrentHashMap<Class<*>, Method>()
    private val selfDrawDrawerTypeMethodMisses = Collections.synchronizedSet(mutableSetOf<Class<*>>())
    private val selfDrawDrawerKeyboardGetterByClass = ConcurrentHashMap<Class<*>, Method>()
    private val selfDrawDrawerKeyboardGetterMisses = Collections.synchronizedSet(mutableSetOf<Class<*>>())
    private val keyThemeActualHits = ConcurrentHashMap<KeyAttrRole, AtomicInteger>()
    private val keyThemeHitLogs = AtomicInteger(0)
    private val numberSwitchBindHits = AtomicInteger(0)
    private val numberSwitchDrawHits = AtomicInteger(0)
    private val t9DividerHits = AtomicInteger(0)
    @Volatile
    private var t9SymbolDividerPaintHookInstalled = false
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
    private var imeButtonFloatTextPersistenceLogged = false
    @Volatile
    private var floatviewMethodDiagnosticCount = 0
    private val floatviewMethodDiagnosticSignatures = Collections.synchronizedSet(mutableSetOf<String>())
    private val originalFloatTextsByKey = Collections.synchronizedMap(mutableMapOf<String, Set<String>>())
    private data class ImeButtonMainTextSnapshot(val keyId: String?, val text: String)
    private data class ImeButtonFloatTextSnapshot(val keyId: String, val text: String)
    private data class ImeButtonFillSnapshot(val role: KeyAttrRole?, val keyId: String?)
    private val imeButtonMainTextCache =
        Collections.synchronizedMap(WeakHashMap<Any, ImeButtonMainTextSnapshot>())
    private val imeButtonFloatTextCache =
        Collections.synchronizedMap(WeakHashMap<Any, ImeButtonFloatTextSnapshot>())
    private val imeButtonFloatTextLayoutGuards =
        Collections.synchronizedMap(WeakHashMap<View, View.OnLayoutChangeListener>())
    private val imeButtonLastKeyIds =
        Collections.synchronizedMap(WeakHashMap<Any, String>())
    private data class KeyDisplayIconConfig(
        val keyId: String,
        val path: String,
        val type: String,
        val resourceName: String,
        val resourceRef: String,
        val resourceId: Int
    )
    private val keyDisplayIconConfigCache = ConcurrentHashMap<String, KeyDisplayIconConfig>()
    private val keyDisplayIconByNormalizedKey = ConcurrentHashMap<String, KeyDisplayIconConfig>()
    private val keyDisplayVirtualIconByName = ConcurrentHashMap<String, KeyDisplayIconConfig>()
    private val keyDisplayVirtualIconByResId = ConcurrentHashMap<Int, KeyDisplayIconConfig>()
    private data class KeyDisplayButtonIconSnapshot(val keyId: String, val icon: KeyDisplayIconConfig)
    private val keyDisplayIconByButton =
        Collections.synchronizedMap(WeakHashMap<Any, KeyDisplayButtonIconSnapshot>())
    private val keyDisplayDrawableCache = object : LruCache<String, Drawable>(64) {
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Drawable, newValue: Drawable?) {
            if (newValue == null) SwipeImageCache.stop(oldValue)
        }
    }
    @Volatile
    private var keyDisplayVirtualIconSnapshotSignature: String? = null
    @Volatile
    private var keyDisplayJsonPatchLogged = false
    @Volatile
    private var keyLayoutJsonPatchLogged = false
    private val keyDisplayIconResolvedLogs = AtomicInteger(0)
    private val keyDisplayIconRuntimeHitLogs = AtomicInteger(0)
    @Volatile
    private var keyDisplayDrawableResourceHookInstalled = false
    private val imeButtonFillRoleCache =
        Collections.synchronizedMap(WeakHashMap<Any, ImeButtonFillSnapshot>())
    private val imeButtonFillDiagnosticKeys = Collections.synchronizedSet(mutableSetOf<String>())
    private val t9SymbolRailButtonCache =
        Collections.synchronizedMap(WeakHashMap<Any, Boolean>())
    @Volatile
    private var cachedKeyboardKeyCornerPx = UNRESOLVED_KEY_CORNER_PX
    @Volatile
    private var cachedKeyboardKeyVisualCornerPx = UNRESOLVED_KEY_CORNER_PX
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
        val resources: Resources?,
        val darkMode: Boolean,
        var fillApplied: Boolean = false
    )
    private val floatViewOutlineDrawScope = object : ThreadLocal<FloatViewOutlineDrawScope?>() {
        override fun initialValue(): FloatViewOutlineDrawScope? = null
    }
    private val selfDrawButtonClassResolutionLock = Any()
    @Volatile
    private var selfDrawButtonClassResolutionAttempted = false
    @Volatile
    private var resolvedSelfDrawButtonClass: Class<*>? = null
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
        getReplacementTypeface: () -> Typeface?,
        getReplacementTypefaceStateKey: () -> String = { "static" }
    ) {
        fontTypefaceResolver = getReplacementTypeface
        fontTypefaceStateKeyResolver = getReplacementTypefaceStateKey
        invalidateResolvedFontTypeface()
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

    fun currentFontTypeface(): Typeface {
        val stateKey = currentFontTypefaceStateKey()
        val cached = lastResolvedFontTypeface
        if (cached != null && stateKey == lastResolvedFontTypefaceStateKey) return cached
        return resolveFontTypeface(stateKey, force = false)
    }

    fun currentFontTypefaceGeneration(): Long = fontTypefaceGeneration

    fun onAppearanceRuntimeDisabled() {
        cachedAppearanceColors = null
        cachedAppearanceColorParams = emptyMap()
        cachedKeyboardKeyCornerPx = UNRESOLVED_KEY_CORNER_PX
        cachedKeyboardKeyVisualCornerPx = UNRESOLVED_KEY_CORNER_PX
        invalidateResolvedFontTypeface()
        originalFloatTextsByKey.clear()
        imeButtonMainTextCache.clear()
        imeButtonFloatTextCache.clear()
        imeButtonLastKeyIds.clear()
        imeButtonFillRoleCache.clear()
        candidateItemRootAppliedLeftPaddingPx.clear()
        candidateAppliedCorners.clear()
        candidatePinyinAppliedPaddingPx.clear()
        refreshBoundCandidateItems()
        refreshCandidatePinyinMargins()
        publishedHostSymbols.clear()
        refreshToolbarLogos()
        Log.i("Success: WeType appearance runtime disabled — resource caches cleared")
    }

    fun onAppearanceRuntimeReloaded() {
        cachedAppearanceColors = null
        cachedAppearanceColorParams = emptyMap()
        cachedKeyboardKeyCornerPx = UNRESOLVED_KEY_CORNER_PX
        cachedKeyboardKeyVisualCornerPx = UNRESOLVED_KEY_CORNER_PX
        imeButtonFillRoleCache.clear()
        if (ModernActionSettings.isCandidateAppearanceEnabled()) {
            candidateItemRootAppliedLeftPaddingPx.clear()
            candidatePinyinAppliedPaddingPx.clear()
            candidateAppliedCorners.clear()
            candidateBackgroundStyles.clear()
            candidateTextStyles.clear()
            candidateStyleResources.clear()
            candidateFallbackFirstState.clear()
            refreshBoundCandidateItems()
            refreshCandidatePinyinMargins()
        } else {
            clearCandidateAppearanceForHotReload()
        }
        if (isToolbarIconRuntimeEnabled()) refreshToolbarAppearance()
        if (isLogoFontRuntimeEnabled()) refreshToolbarLogos()
        onDisabledAppearanceSectionsReloaded()
        Log.i("Success: WeType appearance runtime reload — appearance and candidate caches cleared")
    }

    fun onDisabledAppearanceSectionsReloaded() {
        if (!ModernActionSettings.isCandidateAppearanceEnabled()) {
            clearCandidateAppearanceForHotReload()
        }
        if (!isToolbarIconRuntimeEnabled()) {
            refreshToolbarAppearance()
        }
        if (!isLogoFontRuntimeEnabled()) {
            invalidateResolvedFontTypeface()
            originalFloatTextsByKey.clear()
            imeButtonMainTextCache.clear()
            imeButtonFloatTextCache.clear()
            imeButtonLastKeyIds.clear()
            refreshToolbarLogos()
        }
    }

    /**
     * Config-reload boundary for font changes.  It re-resolves the active typeface after
     * WeTypeSettings.reloadXposedPreferences(), stores that result in the shared resolver cache,
     * and invalidates observed key-label views through ModernKeyLabelHooks.onFontConfigReload().
     */
    fun refreshFontTypeface() {
        val before = lastResolvedFontTypeface
        val beforeStateKey = lastResolvedFontTypefaceStateKey
        val stateKey = currentFontTypefaceStateKey()
        val resolved = resolveFontTypeface(stateKey, force = true)
        originalFloatTextsByKey.clear()
        imeButtonMainTextCache.clear()
        imeButtonFloatTextCache.clear()
        imeButtonLastKeyIds.clear()
        numberSwitchTypefaceAppliedLogged = false
        refreshBoundCandidateItems()
        Log.i(
            "Success: Refresh WeType font typeface generation=$fontTypefaceGeneration " +
                "stateChanged=${beforeStateKey != stateKey} changed=${before !== resolved}"
        )
    }

    private fun currentFontTypefaceStateKey(): String =
        runCatching { fontTypefaceStateKeyResolver?.invoke() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "static"

    private fun resolveFontTypeface(stateKey: String, force: Boolean): Typeface {
        val cached = lastResolvedFontTypeface
        if (!force && cached != null && stateKey == lastResolvedFontTypefaceStateKey) {
            return cached
        }
        val resolved = runCatching { fontTypefaceResolver?.invoke() }.getOrNull() ?: Typeface.DEFAULT
        lastResolvedFontTypeface = resolved
        lastResolvedFontTypefaceStateKey = stateKey
        fontTypefaceGeneration++
        return resolved
    }

    private fun invalidateResolvedFontTypeface() {
        lastResolvedFontTypeface = null
        lastResolvedFontTypefaceStateKey = null
        fontTypefaceGeneration++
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
                    if (!shouldPatchKeyboardJsonAsset(assetPath)) return@hookAfter
                    val source = param.result as? InputStream ?: return@hookAfter
                    param.result = patchKeyboardJsonAsset(assetPath, source)
                }
            }
            Log.i("Success: Hook reference num/123 keyboard JSON resource")
        }.onFailure {
            numberSwitchJsonHookInstalled = false
            Log.i("Failed: Hook reference num/123 keyboard JSON resource")
            Log.i(it)
        }
    }

    fun hookKeyDisplayCustomizationResources() {
        if (keyDisplayDrawableResourceHookInstalled) return
        keyDisplayDrawableResourceHookInstalled = true
        runCatching {
            refreshKeyDisplayVirtualIconRegistry()
            Resources::class.java.getMethod(
                "getIdentifier",
                String::class.java,
                String::class.java,
                String::class.java
            ).hookBefore { param ->
                if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return@hookBefore
                ensureKeyDisplayVirtualIconRegistryFresh()
                val name = (param.args.getOrNull(0) as? String)
                    ?.let(::normalizeKeyDisplayVirtualResourceLookupName)
                    ?: return@hookBefore
                val type = param.args.getOrNull(1) as? String
                if (type != null && !type.equals("drawable", ignoreCase = true)) return@hookBefore
                val config = keyDisplayVirtualIconByName[name] ?: return@hookBefore
                param.result = config.resourceId
            }

            fun replaceDrawable(param: HookParam) {
                if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return
                val resId = param.args.getOrNull(0) as? Int ?: return
                val config = keyDisplayVirtualIconByResId[resId] ?: return
                resolveKeyDisplayVirtualDrawable(config)?.let { param.result = it }
            }

            Resources::class.java.getMethod("getDrawable", Int::class.javaPrimitiveType)
                .hookBefore(::replaceDrawable)
            Resources::class.java.getMethod(
                "getDrawable",
                Int::class.javaPrimitiveType,
                Resources.Theme::class.java
            ).hookBefore(::replaceDrawable)
            runCatching {
                Resources::class.java.getMethod(
                    "getDrawableForDensity",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType
                ).hookBefore(::replaceDrawable)
            }
            runCatching {
                Resources::class.java.getMethod(
                    "getDrawableForDensity",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Resources.Theme::class.java
                ).hookBefore(::replaceDrawable)
            }
            TypedArray::class.java.getMethod("getDrawable", Int::class.javaPrimitiveType)
                .hookBefore { param ->
                    if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return@hookBefore
                    val typedArray = param.thisObject as? TypedArray ?: return@hookBefore
                    val index = param.args.getOrNull(0) as? Int ?: return@hookBefore
                    val resId = typedArray.getResourceId(index, 0)
                    val config = keyDisplayVirtualIconByResId[resId] ?: return@hookBefore
                    resolveKeyDisplayVirtualDrawable(config)?.let { param.result = it }
                }
            Log.i("Success: Hook key display virtual drawable resources")
        }.onFailure {
            keyDisplayDrawableResourceHookInstalled = false
            Log.i("Failed: Hook key display virtual drawable resources")
            Log.i(it)
        }
    }

    fun clearKeyDisplayRuntimeCaches() {
        keyDisplayIconConfigCache.clear()
        keyDisplayIconByNormalizedKey.clear()
        keyDisplayVirtualIconByName.clear()
        keyDisplayVirtualIconByResId.clear()
        keyDisplayVirtualIconSnapshotSignature = null
        keyDisplayDrawableCache.evictAll()
        synchronized(keyDisplayIconByButton) { keyDisplayIconByButton.clear() }
        synchronized(imeButtonLastKeyIds) { imeButtonLastKeyIds.clear() }
        synchronized(imeButtonMainTextCache) { imeButtonMainTextCache.clear() }
    }

    fun clearLightweightRuntimeCaches() {
        clearKeyDisplayRuntimeCaches()
        synchronized(numberSwitchPaintTargets) { numberSwitchPaintTargets.clear() }
    }

    private fun refreshKeyDisplayVirtualIconRegistry() {
        val replacements = ModernActionSettings.keyDisplayReplacementSnapshot()
        val signature = keyDisplayVirtualIconRegistrySignature(replacements)
        if (signature == keyDisplayVirtualIconSnapshotSignature) return
        keyDisplayIconByNormalizedKey.clear()
        keyDisplayVirtualIconByName.clear()
        keyDisplayVirtualIconByResId.clear()
        replacements.values.forEach { replacement ->
            if (replacement.hasCustomIcon) resolveCustomKeyDisplayIconConfig(replacement)
        }
        keyDisplayVirtualIconSnapshotSignature = signature
    }

    private fun ensureKeyDisplayVirtualIconRegistryFresh() {
        val signature = keyDisplayVirtualIconRegistrySignature(ModernActionSettings.keyDisplayReplacementSnapshot())
        if (signature == keyDisplayVirtualIconSnapshotSignature) return
        refreshKeyDisplayVirtualIconRegistry()
    }

    private fun keyDisplayVirtualIconRegistrySignature(
        replacements: Map<String, KeyDisplayCustomizationPolicy.Replacement>
    ): String = replacements.values.asSequence()
        .filter { it.hasCustomIcon }
        .joinToString("|") { replacement ->
            buildString {
                append(replacement.keyId)
                append(':')
                append(replacement.customIconPath)
                append(':')
                append(replacement.customIconExtension)
                append(':')
                append(keyDisplayIconDataSignature(replacement.customIconData))
            }
        }

    private fun normalizeKeyDisplayVirtualResourceLookupName(value: String): String {
        var normalized = value.trim()
        if (normalized.startsWith("@", ignoreCase = true)) {
            normalized = normalized.substringAfter('/', normalized.removePrefix("@"))
        }
        normalized = normalized.substringAfterLast(':')
        normalized = normalized.substringAfterLast('/')
        return normalized.substringBefore('.')
    }

    private fun resolveKeyDisplayVirtualDrawable(config: KeyDisplayIconConfig): Drawable? {
        val file = File(config.path)
        val mtime = runCatching { file.lastModified() }.getOrDefault(0L)
        if (!file.isFile || mtime <= 0L) return null
        val cacheKey = listOf(config.resourceName, file.absolutePath, mtime, config.type).joinToString("|")
        keyDisplayDrawableCache.get(cacheKey)?.let { return it.constantState?.newDrawable()?.mutate() ?: it.mutate() }
        val context = currentApplicationContext() ?: keyDisplayDrawableDecodeContext() ?: return null
        val result = SwipeImageCache.getOrDecode(
            context,
            SwipeImageCache.Request(config.keyId, false, config.path, config.type, 96, 96)
        ) ?: return null
        if (result.animated) {
            SwipeImageCache.stop(result.drawable)
            return null
        }
        val drawable = result.drawable.constantState?.newDrawable(context.resources)?.mutate()
            ?: result.drawable.mutate()
        keyDisplayDrawableCache.put(cacheKey, drawable)
        return drawable.constantState?.newDrawable(context.resources)?.mutate() ?: drawable.mutate()
    }

    private fun shouldPatchKeyboardJsonAsset(assetPath: String): Boolean {
        if (!assetPath.startsWith("keyboard/output/", ignoreCase = true)) return false
        if (!assetPath.endsWith(".json", ignoreCase = true)) return false
        return shouldPatchNumberSwitchKeyboardAsset(assetPath) ||
            (ModernActionSettings.hasConfiguredQwertyUpSymbols() &&
                shouldPatchConfiguredUpSymbolAsset(assetPath)) ||
            ModernActionSettings.hasKeyboardJsonPatchActive()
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

    private fun shouldPatchConfiguredUpSymbolAsset(assetPath: String): Boolean =
        assetPath.contains("S2ChineseQwerty") ||
            assetPath.contains("S3EnglishQwerty") ||
            assetPath.contains("S9DoublePinQwerty") ||
            assetPath.contains("S17WuBiQwerty")

    private fun patchKeyboardJsonAsset(
        assetPath: String,
        source: InputStream
    ): InputStream {
        val original = runCatching { source.use(InputStream::readBytes) }
            .getOrElse {
                Log.i("Failed: Read keyboard JSON asset=$assetPath")
                Log.i(it)
                return source
            }
        return runCatching {
            val text = String(original, StandardCharsets.UTF_8)
            val patchNumberSwitch = shouldPatchNumberSwitchKeyboardAsset(assetPath)
            val patchUpSymbols = ModernActionSettings.hasConfiguredQwertyUpSymbols() &&
                shouldPatchConfiguredUpSymbolAsset(assetPath)
            val patchKeyDisplay = ModernActionSettings.isKeyDisplayCustomizationActive() ||
                ModernActionSettings.isKeyDisplayColorActive()
            val patchKeyTextStyle = ModernActionSettings.isKeyTextStyleActive()
            val patchLayout = ModernActionSettings.isKeyLayoutCustomizationActive()
            var patched = if (patchNumberSwitch) {
                patchNumberSwitchKeyboardJson(assetPath, text)
            } else {
                text
            }
            if (patchUpSymbols) {
                patched = patchConfiguredUpSymbolJson(assetPath, patched)
            }
            if (patchKeyDisplay) {
                patched = patchKeyDisplayCustomizationJson(assetPath, patched)
            }
            if (patchKeyTextStyle) {
                patched = patchKeyTextStyleJson(assetPath, patched)
            }
            if (patchLayout) {
                patched = patchKeyLayoutCustomizationJson(assetPath, patched)
            }
            if (patched == text) ByteArrayInputStream(original)
            else ByteArrayInputStream(patched.toByteArray(StandardCharsets.UTF_8))
        }.getOrElse {
            Log.i("Failed: Apply keyboard JSON patch asset=$assetPath")
            Log.i(it)
            ByteArrayInputStream(original)
        }
    }

    private fun patchNumberSwitchKeyboardJson(assetPath: String, text: String): String {
        val patched = text
            .replace(NUMBER_SWITCH_IMAGE_78, NUMBER_SWITCH_FLOAT_TEXT)
            .replace(NUMBER_SWITCH_IMAGE_68, NUMBER_SWITCH_FLOAT_TEXT)
        if (patched != text && !numberSwitchJsonPatchLogged) {
            numberSwitchJsonPatchLogged = true
            Log.i("Success: Apply exact tutorial num/123 JSON patch asset=$assetPath")
        }
        return patched
    }

    private fun patchKeyDisplayCustomizationJson(assetPath: String, text: String): String {
        val replacements = ModernActionSettings.keyDisplayReplacementSnapshot()
        val colorOverrides = ModernActionSettings.keyDisplayColorSnapshot()
        if (replacements.isEmpty() && colorOverrides.isEmpty()) return text
        if (!assetPath.startsWith("keyboard/output/", ignoreCase = true) ||
            !assetPath.endsWith(".json", ignoreCase = true)
        ) return text
        ensureKeyDisplayVirtualIconRegistryFresh()
        val root = JSONObject(text)
        var patchedCount = 0

        fun patchNode(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val keyId = normalizedKeyboardJsonKeyId(node, assetPath)
                    if (keyId != null && !isKeyboardJsonRailOrContainerKeyId(keyId)) {
                        val replacement = replacements[keyId]
                        val colorOnly = replacement == null && colorOverrides.containsKey(keyId)
                        if (replacement != null && applyKeyDisplayReplacementToNode(node, replacement)) {
                            patchedCount++
                        } else if (colorOnly) {
                            applyKeyDisplayColorToNode(node, keyId)
                            patchedCount++
                        }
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
        if (!keyDisplayJsonPatchLogged) {
            keyDisplayJsonPatchLogged = true
            Log.i("Success: Apply key display JSON patch asset=$assetPath keys=$patchedCount")
        }
        return root.toString()
    }

    private fun patchKeyTextStyleJson(assetPath: String, text: String): String {
        if (!ModernActionSettings.isKeyTextStyleActive()) return text
        if (!assetPath.startsWith("keyboard/output/", ignoreCase = true) ||
            !assetPath.endsWith(".json", ignoreCase = true)
        ) return text
        val sizePercent = ModernActionSettings.keyTextSizePercent()
        val weight = ModernActionSettings.keyTextWeight()
        val patchSize = ModernActionSettings.isKeyTextSizeOverrideActive()
        val patchWeight = ModernActionSettings.isKeyTextWeightOverrideActive()
        if (!patchSize && !patchWeight) return text
        val root = JSONObject(text)
        var patchedCount = 0

        fun patchNode(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val keyId = normalizedKeyboardJsonKeyId(node, assetPath)
                    if (keyId != null && !isKeyboardJsonRailOrContainerKeyId(keyId)) {
                        var changed = false
                        if (patchSize) {
                            if (scaleRepeatedNumberArray(node, "mainTextSize", sizePercent)) changed = true
                            if (scaleRepeatedNumberArray(node, "mainTextSizeUpperCase", sizePercent)) changed = true
                        }
                        if (patchWeight) {
                            if (putRepeatedBoolean(node, "isTextBold", weight >= 600)) changed = true
                        }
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
        Log.i("Success: Apply key text style JSON patch asset=$assetPath keys=$patchedCount")
        return root.toString()
    }

    private fun scaleRepeatedNumberArray(node: JSONObject, name: String, percent: Int): Boolean {
        val values = node.optJSONArray(name) ?: return false
        var changed = false
        for (index in 0 until values.length()) {
            val original = values.optDouble(index, Double.NaN)
            if (original.isNaN() || original <= 0.0) continue
            val next = (original * percent / 100.0).roundToInt().coerceIn(16, 96)
            if (values.optInt(index) != next) {
                values.put(index, next)
                changed = true
            }
        }
        return changed
    }

    private fun putRepeatedBoolean(node: JSONObject, name: String, value: Boolean): Boolean {
        val length = node.optJSONArray(name)?.length()
            ?: node.optJSONArray("id")?.length()
            ?: 3
        var unchanged = true
        node.optJSONArray(name)?.let { current ->
            if (current.length() == length.coerceAtLeast(1)) {
                for (index in 0 until current.length()) {
                    if (current.optBoolean(index) != value) {
                        unchanged = false
                        break
                    }
                }
            } else {
                unchanged = false
            }
        } ?: run { unchanged = false }
        if (unchanged) return false
        val values = JSONArray()
        repeat(length.coerceAtLeast(1)) { values.put(value) }
        node.put(name, values)
        return true
    }

    private fun isKeyboardJsonRailOrContainerKeyId(keyId: String): Boolean =
        keyId.equals("S1_recycleview", ignoreCase = true) ||
            keyId.equals("S7_recycleview", ignoreCase = true)

    private fun normalizedKeyboardJsonKeyId(node: JSONObject, assetPath: String): String? {
        val ids = node.optJSONArray("id") ?: return null
        for (index in 0 until ids.length()) {
            val raw = ids.optString(index).takeIf { it.isNotBlank() } ?: continue
            normalizeKeyboardJsonKeyId(raw, assetPath)?.let { return it }
        }
        return null
    }

    private fun normalizeKeyboardJsonKeyId(rawKeyId: String, assetPath: String): String? {
        val hostKeyId = when {
            rawKeyId.equals("S1_recycleview", ignoreCase = true) -> "S1_recycleview"
            rawKeyId.equals("S7_recycleview", ignoreCase = true) -> "S7_recycleview"
            rawKeyId.equals("abc", ignoreCase = true) -> "S7_key_abc"
            rawKeyId.equals("num", ignoreCase = true) -> "S2_key_num"
            rawKeyId.equals("delete", ignoreCase = true) -> "S2_key_delete"
            rawKeyId.equals("space", ignoreCase = true) -> "S2_key_space"
            rawKeyId.equals("enter", ignoreCase = true) -> "S2_key_enter"
            rawKeyId.equals("newline_clear", ignoreCase = true) -> "S2_key_enter"
            rawKeyId.equals("search", ignoreCase = true) -> "S2_key_search"
            rawKeyId.equals("send", ignoreCase = true) -> "S2_key_send"
            rawKeyId.equals("done", ignoreCase = true) -> "S2_key_done"
            rawKeyId.equals("confirm", ignoreCase = true) -> "S2_key_confirm"
            rawKeyId.equals("return", ignoreCase = true) -> "S2_key_return"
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
            else -> rawKeyId
        }
        return normalizeHostConfiguredKeyId(hostKeyId)
    }

    private fun normalizedKeyboardJsonLayoutKeyId(node: JSONObject, assetPath: String): String? {
        val ids = node.optJSONArray("id") ?: return null
        for (index in 0 until ids.length()) {
            val raw = ids.optString(index).takeIf { it.isNotBlank() } ?: continue
            normalizeKeyboardJsonLayoutKeyId(raw, assetPath)?.let { return it }
        }
        return null
    }

    private fun normalizeKeyboardJsonLayoutKeyId(rawKeyId: String, assetPath: String): String? {
        val value = rawKeyId.trim()
        val hostKeyId = when {
            value.equals("S1_recycleview", ignoreCase = true) -> "S1_recycleview"
            value.equals("S7_recycleview", ignoreCase = true) -> "S7_recycleview"
            assetPath.contains("S7StrokeT9", ignoreCase = true) &&
                value.startsWith("S1_key_", ignoreCase = true) -> when (value) {
                    "S1_key_1" -> "S7_key_1"
                    "S1_key_2" -> "S7_key_2"
                    "S1_key_3" -> "S7_key_3"
                    "S1_key_4" -> "S7_key_4"
                    "S1_key_5" -> "S7_key_5"
                    "S1_key_6" -> "S7_key_star"
                    "S1_key_7" -> "S7_key_symbol"
                    "S1_key_8" -> "S7_key_comma"
                    "S1_key_9", "S1_key_0" -> "S7_key_abc"
                    else -> value
                }
            assetPath.contains("S8DoublePinT9", ignoreCase = true) &&
                value.startsWith("S1_key_", ignoreCase = true) ->
                value.replaceFirst("S1_key_", "S8_key_", ignoreCase = true)
            assetPath.contains("S26PureNumber", ignoreCase = true) &&
                value.startsWith("S4_key_", ignoreCase = true) ->
                value.replaceFirst("S4_key_", "S26_key_", ignoreCase = true)
            assetPath.contains("S27HandwriteFindWordT9", ignoreCase = true) &&
                value.startsWith("S1_key_", ignoreCase = true) ->
                value.replaceFirst("S1_key_", "S27_key_", ignoreCase = true)
            assetPath.contains("S28HandwriteFindWordT26", ignoreCase = true) &&
                (value.startsWith("S2_key_", ignoreCase = true) ||
                    value.startsWith("S3_key_", ignoreCase = true)) -> {
                val suffix = value.substringAfter("_key_")
                "S28_key_$suffix"
            }
            else -> value
        }
        return KeyLayoutCustomizationPolicy.normalizeKeyIdForLayout(hostKeyId)
    }

    private fun patchKeyLayoutCustomizationJson(assetPath: String, text: String): String {
        val patchSet = ModernActionSettings.keyLayoutPatchSnapshot() ?: return text
        if (!assetPath.startsWith("keyboard/output/", ignoreCase = true) ||
            !assetPath.endsWith(".json", ignoreCase = true)
        ) return text
        val root = JSONObject(text)
        var patchedCount = 0
        val nodesByKey = LinkedHashMap<String, JSONObject>()

        fun collectNodes(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val keyId = normalizedKeyboardJsonLayoutKeyId(node, assetPath)
                    val lookupKey = KeyLayoutCustomizationPolicy.normalizeKeyIdForLayout(keyId)
                    if (lookupKey != null && !nodesByKey.containsKey(lookupKey)) {
                        nodesByKey[lookupKey] = node
                    }
                    val keys = node.keys()
                    while (keys.hasNext()) collectNodes(node.opt(keys.next()))
                }
                is JSONArray -> {
                    for (index in 0 until node.length()) collectNodes(node.opt(index))
                }
            }
        }

        collectNodes(root)

        patchSet.swapsFor(assetPath).forEach { pair ->
            val firstNode = nodesByKey[pair.first] ?: return@forEach
            val secondNode = nodesByKey[pair.second] ?: return@forEach
            if (swapKeyLayoutSlots(firstNode, secondNode)) {
                patchedCount += 2
            }
        }

        fun patchNode(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val keyId = normalizedKeyboardJsonLayoutKeyId(node, assetPath)
                    val patch = patchSet.patchFor(assetPath, keyId)
                    if (patch != null && patch.applyTo(node)) {
                        patchedCount++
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
        if (!keyLayoutJsonPatchLogged) {
            keyLayoutJsonPatchLogged = true
            Log.i("Success: Apply key layout JSON patch asset=$assetPath keys=$patchedCount")
        }
        return root.toString()
    }

    private fun swapKeyLayoutSlots(first: JSONObject, second: JSONObject): Boolean {
        var changed = false
        KeyLayoutCustomizationPolicy.layoutSlotFields().forEach { field ->
            val firstHas = first.has(field)
            val secondHas = second.has(field)
            if (!firstHas && !secondHas) return@forEach
            val firstValue = if (firstHas) cloneJsonValue(first.opt(field)) else null
            val secondValue = if (secondHas) cloneJsonValue(second.opt(field)) else null
            if (secondHas) first.put(field, secondValue) else first.remove(field)
            if (firstHas) second.put(field, firstValue) else second.remove(field)
            changed = true
        }
        return changed
    }

    private fun cloneJsonValue(value: Any?): Any? = when (value) {
        is JSONObject -> JSONObject(value.toString())
        is JSONArray -> JSONArray(value.toString())
        else -> value
    }

    private fun applyKeyDisplayReplacementToNode(
        node: JSONObject,
        replacement: KeyDisplayCustomizationPolicy.Replacement
    ): Boolean {
        applyKeyDisplayColorToNode(node, replacement.keyId)
        val iconConfig = if (replacement.hasCustomIcon) {
            resolveCustomKeyDisplayIconConfig(replacement)
        } else {
            null
        }
        return if (iconConfig != null) {
            putRepeatedString(node, "drawerType", "imageType")
            putRepeatedString(node, "imgSrc", iconConfig.resourceRef)
            putRepeatedString(node, "imgSrcPressed", iconConfig.resourceRef)
            putRepeatedString(node, "imgSrcName", iconConfig.resourceName)
            putRepeatedString(node, "imgSrcPath", iconConfig.path)
            putRepeatedInt(node, "imgSrcResId", iconConfig.resourceId)
            putRepeatedInt(node, "iconWidth", keyDisplayIconSizePx(node, 64))
            putRepeatedInt(node, "iconHeight", keyDisplayIconSizePx(node, 64))
            putRepeatedString(node, "mainText", "")
            true
        } else {
            val textValue = replacement.text.ifBlank { "▣" }
            putRepeatedString(node, "drawerType", "normalType")
            putRepeatedString(node, "mainText", textValue)
            if (textValue.length > 1) adaptMainTextMetrics(node, textValue)
            true
        }
    }

    private fun applyKeyDisplayColorToNode(node: JSONObject, keyId: String) {
        val resources = currentHostResources()
        val dark = resources?.let(::isDarkMode) ?: false
        val colors = ModernActionSettings.keyDisplayColors(keyId) ?: return
        colors.background(dark)?.let { color ->
            val value = formatKeyDisplayColor(color)
            putRepeatedString(node, "bgColor", value)
            putRepeatedString(node, "initialColor", value)
        }
        colors.pressed(dark)?.let { color ->
            val value = formatKeyDisplayColor(color)
            putRepeatedString(node, "pressedColor", value)
            putRepeatedString(node, "pressColor", value)
            putRepeatedString(node, "bgPressedColor", value)
        }
        colors.text(dark)?.let { color ->
            val value = formatKeyDisplayColor(color)
            putRepeatedString(node, "mainTextColor", value)
            putRepeatedString(node, "textColor", value)
            putRepeatedString(node, "fontColor", value)
        }
    }

    private fun formatKeyDisplayColor(color: Int): String =
        "#${color.toUInt().toString(16).padStart(8, '0').uppercase(Locale.ROOT)}"

    private fun putRepeatedString(node: JSONObject, name: String, value: String) {
        val length = node.optJSONArray(name)?.length()
            ?: node.optJSONArray("id")?.length()
            ?: 3
        val values = JSONArray()
        repeat(length.coerceAtLeast(1)) { values.put(value) }
        node.put(name, values)
    }

    private fun putRepeatedInt(node: JSONObject, name: String, value: Int) {
        val length = node.optJSONArray(name)?.length()
            ?: node.optJSONArray("id")?.length()
            ?: 3
        val values = JSONArray()
        repeat(length.coerceAtLeast(1)) { values.put(value) }
        node.put(name, values)
    }

    private fun keyDisplayIconSizePx(node: JSONObject, fallback: Int): Int {
        val width = node.optJSONArray("width")?.let { widths ->
            (0 until widths.length()).mapNotNull { index ->
                widths.optDouble(index, Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            }.minOrNull()
        }
        return ((width ?: fallback.toDouble()) * 0.62).roundToInt().coerceIn(36, 88)
    }

    private fun adaptMainTextMetrics(node: JSONObject, text: String) {
        val sizes = node.optJSONArray("mainTextSize") ?: return
        val measurePaint = Paint()
        for (index in 0 until sizes.length()) {
            val original = sizes.optDouble(index, Double.NaN)
            if (original.isNaN()) continue
            measurePaint.textSize = original.toFloat()
            val measured = measurePaint.measureText(text).toDouble().coerceAtLeast(1.0)
            val available = node.optJSONArray("width")?.optDouble(index, Double.NaN)
                ?.takeIf { !it.isNaN() && it > 0.0 }
                ?.times(0.72)
                ?: 82.0
            val fitted = if (measured <= available) {
                original.roundToInt()
            } else {
                (original * available / measured).roundToInt()
                    .coerceAtLeast((original * 0.66).roundToInt().coerceAtLeast(18))
            }.coerceAtMost(original.roundToInt())
            sizes.put(index, fitted)
        }
    }

    private fun patchConfiguredUpSymbolJson(assetPath: String, text: String): String {
        if (!ModernActionSettings.hasConfiguredQwertyUpSymbols() ||
            !shouldPatchConfiguredUpSymbolAsset(assetPath)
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
                val resources = param.thisObject as? Resources ?: return@hookBefore
                if (!isLikelyHostRuntimeResources(resources)) return@hookBefore
                param.result = Color.TRANSPARENT
                if (!zeroResourceIdColorFallbackLogged) {
                    zeroResourceIdColorFallbackLogged = true
                    Log.i(
                        "Success: Return transparent for host optional getColor(0) " +
                            "signature=${method.parameterTypes.size}"
                    )
                }
            }
        }
        Log.i("Success: Hook scoped zero color resource fallback count=${methods.size}")
    }

    private fun isLikelyHostRuntimeResources(resources: Resources): Boolean {
        if (resources === Resources.getSystem()) return false
        val host = hostRuntimeResourcesCache ?: currentHostResources()?.also {
            hostRuntimeResourcesCache = it
        } ?: return true
        return resources === host || resources.assets === host.assets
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
                val alphaStates = suppressSelfDrawPaintsForNumberSwitch(button)
                param.setObjectExtra("wetyper_number_switch_alpha_states", alphaStates)
                param.setObjectExtra("wetyper_number_switch_draw", true)
            }
            method.hookAfter { param ->
                if (param.getObjectExtra("wetyper_number_switch_draw") != true) return@hookAfter
                @Suppress("UNCHECKED_CAST")
                val alphaStates = param.getObjectExtra("wetyper_number_switch_alpha_states")
                    as? List<PaintAlphaState>
                restorePaintAlphaStates(alphaStates)
            }
        }
        installNumberSwitchCanvasTypefaceHook()
        Log.i("Success: Hook 123 number-switch key setup count=${setterMethods.size} draw=${drawMethods.size}")
    }

    private fun installNumberSwitchCanvasTypefaceHook() {
        // Canvas.drawText/drawTextRun is a process-wide hot path. Number-switch suppression now
        // mutates only the reliable button's own Paint fields during its local draw callback.
        if (numberSwitchCanvasTypefaceHookInstalled) return
        numberSwitchCanvasTypefaceHookInstalled = true
        Log.i("Diagnostic: scoped 123 Canvas text typeface disabled for keyboard frame performance")
    }

    private data class PaintAlphaState(val paint: Paint, val alpha: Int)

    private fun suppressSelfDrawPaintsForNumberSwitch(target: Any): List<PaintAlphaState> {
        val paints = numberSwitchPaintTargets[target].takeUnless { it.isNullOrEmpty() }
            ?: collectSelfDrawPaints(target).also { collected ->
                if (collected.isNotEmpty()) numberSwitchPaintTargets[target] = collected
            }
        val states = paints.map { paint -> PaintAlphaState(paint, paint.alpha) }
        states.forEach { state ->
            state.paint.typeface = currentFontTypeface()
            state.paint.alpha = 0
        }
        return states
    }

    private fun restorePaintAlphaStates(states: List<PaintAlphaState>?) {
        states?.forEach { state ->
            state.paint.alpha = state.alpha
        }
    }

    private fun collectSelfDrawPaints(target: Any): List<Paint> {
        val paints = ArrayList<Paint>(4)
        collectSelfDrawPaints(target, paints)
        return paints.distinct()
    }

    private fun collectSelfDrawPaints(target: Any, out: MutableList<Paint>, depth: Int = 0) {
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
                    is Paint -> out += value
                    else -> if (value.javaClass.name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw")) {
                        collectSelfDrawPaints(value, out, depth + 1)
                    }
                }
            }
            currentClass = currentClass.superclass
        }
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

    private fun findPaintArg(args: List<Any?>?): Paint? {
        args ?: return null
        for (index in args.indices.reversed()) {
            val value = args[index]
            if (value is Paint) return value
        }
        return null
    }


    private fun <T> resolveResourceIds(
        nameToValueMap: Map<String, T>,
        expectedType: String,
        vararg classNames: String
    ): Map<Int, T> {
        val result = mutableMapOf<Int, T>()
        val unresolvedNames = nameToValueMap.keys.toMutableSet()
        val resourceClasses = LinkedHashSet<Class<*>>()
        classNames.mapNotNullTo(resourceClasses) { loadClassOrNull(it) }
        hostResourceClassCandidates().forEach(resourceClasses::add)
        for (clazz in resourceClasses) {
            if (unresolvedNames.isEmpty()) break
            val iterator = unresolvedNames.iterator()
            while (iterator.hasNext()) {
                val name = iterator.next()
                val field = runCatching { clazz.getField(name) }.getOrNull()
                if (field != null) {
                    val id = runCatching { field.getInt(null) }.getOrNull()
                    if (id != null && isCompatibleHostResourceId(id, expectedType)) {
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

    private fun resolveHostResourceId(
        fieldName: String,
        expectedType: String? = null,
        vararg preferredClassNames: String
    ): Int? {
        val cacheKey = "${expectedType.orEmpty()}:$fieldName"
        hostResourceFieldIdCache[cacheKey]?.let { cached ->
            if (isCompatibleHostResourceId(cached, expectedType)) return cached
        }
        val classes = LinkedHashSet<Class<*>>()
        preferredClassNames.mapNotNullTo(classes) { loadClassOrNull(it) }
        hostResourceClassCandidates().forEach(classes::add)
        classes.forEach { clazz ->
            val id = runCatching { clazz.getField(fieldName).getInt(null) }.getOrNull()
                ?: return@forEach
            if (!isCompatibleHostResourceId(id, expectedType)) return@forEach
            hostResourceFieldIdCache[cacheKey] = id
            return id
        }
        val resources = currentHostResources()
        currentHostResourcePackages().forEach { packageName ->
            val identifier = resources?.let {
                runCatching {
                    it.getIdentifier(fieldName, expectedType, packageName)
                }.getOrNull()
            }?.takeIf { isCompatibleHostResourceId(it, expectedType) }
            if (identifier != null) {
                hostResourceFieldIdCache[cacheKey] = identifier
                return identifier
            }
        }
        return null
    }

    private fun isCompatibleHostResourceId(resId: Int, expectedType: String?): Boolean {
        if (resId == 0 || resId == View.NO_ID) return false
        val resources = currentHostResources() ?: return true
        return runCatching {
            isWeTypeResourcePackage(resources.getResourcePackageName(resId)) &&
                (expectedType == null || resources.getResourceTypeName(resId) == expectedType)
        }.getOrDefault(false)
    }

    private fun currentHostResources(): Resources? = runCatching {
        val activityThread = Class.forName("android.app.ActivityThread")
        val application = activityThread.getMethod("currentApplication").invoke(null) as? android.app.Application
        application?.resources
    }.getOrNull()

    private fun currentHostPackageName(): String? = runCatching {
        val activityThread = Class.forName("android.app.ActivityThread")
        val application = activityThread.getMethod("currentApplication").invoke(null) as? android.app.Application
        application?.packageName
    }.getOrNull()

    private fun currentHostResourcePackages(): Set<String> {
        val packages = LinkedHashSet<String>()
        packages += WETYPE_CANONICAL_RESOURCE_PACKAGE
        currentHostPackageName()?.takeUnless(String::isBlank)?.let(packages::add)
        return packages
    }

    private fun isWeTypeResourcePackage(packageName: String): Boolean =
        packageName == WETYPE_CANONICAL_RESOURCE_PACKAGE ||
            packageName == currentHostPackageName()

    /**
     * Finds obfuscated host R classes by structure once. Source field names survive shrinking, while
     * the containing class name and compiled resource entry name may both change between releases.
     */
    private fun hostResourceClassCandidates(): List<Class<*>> {
        hostResourceClassCandidatesCache?.let { return it }
        synchronized(hostResourceFieldIdCache) {
            hostResourceClassCandidatesCache?.let { return it }
            val classLoader = HookEnvironment.resolveClassLoader(null)
            val conventionalNames = listOf(
                WETYPE_ATTR_R_CLASS,
                WETYPE_COLOR_R_CLASS,
                WETYPE_DRAWABLE_R_CLASS,
                WETYPE_ID_R_CLASS,
                "$WETYPE_CANONICAL_RESOURCE_PACKAGE.R\$attr",
                "$WETYPE_CANONICAL_RESOURCE_PACKAGE.R\$color",
                "$WETYPE_CANONICAL_RESOURCE_PACKAGE.R\$drawable",
                "$WETYPE_CANONICAL_RESOURCE_PACKAGE.R\$id"
            )
            val discoveredNames = hostDexClassNames(HOST_RESOURCE_CLASS_PREFIX)
                .asSequence()
                .filter { className ->
                    val simpleName = className.removePrefix(HOST_RESOURCE_CLASS_PREFIX)
                    '.' !in simpleName && '$' !in simpleName &&
                        simpleName.length <= HOST_RESOURCE_CLASS_MAX_SIMPLE_NAME
                }
            val candidates = (conventionalNames.asSequence() + discoveredNames)
                .distinct()
                .mapNotNull { loadClassOrNull(it, classLoader) }
                .filter { clazz ->
                    clazz.fields.count { field ->
                        Modifier.isStatic(field.modifiers) && field.type == Int::class.javaPrimitiveType
                    } >= HOST_RESOURCE_CLASS_MIN_STATIC_INT_FIELDS
                }
                .toList()
            hostResourceClassCandidatesCache = candidates
            Log.i("Diagnostic: host resource class discovery count=${candidates.size}")
            return candidates
        }
    }

    fun hookTransparentDrawables(vararg resourceNames: String) {
        runCatching {
            val replacements = resourceNames.associateWith { Unit }
            val resolved = resolveResourceIds(
                replacements,
                "drawable",
                "com.tencent.wetype.plugin.hld.r",
                "com.tencent.wetype.plugin.hld.u",
                "com.tencent.wetype.plugin.hld.s"
            ).keys
            if (resolved.isEmpty()) return@runCatching

            fun replace(param: HookParam) {
                if (!shouldReplaceKeyboardBackgroundDrawable()) return
                val owner = param.thisObject
                val resources = when (owner) {
                    is Resources -> owner
                    is TypedArray -> owner.resources
                    else -> return
                }
                val resId = when (owner) {
                    is TypedArray -> {
                        val index = param.args.getOrNull(0) as? Int ?: return
                        owner.getResourceId(index, 0)
                    }
                    else -> param.args.getOrNull(0) as? Int ?: return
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
            val resolvedReplacements = resolveResourceIds(
                drawableReplacements,
                "drawable",
                "com.tencent.wetype.plugin.hld.r",
                "com.tencent.wetype.plugin.hld.s"
            )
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
            val resolvedStatic = resolveResourceIds(
                staticColorReplacements,
                "color",
                "com.tencent.wetype.plugin.hld.p",
                "com.tencent.wetype.plugin.hld.s"
            )
            val dynamicMap = mutableMapOf<String, WeTypeAppearanceColorGroup>()
            WeTypeAppearanceColorGroups.groups.forEach { group ->
                group.colorResourceNames.forEach { name -> dynamicMap[name] = group }
            }
            val resolvedDynamic = resolveResourceIds(
                dynamicMap,
                "color",
                "com.tencent.wetype.plugin.hld.p",
                "com.tencent.wetype.plugin.hld.s"
            )
            
            val themeAttrMap = mutableMapOf<String, WeTypeAppearanceColorGroup>()
            WeTypeAppearanceColorGroups.groups.forEach { group ->
                group.themeAttributeNames.forEach { name -> themeAttrMap[name] = group }
            }
            val resolvedThemeAttrs = resolveResourceIds(
                themeAttrMap,
                "attr",
                "com.tencent.wetype.plugin.hld.o",
                "com.tencent.wetype.plugin.hld.s"
            )

            hookThemeStyledAttributes(resolvedThemeAttrs)
            hookColorValueAccess(resolvedStatic, resolvedDynamic, resolvedThemeAttrs)
            Resources::class.java.getMethod("getColor", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val colorResId = param.args[0] as? Int ?: return@hookAfter
                    val resources = param.thisObject as? Resources ?: return@hookAfter
                    if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                    if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
                    param.result = replaceColor(colorResId, param.result as Int, resolvedStatic, resolvedDynamic)
                }
            Resources::class.java.getMethod(
                "getColor",
                Int::class.javaPrimitiveType,
                Resources.Theme::class.java
            ).hookAfter { param ->
                val colorResId = param.args[0] as? Int ?: return@hookAfter
                val resources = param.thisObject as? Resources ?: return@hookAfter
                if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
                param.result = replaceColor(colorResId, param.result as Int, resolvedStatic, resolvedDynamic)
            }
            Resources::class.java.getMethod("getColorStateList", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val colorResId = param.args[0] as? Int ?: return@hookAfter
                    val resources = param.thisObject as? Resources ?: return@hookAfter
                    if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                    if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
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
                if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(resources, colorResId)) return@hookAfter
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
                    if (!shouldReplaceColor(typedArray.resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                    if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, colorResId)) return@hookAfter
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
                        if (!shouldReplaceColor(typedArray.resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                        if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, colorResId)) return@hookAfter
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
            if (!shouldReplaceTypedValue(resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
            if (shouldPreserveFloatingPopupTextColorResource(resources, outValue.resourceId)) return@hookAfter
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
                if (!shouldReplaceTypedValue(resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(resources, outValue.resourceId)) return@hookAfter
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
            if (!shouldReplaceTypedValue(typedArray.resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
            if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, outValue.resourceId)) return@hookAfter
            replaceTypedValue(outValue, resolvedStatic, resolvedDynamic)
        }
        TypedArray::class.java.getMethod("peekValue", Int::class.javaPrimitiveType)
            .hookAfter { param ->
                val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                val outValue = param.result as? TypedValue ?: return@hookAfter
                if (!shouldReplaceTypedValue(typedArray.resources, outValue, resolvedStatic, resolvedDynamic)) return@hookAfter
                if (shouldPreserveFloatingPopupTextColorResource(typedArray.resources, outValue.resourceId)) return@hookAfter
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
                val targetValue = isTargetWeTypeTypedValue(resources, outValue, resolvedStatic, resolvedDynamic)
                val targetAttr = isTargetWeTypeThemeAttr(resources, attrResId, resolvedThemeAttrs)
                if (!targetValue && !targetAttr) return@hookAfter
                if (targetValue && shouldPreserveFloatingPopupTextColorResource(resources, outValue.resourceId)) {
                    return@hookAfter
                }
                if (targetAttr && shouldPreserveFloatingPopupTextColorAttribute(resources, attrResId)) {
                    return@hookAfter
                }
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
     * "搜索"/send button, `ime_color_btn_green_*`) and every non-key surface are intentionally left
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
                    "ime_color_btn_green_bg" to KeyAttrRole.ActionFill,
                    "ime_color_btn_brand_bg" to KeyAttrRole.ActionFill,
                    "ime_color_btn_theme_bg" to KeyAttrRole.ActionFill,
                    "ime_color_btn_enter_bg" to KeyAttrRole.ActionFill,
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
                    "ime_color_btn_green_shadow" to KeyAttrRole.ActionShadow,
                    "ime_color_btn_brand_shadow" to KeyAttrRole.ActionShadow,
                    "ime_color_btn_theme_shadow" to KeyAttrRole.ActionShadow,
                    "ime_color_btn_enter_shadow" to KeyAttrRole.ActionShadow,
                    "ime_color_btn_send_shadow" to KeyAttrRole.ActionShadow,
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
                    "ime_key_green_color" to KeyAttrRole.ActionFill,
                    "ime_key_brand_color" to KeyAttrRole.ActionFill,
                    "ime_key_theme_color" to KeyAttrRole.ActionFill,
                    "ime_key_enter_color" to KeyAttrRole.ActionFill,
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
                    "ime_key_green_shadow_color" to KeyAttrRole.ActionShadow,
                    "ime_key_brand_shadow_color" to KeyAttrRole.ActionShadow,
                    "ime_key_theme_shadow_color" to KeyAttrRole.ActionShadow,
                    "ime_key_enter_shadow_color" to KeyAttrRole.ActionShadow,
                    "ime_key_send_shadow_color" to KeyAttrRole.ActionShadow,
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
                "attr",
                WETYPE_ATTR_R_CLASS,
                WETYPE_COLOR_R_CLASS,
                WETYPE_ID_R_CLASS
            ).toMutableMap()
            // Resource entry names are obfuscated across host versions, but R.attr field names are
            // retained. Enumerate the actual host class and classify only verified key roles.
            enumerateHostKeyThemeAttrs().forEach { (id, role) -> keyAttrRoles.putIfAbsent(id, role) }
            check(keyAttrRoles.isNotEmpty()) { "Failed to resolve key theme attributes" }

            Resources.Theme::class.java.getMethod(
                "resolveAttribute",
                Int::class.javaPrimitiveType,
                TypedValue::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                val attrResId = param.args[0] as? Int ?: return@hookAfter
                val role = keyAttrRoles[attrResId] ?: return@hookAfter
                if (isFloatingPopupTextOrSymbolStack()) return@hookAfter
                if (param.result != true) return@hookAfter
                val outValue = param.args[1] as? TypedValue ?: return@hookAfter
                val theme = param.thisObject as? Resources.Theme ?: return@hookAfter
                if (!ModernActionSettings.isAppearanceEnabled() ||
                    !WeTypeSettings.isAppearanceEnabledXposed()
                ) return@hookAfter
                val replacement = resolveKeyReplacement(theme.resources, role) ?: return@hookAfter
                applyColorToTypedValue(outValue, replacement)
                recordKeyThemeActualHit(role, attrResId)
            }

            hookFinalImeButtonFillColor()
            Log.i("Success: Hook WeType self-draw key colors + final ImeButton fill")
        }.onFailure {
            Log.i("Failed: Hook WeType self-draw key colors")
            Log.i(it)
        }
    }

    /**
     * Covers the host path that resolves JSON colors once and caches the resulting Int in
     * ImeButton. Only resolved roles are retained, and late host writes refresh the weak snapshot.
     */
    private fun hookFinalImeButtonFillColor() {
        val buttonClass = resolveSelfDrawButtonClass() ?: return
        val keyDataClass = loadClassOrNull(KEY_DATA_CLASS) ?: return
        val methods = buttonClass.declaredMethods.filterNot { Modifier.isStatic(it.modifiers) }
        val bgColorGetter = methods.firstOrNull {
            it.parameterTypes.isEmpty() && it.returnType == Int::class.javaPrimitiveType &&
                it.name in setOf("getBgColor", "i")
        } ?: return
        val keyDataGetter = methods.firstOrNull {
            it.parameterTypes.isEmpty() && keyDataClass.isAssignableFrom(it.returnType)
        } ?: return
        val parentGetter = methods.firstOrNull {
            it.parameterTypes.isEmpty() && View::class.java.isAssignableFrom(it.returnType) &&
                it.name in setOf("getParent", "W")
        } ?: methods.singleOrNull {
            it.parameterTypes.isEmpty() && View::class.java.isAssignableFrom(it.returnType)
        }
        val keyDataBgColorGetter = keyDataClass.methods.firstOrNull {
            it.parameterTypes.isEmpty() && it.returnType == String::class.java &&
                it.name == "getBgColor"
        } ?: return
        val keyDataInitialColorGetter = keyDataClass.methods.firstOrNull {
            it.parameterTypes.isEmpty() && it.returnType == String::class.java &&
                it.name == "getInitialColor"
        }
        val bgColorSetterCandidates = methods.filter { method ->
            method.returnType == Void.TYPE &&
                method.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType)) &&
                (method.name in setOf("setBgColor", "w0") || method.name.matches(Regex("m\\d+w0")))
        }
        val bgColorSetter = bgColorSetterCandidates.singleOrNull()
        listOfNotNull(
            bgColorGetter,
            bgColorSetter,
            keyDataGetter,
            parentGetter,
            keyDataBgColorGetter,
            keyDataInitialColorGetter
        )
            .forEach { it.isAccessible = true }
        bgColorSetter?.hookAfter { param ->
            if (!ModernActionSettings.isAppearanceEnabled() ||
                !WeTypeSettings.isAppearanceEnabledXposed()
            ) return@hookAfter
            val button = param.thisObject ?: return@hookAfter
            refreshImeButtonFillSnapshot(
                button,
                keyDataGetter,
                keyDataBgColorGetter,
                keyDataInitialColorGetter
            )
        }
        bgColorGetter.hookAfter { param ->
            if (!ModernActionSettings.isAppearanceEnabled() ||
                !WeTypeSettings.isAppearanceEnabledXposed()
            ) return@hookAfter
            val button = param.thisObject ?: return@hookAfter
            val originalColor = param.result as? Int ?: return@hookAfter
            if (originalColor == Color.TRANSPARENT) return@hookAfter
            val cachedRole = synchronized(imeButtonFillRoleCache) {
                imeButtonFillRoleCache[button]
            }
            val snapshot = if (cachedRole != null) {
                cachedRole
            } else {
                refreshImeButtonFillSnapshot(
                    button,
                    keyDataGetter,
                    keyDataBgColorGetter,
                    keyDataInitialColorGetter
                ) ?: run {
                    recordImeButtonFillDiagnostic(button, keyDataGetter, null, originalColor, null)
                    return@hookAfter
                }
            }
            val role = snapshot.role ?: return@hookAfter
            val resources = (button as? View)?.resources
                ?: runCatching { parentGetter?.invoke(button) as? View }.getOrNull()?.resources
                ?: currentHostResources() ?: return@hookAfter
            snapshot.keyId
                ?.let { resolveKeyDisplayFillReplacement(resources, it) }
                ?.let { replacement ->
                    param.result = replacement
                    recordImeButtonFillDiagnostic(button, keyDataGetter, role, originalColor, replacement)
                    return@hookAfter
                }
            resolveKeyReplacement(resources, role)?.let { replacement ->
                param.result = replacement
                recordImeButtonFillDiagnostic(button, keyDataGetter, role, originalColor, replacement)
            }
        }
        Log.i(
            "Success: Hook final ImeButton fill getter/setter class=${buttonClass.name} " +
                "getter=${bgColorGetter.name} setter=${bgColorSetter?.name ?: "none"} " +
                "candidates=${bgColorSetterCandidates.size}"
        )
    }

    private fun refreshImeButtonFillSnapshot(
        button: Any,
        keyDataGetter: Method,
        bgColorGetter: Method,
        initialColorGetter: Method?
    ): ImeButtonFillSnapshot? {
        val snapshot = resolveImeButtonFillSnapshot(button, keyDataGetter, bgColorGetter, initialColorGetter)
            ?: return null
        synchronized(imeButtonFillRoleCache) {
            imeButtonFillRoleCache[button] = snapshot
        }
        return snapshot
    }

    private fun resolveImeButtonFillSnapshot(
        button: Any,
        keyDataGetter: Method,
        bgColorGetter: Method,
        initialColorGetter: Method?
    ): ImeButtonFillSnapshot? {
        val keyData = runCatching { keyDataGetter.invoke(button) }.getOrNull() ?: return null
        val bgColor = runCatching { bgColorGetter.invoke(keyData) as? String }.getOrNull()
        val initialColor = initialColorGetter?.let { runCatching { it.invoke(keyData) as? String }.getOrNull() }
        val keyId = readKeyDataIdForDisplayColor(keyData)
        val role = classifyImeButtonFillRole(bgColor)
            ?: classifyImeButtonFillRole(initialColor)
        return ImeButtonFillSnapshot(role, keyId)
    }

    private fun classifyImeButtonFillRole(colorReference: String?): KeyAttrRole? {
        val semantic = colorReference?.lowercase(Locale.ROOT).orEmpty()
        if (semantic.isBlank()) return null
        return when {
            "white" in semantic -> KeyAttrRole.NormalFill
            "grey" in semantic || "gray" in semantic -> KeyAttrRole.FunctionFill
            "search" in semantic -> KeyAttrRole.ActionFill
            "send" in semantic -> KeyAttrRole.ActionFill
            listOf("green", "brand", "theme").any(semantic::contains) -> KeyAttrRole.ActionFill
            else -> null
        }
    }

    private fun readKeyDataIdForDisplayColor(keyData: Any): String? =
        listOf("getId", "getKeyId").firstNotNullOfOrNull { name ->
            keyData.javaClass.methods.firstOrNull { method ->
                method.name == name &&
                    method.parameterTypes.isEmpty() &&
                    method.returnType == String::class.java
            }?.let { getter ->
                runCatching { getter.invoke(keyData) as? String }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
            }
        }

    private fun resolveKeyDisplayFillReplacement(resources: Resources, keyId: String): Int? {
        val dark = isDarkMode(resources)
        return ModernActionSettings.keyDisplayColors(keyId)
            ?.background(dark)
            ?.let(ImeActionKeyColorRuntime::applyConfiguredFillAlpha)
    }

    private fun recordImeButtonFillDiagnostic(
        button: Any,
        keyDataGetter: Method,
        role: KeyAttrRole?,
        originalColor: Int,
        replacementColor: Int?
    ) {
        val diagnosticKey = role?.name ?: "Unknown"
        if (!imeButtonFillDiagnosticKeys.add(diagnosticKey)) return
        val keyData = runCatching { keyDataGetter.invoke(button) }.getOrNull()
        val details = keyData?.let { data ->
            listOf("getId", "getType", "getDrawerType", "getMainText", "getClickFunctionCode")
                .mapNotNull { name ->
                    val getter = data.javaClass.methods.firstOrNull { method ->
                        method.name == name && method.parameterTypes.isEmpty()
                    } ?: return@mapNotNull null
                    runCatching { "$name=${getter.invoke(data)}" }.getOrNull()
                }
                .joinToString(",")
        }.orEmpty()
        val original = "0x${originalColor.toUInt().toString(16)}"
        val replacement = replacementColor?.let { "0x${it.toUInt().toString(16)}" } ?: "none"
        Log.i(
            "Diagnostic: finalImeButtonFill role=$diagnosticKey original=$original " +
                "replacement=$replacement alpha=${replacementColor?.let(Color::alpha) ?: -1} key={$details}"
        )
    }

    /** Verified single-int border funnel for the S1/S7 `symbol` ImeButton only. */
    fun hookT9SymbolRailBorder() {
        hookScopedT9SymbolDividerPaint()
        runCatching {
            val buttonClass = resolveSelfDrawButtonClass() ?: return
            val setter = buttonClass.declaredMethods.singleOrNull { method ->
                method.returnType == Void.TYPE &&
                    method.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType)) &&
                    (method.name == "y0" || method.name == "m43143y0")
            } ?: return
            setter.isAccessible = true
            setter.hookBefore { param ->
                if (!ModernActionSettings.isColorBorderAppearanceEnabled()) return@hookBefore
                val button = param.thisObject ?: return@hookBefore
                val owner = findT9SymbolRailOwner(button) ?: return@hookBefore
                param.args[0] = resolveKeyBorderColor(owner.resources)
            }
            Log.i("Success: Hook T9 symbol rail final border setter=${setter.name}")
        }.onFailure {
            Log.i("Failed: Hook T9 symbol rail final border")
            Log.i(it)
        }
    }

    /**
     * WeType 3.5.0 resolves the T9 symbol-rail hairline through the semantic attr
     * `ime_color_09`, whose theme values are obfuscated color resources. Keep this scoped to the
     * self-draw `handwriteType` drawer and T9 keyboard owners instead of replacing the attr globally.
     */
    private fun hookScopedT9SymbolDividerPaint() {
        if (t9SymbolDividerPaintHookInstalled) return
        runCatching {
            val drawMethodPackage = "$WETYPE_KEYBOARD_SELFDRAW_PREFIX$DRAWMETHOD_PACKAGE_SUFFIX"
            val classLoader = HookEnvironment.resolveClassLoader(null) ?: run {
                Log.i("Failed: Hook scoped T9 symbol divider paint because classLoader is unavailable")
                return@runCatching
            }
            val semanticClassNames = scopedT9SymbolDividerDrawerClassNames(drawMethodPackage, classLoader)
            var drawerClasses = t9SymbolDividerCandidateClassNames(
                drawMethodPackage,
                classLoader,
                semanticClassNames,
                includeStructuralFallback = semanticClassNames.isEmpty()
            )
                .asSequence()
                .mapNotNull { loadClassOrNull(it, classLoader) }
                .filter { clazz ->
                    clazz.name in semanticClassNames || isPotentialSemanticDividerDrawerClass(clazz)
                }
                .distinctBy { it.name }
                .toList()
            if (drawerClasses.isEmpty() && semanticClassNames.isNotEmpty()) {
                drawerClasses = t9SymbolDividerCandidateClassNames(
                    drawMethodPackage,
                    classLoader,
                    semanticClassNames,
                    includeStructuralFallback = true
                )
                    .asSequence()
                    .mapNotNull { loadClassOrNull(it, classLoader) }
                    .filter { clazz ->
                        clazz.name in semanticClassNames || isPotentialSemanticDividerDrawerClass(clazz)
                    }
                    .distinctBy { it.name }
                    .toList()
            }
            var constructorHooks = 0
            var drawHooks = 0
            val hookedPaintRefreshMethods = LinkedHashSet<Method>()
            drawerClasses.forEach { clazz ->
                hookAllConstructors(clazz) { param ->
                    val drawer = param.thisObject ?: return@hookAllConstructors
                    val keyboard = param.args.firstOrNull { it is View } as? View
                    applyT9SymbolDividerPaintColor(drawer, keyboard)
                }
                constructorHooks += clazz.declaredConstructors.size
                generateSequence(clazz as Class<*>?) { it.superclass }
                    .takeWhile {
                        it != Any::class.java &&
                            it.name.startsWith("$WETYPE_KEYBOARD_SELFDRAW_PREFIX$DRAWMETHOD_PACKAGE_SUFFIX")
                    }
                    .flatMap { it.declaredMethods.asSequence() }
                    .sortedByDescending(::isSelfDrawDrawerButtonDrawMethod)
                    .filter(::isSelfDrawDrawerPaintRefreshMethod)
                    .filter(hookedPaintRefreshMethods::add)
                    .forEach { method ->
                        runCatching {
                            method.isAccessible = true
                            method.hookBefore { param ->
                                val drawer = param.thisObject ?: return@hookBefore
                                applyT9SymbolDividerPaintColor(
                                    drawer,
                                    resolveT9SymbolDividerKeyboardHint(param.args)
                                )
                            }
                            drawHooks++
                        }.onFailure {
                            Log.i("Diagnostic: skip T9 symbol divider draw hook method=${method.declaringClass.name}.${method.name}")
                            Log.i(it)
                        }
                    }
            }
            val hookCount = constructorHooks + drawHooks
            if (hookCount > 0) {
                t9SymbolDividerPaintHookInstalled = true
            }
            Log.i(
                "Success: Hook scoped T9 symbol divider paint installed=${hookCount > 0} classes=${drawerClasses.size} " +
                    "semanticClasses=${semanticClassNames.size} constructors=$constructorHooks " +
                    "drawMethods=$drawHooks"
            )
        }.onFailure {
            Log.i("Failed: Hook scoped T9 symbol divider paint")
            Log.i(it)
        }
    }

    private fun t9SymbolDividerCandidateClassNames(
        drawMethodPackage: String,
        classLoader: ClassLoader,
        semanticClassNames: Set<String>,
        includeStructuralFallback: Boolean
    ): Set<String> {
        val names = linkedSetOf<String>()
        names += semanticClassNames
        if (!includeStructuralFallback) return names
        names += hostDexClassNames(drawMethodPackage)
        names += generatedShortDrawMethodClassNames(drawMethodPackage)
            .filter { loadClassOrNull(it, classLoader) != null }
        return names
    }

    private fun generatedShortDrawMethodClassNames(drawMethodPackage: String): Sequence<String> = sequence {
        val chars = ('a'..'z').map(Char::toString) + ('0'..'9').map(Char::toString)
        chars.forEach { yield(drawMethodPackage + it) }
        chars.forEach { first -> chars.forEach { second -> yield(drawMethodPackage + first + second) } }
    }

    private fun scopedT9SymbolDividerDrawerClassNames(
        drawMethodPackage: String,
        classLoader: ClassLoader
    ): Set<String> {
        val sourcePaths = hostDexSourcePaths()
        if (sourcePaths.isEmpty()) return emptySet()
        val cacheKey = sourcePaths.joinToString(File.pathSeparator)
        return t9SymbolDividerSemanticDrawerClassNamesBySource.getOrPut(cacheKey) {
            val classNames = linkedSetOf<String>()
            runCatching { System.loadLibrary("dexkit") }.onFailure {
                Log.i("Failed: Load DexKit for T9 symbol divider semantic scan")
                Log.i(it)
                return@getOrPut emptySet()
            }
            sourcePaths.forEach { sourcePath ->
                runCatching {
                    DexKitBridge.create(sourcePath).use { bridge ->
                        val attrField = findSemanticHostAttrField(
                            bridge,
                            classLoader,
                            KeyBorderSeparatorPolicy.T9_SYMBOL_DIVIDER_ATTR
                        ) ?: return@use
                        attrField.readers
                            .asSequence()
                            .map { it.declaredClassName }
                            .filter { it.startsWith(drawMethodPackage) }
                            .filterTo(classNames) { className ->
                                className.substringAfterLast('.').isNotBlank()
                            }
                    }
                }.onFailure {
                    Log.i("Failed: Scan T9 symbol divider attr readers in $sourcePath")
                    Log.i(it)
                }
            }
            Log.i("Diagnostic: T9 symbol divider semantic drawer classes=$classNames")
            classNames.toSet()
        }
    }

    private fun findSemanticHostAttrField(
        bridge: DexKitBridge,
        classLoader: ClassLoader,
        attrName: String
    ): FieldData? {
        val expectedAttrId = resolveHostResourceId(attrName, "attr", WETYPE_ATTR_R_CLASS)
        return bridge.findField {
            searchPackages(HOST_RESOURCE_CLASS_PREFIX)
            matcher {
                name = attrName
                type = "int"
            }
        }.asSequence()
            .filter { fieldData ->
                fieldData.declaredClassName.startsWith(HOST_RESOURCE_CLASS_PREFIX) &&
                    expectedAttrId?.let { expected ->
                        runCatching {
                            val field = fieldData.getFieldInstance(classLoader)
                            field.isAccessible = true
                            field.getInt(null) == expected
                        }.getOrDefault(false)
                    } ?: (fieldData.declaredClassName == WETYPE_ATTR_R_CLASS)
            }
            .minWithOrNull(
                compareBy<FieldData>(
                    { if (it.declaredClassName == WETYPE_ATTR_R_CLASS) 0 else 1 },
                    FieldData::declaredClassName
                )
            )
    }

    private fun isPotentialSemanticDividerDrawerClass(clazz: Class<*>): Boolean {
        if (Modifier.isAbstract(clazz.modifiers) ||
            !clazz.name.startsWith("$WETYPE_KEYBOARD_SELFDRAW_PREFIX$DRAWMETHOD_PACKAGE_SUFFIX") ||
            clazz.name.contains('$')
        ) return false
        val paintFields = t9SymbolDividerPaintFields(clazz).size
        if (paintFields !in 1..8) return false
        val hasViewConstructor = clazz.declaredConstructors.any { constructor ->
            constructor.parameterTypes.any { type -> View::class.java.isAssignableFrom(type) }
        }
        val hasDrawerTypeGetter = generateSequence(clazz as Class<*>?) { it.superclass }
            .takeWhile { it != Any::class.java }
            .flatMap { it.declaredMethods.asSequence() }
            .any { method ->
                !Modifier.isStatic(method.modifiers) &&
                    method.parameterTypes.isEmpty() &&
                    method.returnType == String::class.java
            }
        val hasPaintRefreshMethod = generateSequence(clazz as Class<*>?) { it.superclass }
            .takeWhile {
                it != Any::class.java &&
                    it.name.startsWith("$WETYPE_KEYBOARD_SELFDRAW_PREFIX$DRAWMETHOD_PACKAGE_SUFFIX")
            }
            .flatMap { it.declaredMethods.asSequence() }
            .any(::isSelfDrawDrawerPaintRefreshMethod)
        return hasPaintRefreshMethod && (hasViewConstructor || hasDrawerTypeGetter)
    }

    private fun isSelfDrawDrawerPaintRefreshMethod(method: Method): Boolean =
        !Modifier.isAbstract(method.modifiers) &&
            !Modifier.isStatic(method.modifiers) &&
        method.returnType == Void.TYPE &&
            method.parameterTypes.any { it == Canvas::class.java }

    private fun isSelfDrawDrawerButtonDrawMethod(method: Method): Boolean =
        !Modifier.isAbstract(method.modifiers) &&
            !Modifier.isStatic(method.modifiers) &&
            method.returnType == Void.TYPE &&
            method.parameterTypes.firstOrNull() == Canvas::class.java &&
            method.parameterTypes.drop(1).any { type ->
                type.name == KEY_DATA_CLASS || type.name.contains("selfdraw.bean.KeyData")
            }

    private fun applyT9SymbolDividerPaintColor(drawer: Any, keyboardHint: View? = null) {
        if (!ModernActionSettings.isColorBorderAppearanceEnabled() ||
            !WeTypeSettings.isAppearanceEnabledXposed()
        ) return
        val verifiedDrawerType = KeyBorderSeparatorPolicy.isScopedT9SymbolDividerDrawerType(
            selfDrawDrawerType(drawer)
        )
        if (!verifiedDrawerType) return
        val keyboard = keyboardHint ?: selfDrawDrawerKeyboard(drawer) ?: return
        if (!KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardHostClass(
                keyboard.javaClass.name,
                semanticDrawerTypeVerified = verifiedDrawerType
            )
        ) return
        val color = resolveKeyBorderColor(keyboard.resources)
        var applied = false
        t9SymbolDividerPaintFields(drawer.javaClass).forEach { field ->
            val paint = runCatching { field.get(drawer) as? Paint }.getOrNull() ?: return@forEach
            if (paint.style != Paint.Style.STROKE) return@forEach
            if (paint.color != color) {
                paint.color = color
                applied = true
            }
        }
        if (applied) recordKeyThemeActualHit(KeyAttrRole.Divider, 0)
    }

    private fun resolveT9SymbolDividerKeyboardHint(args: List<Any?>): View? {
        args.firstOrNull { it is View }?.let { return it as View }
        return args.asSequence()
            .filterNotNull()
            .mapNotNull(::findT9SymbolRailOwner)
            .firstOrNull()
    }

    private fun selfDrawDrawerType(drawer: Any): String? {
        val clazz = drawer.javaClass
        val method = selfDrawDrawerTypeMethodByClass[clazz]
            ?: if (clazz in selfDrawDrawerTypeMethodMisses) {
                return null
            } else {
                resolveSelfDrawDrawerTypeMethod(clazz)?.also { selfDrawDrawerTypeMethodByClass[clazz] = it }
                    ?: run {
                        selfDrawDrawerTypeMethodMisses += clazz
                        return null
                    }
            }
        return runCatching { method.invoke(drawer) as? String }.getOrNull()
    }

    private fun resolveSelfDrawDrawerTypeMethod(clazz: Class<*>): Method? =
        generateSequence(clazz as Class<*>?) { it.superclass }
            .takeWhile { it != Any::class.java }
            .flatMap { it.declaredMethods.asSequence() }
            .firstOrNull { method ->
                !Modifier.isStatic(method.modifiers) &&
                    method.parameterTypes.isEmpty() &&
                    method.returnType == String::class.java
            }
            ?.also { it.isAccessible = true }

    private fun selfDrawDrawerKeyboard(drawer: Any): View? {
        val clazz = drawer.javaClass
        val method = selfDrawDrawerKeyboardGetterByClass[clazz]
            ?: if (clazz in selfDrawDrawerKeyboardGetterMisses) {
                return null
            } else {
                resolveSelfDrawDrawerKeyboardGetter(clazz)?.also { selfDrawDrawerKeyboardGetterByClass[clazz] = it }
                    ?: run {
                        selfDrawDrawerKeyboardGetterMisses += clazz
                        return null
                    }
            }
        return runCatching { method.invoke(drawer) as? View }.getOrNull()
    }

    private fun resolveSelfDrawDrawerKeyboardGetter(clazz: Class<*>): Method? =
        generateSequence(clazz as Class<*>?) { it.superclass }
            .takeWhile { it != Any::class.java }
            .flatMap { it.declaredMethods.asSequence() }
            .firstOrNull { method ->
                !Modifier.isStatic(method.modifiers) &&
                    method.parameterTypes.isEmpty() &&
                    View::class.java.isAssignableFrom(method.returnType)
            }
            ?.also { it.isAccessible = true }

    private fun t9SymbolDividerPaintFields(clazz: Class<*>): List<Field> =
        t9SymbolDividerPaintFieldsByClass.getOrPut(clazz) {
            generateSequence(clazz as Class<*>?) { it.superclass }
                .takeWhile {
                    it != Any::class.java &&
                        it.name.startsWith("$WETYPE_KEYBOARD_SELFDRAW_PREFIX$DRAWMETHOD_PACKAGE_SUFFIX")
                }
                .flatMap { it.declaredFields.asSequence() }
                .filter { field ->
                    !Modifier.isStatic(field.modifiers) && Paint::class.java.isAssignableFrom(field.type)
                }
                .onEach { it.isAccessible = true }
                .toList()
        }

    private enum class KeyAttrRole {
        NormalFill,
        FunctionFill,
        ActionFill,
        NormalPressed,
        FunctionPressed,
        ActionPressed,
        NormalShadow,
        FunctionShadow,
        ActionShadow,
        Border,
        Divider
    }

    private fun resolveSelfDrawButtonClass(): Class<*>? {
        if (selfDrawButtonClassResolutionAttempted) return resolvedSelfDrawButtonClass
        synchronized(selfDrawButtonClassResolutionLock) {
            if (selfDrawButtonClassResolutionAttempted) return resolvedSelfDrawButtonClass
            val classLoader = HookEnvironment.resolveClassLoader(null)
            val resolved = classLoader?.let(::findSelfDrawButtonClassByFeature)
            resolvedSelfDrawButtonClass = resolved
            selfDrawButtonClassResolutionAttempted = true
            if (resolved == null) {
                Log.i("Diagnostic: ImeButton feature class unresolved; final key hooks kept inactive")
            } else {
                Log.i("Success: Resolve ImeButton by feature class=${resolved.name}")
            }
            return resolved
        }
    }

    private fun findSelfDrawButtonClassByFeature(classLoader: ClassLoader): Class<*>? {
        val packageName = WETYPE_KEYBOARD_SELFDRAW_PREFIX.removeSuffix(".")
        val knownNames = listOf(
            "${WETYPE_KEYBOARD_SELFDRAW_PREFIX}j",
            "${WETYPE_KEYBOARD_SELFDRAW_PREFIX}a",
            "${WETYPE_KEYBOARD_SELFDRAW_PREFIX}b"
        )
        val keyDataClass = loadClassOrNull(KEY_DATA_CLASS, classLoader) ?: return null
        fun matches(clazz: Class<*>): Boolean {
            if (Modifier.isAbstract(clazz.modifiers) || clazz.name.substringBeforeLast('.') != packageName) return false
            val methods = clazz.declaredMethods.filterNot { Modifier.isStatic(it.modifiers) }
            val noArgMethods = methods.filter { it.parameterTypes.isEmpty() }
            val intGetters = noArgMethods.filter { it.returnType == Int::class.javaPrimitiveType }
            val colorGetterEvidence = intGetters.count { method ->
                method.name in setOf(
                    "getBgColor", "i", "getShadowColor", "Y", "getPressMaskColor", "X",
                    "getBorderColor", "k", "getBgCorner", "j"
                )
            }
            val hasKeyData = noArgMethods.any { keyDataClass.isAssignableFrom(it.returnType) }
            val hasViewParent = noArgMethods.any { View::class.java.isAssignableFrom(it.returnType) }
            val hasKeyTextOrId = noArgMethods.count { it.returnType == String::class.java } >= 2
            val hasStringSetter = methods.any {
                it.returnType == Void.TYPE && it.parameterTypes.contentEquals(arrayOf(String::class.java))
            }
            return hasKeyData && hasViewParent && hasKeyTextOrId && hasStringSetter &&
                intGetters.size >= 8 && colorGetterEvidence >= 3
        }

        val knownMatches = knownNames.mapNotNull { loadClassOrNull(it, classLoader) }
            .distinctBy { it.name }
            .filter(::matches)
        if (knownMatches.size == 1) return knownMatches.single()
        if (knownMatches.size > 1) {
            Log.i("Diagnostic: Ambiguous known ImeButton classes=${knownMatches.joinToString { it.name }}")
            return null
        }

        val chars = ('a'..'z').map(Char::toString) + ('0'..'9').map(Char::toString)
        val shortNames = sequence {
            chars.forEach { yield(it) }
            chars.forEach { first -> chars.forEach { second -> yield(first + second) } }
        }
        val structuralMatches = shortNames.mapNotNull { shortName ->
            loadClassOrNull("$packageName.$shortName", classLoader)
        }.distinctBy { it.name }.filter(::matches).take(2).toList()
        if (structuralMatches.size != 1) {
            if (structuralMatches.size > 1) {
                Log.i("Diagnostic: Ambiguous structural ImeButton classes=${structuralMatches.joinToString { it.name }}")
            }
            return null
        }
        return structuralMatches.single()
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

    private fun isFloatingPopupTextOrSymbolStack(): Boolean {
        return floatingPopupDrawContext.get() != null || floatViewOutlineDrawScope.get() != null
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

    /**
     * Overrides the per-key background corner radius. The host reads [KeyData.bgCorner] (a design-unit
     * value, default 16) for every key and scales it together with the key size, so returning the
     * user's configured value here applies a uniform, size-proportional corner to all keys. Hooked on
     * the readable, serialization-stable bean class/getter rather than any obfuscated identifier.
     */
    fun hookKeyboardKeyCorner() {
        runCatching {
            val bgCornerGetter = resolveKeyDataBgCornerGetter()
                ?: error("Failed to resolve KeyData.bgCorner getter")
            bgCornerGetter.hookAfter { param ->
                if (!ModernActionSettings.isKeyToolbarAppearanceEnabled() ||
                    !WeTypeSettings.isAppearanceEnabledXposed() ||
                    !ModernActionSettings.hasKeyCornerOverride()
                ) return@hookAfter
                param.result = resolveKeyboardKeyCornerDesignRadius().toFloat()
            }
            hookT9SymbolRailFinalCorner()
            Log.i(
                "Success: Hook WeType keyboard key corner " +
                    "class=${bgCornerGetter.declaringClass.name} method=${bgCornerGetter.name}"
            )
        }.onFailure {
            Log.i("Failed: Hook WeType keyboard key corner")
            Log.i(it)
        }
    }

    private fun resolveKeyDataBgCornerGetter(): Method? {
        val classLoader = HookEnvironment.resolveClassLoader(null)
        fun Class<*>.bgCornerGetter(): Method? =
            runCatching { getMethod("getBgCorner") }.getOrNull()
                ?.takeIf { method ->
                    method.parameterTypes.isEmpty() &&
                        (method.returnType == Float::class.javaObjectType ||
                            method.returnType == Float::class.javaPrimitiveType ||
                            Number::class.java.isAssignableFrom(method.returnType))
                }
                ?: resolveKotlinPropertyGetter(this, "bgCorner")

        loadClassOrNull(KEY_DATA_CLASS, classLoader)?.bgCornerGetter()?.let { return it }

        return hostDexClassNames("$WETYPE_KEYBOARD_SELFDRAW_PREFIX").asSequence()
            .mapNotNull { loadClassOrNull(it, classLoader) }
            .mapNotNull { candidate ->
                candidate.bgCornerGetter()?.takeIf { method ->
                    candidate.declaredMethods.any { ownerMethod ->
                        ownerMethod.parameterTypes.isEmpty() &&
                            ownerMethod.returnType == String::class.java
                    }
                }
            }
            .firstOrNull()
            ?.also { it.isAccessible = true }
    }

    /**
     * ImeButton can retain the converted corner cached before the KeyData getter hook runs. Keep the
     * final per-button pixel getter tied to the same source as KeyData.bgCorner so every layout,
     * pressed state and popup cover follows one radius chain.
     */
    private fun hookT9SymbolRailFinalCorner() {
        val buttonClass = resolveSelfDrawButtonClass() ?: return
        val cornerGetter = buttonClass.methods.singleOrNull { method ->
            method.parameterTypes.isEmpty() &&
                method.returnType == Int::class.javaPrimitiveType &&
                method.name == "getBgCorner"
        } ?: buttonClass.declaredMethods.singleOrNull { method ->
            method.parameterTypes.isEmpty() &&
                method.returnType == Int::class.javaPrimitiveType &&
                method.name == "j"
        } ?: return
        cornerGetter.isAccessible = true
        cornerGetter.hookAfter { param ->
            if (!ModernActionSettings.isKeyToolbarAppearanceEnabled() ||
                !WeTypeSettings.isAppearanceEnabledXposed() ||
                !ModernActionSettings.hasKeyCornerOverride()
            ) return@hookAfter
            param.result = resolveKeyboardKeyVisualCornerPx()
        }
    }

    private fun isT9SymbolRailButton(button: Any): Boolean {
        synchronized(t9SymbolRailButtonCache) {
            t9SymbolRailButtonCache[button]?.let { return it }
        }
        val result = findT9SymbolRailOwner(button) != null
        if (result) {
            synchronized(t9SymbolRailButtonCache) {
                t9SymbolRailButtonCache[button] = true
            }
        }
        return result
    }

    private fun findT9SymbolRailOwner(button: Any): View? {
        var owner = runCatching { button.invokeMethodAs<Any>("W") as? View }.getOrNull()
            ?: runCatching { button.invokeMethodAs<Any>("getParent") as? View }.getOrNull()
            ?: return null
        var depth = 0
        while (!KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardClass(owner.javaClass.name) && depth++ < 2) {
            owner = owner.parent as? View ?: return null
        }
        val t9Owner = owner.takeIf {
            KeyBorderSeparatorPolicy.isT9SymbolDividerKeyboardClass(it.javaClass.name)
        } ?: return null
        if (!isT9SymbolRailButton(button, t9Owner)) return null
        return t9Owner
    }

    private fun isT9SymbolRailButton(button: Any, owner: View): Boolean {
        val main = resolveImeButtonMainTextPreferred(button)
        if (isT9SymbolRailMainText(main)) return true
        if (configuredKeyIdForMainText(main.orEmpty()) == "S1_key_7") return false
        resolveImeButtonSemanticKeyIdPreferred(button)?.let { semantic ->
            if (isT9SymbolRailSemanticId(semantic)) return true
            if (isOrdinaryT9SevenKeyId(semantic)) return false
        }
        val fallback = resolveImeButtonObfuscatedKeyIdFallback(button)
        return isT9SymbolRailFallbackId(fallback, owner)
    }

    private fun resolveImeButtonMainTextPreferred(button: Any): String? {
        val cached = imeButtonMainTextCache[button]?.text
        if (!cached.isNullOrBlank()) return cached
        return runCatching { button.invokeMethodAs<Any>("getMainText") as? String }.getOrNull()
            ?: runCatching { button.invokeMethodAs<Any>("R") as? String }.getOrNull()
    }

    private fun resolveImeButtonSemanticKeyIdPreferred(button: Any): String? {
        val cached = imeButtonLastKeyIds[button]
        if (!cached.isNullOrBlank()) return cached
        val publicRaw = runCatching { button.invokeMethodAs<Any>("getKeyId") as? String }.getOrNull()
            ?: runCatching { button.invokeMethodAs<Any>("getId") as? String }.getOrNull()
        return publicRaw?.let(::normalizeHostConfiguredKeyId) ?: publicRaw
    }

    private fun resolveImeButtonObfuscatedKeyIdFallback(button: Any): String? {
        val raw = runCatching { button.invokeMethodAs<Any>("K") as? String }.getOrNull()
        return raw?.let(::normalizeHostConfiguredKeyId) ?: raw
    }

    private fun isT9SymbolRailMainText(value: String?): Boolean {
        val normalized = value?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return normalized == "@#" || normalized == "符"
    }

    private fun isT9SymbolRailSemanticId(value: String?): Boolean {
        val normalized = value?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return normalized == "symbol" ||
            normalized == "symbols" ||
            normalized == "s1_recycleview" ||
            normalized == "s7_key_symbol"
    }

    private fun isT9SymbolRailFallbackId(value: String?, owner: View): Boolean {
        val normalized = value?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized == "symbol" ||
            normalized == "symbols" ||
            normalized == "s1_recycleview" ||
            normalized == "s7_key_symbol"
        ) return true
        if (!isOrdinaryT9SevenKeyId(value)) return false
        return owner.javaClass.name.contains("StrokeT9Keyboard") ||
            owner.javaClass.name.contains("S7StrokeT9Keyboard")
    }

    private fun isOrdinaryT9SevenKeyId(value: String?): Boolean =
        value?.trim()?.equals("S1_key_7", ignoreCase = true) == true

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
        val ownerClass = resolveFloatViewOutlineOwnerClass(classLoader)
        val onDraw = ownerClass.getDeclaredMethod("onDraw", Canvas::class.java).apply { isAccessible = true }
        onDraw.hookBeforeAfter(
            before = { param ->
                val previous = floatViewOutlineDrawScope.get()
                param.setObjectExtra("wetyper_previous_outline_scope", previous)
                if (previous == null) {
                    val ownerView = param.thisObject as? View
                    floatViewOutlineDrawScope.set(
                        FloatViewOutlineDrawScope(
                            ownerClass.name,
                            ownerView?.resources,
                            ownerView?.resources?.configuration?.uiMode?.let { uiMode ->
                                uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                                    android.content.res.Configuration.UI_MODE_NIGHT_YES
                            } ?: isDarkModeOrSystem(ownerView?.resources)
                        )
                    )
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
                val paint = param.args[1] as? Paint ?: return@hookBeforeAfter
                if (scope.fillApplied || paint.style != Paint.Style.FILL) return@hookBeforeAfter
                val background = WeTypeSettings.resolvePopupBackgroundArgbXposed(
                    scope.darkMode,
                    scope.resources
                ) ?: return@hookBeforeAfter
                param.setObjectExtra("wetyper_outline_original_color", paint.color)
                paint.color = background
                scope.fillApplied = true
                if (floatViewOutlineDiagnosticCount < 2) {
                    floatViewOutlineDiagnosticCount++
                    Log.i(
                        "Diagnostic: FloatViewOutline background applied host=${scope.hostClass} " +
                            "argb=${String.format("%08X", background)}"
                    )
                }
            },
            after = { param ->
                val paint = param.args.getOrNull(1) as? Paint ?: return@hookBeforeAfter
                val original = param.getObjectExtra("wetyper_outline_original_color") as? Int
                if (original != null) paint.color = original
            }
        )
        Log.i("Success: Hook FloatViewOutline first-fill background owner=${ownerClass.name}")
    }

    private fun resolveFloatViewOutlineOwnerClass(classLoader: ClassLoader): Class<*> {
        val packagePrefix = WETYPE_FLOAT_KEY_OUTLINE_CLASS.substringBeforeLast('.') + "."
        val cacheKey = "${hostLookupIdentity()}|$packagePrefix"
        floatViewOutlineOwnerClassCache[cacheKey]?.let { cachedName ->
            val cached = loadClassOrNull(cachedName, classLoader)
            if (cached != null && View::class.java.isAssignableFrom(cached) &&
                cached.declaredMethods.any { method ->
                    method.name == "onDraw" && method.returnType == Void.TYPE &&
                        method.parameterTypes.contentEquals(arrayOf(Canvas::class.java))
                }
            ) {
                return cached
            }
            floatViewOutlineOwnerClassCache.remove(cacheKey)
        }
        val knownName = "${packagePrefix}u"
        val candidates = (sequenceOf(knownName) + hostDexClassNames(packagePrefix).asSequence())
            .distinct()
            .mapNotNull { loadClassOrNull(it, classLoader) }
            .mapNotNull { clazz ->
                if (!View::class.java.isAssignableFrom(clazz)) return@mapNotNull null
                val onDraw = clazz.declaredMethods.firstOrNull { method ->
                    method.name == "onDraw" && method.returnType == Void.TYPE &&
                        method.parameterTypes.contentEquals(arrayOf(Canvas::class.java))
                } ?: return@mapNotNull null
                var score = 4
                if (clazz.declaredFields.any { Paint::class.java.isAssignableFrom(it.type) } ||
                    clazz.declaredMethods.any { method ->
                        method.parameterTypes.isEmpty() && Paint::class.java.isAssignableFrom(method.returnType)
                    }
                ) score += 4
                if (clazz.declaredFields.any { field ->
                        field.type.name.startsWith(packagePrefix) && !field.type.isPrimitive
                    }
                ) score += 2
                if (android.widget.FrameLayout::class.java.isAssignableFrom(clazz)) score += 2
                if (clazz.declaredMethods.any { method ->
                        method.name == "onLayout" && method.returnType == Void.TYPE &&
                            method.parameterTypes.contentEquals(
                                arrayOf(
                                    Boolean::class.javaPrimitiveType,
                                    Int::class.javaPrimitiveType,
                                    Int::class.javaPrimitiveType,
                                    Int::class.javaPrimitiveType,
                                    Int::class.javaPrimitiveType
                                )
                            )
                    }
                ) score += 1
                if (clazz.declaredConstructors.any { constructor ->
                        constructor.parameterTypes.firstOrNull() == Context::class.java
                    }
                ) score += 1
                if (clazz.name == knownName) score += 1
                Triple(clazz, onDraw, score)
            }
            .sortedByDescending { it.third }
            .toList()
        val best = candidates.firstOrNull() ?: error("FloatView outline draw owner not found")
        val secondScore = candidates.getOrNull(1)?.third ?: Int.MIN_VALUE
        check(best.third >= 10 && best.third > secondScore) {
            "FloatView outline draw owner ambiguous: " +
                candidates.take(3).joinToString { "${it.first.name}:${it.third}" }
        }
        return best.first.also { owner ->
            floatViewOutlineOwnerClassCache[cacheKey] = owner.name
            Log.i("Diagnostic: FloatView outline owner score=${best.third} class=${owner.name}")
        }
    }

    private fun hookImeButtonFloatTextAndLongPressByFeature() {
        runCatching {
            val buttonClass = resolveSelfDrawButtonClass()
                ?: error("ImeButton feature class not found")
            val classLoader = buttonClass.classLoader
                ?: HookEnvironment.resolveClassLoader(null)
                ?: error("Host class loader unavailable")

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
            val getterReadDepth = object : ThreadLocal<Int>() {
                override fun initialValue(): Int = 0
            }

            fun <T> guardedGetterRead(block: () -> T?): T? {
                if ((getterReadDepth.get() ?: 0) > 0) return null
                getterReadDepth.set((getterReadDepth.get() ?: 0) + 1)
                return try {
                    block()
                } finally {
                    val depth = (getterReadDepth.get() ?: 1) - 1
                    if (depth <= 0) getterReadDepth.remove() else getterReadDepth.set(depth)
                }
            }

            fun rawKeyId(button: Any): String? =
                guardedGetterRead {
                    keyGetter?.let { getter ->
                        runCatching { getter.invoke(button) as? String }.getOrNull()
                    }
                }?.let(::normalizeHostConfiguredKeyId)

            fun mainText(button: Any): String? {
                val currentKeyId = rawKeyId(button)
                val cached = imeButtonMainTextCache[button]
                if (currentKeyId != null && cached?.keyId == currentKeyId) return cached.text
                return guardedGetterRead {
                    runCatching { mainGetter.invoke(button) as? String }.getOrNull()?.also {
                        imeButtonMainTextCache[button] = ImeButtonMainTextSnapshot(currentKeyId, it)
                    }
                } ?: cached?.text
            }

            fun keyId(button: Any): String? {
                val raw = rawKeyId(button)
                val cached = imeButtonMainTextCache[button]
                val main = when {
                    raw != null && cached?.keyId == raw -> cached.text
                    raw == null -> cached?.text ?: mainText(button)
                    else -> null
                }
                val className = button.javaClass.name
                // Emoji/function keys can transiently share the number drawer's text fields while
                // the host rebinds layouts. Never infer a numeric key from "123" when the concrete
                // identity says emoji; keep it outside every number-key label replacement path.
                if (EmojiKeyIdentityPolicy.isEmoji(null, raw, className) ||
                    EmojiKeyIdentityPolicy.isEmoji(null, main, className)
                ) {
                    imeButtonLastKeyIds.remove(button)
                    return null
                }
                val resolved = raw ?: main?.let(::configuredKeyIdForMainText)
                if (resolved != null) {
                    imeButtonLastKeyIds[button] = resolved
                    return resolved
                }
                return imeButtonLastKeyIds[button]
            }

            fun keyboardClass(button: Any): String? =
                runCatching { button.javaClass.getMethod("B").invoke(button)?.javaClass?.name }.getOrNull()

            fun cachedFloatText(button: Any, keyId: String): String? {
                val cached = imeButtonFloatTextCache[button] ?: return null
                if (cached.keyId == keyId) return cached.text
                imeButtonFloatTextCache.remove(button)
                return null
            }

            fun configuredFloatText(button: Any, keyId: String): String? =
                ModernActionSettings.upBubbleTextInScope(
                    keyId,
                    keyboardClass(button),
                    "ime-button-persist",
                    QwertyUpSymbolScopePolicy.normalizedRoleForKeyId(keyId)
                )

            fun installFloatTextGuard(view: View, keyIdHint: String, provider: () -> String?) {
                if (imeButtonFloatTextLayoutGuards.containsKey(view)) return
                val listener = View.OnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    val button = v ?: return@OnLayoutChangeListener
                    val keyId = imeButtonLastKeyIds[button] ?: keyIdHint
                    val custom = provider()?.takeIf { it.isNotEmpty() } ?: return@OnLayoutChangeListener
                    val current = floatField?.let { field ->
                        runCatching { field.get(button) as? String }.getOrNull()
                    }
                    if (current == null || current == custom) return@OnLayoutChangeListener
                    runCatching { floatField.set(button, custom) }
                    imeButtonFloatTextCache[button] = ImeButtonFloatTextSnapshot(keyId, custom)
                    button.invalidate()
                }
                imeButtonFloatTextLayoutGuards[view] = listener
                view.addOnLayoutChangeListener(listener)
                view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) = Unit
                    override fun onViewDetachedFromWindow(v: View) {
                        imeButtonFloatTextLayoutGuards.remove(v)?.let(v::removeOnLayoutChangeListener)
                        v.removeOnAttachStateChangeListener(this)
                    }
                })
            }

            fun persistFloatText(button: Any, keyId: String, custom: String): Boolean {
                if (custom.isEmpty()) return false
                var changed = false
                val current = floatField?.let { field ->
                    runCatching { field.get(button) as? String }.getOrNull()
                }
                if (current != custom) {
                    if (floatField != null) {
                        runCatching {
                            if (floatField.get(button) != custom) {
                                floatField.set(button, custom)
                                changed = true
                            }
                        }
                    }
                    imeButtonFloatTextCache[button] = ImeButtonFloatTextSnapshot(keyId, custom)
                }
                if (button is View) {
                    installFloatTextGuard(button, keyId) {
                        cachedFloatText(button, keyId) ?: configuredFloatText(button, keyId)
                    }
                    if (changed) button.invalidate()
                }
                if (changed && !imeButtonFloatTextPersistenceLogged) {
                    imeButtonFloatTextPersistenceLogged = true
                    Log.i("Success: Persist ImeButton floatText key=$keyId value=$custom")
                }
                return changed
            }

            fun replacementForButton(button: Any): KeyDisplayCustomizationPolicy.Replacement? {
                if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return null
                val keyId = rawKeyId(button) ?: imeButtonLastKeyIds[button] ?: return null
                return ModernActionSettings.keyDisplayReplacement(keyId)
            }

            fun cachedCustomKeyDisplayIconConfig(keyId: String?): KeyDisplayIconConfig? {
                if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return null
                ensureKeyDisplayVirtualIconRegistryFresh()
                return keyDisplayIconByNormalizedKey[normalizeKeyDisplayRuntimeKeyId(keyId)]
            }

            fun customIconForButton(button: Any): KeyDisplayIconConfig? {
                if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return null
                ensureKeyDisplayVirtualIconRegistryFresh()
                val keyId = rawKeyId(button) ?: imeButtonLastKeyIds[button] ?: return null
                val cacheKey = normalizeKeyDisplayRuntimeKeyId(keyId)
                keyDisplayIconByButton[button]?.let { cached ->
                    if (cached.keyId == cacheKey) return cached.icon
                    keyDisplayIconByButton.remove(button)
                }
                val iconConfig = keyDisplayIconByNormalizedKey[cacheKey] ?: return null
                keyDisplayIconByButton[button] = KeyDisplayButtonIconSnapshot(cacheKey, iconConfig)
                if (keyDisplayIconRuntimeHitLogs.getAndIncrement() < 3) {
                    Log.i(
                        "Success: Runtime key display custom icon key=$cacheKey " +
                            "type=${iconConfig.type} ref=${iconConfig.resourceRef}"
                    )
                }
                return iconConfig
            }

            val knownUtilityGetters = setOf(
                mainGetter,
                keyGetter,
                floatGetter
            ).filterNotNull().toSet()

            fun semanticGetterScore(method: Method, semanticName: String): Int {
                val name = method.name
                if (name.equals(semanticName, ignoreCase = true)) return 100
                val lower = name.lowercase(Locale.ROOT)
                val semantic = semanticName.lowercase(Locale.ROOT)
                if (lower.contains(semantic.removePrefix("get"))) return 80
                return when (name) {
                    "u", "L", "M", "N", "J", "H" -> 20
                    else -> 0
                }
            }

            fun Method.isKeyDisplayAccessorCandidate(): Boolean =
                !Modifier.isStatic(modifiers) &&
                    !Modifier.isAbstract(modifiers) &&
                    !Modifier.isNative(modifiers) &&
                    !isSynthetic &&
                    this !in knownUtilityGetters &&
                    parameterTypes.isEmpty()

            val imageSourceGetters = buttonClass.declaredMethods.filter { method ->
                method.isKeyDisplayAccessorCandidate() &&
                    (method.returnType == String::class.java ||
                        method.returnType == Int::class.javaPrimitiveType ||
                        method.returnType == java.lang.Integer::class.java) &&
                    (
                        method.name.equals("getImgSrc", ignoreCase = true) ||
                            method.name.equals("getImgSrcPressed", ignoreCase = true) ||
                            method.name in setOf("L", "M", "N")
                        )
            }
                .sortedByDescending { method ->
                    maxOf(
                        semanticGetterScore(method, "getImgSrc"),
                        semanticGetterScore(method, "getImgSrcPressed")
                    )
                }
                .take(6)
                .onEach { it.isAccessible = true }
            val drawerTypeGetters = buttonClass.declaredMethods.filter { method ->
                method.isKeyDisplayAccessorCandidate() &&
                    method !in imageSourceGetters &&
                    method.returnType == String::class.java &&
                    (
                        method.name.equals("getDrawerType", ignoreCase = true) ||
                            method.name in setOf("u")
                        )
            }
                .sortedByDescending { method -> semanticGetterScore(method, "getDrawerType") }
                .take(3)
                .onEach { it.isAccessible = true }
            val iconWidthGetters = buttonClass.declaredMethods.filter { method ->
                method.isKeyDisplayAccessorCandidate() &&
                    (method.returnType == Int::class.javaPrimitiveType ||
                        method.returnType == java.lang.Integer::class.java) &&
                    (method.name.equals("getIconWidth", ignoreCase = true) || method.name == "J")
            }
                .sortedByDescending { method -> semanticGetterScore(method, "getIconWidth") }
                .onEach { it.isAccessible = true }
            val iconHeightGetters = buttonClass.declaredMethods.filter { method ->
                method.isKeyDisplayAccessorCandidate() &&
                    (method.returnType == Int::class.javaPrimitiveType ||
                        method.returnType == java.lang.Integer::class.java) &&
                    (method.name.equals("getIconHeight", ignoreCase = true) || method.name == "H")
            }
                .sortedByDescending { method -> semanticGetterScore(method, "getIconHeight") }
                .onEach { it.isAccessible = true }

            floatSetter.hookBeforeAfter(
                before = { param ->
                    val button = param.thisObject ?: return@hookBeforeAfter
                    val original = param.args.firstOrNull() as? String
                    val keyId = keyId(button) ?: return@hookBeforeAfter
                    if (!original.isNullOrEmpty()) {
                        originalFloatTextsByKey[keyId] =
                            originalFloatTextsByKey[keyId].orEmpty() + original
                    }
                    val custom = configuredFloatText(button, keyId)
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
                    persistFloatText(button, keyId, custom)
                }
            )
            floatGetter.hookAfter { param ->
                val button = param.thisObject ?: return@hookAfter
                val keyId = keyId(button) ?: return@hookAfter
                val custom = cachedFloatText(button, keyId)
                    ?: configuredFloatText(button, keyId)?.also {
                        imeButtonFloatTextCache[button] = ImeButtonFloatTextSnapshot(keyId, it)
                    }
                if (custom == null) {
                    imeButtonFloatTextCache.remove(button)
                    return@hookAfter
                }
                persistFloatText(button, keyId, custom)
                param.result = custom
            }
            mainGetter.hookAfter { param ->
                val button = param.thisObject ?: return@hookAfter
                val visibleText = param.result as? String
                val internalGetterRead = (getterReadDepth.get() ?: 0) > 0
                val raw = rawKeyId(button)
                val className = button.javaClass.name
                if (EmojiKeyIdentityPolicy.isEmoji(null, raw, className) ||
                    EmojiKeyIdentityPolicy.isEmoji(null, visibleText, className)
                ) {
                    imeButtonLastKeyIds.remove(button)
                    return@hookAfter
                }
                val keyId = raw
                    ?: visibleText?.let(::configuredKeyIdForMainText)
                    ?: imeButtonLastKeyIds[button]
                    ?: return@hookAfter
                imeButtonLastKeyIds[button] = keyId
                if (visibleText != null) {
                    imeButtonMainTextCache[button] = ImeButtonMainTextSnapshot(keyId, visibleText)
                }
                if (internalGetterRead) return@hookAfter
                if (!ModernActionSettings.isKeyDisplayCustomizationActive()) return@hookAfter
                val replacement = ModernActionSettings.keyDisplayReplacement(keyId)
                    ?: return@hookAfter
                param.result = if (replacement.hasCustomIcon && cachedCustomKeyDisplayIconConfig(keyId) != null) {
                    ""
                } else {
                    replacement.text
                }
            }
            drawerTypeGetters.forEach { getter ->
                getter.hookAfter { param ->
                    val button = param.thisObject ?: return@hookAfter
                    val keyId = rawKeyId(button) ?: imeButtonLastKeyIds[button] ?: return@hookAfter
                    param.result = if (cachedCustomKeyDisplayIconConfig(keyId) != null) "imageType" else "normalType"
                }
            }
            imageSourceGetters.forEach { getter ->
                getter.hookAfter { param ->
                    val button = param.thisObject ?: return@hookAfter
                    val iconConfig = customIconForButton(button) ?: return@hookAfter
                    param.result = if (getter.returnType == String::class.java) {
                        keyDisplayIconSourceForGetter(getter, iconConfig)
                    } else {
                        iconConfig.resourceId
                    }
                }
            }
            (iconWidthGetters + iconHeightGetters).distinct().forEach { getter ->
                getter.hookAfter { param ->
                    val button = param.thisObject ?: return@hookAfter
                    customIconForButton(button) ?: return@hookAfter
                    val original = (param.result as? Int)?.takeIf { it > 0 } ?: 64
                    param.result = original.coerceIn(32, 128)
                }
            }
            hookMoreSymbolUtilByFeature(classLoader, buttonClass, ::mainText, ::keyId)
            Log.i(
                "Success: Hook ImeButton floatText class=${buttonClass.name} " +
                    "id=${keyGetter?.name ?: "none"} main=${mainGetter.name} set=${floatSetter.name} get=${floatGetter.name} " +
                    "field=${floatField?.name ?: "none"} keyDisplayDrawable=" +
                    "${drawerTypeGetters.size}/${imageSourceGetters.size}/${iconWidthGetters.size}/${iconHeightGetters.size}"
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
            featureKey = "more_symbol_util",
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
            featureKey = "symbol_float_data",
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

    private fun resolveCustomKeyDisplayIconConfig(
        replacement: KeyDisplayCustomizationPolicy.Replacement
    ): KeyDisplayIconConfig? {
        val cacheKey = buildString {
            append(replacement.keyId)
            append('|')
            append(replacement.customIconPath)
            append('|')
            append(replacement.customIconExtension)
            append('|')
            append(keyDisplayIconDataSignature(replacement.customIconData))
        }
        keyDisplayIconConfigCache[cacheKey]?.let { return it }
        val path = resolveReadableCustomKeyDisplayIconPath(replacement) ?: return null
        val type = replacement.customIconExtension.ifBlank {
            path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        }.takeIf { it in setOf("svg", "xml", "png", "webp") } ?: return null
        val resourceName = keyDisplayVirtualResourceName(replacement.keyId)
        val resourceId = keyDisplayVirtualResourceId(resourceName)
        return KeyDisplayIconConfig(
            keyId = replacement.keyId,
            path = path,
            type = type,
            resourceName = resourceName,
            resourceRef = "@drawable/$resourceName",
            resourceId = resourceId
        ).also {
            keyDisplayIconConfigCache[cacheKey] = it
            keyDisplayIconByNormalizedKey[normalizeKeyDisplayRuntimeKeyId(replacement.keyId)] = it
            keyDisplayVirtualIconByName[resourceName] = it
            keyDisplayVirtualIconByResId[resourceId] = it
            if (keyDisplayIconResolvedLogs.getAndIncrement() < 3) {
                Log.i(
                    "Success: Resolve custom key display icon key=${replacement.keyId} " +
                        "type=$type path=${File(path).name} ref=@drawable/$resourceName"
                )
            }
        }
    }

    private fun keyDisplayIconSourceForGetter(getter: Method, iconConfig: KeyDisplayIconConfig): String {
        val name = getter.name.lowercase(Locale.ROOT)
        return when {
            "path" in name || "file" in name || name == "n" -> iconConfig.path
            "name" in name || name == "m" -> iconConfig.resourceName
            else -> iconConfig.resourceRef
        }
    }

    private fun keyDisplayVirtualResourceName(keyId: String): String {
        val safeKeyId = keyId.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_]+"), "_")
        return "wetyper_key_display_$safeKeyId"
    }

    private fun keyDisplayVirtualResourceId(resourceName: String): Int =
        0x7f7a0000 or (resourceName.hashCode() and 0x0000ffff)

    private fun keyDisplayIconDataSignature(data: String): String {
        if (data.isBlank()) return ""
        val length = data.length
        val head = data.take(16)
        val tail = data.takeLast(16)
        return "$length:$head:$tail"
    }

    private fun resolveReadableCustomKeyDisplayIconPath(
        replacement: KeyDisplayCustomizationPolicy.Replacement
    ): String? {
        replacement.customIconPath.takeIf { it.isNotBlank() }?.let { path ->
            if (File(path).isFile) return path
        }
        val data = replacement.customIconData.takeIf { it.isNotBlank() } ?: return null
        val extension = replacement.customIconExtension.ifBlank {
            replacement.customIconPath.substringAfterLast('.', "").lowercase(Locale.ROOT)
        }.takeIf { it in setOf("svg", "xml", "png", "webp") } ?: return null
        val context = currentApplicationContext() ?: return null
        val safeKeyId = replacement.keyId.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_]+"), "_")
        val output = File(
            File(context.filesDir, "key_display_icons").apply { if (!exists()) mkdirs() },
            "key_display_${safeKeyId}_${keyDisplayIconDataSignature(data).hashCode().toUInt().toString(16)}.$extension"
        )
        if (output.isFile && output.length() > 0L) return output.absolutePath
        return runCatching {
            val bytes = Base64.decode(data, Base64.DEFAULT)
            if (bytes.isEmpty() || bytes.size > 128 * 1024) return@runCatching null
            FileOutputStream(output, false).use { it.write(bytes) }
            output.parentFile?.listFiles()?.forEach { file ->
                if (file != output && file.name.startsWith("key_display_${safeKeyId}_")) {
                    runCatching { file.delete() }
                }
            }
            output.takeIf { it.isFile && it.length() > 0L }?.absolutePath
        }.onFailure {
            Log.e("Failed: materialize custom key icon key=${replacement.keyId} error=${it.message}")
        }.getOrNull()
    }

    private fun currentApplicationContext(): Context? = runCatching {
        val activityThread = Class.forName("android.app.ActivityThread")
        (activityThread.getMethod("currentApplication").invoke(null) as? android.app.Application)
            ?.applicationContext
    }.getOrNull()

    private fun keyDisplayDrawableDecodeContext(): Context? {
        val resources = currentHostResources() ?: return null
        return runCatching {
            object : android.content.ContextWrapper(null) {
                override fun getResources(): Resources = resources
                override fun getApplicationContext(): Context = this
            }
        }.getOrNull()
    }

    private fun normalizeHostConfiguredKeyId(value: String): String? = when {
        value.equals("abc", ignoreCase = true) -> "S7_key_abc"
        value.equals("S1_recycleview", ignoreCase = true) -> "S1_recycleview"
        value.equals("S7_recycleview", ignoreCase = true) -> "S7_recycleview"
        value.equals("S7_key_6", ignoreCase = true) -> "S7_key_star"
        value.equals("S7_key_7", ignoreCase = true) -> "S7_key_symbol"
        value.equals("S7_key_8", ignoreCase = true) -> "S7_key_comma"
        value.startsWith("S7_key_") -> normalizeConfiguredKeyId(value)
        else -> normalizeConfiguredKeyId(value)
    }

    private fun configuredKeyIdForMainText(mainText: String): String? {
        val value = mainText.trim()
        if (value.length == 1 && value[0].isLetter()) {
            return "S2_key_${value.lowercase()}"
        }
        value.lowercase(Locale.ROOT).let { lower ->
            when (lower) {
                "⌫", "删除", "删除键", "delete", "del", "backspace" -> return "S2_key_delete"
                "↩", "返回", "返回键", "return", "back", "re_enter" -> return "S2_key_return"
                "⌕", "🔍", "搜索", "搜索键", "search" -> return "S2_key_search"
                "发送", "发送键", "send" -> return "S2_key_send"
                "完成", "完成键", "done" -> return "S2_key_done"
                "确认", "确认键", "confirm" -> return "S2_key_confirm"
                "↵", "回车", "回车键", "换行", "enter" -> return "S2_key_enter"
                "space", "空格", "空格键" -> return "S2_key_space"
            }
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
        featureKey: String,
        knownNames: List<String>,
        feature: (Class<*>) -> Boolean
    ): Class<*>? {
        val cacheKey = "${hostLookupIdentity()}|$packagePrefix|$featureKey|${knownNames.joinToString(",")}"
        shortNamedFeatureClassCache[cacheKey]?.let { cachedName ->
            val cached = loadClassOrNull(cachedName, classLoader)
            if (cached != null && feature(cached)) return cached
            shortNamedFeatureClassCache.remove(cacheKey)
        }
        knownNames.forEach { name ->
            loadClassOrNull(name, classLoader)?.takeIf(feature)?.let { clazz ->
                shortNamedFeatureClassCache[cacheKey] = clazz.name
                return clazz
            }
        }
        val chars = ('a'..'z').map(Char::toString) + ('0'..'9').map(Char::toString)
        val names = sequence {
            chars.forEach { yield(it) }
            chars.forEach { first -> chars.forEach { second -> yield(first + second) } }
        }
        names.forEach { shortName ->
            loadClassOrNull("$packagePrefix.$shortName", classLoader)?.takeIf(feature)?.let { clazz ->
                shortNamedFeatureClassCache[cacheKey] = clazz.name
                return clazz
            }
        }
        return null
    }

    private fun normalizeConfiguredKeyId(value: String): String? {
        if (value.equals("abc", ignoreCase = true)) return "S7_key_abc"
        if (value.equals("S1_recycleview", ignoreCase = true)) return "S1_recycleview"
        if (value.equals("S7_recycleview", ignoreCase = true)) return "S7_recycleview"
        if (value.equals("S7_key_6", ignoreCase = true)) return "S7_key_star"
        if (value.equals("S7_key_7", ignoreCase = true)) return "S7_key_symbol"
        if (value.equals("S7_key_8", ignoreCase = true)) return "S7_key_comma"
        if (value.startsWith("S2_key_") || value.startsWith("S3_key_") || value.startsWith("S1_key_") ||
            value.startsWith("S7_key_")
        ) return value
        if (value.startsWith("S9_key_")) return value.replaceFirst("S9_key_", "S2_key_")
        if (value.startsWith("S17_key_")) return value.replaceFirst("S17_key_", "S2_key_")
        return null
    }

    private fun normalizeKeyDisplayRuntimeKeyId(value: String?): String {
        val keyId = value?.trim().orEmpty()
        if (keyId.equals("S1_recycleview", ignoreCase = true)) return "S1_recycleview"
        val normalized = normalizeConfiguredKeyId(keyId) ?: return keyId
        val marker = normalized.indexOf("_key_")
        if (marker >= 0) {
            when (normalized.substring(marker + 5).lowercase(Locale.ROOT)) {
                "delete", "backspace", "del" -> return "S2_key_delete"
                "return", "back", "re_enter" -> return "S2_key_return"
                "search" -> return "S2_key_search"
                "enter", "newline", "newline_clear" -> return "S2_key_enter"
                "send" -> return "S2_key_send"
                "done" -> return "S2_key_done"
                "confirm" -> return "S2_key_confirm"
                "space", "spacebar" -> return "S2_key_space"
            }
        }
        return when {
            normalized.startsWith("S3_key_") -> normalized.replaceFirst("S3_key_", "S2_key_")
            normalized.startsWith("S9_key_") -> normalized.replaceFirst("S9_key_", "S2_key_")
            normalized.startsWith("S17_key_") -> normalized.replaceFirst("S17_key_", "S2_key_")
            else -> normalized
        }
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
        val cacheKey = hostLookupIdentity()
        hoverSymbolSelectionMethodsCache[cacheKey]?.takeIf { it.isNotEmpty() }?.let { cached ->
            if (cached.all { candidate ->
                    !Modifier.isAbstract(candidate.method.modifiers) &&
                        !Modifier.isNative(candidate.method.modifiers) &&
                        View::class.java.isAssignableFrom(candidate.viewGetter.returnType)
                }
            ) return cached
            hoverSymbolSelectionMethodsCache.remove(cacheKey)
        }
        val classNames = linkedSetOf<String>()
        hostDexSourcePaths().forEach { path ->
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
                    if (Modifier.isStatic(method.modifiers) ||
                        Modifier.isAbstract(method.modifiers) ||
                        Modifier.isNative(method.modifiers) ||
                        method.isBridge ||
                        method.isSynthetic ||
                        method.returnType != Void.TYPE ||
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
            .also { hoverSymbolSelectionMethodsCache[cacheKey] = it }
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
        args: MutableList<Any?>,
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
        args: List<Any?>,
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
        args: MutableList<Any?>,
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
                featureKey = "upper_slide_preview_exact",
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
                featureKey = "upper_slide_preview_fallback",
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
            val cornerFields = floatingKeyPopupBottomCornerFields(configClass)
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
                        maxSmallRadiusPx = anchor?.width()?.takeIf { it > 0 }?.div(2f),
                        cornerFields = cornerFields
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
        maxSmallRadiusPx: Float? = null,
        cornerFields: List<Field> = floatingKeyPopupBottomCornerFields(config.javaClass)
    ) {
        runCatching {
            val requestedRadius = resolveFloatingKeyPopupBottomCornerPx()
            val smallRadius = clampFloatingKeyPopupCornerPx(requestedRadius, maxSmallRadiusPx)
            cornerFields.forEach { field -> field.setFloat(config, smallRadius) }
        }.onFailure {
            Log.i("Failed: Apply preview radius fields")
            Log.i(it)
        }
    }

    private fun hookFloatingKeyPopupDimenConfigCorner() {
        runCatching {
            val configClass = loadClassOrNull(WETYPE_FLOAT_KEY_DIMEN_CONFIG_CLASS)
                ?: error("Failed to load float view dimen config")
            val coverCornerGetters = floatingKeyPopupBottomCornerGetters(configClass)
            val cornerFields = floatingKeyPopupBottomCornerFields(configClass)
            if (cornerFields.isNotEmpty()) {
                hookAllConstructors(configClass) { param ->
                    param.thisObject?.let { applyFloatingKeyPopupCornerFields(it, cornerFields = cornerFields) }
                }
                // Some host builds recalculate the lower-cover radius lazily from i() after the
                // constructor/outline boundary. Keep the verified getter tied to the same key
                // radius as well, otherwise the popup silently falls back to its stock bottom arc.
                coverCornerGetters.forEach { method ->
                    method.hookAfter { it.result = clampFloatingKeyPopupCornerPx(resolveFloatingKeyPopupBottomCornerPx()) }
                }
                Log.i(
                    "Success: Hook FloatViewDimenConfig semanticFields=" +
                        "${floatingKeyPopupSemanticBottomCornerFields(configClass).size} " +
                        "fallbackFields=${floatingKeyPopupObfuscatedBottomCornerFallbackFields(configClass).size} " +
                        "getters=${coverCornerGetters.size}; preserve c"
                )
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

    private fun floatingKeyPopupBottomCornerFields(configClass: Class<*>): List<Field> {
        return floatingKeyPopupSemanticBottomCornerFields(configClass).ifEmpty {
            floatingKeyPopupObfuscatedBottomCornerFallbackFields(configClass)
        }
    }

    private fun floatingKeyPopupSemanticBottomCornerFields(configClass: Class<*>): List<Field> {
        val roleSignals = listOf("bottom", "lower", "cover", "selected", "small")
        val geometrySignals = listOf("corner", "radius")
        return configClass.declaredFields.filter { field ->
            field.type == Float::class.javaPrimitiveType &&
                geometrySignals.any { signal -> field.name.contains(signal, ignoreCase = true) } &&
                roleSignals.any { signal -> field.name.contains(signal, ignoreCase = true) }
        }.onEach { it.isAccessible = true }
    }

    private fun floatingKeyPopupObfuscatedBottomCornerFallbackFields(configClass: Class<*>): List<Field> {
        val fallbackNames = setOf("d", "e")
        return configClass.declaredFields.filter { field ->
            field.type == Float::class.javaPrimitiveType && field.name in fallbackNames
        }.onEach { it.isAccessible = true }
    }

    private fun floatingKeyPopupBottomCornerGetters(configClass: Class<*>): List<Method> {
        return floatingKeyPopupSemanticBottomCornerGetters(configClass).ifEmpty {
            floatingKeyPopupObfuscatedBottomCornerFallbackGetters(configClass)
        }
    }

    private fun floatingKeyPopupSemanticBottomCornerGetters(configClass: Class<*>): List<Method> {
        val names = setOf(
            "getCoverCorner",
            "getBottomCorner",
            "getLowerCorner",
            "getSelectedCorner",
            "getSmallCorner"
        )
        return configClass.declaredMethods.filter { method ->
            method.parameterTypes.isEmpty() &&
            method.returnType == Float::class.javaPrimitiveType &&
                method.name in names
        }.onEach { it.isAccessible = true }
    }

    private fun floatingKeyPopupObfuscatedBottomCornerFallbackGetters(configClass: Class<*>): List<Method> {
        val names = setOf("i")
        return configClass.declaredMethods.filter { method ->
            method.parameterTypes.isEmpty() &&
                method.returnType == Float::class.javaPrimitiveType &&
                method.name in names
        }.onEach { it.isAccessible = true }
    }

    private fun clampFloatingKeyPopupCornerPx(requestedRadius: Float, maxSmallRadiusPx: Float? = null): Float {
        val maxRadius = maxSmallRadiusPx
            ?.let { (it - FLOAT_POPUP_CORNER_SAFE_INSET_PX).coerceAtLeast(0f) }
            ?: return requestedRadius.coerceAtLeast(0f)
        return requestedRadius.coerceIn(0f, maxRadius)
    }

    private fun resolveFloatingKeyPopupBottomCornerPx(): Float {
        return resolveKeyboardKeyVisualCornerPx().toFloat()
    }

    private fun resolveKeyboardKeyCornerPx(): Int {
        cachedKeyboardKeyCornerPx.takeIf { it != UNRESOLVED_KEY_CORNER_PX }?.let { return it }
        // KeyData.bgCorner is a 1080-wide design coordinate. The final ImeButton getter and popup
        // outline both consume pixels, so convert once through the host utility and share it.
        val designRadius = resolveKeyboardKeyCornerDesignRadius()
        return convertKeyboardDesignCornerToPx(designRadius).also { cachedKeyboardKeyCornerPx = it }
    }

    private fun resolveKeyboardKeyCornerDesignRadius(): Int =
        WeTypeSettings.getKeyCornerRadiusXposed() + KEY_CORNER_BGCORNER_OFFSET

    private fun resolveKeyboardKeyVisualCornerPx(): Int {
        cachedKeyboardKeyVisualCornerPx.takeIf { it != UNRESOLVED_KEY_CORNER_PX }?.let { return it }
        return convertKeyboardDesignCornerToPx(WeTypeSettings.getKeyCornerRadiusXposed()).also {
            cachedKeyboardKeyVisualCornerPx = it
        }
    }

    private fun convertKeyboardDesignCornerToPx(designRadius: Int): Int {
        return runCatching {
            val utilClass = loadClassOrNull("com.tencent.wetype.plugin.hld.utils.l1")
                ?: error("Failed to load WxImeUIUtil")
            val instance = utilClass.getStaticObject("a") ?: error("WxImeUIUtil singleton missing")
            (instance.invokeMethodAs<Any>("A1", designRadius) as Number).toInt()
        }.getOrElse {
            // Raw design units are a safer fallback than density conversion because the keyboard
            // itself also treats this setting as a design-space value.
            designRadius
        }
    }

    fun hookCanvasTextOffset() {
        // Canvas.drawText is a global hot path in the IME process. Keep this API as a
        // compatibility no-op and prefer JSON/key-level adaptations for punctuation layout.
        if (punctuationOffsetCanvasHookInstalled) return
        punctuationOffsetCanvasHookInstalled = true
        Log.i("Diagnostic: punctuation Canvas text offset disabled for keyboard frame performance")
    }

    private fun enumerateHostKeyThemeAttrs(): Map<Int, KeyAttrRole> {
        val result = mutableMapOf<Int, KeyAttrRole>()
        hostResourceClassCandidates().forEach { clazz ->
            clazz.fields.forEach { field ->
                if (!Modifier.isStatic(field.modifiers) || field.type != Int::class.javaPrimitiveType) {
                    return@forEach
                }
                val semantic = HostKeyThemeAttrPolicy.classify(field.name) ?: return@forEach
                val id = runCatching { field.getInt(null) }.getOrNull() ?: return@forEach
                if (!isCompatibleHostResourceId(id, "attr")) return@forEach
                val role = when (semantic) {
                    HostKeyThemeAttrPolicy.Role.NormalFill -> KeyAttrRole.NormalFill
                    HostKeyThemeAttrPolicy.Role.FunctionFill -> KeyAttrRole.FunctionFill
                    HostKeyThemeAttrPolicy.Role.SearchFill,
                    HostKeyThemeAttrPolicy.Role.SendFill -> KeyAttrRole.ActionFill
                    HostKeyThemeAttrPolicy.Role.ActionFill -> KeyAttrRole.ActionFill
                    HostKeyThemeAttrPolicy.Role.NormalPressed -> KeyAttrRole.NormalPressed
                    HostKeyThemeAttrPolicy.Role.FunctionPressed -> KeyAttrRole.FunctionPressed
                    HostKeyThemeAttrPolicy.Role.SearchPressed,
                    HostKeyThemeAttrPolicy.Role.SendPressed -> KeyAttrRole.ActionPressed
                    HostKeyThemeAttrPolicy.Role.ActionPressed -> KeyAttrRole.ActionPressed
                    HostKeyThemeAttrPolicy.Role.NormalShadow -> KeyAttrRole.NormalShadow
                    HostKeyThemeAttrPolicy.Role.FunctionShadow -> KeyAttrRole.FunctionShadow
                    HostKeyThemeAttrPolicy.Role.SearchShadow,
                    HostKeyThemeAttrPolicy.Role.SendShadow -> KeyAttrRole.ActionShadow
                    HostKeyThemeAttrPolicy.Role.ActionShadow -> KeyAttrRole.ActionShadow
                    HostKeyThemeAttrPolicy.Role.Border -> KeyAttrRole.Border
                    HostKeyThemeAttrPolicy.Role.Divider -> KeyAttrRole.Divider
                }
                result[id] = role
            }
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
            KeyAttrRole.ActionFill -> return ImeActionKeyColorRuntime.colors(resources).normal
            KeyAttrRole.NormalPressed -> return resolvePressedKeyFillColor(resources, normal = true)
            KeyAttrRole.FunctionPressed -> return resolvePressedKeyFillColor(resources, normal = false)
            KeyAttrRole.ActionPressed -> return ImeActionKeyColorRuntime.colors(resources).pressed
            KeyAttrRole.ActionShadow -> return resolveKeyShadowColor(resources, role)
            KeyAttrRole.NormalShadow,
            KeyAttrRole.FunctionShadow,
            KeyAttrRole.Border,
            KeyAttrRole.Divider -> if (isDarkMode) DARK_KEY_COLOR_GROUP_ID else LIGHT_KEY_COLOR_GROUP_ID
        }
        val resolved = WeTypeSettings.getAppearanceColorXposed(groupId, resources)
        return if (role == KeyAttrRole.NormalFill ||
            role == KeyAttrRole.FunctionFill
        ) {
            ImeActionKeyColorRuntime.applyConfiguredFillAlpha(resolved)
        } else {
            resolved
        }
    }

    private fun resolvePressedKeyFillColor(resources: Resources, normal: Boolean): Int {
        val dark = isDarkMode(resources)
        return if (normal) {
            ImeActionKeyColorRuntime.normalKeyPressedColor(dark, resources)
        } else {
            ImeActionKeyColorRuntime.functionKeyPressedColor(dark, resources)
        }
    }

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
            KeyAttrRole.ActionShadow -> ImeActionKeyColorRuntime.colors(resources).shadow
            else -> {
                val groupId = if (isDarkMode) DARK_KEY_SHADOW_COLOR_GROUP_ID else LIGHT_KEY_SHADOW_COLOR_GROUP_ID
                WeTypeSettings.getAppearanceColorXposed(groupId, resources)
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
        val light = WeTypeSettings.getAppearanceColorXposed(
            LIGHT_KEY_BORDER_COLOR_GROUP_ID,
            resources
        )
        val dark = WeTypeSettings.getAppearanceColorXposed(
            DARK_KEY_BORDER_COLOR_GROUP_ID,
            resources
        )
        return KeyBorderSeparatorPolicy.configuredColor(isDarkMode, light, dark)
    }

    private fun resolveKeyReplacement(resources: Resources, role: KeyAttrRole): Int? {
        val layer = when (role) {
            KeyAttrRole.NormalFill,
            KeyAttrRole.FunctionFill,
            KeyAttrRole.ActionFill -> KeySurfaceOwnershipPolicy.Layer.Fill
            KeyAttrRole.NormalPressed,
            KeyAttrRole.FunctionPressed,
            KeyAttrRole.ActionPressed -> KeySurfaceOwnershipPolicy.Layer.PressedFill
            KeyAttrRole.NormalShadow,
            KeyAttrRole.FunctionShadow,
            KeyAttrRole.ActionShadow -> KeySurfaceOwnershipPolicy.Layer.Shadow
            KeyAttrRole.Border,
            KeyAttrRole.Divider -> KeySurfaceOwnershipPolicy.Layer.Border
        }
        if (!ModernActionSettings.isAppearanceEnabled() ||
            !WeTypeSettings.isAppearanceEnabledXposed() ||
            !isKeyReplacementSectionEnabled(layer)
        ) return null
        // Replace only colors already requested by the host. No extra background drawable is added,
        // so the host remains the shape/state-list/shadow owner while configured fill alpha works.
        if (!KeySurfaceOwnershipPolicy.shouldOverrideHostColor(layer)) return null
        val resolved = when {
            role == KeyAttrRole.Divider -> resolveKeyBorderColor(resources)
            layer == KeySurfaceOwnershipPolicy.Layer.Shadow -> resolveKeyShadowColor(resources, role)
            else -> resolveKeyColor(resources, role)
        }
        return resolved
    }

    private fun isKeyReplacementSectionEnabled(layer: KeySurfaceOwnershipPolicy.Layer): Boolean = when (layer) {
        KeySurfaceOwnershipPolicy.Layer.Fill,
        KeySurfaceOwnershipPolicy.Layer.PressedFill,
        KeySurfaceOwnershipPolicy.Layer.Shadow -> ModernActionSettings.isKeyToolbarAppearanceEnabled()
        KeySurfaceOwnershipPolicy.Layer.Border -> ModernActionSettings.isColorBorderAppearanceEnabled()
        KeySurfaceOwnershipPolicy.Layer.Foreground -> false
    }

    private fun isDarkMode(resources: Resources): Boolean =
        resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun candidateBackgroundDarkMode(
        resources: Resources,
        observedHostColor: Int?
    ): Boolean = isDarkMode(resources)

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
        if (candidateTextColorHookInstalled) return
        runCatching {
            val descriptor = resolveCandidateBindingDescriptor()
            ensureCandidateBindingHooks(descriptor)
            val textClass = descriptor.textClass ?: error("Failed to resolve candidate text class")
            val colorGetter = descriptor.textColorGetter
                ?: error("Failed to resolve candidate text color getter")
            colorGetter.hookAfter { param ->
                if (!ModernActionSettings.isCandidateAppearanceEnabled()) return@hookAfter
                if (!textClass.isInstance(param.thisObject)) return@hookAfter
                if (!ensureCandidateStyleOwner(
                        candidate = param.thisObject,
                        expectedId = descriptor.textId,
                        descriptor = descriptor
                    )
                ) return@hookAfter
                param.result = resolveCandidateTextStyle(param.thisObject)?.color ?: return@hookAfter
            }
            candidateTextColorHookInstalled = true
            Log.i(
                "Success: Hook candidate text final color class=${textClass.name} " +
                    "method=${colorGetter.name}"
            )
        }.onFailure {
            Log.i("Failed: Hook candidate special text color")
            Log.i(it)
        }
    }

    fun areCandidateAppearanceHooksInstalled(): Boolean =
        candidateTextColorHookInstalled &&
            candidateBackgroundAlphaHookInstalled &&
            candidateBackgroundLeftMarginHookInstalled &&
            candidateBackgroundCornerHookInstalled &&
            candidatePinyinLeftMarginHookInstalled

    private fun isDarkModeOrSystem(resources: Resources?): Boolean =
        (resources ?: Resources.getSystem()).configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    private fun createCandidateTextStyle(
        firstCandidate: Boolean,
        resources: Resources
    ): CandidateTextStyle {
        val darkMode = isDarkMode(resources)
        return CandidateTextStyle(
            firstCandidate = firstCandidate,
            darkMode = darkMode,
            settingsRevision = WeTypeSettings.xposedSnapshotRevision(),
            color = WeTypeSettings.getCandidateTextColorXposed(resources, firstCandidate)
        )
    }

    private fun createCandidateBackgroundStyle(
        firstCandidate: Boolean,
        resources: Resources,
        observedHostColor: Int? = null
    ): CandidateBackgroundStyle {
        val darkMode = candidateBackgroundDarkMode(resources, observedHostColor)
        return CandidateBackgroundStyle(
            firstCandidate = firstCandidate,
            darkMode = darkMode,
            observedHostColor = observedHostColor,
            settingsRevision = WeTypeSettings.xposedSnapshotRevision(),
            color = withForcedAlpha(
                WeTypeSettings.getCandidateBackgroundColorXposed(
                    darkMode,
                    firstCandidate,
                    resources
                ),
                WeTypeSettings.getCandidateBackgroundAlphaXposed(darkMode, firstCandidate)
            ),
            corner = WeTypeSettings.getCandidateBackgroundCornerXposed(firstCandidate, resources).roundToInt()
        )
    }

    private fun resolveCandidateTextStyle(candidate: Any?): CandidateTextStyle? {
        val owner = candidate ?: return null
        val current = candidateTextStyles[owner] ?: return null
        val resources = (owner as? View)?.resources ?: candidateStyleResources[owner]
            ?: return current
        val settingsRevision = WeTypeSettings.xposedSnapshotRevision()
        if (current.darkMode == isDarkMode(resources) &&
            current.settingsRevision == settingsRevision
        ) return current
        return createCandidateTextStyle(current.firstCandidate, resources).also {
            candidateTextStyles[owner] = it
        }
    }

    private fun resolveCandidateBackgroundStyle(candidate: Any?): CandidateBackgroundStyle? {
        return resolveCandidateBackgroundStyle(candidate, null)
    }

    private fun resolveCandidateBackgroundStyle(
        candidate: Any?,
        observedHostColor: Int?
    ): CandidateBackgroundStyle? {
        val owner = candidate ?: return null
        val current = candidateBackgroundStyles[owner] ?: return null
        val resources = (owner as? View)?.resources ?: candidateStyleResources[owner]
            ?: return current
        val settingsRevision = WeTypeSettings.xposedSnapshotRevision()
        val effectiveHostColor = observedHostColor ?: current.observedHostColor
        val darkMode = candidateBackgroundDarkMode(resources, effectiveHostColor)
        if (current.darkMode == darkMode &&
            current.settingsRevision == settingsRevision &&
            (observedHostColor == null || current.observedHostColor == observedHostColor)
        ) {
            val expectedColor = withForcedAlpha(
                WeTypeSettings.getCandidateBackgroundColorXposed(
                    darkMode,
                    current.firstCandidate,
                    resources
                ),
                WeTypeSettings.getCandidateBackgroundAlphaXposed(darkMode, current.firstCandidate)
            )
            val expectedCorner = WeTypeSettings
                .getCandidateBackgroundCornerXposed(current.firstCandidate, resources)
                .roundToInt()
            if (current.color == expectedColor && current.corner == expectedCorner) {
                return current
            }
        }
        return createCandidateBackgroundStyle(current.firstCandidate, resources, effectiveHostColor).also {
            candidateBackgroundStyles[owner] = it
        }
    }

    fun hookCandidateBackgroundCorner() {
        if (candidateBackgroundCornerHookInstalled) return
        runCatching {
            val descriptor = resolveCandidateBindingDescriptor()
            ensureCandidateBindingHooks(descriptor)
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            val cornerSetter = resolveKotlinPropertySetter(candidateViewClass, "cornerSize")
            if (cornerSetter != null) {
                val cornerGetter = resolveKotlinPropertyGetter(candidateViewClass, "cornerSize")
                cornerSetter.hookBefore { param ->
                    if (!ensureCandidateStyleOwner(
                        candidate = param.thisObject,
                        expectedId = descriptor.containerId,
                        descriptor = descriptor
                    )
                    ) return@hookBefore
                    if (!ModernActionSettings.isCandidateAppearanceEnabled()) return@hookBefore
                    if (candidateCornerWriteDepth.get() == 0) {
                        (param.args.firstOrNull() as? Number)?.toInt()?.let {
                            candidateOriginalCorners[param.thisObject] = it
                        }
                    }
                    val corner = resolveCandidateBackgroundStyle(param.thisObject)?.corner
                        ?: return@hookBefore
                    param.args[0] = corner
                    candidateAppliedCorners[param.thisObject] = corner
                }
                resolveCandidateBackgroundDrawMethod(candidateViewClass).hookBefore { param ->
                    if (!ensureCandidateStyleOwner(
                            candidate = param.thisObject,
                            expectedId = descriptor.containerId,
                            descriptor = descriptor
                        )
                    ) return@hookBefore
                    if (!ModernActionSettings.isCandidateAppearanceEnabled()) return@hookBefore
                    val corner = resolveCandidateBackgroundStyle(param.thisObject)?.corner
                        ?: return@hookBefore
                    val currentCorner = cornerGetter?.let { getter ->
                        runCatching { (getter.invoke(param.thisObject) as? Number)?.toInt() }.getOrNull()
                    }
                    if (currentCorner == corner && candidateAppliedCorners[param.thisObject] == corner) {
                        return@hookBefore
                    }
                    applyCandidateCorner(param.thisObject ?: return@hookBefore, corner, descriptor)
                }
            } else {
                val legacyCornerField = candidateViewClass.getDeclaredField("g").also {
                    it.isAccessible = true
                }
                resolveCandidateBackgroundDrawMethod(candidateViewClass).hookBefore { param ->
                    if (!ensureCandidateStyleOwner(
                            candidate = param.thisObject,
                            expectedId = descriptor.containerId,
                            descriptor = descriptor
                        )
                    ) return@hookBefore
                    if (!ModernActionSettings.isCandidateAppearanceEnabled()) return@hookBefore
                    candidateOriginalCorners.putIfAbsent(
                        param.thisObject,
                        legacyCornerField.getInt(param.thisObject)
                    )
                    val corner = resolveCandidateBackgroundStyle(param.thisObject)?.corner
                        ?: return@hookBefore
                    if (legacyCornerField.getInt(param.thisObject) == corner &&
                        candidateAppliedCorners[param.thisObject] == corner
                    ) return@hookBefore
                    legacyCornerField.setInt(param.thisObject, corner)
                    candidateAppliedCorners[param.thisObject] = corner
                }
            }
            candidateBackgroundCornerHookInstalled = true
            Log.i("Success: Hook candidate background corner property")
        }.onFailure {
            Log.i("Failed: Hook candidate background corner property")
            Log.i(it)
        }
    }

    private fun isFirstCandidateSelfDrawItem(candidateView: Any?): Boolean =
        candidateView != null &&
            (candidateTextStyles[candidateView]?.firstCandidate == true ||
                candidateBackgroundStyles[candidateView]?.firstCandidate == true)

    fun hookCandidateBackgroundAlpha() {
        if (candidateBackgroundAlphaHookInstalled) return
        runCatching {
            val descriptor = resolveCandidateBindingDescriptor()
            ensureCandidateBindingHooks(descriptor)
            val candidateViewClass = resolveCandidateSelfViewBaseClass()
            val resolvers = resolveCandidateBackgroundColorResolvers(candidateViewClass)
            check(resolvers.isNotEmpty()) {
                "Failed to find candidate background color resolver"
            }
            resolvers.forEach { resolver ->
                resolver.hookAfter { param ->
                    val hostColor = param.result as? Int
                    if (!ensureCandidateStyleOwner(
                            candidate = param.thisObject,
                            expectedId = descriptor.containerId,
                            descriptor = descriptor
                        )
                    ) return@hookAfter
                    if (!ModernActionSettings.isCandidateAppearanceEnabled()) return@hookAfter
                    param.result = resolveCandidateBackgroundStyle(param.thisObject, hostColor)?.color
                        ?: return@hookAfter
                }
            }
            candidateBackgroundAlphaHookInstalled = true
            Log.i(
                "Success: Hook candidate background color dynamicClass=${candidateViewClass.name} " +
                    "methods=${resolvers.joinToString { it.name }}"
            )
        }.onFailure {
            Log.i("Failed: Hook candidate background color")
            Log.i(it)
        }
    }

    private fun resolveCandidateBackgroundColorResolvers(owner: Class<*>): List<Method> {
        val candidates = owner.declaredMethods.filter { method ->
            !Modifier.isStatic(method.modifiers) &&
                !method.isBridge &&
                !method.isSynthetic &&
                method.parameterTypes.isEmpty() &&
                method.returnType == Int::class.javaPrimitiveType
        }
        val propertyGetter = resolveKotlinPropertyGetter(owner, "backgroundColor")
        val semanticResolvers = candidates
            .filter { CandidateAppearanceScopePolicy.acceptsBackgroundColorResolverName(it.name) }
        val structuralFallback = if (propertyGetter == null &&
            semanticResolvers.isEmpty() &&
            candidates.size == 1
        ) {
            candidates
        } else {
            emptyList()
        }
        return (listOfNotNull(propertyGetter) + semanticResolvers.sortedWith(
            compareBy<Method> { method ->
                CandidateAppearanceScopePolicy.backgroundColorResolverPriority(method.name)
            }.thenBy { it.name }
        ) + structuralFallback)
            .distinct()
            .onEach { it.isAccessible = true }
    }

    fun hookCandidateBackgroundLeftMargin() {
        if (candidateBackgroundLeftMarginHookInstalled) return
        runCatching {
            val descriptor = resolveCandidateBindingDescriptor()
            ensureCandidateBindingHooks(descriptor)
            val setInsetMethod = descriptor.setInsetMethod
                ?: error("Failed to resolve candidate inset method")
            val positionMethod = descriptor.positionMethod
                ?: error("Failed to resolve candidate position method")

            setInsetMethod.hookBefore { param ->
                if (candidateMarginInsetWriteDepth.get() != 0) return@hookBefore
                val itemRoot = param.thisObject ?: return@hookBefore
                if (!descriptor.itemRootClass.isInstance(itemRoot)) return@hookBefore
                val leftPadding = param.args[0] as? Int ?: return@hookBefore
                candidateItemRootBaseLeftPaddingPx[itemRoot] = leftPadding
                candidateItemRootAppliedLeftPaddingPx.remove(itemRoot)
            }
            setInsetMethod.hookAfter { param ->
                if (candidateMarginInsetWriteDepth.get() != 0) return@hookAfter
                val itemRoot = param.thisObject ?: return@hookAfter
                if (!descriptor.itemRootClass.isInstance(itemRoot)) return@hookAfter
                val position = runCatching { positionMethod.invoke(itemRoot) as Int }.getOrNull()
                    ?: return@hookAfter
                applyCandidateBackgroundLeftMargin(itemRoot, position, descriptor)
            }
            candidateBackgroundLeftMarginHookInstalled = true
            Log.i("Success: Hook candidate background left margin")
        }.onFailure {
            Log.i("Failed: Hook candidate background left margin")
            Log.i(it)
        }
    }

    fun hookCandidatePinyinLeftMargin() {
        if (candidatePinyinLeftMarginHookInstalled) return
        runCatching {
            val candidateViewClass = loadClassOrNull(CANDIDATE_VIEW_CLASS)
                ?: error("Failed to load ImeCandidateView")
            val containerId = resolveHostResourceId(
                CANDIDATE_PINYIN_CONTAINER_ID_NAME,
                "id",
                WETYPE_ID_R_CLASS
            ) ?: error("Failed to resolve $CANDIDATE_PINYIN_CONTAINER_ID_NAME")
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
            candidatePinyinLeftMarginHookInstalled = true
            Log.i("Success: Hook candidate pinyin left margin")
        }.onFailure {
            Log.i("Failed: Hook candidate pinyin left margin")
            Log.i(it)
        }
    }

    fun hookKeyboardLogo() {
        runCatching {
            val logoIvId = resolveHostResourceId("logo_iv", "id", WETYPE_ID_R_CLASS) ?: return
            val logoContainerId = resolveHostResourceId(
                "logo_container_rl",
                "id",
                WETYPE_ID_R_CLASS
            ) ?: return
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
                        nativeToolbarHostLogoStates[imageView] = ToolbarHostLogoState(resourceId = resId)
                        scheduleToolbarLogoReapply(imageView)
                    } else {
                        nativeToolbarHostLogoStates.remove(imageView)
                        clearToolbarHostLogoForegroundTint(imageView)
                    }
                } else if (param.method.name == "setImageDrawable") {
                    val drawable = param.args.getOrNull(0) as? Drawable
                    if (drawable !is WeTypeIconDrawable && drawable !is CustomToolbarLogoDrawable) {
                        nativeToolbarHostLogoStates[imageView] = ToolbarHostLogoState(drawable = drawable)
                        clearToolbarHostLogoForegroundTint(imageView)
                    }
                } else {
                    nativeToolbarHostLogoStates.remove(imageView)
                    clearToolbarHostLogoForegroundTint(imageView)
                }

                if (!isLogoFontRuntimeEnabled()) return@replaceLogo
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
                if (!isLogoFontRuntimeEnabled() ||
                    !isToolbarHostLogoView(imageView) ||
                    !WeTypeSettings.isCustomLogoEnabledXposed()
                ) {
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
                    if (isLogoFontRuntimeEnabled() && isToolbarHostLogoView(imageView)) {
                        ensureToolbarLogoBeforeDraw(imageView)
                    }
                }
            }
            runCatching {
                android.view.View::class.java.getDeclaredMethod("onAttachedToWindow").apply {
                    isAccessible = true
                }.hookAfter { param ->
                    val imageView = param.thisObject as? android.widget.ImageView
                        ?: return@hookAfter
                    if (isLogoFontRuntimeEnabled() && isToolbarHostLogoView(imageView)) {
                        scheduleToolbarLogoReapply(imageView)
                    }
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
                    if (isLogoFontRuntimeEnabled() && isToolbarHostLogoView(imageView)) {
                        scheduleToolbarLogoReapply(imageView)
                    }
                }
            }
            runCatching {
                android.view.View::class.java.getDeclaredMethod(
                    "onConfigurationChanged",
                    android.content.res.Configuration::class.java
                ).apply { isAccessible = true }.hookAfter { param ->
                    val imageView = param.thisObject as? android.widget.ImageView
                        ?: return@hookAfter
                    if (isLogoFontRuntimeEnabled() && isToolbarHostLogoView(imageView)) {
                        scheduleToolbarLogoReapply(imageView)
                    }
                }
            }
            runCatching {
                android.view.ViewGroup::class.java.getDeclaredMethod(
                    "onViewAdded",
                    View::class.java
                ).apply { isAccessible = true }.hookAfter { param ->
                    val parent = param.thisObject as? View ?: return@hookAfter
                    val added = param.args.getOrNull(0) as? View ?: return@hookAfter
                    if (isToolbarIconRuntimeEnabled()) {
                        bindToolbarItemContainer(parent)
                        bindToolbarItemContainer(added)
                    }
                    if (isLogoFontRuntimeEnabled()) {
                        scheduleToolbarLogoReapplyInTree(added)
                    }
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
                    if (isLogoFontRuntimeEnabled() && isToolbarHostLogoView(imageView)) {
                        scheduleToolbarLogoReapply(imageView)
                    }
                }
            }
            Log.i("Success: Hook WeType keyboard logo")
        }.onFailure {
            Log.i("Failed: Hook WeType keyboard logo")
            Log.i(it)
        }
    }


    private fun hookSettingsBackButtonBackgroundTint() {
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
                    scheduleSettingsBackButtonBackgroundTint(param.thisObject as? View)
                }
            )
            // AbstractC2015l.z0() installs ime_color_16 on this FrameLayout and then calls A.a().
            // Applying after A.a() therefore runs after the host background exists, while the
            // dedicated foreground child (the readable icon) remains untouched.
            backButtonClass.getMethod("a").hookAfter { param ->
                scheduleSettingsBackButtonBackgroundTint(param.thisObject as? View)
            }
            Log.i("Success: Hook settings back button background tint")
        }.onFailure {
            Log.i("Failed: Hook settings back button background tint")
            Log.i(it)
        }
    }

    private fun scheduleSettingsBackButtonBackgroundTint(view: View?) {
        view ?: return
        if (!isWhitelistedSettingsBackButtonContainer(view)) return
        view.post { applySettingsBackButtonBackgroundTint(view) }
        view.postDelayed({ applySettingsBackButtonBackgroundTint(view) }, 80L)
        view.postDelayed({ applySettingsBackButtonBackgroundTint(view) }, 240L)
    }

    private fun applySettingsBackButtonBackgroundTint(view: View) {
        if (!isWhitelistedSettingsBackButtonContainer(view)) return
        if (!isToolbarIconRuntimeEnabled()) {
            ViewCompat.setBackgroundTintList(view, null)
            view.invalidate()
            return
        }
        val darkMode = isDarkMode(view.resources)
        val backgroundArgb = WeTypeSettings.resolveToolbarDrawableArgbXposed(
            darkMode,
            background = true,
            resources = view.resources
        )
        if (backgroundArgb == null) {
            ViewCompat.setBackgroundTintList(view, null)
            view.invalidate()
            return
        }
        ViewCompat.setBackgroundTintList(view, toolbarHostLogoTintList(backgroundArgb))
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

    /**
     * Restores host-owned toolbar logos before API 102 retires this module generation.
     */
    fun prepareForHotReload() {
        clearCandidateAppearanceForHotReload()
        val logoStates = synchronized(nativeToolbarHostLogoStates) {
            nativeToolbarHostLogoStates.entries.toList().also { nativeToolbarHostLogoStates.clear() }
        }
        customLogoSetDepth.set(true)
        try {
            logoStates.forEach { (imageView, state) ->
                runCatching {
                    imageView.visibility = View.VISIBLE
                    state.resourceId?.let(imageView::setImageResource)
                        ?: imageView.setImageDrawable(state.drawable)
                    clearToolbarHostLogoForegroundTint(imageView)
                }
            }
        } finally {
            customLogoSetDepth.remove()
        }
    }

    private fun scheduleToolbarLogoReapply(imageView: android.widget.ImageView) {
        if (!isLogoFontRuntimeEnabled()) {
            restoreNativeToolbarHostLogo(imageView)
            return
        }
        if (!isToolbarHostLogoView(imageView)) return
        imageView.post { reapplyToolbarLogo(imageView) }
        imageView.postDelayed({ reapplyToolbarLogo(imageView) }, 80L)
        imageView.postDelayed({ reapplyToolbarLogo(imageView) }, 240L)
    }

    private fun refreshToolbarLogos() {
        val imageViews = synchronized(nativeToolbarHostLogoStates) {
            nativeToolbarHostLogoStates.keys.toList()
        }
        imageViews.forEach(::scheduleToolbarLogoReapply)
    }

    private fun reapplyToolbarLogo(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView)) return
        applyToolbarHostLogoTints(imageView)
        if (customLogoSetDepth.get() == true) return
        rememberNativeToolbarHostLogoState(imageView)
        if (!isLogoFontRuntimeEnabled()) {
            imageView.visibility = View.VISIBLE
            restoreNativeToolbarHostLogo(imageView)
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
            return
        }
        restoreNativeToolbarHostLogo(imageView)
    }

    private fun ensureToolbarLogoBeforeDraw(imageView: android.widget.ImageView) {
        if (!isToolbarHostLogoView(imageView)) return
        applyToolbarHostLogoTints(imageView)
        if (customLogoSetDepth.get() == true) return
        rememberNativeToolbarHostLogoState(imageView)
        if (!isLogoFontRuntimeEnabled()) {
            imageView.visibility = View.VISIBLE
            restoreNativeToolbarHostLogo(imageView)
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
            return
        }
        if (!WeTypeSettings.isForcePLogoEnabledXposed()) {
            restoreNativeToolbarHostLogo(imageView)
        }
    }

    private fun rememberNativeToolbarHostLogoState(imageView: android.widget.ImageView) {
        if (nativeToolbarHostLogoStates.containsKey(imageView)) return
        val drawable = imageView.drawable ?: return
        if (drawable is WeTypeIconDrawable || drawable is CustomToolbarLogoDrawable) return
        nativeToolbarHostLogoStates[imageView] = ToolbarHostLogoState(drawable = drawable)
    }

    private fun restoreNativeToolbarHostLogo(imageView: android.widget.ImageView): Boolean {
        val state = nativeToolbarHostLogoStates[imageView] ?: return false
        val drawable = imageView.drawable
        if (drawable !is WeTypeIconDrawable &&
            drawable !is CustomToolbarLogoDrawable &&
            drawable !is ColorDrawable
        ) {
            return false
        }
        customLogoSetDepth.set(true)
        try {
            state.resourceId?.let(imageView::setImageResource)
                ?: imageView.setImageDrawable(state.drawable)
        } finally {
            customLogoSetDepth.set(false)
        }
        return true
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
        val darkMode = isDarkMode(imageView.resources)
        clearToolbarHostLogoForegroundTint(imageView)
        val directParent = imageView.parent as? View ?: return
        if (!isLogoFontRuntimeEnabled()) {
            if (tintedToolbarHostLogoBackgrounds.remove(directParent) == true) {
                directParent.backgroundTintList = null
            }
            return
        }
        val backgroundArgb = WeTypeSettings.resolveToolbarDrawableArgbXposed(
            darkMode,
            background = true,
            resources = directParent.resources
        )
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
        val retryAfter = customLogoProviderRetryAfterByIdentity[identity] ?: 0L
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
            customLogoProviderRetryAfterByIdentity[identity] = NpResourceLifecyclePolicy.nextProviderRetryAfterUptime(
                SystemClock.uptimeMillis(),
                hasUsableCustomToolbarLogoDurableCopy(context, identity)
            )
            Log.i("Failed: Refresh custom toolbar logo from provider; using host cache")
            Log.i(it)
        }.getOrDefault(false)
        if (refreshed) customLogoProviderRetryAfterByIdentity.remove(identity)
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
        return hostResourceClassCandidates().asSequence()
            .flatMap { it.declaredFields.asSequence() }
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
        return hostResourceClassCandidates().asSequence()
            .flatMap { it.declaredFields.asSequence() }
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

    private fun isLogoFontRuntimeEnabled(): Boolean =
        ModernActionSettings.isLogoFontAppearanceEnabled() &&
            WeTypeSettings.isAppearanceEnabledXposed()

    private fun isToolbarIconRuntimeEnabled(): Boolean =
        ModernActionSettings.isToolbarIconAppearanceEnabled() &&
            WeTypeSettings.isAppearanceEnabledXposed()

    fun hookToolbarIconBackground() {
        runCatching {
            hookSettingsBackButtonBackgroundTint()
            resolveToolbarItemContainerId()

            android.view.View::class.java.getMethod(
                "setBackgroundResource", Int::class.javaPrimitiveType
            ).hookAfter { param ->
                if (!isToolbarIconRuntimeEnabled()) return@hookAfter
                val view = param.thisObject as? View ?: return@hookAfter
                if (isToolbarItemContainer(view)) bindToolbarItemContainer(view)
            }

            android.view.View::class.java.getMethod(
                "setBackground", Drawable::class.java
            ).hookAfter { param ->
                if (!isToolbarIconRuntimeEnabled()) return@hookAfter
                val view = param.thisObject as? View ?: return@hookAfter
                if (isToolbarItemContainer(view)) bindToolbarItemContainer(view)
            }

            View::class.java.getDeclaredMethod("onAttachedToWindow").hookAfter { param ->
                if (!isToolbarIconRuntimeEnabled()) return@hookAfter
                val view = param.thisObject as? View ?: return@hookAfter
                if (isToolbarItemContainer(view)) bindToolbarItemContainer(view)
            }

            Log.i("Success: Hook scoped WeType toolbar icon background tint")
        }.onFailure {
            Log.i("Failed: Hook scoped WeType toolbar icon background tint")
            Log.i(it)
        }
    }

    private fun resolveToolbarItemContainerId(): Int {
        toolbarItemContainerId.takeIf { it != View.NO_ID }?.let { return it }
        synchronized(boundToolbarContainers) {
            if (toolbarItemContainerId != View.NO_ID) return toolbarItemContainerId
            toolbarItemContainerId = resolveHostResourceId(
                TOOLBAR_ITEM_CONTAINER_ID_NAME,
                "id",
                WETYPE_ID_R_CLASS
            ) ?: View.NO_ID
        }
        return toolbarItemContainerId
    }

    private fun isToolbarItemContainer(view: View): Boolean {
        val id = view.id
        if (id != View.NO_ID) {
            val cachedId = resolveToolbarItemContainerId()
            if (cachedId != View.NO_ID && id == cachedId) return true
            if (id == toolbarLogoParentId) return true
            val semanticMatch = runCatching {
                isWeTypeResourcePackage(view.resources.getResourcePackageName(id)) &&
                    view.resources.getResourceTypeName(id) == "id" &&
                    view.resources.getResourceEntryName(id) == TOOLBAR_ITEM_CONTAINER_ID_NAME
            }.getOrDefault(false)
            if (semanticMatch) {
                toolbarItemContainerId = id
                hostResourceFieldIdCache["id:$TOOLBAR_ITEM_CONTAINER_ID_NAME"] = id
                return true
            }
        }
        return isToolbarItemContainerByStructure(view)
    }

    private fun bindToolbarItemContainer(container: View) {
        if (!isToolbarItemContainer(container)) return
        boundToolbarContainers[container] = true
        applyToolbarIconBackground(container)
    }

    private fun isToolbarItemContainerByStructure(view: View): Boolean {
        val className = view.javaClass.name.lowercase(Locale.ROOT)
        val entryName = resourceEntryName(view)?.lowercase(Locale.ROOT).orEmpty()
        if (entryName == TOOLBAR_ITEM_CONTAINER_ID_NAME) return true
        val toolbarHint = className.contains(TOOLBAR_ITEM_CLASS_HINT) || entryName.contains("toolbar")
        if (!toolbarHint || view !is ViewGroup) return false
        if (className.contains("item") || className.contains("container")) return true
        if (entryName.contains("item") || entryName.contains("container")) return true
        return containsToolbarLogoDescendant(view)
    }

    private fun containsToolbarLogoDescendant(view: View): Boolean {
        if (view is android.widget.ImageView && isToolbarHostLogoView(view)) return true
        if (view !is ViewGroup) return false
        for (index in 0 until view.childCount) {
            if (containsToolbarLogoDescendant(view.getChildAt(index))) return true
        }
        return false
    }

    private fun applyToolbarIconBackground(view: View) {
        if (toolbarDrawableTintDepth.get() == true || !isToolbarItemContainer(view)) return
        boundToolbarContainers[view] = true
        if (!isToolbarIconRuntimeEnabled()) {
            if (tintedToolbarContainers.remove(view) == true) {
                ViewCompat.setBackgroundTintList(view, null)
                view.invalidate()
            }
            return
        }
        val argb = WeTypeSettings.resolveToolbarDrawableArgbXposed(
            isDarkMode(view.resources),
            background = true,
            resources = view.resources
        )
        if (argb == null) {
            if (tintedToolbarContainers.remove(view) == true) {
                ViewCompat.setBackgroundTintList(view, null)
                view.invalidate()
            }
            return
        }
        ViewCompat.setBackgroundTintList(view, toolbarHostLogoTintList(argb))
        tintedToolbarContainers[view] = true
        view.invalidate()
    }

    private fun refreshToolbarAppearance() {
        val containers = synchronized(boundToolbarContainers) { boundToolbarContainers.keys.toList() }
        val backButtons = synchronized(settingsBackButtonContainers) { settingsBackButtonContainers.keys.toList() }
        containers.forEach { view -> view.post { applyToolbarIconBackground(view) } }
        backButtons.forEach { view -> view.post { applySettingsBackButtonBackgroundTint(view) } }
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
                candidatePinyinAttachListeners.remove(v)
                candidatePinyinBaseStartPaddingPx.remove(v)
                candidatePinyinBaseTopPaddingPx.remove(v)
                candidatePinyinBaseEndPaddingPx.remove(v)
                candidatePinyinBaseBottomPaddingPx.remove(v)
                candidatePinyinAppliedPaddingPx.remove(v)
                v.removeOnAttachStateChangeListener(this)
            }
        }
        view.addOnLayoutChangeListener(layoutListener)
        view.addOnAttachStateChangeListener(attachStateListener)
        candidatePinyinMarginListeners[view] = layoutListener
        candidatePinyinAttachListeners[view] = attachStateListener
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

    private fun resolveCandidateBindingDescriptor(): CandidateBindingDescriptor {
        resolvedCandidateBindingDescriptor?.let { return it }
        val scrollViewClass = loadClassOrNull(CANDIDATE_SCROLL_VIEW_CLASS)
            ?: error("Failed to load candidate scroll view")
        val itemRootClass = resolveCandidateItemRootClass(scrollViewClass)
        val selfViewBaseClass = resolveCandidateSelfViewBaseClass()
        val setInsetMethod = runCatching { itemRootClass.findMethodInHierarchy {
            parameterTypes.contentEquals(
                arrayOf(
                    Int::class.javaObjectType,
                    Int::class.javaObjectType,
                    Int::class.javaObjectType,
                    Int::class.javaObjectType
                )
            ) && returnType == Void.TYPE
        } }.getOrNull()
        val positionMethod = runCatching { itemRootClass.findMethod {
            parameterTypes.isEmpty() && returnType == Int::class.javaPrimitiveType
        } }.getOrNull()
        val contextMethod = runCatching { itemRootClass.findMethodInHierarchy {
            parameterTypes.isEmpty() && Context::class.java.isAssignableFrom(returnType)
        } }.getOrNull()
        val holderClass = itemRootClass.declaredFields
            .map { it.type }
            .firstOrNull { it.enclosingClass == scrollViewClass }
            ?: error("Failed to resolve candidate holder class")
        val holderItemRootMethod = holderClass.findMethod {
            parameterTypes.isEmpty() && itemRootClass.isAssignableFrom(returnType)
        }
        val adapterClass = scrollViewClass.declaredClasses
            .asSequence()
            .filter { nestedClass ->
                Modifier.isAbstract(nestedClass.modifiers) && !nestedClass.isInterface
            }
            .map { nestedClass ->
                val bindMethods = nestedClass.declaredMethods.filter { method ->
                    method.returnType == Void.TYPE &&
                        method.parameterTypes.contentEquals(
                            arrayOf(holderClass, Int::class.javaPrimitiveType)
                        )
                }
                val hasCreateMethod = nestedClass.declaredMethods.any { method ->
                    method.parameterTypes.contentEquals(
                        arrayOf(Context::class.java, ViewGroup::class.java, Int::class.javaPrimitiveType)
                    ) && holderClass.isAssignableFrom(method.returnType)
                }
                val linksToScrollView = nestedClass.declaredFields.any { field ->
                    field.type == scrollViewClass
                } || nestedClass.declaredMethods.any { method ->
                    method.returnType == Void.TYPE &&
                        method.parameterTypes.contentEquals(arrayOf(scrollViewClass))
                }
                val score = bindMethods.size * 4 + if (hasCreateMethod) 3 else 0 +
                    if (linksToScrollView) 2 else 0
                Triple(nestedClass, bindMethods, score)
            }
            .filter { (_, bindMethods, score) -> bindMethods.isNotEmpty() && score >= 7 }
            .maxByOrNull { it.third }
            ?.first
            ?: error("Failed to resolve candidate adapter class")
        val bindingMethods = adapterClass.declaredMethods
            .filter { method ->
                !Modifier.isAbstract(method.modifiers) &&
                    method.returnType == Void.TYPE &&
                    method.parameterTypes.contentEquals(
                        arrayOf(holderClass, Int::class.javaPrimitiveType)
                    )
            }
            .onEach { it.isAccessible = true }
            .ifEmpty { error("Failed to resolve candidate adapter bind methods") }
        val attachItemMethods = scrollViewClass.declaredMethods
            .filter { method ->
                method.returnType == Void.TYPE &&
                    method.parameterTypes.contentEquals(
                        arrayOf(itemRootClass, Int::class.javaPrimitiveType)
                    )
            }
            .onEach { it.isAccessible = true }
        val holderLookupMethods = scrollViewClass.declaredMethods
            .filter { method ->
                method.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType)) &&
                    holderClass.isAssignableFrom(method.returnType)
            }
            .onEach { it.isAccessible = true }
        val childLookupMethod = itemRootClass.findMethodInHierarchy {
            parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType)) &&
                selfViewBaseClass.isAssignableFrom(returnType)
        }
        val containerId = resolveHostResourceId(
            CANDIDATE_ITEM_CONTAINER_ID_NAME,
            "id",
            WETYPE_ID_R_CLASS
        ) ?: error("Failed to resolve $CANDIDATE_ITEM_CONTAINER_ID_NAME")
        val textId = resolveHostResourceId(
            CANDIDATE_ITEM_TEXT_ID_NAME,
            "id",
            WETYPE_ID_R_CLASS
        )
        val textClass = resolveCandidateSelfTextViewClass(selfViewBaseClass)
        val textColorGetter = textClass?.let(::resolveCandidateTextColorGetter)
        val hostViewGetter = runCatching {
            itemRootClass.findMethodInHierarchy {
                !Modifier.isStatic(modifiers) &&
                    parameterTypes.isEmpty() &&
                    View::class.java.isAssignableFrom(returnType)
            }
        }.getOrNull()
        val cornerSetter = resolveKotlinPropertySetter(selfViewBaseClass, "cornerSize")
        val legacyCornerField = if (cornerSetter == null) {
            runCatching { selfViewBaseClass.getDeclaredField("g") }.getOrNull()?.also {
                it.isAccessible = true
            }
        } else null
        return CandidateBindingDescriptor(
            scrollViewClass = scrollViewClass,
            itemRootClass = itemRootClass,
            selfViewBaseClass = selfViewBaseClass,
            holderClass = holderClass,
            setInsetMethod = setInsetMethod,
            positionMethod = positionMethod,
            contextMethod = contextMethod,
            holderItemRootMethod = holderItemRootMethod,
            bindingMethods = bindingMethods,
            attachItemMethods = attachItemMethods,
            holderLookupMethods = holderLookupMethods,
            childLookupMethod = childLookupMethod,
            containerId = containerId,
            textId = textId,
            textClass = textClass,
            textColorGetter = textColorGetter,
            hostViewGetter = hostViewGetter,
            cornerSetter = cornerSetter,
            legacyCornerField = legacyCornerField
        ).also { resolvedCandidateBindingDescriptor = it }
    }

    private fun ensureCandidateBindingHooks(descriptor: CandidateBindingDescriptor) {
        if (candidateBindingHookInstalled) return
        synchronized(this) {
            if (candidateBindingHookInstalled) return
            descriptor.bindingMethods.forEach { method ->
                method.hookAfter { param ->
                    val holder = param.args.getOrNull(0) ?: return@hookAfter
                    val position = param.args.getOrNull(1) as? Int ?: return@hookAfter
                    bindCandidateHolderStyles(holder, position, descriptor)
                }
            }
            descriptor.attachItemMethods.forEach { method ->
                method.hookAfter { param ->
                    val itemRoot = param.args.getOrNull(0) ?: return@hookAfter
                    val suppliedPosition = param.args.getOrNull(1) as? Int
                    val position = resolveCandidateItemPosition(
                        itemRoot,
                        suppliedPosition,
                        descriptor
                    ) ?: return@hookAfter
                    bindCandidateItemStyles(itemRoot, position, descriptor)
                }
            }
            descriptor.holderLookupMethods.forEach { method ->
                method.hookAfter { param ->
                    val holder = param.result ?: return@hookAfter
                    val position = param.args.getOrNull(0) as? Int ?: return@hookAfter
                    bindCandidateHolderStyles(holder, position, descriptor)
                }
            }
            candidateBindingHookInstalled = true
            Log.i(
                "Success: Hook candidate structural binding " +
                    "adapter=${descriptor.bindingMethods.first().declaringClass.name} " +
                    "bind=${descriptor.bindingMethods.size} attach=${descriptor.attachItemMethods.size} " +
                    "lookup=${descriptor.holderLookupMethods.size}"
            )
        }
    }

    private fun bindCandidateHolderStyles(
        holder: Any,
        position: Int,
        descriptor: CandidateBindingDescriptor
    ) {
        if (!descriptor.holderClass.isInstance(holder) || position < 0) return
        val itemRoot = runCatching {
            descriptor.holderItemRootMethod.invoke(holder)
        }.getOrNull() ?: return
        bindCandidateItemStyles(itemRoot, position, descriptor)
    }

    private fun resolveCandidateItemPosition(
        itemRoot: Any,
        suppliedPosition: Int?,
        descriptor: CandidateBindingDescriptor
    ): Int? {
        val holderPosition = runCatching {
            descriptor.positionMethod?.invoke(itemRoot) as? Int
        }.getOrNull()?.takeIf { it >= 0 }
        return holderPosition ?: suppliedPosition?.takeIf { it >= 0 }
    }

    private fun bindCandidateItemStyles(
        itemRoot: Any,
        position: Int,
        descriptor: CandidateBindingDescriptor
    ) {
        if (position < 0 || !descriptor.itemRootClass.isInstance(itemRoot)) {
            clearCandidateItemStyles(itemRoot, descriptor)
            return
        }
        if (itemRoot is View && CandidateAppearanceScopePolicy.rejectsViewHint(
                itemRoot.javaClass.name,
                resourceEntryName(itemRoot)
            )
        ) {
            clearCandidateItemStyles(itemRoot, descriptor)
            return
        }
        val firstCandidate = position == 0
        val container = runCatching {
            descriptor.childLookupMethod.invoke(itemRoot, descriptor.containerId)
        }.getOrNull()?.takeIf { isCandidateItemContainer(it, descriptor) }
            ?: run {
                clearCandidateItemStyles(itemRoot, descriptor)
                return
            }
        if (container is View && CandidateAppearanceScopePolicy.rejectsViewHint(
                container.javaClass.name,
                resourceEntryName(container)
            )
        ) {
            clearCandidateItemStyles(itemRoot, descriptor)
            return
        }
        if (container !is View || !acceptsCandidateStyleView(container) ||
            !isCandidateItemOwnedByScrollView(itemRoot, descriptor) ||
            !isCandidateBoundItemContainer(container, descriptor)
        ) {
            clearCandidateItemStyles(itemRoot, descriptor)
            return
        }
        candidateBoundItemPositions[itemRoot] = position
        val containerResources = container.resources
        val backgroundStyle = createCandidateBackgroundStyle(firstCandidate, containerResources)
        // Prefer the host's candidate_item_container_rl. Newer builds may draw the same pill from
        // the item root, so keep a candidate-tree-scoped root fallback without touching symbol bars.
        bindCandidateBackgroundStyleOwner(container, backgroundStyle, descriptor)
        bindCandidateItemRootBackgroundStyleOwner(itemRoot, backgroundStyle, descriptor)
        if (ModernActionSettings.isCandidateAppearanceEnabled()) {
            captureCandidateOriginalCorner(container, descriptor)
            captureCandidateOriginalCorner(itemRoot, descriptor)
            applyCandidateCorner(container, backgroundStyle.corner, descriptor)
            applyCandidateCorner(itemRoot, backgroundStyle.corner, descriptor)
        } else {
            restoreCandidateCorner(container, descriptor)
            restoreCandidateCorner(itemRoot, descriptor)
        }
        candidateStyleResources[container] = containerResources
        candidateStyleResources[itemRoot] = containerResources
        candidateTextOwners(itemRoot, descriptor).forEach { text ->
            val textResources = (text as? View)?.resources ?: containerResources
            candidateTextStyles[text] = createCandidateTextStyle(firstCandidate, textResources)
            candidateStyleResources[text] = textResources
        }
    }

    private fun bindCandidateBackgroundStyleOwner(
        owner: Any?,
        style: CandidateBackgroundStyle,
        descriptor: CandidateBindingDescriptor
    ) {
        owner ?: return
        if (descriptor.selfViewBaseClass.isInstance(owner) &&
            isCandidateBoundItemContainer(owner, descriptor)
        ) {
            candidateBackgroundStyles[owner] = style
        }
    }

    private fun ensureCandidateStyleOwner(
        candidate: Any?,
        expectedId: Int?,
        descriptor: CandidateBindingDescriptor
    ): Boolean {
        if (isBoundCandidateStyleOwner(candidate, expectedId, descriptor)) return true
        val view = candidate as? View ?: return false
        if (!descriptor.selfViewBaseClass.isInstance(candidate)) return false
        if (!isCandidateFallbackSelfDrawOwner(view, expectedId, descriptor)) return false
        val firstCandidate = candidateFallbackFirstState[view]
            ?: inferFirstCandidateFromTree(view, descriptor)
            ?: false
        val resources = view.resources
        when (expectedId) {
            descriptor.containerId -> {
                val style = createCandidateBackgroundStyle(firstCandidate, resources)
                candidateBackgroundStyles[view] = style
                candidateStyleResources[view] = resources
                if (ModernActionSettings.isCandidateAppearanceEnabled()) {
                    captureCandidateOriginalCorner(view, descriptor)
                    applyCandidateCorner(view, style.corner, descriptor)
                }
            }
            descriptor.textId -> {
                if (descriptor.textClass?.isInstance(candidate) != true) return false
                candidateTextStyles[view] = createCandidateTextStyle(firstCandidate, resources)
                candidateStyleResources[view] = resources
            }
            else -> return false
        }
        candidateFallbackFirstState[view] = firstCandidate
        return true
    }

    private fun isCandidateFallbackSelfDrawOwner(
        view: View,
        expectedId: Int?,
        descriptor: CandidateBindingDescriptor
    ): Boolean {
        if (CandidateAppearanceScopePolicy.rejectsViewHint(view.javaClass.name, resourceEntryName(view))) {
            return false
        }
        if (!isInCandidateViewTree(view)) return false
        val entryName = resourceEntryName(view)
        return when (expectedId) {
            descriptor.containerId -> CandidateAppearanceScopePolicy.acceptsCandidateItemContainerByStructure(
                idMatches = view.id == descriptor.containerId || entryName == null,
                resourceEntryName = entryName,
                isTextView = descriptor.textClass?.isInstance(view) == true,
                isSelfDrawCandidateView = descriptor.selfViewBaseClass.isInstance(view),
                verifiedCandidateTree = true
            )
            descriptor.textId -> CandidateAppearanceScopePolicy.acceptsCandidateItemText(
                idMatches = view.id == descriptor.textId,
                resourceEntryName = entryName,
                isTextView = descriptor.textClass?.isInstance(view) == true
            )
            else -> false
        }
    }

    private fun inferFirstCandidateFromTree(
        view: View,
        descriptor: CandidateBindingDescriptor
    ): Boolean? {
        generateSequence(view) { it.parent as? View }
            .take(6)
            .forEach { owner ->
                if (descriptor.itemRootClass.isInstance(owner)) {
                    val position = runCatching {
                        descriptor.positionMethod?.invoke(owner) as? Int
                    }.getOrNull()
                    if (position != null && position >= 0) return position == 0
                }
                ((owner.parent as? ViewGroup)?.takeIf { descriptor.scrollViewClass.isInstance(it) })
                    ?.let { parent ->
                        val index = parent.indexOfChild(owner)
                        if (index >= 0) return index == 0
                    }
                candidateBoundItemPositions[owner]?.let { return it == 0 }
                candidateBackgroundStyles[owner]?.let { return it.firstCandidate }
                candidateTextStyles[owner]?.let { return it.firstCandidate }
            }
        return null
    }

    private fun bindCandidateItemRootBackgroundStyleOwner(
        owner: Any?,
        style: CandidateBackgroundStyle,
        descriptor: CandidateBindingDescriptor
    ) {
        owner ?: return
        if (!descriptor.itemRootClass.isInstance(owner) ||
            !descriptor.selfViewBaseClass.isInstance(owner)
        ) return
        val view = owner as? View
        if (view != null && (!acceptsCandidateStyleView(view) ||
                CandidateAppearanceScopePolicy.rejectsViewHint(
                    view.javaClass.name,
                    resourceEntryName(view)
                ))
        ) return
        if (!isCandidateItemOwnedByScrollView(owner, descriptor)) return
        candidateBackgroundStyles[owner] = style
    }

    private fun isCandidateItemContainer(candidate: Any?, descriptor: CandidateBindingDescriptor): Boolean {
        if (candidate == null) return false
        val isTextView = descriptor.textClass?.isInstance(candidate) == true
        val view = candidate as? View ?: return true
        if (CandidateAppearanceScopePolicy.rejectsViewHint(view.javaClass.name, resourceEntryName(view))) return false
        val entryName = resourceEntryName(view)
        return CandidateAppearanceScopePolicy.acceptsCandidateItemContainerByStructure(
            idMatches = view.id == descriptor.containerId,
            resourceEntryName = entryName,
            isTextView = isTextView,
            isSelfDrawCandidateView = descriptor.selfViewBaseClass.isInstance(candidate),
            verifiedCandidateTree = entryName == null && isInCandidateViewTree(view)
        )
    }

    private fun isCandidateItemText(candidate: Any?, descriptor: CandidateBindingDescriptor): Boolean {
        if (candidate == null) return false
        val isTextView = descriptor.textClass?.isInstance(candidate) != false
        val textId = descriptor.textId ?: return true
        val view = candidate as? View ?: return true
        if (CandidateAppearanceScopePolicy.rejectsViewHint(view.javaClass.name, resourceEntryName(view))) return false
        return CandidateAppearanceScopePolicy.acceptsCandidateItemText(
            idMatches = view.id == textId,
            resourceEntryName = resourceEntryName(view),
            isTextView = isTextView
        )
    }

    private fun candidateTextOwners(
        itemRoot: Any,
        descriptor: CandidateBindingDescriptor
    ): List<Any> {
        val exact = descriptor.textId?.let { textId ->
            runCatching { descriptor.childLookupMethod.invoke(itemRoot, textId) }.getOrNull()
        }.takeIf {
            isCandidateItemText(it, descriptor) &&
                isCandidateBoundItemText(it, descriptor)
        }
        if (exact != null) return listOf(exact)
        return candidateTextOwnersFromItem(itemRoot, descriptor)
    }

    private fun resourceEntryName(view: View): String? = runCatching {
        if (view.id != View.NO_ID) view.resources.getResourceEntryName(view.id) else null
    }.getOrNull()

    private fun candidateTextOwnersFromItem(
        itemRoot: Any,
        descriptor: CandidateBindingDescriptor
    ): List<Any> = candidateTextOwnerFieldValues(itemRoot, descriptor)
        .singleOrNull()
        ?.let(::listOf)
        .orEmpty()

    private fun candidateTextOwnerFieldValues(
        itemRoot: Any,
        descriptor: CandidateBindingDescriptor
    ): List<Any> {
        val textClass = descriptor.textClass ?: return emptyList()
        return generateSequence(itemRoot.javaClass) { it.superclass }
            .take(4)
            .flatMap { owner ->
                owner.declaredFields.asSequence()
                    .filter { field -> textClass.isAssignableFrom(field.type) }
                    .mapNotNull { field ->
                        runCatching {
                            field.isAccessible = true
                            field.get(itemRoot)
                        }.getOrNull()
                    }
            }
            .filter { candidate ->
                isCandidateItemText(candidate, descriptor) &&
                    isCandidateBoundItemText(candidate, descriptor)
            }
            .distinct()
            .toList()
    }

    private fun clearCandidateItemStyles(
        itemRoot: Any?,
        descriptor: CandidateBindingDescriptor
    ) {
        if (itemRoot == null) return
        restoreCandidateItemInset(itemRoot, descriptor)
        candidateBoundItemPositions.remove(itemRoot)
        candidateItemRootBaseLeftPaddingPx.remove(itemRoot)
        candidateItemRootAppliedLeftPaddingPx.remove(itemRoot)
        candidateFallbackFirstState.remove(itemRoot)
        runCatching { descriptor.childLookupMethod.invoke(itemRoot, descriptor.containerId) }
            .getOrNull()
            ?.let {
                restoreCandidateCorner(it, descriptor)
                candidateBackgroundStyles.remove(it)
                candidateStyleResources.remove(it)
                candidateFallbackFirstState.remove(it)
                candidateOriginalCorners.remove(it)
                candidateAppliedCorners.remove(it)
            }
        restoreCandidateCorner(itemRoot, descriptor)
        candidateBackgroundStyles.remove(itemRoot)
        candidateStyleResources.remove(itemRoot)
        candidateFallbackFirstState.remove(itemRoot)
        candidateOriginalCorners.remove(itemRoot)
        candidateAppliedCorners.remove(itemRoot)
        descriptor.textId?.let { textId ->
            runCatching { descriptor.childLookupMethod.invoke(itemRoot, textId) }
                .getOrNull()
                ?.let {
                    candidateTextStyles.remove(it)
                    candidateStyleResources.remove(it)
                }
        }
        candidateTextOwnerFieldValues(itemRoot, descriptor).forEach { text ->
            candidateTextStyles.remove(text)
            candidateStyleResources.remove(text)
        }
    }

    private fun isCandidateBoundItemContainer(
        candidate: Any?,
        descriptor: CandidateBindingDescriptor
    ): Boolean {
        if (!isCandidateItemContainer(candidate, descriptor)) return false
        return (candidate as? View)?.let(::acceptsCandidateStyleView)
            ?: descriptor.selfViewBaseClass.isInstance(candidate)
    }

    private fun isCandidateItemOwnedByScrollView(
        itemRoot: Any,
        descriptor: CandidateBindingDescriptor
    ): Boolean {
        val rootOwners = generateSequence(itemRoot.javaClass) { it.superclass }
            .take(4)
            .flatMap { owner ->
                owner.declaredFields.asSequence()
                    .filter { field ->
                        descriptor.scrollViewClass.isAssignableFrom(field.type) ||
                            field.type.enclosingClass == descriptor.scrollViewClass
                    }
                    .mapNotNull { field ->
                        runCatching {
                            field.isAccessible = true
                            field.get(itemRoot)
                        }.getOrNull()
                    }
            }
            .toList()
        return rootOwners.any { owner ->
            descriptor.scrollViewClass.isInstance(owner) ||
                generateSequence(owner.javaClass) { it.superclass }
                    .take(3)
                    .flatMap { holder ->
                        holder.declaredFields.asSequence()
                            .filter { field ->
                                descriptor.scrollViewClass.isAssignableFrom(field.type)
                            }
                            .mapNotNull { field ->
                                runCatching {
                                    field.isAccessible = true
                                    field.get(owner)
                                }.getOrNull()
                            }
                    }
                    .any { descriptor.scrollViewClass.isInstance(it) }
        }
    }

    private fun isCandidateBoundItemText(
        candidate: Any?,
        descriptor: CandidateBindingDescriptor
    ): Boolean {
        if (!isCandidateItemText(candidate, descriptor)) return false
        return (candidate as? View)?.let(::acceptsCandidateStyleView)
            ?: descriptor.textClass?.isInstance(candidate) == true
    }

    private fun isBoundCandidateStyleOwner(
        candidate: Any?,
        expectedId: Int?,
        descriptor: CandidateBindingDescriptor
    ): Boolean {
        if (candidate == null) return false
        val registered = when (expectedId) {
            descriptor.containerId ->
                descriptor.selfViewBaseClass.isInstance(candidate) &&
                    candidateBackgroundStyles.containsKey(candidate)
            descriptor.textId ->
                descriptor.textClass?.isInstance(candidate) == true &&
                    candidateTextStyles.containsKey(candidate)
            else -> false
        }
        return registered
    }

    private fun isInCandidateViewTree(view: View): Boolean {
        val views = generateSequence(view) { it.parent as? View }.toList()
        return CandidateAppearanceScopePolicy.acceptsBoundCandidateItemTree(
            classNamesFromSelfToRoot = views.asSequence().map { it.javaClass.name },
            resourceEntryNamesFromSelfToRoot = views.asSequence().map(::resourceEntryName),
            candidateViewClass = CANDIDATE_VIEW_CLASS,
            candidateScrollViewClass = CANDIDATE_SCROLL_VIEW_CLASS,
            candidateSelfViewPackage = CANDIDATE_SELF_VIEW_PACKAGE
        )
    }

    private fun acceptsCandidateStyleView(view: View): Boolean {
        val entryName = resourceEntryName(view)
        if (CandidateAppearanceScopePolicy.rejectsViewHint(view.javaClass.name, entryName)) {
            return false
        }
        return CandidateAppearanceScopePolicy.hasCandidateItemSemanticResource(entryName) ||
            isInCandidateViewTree(view)
    }

    private fun applyCandidateCorner(
        container: Any,
        corner: Int,
        descriptor: CandidateBindingDescriptor
    ) {
        descriptor.cornerSetter?.let { setter ->
            val previousWriteDepth = candidateCornerWriteDepth.get() ?: 0
            candidateCornerWriteDepth.set(previousWriteDepth + 1)
            try {
                if (runCatching { setter.invoke(container, corner) }.isSuccess) {
                    candidateAppliedCorners[container] = corner
                }
            } finally {
                candidateCornerWriteDepth.set(previousWriteDepth)
            }
            return
        }
        descriptor.legacyCornerField?.let { field ->
            if (runCatching { field.setInt(container, corner) }.isSuccess) {
                candidateAppliedCorners[container] = corner
            }
        }
    }

    private fun captureCandidateOriginalCorner(
        container: Any,
        descriptor: CandidateBindingDescriptor
    ) {
        if (candidateOriginalCorners.containsKey(container) ||
            candidateAppliedCorners.containsKey(container)
        ) return
        val current = descriptor.cornerSetter?.let {
            runCatching {
                val getter = resolveKotlinPropertyGetter(descriptor.selfViewBaseClass, "cornerSize")
                    ?: return@runCatching null
                (getter.invoke(container) as? Number)?.toInt()
            }.getOrNull()
        } ?: descriptor.legacyCornerField?.let { field ->
            runCatching { field.getInt(container) }.getOrNull()
        }
        current?.let { candidateOriginalCorners.putIfAbsent(container, it) }
    }

    private fun restoreCandidateCorner(container: Any, descriptor: CandidateBindingDescriptor) {
        val originalCorner = candidateOriginalCorners[container] ?: return
        // Restoring a host-owned value must bypass the setter hook. Otherwise the hook sees the
        // restore as a fresh host write and immediately replaces it with the configured radius.
        val previousWriteDepth = candidateCornerWriteDepth.get() ?: 0
        candidateCornerWriteDepth.set(previousWriteDepth + 1)
        try {
            descriptor.cornerSetter?.let { setter ->
                runCatching { setter.invoke(container, originalCorner) }
                candidateAppliedCorners.remove(container)
                return
            }
            descriptor.legacyCornerField?.let { field ->
                runCatching { field.setInt(container, originalCorner) }
                candidateAppliedCorners.remove(container)
            }
        } finally {
            candidateCornerWriteDepth.set(previousWriteDepth)
        }
    }

    private fun restoreCandidateItemInset(
        itemRoot: Any,
        descriptor: CandidateBindingDescriptor
    ) {
        val baseLeftPaddingPx = candidateItemRootBaseLeftPaddingPx[itemRoot] ?: return
        if (candidateItemRootAppliedLeftPaddingPx[itemRoot] == baseLeftPaddingPx) return
        val setInsetMethod = descriptor.setInsetMethod ?: return
        val previousWriteDepth = candidateMarginInsetWriteDepth.get() ?: 0
        candidateMarginInsetWriteDepth.set(previousWriteDepth + 1)
        try {
            setInsetMethod.invoke(itemRoot, baseLeftPaddingPx, null, null, null)
        } finally {
            candidateMarginInsetWriteDepth.set(previousWriteDepth)
        }
    }

    private fun refreshBoundCandidateItems() {
        val descriptor = resolvedCandidateBindingDescriptor ?: return
        val boundItems = synchronized(candidateBoundItemPositions) {
            candidateBoundItemPositions.keys.toList()
        }
        boundItems.forEach { itemRoot ->
            val refresh = Runnable {
                // Recycler-style candidate rows can change position without changing the item object.
                // Resolve it again before applying first-candidate-only color, inset and radius.
                val currentPosition = resolveCandidateItemPosition(itemRoot, null, descriptor)
                    ?: candidateBoundItemPositions[itemRoot]
                    ?: return@Runnable
                val previousPosition = candidateBoundItemPositions[itemRoot]
                if (previousPosition != null && previousPosition != currentPosition) {
                    restoreCandidateItemVisualState(itemRoot, descriptor)
                }
                bindCandidateItemStyles(itemRoot, currentPosition, descriptor)
                applyCandidateBackgroundLeftMargin(itemRoot, currentPosition, descriptor)
                val container = runCatching {
                    descriptor.childLookupMethod.invoke(itemRoot, descriptor.containerId) as? View
                }.getOrNull()
                val textViews = buildList {
                    descriptor.textId?.let { textId ->
                        runCatching { descriptor.childLookupMethod.invoke(itemRoot, textId) as? View }
                            .getOrNull()?.let(::add)
                    }
                    candidateTextOwners(itemRoot, descriptor).forEach { candidate ->
                        (candidate as? View)?.let { view -> if (view !in this) add(view) }
                    }
                }
                (itemRoot as? View)?.let { view ->
                    view.requestLayout()
                    view.invalidate()
                }
                container?.let { view ->
                    view.requestLayout()
                    view.invalidate()
                }
                textViews.forEach { view ->
                    view.requestLayout()
                    view.invalidate()
                }
                runCatching { descriptor.hostViewGetter?.invoke(itemRoot) as? View }
                    .getOrNull()?.let { hostView ->
                        hostView.requestLayout()
                        hostView.invalidate()
                    }
            }
            val hostView = runCatching { descriptor.hostViewGetter?.invoke(itemRoot) as? View }
                .getOrNull()
            if (hostView != null) hostView.post(refresh) else refresh.run()
        }
    }

    private fun restoreCandidateItemVisualState(
        itemRoot: Any,
        descriptor: CandidateBindingDescriptor
    ) {
        restoreCandidateItemInset(itemRoot, descriptor)
        val container = runCatching {
            descriptor.childLookupMethod.invoke(itemRoot, descriptor.containerId)
        }.getOrNull()
        container?.let {
            restoreCandidateCorner(it, descriptor)
            candidateBackgroundStyles.remove(it)
            candidateStyleResources.remove(it)
            candidateFallbackFirstState.remove(it)
            candidateOriginalCorners.remove(it)
            candidateAppliedCorners.remove(it)
        }
        restoreCandidateCorner(itemRoot, descriptor)
        candidateBackgroundStyles.remove(itemRoot)
        candidateStyleResources.remove(itemRoot)
        candidateFallbackFirstState.remove(itemRoot)
        candidateOriginalCorners.remove(itemRoot)
        candidateAppliedCorners.remove(itemRoot)
        descriptor.textId?.let { textId ->
            runCatching { descriptor.childLookupMethod.invoke(itemRoot, textId) }
                .getOrNull()?.let { text ->
                    candidateTextStyles.remove(text)
                    candidateStyleResources.remove(text)
                }
        }
        candidateTextOwnerFieldValues(itemRoot, descriptor).forEach { text ->
            candidateTextStyles.remove(text)
            candidateStyleResources.remove(text)
        }
    }

    private fun refreshCandidatePinyinMargins() {
        val views = synchronized(candidatePinyinMarginListeners) {
            candidatePinyinMarginListeners.keys.toList()
        }
        views.forEach { view ->
            val refresh = Runnable { applyCandidatePinyinLeftMargin(view) }
            if (view.isAttachedToWindow) view.post(refresh) else refresh.run()
        }
    }

    private fun clearCandidateAppearanceForHotReload() {
        val descriptor = resolvedCandidateBindingDescriptor
        if (descriptor != null) {
            val boundItems = synchronized(candidateBoundItemPositions) {
                candidateBoundItemPositions.keys.toList()
            }
            boundItems.forEach { itemRoot ->
                clearCandidateItemStyles(itemRoot, descriptor)
            }
        } else {
            candidateBoundItemPositions.clear()
            candidateItemRootBaseLeftPaddingPx.clear()
            candidateItemRootAppliedLeftPaddingPx.clear()
        candidateBackgroundStyles.clear()
        candidateTextStyles.clear()
        candidateStyleResources.clear()
        candidateFallbackFirstState.clear()
        candidateOriginalCorners.clear()
            candidateAppliedCorners.clear()
        }
        val pinyinViews = linkedSetOf<View>().apply {
            addAll(synchronized(candidatePinyinMarginListeners) {
                candidatePinyinMarginListeners.keys.toList()
            })
            addAll(synchronized(candidatePinyinAttachListeners) {
                candidatePinyinAttachListeners.keys.toList()
            })
            addAll(synchronized(candidatePinyinBaseStartPaddingPx) {
                candidatePinyinBaseStartPaddingPx.keys.toList()
            })
        }
        pinyinViews.forEach { view ->
            val start = candidatePinyinBaseStartPaddingPx[view]
            val top = candidatePinyinBaseTopPaddingPx[view]
            val end = candidatePinyinBaseEndPaddingPx[view]
            val bottom = candidatePinyinBaseBottomPaddingPx[view]
            if (start != null && top != null && end != null && bottom != null) {
                view.setPaddingRelative(start, top, end, bottom)
            }
            candidatePinyinMarginListeners.remove(view)?.also(view::removeOnLayoutChangeListener)
            candidatePinyinAttachListeners.remove(view)?.also(view::removeOnAttachStateChangeListener)
        }
        candidatePinyinBaseStartPaddingPx.clear()
        candidatePinyinBaseTopPaddingPx.clear()
        candidatePinyinBaseEndPaddingPx.clear()
        candidatePinyinBaseBottomPaddingPx.clear()
        candidatePinyinAppliedPaddingPx.clear()
        candidateMarginInsetWriteDepth.remove()
        candidateCornerWriteDepth.remove()
    }

    private fun resolveCandidateSelfTextViewClass(selfViewBaseClass: Class<*>): Class<*>? {
        val classLoader = selfViewBaseClass.classLoader ?: return null
        fun matches(candidate: Class<*>): Boolean {
            if (Modifier.isAbstract(candidate.modifiers)) return false
            if (!candidate.name.startsWith(CANDIDATE_SELF_VIEW_PACKAGE)) return false
            if (!selfViewBaseClass.isAssignableFrom(candidate) || candidate == selfViewBaseClass) return false
            val hasTextPaint = candidate.declaredFields.any { field ->
                android.text.TextPaint::class.java.isAssignableFrom(field.type)
            }
            val hasText = candidate.declaredFields.any { field ->
                CharSequence::class.java.isAssignableFrom(field.type)
            }
            val hasDraw = candidate.declaredMethods.any { method ->
                method.returnType == Void.TYPE &&
                    method.parameterTypes.contentEquals(
                        arrayOf(Context::class.java, Canvas::class.java, Rect::class.java)
                    )
            }
            return hasTextPaint && hasText && hasDraw && resolveCandidateTextColorGetter(candidate) != null
        }

        listOf("s", "r", "t").forEach { simpleName ->
            loadClassOrNull("$CANDIDATE_SELF_VIEW_PACKAGE$simpleName", classLoader)
                ?.takeIf(::matches)
                ?.let { return it }
        }
        return hostDexClassNames(CANDIDATE_SELF_VIEW_PACKAGE)
            .asSequence()
            .mapNotNull { loadClassOrNull(it, classLoader) }
            .firstOrNull(::matches)
    }

    private fun resolveCandidateTextColorGetter(owner: Class<*>): Method? {
        val candidates = owner.declaredMethods.filter { method ->
            !Modifier.isStatic(method.modifiers) &&
                method.parameterTypes.isEmpty() &&
                method.returnType == Int::class.javaPrimitiveType
        }
        return resolveKotlinPropertyGetter(owner, "textColor")
            ?: candidates.singleOrNull { method ->
                method.name == "getTextColor" || method.name == "resolveTextColor"
            }?.also { it.isAccessible = true }
            ?: candidates.singleOrNull { it.name == "D0" }
                ?.also { it.isAccessible = true }
            ?: candidates.singleOrNull()?.also { it.isAccessible = true }
    }

    private fun hostDexClassNames(packagePrefix: String): Set<String> {
        val identity = hostLookupIdentity()
        val cacheKey = "$identity|$packagePrefix"
        hostDexClassNamesCache[cacheKey]?.let { return it }
        hostDexClassNamesCache.entries.firstOrNull { (cachedPrefix, _) ->
            cachedPrefix.startsWith("$identity|") &&
                packagePrefix.startsWith(cachedPrefix.substringAfter('|'))
        }?.value?.let { broaderNames ->
            return broaderNames.filterTo(linkedSetOf()) { it.startsWith(packagePrefix) }
                .also { hostDexClassNamesCache[cacheKey] = it }
        }
        val classNames = linkedSetOf<String>()
        hostDexSourcePaths().forEach { path ->
            runCatching {
                val dex = DexFile(path)
                try {
                    val entries = dex.entries()
                    while (entries.hasMoreElements()) {
                        val name = entries.nextElement()
                        if (name.startsWith(packagePrefix)) classNames += name
                    }
                } finally {
                    runCatching { dex.close() }
                }
            }
        }
        return classNames.toSet().also { hostDexClassNamesCache[cacheKey] = it }
    }

    private fun hostLookupIdentity(): String {
        val appInfo = runCatching {
            val activityThread = Class.forName("android.app.ActivityThread")
            val application = activityThread.getMethod("currentApplication").invoke(null) as? android.app.Application
            application?.applicationInfo
        }.getOrNull()
        val paths = buildList {
            appInfo?.sourceDir?.let(::add)
            appInfo?.splitSourceDirs?.let(::addAll)
        }.filter { it.isNotBlank() }
            .distinct()
        if (paths.isEmpty()) return "unavailable:${System.identityHashCode(HookEnvironment.resolveClassLoader(null))}"
        return paths.joinToString(File.pathSeparator) { path ->
            val file = File(path)
            "$path:${runCatching { file.length() }.getOrDefault(-1L)}:${runCatching { file.lastModified() }.getOrDefault(-1L)}"
        }
    }

    private fun hostDexSourcePaths(): List<String> {
        val appInfo = runCatching {
            val activityThread = Class.forName("android.app.ActivityThread")
            val application = activityThread.getMethod("currentApplication").invoke(null) as? android.app.Application
            application?.applicationInfo
        }.getOrNull()
        return buildList {
            appInfo?.sourceDir?.let(::add)
            appInfo?.splitSourceDirs?.let(::addAll)
        }.filter { it.isNotBlank() }
            .distinct()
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

    private fun resolveKotlinPropertyGetter(owner: Class<*>, propertyName: String): Method? {
        owner.declaredMethods.firstOrNull { method ->
            method.name == propertyName &&
                method.parameterTypes.isEmpty() &&
                method.returnType == Int::class.javaPrimitiveType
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
                    method.name == methodName &&
                        method.parameterTypes.isEmpty() &&
                        method.returnType == Int::class.javaPrimitiveType
                }
            }.firstOrNull()?.also { it.isAccessible = true }
    }

    private fun applyCandidateBackgroundLeftMargin(
        itemRoot: Any,
        position: Int,
        descriptor: CandidateBindingDescriptor
    ) {
        if (position < 0 || !descriptor.itemRootClass.isInstance(itemRoot)) return
        val setInsetMethod = descriptor.setInsetMethod ?: return
        val contextMethod = descriptor.contextMethod ?: return
        val baseLeftPaddingPx = candidateItemRootBaseLeftPaddingPx[itemRoot] ?: return
        val context = runCatching { contextMethod.invoke(itemRoot) as? Context }.getOrNull()
            ?: return
        val configuredInset = if (ModernActionSettings.isCandidateAppearanceEnabled()) {
            resolveCandidateBackgroundLeftMarginPx(context, firstCandidate = position == 0)
        } else 0
        val targetLeftPaddingPx = baseLeftPaddingPx + configuredInset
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
        val baseStartPadding = candidatePinyinBaseStartPaddingPx.getOrPut(view) { view.paddingStart }
        val baseTopPadding = candidatePinyinBaseTopPaddingPx.getOrPut(view) { view.paddingTop }
        val baseEndPadding = candidatePinyinBaseEndPaddingPx.getOrPut(view) { view.paddingEnd }
        val baseBottomPadding = candidatePinyinBaseBottomPaddingPx.getOrPut(view) { view.paddingBottom }
        val target = if (!ModernActionSettings.isCandidateAppearanceEnabled()) {
            CandidatePinyinPadding(
                start = baseStartPadding,
                top = baseTopPadding,
                end = baseEndPadding,
                bottom = baseBottomPadding
            )
        } else {
            CandidatePinyinPadding(
                start = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    WeTypeSettings.getCandidatePinyinLeftMarginDpXposed().toFloat(),
                    view.resources.displayMetrics
                ).roundToInt(),
                top = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    WeTypeSettings.getCandidatePinyinTopPaddingDpXposed().toFloat(),
                    view.resources.displayMetrics
                ).roundToInt() + baseTopPadding,
                end = baseEndPadding,
                bottom = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    WeTypeSettings.getCandidatePinyinBottomPaddingDpXposed().toFloat(),
                    view.resources.displayMetrics
                ).roundToInt() + baseBottomPadding
            )
        }
        if (candidatePinyinAppliedPaddingPx[view] == target &&
            view.paddingStart == target.start &&
            view.paddingTop == target.top &&
            view.paddingEnd == target.end &&
            view.paddingBottom == target.bottom
        ) return
        if (view.paddingStart == target.start &&
            view.paddingTop == target.top &&
            view.paddingEnd == target.end &&
            view.paddingBottom == target.bottom
        ) {
            candidatePinyinAppliedPaddingPx[view] = target
            return
        }
        view.setPaddingRelative(
            target.start,
            target.top,
            target.end,
            target.bottom
        )
        candidatePinyinAppliedPaddingPx[view] = target
    }

    private fun resolveCandidateBackgroundLeftMarginPx(
        context: Context,
        firstCandidate: Boolean
    ): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            WeTypeSettings.getCandidateBackgroundLeftMarginDpXposed(firstCandidate, context.resources).toFloat(),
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
        staticColorReplacements[colorResId]?.let {
            return if (shouldReplaceKeyboardBackgroundDrawable()) it else color
        }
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
        val replacementColor = staticColorReplacements[colorResId]?.takeIf {
            shouldReplaceKeyboardBackgroundDrawable()
        }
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
        if (!shouldReplaceKeyboardBackgroundDrawable()) return null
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

    private fun shouldReplaceKeyboardBackgroundDrawable(): Boolean {
        if (!ModernActionSettings.isBackgroundAppearanceEnabled()) return false
        return ModernActionSettings.isWindowBlurEnabled() ||
            WeTypeSettings.isBackgroundWallpaperEnabledXposed()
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
                    if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookAfter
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
                if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookAfter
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
                if (!WeTypeSettings.isAppearanceEnabledXposed()) return@hookAfter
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
        val color = when (params.mode) {
            WeTypeAppearanceColorMode.Direct -> params.userColor
            WeTypeAppearanceColorMode.HueShift -> tintToAccent(
                sourceColor = sourceColor,
                params = params
            )
        }
        return if (group.isKeyColorGroup) {
            ImeActionKeyColorRuntime.applyConfiguredFillAlpha(color)
        } else {
            color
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
            isWeTypeResourcePackage(resources.getResourcePackageName(resId))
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
