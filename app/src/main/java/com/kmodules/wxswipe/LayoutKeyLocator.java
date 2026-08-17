package com.kevcore.wetyper;

import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Matrix;
import android.view.View;
import android.view.ViewGroup;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LayoutKeyLocator {
    private static final Pattern KEY_ID_PATTERN = Pattern.compile("(S\\d+_key_[A-Za-z0-9_]+|space|dot)");
    private static final String[] QWERTY_ROW_1 = {"S2_key_q", "S2_key_w", "S2_key_e", "S2_key_r", "S2_key_t", "S2_key_y", "S2_key_u", "S2_key_i", "S2_key_o", "S2_key_p"};
    private static final String[] QWERTY_ROW_2 = {"S2_key_a", "S2_key_s", "S2_key_d", "S2_key_f", "S2_key_g", "S2_key_h", "S2_key_j", "S2_key_k", "S2_key_l"};
    private static final String[] QWERTY_ROW_3 = {"S2_key_z", "S2_key_x", "S2_key_c", "S2_key_v", "S2_key_b", "S2_key_n", "S2_key_m"};
    private static final String[] ENGLISH_QWERTY_ROW_1 = {"S3_key_q", "S3_key_w", "S3_key_e", "S3_key_r", "S3_key_t", "S3_key_y", "S3_key_u", "S3_key_i", "S3_key_o", "S3_key_p"};
    private static final String[] ENGLISH_QWERTY_ROW_2 = {"S3_key_a", "S3_key_s", "S3_key_d", "S3_key_f", "S3_key_g", "S3_key_h", "S3_key_j", "S3_key_k", "S3_key_l"};
    private static final String[] ENGLISH_QWERTY_ROW_3 = {"S3_key_z", "S3_key_x", "S3_key_c", "S3_key_v", "S3_key_b", "S3_key_n", "S3_key_m"};
    private static final String[] T9_KEYS = {"S1_key_1", "S1_key_2", "S1_key_3", "S1_key_4", "S1_key_5", "S1_key_6", "S1_key_7", "S1_key_8", "S1_key_9"};
    private static final String[] NUMBER_KEYS_S4 = {"S4_key_1", "S4_key_2", "S4_key_3", "S4_key_4", "S4_key_5", "S4_key_6", "S4_key_7", "S4_key_8", "S4_key_9", null, "S4_key_0", null};
    private static final String[] STROKE_KEYS = {
            "S7_key_1", "S7_key_2", "S7_key_3",
            "S7_key_4", "S7_key_5", "S7_key_star",
            "S7_key_symbol", "S7_key_comma", "S7_key_abc",
            null, null, null
    };
    private static final float STROKE_GRID_LEFT_RATIO = 0.20f;
    private static final float STROKE_GRID_RIGHT_RATIO = 0.80f;
    private static final float STROKE_HIT_INSET_X_RATIO = 0.08f;
    private static final float STROKE_HIT_INSET_Y_RATIO = 0.10f;

    private LayoutKeyLocator() {
    }

    private static boolean isTabletLandscape(View view) {
        if (view == null) {
            return false;
        }
        android.content.res.Configuration configuration = view.getResources().getConfiguration();
        return configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                && configuration.smallestScreenWidthDp >= 600;
    }

    public static String locate(View view, float x, float y) {
        KeyboardTarget containingKeyboard = findKeyboardTarget(view, x, y);
        if (containingKeyboard == null) {
            containingKeyboard = findKeyboardTargetFromRoot(view, x, y);
        }
        StrokeTarget strokeTarget = findStrokeTarget(view, x, y);
        if (strokeTarget == null) {
            strokeTarget = findStrokeTargetFromRoot(view, x, y);
        }
        if (strokeTarget != null) {
            // Stroke layouts reuse child metadata from other keyboard namespaces. Runtime logs showed
            // every touched position collapsing to S7_key_3 when descendant metadata was trusted.
            // The visible stroke board is a stable sparse 4x3 grid, so geometry is authoritative here.
            return locateStrokeGrid(strokeTarget.view, strokeTarget.x, strokeTarget.y);
        }
        KeyboardTarget keyboardTarget = containingKeyboard;
        if (keyboardTarget != null) {
            String keyboardClass = keyboardTarget.view.getClass().getName();
            if (keyboardClass.contains("T9Keyboard") && !isStrokeKeyboardClass(keyboardClass)) {
                // Current T9 layouts expose reused descendant ids from other keyboard namespaces.
                // Geometry keeps all nine keys in the S1 namespace and matches the validated 26-key path.
                return locateT9(keyboardTarget.view, keyboardTarget.x, keyboardTarget.y);
            }
            String located = locateChildKey(keyboardTarget.view, keyboardTarget.x, keyboardTarget.y);
            if (located != null) {
                return normalizeKeyForKeyboard(keyboardTarget.view, located);
            }
            // Split/tablet layouts expose real key metadata on descendants. If the pointer is in
            // a spacer or split gap, fail closed instead of mapping the whole carrier as a grid.
            if (hasDescendantKeyMetadata(keyboardTarget.view, 0) || isTabletLandscape(keyboardTarget.view)) {
                return null;
            }
            located = locateDirectKeyboard(keyboardTarget.view, keyboardTarget.x, keyboardTarget.y);
            if (located != null) {
                return located;
            }
        }
        String childKey = locateChildKey(view, x, y);
        if (childKey != null) {
            return normalizeKeyForKeyboard(
                    containingKeyboard == null ? view : containingKeyboard.view,
                    childKey
            );
        }
        return locateDirectKeyboard(view, x, y);
    }

    private static boolean hasDescendantKeyMetadata(View view, int depth) {
        if (view == null || depth > 10) {
            return false;
        }
        if (extractKey(view.getContentDescription()) != null || extractKey(view.getTag()) != null) {
            return true;
        }
        if (!(view instanceof ViewGroup)) {
            return false;
        }
        ViewGroup group = (ViewGroup) view;
        for (int i = 0; i < group.getChildCount(); i++) {
            if (hasDescendantKeyMetadata(group.getChildAt(i), depth + 1)) {
                return true;
            }
        }
        return false;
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
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            float[] childPoint = mapPointFromParentToChild(parent, child, x, y);
            if (childPoint == null || !isPointInsideView(child, childPoint[0], childPoint[1])) {
                continue;
            }
            float childX = childPoint[0];
            float childY = childPoint[1];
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
            // T9 descendants may expose reused S7/S2 ids. Keep the active keyboard namespace stable.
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
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            float[] childPoint = mapPointFromParentToChild(parent, child, x, y);
            if (childPoint == null || !isPointInsideView(child, childPoint[0], childPoint[1])) {
                continue;
            }
            float childX = childPoint[0];
            float childY = childPoint[1];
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
            return extractKey(view == null ? null : view.getContentDescription());
        }
        return findKeyOnHitPath((ViewGroup) view, Math.round(x), Math.round(y), 0);
    }

    private static String findKeyOnHitPath(ViewGroup parent, int x, int y, int depth) {
        if (parent == null || depth > 10) {
            return null;
        }
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            float[] childPoint = mapPointFromParentToChild(parent, child, x, y);
            if (childPoint == null || !isPointInsideView(child, childPoint[0], childPoint[1])) {
                continue;
            }
            if (child instanceof ViewGroup) {
                String nested = findKeyOnHitPath(
                        (ViewGroup) child,
                        Math.round(childPoint[0]),
                        Math.round(childPoint[1]),
                        depth + 1
                );
                if (nested != null) {
                    return nested;
                }
            }
            String key = extractKey(child.getContentDescription());
            if (key != null) {
                return key;
            }
            key = extractKey(child.getTag());
            if (key != null) {
                return key;
            }
        }
        String key = extractKey(parent.getContentDescription());
        return key != null ? key : extractKey(parent.getTag());
    }

    private static String locateStrokeChildKey(View view, float x, float y) {
        if (!(view instanceof ViewGroup)) {
            return extractStrokeKey(view == null ? null : view.getContentDescription());
        }
        return findStrokeKeyOnHitPath((ViewGroup) view, Math.round(x), Math.round(y), 0);
    }

    private static String findStrokeKeyOnHitPath(ViewGroup parent, int x, int y, int depth) {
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
            if (!rect.contains(x, y)) {
                continue;
            }
            if (child instanceof ViewGroup) {
                String nested = findStrokeKeyOnHitPath(
                        (ViewGroup) child,
                        x - child.getLeft(),
                        y - child.getTop(),
                        depth + 1
                );
                if (nested != null) {
                    return nested;
                }
            }
            String key = extractStrokeKey(child.getContentDescription());
            if (key != null) {
                return key;
            }
            key = extractStrokeKey(child.getTag());
            if (key != null) {
                return key;
            }
        }
        // The stroke keyboard carrier itself may expose a reused key description (observed as
        // "*" on the host). Treating that container metadata as the touched key collapses every
        // position to S7_key_star. Only descendants on the actual hit path are eligible here;
        // unresolved points continue to the per-key bounds fallback.
        return null;
    }

    private static View findChildAt(ViewGroup parent, int x, int y) {
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE) {
                continue;
            }
            float[] childPoint = mapPointFromParentToChild(parent, child, x, y);
            if (childPoint == null || !isPointInsideView(child, childPoint[0], childPoint[1])) {
                continue;
            }
            if (child instanceof ViewGroup) {
                View nested = findChildAt((ViewGroup) child, Math.round(childPoint[0]), Math.round(childPoint[1]));
                if (nested != null) {
                    return nested;
                }
            }
            return child;
        }
        return null;
    }

    /** Map a point from a parent canvas into the child's current visual local coordinates. */
    private static float[] mapPointFromParentToChild(ViewGroup parent, View child, float x, float y) {
        if (parent == null || child == null) return null;
        try {
            Matrix childToGlobal = new Matrix();
            child.transformMatrixToGlobal(childToGlobal);
            Matrix parentToGlobal = new Matrix();
            parent.transformMatrixToGlobal(parentToGlobal);
            Matrix globalToChild = new Matrix();
            if (!childToGlobal.invert(globalToChild)) return null;
            parentToGlobal.postConcat(globalToChild);
            float[] point = {x, y};
            parentToGlobal.mapPoints(point);
            return point;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isPointInsideView(View child, float x, float y) {
        return x >= 0f && y >= 0f && x <= child.getWidth() && y <= child.getHeight();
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
            String normalized = normalizeStrokeKeyWithPrefix(keyId, "S7_key_");
            return normalized != null ? normalized : keyId;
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
        String[][] rows = isEnglishQwertyKeyboard(view)
                ? new String[][]{ENGLISH_QWERTY_ROW_1, ENGLISH_QWERTY_ROW_2, ENGLISH_QWERTY_ROW_3}
                : new String[][]{QWERTY_ROW_1, QWERTY_ROW_2, QWERTY_ROW_3};
        if (row == 0) {
            return pickCenteredRow(rows[0], x, w, 0.0f, 10.0f);
        }
        if (row == 1) {
            return pickCenteredRow(rows[1], x, w, 0.5f, 10.0f);
        }
        if (row == 2) {
            return pickCenteredRow(rows[2], x, w, 1.15f, 10.0f);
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

    public static String locateStroke(View view, float x, float y) {
        return locateStrokeGrid(view, x, y);
    }

    private static String locateStrokeGrid(View view, float x, float y) {
        if (view == null) return null;
        float w = Math.max(1f, view.getWidth());
        float h = Math.max(1f, view.getHeight());
        float left = w * STROKE_GRID_LEFT_RATIO;
        float right = w * STROKE_GRID_RIGHT_RATIO;
        if (x < left || x > right || y < 0f || y > h) return null;
        int row = clamp((int) (y / (h / 4f)), 0, 3);
        int col = clamp((int) ((x - left) / ((right - left) / 3f)), 0, 2);
        return STROKE_KEYS[row * 3 + col];
    }

    public static Rect strokeKeyRectInRoot(View root, String keyId) {
        if (root == null || keyId == null) return null;
        View strokeView = findFirstStrokeKeyboard(root, 0);
        if (strokeView == null) return null;
        Rect local = strokeKeyRect(strokeView, keyId);
        if (local == null) return null;
        int[] rootLocation = new int[2];
        int[] strokeLocation = new int[2];
        try {
            root.getLocationInWindow(rootLocation);
            strokeView.getLocationInWindow(strokeLocation);
        } catch (Throwable ignored) {
            return null;
        }
        local.offset(strokeLocation[0] - rootLocation[0], strokeLocation[1] - rootLocation[1]);
        return local;
    }

    private static View findFirstStrokeKeyboard(View view, int depth) {
        if (view == null || depth > 10) return null;
        if (isStrokeKeyboardClass(view.getClass().getName()) && view.getVisibility() == View.VISIBLE && view.isShown()) {
            return view;
        }
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View found = findFirstStrokeKeyboard(group.getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    public static Rect strokeKeyRect(View view, String keyId) {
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

    public static Rect keyRect(View view, String keyId) {
        if (view == null || keyId == null) return null;
        String className = view.getClass().getName();
        String normalized = normalizeKeyForKeyboard(view, keyId);
        if (isStrokeKeyboardClass(className)) return strokeKeyRect(view, normalized);
        Rect directBounds = directGeometryKeyRect(view, normalized, className);
        if (directBounds != null && !isTabletLandscape(view)) return directBounds;
        Rect descendantBounds = findKeyBoundsInKeyboard(view, normalized);
        if (descendantBounds != null) return descendantBounds;
        // A split/tablet carrier is not a continuous keyboard. If its real child metadata did not
        // resolve this key, the point belongs to a split spacer or an unavailable generation. Do
        // not manufacture a neighbour rect from whole-view ratios.
        if (hasDescendantKeyMetadata(view, 0) || isTabletLandscape(view)) return null;
        return directBounds;
    }

    private static Rect directGeometryKeyRect(View view, String normalized, String className) {
        if (view == null || normalized == null || className == null) return null;
        float w = Math.max(1f, view.getWidth());
        float h = Math.max(1f, view.getHeight());
        float rowHeight = h / 4f;
        if (className.contains("QwertyKeyboard")) {
            String[][] rows = isEnglishQwertyKeyboard(view)
                    ? new String[][]{ENGLISH_QWERTY_ROW_1, ENGLISH_QWERTY_ROW_2, ENGLISH_QWERTY_ROW_3}
                    : new String[][]{QWERTY_ROW_1, QWERTY_ROW_2, QWERTY_ROW_3};
            float[] offsets = {0f, 0.5f, 1.15f};
            float unit = w / 10f;
            for (int row = 0; row < rows.length; row++) {
                for (int col = 0; col < rows[row].length; col++) {
                    if (!rows[row][col].equals(normalized)) continue;
                    float left = (offsets[row] + col) * unit;
                    return new Rect(Math.round(left), Math.round(row * rowHeight),
                            Math.round(left + unit), Math.round((row + 1) * rowHeight));
                }
            }
            if ("space".equals(normalized) || normalized.endsWith("_key_space")) {
                return new Rect(Math.round(unit * 2.4f), Math.round(3f * rowHeight),
                        Math.round(unit * 7.2f), Math.round(4f * rowHeight));
            }
            if ("dot".equals(normalized) || normalized.endsWith("_key_dot")) {
                return new Rect(Math.round(unit * 1.0f), Math.round(3f * rowHeight),
                        Math.round(unit * 2.4f), Math.round(4f * rowHeight));
            }
        }
        if (className.contains("T9Keyboard") && normalized.startsWith("S1_key_")) {
            try {
                int number = Integer.parseInt(normalized.substring("S1_key_".length()));
                if (number >= 1 && number <= 9) {
                    int index = number - 1;
                    float leftEdge = w * 0.20f;
                    float colWidth = w * 0.20f;
                    int row = index / 3;
                    int col = index % 3;
                    float left = leftEdge + col * colWidth;
                    return new Rect(Math.round(left), Math.round(row * rowHeight),
                            Math.round(left + colWidth), Math.round((row + 1) * rowHeight));
                }
            } catch (Throwable ignored) {
            }
        }
        if (className.contains("S4NumberKeyboard") && normalized.startsWith("S4_key_")) {
            for (int index = 0; index < NUMBER_KEYS_S4.length; index++) {
                if (!normalized.equals(NUMBER_KEYS_S4[index])) continue;
                int row = index / 3;
                int col = index % 3;
                float colWidth = w / 3f;
                float left = col * colWidth;
                return new Rect(Math.round(left), Math.round(row * rowHeight),
                        Math.round(left + colWidth), Math.round((row + 1) * rowHeight));
            }
        }
        return null;
    }

    /** Resolve the key's current visual bounds in the keyboard canvas' local coordinate space. */
    private static Rect findKeyBoundsInKeyboard(View keyboard, String keyId) {
        if (!(keyboard instanceof ViewGroup)) return null;
        View child = findKeyView((ViewGroup) keyboard, keyId, 0);
        if (child == null || child.getWidth() <= 0 || child.getHeight() <= 0) return null;
        RectF childBounds = new RectF(0f, 0f, child.getWidth(), child.getHeight());
        try {
            Matrix matrix = new Matrix();
            child.transformMatrixToGlobal(matrix);
            Matrix keyboardInverse = new Matrix();
            keyboard.transformMatrixToGlobal(keyboardInverse);
            if (!keyboardInverse.invert(keyboardInverse)) return null;
            matrix.postConcat(keyboardInverse);
            matrix.mapRect(childBounds);
        } catch (Throwable ignored) {
            return null;
        }
        Rect result = new Rect(
                Math.round(childBounds.left), Math.round(childBounds.top),
                Math.round(childBounds.right), Math.round(childBounds.bottom)
        );
        Rect keyboardBounds = new Rect(0, 0, keyboard.getWidth(), keyboard.getHeight());
        if (!result.intersect(keyboardBounds) || result.width() <= 1 || result.height() <= 1) return null;
        return result;
    }

    private static View findKeyView(ViewGroup parent, String keyId, int depth) {
        return findKeyView(parent, parent, keyId, depth);
    }

    private static View findKeyView(View keyboard, ViewGroup parent, String keyId, int depth) {
        if (depth > 10) return null;
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || !child.isShown()) continue;
            String candidate = extractKey(child.getContentDescription());
            if (candidate == null) candidate = extractKey(child.getTag());
            candidate = normalizeKeyForKeyboard(keyboard, candidate);
            if (keyId.equals(candidate)) return child;
            if (child instanceof ViewGroup) {
                View nested = findKeyView(keyboard, (ViewGroup) child, keyId, depth + 1);
                if (nested != null) return nested;
            }
        }
        return null;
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
        // Use the same authoritative geometry for labels and touch targeting. Descendant metadata is
        // reused and cannot safely identify individual stroke keys on current host builds.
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

    private static RectF strokeKeyBoundsFromChildren(View view, String keyId) {
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup root = (ViewGroup) view;
        RectF result = findStrokeChildBounds(root, keyId, 0f, 0f, 0);
        if (result != null && result.width() > 1f && result.height() > 1f) return result;
        return null;
    }

    private static RectF findStrokeChildBounds(ViewGroup parent, String keyId, float offsetX, float offsetY, int depth) {
        if (depth > 10) return null;
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child.getWidth() <= 0 || child.getHeight() <= 0) continue;
            float left = offsetX + child.getLeft();
            float top = offsetY + child.getTop();
            String candidate = extractStrokeKey(child.getContentDescription());
            if (candidate == null) candidate = extractStrokeKey(child.getTag());
            if (keyId.equals(candidate)) {
                return new RectF(left, top, left + child.getWidth(), top + child.getHeight());
            }
            if (child instanceof ViewGroup) {
                RectF nested = findStrokeChildBounds((ViewGroup) child, keyId, left, top, depth + 1);
                if (nested != null) return nested;
            }
        }
        return null;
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

    public static String normalizeKeyForKeyboard(View view, String keyId) {
        if (keyId == null) return null;
        String className = view == null ? "" : view.getClass().getName();
        if (isStrokeKeyboardClass(className)) {
            return normalizeStrokeKeyCandidate(keyId);
        }
        if (className.contains("T9Keyboard")) {
            if (keyId.startsWith("S1_key_")) return keyId;
            if (keyId.startsWith("S7_key_")) {
                if ("S7_key_1".equals(keyId)) return "S1_key_1";
                if ("S7_key_2".equals(keyId)) return "S1_key_2";
                if ("S7_key_3".equals(keyId)) return "S1_key_3";
                if ("S7_key_4".equals(keyId)) return "S1_key_4";
                if ("S7_key_5".equals(keyId)) return "S1_key_5";
                if ("S7_key_star".equals(keyId)) return "S1_key_6";
                if ("S7_key_symbol".equals(keyId)) return "S1_key_7";
                if ("S7_key_comma".equals(keyId)) return "S1_key_8";
                if ("S7_key_abc".equals(keyId)) return "S1_key_9";
            }
            String suffix = keyId.substring(keyId.indexOf("_key_") + 5).toLowerCase(Locale.ROOT);
            if ("q".equals(suffix)) return "S1_key_1";
            if ("w".equals(suffix)) return "S1_key_2";
            if ("e".equals(suffix)) return "S1_key_3";
            if ("a".equals(suffix)) return "S1_key_4";
            if ("s".equals(suffix)) return "S1_key_5";
            if ("d".equals(suffix)) return "S1_key_6";
            if ("z".equals(suffix)) return "S1_key_7";
            if ("x".equals(suffix)) return "S1_key_8";
            if ("c".equals(suffix)) return "S1_key_9";
        }
        if (isEnglishQwertyKeyboard(view) && keyId.startsWith("S2_key_")) {
            return "S3_key_" + keyId.substring("S2_key_".length());
        }
        if (isChineseQwertyKeyboard(view) && keyId.startsWith("S3_key_")) {
            return "S2_key_" + keyId.substring("S3_key_".length());
        }
        return keyId;
    }

    public static View findActiveKeyboardView(View root) {
        return findActiveKeyboardView(root, 0);
    }

    private static View findActiveKeyboardView(View view, int depth) {
        if (view == null || depth > 10 || view.getVisibility() != View.VISIBLE) return null;
        String className = view.getClass().getName();
        if ((isDirectKeyboardClass(className) || isStrokeKeyboardClass(className))
                && view.isShown() && view.getWidth() > 0 && view.getHeight() > 0) {
            return view;
        }
        if (!(view instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) view;
        for (int i = group.getChildCount() - 1; i >= 0; i--) {
            View found = findActiveKeyboardView(group.getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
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

    public static boolean isStrokeKeyboard(View view) {
        if (view == null) return false;
        if (isStrokeKeyboardClass(view.getClass().getName())) return true;
        return findStrokeTarget(view, view.getWidth() / 2f, view.getHeight() / 2f) != null;
    }

    private static boolean isStrokeKeyboardClass(String className) {
        return className != null &&
                (className.contains("S7StrokeT9Keyboard") ||
                        (className.contains("Stroke") && className.contains("Keyboard")));
    }

    private static boolean isEnglishQwertyKeyboard(View view) {
        String className = view == null ? "" : view.getClass().getName();
        return className.contains("S3EnglishQwertyKeyboard") || className.contains("EnglishQwerty");
    }

    private static boolean isChineseQwertyKeyboard(View view) {
        String className = view == null ? "" : view.getClass().getName();
        return className.contains("S2ChineseQwertyKeyboard") || className.contains("ChineseQwerty");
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
