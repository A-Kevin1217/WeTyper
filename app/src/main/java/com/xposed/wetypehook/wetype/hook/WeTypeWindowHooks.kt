package com.xposed.wetypehook.wetype.hook

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.view.RoundedCorner
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.Window
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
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
import java.util.WeakHashMap

private const val WETYPE_BLUR_APPLY_MAX_RETRY = 6
private const val WETYPE_BACKGROUND_SETTLE_RETRY = 1
private const val WETYPE_COLLAPSED_IME_HEIGHT_THRESHOLD_PX = 2
private const val WETYPE_HARDWARE_VIEW_CLASS_PREFIX = "com.tencent.wetype.plugin.hld.hardware."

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
    "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingCustomToolbarView",
    "com.tencent.wetype.plugin.hld.view.settingkeyboard.S10SettingKeyboardTypeView"
)

private val WETYPE_PANEL_BACKGROUND_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.ai.CommonTipView",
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

private val WETYPE_CANDIDATE_VIEW_CLASSES = setOf(
    "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
)

internal object WeTypeWindowHooks {
    private val mainHandler = Handler(Looper.getMainLooper())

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
        var hardwareViewIds: IntArray? = null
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

        fun backgroundTop(): Int {
            val contentTop = listOf(candidatesFrame, inputFrame, inputView)
                .filter { snapshot -> snapshot?.hasVisibleHeight() == true }
                .mapNotNull { snapshot ->
                    val resolved = snapshot ?: return@mapNotNull null
                    resolved.locationY.takeIf { it > 0 } ?: resolved.top.takeIf { it > 0 }
                }
                .minOrNull()
            return contentTop ?: 0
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
    private var currentInputMethodService: Any? = null

    private val panelSurfaceBackgrounds = WeakHashMap<View, Drawable?>()
    private val panelSurfaceBackgroundGuard = object : ThreadLocal<Boolean>() {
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

            if (snapshot.isLayoutReady()) {
                applyBackgroundCarrier(inputMethodService, window, decorView, context, state, snapshot)
                scheduleBackgroundSettle(inputMethodService, token, WETYPE_BACKGROUND_SETTLE_RETRY)
                return
            }

            if (attempt >= WETYPE_BLUR_APPLY_MAX_RETRY) return
            decorView.post { applyWindowBlurWhenReady(inputMethodService, token, attempt + 1) }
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

            decorView.post {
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
                    if (!snapshot.isLayoutReady()) {
                        scheduleBackgroundSettle(inputMethodService, token, remaining - 1)
                        return@runCatching
                    }
                    applyBackgroundCarrier(inputMethodService, latestWindow, latestDecorView, context, latestState, snapshot)
                    scheduleBackgroundSettle(inputMethodService, token, remaining - 1)
                }.onFailure {
                    Log.i("Failed: Settle WeType background carrier")
                    Log.i(it)
                }
            }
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
        val decorHeight = snapshot.decorView?.height ?: decorGroup.height
        val backgroundTop = snapshot.backgroundTop().coerceIn(0, decorHeight)
        val backgroundHeight = (decorHeight - backgroundTop).coerceAtLeast(0)
        val carrier = ensureBackgroundCarrier(context, decorGroup, state, inputMethodService)
        val layoutParams = (carrier.layoutParams as? FrameLayout.LayoutParams)
            ?: FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, backgroundHeight)
        layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
        layoutParams.height = backgroundHeight
        layoutParams.topMargin = backgroundTop
        carrier.layoutParams = layoutParams

