package com.kevcore.wetyper

import java.io.File
import org.junit.Assert.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Source: ExpandedCandidateAdaptiveCornerContractTest.kt
class ExpandedCandidateAdaptiveCornerContractTest {
    private val hook = File("src/main/java/com/kevcore/wetyper/ModernExpandedCandidateHooks.kt").readText()
    private val reload = File("src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt").readText()
    @Test fun measuredGeometryIsReappliedAfterLayoutAttachBindAndThemeChanges() {
        assertTrue(hook.contains("method.name == \"onLayout\""))
        assertTrue(hook.contains("scheduleRootPolish(root, wordGridIdName, \"layout\")"))
        assertTrue(hook.contains("\"finish_inflate\" else \"attach\""))
        assertTrue(hook.contains("scheduleRootPolish(root, wordGridIdName, \"root_bind\")"))
        assertTrue(hook.contains("scheduleRootPolish(root, wordGridIdNameFor(root), \"item_bind\")"))
        assertTrue(hook.contains("scheduleRootPolish(root, wordGridIdNameFor(root), \"background_write\")"))
        assertTrue(hook.contains("applySelectedPinyinSeparator(root, \"expanded_mode\")"))
        assertTrue(hook.contains("fun onThemeConfigReload()"))
        assertTrue(hook.contains("\"theme_reload\""))
        assertTrue(reload.contains("ModernExpandedCandidateHooks.onThemeConfigReload()"))
    }
    @Test fun adaptiveRoundingStaysOnVerifiedExpandedControlsOnly() {
        assertTrue(hook.contains("ExpandedCandidateIdentityPolicy.Region.DeleteKey"))
        assertTrue(hook.contains("ExpandedCandidateIdentityPolicy.Region.StrokeItem"))
        assertTrue(hook.contains("ExpandedCandidateIdentityPolicy.Region.PinyinItem"))
        assertTrue(hook.contains("ExpandedCandidateIdentityPolicy.Region.PinyinRail"))
        assertTrue(hook.contains("ExpandedCandidateIdentityPolicy.Region.ModeControls"))
        assertFalse(hook.contains("ExpandedCandidateIdentityPolicy.Region.WordItem\n            )"))
        assertTrue(hook.contains("root.javaClass.name != S6_ROOT && root.javaClass.name != T9_ROOT"))
        assertFalse(hook.contains("ImeCandidateView"))
    }
}
// Source: ExpandedCandidateCornerPolicyTest.kt
class ExpandedCandidateCornerPolicyTest {
    private val delete = ExpandedCandidateIdentityPolicy.Region.DeleteKey
    @Test fun maximumSettingUsesExactGeometricCapForTrueCircle() {
        val result = ExpandedCandidateCornerPolicy.resolve(delete, 128f, 18f, 3f, 96, 96)
        assertEquals(48f, result.radiusPx, 0.001f)
        assertEquals(ExpandedCandidateCornerPolicy.Shape.CompactCircle, result.shape)
        assertTrue(result.measured)
    }
    @Test fun intermediateSettingsInterpolateMonotonicallyFromBaselineToCap() {
        val baseline = ExpandedCandidateCornerPolicy.resolve(delete, 18f, 18f, 1f, 80, 80).radiusPx
        val middle = ExpandedCandidateCornerPolicy.resolve(delete, 73f, 18f, 1f, 80, 80).radiusPx
        val maximum = ExpandedCandidateCornerPolicy.resolve(delete, 128f, 18f, 1f, 80, 80).radiusPx
        assertEquals(18f, baseline, 0.001f)
        assertTrue(middle > baseline)
        assertTrue(maximum > middle)
        assertEquals(40f, maximum, 0.001f)
    }
    @Test fun longSelectedOrSearchPinyinRowBecomesPillNotCircle() {
        val result = ExpandedCandidateCornerPolicy.resolve(
            ExpandedCandidateIdentityPolicy.Region.PinyinRail,
            128f,
            27f,
            1f,
            240,
            48
        )
        assertEquals(24f, result.radiusPx, 0.001f)
        assertEquals(ExpandedCandidateCornerPolicy.Shape.LongPill, result.shape)
    }
    @Test fun zeroAndUnmeasuredInputsFailSafeWithoutInventingGeometry() {
        val zero = ExpandedCandidateCornerPolicy.resolve(delete, 0f, 18f, 2f, 96, 96)
        assertEquals(0f, zero.radiusPx, 0.001f)
        val unmeasured = ExpandedCandidateCornerPolicy.resolve(delete, 128f, 18f, 2f, 0, 96)
        assertEquals(256f, unmeasured.radiusPx, 0.001f)
        assertFalse(unmeasured.measured)
        assertEquals(ExpandedCandidateCornerPolicy.Shape.Fixed, unmeasured.shape)
    }
    @Test fun ordinaryHorizontalCandidateRowAndWordCellsAreNotAdaptive() {
        assertFalse(ExpandedCandidateCornerPolicy.isAdaptiveRegion(null))
        assertFalse(ExpandedCandidateCornerPolicy.isAdaptiveRegion(ExpandedCandidateIdentityPolicy.Region.WordItem))
        assertFalse(ExpandedCandidateCornerPolicy.isAdaptiveRegion(ExpandedCandidateIdentityPolicy.Region.WordGrid))
        assertTrue(ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow(
            "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
            "candidate_container_rv"
        ))
        val fixed = ExpandedCandidateCornerPolicy.resolve(
            ExpandedCandidateIdentityPolicy.Region.WordItem,
            128f,
            12f,
            2f,
            50,
            50
        )
        assertEquals(256f, fixed.radiusPx, 0.001f)
        assertEquals(ExpandedCandidateCornerPolicy.Shape.Fixed, fixed.shape)
    }
}
// Source: ExpandedCandidateResolverTest.kt
class ExpandedCandidateResolverTest {
    open class Holder
    open class AdapterBase
    class FakeContext
    class Adapter33(context: FakeContext, list: ArrayList<String>, first: Int, second: Int) : AdapterBase() {
        fun bind(holder: Holder, position: Int) { Unit }
    }
    class Grid33 { fun getAdapter(): Adapter33? = null }
    class Adapter34(context: FakeContext, list: ArrayList<String>, first: Int, second: Int) : AdapterBase() {
        fun a(holder: Holder, position: Int) { Unit }
    }
    class Grid34 { @Suppress("unused") private val owner: Adapter34? = null }
    class Adapter35(context: FakeContext, list: ArrayList<String>, first: Int, second: Int) : AdapterBase() {
        fun onBindViewHolder(holder: Holder, position: Int) { Unit }
    }
    class Grid35
    class OtherAdapter(context: FakeContext, list: ArrayList<String>, first: Int, second: Int) : AdapterBase() {
        fun bind(holder: Holder, position: Int) { Unit }
    }
    class AmbiguousGrid {
        fun getAdapter(): Adapter33? = null
        fun getMAdapter(): OtherAdapter? = null
    }
    private val loader = javaClass.classLoader!!
    private val prefix = "com.kevcore.wetyper."
    @Before fun clear() = ExpandedCandidateResolver.clearCacheForTests()
    @Test fun simulated33UsesStableSemanticGetter() {
        val result = resolve("3.3.0", "33", Grid33::class.java)
        assertEquals(Adapter33::class.java, result?.adapterClass)
        assertEquals(ExpandedCandidateResolver.Path.SEMANTIC, result?.path)
    }
    @Test fun simulated34UsesUniqueOwnedStructuralShape() {
        val result = resolve("3.4.0", "34", Grid34::class.java)
        assertEquals(Adapter34::class.java, result?.adapterClass)
        assertEquals(ExpandedCandidateResolver.Path.STRUCTURAL, result?.path)
    }
    @Test fun simulated35UsesExactNameOnlyForVerifiedVersion() {
        val exact = listOf(ExpandedCandidateResolver.ExactAdapterFallback("3.5.2", Adapter35::class.java.name))
        assertNull(resolve("3.5.1", "35-old", Grid35::class.java, exact))
        val result = resolve("3.5.2", "35", Grid35::class.java, exact)
        assertEquals(Adapter35::class.java, result?.adapterClass)
        assertEquals(ExpandedCandidateResolver.Path.EXACT_FALLBACK, result?.path)
    }
    @Test fun ambiguousCoherentSemanticMatchesAreRejected() {
        assertNull(resolve("3.4.0", "ambiguous", AmbiguousGrid::class.java))
    }
    @Test fun cacheIncludesHostAndModuleIdentity() {
        resolve("3.3.0", "cache", Grid33::class.java)
        resolve("3.3.0", "cache", Grid33::class.java)
        assertEquals(1, ExpandedCandidateResolver.cacheEntryCountForTests())
        resolve("3.3.1", "cache", Grid33::class.java)
        assertEquals(2, ExpandedCandidateResolver.cacheEntryCountForTests())
        val changedModule = ExpandedCandidateResolver.HostIdentity("3.3.1", 331, 2, "module-new")
        ExpandedCandidateResolver.resolveAdapterBinding(loader, changedModule, "cache", Grid33::class.java, prefix, Holder::class.java, emptyList())
        assertEquals(3, ExpandedCandidateResolver.cacheEntryCountForTests())
    }
    private fun resolve(
        version: String,
        role: String,
        grid: Class<*>,
        exact: List<ExpandedCandidateResolver.ExactAdapterFallback> = emptyList()
    ) = ExpandedCandidateResolver.resolveAdapterBinding(
        loader,
        ExpandedCandidateResolver.HostIdentity(version, version.hashCode().toLong(), 1, "module"),
        role,
        grid,
        prefix,
        Holder::class.java,
        exact
    )
}
// Source: ExpandedCandidateRuntimePolicyTest.kt
class ExpandedCandidateRuntimePolicyTest {
    private val hook = File("src/main/java/com/kevcore/wetyper/ModernExpandedCandidateHooks.kt").readText()
    private val s6 = "com.tencent.wetype.plugin.hld.keyboard.S6AlternativeWordsKeyboard"
    private val t9 = "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordsPanel"
    @Test fun exactOfficial352IdentitiesFailClosed() {
        assertTrue(ExpandedCandidateIdentityPolicy.isVerifiedRoot(s6, "a3j"))
        assertTrue(ExpandedCandidateIdentityPolicy.isVerifiedRoot(t9, null))
        assertFalse(ExpandedCandidateIdentityPolicy.isVerifiedRoot("com.tencent.wetype.plugin.hld.candidate.ImeCandidateView", "candidate_container"))
        assertFalse(ExpandedCandidateIdentityPolicy.isVerifiedWordGrid(s6, "androidx.recyclerview.widget.RecyclerView", "a5_"))
        assertTrue(ExpandedCandidateIdentityPolicy.isVerifiedWordItem(s6, "com.tencent.wetype.plugin.hld.alternative.ImeAlternativeWordGridScrollView", "cd"))
        assertFalse(ExpandedCandidateIdentityPolicy.isVerifiedWordItem(s6, "com.tencent.wetype.plugin.hld.alternative.ImeAlternativeWordGridScrollView", "ce"))
    }
    @Test fun confirmedSubregionsClassifyWithoutTextHeuristics() {
        assertEquals(ExpandedCandidateIdentityPolicy.Region.RootCarrier, ExpandedCandidateIdentityPolicy.classify(s6, "androidx.constraintlayout.widget.ConstraintLayout", "a58"))
        assertEquals(ExpandedCandidateIdentityPolicy.Region.PinyinRail, ExpandedCandidateIdentityPolicy.classify(s6, "com.tencent.wetype.plugin.hld.alternative.ImeAlternativePyScrollView", "a59"))
        assertEquals(ExpandedCandidateIdentityPolicy.Region.PinyinItem, ExpandedCandidateIdentityPolicy.classify(s6, "android.widget.RelativeLayout", "ce"))
        assertEquals(ExpandedCandidateIdentityPolicy.Region.WordItem, ExpandedCandidateIdentityPolicy.classify(s6, "android.widget.RelativeLayout", "cd"))
        assertEquals(ExpandedCandidateIdentityPolicy.Region.StrokeRail, ExpandedCandidateIdentityPolicy.classify(t9, "com.tencent.wetype.plugin.hld.alternative.strokefilter.ImeStrokeFilterView", "a_e"))
        assertEquals(ExpandedCandidateIdentityPolicy.Region.StrokeItem, ExpandedCandidateIdentityPolicy.classify(t9, "android.widget.TextView", "adg"))
        assertEquals(ExpandedCandidateIdentityPolicy.Region.ModeControls, ExpandedCandidateIdentityPolicy.classify(t9, "com.tencent.wetype.plugin.hld.candidate.TabContainerView", null))
        assertEquals(ExpandedCandidateIdentityPolicy.Region.DeleteKey, ExpandedCandidateIdentityPolicy.classify(s6, "com.tencent.wetype.plugin.hld.view.ImeKeyButton", "f6"))
    }
    @Test fun horizontalCandidateRowIsAlwaysExcluded() {
        assertTrue(ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow("com.tencent.wetype.plugin.hld.candidate.ImeCandidateView", null))
        assertTrue(ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow("androidx.recyclerview.widget.RecyclerView", "candidate_container_rv"))
        assertNull(ExpandedCandidateIdentityPolicy.classify(s6, "androidx.recyclerview.widget.RecyclerView", "candidate_container_rv"))
    }
    @Test fun verifiedBindLayoutAndOverwritePointsReapplyButFramesAndTouchesDoNot() {
        val region = ExpandedCandidateIdentityPolicy.Region.WordItem
        listOf("root_bind", "grid_bind", "item_bind", "selection_bind", "stroke_bind", "background_write", "selected_write", "child_attach").forEach {
            assertTrue(it, ExpandedCandidateIdentityPolicy.shouldReapply(region, it))
        }
        listOf("draw", "dispatchDraw", "touch", "scroll", "candidate_text").forEach {
            assertFalse(it, ExpandedCandidateIdentityPolicy.shouldReapply(region, it))
        }
        assertFalse(ExpandedCandidateIdentityPolicy.shouldReapply(null, "item_bind"))
    }
    @Test fun strokeSelectionRepaintsOnlyChangedItemWithoutPressedResidue() {
        assertTrue(hook.contains("view.post { applyStrokeItemStyle(view, \"selected_write\") }"))
        assertTrue(hook.contains("strokeItemStyleStates"))
        assertTrue(hook.contains("strokeItemAppliedDrawables"))
        assertTrue(hook.contains("item.background === strokeItemAppliedDrawables[item]"))
        assertFalse(hook.contains("parameterTypes.isNotEmpty()"))
        assertFalse(hook.contains("private fun nearestStrokeFilter(view: View): View?"))
        assertTrue(hook.contains("val selected = item.isSelected || item.isActivated"))
        assertFalse(hook.contains("val selected = item.isSelected || item.isPressed || item.isActivated"))
    }
}
// Source: ExpandedCandidateVisualLeaseContractTest.kt
class ExpandedCandidateVisualLeaseContractTest {
    private val hook = File("src/main/java/com/kevcore/wetyper/ModernExpandedCandidateHooks.kt").readText()
    private val owner = File("src/main/java/com/kevcore/wetyper/ExpandedCandidateVisualLeasePolicy.kt").readText()
    private val main = File("src/main/java/com/xposed/wetypehook/MainHook.kt").readText()
    private val lifecycleOwner = File(
        "src/main/java/com/xposed/wetypehook/wetyper/hook/WetyperAppearanceHooks.kt"
    ).readText()
    @Test fun allExpandedBackgroundWritesFlowThroughOneSharedOwner() {
        assertEquals(1, Regex("ExpandedCandidateVisualLeasePolicy<View, Drawable").findAll(hook).count())
        assertTrue(hook.contains("strokeItemAppliedDrawables"))
        assertTrue(owner.contains("readBackground(view) === lease.appliedBackground"))
        assertTrue(owner.contains("readClipToOutline(view) == lease.appliedClip"))
        assertTrue(hook.contains("Region.PinyinSeparator"))
        assertTrue(hook.contains("Region.StrokeSeparator"))
    }
    @Test fun ordinaryRowsAreExcludedAndOrdinaryNumericTransitionsRestore() {
        assertTrue(hook.contains("isHorizontalCandidateRow(view.javaClass.name, resourceEntryName(view))"))
        assertTrue(hook.contains("ordinary_or_numeric_added"))
        assertTrue(hook.contains("ordinary_or_numeric_visible"))
        assertTrue(hook.contains("S4NumberKeyboard"))
        assertTrue(hook.contains("S26PureNumberKeyboard"))
    }
    @Test fun detachHideImeLifecycleAndConfigReloadAllRestore() {
        listOf("detach", "expanded_hidden", "config_reload").forEach { assertTrue(hook.contains(it)) }
        listOf("onStartInputView", "onWindowHidden", "hideWindow", "onDestroy").forEach {
            assertTrue(lifecycleOwner.contains("ModernExpandedCandidateHooks.onImeLifecycleBoundary") && lifecycleOwner.contains(it))
        }
        assertTrue(hook.contains("restoreAllVisualLeases(reason)"))
    }
    @Test fun scopeRemainsExactAndNoSecondImeOwnerIsInstalled() {
        assertTrue(hook.contains("S6AlternativeWordsKeyboard"))
        assertTrue(hook.contains("ImeAlternativeWordsPanel"))
        assertFalse(hook.contains("InputMethodService::class.java"))
        assertFalse(main.contains("ModernExpandedCandidateHooks.onImeLifecycleBoundary"))
        assertEquals(1, Regex("private val visualLeases =").findAll(hook).count())
    }
    @Test fun leaseLogsAreBoundedAndPrivacySafe() {
        assertTrue(hook.contains("LEASE_LOG_MAX"))
        assertTrue(hook.contains("backgrounds=${'$'}{counts.backgrounds} clips=${'$'}{counts.clips} active=${'$'}{counts.leases}"))
        assertFalse(hook.substringAfter("ExpandedCandidateVisualLease action=").substringBefore("\n        )").contains("text="))
    }
}
// Source: ExpandedCandidateVisualLeasePolicyTest.kt
class ExpandedCandidateVisualLeasePolicyTest {
    private class FakeView(var background: Any?, var clip: Boolean)
    private enum class Region { Root, Item, Separator }
    private fun owner() = ExpandedCandidateVisualLeasePolicy<FakeView, Any, Region>(
        readBackground = { it.background },
        writeBackground = { view, value -> view.background = value },
        readClipToOutline = { it.clip },
        writeClipToOutline = { view, value -> view.clip = value }
    )
    @Test fun restoresOriginalBackgroundIdentityAndClipAfterModuleWrite() {
        val original = Any()
        val applied = Any()
        val view = FakeView(original, false)
        val root = Any()
        val owner = owner()
        owner.apply(view, root, Region.Root, applied, true)
        assertSame(applied, view.background)
        assertTrue(view.clip)
        owner.restoreRoot(root)
        assertSame(original, view.background)
        assertFalse(view.clip)
        assertEquals(0, owner.size())
    }
    @Test fun compareAndSetPreservesLaterHostBackgroundAndClipChanges() {
        val view = FakeView(Any(), false)
        val owner = owner()
        val root = Any()
        owner.apply(view, root, Region.Item, Any(), true)
        val hostReplacement = Any()
        view.background = hostReplacement
        view.clip = false
        val counts = owner.restoreAll()
        assertSame(hostReplacement, view.background)
        assertFalse(view.clip)
        assertEquals(0, counts.backgrounds)
        assertEquals(0, counts.clips)
    }
    @Test fun recycledViewIsRestoredBeforeDifferentRegionOrRootClaim() {
        val original = Any()
        val firstApplied = Any()
        val secondApplied = Any()
        val view = FakeView(original, false)
        val owner = owner()
        val firstRoot = Any()
        val secondRoot = Any()
        owner.apply(view, firstRoot, Region.Item, firstApplied, true)
        owner.apply(view, secondRoot, Region.Separator, secondApplied, null)
        assertSame(secondApplied, view.background)
        assertFalse(view.clip)
        owner.restoreRoot(secondRoot)
        assertSame(original, view.background)
        assertFalse(view.clip)
    }
    @Test fun lifecycleRestoreIsScopedByRootAndSeparatorBackgroundIsLeased() {
        val firstOriginal = Any()
        val secondOriginal = Any()
        val first = FakeView(firstOriginal, false)
        val separator = FakeView(secondOriginal, true)
        val firstRoot = Any()
        val secondRoot = Any()
        val owner = owner()
        owner.apply(first, firstRoot, Region.Item, Any(), true)
        owner.apply(separator, secondRoot, Region.Separator, Any(), null)
        val firstCounts = owner.restoreRoot(firstRoot)
        assertSame(firstOriginal, first.background)
        assertEquals(1, firstCounts.leases)
        assertTrue(separator.background !== secondOriginal)
        owner.restoreAll()
        assertSame(secondOriginal, separator.background)
        assertTrue(separator.clip)
    }
}

