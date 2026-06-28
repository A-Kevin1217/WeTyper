package com.kevcore.wetyper;

import com.xposed.wetypehook.MainHook;
import com.xposed.wetypehook.wetype.settings.WeTypeSettings;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

final class PersonalizationDelegate {
    private static final Object LOCK = new Object();

    private static IXposedHookLoadPackage hook;
    private static IXposedHookZygoteInit.StartupParam startupParam;
    private static boolean zygoteCalled;
    private static XC_LoadPackage.LoadPackageParam lastLoadPackageParam;

    private PersonalizationDelegate() {
    }

    static void initZygote(IXposedHookZygoteInit.StartupParam param) {
        startupParam = param;
        HookEntry.diag("personalization initZygote modulePath="
                + (param == null ? null : param.modulePath));
        ensureHookInitialized();
    }

    static void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null) {
            return;
        }
        if (ActionConfig.TARGET_PACKAGE.equals(lpparam.packageName)) {
            lastLoadPackageParam = lpparam;
        }
        if (!shouldRunReferenceHook()) {
            HookEntry.diag("personalization skipped: source hook disabled");
            return;
        }
        logSettingsSnapshot("before-handleLoadPackage");
        try {
            IXposedHookLoadPackage delegate = ensureHookInitialized();
            if (delegate != null) {
                HookEntry.diag("personalization invoking source hook for " + lpparam.packageName);
                delegate.handleLoadPackage(lpparam);
            }
        } catch (Throwable throwable) {
            HookEntry.diag("personalization source hook failed", throwable);
        }
    }

    static void reloadSettings() {
        HookEntry.diag("personalization reloadSettings begin");
        clearReferenceSnapshot();
        logSettingsSnapshot("reloadSettings");
        if (lastLoadPackageParam != null && shouldRunReferenceHook()) {
            handleLoadPackage(lastLoadPackageParam);
        }
    }

    static boolean shouldRunReferenceHook() {
        return ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_PANEL_HIDE_ENABLED,
                ActionConfig.DEFAULT_UI_PANEL_HIDE_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_LOGO_ENABLED,
                ActionConfig.DEFAULT_UI_LOGO_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_MIUI_BOTTOM_ENABLED,
                ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED);
    }

    static void clearReferenceSnapshot() {
        try {
            WeTypeSettings.INSTANCE.initXposed();
        } catch (Throwable throwable) {
            HookEntry.diag("personalization clear source snapshot failed", throwable);
        }
    }

    private static IXposedHookLoadPackage ensureHookInitialized() {
        synchronized (LOCK) {
            if (hook != null) {
                return hook;
            }
            MainHook directHook = new MainHook();
            if (!zygoteCalled && startupParam != null) {
                zygoteCalled = true;
                directHook.initZygote(startupParam);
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
            XSharedPreferences prefs = new XSharedPreferences(packageName, ActionConfig.PERSONALIZATION_PREFS_NAME);
            prefs.reload();
            HookEntry.diag("personalization prefs " + stage
                    + " package=" + packageName
                    + " appearance_enabled=" + prefs.getBoolean("appearance_enabled", false)
                    + " light_color=" + prefs.getInt("light_color", Integer.MIN_VALUE)
                    + " dark_color=" + prefs.getInt("dark_color", Integer.MIN_VALUE)
                    + " corner_radius=" + prefs.getInt("corner_radius", Integer.MIN_VALUE)
                    + " key_corner_radius=" + prefs.getInt("key_corner_radius", Integer.MIN_VALUE)
                    + " panel_hide_enabled=" + prefs.getBoolean("panel_hide_enabled", true)
                    + " logo_enabled=" + prefs.getBoolean("logo_enabled", true));
        } catch (Throwable throwable) {
            HookEntry.diag("personalization prefs " + stage + " read failed package=" + packageName, throwable);
        }
    }
}
