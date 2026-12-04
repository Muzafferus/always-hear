package io.github.muzafferus.alwayshear

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The last notifications and calls seen from watched apps, and whether they rang.
 * Only the title (sender name or number) is kept, never the message text.
 */
object RecentLog {
    enum class Reason { NONE, PERSON, REPEAT, KEYWORD, REMINDER }

    data class Entry(
        /** epoch millis, or 0 for entries written by v1.2 (they only kept [legacyTime]) */
        val time: Long,
        val legacyTime: String,
        val app: AppGroup?,
        val title: String,
        val reason: Reason,
        /** person id for PERSON / REMINDER, the word for KEYWORD */
        val detail: String,
    ) {
        val isNumber get() = app == AppGroup.PHONE
    }

    private const val MAX = 50
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version

    private fun sp(c: Context) = c.getSharedPreferences("recent", Context.MODE_PRIVATE)

    @Synchronized
    fun add(c: Context, app: AppGroup, title: String, reason: Reason = Reason.NONE, detail: String = "") {
        val clean = { s: String -> s.replace('\t', ' ').replace('\n', ' ').trim() }
        val line = listOf(System.currentTimeMillis().toString(), app.name, clean(title), reason.name, clean(detail))
            .joinToString("\t")
        val old = raw(c).lines().filter { it.isNotBlank() }
        sp(c).edit().putString("log", (listOf(line) + old).take(MAX).joinToString("\n")).apply()
        _version.value++
    }

    fun read(c: Context): List<Entry> = raw(c).lines().mapNotNull(::parse)

    fun clear(c: Context) {
        sp(c).edit().remove("log").apply()
        _version.value++
    }

    private fun raw(c: Context) = sp(c).getString("log", "") ?: ""

    private fun parse(line: String): Entry? {
        val p = line.split('\t')
        return when (p.size) {
            // v1.3: millis, APP, title, reason, detail
            5 -> Entry(
                time = p[0].toLongOrNull() ?: 0L,
                legacyTime = "",
                app = AppGroup.entries.firstOrNull { it.name == p[1] },
                title = p[2],
                reason = Reason.entries.firstOrNull { it.name == p[3] } ?: Reason.NONE,
                detail = p[4],
            )
            // v1.2: HH:mm, display app name, title
            3 -> Entry(
                time = 0L,
                legacyTime = p[0],
                app = AppGroup.entries.firstOrNull { it.name.equals(p[1], ignoreCase = true) },
                title = p[2],
                reason = Reason.NONE,
                detail = "",
            )
            else -> null
        }
    }
}
