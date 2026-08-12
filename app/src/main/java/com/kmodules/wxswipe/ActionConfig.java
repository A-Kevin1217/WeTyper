package com.kevcore.wetyper;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

final class ActionConfig {
    static final String MODULE_PACKAGE = "com.kevcore.wetyper";
    static final String PREFS_NAME = "swipe_actions";
    static final String PERSONALIZATION_PREFS_NAME = "wetype_settings";
    static final String STATUS_PREFS_NAME = "hook_status";
    static final String ACTION_RELOAD = "com.kevcore.wetyper.action.RELOAD_CONFIG";
    static final String ACTION_RESTART_IME = "com.kevcore.wetyper.action.RESTART_IME";
    static final String ACTION_RELOAD_RESULT = "com.kevcore.wetyper.action.RELOAD_RESULT";
    static final String ACTION_HOOK_ACTIVE = "com.kevcore.wetyper.action.HOOK_ACTIVE";
    static final String ACTION_HOST_UP_SYMBOLS = "com.kevcore.wetyper.action.HOST_UP_SYMBOLS";
    static final String EXTRA_HOST_UP_SYMBOLS = "com.kevcore.wetyper.extra.HOST_UP_SYMBOLS";
    static final String HOST_SYMBOL_PREFS_NAME = "host_up_symbols";
    static final String TARGET_PACKAGE = "com.tencent.wetype";
    static final String EXTRA_CONFIG_BUNDLE = "com.kevcore.wetyper.extra.CONFIG_BUNDLE";
    static final String EXTRA_RELOAD_REQUEST_ID = "com.kevcore.wetyper.extra.RELOAD_REQUEST_ID";
    static final String EXTRA_EXTERNAL_RESTART_OWNER = "com.kevcore.wetyper.extra.EXTERNAL_RESTART_OWNER";
    static final String EXTRA_RELOAD_REQUEST_ELAPSED = "com.kevcore.wetyper.extra.RELOAD_REQUEST_ELAPSED";
    static final String EXTRA_CONFIG_REVISION = "com.kevcore.wetyper.extra.CONFIG_REVISION";
    static final String EXTRA_MODULE_PACKAGE_STAMP = "com.kevcore.wetyper.extra.MODULE_PACKAGE_STAMP";
    static final String EXTRA_RELOAD_SUCCESS = "com.kevcore.wetyper.extra.RELOAD_SUCCESS";
    static final String EXTRA_RELOAD_MESSAGE = "com.kevcore.wetyper.extra.RELOAD_MESSAGE";
    static final String EXTRA_PERSONALIZATION_BUNDLE = "com.kevcore.wetyper.extra.PERSONALIZATION_BUNDLE";
    static final String KEY_LAST_ACTIVE_TIME = "last_active_time";
    static final String KEY_LAST_ACTIVE_PACKAGE = "last_active_package";
    static final String KEY_LAST_ACTIVE_STAGE = "last_active_stage";
    static final String KEY_CONFIG_VERSION = "config_version";
    static final String KEY_MODULE_ACTIVATED = "module_activated";
    static final String KEY_MODULE_USER_ENABLED = "module_user_enabled";
    static final String KEY_DEBUG_LOG_ENABLED = "debug_log_enabled";
    static final String KEY_DEBUG_LOG_MAX_MB = "debug_log_max_mb";
    static final int DEFAULT_DEBUG_LOG_MAX_MB = 64;
    static final String KEY_UI_APPEARANCE_ENABLED = "ui_appearance_enabled";
    static final String KEY_UI_APPEARANCE_WINDOW_ENABLED = "ui_appearance_window_enabled";
    static final String KEY_UI_APPEARANCE_BACKGROUND_ENABLED = "ui_appearance_background_enabled";
    static final String KEY_UI_APPEARANCE_CANDIDATE_ENABLED = "ui_appearance_candidate_enabled";
    static final String KEY_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED = "ui_appearance_expanded_candidate_enabled";
    static final String KEY_UI_APPEARANCE_POPUP_ENABLED = "ui_appearance_popup_enabled";
    static final String KEY_UI_APPEARANCE_TOOLBAR_ICON_ENABLED = "ui_appearance_toolbar_icon_enabled";
    static final String KEY_UI_APPEARANCE_BOTTOM_BAR_ENABLED = "ui_appearance_bottom_bar_enabled";
    static final String KEY_UI_APPEARANCE_KEY_TOOLBAR_ENABLED = "ui_appearance_key_toolbar_enabled";
    static final String KEY_UI_APPEARANCE_COLOR_BORDER_ENABLED = "ui_appearance_color_border_enabled";
    static final String KEY_UI_APPEARANCE_LOGO_FONT_ENABLED = "ui_appearance_logo_font_enabled";
    static final String KEY_UI_BRAND_COLOR = "ui_brand_color";
    static final String KEY_UI_BRAND_COLOR_DIRECT = "ui_brand_color_direct";
    static final String KEY_UI_CANDIDATE_COLOR_LIGHT = "ui_candidate_color_light";
    static final String KEY_UI_CANDIDATE_COLOR_DARK = "ui_candidate_color_dark";
    static final String KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT = "ui_normal_candidate_color_light";
    static final String KEY_UI_NORMAL_CANDIDATE_COLOR_DARK = "ui_normal_candidate_color_dark";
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
    static final String KEY_UI_POPUP_BG_COLOR_LIGHT = "ui_popup_bg_color_light";
    static final String KEY_UI_POPUP_BG_COLOR_DARK = "ui_popup_bg_color_dark";
    static final String KEY_UI_POPUP_BG_ALPHA_LIGHT = "ui_popup_bg_alpha_light";
    static final String KEY_UI_POPUP_BG_ALPHA_DARK = "ui_popup_bg_alpha_dark";
    static final String KEY_UI_POPUP_TEXT_NORMAL_LIGHT = "ui_popup_text_normal_light";
    static final String KEY_UI_POPUP_TEXT_NORMAL_DARK = "ui_popup_text_normal_dark";
    static final String KEY_UI_POPUP_TEXT_FUNCTION_LIGHT = "ui_popup_text_function_light";
    static final String KEY_UI_POPUP_TEXT_FUNCTION_DARK = "ui_popup_text_function_dark";
    static final String KEY_UI_POPUP_TEXT_SEND_LIGHT = "ui_popup_text_send_light";
    static final String KEY_UI_POPUP_TEXT_SEND_DARK = "ui_popup_text_send_dark";
    static final String KEY_UI_POPUP_TEXT_NORMAL_ALPHA_LIGHT = "ui_popup_text_normal_alpha_light";
    static final String KEY_UI_POPUP_TEXT_NORMAL_ALPHA_DARK = "ui_popup_text_normal_alpha_dark";
    static final String KEY_UI_POPUP_TEXT_FUNCTION_ALPHA_LIGHT = "ui_popup_text_function_alpha_light";
    static final String KEY_UI_POPUP_TEXT_FUNCTION_ALPHA_DARK = "ui_popup_text_function_alpha_dark";
    static final String KEY_UI_POPUP_TEXT_SEND_ALPHA_LIGHT = "ui_popup_text_send_alpha_light";
    static final String KEY_UI_POPUP_TEXT_SEND_ALPHA_DARK = "ui_popup_text_send_alpha_dark";
    static final String KEY_UI_TOOLBAR_ICON_BG_COLOR_LIGHT = "ui_toolbar_icon_bg_color_light";
    static final String KEY_UI_TOOLBAR_ICON_BG_COLOR_DARK = "ui_toolbar_icon_bg_color_dark";
    static final String KEY_UI_TOOLBAR_ICON_BG_ALPHA_LIGHT = "ui_toolbar_icon_bg_alpha_light";
    static final String KEY_UI_TOOLBAR_ICON_BG_ALPHA_DARK = "ui_toolbar_icon_bg_alpha_dark";
    static final String KEY_UI_LIGHT_KEY_PRESSED_COLOR = "ui_light_key_pressed_color";
    static final String KEY_UI_DARK_KEY_PRESSED_COLOR = "ui_dark_key_pressed_color";
    static final String KEY_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR = "ui_light_function_key_pressed_color";
    static final String KEY_UI_DARK_FUNCTION_KEY_PRESSED_COLOR = "ui_dark_function_key_pressed_color";
    static final String KEY_UI_LIGHT_SEND_KEY_PRESSED_COLOR = "ui_light_send_key_pressed_color";
    static final String KEY_UI_DARK_SEND_KEY_PRESSED_COLOR = "ui_dark_send_key_pressed_color";
    static final String KEY_UI_LIGHT_KEY_BORDER_COLOR = "ui_light_key_border_color";
    static final String KEY_UI_DARK_KEY_BORDER_COLOR = "ui_dark_key_border_color";
    static final String KEY_UI_LIGHT_KEY_SHADOW_COLOR = "ui_light_key_shadow_color";
    static final String KEY_UI_DARK_KEY_SHADOW_COLOR = "ui_dark_key_shadow_color";
    static final String KEY_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR = "ui_light_function_key_shadow_color";
    static final String KEY_UI_DARK_FUNCTION_KEY_SHADOW_COLOR = "ui_dark_function_key_shadow_color";
    static final String KEY_UI_LIGHT_SEND_KEY_SHADOW_COLOR = "ui_light_send_key_shadow_color";
    static final String KEY_UI_DARK_SEND_KEY_SHADOW_COLOR = "ui_dark_send_key_shadow_color";
    static final String KEY_UI_KEY_BG_ALPHA = "ui_key_bg_alpha";
    static final String KEY_UI_KEY_CORNER_RADIUS = "ui_key_corner_radius";
    static final String KEY_UI_CANDIDATE_BG_ALPHA = "ui_candidate_bg_alpha";
    static final String KEY_UI_CANDIDATE_BG_ALPHA_LIGHT = "ui_candidate_bg_alpha_light";
    static final String KEY_UI_CANDIDATE_BG_ALPHA_DARK = "ui_candidate_bg_alpha_dark";
    static final String KEY_UI_CANDIDATE_BG_COLOR_LIGHT = "ui_candidate_bg_color_light";
    static final String KEY_UI_CANDIDATE_BG_COLOR_DARK = "ui_candidate_bg_color_dark";
    static final String KEY_UI_CANDIDATE_BG_CORNER = "ui_candidate_bg_corner";
    static final String KEY_UI_CANDIDATE_BG_LEFT_MARGIN = "ui_candidate_bg_left_margin";
    static final String KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT = "ui_normal_candidate_bg_alpha_light";
    static final String KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK = "ui_normal_candidate_bg_alpha_dark";
    static final String KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT = "ui_normal_candidate_bg_color_light";
    static final String KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK = "ui_normal_candidate_bg_color_dark";
    static final String KEY_UI_NORMAL_CANDIDATE_BG_CORNER = "ui_normal_candidate_bg_corner";
    static final String KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN = "ui_normal_candidate_bg_left_margin";
    static final String KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN = "ui_candidate_pinyin_left_margin";
    static final String KEY_UI_CANDIDATE_PINYIN_TOP_PADDING = "ui_candidate_pinyin_top_padding";
    static final String KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING = "ui_candidate_pinyin_bottom_padding";
    static final String KEY_UI_EXPANDED_ROOT_BG_COLOR_LIGHT = "ui_expanded_root_bg_color_light";
    static final String KEY_UI_EXPANDED_ROOT_BG_COLOR_DARK = "ui_expanded_root_bg_color_dark";
    static final String KEY_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT = "ui_expanded_root_bg_alpha_light";
    static final String KEY_UI_EXPANDED_ROOT_BG_ALPHA_DARK = "ui_expanded_root_bg_alpha_dark";
    static final String KEY_UI_EXPANDED_ROOT_BG_CORNER = "ui_expanded_root_bg_corner";
    static final String KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT = "ui_expanded_pinyin_rail_bg_color_light";
    static final String KEY_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK = "ui_expanded_pinyin_rail_bg_color_dark";
    static final String KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT = "ui_expanded_pinyin_rail_bg_alpha_light";
    static final String KEY_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK = "ui_expanded_pinyin_rail_bg_alpha_dark";
    static final String KEY_UI_EXPANDED_PINYIN_RAIL_BG_CORNER = "ui_expanded_pinyin_rail_bg_corner";
    static final String KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT = "ui_expanded_stroke_normal_bg_color_light";
    static final String KEY_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK = "ui_expanded_stroke_normal_bg_color_dark";
    static final String KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT = "ui_expanded_stroke_normal_bg_alpha_light";
    static final String KEY_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK = "ui_expanded_stroke_normal_bg_alpha_dark";
    static final String KEY_UI_EXPANDED_STROKE_NORMAL_BG_CORNER = "ui_expanded_stroke_normal_bg_corner";
    static final String KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT = "ui_expanded_stroke_selected_bg_color_light";
    static final String KEY_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK = "ui_expanded_stroke_selected_bg_color_dark";
    static final String KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT = "ui_expanded_stroke_selected_bg_alpha_light";
    static final String KEY_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK = "ui_expanded_stroke_selected_bg_alpha_dark";
    static final String KEY_UI_EXPANDED_STROKE_SELECTED_BG_CORNER = "ui_expanded_stroke_selected_bg_corner";
    static final String KEY_UI_EXPANDED_DELETE_BG_COLOR_LIGHT = "ui_expanded_delete_bg_color_light";
    static final String KEY_UI_EXPANDED_DELETE_BG_COLOR_DARK = "ui_expanded_delete_bg_color_dark";
    static final String KEY_UI_EXPANDED_DELETE_BG_ALPHA_LIGHT = "ui_expanded_delete_bg_alpha_light";
    static final String KEY_UI_EXPANDED_DELETE_BG_ALPHA_DARK = "ui_expanded_delete_bg_alpha_dark";
    static final String KEY_UI_EXPANDED_DELETE_BG_CORNER = "ui_expanded_delete_bg_corner";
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
    static final String KEY_SWIPE_LABEL_TEXT_SIZE_STROKE = "swipe_label_text_size_stroke";
    static final String KEY_SWIPE_LABEL_OFFSET_X = "swipe_label_offset_x";
    static final String KEY_SWIPE_LABEL_OFFSET_Y = "swipe_label_offset_y";
    static final String KEY_UP_SWIPE_LABEL_OFFSET_X = "up_swipe_label_offset_x";
    static final String KEY_UP_SWIPE_LABEL_OFFSET_Y = "up_swipe_label_offset_y";
    static final String KEY_DOWN_SWIPE_LABEL_OFFSET_X = "down_swipe_label_offset_x";
    static final String KEY_DOWN_SWIPE_LABEL_OFFSET_Y = "down_swipe_label_offset_y";
    static final String LABEL_LAYOUT_QWERTY = "qwerty";
    static final String LABEL_LAYOUT_T9 = "t9";
    static final String LABEL_LAYOUT_STROKE = "stroke";
    static final String KEY_SWIPE_LABEL_COLOR_LIGHT = "swipe_label_color_light";
    static final String KEY_SWIPE_LABEL_COLOR_DARK = "swipe_label_color_dark";
    static final String KEY_UP_SWIPE_LABEL_COLOR_LIGHT = "up_swipe_label_color_light";
    static final String KEY_UP_SWIPE_LABEL_COLOR_DARK = "up_swipe_label_color_dark";
    static final String KEY_DOWN_SWIPE_LABEL_COLOR_LIGHT = "down_swipe_label_color_light";
    static final String KEY_DOWN_SWIPE_LABEL_COLOR_DARK = "down_swipe_label_color_dark";
    static final String KEY_SWIPE_IMAGE_PATH_PREFIX = "swipe_image_path_";
    static final String KEY_SWIPE_IMAGE_TYPE_PREFIX = "swipe_image_type_";
    static final String KEY_SWIPE_IMAGE_SIZE_PERCENT_PREFIX = "swipe_image_size_percent_";
    static final String KEY_SWIPE_IMAGE_OFFSET_X_PREFIX = "swipe_image_offset_x_";
    static final String KEY_SWIPE_IMAGE_OFFSET_Y_PREFIX = "swipe_image_offset_y_";
    static final int DEFAULT_SWIPE_IMAGE_SIZE_PERCENT = 72;
    static final String DEFAULT_SWIPE_IMAGE_TYPE = "auto";
    static final String KEY_SWIPE_THRESHOLD_DP = "swipe_threshold_dp";
    static final String KEY_SWIPE_THRESHOLD_DP_QWERTY = "swipe_threshold_dp_qwerty";
    static final String KEY_SWIPE_THRESHOLD_DP_T9 = "swipe_threshold_dp_t9";
    static final String KEY_SWIPE_THRESHOLD_DP_STROKE = "swipe_threshold_dp_stroke";
    static final String KEY_HAPTIC_ENABLED = "haptic_enabled";
    static final String KEY_HAPTIC_DOWN_MODE = "haptic_down_mode";
    static final String KEY_HAPTIC_UP_MODE = "haptic_up_mode";
    static final String KEY_HAPTIC_DOWN_SYSTEM_STYLE = "haptic_down_system_style";
    static final String KEY_HAPTIC_UP_SYSTEM_STYLE = "haptic_up_system_style";
    static final String KEY_HAPTIC_DOWN_DURATION_MS = "haptic_down_duration_ms";
    static final String KEY_HAPTIC_UP_DURATION_MS = "haptic_up_duration_ms";
    static final String KEY_HAPTIC_DOWN_STRENGTH = "haptic_down_strength";
    static final String KEY_HAPTIC_UP_STRENGTH = "haptic_up_strength";
    static final String KEY_SOUND_ENABLED = "sound_enabled";
    static final String KEY_SOUND_SLOT_PREFIX = "sound_slot_";
    static final String KEY_HAPTIC_SLOT_PREFIX = "haptic_slot_";
    static final String KEY_MIUI_BOTTOM_ENABLED = "miui_bottom_enabled";
    static final String KEY_MIUI_BOTTOM_INITIALIZED = "miui_bottom_initialized_v266";
    static final String KEY_MIUI_BOTTOM_UNLOCK_SUPPORT = "miui_bottom_unlock_support";
    static final String KEY_MIUI_BOTTOM_PREVENT_REMOVE = "miui_bottom_prevent_remove";
    static final String KEY_MIUI_BOTTOM_WHITELIST = "miui_bottom_whitelist";
    static final String KEY_MIUI_BOTTOM_COLOR_ENABLED = "miui_bottom_color_enabled";
    static final String KEY_MIUI_BOTTOM_AUTO_COLOR = "miui_bottom_auto_color";
    static final String KEY_MIUI_BOTTOM_DISABLE_XIAOAI = "miui_bottom_disable_xiaoai";
    static final String KEY_MIUI_BOTTOM_LOAD_DEX = "miui_bottom_load_dex";
    static final String KEY_MIUI_BOTTOM_PHONE_WINDOW = "miui_bottom_phone_window";
    static final String KEY_MIUI_BOTTOM_CUSTOM_COLOR = "miui_bottom_custom_color";
    static final String KEY_OPPO_BOTTOM_ENABLED = "oppo_bottom_enabled";
    static final String KEY_OPPO_BOTTOM_INITIALIZED = "oppo_bottom_initialized_v264";

