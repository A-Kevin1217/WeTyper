package com.kevcore.wetyper

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import javax.tools.ToolProvider
import kotlin.jvm.functions.Function0
import kotlin.jvm.functions.Function1
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: WeTypeClipboardHistoryBridgeContractTest.kt
class WeTypeClipboardHistoryBridgeContractTest {
    private val bridge = File("src/main/java/com/kevcore/wetyper/WetyperClipboardHistoryBridge.kt").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    private val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    @Test fun bridgeUsesExplicitAuthenticatedCorrelatedCapabilityTransport() {
        assertTrue(bridge.contains("private fun clipboardHostPackages(context: Context): List<String>"))
        assertTrue(bridge.contains("ModuleActivationTracker.readStatus(context).sourcePackage"))
        assertTrue(bridge.contains("clipboardHostPackages(appContext).forEach { hostPackage ->"))
        assertTrue(bridge.contains("appContext.sendBroadcast(Intent(request).setPackage(hostPackage))"))
        assertTrue(bridge.contains("packages += WeTypeClipboardHistoryProtocol.HOST_PACKAGE"))
        assertTrue(bridge.contains("PERMISSION_REQUEST"))
        assertTrue(bridge.contains("PendingIntent.FLAG_ONE_SHOT"))
        assertTrue(bridge.contains("PendingIntent.FLAG_MUTABLE"))
        assertTrue(bridge.contains("EXTRA_REQUEST_ID"))
        assertTrue(bridge.contains("EXTRA_PROTOCOL_VERSION"))
        assertTrue(bridge.contains("EXTRA_CAPABILITY"))
        assertTrue(bridge.contains("CAPABILITY_HISTORY_EXPORT"))
        assertTrue(manifest.contains("protectionLevel=\"signature\""))
        assertTrue(manifest.contains("android:name=\".WeTypeClipboardHistoryReceiver\""))
        assertTrue(manifest.contains("android:exported=\"false\""))
        assertTrue(manifest.contains("android:process=\":hld\""))
    }
    @Test fun hostBridgeIsInstalledOnlyInWeTypeImeProcessAndSettingsUsesAuthenticatedClient() {
        assertTrue(mainHook.contains("WeTypeClipboardHistoryHostBridge.install(context, context.classLoader)"))
        assertTrue(mainHook.contains("processName.endsWith(\":hld\")"))
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(settings.contains("WeTypeClipboardHistoryClient.request(context)"))
        assertTrue(settings.contains("clipboardHistoryExportLauncher"))
    }
    @Test fun endpointResolutionKeepsKnownPathsThenBoundedValidatedFallbacksAndCachesPerHostProcess() {
        assertTrue(bridge.contains("com.tencent.wetype.plugin.hld.clipboard.B"))
        assertTrue(bridge.contains("com.tencent.wetype.plugin.hld.clipboard.b"))
        assertTrue(bridge.contains("exactRecordClassNames"))
        assertTrue(bridge.contains("com.tencent.wetype.plugin.hld.clipboard.C"))
        assertTrue(bridge.contains("com.tencent.wetype.plugin.hld.clipboard.b0"))
        assertTrue(bridge.contains("exactEndpointDescriptors"))
        assertTrue(bridge.contains("resolveEndpointDescriptor"))
        assertTrue(bridge.contains("descriptorMatches"))
        assertTrue(bridge.contains("expectedStatic"))
        assertTrue(bridge.contains("descriptor.priority"))
        assertTrue(bridge.contains("descriptorLabel"))
        assertTrue(bridge.contains("legacy-obfuscated-casing"))
        assertTrue(bridge.contains("method.returnType == Void.TYPE"))
        assertTrue(bridge.contains("method.parameterTypes[0] == Boolean::class.javaPrimitiveType"))
        assertTrue(bridge.contains("isFunctionOneLike(method.parameterTypes[1])"))
        assertTrue(bridge.contains("MAX_ENDPOINT_SCAN_CLASSES"))
        assertTrue(bridge.contains("MAX_ENDPOINT_CANDIDATES"))
        assertTrue(bridge.contains("HostCacheKey"))
        assertTrue(bridge.contains("endpointCache"))
        assertTrue(bridge.contains("negativeEndpointCache"))
        assertTrue(bridge.contains("Application.getProcessName()"))
        assertTrue(bridge.contains("versionCode"))
        assertTrue(bridge.contains("versionName"))
        assertTrue(bridge.contains("sourceLength"))
        assertTrue(bridge.contains("sourceModified"))
        assertTrue(bridge.contains("isExactEndpoint(first) && (second == null || first.score > second.score || !isExactEndpoint(second))"))
    }
    @Test fun directDaoSnapshotAndRecordExtractionFailClosedWithSemanticFiltering() {
        assertTrue(bridge.contains("readDirectDatabaseSnapshot(context, classLoader)"))
        assertTrue(bridge.contains("exactDirectDaoSnapshotDescriptors"))
        assertTrue(bridge.contains("DirectDaoSnapshotDescriptor(\"com.tencent.wetype.plugin.hld.dao.c\", \"a\", \"k\", \"wetype-3.5.2-54204\""))
        assertTrue(bridge.contains("directDaoSnapshotCache"))
        assertTrue(bridge.contains("negativeDirectDaoSnapshotCache"))
        assertTrue(bridge.contains("directDaoSnapshotCache[cacheKey]"))
        assertTrue(bridge.contains("resolveDirectDaoDescriptor"))
        assertTrue(bridge.contains("executeDirectDaoSnapshot(plan)"))
        assertTrue(bridge.contains("MAX_DIRECT_DAO_CANDIDATES"))
        assertTrue(bridge.contains("selectDirectDaoPlan()"))
        assertTrue(bridge.contains("return null"))
        assertTrue(bridge.contains("WeTypeClipboardRecordExtractor.findOrderedRecords"))
        assertTrue(bridge.contains("hasRecordSemantics(clazz)"))
        assertTrue(bridge.contains("filter { it.content.isNotEmpty() }"))
        assertTrue(bridge.contains("if (rawType is Number && rawType.toLong() != 0L) return null"))
        assertTrue(bridge.contains("if (rawSource is Number && rawSource.toInt() != 0) return null"))
        assertTrue(bridge.contains("normalizeTime"))
        assertTrue(bridge.contains("accessorCache"))
    }
    @Test fun diagnosticsNeverLogClipboardBodies() {
        assertFalse(bridge.contains("Log.i(entry.content"))
        assertFalse(bridge.contains("Log.i(content"))
        assertFalse(bridge.contains("clipboardRecordContent(record)"))
        assertTrue(bridge.contains("entries=${'$'}{entries.size}"))
        assertTrue(bridge.contains("chunks=${'$'}{chunks.size}"))
    }
}

