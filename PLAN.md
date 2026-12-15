# BLOKORA — Build Plan

Kotlin · Jetpack Compose (Canvas) · MVVM · StateFlow · DataStore · manual DI · JUnit · minSdk 26

Each step ends with a check that must pass before the next step starts.
Tick the box when it's done.

## Toolchain (set up in Step 1, 2026-12-13)

- AGP 9.4.1 (built-in Kotlin) · Gradle 9.6.0 · Kotlin 2.2.10 · JDK: Android Studio's bundled JBR.
- Compose BOM 2026.09.00 (Compose 1.12.1). The newer BOM 2026.12.00 (Compose 1.13) needs
  compileSdk 37.1, and only platform 37.0 is installed. To upgrade later: install
  Android SDK Platform 37.1 in Android Studio's SDK Manager, then bump `compileSdk` and `composeBom`.
- Virtual device: `Blokora_Pixel_API_36` (1080×2400, 420 dpi, API 36, 16 KB page image).

## Decisions

| Decision | Value |
|---|---|
| applicationId / package | `com.genoma.blokora.game` |
| SDK levels | minSdk 26, compileSdk/targetSdk 37 |
| Orientation | Portrait only |
| Themes | System / Light / Dark |
| Sounds | Original, generated in code (no third-party assets) |
| Combo rule | Streak grows on every move that clears a line; resets after a move that clears nothing (grace moves configurable) |

---

## Phase 1 — Project and game engine

### [x] Step 1 — Project scaffold
- Gradle Kotlin DSL, version catalog (`libs.versions.toml`), Gradle wrapper, single `app` module.
- Dependencies: Compose BOM, Material 3, Navigation Compose, Lifecycle ViewModel Compose,
  DataStore Preferences, core-splashscreen, Coroutines, JUnit 4, coroutines-test.
- Package root `com.genoma.blokora.game`; layout: `data/`, `domain/model/`, `domain/engine/`, `presentation/{splash,home,game,settings,components,theme}/`, `navigation/`, `di/` (each folder is created by the step that adds its first file).
- `.gitignore`, `git init`.
- **Done when:** `gradlew assembleDebug` succeeds and an empty Compose screen opens on the emulator.

### [x] Step 2 — Domain models
- `Position(row, col)`.
- `BlockShape`: normalized row-major cell offsets, width/height, colour slot, id, `rotatedClockwise()`, `fromPattern("#.", "##")`. Immutable.
- `ShapeCatalog.classic`: dot, I2–I5, 2×2, 3×3, 2×3 slab, small and large corners, L, J, T, S, Z. Rotations are generated; each family's weight is split across its rotations. 6 colours, one per family kind.
- `GameBoard`: immutable grid (flat private `IntArray`, 0 = empty, >0 = colour), `get`, `isEmpty`, `isRowFull`/`isColumnFull`, `withCells(...)`, `withCleared(rows, cols)`, `toCellArray`/`fromCellArray` for saving, `fromRows(...)` for tests.
- `GameState`: board, tray (3 nullable slots), score, combo streak, moves since last clear, best combo, lines cleared, moves, isGameOver.
- 29 model tests (`domain/model/*Test.kt`).
- **Done when:** module compiles; models are pure Kotlin with no Android imports.

### [x] Step 3 — Engine components
- `PlacementValidator`: `canPlace(board, shape, origin)` (bounds + overlap), `validOrigins(board, shape)`, `canPlaceAnywhere(board, shapes)`.
- `LineClearEngine`: find all full rows **and** columns on the post-placement board first, then clear their union in one pass (so a cell at a row/column intersection is cleared once and counted correctly).
- `ScoringConfig` + `ScoreManager`: 1 pt per placed cell, 10 pts per line, multi-line bonus, combo multiplier — all values in the config.
- `BlockGenerator`: seeded `Random`, weighted picks, guarantees at least one of the three new shapes fits the current board when possible.
- `GameController`: `newGame()`, `place(slot, origin): MoveResult`. Order: validate → place → detect lines → clear → score → refill tray if empty → game-over check.
- `MoveResult`: placed cells, cleared rows/cols, points breakdown, combo, game over — the UI uses it to drive animations.
- **Done when:** compiles; no Compose or Android types in `domain/`.

### [x] Step 4 — Unit tests (gate for Phase 2)
Tests for: valid placement · invalid placement · overlap · out-of-bounds (every edge) · row clear · column clear · simultaneous row + column clear (intersection cell) · multi-row clear · score calculation · combo build-up and reset · game-over detection · block generation (determinism with seed, weights, "at least one fits").
- **Done when:** `gradlew testDebugUnitTest` is green. No UI work until it is.

---

## Phase 2 — Playable game

### [x] Step 5 — Design system and logo
- `BlokoraColors` (soft background, surfaces, one accent, 5–6 muted block colours), light and dark sets.
- `BlokoraTypography`, `Spacing`, `Shapes`, elevation and shadow tokens.
- `BlokoraLogo` composable: wordmark plus a geometric block mark, also used for the adaptive launcher icon.
- Reusable components: `PrimaryButton`, `IconButton` with press feedback, `StatTile`, `ScoreLabel`.
- **Done when:** a preview screen shows all tokens and the logo in both themes.

