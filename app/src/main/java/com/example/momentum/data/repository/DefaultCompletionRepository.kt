package com.example.momentum.data.repository

import com.example.momentum.core.common.AppClock
import com.example.momentum.core.common.IoDispatcher
import com.example.momentum.core.database.dao.HabitCompletionDao
import com.example.momentum.core.database.dao.HabitDao
import com.example.momentum.core.database.entity.HabitCompletionEntity
import com.example.momentum.data.mapper.toDomain
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.repository.CompletionRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultCompletionRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val completionDao: HabitCompletionDao,
    private val clock: AppClock,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CompletionRepository {
    override fun observeCompletions(): Flow<List<HabitCompletion>> =
        completionDao.observeCompletions()
            .map { completions -> completions.map { it.toDomain() } }

    override fun observeCompletions(habitId: String): Flow<List<HabitCompletion>> =
        completionDao.observeCompletionsForHabit(habitId)
            .map { completions -> completions.map { it.toDomain() } }

    override suspend fun completeHabit(
        habitId: String,
        dateEpochDay: Long?,
    ) {
        writeCompletion(
            habitId = habitId,
            dateEpochDay = dateEpochDay ?: clock.todayEpochDay(),
            skipped = false,
        )
    }

    override suspend fun skipHabit(
        habitId: String,
        dateEpochDay: Long?,
    ) {
        writeCompletion(
            habitId = habitId,
            dateEpochDay = dateEpochDay ?: clock.todayEpochDay(),
            skipped = true,
        )
    }

    private suspend fun writeCompletion(
        habitId: String,
        dateEpochDay: Long,
        skipped: Boolean,
    ) {
        withContext(ioDispatcher) {
            val now = clock.currentTimeMillis()
            completionDao.upsertCompletion(
                HabitCompletionEntity(
                    id = "${habitId}_$dateEpochDay",
                    habitId = habitId,
                    completedDateEpochDay = dateEpochDay,
                    skipped = skipped,
                    notes = null,
                    createdAt = now,
                ),
            )
            recalculateHabitStats(habitId, now)
        }
    }

    private suspend fun recalculateHabitStats(
        habitId: String,
        now: Long,
    ) {
        val habit = habitDao.getHabit(habitId) ?: return
        val completedDates = completionDao.getCompletionsForHabit(habitId)
            .filterNot { it.skipped }
            .map { it.completedDateEpochDay }
            .toSet()
        val currentStreak = calculateCurrentStreak(completedDates, clock.todayEpochDay())
        val longestStreak = maxOf(habit.longestStreak, calculateLongestStreak(completedDates))
        val trackedDays = (clock.todayEpochDay() - habit.startDateEpochDay + 1).coerceAtLeast(1)
        val completionRate = (completedDates.size.toFloat() / trackedDays.toFloat()).coerceIn(0f, 1f)

        habitDao.updateStats(
            habitId = habitId,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            completionRate = completionRate,
            updatedAt = now,
        )
    }

    private fun calculateCurrentStreak(
        completedDates: Set<Long>,
        today: Long,
    ): Int {
        var cursor = today
        var streak = 0
        while (completedDates.contains(cursor)) {
            streak += 1
            cursor -= 1
        }
        return streak
    }

    private fun calculateLongestStreak(completedDates: Set<Long>): Int {
        if (completedDates.isEmpty()) return 0
        val sortedDates = completedDates.sorted()
        var current = 1
        var longest = 1
        for (index in 1 until sortedDates.size) {
            current = if (sortedDates[index] == sortedDates[index - 1] + 1) {
                current + 1
            } else {
                1
            }
            longest = maxOf(longest, current)
        }
        return longest
    }
}
