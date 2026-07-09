package com.kevcore.wetyper;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

import de.robv.android.xposed.XSharedPreferences;

final class ActionConfig {
    static final String MODULE_PACKAGE = "com.kevcore.wetyper";
    static final String PREFS_NAME = "swipe_actions";
    static final String PERSONALIZATION_PREFS_NAME = "wetype_settings";
    static final String STATUS_PREFS_NAME = "hook_status";
    static final String ACTION_RELOAD = "com.kevcore.wetyper.action.RELOAD_CONFIG";
    static final String ACTION_RESTART_IME = "com.kevcore.wetyper.action.RESTART_IME";
    static final String ACTION_HOOK_ACTIVE = "com.kevcore.wetyper.action.HOOK_ACTIVE";
    static final String TARGET_PACKAGE = "com.tencent.wetype";
    static final String EXTRA_CONFIG_BUNDLE = "com.kevcore.wetyper.extra.CONFIG_BUNDLE";
    static final String EXTRA_PERSONALIZATION_BUNDLE = "com.kevcore.wetyper.extra.PERSONALIZATION_BUNDLE";
    static final String KEY_LAST_ACTIVE_TIME = "last_active_time";
    static final String KEY_LAST_ACTIVE_PACKAGE = "last_active_package";
    static final String KEY_LAST_ACTIVE_STAGE = "last_active_stage";
    static final String KEY_CONFIG_VERSION = "config_version";
    static final String KEY_MODULE_ACTIVATED = "module_activated";
    static final String KEY_UI_APPEARANCE_ENABLED = "ui_appearance_enabled";
    static final String KEY_UI_DISABLE_HOT_UPDATE = "ui_disable_hot_update";
    static final String KEY_UI_BRAND_COLOR = "ui_brand_color";
    static final String KEY_UI_BRAND_COLOR_DIRECT = "ui_brand_color_direct";
    static final String KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND = "ui_candidate_first_color_follow_brand";
    static final String KEY_UI_CANDIDATE_COLOR_LIGHT = "ui_candidate_color_light";
    static final String KEY_UI_CANDIDATE_COLOR_DARK = "ui_candidate_color_dark";
    static final String KEY_UI_LIGHT_BG_COLOR = "ui_light_bg_color";
    static final String KEY_UI_DARK_BG_COLOR = "ui_dark_bg_color";
    static final String KEY_UI_LIGHT_BG_ALPHA = "ui_light_bg_alpha";
    static final String KEY_UI_DARK_BG_ALPHA = "ui_dark_bg_alpha";
    static final String KEY_UI_BG_COLOR_COUNT = "ui_bg_color_count";
    static final String KEY_UI_BG_GRADIENT_TYPE = "ui_bg_gradient_type";
    static final String KEY_UI_BG_GRADIENT_EFFECT = "ui_bg_gradient_effect";
    static final String KEY_UI_BG_GRADIENT_ANGLE = "ui_bg_gradient_angle";
    static final String KEY_UI_BG_GRADIENT_CENTER_X = "ui_bg_gradient_center_x";
    static final String KEY_UI_BG_GRADIENT_CENTER_Y = "ui_bg_gradient_center_y";
    static final String KEY_UI_BG_GRADIENT_RADIUS = "ui_bg_gradient_radius";
    static final String KEY_UI_BG_GRADIENT_BALANCE = "ui_bg_gradient_balance";
    static final String KEY_UI_LIGHT_BG_COLOR_2 = "ui_light_bg_color_2";
    static final String KEY_UI_LIGHT_BG_COLOR_3 = "ui_light_bg_color_3";
    static final String KEY_UI_DARK_BG_COLOR_2 = "ui_dark_bg_color_2";
    static final String KEY_UI_DARK_BG_COLOR_3 = "ui_dark_bg_color_3";
    static final String KEY_UI_BG_WALLPAPER_ENABLED = "ui_bg_wallpaper_enabled";
    static final String KEY_UI_BG_WALLPAPER_PATH = "ui_bg_wallpaper_path";
    static final String KEY_UI_BG_WALLPAPER_NAME = "ui_bg_wallpaper_name";
    static final String KEY_UI_BG_WALLPAPER_ALPHA = "ui_bg_wallpaper_alpha";
    static final String KEY_UI_BG_WALLPAPER_MAIN_ENABLED = KEY_UI_BG_WALLPAPER_ENABLED;
    static final String KEY_UI_BG_WALLPAPER_MAIN_PATH = KEY_UI_BG_WALLPAPER_PATH;
    static final String KEY_UI_BG_WALLPAPER_MAIN_NAME = KEY_UI_BG_WALLPAPER_NAME;
    static final String KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED = "ui_bg_wallpaper_clipboard_enabled";
    static final String KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH = "ui_bg_wallpaper_clipboard_path";
    static final String KEY_UI_BG_WALLPAPER_CLIPBOARD_NAME = "ui_bg_wallpaper_clipboard_name";
    static final String KEY_UI_BG_WALLPAPER_EMOJI_ENABLED = "ui_bg_wallpaper_emoji_enabled";
    static final String KEY_UI_BG_WALLPAPER_EMOJI_PATH = "ui_bg_wallpaper_emoji_path";
    static final String KEY_UI_BG_WALLPAPER_EMOJI_NAME = "ui_bg_wallpaper_emoji_name";
    static final String KEY_UI_LIGHT_KEY_COLOR = "ui_light_key_color";
    static final String KEY_UI_DARK_KEY_COLOR = "ui_dark_key_color";
    static final String KEY_UI_LIGHT_FUNCTION_KEY_COLOR = "ui_light_function_key_color";
    static final String KEY_UI_DARK_FUNCTION_KEY_COLOR = "ui_dark_function_key_color";
    static final String KEY_UI_LIGHT_SEND_KEY_COLOR = "ui_light_send_key_color";
    static final String KEY_UI_DARK_SEND_KEY_COLOR = "ui_dark_send_key_color";
    static final String KEY_UI_LIGHT_KEY_BORDER_COLOR = "ui_light_key_border_color";
    static final String KEY_UI_DARK_KEY_BORDER_COLOR = "ui_dark_key_border_color";
    static final String KEY_UI_KEY_BG_ALPHA = "ui_key_bg_alpha";
    static final String KEY_UI_KEY_CORNER_RADIUS = "ui_key_corner_radius";
    static final String KEY_UI_CANDIDATE_BG_ALPHA = "ui_candidate_bg_alpha";
    static final String KEY_UI_CANDIDATE_BG_ALPHA_LIGHT = "ui_candidate_bg_alpha_light";
    static final String KEY_UI_CANDIDATE_BG_ALPHA_DARK = "ui_candidate_bg_alpha_dark";
    static final String KEY_UI_CANDIDATE_BG_COLOR_LIGHT = "ui_candidate_bg_color_light";
    static final String KEY_UI_CANDIDATE_BG_COLOR_DARK = "ui_candidate_bg_color_dark";
    static final String KEY_UI_CANDIDATE_BG_CORNER = "ui_candidate_bg_corner";
    static final String KEY_UI_CANDIDATE_BG_LEFT_MARGIN = "ui_candidate_bg_left_margin";
    static final String KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN = "ui_candidate_pinyin_left_margin";
    static final String KEY_UI_CANDIDATE_PINYIN_TOP_PADDING = "ui_candidate_pinyin_top_padding";
    static final String KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING = "ui_candidate_pinyin_bottom_padding";
    static final String KEY_UI_TOOLBAR_ICON_BG_OPACITY = "ui_toolbar_icon_bg_opacity";
    static final String KEY_UI_LOGO_ENABLED = "ui_logo_enabled";
    static final String KEY_UI_LOGO_HIDE_ENABLED = "ui_logo_hide_enabled";
    static final String KEY_UI_FORCE_P_LOGO_ENABLED = "ui_force_p_logo_enabled";
    static final String KEY_UI_LOGO_COLOR = "ui_logo_color";
    static final String KEY_UI_PANEL_HIDE_ENABLED = "ui_panel_hide_enabled";
    static final String KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED = "ui_clipboard_auto_return_enabled";
    static final String KEY_UI_CLIPBOARD_PIN_TOP_ENABLED = "ui_clipboard_pin_top_enabled";
    static final String KEY_UI_EMOJI_AUTO_RETURN_ENABLED = "ui_emoji_auto_return_enabled";
    static final String KEY_UI_SYSTEM_FONT_ENABLED = "ui_system_font_enabled";
    static final String KEY_UI_CUSTOM_FONT_ENABLED = "ui_custom_font_enabled";
    static final String KEY_UI_CUSTOM_FONT_PATH = "ui_custom_font_path";
    static final String KEY_UI_CUSTOM_FONT_NAME = "ui_custom_font_name";
    static final String KEY_UI_CUSTOM_LOGO_ENABLED = "ui_custom_logo_enabled";
    static final String KEY_UI_CUSTOM_LOGO_PATH = "ui_custom_logo_path";
    static final String KEY_UI_CUSTOM_LOGO_NAME = "ui_custom_logo_name";
    static final String KEY_UI_WINDOW_BLUR_ENABLED = "ui_window_blur_enabled";
    static final String KEY_UI_WINDOW_BLUR_RADIUS = "ui_window_blur_radius";
    static final String KEY_UI_WINDOW_CORNER_RADIUS = "ui_window_corner_radius";
    static final String KEY_UI_EDGE_HIGHLIGHT_ENABLED = "ui_edge_highlight_enabled";
    static final String KEY_UI_EDGE_HIGHLIGHT_INTENSITY = "ui_edge_highlight_intensity";
    static final String KEY_SWIPE_LABEL_ENABLED = "swipe_label_enabled";
    static final String KEY_SWIPE_LABEL_TEXT_SIZE = "swipe_label_text_size";
    static final String KEY_SWIPE_LABEL_TEXT_SIZE_T9 = "swipe_label_text_size_t9";
    static final String KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY = "swipe_label_text_size_qwerty";
    static final String KEY_SWIPE_LABEL_TEXT_SIZE_SPECIAL = "swipe_label_text_size_special";
    static final String KEY_SWIPE_LABEL_OFFSET_X = "swipe_label_offset_x";
    static final String KEY_SWIPE_LABEL_OFFSET_Y = "swipe_label_offset_y";
    static final String KEY_SWIPE_LABEL_COLOR_LIGHT = "swipe_label_color_light";
    static final String KEY_SWIPE_LABEL_COLOR_DARK = "swipe_label_color_dark";
    static final String KEY_SWIPE_THRESHOLD_DP = "swipe_threshold_dp";
    static final String KEY_HAPTIC_ENABLED = "haptic_enabled";
    static final String KEY_HAPTIC_DOWN_MODE = "haptic_down_mode";
    static final String KEY_HAPTIC_UP_MODE = "haptic_up_mode";
    static final String KEY_HAPTIC_DOWN_SYSTEM_STYLE = "haptic_down_system_style";
    static final String KEY_HAPTIC_UP_SYSTEM_STYLE = "haptic_up_system_style";
    static final String KEY_HAPTIC_DOWN_DURATION_MS = "haptic_down_duration_ms";
    static final String KEY_HAPTIC_UP_DURATION_MS = "haptic_up_duration_ms";
    static final String KEY_HAPTIC_DOWN_STRENGTH = "haptic_down_strength";
    static final String KEY_HAPTIC_UP_STRENGTH = "haptic_up_strength";
    static final String KEY_MIUI_BOTTOM_ENABLED = "miui_bottom_enabled";
    static final String KEY_MIUI_BOTTOM_UNLOCK_SUPPORT = "miui_bottom_unlock_support";
    static final String KEY_MIUI_BOTTOM_PREVENT_REMOVE = "miui_bottom_prevent_remove";
    static final String KEY_MIUI_BOTTOM_WHITELIST = "miui_bottom_whitelist";
    static final String KEY_MIUI_BOTTOM_COLOR_ENABLED = "miui_bottom_color_enabled";
    static final String KEY_MIUI_BOTTOM_AUTO_COLOR = "miui_bottom_auto_color";
    static final String KEY_MIUI_BOTTOM_DISABLE_XIAOAI = "miui_bottom_disable_xiaoai";
    static final String KEY_MIUI_BOTTOM_LOAD_DEX = "miui_bottom_load_dex";
    static final String KEY_MIUI_BOTTOM_PHONE_WINDOW = "miui_bottom_phone_window";
    static final String KEY_MIUI_BOTTOM_CUSTOM_COLOR = "miui_bottom_custom_color";

