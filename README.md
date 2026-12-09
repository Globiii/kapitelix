# Kapitelix

**English** · [Deutsch](README.de.md)

Keep track of which parts of your German audio-drama series you have heard: **Die drei ???**, **TKKG** and
**Die drei !!!**. Tick parts off by hand, or let Kapitelix do it automatically while you listen in Spotify or any
other player app.

<p>
<img src="docs/screenshots/series.png" width="230">
<img src="docs/screenshots/episodes.png" width="230">
<img src="docs/screenshots/episode.png" width="230">
</p>

- Every episode with all its parts (about 580 episodes, 13,000 parts), works offline.
- Search, filters (not started / in progress / completed), newest-first sorting, a random-episode button.
- **Automatic tick-off** (optional): reads what is playing through Android's media sessions, ticks a part after you
  have listened to 70% of it (adjustable). Nothing leaves your phone.
- Export and import your progress as a file. Light and dark theme. The app is in German.

## Install
Kapitelix is not on the Play Store, so you install the APK file yourself. It takes about five minutes.
Requires Android 8.0 or newer. The app itself is in German, so its labels are given in German below.

### 1. Download the APK
1. On your phone, open the [latest release](../../releases/latest).
2. Under **Assets**, tap `kapitelix-1.0.2.apk`. If your browser warns that this type of file can be harmful, tap
   **Download anyway**: that warning appears for every APK.

### 2. Allow the install
1. Open the downloaded file (from the browser's download list or the **Files / Downloads** app).
2. Android says it blocks installs from this source. Tap **Settings**, switch on **Allow from this source** for your
   browser (or file manager), and go back.
3. Tap **Install**. If Google Play Protect shows "Unknown app" or "Blocked", tap **More details**, then
   **Install anyway**. If there is no such button, see Troubleshooting below. This happens because the app is not from the Play Store.
4. Tap **Open**.

Optional: to check that the file is genuine, its signing certificate has this SHA-256 fingerprint
(`apksigner verify --print-certs kapitelix-1.0.2.apk`):

    a4a143b1f03c71c1df25008ab9edce20ae07849cb6dd3e3bed99be01af1aa1d3

### 3. Turn on automatic tick-off (optional)
Without this step you can still tick parts by hand. With it, Kapitelix ticks parts while you listen.
1. In the app, follow the setup screen and tap **Benachrichtigungszugriff öffnen** (open notification access). (You can find it again under
   **Einstellungen** in the app.)
2. Switch on **Kapitelix** in the list and confirm.
3. If the switch is greyed out or Android says "Restricted setting" (Android 13 and newer): leave the screen, open
   **Settings → Apps → Kapitelix**, tap the three dots (⋮) at the top right, choose **Allow restricted settings**,
   confirm with your PIN or fingerprint, then repeat step 2.
4. Back in the app, the status should now read **AN** (on).

Kapitelix only reads title, artist, album and length of what is playing and compares them with its own catalog on your
phone. It never reads your notifications and sends nothing anywhere.

### 4. Keep it running in the background
Some phones stop background apps to save battery, which makes ticks go missing.
1. In the app, tap **Akku-Einstellungen öffnen** (open battery settings) and set Kapitelix to **Unrestricted** / **Not restricted**
   (or **Settings → Apps → Kapitelix → Battery → Unrestricted**).
2. Samsung: also open **Settings → Battery → Background usage limits** and make sure Kapitelix is not in
   **Sleeping apps** or **Deep sleeping apps**. Xiaomi, Oppo, OnePlus, Huawei: allow **Autostart** / **Background
   activity** for Kapitelix in the system settings.
   Honor / Huawei (MagicOS): battery settings alone are not enough. Open **Settings → Apps → App launch**, switch
   Kapitelix **and your player (e.g. Spotify)** to **Manage manually**, and turn on **Auto-launch**, **Secondary launch**
   and **Run in background**. Names vary a little between versions.

### 5. Try it
Play any part of a supported series in Spotify (or another player) and keep listening. After 70% of the part
(adjustable in the settings) it gets ticked in the episode. Uncertain matches go to the bell icon (**Zu prüfen**)
instead of being ticked silently.

### Updating and uninstalling
- **Update:** there are no automatic updates. Download the new APK from the releases page and install it over the old
  one; your progress stays. Use **Einstellungen → Exportieren** first if you want a backup.
- **Uninstall:** long-press the icon, then **Uninstall**. This deletes your progress, so export it first.

### Troubleshooting
- *Nothing gets ticked:* check that notification access is on, that the battery setting is not restricted, and that
  your player shows a media notification while playing.
- *"App not installed":* an older copy signed differently is installed. Uninstall it first (this deletes its progress).
- *Play Protect says "App blocked to protect your device" and offers no "Install anyway":* Google blocks apps from
  outside the Play Store that ask for notification access, and Kapitelix needs it for automatic tick-off. If you
  accept the risk, you can switch off **Scan apps with Play Protect** (Play Store → profile icon → Play Protect →
  gear icon), install, and switch it back on. Not every phone allows this. Alternative: install from a PC with
  `adb install kapitelix-1.0.2.apk` (USB debugging on). The app contains no audio, ads or tracking; the code is open.

## Known limits
- Automatic tick-off matches by series, episode, part title and length, because the catalog has no Spotify track ids.
  In tests about 90% of parts tick automatically, a few percent land in the **Zu prüfen** (to review) list, and about 7% (some
  recent Die drei !!! episodes, for example) are laid out differently by your player than in the catalog, so tick them by hand.
- Only apps that publish a media session are detected. Some phone makers kill background apps.
- Tested on one Samsung phone so far.

## Feedback
Found a problem or want to help test? [Open an issue](../../issues/new/choose) (German or English). Please include your
phone and Android version, the player app, and which series, episode and part it was about. If a part ended up in the
**Zu prüfen** list, paste its "Gespielt" and "Vermutlich" lines: they show exactly what the app saw and what it guessed.

## Disclaimer
Kapitelix is an unofficial fan project. It is not affiliated with or endorsed by the publishers or rights holders of
*Die drei ???*, *TKKG* or *Die drei !!!*, or by Spotify. All names are trademarks of their owners. The app contains
no audio, cover art or logos. The catalog (episode and track titles, lengths) comes from
[MusicBrainz](https://musicbrainz.org), whose core data is in the public domain.

## Privacy
Your progress is stored only on your phone. The app does not collect or send any data. The only network use is an
optional catalog update, which is off in this build.

## Build
JDK 17 and the Android SDK (platform 35) are required.

    ./gradlew :app:installDebug      # install on a connected phone or emulator
    ./gradlew :app:testDebugUnitTest # unit tests
    ./gradlew :app:assembleRelease   # signed release APK, see RELEASING.md

## Catalog
`app/src/main/assets/catalog.json` is bundled and imported on first launch. It is built from MusicBrainz only
(public-domain release and track data, no account needed, 1 request/second):

    python3 tools/catalog/build_catalog_mb.py --out app/src/main/assets/catalog.json

`tools/catalog/build_catalog.py` is an older, optional Spotify-based builder (needs your own Spotify developer
credentials in `tools/catalog/.env`, never committed). Spotify's developer terms restrict storing and redistributing its
data, so do not publish a catalog made with it.

The catalog has no Spotify track ids, so auto-tick matches by series, episode number, part title and duration.
`tools/catalog/compare_catalogs.py` compares two catalogs.

Background updates are off until `catalogUrl` in `gradle.properties` points at a public https `catalog.json`.

## License
MIT, see `LICENSE`. This covers the code; names and trademarks of the audio-drama series belong to their owners.
