package com.kevcore.wetyper

internal object PanelLayerIsolationPolicy {
    enum class PanelKind { KeyboardLayoutSelector, KeyboardManager, Clipboard, ImagePreview, Emoji, TranslationOverlay, Toolbar, EditToolbar, SettingPanel, Unknown }

    fun classify(className: String?): PanelKind {
        val rawName = className.orEmpty()
        val name = rawName.lowercase()
        return when {
            rawName == "com.tencent.wetype.plugin.hld.keyboard.S33ImagePreviewKeyboard" -> PanelKind.ImagePreview
            rawName.startsWith("com.tencent.wetype.plugin.hld.imagepreview.") -> PanelKind.ImagePreview
            "keyboardtype" in name || "layoutselector" in name || "settingkeyboard" in name -> PanelKind.KeyboardLayoutSelector
            "keyboardmanager" in name || "keyboardmanagement" in name -> PanelKind.KeyboardManager
            "clipboard" in name -> PanelKind.Clipboard
            "emoji" in name || "sticker" in name -> PanelKind.Emoji
            "translatingwhilewriting" in name -> PanelKind.TranslationOverlay
            "edittoolbar" in name || "edittool" in name || "editpanel" in name || "selectiontoolbar" in name -> PanelKind.EditToolbar
            "toolbar" in name && "setting" in name -> PanelKind.SettingPanel
            "toolbar" in name || "toolpanel" in name || "actionbar" in name -> PanelKind.Toolbar
            name.startsWith("com.tencent.wetype.plugin.hld.view.settingkeyboard.") -> PanelKind.SettingPanel
            else -> PanelKind.Unknown
        }
    }

    fun mayMutatePanelRoot(kind: PanelKind): Boolean = kind != PanelKind.Unknown &&
        kind != PanelKind.TranslationOverlay

    fun mayMutateUnderlay(kind: PanelKind): Boolean =
        kind == PanelKind.Clipboard ||
            kind == PanelKind.KeyboardLayoutSelector ||
            kind == PanelKind.SettingPanel ||
            kind == PanelKind.Emoji ||
            kind == PanelKind.ImagePreview


    enum class PanelSurfaceDecision { Clear, Keep }

    private val CLIPBOARD_BACKGROUND_SURFACE_CLASSES = setOf(
        "com.tencent.wetype.plugin.hld.keyboard.S15CustomPhraseAndClipboardKeyboard",
        "com.tencent.wetype.plugin.hld.clipboard.ImeClipboardScrollView",
        "com.tencent.wetype.plugin.hld.customphrase.ImeCustomPhraseScrollView",
        "com.tencent.wetype.plugin.hld.customphrase.ImeCustomPhraseItemScrollView"
    )

    private val CLIPBOARD_BACKGROUND_SURFACE_IDS = setOf(
        "t15_clipboard_list",
        "clipboard_scroll_view",
        "clipboard_content_scrollview",
        "clipboard_empty_bg",
        "clipboard_background",
        "clipboard_root",
        "clipboard_panel",
        "clipboard_surface"
    )

    private val CLIPBOARD_BACKGROUND_CLASS_TOKENS = setOf("clipboard", "customphrase", "phrase")
    private val CLIPBOARD_BACKGROUND_RES_TOKENS = setOf("background", "bg", "root", "panel", "surface", "card", "board", "sheet", "window")
    private val CLIPBOARD_BACKGROUND_RES_BLOCK_TOKENS = setOf("item", "record", "entry", "cell", "button", "icon", "tab", "input", "edit", "text")

    private val PANEL_RADIUS_BACKGROUND_SURFACE_CLASSES = setOf(
        "com.tencent.wetype.plugin.hld.view.ImeRadiusLinearLayout",
        "com.tencent.wetype.plugin.hld.view.ImeRadiusConstraintLayout",
        "com.tencent.wetype.plugin.hld.view.ImeRadiusFrameLayout",
        "com.tencent.wetype.plugin.hld.view.ImeRadiusRelativeLayout"
    )

    private val IMAGE_PREVIEW_BACKGROUND_SURFACE_CLASSES = setOf(
        "com.tencent.wetype.plugin.hld.keyboard.S33ImagePreviewKeyboard"
    )

    private val IMAGE_PREVIEW_BACKGROUND_SURFACE_IDS = setOf(
        "ime_keyboard_s33_image_preview"
    )

    private val IMAGE_PREVIEW_CONTENT_CLASSES = setOf(
        "com.tencent.wetype.plugin.hld.keyboard.C2014k",
        "com.tencent.wetype.plugin.hld.imagepreview.b",
        "androidx.appcompat.widget.AppCompatImageView"
    )

    private val IMAGE_PREVIEW_CONTENT_IDS = setOf(
        "imagePreviewView",
        "image_preview_view",
        "ime_image_preview_image",
        "ime_image_preview_image_no_data",
        "image_preview_placeholder",
        "image_preview_progress",
        "image_preview_error"
    )

    fun isProtectedImagePreviewContent(className: String?, resourceEntryName: String?): Boolean {
        val name = className.orEmpty()
        val resName = resourceEntryName.orEmpty()
        return name in IMAGE_PREVIEW_CONTENT_CLASSES ||
            name.startsWith("com.tencent.wetype.plugin.hld.imagepreview.") ||
            name.endsWith("AppCompatImageView") ||
            resName in IMAGE_PREVIEW_CONTENT_IDS ||
            resName.contains("image_preview") ||
            resName.contains("imagepreview") ||
            (name == "android.widget.ImageView" &&
                (resName == "image" || resName == "action_image" || resName.contains("preview")))
    }