    static final boolean DEFAULT_MODULE_USER_ENABLED = true;
    static final boolean DEFAULT_DEBUG_LOG_ENABLED = false;
    static final boolean DEFAULT_UI_APPEARANCE_ENABLED = false;
    static final boolean DEFAULT_UI_APPEARANCE_WINDOW_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_BACKGROUND_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_CANDIDATE_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_EXPANDED_CANDIDATE_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_POPUP_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_TOOLBAR_ICON_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_BOTTOM_BAR_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_KEY_TOOLBAR_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_COLOR_BORDER_ENABLED = true;
    static final boolean DEFAULT_UI_APPEARANCE_LOGO_FONT_ENABLED = true;
    static final int DEFAULT_UI_BRAND_COLOR = 0x9F3D85FE;
    static final boolean DEFAULT_UI_BRAND_COLOR_DIRECT = true;
    static final int DEFAULT_UI_CANDIDATE_COLOR_LIGHT = 0xFF000000;
    static final int DEFAULT_UI_CANDIDATE_COLOR_DARK = 0xFFFFFFFF;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_COLOR_LIGHT = DEFAULT_UI_CANDIDATE_COLOR_LIGHT;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_COLOR_DARK = DEFAULT_UI_CANDIDATE_COLOR_DARK;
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
    // Empty expressions and a negative alpha deliberately preserve the host Paint.
    static final String DEFAULT_UI_POPUP_COLOR_EXPRESSION = "";
    static final int DEFAULT_UI_POPUP_ALPHA = -1;
    static final int DEFAULT_UI_LIGHT_KEY_PRESSED_COLOR = 0xFFE5E7EB;
    static final int DEFAULT_UI_DARK_KEY_PRESSED_COLOR = 0xFF5A5A5A;
    static final int DEFAULT_UI_LIGHT_FUNCTION_KEY_PRESSED_COLOR = 0xFFD9DDE3;
    static final int DEFAULT_UI_DARK_FUNCTION_KEY_PRESSED_COLOR = 0xFF666666;
    static final int DEFAULT_UI_LIGHT_SEND_KEY_PRESSED_COLOR = 0xFF2F6FD6;
    static final int DEFAULT_UI_DARK_SEND_KEY_PRESSED_COLOR = 0xFF6F9DF1;
    static final int DEFAULT_UI_LIGHT_KEY_BORDER_COLOR = 0x00000000;
    static final int DEFAULT_UI_DARK_KEY_BORDER_COLOR = 0x00000000;
    static final int DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR = 0x00000000;
    static final int DEFAULT_UI_DARK_KEY_SHADOW_COLOR = 0x00000000;
    static final int DEFAULT_UI_LIGHT_FUNCTION_KEY_SHADOW_COLOR = DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR;
    static final int DEFAULT_UI_DARK_FUNCTION_KEY_SHADOW_COLOR = DEFAULT_UI_DARK_KEY_SHADOW_COLOR;
    static final int DEFAULT_UI_LIGHT_SEND_KEY_SHADOW_COLOR = DEFAULT_UI_LIGHT_KEY_SHADOW_COLOR;
    static final int DEFAULT_UI_DARK_SEND_KEY_SHADOW_COLOR = DEFAULT_UI_DARK_KEY_SHADOW_COLOR;
    static final int DEFAULT_UI_KEY_BG_ALPHA = 255;
    static final int DEFAULT_UI_KEY_CORNER_RADIUS = 10;
    static final int DEFAULT_UI_CANDIDATE_BG_ALPHA = 255;
    static final int DEFAULT_UI_CANDIDATE_BG_ALPHA_LIGHT = DEFAULT_UI_CANDIDATE_BG_ALPHA;
    static final int DEFAULT_UI_CANDIDATE_BG_ALPHA_DARK = DEFAULT_UI_CANDIDATE_BG_ALPHA;
    static final int DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT = 0xFFDEDFE3;
    static final int DEFAULT_UI_CANDIDATE_BG_COLOR_DARK = 0xFF1F1F1F;
    static final int DEFAULT_UI_CANDIDATE_BG_CORNER = 60;
    static final int DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN = 3;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT = DEFAULT_UI_CANDIDATE_BG_ALPHA_LIGHT;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK = DEFAULT_UI_CANDIDATE_BG_ALPHA_DARK;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT = DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_BG_COLOR_DARK = DEFAULT_UI_CANDIDATE_BG_COLOR_DARK;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_BG_CORNER = DEFAULT_UI_CANDIDATE_BG_CORNER;
    static final int DEFAULT_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN = DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN;
    static final int DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN = 9;
    static final int DEFAULT_UI_CANDIDATE_PINYIN_TOP_PADDING = 0;
    static final int DEFAULT_UI_CANDIDATE_PINYIN_BOTTOM_PADDING = 0;
    static final int DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_LIGHT = 0x00000000;
    static final int DEFAULT_UI_EXPANDED_ROOT_BG_COLOR_DARK = 0x00000000;
    static final int DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_LIGHT = 0;
    static final int DEFAULT_UI_EXPANDED_ROOT_BG_ALPHA_DARK = 0;
    static final int DEFAULT_UI_EXPANDED_ROOT_BG_CORNER = 28;
    static final int DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT = 0xFFC6C9D0;
    static final int DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK = 0xFF363636;
    static final int DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT = 255;
    static final int DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK = 255;
    static final int DEFAULT_UI_EXPANDED_PINYIN_RAIL_BG_CORNER = 27;
    static final int DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT = 0x00FFFFFF;
    static final int DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK = 0x00000000;
    static final int DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT = 0;
    static final int DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK = 0;
    static final int DEFAULT_UI_EXPANDED_STROKE_NORMAL_BG_CORNER = 12;
    static final int DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT = 0xFFFFFFFF;
    static final int DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK = 0xFF5F5F5F;
    static final int DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT = 255;
    static final int DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK = 255;
    static final int DEFAULT_UI_EXPANDED_STROKE_SELECTED_BG_CORNER = 12;
    static final int DEFAULT_UI_EXPANDED_DELETE_BG_COLOR_LIGHT = 0xFFC6C9D0;
    static final int DEFAULT_UI_EXPANDED_DELETE_BG_COLOR_DARK = 0xFF363636;
    static final int DEFAULT_UI_EXPANDED_DELETE_BG_ALPHA_LIGHT = 255;
    static final int DEFAULT_UI_EXPANDED_DELETE_BG_ALPHA_DARK = 255;
    static final int DEFAULT_UI_EXPANDED_DELETE_BG_CORNER = 18;
    static final int MAX_UI_EXPANDED_BG_CORNER = 128;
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
    static final int DEFAULT_UP_SWIPE_LABEL_OFFSET_X = 0;
    static final int DEFAULT_UP_SWIPE_LABEL_OFFSET_Y = 0;
    static final int DEFAULT_DOWN_SWIPE_LABEL_OFFSET_X = 0;
    static final int DEFAULT_DOWN_SWIPE_LABEL_OFFSET_Y = 0;
    static final String DEFAULT_QWERTY_UP_SYMBOL_COLOR_LIGHT = "#D2181C22";
    static final String DEFAULT_QWERTY_UP_SYMBOL_COLOR_DARK = "#E6FFFFFF";
    static final String DEFAULT_SWIPE_LABEL_COLOR_LIGHT = DEFAULT_QWERTY_UP_SYMBOL_COLOR_LIGHT;
    static final String DEFAULT_SWIPE_LABEL_COLOR_DARK = DEFAULT_QWERTY_UP_SYMBOL_COLOR_DARK;
    static final String DEFAULT_UP_SWIPE_LABEL_COLOR_LIGHT = DEFAULT_SWIPE_LABEL_COLOR_LIGHT;
    static final String DEFAULT_UP_SWIPE_LABEL_COLOR_DARK = DEFAULT_SWIPE_LABEL_COLOR_DARK;
    static final String DEFAULT_DOWN_SWIPE_LABEL_COLOR_LIGHT = DEFAULT_SWIPE_LABEL_COLOR_LIGHT;
    static final String DEFAULT_DOWN_SWIPE_LABEL_COLOR_DARK = DEFAULT_SWIPE_LABEL_COLOR_DARK;
    static final int DEFAULT_SWIPE_THRESHOLD_DP = 24;
    public static final int MIN_SWIPE_THRESHOLD_DP = 20;
    public static final int MAX_SWIPE_THRESHOLD_DP = 60;
    static final boolean DEFAULT_HAPTIC_ENABLED = false;
    static final int DEFAULT_HAPTIC_DOWN_MODE = 0;
    static final int DEFAULT_HAPTIC_UP_MODE = 0;
    static final int DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE = 3;
    static final int DEFAULT_HAPTIC_UP_SYSTEM_STYLE = 4;
    static final int DEFAULT_HAPTIC_DOWN_DURATION_MS = 18;
    static final int DEFAULT_HAPTIC_UP_DURATION_MS = 12;
    static final int DEFAULT_HAPTIC_DOWN_STRENGTH = 140;
    static final int DEFAULT_HAPTIC_UP_STRENGTH = 90;
    static final boolean DEFAULT_SOUND_ENABLED = true;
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
    static final boolean DEFAULT_OPPO_BOTTOM_ENABLED = false;

