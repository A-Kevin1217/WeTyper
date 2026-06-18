package com.kevcore.wetyper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import dalvik.system.DexClassLoader;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

final class PersonalizationDelegate {
    private static final String ASSET_NAME = "assets/personalization_1_26.apk";
    private static final String REF_HOOK_CLASS = "com.xposed.wetypehook.MainHook";
    private static final Object LOCK = new Object();

    private static String modulePath;
    private static IXposedHookZygoteInit.StartupParam startupParam;
    private static Object hook;
    private static Method handleLoadPackage;
    private static boolean zygoteCalled;

    private PersonalizationDelegate() {
    }

    static void initZygote(IXposedHookZygoteInit.StartupParam param) {
        startupParam = param;
        modulePath = param == null ? null : param.modulePath;
    }

    static void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (lpparam == null) {
            return;
        }
        if (!ActionConfig.TARGET_PACKAGE.equals(lpparam.packageName) && !"android".equals(lpparam.packageName)) {
            return;
        }
        try {
            Object delegate = ensureHook(lpparam);
            if (delegate != null && handleLoadPackage != null) {
                handleLoadPackage.invoke(delegate, lpparam);
            }
        } catch (Throwable throwable) {
            HookEntry.log("personalization delegate failed", throwable);
        }
    }

    private static Object ensureHook(XC_LoadPackage.LoadPackageParam lpparam) throws Exception {
        synchronized (LOCK) {
            if (hook != null) {
                return hook;
            }
            String extractedApk = extractReferenceApk(lpparam);
            if (extractedApk == null) {
                return null;
            }
            File optimizedDir = new File(new File(extractedApk).getParentFile(), "opt");
            if (!optimizedDir.exists()) {
                optimizedDir.mkdirs();
            }
            DexClassLoader loader = new DexClassLoader(
                    extractedApk,
                    optimizedDir.getAbsolutePath(),
                    null,
                    PersonalizationDelegate.class.getClassLoader());
            Class<?> clazz = loader.loadClass(REF_HOOK_CLASS);
            Object instance = clazz.getDeclaredConstructor().newInstance();
            callInitZygote(instance, clazz, extractedApk);
            handleLoadPackage = clazz.getMethod("handleLoadPackage", XC_LoadPackage.LoadPackageParam.class);
            hook = instance;
            return hook;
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
                } finally {
                    param.modulePath = original;
                }
            }
        } catch (Throwable throwable) {
            try {
                Method field = clazz.getDeclaredMethod("initZygote", IXposedHookZygoteInit.StartupParam.class);
                field.setAccessible(true);
                field.invoke(instance, startupParam);
            } catch (Throwable ignored) {
                HookEntry.log("personalization initZygote skipped", throwable);
            }
        }
    }

    private static String extractReferenceApk(XC_LoadPackage.LoadPackageParam lpparam) {
        if (modulePath == null || modulePath.length() == 0) {
            return null;
        }
        File baseDir = resolveWritableDir(lpparam);
        if (baseDir == null) {
            return null;
        }
        File out = new File(baseDir, "personalization_1_26.apk");
        try {
            long expectedSize;
            try (ZipFile zip = new ZipFile(modulePath)) {
                ZipEntry entry = zip.getEntry(ASSET_NAME);
                if (entry == null) {
                    return null;
                }
                expectedSize = entry.getSize();
                if (out.isFile() && out.length() == expectedSize && expectedSize > 0) {
                    return out.getAbsolutePath();
                }
                File parent = out.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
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
            return out.isFile() ? out.getAbsolutePath() : null;
        } catch (Throwable throwable) {
            HookEntry.log("extract personalization apk failed", throwable);
            return null;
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
