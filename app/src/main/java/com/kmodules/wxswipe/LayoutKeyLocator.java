package com.kevcore.wetyper;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class LayoutKeyLocator {
    private static final Pattern KEY_ID_PATTERN = Pattern.compile("(S\\d+_key_[A-Za-z0-9_]+|space|dot)");
    private static final String[] QWERTY_ROW_1 = {"S2_key_q", "S2_key_w", "S2_key_e", "S2_key_r", "S2_key_t", "S2_key_y", "S2_key_u", "S2_key_i", "S2_key_o", "S2_key_p"};
    private static final String[] QWERTY_ROW_2 = {"S2_key_a", "S2_key_s", "S2_key_d", "S2_key_f", "S2_key_g", "S2_key_h", "S2_key_j", "S2_key_k", "S2_key_l"};
    private static final String[] QWERTY_ROW_3 = {"S2_key_z", "S2_key_x", "S2_key_c", "S2_key_v", "S2_key_b", "S2_key_n", "S2_key_m"};
    private static final String[] T9_KEYS = {"S1_key_1", "S1_key_2", "S1_key_3", "S1_key_4", "S1_key_5", "S1_key_6", "S1_key_7", "S1_key_8", "S1_key_9"};

    private LayoutKeyLocator() {
    }

    static String locate(View view, float x, float y) {
        String childKey = locateChildKey(view, x, y);
        if (childKey != null) {
            return childKey;
        }
        String name = view.getClass().getName();
        if (name.contains("QwertyKeyboard")) {
            return locateQwerty(view, x, y);
        }
        if (name.contains("T9Keyboard")) {
            return locateT9(view, x, y);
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
}
