package com.kevcore.wetyper

import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.hookReplace
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/** Exact v260 hooks for the verified WeType clipboard retention chain. */
internal object WeTypeClipboardLimitHooks {
    private const val NEVER_EXPIRES = Long.MAX_VALUE
    private const val UNLIMITED_TEXT_KIB = Int.MAX_VALUE

    @Volatile private var installed = false

    fun install(classLoader: ClassLoader) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val failures = mutableListOf<String>()

            hookStaticIntGetter(
                classLoader,
                "com.tencent.wetype.plugin.hld.feature.a",
                "x",
                UNLIMITED_TEXT_KIB,
                failures
            )
            hookStaticIntGetter(
                classLoader,
                "com.tencent.wetype.plugin.hld.feature.a",
                "w",
                Int.MAX_VALUE,
                failures
            )

            val manager = load(classLoader, "com.tencent.wetype.plugin.hld.clipboard.B", failures)
            manager?.declaredMethods
                ?.singleOrNull { it.name == "u" && it.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType)) }
                ?.apply { isAccessible = true }
                ?.hookReplace { kotlin.Unit }
                ?: failures.add("clipboard.B#u(boolean)")
            manager?.declaredMethods
                ?.singleOrNull {
                    it.name == "N" && it.parameterTypes.size == 4 &&
                        it.parameterTypes[1] == Long::class.javaPrimitiveType &&
                        it.parameterTypes[2] == Int::class.javaPrimitiveType
                }
                ?.apply { isAccessible = true }
                ?.hookBefore { param -> param.args[1] = NEVER_EXPIRES }
                ?: failures.add("clipboard.B#N(item,long,int,continuation)")

            val entity = load(classLoader, "com.tencent.wetype.plugin.hld.clipboard.C", failures)
            entity?.declaredMethods
                ?.singleOrNull { it.name == "v" && it.parameterTypes.contentEquals(arrayOf(Long::class.javaPrimitiveType)) }
                ?.apply { isAccessible = true }
                ?.hookBefore { param -> param.args[0] = NEVER_EXPIRES }
                ?: failures.add("clipboard.C#v(long)")
            hookEntityExpireGetter(entity, failures)

            // Runtime metadata names ClipboardInfo as clipboard.j; some JADX outputs retain the
            // source name. Support only these two verified identities and exact descriptors.
            val info = listOf(
                "com.tencent.wetype.plugin.hld.clipboard.j",
                "com.tencent.wetype.plugin.hld.clipboard.ClipboardInfo"
            ).firstNotNullOfOrNull { runCatching { classLoader.loadClass(it) }.getOrNull() }
            val constructor = info?.declaredConstructors?.singleOrNull {
                it.parameterTypes.contentEquals(
                    arrayOf(Long::class.javaPrimitiveType, Long::class.javaPrimitiveType, Int::class.javaPrimitiveType)
                )
            }
            if (constructor != null) {
                constructor.isAccessible = true
                constructor.hookBefore { param -> param.args[1] = NEVER_EXPIRES }
            } else {
                failures.add("clipboard.j#<init>(long,long,int)")
            }
            info?.declaredMethods
                ?.singleOrNull { it.name == "b" && it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType }
                ?.apply { isAccessible = true }
                ?.hookReplace { NEVER_EXPIRES }
                ?: failures.add("clipboard.j#b()")

            installed = true
            if (failures.isEmpty()) {
                Log.i("Success: Install verified WeType clipboard unlimited retention hooks")
            } else {
                // Each target fails independently; never scan or guess obfuscated method names.
                Log.i("Failed: Some verified clipboard limit targets unavailable: ${failures.joinToString()}")
            }
        }
    }


    private fun hookEntityExpireGetter(entity: Class<*>?, failures: MutableList<String>) {
        if (entity == null) return
        val getter = entity.declaredMethods.singleOrNull { method ->
            isVerifiedEntityExpireGetter(method)
        }
        if (getter == null) {
            failures.add("clipboard.C#d()/getExpireTimestamp()")
            return
        }
        getter.isAccessible = true
        getter.hookReplace { NEVER_EXPIRES }
    }

    internal fun isVerifiedEntityExpireGetter(method: Method): Boolean =
        method.parameterCount == 0 &&
            method.returnType == Long::class.javaPrimitiveType &&
            method.name in setOf("d", "getExpireTimestamp")

    internal fun isTypeGetterNameForTest(name: String): Boolean = name == "q" || name == "getType"

    private fun hookStaticIntGetter(
        classLoader: ClassLoader,
        className: String,
        methodName: String,
        value: Int,
        failures: MutableList<String>
    ) {
        val clazz = load(classLoader, className, failures) ?: return
        val method = clazz.declaredMethods.singleOrNull {
            it.name == methodName && it.parameterCount == 0 &&
                it.returnType == Int::class.javaPrimitiveType && Modifier.isStatic(it.modifiers)
        }
        if (method == null) {
            failures.add("$className#$methodName()")
            return
        }
        method.isAccessible = true
        method.hookReplace { value }
    }

    private fun load(classLoader: ClassLoader, name: String, failures: MutableList<String>): Class<*>? =
        runCatching { classLoader.loadClass(name) }.getOrElse {
            failures.add(name)
            null
        }

    internal fun neverExpiresForTest(): Long = NEVER_EXPIRES
    internal fun unlimitedTextKibForTest(): Int = UNLIMITED_TEXT_KIB
}
