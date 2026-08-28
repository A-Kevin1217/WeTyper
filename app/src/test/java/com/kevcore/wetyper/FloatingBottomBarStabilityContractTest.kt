package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingBottomBarStabilityContractTest {
    private fun source(path: String): String = File(path).readText()

    @Test
    fun rebuiltBarDropsTheLegacyAnimationAndDuplicateContentStack() {
        val bar = source("src/main/java/dev/ujhhgtg/wekit/ui/content/FloatingBottomBar.kt")
        val tabLoop = bar.indexOf("items.forEachIndexed")

        assertFalse(bar.contains("DampedDragAnimation"))
        assertFalse(bar.contains("LiquidCapsuleAnimation"))
        assertFalse(bar.contains("InteractiveHighlight"))
        assertFalse(bar.contains("innerShadow"))
        assertFalse(bar.contains("clearAndSetSemantics"))
        assertFalse(bar.contains("requiredWidth("))
        assertTrue(tabLoop >= 0)
        assertTrue(tabLoop == bar.lastIndexOf("items.forEachIndexed"))
        assertTrue(bar.contains("iconContent(item, index, selected)"))
        assertTrue(bar.contains("labelContent(item, index, selected)"))
    }

    @Test
    fun liquidBarKeepsAcyclicHazeAndComposeMaterialPipeline() {
        val bar = source("src/main/java/dev/ujhhgtg/wekit/ui/content/FloatingBottomBar.kt")

        assertTrue(bar.contains("val isLiquidGlassMode = mode == FloatingBottomBarMode.LiquidGlass"))
        assertTrue(bar.contains("val liquidHazeActive = isLiquidGlassMode && !isGlassTransparent && hazeState != null"))
        assertTrue(bar.contains("HazeStyle("))
        assertTrue(bar.contains(".hazeEffect("))
        assertTrue(bar.contains("state = requireNotNull(hazeState)"))
        assertTrue(bar.indexOf(".hazeEffect(") == bar.lastIndexOf(".hazeEffect("))
        assertFalse(bar.contains("tabsBackdrop"))
        assertFalse(bar.contains("tabs_backdrop_capture"))
        assertFalse(bar.contains(".layerBackdrop("))
        assertFalse(bar.contains(".drawBackdrop("))
        assertFalse(bar.contains("sampledBackdrop"))
        assertFalse(bar.contains("rememberSafeLayerBackdrop("))
        assertFalse(bar.contains("rememberCircuitBreakingBackdrop("))
        assertTrue(bar.contains("val surfaceSheen = Brush.linearGradient("))
        assertTrue(bar.contains("val panelEdge = Brush.linearGradient("))
        assertTrue(bar.contains("val indicatorLight = Brush.linearGradient("))
        assertTrue(bar.contains("val indicatorEdge = Brush.linearGradient("))
        assertTrue(bar.contains(".clip(panelShape)"))
        assertFalse(bar.contains("vibrancy()"))
        assertFalse(bar.contains("lens("))
    }

    @Test
    fun rebuiltBarKeepsCompactGeometryAndCompleteInteractionContracts() {
        val bar = source("src/main/java/dev/ujhhgtg/wekit/ui/content/FloatingBottomBar.kt")

        assertTrue(bar.contains(".height(58.dp)"))
        assertTrue(bar.contains(".height(46.dp)"))
        assertTrue(bar.contains("val indicatorWidth = (tabWidthDp - 4.dp).coerceAtLeast(44.dp)"))
        assertFalse(bar.contains(".height(64.dp)"))
        assertFalse(bar.contains(".height(56.dp)"))
        assertTrue(bar.contains("detectHorizontalDragGestures("))
        assertTrue(bar.contains("onDragCancel = {"))
        assertTrue(bar.contains("currentIndex = dragStartIndex"))
        assertTrue(bar.contains("elasticIndicatorPosition("))
        assertTrue(bar.contains("val direction = if (isLtr) 1f else -1f"))
        assertTrue(bar.contains("val physicalPosition = if (isLtr) logicalPosition else -logicalPosition"))
        assertTrue(bar.contains("onSelectedTabTapUpdated?.invoke(safeIndex)"))
        assertTrue(bar.contains("onTabLongPressUpdated?.invoke(index)"))
        assertTrue(bar.contains(".combinedClickable("))
        assertTrue(bar.contains(".onKeyEvent { event ->"))
        assertTrue(bar.contains("event.key == Key.Spacebar"))
        assertTrue(bar.contains(".semantics(mergeDescendants = true)"))
        assertTrue(bar.contains("this.selected = selected"))
        assertTrue(bar.contains("role = Role.Tab"))
        assertTrue(bar.contains("collectIsPressedAsState()"))
    }

    @Test
    fun allLiquidGlassControlsReachTheRenderer() {
        val host = source("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val policy = source("src/main/java/com/kevcore/wetyper/FloatingBottomBarGlassPolicy.kt")
        val bar = source("src/main/java/dev/ujhhgtg/wekit/ui/content/FloatingBottomBar.kt")

        listOf(
            "liquidGlassBlurRadius" to "blurRadiusDp",
            "liquidGlassTintAlpha" to "tintAlpha",
            "liquidGlassHighlightAlpha" to "highlightAlpha",
            "liquidGlassEdgeAlpha" to "edgeAlpha",
            "liquidGlassShadowAlpha" to "shadowAlpha",
            "liquidGlassColorBlendAlpha" to "colorBlendAlpha",
            "liquidGlassIndicatorAlpha" to "indicatorAlpha",
            "liquidGlassIndicatorSoftness" to "indicatorSoftnessAlpha",
            "liquidGlassRefraction" to "refractionFactor",
            "liquidGlassCapsuleStretchScaleX" to "capsuleStretchScaleX",
            "liquidGlassCapsulePressedScaleY" to "capsulePressedScaleY",
            "liquidGlassHighlightFollow" to "highlightFollowFactor",
            "liquidGlassPanelElasticity" to "panelElasticityFactor",
            "liquidGlassResponseStiffness" to "responseStiffness",
            "liquidGlassDampingRatio" to "dampingRatio"
        ).forEach { (barParameter, policyFunction) ->
            assertTrue(
                "$barParameter must be exposed by the bar",
                bar.contains("$barParameter:")
            )
            assertTrue(
                "$barParameter must be connected by SettingsActivity",
                host.contains("$barParameter =")
            )
            assertTrue(
                "$policyFunction must be supplied by the settings policy",
                policy.contains("fun $policyFunction(")
            )
        }
        assertTrue(policy.contains("data class Params("))
        assertTrue(host.contains("FloatingBottomBarGlassControls("))
    }

    @Test
    fun optionalAgslEffectsKeepTheReferenceFallbackAndInteractionContract() {
        val lens = source("src/main/java/dev/ujhhgtg/wekit/ui/content/liquid/Lens.kt")
        val runtime = source(
            "src/main/java/dev/ujhhgtg/wekit/ui/content/liquid/LiquidShaderRuntime.kt"
        )
        val highlight = source(
            "src/main/java/dev/ujhhgtg/wekit/ui/content/animation/InteractiveHighlight.kt"
        )

        assertTrue(runtime.contains("private val disabled = AtomicBoolean(false)"))
        assertTrue(runtime.contains("Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU"))
        assertTrue(runtime.contains("disabled.compareAndSet(false, true)"))
        assertTrue(runtime.contains("sampled blur fallback remains active"))
        assertTrue(lens.contains("LiquidShaderRuntime.run(\"lens_support_check\")"))
        assertTrue(lens.contains("LiquidShaderRuntime.run(\"lens_effect\")"))
        assertTrue(lens.contains("WeTyperLiquidGlassLens\""))
        assertTrue(lens.contains("WeTyperLiquidGlassLensDispersion\""))
        assertFalse(lens.contains("AtomicBoolean(false)"))
        assertTrue(highlight.contains("val intensity: Float = 1f"))
        assertTrue(highlight.contains("directPosition by mutableStateOf"))
        assertTrue(highlight.contains("isInteracting by mutableStateOf"))
        assertTrue(highlight.contains("motionJob: Job?"))
        assertTrue(highlight.contains("CoroutineStart.UNDISPATCHED"))
        assertTrue(highlight.contains("if (isInteracting) directPosition else positionAnimation.value"))
        assertTrue(highlight.contains("directPosition = change.position"))
        assertFalse(highlight.contains("launch { positionAnimation.snapTo(change.position) }"))
    }

    @Test
    fun liquidHazePipelineHasStableFallbackAndNoRenderNodeConsumer() {
        val bar = source("src/main/java/dev/ujhhgtg/wekit/ui/content/FloatingBottomBar.kt")

        assertTrue(bar.contains("val isLiquidGlassMode = mode == FloatingBottomBarMode.LiquidGlass"))
        assertTrue(bar.contains("liquidHazeActive -> Modifier.hazeEffect("))
        assertTrue(bar.contains("isLiquidGlassMode -> Modifier.background(containerColor, panelShape)"))
        assertTrue(bar.contains("fallbackTint = HazeTint("))
        assertTrue(bar.contains("state = requireNotNull(hazeState)"))
        assertTrue(bar.indexOf(".hazeEffect(") == bar.lastIndexOf(".hazeEffect("))
        assertFalse(bar.contains("rememberSafeLayerBackdrop("))
        assertFalse(bar.contains(".layerBackdrop("))
        assertFalse(bar.contains(".drawBackdrop("))
        assertFalse(bar.contains("LayerBackdrop"))
        assertFalse(bar.contains("Backdrop"))
        assertFalse(bar.contains("LiquidShaderRuntime"))
        assertFalse(bar.contains("liquidBackdropFailed"))
        assertFalse(bar.contains("liquidBackdropSupported"))
    }

    @Test
    fun settingsHostKeepsHazeSourceAndLiquidConsumerOnSeparateLayers() {
        val host = source("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val screenStart = host.indexOf("private fun WeTyperSettingsScreen(")
        val screenEnd = host.indexOf("private fun FloatingSettingsBottomBar(", screenStart)
        val screen = host.substring(screenStart, screenEnd)
        val hazeStart = screen.indexOf(".hazeSource(state = hazeState, zIndex = 0f)")
        val contentStart = screen.indexOf("backgroundContent()", hazeStart)
        val barStart = screen.indexOf("\n        FloatingSettingsBottomBar(", contentStart)

        assertTrue(hazeStart >= 0)
        assertTrue(contentStart > hazeStart)
        assertTrue(barStart > contentStart)
        val rendererStart = host.indexOf("private fun FloatingSettingsBottomBar(", screenEnd)
        val rendererEnd = host.indexOf("private fun LiquidGlassSettingsBottomBar(", rendererStart)
        val renderer = host.substring(rendererStart, rendererEnd)
        assertTrue(renderer.contains("val hazeState = LocalSettingsHazeState.current"))
        assertTrue(renderer.contains("hazeState = hazeState"))
        assertFalse(screen.contains(".layerBackdrop("))
        assertFalse(screen.contains(".drawBackdrop("))
        assertFalse(screen.contains("rememberSafeLayerBackdrop("))
        assertFalse(screen.contains("backdrop = backdrop"))
        assertFalse(screen.contains("backdropSourceModifier"))
    }

    @Test
    fun settingsHostRoutesLiquidGlassToHazeWithoutApiGating() {
        val host = source("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val barStart = host.indexOf("private fun FloatingSettingsBottomBar(")
        val barEnd = host.indexOf("private fun LiquidGlassSettingsBottomBar(", barStart)
        val bar = host.substring(barStart, barEnd)

        assertTrue(bar.contains("val hazeState = LocalSettingsHazeState.current"))
        assertTrue(bar.contains("val hasHazeSource = hazeState != null"))
        assertTrue(bar.contains("if (hasHazeSource) \"liquid_haze\" else \"liquid_haze_fallback\""))
        assertTrue(bar.contains("safeEffect == SETTINGS_BOTTOM_BAR_LIQUID_GLASS"))
        assertTrue(bar.contains("LiquidGlassSettingsBottomBar("))
        assertTrue(bar.contains("hazeState = hazeState"))
        assertFalse(bar.contains("Build.VERSION.SDK_INT <"))
        assertFalse(bar.contains("Build.VERSION.SDK_INT >="))
        assertFalse(bar.contains("hasBackdrop"))
        assertFalse(bar.contains("backdrop"))
        assertFalse(bar.contains("legacy_fallback_api"))
    }

    @Test
    fun dependencyAndInnerShadowLifecycleFailuresTripTheSharedCircuitBreaker() {
        val build = source("build.gradle")
        val patcher = source("../scripts/PatchMiuixBlurAar.java")
        val runtime = source(
            "src/main/java/dev/ujhhgtg/wekit/ui/content/liquid/LiquidShaderRuntime.kt"
        )
        val innerShadow = source(
            "src/main/java/dev/ujhhgtg/wekit/ui/content/liquid/InnerShadow.kt"
        )
        val patchedAar = File("libs/miuix-blur-android-0.9.3-wetyper.aar")

        assertTrue(patchedAar.isFile)
        assertTrue(build.contains("implementation files(\"libs/miuix-blur-android-0.9.3-wetyper.aar\")"))
        assertFalse(build.contains("implementation \"top.yukonga.miuix.kmp:miuix-blur-android:"))
        listOf(
            "draw(Landroidx/compose/ui/graphics/drawscope/ContentDrawScope;)V",
            "onGloballyPositioned(Landroidx/compose/ui/layout/LayoutCoordinates;)V",
            "onObservedReadsChanged()V",
            "onAttach()V",
            "observeEffects()V",
            "updateEffects()V",
            "releaseGraphicsLayers()V",
            "onDetach()V"
        ).forEach { method -> assertTrue("missing draw-node guard for $method", patcher.contains(method)) }
        assertTrue(patcher.contains("LayerBackdropNode.class"))
        assertTrue(patcher.contains("\"layer_backdrop_draw\""))
        assertTrue(patcher.contains("\"layer_backdrop_coordinates\""))
        assertTrue(patcher.contains("\"layer_backdrop_detach\""))
        assertTrue(patcher.contains("disableBackdropFromDependency"))
        assertTrue(patcher.contains("java/lang/Throwable"))
        assertTrue(patcher.contains("classOwner, \"enabled\", \"Z\""))

        assertTrue(runtime.contains("private val backdropAvailable = MutableStateFlow(true)"))
        assertTrue(runtime.contains("fun rememberBackdropAvailability(): State<Boolean>"))
        assertTrue(runtime.contains("@JvmStatic\n    fun disableBackdropFromDependency"))
        assertTrue(runtime.contains("backdropAvailable.value = false"))
        val guard = source(
            "src/main/java/dev/ujhhgtg/wekit/ui/content/liquid/LiquidBackdropGuard.kt"
        )
        assertTrue(guard.contains("internal fun rememberSafeLayerBackdrop(stage: String): LayerBackdrop?"))
        assertTrue(guard.contains("return rememberLayerBackdrop {"))
        assertTrue(guard.contains("try {\n            drawContent()"))
        assertFalse(guard.contains("rememberGraphicsLayer()"))
        assertFalse(guard.contains("LiquidLayerBackdropFactory"))
        assertFalse(guard.contains("LocalGraphicsContext"))
        assertFalse(guard.contains("createGraphicsLayer()"))
        assertFalse(guard.contains("releaseGraphicsLayer("))
        assertFalse(guard.contains("DisposableEffect"))
        assertTrue(guard.contains("LiquidShaderRuntime.disableBackdrop(stage, throwable)"))
        assertTrue(innerShadow.contains("override fun onAttach() {\n        if (!LiquidShaderRuntime.isBackdropAvailable()) return"))
        assertTrue(innerShadow.contains("\"inner_shadow_attach\""))
        assertTrue(innerShadow.contains("\"inner_shadow_detach\""))
        assertTrue(innerShadow.contains("\"inner_shadow_draw\""))
        assertTrue(innerShadow.contains("var createdLayer: GraphicsLayer? = null"))
        assertTrue(innerShadow.contains("createdLayer = requireGraphicsContext().createGraphicsLayer()"))
        assertTrue(innerShadow.contains("createdLayer?.let { layer ->"))
    }

    @Test
    fun settingsHostKeepsLiquidBarMountedWhilePageContentScrolls() {
        val host = source("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")

        assertTrue(host.contains("visible = !showAboutDetailsPage"))
        assertFalse(host.contains("val bottomBarVisible by remember(listState)"))
        assertFalse(host.contains("visible = bottomBarVisible && !showAboutDetailsPage"))
        assertFalse(host.contains("label = \"settings-bottom-bar-visibility\""))
    }

    @Test
    fun settingsHostUsesTheReferenceComponentForLiquidGlassOnly() {
        val host = source("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val functionStart = host.indexOf("private fun LiquidGlassSettingsBottomBar(")
        val functionEnd = host.indexOf("private fun LegacyFloatingSettingsBottomBar(", functionStart)
        val liquidHost = host.substring(functionStart, functionEnd)

        assertTrue(liquidHost.contains("FloatingBottomBar("))
        assertTrue(liquidHost.contains("selectedIndex = { selectedIndex.coerceIn"))
        assertTrue(liquidHost.contains("onSelected = { index ->"))
        assertTrue(liquidHost.contains("onSelect(index.coerceIn(0, labels.lastIndex))"))
        assertTrue(liquidHost.contains("hazeState: HazeState?"))
        assertTrue(liquidHost.contains("hazeState = hazeState"))
        assertTrue(liquidHost.contains("items = labels"))
        assertTrue(liquidHost.contains("iconContent = { label, index, selected ->"))
        assertTrue(liquidHost.contains("labelContent = { label, _, selected ->"))
        assertTrue(liquidHost.contains("val haptic = LocalHapticFeedback.current"))
        assertTrue(liquidHost.contains("haptic.performHapticFeedback(ComposeHapticFeedbackType.ContextClick)"))
        val bar = source("src/main/java/dev/ujhhgtg/wekit/ui/content/FloatingBottomBar.kt")
        assertTrue(bar.contains(".defaultMinSize(minWidth = 68.dp)"))
        assertTrue(bar.contains("var currentIndex by remember(tabsCount)"))
        assertTrue(bar.contains("targetPosition = safeIndex.toFloat()"))
        assertTrue(bar.contains("dragRawPosition.roundToInt().fastCoerceIn(0, lastIndex)"))
        assertFalse(liquidHost.contains("backdrop"))
        assertFalse(liquidHost.contains("hazeEffect"))
    }

    @Test
    fun settingsHostConsumesTouchesOnTheFloatingBarSurface() {
        val host = source("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val callStart = host.indexOf("\n        FloatingSettingsBottomBar(")
        val callEnd = host.indexOf("\n        }\n        if (showAboutDetailsPage)", callStart)
        val callSite = host.substring(callStart, callEnd)

        assertTrue(callSite.contains(".align(Alignment.BottomCenter)"))
        assertTrue(callSite.contains("interactionSource = remember { MutableInteractionSource() }"))
        assertTrue(callSite.contains("indication = null"))
        assertTrue(callSite.contains("onClick = {}"))
    }
}