        val cornerRadii = resolveCornerRadii(decorView, context, state)
        if (backgroundHeight < cornerRadii.maxRadius()) {
            hideBackgroundCarrier(state)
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
                if (snapshot.isLayoutReady()) {
                    applyBackgroundCarrier(ims, window, decorView, context, state, snapshot)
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
        if (collapsedByInsets) return true

        val inputView = runCatching { inputMethodService.invokeMethodAs<View>("getInputView") }.getOrNull()
        if (inputView != null && containsWeTypeHardwareView(inputView, state)) return true
        return containsWeTypeHardwareView(decorView, state)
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

    private fun removeBackgroundCarrier(state: WeTypeWindowState) {
        val carrier = state.backgroundCarrier ?: return
        (carrier.parent as? ViewGroup)?.removeView(carrier)
        state.backgroundCarrier = null
        state.inputMethodService = null
    }

    private fun createBackgroundDrawable(targetView: View, context: Context, cornerRadii: WeTypeCornerRadii): Drawable {
        val color = WeTypeSettings.getCurrentBackgroundColorXposed(context)
        val blurRadius = WeTypeSettings.getBlurRadiusXposed(context)
        val edgeHighlightEnabled = WeTypeSettings.isEdgeHighlightEnabledXposed(context)
        val edgeHighlightIntensity = WeTypeSettings.getEdgeHighlightIntensityXposed(context)
        val tintDrawable = createTintDrawable(color, cornerRadii)
        val blurDrawable = createInternalBackgroundBlurDrawable(targetView, blurRadius, cornerRadii)
        val layers = buildList {
            blurDrawable?.also(::add)
            add(tintDrawable)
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
        return if (layers.size == 1) layers.first() else android.graphics.drawable.LayerDrawable(layers.toTypedArray())
    }

    private fun createInternalBackgroundBlurDrawable(targetView: View, blurRadius: Int, cornerRadii: WeTypeCornerRadii): Drawable? {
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

    private fun createTintDrawable(color: Int, cornerRadii: WeTypeCornerRadii): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        this.cornerRadii = cornerRadii.toArray()
        setColor(color)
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
            Log.i("Success: Hook WeType panel hide")
        }.onFailure {
            Log.i("Failed: Hook WeType panel hide")
            Log.i(it)
        }
    }

    private fun hookPanelSurfaceBackgroundSetters() {
        runCatching {
            View::class.java.getMethod("setBackground", Drawable::class.java)
                .hookBefore { param -> clearPanelSurfaceDrawableBackground(param) }
        }
        runCatching {
            View::class.java.getMethod("setBackgroundDrawable", Drawable::class.java)
                .hookBefore { param -> clearPanelSurfaceDrawableBackground(param) }
        }
        runCatching {
            View::class.java.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
                .hookBefore { param -> clearPanelSurfaceColorBackground(param) }
        }
    }

    private fun clearPanelSurfaceDrawableBackground(param: XC_MethodHook.MethodHookParam) {
        if (panelSurfaceBackgroundGuard.get() == true) return
        if (!panelHideEnabled || !panelHideActive) return
        val view = param.thisObject as? View ?: return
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
        val isOverlay = isPanelOverlayView(view, className)
        val isKeyboardContainer = isWeTypeKeyboardContainer(view, className)
        if (isOverlay && view.visibility == View.VISIBLE) {
            if (!panelHideActive) {
                panelHideActive = true
                panelRootView = view.rootView
                activePanelClassName = className
                refreshPanelWindowSurface(view)
                hidePanelBackgroundViewsNowAndLater(view)
            }
            return
        }

        if (panelHideActive && isPanelSurfaceBackgroundView(view, className)) {
            clearPanelSurfaceBackgrounds(view)
        }

        if (!isKeyboardContainer) return
        if (panelHideActive && !isOverlay) {
            panelHideActive = false
            restorePanelBackgroundViews(view.rootView ?: panelRootView)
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
        val isOverlay = isPanelOverlayView(view, className)
        val isBackground = isPanelBackgroundView(view, className)
        if (isOverlay && view.visibility == View.VISIBLE) {
            if (!panelHideActive) {
                panelHideActive = true
                panelRootView = view.rootView
                activePanelClassName = className
                refreshPanelWindowSurface(view)
                hidePanelBackgroundViewsNowAndLater(view)
            }
            return
        }

        if (panelHideActive &&
            isBackground &&
            view.visibility == View.VISIBLE
        ) {
            panelHideActive = false
            restorePanelBackgroundViews(view.rootView ?: panelRootView)
        }
    }

    private fun handlePanelVisibilityHidden(view: View) {
        val className = view.javaClass.name
        if (!panelHideActive || !isPanelOverlayView(view, className)) return
        scheduleRestoreIfNoPanelOverlay(view.rootView ?: panelRootView ?: view)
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
        clearPanelSurfaceBackgrounds(source)
        val targets = collectPanelBackgroundViews(root)
        targets.forEach { view ->
            view.alpha = 0f
        }
    }

    private fun restorePanelBackgroundViews(rootCandidate: View?) {
        val root = rootCandidate ?: panelRootView ?: return
        val targets = collectPanelBackgroundViews(root)
        targets.forEach { view ->
            view.alpha = 1f
        }
        restorePanelSurfaceBackgrounds()
        panelRootView = null
        activePanelClassName = null
        panelHideActive = false
        currentInputMethodService?.let { scheduleWindowBlur(it) }
    }

    private fun clearPanelSurfaceBackgrounds(view: View) {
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
            (!isSettingPanelClass(activePanelClassName) ||
                className !in WETYPE_CANDIDATE_VIEW_CLASSES)
        ) {
            result.add(view)
        }

        val group = view as? ViewGroup ?: return
        for (index in 0 until group.childCount) {
            collectPanelBackgroundViews(group.getChildAt(index), result)
        }
    }

    private fun isWeTypeKeyboardContainer(view: View, className: String): Boolean {
        return className.startsWith("com.tencent.wetype.plugin.hld") &&
            view is ViewGroup &&
            className.contains("Keyboard") &&
            !isPanelOverlayView(view, className)
    }

    private fun isPanelOverlayView(view: View, className: String): Boolean {
        return className in WETYPE_PANEL_OVERLAY_CLASSES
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
        return className in WETYPE_EMOJI_PANEL_CLASSES ||
            className.startsWith("com.tencent.wetype.plugin.hld.emoji.") ||
            className.contains("Emoji")
    }

    private fun isSettingPanelClass(className: String?): Boolean {
        className ?: return false
        return className in WETYPE_SETTING_PANEL_CLASSES ||
            className.contains(".settingkeyboard.")
    }

    private fun schedulePanelOverlayValidation(inputMethodService: Any) {
        val root = resolveRootView(inputMethodService) ?: panelRootView ?: return
        root.postDelayed({ restorePanelBackgroundViewsIfNoPanelOverlay(root) }, 120L)
    }

    private fun scheduleRestoreIfNoPanelOverlay(root: View) {
        root.postDelayed({ restorePanelBackgroundViewsIfNoPanelOverlay(root) }, 32L)
    }

    private fun restorePanelBackgroundViewsIfNoPanelOverlay(root: View) {
        if (!panelHideActive) return
        if (!containsVisiblePanelOverlay(root)) {
            restorePanelBackgroundViews(root)
        }
    }

    private fun containsVisiblePanelOverlay(view: View?): Boolean {
        view ?: return false
        if (isPanelOverlayView(view, view.javaClass.name) && view.visibility == View.VISIBLE) {
            return true
        }
        val group = view as? ViewGroup ?: return false
        for (index in 0 until group.childCount) {
            if (containsVisiblePanelOverlay(group.getChildAt(index))) return true
        }
        return false
    }

    private fun resolveRootView(inputMethodService: Any): View? {
        return runCatching {
            val softInputWindow = inputMethodService.invokeMethodAs<Any>("getWindow") ?: return@runCatching null
            val window = softInputWindow.invokeMethodAs<Window>("getWindow") ?: return@runCatching null
            window.decorView.rootView ?: window.decorView
        }.getOrNull()
    }
}
