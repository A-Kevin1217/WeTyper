package com.kevcore.wetyper

/**
 * Data-only replacement policy for custom long-press symbols.
 *
 * The host owns long-press popup geometry and presentation state: expansion direction, anchor,
 * gravity, candidate-order direction, RTL/layoutDirection, edge avoidance and final positioning.
 * WeTyper may replace only the candidate text/data handed back from MoreSymbolUtil. This policy is
 * deliberately free of orientation/gravity/anchor concepts so runtime hooks cannot accidentally
 * persist direction state when custom symbols are configured or later restored to defaults.
 */
object LongPressSymbolReplacementPolicy {
    private val qwertyKeys = ('a'..'z').flatMap { letter ->
        listOf("S2_key_$letter", "S3_key_$letter")
    }.toSet()
    private val t9Keys = (1..9).map { "S1_key_$it" }.toSet()
    private val strokeKeys = setOf(
        "S7_key_1", "S7_key_2", "S7_key_3", "S7_key_4", "S7_key_5",
        "S7_key_star", "S7_key_symbol", "S7_key_comma", "S7_key_abc",
        "S7_key_6", "S7_key_7", "S7_key_8", "S7_key_9", "abc"
    )

    data class Plan(
        val symbols: List<String>,
        val originalCount: Int,
        val highlightByMethod: Map<String, Int>
    ) {
        /**
         * Reuse the host item at the same logical index only to retain non-directional data such as
         * the original key text (`oriText`). Runtime replacement intentionally resets icon/divider/
         * action flags so a text custom symbol cannot inherit host switch/action semantics that would
         * change commit behavior or visual direction cues.
         */
        fun templateIndexFor(replacementIndex: Int): Int? {
            if (originalCount <= 0 || replacementIndex < 0) return null
            return replacementIndex.coerceAtMost(originalCount - 1)
        }
    }

    fun plan(
        keyId: String?,
        originalCount: Int,
        customSymbols: List<String>,
        originalHighlightByMethod: Map<String, Int> = emptyMap()
    ): Plan {
        val symbols = customSymbols.map(String::trim).filter(String::isNotEmpty)
        return Plan(
            symbols = symbols,
            originalCount = originalCount.coerceAtLeast(0),
            highlightByMethod = mappedHighlightByMethod(originalHighlightByMethod, symbols.size)
        )
    }

    fun mappedHighlightByMethod(
        originalHighlightByMethod: Map<String, Int>,
        replacementCount: Int
    ): Map<String, Int> {
        if (replacementCount <= 0) return emptyMap()
        return originalHighlightByMethod.mapNotNull { (method, index) ->
            index.takeIf { it >= 0 }?.coerceAtMost(replacementCount - 1)?.let { method to it }
        }.toMap()
    }

    fun supportedKeyForContract(keyId: String?): Boolean = keyId in qwertyKeys || keyId in t9Keys || keyId in strokeKeys
}
