# Architecture

Tacet is organized as a three-module Android project built with Jetpack Compose, Hilt, Room, DataStore, and Shizuku AIDL IPC.

## Module & Package Tree

```text
Tacet/
├── app/                                  # Presentation, Navigation 3, Material 3 Expressive UI
│   └── src/main/java/dev/tacet/debloater/
│       ├── TacetApplication.kt           # Hilt @HiltAndroidApp + Coil 3 AppIconFetcher registration
│       ├── MainActivity.kt               # Edge-to-edge, 120Hz+ unlock, Navigation 3 NavDisplay
│       ├── ui/
│       │   ├── components/               # ConnectedFilterBar, ExpressiveFloatingToolbar, SlideToConfirmSheet, etc.
│       │   ├── icons/                    # AppIconFetcher (off-thread PackageManager icon loader)
│       │   ├── screens/                  # SetupScreen, PackageListScreen, PackageDetailSheet, SettingsScreen, SnapshotManagerScreen, DefinitionListsScreen
│       │   ├── theme/                    # TacetTheme (MaterialExpressiveTheme), Color, Shape, Type, TacetMotion
│       │   └── viewmodel/                # MainViewModel, SetupViewModel, SettingsViewModel, SnapshotsViewModel
├── core/
│   ├── shizuku/                          # Privileged execution & bootloop guardrail inspection
│   │   ├── src/main/aidl/dev/tacet/debloater/core/shizuku/IShellUserService.aidl
│   │   └── src/main/java/dev/tacet/debloater/core/shizuku/
│   │       ├── ShizukuManager.kt         # Binder lifecycle, Sui detection, permission requests
│   │       ├── ShellUserService.kt       # Shizuku UserService executing pm / dumpsys commands
│   │       ├── ShizukuExecutor.kt        # Unified executor (Shizuku binder or optional su fallback)
│   │       └── DependencyGuardrailInspector.kt
│   └── uad/                              # Offline-first Room cache, UAD-ng parser, DataStore preferences
│       ├── schemas/                      # Exported Room database schemas (v1, v2)
│       ├── src/main/assets/              # Bundled uad_lists.json + 6 OEM community lists
│       └── src/main/java/dev/tacet/debloater/core/uad/
│           ├── db/                       # UadDatabase, UadEntities, UadDaos
│           ├── model/                    # DebloatPackageItem, RemovalTier, DefinitionSource, RollbackSnapshotItem
│           ├── PackageRepository.kt      # Merges PackageManager state with multi-source rules
│           ├── UadJsonParser.kt          # Parses UAD-ng maps & unified PackageRule arrays
│           ├── UadRemoteSyncClient.kt    # Explicit OkHttp sync for remote JSON lists
│           └── UserPreferencesRepository.kt
```

## State & Data Flow

1. **Package Enumeration**: `PackageRepository` queries Android's `PackageManager` (`MATCH_UNINSTALLED_PACKAGES` / `GET_META_DATA`) and merges each installed/disabled/uninstalled package with enabled definition rules from `UadDatabase`.
2. **Conflict Resolution**: When multiple definition sources classify the same package, `RuleConflictPolicy` resolves the winning `RemovalTier` and description deterministically.
3. **Unidirectional UI State**: ViewModels (`MainViewModel`, `SetupViewModel`, `SettingsViewModel`, `SnapshotsViewModel`) expose immutable `StateFlow` UI states collected via `collectAsStateWithLifecycle()`.
4. **Navigation**: `MainActivity` hosts a Navigation 3 `NavDisplay` back stack (`SetupRoute`, `PackagesRoute`, `SnapshotsRoute`, `SettingsRoute`, `DefinitionListsRoute`) with `MotionScheme.expressive()` transitions.

## Storage & Database Layer

- **Room (`tacet_uad_database.db`)**: Stores cached package rules, definition source metadata, saved debloat presets, and timestamped rollback snapshots (`RollbackSnapshotEntity`).
- **DataStore (`tacet_preferences`)**: Persists onboarding completion, risk acknowledgment, root fallback preference, filter toggles, and last sync timestamps.

## Shizuku IPC & Privilege Bridge

- `ShizukuManager` binds `ShellUserService` via `Shizuku.bindUserService(...)` using `IShellUserService.aidl`.
- Package actions (`UNINSTALL_USER_0`, `REINSTALL_USER_0`, `DISABLE_FREEZE`, `ENABLE_UNFREEZE`) execute `pm` commands under ADB shell (`uid=2000`) or Sui/root (`uid=0`).
- `DependencyGuardrailInspector` parses `dumpsys package <pkg>` to detect reverse dependencies and critical system providers before destructive actions are confirmed.

## Theming & Motion Pipeline

- `TacetTheme` wraps the app in `MaterialExpressiveTheme` with `MotionScheme.expressive()`, `TacetShapes` (10-step corner scale), and `TacetTypography` (`Google Sans Rounded` variable font).
- Android 12+ devices use `dynamicLightColorScheme` / `dynamicDarkColorScheme`; older devices use `TacetLightColorScheme` / `TacetDarkColorScheme`.
- `TacetMotion` delegates spatial animations (position, scale, corner morphing) and effects animations (color, alpha) to `MaterialTheme.motionScheme`.
