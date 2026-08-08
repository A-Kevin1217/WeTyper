package com.kevcore.wetyper

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper

/**
 * SharedPreferences overlay that batches rapid UI edits into one storage commit.
 * Reads include pending values immediately; no receiver or remote listener fires until flush.
 */
class DebouncedSharedPreferences(
    private val delegate: SharedPreferences,
    private val debounceMs: Long = 800L
) : SharedPreferences {
    private val lock = Any()
    private val handler = Handler(Looper.getMainLooper())
    private val pending = LinkedHashMap<String, Any?>()
    private var clearPending = false
    private var flushListener: ((saved: Boolean) -> Unit)? = null
    private val flushRunnable = Runnable { flush(notify = true) }

    override fun getAll(): MutableMap<String, *> = synchronized(lock) {
        val result = if (clearPending) LinkedHashMap() else LinkedHashMap(delegate.all)
        pending.forEach { (key, value) ->
            if (value === REMOVED) result.remove(key) else result[key] = value
        }
        result
    }

    override fun getString(key: String?, defValue: String?): String? = value(key, defValue) as? String
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (value(key, defValues) as? Set<String>)?.toMutableSet()
    override fun getInt(key: String?, defValue: Int): Int = value(key, defValue) as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = value(key, defValue) as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = value(key, defValue) as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = value(key, defValue) as? Boolean ?: defValue

    override fun contains(key: String?): Boolean {
        key ?: return false
        return synchronized(lock) {
            when (pending[key]) {
                REMOVED -> false
                null -> !clearPending && delegate.contains(key)
                else -> true
            }
        }
    }

    override fun edit(): SharedPreferences.Editor = Editor()

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        delegate.registerOnSharedPreferenceChangeListener(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        delegate.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun setFlushListener(listener: ((saved: Boolean) -> Unit)?) {
        synchronized(lock) { flushListener = listener }
    }

    fun hasPendingChanges(): Boolean = synchronized(lock) { clearPending || pending.isNotEmpty() }

    fun flush(notify: Boolean = true): Boolean {
        val snapshot: Map<String, Any?>
        val shouldClear: Boolean
        synchronized(lock) {
            handler.removeCallbacks(flushRunnable)
            if (!clearPending && pending.isEmpty()) return true
            snapshot = LinkedHashMap(pending)
            shouldClear = clearPending
            pending.clear()
            clearPending = false
        }
        val editor = delegate.edit()
        if (shouldClear) editor.clear()
        snapshot.forEach { (key, value) -> putValue(editor, key, value) }
        val saved = editor.commit()
        if (!saved) {
            synchronized(lock) {
                clearPending = clearPending || shouldClear
                snapshot.forEach { (key, value) -> pending.putIfAbsent(key, value) }
            }
        }
        if (notify) flushListener?.invoke(saved)
        return saved
    }

    private fun value(key: String?, default: Any?): Any? {
        key ?: return default
        return synchronized(lock) {
            when (val pendingValue = pending[key]) {
                REMOVED -> default
                null -> if (clearPending) default else delegate.all[key] ?: default
                else -> pendingValue
            }
        }
    }

    private fun enqueue(clear: Boolean, changes: Map<String, Any?>) {
        synchronized(lock) {
            if (clear) {
                clearPending = true
                pending.clear()
            }
            pending.putAll(changes)
            handler.removeCallbacks(flushRunnable)
            handler.postDelayed(flushRunnable, debounceMs)
        }
    }

    private inner class Editor : SharedPreferences.Editor {
        private val changes = LinkedHashMap<String, Any?>()
        private var clear = false
        override fun putString(key: String?, value: String?) = put(key, value ?: REMOVED)
        override fun putStringSet(key: String?, values: MutableSet<String>?) = put(key, values?.toSet() ?: REMOVED)
        override fun putInt(key: String?, value: Int) = put(key, value)
        override fun putLong(key: String?, value: Long) = put(key, value)
        override fun putFloat(key: String?, value: Float) = put(key, value)
        override fun putBoolean(key: String?, value: Boolean) = put(key, value)
        override fun remove(key: String?) = put(key, REMOVED)
        override fun clear(): SharedPreferences.Editor = apply { clear = true; changes.clear() }
        override fun commit(): Boolean { enqueue(clear, changes); return true }
        override fun apply() { enqueue(clear, changes) }
        private fun put(key: String?, value: Any?): SharedPreferences.Editor = apply {
            if (key != null) changes[key] = value
        }
    }

    private companion object {
        private val REMOVED = Any()
        fun putValue(editor: SharedPreferences.Editor, key: String, value: Any?) {
            when (value) {
                REMOVED -> editor.remove(key)
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                null -> editor.remove(key)
            }
        }
    }
}
