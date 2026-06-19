# Testing

Momentum currently has 23 JUnit 4 host-side tests across nine test files. They focus on deterministic domain rules and reminder time calculations; no emulator is required for this suite.

## Local Quality Gate

Run the same build, test, and lint tasks used by CI:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Individual commands:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

When an emulator or device is available, the connected-test task is:

```bash
./gradlew :app:connectedDebugAndroidTest
```

At present, there are no project-authored `androidTest` files for that task to execute.

## Current Unit Coverage

- Habit title and custom-day validation
- Habit creation and completion repository dispatch
- Current and longest streak calculation
- Goal validation, due date creation, and progress clamping
- Routine validation, item reordering, and item completion
- Achievement rules for first completion, streak, consistency, and total completions
- Analytics consistency score, weekly aggregation, and report text
- Reminder delay calculation for today and tomorrow
- Notification setting persistence and reminder-time clamping

The tests use small in-file fake repository implementations and `runBlocking` where suspending use cases are exercised. No mocking library, coroutine test library, or Turbine dependency is currently configured.

## Test Types: Current Status

| Test type | Status | Notes |
| --- | --- | --- |
| Domain/use-case unit tests | Implemented | Habit, streak, goal, routine, achievement, analytics, and settings rules |
| Worker utility unit tests | Implemented | `ReminderDelayCalculator` |
| ViewModel tests | Not implemented | State aggregation, errors, and one-time effects need coverage |
| Repository tests | Not implemented | Mapping and source-of-truth behavior need isolated tests |
| Room tests | Not implemented | No instrumentation database test files exist |
| Compose UI tests | Not implemented | Dependencies exist, but there are no UI test files |
| Worker integration tests | Not implemented | WorkManager test dependency is not configured |

## Test Organization

Host-side tests mirror production package names under `app/src/test/java/com/example/momentum/`:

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

## Recommended Next Tests

1. Add in-memory Room DAO tests for CRUD, cascade deletion, routine relations, and Flow emissions.
2. Add repository tests for DTO/entity/domain mapping and Room-as-source-of-truth behavior.
3. Add ViewModel coroutine tests for state aggregation, error paths, and one-time effects.
4. Add Compose UI tests for dashboard, habits, create validation, achievements, and settings.
5. Add WorkManager tests for unique names, inputs, constraints, cancellation, and worker results.
6. Add Navigation Compose tests for primary destinations and the Habit Detail argument.

## CI

`.github/workflows/android-ci.yml` runs assemble, unit tests, and lint on pushes to `main` and on pull requests using JDK 21.
