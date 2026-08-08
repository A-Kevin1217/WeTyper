package com.kevcore.wetyper;

import android.util.Log;

final class ActionRuntimeLogger {
    private static final String TAG = "WeTyperAction";

    private ActionRuntimeLogger() {
    }

    static void log(String message) {
        String text = message == null ? "null" : message;
        Log.i(TAG, text);
        if (com.xposed.wetypehook.xposed.Log.shouldPersist("INFO", text, null)) {
            PersistentDebugLogger.append("INFO", TAG, text);
        }
    }

    static void log(String message, Throwable throwable) {
        String text = message == null ? "null" : message;
        Log.i(TAG, text, throwable);
        if (com.xposed.wetypehook.xposed.Log.shouldPersist("ERROR", text, throwable)) {
            PersistentDebugLogger.append("ERROR", TAG, text, throwable);
        }
    }
}
