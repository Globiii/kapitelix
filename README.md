# Kapitelix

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
1. Download `kapitelix-1.0.1.apk` from the [latest release](../../releases/latest) and open it. Android asks you to
   allow installs from this source.
2. For automatic tick-off, open the app, follow the setup screen and turn on notification access. On Android 13 and
   newer, Android may grey the switch out for apps installed from outside the Play Store: open the app's info page, tap
   the three dots and choose **Allow restricted settings**, then try again.
3. Optional but recommended: set the app's battery usage to **Unrestricted**, otherwise some phones stop it in the
   background.

Requires Android 8.0 or newer. There are no automatic updates: download a newer APK and install it over the old one
(your progress stays).

## Known limits
- Automatic tick-off matches by series, episode, part title and length, because the catalog has no Spotify track ids.
  In tests about 90% of parts tick automatically, a few percent land in the **Needs review** list, and about 7% (some
  recent Die drei !!! episodes, for example) are laid out differently by your player than in the catalog, so tick them by hand.
- Only apps that publish a media session are detected. Some phone makers kill background apps.
- Tested on one Samsung phone so far.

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

## Rename the app
Edit `appName` (launcher label) and `appId` (install identity) in `gradle.properties`. Kotlin packages stay `app.ticker`. Changing `appId` makes Android treat it as a different app.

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
