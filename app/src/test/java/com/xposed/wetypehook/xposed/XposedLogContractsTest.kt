package com.xposed.wetypehook.xposed

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XposedLogContractsTest {
    @Test fun persistentDebugLogKeepsActionableFailures() {
        assertTrue(Log.shouldPersist("ERROR", "anything", null))
        assertTrue(Log.shouldPersist("INFO", "Diagnostic: hook failed class=TARGET", null))
        assertTrue(Log.shouldPersist("INFO", "Diagnostic: descriptor not found", null))
        assertTrue(Log.shouldPersist("INFO", "Diagnostic: runtime exception", null))
        assertTrue(Log.shouldPersist("INFO", "Diagnostic: ordinary", IllegalStateException("boom")))
    }

    @Test fun persistentDebugLogSkipsLowValueNoise() {
        assertFalse(Log.shouldPersist("INFO", "Diagnostic: scrollY=42 offset=3", null))
        assertFalse(Log.shouldPersist("INFO", "Success: Hook WeType home module settings entry", null))
        assertTrue(Log.shouldPersist("INFO", "Panel restored by owner lease", null))
    }

    @Test fun actionRuntimeLoggerUsesSharedPersistentFilter() {
        val source = File("src/main/java/com/kmodules/wxswipe/ActionRuntimeLogger.java").readText()
        assertTrue(source.contains("com.xposed.wetypehook.xposed.Log.shouldPersist"))
        assertFalse(source.contains("PersistentDebugLogger.append(\"INFO\", TAG, message)"))
    }
}
