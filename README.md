# Always Hear

**Never miss the people who matter — even when your phone is on silent.**

Always Hear is a small Android app that lets calls and messages from a few chosen people ring through silent, vibrate and Do Not Disturb mode. Everyone else stays quiet.

🇦🇿 [Azərbaycan dilində aşağıda](#azərbaycanca)

## What it does

- **WhatsApp, Instagram, Telegram and SMS** — when a chosen person writes, you hear a short sound; when they call, it rings until you answer or the call ends.
- **Regular phone calls** — matched by phone number, in any format.
- **Only incoming calls** — your own outgoing calls never trigger it.
- **Group chats are ignored** — only one-to-one conversations count.
- **Hands off when not needed** — if the phone is already on sound, Always Hear does nothing.
- **Restores your settings** — Do Not Disturb and alarm volume go back to how they were.
- **Material 3** with dynamic colour, English and Azerbaijani.

## Privacy

The app has **no internet permission**. Names, numbers and the "Recent notifications" list (titles only, never message text) are stored on your phone and nowhere else.

## Install

1. Download `AlwaysHear.apk` from [Releases](../../releases).
2. If Google Play Protect blocks it, either install with a cable (`adb install AlwaysHear.apk`) or temporarily turn off *Play Store → Play Protect → ⚙ → Scan apps with Play Protect*, install, then turn it back on.
3. **Android 13+:** Settings → Apps → Always Hear → ⋮ → **Allow restricted settings**. Without this, notification access stays greyed out.
4. Open the app and grant every permission until the status card says **Active**.

## Set up

- **Names** — the contact name as it appears in WhatsApp/Telegram, the Instagram username or profile name. Part of a name is enough: `Anna` also matches `Anna Work`.
- **Phone numbers** — for regular calls.
- **Recent notifications** shows the exact names your apps put in notifications. Tap **+** to add one.
- Put the phone on silent and tap **Play sound** to test.

## Permissions

| Permission | Why |
|---|---|
| Notification access | See who is writing or calling in messaging apps |
| Do Not Disturb access | Make sound while DND is on |
| Phone | Read the number of a regular incoming call |
| Notifications | Run the background service (Android 17 only allows background audio while one runs) |
| Unrestricted battery | Stop Android from killing the app |

## Build

Requires JDK 17 and the Android SDK.

```bash
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press **Run ▶**. Every push to `main` is built by GitHub Actions. Publishing a GitHub release attaches `AlwaysHear.apk` to it automatically.

Tested on Pixel 8 Pro with Android 17. `targetSdk` is kept at 34 on purpose: apps targeting Android 17 get stricter background-audio rules.

## Not on Google Play

Reading other apps' notifications and overriding Do Not Disturb are things Play Store policy rarely allows, so this app is meant to be sideloaded.

---

## Azərbaycanca

**Vacib insanların zəngini və mesajını telefon səssizdə olanda da eşit.**

Always Hear seçdiyin bir neçə insandan gələn zəng və mesajları səssiz, titrəmə və «Narahat etməyin» rejimində də səsləndirir. Qalan hər şey səssiz qalır.

**Nə edir**
- WhatsApp, Instagram, Telegram və SMS: mesaj gələndə qısa səs, zəng gələndə cavab verənə qədər zəng səsi.
- Adi telefon zəngləri nömrəyə görə tanınır.
- Yalnız gələn zənglər çalır, sənin etdiyin zənglər yox.
- Qrup çatları sayılmır.
- Telefon onsuz da səsdədirsə, tətbiq işə qarışmır.

**Məxfilik:** tətbiqin internet icazəsi yoxdur. Bütün məlumat yalnız telefonda saxlanılır.

**Quraşdırma**
1. [Releases](../../releases) bölməsindən `AlwaysHear.apk` faylını yüklə.
2. Play Protect bloklasa: kabellə `adb install AlwaysHear.apk` et, ya da Play Store → Play Protect → ⚙ → yoxlamanı müvəqqəti söndür, quraşdır, sonra geri aç.
3. Android 13 və yuxarı: Parametrlər → Tətbiqlər → Always Hear → ⋮ → **«Məhdud ayarlara icazə ver»**.
4. Tətbiqi aç, bütün icazələri ver. Status kartında **Aktivdir** yazmalıdır.
5. Adları və nömrələri əlavə et. «Son bildirişlər» bölməsində adların bildirişdə necə göründüyünü görə və **+** ilə əlavə edə bilərsən.

## License

[MIT](LICENSE)
