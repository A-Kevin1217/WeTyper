package com.xposed.wetypehook.xposed

import android.content.SharedPreferences
import android.os.ParcelFileDescriptor
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Constructor
import java.lang.reflect.Executable
import java.lang.reflect.Method

class ModernXposedBackend(
    private val api: XposedInterface
) : XposedHookBackend {
    override fun hookBefore(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Unit
    ) {
        api.hook(executable)
            .setExceptionMode(exceptionMode.toModernMode())
            .intercept { chain ->
                val param = chain.toHookParam()
                callback(param)
                if (param.returnEarly) {
                    finish(param)
                } else {
                    chain.proceed(param.args)
                }
            }
    }

    override fun hookAfter(
        executable: Executable,
        exceptionMode: HookExceptionMode,
        callback: (HookParam) -> Unit
    ) {
        api.hook(executable)
            .setExceptionMode(exceptionMode.toModernMode())
            .intercept { chain ->
                val param = chain.toHookParam()
                runCatching { chain.proceed(param.args) }
                    .onSuccess { param.captureResult(it) }
                    .onFailure { param.captureThrowable(it) }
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
        api.hook(executable)
            .setExceptionMode(exceptionMode.toModernMode())
            .intercept { chain ->
                val param = chain.toHookParam()
                before(param)
                if (!param.returnEarly) {
                    runCatching { chain.proceed(param.args) }
                        .onSuccess { param.captureResult(it) }
                        .onFailure { param.captureThrowable(it) }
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
        api.hook(executable)
            .setExceptionMode(exceptionMode.toModernMode())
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
                .invoke(param.thisObject, *param.args)
            is Constructor<*> -> api.getInvoker(executable)
                .setType(XposedInterface.Invoker.Type.ORIGIN)
                .invoke(param.thisObject, *param.args)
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

    private fun XposedInterface.Chain.toHookParam(): HookParam =
        HookParam(
            method = executable,
            thisObject = thisObject,
            args = args.toTypedArray()
        )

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
