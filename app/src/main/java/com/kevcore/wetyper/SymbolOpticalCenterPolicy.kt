package com.kevcore.wetyper

/**
 * Optical X corrections for full-width CJK punctuation, distilled from the host self-draw
 * drawers (`drawmethod.b/f/h/i`). Paint is CENTER-aligned; some glyphs still look shifted
 * because of asymmetric ink, so the reference applies a small horizontal nudge.
 *
 * Values are in px-like host units (reference used ±0x12 / ±0x11). Callers may scale by
 * density when the current paint size diverges strongly from the host default.
 */
object SymbolOpticalCenterPolicy {
    private val shiftRight = setOf(
        "；", "：", "】", "」", "》", "）", "］", "｝", "〗", "』", "〉", "〕",
        "、", "？", "！"
    )
    private val shiftLeft = setOf(
        "【", "《", "（", "「", "［", "｛", "〖", "『", "〈", "〔"
    )

    /** Host drawer default nudge magnitude (see smali const/16 0x12). */
    const val DEFAULT_NUDGE_PX = 18f

    fun horizontalNudgePx(text: CharSequence?, magnitudePx: Float = DEFAULT_NUDGE_PX): Float {
        val value = text?.toString() ?: return 0f
        if (value.length != 1) return 0f
        return when (value) {
            in shiftRight -> magnitudePx
            in shiftLeft -> -magnitudePx
            else -> 0f
        }
    }

    fun shouldAdjust(text: CharSequence?): Boolean = horizontalNudgePx(text) != 0f
}
