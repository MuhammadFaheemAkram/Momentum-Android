# Contributing

Thanks for taking the time to improve Momentum. This project is intended to be readable, testable, and useful as an Android architecture sample.

## Development Setup

1. Install Android Studio with the Android SDK.
2. Use JDK 21. The repository includes `gradle/gradle-daemon-jvm.properties` for Gradle toolchain provisioning.
3. Open the project from the repository root.
4. Let Gradle sync finish.

## Local Checks

Run the full local quality gate before opening a pull request:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Instrumentation tests can be run when a device or emulator is available:

```bash
./gradlew :app:connectedDebugAndroidTest
```

## Code Style

- Keep composables focused on rendering and user events.
- Put business rules in domain use cases.
- Keep repositories responsible for persistence and data mapping.
- Use Flow for observable state.
- Prefer small abstractions around Android platform APIs.
- Add focused tests when changing behavior.
- Avoid unrelated refactors in feature pull requests.

## Pull Requests

- Describe the user-facing or maintainer-facing change.
- Link related issues when available.
- Include screenshots for visible UI changes.
- Mention which Gradle checks passed locally.
- Update docs when architecture, setup, persistence, notifications, or background work changes.

## Issues

Use the bug report template for defects and the feature request template for enhancements. Please include clear reproduction steps, expected behavior, and the app version or commit when possible.
