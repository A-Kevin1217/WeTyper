package com.kevcore.wetyper

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.StateListDrawable
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import com.xposed.wetypehook.wetype.settings.DARK_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.wetype.settings.LIGHT_KEY_BORDER_COLOR_GROUP_ID
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.hookAllConstructors
import com.xposed.wetypehook.xposed.loadClassOrNull
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.WeakHashMap

/** Reproduces the scoped AlternativeWords layout polish from the verified WeType 3.5.2 sample. */
object ModernExpandedCandidateHooks {
    private const val S6_ROOT =
        "com.tencent.wetype.plugin.hld.keyboard.S6AlternativeWordsKeyboard"
    private const val T9_ROOT =
        "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordsPanel"
    private const val STROKE_FILTER =
        "com.tencent.wetype.plugin.hld.alternative.strokefilter.ImeStrokeFilterView"
    private const val S6_WORD_GRID =
        "com.tencent.wetype.plugin.hld.alternative.ImeAlternativeWordGridScrollView"
    private const val T9_WORD_GRID =
        "com.tencent.wetype.plugin.hld.alternativet9.ImeAlternativeWordGridScrollViewT9"
    private const val VERIFIED_352 = "3.5.2"
    private const val MODULE_RESOLVER_ID = "expanded-resolver-v2"

    private const val ROOT_HORIZONTAL_PADDING_DP = 4
    private const val WORD_GRID_LEFT_PADDING_DP = 4
    private const val REAPPLY_LOG_INTERVAL_MS = 5_000L
    private const val STRUCTURE_LOG_INTERVAL_MS = 4_000L
    private const val STRUCTURE_MAX_ROWS = 40
    private const val STRUCTURE_MAX_DEPTH = 4
    private const val HIT_LOG_MAX_PER_IDENTITY = 3
    private const val LEASE_LOG_MAX = 12
    private val installedIdentities = Collections.synchronizedMap(WeakHashMap<ClassLoader, MutableSet<ExpandedCandidateResolver.HostIdentity>>())
    @Volatile
    private var lastReapplyLogUptimeMs = 0L
    @Volatile
    private var lastStructureLogUptimeMs = 0L
    @Volatile
    private var lastStructureFingerprint = 0
    private val applyingStyleDepth = object : ThreadLocal<Int>() {
        override fun initialValue(): Int = 0
    }
    private val styledExpandedDeleteViews = Collections.synchronizedMap(WeakHashMap<View, Boolean>())
    private val styledExpandedModeControls = Collections.synchronizedMap(WeakHashMap<View, Boolean>())
    private val pendingMeasuredReapplies = Collections.synchronizedMap(WeakHashMap<View, Boolean>())
    private val pendingRootReapplies = Collections.synchronizedMap(WeakHashMap<ViewGroup, Boolean>())
    private val pendingStrokeReapplies = Collections.synchronizedMap(WeakHashMap<View, Boolean>())
    private val strokeItemStyleStates = Collections.synchronizedMap(WeakHashMap<View, StrokeItemStyleState>())
    private val strokeItemAppliedDrawables = Collections.synchronizedMap(WeakHashMap<View, Drawable>())
    private val liveExpandedRoots = Collections.synchronizedMap(WeakHashMap<ViewGroup, Boolean>())
    private val hitCounters = ConcurrentHashMap<String, AtomicInteger>()
    private val leaseLogCount = AtomicInteger()
    private val visualLeases = ExpandedCandidateVisualLeasePolicy<View, Drawable, ExpandedCandidateIdentityPolicy.Region>(
        readBackground = { it.background },
        writeBackground = { view, drawable -> view.background = drawable },
        readClipToOutline = { it.clipToOutline },
        writeClipToOutline = { view, value -> view.clipToOutline = value }
    )

    fun install(classLoader: ClassLoader) {
        val hostIdentity = resolveHostIdentity(classLoader)
        synchronized(installedIdentities) {
            val identities = installedIdentities.getOrPut(classLoader) { HashSet() }
            if (!identities.add(hostIdentity)) return
        }
        var hookCount = 0
        hookCount += hookAlternativeRoot(classLoader, S6_ROOT, "s6_alternative_word_container")
        hookCount += hookAlternativeRoot(classLoader, T9_ROOT, "t9_alternative_word_container")
        hookCount += hookResolvedWordAdapter(classLoader, hostIdentity, "s6", S6_WORD_GRID, S6_ROOT)
        hookCount += hookResolvedWordAdapter(classLoader, hostIdentity, "t9", T9_WORD_GRID, T9_ROOT)
        hookCount += hookGridRebind(classLoader, S6_WORD_GRID, S6_ROOT)
        hookCount += hookGridRebind(classLoader, T9_WORD_GRID, T9_ROOT)
        hookCount += hookStrokeFilter(classLoader)
        hookCount += hookExpandedChildAttachAndOverwriteRecovery()
        Log.i("Success: Hook expanded AlternativeWords polish count=$hookCount host=${hostIdentity.versionName.orEmpty()}")
    }

    /** Soft theme/config reload is a hard ownership boundary before current roots are repainted. */
    fun onThemeConfigReload() {
        val roots = synchronized(liveExpandedRoots) { liveExpandedRoots.keys.toList() }
        restoreAllVisualLeases("config_reload")
        if (!ModernActionSettings.isModuleActivated()) {
            synchronized(pendingRootReapplies) { pendingRootReapplies.clear() }
            synchronized(pendingStrokeReapplies) { pendingStrokeReapplies.clear() }
            return
        }
        roots.forEach { root ->
            if (root.isAttachedToWindow) scheduleRootPolish(root, wordGridIdNameFor(root), "theme_reload")
        }
    }

    /** Called by the already-owned IME lifecycle hook; no second global lifecycle state machine. */
    fun onImeLifecycleBoundary(reason: String) {
        restoreAllVisualLeases(reason)
    }

