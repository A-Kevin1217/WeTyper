package com.xposed.wetypehook.wetype.hook

import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.hookReturnConstant
import com.xposed.wetypehook.xposed.loadClassOrNull

private const val RFIX_CLASS = "com.tencent.rfix.lib.RFix"
private const val RFIX_PARAMS_CLASS = "com.tencent.rfix.lib.RFixParams"
private const val RFIX_INITIALIZER_CLASS = "com.tencent.rfix.lib.RFixInitializer"
private const val TINKER_PATCH_SERVICE_CLASS = "com.tencent.tinker.lib.service.TinkerPatchService"
private const val SETTING_UTIL_CLASS =
    "com.tencent.wetype.plugin.hld.utils.i1"
private const val OFFLINE_VOICE_UTIL_CLASS =
    "com.tencent.wetype.plugin.hld.rescenter.offlineVoice.b"
private const val SIGNATURE_UTIL_CLASS =
    "com.tencent.wetype.plugin.hld.utils.C2593z0"
private const val SHIPLY_UPGRADE_CLASS =
    "com.tencent.wetype.plugin.hld.upgrade.shiply.n"
private const val LEGACY_UPGRADE_CLASS =
    "com.tencent.wetype.plugin.hld.upgrade.f"

private val HOST_UPGRADE_TIP_KEYS = setOf(
    "shiply_app_upgrade_keyboard_logo_tip",
    "shiply_app_upgrade_keyboard_setting_upgrade_tip",
    "shiply_app_upgrade_about_tip",
    "upgrade_has_upgrade",
    "upgrade_new_tip_logo",
    "upgrade_keyboard_setting_upgrade",
    "upgrade_app_about",
    "kv_key_need_pre_download"
)

internal object WeTypeUpdateHooks {

    fun hookDisableHotUpdate() {
        hookHostUpgradePreferenceGate()
        hookRFixInitialization()
        hookRFixRequestConfig()
        hookTinkerPatchService()
        hookLatestSignatureCompatibility()
        hookLatestUpgradeCheck()
        hookLatestUpgradeState()
        hookLegacyUpgradeState()
    }

    private fun hookRFixInitialization() {
        runCatching {
            val paramsClass = loadClassOrNull(RFIX_PARAMS_CLASS)
                ?: error("RFixParams class not found")
            paramsClass.declaredMethods
                .filter { method ->
                    method.name == "setAutoRequestEnable" &&
                        method.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType))
                }
                .forEach { method ->
                    method.hookBefore { param -> param.args[0] = false }
                }

