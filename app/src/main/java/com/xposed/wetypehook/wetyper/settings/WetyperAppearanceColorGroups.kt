package com.xposed.wetypehook.wetype.settings

import androidx.annotation.StringRes
import com.xposed.wetypehook.R

const val LIGHT_KEY_COLOR_GROUP_ID = "transparent_h6"
const val DARK_KEY_COLOR_GROUP_ID = "transparent_l0"
const val LIGHT_FUNCTION_KEY_COLOR_GROUP_ID = "function_key_light"
const val DARK_FUNCTION_KEY_COLOR_GROUP_ID = "function_key_dark"
const val LIGHT_SEARCH_KEY_COLOR_GROUP_ID = "search_key_light"
const val DARK_SEARCH_KEY_COLOR_GROUP_ID = "search_key_dark"
const val LIGHT_SEND_KEY_COLOR_GROUP_ID = "send_key_light"
const val DARK_SEND_KEY_COLOR_GROUP_ID = "send_key_dark"
const val LIGHT_KEY_PRESSED_COLOR_GROUP_ID = "key_pressed_light"
const val DARK_KEY_PRESSED_COLOR_GROUP_ID = "key_pressed_dark"
const val LIGHT_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID = "function_key_pressed_light"
const val DARK_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID = "function_key_pressed_dark"
const val LIGHT_SEARCH_KEY_PRESSED_COLOR_GROUP_ID = "search_key_pressed_light"
const val DARK_SEARCH_KEY_PRESSED_COLOR_GROUP_ID = "search_key_pressed_dark"
const val LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID = "send_key_pressed_light"
const val DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID = "send_key_pressed_dark"
const val LIGHT_KEY_BORDER_COLOR_GROUP_ID = "key_border_light"
const val DARK_KEY_BORDER_COLOR_GROUP_ID = "key_border_dark"
const val LIGHT_KEY_SHADOW_COLOR_GROUP_ID = "key_shadow_light"
const val DARK_KEY_SHADOW_COLOR_GROUP_ID = "key_shadow_dark"
const val LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID = "function_key_shadow_light"
const val DARK_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID = "function_key_shadow_dark"
const val LIGHT_SEARCH_KEY_SHADOW_COLOR_GROUP_ID = "search_key_shadow_light"
const val DARK_SEARCH_KEY_SHADOW_COLOR_GROUP_ID = "search_key_shadow_dark"
const val LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID = "send_key_shadow_light"
const val DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID = "send_key_shadow_dark"
const val LIGHT_POPUP_BACKGROUND_COLOR_GROUP_ID = "popup_background_light"
const val DARK_POPUP_BACKGROUND_COLOR_GROUP_ID = "popup_background_dark"

enum class WeTypeAppearanceColorMode {
    Direct,
    HueShift
}

data class WeTypeAppearanceColorGroup(
    val id: String,
    val displayName: String,
    val defaultColor: Int,
    val colorResourceNames: Set<String> = emptySet(),
    val themeAttributeNames: Set<String> = emptySet(),
    val colorMode: WeTypeAppearanceColorMode = WeTypeAppearanceColorMode.Direct
) {
    val entryCount: Int
        get() = colorResourceNames.size + themeAttributeNames.size

    val isKeyColorGroup: Boolean
        get() = id == LIGHT_KEY_COLOR_GROUP_ID ||
            id == DARK_KEY_COLOR_GROUP_ID ||
            id == LIGHT_FUNCTION_KEY_COLOR_GROUP_ID ||
            id == DARK_FUNCTION_KEY_COLOR_GROUP_ID ||
            id == LIGHT_SEARCH_KEY_COLOR_GROUP_ID ||
            id == DARK_SEARCH_KEY_COLOR_GROUP_ID ||
            id == LIGHT_SEND_KEY_COLOR_GROUP_ID ||
            id == DARK_SEND_KEY_COLOR_GROUP_ID
}

