package com.kevcore.wetyper;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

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
    static final String KEY_UI_LIGHT_KEY_COLOR = "ui_light_key_color";
    static final String KEY_UI_DARK_KEY_COLOR = "ui_dark_key_color";
    static final String KEY_UI_KEY_CORNER_RADIUS = "ui_key_corner_radius";
    static final String KEY_UI_CANDIDATE_BG_ALPHA = "ui_candidate_bg_alpha";
    static final String KEY_UI_CANDIDATE_BG_LEFT_MARGIN = "ui_candidate_bg_left_margin";
    static final String KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN = "ui_candidate_pinyin_left_margin";
    static final String KEY_UI_TOOLBAR_ICON_BG_OPACITY = "ui_toolbar_icon_bg_opacity";
    static final String KEY_UI_LOGO_ENABLED = "ui_logo_enabled";
    static final String KEY_UI_LOGO_COLOR = "ui_logo_color";
    static final String KEY_UI_PANEL_HIDE_ENABLED = "ui_panel_hide_enabled";
    static final String KEY_UI_SYSTEM_FONT_ENABLED = "ui_system_font_enabled";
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
    static final int DEFAULT_UI_CANDIDATE_COLOR_LIGHT = 0xFF006A4E;
    static final int DEFAULT_UI_CANDIDATE_COLOR_DARK = 0xFF7ED7C1;
    static final int DEFAULT_UI_LIGHT_BG_COLOR = 0xFFDFDFE0;
    static final int DEFAULT_UI_DARK_BG_COLOR = 0xFF2E2C28;
    static final int DEFAULT_UI_LIGHT_BG_ALPHA = 94;
    static final int DEFAULT_UI_DARK_BG_ALPHA = 94;
    static final int DEFAULT_UI_LIGHT_KEY_COLOR = 0xCDFFFFFF;
    static final int DEFAULT_UI_DARK_KEY_COLOR = 0xCD474747;
    static final int DEFAULT_UI_KEY_CORNER_RADIUS = 28;
    static final int DEFAULT_UI_CANDIDATE_BG_ALPHA = 150;
    static final int DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN = 6;
    static final int DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN = 8;
    static final int DEFAULT_UI_TOOLBAR_ICON_BG_OPACITY = 205;
    static final boolean DEFAULT_UI_LOGO_ENABLED = true;
    static final int DEFAULT_UI_LOGO_COLOR = DEFAULT_UI_BRAND_COLOR;
    static final boolean DEFAULT_UI_PANEL_HIDE_ENABLED = true;
    static final boolean DEFAULT_UI_SYSTEM_FONT_ENABLED = false;
    static final boolean DEFAULT_UI_WINDOW_BLUR_ENABLED = true;
    static final int DEFAULT_UI_WINDOW_BLUR_RADIUS = 60;
    static final int DEFAULT_UI_WINDOW_CORNER_RADIUS = 30;
    static final boolean DEFAULT_UI_EDGE_HIGHLIGHT_ENABLED = true;
    static final int DEFAULT_UI_EDGE_HIGHLIGHT_INTENSITY = 80;
    static final boolean DEFAULT_SWIPE_LABEL_ENABLED = false;
    static final int DEFAULT_SWIPE_LABEL_TEXT_SIZE = 10;
    static final int DEFAULT_SWIPE_LABEL_OFFSET_X = 0;
    static final int DEFAULT_SWIPE_LABEL_OFFSET_Y = 0;
    static final String DEFAULT_SWIPE_LABEL_COLOR_LIGHT = "#D2181C22";
    static final String DEFAULT_SWIPE_LABEL_COLOR_DARK = "#E6FFFFFF";
    static final int DEFAULT_SWIPE_THRESHOLD_DP = 24;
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
            {"modulesettings", "模块设置"}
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
            {"S1_key_9", "WXYZ"}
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
        return normalizeAction(value == null ? "none" : value);
    }

    private static boolean isSupportedActionKey(String keyId) {
        return keyId != null && (keyId.startsWith("S1_key_") || keyId.startsWith("S2_key_"));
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
            return getModuleIntForHook(key, defaultValue);
        }
        if (hasDirectHookConfig(key)) {
            return getDirectIntForHook(key, defaultValue);
        }
        return defaultValue;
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
        hookPrefs = prefs(context);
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