            val initializerClass = loadClassOrNull(RFIX_INITIALIZER_CLASS)
                ?: error("RFixInitializer class not found")
            initializerClass.declaredMethods
                .filter { method -> method.name == "initialize" }
                .forEach { method ->
                    method.hookBefore { param ->
                        val params = param.args.firstOrNull { paramsClass.isInstance(it) }
                            ?: return@hookBefore
                        runCatching {
                            paramsClass.getMethod(
                                "setAutoRequestEnable",
                                Boolean::class.javaPrimitiveType
                            ).invoke(params, false)
                        }
                    }
                }
            Log.i("Success: Disabled RFix auto request during initialization")
        }.onFailure {
            Log.i("Failed: Disable RFix initialization request")
            Log.i(it)
        }
    }

    fun hookOfflineVoiceDownloadGate() {
        runCatching {
            val utilClass = loadClassOrNull(OFFLINE_VOICE_UTIL_CLASS)
                ?: error("Offline voice util class not found")
            utilClass.getMethod("g").hookReturnConstant(true)
            utilClass.getMethod("h").hookReturnConstant(true)
            Log.i("Success: Hook offline voice download gate")
        }.onFailure {
            Log.i("Failed: Hook offline voice download gate")
            Log.i(it)
        }
    }

    private fun hookLatestSignatureCompatibility() {
        runCatching {
            val signatureClass = loadClassOrNull(SIGNATURE_UTIL_CLASS)
                ?: run {
                    Log.i("Skip: Latest WeType SignatureUtils class absent")
                    return
                }
            val methods = signatureClass.declaredMethods.filter { method ->
                method.parameterTypes.size == 2 &&
                    method.parameterTypes.all { type ->
                        type.isArray && type.componentType == android.content.pm.Signature::class.java
                    } &&
                    method.returnType == Boolean::class.javaPrimitiveType
            }
            check(methods.size == 1) { "Latest signature comparator is ambiguous: ${methods.size}" }
            methods.single().hookReturnConstant(true)
            Log.i("Success: Hook latest WeType isSignaturesSame comparator always=true")
        }.onFailure {
            Log.i("Failed: Hook latest WeType isSignaturesSame comparator")
            Log.i(it)
        }
    }

    private fun hookLatestUpgradeCheck() {
        runCatching {
            val upgradeClass = loadClassOrNull(SHIPLY_UPGRADE_CLASS)
                ?: error("Latest Shiply upgrade class not found")
            val methods = upgradeClass.declaredMethods.filter { method ->
                method.name == "q" &&
                    method.parameterTypes.size == 2 &&
                    method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                    method.parameterTypes[1].name == "$SHIPLY_UPGRADE_CLASS\$a" &&
                    method.returnType == Void.TYPE
            }
            check(methods.size == 1) { "Latest checkUpgrade entry is ambiguous: ${methods.size}" }
            methods.single().hookReturnConstant(null)
            Log.i("Success: Block latest WeType checkUpgrade entry")
        }.onFailure {
            Log.i("Failed: Block latest WeType checkUpgrade entry")
            Log.i(it)
        }
    }

    private fun hookHostUpgradePreferenceGate() {
        // com.tencent.wetype.plugin.hld.utils.i1 initializes host MMKV from its class initializer.
        // Under NPatch embedded loading this can run before the host Application context exists,
        // crashing RFix/Tinker inline-fence creation. RFix and upgrade-state hooks below are enough
        // to block hot-update behavior without touching this early settings utility.
        Log.i("Skip: Host upgrade tip preference gate uses early MMKV; rely on RFix/update state hooks")
    }

    private fun hookLatestUpgradeState() {
        runCatching {
            val upgradeClass = loadClassOrNull(SHIPLY_UPGRADE_CLASS)
                ?: error("Latest Shiply upgrade class not found")
            upgradeClass.declaredMethods
                .filter { method ->
                    method.name in setOf("B", "C", "x", "Q", "R", "S") &&
                        method.parameterTypes.isEmpty() &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookReturnConstant(false)
                }
            upgradeClass.declaredMethods
                .filter { method ->
                    method.name in setOf("i0", "j0", "h0", "l0") &&
                        method.parameterTypes.size == 1 &&
                        method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                        method.returnType == Void.TYPE
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookBefore { param -> param.args[0] = false }
                }
            Log.i("Success: Hook latest WeType upgrade state and tip writers")
        }.onFailure {
            Log.i("Failed: Hook latest WeType upgrade state and tip writers")
            Log.i(it)
        }
    }

    private fun hookLegacyUpgradeState() {
        runCatching {
            val upgradeClass = loadClassOrNull(LEGACY_UPGRADE_CLASS)
                ?: run {
                    Log.i("Skip: Legacy WeType upgrade class absent")
                    return
                }
            upgradeClass.declaredMethods
                .filter { method ->
                    method.name in setOf("s", "z") &&
                        method.parameterTypes.isEmpty() &&
                        method.returnType == Boolean::class.javaPrimitiveType
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookReturnConstant(false)
                }
            upgradeClass.declaredMethods
                .filter { method ->
                    (method.name == "A" && method.parameterTypes.isEmpty() && method.returnType == Void.TYPE) ||
                        (method.name == "H" &&
                            method.parameterTypes.size == 1 &&
                            method.parameterTypes[0] == Boolean::class.javaPrimitiveType &&
                            method.returnType == Void.TYPE)
                }
                .forEach { method ->
                    method.isAccessible = true
                    method.hookReturnConstant(null)
                }
            Log.i("Success: Hook legacy WeType upgrade state and download entries")
        }.onFailure {
            Log.i("Failed: Hook legacy WeType upgrade state and download entries")
            Log.i(it)
        }
    }

    private fun hookRFixRequestConfig() {
        runCatching {
            val rfixClass = loadClassOrNull(RFIX_CLASS)
                ?: error("RFix class not found")

            val requestConfigMethod = rfixClass.getMethod("requestConfig")
            requestConfigMethod.hookBefore { param ->
                param.result = null
                Log.i("Success: Blocked RFix.requestConfig")
            }
            Log.i("Success: Hook RFix.requestConfig")
        }.onFailure {
            Log.i("Failed: Hook RFix.requestConfig")
            Log.i(it)
        }
    }

    private fun hookTinkerPatchService() {
        runCatching {
            val serviceClass = loadClassOrNull(TINKER_PATCH_SERVICE_CLASS)
                ?: error("TinkerPatchService class not found")

            serviceClass.declaredMethods
                .filter { it.name == "runPatchService" }
                .forEach { method ->
                    method.hookBefore { param ->
                        param.result = null
                        Log.i("Success: Blocked TinkerPatchService.runPatchService")
                    }
                }
            Log.i("Success: Hook TinkerPatchService.runPatchService")
        }.onFailure {
            Log.i("Failed: Hook TinkerPatchService.runPatchService")
            Log.i(it)
        }
    }
}
