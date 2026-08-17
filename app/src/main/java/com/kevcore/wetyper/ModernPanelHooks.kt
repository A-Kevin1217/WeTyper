package com.kevcore.wetyper

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.view.View
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.loadClassOrNull
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.Executors

object ModernPanelHooks {
    private const val CLIPBOARD_SCROLL_VIEW =
        "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView"
    private const val CLIPBOARD_DAO_MANAGER = "com.tencent.wetype.plugin.hld.dao.c"
    private const val CLIPBOARD_RECORD_CLASS = "com.tencent.wetype.plugin.hld.clipboard.C"
    private const val EMOJI_CONTENT_VIEW = "com.tencent.wetype.plugin.hld.emoji.w"
    private const val EMOJI_RECORD_CLASS = "a7.c"
    private val clipboardDaoExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "WeTyper-ClipboardDao").apply { isDaemon = true }
    }

    @Volatile
    private var clipboardInstalled = false

    @Volatile
    private var emojiInstalled = false

    @Volatile
    private var imeService: InputMethodService? = null

    @Volatile
    private var lastAutoReturnMs = 0L

    fun install(classLoader: ClassLoader) {
        if (!ModernActionSettings.isPanelBehaviorEnabled()) return
        val needsClipboard = isClipboardBehaviorEnabled()
        val needsEmoji = isEmojiBehaviorEnabled()
        if ((!needsClipboard || clipboardInstalled) && (!needsEmoji || emojiInstalled)) return
        val hookCount = (if (needsClipboard && !clipboardInstalled) hookClipboard(classLoader) else 0) +
            (if (needsEmoji && !emojiInstalled) hookEmojiClicks(classLoader) else 0)
        if ((!needsClipboard || clipboardInstalled) && (!needsEmoji || emojiInstalled)) {
            Log.i("Success: Hook Modern clipboard/emoji panel behavior count=$hookCount")
        } else {
            Log.i("Diagnostic: Modern clipboard/emoji panel behavior classes not ready; will retry")
        }
    }

    fun bindImeService(service: InputMethodService?) {
        imeService = service
    }

    private fun isClipboardBehaviorEnabled(): Boolean =
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED,
            ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED
        ) || ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
            ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED
        )

    private fun isEmojiBehaviorEnabled(): Boolean =
        ActionConfig.getBooleanForHook(
            ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED,
            ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED
        )

    private fun hookClipboard(classLoader: ClassLoader): Int {
        val clazz = loadClassOrNull(CLIPBOARD_SCROLL_VIEW, classLoader) ?: run {
            Log.i("Diagnostic: WeType 3.5.2 panel descriptor lookup fail-closed missing=$CLIPBOARD_SCROLL_VIEW")
            return 0
        }
        var count = 0
        clazz.declaredMethods.forEach { method ->
            val params = method.parameterTypes
            if (method.name != "m" || method.returnType != Void.TYPE || params.size != 2 ||
                params[0].name != CLIPBOARD_RECORD_CLASS || params[1] != Int::class.javaPrimitiveType
            ) return@forEach
            method.isAccessible = true
            method.hookAfter { param ->
                if (!ModernActionSettings.isPanelBehaviorEnabled()) return@hookAfter
                val context = contextFrom(param.thisObject)
                if (ActionConfig.getBooleanForHook(
                        ActionConfig.KEY_UI_CLIPBOARD_PIN_TOP_ENABLED,
                        ActionConfig.DEFAULT_UI_CLIPBOARD_PIN_TOP_ENABLED
                    )
                ) {
                    pinClipboardRecord(param.args.firstOrNull(), context)
                }
                if (ActionConfig.getBooleanForHook(
                        ActionConfig.KEY_UI_CLIPBOARD_AUTO_RETURN_ENABLED,
                        ActionConfig.DEFAULT_UI_CLIPBOARD_AUTO_RETURN_ENABLED
                    )
                ) {
                    scheduleAutoReturn("clipboard")
                }
            }
            count++
        }
        if (count == 0) {
            Log.i("Diagnostic: WeType 3.5.2 clipboard paste success descriptor fail-closed class=$CLIPBOARD_SCROLL_VIEW expected=m($CLIPBOARD_RECORD_CLASS,int)")
        }
        Log.i("Success: Hook Modern clipboard callbacks count=$count")
        if (count > 0) clipboardInstalled = true
        return count
    }

    private fun hookEmojiClicks(classLoader: ClassLoader): Int {
        val clazz = loadClassOrNull(EMOJI_CONTENT_VIEW, classLoader) ?: run {
            Log.i("Diagnostic: WeType 3.5.2 emoji commit descriptor fail-closed missing=$EMOJI_CONTENT_VIEW")
            return 0
        }
        var count = 0
        clazz.declaredMethods.forEach { method ->
            val params = method.parameterTypes
            if (method.name != "a" || method.returnType != Void.TYPE || params.size != 2 ||
                params[0].name != EMOJI_RECORD_CLASS || params[1] != Boolean::class.javaPrimitiveType
            ) return@forEach
            method.isAccessible = true
            method.hookAfter { param ->
                if (!ModernActionSettings.isPanelBehaviorEnabled()) return@hookAfter
                if (param.args.firstOrNull() == null || param.args.getOrNull(1) != true) return@hookAfter
                if (ActionConfig.getBooleanForHook(
                        ActionConfig.KEY_UI_EMOJI_AUTO_RETURN_ENABLED,
                        ActionConfig.DEFAULT_UI_EMOJI_AUTO_RETURN_ENABLED
                    )
                ) {
                    scheduleAutoReturn("emoji")
                }
            }
            count++
        }
        if (count == 0) {
            Log.i("Diagnostic: WeType 3.5.2 emoji commit descriptor fail-closed class=$EMOJI_CONTENT_VIEW expected=a($EMOJI_RECORD_CLASS,boolean)")
        }
        Log.i("Success: Hook Modern emoji callbacks count=$count")
        if (count > 0) emojiInstalled = true
        return count
    }

    private fun scheduleAutoReturn(reason: String) {
        val now = System.currentTimeMillis()
        if (now - lastAutoReturnMs in 0..179) return
        lastAutoReturnMs = now
        val service = imeService ?: return
        Log.i("Success: Modern panel auto return reason=$reason")
        ActionExecutor.returnToMainKeyboardDelayed(service, 16L)
    }

    private fun pinClipboardRecord(source: Any?, context: Context?): Boolean {
        val record = findClipboardRecord(source) ?: return false
        if (clipboardRecordType(record) != 0) return false
        val content = clipboardRecordContent(record) ?: return false
        if (content.isEmpty()) return false
        val oldTime = clipboardRecordCreateTime(record)
        val now = maxOf(System.currentTimeMillis(), oldTime + 1L)
        val timeUpdated = updateClipboardRecordCreateTime(record, now)
        if (!timeUpdated) return false
        return runCatching {
            clipboardDaoExecutor.execute {
                if (updateClipboardRecordInDao(record)) {
                    Log.i("Success: Modern clipboard record pin-top createTime updated in DAO")
                } else {
                    Log.i("Diagnostic: WeType 3.5.2 clipboard pin-top DAO persist fail-closed")
                }
            }
            true
        }.getOrElse {
            Log.i("Diagnostic: WeType 3.5.2 clipboard pin-top DAO schedule fail-closed ${it.javaClass.simpleName}")
            false
        }
    }

    private fun findClipboardRecord(source: Any?): Any? {
        if (source == null) return null
        if (isClipboardRecord(source)) return source
        val visited = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
        return findClipboardRecordRecursive(source, visited, 0)
    }

    private fun findClipboardRecordRecursive(source: Any?, visited: MutableSet<Any>, depth: Int): Any? {
        if (source == null || depth > 4 || !visited.add(source)) return null
        if (isClipboardRecord(source)) return source
        if (source is Iterable<*>) {
            source.forEach { findClipboardRecordRecursive(it, visited, depth + 1)?.let { record -> return record } }
            return null
        }
        if (source.javaClass.isArray) {
            repeat(java.lang.reflect.Array.getLength(source)) { index ->
                findClipboardRecordRecursive(java.lang.reflect.Array.get(source, index), visited, depth + 1)
                    ?.let { return it }
            }
            return null
        }
        var clazz: Class<*>? = source.javaClass
        while (clazz != null) {
            clazz.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers)) return@forEach
                runCatching {
                    field.isAccessible = true
                    findClipboardRecordRecursive(field.get(source), visited, depth + 1)
                }.getOrNull()?.let { return it }
            }
            clazz = clazz.superclass
        }
        return null
    }

    private fun isClipboardRecord(value: Any): Boolean {
        if (!value.javaClass.name.startsWith("com.tencent.wetype.plugin.hld.clipboard.")) return false
        if (value is View || value is Context || value is CharSequence || value is Collection<*>) return false
        return !clipboardRecordContent(value).isNullOrEmpty()
    }

    private fun clipboardRecordType(record: Any): Int? {
        (invokeNoArg(record, "getType") as? Number)?.let { return it.toInt() }
        (invokeNoArg(record, "q") as? Number)?.let { return it.toInt() }
        var clazz: Class<*>? = record.javaClass
        while (clazz != null) {
            clazz.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers) ||
                    field.type !in arrayOf(Int::class.javaPrimitiveType, Int::class.javaObjectType,
                        Long::class.javaPrimitiveType, Long::class.javaObjectType)
                ) return@forEach
                runCatching {
                    field.isAccessible = true
                    (field.get(record) as? Number)?.toInt()
                }.getOrNull()?.takeIf { it == 0 || it == 1 }?.let { return it }
            }
            clazz = clazz.superclass
        }
        Log.i("Diagnostic: WeType 3.5.2 clipboard record type descriptor fail-closed record=${record.javaClass.name}")
        return null
    }

    private fun clipboardRecordContent(record: Any): String? {
        invokeNoArg(record, "a")?.let { if (it is String && it.isNotEmpty()) return it }
        var clazz: Class<*>? = record.javaClass
        while (clazz != null) {
            clazz.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers) || field.type != String::class.java) return@forEach
                runCatching {
                    field.isAccessible = true
                    field.get(record) as? String
                }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { return it }
            }
            clazz = clazz.superclass
        }
        return null
    }

    private fun clipboardRecordCreateTime(record: Any): Long {
        // WeType 3.5.2 Room DAO sorts clipboard panels by `createTime Desc`.
        // In ImeClipboardRecordItem, getter c() == getCreateTime and setter u(long) updates it.
        (invokeNoArg(record, "c") as? Number)?.let { return it.toLong() }
        var clazz: Class<*>? = record.javaClass
        while (clazz != null) {
            clazz.declaredFields.forEach { field ->
                if (Modifier.isStatic(field.modifiers) ||
                    field.type !in arrayOf(Long::class.javaPrimitiveType, Long::class.javaObjectType,
                        Int::class.javaPrimitiveType, Int::class.javaObjectType)
                ) return@forEach
                val value = runCatching {
                    field.isAccessible = true
                    (field.get(record) as? Number)?.toLong()
                }.getOrNull() ?: return@forEach
                if (value > 946656000000L) return value
            }
            clazz = clazz.superclass
        }
        return 0L
    }

    private fun updateClipboardRecordCreateTime(record: Any, timestamp: Long): Boolean {
        val methods = record.javaClass.methods.sortedBy { if (it.name == "u") 0 else 1 }
        methods.forEach { method ->
            if (Modifier.isStatic(method.modifiers) || method.parameterTypes.size != 1) return@forEach
            val type = method.parameterTypes[0]
            if (type !in arrayOf(Long::class.javaPrimitiveType, Long::class.javaObjectType)) return@forEach
            if (method.name != "u") return@forEach
            if (runCatching {
                    method.isAccessible = true
                    method.invoke(record, timestamp)
                }.isSuccess
            ) return true
        }
        Log.i("Diagnostic: WeType 3.5.2 clipboard createTime setter descriptor fail-closed record=${record.javaClass.name}")
        return false
    }

    private fun updateClipboardRecordInDao(record: Any): Boolean {
        val managerClass = loadClassOrNull(CLIPBOARD_DAO_MANAGER, record.javaClass.classLoader)
            ?: run {
                Log.i("Diagnostic: WeType 3.5.2 DAO descriptor lookup fail-closed missing=$CLIPBOARD_DAO_MANAGER")
                return false
            }
        val manager = managerClass.declaredFields.firstNotNullOfOrNull { field ->
            if (!Modifier.isStatic(field.modifiers) || !managerClass.isAssignableFrom(field.type)) return@firstNotNullOfOrNull null
            runCatching { field.isAccessible = true; field.get(null) }.getOrNull()
        } ?: managerClass.declaredFields.firstNotNullOfOrNull { field ->
            if (!Modifier.isStatic(field.modifiers)) return@firstNotNullOfOrNull null
            runCatching { field.isAccessible = true; field.get(null) }.getOrNull()
                ?.takeIf { it.javaClass.name == CLIPBOARD_DAO_MANAGER }
        } ?: run {
            Log.i("Diagnostic: WeType 3.5.2 DAO singleton descriptor fail-closed class=${managerClass.name}")
            return false
        }
        val dao = invokeNoArg(manager, "a")?.takeIf { it.javaClass.interfaces.any { iface -> iface.name == "com.tencent.wetype.plugin.hld.dao.a" } }
            ?: run {
                Log.i("Diagnostic: WeType 3.5.2 clipboard DAO accessor fail-closed class=${manager.javaClass.name}")
                return false
            }
        dao.javaClass.methods.forEach { method ->
            if (Modifier.isStatic(method.modifiers) || method.parameterTypes.size != 1 ||
                !method.parameterTypes[0].isAssignableFrom(record.javaClass)
            ) return@forEach
            if (method.name != "c") return@forEach
            if (runCatching { method.isAccessible = true; method.invoke(dao, record) }.isSuccess) return true
        }
        Log.i("Diagnostic: WeType 3.5.2 DAO update method descriptor fail-closed record=${record.javaClass.name}")
        return false
    }

    private fun contextFrom(source: Any?): Context? = when (source) {
        is View -> source.context
        is Context -> source
        else -> imeService
    }

    private fun invokeNoArg(receiver: Any, name: String): Any? {
        val method: Method = receiver.javaClass.methods.firstOrNull {
            it.name == name && it.parameterTypes.isEmpty()
        } ?: return null
        return runCatching { method.isAccessible = true; method.invoke(receiver) }.getOrNull()
    }
}
