package io.github.muzafferus.alwayshear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import io.github.muzafferus.alwayshear.RecentLog.Reason

/** Regular phone calls, matched by number. Only rings while the call is RINGING (incoming). */
class CallReceiver : BroadcastReceiver() {

    @Suppress("DEPRECATION")
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        when (i.getStringExtra(TelephonyManager.EXTRA_STATE)) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                val number = i.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: return
                val d = Store.digits(number)
                val now = System.currentTimeMillis()
                // Android may report the same ringing call twice.
                if (d == lastDigits && now - lastAt < 10_000L) return
                lastDigits = d
                lastAt = now

                val person = Store.matchNumber(c, number)
                val repeat = person == null && Store.registerCall(c, "PHONE:$d") && Store.settings(c).repeatCallers
                val ring = (person != null || repeat) &&
                    Store.isActive(c) && Store.appEnabled(c, AppGroup.PHONE) &&
                    (LoudAlert.isPlaying || LoudAlert.isSilenced(c))
                val reason = when {
                    !ring -> Reason.NONE
                    person != null -> Reason.PERSON
                    else -> Reason.REPEAT
                }
                RecentLog.add(c, AppGroup.PHONE, number, reason, person?.id.orEmpty())
                if (ring) LoudAlert.start(c, KEY, call = true, sound = LoudAlert.Sound.of(person, true), why = reason.name)
            }
            else -> LoudAlert.stop(KEY) // answered or ended
        }
    }

    companion object {
        const val KEY = "phone-call"
        private var lastDigits = ""
        private var lastAt = 0L
    }
}
