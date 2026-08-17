package com.kevcore.wetyper

/**
 * Multi-version WeType APK samples are evidence sources for semantic resource names, DEX strings,
 * keyboard JSON assets, view-tree ids and draw signatures. Obfuscated members are kept as the final
 * fallback only, because names such as d/e/R/v are version-local implementation details.
 */
object WeTypeApkEvidencePolicy {
    val sampleApkNames: List<String> = listOf(
        "wxkb_1226_32.apk",
        "wxkb_1241_32.apk",
        "wxkb_1259_32.apk",
        "wxkb_1276_32.apk"
    )

    enum class EvidenceLayer {
        ResourceName,
        DexString,
        KeyboardJsonAsset,
        ViewTreeId,
        DrawSignature,
        ObfuscatedMemberFallback
    }

    val requiredLayers: List<EvidenceLayer> = listOf(
        EvidenceLayer.ResourceName,
        EvidenceLayer.DexString,
        EvidenceLayer.KeyboardJsonAsset,
        EvidenceLayer.ViewTreeId,
        EvidenceLayer.DrawSignature
    )

    val resolutionPriority: List<EvidenceLayer> = requiredLayers + EvidenceLayer.ObfuscatedMemberFallback

    val semanticResourceNames: Set<String> = linkedSetOf(
        "gv",
        "ku",
        "ime_color_09",
        "ime_color_btn_white_bg",
        "ime_color_btn_grey_bg",
        "ime_color_btn_green_bg",
        "ime_key_send_color",
        "ime_key_send_pressed_color",
        "alternative_py_divider",
        "stroke_divider_1",
        "stroke_divider_2",
        "candidate_item_container_rl",
        "candidate_item_text",
        "candidate_container_rv"
    )

    val semanticResourceBasenames: Set<String> = linkedSetOf("gv", "ku")

    val candidateResourceSignals: Set<String> = linkedSetOf(
        "candidate",
        "alternative",
        "candidatebar",
        "candidateview",
        "AlternativeWords"
    )

    val feedbackSoundAssets: Set<String> = linkedSetOf(
        "assets/sound/key_press_click.wav",
        "assets/sound/key_press_action.wav",
        "assets/sound/key_press_delete.wav"
    )

    val keyboardJsonAssets: Set<String> = linkedSetOf(
        "assets/keyboard/output/S1ChineseT9Keyboard.json",
        "assets/keyboard/output/S2ChineseQwertyKeyboard.json",
        "assets/keyboard/output/S7StrokeT9Keyboard.json"
    )

    val keyboardJsonSignals: Map<String, Set<String>> = linkedMapOf(
        "assets/keyboard/output/S1ChineseT9Keyboard.json" to linkedSetOf(
            "S1_recycleview",
            "S1_key_7",
            "PQRS",
            "@#"
        ),
        "assets/keyboard/output/S2ChineseQwertyKeyboard.json" to linkedSetOf(
            "S2_key_a",
            "S2_key_z",
            "delete",
            "space",
            "enter"
        ),
        "assets/keyboard/output/S7StrokeT9Keyboard.json" to linkedSetOf(
            "S7_recycleview",
            "S7_key_7",
            "S7_key_5"
        )
    )

    val semanticViewIds: Set<String> = linkedSetOf(
        "S1_recycleview",
        "S1_key_7",
        "S7_key_symbol",
        "candidate_item_container_rl",
        "candidate_item_text",
        "candidate_container_rv",
        "strike_container_rl",
        "custom_toolbar_item_container_view"
    )

    val dexStringHints: Set<String> = linkedSetOf(
        "ImeCandidateView",
        "SelfDrawScrollView",
        "AlternativeWords",
        "S1ChineseT9Keyboard",
        "S2ChineseQwertyKeyboard",
        "S7StrokeT9Keyboard",
        "candidate_item_container_rl",
        "candidate_item_text",
        "S1_recycleview"
    )

    val dexCandidateSignals: Set<String> = linkedSetOf(
        "ImeCandidateView",
        "AlternativeWords",
        "SelfDrawScrollView"
    )

    val dexKeyboardSignals: Set<String> = linkedSetOf(
        "S1ChineseT9Keyboard",
        "S2ChineseQwertyKeyboard",
        "S7StrokeT9Keyboard"
    )

    val semanticRoleAliases: Map<String, Set<String>> = linkedMapOf(
        "t9SymbolRail" to linkedSetOf("S1_recycleview"),
        "ordinaryT9SevenKey" to linkedSetOf("S1_key_7", "PQRS"),
        "strokeSymbolRail" to linkedSetOf("S7_recycleview"),
        "strokeSymbolSemanticKey" to linkedSetOf("S7_key_symbol", "S7_key_7")
    )

    val drawSignatures: Set<String> = linkedSetOf(
        "Paint.Style.STROKE",
        "drawLine",
        "drawRoundRect",
        "KeyData",
        "drawerType",
        "floatType",
        "ime_color_09"
    )

    val obfuscatedMemberFallbacks: Set<String> = linkedSetOf("d", "e", "R", "v")

    fun isObfuscatedMemberFallbackLast(): Boolean =
        resolutionPriority.lastOrNull() == EvidenceLayer.ObfuscatedMemberFallback

    fun isSemanticResourceBasename(name: String): Boolean {
        val fileName = name.substringAfterLast('/')
        val basename = fileName.substringBeforeLast('.', fileName)
        return basename in semanticResourceBasenames
    }

    fun isCandidateResourceName(name: String): Boolean =
        candidateResourceSignals.any { signal -> name.contains(signal, ignoreCase = true) }
}
