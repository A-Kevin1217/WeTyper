package com.xposed.wetypehook.wetype.hook

import com.xposed.wetypehook.xposed.Log
import com.xposed.wetypehook.xposed.hookBefore
import com.xposed.wetypehook.xposed.hookReturnConstant
import com.xposed.wetypehook.xposed.loadClassOrNull

private const val RFIX_CLASS = "com.tencent.rfix.lib.RFix"
private const val RFIX_PARAMS_CLASS = "com.tencent.rfix.lib.RFixParams"
private const val RFIX_INITIALIZER_CLASS = "com.tencent.rfix.lib.RFixInitializer"
private const val TINKER_PATCH_SERVICE_CLASS = "com.tencent.tinker.lib.service.TinkerPatchService"
private const val OFFLINE_VOICE_UTIL_CLASS =
    "com.tencent.wetype.plugin.hld.rescenter.offlineVoice.b"

internal object WeTypeUpdateHooks {

    fun hookDisableHotUpdate() {
        hookRFixInitialization()
        hookRFixRequestConfig()
        hookTinkerPatchService()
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
