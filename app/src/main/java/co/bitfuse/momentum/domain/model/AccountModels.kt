package co.bitfuse.momentum.domain.model

/**
 * Phase 8B: the account's settings, as the SERVER keeps them (synced like any
 * row: SETTINGS). The phone-only preferences (theme, dynamic colour, the local
 * reminder default) stay in UserSettings / DataStore.
 */
data class AccountSettings(
    /** IANA zone ("Asia/Karachi"): the server's "today" and the 21:00 summary use it. */
    val timeZone: String,
    /** ISO weekday the week starts on: 1 = Monday, 7 = Sunday (weekly goals, weekly habits). */
    val weekStart: Int,
    /** Pushes from the server (summary, nudges, badges). */
    val notificationsEnabled: Boolean,
    val dailySummaryEnabled: Boolean,
    /** "HH:MM" in the user's zone. */
    val dailySummaryTime: String,
)

/** Phase 8B: a push the server sent (GET /notifications). */
data class AppNotification(
    val id: String,
    /** DAILY_SUMMARY, MISSED_HABITS or ACHIEVEMENT. */
    val kind: String,
    val title: String,
    val body: String,
    val sentAtMillis: Long,
)

/** Phase 8B: one search hit, from the server (or from Room when offline). */
data class SearchHit(
    val kind: SearchKind,
    val id: String,
    val title: String,
    /** ROUTINE_ITEM: the routine to open. */
    val routineId: String?,
)

enum class SearchKind(val label: String) {
    HABIT("Habit"),
    GOAL("Goal"),
    ROUTINE("Routine"),
    ROUTINE_ITEM("Routine step");

    companion object {
        fun fromKey(value: String): SearchKind = entries.firstOrNull { it.name == value } ?: HABIT
    }
}
