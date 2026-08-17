package com.kevcore.wetyper

import android.graphics.Rect
import android.inputmethodservice.InputMethodService
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.inputmethod.InputConnection
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.HookParam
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
    private val activeKeyboardSnapshots = Collections.synchronizedMap(WeakHashMap<View, ActiveKeyboardSnapshot>())
    private val keyHitSnapshots = Collections.synchronizedMap(WeakHashMap<View, KeyHitSnapshot>())
    private val rootWindowLocation = object : ThreadLocal<IntArray>() {
        override fun initialValue(): IntArray = IntArray(2)
    }
    private val keyboardWindowLocation = object : ThreadLocal<IntArray>() {
        override fun initialValue(): IntArray = IntArray(2)
    }
    private val compatibleMethods = ConcurrentHashMap<String, Method>()
    private val missingCompatibleMethods = ConcurrentHashMap.newKeySet<String>()
    private val hookedTouchDispatchMethods = ConcurrentHashMap.newKeySet<Method>()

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

    @Volatile
    private var touchRuntimeWasActive = false

    @Volatile
    private var touchRuntimeSnapshot: TouchRuntimeSnapshot? = null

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
            if (!decision.enabled) {
                installed = false
                Log.i(
                    "Diagnostic: WeType 3.5.2 touch descriptor lookup fail-closed " +
                        "reason=${decision.reason} ambiguous=${decision.ambiguous}"
                )
                Log.i("Skip: Modern swipe touch entry disabled reason=${decision.reason} ambiguous=${decision.ambiguous}")
                return
            }
            val hookMode = installTouchDispatchHooks()
            installed = true
            Log.i(
                "Success: Hook Modern concrete keyboard shortcut swipe, click haptic and selection " +
                    "decision=${touchEntryDecision.reason} classes=${keyboardTouchClasses.size} mode=$hookMode"
            )
        } catch (throwable: Throwable) {
            Log.e("Failed: Modern swipe hook installation isolated: ${throwable.message}")
        } finally {
            installing.set(false)
        }
    }

    private fun installTouchDispatchHooks(): String {
        val concreteMethods = keyboardTouchClasses
            .mapNotNull(::findConcreteDispatchTouchEvent)
            .distinctBy { "${it.declaringClass.name}#${it.name}" }
        var concreteCount = 0
        concreteMethods.forEach { method ->
            if (hookTouchDispatchMethod(method, requireEntryCheck = false)) concreteCount++
        }
        if (concreteCount > 0) return "concrete:$concreteCount"

        val dispatchTouchEvent = View::class.java.getDeclaredMethod(
            "dispatchTouchEvent",
            MotionEvent::class.java
        )
        return if (hookTouchDispatchMethod(dispatchTouchEvent, requireEntryCheck = true)) {
            "fallback-view"
        } else {
            "already-hooked"
        }
    }

    private fun findConcreteDispatchTouchEvent(clazz: Class<*>): Method? {
        var current: Class<*>? = clazz
        while (current != null && current != View::class.java) {
            current.declaredMethods.firstOrNull { method ->
                method.name == "dispatchTouchEvent" &&
                    method.returnType == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes.contentEquals(arrayOf(MotionEvent::class.java)) &&
                    !Modifier.isStatic(method.modifiers)
            }?.let { return it }
            current = current.superclass
        }
        return null
    }

    private fun hookTouchDispatchMethod(method: Method, requireEntryCheck: Boolean): Boolean {
        method.isAccessible = true
        if (!hookedTouchDispatchMethods.add(method)) return false
        method.hookBeforeAfter(
            before = { param ->
                runCatching {
                    handleTouchBeforeOriginal(param, requireEntryCheck)
                }.onFailure { Log.e("Failed: Modern keyboard touch callback isolated: ${it.message}") }
            },
            after = { param ->
                runCatching {
                    handleTouchAfterOriginal(param, requireEntryCheck)
                }.onFailure { Log.e("Failed: Modern post-touch callback isolated: ${it.message}") }
            }
        )
        return true
    }

    private fun handleTouchBeforeOriginal(param: HookParam, requireEntryCheck: Boolean) {
        val view = param.thisObject as? View ?: return
        if (requireEntryCheck && !isTouchEntryView(view)) return
        if (cancelingViews.contains(view)) return
        val event = param.args.firstOrNull() as? MotionEvent ?: return
        val state = touchStates[view]
        val moveSelectOwned = state?.moveSelectActive == true
        if (ModernMoveSelectOverlay.isActive(view) && !moveSelectOwned) return

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (activeTouchRuntimeSnapshot() == null) {
                    touchStates.remove(view)
                    return
                }
                if (!moveSelectOwned) clearTransientGestureUi(view, clearTouchState = true)
            }
            MotionEvent.ACTION_MOVE -> {
                if (state != null && state.gestureTracking && handleConfiguredDownMove(view, event, state)) {
                    param.result = true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (state == null) return
                val pointerId = event.getPointerId(event.actionIndex)
                if (handleActionUp(view, event, pointerId)) {
                    param.result = true
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                val cancelled = touchStates.remove(view) ?: return
                if (cancelled.moveSelectActive) {
                    ModernMoveSelectOverlay.currentSession()?.onExternalUp(preserveSelection = false)
                    ModernMoveSelectOverlay.dismiss(view)
                    param.result = true
                } else if (cancelled.triggered &&
                    cancelled.owner == KeyboardTouchOwnershipPolicy.Owner.ModuleMoveSelect
                ) {
                    param.result = true
                }
            }
        }
    }

    private fun handleTouchAfterOriginal(param: HookParam, requireEntryCheck: Boolean) {
        val view = param.thisObject as? View ?: return
        if (requireEntryCheck && !isTouchEntryView(view)) return
        if (cancelingViews.contains(view)) return
        val event = param.args.firstOrNull() as? MotionEvent ?: return
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return
        val runtime = activeTouchRuntimeSnapshot()
        if (runtime == null) {
            touchStates.remove(view)
            return
        }
        if (touchStates[view]?.moveSelectActive == true) return
        if (ModernMoveSelectOverlay.isActive(view)) return
        captureTouchDownState(view, event, runtime)
    }

    private fun captureTouchDownState(view: View, event: MotionEvent, runtime: TouchRuntimeSnapshot) {
        val index = event.actionIndex
        val activeKeyboard = resolveActiveKeyboard(view) ?: view
        val keyId = resolveKeyAfterDown(view, event, activeKeyboard)
        lastDownKeyId = keyId
        lastDownKeyUptimeMs = android.os.SystemClock.uptimeMillis()
        ModernFeedbackRuntime.onKeyDown(
            view = view,
            keyId = keyId,
            entryValidated = touchEntryDecision.enabled,
            ambiguousEntry = touchEntryDecision.ambiguous
        )
        val feedbackNeedsUp = ModernFeedbackRuntime.shouldTrackKeyUp(
            keyId = keyId,
            entryValidated = touchEntryDecision.enabled,
            ambiguousEntry = touchEntryDecision.ambiguous
        )
        val keyConfig = keyId?.let(runtime::keyConfig)
        val binding = keyConfig?.down
        val upBinding = keyConfig?.up
        val hasConfiguredUp = upBinding?.isConfigured == true
        val downLocatedKeyId = if (keyId != null && isQwertyCommaLikeKey(keyId)) {
            normalizeKeyId(locateKey(view, event.getX(index), event.getY(index), activeKeyboard))
        } else {
            null
        }
        val ownership = KeyboardTouchOwnershipPolicy.Binding(
            keyId = keyId,
            hasConfiguredDown = binding?.isConfigured == true,
            hasConfiguredUp = hasConfiguredUp,
            isMoveSelectDown = binding?.mode == ActionConfig.UP_MODE_ACTION &&
                binding.normalizedAction == "moveselect",
            isPunctuationUpFallback = keyId != null &&
                downLocatedKeyId == keyId &&
                isQwertyCommaLikeKey(keyId),
            entryValidated = touchEntryDecision.enabled,
            ambiguousEntry = touchEntryDecision.ambiguous
        )
        val ownerState = KeyboardTouchOwnershipPolicy.begin(event.getPointerId(index), ownership)
        val gestureTracking = ownerState != null
        if (keyId == null || (!gestureTracking && !feedbackNeedsUp)) return

        val policy = if (gestureTracking) {
            observeKeyboardLayout(view)
            SwipeRuntimePolicy.decide(
                keyId = keyId,
                view = activeKeyboard,
                moduleActive = runtime.moduleActive
            )
        } else {
            null
        }
        val threshold = if (gestureTracking) {
            max(dp(view, 8), dp(view, keyConfig?.thresholdDp ?: ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP))
        } else {
            0
        }
        touchStates[view] = TouchState(
            pointerId = event.getPointerId(index),
            startX = event.getX(index),
            startY = event.getY(index),
            downTime = event.eventTime,
            keyId = keyId,
            keyHeight = if (gestureTracking) max(1f, activeKeyboard.height / 4f) else 1f,
            downBinding = binding ?: ConfiguredBinding(ActionConfig.UP_MODE_ACTION, "none", up = false),
            upBinding = upBinding ?: ConfiguredBinding(ActionConfig.UP_MODE_TEXT, "", up = true),
            owner = ownerState?.owner ?: KeyboardTouchOwnershipPolicy.Owner.Host,
            thresholdPx = threshold,
            armThresholdPx = if (gestureTracking) max(dp(view, 6).toFloat(), threshold * 0.28f) else 0f,
            swipeExecutionEnabled = policy?.swipeExecutionEnabled == true,
            qwertyKeyboard = gestureTracking && isQwertyKeyboardView(activeKeyboard),
            gestureTracking = gestureTracking,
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

    fun installClickFeedbackHook(): Int {
        if (clickHapticHookInstalled) return 0
        return runCatching {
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
            1
        }.onFailure { Log.e("Failed: Modern click haptic hook installation isolated: ${it.message}") }
            .getOrDefault(0)
    }

    fun onModuleDisabled() {
        clearRuntimeTouchCaches()
        ModernFeedbackRuntime.release()
    }

    fun clearRuntimeTouchCaches() {
        touchRuntimeSnapshot = null
        touchRuntimeWasActive = false
        synchronized(touchStates) { touchStates.clear() }
        synchronized(cancelingViews) { cancelingViews.clear() }
        synchronized(layoutObservedRoots) { layoutObservedRoots.clear() }
        synchronized(keyboardLayoutSignatures) { keyboardLayoutSignatures.clear() }
        synchronized(activeKeyboardSnapshots) { activeKeyboardSnapshots.clear() }
        synchronized(keyHitSnapshots) { keyHitSnapshots.clear() }
        lastDownKeyId = null
        lastDownKeyUptimeMs = 0L
        lastActionTimeMs = 0L
        ModernMoveSelectOverlay.currentSession()?.onExternalUp(preserveSelection = false)
        ModernMoveSelectOverlay.dismiss(null)
        SwipeImageCache.stopAllAnimated()
        SwipeImageCache.clear()
    }

    fun onConfigReload() {
        clearRuntimeTouchCaches()
    }

    private fun activeTouchRuntimeSnapshot(): TouchRuntimeSnapshot? {
        val snapshot = runtimeTouchSnapshot()
        if (snapshot.moduleActive && snapshot.hasWork) {
            touchRuntimeWasActive = true
            return snapshot
        }
        if (touchRuntimeWasActive) {
            clearRuntimeTouchCaches()
        }
        return null
    }

    private fun runtimeTouchSnapshot(): TouchRuntimeSnapshot {
        touchRuntimeSnapshot?.let { return it }
        val snapshot = buildTouchRuntimeSnapshot()
        touchRuntimeSnapshot = snapshot
        return snapshot
    }

    private fun buildTouchRuntimeSnapshot(): TouchRuntimeSnapshot {
        val moduleActive = ModernActionSettings.isModuleActivated()
        if (!moduleActive) {
            return TouchRuntimeSnapshot(
                moduleActive = false,
                hasWork = false,
                debugLogEnabled = false,
                keyConfigs = emptyMap()
            )
        }
        val debugEnabled = ActionConfig.getBooleanForHook(
            ActionConfig.KEY_DEBUG_LOG_ENABLED,
            ActionConfig.DEFAULT_DEBUG_LOG_ENABLED
        )
        val hasWork = ModernActionSettings.hasKeyboardTouchRuntimeWork()
        if (!hasWork) {
            return TouchRuntimeSnapshot(
                moduleActive = true,
                hasWork = false,
                debugLogEnabled = debugEnabled,
                keyConfigs = emptyMap()
            )
        }
        val configs = HashMap<String, KeyTouchConfig>()
        ActionConfig.actionSupportedKeyIdsForHook().forEach { keyId ->
            configs[keyId] = KeyTouchConfig(
                down = configuredBinding(keyId, up = false, logDiagnostics = false),
                up = configuredBinding(keyId, up = true, logDiagnostics = false),
                thresholdDp = ActionConfig.getSwipeThresholdDpForHook(keyId)
            )
        }
        return TouchRuntimeSnapshot(
            moduleActive = true,
            hasWork = true,
            debugLogEnabled = debugEnabled,
            keyConfigs = configs
        )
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
        if (!state.gestureTracking) return false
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

        var pointerIndex = event.findPointerIndex(pointerId)
        if (pointerIndex < 0) pointerIndex = event.actionIndex
        val currentX = event.getX(pointerIndex)
        val currentY = event.getY(pointerIndex)
        val deltaX = abs(currentX - state.startX)
        val deltaY = currentY - state.startY
        if (deltaX > max(dp(view, 36).toFloat(), abs(deltaY) * 1.35f)) return state.hostCanceled

        val keyId = normalizeKeyId(state.keyId) ?: return state.hostCanceled
        if (!state.swipeExecutionEnabled) {
            SwipeImageCache.stopAllAnimated()
            clearTransientGestureUi(view, clearTouchState = false)
            return false
        }
        val threshold = state.thresholdPx
        if (keyId.startsWith("S7_")) {
            val releaseKey = normalizeKeyId(locateKey(view, currentX, currentY))
            if (releaseKey != keyId && abs(deltaY) < threshold) return state.hostCanceled
        }

        if (deltaY < 0 && -deltaY >= threshold) {
            if (executeConfiguredBinding(view, keyId, state.upBinding)) {
                consumeTouch(view, event)
                debugTouchLog("Success: Modern configured up key=$keyId")
                return true
            }
            if (commitQwertyCommaPeriod(view, keyId, state.startX, state.startY, currentX, currentY, state.qwertyKeyboard)) {
                consumeTouch(view, event)
                debugTouchLog("Success: Modern qwerty comma up period")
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
        if (!executeConfiguredBinding(view, keyId, state.downBinding)) return state.hostCanceled
        lastActionTimeMs = now
        consumeTouch(view, event)
        debugTouchLog("Success: Modern configured down key=$keyId")
        return true
    }

    private fun handleConfiguredDownMove(view: View, event: MotionEvent, state: TouchState): Boolean {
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
        val threshold = state.thresholdPx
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
        if (!state.swipeExecutionEnabled) {
            SwipeImageCache.stopAllAnimated()
            clearTransientGestureUi(view, clearTouchState = false)
            return false
        }

        if (!state.hostCanceled && verticalDistance >= state.armThresholdPx) {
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
                debugTouchLog("Diagnostic: Modern move-select activation failed; stream remains module-owned key=$keyId service=${service != null}")
                return true
            }
            state.moveSelectActive = true
            debugTouchLog("Success: Modern move-select session started key=$keyId")
            return true
        }
        if (!executeConfiguredBinding(view, keyId, binding)) return state.hostCanceled
        lastActionTimeMs = now
        state.triggered = true
        clearTransientGestureUi(view, clearTouchState = false)
        debugTouchLog(
            "Success: Modern configured down move key=$keyId " +
                "mode=${binding.mode} value=${binding.value} dispatchedOnce=true"
        )
        return true
    }

    private fun configuredBinding(
        keyId: String,
        up: Boolean,
        logDiagnostics: Boolean = true
    ): ConfiguredBinding {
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
                if (logDiagnostics) {
                    debugTouchLog(
                        "Diagnostic: Resolve conflicting configured down action " +
                            "key=$keyId explicit=$rawValue legacy=$legacyAction winner=moveselect"
                    )
                }
            }
            value = "moveselect"
            if (logDiagnostics) {
                debugTouchLog("Diagnostic: Honor move-select binding for down gesture key=$keyId")
            }
        }
        return ConfiguredBinding(mode, value, up)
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
        releaseY: Float,
        qwertyKeyboard: Boolean
    ): Boolean {
        if (!qwertyKeyboard) return false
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
        view.isPressed = false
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
                    activeKeyboardSnapshots.remove(root)
                    keyHitSnapshots.remove(root)
                    return
                }
                val current = visibleKeyboardSignature(root)
                val previous = keyboardLayoutSignatures.put(root, current)
                if (previous != null && previous != current) {
                    activeKeyboardSnapshots.remove(root)
                    keyHitSnapshots.remove(root)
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

    private fun debugTouchLog(message: String) {
        val enabled = touchRuntimeSnapshot?.debugLogEnabled ?: ActionConfig.getBooleanForHook(
            ActionConfig.KEY_DEBUG_LOG_ENABLED,
            ActionConfig.DEFAULT_DEBUG_LOG_ENABLED
        )
        if (enabled) {
            Log.i(message)
        }
    }

    private fun normalizeKeyId(keyId: String?): String? = keyId

    private fun locateKey(root: View, x: Float, y: Float, resolvedActiveKeyboard: View? = null): String? {
        val activeKeyboard = resolvedActiveKeyboard ?: resolveActiveKeyboard(root)
        if (activeKeyboard != null && activeKeyboard !== root) {
            val rootLocation = rootWindowLocation.get() ?: IntArray(2)
            val keyboardLocation = keyboardWindowLocation.get() ?: IntArray(2)
            var localX = x
            var localY = y
            val located = runCatching {
                root.getLocationInWindow(rootLocation)
                activeKeyboard.getLocationInWindow(keyboardLocation)
                localX = x + rootLocation[0] - keyboardLocation[0]
                localY = y + rootLocation[1] - keyboardLocation[1]
                locateKeyFromSnapshot(activeKeyboard, localX, localY)
            }.getOrNull()
            if (located != null) return normalizeKeyId(located)
            if (hasUsableKeyHitSnapshot(activeKeyboard)) return null
            val fallback = runCatching {
                LayoutKeyLocator.locate(activeKeyboard, localX, localY)
            }.getOrNull()
            if (fallback != null) return normalizeKeyId(fallback)
        }
        locateKeyFromSnapshot(root, x, y)?.let { return normalizeKeyId(it) }
        if (hasUsableKeyHitSnapshot(root)) return null
        return normalizeKeyId(LayoutKeyLocator.locate(root, x, y))
    }

    private fun locateKeyFromSnapshot(keyboard: View, x: Float, y: Float): String? {
        val snapshot = keyHitSnapshot(keyboard) ?: return null
        val px = x.roundToInt()
        val py = y.roundToInt()
        for (index in snapshot.hits.indices.reversed()) {
            val hit = snapshot.hits[index]
            if (hit.rect.contains(px, py)) return hit.keyId
        }
        return null
    }

    private fun hasUsableKeyHitSnapshot(keyboard: View): Boolean =
        keyHitSnapshot(keyboard)?.hits?.isNotEmpty() == true

    private fun keyHitSnapshot(keyboard: View): KeyHitSnapshot? {
        if (!keyboard.isUsableKeyboardView()) return null
        val token = keyHitToken(keyboard)
        synchronized(keyHitSnapshots) {
            keyHitSnapshots[keyboard]?.let { cached ->
                if (cached.token == token) return cached
            }
        }
        val hits = buildKeyHits(keyboard)
        return KeyHitSnapshot(token, hits).also { snapshot ->
            synchronized(keyHitSnapshots) { keyHitSnapshots[keyboard] = snapshot }
        }
    }

    private fun buildKeyHits(keyboard: View): List<KeyHit> {
        val ids = LinkedHashSet<String>().apply {
            addAll(ActionConfig.actionSupportedKeyIdsForHook())
            add("space")
            add("dot")
        }
        val hits = ArrayList<KeyHit>(ids.size)
        ids.forEach { keyId ->
            if (keyId == "S1_recycleview") return@forEach
            val rect = runCatching { LayoutKeyLocator.keyRect(keyboard, keyId) }.getOrNull()
                ?: return@forEach
            if (rect.width() <= 1 || rect.height() <= 1) return@forEach
            val normalized = LayoutKeyLocator.normalizeKeyForKeyboard(keyboard, keyId) ?: keyId
            hits += KeyHit(normalized, Rect(rect))
        }
        return hits
    }

    private fun resolveActiveKeyboard(view: View): View? {
        if (isConcreteKeyboardTouchView(view)) return view
        val token = activeKeyboardToken(view)
        synchronized(activeKeyboardSnapshots) {
            activeKeyboardSnapshots[view]?.let { cached ->
                if (cached.token == token && cached.keyboard.isUsableKeyboardView()) {
                    return cached.keyboard
                }
            }
        }
        val found = LayoutKeyLocator.findActiveKeyboardView(view)?.takeIf { it.isUsableKeyboardView() }
        synchronized(activeKeyboardSnapshots) {
            if (found != null) {
                activeKeyboardSnapshots[view] = ActiveKeyboardSnapshot(found, token)
            } else {
                activeKeyboardSnapshots.remove(view)
            }
        }
        return found
    }

    private fun resolveKeyAfterDown(keyboard: View, event: MotionEvent, activeKeyboard: View): String? {
        val button = invokeNoArgCompatible(activeKeyboard, "getActionButton")
            ?: invokeMotionBooleanCompatible(activeKeyboard, "v1", event, false)
            ?: invokeMotionBooleanCompatible(activeKeyboard, "v1", event, true)
        if (button != null) {
            val direct = invokeNoArgCompatible(button, "K")?.toString()
            val normalized = LayoutKeyLocator.normalizeKeyForKeyboard(activeKeyboard, direct)
            if (normalized != null) return normalizeKeyId(normalized)
        }
        val index = event.actionIndex
        return locateKey(keyboard, event.getX(index), event.getY(index), activeKeyboard)
    }

    private fun invokeNoArgCompatible(receiver: Any, name: String): Any? {
        val method = findNoArgCompatibleMethod(receiver.javaClass, name) ?: return null
        return runCatching { method.invoke(receiver) }.getOrNull()
    }

    private fun invokeMotionBooleanCompatible(receiver: Any, name: String, event: MotionEvent, flag: Boolean): Any? {
        val method = findMotionBooleanCompatibleMethod(receiver.javaClass, name) ?: return null
        return runCatching { method.invoke(receiver, event, flag) }.getOrNull()
    }

    private fun findNoArgCompatibleMethod(owner: Class<*>, name: String): Method? =
        findCompatibleMethod(owner, name, "noargs") { method ->
            method.parameterTypes.isEmpty()
        }

    private fun findMotionBooleanCompatibleMethod(owner: Class<*>, name: String): Method? =
        findCompatibleMethod(owner, name, "motion_boolean") { method ->
            method.parameterTypes.size == 2 &&
                boxed(method.parameterTypes[0]).isAssignableFrom(MotionEvent::class.java) &&
                boxed(method.parameterTypes[1]).isAssignableFrom(Boolean::class.javaObjectType)
        }

    private fun findCompatibleMethod(
        owner: Class<*>,
        name: String,
        shape: String,
        matches: (Method) -> Boolean
    ): Method? {
        val signature = owner.name + "#" + name + "#" + shape
        compatibleMethods[signature]?.let { return it }
        if (missingCompatibleMethods.contains(signature)) return null
        var type: Class<*>? = owner
        while (type != null) {
            type.declaredMethods.firstOrNull { method ->
                method.name == name && !Modifier.isStatic(method.modifiers) && matches(method)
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

    private fun isConcreteKeyboardTouchView(view: View): Boolean =
        view.isUsableKeyboardView() && keyboardTouchClasses.any { it.isInstance(view) }

    private fun View.isUsableKeyboardView(): Boolean =
        isAttachedToWindow && isShown && visibility == View.VISIBLE && width > 0 && height > 0

    private fun activeKeyboardToken(view: View): ActiveKeyboardToken =
        ActiveKeyboardToken(
            rootIdentity = System.identityHashCode(view.rootView),
            width = view.width,
            height = view.height,
            measuredWidth = view.measuredWidth,
            measuredHeight = view.measuredHeight,
            childCount = (view as? ViewGroup)?.childCount ?: -1
        )

    private fun keyHitToken(view: View): KeyHitToken =
        KeyHitToken(
            rootIdentity = System.identityHashCode(view.rootView),
            keyboardIdentity = System.identityHashCode(view),
            className = view.javaClass.name,
            width = view.width,
            height = view.height,
            measuredWidth = view.measuredWidth,
            measuredHeight = view.measuredHeight,
            childCount = (view as? ViewGroup)?.childCount ?: -1
        )

    private fun dp(view: View, value: Int): Int =
        (value * view.resources.displayMetrics.density).roundToInt()

    private data class ActiveKeyboardToken(
        val rootIdentity: Int,
        val width: Int,
        val height: Int,
        val measuredWidth: Int,
        val measuredHeight: Int,
        val childCount: Int
    )

    private data class ActiveKeyboardSnapshot(
        val keyboard: View,
        val token: ActiveKeyboardToken
    )

    private data class KeyHitToken(
        val rootIdentity: Int,
        val keyboardIdentity: Int,
        val className: String,
        val width: Int,
        val height: Int,
        val measuredWidth: Int,
        val measuredHeight: Int,
        val childCount: Int
    )

    private data class KeyHitSnapshot(
        val token: KeyHitToken,
        val hits: List<KeyHit>
    )

    private data class KeyHit(
        val keyId: String,
        val rect: Rect
    )

    private data class ConfiguredBinding(
        val mode: String,
        val value: String,
        val up: Boolean,
        val normalizedAction: String = if (mode == ActionConfig.UP_MODE_ACTION) {
            ActionConfig.normalizeAction(value)
        } else {
            ""
        }
    ) {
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

    private data class KeyTouchConfig(
        val down: ConfiguredBinding,
        val up: ConfiguredBinding,
        val thresholdDp: Int
    )

    private data class TouchRuntimeSnapshot(
        val moduleActive: Boolean,
        val hasWork: Boolean,
        val debugLogEnabled: Boolean,
        val keyConfigs: Map<String, KeyTouchConfig>
    ) {
        fun keyConfig(keyId: String): KeyTouchConfig? = keyConfigs[keyId]
    }

    private data class TouchState(
        val pointerId: Int,
        val startX: Float,
        val startY: Float,
        val downTime: Long,
        val keyId: String?,
        val keyHeight: Float,
        val downBinding: ConfiguredBinding,
        val upBinding: ConfiguredBinding,
        val owner: KeyboardTouchOwnershipPolicy.Owner,
        val thresholdPx: Int,
        val armThresholdPx: Float,
        val swipeExecutionEnabled: Boolean,
        val qwertyKeyboard: Boolean,
        val gestureTracking: Boolean,
        var lastMoveX: Float = 0f,
        var lastMoveY: Float = 0f,
        var moveSelectActive: Boolean = false,
        var hostCanceled: Boolean = false,
        var triggered: Boolean = false
    )
}
