package com.xposed.wetypehook.wetype.settings

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import com.kevcore.wetyper.DynamicColorExpression
import com.kevcore.wetyper.DeviceProtectedPreferences
import com.kevcore.wetyper.ModernActionSettings
import com.kevcore.wetyper.PopupKeyPaintPolicy
import com.xposed.wetypehook.xposed.HookEnvironment

object WeTypeSettings {
    private const val MODULE_PACKAGE_NAME = "com.kevcore.wetyper"
    private const val PREF_NAME = "wetype_settings"
    private const val KEY_APPEARANCE_ENABLED = "appearance_enabled"
    private const val KEY_LIGHT_COLOR = "light_color"
    private const val KEY_DARK_COLOR = "dark_color"
    private const val KEY_BACKGROUND_COLOR_COUNT = "background_color_count"
    private const val KEY_BACKGROUND_GRADIENT_TYPE = "background_gradient_type"
    private const val KEY_BACKGROUND_GRADIENT_EFFECT = "background_gradient_effect"
    private const val KEY_BACKGROUND_GRADIENT_ANGLE = "background_gradient_angle"
    private const val KEY_BACKGROUND_GRADIENT_CENTER_X = "background_gradient_center_x"
    private const val KEY_BACKGROUND_GRADIENT_CENTER_Y = "background_gradient_center_y"
    private const val KEY_BACKGROUND_GRADIENT_RADIUS = "background_gradient_radius"
    private const val KEY_BACKGROUND_GRADIENT_BALANCE = "background_gradient_balance"
    private const val KEY_LIGHT_COLOR_2 = "light_color_2"
    private const val KEY_LIGHT_COLOR_3 = "light_color_3"
    private const val KEY_DARK_COLOR_2 = "dark_color_2"
    private const val KEY_DARK_COLOR_3 = "dark_color_3"
    private const val KEY_BACKGROUND_WALLPAPER_ENABLED = "background_wallpaper_enabled"
    private const val KEY_BACKGROUND_WALLPAPER_PATH = "background_wallpaper_path"
    private const val KEY_BACKGROUND_WALLPAPER_NAME = "background_wallpaper_name"
    private const val KEY_BACKGROUND_WALLPAPER_ALPHA = "background_wallpaper_alpha"
    private const val KEY_BACKGROUND_WALLPAPER_MAIN_ENABLED = KEY_BACKGROUND_WALLPAPER_ENABLED
    private const val KEY_BACKGROUND_WALLPAPER_MAIN_PATH = KEY_BACKGROUND_WALLPAPER_PATH
    private const val KEY_BACKGROUND_WALLPAPER_MAIN_NAME = KEY_BACKGROUND_WALLPAPER_NAME
    private const val KEY_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED = "background_wallpaper_clipboard_enabled"
    private const val KEY_BACKGROUND_WALLPAPER_CLIPBOARD_PATH = "background_wallpaper_clipboard_path"
    private const val KEY_BACKGROUND_WALLPAPER_CLIPBOARD_NAME = "background_wallpaper_clipboard_name"
    private const val KEY_BACKGROUND_WALLPAPER_EMOJI_ENABLED = "background_wallpaper_emoji_enabled"
    private const val KEY_BACKGROUND_WALLPAPER_EMOJI_PATH = "background_wallpaper_emoji_path"
    private const val KEY_BACKGROUND_WALLPAPER_EMOJI_NAME = "background_wallpaper_emoji_name"
    private const val KEY_BLUR_RADIUS = "blur_radius"
    private const val KEY_CORNER_RADIUS = "corner_radius"
    private const val KEY_KEY_CORNER_RADIUS = "key_corner_radius"
    private const val KEY_EDGE_HIGHLIGHT_ENABLED = "edge_highlight_enabled"
    private const val KEY_EDGE_HIGHLIGHT_INTENSITY = "edge_highlight_intensity"
    private const val KEY_KEY_OPACITY = "key_opacity"
    private const val KEY_KEY_OPACITY_MIGRATED = "key_opacity_migrated"
    // Keep the original preference key so existing saved values still migrate cleanly.
    private const val KEY_CANDIDATE_BACKGROUND_ALPHA = "key_color_hook_alpha"
    private const val KEY_CANDIDATE_BACKGROUND_ALPHA_LIGHT = "candidate_background_alpha_light"
    private const val KEY_CANDIDATE_BACKGROUND_ALPHA_DARK = "candidate_background_alpha_dark"
    private const val KEY_CANDIDATE_BACKGROUND_COLOR_LIGHT = "candidate_background_color_light"
    private const val KEY_CANDIDATE_BACKGROUND_COLOR_DARK = "candidate_background_color_dark"
    private const val KEY_CANDIDATE_BACKGROUND_CORNER = "candidate_background_corner"
    private const val KEY_UI_CANDIDATE_BACKGROUND_ALPHA_LIGHT = "ui_candidate_bg_alpha_light"
    private const val KEY_UI_CANDIDATE_BACKGROUND_ALPHA_DARK = "ui_candidate_bg_alpha_dark"
    private const val KEY_UI_CANDIDATE_BACKGROUND_COLOR_LIGHT = "ui_candidate_bg_color_light"
    private const val KEY_UI_CANDIDATE_BACKGROUND_COLOR_DARK = "ui_candidate_bg_color_dark"
    private const val KEY_UI_CANDIDATE_BACKGROUND_CORNER = "ui_candidate_bg_corner"
    private const val KEY_UI_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP = "ui_candidate_bg_left_margin"
    private const val KEY_CANDIDATE_TEXT_COLOR_LIGHT = "candidate_color_light"
    private const val KEY_CANDIDATE_TEXT_COLOR_DARK = "candidate_color_dark"
    private const val KEY_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT = "normal_candidate_color_light"
    private const val KEY_NORMAL_CANDIDATE_TEXT_COLOR_DARK = "normal_candidate_color_dark"
    private const val KEY_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP =
        "candidate_background_left_margin_dp"
    private const val KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT =
        "normal_candidate_background_alpha_light"
    private const val KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK =
        "normal_candidate_background_alpha_dark"
    private const val KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT =
        "normal_candidate_background_color_light"
    private const val KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK =
        "normal_candidate_background_color_dark"
    private const val KEY_UI_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT =
        "ui_normal_candidate_bg_alpha_light"
    private const val KEY_UI_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK =
        "ui_normal_candidate_bg_alpha_dark"
    private const val KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT =
        "ui_normal_candidate_bg_color_light"
    private const val KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK =
        "ui_normal_candidate_bg_color_dark"
    private const val KEY_NORMAL_CANDIDATE_BACKGROUND_CORNER =
        "normal_candidate_background_corner"
    private const val KEY_UI_NORMAL_CANDIDATE_BACKGROUND_CORNER =
        "ui_normal_candidate_bg_corner"
    private const val KEY_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP =
        "normal_candidate_background_left_margin_dp"
    private const val KEY_UI_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP =
        "ui_normal_candidate_bg_left_margin"
    private const val KEY_CANDIDATE_PINYIN_LEFT_MARGIN_DP = "candidate_pinyin_left_margin_dp"
    private const val KEY_CANDIDATE_PINYIN_TOP_PADDING_DP = "candidate_pinyin_top_padding_dp"
    private const val KEY_CANDIDATE_PINYIN_BOTTOM_PADDING_DP = "candidate_pinyin_bottom_padding_dp"
    private const val KEY_EXPANDED_ROOT_BG_COLOR_LIGHT = "expanded_root_bg_color_light"
    private const val KEY_EXPANDED_ROOT_BG_COLOR_DARK = "expanded_root_bg_color_dark"
    private const val KEY_EXPANDED_ROOT_BG_ALPHA_LIGHT = "expanded_root_bg_alpha_light"
    private const val KEY_EXPANDED_ROOT_BG_ALPHA_DARK = "expanded_root_bg_alpha_dark"
    private const val KEY_EXPANDED_ROOT_BG_CORNER = "expanded_root_bg_corner"
    private const val KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT = "expanded_pinyin_rail_bg_color_light"
    private const val KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK = "expanded_pinyin_rail_bg_color_dark"
    private const val KEY_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT = "expanded_pinyin_rail_bg_alpha_light"
    private const val KEY_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK = "expanded_pinyin_rail_bg_alpha_dark"
    private const val KEY_EXPANDED_PINYIN_RAIL_BG_CORNER = "expanded_pinyin_rail_bg_corner"
    private const val KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT = "expanded_stroke_normal_bg_color_light"
    private const val KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK = "expanded_stroke_normal_bg_color_dark"
    private const val KEY_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT = "expanded_stroke_normal_bg_alpha_light"
    private const val KEY_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK = "expanded_stroke_normal_bg_alpha_dark"
    private const val KEY_EXPANDED_STROKE_NORMAL_BG_CORNER = "expanded_stroke_normal_bg_corner"
    private const val KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT = "expanded_stroke_selected_bg_color_light"
    private const val KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK = "expanded_stroke_selected_bg_color_dark"
    private const val KEY_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT = "expanded_stroke_selected_bg_alpha_light"
    private const val KEY_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK = "expanded_stroke_selected_bg_alpha_dark"
    private const val KEY_EXPANDED_STROKE_SELECTED_BG_CORNER = "expanded_stroke_selected_bg_corner"
    private const val KEY_EXPANDED_DELETE_BG_COLOR_LIGHT = "expanded_delete_bg_color_light"
    private const val KEY_EXPANDED_DELETE_BG_COLOR_DARK = "expanded_delete_bg_color_dark"
    private const val KEY_EXPANDED_DELETE_BG_ALPHA_LIGHT = "expanded_delete_bg_alpha_light"
    private const val KEY_EXPANDED_DELETE_BG_ALPHA_DARK = "expanded_delete_bg_alpha_dark"
    private const val KEY_EXPANDED_DELETE_BG_CORNER = "expanded_delete_bg_corner"
    private const val KEY_APPEARANCE_COLOR_PREFIX = "appearance_color_"
    private const val KEY_POPUP_BG_COLOR_LIGHT = "ui_popup_bg_color_light"
    private const val KEY_POPUP_BG_COLOR_DARK = "ui_popup_bg_color_dark"
    private const val KEY_POPUP_BG_ALPHA_LIGHT = "ui_popup_bg_alpha_light"
    private const val KEY_POPUP_BG_ALPHA_DARK = "ui_popup_bg_alpha_dark"
    private const val KEY_TOOLBAR_ICON_BG_COLOR_LIGHT = "ui_toolbar_icon_bg_color_light"
    private const val KEY_TOOLBAR_ICON_BG_COLOR_DARK = "ui_toolbar_icon_bg_color_dark"
    private const val KEY_TOOLBAR_ICON_BG_ALPHA_LIGHT = "ui_toolbar_icon_bg_alpha_light"
    private const val KEY_TOOLBAR_ICON_BG_ALPHA_DARK = "ui_toolbar_icon_bg_alpha_dark"
    private const val KEY_DISABLE_HOT_UPDATE = "disable_hot_update"
    private const val KEY_TOOLBAR_ICON_BG_OPACITY = "toolbar_icon_bg_opacity"
    private const val KEY_TOOLBAR_ICON_BG_OPACITY_UI = "ui_toolbar_icon_bg_opacity"
    private const val KEY_LOGO_ENABLED = "logo_enabled"
    private const val KEY_LOGO_HIDE_ENABLED = "logo_hide_enabled"
    private const val KEY_FORCE_P_LOGO_ENABLED = "force_p_logo_enabled"
    private const val KEY_CUSTOM_LOGO_ENABLED = "custom_logo_enabled"
    private const val KEY_CUSTOM_LOGO_PATH = "custom_logo_path"
    private const val KEY_CUSTOM_LOGO_NAME = "custom_logo_name"
    private const val KEY_PANEL_HIDE_ENABLED = "panel_hide_enabled"
    private const val KEY_SYSTEM_FONT_ENABLED = "system_font_enabled"
    private const val KEY_CUSTOM_FONT_ENABLED = "custom_font_enabled"
    private const val KEY_CUSTOM_FONT_PATH = "custom_font_path"
    private const val KEY_CUSTOM_FONT_NAME = "custom_font_name"
    private const val KEY_TEXT_OFFSET_X = "text_offset_x"
    private const val KEY_TEXT_OFFSET_Y = "text_offset_y"
    const val DEFAULT_LIGHT_COLOR = 0xFFDEDFE3.toInt()
    const val DEFAULT_DARK_COLOR = 0xFF1F1F1F.toInt()
    const val DEFAULT_BACKGROUND_COLOR_COUNT = 1
    const val DEFAULT_BACKGROUND_GRADIENT_TYPE = 0
    const val DEFAULT_BACKGROUND_GRADIENT_EFFECT = 0
    const val DEFAULT_BACKGROUND_GRADIENT_ANGLE = 90
    const val DEFAULT_BACKGROUND_GRADIENT_CENTER_X = 50
    const val DEFAULT_BACKGROUND_GRADIENT_CENTER_Y = 50
    const val DEFAULT_BACKGROUND_GRADIENT_RADIUS = 100
    const val DEFAULT_BACKGROUND_GRADIENT_BALANCE = 50
    const val DEFAULT_BACKGROUND_WALLPAPER_ENABLED = false
    const val DEFAULT_BACKGROUND_WALLPAPER_PATH = ""
    const val DEFAULT_BACKGROUND_WALLPAPER_NAME = "未选择"
    const val DEFAULT_BACKGROUND_WALLPAPER_ALPHA = 255
    const val DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED = false
    const val DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_PATH = ""
    const val DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_NAME = "未选择"
    const val DEFAULT_BACKGROUND_WALLPAPER_EMOJI_ENABLED = false
    const val DEFAULT_BACKGROUND_WALLPAPER_EMOJI_PATH = ""
    const val DEFAULT_BACKGROUND_WALLPAPER_EMOJI_NAME = "未选择"
    const val DEFAULT_BLUR_RADIUS = 60
    const val DEFAULT_CORNER_RADIUS = 28
    const val MAX_CORNER_RADIUS = DEFAULT_CORNER_RADIUS * 2
    const val DEFAULT_KEY_CORNER_RADIUS = 10
    const val MAX_KEY_CORNER_RADIUS = 60
    const val DEFAULT_EDGE_HIGHLIGHT_ENABLED = true
    const val DEFAULT_EDGE_HIGHLIGHT_INTENSITY = 80
    const val DEFAULT_CANDIDATE_BACKGROUND_ALPHA = 255
    const val DEFAULT_CANDIDATE_BACKGROUND_ALPHA_LIGHT = DEFAULT_CANDIDATE_BACKGROUND_ALPHA
    const val DEFAULT_CANDIDATE_BACKGROUND_ALPHA_DARK = DEFAULT_CANDIDATE_BACKGROUND_ALPHA
    const val DEFAULT_CANDIDATE_BACKGROUND_COLOR_LIGHT = 0xFFDEDFE3.toInt()
    const val DEFAULT_CANDIDATE_BACKGROUND_COLOR_DARK = 0xFF1F1F1F.toInt()
    const val DEFAULT_CANDIDATE_BACKGROUND_CORNER = 60f
    const val DEFAULT_CANDIDATE_TEXT_COLOR_LIGHT = 0xFF000000.toInt()
    const val DEFAULT_CANDIDATE_TEXT_COLOR_DARK = 0xFFFFFFFF.toInt()
    const val DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT = DEFAULT_CANDIDATE_TEXT_COLOR_LIGHT
    const val DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_DARK = DEFAULT_CANDIDATE_TEXT_COLOR_DARK
    const val MAX_CANDIDATE_BACKGROUND_CORNER = 60
    const val DEFAULT_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP = 3
    const val DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT =
        DEFAULT_CANDIDATE_BACKGROUND_ALPHA_LIGHT
    const val DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK =
        DEFAULT_CANDIDATE_BACKGROUND_ALPHA_DARK
    const val DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT =
        DEFAULT_CANDIDATE_BACKGROUND_COLOR_LIGHT
    const val DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK =
        DEFAULT_CANDIDATE_BACKGROUND_COLOR_DARK
    const val DEFAULT_NORMAL_CANDIDATE_BACKGROUND_CORNER =
        DEFAULT_CANDIDATE_BACKGROUND_CORNER
    const val DEFAULT_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP =
        DEFAULT_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP
    const val DEFAULT_CANDIDATE_PINYIN_LEFT_MARGIN_DP = 9
    const val DEFAULT_CANDIDATE_PINYIN_TOP_PADDING_DP = 0
    const val DEFAULT_CANDIDATE_PINYIN_BOTTOM_PADDING_DP = 0
    const val DEFAULT_EXPANDED_ROOT_BG_COLOR_LIGHT = 0x00000000
    const val DEFAULT_EXPANDED_ROOT_BG_COLOR_DARK = 0x00000000
    const val DEFAULT_EXPANDED_ROOT_BG_ALPHA_LIGHT = 0
    const val DEFAULT_EXPANDED_ROOT_BG_ALPHA_DARK = 0
    const val DEFAULT_EXPANDED_ROOT_BG_CORNER = 28
    const val DEFAULT_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT = 0xFFC6C9D0.toInt()
    const val DEFAULT_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK = 0xFF363636.toInt()
    const val DEFAULT_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT = 255
    const val DEFAULT_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK = 255
    const val DEFAULT_EXPANDED_PINYIN_RAIL_BG_CORNER = 27
    const val DEFAULT_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT = 0x00FFFFFF
    const val DEFAULT_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK = 0x00000000
    const val DEFAULT_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT = 0
    const val DEFAULT_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK = 0
    const val DEFAULT_EXPANDED_STROKE_NORMAL_BG_CORNER = 12
    const val DEFAULT_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT = 0xFFFFFFFF.toInt()
    const val DEFAULT_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK = 0xFF5F5F5F.toInt()
    const val DEFAULT_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT = 255
    const val DEFAULT_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK = 255
    const val DEFAULT_EXPANDED_STROKE_SELECTED_BG_CORNER = 12
    const val DEFAULT_EXPANDED_DELETE_BG_COLOR_LIGHT = DEFAULT_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT
    const val DEFAULT_EXPANDED_DELETE_BG_COLOR_DARK = DEFAULT_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK
    const val DEFAULT_EXPANDED_DELETE_BG_ALPHA_LIGHT = 255
    const val DEFAULT_EXPANDED_DELETE_BG_ALPHA_DARK = 255
    const val DEFAULT_EXPANDED_DELETE_BG_CORNER = 18
    const val MAX_EXPANDED_BG_CORNER = 128
    const val DEFAULT_TOOLBAR_ICON_BG_OPACITY = 150
    const val DEFAULT_DISABLE_HOT_UPDATE = true
    const val DEFAULT_LOGO_ENABLED = true
    const val DEFAULT_LOGO_HIDE_ENABLED = false
    const val DEFAULT_FORCE_P_LOGO_ENABLED = false
    const val DEFAULT_CUSTOM_LOGO_ENABLED = false
    const val DEFAULT_CUSTOM_LOGO_PATH = ""
    const val DEFAULT_CUSTOM_LOGO_NAME = "未选择"
    const val DEFAULT_PANEL_HIDE_ENABLED = true
    const val DEFAULT_SYSTEM_FONT_ENABLED = false
    const val DEFAULT_CUSTOM_FONT_ENABLED = false
    const val DEFAULT_CUSTOM_FONT_PATH = ""
    const val DEFAULT_CUSTOM_FONT_NAME = "未选择"
    const val DEFAULT_TEXT_OFFSET_X = 0
    const val DEFAULT_TEXT_OFFSET_Y = 0

