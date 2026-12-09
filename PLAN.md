# PLAN.md: Audiobook Tracker (Android)

## Goal
An Android app for tracking *Die drei ???* (first version: this series only; design the code so more series can be added later).

Two phases:
1. **Phase 1: Manual checklist app.** The user sees all episodes, each broken into its parts (a typical episode has about 40 parts, which are the individual Spotify tracks), and ticks them off by hand. The catalog is imported automatically.
2. **Phase 2: Automatic tick-off.** The app detects what is playing in any player app and ticks off the matching part by itself.

Build Phase 1 completely and make it usable before starting Phase 2.

## Decisions already made
- **Import source:** Spotify catalog, with MusicBrainz as fallback for missing data.
- **Series scope (v1):** Die drei ??? only.
- **Matching (Phase 2):** fuzzy match on title + album + duration, so it works in any player app, not only Spotify.
- **Phase 2 detection:** `NotificationListenerService` + `MediaSessionManager` (no Spotify API at runtime).

## Data model
Hierarchy: **Series, Episode, Part**.

- `Series`: `id`, `name`, `artistNames` (list of aliases, e.g. "Die drei ???").
- `Episode` (a Spotify album): `id`, `seriesId`, `number: Int?`, `title`, `releaseDate`, `spotifyAlbumId?`, `musicbrainzId?`, `coverUrl?`, `totalDurationMs`.
- `Part` (a Spotify track): `id`, `episodeId`, `index`, `title`, `durationMs`, `spotifyTrackId?`, `listened: Boolean`, `listenedAt: Long?`, `listenedMs: Long` (Phase 2 progress).
- Derived (not stored): episode status = none / partial / complete, plus counts like "17/40 parts".

Room tables for the above. A Part is unique per (`episodeId`, `index`).

## Catalog import (important design decision)
**Do not make every user's phone call the Spotify API.** Spotify's Development Mode is limited (Premium account needed, few authorized users, reduced endpoints), and Extended Quota is hard to get. Instead:

1. Write a **Kotlin or Python import script** in `/tools/catalog` that the developer runs on their own machine with their own Spotify developer credentials.
2. The script:
   - Searches the Spotify catalog for the artist "Die drei ???" and collects all albums that are real episodes.
   - Filters out compilations, box sets, "Best of", duplicates and re-releases (e.g. by title patterns and album type; keep a small manual allow/deny list).
   - Fetches the tracks of each album (part titles, order, durations, Spotify IDs).
   - Parses the episode number from the album title (e.g. "123/Die drei ???: ...").
   - Fills gaps or fixes missing data from **MusicBrainz** (respect their rate limit of 1 request per second and send a proper User-Agent).
   - Writes a single `catalog.json` (versioned, with a `schemaVersion` and a `generatedAt` field).
3. The app ships with a **bundled `catalog.json`** in assets and imports it into Room on first launch.
4. **Catalog updates** (new episodes): the app periodically downloads a newer `catalog.json` from a static URL (e.g. GitHub Releases or raw file) and merges it **without touching the user's listened state** (match on `spotifyAlbumId` or episode number + part index).
5. Before relying on any Spotify endpoint, check the current Web API changelog (Spotify removed several bulk endpoints in February 2026), and use the single-item endpoints (get album, get album tracks, search) if the bulk ones are gone. Spotify credentials must never be committed to the repo (use env vars or a local, git-ignored file).

## Tech stack
- Kotlin, Jetpack Compose (Material 3), single-activity
- Room, Kotlin Coroutines and Flow, WorkManager (catalog update)
- kotlinx.serialization for `catalog.json`
- Hilt optional; manual DI is fine for an MVP
- minSdk 26, targetSdk = latest stable, Gradle Kotlin DSL with version catalog

## Architecture
```
app/
  data/
    entity/ Series.kt Episode.kt Part.kt
    dao/    CatalogDao.kt ProgressDao.kt
    AppDatabase.kt
    CatalogImporter.kt      // assets/catalog.json -> Room, and merge updates
    CatalogUpdateWorker.kt  // WorkManager, downloads newer catalog
    Repository.kt
  ui/
    MainActivity.kt
    EpisodeListScreen.kt    // all episodes, progress, search, filters
    EpisodeDetailScreen.kt  // list of ~40 parts with checkboxes
    SettingsScreen.kt
  tracking/                 // Phase 2
    MediaListenerService.kt
    SessionTracker.kt
    PartMatcher.kt
tools/catalog/              // import script (not part of the APK)
```

## Phase 1: Manual checklist app

### UI
- **Episode list:** cover (optional), number, title, progress ("17/40" with a progress bar), status badge (none / partial / complete). Search by number or title. Filters: all, not started, in progress, completed. Sort by number or release date.
- **Episode detail:** all parts in order, each with a checkbox and duration. Actions: "mark whole episode as listened", "mark all up to here" (long-press a part), "reset episode".
- **Overall stats:** how many episodes completed and how many parts listened.
- **Settings:** export and import of progress as JSON (backup), reset, theme.

