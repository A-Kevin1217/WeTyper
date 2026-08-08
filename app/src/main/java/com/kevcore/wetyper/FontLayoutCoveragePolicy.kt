package com.kevcore.wetyper

/**
 * Single source of truth for keyboard layouts whose primary numeric glyphs must follow the active
 * WeTyper font.  The runtime consumes this as a class/role allow-list rather than a global Canvas
 * hook, so host-owned voice visibility/pressed state and non-text icon keys stay isolated.
 */
object FontLayoutCoveragePolicy {
    enum class LayoutFamily { QwertyNumberRow, T9, Numeric, NumberSymbol, HandwriteFindWord }

    data class LayoutCoverage(
        val family: LayoutFamily,
        val hostClasses: Set<String>,
        val keyPrefixes: Set<String>,
        val jsonAssetPrefixes: Set<String> = emptySet(),
        val requiredDigits: Set<Char> = ('0'..'9').toSet()
    )

    val coveredLayouts: List<LayoutCoverage> = listOf(
        LayoutCoverage(
            family = LayoutFamily.QwertyNumberRow,
            hostClasses = setOf(
                "S2ChineseQwertyKeyboard",
                "S3EnglishQwertyKeyboard",
                "S9DoublePinQwertyKeyboard",
                "S17WuBiQwertyKeyboard"
            ),
            keyPrefixes = setOf("S2_key_", "S3_key_", "S9_key_", "S17_key_"),
            jsonAssetPrefixes = setOf("s2", "s3", "s9", "s17")
        ),
        LayoutCoverage(
            family = LayoutFamily.T9,
            hostClasses = setOf("S1ChineseT9Keyboard", "S8DoublePinT9Keyboard", "S7StrokeT9Keyboard"),
            keyPrefixes = setOf("S1_key_", "S8_key_", "S7_key_"),
            jsonAssetPrefixes = setOf("s1", "s8", "s7")
        ),
        LayoutCoverage(
            family = LayoutFamily.Numeric,
            hostClasses = setOf("S4NumberKeyboard", "S26PureNumberKeyboard"),
            keyPrefixes = setOf("S4_key_", "S26_key_"),
            jsonAssetPrefixes = setOf("s4", "s26")
        ),
        LayoutCoverage(
            family = LayoutFamily.NumberSymbol,
            hostClasses = setOf("S12EnglishNumberSymbolKeyboard", "S13ChineseNumberSymbolKeyboard", "S5SymbolKeyboard"),
            keyPrefixes = setOf("S12_key_", "S13_key_", "S5_key_"),
            jsonAssetPrefixes = setOf("s12", "s13", "s5")
        ),
        LayoutCoverage(
            family = LayoutFamily.HandwriteFindWord,
            hostClasses = setOf("S27HandwriteFindWordT9Keyboard", "S28HandwriteFindWordT26Keyboard"),
            keyPrefixes = setOf("S27_key_", "S28_key_"),
            jsonAssetPrefixes = setOf("s27", "s28", "hand")
        )
    )

    /** Obfuscated self-draw text drawer classes observed to own key glyph Paints. */
    val selfDrawTextDrawerSimpleNames: Set<String> = ('b'..'l').map(Char::toString).toSet()

    val numberSwitchJsonAssetPrefixes: Set<String> =
        coveredLayouts.flatMap { it.jsonAssetPrefixes }.toSet()

    fun layoutForAssetPrefix(prefix: String): LayoutFamily? =
        coveredLayouts.firstOrNull { prefix in it.jsonAssetPrefixes }?.family

    fun layoutsForDrawer(simpleName: String): Set<LayoutFamily> =
        if (simpleName in selfDrawTextDrawerSimpleNames) coveredLayouts.map { it.family }.toSet() else emptySet()

    fun isCoveredHostClass(className: String): Boolean =
        coveredLayouts.any { coverage -> coverage.hostClasses.any(className::contains) }

    fun isCoveredNumberKeyId(keyId: String): Boolean =
        coveredLayouts.any { coverage ->
            coverage.keyPrefixes.any { prefix ->
                keyId.startsWith(prefix) && keyId.removePrefix(prefix).singleOrNull() in coverage.requiredDigits
            }
        }

    fun layoutCoverageSummary(): String =
        coveredLayouts.joinToString(";") { coverage ->
            "${coverage.family}:${coverage.hostClasses.joinToString("|")}/${coverage.jsonAssetPrefixes.joinToString("|")}" 
        }
}
