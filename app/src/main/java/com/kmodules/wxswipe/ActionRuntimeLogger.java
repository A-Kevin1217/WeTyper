package com.kevcore.wetyper;

import android.util.Log;

final class ActionRuntimeLogger {
    private static final String TAG = "WeTyperAction";

    private ActionRuntimeLogger() {
    }

    static void log(String message) {
        Log.i(TAG, message == null ? "null" : message);
        PersistentDebugLogger.append("INFO", TAG, message);
    }

    static void log(String message, Throwable throwable) {
        Log.i(TAG, message == null ? "null" : message, throwable);
        PersistentDebugLogger.append("ERROR", TAG, message, throwable);
    }
}
