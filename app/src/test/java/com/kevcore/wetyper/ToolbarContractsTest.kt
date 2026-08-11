package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Source: ToolbarDrawableTintContractTest.kt
class ToolbarDrawableTintContractTest {
    private val root = File(System.getProperty("user.dir") ?: ".")
    private fun source(path: String) = File(root, path).readText()
    @Test fun resourceHookIsWhitelistAndToolbarScopeBound() {
        val hook = source("src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt")
        assertTrue(hook.contains("private fun isToolbarItemContainer(view: View): Boolean"))
        assertTrue(hook.contains("return isToolbarItemContainerByStructure(view)"))
        assertTrue(hook.contains("if (isToolbarItemContainer(view)) bindToolbarItemContainer(view)"))
        assertTrue(hook.contains("ViewCompat.setBackgroundTintList(view, toolbarHostLogoTintList(argb))"))
        assertTrue(hook.contains("setBackgroundResource"))
        assertTrue(hook.contains("\"setBackground\", Drawable::class.java"))
        assertFalse(hook.contains("applyToolbarIconBackgroundOpacity"))
        assertFalse(hook.contains("imageView.imageTintList = toolbarHostLogoTintList"))
    }
    @Test fun fullLightDarkBackgroundSettingsAreWired() {
        val config = source("src/main/java/com/kmodules/wxswipe/ActionConfig.java")
        val settings = source("src/main/java/com/kmodules/wxswipe/SettingsActivity.kt")
        val runtime = source("src/main/java/com/xposed/wetypehook/wetyper/settings/WetyperSettings.kt")
        listOf("BG_COLOR_LIGHT", "BG_COLOR_DARK", "BG_ALPHA_LIGHT", "BG_ALPHA_DARK",
        ).forEach {
            assertTrue(config.contains("KEY_UI_TOOLBAR_ICON_$it"))
        }
        assertTrue(settings.contains("工具栏图标背景"))
        assertTrue(settings.contains("copyAppearanceKeyPairs(prefs, toolbarIconAppearanceKeys(fromDark), toolbarIconAppearanceKeys(toDark))"))
        assertTrue(settings.contains("includeToolbar = false"))
        assertTrue(settings.contains("clearPopupAppearanceMode"))
        assertTrue(settings.contains("toolbarIconAppearanceKeys(false).plus(toolbarIconAppearanceKeys(true))"))
        assertTrue(settings.contains("copyRawPreference(colorKey).copyRawPreference(alphaKey)"))
        assertTrue(settings.contains("putInt(ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY"))
        val toolbarCard = settings.substringAfter("searchCardAnchor(\"appearance-toolbar-icon\")")
            .substringBefore("searchCardAnchor(\"appearance-bottom-bar\")")
        val keyToolbarCard = settings.substringAfter("searchCardAnchor(\"appearance-key-toolbar\")")
            .substringBefore("layoutId(\"appearance-color-border\")")
        assertTrue(toolbarCard.contains("ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY"))
        assertFalse(keyToolbarCard.contains("ActionConfig.KEY_UI_TOOLBAR_ICON_BG_OPACITY"))
        assertTrue(runtime.contains("resolveToolbarDrawableArgbXposed"))
        val legacyOpacity = runtime.substringAfter("fun getToolbarIconBgOpacityXposed(): Int")
            .substringBefore("fun getCandidatePinyinLeftMarginDpXposed()")
        assertTrue(legacyOpacity.contains("ModernActionSettings.isToolbarIconAppearanceEnabled()"))
        assertFalse(legacyOpacity.contains("ModernActionSettings.isKeyToolbarAppearanceEnabled()"))
        assertTrue(runtime.contains("private fun Snapshot.resolveXposedPaints("))
        assertTrue(runtime.contains("toolbarBackgroundLightArgb = resolveOptionalToolbarPaintArgb("))
        assertTrue(runtime.contains("legacyToolbarBackgroundAlpha = parseDynamicAlphaExpression("))
        val resolver = runtime.substring(
            runtime.indexOf("fun resolveToolbarDrawableArgbXposed("),
            runtime.indexOf("private fun resolveOptionalPopupPaintArgb(")
        )
        assertFalse(resolver.contains("getRemotePrefsLocked()"))
        assertFalse(resolver.contains("prefs.all"))
        assertFalse(resolver.contains("resolveOptionalPopupPaintArgb("))
        assertFalse(settings.contains("KEY_UI_TOOLBAR_ICON_FG_COLOR"))
        assertFalse(settings.contains("KEY_UI_TOOLBAR_ICON_FG_ALPHA"))
        assertFalse(runtime.contains("applyToolbarIconForeground"))
    }
}

