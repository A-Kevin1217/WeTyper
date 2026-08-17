package com.kevcore.wetyper

import java.util.Locale

object KeyDisplayCustomizationPolicy {
    enum class Mode(val id: String) {
        Text("text"),
        Icon("icon");

        companion object {
            fun from(value: String?): Mode = entries.firstOrNull {
                it.id.equals(value?.trim(), ignoreCase = true)
            } ?: Text
        }
    }

    data class Replacement(
        val keyId: String,
        val mode: Mode,
        val text: String,
        val customIconPath: String = "",
        val customIconData: String = "",
        val customIconExtension: String = ""
    ) {
        val hasCustomIcon: Boolean get() =
            mode == Mode.Icon && (customIconPath.isNotBlank() || customIconData.isNotBlank())
    }

    private val builtinIcons = mapOf(
        "tick" to "✓",
        "enter" to "↵",
        "re_enter" to "↩",
        "magnifier" to "⌕",
        "right_arrow" to "›",
        "up_arrow" to "⌃",
        "delete" to "⌫",
        "space" to "Space"
    )

    fun builtinIconText(type: String?): String =
        builtinIcons[type?.trim()?.lowercase(Locale.ROOT)].orEmpty()

    fun sanitizeText(value: String?): String {
        val normalized = value.orEmpty()
            .replace('\n', ' ')
            .replace('\t', ' ')
            .trim()
        if (normalized.isBlank()) return ""
        val builder = StringBuilder()
        val iterator = normalized.codePoints().iterator()
        while (iterator.hasNext() && builder.codePointCount(0, builder.length) < 6) {
            builder.appendCodePoint(iterator.nextInt())
        }
        return builder.toString()
    }

    fun resolve(
        enabled: Boolean,
        keyId: String?,
        modeValue: String?,
        customText: String?,
        iconType: String?,
        customIconPath: String? = null,
        customIconData: String? = null,
        customIconExtension: String? = null
    ): Replacement? {
        val id = keyId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (!enabled) return null
        val mode = Mode.from(modeValue)
        val customPath = customIconPath.orEmpty().trim().takeIf {
            mode == Mode.Icon && iconType?.trim()?.equals("custom", ignoreCase = true) == true
        }.orEmpty()
        val customData = customIconData.orEmpty().trim().takeIf {
            mode == Mode.Icon && iconType?.trim()?.equals("custom", ignoreCase = true) == true
        }.orEmpty()
        val customExt = customIconExtension.orEmpty().trim().lowercase(Locale.ROOT).takeIf {
            it in setOf("svg", "xml", "png", "webp")
        }.orEmpty()
        val text = when (mode) {
            Mode.Text -> sanitizeText(customText)
            Mode.Icon -> {
                if (iconType?.trim()?.equals("custom", ignoreCase = true) == true &&
                    customPath.isBlank() &&
                    customData.isBlank()
                ) {
                    ""
                } else {
                    sanitizeText(builtinIconText(iconType).ifBlank { customText.orEmpty() })
                }
            }
        }
        if (text.isBlank() && customPath.isBlank() && customData.isBlank()) return null
        return Replacement(id, mode, text, customPath, customData, customExt)
    }
}
