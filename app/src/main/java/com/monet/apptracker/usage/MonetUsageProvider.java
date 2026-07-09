package com.monet.apptracker.usage;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class MonetUsageProvider extends ContentProvider {
    private static final String DEFAULT_USAGE_TOKEN = "mau_hPHB_2Suv1V-xBWPjQF49aXtJ_eDzDdSk9sMRAW811PKS_4x";
    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_LAST_PING = "last_ping";
    private static final long PING_INTERVAL_MS = 86_400_000L;
    private static final String PREFS = "monet_apptracker_usage";

    @Override
    public boolean onCreate() {
        Context context = getContext();
        if (context != null) {
            MonetUsageReporter.pingOnce(context.getApplicationContext());
        }
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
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

    public static final class MonetUsageReporter {
        private MonetUsageReporter() {
        }

        public static void pingOnce(final Context context) {
            if (context == null) return;
            final Context appContext = context.getApplicationContext() != null
                    ? context.getApplicationContext()
                    : context;
            final SharedPreferences prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            long now = System.currentTimeMillis();
            if (now - prefs.getLong(KEY_LAST_PING, 0L) < PING_INTERVAL_MS) {
                return;
            }
            prefs.edit().putLong(KEY_LAST_PING, now).apply();
            Thread thread = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        sendPing(appContext, prefs);
                    } catch (Throwable ignored) {
                    }
                }
            }, "MonetUsagePing");
            thread.setDaemon(true);
            thread.start();
        }

        private static void sendPing(Context context, SharedPreferences prefs) throws Exception {
            Bundle metaData = readMetaData(context);
            String token = stringValue(metaData, "monet_usage_token", DEFAULT_USAGE_TOKEN);
            String endpoint = stringValue(
                    metaData,
                    "monet_usage_endpoint",
                    trimSlash(stringValue(metaData, "monet_usage_base_url", "https://monet-apptracker.pages.dev"))
                            + "/api/usage/ping"
            );
            if (token.length() == 0 || !token.startsWith("mau_")) {
                return;
            }

            String deviceId = prefs.getString(KEY_DEVICE_ID, "");
            if (deviceId == null || deviceId.length() < 6) {
                deviceId = UUID.randomUUID().toString();
                prefs.edit().putString(KEY_DEVICE_ID, deviceId).apply();
            }

            JSONObject payload = new JSONObject();
            payload.put("deviceId", deviceId);
            payload.put("packageName", context.getPackageName());
            payload.put("sdk", Build.VERSION.SDK_INT);
            byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);

            HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
            try {
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setRequestProperty("authorization", "Bearer " + token);
                connection.setRequestProperty("content-type", "application/json; charset=utf-8");
                connection.setRequestProperty("accept", "application/json");
                connection.setFixedLengthStreamingMode(body.length);
                OutputStream outputStream = connection.getOutputStream();
                try {
                    outputStream.write(body);
                } finally {
                    outputStream.close();
                }
                int responseCode = connection.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    prefs.edit().putLong(KEY_LAST_PING, System.currentTimeMillis()).apply();
                } else {
                    prefs.edit().putLong(KEY_LAST_PING, 0L).apply();
                }
            } finally {
                connection.disconnect();
            }
        }

        private static Bundle readMetaData(Context context) throws PackageManager.NameNotFoundException {
            ApplicationInfo applicationInfo = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
            return applicationInfo.metaData == null ? new Bundle() : applicationInfo.metaData;
        }

        private static String stringValue(Bundle bundle, String name, String fallback) {
            Object value = bundle.get(name);
            return value == null ? fallback : String.valueOf(value).trim();
        }

        private static String trimSlash(String value) {
            String trimmed = value == null ? "" : value.trim();
            while (trimmed.endsWith("/")) {
                trimmed = trimmed.substring(0, trimmed.length() - 1);
            }
            return trimmed;
        }
    }
}
