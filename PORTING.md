# Reader Rabbit's Reading 2 — Android Port

## Source
- Original: `Reader-Rabbit-s-Reading-2_Win_EN_ISO-Version-WinMac-Hybrid.zip`
  (`RRR2CD.iso`, 198,514,688 bytes, hybrid Win/Mac ISO9660+XA).
- Video assets were converted from the original SMK movies to H.264 MP4
  and live in `app/src/main/res/raw/` (31 files, verified with ffprobe:
  all H.264 video + AAC audio).
- Gameplay is a faithful reimplementation of the original's structure:
  opening movie → main-menu hub → four word games (WM/WordMine,
  MP/MatchPatch, VP/Fish, AD/Animals) → level-transition movies,
  plus a demos screen with all 16 original demo movies.

## Build
- Android Studio (this device), Eclipse Temurin JDK 17.
- `./gradlew clean assembleDebug` (Gradle 8.14.8 wrapper, AGP 8.13.2,
  Kotlin 2.0.20, compileSdk/targetSdk 37 / Android 17, minSdk 26).
- No WebView, no SQL/database, no network: no XSS/SQL-injection surface.
  Score/level persist in plain `SharedPreferences` (non-sensitive data
  only, so no encryption is needed).

## Decisions
- Word-choice gameplay uses the original word lists per game; TTS reads
  the prompt aloud (visual "Find:" prompt works without a voice).
- 5 correct answers advance a level (max 4), +10 points each.
- Hub refreshes score/level on resume so returning from a game shows
  the updated totals immediately.
