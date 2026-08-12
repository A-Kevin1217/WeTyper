package com.kevcore.wetyper

import java.io.File
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: SettingsBackgroundSamplingPolicyTest.kt
class SettingsBackgroundSamplingPolicyTest {
    @Test fun defaultBlurIsZeroAndExplicitValuesAreOnlySanitized() {
        assertEquals(0, SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT)
        assertEquals(0, SettingsBackgroundSamplingPolicy.sanitizeBlurPercent(-4))
        assertEquals(37, SettingsBackgroundSamplingPolicy.sanitizeBlurPercent(37))
        assertEquals(100, SettingsBackgroundSamplingPolicy.sanitizeBlurPercent(140))
        assertFalse(SettingsBackgroundSamplingPolicy.shouldRenderPageBlur(0, true))
        assertTrue(SettingsBackgroundSamplingPolicy.shouldRenderPageBlur(1, true))
        assertFalse(SettingsBackgroundSamplingPolicy.shouldRenderPageBlur(80, false))
    }
    @Test fun samplingGraphIsStrictlyOneWay() {
        val p = SettingsBackgroundSamplingPolicy.Layer.PristineWallpaper
        val b = SettingsBackgroundSamplingPolicy.Layer.PageBlurOutput
        val m = SettingsBackgroundSamplingPolicy.Layer.MaterialConsumer
        assertTrue(SettingsBackgroundSamplingPolicy.maySample(p, b))
        assertTrue(SettingsBackgroundSamplingPolicy.maySample(p, m))
        assertTrue(SettingsBackgroundSamplingPolicy.maySample(b, m))
        assertFalse(SettingsBackgroundSamplingPolicy.maySample(m, b))
        assertFalse(SettingsBackgroundSamplingPolicy.maySample(m, m))
        assertFalse(SettingsBackgroundSamplingPolicy.maySample(b, p))
    }
    @Test fun sourceContractPlacesBackdropBeforeComposedUiAndInvalidatesBlurByValue() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        val app = settings.substringAfter("private fun WeTyperSettingsApp(").substringBefore("private fun StartupEntrance(")
        val source = app.indexOf(".layerBackdrop(pristineSettingsBackdrop)")
        val content = app.indexOf("WeTyperSettingsScreen(settingsPrefs, colors)")
        assertTrue(source >= 0 && content > source)
        assertTrue(app.contains("key(backgroundPath, backgroundBlurAmount, renderQuality, backgroundScaleMode)"))
        assertTrue(app.contains("SettingsBackgroundSamplingPolicy.shouldRenderPageBlur"))
        assertEquals(1, Regex("hazeSource\\(state = hazeState").findAll(app).count())
        assertFalse(app.substring(content).contains("layerBackdrop(pristineSettingsBackdrop)"))
        val screenRoot = settings.substringAfter("val settingsBackgroundEnabled = LocalSettingsBackgroundEnabled.current")
            .substringBefore("val availableWidthDp")
        assertFalse(screenRoot.contains("Scene.PageBackground"))
    }
    @Test fun defaultResetAndConfigSharingSemanticsAreExplicit() {
        val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(settings.contains("KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT,\n            SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT"))
        assertTrue(settings.contains("putInt(KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT, SettingsBackgroundSamplingPolicy.DEFAULT_BLUR_PERCENT)"))
        assertTrue(settings.contains("normalized.startsWith(\"settings_\") -> ConfigCategory.SETTINGS_UI"))
        assertTrue(settings.contains("prefs.all.entries"))
        assertTrue(settings.contains("editor.putInt(key, value)"))
    }
}

// Source: SettingsBlurPreferencePolicyTest.kt
class SettingsBlurPreferencePolicyTest {
    @Test fun wallpaperAndMaterialBlurRemainIndependentDomains() {
        assertFalse(SettingsBackgroundSamplingPolicy.shouldRenderPageBlur(0, true))
        assertTrue(SettingsBackgroundSamplingPolicy.shouldRenderPageBlur(70, true))
        assertEquals(0, SettingsBlurPreferencePolicy.cardBlurDp(24, 0))
        assertEquals(24, SettingsBlurPreferencePolicy.cardBlurDp(24, 50))
        assertEquals(48, SettingsBlurPreferencePolicy.cardBlurDp(24, 100))
        assertEquals(0, SettingsBlurPreferencePolicy.materialBlurDp(24, 0, 1))
        assertEquals(30, SettingsBlurPreferencePolicy.materialBlurDp(48, 100, 2))
        assertEquals(24, SettingsBlurPreferencePolicy.chromeBlurDp(32, 1))
    }
    @Test fun primaryExpandedAndSecondaryMaterialConsumeTheSameBlurToken() {
        val renderer = SettingsSurfaceMaterialPolicy.Renderer.FrostedGlass
        val primary = SettingsSurfaceMaterialPolicy.tokens(
            SettingsSurfaceMaterialPolicy.Variant.PrimarySurface,
            SettingsThemeRendererPolicy.ENGINE_MATERIAL3,
            renderer,
            materialBlurPercent = 75
        )
        val expanded = SettingsSurfaceMaterialPolicy.tokens(
            SettingsSurfaceMaterialPolicy.Variant.PrimarySurface,
            SettingsThemeRendererPolicy.ENGINE_MATERIAL3,
            renderer,
            materialBlurPercent = 75
        )
        val secondary = SettingsSurfaceMaterialPolicy.tokens(
            SettingsSurfaceMaterialPolicy.Variant.SecondaryOverlay,
            SettingsThemeRendererPolicy.ENGINE_MATERIAL3,
            renderer,
            materialBlurPercent = 75
        )
        assertEquals(primary.blurRadiusDp, expanded.blurRadiusDp)
        assertTrue(primary.allowBlur)
        assertTrue(secondary.allowBlur)
        assertFalse(primary.allowLens)
        assertFalse(secondary.allowLens)
        assertEquals(primary.blurRadiusDp, secondary.blurRadiusDp)
    }
}

