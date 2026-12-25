# Playability Verification — 2026-12-24

Verified on this device with Android Studio's SDK: Pixel_9_Pro_XL AVD,
Android 17 (SDK 37), API level matching compileSdk/targetSdk 37.

## Build
- `./gradlew clean assembleDebug` → BUILD SUCCESSFUL.
- APK: `app/build/outputs/apk/debug/app-debug.apk` (20 MB)
  sha256 `351bf4e02794d6fd0465276f1024f8e2f51b2f19160cdf10cc7d95f741a214d7`
- All 31 raw MP4s verified decodable (H.264 + AAC, ffprobe).

## Bugs found and fixed during verification
1. `activity_hub.xml` / `activity_play.xml`: TextViews and Buttons lacked
   `layout_width`/`layout_height` → `InflateException` crash on opening
   the hub. Layouts rewritten; hub and play screens now inflate.
2. `PlayActivity`: first prompt was spoken before TTS initialized and
   was dropped. Prompt now starts on TTS init (starts either way, so
   the visual prompt works without a voice).
3. `HubActivity`: score/level were read only in `onCreate`, so the hub
   showed stale totals after returning from a game. Now refreshed in
   `onResume`.
4. Build tooling: `gradlew` was a stub pointing at a bundled Gradle 8.6
   (incompatible with AGP 8.13.2). Regenerated a real Gradle 8.14.8
   wrapper; removed the bundled Gradle distributions.

## Playtest (adb + uiautomator, real taps on the emulator)
- Opening video plays; tap advances to the hub (all 6 buttons shown).
- WordMine: completed a full level — 5/5 correct answers, level
  transition played, hub then showed **Score: 50, Level: 2**; raw
  `shared_prefs/score.xml` confirmed `{score=50, level=2}`.
- MatchPatch at Level 2: wrong tap → "Try again!"; correct tap →
  "Correct! 1 / 5".
- Fish/VP and Animals/AD (second pass): both launched, correct tap →
  "Correct! 1 / 5", Back returned to the hub, no crashes.
- Demos: all 16 demo buttons listed (WM/MP/VP/AD × 4); Back returns
  to the hub.
- Exit: exit movie plays, app returns cleanly to the launcher.
- **Zero `FATAL EXCEPTION` / crash entries in logcat for the session.**

## Status
Playable end-to-end: opening → hub → all four games → demos → exit,
with persistent score/level progression.
