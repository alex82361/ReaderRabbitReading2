# Verification Log — Reader Rabbit Reading 2 (Android port)

Verified 2026-12-27 on emulator `Medium_Phone_API_37.0` (emulator-5554,
API 37.0 / Android 17) with Android Studio's SDK + `adb`/`logcat`.
APK: `app/build/outputs/apk/debug/app-debug.apk` (29 MB, `assembleDebug` SUCCESS).

## Source-media fidelity (original game)

Every SMK on the original CD was parsed from its header: **all 32 are
640×480, 8 fps, 22050 Hz mono**. The shipped MP4s match duration,
resolution, and frame rate exactly (audio resampled 22050 → 44100 Hz
mono AAC). The defects were in the Kotlin flow, not the media.

Malware gate before any fix: ISO MD5 `c892588d95792131926e147b0f29bd0e`
matches archive.org; 161 files extracted; all SMKs valid; YARA scan
clean (no suspicious-API/packer/script/persistence hits); PE imports
contain no `wininet`/`urlmon`/`wsock`. (ClamAV DB was Cloudflare-blocked
from this host — YARA + PE/import + integrity verdict only.)

## End-to-end results (all passed, logcat clean — no FATAL)

| Flow | Result |
|---|---|
| Opening (`opening.mp4`, 58.6 s) → tap | HubActivity resumed |
| Hub game button (ANIMALS) | PlayActivity, intro video + TTS prompt, 4 choices |
| 5 correct answers (level 1) | "Correct! n / 5" each round, then "Level complete!" + `lvltr1` (6.75 s) → Hub; prefs `score=50, level=2` |
| Seeded level 4, 5 correct answers | "Level complete!" + `closing` (65.1 s) → Hub; prefs `score=50, level=4` (capped) |
| WATCH DEMOS | DemoActivity launches, first demo plays; Back returns to hub |
| EXIT | `mmexit` (3.38 s) plays, then app exits to launcher |

## Bugs fixed in this branch

1. **"Correct!" never heard** — `nextRound()`/`finishLevel()` used
   `QUEUE_FLUSH`, wiping the queued "Correct!" utterance. Now delayed
   1.1 s with the choice grid locked meanwhile (also prevents double-tap
   double-counting).
2. **Closing video never played** — `finishLevel()` played
   `lvltr{nextLevel}` forever. Now levels 1–3 play `lvltr{completed}`,
   level 4 plays `closing`.
3. **Menu audio under gameplay** — no lifecycle handling; the looping
   `mainmenu` kept playing under games/demos. `VideoHelper.pause()/
   resume()` wired into `onPause`/`onResume` of all four activities.
4. **Silent video fallback** — `VideoHelper.raw()` fell back to
   `opening` on unknown names, masking missing assets. Now throws
   `IllegalArgumentException`; `playRaw` logs video errors and always
   fires the end callback once.
5. **Double Hub launch** — `MainActivity.goHub()` could fire from both
   tap and completion; guarded with a flag.
6. **Opening tap did nothing** — `VideoView` consumes touches, so
   `setOnClickListener` never fired on the emulator. Replaced with an
   `ACTION_UP` `OnTouchListener` (tap = skip opening).
7. **Orphan assets removed** — `mv107a.mp4`, `v241110.mp4`
   (unreferenced, no SMK source).
8. **Build** — `compileSdk`/`targetSdk` 37 → 36 (API 37.0 is a future
   platform AGP 8.13.2 does not know; the app uses only legacy APIs).
   Gradle 8.14.8 distribution had to be re-downloaded (0-byte stub);
   build uses a local Temurin JDK 21 (system Java 17 is JRE-only;
   Android Studio's JBR is Java 25, which Kotlin 2.0.20 cannot parse).

## Known limitations

- `lvltr4` and `lvltrrr` remain unused (harmless leftovers).
- TTS timing is verified by UI state/logcat, not by audio capture.
- First-run SharedPreferences seeding via file edit only works when
  the app process is stopped (in-memory cache), as seen during testing.