    static final boolean DEFAULT_UI_APPEARANCE_ENABLED = false;
    static final boolean DEFAULT_UI_DISABLE_HOT_UPDATE = true;
    static final int DEFAULT_UI_BRAND_COLOR = 0x9F3D85FE;
    static final boolean DEFAULT_UI_BRAND_COLOR_DIRECT = true;
    static final boolean DEFAULT_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND = false;
    static final int DEFAULT_UI_CANDIDATE_COLOR_LIGHT = 0xFF000000;
    static final int DEFAULT_UI_CANDIDATE_COLOR_DARK = 0xFFFFFFFF;
    static final int DEFAULT_UI_LIGHT_BG_COLOR = 0xFFDEDFE3;
    static final int DEFAULT_UI_DARK_BG_COLOR = 0xFF1F1F1F;
    static final int DEFAULT_UI_LIGHT_BG_ALPHA = 150;
    static final int DEFAULT_UI_DARK_BG_ALPHA = 150;
    static final int DEFAULT_UI_BG_COLOR_COUNT = 1;
    static final int DEFAULT_UI_BG_GRADIENT_TYPE = 0;
    static final int DEFAULT_UI_BG_GRADIENT_EFFECT = 0;
    static final int DEFAULT_UI_BG_GRADIENT_ANGLE = 90;
    static final int DEFAULT_UI_BG_GRADIENT_CENTER_X = 50;
    static final int DEFAULT_UI_BG_GRADIENT_CENTER_Y = 50;
    static final int DEFAULT_UI_BG_GRADIENT_RADIUS = 100;
    static final int DEFAULT_UI_BG_GRADIENT_BALANCE = 50;
    static final int DEFAULT_UI_LIGHT_BG_COLOR_2 = DEFAULT_UI_LIGHT_BG_COLOR;
    static final int DEFAULT_UI_LIGHT_BG_COLOR_3 = DEFAULT_UI_LIGHT_BG_COLOR;
    static final int DEFAULT_UI_DARK_BG_COLOR_2 = DEFAULT_UI_DARK_BG_COLOR;
    static final int DEFAULT_UI_DARK_BG_COLOR_3 = DEFAULT_UI_DARK_BG_COLOR;
    static final boolean DEFAULT_UI_BG_WALLPAPER_ENABLED = false;
    static final String DEFAULT_UI_BG_WALLPAPER_PATH = "";
    static final String DEFAULT_UI_BG_WALLPAPER_NAME = "未选择";
    static final int DEFAULT_UI_BG_WALLPAPER_ALPHA = 255;
    static final boolean DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED = false;
    static final String DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_PATH = "";
    static final String DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_NAME = "未选择";
    static final boolean DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED = false;
    static final String DEFAULT_UI_BG_WALLPAPER_EMOJI_PATH = "";
    static final String DEFAULT_UI_BG_WALLPAPER_EMOJI_NAME = "未选择";
    static final int DEFAULT_UI_LIGHT_KEY_COLOR = 0xFFFDFCFC;
    static final int DEFAULT_UI_DARK_KEY_COLOR = 0xFF434343;
    static final int DEFAULT_UI_LIGHT_FUNCTION_KEY_COLOR = DEFAULT_UI_LIGHT_KEY_COLOR;
    static final int DEFAULT_UI_DARK_FUNCTION_KEY_COLOR = DEFAULT_UI_DARK_KEY_COLOR;
    static final int DEFAULT_UI_LIGHT_SEND_KEY_COLOR = 0x9F3D85FE;
    static final int DEFAULT_UI_DARK_SEND_KEY_COLOR = 0x9F3D85FE;
    static final int DEFAULT_UI_LIGHT_KEY_BORDER_COLOR = 0x00000000;
    static final int DEFAULT_UI_DARK_KEY_BORDER_COLOR = 0x00000000;
    static final int DEFAULT_UI_KEY_BG_ALPHA = 255;
    static final int DEFAULT_UI_KEY_CORNER_RADIUS = 10;
    static final int DEFAULT_UI_CANDIDATE_BG_ALPHA = 255;
    static final int DEFAULT_UI_CANDIDATE_BG_ALPHA_LIGHT = DEFAULT_UI_CANDIDATE_BG_ALPHA;
    static final int DEFAULT_UI_CANDIDATE_BG_ALPHA_DARK = DEFAULT_UI_CANDIDATE_BG_ALPHA;
    static final int DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT = 0xFFDEDFE3;
    static final int DEFAULT_UI_CANDIDATE_BG_COLOR_DARK = 0xFF1F1F1F;
    static final int DEFAULT_UI_CANDIDATE_BG_CORNER = 60;
    static final int DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN = 3;
    static final int DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN = 9;
    static final int DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING = 0;
    static final int DEFAULT_UI_CANDIDATE_PINYIN_BOTTOM_PADDING = 0;
    static final int DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY = 150;
    static final boolean DEFAULT_UI_LOGO_ENABLED = true;
    static final boolean DEFAULT_UI_LOGO_HIDE_ENABLED = false;
    static final boolean DEFAULT_UI_FORCE_P_LOGO_ENABLED = false;
    static final int DEFAULT_UI_LOGO_COLOR = DEFAULT_UI_BRAND_COLOR;
    static final boolean DEFAULT_UI_PANEL_HIDE_ENABLED = true;
    static final boolean DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED = false;
    static final boolean DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED = false;
    static final boolean DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED = false;
    static final boolean DEFAULT_UI_SYSTEM_FONT_ENABLED = false;
    static final boolean DEFAULT_UI_CUSTOM_FONT_ENABLED = false;
    static final String DEFAULT_UI_CUSTOM_FONT_PATH = "";
    static final String DEFAULT_UI_CUSTOM_FONT_NAME = "未选择";
    static final boolean DEFAULT_UI_CUSTOM_LOGO_ENABLED = false;
    static final String DEFAULT_UI_CUSTOM_LOGO_PATH = "";
    static final String DEFAULT_UI_CUSTOM_LOGO_NAME = "未选择";
    static final boolean DEFAULT_UI_WINDOW_BLUR_ENABLED = true;
    static final int DEFAULT_UI_WINDOW_BLUR_RADIUS = 60;
    static final int DEFAULT_UI_WINDOW_CORNER_RADIUS = 28;
    static final boolean DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED = true;
    static final int DEFAULT_UI_EDGE_HIGHLIGHT_INTENSITY = 80;
    static final boolean DEFAULT_SWIPE_LABEL_ENABLED = true;
    static final int DEFAULT_SWIPE_LABEL_TEXT_SIZE = 10;
    static final int DEFAULT_SWIPE_LABEL_OFFSET_X = 0;
    static final int DEFAULT_SWIPE_LABEL_OFFSET_Y = 0;
    static final String DEFAULT_QWERTY_UP_SYMBOL_COLOR_LIGHT = "#D2181C22";
    static final String DEFAULT_QWERTY_UP_SYMBOL_COLOR_DARK = "#E6FFFFFF";
    static final String DEFAULT_SWIPE_LABEL_COLOR_LIGHT = DEFAULT_QWERTY_UP_SYMBOL_COLOR_LIGHT;
    static final String DEFAULT_SWIPE_LABEL_COLOR_DARK = DEFAULT_QWERTY_UP_SYMBOL_COLOR_DARK;
    static final int DEFAULT_SWIPE_THRESHOLD_DP = 24;
    static final boolean DEFAULT_HAPTIC_ENABLED = false;
    static final int DEFAULT_HAPTIC_DOWN_MODE = 0;
    static final int DEFAULT_HAPTIC_UP_MODE = 0;
    static final int DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE = 3;
    static final int DEFAULT_HAPTIC_UP_SYSTEM_STYLE = 4;
    static final int DEFAULT_HAPTIC_DOWN_DURATION_MS = 18;
    static final int DEFAULT_HAPTIC_UP_DURATION_MS = 12;
    static final int DEFAULT_HAPTIC_DOWN_STRENGTH = 140;
    static final int DEFAULT_HAPTIC_UP_STRENGTH = 90;
    static final boolean DEFAULT_MIUI_BOTTOM_ENABLED = false;
    static final boolean DEFAULT_MIUI_BOTTOM_UNLOCK_SUPPORT = true;
    static final boolean DEFAULT_MIUI_BOTTOM_PREVENT_REMOVE = true;
    static final boolean DEFAULT_MIUI_BOTTOM_WHITELIST = true;
    static final boolean DEFAULT_MIUI_BOTTOM_COLOR_ENABLED = false;
    static final boolean DEFAULT_MIUI_BOTTOM_AUTO_COLOR = true;
    static final boolean DEFAULT_MIUI_BOTTOM_DISABLE_XIAOAI = true;
    static final boolean DEFAULT_MIUI_BOTTOM_LOAD_DEX = true;
    static final boolean DEFAULT_MIUI_BOTTOM_PHONE_WINDOW = true;
    static final int DEFAULT_MIUI_BOTTOM_CUSTOM_COLOR = 0xFF006A4E;

