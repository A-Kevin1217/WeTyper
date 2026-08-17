package com.kevcore.wetyper

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

object KeyLayoutCustomizationPolicy {
    const val MAX_JSON_CHARS = 256 * 1024
    private const val MIN_SIZE = 1
    private const val MAX_POSITION = 10000
    private const val MAX_SIZE = 10000
    private const val MAX_TEXT_SIZE = 96

    private val slotFields = linkedSetOf(
        "x",
        "y",
        "width",
        "height",
        "left",
        "top",
        "right",
        "bottom",
        "alignTop",
        "alignBottom",
        "alignLeft",
        "alignRight",
        "alignFormula",
        "toLeftOf",
        "toRightOf",
        "toTopOf",
        "toBottomOf",
        "leftMargin",
        "rightMargin",
        "topMargin",
        "bottomMargin",
        "mergeWidth",
        "leftPadding",
        "rightPadding",
        "topPadding",
        "bottomPadding",
        "layoutWidth",
        "layoutHeight",
        "keyWidth",
        "keyHeight",
        "baseKeyWidth",
        "baseKeyHeight",
        "marginLeft",
        "marginRight",
        "marginTop",
        "marginBottom",
        "row",
        "column",
        "index"
    )

    private val numericFields = setOf(
        "x",
        "y",
        "width",
        "height",
        "left",
        "top",
        "right",
        "bottom",
        "mainTextSize",
        "floatTextSize",
        "iconWidth",
        "iconHeight"
    )

    private val textFields = setOf("mainText", "floatText")

    data class SwapPair(
        val first: String,
        val second: String
    ) {
        fun contains(keyId: String): Boolean =
            first.equals(keyId, ignoreCase = true) || second.equals(keyId, ignoreCase = true)

        fun sameAs(other: SwapPair): Boolean =
            (first.equals(other.first, ignoreCase = true) && second.equals(other.second, ignoreCase = true)) ||
                (first.equals(other.second, ignoreCase = true) && second.equals(other.first, ignoreCase = true))
    }

    data class PatchSet(
        private val global: Map<String, Patch>,
        private val byLayout: Map<String, Map<String, Patch>>,
        private val globalSwaps: List<SwapPair>,
        private val byLayoutSwaps: Map<String, List<SwapPair>>
    ) {
        fun isEmpty(): Boolean =
            global.isEmpty() && byLayout.isEmpty() && globalSwaps.isEmpty() && byLayoutSwaps.isEmpty()

        fun patchFor(assetPath: String, keyId: String?): Patch? {
            val normalizedKeyId = normalizedKeyId(keyId) ?: return null
            val specific = layoutNamesForAsset(assetPath)
                .asSequence()
                .mapNotNull { byLayout[it]?.get(normalizedKeyId) }
                .firstOrNull()
            return specific ?: global[normalizedKeyId]
        }

        fun swapsFor(assetPath: String): List<SwapPair> {
            val result = ArrayList<SwapPair>()
            result.addAll(globalSwaps)
            layoutNamesForAsset(assetPath)
                .mapNotNull { byLayoutSwaps[it] }
                .forEach(result::addAll)
            return dedupeSwaps(result)
        }

        fun allSwaps(): List<SwapPair> =
            dedupeSwaps(globalSwaps + byLayoutSwaps.values.flatten())
    }

    data class Patch(
        val numbers: Map<String, Int>,
        val texts: Map<String, String>
    ) {
        fun applyTo(node: JSONObject): Boolean {
            var changed = false
            numbers.forEach { (field, value) ->
                putRepeated(node, field, value)
                changed = true
            }
            texts.forEach { (field, value) ->
                putRepeated(node, field, value)
                changed = true
            }
            return changed
        }
    }

    fun parse(rawJson: String?): PatchSet? {
        val text = rawJson.orEmpty().trim()
        if (text.isEmpty() || text.length > MAX_JSON_CHARS) return null
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
        val global = parseKeysObject(root.optJSONObject("keys"))
        val globalSwaps = parseSwapsArray(root.optJSONArray("swaps"))
        val layouts = LinkedHashMap<String, Map<String, Patch>>()
        val layoutSwaps = LinkedHashMap<String, List<SwapPair>>()
        root.optJSONObject("layouts")?.let { layoutsObject ->
            val keys = layoutsObject.keys()
            while (keys.hasNext()) {
                val rawLayoutName = keys.next()
                val layout = normalizedLayoutName(rawLayoutName) ?: continue
                val layoutRoot = layoutsObject.optJSONObject(rawLayoutName) ?: continue
                val patches = parseKeysObject(layoutRoot.optJSONObject("keys") ?: layoutRoot)
                if (patches.isNotEmpty()) {
                    layouts[layout] = patches
                }
                val swaps = parseSwapsArray(layoutRoot.optJSONArray("swaps"))
                if (swaps.isNotEmpty()) {
                    layoutSwaps[layout] = swaps
                }
            }
        }
        return PatchSet(global, layouts, globalSwaps, layoutSwaps).takeUnless { it.isEmpty() }
    }

