# Build & Release

## Prerequisites
- **JDK 25** (configured in `gradle/gradle-daemon-jvm.properties`; app bytecode targets Java 17)
- **Android SDK** (`compileSdk 37`, `minSdk 26`, `targetSdk 37`)
- **Gradle Wrapper** (`./gradlew` / `.\gradlew.bat`)

## Version Management
Version numbers are managed in one place at the top of `app/build.gradle.kts`:

```kotlin
private object AppVersion {
    const val MAJOR = 2
    const val MINOR = 0
    const val PATCH = 0

    val name: String = "$MAJOR.$MINOR.$PATCH"
    val code: Int = MAJOR * 10_000 + MINOR * 100 + PATCH
}
```

Update `MAJOR`, `MINOR`, or `PATCH` to bump both `versionName` and `versionCode`.

## Dependency Updates (One Command)
Update `gradle/libs.versions.toml` with the latest stable versions:

```bash
./gradlew versionCatalogUpdate
```

Check outdated libraries without changing files:

```bash
./gradlew dependencyUpdates -Drevision=release
```

## Verification & Release APK Build
Tacet builds a **release APK only** (do not build an AAB).

```bash
# Run unit tests
./gradlew :core:shizuku:testDebugUnitTest :core:uad:testDebugUnitTest

# Run Android Lint
./gradlew :app:lintRelease

# Build release APK
./gradlew :app:assembleRelease
```

Release APKs are written to `app/build/outputs/apk/release/`.

## Release Signing
`app/build.gradle.kts` enables R8 minification (`isMinifyEnabled = true`), resource shrinking (`isShrinkResources = true`), and disables embedded dependency metadata (`dependenciesInfo`).

Set these environment variables to produce a signed release APK:

| Environment Variable | Description |
|---|---|
| `TACET_KEYSTORE_PATH` | Path to the `.jks` or `.keystore` file |
| `TACET_KEYSTORE_PASSWORD` | Keystore password |
| `TACET_KEY_ALIAS` | Signing key alias |
| `TACET_KEY_PASSWORD` | Key password |

If `TACET_KEYSTORE_PATH` is not set, Gradle produces an unsigned release APK.

## CI/CD Workflows
- **CI (`.github/workflows/ci.yml`)**: Runs unit tests, Kotlin compile, and APK assembly on pushes and pull requests.
- **Release (`.github/workflows/release.yml`)**: Triggers on `v*` tags, decodes the keystore from GitHub Secrets (when configured), runs `:app:assembleRelease`, writes `SHA256SUMS.txt`, and publishes a GitHub Release.
