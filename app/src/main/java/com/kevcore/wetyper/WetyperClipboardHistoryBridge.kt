package com.kevcore.wetyper

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.xposed.wetypehook.ModuleActivationTracker
import com.xposed.wetypehook.xposed.Log
import dalvik.system.DexFile
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import org.json.JSONArray
import org.json.JSONObject

/** A capability-based, correlated bridge from WeTyper settings to WeType's :hld process. */
internal object WeTypeClipboardHistoryProtocol {
    const val ACTION_REQUEST = "com.kevcore.wetyper.action.REQUEST_WETYPE_CLIPBOARD_HISTORY"
    const val PERMISSION_REQUEST = "com.kevcore.wetyper.permission.REQUEST_CLIPBOARD_HISTORY"
    const val EXTRA_PROTOCOL_VERSION = "protocol_version"
    const val EXTRA_CAPABILITY = "capability"
    const val EXTRA_REQUEST_ID = "request_id"
    const val EXTRA_REPLY = "reply"
    const val EXTRA_CHUNK_INDEX = "chunk_index"
    const val EXTRA_CHUNK_COUNT = "chunk_count"
    const val EXTRA_PAYLOAD = "payload"
    const val EXTRA_ERROR = "error"
    const val HOST_PACKAGE = "com.tencent.wetype"
    const val SOURCE = WeTyperExperimentalFeatures.CLIPBOARD_HISTORY_SOURCE
    const val PROTOCOL_VERSION = 1
    const val CAPABILITY_HISTORY_EXPORT = "clipboard_history_export_v1"
    const val TIMEOUT_MS = 6_000L
    const val MAX_CHUNK_CHARS = 80_000
    const val MAX_CHUNK_COUNT = 256
    const val MAX_ENTRY_CHARS = 256_000

    fun experimentalStatus(message: String): String =
        WeTyperExperimentalFeatures.ClipboardHistoryExport.status(message)
}

internal sealed class WeTypeClipboardHistoryResult {
    data class Success(val entries: List<ClipboardExportEntry>) : WeTypeClipboardHistoryResult()
    data class Failure(val reason: String) : WeTypeClipboardHistoryResult()
}

internal object WeTypeClipboardHistoryClient {
    private data class Pending(
        val chunks: Array<String?>,
        val finish: (WeTypeClipboardHistoryResult) -> Unit
    )

    private val pending = ConcurrentHashMap<String, Pending>()
    private val handler = Handler(Looper.getMainLooper())

    suspend fun request(context: Context): WeTypeClipboardHistoryResult = suspendCoroutine { continuation ->
        val appContext = context.applicationContext ?: context
        val requestId = UUID.randomUUID().toString()
        val completed = AtomicBoolean(false)
        val finish: (WeTypeClipboardHistoryResult) -> Unit = { result ->
            if (completed.compareAndSet(false, true)) {
                pending.remove(requestId)
                continuation.resume(result)
            }
        }
        pending[requestId] = Pending(emptyArray(), finish)
        val callbackIntent = Intent(appContext, WeTypeClipboardHistoryReceiver::class.java)
            .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_REQUEST_ID, requestId)
        val callback = PendingIntent.getBroadcast(
            appContext,
            requestId.hashCode(),
            callbackIntent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val request = Intent(WeTypeClipboardHistoryProtocol.ACTION_REQUEST)
            .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_PROTOCOL_VERSION, WeTypeClipboardHistoryProtocol.PROTOCOL_VERSION)
            .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_CAPABILITY, WeTypeClipboardHistoryProtocol.CAPABILITY_HISTORY_EXPORT)
            .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_REQUEST_ID, requestId)
            .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_REPLY, callback)
        runCatching {
            clipboardHostPackages(appContext).forEach { hostPackage ->
                appContext.sendBroadcast(Intent(request).setPackage(hostPackage))
            }
        }
            .onFailure { finish(WeTypeClipboardHistoryResult.Failure(WeTypeClipboardHistoryProtocol.experimentalStatus("无法向微信输入法发送安全请求"))) }
        handler.postDelayed({
            pending[requestId]?.finish?.invoke(WeTypeClipboardHistoryResult.Failure(WeTypeClipboardHistoryProtocol.experimentalStatus("读取微信输入法剪贴板历史超时")))
        }, WeTypeClipboardHistoryProtocol.TIMEOUT_MS)
    }

    private fun clipboardHostPackages(context: Context): List<String> {
        val packages = linkedSetOf<String>()
        runCatching {
            ModuleActivationTracker.readStatus(context).sourcePackage
                ?.takeIf { it.isNotBlank() }
                ?.let(packages::add)
        }
        packages += WeTypeClipboardHistoryProtocol.HOST_PACKAGE
        return packages.toList()
    }

    fun receive(intent: Intent) {
        val requestId = intent.getStringExtra(WeTypeClipboardHistoryProtocol.EXTRA_REQUEST_ID) ?: return
        val current = pending[requestId] ?: return
        intent.getStringExtra(WeTypeClipboardHistoryProtocol.EXTRA_ERROR)?.takeIf(String::isNotBlank)?.let {
            current.finish(WeTypeClipboardHistoryResult.Failure(it))
            return
        }
        val count = intent.getIntExtra(WeTypeClipboardHistoryProtocol.EXTRA_CHUNK_COUNT, -1)
        val index = intent.getIntExtra(WeTypeClipboardHistoryProtocol.EXTRA_CHUNK_INDEX, -1)
        val payload = intent.getStringExtra(WeTypeClipboardHistoryProtocol.EXTRA_PAYLOAD) ?: return
        if (count !in 1..WeTypeClipboardHistoryProtocol.MAX_CHUNK_COUNT || index !in 0 until count) return
        val target = if (current.chunks.size == count) current else Pending(arrayOfNulls(count), current.finish).also {
            if (!pending.replace(requestId, current, it)) return
        }
        if (target.chunks[index] != null) return
        target.chunks[index] = payload
        if (target.chunks.any { it == null }) return
        val entries = runCatching {
            target.chunks.flatMap { chunk ->
                val array = JSONArray(chunk!!)
                (0 until array.length()).map { itemIndex ->
                    val item = array.getJSONObject(itemIndex)
                    val content = item.getString("content")
                    check(content.length <= WeTypeClipboardHistoryProtocol.MAX_ENTRY_CHARS) { "clipboard item too large" }
                    ClipboardExportEntry(
                        content = content,
                        time = item.getLong("createTime"),
                        type = item.getString("type"),
                        source = item.getString("source")
                    )
                }
            }.filter { it.content.isNotEmpty() }
        }.getOrElse {
            target.finish(WeTypeClipboardHistoryResult.Failure(WeTypeClipboardHistoryProtocol.experimentalStatus("微信输入法剪贴板响应格式无效")))
            return
        }
        target.finish(WeTypeClipboardHistoryResult.Success(entries))
    }
}

class WeTypeClipboardHistoryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent != null) WeTypeClipboardHistoryClient.receive(intent)
    }
}

/** Installed inside hooked com.tencent.wetype:hld. The signature permission authenticates requests. */
internal object WeTypeClipboardHistoryHostBridge {
    @Volatile private var installed = false
    private val endpointCache = ConcurrentHashMap<HostCacheKey, Endpoint>()
    private val negativeEndpointCache = ConcurrentHashMap<HostCacheKey, String>()
    private val directDaoSnapshotCache = ConcurrentHashMap<HostCacheKey, DirectDaoSnapshotPlan>()
    private val negativeDirectDaoSnapshotCache = ConcurrentHashMap<HostCacheKey, String>()

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    fun install(context: Context, classLoader: ClassLoader) {
        if (installed || context.packageName != WeTypeClipboardHistoryProtocol.HOST_PACKAGE) return
        synchronized(this) {
            if (installed) return
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(receiverContext: Context, intent: Intent) {
                    if (intent.action != WeTypeClipboardHistoryProtocol.ACTION_REQUEST) return
                    if (intent.getIntExtra(WeTypeClipboardHistoryProtocol.EXTRA_PROTOCOL_VERSION, -1) != WeTypeClipboardHistoryProtocol.PROTOCOL_VERSION) return
                    if (intent.getStringExtra(WeTypeClipboardHistoryProtocol.EXTRA_CAPABILITY) != WeTypeClipboardHistoryProtocol.CAPABILITY_HISTORY_EXPORT) return
                    val requestId = intent.getStringExtra(WeTypeClipboardHistoryProtocol.EXTRA_REQUEST_ID) ?: return
                    val reply = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(WeTypeClipboardHistoryProtocol.EXTRA_REPLY, PendingIntent::class.java)
                    } else {
                        @Suppress("DEPRECATION") intent.getParcelableExtra(WeTypeClipboardHistoryProtocol.EXTRA_REPLY)
                    } ?: return
                    requestSnapshot(receiverContext, classLoader, requestId, reply)
                }
            }
            val filter = IntentFilter(WeTypeClipboardHistoryProtocol.ACTION_REQUEST)
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(
                    receiver,
                    filter,
                    WeTypeClipboardHistoryProtocol.PERMISSION_REQUEST,
                    null,
                    Context.RECEIVER_EXPORTED
                )
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter, WeTypeClipboardHistoryProtocol.PERMISSION_REQUEST, null)
            }
            installed = true
            Log.i("Success: Install authenticated WeType clipboard-history request bridge")
        }
    }

    private fun requestSnapshot(context: Context, classLoader: ClassLoader, requestId: String, reply: PendingIntent) {
        val delivered = AtomicBoolean(false)
        runCatching {
            val endpoint = resolveEndpoint(context, classLoader) ?: error("未找到兼容的微信输入法剪贴板接口")
            endpoint.method.isAccessible = true
            Log.i("Success: Resolve WeType clipboard-history endpoint ${endpoint.safeSignature}")
            val mainHandler = Handler(Looper.getMainLooper())
            val callbackCount = intArrayOf(0)
            var latestEntries: List<ClipboardExportEntry> = emptyList()
            val deliverLatest = Runnable {
                if (delivered.compareAndSet(false, true)) {
                    sendEntries(context, requestId, reply, latestEntries)
                }
            }
            val callback = callbackProxy(endpoint.callbackType, classLoader) { value ->
                if (delivered.get()) return@callbackProxy
                val records = WeTypeClipboardRecordExtractor.findOrderedRecords(value)
                val entries = records.mapNotNull(WeTypeClipboardRecordExtractor::extract)
                // Some WeType builds emit an early populated cache followed by a wrapper or
                // transient empty refresh object. Never overwrite a non-empty snapshot with an
                // empty callback; wait for a quiet window and return the richest snapshot seen.
                // Also never replace a richer snapshot with fewer entries.
                if (entries.isNotEmpty() && isRicherClipboardSnapshot(entries, latestEntries)) latestEntries = entries
                else if (entries.isEmpty() && latestEntries.isEmpty()) latestEntries = entries
                callbackCount[0] += 1
                mainHandler.removeCallbacks(deliverLatest)
                mainHandler.postDelayed(deliverLatest, CALLBACK_QUIET_MS)
            }
            readDirectDatabaseSnapshot(context, classLoader)?.let { snapshot ->
                latestEntries = snapshot.entries
                callbackCount[0] += 1
                mainHandler.removeCallbacks(deliverLatest)
                mainHandler.postDelayed(deliverLatest, CALLBACK_QUIET_MS)
            }
            endpoint.method.invoke(endpoint.singleton, false, callback)
            runCatching { endpoint.method.invoke(endpoint.singleton, true, callback) }
        }.onFailure {
            val snapshot = readDirectDatabaseSnapshot(context, classLoader)
            if (snapshot != null && delivered.compareAndSet(false, true)) {
                sendEntries(context, requestId, reply, snapshot.entries)
            } else if (delivered.compareAndSet(false, true)) {
                sendError(context, requestId, reply, WeTypeClipboardHistoryProtocol.experimentalStatus("当前微信输入法版本不支持历史导出"))
            }
            Log.i("Failed: Request WeType clipboard history (${it.javaClass.name}: ${it.message.orEmpty()})")
        }
    }

    private data class Endpoint(
        val singleton: Any?,
        val method: Method,
        val callbackType: Class<*>,
        val score: Int,
        val descriptorLabel: String? = null
    ) {
        val safeSignature: String = buildString {
            append(method.declaringClass.name).append('#').append(method.name).append('(')
            append(method.parameterTypes.joinToString(",") { it.name })
            append(") score=").append(score)
            descriptorLabel?.let { append(" descriptor=").append(it) }
        }
    }

    private data class DirectSnapshot(val entries: List<ClipboardExportEntry>)

    private data class DirectDaoSnapshotPlan(
        val hubSingleton: Any,
        val daoMethod: Method,
        val snapshotMethod: Method,
        val score: Int,
        val descriptorLabel: String? = null
    ) {
        val safeSignature: String = buildString {
            append(daoMethod.declaringClass.name).append('#').append(daoMethod.name).append("() -> ")
            append(snapshotMethod.declaringClass.name).append('#').append(snapshotMethod.name).append("() score=").append(score)
            descriptorLabel?.let { append(" descriptor=").append(it) }
        }
    }

    private data class HostCacheKey(
        val packageName: String,
        val processName: String,
        val versionCode: Long,
        val versionName: String,
        val sourceDir: String,
        val sourceLength: Long,
        val sourceModified: Long
    )

    internal data class EndpointDescriptor(
        val className: String,
        val methodName: String,
        val label: String,
        val expectedStatic: Boolean = false,
        val priority: Int = 300
    )

    internal data class DirectDaoSnapshotDescriptor(
        val hubClassName: String,
        val daoMethodName: String,
        val snapshotMethodName: String,
        val label: String,
        val priority: Int = 500
    )

    internal val exactEndpointDescriptors = listOf(
        // WeType 3.5.2 / 54204 known Java endpoint. Keep this exact path before
        // structural fallback so nearby obfuscated builds do not steal priority.
        EndpointDescriptor("com.tencent.wetype.plugin.hld.clipboard.B", "A", "wetype-3.5.2-54204", expectedStatic = false, priority = 500),
        // Retained older obfuscation descriptors. They are validated by declaring class,
        // instance ownership, parameter list, return type and callback contract before use.
        EndpointDescriptor("com.tencent.wetype.plugin.hld.clipboard.b", "A", "legacy-obfuscated-casing", expectedStatic = false, priority = 420),
        EndpointDescriptor("com.tencent.wetype.plugin.hld.clipboard.b", "a", "legacy-obfuscated-lowercase", expectedStatic = false, priority = 410)
    )

    internal val exactDirectDaoSnapshotDescriptors = listOf(
        // WeType 3.5.2 / 54204: clipboard manager B.A(...) is backed by dao.c.a().k().
        // Cache this precise hub/DAO/snapshot method chain before any structural fallback.
        DirectDaoSnapshotDescriptor("com.tencent.wetype.plugin.hld.dao.c", "a", "k", "wetype-3.5.2-54204", priority = 600)
    )

    internal fun exactEndpointLabelsForTest(classLoader: ClassLoader): List<String> =
        exactEndpointDescriptors.flatMap { descriptor ->
            resolveEndpointDescriptor(descriptor, classLoader).mapNotNull { it.descriptorLabel }
        }

    internal fun exactEndpointSignaturesForTest(classLoader: ClassLoader): List<String> =
        exactEndpointDescriptors.flatMap { descriptor ->
            resolveEndpointDescriptor(descriptor, classLoader).map { it.safeSignature }
        }

    internal fun invokeExactEndpointForTest(
        classLoader: ClassLoader,
        descriptorLabel: String,
        callback: (Any?) -> Unit
    ): Boolean {
        val descriptor = exactEndpointDescriptors.firstOrNull { it.label == descriptorLabel } ?: return false
        val endpoint = resolveEndpointDescriptor(descriptor, classLoader).singleOrNull() ?: return false
        endpoint.method.invoke(endpoint.singleton, false, callback)
        return true
    }

    internal fun structuralAmbiguityRejectedForTest(vararg classes: Class<*>): Boolean =
        classes.flatMap { resolveEndpointsForClass(it, exactMethodName = null) }.selectEndpoint() == null

    internal fun exactDirectDaoSnapshotSignaturesForTest(classLoader: ClassLoader): List<String> =
        exactDirectDaoSnapshotDescriptors.mapNotNull { resolveDirectDaoDescriptor(it, classLoader)?.safeSignature }

    internal fun directDaoSnapshotDescriptorMatchesForTest(
        descriptor: DirectDaoSnapshotDescriptor,
        hubMethod: Method,
        snapshotMethod: Method
    ): Boolean = descriptorMatches(descriptor, hubMethod, snapshotMethod)

    internal fun invokeExactDirectDaoSnapshotForTest(classLoader: ClassLoader, descriptorLabel: String): List<ClipboardExportEntry>? {
        val descriptor = exactDirectDaoSnapshotDescriptors.firstOrNull { it.label == descriptorLabel } ?: return null
        val plan = resolveDirectDaoDescriptor(descriptor, classLoader) ?: return null
        return executeDirectDaoSnapshot(plan)?.entries
    }

    internal fun structuralDirectDaoSnapshotAmbiguityRejectedForTest(dao: Any, vararg snapshotMethods: Method): Boolean {
        val daoMethod = WeTypeClipboardHistoryHostBridge::class.java.declaredMethods.first { it.name == "noopDaoMethodForTest" }
        return snapshotMethods.mapNotNull { method -> buildDirectDaoPlan(this, daoMethod, dao, method, 0, null) }.selectDirectDaoPlan() == null
    }

    @Suppress("unused")
    private fun noopDaoMethodForTest(): Any = this

    private fun resolveEndpoint(context: Context, classLoader: ClassLoader): Endpoint? {
        val cacheKey = hostCacheKey(context)
        endpointCache[cacheKey]?.takeIf { it.method.declaringClass.classLoader == classLoader }?.let { return it }
        if (negativeEndpointCache.containsKey(cacheKey)) return null

        val exactMatches = exactEndpointDescriptors.flatMap { resolveEndpointDescriptor(it, classLoader) }
        exactMatches.selectEndpoint()?.let { endpoint ->
            endpointCache[cacheKey] = endpoint
            return endpoint
        }

        val candidates = ArrayList<Endpoint>()
        val dex = DexFile(context.applicationInfo.sourceDir)
        var inspected = 0
        var truncated = false
        try {
            val names = dex.entries()
            while (names.hasMoreElements()) {
                val name = names.nextElement()
                if (!name.startsWith("com.tencent.wetype.plugin.hld.clipboard.") || name.contains('$')) continue
                if (inspected++ >= MAX_ENDPOINT_SCAN_CLASSES) {
                    truncated = true
                    break
                }
                val clazz = runCatching { Class.forName(name, false, classLoader) }.getOrNull() ?: continue
                candidates += resolveEndpointsForClass(clazz, exactMethodName = null)
                if (candidates.size > MAX_ENDPOINT_CANDIDATES) break
            }
        } finally {
            runCatching { dex.close() }
        }
        candidates.selectEndpoint()?.let { endpoint ->
            endpointCache[cacheKey] = endpoint
            Log.i("Success: Select compatible WeType clipboard candidate ${endpoint.safeSignature} from ${candidates.size}")
            return endpoint
        }
        if (candidates.isNotEmpty()) {
            Log.i("Failed: Ambiguous WeType clipboard candidates ${candidates.take(8).joinToString(" | ") { it.safeSignature }}")
        } else if (truncated) {
            Log.i("Failed: Bounded WeType clipboard endpoint scan reached limit classes=$inspected")
        }
        negativeEndpointCache[cacheKey] = "unsupported-or-ambiguous"
        return null
    }

    private fun List<Endpoint>.selectEndpoint(): Endpoint? {
        if (isEmpty()) return null
        val ranked = sortedWith(compareByDescending<Endpoint> { it.score }
            .thenBy { it.method.declaringClass.name }
            .thenBy { it.method.name })
        val first = ranked.first()
        val second = ranked.getOrNull(1)
        return when {
            isExactEndpoint(first) && (second == null || first.score > second.score || !isExactEndpoint(second)) -> first
            second == null || first.score > second.score -> first
            else -> null
        }
    }

    private fun isExactEndpoint(endpoint: Endpoint): Boolean = exactEndpointDescriptors.any {
        endpoint.method.declaringClass.name == it.className && endpoint.method.name == it.methodName
    }

    private fun resolveEndpointDescriptor(descriptor: EndpointDescriptor, classLoader: ClassLoader): List<Endpoint> {
        val clazz = runCatching { Class.forName(descriptor.className, false, classLoader) }.getOrNull() ?: return emptyList()
        return clazz.declaredMethods.filter { descriptorMatches(descriptor, it) }.mapNotNull { method ->
            val singleton = if (descriptor.expectedStatic) null else singleton(clazz) ?: return@mapNotNull null
            Endpoint(singleton, method, method.parameterTypes[1], endpointScore(method) + descriptor.priority, descriptor.label)
        }
    }

    internal fun descriptorMatches(descriptor: EndpointDescriptor, method: Method): Boolean =
        method.declaringClass.name == descriptor.className &&
            method.name == descriptor.methodName &&
            Modifier.isStatic(method.modifiers) == descriptor.expectedStatic &&
            method.returnType == Void.TYPE &&
            method.parameterTypes.size == 2 &&
            method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
            isFunctionOneLike(method.parameterTypes[1])

    private fun resolveEndpointsForClass(clazz: Class<*>?, exactMethodName: String?): List<Endpoint> {
        clazz ?: return emptyList()
        val matches = clazz.declaredMethods.filter { method ->
            (exactMethodName == null || method.name == exactMethodName) &&
                method.returnType == Void.TYPE && method.parameterTypes.size == 2 &&
                method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                isFunctionOneLike(method.parameterTypes[1])
        }
        return matches.mapNotNull { method ->
            val singleton = if (Modifier.isStatic(method.modifiers)) null else singleton(clazz) ?: return@mapNotNull null
            Endpoint(singleton, method, method.parameterTypes[1], endpointScore(method))
        }
    }

    private fun endpointScore(method: Method): Int {
        var score = 0
        if (method.declaringClass.name == "com.tencent.wetype.plugin.hld.clipboard.B") score += 100
        if (method.name == "A") score += 80
        if (Modifier.isPublic(method.modifiers)) score += 12
        if (method.returnType == Void.TYPE) score += 8
        if (method.parameterTypes[1].name in setOf("kotlin.jvm.functions.Function1", "xc.l")) score += 8
        return score
    }

    private fun hostCacheKey(context: Context): HostCacheKey {
        val source = runCatching { context.applicationInfo.sourceDir }.getOrNull().orEmpty()
        val sourceFile = source.takeIf(String::isNotBlank)?.let { java.io.File(it) }
        val packageInfo = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION") context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()
        val versionCode = if (Build.VERSION.SDK_INT >= 28) {
            packageInfo?.longVersionCode ?: -1L
        } else {
            @Suppress("DEPRECATION")
            val legacyVersionCode = packageInfo?.versionCode?.toLong() ?: -1L
            legacyVersionCode
        }
        val process = if (Build.VERSION.SDK_INT >= 28) {
            runCatching { Application.getProcessName() }.getOrNull()
        } else {
            null
        }.orEmpty()
        return HostCacheKey(
            packageName = context.packageName,
            processName = process,
            versionCode = versionCode,
            versionName = packageInfo?.versionName.orEmpty(),
            sourceDir = source,
            sourceLength = sourceFile?.length() ?: -1L,
            sourceModified = sourceFile?.lastModified() ?: -1L
        )
    }

    private fun isFunctionOneLike(type: Class<*>): Boolean {
        if (!type.isInterface) return false
        return type.methods.any { it.name == "invoke" && it.parameterCount == 1 } &&
            (type.name == "kotlin.jvm.functions.Function1" || type.name == "xc.l" || hasInterfaceNamed(type, "kotlin.Function"))
    }

    private fun hasInterfaceNamed(type: Class<*>, name: String): Boolean {
        if (type.interfaces.any { it.name == name }) return true
        return type.interfaces.any { hasInterfaceNamed(it, name) }
    }

    private fun readDirectDatabaseSnapshot(context: Context, classLoader: ClassLoader): DirectSnapshot? = runCatching {
        val cacheKey = hostCacheKey(context)
        val plan = directDaoSnapshotCache[cacheKey]?.takeIf {
            it.daoMethod.declaringClass.classLoader == classLoader && it.snapshotMethod.declaringClass.classLoader == classLoader
        } ?: run {
            if (negativeDirectDaoSnapshotCache.containsKey(cacheKey)) return@runCatching null
            resolveDirectDaoSnapshotPlan(classLoader)?.also {
                directDaoSnapshotCache[cacheKey] = it
                Log.i("Success: Resolve direct WeType clipboard DAO snapshot ${it.safeSignature}")
            } ?: run {
                negativeDirectDaoSnapshotCache[cacheKey] = "unsupported-or-ambiguous"
                return@runCatching null
            }
        }
        executeDirectDaoSnapshot(plan)
    }.getOrElse {
        Log.i("Failed: Read direct WeType clipboard DAO (${it.javaClass.name}: ${it.message.orEmpty()})")
        null
    }

    private fun resolveDirectDaoSnapshotPlan(classLoader: ClassLoader): DirectDaoSnapshotPlan? {
        exactDirectDaoSnapshotDescriptors.firstNotNullOfOrNull { resolveDirectDaoDescriptor(it, classLoader) }?.let { return it }
        val daoHub = runCatching { Class.forName("com.tencent.wetype.plugin.hld.dao.c", false, classLoader) }.getOrNull() ?: return null
        val hub = singleton(daoHub) ?: return null
        val candidates = ArrayList<DirectDaoSnapshotPlan>()
        var inspectedDaoMethods = 0
        var inspectedSnapshotMethods = 0
        for (daoMethod in daoHub.declaredMethods) {
            if (inspectedDaoMethods++ >= MAX_DIRECT_DAO_METHODS || candidates.size > MAX_DIRECT_DAO_CANDIDATES) break
            if (Modifier.isStatic(daoMethod.modifiers) || daoMethod.parameterCount != 0 || daoMethod.returnType == Void.TYPE) continue
            val dao = runCatching {
                daoMethod.isAccessible = true
                daoMethod.invoke(hub)
            }.getOrNull() ?: continue
            for (snapshotMethod in dao.javaClass.declaredMethods) {
                if (inspectedSnapshotMethods++ >= MAX_DIRECT_DAO_SNAPSHOT_METHODS || candidates.size > MAX_DIRECT_DAO_CANDIDATES) break
                buildDirectDaoPlan(hub, daoMethod, dao, snapshotMethod, 0, null)?.let(candidates::add)
            }
        }
        return candidates.selectDirectDaoPlan().also { selected ->
            if (selected == null && candidates.isNotEmpty()) {
                Log.i("Failed: Ambiguous direct WeType clipboard DAO candidates ${candidates.take(8).joinToString(" | ") { it.safeSignature }}")
            } else if (selected == null && inspectedSnapshotMethods >= MAX_DIRECT_DAO_SNAPSHOT_METHODS) {
                Log.i("Failed: Bounded direct WeType clipboard DAO scan reached limit dao=$inspectedDaoMethods snapshots=$inspectedSnapshotMethods")
            }
        }
    }

    private fun resolveDirectDaoDescriptor(descriptor: DirectDaoSnapshotDescriptor, classLoader: ClassLoader): DirectDaoSnapshotPlan? {
        val daoHub = runCatching { Class.forName(descriptor.hubClassName, false, classLoader) }.getOrNull() ?: return null
        val hub = singleton(daoHub) ?: return null
        return daoHub.declaredMethods.filter { it.name == descriptor.daoMethodName }.mapNotNull { daoMethod ->
            val dao = runCatching {
                daoMethod.isAccessible = true
                daoMethod.invoke(hub)
            }.getOrNull() ?: return@mapNotNull null
            dao.javaClass.declaredMethods.firstOrNull { descriptorMatches(descriptor, daoMethod, it) }?.let { snapshotMethod ->
                buildDirectDaoPlan(hub, daoMethod, dao, snapshotMethod, descriptor.priority, descriptor.label)
            }
        }.singleOrNull()
    }

    private fun descriptorMatches(descriptor: DirectDaoSnapshotDescriptor, daoMethod: Method, snapshotMethod: Method): Boolean {
        // Keep the exact Java/Kotlin bridge descriptor separate from the structural DAO
        // fallback: declaring class, singleton instance method, arity, return kind and
        // the snapshot record semantics must all validate before the plan is cached.
        return daoMethod.declaringClass.name == descriptor.hubClassName &&
            daoMethod.name == descriptor.daoMethodName &&
            !Modifier.isStatic(daoMethod.modifiers) &&
            daoMethod.parameterCount == 0 &&
            daoMethod.returnType != Void.TYPE &&
            snapshotMethod.name == descriptor.snapshotMethodName &&
            !Modifier.isStatic(snapshotMethod.modifiers) &&
            snapshotMethod.parameterCount == 0 &&
            Iterable::class.java.isAssignableFrom(snapshotMethod.returnType) &&
            snapshotMethod.genericReturnType.typeName.contains("com.tencent.wetype.plugin.hld.clipboard.")
    }

    private fun buildDirectDaoPlan(
        hub: Any,
        daoMethod: Method,
        dao: Any,
        snapshotMethod: Method,
        priority: Int,
        descriptorLabel: String?
    ): DirectDaoSnapshotPlan? {
        if (Modifier.isStatic(snapshotMethod.modifiers) || snapshotMethod.parameterCount != 0 ||
            !Iterable::class.java.isAssignableFrom(snapshotMethod.returnType)
        ) return null
        val value = runCatching {
            snapshotMethod.isAccessible = true
            snapshotMethod.invoke(dao)
        }.getOrNull() ?: return null
        val records = WeTypeClipboardRecordExtractor.findOrderedRecords(value)
        val entries = records.mapNotNull(WeTypeClipboardRecordExtractor::extract).filter { it.content.isNotEmpty() }
        if (entries.isEmpty() && descriptorLabel == null) return null
        daoMethod.isAccessible = true
        snapshotMethod.isAccessible = true
        val score = priority + entries.size.coerceAtMost(50) +
            (if (daoMethod.name == "a") 40 else 0) + (if (snapshotMethod.name == "k") 40 else 0) +
            (if (descriptorLabel != null) 200 else 0)
        return DirectDaoSnapshotPlan(hub, daoMethod, snapshotMethod, score, descriptorLabel)
    }

    private fun List<DirectDaoSnapshotPlan>.selectDirectDaoPlan(): DirectDaoSnapshotPlan? {
        if (isEmpty()) return null
        val ranked = sortedWith(compareByDescending<DirectDaoSnapshotPlan> { it.score }
            .thenBy { it.daoMethod.declaringClass.name }
            .thenBy { it.daoMethod.name }
            .thenBy { it.snapshotMethod.declaringClass.name }
            .thenBy { it.snapshotMethod.name })
        val first = ranked.first()
        val second = ranked.getOrNull(1)
        return if (second == null || first.score > second.score) first else null
    }

    private fun executeDirectDaoSnapshot(plan: DirectDaoSnapshotPlan): DirectSnapshot? {
        val dao = runCatching { plan.daoMethod.invoke(plan.hubSingleton) }.getOrNull() ?: return null
        val value = runCatching { plan.snapshotMethod.invoke(dao) }.getOrNull() ?: return null
        val records = WeTypeClipboardRecordExtractor.findOrderedRecords(value)
        val entries = records.mapNotNull(WeTypeClipboardRecordExtractor::extract).filter { it.content.isNotEmpty() }
        safeLog("Success: Read direct WeType clipboard DAO method=${plan.snapshotMethod.name} entries=${entries.size}")
        return DirectSnapshot(entries)
    }

    private fun safeLog(message: String) {
        runCatching { Log.i(message) }
    }

    private fun callbackProxy(type: Class<*>, classLoader: ClassLoader, onValue: (Any?) -> Unit): Any {
        return Proxy.newProxyInstance(classLoader, arrayOf(type)) { proxy, method, args ->
            when {
                method.name == "invoke" && method.parameterCount == 1 -> {
                    onValue(args?.firstOrNull())
                    if (method.returnType == Void.TYPE) null else kotlinUnit(type.classLoader)
                }
                method.name == "toString" -> "WeTyperClipboardHistoryCallback"
                method.name == "hashCode" -> System.identityHashCode(proxy)
                method.name == "equals" -> proxy === args?.firstOrNull()
                else -> null
            }
        }
    }

    private fun kotlinUnit(classLoader: ClassLoader?): Any? = runCatching {
        val unit = Class.forName("kotlin.Unit", false, classLoader)
        unit.getField("INSTANCE").get(null)
    }.getOrNull()

    private fun singleton(clazz: Class<*>): Any? {
        val fields = clazz.declaredFields.filter { Modifier.isStatic(it.modifiers) && clazz.isAssignableFrom(it.type) }
        val preferred = fields.firstOrNull { it.name == "a" } ?: fields.firstOrNull { it.name == "INSTANCE" }
        val field = preferred ?: fields.singleOrNull() ?: return null
        return runCatching { field.isAccessible = true; field.get(null) }.getOrNull()
    }

    private fun sendEntries(context: Context, requestId: String, reply: PendingIntent, entries: List<ClipboardExportEntry>) {
        val chunks = WeTypeClipboardRecordExtractor.toChunks(entries, WeTypeClipboardHistoryProtocol.MAX_CHUNK_CHARS)
        if (chunks.size > WeTypeClipboardHistoryProtocol.MAX_CHUNK_COUNT) {
            sendError(context, requestId, reply, WeTypeClipboardHistoryProtocol.experimentalStatus("微信输入法剪贴板历史过大，请减少历史数量后重试"))
            return
        }
        chunks.forEachIndexed { index, payload ->
            val response = Intent()
                .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_REQUEST_ID, requestId)
                .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_CHUNK_INDEX, index)
                .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_CHUNK_COUNT, chunks.size)
                .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_PAYLOAD, payload)
            runCatching { reply.send(context, 0, response) }
        }
        Log.i("Success: Return WeType clipboard-history snapshot entries=${entries.size} chunks=${chunks.size}")
    }

    private fun sendError(context: Context, requestId: String, reply: PendingIntent, message: String) {
        runCatching {
            reply.send(context, 0, Intent().putExtra(WeTypeClipboardHistoryProtocol.EXTRA_REQUEST_ID, requestId)
                .putExtra(WeTypeClipboardHistoryProtocol.EXTRA_ERROR, message))
        }
    }

    private const val CALLBACK_QUIET_MS = 1_500L
    private const val MAX_ENDPOINT_SCAN_CLASSES = 96
    private const val MAX_ENDPOINT_CANDIDATES = 24
    private const val MAX_DIRECT_DAO_METHODS = 24
    private const val MAX_DIRECT_DAO_SNAPSHOT_METHODS = 48
    private const val MAX_DIRECT_DAO_CANDIDATES = 12

    private fun isRicherClipboardSnapshot(candidate: List<ClipboardExportEntry>, current: List<ClipboardExportEntry>): Boolean {
        if (current.isEmpty()) return candidate.isNotEmpty()
        val currentIds = current.mapTo(linkedSetOf(), ::clipboardEntryStableId)
        val candidateIds = candidate.mapTo(linkedSetOf(), ::clipboardEntryStableId)
        return candidateIds.containsAll(currentIds) || candidateIds.size > currentIds.size
    }

    private fun clipboardEntryStableId(entry: ClipboardExportEntry): String =
        "${entry.time}:${entry.type}:${entry.content.hashCode()}"
}

