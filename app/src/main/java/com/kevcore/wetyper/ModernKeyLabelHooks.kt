package com.kevcore.wetyper

import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import android.view.ViewParent
import com.xposed.wetypehook.wetype.hook.WeTypeResourceHooks
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.hookBeforeAfter
import com.xposed.wetypehook.xposed.hookReplace
import com.xposed.wetypehook.xposed.invokeOriginal
import com.xposed.wetypehook.xposed.loadClassOrNull
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.LinkedHashMap
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object ModernKeyLabelHooks {
    private val VOICE_RECOVERY_INVALIDATE_DELAYS_MS = longArrayOf(16L, 48L, 96L, 160L, 240L, 360L, 520L)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        // Placement helpers return a left-edge draw origin from real glyph ink bounds.
        // CENTER would apply a second half-width shift and visibly push down labels left.
        textAlign = Paint.Align.LEFT
        typeface = Typeface.DEFAULT
    }

    @Volatile
    private var installed = false
    @Volatile
    private var symbolOpticalCanvasHookInstalled = false
    @Volatile
    private var labelRuntimeWasActive = false
    private val selfDrawSymbolTextDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val hookedKeyboardDrawMethods = ConcurrentHashMap.newKeySet<Method>()
    private val observedKeyboardViews = java.util.Collections.synchronizedSet(
        java.util.Collections.newSetFromMap(java.util.WeakHashMap<View, Boolean>())
    )
    private val stableKeyRects = java.util.Collections.synchronizedMap(
        WeakHashMap<View, MutableMap<String, StableKeyRect>>()
    )
    private val geometrySignatures = java.util.Collections.synchronizedMap(
        WeakHashMap<View, KeyboardGeometrySignature>()
    )
    private val observedKeyViews = java.util.Collections.synchronizedMap(
        WeakHashMap<Any, View>()
    )
    private val observedKeyIds = java.util.Collections.synchronizedMap(
        WeakHashMap<Any, String>()
    )
    private val noArgMethodCache = ConcurrentHashMap<String, Method>()
    private val missingNoArgMethods = ConcurrentHashMap.newKeySet<String>()
    private val fallbackKeyIdMethodCache = ConcurrentHashMap<String, Method>()
    private val missingFallbackKeyIdMethods = ConcurrentHashMap.newKeySet<String>()
    private val rawRectMethodCache = ConcurrentHashMap<String, Method>()
    private val missingRawRectMethods = ConcurrentHashMap.newKeySet<String>()
    private val buttonCanvasMethodCache = ConcurrentHashMap<String, Method>()
    private val buttonCanvasFieldCache = ConcurrentHashMap<String, Field>()
    private val missingButtonCanvasAccessors = ConcurrentHashMap.newKeySet<String>()
    private val labelInkCache = ConcurrentHashMap<String, LabelInkBounds>()
    private val displayBlockCache = java.util.Collections.synchronizedMap(
        WeakHashMap<View, LabelDisplayBlockSnapshot>()
    )

    @Volatile
    private var labelRuntimeSnapshot: LabelRuntimeSnapshot? = null

    fun install() {
        if (installed) return
        // The host drawer receives the authoritative, current button.t() local rect. Parent-canvas
        // reconstruction looks equivalent on a phone but becomes a continuous fake grid across a
        // tablet split gap. Keep the parent pass only as a compatibility fallback when no drawer is
        // present; never draw both paths or apply the user's offset twice.
        val hostSymbolCenterCount = installHostSymbolOpticalCenterHooks()
        val drawerCount = installDrawerHooks()
        val buttonDrawerCount = if (drawerCount > 0) 0 else installButtonDrawerHook()
        // Down labels have bounded owners: reliable per-key local drawers, a dedicated T9 root
        // canvas (S1 geometry only), plus the dedicated stroke root whose child rects are proven
        // local. Generic QWERTY keyboard-root reconstruction remains up-label-only and fails
        // closed for down labels instead of drawing a duplicate.
        var count = buttonDrawerCount + drawerCount + hostSymbolCenterCount + installKeyboardCanvasHooks() + installStrokeCanvasHook()
        count += installDotCommaCenterHook()
        installed = count > 0
        Log.i("Success: Hook Modern concrete key action labels count=$count")
    }

    fun ensureKeyboardHook(keyboard: View) {
        if (!hasActiveLabelDrawingRuntimeWork()) return
        installKeyboardCanvasHook(keyboard.javaClass, keyboard)
    }

    fun onFontConfigReload() {
        paint.typeface = WeTypeResourceHooks.currentFontTypeface()
        labelInkCache.clear()
        clearStableKeyRects()
        invalidateObservedKeyboardViews()
    }

    fun onConfigReload() {
        labelRuntimeSnapshot = null
        displayBlockCache.clear()
        labelInkCache.clear()
        SwipeImageCache.stopAllAnimated()
        invalidateObservedKeyboardViews()
    }

    fun onVoiceUiStateChanged() {
        if (!hasActiveLabelDrawingRuntimeWork()) return
        invalidateObservedKeyboardViews()
        VOICE_RECOVERY_INVALIDATE_DELAYS_MS.forEach { delayMs ->
            synchronized(observedKeyboardViews) {
                observedKeyboardViews.toList().forEach { view ->
                    HookEnvironment.postTracked(view, delayMs) {
                        if (view.isAttachedToWindow) view.postInvalidateOnAnimation()
                    }
                }
            }
        }
    }

    fun onKeyboardTouchFrame(view: View) {
        if (!hasActiveLabelDrawingRuntimeWork()) return
        observeGeometryChanges(view)
    }

    fun clearRuntimeLabelCaches() {
        labelRuntimeWasActive = false
        labelRuntimeSnapshot = null
        clearStableKeyRects()
        synchronized(observedKeyViews) {
            observedKeyViews.clear()
        }
        synchronized(observedKeyIds) {
            observedKeyIds.clear()
        }
        displayBlockCache.clear()
        labelInkCache.clear()
        SwipeImageCache.stopAllAnimated()
        SwipeImageCache.clear()
        invalidateObservedKeyboardViews()
    }

    private fun hasActiveLabelDrawingRuntimeWork(): Boolean {
        if (ModernActionSettings.hasKeyLabelDrawingRuntimeWork()) {
            labelRuntimeWasActive = true
            return true
        }
        if (labelRuntimeWasActive) {
            clearRuntimeLabelCaches()
        }
        return false
    }

    private fun activeLabelRuntimeSnapshot(): LabelRuntimeSnapshot? {
        if (!hasActiveLabelDrawingRuntimeWork()) return null
        labelRuntimeSnapshot?.let { snapshot ->
            if (snapshot.enabled) return snapshot
            return null
        }
        val snapshot = buildLabelRuntimeSnapshot()
        labelRuntimeSnapshot = snapshot
        return snapshot.takeIf { it.enabled }
    }

    private fun buildLabelRuntimeSnapshot(): LabelRuntimeSnapshot {
        if (!ModernActionSettings.isModuleActivated() ||
            !ActionConfig.getBooleanForHook(
                ActionConfig.KEY_SWIPE_LABEL_ENABLED,
                ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED
            )
        ) {
            return LabelRuntimeSnapshot(enabled = false)
        }
        val hostUpSymbols = ModernActionSettings.hostUpSymbolsEnabled()
        val fallbackSize = ActionConfig.getIntForHook(
            ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE,
            ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        )
        val entries = LinkedHashMap<String, KeyLabelRenderEntry>()
        supportedLabelKeyIds().forEach { keyId ->
            if (!SwipeRuntimePolicy.keyAllowsSwipeAndDisplay(keyId)) return@forEach
            val up = buildDirectionalLabelEntry(keyId, up = true, hostUpSymbols = hostUpSymbols)
            val down = buildDirectionalLabelEntry(keyId, up = false, hostUpSymbols = hostUpSymbols)
            val hasModuleOwnedDown = down.image != null || hasModuleOwnedDownLabelSnapshot(keyId, down)
            val entry = KeyLabelRenderEntry(
                keyId = keyId,
                upText = up.text,
                downText = down.text,
                upImage = up.image,
                downImage = down.image,
                shouldDrawUpText = up.shouldDrawText,
                hasModuleOwnedDown = hasModuleOwnedDown,
                upOffsetX = ActionConfig.getSwipeLabelOffsetForHook(true, true, keyId).coerceIn(-40, 40),
                upOffsetY = ActionConfig.getSwipeLabelOffsetForHook(true, false, keyId).coerceIn(-40, 40),
                downOffsetX = ActionConfig.getSwipeLabelOffsetForHook(false, true, keyId).coerceIn(-40, 40),
                downOffsetY = ActionConfig.getSwipeLabelOffsetForHook(false, false, keyId).coerceIn(-40, 40)
            )
            if (entry.hasAnyVisualWork) entries[keyId] = entry
        }
        return LabelRuntimeSnapshot(
            enabled = entries.isNotEmpty(),
            textSizes = LabelTextSizes(
                qwerty = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY, fallbackSize),
                t9 = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9, fallbackSize),
                stroke = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE, fallbackSize),
                special = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_SPECIAL, fallbackSize),
                fallback = fallbackSize
            ),
            colors = LabelColorSnapshot.capture(),
            entries = entries
        )
    }

    private fun buildDirectionalLabelEntry(
        keyId: String,
        up: Boolean,
        hostUpSymbols: Boolean
    ): DirectionalLabelEntry {
        val image = swipeImageSpec(keyId, up)
        val hidden = ActionConfig.isKeyLabelHiddenForHook(keyId, up)
        val mode = if (up) ActionConfig.getKeyUpModeForHook(keyId) else ActionConfig.getKeyDownModeForHook(keyId)
        val value = if (up) ActionConfig.getKeyUpValueForHook(keyId) else ActionConfig.getKeyDownValueForHook(keyId)
        val override = ActionConfig.getKeyLabelOverrideForHook(keyId, up)
        if (hidden) return DirectionalLabelEntry(text = null, image = image, shouldDrawText = false)
        val text = SwipeLabelOverridePolicy.resolve(mode, value, "", override, hidden)
            ?.takeIf { it.isNotEmpty() }
        if (!up) return DirectionalLabelEntry(text = text, image = image, shouldDrawText = text != null)

        val hasOffset = ActionConfig.getSwipeLabelOffsetForHook(true, true, keyId) != 0 ||
            ActionConfig.getSwipeLabelOffsetForHook(true, false, keyId) != 0
        val shouldDrawOverlay = override.isNotEmpty() ||
            (ActionConfig.isQwertyLetterKeyIdForHook(keyId) && hasOffset) ||
            (mode == ActionConfig.UP_MODE_ACTION && ActionConfig.normalizeAction(value) != "none")
        val hasExplicitModuleValue = value.isNotEmpty() ||
            override.isNotEmpty() ||
            ActionConfig.getQwertyUpSymbolForHook(keyId)?.isNotEmpty() == true
        val displayText = if (hasExplicitModuleValue || hostUpSymbols) text else null
        return DirectionalLabelEntry(
            text = displayText,
            image = image,
            shouldDrawText = shouldDrawOverlay && !displayText.isNullOrEmpty()
        )
    }

    private fun hasModuleOwnedDownLabelSnapshot(keyId: String, down: DirectionalLabelEntry): Boolean {
        if (!SwipeRuntimePolicy.keyAllowsSwipeAndDisplay(keyId)) return false
        if (down.image != null) return true
        if (down.text.isNullOrBlank()) return false
        val mode = ActionConfig.getKeyDownModeForHook(keyId)
        val value = ActionConfig.getKeyDownValueForHook(keyId)
        return if (mode == ActionConfig.UP_MODE_ACTION) {
            ActionConfig.normalizeAction(value) != "none"
        } else {
            value.isNotBlank() || ActionConfig.getKeyLabelOverrideForHook(keyId, false).isNotEmpty()
        }
    }

    private fun supportedLabelKeyIds(): LinkedHashSet<String> =
        LinkedHashSet<String>().apply {
            addAll(ActionConfig.actionSupportedKeyIdsForHook())
            ('a'..'z').forEach { letter ->
                add("S9_key_$letter")
                add("S17_key_$letter")
            }
        }

    private fun swipeImageSpec(keyId: String, up: Boolean): SwipeImageSpec? {
        val path = ActionConfig.getSwipeImagePathForHook(keyId, up)
        if (path.isBlank()) return null
        return SwipeImageSpec(
            path = path,
            type = ActionConfig.getSwipeImageTypeForHook(keyId, up),
            sizePercent = ActionConfig.getSwipeImageSizePercentForHook(keyId, up),
            offsetXDp = ActionConfig.getSwipeImageOffsetXForHook(keyId, up),
            offsetYDp = ActionConfig.getSwipeImageOffsetYForHook(keyId, up)
        )
    }

    private fun shouldSuppressForVoiceUi(): Boolean =
        ModernVoiceUiHooks.isVoiceUiVisible()

    private fun invalidateObservedKeyboardViews() {
        synchronized(observedKeyboardViews) {
            observedKeyboardViews.toList().forEach { it.postInvalidateOnAnimation() }
        }
    }

    private fun installDrawerHooks(): Int {
        var count = 0
        DownLabelOwnershipPolicy.stablePerKeyDrawerSimpleNames.forEach { simpleName ->
            val clazz = loadClassOrNull(
                "com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.$simpleName"
            ) ?: return@forEach
            clazz.declaredMethods.forEach { method ->
                val params = method.parameterTypes
                if (method.returnType != Void.TYPE || params.size != 2 ||
                    params[0] != Canvas::class.java || params[1] == Canvas::class.java
                ) return@forEach
                method.isAccessible = true
                method.hookAfter { param ->
                val canvas = param.args.getOrNull(0) as? Canvas ?: return@hookAfter
                val key = param.args.getOrNull(1) ?: return@hookAfter
                    drawLabel(canvas, key)
                }
                count++
            }
        }
        return count
    }

    private fun installButtonDrawerHook(): Int {
        val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.e")
            ?: return 0
        val method = clazz.declaredMethods.firstOrNull { candidate ->
            candidate.returnType == Void.TYPE &&
                candidate.parameterTypes.size == 1 &&
                candidate.parameterTypes[0].name == "com.tencent.wetype.plugin.hld.keyboard.selfdraw.j"
        } ?: return 0
        method.isAccessible = true
        method.hookAfter { param ->
            val canvas = readButtonDrawerCanvas(param.thisObject) ?: return@hookAfter
            val key = param.args.firstOrNull() ?: return@hookAfter
            drawLabel(canvas, key)
        }
        return 1
    }

    private fun installHostSymbolOpticalCenterHooks(): Int {
        // Do not install global Canvas text hooks on the live keyboard. Even a ThreadLocal-scoped
        // drawText/drawTextRun hook runs on every glyph in the IME and was enough to make typing
        // visibly stutter. SymbolOpticalCenterPolicy.shouldAdjust stays as a pure policy for tests
        // and future per-drawer use; runtime centering is limited to dedicated key draw methods.
        symbolOpticalCanvasHookInstalled = true
        return 0
    }

    private fun isCanvasTextMethod(method: Method): Boolean {
        val name = method.name
        if (name != "drawText" && name != "drawTextRun") return false
        val params = method.parameterTypes
        return params.isNotEmpty() &&
            params.last() == Paint::class.java &&
            params.any { it == String::class.java || it == CharSequence::class.java || it == CharArray::class.java }
    }

    private fun applyScopedHostSymbolOpticalNudge(method: Method, args: MutableList<Any?>) {
        if ((selfDrawSymbolTextDepth.get() ?: 0) <= 0) return
        val textIndex = args.indexOfFirst { it is String || it is CharSequence || it is CharArray }
        if (textIndex < 0) return
        val source = when (val value = args[textIndex]) {
            is CharArray -> String(value)
            else -> value.toString()
        }
        val range = resolveCanvasTextRange(method, args, textIndex, source.length)
        if (range.isEmpty()) return
        val text = source.substring(range.first, range.last + 1)
        if (!SymbolOpticalCenterPolicy.shouldAdjust(text)) return
        val paint = args.lastOrNull() as? Paint ?: return
        val magnitude = (paint.textSize * .36f).coerceIn(0f, SymbolOpticalCenterPolicy.DEFAULT_NUDGE_PX)
        val nudge = SymbolOpticalCenterPolicy.horizontalNudgePx(text, magnitudePx = magnitude)
        if (nudge == 0f) return
        val floatIndexes = method.parameterTypes.indices.filter { method.parameterTypes[it] == Float::class.javaPrimitiveType }
        if (floatIndexes.size < 2) return
        val xIndex = floatIndexes[floatIndexes.size - 2]
        args[xIndex] = (args[xIndex] as? Float ?: return) + nudge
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
        return if (start < endExclusive) start until endExclusive else IntRange.EMPTY
    }

    private fun installDotCommaCenterHook(): Int {
        val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.b")
            ?: return 0
        val method = clazz.declaredMethods.firstOrNull { candidate ->
            candidate.returnType == Void.TYPE && candidate.parameterTypes.size == 2 &&
                candidate.parameterTypes[0] == Canvas::class.java &&
                candidate.parameterTypes[1] != Canvas::class.java
        } ?: return 0
        method.isAccessible = true
        method.hookReplace { param ->
            val canvas = param.args.firstOrNull() as? Canvas ?: return@hookReplace invokeOriginal(param)
            val key = param.args.getOrNull(1) ?: return@hookReplace invokeOriginal(param)
            // The dot/comma drawer class and key ids are reused by Chinese and English keyboards.
            // Only an explicit Chinese keyboard identity is sufficient; unknown/transitional state
            // fails closed to the host's original punctuation rendering.
            if (!isConfirmedChinesePunctuationKey(key)) return@hookReplace invokeOriginal(param)
            if (invokeNoArg(key, "l0") != true) return@hookReplace invokeOriginal(param)
            val view = invokeNoArg(key, "B") as? View
            val rawKeyId = invokeNoArg(key, "K") as? String
            val rect = view?.let { LayoutKeyLocator.keyRect(it, rawKeyId ?: "dot") }
                ?: readRawRect(key)
                ?: return@hookReplace null
            val periodText = "。"
            val commaText = "，"
            val requestedMainSize = (invokeNoArg(key, "T") as? Number)?.toFloat() ?: return@hookReplace null
            val requestedCommaSize = (invokeNoArg(key, "A") as? Number)?.toFloat() ?: requestedMainSize
            val keyText = (invokeNoArg(key, "R") as? String)
                ?: (invokeNoArg(key, "v") as? String)
                ?: ""
            val mainColor = (invokeNoArg(key, "q") as? Number)?.toInt() ?: return@hookReplace null
            val commaColor = (invokeNoArg(key, "w") as? Number)?.toInt() ?: mainColor
            paint.typeface = WeTypeResourceHooks.currentFontTypeface()
            val (mainSize, commaSize) = fitPunctuationSizes(
                rect, periodText, commaText, requestedMainSize, requestedCommaSize
            )
            val landscape = view?.resources?.configuration?.orientation == Configuration.ORIENTATION_LANDSCAPE
            var fittedMainSize = mainSize
            var fittedCommaSize = commaSize
            fun updateMetrics(): Pair<PunctuationLineMetrics, PunctuationLineMetrics> {
                paint.textSize = fittedMainSize
                val period = paint.fontMetrics.let { PunctuationLineMetrics(it.ascent, it.descent) }
                paint.textSize = fittedCommaSize
                val comma = paint.fontMetrics.let { PunctuationLineMetrics(it.ascent, it.descent) }
                return period to comma
            }
            var pair = updateMetrics()
            val heightLimit = rect.height() * if (landscape) 0.82f else 0.90f
            while (fittedMainSize > 1f && fittedCommaSize > 1f &&
                pair.first.height + pair.second.height > heightLimit
            ) {
                fittedMainSize = (fittedMainSize - 0.5f).coerceAtLeast(1f)
                fittedCommaSize = (fittedCommaSize - 0.5f).coerceAtLeast(1f)
                pair = updateMetrics()
            }
            paint.textSize = fittedMainSize
            paint.color = mainColor
            val periodMetrics = pair.first
            val periodInk = glyphInkMetrics(periodText, fittedMainSize)
            paint.textSize = fittedCommaSize
            paint.color = commaColor
            val commaMetrics = pair.second
            val commaInk = glyphInkMetrics(commaText, fittedCommaSize)
            val positions = layoutTwoLinePunctuationInk(
                rect.left.toFloat(), rect.top.toFloat(), rect.right.toFloat(), rect.bottom.toFloat(),
                periodInk, commaInk,
                requestedGap = rect.height() * if (landscape) 0.025f else 0.06f
            )

            val save = canvas.save()
            canvas.clipRect(rect)
            paint.textSize = fittedMainSize
            paint.color = mainColor
            canvas.drawText(periodText, positions.periodDrawX, positions.periodBaseline, paint)
            paint.textSize = fittedCommaSize
            paint.color = commaColor
            canvas.drawText(commaText, positions.commaDrawX, positions.commaBaseline, paint)
            canvas.restoreToCount(save)
            null
        }
        return 1
    }

    private fun isConfirmedChinesePunctuationKey(key: Any): Boolean {
        val keyboard = invokeNoArg(key, "B") as? View ?: return false
        // Host may return a wrapper/container instead of the concrete keyboard class. Walk a few
        // parents so Chinese identity is not lost while English still fails closed.
        if (!hasConfirmedChineseKeyboardCarrier(keyboard)) return false
        val mainText = (invokeNoArg(key, "R") as? String).orEmpty()
        val floatText = (invokeNoArg(key, "v") as? String).orEmpty()
        // Host Chinese layouts expose full-width Chinese punctuation. This second independent
        // signal prevents a stale/shared keyboard carrier during a language transition from being
        // treated as Chinese solely because of the reused S2 key namespace.
        return mainText in setOf("。", "，") || floatText in setOf("。", "，")
    }

    private fun hasConfirmedChineseKeyboardCarrier(start: View): Boolean {
        var current: View? = start
        var depth = 0
        while (current != null && depth < 6) {
            if (PunctuationLanguagePolicy.isConfirmedChineseKeyboardIdentity(current.javaClass.name)) {
                return true
            }
            current = current.parent as? View
            depth++
        }
        return false
    }

    private fun glyphInkMetrics(text: String, textSize: Float): PunctuationGlyphInkMetrics {
        paint.textSize = textSize
        val path = Path()
        paint.getTextPath(text, 0, text.length, 0f, 0f, path)
        val pathBounds = RectF()
        path.computeBounds(pathBounds, true)
        if (!pathBounds.isEmpty) {
            return PunctuationGlyphInkMetrics(
                pathBounds.left, pathBounds.top, pathBounds.right, pathBounds.bottom
            )
        }
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        if (!bounds.isEmpty) {
            return PunctuationGlyphInkMetrics(
                bounds.left.toFloat(), bounds.top.toFloat(),
                bounds.right.toFloat(), bounds.bottom.toFloat()
            )
        }
        val metrics = paint.fontMetrics
        val halfWidth = paint.measureText(text) / 2f
        return PunctuationGlyphInkMetrics(-halfWidth, metrics.ascent, halfWidth, metrics.descent)
    }

    private fun fitPunctuationSizes(
        rect: Rect,
        periodText: String,
        commaText: String,
        requestedPeriodSize: Float,
        requestedCommaSize: Float
    ): Pair<Float, Float> {
        fun metrics(size: Float): Paint.FontMetrics = paint.apply { textSize = size }.fontMetrics
        val periodMetrics = metrics(requestedPeriodSize)
        val commaMetrics = metrics(requestedCommaSize)
        val requestedGap = rect.height() * 0.06f
        val totalHeight = (periodMetrics.descent - periodMetrics.ascent) +
            (commaMetrics.descent - commaMetrics.ascent) + requestedGap
        paint.textSize = requestedPeriodSize
        val periodWidth = paint.measureText(periodText)
        paint.textSize = requestedCommaSize
        val commaWidth = paint.measureText(commaText)
        val widthScale = (rect.width() * 0.82f /
            max(periodWidth, commaWidth).coerceAtLeast(1f)).coerceAtMost(1f)
        val heightScale = (rect.height() * 0.88f / totalHeight.coerceAtLeast(1f)).coerceAtMost(1f)
        val scale = min(widthScale, heightScale).coerceAtLeast(0.35f)
        return requestedPeriodSize * scale to requestedCommaSize * scale
    }

    private fun installStrokeCanvasHook(): Int {
        val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard")
            ?: return 0
        val method = clazz.declaredMethods.firstOrNull { candidate ->
            candidate.returnType == Void.TYPE && candidate.parameterTypes.contentEquals(arrayOf(Canvas::class.java)) &&
                (candidate.name == "onDraw" || candidate.name == "dispatchDraw")
        } ?: clazz.declaredMethods.firstOrNull { candidate ->
            candidate.returnType == Void.TYPE && candidate.parameterTypes.contentEquals(arrayOf(Canvas::class.java))
        } ?: return 0
        method.isAccessible = true
        method.hookAfter { param ->
            val canvas = param.args.getOrNull(0) as? Canvas
            val view = param.thisObject as? View
            if (canvas != null && view != null) drawStrokeLabels(canvas, view)
        }
        return 1
    }

    private fun installKeyboardCanvasHooks(): Int {
        val simpleNames = arrayOf(
            "S1ChineseT9Keyboard",
            "S2ChineseQwertyKeyboard",
            "S3EnglishQwertyKeyboard",
            "S4NumberKeyboard",
            "S5SymbolKeyboard",
            "S8DoublePinT9Keyboard",
            "S9DoublePinQwertyKeyboard",
            "S12EnglishNumberSymbolKeyboard",
            "S13ChineseNumberSymbolKeyboard",
            "S17WuBiQwertyKeyboard",
            "S26PureNumberKeyboard",
            "S27HandwriteFindWordT9Keyboard",
            "S28HandwriteFindWordT26Keyboard",
            "HandWriteKeyboard",
            "HandWriteFullScreenKeyboard",
            "ImeHandWriteKeyboardView"
        )
        var count = 0
        simpleNames.forEach { simpleName ->
            val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.$simpleName")
                ?: loadClassOrNull("com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.$simpleName")
                ?: return@forEach
            if (installKeyboardCanvasHook(clazz, null)) count++
        }
        return count
    }

    private fun installKeyboardCanvasHook(clazz: Class<*>, invalidateView: View?): Boolean {
        var current: Class<*>? = clazz
        var method: Method? = null
        while (current != null && current != View::class.java && method == null) {
            method = current.declaredMethods.firstOrNull { candidate ->
                candidate.returnType == Void.TYPE &&
                    candidate.parameterTypes.contentEquals(arrayOf(Canvas::class.java)) &&
                    (candidate.name == "onDraw" || candidate.name == "dispatchDraw")
            }
            current = current.superclass
        }
        method ?: return false
        if (!hookedKeyboardDrawMethods.add(method)) return true
        method.isAccessible = true
        method.hookBeforeAfter(
            before = { param ->
                val view = param.thisObject as? View ?: return@hookBeforeAfter
                if (!hasActiveLabelDrawingRuntimeWork()) return@hookBeforeAfter
                observeGeometryChanges(view)
            },
            after = { param ->
                val canvas = param.args.firstOrNull() as? Canvas
                val view = param.thisObject as? View
                if (canvas != null && view != null) drawKeyboardLabels(canvas, view)
            }
        )
        invalidateView?.postInvalidate()
        return true
    }

    private fun drawKeyboardLabels(canvas: Canvas, view: View) {
        val snapshot = activeLabelRuntimeSnapshot() ?: return
        val displayBlock = labelDisplayBlock(view)
        if (!displayBlock.externalDisplayEnabled) return
        observeGeometryChanges(view)
        val keys = when {
            view.javaClass.name.contains("S3EnglishQwertyKeyboard") ||
                view.javaClass.name.contains("EnglishQwerty") ->
                ENGLISH_QWERTY_KEYS
            view.javaClass.name.contains("QwertyKeyboard") ->
                CHINESE_QWERTY_KEYS
            view.javaClass.name.contains("T9Keyboard") ->
                T9_KEYS
            else -> emptyList()
        }
        keys.forEach { keyId ->
            stableKeyboardRect(view, keyId)?.let { rect ->
                // Down labels are owned by the per-key drawer. Drawing them again from the
                // keyboard root creates the visible duplicate/flicker the host does not have.
                drawUpLabelOverlay(canvas, view, keyId, rect, snapshot, displayBlock)
            }
        }
    }

    private fun drawStrokeLabels(canvas: Canvas, view: View) {
        val snapshot = activeLabelRuntimeSnapshot() ?: return
        val displayBlock = labelDisplayBlock(view)
        if (!displayBlock.externalDisplayEnabled) return
        observeGeometryChanges(view)
        val keys = arrayOf(
            "S7_key_1", "S7_key_2", "S7_key_3",
            "S7_key_4", "S7_key_5", "S7_key_star",
            "S7_key_symbol", "S7_key_comma", "S7_key_abc"
        )
        keys.filterNotNull().forEach { keyId ->
            // dispatchDraw's canvas is in this keyboard root's local coordinates. Never feed it
            // window/screen bounds: split screen and non-zero window origins would offset labels.
            LayoutKeyLocator.strokeKeyRect(view, keyId)?.let { rect ->
                drawLabelInRect(
                    canvas,
                    view,
                    keyId,
                    rect,
                    DownLabelOwnershipPolicy.RenderSource.StrokeRootLocalCanvas,
                    DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent,
                    snapshot,
                    displayBlock
                )
                drawUpLabelOverlay(canvas, view, keyId, rect, snapshot, displayBlock)
            }
        }
    }

    private fun drawLabel(canvas: Canvas, key: Any) {
        val snapshot = activeLabelRuntimeSnapshot() ?: return
        val liveView = invokeNoArg(key, "B") as? View
        if (liveView != null && isStableLiveKeyView(liveView)) {
            observedKeyViews[key] = liveView
            observeGeometryChanges(liveView)
        }
        val view = liveView ?: observedKeyViews[key]
        val rawKeyId = readKeyId(key)?.also { observedKeyIds[key] = it } ?: observedKeyIds[key] ?: return
        val keyId = normalizeKeyId(rawKeyId, view) ?: return
        val rect = readStableRect(key, view, keyId) ?: return
        if (rect.width() <= 0 || rect.height() <= 0) return
        if (keyId.startsWith("S7_") && view != null) return
        val displayBlock = labelDisplayBlock(view)
        if (snapshot.entry(keyId) == null || !displayBlock.externalDisplayEnabled) return
        // WeChat Input 3.5.2 evidence: S1 keys are floatType ImeButtons. KeyboardView.onDraw
        // invokes FloatDrawer.b(Canvas, ImeButton) once for each visible key, so the per-key
        // callback is the sole module owner for S1 down labels as well as QWERTY. The host-owned
        // floatText remains the upper hint; ownership never depends on text, colour or press state.
        if (DownLabelOwnershipPolicy.verifiedSource(keyId) == DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas) {
            drawLabelInRect(
                canvas,
                view,
                keyId,
                rect,
                DownLabelOwnershipPolicy.RenderSource.PerKeyLocalCanvas,
                DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent,
                snapshot,
                displayBlock
            )
        }
        drawUpLabelOverlay(canvas, view, keyId, rect, snapshot, displayBlock)
    }

    /**
     * Draw module-owned upper hints as an independent overlay after the host drawer. The host's
     * main glyph pass is never cancelled, translated, clipped, resized, or blanked. Host
     * floatText remains stable across key redraws; this overlay owns only module-custom secondary
     * text while Q/W/E and every other primary glyph remain untouched.
     */
    private fun drawUpLabelOverlay(
        canvas: Canvas,
        view: View?,
        keyId: String,
        rect: Rect,
        snapshot: LabelRuntimeSnapshot,
        displayBlock: LabelDisplayBlockSnapshot
    ) {
        val entry = snapshot.entry(keyId) ?: return
        // Text/symbol bindings are already rendered by the host from floatText. Drawing them here
        // again produced a second white glyph on Q/J and overlapped the real swipe symbol.
        // Only action labels or an explicit independent display-label override use this overlay.
        val density = hostResources(view).displayMetrics.density
        val imageConfig = entry.upImage?.toRendererConfig(density)
        if (imageConfig != null && SwipeImageRenderer.draw(
                canvas = canvas,
                view = view,
                context = view?.context ?: ActionConfig.getHookContext(),
                keyId = keyId,
                up = true,
                keyRect = rect,
                config = imageConfig,
                animatedAllowed = displayBlock.animatedImagesEnabled
            )
        ) return
        if (shouldSuppressForVoiceUi()) return
        if (!entry.shouldDrawUpText) return
        val text = entry.upText.orEmpty()
        if (text.isEmpty()) return
        paint.typeface = WeTypeResourceHooks.currentFontTypeface()
        val scaledDensity = hostResources(view).displayMetrics.scaledDensity
        val landscape = view?.resources?.configuration?.orientation == Configuration.ORIENTATION_LANDSCAPE
        val requestedSize = snapshot.textSizes.forKey(keyId) * scaledDensity
        val fittedSize = fitSingleLineTextSize(
            configuredPx = requestedSize,
            keyWidth = rect.width() * .82f,
            keyHeight = rect.height() * if (landscape) .30f else .36f,
            landscape = landscape,
            measureWidth = { size -> paint.apply { textSize = size }.measureText(text) },
            measureHeight = { size -> paint.apply { textSize = size }.fontMetrics.let { it.descent - it.ascent } }
        )
        paint.textSize = fittedSize
        paint.color = snapshot.colors.color(hostResources(view), up = true)
        val ink = textInkBounds(paint, text)
        // Up-swipe text owns the upper slot only. Down labels use a separate lower-slot placement;
        // never reuse that anchor or a host floatText will appear to move to the down-label row.
        val requestedX = entry.upOffsetX * density
        val requestedY = entry.upOffsetY * density
        val placement = placeUpLabelInkInsideKey(
            rect.left.toFloat(), rect.top.toFloat(), rect.right.toFloat(), rect.bottom.toFloat(),
            ink, requestedX, requestedY, landscape
        )
        val save = canvas.save()
        canvas.clipRect(rect)
        canvas.drawText(text, placement.drawX, placement.baseline, paint)
        canvas.restoreToCount(save)
    }

    private fun drawLabelInRect(
        canvas: Canvas,
        view: View?,
        keyId: String,
        rect: Rect,
        source: DownLabelOwnershipPolicy.RenderSource,
        hostSecondaryRole: DownLabelOwnershipPolicy.HostSecondaryRole,
        snapshot: LabelRuntimeSnapshot,
        displayBlock: LabelDisplayBlockSnapshot
    ): Boolean {
        val entry = snapshot.entry(keyId) ?: return false
        if (!DownLabelOwnershipPolicy.shouldOverlay(
                entry.hasModuleOwnedDown, source, hostSecondaryRole, keyId
            )) return false
        // During verified voice-to-text UI and its short teardown animation, the host owns the
        // keyboard redraw cadence. Suppress all module down-label paths before text/image lookup so
        // a pressed-key redraw cannot publish a half-restored label frame.
        if (shouldSuppressForVoiceUi()) return false
        val density = hostResources(view).displayMetrics.density
        val imageConfig = entry.downImage?.toRendererConfig(density)
        if (imageConfig != null && SwipeImageRenderer.draw(
                canvas = canvas,
                view = view,
                context = view?.context ?: ActionConfig.getHookContext(),
                keyId = keyId,
                up = false,
                keyRect = rect,
                config = imageConfig,
                animatedAllowed = displayBlock.animatedImagesEnabled
            )
        ) return true
        val label = entry.downText ?: return false
        // Typeface is runtime configuration, not construction-time state. Rebind it before every
        // measure/draw pass so hot reload, IME recreation and a new orientation/layout generation
        // all use the same real FontMetrics as the host/module font currently selected.
        paint.typeface = WeTypeResourceHooks.currentFontTypeface()
        val scaledDensity = hostResources(view).displayMetrics.scaledDensity
        val configuredSize = snapshot.textSizes.forKey(keyId) * scaledDensity
        val landscape = view?.resources?.configuration?.orientation == Configuration.ORIENTATION_LANDSCAPE
        paint.color = snapshot.colors.color(hostResources(view), up = false)
        val textSize = referenceDownLabelTextSize(
            configuredPx = configuredSize,
            keyWidth = rect.width().toFloat(),
            keyHeight = rect.height().toFloat(),
            label = label,
            landscape = landscape,
            scaledDensity = scaledDensity
        )
        paint.textSize = textSize
        val requestedX = entry.downOffsetX * density
        val requestedY = entry.downOffsetY * density
        val ink = textInkBounds(paint, label)
        val placement = placeDownLabelInkInsideKey(
            rect.left.toFloat(), rect.top.toFloat(), rect.right.toFloat(), rect.bottom.toFloat(),
            ink,
            requestedX,
            requestedY
        )
        val x = placement.drawX
        val y = placement.baseline
        val save = canvas.save()
        val clipPad = (2 * density).toInt()
        canvas.clipRect(rect.left - clipPad, rect.top - clipPad, rect.right + clipPad, rect.bottom + clipPad)
        canvas.drawText(label, x, y, paint)
        canvas.restoreToCount(save)
        return true
    }

    private fun referenceDownLabelTextSize(
        configuredPx: Float,
        keyWidth: Float,
        keyHeight: Float,
        label: String,
        landscape: Boolean,
        scaledDensity: Float
    ): Float {
        val keyBasedSize = keyHeight * 0.145f
        val referenceSize = max(5.4f * scaledDensity, min(7.8f * scaledDensity, keyBasedSize))
        val baseSize = min(configuredPx, referenceSize)
        val lengthScale = when {
            label.length >= 4 -> 0.78f
            label.length == 3 -> 0.88f
            else -> 1f
        }
        val requested = baseSize * lengthScale
        return fitSingleLineTextSize(
            configuredPx = requested,
            keyWidth = keyWidth,
            keyHeight = keyHeight,
            landscape = landscape,
            measureWidth = { size -> paint.apply { this.textSize = size }.measureText(label) },
            measureHeight = { size ->
                paint.apply { this.textSize = size }.fontMetrics.let { it.descent - it.ascent }
            }
        )
    }

    private fun observeGeometryChanges(view: View) {
        if (!observedKeyboardViews.add(view)) return
        view.addOnLayoutChangeListener { changed, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if ((left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom) &&
                isKeyboardGeometryRoot(changed)
            ) {
                clearStableRectsForView(changed)
                changed.postInvalidateOnAnimation()
            }
        }
        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.postInvalidateOnAnimation()
            }
            override fun onViewDetachedFromWindow(v: View) {
                observedKeyboardViews.remove(v)
                clearStableRectsForView(v)
                v.removeOnAttachStateChangeListener(this)
            }
        })
    }

    private fun configuredTextSize(keyId: String): Int {
        val fallback = ActionConfig.getIntForHook(
            ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE,
            ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
        )
        val key = when {
            keyId.startsWith("S1_") -> ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9
            keyId.startsWith("S7_") -> ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_STROKE
            keyId.startsWith("S2_") || keyId.startsWith("S3_") || keyId.startsWith("S9_") || keyId.startsWith("S17_") -> ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY
            else -> ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_SPECIAL
        }
        return ActionConfig.getIntForHook(key, fallback)
    }

    private fun labelColor(view: View?, up: Boolean): Int {
        val resources = hostResources(view)
        val mode = resources.configuration.uiMode
        val dark = mode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val directionKey = when {
            up && dark -> ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK
            up -> ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT
            dark -> ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK
            else -> ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT
        }
        val fallbackKey = if (dark) ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK else ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT
        val defaultColor = if (dark) Color.WHITE else 0xD2181C22.toInt()
        val fallback = resolveLabelColorPreference(
            resources,
            fallbackKey,
            if (dark) ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK else ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT,
            defaultColor
        )
        return resolveLabelColorPreference(resources, directionKey, null, fallback)
    }

    private fun resolveLabelColorPreference(
        resources: Resources,
        key: String,
        defaultValue: String?,
        fallbackColor: Int
    ): Int {
        val value = ActionConfig.getStringForHook(key, defaultValue)
        val parsedValue = runCatching { value?.let(Color::parseColor) }.getOrNull()
        val fixed = DynamicColorExpression.resolveResources(
            resources,
            value,
            parsedValue ?: fallbackColor
        )
        val expression = runCatching {
            ActionConfig.effectiveHookPrefs()
                ?.getString(DynamicColorExpression.expressionKey(key), null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
        return DynamicColorExpression.resolveResources(resources, expression, fixed)
    }

    private fun hostResources(view: View?): Resources =
        view?.resources ?: Resources.getSystem()

    private fun labelDisplayBlock(view: View?): LabelDisplayBlockSnapshot {
        view ?: return LabelDisplayBlockSnapshot(
            parent = null,
            rootIdentity = 0,
            shown = true,
            visibility = View.VISIBLE,
            externalDisplayEnabled = true,
            animatedImagesEnabled = false
        )
        val parent = view.parent
        val rootIdentity = System.identityHashCode(view.rootView)
        val shown = view.isShown
        val visibility = view.visibility
        synchronized(displayBlockCache) {
            displayBlockCache[view]?.let { cached ->
                if (cached.matches(parent, rootIdentity, shown, visibility)) return cached
            }
        }
        val decision = SwipeRuntimePolicy.decide(
            keyId = null,
            view = view,
            moduleActive = ModernActionSettings.isModuleActivated(),
            keyboardVisible = shown
        )
        val snapshot = LabelDisplayBlockSnapshot(
            parent = parent,
            rootIdentity = rootIdentity,
            shown = shown,
            visibility = visibility,
            externalDisplayEnabled = decision.externalDisplayEnabled,
            animatedImagesEnabled = decision.animatedImagesEnabled
        )
        synchronized(displayBlockCache) {
            displayBlockCache[view] = snapshot
        }
        return snapshot
    }

    private fun isKeyboardGeometryRoot(view: View): Boolean =
        view is android.view.ViewGroup &&
            view.javaClass.simpleName.contains("Keyboard", ignoreCase = true)

    private fun textInkBounds(targetPaint: Paint, text: String): LabelInkBounds {
        val cacheKey =
            "${WeTypeResourceHooks.currentFontTypefaceGeneration()}:" +
                "${targetPaint.typeface?.hashCode() ?: 0}:" +
                "${java.lang.Float.floatToIntBits(targetPaint.textSize)}:$text"
        labelInkCache[cacheKey]?.let { return it }
        val bounds = Rect()
        targetPaint.getTextBounds(text, 0, text.length, bounds)
        if (!bounds.isEmpty) {
            return LabelInkBounds(
                bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat()
            ).also { rememberLabelInk(cacheKey, it) }
        }
        val path = Path()
        targetPaint.getTextPath(text, 0, text.length, 0f, 0f, path)
        val pathBounds = RectF()
        path.computeBounds(pathBounds, true)
        if (!pathBounds.isEmpty) {
            return LabelInkBounds(pathBounds.left, pathBounds.top, pathBounds.right, pathBounds.bottom)
                .also { rememberLabelInk(cacheKey, it) }
        }
        val metrics = targetPaint.fontMetrics
        val width = targetPaint.measureText(text)
        return LabelInkBounds(-width / 2f, metrics.ascent, width / 2f, metrics.descent)
            .also { rememberLabelInk(cacheKey, it) }
    }

    private fun rememberLabelInk(cacheKey: String, ink: LabelInkBounds) {
        if (labelInkCache.size > 512) labelInkCache.clear()
        labelInkCache[cacheKey] = ink
    }

    private fun readKeyId(key: Any): String? {
        (invokeNoArg(key, "K") as? String)?.let { if (isKeyId(it)) return it }
        val classKey = key.javaClass.name
        fallbackKeyIdMethodCache[classKey]?.let { method ->
            val cachedValue = runCatching { method.invoke(key) as? String }.getOrNull()
            if (isKeyId(cachedValue)) return cachedValue
            fallbackKeyIdMethodCache.remove(classKey)
        }
        if (classKey in missingFallbackKeyIdMethods) return null
        key.javaClass.methods.firstNotNullOfOrNull { method ->
            if (Modifier.isStatic(method.modifiers) || method.parameterTypes.isNotEmpty() ||
                method.returnType != String::class.java
            ) return@firstNotNullOfOrNull null
            val value = runCatching { method.isAccessible = true; method.invoke(key) as? String }.getOrNull()
            if (isKeyId(value)) method to value else null
        }?.let { (method, value) ->
            fallbackKeyIdMethodCache[classKey] = method
            return value
        }
        missingFallbackKeyIdMethods.add(classKey)
        return null
    }

    private fun readStableRect(key: Any, view: View?, keyId: String): Rect? {
        val rawRect = readRawRect(key)?.takeIf { it.width() > 0 && it.height() > 0 }?.let(::Rect)
        view ?: return rawRect
        val signature = keyboardGeometrySignature(view)
        synchronized(stableKeyRects) {
            val byKey = stableKeyRects.getOrPut(view) { LinkedHashMap() }
            val cached = byKey[keyId]
            if (rawRect != null) {
                if (cached != null &&
                    cached.signature == signature &&
                    shouldPreserveCachedRect(cached.rect, rawRect, view)
                ) {
                    return Rect(cached.rect)
                }
                if (byKey.size > 128) byKey.clear()
                byKey[keyId] = StableKeyRect(signature, Rect(rawRect))
                return Rect(rawRect)
            }
            if (cached != null && cached.signature == signature) {
                return Rect(cached.rect)
            }
            return null
        }
    }

    private fun isStableLiveKeyView(view: View): Boolean =
        view.isAttachedToWindow && view.isShown && view.width > 0 && view.height > 0

    private fun shouldPreserveCachedRect(cached: Rect, raw: Rect, view: View): Boolean {
        val cachedArea = max(1, cached.width() * cached.height())
        val rawArea = max(1, raw.width() * raw.height())
        val areaRatio = rawArea.toFloat() / cachedArea.toFloat()
        if (view.isPressed && areaRatio < 0.98f) return true
        if (areaRatio < 0.62f) return true
        val dx = abs(raw.centerX() - cached.centerX())
        val dy = abs(raw.centerY() - cached.centerY())
        val driftTolerance = max(14, max(cached.width(), cached.height()) / 3)
        return areaRatio < 0.86f && (dx > driftTolerance || dy > driftTolerance)
    }

    private fun stableKeyboardRect(view: View, keyId: String): Rect? {
        val signature = keyboardGeometrySignature(view)
        synchronized(stableKeyRects) {
            val byKey = stableKeyRects.getOrPut(view) { LinkedHashMap() }
            val cached = byKey[keyId]
            if (cached != null && cached.signature == signature) {
                return Rect(cached.rect)
            }
        }
        val rawRect = LayoutKeyLocator.keyRect(view, keyId)
            ?.takeIf { it.width() > 0 && it.height() > 0 }
            ?.let(::Rect)
            ?: return null
        synchronized(stableKeyRects) {
            val byKey = stableKeyRects.getOrPut(view) { LinkedHashMap() }
            if (byKey.size > 128) byKey.clear()
            byKey[keyId] = StableKeyRect(signature, Rect(rawRect))
        }
        return rawRect
    }

    private fun keyboardGeometrySignature(view: View): KeyboardGeometrySignature {
        val orientation = view.resources.configuration.orientation
        val root = view.rootView
        val childCount = (view as? android.view.ViewGroup)?.childCount ?: -1
        val rootIdentity = System.identityHashCode(root)
        synchronized(geometrySignatures) {
            geometrySignatures[view]?.let { cached ->
                if (cached.matches(view, orientation, childCount, rootIdentity)) return cached
            }
            return KeyboardGeometrySignature(
                className = view.javaClass.name,
                width = view.width,
                height = view.height,
                measuredWidth = view.measuredWidth,
                measuredHeight = view.measuredHeight,
                orientation = orientation,
                childCount = childCount,
                rootIdentity = rootIdentity
            ).also { geometrySignatures[view] = it }
        }
    }

    private fun clearStableKeyRects() {
        synchronized(stableKeyRects) {
            stableKeyRects.clear()
        }
        synchronized(geometrySignatures) {
            geometrySignatures.clear()
        }
    }

    private fun clearStableRectsForView(view: View) {
        synchronized(stableKeyRects) {
            stableKeyRects.remove(view)
        }
        synchronized(geometrySignatures) {
            geometrySignatures.remove(view)
        }
    }

    private fun readRawRect(key: Any): Rect? {
        (invokeNoArg(key, "t") as? Rect)?.let { return it }
        val classKey = key.javaClass.name
        rawRectMethodCache[classKey]?.let { method ->
            return runCatching { method.invoke(key) as? Rect }.getOrNull()
        }
        if (classKey in missingRawRectMethods) return null
        val method = key.javaClass.methods.firstOrNull {
            !Modifier.isStatic(it.modifiers) && it.parameterTypes.isEmpty() && it.returnType == Rect::class.java
        } ?: run {
            missingRawRectMethods.add(classKey)
            return null
        }
        method.isAccessible = true
        rawRectMethodCache[classKey] = method
        return runCatching { method.invoke(key) as? Rect }.getOrNull()
    }

    private fun readCachedButtonCanvas(drawer: Any, classKey: String): Canvas? {
        buttonCanvasMethodCache[classKey]?.let { method ->
            return runCatching { method.invoke(drawer) as? Canvas }.getOrNull()
        }
        buttonCanvasFieldCache[classKey]?.let { field ->
            return runCatching { field.get(drawer) as? Canvas }.getOrNull()
        }
        return null
    }

    private fun readButtonDrawerCanvas(drawer: Any?): Canvas? {
        drawer ?: return null
        val classKey = drawer.javaClass.name
        readCachedButtonCanvas(drawer, classKey)?.let { return it }
        if (classKey in missingButtonCanvasAccessors) return null
        drawer.javaClass.methods.firstOrNull {
            !Modifier.isStatic(it.modifiers) && it.parameterTypes.isEmpty() && it.returnType == Canvas::class.java
        }?.let { method ->
            method.isAccessible = true
            buttonCanvasMethodCache[classKey] = method
            runCatching { method.isAccessible = true; method.invoke(drawer) as? Canvas }.getOrNull()
                ?.let { return it }
            return null
        }
        var current: Class<*>? = drawer.javaClass
        while (current != null && current != Any::class.java) {
            current.declaredFields.firstOrNull {
                !Modifier.isStatic(it.modifiers) && Canvas::class.java.isAssignableFrom(it.type)
            }?.let { field ->
                field.isAccessible = true
                buttonCanvasFieldCache[classKey] = field
                return runCatching { field.isAccessible = true; field.get(drawer) as? Canvas }.getOrNull()
            }
            current = current.superclass
        }
        missingButtonCanvasAccessors.add(classKey)
        return null
    }

    private fun normalizeKeyId(keyId: String?, keyboard: View? = null): String? =
        if (keyboard != null) LayoutKeyLocator.normalizeKeyForKeyboard(keyboard, keyId) ?: keyId else keyId

    private fun isKeyId(value: String?): Boolean =
        value != null && value.startsWith("S") && value.contains("_key_")

    private fun invokeNoArg(receiver: Any, name: String): Any? {
        val clazz = receiver.javaClass
        val cacheKey = "${clazz.name}#$name"
        val method: Method = noArgMethodCache[cacheKey] ?: run {
            if (cacheKey in missingNoArgMethods) return null
            val resolved = resolveNoArgMethod(clazz, name) ?: run {
                missingNoArgMethods.add(cacheKey)
                return null
            }
            noArgMethodCache[cacheKey] = resolved
            resolved
        }
        return runCatching { method.isAccessible = true; method.invoke(receiver) }.getOrNull()
    }

    private fun resolveNoArgMethod(clazz: Class<*>, name: String): Method? {
        clazz.methods.firstOrNull { it.name == name && it.parameterTypes.isEmpty() }?.let { return it }
        var current: Class<*>? = clazz
        while (current != null && current != Any::class.java) {
            current.declaredMethods.firstOrNull { it.name == name && it.parameterTypes.isEmpty() }?.let {
                it.isAccessible = true
                return it
            }
            current = current.superclass
        }
        return null
    }

    private val CHINESE_QWERTY_KEYS = ('a'..'z').map { "S2_key_$it" }
    private val ENGLISH_QWERTY_KEYS = ('a'..'z').map { "S3_key_$it" }
    private val T9_KEYS = (1..9).map { "S1_key_$it" }
}

private data class StableKeyRect(val signature: KeyboardGeometrySignature, val rect: Rect)

private data class KeyboardGeometrySignature(
    val className: String,
    val width: Int,
    val height: Int,
    val measuredWidth: Int,
    val measuredHeight: Int,
    val orientation: Int,
    val childCount: Int,
    val rootIdentity: Int
) {
    fun matches(view: View, orientation: Int, childCount: Int, rootIdentity: Int): Boolean =
        className == view.javaClass.name &&
            width == view.width &&
            height == view.height &&
            measuredWidth == view.measuredWidth &&
            measuredHeight == view.measuredHeight &&
            this.orientation == orientation &&
            this.childCount == childCount &&
            this.rootIdentity == rootIdentity
}

private data class LabelRuntimeSnapshot(
    val enabled: Boolean,
    val textSizes: LabelTextSizes = LabelTextSizes(),
    val colors: LabelColorSnapshot = LabelColorSnapshot.capture(),
    val entries: Map<String, KeyLabelRenderEntry> = emptyMap()
) {
    fun entry(keyId: String): KeyLabelRenderEntry? =
        entries[keyId] ?: normalizedLabelEntryKey(keyId)?.let(entries::get)
}

private data class LabelTextSizes(
    val qwerty: Int = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE,
    val t9: Int = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE,
    val stroke: Int = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE,
    val special: Int = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE,
    val fallback: Int = ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE
) {
    fun forKey(keyId: String): Int = when {
        keyId.startsWith("S1_") -> t9
        keyId.startsWith("S7_") -> stroke
        keyId.startsWith("S2_") ||
            keyId.startsWith("S3_") ||
            keyId.startsWith("S9_") ||
            keyId.startsWith("S17_") -> qwerty
        else -> special
    }.takeIf { it > 0 } ?: fallback
}

private data class LabelColorSnapshot(
    val fallbackLight: LabelColorPreference,
    val fallbackDark: LabelColorPreference,
    val upLight: LabelColorPreference,
    val upDark: LabelColorPreference,
    val downLight: LabelColorPreference,
    val downDark: LabelColorPreference
) {
    fun color(resources: Resources, up: Boolean): Int {
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val hostDefault = if (dark) Color.WHITE else 0xD2181C22.toInt()
        val fallback = (if (dark) fallbackDark else fallbackLight).resolve(resources, hostDefault)
        return when {
            up && dark -> upDark
            up -> upLight
            dark -> downDark
            else -> downLight
        }.resolve(resources, fallback)
    }

    companion object {
        fun capture(): LabelColorSnapshot = LabelColorSnapshot(
            fallbackLight = LabelColorPreference.capture(
                ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT,
                ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT
            ),
            fallbackDark = LabelColorPreference.capture(
                ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK,
                ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK
            ),
            upLight = LabelColorPreference.capture(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_LIGHT, null),
            upDark = LabelColorPreference.capture(ActionConfig.KEY_UP_SWIPE_LABEL_COLOR_DARK, null),
            downLight = LabelColorPreference.capture(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT, null),
            downDark = LabelColorPreference.capture(ActionConfig.KEY_DOWN_SWIPE_LABEL_COLOR_DARK, null)
        )
    }
}

private data class LabelColorPreference(
    val value: String?,
    val expression: String?
) {
    fun resolve(resources: Resources, fallback: Int): Int {
        val parsed = runCatching { value?.let(Color::parseColor) }.getOrNull()
        val fixed = DynamicColorExpression.resolveResources(resources, value, parsed ?: fallback)
        return DynamicColorExpression.resolveResources(resources, expression, fixed)
    }

    companion object {
        fun capture(key: String, defaultValue: String?): LabelColorPreference {
            val value = ActionConfig.getStringForHook(key, defaultValue)
            val expression = runCatching {
                ActionConfig.effectiveHookPrefs()
                    ?.getString(DynamicColorExpression.expressionKey(key), null)
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
            return LabelColorPreference(value, expression)
        }
    }
}

private data class KeyLabelRenderEntry(
    val keyId: String,
    val upText: String?,
    val downText: String?,
    val upImage: SwipeImageSpec?,
    val downImage: SwipeImageSpec?,
    val shouldDrawUpText: Boolean,
    val hasModuleOwnedDown: Boolean,
    val upOffsetX: Int,
    val upOffsetY: Int,
    val downOffsetX: Int,
    val downOffsetY: Int
) {
    val hasAnyVisualWork: Boolean
        get() = upImage != null ||
            downImage != null ||
            shouldDrawUpText ||
            hasModuleOwnedDown
}

private data class DirectionalLabelEntry(
    val text: String?,
    val image: SwipeImageSpec?,
    val shouldDrawText: Boolean
)

private data class SwipeImageSpec(
    val path: String,
    val type: String,
    val sizePercent: Int,
    val offsetXDp: Int,
    val offsetYDp: Int
) {
    fun toRendererConfig(density: Float): SwipeImageRenderer.Config =
        SwipeImageRenderer.Config(
            path = path,
            type = type,
            sizePercent = sizePercent.coerceIn(1, 100),
            offsetXPx = offsetXDp * density,
            offsetYPx = offsetYDp * density
        )
}

private data class LabelDisplayBlockSnapshot(
    val parent: ViewParent?,
    val rootIdentity: Int,
    val shown: Boolean,
    val visibility: Int,
    val externalDisplayEnabled: Boolean,
    val animatedImagesEnabled: Boolean
) {
    fun matches(parent: ViewParent?, rootIdentity: Int, shown: Boolean, visibility: Int): Boolean =
        this.parent === parent &&
            this.rootIdentity == rootIdentity &&
            this.shown == shown &&
            this.visibility == visibility
}

private fun normalizedLabelEntryKey(keyId: String?): String? {
    keyId ?: return null
    return when {
        keyId.equals("S1_recycleview", ignoreCase = true) -> "S1_recycleview"
        keyId.equals("S7_key_7", ignoreCase = true) -> "S7_key_symbol"
        keyId.equals("S7_key_6", ignoreCase = true) -> "S7_key_star"
        keyId.equals("S7_key_8", ignoreCase = true) -> "S7_key_comma"
        keyId.startsWith("S9_key_") -> keyId.replaceFirst("S9_key_", "S2_key_")
        keyId.startsWith("S17_key_") -> keyId.replaceFirst("S17_key_", "S2_key_")
        else -> null
    }
}
