package com.kevcore.wetyper

import java.util.Locale

/** Semantic classifier for host R.attr fields. It deliberately rejects unrelated attributes. */
object HostKeyThemeAttrPolicy {
    enum class Role {
        NormalFill,
        FunctionFill,
        SendFill,
        ActionFill,
        NormalPressed,
        FunctionPressed,
        ActionPressed,
        NormalShadow,
        FunctionShadow,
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
                name.contains("_grey_") || name.contains("_enter_") -> Role.FunctionShadow
                name.contains("_green_") || name.contains("_brand_") || name.contains("_theme_") ||
                    name.contains("_send_") -> Role.ActionShadow
                else -> null
            }
        }
        val fill = name.endsWith("_bg") || name.endsWith("_color")
        if (fill && !name.contains("press") && !name.contains("shadow")) {
            return when {
                name.contains("_white_") -> Role.NormalFill
                name.contains("_grey_") -> Role.FunctionFill
                name.contains("_green_") || name.contains("_brand_") || name.contains("_theme_") ||
                    name.contains("_send_") -> Role.SendFill
                name.contains("_enter_") -> Role.FunctionFill
                else -> null
            }
        }
        val pressed = name.contains("_press") || name.contains("pressed_mask") || name.contains("_pressed_color")
        if (!pressed) return null
        return when {
            name.contains("_white_") -> Role.NormalPressed
            name.contains("_grey_") -> Role.FunctionPressed
            name.contains("_green_") || name.contains("_brand_") || name.contains("_theme_") ||
                name.contains("_send_") -> Role.ActionPressed
            name.contains("_enter_") -> Role.FunctionPressed
            else -> null
        }
    }

    fun isRequired352Role(fieldName: String): Boolean = fieldName in setOf(
        "ime_color_btn_white_press", "ime_color_btn_grey_press", "ime_color_btn_green_press",
        "ime_color_divider"
    )
}
