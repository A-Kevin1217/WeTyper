package com.kevcore.wetyper

/**
 * Shared nonvisual metadata for features that are intentionally shipped as experimental.
 * Settings UI can render these flags without owning tool-specific strings, while runtime
 * diagnostics can identify experimental support without changing privacy guarantees.
 */
internal data class ExperimentalFeatureMetadata(
    val id: String,
    val title: String,
    val experimental: Boolean = true,
    val label: String = WeTyperExperimentalFeatures.LABEL,
    val statusPrefix: String = "Experimental support / 实验性支持",
    val summary: String
) {
    fun status(message: String): String = "$statusPrefix（$label）：$message"
}

internal object WeTyperExperimentalFeatures {
    const val LABEL = "Experimental / 实验性"
    const val CLIPBOARD_HISTORY_SOURCE = "微信输入法完整剪贴板历史"

    val ClipboardHistoryExport = ExperimentalFeatureMetadata(
        id = "wetype_clipboard_history_export",
        title = "微信输入法完整剪贴板历史导出",
        summary = "通过签名权限和一次性回调桥读取微信输入法 :hld 进程中的完整历史；不改变剪贴板正文隐私保证。"
    )

    val RootDictionaryTools = ExperimentalFeatureMetadata(
        id = "wetype_root_dictionary_tools",
        title = "微信输入法 Root 词库导入导出/备份恢复",
        summary = "需要用户显式 Root 授权，按候选词库目录执行备份、可读导出或恢复；失败时按功能 fail-closed。"
    )

    val all: List<ExperimentalFeatureMetadata> = listOf(
        ClipboardHistoryExport,
        RootDictionaryTools
    )

    fun byId(id: String): ExperimentalFeatureMetadata? = all.firstOrNull { it.id == id }

    fun forSource(source: String): ExperimentalFeatureMetadata? = when (source) {
        CLIPBOARD_HISTORY_SOURCE -> ClipboardHistoryExport
        else -> null
    }
}
