package com.kevcore.wetyper;

import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewGroup;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class LayoutKeyLocator {
    private static final Pattern KEY_ID_PATTERN = Pattern.compile("(S\\d+_key_[A-Za-z0-9_]+|space|dot)");
    private static final String[] QWERTY_ROW_1 = {"S2_key_q", "S2_key_w", "S2_key_e", "S2_key_r", "S2_key_t", "S2_key_y", "S2_key_u", "S2_key_i", "S2_key_o", "S2_key_p"};
    private static final String[] QWERTY_ROW_2 = {"S2_key_a", "S2_key_s", "S2_key_d", "S2_key_f", "S2_key_g", "S2_key_h", "S2_key_j", "S2_key_k", "S2_key_l"};
    private static final String[] QWERTY_ROW_3 = {"S2_key_z", "S2_key_x", "S2_key_c", "S2_key_v", "S2_key_b", "S2_key_n", "S2_key_m"};
    private static final String[] T9_KEYS = {"S1_key_1", "S1_key_2", "S1_key_3", "S1_key_4", "S1_key_5", "S1_key_6", "S1_key_7", "S1_key_8", "S1_key_9"};
    private static final String[] NUMBER_KEYS_S4 = {"S4_key_1", "S4_key_2", "S4_key_3", "S4_key_4", "S4_key_5", "S4_key_6", "S4_key_7", "S4_key_8", "S4_key_9", null, "S4_key_0", null};
    private static final String[] STROKE_KEYS = {
            "S7_key_1", "S7_key_2", "S7_key_3",
            "S7_key_4", "S7_key_5", "S7_key_star",
            "S7_key_symbol", "S7_key_comma", null,
            "S7_key_abc", null, null
    };
    private static final float STROKE_GRID_LEFT_RATIO = 0.20f;
    private static final float STROKE_GRID_RIGHT_RATIO = 0.80f;
    private static final float STROKE_HIT_INSET_X_RATIO = 0.08f;
    private static final float STROKE_HIT_INSET_Y_RATIO = 0.10f;

    private LayoutKeyLocator() {
    }

    static String locate(View view, float x, float y) {
        StrokeTarget strokeTarget = findStrokeTarget(view, x, y);
        if (strokeTarget == null) {
            strokeTarget = findStrokeTargetFromRoot(view, x, y);
        }
        if (strokeTarget != null) {
            // 笔画键盘优先使用真实子 View 暴露的复用 ID/显示文本，特殊功能键
            // 在部分版本不会提供 S7_key_*，再用几何兜底覆盖无法提取 ID 的版本。
            String located = locateStrokeChildKey(strokeTarget.view, strokeTarget.x, strokeTarget.y);
            if (located != null) {
                return located;
            }
            return locateStroke(strokeTarget.view, strokeTarget.x, strokeTarget.y);
        }
        KeyboardTarget keyboardTarget = findKeyboardTarget(view, x, y);
        if (keyboardTarget == null) {
            keyboardTarget = findKeyboardTargetFromRoot(view, x, y);
        }
        if (keyboardTarget != null) {
            String located = locateDirectKeyboard(keyboardTarget.view, keyboardTarget.x, keyboardTarget.y);
            if (located != null) {
                return located;
            }
        }
        String childKey = locateChildKey(view, x, y);
        if (childKey != null) {
            return childKey;
        }
        return locateDirectKeyboard(view, x, y);
    }

    private static StrokeTarget findStrokeTargetFromRoot(View view, float x, float y) {
        if (view == null) {
            return null;
        }
        View root = view.getRootView();
        if (root == null || root == view) {
            return null;
        }
        int[] viewLocation = new int[2];
        int[] rootLocation = new int[2];
        try {
            view.getLocationInWindow(viewLocation);
            root.getLocationInWindow(rootLocation);
        } catch (Throwable ignored) {
            return null;
        }
        float rootX = x + viewLocation[0] - rootLocation[0];
        float rootY = y + viewLocation[1] - rootLocation[1];
        return findStrokeTarget(root, rootX, rootY);
    }

    private static KeyboardTarget findKeyboardTargetFromRoot(View view, float x, float y) {
        if (view == null) {
            return null;
        }
        View root = view.getRootView();
        if (root == null || root == view) {
            return null;
        }
        int[] viewLocation = new int[2];
        int[] rootLocation = new int[2];
        try {
            view.getLocationInWindow(viewLocation);
            root.getLocationInWindow(rootLocation);
        } catch (Throwable ignored) {
            return null;
        }
        float rootX = x + viewLocation[0] - rootLocation[0];
        float rootY = y + viewLocation[1] - rootLocation[1];
        return findKeyboardTarget(root, rootX, rootY);
    }

    private static KeyboardTarget findKeyboardTarget(View view, float x, float y) {
        if (view == null) {
            return null;
        }
        if (isDirectKeyboardClass(view.getClass().getName())) {
            return new KeyboardTarget(view, x, y);
        }
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        return findKeyboardTargetInChildren((ViewGroup) view, x, y, 0);
    }

    private static KeyboardTarget findKeyboardTargetInChildren(ViewGroup parent, float x, float y, int depth) {
        if (parent == null || depth > 10) {
            return null;
        }
        Rect rect = new Rect();
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            child.getHitRect(rect);
            if (!rect.contains(Math.round(x), Math.round(y))) {
                continue;
            }
            float childX = x - child.getLeft();
            float childY = y - child.getTop();
            if (isDirectKeyboardClass(child.getClass().getName())) {
                return new KeyboardTarget(child, childX, childY);
            }
            if (child instanceof ViewGroup) {
                KeyboardTarget nested = findKeyboardTargetInChildren((ViewGroup) child, childX, childY, depth + 1);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    private static String locateDirectKeyboard(View view, float x, float y) {
        if (view == null) {
            return null;
        }
        String name = view.getClass().getName();
        if (name.contains("QwertyKeyboard")) {
            return locateQwerty(view, x, y);
        }
        if (name.contains("S4NumberKeyboard")) {
            return locateNumber(view, x, y, NUMBER_KEYS_S4);
        }
        if (name.contains("S26PureNumberKeyboard")) {
            return null;
        }
        if (name.contains("T9Keyboard")) {
            return locateT9(view, x, y);
        }
        return null;
    }

    private static StrokeTarget findStrokeTarget(View view, float x, float y) {
        if (view == null) {
            return null;
        }
        if (isStrokeKeyboardClass(view.getClass().getName())) {
            return new StrokeTarget(view, x, y);
        }
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        return findStrokeTargetInChildren((ViewGroup) view, x, y, 0);
    }

    private static StrokeTarget findStrokeTargetInChildren(ViewGroup parent, float x, float y, int depth) {
        if (parent == null || depth > 8) {
            return null;
        }
        Rect rect = new Rect();
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            child.getHitRect(rect);
            if (!rect.contains(Math.round(x), Math.round(y))) {
                continue;
            }
            float childX = x - child.getLeft();
            float childY = y - child.getTop();
            if (isStrokeKeyboardClass(child.getClass().getName())) {
                return new StrokeTarget(child, childX, childY);
            }
            if (child instanceof ViewGroup) {
                StrokeTarget nested = findStrokeTargetInChildren((ViewGroup) child, childX, childY, depth + 1);
                if (nested != null) {
                    return nested;
                }
            }
        }
        return null;
    }

    private static String locateChildKey(View view, float x, float y) {
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        View child = findChildAt((ViewGroup) view, Math.round(x), Math.round(y));
        if (child == null) {
            return null;
        }
        String key = extractKey(child.getContentDescription());
        if (key != null) {
            return key;
        }
        key = extractKey(child.getTag());
        if (key != null) {
            return key;
        }
        return null;
    }

    private static String locateStrokeChildKey(View view, float x, float y) {
        if (!(view instanceof ViewGroup)) {
            return null;
        }
        View child = findChildAt((ViewGroup) view, Math.round(x), Math.round(y));
        if (child == null) {
            return null;
        }
        String key = extractStrokeKey(child.getContentDescription());
        if (key != null) {
            return key;
        }
        key = extractStrokeKey(child.getTag());
        if (key != null) {
            return key;
        }
        return null;
    }

    private static View findChildAt(ViewGroup parent, int x, int y) {
        Rect rect = new Rect();
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            child.getHitRect(rect);
            if (!rect.contains(x, y)) {
                continue;
            }
            if (child instanceof ViewGroup) {
                View nested = findChildAt((ViewGroup) child, x - child.getLeft(), y - child.getTop());
                if (nested != null) {
                    return nested;
                }
            }
            return child;
        }
        return null;
    }

    private static String extractKey(Object value) {
        if (value == null) {
            return null;
        }
        Matcher matcher = KEY_ID_PATTERN.matcher(String.valueOf(value));
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String extractStrokeKey(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value);
        String key = normalizeStrokeKeyCandidate(extractKey(text));
        if (key != null) {
            return key;
        }
        return normalizeStrokeDisplayKey(text);
    }

    private static String normalizeStrokeKeyCandidate(String keyId) {
        if (keyId == null) {
            return null;
        }
        if (keyId.startsWith("S7_key_")) {
            return keyId;
        }
        String normalized = normalizeStrokeKeyWithPrefix(keyId, "S1_key_");
        if (normalized != null) {
            return normalized;
        }
        normalized = normalizeStrokeKeyWithPrefix(keyId, "S2_key_");
        if (normalized != null) {
            return normalized;
        }
        normalized = normalizeStrokeKeyWithPrefix(keyId, "S3_key_");
        if (normalized != null) {
            return normalized;
        }
        normalized = normalizeStrokeKeyWithPrefix(keyId, "S4_key_");
        if (normalized != null) {
            return normalized;
        }
        return normalizeStrokeDisplayKey(keyId);
    }

    private static String normalizeStrokeKeyWithPrefix(String keyId, String prefix) {
        if (keyId == null || !keyId.startsWith(prefix)) {
            return null;
        }
        String suffix = keyId.substring(prefix.length()).toLowerCase(Locale.ROOT);
        try {
            int number = Integer.parseInt(suffix);
            if (number >= 1 && number <= 5) {
                return "S7_key_" + number;
            }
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
        if ("q".equals(suffix)) return "S7_key_1";
        if ("w".equals(suffix)) return "S7_key_2";
        if ("e".equals(suffix)) return "S7_key_3";
        if ("a".equals(suffix)) return "S7_key_4";
        if ("s".equals(suffix)) return "S7_key_5";
        if ("d".equals(suffix)) return "S7_key_star";
        if ("z".equals(suffix)) return "S7_key_symbol";
        if ("x".equals(suffix)) return "S7_key_comma";
        if ("c".equals(suffix)) return "S7_key_abc";
        return normalizeStrokeDisplayKey(suffix);
    }

    private static String normalizeStrokeDisplayKey(String value) {
        if (value == null) {
            return null;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        if (value.contains("*") || lower.contains("star") || lower.contains("asterisk")) {
            return "S7_key_star";
        }
        if (value.contains("@#")
                || lower.contains("symbol")
                || lower.contains("symbols")
                || lower.contains("punct")
                || lower.contains("punctuation")
                || value.contains("符号")
                || value.contains("标点")) {
            return "S7_key_symbol";
        }
        if (",".equals(value)
                || "，".equals(value)
                || lower.contains("comma")
                || value.contains("逗号")
                || value.contains("逗")) {
            return "S7_key_comma";
        }
        if ("abc".equals(lower)
                || lower.contains("abc")
                || lower.contains("english")
                || value.contains("英文")) {
            return "S7_key_abc";
        }
        return null;
    }

    private static String locateQwerty(View view, float x, float y) {
        float w = Math.max(1f, view.getWidth());
        float h = Math.max(1f, view.getHeight());
        int row = clamp((int) (y / (h / 4f)), 0, 3);
        if (row == 0) {
            return pickCenteredRow(QWERTY_ROW_1, x, w, 0.0f, 10.0f);
        }
        if (row == 1) {
            return pickCenteredRow(QWERTY_ROW_2, x, w, 0.5f, 10.0f);
        }
        if (row == 2) {
            return pickCenteredRow(QWERTY_ROW_3, x, w, 1.15f, 10.0f);
        }
        float unit = w / 10.0f;
        if (x >= unit * 1.0f && x <= unit * 2.4f) {
            return "dot";
        }
        if (x >= unit * 2.4f && x <= unit * 7.2f) {
            return "space";
        }
        return null;
    }

    private static String locateT9(View view, float x, float y) {
        float w = Math.max(1f, view.getWidth());
        float h = Math.max(1f, view.getHeight());
        int row = clamp((int) (y / (h / 4f)), 0, 3);
        if (row == 3) {
            float unit = w / 5.0f;
            if (x >= unit * 1.35f && x <= unit * 3.65f) {
                return "space";
            }
            return null;
        }
        float left = w * 0.20f;
        float right = w * 0.80f;
        if (x < left || x > right) {
            return null;
        }
        int col = clamp((int) ((x - left) / ((right - left) / 3f)), 0, 2);
        return T9_KEYS[row * 3 + col];
    }

    private static String locateNumber(View view, float x, float y, String[] keys) {
        float w = Math.max(1f, view.getWidth());
        float h = Math.max(1f, view.getHeight());
        int row = clamp((int) (y / (h / 4f)), 0, 3);
        int col = clamp((int) (x / (w / 3f)), 0, 2);
        return keys[row * 3 + col];
    }

    private static String locateStroke(View view, float x, float y) {
        for (int i = 0; i < STROKE_KEYS.length; i++) {
            String keyId = STROKE_KEYS[i];
            if (keyId != null && containsStrokeKey(view, keyId, x, y, true)) {
                return keyId;
            }
        }
        return null;
    }

    static Rect strokeKeyRect(View view, String keyId) {
        int index = strokeKeyIndex(keyId);
        if (index < 0) {
            return null;
        }
        RectF bounds = strokeKeyBounds(view, index);
        if (bounds == null) {
            return null;
        }
        return new Rect(
                Math.round(bounds.left),
                Math.round(bounds.top),
                Math.round(bounds.right),
                Math.round(bounds.bottom)
        );
    }

    private static boolean containsStrokeKey(View view, String keyId, float x, float y, boolean hitInset) {
        int index = strokeKeyIndex(keyId);
        if (index < 0) {
            return false;
        }
        RectF bounds = strokeKeyBounds(view, index);
        if (bounds == null) {
            return false;
        }
        if (hitInset) {
            bounds.inset(
                    bounds.width() * STROKE_HIT_INSET_X_RATIO,
                    bounds.height() * STROKE_HIT_INSET_Y_RATIO
            );
        }
        return bounds.contains(x, y);
    }

    private static RectF strokeKeyBounds(View view, int index) {
        if (view == null || index < 0 || index >= STROKE_KEYS.length || STROKE_KEYS[index] == null) {
            return null;
        }
        float w = Math.max(1f, view.getWidth());
        float h = Math.max(1f, view.getHeight());
        float rowHeight = h / 4f;
        float gridLeft = w * STROKE_GRID_LEFT_RATIO;
        float gridRight = w * STROKE_GRID_RIGHT_RATIO;
        float colWidth = (gridRight - gridLeft) / 3f;
        int row = index / 3;
        int col = index % 3;
        float left = gridLeft + col * colWidth;
        float top = row * rowHeight;
        return new RectF(left, top, left + colWidth, top + rowHeight);
    }

    private static int strokeKeyIndex(String keyId) {
        if (keyId == null) {
            return -1;
        }
        for (int i = 0; i < STROKE_KEYS.length; i++) {
            if (keyId.equals(STROKE_KEYS[i])) {
                return i;
            }
        }
        return -1;
    }


    private static boolean isExplicitStrokeKey(String keyId) {
        return keyId != null && keyId.startsWith("S7_key_");
    }

    private static boolean isLikelyStrokeKey(String keyId) {
        if (keyId == null) {
            return false;
        }
        if (keyId.startsWith("S7_key_")) {
            return true;
        }
        if (isLikelyStrokeKeyWithPrefix(keyId, "S1_key_")
                || isLikelyStrokeKeyWithPrefix(keyId, "S2_key_")) {
            return true;
        }
        String value = keyId.toLowerCase(Locale.ROOT);
        return "*".equals(keyId)
                || ",".equals(keyId)
                || "，".equals(keyId)
                || "abc".equals(value)
                || value.contains("star")
                || value.contains("symbol")
                || value.contains("punct")
                || value.contains("comma")
                || value.contains("english");
    }

    private static boolean isLikelyStrokeKeyWithPrefix(String keyId, String prefix) {
        if (keyId == null || !keyId.startsWith(prefix)) {
            return false;
        }
        String suffix = keyId.substring(prefix.length()).toLowerCase(Locale.ROOT);
        try {
            int number = Integer.parseInt(suffix);
            return number >= 0 && number <= 9;
        } catch (Throwable ignored) {
        }
        if ("S2_key_".equals(prefix)
                && ("q".equals(suffix) || "w".equals(suffix) || "e".equals(suffix)
                || "a".equals(suffix) || "s".equals(suffix) || "d".equals(suffix)
                || "z".equals(suffix) || "x".equals(suffix) || "c".equals(suffix))) {
            return true;
        }
        return "star".equals(suffix)
                || "asterisk".equals(suffix)
                || "symbol".equals(suffix)
                || "symbols".equals(suffix)
                || "punct".equals(suffix)
                || "punctuation".equals(suffix)
                || "comma".equals(suffix)
                || "abc".equals(suffix)
                || "english".equals(suffix);
    }

    private static String pickCenteredRow(String[] keys, float x, float width, float offsetUnits, float totalUnits) {
        float unit = width / totalUnits;
        int index = (int) ((x - offsetUnits * unit) / unit);
        if (index < 0 || index >= keys.length) {
            return null;
        }
        return keys[index];
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static boolean isStrokeKeyboardClass(String className) {
        return className != null &&
                (className.contains("S7StrokeT9Keyboard") ||
                        (className.contains("Stroke") && className.contains("Keyboard")));
    }

    private static boolean isDirectKeyboardClass(String className) {
        return className != null &&
                (className.contains("QwertyKeyboard") ||
                        className.contains("T9Keyboard") ||
                        className.contains("S4NumberKeyboard") ||
                        className.contains("S26PureNumberKeyboard"));
    }

    private static final class KeyboardTarget {
        final View view;
        final float x;
        final float y;

        KeyboardTarget(View view, float x, float y) {
            this.view = view;
            this.x = x;
            this.y = y;
        }
    }

    private static final class StrokeTarget {
        final View view;
        final float x;
        final float y;

        StrokeTarget(View view, float x, float y) {
            this.view = view;
            this.x = x;
            this.y = y;
        }
    }
}