    static final String[][] ACTIONS = {
            {"none", "无"},
            {"copy", "复制"},
            {"copyall", "全复制"},
            {"cut", "剪切"},
            {"cutall", "全剪切"},
            {"paste", "粘贴"},
            {"selectbefore", "选前"},
            {"selectafter", "选后"},
            {"selectall", "全选"},
            {"parastart", "段前"},
            {"paraend", "段后"},
            {"clipboard", "剪贴板"},
            {"commonphrase", "常用语"},
            {"imepicker", "输入法"},
            {"emojipanel", "表情"},
            {"symbolpanel", "符号"},
                {"numberpanel", "数字"},
            {"modulesettings", "模块设置"},
            {"moveselect", "滑选"}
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
            {"S3_key_q", "Q"},
            {"S3_key_w", "W"},
            {"S3_key_e", "E"},
            {"S3_key_r", "R"},
            {"S3_key_t", "T"},
            {"S3_key_y", "Y"},
            {"S3_key_u", "U"},
            {"S3_key_i", "I"},
            {"S3_key_o", "O"},
            {"S3_key_p", "P"},
            {"S3_key_a", "A"},
            {"S3_key_s", "S"},
            {"S3_key_d", "D"},
            {"S3_key_f", "F"},
            {"S3_key_g", "G"},
            {"S3_key_h", "H"},
            {"S3_key_j", "J"},
            {"S3_key_k", "K"},
            {"S3_key_l", "L"},
            {"S3_key_z", "Z"},
            {"S3_key_x", "X"},
            {"S3_key_c", "C"},
            {"S3_key_v", "V"},
            {"S3_key_b", "B"},
            {"S3_key_n", "N"},
            {"S3_key_m", "M"},
            {"S1_key_1", "@#"},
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
    static final String KEY_UP_MODE_PREFIX = "key_up_mode_";
    static final String KEY_UP_VALUE_PREFIX = "key_up_value_";
    static final String KEY_DOWN_MODE_PREFIX = "key_down_mode_";
    static final String KEY_DOWN_VALUE_PREFIX = "key_down_value_";
    static final String KEY_LONG_PRESS_PREFIX = "key_long_press_";
    static final String KEY_UP_LABEL_OVERRIDE_PREFIX = "key_up_label_override_";
    static final String KEY_DOWN_LABEL_OVERRIDE_PREFIX = "key_down_label_override_";
    static final String KEY_UP_LABEL_HIDDEN_PREFIX = "key_up_label_hidden_";
    static final String KEY_DOWN_LABEL_HIDDEN_PREFIX = "key_down_label_hidden_";
    static final String UP_MODE_TEXT = "text";
    static final String UP_MODE_ACTION = "action";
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
            {"S2_key_m", "'"},
            {"S3_key_q", "1"},
            {"S3_key_w", "2"},
            {"S3_key_e", "3"},
            {"S3_key_r", "4"},
            {"S3_key_t", "5"},
            {"S3_key_y", "6"},
            {"S3_key_u", "7"},
            {"S3_key_i", "8"},
            {"S3_key_o", "9"},
            {"S3_key_p", "0"},
            {"S3_key_a", "@"},
            {"S3_key_s", "#"},
            {"S3_key_d", "￥"},
            {"S3_key_f", "&"},
            {"S3_key_g", "*"},
            {"S3_key_h", "-"},
            {"S3_key_j", "+"},
            {"S3_key_k", "("},
            {"S3_key_l", ")"},
            {"S3_key_z", "?"},
            {"S3_key_x", "!"},
            {"S3_key_c", "、"},
            {"S3_key_v", "；"},
            {"S3_key_b", ":"},
            {"S3_key_n", "\""},
            {"S3_key_m", "'"}
    };

    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put("S2_key_c", "copy");
        DEFAULTS.put("S2_key_x", "cut");
        DEFAULTS.put("S2_key_v", "paste");
        DEFAULTS.put("S3_key_c", "copy");
        DEFAULTS.put("S3_key_x", "cut");
        DEFAULTS.put("S3_key_v", "paste");
        DEFAULTS.put("S1_key_4", "copy");
        DEFAULTS.put("S1_key_5", "cut");
        DEFAULTS.put("S1_key_6", "paste");
    }

    /**
     * Factory-only down-action defaults. These are applied only by explicit factory reset
     * and {@code resetActions()}. Ordinary installs and upgrades are never migrated or
     * refilled with these values.
     */
    private static final Map<String, String> FACTORY_DOWN_DEFAULTS = new LinkedHashMap<>();

    static {
        FACTORY_DOWN_DEFAULTS.put("S2_key_z", "selectall");
        FACTORY_DOWN_DEFAULTS.put("S3_key_z", "selectall");
    }

    static String factoryDownAction(String keyId) {
        String action = FACTORY_DOWN_DEFAULTS.get(keyId);
        return normalizeAction(action == null ? "none" : action);
    }

    static boolean hasFactoryDownDefault(String keyId) {
        return FACTORY_DOWN_DEFAULTS.containsKey(keyId);
    }

    static volatile SharedPreferences hookPrefs;
    static volatile SharedPreferences runtimeBroadcastPrefs;
    private static volatile Context directHookContext;
    private static volatile Context hookContext;
    private static final String[] WETYPE_RUNTIME_MARKERS = new String[]{
            "com.tencent.wetype.plugin.hld.WxHldService",
            "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
            "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView",
            "com.tencent.wetype.plugin.hld.emoji.w",
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
            "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard"
    };
    static long lastSeenVersion = Long.MIN_VALUE;
    static long lastVersionCheckMs;
    private static final Set<String> DEVICE_PROTECTED_MIGRATIONS =
            Collections.synchronizedSet(new HashSet<String>());

    private ActionConfig() {
    }

    static String getActionForHook(String keyId) {
        if (keyId == null || !isSupportedActionKey(keyId)) {
            return "none";
        }
        String value = null;
        if (hasDirectHookConfig(keyId)) {
            value = getDirectStringForHook(keyId, null);
        }
        if (value == null) {
            value = DEFAULTS.get(keyId);
        }
        if (value == null && keyId.startsWith("S7_key_")) {
            String[] aliases = strokeActionAliases(keyId);
            for (String alias : aliases) {
                String aliasValue = null;
                if (hasDirectHookConfig(alias)) {
                    aliasValue = getDirectStringForHook(alias, null);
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
                || keyId.startsWith("S3_key_")
                || keyId.startsWith("S9_key_")
                || keyId.startsWith("S17_key_")
                || keyId.startsWith("S4_key_")
                || keyId.startsWith("S7_key_"));
    }

    static boolean isActionKeyForHook(String keyId) {
        return isSupportedActionKey(keyId);
    }

    static boolean pollConfigVersionForHook() {
        Long version = null;
        if (hasDirectHookConfig(KEY_CONFIG_VERSION)) {
            version = getDirectLongForHook(KEY_CONFIG_VERSION, 0L);
        }
        if (version == null) {
            return false;
        }
        if (lastSeenVersion == Long.MIN_VALUE) {
            lastSeenVersion = version;
            return false;
        }
        if (version != lastSeenVersion) {
            lastSeenVersion = version;
            return true;
        }
        return false;
    }

    static boolean hasModuleConfigForHook(String key) {
        return hasDirectHookConfig(key);
    }

    static boolean getModuleBooleanForHook(String key, boolean defaultValue) {
        return getDirectBooleanForHook(key, defaultValue);
    }

    static int getModuleIntForHook(String key, int defaultValue) {
        return getDirectIntForHook(key, defaultValue);
    }

    static long getModuleLongForHook(String key, long defaultValue) {
        return getDirectLongForHook(key, defaultValue);
    }

    static String getModuleStringForHook(String key, String defaultValue) {
        return getDirectStringForHook(key, defaultValue);
    }

    static boolean hasDirectHookConfig(String key) {
        SharedPreferences runtime = runtimeBroadcastPrefs;
        if (safeContains(runtime, key)) return true;
        SharedPreferences direct = hookPrefs;
        return safeContains(direct, key);
    }

    static boolean getDirectBooleanForHook(String key, boolean defaultValue) {
        SharedPreferences runtime = runtimeBroadcastPrefs;
        if (safeContains(runtime, key)) return safeGetBoolean(runtime, key, defaultValue);
        SharedPreferences direct = hookPrefs;
        return safeContains(direct, key) ? safeGetBoolean(direct, key, defaultValue) : defaultValue;
    }

    static int getDirectIntForHook(String key, int defaultValue) {
        SharedPreferences runtime = runtimeBroadcastPrefs;
        if (safeContains(runtime, key)) return safeGetInt(runtime, key, defaultValue);
        SharedPreferences direct = hookPrefs;
        return safeContains(direct, key) ? safeGetInt(direct, key, defaultValue) : defaultValue;
    }

    static long getDirectLongForHook(String key, long defaultValue) {
        SharedPreferences runtime = runtimeBroadcastPrefs;
        if (safeContains(runtime, key)) return safeGetLong(runtime, key, defaultValue);
        SharedPreferences direct = hookPrefs;
        return safeContains(direct, key) ? safeGetLong(direct, key, defaultValue) : defaultValue;
    }

    static String getDirectStringForHook(String key, String defaultValue) {
        SharedPreferences runtime = runtimeBroadcastPrefs;
        if (safeContains(runtime, key)) return safeGetString(runtime, key, defaultValue);
        SharedPreferences direct = hookPrefs;
        return safeContains(direct, key) ? safeGetString(direct, key, defaultValue) : defaultValue;
    }

    private static boolean safeContains(SharedPreferences runtime, String key) {
        if (key == null) {
            return false;
        }
        try {
            if (runtime != null && runtime.contains(key)) {
                return true;
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean safeGetBoolean(SharedPreferences preferences, String key, boolean defaultValue) {
        try {
            return preferences == null ? defaultValue : preferences.getBoolean(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    private static int safeGetInt(SharedPreferences preferences, String key, int defaultValue) {
        try {
            return preferences == null ? defaultValue : preferences.getInt(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    private static long safeGetLong(SharedPreferences preferences, String key, long defaultValue) {
        try {
            return preferences == null ? defaultValue : preferences.getLong(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    private static String safeGetString(SharedPreferences preferences, String key, String defaultValue) {
        try {
            return preferences == null ? defaultValue : preferences.getString(key, defaultValue);
        } catch (Throwable ignored) {
            return defaultValue;
        }
    }

    static boolean getBooleanForHook(String key, boolean defaultValue) {
        if (hasDirectHookConfig(key)) {
            return getDirectBooleanForHook(key, defaultValue);
        }
        if (hasModuleConfigForHook(key)) {
            return getModuleBooleanForHook(key, defaultValue);
        }
        return defaultValue;
    }

    static int getIntForHook(String key, int defaultValue) {
        if (hasDirectHookConfig(key)) {
            return getDirectIntForHook(key, defaultValue);
        }
        if (hasModuleConfigForHook(key)) {
            return getModuleIntForHook(key, defaultValue);
        }
        return dynamicIntDefaultForHook(key, defaultValue);
    }

    static long getLongForHook(String key, long defaultValue) {
        if (hasDirectHookConfig(key)) {
            return getDirectLongForHook(key, defaultValue);
        }
        if (hasModuleConfigForHook(key)) {
            return getModuleLongForHook(key, defaultValue);
        }
        return defaultValue;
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
        if (KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT.equals(key)) {
            return fallback;
        }
        if (KEY_UI_NORMAL_CANDIDATE_COLOR_DARK.equals(key)) {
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
            return resolveHostColorForMode(resolveBrandColorForHook(fallback), false, "ime_color_14_light", "Brand");
        }
        if (KEY_UI_DARK_SEND_KEY_COLOR.equals(key)) {
            return resolveHostColorForMode(resolveBrandColorForHook(fallback), true, "ime_color_14_dark", "Brand");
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
        if (KEY_UI_NORMAL_CANDIDATE_BG_COLOR_LIGHT.equals(key)) {
            return resolveHostColorForMode(fallback, false, "ime_color_15_light");
        }
        if (KEY_UI_NORMAL_CANDIDATE_BG_COLOR_DARK.equals(key)) {
            return resolveHostColorForMode(fallback, true, "ime_color_15_dark");
        }
        if (KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_LIGHT.equals(key)) {
            return resolveHostColorAlpha(fallback, "ime_color_15_light");
        }
        if (KEY_UI_NORMAL_CANDIDATE_BG_ALPHA_DARK.equals(key)) {
            return resolveHostColorAlpha(fallback, "ime_color_15_dark");
        }
        return fallback;
    }

    private static int resolveBrandColorForHook(int fallback) {
        if (hasDirectHookConfig(KEY_UI_BRAND_COLOR)) {
            return getDirectIntForHook(KEY_UI_BRAND_COLOR, fallback);
        }
        if (hasModuleConfigForHook(KEY_UI_BRAND_COLOR)) {
            return getModuleIntForHook(KEY_UI_BRAND_COLOR, fallback);
        }
        return resolveHostColor(fallback, "Brand");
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
        if (hasDirectHookConfig(key)) {
            return getDirectStringForHook(key, defaultValue);
        }
        if (hasModuleConfigForHook(key)) {
            return getModuleStringForHook(key, defaultValue);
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
        return KEY_QWERTY_UP_SYMBOL_PREFIX + normalizeKeyIdForSymbol(keyId);
    }

    static String keyUpModeKey(String keyId) {
        return KEY_UP_MODE_PREFIX + keyId;
    }

    static String keyUpValueKey(String keyId) {
        return KEY_UP_VALUE_PREFIX + keyId;
    }

    static String keyDownModeKey(String keyId) {
        return KEY_DOWN_MODE_PREFIX + keyId;
    }

    static String keyDownValueKey(String keyId) {
        return KEY_DOWN_VALUE_PREFIX + keyId;
    }

    static String keyLongPressKey(String keyId) {
        return KEY_LONG_PRESS_PREFIX + keyId;
    }

    static String keyLabelOverrideKey(String keyId, boolean up) {
        return (up ? KEY_UP_LABEL_OVERRIDE_PREFIX : KEY_DOWN_LABEL_OVERRIDE_PREFIX) + normalizeKeyIdForSymbol(keyId);
    }

    static String keyLabelHiddenKey(String keyId, boolean up) {
        return (up ? KEY_UP_LABEL_HIDDEN_PREFIX : KEY_DOWN_LABEL_HIDDEN_PREFIX) + normalizeKeyIdForSymbol(keyId);
    }

    static String keySwipeImagePathKey(String keyId, boolean up) {
        return KEY_SWIPE_IMAGE_PATH_PREFIX + (up ? "up_" : "down_") + normalizeKeyIdForSymbol(keyId);
    }

    static String keySwipeImageTypeKey(String keyId, boolean up) {
        return KEY_SWIPE_IMAGE_TYPE_PREFIX + (up ? "up_" : "down_") + normalizeKeyIdForSymbol(keyId);
    }

    static String keySwipeImageSizePercentKey(String keyId, boolean up) {
        return KEY_SWIPE_IMAGE_SIZE_PERCENT_PREFIX + (up ? "up_" : "down_") + normalizeKeyIdForSymbol(keyId);
    }

    static String keySwipeImageOffsetXKey(String keyId, boolean up) {
        return KEY_SWIPE_IMAGE_OFFSET_X_PREFIX + (up ? "up_" : "down_") + normalizeKeyIdForSymbol(keyId);
    }

    static String keySwipeImageOffsetYKey(String keyId, boolean up) {
        return KEY_SWIPE_IMAGE_OFFSET_Y_PREFIX + (up ? "up_" : "down_") + normalizeKeyIdForSymbol(keyId);
    }

    static String getSwipeImagePathForHook(String keyId, boolean up) {
        if (!isSupportedActionKey(normalizeKeyIdForSymbol(keyId))) return "";
        String value = getStringForHook(keySwipeImagePathKey(keyId, up), "");
        return value == null ? "" : value.trim();
    }

    static String getSwipeImageTypeForHook(String keyId, boolean up) {
        if (!isSupportedActionKey(normalizeKeyIdForSymbol(keyId))) return DEFAULT_SWIPE_IMAGE_TYPE;
        String value = getStringForHook(keySwipeImageTypeKey(keyId, up), DEFAULT_SWIPE_IMAGE_TYPE);
        return value == null ? DEFAULT_SWIPE_IMAGE_TYPE : value.trim();
    }

    static int getSwipeImageSizePercentForHook(String keyId, boolean up) {
        if (!isSupportedActionKey(normalizeKeyIdForSymbol(keyId))) return DEFAULT_SWIPE_IMAGE_SIZE_PERCENT;
        return Math.max(1, Math.min(100, getIntForHook(
                keySwipeImageSizePercentKey(keyId, up), DEFAULT_SWIPE_IMAGE_SIZE_PERCENT
        )));
    }

    static int getSwipeImageOffsetXForHook(String keyId, boolean up) {
        if (!isSupportedActionKey(normalizeKeyIdForSymbol(keyId))) return 0;
        return Math.max(-100, Math.min(100, getIntForHook(keySwipeImageOffsetXKey(keyId, up), 0)));
    }

    static int getSwipeImageOffsetYForHook(String keyId, boolean up) {
        if (!isSupportedActionKey(normalizeKeyIdForSymbol(keyId))) return 0;
        return Math.max(-100, Math.min(100, getIntForHook(keySwipeImageOffsetYKey(keyId, up), 0)));
    }

    static boolean hasSwipeImageForHook(String keyId, boolean up) {
        return !getSwipeImagePathForHook(keyId, up).isEmpty();
    }

    static String getKeyLabelOverrideForHook(String keyId, boolean up) {
        if (!isSupportedActionKey(normalizeKeyIdForSymbol(keyId))) return "";
        return com.kevcore.wetyper.SwipeLabelOverridePolicy.sanitize(
                getStringForHook(keyLabelOverrideKey(keyId, up), "")
        );
    }

    static boolean isKeyLabelHiddenForHook(String keyId, boolean up) {
        if (!isSupportedActionKey(normalizeKeyIdForSymbol(keyId))) return false;
        return getBooleanForHook(keyLabelHiddenKey(keyId, up), false);
    }

    static String getKeyDownModeForHook(String keyId) {
        if (!isSupportedActionKey(keyId)) return UP_MODE_ACTION;
        String explicit = getStringForHook(keyDownModeKey(keyId), null);
        return explicit == null ? UP_MODE_ACTION : explicit;
    }

    static String getKeyDownValueForHook(String keyId) {
        if (!isSupportedActionKey(keyId)) return "none";
        String explicit = getStringForHook(keyDownValueKey(keyId), null);
        return explicit == null ? getActionForHook(keyId) : explicit;
    }

    static String getKeyLongPressForHook(String keyId) {
        if (!isSupportedActionKey(keyId)) return "";
        String value = getStringForHook(keyLongPressKey(keyId), null);
        return value == null ? "" : value;
    }

    static String getKeyUpModeForHook(String keyId) {
        if (!isSupportedActionKey(keyId)) return UP_MODE_TEXT;
        return getStringForHook(keyUpModeKey(keyId), UP_MODE_TEXT);
    }

    static String getKeyUpValueForHook(String keyId) {
        if (!isSupportedActionKey(keyId)) return "";
        String value = getStringForHook(keyUpValueKey(keyId), null);
        return value == null ? "" : value;
    }

    static String defaultQwertyUpSymbol(String keyId) {
        keyId = normalizeKeyIdForSymbol(keyId);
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
        String value = null;
        if (hasDirectHookConfig(prefKey)) {
            value = getDirectStringForHook(prefKey, null);
        }
        if (value == null) {
            return null;
        }
        return sanitizeQwertyUpSymbol(value);
    }


    static boolean isQwertyLetterKeyIdForHook(String keyId) {
        keyId = normalizeKeyIdForSymbol(keyId);
        if (keyId == null || (!keyId.startsWith("S2_key_") && !keyId.startsWith("S3_key_")
                && !keyId.startsWith("S9_key_") && !keyId.startsWith("S17_key_"))) {
            return false;
        }
        String letter = keyId.substring(keyId.indexOf("_key_") + 5);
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
        // v221 keeps S2 Chinese QWERTY and S3 English QWERTY as independent action/symbol
        // identities. Historical installs are copied once by SettingsActivity only when the S3
        // destination key is absent; runtime lookup must not collapse S3 back into S2.
        if (keyId == null) {
            return null;
        }
        if (keyId.startsWith("S9_key_")) {
            return keyId.replaceFirst("S9_key_", "S2_key_");
        }
        if (keyId.startsWith("S17_key_")) {
            return keyId.replaceFirst("S17_key_", "S2_key_");
        }
        return keyId;
    }

    static String swipeLabelLayoutForKeyId(String keyId) {
        if (keyId == null) return null;
        if (keyId.startsWith("S2_") || keyId.startsWith("S3_") || keyId.startsWith("S9_") || keyId.startsWith("S17_")) return LABEL_LAYOUT_QWERTY;
        if (keyId.startsWith("S1_")) return LABEL_LAYOUT_T9;
        if (keyId.startsWith("S7_")) return LABEL_LAYOUT_STROKE;
        return null;
    }

    static String swipeThresholdKeyForLayout(String layout) {
        if (LABEL_LAYOUT_QWERTY.equals(layout)) return KEY_SWIPE_THRESHOLD_DP_QWERTY;
        if (LABEL_LAYOUT_T9.equals(layout)) return KEY_SWIPE_THRESHOLD_DP_T9;
        if (LABEL_LAYOUT_STROKE.equals(layout)) return KEY_SWIPE_THRESHOLD_DP_STROKE;
        return null;
    }

    static String swipeThresholdKeyForKeyId(String keyId) {
        return swipeThresholdKeyForLayout(swipeLabelLayoutForKeyId(keyId));
    }

    static int getSwipeThresholdDpForHook(String keyId) {
        String scopedKey = swipeThresholdKeyForKeyId(keyId);
        if (scopedKey != null) {
            if (hasDirectHookConfig(scopedKey)) {
                return coerceSwipeThresholdDp(getDirectIntForHook(scopedKey, DEFAULT_SWIPE_THRESHOLD_DP));
            }
            if (hasModuleConfigForHook(scopedKey)) {
                return coerceSwipeThresholdDp(getModuleIntForHook(scopedKey, DEFAULT_SWIPE_THRESHOLD_DP));
            }
        }
        return coerceSwipeThresholdDp(getIntForHook(KEY_SWIPE_THRESHOLD_DP, DEFAULT_SWIPE_THRESHOLD_DP));
    }

    static int coerceSwipeThresholdDp(int value) {
        return Math.max(MIN_SWIPE_THRESHOLD_DP, Math.min(MAX_SWIPE_THRESHOLD_DP, value));
    }

    static String swipeLabelOffsetKey(boolean up, boolean xAxis, String layout) {
        if (!LABEL_LAYOUT_QWERTY.equals(layout) && !LABEL_LAYOUT_T9.equals(layout)
                && !LABEL_LAYOUT_STROKE.equals(layout)) {
            return null;
        }
        String base = up
                ? (xAxis ? KEY_UP_SWIPE_LABEL_OFFSET_X : KEY_UP_SWIPE_LABEL_OFFSET_Y)
                : (xAxis ? KEY_DOWN_SWIPE_LABEL_OFFSET_X : KEY_DOWN_SWIPE_LABEL_OFFSET_Y);
        return base + "_" + layout;
    }

    static int getSwipeLabelOffsetForHook(boolean up, boolean xAxis, String keyId) {
        String layout = swipeLabelLayoutForKeyId(keyId);
        String scopedKey = swipeLabelOffsetKey(up, xAxis, layout);
        int defaultValue = 0;
        if (scopedKey != null) {
            SharedPreferences direct = hookPrefs;
            SharedPreferences runtime = runtimeBroadcastPrefs;
            if ((direct != null && direct.contains(scopedKey)) ||
                    (runtime != null && runtime.contains(scopedKey))) {
                return getIntForHook(scopedKey, defaultValue);
            }
        }
        // Compatibility fallback only. New installs/default zero keep the host position unchanged;
        // an old global value remains effective until SettingsActivity migrates it to all layouts.
        String legacyKey = up
                ? (xAxis ? KEY_UP_SWIPE_LABEL_OFFSET_X : KEY_UP_SWIPE_LABEL_OFFSET_Y)
                : (xAxis ? KEY_SWIPE_LABEL_OFFSET_X : KEY_SWIPE_LABEL_OFFSET_Y);
        return getIntForHook(legacyKey, defaultValue);
    }

    static int getSwipeLabelOffset(boolean up, boolean xAxis, String layout) {
        String scopedKey = swipeLabelOffsetKey(up, xAxis, layout);
        if (scopedKey != null) {
            SharedPreferences direct = hookPrefs;
            SharedPreferences runtime = runtimeBroadcastPrefs;
            if ((direct != null && direct.contains(scopedKey)) ||
                    (runtime != null && runtime.contains(scopedKey))) {
                return getIntForHook(scopedKey, 0);
            }
        }
        String legacyKey = up
                ? (xAxis ? KEY_UP_SWIPE_LABEL_OFFSET_X : KEY_UP_SWIPE_LABEL_OFFSET_Y)
                : (xAxis ? KEY_SWIPE_LABEL_OFFSET_X : KEY_SWIPE_LABEL_OFFSET_Y);
        return getIntForHook(legacyKey, 0);
    }

    static void setSwipeLabelOffset(SharedPreferences.Editor editor, boolean up, boolean xAxis, String layout, int value) {
        String scopedKey = swipeLabelOffsetKey(up, xAxis, layout);
        if (scopedKey != null) {
            editor.putInt(scopedKey, value);
        }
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

    private static volatile SharedPreferences embeddedPrefs;
    private static volatile SharedPreferences embeddedPersonalizationPrefs;

    static void bindEmbeddedPreferences(
            SharedPreferences preferences,
            SharedPreferences personalizationPreferences) {
        embeddedPrefs = preferences;
        embeddedPersonalizationPrefs = personalizationPreferences;
    }

    static SharedPreferences prefs(Context context) {
        SharedPreferences embedded = embeddedPrefs;
        if (embedded != null) return embedded;
        return sourcePrecedencePrefs(context, PREFS_NAME, true);
    }

    static SharedPreferences personalizationPrefs(Context context) {
        SharedPreferences embedded = embeddedPersonalizationPrefs;
        if (embedded != null) return embedded;
        return sourcePrecedencePrefs(context, PERSONALIZATION_PREFS_NAME, true);
    }

    static SharedPreferences hostSymbolPrefs(Context context) {
        return sourcePrecedencePrefs(context, HOST_SYMBOL_PREFS_NAME, false);
    }

    static SharedPreferences statusPrefs(Context context) {
        return sourcePrecedencePrefs(context, STATUS_PREFS_NAME, true);
    }

    static SharedPreferences namedPrefs(Context context, String prefsName) {
        return sourcePrecedencePrefs(context, prefsName, false);
    }

    static void clearNamedPrefs(Context context, String prefsName) {
        try {
            sourcePrecedencePrefs(context, prefsName, false)
                    .edit()
                    .clear()
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private static SharedPreferences sourcePrecedencePrefs(
            Context context,
            String prefsName,
            boolean credentialWorldReadableFallback) {
        Context credentialContext = credentialProtectedAppContext(context);
        Context deviceContext = deviceProtectedAppContext(credentialContext);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && deviceContext != null
                && deviceContext.isDeviceProtectedStorage()) {
            migrateSharedPreferencesToDeviceProtected(deviceContext, credentialContext, prefsName);
            SharedPreferences devicePrefs = deviceContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
            SharedPreferences credentialPrefs = tryOpenCredentialPrefs(
                    credentialContext,
                    prefsName,
                    credentialWorldReadableFallback);
            return new SourcePrecedenceSharedPreferences(devicePrefs, credentialPrefs);
        }
        return openCredentialPrefs(credentialContext, prefsName, credentialWorldReadableFallback);
    }

    private static Context credentialProtectedAppContext(Context context) {
        Context appContext = context == null ? null : context.getApplicationContext();
        return appContext == null ? context : appContext;
    }

    static Context deviceProtectedAppContext(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return context;
        }
        try {
            Context deviceContext = context.createDeviceProtectedStorageContext();
            return deviceContext == null ? context : deviceContext;
        } catch (Throwable ignored) {
            return context;
        }
    }

    static void migrateSharedPreferencesToDeviceProtected(
            Context deviceContext,
            Context credentialContext,
            String prefsName) {
        if (deviceContext == null || credentialContext == null || prefsName == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || !deviceContext.isDeviceProtectedStorage()) {
            return;
        }
        String migrationKey = deviceContext.getPackageName() + ":" + prefsName;
        if (DEVICE_PROTECTED_MIGRATIONS.contains(migrationKey)) {
            return;
        }
        try {
            SharedPreferences existingDevicePrefs =
                    deviceContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
            if (!existingDevicePrefs.getAll().isEmpty()) {
                DEVICE_PROTECTED_MIGRATIONS.add(migrationKey);
                return;
            }
            if (deviceContext.moveSharedPreferencesFrom(credentialContext, prefsName)) {
                DEVICE_PROTECTED_MIGRATIONS.add(migrationKey);
            }
        } catch (Throwable ignored) {
            // Keep credential-protected fallback readable when migration is unavailable or denied.
        }
    }

    @SuppressWarnings("deprecation")
    static SharedPreferences openCredentialPrefs(
            Context context,
            String prefsName,
            boolean worldReadableFallback) {
        if (worldReadableFallback) {
            try {
                return context.getSharedPreferences(prefsName, Context.MODE_WORLD_READABLE);
            } catch (Throwable ignored) {
                // Android N+ rejects MODE_WORLD_READABLE for target-N apps; private fallback is safe.
            }
        }
        return context.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
    }

    private static SharedPreferences tryOpenCredentialPrefs(
            Context context,
            String prefsName,
            boolean worldReadableFallback) {
        try {
            return openCredentialPrefs(context, prefsName, worldReadableFallback);
        } catch (Throwable ignored) {
            return null;
        }
    }

    static void bindRemoteHookPreferences(SharedPreferences preferences) {
        if (preferences == null) {
            return;
        }
        hookPrefs = preferences;
        lastSeenVersion = Long.MIN_VALUE;
        lastVersionCheckMs = 0L;
    }

    static void bindHookContext(Context context) {
        if (context == null || !isWeTypeRuntimeContext(context)) {
            return;
        }
        directHookContext = context;
        Context appContext = context.getApplicationContext() == null ? context : context.getApplicationContext();
        hookContext = appContext;
        runtimeBroadcastPrefs = prefs(appContext);
        hookPrefs = runtimeBroadcastPrefs;
    }

    private static boolean isWeTypeRuntimeContext(Context context) {
        if (context == null) {
            return false;
        }
        if (TARGET_PACKAGE.equals(context.getPackageName())) {
            return true;
        }
        ClassLoader loader = context.getClassLoader();
        if (loader == null) {
            return false;
        }
        for (String marker : WETYPE_RUNTIME_MARKERS) {
            try {
                Class.forName(marker, false, loader);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    static boolean hasDirectHookConfig() {
        return hookPrefs != null;
    }
    
    /**
     * 获取当前 hook 上下文
     * @return 上下文对象，如果未绑定则返回 null
     */
    static Context getHookContext() {
        Context directRuntimeContext = directHookContext;
        if (directRuntimeContext != null) {
            return directRuntimeContext;
        }
        Context directContext = hookContext;
        if (directContext != null) {
            return directContext;
        }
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
        SharedPreferences.Editor editor = targetPrefs.edit().clear();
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
        makePrefFileReadableInContext(credentialProtectedAppContext(context), prefsName);
        Context deviceContext = deviceProtectedAppContext(credentialProtectedAppContext(context));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && deviceContext != null
                && deviceContext.isDeviceProtectedStorage()) {
            makePrefFileReadableInContext(deviceContext, prefsName);
        }
    }

    private static void makePrefFileReadableInContext(Context context, String prefsName) {
        try {
            File dataDir = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                    ? context.getDataDir()
                    : new File(context.getApplicationInfo().dataDir);
            File prefsFile = new File(dataDir, "shared_prefs/" + prefsName + ".xml");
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

    public static SharedPreferences effectiveHookPrefs() {
        SharedPreferences runtime = runtimeBroadcastPrefs;
        if (runtime != null) {
            return runtime;
        }
        return hookPrefs;
    }

    public static void forceReloadForHook() {
        forceReloadForHook(null);
    }

    public static void forceReloadForHook(Context context) {
        lastVersionCheckMs = 0L;
        lastSeenVersion = Long.MIN_VALUE;
        if (context != null) {
            bindHookContext(context);
        }
    }
}