    private fun hookAlternativeRoot(
        classLoader: ClassLoader,
        className: String,
        wordGridIdName: String
    ): Int {
        val rootClass = loadClassOrNull(className, classLoader) ?: return 0
        hookAllConstructors(rootClass) { param ->
            val root = param.thisObject as? ViewGroup ?: return@hookAllConstructors
            scheduleRootPolish(root, wordGridIdName, "constructor")
        }
        var count = 1
        listOf("onFinishInflate", "onAttachedToWindow").forEach { lifecycleName ->
            rootClass.declaredMethods.filter { method ->
                method.name == lifecycleName && method.returnType == Void.TYPE && method.parameterCount == 0
            }.forEach { method ->
                runCatching {
                    method.isAccessible = true
                    method.hookAfter { param ->
                        val root = param.thisObject as? ViewGroup ?: return@hookAfter
                        scheduleRootPolish(root, wordGridIdName, if (lifecycleName == "onFinishInflate") "finish_inflate" else "attach")
                    }
                    count++
                }
            }
        }
        rootClass.declaredMethods.filter { method ->
            method.name == "onDetachedFromWindow" && method.returnType == Void.TYPE && method.parameterCount == 0
        }.forEach { method ->
            runCatching {
                method.isAccessible = true
                method.hookAfter { param ->
                    val root = param.thisObject as? ViewGroup ?: return@hookAfter
                    restoreRootVisualLeases(root, "detach")
                    liveExpandedRoots.remove(root)
                }
                count++
            }
        }
        rootClass.declaredMethods.filter { method ->
            method.name == "onLayout" && method.returnType == Void.TYPE && method.parameterCount == 5
        }.forEach { method ->
            runCatching {
                method.isAccessible = true
                method.hookAfter { param ->
                    val root = param.thisObject as? ViewGroup ?: return@hookAfter
                    scheduleRootPolish(root, wordGridIdName, "layout")
                }
                count++
            }
        }
        val structuralBinds = rootClass.declaredMethods.filter { method ->
            method.returnType == Void.TYPE && !java.lang.reflect.Modifier.isAbstract(method.modifiers) &&
                method.parameterTypes.size == 4 &&
                java.util.List::class.java.isAssignableFrom(method.parameterTypes[0]) &&
                method.parameterTypes[1] == Int::class.javaPrimitiveType &&
                method.parameterTypes[2] == Boolean::class.javaPrimitiveType &&
                method.parameterTypes[3] == Boolean::class.javaPrimitiveType
        }
        if (structuralBinds.size == 1) {
            runCatching {
                structuralBinds.single().isAccessible = true
                structuralBinds.single().hookAfter { param ->
                    val root = param.thisObject as? ViewGroup ?: return@hookAfter
                    scheduleRootPolish(root, wordGridIdName, "root_bind")
                }
                count++
                resolverHit("root_${className.substringAfterLast('.')}", "structural")
            }
        } else if (structuralBinds.size > 1) {
            resolverHit("root_${className.substringAfterLast('.')}", "ambiguous")
        }
        return count
    }

    private fun applyRootPolish(root: ViewGroup, wordGridIdName: String, reason: String = "direct") {
        if (!ModernActionSettings.isModuleActivated()) {
            restoreRootVisualLeases(root, "module_disabled")
            return
        }
        if (root.javaClass.name != S6_ROOT && root.javaClass.name != T9_ROOT) return
        val depth = applyingStyleDepth.get() ?: 0
        if (depth > 0) return
        applyingStyleDepth.set(depth + 1)
        try {
            liveExpandedRoots[root] = true
            val horizontalPadding = dp(root.context, ROOT_HORIZONTAL_PADDING_DP)
            root.setPadding(horizontalPadding, root.paddingTop, horizontalPadding, root.paddingBottom)

            findByIdName(root, wordGridIdName)?.let { wordGrid ->
                wordGrid.setPadding(
                    dp(wordGrid.context, WORD_GRID_LEFT_PADDING_DP),
                    wordGrid.paddingTop,
                    wordGrid.paddingRight,
                    wordGrid.paddingBottom
                )
                applyWordGridStyle(wordGrid, root)
            }
            applySelectedPinyinSeparator(root, reason)

            val style = WeTypeSettings.getExpandedCandidateStyleXposed(root.context)
            val dark = isDark(root.context)
            val carrierId = if (root.javaClass.name == S6_ROOT) "s6_alternative_container" else "t9_alternative_words_container"
            val carrier = findByIdName(root, carrierId) ?: return
            applyVisualLease(carrier, root, ExpandedCandidateIdentityPolicy.Region.RootCarrier,
                expandedCandidateDrawable(style.root.colorFor(dark), dpFloat(carrier.context, style.root.corner)), true)
            if (root.javaClass.name == S6_ROOT) {
                findByIdName(root, "s6_alternative_pinyin_container")?.let { rail ->
                    applyVisualLease(rail, root, ExpandedCandidateIdentityPolicy.Region.PinyinRail, expandedCandidateDrawable(
                        rail,
                        style.pinyinRail.colorFor(dark),
                        style.pinyinRail.corner,
                        WeTypeSettings.DEFAULT_EXPANDED_PINYIN_RAIL_BG_CORNER.toFloat(),
                        ExpandedCandidateIdentityPolicy.Region.PinyinRail
                    ), true)
                    applyPinyinItems(rail, root)
                    hit("pinyin_rail", rail, reason, true)
                }
                findByIdName(root, "stroke_filter_container")?.let { applyStrokeFilterStyle(it) }
            } else {
                findByIdName(root, "t9_alternative_pinyin_container")?.let { rail ->
                    applyVisualLease(rail, root, ExpandedCandidateIdentityPolicy.Region.PinyinRail, expandedCandidateDrawable(
                        rail,
                        style.pinyinRail.colorFor(dark),
                        style.pinyinRail.corner,
                        WeTypeSettings.DEFAULT_EXPANDED_PINYIN_RAIL_BG_CORNER.toFloat(),
                        ExpandedCandidateIdentityPolicy.Region.PinyinRail
                    ), true)
                    applyPinyinItems(rail, root)
                    hit("pinyin_rail", rail, reason, true)
                }
                findByIdName(root, "t9_stroke_filter_container")?.let { applyStrokeFilterStyle(it) }
            }
            if (root.javaClass.name == T9_ROOT) applyModeControlStyle(root)
            applyExpandedDeleteStyle(root)
            hit("root", root, reason, true)
            logExpandedStructure(root, reason)
        } finally {
            applyingStyleDepth.set(((applyingStyleDepth.get() ?: 1) - 1).coerceAtLeast(0))
        }
    }

    private fun hookResolvedWordAdapter(
        classLoader: ClassLoader,
        identity: ExpandedCandidateResolver.HostIdentity,
        role: String,
        gridClassName: String,
        rootClassName: String
    ): Int {
        val gridClass = loadClassOrNull(gridClassName, classLoader) ?: return 0
        val holderBase = loadClassOrNull("androidx.recyclerview.widget.RecyclerView\$ViewHolder", classLoader) ?: return 0
        val packagePrefix = gridClassName.substringBeforeLast('.') + "."
        val exactClass = if (role == "s6") {
            "com.tencent.wetype.plugin.hld.alternative.h"
        } else {
            "com.tencent.wetype.plugin.hld.alternativet9.g"
        }
        val binding = ExpandedCandidateResolver.resolveAdapterBinding(
            classLoader = classLoader,
            identity = identity,
            role = role,
            gridClass = gridClass,
            expectedPackagePrefix = packagePrefix,
            holderBaseClass = holderBase,
            exactFallbacks = listOf(ExpandedCandidateResolver.ExactAdapterFallback(VERIFIED_352, exactClass))
        ) ?: run {
            resolverHit("adapter_$role", "miss")
            return 0
        }
        binding.bindMethod.isAccessible = true
        binding.bindMethod.hookAfter { param ->
            val item = findItemView(param.args.firstOrNull()) ?: return@hookAfter
            val root = nearestExpandedRoot(item) ?: return@hookAfter
            if (root.javaClass.name != rootClassName) return@hookAfter
            applyVerifiedWordItem(item, root, "item_bind")
            scheduleRootPolish(root, wordGridIdNameFor(root), "item_bind")
        }
        resolverHit("adapter_$role", binding.path.name.lowercase())
        return 1
    }

