# Play Console: listing texts and form answers

Assets in this folder: `icon-512.png`, `feature-graphic-1024x500.png`, `screenshots/` (1080x2160, within Play's 2:1 limit).
Regenerate with `python3 tools/store/make_graphics.py`. Privacy policy URL: https://globiii.github.io/kapitelix/

## Store listing (German, default language)

**App name** (max 30): `Kapitelix – Hörspiel-Tracker`

**Short description** (max 80):
`Hake gehörte Teile von Die drei ???, TKKG und Die drei !!! automatisch ab.`

**Full description** (max 4000):
```
Kapitelix hilft dir, den Überblick zu behalten: Welche Folgen und welche Teile deiner Hörspielserien hast du schon gehört?

Unterstützte Serien: Die drei ???, TKKG und Die drei !!!. Alle Folgen mit allen Teilen sind eingebaut, du brauchst kein Konto und keine Internetverbindung.

• Folgen und Teile von Hand abhaken
• Automatisches Abhaken (optional): Kapitelix erkennt, welcher Teil in deiner Player-App läuft (zum Beispiel Spotify), und hakt ihn ab, sobald du 70 % davon gehört hast. Den Wert kannst du ändern.
• Unsichere Treffer landen in einer Liste „Zu prüfen“, statt stillschweigend abgehakt zu werden
• Suche nach Nummer oder Titel, Filter (nicht begonnen, angefangen, abgeschlossen), neueste Folgen zuerst
• Zufällige Folge, wenn du nicht weißt, was du als Nächstes hören sollst
• Fortschritt exportieren und importieren
• Helles und dunkles Design

Datenschutz: Dein Fortschritt bleibt auf deinem Handy. Keine Konten, keine Werbung, kein Tracking.

Für das automatische Abhaken braucht die App den Benachrichtigungszugriff. Sie liest damit nur Titel, Interpret, Album und Länge des laufenden Titels und vergleicht sie auf deinem Handy mit dem eingebauten Katalog. Deine Benachrichtigungen werden nicht gelesen, und nichts wird gespeichert oder weitergegeben. Du kannst das auch weglassen und Teile von Hand abhaken.

Hinweis: Kapitelix ist ein inoffizielles Fanprojekt und steht in keiner Verbindung zu den Rechteinhabern oder Herausgebern der genannten Serien oder zu Spotify. Alle Namen sind Marken ihrer Inhaber. Die App enthält kein Audio, keine Cover und keine Logos. Titel und Längen stammen von MusicBrainz (musicbrainz.org). Der Quellcode ist offen: github.com/Globiii/kapitelix
```

## Store listing (English, optional)

**App name:** `Kapitelix – Audio Drama Tracker`

**Short description:** `Tick off heard parts of Die drei ???, TKKG and Die drei !!! automatically.`

**Full description:**
```
Kapitelix keeps track of which episodes and parts of your German audio-drama series you have already heard.

Supported series: Die drei ???, TKKG and Die drei !!!. Every episode with all its parts is built in; no account and no internet connection needed.

• Tick episodes and parts by hand
• Automatic tick-off (optional): Kapitelix detects which part is playing in your player app (for example Spotify) and ticks it once you have heard 70% of it. The value is adjustable.
• Uncertain matches go to a "Zu prüfen" (to review) list instead of being ticked silently
• Search by number or title, filters (not started, in progress, completed), newest episodes first
• Random episode when you do not know what to hear next
• Export and import your progress
• Light and dark theme

Privacy: your progress stays on your phone. No accounts, no ads, no tracking.

Automatic tick-off needs notification access. The app uses it only to read title, artist, album and length of the playing item and compares them on your phone with its built-in catalog. Your notifications are not read, and nothing is stored or shared. You can skip it and tick parts by hand.

Note: Kapitelix is an unofficial fan project, not affiliated with the rights holders or publishers of the series named or with Spotify. All names are trademarks of their owners. The app contains no audio, cover art or logos. Titles and lengths come from MusicBrainz (musicbrainz.org). The source code is open: github.com/Globiii/kapitelix
```
The app itself is German only; if you add the English listing, say so in the first line or skip it.

## Release notes (first release, max 500)
```
Erste Version: alle Folgen von Die drei ???, TKKG und Die drei !!! mit allen Teilen, Abhaken von Hand oder automatisch, Suche, Filter und Zufallsfolge.
```

## Form answers

**App category:** Music & Audio. **Tags:** audiobooks/podcast-type tags if offered. **Free app**, contains no ads, no in-app purchases.
**Contact:** a public developer email and the website https://github.com/Globiii/kapitelix (use an address you are happy to show publicly).

**Target audience:** choose 13+ age groups only (13–15, 16–17, 18+). Do not tick "under 13": that triggers the Families policy. The series is popular with children, so expect the content/children questions to be looked at; the app itself has no ads, accounts or data collection.

**Content rating (IARC questionnaire):** category "Utility/Reference/Other". No violence, sexual content, bad language, drugs, gambling, user-generated content, location sharing or purchases. Expected result: age 3+ / Everyone.

**Data safety:**
- Does the app collect or share any of the required user data types? **No.**
- Is all user data encrypted in transit? Not applicable (no data leaves the device). Declare "no data collected".
- Can users request data deletion? Not applicable: no account, data is local and removed by clearing storage or uninstalling.
- Privacy policy: https://globiii.github.io/kapitelix/
- The INTERNET permission exists only for an optional catalog update that is off in this build (`catalogUrl` empty). If you ever switch it on, review this answer.

**Ads:** no. **Government app:** no. **News app:** no. **Health app:** no. **Financial features:** none.

**Permissions declaration for notification access (NotificationListenerService), if the Console asks for a declaration or video:**
- Core functionality: yes. It is the only way for an app to learn what another app is playing, which the automatic tick-off needs. The feature is optional; the app is fully usable by hand without it.
- Data read: title, artist, album and duration of the active media session. Notification text is not read.
- Handling: processed on the device only, compared with a built-in catalog, not stored (apart from the resulting "heard" flag), not transmitted or shared.
- Disclosure and consent: before the system screen opens, the app shows a dialog with the text above and "Zustimmen" / "Ablehnen" (setup screen and Settings). The dialog is in `Components.kt` (`NotificationAccessButton`).
- If a video is required: screen-record the setup screen, the consent dialog, the Android notification-access screen and the app ticking a part while a player runs.

## Test track
Create an internal or closed testing track, upload `app-release.aab`, add testers by Google-account email or a Google Group. New personal accounts may need about 12 testers opted in for 14 days before production access; check the current number in the Console.

Tester call (German, for Reddit):
```
Ich suche Tester für die Play-Store-Version von Kapitelix. Schreibt mir die E-Mail-Adresse eures Google-Kontos (privat, per Nachricht), dann trage ich euch ein. Ihr bekommt einen Link und installiert die App normal über den Play Store; das umgeht auch die Play-Protect-Warnung. Bitte ca. zwei Wochen installiert lassen und mir sagen, ob das automatische Abhaken klappt.
```
