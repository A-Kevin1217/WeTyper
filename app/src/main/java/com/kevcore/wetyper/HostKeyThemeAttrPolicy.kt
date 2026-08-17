package com.kevcore.wetyper

import java.util.Locale

/** Semantic classifier for host R.attr fields. It deliberately rejects unrelated attributes. */
object HostKeyThemeAttrPolicy {
    enum class Role {
        NormalFill,
        FunctionFill,
        SearchFill,
        SendFill,
        ActionFill,
        NormalPressed,
        FunctionPressed,
        SearchPressed,
        SendPressed,
        ActionPressed,
        NormalShadow,
        FunctionShadow,
        SearchShadow,
        SendShadow,
        ActionShadow,
        Border,
        Divider
    }

    fun classify(fieldName: String?): Role? {
        val name = fieldName?.lowercase(Locale.ROOT) ?: return null
        if (name == "ime_color_divider") return Role.Divider
        if (!name.startsWith("ime_color_btn_") && !name.startsWith("ime_key_")) return null
        if (name.contains("border")) return Role.Border
        val shadow = name.contains("_shadow") || name.endsWith("_shadow_color")
        if (shadow) {
            return when {
                name.contains("_white_") -> Role.NormalShadow
                name.contains("_grey_") -> Role.FunctionShadow
                name.contains("_search_") -> Role.SearchShadow
                name.contains("_send_") -> Role.SendShadow
                name.contains("_green_") || name.contains("_brand_") || name.contains("_theme_") ||
                    name.contains("_enter_") -> Role.ActionShadow
                else -> null
            }
        }
        val fill = name.endsWith("_bg") || name.endsWith("_color")
        if (fill && !name.contains("press") && !name.contains("shadow")) {
            return when {
                name.contains("_white_") -> Role.NormalFill
                name.contains("_grey_") -> Role.FunctionFill
                name.contains("_search_") -> Role.SearchFill
                name.contains("_send_") -> Role.SendFill
                name.contains("_green_") || name.contains("_brand_") || name.contains("_theme_") -> Role.ActionFill
                name.contains("_enter_") -> Role.ActionFill
                else -> null
            }
        }
        val pressed = name.contains("_press") || name.contains("pressed_mask") || name.contains("_pressed_color")
        if (!pressed) return null
        return when {
            name.contains("_white_") -> Role.NormalPressed
            name.contains("_grey_") -> Role.FunctionPressed
            name.contains("_search_") -> Role.SearchPressed
            name.contains("_send_") -> Role.SendPressed
            name.contains("_green_") || name.contains("_brand_") || name.contains("_theme_") ||
            name.contains("_enter_") -> Role.ActionPressed
            else -> null
        }
    }

    fun isRequired352Role(fieldName: String): Boolean = fieldName in setOf(
        "ime_color_btn_white_press", "ime_color_btn_grey_press", "ime_color_btn_green_press",
        "ime_color_divider"
    )
}
