# Always Hear

**Never miss the people who matter — even when your phone is on silent.**

Always Hear is a small Android app that lets calls and messages from a few chosen people ring through silent, vibrate and Do Not Disturb mode. Everyone else stays quiet.

🇦🇿 [Azərbaycan dilində aşağıda](#azərbaycanca)

<p>
  <img src="docs/screenshots/people.png" width="200" alt="People">
  <img src="docs/screenshots/card.png" width="200" alt="Person card">
  <img src="docs/screenshots/activity.png" width="200" alt="Activity">
  <img src="docs/screenshots/settings.png" width="200" alt="Settings">
</p>

## What it does

- **Person cards** — one card per person: the names they appear under in notifications, their phone numbers, and their own call sound, message sound, volume and vibration.
- **Pick from contacts** — name, every phone number and photo are filled in for you.
- **WhatsApp, Telegram, Instagram, Messenger, Viber, Signal and SMS** — a message plays a short sound; a call rings until you answer or it ends. Each app can be switched off.
- **Regular phone calls** — matched by number, in any format.
- **Repeated calls** — anyone who calls twice within 3 minutes gets through on the second call.
- **Urgent words** — a message containing "urgent" (or any word you choose) gets through, whoever sends it.
- **Reminders** — an unread message plays again after 5, 10 or 15 minutes, up to 3 times.
- **Quiet hours** — at night only calls ring, messages stay silent.
- **Pause** for 1 hour, 3 hours or until 7:00, from the app, the notification or the **Quick Settings tile**.
- **Activity** — see which notifications arrived and which ones rang; add a name to a card with one tap.
- **Backup** — export your cards and settings to a file and restore them on a new phone.
- Only **incoming** calls ring, **group chats are ignored**, and nothing happens when the phone is already on sound. Do Not Disturb and alarm volume are restored afterwards.
- **Material 3** with dynamic colour, English and Azerbaijani.

## Privacy

The app has **no internet permission**. Cards, settings and the Activity list (sender names only, never message text) are stored on your phone and nowhere else. Contacts are read only when you pick one.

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

> **Updating:** install the new APK the same way (Steps 1–3). Your cards and settings are kept.
>
> **Coming from 1.2.0?** Version 1.2.0 was signed with a temporary key, so Android refuses to install 1.3.0 over it. Write down your names and numbers, uninstall 1.2.0 once, then install 1.3.0. From 1.3.0 on every release uses the same permanent key and updates keep your data.
>
> **With a computer instead:** `adb install -r AlwaysHear.apk` is never blocked by Play Protect, so Step 1 and 3 aren't needed.

## Set up

1. On the **People** tab tap **Add person → Pick from contacts**.
2. Open the card and check **Names in notifications**: they must match how WhatsApp, Telegram or Instagram show this person. Part of a name is enough: `Anna` also matches `Anna Work`.
3. Not sure what name an app shows? Open **Activity**: every notification is listed exactly as it arrived. Tap **+** to add it to a card.
4. Tap a name or number on a card to **move** it to another card or a new one.
5. Put the phone on silent and use **Test call / Test message** on the card.

Optional: in **Settings** add the Quick Settings tile and turn on repeated calls, urgent words, reminders or quiet hours.

## Permissions

| Permission | Why |
|---|---|
| Notification access | See who is writing or calling in messaging apps |
| Do Not Disturb access | Make sound while DND is on |
| Phone | Read the number of a regular incoming call |
| Notifications | Run the background service (Android 17 only allows background audio while one runs) |
| Unrestricted battery | Stop Android from killing the app |
| Contacts (optional) | Fill a card from a contact you pick |

## Build

Requires JDK 17 and the Android SDK.

```bash
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Or open the folder in Android Studio and press **Run ▶**. Every push to `main` is built by GitHub Actions. Publishing a GitHub release attaches `AlwaysHear.apk` to it automatically, signed with the permanent key stored in the `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` repository secrets (the release build stops if they are missing).

Pushes to `release/**` branches also run a **device test** on an Android emulator: upgrade from v1.2 data, real incoming calls (matched, repeated, phone not silent), SMS, and screenshots of every screen. Results go to the `ci-screenshots` branch.

Tested on Pixel 8 Pro with Android 17. `targetSdk` is kept at 34 on purpose: apps targeting Android 17 get stricter background-audio rules.

## Not on Google Play

Reading other apps' notifications and overriding Do Not Disturb are things Play Store policy rarely allows, so this app is meant to be sideloaded.

---

## Azərbaycanca

**Vacib insanların zəngini və mesajını telefon səssizdə olanda da eşit.**

Always Hear seçdiyin bir neçə insandan gələn zəng və mesajları səssiz, titrəmə və «Narahat etməyin» rejimində də səsləndirir. Qalan hər şey səssiz qalır.

**Nə edir**
- **İnsan kartları.** Hər insan üçün bir kart: bildirişlərdə göründüyü adlar, telefon nömrələri, ayrıca zəng səsi, mesaj səsi, səs səviyyəsi və vibrasiya.
- **Kontaktlardan seçmə.** Ad, bütün nömrələr və şəkil avtomatik yazılır.
- **WhatsApp, Telegram, Instagram, Messenger, Viber, Signal və SMS.** Mesaj gələndə qısa səs, zəng gələndə cavab verənə qədər zəng səsi. Hər tətbiqi ayrıca söndürmək olar.
- **Adi telefon zəngləri** nömrəyə görə tanınır.
- **Təkrar zəng.** Kimsə 3 dəqiqə ərzində iki dəfə zəng etsə, ikinci zəng səslə gəlir.
- **Təcili sözlər.** İçində «təcili» (və ya seçdiyin başqa söz) olan mesaj kimdən gəlməsindən asılı olmayaraq səslə gəlir.
- **Xatırlatma.** Oxunmamış mesaj 5, 10 və ya 15 dəqiqədən sonra yenidən çalır, ən çox 3 dəfə.
- **Sakit saatlar.** Gecə yalnız zənglər səslə gəlir, mesajlar səssiz qalır.
- **Dayandırma** 1 saat, 3 saat və ya səhər 7:00-dək: tətbiqdən, bildirişdən və ya **sürətli ayarlar düyməsindən**.
- **Fəaliyyət.** Hansı bildirişlərin gəldiyini və hansılarının çaldığını görürsən, adı bir toxunuşla karta əlavə edirsən.
- **Ehtiyat nüsxə.** Kartları və ayarları fayla saxla, yeni telefonda bərpa et.
- Yalnız **gələn** zənglər çalır, **qrup çatları sayılmır**, telefon onsuz da səsdədirsə tətbiq işə qarışmır.

**Məxfilik:** tətbiqin internet icazəsi yoxdur. Bütün məlumat yalnız telefonda saxlanılır. Kontaktlar yalnız birini seçəndə oxunur.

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

**6-cı addım — İnsanları əlavə et**
**İnsanlar** bölməsində **İnsan əlavə et → Kontaktlardan seç** düyməsinə bas. Sonra kartı aç və **Bildirişdəki adlar** hissəsini yoxla: WhatsApp, Telegram və ya Instagram onu necə göstərirsə, elə olmalıdır. Əmin deyilsənsə, **Fəaliyyət** bölməsinə bax: hər bildiriş orada gəldiyi kimi görünür, **+** ilə karta əlavə edə bilərsən. Ad və ya nömrəyə basıb onu başqa karta köçürmək olar.

> **Yeniləmə:** yeni APK-nı eyni qaydada quraşdır (1–3-cü addımlar). Kartların və ayarların qalır.
>
> **1.2.0-dan keçirsən?** 1.2.0 müvəqqəti açarla imzalanıb, ona görə Android 1.3.0-ı onun üstünə quraşdırmır. Adlarını və nömrələrini bir yerə yaz, 1.2.0-ı bir dəfə sil, sonra 1.3.0-ı quraşdır. 1.3.0-dan sonra bütün versiyalar eyni daimi açarla imzalanır və yeniləmədə data qalır.
>
> **Kompüterlə:** `adb install -r AlwaysHear.apk` əmri Play Protect tərəfindən bloklanmır, onda 1 və 3-cü addımlar lazım deyil.

## License

[MIT](LICENSE)
