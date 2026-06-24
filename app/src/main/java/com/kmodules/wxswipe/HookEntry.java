package com.kevcore.wetyper;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.content.res.Resources;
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
        PersonalizationDelegate.handleLoadPackage(lpparam);
        log("loaded " + lpparam.packageName);
        ClassCatalog catalog = ClassCatalog.from(
                lpparam.appInfo == null ? null : lpparam.appInfo.sourceDir,
                lpparam.appInfo == null ? null : lpparam.appInfo.splitSourceDirs,
                lpparam.classLoader);
        hookApplicationAttach();
        hookImeService(lpparam.classLoader, catalog);
        hookExactKeyboardMethods(lpparam.classLoader, catalog);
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

    private static void hookExactKeyboardMethods(ClassLoader classLoader, ClassCatalog catalog) {
        // Keep the keyboard startup path conservative. Broad selfdraw method hooks can
        // interfere with IME initialization on some WeChat Keyboard builds.
        exactHookInstalled = false;
    }

    private static void hookApplicationAttach() {
        try {
            XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    if (param.args != null && param.args.length > 0 && param.args[0] instanceof Context) {
                        ActionConfig.bindHookContext((Context) param.args[0]);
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
        pollConfigVersion();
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
        pollConfigVersion();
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
        int distance = currentY - (Integer) startY;
        if (distance < 16) {
            return false;
        }
        dismissKeyPopup(key);
        return distance >= 50;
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
        int distance = currentY - (Integer) startY;
        if (distance < 60) {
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
        float configuredTextSize = ActionConfig.getIntForHook(ActionConfig.KEY_SWIPE_LABEL_TEXT_SIZE,
                ActionConfig.DEFAULT_SWIPE_LABEL_TEXT_SIZE) * scaledDensity;
        float minTextSize = 8f * scaledDensity;
        float textSize = Math.max(minTextSize, Math.min(configuredTextSize, rect.height() * 0.42f));
        paint.setTextSize(textSize);
        while (paint.measureText(label) > rect.width() * 0.82f && textSize > minTextSize) {
            textSize -= scaledDensity;
            paint.setTextSize(textSize);
        }
        Paint.FontMetrics metrics = paint.getFontMetrics();
        float x = rect.centerX();
        float y = rect.top + rect.height() * 0.88f - (metrics.ascent + metrics.descent) / 2f;
        y = Math.min(y, rect.bottom - Math.max(1f, rect.height() * 0.03f) - metrics.descent);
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
                    ActionConfig.applyConfigExtras(service, intent);
                    ActionConfig.forceReloadForHook();
                    invalidateImeWindow(service);
                    sendActivationHeartbeat(service, ActionConfig.ACTION_RESTART_IME.equals(action)
                            ? "config reloaded, restart requested"
                            : "config reloaded");
                    if (ActionConfig.ACTION_RESTART_IME.equals(action)) {
                        try {
                            service.requestHideSelf(0);
                        } catch (Throwable ignored) {
                        }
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
                    pollConfigVersion();
                    MotionEvent event = (MotionEvent) param.args[0];
                    int action = event.getActionMasked();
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
        float dy = event.getY(pointerIndex) - state.startY;
        if (dy < dp(view, 16)) {
            return false;
        }
        String keyId = state.keyId;
        if (keyId == null) {
            keyId = LayoutKeyLocator.locate(view, state.startX, state.startY);
            state.keyId = keyId;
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
        float dy = event.getY(pointerIndex) - state.startY;
        int threshold = Math.max(dp(view, 60), Math.round(view.getHeight() * 0.12f));
        if (dy < threshold) {
            return false;
        }
        String keyId = state.keyId;
        if (keyId == null) {
            keyId = LayoutKeyLocator.locate(view, state.startX, state.startY);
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
        return night ? Color.argb(230, 255, 255, 255) : Color.argb(210, 24, 28, 34);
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
