package com.kevcore.wetyper

import com.xposed.wetypehook.xposed.Log
import java.util.Collections
import java.util.Locale

object QwertyUpSymbolScopePolicy {
    enum class Layout { Qwerty, T9, Numeric, Stroke, Symbol, Unknown }

    data class Decision(
        val layout: Layout,
        val normalizedKeyId: String?,
        val source: String,
        val role: String,
        val allowed: Boolean,
        val reason: String
    ) {
        fun structuredLog(): String =
            "qwertyUpSymbolScope layout=$layout keyId=${normalizedKeyId ?: "null"} source=$source role=$role allowed=$allowed reason=$reason"
    }

    private val logged = Collections.synchronizedSet(mutableSetOf<String>())

    fun layoutFromHint(hint: String?): Layout {
        val value = hint.orEmpty().lowercase(Locale.ROOT)
        return when {
            value.contains("s4number") || value.contains("s26purenumber") || value.contains("numberkeyboard") || value.contains("numeric") -> Layout.Numeric
            value.contains("hover") || value.contains("symbolfloat") || value.contains("symbolpanel") || value.contains("punct") -> Layout.Symbol
            value.contains("s7stroke") || (value.contains("stroke") && value.contains("keyboard")) -> Layout.Stroke
            value.contains("s1chineset9") || value.contains("s8doublepint9") || (value.contains("t9keyboard") && !value.contains("stroke")) -> Layout.T9
            value.contains("s2chineseqwerty") || value.contains("s3englishqwerty") || value.contains("s9doublepinqwerty") || value.contains("s17wubiqwerty") || value.contains("qwertykeyboard") -> Layout.Qwerty
            else -> Layout.Unknown
        }
    }

    fun normalizedRoleForKeyId(keyId: String?): String = when {
        keyId == null -> "unknown"
        isQwertyMainLetterKey(keyId) -> "qwerty-main-letter"
        keyId.startsWith("S1_key_") -> "t9-key"
        keyId.startsWith("S4_key_") || keyId.startsWith("S26_key_") -> "numeric-key"
        keyId.startsWith("S7_key_") -> "stroke-or-symbol-key"
        else -> "other-key"
    }

    fun isQwertyMainLetterKey(keyId: String?): Boolean {
        val id = keyId ?: return false
        if (!id.startsWith("S2_key_") && !id.startsWith("S3_key_") && !id.startsWith("S9_key_") && !id.startsWith("S17_key_")) return false
        val suffix = id.substringAfter("_key_", "")
        return suffix.length == 1 && suffix[0] in 'a'..'z'
    }

    fun layoutFromKeyId(keyId: String?): Layout = when {
        keyId?.startsWith("S2_key_") == true ||
            keyId?.startsWith("S3_key_") == true ||
            keyId?.startsWith("S9_key_") == true ||
            keyId?.startsWith("S17_key_") == true -> Layout.Qwerty
        keyId?.startsWith("S1_key_") == true || keyId?.startsWith("S8_key_") == true -> Layout.T9
        keyId?.startsWith("S7_key_") == true -> Layout.Stroke
        keyId?.startsWith("S4_key_") == true || keyId?.startsWith("S26_key_") == true -> Layout.Numeric
        else -> Layout.Unknown
    }

    fun decide(keyId: String?, layoutHint: String?, source: String, role: String = normalizedRoleForKeyId(keyId)): Decision {
        val hintedLayout = layoutFromHint(layoutHint)
        // Host buttons can be bound before their keyboard root is classifiable. Only stable
        // keyboard-binding sources may fall back to the key namespace; float/hover popups keep
        // their explicit layout hint so symbol lists are not mistaken for QWERTY keys.
        val layout = if (hintedLayout == Layout.Unknown && allowsKeyIdLayoutFallback(source)) {
            layoutFromKeyId(keyId)
        } else {
            hintedLayout
        }
        val normalized = normalizeKeyIdForLayout(keyId, layout)
        val allowed = layout == Layout.Qwerty && isQwertyMainLetterKey(normalized)
        val reason = when {
            keyId.isNullOrBlank() -> "missing-key"
            layout != Layout.Qwerty -> "non-qwerty-layout"
            !isQwertyMainLetterKey(normalized) -> "not-main-letter"
            else -> "allowed-qwerty-main-letter"
        }
        return Decision(layout, normalized, source, role, allowed, reason)
    }

    private fun allowsKeyIdLayoutFallback(source: String): Boolean = when (source.lowercase(Locale.ROOT)) {
        "keyboard-json",
        "ime-button-set",
        "ime-button-get",
        "keydata-getter" -> true
        else -> false
    }

    fun normalizeKeyIdForLayout(keyId: String?, layout: Layout): String? {
        val id = keyId ?: return null
        return when {
            layout == Layout.Qwerty && id.startsWith("S9_key_") -> "S2_key_" + id.substringAfter("S9_key_")
            layout == Layout.Qwerty && id.startsWith("S17_key_") -> "S2_key_" + id.substringAfter("S17_key_")
            else -> id
        }
    }

    fun logDecision(decision: Decision, result: String) {
        if (result != "applied" || !decision.allowed) return
        val key = if (result == "applied" && decision.allowed) {
            listOf(decision.layout, decision.source, decision.role, result).joinToString("|")
        } else {
            listOf(
                decision.layout,
                decision.normalizedKeyId ?: "null",
                decision.source,
                decision.role,
                decision.allowed,
                decision.reason,
                result
            ).joinToString("|")
        }
        if (logged.size > 128) logged.clear()
        if (logged.add(key)) {
            Log.i("Diagnostic: ${decision.structuredLog()} result=$result")
        }
    }
}
