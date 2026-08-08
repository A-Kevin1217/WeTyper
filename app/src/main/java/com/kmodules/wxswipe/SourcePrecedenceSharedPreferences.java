package com.kevcore.wetyper;

import android.content.SharedPreferences;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Read-through SharedPreferences view used when a device-protected runtime copy
 * is authoritative but an older credential-protected copy may be the only data
 * available after an upgrade. The primary device-protected store wins for reads;
 * writes update primary and best-effort mirror to fallback so post-unlock readers
 * are not left with stale credential-protected data.
 */
final class SourcePrecedenceSharedPreferences implements SharedPreferences {
    private static final String TOMBSTONE_KEY = "__wetyper_device_removed_keys";

    private final SharedPreferences primary;
    private final SharedPreferences fallback;

    SourcePrecedenceSharedPreferences(SharedPreferences primary, SharedPreferences fallback) {
        if (primary == null) {
            throw new IllegalArgumentException("primary SharedPreferences must not be null");
        }
        this.primary = primary;
        this.fallback = fallback;
    }

    @Override
    public Map<String, ?> getAll() {
        LinkedHashMap<String, Object> merged = new LinkedHashMap<>();
        if (fallback != null) {
            try {
                merged.putAll(fallback.getAll());
            } catch (Throwable ignored) {
            }
        }
        for (String key : tombstones()) {
            merged.remove(key);
        }
        try {
            for (Map.Entry<String, ?> entry : primary.getAll().entrySet()) {
                if (!TOMBSTONE_KEY.equals(entry.getKey())) {
                    merged.put(entry.getKey(), entry.getValue());
                }
            }
        } catch (Throwable ignored) {
        }
        return merged;
    }

    @Override
    public String getString(String key, String defValue) {
        if (safeContains(primary, key)) {
            try {
                return primary.getString(key, defValue);
            } catch (Throwable ignored) {
            }
        }
        if (isTombstoned(key)) {
            return defValue;
        }
        try {
            return fallback == null ? defValue : fallback.getString(key, defValue);
        } catch (Throwable ignored) {
            return defValue;
        }
    }

    @Override
    public Set<String> getStringSet(String key, Set<String> defValues) {
        if (safeContains(primary, key)) {
            try {
                return primary.getStringSet(key, defValues);
            } catch (Throwable ignored) {
            }
        }
        if (isTombstoned(key)) {
            return defValues;
        }
        try {
            return fallback == null ? defValues : fallback.getStringSet(key, defValues);
        } catch (Throwable ignored) {
            return defValues;
        }
    }

    @Override
    public int getInt(String key, int defValue) {
        if (safeContains(primary, key)) {
            try {
                return primary.getInt(key, defValue);
            } catch (Throwable ignored) {
            }
        }
        if (isTombstoned(key)) {
            return defValue;
        }
        try {
            return fallback == null ? defValue : fallback.getInt(key, defValue);
        } catch (Throwable ignored) {
            return defValue;
        }
    }

    @Override
    public long getLong(String key, long defValue) {
        if (safeContains(primary, key)) {
            try {
                return primary.getLong(key, defValue);
            } catch (Throwable ignored) {
            }
        }
        if (isTombstoned(key)) {
            return defValue;
        }
        try {
            return fallback == null ? defValue : fallback.getLong(key, defValue);
        } catch (Throwable ignored) {
            return defValue;
        }
    }

    @Override
    public float getFloat(String key, float defValue) {
        if (safeContains(primary, key)) {
            try {
                return primary.getFloat(key, defValue);
            } catch (Throwable ignored) {
            }
        }
        if (isTombstoned(key)) {
            return defValue;
        }
        try {
            return fallback == null ? defValue : fallback.getFloat(key, defValue);
        } catch (Throwable ignored) {
            return defValue;
        }
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        if (safeContains(primary, key)) {
            try {
                return primary.getBoolean(key, defValue);
            } catch (Throwable ignored) {
            }
        }
        if (isTombstoned(key)) {
            return defValue;
        }
        try {
            return fallback == null ? defValue : fallback.getBoolean(key, defValue);
        } catch (Throwable ignored) {
            return defValue;
        }
    }

    @Override
    public boolean contains(String key) {
        if (safeContains(primary, key)) {
            return true;
        }
        return !isTombstoned(key) && safeContains(fallback, key);
    }

