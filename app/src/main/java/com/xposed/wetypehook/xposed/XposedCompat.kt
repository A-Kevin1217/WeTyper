package com.xposed.wetypehook.xposed

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.Log as AndroidLog
import android.view.View
import com.kevcore.wetyper.ModernXposedServiceBridge
import com.kevcore.wetyper.PersistentDebugLogger
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Executable
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap

private data class ClassCacheKey(
    val name: String,
    val classLoader: ClassLoader?
)

private data class FieldCacheKey(
    val owner: Class<*>,
    val name: String
)

private data class InvokeMethodCacheKey(
    val owner: Class<*>,
    val name: String,
    val isStatic: Boolean,
    val argumentSignature: List<String?>
)

object HookEnvironment {
    @Volatile
    private var currentClassLoader: ClassLoader? = null

    @Volatile
    private var currentLogTag: String = "xposed"

    @Volatile
    private var backend: XposedHookBackend? = null

    private val trackedCallbacks = Collections.synchronizedMap(
        WeakHashMap<View, MutableSet<Runnable>>()
    )

    fun init(classLoader: ClassLoader?, logTag: String) {
        currentClassLoader = classLoader
        currentLogTag = logTag
    }

    fun attach(backend: XposedHookBackend) {
        this.backend = backend
        cancelTrackedCallbacks()
    }

    internal fun backend(): XposedHookBackend =
        backend ?: error("Xposed backend is not attached")

    fun remotePreferences(name: String): SharedPreferences =
        remotePreferencesOrNull(name)
            ?: error("Remote preferences are unavailable: $name")

    fun remotePreferencesOrNull(name: String): SharedPreferences? =
        ModernXposedServiceBridge.remotePreferencesOrNull(name)
            ?: runCatching { backend?.remotePreferences(name) }.getOrNull()

    fun openRemoteFile(name: String): ParcelFileDescriptor =
        ModernXposedServiceBridge.openRemoteFileOrNull(name)
            ?: runCatching { backend?.openRemoteFile(name) }.getOrNull()
            ?: error("Remote file is unavailable: $name")

    fun listRemoteFiles(): Array<String> {
        ModernXposedServiceBridge.listRemoteFilesOrNull()?.let { return it }
        return runCatching { backend?.listRemoteFiles() }.getOrNull() ?: emptyArray()
    }

    fun supportsRemoteResources(): Boolean =
        backend?.supportsRemoteResources() == true ||
            ModernXposedServiceBridge.isRemoteAccessAvailable()

    fun frameworkInfo(): HookFrameworkInfo? =
        runCatching { backend?.frameworkInfo() }
            .getOrNull()
            ?.takeIf { it.hasIdentity }

    fun prepareForHotReload() {
        cancelTrackedCallbacks()
        backend?.prepareForHotReload()
    }

    fun finishHotReload(oldHandles: List<XposedInterface.HookHandle>) {
        backend?.finishHotReload(oldHandles) ?: oldHandles.forEach { handle ->
            runCatching { handle.unhook() }
        }
    }

    fun postTracked(view: View, delayMillis: Long = 0L, action: () -> Unit): Boolean {
        if (!view.isAttachedToWindow && view.handler == null) return false
        lateinit var runnable: Runnable
        runnable = Runnable {
            try {
                action()
            } finally {
                synchronized(trackedCallbacks) {
                    trackedCallbacks[view]?.let { callbacks ->
                        callbacks.remove(runnable)
                        if (callbacks.isEmpty()) trackedCallbacks.remove(view)
                    }
                }
            }
        }
        synchronized(trackedCallbacks) {
            trackedCallbacks.getOrPut(view) { LinkedHashSet() }.add(runnable)
        }
        val posted = if (delayMillis > 0L) {
            (view.handler ?: Handler(Looper.getMainLooper())).postDelayed(runnable, delayMillis)
        } else {
            view.post(runnable)
        }
        if (!posted) {
            synchronized(trackedCallbacks) {
                trackedCallbacks[view]?.let { callbacks ->
                    callbacks.remove(runnable)
                    if (callbacks.isEmpty()) trackedCallbacks.remove(view)
                }
            }
        }
        return posted
    }

    fun cancelTrackedCallbacks() {
        val pending = synchronized(trackedCallbacks) {
            trackedCallbacks.entries.flatMap { (view, callbacks) ->
                callbacks.map { callback -> view to callback }
            }.also { trackedCallbacks.clear() }
        }
        pending.forEach { (view, callback) ->
            runCatching { view.removeCallbacks(callback) }
        }
    }

    internal fun resolveClassLoader(explicitClassLoader: ClassLoader?): ClassLoader? =
        explicitClassLoader ?: currentClassLoader

