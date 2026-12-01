package co.bitfuse.momentum.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/*
 * Phase 8A: the two sync endpoints of the Momentum API (backend Phases 4 and 5).
 *
 *   GET  /sync/changes?since=42      DOWN: every row of mine that changed after version 42
 *   POST /sync/push                  UP:   my offline edits, oldest first
 *
 * One shape for all 8 kinds of rows: `entity` says which kind, `key` is the
 * row's primary key, `record` is the whole stored row (as JSON). The record
 * stays a JsonObject here and is decoded by that entity's codec
 * (core/sync/SyncCodecs.kt), so ONE list can hold habits, check-ins and goals.
 */

/** One row that changed on the server. `record` is null for a deletion (a tombstone). */
@Serializable
data class ChangeDto(
    val entity: String,
    val version: Long,
    val deleted: Boolean,
    /** {"id": "..."} or e.g. {"habitId": "...", "localDate": "2026-12-01"}. Always present. */
    val key: Map<String, String>,
    val record: JsonObject? = null,
)

/** GET /sync/changes. Keep asking with `nextSince` while `hasMore` is true. */
@Serializable
data class ChangesPageDto(
    val changes: List<ChangeDto>,
    val nextSince: Long,
    val hasMore: Boolean,
)

/**
 * One offline edit, as POST /sync/push expects it.
 *
 *   base    the values of the changed fields BEFORE my edit, as I last knew
 *           them; null = a new row. The server compares base / mine / theirs
 *           field by field (backend Phase 5: the three-way merge).
 *   fields  the new values, changed fields only (all of them for a new row).
 */
@Serializable
data class MutationDto(
    /** Made once, when the edit happens, and resent UNCHANGED on every retry: exactly-once. */
    val mutationId: String,
    val entity: String,
    /** UPSERT or DELETE. */
    val op: String,
    val key: Map<String, String>,
    val base: JsonObject?,
    val fields: JsonObject,
)

@Serializable
data class PushRequestDto(
    val mutations: List<MutationDto>,
)

@Serializable
data class MutationErrorDto(
    val code: String,
    val message: String,
)

/**
 * What happened to one mutation, WITH the row as the server has it now:
 * the phone replaces its copy with `record` (or removes it when `deleted`).
 *
 *   APPLIED   stored as sent
 *   MERGED    combined with another device's change (e.g. goal increments added up)
 *   CONFLICT  part or all of it was dropped (reason FIELDS / DELETED / CHANGED_SINCE)
 *   REJECTED  invalid (`error`); nothing was stored
 */
@Serializable
data class MutationResultDto(
    val mutationId: String,
    val status: String,
    val reason: String? = null,
    val conflicts: List<String> = emptyList(),
    val entity: String,
    val key: Map<String, String>,
    val version: Long? = null,
    val deleted: Boolean,
    val record: JsonObject? = null,
    val error: MutationErrorDto? = null,
    /** true: the server had already handled this mutationId (a retry); nothing was applied twice. */
    val replayed: Boolean = false,
)

@Serializable
data class PushResponseDto(
    val results: List<MutationResultDto>,
)

// ----------------------------------------------------------------- records
// The STORED rows, exactly as the API sends them (camelCase). Derived values
// (streaks, rates, goal progress for HABIT goals) are NOT in them.

@Serializable
data class ScheduleDto(
    /** DAILY, WEEKDAYS or WEEKLY_TARGET. */
    val kind: String,
    /** WEEKDAYS only: ISO weekdays, 1 = Monday ... 7 = Sunday. */
    val weekdays: List<Int>? = null,
    /** WEEKLY_TARGET only: N times per week. */
    val timesPerWeek: Int? = null,
)

@Serializable
data class HabitRecordDto(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val schedule: ScheduleDto,
    val targetPerDay: Int,
    val color: String? = null,
    val icon: String? = null,
    val reminderEnabled: Boolean,
    /** "HH:MM", the user's LOCAL wall-clock time. */
    val reminderTime: String? = null,
    /** "YYYY-MM-DD": a local date, not an instant. */
    val startDate: String,
    val isArchived: Boolean,
    val version: Long,
)

@Serializable
data class EntryRecordDto(
    val habitId: String,
    /** The user's LOCAL date of the check-in: the fix for the old UTC-day bug. */
    val localDate: String,
    /** DONE or SKIPPED. */
    val status: String,
    val count: Int,
    val note: String,
    val version: Long,
)

@Serializable
data class RoutineRecordDto(
    val id: String,
    val title: String,
    val description: String,
    val period: String,
    val version: Long,
)

@Serializable
data class RoutineItemRecordDto(
    val id: String,
    val routineId: String,
    val title: String,
    /** Fractional index: items sort by it (core/sync/Ranks.kt). */
    val rank: String,
    val linkedHabitId: String? = null,
    val version: Long,
)

@Serializable
data class RoutineCheckRecordDto(
    val itemId: String,
    val localDate: String,
    val version: Long,
)

@Serializable
data class GoalRecordDto(
    val id: String,
    val title: String,
    val description: String,
    val period: String,
    val targetCount: Int,
    /** MANUAL (counted by hand), HABIT (done check-ins of habitId), ALL_HABITS. */
    val mode: String,
    val habitId: String? = null,
    val version: Long,
)

@Serializable
data class GoalProgressRecordDto(
    val goalId: String,
    /** The first day of the goal's window (the day, the week, the month). */
    val periodStart: String,
    val count: Int,
    val version: Long,
)

@Serializable
data class SettingsRecordDto(
    val timeZone: String,
    /** ISO weekday the week starts on (1 = Monday). Weekly goal windows use it. */
    val weekStart: Int,
    val notificationsEnabled: Boolean,
    val dailySummaryEnabled: Boolean,
    val dailySummaryTime: String,
    val version: Long,
)
