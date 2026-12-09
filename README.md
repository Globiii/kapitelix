# Kapitelix

Android app that tracks which parts of *Die drei ???* episodes you have heard: tick by hand, or let it tick
automatically from whatever player app is playing. See `PLAN.md` for the design.

## Build
JDK 17 and the Android SDK (platform 35) are required.

    ./gradlew :app:installDebug      # install on a connected phone or emulator
    ./gradlew :app:testDebugUnitTest # unit tests

## Rename the app
Edit `appName` (launcher label) and `appId` (install identity) in `gradle.properties`. Kotlin packages stay `app.ticker`.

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
