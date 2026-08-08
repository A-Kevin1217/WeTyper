package com.kevcore.wetyper;

import android.content.Context;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

final class ActionExecutor {
    private static volatile String[] pendingPanelReturnKeyboardNeedles;

    private ActionExecutor() {
    }

    static boolean execute(String action, InputMethodService service) {
        return execute(action, service, null, true);
    }

    static boolean execute(String action, InputMethodService service, View sourceView) {
        return execute(action, service, sourceView, true);
    }

    private static boolean execute(final String requestedAction, final InputMethodService service,
                                   final View sourceView, boolean allowDelayedRetry) {
        final String action = ActionConfig.normalizeAction(requestedAction);
        if ("none".equals(action) || service == null) {
            return false;
        }
        InputConnection ic = getInputConnection(service);
        if (ic == null && !"imepicker".equals(action) && !"modulesettings".equals(action)
                && !"moveselect".equals(action) && !isInternalPanelAction(action)) {
            return false;
        }
        try {
            if (isInternalPanelAction(action)) {
                rememberPanelReturnKeyboard(sourceView);
            }
            if (needsEditorContent(action)) {
                boolean hadEditorText = hasEditorText(ic);
                if (!hadEditorText && handleInternalComposingAction(action, service, ic)) {
                    return true;
                }
                ic = ensureEditorContent(service, ic);
                if (ic == null) {
                    return false;
                }
                if (!hadEditorText && allowDelayedRetry && !hasEditorText(ic)) {
                    retryAfterComposingCommit(action, service);
                    return true;
                }
            }
            switch (action) {
                case "copy":
                    return copySelection(service, ic);
                case "copyall":
                    return copyAll(service, ic);
                case "cut":
                    return cutSelection(service, ic);
                case "cutall":
                    return cutAll(service, ic);
                case "paste":
                    return pasteText(service, ic)
                            || ic.performContextMenuAction(android.R.id.paste)
                            || sendCtrlKey(ic, KeyEvent.KEYCODE_V);
                case "selectall":
                    return selectAllReliable(ic);
                case "selectbefore":
                    return selectBefore(ic);
                case "selectafter":
                    return selectAfter(ic);
                case "parastart":
                    return moveToParagraphStart(ic);
                case "paraend":
                    return moveToParagraphEnd(ic);
                case "clipboard":
                    return openClipboardOrPhrasePanel(service, 0);
                case "commonphrase":
                    return openClipboardOrPhrasePanel(service, 1);
                case "emojipanel":
                    return openKeyboardPanel(service, "S11", "s11emojikeyboard", "emojikeyboard", "emoji", "emoticon", "face")
                            || openNamedPanel(service, "emoji", "emoticon", "face");
                case "symbolpanel":
                    return openKeyboardPanelByNeedles(service,
                            new String[]{"s5symbolkeyboard", "symbolkeyboard", "symbol", "sym"},
                            new String[]{"number", "pure", "digit"})
                            || openNamedPanel(service, "symbol", "sym");
                case "numberpanel":
                    return openKeyboardPanel(service, "S4", "s4numberkeyboard", "numberkeyboard", "number", "digit")
                            || openKeyboardPanel(service, "S26", "s26purenumberkeyboard", "purenumber", "pure", "digit")
                            || openNamedPanel(service, "number", "digit", "num");
                case "modulesettings":
                    return openModuleSettings(service);
                case "imepicker":
                    return showInputMethodPicker(service);
                case "moveselect":
                    View overlaySource = sourceView;
                    if (overlaySource == null) {
                        try {
                            overlaySource = service.getWindow().getWindow().getDecorView();
                        } catch (Throwable ignored) {
                        }
                    }
                    return ModernMoveSelectOverlay.activate(overlaySource, service);
                default:
                    return false;
            }
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("execute " + action + " failed", throwable);
            return false;
        }
    }

    private static InputConnection getInputConnection(InputMethodService service) {
        try {
            Method method = service.getClass().getMethod("A", boolean.class);
            Object value = method.invoke(service, true);
            if (value instanceof InputConnection) {
                return (InputConnection) value;
            }
        } catch (Throwable ignored) {
        }
        for (Method method : service.getClass().getMethods()) {
            Class<?>[] params = method.getParameterTypes();
            if ((params.length == 0 || (params.length == 1 && params[0] == Boolean.TYPE))
                    && InputConnection.class.isAssignableFrom(method.getReturnType())
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    Object value = params.length == 0 ? method.invoke(service) : method.invoke(service, true);
                    if (value instanceof InputConnection) {
                        return (InputConnection) value;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return service.getCurrentInputConnection();
    }

    private static boolean showInputMethodPicker(final InputMethodService service) {
        try {
            if (tryShowInputMethodPicker(service)) {
                return true;
            }
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    tryShowInputMethodPicker(service);
                }
            });
            return true;
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("show ime picker failed", throwable);
            return false;
        }
    }

