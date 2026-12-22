# Tacet

Tacet helps Android users review installed packages and manage preinstalled apps without system-wide root access.

## Screenshots

| Package list | Filters and sorting | Settings |
|---|---|---|
| ![Package list](assets/screenshots/main_screen.png) | ![Filters and sorting](assets/screenshots/filters_and_sorting.png) | ![Settings](assets/screenshots/settings_screen.png) |

## Features

- Search, filter, and sort installed packages; view package details and removal classifications.
- Uninstall packages for user 0, reinstall them, or freeze and unfreeze them using Shizuku. An optional `su` backend is available on rooted devices.
- Inspect package dependencies and require confirmation for higher-risk actions.
- Use bundled UAD-ng and OEM community definitions offline; manually sync remote lists or import JSON files.
- Save rollback snapshots and export or import package presets through Android's Storage Access Framework.

## Architecture

The project has three Gradle modules: `:app` contains the Compose UI and ViewModels, `:core:shizuku` handles privileged commands and dependency inspection, and `:core:uad` manages rule parsing and persistence. The app uses Hilt, Kotlin coroutines and `StateFlow`, Room, DataStore, Navigation 3, and OkHttp for user-initiated list sync.

## Build and test

Prerequisites: JDK 25 (the configured Gradle daemon JVM) and Android SDK platform 37. The app targets Java 17 and supports Android API 26 and later.

Run the core unit tests:

```bash
./gradlew :core:shizuku:testDebugUnitTest :core:uad:testDebugUnitTest
```

Build the debug APK:

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. See [Build and release](docs/BUILD_AND_RELEASE.md) for signing instructions.

## Scope

Package changes apply to Android user 0; they do not remove packages from the system image. Package actions require Shizuku or the optional root backend. Remote definition lists are synced on request, not automatically.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Features](docs/FEATURES.md)
- [Privacy and security](docs/PRIVACY_AND_SECURITY.md)
- [Contributing](docs/CONTRIBUTING.md)

License: [PolyForm Noncommercial License 1.0.0](LICENSE).
