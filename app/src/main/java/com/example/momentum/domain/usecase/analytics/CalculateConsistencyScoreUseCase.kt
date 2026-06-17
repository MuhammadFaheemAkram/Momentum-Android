package com.example.momentum.domain.usecase.analytics

import com.example.momentum.domain.model.Habit
import javax.inject.Inject

class CalculateConsistencyScoreUseCase @Inject constructor() {
    operator fun invoke(habits: List<Habit>): Float {
        if (habits.isEmpty()) return 0f
        val averageCompletionRate = habits.map { it.completionRate }.average().toFloat()
        val streakBoost = habits.maxOfOrNull { it.currentStreak }
            ?.coerceAtMost(30)
            ?.toFloat()
            ?.div(30f)
            ?.times(10f)
            ?: 0f
        return (averageCompletionRate * 90f + streakBoost).coerceIn(0f, 100f)
    }
}
