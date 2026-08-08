package com.kevcore.wetyper

/**
 * Secondary/down-label ownership verified against WeChat Input 3.5.2 (1268_32).
 *
 * Host evidence: S1 keys use drawerType=floatType. KeyboardView.onDraw owns the canvas and calls
 * ButtonDrawer once per visible ImeButton. Current 3.5.x can switch the concrete per-key drawer
 * when a key enters pressed/feedback state, so the preferred runtime owner is ButtonDrawer itself.
 * Older builds without that wrapper fall back to the bounded, APK-observed drawmethod family.
 * Reconstructing labels from another root pass creates a second owner and is forbidden.
 */
internal object DownLabelOwnershipPolicy {
    enum class RenderSource {
        PerKeyLocalCanvas,
        T9KeyboardRootLocalCanvas,
        KeyboardRootFallbackLocalCanvas,
        KeyboardRootLocalCanvas,
        StrokeRootLocalCanvas,
        Unknown
    }
    enum class HostSecondaryRole { ConfirmedAbsent, Present, Unknown }

    enum class KeyRole { S1T9FloatKey, QwertyFloatKey, StrokeKey, Unsupported }

    val stablePerKeyDrawerSimpleNames: Set<String> =
        setOf("b", "c", "d", "e", "f", "g", "h", "i", "k", "l")

    fun isStablePerKeyDrawer(simpleName: String?): Boolean =
        simpleName in stablePerKeyDrawerSimpleNames

    fun keyRole(keyId: String?): KeyRole = when {
        keyId?.matches(Regex("S1_key_[1-9]")) == true -> KeyRole.S1T9FloatKey
        keyId?.matches(Regex("S(2|3|9|17)_key_[a-z]")) == true -> KeyRole.QwertyFloatKey
        keyId?.startsWith("S7_key_") == true -> KeyRole.StrokeKey
        else -> KeyRole.Unsupported
    }

    /** S1/QWERTY are proven per-key owners; the separately verified stroke path remains root-local. */
    fun verifiedSource(keyId: String?): RenderSource = when (keyRole(keyId)) {
        KeyRole.S1T9FloatKey, KeyRole.QwertyFloatKey -> RenderSource.PerKeyLocalCanvas
        KeyRole.StrokeKey -> RenderSource.StrokeRootLocalCanvas
        KeyRole.Unsupported -> RenderSource.Unknown
    }

    fun shouldOverlay(
        moduleOwnsLabel: Boolean,
        source: RenderSource,
        hostSecondaryRole: HostSecondaryRole,
        keyId: String? = null
    ): Boolean {
        if (!moduleOwnsLabel || hostSecondaryRole != HostSecondaryRole.ConfirmedAbsent) return false
        if (source == RenderSource.T9KeyboardRootLocalCanvas ||
            source == RenderSource.KeyboardRootLocalCanvas ||
            source == RenderSource.KeyboardRootFallbackLocalCanvas ||
            source == RenderSource.Unknown
        ) {
            return false
        }
        return keyId == null || verifiedSource(keyId) == source
    }
}
