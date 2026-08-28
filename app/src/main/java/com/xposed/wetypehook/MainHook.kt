package com.xposed.wetypehook
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.Signature
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.LayoutInflater
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.ViewTreeObserver
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.kevcore.wetyper.HostRuntimeDefaultsHostBridge
import com.kevcore.wetyper.ImeActionKeyColorRuntime
import com.kevcore.wetyper.ModernActionSettings
import com.kevcore.wetyper.ModernActivationRevalidator
import com.kevcore.wetyper.ModernConfigReloadHooks
import com.kevcore.wetyper.WeTypeEmbeddedSettings
import com.kevcore.wetyper.ModernExpandedCandidateHooks
import com.kevcore.wetyper.ModernKeyLabelHooks
import com.kevcore.wetyper.ModernPanelHooks
import com.kevcore.wetyper.ModernVoiceUiHooks
import com.kevcore.wetyper.MiuiBottomBarPolicy
import com.kevcore.wetyper.NpResourceLifecyclePolicy
import com.kevcore.wetyper.OppoBottomBarPolicy
import com.kevcore.wetyper.R
import com.kevcore.wetyper.SettingsSurfaceMaterialPolicy
import com.kevcore.wetyper.ModernSwipeHooks
import com.kevcore.wetyper.SystemBottomBarIconPolicy
import com.kevcore.wetyper.WeTypeClipboardHistoryHostBridge
import com.kevcore.wetyper.WeTypeClipboardLimitHooks
import com.xposed.wetypehook.wetype.hook.WeTypeResourceHooks
import com.xposed.wetypehook.wetype.hook.WeTypeUpdateHooks
import com.xposed.wetypehook.wetype.hook.WeTypeAppearanceHooks
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.HookFrameworkInfo
import com.xposed.wetypehook.xposed.LSPatchRuntimeDetector
import com.xposed.wetypehook.xposed.NPatchRuntimeDetector
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.findMethod
import com.xposed.wetypehook.xposed.findMethodInHierarchy
import com.xposed.wetypehook.xposed.getObjectAs
import com.xposed.wetypehook.xposed.getStaticObject
import com.xposed.wetypehook.xposed.hookAfter
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.hookReplace
import com.xposed.wetypehook.xposed.hookReturnConstant
import com.xposed.wetypehook.xposed.invokeMethodAs
import com.xposed.wetypehook.xposed.invokeStaticMethodAuto
import com.xposed.wetypehook.xposed.loadClassOrNull
import com.xposed.wetypehook.xposed.putStaticObject
import com.xposed.wetypehook.xposed.sameAs
import dalvik.system.BaseDexClassLoader
import dalvik.system.DexFile
import org.luckypray.dexkit.DexKitBridge
import java.io.File
import java.io.FileOutputStream
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.ref.WeakReference
import java.util.ArrayDeque
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile
import kotlin.math.abs
import kotlin.math.max

private const val TAG = "miuiime"
private const val MIUI_PHRASE_PACKAGE = "com.miui.phrase"
private const val MIUI_INPUT_PROVIDER = "com.miui.provider.InputProvider"
private const val INPUT_METHOD_BOTTOM_MANAGER = "com.miui.inputmethod.InputMethodBottomManager"
private const val WETYPE_MAIN_SETTING_ACTIVITY = "com.tencent.wetype.plugin.hld.reactnative.activity.ImeMainSettingActivity"
private const val WETYPE_REACT_ROOT_VIEW = "com.tencent.wetype.plugin.hld.reactnative.view.c"
private const val WETYPE_REACT_SCROLL_VIEW = "com.facebook.react.views.scroll.ReactScrollView"
private const val WETYPE_HOME_MODULE_ENTRY_TAG_KEY = 0x4D495549
private const val WETYPE_HOME_MODULE_ENTRY_TRACKER_TAG_KEY = 0x4D49554A
private const val WETYPE_HOME_MODULE_ENTRY_STYLE_TAG_KEY = 0x4D49554B
private const val WETYPE_HOME_MODULE_ENTRY_ICON_TAG_KEY = 0x4D49554C
private const val WETYPE_HOME_MODULE_ENTRY_TEXT_COLUMN_TAG_KEY = 0x4D49554D
private const val WETYPE_HOME_MODULE_ENTRY_TITLE_TAG_KEY = 0x4D49554E
private const val WETYPE_HOME_MODULE_ENTRY_SUBTITLE_TAG_KEY = 0x4D49554F
private const val WETYPE_HOME_MODULE_ENTRY_STYLE_VERSION = 31
private const val WETYPE_HOME_MODULE_ENTRY_RIGHT_INSET_DP = 16f
private const val WETYPE_HOME_MODULE_ENTRY_MAX_CONTENT_WIDTH_DP = 720f
private const val WETYPE_HOME_MODULE_ENTRY_TABLET_CONTENT_WIDTH_DP = 560f
private const val SYSTEM_BOTTOM_BAR_ICON_TAG_KEY = 0x4F505049
private const val SYSTEM_BOTTOM_BAR_SCAN_DELAY_MS = 100L
private const val WETYPE_FONT_ASSET = "fonts/WE-Regular.ttf"
private const val MODULE_WETYPE_FONT_ASSET = WETYPE_FONT_ASSET
private const val TRANSPARENT_BOTTOM_VIEW_DARK_CONTENT = 0xFFF5F5F5.toInt()
private const val TRANSPARENT_BOTTOM_VIEW_LIGHT_CONTENT = 0xFF202020.toInt()

private val WETYPE_COLOR_REPLACEMENTS = mapOf(
    "ime_skin_candidate_end_color" to Color.TRANSPARENT,
    "ime_skin_candidate_start_color" to Color.TRANSPARENT,
    "ime_skin_dark_candidate_end_color" to Color.TRANSPARENT,
    "ime_skin_dark_candidate_start_color" to Color.TRANSPARENT,
    "ime_skin_dark_keyboard_end_color" to Color.TRANSPARENT,
    "ime_skin_keyboard_end_color" to Color.TRANSPARENT
)
private val WETYPE_DRAWABLE_REPLACEMENTS = mapOf(
    "ime_emoji_keyboard_gradient_bg_color" to R.drawable.wetype_full_gradient_bg,
    "ime_keyboard_full_gradient_bg_color" to R.drawable.wetype_full_gradient_bg,
    "ime_emoji_keyboard_gradient_bg_color_dark" to R.drawable.wetype_full_gradient_bg_dark,
    "ime_keyboard_full_gradient_bg_color_dark" to R.drawable.wetype_full_gradient_bg_dark
)

class MainHook {
    private val installedHookTokens = ConcurrentHashMap.newKeySet<String>()
    private val ignoredRuntimeTargets = ConcurrentHashMap.newKeySet<String>()
    private val monitoredImeInputFrames = Collections.newSetFromMap(WeakHashMap<ViewGroup, Boolean>())
    private val originalImeContentBottomPaddings = WeakHashMap<View, Int>()
    private val originalFullscreenAreaHeights = WeakHashMap<ViewGroup, IntArray>()
    private val adjustedImeContentViews = WeakHashMap<ViewGroup, WeakReference<View>>()
    private val miuiBottomFrameViews = WeakHashMap<
        ViewGroup,
        Triple<WeakReference<ViewGroup>, WeakReference<View>, WeakReference<View>>
    >()
    private var navBarColor: Int? = null
    private var bottomViewSourceColor: Int? = null
    private lateinit var modulePath: String
    private var moduleAssetManager: AssetManager? = null
    private var moduleResources: Resources? = null
    private var moduleTypeface: Typeface? = null
    private var moduleResourceStamp: String? = null
    private var customTypeface: Typeface? = null
    private var customTypefacePath: String? = null
    private var hostTypeface: Typeface? = null
    private var hostTypefaceIdentity: String? = null
    private var hostApkPath: String? = null
    @Volatile
    private var localSignatureComparatorCacheStamp: String? = null
    @Volatile
    private var localSignatureComparatorCacheMethod: Method? = null
    @Volatile
    private var localSignatureComparatorCacheResolved = false
    @Volatile
    private var hostContext: Context? = null
    private var homeModuleActivityReference: WeakReference<Activity>? = null
    private val homeModuleScrollOffsetDpByActivity = WeakHashMap<Activity, Int>()
    private val homeModuleScrollOffsetPxByActivity = WeakHashMap<Activity, Int>()
    private var lastHomeModuleScrollDiagnosticUptimeMs = 0L
    private var assetManagerAddAssetPathMethod: Method? = null
    @Volatile
    private var activatedWeTypeFeatureHooksInstalled = false

    private enum class WeTypeFeatureHookGroup {
        ClipboardLimit,
        Swipe,
        FeedbackClick,
        Panel,
        Voice,
        ExpandedCandidate,
        KeyLabel,
        Font,
        ResourceFallback,
        KeyboardJsonResource,
        KeyboardPreloadFastFail,
        BackgroundResources,
        KeyColors,
        KeyCorners,
        Popup,
        Candidate,
        WindowLifecycle,
        WindowCorner,
        Logo,
        ToolbarIcon,
        KeyDisplayCustomization
    }

    private data class HomeModuleEntryTracker(
        val root: FrameLayout,
        val listener: ViewTreeObserver.OnPreDrawListener,
        var headerAnchorReference: WeakReference<View>? = null,
        var titleViewReference: WeakReference<TextView>? = null,
        var lastRightEdgePx: Int = 0,
        var lastLeftPx: Int = 0,
        var lastTopPx: Int = 0,
        var lastWidthPx: Int = 0,
        var lastHeightPx: Int = 0,
        var lastOffsetPx: Int = 0,
        var lastCollapseProgress: Float = 0f,
        var lastRightEdgeSource: String = "none",
        var hasLastFrame: Boolean = false,
        var lastAnchorRootWidthPx: Int = 0,
        var lastAnchorRootHeightPx: Int = 0,
        var featureCardReference: WeakReference<View>? = null,
        var lastFeatureRightEdgePx: Int = 0,
        var lastFeatureRootWidthPx: Int = 0,
        var verifiedContentColumnRightPx: Int = 0
    )

    private data class HomeModuleAnchorFrame(
        val anchor: View,
        val rect: Rect
    )

    private data class HomeModuleEntryColors(
        val backgroundColor: Int,
        val strokeColor: Int,
        val iconBackgroundColor: Int,
        val iconTextColor: Int,
        val titleColor: Int,
        val subtitleColor: Int
    )

    private data class HomeModuleCardRightCandidate(
        val right: Int,
        val score: Int
    )

    fun initModern(moduleApkPath: String?) {
        if (!moduleApkPath.isNullOrBlank()) {
            modulePath = moduleApkPath
            ModuleRuntime.updateModuleApkPath(moduleApkPath)
        }
        ModernConfigReloadHooks.setModuleResourceInvalidator(::invalidateModuleResources)
    }

    fun prepareForHotReload() {
        WeTypeResourceHooks.prepareForHotReload()
        installedHookTokens.clear()
        ignoredRuntimeTargets.clear()
        RuntimeTargetClassifier.clearCache()
        activatedWeTypeFeatureHooksInstalled = false
        localSignatureComparatorCacheStamp = null
        localSignatureComparatorCacheMethod = null
        localSignatureComparatorCacheResolved = false
        ModernConfigReloadHooks.setFeatureHooksInstalled(false)
        invalidateModuleResources()
        clearTransientRuntimeState()
    }

    fun onModernRemotePreferencesAvailable() {
        val activatedBefore = ModernActionSettings.isModuleActivated()
        bindModernPreferences()
        ModernConfigReloadHooks.onRemotePreferencesAvailable(activatedBefore)
    }

    fun rememberEmbeddedModuleCandidate(apkPath: String?) {
        ModuleRuntime.updateModuleApkPathFromEmbeddedCandidate(apkPath)
    }

    private fun clearTransientRuntimeState() {
        WeTypeResourceHooks.clearLightweightRuntimeCaches()
        monitoredImeInputFrames.clear()
        originalImeContentBottomPaddings.clear()
        originalFullscreenAreaHeights.clear()
        adjustedImeContentViews.clear()
        miuiBottomFrameViews.clear()
        navBarColor = null
        bottomViewSourceColor = null
        customTypeface = null
        customTypefacePath = null
        hostTypeface = null
        hostTypefaceIdentity = null
        hostContext = null
        homeModuleActivityReference = null
        homeModuleScrollOffsetDpByActivity.clear()
        homeModuleScrollOffsetPxByActivity.clear()
        lastHomeModuleScrollDiagnosticUptimeMs = 0L
    }

    internal fun handleModernPackage(
        packageName: String,
        processName: String,
        appInfo: ApplicationInfo?,
        classLoader: ClassLoader
    ): RuntimeTargetClassifier.Target {
        HookEnvironment.init(classLoader, TAG)
        val target = RuntimeTargetClassifier.classify(
            packageName,
            processName,
            appInfo,
            classLoader
        )
        if (target.isWeTypeHost) {
            rememberHostApkPath(appInfo?.sourceDir)
            publishFrameworkMetadata(packageName, processName)
        }
        if (target.isPhraseHost) {
            startPackageValidationHook(appInfo?.sourceDir, classLoader)
            return target
        }
        if (!target.isSupported) {
            val token = "$packageName:$processName"
            if (ignoredRuntimeTargets.add(token)) {
                Log.i("Skip unsupported runtime target package=$packageName process=$processName reason=${target.reason}")
            }
            return target
        }
        bindModernPreferences()
        val miuiBottomEnabled = MiuiBottomBarPolicy.shouldInstall(
            miuiEnabled = ModernActionSettings.isMiuiBottomEnabled()
        )
        if (target.isSystemServer) {
            if (miuiBottomEnabled && ModernActionSettings.isMiuiUnlockSupportEnabled()) {
                startPermissionHook()
            }
            return target
        }
        startHook(packageName, processName, appInfo, classLoader, miuiBottomEnabled, target)
        return target
    }

    private fun bindModernPreferences() {
        bindModernPreference("swipe_actions") { preferences ->
            ModernActionSettings.bindRemotePreferences(preferences)
        }
        bindModernPreference("wetype_settings") { preferences ->
            ModernActionSettings.bindPersonalizationPreferences(preferences)
        }
        bindModernPreference("wetyper_activation") { preferences ->
            com.kevcore.wetyper.ActivationService.bindEmbeddedPreferences(preferences)
        }
    }

    private fun bindModernPreference(name: String, binder: (SharedPreferences) -> Unit) {
        val preferences = HookEnvironment.remotePreferencesOrNull(name)
        if (preferences == null) {
            Log.i("Diagnostic: Modern remote preferences unavailable name=$name; continue startup")
            return
        }
        runCatching {
            binder(preferences)
        }.onFailure {
            Log.i("Diagnostic: Modern remote preferences bind failed name=$name: ${it.message}")
        }
    }

    private fun startHook(
        packageName: String,
        processName: String,
        appInfo: ApplicationInfo?,
        classLoader: ClassLoader,
        miuiBottomEnabled: Boolean,
        target: RuntimeTargetClassifier.Target
    ) {
        if (target.isWeTypeHost) {
            installWeTypeHooks(packageName, processName, appInfo)
        }
        if (!miuiBottomEnabled || !target.isMiuiImeHost) return

        Log.i("miuiime is supported and enabled")
        val isNonCustomize = target.requiresGenericMiuiCompatibility
        val unlockSupportEnabled = ModernActionSettings.isMiuiUnlockSupportEnabled()
        val preventRemoveEnabled = ModernActionSettings.isMiuiPreventRemoveEnabled()
        val disableXiaoAiEnabled = ModernActionSettings.isMiuiDisableXiaoAiEnabled()
        val colorEnabled = ModernActionSettings.isMiuiColorEnabled()
        val loadDexEnabled = ModernActionSettings.isMiuiLoadDexEnabled()
        installBaseImeHooks(
            unlockSupport = unlockSupportEnabled,
            disableXiaoAi = disableXiaoAiEnabled,
            customizeColor = colorEnabled
        )
        if (preventRemoveEnabled) {
            hookDeleteNotSupportIme(
                "android.inputmethodservice.InputMethodServiceInjector\$MiuiSwitchInputMethodListener",
                classLoader
            )
        }
        hookInputMethodModuleManager(
            isNonCustomize = isNonCustomize,
            unlockSupport = unlockSupportEnabled,
            preventRemove = preventRemoveEnabled,
            disableXiaoAi = disableXiaoAiEnabled,
            loadDex = loadDexEnabled
        )
        Log.i("Success: Install activation-independent MIUI/HyperOS IME unlock hooks")
        if (!ModernActionSettings.isModuleActivated()) return

        if (colorEnabled && isNonCustomize && !target.isWeTypeHost) {
            val injectorClass = loadClassOrNull("android.inputmethodservice.InputMethodServiceInjector")
                ?: loadClassOrNull("android.inputmethodservice.InputMethodServiceStubImpl")
            injectorClass?.let { setPhraseBgColor(it, false) }
        }
        Log.i("Hook MIUI IME Done!")
    }

    private fun installWeTypeHooks(
        sourcePackage: String,
        processName: String,
        appInfo: ApplicationInfo?
    ) {
        rememberHostApkPath(appInfo?.sourceDir)
        WeTypeSettings.configureStorage(sourcePackage)
        WeTypeSettings.initXposed()
        hookActivationHeartbeat(sourcePackage, processName)
        if (ModernActionSettings.isModuleActivated()) {
            hookWeTypeDisableHotUpdate()
            hookWeTypeLocalSignatureCompatibility()
        }
        if (ModernActionSettings.isDebugLogEnabled()) {
            hookWeTypeMigrationDiagnostics()
        }

        val isImeProcess = processName.endsWith(":hld")
        if (!isImeProcess) {
            hookWeTypeIntentEntry()
            hookWeTypeHomeModuleSettingsEntry()
            Log.i(
                "Diagnostic: WeTyper settings entry only " +
                    "package=$sourcePackage process=$processName imeProcess=false"
            )
            return
        }

        ModernConfigReloadHooks.setFeatureHooksInstalled(false)
        ModernConfigReloadHooks.setFeatureHookInstaller { reloadReason ->
            installActivatedWeTypeFeatureHooks(sourcePackage, processName, reloadReason)
        }
        installActivatedWeTypeFeatureHooks(sourcePackage, processName, "package-ready")
    }