    static final String[][] ACTIONS = {
            {"none", "无"},
            {"copy", "复制"},
            {"copyall", "复制"},
            {"cut", "剪切"},
            {"cutall", "剪切"},
            {"paste", "粘贴"},
            {"selectbefore", "选前"},
            {"selectafter", "选后"},
            {"selectall", "全选"},
            {"parastart", "段前"},
            {"paraend", "段后"},
            {"clipboard", "剪贴板"},
            {"commonphrase", "快捷发送"},
            {"imepicker", "输入法"},
            {"emojipanel", "表情"},
            {"symbolpanel", "符号"},
                {"numberpanel", "数字"},
            {"modulesettings", "模块设置"}
    };

            static final String[][] HAPTIC_MODES = {
                {"0", "不接管"},
                {"1", "系统预设"},
                {"2", "简单自定义"}
            };

            static final String[][] HAPTIC_SYSTEM_STYLES = {
                {"0", "Virtual Key"},
                {"1", "Virtual Key Release"},
                {"2", "Keyboard Tap"},
                {"3", "Keyboard Press"},
                {"4", "Keyboard Release"},
                {"5", "Long Press"},
                {"6", "Context Click"},
                {"7", "Confirm"},
                {"8", "Reject"},
                {"9", "Clock Tick"},
                {"10", "Gesture Start"},
                {"11", "Gesture End"},
                {"12", "Gesture Threshold Activate"},
                {"13", "Gesture Threshold Deactivate"},
                {"14", "Drag Start"},
                {"15", "Text Handle Move"},
                {"16", "Segment Tick"},
                {"17", "Segment Frequent Tick"},
                {"18", "Toggle On"},
                {"19", "Toggle Off"}
            };

