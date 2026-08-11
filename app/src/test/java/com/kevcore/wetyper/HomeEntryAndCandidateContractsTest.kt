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
    private val actionConfig = File("src/main/java/com/kmodules/wxswipe/ActionConfig.java").readText()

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
        assertTrue(rightEdge.contains("\"adaptive-card-right\""))
        assertTrue(rightEdge.contains("\"fixed-content-column-right\""))
        assertFalse(rightEdge.contains("\"react-root-right\""))
        assertTrue(mainHook.contains("relativeRight > fallbackRight + dp(root.context, 8f)"))
        assertTrue(mainHook.contains("private fun resolveWeTypeHomeAdaptiveCardRight("))
        assertTrue(mainHook.contains("scoreWeTypeHomeAdaptiveCardRightCandidate"))
        assertTrue(sizing.contains("val height = anchorHeight"))
        assertFalse(sizing.contains("extraBottomSpace"))
        assertTrue(mainHook.contains("lerpInt(dp(activity, 1f), dp(activity, 8f), collapse)"))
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
        assertTrue(resourceHooks.contains("CANDIDATE_ITEM_CONTAINER_ID_NAME = \"candidate_item_container_rl\""))
        assertTrue(resourceHooks.contains("CANDIDATE_ITEM_TEXT_ID_NAME = \"candidate_item_text\""))
        assertTrue(resourceHooks.contains("private fun ensureCandidateBindingHooks(descriptor: CandidateBindingDescriptor)"))
        assertTrue(resourceHooks.contains("descriptor.bindingMethods.forEach"))
        assertTrue(resourceHooks.contains("descriptor.attachItemMethods.forEach"))
        assertTrue(resourceHooks.contains("descriptor.holderLookupMethods.forEach"))
        assertTrue(resourceHooks.contains("descriptor.childLookupMethod.invoke(itemRoot, descriptor.containerId)"))
        assertTrue(resourceHooks.contains("isCandidateItemContainer(it, descriptor)"))
        assertFalse(resourceHooks.contains("bindCandidateBackgroundStyleOwner(itemRoot, backgroundStyle, descriptor)"))
        assertTrue(resourceHooks.contains("bindCandidateBackgroundStyleOwner(container, backgroundStyle, descriptor)"))
        assertTrue(resourceHooks.contains("val containerResources = container.resources"))
        assertTrue(resourceHooks.contains("createCandidateBackgroundStyle(firstCandidate, containerResources)"))
        assertTrue(resourceHooks.contains("candidateStyleResources[container] = containerResources"))
        assertTrue(resourceHooks.contains("CandidateAppearanceScopePolicy.acceptsCandidateItemContainer("))
        assertTrue(resourceHooks.contains("idMatches = view.id == descriptor.containerId"))
        assertTrue(resourceHooks.contains("candidateTextOwners(itemRoot, descriptor).forEach { text ->"))
        assertTrue(resourceHooks.contains("val textResources = (text as? View)?.resources ?: containerResources"))
        assertTrue(resourceHooks.contains("createCandidateTextStyle(firstCandidate, textResources)"))
        assertTrue(resourceHooks.contains("candidateStyleResources[text] = textResources"))
        assertFalse(resourceHooks.contains("candidateItemResources(itemRoot, descriptor)"))
        assertFalse(resourceHooks.contains("private fun candidateItemResources("))
        assertTrue(resourceHooks.contains("private fun candidateTextOwners("))
        assertTrue(resourceHooks.contains("private fun candidateTextOwnerFieldValues("))
        assertTrue(resourceHooks.contains(".singleOrNull()"))
        assertFalse(resourceHooks.contains("private fun isCandidateItemTextFallback("))
        assertFalse(resourceHooks.contains("private fun candidateTextOwnersByFields("))
        assertFalse(resourceHooks.contains("private fun candidateTextOwnersInViewTree("))
        assertTrue(resourceHooks.contains("descriptor.childLookupMethod.invoke(itemRoot, descriptor.containerId) as? View"))
        assertTrue(resourceHooks.contains("descriptor.textId?.let { textId ->"))
        assertTrue(resourceHooks.contains("position == 0"))
        assertTrue(resourceHooks.contains("candidateBackgroundStyles.containsKey(candidate)"))
        assertTrue(resourceHooks.contains("candidateTextStyles.containsKey(candidate)"))
        assertTrue(resourceHooks.contains("return registered"))
        assertTrue(resourceHooks.contains("resolveCandidateTextStyle(param.thisObject)?.color"))
        assertTrue(resourceHooks.contains("WeTypeSettings.getCandidateTextColorXposed(resources, firstCandidate)"))
        assertTrue(resourceHooks.contains("resolveKotlinPropertyGetter(owner, \"textColor\")"))
        assertTrue(resourceHooks.contains("method.name == \"getTextColor\" || method.name == \"resolveTextColor\""))
        assertTrue(resourceHooks.contains("it.name == \"D0\""))
        assertFalse(resourceHooks.contains("resolveCandidateSpecialTextColorMethod"))
        assertFalse(resourceHooks.contains("resolveCandidateColorCompanionMethod"))
        assertFalse(resourceHooks.contains("CANDIDATE_WITH_EXTRA_COMPANION_CLASS"))
        assertFalse(resourceHooks.contains("hookCandidateTextDrawScope()"))
        assertFalse(resourceHooks.contains("candidateTextDrawContext"))
        val candidateGroup = settings.substringAfter("searchCardAnchor(\"appearance-candidate\")")
            .substringBefore("searchCardAnchor(\"appearance-expanded-candidate\")")
        val colorBorderGroup = settings.substringAfter("searchCardAnchor(\"appearance-color-border\")")
            .substringBefore("searchCardAnchor(\"appearance-logo-font\")")
        listOf(
            "ActionConfig.KEY_UI_CANDIDATE_COLOR_LIGHT",
            "ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT",
            "ActionConfig.KEY_UI_CANDIDATE_COLOR_DARK",
            "ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK"
        ).forEach { key ->
            assertTrue("candidate text color row missing from candidate group: $key", candidateGroup.contains(key))
            assertFalse("candidate text color row leaked into color/border group: $key", colorBorderGroup.contains(key))
        }
        assertTrue(candidateGroup.contains("\"首选词文本颜色\""))
        assertTrue(candidateGroup.contains("\"普通候选词文本颜色\""))
        assertTrue(candidateGroup.contains("ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN"))
        assertTrue(candidateGroup.contains("\"普通候选词背景左边距\""))
        assertTrue(candidateGroup.contains("saveAppearanceRuntimeSettings()"))
    }

    @Test fun explicitAppearanceIntsAreNeverReplacedByDynamicDefaults() {
        val block = actionConfig.substringAfter("static int getIntForHook(String key, int defaultValue)")
            .substringBefore("static long getLongForHook")
        assertTrue(block.contains("return getDirectIntForHook(key, defaultValue);"))
        assertTrue(block.contains("return getModuleIntForHook(key, defaultValue);"))
        assertTrue(block.contains("return dynamicIntDefaultForHook(key, defaultValue);"))
        assertFalse(block.contains("resolveDefaultIntForHook"))
        assertFalse(actionConfig.contains("isStaticDefaultInt("))
    }

    @Test fun hostCompatibilityUsesTypedSemanticResourcesAndCachedStructuralDiscovery() {
        assertTrue(resourceHooks.contains("private fun <T> resolveResourceIds("))
        assertTrue(resourceHooks.contains("expectedType: String"))
        assertTrue(resourceHooks.contains("isCompatibleHostResourceId(id, expectedType)"))
        assertTrue(resourceHooks.contains("val cacheKey = \"\${expectedType.orEmpty()}:\$fieldName\""))
        assertTrue(resourceHooks.contains("private fun hostResourceClassCandidates()"))
        assertTrue(resourceHooks.contains("hostResourceClassCandidatesCache"))
        assertTrue(resourceHooks.contains("hostDexClassNamesCache"))
        assertTrue(resourceHooks.contains("getResourcePackageName(resId) == WETYPE_RESOURCE_PACKAGE"))
        assertTrue(resourceHooks.contains("resources.getResourceTypeName(resId) == expectedType"))
        assertFalse(resourceHooks.contains("loadClassOrNull(\"com.tencent.wetype.plugin.hld.s\") ?: return"))
        assertTrue(resourceHooks.contains("private fun isToolbarItemContainer(view: View): Boolean"))
        assertTrue(resourceHooks.contains("getResourceEntryName(id) == TOOLBAR_ITEM_CONTAINER_ID_NAME"))
        assertTrue(resourceHooks.contains("private fun resolveFloatViewOutlineOwnerClass(classLoader: ClassLoader)"))
        assertTrue(resourceHooks.contains("best.third >= 10 && best.third > secondScore"))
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
        assertTrue(resourceHooks.contains("resolveKotlinPropertySetter(candidateViewClass, \"cornerSize\")"))
        assertTrue(resourceHooks.contains("candidateViewClass.getDeclaredField(\"g\")"))
        assertTrue(resourceHooks.contains("resolveCandidateBackgroundColorResolvers(candidateViewClass)"))
        assertTrue(resourceHooks.contains("resolveKotlinPropertyGetter(owner, \"backgroundColor\")"))
        assertTrue(resourceHooks.contains("CandidateAppearanceScopePolicy.backgroundColorResolverPriority(method.name)"))
        assertTrue(resourceHooks.contains("Modifier.isPrivate(method.modifiers)"))
        assertTrue(resourceHooks.contains("method.parameterTypes.isEmpty()"))
        val backgroundResolver = resourceHooks.substringAfter("private fun resolveCandidateBackgroundColorResolvers(owner: Class<*>): List<Method>")
            .substringBefore("fun hookCandidateBackgroundLeftMargin()")
        assertFalse(backgroundResolver.contains("singleOrNull()"))
        assertTrue(backgroundResolver.contains("distinct()"))
        assertFalse(resourceHooks.contains("candidateBackgroundDrawReplacementHookInstalled"))
        assertFalse(resourceHooks.contains("hookCandidateBackgroundDrawReplacement"))
        assertFalse(resourceHooks.contains("candidateBackgroundPaint"))
        assertFalse(resourceHooks.contains("canvas.drawRoundRect(RectF(rect), radius, radius, paint)"))
        assertTrue(resourceHooks.contains("candidateBackgroundLeftMarginHookInstalled"))
        assertTrue(resourceHooks.contains("candidatePinyinLeftMarginHookInstalled"))
    }

    @Test fun candidateAppearanceScopeIsFailClosedAroundSymbolsAndExpandControls() {
        assertTrue(
            CandidateAppearanceScopePolicy.acceptsCandidateItemContainer(
                idMatches = true,
                resourceEntryName = "candidate_item_container_rl",
                isTextView = false
            )
        )
        assertFalse(
            CandidateAppearanceScopePolicy.acceptsCandidateItemContainer(
                idMatches = true,
                resourceEntryName = "symbol_top_row",
                isTextView = false
            )
        )
        assertFalse(
            CandidateAppearanceScopePolicy.rejectsViewHint(
                className = "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
                resourceEntryName = "candidate_item_container_rl"
            )
        )
        listOf(
            "number_symbol_bar",
            "symbol_top_row",
            "custom_toolbar_item_container_view",
            "candidate_expand_icon",
            "candidate_more_arrow"
        ).forEach { entry ->
            assertTrue("must reject $entry", CandidateAppearanceScopePolicy.rejectsViewHint(null, entry))
        }
        assertTrue(CandidateAppearanceScopePolicy.acceptsBackgroundColorResolverName("backgroundColor"))
        assertTrue(CandidateAppearanceScopePolicy.acceptsBackgroundColorResolverName("resolveBackgroundColor"))
        assertTrue(CandidateAppearanceScopePolicy.acceptsBackgroundColorResolverName("k"))
        assertFalse(CandidateAppearanceScopePolicy.acceptsBackgroundColorResolverName("a"))
        assertTrue(
            CandidateAppearanceScopePolicy.backgroundColorResolverPriority("backgroundColor") <
                CandidateAppearanceScopePolicy.backgroundColorResolverPriority("k")
        )

        val allowed = CandidateAppearanceScopePolicy.acceptsCandidateTree(
            classNamesFromSelfToRoot = sequenceOf(
                "com.tencent.wetype.plugin.hld.candidate.selfdraw.selfview.CandidateItem",
                "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
            ),
            resourceEntryNamesFromSelfToRoot = sequenceOf("candidate_item_container_rl", null),
            candidateViewClass = "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
            candidateScrollViewClass = "com.tencent.wetype.plugin.hld.candidate.selfdraw.scrollview.SelfDrawScrollView"
        )
        val symbolRail = CandidateAppearanceScopePolicy.acceptsCandidateTree(
            classNamesFromSelfToRoot = sequenceOf(
                "com.tencent.wetype.plugin.hld.keyboard.symbol.SymbolTopRow",
                "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView"
            ),
            resourceEntryNamesFromSelfToRoot = sequenceOf("symbol_top_row", null),
            candidateViewClass = "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
            candidateScrollViewClass = "com.tencent.wetype.plugin.hld.candidate.selfdraw.scrollview.SelfDrawScrollView"
        )
        assertTrue(allowed)
        assertFalse(symbolRail)
    }

    @Test fun appearanceCardSwitchesAreIndependentFromExpandIcon() {
        val group = settings.substringAfter("private fun ExpandableSettingsGroup(")
            .substringBefore("private fun LockedSettingsGroup(")
        assertTrue(group.contains("AppearanceSectionSwitch(") || settings.contains("AppearanceSectionSwitch("))
        assertFalse(group.contains(".fillMaxWidth()\n                    .clickable(onClick = onToggle)"))
        assertTrue(group.contains(".clickable(role = Role.Button, onClick = onToggle)"))
        assertTrue(group.contains("trailingContent?.invoke()"))
        assertFalse(group.contains("FilledTonalIconButton("))
        assertTrue(group.contains("painterResource(R.drawable.ic_expand_line)"))
        assertTrue(group.contains("graphicsLayer { rotationZ = if (expanded) 180f else 0f }"))
    }

    @Test fun xposedCandidateAndExpandedColorsResolveDynamicExpressionsFromRemotePrefs() {
        assertTrue(runtimeSettings.contains("private fun readSnapshotXposedResolved(resources: Resources?): Snapshot"))
        assertTrue(runtimeSettings.contains("val prefs = synchronized(xposedPrefsLock) { getRemotePrefsLocked() }"))
        assertTrue(runtimeSettings.contains("resolveDynamicColorExpressions(resources, prefs)"))
        assertTrue(runtimeSettings.contains("DynamicColorExpression.resolvePreference(resources, prefs, key, fallback)"))
        assertTrue(runtimeSettings.contains("readSnapshotXposedResolved(context.resources).expandedCandidateStyle"))
        assertFalse(runtimeSettings.contains("readSnapshotXposed().resolveExpandedCandidateExpressions(context)"))
    }

    @Test fun runtimeSyncOverridesExpressionAlphaWithoutInvalidQueries() {
        val settingsActivity = File("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt").readText()
        assertTrue(settingsActivity.contains("DynamicColorExpression.withAlphaOverride(expression, alpha)"))
        assertFalse(settingsActivity.contains("\"\${canonical}\${sep}alpha=\${alpha}\""))
    }

    @Test fun candidateHotReloadRebuildsOnlyBoundCandidateStyles() {
        val reload = resourceHooks.substringAfter("fun onAppearanceRuntimeReloaded()")
            .substringBefore("/**")
        assertTrue(reload.contains("candidateBackgroundStyles.clear()"))
        assertTrue(reload.contains("candidateTextStyles.clear()"))
        assertTrue(reload.contains("candidateStyleResources.clear()"))
        assertFalse(reload.contains("candidateBoundItemPositions.clear()"))
    }

    @Test fun candidateSettingKeysArePersistedAndBroadcastWithRuntimeDefaults() {
        val persisted = runtimeSettings.substringAfter("private fun SharedPreferences.containsAnyPersistedSetting(): Boolean")
            .substringBefore("return WeTypeAppearanceColorGroups.groups.any")
        assertTrue(persisted.contains("contains(KEY_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT)"))
        assertTrue(persisted.contains("contains(KEY_NORMAL_CANDIDATE_TEXT_COLOR_DARK)"))

        val defaults = File("src/main/java/com/kevcore/wetyper/HostRuntimeDefaultsBridge.kt").readText()
            .substringAfter("private fun WeTypeSettings.Snapshot.toActionDefaultsBundle(context: Context): Bundle")
            .substringBefore("\n    }\n}")
        val runtimeSync = settings.substringAfter("private fun syncPersonalizationPrefs(")
        listOf(
            "ActionConfig.KEY_UI_KEY_CORNER_RADIUS",
            "ActionConfig.KEY_UI_CANDIDATE_BG_CORNER",
            "ActionConfig.KEY_UI_CANDIDATE_BG_LEFT_MARGIN",
            "ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_CORNER",
            "ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN",
            "ActionConfig.KEY_UI_CANDIDATE_PINYIN_LEFT_MARGIN",
            "ActionConfig.KEY_UI_CANDIDATE_PINYIN_TOP_PADDING",
            "ActionConfig.KEY_UI_CANDIDATE_PINYIN_BOTTOM_PADDING",
            "ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_LIGHT",
            "ActionConfig.KEY_UI_NORMAL_CANDIDATE_COLOR_DARK"
        ).forEach { key ->
            assertTrue("missing runtime defaults bridge key: $key", defaults.contains(key))
        }
        listOf(
            "\"candidate_color_light\"",
            "\"candidate_color_dark\"",
            "\"normal_candidate_color_light\"",
            "\"normal_candidate_color_dark\"",
            "\"candidate_background_color_light\"",
            "\"candidate_background_color_dark\"",
            "\"normal_candidate_background_color_light\"",
            "\"normal_candidate_background_color_dark\"",
            "\"normal_candidate_background_left_margin_dp\"",
            "ActionConfig.KEY_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN",
            "ActionConfig.DEFAULT_UI_NORMAL_CANDIDATE_BG_LEFT_MARGIN"
        ).forEach { key ->
            assertTrue("missing candidate runtime sync key: $key", runtimeSync.contains(key))
        }
    }
}
