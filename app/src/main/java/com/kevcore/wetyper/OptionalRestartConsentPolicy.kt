package com.kevcore.wetyper

/** Persistent consent state for optional Root/Shizuku restart assistance. */
internal object OptionalRestartConsentPolicy {
    const val PREFS = "optional_restart_consent"
    const val KEY_INTRO_SHOWN = "intro_shown"
    const val KEY_DECLINED = "declined"
    const val KEY_ROOT_MISSING_SHIZUKU_FALLBACK_ACKNOWLEDGED =
        "root_missing_shizuku_fallback_acknowledged_v1"

    enum class Prompt { ShowOnce, Suppressed, ManualSettingsOnly }
    enum class ReloadMode { OrdinaryPartial, PrivilegedForceStop }

    fun prompt(introShown: Boolean, declined: Boolean, userExplicitlyOpenedSettings: Boolean): Prompt = when {
        userExplicitlyOpenedSettings -> Prompt.ManualSettingsOnly
        declined || introShown -> Prompt.Suppressed
        else -> Prompt.ShowOnce
    }

    fun shouldRequestAuthorization(userClickedAuthorize: Boolean, declined: Boolean): Boolean =
        userClickedAuthorize && !declined

    fun mode(needsRealProcessRestart: Boolean, privilegedAlreadyGranted: Boolean): ReloadMode =
        if (needsRealProcessRestart && privilegedAlreadyGranted) ReloadMode.PrivilegedForceStop
        else ReloadMode.OrdinaryPartial

    fun ordinaryReloadMessage(): String =
        "已执行普通输入法重载；无需 Root/Shizuku，但只能覆盖支持热重载或输入法自重启的部分效果。"

    fun privilegedRequiredMessage(declined: Boolean): String = if (declined) {
        "该操作需要真正 force-stop + relaunch。可选授权已被取消，不会再次弹出授权引导；如需恢复，请前往设置手动开启。"
    } else {
        "该操作需要可选 Root/Shizuku 授权才能真正重启进程。授权仅在你主动确认时请求。"
    }
}
