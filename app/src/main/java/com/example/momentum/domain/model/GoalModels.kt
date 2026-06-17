package com.example.momentum.domain.model

data class Goal(
    val id: String,
    val title: String,
    val description: String,
    val period: GoalPeriod,
    val targetCount: Int,
    val currentCount: Int,
    val dueDateEpochDay: Long?,
    val completed: Boolean,
)

enum class GoalPeriod {
    DAILY,
    WEEKLY,
    MONTHLY;

    companion object {
        fun fromKey(value: String): GoalPeriod =
            entries.firstOrNull { it.name == value } ?: WEEKLY
    }
}
