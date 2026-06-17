package com.example.momentum.domain.model

data class Habit(
    val id: String,
    val title: String,
    val description: String,
    val category: HabitCategory,
    val frequency: HabitFrequency,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate: Float,
    val reminderEnabled: Boolean,
    val reminderTimeMinutes: Int?,
    val startDateEpochDay: Long,
    val goalCount: Int,
    val colorHex: String,
    val iconName: String,
    val isArchived: Boolean,
)

data class HabitCompletion(
    val id: String,
    val habitId: String,
    val completedDate: Long,
    val skipped: Boolean,
    val notes: String?,
)

enum class HabitCategory(val displayName: String) {
    HEALTH("Health"),
    FITNESS("Fitness"),
    LEARNING("Learning"),
    PRODUCTIVITY("Productivity"),
    READING("Reading"),
    FINANCE("Finance"),
    PERSONAL("Personal");

    companion object {
        fun fromKey(value: String): HabitCategory =
            entries.firstOrNull { it.name == value } ?: PERSONAL
    }
}

sealed interface HabitFrequency {
    val label: String

    data object Daily : HabitFrequency {
        override val label: String = "Daily"
    }

    data object Weekly : HabitFrequency {
        override val label: String = "Weekly"
    }

    data class CustomDays(val daysOfWeek: Set<Int>) : HabitFrequency {
        override val label: String = "Custom"
    }
}
