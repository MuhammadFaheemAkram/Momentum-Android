package com.example.momentum.domain.usecase.analytics

import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.model.WeeklyProgress
import javax.inject.Inject

class GenerateWeeklyReportUseCase @Inject constructor() {
    operator fun invoke(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        todayEpochDay: Long,
    ): List<WeeklyProgress> =
        (6 downTo 0).map { offset ->
            val day = todayEpochDay - offset
            val completedCount = completions
                .filter { it.completedDate == day && !it.skipped }
                .map { it.habitId }
                .distinct()
                .size
            val scheduledCount = habits.size
            WeeklyProgress(
                label = if (offset == 0) "Today" else "$offset days ago",
                completionCount = completedCount,
                scheduledCount = scheduledCount,
                completionRate = if (scheduledCount == 0) {
                    0f
                } else {
                    completedCount.toFloat() / scheduledCount.toFloat()
                }.coerceIn(0f, 1f),
            )
        }
}
