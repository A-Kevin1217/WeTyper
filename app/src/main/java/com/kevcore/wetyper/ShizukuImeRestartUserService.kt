package com.kevcore.wetyper

import android.content.Context
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

@Keep
class ShizukuImeRestartUserService : IShizukuImeRestartService.Stub {
    constructor() : super()
    @Keep constructor(@Suppress("UNUSED_PARAMETER") context: Context) : super()

    override fun restartWeType(currentImeId: String?): String {
        val ime = currentImeId.orEmpty().trim()
        val plan = ShizukuImeRestartPolicy.plan(ime)
        if (!plan.allowed) return "ERROR:${plan.reason}"
        return runCatching {
            val process = ProcessBuilder(plan.command).redirectErrorStream(true).start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText().trim() }
            val finished = process.waitFor(8, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                "ERROR:force-stop 超时"
            } else if (process.exitValue() != 0) {
                "ERROR:force-stop 失败 ${output.take(180)}"
            } else {
                "OK:微信输入法进程已停止；等待系统在下次输入时重新绑定"
            }
        }.getOrElse { "ERROR:${it.message ?: it.javaClass.simpleName}" }
    }

    override fun destroy() { System.exit(0) }
}
