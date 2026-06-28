package com.xposed.wetypehook

import android.app.Activity

internal object WeTypeHostLauncher {
    fun show(activity: Activity) {
        // WeTyper keeps the hook behavior but does not ship the embedded settings UI.
    }
}
