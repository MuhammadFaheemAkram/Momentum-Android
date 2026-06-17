package com.example.momentum.data.mapper

import com.example.momentum.core.database.entity.ReminderEntity
import com.example.momentum.data.reminder.ReminderDto
import com.example.momentum.domain.model.Reminder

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