    internal fun logTag(): String = currentLogTag
}

enum class HookExceptionMode {
    PROTECTIVE,
    PASSTHROUGH
}

interface XposedHookBackend {
    fun hookBefore(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Unit
    )

    fun hookAfter(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Unit
    )

    fun hookBeforeAfter(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        before: (HookParam) -> Unit,
        after: (HookParam) -> Unit
    )

    fun hookReplace(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Any?
    )

    fun invokeOriginal(param: HookParam): Any?

    fun log(priority: Int, tag: String, message: String, throwable: Throwable?)

    fun remotePreferences(name: String): SharedPreferences =
        error("Remote preferences are unavailable on this Xposed backend: $name")

    fun openRemoteFile(name: String): ParcelFileDescriptor =
        error("Remote files are unavailable on this Xposed backend: $name")

    fun listRemoteFiles(): Array<String> =
        error("Remote file listing is unavailable on this Xposed backend")

    fun supportsRemoteResources(): Boolean = false

    fun frameworkInfo(): HookFrameworkInfo? = null

    fun prepareForHotReload() {}

    fun finishHotReload(oldHandles: List<XposedInterface.HookHandle>) {
        oldHandles.forEach { handle ->
            runCatching { handle.unhook() }
        }
    }
}

object Log {
    fun i(message: Any?) {
        log("INFO", message)
    }

    /** Writes only to LSPosed/framework logging; excludes the in-app persistent debug file. */
    fun framework(message: Any?) {
        val text = message?.let {
            if (it is Throwable) it.message ?: it.javaClass.name else it.toString()
        } ?: "null"
        val throwable = message as? Throwable
        HookEnvironment.backend().log(AndroidLog.INFO, HookEnvironment.logTag(), "[I] $text", throwable)
    }

    fun e(message: Any?) {
        log("ERROR", message)
    }

    private fun log(level: String, message: Any?) {
        val priority = if (level == "ERROR") AndroidLog.ERROR else AndroidLog.INFO
        val text = message?.let {
            if (it is Throwable) it.message ?: it.javaClass.name else it.toString()
        } ?: "null"
        val throwable = message as? Throwable
        val tag = HookEnvironment.logTag()
        HookEnvironment.backend().log(priority, tag, "[$level] $text", throwable)
        if (shouldPersist(level, text, throwable)) {
            PersistentDebugLogger.append(level, tag, text, throwable)
        }
    }

    @JvmStatic
    fun shouldPersist(level: String, text: String, throwable: Throwable?): Boolean {
        if (level == "ERROR" || throwable != null) return true
        val normalized = text.lowercase()
        if (normalized.contains("failed") ||
            normalized.contains("fail-closed") ||
            normalized.contains("error") ||
            normalized.contains("exception") ||
            normalized.contains("crash") ||
            normalized.contains("missing") ||
            normalized.contains("not found") ||
            normalized.contains("unavailable") ||
            normalized.contains("reject") ||
            normalized.contains("timeout")
        ) {
            return true
        }
        return !text.startsWith("Diagnostic:") && !text.startsWith("Success:")
    }
}

private val primitiveToWrapper = mapOf(
    Boolean::class.javaPrimitiveType to Boolean::class.javaObjectType,
    Byte::class.javaPrimitiveType to Byte::class.javaObjectType,
    Char::class.javaPrimitiveType to Char::class.javaObjectType,
    Double::class.javaPrimitiveType to Double::class.javaObjectType,
    Float::class.javaPrimitiveType to Float::class.javaObjectType,
    Int::class.javaPrimitiveType to Int::class.javaObjectType,
    Long::class.javaPrimitiveType to Long::class.javaObjectType,
    Short::class.javaPrimitiveType to Short::class.javaObjectType,
    Void.TYPE to Void::class.java
)

private fun boxed(clazz: Class<*>): Class<*> = primitiveToWrapper[clazz] ?: clazz

private val classCache = ConcurrentHashMap<ClassCacheKey, Class<*>>()
private val fieldCache = ConcurrentHashMap<FieldCacheKey, Field>()
private val invokeMethodCache = ConcurrentHashMap<InvokeMethodCacheKey, Method>()

fun loadClassOrNull(className: String, classLoader: ClassLoader? = null): Class<*>? {
    val resolvedClassLoader = HookEnvironment.resolveClassLoader(classLoader)
    val key = ClassCacheKey(className, resolvedClassLoader)
    classCache[key]?.let { return it }

    val loadedClass = runCatching {
        Class.forName(className, false, resolvedClassLoader)
    }.getOrNull()
    if (loadedClass != null) {
        classCache[key] = loadedClass
    }
    return loadedClass
}

