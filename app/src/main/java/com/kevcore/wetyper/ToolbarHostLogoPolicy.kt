package com.kevcore.wetyper

/** Exact, fail-closed ownership and tint policy for WeType 3.5.2's candidate-bar host Logo. */
object ToolbarHostLogoPolicy {
    const val LOGO_VIEW_ID = 2131297067
    const val LOGO_PARENT_ID = 2131297066
    const val CANDIDATE_VIEW_CLASS = "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"

    val HOST_LOGO_DRAWABLE_NAMES: Set<String> = setOf(
        "ime_logo_green",
        "ime_logo_green_dark",
        "icon_logo_grey",
        "icon_logo_grey_dark"
    )

    data class Identity(
        val viewId: Int,
        val directParentId: Int?,
        val ancestorClassNames: List<String>
    )

    fun isExactHostLogo(
        identity: Identity,
        expectedViewId: Int = LOGO_VIEW_ID,
        expectedParentId: Int = LOGO_PARENT_ID
    ): Boolean =
        identity.viewId == expectedViewId &&
            identity.directParentId == expectedParentId &&
            identity.ancestorClassNames.any { ancestor ->
                ancestor == CANDIDATE_VIEW_CLASS ||
                    ancestor.startsWith(CANDIDATE_VIEW_CLASS)
            }

    fun isHostLogoDrawable(entryName: String?): Boolean =
        entryName?.lowercase() in HOST_LOGO_DRAWABLE_NAMES

    fun composeArgb(color: Int, alpha: Int): Int =
        (alpha.coerceIn(0, 255) shl 24) or (color and 0x00ffffff)

    /**
     * One tint value per retained Android state: disabled, pressed, selected, activated, enabled,
     * and default. State ownership stays on the host views/drawables; only alpha is derived here.
     */
    fun stateTintColors(argb: Int): IntArray {
        val alpha = argb ushr 24
        val rgb = argb and 0x00ffffff
        fun withAlpha(factor: Float): Int =
            ((alpha * factor).toInt().coerceIn(0, 255) shl 24) or rgb
        return intArrayOf(
            withAlpha(0.38f),
            withAlpha(0.82f),
            argb,
            argb,
            argb,
            argb
        )
    }
}
