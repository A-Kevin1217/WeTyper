package com.kevcore.wetyper

/** Identity guard for host keyboard special keys. Emoji keys must never inherit number-switch text. */
internal object EmojiKeyIdentityPolicy {
    private val emojiMarkers = setOf("emoji", "ime_click_emoji", "s11", "emotion", "sticker", "emoticon", "face", "smiley", "expression", "icon_emoji")
    private val numberMarkers = setOf("num", "number", "123", "number_switch", "switch_number")

    fun isEmoji(resourceName: String?, keyId: String?, className: String?): Boolean {
        val values = listOf(resourceName, keyId, className).map { it.orEmpty().lowercase() }
        return values.any { value -> emojiMarkers.any(value::contains) }
    }

    fun isNumberSwitch(resourceName: String?, keyId: String?, className: String?): Boolean {
        if (isEmoji(resourceName, keyId, className)) return false
        val id = keyId.orEmpty().lowercase()
        val resource = resourceName.orEmpty().lowercase()
        return id in setOf("num", "number_switch", "switch_number") ||
            resource.contains("number_switch") || resource.contains("switch_number")
    }

    /** Keep the emoji label; only a confirmed number-switch identity may use numeric fallback. */
    fun preserveEmojiLabel(resourceName: String?, keyId: String?, className: String?, original: String): String? =
        if (isEmoji(resourceName, keyId, className)) original else null
}
