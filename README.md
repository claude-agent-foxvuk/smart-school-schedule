# Smart School Schedule

A native Android school timetable built with Kotlin, Jetpack Compose, and Material 3 Expressive. The app contacts GitHub only to check and download its own APK updates; timetable data remains stored locally.

## Features

- Material 3 Expressive visual system with a softly layered surface backdrop, asymmetric rounded cards, animated day-selector shapes, vivid status colors, and clear editor hierarchy.
- Live countdown for the current lesson or break, with expressive animations, timer pulse, critical-time shake, gradient hero card, animated progress, and page transitions.
- Fixed bell schedule, animated day tabs, lesson rooms, and gap-aware break lengths.
- A local **Игры** tab with six offline mini-games: Snake, Tetris, Block Blast, Doodle Jump, Tic-Tac-Toe, and Battleship. The adjacent **Нейросеть** tab is marked **СКОРО** and explains that the planned entertainment model will run locally without internet. Snake is swipe-controlled; Block Blast supports drag-and-drop with a snapping placement ghost, line-clear preview, and tap-to-place; Doodle Jump has a simple yellow ball mascot with oval eyes and a smile, plus spring, jetpack, and shield pickups with particle effects. Tic-Tac-Toe uses full minimax, prioritizing a win over a draw, and can occasionally make a mistake. Battleship follows Russian paper-game fleet and turn rules with no-touch placement and a probability-density hunt/target AI. Game progress is session-only and never changes timetable data.

### Game controls and rules

- **Block Blast:** 8×8 board; pick any of the three pieces in any order, then drag it to the board or select it and tap a target cell. The ghost snaps to a legal board origin and previews completed lines; invalid overlaps are shown in red. Pieces do not rotate, rows and columns clear together, and blocks do not fall. The next tray is chosen to keep pieces playable during normal play. A hidden endgame pressure begins after a random 10-15 minutes; it continues without a fixed tray limit and increasingly may deal impossible pieces until no legal move remains, without a special on-screen announcement.
- **Tic-Tac-Toe:** you play X and move first. The bot searches the complete game tree with minimax, prioritizes a win and settles for a draw only when it cannot force a win. It may occasionally make a mistake.
- **Battleship:** uses the Russian paper-game fleet on a 10×10 grid: one 4-deck, two 3-deck, three 2-deck, and four 1-deck ships. Ships must be separated by at least one water cell, diagonals included. A hit or sinking gives the shooter another shot; a miss passes the turn. Sinking automatically marks the surrounding water. The bot uses a probability-density map, excludes fired/known-water cells, and focuses on unresolved hits; it only observes feedback from its own shots.
- **Snake / Doodle Jump:** swipe to turn the snake; steer the jumper by moving a finger left/right. Tetris retains its on-screen controls. Game state resets when leaving the game.
- Starts with an empty timetable; no demo lessons are preloaded. The user fills and saves the regular weekly schedule.
- Persistent weekly base timetable plus temporary current-week changes that reset automatically when the ISO week changes.
- Built-in timetable template labelled **Готовый шаблон** (stable internal preset ID) and user-created reusable presets.
- JSON import/export through Android's system document picker. Imports are validated and require confirmation before replacing local data.
- Schedule snapshots are persisted through one serialized, latest-state-wins writer; load and write failures are reported instead of silently resetting data.
- Built-in rotating diagnostics log app lifecycle, updater results, schedule-storage failures, and uncaught crash stacks. **Settings → Diagnostics** lets you view, filter, copy, export, refresh, and clear logs; timetable and backup contents are excluded.
- System light/dark theme, safe status/navigation-bar insets, and adaptive neon-violet clock launcher icon.
- Settings data and JSON backup serialization run off the main thread; the editor uses a lazy list.
- Mandatory GitHub update check when the app opens, then every 10 seconds while it remains in the foreground. No checks run while the app is in the background or closed. CI publishes a tiny update manifest to the latest release; new APKs are downloaded only when its build ID changes. The foreground app opens Android's installer, where the user must confirm, and blocks the timetable until installation.

**Android installation limits:** Android owns APK installation. The app can open the system installer but cannot silently approve it. The user must confirm each update in Android's installer; the “install unknown apps” permission is typically granted once for this app, but that does not remove the per-update confirmation. Android also allows users to force-stop or uninstall any ordinary app. If GitHub cannot be reached, the app allows offline use rather than making the timetable unusable because of a temporary network/API outage; the next launch or return to the foreground retries.

**First transition to the persistent signing key:** older APKs were signed with a GitHub Actions runner debug key. Android rejects APKs signed by a different key, so the first install of the new persistent-key APK may require backing up timetable JSON and uninstalling the old APK once. Subsequent APKs built by this repository workflow use the same key and can update over the installed app.

**Migration from the old WebView build:** its browser storage is separate from native app storage. Before replacing/uninstalling the old APK, export a JSON backup there; the native app accepts the existing `smart-school-schedule` backup format and can import that file.

## GitHub Actions Release APK and update service

The workflow at `.github/workflows/build-apk.yml` runs unit tests and builds the `assembleRelease` APK (R8 and resource shrinking are disabled for the current startup-compatibility diagnostic) on every push to `main` or `master`, and can also be run manually from **Actions → Build Release APK and refresh latest release → Run workflow**. Each successful run updates the mutable `latest` Git tag and **Latest build** GitHub Release with `app-release.apk`. CI signs it with the repository's persistent update key so later APKs can update it in place. The release includes `update-manifest.json`; the foreground app polls this small asset (not the GitHub REST API) and compares its build ID with the embedded commit ID. This is independent of the user-facing Android version.

Before the first workflow run, add these repository **Actions secrets**:

- `RELEASE_KEYSTORE_BASE64` - base64-encoded contents of the private `.jks` update-signing key supplied separately from the source ZIP.
- `RELEASE_KEYSTORE_PASSWORD` - keystore password.
- `RELEASE_KEY_ALIAS` - `smart-school-release`.
- `RELEASE_KEY_PASSWORD` - private-key password.

Do not commit or put the keystore/passwords in the public repository or source ZIP. Keep a secure backup of the signing key: future APKs must be signed with the same key. The workflow fails rather than publishing with an ephemeral runner key if signing secrets are missing.

The workflow needs `contents: write` permission. If repository policy blocks it, enable **Settings → Actions → General → Workflow permissions → Read and write permissions**.

## Versioning

The Android package stays at `versionCode 1` and `versionName 1.0`, as requested. The updater's separate build ID is the full Git commit SHA embedded by CI, allowing it to distinguish a later APK without changing the displayed app version. Because the requested version fields stay fixed, verify same-version-code sideload updates on the target Android device; if its installer rejects them, the OS will refuse the update and the app cannot work around that without changing `versionCode`.

## Repository metadata

- Name: `smart-school-schedule`
- Description: `Offline Android school timetable with a live bell countdown, weekly overrides, reusable presets, JSON backup/restore, and GitHub APK updates.`
- Suggested topics: `android`, `kotlin`, `jetpack-compose`, `school-timetable`, `offline-first`

## Privacy

Diagnostic exports include app/device/Android versions, timestamps, lifecycle events, and exception stack traces; schedule and backup contents are excluded. Review a log before sharing it. The built-in preset includes timetable and room numbers supplied for this app. Keep the repository private unless you have permission to publish those details or replace them with generic sample data.

## Toolchain

The project targets Android API 37.1 and uses Android Gradle Plugin 9.3.1 with Gradle 9.5.0. The workflow explicitly installs `platforms;android-37.1`, required by the Compose Material 3 Expressive dependency set.
