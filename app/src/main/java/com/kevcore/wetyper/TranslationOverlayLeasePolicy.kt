package com.kevcore.wetyper

/**
 * Models the host translation UI as an independent upward extension layer.
 *
 * Clipboard/common-phrase/emoji are mutually-exclusive base panels under the keyboard. The
 * translation UI is intentionally allowed to remain visible above any of those base panels, so
 * switching the base panel must not hide, detach, reset, or rebuild the translation extension.
 */
internal object TranslationOverlayLeasePolicy {
    enum class Layer { None, BasePanel, TranslationOverlay }
    enum class Event { TranslationShown, BasePanelShown, BasePanelHidden, BackPressed, TranslationExplicitClose, HostExitTranslation }

    data class State(
        val basePanelVisible: Boolean = false,
        val translationVisible: Boolean = false,
        val translationStateToken: String? = null
    )

    data class Decision(
        val state: State,
        val hideBasePanel: Boolean = false,
        val hideTranslationOverlay: Boolean = false,
        val mayRecreateTranslationOverlay: Boolean = false
    )

    data class Lease(val generation: Long, val overlayId: String, val stateToken: String?)

    fun classify(className: String?): Layer {
        val name = className.orEmpty().lowercase()
        return when {
            "translatingwhilewriting" in name -> Layer.TranslationOverlay
            "clipboard" in name || "customphrase" in name || "emoji" in name || "sticker" in name -> Layer.BasePanel
            else -> Layer.None
        }
    }

    fun activate(previous: Lease?, generation: Long, overlayId: String, stateToken: String?): Lease =
        Lease(generation, overlayId, stateToken ?: previous?.stateToken)

    fun acceptsCallback(lease: Lease?, generation: Long): Boolean = lease?.generation == generation

    fun reduce(state: State, event: Event, stateToken: String? = state.translationStateToken): Decision =
        when (event) {
            Event.TranslationShown -> Decision(
                state.copy(translationVisible = true, translationStateToken = stateToken),
                mayRecreateTranslationOverlay = false
            )
            Event.BasePanelShown -> Decision(
                state.copy(basePanelVisible = true),
                hideBasePanel = false,
                hideTranslationOverlay = false,
                mayRecreateTranslationOverlay = false
            )
            Event.BasePanelHidden -> Decision(state.copy(basePanelVisible = false))
            Event.BackPressed -> Decision(
                state.copy(basePanelVisible = false),
                hideBasePanel = state.basePanelVisible,
                hideTranslationOverlay = false,
                mayRecreateTranslationOverlay = false
            )
            Event.TranslationExplicitClose,
            Event.HostExitTranslation -> Decision(
                state.copy(translationVisible = false),
                hideTranslationOverlay = state.translationVisible,
                mayRecreateTranslationOverlay = false
            )
        }
}
