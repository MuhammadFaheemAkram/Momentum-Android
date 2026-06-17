package com.example.momentum.data.repository

import com.example.momentum.core.common.AppClock
import com.example.momentum.core.database.dao.HabitCompletionDao
import com.example.momentum.core.database.dao.HabitDao
import com.example.momentum.domain.model.ProductivitySummary
import com.example.momentum.domain.repository.AnalyticsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class DefaultAnalyticsRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val completionDao: HabitCompletionDao,
    private val clock: AppClock,
) : AnalyticsRepository {
    override fun observeProductivitySummary(): Flow<ProductivitySummary> =
        combine(
            habitDao.observeHabits(),
            completionDao.observeCompletions(),
        ) { habits, completions ->
            val today = clock.todayEpochDay()
            val completedToday = completions
                .filter { it.completedDateEpochDay == today && !it.skipped }
                .map { it.habitId }
                .distinct()
                .size
            val activeHabits = habits.size
            val todayCompletionRate = if (activeHabits == 0) {
                0f
            } else {
                completedToday.toFloat() / activeHabits.toFloat()
            }
            val consistencyScore = if (activeHabits == 0) {
                0f
            } else {
                habits.map { it.completionRate }.average().toFloat() * 100f
            }

            ProductivitySummary(
                todayCompletionRate = todayCompletionRate,
                activeHabits = activeHabits,
                currentStreak = habits.maxOfOrNull { it.currentStreak } ?: 0,
                consistencyScore = consistencyScore.coerceIn(0f, 100f),
            )
        }
}