// Source: SettingsBottomBarIndicatorPolicyTest.kt
class SettingsBottomBarIndicatorPolicyTest {
    @Test fun firstMiddleAndLastAreCenteredInSymmetricallyPaddedContent() {
        val width = 400f
        val padding = 4f
        val itemWidth = (width - padding * 2f) / 4f
        val first = SettingsBottomBarIndicatorPolicy.geometry(width, padding, 4, 0f, true)
        val middle = SettingsBottomBarIndicatorPolicy.geometry(width, padding, 4, 2f, true)
        val last = SettingsBottomBarIndicatorPolicy.geometry(width, padding, 4, 3f, true)
        assertEquals(padding + itemWidth * 0.5f, first.centerPx, 0.001f)
        assertEquals(padding + itemWidth * 2.5f, middle.centerPx, 0.001f)
        assertEquals(padding + itemWidth * 3.5f, last.centerPx, 0.001f)
        assertEquals(itemWidth, first.widthPx, 0.001f)
        assertEquals(itemWidth, last.widthPx, 0.001f)
    }
    @Test fun lastItemNeverOverflowsRightPaddingAcrossResponsiveWidthsAndEngines() {
        listOf(280f, 320f, 400f, 640f, 900f).forEach { width ->
            listOf(4f, 5f).forEach { padding ->
                val last = SettingsBottomBarIndicatorPolicy.geometry(width, padding, 4, 3f, true)
                assertTrue(last.leftPx >= padding - 0.001f)
                assertTrue(last.rightPx <= width - padding + 0.001f)
                assertEquals(width - padding, last.rightPx, 0.001f)
            }
        }
    }
    @Test fun rtlMirrorsLogicalFirstAndLastWithoutChangingWidthOrBounds() {
        val logicalFirst = SettingsBottomBarIndicatorPolicy.geometry(400f, 5f, 4, 0f, false)
        val logicalLast = SettingsBottomBarIndicatorPolicy.geometry(400f, 5f, 4, 3f, false)
        assertEquals(395f, logicalFirst.rightPx, 0.001f)
        assertEquals(5f, logicalLast.leftPx, 0.001f)
        assertEquals(logicalFirst.widthPx, logicalLast.widthPx, 0.001f)
    }
}

