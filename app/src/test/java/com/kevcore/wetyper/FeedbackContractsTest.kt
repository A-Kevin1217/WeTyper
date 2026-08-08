package com.kevcore.wetyper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: FeedbackModelsTest.kt
class FeedbackModelsTest {
    @Test fun stableKeyIdsMapToIndependentSoundSlots() {
        assertEquals(KeyFeedbackSlot.NORMAL, KeyFeedbackSlot.classify("S2_key_a"))
        assertEquals(KeyFeedbackSlot.FUNCTION, KeyFeedbackSlot.classify("S2_key_shift"))
        assertEquals(KeyFeedbackSlot.SPACE, KeyFeedbackSlot.classify("space"))
        assertEquals(KeyFeedbackSlot.SEND, KeyFeedbackSlot.classify("send_enter"))
        assertEquals(KeyFeedbackSlot.DELETE, KeyFeedbackSlot.classify("backspace_delete"))
        assertEquals(5, KeyFeedbackSlot.values().map { it.enabledKey() }.distinct().size)
    }
    @Test fun hapticSlotKeysAndClassificationAreStable() {
        assertEquals(HapticFeedbackSlot.NORMAL, HapticFeedbackSlot.classify("S2_key_a"))
        assertEquals(HapticFeedbackSlot.SPACE, HapticFeedbackSlot.classify("space"))
        assertEquals(HapticFeedbackSlot.DELETE, HapticFeedbackSlot.classify("backspace_delete"))
        assertEquals(HapticFeedbackSlot.CONFIRM, HapticFeedbackSlot.classify("send_enter"))
        assertEquals(HapticFeedbackSlot.MODE_SWITCH, HapticFeedbackSlot.classify("symbol_switch"))
        assertEquals(HapticFeedbackSlot.PUNCTUATION, HapticFeedbackSlot.classify("comma"))
        assertEquals(false, HapticFeedbackSlot.CANDIDATE.defaultEnabled)
        assertEquals(7, HapticFeedbackSlot.values().map { it.enabledKey() }.distinct().size)
        assertEquals("haptic_slot_normal_down_type", HapticFeedbackSlot.NORMAL.typeKey(true))
        assertEquals("haptic_slot_candidate_up_system_style", HapticFeedbackSlot.CANDIDATE.systemStyleKey(false))
        assertEquals(HapticFeedbackType.WAVEFORM, HapticFeedbackType.normalize("waveform"))
        assertEquals(HapticFeedbackType.OFF, HapticFeedbackType.normalize("unknown"))
    }
    @Test fun hapticSlotsAreReachableMutuallyExclusiveAndMigrationKeepsLegacySources() {
        val examples = mapOf(
            HapticFeedbackSlot.NORMAL to "S2_key_a",
            HapticFeedbackSlot.SPACE to "space",
            HapticFeedbackSlot.DELETE to "backspace_delete",
            HapticFeedbackSlot.CONFIRM to "send_enter",
            HapticFeedbackSlot.MODE_SWITCH to "language_switch",
            HapticFeedbackSlot.PUNCTUATION to "period"
        )
        assertEquals(examples.keys, examples.values.map(HapticFeedbackSlot::classify).toSet())
        assertEquals("normal", HapticSlotMigrationPolicy.legacySourceId(HapticFeedbackSlot.SPACE))
        assertEquals("function", HapticSlotMigrationPolicy.legacySourceId(HapticFeedbackSlot.DELETE))
        assertEquals("toolbar", HapticSlotMigrationPolicy.legacySourceId(HapticFeedbackSlot.CANDIDATE))
    }
    @Test fun settingsMigrationCopiesOldValuesWithoutRemovingLegacyKeys() {
        val source = java.io.File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val migration = source.substring(
            source.indexOf("private fun migrateLegacyHapticSlots("),
            source.indexOf("private fun migrateActionDefaults(")
        )
        assertTrue(migration.contains("HapticSlotMigrationPolicy.legacySourceId(slot)"))
        assertTrue(migration.contains("prefs.contains(newKey) || !prefs.contains(oldKey)"))
        assertFalse(migration.contains("remove(oldKey)"))
    }
    @Test fun hapticCurveIsSanitizedAndConvertedToWaveform() {
        assertEquals("0:0,18:190,42:96", FeedbackCurvePolicy.sanitize("42:96,0:0,18:190"))
        assertTrue(FeedbackCurvePolicy.timings("0:0,18:190,42:96").contentEquals(longArrayOf(1, 18, 24)))
        assertTrue(FeedbackCurvePolicy.amplitudes("0:0,18:190,42:96").contentEquals(intArrayOf(0, 190, 96)))
        assertEquals(4, FeedbackCurvePolicy.editorPoints(FeedbackCurvePolicy.DEFAULT_CURVE).size)
        assertEquals(38, FeedbackCurvePolicy.totalDuration(FeedbackCurvePolicy.DEFAULT_CURVE))
        assertEquals(220, FeedbackCurvePolicy.peakAmplitude(FeedbackCurvePolicy.DEFAULT_CURVE))
        assertEquals(76, FeedbackCurvePolicy.totalDuration(FeedbackCurvePolicy.withTotalDuration(FeedbackCurvePolicy.DEFAULT_CURVE, 76)))
        assertEquals(240, FeedbackCurvePolicy.peakAmplitude(FeedbackCurvePolicy.withPeakAmplitude(FeedbackCurvePolicy.DEFAULT_CURVE, 240)))
    }
    @Test fun malformedCurvesFallBackToDefaultAndEditorInsertionIsBounded() {
        assertEquals(FeedbackCurvePolicy.DEFAULT_CURVE, FeedbackCurvePolicy.sanitize("bad,input"))
        val inserted = FeedbackCurvePolicy.insertPoint(FeedbackCurvePolicy.DEFAULT_CURVE, 10, 123)
        assertTrue(FeedbackCurvePolicy.points(inserted).any { it.first == 10 && it.second == 123 })
        assertFalse(FeedbackCurvePolicy.points(inserted).zipWithNext().any { it.first.first > it.second.first })
    }
    @Test fun namedCustomPresetsAreSeparateAndSupportFullLifecycle() {
        val added = NamedHapticPresetPolicy.add(emptyList(), "我的轻触", "0:0,12:180,30:0")!!
        assertEquals("我的轻触", added.single().name)
        assertEquals(null, NamedHapticPresetPolicy.add(added, "我的轻触", FeedbackCurvePolicy.DEFAULT_CURVE))
        val renamed = NamedHapticPresetPolicy.rename(added, "我的轻触", "办公")!!
        val overwritten = NamedHapticPresetPolicy.overwrite(renamed, "办公", FeedbackCurvePolicy.DEFAULT_CURVE)!!
        assertEquals(FeedbackCurvePolicy.DEFAULT_CURVE, overwritten.single().curve)
        assertEquals(overwritten, NamedHapticPresetPolicy.decode(NamedHapticPresetPolicy.encode(overwritten)))
        assertTrue(NamedHapticPresetPolicy.delete(overwritten, "办公").isEmpty())
        assertEquals(4, FeedbackCurvePolicy.PRESETS.size)
    }
}

