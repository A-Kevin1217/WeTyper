package com.kevcore.wetyper;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

public final class CustomFontProvider extends ContentProvider {
    static final String AUTHORITY = ActionConfig.MODULE_PACKAGE + ".font-provider";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode != null && mode.indexOf('w') >= 0) {
            throw new FileNotFoundException("Read only");
        }
        if (uri == null) {
            throw new FileNotFoundException("Unknown uri");
        }
        Context context = getContext();
        if (context == null) {
            throw new FileNotFoundException("No context");
        }
        String segment = uri.getLastPathSegment();
        File file;
        if ("custom".equals(segment)) {
            file = resolveCustomFont(context);
        } else if ("wallpaper".equals(segment) || "wallpaper_main".equals(segment)) {
            file = resolveWallpaper(context, ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_PATH);
        } else if ("wallpaper_clipboard".equals(segment)) {
            file = resolveWallpaper(context, ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH);
        } else if ("wallpaper_emoji".equals(segment)) {
            file = resolveWallpaper(context, ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH);
        } else if ("toolbar_logo".equals(segment)) {
            file = resolveToolbarLogo(context);
        } else {
            throw new FileNotFoundException("Unknown uri");
        }
        if (file == null || !file.isFile()) {
            throw new FileNotFoundException("Shared file not found");
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        if (uri == null) {
            return "application/octet-stream";
        }
        String segment = uri.getLastPathSegment();
        Context context = getContext();
        if (context != null) {
            File file = null;
            if ("wallpaper".equals(segment) || "wallpaper_main".equals(segment)) {
                file = resolveWallpaper(context, ActionConfig.KEY_UI_BG_WALLPAPER_MAIN_PATH);
            } else if ("wallpaper_clipboard".equals(segment)) {
                file = resolveWallpaper(context, ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH);
            } else if ("wallpaper_emoji".equals(segment)) {
                file = resolveWallpaper(context, ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH);
            } else if ("toolbar_logo".equals(segment)) {
                file = resolveToolbarLogo(context);
            }
            if (file != null) {
                return mimeForImageName(file.getName());
            }
        }
        if ("wallpaper".equals(segment) || "wallpaper_main".equals(segment)
                || "wallpaper_clipboard".equals(segment) || "wallpaper_emoji".equals(segment)
                || "toolbar_logo".equals(segment)) {
            return "image/*";
        }
        return "font/ttf";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }

    private static File resolveCustomFont(Context context) {
        File fontsDir = new File(context.getFilesDir(), "fonts");
        String savedPath = ActionConfig.prefs(context).getString(
                ActionConfig.KEY_UI_CUSTOM_FONT_PATH,
                ActionConfig.DEFAULT_UI_CUSTOM_FONT_PATH
        );
        File saved = validateFontFile(fontsDir, savedPath);
        return saved != null ? saved : newestAllowedFile(fontsDir, "custom_font", true);
    }

    private static File validateFontFile(File fontsDir, String path) {
        if (path == null || path.length() == 0) {
            return null;
        }
        try {
            File file = new File(path);
            if (!file.isFile() || !isFontName(file.getName())) {
                return null;
            }
            String dirPath = fontsDir.getCanonicalPath();
            String filePath = file.getCanonicalPath();
            if (!filePath.startsWith(dirPath + File.separator)) {
                return null;
            }
            return file;
        } catch (Throwable ignored) {
            return null;
        }
    }


    private static File resolveWallpaper(Context context, String pathKey) {
        File wallpapersDir = new File(context.getFilesDir(), "wallpapers");
        String savedPath = ActionConfig.prefs(context).getString(
                pathKey,
                ActionConfig.DEFAULT_UI_BG_WALLPAPER_PATH
        );
        File saved = validateWallpaperFile(wallpapersDir, savedPath);
        if (saved != null) {
            return saved;
        }
        String prefix;
        if (ActionConfig.KEY_UI_BG_WALLPAPER_CLIPBOARD_PATH.equals(pathKey)) {
            prefix = "keyboard_wallpaper_clipboard";
        } else if (ActionConfig.KEY_UI_BG_WALLPAPER_EMOJI_PATH.equals(pathKey)) {
            prefix = "keyboard_wallpaper_emoji";
        } else {
            prefix = "keyboard_wallpaper_main";
        }
        return newestAllowedFile(wallpapersDir, prefix, false);
    }

    private static File validateWallpaperFile(File wallpapersDir, String path) {
        return validateImageFile(wallpapersDir, path);
    }

    private static File resolveToolbarLogo(Context context) {
        File logosDir = new File(context.getFilesDir(), "logos");
        String savedPath = ActionConfig.prefs(context).getString(
                ActionConfig.KEY_UI_CUSTOM_LOGO_PATH,
                ActionConfig.DEFAULT_UI_CUSTOM_LOGO_PATH
        );
        File saved = validateLogoFile(logosDir, savedPath);
        return saved != null ? saved : newestAllowedFile(logosDir, "toolbar_logo", false);
    }

    private static File newestAllowedFile(File allowedDir, String prefix, boolean font) {
        File[] files = allowedDir.listFiles();
        if (files == null) {
            return null;
        }
        File newest = null;
        for (File file : files) {
            if (!file.isFile() || !file.getName().startsWith(prefix)) {
                continue;
            }
            if (font ? !isFontName(file.getName()) : !isImageName(file.getName())) {
                continue;
            }
            File validated = font
                    ? validateFontFile(allowedDir, file.getAbsolutePath())
                    : validateImageFile(allowedDir, file.getAbsolutePath());
            if (validated != null && (newest == null || validated.lastModified() > newest.lastModified())) {
                newest = validated;
            }
        }
        return newest;
    }

    private static File validateImageFile(File allowedDir, String path) {
        if (path == null || path.length() == 0) {
            return null;
        }
        try {
            File file = new File(path);
            if (!file.isFile() || !isImageName(file.getName())) {
                return null;
            }
            String dirPath = allowedDir.getCanonicalPath();
            String filePath = file.getCanonicalPath();
            if (!filePath.startsWith(dirPath + File.separator)) {
                return null;
            }
            return file;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static File validateLogoFile(File allowedDir, String path) {
        if (path == null || path.length() == 0) {
            return null;
        }
        try {
            File file = new File(path);
            if (!file.isFile() || !isImageName(file.getName())) {
                return null;
            }
            String dirPath = allowedDir.getCanonicalPath();
            String filePath = file.getCanonicalPath();
            if (!filePath.startsWith(dirPath + File.separator)) {
                return null;
            }
            return file;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isFontName(String name) {
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith(".ttf") || lower.endsWith(".otf");
    }

    private static boolean isImageName(String name) {
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith(".png")
                || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".webp")
                || lower.endsWith(".gif");
    }

    private static String mimeForImageName(String name) {
        if (name == null) {
            return "image/*";
        }
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return "image/*";
    }

}
