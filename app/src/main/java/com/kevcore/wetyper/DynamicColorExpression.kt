package com.kevcore.wetyper

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import android.os.Build
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Unified parser/resolver for static ARGB literals and Android 12+ system dynamic colors.
 *
 * Supported expressions:
 * - #RGB, #ARGB, #RRGGBB, #AARRGGBB
 * - @android:color/system_accent1_500, system_accent1_500, accent1/500
 * - Optional alpha override: append ?alpha=<0..255>, ?alpha=<0..100%>, or ?alpha=<0.0..1.0>
 *
 * Only allowlisted Android framework color resources in the system accent and neutral families are
 * accepted. The resolver never reflects or reads arbitrary package resources.
 */
object DynamicColorExpression {
    private val systemFamilyAliases = mapOf(
        "accent1" to "accent1",
        "accent2" to "accent2",
        "accent3" to "accent3",
        "neutral1" to "neutral1",
        "neutral2" to "neutral2"
    )
    private val systemFamilyPattern = Regex("system_(accent[123]|neutral[12])_([0-9]{1,4})")
    private val aliasPattern = Regex("(accent[123]|neutral[12])/([0-9]{1,4})")
    private val hexPattern = Regex("#[0-9a-fA-F]{3}([0-9a-fA-F])?|#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")
    private val alphaPattern = Regex("alpha=([^?&]+)", RegexOption.IGNORE_CASE)
    private val resourceIdCache = ConcurrentHashMap<String, Int>()
    private val parseCache = ConcurrentHashMap<String, Parsed>()

    sealed class Parsed(open val canonical: String, open val alphaOverride: Int?) {
        data class Static(
            val color: Int,
            override val canonical: String,
            override val alphaOverride: Int?
        ) : Parsed(canonical, alphaOverride)

        data class AndroidSystemColor(
            val resourceName: String,
            override val canonical: String,
            override val alphaOverride: Int?
        ) : Parsed(canonical, alphaOverride)
    }

    fun parse(expression: String?): Parsed? {
        val raw = expression?.trim() ?: return null
        if (raw.isEmpty()) return null
        parseCache[raw]?.let { return it }
        return parseUncached(raw)?.also { parseCache[raw] = it }
    }

    fun canonicalize(expression: String?): String? = parse(expression)?.canonical

    fun isValid(expression: String?): Boolean = parse(expression) != null

    fun resolve(context: Context?, expression: String?, fallback: Int): Int {
        return resolveResources(context?.resources, expression, fallback)
    }