    private fun installActivatedWeTypeFeatureHooks(
        sourcePackage: String,
        processName: String,
        reason: String
    ) {
        if (!processName.endsWith(":hld")) return
        WeTypeAppearanceHooks.configureRuntimeHostPackage(sourcePackage)
        if (!ModernActionSettings.isModuleActivated()) {
            Log.i("Skip: WeTyper feature hooks disabled because module is not activated reason=$reason")
            return
        }
        if (!ModernActionSettings.hasAnyInstallableHookWork()) {
            activatedWeTypeFeatureHooksInstalled = true
            ModernConfigReloadHooks.setFeatureHooksInstalled(true)
            Log.i(
                "Skip: WeTyper feature hooks have no active override work " +
                    "package=$sourcePackage process=$processName reason=$reason"
            )
            return
        }

        installUniversalTransparentNavigationBarHookIfEnabled()
        installUniversalFunctionalBottomBarIconHookIfEnabled()

        // MIUI's InputMethodBottomManager paints an opaque navigation color after the
        // keyboard window is attached. Keep that host-owned layer transparent so the
        // window blur/background carrier can actually show through when enabled.
        if (MiuiBottomBarPolicy.shouldInstall(
                miuiEnabled = ModernActionSettings.isMiuiBottomEnabled()
            )
        ) {
            loadClassOrNull("android.inputmethodservice.InputMethodServiceInjector")
                ?.let { setPhraseBgColor(it, true) }
        }

        val classLoader = HookEnvironment.resolveClassLoader(null) ?: return
        if (ModernActionSettings.shouldInstallClipboardLimitHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.ClipboardLimit) {
                WeTypeClipboardLimitHooks.install(classLoader)
            }
        }
        if (ModernActionSettings.shouldInstallSwipeTouchHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.Swipe) {
                ModernSwipeHooks.install(classLoader)
            }
        }
        if (ModernActionSettings.shouldInstallClickFeedbackHook()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.FeedbackClick) {
                ModernSwipeHooks.installClickFeedbackHook()
            }
        }
        if (ModernActionSettings.isPanelBehaviorEnabled()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.Panel) {
                ModernPanelHooks.install(classLoader)
            }
        }
        if (ModernActionSettings.shouldInstallVoiceUiObserver()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.Voice) {
                ModernVoiceUiHooks.install(classLoader)
            }
        }
        if (ModernActionSettings.shouldInstallResourceFallbackHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.ResourceFallback) {
                WeTypeResourceHooks.hookZeroResourceIdColorFallback()
            }
        }
        if (ModernActionSettings.shouldInstallKeyboardPreloadFastFailHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyboardPreloadFastFail) {
                WeTypeResourceHooks.hookFailedAsyncKeyboardPreloadFastFail()
            }
        }

        if (ModernActionSettings.shouldInstallExpandedCandidateHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.ExpandedCandidate) {
                ModernExpandedCandidateHooks.install(classLoader)
            }
        }
        if (ModernActionSettings.shouldInstallLogoFontHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.Font) {
                hookWeTypeFont()
            }
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.Logo) {
                WeTypeResourceHooks.hookKeyboardLogo()
            }
        }
        if (ModernActionSettings.shouldInstallKeyColorHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyColors) {
                hookWeTypeSelfDrawKeyColors()
                installImeActionKeyColorLifecycleHooks(sourcePackage)
            }
        }
        if (ModernActionSettings.shouldInstallKeyCornerHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyCorners) {
                hookWeTypeKeyboardKeyCorner()
            }
        }
        if (ModernActionSettings.shouldInstallPopupHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.Popup) {
                hookWeTypeFloatingKeyPopupCorner()
            }
        }
        if (ModernActionSettings.shouldInstallCandidateHooks()) {
            installDeferredCandidateHooks(
                sourcePackage = sourcePackage,
                processName = processName,
                classLoader = classLoader
            )
        }
        if (ModernActionSettings.shouldInstallWindowHooks() ||
            ModernActionSettings.shouldInstallBackgroundHooks()
        ) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.BackgroundResources) {
                hookWeTypeTransparentColors()
                hookWeTypeXmlDrawables()
            }
        }
        if (ModernActionSettings.shouldInstallWindowHooks() ||
            ModernActionSettings.shouldInstallBackgroundHooks()
        ) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.WindowLifecycle) {
                hookWeTypeWindowBlur()
            }
        }
        if (ModernActionSettings.shouldInstallWindowHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.WindowCorner) {
                hookWeTypeWindowCorner()
            }
        }
        if (ModernActionSettings.shouldInstallToolbarIconHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.ToolbarIcon) {
                WeTypeResourceHooks.hookToolbarIconBackground()
            }
        }
        if (ModernActionSettings.shouldInstallKeyboardJsonResourceHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyboardJsonResource) {
                WeTypeResourceHooks.hookNumberSwitchKeyJsonResource()
            }
        }
        if (ModernActionSettings.isKeyDisplayCustomizationActive()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyDisplayCustomization) {
                WeTypeResourceHooks.hookKeyDisplayCustomizationResources()
            }
        }
        if (ModernActionSettings.shouldInstallKeyLabelHooks()) {
            installWeTypeFeatureHookGroup(WeTypeFeatureHookGroup.KeyLabel) {
                ModernKeyLabelHooks.install()
            }
        }
        activatedWeTypeFeatureHooksInstalled = true
        ModernConfigReloadHooks.setFeatureHooksInstalled(true)
        Log.i(
            "Diagnostic: WeTyper activated native API feature set " +
                "package=$sourcePackage process=$processName imeProcess=true reason=$reason"
        )
    }

    private fun installWeTypeFeatureHookGroup(group: WeTypeFeatureHookGroup, install: () -> Unit) {
        val token = "wetypeFeature:${group.name}"
        if (!installedHookTokens.add(token)) return
        runCatching {
            install()
        }.onFailure {
            installedHookTokens.remove(token)
            Log.i("Failed: Install WeTyper feature hook group=$group")
            Log.i(it)
            reportHookIssue(
                message = "feature hook ${group.name}: ${it.message.orEmpty()}",
                warning = false
            )
        }
    }

    private fun installUniversalTransparentNavigationBarHookIfEnabled() {
        if (!shouldInstallUniversalSystemBottomBar()) return

        val token = "universalBottom:PhoneWindow#setNavigationBarColor"
        if (!installedHookTokens.add(token)) return
        runCatching {
            findMethod("com.android.internal.policy.PhoneWindow") {
                name == "setNavigationBarColor" && parameterTypes.sameAs(Int::class.java)
            }.apply {
                hookBefore { param ->
                    val requestedColor = param.args[0] as? Int
                    bottomViewSourceColor = requestedColor
                    if (isVisibleColor(requestedColor)) navBarColor = requestedColor
                    param.args[0] = Color.TRANSPARENT
                }
                hookAfter { param ->
                    val window = param.thisObject as? Window ?: return@hookAfter
                    val contentColor = resolveSystemBottomBarContentColor(window.decorView)
                    val appearance = if (contentColor == OppoBottomBarPolicy.LIGHT_MODE_ICON_TINT) {
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    } else {
                        0
                    }
                    window.insetsController?.setSystemBarsAppearance(
                        appearance,
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    )
                }
            }
            Log.i("Success: Hook universal system bottom transparent navigation bar")
        }.onFailure {
            installedHookTokens.remove(token)
            Log.i("Failed: Hook universal system bottom transparent navigation bar")
            Log.i(it)
            reportHookIssue(
                message = "system bottom navigation hook: ${it.message.orEmpty()}",
                warning = true
            )
        }
    }

    private fun installUniversalFunctionalBottomBarIconHookIfEnabled() {
        if (!shouldApplySystemBottomBarIconReplacement()) return

        val token = "universalBottom:functionIcons"
        if (!installedHookTokens.add(token)) return
        val failureLogger = throttledSystemBottomIconLogger()
        runCatching {
            val classLoader = HookEnvironment.resolveClassLoader(null) ?: error("ClassLoader unavailable")
            val iconProvider = SystemBottomBarIconProvider(failureLogger)
            findMethod(
                "android.view.ViewGroup",
                classLoader
            ) {
                name == "addView" && parameterTypes.sameAs(
                    View::class.java,
                    Int::class.javaPrimitiveType!!,
                    ViewGroup.LayoutParams::class.java
                )
            }.hookAfter { param ->
                val added = param.args.getOrNull(0) as? View ?: return@hookAfter
                if (!shouldApplySystemBottomBarIconReplacement()) return@hookAfter
                HookEnvironment.postTracked(added, SYSTEM_BOTTOM_BAR_SCAN_DELAY_MS) {
                    scanSystemBottomBarIcons(added, iconProvider, failureLogger)
                }
            }
            findMethod("android.view.View", classLoader) {
                name == "setVisibility" && parameterTypes.sameAs(Int::class.javaPrimitiveType!!)
            }.hookAfter { param ->
                val view = param.thisObject as? View ?: return@hookAfter
                if (view.visibility == View.VISIBLE) {
                    if (!shouldApplySystemBottomBarIconReplacement()) return@hookAfter
                    HookEnvironment.postTracked(view) {
                        scanSystemBottomBarIcons(view, iconProvider, failureLogger)
                    }
                }
            }
            findMethod(
                "android.inputmethodservice.InputMethodService",
                classLoader
            ) {
                name == "onStartInputView" && parameterTypes.size == 2
            }.hookAfter { param ->
                val service = param.thisObject as? InputMethodService ?: return@hookAfter
                val root = service.window?.window?.decorView ?: return@hookAfter
                if (!shouldApplySystemBottomBarIconReplacement()) return@hookAfter
                HookEnvironment.postTracked(root, SYSTEM_BOTTOM_BAR_SCAN_DELAY_MS) {
                    scanSystemBottomBarIcons(root, iconProvider, failureLogger)
                }
            }
            listOf("onWindowHidden", "hideWindow", "onDestroy").forEach { methodName ->
                runCatching {
                    findMethod(
                        "android.inputmethodservice.InputMethodService",
                        classLoader
                    ) { name == methodName && parameterTypes.isEmpty() }.hookAfter { param ->
                        val service = param.thisObject as? InputMethodService ?: return@hookAfter
                        val root = service.window?.window?.decorView ?: return@hookAfter
                        if (!shouldApplySystemBottomBarIconReplacement()) return@hookAfter
                        HookEnvironment.postTracked(root) {
                            scanSystemBottomBarIcons(root, iconProvider, failureLogger)
                        }
                    }
                }.onFailure { failureLogger("optional lifecycle hook $methodName unavailable", it) }
            }
            Log.i("Success: Hook universal system bottom functional icons")
        }.onFailure {
            installedHookTokens.remove(token)
            Log.i("Failed: Hook universal system bottom functional icons")
            Log.i(it)
            reportHookIssue(
                message = "system bottom icon hook: ${it.message.orEmpty()}",
                warning = true
            )
        }
    }

    private fun shouldInstallUniversalSystemBottomBar(): Boolean {
        val universalFamily = OppoBottomBarPolicy.isUniversalFamily(OppoBottomBarPolicy.currentDeviceSignals())
        return OppoBottomBarPolicy.shouldInstall(
            moduleActivated = ModernActionSettings.isModuleActivated(),
            oppoEnabled = ModernActionSettings.isSystemBottomEnabled(),
            miuiEnabled = ModernActionSettings.isMiuiBottomEnabled(),
            oppoFamily = universalFamily
        )
    }

    private fun shouldApplySystemBottomBarIconReplacement(): Boolean =
        shouldInstallUniversalSystemBottomBar() && isSystemBottomBarIconReplacementEnabled()

    private fun scanSystemBottomBarIcons(
        root: View,
        iconProvider: SystemBottomBarIconProvider,
        failureLogger: (String, Throwable?) -> Unit
    ) {
        val renderContext = SystemBottomBarRenderContext.fromSettings()
        scanSystemBottomBarIcons(root, iconProvider, failureLogger, renderContext)
    }

    private fun scanSystemBottomBarIcons(
        root: View,
        iconProvider: SystemBottomBarIconProvider,
        failureLogger: (String, Throwable?) -> Unit,
        renderContext: SystemBottomBarRenderContext
    ) {
        runCatching { replaceSystemBottomBarIconIfTarget(root, iconProvider, renderContext) }
            .onFailure { failureLogger("scan root failed class=${root.javaClass.name}", it) }
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                scanSystemBottomBarIcons(root.getChildAt(index), iconProvider, failureLogger, renderContext)
            }
        }
    }

    private fun isSystemBottomBarIconReplacementEnabled(): Boolean {
        val preset = ModernActionSettings.bottomBarIconPreset()
        if (!SystemBottomBarIconPolicy.isReplacementActive(preset)) return false
        if (preset != SystemBottomBarIconPolicy.PRESET_CUSTOM) return true
        return SystemBottomBarIconPolicy.isCustomAvailable(
            ModernActionSettings.bottomBarCustomBackIconPath(),
            ModernActionSettings.bottomBarCustomRecentIconPath()
        )
    }

    private fun replaceSystemBottomBarIconIfTarget(
        view: View,
        iconProvider: SystemBottomBarIconProvider,
        renderContext: SystemBottomBarRenderContext
    ) {
        val role = OppoBottomBarPolicy.iconRoleForViewId(view.id) ?: return
        val tint = resolveSystemBottomBarIconTint(view, renderContext)
        val icon = iconProvider.newDrawable(view, role) ?: return
        val appliedTag = "${role.name}:$tint:${iconProvider.identityFor(role)}"
        if (view.getTag(SYSTEM_BOTTOM_BAR_ICON_TAG_KEY) == appliedTag) return
        icon.mutate().setColorFilter(tint, PorterDuff.Mode.SRC_IN)
        runCatching { view.foreground = icon }
            .onSuccess {
                view.background?.alpha = 0
                (view as? android.widget.ImageView)?.drawable?.alpha = 0
                view.setTag(SYSTEM_BOTTOM_BAR_ICON_TAG_KEY, appliedTag)
            }
            .onFailure { view.setTag(SYSTEM_BOTTOM_BAR_ICON_TAG_KEY, null) }
            .getOrThrow()
    }

    private fun resolveSystemBottomBarIconTint(view: View, renderContext: SystemBottomBarRenderContext): Int {
        val sampledColor = resolveSystemBottomBarBackgroundColor(view, renderContext)
        if (sampledColor != null) return contentColorForBackground(sampledColor)
        return OppoBottomBarPolicy.iconTintForUiMode(view.resources.configuration.uiMode)
    }

    private fun resolveSystemBottomBarBackgroundColor(
        view: View? = null,
        renderContext: SystemBottomBarRenderContext = SystemBottomBarRenderContext.fromSettings()
    ): Int? {
        if (!ModernActionSettings.isSystemBottomColorEnabled()) return null
        if (!ModernActionSettings.isSystemBottomAutoColorEnabled()) {
            return ModernActionSettings.systemBottomCustomColor()
        }
        val dynamicColor = view?.let { sampledViewBackgroundColor(it, renderContext) }
            ?: bottomViewSourceColor.takeIf(::isVisibleColor)
            ?: navBarColor.takeIf(::isVisibleColor)
        val fallbackColor = ModernActionSettings.systemBottomCustomColor()
        return dynamicColor?.let { blendColors(fallbackColor, it, renderContext.colorBlendPercent / 100f) }
            ?: fallbackColor.takeIf(::isVisibleColor)
    }

    private fun sampledViewBackgroundColor(view: View, renderContext: SystemBottomBarRenderContext): Int? {
        renderContext.viewColorCache[view]?.let { return it }
        val colors = ArrayList<Int>(4)
        renderContext.colorForViewContent(view.rootView ?: view)?.takeIf(::isVisibleColor)?.let(colors::add)
        var current: View? = view
        var depth = 0
        while (current != null && depth < 6) {
            current.background?.let { drawable ->
                renderContext.colorForDrawable(drawable)?.takeIf(::isVisibleColor)?.let(colors::add)
            }
            current = current.parent as? View
            depth++
        }
        view.rootView?.background?.let { drawable ->
            renderContext.colorForDrawable(drawable)?.takeIf(::isVisibleColor)?.let(colors::add)
        }
        val color = mergeSampledColors(colors, renderContext.sampleBlurPercent)
        if (color != null && isVisibleColor(color)) {
            renderContext.viewColorCache[view] = color
        }
        return color
    }

    private fun isVisibleColor(color: Int?): Boolean =
        color != null && Color.alpha(color) > 0

    private fun contentColorForBackground(backgroundColor: Int): Int =
        if (relativeLuminance(backgroundColor) > 0.52) {
            OppoBottomBarPolicy.LIGHT_MODE_ICON_TINT
        } else {
            OppoBottomBarPolicy.DARK_MODE_ICON_TINT
        }

    private fun resolveSystemBottomBarContentColor(view: View? = null): Int {
        val sampledColor = resolveSystemBottomBarBackgroundColor(view)
        if (sampledColor != null) return contentColorForBackground(sampledColor)
        val isDarkMode = isHostDarkMode()
        return if (isDarkMode) TRANSPARENT_BOTTOM_VIEW_DARK_CONTENT else TRANSPARENT_BOTTOM_VIEW_LIGHT_CONTENT
    }

    private fun relativeLuminance(color: Int): Double {
        fun channel(value: Int): Double {
            val normalized = value / 255.0
            return if (normalized <= 0.03928) normalized / 12.92 else Math.pow((normalized + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(Color.red(color)) +
            0.7152 * channel(Color.green(color)) +
            0.0722 * channel(Color.blue(color))
    }

    private fun mergeSampledColors(colors: List<Int>, blurPercent: Int): Int? {
        if (colors.isEmpty()) return null
        if (colors.size == 1 || blurPercent <= 0) return colors.first()
        val blur = blurPercent.coerceIn(0, 100) / 100f
        var totalWeight = 0f
        var a = 0f
        var r = 0f
        var g = 0f
        var b = 0f
        colors.take(6).forEachIndexed { index, color ->
            val nearWeight = if (index == 0) 1f else blur / (index + 1)
            val weight = max(0.08f, nearWeight)
            totalWeight += weight
            a += Color.alpha(color) * weight
            r += Color.red(color) * weight
            g += Color.green(color) * weight
            b += Color.blue(color) * weight
        }
        if (totalWeight <= 0f) return colors.first()
        return Color.argb(
            (a / totalWeight).toInt().coerceIn(0, 255),
            (r / totalWeight).toInt().coerceIn(0, 255),
            (g / totalWeight).toInt().coerceIn(0, 255),
            (b / totalWeight).toInt().coerceIn(0, 255)
        )
    }

    private fun blendColors(base: Int, overlay: Int, fraction: Float): Int {
        val amount = fraction.coerceIn(0f, 1f)
        fun channel(baseValue: Int, overlayValue: Int): Int =
            (baseValue + (overlayValue - baseValue) * amount).toInt().coerceIn(0, 255)
        return Color.argb(
            channel(Color.alpha(base), Color.alpha(overlay)),
            channel(Color.red(base), Color.red(overlay)),
            channel(Color.green(base), Color.green(overlay)),
            channel(Color.blue(base), Color.blue(overlay))
        )
    }

    private data class SystemBottomBarRenderContext(
        val sampleBlurPercent: Int,
        val colorBlendPercent: Int,
        val drawableColorCache: MutableMap<Drawable, Int?>,
        val viewColorCache: MutableMap<View, Int>,
        val viewContentColorCache: MutableMap<View, Int?>
    ) {
        fun colorForDrawable(drawable: Drawable): Int? =
            drawableColorCache.getOrPut(drawable) { sampleDrawableColor(drawable) }

        fun colorForViewContent(view: View): Int? =
            viewContentColorCache.getOrPut(view) { sampleBottomContentColor(view) }

        private fun sampleBottomContentColor(view: View): Int? {
            val width = view.width
            val height = view.height
            if (width <= 0 || height <= 0) return null
            val bitmap = runCatching {
                val size = 12
                Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
                    val canvas = Canvas(bitmap)
                    val sampleTop = height * 0.72f
                    val sampleHeight = (height - sampleTop).coerceAtLeast(1f)
                    canvas.scale(size / width.toFloat(), size / sampleHeight)
                    canvas.translate(0f, -sampleTop)
                    view.draw(canvas)
                }
            }.getOrNull() ?: return null
            val color = averageBitmapColor(bitmap)
            bitmap.recycle()
            return color
        }

        private fun sampleDrawableColor(drawable: Drawable): Int? {
            val color = (drawable as? ColorDrawable)?.color
            if (isVisibleStaticColor(color)) return color
            val bitmap = runCatching {
                val size = 12
                Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
                    val canvas = Canvas(bitmap)
                    val oldBounds = Rect(drawable.bounds)
                    try {
                        drawable.setBounds(0, 0, size, size)
                        drawable.draw(canvas)
                    } finally {
                        drawable.setBounds(oldBounds)
                    }
                }
            }.getOrNull() ?: return null
            val sampledColor = averageBitmapColor(bitmap)
            bitmap.recycle()
            return sampledColor
        }

        private fun averageBitmapColor(bitmap: Bitmap): Int? {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            var count = 0
            for (y in 0 until bitmap.height step 2) {
                for (x in 0 until bitmap.width step 2) {
                    val pixel = bitmap.getPixel(x, y)
                    val alpha = Color.alpha(pixel)
                    if (alpha <= 8) continue
                    a += alpha
                    r += Color.red(pixel)
                    g += Color.green(pixel)
                    b += Color.blue(pixel)
                    count++
                }
            }
            if (count <= 0) return null
            return Color.argb(a / count, r / count, g / count, b / count)
        }

        companion object {
            fun fromSettings(): SystemBottomBarRenderContext =
                SystemBottomBarRenderContext(
                    sampleBlurPercent = ModernActionSettings.systemBottomSampleBlurPercent(),
                    colorBlendPercent = ModernActionSettings.systemBottomColorBlendPercent(),
                    drawableColorCache = WeakHashMap(),
                    viewColorCache = WeakHashMap(),
                    viewContentColorCache = WeakHashMap()
                )

            private fun isVisibleStaticColor(color: Int?): Boolean =
                color != null && Color.alpha(color) > 0
        }
    }

    private inner class SystemBottomBarIconProvider(
        private val failureLogger: (String, Throwable?) -> Unit
    ) {
        private var backCachedIdentity: String? = null
        private var recentAppsCachedIdentity: String? = null
        private var backConstantState: Drawable.ConstantState? = null
        private var recentAppsConstantState: Drawable.ConstantState? = null

        fun identityFor(role: OppoBottomBarPolicy.IconRole): String =
            iconConfigFor(role).identity

        fun newDrawable(view: View, role: OppoBottomBarPolicy.IconRole): Drawable? {
            val constantState = constantStateFor(view, role)
            if (constantState != null) return constantState.newDrawable(view.resources).mutate()
            val config = iconConfigFor(role)
            if (config.path.isBlank()) return null
            return Drawable.createFromPath(config.path)?.mutate()
        }

        private fun constantStateFor(view: View, role: OppoBottomBarPolicy.IconRole): Drawable.ConstantState? {
            val config = iconConfigFor(role)
            val cached = when (role) {
                OppoBottomBarPolicy.IconRole.BACK -> backConstantState.takeIf { backCachedIdentity == config.identity }
                OppoBottomBarPolicy.IconRole.RECENT_APPS -> recentAppsConstantState.takeIf { recentAppsCachedIdentity == config.identity }
            }
            if (cached != null) return cached
            val state = if (config.resId != 0) {
                runCatching {
                    getModuleResources(view.resources).getDrawable(config.resId, view.context.theme).constantState
                }.onFailure {
                    failureLogger("module drawable load failed role=$role resId=${config.resId}", it)
                }.getOrNull()
            } else {
                runCatching { Drawable.createFromPath(config.path)?.constantState }
                    .onFailure { failureLogger("custom drawable load failed role=$role path=${config.path}", it) }
                    .getOrNull()
            }
            if (state == null) {
                if (config.resId != 0 || config.path.isNotBlank()) {
                    failureLogger("bottom bar drawable constantState missing role=$role identity=${config.identity}", null)
                }
                return null
            }
            when (role) {
                OppoBottomBarPolicy.IconRole.BACK -> {
                    backCachedIdentity = config.identity
                    backConstantState = state
                }
                OppoBottomBarPolicy.IconRole.RECENT_APPS -> {
                    recentAppsCachedIdentity = config.identity
                    recentAppsConstantState = state
                }
            }
            return state
        }

        private fun iconConfigFor(role: OppoBottomBarPolicy.IconRole): IconConfig {
            val preset = ModernActionSettings.bottomBarIconPreset()
            return when (preset) {
                SystemBottomBarIconPolicy.PRESET_VIVO -> {
                    val resId = when (role) {
                        OppoBottomBarPolicy.IconRole.BACK -> R.drawable.ic_iconify_arrow_back
                        OppoBottomBarPolicy.IconRole.RECENT_APPS -> R.drawable.ic_iconify_apps
                    }
                    IconConfig(resId = resId, path = "", identity = "preset:$preset:${role.name}:$resId")
                }
                SystemBottomBarIconPolicy.PRESET_IOS -> {
                    val resId = when (role) {
                        OppoBottomBarPolicy.IconRole.BACK -> R.drawable.ic_bottom_bar_ios_back
                        OppoBottomBarPolicy.IconRole.RECENT_APPS -> R.drawable.ic_bottom_bar_ios_recent_apps
                    }
                    IconConfig(resId = resId, path = "", identity = "preset:$preset:${role.name}:$resId")
                }
                SystemBottomBarIconPolicy.PRESET_CUSTOM -> {
                    val path = when (role) {
                        OppoBottomBarPolicy.IconRole.BACK -> ModernActionSettings.bottomBarCustomBackIconPath()
                        OppoBottomBarPolicy.IconRole.RECENT_APPS -> ModernActionSettings.bottomBarCustomRecentIconPath()
                    }
                    val file = path.takeIf { it.isNotBlank() }?.let(::File)
                    val stamp = if (file?.isFile == true) "${file.length()}:${file.lastModified()}" else "missing"
                    IconConfig(resId = 0, path = path, identity = "preset:$preset:${role.name}:$path:$stamp")
                }
                else -> IconConfig(resId = 0, path = "", identity = "preset:off:${role.name}")
            }
        }

    }

    private data class IconConfig(
        val resId: Int,
        val path: String,
        val identity: String
    )

    private fun throttledSystemBottomIconLogger(): (String, Throwable?) -> Unit {
        var lastLogMs = 0L
        return { message, throwable ->
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastLogMs > 30_000L) {
                lastLogMs = now
                Log.i("Fail-closed: universal system bottom bar icon hook $message")
                throwable?.let { Log.i(it) }
            }
        }
    }

    private fun installBaseImeHooks(
        unlockSupport: Boolean,
        disableXiaoAi: Boolean,
        customizeColor: Boolean
    ) {
        val injectorClass = loadClassOrNull("android.inputmethodservice.InputMethodServiceInjector")
            ?: loadClassOrNull("android.inputmethodservice.InputMethodServiceStubImpl")
        injectorClass?.let { clazz ->
            if (unlockSupport) hookSIsImeSupport(clazz)
            if (disableXiaoAi) hookIsXiaoAiEnable(clazz)
            if (customizeColor) setPhraseBgColor(clazz, false)
        } ?: Log.e("Failed:Class not found: InputMethodServiceInjector")
    }

    private fun hookInputMethodModuleManager(
        isNonCustomize: Boolean,
        unlockSupport: Boolean,
        preventRemove: Boolean,
        disableXiaoAi: Boolean,
        loadDex: Boolean
    ) {
        runCatching {
            findMethod("android.inputmethodservice.InputMethodModuleManager") {
                name == "loadDex" && parameterTypes.sameAs(ClassLoader::class.java, String::class.java)
            }.hookBefore { param ->
                runCatching {
                    val targetClassLoader = param.args[0] as? ClassLoader ?: return@runCatching
                    val dexPath = param.args[1] as? String ?: return@runCatching
                    if (targetClassLoader !is BaseDexClassLoader) return@runCatching

                    if (loadDex && !isBottomManagerLoaded(targetClassLoader)) {
                        targetClassLoader.invokeMethodAs<Any?>("addDexPath", dexPath)
                    }
                    installBottomManagerHooks(
                        classLoader = targetClassLoader,
                        isNonCustomize = isNonCustomize,
                        unlockSupport = unlockSupport,
                        preventRemove = preventRemove,
                        disableXiaoAi = disableXiaoAi
                    )
                    param.result = null
                }.onFailure {
                    Log.e("Failed:Handle InputMethodModuleManager.loadDex")
                    Log.i(it)
                }
            }
        }.onFailure {
            Log.e("Failed:Hook InputMethodModuleManager.loadDex")
            Log.i(it)
        }
    }

    private fun isBottomManagerLoaded(classLoader: ClassLoader): Boolean =
        runCatching {
            Class.forName(INPUT_METHOD_BOTTOM_MANAGER, true, classLoader)
        }.isSuccess

    private fun installBottomManagerHooks(
        classLoader: ClassLoader,
        isNonCustomize: Boolean,
        unlockSupport: Boolean,
        preventRemove: Boolean,
        disableXiaoAi: Boolean
    ) {
        if (preventRemove) {
            hookDeleteNotSupportIme(
                "$INPUT_METHOD_BOTTOM_MANAGER\$MiuiSwitchInputMethodListener",
                classLoader
            )
        }
        val bottomManagerClass = loadClassOrNull(INPUT_METHOD_BOTTOM_MANAGER, classLoader) ?: run {
            Log.e("Failed:Class not found: $INPUT_METHOD_BOTTOM_MANAGER")
            return
        }

        if (isNonCustomize) {
            if (unlockSupport) hookSIsImeSupport(bottomManagerClass)
            if (disableXiaoAi) hookIsXiaoAiEnable(bottomManagerClass)
        }
        hookMiuiBottomInsetCompatibility(bottomManagerClass)
        hookSupportImeList(bottomManagerClass)
    }

    private fun hookMiuiBottomInsetCompatibility(clazz: Class<*>) {
        val token = classHookToken("miuiBottomInsetCompatibility", clazz)
        if (!installedHookTokens.add(token)) return
        val hookInstalled = runCatching {
            clazz.findMethod {
                name == "addMiuiBottomView" && Modifier.isStatic(modifiers) &&
                    parameterTypes.size >= 6 &&
                    Context::class.java.isAssignableFrom(parameterTypes[0]) &&
                    LayoutInflater::class.java.isAssignableFrom(parameterTypes[1]) &&
                    ViewGroup::class.java.isAssignableFrom(parameterTypes[2]) &&
                    ViewGroup::class.java.isAssignableFrom(parameterTypes[3]) &&
                    View::class.java.isAssignableFrom(parameterTypes[4]) &&
                    View::class.java.isAssignableFrom(parameterTypes[5])
            }.hookAfter { param ->
                val fullscreenArea = param.args.getOrNull(2) as? ViewGroup ?: return@hookAfter
                val inputFrame = param.args.getOrNull(3) as? ViewGroup ?: return@hookAfter
                val rootView = param.args.getOrNull(4) as? View ?: return@hookAfter
                val bottomArea = param.args.getOrNull(5) as? View ?: return@hookAfter
                registerMiuiBottomFrame(fullscreenArea, inputFrame, rootView, bottomArea)
            }
            true
        }.onFailure {
            installedHookTokens.remove(token)
            Log.i("Failed:Hook MIUI bottom inset compatibility")
            Log.i(it)
        }.getOrDefault(false)
        if (!hookInstalled) return
        clazz.declaredMethods
            .filter { it.name == "onWindowShown" || it.name == "changeViewForMiuiBottom" }
            .forEach { method ->
                runCatching {
                    method.isAccessible = true
                    method.hookAfter { reconcileCurrentImeFrame(clazz) }
                }.onFailure {
                    Log.i("Failed:Hook MIUI bottom inset lifecycle method ${method.name}")
                    Log.i(it)
                }
            }
    }

    private fun registerMiuiBottomFrame(
        fullscreenArea: ViewGroup,
        inputFrame: ViewGroup,
        rootView: View,
        bottomArea: View
    ) {
        miuiBottomFrameViews[inputFrame] = Triple(
            WeakReference(fullscreenArea), WeakReference(rootView), WeakReference(bottomArea)
        )
        if (monitoredImeInputFrames.add(inputFrame)) {
            inputFrame.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                reconcileMiuiBottomFrame(inputFrame)
            }
        }
        HookEnvironment.postTracked(inputFrame) { reconcileMiuiBottomFrame(inputFrame) }
    }

    private fun reconcileCurrentImeFrame(clazz: Class<*>) {
        val currentInputFrame = runCatching {
            clazz.getStaticObject("sBottomViewHelper")?.getObjectAs<ViewGroup>("mInputFrame")
        }.getOrNull()
        val inputFrames = currentInputFrame?.let(::listOf) ?: miuiBottomFrameViews.keys.toList()
        inputFrames.forEach { inputFrame ->
            HookEnvironment.postTracked(inputFrame) { reconcileMiuiBottomFrame(inputFrame) }
            inputFrame.postDelayed({ reconcileMiuiBottomFrame(inputFrame) }, 100L)
        }
    }

    private fun reconcileMiuiBottomFrame(inputFrame: ViewGroup) {
        val frameViews = miuiBottomFrameViews[inputFrame] ?: return
        val fullscreenArea = frameViews.first.get() ?: return
        val rootView = frameViews.second.get() ?: return
        val bottomArea = frameViews.third.get() ?: return
        val contentView = (0 until inputFrame.childCount)
            .firstNotNullOfOrNull { index -> inputFrame.getChildAt(index).takeIf { it.visibility == View.VISIBLE } }
        val navigationInset = rootView.rootWindowInsets
            ?.getInsets(WindowInsets.Type.navigationBars())?.bottom
        if (navigationInset == null || navigationInset <= 0 ||
            !isBottomAreaActive(rootView, inputFrame, bottomArea, navigationInset) || contentView == null
        ) {
            restoreMiuiBottomFrame(inputFrame, fullscreenArea)
            return
        }
        val adjustedContent = adjustedImeContentViews[inputFrame]?.get()
        if (adjustedContent != null && adjustedContent !== contentView) {
            restoreMiuiBottomFrame(inputFrame, fullscreenArea)
        }
        val originalPadding = originalImeContentBottomPaddings[contentView]
        val alreadyAdjusted = adjustedImeContentViews[inputFrame]?.get() === contentView &&
            originalPadding == navigationInset && contentView.paddingBottom == 0
        if (!canAdjustMiuiContentInset(inputFrame, contentView, navigationInset, alreadyAdjusted)) {
            if (adjustedImeContentViews[inputFrame]?.get() === contentView) {
                restoreMiuiBottomFrame(inputFrame, fullscreenArea)
            }
            return
        }
        originalImeContentBottomPaddings.putIfAbsent(contentView, contentView.paddingBottom)
        if (!alreadyAdjusted) {
            contentView.setPadding(
                contentView.paddingLeft,
                contentView.paddingTop,
                contentView.paddingRight,
                contentView.paddingBottom - navigationInset
            )
        }
        adjustedImeContentViews[inputFrame] = WeakReference(contentView)
        if (!expandFullscreenArea(fullscreenArea, navigationInset)) {
            restoreMiuiBottomFrame(inputFrame, fullscreenArea)
        }
    }

    private fun canAdjustMiuiContentInset(
        inputFrame: ViewGroup,
        contentView: View,
        navigationInset: Int,
        alreadyAdjusted: Boolean
    ): Boolean {
        if (!contentView.isShown || inputFrame.paddingBottom != 0) return false
        if (alreadyAdjusted) return true
        if (contentView.paddingBottom != navigationInset) return false
        val tolerance = (navigationInset / 3).coerceIn(2, 16)
        val topAligned = abs(contentView.top - inputFrame.paddingTop) <= tolerance
        val bottomAligned = abs(contentView.bottom - inputFrame.height) <= tolerance
        val measuredBottomAligned = abs((contentView.top + contentView.measuredHeight) - inputFrame.height) <= tolerance
        return topAligned && (bottomAligned || measuredBottomAligned)
    }

    private fun expandFullscreenArea(fullscreenArea: ViewGroup, navigationInset: Int): Boolean {
        val params = fullscreenArea.layoutParams ?: return false
        val previous = originalFullscreenAreaHeights[fullscreenArea]
        val currentHeight = params.height
        val baseHeight = when {
            previous == null -> currentHeight
            currentHeight == previous[2] && navigationInset == previous[1] -> return true
            currentHeight == previous[2] || currentHeight == previous[0] -> previous[0]
            else -> currentHeight
        }
        val targetHeight = if (baseHeight >= 0) baseHeight + navigationInset
            else fullscreenArea.measuredHeight + navigationInset
        originalFullscreenAreaHeights[fullscreenArea] = intArrayOf(baseHeight, navigationInset, targetHeight)
        if (currentHeight != targetHeight) {
            params.height = targetHeight
            fullscreenArea.layoutParams = params
        }
        return true
    }

    private fun restoreMiuiBottomFrame(inputFrame: ViewGroup, fullscreenArea: ViewGroup) {
        adjustedImeContentViews.remove(inputFrame)?.get()?.let { view ->
            val paddingBottom = originalImeContentBottomPaddings.remove(view)
            if (paddingBottom != null && view.paddingBottom == 0) {
                view.setPadding(view.paddingLeft, view.paddingTop, view.paddingRight, paddingBottom)
            }
        }
        val height = originalFullscreenAreaHeights.remove(fullscreenArea) ?: return
        val params = fullscreenArea.layoutParams ?: return
        if (params.height == height[2]) {
            params.height = height[0]
            fullscreenArea.layoutParams = params
        }
    }

    private fun isBottomAreaActive(
        rootView: View,
        inputFrame: View,
        bottomArea: View,
        navigationInset: Int
    ): Boolean {
        if (!bottomArea.isShown || bottomArea.height < navigationInset) return false
        val rootLocation = IntArray(2)
        val inputLocation = IntArray(2)
        val bottomLocation = IntArray(2)
        rootView.getLocationOnScreen(rootLocation)
        inputFrame.getLocationOnScreen(inputLocation)
        bottomArea.getLocationOnScreen(bottomLocation)
        val tolerance = (navigationInset / 3).coerceIn(2, 12)
        val bottomTouchesRoot = abs((bottomLocation[1] + bottomArea.height) -
            (rootLocation[1] + rootView.height)) <= tolerance
        val inputTouchesBottom = abs((inputLocation[1] + inputFrame.height) -
            bottomLocation[1]) <= tolerance
        return bottomTouchesRoot && inputTouchesBottom
    }

    private fun hookSupportImeList(clazz: Class<*>) {
        val token = classHookToken("getSupportIme", clazz)
        if (!installedHookTokens.add(token)) return

        runCatching {
            clazz.getDeclaredMethod("getSupportIme").apply {
                isAccessible = true
            }.hookReplace { _ ->
                val bottomViewHelper = clazz.getStaticObject("sBottomViewHelper") ?: return@hookReplace null
                bottomViewHelper.getObjectAs<InputMethodManager>("mImm")?.enabledInputMethodList
            }
        }.onFailure {
            installedHookTokens.remove(token)
            Log.e("Failed:Hook method getSupportIme")
            Log.i(it)
        }
    }

    private fun hookActivationHeartbeat(sourcePackage: String, processName: String) {
        val attachToken = "activationHeartbeat:Application.attach:$sourcePackage:$processName"
        if (installedHookTokens.add(attachToken)) {
            runCatching {
                findMethodInHierarchy("android.app.Application") {
                    name == "attach" && parameterTypes.sameAs(Context::class.java)
                }.hookAfter { param ->
                    val context = param.args[0] as? Context ?: return@hookAfter
                    rememberHostContext(context)
                    ModernActionSettings.bindHookContext(context)
                    ModernConfigReloadHooks.bindProcess(
                        context,
                        runCatching { modulePath }.getOrNull(),
                        processName
                    )
                    if (processName.endsWith(":hld")) {
                        WeTypeClipboardHistoryHostBridge.install(context, context.classLoader)
                        HostRuntimeDefaultsHostBridge.install(context)
                    }
                    if (com.kevcore.wetyper.NetworkAccessGuard.isAppNetworkBlocked(context)) {
                        com.kevcore.wetyper.ActivationService.clearActivation(context)
                        com.kevcore.wetyper.ActivationService.syncActivationToHookConfig(context, false)
                        runCatching {
                            context.sendBroadcast(
                                android.content.Intent("com.kevcore.wetyper.action.RESTART_IME")
                                    .setPackage(sourcePackage)
                                    .addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND)
                            )
                        }
                        Log.i("Success: Revoke activation because network permission/app-op is disabled")
                        return@hookAfter
                    }
                    if (!com.kevcore.wetyper.ActivationService.hasValidatedNetwork(context) &&
                        com.kevcore.wetyper.ActivationService.isLongOfflineExpired(context)
                    ) {
                        Log.i("Diagnostic: Preserve activation while offline/backend verification is unavailable")
                    }
                    WeTypeSettings.configureHostOriginalDefaults(context)
                    if (ModernActionSettings.isModuleActivated()) {
                        WeTypeSettings.ensureHostSnapshot(context)
                    }
                    installActivatedWeTypeFeatureHooks(sourcePackage, processName, "application-attach")
                    ModuleActivationTracker.notifyHookInstallation(
                        context = context,
                        sourcePackage = sourcePackage,
                        sourceProcess = processName,
                        hookPoint = "Application.attach",
                        success = true,
                        frameworkInfo = resolveHookFrameworkInfo()
                    )
                    notifyActivationHeartbeat(
                        context = context,
                        sourcePackage = sourcePackage,
                        sourceProcess = processName,
                        hookPoint = "Application.attach"
                    )
                }
            }.onFailure {
                installedHookTokens.remove(attachToken)
                Log.i("Failed: Hook activation heartbeat Application.attach")
                Log.i(it)
            }
        }

        val inputViewToken =
            "activationHeartbeat:InputMethodService.onStartInputView:$sourcePackage:$processName"
        if (installedHookTokens.add(inputViewToken)) {
            runCatching {
                findMethodInHierarchy("android.inputmethodservice.InputMethodService") {
                    name == "onStartInputView" && parameterTypes.sameAs(
                        View::class.java,
                        Boolean::class.javaPrimitiveType!!
                    )
                }.hookAfter { param ->
                    val service = param.thisObject as? InputMethodService ?: return@hookAfter
                    onImeLifecycleReady(
                        service = service,
                        sourcePackage = sourcePackage,
                        processName = processName,
                        stage = "onStartInputView"
                    )
                }
            }.onFailure {
                installedHookTokens.remove(inputViewToken)
                Log.i("Failed: Hook activation heartbeat InputMethodService.onStartInputView")
                Log.i(it)
                reportHookIssue(
                    message = "InputMethodService.onStartInputView: ${it.message.orEmpty()}",
                    warning = false,
                    sourcePackage = sourcePackage,
                    sourceProcess = processName
                )
            }
        }

        val startInputToken =
            "activationHeartbeat:InputMethodService.onStartInput:$sourcePackage:$processName"
        if (installedHookTokens.add(startInputToken)) {
            runCatching {
                findMethodInHierarchy("android.inputmethodservice.InputMethodService") {
                    name == "onStartInput" && parameterTypes.sameAs(
                        EditorInfo::class.java,
                        Boolean::class.javaPrimitiveType!!
                    )
                }.hookAfter { param ->
                    val service = param.thisObject as? InputMethodService ?: return@hookAfter
                    onImeLifecycleReady(
                        service = service,
                        sourcePackage = sourcePackage,
                        processName = processName,
                        stage = "onStartInput"
                    )
                }
            }.onFailure {
                installedHookTokens.remove(startInputToken)
                Log.i("Failed: Hook activation heartbeat InputMethodService.onStartInput")
                Log.i(it)
                reportHookIssue(
                    message = "InputMethodService.onStartInput: ${it.message.orEmpty()}",
                    warning = false,
                    sourcePackage = sourcePackage,
                    sourceProcess = processName
                )
            }
        }

        val createInputViewToken =
            "activationHeartbeat:InputMethodService.onCreateInputView:$sourcePackage:$processName"
        if (installedHookTokens.add(createInputViewToken)) {
            runCatching {
                findMethodInHierarchy("android.inputmethodservice.InputMethodService") {
                    name == "onCreateInputView" && parameterTypes.isEmpty()
                }.hookAfter { param ->
                    val service = param.thisObject as? InputMethodService ?: return@hookAfter
                    onImeLifecycleReady(
                        service = service,
                        sourcePackage = sourcePackage,
                        processName = processName,
                        stage = "onCreateInputView"
                    )
                }
            }.onFailure {
                installedHookTokens.remove(createInputViewToken)
                Log.i("Failed: Hook activation heartbeat InputMethodService.onCreateInputView")
                Log.i(it)
                reportHookIssue(
                    message = "InputMethodService.onCreateInputView: ${it.message.orEmpty()}",
                    warning = true,
                    sourcePackage = sourcePackage,
                    sourceProcess = processName
                )
            }
        }
    }

    private fun installImeActionKeyColorLifecycleHooks(sourcePackage: String) {
        val startInputToken = "wetypeImeActionKeyColors:onStartInput"
        if (installedHookTokens.add(startInputToken)) {
            runCatching {
                findMethodInHierarchy("android.inputmethodservice.InputMethodService") {
                    name == "onStartInput" && parameterTypes.sameAs(
                        EditorInfo::class.java,
                        Boolean::class.javaPrimitiveType!!
                    )
                }.hookAfter { param -> updateImeActionKeyColorsIfEnabled(param, sourcePackage) }
            }.onFailure {
                installedHookTokens.remove(startInputToken)
                Log.i("Failed: Hook WeType action-key color onStartInput lifecycle")
                Log.i(it)
            }
        }

        val startInputViewToken = "wetypeImeActionKeyColors:onStartInputView"
        if (installedHookTokens.add(startInputViewToken)) {
            runCatching {
                findMethodInHierarchy("android.inputmethodservice.InputMethodService") {
                    name == "onStartInputView" && parameterTypes.sameAs(
                        View::class.java,
                        Boolean::class.javaPrimitiveType!!
                    )
                }.hookAfter { param -> updateImeActionKeyColorsIfEnabled(param, sourcePackage) }
            }.onFailure {
                installedHookTokens.remove(startInputViewToken)
                Log.i("Failed: Hook WeType action-key color onStartInputView lifecycle")
                Log.i(it)
            }
        }
    }

    private fun onImeLifecycleReady(
        service: InputMethodService,
        sourcePackage: String,
        processName: String,
        stage: String
    ) {
        val runtimeHostPackage = service.packageName
            .takeIf(String::isNotBlank)
            ?: sourcePackage
        rememberHostContext(service)
        ModernActionSettings.bindHookContext(service)
        ModernConfigReloadHooks.bindProcess(
            service,
            runCatching { modulePath }.getOrNull(),
            processName
        )
        if (ModernActionSettings.shouldInstallSwipeTouchHooks() ||
            ModernActionSettings.shouldInstallClickFeedbackHook()
        ) {
            ModernSwipeHooks.bindImeService(service)
        } else if (ModernActionSettings.isPanelBehaviorEnabled()) {
            ModernPanelHooks.bindImeService(service)
        }
        ModernConfigReloadHooks.bindImeService(service)
        ModernConfigReloadHooks.markImeReady(stage)
        ModernActivationRevalidator.bind(service)
        installActivatedWeTypeFeatureHooks(
            runtimeHostPackage,
            processName,
            stage
        )
        if (ModernActionSettings.isModuleActivated()) {
            WeTypeSettings.configureHostOriginalDefaults(service)
            WeTypeSettings.ensureHostSnapshot(service)
            if (ModernActionSettings.shouldInstallCandidateHooks()) {
                installDeferredCandidateHooks(
                    sourcePackage = runtimeHostPackage,
                    processName = processName,
                    classLoader = HookEnvironment.resolveClassLoader(null)
                )
            }
        }
        ModuleActivationTracker.notifyHookInstallation(
            context = service,
            sourcePackage = runtimeHostPackage,
            sourceProcess = processName,
            hookPoint = "InputMethodService.$stage",
            success = true,
            frameworkInfo = resolveHookFrameworkInfo()
        )
        notifyActivationHeartbeat(
            context = service,
            sourcePackage = runtimeHostPackage,
            sourceProcess = processName,
            hookPoint = "InputMethodService.$stage"
        )
    }

    private fun updateImeActionKeyColorsIfEnabled(
        param: com.xposed.wetypehook.xposed.HookParam,
        sourcePackage: String
    ) {
        if (!ModernActionSettings.shouldTrackImeActionKeyColors()) return
        val service = param.thisObject as? InputMethodService ?: return
        val editorInfo = param.args.firstOrNull { it is EditorInfo } as? EditorInfo
        val changed = ImeActionKeyColorRuntime.update(editorInfo)
        if (changed || editorInfo != null) {
            WeTypeResourceHooks.refreshImeActionKeyColors(service.window?.window?.decorView)
        }
    }

    private fun installDeferredCandidateHooks(
        sourcePackage: String,
        processName: String,
        classLoader: ClassLoader?
    ) {
        if (!ModernActionSettings.isModuleActivated() ||
            !ModernActionSettings.shouldInstallCandidateHooks()
        ) return
        if (WeTypeResourceHooks.areCandidateAppearanceHooksInstalled()) return
        val candidateReady =
            loadClassOrNull(
                "com.tencent.wetype.plugin.hld.candidate.ImeCandidateView",
                classLoader
            ) != null ||
                loadClassOrNull(
                    "com.tencent.wetype.plugin.hld.candidate.selfdraw.scrollview.SelfDrawScrollView",
                    classLoader
                ) != null
        if (!candidateReady) {
            Log.i("Deferred: candidate classes are not ready; retry on next input view")
            return
        }

        val token = buildString {
            append(sourcePackage)
            append(':')
            append(processName)
            append('@')
            append(System.identityHashCode(classLoader))
            append(":deferredCandidateHooks")
        }
        if (!installedHookTokens.add(token)) return
        runCatching {
            hookWeTypeCandidateSpecialTextColor()
            hookWeTypeCandidateBackgroundAlpha()
            hookWeTypeCandidateBackgroundLeftMargin()
            hookWeTypeCandidateBackgroundCorner()
            hookWeTypeCandidatePinyinLeftMargin()
            Log.i("Success: Install deferred candidate hooks after input view ready token=$token")
        }.onFailure {
            installedHookTokens.remove(token)
            Log.i("Failed: Install deferred candidate hooks")
            Log.i(it)
            reportHookIssue(
                message = "deferred candidate hook: ${it.message.orEmpty()}",
                warning = true
            )
        }
    }

    private fun rememberHostContext(context: Context) {
        val appContext = context.applicationContext ?: context
        hostContext = appContext
        rememberHostApkPath(runCatching { appContext.applicationInfo.sourceDir }.getOrNull())
    }

    private fun isHostDarkMode(context: Context? = null): Boolean {
        val resources = context?.resources
            ?: hostContext?.resources
            ?: currentApplicationContext()?.resources
            ?: Resources.getSystem()
        return resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    }

    private fun rememberHostApkPath(path: String?) {
        if (path.isNullOrBlank() || hostApkPath == path) return
        hostApkPath = path
        hostTypeface = null
        hostTypefaceIdentity = null
        localSignatureComparatorCacheStamp = null
        localSignatureComparatorCacheMethod = null
        localSignatureComparatorCacheResolved = false
    }

    private fun notifyActivationHeartbeat(
        context: Context,
        sourcePackage: String,
        sourceProcess: String? = null,
        hookPoint: String = "runtime heartbeat"
    ) {
        ModuleActivationTracker.notifyActivationFromHook(
            context = context,
            sourcePackage = sourcePackage,
            sourceProcess = sourceProcess?.takeIf(String::isNotBlank)
                ?: runCatching {
                    context.applicationInfo.processName ?: context.packageName
                }.getOrNull(),
            hookPoint = hookPoint,
            frameworkInfo = resolveHookFrameworkInfo()
        )
    }

    private fun publishFrameworkMetadata(
        sourcePackage: String,
        sourceProcess: String
    ) {
        val context = hostContext ?: currentApplicationContext() ?: return
        ModuleActivationTracker.notifyFrameworkDetected(
            context = context,
            sourcePackage = sourcePackage,
            sourceProcess = sourceProcess.takeIf(String::isNotBlank)
                ?: runCatching {
                    context.applicationInfo.processName ?: context.packageName
                }.getOrNull(),
            frameworkInfo = resolveHookFrameworkInfo()
        )
    }

    private fun reportHookIssue(
        message: String,
        warning: Boolean,
        sourcePackage: String? = null,
        sourceProcess: String? = null
    ) {
        val context = hostContext ?: currentApplicationContext() ?: return
        ModuleActivationTracker.notifyHookIssue(
            context = context,
            sourcePackage = sourcePackage?.takeIf(String::isNotBlank) ?: context.packageName,
            sourceProcess = sourceProcess?.takeIf(String::isNotBlank)
                ?: runCatching {
                    context.applicationInfo.processName ?: context.packageName
                }.getOrNull(),
            message = message,
            warning = warning,
            frameworkInfo = resolveHookFrameworkInfo()
        )
    }

    private fun resolveHookFrameworkInfo(): HookFrameworkInfo? = runCatching {
        val runtimeInfo = HookEnvironment.frameworkInfo()
        val serviceSnapshot = com.kevcore.wetyper.ModernXposedServiceBridge.serviceSnapshot()
        val base = runtimeInfo
            ?.takeIf { it.hasIdentity }
            ?: serviceSnapshot
                ?.let {
                    HookFrameworkInfo(
                        name = it.frameworkName,
                        version = it.frameworkVersion,
                        versionCode = it.frameworkVersionCode,
                        apiVersion = it.apiVersion,
                        properties = it.frameworkProperties
                    )
                }
                ?.takeIf { it.hasIdentity }
        val context = hostContext ?: currentApplicationContext()
        val npatchInfo = context?.let {
            NPatchRuntimeDetector.detect(it, hostApkPath)
        }
        val lspatchInfo = context?.let {
            LSPatchRuntimeDetector.detect(it, hostApkPath)
        }
        when {
            npatchInfo != null -> npatchInfo
                .let {
                    NPatchRuntimeDetector.withEmbeddedModuleFallback(
                        info = it,
                        apkPath = hostApkPath
                    )
                }
                .asFrameworkInfo(base)
            lspatchInfo != null -> lspatchInfo.asFrameworkInfo(base)
            base?.name?.contains("npatch", ignoreCase = true) == true ->
                base.copy(
                    name = "NPatch",
                    injectionMode = if (NPatchRuntimeDetector.hasEmbeddedModule(hostApkPath.orEmpty())) {
                        "集成模式"
                    } else {
                        "本地模式"
                    }
                )
            base?.name?.contains("lspatch", ignoreCase = true) == true ->
                base.copy(name = "LSPatch", injectionMode = "免 Root")
            else -> base?.withMode(resolveInjectionMode(base.name))
        }
    }.getOrNull()

    private fun resolveInjectionMode(frameworkName: String): String? {
        val name = frameworkName.trim()
        if (name.isBlank()) return null
        return when {
            name.contains("npatch", ignoreCase = true) ->
                if (NPatchRuntimeDetector.hasEmbeddedModule(hostApkPath.orEmpty())) {
                    "集成模式"
                } else {
                    "本地模式"
                }
            name.contains("lspatch", ignoreCase = true) -> "免 Root"
            name.contains("lsposed", ignoreCase = true) -> "Root 注入"
            else -> "运行时注入"
        }
    }

    private fun hookWeTypeReferenceModuleFont() {
        WeTypeResourceHooks.hookFont(
            fontAsset = WETYPE_FONT_ASSET,
            getReplacementTypeface = ::getReferenceModuleAssetTypeface
        )
    }

    private fun hookWeTypeFont(enableNumberSwitchJsonPatch: Boolean = true) {
        WeTypeResourceHooks.hookFont(
            fontAsset = WETYPE_FONT_ASSET,
            enableNumberSwitchJsonPatch = enableNumberSwitchJsonPatch,
            getReplacementTypeface = {
                when {
                    WeTypeSettings.isCustomFontEnabledXposed() -> {
                        getCustomTypefaceOrNull()
                            ?: if (WeTypeSettings.isSystemFontEnabledXposed()) Typeface.DEFAULT else getOriginalHostTypefaceOrNull()
                    }
                    WeTypeSettings.isSystemFontEnabledXposed() -> Typeface.DEFAULT
                    else -> getOriginalHostTypefaceOrNull()
                }
            },
            getReplacementTypefaceStateKey = ::weTypeFontTypefaceStateKey
        )
    }

    private fun weTypeFontTypefaceStateKey(): String {
        val customEnabled = WeTypeSettings.isCustomFontEnabledXposed()
        val systemEnabled = WeTypeSettings.isSystemFontEnabledXposed()
        val revision = WeTypeSettings.xposedSnapshotRevision()
        val fontScale = Resources.getSystem().configuration.fontScale
        return when {
            customEnabled -> buildString {
                append("custom:")
                val customPath = WeTypeSettings.getCustomFontPathXposed()
                append(customPath)
                append('|')
                append(WeTypeSettings.getCustomFontNameXposed())
                append("|mtime=")
                append(runCatching { File(customPath).lastModified() }.getOrDefault(0L))
                append("|size=")
                append(runCatching { File(customPath).length() }.getOrDefault(0L))
                append("|systemFallback=")
                append(systemEnabled)
                append("|fontScale=")
                append(fontScale)
                append("|revision=")
                append(revision)
            }
            systemEnabled -> "system:fontScale=$fontScale|revision=$revision"
            else -> "host:revision=$revision"
        }
    }

    private fun hookWeTypeXmlDrawables() {
        WeTypeResourceHooks.hookXmlDrawables(
            drawableReplacements = WETYPE_DRAWABLE_REPLACEMENTS,
            getModuleResources = ::getModuleResources
        )
        WeTypeResourceHooks.hookTransparentDrawables(
            "bg_floating_keyboard",
            "bg_floating_keyboard_dark",
            "bg_floating_keyboard_normal"
        )
    }

    private fun hookWeTypeTransparentColors() {
        WeTypeResourceHooks.hookAppearanceColors(WETYPE_COLOR_REPLACEMENTS)
    }

    private fun hookWeTypeSelfDrawKeyColors() {
        WeTypeResourceHooks.hookSelfDrawKeyColors()
        WeTypeResourceHooks.hookT9SymbolRailBorder()
    }

    private fun hookWeTypeKeyboardKeyCorner() {
        WeTypeResourceHooks.hookKeyboardKeyCorner()
    }

    private fun hookWeTypeFloatingKeyPopupCorner() {
        WeTypeResourceHooks.hookFloatingKeyPopupCorner()
    }

    private fun hookWeTypeCandidateSpecialTextColor() {
        WeTypeResourceHooks.hookCandidateSpecialTextColor()
    }

    private fun hookWeTypeCandidateBackgroundAlpha() {
        WeTypeResourceHooks.hookCandidateBackgroundAlpha()
    }

    private fun hookWeTypeCandidateBackgroundLeftMargin() {
        WeTypeResourceHooks.hookCandidateBackgroundLeftMargin()
    }

    private fun hookWeTypeCandidateBackgroundCorner() {
        WeTypeResourceHooks.hookCandidateBackgroundCorner()
    }

    private fun hookWeTypeCandidatePinyinLeftMargin() {
        WeTypeResourceHooks.hookCandidatePinyinLeftMargin()
    }

    private fun hookWeTypeWindowCorner() {
        WeTypeAppearanceHooks.hookWindowCorner()
    }

    private fun hookWeTypeDisableHotUpdate() {
        if (!ModernActionSettings.isModuleActivated()) {
            Log.i("Skip: WeType hot update blocking disabled because module is not activated")
            return
        }
        if (!WeTypeSettings.isDisableHotUpdateXposed()) {
            Log.i("Skip: WeType hot update blocking disabled by settings")
            return
        }
        WeTypeUpdateHooks.hookDisableHotUpdate()
        WeTypeUpdateHooks.hookOfflineVoiceDownloadGate()
    }

    private fun hookWeTypeLocalSignatureCompatibility() {
        if (!ModernActionSettings.isModuleActivated()) return
        runCatching {
            val preferredClassLoader = loadClassOrNull(
                "com.tencent.wetype.plugin.hld.rescenter.offlineVoice.b"
            )?.classLoader ?: HookEnvironment.resolveClassLoader(null)
            val target = resolveLocalSignatureComparator(preferredClassLoader)
            if (target == null) {
                Log.i("Diagnostic: Skip local WeType signature compatibility comparator; method unresolved")
                return@runCatching
            }
            val token = classHookToken("localSignatureComparator:${target.name}", target.declaringClass)
            if (!installedHookTokens.add(token)) return@runCatching
            target.hookReturnConstant(true)
            Log.i(
                "Success: Hook local WeType signature compatibility comparator " +
                    "method=${target.declaringClass.name}.${target.name}"
            )
        }.onFailure {
            Log.i("Failed: Hook local WeType signature compatibility comparator")
            Log.i(it)
        }
    }

    private fun resolveLocalSignatureComparator(classLoader: ClassLoader?): Method? {
        val stamp = localSignatureComparatorStamp(classLoader)
        if (localSignatureComparatorCacheResolved && localSignatureComparatorCacheStamp == stamp) {
            return localSignatureComparatorCacheMethod
        }

        val candidates = linkedSetOf<Method>()

        fun collect(clazz: Class<*>) {
            clazz.declaredMethods.filterTo(candidates) { method ->
                method.parameterTypes.size == 2 &&
                    method.parameterTypes.all { type ->
                        type.isArray && type.componentType == Signature::class.java
                    } &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
        }

        loadClassOrNull(
            "com.tencent.wetype.plugin.hld.utils.r1",
            classLoader
        )?.let(::collect)

        if (candidates.isEmpty()) {
            val apkPath = hostApkPath
            if (!apkPath.isNullOrBlank()) {
                val dex = DexFile(apkPath)
                try {
                    val entries = dex.entries()
                    while (entries.hasMoreElements()) {
                        val className = entries.nextElement()
                        if (!className.startsWith("com.tencent.wetype.plugin.hld.utils.")) continue
                        loadClassOrNull(className, classLoader)?.let(::collect)
                    }
                } finally {
                    runCatching { dex.close() }
                }
            }
        }

        val target = candidates.singleOrNull()
        if (target == null) {
            Log.i(
                "Diagnostic: Cache local WeType signature compatibility miss candidates=" +
                    candidates.size + " methods=" + candidates.joinToString { method ->
                        "${method.declaringClass.name}.${method.name}"
                    }
            )
        }
        localSignatureComparatorCacheStamp = stamp
        localSignatureComparatorCacheMethod = target
        localSignatureComparatorCacheResolved = true
        return target
    }

    private fun localSignatureComparatorStamp(classLoader: ClassLoader?): String {
        val apkPath = hostApkPath.orEmpty()
        val apk = apkPath.takeIf { it.isNotBlank() }?.let(::File)
        return buildString {
            append(apkPath)
            append('|')
            append(apk?.length() ?: -1L)
            append('|')
            append(apk?.lastModified() ?: -1L)
            append('|')
            append(System.identityHashCode(classLoader))
        }
    }

    private fun hookWeTypeMigrationDiagnostics() {
        if (!ModernActionSettings.isDebugLogEnabled()) return
        runCatching {
            val clazz = loadClassOrNull("com.tencent.wetype.plugin.hld.engine.b")
                ?: error("Migration engine bridge class not found")
            val candidates = clazz.declaredMethods.filter { method ->
                method.parameterTypes.contentEquals(
                    arrayOf(String::class.java, String::class.java)
                ) && method.returnType == Boolean::class.javaPrimitiveType
            }
            if (candidates.size != 2) {
                Log.i(
                    "Diagnostic: Skip migration engine result hooks candidates=" +
                        candidates.joinToString { it.name }
                )
                return@runCatching
            }
            candidates.forEach { method ->
                val token = classHookToken("migrationEngine:${method.name}", clazz)
                if (!installedHookTokens.add(token)) return@forEach
                method.hookAfter { param ->
                    val path = param.args.getOrNull(0) as? String
                    val file = path?.let(::File)
                    Log.i(
                        "Diagnostic: Migration engine result method=${method.name} " +
                            "success=${param.result == true} " +
                            "fileExists=${file?.exists() == true} " +
                            "fileSize=${file?.takeIf(File::exists)?.length() ?: -1L}"
                    )
                }
            }
            Log.i(
                "Success: Hook migration engine import/export diagnostics methods=" +
                    candidates.joinToString { it.name }
            )
        }.onFailure {
            Log.i("Failed: Hook migration engine import/export diagnostics")
            Log.i(it)
        }
    }

    private fun hookWeTypeWindowBlur() {
        WeTypeAppearanceHooks.hookWindowBlur()
        WeTypeAppearanceHooks.hookFloatKeyboardBlur()
    }

    private fun hookWeTypeIntentEntry() {
        Log.i("Skip: embedded WeType settings intent entry is disabled in WeTyper")
    }

    private fun hookWeTypeHomeModuleSettingsEntry() {
        val token = "$WETYPE_MAIN_SETTING_ACTIVITY:homeModuleEntry"
        if (!installedHookTokens.add(token)) return
        runCatching {
            val activityClass = loadClassOrNull(WETYPE_MAIN_SETTING_ACTIVITY)
                ?: throw ClassNotFoundException(WETYPE_MAIN_SETTING_ACTIVITY)
            activityClass.findMethodInHierarchy {
                name == "onCreate" && parameterTypes.sameAs(Bundle::class.java)
            }.hookAfter { param ->
                val activity = param.thisObject as? Activity ?: return@hookAfter
                scheduleAttachWeTypeHomeModuleEntry(activity)
            }
            activityClass.findMethodInHierarchy {
                name == "onResume" && parameterTypes.isEmpty()
            }.hookAfter { param ->
                val activity = param.thisObject as? Activity ?: return@hookAfter
                scheduleAttachWeTypeHomeModuleEntry(activity)
            }
            activityClass.findMethodInHierarchy {
                name == "onActivityResult" && parameterTypes.sameAs(
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!,
                    Intent::class.java
                )
            }.hookAfter { param ->
                val activity = param.thisObject as? Activity ?: return@hookAfter
                if (activity.javaClass.name != WETYPE_MAIN_SETTING_ACTIVITY) return@hookAfter
                WeTypeEmbeddedSettings.dispatchActivityResult(
                    activity,
                    param.args[0] as Int,
                    param.args[1] as Int,
                    param.args[2] as? Intent
                )
            }
            loadClassOrNull(WETYPE_REACT_ROOT_VIEW)?.let { rootClass ->
                val hookedReactJsEvent = rootClass.declaredMethods
                    .firstOrNull { method ->
                        method.name == "A" && method.parameterTypes.size == 1
                    }
                    ?.apply {
                        isAccessible = true
                        hookAfter { param ->
                            val rootView = param.thisObject as? View ?: return@hookAfter
                            val offsetDp = extractWeTypeHomeScrollOffsetDpFromEvent(param.args.firstOrNull())
                                ?: return@hookAfter
                            scheduleSyncWeTypeHomeModuleEntryFromReactRoot(rootView, offsetDp)
                        }
                    } != null
                if (hookedReactJsEvent) {
                    Log.i("Success: Hook WeType home RN scroll event callback")
                } else {
                    Log.i("Diagnostic: WeType home RN scroll event callback not found")
                }

                val hookedOffsetCallback = rootClass.declaredMethods
                    .firstOrNull { method ->
                        method.name == "B" &&
                            method.parameterTypes.sameAs(Int::class.javaPrimitiveType!!)
                    }
                    ?.apply {
                        isAccessible = true
                        hookAfter { param ->
                            val rootView = param.thisObject as? View ?: return@hookAfter
                            val offsetDp = (param.args.firstOrNull() as? Number)?.toInt()
                            scheduleSyncWeTypeHomeModuleEntryFromReactRoot(rootView, offsetDp)
                        }
                    } != null
                if (hookedOffsetCallback) {
                    Log.i("Success: Hook WeType home RN scroll offset callback")
                } else {
                    Log.i("Diagnostic: WeType home RN scroll offset callback not found")
                }
            } ?: Log.i("Diagnostic: WeType home RN root view class not found")
            hookWeTypeHomeReactScrollView()
            Log.i("Success: Hook WeType home module settings entry")
        }.onFailure {
            installedHookTokens.remove(token)
            Log.e("Failed: Hook WeType home module settings entry")
            Log.i(it)
        }
    }

    private fun hookWeTypeHomeReactScrollView() {
        runCatching {
            val scrollClass = loadClassOrNull(WETYPE_REACT_SCROLL_VIEW)
                ?: run {
                    Log.i("Diagnostic: WeType home ReactScrollView class not found")
                    return
                }
            val token = classHookToken("homeModuleEntry:onScrollChanged", scrollClass)
            if (!installedHookTokens.add(token)) return
            scrollClass.findMethodInHierarchy {
                name == "onScrollChanged" && parameterTypes.sameAs(
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!,
                    Int::class.javaPrimitiveType!!
                )
            }.hookAfter { param ->
                val scrollView = param.thisObject as? View ?: return@hookAfter
                val scrollYPx = (param.args.getOrNull(1) as? Number)?.toInt() ?: return@hookAfter
                scheduleSyncWeTypeHomeModuleEntryFromReactScrollView(scrollView, scrollYPx)
            }
            Log.i("Success: Hook WeType home ReactScrollView onScrollChanged")
        }.onFailure {
            Log.i("Failed: Hook WeType home ReactScrollView onScrollChanged")
            Log.i(it)
        }
    }

    private fun scheduleAttachWeTypeHomeModuleEntry(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        homeModuleActivityReference = WeakReference(activity)
        val decorView = activity.window?.decorView ?: return
        longArrayOf(0L, 80L, 180L, 360L, 720L, 1_200L, 2_400L, 4_800L).forEach { delayMs ->
            HookEnvironment.postTracked(decorView, delayMs) {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    syncWeTypeHomeModuleEntry(activity)
                }
            }
        }
    }

    private fun findActivityFromContext(context: Context?): Activity? {
        var current = context
        var depth = 0
        while (current != null && depth < 8) {
            if (current is Activity) return current
            current = (current as? ContextWrapper)?.baseContext
            depth++
        }
        return null
    }

    private fun scheduleSyncWeTypeHomeModuleEntryFromReactRoot(rootView: View, offsetDp: Int?) {
        rootView.postOnAnimation {
            val activity = findActivityFromContext(rootView.context)
                ?: homeModuleActivityReference?.get()
                ?: return@postOnAnimation
            if (activity.javaClass.name != WETYPE_MAIN_SETTING_ACTIVITY ||
                activity.isFinishing ||
                activity.isDestroyed
            ) {
                return@postOnAnimation
            }
            val resolvedOffsetDp = offsetDp
                ?: readWeTypeHomeCurrentOffsetDpFromRoot(rootView)
                ?: 0
            synchronized(homeModuleScrollOffsetDpByActivity) {
                homeModuleScrollOffsetDpByActivity[activity] = resolvedOffsetDp.coerceAtLeast(0)
            }
            syncWeTypeHomeModuleEntry(activity, logDiagnostic = false)
        }
    }

    private fun scheduleSyncWeTypeHomeModuleEntryFromReactScrollView(scrollView: View, scrollYPx: Int) {
        scrollView.postOnAnimation {
            val activity = findActivityFromContext(scrollView.context)
                ?: homeModuleActivityReference?.get()
                ?: return@postOnAnimation
            if (activity.javaClass.name != WETYPE_MAIN_SETTING_ACTIVITY ||
                activity.isFinishing ||
                activity.isDestroyed
            ) {
                return@postOnAnimation
            }
            val content = activity.findViewById<FrameLayout>(android.R.id.content) ?: return@postOnAnimation
            if (!isViewDescendantOf(scrollView, content)) return@postOnAnimation
            findWeTypeReactRootView(content)?.let { rootView ->
                if (!isViewDescendantOf(scrollView, rootView)) return@postOnAnimation
            }
            val clampedScroll = scrollYPx.coerceAtLeast(0)
            synchronized(homeModuleScrollOffsetPxByActivity) {
                homeModuleScrollOffsetPxByActivity[activity] = clampedScroll
            }
            val now = SystemClock.uptimeMillis()
            if (now - lastHomeModuleScrollDiagnosticUptimeMs > 1_500L) {
                lastHomeModuleScrollDiagnosticUptimeMs = now
                Log.i(
                    "Diagnostic: WeType home ReactScrollView scrollY=$clampedScroll " +
                        "view=${describeHomeView(scrollView)}"
                )
            }
            syncWeTypeHomeModuleEntry(activity, logDiagnostic = false)
        }
    }

    private fun extractWeTypeHomeScrollOffsetDpFromEvent(event: Any?): Int? {
        if (event == null) return null
        val eventName = runCatching {
            event.javaClass.methods
                .firstOrNull { it.name == "getEventName" && it.parameterTypes.isEmpty() }
                ?.invoke(event) as? String
        }.getOrNull()
        if (eventName != "RNOnScrollEvent") return null

        val params = runCatching {
            event.javaClass.methods
                .firstOrNull { it.name == "getParams" && it.parameterTypes.isEmpty() }
                ?.invoke(event)
        }.getOrNull()
        val data = readReadableMapChild(params, "data")
        val contentOffset = readReadableMapChild(data, "contentOffset")
        return readReadableMapNumber(contentOffset, "y")?.toInt()
    }

    private fun readReadableMapChild(map: Any?, key: String): Any? {
        if (map == null) return null
        return runCatching {
            map.javaClass.methods
                .firstOrNull { it.name == "getMap" && it.parameterTypes.sameAs(String::class.java) }
                ?.invoke(map, key)
        }.getOrNull()
    }

    private fun readReadableMapNumber(map: Any?, key: String): Double? {
        if (map == null) return null
        runCatching {
            map.javaClass.methods
                .firstOrNull { it.name == "getDouble" && it.parameterTypes.sameAs(String::class.java) }
                ?.invoke(map, key)
        }.getOrNull()?.let { value ->
            (value as? Number)?.toDouble()?.let { return it }
        }
        return runCatching {
            map.javaClass.methods
                .firstOrNull { it.name == "getInt" && it.parameterTypes.sameAs(String::class.java) }
                ?.invoke(map, key)
        }.getOrNull()?.let { value ->
            (value as? Number)?.toDouble()
        }
    }

    private fun syncWeTypeHomeModuleEntry(activity: Activity, logDiagnostic: Boolean = true) {
        runCatching {
            val content = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
            if (content.width <= 0 || content.height <= 0) {
                HookEnvironment.postTracked(content) { syncWeTypeHomeModuleEntry(activity) }
                return
            }
            var existingEntry = findHomeModuleEntryView(content)
            if (existingEntry != null && existingEntry.getTag(WETYPE_HOME_MODULE_ENTRY_STYLE_TAG_KEY) != WETYPE_HOME_MODULE_ENTRY_STYLE_VERSION) {
                removeHomeModuleEntryTracker(existingEntry)
                (existingEntry.parent as? ViewGroup)?.removeView(existingEntry)
                Log.i("Diagnostic: Removed stale WeType home module entry style=${existingEntry.getTag(WETYPE_HOME_MODULE_ENTRY_STYLE_TAG_KEY)}")
                existingEntry = null
            }
            val entry = existingEntry ?: createWeTypeHomeModuleEntry(activity)
            val currentParent = entry.parent as? ViewGroup
            if (currentParent == null) {
                content.addView(entry, baseHomeModuleOverlayLayoutParams(activity))
            } else if (currentParent === content && entry.layoutParams !is FrameLayout.LayoutParams) {
                entry.layoutParams = baseHomeModuleOverlayLayoutParams(activity)
            }
            installHomeModuleEntryTracker(activity, content, entry)
            val tracker = entry.getTag(WETYPE_HOME_MODULE_ENTRY_TRACKER_TAG_KEY) as? HomeModuleEntryTracker
            updateHomeModuleEntryOverlayPosition(activity, content, entry)
            if (entry.parent === content) {
                entry.bringToFront()
            }
            entry.requestLayout()
            entry.invalidate()
            val entryParent = entry.parent as? ViewGroup
            if (logDiagnostic) {
                Log.i(
                    "Diagnostic: WeType home self-drawn module entry attached " +
                        "content=${describeHomeView(content)} mode=fixed-overlay/react-scroll " +
                        "entryParent=${describeHomeView(entryParent)} " +
                        "contentSize=${content.width}x${content.height} " +
                        "frame=(${tracker?.lastLeftPx},${tracker?.lastTopPx},${tracker?.lastWidthPx}x${tracker?.lastHeightPx}) " +
                        "rightSource=${tracker?.lastRightEdgeSource} right=${tracker?.lastRightEdgePx} " +
                        "offsetPx=${tracker?.lastOffsetPx} collapse=${tracker?.lastCollapseProgress} " +
                        "entry=${describeHomeView(entry)} " +
                        "params=${describeLayoutParams(entry.layoutParams)} rect=${describeGlobalVisibleRect(entry)}"
                )
            }
        }.onFailure {
            Log.e("Failed: Sync WeType home self-drawn settings entry")
            Log.i(it)
        }
    }

    private fun baseHomeModuleOverlayLayoutParams(activity: Activity): FrameLayout.LayoutParams {
        val width = dp(activity, 164f)
        val height = dp(activity, 52f)
        return FrameLayout.LayoutParams(width, height).apply {
            gravity = Gravity.TOP or Gravity.START
        }
    }

    private fun installHomeModuleEntryTracker(activity: Activity, root: FrameLayout, entry: View) {
        val existing = entry.getTag(WETYPE_HOME_MODULE_ENTRY_TRACKER_TAG_KEY) as? HomeModuleEntryTracker
        if (existing?.root === root) return
        existing?.root?.viewTreeObserver?.takeIf { it.isAlive }?.removeOnPreDrawListener(existing.listener)
        val listener = ViewTreeObserver.OnPreDrawListener {
            if (activity.isFinishing || activity.isDestroyed || !isViewDescendantOf(entry, root)) {
                removeHomeModuleEntryTracker(entry)
                return@OnPreDrawListener true
            }
            updateHomeModuleEntryOverlayPosition(activity, root, entry)
            true
        }
        entry.setTag(WETYPE_HOME_MODULE_ENTRY_TRACKER_TAG_KEY, HomeModuleEntryTracker(root, listener))
        root.viewTreeObserver.addOnPreDrawListener(listener)
        entry.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) {
                removeHomeModuleEntryTracker(v)
                v.removeOnAttachStateChangeListener(this)
            }
        })
    }

    private fun removeHomeModuleEntryTracker(entry: View) {
        val tracker = entry.getTag(WETYPE_HOME_MODULE_ENTRY_TRACKER_TAG_KEY) as? HomeModuleEntryTracker ?: return
        tracker.root.viewTreeObserver.takeIf { it.isAlive }?.removeOnPreDrawListener(tracker.listener)
        entry.setTag(WETYPE_HOME_MODULE_ENTRY_TRACKER_TAG_KEY, null)
    }

    private fun updateHomeModuleEntryOverlayPosition(activity: Activity, content: FrameLayout, entry: View) {
        val tracker = entry.getTag(WETYPE_HOME_MODULE_ENTRY_TRACKER_TAG_KEY) as? HomeModuleEntryTracker ?: return
        if (entry.parent !== content) return

        val params = (entry.layoutParams as? FrameLayout.LayoutParams) ?: baseHomeModuleOverlayLayoutParams(activity)
        val offsetPx = resolveWeTypeHomeCurrentOffsetPx(activity)
        val collapseProgress = (offsetPx / dp(activity, 176f).toFloat()).coerceIn(0f, 1f)
        val headerAnchor = tracker.headerAnchorReference?.get()
        val rootSizeChanged = tracker.lastAnchorRootWidthPx != content.width ||
            tracker.lastAnchorRootHeightPx != content.height
        val returnedToTop = offsetPx <= dp(activity, 2f) && tracker.lastOffsetPx > dp(activity, 12f)
        if (!isHomeModuleEntryAnchorAttached(content, headerAnchor) ||
            !isHomeModuleEntryAnchorAttached(content, tracker.titleViewReference?.get()) ||
            rootSizeChanged || returnedToTop
        ) {
            refreshHomeModuleEntryAnchors(content, tracker)
        }
        val anchorFrame = resolveWeTypeHomeAnchorFrame(content, tracker)
        val rawFeatureFrame = resolveWeTypeHomeFeatureFrame(content, entry, tracker)
        val featureFrame = rawFeatureFrame?.takeIf { isWeTypeHomeFeatureFrameNearHeader(content, anchorFrame, it) }
        if (featureFrame != null) {
            tracker.lastFeatureRightEdgePx = featureFrame.right
            tracker.lastFeatureRootWidthPx = content.width
            tracker.verifiedContentColumnRightPx = featureFrame.right
        } else if (rawFeatureFrame != null) {
            tracker.lastFeatureRightEdgePx = 0
            tracker.lastFeatureRootWidthPx = 0
            tracker.verifiedContentColumnRightPx = 0
            tracker.featureCardReference = null
        }
        val (targetRight, rightEdgeSource) = resolveWeTypeHomeEntryRightEdge(
            activity,
            content,
            entry,
            tracker,
            featureFrame,
            anchorFrame
        )
        val minLeft = dp(activity, 16f)
        val maxRight = minOf(targetRight, content.width - dp(activity, 12f))
        val availableWidth = (maxRight - minLeft).coerceAtLeast(0)
        val safeHeight = resolveHomeModuleEntrySafeHeight(activity, anchorFrame, featureFrame, collapseProgress)
        val (width, height) = resolveHomeModuleEntryPresentationSize(
            activity,
            entry,
            safeHeight,
            collapseProgress,
            availableWidth
        )
        val (resolvedWidth, resolvedHeight) = applyHomeModuleEntryFixedPresentation(
            activity,
            entry,
            safeHeight,
            collapseProgress,
            width,
            height
        )
        val targetTop = resolveHomeModuleEntrySafeTop(
            activity,
            content,
            anchorFrame,
            featureFrame,
            resolvedHeight,
            collapseProgress
        )
        val left = (maxRight - resolvedWidth).coerceAtLeast(minLeft)
        val minTop = dp(activity, 16f)
        val featureTopLimit = featureFrame?.top?.minus(dp(activity, 8f))
        val maxTop = minOf(
            content.height - resolvedHeight - dp(activity, 8f),
            featureTopLimit?.minus(resolvedHeight) ?: Int.MAX_VALUE
        ).coerceAtLeast(minTop)
        val top = clampInt(targetTop, minTop, maxTop)
        tracker.lastRightEdgePx = targetRight
        tracker.lastLeftPx = left
        tracker.lastTopPx = top
        tracker.lastWidthPx = resolvedWidth
        tracker.lastHeightPx = resolvedHeight
        tracker.lastOffsetPx = offsetPx
        tracker.lastCollapseProgress = collapseProgress
        tracker.lastRightEdgeSource = rightEdgeSource
        tracker.hasLastFrame = true
        val layoutChanged = params.width != resolvedWidth ||
            params.height != resolvedHeight ||
            params.gravity != (Gravity.TOP or Gravity.START) ||
            params.leftMargin != left ||
            params.topMargin != top ||
            params.rightMargin != 0 ||
            params.bottomMargin != 0
        params.width = resolvedWidth
        params.height = resolvedHeight
        params.gravity = Gravity.TOP or Gravity.START
        params.leftMargin = left
        params.topMargin = top
        params.rightMargin = 0
        params.bottomMargin = 0
        if (layoutChanged || entry.layoutParams !== params) entry.layoutParams = params
        // Keep FrameLayout margins as the source of truth. setX/setY rewrites the
        // rendered position and pins the entry to the root's top-left corner.
        entry.translationX = 0f
        entry.translationY = 0f
        entry.scaleX = 1f
        entry.scaleY = 1f
        entry.alpha = lerpFloat(0.98f, 0.9f, collapseProgress)
        entry.visibility = if (resolvedWidth <= 0 || resolvedHeight <= 0 || availableWidth <= 0) View.INVISIBLE else View.VISIBLE
    }

    private fun refreshHomeModuleEntryAnchors(
        content: FrameLayout,
        tracker: HomeModuleEntryTracker
    ) {
        val title = findWeTypeHomeBrandTitleView(content)
        val header = (
            findWeTypeHomeHeaderAnchor(content, title)
                ?: findWeTypeHomeHeaderNearFeatureCard(content, null)
            )?.takeIf { isWeTypeHomeTopHeaderAnchor(content, it) }

        if (title != null) tracker.titleViewReference = WeakReference(title)
        if (header != null) tracker.headerAnchorReference = WeakReference(header)
        val feature = findWeTypeHomeFeatureCard(content, null)
        if (feature != null && isWeTypeHomeCardRightReference(content, feature)) {
            val featureRect = Rect()
            val contentRect = Rect()
            if (feature.getGlobalVisibleRect(featureRect) && content.getGlobalVisibleRect(contentRect)) {
                featureRect.offset(-contentRect.left, -contentRect.top)
                val headerFrame = header?.let { resolveWeTypeHomeHeaderFrame(content, it) }
                if (isWeTypeHomeFeatureFrameNearHeader(content, headerFrame, featureRect)) {
                    tracker.featureCardReference = WeakReference(feature)
                    tracker.lastFeatureRightEdgePx = featureRect.right
                    tracker.lastFeatureRootWidthPx = content.width
                    tracker.verifiedContentColumnRightPx = featureRect.right
                }
            }
        }
        tracker.lastAnchorRootWidthPx = content.width
        tracker.lastAnchorRootHeightPx = content.height
    }

    private fun resolveWeTypeHomeAnchorFrame(
        content: ViewGroup,
        tracker: HomeModuleEntryTracker
    ): HomeModuleAnchorFrame? {
        val header = tracker.headerAnchorReference?.get()
            ?.takeIf { isHomeModuleEntryAnchorAttached(content, it) && isWeTypeHomeTopHeaderAnchor(content, it) }
            ?: tracker.titleViewReference?.get()?.let { title ->
                val headerAnchor = findWeTypeHomeHeaderAnchor(content, title)
                headerAnchor?.takeIf { isHomeModuleEntryAnchorAttached(content, it) && isWeTypeHomeTopHeaderAnchor(content, it) }
            }
            ?: findWeTypeHomeHeaderAnchor(content)
                ?.takeIf { isHomeModuleEntryAnchorAttached(content, it) && isWeTypeHomeTopHeaderAnchor(content, it) }
            ?: findWeTypeHomeHeaderNearFeatureCard(content, null)
                ?.takeIf { isHomeModuleEntryAnchorAttached(content, it) && isWeTypeHomeTopHeaderAnchor(content, it) }
        val anchor = header ?: return null
        val rect = Rect()
        val rootRect = Rect()
        if (!anchor.getGlobalVisibleRect(rect) || !content.getGlobalVisibleRect(rootRect)) return null
        rect.offset(-rootRect.left, -rootRect.top)
        return HomeModuleAnchorFrame(anchor, normalizeWeTypeHomeHeaderRect(content, rect))
    }

    private fun resolveWeTypeHomeHeaderFrame(content: ViewGroup, header: View): HomeModuleAnchorFrame? {
        val rect = Rect()
        val rootRect = Rect()
        if (!header.getGlobalVisibleRect(rect) || !content.getGlobalVisibleRect(rootRect)) return null
        rect.offset(-rootRect.left, -rootRect.top)
        return HomeModuleAnchorFrame(header, normalizeWeTypeHomeHeaderRect(content, rect))
    }

    private fun resolveWeTypeHomeFeatureFrame(
        content: ViewGroup,
        entry: View,
        tracker: HomeModuleEntryTracker
    ): Rect? {
        val feature = tracker.featureCardReference?.get()
            ?.takeIf {
                isHomeModuleEntryAnchorAttached(content, it) &&
                    it !== entry &&
                    isWeTypeHomeCardRightReference(content, it)
            }
            ?: return null
        val featureRect = Rect()
        val contentRect = Rect()
        if (!feature.getGlobalVisibleRect(featureRect) || !content.getGlobalVisibleRect(contentRect)) return null
        featureRect.offset(-contentRect.left, -contentRect.top)
        return featureRect
    }

    private fun normalizeWeTypeHomeHeaderRect(content: ViewGroup, source: Rect): Rect {
        return Rect(source).apply {
            top = top.coerceAtLeast(0)
            bottom = bottom.coerceAtMost(content.height)
        }
    }

    private fun resolveHomeModuleEntrySafeTop(
        activity: Activity,
        content: ViewGroup,
        anchorFrame: HomeModuleAnchorFrame?,
        featureFrame: Rect?,
        entryHeight: Int,
        collapseProgress: Float
    ): Int {
        val collapse = collapseProgress.coerceIn(0f, 1f)
        val anchorRect = anchorFrame?.rect
        val fallbackTop = lerpInt(dp(activity, 74f), dp(activity, 22f), collapse)
        val safeTop = (anchorRect?.top ?: fallbackTop) +
            lerpInt(dp(activity, 1f), dp(activity, 8f), collapse)
        val featureTopLimit = featureFrame?.top?.minus(dp(activity, 8f))
        return if (featureTopLimit != null && safeTop + entryHeight > featureTopLimit) {
            (featureTopLimit - entryHeight).coerceAtLeast(dp(activity, 16f))
        } else {
            safeTop
        }
    }

    private fun isWeTypeHomeFeatureFrameNearHeader(
        content: ViewGroup,
        anchorFrame: HomeModuleAnchorFrame?,
        featureFrame: Rect
    ): Boolean {
        if (featureFrame.width() <= 0 || featureFrame.height() <= 0) return false
        val top = featureFrame.top
        val bottom = featureFrame.bottom
        if (bottom < -dp(content.context, 24f)) return false
        if (top > dp(content.context, 520f)) return false
        val anchorRect = anchorFrame?.rect
        if (anchorRect != null) {
            val minTop = anchorRect.bottom - dp(content.context, 24f)
            val maxTop = anchorRect.bottom + dp(content.context, 360f)
            return top in minTop..maxTop
        }
        return top in -dp(content.context, 40f)..dp(content.context, 420f)
    }

    private fun resolveHomeModuleEntrySafeHeight(
        activity: Activity,
        anchorFrame: HomeModuleAnchorFrame?,
        featureFrame: Rect?,
        collapseProgress: Float
    ): Int? {
        val anchorRect = anchorFrame?.rect ?: return null
        val safeHeight = anchorRect.height().coerceAtLeast(0)
        return safeHeight.takeIf { it > 0 }
    }

    private fun isHomeModuleEntryAnchorAttached(content: ViewGroup, anchor: View?): Boolean {
        return anchor != null && anchor.isAttachedToWindow && isViewDescendantOf(anchor, content)
    }

    private fun findWeTypeHomeHeaderAnchor(
        root: ViewGroup,
        knownTitle: TextView? = null
    ): View? {
        val title = knownTitle ?: findWeTypeHomeBrandTitleView(root)
        if (title != null) {
            return findCompactHomeHeaderAncestor(title, root) ?: title
        }
        return findCompactHomeHeaderGroup(root, root)
    }

    private fun isWeTypeHomeTopHeaderAnchor(root: ViewGroup, anchor: View): Boolean {
        if (isHomeModuleEntryTagged(anchor) || !anchor.isShown || anchor.width <= 0 || anchor.height <= 0) return false
        val rect = Rect()
        val rootRect = Rect()
        if (!anchor.getGlobalVisibleRect(rect) || !root.getGlobalVisibleRect(rootRect)) return false
        val relativeTop = rect.top - rootRect.top
        val relativeBottom = rect.bottom - rootRect.top
        if (relativeBottom < -dp(root.context, 16f)) return false
        if (relativeTop > dp(root.context, 220f)) return false
        return true
    }

    private fun findWeTypeHomeHeaderNearFeatureCard(root: ViewGroup, entry: View?): View? {
        val feature = findWeTypeHomeFeatureCard(root, entry) ?: return null
        val featureRect = Rect()
        val rootRect = Rect()
        if (!feature.getGlobalVisibleRect(featureRect) || !root.getGlobalVisibleRect(rootRect)) return null

        var best: View? = null
        var bestScore = Int.MIN_VALUE
        fun visit(view: View, depth: Int) {
            if (depth > 18 || view === feature || view === entry || isHomeModuleEntryTagged(view)) return
            val score = scoreWeTypeHomeHeaderNearFeatureCandidate(view, root, rootRect, featureRect)
            if (score > bestScore) {
                best = view
                bestScore = score
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) {
                    visit(view.getChildAt(index), depth + 1)
                }
            }
        }
        visit(root, 0)
        return best?.takeIf { bestScore >= 24 }
    }

    private fun scoreWeTypeHomeHeaderNearFeatureCandidate(
        view: View,
        root: ViewGroup,
        rootRect: Rect,
        featureRect: Rect
    ): Int {
        if (view === root || view.width <= 0 || view.height <= 0 || !view.isShown) return Int.MIN_VALUE
        val rect = Rect()
        if (!view.getGlobalVisibleRect(rect)) return Int.MIN_VALUE
        val relativeTop = rect.top - rootRect.top
        val relativeLeft = rect.left - rootRect.left
        val featureTop = featureRect.top - rootRect.top
        if (relativeTop < 0 || relativeTop >= featureTop) return Int.MIN_VALUE
        if (featureTop - relativeTop > dp(root.context, 176f)) return Int.MIN_VALUE
        if (relativeLeft < 0 || relativeLeft > root.width * 0.64f) return Int.MIN_VALUE
        if (view.width > root.width * 0.72f) return Int.MIN_VALUE
        if (view.height !in dp(root.context, 28f)..dp(root.context, 136f)) return Int.MIN_VALUE

        val texts = collectViewText(view, 6).joinToString(" ")
        var score = 0
        if (texts.contains("微信输入法")) score += 72
        if (texts.contains("简洁") || texts.contains("好用") || texts.contains("打字快")) score += 16
        if (view is TextView) score += 8
        if (view is ViewGroup && view.childCount in 1..8) score += 10
        if (relativeTop in dp(root.context, 36f)..dp(root.context, 132f)) score += 10
        score += (32 - kotlin.math.abs((featureTop - relativeTop) - dp(root.context, 86f)) / dp(root.context, 8f))
            .coerceAtLeast(0)
        if (view.width in dp(root.context, 96f)..dp(root.context, 520f)) score += 8
        if (view.height in dp(root.context, 42f)..dp(root.context, 112f)) score += 8
        if (view.javaClass.name.contains("React")) score += 4
        if (view.background != null) score -= 4
        if (score == 0) return Int.MIN_VALUE
        return score
    }

    private fun findCompactHomeHeaderAncestor(title: TextView, root: ViewGroup): View? {
        var current = title.parent as? View
        var best: View? = null
        var bestScore = Int.MIN_VALUE
        var depth = 0
        while (current != null && current !== root && depth < 8) {
            val score = scoreCompactHomeHeaderCandidate(current, root, requireTextSignal = true)
            if (score > bestScore) {
                best = current
                bestScore = score
            }
            current = current.parent as? View
            depth++
        }
        return best?.takeIf { bestScore >= 28 }
    }

    private fun findCompactHomeHeaderGroup(searchRoot: ViewGroup, root: ViewGroup): View? {
        var best: View? = null
        var bestScore = Int.MIN_VALUE
        fun visit(view: View, depth: Int) {
            if (depth > 10 || isHomeModuleEntryTagged(view)) return
            val score = scoreCompactHomeHeaderCandidate(view, root, requireTextSignal = true)
            if (score > bestScore) {
                best = view
                bestScore = score
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) {
                    visit(view.getChildAt(index), depth + 1)
                }
            }
        }
        visit(searchRoot, 0)
        return best?.takeIf { bestScore >= 30 }
    }

    private fun scoreCompactHomeHeaderCandidate(view: View, root: ViewGroup, requireTextSignal: Boolean): Int {
        if (view === root || view.width <= 0 || view.height <= 0 || !view.isShown) return Int.MIN_VALUE
        if (view !is ViewGroup && requireTextSignal) return Int.MIN_VALUE
        val rect = Rect()
        val rootRect = Rect()
        if (!view.getGlobalVisibleRect(rect) || !root.getGlobalVisibleRect(rootRect)) return Int.MIN_VALUE
        val relativeTop = rect.top - rootRect.top
        val relativeLeft = rect.left - rootRect.left
        if (relativeTop < 0 || relativeTop > dp(root.context, 180f)) return Int.MIN_VALUE
        if (relativeLeft < 0 || relativeLeft > root.width * 0.62f) return Int.MIN_VALUE
        if (view.width >= root.width * 0.72f) return Int.MIN_VALUE
        val minHeight = dp(root.context, 34f)
        val maxHeight = dp(root.context, 132f)
        if (view.height < minHeight || view.height > maxHeight) return Int.MIN_VALUE
        val texts = collectViewText(view, 4).joinToString(" ")
        val hasBrandText = texts.contains("微信输入法")
        val hasSubtitleText = texts.contains("简洁") || texts.contains("好用") || texts.contains("打字快")
        if (!hasBrandText) return Int.MIN_VALUE
        var score = 0
        if (hasBrandText) score += 52
        if (hasSubtitleText) score += 18
        if (view is ViewGroup && view.childCount in 2..8) score += 12
        if (relativeLeft <= dp(root.context, 96f)) score += 10
        if (relativeTop in dp(root.context, 36f)..dp(root.context, 132f)) score += 10
        if (view.width in dp(root.context, 160f)..dp(root.context, 460f)) score += 10
        if (view.height in dp(root.context, 46f)..dp(root.context, 98f)) score += 8
        if (view.javaClass.name.contains("React")) score += 3
        return score
    }

    private fun findWeTypeHomeTitleView(root: ViewGroup): TextView? = findWeTypeHomeBrandTitleView(root)

    private fun findWeTypeHomeBrandTitleView(root: ViewGroup): TextView? {
        var best: TextView? = null
        var bestScore = Int.MIN_VALUE
        fun visit(view: View, depth: Int) {
            if (depth > 20 || isHomeModuleEntryTagged(view)) return
            if (view is TextView) {
                val score = scoreWeTypeHomeTitleCandidate(view, root)
                if (score > bestScore) {
                    best = view
                    bestScore = score
                }
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) {
                    visit(view.getChildAt(index), depth + 1)
                }
            }
        }
        visit(root, 0)
        return best?.takeIf { bestScore >= 24 }
    }

    private fun scoreWeTypeHomeTitleCandidate(view: TextView, root: ViewGroup): Int {
        if (view.width <= 0 || view.height <= 0 || !view.isShown) return Int.MIN_VALUE
        val text = view.text?.toString()?.trim().orEmpty()
        if (text.isBlank()) return Int.MIN_VALUE
        val rect = Rect()
        val rootRect = Rect()
        if (!view.getGlobalVisibleRect(rect) || !root.getGlobalVisibleRect(rootRect)) return Int.MIN_VALUE
        val relativeTop = rect.top - rootRect.top
        if (relativeTop < -dp(root.context, 48f) || relativeTop > dp(root.context, 180f)) return Int.MIN_VALUE
        var score = 0
        if (text == "微信输入法") score += 80
        if (text.contains("微信输入法")) score += 42
        if (text == "设置") return Int.MIN_VALUE
        if (view.textSize >= dp(root.context, 18f)) score += 8
        if (view.textSize >= dp(root.context, 22f)) score += 8
        if (relativeTop <= dp(root.context, 84f)) score += 8
        if (rect.left - rootRect.left <= dp(root.context, 56f)) score += 6
        if (view.maxLines == 1) score += 3
        if (view.javaClass.name.contains("React")) score += 2
        return score
    }

    private fun findHomeModuleEntryView(content: ViewGroup): View? {
        for (i in 0 until content.childCount) {
            val child = content.getChildAt(i)
            if (isHomeModuleEntryTagged(child)) return child
            if (child is ViewGroup) {
                val nested = findHomeModuleEntryView(child)
                if (nested != null) return nested
            }
        }
        return null
    }

    private fun applyHomeModuleEntryFixedPresentation(
        activity: Activity,
        entry: View,
        anchorHeight: Int?,
        collapseProgress: Float,
        widthOverride: Int? = null,
        heightOverride: Int? = null
    ): Pair<Int, Int> {
        val collapse = collapseProgress.coerceIn(0f, 1f)
        applyHomeModuleEntryAppearance(activity, entry)
        val width = widthOverride ?: lerpInt(dp(activity, 220f), dp(activity, 172f), collapse)
        val expandedHeight = (anchorHeight ?: lerpInt(dp(activity, 60f), dp(activity, 34f), collapse))
            .coerceIn(lerpInt(dp(activity, 56f), dp(activity, 30f), collapse), lerpInt(dp(activity, 68f), dp(activity, 36f), collapse))
        val height = heightOverride ?: expandedHeight
        entry.minimumWidth = width
        entry.minimumHeight = height
        entry.setPadding(
            lerpInt(dp(activity, 14f), dp(activity, 10f), collapse),
            lerpInt(dp(activity, 6f), dp(activity, 3f), collapse),
            lerpInt(dp(activity, 16f), dp(activity, 12f), collapse),
            lerpInt(dp(activity, 6f), dp(activity, 3f), collapse)
        )
        (entry.background as? GradientDrawable)?.cornerRadius = lerpInt(dp(activity, 14f), dp(activity, 12f), collapse).toFloat()

        (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_ICON_TAG_KEY) as? TextView)?.let { icon ->
            val iconSize = lerpInt(dp(activity, 32f), dp(activity, 22f), collapse)
            val iconParams = (icon.layoutParams as? LinearLayout.LayoutParams)
                ?: LinearLayout.LayoutParams(iconSize, iconSize)
            iconParams.width = iconSize
            iconParams.height = iconSize
            icon.layoutParams = iconParams
            icon.textSize = lerpFloat(15f, 12f, collapse)
            (icon.background as? GradientDrawable)?.cornerRadius = lerpInt(dp(activity, 10f), dp(activity, 9f), collapse).toFloat()
        }

        (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_TEXT_COLUMN_TAG_KEY) as? LinearLayout)?.let { column ->
            column.setPadding(lerpInt(dp(activity, 12f), dp(activity, 8f), collapse), 0, 0, 0)
            column.gravity = if (collapse >= 0.5f) Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL else Gravity.CENTER_VERTICAL
        }
        (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_TITLE_TAG_KEY) as? TextView)?.let { title ->
            title.textSize = lerpFloat(14f, 12f, collapse)
            title.gravity = if (collapse >= 0.5f) Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL else Gravity.START or Gravity.CENTER_VERTICAL
            title.textAlignment = if (collapse >= 0.5f) View.TEXT_ALIGNMENT_CENTER else View.TEXT_ALIGNMENT_VIEW_START
            title.translationY = 0f
        }
        (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_SUBTITLE_TAG_KEY) as? TextView)?.let { subtitle ->
            subtitle.textSize = lerpFloat(10.5f, 9f, collapse)
            subtitle.alpha = lerpFloat(1f, 0f, collapse)
            subtitle.translationY = lerpFloat(0f, -dp(activity, 3f).toFloat(), collapse)
            subtitle.visibility = if (collapse >= 0.98f) View.INVISIBLE else View.VISIBLE
            subtitle.gravity = if (collapse >= 0.5f) Gravity.CENTER_HORIZONTAL or Gravity.CENTER_VERTICAL else Gravity.START or Gravity.CENTER_VERTICAL
            subtitle.textAlignment = if (collapse >= 0.5f) View.TEXT_ALIGNMENT_CENTER else View.TEXT_ALIGNMENT_VIEW_START
            (subtitle.layoutParams as? LinearLayout.LayoutParams)?.let { subtitleParams ->
                subtitleParams.topMargin = lerpInt(dp(activity, 4f), 0, collapse)
                subtitle.layoutParams = subtitleParams
            }
        }
        return width to height
    }

    private fun resolveHomeModuleEntryPresentationSize(
        activity: Activity,
        entry: View,
        anchorHeight: Int?,
        collapseProgress: Float,
        availableWidth: Int?
    ): Pair<Int, Int> {
        val collapse = collapseProgress.coerceIn(0f, 1f)
        val available = availableWidth ?: dp(activity, 204f)
        if (available <= 0) return 0 to 0
        val preferredMinWidth = dp(activity, 128f)
        val hardMinWidth = dp(activity, 72f)
        val maxWidth = minOf(dp(activity, 204f), available).coerceAtLeast(0)
        val minWidth = minOf(preferredMinWidth, maxWidth).coerceAtMost(maxWidth).coerceAtLeast(minOf(hardMinWidth, maxWidth))
        val measuredWidth = estimateHomeModuleEntryWidth(activity, entry, collapse)
        val width = measuredWidth.coerceIn(minWidth, maxWidth)
        val measuredHeight = estimateHomeModuleEntryHeight(activity, entry, collapse)
        val minimumHeight = lerpInt(dp(activity, 56f), dp(activity, 30f), collapse)
        val maximumHeight = lerpInt(dp(activity, 68f), dp(activity, 36f), collapse)
        val height = anchorHeight
            ?.takeIf { it > 0 }
            ?.coerceIn(minimumHeight, maximumHeight)
            ?: measuredHeight.coerceIn(minimumHeight, maximumHeight)
        return width to height
    }

    private fun estimateHomeModuleEntryWidth(activity: Activity, entry: View, collapseProgress: Float): Int {
        val collapse = collapseProgress.coerceIn(0f, 1f)
        val iconSize = lerpInt(dp(activity, 32f), dp(activity, 24f), collapse)
        val iconGap = lerpInt(dp(activity, 10f), dp(activity, 6f), collapse)
        val startPadding = lerpInt(dp(activity, 14f), dp(activity, 10f), collapse)
        val endPadding = lerpInt(dp(activity, 16f), dp(activity, 12f), collapse)
        val columnPadding = lerpInt(dp(activity, 12f), dp(activity, 8f), collapse)
        val titleWidth = (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_TITLE_TAG_KEY) as? TextView)
            ?.let { title -> title.paint.measureText(title.text?.toString().orEmpty()).toInt() } ?: dp(activity, 88f)
        val subtitleWidth = (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_SUBTITLE_TAG_KEY) as? TextView)
            ?.let { subtitle -> subtitle.paint.measureText(subtitle.text?.toString().orEmpty()).toInt() } ?: dp(activity, 92f)
        val contentWidth = maxOf(titleWidth, subtitleWidth)
        return startPadding + iconSize + iconGap + columnPadding + contentWidth + endPadding
    }

    private fun estimateHomeModuleEntryHeight(activity: Activity, entry: View, collapseProgress: Float): Int {
        val collapse = collapseProgress.coerceIn(0f, 1f)
        val iconSize = lerpInt(dp(activity, 32f), dp(activity, 24f), collapse)
        val topPadding = lerpInt(dp(activity, 6f), dp(activity, 4f), collapse)
        val bottomPadding = lerpInt(dp(activity, 6f), dp(activity, 4f), collapse)
        val title = findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_TITLE_TAG_KEY) as? TextView
        val subtitle = findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_SUBTITLE_TAG_KEY) as? TextView
        val titleHeight = title?.paint?.fontMetricsInt?.let { it.descent - it.ascent } ?: dp(activity, 18f)
        val subtitleHeight = if (collapse >= 0.96f) {
            0
        } else {
            subtitle?.paint?.fontMetricsInt?.let { it.descent - it.ascent } ?: dp(activity, 14f)
        }
        val textGap = if (subtitleHeight > 0) lerpInt(dp(activity, 3f), 0, collapse) else 0
        val contentHeight = if (subtitleHeight > 0) titleHeight + textGap + subtitleHeight else titleHeight
        return topPadding + maxOf(iconSize, contentHeight) + bottomPadding
    }

    private fun clampInt(value: Int, min: Int, max: Int): Int {
        return if (max < min) min else value.coerceIn(min, max)
    }

    private fun isWeTypeHomeStableBrandFrame(root: ViewGroup, anchor: View): Boolean {
        if (isHomeModuleEntryTagged(anchor) || !anchor.isShown || anchor.width <= 0 || anchor.height <= 0) return false
        val rect = Rect()
        val rootRect = Rect()
        if (!anchor.getGlobalVisibleRect(rect) || !root.getGlobalVisibleRect(rootRect)) return false
        val relativeTop = rect.top - rootRect.top
        val relativeLeft = rect.left - rootRect.left
        if (relativeTop < -dp(root.context, 24f) || relativeTop > dp(root.context, 180f)) return false
        if (relativeLeft < 0 || relativeLeft > (root.width * 0.68f).toInt()) return false
        if (rect.width() > (root.width * 0.72f).toInt()) return false
        if (rect.height() !in dp(root.context, 28f)..dp(root.context, 96f)) return false
        return true
    }

    private fun isWeTypeHomeCardRightReference(root: ViewGroup, view: View): Boolean {
        if (view === root || isHomeModuleEntryTagged(view) || !view.isShown || view.width <= 0 || view.height <= 0) {
            return false
        }
        val rect = Rect()
        val rootRect = Rect()
        if (!view.getGlobalVisibleRect(rect) || !root.getGlobalVisibleRect(rootRect)) return false
        val relativeLeft = rect.left - rootRect.left
        val relativeRight = rect.right - rootRect.left
        val minInset = dp(root.context, 8f)
        val fallbackRight = resolveWeTypeHomeFallbackContentRight(root.context, root)
        if (relativeLeft < minInset) return false
        if (relativeRight > root.width - minInset) return false
        if (relativeRight > fallbackRight + dp(root.context, 8f)) return false
        if (rect.width() > root.width - minInset * 2) return false
        val minReferenceWidth = minOf(
            dp(root.context, 280f),
            (root.width * 0.28f).toInt().coerceAtLeast(dp(root.context, 160f))
        )
        if (rect.width() < minReferenceWidth) return false
        return true
    }

    private fun resolveWeTypeHomeEntryRightEdge(
        activity: Activity,
        content: ViewGroup,
        entry: View,
        tracker: HomeModuleEntryTracker,
        featureFrame: Rect? = null,
        anchorFrame: HomeModuleAnchorFrame? = null
    ): Pair<Int, String> {
        val fallbackRight = resolveWeTypeHomeFallbackContentRight(activity, content)
        val maxTrustedRight = fallbackRight + dp(activity, 8f)
        val referenceFrame = featureFrame ?: tracker.featureCardReference?.get()
            ?.takeIf { feature ->
                isHomeModuleEntryAnchorAttached(content, feature) &&
                    feature !== entry &&
                    isWeTypeHomeCardRightReference(content, feature)
            }
            ?.let { feature ->
                val featureRect = Rect()
                val contentRect = Rect()
                if (!feature.getGlobalVisibleRect(featureRect) || !content.getGlobalVisibleRect(contentRect)) {
                    null
                } else {
                    featureRect.offset(-contentRect.left, -contentRect.top)
                    featureRect.takeIf { isWeTypeHomeFeatureFrameNearHeader(content, anchorFrame, it) }
                }
            }
        val measuredRight = referenceFrame
            ?.right
            ?.takeIf { it in dp(activity, 16f)..minOf(content.width - dp(activity, 8f), maxTrustedRight) }
        if (measuredRight != null) {
            return measuredRight to "feature-card-right"
        }

        val cachedRight = when {
            tracker.lastFeatureRightEdgePx > 0 && tracker.lastFeatureRootWidthPx == content.width -> {
                tracker.lastFeatureRightEdgePx
            }
            else -> null
        }?.takeIf { it in dp(activity, 16f)..minOf(content.width - dp(activity, 8f), maxTrustedRight) }
        if (cachedRight != null) {
            return cachedRight to "feature-card-right-cached"
        }
        val verifiedColumnRight = tracker.verifiedContentColumnRightPx
            .takeIf { right ->
                tracker.lastFeatureRootWidthPx == content.width &&
                    right in dp(activity, 16f)..minOf(content.width - dp(activity, 8f), maxTrustedRight)
            }
        if (verifiedColumnRight != null) {
            return verifiedColumnRight to "verified-content-column-right"
        }

        val adaptiveRight = resolveWeTypeHomeAdaptiveCardRight(activity, content, entry)
            ?.takeIf { it in dp(activity, 16f)..minOf(content.width - dp(activity, 8f), maxTrustedRight) }
        if (adaptiveRight != null) {
            tracker.verifiedContentColumnRightPx = adaptiveRight
            tracker.lastFeatureRootWidthPx = content.width
            return adaptiveRight to "adaptive-card-right"
        }

        return fallbackRight to "fixed-content-column-right"
    }

    private fun resolveWeTypeHomeAdaptiveCardRight(
        activity: Activity,
        content: ViewGroup,
        entry: View
    ): Int? {
        val rootRect = Rect()
        if (!content.getGlobalVisibleRect(rootRect)) return null
        val candidates = ArrayList<HomeModuleCardRightCandidate>()
        fun visit(view: View, depth: Int) {
            if (depth > 18 || view === entry || isHomeModuleEntryTagged(view)) return
            val score = scoreWeTypeHomeAdaptiveCardRightCandidate(view, content, rootRect)
            if (score > Int.MIN_VALUE) {
                val rect = Rect()
                if (view.getGlobalVisibleRect(rect)) {
                    candidates += HomeModuleCardRightCandidate(rect.right - rootRect.left, score)
                }
            }
            if (view is ViewGroup) {
                repeat(view.childCount) { index -> visit(view.getChildAt(index), depth + 1) }
            }
        }
        visit(content, 0)
        if (candidates.isEmpty()) return null

        val bucketSize = dp(activity, 4f).coerceAtLeast(1)
        val bucketScores = HashMap<Int, Int>()
        val bucketRights = HashMap<Int, Int>()
        candidates.forEach { candidate ->
            val bucket = (candidate.right + bucketSize / 2) / bucketSize
            bucketScores[bucket] = (bucketScores[bucket] ?: 0) + candidate.score
            bucketRights[bucket] = maxOf(bucketRights[bucket] ?: 0, candidate.right)
        }
        val bestBucket = bucketScores.maxByOrNull { it.value }?.key ?: return null
        return bucketRights[bestBucket]
    }

    private fun scoreWeTypeHomeAdaptiveCardRightCandidate(
        view: View,
        root: ViewGroup,
        rootRect: Rect
    ): Int {
        if (isWeTypeHomeFeatureContainerExcluded(view, root)) return Int.MIN_VALUE
        val rect = Rect()
        if (!view.getGlobalVisibleRect(rect)) return Int.MIN_VALUE
        val relativeTop = rect.top - rootRect.top
        val relativeLeft = rect.left - rootRect.left
        val relativeRight = rect.right - rootRect.left
        val width = rect.width()
        val height = rect.height()
        val minInset = dp(root.context, 8f)
        val fallbackRight = resolveWeTypeHomeFallbackContentRight(root.context, root)
        if (relativeLeft < minInset || relativeRight > root.width - minInset) return Int.MIN_VALUE
        if (relativeRight > fallbackRight + dp(root.context, 8f)) return Int.MIN_VALUE
        if (relativeTop < dp(root.context, 116f) || relativeTop > root.height - dp(root.context, 24f)) return Int.MIN_VALUE
        if (width < dp(root.context, 160f)) return Int.MIN_VALUE
        if (width > minOf(dp(root.context, 760f), (root.width * 0.9f).toInt())) return Int.MIN_VALUE
        if (height !in dp(root.context, 44f)..dp(root.context, 420f)) return Int.MIN_VALUE

        val texts = collectViewText(view, 4).joinToString("").replace(" ", "")
        if (texts.contains("微信输入法") || texts.contains("模块设置")) return Int.MIN_VALUE

        var score = 0
        if (view.background != null) score += 14
        if (view is ViewGroup && view.childCount in 1..16) score += 10
        if (view.javaClass.name.contains("React")) score += 8
        if (view.isClickable || view.isFocusable || view.isLongClickable) score += 8
        if (relativeTop in dp(root.context, 140f)..dp(root.context, 560f)) score += 12
        if (width >= (root.width * 0.42f).toInt()) score += 10
        if (width >= dp(root.context, 280f)) score += 8
        if (height in dp(root.context, 56f)..dp(root.context, 180f)) score += 8
        if (scoreWeTypeHomeFeatureTextSignal(view) > 0) score += 20
        val centeredRight = resolveWeTypeHomeFallbackContentRight(root.context, root)
        score += (24 - (kotlin.math.abs(relativeRight - centeredRight) / dp(root.context, 8f)).coerceAtLeast(0))
            .coerceAtLeast(0)
        return score.takeIf { it >= 24 } ?: Int.MIN_VALUE
    }

    private fun resolveWeTypeHomeFallbackContentRight(activity: Activity, content: ViewGroup): Int =
        resolveWeTypeHomeFallbackContentRight(activity as Context, content)

    private fun resolveWeTypeHomeFallbackContentRight(context: Context, content: ViewGroup): Int {
        val minimumInset = dp(context, WETYPE_HOME_MODULE_ENTRY_RIGHT_INSET_DP)
        val isWide = content.width >= dp(context, 720f)
        val safeInset = if (isWide) dp(context, 72f) else minimumInset
        val availableWidth = (content.width - safeInset * 2).coerceAtLeast(0)
        val maxColumnWidth = dp(
            context,
            if (isWide) WETYPE_HOME_MODULE_ENTRY_TABLET_CONTENT_WIDTH_DP else WETYPE_HOME_MODULE_ENTRY_MAX_CONTENT_WIDTH_DP
        )
        val contentColumnWidth = minOf(availableWidth, maxColumnWidth)
        val centeredColumnRight = (content.width + contentColumnWidth) / 2
        val hardRightLimit = content.width - if (isWide) dp(context, 72f) else dp(context, 8f)
        return centeredColumnRight.coerceIn(minimumInset, hardRightLimit.coerceAtLeast(minimumInset))
    }

    private fun resolveWeTypeHomeCurrentOffsetPx(activity: Activity): Int {
        synchronized(homeModuleScrollOffsetPxByActivity) {
            homeModuleScrollOffsetPxByActivity[activity]
        }?.let { offsetPx ->
            return offsetPx.coerceAtLeast(0)
        }
        synchronized(homeModuleScrollOffsetDpByActivity) {
            homeModuleScrollOffsetDpByActivity[activity]
        }?.let { offsetDp ->
            return dp(activity, offsetDp.coerceAtLeast(0).toFloat())
        }
        val offsetDp = readWeTypeHomeCurrentOffsetDp(activity)
        if (offsetDp <= 0) return 0
        return dp(activity, offsetDp.toFloat())
    }

    private fun readWeTypeHomeCurrentOffsetDp(activity: Activity): Int {
        readWeTypeHomeCurrentOffsetDpFromRoot(
            runCatching {
                activity.javaClass.methods
                    .firstOrNull { it.name == "getMReactRootView" && it.parameterTypes.isEmpty() }
                    ?.invoke(activity)
            }.getOrNull()
        )?.let { return it }

        val decor = activity.window?.decorView
        return findWeTypeReactRootView(decor)
            ?.let(::readWeTypeHomeCurrentOffsetDpFromRoot)
            ?: 0
    }

    private fun readWeTypeHomeCurrentOffsetDpFromRoot(rootView: Any?): Int? {
        if (rootView == null) return null
        runCatching {
            val method = rootView.javaClass.declaredMethods
                .firstOrNull { it.name == "getCurrentOffsetFromRn" && it.parameterTypes.isEmpty() }
                ?: rootView.javaClass.methods
                    .firstOrNull { it.name == "getCurrentOffsetFromRn" && it.parameterTypes.isEmpty() }
            if (method != null) {
                method.isAccessible = true
                val value = (method.invoke(rootView) as? Number)?.toInt()
                if (value != null) return value
            }
        }
        return runCatching {
            val field = rootView.javaClass.declaredFields
                .firstOrNull { it.name == "currentOffsetFromRn" }
            field?.isAccessible = true
            (field?.get(rootView) as? Number)?.toInt()
        }.getOrNull()
    }

    private fun findWeTypeReactRootView(view: View?): View? {
        if (view == null) return null
        val className = view.javaClass.name
        if (className == "com.tencent.wetype.plugin.hld.reactnative.view.c" ||
            (className.contains("reactnative.view") && className.endsWith(".c"))
        ) {
            return view
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                val found = findWeTypeReactRootView(view.getChildAt(index))
                if (found != null) return found
            }
        }
        return null
    }

    private fun findHomeModuleEntrySubView(view: View, tagKey: Int): View? {
        if (view.getTag(tagKey) != null) return view
        val group = view as? ViewGroup ?: return null
        for (index in 0 until group.childCount) {
            val found = findHomeModuleEntrySubView(group.getChildAt(index), tagKey)
            if (found != null) return found
        }
        return null
    }

    private fun findDirectChildContaining(parent: ViewGroup, target: View): View? {
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            if (child === target || isViewDescendantOf(target, child)) return child
        }
        return null
    }

    private fun isViewDescendantOf(view: View, ancestor: View): Boolean {
        var current: View? = view.parent as? View
        while (current != null) {
            if (current === ancestor) return true
            current = current.parent as? View
        }
        return false
    }

    private fun findWeTypeHomeFeatureCard(root: ViewGroup, entry: View?): View? {
        findWeTypeHomeTransferCard(root)?.let { return it }

        val rootRect = Rect()
        if (!root.getGlobalVisibleRect(rootRect)) return null
        var best: View? = null
        var bestScore = Int.MIN_VALUE
        fun visit(view: View, depth: Int) {
            if (depth > 18 || view === entry || isHomeModuleEntryTagged(view)) return
            val score = scoreWeTypeHomeFeatureCardCandidate(view, root, rootRect)
            if (score > bestScore) {
                best = view
                bestScore = score
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) {
                    visit(view.getChildAt(index), depth + 1)
                }
            }
        }
        visit(root, 0)
        return best?.takeIf { bestScore >= 34 }
    }

    private fun scoreWeTypeHomeFeatureCardCandidate(view: View, root: ViewGroup, rootRect: Rect): Int {
        if (isWeTypeHomeFeatureContainerExcluded(view, root)) return Int.MIN_VALUE
        val rect = Rect()
        if (!view.getGlobalVisibleRect(rect)) return Int.MIN_VALUE
        val relativeTop = rect.top - rootRect.top
        val relativeLeft = rect.left - rootRect.left
        val rootWidth = root.width.coerceAtLeast(view.width)
        val textSignal = scoreWeTypeHomeFeatureTextSignal(view)
        if (relativeTop < -dp(root.context, 420f) || relativeTop > root.height) return Int.MIN_VALUE
        if (textSignal <= 0 && relativeTop > dp(root.context, 520f)) return Int.MIN_VALUE
        if (relativeLeft < 0 || relativeLeft > root.width * 0.42f) return Int.MIN_VALUE
        if (view.width < (rootWidth * 0.36f).toInt() && view.width < dp(root.context, 300f)) return Int.MIN_VALUE
        if (view.width > (rootWidth * 0.995f).toInt() && view.height < dp(root.context, 120f)) return Int.MIN_VALUE
        if (view.height !in dp(root.context, 72f)..dp(root.context, 560f)) return Int.MIN_VALUE

        var score = 0
        if (view.background != null) score += 8
        if (view is ViewGroup && view.childCount in 2..12) score += 10
        if (view.javaClass.name.contains("React")) score += 6
        if (view.isClickable || view.isFocusable || view.isLongClickable) score += 6
        if (relativeTop in dp(root.context, 84f)..dp(root.context, 360f)) score += 14
        if (view.width >= (rootWidth * 0.5f).toInt()) score += 8
        if (view.width >= (rootWidth * 0.7f).toInt()) score += 8
        if (view.height >= dp(root.context, 160f)) score += 6
        score += textSignal
        if (collectViewText(view, 4).joinToString(" ").contains("设置")) score -= 16
        return score
    }

    private fun scoreWeTypeHomeFeatureTextSignal(view: View): Int {
        val texts = collectViewText(view, 5).joinToString(" ").replace(" ", "")
        if (isWeTypeHomeTransferText(texts)) return 120
        if (texts.contains("文字整理") || texts.contains("问AI") || texts.contains("DeepSeek")) return 80
        if (texts.contains("立即开启") || texts.contains("关联设备") || texts.contains("已开启")) return 32
        return 0
    }

    private fun findWeTypeHomeTransferCard(root: ViewGroup): View? {
        val titleView = findFirstTransferTextView(root) ?: return null
        var node: View? = titleView
        var fallback: View? = null
        var fallbackScore = Int.MIN_VALUE
        while (node != null && node !== root) {
            val score = scoreWeTypeHomeTransferCardCandidate(node, root)
            if (score > fallbackScore) {
                fallback = node
                fallbackScore = score
            }
            node = node.parent as? View
        }
        return fallback
    }

    private fun scoreWeTypeHomeTransferCardCandidate(view: View, root: ViewGroup): Int {
        if (isWeTypeHomeFeatureContainerExcluded(view, root)) return Int.MIN_VALUE
        val width = view.width
        val height = view.height
        if (width <= 0 || height <= 0) return Int.MIN_VALUE

        val rootWidth = root.width.coerceAtLeast(width)
        val widthSlack = (rootWidth - width).coerceAtLeast(0)
        var score = 0

        if (view === root) score -= 80
        if (width >= dp(root.context, 72f)) score += 8
        if (height >= dp(root.context, 44f)) score += 8
        if (height <= dp(root.context, 260f)) score += 4 else score -= 4
        if (width >= (rootWidth * 0.5f).toInt()) score += 12
        if (width >= (rootWidth * 0.75f).toInt()) score += 12
        score += (40 - (widthSlack / dp(root.context, 12f)).coerceAtLeast(0)).coerceAtLeast(0)
        if (view.background != null) score += 8
        if (view.isClickable || view.isFocusable || view.isLongClickable) score += 6
        score += scoreWeTypeHomeTransferTextSignal(view)
        if (view is ViewGroup) {
            score += when (view.childCount) {
                0 -> -12
                1 -> -8
                2, 3, 4 -> 5
                else -> 2
            }
        } else {
            score -= 6
        }
        val className = view.javaClass.name
        if (className.contains("TextView")) score -= 18
        if (className.contains("ReactViewGroup")) score += 8
        if (view.layoutParams is ViewGroup.MarginLayoutParams) score += 2
        return score
    }

    private fun isWeTypeHomeFeatureContainerExcluded(view: View, root: ViewGroup): Boolean {
        if (view === root || isHomeModuleEntryTagged(view)) return true
        if (view.width <= 0 || view.height <= 0 || !view.isShown) return true
        val className = view.javaClass.name.lowercase()
        if (
            className.contains("scrollview") ||
            className.contains("recyclerview") ||
            className.contains("viewpager") ||
            className.contains("overlay")
        ) return true
        if (view.width >= (root.width * 0.94f).toInt()) return true
        if (view.height >= (root.height * 0.82f).toInt()) return true
        return false
    }

    private fun scoreWeTypeHomeTransferTextSignal(view: View): Int {
        if (isWeTypeHomeTransferText(view.contentDescription)) return 120
        if (view is TextView && isWeTypeHomeTransferText(view.text)) return 120
        if (collectViewText(view, 2).any(::isWeTypeHomeTransferText)) return 60
        return 0
    }

    private fun collectViewText(view: View, depth: Int): List<String> {
        if (depth < 0) return emptyList()
        val result = mutableListOf<String>()
        if (view is TextView) {
            view.text?.toString()?.takeIf { it.isNotEmpty() }?.let(result::add)
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                result += collectViewText(view.getChildAt(index), depth - 1)
            }
        }
        return result
    }

    private fun findFirstTransferTextView(view: View?): TextView? {
        if (view == null || isHomeModuleEntryTagged(view)) return null
        if (view is TextView && isWeTypeHomeTransferText(view.text)) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstTransferTextView(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun isWeTypeHomeTransferText(text: CharSequence?): Boolean {
        val value = text?.toString()?.replace(" ", "")?.trim().orEmpty()
        if (value.isBlank()) return false
        return value.contains("换机助手") ||
            value.contains("跨设备粘贴") ||
            value.contains("跨设备发送") ||
            value.contains("关联电脑") ||
            value.contains("换机") ||
            value.contains("跨设备") ||
            value.contains("电脑")
    }

    private fun resolveHomeModuleEntryColors(activity: Activity): HomeModuleEntryColors {
        val nightMode = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val darkMode = nightMode == Configuration.UI_MODE_NIGHT_YES
        val brandColor = WeTypeSettings.getAppearanceColorXposed("theme_color", activity.resources)
        val baseSurface = if (darkMode) 0xFF1B1B1F.toInt() else 0xFFFFFBFE.toInt()
        val surfaceVariant = if (darkMode) 0xFF2E3138.toInt() else 0xFFE7E8EF.toInt()
        val outlineVariant = if (darkMode) 0xFF3F434B.toInt() else 0xFFD9DCE3.toInt()
        val backgroundColor = SettingsSurfaceMaterialPolicy.blendArgb(
            brandColor,
            baseSurface,
            if (darkMode) 0.08 else 0.05
        )
        val iconBackgroundColor = SettingsSurfaceMaterialPolicy.blendArgb(
            brandColor,
            surfaceVariant,
            if (darkMode) 0.18 else 0.14
        )
        val strokeColor = SettingsSurfaceMaterialPolicy.blendArgb(
            brandColor,
            outlineVariant,
            if (darkMode) 0.10 else 0.06
        )
        val titleColor = SettingsSurfaceMaterialPolicy.ensureContrastArgb(
            if (darkMode) 0xFFF5F7FA.toInt() else 0xFF161A21.toInt(),
            backgroundColor,
            4.5
        )
        val subtitleColor = withAlpha(
            SettingsSurfaceMaterialPolicy.ensureContrastArgb(
                if (darkMode) 0xFFD0D6E0.toInt() else 0xFF5D6674.toInt(),
                backgroundColor,
                3.0
            ),
            if (darkMode) 0xBC else 0xA8
        )
        val iconTextColor = SettingsSurfaceMaterialPolicy.ensureContrastArgb(
            if (darkMode) 0xFFF8FBFF.toInt() else 0xFF111820.toInt(),
            iconBackgroundColor,
            4.5
        )
        return HomeModuleEntryColors(
            backgroundColor = backgroundColor,
            strokeColor = strokeColor,
            iconBackgroundColor = iconBackgroundColor,
            iconTextColor = iconTextColor,
            titleColor = titleColor,
            subtitleColor = subtitleColor
        )
    }

    private fun applyHomeModuleEntryAppearance(activity: Activity, entry: View) {
        val colors = resolveHomeModuleEntryColors(activity)
        (entry.background as? GradientDrawable)?.apply {
            setColor(colors.backgroundColor)
            setStroke(dp(activity, 1f), colors.strokeColor)
        }
        (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_ICON_TAG_KEY) as? TextView)?.let { icon ->
            icon.setTextColor(colors.iconTextColor)
            (icon.background as? GradientDrawable)?.setColor(colors.iconBackgroundColor)
        }
        (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_TITLE_TAG_KEY) as? TextView)
            ?.setTextColor(colors.titleColor)
        (findHomeModuleEntrySubView(entry, WETYPE_HOME_MODULE_ENTRY_SUBTITLE_TAG_KEY) as? TextView)
            ?.setTextColor(colors.subtitleColor)
    }

    private fun createWeTypeHomeModuleEntry(activity: Activity): View {
        val colors = resolveHomeModuleEntryColors(activity)
        return LinearLayout(activity).apply {
            setTag(WETYPE_HOME_MODULE_ENTRY_TAG_KEY, true)
            setTag(WETYPE_HOME_MODULE_ENTRY_STYLE_TAG_KEY, WETYPE_HOME_MODULE_ENTRY_STYLE_VERSION)
            contentDescription = "模块设置"
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            minimumWidth = dp(activity, 232f)
            minimumHeight = dp(activity, 56f)
            elevation = dp(activity, 0.5f).toFloat()
            translationZ = 0f
            setPadding(dp(activity, 14f), dp(activity, 8f), dp(activity, 16f), dp(activity, 8f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(activity, 12f).toFloat()
                setColor(colors.backgroundColor)
                setStroke(dp(activity, 1f), colors.strokeColor)
            }
            foreground = selectableItemBackgroundBorderless(activity)
            setOnClickListener { openWeTypeSettingsFromHome(activity) }
            addView(TextView(activity).apply {
                setTag(WETYPE_HOME_MODULE_ENTRY_ICON_TAG_KEY, this)
                text = "W"
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextColor(colors.iconTextColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(activity, 9f).toFloat()
                    setColor(colors.iconBackgroundColor)
                }
            }, LinearLayout.LayoutParams(dp(activity, 32f), dp(activity, 32f)))
            addView(LinearLayout(activity).apply {
                setTag(WETYPE_HOME_MODULE_ENTRY_TEXT_COLUMN_TAG_KEY, this)
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(activity, 12f), 0, 0, 0)
                addView(TextView(activity).apply {
                    setTag(WETYPE_HOME_MODULE_ENTRY_TITLE_TAG_KEY, this)
                    text = "模块设置"
                    includeFontPadding = false
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(colors.titleColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    typeface = Typeface.DEFAULT_BOLD
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                addView(TextView(activity).apply {
                    setTag(WETYPE_HOME_MODULE_ENTRY_SUBTITLE_TAG_KEY, this)
                    text = "WeTyper 扩展"
                    includeFontPadding = false
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(colors.subtitleColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(activity, 4f)
                })
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun selectableItemBackgroundBorderless(context: Context): Drawable? {
        val outValue = TypedValue()
        return if (context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, outValue, true)) {
            runCatching { context.getDrawable(outValue.resourceId) }.getOrNull()
        } else {
            null
        }
    }

    private fun isHomeModuleEntryTagged(view: View): Boolean =
        view.getTag(WETYPE_HOME_MODULE_ENTRY_TAG_KEY) == true

    private fun openWeTypeSettingsFromHome(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        ModuleActivationTracker.syncActivationFromUiContext(activity)
        val preferEmbedded = runCatching { WeTypeEmbeddedSettings.shouldPreferEmbedded(activity) }.getOrDefault(false)
        val openedEmbedded = if (preferEmbedded) {
            runCatching { WeTypeEmbeddedSettings.show(activity) }.getOrDefault(false)
        } else {
            false
        }
        val openedHost = if (openedEmbedded) {
            false
        } else {
            runCatching { WeTypeHostLauncher.tryShow(activity) }.getOrDefault(false)
        }
        val fallbackEmbedded = if (openedHost || openedEmbedded) {
            false
        } else {
            runCatching { WeTypeEmbeddedSettings.show(activity) }.getOrDefault(false)
        }
        Log.i(
            "Diagnostic: WeType settings entry preferEmbedded=$preferEmbedded " +
                "openedHost=$openedHost openedEmbedded=$openedEmbedded fallbackEmbedded=$fallbackEmbedded " +
                "opened=${openedHost || openedEmbedded || fallbackEmbedded}"
        )
    }

    private fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()

    private fun lerpInt(start: Int, end: Int, progress: Float): Int =
        (start + (end - start) * progress.coerceIn(0f, 1f)).toInt()

    private fun lerpFloat(start: Float, end: Float, progress: Float): Float =
        start + (end - start) * progress.coerceIn(0f, 1f)

    private fun describeHomeView(view: View?): String {
        if (view == null) return "null"
        val base = "${view.javaClass.simpleName}@${Integer.toHexString(System.identityHashCode(view))}"
        return buildString {
            append(base)
            append(" w=").append(view.width)
            append(" h=").append(view.height)
            append(" vis=").append(view.visibility)
            append(" shown=").append(view.isShown)
            if (view is ViewGroup) {
                append(" children=").append(view.childCount)
            }
        }
    }

    private fun describeHomeParent(parent: Any?): String = when (parent) {
        null -> "null"
        is View -> describeHomeView(parent)
        else -> parent.javaClass.name
    }

    private fun describeHomeParentChain(view: View?, stopAt: ViewGroup? = null): String {
        if (view == null) return "null"
        val parts = mutableListOf<String>()
        var current: View? = view
        var depth = 0
        while (current != null && current !== stopAt && depth < 8) {
            parts += describeHomeView(current)
            current = current.parent as? View
            depth++
        }
        if (current == stopAt) {
            parts += describeHomeView(current)
        }
        return parts.joinToString(" <- ")
    }

    private fun describeGlobalVisibleRect(view: View): String {
        val rect = Rect()
        return if (view.getGlobalVisibleRect(rect)) {
            "${rect.left},${rect.top},${rect.right},${rect.bottom}"
        } else {
            "empty"
        }
    }

    private fun describeLayoutParams(params: ViewGroup.LayoutParams?): String {
        params ?: return "null"
        return buildString {
            append(params.javaClass.simpleName)
            append(" w=").append(params.width)
            append(" h=").append(params.height)
            if (params is ViewGroup.MarginLayoutParams) {
                append(" m=")
                    .append(params.leftMargin).append(',')
                    .append(params.topMargin).append(',')
                    .append(params.rightMargin).append(',')
                    .append(params.bottomMargin)
            }
            if (params is LinearLayout.LayoutParams) {
                append(" weight=").append(params.weight)
            }
        }
    }

    private fun getModuleAssetManager(): AssetManager {
        val resolvedModulePath = currentModulePathOrNull()
            ?: error("Module apk path is unavailable")
        val currentStamp = moduleStamp(resolvedModulePath)
        if (moduleResourceStamp != null && moduleResourceStamp != currentStamp) {
            invalidateModuleResources()
        }
        moduleAssetManager?.let { return it }
        val assetManager = AssetManager::class.java.getDeclaredConstructor().newInstance()
        val addAssetPath = assetManagerAddAssetPathMethod ?: AssetManager::class.java.getMethod(
            "addAssetPath",
            String::class.java
        ).also { assetManagerAddAssetPathMethod = it }
        check(addAssetPath.invoke(assetManager, resolvedModulePath) as Int != 0) {
            "Failed to add module asset path: $resolvedModulePath"
        }
        moduleAssetManager = assetManager
        moduleResourceStamp = currentStamp
        return assetManager
    }

    private fun getModuleResources(baseResources: Resources): Resources {
        val resolvedModulePath = currentModulePathOrNull()
        val currentStamp = moduleStamp(resolvedModulePath)
        if (moduleResourceStamp != null && moduleResourceStamp != currentStamp) {
            invalidateModuleResources()
        }
        moduleResources?.let { return it }
        return Resources(
            getModuleAssetManager(),
            baseResources.displayMetrics,
            baseResources.configuration
        ).also { moduleResources = it }
    }

    private fun getCustomTypefaceOrNull(): Typeface? {
        val path = WeTypeSettings.getCustomFontPathXposed().takeIf { it.isNotBlank() } ?: return null
        val identity = customFontIdentity(path)
        customTypeface?.let { cached ->
            if (customTypefacePath == identity && (isReadableCustomFontFile(path) || hasUsableCustomFontDurableCopy(identity))) {
                return cached
            }
        }
        val typeface = loadCustomTypefaceDirect(path, identity)
            ?: loadCustomTypefaceFromRemoteFile(identity)
            ?: loadCustomTypefaceFromDurableCache(identity)
            ?: loadCustomTypefaceFromProvider(identity)
        if (typeface != null) {
            customTypeface = typeface
            customTypefacePath = identity
            Log.i("Success: Load custom WeType font ${WeTypeSettings.getCustomFontNameXposed()}")
        }
        return typeface
    }

    private fun loadCustomTypefaceDirect(path: String, identity: String): Typeface? = runCatching {
        val file = File(path)
        if (!isReadableCustomFontFile(path)) return@runCatching null
        Typeface.createFromFile(file).also {
            copyToCustomFontDurableCache(file, identity)
        }
    }.onFailure {
        Log.i("Failed: Load custom WeType font directly")
        Log.i(it)
    }.getOrNull()

    private fun isReadableCustomFontFile(path: String): Boolean = runCatching {
        val file = File(path)
        file.isFile && file.canRead() && file.length() > 0L
    }.getOrDefault(false)

    private fun loadCustomTypefaceFromRemoteFile(identity: String): Typeface? = runCatching {
        val context = hostContext ?: return@runCatching null
        val cacheFile = customFontDurableFile(identity) ?: return@runCatching null
        if (!cacheFile.isFile || cacheFile.length() <= 0L) {
            HookEnvironment.openRemoteFile("custom_font").use { descriptor ->
                java.io.FileInputStream(descriptor.fileDescriptor).use { input ->
                    FileOutputStream(cacheFile, false).use { output -> input.copyTo(output) }
                }
            }
        }
        if (!cacheFile.isFile || cacheFile.length() <= 0L) return@runCatching null
        Typeface.createFromFile(cacheFile)
    }.onFailure {
        Log.i("Failed: Load custom WeType font from remote file")
        Log.i(it)
    }.getOrNull()

    private fun loadCustomTypefaceFromDurableCache(identity: String): Typeface? = runCatching {
        val cacheFile = customFontDurableFile(identity) ?: return@runCatching null
        if (!cacheFile.isFile || cacheFile.length() <= 0L) return@runCatching null
        Typeface.createFromFile(cacheFile)
    }.onFailure {
        Log.i("Failed: Load custom WeType font from durable host cache")
        Log.i(it)
    }.getOrNull()

    private fun loadCustomTypefaceFromProvider(identity: String): Typeface? = runCatching {
        val context = hostContext ?: return@runCatching null
        val uri = Uri.parse("content://com.kevcore.wetyper.font-provider/custom")
        val cacheFile = customFontDurableFile(identity) ?: return@runCatching null
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(cacheFile, false).use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        if (!cacheFile.isFile || cacheFile.length() <= 0L) return@runCatching null
        Typeface.createFromFile(cacheFile)
    }.onFailure {
        Log.i("Failed: Load custom WeType font from provider")
        Log.i(it)
    }.getOrNull()

    private fun customFontDurableFile(identity: String): File? {
        val context = hostContext ?: return null
        return File(
            context.filesDir,
            "wetyper_custom_font_${java.lang.Integer.toHexString(identity.hashCode())}.font"
        )
    }

    private fun customFontIdentity(path: String): String {
        val file = File(path)
        val length = runCatching { if (file.isFile) file.length() else -1L }.getOrDefault(-1L)
        val modified = runCatching { if (file.isFile) file.lastModified() else -1L }.getOrDefault(-1L)
        return "$path|${WeTypeSettings.getCustomFontNameXposed()}|$length|$modified"
    }

    private fun hasUsableCustomFontDurableCopy(identity: String): Boolean {
        val file = customFontDurableFile(identity) ?: return false
        return NpResourceLifecyclePolicy.isUsableDurableCopy(file.isFile, file.length())
    }

    private fun copyToCustomFontDurableCache(source: File, identity: String) {
        val cacheFile = customFontDurableFile(identity) ?: return
        if (source.absolutePath == cacheFile.absolutePath) return
        if (!source.isFile || source.length() <= 0L) return
        runCatching {
            cacheFile.parentFile?.mkdirs()
            val tempFile = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            java.io.FileInputStream(source).use { input ->
                FileOutputStream(tempFile, false).use { output -> input.copyTo(output) }
            }
            if (tempFile.length() > 0L) {
                if (cacheFile.exists()) cacheFile.delete()
                tempFile.renameTo(cacheFile)
            } else {
                tempFile.delete()
            }
        }.onFailure {
            Log.i("Failed: Persist custom WeType font durable host cache")
            Log.i(it)
        }
    }


    private fun getOriginalHostTypefaceOrNull(): Typeface? {
        val context = hostContext ?: currentApplicationContext()
        val apkPath = hostApkPath
            ?: context?.applicationInfo?.sourceDir
            ?: return null
        val apkFile = File(apkPath)
        val identity = "$apkPath|${apkFile.length()}|${apkFile.lastModified()}"
        hostTypeface?.let { cached ->
            if (hostTypefaceIdentity == identity) return cached
        }
        val fontFile = extractHostFontFile(apkPath) ?: return null
        val typeface = runCatching { Typeface.createFromFile(fontFile) }
            .onFailure {
                Log.i("Failed: Load original WeType font from host package")
                Log.i(it)
            }
            .getOrNull()
        if (typeface != null) {
            hostTypeface = typeface
            hostTypefaceIdentity = identity
            Log.i("Success: Load original WeType font from current host package")
        }
        return typeface
    }

    private fun extractHostFontFile(apkPath: String): File? = runCatching {
        val context = hostContext ?: currentApplicationContext() ?: return@runCatching null
        val outputDir = File(File(context.filesDir, "fonts"), "host")
        if (!outputDir.exists()) outputDir.mkdirs()
        val output = File(outputDir, "host_WE-Regular.ttf")
        ZipFile(apkPath).use { zip ->
            val directEntry = findWeTypeFontEntry(zip)
            if (directEntry != null) {
                copyZipEntryIfChanged(zip, directEntry, output)
                return@runCatching output.takeIf { it.isFile && it.length() > 0L }
            }
            val originEntry = zip.getEntry("assets/npatch/origin.apk")
            if (originEntry != null) {
                val originApk = File(outputDir, "origin_${originEntry.size}_${originEntry.crc}.apk")
                copyZipEntryIfChanged(zip, originEntry, originApk)
                ZipFile(originApk).use { originZip ->
                    val nestedEntry = findWeTypeFontEntry(originZip) ?: return@use
                    copyZipEntryIfChanged(originZip, nestedEntry, output)
                }
            }
        }
        output.setReadable(true, false)
        output.takeIf { it.isFile && it.length() > 0L }
    }.onFailure {
        Log.i("Failed: Extract original WeType font from current host package")
        Log.i(it)
    }.getOrNull()

    private fun findWeTypeFontEntry(zip: ZipFile): java.util.zip.ZipEntry? {
        val preferredNames = listOf(
            "assets/$WETYPE_FONT_ASSET",
            "assets/WE-Regular.ttf"
        )
        preferredNames.forEach { name ->
            zip.getEntry(name)?.let { return it }
        }
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            val name = entry.name.lowercase()
            if (!entry.isDirectory && name.startsWith("assets/fonts/") &&
                (name.endsWith(".ttf") || name.endsWith(".otf"))
            ) {
                return entry
            }
        }
        return null
    }

    private fun copyZipEntryIfChanged(zip: ZipFile, entry: java.util.zip.ZipEntry, output: File) {
        if (output.isFile && output.length() == entry.size) return
        output.parentFile?.mkdirs()
        zip.getInputStream(entry).use { input ->
            FileOutputStream(output, false).use { outputStream ->
                input.copyTo(outputStream)
            }
        }
    }

    private fun getReferenceModuleAssetTypeface(): Typeface {
        val moduleApkPath = currentModulePathOrNull()
        val currentStamp = moduleStamp(moduleApkPath)
        if (moduleResourceStamp != null && moduleResourceStamp != currentStamp) {
            invalidateModuleResources()
        }
        moduleTypeface?.let { return it }
        return Typeface.createFromAsset(
            getModuleAssetManager(),
            MODULE_WETYPE_FONT_ASSET
        ).also {
            moduleTypeface = it
            Log.i("Success: Load reference Typeface from module AssetManager asset=$MODULE_WETYPE_FONT_ASSET")
        }
    }

    private fun getModuleTypeface(): Typeface {
        val moduleApkPath = currentModulePathOrNull()
        val currentStamp = moduleStamp(moduleApkPath)
        if (moduleResourceStamp != null && moduleResourceStamp != currentStamp) {
            invalidateModuleResources()
        }
        moduleTypeface?.let { return it }
        val typeface = runCatching {
            // 仅作为自定义字体异常时的备用加载路径；默认状态优先使用当前被 hook 包体原字体。
            // 先解压成普通文件再加载，避免部分系统/宿主 AssetManager 读取模块资产不稳定。
            Typeface.createFromFile(extractModuleFontFile())
        }.getOrElse { fileError ->
            Log.i("Fallback: load WeType font from module asset")
            Log.i(fileError)
            Typeface.createFromAsset(getModuleAssetManager(), MODULE_WETYPE_FONT_ASSET)
        }
        moduleTypeface = typeface
        return typeface
    }

    private fun extractModuleFontFile(): File {
        val context = currentApplicationContext()
            ?: error("Application context is unavailable for font extraction")
        val outputDir = File(File(context.filesDir, "fonts"), "module")
        if (!outputDir.exists()) outputDir.mkdirs()
        val moduleApkPath = currentModulePathOrNull()
            ?: error("Module apk path is unavailable for font extraction")
        val output = File(
            outputDir,
            "${java.lang.Integer.toHexString("$moduleApkPath|${moduleStamp(moduleApkPath)}".hashCode())}_WE-Regular.ttf"
        )

        ZipFile(moduleApkPath).use { zip ->
            val entry = zip.getEntry("assets/$MODULE_WETYPE_FONT_ASSET")
                ?: error("Module font asset missing: $MODULE_WETYPE_FONT_ASSET")
            if (!output.isFile || output.length() != entry.size) {
                zip.getInputStream(entry).use { input ->
                    FileOutputStream(output, false).use { outputStream ->
                        input.copyTo(outputStream)
                    }
                }
            }
        }
        output.setReadable(true, false)
        return output
    }

    fun invalidateModuleResources() {
        moduleAssetManager = null
        moduleResources = null
        moduleTypeface = null
        moduleResourceStamp = null
        Log.i("Diagnostic: Invalidated module AssetManager/resources/typeface cache")
    }

    private fun moduleStamp(path: String?): String {
        if (path.isNullOrBlank()) return "unavailable"
        val file = File(path)
        return if (file.isFile) "${file.length()}:${file.lastModified()}" else "missing"
    }

    private fun currentModulePathOrNull(): String? =
        ModuleRuntime.resolveModuleApkPath()
            ?: if (::modulePath.isInitialized && modulePath.isNotBlank()) modulePath else null

    private fun currentApplicationContext(): Context? = runCatching {
        Class.forName("android.app.ActivityThread")
            .getMethod("currentApplication")
            .invoke(null) as? Context
    }.getOrNull()

    private fun hookSIsImeSupport(clazz: Class<*>) {
        runCatching {
            clazz.putStaticObject("sIsImeSupport", 1)
            Log.i("Success:Hook field sIsImeSupport")
        }.onFailure {
            Log.i("Failed:Hook field sIsImeSupport")
            Log.i(it)
        }
    }

    private fun hookIsXiaoAiEnable(clazz: Class<*>) {
        val token = classHookToken("isXiaoAiEnable", clazz)
        if (!installedHookTokens.add(token)) return

        runCatching {
            clazz.getMethod("isXiaoAiEnable").hookReturnConstant(false)
        }.onFailure {
            installedHookTokens.remove(token)
            logOptionalHookFailure("isXiaoAiEnable", clazz.name, it)
        }
    }

    private fun setPhraseBgColor(clazz: Class<*>, forceTransparent: Boolean) {
        val token = classHookToken("phraseBgColor:${forceTransparent}", clazz)
        if (!installedHookTokens.add(token)) return

        runCatching {
            val setNavigationBarColorMethod = findMethod("com.android.internal.policy.PhoneWindow") {
                name == "setNavigationBarColor" && parameterTypes.sameAs(Int::class.java)
            }
            setNavigationBarColorMethod.hookBefore { param ->
                if (forceTransparent) {
                    val requestedColor = param.args[0] as? Int
                    bottomViewSourceColor = requestedColor
                    if (isVisibleColor(requestedColor)) navBarColor = requestedColor
                    param.args[0] = Color.TRANSPARENT
                }
            }
            setNavigationBarColorMethod.hookAfter { param ->
                if (forceTransparent) {
                    customizeBottomViewColor(clazz, true)
                    return@hookAfter
                }
                if (param.args[0] == 0) return@hookAfter

                navBarColor = param.args[0] as Int
                customizeBottomViewColor(clazz, false)
            }

            clazz.findMethod { name == "customizeBottomViewColor" }.hookBefore { param ->
                if (!forceTransparent) return@hookBefore
                if (param.args.size > 1 && param.args[1] is Int) {
                    param.args[1] = Color.TRANSPARENT
                }
            }

            clazz.findMethod { name == "addMiuiBottomView" }.hookAfter {
                customizeBottomViewColor(clazz, forceTransparent)
            }
        }.onFailure {
            installedHookTokens.remove(token)
            Log.i("Failed to set the color of the MiuiBottomView")
            Log.i(it)
        }
    }

    private fun customizeBottomViewColor(clazz: Class<*>, forceTransparent: Boolean) {
        if (forceTransparent) {
            val contentColor = resolveTransparentBottomViewContentColor()
            clazz.invokeStaticMethodAuto(
                "customizeBottomViewColor",
                true,
                Color.TRANSPARENT,
                contentColor,
                withAlpha(contentColor, 0x66)
            )
            return
        }

        navBarColor?.let { colorValue ->
            val invertedColor = -0x1 - colorValue
            clazz.invokeStaticMethodAuto(
                "customizeBottomViewColor",
                true,
                colorValue,
                invertedColor or -0x1000000,
                invertedColor or 0x66000000
            )
        }
    }

    private fun resolveTransparentBottomViewContentColor(): Int {
        return resolveSystemBottomBarContentColor(currentMiuiBottomSampleRoot())
    }

    private fun currentMiuiBottomSampleRoot(): View? {
        for (frameViews in miuiBottomFrameViews.values) {
            val rootView = frameViews.second.get()
            if (rootView?.isShown == true) return rootView
            val bottomArea = frameViews.third.get()
            if (bottomArea?.isShown == true) return bottomArea
        }
        return null
    }

    private fun withAlpha(color: Int, alpha: Int): Int = Color.argb(
        alpha.coerceIn(0, 255),
        Color.red(color),
        Color.green(color),
        Color.blue(color)
    )

    private fun hookDeleteNotSupportIme(className: String, classLoader: ClassLoader) {
        val token = "$className@${System.identityHashCode(classLoader)}:deleteNotSupportIme"
        if (!installedHookTokens.add(token)) return

        runCatching {
            findMethod(className, classLoader) { name == "deleteNotSupportIme" }
                .hookReturnConstant(null)
        }.onFailure {
            installedHookTokens.remove(token)
            logOptionalHookFailure("deleteNotSupportIme", className, it)
        }
    }

    private fun logOptionalHookFailure(hookName: String, ownerName: String, throwable: Throwable) {
        if (throwable is ClassNotFoundException || throwable is NoSuchMethodException) {
            Log.i("Skip: optional hook $hookName unavailable in $ownerName: ${throwable.message}")
            return
        }
        Log.i("Failed:Hook method $hookName")
        Log.i(throwable)
    }

    private fun startPermissionHook() {
        runCatching {
            findMethod("com.android.server.inputmethod.InputMethodManagerServiceImpl") {
                name == "isCallingBetweenCustomIME"
            }.hookAfter { param ->
                if (param.result == true) return@hookAfter
                val context = param.args[0] as? Context ?: return@hookAfter
                val uid = param.args[1] as? Int ?: return@hookAfter
                val currentInputMethodPackageName = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.DEFAULT_INPUT_METHOD
                )?.substringBefore('/') ?: return@hookAfter
                val packagesForUid = context.packageManager.getPackagesForUid(uid) ?: return@hookAfter
                if (packagesForUid.contains(currentInputMethodPackageName)) {
                    param.result = true
                }
            }
        }.onFailure {
            Log.i("Failed: Hook method isCallingBetweenCustomIME")
            Log.i(it)
        }
    }

    /** Allows the active input method to pass MIUI Phrase's clipboard caller check. */
    private fun startPackageValidationHook(sourceDir: String?, classLoader: ClassLoader) {
        if (sourceDir.isNullOrBlank()) {
            Log.i("Failed: Hook package validation because sourceDir is unavailable")
            return
        }
        val token = "miuiPhrase:packageValidation@${System.identityHashCode(classLoader)}"
        if (!installedHookTokens.add(token)) return

        runCatching {
            System.loadLibrary("dexkit")
            DexKitBridge.create(sourceDir).use { bridge ->
                val validationMethod = bridge.findMethod {
                    matcher {
                        declaredClass = MIUI_INPUT_PROVIDER
                        returnType = "boolean"
                        usingStrings(
                            "InputProvider",
                            "Invalid caller UID: ",
                            "No package name for UID: ",
                            "Package validation failed: ",
                            "Unexpected error during package validation"
                        )
                    }
                }.singleOrNull()?.getMethodInstance(classLoader) ?: run {
                    Log.e("Failed: Locate package validation method in $MIUI_INPUT_PROVIDER")
                    return@use
                }

                validationMethod.hookBefore { param ->
                    runCatching {
                        val provider = param.thisObject ?: return@runCatching
                        val context = provider.invokeMethodAs<Context>("getContext")
                            ?: return@runCatching
                        val currentInputMethodPackageName = Settings.Secure.getString(
                            context.contentResolver,
                            Settings.Secure.DEFAULT_INPUT_METHOD
                        )?.substringBefore('/') ?: return@runCatching
                        val packagesForUid = context.packageManager
                            .getPackagesForUid(Binder.getCallingUid()) ?: return@runCatching
                        if (packagesForUid.contains(currentInputMethodPackageName)) {
                            param.result = true
                        }
                    }.onFailure {
                        Log.i("Failed: Validate calling package for clipboard access")
                        Log.i(it)
                    }
                }
                Log.i("Success: Hook MIUI Phrase package validation")
            }
        }.onFailure {
            installedHookTokens.remove(token)
            Log.e("Failed: Hook MIUI Phrase package validation")
            Log.i(it)
        }
    }

    private fun classHookToken(hookName: String, clazz: Class<*>): String =
        "${clazz.name}@${System.identityHashCode(clazz.classLoader)}:$hookName"
}
