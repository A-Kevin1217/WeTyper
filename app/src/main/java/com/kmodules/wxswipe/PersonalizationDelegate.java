package com.kevcore.wetyper;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

final class PersonalizationDelegate {
    private static final Object LOCK = new Object();
    private static final String MAIN_HOOK_CLASS = "com.xposed.wetypehook.MainHook";
    private static final String WETYPE_SETTINGS_CLASS =
            "com.xposed.wetypehook.wetype.settings.WeTypeSettings";
    private static final String X_SHARED_PREFERENCES_CLASS =
            "de.robv.android.xposed.XSharedPreferences";

    private static Object hook;
    private static Object startupParam;
    private static boolean zygoteCalled;
    private static Object lastLoadPackageParam;
    private static final Set<String> handledPackages = new HashSet<>();

    private PersonalizationDelegate() {
    }

    static void initZygote(Object param) {
        startupParam = param;
        HookEntry.diag("personalization initZygote modulePath="
                + readField(param, "modulePath"));
    }

    static void handleLoadPackage(Object lpparam) {
        if (lpparam == null) {
            return;
        }
        String packageName = readField(lpparam, "packageName");
        if (ActionConfig.TARGET_PACKAGE.equals(packageName)) {
            lastLoadPackageParam = lpparam;
        }
        if (!shouldRunReferenceHook()) {
            HookEntry.diag("personalization skipped: source hook disabled");
            return;
        }
        synchronized (LOCK) {
            if (handledPackages.contains(packageName)) {
                HookEntry.diag("personalization source hook already installed for " + packageName);
                return;
            }
        }
        logSettingsSnapshot("before-handleLoadPackage");
        try {
            Object delegate = ensureHookInitialized();
            if (delegate != null) {
                HookEntry.diag("personalization invoking source hook for " + packageName);
                invokeSingleArg(delegate, "handleLoadPackage", lpparam);
                synchronized (LOCK) {
                    handledPackages.add(packageName);
                }
            }
        } catch (Throwable throwable) {
            HookEntry.diag("personalization source hook failed", throwable);
        }
    }

    static void reloadSettings() {
        HookEntry.diag("personalization reloadSettings begin");
        clearReferenceSnapshot();
        logSettingsSnapshot("reloadSettings");
        if (lastLoadPackageParam != null && shouldRunReferenceHook()
                && !hasInstalledFor(ActionConfig.TARGET_PACKAGE)) {
            handleLoadPackage(lastLoadPackageParam);
        }
    }

    private static boolean hasInstalledFor(String packageName) {
        synchronized (LOCK) {
            return handledPackages.contains(packageName);
        }
    }

