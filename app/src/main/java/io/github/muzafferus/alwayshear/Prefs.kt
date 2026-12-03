package io.github.muzafferus.alwayshear

import android.content.Context

/** Stored settings and the matching rules. Everything stays on the device. */
object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun enabled(c: Context) = sp(c).getBoolean("enabled", true)
    fun setEnabled(c: Context, on: Boolean) = sp(c).edit().putBoolean("enabled", on).apply()

    fun names(c: Context): List<String> = list(c, "names")
    fun setNames(c: Context, v: List<String>) = setList(c, "names", v)

    fun numbers(c: Context): List<String> = list(c, "numbers")
    fun setNumbers(c: Context, v: List<String>) = setList(c, "numbers", v)

    private fun list(c: Context, key: String) =
        (sp(c).getString(key, "") ?: "").lines().map { it.trim() }.filter { it.isNotEmpty() }

    private fun setList(c: Context, key: String, v: List<String>) =
        sp(c).edit().putString(key, v.joinToString("\n")).apply()

    private fun nameKeys(c: Context) = names(c).map { it.removePrefix("@") }.filter { it.length >= 2 }

    /** Last 9 digits, so "+994 50 123 45 67" and "050 123 45 67" are the same number. */
    private fun digits(s: String) = s.filter { it.isDigit() }.takeLast(9)

    fun matchesNumber(c: Context, raw: String): Boolean {
        val d = digits(raw)
        return d.length >= 7 && numbers(c).map { digits(it) }.any { it == d }
    }

    fun matchesText(c: Context, title: String, text: String): Boolean {
        if (nameKeys(c).any { title.contains(it, ignoreCase = true) || text.startsWith(it, ignoreCase = true) }) {
            return true
        }
        return matchesNumber(c, title)
    }
}
