# Testing

Momentum uses focused unit tests for domain rules and scheduling logic. Instrumentation and Compose UI coverage are planned for a later pass.

## Local Quality Gate

Run this before opening a pull request:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

## Individual Commands

Build the debug app:

```bash
./gradlew :app:assembleDebug
```

Run host-side unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Run lint:

```bash
./gradlew :app:lintDebug
```

Run connected tests when an emulator or device is available:

```bash
./gradlew :app:connectedDebugAndroidTest
```

## Current Unit Coverage

- Habit creation validation
- Habit completion dispatch
- Current and longest streak calculations
- Goal validation and progress clamping
- Routine item reordering and completion
- Achievement unlock rules
- Analytics consistency score
- Weekly analytics report generation
- Reminder initial delay calculation
- Settings reminder preference clamping

## Test Organization

Unit tests live under `app/src/test/java/com/example/momentum/` and mirror the package under test.

```text
core/worker/
domain/usecase/achievement/
domain/usecase/analytics/
domain/usecase/goal/
domain/usecase/habit/
domain/usecase/routine/
domain/usecase/settings/
domain/usecase/streak/
```

## Planned Coverage

- Room DAO tests for inserts, updates, deletes, relations, and Flow emissions
- Repository tests with fake DAOs or in-memory Room
- Compose UI tests for dashboard, habit list, create habit, achievements, and settings
- Worker tests with WorkManager test APIs
- Navigation tests for primary routes and detail arguments

## CI

GitHub Actions runs the same local quality gate through `.github/workflows/android-ci.yml`.
