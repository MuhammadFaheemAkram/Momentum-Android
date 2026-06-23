package co.bitfuse.momentum.data.mapper

import co.bitfuse.momentum.core.database.entity.ReminderEntity
import co.bitfuse.momentum.data.reminder.ReminderDto
import co.bitfuse.momentum.domain.model.Reminder

fun ReminderDto.toEntity(): ReminderEntity =
    ReminderEntity(
        id = id,
        habitId = habitId,
        title = title,
        hour = hour,
        minute = minute,
        enabled = enabled,
        daysOfWeekCsv = daysOfWeek.sorted().toCsv(),
    )

fun ReminderEntity.toDomain(): Reminder =
    Reminder(
        id = id,
        habitId = habitId,
        title = title,
        hour = hour,
        minute = minute,
        enabled = enabled,
        daysOfWeek = daysOfWeekCsv.toIntSet(),
    )

fun Reminder.toEntity(): ReminderEntity =
    ReminderEntity(
        id = id,
        habitId = habitId,
        title = title,
        hour = hour,
        minute = minute,
        enabled = enabled,
        daysOfWeekCsv = daysOfWeek.sorted().toCsv(),
    )

private fun Iterable<Int>.toCsv(): String = joinToString(separator = ",")

private fun String.toIntSet(): Set<Int> =
    split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .toSet()
