package io.github.muzafferus.alwayshear

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.util.Log
import kotlin.math.roundToInt

/** Plays the alert on the alarm stream so it gets through silent and Do Not Disturb. */
object LoudAlert {
    private const val TAG = "AlwaysHear"

    /** How one alert should sound. */
    data class Sound(val uri: String? = null, val volume: Float = 1f, val vibrate: Boolean = true) {
        companion object {
            fun of(p: Person?, call: Boolean) =
                if (p == null) Sound() else Sound(if (call) p.callSound else p.messageSound, p.volume, p.vibrate)
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var savedAlarmVolume = -1
    private var savedFilter = -1
    private var startMode = AudioManager.MODE_NORMAL

    var activeKey: String? = null
        private set
    var isCall = false
        private set
    val isPlaying get() = activeKey != null

    private val timeout = Runnable { stop() }

    // Stop as soon as the call is answered (audio mode changes).
    private val callWatch = object : Runnable {
        override fun run() {
            val c = app ?: return
            val mode = c.getSystemService(AudioManager::class.java).mode
            val inCall = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
            if (inCall && mode != startMode) {
                stop(); return
            }
            handler.postDelayed(this, 1000)
        }
    }

    /** Is the phone in silent, vibrate or Do Not Disturb mode? */
    fun isSilenced(c: Context): Boolean {
        val am = c.getSystemService(AudioManager::class.java)
        val nm = c.getSystemService(NotificationManager::class.java)
        return am.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL ||
            am.getStreamVolume(AudioManager.STREAM_RING) == 0
    }

    fun start(context: Context, key: String, call: Boolean, sound: Sound = Sound(), why: String = "") {
        val c = context.applicationContext
        if (!call && isCall && activeKey != null) return // a message must not cut off a ringing call
        stop()
        app = c
        Log.i(TAG, "ALERT start call=$call reason=$why key=$key")
        val am = c.getSystemService(AudioManager::class.java)
        val nm = c.getSystemService(NotificationManager::class.java)

        try {
            if (nm.isNotificationPolicyAccessGranted) {
                val f = nm.currentInterruptionFilter
                if (f != NotificationManager.INTERRUPTION_FILTER_ALL) {
                    savedFilter = f
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                }
            }
            savedAlarmVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val level = (max * sound.volume.coerceIn(0.1f, 1f)).roundToInt().coerceIn(1, max)
            am.setStreamVolume(AudioManager.STREAM_ALARM, level, 0)
        } catch (_: Exception) { }

        val fallback = if (call) Settings.System.DEFAULT_RINGTONE_URI else Settings.System.DEFAULT_NOTIFICATION_URI
        val chosen = sound.uri?.let { runCatching { Uri.parse(it) }.getOrNull() }
        player = chosen?.let { createPlayer(c, it, call) }
            ?: createPlayer(c, fallback, call)
            ?: createPlayer(c, Settings.System.DEFAULT_ALARM_ALERT_URI, call)
        activeKey = key
        isCall = call
        startMode = am.mode

        if (sound.vibrate) vibrate(c, call)
        handler.postDelayed(timeout, if (call) 60_000L else 8_000L)
        if (call) handler.postDelayed(callWatch, 1500)
        KeepAliveService.refresh(c)
    }

    private fun createPlayer(c: Context, uri: Uri, loop: Boolean): MediaPlayer? = try {
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setDataSource(c, uri)
            isLooping = loop
            setOnCompletionListener { done -> if (!loop && player === done) stop() }
            prepare()
            start()
        }
    } catch (_: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun vibrate(c: Context, call: Boolean) {
        val v = c.getSystemService(Vibrator::class.java) ?: return
        vibrator = v
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 600, 400, 600, 400), if (call) 0 else -1)
        val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        v.vibrate(effect, attrs)
    }

    /** With a key, stops only that alert. */
    fun stop(key: String? = null) {
        if (key != null && key != activeKey) return
        val wasPlaying = activeKey != null
        handler.removeCallbacks(timeout)
        handler.removeCallbacks(callWatch)
        player?.let {
            try { it.stop() } catch (_: Exception) { }
            it.release()
        }
        player = null
        vibrator?.cancel()
        vibrator = null
        activeKey = null
        isCall = false

        val c = app ?: return
        try {
            val am = c.getSystemService(AudioManager::class.java)
            if (savedAlarmVolume >= 0) am.setStreamVolume(AudioManager.STREAM_ALARM, savedAlarmVolume, 0)
            val nm = c.getSystemService(NotificationManager::class.java)
            if (savedFilter > 0 && nm.isNotificationPolicyAccessGranted) nm.setInterruptionFilter(savedFilter)
        } catch (_: Exception) { }
        savedAlarmVolume = -1
        savedFilter = -1
        if (wasPlaying) KeepAliveService.refresh(c)
    }
}