    fun layoutSlotFields(): Set<String> = slotFields

    fun normalizeKeyIdForLayout(value: String?): String? = normalizedKeyId(value)

    private fun parseKeysObject(keysObject: JSONObject?): Map<String, Patch> {
        keysObject ?: return emptyMap()
        val result = LinkedHashMap<String, Patch>()
        val keys = keysObject.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val keyId = normalizedKeyId(rawKey) ?: continue
            val patch = parsePatch(keysObject.optJSONObject(rawKey)) ?: continue
            result[keyId] = patch
        }
        return result
    }

    private fun parsePatch(node: JSONObject?): Patch? {
        node ?: return null
        val numbers = LinkedHashMap<String, Int>()
        val texts = LinkedHashMap<String, String>()
        numericFields.forEach { field ->
            if (!node.has(field)) return@forEach
            val value = node.opt(field)
            val intValue = when (value) {
                is Number -> value.toInt()
                is String -> value.trim().toIntOrNull()
                else -> null
            } ?: return@forEach
            numbers[field] = clampNumber(field, intValue)
        }
        textFields.forEach { field ->
            if (!node.has(field)) return@forEach
            val value = KeyDisplayCustomizationPolicy.sanitizeText(node.optString(field))
            texts[field] = value
        }
        return Patch(numbers, texts).takeIf { numbers.isNotEmpty() || texts.isNotEmpty() }
    }

    private fun parseSwapsArray(array: JSONArray?): List<SwapPair> {
        array ?: return emptyList()
        val result = ArrayList<SwapPair>()
        for (index in 0 until array.length()) {
            val pair = when (val item = array.opt(index)) {
                is JSONArray -> {
                    val first = normalizedKeyId(item.optString(0))
                    val second = normalizedKeyId(item.optString(1))
                    if (first != null && second != null && !first.equals(second, ignoreCase = true)) {
                        SwapPair(first, second)
                    } else {
                        null
                    }
                }
                is JSONObject -> {
                    val first = normalizedKeyId(item.optString("from").ifBlank { item.optString("first") })
                    val second = normalizedKeyId(item.optString("to").ifBlank { item.optString("second") })
                    if (first != null && second != null && !first.equals(second, ignoreCase = true)) {
                        SwapPair(first, second)
                    } else {
                        null
                    }
                }
                else -> null
            } ?: continue
            if (result.none { it.sameAs(pair) }) {
                result += pair
            }
        }
        return result
    }

    private fun clampNumber(field: String, value: Int): Int = when (field) {
        "width", "height", "iconWidth", "iconHeight" -> value.coerceIn(MIN_SIZE, MAX_SIZE)
        "mainTextSize", "floatTextSize" -> value.coerceIn(MIN_SIZE, MAX_TEXT_SIZE)
        else -> value.coerceIn(-MAX_POSITION, MAX_POSITION)
    }

    private fun normalizedKeyId(keyId: String?): String? {
        val trimmed = keyId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.equals("S1_recycleview", ignoreCase = true)) return null
        if (trimmed.equals("S7_recycleview", ignoreCase = true)) return null
        layoutAliasKeyId(trimmed)?.let { return it }
        val marker = trimmed.indexOf("_key_")
        if (marker <= 0) return null
        val prefix = trimmed.substring(0, marker).uppercase(Locale.ROOT)
        val suffix = canonicalLayoutKeySuffix(trimmed.substring(marker + 5), prefix)
        return when (prefix) {
            "S1", "S2", "S3", "S4", "S7", "S8", "S9", "S17", "S26", "S27", "S28" ->
                "${prefix}_key_$suffix"
            else -> null
        }
    }

    private fun layoutAliasKeyId(value: String): String? =
        when (value.lowercase(Locale.ROOT)) {
            "abc" -> "S7_key_abc"
            "num" -> "S2_key_num"
            "delete", "del", "backspace" -> "S2_key_delete"
            "space", "spacebar" -> "S2_key_space"
            "enter", "newline", "newline_clear" -> "S2_key_enter"
            "return", "back", "re_enter" -> "S2_key_return"
            "search" -> "S2_key_search"
            "send" -> "S2_key_send"
            "done" -> "S2_key_done"
            "confirm" -> "S2_key_confirm"
            else -> null
        }

    private fun canonicalLayoutKeySuffix(suffix: String, prefix: String): String {
        val lower = suffix.trim().lowercase(Locale.ROOT)
        if (prefix.equals("S7", ignoreCase = true)) {
            return when (lower) {
                "6" -> "star"
                "7" -> "symbol"
                "8" -> "comma"
                else -> lower
            }
        }
        return when (lower) {
            "del", "backspace" -> "delete"
            "spacebar" -> "space"
            "newline", "newline_clear" -> "enter"
            "back", "re_enter" -> "return"
            else -> lower
        }
    }

    private fun dedupeSwaps(swaps: List<SwapPair>): List<SwapPair> {
        val result = ArrayList<SwapPair>()
        swaps.forEach { pair ->
            if (result.none { it.sameAs(pair) }) {
                result += pair
            }
        }
        return result
    }

    private fun layoutNamesForAsset(assetPath: String): Set<String> {
        val rawName = assetPath.substringAfterLast('/').substringBeforeLast('.')
        val result = linkedSetOf<String>()
        sequenceOf(rawName)
            .flatMap { name ->
                sequenceOf(
                    name,
                    name.removeSuffix("Keyboard"),
                    name.removeSuffix("KeyboardLand"),
                    name.removeSuffix("KeyboardSplit"),
                    name.removeSuffix("KeyboardLargeSplit"),
                    name.removeSuffix("KeyboardView"),
                    name.removeSuffix("KeyboardViewLand")
                )
            }
            .mapNotNull(::normalizedLayoutName)
            .forEach { name ->
                result.add(name)
                result.addAll(layoutAliasesForName(name))
            }
        return result
    }

    private fun layoutAliasesForName(name: String): Set<String> =
        when (name) {
            "s2chineseqwerty", "s3englishqwerty", "s9doublepinqwerty", "s17wubiqwerty",
            "chineseqwerty", "englishqwerty", "doublepinqwerty", "wubiqwerty", "qwerty" ->
                linkedSetOf(
                    "s2chineseqwerty",
                    "s3englishqwerty",
                    "s9doublepinqwerty",
                    "s17wubiqwerty",
                    "chineseqwerty",
                    "englishqwerty",
                    "doublepinqwerty",
                    "wubiqwerty",
                    "qwerty"
                )
            "s1chineset9", "s8doublepint9", "chineset9", "doublepint9", "t9" ->
                linkedSetOf("s1chineset9", "s8doublepint9", "chineset9", "doublepint9", "t9")
            "s7stroket9", "stroket9", "stroke" ->
                linkedSetOf("s7stroket9", "stroket9", "stroke")
            "s4number", "s26purenumber", "number", "purenumber", "numeric" ->
                linkedSetOf("s4number", "s26purenumber", "number", "purenumber", "numeric")
            "s27handwritefindwordt9", "s27", "handwritefindwordt9" ->
                linkedSetOf("s27handwritefindwordt9", "s27", "handwritefindwordt9")
            "s28handwritefindwordt26", "s28", "handwritefindwordt26" ->
                linkedSetOf("s28handwritefindwordt26", "s28", "handwritefindwordt26")
            else -> emptySet()
        }

    private fun normalizedLayoutName(value: String?): String? {
        val compact = value.orEmpty()
            .substringAfterLast('/')
            .substringBeforeLast('.')
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "")
            .takeIf { it.isNotEmpty() }
            ?: return null
        return compact
            .removeSuffix("KeyboardLargeSplit")
            .removeSuffix("KeyboardSplit")
            .removeSuffix("KeyboardViewLand")
            .removeSuffix("KeyboardView")
            .removeSuffix("KeyboardLand")
            .removeSuffix("Keyboard")
            .lowercase(Locale.ROOT)
    }

    private fun putRepeated(node: JSONObject, name: String, value: Any) {
        val length = node.optJSONArray(name)?.length()
            ?: node.optJSONArray("id")?.length()
            ?: 1
        if (length <= 1 && !node.opt(name).let { it is JSONArray }) {
            node.put(name, value)
            return
        }
        val values = JSONArray()
        repeat(length.coerceAtLeast(1)) { values.put(value) }
        node.put(name, values)
    }
}