    private const val LEGACY_DEFAULT_LIGHT_COLOR = 0xBDD4D4D4.toInt()
    private const val LEGACY_DEFAULT_DARK_COLOR = 0x40000000
    private const val LEGACY_DEFAULT_CANDIDATE_BACKGROUND_ALPHA = 150
    private const val LEGACY_DEFAULT_CANDIDATE_BACKGROUND_COLOR = 0x00FFFFFF
    private const val SYNC_DEFAULT_LIGHT_COLOR = 0xDDD4D4D4.toInt()
    private const val SYNC_DEFAULT_DARK_COLOR = 0x80000000.toInt()
    private const val SYNC_DEFAULT_LIGHT_KEY_COLOR = 0xCDFFFFFF.toInt()
    private const val SYNC_DEFAULT_DARK_KEY_COLOR = 0xCD474747.toInt()
    private const val SYNC_DEFAULT_SEND_KEY_COLOR = 0xCD23C891.toInt()
    private const val SYNC_DEFAULT_SEND_KEY_COLOR_2 = 0xFF23C891.toInt()
    private const val SYNC_DEFAULT_BRAND_COLOR = 0x9F3D85FE.toInt()

    private val legacyKeyColorDefaults = mapOf(
        LIGHT_KEY_COLOR_GROUP_ID to 0xFFfcfcfe.toInt(),
        DARK_KEY_COLOR_GROUP_ID to 0xFF707070.toInt()
    )

    private val xposedPrefsLock = Any()
    private var remotePrefs: SharedPreferences? = null

    @Volatile
    private var cachedXposedSnapshot: Snapshot? = null
    @Volatile
    private var xposedSnapshotRevision: Long = 0L
    @Volatile
    private var xposedPrefsPackageName: String = MODULE_PACKAGE_NAME
    @Volatile
    private var hostOriginalDefaults: Snapshot? = null
    @Volatile
    private var hostOriginalDefaultsSignature: String? = null