### Milestones
1. **Project setup:** Compose app, Room, package structure, version catalog.
2. **Data model and Room:** entities, DAOs, repository, tests for derived progress.
3. **Import script:** produce `catalog.json` from Spotify (+ MusicBrainz fallback). Commit a sample or real catalog to assets.
4. **CatalogImporter:** first-launch import, plus merge logic that preserves listened state, with tests.
5. **Episode list and detail UI** with manual tick-off.
6. **Catalog update worker** and the progress backup (export and import).
7. **Polish and test** Phase 1 on a real device.

### Definition of done, Phase 1
Fresh install shows the full Die drei ??? episode list offline, each episode expands to its parts, ticking parts updates the episode progress, and a catalog update adds new episodes while keeping all ticks.

## Phase 2: Automatic tick-off

### Detection
1. `MediaListenerService` (a `NotificationListenerService`) gets `MediaSessionManager.getActiveSessions(componentName)` and an `OnActiveSessionsChangedListener`.
2. Per session, register a `MediaController.Callback`:
   - `onMetadataChanged`: finish the previous track, start tracking the new one (read `TITLE`, `ARTIST`, `ALBUM`, `DURATION`).
   - `onPlaybackStateChanged`: count **real playing time**, not seek position, so skipping does not count.
3. A part counts as listened when playing time >= **70 %** of its duration (configurable, default 0.7).
4. Persist progress every ~30 s and on pause or session end.

### PartMatcher (fuzzy match to the catalog)
Input: title, artist, album, duration from the media session. Steps:
1. **Gate on series:** the artist or album must match the series aliases (normalize case, punctuation, "???" vs "drei Fragezeichen"). If not, ignore (this also filters out normal music).
2. **Find the episode** by album title or parsed episode number.
3. **Find the part** by normalized title similarity (e.g. Jaro-Winkler or token-based) and duration within a tolerance (e.g. +/- 3 s). If two parts have similar titles, the duration and the order (next expected part) break the tie.
4. If the confidence is below a threshold, put the event into a **"needs review"** list in the UI instead of ticking it, and let the user confirm or reject.
5. If the media metadata contains a Spotify track ID or URI (some players expose it), use it as an exact match shortcut.

Write unit tests with real Spotify-style metadata samples, including odd cases: parts with identical or near-identical titles, re-released episodes, and tracks with an episode-number prefix.

### UI additions
- Onboarding screen explaining why notification access is needed, then open `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`. Also prompt for the battery optimization exemption.
- "Auto-detected" indicator on parts, and the "needs review" list.
- Settings: threshold, allowed player apps, enable or disable auto-tracking.
- Parts ticked automatically can always be un-ticked manually.

### Milestones
8. **Service skeleton:** log metadata and playback state to Logcat; verify with Spotify.
9. **SessionTracker** with unit tests (fake clock and controller).
10. **PartMatcher** with tests against the real imported catalog.
11. **Wire up:** auto-tick writes to Room, UI updates live via Flow.
12. **Review list, onboarding and settings.**
13. **Hardening:** process death, several simultaneous sessions, service rebind, OEM background kills.

### Definition of done, Phase 2
Playing part 5 of a Die drei ??? episode in Spotify for more than 70 % of its length ticks exactly part 5 of the right episode within seconds, even with the app closed, and it survives a phone restart.

## Release checklist (Play Store)
- Notification access is core functionality: show a **prominent in-app disclosure** before sending the user to the permission screen.
- Privacy policy (all progress data stays on the device; the app only downloads the public catalog file).
- Data safety form and a permission justification in Play Console for the notification listener.
- Note: the app uses Spotify catalog **metadata** (titles, durations) in its bundled file. Check Spotify's Developer Terms before publishing, and do not bundle cover images or audio. Fetching covers at runtime from Spotify's CDN should also be checked against the terms. If unsure, ship without covers or use MusicBrainz / Cover Art Archive.
- Adaptive icon, screenshots, store listing. Signed AAB with Play App Signing. Test on at least two device brands. Internal, then closed, then production track.

## Known limitations
- Player apps that do not publish a MediaSession are invisible to Phase 2.
- Some manufacturers kill background services; the user may need to exempt the app from battery optimization.
- Part-title quality varies, so some matches will land in the review list.

## First steps for Claude Code
1. Scaffold the project (milestones 1 and 2).
2. Build the import script (milestone 3) and show a sample of the generated `catalog.json` (3 episodes with their parts) for review before continuing.
3. Ask the developer for Spotify credentials only when the script is ready to run, and never commit them.
