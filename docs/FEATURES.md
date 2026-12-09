# Features

## 1. Guided 3-Step Setup & Safety Onboarding
- **Capabilities Overview**: Explains rootless `--user 0` removal, non-destructive freezing, bidirectional guardrails, and rollback snapshots.
- **Safety Acknowledgment**: Requires explicit user acknowledgment of system stability and `--user 0` recovery semantics before proceeding.
- **Privilege Bridge Setup**: Guides users through Shizuku installation, Wireless Debugging, binder permission grant, or optional `su` root fallback.

## 2. Package Explorer & Expressive Filtering
- **Tonal Search**: Instant search by app label or package ID (`com.example.pkg`).
- **Connected Filter Bar**: Switch between `All`, `Recommended`, `Disabled`, and `Uninstalled` views with live package counts.
- **Granular Chips**: Toggle `System Only`, `Uninstalled / Disabled`, `Unclassified`, or filter by UAD risk tier (`Recommended`, `Advanced`, `Expert`, `Unsafe`).
- **Selection Mode & Floating Toolbar**: Long-press any package row to enter batch selection mode; split-hitbox rows let you tap the icon zone to inspect details or tap the row to toggle selection, with batch Freeze, Uninstall, and Export Preset actions in the `HorizontalFloatingToolbar`.

## 3. Dependency & Bootloop Guardrail Inspector
- Tapping any package opens `PackageDetailSheet`, showing version, SDK targets, requested permission count, APK path, and classifying source.
- Live inspection runs `dumpsys package` to surface forward dependencies, reverse `neededBy` links, and critical system provider warnings (WebView, Trichrome, SystemUI, Launcher, InputMethod).
- High-risk (`Expert` / `Unsafe`) or dependency-linked actions trigger `SlideToConfirmSheet` with an intentional slide gesture and an accessible single-tap fallback.

## 4. Multi-Source Definition Lists
- Ships offline with bundled UAD-ng definitions and 6 OEM community lists (Pixel, Samsung, Xiaomi HyperOS, BBK/ColorOS/OnePlus/Vivo, Motorola/Huawei, Transsion/Infinix/Tecno).
- Supports enabling/disabling individual sources, configuring overlapping rule resolution policies, adding custom remote JSON URLs, and importing local `.json` files via SAF.

## 5. Rollback Snapshots & JSON Presets
- Every uninstall, freeze, or restore automatically writes a timestamped rollback snapshot for one-tap undo.
- Generate a `Recommended` preset from your current device, or import/export portable `.json` debloat presets via Android's Storage Access Framework.
