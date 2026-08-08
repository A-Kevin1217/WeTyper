package com.kevcore.wetyper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

public final class HostUpSymbolReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || !ActionConfig.ACTION_HOST_UP_SYMBOLS.equals(intent.getAction())) {
            return;
        }
        Bundle symbols = intent.getBundleExtra(ActionConfig.EXTRA_HOST_UP_SYMBOLS);
        if (symbols == null || symbols.isEmpty()) {
            return;
        }
        SharedPreferences.Editor editor = ActionConfig.hostSymbolPrefs(context).edit();
        for (String key : symbols.keySet()) {
            String value = symbols.getString(key, "");
            if (!value.isEmpty()) {
                editor.putString(key, value);
            }
        }
        editor.apply();
    }
}
