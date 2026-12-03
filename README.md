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

Google Play Protect **always blocks** this app ("App blocked to protect your device"), because it is not from the Play Store and asks for sensitive permissions. This is expected. Follow these steps once:

**Step 1 — Turn Play Protect off for a moment**
1. Open the **Play Store**.
2. Tap your **profile picture** (top right).
3. Tap **Play Protect**.
4. Tap the **⚙ gear** (top right).
5. Turn off **Scan apps with Play Protect** → tap **Turn off**.

**Step 2 — Install the app**
1. Open [Releases](../../releases/latest) and tap **AlwaysHear.apk** under *Assets*.
2. Open the downloaded file and tap **Install**.
3. If asked "Allow from this source?", turn it on for your browser and go back.

**Step 3 — Turn Play Protect back on**
Go back to *Play Store → profile picture → Play Protect → ⚙* and turn **Scan apps with Play Protect** on again. The installed app keeps working.

**Step 4 — Allow restricted settings (Android 13+)**
1. Open **Settings → Apps → Always Hear**.
2. Tap **⋮** (top right) → **Allow restricted settings** → confirm with your PIN or fingerprint.

   *Don't see ⋮ or the option?* Open Always Hear once and tap **Allow** next to *Read notifications* first. Then come back here — the option appears.

**Step 5 — Grant permissions**
Open Always Hear and tap **Allow** on every row until the top card turns to **Active**.

> **Updating:** install the new APK the same way (Steps 1–3). Your names and numbers are kept.
>
> **With a computer instead:** `adb install -r AlwaysHear.apk` is never blocked by Play Protect, so Step 1 and 3 aren't needed.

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

### Quraşdırma

Google Play Protect bu tətbiqi **həmişə bloklayır** («App blocked to protect your device»), çünki o, Play Store-dan deyil və həssas icazələr istəyir. Bu normaldır. Aşağıdakı addımları bir dəfə et:

**1-ci addım — Play Protect-i qısa müddətə söndür**
1. **Play Store**-u aç.
2. Sağ yuxarıda **profil şəklinə** bas.
3. **Play Protect** bölməsinə keç.
4. Sağ yuxarıdakı **⚙ dişli çarxa** bas.
5. **Scan apps with Play Protect** düyməsini söndür → **Turn off** bas.

**2-ci addım — Tətbiqi quraşdır**
1. [Releases](../../releases/latest) səhifəsini aç, *Assets* bölməsində **AlwaysHear.apk** faylına bas.
2. Yüklənən faylı aç və **Install** bas.
3. «Bu mənbədən icazə verilsin?» sualı çıxsa, brauzer üçün icazəni aç və geri qayıt.

**3-cü addım — Play Protect-i geri aç**
Yenə *Play Store → profil şəkli → Play Protect → ⚙* yolu ilə get və **Scan apps with Play Protect** düyməsini aç. Quraşdırılmış tətbiq işləməyə davam edir.

**4-cü addım — Məhdud ayarlara icazə ver (Android 13 və yuxarı)**
1. **Parametrlər → Tətbiqlər → Always Hear** bölməsini aç.
2. Sağ yuxarıdakı **⋮** → **«Məhdud ayarlara icazə ver»** → PIN və ya barmaq izi ilə təsdiqlə.

   *⋮ və ya bu seçim görünmür?* Əvvəlcə Always Hear-i aç və *Bildirişləri oxumaq* sətrində **İcazə ver** düyməsinə bas. Sonra bura qayıt, seçim görünəcək.

**5-ci addım — İcazələri ver**
Always Hear-i aç və hər sətirdə **İcazə ver** düyməsinə bas. Yuxarıdakı kartda **Aktivdir** yazılmalıdır.

**6-cı addım — Adları və nömrələri əlavə et**
«Son bildirişlər» bölməsində adların bildirişdə necə göründüyünü görə və **+** ilə birbaşa əlavə edə bilərsən.

> **Yeniləmə:** yeni APK-nı eyni qaydada quraşdır (1–3-cü addımlar). Adların və nömrələrin qalır.
>
> **Kompüterlə:** `adb install -r AlwaysHear.apk` əmri Play Protect tərəfindən bloklanmır, onda 1 və 3-cü addımlar lazım deyil.

## License

[MIT](LICENSE)