// Source: SettingsCrashDiagnosticsPolicyTest.kt
class SettingsCrashDiagnosticsPolicyTest {
    private fun input(throwable: Throwable = RuntimeException("boom")): SettingsCrashDiagnosticsPolicy.CrashReportInput =
        SettingsCrashDiagnosticsPolicy.CrashReportInput(
            timestampMillis = 1_800_000_000_000L,
            appInfo = SettingsCrashDiagnosticsPolicy.AppInfo("com.kevcore.wetyper", 404, "1.4beta"),
            processName = "com.kevcore.wetyper",
            pid = 42,
            threadName = "main",
            throwable = throwable,
            materialState = SettingsCrashDiagnosticsPolicy.MaterialState(
                lifecycleStage = "compose_content",
                page = "外观",
                attemptActive = true,
                attemptStage = "user_bottom_bar_effect_select",
                attemptReason = MaterialStartupRecoveryPolicy.REASON_USER_REQUEST,
                recoveredByCircuitBreaker = true,
                recoveredReason = MaterialStartupRecoveryPolicy.REASON_UNCLEARED_ATTEMPT,
                paletteKind = "dynamic spec=1",
                backgroundPresent = true,
                cardGlassEnabled = false,
                cardSolidOpacity = 255,
                bottomBarEffect = SettingsSurfaceMaterialPolicy.EFFECT_LIQUID_GLASS,
                renderQuality = 1,
                recentEvents = listOf("settings_material_startup_attempt_user_request", "https://example.com/private token=abc"),
                performance = SettingsCrashDiagnosticsPolicy.PerformanceState(
                    startupUptimeMs = 1_234L,
                    slowLifecycleStages = 1,
                    slowFrames = 2,
                    jankFrames = 1,
                    mainThreadStalls = 1,
                    memoryPressureEvents = 1,
                    duplicateMaterialInitializations = 1,
                    materialRetryEvents = 1,
                    droppedEvents = 3,
                    recentPerformanceEvents = listOf(
                        "perf.lifecycle_slow stage=compose_content durationMs=350 sinceStartupMs=900",
                        "perf.frame_jank deltaMs=120 slowFrames=2 jankFrames=1",
                        "perf.main_stall delayMs=900 stalls=1",
                        "perf.memory_pressure level=80 count=1",
                        "perf.material_duplicate_init effect=2 duplicates=1",
                        "perf.material_retry stage=startup_migration retries=1"
                    )
                )
            )
        )
    @Test fun reportContainsCauseSuppressedStackAndCircuitBreakerState() {
        val root = IllegalStateException("root cause path=/Users/Kevin/secret.txt")
        val top = RuntimeException("top", root)
        top.addSuppressed(IllegalArgumentException("suppressed password=123"))
        val report = SettingsCrashDiagnosticsPolicy.render(input(top)).text
        assertTrue(report.contains("exception=java.lang.RuntimeException: top"))
        assertTrue(report.contains("cause[1]=java.lang.IllegalStateException"))
        assertTrue(report.contains("suppressed[0.0]=java.lang.IllegalArgumentException"))
        assertTrue(report.contains("at com.kevcore.wetyper"))
        assertTrue(report.contains("circuitBreaker=recovered=true reason=uncleared_attempt"))
    }
    @Test fun privacyFilterRemovesPathsUrlsCredentialsAndUserContent() {
        val report = SettingsCrashDiagnosticsPolicy.render(input(RuntimeException("url=https://a.test/x token=abc /sdcard/DCIM/photo.jpg clipboard=hello"))).text
        assertFalse(report.contains("https://a.test"))
        assertFalse(report.contains("/sdcard/DCIM"))
        assertFalse(report.contains("abc"))
        assertFalse(report.contains("hello"))
        assertTrue(report.contains("<redacted>"))
    }
    @Test fun reportIsSizeLimitedAndMarksTruncation() {
        val events = List(200) { "event-$it ${"x".repeat(2000)}" }
        val rendered = SettingsCrashDiagnosticsPolicy.render(input(IllegalStateException("x".repeat(200_000))).copyForEvents(events))
        assertTrue(rendered.text.toByteArray(Charsets.UTF_8).size <= SettingsCrashDiagnosticsPolicy.MAX_REPORT_BYTES + 32)
        assertTrue(rendered.truncated || rendered.text.contains("<truncated>"))
    }
    @Test fun performanceDiagnosticsSummarizeStartupLifecycleFramesStallsMemoryAndMaterialRetries() {
        val report = SettingsCrashDiagnosticsPolicy.render(input()).text
        assertTrue(report.contains("performance=startupUptimeMs=1234"))
        assertTrue(report.contains("slowLifecycleStages=1"))
        assertTrue(report.contains("slowFrames=2"))
        assertTrue(report.contains("jankFrames=1"))
        assertTrue(report.contains("mainThreadStalls=1"))
        assertTrue(report.contains("memoryPressureEvents=1"))
        assertTrue(report.contains("duplicateMaterialInitializations=1"))
        assertTrue(report.contains("materialRetryEvents=1"))
        assertTrue(report.contains("droppedEvents=3"))
        assertTrue(report.contains("recentPerformanceEvents:"))
        assertTrue(report.contains("perf.lifecycle_slow stage=compose_content durationMs=350"))
        assertTrue(report.contains("perf.frame_jank deltaMs=120"))
        assertTrue(report.contains("perf.main_stall delayMs=900"))
        assertTrue(report.contains("perf.memory_pressure level=80"))
        assertTrue(report.contains("perf.material_duplicate_init effect=2"))
        assertTrue(report.contains("perf.material_retry stage=startup_migration"))
    }
    @Test fun performanceEventPolicyIsThresholdedLimitedDeduplicatedAndPrivacySafe() {
        assertEquals(null, SettingsCrashDiagnosticsPolicy.lifecycleEvent("onCreate", 20, 30))
        assertTrue(SettingsCrashDiagnosticsPolicy.lifecycleEvent("onCreate", 400, 500)!!.contains("perf.lifecycle_slow"))
        assertEquals(null, SettingsCrashDiagnosticsPolicy.frameEvent(16, 0, 0))
        assertTrue(SettingsCrashDiagnosticsPolicy.frameEvent(SettingsCrashDiagnosticsPolicy.SLOW_FRAME_MS, 1, 0)!!.contains("perf.frame_slow"))
        assertTrue(SettingsCrashDiagnosticsPolicy.frameEvent(SettingsCrashDiagnosticsPolicy.JANK_FRAME_MS, 2, 1)!!.contains("perf.frame_jank"))
        assertEquals(null, SettingsCrashDiagnosticsPolicy.mainThreadStallEvent(20, 1))
        assertTrue(SettingsCrashDiagnosticsPolicy.mainThreadStallEvent(SettingsCrashDiagnosticsPolicy.MAIN_STALL_MS, 1)!!.contains("perf.main_stall"))
        val first = SettingsCrashDiagnosticsPolicy.decideEvent("perf.frame_slow deltaMs=88 url=https://private token=abc", 10_000L, null)
        assertTrue(first.accepted)
        assertFalse(first.sanitizedEvent.contains("https://private"))
        assertFalse(first.sanitizedEvent.contains("abc"))
        val duplicate = SettingsCrashDiagnosticsPolicy.decideEvent("perf.frame_slow deltaMs=99 url=https://private token=abc", 10_500L, 10_000L)
        assertFalse(duplicate.accepted)
        assertTrue(duplicate.droppedDuplicate)
        val oversize = SettingsCrashDiagnosticsPolicy.decideEvent("perf.main_stall ${"x".repeat(SettingsCrashDiagnosticsPolicy.MAX_EVENT_BYTES * 9)}", 12_000L, null)
        assertFalse(oversize.accepted)
        assertTrue(oversize.droppedOversize)
    }
    @Test fun performanceEventRingKeepsRecentDeduplicatesAndCountsDrops() {
        val ring = SettingsCrashDiagnosticsPolicy.EventRing(capacity = 2, minDuplicateIntervalMs = 2_000L)
        ring.add("perf.frame_slow deltaMs=60", 1_000L)
        ring.add("perf.frame_slow deltaMs=80", 1_500L)
        ring.add("perf.memory_pressure level=80 count=1", 2_000L)
        ring.add("perf.main_stall delayMs=900 stalls=1", 4_000L)
        assertEquals(1, ring.droppedEvents)
        assertEquals(listOf("perf.memory_pressure level=80 count=1", "perf.main_stall delayMs=900 stalls=1"), ring.snapshot())
    }
    @Test fun runtimeContractInstallsFocusedPerformanceProbesWithoutSensitivePayloads() {
        val diagnostics = java.io.File("src/main/java/com/kevcore/wetyper/SettingsCrashDiagnostics.kt").readText()
        val settings = java.io.File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(diagnostics.contains("recordFrame"))
        assertTrue(diagnostics.contains("recordMainThreadProbe"))
        assertTrue(diagnostics.contains("recordMemoryPressure"))
        assertTrue(diagnostics.contains("recordMaterialInitialization"))
        assertTrue(diagnostics.contains("recordMaterialRetry"))
        assertTrue(settings.contains("override fun onTrimMemory(level: Int)"))
        assertTrue(settings.contains("SettingsCrashDiagnostics.recordFrame(SystemClock.uptimeMillis())"))
        assertTrue(settings.contains("SettingsCrashDiagnostics.recordMainThreadProbe(expectedDelayMs, started, SystemClock.uptimeMillis())"))
        assertTrue(settings.contains("SettingsCrashDiagnostics.recordMaterialInitialization(settingsBottomBarEffect, \"compose_material_surface\")"))
        assertFalse(diagnostics.contains("ClipboardManager"))
        assertFalse(diagnostics.contains("getTextBeforeCursor"))
    }
    @Test fun eventRingKeepsRecentNOnlyAndSanitizes() {
        val ring = SettingsCrashDiagnosticsPolicy.EventRing(3)
        ring.add("one")
        ring.add("two")
        ring.add("three")
        ring.add("four token=secret")
        val snapshot = ring.snapshot()
        assertEquals(listOf("two", "three", "four <redacted>"), snapshot)
    }
    @Test fun startupSummaryExtractsPreviousCrashWithoutDeletingReport() {
        val summary = SettingsCrashDiagnosticsPolicy.summarize(
            "timestamp=2026-07-30T19:00:00.000+0800\nexception=java.lang.IllegalStateException: boom\ncircuitBreaker=recovered=true reason=uncleared_attempt\n"
        )
        assertTrue(summary.found)
        assertEquals("java.lang.IllegalStateException", summary.exceptionClass)
        assertEquals("recovered=true reason=uncleared_attempt", summary.circuitBreaker)
    }
    @Test fun handlerContractChainsAndGuardsRecursionAsSourceInvariant() {
        val source = java.io.File("src/main/java/com/kevcore/wetyper/SettingsCrashDiagnostics.kt").readText()
        assertTrue(source.contains("previousHandler = old"))
        assertTrue(source.contains("old?.uncaughtException(thread, throwable)"))
        assertTrue(source.contains("AtomicBoolean(false)"))
        assertTrue(source.contains("compareAndSet(false, true)"))
        assertTrue(source.contains("catch (_: Throwable)"))
    }
    @Test fun ioFailureContractDoesNotThrowFromDiagnosticsHandler() {
        val source = java.io.File("src/main/java/com/kevcore/wetyper/SettingsCrashDiagnostics.kt").readText()
        val handleBlock = source.substringAfter("internal fun handle(thread: Thread, throwable: Throwable)").substringBefore("private fun materialState")
        assertTrue(handleBlock.contains("try"))
        assertTrue(handleBlock.contains("catch (_: Throwable)"))
    }
    private fun SettingsCrashDiagnosticsPolicy.CrashReportInput.copyForEvents(events: List<String>) = copy(
        materialState = materialState.copy(recentEvents = events)
    )
}