    static final String[][] DEFAULT_KEYS = {
            {"S2_key_q", "Q"},
            {"S2_key_w", "W"},
            {"S2_key_e", "E"},
            {"S2_key_r", "R"},
            {"S2_key_t", "T"},
            {"S2_key_y", "Y"},
            {"S2_key_u", "U"},
            {"S2_key_i", "I"},
            {"S2_key_o", "O"},
            {"S2_key_p", "P"},
            {"S2_key_a", "A"},
            {"S2_key_s", "S"},
            {"S2_key_d", "D"},
            {"S2_key_f", "F"},
            {"S2_key_g", "G"},
            {"S2_key_h", "H"},
            {"S2_key_j", "J"},
            {"S2_key_k", "K"},
            {"S2_key_l", "L"},
            {"S2_key_z", "Z"},
            {"S2_key_x", "X"},
            {"S2_key_c", "C"},
            {"S2_key_v", "V"},
            {"S2_key_b", "B"},
            {"S2_key_n", "N"},
            {"S2_key_m", "M"},
            {"S1_key_1", "1"},
            {"S1_key_2", "ABC"},
            {"S1_key_3", "DEF"},
            {"S1_key_4", "GHI"},
            {"S1_key_5", "JKL"},
            {"S1_key_6", "MNO"},
            {"S1_key_7", "PQRS"},
            {"S1_key_8", "TUV"},
            {"S1_key_9", "WXYZ"},
            {"S4_key_1", "1"},
            {"S4_key_2", "2"},
            {"S4_key_3", "3"},
            {"S4_key_4", "4"},
            {"S4_key_5", "5"},
            {"S4_key_6", "6"},
            {"S4_key_7", "7"},
            {"S4_key_8", "8"},
            {"S4_key_9", "9"},
            {"S4_key_0", "0"},
            {"S7_key_1", "一"},
            {"S7_key_2", "丨"},
            {"S7_key_3", "丿"},
            {"S7_key_4", "丶"},
            {"S7_key_5", "乛"},
            {"S7_key_star", "*"},
            {"S7_key_symbol", "@#"},
            {"S7_key_comma", "，"},
            {"S7_key_abc", "ABC"}
    };