    @Override
    public SharedPreferences.Editor edit() {
        return new Editor(primary.edit(), safeEdit(fallback), tombstones());
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        try {
            primary.registerOnSharedPreferenceChangeListener(listener);
        } catch (Throwable ignored) {
        }
        try {
            if (fallback != null) {
                fallback.registerOnSharedPreferenceChangeListener(listener);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        try {
            primary.unregisterOnSharedPreferenceChangeListener(listener);
        } catch (Throwable ignored) {
        }
        try {
            if (fallback != null) {
                fallback.unregisterOnSharedPreferenceChangeListener(listener);
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean safeContains(SharedPreferences preferences, String key) {
        if (preferences == null) {
            return false;
        }
        try {
            return preferences.contains(key);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isTombstoned(String key) {
        return key != null && tombstones().contains(key);
    }

    private Set<String> tombstones() {
        try {
            Set<String> stored = primary.getStringSet(TOMBSTONE_KEY, null);
            return stored == null ? new LinkedHashSet<String>() : new LinkedHashSet<String>(stored);
        } catch (Throwable ignored) {
            return new LinkedHashSet<String>();
        }
    }

    private static SharedPreferences.Editor safeEdit(SharedPreferences preferences) {
        if (preferences == null) {
            return null;
        }
        try {
            return preferences.edit();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private final class Editor implements SharedPreferences.Editor {
        private final SharedPreferences.Editor primaryEditor;
        private final SharedPreferences.Editor fallbackEditor;
        private final LinkedHashSet<String> tombstones;

        private Editor(
                SharedPreferences.Editor primaryEditor,
                SharedPreferences.Editor fallbackEditor,
                Set<String> tombstones) {
            this.primaryEditor = primaryEditor;
            this.fallbackEditor = fallbackEditor;
            this.tombstones = new LinkedHashSet<String>(tombstones);
        }

        @Override
        public SharedPreferences.Editor putString(String key, String value) {
            rememberValue(key);
            primaryEditor.putString(key, value);
            try {
                if (fallbackEditor != null) fallbackEditor.putString(key, value);
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public SharedPreferences.Editor putStringSet(String key, Set<String> values) {
            rememberValue(key);
            primaryEditor.putStringSet(key, values);
            try {
                if (fallbackEditor != null) fallbackEditor.putStringSet(key, values);
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public SharedPreferences.Editor putInt(String key, int value) {
            rememberValue(key);
            primaryEditor.putInt(key, value);
            try {
                if (fallbackEditor != null) fallbackEditor.putInt(key, value);
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public SharedPreferences.Editor putLong(String key, long value) {
            rememberValue(key);
            primaryEditor.putLong(key, value);
            try {
                if (fallbackEditor != null) fallbackEditor.putLong(key, value);
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public SharedPreferences.Editor putFloat(String key, float value) {
            rememberValue(key);
            primaryEditor.putFloat(key, value);
            try {
                if (fallbackEditor != null) fallbackEditor.putFloat(key, value);
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public SharedPreferences.Editor putBoolean(String key, boolean value) {
            rememberValue(key);
            primaryEditor.putBoolean(key, value);
            try {
                if (fallbackEditor != null) fallbackEditor.putBoolean(key, value);
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public SharedPreferences.Editor remove(String key) {
            rememberRemoval(key);
            primaryEditor.remove(key);
            try {
                if (fallbackEditor != null) fallbackEditor.remove(key);
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public SharedPreferences.Editor clear() {
            tombstones.clear();
            for (String key : getAll().keySet()) {
                if (!TOMBSTONE_KEY.equals(key)) {
                    tombstones.add(key);
                }
            }
            primaryEditor.clear();
            try {
                if (fallbackEditor != null) fallbackEditor.clear();
            } catch (Throwable ignored) {
            }
            return this;
        }

        @Override
        public boolean commit() {
            persistTombstones();
            boolean primaryCommitted = primaryEditor.commit();
            if (fallbackEditor != null) {
                try {
                    fallbackEditor.commit();
                } catch (Throwable ignored) {
                }
            }
            return primaryCommitted;
        }

        @Override
        public void apply() {
            persistTombstones();
            primaryEditor.apply();
            if (fallbackEditor != null) {
                try {
                    fallbackEditor.apply();
                } catch (Throwable ignored) {
                }
            }
        }

        private void rememberValue(String key) {
            if (key != null && !TOMBSTONE_KEY.equals(key)) {
                tombstones.remove(key);
            }
        }

        private void rememberRemoval(String key) {
            if (key != null && !TOMBSTONE_KEY.equals(key)) {
                tombstones.add(key);
            }
        }

        private void persistTombstones() {
            if (tombstones.isEmpty()) {
                primaryEditor.remove(TOMBSTONE_KEY);
            } else {
                primaryEditor.putStringSet(TOMBSTONE_KEY, new LinkedHashSet<String>(tombstones));
            }
        }
    }
}
