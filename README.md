# 2048

A classic 2048 game for Android, built with Kotlin. Slide tiles, merge matching
numbers, reach the 2048 tile — then keep going endlessly for a high score in
the lakhs.

![Gameplay](screenshot.png)

![2048 logo](logo.png)

**Latest release: v1.7** — download [`Game2048-v17.apk`](Game2048-v17.apk)
and install it on your Android phone.

## Features

- Classic cream/taupe 2048 look: big bold title, SCORE / HIGH SCORE boxes,
  undo and restart buttons, rounded tiles with the original colour palette
- Smooth tile movement: tiles visibly slide into place (~110 ms), new
  tiles grow in, and the score counts up
- Swipe in any direction to slide all tiles; equal tiles merge into one tile
  of double value, and the tile colour changes as the value grows
  (2 → 4 → 8 → 16 → 32 → 64 → 128 → 256 → 512 → 1024 → 2048 → 4096 → …)
- **Win and continue:** making the 2048 tile shows a "YOU WIN!" screen —
  tap anywhere to close it and keep playing endlessly (4096, 8192, 16384…)
  to push your score into the lakhs. The win screen shows only once per game
- **Progress saved:** board, score and undo state persist — close and reopen
  the app and your game is exactly where you left it (restart starts fresh)
- **Loading screen:** BHRGV DESIGNS splash with logo, shine sweep and loading
  bar for 1.5 seconds on launch
- **Persistent high score:** stored on the device, it stays until you beat it —
  it never resets on a new game, restart, or app update
- Undo (one step back) and restart buttons
- Game over detection when the board is full and no merges are possible
- New tiles spawn after every valid move: 2 (90% chance) or 4 (10% chance)
- Small and light: the APK is about 1 MB, no ads, no internet permission,
  no accounts — everything runs offline on the device
- Patch updates install over the existing app; your high score is preserved

## How to play

1. Swipe up, down, left, or right — every tile slides as far as it can.
2. When two tiles with the same number collide, they merge into one tile with
   double the value, and your score increases by the merged value.
3. After each move a new 2 or 4 tile appears in a random empty cell.
4. Reach the **2048** tile to win, tap to continue, and keep merging bigger
   tiles for a higher score.
5. The game ends when the board is full and no two neighbouring tiles match.

Tip: keep your biggest tile in a corner and build a descending chain along
one edge.

## Install (APK)

1. Download [`Game2048-v17.apk`](Game2048-v17.apk) from this repository.
2. Open it from your phone's **Files / Downloads** app and tap **Install**.
   If Android asks, allow installs from that app ("Install unknown apps").
3. If a file manager shows the APK as a document/PDF, open it with
   **Files by Google → Downloads** instead, and make sure the file name ends
   in `.apk` (a trailing ` (1)` breaks the extension).
4. Updating from an older version: just install the new APK over the old one —
   no need to uninstall, and your high score is kept.

Requirements: Android 7.0 (API 24) or newer.

## Build from source

Open the project in Android Studio and run the `app` configuration, or from
the command line:

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

- Language: Kotlin (plain Android `Activity` + custom `View` canvas drawing,
  no AndroidX/AppCompat dependencies)
- `compileSdk` / `targetSdk`: 34 · `minSdk`: 24
- Package: `com.bhrgv.game2048`

## Project structure

```
app/src/main/java/com/bhrgv/game2048/
  GameLogic.kt     Board, moves, merges, score, undo, win/game-over state
  MainActivity.kt  UI drawing (canvas), swipe/tap input, high-score storage
app/src/main/res/  Launcher icon and strings
tests/
  Test2048.kt      JVM logic tests (slides, merges, undo, win-continue, …)
  Stress.kt        500 random games, checks tile/score invariants
```

## Tests

The game logic is covered by JVM tests (46 checks) plus a 500-game stress
run, including: sliding in all four directions, merge rules (no chain
merges), undo/restart, game-over detection, win overlay showing once,
continuing past 2048 (2048+2048=4096, 4096+4096=8192), and scores crossing
10 lakh (1,000,000).

## Version history

- **v1.7** — BHRGV DESIGNS loading screen (1.5s, logo, shine sweep on text,
  gold loading bar) and full game-state persistence: board/score/win/
  game-over/undo restore exactly after closing and reopening. Patch update
  over v1.6, high score preserved.

- **v1.6** — Merged tile number and colour now switch directly/instantly at
  collision (2+2 becomes 4 immediately, no number transition). Smooth slide,
  spawn grow-in and score count-up unchanged. Patch update over v1.5, high
  score preserved.

- **v1.5** — New app icon: simple sober gold 2048 tile logo on a light
  yellow/ochre background with tile reflection (adaptive icon + all
  densities). No gameplay changes. Patch update over v1.4, high score
  preserved.

- **v1.4** — Smooth tile movement: short ~110 ms slide animation when tiles
  move/collide, subtle spawn grow-in, score count-up. No gameplay changes.
  Patch update over v1.3, high score preserved.

- **v1.3** — Win-and-continue: "YOU WIN!" overlay closes on tap and the game
  continues endlessly past 2048; colours for 4096–32768 tiles; score text
  scales for lakh scores. Patch update over v1.2, high score preserved.
- **v1.2** — Fixed swipe input, merge logic, and high-score persistence.
- **v1.1** — Classic UI matching the reference look.
- **v1.0** — First build.

---

Made by **BHRGV DESIGN**.