// Source: ToolbarDrawableTintPolicyTest.kt
class ToolbarDrawableTintPolicyTest {
    @Test fun whitelistRequiresDrawableOrMipmapAndVerifiedToolbarIconPrefix() {
        assertTrue(ToolbarDrawableTintPolicy.isToolbarCandidate(
            ToolbarDrawableTintPolicy.ResourceIdentity("drawable", "icon_toolbar_clipboard")
        ))
        assertTrue(ToolbarDrawableTintPolicy.isToolbarCandidate(
            ToolbarDrawableTintPolicy.ResourceIdentity("mipmap", "icon_custom_toolbar_more")
        ))
        assertFalse(ToolbarDrawableTintPolicy.isToolbarCandidate(
            ToolbarDrawableTintPolicy.ResourceIdentity("color", "icon_toolbar_more")
        ))
        assertFalse(ToolbarDrawableTintPolicy.isToolbarCandidate(
            ToolbarDrawableTintPolicy.ResourceIdentity("drawable", "toolbar_icon_clipboard")
        ))
        assertFalse(ToolbarDrawableTintPolicy.isToolbarCandidate(
            ToolbarDrawableTintPolicy.ResourceIdentity("drawable", "icon_app_setting_custom_toolbar")
        ))
        assertFalse(ToolbarDrawableTintPolicy.isToolbarCandidate(
            ToolbarDrawableTintPolicy.ResourceIdentity("drawable", "icon_setup_custom_toolbar")
        ))
        assertFalse(ToolbarDrawableTintPolicy.isToolbarCandidate(
            ToolbarDrawableTintPolicy.ResourceIdentity("drawable", "feedback_toolbar_banner", "assets/feedback/toolbar.png")
        ))
    }
    @Test fun scopeAndConfirmedLayerAreBothMandatory() {
        val id = ToolbarDrawableTintPolicy.ResourceIdentity("drawable", "icon_toolbar_send")
        assertFalse(ToolbarDrawableTintPolicy.shouldTint(id, false, true))
        assertFalse(ToolbarDrawableTintPolicy.shouldTint(id, true, false))
        assertTrue(ToolbarDrawableTintPolicy.shouldTint(id, true, true))
    }
    @Test fun stateColorsPreserveRgbAndOnlyReduceDisabledAlpha() {
        val values = ToolbarDrawableTintPolicy.stateTintColors(0xCC123456.toInt())
        assertEquals(3, values.size)
        assertEquals(0x00123456, values[0] and 0x00ffffff)
        assertEquals(0xCC123456.toInt(), values[1])
        assertEquals(0xCC123456.toInt(), values[2])
        assertTrue((values[0] ushr 24) < (values[1] ushr 24))
    }
}

