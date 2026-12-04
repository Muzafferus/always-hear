package io.github.muzafferus.alwayshear

import android.app.Notification
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.muzafferus.alwayshear.RecentLog.Reason

/** Watches notifications of the messaging apps in [AppGroup]. */
class WatchService : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private val lastWhen = HashMap<String, Long>()
    /** Keys of incoming-call notifications currently on screen, so each call is counted once. */
    private val activeCalls = HashSet<String>()
    private val reminders = HashMap<String, Runnable>()

    override fun onListenerConnected() {
        if (Store.settings(this).enabled) KeepAliveService.start(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val group = AppGroup.of(sbn.packageName) ?: return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val conv = ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString().orEmpty()
        val text = listOfNotNull(
            ex.getCharSequence(Notification.EXTRA_TEXT),
            ex.getCharSequence(Notification.EXTRA_BIG_TEXT),
        ).joinToString(" ")
        val isGroupChat = ex.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION)
        val callLike = n.category == Notification.CATEGORY_CALL || n.flags and Notification.FLAG_ONGOING_EVENT != 0

        if (callLike) onCall(sbn, group, title, conv, isGroupChat)
        else onMessage(sbn, group, title, conv, text, isGroupChat)
    }

    private fun onCall(sbn: StatusBarNotification, group: AppGroup, title: String, conv: String, isGroupChat: Boolean) {
        val n = sbn.notification
        // Ring only for INCOMING calls. Outgoing calls and calls in progress stay quiet.
        if (!isIncomingCall(n)) {
            LoudAlert.stop(sbn.key)
            return
        }
        if (!activeCalls.add(sbn.key)) return // an update of a call we already handled
        if (title.isBlank()) return

        val person = if (isGroupChat) null else Store.matchTitle(this, title, conv)
        val s = Store.settings(this)
        val repeat = person == null && !isGroupChat &&
            Store.registerCall(this, "${group.name}:$title") && s.repeatCallers

        val ring = (person != null || repeat) && canRing(group, call = true)
        val reason = when {
            !ring -> Reason.NONE
            person != null -> Reason.PERSON
            else -> Reason.REPEAT
        }
        RecentLog.add(this, group, title, reason, person?.id.orEmpty())
        if (ring) LoudAlert.start(this, sbn.key, call = true, sound = LoudAlert.Sound.of(person, true), why = reason.name)
    }

    private fun onMessage(
        sbn: StatusBarNotification, group: AppGroup, title: String, conv: String, text: String, isGroupChat: Boolean,
    ) {
        val n = sbn.notification
        if (lastWhen[sbn.key] == n.`when`) return // same message posted again
        lastWhen[sbn.key] = n.`when`
        if (title.isBlank()) return
        if (isGroupChat) {
            RecentLog.add(this, group, title)
            return
        }

        val person = Store.matchTitle(this, title, conv)
        val keyword = if (person == null) Store.keywordIn(this, text) else null
        val ring = (person != null || keyword != null) && canRing(group, call = false)
        val reason = when {
            !ring -> Reason.NONE
            person != null -> Reason.PERSON
            else -> Reason.KEYWORD
        }
        RecentLog.add(this, group, title, reason, person?.id ?: keyword.orEmpty())
        if (!ring) return

        LoudAlert.start(this, sbn.key, call = false, sound = LoudAlert.Sound.of(person, false), why = reason.name)
        scheduleReminder(sbn.key, group, title, person?.id, 0)
    }

    /** Common checks: app switched on, not paused, quiet hours, and the phone is actually silenced. */
    private fun canRing(group: AppGroup, call: Boolean): Boolean {
        if (!Store.isActive(this) || !Store.appEnabled(this, group)) return false
        if (!call && Store.isQuietNow(Store.settings(this))) return false
        return LoudAlert.isPlaying || LoudAlert.isSilenced(this)
    }

    private fun scheduleReminder(key: String, group: AppGroup, title: String, personId: String?, count: Int) {
        reminders.remove(key)?.let(handler::removeCallbacks)
        val minutes = Store.settings(this).reminderMinutes
        if (minutes <= 0 || count >= Settings.MAX_REMINDERS) return

        val r = Runnable {
            reminders.remove(key)
            val unread = try { activeNotifications.any { it.key == key } } catch (_: Exception) { false }
            if (!unread) return@Runnable
            if (canRing(group, call = false)) {
                val person = personId?.let { Store.person(this, it) }
                RecentLog.add(this, group, title, Reason.REMINDER, personId.orEmpty())
                LoudAlert.start(this, key, call = false, sound = LoudAlert.Sound.of(person, false), why = "REMINDER")
            }
            scheduleReminder(key, group, title, personId, count + 1)
        }
        reminders[key] = r
        handler.postDelayed(r, minutes * 60_000L)
    }

    /** Uses the CallStyle call type when the app sets it, otherwise the full-screen incoming-call UI. */
    private fun isIncomingCall(n: Notification): Boolean {
        val type = n.extras.getInt(EXTRA_CALL_TYPE, 0)
        if (type != 0) return type == CALL_TYPE_INCOMING
        return n.fullScreenIntent != null
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        LoudAlert.stop(sbn.key)
        activeCalls.remove(sbn.key)
        reminders.remove(sbn.key)?.let(handler::removeCallbacks)
    }

    override fun onListenerDisconnected() {
        reminders.values.forEach(handler::removeCallbacks)
        reminders.clear()
    }

    companion object {
        private const val EXTRA_CALL_TYPE = "android.callType" // Notification.EXTRA_CALL_TYPE
        private const val CALL_TYPE_INCOMING = 1              // CallStyle.CALL_TYPE_INCOMING
    }
}