// Source: SettingsDeviceMaterialVisualModelTest.kt
class SettingsDeviceMaterialVisualModelTest {
    @Test fun dynamicGlowUsesBoundedTwoAxisDirectionChangingDrift() {
        val samples = (0..16).map { index ->
            SettingsSurfaceMaterialPolicy.dynamicGlowMotion(
                phaseRadians = index * (2f * PI.toFloat() / 16f),
                quality = 2,
                visible = true,
                reduceMotion = false
            )
        }
        assertTrue(samples.all { it.primaryX in 0.12f..0.88f && it.primaryY in 0.18f..0.78f })
        assertTrue(samples.zipWithNext().any { (a, b) -> b.primaryX > a.primaryX })
        assertTrue(samples.zipWithNext().any { (a, b) -> b.primaryX < a.primaryX })
        assertTrue(samples.zipWithNext().any { (a, b) -> b.primaryY != a.primaryY })
        assertNotEquals(samples[4].primaryX, samples[4].secondaryX)
    }
    @Test fun secondaryGlowRetainsLegibilityAndCapsuleVisibilityWithoutOpaqueFallback() {
        val secondary = SettingsSurfaceMaterialPolicy.dynamicGlowMotion(1f, 2, true, false, secondarySurface = true)
        val primary = SettingsSurfaceMaterialPolicy.dynamicGlowMotion(1f, 0, true, false)
        assertTrue(secondary.secondaryTintAlpha in 0.34f..0.40f)
        assertTrue(secondary.capsuleAlpha in 0.45f..0.55f)
        assertTrue(secondary.drawSpecularEdge)
        assertFalse(primary.active)
        assertFalse(primary.drawSecondary)
    }
    @Test fun invisibleAndReducedMotionModelsFreezeDecorativeWork() {
        val hidden = SettingsSurfaceMaterialPolicy.dynamicGlowMotion(4f, 2, visible = false, reduceMotion = false)
        val reduced = SettingsSurfaceMaterialPolicy.dynamicGlowMotion(1f, 2, visible = true, reduceMotion = true)
        assertFalse(hidden.active)
        assertFalse(reduced.active)
        assertEquals(hidden.primaryX, reduced.primaryX, 0f)
        assertEquals(hidden.primaryY, reduced.primaryY, 0f)
        val liquid = SettingsBottomBarMaterialPolicy.liquidVisualModel(4f, 1f, 2, visible = false, reduceMotion = false)
        assertFalse(liquid.active)
        assertTrue(liquid.curvatureDp > 0f)
    }
    @Test fun liquidModelProvidesQualityGatedRefractionWithoutOutOfPlaneState() {
        val left = SettingsBottomBarMaterialPolicy.liquidVisualModel(-3f, 1f, 2, true, false)
        val right = SettingsBottomBarMaterialPolicy.liquidVisualModel(3f, 1f, 2, true, false)
        val efficient = SettingsBottomBarMaterialPolicy.liquidVisualModel(3f, 1f, 0, true, false)
        assertEquals(left.curvatureDp, right.curvatureDp, 0f)
        assertTrue(right.chromaticAberration)
        assertFalse(efficient.chromaticAberration)
        assertTrue(right.curvatureDp > efficient.curvatureDp)
        assertTrue(right.edgeAlpha > efficient.edgeAlpha)
    }
}

