package com.kevcore.wetyper

import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import com.xposed.wetypehook.xposed.Log
import kotlin.math.abs
import kotlin.math.hypot

/**
 * 滑选 session driver with an immutable zero-width logical anchor.
 *
 * Idle -> PressPendingSelection -> ArmedWithVirtualAnchor -> DragSelecting -> Finished/Cancelled
 *
 * Never inserts sentinel characters. Local anchor/extent is authoritative while dragging;
 * host ExtractedText is used only to capture the initial cursor and to expand text bounds.
 * A moveselect action first enters Android text-selection mode, then sliding extends it.
 */
internal class ModernMoveSelectOverlay private constructor(
    context: android.content.Context,
    private val service: InputMethodService
) : View(context) {
    private val staleOverlayTimeoutMs = 12_000L
    private var lastX = 0f
    private var lastY = 0f
    private val horizontalThreshold = dp(15)
    private val verticalThreshold = dp(25)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat().coerceAtLeast(1f)
    private var rangeState: SelectionGesturePolicy.RangeState? = null
    private var gesture = SelectionGesturePolicy.GestureState()
    private var immutableAnchor: Int? = null
    private var selectionModeStarted = false

    init {
        setBackgroundColor(Color.TRANSPARENT)
        isClickable = true
        isFocusable = false
        // A moveselect action temporarily places a transparent panel over the
        // keyboard so the next press-and-slide can extend selection exclusively.
        addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                if (activeInstance === this@ModernMoveSelectOverlay) activeInstance = null
                removeOnAttachStateChangeListener(this)
            }
        })
        postDelayed({
            if (activeInstance === this && isAttachedToWindow) {
                onExternalUp(preserveSelection = hasEstablishedSelection())
            }
        }, staleOverlayTimeoutMs)
    }

    /** Mid-gesture bootstrap: first enter selection mode, then capture cursor as logical anchor. */
    fun bootstrapFromActiveGesture(x: Float, y: Float) {
        lastX = x
        lastY = y
        gesture = SelectionGesturePolicy.onDown(
            downX = x,
            downY = y,
            touchSlopPx = touchSlop,
            rival = SelectionGesturePolicy.RivalClaim.OrdinaryUpDownSwipe
        )
        val selectionMode = startInitialSelectionAction()
        val captured = captureVirtualAnchor()
        gesture = SelectionGesturePolicy.armVirtualAnchor(gesture, captured || selectionModeStarted)
        Log.i(
            "Diagnostic: Move-select initial-selection phase=${gesture.phase} " +
                "selectionMode=$selectionMode captured=$captured anchor=$immutableAnchor collapsed=${rangeState?.collapsed}"
        )
    }

    private fun startInitialSelectionAction(): Boolean {
        val connection = service.currentInputConnection ?: return false
        if (selectionModeStarted) return true
        val hadSelection = hostHasNonEmptySelection(connection)
        runCatching { connection.finishComposingText() }
        val started = runCatching {
            connection.performContextMenuAction(android.R.id.startSelectingText)
        }.getOrDefault(false) || runCatching {
            connection.performContextMenuAction(android.R.id.selectTextMode)
        }.getOrDefault(false)
        val captured = rangeState?.active == true || captureVirtualAnchor()
        val collapsedSelectionSeeded = if (!captured && !started) {
            seedCollapsedSelection(connection)
        } else false
        val recaptured = if (captured) true else captureVirtualAnchor()
        selectionModeStarted = hadSelection || started || recaptured || collapsedSelectionSeeded
        Log.i(
            "Diagnostic: Move-select start selection action " +
                "started=$started hadSelection=$hadSelection captured=$recaptured " +
                "collapsedSeeded=$collapsedSelectionSeeded"
        )
        return selectionModeStarted
    }

    private fun seedCollapsedSelection(connection: InputConnection): Boolean {
        val extracted = runCatching { connection.getExtractedText(ExtractedTextRequest(), 0) }
            .getOrNull() ?: return false
        val start = extracted.selectionStart
        val end = extracted.selectionEnd
        if (start < 0 || end < 0) return false
        val cursor = end.coerceAtLeast(start)
        return runCatching { connection.setSelection(cursor, cursor) }.getOrDefault(false)
    }

    private fun hostHasNonEmptySelection(connection: InputConnection): Boolean {
        val extracted = runCatching { connection.getExtractedText(ExtractedTextRequest(), 0) }
            .getOrNull() ?: return false
        return extracted.selectionStart >= 0 &&
            extracted.selectionEnd >= 0 &&
            extracted.selectionStart != extracted.selectionEnd
    }

    fun onExternalMove(x: Float, y: Float): Boolean {
        val distance = hypot(x - gesture.downX, y - gesture.downY)
        val armed = gesture.phase == SelectionGesturePolicy.Phase.ArmedWithVirtualAnchor ||
            gesture.phase == SelectionGesturePolicy.Phase.DragSelecting ||
            gesture.phase == SelectionGesturePolicy.Phase.SelectionEstablished
        val decision = SelectionGesturePolicy.onMove(
            state = gesture,
            selectionConfirmed = armed && rangeState?.active == true,
            distanceFromDownPx = distance
        )
        gesture = decision.next
        if (!decision.consumeMove) return false
        if (!decision.allowDrag) return true
        applyDragStep(x, y)
        return true
    }

    fun hasEstablishedSelection(): Boolean =
        rangeState?.hasSelection == true ||
            gesture.phase == SelectionGesturePolicy.Phase.SelectionEstablished ||
            gesture.phase == SelectionGesturePolicy.Phase.DragSelecting

    fun onExternalUp(preserveSelection: Boolean) {
        val expanded = rangeState?.hasSelection == true
        val preserve = preserveSelection && expanded
        gesture = if (preserveSelection) {
            SelectionGesturePolicy.onUp(gesture)
        } else {
            SelectionGesturePolicy.onCancel(gesture)
        }
        if (!preserve && rangeState?.collapsed == true) {
            // Keep host cursor as-is; do not rewrite selection.
            rangeState = SelectionGesturePolicy.cancel(rangeState)
        }
        removeSelf(clearGesture = !preserve)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val index = event.actionIndex
                bootstrapFromActiveGesture(event.getX(index), event.getY(index))
                return rangeState?.active == true || selectionModeStarted
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.actionIndex.coerceIn(0, event.pointerCount - 1)
                return onExternalMove(event.getX(index), event.getY(index))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                onExternalUp(preserveSelection = hasEstablishedSelection())
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                onExternalUp(preserveSelection = false)
                return true
            }
        }
        return true
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != VISIBLE && activeInstance === this) removeSelf(clearGesture = true)
    }

    private fun applyDragStep(x: Float, y: Float) {
        val dx = x - lastX
        val dy = y - lastY
        if (abs(dx) >= abs(dy)) {
            if (abs(dx) > horizontalThreshold) {
                extendBy(if (dx > 0f) 1 else -1)
                lastX = x
                lastY = y
            }
        } else if (abs(dy) > verticalThreshold) {
            // Vertical: approximate a line step by a larger extent jump when bounds allow.
            extendBy(if (dy > 0f) 8 else -8)
            lastX = x
            lastY = y
        }
    }

    private fun extendBy(delta: Int) {
        if (delta == 0) return
        val connection = service.currentInputConnection ?: return
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val steps = abs(delta).coerceAtMost(8)
        var changed = false
        repeat(steps) {
            if (sendShiftDirection(connection, keyCode)) changed = true
        }
        val hostRange = currentHostRange(connection)
        if (hostRange != null) {
            rangeState = hostRange
            gesture = SelectionGesturePolicy.markSelectionEstablished(gesture, hasNonEmptySelection = true)
            return
        }
        val current = rangeState ?: return
        val anchor = immutableAnchor ?: current.anchor
        val bounded = refreshBoundsPreservingAnchor(connection, current, anchor)
        val next = SelectionGesturePolicy.step(bounded, delta)
        if (next.extent == current.extent) return
        if (connection.setSelection(next.anchor, next.extent)) {
            rangeState = next
            gesture = SelectionGesturePolicy.markSelectionEstablished(
                gesture,
                hasNonEmptySelection = next.hasSelection || changed
            )
        }
    }

    private fun sendShiftDirection(connection: InputConnection, keyCode: Int): Boolean {
        val now = System.currentTimeMillis()
        return runCatching {
            val meta = KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
            val down = connection.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
            val up = connection.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
            down || up
        }.getOrDefault(false)
    }

    private fun captureVirtualAnchor(): Boolean {
        val connection = service.currentInputConnection ?: return false
        val extracted = connection.getExtractedText(ExtractedTextRequest(), 0) ?: return false
        val text = extracted.text ?: return false
        val textLength = text.length
        val start = extracted.selectionStart
        val end = extracted.selectionEnd
        val seeded = SelectionGesturePolicy.begin(
            textLength = textLength,
            startOffset = extracted.startOffset,
            selectionStart = start,
            selectionEnd = end
        ) ?: return false
        immutableAnchor = seeded.anchor
        rangeState = seeded
        // Do not insert zero-width characters / markers.
        return true
    }

    private fun currentHostRange(connection: InputConnection): SelectionGesturePolicy.RangeState? {
        val extracted = runCatching {
            connection.getExtractedText(ExtractedTextRequest(), 0)
        }.getOrNull() ?: return null
        val textLength = extracted.text?.length ?: return null
        val start = extracted.selectionStart
        val end = extracted.selectionEnd
        if (start < 0 || end < 0 || start == end) return null
        val anchor = immutableAnchor ?: (extracted.startOffset + start)
        val extent = extracted.startOffset + end
        val textStart = extracted.startOffset
        val textEnd = textStart + textLength
        immutableAnchor = anchor.coerceIn(textStart, textEnd)
        return SelectionGesturePolicy.RangeState(
            anchor = immutableAnchor ?: anchor,
            extent = extent.coerceIn(textStart, textEnd),
            textStart = textStart,
            textEnd = textEnd,
            active = true
        )
    }

    private fun refreshBoundsPreservingAnchor(
        connection: InputConnection,
        current: SelectionGesturePolicy.RangeState,
        anchor: Int
    ): SelectionGesturePolicy.RangeState {
        val extracted = runCatching {
            connection.getExtractedText(ExtractedTextRequest(), 0)
        }.getOrNull() ?: return current
        val textLength = extracted.text?.length ?: return current
        val textStart = extracted.startOffset
        val textEnd = textStart + textLength
        return current.copy(
            anchor = anchor,
            extent = current.extent.coerceIn(textStart, textEnd),
            textStart = textStart,
            textEnd = textEnd,
            active = true
        )
    }

    private fun removeSelf(clearGesture: Boolean = true) {
        // Leaving Android's text-selection drag mode alive makes the next keyboard swipe fall back
        // to the host cursor mover. Stop the mode even when preserving the selected range.
        service.currentInputConnection?.let { connection ->
            runCatching { connection.performContextMenuAction(android.R.id.stopSelectingText) }
        }
        if (clearGesture) {
            rangeState = SelectionGesturePolicy.cancel(rangeState)
            gesture = SelectionGesturePolicy.onCancel(gesture)
            immutableAnchor = null
        }
        selectionModeStarted = false
        activeInstance = null
        (parent as? ViewGroup)?.removeView(this)
    }

    private fun dp(value: Int): Float = value * resources.displayMetrics.density

    companion object {
        @Volatile
        private var activeInstance: ModernMoveSelectOverlay? = null

        @JvmStatic
        fun isActive(source: View?): Boolean {
            forgetDetachedActiveInstance()
            return findOverlay(source) != null || activeInstance?.isAttachedToWindow == true
        }

        @JvmStatic
        fun currentSession(): ModernMoveSelectOverlay? {
            forgetDetachedActiveInstance()
            return activeInstance
        }

        @JvmStatic
        fun dismiss(source: View?): Boolean {
            activeInstance?.removeSelf(clearGesture = true)
            activeInstance = null
            source ?: return false
            var current: View? = source
            var removed = false
            while (current != null) {
                val group = current as? ViewGroup
                if (group != null) {
                    for (index in group.childCount - 1 downTo 0) {
                        if (group.getChildAt(index) is ModernMoveSelectOverlay) {
                            group.removeViewAt(index)
                            removed = true
                        }
                    }
                }
                current = current.parent as? View
            }
            return removed
        }

        @JvmStatic
        fun activate(source: View?, service: InputMethodService?): Boolean =
            activateWithPointer(source, service, null, null)

        @JvmStatic
        fun activateWithPointer(
            source: View?,
            service: InputMethodService?,
            pointerX: Float?,
            pointerY: Float?
        ): Boolean {
            source ?: return false
            service ?: return false
            val root = source as? ViewGroup ?: source.parent as? ViewGroup ?: return false
            val existing = findOverlay(root)
            if (existing != null) {
                activeInstance = existing
                if (pointerX != null && pointerY != null) {
                    existing.bootstrapFromActiveGesture(pointerX, pointerY)
                }
                return existing.selectionModeStarted || existing.rangeState?.active == true
            }
            val overlay = ModernMoveSelectOverlay(source.context, service)
            // Keep overlay non-interactive; hooks own the pointer stream.
            root.addView(
                overlay,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            activeInstance = overlay
            if (pointerX != null && pointerY != null) {
                // New overlays must enter the same armed state as reused overlays. Without this
                // bootstrap the gesture remains Idle, so every later MOVE is passed back to the
                // host and 滑选 appears completely broken.
                overlay.bootstrapFromActiveGesture(pointerX, pointerY)
            } else {
                overlay.startInitialSelectionAction()
            }
            val ok = overlay.selectionModeStarted || overlay.rangeState?.active == true
            Log.i("Success: Modern swipe selection overlay waitingForDrag=$ok")
            if (!ok) {
                overlay.removeSelf(clearGesture = true)
            }
            return ok
        }

        private fun findOverlay(source: View?): ModernMoveSelectOverlay? {
            forgetDetachedActiveInstance()
            var current: View? = source
            while (current != null) {
                val group = current as? ViewGroup
                if (group != null) {
                    for (index in 0 until group.childCount) {
                        val child = group.getChildAt(index)
                        if (child is ModernMoveSelectOverlay) return child
                    }
                }
                current = current.parent as? View
            }
            return activeInstance
        }

        private fun forgetDetachedActiveInstance() {
            if (activeInstance?.isAttachedToWindow == false) activeInstance = null
        }
    }
}