    private fun hookGridRebind(classLoader: ClassLoader, className: String, rootClassName: String): Int {
        val gridClass = loadClassOrNull(className, classLoader) ?: return 0
        var count = 0
        gridClass.declaredMethods.filter { method ->
            method.returnType == Void.TYPE &&
                ((method.name == "onAttachedToWindow" && method.parameterCount == 0) ||
                    (method.name == "onLayout" && method.parameterCount == 5))
        }.forEach { method ->
            runCatching {
                method.isAccessible = true
                method.hookAfter { param ->
                    val grid = param.thisObject as? View ?: return@hookAfter
                    val root = nearestExpandedRoot(grid) ?: return@hookAfter
                    if (root.javaClass.name == rootClassName) scheduleRootPolish(
                        root,
                        wordGridIdNameFor(root),
                        if (method.name == "onLayout") "layout" else "attach"
                    )
                }
                count++
            }
        }
        // Official T9 expanded-mode owner exposes one structural (int mode, boolean fromUser)
        // method. Do not hook by its obfuscated name, and refuse future versions with ambiguity.
        if (rootClassName == T9_ROOT) {
            val modeChanges = gridClass.declaredMethods.filter { method ->
                method.returnType == Void.TYPE &&
                    method.parameterTypes.contentEquals(
                        arrayOf(Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType)
                    )
            }
            if (modeChanges.size == 1) {
                runCatching {
                    modeChanges.single().isAccessible = true
                    modeChanges.single().hookAfter { param ->
                        val grid = param.thisObject as? View ?: return@hookAfter
                        val root = nearestExpandedRoot(grid) ?: return@hookAfter
                        if (root.javaClass.name == T9_ROOT) {
                            scheduleRootPolish(root, wordGridIdNameFor(root), "expanded_mode")
                        }
                    }
                    count++
                    resolverHit("t9_expanded_mode", "structural")
                }
            } else if (modeChanges.size > 1) {
                resolverHit("t9_expanded_mode", "ambiguous")
            }
        }
        return count
    }

    private fun findItemView(holder: Any?): View? {
        var owner = holder?.javaClass ?: return null
        while (owner != Any::class.java) {
            owner.declaredFields.firstOrNull { field ->
                field.name == "itemView" && View::class.java.isAssignableFrom(field.type)
            }?.let { field ->
                return runCatching {
                    field.isAccessible = true
                    field.get(holder) as? View
                }.getOrNull()
            }
            owner = owner.superclass ?: break
        }
        return null
    }

    private fun hookStrokeFilter(classLoader: ClassLoader): Int {
        val strokeClass = loadClassOrNull(STROKE_FILTER, classLoader) ?: return 0
        hookAllConstructors(strokeClass) { param ->
            val root = param.thisObject as? View ?: return@hookAllConstructors
            scheduleStrokeFilterStyle(root)
        }
        var count = 1
        strokeClass.declaredMethods.filter { method ->
            method.returnType == Void.TYPE &&
                method.parameterCount == 0 &&
                (method.name == "onFinishInflate" || method.name == "onAttachedToWindow")
        }.forEach { method ->
            runCatching {
                method.isAccessible = true
                method.hookAfter { param ->
                    val root = param.thisObject as? View ?: return@hookAfter
                    scheduleStrokeFilterStyle(root)
                }
                count++
            }
        }
        strokeClass.declaredMethods.filter { method ->
            method.returnType == Void.TYPE &&
                method.name == "onLayout" &&
                method.parameterCount == 5
        }.forEach { method ->
            runCatching {
                method.isAccessible = true
                method.hookAfter { param ->
                    val root = param.thisObject as? View ?: return@hookAfter
                    scheduleStrokeFilterStyle(root)
                }
                count++
            }
        }
        return count
    }

    private fun hookExpandedChildAttachAndOverwriteRecovery(): Int {
        var count = 0
        runCatching {
            ViewGroup::class.java.getMethod("addView", View::class.java, Int::class.javaPrimitiveType, ViewGroup.LayoutParams::class.java)
                .hookAfter { param ->
                    if ((applyingStyleDepth.get() ?: 0) > 0) return@hookAfter
                    val group = param.thisObject as? ViewGroup ?: return@hookAfter
                    val added = param.args.firstOrNull() as? View ?: return@hookAfter
                    val root = nearestExpandedRoot(group) ?: nearestExpandedRoot(added)
                    if (root != null) {
                        scheduleRootPolish(root, wordGridIdNameFor(root), "child_attach")
                    } else if (isVerifiedOrdinaryOrNumericKeyboardTree(added)) {
                        restoreOrdinaryOrNumericVisualLeases(added, "ordinary_or_numeric_added")
                    }
                }
            count++
        }
        runCatching {
            View::class.java.getMethod("setVisibility", Int::class.javaPrimitiveType)
                .hookAfter { param ->
                    if ((applyingStyleDepth.get() ?: 0) > 0) return@hookAfter
                    val view = param.thisObject as? View ?: return@hookAfter
                    if (view.visibility == View.VISIBLE && isVerifiedOrdinaryOrNumericKeyboardTree(view)) {
                        restoreOrdinaryOrNumericVisualLeases(view, "ordinary_or_numeric_visible")
                    } else if (view.visibility != View.VISIBLE && isVerifiedExpandedRootView(view)) {
                        restoreRootVisualLeases(view, "expanded_hidden")
                    }
                }
            count++
        }
        runCatching {
            View::class.java.getMethod("setBackground", Drawable::class.java)
                .hookAfter { param -> recoverAfterHostBackgroundWrite(param.thisObject as? View, "setBackground") }
            count++
        }
        runCatching {
            View::class.java.getMethod("setBackgroundColor", Int::class.javaPrimitiveType)
                .hookAfter { param -> recoverAfterHostBackgroundWrite(param.thisObject as? View, "setBackgroundColor") }
            count++
        }
        runCatching {
            View::class.java.getMethod("setBackgroundResource", Int::class.javaPrimitiveType)
                .hookAfter { param -> recoverAfterHostBackgroundWrite(param.thisObject as? View, "setBackgroundResource") }
            count++
        }
        runCatching {
            View::class.java.getMethod("setSelected", Boolean::class.javaPrimitiveType)
                .hookAfter { param ->
                    if ((applyingStyleDepth.get() ?: 0) > 0) return@hookAfter
                    val view = param.thisObject as? View ?: return@hookAfter
                    when {
                        isExpandedStrokeItem(view) -> {
                            view.post { applyStrokeItemStyle(view, "selected_write") }
                        }
                        isExpandedPinyinItem(view) -> {
                            val root = nearestExpandedRoot(view) ?: return@hookAfter
                            view.post { applyPinyinItemStyle(view, root, "selection_bind") }
                        }
                    }
                }
            count++
        }
        return count
    }

