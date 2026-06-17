package com.example.momentum.domain.model

data class Routine(
    val id: String,
    val title: String,
    val description: String,
    val period: RoutinePeriod,
    val items: List<RoutineItem>,
)

data class RoutineItem(
    val id: String,
    val routineId: String,
    val title: String,
    val sortOrder: Int,
    val linkedHabitId: String?,
    val isCompleted: Boolean,
)

enum class RoutinePeriod {
    MORNING,
    EVENING,
    CUSTOM;

    companion object {
        fun fromKey(value: String): RoutinePeriod =
            entries.firstOrNull { it.name == value } ?: CUSTOM
    }
}
