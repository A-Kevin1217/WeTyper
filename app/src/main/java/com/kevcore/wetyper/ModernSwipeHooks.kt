package com.kevcore.wetyper

import android.inputmethodservice.InputMethodService
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.inputmethod.InputConnection
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.findMethodInHierarchy
import com.xposed.wetypehook.xposed.hookBeforeAfter
import com.xposed.wetypehook.xposed.loadClassOrNull
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ModernSwipeHooks {
    private const val WETYPE_SERVICE = "com.tencent.wetype.plugin.hld.WxHldService"
    private val PANEL_ACTIONS = setOf(
        "clipboard",
        "commonphrase",
        "emojipanel",
        "symbolpanel",
        "numberpanel"
    )

    private val touchStates = Collections.synchronizedMap(WeakHashMap<View, TouchState>())
    private val cancelingViews = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<View, Boolean>())
    )
    private val layoutObservedRoots = Collections.synchronizedSet(
        Collections.newSetFromMap(WeakHashMap<View, Boolean>())
    )
    private val keyboardLayoutSignatures = Collections.synchronizedMap(WeakHashMap<View, String>())
    private val compatibleMethods = ConcurrentHashMap<String, Method>()
    private val missingCompatibleMethods = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var installed = false

    @Volatile
    private var clickHapticHookInstalled = false

    private val installing = AtomicBoolean(false)

    @Volatile
    private var imeService: InputMethodService? = null

    @Volatile
    private var keyboardTouchClasses: List<Class<*>> = emptyList()

    @Volatile
    private var touchEntryDecision: HostKeyboardTouchEntryPolicy.Decision =
        HostKeyboardTouchEntryPolicy.Decision(false, emptyList(), null, ambiguous = false, reason = "unresolved")

    @Volatile
    private var lastDownKeyId: String? = null

    @Volatile
    private var lastDownKeyUptimeMs = 0L

    @Volatile
    private var lastActionTimeMs = 0L

    fun bindImeService(service: InputMethodService?) {
        imeService = service
        if (service != null) {
            ActionConfig.bindHookContext(service)
        }
        ModernPanelHooks.bindImeService(service)
    }

    fun install(classLoader: ClassLoader) {
        if (installed || !installing.compareAndSet(false, true)) return
        try {
            HookEnvironment.remotePreferencesOrNull(ActionConfig.PREFS_NAME)?.let { preferences ->
                runCatching {
                    ActionConfig.bindRemoteHookPreferences(preferences)
                }.onFailure {
                    Log.i("Diagnostic: swipe_actions remote prefs bind failed: ${it.message}")
                }
            } ?: Log.i("Diagnostic: swipe_actions remote prefs unavailable; continue with host fallback")
            captureImeService(classLoader)
            val decision = resolveKeyboardTouchEntries(classLoader)
            touchEntryDecision = decision
            val clickHookCount = installClickHapticHook()
            if (!decision.enabled) {
                installed = clickHookCount > 0
                Log.i(
                    "Diagnostic: WeType 3.5.2 touch descriptor lookup fail-closed " +
                        "reason=${decision.reason} ambiguous=${decision.ambiguous} clickHaptic=$clickHookCount"
                )
                Log.i("Skip: Modern swipe touch entry disabled reason=${decision.reason} ambiguous=${decision.ambiguous}")
                return
            }
            val dispatchTouchEvent = View::class.java.getDeclaredMethod(
                "dispatchTouchEvent",
                MotionEvent::class.java
            )
            dispatchTouchEvent.isAccessible = true
            dispatchTouchEvent.hookBeforeAfter(
                before = { param ->
                    runCatching {
                        val view = param.thisObject as? View ?: return@runCatching
                        // dispatchTouchEvent is hooked at View level; reject non-keyboard views before
                        // reading cross-process configuration or touching gesture state.
                        if (!isTouchEntryView(view) || cancelingViews.contains(view)) return@runCatching
                        if (!ModernActionSettings.isModuleActivated()) {
                            touchStates.remove(view)
                            return@runCatching
                        }
                        val event = param.args.firstOrNull() as? MotionEvent ?: return@runCatching
                        val moveSelectOwned = touchStates[view]?.moveSelectActive == true
                        if (ModernMoveSelectOverlay.isActive(view) && !moveSelectOwned) return@runCatching
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                                if (!moveSelectOwned) {
                                    clearTransientGestureUi(view, clearTouchState = true)
                                    observeKeyboardLayout(view)
                                    ModernKeyLabelHooks.onKeyboardTouchFrame(resolveActiveKeyboard(view) ?: view)
                                }
                            }
                            MotionEvent.ACTION_MOVE -> if (handleConfiguredDownMove(view, event)) {
                                param.result = true
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                                val pointerId = event.getPointerId(event.actionIndex)
                                if (handleActionUp(view, event, pointerId)) {
                                    param.result = true
                                }
                            }
                            MotionEvent.ACTION_CANCEL -> {
                                val cancelled = touchStates.remove(view)
                                if (cancelled?.moveSelectActive == true) {
                                    ModernMoveSelectOverlay.currentSession()?.onExternalUp(preserveSelection = false)
                                    ModernMoveSelectOverlay.dismiss(view)
                                    param.result = true
                                } else if (cancelled?.triggered == true &&
                                    cancelled.owner == KeyboardTouchOwnershipPolicy.Owner.ModuleMoveSelect
                                ) {
                                    param.result = true
                                }
                            }
                        }
                    }.onFailure { Log.e("Failed: Modern keyboard touch callback isolated: ${it.message}") }
                },
                after = { param ->
                    runCatching {
                        val view = param.thisObject as? View ?: return@runCatching
                        // dispatchTouchEvent is hooked at View level; reject non-keyboard views before
                        // reading cross-process configuration or touching gesture state.
                        if (!isTouchEntryView(view) || cancelingViews.contains(view)) return@runCatching
                        if (!ModernActionSettings.isModuleActivated()) {
                            touchStates.remove(view)
                            return@runCatching
                        }
                        if (touchStates[view]?.moveSelectActive == true) return@runCatching
                        if (ModernMoveSelectOverlay.isActive(view)) return@runCatching
                        val event = param.args.firstOrNull() as? MotionEvent ?: return@runCatching
                        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                            val index = event.actionIndex
                            ModernKeyLabelHooks.ensureKeyboardHook(resolveActiveKeyboard(view) ?: view)
                            val keyId = resolveKeyAfterDown(view, event)
                            val downLocatedKeyId = normalizeKeyId(locateKey(view, event.getX(index), event.getY(index)))
                            lastDownKeyId = keyId
                            lastDownKeyUptimeMs = android.os.SystemClock.uptimeMillis()
                            val binding = keyId?.let { configuredBinding(it, up = false) }
                            val ownership = KeyboardTouchOwnershipPolicy.Binding(
                                keyId = keyId,
                                hasConfiguredDown = binding?.isConfigured == true,
                                hasConfiguredUp = keyId?.let(::hasConfiguredUp) == true,
                                isMoveSelectDown = binding?.mode == ActionConfig.UP_MODE_ACTION &&
                                    binding.normalizedAction == "moveselect",
                                isPunctuationUpFallback = keyId != null &&
                                    downLocatedKeyId == keyId &&
                                    isQwertyCommaLikeKey(keyId),
                                entryValidated = touchEntryDecision.enabled,
                                ambiguousEntry = touchEntryDecision.ambiguous
                            )
                            val ownerState = KeyboardTouchOwnershipPolicy.begin(event.getPointerId(index), ownership)
                            if (keyId != null) {
                                ModernFeedbackRuntime.onKeyDown(
                                    view = view,
                                    keyId = keyId,
                                    entryValidated = touchEntryDecision.enabled,
                                    ambiguousEntry = touchEntryDecision.ambiguous
                                )
                                val downBinding = binding ?: configuredBinding(keyId, up = false)
                                touchStates[view] = TouchState(
                                    pointerId = event.getPointerId(index),
                                    startX = event.getX(index),
                                    startY = event.getY(index),
                                    downTime = event.eventTime,
                                    keyId = keyId,
                                    keyHeight = max(1f, (resolveActiveKeyboard(view) ?: view).height / 4f),
                                    downBinding = downBinding,
                                    owner = ownerState?.owner ?: KeyboardTouchOwnershipPolicy.Owner.Host,
                                    lastMoveX = event.getX(index),
                                    lastMoveY = event.getY(index)
                                )
                                if (ownerState?.owner == KeyboardTouchOwnershipPolicy.Owner.ModuleMoveSelect) {
                                    Log.i(
                                        "Diagnostic: Move-select DOWN armed key=$keyId " +
                                            "waitingForInitialSelectionAction=true"
                                    )
                                }
                            }
                        } else if (event.actionMasked == MotionEvent.ACTION_UP ||
                            event.actionMasked == MotionEvent.ACTION_POINTER_UP ||
                            event.actionMasked == MotionEvent.ACTION_CANCEL
                        ) {
                            ModernKeyLabelHooks.onKeyboardTouchFrame(resolveActiveKeyboard(view) ?: view)
                            clearTransientGestureUi(view, clearTouchState = true)
                        }
                    }.onFailure { Log.e("Failed: Modern post-touch callback isolated: ${it.message}") }
                }
            )
            installed = true
            Log.i(
                "Success: Hook Modern concrete keyboard shortcut swipe, click haptic and selection " +
                    "decision=${touchEntryDecision.reason} classes=${keyboardTouchClasses.size}"
            )
        } catch (throwable: Throwable) {
            Log.e("Failed: Modern swipe hook installation isolated: ${throwable.message}")
        } finally {
            installing.set(false)
        }
    }

    private fun installClickHapticHook(): Int {
        if (clickHapticHookInstalled) return 0
        return runCatching {
            val setOnClickListener = View::class.java.getDeclaredMethod(
                "setOnClickListener",
                View.OnClickListener::class.java
            )
            setOnClickListener.isAccessible = true
            setOnClickListener.hookBeforeAfter(
                before = { param ->
                    val listener = param.args.getOrNull(0) as? View.OnClickListener ?: return@hookBeforeAfter
                    if (listener is HapticClickListenerWrapper) return@hookBeforeAfter
                    param.args[0] = HapticClickListenerWrapper(listener)
                },
                after = {}
            )
            val performClick = View::class.java.getDeclaredMethod("performClick")
            performClick.isAccessible = true
            performClick.hookBeforeAfter(
                before = {},
                after = { param ->
                    runCatching {
                        val view = param.thisObject as? View ?: return@runCatching
                        ModernFeedbackRuntime.onClick(view)
                    }.onFailure { Log.e("Failed: Modern click haptic callback isolated: ${it.message}") }
                }
            )
            clickHapticHookInstalled = true
            2
        }.onFailure { Log.e("Failed: Modern click haptic hook installation isolated: ${it.message}") }
            .getOrDefault(0)
    }

    private class HapticClickListenerWrapper(
        private val delegate: View.OnClickListener
    ) : View.OnClickListener {
        override fun onClick(v: View) {
            try {
                delegate.onClick(v)
            } finally {
                runCatching {
                    ModernFeedbackRuntime.onClick(v)
                }.onFailure { Log.e("Failed: Modern listener click haptic callback isolated: ${it.message}") }
            }
        }
    }

    fun onModuleDisabled() {
        synchronized(touchStates) { touchStates.clear() }
        lastDownKeyId = null
        lastDownKeyUptimeMs = 0L
        lastActionTimeMs = 0L
        ModernMoveSelectOverlay.currentSession()?.onExternalUp(preserveSelection = false)
        ModernMoveSelectOverlay.dismiss(null)
        ModernFeedbackRuntime.release()
        SwipeImageCache.stopAllAnimated()
    }

    fun currentDownKeyIdForDiagnostics(): String? {
        synchronized(touchStates) {
            touchStates.values.lastOrNull()?.keyId?.let { return it }
        }
        return lastDownKeyId?.takeIf {
            android.os.SystemClock.uptimeMillis() - lastDownKeyUptimeMs <= 3_000L
        }
    }

    private fun resolveKeyboardTouchEntries(classLoader: ClassLoader): HostKeyboardTouchEntryPolicy.Decision {
        val available = HostKeyboardTouchEntryPolicy.EXACT_CLASS_ORDER.mapNotNull { name ->
            loadClassOrNull(name, classLoader)?.takeIf { View::class.java.isAssignableFrom(it) }
                ?.let { name to it }
        }
        val exactNames = available.map { it.first }.toSet()
        val structuralCandidates = if (exactNames.isEmpty()) limitedStructuralCandidates(classLoader) else emptyList()
        val decision = HostKeyboardTouchEntryPolicy.decide(exactNames, structuralCandidates)
        keyboardTouchClasses = when {
            decision.exactClassNames.isNotEmpty() -> decision.exactClassNames.mapNotNull { loadClassOrNull(it, classLoader) }
            decision.structuralClassName != null -> listOfNotNull(loadClassOrNull(decision.structuralClassName, classLoader))
            else -> emptyList()
        }.filter { View::class.java.isAssignableFrom(it) }.distinctBy { it.name }
        return decision
    }

    private fun limitedStructuralCandidates(classLoader: ClassLoader): List<HostKeyboardTouchEntryPolicy.StructuralCandidate> {
        val shortNames = listOf("n", "b", "c", "a", "d", "e", "f", "g")
        return shortNames.mapNotNull { short ->
            val name = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.$short"
            val clazz = loadClassOrNull(name, classLoader) ?: return@mapNotNull null
            HostKeyboardTouchEntryPolicy.StructuralCandidate(
                className = name,
                methodNames = clazz.declaredMethods.asSequence().take(16).map { it.name }.toSet(),
                isViewSubclass = View::class.java.isAssignableFrom(clazz)
            )
        }
    }

    private fun isTouchEntryView(view: View): Boolean {
        return keyboardTouchClasses.any { it.isInstance(view) }
    }

    private fun captureImeService(classLoader: ClassLoader) {
        val serviceClass = loadClassOrNull(WETYPE_SERVICE, classLoader) ?: return
        runCatching {
            serviceClass.findMethodInHierarchy {
                name == "onCreate" && parameterTypes.isEmpty()
            }.hookBeforeAfter(
                before = {},
                after = { param ->
                    (param.thisObject as? InputMethodService)?.let { service ->
                        bindImeService(service)
                    }
                }
            )
        }.onFailure { Log.e("Failed: Hook Modern swipe IME onCreate: ${it.message}") }
        runCatching {
            serviceClass.findMethodInHierarchy {
                name == "onDestroy" && parameterTypes.isEmpty()
            }.hookBeforeAfter(
                before = { param ->
                    if (imeService === param.thisObject) {
                        bindImeService(null)
                        ModernFeedbackRuntime.release()
                    }
                },
                after = {}
            )
        }.onFailure { Log.e("Failed: Hook Modern swipe IME onDestroy: ${it.message}") }
    }

    private fun handleActionUp(view: View, event: MotionEvent, pointerId: Int): Boolean {
        val state = touchStates.remove(view) ?: return false
        ModernFeedbackRuntime.onKeyUp(
            view = view,
            keyId = state.keyId,
            entryValidated = touchEntryDecision.enabled,
            ambiguousEntry = touchEntryDecision.ambiguous
        )
        if (state.moveSelectActive) {
            val session = ModernMoveSelectOverlay.currentSession()
            val established = session?.hasEstablishedSelection() == true
            session?.onExternalUp(preserveSelection = established)
            clearTransientGestureUi(view, clearTouchState = false)
            return true
        }
        if (state.triggered) {
            clearTransientGestureUi(view, clearTouchState = false)
            return true
        }
        if (state.pointerId != pointerId || event.eventTime - state.downTime > 2_000L) return false
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_MODULE_ACTIVATED, false)) return false

        var pointerIndex = event.findPointerIndex(pointerId)
        if (pointerIndex < 0) pointerIndex = event.actionIndex
        val currentX = event.getX(pointerIndex)
        val currentY = event.getY(pointerIndex)
        val deltaX = abs(currentX - state.startX)
        val deltaY = currentY - state.startY
        if (deltaX > max(dp(view, 36).toFloat(), abs(deltaY) * 1.35f)) return state.hostCanceled

        var keyId = state.keyId ?: locateKey(view, state.startX, state.startY)
        keyId = normalizeKeyId(keyId)
        val policy = SwipeRuntimePolicy.decide(
            keyId = keyId,
            view = resolveActiveKeyboard(view) ?: view,
            moduleActive = ModernActionSettings.isModuleActivated()
        )
        if (!policy.swipeExecutionEnabled) {
            SwipeImageCache.stopAllAnimated()
            clearTransientGestureUi(view, clearTouchState = false)
            return false
        }
        val configuredDp = ActionConfig.getSwipeThresholdDpForHook(state.keyId)
        val threshold = max(dp(view, 8), dp(view, configuredDp))
        if (keyId?.startsWith("S7_") == true) {
            val releaseKey = normalizeKeyId(locateKey(view, currentX, currentY))
            if (releaseKey != keyId && abs(deltaY) < threshold) return state.hostCanceled
        }

        if (deltaY < 0 && -deltaY >= threshold) {
            if (executeConfiguredUp(view, keyId)) {
                consumeTouch(view, event)
                Log.i("Success: Modern configured up key=$keyId")
                return true
            }
            if (commitQwertyCommaPeriod(view, keyId, state.startX, state.startY, currentX, currentY)) {
                consumeTouch(view, event)
                Log.i("Success: Modern qwerty comma up period")
                return true
            }
            return state.hostCanceled
        }

        if (deltaY < threshold || deltaY > state.keyHeight * 4f) return state.hostCanceled
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs in 0..99) {
            consumeTouch(view, event)
            return true
        }
        if (!executeConfiguredDirection(view, keyId, up = false)) return state.hostCanceled
        lastActionTimeMs = now
        consumeTouch(view, event)
        Log.i("Success: Modern configured down key=$keyId")
        return true
    }

    private fun handleConfiguredDownMove(view: View, event: MotionEvent): Boolean {
        val state = touchStates[view] ?: return false
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_MODULE_ACTIVATED, false)) return false
        val pointerIndex = event.findPointerIndex(state.pointerId)
        if (pointerIndex < 0 || event.eventTime - state.downTime > 2_000L) return false

        val currentX = event.getX(pointerIndex)
        val currentY = event.getY(pointerIndex)
        if (state.moveSelectActive) {
            state.lastMoveX = currentX
            state.lastMoveY = currentY
            val session = ModernMoveSelectOverlay.currentSession()
            if (session == null) {
                state.triggered = true
                return true
            }
            session.onExternalMove(currentX, currentY)
            return true
        }
        if (state.triggered) return true
        val deltaX = abs(currentX - state.startX)
        val deltaY = currentY - state.startY
        val configuredDp = ActionConfig.getSwipeThresholdDpForHook(state.keyId)
        val threshold = max(dp(view, 8), dp(view, configuredDp))
        val binding = state.downBinding
        val moveSelectBinding = binding.mode == ActionConfig.UP_MODE_ACTION &&
            binding.normalizedAction == "moveselect"
        // Move-select is a down-swipe action. Never use an absolute vertical distance here:
        // otherwise an upward symbol gesture crosses the threshold during ACTION_MOVE and is
        // stolen by the selection overlay before ACTION_UP can dispatch the configured symbol.
        val verticalDistance = deltaY
        if (!binding.isConfigured) return false
        if (deltaY <= 0f || deltaY > state.keyHeight * 4f) return false
        if (deltaX > max(dp(view, 36).toFloat(), verticalDistance * 1.35f)) return false

        val keyId = state.keyId ?: return state.hostCanceled
        val policy = SwipeRuntimePolicy.decide(
            keyId = keyId,
            view = resolveActiveKeyboard(view) ?: view,
            moduleActive = ModernActionSettings.isModuleActivated()
        )
        if (!policy.swipeExecutionEnabled) {
            SwipeImageCache.stopAllAnimated()
            clearTransientGestureUi(view, clearTouchState = false)
            return false
        }

        val armThreshold = max(dp(view, 6).toFloat(), threshold * 0.28f)
        if (!state.hostCanceled && verticalDistance >= armThreshold) {
            state.hostCanceled = true
            cancelHostGesture(view, event)
        }
        if (verticalDistance < threshold) return state.hostCanceled

        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs in 0..99) {
            state.triggered = true
            clearTransientGestureUi(view, clearTouchState = false)
            return true
        }
        state.lastMoveX = currentX
        state.lastMoveY = currentY
        if (moveSelectBinding) {
            if (!state.hostCanceled) {
                state.hostCanceled = true
                cancelHostGesture(view, event)
            }
            val service = resolveImeService(view)
            val started = ModernMoveSelectOverlay.activateWithPointer(view, service, currentX, currentY)
            lastActionTimeMs = now
            state.triggered = true
            if (!started) {
                clearTransientGestureUi(view, clearTouchState = false)
                Log.i("Diagnostic: Modern move-select activation failed; stream remains module-owned key=$keyId service=${service != null}")
                return true
            }
            state.moveSelectActive = true
            Log.i("Success: Modern move-select session started key=$keyId")
            return true
        }
        if (!executeConfiguredBinding(view, keyId, binding)) return state.hostCanceled
        lastActionTimeMs = now
        state.triggered = true
        clearTransientGestureUi(view, clearTouchState = false)
        Log.i(
            "Success: Modern configured down move key=$keyId " +
                "mode=${binding.mode} value=${binding.value} dispatchedOnce=true"
        )
        return true
    }

    private fun hasConfiguredUp(keyId: String): Boolean =
        configuredBinding(keyId, up = true).isConfigured

    private fun configuredBinding(keyId: String, up: Boolean): ConfiguredBinding {
        val mode = if (up) {
            ActionConfig.getKeyUpModeForHook(keyId)
        } else {
            ActionConfig.getKeyDownModeForHook(keyId)
        }
        val rawValue = if (up) {
            ActionConfig.getKeyUpValueForHook(keyId)
        } else {
            ActionConfig.getKeyDownValueForHook(keyId)
        }
        var value = rawValue
        if (!up && mode == ActionConfig.UP_MODE_ACTION &&
            ActionConfig.normalizeAction(rawValue) == "moveselect"
        ) {
            val legacyAction = ActionConfig.normalizeAction(ActionConfig.getActionForHook(keyId))
            if (legacyAction in PANEL_ACTIONS) {
                Log.i(
                    "Diagnostic: Resolve conflicting configured down action " +
                        "key=$keyId explicit=$rawValue legacy=$legacyAction winner=moveselect"
                )
            }
            value = "moveselect"
            Log.i("Diagnostic: Honor move-select binding for down gesture key=$keyId")
        }
        return ConfiguredBinding(mode, value, up)
    }

    private fun executeConfiguredUp(view: View, keyId: String?): Boolean =
        executeConfiguredDirection(view, keyId, up = true)

    private fun executeConfiguredDirection(view: View, keyId: String?, up: Boolean): Boolean {
        keyId ?: return false
        return executeConfiguredBinding(view, keyId, configuredBinding(keyId, up))
    }

    private fun executeConfiguredBinding(view: View, keyId: String, binding: ConfiguredBinding): Boolean {
        if (binding.mode == ActionConfig.UP_MODE_ACTION) {
            val action = binding.normalizedAction
            if (action == "none") return false
            val executed = ActionExecutor.execute(action, resolveImeService(view), view)
            if (executed && action != "moveselect" && ModernMoveSelectOverlay.isActive(view)) {
                ModernMoveSelectOverlay.dismiss(view)
                Log.i("Diagnostic: Removed unexpected Modern swipe selection overlay key=$keyId action=$action")
            }
            return executed
        }
        if (binding.value.isEmpty()) return false
        if (binding.isDefaultQwertyUpSymbol(keyId)) return false
        return commitText(view, binding.value)
    }

    private fun commitQwertyCommaPeriod(
        view: View,
        keyId: String?,
        startX: Float,
        startY: Float,
        releaseX: Float,
        releaseY: Float
    ): Boolean {
        if (!isQwertyKeyboardView(resolveActiveKeyboard(view) ?: view)) return false
        val value = keyId?.lowercase(Locale.ROOT)
        val matchedId = value == "s2_key_comma" || value == "s3_key_comma" ||
            value == "s2_key_dot" || value == "s3_key_dot" ||
            keyId == "." || keyId == "。"
        if (!matchedId) return false
        val normalizedKey = normalizeKeyId(keyId) ?: return false
        val startKey = normalizeKeyId(locateKey(view, startX, startY))
        val releaseKey = normalizeKeyId(locateKey(view, releaseX, releaseY))
        if (startKey != normalizedKey || releaseKey != normalizedKey) return false
        return commitText(view, "。")
    }

    private fun commitText(view: View, text: String): Boolean {
        val connection: InputConnection = resolveImeService(view)?.currentInputConnection ?: return false
        return connection.commitText(text, 1)
    }

    private fun resolveImeService(view: View): InputMethodService? {
        imeService?.let { return it }
        (ActionConfig.getHookContext() as? InputMethodService)?.let { service ->
            bindImeService(service)
            return service
        }
        var context = view.context
        repeat(10) {
            if (context is InputMethodService) {
                bindImeService(context)
                return context
            }
            val next = runCatching {
                context.javaClass.getMethod("getBaseContext").invoke(context) as? android.content.Context
            }.getOrNull()
            if (next == null || next === context) return null
            context = next
        }
        return null
    }

    private fun cancelHostGesture(view: View, source: MotionEvent) {
        view.cancelLongPress()
        val cancel = MotionEvent.obtain(source)
        try {
            cancel.action = MotionEvent.ACTION_CANCEL
            cancelingViews.add(view)
            view.dispatchTouchEvent(cancel)
        } finally {
            cancelingViews.remove(view)
            cancel.recycle()
        }
        clearPressedState(view)
    }

    private fun consumeTouch(view: View, source: MotionEvent) {
        cancelHostGesture(view, source)
        clearTransientGestureUi(view, clearTouchState = true)
    }

    private fun clearTransientGestureUi(view: View?, clearTouchState: Boolean) {
        if (view != null) {
            view.cancelLongPress()
            // Do not walk the keyboard tree and clear View.isPressed here.
            // This dispatchTouchEvent hook runs at the keyboard root for ordinary key taps,
            // blank-area taps, ACTION_UP/CANCEL, and layout changes. Recursively mutating pressed
            // state forces host drawables/ColorStateLists that may share state across self-draw
            // key renderers to recalculate with the root/other-key transient state, which showed
            // up as a one-frame bright flash in module-owned down-swipe labels. Let the host own
            // its pressed lifecycle; module labels are drawn from static configured colors and do
            // not need global pressed-state cleanup.
            if (clearTouchState) touchStates.remove(view)
        }
    }

    private fun observeKeyboardLayout(root: View) {
        if (!layoutObservedRoots.add(root)) return
        keyboardLayoutSignatures[root] = visibleKeyboardSignature(root)
        root.viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                if (!root.isAttachedToWindow) {
                    runCatching { root.viewTreeObserver.removeOnGlobalLayoutListener(this) }
                    layoutObservedRoots.remove(root)
                    keyboardLayoutSignatures.remove(root)
                    return
                }
                val current = visibleKeyboardSignature(root)
                val previous = keyboardLayoutSignatures.put(root, current)
                if (previous != null && previous != current) {
                    SwipeImageCache.stopAllAnimated()
                    if (ModernMoveSelectOverlay.isActive(root) || touchStates[root]?.moveSelectActive == true) return
                    clearTransientGestureUi(root, clearTouchState = true)
                }
            }
        })
    }

    private fun visibleKeyboardSignature(view: View): String {
        val result = ArrayList<String>(4)
        fun collect(current: View, depth: Int) {
            if (depth > 10 || current.visibility != View.VISIBLE) return
            val name = current.javaClass.name
            if (HostKeyboardTouchEntryPolicy.isKnownKeyboardClassName(name) || name.contains("HandWrite")) {
                result += "$name:${current.width}x${current.height}"
            }
            if (current is ViewGroup) {
                for (index in 0 until current.childCount) collect(current.getChildAt(index), depth + 1)
            }
        }
        collect(view, 0)
        return result.joinToString("|")
    }

    private fun clearPressedState(view: View) {
        view.isPressed = false
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) clearPressedState(view.getChildAt(index))
        }
    }

    private fun normalizeKeyId(keyId: String?): String? = keyId

    private fun locateKey(root: View, x: Float, y: Float): String? {
        val activeKeyboard = resolveActiveKeyboard(root)
        if (activeKeyboard != null && activeKeyboard !== root) {
            val rootLocation = IntArray(2)
            val keyboardLocation = IntArray(2)
            val located = runCatching {
                root.getLocationInWindow(rootLocation)
                activeKeyboard.getLocationInWindow(keyboardLocation)
                LayoutKeyLocator.locate(
                    activeKeyboard,
                    x + rootLocation[0] - keyboardLocation[0],
                    y + rootLocation[1] - keyboardLocation[1]
                )
            }.getOrNull()
            if (located != null) return normalizeKeyId(located)
        }
        return normalizeKeyId(LayoutKeyLocator.locate(root, x, y))
    }

    private fun resolveActiveKeyboard(view: View): View? =
        if (keyboardTouchClasses.any { it.isInstance(view) }) view else LayoutKeyLocator.findActiveKeyboardView(view)

    private fun resolveKeyAfterDown(keyboard: View, event: MotionEvent): String? {
        val activeKeyboard = resolveActiveKeyboard(keyboard) ?: keyboard
        val button = invokeCompatible(activeKeyboard, "getActionButton")
            ?: invokeCompatible(activeKeyboard, "v1", event, false)
            ?: invokeCompatible(activeKeyboard, "v1", event, true)
        if (button != null) {
            val direct = invokeCompatible(button, "K")?.toString()
            val normalized = LayoutKeyLocator.normalizeKeyForKeyboard(activeKeyboard, direct)
            if (normalized != null) return normalizeKeyId(normalized)
        }
        val index = event.actionIndex
        return locateKey(keyboard, event.getX(index), event.getY(index))
    }

    private fun invokeCompatible(receiver: Any, name: String, vararg args: Any?): Any? {
        val method = findCompatibleMethod(receiver.javaClass, name, args) ?: return null
        return runCatching { method.invoke(receiver, *args) }.getOrNull()
    }

    private fun findCompatibleMethod(owner: Class<*>, name: String, args: Array<out Any?>): Method? {
        val signature = owner.name + "#" + name + "#" + args.joinToString(",") { it?.javaClass?.name ?: "null" }
        compatibleMethods[signature]?.let { return it }
        if (missingCompatibleMethods.contains(signature)) return null
        var type: Class<*>? = owner
        while (type != null) {
            type.declaredMethods.firstOrNull { method ->
                method.name == name && !Modifier.isStatic(method.modifiers) &&
                    method.parameterTypes.size == args.size &&
                    method.parameterTypes.indices.all { index ->
                        val argument = args[index]
                        argument == null || boxed(method.parameterTypes[index]).isAssignableFrom(argument.javaClass)
                    }
            }?.let { method ->
                method.isAccessible = true
                compatibleMethods[signature] = method
                return method
            }
            type = type.superclass
        }
        missingCompatibleMethods.add(signature)
        return null
    }

    private fun boxed(type: Class<*>): Class<*> = when (type) {
        Boolean::class.javaPrimitiveType -> Boolean::class.javaObjectType
        Int::class.javaPrimitiveType -> Int::class.javaObjectType
        Long::class.javaPrimitiveType -> Long::class.javaObjectType
        Float::class.javaPrimitiveType -> Float::class.javaObjectType
        Double::class.javaPrimitiveType -> Double::class.javaObjectType
        else -> type
    }

    private fun isQwertyKeyboardView(view: View): Boolean {
        val name = view.javaClass.name
        return name.contains("QwertyKeyboard") || name.endsWith(".S2ChineseQwertyKeyboard") ||
            name.endsWith(".S3EnglishQwertyKeyboard") || name.endsWith(".S9DoublePinQwertyKeyboard") ||
            name.endsWith(".S17WuBiQwertyKeyboard")
    }

    private fun isQwertyCommaLikeKey(keyId: String?): Boolean {
        val value = keyId?.lowercase(Locale.ROOT)
        return value == "comma" || value == "s2_key_comma" || value == "s3_key_comma" ||
            keyId == "," || keyId == "，"
    }

    private fun dp(view: View, value: Int): Int =
        (value * view.resources.displayMetrics.density).roundToInt()

    private data class ConfiguredBinding(
        val mode: String,
        val value: String,
        val up: Boolean
    ) {
        val normalizedAction: String
            get() = ActionConfig.normalizeAction(value)

        val isConfigured: Boolean
            get() = if (mode == ActionConfig.UP_MODE_ACTION) {
                normalizedAction != "none"
            } else {
                value.isNotEmpty()
            }

        fun isDefaultQwertyUpSymbol(keyId: String): Boolean =
            up && mode != ActionConfig.UP_MODE_ACTION &&
                ActionConfig.isQwertyLetterKeyIdForHook(keyId) &&
                value == ActionConfig.defaultQwertyUpSymbol(keyId)
    }

    private data class TouchState(
        val pointerId: Int,
        val startX: Float,
        val startY: Float,
        val downTime: Long,
        val keyId: String?,
        val keyHeight: Float,
        val downBinding: ConfiguredBinding,
        val owner: KeyboardTouchOwnershipPolicy.Owner,
        var lastMoveX: Float = 0f,
        var lastMoveY: Float = 0f,
        var moveSelectActive: Boolean = false,
        var hostCanceled: Boolean = false,
        var triggered: Boolean = false
    )
}
