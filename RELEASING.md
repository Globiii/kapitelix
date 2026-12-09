# Releasing an APK on GitHub

## One-time
The signing key lives outside the repo in `~/.kapitelix/` (`release.jks` and `keystore.properties`).
**Back both up somewhere safe.** If you lose the key you can never update installed copies, and anyone who gets it can
publish "updates" as you. Never commit them (they are git-ignored).

To build on another machine, copy the two files there and set `KAPITELIX_KEYSTORE=/path/keystore.properties`
(or put it at `~/.kapitelix/keystore.properties`; `storeFile` inside must point at the `.jks`).

## Each release
1. Bump `versionCode` (must increase) and `versionName` in `app/build.gradle.kts`.
2. `./gradlew :app:testDebugUnitTest :app:assembleRelease`
3. Check the signature: `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`
   (the SHA-256 should always be the same one).
4. Name it `kapitelix-<version>.apk`, create a GitHub release with that file and short notes.

    gh release create v1.0.2 kapitelix-1.0.2.apk --title "Kapitelix 1.0.2" --notes-file notes.md

## Catalog
New episodes: `python3 tools/catalog/build_catalog_mb.py --out app/src/main/assets/catalog.json`, rebuild, release.
It takes about 10 minutes (MusicBrainz allows 1 request/second) and reuses a cache, so reruns are quick.

## Before the repo goes public
- Publish this branch's history only. The old `main` branch contains the Spotify-derived catalog, so do not make that
  repo public. Create a new repo and push this branch to its `main`.
- License is MIT (`LICENSE`).
- Commit with the GitHub no-reply address (`<id>+<user>@users.noreply.github.com`), or your real email becomes public.

## Google Play
- `./gradlew :app:bundleRelease` builds `app/build/outputs/bundle/release/app-release.aab`, signed with the release key (upload this one; enrol in Play App Signing).
- Privacy policy URL: https://globiii.github.io/kapitelix/ (source: `docs/index.html`, served by GitHub Pages from `/docs` on `main`).
- Target SDK is 36; Robolectric tests are pinned to SDK 35 in `app/src/test/resources/robolectric.properties`.
