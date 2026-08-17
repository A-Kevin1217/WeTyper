package com.kevcore.wetyper

import java.util.Locale

/** Fail-closed scope policy for the self-drawn candidate pill appearance hooks. */
object CandidateAppearanceScopePolicy {
    private const val CANDIDATE_ITEM_CONTAINER = "candidate_item_container_rl"
    private const val CANDIDATE_ITEM_TEXT = "candidate_item_text"

    private val excludedHints = listOf(
        "number",
        "numeric",
        "symbol",
        "punctuation",
        "emoji",
        "toolbar",
        "setting",
        "expand",
        "expanded",
        "more",
        "arrow",
        "fold",
        "unfold",
        "collapse",
        "top_row",
        "toprow",
        "symbol_bar",
        "number_bar",
        "digit",
        "keyboard",
        "key_container",
        "s4_symbol_key_container",
        "symbol_key"
    )

    fun acceptsCandidateItemContainer(
        idMatches: Boolean,
        resourceEntryName: String?,
        isTextView: Boolean
    ): Boolean {
        if (!idMatches || isTextView) return false
        val entry = resourceEntryName ?: return false
        return entry == CANDIDATE_ITEM_CONTAINER
    }

    fun acceptsCandidateItemContainerByStructure(
        idMatches: Boolean,
        resourceEntryName: String?,
        isTextView: Boolean,
        isSelfDrawCandidateView: Boolean,
        verifiedCandidateTree: Boolean
    ): Boolean {
        if (acceptsCandidateItemContainer(idMatches, resourceEntryName, isTextView)) return true
        return idMatches &&
            resourceEntryName == null &&
            !isTextView &&
            isSelfDrawCandidateView &&
            verifiedCandidateTree
    }

    fun acceptsCandidateItemText(
        idMatches: Boolean,
        resourceEntryName: String?,
        isTextView: Boolean
    ): Boolean {
        if (!idMatches || !isTextView) return false
        val entry = resourceEntryName ?: return false
        return entry == CANDIDATE_ITEM_TEXT
    }

    fun hasCandidateItemSemanticResource(resourceEntryName: String?): Boolean =
        resourceEntryName == CANDIDATE_ITEM_CONTAINER || resourceEntryName == CANDIDATE_ITEM_TEXT

    fun rejectsViewHint(className: String?, resourceEntryName: String?): Boolean =
        containsExcludedHint(className) || containsExcludedHint(resourceEntryName)

    fun acceptsCandidateTree(
        classNamesFromSelfToRoot: Sequence<String>,
        resourceEntryNamesFromSelfToRoot: Sequence<String?>,
        candidateViewClass: String,
        candidateScrollViewClass: String,
        maxDepth: Int = 12
    ): Boolean {
        val classes = classNamesFromSelfToRoot.iterator()
        val entries = resourceEntryNamesFromSelfToRoot.iterator()
        var depth = 0
        while (classes.hasNext() && entries.hasNext() && depth < maxDepth) {
            val className = classes.next()
            val entryName = entries.next()
            if (rejectsViewHint(className, entryName)) return false
            if (className == candidateViewClass || className == candidateScrollViewClass) return true
            depth++
        }
        return false
    }

    fun acceptsBoundCandidateItemTree(
        classNamesFromSelfToRoot: Sequence<String>,
        resourceEntryNamesFromSelfToRoot: Sequence<String?>,
        candidateViewClass: String,
        candidateScrollViewClass: String,
        candidateSelfViewPackage: String,
        maxDepth: Int = 14
    ): Boolean {
        val classes = classNamesFromSelfToRoot.iterator()
        val entries = resourceEntryNamesFromSelfToRoot.iterator()
        var depth = 0
        var sawSemanticCandidateResource = false
        var sawSelfDrawCandidate = false
        var sawScrollView = false
        var sawCandidateView = false
        while (classes.hasNext() && entries.hasNext() && depth < maxDepth) {
            val className = classes.next()
            val entryName = entries.next()
            if (rejectsViewHint(className, entryName)) return false
            if (hasCandidateItemSemanticResource(entryName)) sawSemanticCandidateResource = true
            if (className.startsWith(candidateSelfViewPackage)) sawSelfDrawCandidate = true
            if (className == candidateScrollViewClass) sawScrollView = true
            if (className == candidateViewClass) sawCandidateView = true
            depth++
        }
        if (sawSemanticCandidateResource && sawSelfDrawCandidate) return true
        return sawSelfDrawCandidate && sawScrollView && sawCandidateView
    }

    fun acceptsBackgroundColorResolverName(name: String): Boolean {
        return backgroundColorResolverPriority(name) != Int.MAX_VALUE
    }

    fun backgroundColorResolverPriority(name: String): Int {
        val normalized = name.lowercase(Locale.ROOT)
        return when {
            name == "backgroundColor" -> 0
            name == "resolveBackgroundColor" || name == "getResolvedBackgroundColor" -> 1
            name == "k" -> 2
            "background" in normalized && "color" in normalized -> 3
            else -> Int.MAX_VALUE
        }
    }

    private fun containsExcludedHint(value: String?): Boolean {
        val normalized = value.orEmpty().lowercase(Locale.ROOT)
        if (normalized.isBlank()) return false
        if (normalized == CANDIDATE_ITEM_CONTAINER || normalized == CANDIDATE_ITEM_TEXT) {
            return false
        }
        return excludedHints.any { it in normalized }
    }
}
