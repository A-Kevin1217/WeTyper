package com.kevcore.wetyper

import java.util.concurrent.atomic.AtomicBoolean

/** Pure, deterministic startup-motion selection. Material recovery is deliberately separate. */
internal object StartupMotionPolicy {
    enum class Mode { Full, Simplified, Fade, None }

    data class Input(
        val renderQuality: Int,
        /** The persisted settings_motion_speed value (0=fast, 1=balanced, 2=graceful). */
        val motionSpeed: Int,
        val reduceMotion: Boolean,
        val animationsEnabled: Boolean,
        val powerSave: Boolean,
        val capable: Boolean,
        val coldStart: Boolean
    )

    fun decide(input: Input): Mode {
        if (!input.coldStart || !input.animationsEnabled) return Mode.None
        if (input.reduceMotion || input.powerSave || !input.capable) return Mode.Fade
        val render = input.renderQuality.coerceIn(0, 2)
        val motion = input.motionSpeed.coerceIn(0, 2)
        return when {
            render == 2 && motion == 2 -> Mode.Full
            render >= 1 && motion >= 1 -> Mode.Simplified
            else -> Mode.Fade
        }
    }
}

/** Process-local gate: only the first genuinely new SettingsActivity can claim full entrance. */
internal object StartupColdStartGate {
    private val claimed = AtomicBoolean(false)

    fun claim(hasSavedInstanceState: Boolean): Boolean =
        !hasSavedInstanceState && claimed.compareAndSet(false, true)
}
