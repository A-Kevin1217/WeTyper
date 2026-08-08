package com.kevcore.wetyper

import android.content.SharedPreferences

/** Delegates reads/listeners while rejecting every mutation when read-only. */
class GuardedSharedPreferences(
    private val delegate: SharedPreferences,
    private val readOnly: () -> Boolean
) : SharedPreferences by delegate {
    override fun edit(): SharedPreferences.Editor =
        if (readOnly()) NoOpEditor else runCatching { delegate.edit() }.getOrElse { NoOpEditor }

    private object NoOpEditor : SharedPreferences.Editor {
        override fun putString(key: String?, value: String?) = this
        override fun putStringSet(key: String?, values: MutableSet<String>?) = this
        override fun putInt(key: String?, value: Int) = this
        override fun putLong(key: String?, value: Long) = this
        override fun putFloat(key: String?, value: Float) = this
        override fun putBoolean(key: String?, value: Boolean) = this
        override fun remove(key: String?) = this
        override fun clear() = this
        override fun commit(): Boolean = false
        override fun apply() = Unit
    }
}
