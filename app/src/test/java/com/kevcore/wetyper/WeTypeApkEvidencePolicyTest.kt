package com.kevcore.wetyper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class WeTypeApkEvidencePolicyTest {
    private val sampleDir = File("/private/tmp/wetyper_versions")
    private val samples = WeTypeApkEvidencePolicy.sampleApkNames.map { File(sampleDir, it) }

    @Test
    fun evidencePolicyKeepsObfuscatedMembersAsLastFallback() {
        assertEquals(4, WeTypeApkEvidencePolicy.sampleApkNames.size)
        assertTrue(WeTypeApkEvidencePolicy.requiredLayers.contains(WeTypeApkEvidencePolicy.EvidenceLayer.ResourceName))
        assertTrue(WeTypeApkEvidencePolicy.requiredLayers.contains(WeTypeApkEvidencePolicy.EvidenceLayer.DexString))
        assertTrue(WeTypeApkEvidencePolicy.requiredLayers.contains(WeTypeApkEvidencePolicy.EvidenceLayer.KeyboardJsonAsset))
        assertTrue(WeTypeApkEvidencePolicy.requiredLayers.contains(WeTypeApkEvidencePolicy.EvidenceLayer.ViewTreeId))
        assertTrue(WeTypeApkEvidencePolicy.requiredLayers.contains(WeTypeApkEvidencePolicy.EvidenceLayer.DrawSignature))
        assertFalse(WeTypeApkEvidencePolicy.requiredLayers.contains(WeTypeApkEvidencePolicy.EvidenceLayer.ObfuscatedMemberFallback))
        assertTrue(WeTypeApkEvidencePolicy.isObfuscatedMemberFallbackLast())
        assertEquals(setOf("d", "e", "R", "v"), WeTypeApkEvidencePolicy.obfuscatedMemberFallbacks)
    }

    @Test
    fun semanticIdsKeepT9SymbolRailSeparateFromStrokeSymbolKey() {
        assertTrue(WeTypeApkEvidencePolicy.semanticViewIds.contains("S1_recycleview"))
        assertTrue(WeTypeApkEvidencePolicy.semanticViewIds.contains("S7_key_symbol"))
        assertTrue(WeTypeApkEvidencePolicy.semanticRoleAliases["t9SymbolRail"].orEmpty().contains("S1_recycleview"))
        assertTrue(WeTypeApkEvidencePolicy.semanticRoleAliases["ordinaryT9SevenKey"].orEmpty().contains("S1_key_7"))
        assertTrue(WeTypeApkEvidencePolicy.semanticRoleAliases["strokeSymbolRail"].orEmpty().contains("S7_recycleview"))
        assertTrue(WeTypeApkEvidencePolicy.semanticRoleAliases["strokeSymbolSemanticKey"].orEmpty().contains("S7_key_7"))
        assertFalse(WeTypeApkEvidencePolicy.semanticRoleAliases["t9SymbolRail"].orEmpty().contains("S7_key_symbol"))
        assertFalse(WeTypeApkEvidencePolicy.semanticRoleAliases["ordinaryT9SevenKey"].orEmpty().contains("S1_recycleview"))
    }

    @Test
    fun localWechatImeSamplesExposeResourceDexJsonCandidateAndFeedbackSignals() {
        assumeTrue(samples.all(File::isFile))

        samples.forEach { apk ->
            ZipFile(apk).use { zip ->
                val entries = zip.entries().asSequence().map { it.name }.toSet()

                assertTrue("${apk.name} missing resources.arsc", "resources.arsc" in entries)
                assertTrue("${apk.name} missing dex", entries.any { it.matches(Regex("classes\\d*\\.dex")) })
                WeTypeApkEvidencePolicy.keyboardJsonAssets.forEach { asset ->
                    assertTrue("${apk.name} missing $asset", asset in entries)
                }
                WeTypeApkEvidencePolicy.feedbackSoundAssets.forEach { asset ->
                    assertTrue("${apk.name} missing $asset", asset in entries)
                }
                WeTypeApkEvidencePolicy.semanticResourceBasenames.forEach { basename ->
                    assertTrue(
                        "${apk.name} missing semantic resource basename $basename",
                        entries.any { WeTypeApkEvidencePolicy.isSemanticResourceBasename(it) && it.substringAfterLast('/').substringBeforeLast('.') == basename }
                    )
                }
                assertTrue(
                    "${apk.name} missing candidate resources",
                    entries.any(WeTypeApkEvidencePolicy::isCandidateResourceName)
                )

                WeTypeApkEvidencePolicy.keyboardJsonSignals.forEach { (asset, signals) ->
                    val text = zip.readEntryText(asset)
                    signals.forEach { signal ->
                        assertTrue("${apk.name} $asset missing $signal", text.contains(signal))
                    }
                }

                val dexSignals = collectDexSignals(
                    zip = zip,
                    signals = WeTypeApkEvidencePolicy.dexCandidateSignals + WeTypeApkEvidencePolicy.dexKeyboardSignals
                )
                assertTrue(
                    "${apk.name} missing DEX candidate signals",
                    WeTypeApkEvidencePolicy.dexCandidateSignals.any(dexSignals::contains)
                )
                assertTrue(
                    "${apk.name} missing DEX keyboard signals",
                    WeTypeApkEvidencePolicy.dexKeyboardSignals.any(dexSignals::contains)
                )
            }
        }
    }

    private fun ZipFile.readEntryText(name: String): String =
        getInputStream(getEntry(name)).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun collectDexSignals(zip: ZipFile, signals: Set<String>): Set<String> {
        val remaining = signals.toMutableSet()
        val found = linkedSetOf<String>()
        zip.entries().asSequence()
            .filter { it.name.matches(Regex("classes\\d*\\.dex")) }
            .forEach { entry ->
                if (remaining.isEmpty()) return found
                zip.getInputStream(entry).buffered().use { input ->
                    val buffer = ByteArray(128 * 1024)
                    var tail = ""
                    while (remaining.isNotEmpty()) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        val text = tail + String(buffer, 0, read, Charsets.ISO_8859_1)
                        remaining.toList().forEach { signal ->
                            if (text.contains(signal)) {
                                found += signal
                                remaining -= signal
                            }
                        }
                        tail = text.takeLast(128)
                    }
                }
            }
        return found
    }
}
