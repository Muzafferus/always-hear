package io.github.muzafferus.alwayshear

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Watches WhatsApp, Instagram, Telegram and SMS notifications. */
class WatchService : NotificationListenerService() {

    private val lastWhen = HashMap<String, Long>()

    override fun onListenerConnected() {
        if (Prefs.enabled(this)) KeepAliveService.start(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in WATCHED_APPS) return
        val n = sbn.notification
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val conv = ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString().orEmpty()
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (title.isNotBlank()) RecentLog.add(this, sbn.packageName, title)

        if (!Prefs.enabled(this)) return
        if (ex.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION)) return // group chats are ignored

        val matched = Prefs.matchesText(this, title, text) ||
            (conv.isNotEmpty() && Prefs.matchesText(this, conv, ""))
        if (!matched) return

        val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0
        if (n.category == Notification.CATEGORY_CALL || ongoing) {
            // Ring only for INCOMING calls. Outgoing calls and active calls stay quiet.
            if (!isIncomingCall(n)) {
                LoudAlert.stop(sbn.key)
                return
            }
            if (LoudAlert.activeKey == sbn.key) return
            if (!LoudAlert.isSilenced(this)) return
            LoudAlert.start(this, sbn.key, call = true)
            return
        }

        // Regular message
        if (LoudAlert.activeKey == null && !LoudAlert.isSilenced(this)) return
        if (lastWhen[sbn.key] == n.`when`) return // same message re-posted
        lastWhen[sbn.key] = n.`when`
        LoudAlert.start(this, sbn.key, call = false)
    }

    /** Uses the CallStyle call type when the app sets it, otherwise the full-screen incoming-call UI. */
    private fun isIncomingCall(n: Notification): Boolean {
        val type = n.extras.getInt(EXTRA_CALL_TYPE, 0)
        if (type != 0) return type == CALL_TYPE_INCOMING
        return n.fullScreenIntent != null
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        LoudAlert.stop(sbn.key)
    }

    companion object {
        private const val EXTRA_CALL_TYPE = "android.callType" // Notification.EXTRA_CALL_TYPE
        private const val CALL_TYPE_INCOMING = 1              // CallStyle.CALL_TYPE_INCOMING

        val WATCHED_APPS = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.instagram.android",
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.telegram.messenger.beta",
            "org.telegram.plus",
            "org.thunderdog.challegram",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms",
        )
    }
}
