package com.xposed.wetypehook.xposed

import android.content.SharedPreferences
import android.os.ParcelFileDescriptor
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Constructor
import java.lang.reflect.Executable
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

class ModernXposedBackend(
    private val api: XposedInterface
) : XposedHookBackend {
    private val hookSequences = ConcurrentHashMap<String, Int>()

    override fun frameworkInfo(): HookFrameworkInfo = HookFrameworkInfo(
        name = runCatching { api.frameworkName }.getOrDefault("").trim(),
        version = runCatching { api.frameworkVersion }.getOrDefault("").trim(),
        versionCode = runCatching { api.frameworkVersionCode }.getOrDefault(0L),
        apiVersion = runCatching { api.apiVersion }.getOrDefault(0),
        properties = runCatching { api.frameworkProperties }.getOrDefault(0L)
    )

    override fun hookBefore(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Unit
    ) {
        hookBuilder(executable, exceptionMode, "before")
            .intercept { chain ->
            val param = chain.toHookParam()
            callback(param)
            if (param.returnEarly) {
                finish(param)
            } else {
                proceed(chain, param)
            }
        }
    }

    override fun hookAfter(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Unit
    ) {
        hookBuilder(executable, exceptionMode, "after")
            .intercept { chain ->
            val param = chain.toHookParam()
            proceedAndCapture(chain, param)
            callback(param)
            finish(param)
        }
    }

    override fun hookBeforeAfter(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        before: (HookParam) -> Unit,
        after: (HookParam) -> Unit
    ) {
        hookBuilder(executable, exceptionMode, "beforeAfter")
            .intercept { chain ->
            val param = chain.toHookParam()
            before(param)
            if (!param.returnEarly) {
                proceedAndCapture(chain, param)
            }
            after(param)
            finish(param)
        }
    }

    override fun hookReplace(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Any?
    ) {
        hookBuilder(executable, exceptionMode, "replace")
            .intercept { chain ->
            val param = chain.toHookParam()
            val callbackResult = callback(param)
            if (param.returnEarly) {
                finish(param)
            } else {
                callbackResult
            }
        }
    }

    override fun invokeOriginal(param: HookParam): Any? {
        return when (val executable = param.method) {
            is Method -> api.getInvoker(executable)
                .setType(XposedInterface.Invoker.Type.ORIGIN)
                .invoke(param.thisObject, *param.args.toTypedArray())
            is Constructor<*> -> api.getInvoker(executable)
                .setType(XposedInterface.Invoker.Type.ORIGIN)
                .invoke(param.thisObject, *param.args.toTypedArray())
            else -> error("Unsupported executable: ${executable.javaClass.name}")
        }
    }

    override fun log(priority: Int, tag: String, message: String, throwable: Throwable?) {
        if (throwable == null) {
            api.log(priority, tag, message)
        } else {
            api.log(priority, tag, message, throwable)
        }
    }

    override fun remotePreferences(name: String): SharedPreferences =
        api.getRemotePreferences(name)

    override fun openRemoteFile(name: String): ParcelFileDescriptor =
        api.openRemoteFile(name)

    override fun listRemoteFiles(): Array<String> =
        api.listRemoteFiles()

    override fun supportsRemoteResources(): Boolean = true

    override fun prepareForHotReload() {
        hookSequences.clear()
    }

    private fun XposedInterface.Chain.toHookParam(): HookParam =
        HookParam(
            method = executable,
            thisObject = thisObject,
            args = HookArguments.from(args)
        )

    private fun hookBuilder(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        kind: String
    ): XposedInterface.HookBuilder =
        api.hook(executable)
            .setId(buildHookId(executable, kind))
            .setExceptionMode(exceptionMode.toModernMode())

    private fun proceed(chain: XposedInterface.Chain, param: HookParam): Any? {
        val args = param.args as HookArguments
        return if (args.wasModified()) {
            chain.proceed(args.toProceedArgs())
        } else {
            chain.proceed()
        }
    }

    private fun proceedAndCapture(chain: XposedInterface.Chain, param: HookParam) {
        try {
            param.captureResult(proceed(chain, param))
        } catch (throwable: Throwable) {
            param.captureThrowable(throwable)
        }
    }

    private fun buildHookId(executable: Executable, kind: String): String {
        val key = buildString {
            append(kind)
            append('|')
            append(executable.declaringClass.name)
            append('#')
            append(executable.name)
            append('(')
            append(executable.parameterTypes.joinToString(",") { it.name })
            append(')')
        }
        val sequence = hookSequences.merge(key, 1) { current, _ -> current + 1 } ?: 1
        return "api102:$key:$sequence"
    }

    private fun HookExceptionMode.toModernMode(): XposedInterface.ExceptionMode =
        when (this) {
            HookExceptionMode.PROTECTIVE -> XposedInterface.ExceptionMode.PROTECTIVE
            HookExceptionMode.PASSTHROUGH -> XposedInterface.ExceptionMode.PASSTHROUGH
        }

    private fun finish(param: HookParam): Any? {
        param.throwable?.let { throw it }
        return param.result
    }
}