// Source: ToolbarHitGeometryTest.kt
class ToolbarHitGeometryTest {
    @Test
    fun realLogoAndFirstToolRectsDoNotOverlapAndBoundaryBelongsToTool() {
        val logo = floatArrayOf(12f, 8f, 60f, 56f)
        val firstTool = floatArrayOf(60f, 8f, 108f, 56f)
        assertTrue(ToolbarHitGeometry.containsHalfOpen(logo[0], logo[1], logo[2], logo[3], 59.999f, 30f))
        assertFalse(ToolbarHitGeometry.containsHalfOpen(logo[0], logo[1], logo[2], logo[3], 60f, 30f))
        assertTrue(ToolbarHitGeometry.containsHalfOpen(firstTool[0], firstTool[1], firstTool[2], firstTool[3], 60f, 30f))
        assertEquals(1, ToolbarHitGeometry.firstRealChildHit(listOf(logo, firstTool), 60f, 30f))
    }
    @Test
    fun splitGapFailsClosedInsteadOfSelectingEitherNeighbour() {
        val leftLogo = floatArrayOf(0f, 0f, 48f, 48f)
        val rightTool = floatArrayOf(280f, 0f, 328f, 48f)
        assertEquals(null, ToolbarHitGeometry.firstRealChildHit(listOf(leftLogo, rightTool), 160f, 24f))
    }
}

// Source: ToolbarHostLogoPolicyTest.kt
class ToolbarHostLogoPolicyTest {
    private fun identity(
        viewId: Int = ToolbarHostLogoPolicy.LOGO_VIEW_ID,
        parentId: Int? = ToolbarHostLogoPolicy.LOGO_PARENT_ID,
        ancestors: List<String> = listOf(ToolbarHostLogoPolicy.CANDIDATE_VIEW_CLASS)
    ) = ToolbarHostLogoPolicy.Identity(viewId, parentId, ancestors)
    @Test fun exactHostIdentityRequiresViewDirectParentAndCandidateAncestor() {
        assertTrue(ToolbarHostLogoPolicy.isExactHostLogo(identity()))
        assertFalse(ToolbarHostLogoPolicy.isExactHostLogo(identity(viewId = 1)))
        assertFalse(ToolbarHostLogoPolicy.isExactHostLogo(identity(parentId = 1)))
        assertFalse(ToolbarHostLogoPolicy.isExactHostLogo(identity(ancestors = emptyList())))
        assertFalse(ToolbarHostLogoPolicy.isExactHostLogo(identity(
            ancestors = listOf("com.tencent.wetype.plugin.hld.keyboard.SomeOtherView")
        )))
    }
    @Test fun candidateViewSubclassAncestorStillCountsForCurrentHostIdentity() {
        assertTrue(
            ToolbarHostLogoPolicy.isExactHostLogo(
                identity(ancestors = listOf("com.tencent.wetype.plugin.hld.candidate.ImeCandidateViewProxy"))
            )
        )
    }
    @Test fun onlyOfficial352HostLogoDrawablesAreRecognized() {
        listOf("ime_logo_green", "ime_logo_green_dark", "icon_logo_grey", "icon_logo_grey_dark")
            .forEach { assertTrue(it, ToolbarHostLogoPolicy.isHostLogoDrawable(it)) }
        assertFalse(ToolbarHostLogoPolicy.isHostLogoDrawable("icon_toolbar_logo"))
        assertFalse(ToolbarHostLogoPolicy.isHostLogoDrawable("custom_logo"))
        assertFalse(ToolbarHostLogoPolicy.isHostLogoDrawable(null))
    }
    @Test fun composedAndStateTintsRetainRgbAndRepresentAllSixStates() {
        val argb = ToolbarHostLogoPolicy.composeArgb(0x7f123456, 204)
        assertEquals(0xcc123456.toInt(), argb)
        val colors = ToolbarHostLogoPolicy.stateTintColors(argb)
        assertEquals(6, colors.size)
        colors.forEach { assertEquals(0x00123456, it and 0x00ffffff) }
        assertTrue((colors[0] ushr 24) < (colors[1] ushr 24))
        assertTrue((colors[1] ushr 24) < (colors[2] ushr 24))
        assertArrayEquals(intArrayOf(argb, argb, argb, argb), colors.copyOfRange(2, 6))
    }
}

