package co.bitfuse.momentum.data.mapper

import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.database.entity.HabitEntryEntity
import co.bitfuse.momentum.core.database.entity.RoutineEntity
import co.bitfuse.momentum.core.database.entity.RoutineItemEntity
import co.bitfuse.momentum.core.network.dto.HabitStatsDto
import co.bitfuse.momentum.domain.model.Goal
import co.bitfuse.momentum.domain.model.GoalPeriod
import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitCategory
import co.bitfuse.momentum.domain.model.HabitCompletion
import co.bitfuse.momentum.domain.model.HabitFrequency
import co.bitfuse.momentum.domain.model.Routine
import co.bitfuse.momentum.domain.model.RoutineItem
import co.bitfuse.momentum.domain.model.RoutinePeriod
import co.bitfuse.momentum.domain.model.StreakUnit
import java.time.LocalDate

/*
 * Room v2 rows <-> the domain models the screens already use (Phase 8A).
 *
 * The domain models didn't change, so the screens barely did. What changed
 * is underneath: dates are local "YYYY-MM-DD", the schedule matches the
 * API's, and the derived numbers (streaks, goal progress) are computed when
 * read instead of stored.
 */

// ------------------------------------------------------------------ habits

/**
 * [stats] = the SERVER's numbers for this habit (Phase 8B: GET /habits, cached),
 * computed with the real rules: the schedule, skip = a neutral day, weekly
 * targets counted in weeks, today's grace (backend Phase 2). null for a habit
 * the server hasn't seen yet (made offline): zeros until the next sync.
 */
fun HabitEntity.toDomain(stats: HabitStatsDto?, today: LocalDate): Habit =
    Habit(
        id = id,
        title = title,
        description = description,
        category = HabitCategory.fromKey(category),
        frequency = when (scheduleKind) {
            "WEEKDAYS" -> HabitFrequency.CustomDays(weekdaysCsv.split(",").mapNotNull { it.toIntOrNull() }.toSet())
            // The app shows "Weekly"; the N (times per week) is kept in the row.
            "WEEKLY_TARGET" -> HabitFrequency.Weekly
            else -> HabitFrequency.Daily
        },
        currentStreak = stats?.currentStreak ?: 0,
        longestStreak = stats?.longestStreak ?: 0,
        completionRate = (stats?.completionRate ?: 0.0).toFloat(),
        reminderEnabled = reminderEnabled,
        reminderTimeMinutes = reminderTime?.toMinutes(),
        startDateEpochDay = LocalDate.parse(startDate).toEpochDay(),
        goalCount = targetPerDay,
        colorHex = colorHex.orEmpty(),
        iconName = iconName.orEmpty(),
        isArchived = isArchived,
        streakUnit = StreakUnit.fromKey(stats?.streakUnit),
        // The server's answer is for ITS today; until it has one (or on a new day), the schedule decides.
        dueToday = if (stats != null && stats.asOf == today.toString()) stats.dueToday else isScheduledOn(today),
    )

/** Weekday habits: only on their days. Daily and "N per week": any day may count. */
private fun HabitEntity.isScheduledOn(day: LocalDate): Boolean =
    scheduleKind != "WEEKDAYS" || day.dayOfWeek.value in weekdaysCsv.split(",").mapNotNull { it.toIntOrNull() }

/**
 * The row to store for an edited [Habit]. [before] is the stored row (null
 * for a new habit): what the domain model can't express is kept from it.
 */
fun Habit.toEntity(before: HabitEntity?): HabitEntity {
    val keptTimesPerWeek = before?.timesPerWeek ?: 1
    val (kind, weekdays) = when (val schedule = frequency) {
        HabitFrequency.Daily -> "DAILY" to ""
        HabitFrequency.Weekly -> "WEEKLY_TARGET" to ""
        // ISO weekdays, 1 = Monday: the same numbers as the API.
        is HabitFrequency.CustomDays -> "WEEKDAYS" to schedule.daysOfWeek.sorted().joinToString(",")
    }
    return HabitEntity(
        id = id,
        title = title,
        description = description,
        category = category.name,
        scheduleKind = kind,
        weekdaysCsv = weekdays,
        timesPerWeek = keptTimesPerWeek,
        targetPerDay = goalCount,
        // "" in the domain model means "none": keep what the server had (or null).
        colorHex = colorHex.ifBlank { before?.colorHex },
        iconName = iconName.ifBlank { before?.iconName },
        reminderEnabled = reminderEnabled,
        reminderTime = reminderTimeMinutes?.let { "%02d:%02d".format(it / 60, it % 60) },
        startDate = LocalDate.ofEpochDay(startDateEpochDay).toString(),
        isArchived = isArchived,
        version = before?.version ?: 0,
    )
}

fun HabitEntryEntity.toDomain(): HabitCompletion =
    HabitCompletion(
        id = "${habitId}_$localDate",
        habitId = habitId,
        completedDate = LocalDate.parse(localDate).toEpochDay(),
        skipped = status == "SKIPPED",
        notes = note.ifEmpty { null },
    )

private fun String.toMinutes(): Int? {
    val parts = split(":")
    val hours = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val minutes = parts.getOrNull(1)?.toIntOrNull() ?: return null
    return hours * 60 + minutes
}

// ------------------------------------------------------------------ routines

/** Items in rank order; [checkedToday] = the ids of the items ticked today. */
fun RoutineEntity.toDomain(items: List<RoutineItemEntity>, checkedToday: Set<String>): Routine =
    Routine(
        id = id,
        title = title,
        description = description,
        period = RoutinePeriod.fromKey(period),
        items = items.sortedBy { it.rank }.mapIndexed { index, item ->
            RoutineItem(
                id = item.id,
                routineId = item.routineId,
                title = item.title,
                // The position on screen. The STORED order is the rank (core/sync/Ranks.kt).
                sortOrder = index,
                linkedHabitId = item.linkedHabitId,
                isCompleted = item.id in checkedToday,
            )
        },
    )

// ------------------------------------------------------------------ goals

/** [count] = the progress in the current window [windowStart]..[windowEnd]. */
fun GoalEntity.toDomain(count: Int, windowEnd: LocalDate): Goal =
    Goal(
        id = id,
        title = title,
        description = description,
        period = GoalPeriod.fromKey(period),
        targetCount = targetCount,
        currentCount = count,
        dueDateEpochDay = windowEnd.toEpochDay(),
        completed = count >= targetCount,
    )
