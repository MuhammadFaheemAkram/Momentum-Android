# Phase 4 — Goals and Routines

## Phase Goal

Extend habit tracking into measurable targets and repeatable multi-step routines while keeping their business rules independent and testable.

## What Was Implemented

- Daily, weekly, and monthly goals
- Goal creation validation, optional descriptions, target counts, derived due dates, progress updates, completion state, and deletion
- Morning and evening routines with descriptions and ordered checklist items
- Routine creation, editing, deletion, item toggling, and up/down reordering
- Room persistence for goals, routines, and routine items
- Repository and use-case boundaries for both features
- Immutable ViewModel state with form dialogs and error handling
- JUnit tests for goal validation/progress and routine validation/reorder/toggle rules

## Android Concepts Demonstrated

- Parent/child Room relationships through `RoutineWithItems`
- Nested immutable UI models
- Dialog-based form state and validation
- Derived progress and completion state
- List transformations with stable identifiers and sort order
- Repository-backed Flow observation

## Data Flow

```text
GoalsScreen action -> GoalsViewModel -> goal use case -> GoalRepository
  -> GoalDao -> Room Flow -> mapped GoalUiModel -> progress UI
```

```text
RoutinesScreen item action -> RoutinesViewModel -> routine use case
  -> RoutineRepository -> transaction writes routine + ordered items
  -> RoutineWithItems Flow -> nested RoutineUiModel -> checklist UI
```

## Important Files

- `feature/goals/GoalsScreen.kt` and `GoalsViewModel.kt` — goal list, forms, and progress controls
- `feature/routines/RoutinesScreen.kt` and `RoutinesViewModel.kt` — nested routine UI and editing
- `domain/model/GoalModels.kt` and `RoutineModels.kt` — business representations
- `domain/usecase/goal/` — create, observe, update progress, and delete
- `domain/usecase/routine/` — create, update, delete, toggle, and move
- `data/repository/DefaultGoalRepository.kt` — goal persistence/sync
- `data/repository/DefaultRoutineRepository.kt` — routine aggregate persistence/sync
- `core/database/dao/GoalDao.kt` and `RoutineDao.kt` — database access

## Important Classes

- `CreateGoalUseCase` validates input and derives initial dates/state.
- `UpdateGoalProgressUseCase` prevents invalid progress values.
- `CreateRoutineUseCase` validates a routine and its items.
- `MoveRoutineItemUseCase` reorders and normalizes `sortOrder`.
- `ToggleRoutineItemUseCase` creates the updated immutable routine aggregate.

## Interview Notes

**Why model routines as two tables?** A routine has its own lifecycle while items need independent ordering and updates; the foreign key preserves ownership.

**Why clamp goal progress?** Enforcing invariants in the domain prevents every caller from needing to remember bounds.

**Why use up/down actions rather than drag-and-drop?** They deliver deterministic reordering with less gesture complexity; drag-and-drop remains a UI enhancement.

## Learning Checklist

- [x] Explain the routine parent/child Room relation.
- [x] Trace a goal progress update into completed state.
- [x] Explain immutable nested-state updates.
- [x] Describe how reordered items receive normalized indexes.
- [x] Run the goal and routine unit tests.

## Future Improvements

- Add drag-and-drop reordering with accessible alternatives.
- Link routine items to habits in the user-facing flow.
- Add goal history, reminders, and richer progress charts.
- Add transaction, relation, ViewModel, and Compose tests.

Previous: [Phase 3 — Habits Core](PHASE_3_SUMMARY.md) · Next: [Phase 5 — Achievements and Analytics](PHASE_5_SUMMARY.md)
