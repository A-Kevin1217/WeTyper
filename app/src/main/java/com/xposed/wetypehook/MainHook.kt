package com.xposed.wetypehook
import android.app.Activity
import android.content.Context
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import com.xposed.wetypehook.wetype.hook.WeTypeResourceHooks
import com.xposed.wetypehook.wetype.hook.WeTypeUpdateHooks
import com.xposed.wetypehook.wetype.hook.WeTypeWindowHooks
import com.xposed.wetypehook.wetype.settings.WeTypeSettings
import com.xposed.wetypehook.xposed.HookEnvironment
import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.findMethod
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
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.IXposedHookZygoteInit
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.io.File
import java.io.FileOutputStream
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipFile

private const val TAG = "miuiime"
private const val WETYPE_PACKAGE = "com.tencent.wetype"
private const val INPUT_METHOD_BOTTOM_MANAGER = "com.miui.inputmethod.InputMethodBottomManager"
private const val WETYPE_ABOUT_ACTIVITY = "com.tencent.wetype.plugin.hld.ui.ImeAboutActivity"
private const val WETYPE_ABOUT_LOGO_TAG_KEY = 0x4D495549
private const val WETYPE_ABOUT_LOGO_LAST_CLICK_TAG_KEY = 0x4D49554A
private const val WETYPE_ABOUT_LOGO_DOUBLE_CLICK_MS = 450L
private const val WETYPE_FONT_ASSET = "fonts/WE-Regular.ttf"
private const val MODULE_WETYPE_FONT_ASSET = "WE-Regular.ttf"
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

class MainHook : IXposedHookLoadPackage, IXposedHookZygoteInit {
    private val miuiImeList = setOf(
        "com.iflytek.inputmethod.miui",
        "com.sohu.inputmethod.sogou.xiaomi",
        "com.baidu.input_mi",
        "com.miui.catcherpatch",
        "com.xiaomi.type"
    )
    private val installedHookTokens = ConcurrentHashMap.newKeySet<String>()
    private var navBarColor: Int? = null
    private var bottomViewSourceColor: Int? = null
    private lateinit var modulePath: String
    private var moduleAssetManager: AssetManager? = null
    private var moduleResources: Resources? = null
    private var moduleTypeface: Typeface? = null
    private var customTypeface: Typeface? = null
    private var customTypefacePath: String? = null
    private var hostTypeface: Typeface? = null
    private var hostTypefaceIdentity: String? = null
    private var hostApkPath: String? = null
    @Volatile
    private var hostContext: Context? = null
    private var assetManagerAddAssetPathMethod: Method? = null
    private var viewListenerInfoField: Field? = null
    private var onClickListenerField: Field? = null

    override fun initZygote(startupParam: IXposedHookZygoteInit.StartupParam) {
        modulePath = startupParam.modulePath
        ModuleRuntime.updateModuleApkPath(startupParam.modulePath)
    }

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        HookEnvironment.init(lpparam.classLoader, TAG)

        val isMiuiImeSupport = PropertyUtils["ro.miui.support_miui_ime_bottom", "0"] == "1"

