package com.kevcore.wetyper

import android.os.SystemClock
import android.view.View
import java.util.Locale

/**
 * Pure haptic coverage and duplicate-suppression rules.
 *
 * Runtime hooks may see the same physical tap through multiple host surfaces (for example a
 * RecyclerView item view and its candidate container). The policy keeps the semantic owner at the
 * earliest concrete click/touch entry and suppresses only near-simultaneous duplicate click hooks;
 * keyboard DOWN/UP streams remain stage-aware in ModernSwipeHooks/ModernFeedbackRuntime.
 */
internal object HapticFeedbackPolicy {
    const val CLICK_DEDUP_WINDOW_MS: Long = 72L

    enum class Surface { Keyboard, Candidate, ExpandedCandidate, FloatingKeyboard, Toolbar, Unknown }
    enum class KeyArea { Ordinary, Function, Space, Delete, Send, Candidate, ExpandedCandidate, Toolbar, Unknown }

    data class Target(val surface: Surface, val area: KeyArea, val syntheticKeyId: String)

    fun classifyKeyboardKey(keyId: String?, floating: Boolean = false): Target? {
        val normalized = keyId.orEmpty().trim()
        if (normalized.isBlank()) return null
        val area = when (KeyFeedbackSlot.classify(normalized)) {
            KeyFeedbackSlot.SPACE -> KeyArea.Space
            KeyFeedbackSlot.DELETE -> KeyArea.Delete
            KeyFeedbackSlot.SEND -> KeyArea.Send
            KeyFeedbackSlot.FUNCTION -> KeyArea.Function
            KeyFeedbackSlot.NORMAL -> KeyArea.Ordinary
        }
        return Target(
            surface = if (floating) Surface.FloatingKeyboard else Surface.Keyboard,
            area = area,
            syntheticKeyId = normalized
        )
    }

    fun classifyClickView(className: String?, ancestorClassNames: List<String>): Target? {
        val chain = sequenceOf(className.orEmpty()) + ancestorClassNames.asSequence()
        val names = chain.filter { it.isNotBlank() }.toList()
        if (names.isEmpty()) return null
        if (names.any(::isKeyboardClassName)) return null
        return when {
            names.any(::isExpandedCandidateClassName) -> Target(
                Surface.ExpandedCandidate,
                KeyArea.ExpandedCandidate,
                "expanded_candidate_click"
            )
            names.any(::isCandidateClassName) -> Target(
                Surface.Candidate,
                KeyArea.Candidate,
                "candidate_click"
            )
            names.any(::isToolbarClassName) -> Target(
                Surface.Toolbar,
                KeyArea.Toolbar,
                "toolbar_click"
            )
            else -> null
        }
    }

    fun shouldEmitClick(nowMs: Long, lastMs: Long): Boolean =
        lastMs <= 0L || nowMs < lastMs || nowMs - lastMs >= CLICK_DEDUP_WINDOW_MS

    fun now(): Long = SystemClock.uptimeMillis()

    private fun isKeyboardClassName(name: String): Boolean =
        HostKeyboardTouchEntryPolicy.isKnownKeyboardClassName(name) ||
            name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.") &&
            (name.contains("Keyboard") || name.endsWith(".n") || name.endsWith(".b") || name.endsWith(".c"))

    private fun isCandidateClassName(name: String): Boolean =
        name == "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView" ||
            name.startsWith("com.tencent.wetype.plugin.hld.candidate.") ||
            name.lowercase(Locale.ROOT).contains("candidate")

    private fun isExpandedCandidateClassName(name: String): Boolean =
        name == "com.tencent.wetype.plugin.hld.keyboard.S6AlternativeWordsKeyboard" ||
            name == "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordsPanel" ||
            name.startsWith("com.tencent.wetype.plugin.hld.alternative.") ||
            name.startsWith("com.tencent.wetype.plugin.hld.alternativet9.")

    private fun isToolbarClassName(name: String): Boolean =
        name.startsWith("com.tencent.wetype.plugin.hld.toolbar.") ||
            name.contains("Toolbar", ignoreCase = true)
}
