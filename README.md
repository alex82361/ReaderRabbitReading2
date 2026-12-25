# Reader Rabbit's Reading 2 — Android Port

Android port of **Reader Rabbit's Reading 2** (originally a Win/Mac hybrid
CD-ROM, `RRR2CD.iso`, 198,514,688 bytes).

## Download

- **Signed release APK:** [`ReaderRabbitReading2-release.apk`](ReaderRabbitReading2-release.apk)
  (19 MB, APK Signature Scheme v2, sha256
  `31413388d5a6133fb92dbfcb954b354cae521f47cb53b3d10c0cb7a77ee429be`)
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
