# Audit: Reader Rabbit's 2nd Grade — Android port feasibility

Date: 2026-12-31. Scope: audit only. No code, assets, or repo created;
no assets merged into Reading 2 or Grade 1.

## Source of truth

- ISO: `RR2GWINCD.iso` (266 MB), extracted to `iso_extract/rr2g`:
  **191 files, 244,186,713 bytes**.
- Inventory: `work/rr2g_inventory.json`.
- Extensions: `.RSC` 66, `.BMP` 20, `.EXE` 18, `.TXT` 15, `.MPS` 14,
  `.DLL` 11, `.SMK` 8, `.GRP` 6, `.INI` 6, `.ICO` 4, `.WAV` 1.
- Content: BEZEL, EMAIL, JOURNAL, MMIRROR, RUNWAY, SCIENCE, TURRET,
  WORLD; Skillway `SW01`–`SW30.RSC`.

## Distinct from the other two games

| | 2nd Grade | Reading 2 | 1st Grade |
|---|---|---|---|
| ISO | `RR2GWINCD.iso` | `RRR2CD.iso` | `RR 1st Grade.iso` |
| Android package | — (none exists) | `com.example.readerrabbitreading2` | `com.readerrabbit.game` |
| Release state | Not built | v1.0.3 published, 44 MB | v1.1-shell-ne-research, 77 MB shell |

A prior scan of the Reading 2 release APK (2,243 entries) found **none**
of the suspected 2nd-Grade assets (`241110`, `mv107a`, `auto16`,
`auto256`, `autoloop`, `ws*.wav`) — the games are separate and clean.

## Port feasibility notes

- The 66 `.RSC` files here use the same NE resource family as Grade 1,
  so the Grade 1 extraction/decode work (`ne16`, `NC1` research)
  transfers directly — but each game's resource *types and scripts*
  are its own; do not assume Grade 1's type mapping applies.
- 20 `.BMP` and 8 `.SMK` files are directly convertible, unlike Grade
  1's `NC1` sprites, so a 2nd Grade port could start from visible
  artwork sooner than Grade 1 could.
- 18 `.EXE` files are Windows 3.1-era; the port would be a fresh
  reimplementation driven by the `.RSC`/`.BMP` data, not a wrapper.

## Recommendation

Build the 2nd Grade port as its **own** project/repo (own package,
own keystore), reusing only the *tooling* (NE extraction, WAV/BMP
conversion) from Grade 1. Do not create it until the Grade 1 `NC1`
decoder work is understood, so the same codec effort is shared.
