package co.bitfuse.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A goal (Room v2, Phase 8A). v1 stored `currentCount`, `dueDate` and
 * `completed` on the goal, and nothing reset them when a new week began.
 * Now the count lives per WINDOW in goal_progress, so a weekly goal starts
 * at 0 every week by itself; the due date and "completed" are computed.
 */
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    /** DAILY, WEEKLY or MONTHLY. */
    val period: String,
    val targetCount: Int,
    /** MANUAL (this app's goals), HABIT or ALL_HABITS (made on another device / Swagger). */
    val mode: String,
    val habitId: String?,
    val version: Long,
)

/** A MANUAL goal's count in one window. Two phones' +1s ADD UP on the server (backend Phase 5). */
@Entity(
    tableName = "goal_progress",
    primaryKeys = ["goalId", "periodStart"],
)
data class GoalProgressEntity(
    val goalId: String,
    /** "YYYY-MM-DD": the first day of the window. */
    val periodStart: String,
    val count: Int,
    val version: Long,
)

/**
 * The account's settings as the SERVER has them (one row, id = 1). In 8A
 * the app only READS them (weekStart for weekly goal windows); 8B edits them.
 * The phone-only settings (theme, dynamic colour) stay in DataStore.
 */
@Entity(tableName = "account_settings")
data class AccountSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val timeZone: String,
    val weekStart: Int,
    val notificationsEnabled: Boolean,
    val dailySummaryEnabled: Boolean,
    val dailySummaryTime: String,
    val version: Long,
)
