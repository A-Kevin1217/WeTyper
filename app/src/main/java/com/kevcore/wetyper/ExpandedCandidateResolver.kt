package com.kevcore.wetyper

import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Collections
import java.util.WeakHashMap

/**
 * Fail-closed reflection resolver for expanded-candidate adapters.
 *
 * Resolution order is intentional: stable semantic grid API, then a coherent structural shape,
 * then an exact name verified for a particular host build. Every stage must produce one match.
 */
internal object ExpandedCandidateResolver {
    enum class Path { SEMANTIC, STRUCTURAL, EXACT_FALLBACK }

    data class HostIdentity(
        val versionName: String?,
        val versionCode: Long?,
        val lastUpdateTime: Long?,
        val moduleIdentity: String
    )

    data class AdapterBinding(
        val adapterClass: Class<*>,
        val bindMethod: Method,
        val path: Path
    )

    data class ExactAdapterFallback(
        val versionName: String,
        val adapterClassName: String,
        val bindMethodName: String = "onBindViewHolder"
    )

    private data class CacheKey(val identity: HostIdentity, val role: String)
    private val cache = Collections.synchronizedMap(
        WeakHashMap<ClassLoader, MutableMap<CacheKey, AdapterBinding?>>()
    )

    fun resolveAdapterBinding(
        classLoader: ClassLoader,
        identity: HostIdentity,
        role: String,
        gridClass: Class<*>,
        expectedPackagePrefix: String,
        holderBaseClass: Class<*>,
        exactFallbacks: List<ExactAdapterFallback>
    ): AdapterBinding? {
        val key = CacheKey(identity, role)
        synchronized(cache) {
            val perLoader = cache.getOrPut(classLoader) { HashMap() }
            if (perLoader.containsKey(key)) return perLoader[key]
        }
        val resolved = resolveUncached(
            classLoader,
            identity,
            gridClass,
            expectedPackagePrefix,
            holderBaseClass,
            exactFallbacks
        )
        synchronized(cache) { cache.getOrPut(classLoader) { HashMap() }[key] = resolved }
        return resolved
    }

    internal fun clearCacheForTests() = cache.clear()

    internal fun cacheEntryCountForTests(): Int = synchronized(cache) {
        cache.values.sumOf { it.size }
    }

    private fun resolveUncached(
        classLoader: ClassLoader,
        identity: HostIdentity,
        gridClass: Class<*>,
        expectedPackagePrefix: String,
        holderBaseClass: Class<*>,
        exactFallbacks: List<ExactAdapterFallback>
    ): AdapterBinding? {
        // Layer 1: a stable semantic getAdapter-style method whose return type itself has one bind.
        val semantic = gridClass.methods.asSequence()
            .filter { it.parameterCount == 0 && it.name in setOf("getAdapter", "getMAdapter") }
            .mapNotNull { method -> coherentBinding(method.returnType, expectedPackagePrefix, holderBaseClass, Path.SEMANTIC) }
            .distinctBy { it.adapterClass }
            .toList()
        uniqueOrNull(semantic)?.let { return it }
        if (semantic.size > 1) return null

        // Layer 2: semantic outer-class ownership plus constructor/superclass/package/bind shape.
        val ownedTypes = buildSet {
            gridClass.declaredMethods.filter { it.parameterCount == 0 }.forEach { add(it.returnType) }
            gridClass.declaredFields.forEach { add(it.type) }
        }
        val structural = ownedTypes.mapNotNull {
            coherentBinding(it, expectedPackagePrefix, holderBaseClass, Path.STRUCTURAL)
        }.distinctBy { it.adapterClass }
        uniqueOrNull(structural)?.let { return it }
        if (structural.size > 1) return null

        // Layer 3: only names tied to the exact verified host version are eligible.
        val fallback = exactFallbacks.filter { it.versionName == identity.versionName }.mapNotNull { exact ->
            val adapter = runCatching { Class.forName(exact.adapterClassName, false, classLoader) }.getOrNull()
                ?: return@mapNotNull null
            val methods = adapter.declaredMethods.filter {
                it.name == exact.bindMethodName && isBindSignature(it, holderBaseClass)
            }
            uniqueOrNull(methods)?.let { AdapterBinding(adapter, it, Path.EXACT_FALLBACK) }
        }
        return uniqueOrNull(fallback)
    }

    private fun coherentBinding(
        candidate: Class<*>,
        expectedPackagePrefix: String,
        holderBaseClass: Class<*>,
        path: Path
    ): AdapterBinding? {
        if (candidate.isPrimitive || candidate.isArray || candidate.isInterface || Modifier.isAbstract(candidate.modifiers)) return null
        if (!candidate.name.startsWith(expectedPackagePrefix)) return null
        val parent = candidate.superclass ?: return null
        if (parent == Any::class.java || !parent.name.startsWith("com.tencent.wetype.plugin.hld.view") &&
            !parent.name.startsWith(expectedPackagePrefix.substringBeforeLast('.'))) return null
        val constructorMatches = candidate.declaredConstructors.count { constructor ->
            val types = constructor.parameterTypes
            !constructor.isSynthetic && types.none { it.name == "kotlin.jvm.internal.DefaultConstructorMarker" } &&
                types.size >= 4 && types.count { it == Int::class.javaPrimitiveType } >= 2 &&
                types.firstOrNull()?.name?.let { it == "android.content.Context" || it.endsWith("Context") } == true
        }
        if (constructorMatches != 1) return null
        val binds = candidate.declaredMethods.filter { isBindSignature(it, holderBaseClass) }
        val bind = uniqueOrNull(binds) ?: return null
        return AdapterBinding(candidate, bind, path)
    }

    private fun isBindSignature(method: Method, holderBaseClass: Class<*>): Boolean =
        !Modifier.isAbstract(method.modifiers) && !Modifier.isStatic(method.modifiers) &&
            method.returnType == Void.TYPE && method.parameterTypes.size == 2 &&
            holderBaseClass.isAssignableFrom(method.parameterTypes[0]) &&
            method.parameterTypes[1] == Int::class.javaPrimitiveType

    private fun <T> uniqueOrNull(values: List<T>): T? = if (values.size == 1) values[0] else null
}
