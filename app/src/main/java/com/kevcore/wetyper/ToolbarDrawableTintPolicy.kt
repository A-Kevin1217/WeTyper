package com.kevcore.wetyper

/** Fail-closed resource and scope policy for host toolbar XML drawables. */
object ToolbarDrawableTintPolicy {
    enum class Layer { BACKGROUND, FOREGROUND }

    data class ResourceIdentity(
        val type: String?,
        val entryName: String?,
        val xmlPath: String? = null,
        val resourceName: String? = null
    )

    fun isToolbarCandidate(identity: ResourceIdentity): Boolean {
        val type = identity.type?.lowercase() ?: return false
        if (type != "drawable" && type != "mipmap") return false
        val entry = identity.entryName?.lowercase() ?: return false
        if (entry in EXCLUDED_ENTRIES) return false
        return entry.startsWith("icon_toolbar_") || entry.startsWith("icon_custom_toolbar_")
    }

    private val EXCLUDED_ENTRIES = setOf(
        "icon_app_setting_custom_toolbar",
        "icon_setup_custom_toolbar"
    )

    fun shouldTint(
        identity: ResourceIdentity,
        inImeToolbarScope: Boolean,
        targetLayerConfirmed: Boolean
    ): Boolean = inImeToolbarScope && targetLayerConfirmed && isToolbarCandidate(identity)

    fun composeArgb(color: Int, alpha: Int): Int =
        (alpha.coerceIn(0, 255) shl 24) or (color and 0x00ffffff)

    /** Keeps state ownership in the original Drawable; only tint values are supplied. */
    fun stateTintColors(argb: Int): IntArray {
        val alpha = argb ushr 24
        val rgb = argb and 0x00ffffff
        return intArrayOf(
            (((alpha * 0.38f).toInt().coerceIn(0, 255)) shl 24) or rgb,
            argb,
            argb
        )
    }
}
