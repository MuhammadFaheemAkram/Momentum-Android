package co.bitfuse.momentum.core.network.dto

import kotlinx.serialization.Serializable

/*
 * Phase 8B: the server's READ MODELS, as the API sends them (recorded in
 * app/src/test/resources/api/: dashboard.json, analytics.json, ...).
 * Only the fields the app shows are declared; the rest is ignored
 * (ignoreUnknownKeys), so the API can add fields without breaking the app.
 */

// ------------------------------------------------------------------ habits + stats

/** GET /habits: one habit; only its id and `stats` are used (the habit itself comes from sync). */
@Serializable
data class HabitStatsHolderDto(
    val id: String,
    val stats: HabitStatsDto,
)

@Serializable
data class HabitStatsDto(
    /** The user's local date these numbers are for. */
    val asOf: String,
    /** DAYS, or WEEKS for "N times per week" habits. */
    val streakUnit: String,
    val currentStreak: Int,
    val longestStreak: Int,
    /** 0-1 over the last 30 days (weekly habits: 5 weeks); null = nothing due yet. */
    val completionRate: Double? = null,
    /** By the habit's schedule: a Mon/Wed/Fri habit isn't due on Tuesday. */
    val dueToday: Boolean,
)

// ------------------------------------------------------------------ dashboard + analytics

@Serializable
data class DayProgressDto(
    val date: String,
    val due: Int,
    val done: Int,
    /** done / due; null when nothing was due. */
    val rate: Double? = null,
)

@Serializable
data class StreakHighlightDto(
    val habitId: String,
    val title: String,
    val length: Int,
    val unit: String,
)

@Serializable
data class RateHighlightDto(
    val habitId: String,
    val title: String,
    val rate: Double,
)

@Serializable
data class DashboardDto(
    val date: String,
    val today: DayProgressDto,
    val activeHabits: Int,
    val bestCurrentStreak: StreakHighlightDto? = null,
    /** 0-100: the mean of the active habits' 30-day rates. ONE formula, the same everywhere. */
    val consistency: Int? = null,
    val last7Days: List<DayProgressDto>,
)

@Serializable
data class AnalyticsDto(
    val asOf: String,
    val consistency: Int? = null,
    val totalCompletions: Int,
    val last30DaysCompletions: Int,
    val bestCurrentStreak: StreakHighlightDto? = null,
    val longestStreak: StreakHighlightDto? = null,
    val mostConsistentHabit: RateHighlightDto? = null,
    val last7Days: List<DayProgressDto>,
)

// ------------------------------------------------------------------ achievements

@Serializable
data class AchievementDto(
    /** e.g. "first_completion", "streak_7". */
    val code: String,
    val title: String,
    val description: String,
    val threshold: Int,
    /** The user's number for this rule, at most `threshold` (4 of 7). */
    val progress: Int,
    val unlocked: Boolean,
    val unlockedAt: String? = null,
)

// ------------------------------------------------------------------ goals

@Serializable
data class GoalProgressHolderDto(
    val id: String,
    val progress: GoalWindowProgressDto,
)

@Serializable
data class GoalWindowProgressDto(
    val periodStart: String,
    val periodEnd: String,
    val count: Int,
    val target: Int,
    val completed: Boolean,
)

// ------------------------------------------------------------------ calendar

@Serializable
data class CalendarDto(
    val habitId: String,
    val start: String,
    val end: String,
    /** Oldest first, whole weeks: 7 per row. */
    val days: List<CalendarDayDto>,
    val totalCompletions: Int,
)

@Serializable
data class CalendarDayDto(
    val date: String,
    /** DONE, PARTIAL, SKIPPED, MISSED, PENDING (today, not done yet), NOT_DUE, BEFORE_START, FUTURE. */
    val state: String,
    val count: Int,
)

// ------------------------------------------------------------------ notifications, search

@Serializable
data class NotificationDto(
    val id: String,
    /** DAILY_SUMMARY, MISSED_HABITS or ACHIEVEMENT. */
    val kind: String,
    val title: String,
    val body: String,
    val sentAt: String,
)

@Serializable
data class SearchResultDto(
    /** HABIT, GOAL, ROUTINE or ROUTINE_ITEM. */
    val kind: String,
    val id: String,
    val title: String,
    val routineId: String? = null,
    val matchedIn: String,
)