### [x] Step 6 — ViewModel, state and DI
- `AppContainer` (manual DI) created in `BlokoraApplication`.
- `GameViewModel`: `StateFlow<GameUiState>`; events `onDragStart`, `onDragMove`, `onDragEnd`, `onDragCancel`, `pause`, `resume`, `restart`, `toggleSound`.
- `PlacementSnapper` (domain): nearest-cell snapping with a short "magnet" to a valid neighbour.
- Survives rotation (ViewModel) and process death (game saved to DataStore after every move; the "new game" navigation flag is consumed through `SavedStateHandle`).
- Pulled forward from Step 10: the DataStore repositories (`GamePreferences`, `StatisticsRepository`, `SavedGameRepository` + `GameStateCodec`) behind interfaces, with fakes for tests.
- **Done when:** ViewModel tests pass (state after drop, invalid drop, restart).

### [x] Step 7 — Game screen layout
- Header: score, best, pause, sound toggle.
- Board drawn on one `Canvas` (grid, placed blocks with rounded corners and subtle shading).
- Tray with three slots, pieces scaled to fit.
- Responsive: board size = min(available width, share of height); works from small phones to tablets.
- **Done when:** the screen renders correctly on small, medium and large emulators.

### [x] Step 8 — Drag and drop
- Drag starts from a tray piece; the piece grows to board-cell size and lifts above the finger so the thumb doesn't cover it.
- Touch position → board coordinates using the board's measured bounds; snap to nearest cell.
- Ghost preview: translucent fill when valid, red tint/outline when invalid; highlight rows/columns that would clear.
- Drop on valid cell → place; otherwise animate the piece back to its slot.
- One-handed comfort: large touch targets on tray slots, drag works from anywhere in the slot.
- **Done when:** a full game can be played on the emulator with accurate snapping at the board edges.

### [x] Step 9 — Pause and game over
- Pause sheet: Resume, Restart, Home.
- Game-over screen: final score, best, improvement (+N or "New best!"), Play Again, Home.
- **Done when:** every button navigates correctly; a game ends exactly when no tray piece fits.
- Also: Back pauses / closes the menu / leaves a finished game; leaving the app (ON_STOP) pauses.
  Home finishes the activity until the home screen arrives in Step 13 (the game is saved).

---

## Phase 3 — Feel, screens, persistence

### [x] Step 10 — Persistence
- `GamePreferences` (DataStore): sound, haptics, theme.
- `StatisticsRepository` (DataStore): best score, games played, total lines cleared, best combo.
- Stats are recorded once per finished game.
- **Done when:** values survive app restart; repository tests pass.
- Also: corrupted files are replaced with defaults, and failed writes are skipped instead of
  crashing. Repository tests run on real DataStore files and reopen them to stand in for a restart.

### [x] Step 11 — Animations
- Placement pop (short scale), line-clear sweep (cells shrink and fade in order), combo label ("Combo ×3"), score count-up, button press scale, game-over entrance.
- Durations 120–350 ms; input is never blocked by an animation.
- **Done when:** animations play smoothly without dropped frames on a mid-range emulator.
- Built: `BoardEffects` (placement settle, ripple clear from the placed piece, grey-out sweep on game over),
  `MoveFeedback` ("Double! +120 Combo ×3" strip, a polite live region), `AnimatedScoreText`, `TrayDeal`
  (new pieces grow in one slot after another). All drawn from animation values read at draw time.

### [ ] Step 12 — Sound and haptics
- `SoundPlayer` (SoundPool) with original short sounds: pick, place, clear, combo, invalid, game over.
- `Haptics` wrapper: light tick on place, stronger on clear.
- Both respect settings and the in-game sound toggle.
- **Done when:** toggles turn each one off immediately.

### [ ] Step 13 — Splash, Home, Settings, navigation
- Splash: core-splashscreen + short logo animation → Home.
- Home: logo, Play, best score, stats, Settings, Daily Challenge (shown disabled, "Coming soon").
- Settings: sound, haptics, theme, reset statistics (with confirmation).
- `AppNavigation` with Navigation Compose.
- **Done when:** every screen is reachable and every button works.

---

## Phase 4 — Hardening and release

### [ ] Step 14 — Device testing and bug fixes
- Emulators: small phone API 26, standard phone API 36, tablet. Font scale 1.3×, dark mode, rotation, process death, background/foreground mid-drag.
- **Done when:** a written test pass with no open bugs.

### [ ] Step 15 — Performance
- No recomposition per drag frame outside the drag layer; stable/immutable UI state; draw board in one Canvas.
- Baseline profile (optional).
- **Done when:** smooth drag on a low-end emulator profile.

### [ ] Step 16 — Release build
- R8/minify and resource shrinking, ProGuard rules, version code/name, adaptive icon.
- Signing config read from `keystore.properties` (never committed).
- `gradlew bundleRelease` → AAB; README with build, test and run commands.
- **Done when:** signed release AAB builds and runs.
