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
| Look | Follows the website (blokora.genoma.in): black, glossy neon blocks, Unbounded / Manrope / Silkscreen |
| Brand | GENOMA × BLOKORA; the GENOMA studio logo opens the app |
| Accounts | Optional Sign in with Google through Firebase Auth; stats sync to Firestore (`users/{uid}`); guests play fully offline |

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
  Home finishes the activity until the home screen arrives in Step 14 (the game is saved).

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

### [x] Step 13 — Visual refresh from the website
Requested 2026-12-16: the app takes its look from the website (`../block-game_website`, blokora.genoma.in).
- Colours: black page, white type, muted `#a1a1aa`, and the site's seven colours (bolt, sun, mint,
  flame, grape, aqua as the six block families; candy for combos). The light theme keeps the same
  blocks on a white page.
- Glossy blocks as on the site: dark base, bright face gradient, white highlight streak, soft glow
  in the block's own colour (full on black, faint on white). Face gradients are cached per colour/size.
- Type: Unbounded (display, numbers, buttons), Manrope (text), Silkscreen (pixel tags). Static
  Latin instances converted from the site's own font files; OFL licences in `assets/licenses/`.
- Components: rainbow-rim primary button (floods on press), ringed secondary button, cards,
  stat tiles with coloured numbers, pixel tags, `TileGridBackdrop`, `FallingPieces`, `RainbowText`,
  the "GENOMA × / BLOKORA" lockup; launcher icon recoloured to the site's mark.
- **Done when:** the game screen, overlays and design catalog use the new tokens in both themes;
  build and tests green.

### [x] Step 14 — Studio splash, Home, Settings, navigation (was Step 13)
- Splash: the system splash (core-splashscreen) shows the GENOMA studio logo on white; the
  Compose splash takes over with the same logo in the same place, adds a loading bar and holds
  for at least 1.6 s while saved data loads, then fades into the app.
- Home: lockup, Play / Continue + New game, best score, stats, Daily Challenge (disabled,
  "Coming soon"), Settings and Profile buttons, animated tile-grid backdrop.
- Settings: sound, haptics, theme, reset statistics (with confirmation), privacy, version.
- `AppNavigation` with Navigation Compose. The theme setting now drives the whole app.
- **Done when:** every screen is reachable and every button works.
- Built: `Theme.Blokora.Starting` + `installSplashScreen()`, `SplashScreen` (288 dp logo image so the
  hand-over from the system splash is invisible), `HomeScreen`, `SettingsScreen`, `AppNavigation`
  (taps only navigate from the resumed screen, so double taps can't stack screens), `BlokoraApp`
  (theme from settings, status-bar icon colour per screen). ViewModel tests for splash, home, settings.
  On-device pass is part of Step 16.

### [x] Step 15 — Google sign-in, Login and Profile
- Sign in with Google through Credential Manager (`GetSignInWithGoogleOption`), no server: the
  ID token's name, email and photo become a local profile (DataStore `account`); the photo is
  cached in app storage so it shows offline. Sign-out clears the credential state.
- Web client ID from `blokora.googleWebClientId` (local.properties or gradle.properties) →
  `R.string.google_web_client_id`; without it the button says sign-in isn't set up.
- Login (first launch): Continue with Google, or Play as guest. Guests can sign in later from Profile.
- Profile: avatar, name, email, member since, lifetime stats, sign out (with confirmation).
- Splash routes to Login until the player has chosen, then to Home.
- **Done when:** repository and ViewModel tests pass; sign-in works on a device once the
  OAuth clients exist in Google Cloud.
- Built: `account/` (`AccountRepository` on DataStore `account`, `CredentialManagerGoogleAuth`,
  `FileProfilePhotos`, `AccountService`), `LoginScreen`, `ProfileScreen` (guests sign in right there),
  avatar button on Home, account row in Settings. Credential Manager R8 keep rule added.
- Superseded by Step 15b: sign-in now goes through Firebase, and the client ID comes from
  google-services.json.

### [x] Step 15b — Firebase: sign-in and cloud stats
- Firebase Auth signs in with the Google ID token (`GoogleAuthProvider`), so the player has the
  same user ID on every phone. `FirebaseGoogleAuth` replaces `CredentialManagerGoogleAuth`.
- Firestore `users/{uid}`: name, email, photoUrl, createdAt, lastSignInAt, updatedAt, bestScore,
  gamesPlayed, totalLinesCleared, bestCombo. `firestore.rules` lets each player touch only
  their own document, with type checks.
- `CloudSync`: the phone's DataStore stays the copy the game reads (offline play unchanged).
  Each finished game adds to the account (`FieldValue.increment`, queued offline); bests rise
  through a transaction, never down; on app start the account's stats come down (field-wise max).
  On first sign-in a guest's stats join the account. Sign-out takes the account's stats off the
  phone; signing in brings them back. Resetting stats while signed in resets the account's too.
- Delete account on Profile (Play policy): confirm, pick the Google account again
  (re-authentication), delete the Firestore document, then the Firebase user.
- The google-services plugin is applied only when `app/google-services.json` exists, so the app
  builds without it (sign-in then says it isn't set up). Firebase BOM 34.18.0: 35.x ships
  firebase-auth built with Kotlin 2.4.
- **Setup still needed (Firebase console):**
  1. Create a project; add an Android app with package `com.genoma.blokora.game` and the debug
     SHA-1 (`keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`).
  2. Authentication → Sign-in method → enable Google (set the support email).
  3. Firestore Database → create (production mode), then publish `firestore.rules`.
  4. Download `google-services.json` (after steps 1–2, so it has the Web client) into `app/`.
  5. Before release: add the upload-key and Play App Signing SHA-1s, re-download the file.

---

## Phase 4 — Hardening and release

### [ ] Step 16 — Device testing and bug fixes
- Emulators: small phone API 26, standard phone API 36, tablet. Font scale 1.3×, dark mode, rotation, process death, background/foreground mid-drag.
- Sign-in: no Google account, cancelled picker, airplane mode, sign out and back in.
- Cloud stats: play offline then reconnect, two phones on one account, guest progress joining
  an account, reset while signed in, delete account (and sign in again afterwards).
- **Done when:** a written test pass with no open bugs.

### [ ] Step 17 — Performance
- No recomposition per drag frame outside the drag layer; stable/immutable UI state; draw board in one Canvas.
- Baseline profile (optional).
- **Done when:** smooth drag on a low-end emulator profile.

### [ ] Step 18 — Release build
- R8/minify and resource shrinking, ProGuard rules, version code/name, adaptive icon.
- Signing config read from `keystore.properties` (never committed).
- Release and Play App Signing SHA-1s added to the Firebase Android app; google-services.json re-downloaded.
- Play Console: Data safety (name, email, photo, game stats; linked to the account; deletion
  available in the app) and an account-deletion web link.
- `gradlew bundleRelease` → AAB; README with build, test and run commands.
- **Done when:** signed release AAB builds and runs.
