package com.kevcore.wetyper

import java.util.Locale

/** Pure search index for SettingsActivity. It does not add pages or change bottom navigation. */
internal object SettingsSearchIndexPolicy {
    const val PAGE_COUNT = SettingsPageNavigationPolicy.PAGE_COUNT

    enum class Destination {
        Page,
        QuickGestures,
        Panels,
        HapticFeedback,
        SoundFeedback,
        Appearance,
        SettingsUi,
        ConfigData,
        ModuleBehavior,
        ExperimentalClipboardHistory,
        ExperimentalRootDictionary,
        SwipeLabelPosition
    }

    data class Entry(
        val page: Int,
        val title: String,
        val summary: String,
        val destination: Destination,
        val keywords: Set<String>,
        val group: String = "",
        val relatedActions: String = "",
        val experimentalFeatureId: String? = null,
        val swipeLabelLayout: String? = null,
        /** Stable UI ownership. These are source-defined labels/anchors, never user values. */
        val owningGroupOverride: String = "",
        val cardAnchorOverride: String = ""
    ) {
        val experimental: Boolean get() = experimentalFeatureId != null
    }

    private data class IndexedEntry(
        val entry: Entry,
        val title: String,
        val summary: String,
        val group: String,
        val relatedActions: String,
        val keywords: Set<String>,
        val fuzzyTokens: Set<String>
    )

    data class NavigationTarget(
        val page: Int,
        val destination: Destination,
        val focusToken: String,
        val title: String,
        val owningGroup: String,
        val cardAnchor: String,
        val hapticTab: Int = 0,
        val soundTab: Int = 0,
        val experimentalFeatureId: String? = null,
        val swipeLabelLayout: String? = null
    )

