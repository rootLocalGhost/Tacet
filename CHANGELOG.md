# Changelog

All notable changes to **Tacet** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.5.0] - 2026-12-10

### Security
- Enforced HTTPS-only URLs and a 10 MiB response size cap in `UadRemoteSyncClient`.
- Removed automatic startup remote sync so all network syncs are strictly manual.
- Expanded `DependencyGuardrailInspector` checks to run across all packages in batch actions.

### Performance & Reliability
- Cached operational privilege status in `ShizukuManager` during batch operations and fixed bind timeout cleanup.
- Loaded `requestedPermissionsCount` lazily on package inspection instead of bulk `GET_PERMISSIONS` scans.
- Moved rule merging, filtering, and sorting onto `Dispatchers.Default` with a 150ms search debounce and stale inspect job cancellation.

### UI & UX
- Replaced the 7-chip horizontal filter bar with a clean `Filter & Sort` bottom sheet and active filter count badge.
- Added sorting by Risk tier, App name (A–Z), and Package ID, with updated defaults (sort by Risk tier, all apps, uninstalled/frozen, and unclassified enabled).
- Added **Select All Filtered** to `ExpressiveFloatingToolbar`, `BackHandler` to exit selection mode, an inline read-only notice in `PackageDetailSheet`, and hid the redundant Shizuku status banner when connected.
- Updated the static launcher icon to a high-contrast Ocean-Obsidian & Luminous Cyan palette.

## [1.0.0] - 2026-12-09

### Added
- **Rootless Package Management**: Uninstall (`--user 0`), reinstall, freeze, and unfreeze system & user apps via Shizuku binder IPC (with optional `su` fallback).
- **Bidirectional Bootloop Guardrails**: Live `dumpsys package` inspection for reverse `neededBy` dependencies and critical system providers (WebView, Trichrome, SystemUI, Launcher, InputMethod).
- **Slide-to-Confirm Protection**: Intentional slide-to-confirm sheet for `Expert`/`Unsafe` or dependency-linked packages with TalkBack/Switch Access fallback.
- **Offline-First Multi-Source Rules**: Bundled UAD-ng and 6 community OEM lists, conflict resolution policies, custom remote URL sync, and local `.json` SAF import.
- **Rollback Snapshots & Presets**: Automatic Room snapshot history with one-tap undo and SAF JSON preset export/import.
- **Material 3 Expressive UI**: `MaterialExpressiveTheme`, `MotionScheme.expressive()` physics, `MaterialShapes`, `LoadingIndicator`, `LinearWavyProgressIndicator`, `ConnectedFilterBar`, and `HorizontalFloatingToolbar`.
