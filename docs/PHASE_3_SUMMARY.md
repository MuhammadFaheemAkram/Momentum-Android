# Phase 3 — Habits Core

## Phase Goal

Deliver the main product loop: create and browse habits, record daily outcomes, inspect history, calculate streaks, and summarize current progress on the dashboard.

## What Was Implemented

- Habit list with text search, category filtering, archive action, completion, and skip
- Create Habit form with validation, category, frequency, custom days, reminder options, goal count, color, and icon data
- Habit Detail with completion history, current/longest streaks, completion rate, archive, and delete actions
- Dashboard aggregation for today's habits, completion percentage, streak, weekly progress, active goals, and reminders
- Domain use cases for observe, create, update, delete, archive, complete, skip, and completion history
- Current and longest streak calculation use cases
- Immutable ViewModel state and one-time effects for create/detail outcomes
- JUnit tests for creation validation, completion dispatch, and streak calculations

Habit editing from the detail screen was part of the original idea but is not exposed by the current UI; it belongs on the roadmap.

## Android Concepts Demonstrated

- Form state hoisting and domain validation
- `StateFlow` derived from Room-backed flows
- Lifecycle-aware Compose collection
- `LazyColumn`, chips, cards, progress indicators, and dialogs
- One-time navigation/snackbar effects through `Channel`
- Aggregating multiple sources into one dashboard state
- Pure date-sequence business rules with host-side tests

## Data Flow

```text
CreateHabitScreen event
  -> CreateHabitViewModel
  -> CreateHabitUseCase validates and builds Habit
  -> HabitRepository.upsertHabit
  -> HabitDao writes Room
  -> habits Flow emits
  -> Dashboard/Habits ViewModel rebuilds UiState
  -> Compose redraws
```

```text
complete or skip event -> use case -> CompletionRepository -> completion DAO
  -> derived history/analytics flows -> streak and summary UI
```

## Important Files

- `feature/habits/HabitsScreen.kt` and `HabitsViewModel.kt` — list, filters, and actions
- `feature/createhabit/CreateHabitScreen.kt` and `CreateHabitViewModel.kt` — form and effects
- `feature/habitdetail/HabitDetailScreen.kt` and `HabitDetailViewModel.kt` — history and destructive actions
- `feature/dashboard/DashboardScreen.kt` and `DashboardViewModel.kt` — aggregated home state
- `domain/usecase/habit/` — habit behaviors and validation models
- `domain/usecase/streak/` — current and longest streak algorithms
- `data/repository/DefaultHabitRepository.kt` — habit persistence
- `data/repository/DefaultCompletionRepository.kt` — outcome persistence and derived progress updates
- `core/database/dao/HabitDao.kt` and `HabitCompletionDao.kt` — local queries

## Important Classes

- `CreateHabitUseCase` validates and constructs a new domain record.
- `CompleteHabitUseCase` delegates a dated completion action.
- `CalculateCurrentStreakUseCase` counts backward from today.
- `CalculateLongestStreakUseCase` finds the largest contiguous run.
- `DashboardViewModel` combines multiple flows into presentation state.

## Interview Notes

**Why validate in a use case instead of the composable?** The rule becomes reusable, deterministic, and unit-testable without Compose.

**Why use effects for successful creation?** Navigation is transient; storing it as ordinary state can replay it after recomposition.

**What makes dashboard state difficult?** It combines independent streams and derived calculations while still needing one coherent UI state.

## Learning Checklist

- [x] Trace habit creation from text field to Room.
- [x] Explain state versus one-time effect.
- [x] Calculate current and longest streak for sample dates.
- [x] Identify where habit filtering belongs.
- [x] Run habit and streak unit tests.

## Future Improvements

- Add edit-habit UI and recurring-frequency-aware streak rules.
- Add calendar history and notes editing.
- Add ViewModel, Room, repository, and Compose UI tests.
- Make completion writes and denormalized statistics transactional where needed.

Previous: [Phase 2 — Data Layer](PHASE_2_SUMMARY.md) · Next: [Phase 4 — Goals and Routines](PHASE_4_SUMMARY.md)