fun findMethod(
    className: String,
    classLoader: ClassLoader? = null,
    predicate: Method.() -> Boolean
): Method {
    val owner = loadClassOrNull(className, classLoader)
        ?: throw ClassNotFoundException("Class not found: $className")
    return owner.findMethod(predicate)
}

fun findMethodInHierarchy(
    className: String,
    classLoader: ClassLoader? = null,
    predicate: Method.() -> Boolean
): Method {
    val owner = loadClassOrNull(className, classLoader)
        ?: throw ClassNotFoundException("Class not found: $className")
    return owner.findMethodInHierarchy(predicate)
}

fun Class<*>.findMethod(predicate: Method.() -> Boolean): Method {
    declaredMethods.firstOrNull(predicate)?.let { method ->
        method.isAccessible = true
        return method
    }
    throw NoSuchMethodException("No method matched in ${name}")
}

fun Class<*>.findMethodInHierarchy(predicate: Method.() -> Boolean): Method {
    var searchClass: Class<*>? = this
    while (searchClass != null) {
        searchClass.declaredMethods.firstOrNull(predicate)?.let { method ->
            method.isAccessible = true
            return method
        }
        searchClass = searchClass.superclass
    }
    throw NoSuchMethodException("No method matched in hierarchy of ${name}")
}

fun Array<Class<*>>.sameAs(vararg types: Class<*>): Boolean {
    if (size != types.size) return false
    return indices.all { index ->
        boxed(this[index]) == boxed(types[index])
    }
}

internal class HookArguments private constructor(
    private val source: List<Any?>
) : AbstractMutableList<Any?>() {
    private var mutableCopy: ArrayList<Any?>? = null

    override val size: Int
        get() = (mutableCopy ?: source).size

    override fun get(index: Int): Any? = (mutableCopy ?: source)[index]

    override fun set(index: Int, element: Any?): Any? =
        mutableValues().set(index, element)

    override fun add(index: Int, element: Any?) {
        mutableValues().add(index, element)
    }

    override fun removeAt(index: Int): Any? = mutableValues().removeAt(index)

    internal fun wasModified(): Boolean = mutableCopy != null

    internal fun toProceedArgs(): Array<Any?> = (mutableCopy ?: source).toTypedArray()

    private fun mutableValues(): ArrayList<Any?> =
        mutableCopy ?: ArrayList(source).also { mutableCopy = it }

    companion object {
        fun from(source: List<Any?>): HookArguments = HookArguments(source)
    }
}

class HookParam internal constructor(
    val method: Executable,
    val thisObject: Any?,
    val args: MutableList<Any?>
) {
    private var storedResult: Any? = null
    private var storedThrowable: Throwable? = null

    var result: Any?
        get() = storedResult
        set(value) {
            storedResult = value
            storedThrowable = null
            returnEarly = true
        }

    var throwable: Throwable?
        get() = storedThrowable
        set(value) {
            storedThrowable = value
            returnEarly = true
        }

    private var extras: MutableMap<String, Any?>? = null

    internal var returnEarly: Boolean = false

    fun getObjectExtra(key: String): Any? = extras?.get(key)

    fun setObjectExtra(key: String, value: Any?) {
        val values = extras ?: HashMap<String, Any?>().also { extras = it }
        values[key] = value
    }

    internal fun captureResult(value: Any?) {
        storedResult = value
        storedThrowable = null
        returnEarly = false
    }

    internal fun captureThrowable(value: Throwable) {
        storedThrowable = value
        returnEarly = false
    }
}

fun java.lang.reflect.Constructor<*>.hookBefore(callback: (HookParam) -> Unit) {
    HookEnvironment.backend().hookBefore(this, HookExceptionMode.PROTECTIVE, callback)
}

fun java.lang.reflect.Constructor<*>.hookAfter(callback: (HookParam) -> Unit) {
    HookEnvironment.backend().hookAfter(this, HookExceptionMode.PROTECTIVE, callback)
}

fun hookAllConstructors(clazz: Class<*>, callback: (HookParam) -> Unit) {
    clazz.declaredConstructors.forEach { constructor ->
        constructor.isAccessible = true
        constructor.hookAfter(callback)
    }
}

fun Method.hookBefore(callback: (HookParam) -> Unit) {
    hookBefore(HookExceptionMode.PROTECTIVE, callback)
}

fun Method.hookBefore(
    exceptionMode: HookExceptionMode,
    callback: (HookParam) -> Unit
) {
    HookEnvironment.backend().hookBefore(this, exceptionMode, callback)
}