// Source: ToolbarHostLogoSourceContractTest.kt
class ToolbarHostLogoSourceContractTest {
    private val source = File(
        System.getProperty("user.dir"),
        "src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperResourceHooks.kt"
    ).readText()
    private val mainHook = File(
        System.getProperty("user.dir"),
        "src/main/java/com/xposed/wetypehook/MainHook.kt"
    ).readText()
    @Test fun runtimeUsesOfficial352ThreePartIdentityForEveryLogoEntryPath() {
        assertTrue(source.contains("resolveHostResourceId(\"logo_iv\", \"id\", WETYPE_ID_R_CLASS)"))
        assertTrue(source.contains("\"logo_container_rl\","))
        assertTrue(source.contains("ToolbarHostLogoPolicy.isExactHostLogo("))
        assertTrue(source.contains("ToolbarHostLogoPolicy.Identity(imageView.id, parent?.id, ancestors)"))
        assertFalse(source.contains("imageView.id == logoIvId"))
        assertTrue(source.contains("if (!isToolbarHostLogoView(imageView)) return"))
        assertTrue(source.contains("if (!isToolbarHostLogoView(imageView)) return false"))
        assertTrue(source.contains("if (isToolbarHostLogoView(imageView)) ensureToolbarLogoBeforeDraw(imageView)"))
        assertTrue(source.contains("if (isToolbarHostLogoView(imageView)) scheduleToolbarLogoReapply(imageView)"))
    }
    @Test fun leftLogoReusesExistingToolbarPrefsAndPreservesHostNavigationOwnership() {
        val logoTint = source.substringAfter("private fun applyToolbarHostLogoTints")
            .substringBefore("private fun createCustomToolbarLogoDrawable")
        assertTrue(logoTint.contains("resolveToolbarDrawableArgbXposed("))
        assertTrue(logoTint.contains("background = true"))
        assertFalse(source.contains("imageView.imageTintList = toolbarHostLogoTintList(foregroundArgb)"))
        assertTrue(source.contains("directParent.backgroundTintList = toolbarHostLogoTintList(backgroundArgb)"))
        assertTrue(source.contains("drawable !is CustomToolbarLogoDrawable"))
        assertTrue(source.contains("nativeToolbarHostLogoStates[imageView] = ToolbarHostLogoState"))
        val logoSection = source.substringAfter("fun hookKeyboardLogo()").substringBefore("private fun hookSettingsBackButtonBackgroundAlpha")
        assertFalse(logoSection.contains("setOnClickListener"))
        assertFalse(logoSection.contains("performClick"))
        assertFalse(logoSection.contains("setCurrentItem"))
        assertFalse(logoSection.contains("popBackStack"))
    }
    @Test fun logoReapplyRestoresVisibilityAfterHideModeIsTurnedOff() {
        assertTrue(source.contains("private fun reapplyToolbarLogo"))
        assertTrue(source.contains("private fun ensureToolbarLogoBeforeDraw"))
        assertTrue(source.contains("imageView.visibility = View.INVISIBLE"))
        assertTrue(source.contains("imageView.visibility = View.VISIBLE"))
    }
    @Test fun api102HotReloadRestoresHostLogoBeforeRetiringResourceHooks() {
        assertTrue(source.contains("fun prepareForHotReload()"))
        assertTrue(source.contains("nativeToolbarHostLogoStates.entries.toList().also { nativeToolbarHostLogoStates.clear() }"))
        assertTrue(source.contains("state.resourceId?.let(imageView::setImageResource)"))
        assertTrue(source.contains("clearToolbarHostLogoForegroundTint(imageView)"))
        val hotReload = mainHook.substringAfter("fun prepareForHotReload()").substringBefore("fun rememberEmbeddedModuleCandidate")
        assertTrue(hotReload.indexOf("WeTypeResourceHooks.prepareForHotReload()") <
            hotReload.indexOf("invalidateModuleResources()"))
    }
}
