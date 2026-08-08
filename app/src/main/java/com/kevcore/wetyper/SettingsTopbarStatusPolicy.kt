package com.kevcore.wetyper

import kotlin.math.pow
import kotlin.math.sqrt

/** Pure contract for the v221 settings title-bar status capsule. */
object SettingsTopbarStatusPolicy {
    data class Publication(
        val message: String,
        val eventKey: String,
        val requestAttention: Boolean = true
    )

    data class PublishDecision(
        val updateMessage: Boolean,
        val pulse: Boolean,
        val consumedEventKey: String?
    )

    /**
     * Semantic event gate used by the Compose host. The consumed key is persisted by the host, so
     * recreating the Activity or rebuilding the composition cannot turn a sticky callback into a
     * fresh expansion. A new operation generation produces a new key and remains visible.
     */
    fun decidePublication(publication: Publication, lastConsumedEventKey: String?): PublishDecision {
        val key = publication.eventKey.trim()
        val pulse = publication.requestAttention && key.isNotEmpty() && key != lastConsumedEventKey
        return PublishDecision(
            updateMessage = true,
            pulse = pulse,
            consumedEventKey = if (pulse) key else lastConsumedEventKey
        )
    }

    enum class Kind {
        Idle,
        Saving,
        Saved,
        Error,
        Reload
    }

    data class CapsuleState(
        val kind: Kind,
        val message: String,
        val expanded: Boolean,
        val icon: String,
        val collapseDelayMs: Long
    )

    /** Static status is intentionally icon-sized; expanded messages own their content width. */
    fun isContentSized(state: CapsuleState): Boolean = !state.expanded

    fun stateFor(feedback: String): CapsuleState {
        val message = visibleMessage(feedback)
        val kind = kindFor(message)
        return CapsuleState(
            kind = kind,
            message = if (kind == Kind.Idle) "就绪" else message,
            expanded = kind != Kind.Idle,
            icon = iconFor(kind),
            collapseDelayMs = collapseDelayMs(kind, message)
        )
    }

    fun visibleMessage(feedback: String): String {
        val trimmed = feedback.trim()
        val withoutTimestamp = trimmed.substringAfter("  ", trimmed).trim()
        return withoutTimestamp.ifBlank { "等待操作" }
    }

    fun kindFor(message: String): Kind {
        val text = message.trim().lowercase()
        if (text.isBlank() || text == "等待操作" || text == "就绪") return Kind.Idle
        if (listOf("失败", "错误", "无法", "拒绝", "未授权", "invalid", "error", "fail").any(text::contains)) {
            return Kind.Error
        }
        if (listOf("保存中", "测试中", "备份中", "下载中", "恢复中", "导入中", "处理中", "saving", "loading").any(text::contains)) {
            return Kind.Saving
        }
        if (listOf("重载", "刷新", "reload", "restart").any(text::contains)) return Kind.Reload
        return Kind.Saved
    }

    /** Only an explicit double tap on an authorization status may open Shizuku permission UI. */
    fun requestsShizukuAuthorization(feedback: String): Boolean {
        val text = visibleMessage(feedback).lowercase()
        if (!text.contains("shizuku")) return false
        return text.contains("未授权") || text.contains("等待授权") || text.contains("重新授权")
    }

    fun collapseDelayMs(kind: Kind, message: String): Long {
        if (kind == Kind.Idle) return 0L
        val base = when (kind) {
            Kind.Saving -> 3_400L
            Kind.Saved -> 1_700L
            Kind.Reload -> 2_300L
            Kind.Error -> 3_600L
            Kind.Idle -> 0L
        }
        // Nonlinear, bounded readability extension: long messages get a little more time without
        // turning the capsule into a persistent toast replacement.
        val extension = (sqrt(message.length.coerceAtLeast(0).toDouble()) * 95.0).toLong()
        return (base + extension).coerceAtMost(base + 1_300L)
    }

    fun iconFor(kind: Kind): String = when (kind) {
        Kind.Idle -> "◇"
        Kind.Saving -> "…"
        Kind.Saved -> "✓"
        Kind.Error -> "!"
        Kind.Reload -> "↻"
    }

    const val MIN_BORDER_CONTRAST = 1.55

    fun contrastSafeBorderArgb(seedArgb: Int, surfaceArgb: Int, fallbackArgb: Int): Int {
        if (contrastRatio(seedArgb, surfaceArgb) >= MIN_BORDER_CONTRAST) return setAlpha(seedArgb, 0xFF)
        val seedLuminance = relativeLuminance(seedArgb)
        val surfaceLuminance = relativeLuminance(surfaceArgb)
        val toward = if (surfaceLuminance >= 0.5) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        val lifted = blend(seedArgb, toward, if (seedLuminance == surfaceLuminance) 0.62 else 0.48)
        return if (contrastRatio(lifted, surfaceArgb) >= MIN_BORDER_CONTRAST) setAlpha(lifted, 0xFF)
        else setAlpha(fallbackArgb, 0xFF)
    }

    fun contrastRatio(foregroundArgb: Int, backgroundArgb: Int): Double {
        val lighter = maxOf(relativeLuminance(foregroundArgb), relativeLuminance(backgroundArgb))
        val darker = minOf(relativeLuminance(foregroundArgb), relativeLuminance(backgroundArgb))
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(argb: Int): Double {
        fun channel(shift: Int): Double {
            val srgb = ((argb shr shift) and 0xFF) / 255.0
            return if (srgb <= 0.04045) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun blend(fromArgb: Int, toArgb: Int, fraction: Double): Int {
        val clamped = fraction.coerceIn(0.0, 1.0)
        fun component(shift: Int): Int {
            val from = (fromArgb shr shift) and 0xFF
            val to = (toArgb shr shift) and 0xFF
            return (from + (to - from) * clamped).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (component(16) shl 16) or (component(8) shl 8) or component(0)
    }

    private fun setAlpha(argb: Int, alpha: Int): Int = (argb and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)
}