    @Suppress("DEPRECATION")
    fun resolveResources(resources: Resources?, expression: String?, fallback: Int): Int {
        return when (val parsed = parse(expression)) {
            is Parsed.Static -> applyAlpha(parsed.color, parsed.alphaOverride)
            is Parsed.AndroidSystemColor -> {
                if (resources == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return fallback
                val id = resourceId(parsed.resourceName, resources)
                if (id == 0) return fallback
                val color = runCatching { resources.getColor(id) }.getOrNull() ?: return fallback
                applyAlpha(color, parsed.alphaOverride)
            }
            null -> fallback
        }
    }

    fun resolvePreference(
        context: Context?,
        prefs: SharedPreferences?,
        intKey: String,
        fallback: Int
    ): Int {
        if (prefs == null) return fallback
        val storedFallback = runCatching { prefs.getInt(intKey, fallback) }.getOrDefault(fallback)
        val expression = runCatching { prefs.getString(expressionKey(intKey), null) }.getOrNull()
        return resolve(context, expression, storedFallback)
    }

    fun resolvePreference(
        resources: Resources?,
        prefs: SharedPreferences?,
        intKey: String,
        fallback: Int
    ): Int {
        if (prefs == null) return fallback
        val storedFallback = runCatching { prefs.getInt(intKey, fallback) }.getOrDefault(fallback)
        val expression = runCatching { prefs.getString(expressionKey(intKey), null) }.getOrNull()
        return resolveResources(resources, expression, storedFallback)
    }

    fun expressionKey(intKey: String): String = "${intKey}_expression"

    fun canonicalExpressionForStorage(expression: String?): String? = canonicalize(expression)

    /**
     * Returns a canonical expression with exactly one alpha override.
     *
     * Runtime preference sync uses this when a color expression and its alpha slider are stored
     * separately. Re-parsing first prevents an existing alpha suffix from becoming an invalid
     * multi-parameter query.
     */
    fun withAlphaOverride(expression: String?, alpha: Int): String? {
        val canonical = parse(expression)?.canonical ?: return null
        return "${canonical.substringBefore('?')}?alpha=${alpha.coerceIn(0, 255)}"
    }

    private fun parseUncached(raw: String): Parsed? {
        val split = raw.split('?', limit = 2)
        val body = split[0].trim()
        if (body.isEmpty()) return null
        val alphaOverride = if (split.size == 2) parseAlphaQuery(split[1].trim()) ?: return null else null
        if (body.contains('?')) return null

        parseStaticHex(body, alphaOverride)?.let { return it }
        parseAndroidSystemColor(body, alphaOverride)?.let { return it }
        return null
    }

    private fun parseStaticHex(body: String, alphaOverride: Int?): Parsed.Static? {
        if (!hexPattern.matches(body)) return null
        val hex = body.substring(1)
        val color = when (hex.length) {
            3 -> {
                val r = hex[0].digitToIntOrNull(16) ?: return null
                val g = hex[1].digitToIntOrNull(16) ?: return null
                val b = hex[2].digitToIntOrNull(16) ?: return null
                argb(0xFF, r * 17, g * 17, b * 17)
            }
            4 -> {
                val a = hex[0].digitToIntOrNull(16) ?: return null
                val r = hex[1].digitToIntOrNull(16) ?: return null
                val g = hex[2].digitToIntOrNull(16) ?: return null
                val b = hex[3].digitToIntOrNull(16) ?: return null
                argb(a * 17, r * 17, g * 17, b * 17)
            }
            6 -> (0xFF000000.toInt() or hex.toLong(16).toInt())
            8 -> hex.toLong(16).toInt()
            else -> return null
        }
        val canonicalColor = String.format(Locale.US, "#%08X", color)
        return Parsed.Static(color, canonicalColor + canonicalAlphaSuffix(alphaOverride), alphaOverride)
    }

    private fun parseAndroidSystemColor(body: String, alphaOverride: Int?): Parsed.AndroidSystemColor? {
        val normalized = body.trim().lowercase(Locale.US)
        val resourceName = when {
            normalized.startsWith("@android:color/") -> normalized.removePrefix("@android:color/")
            normalized.startsWith("android:color/") -> normalized.removePrefix("android:color/")
            normalized.startsWith("@") -> return null
            normalized.contains(':') -> return null
            normalized.contains('/') -> {
                val match = aliasPattern.matchEntire(normalized) ?: return null
                "system_${systemFamilyAliases[match.groupValues[1]]}_${match.groupValues[2]}"
            }
            else -> normalized
        }
        val match = systemFamilyPattern.matchEntire(resourceName) ?: return null
        val tone = match.groupValues[2].toIntOrNull() ?: return null
        if (tone !in 0..1000) return null
        val canonicalName = "system_${match.groupValues[1]}_$tone"
        return Parsed.AndroidSystemColor(
            canonicalName,
            "@android:color/$canonicalName" + canonicalAlphaSuffix(alphaOverride),
            alphaOverride
        )
    }

    private fun parseAlphaQuery(query: String): Int? {
        if (query.isEmpty() || query.contains('?')) return null
        val parts = query.split('&').filter { it.isNotBlank() }
        if (parts.size != 1) return null
        val value = alphaPattern.matchEntire(parts[0].trim())?.groupValues?.get(1)?.trim() ?: return null
        return when {
            value.endsWith("%") -> {
                val percent = value.dropLast(1).toFloatOrNull() ?: return null
                if (percent < 0f || percent > 100f) return null
                (percent * 255f / 100f).toInt().coerceIn(0, 255)
            }
            value.contains('.') -> {
                val fraction = value.toFloatOrNull() ?: return null
                if (fraction < 0f || fraction > 1f) return null
                (fraction * 255f).toInt().coerceIn(0, 255)
            }
            else -> {
                val intValue = value.toIntOrNull() ?: return null
                if (intValue !in 0..255) return null
                intValue
            }
        }
    }

    private fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int =
        ((alpha and 0xFF) shl 24) or
            ((red and 0xFF) shl 16) or
            ((green and 0xFF) shl 8) or
            (blue and 0xFF)

    private fun canonicalAlphaSuffix(alpha: Int?): String =
        if (alpha == null) "" else "?alpha=$alpha"

    private fun applyAlpha(color: Int, alphaOverride: Int?): Int {
        if (alphaOverride == null) return color
        return (color and 0x00FFFFFF) or (alphaOverride shl 24)
    }

    private fun resourceId(resourceName: String, resources: Resources): Int {
        return resourceIdCache.getOrPut(resourceName) {
            runCatching { resources.getIdentifier(resourceName, "color", "android") }.getOrDefault(0)
        }
    }
}
