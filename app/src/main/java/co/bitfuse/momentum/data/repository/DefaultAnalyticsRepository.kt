package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.domain.model.ProductivitySummary
import co.bitfuse.momentum.domain.repository.AnalyticsRepository
import co.bitfuse.momentum.domain.repository.CompletionRepository
import co.bitfuse.momentum.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * The dashboard's summary, from the local (synced) habits and check-ins.
 * Phase 8A: built on the repositories instead of the DAOs, because the
 * streaks and rates are no longer stored columns (HabitStats computes them).
 * Phase 8B replaces this with the API's GET /dashboard.
 */
class DefaultAnalyticsRepository @Inject constructor(
    private val habitRepository: HabitRepository,
    private val completionRepository: CompletionRepository,
    private val clock: AppClock,
) : AnalyticsRepository {
    override fun observeProductivitySummary(): Flow<ProductivitySummary> =
        combine(
            habitRepository.observeHabits(),
            completionRepository.observeCompletions(),
        ) { habits, completions ->
            val today = clock.todayEpochDay()
            val activeIds = habits.map { it.id }.toSet()
            val completedToday = completions
                .filter { it.completedDate == today && !it.skipped && it.habitId in activeIds }
                .map { it.habitId }
                .distinct()
                .size
            val activeHabits = habits.size
            val todayCompletionRate = if (activeHabits == 0) 0f else completedToday.toFloat() / activeHabits.toFloat()
            val consistencyScore = if (activeHabits == 0) 0f else habits.map { it.completionRate }.average().toFloat() * 100f
            ProductivitySummary(
                todayCompletionRate = todayCompletionRate,
                activeHabits = activeHabits,
                currentStreak = habits.maxOfOrNull { it.currentStreak } ?: 0,
                consistencyScore = consistencyScore.coerceIn(0f, 100f),
            )
        }
}
