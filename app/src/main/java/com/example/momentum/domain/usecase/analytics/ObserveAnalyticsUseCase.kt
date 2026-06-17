package com.example.momentum.domain.usecase.analytics

import com.example.momentum.core.common.AppClock
import com.example.momentum.domain.model.Achievement
import com.example.momentum.domain.model.AnalyticsReport
import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.repository.AchievementRepository
import com.example.momentum.domain.repository.CompletionRepository
import com.example.momentum.domain.usecase.habit.ObserveHabitsUseCase
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveAnalyticsUseCase @Inject constructor(
    observeHabits: ObserveHabitsUseCase,
    completionRepository: CompletionRepository,
    achievementRepository: AchievementRepository,
    private val calculateConsistencyScore: CalculateConsistencyScoreUseCase,
    private val generateWeeklyReport: GenerateWeeklyReportUseCase,
    private val clock: AppClock,
) {
    private val habitsFlow = observeHabits()
    private val completionsFlow = completionRepository.observeCompletions()
    private val achievementsFlow = achievementRepository.observeAchievements()

    operator fun invoke(): Flow<AnalyticsReport> =
        combine(
            habitsFlow,
            completionsFlow,
            achievementsFlow,
        ) { habits, completions, achievements ->
            buildReport(habits, completions, achievements)
        }

    private fun buildReport(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        achievements: List<Achievement>,
    ): AnalyticsReport {
        val consistencyScore = calculateConsistencyScore(habits)
        val monthlyStart = clock.todayEpochDay() - 29
        val monthlyCompletions = completions.count {
            it.completedDate >= monthlyStart && !it.skipped
        }
        val mostSuccessfulHabit = habits.maxByOrNull { it.completionRate }
        val completionRate = if (habits.isEmpty()) {
            0f
        } else {
            habits.map { it.completionRate }.average().toFloat()
        }.coerceIn(0f, 1f)

        return AnalyticsReport(
            completionRate = completionRate,
            consistencyScore = consistencyScore,
            currentStreak = habits.maxOfOrNull { it.currentStreak } ?: 0,
            monthlyCompletions = monthlyCompletions,
            mostSuccessfulHabitTitle = mostSuccessfulHabit?.title,
            weeklyProgress = generateWeeklyReport(habits, completions, clock.todayEpochDay()),
            unlockedAchievements = achievements.count { it.unlocked },
            totalAchievements = achievements.size,
        )
    }
}