    val entries: List<Entry> = listOf(
        cardEntry(0, "快捷手势键位图", "为全键、九键和笔画键盘配置上滑、下滑与长按动作", Destination.QuickGestures,
            "快捷手势键位图", "quick-gestures-map", "快捷手势", "滑动", "上滑", "下滑", "长按", "按键功能"),
        cardEntry(0, "键位布局互换", "按真实键位图拖动互换位置，支持按布局导入 JSON", Destination.QuickGestures,
            "键位布局互换", "quick-key-layout", "布局互换", "自定义键位布局", "导入 JSON", "拖动互换", "键位图", "全键", "九键", "笔画", "数字", "功能键"),
        cardEntry(0, "自定义显示名称", "ACTION 功能绑定的自定义别名，支持隐藏和自动摘要", Destination.QuickGestures,
            "快捷手势键位图", "quick-gestures-map", "别名", "自定义名称", "显示名称", "隐藏标签", "alias", "label override"),
        cardEntry(0, "手势阈值", "分别调整 26 键、九键与笔画键盘的下滑触发距离", Destination.QuickGestures,
            "手势阈值", "gesture-threshold", "26键下滑阈值", "九键下滑阈值", "笔画下滑阈值", "触发距离", "dp"),
        swipeEntry(0, "全键上下滑文本位置", "QWERTY 键盘上滑和下滑文本的 X/Y 偏移", Destination.SwipeLabelPosition,
            "qwerty",
            "全键", "qwerty", "上下滑文本位置", "上下滑文本颜色", "上滑文本颜色", "下滑文本颜色", "偏移", "文本位置", "label offset"),
        swipeEntry(0, "九键上下滑文本位置", "九键键盘上滑和下滑文本的 X/Y 偏移", Destination.SwipeLabelPosition,
            "t9",
            "九键", "t9", "上下滑文本位置", "上下滑文本颜色", "上滑文本颜色", "下滑文本颜色", "偏移", "文本位置", "label offset"),
        swipeEntry(0, "笔画上下滑文本位置", "笔画键盘上滑和下滑文本的 X/Y 偏移", Destination.SwipeLabelPosition,
            "stroke",
            "笔画", "stroke", "上下滑文本位置", "上下滑文本颜色", "上滑文本颜色", "下滑文本颜色", "偏移", "文本位置", "label offset"),
        cardEntry(1, "面板行为", "剪贴板与表情面板粘贴后自动返回主键盘", Destination.Panels,
            "面板行为", "panel-behavior", "剪贴板自动返回", "剪贴板粘贴置顶", "表情自动返回", "emoji", "置顶", "主键盘"),
        detailedEntry(1, "按键音效", "为普通键、功能键、空格、发送键和删除键分别导入音频并调节音量", Destination.SoundFeedback,
            group = "按键音效", relatedActions = "音效槽位 · 导入音频 · 音量",
            "音效总开关", "槽位配置", "音效槽位", "导入音频", "清除音频", "音量", "普通键", "功能键", "空格", "发送键", "回车", "删除键", "sound", "ogg", "wav"),
        detailedEntry(1, "按键震动", "按槽位设置单段或双段反馈、系统触感、固定震动与自定义波形", Destination.HapticFeedback,
            group = "按键震动", relatedActions = "震动槽位 · 阶段 · 反馈类型",
            "震动总开关", "槽位与阶段", "震动槽位", "单段", "双段", "按下", "抬起", "系统触感风格", "固定震动时长", "固定震动强度", "自定义波形", "内置预设", "轻触", "清脆", "柔和", "回弹", "普通键", "空格", "删除", "发送回车", "模式切换", "标点", "候选工具区", "工具栏", "haptic"),

        // Appearance page: every expandable owner has its own stable anchor and corpus.
        cardEntry(2, "键盘样式", "外观、美化、浅色与深色键盘主题的总入口", Destination.Appearance,
            "键盘样式", "appearance-keyboard", "外观", "美化", "键盘主题", "浅色", "深色", "总开关"),
        cardEntry(2, "窗口与边缘", "控制键盘窗口透明、模糊、背景圆角和边缘高光", Destination.Appearance,
            "窗口与边缘", "appearance-window", "窗口背景", "背景模糊", "模糊半径", "背景透明度", "边缘高光", "高光强度", "键盘背景圆角", "键盘外轮廓"),
        cardEntry(2, "背景与壁纸", "按主键盘、剪贴板和表情面板导入壁纸，并设置纯色、渐变与颜色数量", Destination.Appearance,
            "背景与壁纸", "appearance-background", "键盘背景", "壁纸", "主键盘壁纸", "剪贴板壁纸", "表情面板壁纸", "表情壁纸", "面板背景", "非悬浮剪贴板背景", "非悬浮表情背景", "选择本地文件", "从 URL 导入", "清除壁纸", "壁纸不透明度", "品牌色", "颜色数量", "单色", "双色", "三色", "渐变", "方向"),
        cardEntry(2, "键帽形状", "统一键帽圆角、不透明度、文字大小和粗细", Destination.Appearance,
            "键帽形状", "appearance-key-toolbar", "按键形状", "按键与工具栏", "键帽圆角", "按键圆角", "按键不透明度", "键帽不透明度", "键帽文字", "文字大小", "字号", "字重", "粗细", "font weight"),
        cardEntry(2, "键帽色彩与边框", "普通、功能、搜索、动作键的填充、文本、按下反馈、单键覆盖与边框阴影", Destination.Appearance,
            "键帽色彩与边框", "appearance-color-border", "按键色彩与边框", "键盘色彩与按键边框", "浅色键盘背景", "深色键盘背景", "普通键背景", "功能键背景", "搜索键背景", "动作键背景", "发送键背景", "普通键按下色", "功能键按下色", "搜索键按下色", "动作键按下色", "单键颜色覆盖", "全键位颜色", "按下反馈色", "按键文本色", "实时预览", "可视化编辑", "按键边框", "键帽边框", "颜色 2", "颜色 3", "宿主皮肤", "自定义背景", "毛玻璃键帽", "按键填充由宿主负责", "按下背景由宿主负责", "阴影由宿主负责"),
        cardEntry(2, "单键显示", "按真实键位图选择按键，替换文本/图标并微调九键左侧符号栏", Destination.Appearance,
            "单键显示", "appearance-key-display", "按键可视化编辑", "自定义按键文本", "自定义按键图标", "SVG", "XML", "Android vector", "文本替换", "图标替换", "符号栏微调", "符号偏移"),
        cardEntry(2, "候选栏", "首选词、普通候选词与拼音栏的文本、背景、圆角和间距", Destination.Appearance,
            "候选栏", "appearance-candidate", "候选主栏", "首选词文本颜色", "普通候选词文本颜色", "浅色首选词背景", "深色首选词背景", "浅色普通候选词背景", "深色普通候选词背景", "首选词背景圆角", "普通候选词背景圆角", "首选词背景左边距", "拼音栏左边距", "拼音栏上边距"),
        cardEntry(2, "候选展开面板", "适配 S6 候选词展开与 T9 横屏候选面板的根背景、拼音栏、首笔画和删除键", Destination.Appearance,
            "候选展开面板", "appearance-expanded-candidate", "候选展开", "候选展开界面", "展开候选界面", "展开界面", "展开候选", "展开根背景", "候选展开颜色", "候选展开圆角", "左侧选拼音栏背景", "拼音栏背景", "首笔画栏普通态背景", "首笔画栏选中态背景", "首笔画", "展开界面删除键背景", "删除键背景", "S6", "T9 横屏", "expanded candidate"),
        cardEntry(2, "按键气泡", "长按气泡背景和浅深色复制/恢复", Destination.Appearance,
            "按键气泡", "appearance-popup", "按键气泡", "气泡背景", "气泡不透明度", "浅色复制到深色", "深色复制到浅色", "恢复宿主默认", "长按气泡", "popup", "key bubble"),
        cardEntry(2, "工具栏图标", "候选工具区图标背景颜色、不透明度及浅深色复制", Destination.Appearance,
            "工具栏图标", "appearance-toolbar-icon", "工具栏图标背景", "工具栏背景不透明度", "工具栏透明度", "候选工具区", "toolbar icon"),
        cardEntry(2, "系统底栏", "适配 MIUI、HyperOS、ColorOS、realme UI 与荣耀/HarmonyOS 底栏", Destination.Appearance,
            "系统底栏", "appearance-bottom-bar", "底栏优化", "适配类型", "MIUI", "HyperOS", "通用", "ColorOS", "realme UI", "荣耀", "HarmonyOS", "鸿蒙", "再次点击关闭",
            "底栏颜色", "跟随键盘背景", "采样平滑", "动态混合强度", "动态取色", "模糊", "手动颜色", "图标替换", "图标预设", "VIVO", "iOS", "自定义图标", "左侧图标", "右侧图标"),
        cardEntry(2, "Logo 与字体", "切换无标、P 标或自定义 Logo，并选择默认、系统或自定义字体", Destination.Appearance,
            "Logo 与字体", "appearance-logo-font", "工具栏 Logo 类型", "无标", "P 标", "自定义 Logo", "选择 Logo 文件", "从 URL 导入 Logo", "清除自定义 Logo", "字体模式", "选择字体文件", "清除自定义字体", "ttf", "otf"),

        cardEntry(3, "颜色系统", "设置 UI 引擎、Material 规范与动态调色板", Destination.SettingsUi,
            "界面呈现", "settings-ui", "颜色系统", "UI 引擎", "Material 3", "MIUI X", "调色板", "主题", "动态取色", "Material 2021", "Material 2025"),
        cardEntry(3, "自定义背景图片", "选择设置页背景并调整比例、模糊程度和明暗程度", Destination.SettingsUi,
            "界面呈现", "settings-ui-background", "设置页背景", "自定义背景图片", "选择图片", "清除背景", "显示比例", "拉伸", "裁剪", "原始", "自动", "等比例缩放", "背景模糊程度", "背景明暗程度", "原图"),
        detailedEntry(3, "导出配置", "选择分类并导出本地 JSON 配置", Destination.ConfigData,
            group = "配置导入导出与云同步", relatedActions = "导入配置 · WebDAV 备份与恢复",
            "导出", "导出配置", "备份", "json", "配置备份", "快速备份", "精细备份", "分类备份", "多层级", "折叠分类", "卡片分类", "选项卡"),
        detailedEntry(3, "导入配置", "选择分类并应用本地 JSON 配置", Destination.ConfigData,
            group = "配置导入导出与云同步", relatedActions = "导出配置 · WebDAV 备份与恢复",
            "导入", "导入配置", "恢复", "json", "配置恢复", "快速恢复", "精细恢复", "分类恢复", "多层级", "折叠分类", "卡片分类", "选项卡"),
        detailedEntry(3, "WebDAV 备份与恢复", "立即备份、恢复远端备份以及管理 WebDAV 配置", Destination.ConfigData,
            group = "配置导入导出与云同步", relatedActions = "立即备份 · 恢复备份 · 配置",
            "webdav", "远端", "备份", "恢复", "导出", "导入", "精细备份", "多层级", "卡片分类"),
        anchoredDetailedEntry(3, "界面效果", "统一调节设置页主卡片、轻量覆盖层与底部导航的材质效果", Destination.SettingsUi,
            group = "界面呈现", relatedActions = "渲染效果质量 · 动画速率 · UI 引擎",
            cardAnchor = "settings-ui-effect",
            "界面效果", "设置页效果", "实色", "毛玻璃", "frosted glass", "solid", "interface effect", "glass"),
        detailedEntry(3, "渲染效果质量", "调节设置页三种材质效果的渲染质量预设", Destination.SettingsUi,
            group = "界面呈现", relatedActions = "界面效果 · 动画速率",
            "渲染", "质量", "效果质量", "画质", "模糊", "render quality"),
        detailedEntry(3, "动画速率", "调节设置页切换、底栏释放和展开收起的动效节奏", Destination.SettingsUi,
            group = "界面呈现", relatedActions = "界面效果 · 渲染效果质量 · UI 引擎",
            "动画", "动效", "速率", "速度", "节奏", "motion speed", "animation speed"),
        entry(3, "微信输入法完整剪贴板历史", "通过签名桥读取 :hld 历史，仅作为实验性导出能力显示", Destination.ExperimentalClipboardHistory,
            "剪贴板历史", "完整历史", "历史导出", "clipboard history", "微信输入法历史", "实验性",
            experimentalFeatureId = WeTyperExperimentalFeatures.ClipboardHistoryExport.id),
        entry(3, "Root 词库工具", "Root 词库导入导出、备份恢复仍为实验性能力，不在搜索结果中执行危险操作", Destination.ExperimentalRootDictionary,
            "root", "词库", "字典", "用户词库", "备份", "恢复", "导入导出", "实验性",
            experimentalFeatureId = WeTyperExperimentalFeatures.RootDictionaryTools.id)
    )

