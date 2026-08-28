package com.kevcore.wetyper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;

import com.monet.apptracker.usage.MonetUsageProvider;
import com.xposed.wetypehook.ModuleActivationTracker;

public final class StatusReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null || !ActionConfig.ACTION_HOOK_ACTIVE.equals(intent.getAction())) {
            return;
        }
        // Keep heartbeat writes in the same :hld process as SettingsActivity so the about
        // page observes new SharedPreferences values without a stale process cache.
        SharedPreferences.Editor editor = ActionConfig.statusPrefs(context).edit();
        long bootEpoch = intent.getLongExtra(
                ModuleActivationTracker.EXTRA_HOOK_BOOT_EPOCH,
                System.currentTimeMillis() - SystemClock.elapsedRealtime()
        );
        SharedPreferences status = ActionConfig.statusPrefs(context);
        long storedBootEpoch = status.getLong("hook_boot_epoch", 0L);
        boolean sameBoot = storedBootEpoch > 0L
                && Math.abs(storedBootEpoch - bootEpoch)
                <= ModuleActivationTracker.BOOT_EPOCH_TOLERANCE_MILLIS;
        if (!sameBoot) {
            editor.remove("hook_error_count");
            editor.remove("hook_warning_count");
            editor.remove("hook_healthy");
            editor.remove("last_hook_result");
            editor.remove("last_hook_success_at");
            editor.remove("last_hook_issue_at");
            editor.remove("last_hook_message");
            editor.remove("hook_install_status");
            editor.remove("hook_install_at");
            editor.remove("hook_point");
            editor.remove("hook_target_process");
            editor.remove("hook_target_pid");
            editor.remove("hook_target_uid");
        }
        editor.putLong("hook_boot_epoch", sameBoot ? storedBootEpoch : bootEpoch);
        editor.putLong(ActionConfig.KEY_LAST_ACTIVE_TIME,
                intent.getLongExtra(ActionConfig.KEY_LAST_ACTIVE_TIME, System.currentTimeMillis()));
        editor.putString(ActionConfig.KEY_LAST_ACTIVE_PACKAGE,
                intent.getStringExtra(ActionConfig.KEY_LAST_ACTIVE_PACKAGE));
        editor.putString(ActionConfig.KEY_LAST_ACTIVE_STAGE,
                intent.getStringExtra(ActionConfig.KEY_LAST_ACTIVE_STAGE));
        String result = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_RESULT);
        String framework = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK);
        String frameworkVersion = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK_VERSION);
        String frameworkMode = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK_MODE);
        int frameworkApi = intent.getIntExtra(ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK_API, 0);
        String frameworkCoreVersion = intent.getStringExtra(
                ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK_CORE_VERSION
        );
        long frameworkVersionCode = intent.getLongExtra(
                ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK_VERSION_CODE,
                0L
        );
        long frameworkCoreVersionCode = intent.getLongExtra(
                ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK_CORE_VERSION_CODE,
                0L
        );
        long frameworkProperties = intent.getLongExtra(
                ModuleActivationTracker.EXTRA_HOOK_FRAMEWORK_PROPERTIES,
                0L
        );
        String message = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_ERROR_MESSAGE);
        String phase = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_PHASE);
        String hookPoint = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_POINT);
        String targetProcess = intent.getStringExtra(ModuleActivationTracker.EXTRA_HOOK_PROCESS);
        int targetPid = intent.getIntExtra(ModuleActivationTracker.EXTRA_HOOK_PID, 0);
        int targetUid = intent.getIntExtra(ModuleActivationTracker.EXTRA_HOOK_UID, 0);
        String hostPackage = intent.getStringExtra(ActionConfig.KEY_LAST_ACTIVE_PACKAGE);
        long eventTime = intent.getLongExtra(
                ActionConfig.KEY_LAST_ACTIVE_TIME,
                System.currentTimeMillis()
        );
        if (hostPackage != null && !hostPackage.isEmpty()) {
            editor.putString("hook_host_package", hostPackage);
        }
        if (framework != null && !framework.isEmpty()) {
            editor.putString("hook_framework", framework);
        }
        if (frameworkVersion != null && !frameworkVersion.isEmpty()) {
            editor.putString("hook_framework_version", frameworkVersion);
        }
        if (frameworkMode != null && !frameworkMode.isEmpty()) {
            editor.putString("hook_framework_mode", frameworkMode);
        }
        if (frameworkVersionCode > 0L) {
            editor.putLong("hook_framework_version_code", frameworkVersionCode);
        }
        if (frameworkApi > 0) {
            editor.putInt("hook_framework_api", frameworkApi);
        }
        if (frameworkProperties != 0L) {
            editor.putLong("hook_framework_properties", frameworkProperties);
        }
        if (frameworkCoreVersion != null && !frameworkCoreVersion.isEmpty()) {
            editor.putString("hook_framework_core_version", frameworkCoreVersion);
        }
        if (frameworkCoreVersionCode > 0L) {
            editor.putLong("hook_framework_core_version_code", frameworkCoreVersionCode);
        }
        if (hookPoint != null && !hookPoint.isEmpty()) {
            editor.putString("hook_point", hookPoint);
        }
        if (targetProcess != null && !targetProcess.isEmpty()) {
            editor.putString("hook_target_process", targetProcess);
        }
        if (targetPid > 0) {
            editor.putInt("hook_target_pid", targetPid);
        }
        if (targetUid > 0) {
            editor.putInt("hook_target_uid", targetUid);
        }
        if (ModuleActivationTracker.HOOK_RESULT_SUCCESS.equals(result)) {
            if (ModuleActivationTracker.HOOK_PHASE_INSTALL.equals(phase)) {
                editor.putString("hook_install_status", "success");
                editor.putLong("hook_install_at", eventTime);
            } else {
                // Runtime heartbeats are evidence of a live hook. Keep only the
                // latest timestamp; normal invocations do not become a log stream.
                editor.putBoolean("hook_healthy", true);
                editor.putString("last_hook_result", result);
                editor.putLong("last_hook_success_at", eventTime);
            }
        } else if (ModuleActivationTracker.HOOK_RESULT_ERROR.equals(result) ||
                ModuleActivationTracker.HOOK_RESULT_WARNING.equals(result)) {
            boolean warning = ModuleActivationTracker.HOOK_RESULT_WARNING.equals(result);
            String countKey = warning ? "hook_warning_count" : "hook_error_count";
            editor.putInt(countKey, (sameBoot ? status.getInt(countKey, 0) : 0) + 1);
            editor.putBoolean("hook_healthy", false);
            editor.putString("last_hook_result", result);
            editor.putLong("last_hook_issue_at", eventTime);
            if (ModuleActivationTracker.HOOK_PHASE_INSTALL.equals(phase)) {
                editor.putString("hook_install_status", warning ? "warning" : "failed");
                editor.putLong("hook_install_at", eventTime);
            }
            if (message != null && !message.isEmpty()) {
                editor.putString("last_hook_message", message);
            }
        }
        editor.commit();
        ActionConfig.makePrefsReadable(context);
        MonetUsageProvider.MonetUsageReporter.pingOnce(context.getApplicationContext());
    }
}
