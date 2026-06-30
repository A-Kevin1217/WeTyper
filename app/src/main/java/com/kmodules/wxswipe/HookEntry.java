package com.kevcore.wetyper;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import dalvik.system.DexFile;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XCallback;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class HookEntry implements IXposedHookLoadPackage, IXposedHookZygoteInit {
    private static final String TARGET_PACKAGE = "com.tencent.wetype";
    private static final String TARGET_SERVICE = "com.tencent.wetype.plugin.hld.WxHldService";
    private static final String QWERTY_BASE = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.b";
    private static final String T9_BASE = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.c";
    private static final String KEY_CLASS = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.j";
    private static final String EVENT_EXTRA_CLASS = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.p";
    private static final String T9_ARG_CLASS = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.c$a";
    private static final String FLOAT_VIEW_CLASS = "com.tencent.wetype.plugin.hld.floatview.q";
    private static final String ACTIVATION_PREFS_NAME = "wetyper_activation";
    private static final String KEY_ACTIVATED = "is_activated";
    private static final boolean DEBUG = false;
    private static final Map<View, TouchState> TOUCH_STATES = Collections.synchronizedMap(new WeakHashMap<View, TouchState>());
    private static final Set<View> CANCELING_TOUCH_VIEWS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<View, Boolean>()));
    private static final Set<String> HOOKED_METHODS = Collections.synchronizedSet(new HashSet<String>());
    private static volatile InputMethodService imeService;
    private static volatile boolean exactHookInstalled;
    private static volatile long lastExactActionTimeMs;
    private static volatile String lastExactActionKey;
    private static volatile BroadcastReceiver reloadReceiver;
    private static volatile boolean candidateColorHookInstalled;
    private static volatile boolean candidateTextDrawHookInstalled;
    private static XSharedPreferences activationPrefs;
    private static long lastActivationReloadMs;
    private static Paint keyLabelPaint;

    @Override
    public void initZygote(StartupParam startupParam) {
        PersonalizationDelegate.initZygote(startupParam);
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if ("android".equals(lpparam.packageName)) {
            PersonalizationDelegate.handleLoadPackage(lpparam);
            return;
        }
        if (!TARGET_PACKAGE.equals(lpparam.packageName)) {
            return;
        }
        log("loaded " + lpparam.packageName);
        PersonalizationDelegate.handleLoadPackage(lpparam);
        ClassCatalog catalog = ClassCatalog.from(
                lpparam.appInfo == null ? null : lpparam.appInfo.sourceDir,
                lpparam.appInfo == null ? null : lpparam.appInfo.splitSourceDirs,
                lpparam.classLoader);
        hookApplicationAttach(lpparam);
        hookImeService(lpparam.classLoader, catalog);
        hookExactKeyboardMethods(lpparam.classLoader, catalog);
        hookHotUpdateBlockers(lpparam.classLoader);
        hookCandidateColorResources();
        hookCandidateTextColorMethods(lpparam.classLoader);
        hookCandidateCanvasTextDrawing();
        hookCandidateBackgroundAlpha(lpparam.classLoader);
        hookCandidatePinyinLeftMargin(lpparam.classLoader);
        hookKeyLabelDrawing(lpparam.classLoader, catalog);
        hookKeyboardTouch();
    }
    
    /**
     * 检查模块是否已激活
     * 从模块自己的 XSharedPreferences 读取激活状态。
     */
    private static boolean isModuleActivated() {
        try {
            if (ActionConfig.hasDirectHookConfig()) {
                return ActionConfig.getBooleanForHook(ActionConfig.KEY_MODULE_ACTIVATED, false);
            }
            ensureActivationPrefs();
            if (activationPrefs != null) {
                long now = System.currentTimeMillis();
                if (now - lastActivationReloadMs > 1200L) {
                    activationPrefs.reload();
                    lastActivationReloadMs = now;
                }
                return activationPrefs.getBoolean(KEY_ACTIVATED, false);
            }
        } catch (Throwable e) {
            log("check activation failed", e);
            activationPrefs = null;
        }
        return isActivatedFromSystemProperty();
    }

    private static void ensureActivationPrefs() {
        if (activationPrefs != null) {
            return;
        }
        try {
            activationPrefs = new XSharedPreferences(ActionConfig.MODULE_PACKAGE, ACTIVATION_PREFS_NAME);
            activationPrefs.makeWorldReadable();
            lastActivationReloadMs = 0L;
        } catch (Throwable e) {
            activationPrefs = null;
        }
    }
    
    /**
     * 从系统属性检查激活状态（备用方案）
     */
    private static boolean isActivatedFromSystemProperty() {
        try {
            // 尝试读取系统属性
            Class<?> SystemProperties = XposedHelpers.findClass("android.os.SystemProperties", null);
            String value = (String) XposedHelpers.callStaticMethod(SystemProperties, "get", 
                "persist.wetyper.activated", "false");
            return "true".equals(value);
        } catch (Throwable e) {
            log("read system property failed", e);
            return false;
        }
    }

    static void log(String message) {
        if (DEBUG) {
            XposedBridge.log("WxSwipeActions: " + message);
        }
    }

    static void diag(String message) {
        XposedBridge.log("WeTyperDiag: " + message);
    }

    static void diag(String message, Throwable throwable) {
        XposedBridge.log("WeTyperDiag: " + message + " throwable=" + throwable);
    }

    private static void hookExactKeyboardMethods(ClassLoader classLoader, ClassCatalog catalog) {
        // Keep the keyboard startup path conservative. Broad selfdraw method hooks can
        // interfere with IME initialization on some WeChat Keyboard builds.
        exactHookInstalled = false;
    }

    private static void hookApplicationAttach(final XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args != null && param.args.length > 0 && param.args[0] instanceof Context) {
                        ActionConfig.bindHookContext((Context) param.args[0]);
                        PersonalizationDelegate.handleLoadPackage(lpparam);
                        sendActivationHeartbeat((Context) param.args[0], "application attached");
                    }
                }
            });
        } catch (Throwable throwable) {
            log("hook Application.attach failed", throwable);
        }
    }

    private static int hookDynamicKeyboardMethods(ClassLoader classLoader, ClassCatalog catalog) {
        int count = 0;
        List<String> names = new ArrayList<>();
        names.add(QWERTY_BASE);
        names.add(T9_BASE);
        names.addAll(catalog.byPrefix("com.tencent.wetype.plugin.hld.keyboard.selfdraw."));
        for (String name : names) {
            if (name.contains("$")) {
                continue;
            }
            Class<?> clazz = findClassSafe(name, classLoader);
            if (clazz == null || clazz.isInterface()) {
                continue;
            }
            for (Method method : clazz.getDeclaredMethods()) {
                if (method.getReturnType() != Boolean.TYPE) {
                    continue;
                }
                Class<?>[] params = method.getParameterTypes();
                if (hasMotionEventParam(params)) {
                    if (hookMethodOnce(method, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            MotionEvent event = findMotionEventArg(param.args);
                            Object key = findKeyArg(param.args);
                            if (key != null && (handleExactQwertyMove(param.thisObject, key, event)
                                    || handleExactQwerty(param.thisObject, key, event))) {
                                param.setResult(true);
                            }
                        }
                    })) {
                        count++;
                        log("dynamic motion keyboard hook installed: " + method);
                    }
                } else if (params.length == 1) {
                    if (hookMethodOnce(method, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (handleDynamicT9LikeMove(param.thisObject, param.args[0])
                                    || handleDynamicT9Like(param.thisObject, param.args[0])) {
                                param.setResult(true);
                            }
                        }
                    })) {
                        count++;
                        log("dynamic t9-like keyboard hook installed: " + method);
                    }
                }
            }
        }
        return count;
    }

    private static boolean handleExactQwerty(Object keyboard, Object key, MotionEvent event) {
        pollConfigVersion();
        if (event == null) {
            return false;
        }
        if (!isUp(event)) {
            return false;
        }
        String keyId = getKeyId(key);
        int currentY = Math.round(event.getY(event.getActionIndex()));
        return handleExactSwipe(keyboard, key, event, keyId, currentY);
    }

    private static boolean handleExactQwertyMove(Object keyboard, Object key, MotionEvent event) {
        if (event == null || event.getActionMasked() != MotionEvent.ACTION_MOVE) {
            return false;
        }
        String keyId = getKeyId(key);
        int currentY = Math.round(event.getY(event.getActionIndex()));
        return handleExactDownMove(keyboard, key, keyId, currentY);
    }

    private static boolean handleDynamicT9Like(Object keyboard, Object t9Arg) {
        pollConfigVersion();
        Object key = getT9LikeKey(t9Arg);
        String keyId = getKeyId(key);
        Object currentY = getT9LikeCurrentY(t9Arg);
        if (!(currentY instanceof Integer)) {
            return false;
        }
        MotionEvent event = getT9LikeMotionEvent(t9Arg);
        return handleExactSwipe(keyboard, key, event, keyId, (Integer) currentY);
    }

    private static boolean handleDynamicT9LikeMove(Object keyboard, Object t9Arg) {
        MotionEvent event = getT9LikeMotionEvent(t9Arg);
        if (event == null) {
            return false;
        }
        if (event.getActionMasked() != MotionEvent.ACTION_MOVE) {
            return false;
        }
        Object key = getT9LikeKey(t9Arg);
        String keyId = getKeyId(key);
        Object currentY = getT9LikeCurrentY(t9Arg);
        if (!(currentY instanceof Integer)) {
            return false;
        }
        return handleExactDownMove(keyboard, key, keyId, (Integer) currentY);
    }

    private static boolean handleExactDownMove(Object keyboard, Object key, String keyId, int currentY) {
        if (!isModuleActivated()) {
            return false;
        }
        if (keyId == null) {
            return false;
        }
        String action = ActionConfig.getActionForHook(normalizeKeyId(keyId));
        if ("none".equals(action)) {
            return false;
        }
        Object last = getLastKeyOperation(keyboard);
        if (last == null) {
            return false;
        }
        Object startY = getStartY(last);
        if (!(startY instanceof Integer)) {
            return false;
        }
        int distance = swipeDistance(keyId, currentY, (Integer) startY);
        if (distance < 16) {
            return false;
        }
        dismissKeyPopup(key);
        return distance >= Math.max(40, ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_THRESHOLD_DP,
                ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP) - 10);
    }

    private static boolean handleExactSwipe(Object keyboard, Object key, MotionEvent event, String keyId, int currentY) {
        if (!isModuleActivated()) {
            return false;
        }
        if (keyId == null) {
            return false;
        }
        Object last = getLastKeyOperation(keyboard);
        if (last == null) {
            return false;
        }
        Object startY = getStartY(last);
        if (!(startY instanceof Integer)) {
            return false;
        }
        int distance = swipeDistance(keyId, currentY, (Integer) startY);
        if (distance < ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_THRESHOLD_DP,
                ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP)) {
            return false;
        }
        String normalizedKeyId = normalizeKeyId(keyId);
        dismissKeyPopup(key);
        if (isDuplicateExactAction(normalizedKeyId)) {
            return true;
        }
        String action = ActionConfig.getActionForHook(normalizedKeyId);
        if ("none".equals(action)) {
            return false;
        }
        try {
            XposedHelpers.callMethod(last, "r", true);
        } catch (Throwable ignored) {
        }
        boolean done = executeSwipeAction(action, keyboard);
        if (done) {
            lastExactActionKey = normalizedKeyId;
            lastExactActionTimeMs = System.currentTimeMillis();
        }
        return done;
    }

    private static void dismissKeyPopup(Object key) {
        try {
            XposedHelpers.callMethod(key, "u0", false);
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.callMethod(key, "B1", false);
        } catch (Throwable ignored) {
        }
        try {
            Object keyView = XposedHelpers.callMethod(key, "B");
            Class<?> floatViewClass = XposedHelpers.findClass(FLOAT_VIEW_CLASS, key.getClass().getClassLoader());
            Object instance = XposedHelpers.getStaticObjectField(floatViewClass, "a");
            XposedHelpers.callMethod(instance, "A", 50L, keyView);
            XposedHelpers.callStaticMethod(floatViewClass, "B", instance, 50L, null, 2, null);
        } catch (Throwable ignored) {
        }
    }

    private static boolean isDuplicateExactAction(String keyId) {
        long now = System.currentTimeMillis();
        return keyId != null
                && keyId.equals(lastExactActionKey)
                && now - lastExactActionTimeMs < 350L;
    }

    private static String callString(Object receiver, String methodName) {
        if (receiver == null) {
            return null;
        }
        Object value = XposedHelpers.callMethod(receiver, methodName);
        return value instanceof String ? (String) value : null;
    }

    private static String getKeyId(Object key) {
        String value = callStringSafe(key, "K");
        if (isKeyId(value)) {
            return value;
        }
        if (key == null) {
            return null;
        }
        for (Method method : key.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0 && method.getReturnType() == String.class) {
                try {
                    value = (String) method.invoke(key);
                    if (isKeyId(value)) {
                        return value;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return value;
    }

    private static boolean isKeyId(String value) {
        return value != null && value.startsWith("S") && value.contains("_key_");
    }

    private static String callStringSafe(Object receiver, String methodName) {
        try {
            return callString(receiver, methodName);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object getLastKeyOperation(Object keyboard) {
        try {
            return XposedHelpers.callMethod(keyboard, "getLastKeyOperation");
        } catch (Throwable ignored) {
        }
        if (keyboard == null) {
            return null;
        }
        for (Method method : keyboard.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && !method.getReturnType().isPrimitive()
                    && method.getReturnType() != String.class
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    Object value = method.invoke(keyboard);
                    if (getStartY(value) instanceof Integer) {
                        return value;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static Object getStartY(Object lastOperation) {
        try {
            return XposedHelpers.callMethod(lastOperation, "m");
        } catch (Throwable ignored) {
        }
        if (lastOperation == null) {
            return null;
        }
        for (Method method : lastOperation.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && (method.getReturnType() == Integer.TYPE || method.getReturnType() == Integer.class)
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    Object value = method.invoke(lastOperation);
                    if (value instanceof Integer) {
                        int y = (Integer) value;
                        if (y > -200 && y < 4000) {
                            return value;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static String normalizeKeyId(String keyId) {
        if (keyId != null && keyId.startsWith("S3_")) {
            return keyId.replace("S3_", "S2_");
        }
        return keyId;
    }

    private static int swipeDistance(String keyId, int currentY, int startY) {
        return Math.round(swipeDistance(keyId, (float) currentY, (float) startY));
    }

    private static float swipeDistance(String keyId, float currentY, float startY) {
        float distance = currentY - startY;
        if (distance >= 0f) {
            return distance;
        }
        return supportsUpSwipe(keyId) ? -distance : distance;
    }

    private static boolean supportsUpSwipe(String keyId) {
        String normalized = normalizeKeyId(keyId);
        if (normalized == null) {
            return false;
        }
        return "space".equals(normalized)
                || "dot".equals(normalized)
                || normalized.contains("emoji")
                || normalized.contains("symbol")
                || normalized.contains("number")
                || normalized.contains("clipboard")
                || normalized.contains("setting")
                || normalized.contains("enter")
                || normalized.contains("delete")
                || (!normalized.startsWith("S1_") && !normalized.startsWith("S2_"));
    }

    private static void hookCandidateColorResources() {
        if (candidateColorHookInstalled) {
            return;
        }
        candidateColorHookInstalled = true;
        try {
            XposedHelpers.findAndHookMethod(Resources.class, "getColor", int.class, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Integer color = candidateColorForResource((Resources) param.thisObject, (Integer) param.args[0]);
                    if (color != null) {
                        param.setResult(color);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Resources.class, "getColor", int.class, Resources.Theme.class, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Integer color = candidateColorForResource((Resources) param.thisObject, (Integer) param.args[0]);
                    if (color != null) {
                        param.setResult(color);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Resources.class, "getColorStateList", int.class, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Integer color = candidateColorForResource((Resources) param.thisObject, (Integer) param.args[0]);
                    if (color != null) {
                        param.setResult(ColorStateList.valueOf(color));
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Resources.class, "getColorStateList", int.class, Resources.Theme.class, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Integer color = candidateColorForResource((Resources) param.thisObject, (Integer) param.args[0]);
                    if (color != null) {
                        param.setResult(ColorStateList.valueOf(color));
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(Resources.class, "getValue", int.class, android.util.TypedValue.class, boolean.class, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Integer color = candidateColorForResource((Resources) param.thisObject, (Integer) param.args[0]);
                    if (color != null && param.args[1] instanceof android.util.TypedValue) {
                        applyColorTypedValue((android.util.TypedValue) param.args[1], color);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(TypedArray.class, "getColor", int.class, int.class, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    int resourceId = ((TypedArray) param.thisObject).getResourceId((Integer) param.args[0], 0);
                    Resources resources = ((TypedArray) param.thisObject).getResources();
                    Integer color = candidateColorForResource(resources, resourceId);
                    if (color != null) {
                        param.setResult(color);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
        try {
            XposedHelpers.findAndHookMethod(TypedArray.class, "getColorStateList", int.class, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    int resourceId = ((TypedArray) param.thisObject).getResourceId((Integer) param.args[0], 0);
                    Resources resources = ((TypedArray) param.thisObject).getResources();
                    Integer color = candidateColorForResource(resources, resourceId);
                    if (color != null) {
                        param.setResult(ColorStateList.valueOf(color));
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private static Integer candidateColorForResource(Resources resources, int resourceId) {
        try {
            if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                    ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)) {
                return null;
            }
            if (resources == null || resourceId == 0 || !TARGET_PACKAGE.equals(resources.getResourcePackageName(resourceId))) {
                return null;
            }
            String name = resources.getResourceEntryName(resourceId);
            if (!isCandidateAccentColorName(name)) {
                return null;
            }
            boolean dark = (resources.getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
            return ActionConfig.getIntForHook(
                    dark ? ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK : ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT,
                    dark ? ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK : ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isCandidateAccentColorName(String name) {
        if (name == null) {
            return false;
        }
        String normalized = name.toLowerCase(Locale.ROOT);
        return normalized.contains("candidate")
                && normalized.contains("select")
                && (normalized.contains("content") || normalized.contains("syllable") || normalized.contains("skin"));
    }

    private static void applyColorTypedValue(android.util.TypedValue typedValue, int color) {
        typedValue.type = Color.alpha(color) == 255
                ? android.util.TypedValue.TYPE_INT_COLOR_RGB8
                : android.util.TypedValue.TYPE_INT_COLOR_ARGB8;
        typedValue.data = color;
        typedValue.assetCookie = 0;
        typedValue.resourceId = 0;
        typedValue.string = null;
    }

    private static void hookHotUpdateBlockers(ClassLoader classLoader) {
        try {
            Class<?> rfixClass = findClassSafe("com.tencent.rfix.lib.RFix", classLoader);
            if (rfixClass != null) {
                Method method = rfixClass.getMethod("requestConfig");
                hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_DISABLE_HOT_UPDATE,
                                ActionConfig.DEFAULT_UI_DISABLE_HOT_UPDATE)) {
                            param.setResult(null);
                        }
                    }
                });
            }
        } catch (Throwable throwable) {
            log("hook RFix.requestConfig failed", throwable);
        }
        try {
            Class<?> tinkerClass = findClassSafe("com.tencent.tinker.lib.service.TinkerPatchService", classLoader);
            if (tinkerClass != null) {
                for (Method method : tinkerClass.getDeclaredMethods()) {
                    if ("runPatchService".equals(method.getName())) {
                        hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                if (ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_DISABLE_HOT_UPDATE,
                                        ActionConfig.DEFAULT_UI_DISABLE_HOT_UPDATE)) {
                                    param.setResult(null);
                                }
                            }
                        });
                    }
                }
            }
        } catch (Throwable throwable) {
            log("hook TinkerPatchService.runPatchService failed", throwable);
        }
    }

    private static void hookCandidateTextColorMethods(ClassLoader classLoader) {
        Class<?> companion = findClassSafe("com.tencent.wetype.plugin.hld.candidate.b$a", classLoader);
        if (companion == null) {
            return;
        }
        for (Method method : companion.getDeclaredMethods()) {
            Class<?>[] params = method.getParameterTypes();
            if ("s".equals(method.getName())
                    && params.length == 1
                    && params[0] == Integer.TYPE
                    && method.getReturnType() == Integer.TYPE
                    && hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Integer color = configuredCandidateColor();
                    if (color != null) {
                        param.setResult(color);
                    }
                }
            })) {
                log("candidate text color hook installed: " + method);
            }
        }
    }

    private static void hookCandidateCanvasTextDrawing() {
        if (candidateTextDrawHookInstalled) {
            return;
        }
        candidateTextDrawHookInstalled = true;
        for (Method method : Canvas.class.getDeclaredMethods()) {
            if (!isCanvasTextDrawMethod(method)) {
                continue;
            }
            hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Integer color = configuredCandidateColor();
                    if (color == null || !isCandidateDrawingStack()) {
                        return;
                    }
                    Paint paint = findPaintArg(param.args);
                    if (paint == null) {
                        return;
                    }
                    param.setObjectExtra("wetyper_original_text_color", paint.getColor());
                    paint.setColor(color);
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object original = param.getObjectExtra("wetyper_original_text_color");
                    Paint paint = findPaintArg(param.args);
                    if (paint != null && original instanceof Integer) {
                        paint.setColor((Integer) original);
                    }
                }
            });
        }
    }

    private static boolean isCanvasTextDrawMethod(Method method) {
        String name = method.getName();
        if (!("drawText".equals(name) || "drawTextRun".equals(name))) {
            return false;
        }
        Class<?>[] params = method.getParameterTypes();
        return params.length > 0 && params[params.length - 1] == Paint.class;
    }

    private static Paint findPaintArg(Object[] args) {
        if (args == null) {
            return null;
        }
        for (int i = args.length - 1; i >= 0; i--) {
            if (args[i] instanceof Paint) {
                return (Paint) args[i];
            }
        }
        return null;
    }

    private static boolean isCandidateDrawingStack() {
        try {
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            for (StackTraceElement element : stack) {
                String name = element.getClassName();
                if (name != null && name.startsWith("com.tencent.wetype.plugin.hld.candidate.")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void hookCandidateBackgroundAlpha(ClassLoader classLoader) {
        Class<?> candidateView = findClassSafe("com.tencent.wetype.plugin.hld.candidate.selfdraw.selfview.d", classLoader);
        if (candidateView == null) {
            return;
        }
        for (Method method : candidateView.getDeclaredMethods()) {
            if ("g".equals(method.getName())
                    && method.getParameterTypes().length == 0
                    && method.getReturnType() == Integer.TYPE
                    && hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Integer alpha = configuredCandidateBackgroundAlpha();
                    Object result = param.getResult();
                    Integer color = result instanceof Integer ? (Integer) result : null;
                    if (alpha != null && color != null && Color.alpha(color) != 0) {
                        param.setResult(Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)));
                    }
                }
            })) {
                log("candidate background alpha hook installed: " + method);
            }
        }
    }

    private static void hookCandidatePinyinLeftMargin(ClassLoader classLoader) {
        Class<?> pinyinUpdater = findClassSafe("com.tencent.wetype.plugin.hld.candidate.ImeCandidateView$d2", classLoader);
        if (pinyinUpdater == null) {
            return;
        }
        try {
            Method method = pinyinUpdater.getMethod("invoke");
            if (hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object result = param.getResult();
                    if (result instanceof View) {
                        applyCandidatePinyinLeftMargin((View) result);
                    }
                }
            })) {
                log("candidate pinyin left margin hook installed: " + method);
            }
        } catch (Throwable throwable) {
            log("hook candidate pinyin left margin failed", throwable);
        }
    }

    private static Integer configuredCandidateColor() {
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)) {
            return null;
        }
        boolean dark = false;
        try {
            Resources resources = imeService == null ? Resources.getSystem() : imeService.getResources();
            dark = (resources.getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable ignored) {
        }
        return ActionConfig.getIntForHook(
                dark ? ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK : ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT,
                dark ? ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_DARK : ActionConfig.DEFAULT_UI_CANDIDATE_COLOR_LIGHT);
    }

    private static Integer configuredCandidateBackgroundAlpha() {
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)) {
            return null;
        }
        return Math.max(0, Math.min(255, ActionConfig.getIntForHook(ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA,
                ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA)));
    }

    private static void applyCandidatePinyinLeftMargin(View view) {
        if (view == null || !ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)) {
            return;
        }
        int margin = ActionConfig.getIntForHook(ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN,
                ActionConfig.DEFAULT_UI_CANDIDATE_PINYIN_LEFT_MARGIN);
        try {
            margin = Math.round(margin * view.getResources().getDisplayMetrics().density);
        } catch (Throwable ignored) {
        }
        try {
            if (view.getPaddingStart() != margin) {
                view.setPaddingRelative(margin, view.getPaddingTop(), view.getPaddingEnd(), view.getPaddingBottom());
                view.requestLayout();
            }
        } catch (Throwable ignored) {
        }
    }

    static void log(String message, Throwable throwable) {
        if (DEBUG) {
            XposedBridge.log("WxSwipeActions: " + message + "\n" + throwable);
        }
    }

    private static void hookKeyLabelDrawing(ClassLoader classLoader, ClassCatalog catalog) {
        String prefix = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.";
        List<String> names = new ArrayList<>();
        for (char name = 'b'; name <= 'l'; name++) {
            if (name != 'c') {
                names.add(prefix + name);
            }
        }
        names.addAll(catalog.byPrefix(prefix));
        for (String name : names) {
            Class<?> drawClass = findClassSafe(name, classLoader);
            if (drawClass == null) {
                continue;
            }
            for (Method method : drawClass.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (method.getReturnType() == Void.TYPE
                        && params.length == 2
                        && params[0] == Canvas.class
                        && params[1] != Canvas.class) {
                    if (hookMethodOnce(method, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            drawConfiguredKeyLabel((Canvas) param.args[0], param.args[1]);
                        }
                    })) {
                        log("dynamic draw label hook installed: " + method);
                    }
                }
            }
        }
    }

    private static void drawConfiguredKeyLabel(Canvas canvas, Object key) {
        if (canvas == null || key == null) {
            return;
        }
        if (!isModuleActivated()) {
            return;
        }
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_SWIPE_LABEL_ENABLED,
                ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED)) {
            return;
        }
        String keyId = getKeyId(key);
        String action = ActionConfig.getActionForHook(normalizeKeyId(keyId));
        if ("none".equals(action)) {
            return;
        }
        String label = ActionConfig.labelForAction(action);
        if (label == null || label.length() == 0) {
            return;
        }
        Object rectObject = getKeyRect(key);
        if (!(rectObject instanceof Rect)) {
            return;
        }
        Rect rect = (Rect) rectObject;
        if (rect.width() <= 0 || rect.height() <= 0) {
            return;
        }
        Paint paint = keyLabelPaint;
        if (paint == null) {
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextAlign(Paint.Align.CENTER);
            keyLabelPaint = paint;
        }
        int textColor = keyLabelColor(key);
        paint.setColor(textColor);
        float scaledDensity = 1f;
        try {
            if (imeService != null) {
                scaledDensity = imeService.getResources().getDisplayMetrics().scaledDensity;
            }
        } catch (Throwable ignored) {
        }
        float configuredTextSize = configuredLabelTextSize(normalizeKeyId(keyId)) * scaledDensity;
        float minTextSize = 1f * scaledDensity;
        float textSize = Math.max(minTextSize, Math.min(configuredTextSize, rect.height() * 0.42f));
        paint.setTextSize(textSize);
        while (paint.measureText(label) > rect.width() * 0.82f && textSize > minTextSize) {
            textSize = Math.max(minTextSize, textSize - scaledDensity);
            paint.setTextSize(textSize);
        }
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float x = rect.centerX() + ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_OFFSET_X,
                ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_X) * scaledDensity;
        float y = rect.top + rect.height() * 0.88f - (metrics.ascent + metrics.descent) / 2f;
        y = Math.min(y, rect.bottom - Math.max(1f, rect.height() * 0.03f) - metrics.descent);
        y += ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y,
                ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_Y) * scaledDensity;
        canvas.drawText(label, x, y, paint);
    }

    private static void hookImeService(ClassLoader classLoader, ClassCatalog catalog) {
        List<String> names = new ArrayList<>();
        names.add(TARGET_SERVICE);
        for (String name : catalog.byPrefix("com.tencent.wetype.")) {
            if (name.endsWith("Service") || name.contains("HldService") || name.contains("InputMethod")) {
                names.add(name);
            }
        }
        for (String name : names) {
            Class<?> serviceClass = findClassSafe(name, classLoader);
            if (serviceClass == null || !InputMethodService.class.isAssignableFrom(serviceClass)) {
                continue;
            }
            XC_MethodHook onCreateHook = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.thisObject instanceof InputMethodService) {
                        imeService = (InputMethodService) param.thisObject;
                        ActionConfig.bindHookContext(imeService);
                        registerReloadReceiver(imeService);
                        sendActivationHeartbeat(imeService, param.thisObject.getClass().getName() + ".onCreate");
                        log("captured ime service " + param.thisObject.getClass().getName());
                    }
                }
            };
            XC_MethodHook onDestroyHook = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (imeService == param.thisObject) {
                        unregisterReloadReceiver(imeService);
                        imeService = null;
                    }
                }
            };
            hookAllMethodsOnce(serviceClass, "onCreate", onCreateHook);
            hookAllMethodsOnce(serviceClass, "onDestroy", onDestroyHook);
        }
    }

    private static void registerReloadReceiver(final InputMethodService service) {
        if (reloadReceiver != null) {
            return;
        }
        try {
            reloadReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    String action = intent == null ? null : intent.getAction();
                    if (!ActionConfig.ACTION_RELOAD.equals(action)
                            && !ActionConfig.ACTION_RESTART_IME.equals(action)) {
                        return;
                    }
                    ActionConfig.forceReloadForHook();
                    boolean configSaved = ActionConfig.applyConfigExtras(service, intent);
                    boolean personalizationSaved = ActionConfig.applyPersonalizationExtras(service, intent);
                    ActionConfig.forceReloadForHook();
                    diag("reload receiver action=" + action
                            + " extras=" + (intent.getBundleExtra(ActionConfig.EXTRA_CONFIG_BUNDLE) != null)
                            + " personalizationExtras=" + (intent.getBundleExtra(ActionConfig.EXTRA_PERSONALIZATION_BUNDLE) != null)
                            + " configSaved=" + configSaved
                            + " personalizationSaved=" + personalizationSaved
                            + " appearanceEnabled=" + ActionConfig.getBooleanForHook(
                                    ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                                    ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED));
                    if (PersonalizationDelegate.shouldRunReferenceHook()) {
                        PersonalizationDelegate.reloadSettings();
                    } else {
                        PersonalizationDelegate.clearReferenceSnapshot();
                    }
                    invalidateImeWindow(service);
                    sendActivationHeartbeat(service, ActionConfig.ACTION_RESTART_IME.equals(action)
                            ? "config reloaded, restart requested"
                            : "config reloaded");
                    if (ActionConfig.ACTION_RESTART_IME.equals(action)) {
                        try {
                            service.requestHideSelf(0);
                        } catch (Throwable ignored) {
                        }
                        scheduleImeProcessRestart();
                    }
                }
            };
            IntentFilter filter = new IntentFilter();
            filter.addAction(ActionConfig.ACTION_RELOAD);
            filter.addAction(ActionConfig.ACTION_RESTART_IME);
            if (Build.VERSION.SDK_INT >= 33) {
                service.registerReceiver(reloadReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                service.registerReceiver(reloadReceiver, filter);
            }
        } catch (Throwable throwable) {
            reloadReceiver = null;
            log("register reload receiver failed", throwable);
        }
    }

    private static void scheduleImeProcessRestart() {
        try {
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    android.os.Process.killProcess(android.os.Process.myPid());
                }
            }, 180L);
        } catch (Throwable ignored) {
        }
    }

    private static void sendActivationHeartbeat(Context context, String stage) {
        try {
            Intent intent = new Intent(ActionConfig.ACTION_HOOK_ACTIVE);
            intent.setPackage(ActionConfig.MODULE_PACKAGE);
            intent.putExtra(ActionConfig.KEY_LAST_ACTIVE_TIME, System.currentTimeMillis());
            intent.putExtra(ActionConfig.KEY_LAST_ACTIVE_PACKAGE, TARGET_PACKAGE);
            intent.putExtra(ActionConfig.KEY_LAST_ACTIVE_STAGE, stage);
            context.sendBroadcast(intent);
            Intent fallback = new Intent(intent);
            fallback.setPackage(null);
            context.sendBroadcast(fallback);
        } catch (Throwable throwable) {
            log("send activation heartbeat failed", throwable);
        }
    }

    private static void unregisterReloadReceiver(InputMethodService service) {
        BroadcastReceiver receiver = reloadReceiver;
        if (receiver == null || service == null) {
            return;
        }
        try {
            service.unregisterReceiver(receiver);
        } catch (Throwable ignored) {
        }
        reloadReceiver = null;
    }

    private static void invalidateImeWindow(InputMethodService service) {
        try {
            View decor = service.getWindow().getWindow().getDecorView();
            if (decor != null) {
                decor.invalidate();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void hookKeyboardTouch() {
        try {
            XposedHelpers.findAndHookMethod(View.class, "dispatchTouchEvent", MotionEvent.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    View view = (View) param.thisObject;
                    if (CANCELING_TOUCH_VIEWS.contains(view)) {
                        return;
                    }
                    if (exactHookInstalled || !isKeyboardView(view)) {
                        return;
                    }
                    MotionEvent event = (MotionEvent) param.args[0];
                    int action = event.getActionMasked();
                    if (action == MotionEvent.ACTION_DOWN
                            || action == MotionEvent.ACTION_UP
                            || action == MotionEvent.ACTION_POINTER_UP) {
                        pollConfigVersion();
                    }
                    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
                        int pointerId = event.getPointerId(event.getActionIndex());
                        if (handleActionUpBeforeOriginal(view, event, pointerId)) {
                            param.setResult(true);
                        }
                    } else if (action == MotionEvent.ACTION_MOVE) {
                        if (handleActionMoveBeforeOriginal(view, event)) {
                            param.setResult(true);
                        }
                    } else if (action == MotionEvent.ACTION_CANCEL) {
                        TOUCH_STATES.remove(view);
                    }
                }

                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    View view = (View) param.thisObject;
                    if (exactHookInstalled || !isKeyboardView(view)) {
                        return;
                    }
                    MotionEvent event = (MotionEvent) param.args[0];
                    if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        TouchState state = new TouchState();
                        int pointerIndex = event.getActionIndex();
                        state.pointerId = event.getPointerId(pointerIndex);
                        state.startX = event.getX(pointerIndex);
                        state.startY = event.getY(pointerIndex);
                        state.keyId = LayoutKeyLocator.locate(view, state.startX, state.startY);
                        state.cancelSent = false;
                        TOUCH_STATES.put(view, state);
                        log("down " + view.getClass().getName() + " key=" + state.keyId);
                    }
                }
            });
        } catch (Throwable throwable) {
            log("hook View.dispatchTouchEvent failed", throwable);
        }
    }

    private static boolean handleActionMoveBeforeOriginal(View view, MotionEvent event) {
        if (!isModuleActivated()) {
            return false;
        }
        TouchState state = TOUCH_STATES.get(view);
        if (state == null || state.cancelSent) {
            return state != null && state.cancelSent;
        }
        int pointerIndex = event.findPointerIndex(state.pointerId);
        if (pointerIndex < 0) {
            return false;
        }
        String keyId = state.keyId;
        if (keyId == null) {
            keyId = LayoutKeyLocator.locate(view, state.startX, state.startY);
            state.keyId = keyId;
        }
        float distance = swipeDistance(keyId, event.getY(pointerIndex), state.startY);
        if (distance < dp(view, 16)) {
            return false;
        }
        String action = ActionConfig.getActionForHook(normalizeKeyId(keyId));
        if ("none".equals(action)) {
            return false;
        }
        dismissKeyPopup(findKeyboardKeyById(view, keyId));
        state.cancelSent = true;
        cancelKeyboardTouch(view, event);
        return true;
    }

    private static boolean handleActionUpBeforeOriginal(View view, MotionEvent event, int pointerId) {
        if (!isModuleActivated()) {
            return false;
        }
        pollConfigVersion();
        TouchState state = TOUCH_STATES.get(view);
        if (state == null) {
            return false;
        }
        if (state.pointerId != pointerId) {
            return false;
        }
        TOUCH_STATES.remove(view);
        int pointerIndex = event.findPointerIndex(state.pointerId);
        if (pointerIndex < 0) {
            pointerIndex = event.getActionIndex();
        }
        int configured = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_THRESHOLD_DP,
                ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP);
        int threshold = Math.max(dp(view, configured), Math.round(view.getHeight() * 0.12f));
        String keyId = state.keyId;
        if (keyId == null) {
            keyId = LayoutKeyLocator.locate(view, state.startX, state.startY);
        }
        if (swipeDistance(keyId, event.getY(pointerIndex), state.startY) < threshold) {
            return false;
        }
        String action = ActionConfig.getActionForHook(normalizeKeyId(keyId));
        if ("none".equals(action)) {
            log("swipe ignored key=" + keyId);
            return false;
        }
        dismissKeyPopup(findKeyboardKeyById(view, keyId));
        cancelKeyboardTouch(view, event);
        boolean done = executeSwipeAction(action, view);
        log("swipe key=" + keyId + " action=" + action + " done=" + done);
        return done;
    }

    private static void cancelKeyboardTouch(View view, MotionEvent source) {
        if (view == null) {
            return;
        }
        try {
            view.cancelLongPress();
        } catch (Throwable ignored) {
        }
        clearPressedState(view);
        if (source == null) {
            return;
        }
        MotionEvent cancel = null;
        try {
            cancel = MotionEvent.obtain(source);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            CANCELING_TOUCH_VIEWS.add(view);
            view.dispatchTouchEvent(cancel);
        } catch (Throwable throwable) {
            log("cancel keyboard touch failed", throwable);
        } finally {
            CANCELING_TOUCH_VIEWS.remove(view);
            if (cancel != null) {
                cancel.recycle();
            }
        }
    }

    private static void clearPressedState(View view) {
        if (view == null) {
            return;
        }
        try {
            view.setPressed(false);
        } catch (Throwable ignored) {
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                clearPressedState(group.getChildAt(i));
            }
        }
    }

    private static boolean executeSwipeAction(final String action, final Object keyboard) {
        if (!isModuleActivated()) {
            return false;
        }
        return ActionExecutor.execute(action, resolveImeService(keyboard));
    }

    private static InputMethodService resolveImeService(Object source) {
        InputMethodService service = imeService;
        if (service != null) {
            return service;
        }
        if (source instanceof View) {
            Context context = ((View) source).getContext();
            int depth = 0;
            while (context != null && depth++ < 10) {
                if (context instanceof InputMethodService) {
                    imeService = (InputMethodService) context;
                    ActionConfig.bindHookContext(context);
                    sendActivationHeartbeat(context, "ime service resolved from view");
                    return (InputMethodService) context;
                }
                try {
                    Method method = context.getClass().getMethod("getBaseContext");
                    Object base = method.invoke(context);
                    if (!(base instanceof Context) || base == context) {
                        break;
                    }
                    context = (Context) base;
                } catch (Throwable ignored) {
                    break;
                }
            }
        }
        return null;
    }

    private static Object findKeyboardKeyById(Object keyboard, String... keyIds) {
        if (keyboard == null || keyIds == null) {
            return null;
        }
        for (String keyId : keyIds) {
            Object key = callMethodSafe(keyboard, "s1", keyId, false);
            if (key != null) {
                return key;
            }
        }
        ClassLoader loader = keyboard.getClass().getClassLoader();
        Class<?> base = findClassSafe("com.tencent.wetype.plugin.hld.keyboard.selfdraw.n", loader);
        if (base != null) {
            for (String keyId : keyIds) {
                try {
                    Object key = XposedHelpers.callStaticMethod(base, "t1", keyboard, keyId, false, 2, null);
                    if (key != null) {
                        return key;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return findKeyboardKeyFromFields(keyboard, keyIds, new HashSet<Object>());
    }

    private static Object findKeyboardKeyFromFields(Object object, String[] keyIds, Set<Object> visited) {
        if (object == null || keyIds == null || visited == null || !visited.add(object) || visited.size() > 160) {
            return null;
        }
        if (object instanceof String
                || object instanceof Number
                || object instanceof Boolean
                || object instanceof Character
                || object.getClass().isEnum()) {
            return null;
        }
        String id = getKeyId(object);
        if (matchesAny(id, keyIds)) {
            return object;
        }
        Class<?> clazz = object.getClass();
        while (clazz != null) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(object);
                    Object found = findKeyboardKeyInValue(value, keyIds, visited);
                    if (found != null) {
                        return found;
                    }
                } catch (Throwable ignored) {
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    private static Object findKeyboardKeyInValue(Object value, String[] keyIds, Set<Object> visited) {
        if (value == null) {
            return null;
        }
        if (value instanceof Iterable) {
            for (Object item : (Iterable<?>) value) {
                Object found = findKeyboardKeyFromFields(item, keyIds, visited);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        if (value.getClass().isArray()) {
            int length = java.lang.reflect.Array.getLength(value);
            for (int i = 0; i < length; i++) {
                Object found = findKeyboardKeyFromFields(java.lang.reflect.Array.get(value, i), keyIds, visited);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        Package pkg = value.getClass().getPackage();
        if (pkg == null || !pkg.getName().startsWith("com.tencent.wetype")) {
            return null;
        }
        return findKeyboardKeyFromFields(value, keyIds, visited);
    }

    private static boolean matchesAny(String value, String[] targets) {
        if (value == null || targets == null) {
            return false;
        }
        for (String target : targets) {
            if (value.equals(target)) {
                return true;
            }
        }
        return false;
    }

    private static void pollConfigVersion() {
        if (ActionConfig.pollConfigVersionForHook()) {
            InputMethodService service = imeService;
            if (PersonalizationDelegate.shouldRunReferenceHook()) {
                PersonalizationDelegate.reloadSettings();
            } else {
                PersonalizationDelegate.clearReferenceSnapshot();
            }
            if (service != null) {
                invalidateImeWindow(service);
                sendActivationHeartbeat(service, "config version polled");
            }
        }
    }

    private static boolean isUp(MotionEvent event) {
        int action = event.getActionMasked();
        return action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP;
    }

    private static boolean isKeyboardView(View view) {
        String name = view.getClass().getName();
        if (name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.")
                && (name.contains("QwertyKeyboard")
                || name.contains("T9Keyboard")
                || name.endsWith(".S1ChineseT9Keyboard")
                || name.endsWith(".S2ChineseQwertyKeyboard")
                || name.endsWith(".S3EnglishQwertyKeyboard")
                || name.endsWith(".S7StrokeT9Keyboard")
                || name.endsWith(".S8DoublePinT9Keyboard")
                || name.endsWith(".S9DoublePinQwertyKeyboard")
                || name.endsWith(".S17WuBiQwertyKeyboard"))) {
            return true;
        }
        if (!TARGET_PACKAGE.equals(view.getContext().getPackageName())) {
            return false;
        }
        if (view instanceof ViewGroup && ((ViewGroup) view).getChildCount() > 10) {
            return true;
        }
        return name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.")
                && view.getWidth() > dp(view, 280)
                && view.getHeight() > dp(view, 120);
    }

    private static int dp(View view, int value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }

    private static boolean hasMotionEventParam(Class<?>[] params) {
        for (Class<?> param : params) {
            if (param == MotionEvent.class) {
                return true;
            }
        }
        return false;
    }

    private static MotionEvent findMotionEventArg(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof MotionEvent) {
                return (MotionEvent) arg;
            }
        }
        return null;
    }

    private static Object findKeyArg(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg != null && !(arg instanceof MotionEvent) && getKeyId(arg) != null) {
                return arg;
            }
        }
        return null;
    }

    private static Object getT9LikeKey(Object arg) {
        try {
            Object value = XposedHelpers.callMethod(arg, "a");
            if (getKeyId(value) != null) {
                return value;
            }
        } catch (Throwable ignored) {
        }
        if (arg == null) {
            return null;
        }
        for (Method method : arg.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && !method.getReturnType().isPrimitive()
                    && method.getReturnType() != String.class
                    && method.getReturnType() != MotionEvent.class
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    Object value = method.invoke(arg);
                    if (getKeyId(value) != null) {
                        return value;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static MotionEvent getT9LikeMotionEvent(Object arg) {
        try {
            Object value = XposedHelpers.callMethod(arg, "c");
            if (value instanceof MotionEvent) {
                return (MotionEvent) value;
            }
        } catch (Throwable ignored) {
        }
        if (arg == null) {
            return null;
        }
        for (Method method : arg.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && method.getReturnType() == MotionEvent.class
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    return (MotionEvent) method.invoke(arg);
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static Object getT9LikeCurrentY(Object arg) {
        try {
            return XposedHelpers.callMethod(arg, "f");
        } catch (Throwable ignored) {
        }
        if (arg == null) {
            return null;
        }
        for (Method method : arg.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && (method.getReturnType() == Integer.TYPE || method.getReturnType() == Integer.class)
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    Object value = method.invoke(arg);
                    if (value instanceof Integer) {
                        int y = (Integer) value;
                        if (y > -200 && y < 4000) {
                            return value;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static Object getKeyRect(Object key) {
        try {
            Object value = XposedHelpers.callMethod(key, "t");
            if (value instanceof Rect) {
                return value;
            }
        } catch (Throwable ignored) {
        }
        if (key == null) {
            return null;
        }
        for (Method method : key.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && method.getReturnType() == Rect.class
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    return method.invoke(key);
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static int keyLabelColor(Object key) {
        boolean night = false;
        try {
            Object view = XposedHelpers.callMethod(key, "B");
            if (view instanceof View) {
                int mode = ((View) view).getContext().getResources().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK;
                night = mode == Configuration.UI_MODE_NIGHT_YES;
            }
        } catch (Throwable ignored) {
        }
        if (!night) {
            try {
                int mode = Resources.getSystem().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK;
                night = mode == Configuration.UI_MODE_NIGHT_YES;
            } catch (Throwable ignored) {
            }
        }
        String configured = ActionConfig.getStringForHook(night
                        ? ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK
                        : ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT,
                night ? ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK
                        : ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT);
        try {
            return Color.parseColor(configured);
        } catch (Throwable ignored) {
        }
        return night ? Color.argb(230, 255, 255, 255) : Color.argb(210, 24, 28, 34);
    }

    private static int configuredLabelTextSize(String keyId) {
        String key = ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_SPECIAL;
        if (keyId != null && keyId.startsWith("S1_")) {
            key = ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_T9;
        } else if (keyId != null && keyId.startsWith("S2_")) {
            key = ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE_QWERTY;
        }
        int fallback = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE,
                ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE);
        return ActionConfig.getIntForHook(key, fallback);
    }

    private static Object callMethodSafe(Object receiver, String methodName, Object... args) {
        try {
            return XposedHelpers.callMethod(receiver, methodName, args);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean hasMethod(Class<?> clazz, String name, Class<?>... params) {
        try {
            clazz.getMethod(name, params);
            return true;
        } catch (Throwable ignored) {
        }
        try {
            clazz.getDeclaredMethod(name, params);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Method findNoArgMethodInHierarchy(Class<?> clazz, String name, Class<?> returnType) {
        Class<?> current = clazz;
        while (current != null) {
            try {
                Method method = current.getDeclaredMethod(name);
                if ((returnType == null || method.getReturnType() == returnType)
                        && method.getParameterTypes().length == 0) {
                    method.setAccessible(true);
                    return method;
                }
            } catch (Throwable ignored) {
            }
            current = current.getSuperclass();
        }
        try {
            Method method = clazz.getMethod(name);
            if ((returnType == null || method.getReturnType() == returnType)
                    && method.getParameterTypes().length == 0) {
                method.setAccessible(true);
                return method;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Class<?> findClassSafe(String name, ClassLoader classLoader) {
        if (name == null) {
            return null;
        }
        try {
            return XposedHelpers.findClass(name, classLoader);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean hookMethodOnce(Method method, XC_MethodHook hook) {
        String id = method.getDeclaringClass().getName() + "#" + method.toGenericString();
        if (!HOOKED_METHODS.add(id)) {
            return false;
        }
        try {
            method.setAccessible(true);
            XposedBridge.hookMethod(method, hook);
            return true;
        } catch (Throwable throwable) {
            HOOKED_METHODS.remove(id);
            log("hook method failed: " + method, throwable);
            return false;
        }
    }

    private static void hookAllMethodsOnce(Class<?> clazz, String methodName, XC_MethodHook hook) {
        String id = clazz.getName() + "#all#" + methodName;
        if (!HOOKED_METHODS.add(id)) {
            return;
        }
        try {
            XposedBridge.hookAllMethods(clazz, methodName, hook);
        } catch (Throwable throwable) {
            HOOKED_METHODS.remove(id);
            log("hook all methods failed: " + id, throwable);
        }
    }

    private static final class ClassCatalog {
        private final List<String> names;

        private ClassCatalog(List<String> names) {
            this.names = names;
        }

        static ClassCatalog from(String sourceDir, String[] splitSourceDirs, ClassLoader classLoader) {
            List<String> names = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            scanDex(sourceDir, names, seen);
            if (splitSourceDirs != null) {
                for (String splitSourceDir : splitSourceDirs) {
                    scanDex(splitSourceDir, names, seen);
                }
            }
            if (names.isEmpty()) {
                addIfPresent(names, seen, TARGET_SERVICE, classLoader);
                addIfPresent(names, seen, QWERTY_BASE, classLoader);
                addIfPresent(names, seen, T9_BASE, classLoader);
                addIfPresent(names, seen, KEY_CLASS, classLoader);
            }
            return new ClassCatalog(names);
        }

        private static void scanDex(String path, List<String> names, Set<String> seen) {
            if (path == null) {
                return;
            }
            DexFile dexFile = null;
            try {
                dexFile = new DexFile(path);
                Enumeration<String> entries = dexFile.entries();
                while (entries.hasMoreElements()) {
                    String name = entries.nextElement();
                    if (name.startsWith(TARGET_PACKAGE) && seen.add(name)) {
                        names.add(name);
                    }
                }
            } catch (Throwable throwable) {
                log("dex scan failed", throwable);
            } finally {
                if (dexFile != null) {
                    try {
                        dexFile.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }

        List<String> byPrefix(String prefix) {
            List<String> result = new ArrayList<>();
            for (String name : names) {
                if (name.startsWith(prefix)) {
                    result.add(name);
                }
            }
            return result;
        }

        private static void addIfPresent(List<String> names, Set<String> seen, String name, ClassLoader classLoader) {
            if (findClassSafe(name, classLoader) != null && seen.add(name)) {
                names.add(name);
            }
        }
    }

    private static final class TouchState {
        int pointerId;
        float startX;
        float startY;
        String keyId;
        boolean cancelSent;
    }
}
