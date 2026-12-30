# Reader Rabbit's 2nd Grade (RR2GWINCD.iso) vs Reader Rabbit Reading 2 — comparison/audit

**Decision (confirmed by owner): audit only. Nothing from `RR2GWINCD.iso`
was merged into Reading 2, and nothing from Reading 2 was merged into the
Grade 1 or 2nd Grade work. They are three distinct games with three distinct
ISOs.**

## Identity

| | Reader Rabbit's 2nd Grade | Reader Rabbit Reading 2 |
|---|---|---|
| ISO | `RR2GWINCD.iso` (266 MB, extracted 234 MB, 191 files) | `RRR2CD.iso` (134 MB, volume `RRR2CD`) |
| Android package | — (no project exists yet) | `com.example.readerrabbitreading2` |
| Game content | BEZEL, EMAIL, JOURNAL, MMIRROR, RUNWAY, SCIENCE, TURRET, WORLD; Skillway `SW01`–`SW30.RSC` | WM/MP/VP/AD games from `WMDB`/`ADDB`/`VPDB` data; demos WMDEMO4 etc. |
| ISO media | 66 `.RSC`, 8 `.SMK`, 20 `.BMP`, 18 `.EXE`, 1 `.WAV` | `RSC__WM*.RSC`, `RSC__WMTRANS.SMK`, `RSC__WMDEMO4.SMK` |
| Android state | Not built | Signed release APK v2 (44 MB), verified playable end-to-end |

## Why they must not be merged

1. Different titles, curricula, and resource schemas (2nd Grade Skillway
   SW01–SW30 vs Reading 2's WM/MP/VP/AD databases).
2. Asset names that look similar (`WM*`, `RSC__*`) are not interchangeable:
   Reading 2's speech/data lookups are keyed to its own `WMDB`/`ADDB`/`VPDB`.
3. A prior scan of the Reading 2 release APK (2,243 entries) found **none**
   of the suspected 2nd-Grade assets (`241110`, `mv107a`, `auto16`,
   `auto256`, `autoloop`, `ws*.wav`) — Reading 2 was clean before this audit
   and remains clean after it.

## What this round changed (Reading 2)

- **Added:** this comparison document (`docs/COMPARISON_RR2G_VS_READING2.md`)
  and a `CHANGELOG.md` entry; a signed release rebuilt from the existing
  keystore and published as a new GitHub release.
- **Fixed:** none — no code changes; the rebuild is a re-release of the
  verified build plus documentation.
- **Removed:** none.
- **Explicitly not done:** no 2nd Grade assets merged; no new gameplay.
