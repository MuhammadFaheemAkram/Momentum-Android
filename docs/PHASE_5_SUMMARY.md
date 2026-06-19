# Phase 5 — Achievements and Analytics

## Phase Goal

Turn stored activity into feedback: unlock meaningful milestones, aggregate completion behavior, calculate consistency, and present weekly productivity reports.

## What Was Implemented

- Achievement definitions and persisted unlock state
- Rules for first completion, 7-day and 30-day streaks, 100 completions, and high consistency
- Achievement filtering and progress presentation
- Analytics aggregation over habits and completion history
- Completion rate, active habits, current streak, consistency score, weekly progress, and best-performing habit/day
- Weekly report generation and human-readable report text
- Analytics controls for display period/filter state
- JUnit tests for achievement thresholds, consistency score, weekly aggregation, and report text

## Android Concepts Demonstrated

- Pure business-rule engines independent of Android
- Combining Room-backed streams into derived domain reports
- Immutable report and chart UI models
- Custom Compose progress visualization
- Persisting derived achievement outcomes
- Deterministic unit testing of thresholds and aggregation

## Data Flow

```text
Habit/Completion DAO Flows
  -> AnalyticsRepository
  -> ObserveAnalyticsUseCase
  -> GenerateWeeklyReportUseCase / CalculateConsistencyScoreUseCase
  -> AnalyticsViewModel
  -> AnalyticsUiState
  -> AnalyticsScreen
```

```text
current productivity inputs -> EvaluateAchievementRulesUseCase
  -> qualifying achievement IDs -> UnlockAchievementUseCase
  -> AchievementRepository -> Room -> AchievementsUiState
```

## Important Files

- `feature/achievements/AchievementsScreen.kt` and `AchievementsViewModel.kt` — badge state, filter, and progress UI
- `feature/analytics/AnalyticsScreen.kt` and `AnalyticsViewModel.kt` — reports and weekly visualization
- `domain/model/AchievementModels.kt` and `AnalyticsModels.kt` — domain outputs
- `domain/usecase/achievement/` — observation, rule evaluation, and unlock actions
- `domain/usecase/analytics/` — observation, score, report, and text generation
- `data/repository/DefaultAchievementRepository.kt` — persisted badges
- `data/repository/DefaultAnalyticsRepository.kt` — source aggregation
- `core/database/dao/AchievementDao.kt` and `HabitCompletionDao.kt` — underlying streams

## Important Classes

- `EvaluateAchievementRulesUseCase` maps progress thresholds to achievement IDs.
- `UnlockAchievementUseCase` persists a qualified badge.
- `CalculateConsistencyScoreUseCase` combines completion behavior and streak influence.
- `GenerateWeeklyReportUseCase` aggregates seven-day activity.
- `GenerateWeeklyReportTextUseCase` converts report data into a readable summary.
- `AnalyticsViewModel` maps domain reports into screen-specific models.

## Interview Notes

**Why keep achievement rules pure?** Thresholds can be tested quickly without a database, device, or WorkManager.

**Should analytics be stored or calculated?** This sample calculates from source records. Pre-aggregation becomes useful only when data volume or query cost justifies freshness and invalidation complexity.

**Why persist unlocked achievements?** An unlock is historical product state, not merely a transient calculation; persistence preserves its timestamp and status.

## Learning Checklist

- [x] Explain inputs to the consistency score.
- [x] Trace completion history into a weekly report.
- [x] Distinguish achievement qualification from persistence.
- [x] Explain why report text is a separate use case.
- [x] Run achievement and analytics tests.

## Future Improvements

- Add date-range selection and monthly comparisons.
- Add accessible, interactive chart components.
- Add achievement progress metadata instead of UI-only approximations.
- Add repository/ViewModel tests and performance tests for larger histories.

Previous: [Phase 4 — Goals and Routines](PHASE_4_SUMMARY.md) · Next: [Phase 6 — Notifications, WorkManager, and Settings](PHASE_6_SUMMARY.md)
