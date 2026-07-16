package com.xposed.wetypehook.wetype.hook

import android.content.Context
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
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.util.Xml
import android.view.InflateException
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.xposed.wetypehook.xposed.Log
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import com.xposed.wetypehook.xposed.findMethod
import com.xposed.wetypehook.xposed.findMethodInHierarchy
import com.xposed.wetypehook.xposed.getObjectAs
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.hookReplace
import com.xposed.wetypehook.xposed.hookReturnConstant
import com.xposed.wetypehook.xposed.invokeMethodAs
import com.xposed.wetypehook.xposed.loadClassOrNull
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorGroup
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorMode
import com.xposed.wetypehook.wetype.settings.WeTypeAppearanceColorGroups
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_FUNCTION_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.DARK_SEND_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_FUNCTION_KEY_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_SEND_KEY_COLOR_GROUP_ID
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.WeakHashMap
import java.util.regex.Pattern
import kotlin.math.roundToInt
import de.robv.android.xposed.XposedBridge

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
    private const val WETYPE_SYMBOL_SELECTOR_FLOAT_VIEW_CLASS = "com.tencent.wetype.plugin.hld.floatview.q"
    private const val WETYPE_RESOURCE_DIAG_TAG = "WeTyperDiag"
    // KeyData.bgCorner renders ~10dp smaller than its numeric value; offset the stored dp radius.
    private const val KEY_CORNER_BGCORNER_OFFSET = 10
    private const val KEY_NEAR_TRANSPARENT_ALPHA = 1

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
    private val SETTING_OPAQUE_BACKGROUND_VIEW_CLASSES = listOf(
        "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"
    )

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
    @Volatile
    private var toolbarLogoViewId: Int? = null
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
    private var transparentKeyDrawHookInstalled = false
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
    private val numberSwitchJsonPattern = Pattern.compile(
        "(\\\"id\\\":\\[\\\"num\\\",\\\"num\\\",\\\"num\\\"\\].*?)" +
            "\\\"drawerType\\\":\\[\\\"imageType\\\",\\\"imageType\\\",\\\"imageType\\\"\\]",
        Pattern.DOTALL
    )
    private const val NUMBER_SWITCH_JSON_REPLACEMENT =
        "\$1\"mainText\":[\"123\",\"123\",\"123\"]," +
            "\"drawerType\":[\"normalType\",\"normalType\",\"normalType\"]"
    private val numberSwitchKeyboardAssets = listOf(
        "HandWrite",
        "S1ChineseT9",
        "S2ChineseQwerty",
        "S3EnglishQwerty",
        "S5Symbol",
        "S7StrokeT9",
        "S8DoublePinT9",
        "S9DoublePinQwerty",
        "S17WuBiQwerty"
    )
    @Volatile
    private var numberSwitchJsonHookInstalled = false
    @Volatile
    private var numberSwitchJsonPatchLogged = false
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
            Log.i("Success: Hook strict reference font replacement createFromAsset only")
        }.onFailure {
            Log.i("Failed: Hook WeType font replacement")
            Log.i(it)
        }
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
        if (!assetPath.startsWith("keyboard/output/") || !assetPath.endsWith(".json")) {
            return false
        }
        return numberSwitchKeyboardAssets.any(assetPath::contains)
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
            val matcher = numberSwitchJsonPattern.matcher(text)
            val matched = matcher.find()
            if (!matched) return@runCatching ByteArrayInputStream(original)
            val patched = matcher.replaceAll(NUMBER_SWITCH_JSON_REPLACEMENT)
            if (!numberSwitchJsonPatchLogged) {
                numberSwitchJsonPatchLogged = true
                Log.i("Success: Apply reference num/123 JSON patch asset=$assetPath")
            }
            ByteArrayInputStream(patched.toByteArray(StandardCharsets.UTF_8))
        }.getOrElse {
            Log.i("Failed: Apply reference num/123 JSON patch asset=$assetPath")
            Log.i(it)
            ByteArrayInputStream(original)
        }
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
                XposedBridge.hookMethod(runMethod, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        asyncKeyboardPreloadDepth.set((asyncKeyboardPreloadDepth.get() ?: 0) + 1)
                    }

                    override fun afterHookedMethod(param: MethodHookParam) {
                        val depth = (asyncKeyboardPreloadDepth.get() ?: 0) - 1
                        if (depth > 0) {
                            asyncKeyboardPreloadDepth.set(depth)
                        } else {
                            asyncKeyboardPreloadDepth.remove()
                        }
                    }
                })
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
            inflateMethod.hookBefore { param ->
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
        val buttonClass = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.j")
            ?: return
        val setterMethods = buttonClass.declaredMethods.filter { method ->
            method.returnType == Void.TYPE &&
                method.parameterTypes.contentEquals(arrayOf(String::class.java)) &&
                method.name in setOf("U0", "G0", "c1")
        }
        check(setterMethods.isNotEmpty()) { "num key String setters not found" }

        fun enforceTextDrawer(button: Any) {
            val id = runCatching {
                XposedHelpers.getObjectField(button, "e") as? String
            }.getOrNull()
            val mainText = runCatching {
                XposedHelpers.getObjectField(button, "p") as? String
            }.getOrNull()
            if (id != "num" && mainText != "123") return
            runCatching { XposedHelpers.setObjectField(button, "m", "normalType") }
            runCatching { XposedHelpers.setObjectField(button, "p", "123") }
            runCatching { XposedHelpers.setBooleanField(button, "n", true) }
            if (!numberSwitchTypefaceAppliedLogged) {
                numberSwitchTypefaceAppliedLogged = true
                Log.i("Success: Force 123 number-switch key to normal text drawer")
            }
        }

        setterMethods.forEach { method ->
            method.isAccessible = true
            method.hookAfter { param -> enforceTextDrawer(param.thisObject) }
        }
        Log.i("Success: Hook 123 number-switch key setup count=${setterMethods.size}")
    }

    private fun hookSelfDrawKeyboardTextTypeface(getReplacementTypeface: () -> Typeface?) {
        // v79: Replace Canvas drawText interception with constructor-time typeface replacement.
        // Hook drawmethod constructors to replace text Paint typefaces once at creation time,
        // instead of intercepting every Canvas drawText call per frame.
        var hookedConstructors = 0
        var reapplyMethods = 0
        arrayOf("h", "g", "f", "i", "b", "e").forEach { simpleName ->
            val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.$simpleName")
                ?: return@forEach
            runCatching {
                XposedBridge.hookAllConstructors(clazz, object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val replacement = getReplacementTypeface() ?: return
                        applyTypefaceToDrawerPaints(param.thisObject, replacement)
                    }
                })
                hookedConstructors++
            }
        }
        if (hookedConstructors > 0) {
            Log.i("Success: Hook self-draw keyboard text typeface constructors=$hookedConstructors")
        }
    }

    private fun applyTypefaceToDrawerPaints(drawer: Any, replacement: Typeface) {
        var currentClass: Class<*>? = drawer.javaClass
        while (currentClass != null &&
            currentClass.name.startsWith(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod."
            )
        ) {
            currentClass.declaredFields.forEach { field ->
                if (!Paint::class.java.isAssignableFrom(field.type)) return@forEach
                val paint = runCatching {
                    field.isAccessible = true
                    field.get(drawer) as? Paint
                }.getOrNull() ?: return@forEach
                if (paint.typeface != null) {
                    paint.typeface = replacement
                }
            }
            currentClass = currentClass.superclass
        }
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

            fun replace(param: XC_MethodHook.MethodHookParam) {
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
                if (!shouldReplaceColor(resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                param.result = replaceColor(colorResId, param.result as Int, resolvedStatic, resolvedDynamic)
            }
            Resources::class.java.getMethod("getColorStateList", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    val colorResId = param.args[0] as? Int ?: return@hookAfter
                    val resources = param.thisObject as? Resources ?: return@hookAfter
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
                    if (!shouldReplaceColor(typedArray.resources, colorResId, resolvedStatic, resolvedDynamic)) return@hookAfter
                    param.result = replaceColor(
                        colorResId,
                        param.result as Int,
                        resolvedStatic,
                        resolvedDynamic
                    )
                    return@hookAfter
                }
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
                        param.result = replaceColorStateList(
                            colorResId,
                            colorStateList,
                            resolvedStatic,
                            resolvedDynamic
                        )
                        return@hookAfter
                    }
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
            replaceTypedValue(outValue, resolvedStatic, resolvedDynamic)
        }
        TypedArray::class.java.getMethod("peekValue", Int::class.javaPrimitiveType)
            .hookAfter { param ->
                val typedArray = param.thisObject as? TypedArray ?: return@hookAfter
                val outValue = param.result as? TypedValue ?: return@hookAfter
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
                    "ime_color_btn_send_bg" to KeyAttrRole.SendFill,
                    "ime_color_btn_white_shadow" to KeyAttrRole.Shadow,
                    "ime_color_btn_grey_shadow" to KeyAttrRole.Shadow,
                    "ime_color_btn_green_shadow" to KeyAttrRole.Shadow,
                    "ime_color_btn_brand_shadow" to KeyAttrRole.Shadow,
                    "ime_color_btn_theme_shadow" to KeyAttrRole.Shadow,
                    "ime_color_btn_enter_shadow" to KeyAttrRole.Shadow,
                    "ime_color_btn_send_shadow" to KeyAttrRole.Shadow,
                    // Dark-mode key shadow: the layout color arrays use this shared black-50%
                    // attribute as their dark slot for both white and grey keys. It is referenced
                    // exclusively by key shadowColor entries (verified: no code/other-resource use),
                    // so neutralizing the attribute resolution is safe and key-scoped.
                    "UN_BW_0_Alpha_0_5" to KeyAttrRole.Shadow,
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
                    "ime_key_send_color" to KeyAttrRole.SendFill,
                    "ime_key_white_shadow_color" to KeyAttrRole.Shadow,
                    "ime_key_grey_shadow_color" to KeyAttrRole.Shadow,
                    "ime_key_green_shadow_color" to KeyAttrRole.Shadow,
                    "ime_key_brand_shadow_color" to KeyAttrRole.Shadow,
                    "ime_key_theme_shadow_color" to KeyAttrRole.Shadow,
                    "ime_key_enter_shadow_color" to KeyAttrRole.Shadow,
                    "ime_key_send_shadow_color" to KeyAttrRole.Shadow,
                    "ime_key_white_border_color" to KeyAttrRole.Border,
                    "ime_key_grey_border_color" to KeyAttrRole.Border,
                    "ime_key_green_border_color" to KeyAttrRole.Border,
                    "ime_key_brand_border_color" to KeyAttrRole.Border,
                    "ime_key_theme_border_color" to KeyAttrRole.Border,
                    "ime_key_enter_border_color" to KeyAttrRole.Border,
                    "ime_key_send_border_color" to KeyAttrRole.Border
                ),
                WETYPE_ATTR_R_CLASS,
                WETYPE_COLOR_R_CLASS,
                WETYPE_ID_R_CLASS
            )
            check(keyAttrRoles.values.any { it == KeyAttrRole.NormalFill || it == KeyAttrRole.FunctionFill }) {
                "Failed to resolve key background theme attributes"
            }

            hookKeyThemeStyledAttributes(keyAttrRoles)
            hookKeyColorValueAccess(keyAttrRoles)

            Resources.Theme::class.java.getMethod(
                "resolveAttribute",
                Int::class.javaPrimitiveType,
                TypedValue::class.java,
                Boolean::class.javaPrimitiveType
            ).hookAfter { param ->
                if (param.result != true) return@hookAfter
                val attrResId = param.args[0] as? Int ?: return@hookAfter
                val role = keyAttrRoles[attrResId] ?: return@hookAfter
                val outValue = param.args[1] as? TypedValue ?: return@hookAfter
                val theme = param.thisObject as? Resources.Theme ?: return@hookAfter
                val replacement = resolveKeyReplacement(theme.resources, role)
                applyColorToTypedValue(outValue, replacement)
            }

            Log.i("Success: Hook WeType self-draw key colors")
        }.onFailure {
            Log.i("Failed: Hook WeType self-draw key colors")
            Log.i(it)
        }
    }

    private enum class KeyAttrRole { NormalFill, FunctionFill, SendFill, Shadow, Border }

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
        if ((selfDrawButtonDepth.get() ?: 0) <= 0) return false
        if (Color.alpha(paint.color) > KEY_NEAR_TRANSPARENT_ALPHA) return false
        return paint.style == Paint.Style.FILL || paint.style == Paint.Style.FILL_AND_STROKE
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
            val role = keyAttrRoles[resId] ?: return null
            if (!isWeTypeResource(resources, resId)) return null
            return resolveKeyReplacement(resources, role)
        }

        fun replacementForTypedArray(typedArray: TypedArray, index: Int): Int? {
            val resourceId = typedArray.getResourceId(index, 0)
            if (resourceId != 0) {
                replacementFor(typedArray.resources, resourceId)?.let { return it }
            }
            val attrs = keyTypedArrayAttributeCache[typedArray] ?: return null
            val attrResId = attrs.getOrNull(index) ?: return null
            val role = keyAttrRoles[attrResId] ?: return null
            if (!isWeTypeResource(typedArray.resources, attrResId)) return null
            return resolveKeyReplacement(typedArray.resources, role)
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
                val cornerDp = WeTypeSettings.getKeyCornerRadiusXposed()
                param.result = (cornerDp + KEY_CORNER_BGCORNER_OFFSET).toFloat()
            }
            Log.i("Success: Hook WeType keyboard key corner")
        }.onFailure {
            Log.i("Failed: Hook WeType keyboard key corner")
            Log.i(it)
        }
    }

    /**
     * Applies the configured key radius to the pressed-key / long-press popup background.
     * The rounded lower half that covers the key is drawn from `floatview.f`; keeping this hook
     * scoped to that class matches the host's single hard-coded corner constant.
     */
    fun hookFloatingKeyPopupCorner() {
        runCatching {
            hookFloatingKeyPopupOutlineConfig()
            hookFloatingKeyPopupDimenConfigCorner()
            hookHoverSymbolFloatViewOutlineClip()
            hookHoverSymbolSelectedItemCorner()
            hookNineKeyFloatingTextClip()
            Log.i("Success: Hook WeType floating key popup background corner")
        }.onFailure {
            Log.i("Failed: Hook WeType floating key popup background corner")
            Log.i(it)
        }
    }

    private fun hookHoverSymbolSelectedItemCorner() {
        runCatching {
            val hoverClass = loadClassOrNull(WETYPE_HOVER_SYMBOL_FLOAT_VIEW_CLASS)
                ?: error("Failed to load HoverSymbolFloatView")
            val holderClass = loadClassOrNull("com.tencent.wetype.plugin.hld.floatview.F")
                ?: error("Failed to load HoverSymbol ViewHolder")
            val selectMethod = hoverClass.declaredMethods.firstOrNull { method ->
                method.returnType == Void.TYPE &&
                    method.parameterTypes.contentEquals(
                        arrayOf(holderClass, Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType)
                    )
            } ?: error("HoverSymbol selection method not found")
            selectMethod.hookAfter { param ->
                if (param.args.getOrNull(2) != true) return@hookAfter
                val holder = param.args.getOrNull(0) ?: return@hookAfter
                val itemView = runCatching { XposedHelpers.callMethod(holder, "a") as? View }.getOrNull()
                    ?: return@hookAfter
                val radius = resolveFloatingKeyPopupBottomCornerPx()
                    .coerceAtMost(itemView.height.takeIf { it > 0 }?.div(2f) ?: Float.MAX_VALUE)
                val drawable = itemView.background?.current ?: itemView.background
                (drawable as? GradientDrawable)?.cornerRadius = radius
                itemView.clipToOutline = true
                itemView.invalidateOutline()
                itemView.invalidate()
            }
            Log.i("Success: Hook HoverSymbol selected item corner")
        }.onFailure {
            Log.i("Failed: Hook HoverSymbol selected item corner")
            Log.i(it)
        }
    }

    private fun hookNineKeyFloatingTextClip() {
        runCatching {
            val drawClass = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.e")
                ?: error("Failed to load float-text draw method")
            val buttonClass = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.j")
                ?: error("Failed to load self-draw button")
            val method = drawClass.getDeclaredMethod("b", Canvas::class.java, buttonClass)
            method.hookBefore { param ->
                val canvas = param.args.getOrNull(0) as? Canvas ?: return@hookBefore
                val button = param.args.getOrNull(1) ?: return@hookBefore
                val rect = runCatching { XposedHelpers.callMethod(button, "t") as? Rect }.getOrNull()
                    ?: return@hookBefore
                val radius = runCatching {
                    (XposedHelpers.callMethod(button, "j") as Number).toFloat()
                }.getOrDefault(0f).coerceAtMost(minOf(rect.width(), rect.height()) / 2f)
                val saveCount = canvas.save()
                val clipPath = Path().apply {
                    addRoundRect(RectF(rect), radius, radius, Path.Direction.CW)
                }
                canvas.clipPath(clipPath)
                param.setObjectExtra("wetyper_float_text_clip_save", saveCount)
            }
            method.hookAfter { param ->
                val canvas = param.args.getOrNull(0) as? Canvas ?: return@hookAfter
                val saveCount = param.getObjectExtra("wetyper_float_text_clip_save") as? Int ?: return@hookAfter
                canvas.restoreToCount(saveCount)
            }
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
            XposedBridge.hookAllConstructors(hoverSymbolClass, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    // The host installs a Path-backed OutlineProvider but leaves clipping disabled,
                    // allowing the first/last selected item to paint beyond the symbol-bar edge.
                    view.clipToOutline = true
                    (view as? ViewGroup)?.clipChildren = true
                }
            })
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
                XposedBridge.hookMethod(constructor, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val config = param.args.firstOrNull { configClass.isInstance(it) } ?: return
                        val anchor = param.args.firstOrNull { it is Rect } as? Rect
                        applyFloatingKeyPopupCornerFields(
                            config,
                            maxSmallRadiusPx = anchor?.width()?.takeIf { it > 0 }?.div(2f)
                        )
                    }
                })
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
            val smallRadius = maxSmallRadiusPx?.let { requestedRadius.coerceAtMost(it) } ?: requestedRadius
            // `d` controls the lower cover that meets the pressed key. `e` controls the blue
            // long-press selection and the nine-key symbol-strip edge. Keep `c`, the large grey
            // Preview body, on the host's original radius.
            XposedHelpers.setFloatField(config, "d", smallRadius)
            XposedHelpers.setFloatField(config, "e", smallRadius)
        }.onFailure {
            Log.i("Failed: Apply preview radius fields")
            Log.i(it)
        }
    }

    private fun hookFloatingKeyPopupDimenConfigCorner() {
        runCatching {
            val configClass = loadClassOrNull(WETYPE_FLOAT_KEY_DIMEN_CONFIG_CLASS)
                ?: error("Failed to load float view dimen config")
            val cornerFields = arrayOf("d", "e")
            val fieldsAvailable = cornerFields.all { fieldName ->
                runCatching {
                    configClass.getDeclaredField(fieldName).type == Float::class.javaPrimitiveType
                }.getOrDefault(false)
            }
            if (fieldsAvailable) {
                XposedBridge.hookAllConstructors(configClass, object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        applyFloatingKeyPopupCornerFields(param.thisObject)
                    }
                })
                Log.i("Success: Hook FloatViewDimenConfig cover/selected fields=d,e")
            } else {
                var getterCount = 0
                configClass.declaredMethods
                    .filter { method ->
                        method.parameterTypes.isEmpty() &&
                            method.returnType == Float::class.javaPrimitiveType &&
                            method.name == "i" || method.name == "j"
                    }
                    .forEach { method ->
                        method.hookAfter { it.result = resolveFloatingKeyPopupBottomCornerPx() }
                        getterCount++
                    }
                check(getterCount > 0) { "FloatViewDimenConfig cover/selected corner fields not found" }
                Log.i("Success: Hook FloatViewDimenConfig getter compatibility count=$getterCount")
            }
        }.onFailure {
            Log.i("Failed: Hook WeType floating key popup dimen corner")
            Log.i(it)
        }
    }

    private fun resolveFloatingKeyPopupBottomCornerPx(): Float {
        // KeyData.bgCorner is not a dp value. The host converts its 1080-wide design coordinate
        // through WxImeUIUtil.A1() before drawing a key. Reuse that exact conversion so Preview and
        // key caps receive the same physical radius; treating the preference as dp produced a
        // 180px radius from the value 60 and made the Path self-intersect.
        val designRadius = WeTypeSettings.getKeyCornerRadiusXposed() + KEY_CORNER_BGCORNER_OFFSET
        return runCatching {
            val utilClass = loadClassOrNull("com.tencent.wetype.plugin.hld.utils.l1")
                ?: error("Failed to load WxImeUIUtil")
            val instance = XposedHelpers.getStaticObjectField(utilClass, "a")
            (XposedHelpers.callMethod(instance, "A1", designRadius) as Number).toFloat()
        }.getOrElse {
            // Raw design units are a safer fallback than density conversion because the keyboard
            // itself also treats this setting as a design-space value.
            designRadius.toFloat()
        }
    }

    fun hookCanvasTextOffset() {
        // Global Canvas drawText hook removed in v79 for performance.
        // Text offset feature temporarily disabled.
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
            KeyAttrRole.Shadow,
            KeyAttrRole.Border -> if (isDarkMode) DARK_KEY_COLOR_GROUP_ID else LIGHT_KEY_COLOR_GROUP_ID
        }
        return WeTypeSettings.getAppearanceColorXposed(groupId)
    }

    private fun resolveKeyBorderColor(theme: Resources.Theme): Int {
        return resolveKeyBorderColor(theme.resources)
    }

    private fun resolveKeyBorderColor(resources: Resources): Int {
        val isDarkMode = resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val groupId = if (isDarkMode) {
            DARK_KEY_BORDER_COLOR_GROUP_ID
        } else {
            LIGHT_KEY_BORDER_COLOR_GROUP_ID
        }
        return WeTypeSettings.getAppearanceColorXposed(groupId)
    }

    private fun resolveKeyReplacement(resources: Resources, role: KeyAttrRole): Int =
        normalizeTransparentKeyColorForHost(
            resources,
            role,
            when (role) {
            KeyAttrRole.NormalFill,
            KeyAttrRole.FunctionFill,
            KeyAttrRole.SendFill -> resolveKeyColor(resources, role)
            KeyAttrRole.Shadow -> Color.TRANSPARENT
            KeyAttrRole.Border -> resolveKeyBorderColor(resources)
            }
        )

    private fun normalizeTransparentKeyColorForHost(
        resources: Resources,
        role: KeyAttrRole,
        color: Int
    ): Int {
        if (Color.alpha(color) != 0) return color
        val rgb = color and 0x00FFFFFF
        val fallbackRgb = when {
            rgb != 0 -> rgb
            role == KeyAttrRole.Shadow -> 0x000000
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
        // hookCandidateCanvasTextColor() removed in v79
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
                    ?: WeTypeSettings.getAppearanceColorXposed("theme_color")
            }
            Log.i("Success: Hook candidate special text color")
        }.onFailure {
            Log.i("Failed: Hook candidate special text color")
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
        hookCandidateBackgroundDrawReplacement()
        hookCandidateBackgroundDrawGuard()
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

    private fun invokeOriginalCandidateDraw(param: XC_MethodHook.MethodHookParam): Any? =
        runCatching {
            XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args)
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
                method.hookAfter { param ->
                    if (!isFirstCandidateSelfDrawItem(param.thisObject)) return@hookAfter
                    val color = param.result as? Int ?: return@hookAfter
                    // g() 也会被透明的 self-draw 子对象调用；透明层保持透明，避免把候选区整片染色。
                    if (Color.alpha(color) == 0) return@hookAfter
                    val candidateContext = (param.thisObject as? View)?.context
                        ?: param.thisObject?.invokeMethodAs<Context>("k")
                        ?: param.thisObject?.invokeMethodAs<View>("t")?.context
                    val customColor = candidateContext
                        ?.let { WeTypeSettings.getCandidateBackgroundColorXposed(it) }
                        ?.takeIf { Color.alpha(it) != 0 }
                    val baseColor = customColor ?: color
                    if (Color.alpha(baseColor) == 0) return@hookAfter
                    param.result = withForcedAlpha(
                        baseColor,
                        WeTypeSettings.getCandidateBackgroundAlphaXposed()
                    )
                }
            }
            Log.i("Success: Hook candidate background alpha")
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
            toolbarLogoViewId = logoIvId

            // Resolve the resource IDs of the "dark" logo variants up-front from the host's R
            // drawable class. The R field names (e.g. ime_logo_green_dark) are stable source
            // identifiers that survive across host versions, whereas the obfuscated resource
            // *entry* names returned by getResourceEntryName (e.g. "j3" in 3.3.0, "j1" in 3.4.0)
            // change between releases. Matching on those entry-name strings is what previously
            // broke the dark-logo detection on 3.4.0 and left the background fully opaque.
            val darkLogoResIds = resolveDarkLogoResIds()

            val replaceLogo = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val imageView = param.thisObject as? android.widget.ImageView ?: return
                    if (imageView.id != logoIvId || customLogoSetDepth.get() == true) return

                    if (WeTypeSettings.isLogoHideEnabledXposed()) {
                        imageView.visibility = View.INVISIBLE
                        if (param.method.name == "setImageDrawable") {
                            param.args[0] = ColorDrawable(Color.TRANSPARENT)
                        }
                        param.result = null
                        return
                    }

                    imageView.visibility = View.VISIBLE
                    if (ensureCustomToolbarLogoApplied(imageView)) {
                        param.result = null
                        return
                    }

                    if (!WeTypeSettings.isForcePLogoEnabledXposed()) {
                        return
                    }
                    val drawableArg = param.args.getOrNull(0)
                    if (drawableArg is WeTypeIconDrawable) return

                    var alpha = LOGO_LIGHT_BG_ALPHA_FRACTION
                    if (param.method.name == "setImageResource") {
                        (param.args[0] as? Int)?.let { resId ->
                            if (isDarkLogoResource(resId, darkLogoResIds, imageView.resources)) {
                                alpha = LOGO_DARK_BG_ALPHA_FRACTION
                            }
                        }
                    } else {
                        val uiMode = imageView.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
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
            }

            XposedHelpers.findAndHookMethod(
                android.widget.ImageView::class.java,
                "setImageResource",
                Int::class.javaPrimitiveType,
                replaceLogo
            )
            XposedHelpers.findAndHookMethod(
                android.widget.ImageView::class.java,
                "setImageDrawable",
                android.graphics.drawable.Drawable::class.java,
                replaceLogo
            )
            XposedHelpers.findAndHookMethod(
                android.widget.ImageView::class.java,
                "setImageBitmap",
                Bitmap::class.java,
                replaceLogo
            )
            XposedHelpers.findAndHookMethod(
                android.widget.ImageView::class.java,
                "setImageURI",
                Uri::class.java,
                replaceLogo
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching {
                    XposedHelpers.findAndHookMethod(
                        android.widget.ImageView::class.java,
                        "setImageIcon",
                        android.graphics.drawable.Icon::class.java,
                        replaceLogo
                    )
                }
            }
            val skipCustomLogoTint = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (customLogoTintDepth.get() == true) return
                    val imageView = param.thisObject as? android.widget.ImageView ?: return
                    if (imageView.id != logoIvId || !WeTypeSettings.isCustomLogoEnabledXposed()) return
                    if (WeTypeSettings.isLogoHideEnabledXposed()) return
                    prepareCustomToolbarLogoView(imageView)
                    param.result = null
                }
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.widget.ImageView::class.java,
                    "setImageTintList",
                    ColorStateList::class.java,
                    skipCustomLogoTint
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.widget.ImageView::class.java,
                    "setColorFilter",
                    android.graphics.ColorFilter::class.java,
                    skipCustomLogoTint
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.widget.ImageView::class.java,
                    "setColorFilter",
                    Int::class.javaPrimitiveType,
                    skipCustomLogoTint
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.widget.ImageView::class.java,
                    "setColorFilter",
                    Int::class.javaPrimitiveType,
                    android.graphics.PorterDuff.Mode::class.java,
                    skipCustomLogoTint
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.view.View::class.java,
                    "draw",
                    Canvas::class.java,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val imageView = param.thisObject as? android.widget.ImageView ?: return
                            if (imageView.id == logoIvId) ensureToolbarLogoBeforeDraw(imageView)
                        }
                    }
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.view.View::class.java,
                    "onAttachedToWindow",
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val imageView = param.thisObject as? android.widget.ImageView ?: return
                            if (imageView.id == logoIvId) scheduleToolbarLogoReapply(imageView)
                        }
                    }
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.view.View::class.java,
                    "onVisibilityChanged",
                    View::class.java,
                    Int::class.javaPrimitiveType,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val imageView = param.thisObject as? android.widget.ImageView ?: return
                            if (imageView.id == logoIvId) scheduleToolbarLogoReapply(imageView)
                        }
                    }
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.view.View::class.java,
                    "onConfigurationChanged",
                    android.content.res.Configuration::class.java,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val imageView = param.thisObject as? android.widget.ImageView ?: return
                            if (imageView.id == logoIvId) scheduleToolbarLogoReapply(imageView)
                        }
                    }
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.view.ViewGroup::class.java,
                    "onViewAdded",
                    View::class.java,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            scheduleToolbarLogoReapplyInTree(param.args.getOrNull(0) as? View)
                        }
                    }
                )
            }
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.view.View::class.java,
                    "onLayout",
                    Boolean::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val imageView = param.thisObject as? android.widget.ImageView ?: return
                            if (imageView.id == logoIvId) scheduleToolbarLogoReapply(imageView)
                        }
                    }
                )
            }
            Log.i("Success: Hook WeType keyboard logo")
        }.onFailure {
            Log.i("Failed: Hook WeType keyboard logo")
            Log.i(it)
        }
    }

    internal fun isToolbarLogoView(view: View?): Boolean {
        val logoId = toolbarLogoViewId ?: return false
        return view is android.widget.ImageView && view.id == logoId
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
        imageView.post { reapplyToolbarLogo(imageView) }
        imageView.postDelayed({ reapplyToolbarLogo(imageView) }, 80L)
        imageView.postDelayed({ reapplyToolbarLogo(imageView) }, 240L)
    }

    private fun reapplyToolbarLogo(imageView: android.widget.ImageView) {
        if (customLogoSetDepth.get() == true) return
        if (WeTypeSettings.isLogoHideEnabledXposed()) {
            imageView.visibility = View.INVISIBLE
            return
        }
        if (ensureCustomToolbarLogoApplied(imageView)) return
        if (WeTypeSettings.isForcePLogoEnabledXposed()) {
            applyForcePToolbarLogo(imageView)
        }
    }

    private fun ensureToolbarLogoBeforeDraw(imageView: android.widget.ImageView) {
        if (customLogoSetDepth.get() == true) return
        if (WeTypeSettings.isLogoHideEnabledXposed()) {
            imageView.visibility = View.INVISIBLE
            return
        }
        if (ensureCustomToolbarLogoApplied(imageView)) return
        if (WeTypeSettings.isForcePLogoEnabledXposed() && imageView.drawable !is WeTypeIconDrawable) {
            applyForcePToolbarLogo(imageView)
        }
    }

    private fun ensureCustomToolbarLogoApplied(imageView: android.widget.ImageView): Boolean {
        if (customLogoSetDepth.get() == true) return false
        val path = customToolbarLogoPath() ?: return false
        val identity = customToolbarLogoIdentity(path)
        val current = imageView.drawable as? CustomToolbarLogoDrawable
        if (current?.identity == identity) {
            prepareCustomToolbarLogoView(imageView)
            current.startAnimation()
            return true
        }
        val customLogo = createCustomToolbarLogoDrawable(imageView, path, identity) ?: return false
        applyCustomToolbarLogo(imageView, customLogo)
        return true
    }

    private fun applyCustomToolbarLogo(
        imageView: android.widget.ImageView,
        drawable: CustomToolbarLogoDrawable
    ) {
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
        val direct = decodeCustomToolbarLogoFile(File(path), imageView.resources)
        val decoded = direct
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
        if (SystemClock.uptimeMillis() < customLogoProviderRetryAfterUptimeMs) return null
        val refreshed = runCatching {
            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
            } ?: return@runCatching false
            if (tempFile.length() <= 0L) return@runCatching false
            if (cacheFile.exists()) cacheFile.delete()
            tempFile.renameTo(cacheFile)
        }.onFailure {
            customLogoProviderRetryAfterUptimeMs = SystemClock.uptimeMillis() + 30_000L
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
            val sClass = loadClassOrNull("com.tencent.wetype.plugin.hld.s") ?: return
            val containerId = sClass.getField("custom_toolbar_item_container_view").getInt(null)

            val updateBackgroundOpacity = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? android.view.View ?: return
                    if (view.id != containerId) return
                    applyToolbarIconBackgroundOpacity(view, param.args.getOrNull(0) as? android.graphics.drawable.Drawable)
                }

                override fun afterHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? android.view.View ?: return
                    if (view.id != containerId) return
                    applyToolbarIconBackgroundOpacity(view, view.background)
                }
            }

            XposedHelpers.findAndHookMethod(
                android.view.View::class.java,
                "setBackground",
                android.graphics.drawable.Drawable::class.java,
                updateBackgroundOpacity
            )
            XposedHelpers.findAndHookMethod(
                android.view.View::class.java,
                "setBackgroundDrawable",
                android.graphics.drawable.Drawable::class.java,
                updateBackgroundOpacity
            )
            runCatching {
                XposedHelpers.findAndHookMethod(
                    android.view.View::class.java,
                    "onAttachedToWindow",
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val view = param.thisObject as? android.view.View ?: return
                            if (view.id != containerId) return
                            view.post { applyToolbarIconBackgroundOpacity(view, view.background) }
                        }
                    }
                )
            }
            Log.i("Success: Hook WeType toolbar icon background")
        }.onFailure {
            Log.i("Failed: Hook WeType toolbar icon background")
            Log.i(it)
        }
    }

    private fun applyToolbarIconBackgroundOpacity(
        view: android.view.View,
        drawable: android.graphics.drawable.Drawable?
    ) {
        val target = drawable ?: view.background ?: return
        val opacity = WeTypeSettings.getToolbarIconBgOpacityXposed()
        runCatching {
            val mutated = target.mutate()
            mutated.alpha = opacity
            if (drawable == null && view.background !== mutated) {
                view.background = mutated
            }
            view.invalidate()
        }
    }

    fun hookSettingKeyboardOpaqueBackground() {
        // 3.5.2 owns the selection/settings page transition and background stack. Forcing an
        // additional opaque layer here leaves the previous page visible underneath during animation.
        Log.i("Skip: host-managed setting keyboard background on WeType 3.5.2")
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
        val bottomPadding = baseBottomPadding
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

    private fun applyOpaqueSettingKeyboardBackground(target: Any?) {
        target ?: return
        val views = listOf(
            target as? View,
            runCatching { target.invokeMethodAs<View>("getSettingBaseGridViewBg") }.getOrNull(),
            runCatching { target.invokeMethodAs<View>("getBelowBgFl") }.getOrNull()
        ).filterNotNull()
            .distinctBy { System.identityHashCode(it) }

        views.forEach { view ->
            diagSettingBackground("apply target=${settingViewState(view)}")
            forceOpaqueSettingBackgroundTree(view)
            view.post {
                diagSettingBackground("applyPost target=${settingViewState(view)}")
                forceOpaqueSettingBackgroundTree(view)
            }
            view.postDelayed({
                diagSettingBackground("apply32 target=${settingViewState(view)}")
                forceOpaqueSettingBackgroundTree(view)
            }, 32L)
            view.postDelayed({
                diagSettingBackground("apply96 target=${settingViewState(view)}")
                forceOpaqueSettingBackgroundTree(view)
            }, 96L)
            view.postDelayed({
                diagSettingBackground("apply180 target=${settingViewState(view)}")
                forceOpaqueSettingBackgroundTree(view)
            }, 180L)
        }
    }

    private fun forceOpaqueSettingBackgroundTree(view: View) {
        forceOpaqueBackground(view)

        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            val child = group.getChildAt(index)
            if (shouldTreatAsSettingBackgroundLayer(child)) {
                forceOpaqueSettingBackgroundTree(child)
            }
        }
    }

    private fun shouldTreatAsSettingBackgroundLayer(view: View): Boolean {
        val className = view.javaClass.name
        if (className.startsWith("com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingItemView")) {
            return false
        }
        if (className.startsWith("com.tencent.wetype.plugin.hld.view.settingkeyboard.c")) {
            return false
        }
        return className.startsWith("com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingPage") ||
            className.startsWith("com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingRecyclerView") ||
            className.startsWith("com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingPlusModeOpenView") ||
            className.startsWith("com.tencent.wetype.plugin.hld.view.toolbar.S10CustomToolbarHorizontalScrollView") ||
            className.startsWith("com.tencent.wetype.plugin.hld.view.ImeRadiusLinearLayout") ||
            className.startsWith("com.tencent.wetype.plugin.hld.view.ImeRadiusConstraintLayout") ||
            className.startsWith("com.tencent.wetype.plugin.hld.view.ImeRadiusFrameLayout") ||
            className.startsWith("com.tencent.wetype.plugin.hld.view.ImeRadiusRelativeLayout")
    }

    private fun forceOpaqueBackground(view: View) {
        val targetColor = resolveSettingKeyboardBackgroundColor(view)
        val background = view.background
        if (background == null) {
            diagSettingBackground("force nullBg ${settingViewState(view)} color=${targetColor.toUInt().toString(16)}")
            view.background = ColorDrawable(targetColor)
            view.invalidate()
            return
        }
        val mutatedBackground = background.mutate()
        diagSettingBackground("force ${mutatedBackground.javaClass.simpleName} ${settingViewState(view)} color=${targetColor.toUInt().toString(16)}")
        when (mutatedBackground) {
            is ColorDrawable -> {
                mutatedBackground.color = targetColor
                view.background = mutatedBackground
            }
            is GradientDrawable -> {
                mutatedBackground.setColor(targetColor)
                mutatedBackground.alpha = 255
                view.background = mutatedBackground
            }
            else -> {
                mutatedBackground.setTint(targetColor)
                mutatedBackground.alpha = 255
                view.background = mutatedBackground
            }
        }
        view.invalidate()
    }

    private fun resolveSettingKeyboardBackgroundColor(view: View): Int {
        if (WeTypeSettings.isPanelHideEnabledXposed()) return Color.TRANSPARENT
        val isDarkMode =
            view.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        return if (isDarkMode) 0xFF262626.toInt() else 0xFFD1D3D8.toInt()
    }

    private fun settingViewState(view: View): String {
        return "${view.javaClass.name.substringAfterLast('.')} vis=${view.visibility} shown=${view.isShown} size=${view.width}x${view.height} alpha=${view.alpha} hasBg=${view.background != null}"
    }

    private fun diagSettingBackground(message: String) {
        android.util.Log.d(WETYPE_RESOURCE_DIAG_TAG, "settingBg $message")
    }

    private fun replaceColor(
        colorResId: Int,
        color: Int,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Int {
        staticColorReplacements[colorResId]?.let { return it }
        val group = dynamicColorReplacements[colorResId] ?: return color
        return resolvedGroupColor(group, color)
    }

    private fun replaceTypedValue(
        typedValue: TypedValue,
        staticColorReplacements: Map<Int, Int>,
        dynamicColorReplacements: Map<Int, WeTypeAppearanceColorGroup>
    ): Boolean {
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
