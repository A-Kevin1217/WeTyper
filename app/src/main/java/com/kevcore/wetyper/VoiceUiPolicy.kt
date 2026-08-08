package com.kevcore.wetyper

/** Contract for the decoded ImeVoiceView overlay; unknown signatures never receive mutations. */
internal object VoiceUiPolicy {
    const val ROOT_CLASS = "com.tencent.wetype.plugin.hld.voice.ImeVoiceView"
    // R.id.voice_input_view is obfuscated to the runtime resource entry name "afe".
    const val ROOT_ID = "afe"

    data class Decision(
        val numberKeysFollowVoiceEffect: Boolean,
        val drawModuleDownLabel: Boolean,
        val preserveHostAnchorAndCardGeometry: Boolean,
        val failClosed: Boolean
    )

    fun decide(rootClass: String?, rootId: String?, voiceVisible: Boolean): Decision {
        val verified = rootClass == ROOT_CLASS && rootId == ROOT_ID
        return Decision(verified && voiceVisible, !voiceVisible, true, !verified)
    }
}
