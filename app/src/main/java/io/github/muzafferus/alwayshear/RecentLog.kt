package io.github.muzafferus.alwayshear

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Titles of the last 20 notifications from watched apps (message text is never stored). */
object RecentLog {
    data class Entry(val time: String, val app: String, val title: String)

    private const val MAX = 20
    private fun sp(c: Context) = c.getSharedPreferences("recent", Context.MODE_PRIVATE)

    fun add(c: Context, pkg: String, title: String) {
        val time = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        val app = when {
            pkg.startsWith("com.whatsapp") -> "WhatsApp"
            pkg == "com.instagram.android" -> "Instagram"
            pkg.contains("telegram") || pkg.contains("challegram") -> "Telegram"
            else -> "SMS"
        }
        val clean = title.replace('\t', ' ').replace('\n', ' ')
        val line = "$time\t$app\t$clean"
        val old = raw(c).lines().filter { it.isNotBlank() }
        sp(c).edit().putString("log", (listOf(line) + old).take(MAX).joinToString("\n")).apply()
    }

    fun read(c: Context): List<Entry> = raw(c).lines().mapNotNull {
        val p = it.split('\t')
        if (p.size == 3) Entry(p[0], p[1], p[2]) else null
    }

    fun clear(c: Context) = sp(c).edit().remove("log").apply()

    private fun raw(c: Context) = sp(c).getString("log", "") ?: ""
}
