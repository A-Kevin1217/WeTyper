package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeEntryAndCandidateContractsTest {
    private val mainHook = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val settings = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
    private val runtimeSettings = File("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt").readText()
    private val resourceHooks = File("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt").readText()

    @Test fun homeModuleEntryUsesSubtleMd3TonalSurface() {
        val colors = mainHook.substringAfter("private fun resolveHomeModuleEntryColors(activity: Activity)")
            .substringBefore("private fun applyHomeModuleEntryAppearance(activity: Activity, entry: View)")
        val card = mainHook.substringAfter("private fun createWeTypeHomeModuleEntry(activity: Activity)")
            .substringBefore("private fun selectableItemBackgroundBorderless(context: Context)")
        assertTrue(colors.contains("0xFFFFFBFE"))
        assertTrue(colors.contains("surfaceVariant"))
        assertTrue(card.contains("elevation = dp(activity, 0.5f).toFloat()"))
        assertTrue(card.contains("translationZ = 0f"))
        assertTrue(card.contains("cornerRadius = dp(activity, 12f).toFloat()"))
        assertFalse(card.contains("elevation = dp(activity, 1.5f).toFloat()"))
    }

    @Test fun homeModuleEntryAlignsToFeatureCardAndHeaderHeight() {
        val update = mainHook.substringAfter("private fun updateHomeModuleEntryOverlayPosition(activity: Activity, content: FrameLayout, entry: View)")
            .substringBefore("private fun refreshHomeModuleEntryAnchors(")
        val sizing = mainHook.substringAfter("private fun resolveHomeModuleEntryPresentationSize(")
            .substringBefore("private fun estimateHomeModuleEntryWidth(")
        val rightEdge = mainHook.substringAfter("private fun resolveWeTypeHomeEntryRightEdge(")
            .substringBefore("private fun resolveWeTypeHomeFallbackContentRight(")
        assertTrue(rightEdge.contains("featureCardReference"))
        assertTrue(mainHook.contains("findWeTypeHomeFeatureCard(content, null)"))
        assertTrue(rightEdge.contains("isWeTypeHomeCardRightReference(content, feature)"))
        assertTrue(rightEdge.contains("\"feature-card-right\""))
        assertFalse(rightEdge.contains("return resolveWeTypeHomeFallbackContentRight(activity, content) to \"fixed-inset-right\"") && !rightEdge.contains("feature-card-right"))
        assertTrue(sizing.contains("val height = anchorHeight"))
        assertFalse(sizing.contains("extraBottomSpace"))
        assertFalse(update.contains("lerpInt(0, dp(activity, 3f), collapseProgress)"))
        assertTrue(update.contains("if (entry.parent !== content) return"))
        assertFalse(update.contains("entryParent.removeView(entry)"))
        assertFalse(update.contains("content.addView(entry"))
        assertTrue(update.contains("val minLeft = dp(activity, 16f)"))
    }

    @Test fun candidateTextColorStaysOnCandidateSettingAndUsesJavaResolver() {
        assertFalse(settings.contains("markCandidateTextColorManualOverride()"))
        assertFalse(settings.contains("candidateFirstFollowBrand"))
        assertFalse(settings.contains("KEY_UI_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND"))
        assertFalse(runtimeSettings.contains("DEFAULT_CANDIDATE_FIRST_COLOR_FOLLOW_BRAND"))
        assertTrue(runtimeSettings.contains("return snapshot.candidateTextColorFor(isDarkMode)"))
        val colorFor = runtimeSettings.substringAfter("private fun Snapshot.candidateTextColorFor(isDarkMode: Boolean): Int")
            .substringBefore("fun getCandidateBackgroundCornerXposed()")
        assertFalse(colorFor.contains("theme_color"))
        assertTrue(resourceHooks.contains("resolveCandidateSpecialTextColorMethod().hookAfter"))
        assertTrue(resourceHooks.contains("resolveCandidateColorCompanionMethod(returnType)"))
        assertFalse(resourceHooks.contains("CANDIDATE_WITH_EXTRA_COMPANION_CLASS"))
        assertFalse(resourceHooks.contains("hookCandidateTextDrawScope()"))
        assertFalse(resourceHooks.contains("candidateTextDrawContext"))
        val lightRow = settings.substringAfter("ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT")
            .substringBefore("ColorPrefRow(prefs, ActionConfig.KEY_UI_LIGHT_KEY_BORDER_COLOR")
        val darkRow = settings.substringAfter("ColorPrefRow(prefs, ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK")
            .substringBefore("ColorPrefRow(prefs, ActionConfig.KEY_UI_DARK_KEY_BORDER_COLOR")
        assertTrue(lightRow.contains("saveAppearanceRuntimeSettings()"))
        assertTrue(darkRow.contains("saveAppearanceRuntimeSettings()"))
    }

    @Test fun deferredCandidateHooksCoverEveryLateLoadedCandidateSetting() {
        val deferred = mainHook.substringAfter("private fun installDeferredCandidateHooks()")
            .substringBefore("private fun rememberHostContext(context: Context)")
        assertTrue(deferred.contains("hookWeTypeCandidateSpecialTextColor()"))
        assertTrue(deferred.contains("hookWeTypeCandidateBackgroundAlpha()"))
        assertTrue(deferred.contains("hookWeTypeCandidateBackgroundLeftMargin()"))
        assertTrue(deferred.contains("hookWeTypeCandidateBackgroundCorner()"))
        assertTrue(deferred.contains("hookWeTypeCandidatePinyinLeftMargin()"))
        assertTrue(resourceHooks.contains("candidateBackgroundAlphaHookInstalled"))
        assertTrue(resourceHooks.contains("candidateBackgroundCornerHookInstalled"))
        assertTrue(resourceHooks.contains("candidateBackgroundDrawReplacementHookInstalled"))
        assertTrue(resourceHooks.contains("hookCandidateBackgroundDrawReplacement()"))
        assertTrue(resourceHooks.contains("canvas.drawRoundRect(RectF(rect), radius, radius, paint)"))
        assertTrue(resourceHooks.contains("candidateBackgroundLeftMarginHookInstalled"))
        assertTrue(resourceHooks.contains("candidatePinyinLeftMarginHookInstalled"))
    }

    @Test fun xposedCandidateAndExpandedColorsResolveDynamicExpressionsFromRemotePrefs() {
        assertTrue(runtimeSettings.contains("private fun readSnapshotXposedResolved(resources: Resources?): Snapshot"))
        assertTrue(runtimeSettings.contains("val prefs = synchronized(xposedPrefsLock) { getRemotePrefsLocked() }"))
        assertTrue(runtimeSettings.contains("resolveDynamicColorExpressions(resources, prefs)"))
        assertTrue(runtimeSettings.contains("DynamicColorExpression.resolvePreference(resources, prefs, key, fallback)"))
        assertTrue(runtimeSettings.contains("readSnapshotXposedResolved(context.resources).expandedCandidateStyle"))
        assertFalse(runtimeSettings.contains("readSnapshotXposed().resolveExpandedCandidateExpressions(context)"))
    }
}
