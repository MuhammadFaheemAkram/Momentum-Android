package com.example.momentum.domain.usecase.streak

import javax.inject.Inject

class CalculateCurrentStreakUseCase @Inject constructor() {
    operator fun invoke(
        completedDates: Set<Long>,
        todayEpochDay: Long,
    ): Int {
        var cursor = todayEpochDay
        var streak = 0
        while (completedDates.contains(cursor)) {
            streak += 1
            cursor -= 1
        }
        return streak
    }
}
