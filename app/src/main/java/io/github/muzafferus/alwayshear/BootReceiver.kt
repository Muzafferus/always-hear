package io.github.muzafferus.alwayshear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Restarts the foreground service after a reboot or an app update (also runs the v1.2 → v1.3 migration). */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Store.migrate(c)
        if (Store.settings(c).enabled) KeepAliveService.start(c)
    }
}