// Source: WeTypeClipboardHistoryJavaDescriptorTest.kt
class WeTypeClipboardHistoryJavaDescriptorTest {
    @Test fun oldAndNewExactJavaDescriptorsResolveBeforeStructuralFallback() {
        val loader = endpointFixtureClassLoader()
        val labels = WeTypeClipboardHistoryHostBridge.exactEndpointLabelsForTest(loader)
        assertEquals(
            listOf("wetype-3.5.2-54204", "legacy-obfuscated-casing", "legacy-obfuscated-lowercase"),
            labels
        )
        val signatures = WeTypeClipboardHistoryHostBridge.exactEndpointSignaturesForTest(loader)
        assertTrue(signatures.any { it.contains("com.tencent.wetype.plugin.hld.clipboard.B#A") })
        assertTrue(signatures.any { it.contains("com.tencent.wetype.plugin.hld.clipboard.b#A") })
        assertTrue(signatures.any { it.contains("com.tencent.wetype.plugin.hld.clipboard.b#a") })
        assertTrue(signatures.all { it.contains("kotlin.jvm.functions.Function1") })
        assertTrue(signatures.all { it.contains("descriptor=") })
    }
    @Test fun exactJavaDescriptorValidationRejectsWrongOverloadsAndStaticOwnership() {
        val loader = endpointFixtureClassLoader()
        val valid = Class.forName("com.tencent.wetype.plugin.hld.clipboard.B", false, loader).declaredMethods.single { it.name == "A" }
        val legacyUpper = Class.forName("com.tencent.wetype.plugin.hld.clipboard.b", false, loader).declaredMethods.single { it.name == "A" }
        val legacyLower = Class.forName("com.tencent.wetype.plugin.hld.clipboard.b", false, loader).declaredMethods.single { it.name == "a" }
        val wrongName = InvalidEndpointFixtures.WrongName::class.java.declaredMethods.single { it.name == "A" }
        val wrongParams = InvalidEndpointFixtures.WrongParams::class.java.declaredMethods.single { it.name == "A" }
        val wrongReturn = InvalidEndpointFixtures.WrongReturn::class.java.declaredMethods.single { it.name == "A" }
        val staticEndpoint = InvalidEndpointFixtures.StaticEndpoint::class.java.declaredMethods.single { it.name == "A" }
        val descriptor = WeTypeClipboardHistoryHostBridge.exactEndpointDescriptors.first { it.label == "wetype-3.5.2-54204" }
        val legacyUpperDescriptor = WeTypeClipboardHistoryHostBridge.exactEndpointDescriptors.first { it.label == "legacy-obfuscated-casing" }
        val legacyLowerDescriptor = WeTypeClipboardHistoryHostBridge.exactEndpointDescriptors.first { it.label == "legacy-obfuscated-lowercase" }
        assertTrue(WeTypeClipboardHistoryHostBridge.descriptorMatches(descriptor, valid))
        assertTrue(WeTypeClipboardHistoryHostBridge.descriptorMatches(legacyUpperDescriptor, legacyUpper))
        assertTrue(WeTypeClipboardHistoryHostBridge.descriptorMatches(legacyLowerDescriptor, legacyLower))
        assertFalse(WeTypeClipboardHistoryHostBridge.descriptorMatches(descriptor.copy(className = "wrong.Class"), valid))
        assertFalse(WeTypeClipboardHistoryHostBridge.descriptorMatches(descriptor, wrongName))
        assertFalse(WeTypeClipboardHistoryHostBridge.descriptorMatches(descriptor.copy(className = wrongParams.declaringClass.name), wrongParams))
        assertFalse(WeTypeClipboardHistoryHostBridge.descriptorMatches(descriptor.copy(className = wrongReturn.declaringClass.name), wrongReturn))
        assertFalse(WeTypeClipboardHistoryHostBridge.descriptorMatches(descriptor.copy(className = staticEndpoint.declaringClass.name), staticEndpoint))
        assertTrue(WeTypeClipboardHistoryHostBridge.descriptorMatches(descriptor.copy(className = staticEndpoint.declaringClass.name, expectedStatic = true), staticEndpoint))
    }
    @Test fun exactEndpointInvocationDeliversCallbackAndRecordSemantics() {
        val loader = endpointFixtureClassLoader()
        val values = mutableListOf<Any?>()
        assertTrue(
            WeTypeClipboardHistoryHostBridge.invokeExactEndpointForTest(
                loader,
                "wetype-3.5.2-54204"
            ) { values += it }
        )
        val endpointClass = Class.forName("com.tencent.wetype.plugin.hld.clipboard.B", false, loader)
        assertEquals(false, endpointClass.getField("lastFlag").get(null))
        assertEquals(1, endpointClass.getField("invocationCount").getInt(null))
        val records = WeTypeClipboardRecordExtractor.findOrderedRecords(values.single())
        val entries = records.mapNotNull(WeTypeClipboardRecordExtractor::extract)
        assertEquals(listOf("new descriptor"), entries.map { it.content })
        assertEquals(listOf(WeTypeClipboardHistoryProtocol.SOURCE), entries.map { it.source })
    }
    @Test fun ambiguousStructuralFallbackFailsClosedInsteadOfChoosingArbitrarily() {
        assertTrue(
            WeTypeClipboardHistoryHostBridge.structuralAmbiguityRejectedForTest(
                AmbiguousEndpointOne::class.java,
                AmbiguousEndpointTwo::class.java
            )
        )
    }
    @Test fun directDaoDescriptorCachesPreciseHubDaoAndSnapshotMethodHandles() {
        val signatures = WeTypeClipboardHistoryHostBridge.exactDirectDaoSnapshotSignaturesForTest(javaClass.classLoader!!)
        assertEquals(1, signatures.size)
        assertTrue(signatures.single().contains("com.tencent.wetype.plugin.hld.dao.c#a() -> com.tencent.wetype.plugin.hld.dao.ClipboardDao#k()"))
        assertTrue(signatures.single().contains("descriptor=wetype-3.5.2-54204"))
        val entries = WeTypeClipboardHistoryHostBridge.invokeExactDirectDaoSnapshotForTest(
            javaClass.classLoader!!,
            "wetype-3.5.2-54204"
        )
        assertEquals(listOf("direct dao descriptor"), entries?.map { it.content })
    }
    @Test fun directDaoDescriptorValidationRejectsMalformedAndAmbiguousSnapshots() {
        val descriptor = WeTypeClipboardHistoryHostBridge.exactDirectDaoSnapshotDescriptors.single()
        val hubMethod = com.tencent.wetype.plugin.hld.dao.c::class.java.declaredMethods.single { it.name == "a" }
        val snapshot = com.tencent.wetype.plugin.hld.dao.ClipboardDao::class.java.declaredMethods.single { it.name == "k" }
        val malformed = com.tencent.wetype.plugin.hld.dao.ClipboardDao::class.java.declaredMethods.single { it.name == "malformed" }
        assertTrue(WeTypeClipboardHistoryHostBridge.directDaoSnapshotDescriptorMatchesForTest(descriptor, hubMethod, snapshot))
        assertFalse(WeTypeClipboardHistoryHostBridge.directDaoSnapshotDescriptorMatchesForTest(descriptor, hubMethod, malformed))
        assertFalse(WeTypeClipboardHistoryHostBridge.directDaoSnapshotDescriptorMatchesForTest(descriptor.copy(snapshotMethodName = "missing"), hubMethod, snapshot))
        assertTrue(
            WeTypeClipboardHistoryHostBridge.structuralDirectDaoSnapshotAmbiguityRejectedForTest(
                AmbiguousDaoSnapshots,
                AmbiguousDaoSnapshots::class.java.declaredMethods.single { it.name == "first" },
                AmbiguousDaoSnapshots::class.java.declaredMethods.single { it.name == "second" }
            )
        )
    }
    @Test fun recordExtractionRejectsSemanticallyInvalidRecords() {
        assertTrue(WeTypeClipboardRecordExtractor.extract(InvalidRecordFixtures.NumberTypeRecord()) == null)
        assertTrue(WeTypeClipboardRecordExtractor.extract(InvalidRecordFixtures.BadTimeRecord()) == null)
        assertTrue(WeTypeClipboardRecordExtractor.findOrderedRecords(InvalidRecordFixtures.NoTimeRecord()).isEmpty())
    }
    private fun endpointFixtureClassLoader(): ClassLoader {
        val root = Files.createTempDirectory("wetyper-endpoint-fixtures")
        val newOut = root.resolve("new-out")
        val oldOut = root.resolve("old-out")
        compileJavaFixture(
            root.resolve("new-src"),
            newOut,
            "B.java",
            """
                package com.tencent.wetype.plugin.hld.clipboard;
                public final class B {
                    public static final B a = new B();
                    public static Boolean lastFlag = null;
                    public static int invocationCount = 0;
                    public void A(boolean refresh, kotlin.jvm.functions.Function1 callback) {
                        lastFlag = refresh;
                        invocationCount += 1;
                        callback.invoke(java.util.Arrays.asList(new C("new descriptor", 1700000000000L)));
                    }
                }
            """.trimIndent()
        )
        compileJavaFixture(
            root.resolve("old-src"),
            oldOut,
            "b.java",
            """
                package com.tencent.wetype.plugin.hld.clipboard;
                public final class b {
                    public static final b a = new b();
                    public void A(boolean refresh, kotlin.jvm.functions.Function1 callback) {
                        callback.invoke(java.util.Arrays.asList(new b0("legacy descriptor A", 1700000001000L)));
                    }
                    public void a(boolean refresh, kotlin.jvm.functions.Function1 callback) {
                        callback.invoke(java.util.Arrays.asList(new b0("legacy descriptor a", 1700000002000L)));
                    }
                }
            """.trimIndent()
        )
        return ByteArrayEndpointFixtureClassLoader(
            parent = javaClass.classLoader!!,
            classes = mapOf(
                "com.tencent.wetype.plugin.hld.clipboard.B" to newOut.resolve("com/tencent/wetype/plugin/hld/clipboard/B.class").toFile().readBytes(),
                "com.tencent.wetype.plugin.hld.clipboard.b" to oldOut.resolve("com/tencent/wetype/plugin/hld/clipboard/b.class").toFile().readBytes()
            )
        )
    }
    private fun compileJavaFixture(sourceDir: Path, outputDir: Path, fileName: String, source: String) {
        Files.createDirectories(sourceDir)
        Files.createDirectories(outputDir)
        val sourceFile = sourceDir.resolve(fileName)
        Files.writeString(sourceFile, source)
        val compiler = ToolProvider.getSystemJavaCompiler() ?: error("JDK compiler unavailable")
        @Suppress("DEPRECATION")
        val functionOneClass = Function1::class.java
        val classpath = buildSet {
            add(System.getProperty("java.class.path"))
            listOf(
                javaClass,
                com.tencent.wetype.plugin.hld.clipboard.C::class.java,
                functionOneClass
            ).mapNotNull { it.protectionDomain?.codeSource?.location?.path }.forEach(::add)
        }.joinToString(File.pathSeparator)
        val result = compiler.run(null, null, null, "-proc:none", "-classpath", classpath, "-d", outputDir.toString(), sourceFile.toString())
        check(result == 0) { "fixture compilation failed for $fileName" }
    }
    private class ByteArrayEndpointFixtureClassLoader(
        parent: ClassLoader,
        private val classes: Map<String, ByteArray>
    ) : ClassLoader(parent) {
        override fun loadClass(name: String, resolve: Boolean): Class<*> {
            synchronized(this) {
                findLoadedClass(name)?.let { return it }
                val bytes = classes[name]
                if (bytes != null) {
                    val defined = defineClass(name, bytes, 0, bytes.size)
                    if (resolve) resolveClass(defined)
                    return defined
                }
            }
            return super.loadClass(name, resolve)
        }
    }
    object InvalidEndpointFixtures {
        class WrongName {
            @Suppress("DEPRECATION", "FunctionName")
            fun A(refresh: Boolean, callback: Function0<Unit>) { callback.invoke() }
        }
        class WrongParams {
            @Suppress("DEPRECATION", "FunctionName")
            fun A(refresh: String, callback: Function1<Any?, Unit>) { callback.invoke(refresh) }
        }
        class WrongReturn {
            @Suppress("DEPRECATION", "FunctionName")
            fun A(refresh: Boolean, callback: Function1<Any?, Unit>): Boolean {
                callback.invoke(refresh)
                return true
            }
        }
        object StaticEndpoint {
            @JvmStatic
            @Suppress("DEPRECATION", "FunctionName")
            fun A(refresh: Boolean, callback: Function1<Any?, Unit>) { callback.invoke(refresh) }
        }
    }
    class AmbiguousEndpointOne {
        @Suppress("DEPRECATION", "FunctionName")
        fun A(refresh: Boolean, callback: Function1<Any?, Unit>) { callback.invoke(refresh) }
    }
    class AmbiguousEndpointTwo {
        @Suppress("DEPRECATION", "FunctionName")
        fun A(refresh: Boolean, callback: Function1<Any?, Unit>) { callback.invoke(refresh) }
    }
    object AmbiguousDaoSnapshots {
        fun first(): List<com.tencent.wetype.plugin.hld.clipboard.C> =
            listOf(com.tencent.wetype.plugin.hld.clipboard.C("first", 1_700_000_004_000L))
        fun second(): List<com.tencent.wetype.plugin.hld.clipboard.C> =
            listOf(com.tencent.wetype.plugin.hld.clipboard.C("second", 1_700_000_005_000L))
    }
    object InvalidRecordFixtures {
        class NumberTypeRecord {
            fun a(): String = "body"
            fun c(): Long = 1_700_000_000_000L
            fun q(): Int = 1
            fun n(): Int = 0
        }
        class BadTimeRecord {
            fun a(): String = "body"
            fun c(): Long = 1L
            fun q(): Int = 0
            fun n(): Int = 0
        }
        class NoTimeRecord {
            fun a(): String = "body"
            fun q(): Int = 0
            fun n(): Int = 0
        }
    }
}
