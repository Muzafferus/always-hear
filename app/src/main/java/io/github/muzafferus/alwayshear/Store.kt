package io.github.muzafferus.alwayshear

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class Settings(
    val enabled: Boolean = true,
    /** epoch millis; alerts are paused until then */
    val pausedUntil: Long = 0L,
    /** Someone calls twice within [REPEAT_WINDOW_MS]: ring even if they are not on the list. */
    val repeatCallers: Boolean = true,
    val keywordsEnabled: Boolean = false,
    val keywords: List<String> = listOf("təcili", "urgent", "срочно"),
    /** 0 = off. Otherwise replay an unread message alert every N minutes, up to [MAX_REMINDERS] times. */
    val reminderMinutes: Int = 0,
    /** During quiet hours only calls ring, messages stay silent. */
    val quietEnabled: Boolean = false,
    val quietStart: Int = 23 * 60,
    val quietEnd: Int = 7 * 60,
    val disabledApps: Set<AppGroup> = emptySet(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("enabled", enabled)
        .put("pausedUntil", pausedUntil)
        .put("repeatCallers", repeatCallers)
        .put("keywordsEnabled", keywordsEnabled)
        .put("keywords", JSONArray(keywords))
        .put("reminderMinutes", reminderMinutes)
        .put("quietEnabled", quietEnabled)
        .put("quietStart", quietStart)
        .put("quietEnd", quietEnd)
        .put("disabledApps", JSONArray(disabledApps.map { it.name }))

    companion object {
        const val REPEAT_WINDOW_MS = 3 * 60_000L
        const val MAX_REMINDERS = 3

        fun fromJson(o: JSONObject) = Settings(
            enabled = o.optBoolean("enabled", true),
            pausedUntil = o.optLong("pausedUntil", 0L),
            repeatCallers = o.optBoolean("repeatCallers", true),
            keywordsEnabled = o.optBoolean("keywordsEnabled", false),
            keywords = if (o.has("keywords")) o.optJSONArray("keywords").strings() else Settings().keywords,
            reminderMinutes = o.optInt("reminderMinutes", 0).coerceIn(0, 60),
            quietEnabled = o.optBoolean("quietEnabled", false),
            quietStart = o.optInt("quietStart", 23 * 60).coerceIn(0, 1439),
            quietEnd = o.optInt("quietEnd", 7 * 60).coerceIn(0, 1439),
            disabledApps = o.optJSONArray("disabledApps").strings()
                .mapNotNull { n -> AppGroup.entries.firstOrNull { it.name == n } }.toSet(),
        )
    }
}

/**
 * All saved state. Lives only on the phone (the app has no internet permission).
 * UI observes [version], which changes after every write.
 */
object Store {
    private const val KEY_PEOPLE = "people_json"
    private const val KEY_SETTINGS = "settings_json"

    // v1.2.x keys, kept untouched so an older build still finds its data.
    private const val LEGACY_ENABLED = "enabled"
    private const val LEGACY_NAMES = "names"
    private const val LEGACY_NUMBERS = "numbers"

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version

    private fun sp(c: Context): SharedPreferences = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // ---------------------------------------------------------------- migration

    /**
     * v1.2.x kept two flat lists. They become one card without a name, so nothing is lost;
     * the user can name it or move entries to new cards later.
     */
    @Synchronized
    fun migrate(c: Context) {
        val p = sp(c)
        if (p.contains(KEY_PEOPLE)) return
        val names = p.getString(LEGACY_NAMES, "").orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val numbers = p.getString(LEGACY_NUMBERS, "").orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val people = if (names.isEmpty() && numbers.isEmpty()) emptyList()
        else listOf(Person(name = "", aliases = names.distinct(), numbers = numbers.distinct()))

        val settings = Settings(enabled = p.getBoolean(LEGACY_ENABLED, true))
        p.edit()
            .putString(KEY_PEOPLE, JSONArray(people.map { it.toJson() }).toString())
            .putString(KEY_SETTINGS, settings.toJson().toString())
            .commit()
    }

    // ---------------------------------------------------------------- people

    fun people(c: Context): List<Person> {
        migrate(c)
        val raw = sp(c).getString(KEY_PEOPLE, "[]").orEmpty()
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.let(Person::fromJson) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun person(c: Context, id: String): Person? = people(c).firstOrNull { it.id == id }

    @Synchronized
    fun setPeople(c: Context, list: List<Person>) {
        sp(c).edit().putString(KEY_PEOPLE, JSONArray(list.map { it.toJson() }).toString()).apply()
        _version.value++
    }

    fun upsert(c: Context, person: Person) {
        val list = people(c)
        val i = list.indexOfFirst { it.id == person.id }
        setPeople(c, if (i >= 0) list.toMutableList().also { it[i] = person } else list + person)
    }

    fun delete(c: Context, id: String) = setPeople(c, people(c).filterNot { it.id == id })

    /**
     * Moves one name or number from [fromId] to [toId]. With toId == null a new card is created,
     * named after the moved name. Returns the id of the card that received the entry.
     */
    fun moveEntry(c: Context, fromId: String, value: String, isNumber: Boolean, toId: String?): String {
        val list = people(c).toMutableList()
        val fi = list.indexOfFirst { it.id == fromId }
        if (fi < 0) return fromId
        val from = list[fi]
        list[fi] = if (isNumber) from.copy(numbers = from.numbers - value) else from.copy(aliases = from.aliases - value)

        val target: Person
        val ti = if (toId == null) -1 else list.indexOfFirst { it.id == toId }
        if (ti >= 0) {
            val t = list[ti]
            target = if (isNumber) t.copy(numbers = (t.numbers + value).distinct())
            else t.copy(aliases = (t.aliases + value).distinct())
            list[ti] = target
        } else {
            target = if (isNumber) Person(numbers = listOf(value)) else Person(name = value, aliases = listOf(value))
            list += target
        }
        setPeople(c, list)
        return target.id
    }

    // ---------------------------------------------------------------- settings

    fun settings(c: Context): Settings {
        migrate(c)
        return try {
            Settings.fromJson(JSONObject(sp(c).getString(KEY_SETTINGS, "{}").orEmpty()))
        } catch (_: Exception) {
            Settings()
        }
    }

    @Synchronized
    fun updateSettings(c: Context, f: (Settings) -> Settings) {
        val s = f(settings(c))
        sp(c).edit().putString(KEY_SETTINGS, s.toJson().toString()).putBoolean(LEGACY_ENABLED, s.enabled).apply()
        changed(c)
    }

    fun setEnabled(c: Context, on: Boolean) {
        updateSettings(c) { it.copy(enabled = on, pausedUntil = 0L) }
        if (on) KeepAliveService.start(c) else KeepAliveService.stop(c)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var resumeTick: Runnable? = null

    fun pauseUntil(c: Context, millis: Long) {
        updateSettings(c) { it.copy(enabled = true, pausedUntil = millis) }
        // Redraw the notification and the tile when the pause ends.
        val app = c.applicationContext
        resumeTick?.let(handler::removeCallbacks)
        resumeTick = Runnable { changed(app) }.also {
            handler.postDelayed(it, (millis - System.currentTimeMillis()).coerceAtLeast(0L) + 1_000L)
        }
    }

    fun resume(c: Context) = updateSettings(c) { it.copy(enabled = true, pausedUntil = 0L) }

    fun isPaused(c: Context): Boolean = settings(c).pausedUntil > System.currentTimeMillis()

    /** Enabled and not paused. */
    fun isActive(c: Context): Boolean {
        val s = settings(c)
        return s.enabled && s.pausedUntil <= System.currentTimeMillis()
    }

    fun isQuietNow(s: Settings, now: Calendar = Calendar.getInstance()): Boolean {
        if (!s.quietEnabled || s.quietStart == s.quietEnd) return false
        val m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return if (s.quietStart < s.quietEnd) m in s.quietStart until s.quietEnd
        else m >= s.quietStart || m < s.quietEnd
    }

    fun appEnabled(c: Context, g: AppGroup) = g !in settings(c).disabledApps

    // ---------------------------------------------------------------- matching

    /** Last 9 digits, so "+994 50 123 45 67" and "050 123 45 67" are the same number. */
    fun digits(s: String) = s.filter { it.isDigit() }.takeLast(9)

    fun matchNumber(c: Context, raw: String): Person? {
        val d = digits(raw)
        if (d.length < 7) return null
        return people(c).firstOrNull { p -> p.enabled && p.numbers.any { digits(it) == d } }
    }

    /** Finds the person a notification belongs to, by title (or the number in it). */
    fun matchTitle(c: Context, vararg titles: String): Person? {
        val list = people(c).filter { it.enabled }
        for (t in titles.filter { it.isNotBlank() }) {
            list.firstOrNull { p -> p.matchKeys().any { t.contains(it, ignoreCase = true) } }?.let { return it }
            matchNumber(c, t)?.let { return it }
        }
        return null
    }

    fun keywordIn(c: Context, text: String): String? {
        val s = settings(c)
        if (!s.keywordsEnabled || text.isBlank()) return null
        return s.keywords.firstOrNull { it.length >= 2 && text.contains(it, ignoreCase = true) }
    }

    // ---------------------------------------------------------------- repeat callers

    /**
     * Records a new incoming call from [caller]. Returns true when the same caller already
     * called within the last 3 minutes (the "call twice to get through" rule).
     */
    @Synchronized
    fun registerCall(c: Context, caller: String): Boolean {
        if (caller.isBlank()) return false
        val p = c.getSharedPreferences("repeat_calls", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = p.getLong(caller, 0L)
        if (now - last < 10_000L) return false // same call reported twice
        val edit = p.edit()
        p.all.forEach { (k, v) -> if (v is Long && now - v > Settings.REPEAT_WINDOW_MS) edit.remove(k) }
        edit.putLong(caller, now).apply()
        return last > 0 && now - last <= Settings.REPEAT_WINDOW_MS
    }

    // ---------------------------------------------------------------- backup

    fun exportJson(c: Context): String = JSONObject()
        .put("format", "always-hear-backup")
        .put("version", 1)
        .put("people", JSONArray(people(c).map { it.toJson().put("photoUri", JSONObject.NULL) }))
        .put("settings", settings(c).copy(pausedUntil = 0L).toJson())
        .toString(2)

    /** Replaces all cards and settings. Returns the number of cards imported, or -1 if the file is not a backup. */
    fun importJson(c: Context, text: String): Int {
        val o = try { JSONObject(text) } catch (_: Exception) { return -1 }
        if (o.optString("format") != "always-hear-backup") return -1
        val arr = o.optJSONArray("people") ?: JSONArray()
        val people = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(Person::fromJson) }
        val settings = o.optJSONObject("settings")?.let(Settings::fromJson) ?: Settings()
        sp(c).edit()
            .putString(KEY_PEOPLE, JSONArray(people.map { it.toJson() }).toString())
            .putString(KEY_SETTINGS, settings.toJson().toString())
            .apply()
        changed(c)
        return people.size
    }

    // ---------------------------------------------------------------- change fan-out

    private fun changed(c: Context) {
        _version.value++
        KeepAliveService.refresh(c)
        StatusTile.requestUpdate(c)
    }

    /** Next 07:00 (today or tomorrow). */
    fun nextMorning(): Long {
        val cal = Calendar.getInstance()
        val target = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 7); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (!target.after(cal)) target.add(Calendar.DAY_OF_YEAR, 1)
        return target.timeInMillis
    }
}
