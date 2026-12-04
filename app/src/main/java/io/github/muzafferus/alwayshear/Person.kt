package io.github.muzafferus.alwayshear

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * One person whose calls and messages must always be heard.
 *
 * [name] is the card's label. It is also matched against notifications, together with [aliases]
 * (names exactly as WhatsApp, Telegram, Instagram etc. show them). [numbers] match regular calls and SMS.
 */
data class Person(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val aliases: List<String> = emptyList(),
    val numbers: List<String> = emptyList(),
    val enabled: Boolean = true,
    val photoUri: String? = null,
    /** null = phone's default ringtone */
    val callSound: String? = null,
    /** null = phone's default notification sound */
    val messageSound: String? = null,
    /** 0.1..1.0 of the alarm stream's maximum volume */
    val volume: Float = 1f,
    val vibrate: Boolean = true,
) {
    /** Every text that identifies this person in a notification title. */
    fun matchKeys(): List<String> =
        (listOf(name) + aliases).map { it.trim().removePrefix("@") }.filter { it.length >= 2 }.distinct()

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("aliases", JSONArray(aliases))
        .put("numbers", JSONArray(numbers))
        .put("enabled", enabled)
        .put("photoUri", photoUri ?: JSONObject.NULL)
        .put("callSound", callSound ?: JSONObject.NULL)
        .put("messageSound", messageSound ?: JSONObject.NULL)
        .put("volume", volume.toDouble())
        .put("vibrate", vibrate)

    companion object {
        fun fromJson(o: JSONObject) = Person(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = o.optString("name"),
            aliases = o.optJSONArray("aliases").strings(),
            numbers = o.optJSONArray("numbers").strings(),
            enabled = o.optBoolean("enabled", true),
            photoUri = o.optStringOrNull("photoUri"),
            callSound = o.optStringOrNull("callSound"),
            messageSound = o.optStringOrNull("messageSound"),
            volume = o.optDouble("volume", 1.0).toFloat().coerceIn(0.1f, 1f),
            vibrate = o.optBoolean("vibrate", true),
        )
    }
}

internal fun JSONArray?.strings(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).map { optString(it) }.map { it.trim() }.filter { it.isNotEmpty() }
}

internal fun JSONObject.optStringOrNull(key: String): String? =
    if (isNull(key)) null else optString(key).ifBlank { null }
