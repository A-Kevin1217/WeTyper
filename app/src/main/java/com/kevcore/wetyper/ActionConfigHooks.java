package com.kevcore.wetyper;

import android.content.Context;
import android.content.SharedPreferences;

/** Small public bridge for hook-side cache resets and effective preference access. */
public final class ActionConfigHooks {
    private ActionConfigHooks() {
    }

    public static SharedPreferences effectiveHookPrefs() {
        SharedPreferences runtime = ActionConfig.runtimeBroadcastPrefs;
        if (runtime != null) {
            return runtime;
        }
        return ActionConfig.hookPrefs;
    }

    public static void forceReloadForHook(Context context) {
        ActionConfig.forceReloadForHook(context);
    }
}
