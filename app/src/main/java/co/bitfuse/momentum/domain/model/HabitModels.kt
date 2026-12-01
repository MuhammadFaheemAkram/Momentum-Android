package co.bitfuse.momentum.domain.model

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
    /** Phase 8B: from the server's stats. DAYS, or WEEKS for "N times per week" habits. */
    val streakUnit: StreakUnit = StreakUnit.DAYS,
    /** Phase 8B: by the habit's schedule (the server decides; a Mon/Wed/Fri habit isn't due on Tuesday). */
    val dueToday: Boolean = true,
)

enum class StreakUnit(val shortLabel: String) {
    DAYS("d"),
    WEEKS("w");

    companion object {
        fun fromKey(value: String?): StreakUnit = entries.firstOrNull { it.name == value } ?: DAYS
    }
}

/** Phase 8B: one habit's heatmap (GET /habits/{id}/calendar), whole weeks, oldest first. */
data class HabitCalendar(
    val days: List<CalendarDay>,
    val totalCompletions: Int,
)

data class CalendarDay(
    val dateEpochDay: Long,
    val state: DayState,
    val count: Int,
)

/** The server's verdict for one day of one habit. */
enum class DayState {
    DONE, PARTIAL, SKIPPED, MISSED, PENDING, NOT_DUE, BEFORE_START, FUTURE;

    companion object {
        fun fromKey(value: String): DayState = entries.firstOrNull { it.name == value } ?: NOT_DUE
    }
}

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
