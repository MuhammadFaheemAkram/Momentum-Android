package com.example.momentum.domain.usecase.analytics

import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.model.HabitCategory
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.model.HabitFrequency
import org.junit.Assert.assertEquals
import org.junit.Test

class AnalyticsUseCaseTest {
    @Test
    fun consistencyScoreUsesCompletionRateAndStreakBoost() {
        val useCase = CalculateConsistencyScoreUseCase()

        val result = useCase(
            listOf(
                sampleAnalyticsHabit("a", completionRate = 1f, currentStreak = 30),
                sampleAnalyticsHabit("b", completionRate = 0.5f, currentStreak = 5),
            ),
        )

        assertEquals(77.5f, result, 0.001f)
    }

    @Test
    fun weeklyReportCountsDistinctCompletedHabits() {
        val useCase = GenerateWeeklyReportUseCase()

        val result = useCase(
            habits = listOf(
                sampleAnalyticsHabit("habit_a", completionRate = 1f, currentStreak = 1),
                sampleAnalyticsHabit("habit_b", completionRate = 1f, currentStreak = 1),
            ),
            completions = listOf(
                sampleAnalyticsCompletion("habit_a", 10L),
                sampleAnalyticsCompletion("habit_a", 10L),
                sampleAnalyticsCompletion("habit_b", 10L),
            ),
            todayEpochDay = 10L,
        )

        val today = result.last()
        assertEquals("Today", today.label)
        assertEquals(2, today.completionCount)
        assertEquals(2, today.scheduledCount)
        assertEquals(1f, today.completionRate, 0.001f)
    }

    @Test
    fun reportTextNamesBestDayAndHabit() {
        val useCase = GenerateWeeklyReportTextUseCase()
        val weekly = GenerateWeeklyReportUseCase()(
            habits = listOf(sampleAnalyticsHabit("habit_a", completionRate = 1f, currentStreak = 1)),
            completions = listOf(sampleAnalyticsCompletion("habit_a", 12L)),
            todayEpochDay = 12L,
        )

        val text = useCase(
            com.example.momentum.domain.model.AnalyticsReport(
                completionRate = 1f,
                consistencyScore = 90f,
                currentStreak = 1,
                monthlyCompletions = 1,
                mostSuccessfulHabitTitle = "Read",
                weeklyProgress = weekly,
                unlockedAchievements = 1,
                totalAchievements = 5,
            ),
        )

        assertEquals("Best day: Today at 100%. Most successful habit: Read.", text)
    }
}

private fun sampleAnalyticsHabit(
    id: String,
    completionRate: Float,
    currentStreak: Int,
): Habit =
    Habit(
        id = id,
        title = "Habit $id",
        description = "",
        category = HabitCategory.PRODUCTIVITY,
        frequency = HabitFrequency.Daily,
        currentStreak = currentStreak,
        longestStreak = currentStreak,
        completionRate = completionRate,
        reminderEnabled = false,
        reminderTimeMinutes = null,
        startDateEpochDay = 1L,
        goalCount = 1,
        colorHex = "#047C7A",
        iconName = "task_alt",
        isArchived = false,
    )

private fun sampleAnalyticsCompletion(
    habitId: String,
    day: Long,
): HabitCompletion =
    HabitCompletion(
        id = "${habitId}_$day",
        habitId = habitId,
        completedDate = day,
        skipped = false,
        notes = null,
    )
