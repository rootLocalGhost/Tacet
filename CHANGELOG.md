# Changelog

All notable changes to Tacet are documented in this file.

## [2.2.1] - 2027-01-01

### Fixed
- Shortened the search bar placeholder to `"Search apps..."` and enforced `maxLines = 1` with `TextOverflow.Ellipsis` so the search bar never wraps onto multiple lines or expands vertically on narrow screens.

## [2.2.0] - 2027-01-01

### Added
- Pre-indexed package search engine (`PackageSearchIndex`) with pre-lowercased labels/package names/categories/sources/labels, pre-sorted order snapshots, incremental prefix narrowing, multi-token matching, and a bounded LRU query cache.
- New **`Developer`** removal tier (`RemovalTier.DEVELOPER`) with a distinct teal badge and `Code` icon — separated from both **Recommended** and **Unclassified**.
- Bundled **`rootLocalGhost Apps`** definition list (`lists/rootlocalghost_apps.json`) tagging `Arca` (`com.arca.expressive`), `Speech` (`com.rootlocalghost.speech`), `Papers` (`com.example.papers`), `FinFlow` (`com.rootlocalghost.finflow`), `MetaShred` (`com.rootlocalghost.metashred`), and `Rook!` (`com.rootlocalghost.rook`) as `Developer`, with preset-apply skip and slide-to-confirm protection.
- Standalone safe ADB debloating script (`scripts/tacet-debloat.sh`) supporting `--preset`, `--list`, `--mode dry-run|freeze|uninstall|restore`, `--serial`, `--backup`, and automatic Developer app protection.
- Unit tests for `PackageSearchIndex` covering multi-token search, prefix narrowing, LRU caching, sorting, and `RemovalTier.DEVELOPER`.

### Changed
- Reduced search filter debounce from 150 ms to 40 ms now that queries run against the pre-indexed cache.

## [2.1.0] - 2026-12-31

### Added
- Context-aware batch **Unfreeze** and **Restore (Reinstall)** actions in `ExpressiveFloatingToolbar` when frozen or uninstalled packages are selected.
- One-tap **Copy package name** button with inline checkmark feedback in `PackageDetailSheet`.
- Keyboard `ImeAction.Search` support, live matching package count in the top app bar subtitle, and a **Clear search & filters** button in the empty state.
- `BackHandler` now clears an active search query before exiting when no packages are selected.

### Fixed
- Fixed the search bar only keeping the first character / dropping keystrokes by binding `TextField` to a synchronous `searchQuery: StateFlow<String>` while keeping the 150 ms debounce strictly for background filtering and sorting.
- Fixed batch actions and preset exports silently dropping selected packages that were outside the current filter/search view.
- Fixed SAF JSON export falsely showing "Export Saved" if `openOutputStream(uri)` returns `null`.
- Updated the search bar placeholder to `"Search apps, packages, categories..."`.

## [2.0.0] - 2026-12-29

### Added
- Signature Lime theme as default with three modes: Light (`#F7F9F4`), Dark (`#0D110A`), and Black AMOLED (`#000000`), plus System follow.
- Dynamic Color toggle in Settings (off by default so the Lime theme stays primary).
- Offline bundled fonts in `res/font`: `plus_jakarta_sans.ttf`, `inter.ttf`, and `jetbrains_mono.ttf`.
- In-app font selector with three presets: Google Sans Rounded (default), Editorial Lime, and System Default.
- In-app **What's New** screen synced directly from `CHANGELOG.md` at build time.
- Centralized `AppVersion` block in `app/build.gradle.kts` to compute both `versionName` and `versionCode`.
- Strict `network_security_config.xml` that blocks cleartext HTTP traffic across the app.
- Shared bounded `ProcessOutputReader` utility and unit tests for output truncation and host validation.

### Changed
- Changed project license from PolyForm Noncommercial License 1.0.0 to GNU Affero General Public License v3.0 (AGPL-3.0).
- Updated adaptive launcher icon, splash colors, and `TacetLogoMark` to the signature Lime palette across all API levels.
- Redesigned `docs/assets/tacet-hero.svg` into a clean animated Lime banner with no version pill or clutter.
- Hardened `UadRemoteSyncClient` to reject private/local hosts and HTTPS-to-HTTP redirects.
- Switched Room/JSON serialization in `UadModule` to compact JSON (`prettyPrint = false`).
- Improved `AppIconFetcher` to support crisp 192px icons on high-density displays and report `DataSource.DISK`.
- Updated stable dependencies: Activity Compose `1.13.1`, AndroidX Core `1.20.0`, KSP `2.3.16`, and Version Catalog Update `1.1.3`.

### Removed
- Removed runtime Google Fonts dependency (`ui-text-google-fonts`) and `res/values/font_certs.xml`.
- Removed unused `coil-network-okhttp` dependency (Tacet loads local app icons only).
- Removed obsolete `dev.tacet.debloater` Room schema files and API 31+ dynamic-only splash overrides.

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
