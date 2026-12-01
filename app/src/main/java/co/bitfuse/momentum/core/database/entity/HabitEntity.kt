package co.bitfuse.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * ROOM v2 (Phase 8A): the local copy of the user's SYNCED rows.
 *
 * Every table mirrors one record of the Momentum API (core/network/dto/SyncDtos.kt)
 * and has a `version`: the server's version of the row this copy came from
 * (0 = created on this phone, never synced yet). Dates are the user's LOCAL
 * dates as "YYYY-MM-DD" strings, never UTC epoch days (the old bug: a 23:30
 * check-in in Karachi landed on the wrong day).
 *
 * THE v1 BUGS THIS FIXES
 *   1. `@Insert(onConflict = REPLACE)` + `ForeignKey(onDelete = CASCADE)`.
 *      SQLite's REPLACE is DELETE + INSERT, and the DELETE fired the cascade:
 *      editing a habit's title wiped all its check-ins and reminders.
 *      Now: NO foreign keys (the server owns integrity: "deletes win", backend
 *      Phase 5), and writes use @Upsert, which UPDATEs an existing row in place.
 *   2. Derived values (currentStreak, longestStreak, completionRate) were
 *      STORED on the habit and went stale. Now they're computed when read
 *      (data/repository/HabitStats.kt; the server's own stats arrive in 8B).
 *
 * The local data of the v1 app was fake demo data, so the migration to v2 is
 * destructive (fallbackToDestructiveMigration in di/DatabaseModule.kt).
 */

@Entity(tableName = "habits", indices = [Index(value = ["isArchived"])])
data class HabitEntity(
    /** A UUID made ON THE PHONE when the habit is created (it exists offline before the server knows it). */
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    /** DAILY, WEEKDAYS or WEEKLY_TARGET. */
    val scheduleKind: String,
    /** WEEKDAYS: ISO weekdays "1,3,5" (1 = Monday). Empty otherwise. */
    val weekdaysCsv: String,
    /** WEEKLY_TARGET: times per week. Kept even when the app shows plain "Weekly". */
    val timesPerWeek: Int,
    val targetPerDay: Int,
    val colorHex: String?,
    val iconName: String?,
    val reminderEnabled: Boolean,
    /** "HH:MM" local time, or null. */
    val reminderTime: String?,
    /** "YYYY-MM-DD" */
    val startDate: String,
    val isArchived: Boolean,
    val version: Long,
)

/** One habit on one local day. The key is (habit, day): there's never a second row for the same day. */
@Entity(
    tableName = "habit_entries",
    primaryKeys = ["habitId", "localDate"],
    indices = [Index(value = ["localDate"])],
)
data class HabitEntryEntity(
    val habitId: String,
    /** "YYYY-MM-DD" in the user's time zone. */
    val localDate: String,
    /** DONE or SKIPPED (a skipped day is neutral: no break, no credit). */
    val status: String,
    val count: Int,
    val note: String,
    val version: Long,
)
