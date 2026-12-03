package io.github.muzafferus.alwayshear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager

/** Regular phone calls, matched by number. Only rings while the call is RINGING (incoming). */
class CallReceiver : BroadcastReceiver() {

    @Suppress("DEPRECATION")
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        when (i.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                val number = i.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: return
                if (!Prefs.enabled(c) || !Prefs.matchesNumber(c, number)) return
                if (LoudAlert.activeKey == KEY) return
                if (!LoudAlert.isSilenced(c)) return
                LoudAlert.start(c, KEY, call = true)
            }
            else -> LoudAlert.stop(KEY) // answered or ended
        }
    }

    companion object {
        const val KEY = "phone-call"
    }
}
