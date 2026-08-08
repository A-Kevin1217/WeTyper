package com.kevcore.wetyper

/** Fail-closed classification for the host's number-switch key.
 *
 * Text, coordinates and shared drawer/XML state are intentionally ignored: emoji and number
 * switch keys can expose the same transient fields while the host binds a keyboard.
 */
internal object NumberSwitchIdentityPolicy {
    private val numberResourceNames = setOf(
        "ime_key_number_switch",
        "ime_key_switch_number",
        "keyboard_number_switch"
    )
    private val numberKeyIds = setOf("num", "number_switch", "switch_number")
    private val emojiMarkers = setOf("emoji", "ime_click_emoji", "s11")
    private val numberSwitchTouchCodes = setOf(5, 14, 15)

    fun isReliableNumberSwitch(
        resourceName: String?,
        keyboardClassName: String?,
        keyId: String?,
        touchFunctionCode: Int? = null
    ): Boolean {
        val resource = resourceName.orEmpty().trim().lowercase()
        val keyboard = keyboardClassName.orEmpty().trim().lowercase()
        val identity = keyId.orEmpty().trim().lowercase()
        if (listOf(resource, keyboard, identity).any { value -> emojiMarkers.any(value::contains) }) {
            return false
        }
        if (identity !in numberKeyIds) return false
        if (!keyboard.contains("keyboard") || keyboard.contains("emoji")) return false
        if (resource in numberResourceNames) return true
        return resource.isEmpty() && touchFunctionCode in numberSwitchTouchCodes
    }
}