// Source: FeedbackSafetyPolicyTest.kt
class FeedbackSafetyPolicyTest {
    @Test fun acceptsSmallSupportedRegularAudio() {
        assertTrue(FeedbackSafetyPolicy.isSafeAudioFile("key.ogg", 64_000, readable = true, regularFile = true))
    }
    @Test fun rejectsEmptyDamagedOversizedUnreadableAndUnsupportedFiles() {
        assertFalse(FeedbackSafetyPolicy.isSafeAudioFile("key.ogg", 0, true, true))
        assertFalse(FeedbackSafetyPolicy.isSafeAudioFile("key.ogg", FeedbackSafetyPolicy.MAX_CUSTOM_SOUND_BYTES + 1, true, true))
        assertFalse(FeedbackSafetyPolicy.isSafeAudioFile("key.ogg", 10, false, true))
        assertFalse(FeedbackSafetyPolicy.isSafeAudioFile("key.ogg", 10, true, false))
        assertFalse(FeedbackSafetyPolicy.isSafeAudioFile("key.exe", 10, true, true))
    }
    @Test fun rapidKeyFeedbackIsBoundedWithoutBreakingClockRollback() {
        assertTrue(FeedbackSafetyPolicy.shouldThrottle(1_007, 1_000))
        assertFalse(FeedbackSafetyPolicy.shouldThrottle(1_008, 1_000))
        assertFalse(FeedbackSafetyPolicy.shouldThrottle(999, 1_000))
        assertFalse(FeedbackSafetyPolicy.shouldThrottle(1_000, 0))
    }
    @Test fun soundPoolConcurrencyStaysSmall() {
        assertTrue(FeedbackSafetyPolicy.MAX_SOUND_STREAMS in 1..4)
    }
}
