package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RenderingPerformanceContractsTest {
    private val appearance =
        File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt").readText()
    private val reload =
        File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
    private val mainHook =
        File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val splash =
        File("src/main/java/com/kevcore/wetyper/ui/splash/HyperOsFluidBackground.kt").readText()
    private val splashHost =
        File("src/main/java/com/kevcore/wetyper/ui/splash/WeTyperSplashHost.kt").readText()
    private val settings =
        File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val application =
        File("src/main/java/com/kevcore/wetyper/WeTyperApplication.kt").readText()
    private val manifest =
        File("src/main/AndroidManifest.xml").readText()
    private val styles =
        File("src/main/res/values/styles.xml").readText()

    @Test
    fun processReceiverAndHeartbeatHooksAreIdempotent() {
        assertTrue(reload.contains("@Synchronized\n    fun bindProcess("))
        assertTrue(reload.contains("registeredBindingKey == bindingKey"))
        assertTrue(reload.contains("registeredBindingKey = null"))
        assertFalse(reload.contains("registeredContext === appContext && receiver != null"))

        assertTrue(mainHook.contains("val attachToken = \"activationHeartbeat:Application.attach:"))
        assertTrue(mainHook.contains("val inputViewToken ="))
        assertTrue(mainHook.contains("if (installedHookTokens.add(attachToken))"))
        assertTrue(mainHook.contains("if (installedHookTokens.add(inputViewToken))"))
    }

    @Test
    fun blurOwnershipSuppressesTheHostPassAndReleasesNativeResources() {
        assertTrue(appearance.contains("\"setBackgroundBlurRadius\""))
        assertTrue(appearance.contains("param.args[0] = 0"))
        assertTrue(appearance.contains("ownedBlurDrawable: Drawable?"))
        assertTrue(appearance.contains("floatPopupOwnedBlurDrawable: Drawable?"))

        val releaseBlock = appearance
            .substringAfter("private fun releaseOwnedBackgroundDrawable(")
            .substringBefore("private fun createInternalBackgroundBlurDrawable(")
        assertTrue(releaseBlock.contains("\"setBlurRadius\""))
        assertTrue(releaseBlock.contains(".invoke(drawable, 0)"))
        assertTrue(releaseBlock.contains("drawable.callback = null"))
        assertTrue(releaseBlock.contains("backgroundDrawable?.callback = null"))
    }

    @Test
    fun geometryChangesDoNotRecreateGlassMaterial() {
        val signature = appearance
            .substringAfter("private data class WindowBackgroundSignature(")
            .substringBefore("\n    )")
        assertFalse(signature.contains("val top:"))
        assertFalse(signature.contains("val height:"))
        assertFalse(signature.contains("val decorWidth:"))
        assertTrue(signature.contains("val blurRadius: Int"))
        assertTrue(appearance.contains("floatPopupBackgroundSignature: WindowBackgroundSignature?"))

        val stableCarrierBranch = appearance
            .substringAfter("if (state.windowBackgroundSignature == signature")
            .substringBefore("carrier.visibility = View.VISIBLE")
        assertFalse(stableCarrierBranch.contains("invalidate()"))
        assertTrue(stableCarrierBranch.contains("return false"))
    }

    @Test
    fun backgroundSettleAndWallpaperLoadingStayBounded() {
        assertTrue(appearance.contains("if (changed) {\n                        scheduleBackgroundSettle("))
        assertTrue(appearance.contains("Executors.newSingleThreadExecutor"))
        assertTrue(appearance.contains("\"WeTyper-Wallpaper\""))
        assertTrue(appearance.contains("wallpaperLoadsInFlight.add(identity)"))
        assertTrue(appearance.contains("wallpaperDrawableStateCache[identity]"))
        assertTrue(appearance.contains("refreshVisibleWallpaperBackgrounds(target)"))
    }

    @Test
    fun splashUsesOneFrameClockAndShaderPipeline() {
        assertTrue(splash.contains("withFrameNanos"))
        assertTrue(splash.contains("RuntimeShader(HYPER_OS_FLUID_SHADER)"))
        assertTrue(splash.contains("Build.VERSION_CODES.TIRAMISU"))
        assertTrue(splash.contains("LegacyFluidLayer("))
        assertTrue(splash.contains("DrawModifierNode"))
        assertTrue(splash.contains("ModifierNodeElement<RuntimeFluidNode>"))
        assertTrue(splash.contains("invalidateDraw()"))
        assertTrue(splash.contains("while (isActive)"))
        assertTrue(splash.contains("val origin = withFrameNanos"))
        assertTrue(splash.contains("dynamicLayerDelayFrames: Int = 0"))
        assertTrue(splash.contains("repeat(delayFrames)"))
        assertTrue(splash.contains("fillAnimatedPoints("))
        assertTrue(splash.contains("fillInterpolatedColors("))
        assertTrue(splash.contains("setFloatUniform(\"uBound\", FULL_SCREEN_BOUND)"))
        assertTrue(splash.contains("setFloatUniform(\"uTranslateY\", 0f)"))
        assertTrue(splash.contains("CONTROL_POINT_COUNT = 6"))
        assertTrue(splash.contains("FloatArray(CONTROL_POINT_COUNT * 2)"))
        assertTrue(splash.contains("FloatArray(CONTROL_POINT_COUNT * 4)"))
        assertTrue(splash.contains("repeat(CONTROL_POINT_COUNT)"))
        assertTrue(splash.contains("uniform float3 uPoints[6]"))
        assertTrue(splash.contains("for (int i = 0; i < 6; ++i)"))
        assertTrue(splash.contains("float perlin(float2 position)"))
        assertTrue(splash.contains("float gradientNoise(float2 uv)"))
        assertFalse(splash.contains("rememberInfiniteTransition"))
        assertFalse(splash.contains("drawFlowRibbon"))
        assertFalse(splash.contains("dockTop"))
    }

    @Test
    fun splashTimingAndStartupWorkStayBounded() {
        assertTrue(splashHost.contains("MIN_EXIT_START_MILLIS = 1_350L"))
        assertTrue(splashHost.contains("MAX_EXIT_START_MILLIS = 2_400L"))
        assertTrue(splashHost.contains("EXIT_DURATION_MILLIS = 240"))
        assertTrue(splashHost.contains("BACKGROUND_BRIDGE_DURATION_MILLIS = 150"))
        assertTrue(splashHost.contains("CONTENT_COMPOSITION_DELAY_MILLIS = 16L"))
        assertTrue(splashHost.contains("ICON_INTERNAL_DELAY_MILLIS = 72L"))
        assertTrue(splashHost.contains("FLUID_LAYER_DELAY_FRAMES = 2"))
        assertTrue(splashHost.contains("contentReady: Boolean = true"))
        assertTrue(splashHost.contains("latestOnSplashFirstFrame.value()"))
        assertTrue(splashHost.contains("val protectedExitReady ="))
        assertTrue(splashHost.contains("exitProgress.animateTo("))
        assertTrue(splashHost.contains("easing = SplashExitEasing"))
        assertTrue(splashHost.contains("alpha = 1f - progress"))
        assertTrue(splashHost.contains("(iconTranslationY.value - 8f * progress).dp.toPx()"))
        assertTrue(splashHost.contains("alpha = 0.88f + 0.12f * progress"))
        assertTrue(splashHost.contains("val detailProgressProvider = remember(detailProgress)"))
        assertTrue(splashHost.contains("val currentProgress = progress()"))
        assertTrue(splashHost.contains("left = 324"))
        assertTrue(splashHost.contains("SplashArtworkRect"))
        assertTrue(splashHost.contains("motionSpeed = 1.15f"))
        assertTrue(splashHost.contains("playing = true"))
        assertTrue(splashHost.contains("val entranceProgress = remember { Animatable(0f) }"))
        assertTrue(splashHost.contains("entranceProgress.animateTo("))
        assertTrue(splashHost.contains("val iconAlpha = 0.78f +"))
        assertTrue(splashHost.contains("val iconScale = 0.985f +"))
        assertTrue(splashHost.contains("val iconTranslationY = 1.5f *"))
        assertFalse(splashHost.contains("coroutineScope"))
        assertFalse(splashHost.contains("launch {"))
        assertTrue(splashHost.contains("alpha = iconAlpha.value"))
        assertFalse(splashHost.contains("CompositingStrategy.Offscreen"))
        assertFalse(splashHost.contains("iconAlpha.value * (1f - progress)"))
        assertFalse(splashHost.contains("while (isActive)"))
        assertFalse(splashHost.contains("AnimatedVisibility("))

        val startup = settings.substring(settings.indexOf("override fun onCreate"), settings.indexOf("override fun onResume"))
        assertTrue(startup.indexOf("setContent {") < startup.indexOf("launchStartupPreparation()"))
        assertFalse(startup.contains("startupPrefs = readStartupPrefs()"))
        assertFalse(startup.contains("ensureDefaults(prefs)"))
        assertFalse(startup.contains("PersistentDebugLogger.configure("))
        assertFalse(startup.contains("ActivationService.syncActivationToHookConfig"))
        assertFalse(startup.contains("syncPersonalizationPrefs("))
        assertFalse(startup.contains("broadcastCurrentConfig(prefs)"))

        val preparation = settings
            .substringAfter("private fun launchStartupPreparation")
            .substringBefore("private fun launchDeferredStartup")
        assertTrue(preparation.contains("withContext(Dispatchers.IO)"))
        assertTrue(preparation.contains("ensureDefaults(prefs)"))
        assertTrue(preparation.contains("onSettingsPreferencesPrepared(preparedPrefs)"))
        assertFalse(preparation.contains("PersistentDebugLogger.configure("))

        assertTrue(styles.contains("windowSplashScreenAnimatedIcon\">@drawable/ic_splash_transparent"))
        assertTrue(manifest.indexOf("android:name=\".HldStartupTuningProvider\"") <
            manifest.indexOf("android:name=\"rikka.shizuku.ShizukuProvider\""))
        assertTrue(manifest.contains("android:initOrder=\"1000\""))
        assertTrue(application.contains("Thread({"))
        assertTrue(application.contains("\"WeTyper-Startup\""))
        assertTrue(application.contains("onSettingsSplashFirstFrame()"))
        assertTrue(application.contains("onSettingsPreferencesPrepared(preparedPrefs: SharedPreferences)"))
    }
}