        if (lpparam.packageName == "android") {
            if (isMiuiImeSupport) {
                startPermissionHook()
            }
        } else {
            startHook(lpparam, isMiuiImeSupport)
        }
    }

    private fun startHook(lpparam: XC_LoadPackage.LoadPackageParam, isMiuiImeSupport: Boolean) {
        val packageName = lpparam.packageName
        val isWeType = packageName == WETYPE_PACKAGE

        if (isWeType) {
            installWeTypeHooks(lpparam, packageName)
            // v101 A/B: the reference module does not enter WeTyper through this module's
            // generic MIUI bottom-bar/module-manager path. Keep WeType isolated from it so
            // floating-keyboard switching cannot trigger those framework hooks.
            return
        }

        if (!isMiuiImeSupport) return

        Log.i("miuiime is supported")

        val isNonCustomize = packageName !in miuiImeList
        if (isNonCustomize) {
            installBaseImeHooks(isWeType)
        }

        hookDeleteNotSupportIme(
            "android.inputmethodservice.InputMethodServiceInjector\$MiuiSwitchInputMethodListener",
            lpparam.classLoader
        )

        hookInputMethodModuleManager(isNonCustomize)

        Log.i("Hook MIUI IME Done!")
    }

    private fun installWeTypeHooks(
        lpparam: XC_LoadPackage.LoadPackageParam,
        sourcePackage: String
    ) {
        // v112: restore the complete settings-driven MainHook feature set while HookEntry
        // continues to skip the legacy keyboard/touch/haptic/swipe hook chain.
        rememberHostApkPath(lpparam.appInfo?.sourceDir)
        hookActivationHeartbeat(sourcePackage)
        WeTypeSettings.configureStorage(sourcePackage)
        WeTypeSettings.initXposed()
        hookWeTypeFont()
        WeTypeResourceHooks.hookZeroResourceIdColorFallback()
        WeTypeResourceHooks.hookFailedAsyncKeyboardPreloadFastFail()
        hookWeTypeTransparentColors()
        hookWeTypeXmlDrawables()
        hookWeTypeSelfDrawKeyColors()
        hookWeTypeKeyboardKeyCorner()
        hookWeTypeFloatingKeyPopupCorner()
        hookWeTypeCandidateSpecialTextColor()
        hookWeTypeCandidateBackgroundAlpha()
        hookWeTypeCandidateBackgroundLeftMargin()
        hookWeTypeCandidateBackgroundCorner()
        hookWeTypeCandidatePinyinLeftMargin()
        hookWeTypeSettingKeyboardOpaqueBackground()
        hookWeTypeWindowBlur()
        hookWeTypeWindowCorner()
        hookWeTypeDisableHotUpdate()
        hookWeTypeOfflineVoiceDownloadGate()
        hookWeTypeIntentEntry()
        hookWeTypeAboutLogoEntry()
        WeTypeResourceHooks.hookKeyboardLogo()
        WeTypeResourceHooks.hookToolbarIconBackground()
        Log.i(
            "Diagnostic: WeTyper v112 complete source features with legacy hooks disabled " +
                "package=$sourcePackage process=${lpparam.processName}"
        )
    }

    private fun installBaseImeHooks(forceTransparentBottomView: Boolean) {
        val injectorClass = loadClassOrNull("android.inputmethodservice.InputMethodServiceInjector")
            ?: loadClassOrNull("android.inputmethodservice.InputMethodServiceStubImpl")
        injectorClass?.let { clazz ->
            hookSIsImeSupport(clazz)
            hookIsXiaoAiEnable(clazz)
            setPhraseBgColor(clazz, forceTransparentBottomView)
        } ?: Log.e("Failed:Class not found: InputMethodServiceInjector")
    }

    private fun hookInputMethodModuleManager(isNonCustomize: Boolean) {
        runCatching {
            findMethod("android.inputmethodservice.InputMethodModuleManager") {
                name == "loadDex" && parameterTypes.sameAs(ClassLoader::class.java, String::class.java)
            }.hookBefore { param ->
                runCatching {
                    val targetClassLoader = param.args[0] as? ClassLoader ?: return@runCatching
                    val dexPath = param.args[1] as? String ?: return@runCatching
                    if (targetClassLoader !is BaseDexClassLoader) return@runCatching

                    if (!isBottomManagerLoaded(targetClassLoader)) {
                        targetClassLoader.invokeMethodAs<Any?>("addDexPath", dexPath)
                    }
                    installBottomManagerHooks(targetClassLoader, isNonCustomize)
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

    private fun installBottomManagerHooks(classLoader: ClassLoader, isNonCustomize: Boolean) {
        hookDeleteNotSupportIme(
            "$INPUT_METHOD_BOTTOM_MANAGER\$MiuiSwitchInputMethodListener",
            classLoader
        )
        val bottomManagerClass = loadClassOrNull(INPUT_METHOD_BOTTOM_MANAGER, classLoader) ?: run {
            Log.e("Failed:Class not found: $INPUT_METHOD_BOTTOM_MANAGER")
            return
        }

        if (isNonCustomize) {
            hookSIsImeSupport(bottomManagerClass)
            hookIsXiaoAiEnable(bottomManagerClass)
        }
        hookSupportImeList(bottomManagerClass)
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

    private fun hookActivationHeartbeat(sourcePackage: String) {
        findMethod("android.app.Application") {
            name == "attach" && parameterTypes.sameAs(Context::class.java)
        }.hookAfter { param ->
            val context = param.args[0] as? Context ?: return@hookAfter
            rememberHostContext(context)
            WeTypeSettings.configureHostOriginalDefaults(context)
            WeTypeSettings.ensureHostSnapshot(context)
            notifyActivationHeartbeat(context, sourcePackage)
        }

        findMethod("android.inputmethodservice.InputMethodService") {
            name == "onStartInputView" && parameterTypes.size == 2
        }.hookAfter { param ->
            val service = param.thisObject as? InputMethodService ?: return@hookAfter
            if (service.packageName != sourcePackage) return@hookAfter
            rememberHostContext(service)
            WeTypeSettings.configureHostOriginalDefaults(service)
            WeTypeSettings.ensureHostSnapshot(service)
            notifyActivationHeartbeat(service, sourcePackage)
        }
    }

    private fun rememberHostContext(context: Context) {
        val appContext = context.applicationContext ?: context
        hostContext = appContext
        rememberHostApkPath(runCatching { appContext.applicationInfo.sourceDir }.getOrNull())
    }

    private fun rememberHostApkPath(path: String?) {
        if (path.isNullOrBlank() || hostApkPath == path) return
        hostApkPath = path
        hostTypeface = null
        hostTypefaceIdentity = null
    }

    private fun notifyActivationHeartbeat(context: Context, sourcePackage: String) {
        ModuleActivationTracker.notifyActivationFromHook(
            context = context,
            sourcePackage = sourcePackage,
            sourceProcess = runCatching {
                context.applicationInfo.processName ?: context.packageName
            }.getOrNull()
        )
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
            }
        )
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

    private fun hookWeTypeSettingKeyboardOpaqueBackground() {
        WeTypeResourceHooks.hookSettingKeyboardOpaqueBackground()
    }

    private fun hookWeTypeWindowCorner() {
        WeTypeWindowHooks.hookWindowCorner()
    }

    private fun hookWeTypeDisableHotUpdate() {
        WeTypeUpdateHooks.hookDisableHotUpdate()
    }

    private fun hookWeTypeOfflineVoiceDownloadGate() {
        WeTypeUpdateHooks.hookOfflineVoiceDownloadGate()
    }

    private fun hookWeTypeWindowBlur() {
        WeTypeWindowHooks.hookWindowBlur()
        WeTypeWindowHooks.hookFloatKeyboardBlur()
    }

    private fun hookWeTypeIntentEntry() {
        Log.i("Skip: embedded WeType settings intent entry is disabled in WeTyper")
    }

    private fun hookWeTypeAboutLogoEntry() {
        val token = "$WETYPE_ABOUT_ACTIVITY:logoEntry"
        if (!installedHookTokens.add(token)) return
        runCatching {
            runCatching {
                findMethod(WETYPE_ABOUT_ACTIVITY) {
                    name == "onCreate" && parameterTypes.sameAs(Bundle::class.java)
                }.hookAfter { param ->
                    val activity = param.thisObject as? Activity ?: return@hookAfter
                    bindWeTypeAboutLogoClickWhenReady(activity)
                }
            }
            findMethod(WETYPE_ABOUT_ACTIVITY) {
                name == "onResume" && parameterTypes.isEmpty()
            }.hookAfter { param ->
                val activity = param.thisObject as? Activity ?: return@hookAfter
                bindWeTypeAboutLogoClickWhenReady(activity)
            }
            Log.i("Success: Hook WeType about logo entry")
        }.onFailure {
            installedHookTokens.remove(token)
            Log.e("Failed: Hook WeType about logo entry")
            Log.i(it)
        }
    }

    private fun bindWeTypeAboutLogoClickWhenReady(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        activity.window?.decorView?.post {
            if (!activity.isFinishing && !activity.isDestroyed) {
                hookWeTypeAboutLogoClick(activity)
            }
        }
    }

    private fun hookWeTypeAboutLogoClick(activity: Activity) {
        runCatching {
            if (activity.isFinishing || activity.isDestroyed) return
            val decorView = activity.window?.decorView ?: return
            val logoView = findFirstViewByClassName(decorView, "com.tencent.wetype.plugin.hld.view.ImeRadiusImageView") ?: return
            if (logoView.getTag(WETYPE_ABOUT_LOGO_TAG_KEY) == true) return

            logoView.isClickable = true
            logoView.setTag(WETYPE_ABOUT_LOGO_TAG_KEY, true)
            logoView.setOnClickListener { view ->
                val now = android.os.SystemClock.uptimeMillis()
                val lastClick = view.getTag(WETYPE_ABOUT_LOGO_LAST_CLICK_TAG_KEY) as? Long ?: 0L
                view.setTag(WETYPE_ABOUT_LOGO_LAST_CLICK_TAG_KEY, now)
                if (now - lastClick > WETYPE_ABOUT_LOGO_DOUBLE_CLICK_MS) return@setOnClickListener
                view.setTag(WETYPE_ABOUT_LOGO_LAST_CLICK_TAG_KEY, 0L)
                runCatching {
                    WeTypeHostLauncher.tryShow(activity)
                }
            }
        }.onFailure {
            Log.e("Failed:Attach WeType about logo click hook")
            Log.i(it)
        }
    }

    private fun findFirstViewByClassName(view: View?, className: String): View? {
        if (view == null) return null
        if (view.javaClass.name == className) return view
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstViewByClassName(view.getChildAt(i), className)
                if (found != null) return found
            }
        }
        return null
    }

    private fun resolveOnClickListener(view: View): View.OnClickListener? {
        return runCatching {
            val listenerInfoField = viewListenerInfoField ?: View::class.java.getDeclaredField("mListenerInfo").apply {
                isAccessible = true
            }.also { viewListenerInfoField = it }
            val listenerInfo = listenerInfoField.get(view) ?: return null
            val clickListenerField = onClickListenerField ?: listenerInfo.javaClass.getDeclaredField("mOnClickListener").apply {
                isAccessible = true
            }.also { onClickListenerField = it }
            clickListenerField.get(listenerInfo) as? View.OnClickListener
        }.getOrNull()
    }

    private fun getModuleAssetManager(): AssetManager {
        moduleAssetManager?.let { return it }
        val resolvedModulePath = ModuleRuntime.resolveModuleApkPath()
            ?: modulePath.takeIf { ::modulePath.isInitialized }
            ?: error("Module apk path is unavailable")
        val assetManager = AssetManager::class.java.getDeclaredConstructor().newInstance()
        val addAssetPath = assetManagerAddAssetPathMethod ?: AssetManager::class.java.getMethod(
            "addAssetPath",
            String::class.java
        ).also { assetManagerAddAssetPathMethod = it }
        check(addAssetPath.invoke(assetManager, resolvedModulePath) as Int != 0) {
            "Failed to add module asset path: $resolvedModulePath"
        }
        moduleAssetManager = assetManager
        return assetManager
    }

    private fun getModuleResources(baseResources: Resources): Resources {
        moduleResources?.let { return it }
        return Resources(
            getModuleAssetManager(),
            baseResources.displayMetrics,
            baseResources.configuration
        ).also { moduleResources = it }
    }

    private fun getCustomTypefaceOrNull(): Typeface? {
        val path = WeTypeSettings.getCustomFontPathXposed().takeIf { it.isNotBlank() } ?: return null
        val identity = "$path|${WeTypeSettings.getCustomFontNameXposed()}"
        customTypeface?.let { cached ->
            if (customTypefacePath == identity) return cached
        }
        val typeface = loadCustomTypefaceDirect(path) ?: loadCustomTypefaceFromProvider(identity)
        if (typeface != null) {
            customTypeface = typeface
            customTypefacePath = identity
            Log.i("Success: Load custom WeType font ${WeTypeSettings.getCustomFontNameXposed()}")
        }
        return typeface
    }

    private fun loadCustomTypefaceDirect(path: String): Typeface? = runCatching {
        val file = File(path)
        if (!file.isFile || !file.canRead()) return@runCatching null
        Typeface.createFromFile(file)
    }.onFailure {
        Log.i("Failed: Load custom WeType font directly")
        Log.i(it)
    }.getOrNull()

    private fun loadCustomTypefaceFromProvider(identity: String): Typeface? = runCatching {
        val context = hostContext ?: return@runCatching null
        val uri = Uri.parse("content://com.kevcore.wetyper.font-provider/custom")
        val cacheFile = File(
            context.cacheDir,
            "wetyper_custom_font_${java.lang.Integer.toHexString(identity.hashCode())}.font"
        )
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(cacheFile, false).use { output -> input.copyTo(output) }
        } ?: return@runCatching null
        if (!cacheFile.isFile || cacheFile.length() <= 0L) return@runCatching null
        Typeface.createFromFile(cacheFile)
    }.onFailure {
        Log.i("Failed: Load custom WeType font from provider")
        Log.i(it)
    }.getOrNull()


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
        val outputDir = File(context.cacheDir, "wetyper_host_fonts")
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
        output.takeIf { it.isFile && it.length() > 0L }
    }.onFailure {
        Log.i("Failed: Extract original WeType font from current host package")
        Log.i(it)
    }.getOrNull()

    private fun findWeTypeFontEntry(zip: ZipFile): java.util.zip.ZipEntry? {
        val preferredNames = listOf(
            "assets/$WETYPE_FONT_ASSET",
            "assets/$MODULE_WETYPE_FONT_ASSET",
            "assets/fonts/$MODULE_WETYPE_FONT_ASSET"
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
        val outputDir = File(context.cacheDir, "wetyper_fonts")
        if (!outputDir.exists()) outputDir.mkdirs()
        val output = File(outputDir, MODULE_WETYPE_FONT_ASSET)
        val moduleApkPath = ModuleRuntime.resolveModuleApkPath()
            ?: modulePath.takeIf { ::modulePath.isInitialized }
            ?: error("Module apk path is unavailable for font extraction")

        ZipFile(moduleApkPath).use { zip ->
            val entry = zip.getEntry("assets/$MODULE_WETYPE_FONT_ASSET")
                ?: zip.getEntry("assets/fonts/$MODULE_WETYPE_FONT_ASSET")
                ?: error("Module font asset missing: $MODULE_WETYPE_FONT_ASSET")
            if (!output.isFile || output.length() != entry.size) {
                zip.getInputStream(entry).use { input ->
                    FileOutputStream(output, false).use { outputStream ->
                        input.copyTo(outputStream)
                    }
                }
            }
        }
        return output
    }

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
                    bottomViewSourceColor = param.args[0] as? Int
                    param.args[0] = Color.TRANSPARENT
                }
            }
            setNavigationBarColorMethod.hookAfter { param ->
                if (forceTransparent) {
                    navBarColor = Color.TRANSPARENT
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
        val isDarkMode =
            Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        return if (isDarkMode) TRANSPARENT_BOTTOM_VIEW_DARK_CONTENT else TRANSPARENT_BOTTOM_VIEW_LIGHT_CONTENT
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

    private fun classHookToken(hookName: String, clazz: Class<*>): String =
        "${clazz.name}@${System.identityHashCode(clazz.classLoader)}:$hookName"
}
