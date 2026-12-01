package co.bitfuse.momentum.domain.model

data class Goal(
    val id: String,
    val title: String,
    val description: String,
    val period: GoalPeriod,
    val targetCount: Int,
    val currentCount: Int,
    val dueDateEpochDay: Long?,
    val completed: Boolean,
    /** Phase 8B: false = counted by the SERVER from check-ins (HABIT / ALL_HABITS goals): no +/-. */
    val isManual: Boolean = true,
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
