package co.bitfuse.momentum.feature.habits

import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitCategory
import co.bitfuse.momentum.domain.model.HabitFrequency

data class HabitUiModel(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val frequency: String,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate: Float,
    val reminderEnabled: Boolean,
    val isArchived: Boolean,
)

fun Habit.toUiModel(): HabitUiModel =
    HabitUiModel(
        id = id,
        title = title,
        description = description,
        category = category.displayName,
        frequency = frequency.displayLabel(),
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        completionRate = completionRate,
        reminderEnabled = reminderEnabled,
        isArchived = isArchived,
    )

fun HabitFrequency.displayLabel(): String =
    when (this) {
        HabitFrequency.Daily -> "Daily"
        HabitFrequency.Weekly -> "Weekly"
        is HabitFrequency.CustomDays -> if (daysOfWeek.isEmpty()) {
            "Custom"
        } else {
            "Custom ${daysOfWeek.sorted().joinToString("/")}"
        }
    }

val habitCategoryFilters = listOf("All") + HabitCategory.entries.map { it.displayName }