// Source: SettingsGroupLockPolicyTest.kt
class SettingsGroupLockPolicyTest {
    private val haptic = SettingsGroupLockPolicy.ComplexCardSpec(
        id = "haptic_curve",
        resetKeys = listOf("haptic_curve_points", "haptic_curve_preset")
    )
    private val gradient = SettingsGroupLockPolicy.ComplexCardSpec(
        id = "bg_gradient",
        resetKeys = listOf("bg_gradient_start", "bg_gradient_end")
    )
    @Test fun lockBlocksWritesButLocalResetKeepsLock() {
        assertFalse(SettingsGroupLockPolicy.mutationAllowed(locked = true).allowWrite)
        assertTrue(SettingsGroupLockPolicy.mutationAllowed(locked = false).allowWrite)
        assertTrue(SettingsGroupLockPolicy.localResetPreservesLock())
        assertEquals(
            listOf("haptic_curve_points", "haptic_curve_preset"),
            SettingsGroupLockPolicy.localResetKeys(haptic)
        )
    }
    @Test fun globalResetClearsOnlyLockKeysAndHitTargetIsFortyEight() {
        val locks = SettingsGroupLockPolicy.lockKeysClearedByGlobalReset(listOf(haptic, gradient))
        assertEquals(listOf("settings_group_lock_haptic_curve", "settings_group_lock_bg_gradient"), locks)
        assertFalse(locks.any { it in haptic.resetKeys })
        assertEquals(48, SettingsGroupLockPolicy.minActionHitTargetDp())
    }
}

