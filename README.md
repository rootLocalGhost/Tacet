<p align="center">
  <img src="docs/assets/tacet-hero.svg" alt="Tacet — Silence the bloat" width="100%" />
</p>

<h1 align="center">Tacet</h1>

<p align="center">
  <strong>Silence the bloat.</strong> Rootless Android debloater built with Jetpack Compose, Material 3 Expressive, Shizuku, and UAD-ng.
</p>

> **Latest release:** Version **2.0.0** is now in release. The license has been changed from PolyForm Noncommercial License 1.0.0 to **AGPL-3.0**.

---

## Screenshots

| Package list | Filters and sorting | Settings |
|---|---|---|
| ![Package list](assets/screenshots/main_screen.png) | ![Filters and sorting](assets/screenshots/filters_and_sorting.png) | ![Settings](assets/screenshots/settings_screen.png) |

## Features

- **Signature Lime Theme & 3 Modes**: Default Lime theme with `Light` (`#F7F9F4`), `Dark` (`#0D110A`), and `Black` AMOLED (`#000000`) modes, plus optional Android 12+ Dynamic Color in Settings.
- **Offline-First Typography**: Bundled `google_sans_rounded.ttf` (default), `plus_jakarta_sans.ttf`, `inter.ttf`, and `jetbrains_mono.ttf`, plus a System Default option. Zero runtime font downloads.
- **Rootless Package Actions**: Uninstall for user 0, reinstall, freeze, and unfreeze apps through Shizuku. An optional `su` backend is available for rooted devices.
- **Safety Guardrails**: Live dependency checks and slide-to-confirm prompts for high-risk packages.
- **Offline-First Rule Lists**: Bundled UAD-ng and community OEM lists. Remote sync runs only when you request it, with HTTPS and local-host protection.
- **Rollback Snapshots & Presets**: Automatic Room snapshot history and SAF JSON export/import.
- **In-App Changelog**: Read `CHANGELOG.md` release notes directly inside Settings → **What's New**.

## Architecture

Tacet has three Gradle modules:

- `:app` — Jetpack Compose UI, Material 3 Expressive theme, Navigation 3, ViewModels, and offline font/icon assets.
- `:core:shizuku` — Shizuku Binder IPC, bounded `ProcessOutputReader`, optional `su` backend, and dependency inspection.
- `:core:uad` — UAD-ng JSON parser, hardened HTTPS sync client, Room database, and DataStore preferences.

## Build, Test, and Release APK

Prerequisites:
- JDK 25 (configured in `gradle/gradle-daemon-jvm.properties`)
- Android SDK platform 37 (app targets Java 17, `minSdk 26`, `targetSdk 37`)

Run unit tests:

```bash
./gradlew :core:shizuku:testDebugUnitTest :core:uad:testDebugUnitTest
```

Build the **release APK** (APK only, no AAB):

```bash
./gradlew :app:assembleRelease
```

Output path: `app/build/outputs/apk/release/`.

Update all dependencies anytime with one command:

```bash
./gradlew versionCatalogUpdate --interactive
```

(Or run `./gradlew versionCatalogUpdate` to write stable updates to `gradle/libs.versions.toml` automatically.)

## Project History

- **v2.0.0** (current release) — Signature Lime theme (Light/Dark/Black), offline font presets, animated hero SVG, in-app changelog, bounded shell output reader, strict network security config, centralized `AppVersion` block, and license change from PolyForm Noncommercial 1.0.0 to AGPL-3.0.
- **v1.5.0** — Hardened manual HTTPS sync, batch dependency checks, off-main-thread filtering/sorting, and filter sheet.
- **v1.0.0** — First release with Shizuku IPC, UAD-ng rules, Room snapshots, and Material 3 Expressive UI.

## Feedback & Contributing

- Found a bug? Open an issue using the [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.yml).
- Have an idea? Open an issue using the [Feature Request template](.github/ISSUE_TEMPLATE/feature_request.yml).
- Want to contribute? Read [Contributing](docs/CONTRIBUTING.md) first.

## Documentation

- [Changelog](CHANGELOG.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Features](docs/FEATURES.md)
- [Privacy and Security](docs/PRIVACY_AND_SECURITY.md)
- [Build and Release](docs/BUILD_AND_RELEASE.md)
- [Contributing](docs/CONTRIBUTING.md)

## Scope

Package changes apply to Android user 0. They do not modify the system image. Remote definition sync runs only on user request. Zero telemetry is collected.

## License

[GNU Affero General Public License v3.0 (AGPL-3.0)](LICENSE).

This project's license has been changed from PolyForm Noncommercial License 1.0.0 to AGPL-3.0.
