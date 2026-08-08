package com.kevcore.wetyper

/**
 * Single-owner policy for host keyboard key surfaces.
 *
 * WeTyper may color confirmed host fill, pressed, shadow, border, text and icon layers by replacing the
 * host's existing color resources. It still must not introduce a second background drawable; the
 * host skin remains the shape and state-list owner.
 */
object KeySurfaceOwnershipPolicy {
    enum class Layer { Fill, PressedFill, Shadow, Border, Foreground }
    enum class Owner { Host, Module }

    fun owner(layer: Layer): Owner = when (layer) {
        Layer.Fill,
        Layer.PressedFill,
        Layer.Shadow,
        Layer.Border,
        Layer.Foreground -> Owner.Module
    }

    fun shouldOverrideHostColor(layer: Layer): Boolean = owner(layer) == Owner.Module

    fun permitsAdditionalBackgroundDrawable(layer: Layer): Boolean = false
}
