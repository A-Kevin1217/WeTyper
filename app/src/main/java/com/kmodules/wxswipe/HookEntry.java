package com.kevcore.wetyper;

import android.Manifest;
import android.app.AppOpsManager;
import android.app.Application;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputConnection;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import dalvik.system.DexFile;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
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
    private static final String WETYPE_ROOT_VIEW_CLASS = "com.tencent.wetype.plugin.hld.view.ImeRootView";
    private static final String CANDIDATE_SELF_VIEW_CLASS = "com.tencent.wetype.plugin.hld.candidate.selfdraw.selfview.d";
    private static final String CANDIDATE_ITEM_ROOT_CLASS = "com.tencent.wetype.plugin.hld.candidate.selfdraw.scrollview.SelfDrawScrollView$f";
    private static final float CANDIDATE_ORIGINAL_CORNER_RADIUS_PX = 28.0f;
    private static final String ACTIVATION_PREFS_NAME = "wetyper_activation";
    private static final String KEY_ACTIVATED = "is_activated";
    private static final String OPSTR_INTERNET_FALLBACK = "android:internet";
    private static final long MODULE_NETWORK_CHECK_INTERVAL_MS = 2000L;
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
    private static volatile boolean hapticHookInstalled;
    private static volatile boolean qwertyUpSymbolHookInstalled;
    private static volatile boolean strokeKeyboardLabelHookInstalled;
    private static volatile boolean candidateCornerHookInstalled;
    private static volatile boolean candidateCornerFallbackHookInstalled;
    private static volatile boolean candidateBackgroundDrawReplacementHookInstalled;
    private static volatile boolean panelAutoReturnHookInstalled;
    private static volatile long lastPanelAutoReturnMs;
    private static volatile long lastSwipeActionMs;
    private static volatile int candidateCornerCacheDp = Integer.MIN_VALUE;
    private static volatile int candidateCornerCachePx;
    private static Paint candidateBackgroundPaint;
    private static final ThreadLocal<Integer> CANDIDATE_BACKGROUND_DRAW_DEPTH = new ThreadLocal<Integer>();
    private static final ThreadLocal<Boolean> QWERTY_UP_SYMBOL_GUARD = new ThreadLocal<Boolean>();
    private static XSharedPreferences activationPrefs;
    private static long lastActivationReloadMs;
    private static Paint keyLabelPaint;
    private static volatile Typeface keyLabelTypeface;
    private static volatile long lastModuleNetworkCheckMs;
    private static volatile boolean lastModuleNetworkBlocked;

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
        boolean referenceVisualHookActive = PersonalizationDelegate.shouldRunReferenceHook();
        if (referenceVisualHookActive) {
            diag("reference visual hook active; skip HookEntry legacy hooks");
            return;
        }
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
        hookCandidateBackgroundCorner(lpparam.classLoader);
        hookCandidatePinyinLeftMargin(lpparam.classLoader);
        hookKeyLabelDrawing(lpparam.classLoader, catalog);
        hookStrokeKeyboardLabelDrawing(lpparam.classLoader);
        hookQwertyUpSymbols(lpparam.classLoader);
        hookPanelAutoReturnClicks(lpparam.classLoader, catalog);
        hookCustomHaptics(lpparam.classLoader);
        hookKeyboardTouch();
    }
    
    /**
     * 检查模块是否已激活
     * 从模块自己的 XSharedPreferences 读取激活状态。
     */
    private static boolean isModuleActivated() {
        if (isModuleNetworkBlocked()) {
            return false;
        }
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

    private static boolean isModuleNetworkBlocked() {
        long now = System.currentTimeMillis();
        if (now - lastModuleNetworkCheckMs < MODULE_NETWORK_CHECK_INTERVAL_MS) {
            return lastModuleNetworkBlocked;
        }

        boolean blocked = false;
        try {
            Context context = ActionConfig.getHookContext();
            if (context != null) {
                PackageManager packageManager = context.getPackageManager();
                String packageName = ActionConfig.MODULE_PACKAGE;
                if (packageManager.checkPermission(Manifest.permission.INTERNET, packageName)
                        != PackageManager.PERMISSION_GRANTED) {
                    blocked = true;
                } else {
                    ApplicationInfo info = packageManager.getApplicationInfo(packageName, 0);
                    blocked = isInternetAppOpBlocked(context, info.uid, packageName);
                }
            }
        } catch (Throwable throwable) {
            log("check module network permission failed", throwable);
        }

        lastModuleNetworkBlocked = blocked;
        lastModuleNetworkCheckMs = now;
        return blocked;
    }

    private static boolean isInternetAppOpBlocked(Context context, int uid, String packageName) {
        try {
            Object service = context.getSystemService(Context.APP_OPS_SERVICE);
            if (!(service instanceof AppOpsManager)) {
                return false;
            }
            AppOpsManager appOps = (AppOpsManager) service;
            String op = AppOpsManager.permissionToOp(Manifest.permission.INTERNET);
            if (op == null) {
                op = OPSTR_INTERNET_FALLBACK;
            }
            int mode = appOps.checkOpNoThrow(op, uid, packageName);
            return isBlockedAppOpMode(mode);
        } catch (Throwable throwable) {
            log("internet app-op is not queryable", throwable);
            return false;
        }
    }

    private static boolean isBlockedAppOpMode(int mode) {
        if (mode == AppOpsManager.MODE_ALLOWED || mode == AppOpsManager.MODE_DEFAULT) {
            return false;
        }
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || mode != AppOpsManager.MODE_FOREGROUND;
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
        // MOVE 事件保持零处理：按下时锁键，抬起时一次性判定，避免横屏/平板滑动过程中串键。
        return false;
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
        // MOVE 事件保持零处理：仅在 ACTION_UP 中按锁定按键触发快捷下滑。
        return false;
    }

    private static boolean handleExactDownMove(Object keyboard, Object key, String keyId, int currentY) {
        if (!isModuleActivated()) {
            return false;
        }
        keyId = normalizeKeyIdForKeyboard(keyboard, keyId);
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
        if (distance < 10) {
            return false;
        }
        dismissKeyPopup(key);
        int configuredThreshold = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_THRESHOLD_DP,
                ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP);
        return distance >= Math.max(24, configuredThreshold - 12);
    }

    private static boolean handleExactSwipe(Object keyboard, Object key, MotionEvent event, String keyId, int currentY) {
        if (!isModuleActivated()) {
            return false;
        }
        keyId = normalizeKeyIdForKeyboard(keyboard, keyId);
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
        int configuredThreshold = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_THRESHOLD_DP,
                ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP);
        String normalizedKeyId = normalizeKeyId(keyId);
        if (tryCommitQwertyCommaPeriod(keyboard, normalizedKeyId, Float.NaN, (Integer) startY,
                currentY, Math.max(8, configuredThreshold - 8))) {
            dismissKeyPopup(key);
            try {
                XposedHelpers.callMethod(last, "r", true);
            } catch (Throwable ignored) {
            }
            lastExactActionKey = "qwerty_comma_period";
            lastExactActionTimeMs = System.currentTimeMillis();
            return true;
        }
        if (tryCommitCustomQwertyUpSymbol(keyboard, normalizedKeyId, currentY, (Integer) startY,
                Math.max(12, configuredThreshold - 8))) {
            dismissKeyPopup(key);
            try {
                XposedHelpers.callMethod(last, "r", true);
            } catch (Throwable ignored) {
            }
            lastExactActionKey = normalizedKeyId;
            lastExactActionTimeMs = System.currentTimeMillis();
            return true;
        }
        if (distance < Math.max(12, configuredThreshold - 8)) {
            return false;
        }
        String action = ActionConfig.getActionForHook(normalizedKeyId);
        if ("none".equals(action)) {
            return false;
        }
        dismissKeyPopup(key);
        if (isDuplicateExactAction(normalizedKeyId)) {
            return true;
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
        if (isKeyId(value) || isSpecialKeyId(value)) {
            return value;
        }
        if (key == null) {
            return null;
        }
        for (Method method : key.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0 && method.getReturnType() == String.class) {
                try {
                    value = (String) method.invoke(key);
                    if (isKeyId(value) || isSpecialKeyId(value)) {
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

    private static boolean isSpecialKeyId(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return "space".equals(normalized)
                || "dot".equals(normalized)
                || "comma".equals(normalized)
                || "period".equals(normalized)
                || ",".equals(value)
                || "，".equals(value)
                || ".".equals(value)
                || "。".equals(value);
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

    private static String normalizeKeyIdForKeyboard(Object keyboard, String keyId) {
        String normalized = normalizeKeyId(keyId);
        if (isDeleteLikeKeyId(normalized)) {
            return null;
        }
        if (isStrokeKeyboard(keyboard)) {
            return normalizeStrokeKeyId(normalized);
        }
        return normalized;
    }

    private static String normalizeStrokeKeyId(String keyId) {
        if (keyId == null) {
            return null;
        }
        if (keyId.startsWith("S7_key_")) {
            return keyId;
        }
        String normalized = normalizeStrokeKeyIdByPrefix(keyId, "S1_key_");
        if (normalized != null) {
            return normalized;
        }
        normalized = normalizeStrokeKeyIdByPrefix(keyId, "S2_key_");
        if (normalized != null) {
            return normalized;
        }
        String value = keyId.toLowerCase(Locale.ROOT);
        if ("*".equals(keyId) || value.contains("star")) {
            return "S7_key_star";
        }
        if (keyId.contains("@#") || value.contains("symbol") || value.contains("punct")) {
            return "S7_key_symbol";
        }
        if (",".equals(keyId) || "，".equals(keyId) || value.contains("comma")) {
            return "S7_key_comma";
        }
        if ("abc".equals(value) || value.contains("english")) {
            return "S7_key_abc";
        }
        // 在笔画键盘内，未识别的 S1/S2/S3/S4 按键 ID 多数来自微信输入法复用的
        // 九键/全键盘按键对象。不能透传，否则会命中 qwerty/九键默认快捷动作，
        // 表现为“旁边未设置的按键也触发”。
        if (keyId.startsWith("S1_key_")
                || keyId.startsWith("S2_key_")
                || keyId.startsWith("S3_key_")
                || keyId.startsWith("S4_key_")) {
            return null;
        }
        return keyId;
    }

    private static String normalizeStrokeKeyIdByPrefix(String keyId, String prefix) {
        if (keyId == null || !keyId.startsWith(prefix)) {
            return null;
        }
        String suffix = keyId.substring(prefix.length());
        try {
            int number = Integer.parseInt(suffix);
            if (number >= 1 && number <= 5) {
                return "S7_key_" + number;
            }
            // 笔画键盘的自绘按键在部分版本/布局下会复用九键/全键盘的数字 ID。
            // 继续按笔画 3x3 区域映射，避免 S1_key_6 误触发九键默认“粘贴”，
            // 也让 * / 符号 / 逗号 / ABC 四个特殊键能命中 S7 配置并显示下滑文本。
            if (number == 6) {
                return "S7_key_star";
            }
            if (number == 7) {
                return "S7_key_symbol";
            }
            if (number == 8) {
                return "S7_key_comma";
            }
            if (number == 9 || number == 0) {
                return "S7_key_abc";
            }
            return null;
        } catch (Throwable ignored) {
        }
        String value = suffix.toLowerCase(Locale.ROOT);
        if ("star".equals(value) || "asterisk".equals(value)) {
            return "S7_key_star";
        }
        if ("symbol".equals(value) || "symbols".equals(value) || "punct".equals(value) || "punctuation".equals(value)) {
            return "S7_key_symbol";
        }
        if ("comma".equals(value)) {
            return "S7_key_comma";
        }
        if ("abc".equals(value) || "english".equals(value)) {
            return "S7_key_abc";
        }
        if ("S2_key_".equals(prefix)) {
            // 部分微信输入法版本的笔画键盘复用 26 键对象（q/w/e、a/s/d、z/x/c）绘制/命中。
            // 在确认当前是笔画键盘后只映射这 9 个核心键，其余字母返回 null，避免相邻未配置键误触发。
            if ("q".equals(value)) return "S7_key_1";
            if ("w".equals(value)) return "S7_key_2";
            if ("e".equals(value)) return "S7_key_3";
            if ("a".equals(value)) return "S7_key_4";
            if ("s".equals(value)) return "S7_key_5";
            if ("d".equals(value)) return "S7_key_star";
            if ("z".equals(value)) return "S7_key_symbol";
            if ("x".equals(value)) return "S7_key_comma";
            if ("c".equals(value)) return "S7_key_abc";
        }
        return null;
    }

    private static boolean isStrokeKeyboard(Object keyboard) {
        if (keyboard == null) {
            return containsVisibleStrokeKeyboardRoot();
        }
        if (isStrokeKeyboardClass(keyboard.getClass().getName())) {
            return true;
        }
        if (!(keyboard instanceof View)) {
            return false;
        }
        View view = (View) keyboard;
        if (containsStrokeKeyboardView(view, 0)) {
            return true;
        }
        View root = view.getRootView();
        return root != null && root != view && containsStrokeKeyboardView(root, 0);
    }

    private static boolean containsStrokeKeyboardView(View view, int depth) {
        if (view == null || depth > 8) {
            return false;
        }
        if (isStrokeKeyboardClass(view.getClass().getName())
                && view.getVisibility() == View.VISIBLE
                && view.isShown()
                && view.getWidth() > 0
                && view.getHeight() > 0) {
            return true;
        }
        if (!(view instanceof ViewGroup)) {
            return false;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            if (containsStrokeKeyboardView(group.getChildAt(i), depth + 1)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsVisibleStrokeKeyboardRoot() {
        InputMethodService service = imeService;
        if (service == null) {
            return false;
        }
        try {
            View root = service.getWindow().getWindow().getDecorView().getRootView();
            return containsStrokeKeyboardView(root, 0);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static View findVisibleStrokeKeyboardRoot() {
        InputMethodService service = imeService;
        if (service == null) {
            return null;
        }
        try {
            View root = service.getWindow().getWindow().getDecorView().getRootView();
            return findVisibleStrokeKeyboardView(root, 0);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static View findVisibleStrokeKeyboardView(View view, int depth) {
        if (view == null || depth > 8) {
            return null;
        }
        if (isStrokeKeyboardClass(view.getClass().getName())
                && view.getVisibility() == View.VISIBLE
                && view.isShown()
                && view.getWidth() > 0
                && view.getHeight() > 0) {
            return view;
        }
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            View found = findVisibleStrokeKeyboardView(group.getChildAt(i), depth + 1);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static boolean isStrokeKeyboardClass(String className) {
        return className != null
                && (className.contains("S7StrokeT9Keyboard")
                || (className.contains("Stroke") && className.contains("Keyboard")));
    }

    private static boolean isDeleteLikeKeyId(String keyId) {
        if (keyId == null) {
            return false;
        }
        String value = keyId.toLowerCase(Locale.ROOT);
        return value.contains("delete")
                || value.contains("backspace")
                || value.contains("del")
                || value.contains("退格")
                || value.contains("删除")
                || value.contains("回删");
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
                || (!normalized.startsWith("S1_")
                && !normalized.startsWith("S2_")
                && !normalized.startsWith("S4_")
                && !normalized.startsWith("S7_"));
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
                    ActionConfig.KEY_UI_BRAND_COLOR,
                    ActionConfig.DEFAULT_UI_BRAND_COLOR);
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
                        param.setResult(null);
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
                                param.setResult(null);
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
        Class<?> candidateView = findClassSafe(CANDIDATE_SELF_VIEW_CLASS, classLoader);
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
                    if (!isFirstCandidateSelfDrawItem(param.thisObject)) {
                        return;
                    }
                    Integer alpha = configuredCandidateBackgroundAlpha(isDarkModeForCandidate(param.thisObject));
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


    private static void hookCandidateBackgroundCorner(ClassLoader classLoader) {
        hookCandidateBackgroundDrawGuard(classLoader);
        hookCandidateBackgroundDrawReplacement(classLoader);
        hookCandidateBackgroundCornerFallbacks();
        if (candidateCornerHookInstalled) {
            return;
        }
        candidateCornerHookInstalled = true;
        try {
            Class<?> candidateViewClass = findClassSafe(CANDIDATE_SELF_VIEW_CLASS, classLoader);
            if (candidateViewClass == null) {
                candidateCornerHookInstalled = false;
                return;
            }
            int count = 0;
            Class<?> clazz = candidateViewClass;
            while (clazz != null) {
                for (final Method method : clazz.getDeclaredMethods()) {
                    if (!"g".equals(method.getName())
                            || method.getParameterTypes().length != 3
                            || (method.getReturnType() != Integer.TYPE && method.getReturnType() != Integer.class)) {
                        continue;
                    }
                    method.setAccessible(true);
                    if (!hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (isFirstCandidateSelfDrawItem(param.thisObject)) {
                                param.setResult(configuredCandidateBackgroundCornerPx());
                            }
                        }
                    })) {
                        continue;
                    }
                    count++;
                    log("candidate background corner hook installed: " + method);
                }
                clazz = clazz.getSuperclass();
            }
            if (count <= 0) {
                candidateCornerHookInstalled = false;
                log("candidate background corner method not found, fallback hooks kept");
            }
        } catch (Throwable throwable) {
            candidateCornerHookInstalled = false;
            log("hook candidate background corner failed", throwable);
        }
    }

    private static void hookCandidateBackgroundDrawReplacement(ClassLoader classLoader) {
        if (candidateBackgroundDrawReplacementHookInstalled) {
            return;
        }
        candidateBackgroundDrawReplacementHookInstalled = true;
        try {
            Class<?> candidateViewClass = findClassSafe(CANDIDATE_SELF_VIEW_CLASS, classLoader);
            if (candidateViewClass == null) {
                candidateBackgroundDrawReplacementHookInstalled = false;
                return;
            }
            int count = 0;
            Method publicDraw = findCandidateDrawMethod(candidateViewClass, "P", false);
            if (publicDraw != null) {
                XposedBridge.hookMethod(publicDraw, new XC_MethodReplacement(XCallback.PRIORITY_HIGHEST) {
                    @Override
                    protected Object replaceHookedMethod(MethodHookParam param) {
                        if (!isFirstCandidateSelfDrawItem(param.thisObject)) {
                            return invokeOriginalCandidateDraw(param);
                        }
                        Context context = param.args != null && param.args.length > 0 && param.args[0] instanceof Context
                                ? (Context) param.args[0]
                                : null;
                        Canvas canvas = param.args != null && param.args.length > 1 && param.args[1] instanceof Canvas
                                ? (Canvas) param.args[1]
                                : null;
                        Rect rect = param.args != null && param.args.length > 2 && param.args[2] instanceof Rect
                                ? (Rect) param.args[2]
                                : null;
                        drawCandidateBackground(param.thisObject, context, canvas, rect);
                        // P() 原始逻辑为：背景 -> J() -> c()。直接替换 P() 可绕过宿主写死的 28px 圆角，
                        // 但仍保留候选词自身文本/附加内容绘制。
                        callCandidateDrawStage(param.thisObject, "J", context, canvas, rect);
                        callCandidateDrawStage(param.thisObject, "c", context, canvas, rect);
                        return null;
                    }
                });
                count++;
                log("candidate background public draw replacement installed: " + publicDraw);
            }

            // 兼容旧版本：如果没有 P(Context,Canvas,Rect)，再替换私有背景绘制方法 e(...)。
            if (count <= 0) {
                Method privateDraw = findCandidateDrawMethod(candidateViewClass, "e", true);
                if (privateDraw != null) {
                    XposedBridge.hookMethod(privateDraw, new XC_MethodReplacement(XCallback.PRIORITY_HIGHEST) {
                        @Override
                        protected Object replaceHookedMethod(MethodHookParam param) {
                            if (!isFirstCandidateSelfDrawItem(param.thisObject)) {
                                return invokeOriginalCandidateDraw(param);
                            }
                            Context context = param.args != null && param.args.length > 0 && param.args[0] instanceof Context
                                    ? (Context) param.args[0]
                                    : null;
                            Canvas canvas = param.args != null && param.args.length > 1 && param.args[1] instanceof Canvas
                                    ? (Canvas) param.args[1]
                                    : null;
                            Rect rect = param.args != null && param.args.length > 2 && param.args[2] instanceof Rect
                                    ? (Rect) param.args[2]
                                    : null;
                            drawCandidateBackground(param.thisObject, context, canvas, rect);
                            return null;
                        }
                    });
                    count++;
                    log("candidate background private draw replacement installed: " + privateDraw);
                }
            }
            if (count <= 0) {
                candidateBackgroundDrawReplacementHookInstalled = false;
                log("candidate background draw replacement method not found, fallback hooks kept");
            }
        } catch (Throwable throwable) {
            candidateBackgroundDrawReplacementHookInstalled = false;
            log("hook candidate background draw replacement failed", throwable);
        }
    }

    private static Object invokeOriginalCandidateDraw(XC_MethodHook.MethodHookParam param) {
        try {
            return XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args);
        } catch (Throwable throwable) {
            log("invoke original candidate draw failed", throwable);
            return null;
        }
    }

    private static Method findCandidateDrawMethod(Class<?> candidateViewClass, String name, boolean requirePrivate) {
        Class<?> clazz = candidateViewClass;
        while (clazz != null) {
            for (Method method : clazz.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (!name.equals(method.getName())
                        || method.getReturnType() != Void.TYPE
                        || params.length != 3
                        || params[0] != Context.class
                        || params[1] != Canvas.class
                        || params[2] != Rect.class) {
                    continue;
                }
                if (requirePrivate && !Modifier.isPrivate(method.getModifiers())) {
                    continue;
                }
                method.setAccessible(true);
                return method;
            }
            clazz = clazz.getSuperclass();
        }
        return null;
    }

    private static void drawCandidateBackground(Object candidateView, Context context, Canvas canvas, Rect parentRect) {
        if (canvas == null || parentRect == null) {
            return;
        }
        if (!isFirstCandidateSelfDrawItem(candidateView)) {
            return;
        }
        Paint paint = candidateBackgroundPaint;
        if (paint == null) {
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.FILL);
            candidateBackgroundPaint = paint;
        }
        paint.setColor(configuredCandidateBackgroundColor(candidateView, context));
        Rect rect = candidateBackgroundRect(candidateView, parentRect, context);
        float radius = configuredCandidateBackgroundCornerPx();
        canvas.drawRoundRect(new RectF(rect), radius, radius, paint);
    }

    private static int originalCandidateBackgroundColor(Object candidateView) {
        Object original = callMethodSafe(candidateView, "g");
        return original instanceof Integer ? (Integer) original : Color.TRANSPARENT;
    }

    private static void callCandidateDrawStage(Object candidateView, String methodName, Context context, Canvas canvas, Rect rect) {
        if (candidateView == null || context == null || canvas == null || rect == null) {
            return;
        }
        try {
            XposedHelpers.callMethod(candidateView, methodName, context, canvas, rect);
        } catch (Throwable throwable) {
            log("call candidate draw stage failed: " + methodName, throwable);
        }
    }

    private static int configuredCandidateBackgroundColor(Object candidateView, Context context) {
        Object original = callMethodSafe(candidateView, "g");
        Integer originalColor = original instanceof Integer ? (Integer) original : null;
        // d.P() 会绘制候选区里的多个 self-draw 子对象。原始颜色透明的子对象不能强行填色，
        // 否则候选词背景会出现大块/错层的“诡异颜色”。只对宿主原本可见的背景层应用自定义颜色。
        if (originalColor != null && Color.alpha(originalColor) == 0) {
            return originalColor;
        }
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)) {
            return originalColor != null ? originalColor : Color.TRANSPARENT;
        }
        boolean night = false;
        try {
            Context ctx = context != null ? context : (imeService == null ? null : imeService);
            if (ctx == null) {
                Object candidateContext = callMethodSafe(candidateView, "k");
                if (candidateContext instanceof Context) {
                    ctx = (Context) candidateContext;
                }
            }
            if (ctx != null) {
                int mode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
                night = mode == Configuration.UI_MODE_NIGHT_YES;
            }
        } catch (Throwable ignored) {
        }
        int color = ActionConfig.getIntForHook(
                night ? ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_DARK : ActionConfig.KEY_UI_CANDIDATE_BG_COLOR_LIGHT,
                night ? ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_DARK : ActionConfig.DEFAULT_UI_CANDIDATE_BG_COLOR_LIGHT);
        Integer configuredAlpha = configuredCandidateBackgroundAlpha(night);
        int alpha = configuredAlpha == null ? Color.alpha(color) : configuredAlpha;
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static Rect candidateBackgroundRect(Object candidateView, Rect parentRect, Context context) {
        Object rectObject = callMethodSafe(candidateView, "v", parentRect);
        Rect rect = rectObject instanceof Rect ? new Rect((Rect) rectObject) : new Rect(parentRect);
        // 首位候选词内容左边距是通过 item root 的 left padding 调整的；原始背景矩形不吃
        // 这个 padding，导致“首选词背景”仍贴着原始左边界。只在首位候选词 item root
        // 上给背景左边界追加同一套候选词左边距，避免影响拼音栏/其它候选词/子绘制层。
        Object itemRoot = findCandidateItemRoot(candidateView);
        if (itemRoot != null && isFirstCandidateItemRoot(itemRoot)) {
            int leftInset = configuredCandidateBackgroundLeftMarginPx(context, itemRoot);
            if (leftInset > 0) {
                rect.left = Math.min(rect.right, rect.left + leftInset);
            }
        }
        return rect;
    }

    private static int configuredCandidateBackgroundLeftMarginPx(Context context, Object candidateView) {
        int dp = ActionConfig.getIntForHook(
                ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN,
                ActionConfig.DEFAULT_UI_CANDIDATE_BG_LEFT_MARGIN);
        if (dp <= 0) {
            return 0;
        }
        try {
            Context ctx = context != null ? context : (imeService == null ? null : imeService);
            if (ctx == null) {
                Object candidateContext = callMethodSafe(candidateView, "k");
                if (candidateContext instanceof Context) {
                    ctx = (Context) candidateContext;
                }
            }
            float density = ctx == null ? Resources.getSystem().getDisplayMetrics().density : ctx.getResources().getDisplayMetrics().density;
            return Math.round(dp * density);
        } catch (Throwable ignored) {
            return dp;
        }
    }

    private static boolean isFirstCandidateSelfDrawItem(Object candidateView) {
        Object itemRoot = findCandidateItemRoot(candidateView);
        return itemRoot != null && isFirstCandidateItemRoot(itemRoot);
    }

    private static Object findCandidateItemRoot(Object candidateView) {
        Object current = candidateView;
        for (int depth = 0; current != null && depth < 8; depth++) {
            Integer position = candidateItemPosition(current);
            if (position != null) {
                return current;
            }
            Object parent = findCandidateSelfDrawParent(current);
            if (parent == current) {
                return null;
            }
            current = parent;
        }
        return null;
    }

    private static boolean isFirstCandidateItemRoot(Object itemRoot) {
        Integer position = candidateItemPosition(itemRoot);
        return position != null
                && position == 0
                && isNormalCandidateItemRoot(itemRoot)
                && (isCandidateContainerItemRoot(itemRoot)
                || CANDIDATE_ITEM_ROOT_CLASS.equals(itemRoot.getClass().getName()));
    }

    private static boolean isNormalCandidateItemRoot(Object itemRoot) {
        Object holder = callMethodSafe(itemRoot, "p0");
        Object candidate = findBoundImeCandidate(holder);
        if (candidate == null) {
            return true;
        }
        Object special = callMethodSafe(candidate, "t");
        return !(special instanceof Boolean) || !((Boolean) special);
    }

    private static Object findBoundImeCandidate(Object holder) {
        if (holder == null) {
            return null;
        }
        try {
            Class<?> clazz = holder.getClass();
            while (clazz != null) {
                Field[] fields = clazz.getDeclaredFields();
                for (Field field : fields) {
                    Class<?> type = field.getType();
                    if (type == null || !"com.tencent.wetype.plugin.hld.candidate.b".equals(type.getName())) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(holder);
                    if (value != null) {
                        return value;
                    }
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean isCandidateContainerItemRoot(Object itemRoot) {
        Object rootView = callMethodSafe(itemRoot, "t");
        return rootView instanceof View
                && isViewResourceEntryName((View) rootView,
                "candidate_container_rv",
                "hardware_keyboard_candidate_recyclerview");
    }

    private static Integer candidateItemPosition(Object candidateView) {
        if (candidateView == null) {
            return null;
        }
        try {
            if (!CANDIDATE_ITEM_ROOT_CLASS.equals(candidateView.getClass().getName())) {
                return null;
            }
            Object position = callMethodSafe(candidateView, "o0");
            return position instanceof Integer ? (Integer) position : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object findCandidateSelfDrawParent(Object candidateView) {
        if (candidateView == null) {
            return null;
        }
        try {
            Class<?> clazz = candidateView.getClass();
            while (clazz != null) {
                Field[] fields = clazz.getDeclaredFields();
                for (Field field : fields) {
                    if (!isCandidateSelfDrawClass(field.getType())) {
                        field.setAccessible(true);
                        Object maybeRoot = field.get(candidateView);
                        if (candidateItemPosition(maybeRoot) != null) {
                            return maybeRoot;
                        }
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(candidateView);
                    if (value != null && value != candidateView) {
                        return value;
                    }
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean isCandidateSelfDrawClass(Class<?> clazz) {
        while (clazz != null) {
            if (CANDIDATE_SELF_VIEW_CLASS.equals(clazz.getName())) {
                return true;
            }
            clazz = clazz.getSuperclass();
        }
        return false;
    }

    private static void hookCandidateBackgroundDrawGuard(ClassLoader classLoader) {
        try {
            Class<?> candidateViewClass = findClassSafe(CANDIDATE_SELF_VIEW_CLASS, classLoader);
            if (candidateViewClass == null) {
                return;
            }
            int count = 0;
            Class<?> clazz = candidateViewClass;
            while (clazz != null) {
                for (Method method : clazz.getDeclaredMethods()) {
                    Class<?>[] params = method.getParameterTypes();
                    if (method.getReturnType() != Void.TYPE
                            || params.length != 3
                            || params[0] != Context.class
                            || params[1] != Canvas.class
                            || params[2] != Rect.class
                            || !"e".equals(method.getName())) {
                        continue;
                    }
                    method.setAccessible(true);
                    hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (!isFirstCandidateSelfDrawItem(param.thisObject)) {
                                return;
                            }
                            Integer depth = CANDIDATE_BACKGROUND_DRAW_DEPTH.get();
                            CANDIDATE_BACKGROUND_DRAW_DEPTH.set(depth == null ? 1 : depth + 1);
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Integer depth = CANDIDATE_BACKGROUND_DRAW_DEPTH.get();
                            if (depth == null || depth <= 0) {
                                return;
                            }
                            int next = Math.max(0, depth - 1);
                            if (next == 0) {
                                CANDIDATE_BACKGROUND_DRAW_DEPTH.remove();
                            } else {
                                CANDIDATE_BACKGROUND_DRAW_DEPTH.set(next);
                            }
                        }
                    });
                    count++;
                    log("candidate background draw guard installed: " + method);
                }
                clazz = clazz.getSuperclass();
            }
            if (count <= 0) {
                log("candidate background draw guard method not found, stack fallback kept");
            }
        } catch (Throwable throwable) {
            log("hook candidate background draw guard failed", throwable);
        }
    }

    private static void hookCandidateBackgroundCornerFallbacks() {
        if (candidateCornerFallbackHookInstalled) {
            return;
        }
        candidateCornerFallbackHookInstalled = true;
        try {
            XposedHelpers.findAndHookMethod(GradientDrawable.class, "setCornerRadius", float.class,
                    new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isCandidateBackgroundDrawActive()) {
                                param.args[0] = (float) configuredCandidateBackgroundCornerPx();
                            }
                        }
                    });
            XposedHelpers.findAndHookMethod(GradientDrawable.class, "setCornerRadii", float[].class,
                    new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isCandidateBackgroundDrawActive()) {
                                float radius = configuredCandidateBackgroundCornerPx();
                                param.args[0] = new float[]{radius, radius, radius, radius, radius, radius, radius, radius};
                            }
                        }
                    });
            XposedHelpers.findAndHookMethod(Canvas.class, "drawRoundRect", RectF.class, float.class, float.class, Paint.class,
                    new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isCandidateBackgroundDrawActive()) {
                                float radius = configuredCandidateBackgroundCornerPx();
                                param.args[1] = radius;
                                param.args[2] = radius;
                            }
                        }
                    });
            XposedHelpers.findAndHookMethod(Canvas.class, "drawRoundRect",
                    float.class, float.class, float.class, float.class, float.class, float.class, Paint.class,
                    new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (isCandidateBackgroundDrawActive()) {
                                float radius = configuredCandidateBackgroundCornerPx();
                                param.args[4] = radius;
                                param.args[5] = radius;
                            }
                        }
                    });
            log("candidate background corner fallback hooks installed");
        } catch (Throwable throwable) {
            candidateCornerFallbackHookInstalled = false;
            log("hook candidate background corner fallback failed", throwable);
        }
    }

    private static boolean isCandidateBackgroundDrawActive() {
        Integer depth = CANDIDATE_BACKGROUND_DRAW_DEPTH.get();
        return depth != null && depth > 0;
    }

    private static boolean isCandidateSelfDrawStack() {
        try {
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            for (StackTraceElement element : stack) {
                String name = element.getClassName();
                if ("com.tencent.wetype.plugin.hld.candidate.selfdraw.selfview.d".equals(name)
                        || (name != null && name.startsWith("com.tencent.wetype.plugin.hld.candidate.selfdraw."))) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static int configuredCandidateBackgroundCornerPx() {
        int dp = ActionConfig.getIntForHook(ActionConfig.KEY_UI_CANDIDATE_BG_CORNER,
                ActionConfig.DEFAULT_UI_CANDIDATE_BG_CORNER);
        dp = Math.max(0, Math.min(60, dp));
        if (candidateCornerCacheDp == dp) {
            return candidateCornerCachePx;
        }
        int px = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                Resources.getSystem().getDisplayMetrics()));
        candidateCornerCacheDp = dp;
        candidateCornerCachePx = px;
        return px;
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

    private static Integer configuredCandidateBackgroundAlpha(boolean dark) {
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_UI_APPEARANCE_ENABLED,
                ActionConfig.DEFAULT_UI_APPEARANCE_ENABLED)) {
            return null;
        }
        String modeKey = dark
                ? ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_DARK
                : ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA_LIGHT;
        int modeDefault = dark
                ? ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA_DARK
                : ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA_LIGHT;
        boolean hasModeValue = ActionConfig.hasModuleConfigForHook(modeKey)
                || ActionConfig.hasDirectHookConfig(modeKey);
        int alpha = hasModeValue
                ? ActionConfig.getIntForHook(modeKey, modeDefault)
                : ActionConfig.getIntForHook(
                        ActionConfig.KEY_UI_CANDIDATE_BG_ALPHA,
                        ActionConfig.DEFAULT_UI_CANDIDATE_BG_ALPHA);
        return Math.max(0, Math.min(255, alpha));
    }

    private static boolean isDarkModeForCandidate(Object candidateView) {
        try {
            Context ctx = imeService;
            Object candidateContext = callMethodSafe(candidateView, "k");
            if (candidateContext instanceof Context) {
                ctx = (Context) candidateContext;
            }
            if (ctx != null) {
                return (ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES;
            }
        } catch (Throwable ignored) {
        }
        return false;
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

    private static void hookQwertyUpSymbols(ClassLoader classLoader) {
        if (qwertyUpSymbolHookInstalled) {
            return;
        }
        Class<?> keyDataClass = findClassSafe("com.tencent.wetype.plugin.hld.keyboard.selfdraw.bean.KeyData", classLoader);
        if (keyDataClass == null) {
            return;
        }
        int count = 0;
        for (final Method method : keyDataClass.getDeclaredMethods()) {
            if (Modifier.isStatic(method.getModifiers())
                    || method.getParameterTypes().length != 0
                    || method.getReturnType() != String.class) {
                continue;
            }
            method.setAccessible(true);
            if (hookMethodOnce(method, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (Boolean.TRUE.equals(QWERTY_UP_SYMBOL_GUARD.get())) {
                        return;
                    }
                    String original = param.getResult() instanceof String ? (String) param.getResult() : null;
                    QWERTY_UP_SYMBOL_GUARD.set(Boolean.TRUE);
                    try {
                        String keyId = getKeyDataIdForSymbol(param.thisObject, method);
                        String custom = ActionConfig.getQwertyUpSymbolForHook(keyId);
                        if (custom == null || custom.length() == 0) {
                            return;
                        }
                        if (shouldReplaceQwertyUpSymbolResult(keyId, original)) {
                            param.setResult(custom);
                        }
                    } finally {
                        QWERTY_UP_SYMBOL_GUARD.remove();
                    }
                }
            })) {
                count++;
            }
        }
        qwertyUpSymbolHookInstalled = count > 0;
        log("qwerty up symbol hooks=" + count);
    }

    private static boolean shouldReplaceQwertyUpSymbolResult(String keyId, String original) {
        keyId = normalizeKeyId(keyId);
        if (!ActionConfig.isQwertyLetterKeyIdForHook(keyId) || original == null) {
            return false;
        }
        String value = ActionConfig.sanitizeQwertyUpSymbol(original);
        if (value.length() == 0 || isKeyId(value) || value.length() > 4) {
            return false;
        }
        String keyName = keyId.substring("S2_key_".length());
        if (value.equalsIgnoreCase(keyName)) {
            return false;
        }
        String defaultSymbol = ActionConfig.defaultQwertyUpSymbol(keyId);
        return value.equals(defaultSymbol);
    }

    private static String getKeyDataIdForSymbol(Object keyData, Method currentMethod) {
        if (keyData == null) {
            return null;
        }
        String[] likelyNames = {"getId", "getKeyId", "getKeyID", "getKeyName", "K"};
        for (String name : likelyNames) {
            String value = callStringSafe(keyData, name);
            if (isKeyId(value)) {
                return value;
            }
        }
        for (Method method : keyData.getClass().getMethods()) {
            if (method == currentMethod
                    || method.getParameterTypes().length != 0
                    || method.getReturnType() != String.class
                    || Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            try {
                method.setAccessible(true);
                String value = (String) method.invoke(keyData);
                if (isKeyId(value)) {
                    return value;
                }
            } catch (Throwable ignored) {
            }
        }
        return getKeyDataIdFromFields(keyData, new HashSet<Object>());
    }

    private static String getKeyDataIdFromFields(Object object, Set<Object> visited) {
        if (object == null || visited == null || !visited.add(object) || visited.size() > 40) {
            return null;
        }
        if (object instanceof String) {
            return isKeyId((String) object) ? (String) object : null;
        }
        if (object instanceof Number || object instanceof Boolean || object instanceof Character || object.getClass().isEnum()) {
            return null;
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
                    if (value instanceof String && isKeyId((String) value)) {
                        return (String) value;
                    }
                } catch (Throwable ignored) {
                }
            }
            clazz = clazz.getSuperclass();
        }
        return null;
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
        Object rectObject = getKeyRect(key);
        if (!(rectObject instanceof Rect)) {
            return;
        }
        Rect rect = (Rect) rectObject;
        if (rect.width() <= 0 || rect.height() <= 0) {
            return;
        }
        String keyId = normalizeDrawnKeyId(key, rect);
        if (keyId == null) {
            return;
        }
        String action = ActionConfig.getActionForHook(keyId);
        if ("none".equals(action)) {
            return;
        }
        if (strokeKeyboardLabelHookInstalled
                && keyId.startsWith("S7_key_")
                && !isStrokeSpecialKey(keyId)) {
            return;
        }
        drawConfiguredKeyLabelInRect(canvas, getKeyView(key), keyId, rect);
    }

    private static void drawConfiguredKeyLabelInRect(Canvas canvas, View view, String keyId, Rect rect) {
        String action = ActionConfig.getActionForHook(keyId);
        if ("none".equals(action)) {
            return;
        }
        String label = ActionConfig.labelForAction(action);
        if (label == null || label.length() == 0) {
            return;
        }
        Paint paint = keyLabelPaint;
        if (paint == null) {
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextAlign(Paint.Align.CENTER);
            keyLabelPaint = paint;
        }
        int textColor = keyLabelColor(view);
        paint.setColor(textColor);
        Typeface typeface = resolveKeyLabelTypeface();
        if (typeface != null) {
            paint.setTypeface(typeface);
        }
        float scaledDensity = 1f;
        try {
            if (imeService != null) {
                scaledDensity = imeService.getResources().getDisplayMetrics().scaledDensity;
            }
        } catch (Throwable ignored) {
        }
        float configuredTextSize = configuredLabelTextSize(keyId) * scaledDensity;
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
        // Android Canvas y-coordinates grow downward, while the UI describes this as an
        // up/down offset: positive values should move the swipe label upward.
        y -= ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_OFFSET_Y,
                ActionConfig.DEFAULT_SWIPE_LABEL_OFFSET_Y) * scaledDensity;
        canvas.drawText(label, x, y, paint);
    }

    private static Typeface resolveKeyLabelTypeface() {
        Typeface cached = keyLabelTypeface;
        if (cached != null) {
            return cached;
        }
        try {
            Context context = imeService;
            if (context == null) {
                return Typeface.DEFAULT;
            }
            Typeface typeface = Typeface.createFromAsset(context.getAssets(), "fonts/WE-Regular.ttf");
            if (typeface != null) {
                keyLabelTypeface = typeface;
                return typeface;
            }
        } catch (Throwable ignored) {
        }
        return Typeface.DEFAULT;
    }

    private static String normalizeDrawnKeyId(Object key, Rect rect) {
        View keyView = getKeyView(key);
        View strokeView = findVisibleStrokeKeyboardRoot();
        if (strokeView != null && rect != null) {
            String located = LayoutKeyLocator.locate(strokeView, rect.centerX(), rect.centerY());
            if (located != null) {
                String normalizedLocated = normalizeKeyIdForKeyboard(strokeView, located);
                if (normalizedLocated != null) {
                    return normalizedLocated;
                }
            }
        }
        String direct = normalizeKeyIdForKeyboard(keyView, getKeyId(key));
        if (direct != null && ActionConfig.isActionKeyForHook(direct)) {
            return direct;
        }
        return direct;
    }

    private static boolean isStrokeSpecialKey(String keyId) {
        return "S7_key_star".equals(keyId)
                || "S7_key_symbol".equals(keyId)
                || "S7_key_comma".equals(keyId)
                || "S7_key_abc".equals(keyId);
    }

    private static void hookStrokeKeyboardLabelDrawing(ClassLoader classLoader) {
        if (strokeKeyboardLabelHookInstalled) {
            return;
        }
        Class<?> strokeClass = findClassSafe("com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard", classLoader);
        if (strokeClass == null) {
            return;
        }
        int count = 0;
        for (Method method : strokeClass.getDeclaredMethods()) {
            Class<?>[] params = method.getParameterTypes();
            if (method.getReturnType() == Void.TYPE
                    && params.length == 1
                    && params[0] == Canvas.class
                    && ("onDraw".equals(method.getName()) || "dispatchDraw".equals(method.getName()))) {
                if (hookMethodOnce(method, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        if (param.thisObject instanceof View && param.args[0] instanceof Canvas) {
                            drawStrokeKeyboardLabels((Canvas) param.args[0], (View) param.thisObject);
                        }
                    }
                })) {
                    count++;
                }
            }
        }
        if (count == 0) {
            for (Method method : strokeClass.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (method.getReturnType() == Void.TYPE && params.length == 1 && params[0] == Canvas.class) {
                    if (hookMethodOnce(method, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (param.thisObject instanceof View && param.args[0] instanceof Canvas) {
                                drawStrokeKeyboardLabels((Canvas) param.args[0], (View) param.thisObject);
                            }
                        }
                    })) {
                        count++;
                        break;
                    }
                }
            }
        }
        if (count > 0) {
            strokeKeyboardLabelHookInstalled = true;
            log("stroke keyboard label hook installed count=" + count);
        }
    }

    private static void drawStrokeKeyboardLabels(Canvas canvas, View view) {
        if (canvas == null || view == null || !isModuleActivated()) {
            return;
        }
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_SWIPE_LABEL_ENABLED,
                ActionConfig.DEFAULT_SWIPE_LABEL_ENABLED)) {
            return;
        }
        String[] keys = new String[]{
                "S7_key_1", "S7_key_2", "S7_key_3",
                "S7_key_4", "S7_key_5", "S7_key_star",
                "S7_key_symbol", "S7_key_comma", null,
                "S7_key_abc", null, null
        };
        for (int i = 0; i < keys.length; i++) {
            String keyId = keys[i];
            if (keyId == null) {
                continue;
            }
            Rect rect = LayoutKeyLocator.strokeKeyRect(view, keyId);
            if (rect == null) {
                continue;
            }
            drawConfiguredKeyLabelInRect(canvas, view, keyId, rect);
        }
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
                    // The UI/background hooks keep their own merged XSharedPreferences snapshot.
                    // Invalidate it together with ActionConfig so candidate and appearance values
                    // take effect immediately after a cross-process settings broadcast.
                    com.xposed.wetypehook.wetype.settings.WeTypeSettings.INSTANCE.initXposed();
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
                        state.downTime = event.getEventTime();
                        state.keyId = LayoutKeyLocator.locate(view, state.startX, state.startY);
                        state.cancelSent = false;
                        state.invalid = false;
                        state.estimatedKeyHeight = estimateKeyHeight(view, state.keyId);
                        TOUCH_STATES.put(view, state);
                        log("down " + view.getClass().getName() + " key=" + state.keyId);
                    }
                }
            });
        } catch (Throwable throwable) {
            log("hook View.dispatchTouchEvent failed", throwable);
        }
    }

    private static void hookPanelAutoReturnClicks(ClassLoader classLoader, ClassCatalog catalog) {
        if (panelAutoReturnHookInstalled) {
            return;
        }
        int hookCount = hookClipboardAutoReturnClick(classLoader, catalog);
        hookCount += hookEmojiAutoReturnClick(classLoader,
                "com.tencent.wetype.plugin.hld.emoji.u",
                "com.tencent.wetype.plugin.hld.emoji.b0",
                "com.tencent.wetype.plugin.hld.sticker.p",
                "com.tencent.wetype.plugin.hld.sticker.q",
                "com.tencent.wetype.plugin.hld.sticker.j");
        hookCount += hookEmojiContentPerformClick();
        panelAutoReturnHookInstalled = hookCount > 0;
    }

    private static int hookClipboardAutoReturnClick(ClassLoader classLoader, ClassCatalog catalog) {
        Class<?> clazz = findClassSafe("com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView", classLoader);
        if (clazz == null) {
            return 0;
        }
        int hookCount = 0;
        for (Method method : clazz.getDeclaredMethods()) {
            Class<?>[] params = method.getParameterTypes();
            if (method.getReturnType() != Void.TYPE
                    || params.length != 2
                    || params[1] != Integer.TYPE
                    || params[0].isPrimitive()
                    || !params[0].getName().startsWith("com.tencent.wetype.plugin.hld.clipboard.")) {
                continue;
            }
            if (hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_LOWEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Context context = contextFromClipboardObject(param.thisObject);
                    if (ActionConfig.getBooleanForHook(
                            ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
                            ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED)) {
                        Object firstArg = param.args != null && param.args.length > 0 ? param.args[0] : null;
                        pinClipboardRecordToTopFromCandidates(context, firstArg, param.thisObject);
                    }
                    if (ActionConfig.getBooleanForHook(
                            ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED,
                            ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED)) {
                        schedulePanelAutoReturn("clipboard");
                    }
                }
            })) {
                hookCount++;
                log("clipboard auto return hook installed: " + method);
            }
        }
        return hookCount;
    }

    private static void hookClipboardRecordViewHolderClick(ClassLoader classLoader, ClassCatalog catalog) {
        Set<Class<?>> classes = new LinkedHashSet<Class<?>>();
        Class<?> knownClass = findClassSafe("com.tencent.wetype.plugin.hld.clipboard.y", classLoader);
        if (knownClass != null) {
            classes.add(knownClass);
        }
        if (catalog != null) {
            for (String className : catalog.byPrefix("com.tencent.wetype.plugin.hld.clipboard.")) {
                Class<?> candidate = findClassSafe(className, classLoader);
                if (candidate != null && declaresOnClickView(candidate)) {
                    classes.add(candidate);
                }
            }
        }
        for (Class<?> clazz : classes) {
            for (Method method : clazz.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (!"onClick".equals(method.getName())
                        || method.getReturnType() != Void.TYPE
                        || params.length != 1
                        || !View.class.isAssignableFrom(params[0])) {
                    continue;
                }
                if (hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_LOWEST) {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        View clicked = param.args != null && param.args.length > 0 && param.args[0] instanceof View
                                ? (View) param.args[0]
                                : null;
                        if (findClipboardRecord(param.thisObject) == null) {
                            return;
                        }
                        if (ActionConfig.getBooleanForHook(
                                ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
                                ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED)) {
                            Context context = clicked != null ? clicked.getContext() : contextFromClipboardObject(param.thisObject);
                            pinClipboardRecordToTop(param.thisObject, context);
                        }
                        // Auto-return is deliberately handled only by ImeClipboardScrollView.m(),
                        // the host's stable record-commit callback. Generic ViewHolder onClick
                        // listeners also receive toolbar/function-button clicks on WeType 3.5.2.
                    }
                })) {
                    log("clipboard record auto return hook installed: " + method);
                }
            }
        }
    }

    private static boolean declaresOnClickView(Class<?> clazz) {
        if (clazz == null) {
            return false;
        }
        for (Method method : clazz.getDeclaredMethods()) {
            Class<?>[] params = method.getParameterTypes();
            if ("onClick".equals(method.getName())
                    && method.getReturnType() == Void.TYPE
                    && params.length == 1
                    && View.class.isAssignableFrom(params[0])) {
                return true;
            }
        }
        return false;
    }

    private static boolean pinClipboardRecordToTopFromCandidates(Context context, Object... candidates) {
        if (candidates == null) {
            return false;
        }
        for (Object candidate : candidates) {
            if (pinClipboardRecordToTop(candidate, context)) {
                return true;
            }
        }
        return false;
    }

    private static Context contextFromClipboardObject(Object source) {
        if (source instanceof View) {
            return ((View) source).getContext();
        }
        Object view = callMethodSafe(source, "t");
        if (view instanceof View) {
            return ((View) view).getContext();
        }
        return imeService;
    }

    private static boolean pinClipboardRecordToTop(Object holder, Context context) {
        if (holder == null) {
            return false;
        }
        try {
            Object record = findClipboardRecord(holder);
            if (record == null) {
                return false;
            }
            String content = clipboardRecordContent(record);
            if (content == null || content.length() == 0) {
                return false;
            }
            Object manager = clipboardDaoManager(record.getClass().getClassLoader());
            Object dao = manager == null ? null : callMethodSafe(manager, "a");
            if (dao == null) {
                dao = manager;
            }
            if (deleteClipboardRecordInDao(dao, record)) {
                scheduleClipboardContentReCopy(content, context);
                log("clipboard record deleted and copied again for pin-top");
                return true;
            }

            long oldTime = clipboardRecordTime(record);
            long now = hostCurrentTimeMillis(record.getClass().getClassLoader());
            if (now <= oldTime) {
                now = oldTime + 1L;
            }
            updateClipboardRecordTime(record, now);
            boolean updated = false;
            if (updateClipboardRecordInDao(dao, record)) {
                updated = true;
                log("clipboard record pinned to top");
            }
            boolean copied = scheduleClipboardContentReCopy(content, context);
            return updated || copied;
        } catch (Throwable throwable) {
            log("pin clipboard record failed", throwable);
            return false;
        }
    }

    private static boolean scheduleClipboardContentReCopy(final String content, Context context) {
        try {
            if (content == null || content.length() == 0) {
                return false;
            }
            final Context ctx = context != null ? context : imeService;
            if (ctx == null) {
                return false;
            }
            Object service = ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (!(service instanceof ClipboardManager)) {
                return false;
            }
            final ClipboardManager clipboard = (ClipboardManager) service;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip();
            }
            try {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""));
            } catch (Throwable throwable) {
                log("clear clipboard with empty clip failed", throwable);
            }
            Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        clipboard.setPrimaryClip(ClipData.newPlainText("", content));
                        log("clipboard record copied again for pin-top");
                    } catch (Throwable throwable) {
                        log("delayed copy clipboard record for pin-top failed", throwable);
                    }
                }
            }, 160L);
            return true;
        } catch (Throwable throwable) {
            log("copy clipboard record for pin-top failed", throwable);
            return false;
        }
    }

    private static Object findClipboardRecord(Object holder) {
        if (holder == null) {
            return null;
        }
        if (isClipboardRecordCandidate(holder)) {
            return holder;
        }
        Object genericRecord = null;
        try {
            Class<?> clazz = holder.getClass();
            while (clazz != null) {
                for (Field field : clazz.getDeclaredFields()) {
                    Class<?> type = field.getType();
                    if (type == null) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(holder);
                    if (value == null) {
                        continue;
                    }
                    if ("com.tencent.wetype.plugin.hld.clipboard.b0".equals(type.getName())) {
                        return value;
                    }
                    if (genericRecord == null && isClipboardRecordCandidate(value)) {
                        genericRecord = value;
                    }
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Throwable ignored) {
        }
        try {
            return XposedHelpers.getObjectField(holder, "f22483r");
        } catch (Throwable ignored) {
        }
        return genericRecord;
    }

    private static Object findClipboardRecordAtIndex(Object source, int index) {
        if (source == null || index < 0) {
            return null;
        }
        try {
            Class<?> clazz = source.getClass();
            while (clazz != null) {
                for (Field field : clazz.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(source);
                    Object record = clipboardRecordFromIndexedValue(value, index);
                    if (record != null) {
                        return record;
                    }
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object clipboardRecordFromIndexedValue(Object value, int index) {
        if (value == null || index < 0) {
            return null;
        }
        if (value instanceof Iterable) {
            int current = 0;
            for (Object item : (Iterable<?>) value) {
                Object record = isClipboardRecordCandidate(item) ? item : findClipboardRecord(item);
                if (record != null) {
                    if (current == index) {
                        return record;
                    }
                    current++;
                }
                if (current > index + 16) {
                    break;
                }
            }
            return null;
        }
        Class<?> valueClass = value.getClass();
        if (valueClass.isArray()) {
            int length = java.lang.reflect.Array.getLength(value);
            int current = 0;
            for (int i = 0; i < length; i++) {
                Object item = java.lang.reflect.Array.get(value, i);
                Object record = isClipboardRecordCandidate(item) ? item : findClipboardRecord(item);
                if (record != null) {
                    if (current == index) {
                        return record;
                    }
                    current++;
                }
                if (current > index + 16) {
                    break;
                }
            }
        }
        return null;
    }

    private static Object clipboardDaoManager(ClassLoader classLoader) {
        try {
            Class<?> managerClass = findClassSafe("com.tencent.wetype.plugin.hld.dao.c", classLoader);
            if (managerClass == null) {
                return null;
            }
            Object known = null;
            try {
                known = XposedHelpers.getStaticObjectField(managerClass, "f22766a");
            } catch (Throwable ignored) {
            }
            if (known != null) {
                return known;
            }
            for (Field field : managerClass.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                Class<?> type = field.getType();
                if (type == null || (!type.isAssignableFrom(managerClass) && !managerClass.isAssignableFrom(type))) {
                    continue;
                }
                field.setAccessible(true);
                Object value = field.get(null);
                if (value != null) {
                    return value;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean isClipboardRecordCandidate(Object value) {
        if (value == null
                || value instanceof View
                || value instanceof Context
                || value instanceof CharSequence
                || value instanceof java.util.Collection
                || value instanceof Map) {
            return false;
        }
        String className = value.getClass().getName();
        if (className == null || !className.startsWith("com.tencent.wetype.plugin.hld.clipboard.")) {
            return false;
        }
        String content = clipboardRecordContent(value);
        return content != null && content.length() > 0;
    }

    private static String clipboardRecordContent(Object record) {
        if (record == null) {
            return null;
        }
        Object contentObject = callMethodSafe(record, "a");
        if (contentObject instanceof String && ((String) contentObject).length() > 0) {
            return (String) contentObject;
        }
        try {
            Class<?> clazz = record.getClass();
            while (clazz != null) {
                for (Field field : clazz.getDeclaredFields()) {
                    if (field.getType() != String.class || Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(record);
                    if (value instanceof String && ((String) value).length() > 0) {
                        return (String) value;
                    }
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static long clipboardRecordTime(Object record) {
        Object oldTimeObject = callMethodSafe(record, "c");
        if (oldTimeObject instanceof Number) {
            return ((Number) oldTimeObject).longValue();
        }
        try {
            Class<?> clazz = record.getClass();
            while (clazz != null) {
                for (Field field : clazz.getDeclaredFields()) {
                    Class<?> type = field.getType();
                    if (Modifier.isStatic(field.getModifiers()) ||
                            (type != Long.TYPE && type != Long.class && type != Integer.TYPE && type != Integer.class)) {
                        continue;
                    }
                    field.setAccessible(true);
                    Object value = field.get(record);
                    if (value instanceof Number) {
                        long time = ((Number) value).longValue();
                        if (time > 946656000000L) {
                            return time;
                        }
                    }
                }
                clazz = clazz.getSuperclass();
            }
        } catch (Throwable ignored) {
        }
        return 0L;
    }

    private static boolean updateClipboardRecordTime(Object record, long timestamp) {
        if (invokeClipboardTimeSetter(record, "t", timestamp)) {
            return true;
        }
        try {
            for (Method method : record.getClass().getMethods()) {
                if (Modifier.isStatic(method.getModifiers())
                        || method.getParameterTypes().length != 1
                        || method.getName().length() > 2) {
                    continue;
                }
                Class<?> type = method.getParameterTypes()[0];
                if (type != Long.TYPE && type != Long.class && type != Integer.TYPE && type != Integer.class) {
                    continue;
                }
                if (invokeClipboardTimeSetter(record, method.getName(), timestamp)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean invokeClipboardTimeSetter(Object record, String methodName, long timestamp) {
        if (record == null || methodName == null) {
            return false;
        }
        for (Method method : record.getClass().getMethods()) {
            if (!methodName.equals(method.getName())
                    || Modifier.isStatic(method.getModifiers())
                    || method.getParameterTypes().length != 1) {
                continue;
            }
            Class<?> type = method.getParameterTypes()[0];
            if (type != Long.TYPE && type != Long.class && type != Integer.TYPE && type != Integer.class) {
                continue;
            }
            try {
                method.setAccessible(true);
                method.invoke(record, type == Integer.TYPE || type == Integer.class ? (int) timestamp : timestamp);
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    private static boolean updateClipboardRecordInDao(Object dao, Object record) {
        if (dao == null || record == null) {
            return false;
        }
        if (invokeClipboardDaoMethod(dao, record, "c")) {
            return true;
        }
        for (Method method : dao.getClass().getMethods()) {
            if (Modifier.isStatic(method.getModifiers())
                    || method.getParameterTypes().length != 1
                    || method.getName().length() > 2) {
                continue;
            }
            Class<?> param = method.getParameterTypes()[0];
            if (!param.isAssignableFrom(record.getClass())) {
                continue;
            }
            if (invokeClipboardDaoMethod(dao, record, method.getName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean deleteClipboardRecordInDao(Object dao, Object record) {
        if (dao == null || record == null) {
            return false;
        }
        if (invokeAnnotatedClipboardDaoMethod(dao, record, "androidx.room.Delete")) {
            return true;
        }
        String[] preferredNames = {"delete", "remove"};
        for (String name : preferredNames) {
            if (invokeClipboardDaoMethod(dao, record, name)) {
                return true;
            }
        }
        for (Method method : dao.getClass().getMethods()) {
            if (Modifier.isStatic(method.getModifiers())
                    || method.getParameterTypes().length != 1
                    || method.getName().length() > 2
                    || method.getName().equals("c")) {
                continue;
            }
            Class<?> param = method.getParameterTypes()[0];
            if (!param.isAssignableFrom(record.getClass())) {
                continue;
            }
            Class<?> returnType = method.getReturnType();
            if (returnType != Integer.TYPE
                    && returnType != Integer.class
                    && returnType != Void.TYPE) {
                continue;
            }
            if (invokeClipboardDaoMethod(dao, record, method.getName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean invokeAnnotatedClipboardDaoMethod(Object dao, Object record, String annotationName) {
        if (dao == null || record == null || annotationName == null) {
            return false;
        }
        for (Method method : dao.getClass().getMethods()) {
            if (Modifier.isStatic(method.getModifiers())
                    || method.getParameterTypes().length != 1) {
                continue;
            }
            Class<?> param = method.getParameterTypes()[0];
            if (!param.isAssignableFrom(record.getClass())) {
                continue;
            }
            if (!hasMethodAnnotation(method, annotationName)) {
                continue;
            }
            if (invokeClipboardDaoMethod(dao, record, method.getName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasMethodAnnotation(Method method, String annotationName) {
        if (method == null || annotationName == null) {
            return false;
        }
        if (methodHasDirectAnnotation(method, annotationName)) {
            return true;
        }
        Class<?> owner = method.getDeclaringClass();
        Class<?>[] params = method.getParameterTypes();
        while (owner != null) {
            for (Class<?> iface : owner.getInterfaces()) {
                if (interfaceMethodHasAnnotation(iface, method.getName(), params, annotationName)) {
                    return true;
                }
            }
            owner = owner.getSuperclass();
        }
        return false;
    }

    private static boolean interfaceMethodHasAnnotation(
            Class<?> iface,
            String methodName,
            Class<?>[] params,
            String annotationName) {
        if (iface == null) {
            return false;
        }
        try {
            Method candidate = iface.getMethod(methodName, params);
            if (methodHasDirectAnnotation(candidate, annotationName)) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        for (Class<?> parent : iface.getInterfaces()) {
            if (interfaceMethodHasAnnotation(parent, methodName, params, annotationName)) {
                return true;
            }
        }
        return false;
    }

    private static boolean methodHasDirectAnnotation(Method method, String annotationName) {
        java.lang.annotation.Annotation[] annotations = method.getAnnotations();
        for (java.lang.annotation.Annotation annotation : annotations) {
            if (annotation == null || annotation.annotationType() == null) {
                continue;
            }
            if (annotationName.equals(annotation.annotationType().getName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean invokeClipboardDaoMethod(Object dao, Object record, String methodName) {
        if (dao == null || record == null || methodName == null) {
            return false;
        }
        for (Method method : dao.getClass().getMethods()) {
            if (!methodName.equals(method.getName())
                    || Modifier.isStatic(method.getModifiers())
                    || method.getParameterTypes().length != 1) {
                continue;
            }
            Class<?> param = method.getParameterTypes()[0];
            if (!param.isAssignableFrom(record.getClass())) {
                continue;
            }
            try {
                method.setAccessible(true);
                Object result = method.invoke(dao, record);
                Class<?> returnType = method.getReturnType();
                if ((returnType == Integer.TYPE || returnType == Integer.class)
                        && result instanceof Number) {
                    return ((Number) result).intValue() > 0;
                }
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    private static long hostCurrentTimeMillis(ClassLoader classLoader) {
        try {
            Class<?> timeClass = findClassSafe("com.tencent.mm.model.a", classLoader);
            if (timeClass != null) {
                Object companion = XposedHelpers.getStaticObjectField(timeClass, "f14235a");
                Object value = callMethodSafe(companion, "d");
                if (value instanceof Number) {
                    return ((Number) value).longValue();
                }
            }
        } catch (Throwable ignored) {
        }
        return System.currentTimeMillis();
    }

    private static int hookEmojiAutoReturnClick(ClassLoader classLoader, String... classNames) {
        if (classNames == null) {
            return 0;
        }
        int hookCount = 0;
        for (String className : classNames) {
            Class<?> clazz = findClassSafe(className, classLoader);
            if (clazz == null) {
                continue;
            }
            for (Method method : clazz.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (!"onClick".equals(method.getName())
                        || method.getReturnType() != Void.TYPE
                        || params.length != 1
                        || !View.class.isAssignableFrom(params[0])) {
                    continue;
                }
                if (hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_LOWEST) {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        View clicked = param.args != null && param.args.length > 0 && param.args[0] instanceof View
                                ? (View) param.args[0] : null;
                        if (!isViewResourceEntryName(clicked, "ime_click_emoji")) {
                            return;
                        }
                        if (ActionConfig.getBooleanForHook(
                                ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED,
                                ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED)) {
                            schedulePanelAutoReturn("emoji");
                        }
                    }
                })) {
                    hookCount++;
                    log("emoji auto return hook installed: " + method);
                }
            }
        }
        return hookCount;
    }

    private static int hookEmojiContentPerformClick() {
        try {
            Method method = View.class.getDeclaredMethod("performClick");
            if (hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_LOWEST) {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    View clicked = param.thisObject instanceof View ? (View) param.thisObject : null;
                    if (!isViewResourceEntryName(clicked, "ime_click_emoji")) return;
                    if (ActionConfig.getBooleanForHook(
                            ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED,
                            ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED)) {
                        schedulePanelAutoReturn("emoji");
                    }
                }
            })) {
                return 1;
            }
        } catch (Throwable throwable) {
            log("emoji performClick hook failed", throwable);
        }
        return 0;
    }

    private static boolean isViewResourceEntryName(View view, String... names) {
        if (view == null || names == null) {
            return false;
        }
        try {
            int id = view.getId();
            if (id == View.NO_ID) {
                return false;
            }
            String entryName = view.getResources().getResourceEntryName(id);
            if (entryName == null) {
                return false;
            }
            for (String name : names) {
                if (entryName.equals(name)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void schedulePanelAutoReturn(String reason) {
        long now = System.currentTimeMillis();
        if (now - lastPanelAutoReturnMs >= 0L && now - lastPanelAutoReturnMs < 180L) {
            return;
        }
        lastPanelAutoReturnMs = now;
        InputMethodService service = imeService;
        if (service == null) {
            return;
        }
        log("panel auto return reason=" + reason);
        ActionExecutor.returnToMainKeyboardDelayed(service, 16L);
    }

    private static void hookCustomHaptics(ClassLoader classLoader) {
        if (hapticHookInstalled) {
            return;
        }
        Class<?> rootClass = findClassSafe(WETYPE_ROOT_VIEW_CLASS, classLoader);
        if (rootClass == null) {
            return;
        }
        try {
            Method method = rootClass.getDeclaredMethod("dispatchTouchEvent", MotionEvent.class);
            if (hookMethodOnce(method, new XC_MethodHook(XCallback.PRIORITY_HIGHEST) {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    View view = param.thisObject instanceof View ? (View) param.thisObject : null;
                    MotionEvent event = param.args != null && param.args.length > 0 && param.args[0] instanceof MotionEvent
                            ? (MotionEvent) param.args[0]
                            : null;
                    maybePerformCustomHaptic(view, event);
                }
            })) {
                hapticHookInstalled = true;
                log("custom haptic hook installed: " + method);
            }
        } catch (Throwable throwable) {
            log("hook custom haptics failed", throwable);
        }
    }

    private static void maybePerformCustomHaptic(View view, MotionEvent event) {
        if (view == null || event == null || !isModuleActivated()) {
            return;
        }
        if (!ActionConfig.getBooleanForHook(ActionConfig.KEY_HAPTIC_ENABLED,
                ActionConfig.DEFAULT_HAPTIC_ENABLED)) {
            return;
        }
        int action = event.getActionMasked();
        boolean isDown;
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
            isDown = true;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            isDown = false;
        } else {
            return;
        }
        int mode = ActionConfig.getIntForHook(
                isDown ? ActionConfig.KEY_HAPTIC_DOWN_MODE : ActionConfig.KEY_HAPTIC_UP_MODE,
                isDown ? ActionConfig.DEFAULT_HAPTIC_DOWN_MODE : ActionConfig.DEFAULT_HAPTIC_UP_MODE);
        if (mode <= 0) {
            return;
        }
        if (mode == 1) {
            int style = ActionConfig.getIntForHook(
                    isDown ? ActionConfig.KEY_HAPTIC_DOWN_SYSTEM_STYLE : ActionConfig.KEY_HAPTIC_UP_SYSTEM_STYLE,
                    isDown ? ActionConfig.DEFAULT_HAPTIC_DOWN_SYSTEM_STYLE : ActionConfig.DEFAULT_HAPTIC_UP_SYSTEM_STYLE);
            try {
                view.performHapticFeedback(ActionConfig.hapticConstantForIndex(style));
            } catch (Throwable ignored) {
            }
            return;
        }
        if (mode == 2) {
            int duration = ActionConfig.getIntForHook(
                    isDown ? ActionConfig.KEY_HAPTIC_DOWN_DURATION_MS : ActionConfig.KEY_HAPTIC_UP_DURATION_MS,
                    isDown ? ActionConfig.DEFAULT_HAPTIC_DOWN_DURATION_MS : ActionConfig.DEFAULT_HAPTIC_UP_DURATION_MS);
            int strength = ActionConfig.getIntForHook(
                    isDown ? ActionConfig.KEY_HAPTIC_DOWN_STRENGTH : ActionConfig.KEY_HAPTIC_UP_STRENGTH,
                    isDown ? ActionConfig.DEFAULT_HAPTIC_DOWN_STRENGTH : ActionConfig.DEFAULT_HAPTIC_UP_STRENGTH);
            vibrateCompat(view, duration, strength);
        }
    }

    private static void vibrateCompat(View view, int durationMs, int amplitude) {
        try {
            Vibrator vibrator = (Vibrator) view.getContext().getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) {
                return;
            }
            long duration = Math.max(1L, Math.min(200L, durationMs));
            int strength = Math.max(1, Math.min(255, amplitude));
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(duration, strength));
            } else {
                vibrator.vibrate(duration);
            }
        } catch (Throwable throwable) {
            log("perform custom haptic failed", throwable);
        }
    }

    private static boolean handleActionMoveBeforeOriginal(View view, MotionEvent event) {
        // 高频 MOVE 保持零处理：按下时锁定 keyId，抬起时一次性按起点判断。
        // 之前 MOVE 阶段横向越界会把自然斜滑标记 invalid，导致“滑了但没反应”。
        return false;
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
        if (state.invalid) {
            return false;
        }
        long duration = Math.max(0L, event.getEventTime() - state.downTime);
        if (duration > 2000L) {
            return false;
        }
        int pointerIndex = event.findPointerIndex(state.pointerId);
        if (pointerIndex < 0) {
            pointerIndex = event.getActionIndex();
        }
        int configured = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_THRESHOLD_DP,
                ActionConfig.DEFAULT_SWIPE_THRESHOLD_DP);
        String keyId = state.keyId;
        if (keyId == null) {
            keyId = LayoutKeyLocator.locate(view, state.startX, state.startY);
        }
        float currentX = event.getX(pointerIndex);
        float currentY = event.getY(pointerIndex);
        if (!isMostlyVerticalSwipe(view, currentX, state.startX, currentY - state.startY)) {
            return false;
        }
        float keyHeight = state.estimatedKeyHeight > 1f ? state.estimatedKeyHeight : estimateKeyHeight(view, keyId);
        int threshold = swipeThresholdPx(view, configured, keyHeight);
        if (tryCommitQwertyCommaPeriod(view, keyId, state.startX, state.startY, currentY,
                qwertyPunctuationUpThresholdPx(view, threshold, keyHeight))) {
            cancelKeyboardTouch(view, event);
            clearPressedState(view);
            return true;
        }
        keyId = normalizeKeyIdForKeyboard(view, keyId);
        if (keyId == null) {
            return false;
        }
        if (tryCommitCustomQwertyUpSymbol(view, keyId, currentY, state.startY, threshold)) {
            cancelKeyboardTouch(view, event);
            clearPressedState(view);
            return true;
        }
        float distance = swipeDistance(keyId, currentY, state.startY);
        if (distance < threshold) {
            return false;
        }
        if (distance > Math.max(1f, keyHeight) * 4.0f) {
            return false;
        }
        String action = ActionConfig.getActionForHook(keyId);
        if ("none".equals(action)) {
            log("swipe ignored key=" + keyId);
            // Unconfigured upward swipes may be native alternate symbols, such as qwerty comma to period.
            if (isUpSwipe(currentY, state.startY)) {
                return false;
            }
            if (isStrokeKeyboard(view)) {
                return false;
            }
            // 已达到有效下滑阈值但该键未配置动作时，也拦截原生 UP，避免平板横屏下
            // 原生键盘在 MOVE 阶段串到相邻键并弹出相邻键符号面板。
            cancelKeyboardTouch(view, event);
            clearPressedState(view);
            return true;
        }
        long now = System.currentTimeMillis();
        if (now - lastSwipeActionMs >= 0L && now - lastSwipeActionMs < 100L) {
            cancelKeyboardTouch(view, event);
            clearPressedState(view);
            return true;
        }
        lastSwipeActionMs = now;
        // 不再通过反射遍历键盘对象查找按键来关闭气泡；该路径在部分机型/布局上会带来约 1 秒迟钝感。
        // ACTION_CANCEL + 清 pressed 状态足以阻断原生输入并收起按下态。
        boolean done = executeSwipeAction(action, view);
        cancelKeyboardTouch(view, event);
        clearPressedState(view);
        log("swipe key=" + keyId + " action=" + action + " done=" + done);
        return done;
    }

    private static boolean isUpSwipe(float currentY, float startY) {
        return currentY < startY;
    }

    private static int qwertyPunctuationUpThresholdPx(View view, int threshold, float keyHeight) {
        int minPx = view == null ? 8 : dp(view, 8);
        int keyCap = Math.round(Math.max(1f, keyHeight) * 0.28f);
        if (keyCap <= 0) {
            return Math.max(minPx, threshold);
        }
        return Math.max(minPx, Math.min(threshold, keyCap));
    }

    private static boolean tryCommitQwertyCommaPeriod(Object source, String keyId, float startX,
                                                     float startY, float currentY, int threshold) {
        if (currentY >= startY) {
            return false;
        }
        float upDistance = startY - currentY;
        if (upDistance < Math.max(8, threshold)) {
            return false;
        }
        if (!isQwertyCommaPeriodKey(source, keyId, startX, startY)) {
            return false;
        }
        InputMethodService service = resolveImeService(source);
        if (service == null) {
            return false;
        }
        try {
            InputConnection ic = service.getCurrentInputConnection();
            boolean done = ic != null && ic.commitText("。", 1);
            if (done) {
                log("commit qwerty comma period key=" + keyId);
            }
            return done;
        } catch (Throwable throwable) {
            log("commit qwerty comma period failed", throwable);
            return false;
        }
    }

    private static boolean isQwertyCommaPeriodKey(Object source, String keyId, float startX, float startY) {
        if (isStrokeKeyboard(source)) {
            return false;
        }
        String normalized = normalizeKeyId(keyId);
        if (normalized != null) {
            String value = normalized.trim().toLowerCase(Locale.ROOT);
            if (value.startsWith("s7_")) {
                return false;
            }
            if ("dot".equals(value)
                    || "comma".equals(value)
                    || "period".equals(value)
                    || "s2_key_dot".equals(value)
                    || "s2_key_comma".equals(value)
                    || ",".equals(normalized)
                    || "，".equals(normalized)
                    || ".".equals(normalized)
                    || "。".equals(normalized)) {
                return true;
            }
        }
        return source instanceof View && isQwertyCommaPeriodGeometry((View) source, startX, startY);
    }

    private static boolean isQwertyCommaPeriodGeometry(View view, float x, float y) {
        if (view == null || !isQwertyKeyboardView(view)) {
            return false;
        }
        float width = Math.max(1f, view.getWidth());
        float height = Math.max(1f, view.getHeight());
        int row = (int) (y / (height / 4f));
        if (row != 3) {
            return false;
        }
        float unit = width / 10.0f;
        return x >= unit * 0.85f && x <= unit * 2.55f;
    }

    private static boolean tryCommitCustomQwertyUpSymbol(Object source, String keyId,
                                                        float currentY, float startY, int threshold) {
        if (currentY >= startY) {
            return false;
        }
        String normalizedKeyId = normalizeKeyId(keyId);
        if (!ActionConfig.isQwertyLetterKeyIdForHook(normalizedKeyId)) {
            return false;
        }
        float upDistance = startY - currentY;
        if (upDistance < Math.max(8, threshold)) {
            return false;
        }
        String symbol = ActionConfig.getQwertyUpSymbolForHook(normalizedKeyId);
        if (symbol == null || symbol.length() == 0) {
            return false;
        }
        String defaultSymbol = ActionConfig.defaultQwertyUpSymbol(normalizedKeyId);
        if (symbol.equals(defaultSymbol)) {
            return false;
        }
        InputMethodService service = resolveImeService(source);
        if (service == null) {
            return false;
        }
        try {
            InputConnection ic = service.getCurrentInputConnection();
            boolean done = ic != null && ic.commitText(symbol, 1);
            if (done) {
                log("commit custom qwerty up symbol key=" + normalizedKeyId + " symbol=" + symbol);
            }
            return done;
        } catch (Throwable throwable) {
            log("commit custom qwerty up symbol failed", throwable);
            return false;
        }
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

    private static boolean isMostlyVerticalSwipe(View view, float currentX, float startX, float deltaY) {
        float deltaX = Math.abs(currentX - startX);
        float absDeltaY = Math.abs(deltaY);
        int tolerance = horizontalSwipeTolerance(view);
        return deltaX <= tolerance || (absDeltaY > 0f && deltaX <= absDeltaY * 1.35f);
    }

    private static int horizontalSwipeTolerance(View view) {
        return Math.max(dp(view, 36), Math.round(view.getWidth() * 0.12f));
    }

    private static int swipeThresholdPx(View view, int configuredDp, float keyHeight) {
        int configured = Math.max(1, Math.min(160, configuredDp));
        int configuredPx = dp(view, configured);
        boolean stroke = isStrokeKeyboard(view);
        int minPx = dp(view, stroke ? 6 : 8);
        return Math.max(minPx, configuredPx);
    }

    private static float estimateKeyHeight(View view, String keyId) {
        if (view == null) {
            return 1f;
        }
        int rows = 4;
        return Math.max(1f, view.getHeight() / (float) rows);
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
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.contains("handwrite") || lower.contains("handwriting")) {
            return false;
        }
        if (!name.startsWith("com.tencent.wetype.plugin.hld.keyboard.selfdraw.")) {
            return false;
        }
        return name.contains("QwertyKeyboard")
                || name.contains("T9Keyboard")
                || name.contains("NumberKeyboard")
                || name.endsWith(".S1ChineseT9Keyboard")
                || name.endsWith(".S2ChineseQwertyKeyboard")
                || name.endsWith(".S3EnglishQwertyKeyboard")
                || name.endsWith(".S4NumberKeyboard")
                || name.endsWith(".S7StrokeT9Keyboard")
                || name.endsWith(".S8DoublePinT9Keyboard")
                || name.endsWith(".S9DoublePinQwertyKeyboard")
                || name.endsWith(".S17WuBiQwertyKeyboard")
                || name.endsWith(".S26PureNumberKeyboard");
    }

    private static boolean isQwertyKeyboardView(View view) {
        if (view == null) {
            return false;
        }
        String name = view.getClass().getName();
        return name.contains("QwertyKeyboard")
                || name.endsWith(".S2ChineseQwertyKeyboard")
                || name.endsWith(".S3EnglishQwertyKeyboard")
                || name.endsWith(".S9DoublePinQwertyKeyboard")
                || name.endsWith(".S17WuBiQwertyKeyboard");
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

    private static View getKeyView(Object key) {
        try {
            Object value = XposedHelpers.callMethod(key, "B");
            if (value instanceof View) {
                return (View) value;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static int keyLabelColor(View view) {
        boolean night = false;
        try {
            if (view != null) {
                int mode = view.getContext().getResources().getConfiguration().uiMode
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
        String configured = ActionConfig.getStringForHook(
                night ? ActionConfig.KEY_SWIPE_LABEL_COLOR_DARK : ActionConfig.KEY_SWIPE_LABEL_COLOR_LIGHT,
                night ? ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK : ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT);
        try {
            return Color.parseColor(configured);
        } catch (Throwable ignored) {
            try {
                return Color.parseColor(night ? ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_DARK : ActionConfig.DEFAULT_SWIPE_LABEL_COLOR_LIGHT);
            } catch (Throwable ignoredAgain) {
                return night ? Color.WHITE : 0xD2181C22;
            }
        }
    }

    private static int keyLabelColor(Object key) {
        return keyLabelColor(getKeyView(key));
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
        long downTime;
        String keyId;
        boolean cancelSent;
        boolean invalid;
        float estimatedKeyHeight;
    }
}
