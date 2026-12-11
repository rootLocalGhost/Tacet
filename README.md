<div align="center">

<img src="docs/assets/tacet-hero.svg" alt="Tacet — Silence the bloat" width="100%" />

# Tacet

**Silence the bloat.** A rootless, offline-first Android debloater and package manager built with Jetpack Compose and **Material 3 Expressive**.

[![Version](https://img.shields.io/badge/version-1.5.0-00677F?style=for-the-badge&labelColor=0F1417)](https://github.com/tacet-app/tacet/releases)
[![License](https://img.shields.io/badge/license-PolyForm--Noncommercial--1.0.0-4C626B?style=for-the-badge&labelColor=0F1417)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-5A5B7E?style=for-the-badge&labelColor=0F1417)](app/build.gradle.kts)
[![Design](https://img.shields.io/badge/Material%203-Expressive-6ED2F5?style=for-the-badge&labelColor=0F1417)](https://m3.material.io/)
[![CI](https://img.shields.io/github/actions/workflow/status/tacet-app/tacet/ci.yml?style=for-the-badge&label=CI&labelColor=0F1417)](.github/workflows/ci.yml)

</div>

---

## Key Features

- **Rootless & Reversible (`--user 0`)**: Uninstall or freeze OEM and carrier bloatware for User 0 via [Shizuku](https://shizuku.rikka.app/) without unlocking the bootloader or rooting (with optional `su` fallback for rooted devices).
- **Bidirectional Bootloop Guardrails**: Inspects live `dumpsys package` dependencies, `neededBy` reverse links, and critical system providers (SystemUI, WebView, Trichrome, Launcher, InputMethod) before removal.
- **Slide-to-Confirm Protection**: High-risk (`Expert` / `Unsafe`) or dependency-linked actions require an intentional slide-to-confirm gesture (with full TalkBack/Switch Access fallback).
- **Offline-First Multi-Source Definitions**: Ships with bundled UAD-ng and community OEM lists (Pixel, Samsung, Xiaomi HyperOS, BBK/ColorOS/OnePlus/Vivo, Motorola/Huawei, Transsion/Infinix/Tecno), plus custom remote URL and local `.json` import.
- **Instant Rollback Snapshots & SAF Presets**: Every uninstall, freeze, or restore records a local Room snapshot for one-tap undo and Storage Access Framework JSON export/import.
- **Material 3 Expressive UI**: Dynamic Material You color schemes, `MotionScheme.expressive()` physics, `MaterialShapes` silhouettes, morphing `LoadingIndicator`s, `LinearWavyProgressIndicator`s, `ConnectedFilterBar`, and `HorizontalFloatingToolbar`.

---

## Design System & Visual Language

| Token / System | Implementation |
|---|---|
| **Theme Engine** | `MaterialExpressiveTheme` with Android 12+ `dynamicLightColorScheme` / `dynamicDarkColorScheme` |
| **Fallback Palette** | Cyan-teal primary (`#00677F` light / `#6ED2F5` dark), slate secondary (`#4C626B` / `#B3CAD5`), indigo tertiary (`#5A5B7E` / `#C3C3EB`) |
| **Typography** | `Google Sans Rounded` variable font (`400`–`800` weight axes) + `FontFamily.Monospace` for package IDs & shell output |
| **Shape System** | 10-step M3 Expressive corner scale (`4dp`–`48dp`), `MaterialShapes` (`SoftBurst`, `Cookie6Sided`, `Cookie9Sided`, `Clover4Leaf`) |
| **Motion Physics** | `MotionScheme.expressive()` separating bouncy spatial springs from zero-overshoot effects springs |

---

## Tech Stack

- **UI**: Kotlin, Jetpack Compose (BOM `2026.11.01`), Material 3 Expressive (`1.5.0`), Navigation 3, Coil 3, AndroidX SplashScreen
- **Architecture**: Multi-module (`:app`, `:core:shizuku`, `:core:uad`), Hilt DI, StateFlow + Coroutines
- **Storage**: Room (offline rule cache, sources, presets, rollback snapshots), Jetpack DataStore Preferences
- **Privilege Bridge**: Shizuku Binder IPC (`IShellUserService.aidl`) + HiddenApiBypass + optional `su` fallback
- **Networking**: OkHttp 5 (manual/explicit UAD & community JSON sync only; zero analytics or telemetry)

---

## Permission & Manifest Audit

<details>
<summary>Expand AndroidManifest.xml permissions & components audit</summary>

| Permission / Declaration | Purpose | Scope / Safeguard |
|---|---|---|
| `android.permission.QUERY_ALL_PACKAGES` | Enumerates all installed & system packages on Android 11+ | Local-only display and filtering; never transmitted off-device |
| `moe.shizuku.manager.permission.API_V23` | Communicates with the Shizuku privileged binder service | Required only for executing package actions without root |
| `android.permission.INTERNET` | Fetches UAD-ng and community JSON definition lists | Optional & user-controlled; zero telemetry, zero ads |
| `<queries>` (`moe.shizuku.privileged.api`) | Detects Shizuku installation status on Android 11+ | Used strictly for Shizuku onboarding & recovery banners |
| `rikka.shizuku.ShizukuProvider` | Receives the Shizuku binder from Shizuku Manager | Protected by `INTERACT_ACROSS_USERS_FULL` |
| `android:allowBackup="false"` | Prevents cloud/ADB backup of local state | Keeps snapshots and preferences local to the device |

</details>

---

## Local Build Instructions

### Prerequisites
- **JDK 17** (or newer)
- **Android SDK** with `compileSdk 37` (or matching configured SDK in `local.properties`)
- **Gradle Wrapper** (included)

### Build & Test

```bash
# Run unit tests across core modules
./gradlew :core:shizuku:testDebugUnitTest :core:uad:testDebugUnitTest

# Compile debug Kotlin & assemble debug APK
./gradlew :app:assembleDebug
```

For release builds, signing configuration, and Orion Store packaging, see [docs/BUILD_AND_RELEASE.md](docs/BUILD_AND_RELEASE.md).

---

## Documentation

- [Architecture](docs/ARCHITECTURE.md) — Module tree, state & data flow, Room schema, Shizuku IPC bridge, and theming pipeline
- [Features](docs/FEATURES.md) — User-facing feature guide
- [Privacy & Security](docs/PRIVACY_AND_SECURITY.md) — Offline-first guarantees, guardrail engine, and permission audit
- [Build & Release](docs/BUILD_AND_RELEASE.md) — Local builds, signing environment variables, CI/CD, and Orion Store packaging
- [Contributing](docs/CONTRIBUTING.md) — Branch/PR workflow and verification checklist

---

## License

Tacet is licensed under the **PolyForm Noncommercial License 1.0.0**. See [LICENSE](LICENSE) for details.
