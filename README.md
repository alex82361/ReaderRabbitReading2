# Reader Rabbit's Reading 2 — Android Port

Android port of **Reader Rabbit's Reading 2** (originally a Win/Mac hybrid
CD-ROM, `RRR2CD.iso`, 198,514,688 bytes).

> **Latest fix branch:** `fix/animations-audio-video` — animation/audio/video
> flows fixed and verified end-to-end on an emulator (see
> [`docs/VERIFICATION.md`](docs/VERIFICATION.md) for the test log, and
> `git log` on that branch for the change list). Highlights: "Correct!"
> speech no longer flushed, level-4 completion plays the `closing` movie,
> menu video pauses when a game is in front, opening tap-to-skip works.

## Download

- **Signed release APK:** [`ReaderRabbitReading2-release.apk`](ReaderRabbitReading2-release.apk)
  (28 MB, versionCode 2 / `2.03-port`, APK Signature Scheme v2, sha256
  `101f8284de00bbb965b0b8f73ca6543d059afc9d8a89e03b18d07a62f90727da`;
  signer `CN=Reader Rabbit Reading 2`, cert SHA-256
  `3f5a048d628ac1af95f9e35c0ba58b0300fc07de6e819024e5c60ed4f4bbf3ba`).
  Built 2026-12-27 from `fix/animations-audio-video` (commit `c67166d` +
  versionCode bump) and smoke-tested on an emulator (opening → hub, no
  crashes). ⚠️ This build uses a **new signing key** — the previous
  keystore was lost — so if you installed an earlier build, uninstall it
  first before installing this one (Android rejects signature changes).
- Install by copying it to a device (minSdk 26 / Android 8.0+) and opening it.

## What it is

Opening movie → main-menu hub → four word games — WordMine (WM),
MatchPatch (MP), Fish (VP), Animals (AD) — with level-transition movies
and a demos screen (all 16 original demo movies). 5 correct answers
advance a level (max 4), +10 points each; score/level persist in
`SharedPreferences`. The original SMK movies were converted to H.264 MP4
(`app/src/main/res/raw/`, 31 files).

## Build

- Android Studio, Eclipse Temurin JDK 17, Gradle 8.14.8 wrapper,
  AGP 8.13.2, Kotlin 2.0.20, compileSdk/targetSdk 37 (Android 17).
- `./gradlew clean assembleDebug`
- Release: `./gradlew clean assembleRelease` — signed when
  `key.properties` + `release-keystore.jks` are present in the project
  root (both git-ignored; never commit them).

## Docs

- [`PORTING.md`](PORTING.md) — source, build, decisions.
- [`VERIFICATION.md`](VERIFICATION.md) — emulator playtest evidence
  (all four games, demos, exit; zero crashes).

No WebView, database, or network calls — no XSS/SQL-injection surface.
