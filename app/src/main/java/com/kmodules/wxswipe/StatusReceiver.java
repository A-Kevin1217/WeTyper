package com.kevcore.wetyper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import com.monet.apptracker.usage.MonetUsageProvider;

public final class StatusReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || !ActionConfig.ACTION_HOOK_ACTIVE.equals(intent.getAction())) {
            return;
        }
        // This receiver runs in the module's default process while SettingsActivity runs in :hld.
        // Keep heartbeat writes out of the config prefs to avoid stale cross-process commits
        // rewriting swipe_actions.xml with an older/default snapshot.
        SharedPreferences.Editor editor = ActionConfig.statusPrefs(context).edit();
        editor.putLong(ActionConfig.KEY_LAST_ACTIVE_TIME,
                intent.getLongExtra(ActionConfig.KEY_LAST_ACTIVE_TIME, System.currentTimeMillis()));
        editor.putString(ActionConfig.KEY_LAST_ACTIVE_PACKAGE,
                intent.getStringExtra(ActionConfig.KEY_LAST_ACTIVE_PACKAGE));
        editor.putString(ActionConfig.KEY_LAST_ACTIVE_STAGE,
                intent.getStringExtra(ActionConfig.KEY_LAST_ACTIVE_STAGE));
        editor.commit();
        ActionConfig.makePrefsReadable(context);
        MonetUsageProvider.MonetUsageReporter.pingOnce(context.getApplicationContext());
    }
}
