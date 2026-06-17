package com.example.momentum.domain.usecase.achievement

import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.model.HabitCompletion
import javax.inject.Inject

class EvaluateAchievementRulesUseCase @Inject constructor() {
    operator fun invoke(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        consistencyScore: Float,
    ): Set<String> {
        val completedCount = completions.count { !it.skipped }
        val longestStreak = habits.maxOfOrNull { maxOf(it.currentStreak, it.longestStreak) } ?: 0
        return buildSet {
            if (completedCount >= 1) add(AchievementIds.FIRST_COMPLETION)
            if (longestStreak >= 7) add(AchievementIds.SEVEN_DAY_STREAK)
            if (longestStreak >= 30) add(AchievementIds.THIRTY_DAY_STREAK)
            if (completedCount >= 100) add(AchievementIds.HUNDRED_COMPLETIONS)
            if (consistencyScore >= 90f) add(AchievementIds.PRODUCTIVITY_MASTER)
        }
    }
}

object AchievementIds {
    const val FIRST_COMPLETION = "achievement_first_completion"
    const val SEVEN_DAY_STREAK = "achievement_7_day_streak"
    const val THIRTY_DAY_STREAK = "achievement_30_day_streak"
    const val HUNDRED_COMPLETIONS = "achievement_100_completions"
    const val PRODUCTIVITY_MASTER = "achievement_productivity_master"
}