class ExpandedFirstStrokeSeparatorPolicyTest {
    private fun candidate(
        id: String,
        adjacentItems: Int = 1,
        verifiedFilter: Boolean = true,
        horizontal: Boolean = false
    ) = KeyBorderSeparatorPolicy.FirstStrokeCandidate(
        id, "android.view.View", true, adjacentItems, verifiedFilter, horizontal
    )
    @Test fun officialAnd352FirstStrokeIdentitiesAreRecognizedStructurally() {
        assertEquals(KeyBorderSeparatorPolicy.ExpandedRole.FirstStrokeSeparator,
            KeyBorderSeparatorPolicy.classifyFirstStroke(candidate("stroke_divider_1")))
        assertNotNull(KeyBorderSeparatorPolicy.classifyFirstStroke(candidate("a9q")))
        assertNotNull(KeyBorderSeparatorPolicy.classifyFirstStroke(candidate("a9p")))
    }
    @Test fun configuredArgbIncludingAlphaIsSharedVerbatim() {
        assertEquals(0x24112233, KeyBorderSeparatorPolicy.configuredColor(false, 0x24112233, 0x68445566))
        assertEquals(0x68445566, KeyBorderSeparatorPolicy.configuredColor(true, 0x24112233, 0x68445566))
    }
    @Test fun ordinaryRowAndUnverifiedDescendantsAreExcluded() {
        assertNull(KeyBorderSeparatorPolicy.classifyFirstStroke(candidate("stroke_divider_1", horizontal = true)))
        assertNull(KeyBorderSeparatorPolicy.classifyFirstStroke(candidate("stroke_divider_1", verifiedFilter = false)))
        assertNull(KeyBorderSeparatorPolicy.classifyFirstStroke(candidate("stroke_divider_1", adjacentItems = 0)))
    }
    @Test fun completeUniqueSetRequiredAndAmbiguityFailsClosed() {
        val stable = listOf("stroke_expand_divider", "stroke_divider_1", "stroke_divider_2", "stroke_divider_3",
            "stroke_divider_4", "stroke_divider_5", "stroke_divider_6").map(::candidate)
        assertEquals(7, KeyBorderSeparatorPolicy.uniqueFirstStroke(stable)?.size)
        assertNull(KeyBorderSeparatorPolicy.uniqueFirstStroke(stable + candidate("stroke_divider_1")))
        assertNull(KeyBorderSeparatorPolicy.uniqueFirstStroke(stable.dropLast(1)))
    }
    @Test fun hostRebindLayoutAttachModeAndThemeAreReapplicationBoundaries() {
        val region = ExpandedCandidateIdentityPolicy.Region.StrokeSeparator
        listOf("stroke_bind", "root_bind", "attach", "layout", "background_write", "expanded_mode", "theme_reload").forEach {
            assertTrue(it, ExpandedCandidateIdentityPolicy.shouldReapply(region, it))
        }
    }
}

