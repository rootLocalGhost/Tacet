# Tacet Agent History

## 2026-12-29 — v2.0.0 Major Release
- Promoted release from `1.7.0` to `2.0.0` (`versionCode = 20000`) and tagged `v2.0.0`.
- Audited `:app`, `:core:shizuku`, and `:core:uad` for bugs, security risks, and performance issues.
- Removed obsolete `dev.tacet.debloater` Room schemas, `res/values/font_certs.xml`, and API 31+ dynamic-only splash overrides.
- Removed unused `androidx-compose-ui-text-google-fonts` and `coil-network-okhttp` dependencies.
- Added centralized `AppVersion` block (`1.7.0`, code `10700`) and `syncChangelogAsset` task in `app/build.gradle.kts`.
- Downloaded offline variable TTF fonts: `plus_jakarta_sans.ttf`, `inter.ttf`, and `jetbrains_mono.ttf`.
- Implemented Signature Lime theme with `Light`, `Dark`, `Black`, and `System` modes, Dynamic Color toggle (default off), and 3 offline font presets.
- Updated splash screen colors, launcher icon background, `TacetLogoMark`, and replaced `docs/assets/tacet-hero.svg` with a clean animated Lime banner.
- Fixed unbounded stdout/stderr reading with shared `ProcessOutputReader` in `:core:shizuku`.
- Added strict `network_security_config.xml` (no cleartext HTTP) and hardened `UadRemoteSyncClient` against redirect downgrades and local/private hosts.
- Optimized `UadModule` JSON (`prettyPrint = false`) and `AppIconFetcher` (192px cap, `DataSource.DISK`).
- Added in-app `ChangelogScreen` wired to root `CHANGELOG.md`.
- Updated stable dependencies: Activity Compose `1.13.1`, Core `1.20.0`, KSP `2.3.16`, Version Catalog Update `1.1.3`.