    fun isImagePreviewPanelTreeClass(className: String?): Boolean {
        val name = className.orEmpty()
        return name == "com.tencent.wetype.plugin.hld.keyboard.S33ImagePreviewKeyboard" ||
            name == "com.tencent.wetype.plugin.hld.keyboard.C2014k" ||
            name.startsWith("com.tencent.wetype.plugin.hld.imagepreview.")
    }

    // Clear-clipboard confirmation/result screen chrome is intentionally not added here: the
    // current repository evidence exposes resource ids, but not enough verified class/layout
    // structure to safely distinguish chrome from state/result content without keyword matching.
    private val EMOJI_BACKGROUND_SURFACE_CLASSES = setOf(
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S11EmojiKeyboard",
        "com.tencent.wetype.plugin.hld.emoji.ImeEmojiBoardView",
        "com.tencent.wetype.plugin.hld.emoji.ImeEmojiPagerView",
        "com.tencent.wetype.plugin.hld.emoji.ImeEmojiShowBoardView",
        "com.tencent.wetype.plugin.hld.emoji.ImeSymbolEmojiTypeScrollView"
    )

    private val EMOJI_BACKGROUND_SURFACE_IDS = setOf(
        "s11_emoji_title_board",
        "s11_emoji_content_container",
        "s11_emoji_type_container",
        "emoji_show_container",
        "emoji_type_root",
        "emoji_background",
        "emoji_panel",
        "emoji_root",
        "emoji_surface"
    )

    private val EMOJI_BACKGROUND_CLASS_TOKENS = setOf("emoji", "sticker")
    private val EMOJI_BACKGROUND_RES_TOKENS = setOf("background", "bg", "root", "panel", "surface", "card", "board", "sheet", "window")
    private val EMOJI_BACKGROUND_RES_BLOCK_TOKENS = setOf("item", "record", "entry", "cell", "button", "icon", "tab", "input", "edit", "text")

    fun panelBackgroundSurfaceDecision(
        activePanelKind: PanelKind,
        className: String?,
        resourceEntryName: String?,
        insideActivePanel: Boolean
    ): PanelSurfaceDecision {
        if (!insideActivePanel) return PanelSurfaceDecision.Keep
        val name = className.orEmpty()
        val resName = resourceEntryName.orEmpty()
        return when (activePanelKind) {
            PanelKind.Clipboard -> {
                if (isClipboardSurfaceBackground(name, resName) ||
                    isPanelRadiusSurfaceBackground(name)
                ) {
                    PanelSurfaceDecision.Clear
                } else {
                    PanelSurfaceDecision.Keep
                }
            }
            PanelKind.ImagePreview -> {
                when {
                    name in IMAGE_PREVIEW_BACKGROUND_SURFACE_CLASSES || resName in IMAGE_PREVIEW_BACKGROUND_SURFACE_IDS -> PanelSurfaceDecision.Clear
                    isPanelRadiusSurfaceBackground(name) -> PanelSurfaceDecision.Clear
                    isProtectedImagePreviewContent(name, resName) -> PanelSurfaceDecision.Keep
                    else -> PanelSurfaceDecision.Keep
                }
            }
            PanelKind.Emoji -> {
                if (isEmojiSurfaceBackground(name, resName) ||
                    isPanelRadiusSurfaceBackground(name)
                ) {
                    PanelSurfaceDecision.Clear
                } else {
                    PanelSurfaceDecision.Keep
                }
            }
            else -> PanelSurfaceDecision.Keep
        }
    }

    private fun isClipboardSurfaceBackground(className: String, resourceEntryName: String): Boolean {
        if (className in CLIPBOARD_BACKGROUND_SURFACE_CLASSES || resourceEntryName in CLIPBOARD_BACKGROUND_SURFACE_IDS) return true
        return isSurfaceBackgroundByTokens(
            className = className,
            resourceEntryName = resourceEntryName,
            classTokens = CLIPBOARD_BACKGROUND_CLASS_TOKENS,
            resourceTokens = CLIPBOARD_BACKGROUND_RES_TOKENS,
            resourceBlocks = CLIPBOARD_BACKGROUND_RES_BLOCK_TOKENS
        )
    }

    private fun isPanelRadiusSurfaceBackground(className: String): Boolean =
        className in PANEL_RADIUS_BACKGROUND_SURFACE_CLASSES

    private fun isEmojiSurfaceBackground(className: String, resourceEntryName: String): Boolean {
        if (className in EMOJI_BACKGROUND_SURFACE_CLASSES || resourceEntryName in EMOJI_BACKGROUND_SURFACE_IDS) return true
        return isSurfaceBackgroundByTokens(
            className = className,
            resourceEntryName = resourceEntryName,
            classTokens = EMOJI_BACKGROUND_CLASS_TOKENS,
            resourceTokens = EMOJI_BACKGROUND_RES_TOKENS,
            resourceBlocks = EMOJI_BACKGROUND_RES_BLOCK_TOKENS
        )
    }

    private fun isSurfaceBackgroundByTokens(
        className: String,
        resourceEntryName: String,
        classTokens: Set<String>,
        resourceTokens: Set<String>,
        resourceBlocks: Set<String>
    ): Boolean {
        val name = className.lowercase()
        val resName = resourceEntryName.lowercase()
        val classHit = classTokens.any { token -> token in name }
        if (!classHit && resourceEntryName.isBlank()) return false
        val resourceHit = resName.isNotBlank() && resourceTokens.any { token -> token in resName }
        if (!classHit && !resourceHit) return false
        if (resourceBlocks.any { token -> token in name || token in resName }) return false
        return true
    }

}