    private fun recoverAfterHostBackgroundWrite(view: View?, reason: String) {
        if ((applyingStyleDepth.get() ?: 0) > 0) return
        view ?: return
        val root = nearestExpandedRoot(view) ?: return
        if (!isOwnedExpandedSurface(view, root)) return
        if (isExpandedStrokeSeparator(view, root) ||
            ExpandedCandidateIdentityPolicy.classify(root.javaClass.name, view.javaClass.name, resourceEntryName(view)) == ExpandedCandidateIdentityPolicy.Region.StrokeSeparator ||
            ExpandedCandidateIdentityPolicy.classify(root.javaClass.name, view.javaClass.name, resourceEntryName(view)) == ExpandedCandidateIdentityPolicy.Region.StrokeItem
        ) return
        scheduleRootPolish(root, wordGridIdNameFor(root), "background_write")
    }

    private fun scheduleRootPolish(root: ViewGroup, wordGridIdName: String, reason: String) {
        if (!ModernActionSettings.isModuleActivated()) {
            restoreRootVisualLeases(root, "module_disabled")
            return
        }
        synchronized(pendingRootReapplies) {
            if (pendingRootReapplies.put(root, true) != null) return
        }
        if (!root.post {
                pendingRootReapplies.remove(root)
                if (!root.isAttachedToWindow) return@post
                applyRootPolish(root, wordGridIdName, reason)
                root.postDelayed({
                    if (root.isAttachedToWindow) {
                        applyRootPolish(root, wordGridIdName, "${reason}_settled")
                    }
                }, 16L)
            }) {
            pendingRootReapplies.remove(root)
        }
    }

    private fun scheduleStrokeFilterStyle(root: View) {
        synchronized(pendingStrokeReapplies) {
            if (pendingStrokeReapplies.put(root, true) != null) return
        }
        if (!root.post {
                pendingStrokeReapplies.remove(root)
                if (root.isAttachedToWindow) applyStrokeFilterStyle(root)
            }) {
            pendingStrokeReapplies.remove(root)
        }
    }

    private fun applyStrokeFilterStyle(root: View) {
        if (!hasAncestor(root, S6_ROOT) && !hasAncestor(root, T9_ROOT) && root.javaClass.name != STROKE_FILTER) return
        val strokeFilterShape = root.width.takeIf { it > 0 }?.let { widthPx ->
            ExpandedCandidateCornerPolicy.resolve(
                region = ExpandedCandidateIdentityPolicy.Region.StrokeRail,
                configuredDp = WeTypeSettings.getExpandedCandidateStyleXposed(root.context).strokeNormal.corner,
                baselineDp = WeTypeSettings.DEFAULT_EXPANDED_STROKE_NORMAL_BG_CORNER.toFloat(),
                density = root.resources.displayMetrics.density,
                widthPx = widthPx,
                heightPx = root.height
            )
        }
        if (strokeFilterShape != null && strokeFilterShape.measured && strokeFilterShape.shape == ExpandedCandidateCornerPolicy.Shape.CompactCircle) {
            root.clipToOutline = true
        }
        listOf("tv_stroke_1", "tv_stroke_2", "tv_stroke_3", "tv_stroke_4", "tv_stroke_5", "tv_stroke_expand").forEach { idName ->
            findByIdName(root, idName)?.let { item ->
                applyStrokeItemStyle(item, "stroke_filter", allowNested = true)
            }
        }
        applyFirstStrokeSeparators(root, "stroke_bind")
    }

    private fun applyFirstStrokeSeparators(strokeFilter: View, reason: String) {
        val expandedRoot = nearestExpandedRoot(strokeFilter) ?: return
        if (strokeFilter.javaClass.name != STROKE_FILTER ||
            ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow(
                strokeFilter.javaClass.name,
                resourceEntryName(strokeFilter)
            )
        ) return
        val candidates = mutableListOf<Pair<View, KeyBorderSeparatorPolicy.FirstStrokeCandidate>>()
        collectFirstStrokeCandidates(strokeFilter, strokeFilter, candidates)
        val matches = KeyBorderSeparatorPolicy.uniqueFirstStroke(candidates.map { it.second }) ?: return
        if (expandedRoot.javaClass.name != S6_ROOT && expandedRoot.javaClass.name != T9_ROOT) return
        val borderColor = WeTypeSettings.getAppearanceColorXposed(
            if (isDark(strokeFilter.context)) DARK_KEY_BORDER_COLOR_GROUP_ID else LIGHT_KEY_BORDER_COLOR_GROUP_ID,
            strokeFilter.resources
        )
        matches.forEach { index ->
            val separator = candidates[index].first
            val state = StrokeItemStyleState(borderColor, 0f, false, separator.width, separator.height)
            if (strokeItemStyleStates[separator] == state &&
                separator.background === strokeItemAppliedDrawables[separator]
            ) return@forEach
            val drawable = ColorDrawable(borderColor)
            applyVisualLease(separator, expandedRoot,
                ExpandedCandidateIdentityPolicy.Region.StrokeSeparator, drawable, null)
            strokeItemStyleStates[separator] = state
            strokeItemAppliedDrawables[separator] = drawable
            hit("first_stroke_separator", separator, reason, true)
        }
    }

    private fun collectFirstStrokeCandidates(
        view: View,
        strokeFilter: View,
        result: MutableList<Pair<View, KeyBorderSeparatorPolicy.FirstStrokeCandidate>>
    ) {
        val parent = view.parent as? ViewGroup
        if (view.javaClass.name == "android.view.View" && parent != null) {
            val index = parent.indexOfChild(view)
            val adjacentItems = listOf(index - 1, index + 1).count { siblingIndex ->
                siblingIndex in 0 until parent.childCount && resourceEntryName(parent.getChildAt(siblingIndex)) in strokeItemIdNames
            }
            result += view to KeyBorderSeparatorPolicy.FirstStrokeCandidate(
                idName = resourceEntryName(view),
                className = view.javaClass.name,
                directChildOfVerifiedStrokeRow = parent.parent === strokeFilter || parent === strokeFilter,
                adjacentVerifiedStrokeItemCount = adjacentItems,
                insideVerifiedStrokeFilter = nearestExpandedRoot(view) != null && hasAncestor(view, STROKE_FILTER),
                insideHorizontalCandidateRow = hasHorizontalCandidateAncestor(view)
            )
        }
        if (view is ViewGroup) repeat(view.childCount) {
            collectFirstStrokeCandidates(view.getChildAt(it), strokeFilter, result)
        }
    }

    private fun hasHorizontalCandidateAncestor(view: View): Boolean {
        var current: View? = view
        while (current != null) {
            if (ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow(current.javaClass.name, resourceEntryName(current))) return true
            current = current.parent as? View
        }
        return false
    }

