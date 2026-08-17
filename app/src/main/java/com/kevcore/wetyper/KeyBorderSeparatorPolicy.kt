package com.kevcore.wetyper

/** One narrow owner for separators which intentionally share the configured key-border ARGB. */
internal object KeyBorderSeparatorPolicy {
    const val T9_SYMBOL_DIVIDER_ATTR = "ime_color_09"
    const val T9_SYMBOL_DIVIDER_DRAWER_TYPE = "handwriteType"

    enum class ExpandedRole { SelectedPinyinSeparator, FirstStrokeSeparator }

    data class ExpandedCandidate(
        val idName: String?,
        val className: String?,
        val directChildOfCarrier: Boolean,
        val betweenVerifiedPinyinRailAndWordGrid: Boolean,
        val insideHorizontalCandidateRow: Boolean = false
    )

    data class FirstStrokeCandidate(
        val idName: String?,
        val className: String?,
        val directChildOfVerifiedStrokeRow: Boolean,
        val adjacentVerifiedStrokeItemCount: Int,
        val insideVerifiedStrokeFilter: Boolean,
        val insideHorizontalCandidateRow: Boolean = false
    )

    /** Pure form used by focused tests; ARGB (including alpha) is deliberately returned verbatim. */
    fun configuredColor(dark: Boolean, lightArgb: Int, darkArgb: Int): Int =
        if (dark) darkArgb else lightArgb

    /**
     * The stable host R.id name is preferred by the runtime resolver. A 3.5.2 obfuscated name is
     * accepted only after the same direct-child and sibling structure has been proved unique.
     */
    fun classifyExpanded(candidate: ExpandedCandidate): ExpandedRole? {
        if (candidate.insideHorizontalCandidateRow ||
            candidate.className != "android.view.View" ||
            !candidate.directChildOfCarrier ||
            !candidate.betweenVerifiedPinyinRailAndWordGrid
        ) return null
        return if (candidate.idName in setOf("alternative_py_divider", "aey")) {
            ExpandedRole.SelectedPinyinSeparator
        } else null
    }

    fun uniqueExpanded(candidates: List<ExpandedCandidate>): Int? {
        val matches = candidates.indices.filter { classifyExpanded(candidates[it]) != null }
        return matches.singleOrNull()
    }

    fun classifyFirstStroke(candidate: FirstStrokeCandidate): ExpandedRole? {
        if (candidate.insideHorizontalCandidateRow ||
            candidate.className != "android.view.View" ||
            !candidate.insideVerifiedStrokeFilter ||
            !candidate.directChildOfVerifiedStrokeRow ||
            candidate.adjacentVerifiedStrokeItemCount !in 1..2
        ) return null
        return if (firstStrokeSlot(candidate.idName) != null) ExpandedRole.FirstStrokeSeparator else null
    }

    /** Every official divider must resolve once; duplicate identities or unknown extras fail closed. */
    fun uniqueFirstStroke(candidates: List<FirstStrokeCandidate>): List<Int>? {
        val matches = candidates.indices.filter { classifyFirstStroke(candidates[it]) != null }
        val slots = matches.mapNotNull { firstStrokeSlot(candidates[it].idName) }
        if (matches.size != 7 || slots.toSet().size != 7) return null
        return matches
    }

    fun isScopedT9SymbolDividerAttr(fieldName: String?): Boolean =
        fieldName == T9_SYMBOL_DIVIDER_ATTR

    fun isScopedT9SymbolDividerDrawerType(drawerType: String?): Boolean =
        drawerType == T9_SYMBOL_DIVIDER_DRAWER_TYPE

    fun isT9SymbolDividerKeyboardClass(className: String?): Boolean {
        val name = className ?: return false
        if (name.contains(".candidate.") || name.contains(".alternative.") || name.contains(".alternativet9.")) {
            return false
        }
        val simpleName = name.substringAfterLast('.')
        return simpleName.contains("T9") &&
            simpleName.contains("Keyboard") &&
            !simpleName.contains("SymbolKeyboard") &&
            !simpleName.contains("NumberSymbolKeyboard")
    }

    fun isT9SymbolDividerKeyboardHostClass(
        className: String?,
        semanticDrawerTypeVerified: Boolean
    ): Boolean {
        if (isT9SymbolDividerKeyboardClass(className)) return true
        if (!semanticDrawerTypeVerified) return false
        val name = className ?: return false
        val simpleName = name.substringAfterLast('.')
        if (simpleName.any { it == '$' }) return false
        if (simpleName.length in 1..2 && simpleName.all { it in 'a'..'z' }) return true
        return isT9SymbolDividerKeyboardClass(className)
    }

    private fun firstStrokeSlot(idName: String?): Int? = when (idName) {
        "stroke_expand_divider", "a9q" -> 0
        "stroke_divider_1", "a9k" -> 1
        "stroke_divider_2", "a9l" -> 2
        "stroke_divider_3", "a9m" -> 3
        "stroke_divider_4", "a9n" -> 4
        "stroke_divider_5", "a9o" -> 5
        "stroke_divider_6", "a9p" -> 6
        else -> null
    }
}
