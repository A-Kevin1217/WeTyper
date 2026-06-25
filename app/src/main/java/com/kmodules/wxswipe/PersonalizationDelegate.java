package com.kevcore.wetyper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import dalvik.system.DexClassLoader;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

final class PersonalizationDelegate {
    private static final String ASSET_NAME = "assets/personalization_1_26.apk";
    private static final String REF_HOOK_CLASS = "com.xposed.wetypehook.MainHook";
    private static final Object LOCK = new Object();

    private static String modulePath;
    private static IXposedHookZygoteInit.StartupParam startupParam;
    private static IXposedHookLoadPackage hook;
    private static ClassLoader referenceLoader;
    private static boolean zygoteCalled;
    private static XC_LoadPackage.LoadPackageParam lastLoadPackageParam;

    private PersonalizationDelegate() {
    }

    static void initZygote(IXposedHookZygoteInit.StartupParam param) {
        startupParam = param;
        modulePath = param == null ? null : param.modulePath;
        HookEntry.diag("personalization initZygote modulePath=" + modulePath);
    }

    static void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null) {
            return;
        }
        if (!ActionConfig.TARGET_PACKAGE.equals(lpparam.packageName) && !"android".equals(lpparam.packageName)) {
            return;
        }
        if (ActionConfig.TARGET_PACKAGE.equals(lpparam.packageName)) {
            lastLoadPackageParam = lpparam;
        }
        HookEntry.diag("personalization handleLoadPackage package=" + lpparam.packageName
                + " process=" + lpparam.processName);
        logSettingsSnapshot("before-handleLoadPackage");
        if (!shouldRunReferenceHook()) {
            HookEntry.diag("personalization skipped: reference hook disabled");
            return;
        }
        try {
            IXposedHookLoadPackage delegate = ensureHook(lpparam);
            if (delegate != null) {
                HookEntry.diag("personalization invoking reference hook for " + lpparam.packageName);
                delegate.handleLoadPackage(lpparam);
                bindSettingsPackage(delegate.getClass().getClassLoader());
            } else {
                HookEntry.diag("personalization skipped: delegate=null");
            }
        } catch (Throwable throwable) {
            HookEntry.diag("personalization delegate failed", throwable);
        }
    }

    static void reloadSettings() {
        synchronized (LOCK) {
            if (hook == null) {
                HookEntry.diag("personalization reloadSettings hook is null referenceLoader=" + referenceLoader);
                if (lastLoadPackageParam != null && shouldRunReferenceHook()) {
                    try {
                        HookEntry.diag("personalization reloadSettings trying late ensureHook");
                        IXposedHookLoadPackage delegate = ensureHook(lastLoadPackageParam);
                        if (delegate != null) {
                            HookEntry.diag("personalization reloadSettings invoking reference hook late");
                            delegate.handleLoadPackage(lastLoadPackageParam);
                            bindSettingsPackage(delegate.getClass().getClassLoader());
                            return;
                        }
                        HookEntry.diag("personalization reloadSettings late ensureHook incomplete delegate=null");
                    } catch (Throwable throwable) {
                        HookEntry.diag("personalization reloadSettings late ensureHook failed", throwable);
                    }
                }
                if (referenceLoader != null) {
                    logSettingsSnapshot("reloadSettings-without-hook");
                    bindSettingsPackage(referenceLoader);
                }
                return;
            }
            HookEntry.diag("personalization reloadSettings begin");
            logSettingsSnapshot("reloadSettings");
            bindSettingsPackage(hook.getClass().getClassLoader());
        }
    }

    private static IXposedHookLoadPackage ensureHook(XC_LoadPackage.LoadPackageParam lpparam) throws Exception {
        synchronized (LOCK) {
            if (hook != null) {
                HookEntry.diag("personalization ensureHook reused");
                return hook;
            }
            String extractedApk = extractReferenceApk(lpparam);
            if (extractedApk == null) {
                HookEntry.diag("personalization ensureHook failed: extracted apk null");
                return null;
            }
            HookEntry.diag("personalization extracted reference apk=" + extractedApk);
            File optimizedDir = new File(new File(extractedApk).getParentFile(), "opt");
            if (!optimizedDir.exists()) {
                boolean made = optimizedDir.mkdirs();
                HookEntry.diag("personalization opt dir mkdirs=" + made + " path=" + optimizedDir.getAbsolutePath());
            }
            HookEntry.diag("personalization creating DexClassLoader parent="
                    + PersonalizationDelegate.class.getClassLoader());
            DexClassLoader loader = new DexClassLoader(
                    extractedApk,
                    optimizedDir.getAbsolutePath(),
                    null,
                    PersonalizationDelegate.class.getClassLoader());
            referenceLoader = loader;
            HookEntry.diag("personalization DexClassLoader created=" + loader);
            bindSettingsPackage(loader);
            HookEntry.diag("personalization loading class " + REF_HOOK_CLASS);
            Class<?> clazz = loader.loadClass(REF_HOOK_CLASS);
            HookEntry.diag("personalization loaded class=" + clazz + " loader=" + clazz.getClassLoader());
            HookEntry.diag("personalization constructing reference hook");
            Object instance = clazz.getDeclaredConstructor().newInstance();
            HookEntry.diag("personalization constructed reference hook=" + instance);
            if (!(instance instanceof IXposedHookLoadPackage)) {
                throw new ClassCastException(instance.getClass().getName() + " is not IXposedHookLoadPackage");
            }
            callInitZygote(instance, clazz, extractedApk);
            hook = (IXposedHookLoadPackage) instance;
            HookEntry.diag("personalization reference hook ready class=" + clazz.getName());
            return hook;
        }
    }

    static boolean shouldRunReferenceHook() {
        return ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)
                || ActionConfig.getBooleanForHook(ActionConfig.KEY_MIUI_BOTTOM_ENABLED,
                ActionConfig.DEFAULT_MIUI_BOTTOM_ENABLED);
    }

    private static void bindSettingsPackage(ClassLoader loader) {
        try {
            HookEntry.diag("personalization bindSettingsPackage begin loader=" + loader);
            Class<?> configClass = Class.forName("miuiime.if1", true, loader);
            java.lang.reflect.Field field = configClass.getDeclaredField("e");
            field.setAccessible(true);
            Object oldPackage = field.get(null);
            field.set(null, ActionConfig.TARGET_PACKAGE);
            java.lang.reflect.Field snapshotField = configClass.getDeclaredField("d");
            snapshotField.setAccessible(true);
            snapshotField.set(null, null);
            java.lang.reflect.Field prefsCacheField = configClass.getDeclaredField("c");
            prefsCacheField.setAccessible(true);
            Object cache = prefsCacheField.get(null);
            int cacheSize = cache instanceof java.util.Map ? ((java.util.Map<?, ?>) cache).size() : -1;
            int reloadCount = 0;
            if (cache instanceof java.util.Map) {
                for (Object value : ((java.util.Map<?, ?>) cache).values()) {
                    try {
                        java.lang.reflect.Method reload = value.getClass().getMethod("reload");
                        reload.invoke(value);
                        reloadCount++;
                    } catch (Throwable ignored) {
                    }
                }
            }
            HookEntry.diag("personalization bindSettingsPackage oldPackage=" + oldPackage
                    + " newPackage=" + ActionConfig.TARGET_PACKAGE
                    + " cacheSize=" + cacheSize
                    + " reloaded=" + reloadCount);
        } catch (Throwable throwable) {
            HookEntry.diag("bind personalization settings package failed", throwable);
        }
    }

    private static void callInitZygote(Object instance, Class<?> clazz, String extractedApk) {
        if (zygoteCalled) {
            return;
        }
        zygoteCalled = true;
        try {
            Method method = clazz.getMethod("initZygote", IXposedHookZygoteInit.StartupParam.class);
            IXposedHookZygoteInit.StartupParam param = startupParam;
            if (param != null) {
                String original = param.modulePath;
                try {
                    param.modulePath = extractedApk;
                    method.invoke(instance, param);
                    HookEntry.diag("personalization initZygote invoked with reference apk");
                } finally {
                    param.modulePath = original;
                }
            }
        } catch (Throwable throwable) {
            try {
                Method field = clazz.getDeclaredMethod("initZygote", IXposedHookZygoteInit.StartupParam.class);
                field.setAccessible(true);
                field.invoke(instance, startupParam);
                HookEntry.diag("personalization initZygote invoked fallback");
            } catch (Throwable ignored) {
                HookEntry.diag("personalization initZygote skipped", throwable);
            }
        }
    }

    private static String extractReferenceApk(XC_LoadPackage.LoadPackageParam lpparam) {
        if (modulePath == null || modulePath.length() == 0) {
            HookEntry.diag("extract personalization apk failed: modulePath empty");
            return null;
        }
        File baseDir = resolveWritableDir(lpparam);
        if (baseDir == null) {
            HookEntry.diag("extract personalization apk failed: no writable dir");
            return null;
        }
        File out = new File(baseDir, "personalization_1_26.apk");
        try {
            long expectedSize;
            try (ZipFile zip = new ZipFile(modulePath)) {
                ZipEntry entry = zip.getEntry(ASSET_NAME);
                if (entry == null) {
                    HookEntry.diag("extract personalization apk failed: asset missing " + ASSET_NAME);
                    return null;
                }
                expectedSize = entry.getSize();
                if (out.isFile() && out.length() == expectedSize && expectedSize > 0) {
                    markDexFileReadOnly(out);
                    HookEntry.diag("extract personalization apk reused size=" + expectedSize);
                    return out.getAbsolutePath();
                }
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                if (out.exists()) {
                    out.setWritable(true, true);
                }
                try (InputStream in = zip.getInputStream(entry);
                     FileOutputStream fos = new FileOutputStream(out, false)) {
                    byte[] buffer = new byte[16 * 1024];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        fos.write(buffer, 0, read);
                    }
                    fos.flush();
                }
            }
            if (out.isFile()) {
                markDexFileReadOnly(out);
            }
            return out.isFile() ? out.getAbsolutePath() : null;
        } catch (Throwable throwable) {
            HookEntry.diag("extract personalization apk failed", throwable);
            return null;
        }
    }

    private static void markDexFileReadOnly(File file) {
        try {
            file.setReadable(true, false);
            file.setWritable(false, false);
            HookEntry.diag("extract personalization apk readonly="
                    + (!file.canWrite()) + " path=" + file.getAbsolutePath());
        } catch (Throwable throwable) {
            HookEntry.diag("extract personalization apk chmod readonly failed", throwable);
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
                    + " brand_color_direct=" + prefs.getBoolean("brand_color_direct", false)
                    + " logo_enabled=" + prefs.getBoolean("logo_enabled", false));
        } catch (Throwable throwable) {
            HookEntry.diag("personalization prefs " + stage + " read failed package=" + packageName, throwable);
        }
    }

    static void clearReferenceSnapshot() {
        ClassLoader loader = referenceLoader;
        if (loader == null && hook != null) {
            loader = hook.getClass().getClassLoader();
        }
        if (loader == null) {
            return;
        }
        try {
            Class<?> configClass = Class.forName("miuiime.if1", true, loader);
            java.lang.reflect.Field snapshotField = configClass.getDeclaredField("d");
            snapshotField.setAccessible(true);
            snapshotField.set(null, null);
        } catch (Throwable throwable) {
            HookEntry.diag("personalization clear snapshot failed", throwable);
        }
    }

    private static File resolveWritableDir(XC_LoadPackage.LoadPackageParam lpparam) {
        String dataDir = lpparam.appInfo == null ? null : lpparam.appInfo.dataDir;
        if (dataDir != null && dataDir.length() > 0) {
            File dir = new File(new File(dataDir, "cache"), "wetyper_personalization");
            if (dir.exists() || dir.mkdirs()) {
                return dir;
            }
        }
        File system = new File("/data/system/wetyper_personalization");
        if (system.exists() || system.mkdirs()) {
            return system;
        }
        File tmp = new File("/data/local/tmp/wetyper_personalization");
        if (tmp.exists() || tmp.mkdirs()) {
            return tmp;
        }
        return null;
    }
}
