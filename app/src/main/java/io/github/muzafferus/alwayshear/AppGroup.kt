package io.github.muzafferus.alwayshear

import androidx.annotation.StringRes

/** Messaging apps Always Hear listens to. PHONE stands for regular calls. */
enum class AppGroup(@StringRes val label: Int, val packages: Set<String>) {
    WHATSAPP(R.string.app_whatsapp, setOf("com.whatsapp", "com.whatsapp.w4b")),
    TELEGRAM(
        R.string.app_telegram,
        setOf(
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "org.telegram.messenger.beta",
            "org.telegram.plus",
            "org.thunderdog.challegram",
        ),
    ),
    INSTAGRAM(R.string.app_instagram, setOf("com.instagram.android", "com.instagram.lite")),
    MESSENGER(R.string.app_messenger, setOf("com.facebook.orca", "com.facebook.mlite")),
    VIBER(R.string.app_viber, setOf("com.viber.voip")),
    SIGNAL(R.string.app_signal, setOf("org.thoughtcrime.securesms")),
    SMS(
        R.string.app_sms,
        setOf("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms"),
    ),
    PHONE(R.string.app_phone, emptySet());

    companion object {
        fun of(pkg: String): AppGroup? = entries.firstOrNull { pkg in it.packages }
    }
}
