package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.database.entity.HabitEntryEntity
import java.time.LocalDate

/**
 * A habit's streaks and rate, computed WHEN READ from its check-ins (Phase 8A).
 *
 * v1 stored these numbers on the habit row and updated them after each
 * check-in on THIS phone, so a check-in synced from another device never
 * updated them. Computing them from the synced check-ins fixes that.
 *
 * The rules are still v1's simple ones (consecutive DONE days, ending today).
 * The API computes the real, schedule-aware rules (skip = neutral day,
 * weekly targets, today's grace: backend Phase 2); Phase 8B shows those.
 */
object HabitStats {
    data class Result(val currentStreak: Int, val longestStreak: Int, val completionRate: Float)

    val EMPTY = Result(0, 0, 0f)

    fun of(habit: HabitEntity, entries: List<HabitEntryEntity>, today: LocalDate): Result {
        val doneDays = entries
            .filter { it.status == "DONE" }
            .map { LocalDate.parse(it.localDate).toEpochDay() }
            .toSet()
        val todayDay = today.toEpochDay()

        var current = 0
        var cursor = todayDay
        while (cursor in doneDays) {
            current += 1
            cursor -= 1
        }

        var longest = 0
        var run = 0
        var previous: Long? = null
        for (day in doneDays.sorted()) {
            run = if (previous != null && day == previous + 1) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }

        val trackedDays = (todayDay - LocalDate.parse(habit.startDate).toEpochDay() + 1).coerceAtLeast(1)
        val rate = (doneDays.count { it <= todayDay }.toFloat() / trackedDays.toFloat()).coerceIn(0f, 1f)
        return Result(current, longest, rate)
    }
}
