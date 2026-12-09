# Changelog

All notable changes to **Tacet** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-09

### Added
- **Rootless Package Management**: Uninstall (`--user 0`), reinstall, freeze, and unfreeze system & user apps via Shizuku binder IPC (with optional `su` fallback).
- **Bidirectional Bootloop Guardrails**: Live `dumpsys package` inspection for reverse `neededBy` dependencies and critical system providers (WebView, Trichrome, SystemUI, Launcher, InputMethod).
- **Slide-to-Confirm Protection**: Intentional slide-to-confirm sheet for `Expert`/`Unsafe` or dependency-linked packages with TalkBack/Switch Access fallback.
- **Offline-First Multi-Source Rules**: Bundled UAD-ng and 6 community OEM lists, conflict resolution policies, custom remote URL sync, and local `.json` SAF import.
- **Rollback Snapshots & Presets**: Automatic Room snapshot history with one-tap undo and SAF JSON preset export/import.
- **Material 3 Expressive UI**: `MaterialExpressiveTheme`, `MotionScheme.expressive()` physics, `MaterialShapes`, `LoadingIndicator`, `LinearWavyProgressIndicator`, `ConnectedFilterBar`, and `HorizontalFloatingToolbar`.