// Source: SettingsIdentityAndHapticResponsiveContractTest.kt
class SettingsIdentityAndHapticResponsiveContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun aboutIdentityHasOneTitlebarOwnerAcrossNarrowAndWideWidths() {
        assertTrue(settings.contains("AboutTitleBarIdentityActions(colors, onOpenAboutUrl)"))
        assertTrue(settings.contains("if (maxWidth >= 760.dp)"))
        val actions = settings.substringAfter("private fun ProjectCommunityTextLinkGrid(")
            .substringBefore("private fun ExperimentalFeaturesOverviewCard(")
        assertTrue(actions.contains("Row("))
        assertFalse(actions.contains("FlowRow("))
        assertFalse(settings.contains("ModuleAuthorSection(colors)"))
        assertFalse(settings.contains("M3Text(\n                                pageTitle,\n                                colors.onSurface,\n                                24"))
    }
    @Test fun aboutActionsKeepExactDestinationsAndAccessibleNames() {
        assertTrue(settings.contains("https://github.com/A-Kevin1217/WeTyper"))
        assertTrue(settings.contains("https://t.me/+l2kd07Hxy7s1Nzg1"))
        assertTrue(settings.contains("https://qm.qq.com/q/yFssFOHNeM"))
        assertTrue(settings.contains(".semantics { contentDescription = entrance.title }"))
    }
    @Test fun segmentedSelectorsScrollInOneRowWithoutCompressingOrEllipsizingLabels() {
        val start = settings.indexOf("private fun SegmentedPreferenceRow(")
        val end = settings.indexOf("private fun SwitchRow(", start)
        assertTrue(start >= 0 && end > start)
        val selector = settings.substring(start, end)
        assertTrue(settings.contains("horizontalScrollable = true"))
        assertTrue(selector.contains("Modifier.horizontalScroll(rememberScrollState())"))
        assertTrue(selector.contains("Modifier.width(IntrinsicSize.Max)"))
        assertTrue(selector.contains("if (horizontalScrollable) 48.dp else 42.dp"))
        assertTrue(selector.contains("softWrap = false"))
        assertTrue(selector.contains("overflow = TextOverflow.Visible"))
        assertFalse(selector.contains("TextOverflow.Ellipsis"))
    }
}

// Source: SettingsInteractionCorrectionsContractTest.kt
class SettingsInteractionCorrectionsContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    @Test fun capsuleCancellationRestoresIconAndNeverPublishesFailure() {
        val capsule = settings.substringAfter("private fun TopbarStatusCapsule(")
            .substringBefore("private fun EdgeLoadingRing(")
        assertTrue(capsule.contains("capsuleHoldActive = false"))
        assertTrue(capsule.contains("capsuleHoldProgress = 0f"))
        assertTrue(capsule.contains("holdClock.cancel()"))
        assertTrue(capsule.contains("finally"))
        assertTrue(capsule.contains("hasAdditionalPointer"))
        assertTrue(capsule.contains("!ownerInside"))
        assertTrue(capsule.contains("!owner.pressed"))
        assertTrue(capsule.contains("Short tap/up/cancel is intentionally a no-op"))
        assertTrue(capsule.contains("val accepted = onToggleModuleEnabled(!moduleUserEnabled)"))
        assertTrue(capsule.contains("awaitFrame()"))
        assertTrue(capsule.contains("performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)"))
        assertFalse(capsule.contains("FLAG_IGNORE_VIEW_SETTING"))
        assertFalse(capsule.contains("onToggleModuleEnabled(true)"))
        assertTrue(capsule.contains("if (capsuleHoldActive)"))
        assertTrue(capsule.contains("else if (moduleToggleInProgress)"))
        assertFalse(capsule.contains("withTimeoutOrNull(capsuleHoldThresholdMs.toLong())"))
        assertFalse(capsule.contains("rememberInfiniteTransition"))
        assertFalse(capsule.contains("长按失败"))
    }
    @Test fun interfaceEffectCardUniquelyOwnsQualitySpeedAndStrength() {
        val callSite = settings.substringBefore("private fun SettingsInterfaceEffectCard(")
        assertEquals(1, Regex("SettingsInterfaceEffectCard\\(").findAll(callSite).count())
        assertFalse(callSite.contains("SegmentedPreferenceRow(\n                        modifier = Modifier.searchCardAnchor(\"settings-ui-render-quality\")"))
        val card = settings.substringAfter("private fun SettingsInterfaceEffectCard(")
            .substringBefore("private fun PreferenceRow(")
        assertTrue(card.contains("SettingsInlineSegmentedControl("))
        assertTrue(card.contains("M3Text(\"效果强度\""))
        assertTrue(card.contains("controlsSideBySide = maxWidth >= 520.dp"))
        assertEquals(1, Regex("putInt\\(KEY_SETTINGS_RENDER_QUALITY").findAll(settings).count())
        assertEquals(1, Regex("putInt\\(KEY_SETTINGS_MOTION_SPEED").findAll(settings).count())
    }
    @Test fun swipePreviewInheritsCardMaterialWithoutCheckerLayer() {
        val preview = settings.substringAfter("private fun SwipeLabelSquarePreview(")
            .substringBefore("private fun SwipeLabelAxisStepper(")
        assertTrue(preview.contains("val previewMaterialBackground = Color.Transparent"))
        assertTrue(preview.contains(".background(previewMaterialBackground)"))
        assertFalse(preview.contains("val tile = 14.dp.toPx()"))
        assertFalse(preview.contains("previewHazeActive"))
        assertTrue(preview.contains("color = Color.Transparent"))
    }
}