    private val indexedEntries: List<IndexedEntry> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        entries.map { entry ->
            val title = normalizeSearchText(entry.title)
            val summary = normalizeSearchText(entry.summary)
            val group = normalizeSearchText(entry.group)
            val relatedActions = normalizeSearchText(entry.relatedActions)
            val keywords = entry.keywords.mapTo(linkedSetOf(), ::normalizeSearchText)
            val fuzzyTokens = linkedSetOf<String>()
            (keywords + title + summary + group + relatedActions).forEach { field ->
                searchTokens(field).forEach { token ->
                    if (token.length >= 2) fuzzyTokens += token
                }
            }
            IndexedEntry(entry, title, summary, group, relatedActions, keywords, fuzzyTokens)
        }
    }

    fun search(rawQuery: String, limit: Int = 12): List<Entry> {
        val query = normalizeSearchText(rawQuery)
        if (query.isBlank()) return emptyList()
        val terms = queryTerms(query)
        if (terms.isEmpty()) return emptyList()
        return indexedEntries.asSequence()
            .mapNotNull { indexed -> score(indexed, query, terms)?.let { MatchScore(it, indexed.entry) } }
            .sortedWith(
                compareByDescending<MatchScore> { it.score }
                    .thenBy { it.entry.page }
                    .thenBy { it.entry.title }
            )
            .take(limit.coerceAtLeast(1))
            .map { it.entry }
            .toList()
    }

    fun hapticTabForSearch(rawQuery: String): Int {
        val query = rawQuery.lowercase(Locale.ROOT)
        return when {
            query.contains("候选") || query.contains("工具") || query.contains("toolbar") || query.contains("candidate") -> 6
            query.contains("标点") || query.contains("punct") -> 5
            query.contains("模式") || query.contains("切换") || query.contains("mode") -> 4
            query.contains("发送") || query.contains("回车") || query.contains("确认") || query.contains("send") || query.contains("enter") -> 3
            query.contains("删除") || query.contains("delete") || query.contains("backspace") -> 2
            query.contains("空格") || query.contains("space") -> 1
            else -> 0
        }
    }

    fun soundTabForSearch(rawQuery: String): Int {
        val query = rawQuery.lowercase(Locale.ROOT)
        return when {
            query.contains("功能") || query.contains("切换") || query.contains("symbol") -> 1
            query.contains("空格") || query.contains("space") -> 2
            query.contains("发送") || query.contains("回车") || query.contains("send") || query.contains("enter") -> 3
            query.contains("删除") || query.contains("delete") || query.contains("backspace") -> 4
            else -> 0
        }
    }

    fun navigationTarget(entry: Entry, rawQuery: String): NavigationTarget {
        val normalizedPage = SettingsPageNavigationPolicy.normalize(entry.page)
        val hapticTab = if (entry.destination == Destination.HapticFeedback) hapticTabForSearch(rawQuery) else 0
        val soundTab = if (entry.destination == Destination.SoundFeedback) soundTabForSearch(rawQuery) else 0
        val cardAnchor = stableCardAnchor(entry, hapticTab, soundTab)
        return NavigationTarget(
            page = normalizedPage,
            destination = entry.destination,
            focusToken = cardAnchor,
            title = entry.title,
            owningGroup = owningGroup(entry),
            cardAnchor = cardAnchor,
            hapticTab = hapticTab,
            soundTab = soundTab,
            experimentalFeatureId = entry.experimentalFeatureId,
            swipeLabelLayout = entry.swipeLabelLayout
        )
    }

    fun stableCardAnchor(entry: Entry, hapticTab: Int = 0, soundTab: Int = 0): String =
        entry.cardAnchorOverride.takeIf { it.isNotBlank() }
            ?: stableCardAnchorByDestination(entry, hapticTab, soundTab)

    private fun stableCardAnchorByDestination(entry: Entry, hapticTab: Int, soundTab: Int): String = when (entry.destination) {
        Destination.QuickGestures -> "quick-gestures-map"
        Destination.SwipeLabelPosition -> "swipe-label-position-${entry.swipeLabelLayout ?: "qwerty"}"
        Destination.Panels -> "panel-behavior"
        Destination.HapticFeedback -> "haptic-feedback-slot-${hapticTab.coerceIn(0, 6)}"
        Destination.SoundFeedback -> "sound-feedback-slot-${soundTab.coerceIn(0, 4)}"
        Destination.Appearance -> "appearance-keyboard"
        Destination.SettingsUi -> when {
            entry.title.contains("渲染") -> "settings-ui-render-quality"
            entry.title.contains("动画") -> "settings-ui-motion-speed"
            else -> "settings-ui"
        }
        Destination.ConfigData -> when {
            entry.title.contains("导出") -> "config-export"
            entry.title.contains("导入") -> "config-import"
            entry.title.contains("WebDAV", ignoreCase = true) -> "webdav-backup"
            else -> "config-data"
        }
        Destination.ModuleBehavior -> "module-behavior"
        Destination.ExperimentalClipboardHistory -> "experimental-clipboard-history"
        Destination.ExperimentalRootDictionary -> "experimental-root-dictionary"
        Destination.Page -> "page-${entry.page}"
    }

    fun owningGroup(entry: Entry): String = entry.owningGroupOverride.takeIf { it.isNotBlank() } ?: when (entry.destination) {
        Destination.QuickGestures -> "快捷手势键位图"
        Destination.SwipeLabelPosition -> "上下滑文本"
        Destination.Panels -> "面板行为"
        Destination.HapticFeedback -> entry.group.ifBlank { "按键震动" }
        Destination.SoundFeedback -> entry.group.ifBlank { "按键音效" }
        Destination.Appearance -> "外观设置"
        Destination.SettingsUi -> entry.group.ifBlank { "设置界面与系统外观" }
        Destination.ConfigData -> entry.group.ifBlank { "配置与数据" }
        Destination.ModuleBehavior -> entry.group.ifBlank { "模块行为" }
        Destination.ExperimentalClipboardHistory,
        Destination.ExperimentalRootDictionary -> "配置与数据"
        Destination.Page -> pageLabel(entry.page)
    }

    fun pageLabel(page: Int): String = when (SettingsPageNavigationPolicy.normalize(page)) {
        0 -> "快捷"
        1 -> "面板"
        2 -> "外观"
        else -> "关于"
    }

    fun experimentalLabel(entry: Entry): String? = entry.experimentalFeatureId
        ?.let(WeTyperExperimentalFeatures::byId)
        ?.label

    fun resultContext(entry: Entry): String = buildString {
        append(entry.group)
        if (entry.relatedActions.isNotBlank()) {
            append(" · ")
            append(entry.relatedActions)
        }
    }

    private fun entry(
        page: Int,
        title: String,
        summary: String,
        destination: Destination,
        vararg keywords: String,
        experimentalFeatureId: String? = null
    ): Entry = entryImpl(page, title, summary, destination, keywords.asList(), experimentalFeatureId, null)

    private fun swipeEntry(
        page: Int,
        title: String,
        summary: String,
        destination: Destination,
        swipeLabelLayout: String,
        vararg keywords: String
    ): Entry = entryImpl(page, title, summary, destination, keywords.asList(), null, swipeLabelLayout)

    private fun detailedEntry(
        page: Int,
        title: String,
        summary: String,
        destination: Destination,
        group: String,
        relatedActions: String,
        vararg keywords: String
    ): Entry = entryImpl(
        page,
        title,
        summary,
        destination,
        keywords.asList(),
        null,
        null,
        group,
        relatedActions
    )

    private fun cardEntry(
        page: Int,
        title: String,
        summary: String,
        destination: Destination,
        owningGroup: String,
        cardAnchor: String,
        vararg keywords: String
    ): Entry = entryImpl(
        page = page,
        title = title,
        summary = summary,
        destination = destination,
        keywords = keywords.asList(),
        experimentalFeatureId = null,
        swipeLabelLayout = null,
        group = owningGroup,
        owningGroupOverride = owningGroup,
        cardAnchorOverride = cardAnchor
    )

    private fun anchoredDetailedEntry(
        page: Int,
        title: String,
        summary: String,
        destination: Destination,
        group: String,
        relatedActions: String,
        cardAnchor: String,
        vararg keywords: String
    ): Entry = entryImpl(
        page = page,
        title = title,
        summary = summary,
        destination = destination,
        keywords = keywords.asList(),
        experimentalFeatureId = null,
        swipeLabelLayout = null,
        group = group,
        relatedActions = relatedActions,
        owningGroupOverride = group,
        cardAnchorOverride = cardAnchor
    )

    private fun entryImpl(
        page: Int,
        title: String,
        summary: String,
        destination: Destination,
        keywords: List<String>,
        experimentalFeatureId: String?,
        swipeLabelLayout: String?,
        group: String = pageLabel(page),
        relatedActions: String = "",
        owningGroupOverride: String = "",
        cardAnchorOverride: String = ""
    ): Entry = Entry(
        page = SettingsPageNavigationPolicy.normalize(page),
        title = title,
        summary = summary,
        destination = destination,
        keywords = (keywords.toSet() + title + summary + group + relatedActions)
            .map(::normalizeSearchText)
            .filterTo(linkedSetOf()) { it.isNotBlank() },
        group = group,
        relatedActions = relatedActions,
        experimentalFeatureId = experimentalFeatureId,
        swipeLabelLayout = swipeLabelLayout,
        owningGroupOverride = owningGroupOverride,
        cardAnchorOverride = cardAnchorOverride
    )

    private data class MatchScore(val score: Int, val entry: Entry)

    private fun score(indexed: IndexedEntry, query: String, terms: List<String>): Int? {
        var score = phraseScore(indexed, query)
        var allTermsMatched = true
        terms.forEach { term ->
            val termScore = termScore(indexed, term)
            if (termScore <= 0) allTermsMatched = false else score += termScore
        }
        if (!allTermsMatched && terms.size > 1) return null
        if (allTermsMatched && terms.size > 1) score += 60 + terms.size * 8
        return score.takeIf { it > 0 }
    }

    private fun phraseScore(indexed: IndexedEntry, query: String): Int = when {
        indexed.title == query -> 10_000
        indexed.title.startsWith(query) -> 8_000
        indexed.title.contains(query) -> 6_000
        indexed.keywords.any { it == query } -> 5_000
        indexed.keywords.any { it.startsWith(query) } -> 4_200
        indexed.keywords.any { it.contains(query) || query.contains(it) } -> 3_500
        indexed.summary.contains(query) || indexed.group.contains(query) || indexed.relatedActions.contains(query) -> 2_200
        else -> 0
    }

    private fun termScore(indexed: IndexedEntry, term: String): Int {
        if (term.isBlank()) return 0
        return when {
            indexed.title == term -> 1_000
            indexed.title.startsWith(term) -> 820
            indexed.title.contains(term) -> 700
            indexed.keywords.any { it == term } -> 620
            indexed.keywords.any { it.startsWith(term) } -> 540
            indexed.keywords.any { it.contains(term) || term.contains(it) } -> 450
            indexed.summary.contains(term) || indexed.group.contains(term) || indexed.relatedActions.contains(term) -> 260
            allowFuzzyTerm(term) && indexed.fuzzyTokens.any { fuzzyMatch(term, it) } -> 90
            else -> 0
        }
    }

    private fun normalizeSearchText(value: String): String = value.trim().lowercase(Locale.ROOT)

    private fun queryTerms(query: String): List<String> {
        val whitespaceTerms = query.split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (whitespaceTerms.size > 1) whitespaceTerms.distinct() else searchTokens(query).ifEmpty { listOf(query) }.distinct()
    }

    private fun searchTokens(value: String): List<String> {
        if (value.isBlank()) return emptyList()
        val tokens = mutableListOf<String>()
        Regex("[a-z0-9]+|[\u4e00-\u9fff]+").findAll(value).forEach { match ->
            val token = match.value
            if (token.first().isCjk()) {
                if (token.length >= 2) tokens += token
                if (token.length in 2..4) token.forEach { tokens += it.toString() }
            } else {
                tokens += token
            }
        }
        return tokens
    }

    private fun allowFuzzyTerm(term: String): Boolean = term.length >= 4 && term.none { it.isCjk() }

    private fun fuzzyMatch(query: String, candidate: String): Boolean {
        if (candidate.length < 4 || candidate.any { it.isCjk() }) return false
        val maxDistance = if (query.length >= 7) 2 else 1
        return kotlin.math.abs(query.length - candidate.length) <= maxDistance &&
            damerauLevenshteinAtMost(query, candidate, maxDistance) <= maxDistance
    }

    private fun Char.isCjk(): Boolean = this in '\u4e00'..'\u9fff'

    private fun damerauLevenshteinAtMost(a: String, b: String, maxDistance: Int): Int {
        if (a == b) return 0
        if (kotlin.math.abs(a.length - b.length) > maxDistance) return maxDistance + 1
        val prevPrev = IntArray(b.length + 1)
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = minOf(value, prevPrev[j - 2] + 1)
                }
                curr[j] = value
                rowMin = minOf(rowMin, value)
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prevPrev
            for (j in prev.indices) tmp[j] = prev[j]
            val oldPrev = prev
            prev = curr
            curr = oldPrev
        }
        return prev[b.length]
    }
}