    private val xposedPrefChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        cachedXposedSnapshot = null
        xposedSnapshotRevision++
    }

    data class ExpandedCandidateSurface(
        val lightColor: Int,
        val darkColor: Int,
        val lightAlpha: Int,
        val darkAlpha: Int,
        val corner: Float
    ) {
        fun colorFor(darkMode: Boolean): Int {
            val base = if (darkMode) darkColor else lightColor
            val alpha = if (darkMode) darkAlpha else lightAlpha
            return (alpha.coerceIn(0, 255) shl 24) or (base and 0x00FFFFFF)
        }
    }

    data class ExpandedCandidateStyle(
        val root: ExpandedCandidateSurface,
        val pinyinRail: ExpandedCandidateSurface,
        val strokeNormal: ExpandedCandidateSurface,
        val strokeSelected: ExpandedCandidateSurface,
        val deleteKey: ExpandedCandidateSurface
    )

    data class Snapshot(
        val appearanceEnabled: Boolean,
        val lightColor: Int,
        val darkColor: Int,
        val backgroundColorCount: Int,
        val backgroundGradientType: Int,
        val backgroundGradientEffect: Int,
        val backgroundGradientAngle: Int,
        val backgroundGradientCenterX: Int,
        val backgroundGradientCenterY: Int,
        val backgroundGradientRadius: Int,
        val backgroundGradientBalance: Int,
        val lightColor2: Int,
        val lightColor3: Int,
        val darkColor2: Int,
        val darkColor3: Int,
        val backgroundWallpaperEnabled: Boolean,
        val backgroundWallpaperPath: String,
        val backgroundWallpaperName: String,
        val backgroundWallpaperAlpha: Int,
        val backgroundWallpaperClipboardEnabled: Boolean,
        val backgroundWallpaperClipboardPath: String,
        val backgroundWallpaperClipboardName: String,
        val backgroundWallpaperEmojiEnabled: Boolean,
        val backgroundWallpaperEmojiPath: String,
        val backgroundWallpaperEmojiName: String,
        val blurRadius: Int,
        val cornerRadius: Int,
        val keyCornerRadius: Int,
        val edgeHighlightEnabled: Boolean,
        val edgeHighlightIntensity: Int,
        val candidateBackgroundAlpha: Int,
        val candidateBackgroundAlphaLight: Int = DEFAULT_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
        val candidateBackgroundAlphaDark: Int = DEFAULT_CANDIDATE_BACKGROUND_ALPHA_DARK,
        val candidateBackgroundColorLight: Int,
        val candidateBackgroundColorDark: Int,
        val candidateBackgroundCorner: Float,
        val candidateTextColorLight: Int,
        val candidateTextColorDark: Int,
        val normalCandidateTextColorLight: Int = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
        val normalCandidateTextColorDark: Int = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
        val candidateBackgroundLeftMarginDp: Int,
        val normalCandidateBackgroundAlphaLight: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
        val normalCandidateBackgroundAlphaDark: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK,
        val normalCandidateBackgroundColorLight: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
        val normalCandidateBackgroundColorDark: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
        val normalCandidateBackgroundCorner: Float = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_CORNER,
        val normalCandidateBackgroundLeftMarginDp: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
        val candidatePinyinLeftMarginDp: Int,
        val candidatePinyinTopPaddingDp: Int,
        val candidatePinyinBottomPaddingDp: Int,
        val expandedCandidateStyle: ExpandedCandidateStyle,
        val appearanceColors: Map<String, Int>,
        val toolbarIconBgOpacity: Int,
        val disableHotUpdate: Boolean,
        val logoEnabled: Boolean,
        val logoHideEnabled: Boolean,
        val forcePLogoEnabled: Boolean,
        val customLogoEnabled: Boolean,
        val customLogoPath: String,
        val customLogoName: String,
        val panelHideEnabled: Boolean,
        val systemFontEnabled: Boolean,
        val customFontEnabled: Boolean,
        val customFontPath: String,
        val customFontName: String,
        val textOffsetX: Int,
        val textOffsetY: Int,
        val popupBackgroundLightArgb: Int? = null,
        val popupBackgroundDarkArgb: Int? = null,
        val toolbarBackgroundLightArgb: Int? = null,
        val toolbarBackgroundDarkArgb: Int? = null,
        val legacyToolbarBackgroundAlpha: Int? = null
    )

    fun getLightColor(context: Context): Int = readSnapshot(context).lightColor

    fun isAppearanceEnabled(context: Context): Boolean = readSnapshot(context).appearanceEnabled

    fun getDarkColor(context: Context): Int = readSnapshot(context).darkColor

    fun getBlurRadius(context: Context): Int = readSnapshot(context).blurRadius

    fun getCornerRadius(context: Context): Int = readSnapshot(context).cornerRadius

    fun getKeyCornerRadius(context: Context): Int = readSnapshot(context).keyCornerRadius

    fun isEdgeHighlightEnabled(context: Context): Boolean = readSnapshot(context).edgeHighlightEnabled

    fun getEdgeHighlightIntensity(context: Context): Int = readSnapshot(context).edgeHighlightIntensity

    fun getCandidateBackgroundAlpha(context: Context): Int =
        readSnapshot(context).candidateBackgroundAlpha

    fun getCandidateBackgroundAlpha(context: Context, darkMode: Boolean): Int {
        val snapshot = readSnapshot(context)
        return if (darkMode) snapshot.candidateBackgroundAlphaDark else snapshot.candidateBackgroundAlphaLight
    }

    fun getCandidateBackgroundAlpha(
        context: Context,
        darkMode: Boolean,
        firstCandidate: Boolean
    ): Int {
        val snapshot = readSnapshot(context)
        return snapshot.candidateBackgroundAlpha(darkMode, firstCandidate)
    }

    fun getCandidateBackgroundCorner(context: Context): Float =
        readSnapshot(context).candidateBackgroundCorner

    fun getCandidateBackgroundLeftMarginDp(context: Context): Int =
        readSnapshot(context).candidateBackgroundLeftMarginDp

    fun getCandidateBackgroundLeftMarginDp(
        context: Context,
        firstCandidate: Boolean
    ): Int = readSnapshot(context).candidateBackgroundLeftMargin(firstCandidate)

    fun getCandidatePinyinLeftMarginDp(context: Context): Int =
        readSnapshot(context).candidatePinyinLeftMarginDp

    fun getAppearanceColors(context: Context): Map<String, Int> = readSnapshot(context).appearanceColors

    fun isDisableHotUpdate(context: Context): Boolean = readSnapshot(context).disableHotUpdate

    fun isLogoEnabled(context: Context): Boolean = readSnapshot(context).let { !it.logoHideEnabled && it.logoEnabled }

    fun isPanelHideEnabled(context: Context): Boolean = readSnapshot(context).panelHideEnabled

    fun initXposed() {
        reloadXposedPreferences()
    }

    fun reloadXposedPreferences() {
        cachedXposedSnapshot = null
        xposedSnapshotRevision++
        synchronized(xposedPrefsLock) {
            runCatching {
                remotePrefs?.unregisterOnSharedPreferenceChangeListener(xposedPrefChangeListener)
            }
            remotePrefs = null
        }
        val remotePrefsUnavailable = synchronized(xposedPrefsLock) { getRemotePrefsLocked() == null }
        val snapshot = readSnapshotXposed()
        ModernActionSettings.syncAppearanceRuntimeEnabled(snapshot.appearanceEnabled)
        if (remotePrefsUnavailable) return
    }

    fun configureStorage(hostPackageName: String) {
        if (hostPackageName.isBlank() || xposedPrefsPackageName == hostPackageName) return
        synchronized(xposedPrefsLock) {
            if (xposedPrefsPackageName == hostPackageName) return
            xposedPrefsPackageName = hostPackageName
            remotePrefs = null
        }
        cachedXposedSnapshot = null
        xposedSnapshotRevision++
    }

    fun xposedSnapshotRevision(): Long = xposedSnapshotRevision

    fun readHostRuntimeDefaults(context: Context): Snapshot? {
        val appContext = context.applicationContext ?: context
        val resources = appContext.resources ?: return null
        val evidenceNames = arrayOf(
            "Brand", "ime_color_15_light", "ime_color_15_dark",
            "ime_color_12_light", "ime_color_12_dark",
            "ime_skin_key_white_color", "ime_skin_dark_key_white_color"
        )
        if (evidenceNames.none { resources.getIdentifier(it, "color", appContext.packageName) != 0 }) return null
        return buildHostOriginalDefaults(appContext)
    }

    fun configureHostOriginalDefaults(context: Context) {
        val appContext = context.applicationContext ?: context
        val sourceDir = runCatching { appContext.applicationInfo.sourceDir }.getOrNull().orEmpty()
        val signature = "${appContext.packageName}|$sourceDir"
        if (hostOriginalDefaultsSignature == signature && hostOriginalDefaults != null) return
        val snapshot = buildHostOriginalDefaults(appContext) ?: return
        hostOriginalDefaults = snapshot
        hostOriginalDefaultsSignature = signature
        cachedXposedSnapshot = null
    }

    fun ensureHostSnapshot(context: Context) {
        val prefs = appPreferences(context)
        if (prefs.containsAnyPersistedSetting()) return
        val snapshot = readSnapshotXposed()
        saveDirect(
            context = context,
            lightColor = snapshot.lightColor,
            darkColor = snapshot.darkColor,
            backgroundColorCount = snapshot.backgroundColorCount,
            backgroundGradientType = snapshot.backgroundGradientType,
            backgroundGradientEffect = snapshot.backgroundGradientEffect,
            backgroundGradientAngle = snapshot.backgroundGradientAngle,
            backgroundGradientCenterX = snapshot.backgroundGradientCenterX,
            backgroundGradientCenterY = snapshot.backgroundGradientCenterY,
            backgroundGradientRadius = snapshot.backgroundGradientRadius,
            backgroundGradientBalance = snapshot.backgroundGradientBalance,
            lightColor2 = snapshot.lightColor2,
            lightColor3 = snapshot.lightColor3,
            darkColor2 = snapshot.darkColor2,
            darkColor3 = snapshot.darkColor3,
            backgroundWallpaperEnabled = snapshot.backgroundWallpaperEnabled,
            backgroundWallpaperPath = snapshot.backgroundWallpaperPath,
            backgroundWallpaperName = snapshot.backgroundWallpaperName,
            backgroundWallpaperAlpha = snapshot.backgroundWallpaperAlpha,
            backgroundWallpaperClipboardEnabled = snapshot.backgroundWallpaperClipboardEnabled,
            backgroundWallpaperClipboardPath = snapshot.backgroundWallpaperClipboardPath,
            backgroundWallpaperClipboardName = snapshot.backgroundWallpaperClipboardName,
            backgroundWallpaperEmojiEnabled = snapshot.backgroundWallpaperEmojiEnabled,
            backgroundWallpaperEmojiPath = snapshot.backgroundWallpaperEmojiPath,
            backgroundWallpaperEmojiName = snapshot.backgroundWallpaperEmojiName,
            blurRadius = snapshot.blurRadius,
            cornerRadius = snapshot.cornerRadius,
            keyCornerRadius = snapshot.keyCornerRadius,
            edgeHighlightEnabled = snapshot.edgeHighlightEnabled,
            edgeHighlightIntensity = snapshot.edgeHighlightIntensity,
            candidateBackgroundAlpha = snapshot.candidateBackgroundAlpha,
            candidateBackgroundAlphaLight = snapshot.candidateBackgroundAlphaLight,
            candidateBackgroundAlphaDark = snapshot.candidateBackgroundAlphaDark,
            candidateBackgroundColorLight = snapshot.candidateBackgroundColorLight,
            candidateBackgroundColorDark = snapshot.candidateBackgroundColorDark,
            candidateBackgroundCorner = snapshot.candidateBackgroundCorner,
            candidateTextColorLight = snapshot.candidateTextColorLight,
            candidateTextColorDark = snapshot.candidateTextColorDark,
            normalCandidateTextColorLight = snapshot.normalCandidateTextColorLight,
            normalCandidateTextColorDark = snapshot.normalCandidateTextColorDark,
            candidateBackgroundLeftMarginDp = snapshot.candidateBackgroundLeftMarginDp,
            normalCandidateBackgroundAlphaLight = snapshot.normalCandidateBackgroundAlphaLight,
            normalCandidateBackgroundAlphaDark = snapshot.normalCandidateBackgroundAlphaDark,
            normalCandidateBackgroundColorLight = snapshot.normalCandidateBackgroundColorLight,
            normalCandidateBackgroundColorDark = snapshot.normalCandidateBackgroundColorDark,
            normalCandidateBackgroundCorner = snapshot.normalCandidateBackgroundCorner,
            normalCandidateBackgroundLeftMarginDp = snapshot.normalCandidateBackgroundLeftMarginDp,
            candidatePinyinLeftMarginDp = snapshot.candidatePinyinLeftMarginDp,
            candidatePinyinTopPaddingDp = snapshot.candidatePinyinTopPaddingDp,
            candidatePinyinBottomPaddingDp = snapshot.candidatePinyinBottomPaddingDp,
            expandedCandidateStyle = snapshot.expandedCandidateStyle,
            toolbarIconBgOpacity = snapshot.toolbarIconBgOpacity,
            appearanceColors = snapshot.appearanceColors,
            disableHotUpdate = snapshot.disableHotUpdate,
            logoEnabled = snapshot.logoEnabled,
            logoHideEnabled = snapshot.logoHideEnabled,
            forcePLogoEnabled = snapshot.forcePLogoEnabled,
            customLogoEnabled = snapshot.customLogoEnabled,
            customLogoPath = snapshot.customLogoPath,
            customLogoName = snapshot.customLogoName,
            panelHideEnabled = snapshot.panelHideEnabled,
            systemFontEnabled = snapshot.systemFontEnabled,
            customFontEnabled = snapshot.customFontEnabled,
            customFontPath = snapshot.customFontPath,
            customFontName = snapshot.customFontName,
            textOffsetX = snapshot.textOffsetX,
            textOffsetY = snapshot.textOffsetY
        )
    }

    fun save(
        context: Context,
        lightColor: Int,
        darkColor: Int,
        backgroundColorCount: Int = DEFAULT_BACKGROUND_COLOR_COUNT,
        backgroundGradientType: Int = DEFAULT_BACKGROUND_GRADIENT_TYPE,
        backgroundGradientEffect: Int = DEFAULT_BACKGROUND_GRADIENT_EFFECT,
        backgroundGradientAngle: Int = angleForGradientType(backgroundGradientType),
        backgroundGradientCenterX: Int = DEFAULT_BACKGROUND_GRADIENT_CENTER_X,
        backgroundGradientCenterY: Int = DEFAULT_BACKGROUND_GRADIENT_CENTER_Y,
        backgroundGradientRadius: Int = DEFAULT_BACKGROUND_GRADIENT_RADIUS,
        backgroundGradientBalance: Int = DEFAULT_BACKGROUND_GRADIENT_BALANCE,
        lightColor2: Int = lightColor,
        lightColor3: Int = lightColor,
        darkColor2: Int = darkColor,
        darkColor3: Int = darkColor,
        backgroundWallpaperEnabled: Boolean = DEFAULT_BACKGROUND_WALLPAPER_ENABLED,
        backgroundWallpaperPath: String = DEFAULT_BACKGROUND_WALLPAPER_PATH,
        backgroundWallpaperName: String = DEFAULT_BACKGROUND_WALLPAPER_NAME,
        backgroundWallpaperAlpha: Int = DEFAULT_BACKGROUND_WALLPAPER_ALPHA,
        backgroundWallpaperClipboardEnabled: Boolean = DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED,
        backgroundWallpaperClipboardPath: String = DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_PATH,
        backgroundWallpaperClipboardName: String = DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_NAME,
        backgroundWallpaperEmojiEnabled: Boolean = DEFAULT_BACKGROUND_WALLPAPER_EMOJI_ENABLED,
        backgroundWallpaperEmojiPath: String = DEFAULT_BACKGROUND_WALLPAPER_EMOJI_PATH,
        backgroundWallpaperEmojiName: String = DEFAULT_BACKGROUND_WALLPAPER_EMOJI_NAME,
        blurRadius: Int,
        cornerRadius: Int,
        keyCornerRadius: Int,
        edgeHighlightEnabled: Boolean,
        edgeHighlightIntensity: Int,
        candidateBackgroundAlpha: Int,
        candidateBackgroundAlphaLight: Int = candidateBackgroundAlpha,
        candidateBackgroundAlphaDark: Int = candidateBackgroundAlpha,
        candidateBackgroundColorLight: Int = DEFAULT_CANDIDATE_BACKGROUND_COLOR_LIGHT,
        candidateBackgroundColorDark: Int = DEFAULT_CANDIDATE_BACKGROUND_COLOR_DARK,
        candidateBackgroundCorner: Float,
        candidateTextColorLight: Int = DEFAULT_CANDIDATE_TEXT_COLOR_LIGHT,
        candidateTextColorDark: Int = DEFAULT_CANDIDATE_TEXT_COLOR_DARK,
        normalCandidateTextColorLight: Int = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
        normalCandidateTextColorDark: Int = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
        candidateBackgroundLeftMarginDp: Int,
        candidatePinyinLeftMarginDp: Int,
        candidatePinyinTopPaddingDp: Int = DEFAULT_CANDIDATE_PINYIN_TOP_PADDING_DP,
        candidatePinyinBottomPaddingDp: Int = DEFAULT_CANDIDATE_PINYIN_BOTTOM_PADDING_DP,
        expandedCandidateStyle: ExpandedCandidateStyle = defaultExpandedCandidateStyle(),
        toolbarIconBgOpacity: Int,
        appearanceColors: Map<String, Int>,
        disableHotUpdate: Boolean = DEFAULT_DISABLE_HOT_UPDATE,
        logoEnabled: Boolean = DEFAULT_LOGO_ENABLED,
        logoHideEnabled: Boolean = DEFAULT_LOGO_HIDE_ENABLED,
        forcePLogoEnabled: Boolean = DEFAULT_FORCE_P_LOGO_ENABLED,
        customLogoEnabled: Boolean = DEFAULT_CUSTOM_LOGO_ENABLED,
        customLogoPath: String = DEFAULT_CUSTOM_LOGO_PATH,
        customLogoName: String = DEFAULT_CUSTOM_LOGO_NAME,
        panelHideEnabled: Boolean = DEFAULT_PANEL_HIDE_ENABLED,
        systemFontEnabled: Boolean = DEFAULT_SYSTEM_FONT_ENABLED,
        customFontEnabled: Boolean = DEFAULT_CUSTOM_FONT_ENABLED,
        customFontPath: String = DEFAULT_CUSTOM_FONT_PATH,
        customFontName: String = DEFAULT_CUSTOM_FONT_NAME,
        textOffsetX: Int = DEFAULT_TEXT_OFFSET_X,
        textOffsetY: Int = DEFAULT_TEXT_OFFSET_Y,
        normalCandidateBackgroundAlphaLight: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
        normalCandidateBackgroundAlphaDark: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK,
        normalCandidateBackgroundColorLight: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
        normalCandidateBackgroundColorDark: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
        normalCandidateBackgroundCorner: Float = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_CORNER,
        normalCandidateBackgroundLeftMarginDp: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP
    ) {
        val prefs = appPreferences(context)
        val sanitizedAppearanceColors = WeTypeAppearanceColorGroups.groups.associate { group ->
            group.id to (appearanceColors[group.id] ?: group.defaultColor)
        }
        saveDirect(
            context = context,
            lightColor = lightColor,
            darkColor = darkColor,
            backgroundColorCount = backgroundColorCount,
            backgroundGradientType = backgroundGradientType,
            backgroundGradientEffect = backgroundGradientEffect,
            backgroundGradientAngle = backgroundGradientAngle,
            backgroundGradientCenterX = backgroundGradientCenterX,
            backgroundGradientCenterY = backgroundGradientCenterY,
            backgroundGradientRadius = backgroundGradientRadius,
            backgroundGradientBalance = backgroundGradientBalance,
            lightColor2 = lightColor2,
            lightColor3 = lightColor3,
            darkColor2 = darkColor2,
            darkColor3 = darkColor3,
            backgroundWallpaperEnabled = backgroundWallpaperEnabled,
            backgroundWallpaperPath = backgroundWallpaperPath,
            backgroundWallpaperName = backgroundWallpaperName,
            backgroundWallpaperAlpha = backgroundWallpaperAlpha,
            backgroundWallpaperClipboardEnabled = backgroundWallpaperClipboardEnabled,
            backgroundWallpaperClipboardPath = backgroundWallpaperClipboardPath,
            backgroundWallpaperClipboardName = backgroundWallpaperClipboardName,
            backgroundWallpaperEmojiEnabled = backgroundWallpaperEmojiEnabled,
            backgroundWallpaperEmojiPath = backgroundWallpaperEmojiPath,
            backgroundWallpaperEmojiName = backgroundWallpaperEmojiName,
            blurRadius = blurRadius,
            cornerRadius = cornerRadius,
            keyCornerRadius = keyCornerRadius,
            edgeHighlightEnabled = edgeHighlightEnabled,
            edgeHighlightIntensity = edgeHighlightIntensity,
            candidateBackgroundAlpha = candidateBackgroundAlpha,
            candidateBackgroundAlphaLight = candidateBackgroundAlphaLight,
            candidateBackgroundAlphaDark = candidateBackgroundAlphaDark,
            candidateBackgroundColorLight = candidateBackgroundColorLight,
            candidateBackgroundColorDark = candidateBackgroundColorDark,
            candidateBackgroundCorner = candidateBackgroundCorner,
            candidateTextColorLight = candidateTextColorLight,
            candidateTextColorDark = candidateTextColorDark,
            normalCandidateTextColorLight = normalCandidateTextColorLight,
            normalCandidateTextColorDark = normalCandidateTextColorDark,
            candidateBackgroundLeftMarginDp = candidateBackgroundLeftMarginDp,
            normalCandidateBackgroundAlphaLight = normalCandidateBackgroundAlphaLight,
            normalCandidateBackgroundAlphaDark = normalCandidateBackgroundAlphaDark,
            normalCandidateBackgroundColorLight = normalCandidateBackgroundColorLight,
            normalCandidateBackgroundColorDark = normalCandidateBackgroundColorDark,
            normalCandidateBackgroundCorner = normalCandidateBackgroundCorner,
            normalCandidateBackgroundLeftMarginDp = normalCandidateBackgroundLeftMarginDp,
            candidatePinyinLeftMarginDp = candidatePinyinLeftMarginDp,
            candidatePinyinTopPaddingDp = candidatePinyinTopPaddingDp,
            candidatePinyinBottomPaddingDp = candidatePinyinBottomPaddingDp,
            expandedCandidateStyle = expandedCandidateStyle,
            toolbarIconBgOpacity = toolbarIconBgOpacity,
            appearanceColors = sanitizedAppearanceColors,
            disableHotUpdate = disableHotUpdate,
            logoEnabled = logoEnabled,
            logoHideEnabled = logoHideEnabled,
            forcePLogoEnabled = forcePLogoEnabled,
            customLogoEnabled = customLogoEnabled,
            customLogoPath = customLogoPath,
            customLogoName = customLogoName,
            panelHideEnabled = panelHideEnabled,
            systemFontEnabled = systemFontEnabled,
            customFontEnabled = customFontEnabled,
            customFontPath = customFontPath,
            customFontName = customFontName,
            textOffsetX = textOffsetX,
            textOffsetY = textOffsetY
        )
    }

    fun getCurrentBackgroundColorXposed(context: Context): Int {
        val snapshot = readSnapshotXposedResolved(context.resources)
        val isDarkMode =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        return if (isDarkMode) snapshot.darkColor else snapshot.lightColor
    }

    fun getCurrentBackgroundColorsXposed(context: Context): IntArray {
        val snapshot = readSnapshotXposedResolved(context.resources)
        val isDarkMode =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        val count = snapshot.backgroundColorCount.coerceIn(1, 3)
        val colors = if (isDarkMode) {
            intArrayOf(snapshot.darkColor, snapshot.darkColor2, snapshot.darkColor3)
        } else {
            intArrayOf(snapshot.lightColor, snapshot.lightColor2, snapshot.lightColor3)
        }
        return colors.copyOfRange(0, count)
    }

    fun getBackgroundGradientTypeXposed(): Int =
        readSnapshotXposed().backgroundGradientType.coerceIn(0, 3)

    fun getBackgroundGradientEffectXposed(): Int =
        readSnapshotXposed().backgroundGradientEffect.coerceIn(0, 4)

    fun getBackgroundGradientAngleXposed(): Int =
        readSnapshotXposed().backgroundGradientAngle.coerceIn(0, 360)

    fun getBackgroundGradientCenterXXposed(): Int =
        readSnapshotXposed().backgroundGradientCenterX.coerceIn(0, 100)

    fun getBackgroundGradientCenterYXposed(): Int =
        readSnapshotXposed().backgroundGradientCenterY.coerceIn(0, 100)

    fun getBackgroundGradientRadiusXposed(): Int =
        readSnapshotXposed().backgroundGradientRadius.coerceIn(20, 200)

    fun getBackgroundGradientBalanceXposed(): Int =
        readSnapshotXposed().backgroundGradientBalance.coerceIn(5, 95)

    fun isBackgroundWallpaperEnabledXposed(): Boolean =
        ModernActionSettings.isBackgroundAppearanceEnabled() &&
            readSnapshotXposed().backgroundWallpaperEnabled &&
            readSnapshotXposed().backgroundWallpaperPath.isNotBlank()

    fun getBackgroundWallpaperPathXposed(): String =
        readSnapshotXposed().backgroundWallpaperPath

    fun isBackgroundWallpaperEnabledXposed(target: String): Boolean {
        if (!ModernActionSettings.isBackgroundAppearanceEnabled()) return false
        val snapshot = readSnapshotXposed()
        return when (target) {
            "clipboard" -> snapshot.backgroundWallpaperClipboardEnabled &&
                snapshot.backgroundWallpaperClipboardPath.isNotBlank()
            "emoji" -> snapshot.backgroundWallpaperEmojiEnabled &&
                snapshot.backgroundWallpaperEmojiPath.isNotBlank()
            else -> snapshot.backgroundWallpaperEnabled &&
                snapshot.backgroundWallpaperPath.isNotBlank()
        }
    }

    fun getBackgroundWallpaperPathXposed(target: String): String {
        val snapshot = readSnapshotXposed()
        return when (target) {
            "clipboard" -> snapshot.backgroundWallpaperClipboardPath
            "emoji" -> snapshot.backgroundWallpaperEmojiPath
            else -> snapshot.backgroundWallpaperPath
        }
    }

    fun getBackgroundWallpaperAlphaXposed(): Int =
        readSnapshotXposed().backgroundWallpaperAlpha.coerceIn(0, 255)

    fun getBlurRadiusXposed(context: Context): Int =
        if (ModernActionSettings.isWindowAppearanceEnabled()) {
            readSnapshotXposed().blurRadius
        } else {
            0
        }

    fun getCornerRadiusXposed(context: Context): Int =
        if (ModernActionSettings.isWindowAppearanceEnabled()) {
            readSnapshotXposed().cornerRadius
        } else {
            DEFAULT_CORNER_RADIUS
        }

    fun getKeyCornerRadiusXposed(): Int =
        if (ModernActionSettings.isKeyToolbarAppearanceEnabled()) {
            readSnapshotXposed().keyCornerRadius
        } else {
            DEFAULT_KEY_CORNER_RADIUS
        }

    fun isEdgeHighlightEnabledXposed(context: Context): Boolean =
        ModernActionSettings.isWindowAppearanceEnabled() &&
            readSnapshotXposed().edgeHighlightEnabled

    fun getEdgeHighlightIntensityXposed(context: Context): Int =
        readSnapshotXposed().edgeHighlightIntensity

    fun getCandidateBackgroundAlphaXposed(): Int =
        readSnapshotXposed().candidateBackgroundAlpha

    fun getCandidateBackgroundAlphaXposed(darkMode: Boolean): Int {
        val snapshot = readSnapshotXposed()
        return if (darkMode) snapshot.candidateBackgroundAlphaDark else snapshot.candidateBackgroundAlphaLight
    }

    fun getCandidateBackgroundAlphaXposed(
        darkMode: Boolean,
        firstCandidate: Boolean
    ): Int = readSnapshotXposed().candidateBackgroundAlpha(darkMode, firstCandidate)

    fun getCandidateBackgroundAlphaXposed(context: Context): Int {
        val isDarkMode =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        return getCandidateBackgroundAlphaXposed(isDarkMode)
    }

    fun getCandidateBackgroundColorXposed(
        darkMode: Boolean,
        resources: Resources? = null
    ): Int {
        val snapshot = readSnapshotXposedResolved(resources)
        return if (darkMode) snapshot.candidateBackgroundColorDark else snapshot.candidateBackgroundColorLight
    }

    fun getCandidateBackgroundColorXposed(
        darkMode: Boolean,
        firstCandidate: Boolean,
        resources: Resources? = null
    ): Int = readSnapshotXposedResolved(resources)
        .candidateBackgroundColor(darkMode, firstCandidate)

    fun getCandidateBackgroundColorXposed(context: Context?, firstCandidate: Boolean): Int {
        val resources = context?.resources ?: Resources.getSystem()
        val snapshot = readSnapshotXposedResolved(resources)
        val isDarkMode = isDarkMode(resources)
        return snapshot.candidateBackgroundColor(isDarkMode, firstCandidate)
    }

    fun getCandidateBackgroundColorXposed(context: Context): Int {
        val snapshot = readSnapshotXposedResolved(context.resources)
        val isDarkMode =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        return if (isDarkMode) snapshot.candidateBackgroundColorDark else snapshot.candidateBackgroundColorLight
    }

    fun getCandidateTextColorXposed(context: Context): Int {
        val snapshot = readSnapshotXposedResolved(context.resources)
        val isDarkMode =
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        return snapshot.candidateTextColorFor(isDarkMode)
    }

    fun getCandidateTextColorXposed(context: Context?, firstCandidate: Boolean): Int {
        return getCandidateTextColorXposed(context?.resources, firstCandidate)
    }

    fun getCandidateTextColorXposed(resources: Resources?, firstCandidate: Boolean): Int {
        val resolvedResources = resources ?: Resources.getSystem()
        val snapshot = readSnapshotXposedResolved(resolvedResources)
        val isDarkMode = isDarkMode(resolvedResources)
        return snapshot.candidateTextColorFor(isDarkMode, firstCandidate)
    }

    fun getCandidateTextColorXposed(
        isDarkMode: Boolean,
        resources: Resources? = null
    ): Int {
        return readSnapshotXposedResolved(resources).candidateTextColorFor(isDarkMode)
    }

    private fun isDarkMode(resources: Resources): Boolean =
        resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES

    private fun Snapshot.candidateTextColorFor(isDarkMode: Boolean): Int {
        return candidateTextColorFor(isDarkMode, firstCandidate = true)
    }

    private fun Snapshot.candidateTextColorFor(isDarkMode: Boolean, firstCandidate: Boolean): Int {
        if (firstCandidate) {
            return if (isDarkMode) candidateTextColorDark else candidateTextColorLight
        }
        return if (isDarkMode) normalCandidateTextColorDark else normalCandidateTextColorLight
    }

    private fun Snapshot.candidateBackgroundAlpha(
        darkMode: Boolean,
        firstCandidate: Boolean
    ): Int {
        if (firstCandidate) {
            return if (darkMode) candidateBackgroundAlphaDark else candidateBackgroundAlphaLight
        }
        return if (darkMode) normalCandidateBackgroundAlphaDark else normalCandidateBackgroundAlphaLight
    }

    private fun Snapshot.candidateBackgroundColor(
        darkMode: Boolean,
        firstCandidate: Boolean
    ): Int {
        if (firstCandidate) {
            return if (darkMode) candidateBackgroundColorDark else candidateBackgroundColorLight
        }
        return if (darkMode) normalCandidateBackgroundColorDark else normalCandidateBackgroundColorLight
    }

    private fun Snapshot.candidateBackgroundCorner(firstCandidate: Boolean): Float =
        if (firstCandidate) candidateBackgroundCorner else normalCandidateBackgroundCorner

    private fun Snapshot.candidateBackgroundLeftMargin(firstCandidate: Boolean): Int =
        if (firstCandidate) candidateBackgroundLeftMarginDp else normalCandidateBackgroundLeftMarginDp

    fun getCandidateBackgroundCornerXposed(): Float =
        readSnapshotXposed().candidateBackgroundCorner

    fun getCandidateBackgroundCornerXposed(firstCandidate: Boolean, resources: Resources? = null): Float =
        readSnapshotXposedResolved(resources).candidateBackgroundCorner(firstCandidate)

    fun getCandidateBackgroundLeftMarginDpXposed(): Int =
        readSnapshotXposed().candidateBackgroundLeftMarginDp

    fun getCandidateBackgroundLeftMarginDpXposed(firstCandidate: Boolean, resources: Resources? = null): Int =
        readSnapshotXposedResolved(resources).candidateBackgroundLeftMargin(firstCandidate)

    fun getToolbarIconBgOpacityXposed(): Int =
        if (ModernActionSettings.isToolbarIconAppearanceEnabled()) {
            readSnapshotXposed().toolbarIconBgOpacity
        } else {
            DEFAULT_TOOLBAR_ICON_BG_OPACITY
        }

    fun getCandidatePinyinLeftMarginDpXposed(): Int =
        readSnapshotXposed().candidatePinyinLeftMarginDp

    fun getCandidatePinyinTopPaddingDpXposed(): Int =
        readSnapshotXposed().candidatePinyinTopPaddingDp

    fun getCandidatePinyinBottomPaddingDpXposed(): Int =
        readSnapshotXposed().candidatePinyinBottomPaddingDp

    fun getExpandedCandidateStyleXposed(context: Context): ExpandedCandidateStyle =
        if (ModernActionSettings.isExpandedCandidateAppearanceEnabled()) {
            readSnapshotXposedResolved(context.resources).expandedCandidateStyle
        }
        else defaultExpandedCandidateStyle()

    fun isDisableHotUpdateXposed(): Boolean = readSnapshotXposed().disableHotUpdate

    fun isAppearanceEnabledXposed(): Boolean = ModernActionSettings.isAppearanceEnabled()

    fun isLogoEnabledXposed(): Boolean {
        if (!ModernActionSettings.isLogoFontAppearanceEnabled()) return true
        val snapshot = readSnapshotXposed()
        return snapshot.logoEnabled && !snapshot.logoHideEnabled
    }

    fun isLogoHideEnabledXposed(): Boolean {
        if (!ModernActionSettings.isLogoFontAppearanceEnabled()) return false
        val snapshot = readSnapshotXposed()
        return !snapshot.logoEnabled || snapshot.logoHideEnabled
    }

    fun isForcePLogoEnabledXposed(): Boolean {
        if (!ModernActionSettings.isLogoFontAppearanceEnabled()) return false
        val snapshot = readSnapshotXposed()
        val customLogoActive = snapshot.customLogoEnabled && snapshot.customLogoPath.isNotBlank()
        return snapshot.logoEnabled &&
            !snapshot.logoHideEnabled &&
            snapshot.forcePLogoEnabled &&
            !customLogoActive
    }

    fun isCustomLogoEnabledXposed(): Boolean {
        if (!ModernActionSettings.isLogoFontAppearanceEnabled()) return false
        val snapshot = readSnapshotXposed()
        return snapshot.logoEnabled &&
            !snapshot.logoHideEnabled &&
            snapshot.customLogoEnabled &&
            snapshot.customLogoPath.isNotBlank()
    }

    fun getCustomLogoPathXposed(): String = readSnapshotXposed().customLogoPath

    fun getCustomLogoNameXposed(): String = readSnapshotXposed().customLogoName

    fun isPanelHideEnabledXposed(): Boolean = readSnapshotXposed().panelHideEnabled
    fun isSystemFontEnabledXposed(): Boolean =
        ModernActionSettings.isLogoFontAppearanceEnabled() && readSnapshotXposed().systemFontEnabled
    fun isCustomFontEnabledXposed(): Boolean =
        ModernActionSettings.isLogoFontAppearanceEnabled() && readSnapshotXposed().customFontEnabled
    fun getCustomFontPathXposed(): String = readSnapshotXposed().customFontPath
    fun getCustomFontNameXposed(): String = readSnapshotXposed().customFontName
    fun getTextOffsetXPxXposed(resources: Resources? = null): Float {
        val dp = readSnapshotXposed().textOffsetX.toFloat()
        return android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_DIP,
            dp,
            (resources ?: Resources.getSystem()).displayMetrics
        )
    }

    fun getTextOffsetYPxXposed(resources: Resources? = null): Float {
        val dp = readSnapshotXposed().textOffsetY.toFloat()
        return android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_DIP,
            dp,
            (resources ?: Resources.getSystem()).displayMetrics
        )
    }

    fun getAppearanceColorXposed(groupId: String, resources: Resources? = null): Int =
        readSnapshotXposedResolved(resources).appearanceColors[groupId]
            ?: WeTypeAppearanceColorGroups.findById(groupId)?.defaultColor
            ?: 0

    fun getAppearanceColorsXposed(resources: Resources? = null): Map<String, Int> =
        readSnapshotXposedResolved(resources).appearanceColors

    fun resolveKeyFillAlphaXposed(resources: Resources? = null): Int {
        val snapshot = readSnapshotXposedResolved(resources)
        val fillGroups = listOf(
            LIGHT_KEY_COLOR_GROUP_ID,
            DARK_KEY_COLOR_GROUP_ID,
            LIGHT_FUNCTION_KEY_COLOR_GROUP_ID,
            DARK_FUNCTION_KEY_COLOR_GROUP_ID,
            LIGHT_SEND_KEY_COLOR_GROUP_ID,
            DARK_SEND_KEY_COLOR_GROUP_ID
        )
        return fillGroups
            .mapNotNull { snapshot.appearanceColors[it]?.let(Color::alpha) }
            .firstOrNull { it in 0..255 }
            ?: 255
    }

    /** Null means that the user did not configure this popup Paint; retain the host value. */
    fun resolvePopupBackgroundArgbXposed(darkMode: Boolean, resources: Resources? = null): Int? {
        if (!ModernActionSettings.isPopupAppearanceEnabled()) return null
        val snapshot = readSnapshotXposedResolved(resources)
        return if (darkMode) {
            snapshot.popupBackgroundDarkArgb
        } else {
            snapshot.popupBackgroundLightArgb
        }
    }

    /** Popup foreground belongs to the host; old text color prefs are ignored for compatibility. */
    fun resolvePopupTextArgbXposed(darkMode: Boolean, role: PopupKeyPaintPolicy.TextRole): Int? {
        return null
    }

    fun resolveLegacyToolbarBackgroundAlphaXposed(): Int? {
        if (!ModernActionSettings.isToolbarIconAppearanceEnabled()) return null
        return readSnapshotXposed().legacyToolbarBackgroundAlpha
    }

    fun resolveToolbarDrawableArgbXposed(
        darkMode: Boolean,
        background: Boolean,
        resources: Resources? = null
    ): Int? {
        if (!ModernActionSettings.isToolbarIconAppearanceEnabled()) return null
        val snapshot = readSnapshotXposedResolved(resources)
        val color = when {
            background && darkMode -> snapshot.toolbarBackgroundDarkArgb
            background -> snapshot.toolbarBackgroundLightArgb
            else -> null
        } ?: return null
        if (!background) return color
        val opacity = snapshot.legacyToolbarBackgroundAlpha ?: return color
        val alpha = (Color.alpha(color) * opacity / 255f).toInt().coerceIn(0, 255)
        return (alpha shl 24) or (color and 0x00FFFFFF)
    }

    private fun resolveOptionalPopupPaintArgb(
        prefs: android.content.SharedPreferences,
        colorKey: String,
        alphaKey: String,
        resources: Resources?
    ): Int? {
        val expressionKey = DynamicColorExpression.expressionKey(colorKey)
        val expression = prefs.all[expressionKey] as? String
        val rawColor = parseDynamicColorExpression(prefs.all[colorKey])
        val alpha = parseDynamicAlphaExpression(prefs.all[alphaKey])
        val color = if (!expression.isNullOrBlank()) {
            DynamicColorExpression.resolveResources(
                resources ?: Resources.getSystem(),
                expression,
                rawColor ?: popupDefaultColor(colorKey) ?: 0
            )
        } else {
            rawColor ?: return null
        }
        if (expression.isNullOrBlank() &&
            popupDefaultColor(colorKey)?.let { default -> color == default } == true &&
            (alpha == null || alpha == 255)
        ) {
            return null
        }
        val resolvedAlpha = alpha ?: Color.alpha(color)
        return (resolvedAlpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
    }

    private fun resolveOptionalToolbarPaintArgb(
        prefs: android.content.SharedPreferences,
        colorKey: String,
        alphaKey: String,
        resources: Resources?
    ): Int? {
        val expression = prefs.all[DynamicColorExpression.expressionKey(colorKey)] as? String
        val rawColor = parseDynamicColorExpression(prefs.all[colorKey])
        val color = if (!expression.isNullOrBlank()) {
            DynamicColorExpression.resolveResources(
                resources ?: Resources.getSystem(),
                expression,
                rawColor ?: 0
            )
        } else {
            rawColor ?: return null
        }
        val alpha = parseDynamicAlphaExpression(prefs.all[alphaKey]) ?: Color.alpha(color)
        return (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
    }

    private fun Snapshot.resolveXposedPaints(
        resources: Resources?,
        prefs: SharedPreferences?
    ): Snapshot {
        prefs ?: return this
        return copy(
            popupBackgroundLightArgb = resolveOptionalPopupPaintArgb(
                prefs,
                KEY_POPUP_BG_COLOR_LIGHT,
                KEY_POPUP_BG_ALPHA_LIGHT,
                resources
            ),
            popupBackgroundDarkArgb = resolveOptionalPopupPaintArgb(
                prefs,
                KEY_POPUP_BG_COLOR_DARK,
                KEY_POPUP_BG_ALPHA_DARK,
                resources
            ),
            toolbarBackgroundLightArgb = resolveOptionalToolbarPaintArgb(
                prefs,
                KEY_TOOLBAR_ICON_BG_COLOR_LIGHT,
                KEY_TOOLBAR_ICON_BG_ALPHA_LIGHT,
                resources
            ),
            toolbarBackgroundDarkArgb = resolveOptionalToolbarPaintArgb(
                prefs,
                KEY_TOOLBAR_ICON_BG_COLOR_DARK,
                KEY_TOOLBAR_ICON_BG_ALPHA_DARK,
                resources
            ),
            legacyToolbarBackgroundAlpha = parseDynamicAlphaExpression(
                prefs.all[KEY_TOOLBAR_ICON_BG_OPACITY_UI]
            ) ?: parseDynamicAlphaExpression(prefs.all[KEY_TOOLBAR_ICON_BG_OPACITY])
        )
    }

    private fun popupDefaultColor(key: String): Int? = when (key) {
        KEY_POPUP_BG_COLOR_LIGHT -> 0xFFFFFFFF.toInt()
        KEY_POPUP_BG_COLOR_DARK -> 0xFF333333.toInt()
        else -> null
    }

    internal fun parseDynamicColorExpression(raw: Any?): Int? = when (raw) {
        is Int -> raw
        is Long -> raw.toInt()
        is String -> raw.trim().takeIf { it.isNotEmpty() }?.let { expression ->
            runCatching {
                when {
                    expression.startsWith("#") -> Color.parseColor(expression)
                    expression.startsWith("0x", true) -> expression.substring(2).toLong(16).toInt()
                    else -> expression.toLong().toInt()
                }
            }.getOrNull()
        }
        else -> null
    }

    internal fun parseDynamicAlphaExpression(raw: Any?): Int? = when (raw) {
        is Int -> raw.takeIf { it >= 0 }?.coerceIn(0, 255)
        is Long -> raw.toInt().takeIf { it >= 0 }?.coerceIn(0, 255)
        is Float -> if (raw in 0f..1f) (raw * 255f).toInt() else raw.toInt().takeIf { it >= 0 }?.coerceIn(0, 255)
        is String -> raw.trim().takeIf { it.isNotEmpty() }?.let { value ->
            runCatching {
                if (value.endsWith("%")) {
                    (value.dropLast(1).toFloat().coerceIn(0f, 100f) * 2.55f).toInt()
                } else {
                    value.toFloat().let { if (it in 0f..1f) (it * 255f).toInt() else it.toInt().coerceIn(0, 255) }
                }
            }.getOrNull()
        }
        else -> null
    }

    private fun angleForGradientType(type: Int): Int =
        when (type.coerceIn(0, 3)) {
            1 -> 0
            2 -> 45
            3 -> 315
            else -> DEFAULT_BACKGROUND_GRADIENT_ANGLE
        }

    private fun Snapshot.resolveDynamicColorExpressions(
        resources: Resources?,
        prefs: SharedPreferences?
    ): Snapshot {
        fun color(key: String, fallback: Int): Int =
            DynamicColorExpression.resolvePreference(resources, prefs, key, fallback)
        fun color(key: String, uiKey: String, fallback: Int): Int =
            color(uiKey, color(key, fallback))
        return copy(
            lightColor = color(KEY_LIGHT_COLOR, lightColor),
            darkColor = color(KEY_DARK_COLOR, darkColor),
            lightColor2 = color(KEY_LIGHT_COLOR_2, lightColor2),
            lightColor3 = color(KEY_LIGHT_COLOR_3, lightColor3),
            darkColor2 = color(KEY_DARK_COLOR_2, darkColor2),
            darkColor3 = color(KEY_DARK_COLOR_3, darkColor3),
            candidateBackgroundColorLight = color(
                KEY_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                KEY_UI_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                candidateBackgroundColorLight
            ),
            candidateBackgroundColorDark = color(
                KEY_CANDIDATE_BACKGROUND_COLOR_DARK,
                KEY_UI_CANDIDATE_BACKGROUND_COLOR_DARK,
                candidateBackgroundColorDark
            ),
            normalCandidateBackgroundColorLight = color(
                KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                normalCandidateBackgroundColorLight
            ),
            normalCandidateBackgroundColorDark = color(
                KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
                normalCandidateBackgroundColorDark
            ),
            candidateTextColorLight = color(KEY_CANDIDATE_TEXT_COLOR_LIGHT, candidateTextColorLight),
            candidateTextColorDark = color(KEY_CANDIDATE_TEXT_COLOR_DARK, candidateTextColorDark),
            normalCandidateTextColorLight = color(
                KEY_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
                normalCandidateTextColorLight
            ),
            normalCandidateTextColorDark = color(
                KEY_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
                normalCandidateTextColorDark
            ),
            expandedCandidateStyle = resolveExpandedCandidateExpressions(resources, prefs),
            appearanceColors = appearanceColors.mapValues { (id, fallback) ->
                color("$KEY_APPEARANCE_COLOR_PREFIX$id", fallback)
            }
        )
    }

    fun readSnapshot(context: Context): Snapshot {
        val prefs = appPreferences(context)
        return applyHostOriginalDefaults(prefs.toSnapshotOrNull() ?: readSnapshotXposed())
            .resolveRuntimeExpressions(context.resources, prefs)
    }

    private fun readSnapshotXposed(): Snapshot {
        cachedXposedSnapshot?.let { return it }
        synchronized(xposedPrefsLock) {
            cachedXposedSnapshot?.let { return it }

            val modulePrefs = getRemotePrefsLocked()
            val moduleSnapshot = modulePrefs?.loadSnapshotOrNull()
            val resolvedSnapshot = applyHostOriginalDefaults(
                moduleSnapshot ?: defaultSnapshot()
            ).resolveRuntimeExpressions(Resources.getSystem(), modulePrefs)
            cachedXposedSnapshot = resolvedSnapshot
            return resolvedSnapshot
        }
    }

    private fun readSnapshotXposedResolved(resources: Resources?): Snapshot {
        val prefs = synchronized(xposedPrefsLock) { getRemotePrefsLocked() }
        return readSnapshotXposed()
            .resolveRuntimeExpressions(resources, prefs)
    }

    private fun Snapshot.resolveRuntimeExpressions(
        resources: Resources?,
        prefs: SharedPreferences?
    ): Snapshot = resolveDynamicColorExpressions(resources, prefs)
        .resolveXposedPaints(resources, prefs)

    private fun mergeStoredSnapshots(
        primaryPrefs: SharedPreferences?,
        primary: Snapshot?,
        fallbackPrefs: SharedPreferences?,
        fallback: Snapshot?
    ): Snapshot? {
        primary ?: return fallback
        fallback ?: return primary
        primaryPrefs ?: return primary
        fallbackPrefs ?: return primary

        fun shouldUseFallback(key: String): Boolean =
            fallbackPrefs.contains(key) && !primaryPrefs.contains(key)

        fun mergedBoolean(key: String, primaryValue: Boolean, fallbackValue: Boolean): Boolean =
            if (shouldUseFallback(key)) fallbackValue else primaryValue

        fun mergedString(key: String, primaryValue: String, fallbackValue: String): String =
            if (shouldUseFallback(key)) fallbackValue else primaryValue

        fun mergedInt(key: String, primaryValue: Int, fallbackValue: Int): Int =
            if (shouldUseFallback(key)) fallbackValue else primaryValue

        fun mergedFloat(key: String, primaryValue: Float, fallbackValue: Float): Float =
            if (shouldUseFallback(key)) fallbackValue else primaryValue

        return primary.copy(
            appearanceEnabled = mergedBoolean(
                KEY_APPEARANCE_ENABLED,
                primary.appearanceEnabled,
                fallback.appearanceEnabled
            ),
            backgroundWallpaperEnabled = mergedBoolean(
                KEY_BACKGROUND_WALLPAPER_ENABLED,
                primary.backgroundWallpaperEnabled,
                fallback.backgroundWallpaperEnabled
            ),
            backgroundWallpaperPath = mergedString(
                KEY_BACKGROUND_WALLPAPER_PATH,
                primary.backgroundWallpaperPath,
                fallback.backgroundWallpaperPath
            ),
            backgroundWallpaperName = mergedString(
                KEY_BACKGROUND_WALLPAPER_NAME,
                primary.backgroundWallpaperName,
                fallback.backgroundWallpaperName
            ),
            backgroundWallpaperAlpha = mergedInt(
                KEY_BACKGROUND_WALLPAPER_ALPHA,
                primary.backgroundWallpaperAlpha,
                fallback.backgroundWallpaperAlpha
            ),
            backgroundWallpaperClipboardEnabled = mergedBoolean(
                KEY_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED,
                primary.backgroundWallpaperClipboardEnabled,
                fallback.backgroundWallpaperClipboardEnabled
            ),
            backgroundWallpaperClipboardPath = mergedString(
                KEY_BACKGROUND_WALLPAPER_CLIPBOARD_PATH,
                primary.backgroundWallpaperClipboardPath,
                fallback.backgroundWallpaperClipboardPath
            ),
            backgroundWallpaperClipboardName = mergedString(
                KEY_BACKGROUND_WALLPAPER_CLIPBOARD_NAME,
                primary.backgroundWallpaperClipboardName,
                fallback.backgroundWallpaperClipboardName
            ),
            backgroundWallpaperEmojiEnabled = mergedBoolean(
                KEY_BACKGROUND_WALLPAPER_EMOJI_ENABLED,
                primary.backgroundWallpaperEmojiEnabled,
                fallback.backgroundWallpaperEmojiEnabled
            ),
            backgroundWallpaperEmojiPath = mergedString(
                KEY_BACKGROUND_WALLPAPER_EMOJI_PATH,
                primary.backgroundWallpaperEmojiPath,
                fallback.backgroundWallpaperEmojiPath
            ),
            backgroundWallpaperEmojiName = mergedString(
                KEY_BACKGROUND_WALLPAPER_EMOJI_NAME,
                primary.backgroundWallpaperEmojiName,
                fallback.backgroundWallpaperEmojiName
            ),
            candidateBackgroundAlphaLight = mergedInt(
                KEY_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                primary.candidateBackgroundAlphaLight,
                fallback.candidateBackgroundAlphaLight
            ),
            candidateBackgroundAlphaDark = mergedInt(
                KEY_CANDIDATE_BACKGROUND_ALPHA_DARK,
                primary.candidateBackgroundAlphaDark,
                fallback.candidateBackgroundAlphaDark
            ),
            candidateBackgroundColorLight = mergedInt(
                KEY_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                primary.candidateBackgroundColorLight,
                fallback.candidateBackgroundColorLight
            ),
            candidateBackgroundColorDark = mergedInt(
                KEY_CANDIDATE_BACKGROUND_COLOR_DARK,
                primary.candidateBackgroundColorDark,
                fallback.candidateBackgroundColorDark
            ),
            candidateBackgroundCorner = mergedFloat(
                KEY_CANDIDATE_BACKGROUND_CORNER,
                primary.candidateBackgroundCorner,
                fallback.candidateBackgroundCorner
            ),
            candidateBackgroundLeftMarginDp = mergedInt(
                KEY_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                primary.candidateBackgroundLeftMarginDp,
                fallback.candidateBackgroundLeftMarginDp
            ),
            candidateTextColorLight = mergedInt(
                KEY_CANDIDATE_TEXT_COLOR_LIGHT,
                primary.candidateTextColorLight,
                fallback.candidateTextColorLight
            ),
            candidateTextColorDark = mergedInt(
                KEY_CANDIDATE_TEXT_COLOR_DARK,
                primary.candidateTextColorDark,
                fallback.candidateTextColorDark
            ),
            normalCandidateTextColorLight = mergedInt(
                KEY_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
                primary.normalCandidateTextColorLight,
                fallback.normalCandidateTextColorLight
            ),
            normalCandidateTextColorDark = mergedInt(
                KEY_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
                primary.normalCandidateTextColorDark,
                fallback.normalCandidateTextColorDark
            ),
            normalCandidateBackgroundAlphaLight = mergedInt(
                KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                primary.normalCandidateBackgroundAlphaLight,
                fallback.normalCandidateBackgroundAlphaLight
            ),
            normalCandidateBackgroundAlphaDark = mergedInt(
                KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK,
                primary.normalCandidateBackgroundAlphaDark,
                fallback.normalCandidateBackgroundAlphaDark
            ),
            normalCandidateBackgroundColorLight = mergedInt(
                KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                primary.normalCandidateBackgroundColorLight,
                fallback.normalCandidateBackgroundColorLight
            ),
            normalCandidateBackgroundColorDark = mergedInt(
                KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
                primary.normalCandidateBackgroundColorDark,
                fallback.normalCandidateBackgroundColorDark
            ),
            normalCandidateBackgroundCorner = mergedFloat(
                KEY_NORMAL_CANDIDATE_BACKGROUND_CORNER,
                primary.normalCandidateBackgroundCorner,
                fallback.normalCandidateBackgroundCorner
            ),
            normalCandidateBackgroundLeftMarginDp = mergedInt(
                KEY_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                primary.normalCandidateBackgroundLeftMarginDp,
                fallback.normalCandidateBackgroundLeftMarginDp
            ),
            customLogoEnabled = mergedBoolean(
                KEY_CUSTOM_LOGO_ENABLED,
                primary.customLogoEnabled,
                fallback.customLogoEnabled
            ),
            customLogoPath = mergedString(
                KEY_CUSTOM_LOGO_PATH,
                primary.customLogoPath,
                fallback.customLogoPath
            ),
            customLogoName = mergedString(
                KEY_CUSTOM_LOGO_NAME,
                primary.customLogoName,
                fallback.customLogoName
            )
        )
    }

    @Suppress("DEPRECATION")
    private fun appPreferences(context: Context): SharedPreferences {
        return DeviceProtectedPreferences.named(context, PREF_NAME)
    }

    private fun saveDirect(
        context: Context,
        lightColor: Int,
        darkColor: Int,
        backgroundColorCount: Int,
        backgroundGradientType: Int,
        backgroundGradientEffect: Int,
        backgroundGradientAngle: Int,
        backgroundGradientCenterX: Int,
        backgroundGradientCenterY: Int,
        backgroundGradientRadius: Int,
        backgroundGradientBalance: Int,
        lightColor2: Int,
        lightColor3: Int,
        darkColor2: Int,
        darkColor3: Int,
        backgroundWallpaperEnabled: Boolean,
        backgroundWallpaperPath: String,
        backgroundWallpaperName: String,
        backgroundWallpaperAlpha: Int,
        backgroundWallpaperClipboardEnabled: Boolean,
        backgroundWallpaperClipboardPath: String,
        backgroundWallpaperClipboardName: String,
        backgroundWallpaperEmojiEnabled: Boolean,
        backgroundWallpaperEmojiPath: String,
        backgroundWallpaperEmojiName: String,
        blurRadius: Int,
        cornerRadius: Int,
        keyCornerRadius: Int,
        edgeHighlightEnabled: Boolean,
        edgeHighlightIntensity: Int,
        candidateBackgroundAlpha: Int,
        candidateBackgroundAlphaLight: Int,
        candidateBackgroundAlphaDark: Int,
        candidateBackgroundColorLight: Int,
        candidateBackgroundColorDark: Int,
        candidateBackgroundCorner: Float,
        candidateTextColorLight: Int,
        candidateTextColorDark: Int,
        normalCandidateTextColorLight: Int = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
        normalCandidateTextColorDark: Int = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
        candidateBackgroundLeftMarginDp: Int,
        candidatePinyinLeftMarginDp: Int,
        candidatePinyinTopPaddingDp: Int,
        candidatePinyinBottomPaddingDp: Int,
        expandedCandidateStyle: ExpandedCandidateStyle,
        toolbarIconBgOpacity: Int,
        appearanceColors: Map<String, Int>,
        disableHotUpdate: Boolean,
        logoEnabled: Boolean,
        logoHideEnabled: Boolean,
        forcePLogoEnabled: Boolean,
        customLogoEnabled: Boolean,
        customLogoPath: String,
        customLogoName: String,
        panelHideEnabled: Boolean,
        systemFontEnabled: Boolean,
        customFontEnabled: Boolean,
        customFontPath: String,
        customFontName: String,
        textOffsetX: Int,
        textOffsetY: Int,
        normalCandidateBackgroundAlphaLight: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
        normalCandidateBackgroundAlphaDark: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK,
        normalCandidateBackgroundColorLight: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
        normalCandidateBackgroundColorDark: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
        normalCandidateBackgroundCorner: Float = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_CORNER,
        normalCandidateBackgroundLeftMarginDp: Int = DEFAULT_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP
    ) {
        val coercedCandidateBackgroundAlphaLight = candidateBackgroundAlphaLight.coerceIn(0, 255)
        val coercedCandidateBackgroundAlphaDark = candidateBackgroundAlphaDark.coerceIn(0, 255)
        val coercedNormalCandidateBackgroundAlphaLight =
            normalCandidateBackgroundAlphaLight.coerceIn(0, 255)
        val coercedNormalCandidateBackgroundAlphaDark =
            normalCandidateBackgroundAlphaDark.coerceIn(0, 255)
        val editor = appPreferences(context)
            .edit()
            .putInt(KEY_LIGHT_COLOR, lightColor)
            .putInt(KEY_DARK_COLOR, darkColor)
            .putInt(KEY_BACKGROUND_COLOR_COUNT, backgroundColorCount.coerceIn(1, 3))
            .putInt(KEY_BACKGROUND_GRADIENT_TYPE, backgroundGradientType.coerceIn(0, 3))
            .putInt(KEY_BACKGROUND_GRADIENT_EFFECT, backgroundGradientEffect.coerceIn(0, 4))
            .putInt(KEY_BACKGROUND_GRADIENT_ANGLE, backgroundGradientAngle.coerceIn(0, 360))
            .putInt(KEY_BACKGROUND_GRADIENT_CENTER_X, backgroundGradientCenterX.coerceIn(0, 100))
            .putInt(KEY_BACKGROUND_GRADIENT_CENTER_Y, backgroundGradientCenterY.coerceIn(0, 100))
            .putInt(KEY_BACKGROUND_GRADIENT_RADIUS, backgroundGradientRadius.coerceIn(20, 200))
            .putInt(KEY_BACKGROUND_GRADIENT_BALANCE, backgroundGradientBalance.coerceIn(5, 95))
            .putInt(KEY_LIGHT_COLOR_2, lightColor2)
            .putInt(KEY_LIGHT_COLOR_3, lightColor3)
            .putInt(KEY_DARK_COLOR_2, darkColor2)
            .putInt(KEY_DARK_COLOR_3, darkColor3)
            .putBoolean(KEY_BACKGROUND_WALLPAPER_ENABLED, backgroundWallpaperEnabled)
            .putString(KEY_BACKGROUND_WALLPAPER_PATH, backgroundWallpaperPath)
            .putString(KEY_BACKGROUND_WALLPAPER_NAME, backgroundWallpaperName)
            .putInt(KEY_BACKGROUND_WALLPAPER_ALPHA, backgroundWallpaperAlpha.coerceIn(0, 255))
            .putBoolean(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED, backgroundWallpaperClipboardEnabled)
            .putString(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_PATH, backgroundWallpaperClipboardPath)
            .putString(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_NAME, backgroundWallpaperClipboardName)
            .putBoolean(KEY_BACKGROUND_WALLPAPER_EMOJI_ENABLED, backgroundWallpaperEmojiEnabled)
            .putString(KEY_BACKGROUND_WALLPAPER_EMOJI_PATH, backgroundWallpaperEmojiPath)
            .putString(KEY_BACKGROUND_WALLPAPER_EMOJI_NAME, backgroundWallpaperEmojiName)
            .putInt(KEY_BLUR_RADIUS, blurRadius.coerceIn(0, 100))
            .putInt(KEY_CORNER_RADIUS, cornerRadius.coerceIn(0, MAX_CORNER_RADIUS))
            .putInt(KEY_KEY_CORNER_RADIUS, keyCornerRadius.coerceIn(0, MAX_KEY_CORNER_RADIUS))
            .putBoolean(KEY_EDGE_HIGHLIGHT_ENABLED, edgeHighlightEnabled)
            .putInt(KEY_EDGE_HIGHLIGHT_INTENSITY, edgeHighlightIntensity.coerceIn(0, 200))
            .putInt(
                KEY_CANDIDATE_BACKGROUND_ALPHA,
                maxOf(coercedCandidateBackgroundAlphaLight, coercedCandidateBackgroundAlphaDark)
            )
            .putInt(KEY_CANDIDATE_BACKGROUND_ALPHA_LIGHT, coercedCandidateBackgroundAlphaLight)
            .putInt(KEY_CANDIDATE_BACKGROUND_ALPHA_DARK, coercedCandidateBackgroundAlphaDark)
            .putInt(KEY_CANDIDATE_BACKGROUND_COLOR_LIGHT, candidateBackgroundColorLight)
            .putInt(KEY_CANDIDATE_BACKGROUND_COLOR_DARK, candidateBackgroundColorDark)
            .putInt(KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT, coercedNormalCandidateBackgroundAlphaLight)
            .putInt(KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK, coercedNormalCandidateBackgroundAlphaDark)
            .putInt(KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT, normalCandidateBackgroundColorLight)
            .putInt(KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK, normalCandidateBackgroundColorDark)
            .putInt(KEY_CANDIDATE_TEXT_COLOR_LIGHT, candidateTextColorLight)
            .putInt(KEY_CANDIDATE_TEXT_COLOR_DARK, candidateTextColorDark)
            .putInt(KEY_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT, normalCandidateTextColorLight)
            .putInt(KEY_NORMAL_CANDIDATE_TEXT_COLOR_DARK, normalCandidateTextColorDark)
            .putFloat(
                KEY_CANDIDATE_BACKGROUND_CORNER,
                candidateBackgroundCorner.coerceIn(0f, MAX_CANDIDATE_BACKGROUND_CORNER.toFloat())
            )
            .putInt(
                KEY_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                candidateBackgroundLeftMarginDp.coerceIn(0, 64)
            )
            .putFloat(
                KEY_NORMAL_CANDIDATE_BACKGROUND_CORNER,
                normalCandidateBackgroundCorner.coerceIn(
                    0f,
                    MAX_CANDIDATE_BACKGROUND_CORNER.toFloat()
                )
            )
            .putInt(
                KEY_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                normalCandidateBackgroundLeftMarginDp.coerceIn(0, 64)
            )
            .putInt(
                KEY_CANDIDATE_PINYIN_LEFT_MARGIN_DP,
                candidatePinyinLeftMarginDp.coerceIn(0, 64)
            )
            .putInt(
                KEY_CANDIDATE_PINYIN_TOP_PADDING_DP,
                candidatePinyinTopPaddingDp.coerceIn(0, 40)
            )
            .putInt(
                KEY_CANDIDATE_PINYIN_BOTTOM_PADDING_DP,
                candidatePinyinBottomPaddingDp.coerceIn(0, 40)
            )
            .putExpandedSurface(KEY_EXPANDED_ROOT_BG_COLOR_LIGHT, KEY_EXPANDED_ROOT_BG_COLOR_DARK, KEY_EXPANDED_ROOT_BG_ALPHA_LIGHT, KEY_EXPANDED_ROOT_BG_ALPHA_DARK, KEY_EXPANDED_ROOT_BG_CORNER, expandedCandidateStyle.root)
            .putExpandedSurface(KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT, KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK, KEY_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT, KEY_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK, KEY_EXPANDED_PINYIN_RAIL_BG_CORNER, expandedCandidateStyle.pinyinRail)
            .putExpandedSurface(KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT, KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK, KEY_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT, KEY_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK, KEY_EXPANDED_STROKE_NORMAL_BG_CORNER, expandedCandidateStyle.strokeNormal)
            .putExpandedSurface(KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT, KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK, KEY_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT, KEY_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK, KEY_EXPANDED_STROKE_SELECTED_BG_CORNER, expandedCandidateStyle.strokeSelected)
            .putExpandedSurface(KEY_EXPANDED_DELETE_BG_COLOR_LIGHT, KEY_EXPANDED_DELETE_BG_COLOR_DARK, KEY_EXPANDED_DELETE_BG_ALPHA_LIGHT, KEY_EXPANDED_DELETE_BG_ALPHA_DARK, KEY_EXPANDED_DELETE_BG_CORNER, expandedCandidateStyle.deleteKey)
            .putInt(KEY_TOOLBAR_ICON_BG_OPACITY, toolbarIconBgOpacity.coerceIn(0, 255))
            .putBoolean(KEY_DISABLE_HOT_UPDATE, disableHotUpdate)
            .putBoolean(KEY_LOGO_ENABLED, logoEnabled)
            .putBoolean(KEY_LOGO_HIDE_ENABLED, logoHideEnabled)
            .putBoolean(KEY_FORCE_P_LOGO_ENABLED, forcePLogoEnabled)
            .putBoolean(KEY_CUSTOM_LOGO_ENABLED, customLogoEnabled)
            .putString(KEY_CUSTOM_LOGO_PATH, customLogoPath)
            .putString(KEY_CUSTOM_LOGO_NAME, customLogoName)
            .putBoolean(KEY_PANEL_HIDE_ENABLED, panelHideEnabled)
            .putBoolean(KEY_SYSTEM_FONT_ENABLED, systemFontEnabled)
            .putBoolean(KEY_CUSTOM_FONT_ENABLED, customFontEnabled)
            .putString(KEY_CUSTOM_FONT_PATH, customFontPath)
            .putString(KEY_CUSTOM_FONT_NAME, customFontName)
            .putInt(KEY_TEXT_OFFSET_X, textOffsetX.coerceIn(-20, 20))
            .putInt(KEY_TEXT_OFFSET_Y, textOffsetY.coerceIn(-20, 20))
            .putBoolean(KEY_KEY_OPACITY_MIGRATED, true)
            .remove(KEY_KEY_OPACITY)
        WeTypeAppearanceColorGroups.groups.forEach { group ->
            editor.putInt(
                "$KEY_APPEARANCE_COLOR_PREFIX${group.id}",
                appearanceColors[group.id] ?: group.defaultColor
            )
        }
        WeTypeAppearanceColorGroups.obsoleteGroupIds.forEach { groupId ->
            editor.remove("$KEY_APPEARANCE_COLOR_PREFIX$groupId")
        }
        editor.commit()
        val committedPrefs = appPreferences(context)
        cachedXposedSnapshot = Snapshot(
            appearanceEnabled = committedPrefs.getBoolean(KEY_APPEARANCE_ENABLED, true),
            lightColor = lightColor,
            darkColor = darkColor,
            backgroundColorCount = backgroundColorCount.coerceIn(1, 3),
            backgroundGradientType = backgroundGradientType.coerceIn(0, 3),
            backgroundGradientEffect = backgroundGradientEffect.coerceIn(0, 4),
            backgroundGradientAngle = backgroundGradientAngle.coerceIn(0, 360),
            backgroundGradientCenterX = backgroundGradientCenterX.coerceIn(0, 100),
            backgroundGradientCenterY = backgroundGradientCenterY.coerceIn(0, 100),
            backgroundGradientRadius = backgroundGradientRadius.coerceIn(20, 200),
            backgroundGradientBalance = backgroundGradientBalance.coerceIn(5, 95),
            lightColor2 = lightColor2,
            lightColor3 = lightColor3,
            darkColor2 = darkColor2,
            darkColor3 = darkColor3,
            backgroundWallpaperEnabled = backgroundWallpaperEnabled,
            backgroundWallpaperPath = backgroundWallpaperPath,
            backgroundWallpaperName = backgroundWallpaperName,
            backgroundWallpaperAlpha = backgroundWallpaperAlpha.coerceIn(0, 255),
            backgroundWallpaperClipboardEnabled = backgroundWallpaperClipboardEnabled,
            backgroundWallpaperClipboardPath = backgroundWallpaperClipboardPath,
            backgroundWallpaperClipboardName = backgroundWallpaperClipboardName,
            backgroundWallpaperEmojiEnabled = backgroundWallpaperEmojiEnabled,
            backgroundWallpaperEmojiPath = backgroundWallpaperEmojiPath,
            backgroundWallpaperEmojiName = backgroundWallpaperEmojiName,
            blurRadius = blurRadius.coerceIn(0, 100),
            cornerRadius = cornerRadius.coerceIn(0, MAX_CORNER_RADIUS),
            keyCornerRadius = keyCornerRadius.coerceIn(0, MAX_KEY_CORNER_RADIUS),
            edgeHighlightEnabled = edgeHighlightEnabled,
            edgeHighlightIntensity = edgeHighlightIntensity.coerceIn(0, 200),
            candidateBackgroundAlpha = maxOf(
                coercedCandidateBackgroundAlphaLight,
                coercedCandidateBackgroundAlphaDark
            ),
            candidateBackgroundAlphaLight = coercedCandidateBackgroundAlphaLight,
            candidateBackgroundAlphaDark = coercedCandidateBackgroundAlphaDark,
            candidateBackgroundColorLight = candidateBackgroundColorLight,
            candidateBackgroundColorDark = candidateBackgroundColorDark,
            normalCandidateBackgroundAlphaLight = coercedNormalCandidateBackgroundAlphaLight,
            normalCandidateBackgroundAlphaDark = coercedNormalCandidateBackgroundAlphaDark,
            normalCandidateBackgroundColorLight = normalCandidateBackgroundColorLight,
            normalCandidateBackgroundColorDark = normalCandidateBackgroundColorDark,
            candidateTextColorLight = candidateTextColorLight,
            candidateTextColorDark = candidateTextColorDark,
            normalCandidateTextColorLight = normalCandidateTextColorLight,
            normalCandidateTextColorDark = normalCandidateTextColorDark,
            candidateBackgroundCorner = candidateBackgroundCorner.coerceIn(
                0f,
                MAX_CANDIDATE_BACKGROUND_CORNER.toFloat()
            ),
            candidateBackgroundLeftMarginDp = candidateBackgroundLeftMarginDp.coerceIn(0, 64),
            normalCandidateBackgroundCorner = normalCandidateBackgroundCorner.coerceIn(
                0f,
                MAX_CANDIDATE_BACKGROUND_CORNER.toFloat()
            ),
            normalCandidateBackgroundLeftMarginDp = normalCandidateBackgroundLeftMarginDp.coerceIn(0, 64),
            candidatePinyinLeftMarginDp = candidatePinyinLeftMarginDp.coerceIn(0, 64),
            candidatePinyinTopPaddingDp = candidatePinyinTopPaddingDp.coerceIn(0, 40),
            candidatePinyinBottomPaddingDp = candidatePinyinBottomPaddingDp.coerceIn(0, 40),
            expandedCandidateStyle = expandedCandidateStyle.coerceExpandedCandidateStyle(),
            toolbarIconBgOpacity = toolbarIconBgOpacity.coerceIn(0, 255),
            appearanceColors = WeTypeAppearanceColorGroups.groups.associate { group ->
                group.id to (appearanceColors[group.id] ?: group.defaultColor)
            },
            disableHotUpdate = disableHotUpdate,
            logoEnabled = logoEnabled,
            logoHideEnabled = logoHideEnabled,
            forcePLogoEnabled = forcePLogoEnabled,
            customLogoEnabled = customLogoEnabled,
            customLogoPath = customLogoPath,
            customLogoName = customLogoName,
            panelHideEnabled = panelHideEnabled,
            systemFontEnabled = systemFontEnabled,
            customFontEnabled = customFontEnabled,
            customFontPath = customFontPath,
            customFontName = customFontName,
            textOffsetX = textOffsetX,
            textOffsetY = textOffsetY,
            toolbarBackgroundLightArgb = resolveOptionalToolbarPaintArgb(
                committedPrefs,
                KEY_TOOLBAR_ICON_BG_COLOR_LIGHT,
                KEY_TOOLBAR_ICON_BG_ALPHA_LIGHT,
                context.resources
            ),
            toolbarBackgroundDarkArgb = resolveOptionalToolbarPaintArgb(
                committedPrefs,
                KEY_TOOLBAR_ICON_BG_COLOR_DARK,
                KEY_TOOLBAR_ICON_BG_ALPHA_DARK,
                context.resources
            ),
            legacyToolbarBackgroundAlpha = parseDynamicAlphaExpression(
                committedPrefs.all[KEY_TOOLBAR_ICON_BG_OPACITY_UI]
            ) ?: parseDynamicAlphaExpression(committedPrefs.all[KEY_TOOLBAR_ICON_BG_OPACITY])
        )
    }

    private fun getRemotePrefsLocked(): SharedPreferences? {
        remotePrefs?.let { return it }
        val prefs = HookEnvironment.remotePreferencesOrNull(PREF_NAME) ?: return null
        remotePrefs = prefs
        runCatching {
            prefs.registerOnSharedPreferenceChangeListener(xposedPrefChangeListener)
        }
        return prefs
    }

    private fun SharedPreferences.toSnapshot(): Snapshot {
        fun intSetting(key: String, uiKey: String, fallback: Int): Int {
            if (contains(uiKey)) {
                return runCatching { getInt(uiKey, fallback) }.getOrDefault(fallback)
            }
            return runCatching { getInt(key, fallback) }.getOrDefault(fallback)
        }
        fun floatSetting(key: String, uiKey: String, fallback: Float): Float {
            if (contains(uiKey)) {
                return runCatching { getInt(uiKey, fallback.toInt()).toFloat() }
                    .getOrElse { runCatching { getFloat(uiKey, fallback) }.getOrDefault(fallback) }
            }
            return runCatching { getFloat(key, fallback) }
                .getOrElse { runCatching { getInt(key, fallback.toInt()).toFloat() }.getOrDefault(fallback) }
        }
        val shouldMigrateLegacyKeyOpacity = contains(KEY_KEY_OPACITY) &&
            !getBoolean(KEY_KEY_OPACITY_MIGRATED, false)
        val legacyKeyOpacity = if (shouldMigrateLegacyKeyOpacity) {
            getInt(KEY_KEY_OPACITY, 255).coerceIn(0, 255)
        } else {
            null
        }
        return Snapshot(
            appearanceEnabled = getBoolean(KEY_APPEARANCE_ENABLED, true),
            lightColor = getInt(KEY_LIGHT_COLOR, DEFAULT_LIGHT_COLOR),
            darkColor = getInt(KEY_DARK_COLOR, DEFAULT_DARK_COLOR),
            backgroundColorCount = getInt(KEY_BACKGROUND_COLOR_COUNT, DEFAULT_BACKGROUND_COLOR_COUNT).coerceIn(1, 3),
            backgroundGradientType = getInt(KEY_BACKGROUND_GRADIENT_TYPE, DEFAULT_BACKGROUND_GRADIENT_TYPE).coerceIn(0, 3),
            backgroundGradientEffect = getInt(KEY_BACKGROUND_GRADIENT_EFFECT, DEFAULT_BACKGROUND_GRADIENT_EFFECT).coerceIn(0, 4),
            backgroundGradientAngle = if (contains(KEY_BACKGROUND_GRADIENT_ANGLE)) {
                getInt(KEY_BACKGROUND_GRADIENT_ANGLE, DEFAULT_BACKGROUND_GRADIENT_ANGLE).coerceIn(0, 360)
            } else {
                angleForGradientType(getInt(KEY_BACKGROUND_GRADIENT_TYPE, DEFAULT_BACKGROUND_GRADIENT_TYPE))
            },
            backgroundGradientCenterX = getInt(KEY_BACKGROUND_GRADIENT_CENTER_X, DEFAULT_BACKGROUND_GRADIENT_CENTER_X).coerceIn(0, 100),
            backgroundGradientCenterY = getInt(KEY_BACKGROUND_GRADIENT_CENTER_Y, DEFAULT_BACKGROUND_GRADIENT_CENTER_Y).coerceIn(0, 100),
            backgroundGradientRadius = getInt(KEY_BACKGROUND_GRADIENT_RADIUS, DEFAULT_BACKGROUND_GRADIENT_RADIUS).coerceIn(20, 200),
            backgroundGradientBalance = getInt(KEY_BACKGROUND_GRADIENT_BALANCE, DEFAULT_BACKGROUND_GRADIENT_BALANCE).coerceIn(5, 95),
            lightColor2 = getInt(KEY_LIGHT_COLOR_2, getInt(KEY_LIGHT_COLOR, DEFAULT_LIGHT_COLOR)),
            lightColor3 = getInt(KEY_LIGHT_COLOR_3, getInt(KEY_LIGHT_COLOR, DEFAULT_LIGHT_COLOR)),
            darkColor2 = getInt(KEY_DARK_COLOR_2, getInt(KEY_DARK_COLOR, DEFAULT_DARK_COLOR)),
            darkColor3 = getInt(KEY_DARK_COLOR_3, getInt(KEY_DARK_COLOR, DEFAULT_DARK_COLOR)),
            backgroundWallpaperEnabled = getBoolean(KEY_BACKGROUND_WALLPAPER_ENABLED, DEFAULT_BACKGROUND_WALLPAPER_ENABLED),
            backgroundWallpaperPath = getString(KEY_BACKGROUND_WALLPAPER_PATH, DEFAULT_BACKGROUND_WALLPAPER_PATH) ?: DEFAULT_BACKGROUND_WALLPAPER_PATH,
            backgroundWallpaperName = getString(KEY_BACKGROUND_WALLPAPER_NAME, DEFAULT_BACKGROUND_WALLPAPER_NAME) ?: DEFAULT_BACKGROUND_WALLPAPER_NAME,
            backgroundWallpaperAlpha = getInt(KEY_BACKGROUND_WALLPAPER_ALPHA, DEFAULT_BACKGROUND_WALLPAPER_ALPHA).coerceIn(0, 255),
            backgroundWallpaperClipboardEnabled = getBoolean(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED, DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED),
            backgroundWallpaperClipboardPath = getString(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_PATH, DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_PATH) ?: DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_PATH,
            backgroundWallpaperClipboardName = getString(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_NAME, DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_NAME) ?: DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_NAME,
            backgroundWallpaperEmojiEnabled = getBoolean(KEY_BACKGROUND_WALLPAPER_EMOJI_ENABLED, DEFAULT_BACKGROUND_WALLPAPER_EMOJI_ENABLED),
            backgroundWallpaperEmojiPath = getString(KEY_BACKGROUND_WALLPAPER_EMOJI_PATH, DEFAULT_BACKGROUND_WALLPAPER_EMOJI_PATH) ?: DEFAULT_BACKGROUND_WALLPAPER_EMOJI_PATH,
            backgroundWallpaperEmojiName = getString(KEY_BACKGROUND_WALLPAPER_EMOJI_NAME, DEFAULT_BACKGROUND_WALLPAPER_EMOJI_NAME) ?: DEFAULT_BACKGROUND_WALLPAPER_EMOJI_NAME,
            blurRadius = getInt(KEY_BLUR_RADIUS, DEFAULT_BLUR_RADIUS),
            cornerRadius = getInt(KEY_CORNER_RADIUS, DEFAULT_CORNER_RADIUS)
                .coerceIn(0, MAX_CORNER_RADIUS),
            keyCornerRadius = getInt(KEY_KEY_CORNER_RADIUS, DEFAULT_KEY_CORNER_RADIUS)
                .coerceIn(0, MAX_KEY_CORNER_RADIUS),
            edgeHighlightEnabled = getBoolean(
                KEY_EDGE_HIGHLIGHT_ENABLED,
                DEFAULT_EDGE_HIGHLIGHT_ENABLED
            ),
            edgeHighlightIntensity = getInt(
                KEY_EDGE_HIGHLIGHT_INTENSITY,
                DEFAULT_EDGE_HIGHLIGHT_INTENSITY
            ),
            candidateBackgroundAlpha = getInt(
                KEY_CANDIDATE_BACKGROUND_ALPHA,
                DEFAULT_CANDIDATE_BACKGROUND_ALPHA
            ),
            candidateBackgroundAlphaLight = intSetting(
                KEY_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                KEY_UI_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                getInt(KEY_CANDIDATE_BACKGROUND_ALPHA, DEFAULT_CANDIDATE_BACKGROUND_ALPHA_LIGHT)
            ).coerceIn(0, 255),
            candidateBackgroundAlphaDark = intSetting(
                KEY_CANDIDATE_BACKGROUND_ALPHA_DARK,
                KEY_UI_CANDIDATE_BACKGROUND_ALPHA_DARK,
                getInt(KEY_CANDIDATE_BACKGROUND_ALPHA, DEFAULT_CANDIDATE_BACKGROUND_ALPHA_DARK)
            ).coerceIn(0, 255),
            candidateBackgroundColorLight = intSetting(
                KEY_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                KEY_UI_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                DEFAULT_CANDIDATE_BACKGROUND_COLOR_LIGHT
            ),
            candidateBackgroundColorDark = intSetting(
                KEY_CANDIDATE_BACKGROUND_COLOR_DARK,
                KEY_UI_CANDIDATE_BACKGROUND_COLOR_DARK,
                DEFAULT_CANDIDATE_BACKGROUND_COLOR_DARK
            ),
            normalCandidateBackgroundAlphaLight = intSetting(
                KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                intSetting(
                    KEY_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                    KEY_UI_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
                    DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT
                )
            ).coerceIn(0, 255),
            normalCandidateBackgroundAlphaDark = intSetting(
                KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK,
                intSetting(
                    KEY_CANDIDATE_BACKGROUND_ALPHA_DARK,
                    KEY_UI_CANDIDATE_BACKGROUND_ALPHA_DARK,
                    DEFAULT_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK
                )
            ).coerceIn(0, 255),
            normalCandidateBackgroundColorLight = intSetting(
                KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                intSetting(
                    KEY_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                    KEY_UI_CANDIDATE_BACKGROUND_COLOR_LIGHT,
                    DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT
                )
            ),
            normalCandidateBackgroundColorDark = intSetting(
                KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK,
                intSetting(
                    KEY_CANDIDATE_BACKGROUND_COLOR_DARK,
                    KEY_UI_CANDIDATE_BACKGROUND_COLOR_DARK,
                    DEFAULT_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK
                )
            ),
            candidateTextColorLight = getInt(
                KEY_CANDIDATE_TEXT_COLOR_LIGHT,
                DEFAULT_CANDIDATE_TEXT_COLOR_LIGHT
            ),
            candidateTextColorDark = getInt(
                KEY_CANDIDATE_TEXT_COLOR_DARK,
                DEFAULT_CANDIDATE_TEXT_COLOR_DARK
            ),
            normalCandidateTextColorLight = getInt(
                KEY_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
                getInt(KEY_CANDIDATE_TEXT_COLOR_LIGHT, DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT)
            ),
            normalCandidateTextColorDark = getInt(
                KEY_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
                getInt(KEY_CANDIDATE_TEXT_COLOR_DARK, DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_DARK)
            ),
            candidateBackgroundCorner = floatSetting(
                KEY_CANDIDATE_BACKGROUND_CORNER,
                KEY_UI_CANDIDATE_BACKGROUND_CORNER,
                DEFAULT_CANDIDATE_BACKGROUND_CORNER
            ).coerceIn(0f, MAX_CANDIDATE_BACKGROUND_CORNER.toFloat()),
            candidateBackgroundLeftMarginDp = intSetting(
                KEY_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                KEY_UI_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                DEFAULT_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP
            ).coerceIn(0, 64),
            normalCandidateBackgroundCorner = floatSetting(
                KEY_NORMAL_CANDIDATE_BACKGROUND_CORNER,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_CORNER,
                floatSetting(
                    KEY_CANDIDATE_BACKGROUND_CORNER,
                    KEY_UI_CANDIDATE_BACKGROUND_CORNER,
                    DEFAULT_NORMAL_CANDIDATE_BACKGROUND_CORNER
                )
            ).coerceIn(0f, MAX_CANDIDATE_BACKGROUND_CORNER.toFloat()),
            normalCandidateBackgroundLeftMarginDp = intSetting(
                KEY_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                KEY_UI_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                intSetting(
                    KEY_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                    KEY_UI_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
                    DEFAULT_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP
                )
            ).coerceIn(0, 64),
            candidatePinyinLeftMarginDp = getInt(
                KEY_CANDIDATE_PINYIN_LEFT_MARGIN_DP,
                DEFAULT_CANDIDATE_PINYIN_LEFT_MARGIN_DP
            ).coerceIn(0, 64),
            candidatePinyinTopPaddingDp = getInt(
                KEY_CANDIDATE_PINYIN_TOP_PADDING_DP,
                DEFAULT_CANDIDATE_PINYIN_TOP_PADDING_DP
            ).coerceIn(0, 40),
            candidatePinyinBottomPaddingDp = getInt(
                KEY_CANDIDATE_PINYIN_BOTTOM_PADDING_DP,
                DEFAULT_CANDIDATE_PINYIN_BOTTOM_PADDING_DP
            ).coerceIn(0, 40),
            expandedCandidateStyle = loadExpandedCandidateStyle(),
            toolbarIconBgOpacity = getInt(KEY_TOOLBAR_ICON_BG_OPACITY, DEFAULT_TOOLBAR_ICON_BG_OPACITY).coerceIn(0, 255),
            appearanceColors = WeTypeAppearanceColorGroups.groups.associate { group ->
                val key = "$KEY_APPEARANCE_COLOR_PREFIX${group.id}"
                val fallbackColor = if (legacyKeyOpacity != null) {
                    legacyKeyColorDefaults[group.id] ?: group.defaultColor
                } else {
                    group.defaultColor
                }
                val color = getInt(key, fallbackColor)
                group.id to migrateLegacyKeyOpacity(group, color, legacyKeyOpacity)
            },
            disableHotUpdate = getBoolean(KEY_DISABLE_HOT_UPDATE, DEFAULT_DISABLE_HOT_UPDATE),
            logoEnabled = getBoolean(KEY_LOGO_ENABLED, DEFAULT_LOGO_ENABLED),
            logoHideEnabled = getBoolean(
                KEY_LOGO_HIDE_ENABLED,
                !getBoolean(KEY_LOGO_ENABLED, DEFAULT_LOGO_ENABLED)
            ),
            forcePLogoEnabled = getBoolean(KEY_FORCE_P_LOGO_ENABLED, DEFAULT_FORCE_P_LOGO_ENABLED),
            customLogoEnabled = getBoolean(KEY_CUSTOM_LOGO_ENABLED, DEFAULT_CUSTOM_LOGO_ENABLED),
            customLogoPath = getString(KEY_CUSTOM_LOGO_PATH, DEFAULT_CUSTOM_LOGO_PATH) ?: DEFAULT_CUSTOM_LOGO_PATH,
            customLogoName = getString(KEY_CUSTOM_LOGO_NAME, DEFAULT_CUSTOM_LOGO_NAME) ?: DEFAULT_CUSTOM_LOGO_NAME,
            panelHideEnabled = getBoolean(KEY_PANEL_HIDE_ENABLED, DEFAULT_PANEL_HIDE_ENABLED),
            systemFontEnabled = getBoolean(KEY_SYSTEM_FONT_ENABLED, DEFAULT_SYSTEM_FONT_ENABLED),
            customFontEnabled = getBoolean(KEY_CUSTOM_FONT_ENABLED, DEFAULT_CUSTOM_FONT_ENABLED),
            customFontPath = getString(KEY_CUSTOM_FONT_PATH, DEFAULT_CUSTOM_FONT_PATH) ?: DEFAULT_CUSTOM_FONT_PATH,
            customFontName = getString(KEY_CUSTOM_FONT_NAME, DEFAULT_CUSTOM_FONT_NAME) ?: DEFAULT_CUSTOM_FONT_NAME,
            textOffsetX = getInt(KEY_TEXT_OFFSET_X, DEFAULT_TEXT_OFFSET_X).coerceIn(-20, 20),
            textOffsetY = getInt(KEY_TEXT_OFFSET_Y, DEFAULT_TEXT_OFFSET_Y).coerceIn(-20, 20)
        )
    }

    private fun SharedPreferences.Editor.putExpandedSurface(
        lightKey: String,
        darkKey: String,
        lightAlphaKey: String,
        darkAlphaKey: String,
        cornerKey: String,
        surface: ExpandedCandidateSurface
    ): SharedPreferences.Editor = apply {
        putInt(lightKey, surface.lightColor)
        putInt(darkKey, surface.darkColor)
        putInt(lightAlphaKey, surface.lightAlpha.coerceIn(0, 255))
        putInt(darkAlphaKey, surface.darkAlpha.coerceIn(0, 255))
        putFloat(cornerKey, surface.corner.coerceIn(0f, MAX_EXPANDED_BG_CORNER.toFloat()))
    }

    private fun SharedPreferences.loadExpandedCandidateStyle(): ExpandedCandidateStyle =
        ExpandedCandidateStyle(
            root = loadExpandedSurface(KEY_EXPANDED_ROOT_BG_COLOR_LIGHT, KEY_EXPANDED_ROOT_BG_COLOR_DARK, KEY_EXPANDED_ROOT_BG_ALPHA_LIGHT, KEY_EXPANDED_ROOT_BG_ALPHA_DARK, KEY_EXPANDED_ROOT_BG_CORNER, defaultExpandedCandidateStyle().root),
            pinyinRail = loadExpandedSurface(KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT, KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK, KEY_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT, KEY_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK, KEY_EXPANDED_PINYIN_RAIL_BG_CORNER, defaultExpandedCandidateStyle().pinyinRail),
            strokeNormal = loadExpandedSurface(KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT, KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK, KEY_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT, KEY_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK, KEY_EXPANDED_STROKE_NORMAL_BG_CORNER, defaultExpandedCandidateStyle().strokeNormal),
            strokeSelected = loadExpandedSurface(KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT, KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK, KEY_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT, KEY_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK, KEY_EXPANDED_STROKE_SELECTED_BG_CORNER, defaultExpandedCandidateStyle().strokeSelected),
            deleteKey = loadExpandedSurface(KEY_EXPANDED_DELETE_BG_COLOR_LIGHT, KEY_EXPANDED_DELETE_BG_COLOR_DARK, KEY_EXPANDED_DELETE_BG_ALPHA_LIGHT, KEY_EXPANDED_DELETE_BG_ALPHA_DARK, KEY_EXPANDED_DELETE_BG_CORNER, defaultExpandedCandidateStyle().deleteKey)
        ).coerceExpandedCandidateStyle()

    private fun SharedPreferences.loadExpandedSurface(
        lightKey: String,
        darkKey: String,
        lightAlphaKey: String,
        darkAlphaKey: String,
        cornerKey: String,
        fallback: ExpandedCandidateSurface
    ): ExpandedCandidateSurface = ExpandedCandidateSurface(
        lightColor = getInt(lightKey, fallback.lightColor),
        darkColor = getInt(darkKey, fallback.darkColor),
        lightAlpha = getInt(lightAlphaKey, fallback.lightAlpha).coerceIn(0, 255),
        darkAlpha = getInt(darkAlphaKey, fallback.darkAlpha).coerceIn(0, 255),
        corner = getFloat(cornerKey, fallback.corner).coerceIn(0f, MAX_EXPANDED_BG_CORNER.toFloat())
    )

    fun defaultExpandedCandidateStyle(): ExpandedCandidateStyle = ExpandedCandidateStyle(
        root = ExpandedCandidateSurface(DEFAULT_EXPANDED_ROOT_BG_COLOR_LIGHT, DEFAULT_EXPANDED_ROOT_BG_COLOR_DARK, DEFAULT_EXPANDED_ROOT_BG_ALPHA_LIGHT, DEFAULT_EXPANDED_ROOT_BG_ALPHA_DARK, DEFAULT_EXPANDED_ROOT_BG_CORNER.toFloat()),
        pinyinRail = ExpandedCandidateSurface(DEFAULT_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT, DEFAULT_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK, DEFAULT_EXPANDED_PINYIN_RAIL_BG_ALPHA_LIGHT, DEFAULT_EXPANDED_PINYIN_RAIL_BG_ALPHA_DARK, DEFAULT_EXPANDED_PINYIN_RAIL_BG_CORNER.toFloat()),
        strokeNormal = ExpandedCandidateSurface(DEFAULT_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT, DEFAULT_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK, DEFAULT_EXPANDED_STROKE_NORMAL_BG_ALPHA_LIGHT, DEFAULT_EXPANDED_STROKE_NORMAL_BG_ALPHA_DARK, DEFAULT_EXPANDED_STROKE_NORMAL_BG_CORNER.toFloat()),
        strokeSelected = ExpandedCandidateSurface(DEFAULT_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT, DEFAULT_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK, DEFAULT_EXPANDED_STROKE_SELECTED_BG_ALPHA_LIGHT, DEFAULT_EXPANDED_STROKE_SELECTED_BG_ALPHA_DARK, DEFAULT_EXPANDED_STROKE_SELECTED_BG_CORNER.toFloat()),
        deleteKey = ExpandedCandidateSurface(DEFAULT_EXPANDED_DELETE_BG_COLOR_LIGHT, DEFAULT_EXPANDED_DELETE_BG_COLOR_DARK, DEFAULT_EXPANDED_DELETE_BG_ALPHA_LIGHT, DEFAULT_EXPANDED_DELETE_BG_ALPHA_DARK, DEFAULT_EXPANDED_DELETE_BG_CORNER.toFloat())
    )

    private fun ExpandedCandidateStyle.coerceExpandedCandidateStyle(): ExpandedCandidateStyle = copy(
        root = root.coerceExpandedSurface(),
        pinyinRail = pinyinRail.coerceExpandedSurface(),
        strokeNormal = strokeNormal.coerceExpandedSurface(),
        strokeSelected = strokeSelected.coerceExpandedSurface(),
        deleteKey = deleteKey.coerceExpandedSurface()
    )

    private fun ExpandedCandidateSurface.coerceExpandedSurface(): ExpandedCandidateSurface = copy(
        lightAlpha = lightAlpha.coerceIn(0, 255),
        darkAlpha = darkAlpha.coerceIn(0, 255),
        corner = corner.coerceIn(0f, MAX_EXPANDED_BG_CORNER.toFloat())
    )

    private fun Snapshot.resolveExpandedCandidateExpressions(
        resources: Resources?,
        prefs: SharedPreferences?
    ): ExpandedCandidateStyle {
        fun color(key: String, fallback: Int): Int =
            DynamicColorExpression.resolvePreference(resources, prefs, key, fallback)
        fun surface(lightKey: String, darkKey: String, input: ExpandedCandidateSurface): ExpandedCandidateSurface = input.copy(
            lightColor = color(lightKey, input.lightColor),
            darkColor = color(darkKey, input.darkColor)
        )
        return expandedCandidateStyle.copy(
            root = surface(KEY_EXPANDED_ROOT_BG_COLOR_LIGHT, KEY_EXPANDED_ROOT_BG_COLOR_DARK, expandedCandidateStyle.root),
            pinyinRail = surface(KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_LIGHT, KEY_EXPANDED_PINYIN_RAIL_BG_COLOR_DARK, expandedCandidateStyle.pinyinRail),
            strokeNormal = surface(KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_LIGHT, KEY_EXPANDED_STROKE_NORMAL_BG_COLOR_DARK, expandedCandidateStyle.strokeNormal),
            strokeSelected = surface(KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_LIGHT, KEY_EXPANDED_STROKE_SELECTED_BG_COLOR_DARK, expandedCandidateStyle.strokeSelected),
            deleteKey = surface(KEY_EXPANDED_DELETE_BG_COLOR_LIGHT, KEY_EXPANDED_DELETE_BG_COLOR_DARK, expandedCandidateStyle.deleteKey)
        )
    }

    private fun migrateLegacyKeyOpacity(
        group: WeTypeAppearanceColorGroup,
        color: Int,
        legacyKeyOpacity: Int?
    ): Int {
        if (!group.isKeyColorGroup || legacyKeyOpacity == null || Color.alpha(color) != 0xFF) {
            return color
        }
        return (legacyKeyOpacity shl 24) or (color and 0x00FFFFFF)
    }

    private fun SharedPreferences.toSnapshotOrNull(): Snapshot? {
        if (!containsAnyPersistedSetting()) return null
        return toSnapshot()
    }


    private fun applyHostOriginalDefaults(snapshot: Snapshot): Snapshot {
        if (!snapshot.appearanceEnabled) return snapshot
        val host = hostOriginalDefaults ?: return snapshot
        fun replaceIfDefault(value: Int, hostValue: Int, vararg defaults: Int): Int =
            if (defaults.any { value == it }) hostValue else value
        fun replaceKeyFillDefaultButPreserveCustomAlpha(value: Int, hostValue: Int, defaults: List<Int>): Int {
            if (defaults.any { value == it }) return hostValue
            if (defaults.any { (value and 0x00FFFFFF) == (it and 0x00FFFFFF) }) return value
            return value
        }

        val mergedAppearanceColors = WeTypeAppearanceColorGroups.groups.associate { group ->
            val current = snapshot.appearanceColors[group.id] ?: group.defaultColor
            val hostColor = when (group.id) {
                "theme_color" -> host.appearanceColors[group.id] ?: current
                LIGHT_SEND_KEY_COLOR_GROUP_ID,
                DARK_SEND_KEY_COLOR_GROUP_ID -> host.appearanceColors[group.id] ?: group.defaultColor
                else -> host.appearanceColors[group.id] ?: current
            }
            val defaultColors = buildList {
                add(group.defaultColor)
                legacyKeyColorDefaults[group.id]?.let { add(it) }
                when (group.id) {
                    "theme_color" -> {
                        add(SYNC_DEFAULT_BRAND_COLOR)
                        add(0xFF07C160.toInt())
                        add(0xFF23C891.toInt())
                    }
                    LIGHT_KEY_COLOR_GROUP_ID -> add(SYNC_DEFAULT_LIGHT_KEY_COLOR)
                    DARK_KEY_COLOR_GROUP_ID -> add(SYNC_DEFAULT_DARK_KEY_COLOR)
                    LIGHT_FUNCTION_KEY_COLOR_GROUP_ID -> add(SYNC_DEFAULT_LIGHT_KEY_COLOR)
                    DARK_FUNCTION_KEY_COLOR_GROUP_ID -> add(SYNC_DEFAULT_DARK_KEY_COLOR)
                    LIGHT_SEND_KEY_COLOR_GROUP_ID,
                    DARK_SEND_KEY_COLOR_GROUP_ID -> {
                        add(SYNC_DEFAULT_SEND_KEY_COLOR)
                        add(SYNC_DEFAULT_SEND_KEY_COLOR_2)
                        add(0xFF00878D.toInt())
                        add(0xFF07C160.toInt())
                    }
                    LIGHT_KEY_BORDER_COLOR_GROUP_ID,
                    DARK_KEY_BORDER_COLOR_GROUP_ID,
                    LIGHT_KEY_SHADOW_COLOR_GROUP_ID,
                    DARK_KEY_SHADOW_COLOR_GROUP_ID,
                    LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID,
                    DARK_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID,
                    LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID,
                    DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID -> add(0x00000000)
                }
            }
            val merged = if (group.id in setOf(
                    LIGHT_KEY_COLOR_GROUP_ID,
                    DARK_KEY_COLOR_GROUP_ID,
                    LIGHT_FUNCTION_KEY_COLOR_GROUP_ID,
                    DARK_FUNCTION_KEY_COLOR_GROUP_ID,
                    LIGHT_SEND_KEY_COLOR_GROUP_ID,
                    DARK_SEND_KEY_COLOR_GROUP_ID
                )
            ) {
                replaceKeyFillDefaultButPreserveCustomAlpha(current, hostColor, defaultColors)
            } else if (defaultColors.any { current == it }) {
                hostColor
            } else {
                current
            }
            group.id to merged
        }

        return snapshot.copy(
            lightColor = replaceIfDefault(
                snapshot.lightColor,
                host.lightColor,
                DEFAULT_LIGHT_COLOR,
                LEGACY_DEFAULT_LIGHT_COLOR,
                SYNC_DEFAULT_LIGHT_COLOR
            ),
            darkColor = replaceIfDefault(
                snapshot.darkColor,
                host.darkColor,
                DEFAULT_DARK_COLOR,
                LEGACY_DEFAULT_DARK_COLOR,
                SYNC_DEFAULT_DARK_COLOR
            ),
            lightColor2 = replaceIfDefault(
                snapshot.lightColor2,
                host.lightColor2,
                DEFAULT_LIGHT_COLOR,
                LEGACY_DEFAULT_LIGHT_COLOR,
                SYNC_DEFAULT_LIGHT_COLOR
            ),
            lightColor3 = replaceIfDefault(
                snapshot.lightColor3,
                host.lightColor3,
                DEFAULT_LIGHT_COLOR,
                LEGACY_DEFAULT_LIGHT_COLOR,
                SYNC_DEFAULT_LIGHT_COLOR
            ),
            darkColor2 = replaceIfDefault(
                snapshot.darkColor2,
                host.darkColor2,
                DEFAULT_DARK_COLOR,
                LEGACY_DEFAULT_DARK_COLOR,
                SYNC_DEFAULT_DARK_COLOR
            ),
            darkColor3 = replaceIfDefault(
                snapshot.darkColor3,
                host.darkColor3,
                DEFAULT_DARK_COLOR,
                LEGACY_DEFAULT_DARK_COLOR,
                SYNC_DEFAULT_DARK_COLOR
            ),
            candidateBackgroundAlpha = snapshot.candidateBackgroundAlpha,
            candidateBackgroundAlphaLight = snapshot.candidateBackgroundAlphaLight,
            candidateBackgroundAlphaDark = snapshot.candidateBackgroundAlphaDark,
            candidateBackgroundColorLight = snapshot.candidateBackgroundColorLight,
            candidateBackgroundColorDark = snapshot.candidateBackgroundColorDark,
            candidateBackgroundCorner = snapshot.candidateBackgroundCorner,
            normalCandidateBackgroundAlphaLight = snapshot.normalCandidateBackgroundAlphaLight,
            normalCandidateBackgroundAlphaDark = snapshot.normalCandidateBackgroundAlphaDark,
            normalCandidateBackgroundColorLight = snapshot.normalCandidateBackgroundColorLight,
            normalCandidateBackgroundColorDark = snapshot.normalCandidateBackgroundColorDark,
            normalCandidateBackgroundCorner = snapshot.normalCandidateBackgroundCorner,
            candidateTextColorLight = snapshot.candidateTextColorLight,
            candidateTextColorDark = snapshot.candidateTextColorDark,
            normalCandidateTextColorLight = snapshot.normalCandidateTextColorLight,
            normalCandidateTextColorDark = snapshot.normalCandidateTextColorDark,
            appearanceColors = mergedAppearanceColors
        )
    }

    private fun buildHostOriginalDefaults(context: Context): Snapshot? = runCatching {
        val base = defaultSnapshot()
        val brand = resolveHostColor(context, base.appearanceColors["theme_color"] ?: 0xFF07C160.toInt(), "Brand")
        val lightKeyboard = resolveHostColorForMode(context, DEFAULT_LIGHT_COLOR, false, "ime_color_15_light")
        val darkKeyboard = resolveHostColorForMode(context, DEFAULT_DARK_COLOR, true, "ime_color_15_dark")
        val lightCandidate = resolveHostColorForMode(context, lightKeyboard, false, "ime_color_15_light")
        val darkCandidate = resolveHostColorForMode(context, darkKeyboard, true, "ime_color_15_dark")
        val lightKey = resolveHostColorForMode(context, SYNC_DEFAULT_LIGHT_KEY_COLOR, false, "ime_color_12_light")
        val darkKey = resolveHostColorForMode(context, SYNC_DEFAULT_DARK_KEY_COLOR, true, "ime_color_12_dark")
        val lightFunctionKey = resolveHostColorForMode(context, lightKey, false, "ime_color_13_light")
        val darkFunctionKey = resolveHostColorForMode(context, darkKey, true, "ime_color_13_dark")
        val lightSendKey = resolveHostColorForMode(context, brand, false, "ime_color_14_light", "Brand")
        val darkSendKey = resolveHostColorForMode(context, lightSendKey, true, "ime_color_14_dark", "Brand")
        val appearance = base.appearanceColors + mapOf(
            "theme_color" to brand,
            LIGHT_KEY_COLOR_GROUP_ID to lightKey,
            DARK_KEY_COLOR_GROUP_ID to darkKey,
            LIGHT_FUNCTION_KEY_COLOR_GROUP_ID to lightFunctionKey,
            DARK_FUNCTION_KEY_COLOR_GROUP_ID to darkFunctionKey,
            LIGHT_SEND_KEY_COLOR_GROUP_ID to lightSendKey,
            DARK_SEND_KEY_COLOR_GROUP_ID to darkSendKey,
            LIGHT_KEY_BORDER_COLOR_GROUP_ID to 0x00000000,
            DARK_KEY_BORDER_COLOR_GROUP_ID to 0x00000000,
            LIGHT_KEY_SHADOW_COLOR_GROUP_ID to 0x00000000,
            DARK_KEY_SHADOW_COLOR_GROUP_ID to 0x00000000,
            LIGHT_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID to 0x00000000,
            DARK_FUNCTION_KEY_SHADOW_COLOR_GROUP_ID to 0x00000000,
            LIGHT_SEND_KEY_SHADOW_COLOR_GROUP_ID to 0x00000000,
            DARK_SEND_KEY_SHADOW_COLOR_GROUP_ID to 0x00000000
        )
        base.copy(
            lightColor = lightKeyboard,
            darkColor = darkKeyboard,
            lightColor2 = lightKeyboard,
            lightColor3 = lightKeyboard,
            darkColor2 = darkKeyboard,
            darkColor3 = darkKeyboard,
            candidateBackgroundAlpha = maxOf(
                Color.alpha(lightCandidate),
                Color.alpha(darkCandidate),
                0
            ).coerceIn(0, 255),
            candidateBackgroundAlphaLight = Color.alpha(lightCandidate).coerceIn(0, 255),
            candidateBackgroundAlphaDark = Color.alpha(darkCandidate).coerceIn(0, 255),
            candidateBackgroundColorLight = lightCandidate,
            candidateBackgroundColorDark = darkCandidate,
            normalCandidateBackgroundAlphaLight = Color.alpha(lightCandidate).coerceIn(0, 255),
            normalCandidateBackgroundAlphaDark = Color.alpha(darkCandidate).coerceIn(0, 255),
            normalCandidateBackgroundColorLight = lightCandidate,
            normalCandidateBackgroundColorDark = darkCandidate,
            candidateTextColorLight = DEFAULT_CANDIDATE_TEXT_COLOR_LIGHT,
            candidateTextColorDark = DEFAULT_CANDIDATE_TEXT_COLOR_DARK,
            normalCandidateTextColorLight = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
            normalCandidateTextColorDark = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
            appearanceColors = appearance
        )
    }.getOrNull()

    private fun resolveHostColorForMode(
        context: Context,
        fallback: Int,
        darkMode: Boolean,
        vararg names: String
    ): Int {
        val modeContext = runCatching {
            val configuration = Configuration(context.resources.configuration)
            configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                (if (darkMode) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
            context.createConfigurationContext(configuration)
        }.getOrDefault(context)
        return resolveHostColor(modeContext, fallback, *names)
    }

    @Suppress("DEPRECATION")
    private fun resolveHostColor(context: Context, fallback: Int, vararg names: String): Int {
        val resources = context.resources ?: return fallback
        for (name in names) {
            if (name.isBlank()) continue
            val colorId = resources.getIdentifier(name, "color", context.packageName)
            if (colorId != 0) {
                return runCatching { resources.getColor(colorId) }.getOrDefault(fallback)
            }
        }
        return fallback
    }

    private fun defaultSnapshot(): Snapshot = Snapshot(
        appearanceEnabled = true,
        lightColor = DEFAULT_LIGHT_COLOR,
        darkColor = DEFAULT_DARK_COLOR,
        backgroundColorCount = DEFAULT_BACKGROUND_COLOR_COUNT,
        backgroundGradientType = DEFAULT_BACKGROUND_GRADIENT_TYPE,
        backgroundGradientEffect = DEFAULT_BACKGROUND_GRADIENT_EFFECT,
        backgroundGradientAngle = DEFAULT_BACKGROUND_GRADIENT_ANGLE,
        backgroundGradientCenterX = DEFAULT_BACKGROUND_GRADIENT_CENTER_X,
        backgroundGradientCenterY = DEFAULT_BACKGROUND_GRADIENT_CENTER_Y,
        backgroundGradientRadius = DEFAULT_BACKGROUND_GRADIENT_RADIUS,
        backgroundGradientBalance = DEFAULT_BACKGROUND_GRADIENT_BALANCE,
        lightColor2 = DEFAULT_LIGHT_COLOR,
        lightColor3 = DEFAULT_LIGHT_COLOR,
        darkColor2 = DEFAULT_DARK_COLOR,
        darkColor3 = DEFAULT_DARK_COLOR,
        backgroundWallpaperEnabled = DEFAULT_BACKGROUND_WALLPAPER_ENABLED,
        backgroundWallpaperPath = DEFAULT_BACKGROUND_WALLPAPER_PATH,
        backgroundWallpaperName = DEFAULT_BACKGROUND_WALLPAPER_NAME,
        backgroundWallpaperAlpha = DEFAULT_BACKGROUND_WALLPAPER_ALPHA,
        backgroundWallpaperClipboardEnabled = DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED,
        backgroundWallpaperClipboardPath = DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_PATH,
        backgroundWallpaperClipboardName = DEFAULT_BACKGROUND_WALLPAPER_CLIPBOARD_NAME,
        backgroundWallpaperEmojiEnabled = DEFAULT_BACKGROUND_WALLPAPER_EMOJI_ENABLED,
        backgroundWallpaperEmojiPath = DEFAULT_BACKGROUND_WALLPAPER_EMOJI_PATH,
        backgroundWallpaperEmojiName = DEFAULT_BACKGROUND_WALLPAPER_EMOJI_NAME,
        blurRadius = DEFAULT_BLUR_RADIUS,
        cornerRadius = DEFAULT_CORNER_RADIUS,
        keyCornerRadius = DEFAULT_KEY_CORNER_RADIUS,
        edgeHighlightEnabled = DEFAULT_EDGE_HIGHLIGHT_ENABLED,
        edgeHighlightIntensity = DEFAULT_EDGE_HIGHLIGHT_INTENSITY,
        candidateBackgroundAlpha = DEFAULT_CANDIDATE_BACKGROUND_ALPHA,
        candidateBackgroundAlphaLight = DEFAULT_CANDIDATE_BACKGROUND_ALPHA_LIGHT,
        candidateBackgroundAlphaDark = DEFAULT_CANDIDATE_BACKGROUND_ALPHA_DARK,
        candidateBackgroundColorLight = DEFAULT_CANDIDATE_BACKGROUND_COLOR_LIGHT,
        candidateBackgroundColorDark = DEFAULT_CANDIDATE_BACKGROUND_COLOR_DARK,
        candidateBackgroundCorner = DEFAULT_CANDIDATE_BACKGROUND_CORNER,
        candidateTextColorLight = DEFAULT_CANDIDATE_TEXT_COLOR_LIGHT,
        candidateTextColorDark = DEFAULT_CANDIDATE_TEXT_COLOR_DARK,
        normalCandidateTextColorLight = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT,
        normalCandidateTextColorDark = DEFAULT_NORMAL_CANDIDATE_TEXT_COLOR_DARK,
        candidateBackgroundLeftMarginDp = DEFAULT_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP,
        candidatePinyinLeftMarginDp = DEFAULT_CANDIDATE_PINYIN_LEFT_MARGIN_DP,
        candidatePinyinTopPaddingDp = DEFAULT_CANDIDATE_PINYIN_TOP_PADDING_DP,
        candidatePinyinBottomPaddingDp = DEFAULT_CANDIDATE_PINYIN_BOTTOM_PADDING_DP,
        expandedCandidateStyle = defaultExpandedCandidateStyle(),
        toolbarIconBgOpacity = DEFAULT_TOOLBAR_ICON_BG_OPACITY,
        appearanceColors = WeTypeAppearanceColorGroups.defaultColors(),
        disableHotUpdate = DEFAULT_DISABLE_HOT_UPDATE,
        logoEnabled = DEFAULT_LOGO_ENABLED,
        logoHideEnabled = DEFAULT_LOGO_HIDE_ENABLED,
        forcePLogoEnabled = DEFAULT_FORCE_P_LOGO_ENABLED,
        customLogoEnabled = DEFAULT_CUSTOM_LOGO_ENABLED,
        customLogoPath = DEFAULT_CUSTOM_LOGO_PATH,
        customLogoName = DEFAULT_CUSTOM_LOGO_NAME,
        panelHideEnabled = DEFAULT_PANEL_HIDE_ENABLED,
        systemFontEnabled = DEFAULT_SYSTEM_FONT_ENABLED,
        customFontEnabled = DEFAULT_CUSTOM_FONT_ENABLED,
        customFontPath = DEFAULT_CUSTOM_FONT_PATH,
        customFontName = DEFAULT_CUSTOM_FONT_NAME,
        textOffsetX = DEFAULT_TEXT_OFFSET_X,
        textOffsetY = DEFAULT_TEXT_OFFSET_Y
    )

    private fun SharedPreferences.containsAnyPersistedSetting(): Boolean {
        if (contains(KEY_APPEARANCE_ENABLED)) return true
        if (contains(KEY_LIGHT_COLOR) ||
            contains(KEY_DARK_COLOR) ||
            contains(KEY_BACKGROUND_COLOR_COUNT) ||
            contains(KEY_BACKGROUND_GRADIENT_TYPE) ||
            contains(KEY_BACKGROUND_GRADIENT_EFFECT) ||
            contains(KEY_BACKGROUND_GRADIENT_ANGLE) ||
            contains(KEY_BACKGROUND_GRADIENT_CENTER_X) ||
            contains(KEY_BACKGROUND_GRADIENT_CENTER_Y) ||
            contains(KEY_BACKGROUND_GRADIENT_RADIUS) ||
            contains(KEY_BACKGROUND_GRADIENT_BALANCE) ||
            contains(KEY_LIGHT_COLOR_2) ||
            contains(KEY_LIGHT_COLOR_3) ||
            contains(KEY_DARK_COLOR_2) ||
            contains(KEY_DARK_COLOR_3) ||
            contains(KEY_BACKGROUND_WALLPAPER_ENABLED) ||
            contains(KEY_BACKGROUND_WALLPAPER_PATH) ||
            contains(KEY_BACKGROUND_WALLPAPER_NAME) ||
            contains(KEY_BACKGROUND_WALLPAPER_ALPHA) ||
            contains(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_ENABLED) ||
            contains(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_PATH) ||
            contains(KEY_BACKGROUND_WALLPAPER_CLIPBOARD_NAME) ||
            contains(KEY_BACKGROUND_WALLPAPER_EMOJI_ENABLED) ||
            contains(KEY_BACKGROUND_WALLPAPER_EMOJI_PATH) ||
            contains(KEY_BACKGROUND_WALLPAPER_EMOJI_NAME) ||
            contains(KEY_BLUR_RADIUS) ||
            contains(KEY_CORNER_RADIUS) ||
            contains(KEY_KEY_CORNER_RADIUS) ||
            contains(KEY_EDGE_HIGHLIGHT_ENABLED) ||
            contains(KEY_EDGE_HIGHLIGHT_INTENSITY) ||
            contains(KEY_KEY_OPACITY) ||
            contains(KEY_CANDIDATE_BACKGROUND_ALPHA) ||
            contains(KEY_CANDIDATE_BACKGROUND_ALPHA_LIGHT) ||
            contains(KEY_CANDIDATE_BACKGROUND_ALPHA_DARK) ||
            contains(KEY_CANDIDATE_BACKGROUND_COLOR_LIGHT) ||
            contains(KEY_CANDIDATE_BACKGROUND_COLOR_DARK) ||
            contains(KEY_CANDIDATE_BACKGROUND_CORNER) ||
            contains(KEY_UI_CANDIDATE_BACKGROUND_ALPHA_LIGHT) ||
            contains(KEY_UI_CANDIDATE_BACKGROUND_ALPHA_DARK) ||
            contains(KEY_UI_CANDIDATE_BACKGROUND_COLOR_LIGHT) ||
            contains(KEY_UI_CANDIDATE_BACKGROUND_COLOR_DARK) ||
            contains(KEY_UI_CANDIDATE_BACKGROUND_CORNER) ||
            contains(KEY_UI_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP) ||
            contains(KEY_CANDIDATE_TEXT_COLOR_LIGHT) ||
            contains(KEY_CANDIDATE_TEXT_COLOR_DARK) ||
            contains(KEY_NORMAL_CANDIDATE_TEXT_COLOR_LIGHT) ||
            contains(KEY_NORMAL_CANDIDATE_TEXT_COLOR_DARK) ||
            contains(KEY_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP) ||
            contains(KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT) ||
            contains(KEY_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK) ||
            contains(KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT) ||
            contains(KEY_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK) ||
            contains(KEY_NORMAL_CANDIDATE_BACKGROUND_CORNER) ||
            contains(KEY_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP) ||
            contains(KEY_UI_NORMAL_CANDIDATE_BACKGROUND_ALPHA_LIGHT) ||
            contains(KEY_UI_NORMAL_CANDIDATE_BACKGROUND_ALPHA_DARK) ||
            contains(KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_LIGHT) ||
            contains(KEY_UI_NORMAL_CANDIDATE_BACKGROUND_COLOR_DARK) ||
            contains(KEY_UI_NORMAL_CANDIDATE_BACKGROUND_CORNER) ||
            contains(KEY_UI_NORMAL_CANDIDATE_BACKGROUND_LEFT_MARGIN_DP) ||
            contains(KEY_CANDIDATE_PINYIN_LEFT_MARGIN_DP) ||
            contains(KEY_CANDIDATE_PINYIN_TOP_PADDING_DP) ||
            contains(KEY_CANDIDATE_PINYIN_BOTTOM_PADDING_DP) ||
            contains(KEY_TOOLBAR_ICON_BG_OPACITY) ||
            contains(KEY_TOOLBAR_ICON_BG_OPACITY_UI) ||
            contains(KEY_TOOLBAR_ICON_BG_COLOR_LIGHT) ||
            contains(KEY_TOOLBAR_ICON_BG_COLOR_DARK) ||
            contains(KEY_TOOLBAR_ICON_BG_ALPHA_LIGHT) ||
            contains(KEY_TOOLBAR_ICON_BG_ALPHA_DARK) ||
            contains(KEY_DISABLE_HOT_UPDATE) ||
            contains(KEY_LOGO_ENABLED) ||
            contains(KEY_LOGO_HIDE_ENABLED) ||
            contains(KEY_FORCE_P_LOGO_ENABLED) ||
            contains(KEY_CUSTOM_LOGO_ENABLED) ||
            contains(KEY_CUSTOM_LOGO_PATH) ||
            contains(KEY_CUSTOM_LOGO_NAME) ||
            contains(KEY_PANEL_HIDE_ENABLED) ||
            contains(KEY_SYSTEM_FONT_ENABLED) ||
            contains(KEY_CUSTOM_FONT_ENABLED) ||
            contains(KEY_CUSTOM_FONT_PATH) ||
            contains(KEY_CUSTOM_FONT_NAME)
        ) {
            return true
        }
        return WeTypeAppearanceColorGroups.groups.any { group ->
            contains("$KEY_APPEARANCE_COLOR_PREFIX${group.id}")
        }
    }

    private fun SharedPreferences?.loadSnapshotOrNull(): Snapshot? {
        this ?: return null
        return toSnapshotOrNull()
    }
}
