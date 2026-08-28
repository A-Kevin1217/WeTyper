package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconThemeResourceContractTest {
    private val resRoot = File("src/main/res")

    @Test
    fun appAndStartupIconsHaveLightAndDarkThemeVariants() {
        val lightIcon = File(resRoot, "drawable/icon.png")
        val darkIcon = File(resRoot, "drawable-night/icon.png")
        val lightStartupIcon = File(resRoot, "drawable/startup_icon_full.png")
        val darkStartupIcon = File(resRoot, "drawable-night/startup_icon_full.png")

        listOf(lightIcon, darkIcon, lightStartupIcon, darkStartupIcon).forEach { asset ->
            assertTrue("${asset.path} must exist", asset.isFile)
            assertTrue("${asset.path} must not be empty", asset.length() > 0L)
        }
        assertFalse("light and dark app icons must remain distinct", lightIcon.readBytes().contentEquals(darkIcon.readBytes()))
        assertFalse(
            "light and dark startup icons must remain distinct",
            lightStartupIcon.readBytes().contentEquals(darkStartupIcon.readBytes())
        )
    }

    @Test
    fun everySoftwareIconEntryUsesTheThemeAwareResourceNames() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val splash = File("src/main/java/com/kevcore/wetyper/ui/splash/WeTyperSplashHost.kt").readText()

        assertEquals(4, Regex("android:icon=\"@drawable/icon\"").findAll(manifest).count())
        assertTrue(settings.contains("painterResource(R.drawable.icon)"))
        assertTrue(splash.contains("painterResource(R.drawable.startup_icon_full)"))
    }
}
