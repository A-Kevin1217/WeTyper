package com.kevcore.wetyper

/** Optional privilege selection. Detection never requests permission or executes a command. */
internal object OptionalImeRestartPrivilegePolicy {
    enum class Backend { Root, Shizuku, Unavailable }

    data class Decision(val backend: Backend, val message: String)

    fun choose(rootAlreadyGranted: Boolean, shizukuAlreadyGranted: Boolean): Decision = when {
        rootAlreadyGranted -> Decision(Backend.Root, "将使用已授权 Root，仅执行当前输入法宿主 force-stop 命令")
        shizukuAlreadyGranted -> Decision(Backend.Shizuku, "将使用已授权 Shizuku UserService，仅停止当前输入法宿主进程")
        else -> Decision(Backend.Unavailable, "需要可选授权才能重启进程；其他模块功能不受影响")
    }

    fun confirmationText(
        backend: Backend,
        targetPackage: String = ""
    ): String = when (backend) {
        Backend.Root -> "用途：重启当前输入法宿主进程\n目标包：${targetPackage.ifBlank { "当前输入法宿主" }}\n方式：已授权 Root\n风险：未保存的输入状态可能丢失。只执行一次，不改变默认输入法。"
        Backend.Shizuku -> "用途：重启当前输入法宿主进程\n目标包：${targetPackage.ifBlank { "当前输入法宿主" }}\n方式：已授权 Shizuku UserService\n风险：未保存的输入状态可能丢失。只执行一次，不改变默认输入法。"
        Backend.Unavailable -> "Root 与 Shizuku 均未授权。授权是可选的；拒绝不会影响模块其他功能。"
    }

    fun mayExecute(userConfirmed: Boolean, hasRestartTarget: Boolean, backend: Backend): Boolean =
        userConfirmed && hasRestartTarget && backend != Backend.Unavailable
}
