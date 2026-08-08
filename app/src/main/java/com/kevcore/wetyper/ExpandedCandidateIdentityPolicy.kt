package com.kevcore.wetyper

/** Fail-closed identities decoded from official WeType 3.5.2 (1268_32). */
internal object ExpandedCandidateIdentityPolicy {
    private const val S6_ROOT = "com.tencent.wetype.plugin.hld.keyboard.S6AlternativeWordsKeyboard"
    private const val T9_ROOT = "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordsPanel"
    private const val S6_GRID = "com.tencent.wetype.plugin.hld.alternative.ImeAlternativeWordGridScrollView"
    private const val T9_GRID = "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordGridScrollViewT9"

    enum class Region { RootCarrier, PinyinRail, PinyinSeparator, PinyinItem, WordGrid, WordItem, StrokeRail, StrokeSeparator, StrokeItem, ModeControls, DeleteKey }

    fun isVerifiedRoot(rootClass: String?, idName: String?): Boolean = when (rootClass) {
        S6_ROOT -> idName == null || idName in setOf("a3j", "s6_alternative_words_keyboard")
        T9_ROOT -> idName == null
        else -> false
    }

    fun isHorizontalCandidateRow(className: String?, idName: String?): Boolean =
        className == "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView" ||
            idName in setOf("candidate_container_rv", "candidate_container", "right_container_ll")

    fun classify(rootClass: String?, viewClass: String?, idName: String?): Region? {
        if (rootClass != S6_ROOT && rootClass != T9_ROOT) return null
        if (isHorizontalCandidateRow(viewClass, idName)) return null
        return when {
            viewClass == rootClass -> Region.RootCarrier
            rootClass == S6_ROOT && idName in setOf("a58", "s6_alternative_container") -> Region.RootCarrier
            rootClass == T9_ROOT && idName in setOf("a_d", "t9_alternative_words_container") -> Region.RootCarrier
            rootClass == S6_ROOT && viewClass == "com.tencent.wetype.plugin.hld.alternative.ImeAlternativePyScrollView" && idName in setOf("a59", "s6_alternative_pinyin_container") -> Region.PinyinRail
            rootClass == T9_ROOT && viewClass == "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativePyScrollViewT9" && idName in setOf("a_b", "t9_alternative_pinyin_container") -> Region.PinyinRail
            viewClass == "android.view.View" && idName in setOf("aey", "alternative_py_divider") -> Region.PinyinSeparator
            idName in setOf("ce", "alternative_py_item_root") -> Region.PinyinItem
            isVerifiedWordGrid(rootClass, viewClass, idName) -> Region.WordGrid
            idName in setOf("cd", "alternative_item_root") -> Region.WordItem
            viewClass == "com.tencent.wetype.plugin.hld.alternative.strokefilter.ImeStrokeFilterView" || idName in setOf("a9r", "stroke_filter_container", "a_e", "t9_stroke_filter_container") -> Region.StrokeRail
            viewClass == "android.view.View" && idName in setOf(
                "a9q", "a9k", "a9l", "a9m", "a9n", "a9o", "a9p",
                "stroke_expand_divider", "stroke_divider_1", "stroke_divider_2", "stroke_divider_3",
                "stroke_divider_4", "stroke_divider_5", "stroke_divider_6"
            ) -> Region.StrokeSeparator
            idName in setOf("adg", "adh", "adi", "adj", "adk", "adl", "tv_stroke_1", "tv_stroke_2", "tv_stroke_3", "tv_stroke_4", "tv_stroke_5", "tv_stroke_expand") -> Region.StrokeItem
            rootClass == T9_ROOT && viewClass == "com.tencent.wetype.plugin.hld.candidate.TabContainerView" -> Region.ModeControls
            idName in setOf("f6", "button_ikb") -> Region.DeleteKey
            else -> null
        }
    }

    fun isVerifiedWordGrid(rootClass: String?, gridClass: String?, idName: String?): Boolean =
        (rootClass == S6_ROOT && gridClass == S6_GRID && idName in setOf("a5_", "s6_alternative_word_container")) ||
            (rootClass == T9_ROOT && gridClass == T9_GRID && idName in setOf("a_c", "t9_alternative_word_container"))

    fun isVerifiedWordItem(rootClass: String?, gridClass: String?, idName: String?): Boolean =
        ((rootClass == S6_ROOT && gridClass == S6_GRID) || (rootClass == T9_ROOT && gridClass == T9_GRID)) &&
            idName in setOf("cd", "alternative_item_root")

    fun shouldReapply(region: Region?, reason: String): Boolean = region != null && reason in setOf(
        "finish_inflate", "attach", "layout", "root_bind", "grid_bind", "item_bind",
        "selection_bind", "stroke_bind", "background_write", "selected_write", "child_attach",
        "theme_reload", "expanded_mode"
    )
}