internal object WeTypeClipboardRecordExtractor {
    private val accessorCache = ConcurrentHashMap<Class<*>, List<NamedAccessor>>()
    private val exactRecordClassNames = setOf(
        // WeType 3.5.2 official channel.
        "com.tencent.wetype.plugin.hld.clipboard.C",
        // 3.5.0 reference and some 3.5.2 channels.
        "com.tencent.wetype.plugin.hld.clipboard.b0",
        // Known nearby obfuscated builds retained as exact fast paths before structural fallback.
        "com.tencent.wetype.plugin.hld.clipboard.c0",
        "com.tencent.wetype.plugin.hld.clipboard.d0",
        "com.tencent.wetype.plugin.hld.clipboard.e0"
    )
    private val contentNames = setOf("content", "getcontent", "text", "gettext", "clipboardcontent", "plaintext")
    private val timeNames = setOf("createtime", "getcreatetime", "createdtime", "timestamp", "copytime")
    private val typeNames = setOf("type", "gettype", "contenttype", "mimetype", "datatype")
    private val sourceNames = setOf("source", "getsource", "sourcename", "appname", "packagename", "from")
    private val fallbackMethodNames = contentNames + timeNames + typeNames + sourceNames

    fun findOrderedRecords(value: Any?): List<Any> {
        if (value == null) return emptyList()
        val visited = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Any, Boolean>())
        val records = ArrayList<Any>()
        collectRecords(value, visited, records, 0)
        return records.distinctBy { System.identityHashCode(it) }
    }

    private fun collectRecords(value: Any?, visited: MutableSet<Any>, output: MutableList<Any>, depth: Int) {
        if (value == null || depth > 6) return
        if (!visited.add(value)) return
        if (isPotentialRecord(value)) { output += value; return }
        when (value) {
            is Iterable<*> -> value.forEach { collectRecords(it, visited, output, depth + 1) }
            is Array<*> -> value.forEach { collectRecords(it, visited, output, depth + 1) }
            else -> {
                val clazz = value.javaClass
                if (clazz.name.startsWith("java.")) return
                allFields(clazz).filter { !Modifier.isStatic(it.modifiers) }.forEach { field ->
                    val nested = runCatching { field.isAccessible = true; field.get(value) }.getOrNull()
                    collectRecords(nested, visited, output, depth + 1)
                }
            }
        }
    }

    private fun isPotentialRecord(value: Any): Boolean {
        val clazz = value.javaClass
        if (clazz.isInterface || clazz.isEnum || Modifier.isAbstract(clazz.modifiers)) return false
        val hasSemantics = hasRecordSemantics(clazz)
        if (clazz.name in exactRecordClassNames) return hasSemantics
        if (clazz.name.startsWith("com.tencent.wetype.plugin.hld.clipboard.")) return hasSemantics
        return hasSemantics
    }

    private fun hasRecordSemantics(clazz: Class<*>): Boolean {
        val stringMethods = clazz.declaredMethods.count { method ->
            !Modifier.isStatic(method.modifiers) && method.parameterCount == 0 &&
            (method.returnType == String::class.java || method.returnType == CharSequence::class.java)
        }
        val timeMethods = clazz.declaredMethods.count { method ->
            !Modifier.isStatic(method.modifiers) && method.parameterCount == 0 &&
            (method.returnType == Long::class.javaPrimitiveType || method.returnType == Long::class.java)
        }
        val stringFields = allFields(clazz).count { !Modifier.isStatic(it.modifiers) && it.type == String::class.java }
        val timeFields = allFields(clazz).count {
            !Modifier.isStatic(it.modifiers) && it.type in arrayOf(
                Long::class.javaPrimitiveType,
                Long::class.javaObjectType,
                Int::class.javaPrimitiveType,
                Int::class.javaObjectType
            )
        }
        return stringMethods + stringFields >= 1 && timeMethods + timeFields >= 1
    }

    fun extract(record: Any): ClipboardExportEntry? {
        val values = readableValues(record)
        // Strict: use known named fields first
        val namedContent = uniqueNamed(values, contentNames)?.toString()?.takeIf(String::isNotEmpty)
        val namedTime = uniqueNamed(values, timeNames) as? Number
        val content = namedContent
            ?: values.firstOrNull { (it.value as? CharSequence)?.isNotEmpty() == true && it.name !in sourceNames }?.value?.toString()
        val createTime = namedTime?.let { normalizeTime(it.toLong()) }
            ?: values.firstNotNullOfOrNull { v ->
                (v.value as? Number)?.toLong()?.let(::normalizeTime)
            }
        if (content.isNullOrEmpty() || createTime == null) return null
        val rawType = uniqueNamed(values, typeNames)
        val rawSource = uniqueNamed(values, sourceNames)
        if (rawType is Number && rawType.toLong() != 0L) return null
        if (rawSource is Number && rawSource.toInt() != 0) return null
        return ClipboardExportEntry(
            content = content,
            time = createTime,
            type = "text/plain",
            source = WeTypeClipboardHistoryProtocol.SOURCE
        )
    }

    fun toChunks(entries: List<ClipboardExportEntry>, maxChars: Int): List<String> {
        if (entries.isEmpty()) return listOf("[]")
        val chunks = mutableListOf<String>()
        var current = JSONArray()
        entries.forEach { entry ->
            val boundedContent = entry.content.take(WeTypeClipboardHistoryProtocol.MAX_ENTRY_CHARS)
            val item = JSONObject().put("content", boundedContent).put("createTime", entry.time)
                .put("type", entry.type).put("source", entry.source)
            if (item.toString().length > maxChars) {
                if (current.length() > 0) {
                    chunks += current.toString()
                    current = JSONArray()
                }
                chunks += JSONArray().put(item).toString()
                return@forEach
            }
            current.put(item)
            if (current.toString().length > maxChars && current.length() > 1) {
                val last = current.remove(current.length() - 1)
                chunks += current.toString()
                current = JSONArray().put(last)
            }
        }
        if (current.length() > 0) chunks += current.toString()
        return chunks
    }

    private data class NamedValue(val name: String, val value: Any?)
    private data class NamedAccessor(val name: String, val read: (Any) -> Any?)

    private fun readableValues(record: Any): List<NamedValue> {
        return accessors(record.javaClass).mapNotNull { accessor ->
            accessor.read(record)?.let { NamedValue(accessor.name, it) }
        }
    }

    private fun accessors(clazz: Class<*>): List<NamedAccessor> = accessorCache.getOrPut(clazz) {
        val output = mutableListOf<NamedAccessor>()
        allFields(clazz).filter { !Modifier.isStatic(it.modifiers) }.forEach { field ->
            field.isAccessible = true
            output += NamedAccessor(field.name.lowercase()) { record -> runCatching { field.get(record) }.getOrNull() }
        }
        val methods = clazz.declaredMethods.associateBy { it.name }
        fun alias(aliasName: String, vararg names: String) {
            val method = names.firstNotNullOfOrNull { methods[it] } ?: return
            if (method.parameterCount != 0 || Modifier.isStatic(method.modifiers) || method.returnType == Void.TYPE) return
            method.isAccessible = true
            output += NamedAccessor(aliasName) { record -> runCatching { method.invoke(record) }.getOrNull() }
        }
        // Current WeType 3.5.2 / 54204 keeps Kotlin getter names in metadata, but the
        // runtime methods are obfuscated: a=content, c=createTime, q=type, n=source.
        alias("content", "getContent", "a")
        alias("createtime", "getCreateTime", "c")
        alias("type", "getType", "q")
        alias("source", "getSource", "n")
        // Invoke bounded no-arg methods whose return type is String/CharSequence or Long/long
        // to catch obfuscated getters not in the known-alias list, and cache that structure per host class.
        allMethods(clazz).filter { method ->
            !Modifier.isStatic(method.modifiers) && method.parameterCount == 0 && method.returnType != Void.TYPE
        }.forEach { method ->
            val nameLower = method.name.lowercase()
            val isNamed = nameLower in fallbackMethodNames
            val isFallback = !isNamed && (
                method.returnType == String::class.java || method.returnType == CharSequence::class.java ||
                    method.returnType == Long::class.javaPrimitiveType || method.returnType == Long::class.java
            )
            if (isNamed || isFallback) {
                method.isAccessible = true
                output += NamedAccessor(nameLower) { record -> runCatching { method.invoke(record) }.getOrNull() }
            }
        }
        output
    }

    private fun uniqueNamed(values: List<NamedValue>, names: Set<String>): Any? {
        val matches = values.filter { it.name in names }.map { it.value }.distinctBy(::identityOrValue)
        return matches.singleOrNull()
    }

    private fun identityOrValue(value: Any?): Any = when (value) {
        null -> "null"
        is String, is Number, is Boolean, is Enum<*> -> value
        else -> System.identityHashCode(value)
    }

    private fun normalizeTime(value: Long): Long? {
        val millis = if (value in 946_684_800L..4_102_444_800L) value * 1_000L else value
        return millis.takeIf { it in 946_684_800_000L..4_102_444_800_000L }
    }

    private fun allFields(clazz: Class<*>): List<Field> = generateSequence(clazz as Class<*>?) { it.superclass }
        .takeWhile { it != Any::class.java }.flatMap { it.declaredFields.asSequence() }.toList()

    private fun allMethods(clazz: Class<*>): List<Method> = generateSequence(clazz as Class<*>?) { it.superclass }
        .takeWhile { it != Any::class.java }.flatMap { it.declaredMethods.asSequence() }.toList()
}
