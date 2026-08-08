package com.kevcore.wetyper

internal object PanelIsolationAcceptancePolicy {
    data class RoutingDecision(
        val mayApplyPanelBackground: Boolean,
        val mayHideUnderlayMainKeyboard: Boolean,
        val mayMutateWindowOrParent: Boolean,
        val scope: Scope
    )

    enum class Scope { ConfirmedActiveRootOnly, None }

    fun decision(
        kind: PanelLayerIsolationPolicy.PanelKind,
        panelConfirmed: Boolean
    ): RoutingDecision {
        if (!panelConfirmed || kind == PanelLayerIsolationPolicy.PanelKind.Unknown) {
            return RoutingDecision(false, false, false, Scope.None)
        }
        return when (kind) {
            PanelLayerIsolationPolicy.PanelKind.Clipboard,
            PanelLayerIsolationPolicy.PanelKind.Emoji -> RoutingDecision(
                mayApplyPanelBackground = true,
                mayHideUnderlayMainKeyboard = true,
                mayMutateWindowOrParent = false,
                scope = Scope.ConfirmedActiveRootOnly
            )
            PanelLayerIsolationPolicy.PanelKind.KeyboardLayoutSelector,
            PanelLayerIsolationPolicy.PanelKind.KeyboardManager -> RoutingDecision(
                mayApplyPanelBackground = true,
                mayHideUnderlayMainKeyboard = false,
                mayMutateWindowOrParent = false,
                scope = Scope.ConfirmedActiveRootOnly
            )
            else -> RoutingDecision(false, false, false, Scope.None)
        }
    }
}
