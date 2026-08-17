package com.kevcore.wetyper

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: ClipboardDictionaryFunctionalContractTest.kt
class ClipboardDictionaryFunctionalContractTest {
    private val tools = File("src/main/java/com/kevcore/wetyper/ClipboardAndDictionaryTools.kt").readText()
    private val bridge = File("src/main/java/com/kevcore/wetyper/WetyperClipboardHistoryBridge.kt").readText()
    private val build = File("../build.gradle").readText() + "\n" + File("build.gradle").readText()
    private val manifest = File("src/main/AndroidManifest.xml").readText()
    @Test fun externalDependenciesAndCurrentVersionAreDeclared() {
        assertTrue(build.contains("testImplementation \"org.json:json:20250517\""))
        assertFalse(Regex("(?m)^\\s*implementation\\s+\"org\\.json:json:20250517\"").containsMatchIn(build))
        assertTrue(build.contains("com.github.topjohnwu.libsu:core:6.0.0"))
        assertTrue(build.contains("testImplementation \"junit:junit:4.13.2\""))
        val versionCode = Regex("versionCode\\s+(\\d+)").find(build)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        assertTrue(versionCode >= 268)
        assertTrue(build.contains("versionName \"1.4beta\""))
        assertFalse(build.contains("top.yukonga.miuix.kmp:miuix-ui-android"))
    }
    @Test fun dictionaryKeepsOldAndNewExactBasePathsAndSafePathValidation() {
        assertTrue(tools.contains("/data/data/com.tencent.wetype/MicroMsg/wxime/common/userdict/v5"))
        assertTrue(tools.contains("/data/user/0/com.tencent.wetype/MicroMsg/wxime/common/userdict/v5"))
        assertTrue(tools.contains("/data/data/com.tencent.wetype/MicroMsg/wxime/common/userdict/v4"))
        assertTrue(tools.contains("/data/user/0/com.tencent.wetype/MicroMsg/wxime/common/userdict/v4"))
        assertTrue(tools.contains("/sdcard/Android/data/com.tencent.wetype/files/userdict"))
        assertTrue(tools.contains("BASE_LEGACY_EXTERNAL_CANONICAL"))
        assertTrue(tools.contains("DISCOVERY_ROOTS"))
        assertTrue(tools.contains("v[0-9]*"))
        assertTrue(tools.contains("canonicalBaseOrNull"))
        assertTrue(tools.contains("parseDiscoveredBases"))
        assertTrue(tools.contains("discoveredOrKnownRestoreBases"))
        assertTrue(tools.contains("BASE_CANDIDATES"))
        assertTrue(tools.contains("fun safePath"))
        assertTrue(tools.contains("DATA_USER_0_WXIME_ROOT + normalized.removePrefix(DATA_DATA_WXIME_ROOT)"))
        assertTrue(tools.contains("*/userdict"))
        assertTrue(tools.contains("numericDir.matches(directory)"))
        assertTrue(tools.contains("safeFile.matches(file)"))
        assertFalse(tools.contains("../"))
    }
    @Test fun dictionaryBackupRestoreIsHashCheckedRecoverableAndFeatureFailClosed() {
        assertTrue(tools.contains("sha256"))
        assertTrue(tools.contains("validateBackup"))
        assertTrue(tools.contains("createRawBackup(discover().filter"))
        assertTrue(tools.contains("am force-stop ${'$'}{WeTypeDictionaryPolicy.PACKAGE}"))
        assertTrue(tools.contains("restorecon -RF"))
        assertTrue(tools.contains("getOrDefault(false)"))
        assertTrue(tools.contains("check(targetBases.size == 1)"))
        assertTrue(tools.contains("不支持的词库目录"))
        assertTrue(tools.contains("WeTypeDictionaryPolicy.EXPERIMENTAL.status"))
        assertTrue(tools.contains("baseDiscovery"))
        assertTrue(tools.contains("词库目录未在当前设备发现或不属于保留的已知目录"))
    }
    @Test fun experimentalFeatureModelCoversOnlyFullHistoryAndRootDictionaryTools() {
        val metadata = File("src/main/java/com/kevcore/wetyper/ExperimentalFeatureMetadata.kt").readText()
        assertTrue(metadata.contains("wetype_clipboard_history_export"))
        assertTrue(metadata.contains("wetype_root_dictionary_tools"))
        assertTrue(metadata.contains("Experimental / 实验性"))
        assertTrue(bridge.contains("WeTyperExperimentalFeatures.CLIPBOARD_HISTORY_SOURCE"))
        assertFalse(metadata.contains("Android 当前主剪贴板"))
    }
    @Test fun clipboardBridgeAndManifestDeclareOnlyRequiredReceiverAndPermission() {
        assertTrue(manifest.contains("com.kevcore.wetyper.permission.REQUEST_CLIPBOARD_HISTORY"))
        assertTrue(manifest.contains("android:protectionLevel=\"signature\""))
        assertTrue(manifest.contains("android:name=\".WeTypeClipboardHistoryReceiver\""))
        assertTrue(manifest.contains("android:exported=\"false\""))
        assertTrue(bridge.contains("Context.RECEIVER_EXPORTED"))
        assertTrue(bridge.contains("WeTypeClipboardHistoryProtocol.PERMISSION_REQUEST"))
    }
    @Test fun experimentalToolsAreWiredWithoutImportingDeferredVisualSystems() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(settings.contains("WeTypeClipboardHistoryClient.request(context)"))
        assertTrue(settings.contains("WeTypeDictionaryRoot(context)"))
        assertFalse(bridge.contains("HeaderActionIslandTokenPolicy"))
        assertFalse(tools.contains("HeaderActionIslandTokenPolicy"))
        assertFalse(bridge.contains("BottomBarGesturePolicy"))
        assertFalse(tools.contains("BottomBarGesturePolicy"))
        assertFalse(bridge.contains("miuix"))
        assertFalse(tools.contains("miuix"))
    }
    @Test fun clipboardBodiesAreNotWrittenToDiagnosticsOrOrdinaryConfigExports() {
        assertFalse(bridge.contains("Log.i(entry.content"))
        assertFalse(bridge.contains("Log.i(content"))
        assertTrue(tools.contains("Note: 这个文件用于确认二级导出菜单和手动保存位置流程可用；不包含剪贴板正文。"))
        assertFalse(tools.contains("SharedPreferences"))
        assertFalse(File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText().contains("prefs.edit().putString(\"clipboard_content"))
    }
}

