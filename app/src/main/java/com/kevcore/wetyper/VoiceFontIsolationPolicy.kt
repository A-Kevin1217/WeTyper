package com.kevcore.wetyper

/**
 * Contract boundary for font replacement while the host is in voice-to-text mode.
 *
 * Voice mode visibility, alpha, text, color and drawable state belong to the host. WeTyper's
 * font features may only substitute Typeface/Paint.typeface on already-authoritative draw paths.
 * In particular, decimal key labels must not be picked up by generic text-view scans. They may,
 * however, follow the same verified self-draw/typeface path as other keys during long-press-space
 * voice input, while alpha, visibility, text view state, color and drawable state stay host-owned.
 */
object VoiceFontIsolationPolicy {
    enum class FontMode { Disabled, System, Custom }
    enum class VoiceTransition { Enter, Exit, Cancel, KeyboardSwitch }
    enum class KeyboardLayout { Qwerty, T9, Numeric, Unknown }

    data class MutationScope(
        val mayReplaceTypeface: Boolean,
        val mayMutateAlpha: Boolean,
        val mayMutateVisibility: Boolean,
        val mayMutateText: Boolean,
        val mayMutateColor: Boolean,
        val mayMutateDrawableState: Boolean,
        val maySaveOrRestoreHostVoiceState: Boolean,
        val failClosed: Boolean
    )

    fun fontMutationScope(
        mode: FontMode,
        layout: KeyboardLayout,
        keyId: String?,
        voiceActive: Boolean,
        hostResourceSignatureKnown: Boolean
    ): MutationScope {
        val enabled = mode != FontMode.Disabled
        val knownLayout = layout != KeyboardLayout.Unknown && hostResourceSignatureKnown
        return MutationScope(
            mayReplaceTypeface = enabled && knownLayout,
            mayMutateAlpha = false,
            mayMutateVisibility = false,
            mayMutateText = false,
            mayMutateColor = false,
            mayMutateDrawableState = false,
            maySaveOrRestoreHostVoiceState = false,
            failClosed = !knownLayout
        )
    }

    fun preservesHostVoiceStateForNumberKey(
        mode: FontMode,
        transition: VoiceTransition,
        layout: KeyboardLayout,
        keyId: String?,
        hostResourceSignatureKnown: Boolean
    ): Boolean {
        val scope = fontMutationScope(
            mode = mode,
            layout = layout,
            keyId = keyId,
            voiceActive = true,
            hostResourceSignatureKnown = hostResourceSignatureKnown
        )
        return isNumberKey(layout, keyId) &&
            transition in VoiceTransition.values() &&
            !scope.mayMutateAlpha &&
            !scope.mayMutateVisibility &&
            !scope.mayMutateText &&
            !scope.mayMutateColor &&
            !scope.mayMutateDrawableState &&
            !scope.maySaveOrRestoreHostVoiceState
    }

    fun isNumberKey(layout: KeyboardLayout, keyId: String?): Boolean {
        val id = keyId.orEmpty()
        return when (layout) {
            KeyboardLayout.Qwerty -> id.matches(Regex("S(2|3|9|17)_key_[0-9]"))
            KeyboardLayout.T9 -> id.matches(Regex("S(1|7|8|27)_key_[0-9]"))
            KeyboardLayout.Numeric -> id.matches(Regex("S(4|5|12|13|26|28)_key_[0-9]"))
            KeyboardLayout.Unknown -> false
        }
    }
}
