package com.kevcore.wetyper

/**
 * Conservative resolver for the host keyboard touch entry point.
 *
 * Exact, known host classes are tried first in deterministic old/new order. Structural fallback is
 * intentionally bounded and fails closed when more than one plausible class is seen, so a host
 * layout rename can disable only shortcut/selection touch handling instead of choosing randomly.
 */
internal object HostKeyboardTouchEntryPolicy {
    const val NEW_KEYBOARD_BASE = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.n"
    const val OLD_QWERTY_BASE = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.b"
    const val OLD_T9_BASE = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.c"

    val EXACT_CLASS_ORDER: List<String> = listOf(
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S9DoublePinQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S17WuBiQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S4NumberKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S5SymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S12EnglishNumberSymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S13ChineseNumberSymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S26PureNumberKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S3EnglishQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S9DoublePinQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S17WuBiQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S1ChineseT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S4NumberKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S5SymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S12EnglishNumberSymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S13ChineseNumberSymbolKeyboard",
        NEW_KEYBOARD_BASE,
        OLD_QWERTY_BASE,
        OLD_T9_BASE
    )

    data class StructuralCandidate(
        val className: String,
        val methodNames: Set<String> = emptySet(),
        val isViewSubclass: Boolean = true
    )

    data class Decision(
        val enabled: Boolean,
        val exactClassNames: List<String>,
        val structuralClassName: String?,
        val ambiguous: Boolean,
        val reason: String
    )

    fun orderedExactClassNames(availableClassNames: Set<String>): List<String> =
        EXACT_CLASS_ORDER.filter(availableClassNames::contains)

    fun decide(
        availableExactClassNames: Set<String>,
        structuralCandidates: List<StructuralCandidate>,
        maxStructuralCandidates: Int = 8
    ): Decision {
        val exact = orderedExactClassNames(availableExactClassNames)
        if (exact.isNotEmpty()) {
            return Decision(
                enabled = true,
                exactClassNames = exact,
                structuralClassName = null,
                ambiguous = false,
                reason = "exact"
            )
        }
        if (structuralCandidates.size > maxStructuralCandidates) {
            return Decision(false, emptyList(), null, ambiguous = true, reason = "structural-scan-bounded")
        }
        val accepted = structuralCandidates
            .filter { isPotentialStructuralKeyboard(it.className, it.methodNames, it.isViewSubclass) }
            .map { it.className }
            .distinct()
        return when (accepted.size) {
            0 -> Decision(false, emptyList(), null, ambiguous = false, reason = "none")
            1 -> Decision(true, emptyList(), accepted.single(), ambiguous = false, reason = "structural")
            else -> Decision(false, emptyList(), null, ambiguous = true, reason = "ambiguous-structural")
        }
    }

    fun isKnownExactKeyboardClassName(className: String?): Boolean =
        className != null && className in EXACT_CLASS_ORDER

    fun isKnownKeyboardClassName(className: String?): Boolean {
        val name = className ?: return false
        if (isKnownExactKeyboardClassName(name)) return true
        return name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.") &&
            (name.contains("QwertyKeyboard") ||
                name.contains("T9Keyboard") ||
                name.contains("NumberKeyboard") ||
                name.contains("SymbolKeyboard") ||
                name.contains("PureNumberKeyboard"))
    }

    fun isPotentialStructuralKeyboard(
        className: String?,
        methodNames: Set<String>,
        isViewSubclass: Boolean
    ): Boolean {
        val name = className ?: return false
        if (!isViewSubclass) return false
        if (!name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.")) return false
        if (name.contains('$')) return false
        if (isKnownKeyboardClassName(name)) return true
        val hasKeyboardName = name.contains("Keyboard") || name.endsWith(".n") ||
            name.endsWith(".b") || name.endsWith(".c")
        if (!hasKeyboardName) return false
        val boundedMethods = methodNames.asSequence().take(16).toSet()
        return boundedMethods.any { it == "dispatchTouchEvent" || it == "getActionButton" || it == "v1" }
    }
}