object WeTypeAppearanceColorGroups {
    val groups: List<WeTypeAppearanceColorGroup> = listOf(
        WeTypeAppearanceColorGroup(
            id = "theme_color",
            displayName = "品牌强调色",
            defaultColor = 0x9F3D85FE.toInt(),
            colorMode = WeTypeAppearanceColorMode.HueShift,
            colorResourceNames = setOf(
                "Brand", "Brand_100", "Brand_100_CARE", "Brand_120", "Brand_170",
                "Brand_80", "Brand_80_CARE", "Brand_90", "Brand_90_CARE",
                "Brand_Alpha_0_1", "Brand_Alpha_0_2", "Brand_Alpha_0_2_CARE",
                "Brand_Alpha_0_3", "Brand_Alpha_0_5", "Brand_BG_100",
                "Brand_BG_100_CARE", "Brand_BG_110", "Brand_BG_130", "Brand_BG_90",
                "Green", "Green_100", "Green_100_CARE", "Green_120", "Green_170",
                "Green_80", "Green_80_CARE", "Green_90", "Green_90_CARE",
                "Green_BG_100", "Green_BG_110", "Green_BG_130", "Green_BG_90",
                "LightGreen", "LightGreen_100", "LightGreen_100_CARE", "LightGreen_120",
                "LightGreen_170", "LightGreen_80", "LightGreen_80_CARE",
                "LightGreen_90", "LightGreen_90_CARE", "LightGreen_BG_100",
                "LightGreen_BG_110", "LightGreen_BG_130", "LightGreen_BG_90",
                // Candidate and button text resources have their own appearance paths. Keeping
                // them in the brand group makes light/dark text settings fight a global tint.
                "ime_color_14_Alpha_10", "ime_color_14_Alpha_10_light",
                "ime_color_14_Alpha_20", "ime_color_14_Alpha_20_light",
                "ime_color_14_Alpha_30", "ime_color_14_Alpha_30_light",
                "ime_color_14_Alpha_50_dark", "ime_color_14_Alpha_50_light",
                "ime_color_14_dark", "ime_color_14_light",
                "ime_candidate_content_select_bg_color_light",
                "ime_skin_candidate_content_select_bg_color",
                "ime_skin_color_14", "ime_skin_color_14_Alpha_20",
                "ime_skin_color_14_Alpha_50", "ime_skin_color_19",
                "ime_skin_color_divider", "ime_skin_color_emoji_enter_btn_bg_disabled",
                "ime_skin_dark_Brand_90", "ime_skin_dark_candidate_content_select_bg_color",
                "ime_skin_dark_color_14", "ime_skin_dark_color_14_Alpha_20",
                "ime_skin_dark_color_14_Alpha_50",
                "ime_skin_dark_color_emoji_enter_btn_bg_disabled",
                "level_best_color", "level_middle_color", "level_normal_color",
                "material_deep_teal_500", "toasterro"
            )
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_KEY_COLOR_GROUP_ID,
            displayName = "浅色模式普通键色",
            defaultColor = 0xABFFFFFF.toInt(),
            colorResourceNames = setOf("ime_skin_key_white_color")
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_KEY_COLOR_GROUP_ID,
            displayName = "深色模式普通键色",
            defaultColor = 0x2BEDEDED,
            colorResourceNames = setOf("ime_skin_dark_key_white_color")
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_FUNCTION_KEY_COLOR_GROUP_ID,
            displayName = "浅色模式功能键色",
            defaultColor = 0xABFFFFFF.toInt(),
            colorResourceNames = setOf("ime_skin_key_grey_color")
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_FUNCTION_KEY_COLOR_GROUP_ID,
            displayName = "深色模式功能键色",
            defaultColor = 0x2BEDEDED,
            colorResourceNames = setOf("ime_skin_dark_key_grey_color")
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_SEARCH_KEY_COLOR_GROUP_ID,
            displayName = "浅色模式动作键色",
            defaultColor = 0x9F3D85FE.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_SEARCH_KEY_COLOR_GROUP_ID,
            displayName = "深色模式动作键色",
            defaultColor = 0x9F3D85FE.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_SEND_KEY_COLOR_GROUP_ID,
            displayName = "浅色模式动作键色",
            defaultColor = 0x9F3D85FE.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_SEND_KEY_COLOR_GROUP_ID,
            displayName = "深色模式动作键色",
            defaultColor = 0x9F3D85FE.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "浅色模式普通键按下色",
            defaultColor = 0xFFE5E7EB.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "深色模式普通键按下色",
            defaultColor = 0xFF5A5A5A.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "浅色模式功能键按下色",
            defaultColor = 0xFFD9DDE3.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_FUNCTION_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "深色模式功能键按下色",
            defaultColor = 0xFF666666.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_SEARCH_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "浅色模式动作键按下色",
            defaultColor = 0xFF2F6FD6.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_SEARCH_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "深色模式动作键按下色",
            defaultColor = 0xFF6F9DF1.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_SEND_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "浅色模式动作键按下色",
            defaultColor = 0xFF2F6FD6.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_SEND_KEY_PRESSED_COLOR_GROUP_ID,
            displayName = "深色模式动作键按下色",
            defaultColor = 0xFF6F9DF1.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_KEY_BORDER_COLOR_GROUP_ID,
            displayName = "浅色模式按键边框色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_KEY_BORDER_COLOR_GROUP_ID,
            displayName = "深色模式按键边框色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "浅色模式普通键阴影色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "深色模式普通键阴影色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "浅色模式功能键阴影色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "深色模式功能键阴影色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_SEARCH_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "浅色模式动作键阴影色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_SEARCH_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "深色模式动作键阴影色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "浅色模式动作键阴影色",
            defaultColor = 0x00000000
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID,
            displayName = "深色模式动作键阴影色",
            defaultColor = 0x00000000
        ),
        // Paint-only groups: no resource names means they cannot globally tint host resources.
        WeTypeAppearanceColorGroup(
            id = LIGHT_POPUP_BACKGROUND_COLOR_GROUP_ID,
            displayName = "浅色模式按键气泡背景",
            defaultColor = 0xFFFFFFFF.toInt()
        ),
        WeTypeAppearanceColorGroup(
            id = DARK_POPUP_BACKGROUND_COLOR_GROUP_ID,
            displayName = "深色模式按键气泡背景",
            defaultColor = 0xFF333333.toInt()
        )
    )

    val obsoleteGroupIds: Set<String> = setOf(
        "transparent",
        "dark_gray",
        "accent_blue",
        "accent_blue_overlay",
        "medium_gray",
        "pale_blue",
        "pale_surface",
        "off_white",
        "white"
    )

    private val groupsById = groups.associateBy { it.id }
    private val colorNameToGroup = groups.flatMap { group ->
        group.colorResourceNames.map { name -> name to group }
    }.toMap()
    private val themeAttributeToGroup = groups.flatMap { group ->
        group.themeAttributeNames.map { name -> name to group }
    }.toMap()

    fun defaultColors(): Map<String, Int> = groups.associate { it.id to it.defaultColor }

    fun findById(id: String): WeTypeAppearanceColorGroup? = groupsById[id]

    fun findByColorName(name: String): WeTypeAppearanceColorGroup? = colorNameToGroup[name]

    fun findByThemeAttributeName(name: String): WeTypeAppearanceColorGroup? = themeAttributeToGroup[name]
}
