package com.kevcore.wetyper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class StatusReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || !ActionConfig.ACTION_HOOK_ACTIVE.equals(intent.getAction())) {
            return;
        }
        SharedPreferences.Editor editor = ActionConfig.prefs(context).edit();
        editor.putLong(ActionConfig.KEY_LAST_ACTIVE_TIME,
                intent.getLongExtra(ActionConfig.KEY_LAST_ACTIVE_TIME, System.currentTimeMillis()));
        editor.putString(ActionConfig.KEY_LAST_ACTIVE_PACKAGE,
                intent.getStringExtra(ActionConfig.KEY_LAST_ACTIVE_PACKAGE));
        editor.putString(ActionConfig.KEY_LAST_ACTIVE_STAGE,
                intent.getStringExtra(ActionConfig.KEY_LAST_ACTIVE_STAGE));
        editor.commit();
        ActionConfig.makePrefsReadable(context);
    }
}
