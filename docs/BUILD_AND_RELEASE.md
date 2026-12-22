# Build & Release

## Prerequisites
- **JDK 25** (the configured Gradle daemon JVM; app source and bytecode target Java 17)
- **Android SDK** (`compileSdk 37`, `minSdk 26`, `targetSdk 37`)
- **Gradle Wrapper** (`./gradlew` / `.\gradlew.bat`)

## Local Development

```bash
# Run all unit tests
./gradlew :core:shizuku:testDebugUnitTest :core:uad:testDebugUnitTest

# Compile debug Kotlin
./gradlew :app:compileDebugKotlin

# Build debug APK
./gradlew :app:assembleDebug
```

Debug APKs are output to `app/build/outputs/apk/debug/`.

## Release Builds & Signing

`app/build.gradle.kts` enables R8 minification (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), and strips `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) for clean, reproducible APKs.

Release signing reads the following environment variables when present:

| Environment Variable | Description |
|---|---|
| `TACET_KEYSTORE_PATH` | Path to the `.jks` or `.keystore` file |
| `TACET_KEYSTORE_PASSWORD` | Keystore password |
| `TACET_KEY_ALIAS` | Signing key alias |
| `TACET_KEY_PASSWORD` | Key password |

Build a release APK locally:

```bash
./gradlew :app:assembleRelease
```

## CI/CD & Orion Store Packaging
- **CI (`.github/workflows/ci.yml`)**: Runs unit tests, Kotlin compilation, and debug APK assembly on every push and pull request.
- **Release (`.github/workflows/release.yml`)**: Triggers on `v*` tags (e.g., `v1.0.0`), decodes the signing keystore from GitHub Secrets (if configured), builds `:app:assembleRelease`, cleans up temporary keystore files, generates `SHA256SUMS.txt`, and publishes a GitHub Release.
- **Fastlane / Orion Store**: Metadata lives under `fastlane/metadata/android/en-US/` (`title.txt`, `short_description.txt`, `full_description.txt`, and `changelogs/<versionCode>.txt`).
