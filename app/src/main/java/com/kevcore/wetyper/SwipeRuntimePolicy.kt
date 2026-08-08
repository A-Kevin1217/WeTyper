package com.kevcore.wetyper

import android.view.View
import java.util.Locale

object SwipeRuntimePolicy {
    data class Decision(
        val swipeExecutionEnabled: Boolean,
        val externalDisplayEnabled: Boolean,
        val touchPassthroughOnly: Boolean,
        val animatedImagesEnabled: Boolean,
        val reason: String
    )

    private val handwritingLayoutPrefixes = setOf("S27_", "S28_")
    private val handwritingClassTokens = listOf("handwrite", "handwriting", "writeword", "strokehand")
    private val voiceClassTokens = listOf("voice", "speech", "asr", "dictation")

    fun keyAllowsSwipeAndDisplay(keyId: String?): Boolean = keyId != null &&
        handwritingLayoutPrefixes.none { keyId.startsWith(it) }

    fun decide(
        keyId: String?,
        view: View?,
        moduleActive: Boolean,
        keyboardVisible: Boolean = view?.isShown ?: true,
        voiceUiVisible: Boolean = hasVoiceUi(view),
        layoutSwitching: Boolean = false
    ): Decision {
        if (!moduleActive) return Decision(false, false, true, false, "module-disabled")
        if (layoutSwitching) return Decision(false, false, true, false, "layout-switching")
        if (!keyboardVisible) return Decision(false, false, true, false, "keyboard-hidden")
        if (voiceUiVisible) return Decision(false, false, true, false, "voice-ui")
        if (!keyAllowsSwipeAndDisplay(keyId) || hasHandwritingUi(view)) {
            return Decision(false, false, true, false, "handwriting")
        }
        return Decision(true, true, false, true, "enabled")
    }

    fun hasVoiceUi(view: View?): Boolean = containsClassToken(view, voiceClassTokens)

    fun hasHandwritingUi(view: View?): Boolean = containsClassToken(view, handwritingClassTokens)

    private fun containsClassToken(view: View?, tokens: List<String>): Boolean {
        var current = view
        var depth = 0
        while (current != null && depth++ < 12) {
            val name = current.javaClass.name.lowercase(Locale.ROOT)
            if (tokens.any { name.contains(it) }) return true
            val parent = current.parent
            current = parent as? View
        }
        return false
    }
}
