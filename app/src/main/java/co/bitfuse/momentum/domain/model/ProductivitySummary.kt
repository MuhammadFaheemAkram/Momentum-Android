package co.bitfuse.momentum.domain.model

data class ProductivitySummary(
    val todayCompletionRate: Float,
    val activeHabits: Int,
    val currentStreak: Int,
    val consistencyScore: Float,
    /** Phase 8B: from GET /dashboard. Habits due today (by schedule; skips don't count) and done. */
    val todayDue: Int = 0,
    val todayDone: Int = 0,
    /** Phase 8B: the last 7 days, oldest first, ending today. */
    val last7Days: List<WeeklyProgress> = emptyList(),
    /** Phase 8B: false until the first dashboard has been downloaded. */
    val isAvailable: Boolean = true,
)