    static boolean shouldRunReferenceHook() {
        return ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_PANEL_HIDE_ENABLED,
                ActionConfig.DEFAULT_UI_PANEL_HIDE_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_LOGO_ENABLED,
                ActionConfig.DEFAULT_UI_LOGO_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_LOGO_HIDE_ENABLED,
                ActionConfig.DEFAULT_UI_LOGO_HIDE_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_FORCE_P_LOGO_ENABLED,
                ActionConfig.DEFAULT_UI_FORCE_P_LOGO_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_SYSTEM_FONT_ENABLED,
                ActionConfig.DEFAULT_UI_SYSTEM_FONT_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_CUSTOM_FONT_ENABLED,
                ActionConfig.DEFAULT_UI_CUSTOM_FONT_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_BG_WALLPAPER_ENABLED,
                ActionConfig.DEFAULT_UI_BG_WALLPAPER_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_ENABLED,
                ActionConfig.DEFAULT_UI_BG_WALLPAPER_CLIPBOARD_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_ENABLED,
                ActionConfig.DEFAULT_UI_BG_WALLPAPER_EMOJI_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_MIUI_BOTTOM_ENABLED,
                ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED);
    }

    static void clearReferenceSnapshot() {
        try {
            Object instance = Class.forName(WETYPE_SETTINGS_CLASS).getField("INSTANCE").get(null);
            instance.getClass().getMethod("initXposed").invoke(instance);
        } catch (Throwable throwable) {
            HookEntry.diag("personalization clear source snapshot failed", throwable);
        }
    }

    private static Object ensureHookInitialized() {
        synchronized (LOCK) {
            if (hook != null) {
                return hook;
            }
            Object directHook = newInstance(MAIN_HOOK_CLASS);
            if (!zygoteCalled && startupParam != null) {
                zygoteCalled = true;
                try {
                    invokeSingleArg(directHook, "initZygote", startupParam);
                } catch (Exception exception) {
                    throw new IllegalStateException("Unable to invoke MainHook.initZygote", exception);
                }
                HookEntry.diag("personalization initZygote invoked with module apk");
            }
            hook = directHook;
            HookEntry.diag("personalization source hook ready class=" + directHook.getClass().getName());
            return hook;
        }
    }

    private static void logSettingsSnapshot(String stage) {
        logSettingsSnapshot(stage, ActionConfig.MODULE_PACKAGE);
        logSettingsSnapshot(stage, ActionConfig.TARGET_PACKAGE);
    }

    private static void logSettingsSnapshot(String stage, String packageName) {
        try {
            Object prefs = Class.forName(X_SHARED_PREFERENCES_CLASS)
                    .getConstructor(String.class, String.class)
                    .newInstance(packageName, ActionConfig.PERSONALIZATION_PREFS_NAME);
            prefs.getClass().getMethod("reload").invoke(prefs);
            HookEntry.diag("personalization prefs " + stage
                    + " package=" + packageName
                    + " appearance_enabled=" + getBoolean(prefs, "appearance_enabled", false)
                    + " light_color=" + getInt(prefs, "light_color", Integer.MIN_VALUE)
                    + " dark_color=" + getInt(prefs, "dark_color", Integer.MIN_VALUE)
                    + " corner_radius=" + getInt(prefs, "corner_radius", Integer.MIN_VALUE)
                    + " key_corner_radius=" + getInt(prefs, "key_corner_radius", Integer.MIN_VALUE)
                    + " panel_hide_enabled=" + getBoolean(prefs, "panel_hide_enabled", true)
                    + " logo_enabled=" + getBoolean(prefs, "logo_enabled", true));
        } catch (Throwable throwable) {
            HookEntry.diag("personalization prefs " + stage + " read failed package=" + packageName, throwable);
        }
    }

    private static Object newInstance(String className) {
        try {
            return Class.forName(className).getConstructor().newInstance();
        } catch (Throwable throwable) {
            throw new IllegalStateException("Unable to create " + className, throwable);
        }
    }

    private static void invokeSingleArg(Object receiver, String methodName, Object arg) throws Exception {
        Method fallback = null;
        for (Method method : receiver.getClass().getMethods()) {
            if (!methodName.equals(method.getName()) || method.getParameterTypes().length != 1) {
                continue;
            }
            if (arg == null || method.getParameterTypes()[0].isAssignableFrom(arg.getClass())) {
                method.invoke(receiver, arg);
                return;
            }
            fallback = method;
        }
        if (fallback != null) {
            fallback.invoke(receiver, arg);
            return;
        }
        throw new NoSuchMethodException(receiver.getClass().getName() + "." + methodName);
    }

    private static String readField(Object receiver, String fieldName) {
        if (receiver == null) {
            return null;
        }
        try {
            Object value = receiver.getClass().getField(fieldName).get(receiver);
            return value == null ? null : String.valueOf(value);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean getBoolean(Object prefs, String key, boolean defaultValue) throws Exception {
        Object value = prefs.getClass()
                .getMethod("getBoolean", String.class, boolean.class)
                .invoke(prefs, key, defaultValue);
        return value instanceof Boolean ? (Boolean) value : defaultValue;
    }

    private static int getInt(Object prefs, String key, int defaultValue) throws Exception {
        Object value = prefs.getClass()
                .getMethod("getInt", String.class, int.class)
                .invoke(prefs, key, defaultValue);
        return value instanceof Integer ? (Integer) value : defaultValue;
    }
}
