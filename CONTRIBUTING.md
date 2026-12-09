# Contributing to Zelton

Thanks for helping. Zelton is a local-first Android utility app; contributions must keep it that way.

## Ground rules

- Every advertised tool must perform its real operation. No placeholder buttons, no fake progress, no returning unchanged input as success.
- New tools follow the registry → engine → screen pattern (see docs/ARCHITECTURE.md, “Extension recipe”).
- Pure logic goes into `tools/engine` and must ship JVM unit tests.
- Android-dependent logic (bitmap/PDF/media) goes into its family package and must handle errors with user-readable messages.
- No network calls for file processing. Network is allowed only where the feature is inherently online and clearly labelled.
- No analytics/tracking SDKs, no hardcoded credentials, no secrets in the repo.

## Development

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Requires JDK 17 and Android SDK 35. CI runs the same gates.

## Pull requests

- Keep PRs focused; describe behaviour changes and how they were verified.
- State clearly whether device verification was performed for image/PDF/media changes.
- Update docs/PROGRESS.md statuses honestly.
- Use Conventional Commit style subjects (feat:, fix:, docs:, test:).

## Reporting issues

Include: app version, Android version/device, tool id, steps, expected vs actual, and whether the file involved can be shared. Never paste sensitive personal files; describe them instead.
