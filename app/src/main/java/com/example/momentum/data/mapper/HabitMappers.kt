package com.example.momentum.data.mapper

import com.example.momentum.core.database.entity.HabitCompletionEntity
import com.example.momentum.core.database.entity.HabitEntity
import com.example.momentum.data.habit.HabitDto
import com.example.momentum.domain.model.Habit
import com.example.momentum.domain.model.HabitCategory
import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.model.HabitFrequency

fun HabitDto.toEntity(now: Long): HabitEntity =
    HabitEntity(
        id = id,
        title = title,
        description = description,
        category = category,
        frequencyType = frequencyType,
        customDaysCsv = customDays.toCsv(),
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        completionRate = completionRate,
        reminderEnabled = reminderEnabled,
        reminderTimeMinutes = reminderTimeMinutes,
        startDateEpochDay = startDateEpochDay,
        goalCount = goalCount,
        colorHex = colorHex,
        iconName = iconName,
        isArchived = false,
        createdAt = now,
        updatedAt = now,
    )

fun HabitEntity.toDomain(): Habit =
    Habit(
        id = id,
        title = title,
        description = description,
        category = HabitCategory.fromKey(category),
        frequency = frequencyFromStorage(frequencyType, customDaysCsv),
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        completionRate = completionRate,
        reminderEnabled = reminderEnabled,
        reminderTimeMinutes = reminderTimeMinutes,
        startDateEpochDay = startDateEpochDay,
        goalCount = goalCount,
        colorHex = colorHex,
        iconName = iconName,
        isArchived = isArchived,
    )

fun Habit.toEntity(now: Long): HabitEntity =
    HabitEntity(
        id = id,
        title = title,
        description = description,
        category = category.name,
        frequencyType = frequency.toStorageType(),
        customDaysCsv = frequency.customDaysCsv(),
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        completionRate = completionRate,
        reminderEnabled = reminderEnabled,
        reminderTimeMinutes = reminderTimeMinutes,
        startDateEpochDay = startDateEpochDay,
        goalCount = goalCount,
        colorHex = colorHex,
        iconName = iconName,
        isArchived = isArchived,
        createdAt = now,
        updatedAt = now,
    )

fun HabitCompletionEntity.toDomain(): HabitCompletion =
    HabitCompletion(
        id = id,
        habitId = habitId,
        completedDate = completedDateEpochDay,
        skipped = skipped,
        notes = notes,
    )

fun HabitCompletion.toEntity(now: Long): HabitCompletionEntity =
    HabitCompletionEntity(
        id = id,
        habitId = habitId,
        completedDateEpochDay = completedDate,
        skipped = skipped,
        notes = notes,
        createdAt = now,
    )

private fun frequencyFromStorage(
    type: String,
    customDaysCsv: String,
): HabitFrequency =
    when (type) {
        "DAILY" -> HabitFrequency.Daily
        "WEEKLY" -> HabitFrequency.Weekly
        "CUSTOM" -> HabitFrequency.CustomDays(customDaysCsv.toIntSet())
        else -> HabitFrequency.Daily
    }

private fun HabitFrequency.toStorageType(): String =
    when (this) {
        HabitFrequency.Daily -> "DAILY"
        HabitFrequency.Weekly -> "WEEKLY"
        is HabitFrequency.CustomDays -> "CUSTOM"
    }

private fun HabitFrequency.customDaysCsv(): String =
    when (this) {
        is HabitFrequency.CustomDays -> daysOfWeek.sorted().toCsv()
        else -> ""
    }

private fun Iterable<Int>.toCsv(): String = joinToString(separator = ",")

private fun String.toIntSet(): Set<Int> =
    split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .toSet()