class ExpandedPinyinSeparatorPolicyTest {
    private fun candidate(
        id: String? = "alternative_py_divider",
        className: String = "android.view.View",
        between: Boolean = true,
        horizontal: Boolean = false
    ) = KeyBorderSeparatorPolicy.ExpandedCandidate(id, className, true, between, horizontal)
    @Test fun lightAndDarkConfiguredArgbIncludingAlphaPropagateVerbatim() {
        val light = 0x33224466
        val dark = 0xAA88AACC.toInt()
        assertEquals(light, KeyBorderSeparatorPolicy.configuredColor(false, light, dark))
        assertEquals(dark, KeyBorderSeparatorPolicy.configuredColor(true, light, dark))
    }
    @Test fun stableAndVerified352FallbackIdentityAreAccepted() {
        assertEquals(KeyBorderSeparatorPolicy.ExpandedRole.SelectedPinyinSeparator,
            KeyBorderSeparatorPolicy.classifyExpanded(candidate()))
        assertNotNull(KeyBorderSeparatorPolicy.classifyExpanded(candidate(id = "aey")))
    }
    @Test fun ordinaryHorizontalCandidateRowAndUnverifiedStructureAreExcluded() {
        assertNull(KeyBorderSeparatorPolicy.classifyExpanded(candidate(horizontal = true)))
        assertNull(KeyBorderSeparatorPolicy.classifyExpanded(candidate(between = false)))
        assertNull(KeyBorderSeparatorPolicy.classifyExpanded(candidate(className = "android.widget.ImageView")))
    }
    @Test fun ambiguousIdentityRefusesToChoose() {
        assertEquals(0, KeyBorderSeparatorPolicy.uniqueExpanded(listOf(candidate(), candidate(id = null))))
        assertNull(KeyBorderSeparatorPolicy.uniqueExpanded(listOf(candidate(), candidate(id = "aey"))))
    }
    @Test fun bindLayoutAttachThemeAndModeChangesAreReapplicationBoundaries() {
        val region = ExpandedCandidateIdentityPolicy.Region.PinyinSeparator
        listOf("root_bind", "grid_bind", "selection_bind", "attach", "layout", "theme_reload", "expanded_mode").forEach {
            assertTrue(it, ExpandedCandidateIdentityPolicy.shouldReapply(region, it))
        }
    }
}