    private fun applyStrokeItemStyle(item: View, reason: String, allowNested: Boolean = false) {
        if (!isExpandedStrokeItem(item)) return
        val depth = applyingStyleDepth.get() ?: 0
        if (depth > 0 && !allowNested) return
        applyingStyleDepth.set(depth + 1)
        try {
            val style = WeTypeSettings.getExpandedCandidateStyleXposed(item.context)
            val dark = isDark(item.context)
            val selected = item.isSelected || item.isActivated
            val surface = if (selected) style.strokeSelected else style.strokeNormal
            val root = nearestExpandedRoot(item) ?: return
            val color = surface.colorFor(dark)
            val radius = adaptiveCornerRadius(
                item,
                surface.corner,
                if (selected) WeTypeSettings.DEFAULT_EXPANDED_STROKE_SELECTED_BG_CORNER.toFloat()
                else WeTypeSettings.DEFAULT_EXPANDED_STROKE_NORMAL_BG_CORNER.toFloat(),
                ExpandedCandidateIdentityPolicy.Region.StrokeItem
            )
            val state = StrokeItemStyleState(color, radius, selected, item.width, item.height)
            if (strokeItemStyleStates[item] == state &&
                item.background === strokeItemAppliedDrawables[item]
            ) return
            val drawable = expandedCandidateDrawable(color, radius)
            applyVisualLease(item, root, ExpandedCandidateIdentityPolicy.Region.StrokeItem,
                drawable, true)
            strokeItemStyleStates[item] = state
            strokeItemAppliedDrawables[item] = drawable
            hit("stroke_item", item, reason, true)
        } finally {
            applyingStyleDepth.set(((applyingStyleDepth.get() ?: 1) - 1).coerceAtLeast(0))
        }
    }

