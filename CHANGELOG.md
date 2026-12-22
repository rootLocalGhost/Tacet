# Changelog

## [1.5.0] - 2026-12-10

### Changed
- Remote definition-list sync now requires HTTPS, limits responses to 10 MiB, and runs only when requested.
- Batch actions check dependencies for every package. Shizuku status is cached during batch operations, and binder timeout cleanup was improved.
- Permission counts are loaded when package details are inspected. Filtering and sorting run off the main thread, with a 150 ms search debounce.
- Added a filter and sort sheet, select-all-filtered action, Back handling for selection mode, and a read-only package detail notice.
- Changed the default package filters and sort order; updated the launcher icon.

## [1.0.0] - 2026-12-09

### Added
- **Rootless Package Management**: Uninstall (`--user 0`), reinstall, freeze, and unfreeze system & user apps via Shizuku binder IPC (with optional `su` fallback).
- **Bidirectional Bootloop Guardrails**: Live `dumpsys package` inspection for reverse `neededBy` dependencies and critical system providers (WebView, Trichrome, SystemUI, Launcher, InputMethod).
- **Slide-to-Confirm Protection**: Intentional slide-to-confirm sheet for `Expert`/`Unsafe` or dependency-linked packages with TalkBack/Switch Access fallback.
- **Offline-First Multi-Source Rules**: Bundled UAD-ng and 6 community OEM lists, conflict resolution policies, custom remote URL sync, and local `.json` SAF import.
- **Rollback Snapshots & Presets**: Automatic Room snapshot history with one-tap undo and SAF JSON preset export/import.
- **Material 3 Expressive UI**: `MaterialExpressiveTheme`, `MotionScheme.expressive()` physics, `MaterialShapes`, `LoadingIndicator`, `LinearWavyProgressIndicator`, `ConnectedFilterBar`, and `HorizontalFloatingToolbar`.