// Source: ClipboardDictionaryToolsTest.kt
class ClipboardDictionaryToolsTest {
    @Test fun clipboardTextPreservesNewlinesAndPrivacySource() {
        val entries = listOf(ClipboardExportEntry("first\nsecond", 1_700_000_000_000, "text/plain", ClipboardPrivacyExport.SOURCE))
        val text = ClipboardPrivacyExport.toText(entries)
        assertTrue(text.contains("first\nsecond"))
        val json = JSONObject(ClipboardPrivacyExport.toJson(entries))
        assertEquals(1, json.getInt("count"))
        assertTrue(json.getString("source").contains("不是微信输入法完整历史"))
        assertEquals("first\nsecond", json.getJSONArray("items").getJSONObject(0).getString("content"))
    }
    @Test fun discoveryOnlyAcceptsNumericDirectoriesAndSafeLdbNames() {
        val found = WeTypeDictionaryPolicy.parseDiscovery(listOf("123\ta.ldb", "456\tb.ldb", "abc\tx.ldb", "123\t../evil.ldb", "123\tnote.txt"))
        assertEquals(listOf("123", "456"), found.map { it.name })
        assertEquals(listOf("a.ldb"), found.first().ldbFiles)
    }
    @Test fun discoveryCanonicalizesOldAndNewBasePathVariantsAndRejectsUnsafeBase() {
        val found = WeTypeDictionaryPolicy.parseDiscovery(listOf(
            "${WeTypeDictionaryPolicy.BASE}\t123\ta.ldb",
            "${WeTypeDictionaryPolicy.BASE_USER_0}\t124\tnew.ldb",
            "${WeTypeDictionaryPolicy.BASE_V4}\t123\tb.ldb",
            "${WeTypeDictionaryPolicy.BASE_V4_USER_0}\t124\told.ldb",
            "${WeTypeDictionaryPolicy.BASE_LEGACY_EXTERNAL}\t456\tc.ldb",
            "/data/data/other\t123\td.ldb"
        ))
        assertEquals(
            listOf(
                WeTypeDictionaryPolicy.BASE_USER_0,
                WeTypeDictionaryPolicy.BASE_USER_0,
                WeTypeDictionaryPolicy.BASE_V4_USER_0,
                WeTypeDictionaryPolicy.BASE_V4_USER_0,
                WeTypeDictionaryPolicy.BASE_LEGACY_EXTERNAL
            ),
            found.map { it.basePath }
        )
        assertEquals(listOf("123", "124", "123", "124", "456"), found.map { it.name })
    }
    @Test fun discoveryDynamicallyAcceptsVersionedRootsAndCanonicalizesAliasCollisions() {
        val dataDataV8 = "${WeTypeDictionaryPolicy.DATA_DATA_USERDICT_ROOT}/v8"
        val user0V8 = "${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v8"
        val user0V12 = "${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v12"
        val runtimeDataV5 = "${WeTypeDictionaryPolicy.DATA_DATA_WXIME_ROOT}/a1b2c3_runtime/userdict/v5"
        val runtimeUser0V5 = "${WeTypeDictionaryPolicy.DATA_USER_0_WXIME_ROOT}/a1b2c3_runtime/userdict/v5"
        val lines = listOf(
            "BASE\t$dataDataV8",
            "FILE\t$dataDataV8\t9\ta.ldb",
            "FILE\t$user0V8\t9\tb.ldb",
            "FILE\t$user0V12\t10\tc.ldb",
            "FILE\t$runtimeDataV5\t11\truntime-a.ldb",
            "FILE\t$runtimeUser0V5\t11\truntime-b.ldb",
            "BASE\t${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/vabc",
            "FILE\t${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v5/../v6\t1\tevil.ldb"
        )
        val bases = WeTypeDictionaryPolicy.parseDiscoveredBases(lines)
        assertEquals(setOf(user0V8, user0V12, runtimeUser0V5), bases)
        val found = WeTypeDictionaryPolicy.parseDiscovery(lines)
        assertEquals(listOf(user0V8, user0V12, runtimeUser0V5), found.map { it.basePath })
        assertEquals(
            listOf(listOf("a.ldb", "b.ldb"), listOf("c.ldb"), listOf("runtime-a.ldb", "runtime-b.ldb")),
            found.map { it.ldbFiles }
        )
    }
    @Test fun discoveryCommandScansDynamicVersionRootsAndKnownLegacyPath() {
        val command = WeTypeDictionaryPolicy.discoveryCommand(includeFiles = true)
        assertTrue(command.contains(WeTypeDictionaryPolicy.DATA_DATA_WXIME_ROOT))
        assertTrue(command.contains(WeTypeDictionaryPolicy.DATA_USER_0_WXIME_ROOT))
        assertTrue(command.contains("*/userdict"))
        assertTrue(command.contains(WeTypeDictionaryPolicy.DATA_DATA_USERDICT_ROOT))
        assertTrue(command.contains(WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT))
        assertTrue(command.contains(WeTypeDictionaryPolicy.BASE_LEGACY_EXTERNAL))
        assertTrue(command.contains(WeTypeDictionaryPolicy.BASE_LEGACY_EXTERNAL_CANONICAL))
        WeTypeDictionaryPolicy.BASE_CANDIDATES.forEach { candidate ->
            assertTrue("missing direct dictionary candidate $candidate", command.contains(candidate))
        }
        assertTrue(command.contains("v[0-9]*"))
        assertTrue(command.contains("readlink -f"))
        assertTrue(command.contains("printf 'FILE"))
    }
    @Test fun clipboardPinNeverClearsOrPublishesAnEmptyPrimaryClip() {
        val modern = File("src/main/java/com/kevcore/wetyper/ModernPanelHooks.kt").readText()
        assertFalse(File("src/main/java/com/kmodules/wxswipe/HookEntry.java").exists())
        assertFalse(modern.contains("clearPrimaryClip"))
        assertFalse(modern.contains("setPrimaryClip"))
        assertFalse(modern.contains("recopyClipboard"))
        assertTrue(modern.contains("updateClipboardRecordInDao(record)"))
        assertTrue(modern.contains("clipboard pin-top DAO persist fail-closed"))
    }
    @Test fun safeDictionaryPathCanonicalizesKnownBaseNumericDirectoryAndLdbFile() {
        assertEquals(
            "${WeTypeDictionaryPolicy.BASE_USER_0}/123/user.ldb",
            WeTypeDictionaryPolicy.safePath(WeTypeDictionaryPolicy.BASE, "123", "user.ldb")
        )
        assertEquals(
            "${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v9/123/user.ldb",
            WeTypeDictionaryPolicy.safePath("${WeTypeDictionaryPolicy.DATA_DATA_USERDICT_ROOT}/v9", "123", "user.ldb")
        )
        assertEquals(null, WeTypeDictionaryPolicy.safePath("/data/data/other", "123", "user.ldb"))
        assertEquals(null, WeTypeDictionaryPolicy.safePath(WeTypeDictionaryPolicy.BASE, "abc", "user.ldb"))
        assertEquals(null, WeTypeDictionaryPolicy.safePath(WeTypeDictionaryPolicy.BASE, "123", "../user.ldb"))
        assertEquals(null, WeTypeDictionaryPolicy.safePath(WeTypeDictionaryPolicy.BASE, "123", "user.txt"))
        assertEquals(null, WeTypeDictionaryPolicy.safePath("${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v5/../v6", "123", "user.ldb"))
        assertEquals(null, WeTypeDictionaryPolicy.safePath("${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/notv5", "123", "user.ldb"))
    }
    @Test fun restoreBaseWhitelistAllowsOnlyDiscoveredDynamicBasesPlusKnownLegacyExternal() {
        val discovered = setOf("${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v8")
        val allowed = WeTypeDictionaryPolicy.discoveredOrKnownRestoreBases(discovered)
        assertTrue(WeTypeDictionaryPolicy.isKnownOrDiscoveredBase("${WeTypeDictionaryPolicy.DATA_DATA_USERDICT_ROOT}/v8", allowed))
        assertTrue(WeTypeDictionaryPolicy.isKnownOrDiscoveredBase(WeTypeDictionaryPolicy.BASE_LEGACY_EXTERNAL_CANONICAL, allowed))
        assertFalse(WeTypeDictionaryPolicy.isKnownOrDiscoveredBase("${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v9", allowed))
        assertFalse(WeTypeDictionaryPolicy.isKnownOrDiscoveredBase("/data/user/10/com.tencent.wetype/MicroMsg/wxime/common/userdict/v8", allowed))
    }
    @Test fun shellPathsAreQuotedAndNoGlobIsUsedForStrings() {
        val path = "/data/x/1/a';touch pwn;.ldb"
        val command = WeTypeDictionaryPolicy.stringsCommand(path)
        assertTrue(command.startsWith("toybox strings -- '"))
        assertTrue(command.contains("'\\''"))
        assertFalse(command.contains("*.ldb"))
    }
    @Test fun zipSlipAbsoluteBackslashAndUnexpectedFilesAreRejected() {
        listOf("../evil", "/absolute", "dirs/1/../../evil", "dirs\\1\\a.ldb", "dirs/abc/a.ldb", "dirs/1/a.txt").forEach {
            assertFalse(it, WeTypeDictionaryPolicy.validateZipEntry(it))
        }
        assertTrue(WeTypeDictionaryPolicy.validateZipEntry("manifest.json"))
        assertTrue(WeTypeDictionaryPolicy.validateZipEntry("dirs/123/user.ldb"))
    }
    @Test fun manifestSizeAndHashAreValidated() {
        val data = "dictionary".toByteArray()
        val manifest = JSONObject().put("schema", 1).put("package", WeTypeDictionaryPolicy.PACKAGE).put("files", JSONArray().put(
            JSONObject().put("directory", "123").put("name", "user.ldb").put("size", data.size)
                .put("sha256", WeTypeDictionaryRoot.sha256(data)).put("mtime", 0).put("mode", "600").put("uid", 1).put("gid", 1)
        ))
        val zip = ByteArrayOutputStream().also { output -> ZipOutputStream(output).use { z ->
            z.putNextEntry(ZipEntry("dirs/123/user.ldb")); z.write(data); z.closeEntry()
            z.putNextEntry(ZipEntry("manifest.json")); z.write(manifest.toString().toByteArray()); z.closeEntry()
        } }.toByteArray()
        assertEquals(WeTypeDictionaryPolicy.PACKAGE, WeTypeDictionaryRoot.validateBackup(zip).getString("package"))
        val bad = zip.clone(); bad[bad.size / 3] = (bad[bad.size / 3].toInt() xor 1).toByte()
        assertTrue(runCatching { WeTypeDictionaryRoot.validateBackup(bad) }.isFailure)
    }
    @Test fun oldBackupManifestsAreAcceptedAndCanonicalizedWhileMalformedBasesFailClosed() {
        val data = "dictionary".toByteArray()
        fun zipWithBase(base: String): ByteArray {
            val manifest = JSONObject().put("schema", 1).put("package", WeTypeDictionaryPolicy.PACKAGE).put("files", JSONArray().put(
                JSONObject().put("directory", "123").put("name", "user.ldb").put("base", base).put("size", data.size)
                    .put("sha256", WeTypeDictionaryRoot.sha256(data)).put("mtime", 0).put("mode", "600").put("uid", 1).put("gid", 1)
            ))
            return ByteArrayOutputStream().also { output -> ZipOutputStream(output).use { z ->
                z.putNextEntry(ZipEntry("dirs/123/user.ldb")); z.write(data); z.closeEntry()
                z.putNextEntry(ZipEntry("manifest.json")); z.write(manifest.toString().toByteArray()); z.closeEntry()
            } }.toByteArray()
        }
        val validated = WeTypeDictionaryRoot.validateBackup(zipWithBase("${WeTypeDictionaryPolicy.DATA_DATA_USERDICT_ROOT}/v9"))
        assertEquals("${WeTypeDictionaryPolicy.DATA_USER_0_USERDICT_ROOT}/v9", validated.getJSONArray("files").getJSONObject(0).getString("base"))
        assertTrue(runCatching { WeTypeDictionaryRoot.validateBackup(zipWithBase("/data/user/0/com.tencent.wetype/MicroMsg/wxime/common/userdict/v9/../v8")) }.isFailure)
        assertTrue(runCatching { WeTypeDictionaryRoot.validateBackup(zipWithBase("/data/user/10/com.tencent.wetype/MicroMsg/wxime/common/userdict/v9")) }.isFailure)
    }
    @Test fun permissionsAreGeneratedForExactQuotedPath() {
        val commands = WeTypeDictionaryPolicy.permissionCommands("/data/a b/user.ldb", 1001, 1002, "0640", 12_000)
        assertEquals("chown 1001:1002 -- '/data/a b/user.ldb'", commands[0])
        assertEquals("chmod 0640 -- '/data/a b/user.ldb'", commands[1])
        assertTrue(commands[2].contains("touch -m -d @12 -- '/data/a b/user.ldb'"))
    }
    @Test fun readableExtractionKeepsAllLanguagesPunctuationEmojiAndSupplementaryCharacters() {
        val utf8 = "中文词 English123 混合ABC，全角。 ASCII,! 😀 𠀀".toByteArray(Charsets.UTF_8)
        val texts = UnicodeDictionaryExtractor.extract(utf8).map { it.text }
        assertTrue(texts.any { it.contains("中文词") })
        assertTrue(texts.any { it.contains("English123") })
        assertTrue(texts.any { it.contains("，") && it.contains("。") })
        assertTrue(texts.any { it.contains("ASCII,!") })
        assertTrue(texts.any { it.contains("😀") && it.contains("𠀀") })
    }
    @Test fun utf16LittleAndBigEndianAndNulBoundariesAreExtracted() {
        val le = "中文，Emoji😀".toByteArray(Charsets.UTF_16LE)
        val be = "English。𠀀".toByteArray(Charsets.UTF_16BE)
        val bytes = le + byteArrayOf(0, 0, 1, 2, 3, 0) + be
        val candidates = UnicodeDictionaryExtractor.extract(bytes)
        assertTrue(candidates.any { it.encoding == "UTF-16LE" && it.text.contains("中文，Emoji😀") })
        assertTrue(candidates.any { it.encoding == "UTF-16BE" && it.text.contains("English。𠀀") })
    }
    @Test fun dedupUsesCompleteUnicodeStringAndDoesNotStripPunctuation() {
        val source = listOf(
            UnicodeDictionaryCandidate("hello", "UTF-8", "英文/拉丁"),
            UnicodeDictionaryCandidate("hello!", "UTF-8", "短语/其他"),
            UnicodeDictionaryCandidate("hello", "UTF-16LE", "英文/拉丁"),
            UnicodeDictionaryCandidate("你好，", "UTF-8", "中文/东亚"),
            UnicodeDictionaryCandidate("你好。", "UTF-8", "中文/东亚")
        )
        assertEquals(listOf("hello", "hello!", "你好，", "你好。"), UnicodeDictionaryExtractor.deduplicate(source).map { it.text })
    }
    @Test fun rawZipPayloadRemainsByteIdenticalIncludingInvalidUtf8AndNul() {
        val data = byteArrayOf(0, 1, 2, 0xFF.toByte(), 0xFE.toByte(), 0, 0x7F)
        val manifest = JSONObject().put("schema", 1).put("package", WeTypeDictionaryPolicy.PACKAGE).put("files", JSONArray().put(
            JSONObject().put("directory", "9").put("name", "raw.ldb").put("size", data.size)
                .put("sha256", WeTypeDictionaryRoot.sha256(data)).put("mtime", 0).put("mode", "600").put("uid", 1).put("gid", 1)
        ))
        val zip = ByteArrayOutputStream().also { output -> ZipOutputStream(output).use { z ->
            z.putNextEntry(ZipEntry("dirs/9/raw.ldb")); z.write(data); z.closeEntry()
            z.putNextEntry(ZipEntry("manifest.json")); z.write(manifest.toString().toByteArray()); z.closeEntry()
        } }.toByteArray()
        assertEquals(WeTypeDictionaryRoot.sha256(data), WeTypeDictionaryRoot.validateBackup(zip).getJSONArray("files").getJSONObject(0).getString("sha256"))
    }
}
