package io.github.muzafferus.alwayshear

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import java.text.DateFormat
import java.util.Date

/**
 * Always-on foreground service: Android 17 only allows background audio while one runs.
 * Its notification doubles as a remote control (pause for an hour, resume, stop the sound).
 */
class KeepAliveService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = build(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID, n)
        }
        running = true
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "keepalive"
        private const val ID = 1
        @Volatile private var running = false

        fun start(c: Context) {
            try {
                c.startForegroundService(Intent(c, KeepAliveService::class.java))
            } catch (_: Exception) { }
        }

        fun stop(c: Context) {
            c.stopService(Intent(c, KeepAliveService::class.java))
        }

        /** Redraws the notification after a state change. */
        fun refresh(c: Context) {
            if (!running) return
            try {
                c.getSystemService(NotificationManager::class.java).notify(ID, build(c))
            } catch (_: Exception) { }
        }

        private fun build(c: Context): Notification {
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, c.getString(R.string.service_channel), NotificationManager.IMPORTANCE_MIN).apply {
                    setShowBadge(false)
                }
            )
            val open = PendingIntent.getActivity(
                c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            val s = Store.settings(c)
            val paused = s.pausedUntil > System.currentTimeMillis()
            val until = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.pausedUntil))

            val b = Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_bell)
                .setContentIntent(open)
                .setOngoing(true)
                .setShowWhen(false)

            when {
                LoudAlert.isPlaying -> b
                    .setContentTitle(c.getString(R.string.notif_playing))
                    .addAction(action(c, ActionReceiver.STOP_SOUND, R.string.action_stop_sound))
                paused -> b
                    .setContentTitle(c.getString(R.string.notif_paused, until))
                    .setContentText(c.getString(R.string.notif_paused_text))
                    .addAction(action(c, ActionReceiver.RESUME, R.string.action_resume))
                else -> b
                    .setContentTitle(c.getString(R.string.service_title))
                    .setContentText(c.getString(R.string.service_text))
                    .addAction(action(c, ActionReceiver.PAUSE_HOUR, R.string.action_pause_hour))
            }
            return b.build()
        }

        private fun action(c: Context, what: String, label: Int): Notification.Action {
            val pi = PendingIntent.getBroadcast(
                c, what.hashCode(),
                Intent(c, ActionReceiver::class.java).setAction(what),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_stat_bell), c.getString(label), pi).build()
        }
    }
}

/** Buttons on the service notification. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.action) {
            STOP_SOUND -> LoudAlert.stop()
            PAUSE_HOUR -> Store.pauseUntil(c, System.currentTimeMillis() + 60 * 60_000L)
            RESUME -> Store.resume(c)
        }
    }

    companion object {
        const val STOP_SOUND = "io.github.muzafferus.alwayshear.STOP_SOUND"
        const val PAUSE_HOUR = "io.github.muzafferus.alwayshear.PAUSE_HOUR"
        const val RESUME = "io.github.muzafferus.alwayshear.RESUME"
    }
}
