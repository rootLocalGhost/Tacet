# Privacy & Security

## Offline-First & Zero Telemetry
- Tacet contains **no analytics, crash reporting, tracking SDKs, or advertisements**.
- All package enumeration, classification, dependency inspection, preset storage, and rollback snapshots run **100% locally** on-device.
- `android:allowBackup="false"` is set in `AndroidManifest.xml` so local snapshots and preferences are not uploaded to cloud backups.
- `dependenciesInfo.includeInApk = false` and `includeInBundle = false` are configured in `app/build.gradle.kts` to omit Google dependency metadata blocks from release binaries.

## Network Usage
- `android.permission.INTERNET` is used **only** when syncing UAD-ng or user-configured remote JSON definition lists via `UadRemoteSyncClient` (OkHttp).
- No device identifiers, installed package lists, or user data are ever sent over the network.

## Privilege & Execution Model
- Tacet never requests or bundles root exploits. It uses [Shizuku](https://shizuku.rikka.app/) (`moe.shizuku.manager.permission.API_V23`) to run `pm` and `dumpsys` commands via ADB shell (`uid=2000`) or Sui.
- An optional `su` root fallback is disabled by default and can be explicitly toggled by users on rooted devices.
- Package names and shell arguments are passed cleanly to `ShellUserService` without arbitrary remote code execution.

## Bootloop Prevention Guardrails
- `DependencyGuardrailInspector` checks `dumpsys package` output and UAD `dependencies` / `neededBy` graphs before destructive actions.
- Critical providers (SystemUI, WebView, Trichrome, Home Launcher, InputMethod) and `Expert`/`Unsafe` packages escalate to `SlideToConfirmSheet` to prevent accidental removal.

## Android Manifest Permission Audit
- `QUERY_ALL_PACKAGES`: Required on Android 11+ to list all installed and system packages locally.
- `moe.shizuku.manager.permission.API_V23`: Required for Shizuku binder IPC.
- `INTERNET`: Used solely for fetching public JSON definition lists.
