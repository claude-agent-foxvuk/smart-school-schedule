# Smart School Schedule

A native Android school timetable built with Kotlin, Jetpack Compose, and Material 3 Expressive. No WebView, embedded HTML, or network access is used at runtime.

## Features

- Live countdown for the current lesson or break, with a lightweight progress indicator and urgency colors.
- Fixed bell schedule, day tabs, lesson rooms, and gap-aware break lengths.
- Starts with an empty timetable; no demo lessons are preloaded. The user fills and saves the regular weekly schedule.
- Persistent weekly base timetable plus temporary current-week changes that reset automatically when the ISO week changes.
- An optional built-in timetable template and user-created reusable presets.
- JSON import/export through Android's system document picker. Imports are validated and require confirmation before replacing local data.
- Schedule snapshots are persisted through one serialized, latest-state-wins writer; load and write failures are reported instead of silently resetting data.
- System light/dark theme, safe status/navigation-bar insets, and adaptive neon-violet clock launcher icon.
- Settings data and JSON backup serialization run off the main thread; the editor uses a lazy list.
- The live timer is isolated to its own card, lesson highlighting updates at a lower cadence, and no perpetual animation runs while idle.

**Migration from the old WebView build:** its browser storage is separate from native app storage. Before replacing/uninstalling the old APK, export a JSON backup there; the native app accepts the existing `smart-school-schedule` backup format and can import that file.

## GitHub Actions APK release

The workflow at `.github/workflows/build-apk.yml` runs the local unit tests and builds the APK on every push to `main` or `master`, and can also be run manually from **Actions → Build native APK and refresh latest release → Run workflow**.

Each successful build updates the same mutable `latest` Git tag and the same **Latest build** release. The release contains `app-debug.apk` as a direct downloadable APK asset—there is no Actions artifact ZIP to extract. Old release assets with the same filename are replaced. The APK is debug-signed for sideloading, not for Google Play. Because each hosted runner has its own debug key, installing a new build may require uninstalling the previous debug build first.

The workflow needs `contents: write` permission, already declared in YAML. If repository policy blocks it, enable **Settings → Actions → General → Workflow permissions → Read and write permissions**.

## Repository metadata

- Name: `smart-school-schedule`
- Description: `Offline Android school timetable with a live bell countdown, weekly overrides, reusable presets, and JSON backup/restore.`
- Suggested topics: `android`, `kotlin`, `jetpack-compose`, `school-timetable`, `offline-first`

## Privacy

The built-in preset includes the timetable and room numbers supplied for this app. Keep the repository private unless you have permission to publish those details or replace them with generic sample data.

## Versioning

The Android package is pinned at `versionCode 1` and `versionName 1.0`; do not change either without an explicit request.

## Toolchain

The project targets Android API 37.1 and uses Android Gradle Plugin 9.3.1 with Gradle 9.5.0. The workflow explicitly installs `platforms;android-37.1`, required by the Compose Material 3 Expressive dependency set.