    private static boolean tryShowInputMethodPicker(InputMethodService service) {
        try {
            Method method = service.getClass().getMethod("showInputMethodPicker");
            method.invoke(service);
            return true;
        } catch (Throwable ignored) {
        }
        try {
            Method method = InputMethodService.class.getDeclaredMethod("showInputMethodPicker");
            method.setAccessible(true);
            method.invoke(service);
            return true;
        } catch (Throwable ignored) {
        }
        try {
            Context context = getImeContext(service);
            InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showInputMethodPicker();
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            InputMethodManager imm = (InputMethodManager) service.getSystemService(Context.INPUT_METHOD_SERVICE);
            Method method = InputMethodManager.class.getMethod("showInputMethodPicker");
            method.invoke(imm);
            return true;
        } catch (Throwable ignored) {
        }
        try {
            service.startActivity(new android.content.Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Context getImeContext(InputMethodService service) {
        try {
            Method method = service.getClass().getMethod("l0");
            Object value = method.invoke(service);
            if (value instanceof Context) {
                return (Context) value;
            }
        } catch (Throwable ignored) {
        }
        for (Method method : service.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && Context.class.isAssignableFrom(method.getReturnType())
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    Object value = method.invoke(service);
                    if (value instanceof Context) {
                        return (Context) value;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return service;
    }

    private static boolean needsEditorContent(String action) {
        return "copy".equals(action)
                || "copyall".equals(action)
                || "cut".equals(action)
                || "cutall".equals(action)
                || "selectall".equals(action)
                || "selectbefore".equals(action)
                || "selectafter".equals(action);
    }

    private static boolean isInternalPanelAction(String action) {
        return "clipboard".equals(action)
                || "commonphrase".equals(action)
                || "emojipanel".equals(action)
                || "symbolpanel".equals(action)
                || "numberpanel".equals(action);
    }

    private static InputConnection ensureEditorContent(InputMethodService service, InputConnection ic) {
        if (ic == null || hasEditorText(ic)) {
            return ic;
        }
        finishImeComposingText(service, ic);
        InputConnection refreshed = getInputConnection(service);
        return refreshed == null ? ic : refreshed;
    }

    private static void retryAfterComposingCommit(final String action, final InputMethodService service) {
        try {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    execute(action, service, null, false);
                }
            }, 80L);
        } catch (Throwable ignored) {
        }
    }

    private static boolean handleInternalComposingAction(String action, InputMethodService service, InputConnection ic) {
        if (!"copy".equals(action)
                && !"copyall".equals(action)
                && !"cut".equals(action)
                && !"cutall".equals(action)) {
            return false;
        }
        CharSequence composing = getInternalComposingText(service);
        if (composing == null || composing.length() == 0) {
            return false;
        }
        if (!copyText(service, composing)) {
            return false;
        }
        if ("cut".equals(action) || "cutall".equals(action)) {
            clearInternalComposingText(service, ic);
        }
        return true;
    }

    private static CharSequence getInternalComposingText(InputMethodService service) {
        CharSequence complex = getComplexComposingText(service);
        if (complex != null && complex.length() > 0) {
            return complex;
        }
        try {
            Method method = service.getClass().getDeclaredMethod("w0", service.getClass());
            method.setAccessible(true);
            Object value = method.invoke(null, service);
            if (value instanceof CharSequence) {
                return (CharSequence) value;
            }
        } catch (Throwable ignored) {
        }
        try {
            Field field = service.getClass().getDeclaredField("B");
            field.setAccessible(true);
            Object value = field.get(service);
            if (value instanceof CharSequence) {
                return (CharSequence) value;
            }
        } catch (Throwable ignored) {
        }
        return getComposingTextFromFields(service);
    }

    private static CharSequence getComposingTextFromFields(InputMethodService service) {
        for (Field field : service.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            try {
                field.setAccessible(true);
                Object value = field.get(service);
                if (value instanceof CharSequence && ((CharSequence) value).length() > 0) {
                    return (CharSequence) value;
                }
                CharSequence text = getTextFromComposingHandler(value);
                if (text != null && text.length() > 0) {
                    return text;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static CharSequence getComplexComposingText(InputMethodService service) {
        try {
            Field field = service.getClass().getDeclaredField("C");
            field.setAccessible(true);
            Object handler = field.get(service);
            if (handler == null) {
                return null;
            }
            return getTextFromComposingHandler(handler);
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static CharSequence getTextFromComposingHandler(Object handler) {
        if (handler == null) {
            return null;
        }
        CharSequence value = callCharSequence(handler, "v");
        if (value != null && value.length() > 0) {
            return value.toString().replaceAll("\\s", "");
        }
        value = callCharSequence(handler, "r");
        if (value != null && value.length() > 0) {
            return value;
        }
        for (Method method : handler.getClass().getMethods()) {
            if (method.getParameterTypes().length == 0
                    && CharSequence.class.isAssignableFrom(method.getReturnType())
                    && !Modifier.isStatic(method.getModifiers())) {
                try {
                    value = (CharSequence) method.invoke(handler);
                    if (value != null && value.length() > 0) {
                        return value;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static CharSequence callCharSequence(Object receiver, String methodName) {
        try {
            Method method = receiver.getClass().getMethod(methodName);
            Object value = method.invoke(receiver);
            return value instanceof CharSequence ? (CharSequence) value : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean copyText(InputMethodService service, CharSequence text) {
        try {
            if (!TextSelectionSafetyPolicy.INSTANCE.isSafeClipboardPayload(text)) {
                return false;
            }
            ClipboardManager clipboard = (ClipboardManager) service.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) {
                return false;
            }
            clipboard.setPrimaryClip(ClipData.newPlainText("text", text));
            return true;
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("copy composing failed", throwable);
            return false;
        }
    }

    private static void clearInternalComposingText(InputMethodService service, InputConnection ic) {
        if (resetInternalComposingState(service)) {
            return;
        }
        try {
            Field field = service.getClass().getDeclaredField("C");
            field.setAccessible(true);
            Object handler = field.get(service);
            if (handler != null) {
                Method method = handler.getClass().getMethod("f");
                method.invoke(handler);
            }
            field.set(service, null);
        } catch (Throwable ignored) {
        }
        try {
            Field field = service.getClass().getDeclaredField("B");
            field.setAccessible(true);
            field.set(service, null);
        } catch (Throwable ignored) {
        }
        clearComposingFields(service);
    }

    private static void clearComposingFields(InputMethodService service) {
        for (Field field : service.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            try {
                field.setAccessible(true);
                Object value = field.get(service);
                if (value instanceof CharSequence) {
                    field.set(service, null);
                } else if (getTextFromComposingHandler(value) != null) {
                    callNoArgIfExists(value, "f");
                    field.set(service, null);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean resetInternalComposingState(InputMethodService service) {
        try {
            Method method = service.getClass().getDeclaredMethod("f2", String.class);
            method.setAccessible(true);
            method.invoke(service, "swipeCut");
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void callNoArgIfExists(Object receiver, String methodName) {
        if (receiver == null) {
            return;
        }
        try {
            Method method = receiver.getClass().getMethod(methodName);
            method.invoke(receiver);
        } catch (Throwable ignored) {
        }
    }

    private static boolean pasteText(InputMethodService service, InputConnection ic) {
        try {
            ClipboardManager clipboard = (ClipboardManager) service.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null || !clipboard.hasPrimaryClip()) {
                return false;
            }
            ClipData clip = clipboard.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                return false;
            }
            CharSequence text = clip.getItemAt(0).coerceToText(service);
            return text != null && text.length() > 0 && ic.commitText(text, 1);
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("paste text failed", throwable);
            return false;
        }
    }

    private static boolean copySelection(InputMethodService service, InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        if (text == null) return false;
        TextSelectionSafetyPolicy.ValidSelection selection =
                TextSelectionSafetyPolicy.INSTANCE.validSelection(
                        text.text, text.startOffset, text.selectionStart, text.selectionEnd);
        return selection != null && copyText(service, selection.getText());
    }

    private static boolean cutSelection(InputMethodService service, InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        if (text == null) return false;
        TextSelectionSafetyPolicy.ValidSelection selection =
                TextSelectionSafetyPolicy.INSTANCE.validSelection(
                        text.text, text.startOffset, text.selectionStart, text.selectionEnd);
        if (selection == null || !copyText(service, selection.getText())) return false;
        // Clipboard success precedes destructive editor mutation. The host/system cut action is
        // the only portable way to delete an active selection; commitText("", 1) is interpreted as
        // a literal numeric placeholder by some WeType editor bridges.
        try {
            if (ic.setSelection(selection.getStart(), selection.getEnd())
                    && ic.performContextMenuAction(android.R.id.cut)) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean copyAll(InputMethodService service, InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        if (text == null || !TextSelectionSafetyPolicy.INSTANCE.hasNonEmptyText(text.text)) {
            return false;
        }
        if (copyText(service, text.text)) {
            selectAllReliable(ic);
            return true;
        }
        return selectAllReliable(ic) && ic.performContextMenuAction(android.R.id.copy);
    }

    private static boolean cutAll(InputMethodService service, InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        if (text == null || !TextSelectionSafetyPolicy.INSTANCE.hasNonEmptyText(text.text)) {
            return false;
        }
        if (copyText(service, text.text)) {
            return selectAllReliable(ic) && ic.performContextMenuAction(android.R.id.cut);
        }
        return selectAllReliable(ic) && ic.performContextMenuAction(android.R.id.cut);
    }

    private static boolean selectAllReliable(InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        boolean selected = false;
        if (text != null && text.text != null && text.text.length() > 0) {
            try {
                selected = ic.setSelection(0, text.text.length());
            } catch (Throwable ignored) {
            }
        }
        if (!selected) {
            try {
                selected = ic.performContextMenuAction(android.R.id.selectAll);
            } catch (Throwable ignored) {
            }
        }
        return selected || sendCtrlKey(ic, KeyEvent.KEYCODE_A);
    }

    private static boolean sendCtrlKey(InputConnection ic, int keyCode) {
        try {
            long now = System.currentTimeMillis();
            boolean down = ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0,
                    KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON));
            boolean up = ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0,
                    KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON));
            return down || up;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean hasEditorText(InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        return text != null && text.text != null && text.text.length() > 0;
    }

    private static boolean hasValidNonEmptySelection(InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        return text != null && TextSelectionSafetyPolicy.INSTANCE.validSelection(
                text.text, text.startOffset, text.selectionStart, text.selectionEnd) != null;
    }

    private static ExtractedText getExtractedText(InputConnection ic) {
        if (ic == null) {
            return null;
        }
        try {
            return ic.getExtractedText(new ExtractedTextRequest(), 0);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void finishImeComposingText(InputMethodService service, InputConnection ic) {
        try {
            Method method = service.getClass().getMethod("finishComposingText");
            method.invoke(service);
            return;
        } catch (Throwable ignored) {
        }
        try {
            ic.finishComposingText();
        } catch (Throwable ignored) {
        }
    }

    private static boolean selectBefore(InputConnection ic) {
        ExtractedText text = ic.getExtractedText(new ExtractedTextRequest(), 0);
        if (text == null || text.selectionStart <= 0) {
            return false;
        }
        ic.setSelection(0, text.selectionStart);
        return true;
    }

    private static boolean selectAfter(InputConnection ic) {
        ExtractedText text = ic.getExtractedText(new ExtractedTextRequest(), 0);
        if (text == null || text.text == null || text.selectionEnd < 0) {
            return false;
        }
        ic.setSelection(text.selectionEnd, text.text.length());
        return true;
    }

    private static boolean moveToParagraphStart(InputConnection ic) {
        try {
            if (ic.setSelection(0, 0)) {
                ic.endBatchEdit();
                return true;
            }
        } catch (Throwable ignored) {
        }
        return sendNavigationKey(ic, KeyEvent.KEYCODE_MOVE_HOME);
    }

    private static boolean moveToParagraphEnd(InputConnection ic) {
        ExtractedText text = getExtractedText(ic);
        if (text == null || text.text == null) {
            return sendNavigationKey(ic, KeyEvent.KEYCODE_MOVE_END);
        }
        int end = text.text.length();
        try {
            if (ic.setSelection(end, end)) {
                ic.endBatchEdit();
                return true;
            }
        } catch (Throwable ignored) {
        }
        return sendNavigationKey(ic, KeyEvent.KEYCODE_MOVE_END);
    }

    private static boolean sendNavigationKey(InputConnection ic, int keyCode) {
        try {
            long now = System.currentTimeMillis();
            boolean down = ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
            boolean up = ic.sendKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
            return down || up;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean openModuleSettings(InputMethodService service) {
        try {
            Intent intent = new Intent()
                    .setClassName(ActionConfig.MODULE_PACKAGE, ActionConfig.MODULE_PACKAGE + ".SettingsActivity")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            service.startActivity(intent);
            return true;
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("open module settings failed", throwable);
            return false;
        }
    }

    private static boolean openClipboardOrPhrasePanel(InputMethodService service, int tabIndex) {
        if (openClipboardOrPhrasePanelLatest(service, tabIndex)) {
            return true;
        }
        try {
            ClassLoader loader = service.getClass().getClassLoader();
            Class<?> modelClass = tryResolveClass(loader,
                "com.tencent.wetype.plugin.hld.model.n0",
                "com.tencent.wetype.plugin.hld.model.o0",
                "com.tencent.wetype.plugin.hld.model.N",
                "com.tencent.wetype.plugin.hld.model.M");
            if (modelClass == null) return false;
            Object model = resolveStaticSingleton(modelClass);
            if (model == null) {
                return false;
            }
            Class<?> keyboardClass = tryResolveClass(loader,
                "com.tencent.wetype.plugin.hld.keyboard.s",
                "com.tencent.wetype.plugin.hld.keyboard.t",
                "com.tencent.wetype.plugin.hld.keyboard.r",
                "com.tencent.wetype.plugin.hld.keyboard.u");
            if (keyboardClass == null) return false;
            Object clipboardKeyboard = findBestEnumOrField(keyboardClass,
                new String[]{"H", "I", "G", "J"},
                new String[]{"clipboard", "phrase", "custom"});
            if (clipboardKeyboard == null) {
                clipboardKeyboard = enumOrStaticField(keyboardClass, "H");
            }
            if (clipboardKeyboard == null) {
                return false;
            }
            Bundle bundle = new Bundle();
            bundle.putInt("target_tab_index", tabIndex);
            for (Method method : modelClass.getMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 2 && params[0].isAssignableFrom(keyboardClass)
                        && Bundle.class.isAssignableFrom(params[1])) {
                    method.invoke(model, clipboardKeyboard, bundle);
                    return true;
                }
            }
            Method method = modelClass.getMethod("d3", keyboardClass, Bundle.class);
            method.invoke(model, clipboardKeyboard, bundle);
            return true;
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("open clipboard/common phrase panel failed", throwable);
            return false;
        }
    }

    private static boolean openClipboardOrPhrasePanelLatest(InputMethodService service, int tabIndex) {
        Bundle bundle = new Bundle();
        bundle.putInt("target_tab_index", tabIndex);
        return openLatestKeyboardPanel(service, bundle, "CustomPhraseAndClipboard", "clipboard", "phrase");
    }

    private static boolean openKeyboardPanel(InputMethodService service, String keyboardName, String... fallbackNeedles) {
        Bundle latestBundle = new Bundle();
        if (("Emoji".equals(keyboardName) || "S11".equals(keyboardName)) && openLatestEmojiPanel(service)) {
            return true;
        }
        if (openLatestKeyboardPanel(service, latestBundle, keyboardName, fallbackNeedles)) {
            return true;
        }
        try {
            ClassLoader loader = service.getClass().getClassLoader();
            Class<?> keyboardClass = Class.forName("com.tencent.wetype.plugin.hld.keyboard.s", false, loader);
            Object targetKeyboard = enumOrStaticField(keyboardClass, keyboardName);
            if (targetKeyboard == null && fallbackNeedles != null) {
                targetKeyboard = findKeyboardByNameNeedle(keyboardClass, fallbackNeedles);
            }
            if (targetKeyboard == null) {
                return false;
            }
            Class<?> modelClass = Class.forName("com.tencent.wetype.plugin.hld.model.n0", false, loader);
            Field instanceField = modelClass.getDeclaredField("a");
            instanceField.setAccessible(true);
            Object model = instanceField.get(null);
            if (model == null) {
                return false;
            }
            Bundle bundle = new Bundle();
            for (Method method : modelClass.getMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 2 && params[0].isAssignableFrom(keyboardClass)
                        && Bundle.class.isAssignableFrom(params[1])) {
                    method.invoke(model, targetKeyboard, bundle);
                    return true;
                }
            }
            Method method = modelClass.getMethod("d3", keyboardClass, Bundle.class);
            method.invoke(model, targetKeyboard, bundle);
            return true;
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("open keyboard panel failed", throwable);
            return false;
        }
    }

    private static boolean openKeyboardPanelByNeedles(InputMethodService service, String[] includeNeedles, String[] excludeNeedles) {
        if (openLatestKeyboardPanelByNeedles(service, includeNeedles, excludeNeedles)) {
            return true;
        }
        try {
            ClassLoader loader = service.getClass().getClassLoader();
            Class<?> keyboardClass = Class.forName("com.tencent.wetype.plugin.hld.keyboard.s", false, loader);
            Object targetKeyboard = findKeyboardByNameNeedleExcluding(keyboardClass, includeNeedles, excludeNeedles);
            if (targetKeyboard == null) {
                return false;
            }
            Class<?> modelClass = Class.forName("com.tencent.wetype.plugin.hld.model.n0", false, loader);
            Field instanceField = modelClass.getDeclaredField("a");
            instanceField.setAccessible(true);
            Object model = instanceField.get(null);
            if (model == null) {
                return false;
            }
            Bundle bundle = new Bundle();
            for (Method method : modelClass.getMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 2 && params[0].isAssignableFrom(keyboardClass)
                        && Bundle.class.isAssignableFrom(params[1])) {
                    method.invoke(model, targetKeyboard, bundle);
                    return true;
                }
            }
            Method method = modelClass.getMethod("d3", keyboardClass, Bundle.class);
            method.invoke(model, targetKeyboard, bundle);
            return true;
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("open keyboard panel by needles failed", throwable);
            return false;
        }
    }

    private static boolean openLatestEmojiPanel(InputMethodService service) {
        try {
            Object model = latestKeyboardModel(service);
            if (model == null) {
                return false;
            }
            Bundle bundle = new Bundle();
            bundle.putInt("EmojiKeyboard.ENTER_TYPE", 2);
            try {
                Method method = model.getClass().getMethod("S0", Bundle.class);
                method.invoke(model, bundle);
                return true;
            } catch (Throwable ignored) {
            }
            return invokeLatestKeyboardSwitch(model, latestKeyboardClass(service),
                    findLatestKeyboardByNameNeedle(service, "Emoji", "emoji"), bundle);
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("open latest emoji panel failed", throwable);
            return false;
        }
    }

    private static boolean openLatestKeyboardPanel(InputMethodService service, Bundle bundle,
                                                   String keyboardName, String... fallbackNeedles) {
        try {
            Class<?> keyboardClass = latestKeyboardClass(service);
            Object targetKeyboard = enumOrStaticField(keyboardClass, keyboardName);
            if (targetKeyboard == null && fallbackNeedles != null) {
                targetKeyboard = findKeyboardByNameNeedle(keyboardClass, fallbackNeedles);
            }
            Object model = latestKeyboardModel(service);
            return invokeLatestKeyboardSwitch(model, keyboardClass, targetKeyboard, bundle);
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("open latest keyboard panel failed", throwable);
            return false;
        }
    }

    private static boolean openLatestKeyboardPanelByNeedles(InputMethodService service,
                                                            String[] includeNeedles,
                                                            String[] excludeNeedles) {
        try {
            Class<?> keyboardClass = latestKeyboardClass(service);
            Object targetKeyboard = findKeyboardByNameNeedleExcluding(keyboardClass, includeNeedles, excludeNeedles);
            Object model = latestKeyboardModel(service);
            return invokeLatestKeyboardSwitch(model, keyboardClass, targetKeyboard, new Bundle());
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("open latest keyboard panel by needles failed", throwable);
            return false;
        }
    }

    private static Object findLatestKeyboardByNameNeedle(InputMethodService service, String name, String... needles)
            throws ClassNotFoundException {
        Class<?> keyboardClass = latestKeyboardClass(service);
        Object target = enumOrStaticField(keyboardClass, name);
        return target != null ? target : findKeyboardByNameNeedle(keyboardClass, needles);
    }

    private static Class<?> latestKeyboardClass(InputMethodService service) throws ClassNotFoundException {
        ClassLoader loader = service.getClass().getClassLoader();
        String[] candidates = {
            "com.tencent.wetype.plugin.hld.keyboard.t",
            "com.tencent.wetype.plugin.hld.keyboard.EnumC2047t",
            "com.tencent.wetype.plugin.hld.keyboard.u",
            "com.tencent.wetype.plugin.hld.keyboard.EnumC2130u",
            "com.tencent.wetype.plugin.hld.keyboard.r",
            "com.tencent.wetype.plugin.hld.keyboard.q",
            "com.tencent.wetype.plugin.hld.keyboard.v"
        };
        for (String name : candidates) {
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException ignored) {
            }
        }
        throw new ClassNotFoundException("No keyboard class found from candidates");
    }

    private static Object latestKeyboardModel(InputMethodService service) {
        ClassLoader loader = service.getClass().getClassLoader();
        String[] modelClasses = {
            "com.tencent.wetype.plugin.hld.model.N",
            "com.tencent.wetype.plugin.hld.model.M",
            "com.tencent.wetype.plugin.hld.model.O",
            "com.tencent.wetype.plugin.hld.model.n0",
            "com.tencent.wetype.plugin.hld.model.o0"
        };
        String[] fieldNames = {"f35638a", "a", "INSTANCE", "Companion"};
        for (String className : modelClasses) {
            try {
                Class<?> modelClass = Class.forName(className, false, loader);
                for (String fieldName : fieldNames) {
                    try {
                        Field instanceField = modelClass.getDeclaredField(fieldName);
                        instanceField.setAccessible(true);
                        Object value = instanceField.get(null);
                        if (value != null) return value;
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean invokeLatestKeyboardSwitch(Object model, Class<?> keyboardClass, Object targetKeyboard, Bundle bundle) {
        if (model == null || keyboardClass == null || targetKeyboard == null) {
            return false;
        }
        try {
            for (Method method : model.getClass().getMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 2 && params[0].isAssignableFrom(keyboardClass)
                        && Bundle.class.isAssignableFrom(params[1])) {
                    method.invoke(model, targetKeyboard, bundle == null ? new Bundle() : bundle);
                    return true;
                }
            }
            Method method = model.getClass().getMethod("i3", keyboardClass, Bundle.class);
            method.invoke(model, targetKeyboard, bundle == null ? new Bundle() : bundle);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean openNamedPanel(InputMethodService service, String... needles) {
        if (tryCallKeywordMethod(service, needles)) {
            return true;
        }
        ClassLoader loader = service.getClass().getClassLoader();
        Object model = latestKeyboardModel(service);
        if (model != null && tryCallKeywordMethod(model, needles)) {
            return true;
        }
        String[] modelClasses = {
            "com.tencent.wetype.plugin.hld.model.n0",
            "com.tencent.wetype.plugin.hld.model.o0",
            "com.tencent.wetype.plugin.hld.model.N",
            "com.tencent.wetype.plugin.hld.model.M"
        };
        for (String className : modelClasses) {
            try {
                Class<?> modelClass = Class.forName(className, false, loader);
                Field instanceField = modelClass.getDeclaredField("a");
                instanceField.setAccessible(true);
                Object legacyModel = instanceField.get(null);
                if (legacyModel != null && tryCallKeywordMethod(legacyModel, needles)) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    static void returnToMainKeyboardDelayed(final InputMethodService service, long delayMs) {
        if (service == null) {
            return;
        }
        try {
            // Restore the proven 1.3 release behavior: switch through the host keyboard model at
            // three settled points. Do not click a guessed back view or dispatch KEYCODE_BACK;
            // those 1.4 additions can close the entire IME window on WeType 3.5.2.
            Handler handler = new Handler(Looper.getMainLooper());
            final String[] rememberedNeedles = pendingPanelReturnKeyboardNeedles;
            final long firstDelay = Math.max(0L, delayMs);
            final long[] delays = new long[]{firstDelay, firstDelay + 80L, firstDelay + 180L};
            for (final long delay : delays) {
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (!returnToMainKeyboard(service, rememberedNeedles)) {
                            ActionRuntimeLogger.log("panel auto return model switch failed; keeping IME window open");
                        }
                        if (delay == delays[delays.length - 1]
                                && pendingPanelReturnKeyboardNeedles == rememberedNeedles) {
                            pendingPanelReturnKeyboardNeedles = null;
                        }
                    }
                }, delay);
            }
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("panel auto return schedule failed", throwable);
        }
    }

    private static void dispatchHostBackKey(InputMethodService service) {
        try {
            View root = service.getWindow() == null ? null : service.getWindow().getWindow().getDecorView();
            if (root != null) {
                long eventTime = android.os.SystemClock.uptimeMillis();
                root.dispatchKeyEvent(new KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 0));
                root.dispatchKeyEvent(new KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK, 0));
            }
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("host panel back action failed", throwable);
        }
    }

    private static boolean performVisiblePanelBackAction(InputMethodService service) {
        View root = service.getWindow() == null ? null : service.getWindow().getWindow().getDecorView();
        View back = findVisiblePanelBackView(root, false, 0);
        return back != null && back.performClick();
    }

    private static View findVisiblePanelBackView(View view, boolean insidePanel, int depth) {
        if (view == null || depth > 12 || view.getVisibility() != View.VISIBLE) return null;
        String identity = viewIdentity(view);
        boolean panel = insidePanel || containsPanelNeedle(identity);
        if (panel && view.isEnabled() && view.isClickable() && containsBackNeedle(identity)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                View found = findVisiblePanelBackView(group.getChildAt(index), panel, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static boolean hasVisibleInternalPanel(InputMethodService service) {
        View root = service.getWindow() == null ? null : service.getWindow().getWindow().getDecorView();
        return containsVisibleInternalPanel(root, 0);
    }

    private static boolean containsVisibleInternalPanel(View view, int depth) {
        if (view == null || depth > 12 || view.getVisibility() != View.VISIBLE) return false;
        if (containsPanelNeedle(viewIdentity(view))) return true;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                if (containsVisibleInternalPanel(group.getChildAt(index), depth + 1)) return true;
            }
        }
        return false;
    }

    private static String viewIdentity(View view) {
        StringBuilder value = new StringBuilder(view.getClass().getName());
        CharSequence description = view.getContentDescription();
        if (description != null) value.append(' ').append(description);
        try {
            if (view.getId() != View.NO_ID) {
                value.append(' ').append(view.getResources().getResourceEntryName(view.getId()));
            }
        } catch (Throwable ignored) {
        }
        return value.toString().toLowerCase(java.util.Locale.ROOT);
    }

    private static boolean containsPanelNeedle(String value) {
        return value.contains("clipboard") || value.contains("emoji") || value.contains("phrase") ||
                value.contains("symbol") || value.contains("panel");
    }

    private static boolean containsBackNeedle(String value) {
        return value.contains("back") || value.contains("return") || value.contains("返回");
    }

    static boolean returnToMainKeyboard(InputMethodService service) {
        return returnToMainKeyboard(service, pendingPanelReturnKeyboardNeedles);
    }

    private static boolean returnToMainKeyboard(InputMethodService service, String[] rememberedNeedles) {
        if (service == null) {
            return false;
        }
        if (rememberedNeedles != null && rememberedNeedles.length > 0 &&
                openKeyboardPanelByNeedles(service, rememberedNeedles,
                        new String[]{"emoji", "clipboard", "phrase", "symbol", "number", "pure", "setting", "choose", "findword", "handwrite"})) {
            return true;
        }
        if (openLastMainKeyboard(service)) {
            return true;
        }
        if (rememberedNeedles == null || rememberedNeedles.length == 0) {
            ActionRuntimeLogger.log("panel auto return skipped without remembered keyboard");
            return false;
        }
        return openKeyboardPanelByNeedles(service,
                new String[]{"chineseqwerty", "englishqwerty", "doublepin", "stroke", "wubi"},
                new String[]{"emoji", "clipboard", "phrase", "symbol", "number", "pure", "setting", "choose", "findword", "handwrite", "chineset9", "t9"})
                || openKeyboardPanel(service, "ChineseQwerty", "chineseqwerty", "qwerty")
                || openNamedPanel(service, "mainkeyboard", "firstlevel", "keyboard");
    }

    private static void rememberPanelReturnKeyboard(View sourceView) {
        View current = sourceView;
        int depth = 0;
        while (current != null && depth++ < 8) {
            String[] needles = mainKeyboardNeedlesForClassName(current.getClass().getName());
            if (needles != null) {
                pendingPanelReturnKeyboardNeedles = needles;
                return;
            }
            Object parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
    }

    private static String[] mainKeyboardNeedlesForClassName(String className) {
        if (className == null) return null;
        String name = className.toLowerCase(java.util.Locale.ROOT);
        if (name.contains("s2chineseqwerty") || name.contains("chineseqwerty")) {
            return new String[]{"s2chineseqwerty", "chineseqwerty"};
        }
        if (name.contains("s3englishqwerty") || name.contains("englishqwerty")) {
            return new String[]{"s3englishqwerty", "englishqwerty"};
        }
        if (name.contains("s9doublepinqwerty") || name.contains("doublepinqwerty")) {
            return new String[]{"s9doublepinqwerty", "doublepinqwerty"};
        }
        if (name.contains("s8doublepint9") || name.contains("doublepint9")) {
            return new String[]{"s8doublepint9", "doublepint9"};
        }
        if (name.contains("s17wubiqwerty") || name.contains("wubiqwerty")) {
            return new String[]{"s17wubiqwerty", "wubiqwerty", "wubi"};
        }
        if (name.contains("s7stroket9") || name.contains("stroket9")) {
            return new String[]{"s7stroket9", "stroket9", "stroke"};
        }
        if (name.contains("s1chineset9") || name.contains("chineset9")) {
            return new String[]{"s1chineset9", "chineset9"};
        }
        return null;
    }

    private static boolean openLastMainKeyboard(InputMethodService service) {
        try {
            ClassLoader loader = service.getClass().getClassLoader();
            Class<?> modelClass = Class.forName("com.tencent.wetype.plugin.hld.model.n0", false, loader);
            Field instanceField = modelClass.getDeclaredField("a");
            instanceField.setAccessible(true);
            Object model = instanceField.get(null);
            if (model == null) {
                return false;
            }
            Class<?> keyboardClass = Class.forName("com.tencent.wetype.plugin.hld.keyboard.s", false, loader);
            String[] mainNeedles = new String[]{"chineseqwerty", "chineset9", "englishqwerty", "doublepin", "stroke", "wubi"};
            String[] panelNeedles = new String[]{"emoji", "clipboard", "phrase", "symbol", "number", "pure", "setting", "choose", "findword", "handwrite"};
            Object targetKeyboard = findPreferredMainKeyboard(model, keyboardClass, mainNeedles, panelNeedles);
            if (targetKeyboard == null) {
                targetKeyboard = findKeyboardByNameNeedleExcluding(keyboardClass, mainNeedles, panelNeedles);
            }
            return targetKeyboard != null && invokeKeyboardSwitch(modelClass, model, keyboardClass, targetKeyboard, new Bundle());
        } catch (Throwable throwable) {
            ActionRuntimeLogger.log("return to main keyboard failed", throwable);
            return false;
        }
    }

    private static Object findPreferredMainKeyboard(Object model, Class<?> keyboardClass, String[] mainNeedles, String[] panelNeedles) {
        String[] methods = new String[]{"B0", "A0", "r0", "p0"};
        for (String methodName : methods) {
            Integer value = callNoArgInt(model, methodName);
            if (value == null) {
                continue;
            }
            Object keyboard = findKeyboardByValue(keyboardClass, value.intValue());
            if (keyboard != null && keyboardNeedleScoreExcluding(keyboard, mainNeedles, panelNeedles) > 0) {
                return keyboard;
            }
        }
        return null;
    }

    private static Integer callNoArgInt(Object receiver, String methodName) {
        if (receiver == null || methodName == null) {
            return null;
        }
        try {
            Method method = receiver.getClass().getMethod(methodName);
            Object value = method.invoke(receiver);
            if (value instanceof Integer) {
                return (Integer) value;
            }
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Integer currentMainKeyboardValue(Object model) {
        try {
            Method method = model.getClass().getMethod("p0");
            Object value = method.invoke(model);
            if (value instanceof Integer) {
                return (Integer) value;
            }
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean invokeKeyboardSwitch(Class<?> modelClass, Object model, Class<?> keyboardClass, Object targetKeyboard, Bundle bundle) {
        try {
            for (Method method : modelClass.getMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 2 && params[0].isAssignableFrom(keyboardClass)
                        && Bundle.class.isAssignableFrom(params[1])) {
                    method.invoke(model, targetKeyboard, bundle == null ? new Bundle() : bundle);
                    return true;
                }
            }
            Method method = modelClass.getMethod("d3", keyboardClass, Bundle.class);
            method.invoke(model, targetKeyboard, bundle == null ? new Bundle() : bundle);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object findKeyboardByValue(Class<?> keyboardClass, int value) {
        try {
            if (keyboardClass.isEnum()) {
                Object[] values = keyboardClass.getEnumConstants();
                if (values != null) {
                    for (Object item : values) {
                        Integer itemValue = keyboardValue(item);
                        if (itemValue != null && itemValue == value) {
                            return item;
                        }
                    }
                }
            }
            for (Field field : keyboardClass.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                field.setAccessible(true);
                Object item = field.get(null);
                Integer itemValue = keyboardValue(item);
                if (item != null && keyboardClass.isInstance(item) && itemValue != null && itemValue == value) {
                    return item;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Integer keyboardValue(Object keyboard) {
        if (keyboard == null) {
            return null;
        }
        try {
            Method method = keyboard.getClass().getMethod("g");
            Object value = method.invoke(keyboard);
            if (value instanceof Integer) {
                return (Integer) value;
            }
            if (value instanceof Number) {
                return ((Number) value).intValue();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean tryCallKeywordMethod(Object receiver, String... needles) {
        if (receiver == null || needles == null) {
            return false;
        }
        for (Method method : receiver.getClass().getMethods()) {
            if (method.getParameterTypes().length != 0 || Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            String name = method.getName().toLowerCase(java.util.Locale.ROOT);
            for (String needle : needles) {
                if (needle != null && name.contains(needle)) {
                    try {
                        method.invoke(receiver);
                        return true;
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        return false;
    }

    private static Class<?> tryResolveClass(ClassLoader loader, String... candidates) {
        for (String name : candidates) {
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException ignored) {
            }
        }
        return null;
    }

    private static Object resolveStaticSingleton(Class<?> clazz) {
        try {
            Field field = clazz.getDeclaredField("a");
            field.setAccessible(true);
            Object value = field.get(null);
            if (value != null) return value;
        } catch (Throwable ignored) {
        }
        for (Field field : clazz.getDeclaredFields()) {
            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(null);
                if (value != null && clazz.isInstance(value)) return value;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Object findBestEnumOrField(Class<?> clazz, String[] fieldNames, String[] nameNeedles) {
        for (String name : fieldNames) {
            Object result = enumOrStaticField(clazz, name);
            if (result != null) return result;
        }
        return findKeyboardByNameNeedle(clazz, nameNeedles);
    }

    private static Object enumOrStaticField(Class<?> clazz, String name) {
        try {
            if (clazz.isEnum()) {
                Object[] values = clazz.getEnumConstants();
                if (values != null) {
                    for (Object value : values) {
                        if (value != null && name.equals(((Enum<?>) value).name())) {
                            return value;
                        }
                    }
                }
            }
            Field field = clazz.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object findKeyboardByNameNeedle(Class<?> clazz, String... needles) {
        try {
            Object best = null;
            int bestScore = 0;
            if (clazz.isEnum()) {
                Object[] values = clazz.getEnumConstants();
                if (values != null) {
                    for (Object value : values) {
                        int score = keyboardNeedleScore(value, needles);
                        if (score > bestScore) {
                            best = value;
                            bestScore = score;
                        }
                    }
                }
            }
            for (Field field : clazz.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                field.setAccessible(true);
                Object value = field.get(null);
                if (value != null && clazz.isInstance(value)) {
                    int score = Math.max(nameNeedleScore(field.getName(), needles), keyboardNeedleScore(value, needles));
                    if (score > bestScore) {
                        best = value;
                        bestScore = score;
                    }
                }
            }
            if (bestScore > 0) {
                return best;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object findKeyboardByNameNeedleExcluding(Class<?> clazz, String[] includeNeedles, String[] excludeNeedles) {
        try {
            Object best = null;
            int bestScore = 0;
            if (clazz.isEnum()) {
                Object[] values = clazz.getEnumConstants();
                if (values != null) {
                    for (Object value : values) {
                        int score = keyboardNeedleScoreExcluding(value, includeNeedles, excludeNeedles);
                        if (score > bestScore) {
                            best = value;
                            bestScore = score;
                        }
                    }
                }
            }
            for (Field field : clazz.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                field.setAccessible(true);
                Object value = field.get(null);
                if (value != null && clazz.isInstance(value)) {
                    int score = Math.max(
                            nameNeedleScoreExcluding(field.getName(), includeNeedles, excludeNeedles),
                            keyboardNeedleScoreExcluding(value, includeNeedles, excludeNeedles));
                    if (score > bestScore) {
                        best = value;
                        bestScore = score;
                    }
                }
            }
            return bestScore > 0 ? best : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int keyboardNeedleScoreExcluding(Object value, String[] includeNeedles, String[] excludeNeedles) {
        int excludeScore = keyboardNeedleScore(value, excludeNeedles);
        if (excludeScore > 0) {
            return 0;
        }
        return keyboardNeedleScore(value, includeNeedles);
    }

    private static int nameNeedleScoreExcluding(String name, String[] includeNeedles, String[] excludeNeedles) {
        if (nameNeedleScore(name, excludeNeedles) > 0) {
            return 0;
        }
        return nameNeedleScore(name, includeNeedles);
    }

    private static boolean matchesNameNeedle(String name, String... needles) {
        return nameNeedleScore(name, needles) > 0;
    }

    private static int nameNeedleScore(String name, String... needles) {
        if (name == null || needles == null) {
            return 0;
        }
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        int best = 0;
        for (String needle : needles) {
            if (needle == null) {
                continue;
            }
            String normalizedNeedle = needle.toLowerCase(java.util.Locale.ROOT);
            if (lower.equals(normalizedNeedle)) {
                best = Math.max(best, 100);
            } else if (lower.contains(normalizedNeedle)) {
                best = Math.max(best, normalizedNeedle.length());
            }
        }
        return best;
    }

    private static int keyboardNeedleScore(Object value, String... needles) {
        Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        return keyboardNeedleScore(value, needles, visited, 0);
    }

    private static int keyboardNeedleScore(Object value, String[] needles, Set<Object> visited, int depth) {
        if (value == null || needles == null || depth > 3 || !visited.add(value)) {
            return 0;
        }
        Class<?> clazz = value.getClass();
        int best = nameNeedleScore(clazz.getName(), needles);
        best = Math.max(best, nameNeedleScore(String.valueOf(value), needles));
        if (value instanceof Enum<?>) {
            best = Math.max(best, nameNeedleScore(((Enum<?>) value).name(), needles));
        }
        for (Method method : clazz.getMethods()) {
            if (method.getParameterTypes().length != 0
                    || method.getReturnType() != String.class
                    || Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            try {
                best = Math.max(best, nameNeedleScore((String) method.invoke(value), needles));
            } catch (Throwable ignored) {
            }
        }
        if (best >= 100) {
            return best;
        }
        Class<?> cursor = clazz;
        while (cursor != null && cursor != Object.class && depth < 3) {
            for (Field field : cursor.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object fieldValue = field.get(value);
                    if (fieldValue == null) {
                        continue;
                    }
                    best = Math.max(best, nameNeedleScore(field.getName(), needles));
                    best = Math.max(best, keyboardNeedleScore(fieldValue, needles, visited, depth + 1));
                } catch (Throwable ignored) {
                }
            }
            cursor = cursor.getSuperclass();
        }
        return best;
    }

}
