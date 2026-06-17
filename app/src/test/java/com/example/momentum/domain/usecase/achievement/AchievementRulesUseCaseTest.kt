package com.example.momentum.domain.usecase.achievement

import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.model.HabitCategory
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.model.HabitFrequency
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementRulesUseCaseTest {
    private val useCase = EvaluateAchievementRulesUseCase()

    @Test
    fun unlocksFirstCompletionAndSevenDayStreak() {
        val earned = useCase(
            habits = listOf(sampleHabit(currentStreak = 7, longestStreak = 7)),
            completions = listOf(sampleCompletion(1L)),
            consistencyScore = 50f,
        )

        assertTrue(AchievementIds.FIRST_COMPLETION in earned)
        assertTrue(AchievementIds.SEVEN_DAY_STREAK in earned)
    }

    @Test
    fun unlocksProductivityMasterAtNinetyConsistency() {
        val earned = useCase(
            habits = listOf(sampleHabit(currentStreak = 1, longestStreak = 1)),
            completions = emptyList(),
            consistencyScore = 90f,
        )

        assertTrue(AchievementIds.PRODUCTIVITY_MASTER in earned)
    }

    @Test
    fun unlocksHundredCompletions() {
        val earned = useCase(
            habits = listOf(sampleHabit(currentStreak = 1, longestStreak = 1)),
            completions = (1L..100L).map { sampleCompletion(it) },
            consistencyScore = 40f,
        )

        assertTrue(AchievementIds.HUNDRED_COMPLETIONS in earned)
    }
}

private fun sampleHabit(
    currentStreak: Int,
    longestStreak: Int,
): Habit =
    Habit(
        id = "habit_read",
        title = "Read",
        description = "",
        category = HabitCategory.READING,
        frequency = HabitFrequency.Daily,
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        completionRate = 0.8f,
        reminderEnabled = false,
        reminderTimeMinutes = null,
        startDateEpochDay = 1L,
        goalCount = 1,
        colorHex = "#FFB84D",
        iconName = "menu_book",
        isArchived = false,
    )

private fun sampleCompletion(day: Long): HabitCompletion =
    HabitCompletion(
        id = "completion_$day",
        habitId = "habit_read",
        completedDate = day,
        skipped = false,
        notes = null,
    )