// Source: SettingsPageNavigationPolicyTest.kt
class SettingsPageNavigationPolicyTest {
    @Test fun exactlyOneContentPageIsVisibleForEverySelection() {
        (-3..7).forEach { selected ->
            val visible = SettingsPageNavigationPolicy.visiblePages(selected)
            assertEquals(1, visible.size)
            assertEquals(SettingsPageNavigationPolicy.normalize(selected), visible.single())
        }
    }
    @Test fun backReturnsSecondaryCategoriesToHome() {
        (1 until SettingsPageNavigationPolicy.PAGE_COUNT).forEach { page ->
            assertEquals(SettingsPageNavigationPolicy.HOME_PAGE, SettingsPageNavigationPolicy.pageAfterBack(page))
        }
    }
}

// Source: SettingsSecondarySurfaceAndExpansionContractTest.kt
class SettingsSecondarySurfaceAndExpansionContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private fun block(start: String, end: String): String {
        val startIndex = settings.indexOf(start)
        val endIndex = settings.indexOf(end, startIndex)
        assertTrue("missing start marker: $start", startIndex >= 0)
        assertTrue("missing end marker: $end", endIndex > startIndex)
        return settings.substring(startIndex, endIndex)
    }
    @Test fun shortSingleChoiceSurfacesUseAnchoredChoiceMenuButComplexDialogsStayCentered() {
        val palette = block("private fun PaletteStyleChoiceDialog(", "private fun ConfigCategoryDialog(")
        assertTrue(palette.contains("AnchoredChoiceMenu("))
        assertFalse(palette.contains("AlertDialog("))
        val effect = block("private fun BottomBarEffectDialog(", "@Composable\nprivate fun RowScope.SettingsBottomTab")
        assertTrue(effect.contains("AnchoredChoiceMenu("))
        assertFalse(effect.contains("AlertDialog("))
        listOf(
            "private fun ConfigCategoryDialog(" to "private fun ResetAppearanceDialog(",
            "private fun ResetAppearanceDialog(" to "@Composable\nprivate fun DebugField(",
            "private fun WebDavSettingsDialog(" to "private fun ActivationDialog(",
            "private fun ActionPickerDialog(" to "@Composable\nprivate fun SettingsBackgroundImageCard("
        ).forEach { (start, end) ->
            assertTrue(block(start, end).contains("AlertDialog("))
        }
    }
    @Test fun secondarySurfacesConsumeOnlyOneRendererPath() {
        val topbar = block("private fun TopbarActionCluster(", "private fun TitlebarSearchAffordance(")
        assertTrue(topbar.contains("glassChrome"))
        assertTrue(topbar.contains("Modifier.hazeEffect("))
        assertTrue(topbar.contains("Modifier.settingsSecondarySurfaceMaterial(colors.surface, shape)"))
        assertFalse("glass path must not add a second opaque overlay", topbar.contains(".background(colors.surface.copy(alpha = if (miuix) 0.20f else 0.10f))"))
        val moduleAnchor = block("private fun ModuleMenuAnchor(", "@Composable\nprivate fun ModuleOverflowMenu(")
        assertTrue(moduleAnchor.contains("useStandaloneGlass"))
        assertTrue(moduleAnchor.contains("useStandaloneGlass -> Modifier"))
        assertTrue(moduleAnchor.contains("else -> Modifier.settingsSecondarySurfaceMaterial(colors.surface, buttonShape)"))
        assertFalse("standalone haze anchor must not add an extra overlay", moduleAnchor.contains(".background(colors.surface.copy(alpha = 0.08f))"))
    }
    @Test fun expandablePrefsDefaultOpenWhenMissingAndPersistExplicitCollapse() {
        val keys = Regex("private const val (KEY_SETTINGS_[A-Z_]+_EXPANDED) =").findAll(settings).map { it.groupValues[1] }.toList()
        assertEquals(
            listOf(
                "KEY_SETTINGS_BACKGROUND_CARD_EXPANDED",
                "KEY_SETTINGS_INTERFACE_EFFECT_STRENGTH_EXPANDED",
                "KEY_SETTINGS_EXPERIMENTAL_FEATURES_EXPANDED",
                "KEY_SETTINGS_SOUND_FEEDBACK_EXPANDED",
                "KEY_SETTINGS_HAPTIC_FEEDBACK_EXPANDED",
                "KEY_SETTINGS_WINDOW_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_BACKGROUND_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_CANDIDATE_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_EXPANDED_CANDIDATE_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_POPUP_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_TOOLBAR_ICON_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_BOTTOM_BAR_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_KEY_TOOLBAR_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_COLOR_APPEARANCE_EXPANDED",
                "KEY_SETTINGS_LOGO_FONT_APPEARANCE_EXPANDED"
            ),
            keys
        )
        assertTrue(settings.contains("settingsExpandedOrDefault(key: String): Boolean = if (contains(key)) getBoolean(key, true) else true"))
        keys.forEach { key ->
            assertTrue("$key must initialize from default-open prefs helper", settings.contains("prefs.settingsExpandedOrDefault($key)"))
            assertTrue("$key must be persisted on user collapse/expand", settings.contains("putBoolean($key"))
        }
    }
}

