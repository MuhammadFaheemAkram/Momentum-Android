package co.bitfuse.momentum.domain.model

data class ProductivitySummary(
    val todayCompletionRate: Float,
    val activeHabits: Int,
    val currentStreak: Int,
    val consistencyScore: Float,
)
