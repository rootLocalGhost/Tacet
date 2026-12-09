# Contributing to Tacet

Thank you for helping improve Tacet!

## Workflow
1. Fork the repository and create a topic branch from `main` (e.g., `feat/export-filter` or `fix/shizuku-rebind`).
2. Keep changes focused and follow Kotlin/Compose idioms and Material 3 Expressive guidelines.
3. Update relevant documentation or `CHANGELOG.md` if your change affects user-facing behavior.
4. Open a Pull Request using the PR template.

## Pre-PR Verification Checklist
Run the following before opening a PR:

```bash
./gradlew :core:shizuku:testDebugUnitTest :core:uad:testDebugUnitTest
./gradlew :app:compileDebugKotlin
./gradlew :app:assembleDebug
```

- [ ] Unit tests pass in `:core:shizuku` and `:core:uad`
- [ ] `:app:compileDebugKotlin` and `:app:assembleDebug` succeed with zero errors
- [ ] No hardcoded secrets, keystores, or `local.properties` changes committed
- [ ] UI changes respect Material 3 Expressive semantic tokens, 48dp touch targets, and light/dark/dynamic themes