    private fun applyExpandedDeleteStyle(root: View) {
        val style = WeTypeSettings.getExpandedCandidateStyleXposed(root.context)
        val dark = isDark(root.context)
        (findByIdName(root, "button_ikb") ?: findByDrawableName(root, deleteDrawableNames))?.let { delete ->
            if (delete.width <= 0 || delete.height <= 0) {
                scheduleMeasuredReapply(delete) { applyExpandedDeleteStyle(root) }
                return@let
            }
            val normal = expandedCandidateDrawable(
                delete,
                style.deleteKey.colorFor(dark),
                style.deleteKey.corner,
                WeTypeSettings.DEFAULT_EXPANDED_DELETE_BG_CORNER.toFloat(),
                ExpandedCandidateIdentityPolicy.Region.DeleteKey
            )
            val pressed = expandedCandidateDrawable(
                delete,
                adjustPressed(style.deleteKey.colorFor(dark)),
                style.deleteKey.corner,
                WeTypeSettings.DEFAULT_EXPANDED_DELETE_BG_CORNER.toFloat(),
                ExpandedCandidateIdentityPolicy.Region.DeleteKey
            )
            val selector = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), pressed)
                addState(intArrayOf(), normal)
            }
            applyVisualLease(delete, root, ExpandedCandidateIdentityPolicy.Region.DeleteKey, selector, true)
            styledExpandedDeleteViews[delete] = true
            hit("delete_key", delete, "root_bind", true)
        }
    }

    private fun applyModeControlStyle(root: ViewGroup) {
        findByClassName(root, "com.tencent.wetype.plugin.hld.candidate.TabContainerView")?.let { controls ->
            val style = WeTypeSettings.getExpandedCandidateStyleXposed(controls.context)
            scheduleMeasuredReapply(controls) { applyModeControlStyle(root) }
            applyVisualLease(controls, root, ExpandedCandidateIdentityPolicy.Region.ModeControls, expandedCandidateDrawable(
                controls,
                style.pinyinRail.colorFor(isDark(controls.context)),
                style.pinyinRail.corner,
                WeTypeSettings.DEFAULT_EXPANDED_PINYIN_RAIL_BG_CORNER.toFloat(),
                ExpandedCandidateIdentityPolicy.Region.ModeControls
            ), true)
            styledExpandedModeControls[controls] = true
            hit("mode_controls", controls, "root_bind", true)
        }
        // Switching all/single/handwriting mode can rebind the selected-pinyin rail and its bar.
        applySelectedPinyinSeparator(root, "expanded_mode")
    }

    private fun scheduleMeasuredReapply(view: View, block: () -> Unit) {
        if (view.width > 0 && view.height > 0) return
        synchronized(pendingMeasuredReapplies) {
            if (pendingMeasuredReapplies.put(view, true) != null) return
        }
        if (!view.post {
                pendingMeasuredReapplies.remove(view)
                if (view.isAttachedToWindow && view.width > 0 && view.height > 0) block()
            }) {
            pendingMeasuredReapplies.remove(view)
        }
    }

    private fun applySelectedPinyinSeparator(root: ViewGroup, reason: String) {
        val carrier = findByIdName(
            root,
            if (root.javaClass.name == S6_ROOT) "s6_alternative_container" else "t9_alternative_words_container"
        ) as? ViewGroup ?: return
        val rail = findByIdName(
            root,
            if (root.javaClass.name == S6_ROOT) "s6_alternative_pinyin_container" else "t9_alternative_pinyin_container"
        ) ?: return
        val grid = findByIdName(root, wordGridIdNameFor(root)) ?: return
        if (rail.parent !== carrier || grid.parent !== carrier) return
        val railIndex = carrier.indexOfChild(rail)
        val gridIndex = carrier.indexOfChild(grid)
        val candidates = (0 until carrier.childCount).map { index ->
            val child = carrier.getChildAt(index)
            KeyBorderSeparatorPolicy.ExpandedCandidate(
                idName = resourceEntryName(child),
                className = child.javaClass.name,
                directChildOfCarrier = true,
                betweenVerifiedPinyinRailAndWordGrid = index > minOf(railIndex, gridIndex) && index < maxOf(railIndex, gridIndex),
                insideHorizontalCandidateRow = ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow(
                    child.javaClass.name,
                    resourceEntryName(child)
                )
            )
        }
        val match = KeyBorderSeparatorPolicy.uniqueExpanded(candidates) ?: return
        val separator = carrier.getChildAt(match)
        val borderColor = WeTypeSettings.getAppearanceColorXposed(
            if (isDark(separator.context)) DARK_KEY_BORDER_COLOR_GROUP_ID else LIGHT_KEY_BORDER_COLOR_GROUP_ID,
            separator.resources
        )
        applyVisualLease(separator, root, ExpandedCandidateIdentityPolicy.Region.PinyinSeparator,
            ColorDrawable(borderColor), null)
        hit("pinyin_separator", separator, reason, true)
    }

    private fun findByClassName(root: View, className: String): View? {
        if (root.javaClass.name == className) return root
        if (root is ViewGroup) repeat(root.childCount) { findByClassName(root.getChildAt(it), className)?.let { found -> return found } }
        return null
    }

    /**
     * Word coverage is deliberately identity-gated. Both the decoded class and the public id must
     * agree; a future host class/id mismatch is left untouched rather than treating an arbitrary
     * RecyclerView under the expanded panel as a candidate grid.
     */
    private fun applyWordGridStyle(wordGrid: View, root: ViewGroup) {
        if (!ExpandedCandidateIdentityPolicy.isVerifiedWordGrid(
                root.javaClass.name,
                wordGrid.javaClass.name,
                resourceEntryName(wordGrid)
            )) return
        val style = WeTypeSettings.getExpandedCandidateStyleXposed(wordGrid.context)
        val dark = isDark(wordGrid.context)
        applyVisualLease(wordGrid, root, ExpandedCandidateIdentityPolicy.Region.WordGrid, expandedCandidateDrawable(
            style.root.colorFor(dark),
            dpFloat(wordGrid.context, style.root.corner)
        ), true)
        applyVerifiedWordItems(wordGrid, root)
        hit("word_grid", wordGrid, "grid_bind", true)
    }

    private fun applyVerifiedWordItems(view: View, root: ViewGroup) {
        if (ExpandedCandidateIdentityPolicy.isVerifiedWordItem(
                root.javaClass.name,
                nearestVerifiedWordGrid(view)?.javaClass?.name,
                resourceEntryName(view)
            )) {
            applyVerifiedWordItem(view, root, "grid_bind")
        }
        if (view is ViewGroup) repeat(view.childCount) { applyVerifiedWordItems(view.getChildAt(it), root) }
    }

    private fun applyVerifiedWordItem(itemOrHolderView: View, root: ViewGroup, reason: String) {
        val grid = nearestVerifiedWordGrid(itemOrHolderView) ?: return
        val item = findByIdName(itemOrHolderView, "alternative_item_root") ?: itemOrHolderView
        if (!ExpandedCandidateIdentityPolicy.isVerifiedWordItem(root.javaClass.name, grid.javaClass.name, resourceEntryName(item))) return
        val style = WeTypeSettings.getExpandedCandidateStyleXposed(item.context)
        applyVisualLease(item, root, ExpandedCandidateIdentityPolicy.Region.WordItem,
            expandedCandidateDrawable(style.strokeNormal.colorFor(isDark(item.context)), dpFloat(item.context, style.strokeNormal.corner)), true)
        hit("word_item", item, reason, true)
    }

    private fun applyPinyinItemStyle(itemOrHolderView: View, root: ViewGroup, reason: String) {
        val item = findByIdName(itemOrHolderView, "alternative_py_item_root") ?: itemOrHolderView
        if (ExpandedCandidateIdentityPolicy.classify(root.javaClass.name, item.javaClass.name, resourceEntryName(item)) != ExpandedCandidateIdentityPolicy.Region.PinyinItem) return
        val style = WeTypeSettings.getExpandedCandidateStyleXposed(item.context)
        val surface = if (item.isSelected) style.strokeSelected else style.strokeNormal
        applyVisualLease(item, root, ExpandedCandidateIdentityPolicy.Region.PinyinItem, expandedCandidateDrawable(
            item,
            surface.colorFor(isDark(item.context)),
            surface.corner,
            if (item.isSelected) WeTypeSettings.DEFAULT_EXPANDED_STROKE_SELECTED_BG_CORNER.toFloat()
            else WeTypeSettings.DEFAULT_EXPANDED_STROKE_NORMAL_BG_CORNER.toFloat(),
            ExpandedCandidateIdentityPolicy.Region.PinyinItem
        ), true)
        hit("pinyin_item", item, reason, true)
    }

    private fun applyPinyinItems(view: View, root: ViewGroup) {
        if (resourceEntryName(view) in officialIdAliases.getValue("alternative_py_item_root")) {
            applyPinyinItemStyle(view, root, "root_bind")
        }
        if (view is ViewGroup) repeat(view.childCount) { applyPinyinItems(view.getChildAt(it), root) }
    }

    private fun findByDrawableName(root: View, drawableNames: Set<String>): View? {
        if (root.background.matchesAnyResourceName(root.context, drawableNames)) return root
        if (root is ViewGroup) {
            repeat(root.childCount) { index ->
                findByDrawableName(root.getChildAt(index), drawableNames)?.let { return it }
            }
        }
        return null
    }

    private fun isOwnedExpandedSurface(view: View, root: ViewGroup): Boolean =
        view === root ||
            isExpandedPinyinRail(view, root) ||
            isExpandedPinyinSeparator(view, root) ||
            isExpandedStrokeSeparator(view, root) ||
            isVerifiedWordSurface(view, root) ||
            isExpandedStrokeItem(view) ||
            styledExpandedModeControls.containsKey(view) ||
            styledExpandedDeleteViews.containsKey(view) ||
            view.background.matchesAnyResourceName(view.context, deleteDrawableNames)

    private fun isExpandedPinyinRail(view: View, root: ViewGroup): Boolean =
        (root.javaClass.name == S6_ROOT && view === findByIdName(root, "s6_alternative_pinyin_container")) ||
            (root.javaClass.name == T9_ROOT && view === findByIdName(root, "t9_alternative_pinyin_container"))

    private fun isExpandedPinyinSeparator(view: View, root: ViewGroup): Boolean =
        ExpandedCandidateIdentityPolicy.classify(root.javaClass.name, view.javaClass.name, resourceEntryName(view)) ==
            ExpandedCandidateIdentityPolicy.Region.PinyinSeparator

    private fun isExpandedStrokeSeparator(view: View, root: ViewGroup): Boolean =
        nearestExpandedRoot(view) === root && hasAncestor(view, STROKE_FILTER) &&
            ExpandedCandidateIdentityPolicy.classify(root.javaClass.name, view.javaClass.name, resourceEntryName(view)) ==
            ExpandedCandidateIdentityPolicy.Region.StrokeSeparator

    private fun isVerifiedWordSurface(view: View, root: ViewGroup): Boolean {
        val grid = nearestVerifiedWordGrid(view) ?: return false
        return ExpandedCandidateIdentityPolicy.isVerifiedWordGrid(
            root.javaClass.name,
            grid.javaClass.name,
            resourceEntryName(grid)
        ) && (view === grid || ExpandedCandidateIdentityPolicy.isVerifiedWordItem(
            root.javaClass.name,
            grid.javaClass.name,
            resourceEntryName(view)
        ))
    }

    private fun nearestVerifiedWordGrid(view: View?): View? {
        var current = view
        while (current != null) {
            if (current.javaClass.name == S6_WORD_GRID || current.javaClass.name == T9_WORD_GRID) return current
            current = current.parent as? View
        }
        return null
    }

    private fun isExpandedPinyinItem(view: View): Boolean {
        val root = nearestExpandedRoot(view) ?: return false
        if (ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow(view.javaClass.name, resourceEntryName(view))) return false
        return ExpandedCandidateIdentityPolicy.classify(
            root.javaClass.name,
            view.javaClass.name,
            resourceEntryName(view)
        ) == ExpandedCandidateIdentityPolicy.Region.PinyinItem
    }

    private fun isExpandedStrokeItem(view: View): Boolean =
        (hasAncestor(view, S6_ROOT) || hasAncestor(view, T9_ROOT)) &&
            resourceEntryName(view) in strokeItemIdNames

    private fun nearestExpandedRoot(view: View?): ViewGroup? {
        var current = view
        while (current != null) {
            if ((current.javaClass.name == S6_ROOT || current.javaClass.name == T9_ROOT) && current is ViewGroup) return current
            current = current.parent as? View
        }
        return null
    }

    private fun wordGridIdNameFor(root: View): String =
        if (root.javaClass.name == S6_ROOT) "s6_alternative_word_container" else "t9_alternative_word_container"

    private fun resourceEntryName(view: View): String? =
        if (view.id == View.NO_ID || view.id == 0) null else runCatching {
            view.resources.getResourceEntryName(view.id)
        }.getOrNull()

    private val deleteDrawableNames = setOf(
        "ime_key_alternative_delete_bg",
        "ime_key_alternative_delete_bg_dark",
        "ime_key_alternative_delete_bg_pressed",
        "ime_key_alternative_delete_bg_pressed_dark"
    )

    private val strokeItemIdNames = setOf(
        "tv_stroke_1", "tv_stroke_2", "tv_stroke_3", "tv_stroke_4", "tv_stroke_5", "tv_stroke_expand",
        "adg", "adh", "adi", "adj", "adk", "adl"
    )

    private fun Drawable?.matchesAnyResourceName(context: Context, names: Set<String>): Boolean {
        this ?: return false
        val id = runCatching {
            val field = Drawable::class.java.getDeclaredField("mResourceId")
            field.isAccessible = true
            field.getInt(this)
        }.getOrDefault(0)
        if (id == 0) return false
        return runCatching { context.resources.getResourceEntryName(id) in names }.getOrDefault(false)
    }

    private fun expandedCandidateDrawable(
        view: View,
        color: Int,
        configuredDp: Float,
        baselineDp: Float,
        region: ExpandedCandidateIdentityPolicy.Region
    ): GradientDrawable = expandedCandidateDrawable(
        color,
        adaptiveCornerRadius(view, configuredDp, baselineDp, region)
    )

    private fun adaptiveCornerRadius(
        view: View,
        configuredDp: Float,
        baselineDp: Float,
        region: ExpandedCandidateIdentityPolicy.Region
    ): Float = ExpandedCandidateCornerPolicy.resolve(
        region = region,
        configuredDp = configuredDp,
        baselineDp = baselineDp,
        density = view.resources.displayMetrics.density,
        widthPx = view.width,
        heightPx = view.height
    ).radiusPx

    private fun expandedCandidateDrawable(color: Int, radiusPx: Float): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = radiusPx
    }

    private fun findByIdName(root: View, idName: String): View? {
        val names = officialIdAliases[idName] ?: setOf(idName)
        names.forEach { name ->
            val id = resourceIdByOfficialField(root, name).takeIf { it != 0 }
                ?: root.resources.getIdentifier(name, "id", root.context.packageName)
            if (id != 0) root.findViewById<View>(id)?.let { return it }
        }
        if (resourceEntryName(root) in names) return root
        if (root is ViewGroup) {
            repeat(root.childCount) { index ->
                findByIdName(root.getChildAt(index), idName)?.let { return it }
            }
        }
        return null
    }

    private fun resourceIdByOfficialField(root: View, name: String): Int = runCatching {
        val rId = Class.forName("${root.context.packageName}.R\$id", false, root.javaClass.classLoader)
        rId.getField(name).getInt(null)
    }.getOrDefault(0)

    /** Official 3.5.2 R-field name -> apktool/runtime entry aliases. */
    private val officialIdAliases = mapOf(
        "alternative_item_root" to setOf("alternative_item_root", "cd"),
        "alternative_py_item_root" to setOf("alternative_py_item_root", "ce"),
        "alternative_py_divider" to setOf("alternative_py_divider", "aey"),
        "s6_alternative_container" to setOf("s6_alternative_container", "a58"),
        "s6_alternative_pinyin_container" to setOf("s6_alternative_pinyin_container", "a59"),
        "s6_alternative_word_container" to setOf("s6_alternative_word_container", "a5_"),
        "t9_alternative_words_container" to setOf("t9_alternative_words_container", "a_d"),
        "t9_alternative_pinyin_container" to setOf("t9_alternative_pinyin_container", "a_b"),
        "t9_alternative_word_container" to setOf("t9_alternative_word_container", "a_c"),
        "stroke_filter_container" to setOf("stroke_filter_container", "a9r"),
        "t9_stroke_filter_container" to setOf("t9_stroke_filter_container", "a_e"),
        "stroke_expand_divider" to setOf("stroke_expand_divider", "a9q"),
        "stroke_divider_1" to setOf("stroke_divider_1", "a9k"),
        "stroke_divider_2" to setOf("stroke_divider_2", "a9l"),
        "stroke_divider_3" to setOf("stroke_divider_3", "a9m"),
        "stroke_divider_4" to setOf("stroke_divider_4", "a9n"),
        "stroke_divider_5" to setOf("stroke_divider_5", "a9o"),
        "stroke_divider_6" to setOf("stroke_divider_6", "a9p"),
        "tv_stroke_1" to setOf("tv_stroke_1", "adg"),
        "tv_stroke_2" to setOf("tv_stroke_2", "adh"),
        "tv_stroke_3" to setOf("tv_stroke_3", "adi"),
        "tv_stroke_4" to setOf("tv_stroke_4", "adj"),
        "tv_stroke_5" to setOf("tv_stroke_5", "adk"),
        "tv_stroke_expand" to setOf("tv_stroke_expand", "adl"),
        "button_ikb" to setOf("button_ikb", "f6")
    )

    private fun hasAncestor(view: View?, className: String): Boolean {
        var current = view
        while (current != null) {
            if (current.javaClass.name == className) return true
            current = current.parent as? View
        }
        return false
    }

    private fun applyVisualLease(
        view: View,
        root: View,
        region: ExpandedCandidateIdentityPolicy.Region,
        drawable: Drawable,
        clipToOutline: Boolean?
    ) {
        if (nearestExpandedRoot(view) !== root && view !== root) return
        if (ExpandedCandidateIdentityPolicy.isHorizontalCandidateRow(view.javaClass.name, resourceEntryName(view))) return
        val counts = visualLeases.apply(view, root, region, drawable, clipToOutline)
        logLeaseCounts("apply", region.name, counts)
    }

    private fun restoreRootVisualLeases(root: View, reason: String) {
        clearStrokeStyleStatesForRoot(root)
        logLeaseCounts("restore", reason, visualLeases.restoreRoot(root))
    }

    private fun restoreAllVisualLeases(reason: String) {
        synchronized(strokeItemStyleStates) { strokeItemStyleStates.clear() }
        synchronized(strokeItemAppliedDrawables) { strokeItemAppliedDrawables.clear() }
        logLeaseCounts("restore", reason, visualLeases.restoreAll())
    }

    private fun clearStrokeStyleStatesForRoot(root: View) {
        synchronized(strokeItemStyleStates) {
            strokeItemStyleStates.keys
                .filter { nearestExpandedRoot(it) === root }
                .forEach { strokeItemStyleStates.remove(it) }
        }
        synchronized(strokeItemAppliedDrawables) {
            strokeItemAppliedDrawables.keys
                .filter { nearestExpandedRoot(it) === root }
                .forEach { strokeItemAppliedDrawables.remove(it) }
        }
    }

    private fun restoreOrdinaryOrNumericVisualLeases(view: View, reason: String) {
        if (view.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
            hasVisibleExpandedRoot()
        ) {
            return
        }
        restoreAllVisualLeases(reason)
    }

    private fun hasVisibleExpandedRoot(): Boolean = synchronized(liveExpandedRoots) {
        liveExpandedRoots.keys.any { root ->
            root.isAttachedToWindow && root.visibility == View.VISIBLE && root.isShown
        }
    }

    private fun logLeaseCounts(
        action: String,
        reason: String,
        counts: ExpandedCandidateVisualLeasePolicy.Counts
    ) {
        if (counts.backgrounds == 0 && counts.clips == 0) return
        if (leaseLogCount.incrementAndGet() > LEASE_LOG_MAX) return
        Log.i(
            "Diagnostic: ExpandedCandidateVisualLease action=$action reason=$reason " +
                "backgrounds=${counts.backgrounds} clips=${counts.clips} active=${counts.leases}"
        )
    }

    private fun isVerifiedExpandedRootView(view: View): Boolean =
        ExpandedCandidateIdentityPolicy.isVerifiedRoot(view.javaClass.name, resourceEntryName(view))

    private fun isVerifiedOrdinaryOrNumericKeyboardTree(view: View): Boolean {
        if (isVerifiedExpandedRootView(view)) return false
        var current: View? = view
        while (current != null) {
            if (current.javaClass.name in ordinaryOrNumericKeyboardClasses) return true
            current = current.parent as? View
        }
        return false
    }

    private val ordinaryOrNumericKeyboardClasses = setOf(
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S1ChineseT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S2ChineseQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S4NumberKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S5SymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S7StrokeT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S8DoublePinT9Keyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S9DoublePinQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S12EnglishNumberSymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S13ChineseNumberSymbolKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S17WuBiQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S26PureNumberKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S2ChineseQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S3EnglishQwertyKeyboard",
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.keyboard.S9DoublePinQwertyKeyboard"
    )

    private fun logExpandedStructure(root: ViewGroup, reason: String) {
        if (!ActionConfig.getBooleanForHook(
                ActionConfig.KEY_DEBUG_LOG_ENABLED,
                ActionConfig.DEFAULT_DEBUG_LOG_ENABLED
            )
        ) {
            return
        }
        val now = SystemClock.uptimeMillis()
        if (now - lastStructureLogUptimeMs < STRUCTURE_LOG_INTERVAL_MS) return
        val rows = ArrayList<String>(STRUCTURE_MAX_ROWS)
        collectStructureRows(root, 0, rows)
        val fingerprint = rows.joinToString("|").hashCode()
        if (fingerprint == lastStructureFingerprint) return
        lastStructureLogUptimeMs = now
        lastStructureFingerprint = fingerprint
        // Temporary field diagnostic: mirror the privacy-safe structure snapshot into the
        // persistent debug log for one validation build. Remove after the exact expanded classes
        // are confirmed; the event is throttled, deduplicated, bounded, and contains no text.
        Log.i(
            "Diagnostic: ExpandedCandidateStructure reason=$reason root=${root.javaClass.name} " +
                "rows=${rows.size} ${rows.joinToString(" | ")}"
        )
    }

    private fun collectStructureRows(view: View, depth: Int, rows: MutableList<String>) {
        if (depth > STRUCTURE_MAX_DEPTH || rows.size >= STRUCTURE_MAX_ROWS) return
        val background = view.background
        val backgroundName = background?.javaClass?.name?.substringAfterLast('.') ?: "null"
        val idName = resourceEntryName(view) ?: "-"
        rows += "d=$depth class=${view.javaClass.name} id=$idName " +
            "size=${view.width}x${view.height} vis=${view.visibility} alpha=${"%.2f".format(java.util.Locale.US, view.alpha)} " +
            "elev=${view.elevation.toInt()} bg=$backgroundName clip=${view.clipToOutline}"
        if (view is ViewGroup) {
            repeat(view.childCount) { index ->
                if (rows.size < STRUCTURE_MAX_ROWS) collectStructureRows(view.getChildAt(index), depth + 1, rows)
            }
        }
    }

    private fun logReapply(view: View, reason: String) {
        val now = SystemClock.uptimeMillis()
        if (now - lastReapplyLogUptimeMs < REAPPLY_LOG_INTERVAL_MS) return
        lastReapplyLogUptimeMs = now
        Log.i(
            "Success: ExpandedCandidateStyleApply reason=$reason class=${view.javaClass.name} " +
                "id=${resourceEntryName(view).orEmpty()} dark=${isDark(view.context)}"
        )
    }

    private fun hit(identity: String, view: View, reason: String, applied: Boolean) {
        val count = hitCounters.getOrPut(identity) { AtomicInteger() }.incrementAndGet()
        if (count > HIT_LOG_MAX_PER_IDENTITY) return
        Log.i(
            "Diagnostic: ExpandedCandidateHit identity=$identity count=$count reason=$reason " +
                "class=${view.javaClass.name} id=${resourceEntryName(view).orEmpty()} applied=$applied"
        )
    }

    private fun resolverHit(identity: String, path: String) {
        val key = "resolver:$identity:$path"
        val count = hitCounters.getOrPut(key) { AtomicInteger() }.incrementAndGet()
        if (count <= HIT_LOG_MAX_PER_IDENTITY) {
            Log.i("Diagnostic: ExpandedCandidateResolver identity=$identity path=$path count=$count")
        }
    }

    private fun resolveHostIdentity(classLoader: ClassLoader): ExpandedCandidateResolver.HostIdentity {
        var versionName: String? = null
        var versionCode: Long? = null
        var updateTime: Long? = null
        runCatching {
            val app = Class.forName("android.app.ActivityThread", false, classLoader)
                .getMethod("currentApplication").invoke(null) as? android.app.Application
            val info = app?.packageManager?.getPackageInfo(app.packageName, 0)
            versionName = info?.versionName
            @Suppress("DEPRECATION")
            versionCode = info?.versionCode?.toLong()
            updateTime = info?.lastUpdateTime
        }
        return ExpandedCandidateResolver.HostIdentity(versionName, versionCode, updateTime, MODULE_RESOLVER_ID)
    }

    private fun isDark(context: Context): Boolean =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    private fun adjustPressed(color: Int): Int {
        val alpha = Color.alpha(color)
        val r = (Color.red(color) * 0.88f).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * 0.88f).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * 0.88f).toInt().coerceIn(0, 255)
        return Color.argb(alpha, r, g, b)
    }

    private data class StrokeItemStyleState(
        val color: Int,
        val radiusPx: Float,
        val selected: Boolean,
        val width: Int,
        val height: Int
    )

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()

    private fun dpFloat(context: Context, value: Float): Float =
        value * context.resources.displayMetrics.density
}