fun Method.hookAfter(callback: (HookParam) -> Unit) {
    HookEnvironment.backend().hookAfter(this, HookExceptionMode.PROTECTIVE, callback)
}

fun Method.hookBeforeAfter(
    before: (HookParam) -> Unit,
    after: (HookParam) -> Unit
) {
    HookEnvironment.backend().hookBeforeAfter(this, HookExceptionMode.PROTECTIVE, before, after)
}

fun Method.hookReplace(callback: (HookParam) -> Any?) {
    HookEnvironment.backend().hookReplace(this, HookExceptionMode.PROTECTIVE, callback)
}

fun Method.hookReturnConstant(result: Any?) {
    hookReplace { result }
}

fun invokeOriginal(param: HookParam): Any? =
    HookEnvironment.backend().invokeOriginal(param)

@Suppress("UNCHECKED_CAST")
fun <T> Any.getObjectAs(fieldName: String): T? = findField(javaClass, fieldName).get(this) as? T

fun Any.getObjectField(fieldName: String): Any? = findField(javaClass, fieldName).get(this)

fun Any.getIntField(fieldName: String): Int = (findField(javaClass, fieldName).get(this) as Number).toInt()

fun Any.setObjectField(fieldName: String, value: Any?) {
    findField(javaClass, fieldName).set(this, value)
}

fun Any.setBooleanField(fieldName: String, value: Boolean) {
    findField(javaClass, fieldName).setBoolean(this, value)
}

fun Any.setFloatField(fieldName: String, value: Float) {
    findField(javaClass, fieldName).setFloat(this, value)
}

fun Class<*>.getStaticObject(fieldName: String): Any? = findField(this, fieldName).get(null)

fun Class<*>.putStaticObject(fieldName: String, value: Any?) {
    findField(this, fieldName).set(null, value)
}

@Suppress("UNCHECKED_CAST")
fun <T> Any.invokeMethodAs(methodName: String, vararg args: Any?): T? =
    findCompatibleMethod(javaClass, methodName, isStatic = false, args = args).invoke(this, *args) as? T

fun Class<*>.invokeStaticMethodAuto(methodName: String, vararg args: Any?): Any? =
    findCompatibleMethod(this, methodName, isStatic = true, args = args).invoke(null, *args)

private fun findField(owner: Class<*>, fieldName: String): Field {
    val key = FieldCacheKey(owner, fieldName)
    return fieldCache.getOrPut(key) {
        var searchClass: Class<*>? = owner
        while (searchClass != null) {
            runCatching {
                searchClass.getDeclaredField(fieldName)
            }.getOrNull()?.let { field ->
                field.isAccessible = true
                return@getOrPut field
            }
            searchClass = searchClass.superclass
        }
        throw NoSuchFieldException("${owner.name}#$fieldName")
    }
}

private fun findCompatibleMethod(
    owner: Class<*>,
    methodName: String,
    isStatic: Boolean,
    args: Array<out Any?>
): Method {
    val key = InvokeMethodCacheKey(
        owner = owner,
        name = methodName,
        isStatic = isStatic,
        argumentSignature = args.map { argument -> argument?.javaClass?.name }
    )
    return invokeMethodCache.getOrPut(key) {
        resolveCompatibleMethod(owner, methodName, isStatic, args)
    }
}

private fun resolveCompatibleMethod(
    owner: Class<*>,
    methodName: String,
    isStatic: Boolean,
    args: Array<out Any?>
): Method {
    var searchClass: Class<*>? = owner
    while (searchClass != null) {
        searchClass.declaredMethods.firstOrNull { method ->
            method.name == methodName &&
                Modifier.isStatic(method.modifiers) == isStatic &&
                method.parameterTypes.size == args.size &&
                method.parameterTypes.indices.all { index ->
                    isCompatibleArgument(method.parameterTypes[index], args[index])
                }
        }?.let { method ->
            method.isAccessible = true
            return method
        }
        searchClass = searchClass.superclass
    }

    owner.methods.firstOrNull { method ->
        method.name == methodName &&
            Modifier.isStatic(method.modifiers) == isStatic &&
            method.parameterTypes.size == args.size &&
            method.parameterTypes.indices.all { index ->
                isCompatibleArgument(method.parameterTypes[index], args[index])
            }
    }?.let { method ->
        method.isAccessible = true
        return method
    }

    throw NoSuchMethodException("${owner.name}#$methodName(${args.joinToString { it?.javaClass?.name ?: "null" }})")
}

private fun isCompatibleArgument(parameterType: Class<*>, argument: Any?): Boolean {
    if (argument == null) return !parameterType.isPrimitive
    return boxed(parameterType).isAssignableFrom(boxed(argument.javaClass))
}