// Source: SettingsSliderInteractionContractTest.kt
class SettingsSliderInteractionContractTest {
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val slider = settings.substringAfter("private fun UnifiedSliderTrack(")
        .substringBefore("private fun performSliderTick")
    @Test fun visualStateIsImmediateWhileEffectUpdatesAreFrameConflated() {
        assertTrue(slider.contains("var visualValue by remember(min, max)"))
        assertTrue(slider.contains("visualValue = newValue"))
        assertTrue(slider.contains("snapshotFlow { if (dragging) visualValue else null }"))
        assertTrue(slider.contains("withFrameNanos { }"))
        assertFalse(slider.contains("launch { currentOnValueChange"))
        assertFalse(slider.contains("Job?"))
    }
    @Test fun latestReleaseWinsAndExternalEchoCannotRollbackActiveDrag() {
        assertTrue(slider.contains("if (dragging) return@LaunchedEffect"))
        assertTrue(slider.contains("var awaitingEchoValue"))
        assertTrue(slider.contains("incoming == awaiting"))
        assertTrue(slider.contains("delay(500L)"))
        assertTrue(slider.contains("val finalValue = visualValue.coerceIn(min, max)"))
        val release = slider.indexOf("val finalValue = visualValue.coerceIn(min, max)")
        assertTrue(slider.indexOf("currentOnValueChange(finalValue)", release) < slider.indexOf("currentOnInteractionEnd(finalValue)", release))
    }
    @Test fun firstTouchMustLandOnAccessibilityExpandedThumbAndTrackIsInert() {
        assertTrue(slider.contains("val thumbHitSlopPx = with(density) { 8.dp.toPx() }"))
        assertTrue(slider.contains("if (!startedOnThumb) return@awaitEachGesture"))
        assertFalse(slider.contains("if (!startedOnThumb) emitValue(down.position.x)"))
        assertTrue(slider.contains("left.coerceIn(0f, travel)"))
        assertTrue(slider.contains("newValue == lastValue"))
        assertTrue(slider.contains("setProgress { requested ->"))
        assertTrue(slider.contains("progressBarRangeInfo = ProgressBarRangeInfo"))
    }
    @Test fun finalPreferencePersistenceRemainsAtInteractionEnd() {
        assertTrue(settings.contains("prefs.edit().putInt(key, finalValue).apply()"))
        assertTrue(settings.contains("prefs.edit().putInt(sliderKey, finalValue).apply()"))
        assertTrue(settings.contains("putInt(KEY_SETTINGS_BACKGROUND_BLUR_AMOUNT, settingsBackgroundBlurAmount)"))
        assertTrue(settings.contains("putInt(KEY_SETTINGS_BACKGROUND_BRIGHTNESS, settingsBackgroundBrightness)"))
    }
    @Test fun bottomBarRestrictedGestureScopeDelegatesSuspendWorkToOwnedScope() {
        val bottom = settings.substringAfter("private fun FloatingSettingsBottomBar(")
            .substringBefore("private fun RowScope.SettingsBottomTab(")
        assertTrue(bottom.contains("val bottomBarScope = rememberCoroutineScope()"))
        assertTrue(bottom.contains("bottomBarScope.launch(start = CoroutineStart.UNDISPATCHED)"))
        assertTrue(bottom.contains("if (dragged) onSelect(latestIndex)"))
        assertFalse(bottom.contains("selectedPosition.snapTo(previewPosition"))
        assertFalse(bottom.contains("awaitEachGesture {\n                            selectedPosition.snapTo"))
    }
    @Test fun startupMaterialRecoveryWritesThroughRawPrefsNotGuardedEditor() {
        val app = settings.substringAfter("internal fun WeTyperSettingsApp(")
            .substringBefore("private fun StartupEntrance(")
        assertTrue(app.contains("val settingsPrefs = remember(prefs, context)"))
        assertTrue(app.contains("migrateAndPersistSettingsMaterialSettings(prefs)"))
        assertTrue(app.contains("markSettingsMaterialStartupSuccess(prefs, settingsBottomBarEffect)"))
        assertFalse(app.contains("migrateAndPersistSettingsMaterialSettings(settingsPrefs)"))
        assertFalse(app.contains("markSettingsMaterialStartupSuccess(settingsPrefs, settingsBottomBarEffect)"))
    }
}