    static final String KEY_QWERTY_UP_SYMBOL_PREFIX = "qwerty_up_symbol_";
    static final String[][] DEFAULT_QWERTY_UP_SYMBOLS = {
            {"S2_key_q", "1"},
            {"S2_key_w", "2"},
            {"S2_key_e", "3"},
            {"S2_key_r", "4"},
            {"S2_key_t", "5"},
            {"S2_key_y", "6"},
            {"S2_key_u", "7"},
            {"S2_key_i", "8"},
            {"S2_key_o", "9"},
            {"S2_key_p", "0"},
            {"S2_key_a", "@"},
            {"S2_key_s", "#"},
            {"S2_key_d", "￥"},
            {"S2_key_f", "&"},
            {"S2_key_g", "*"},
            {"S2_key_h", "-"},
            {"S2_key_j", "+"},
            {"S2_key_k", "("},
            {"S2_key_l", ")"},
            {"S2_key_z", "?"},
            {"S2_key_x", "!"},
            {"S2_key_c", "、"},
            {"S2_key_v", "；"},
            {"S2_key_b", ":"},
            {"S2_key_n", "\""},
            {"S2_key_m", "'"}
    };

    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put("S2_key_c", "copyall");
        DEFAULTS.put("S2_key_x", "cutall");
        DEFAULTS.put("S2_key_v", "paste");
        DEFAULTS.put("S1_key_4", "copyall");
        DEFAULTS.put("S1_key_5", "cutall");
        DEFAULTS.put("S1_key_6", "paste");
    }

    private static XSharedPreferences xPrefs;
    private static volatile SharedPreferences hookPrefs;
    private static volatile Context hookContext;
    private static long lastReloadMs;
    private static long lastSeenVersion = Long.MIN_VALUE;
    private static long lastVersionCheckMs;

    private ActionConfig() {
    }

    static String getActionForHook(String keyId) {
        if (keyId == null || !isSupportedActionKey(keyId)) {
            return "none";
        }
        ensureXPrefs();
        String value = null;
        if (xPrefs != null) {
            long now = System.currentTimeMillis();
            if (now - lastReloadMs > 2000L) {
                xPrefs.reload();
                lastReloadMs = now;
            }
            value = xPrefs.getString(keyId, null);
        }
        SharedPreferences direct = hookPrefs;
        if (value == null && direct != null) {
            value = direct.getString(keyId, null);
        }
        if (value == null) {
            value = DEFAULTS.get(keyId);
        }
        if (value == null && keyId.startsWith("S7_key_")) {
            String[] aliases = strokeActionAliases(keyId);
            for (String alias : aliases) {
                String aliasValue = null;
                if (xPrefs != null) {
                    aliasValue = xPrefs.getString(alias, null);
                }
                if (aliasValue == null && direct != null) {
                    aliasValue = direct.getString(alias, null);
                }
                if (isLegacyStrokeAliasOverride(alias, aliasValue)) {
                    value = aliasValue;
                    break;
                }
            }
        }
        return normalizeAction(value == null ? "none" : value);
    }

    private static boolean isLegacyStrokeAliasOverride(String alias, String value) {
        if (alias == null || value == null) {
            return false;
        }
        String normalized = normalizeAction(value);
        return !normalized.equals(defaultAction(alias));
    }

    private static String[] strokeActionAliases(String keyId) {
        if ("S7_key_1".equals(keyId)) return new String[]{"S1_key_1", "S2_key_q"};
        if ("S7_key_2".equals(keyId)) return new String[]{"S1_key_2", "S2_key_w"};
        if ("S7_key_3".equals(keyId)) return new String[]{"S1_key_3", "S2_key_e"};
        if ("S7_key_4".equals(keyId)) return new String[]{"S1_key_4", "S2_key_a"};
        if ("S7_key_5".equals(keyId)) return new String[]{"S1_key_5", "S2_key_s"};
        if ("S7_key_star".equals(keyId)) return new String[]{"S1_key_6", "S2_key_d"};
        if ("S7_key_symbol".equals(keyId)) return new String[]{"S1_key_7", "S2_key_z", "S2_key_c"};
        if ("S7_key_comma".equals(keyId)) return new String[]{"S1_key_8", "S2_key_x"};
        if ("S7_key_abc".equals(keyId)) return new String[]{"S1_key_9", "S2_key_c", "S2_key_v"};
        return new String[0];
    }

    private static boolean isSupportedActionKey(String keyId) {
        return keyId != null && (keyId.startsWith("S1_key_")
                || keyId.startsWith("S2_key_")
                || keyId.startsWith("S4_key_")
                || keyId.startsWith("S7_key_"));
    }

    static boolean isActionKeyForHook(String keyId) {
        return isSupportedActionKey(keyId);
    }

    static boolean pollConfigVersionForHook() {
        ensureXPrefs();
        long now = System.currentTimeMillis();
        if (now - lastVersionCheckMs < 5000L) {
            return false;
        }
        lastVersionCheckMs = now;

        Long version = null;
        if (xPrefs != null) {
            try {
                xPrefs.reload();
                version = xPrefs.getLong(KEY_CONFIG_VERSION, 0L);
                lastReloadMs = now;
            } catch (Throwable ignored) {
                xPrefs = null;
            }
        }
        if (version == null) {
            SharedPreferences direct = hookPrefs;
            if (direct == null) {
                return false;
            }
            version = direct.getLong(KEY_CONFIG_VERSION, 0L);
        }
        if (lastSeenVersion == Long.MIN_VALUE) {
            lastSeenVersion = version;
            lastReloadMs = now;
            return false;
        }
        if (version != lastSeenVersion) {
            lastSeenVersion = version;
            lastReloadMs = now;
            return true;
        }
        return false;
    }

    static boolean hasModuleConfigForHook(String key) {
        ensureXPrefs();
        reloadPrefsIfNeeded();
        if (xPrefs == null) {
            return false;
        }
        try {
            return xPrefs.contains(key);
        } catch (Throwable ignored) {
            xPrefs = null;
            return false;
        }
    }

    static boolean getModuleBooleanForHook(String key, boolean defaultValue) {
        ensureXPrefs();
        reloadPrefsIfNeeded();
        if (xPrefs == null) {
            return defaultValue;
        }
        try {
            return xPrefs.getBoolean(key, defaultValue);
        } catch (Throwable ignored) {
            xPrefs = null;
            return defaultValue;
        }
    }

    static int getModuleIntForHook(String key, int defaultValue) {
        ensureXPrefs();
        reloadPrefsIfNeeded();
        if (xPrefs == null) {
            return defaultValue;
        }
        try {
            return xPrefs.getInt(key, defaultValue);
        } catch (Throwable ignored) {
            xPrefs = null;
            return defaultValue;
        }
    }

    static long getModuleLongForHook(String key, long defaultValue) {
        ensureXPrefs();
        reloadPrefsIfNeeded();
        if (xPrefs == null) {
            return defaultValue;
        }
        try {
            return xPrefs.getLong(key, defaultValue);
        } catch (Throwable ignored) {
            xPrefs = null;
            return defaultValue;
        }
    }

    static String getModuleStringForHook(String key, String defaultValue) {
        ensureXPrefs();
        reloadPrefsIfNeeded();
        if (xPrefs == null) {
            return defaultValue;
        }
        try {
            return xPrefs.getString(key, defaultValue);
        } catch (Throwable ignored) {
            xPrefs = null;
            return defaultValue;
        }
    }

    static boolean hasDirectHookConfig(String key) {
        SharedPreferences direct = hookPrefs;
        return direct != null && direct.contains(key);
    }

    static boolean getDirectBooleanForHook(String key, boolean defaultValue) {
        SharedPreferences direct = hookPrefs;
        return direct == null ? defaultValue : direct.getBoolean(key, defaultValue);
    }

    static int getDirectIntForHook(String key, int defaultValue) {
        SharedPreferences direct = hookPrefs;
        return direct == null ? defaultValue : direct.getInt(key, defaultValue);
    }

    static long getDirectLongForHook(String key, long defaultValue) {
        SharedPreferences direct = hookPrefs;
        return direct == null ? defaultValue : direct.getLong(key, defaultValue);
    }

    static String getDirectStringForHook(String key, String defaultValue) {
        SharedPreferences direct = hookPrefs;
        return direct == null ? defaultValue : direct.getString(key, defaultValue);
    }

    static boolean getBooleanForHook(String key, boolean defaultValue) {
        if (hasModuleConfigForHook(key)) {
            return getModuleBooleanForHook(key, defaultValue);
        }
        if (hasDirectHookConfig(key)) {
            return getDirectBooleanForHook(key, defaultValue);
        }
        return defaultValue;
    }

    static int getIntForHook(String key, int defaultValue) {
        if (hasModuleConfigForHook(key)) {
            int value = getModuleIntForHook(key, defaultValue);
            return resolveDefaultIntForHook(key, value, defaultValue);
        }
        if (hasDirectHookConfig(key)) {
            int value = getDirectIntForHook(key, defaultValue);
            return resolveDefaultIntForHook(key, value, defaultValue);
        }
        return dynamicIntDefaultForHook(key, defaultValue);
    }

    static long getLongForHook(String key, long defaultValue) {
        if (hasModuleConfigForHook(key)) {
            return getModuleLongForHook(key, defaultValue);
        }
        if (hasDirectHookConfig(key)) {
            return getDirectLongForHook(key, defaultValue);
        }
        return defaultValue;
    }

    private static int resolveDefaultIntForHook(String key, int value, int staticDefault) {
        if (!isStaticDefaultInt(key, value, staticDefault)) {
            return value;
        }
        return dynamicIntDefaultForHook(key, staticDefault);
    }

    private static boolean isStaticDefaultInt(String key, int value, int staticDefault) {
        if (value == staticDefault) {
            return true;
        }
        if (KEY_UI_BRAND_COLOR.equals(key) || KEY_UI_LOGO_COLOR.equals(key)) {
            return value == 0x9F3D85FE || value == 0xFF23C891 || value == 0xFF006A4E;
        }
        if (KEY_UI_CANDIDATE_COLOR_LIGHT.equals(key)) {
            return value == 0xFF000000 || value == 0xE6000000;
        }
        if (KEY_UI_CANDIDATE_COLOR_DARK.equals(key)) {
            return value == 0xFFFFFFFF || value == 0xE6FFFFFF;
        }
        if (KEY_UI_LIGHT_BG_COLOR.equals(key) || KEY_UI_LIGHT_BG_COLOR_2.equals(key) || KEY_UI_LIGHT_BG_COLOR_3.equals(key)) {
            return value == 0xFFD4D4D4 || value == 0xDDD4D4D4 || value == 0xBDD4D4D4
                    || value == 0xFFDFDFE0 || value == 0xFFDEDFE3;
        }
        if (KEY_UI_DARK_BG_COLOR.equals(key) || KEY_UI_DARK_BG_COLOR_2.equals(key) || KEY_UI_DARK_BG_COLOR_3.equals(key)) {
            return value == 0xFF000000 || value == 0x80000000 || value == 0x40000000
                    || value == 0xFF2E2C28 || value == 0xFF1F1F1F;
        }
        if (KEY_UI_LIGHT_BG_ALPHA.equals(key)) {
            return value == 94 || value == 221 || value == 255;
        }
        if (KEY_UI_DARK_BG_ALPHA.equals(key)) {
            return value == 94 || value == 128 || value == 255;
        }
        if (KEY_UI_LIGHT_KEY_COLOR.equals(key) || KEY_UI_LIGHT_FUNCTION_KEY_COLOR.equals(key)) {
            return value == 0xCDFFFFFF || value == 0xABFFFFFF || value == 0xFFFDFCFC || value == 0xFFFCFCFE;
        }
        if (KEY_UI_DARK_KEY_COLOR.equals(key) || KEY_UI_DARK_FUNCTION_KEY_COLOR.equals(key)) {
            return value == 0xCD474747 || value == 0x2BEDEDED || value == 0xFF434343 || value == 0xFF707070;
        }
        if (KEY_UI_LIGHT_SEND_KEY_COLOR.equals(key) || KEY_UI_DARK_SEND_KEY_COLOR.equals(key)) {
            return value == 0xCD23C891 || value == 0xFF23C891 || value == 0xFF00878D || value == 0xFF07C160;
        }
        if (KEY_UI_KEY_BG_ALPHA.equals(key)) {
            return value == 205 || value == 255;
        }
        if (KEY_UI_CANDIDATE_BG_ALPHA.equals(key)
                || KEY_UI_CANDIDATE_BG_ALPHA_LIGHT.equals(key)
                || KEY_UI_CANDIDATE_BG_ALPHA_DARK.equals(key)) {
            return value == 150 || value == 255;
        }
        if (KEY_UI_CANDIDATE_BG_COLOR_LIGHT.equals(key)) {
            return value == 0x00FFFFFF || value == 0xFFDEDFE3 || value == 0xFFD4D4D4;
        }
        if (KEY_UI_CANDIDATE_BG_COLOR_DARK.equals(key)) {
            return value == 0x00FFFFFF || value == 0xFF1F1F1F || value == 0xFF000000;
        }
        return false;
    }

    private static int dynamicIntDefaultForHook(String key, int fallback) {
        if (KEY_UI_BRAND_COLOR.equals(key) || KEY_UI_LOGO_COLOR.equals(key)) {
            return fallback;
        }
        if (KEY_UI_CANDIDATE_COLOR_LIGHT.equals(key)) {
            return fallback;
        }
        if (KEY_UI_CANDIDATE_COLOR_DARK.equals(key)) {
            return fallback;
        }
        if (KEY_UI_LIGHT_BG_COLOR.equals(key)) {
            return resolveHostColorForMode(fallback, false, "ime_color_15_light");
        }
        if (KEY_UI_DARK_BG_COLOR.equals(key)) {
            return resolveHostColorForMode(fallback, true, "ime_color_15_dark");
        }
        if (KEY_UI_LIGHT_BG_ALPHA.equals(key)) {
            return fallback;
        }
        if (KEY_UI_DARK_BG_ALPHA.equals(key)) {
            return fallback;
        }
        if (KEY_UI_LIGHT_BG_COLOR_2.equals(key) || KEY_UI_LIGHT_BG_COLOR_3.equals(key)) {
            return resolveHostColorForMode(fallback, false, "ime_color_15_light");
        }
        if (KEY_UI_DARK_BG_COLOR_2.equals(key) || KEY_UI_DARK_BG_COLOR_3.equals(key)) {
            return resolveHostColorForMode(fallback, true, "ime_color_15_dark");
        }
        if (KEY_UI_LIGHT_KEY_COLOR.equals(key)) {
            return resolveHostColorForMode(fallback, false, "ime_color_12_light");
        }
        if (KEY_UI_DARK_KEY_COLOR.equals(key)) {
            return resolveHostColorForMode(fallback, true, "ime_color_12_dark");
        }
        if (KEY_UI_LIGHT_FUNCTION_KEY_COLOR.equals(key)) {
            return resolveHostColorForMode(fallback, false, "ime_color_13_light");
        }
        if (KEY_UI_DARK_FUNCTION_KEY_COLOR.equals(key)) {
            return resolveHostColorForMode(fallback, true, "ime_color_13_dark");
        }
        if (KEY_UI_LIGHT_SEND_KEY_COLOR.equals(key)) {
            return fallback;
        }
        if (KEY_UI_DARK_SEND_KEY_COLOR.equals(key)) {
            return fallback;
        }
        if (KEY_UI_KEY_BG_ALPHA.equals(key)) {
            return Math.max(
                    resolveHostColorAlpha(fallback, "ime_color_12_light"),
                    resolveHostColorAlpha(fallback, "ime_color_12_dark"));
        }
        if (KEY_UI_CANDIDATE_BG_COLOR_LIGHT.equals(key)) {
            return resolveHostColorForMode(fallback, false, "ime_color_15_light");
        }
        if (KEY_UI_CANDIDATE_BG_COLOR_DARK.equals(key)) {
            return resolveHostColorForMode(fallback, true, "ime_color_15_dark");
        }
        if (KEY_UI_CANDIDATE_BG_ALPHA_LIGHT.equals(key)) {
            return resolveHostColorAlpha(fallback, "ime_color_15_light");
        }
        if (KEY_UI_CANDIDATE_BG_ALPHA_DARK.equals(key)) {
            return resolveHostColorAlpha(fallback, "ime_color_15_dark");
        }
        if (KEY_UI_CANDIDATE_BG_ALPHA.equals(key)) {
            return Math.max(
                    resolveHostColorAlpha(fallback, "ime_color_15_light"),
                    resolveHostColorAlpha(fallback, "ime_color_15_dark"));
        }
        return fallback;
    }

    private static int resolveHostColorAlpha(int fallback, String... colorNames) {
        int marker = 0x01020304;
        int color = resolveHostColor(marker, colorNames);
        return color == marker ? fallback : Color.alpha(color);
    }

    private static int resolveHostColorForMode(int fallback, boolean darkMode, String... colorNames) {
        Context context = hookContext;
        if (context == null) {
            return fallback;
        }
        try {
            Configuration configuration = new Configuration(context.getResources().getConfiguration());
            configuration.uiMode = (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                    | (darkMode ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
            Context modeContext = context.createConfigurationContext(configuration);
            return resolveHostColorFromContext(modeContext, fallback, colorNames);
        } catch (Throwable ignored) {
            return resolveHostColor(fallback, colorNames);
        }
    }

    private static int resolveHostColor(int fallback, String... colorNames) {
        return resolveHostColorFromContext(hookContext, fallback, colorNames);
    }

    @SuppressWarnings("deprecation")
    private static int resolveHostColorFromContext(Context context, int fallback, String... colorNames) {
        if (context == null || colorNames == null || colorNames.length == 0) {
            return fallback;
        }
        try {
            Resources resources = context.getResources();
            String packageName = context.getPackageName();
            for (String colorName : colorNames) {
                if (colorName == null || colorName.length() == 0) {
                    continue;
                }
                int colorId = resources.getIdentifier(colorName, "color", packageName);
                if (colorId != 0) {
                    return resources.getColor(colorId);
                }
            }
            return fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    static String getStringForHook(String key, String defaultValue) {
        if (hasModuleConfigForHook(key)) {
            return getModuleStringForHook(key, defaultValue);
        }
        if (hasDirectHookConfig(key)) {
            return getDirectStringForHook(key, defaultValue);
        }
        return defaultValue;
    }

    static String defaultAction(String keyId) {
        String action = DEFAULTS.get(keyId);
        return normalizeAction(action == null ? "none" : action);
    }

    static String labelForAction(String action) {
        action = normalizeAction(action);
        for (String[] item : ACTIONS) {
            if (item[0].equals(action)) {
                return item[1];
            }
        }
        return action;
    }

    static int actionIndex(String action) {
        action = normalizeAction(action);
        for (int i = 0; i < ACTIONS.length; i++) {
            if (ACTIONS[i][0].equals(action)) {
                return i;
            }
        }
        return 0;
    }

    static String hapticModeLabel(int mode) {
        String key = String.valueOf(mode);
        for (String[] item : HAPTIC_MODES) {
            if (item[0].equals(key)) {
                return item[1];
            }
        }
        return HAPTIC_MODES[0][1];
    }

    static String hapticSystemStyleLabel(int index) {
        String key = String.valueOf(index);
        for (String[] item : HAPTIC_SYSTEM_STYLES) {
            if (item[0].equals(key)) {
                return item[1];
            }
        }
        return HAPTIC_SYSTEM_STYLES[0][1];
    }

    static int hapticConstantForIndex(int index) {
        switch (index) {
            case 1:
                return HapticFeedbackConstants.VIRTUAL_KEY_RELEASE;
            case 2:
                return HapticFeedbackConstants.KEYBOARD_TAP;
            case 3:
                return android.os.Build.VERSION.SDK_INT >= 27
                        ? HapticFeedbackConstants.KEYBOARD_PRESS
                        : HapticFeedbackConstants.KEYBOARD_TAP;
            case 4:
                return android.os.Build.VERSION.SDK_INT >= 27
                        ? HapticFeedbackConstants.KEYBOARD_RELEASE
                        : HapticFeedbackConstants.KEYBOARD_TAP;
            case 5:
                return HapticFeedbackConstants.LONG_PRESS;
            case 6:
                return android.os.Build.VERSION.SDK_INT >= 23
                        ? HapticFeedbackConstants.CONTEXT_CLICK
                        : HapticFeedbackConstants.LONG_PRESS;
            case 7:
                return android.os.Build.VERSION.SDK_INT >= 30
                        ? HapticFeedbackConstants.CONFIRM
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 8:
                return android.os.Build.VERSION.SDK_INT >= 30
                        ? HapticFeedbackConstants.REJECT
                        : HapticFeedbackConstants.LONG_PRESS;
            case 9:
                return android.os.Build.VERSION.SDK_INT >= 21
                        ? HapticFeedbackConstants.CLOCK_TICK
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 10:
                return android.os.Build.VERSION.SDK_INT >= 33
                        ? HapticFeedbackConstants.GESTURE_START
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 11:
                return android.os.Build.VERSION.SDK_INT >= 33
                        ? HapticFeedbackConstants.GESTURE_END
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 12:
                return android.os.Build.VERSION.SDK_INT >= 34
                        ? HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 13:
                return android.os.Build.VERSION.SDK_INT >= 34
                        ? HapticFeedbackConstants.GESTURE_THRESHOLD_DEACTIVATE
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 14:
                return android.os.Build.VERSION.SDK_INT >= 30
                        ? HapticFeedbackConstants.DRAG_START
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 15:
                return HapticFeedbackConstants.TEXT_HANDLE_MOVE;
            case 16:
                return android.os.Build.VERSION.SDK_INT >= 34
                        ? HapticFeedbackConstants.SEGMENT_TICK
                        : HapticFeedbackConstants.CLOCK_TICK;
            case 17:
                return android.os.Build.VERSION.SDK_INT >= 34
                        ? HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                        : HapticFeedbackConstants.CLOCK_TICK;
            case 18:
                return android.os.Build.VERSION.SDK_INT >= 34
                        ? HapticFeedbackConstants.TOGGLE_ON
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 19:
                return android.os.Build.VERSION.SDK_INT >= 34
                        ? HapticFeedbackConstants.TOGGLE_OFF
                        : HapticFeedbackConstants.VIRTUAL_KEY;
            case 0:
            default:
                return HapticFeedbackConstants.VIRTUAL_KEY;
        }
    }

    static String qwertyUpSymbolKey(String keyId) {
        return KEY_QWERTY_UP_SYMBOL_PREFIX + keyId;
    }

    static String defaultQwertyUpSymbol(String keyId) {
        if (keyId == null) {
            return "";
        }
        for (String[] item : DEFAULT_QWERTY_UP_SYMBOLS) {
            if (item[0].equals(keyId)) {
                return item[1];
            }
        }
        return "";
    }

    static String getQwertyUpSymbolForHook(String keyId) {
        keyId = normalizeKeyIdForSymbol(keyId);
        if (!isQwertyLetterKeyIdForHook(keyId)) {
            return null;
        }
        String prefKey = qwertyUpSymbolKey(keyId);
        ensureXPrefs();
        String value = null;
        if (xPrefs != null) {
            long now = System.currentTimeMillis();
            if (now - lastReloadMs > 2000L) {
                xPrefs.reload();
                lastReloadMs = now;
            }
            value = xPrefs.getString(prefKey, null);
        }
        SharedPreferences direct = hookPrefs;
        if (value == null && direct != null) {
            value = direct.getString(prefKey, null);
        }
        if (value == null) {
            value = defaultQwertyUpSymbol(keyId);
        }
        return sanitizeQwertyUpSymbol(value);
    }


    static boolean isQwertyLetterKeyIdForHook(String keyId) {
        keyId = normalizeKeyIdForSymbol(keyId);
        if (keyId == null || !keyId.startsWith("S2_key_")) {
            return false;
        }
        String letter = keyId.substring("S2_key_".length());
        return letter.length() == 1 && letter.charAt(0) >= 'a' && letter.charAt(0) <= 'z';
    }

    static String sanitizeQwertyUpSymbol(String value) {
        if (value == null) {
            return "";
        }
        value = value.trim();
        if (value.length() > 4) {
            value = value.substring(0, 4);
        }
        return value;
    }

    private static String normalizeKeyIdForSymbol(String keyId) {
        if (keyId != null && keyId.startsWith("S3_")) {
            return keyId.replace("S3_", "S2_");
        }
        return keyId;
    }

    static String normalizeAction(String action) {
        if (action == null) {
            return "none";
        }
        if ("clipboard_panel".equals(action)) {
            return "clipboard";
        }
        if ("quickphrase".equals(action) || "common_phrase".equals(action)) {
            return "commonphrase";
        }
        if ("settings".equals(action)) {
            return "modulesettings";
        }
        if ("number".equals(action) || "number_panel".equals(action) || "numpanel".equals(action)
                || "digitpanel".equals(action)) {
            return "numberpanel";
        }
        for (String[] item : ACTIONS) {
            if (item[0].equals(action)) {
                return action;
            }
        }
        return "none";
    }

    static SharedPreferences prefs(Context context) {
        try {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_WORLD_READABLE);
        } catch (Throwable ignored) {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    static SharedPreferences personalizationPrefs(Context context) {
        try {
            return context.getSharedPreferences(PERSONALIZATION_PREFS_NAME, Context.MODE_WORLD_READABLE);
        } catch (Throwable ignored) {
            return context.getSharedPreferences(PERSONALIZATION_PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    static SharedPreferences statusPrefs(Context context) {
        try {
            return context.getSharedPreferences(STATUS_PREFS_NAME, Context.MODE_WORLD_READABLE);
        } catch (Throwable ignored) {
            return context.getSharedPreferences(STATUS_PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    static void bindHookContext(Context context) {
        if (context == null || !TARGET_PACKAGE.equals(context.getPackageName())) {
            return;
        }
        Context appContext = context.getApplicationContext() == null ? context : context.getApplicationContext();
        hookContext = appContext;
        hookPrefs = prefs(appContext);
    }

    static boolean hasDirectHookConfig() {
        return hookPrefs != null;
    }
    
    /**
     * 获取当前 hook 上下文
     * @return 上下文对象，如果未绑定则返回 null
     */
    static Context getHookContext() {
        if (hookPrefs == null) {
            return null;
        }
        // 通过反射获取 SharedPreferences 的 Context
        try {
            java.lang.reflect.Field mContextField = hookPrefs.getClass().getDeclaredField("mContext");
            mContextField.setAccessible(true);
            return (Context) mContextField.get(hookPrefs);
        } catch (Throwable e) {
            return null;
        }
    }

    static void putConfigExtras(Intent intent, SharedPreferences prefs) {
        putPrefsBundle(intent, prefs, EXTRA_CONFIG_BUNDLE);
    }

    static void putPersonalizationExtras(Intent intent, SharedPreferences prefs) {
        putPrefsBundle(intent, prefs, EXTRA_PERSONALIZATION_BUNDLE);
    }

    private static void putPrefsBundle(Intent intent, SharedPreferences prefs, String extraName) {
        if (intent == null || prefs == null) {
            return;
        }
        Bundle bundle = new Bundle();
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (key == null || value == null) {
                continue;
            }
            if (value instanceof String) {
                bundle.putString(key, (String) value);
            } else if (value instanceof Integer) {
                bundle.putInt(key, (Integer) value);
            } else if (value instanceof Long) {
                bundle.putLong(key, (Long) value);
            } else if (value instanceof Boolean) {
                bundle.putBoolean(key, (Boolean) value);
            } else if (value instanceof Float) {
                bundle.putFloat(key, (Float) value);
            }
        }
        intent.putExtra(extraName, bundle);
    }

    static boolean applyConfigExtras(Context context, Intent intent) {
        return applyPrefsBundle(context, intent, EXTRA_CONFIG_BUNDLE, prefs(context));
    }

    static boolean applyPersonalizationExtras(Context context, Intent intent) {
        return applyPrefsBundle(context, intent, EXTRA_PERSONALIZATION_BUNDLE, personalizationPrefs(context));
    }

    private static boolean applyPrefsBundle(Context context, Intent intent, String extraName, SharedPreferences targetPrefs) {
        if (context == null || intent == null) {
            return false;
        }
        Bundle bundle = intent.getBundleExtra(extraName);
        if (bundle == null || bundle.isEmpty()) {
            return false;
        }
        SharedPreferences.Editor editor = targetPrefs.edit();
        for (String key : bundle.keySet()) {
            Object value = bundle.get(key);
            if (value instanceof String) {
                editor.putString(key, (String) value);
            } else if (value instanceof Integer) {
                editor.putInt(key, (Integer) value);
            } else if (value instanceof Long) {
                editor.putLong(key, (Long) value);
            } else if (value instanceof Boolean) {
                editor.putBoolean(key, (Boolean) value);
            } else if (value instanceof Float) {
                editor.putFloat(key, (Float) value);
            }
        }
        boolean saved = editor.commit();
        if (EXTRA_CONFIG_BUNDLE.equals(extraName)) {
            bindHookContext(context);
        }
        return saved;
    }

    static void makePrefsReadable(Context context) {
        try {
            File dataDir = new File(context.getApplicationInfo().dataDir);
            if (dataDir.exists()) {
                dataDir.setExecutable(true, false);
                dataDir.setReadable(true, false);
            }
            makePrefFileReadable(context, PREFS_NAME);
            makePrefFileReadable(context, PERSONALIZATION_PREFS_NAME);
            makePrefFileReadable(context, STATUS_PREFS_NAME);
        } catch (Throwable ignored) {
        }
    }

    private static void makePrefFileReadable(Context context, String prefsName) {
        try {
            File prefsFile = new File(context.getApplicationInfo().dataDir
                    + "/shared_prefs/" + prefsName + ".xml");
            if (!prefsFile.exists()) {
                return;
            }
            prefsFile.setReadable(true, false);
            File parent = prefsFile.getParentFile();
            if (parent != null) {
                parent.setExecutable(true, false);
                parent.setReadable(true, false);
            }
        } catch (Throwable ignored) {
        }
    }

    static void forceReloadForHook() {
        try {
            if (xPrefs != null) {
                xPrefs.reload();
                lastSeenVersion = xPrefs.getLong(KEY_CONFIG_VERSION, lastSeenVersion);
            }
            lastReloadMs = 0L;
            lastVersionCheckMs = 0L;
        } catch (Throwable ignored) {
            xPrefs = null;
        }
    }

    private static void ensureXPrefs() {
        if (xPrefs == null) {
            try {
                xPrefs = new XSharedPreferences(MODULE_PACKAGE, PREFS_NAME);
                xPrefs.makeWorldReadable();
                lastReloadMs = 0L;
                lastVersionCheckMs = 0L;
            } catch (Throwable ignored) {
                xPrefs = null;
            }
        }
    }

    private static void reloadPrefsIfNeeded() {
        if (xPrefs == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastReloadMs <= 1200L) {
            return;
        }
        try {
            xPrefs.reload();
            lastReloadMs = now;
        } catch (Throwable ignored) {
            xPrefs = null;
        }
    }
}
