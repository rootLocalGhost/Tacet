# Tacet Agent Guide

This file records project rules and architecture notes for AI agents working on Tacet.

## Language & Style
- Use ASD-STE100 Simplified Technical English in chat, comments, and docs.
- Keep sentences short and direct. Use active voice.
- Group git commits logically using Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`, `test:`, `refactor:`).

## Build & Tooling Rules
- Java daemon JVM: JDK 25 (`C:\Program Files\Android\Android Studio\jbr` on this machine).
- Android SDK: `C:\Users\GHOST\AppData\Local\Android\Sdk`.
- Build **release APK only** (`./gradlew :app:assembleRelease`). Do NOT build an AAB.
- Manage app version in `AppVersion` at the top of `app/build.gradle.kts`.
- Update dependencies with one command: `./gradlew versionCatalogUpdate`.

## Design System Rules
- Default theme is Signature Lime (`Light`, `Dark`, `Black` AMOLED, and `System`).
- Dynamic Color is **off** by default and toggleable in Settings.
- Always map colors through `MaterialTheme.colorScheme` and `LocalTacetSemanticColors`.
- On Light mode, use `onPrimaryContainer` (`#3B6300`, `--lime-text`) for accent text on light backgrounds. Do not use `#B8F229` for small text on white.
- Fonts are 100% offline in `app/src/main/res/font/`: `google_sans_rounded.ttf` (default), `plus_jakarta_sans.ttf`, `inter.ttf`, and `jetbrains_mono.ttf`.
- Never re-add `androidx-compose-ui-text-google-fonts` or `font_certs.xml`.

## Security Rules
- Keep `network_security_config.xml` with `cleartextTrafficPermitted="false"`.
- Keep `ProcessOutputReader` bounded for all privileged shell commands.
- Keep `UadRemoteSyncClient` HTTPS-only with local/private host blocking and redirect checks.
- Never add telemetry or automatic startup network requests.

## Single Source of Truth
- Root `CHANGELOG.md` is copied into `app/src/main/assets/CHANGELOG.md` by the `syncChangelogAsset` Gradle task during `preBuild`.
- Do not edit `app/src/main/assets/CHANGELOG.md` directly; edit root `CHANGELOG.md`.
