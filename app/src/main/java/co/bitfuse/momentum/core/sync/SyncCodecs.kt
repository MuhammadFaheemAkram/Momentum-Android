package co.bitfuse.momentum.core.sync

import co.bitfuse.momentum.core.database.entity.AccountSettingsEntity
import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.core.database.entity.GoalProgressEntity
import co.bitfuse.momentum.core.database.entity.HabitEntity
import co.bitfuse.momentum.core.database.entity.HabitEntryEntity
import co.bitfuse.momentum.core.database.entity.RoutineCheckEntity
import co.bitfuse.momentum.core.database.entity.RoutineEntity
import co.bitfuse.momentum.core.database.entity.RoutineItemEntity
import co.bitfuse.momentum.core.network.dto.EntryRecordDto
import co.bitfuse.momentum.core.network.dto.GoalProgressRecordDto
import co.bitfuse.momentum.core.network.dto.GoalRecordDto
import co.bitfuse.momentum.core.network.dto.HabitRecordDto
import co.bitfuse.momentum.core.network.dto.RoutineCheckRecordDto
import co.bitfuse.momentum.core.network.dto.RoutineItemRecordDto
import co.bitfuse.momentum.core.network.dto.RoutineRecordDto
import co.bitfuse.momentum.core.network.dto.SettingsRecordDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The 8 kinds of synced rows, spelled as the API spells them. */
object SyncEntity {
    const val SETTINGS = "SETTINGS"
    const val HABIT = "HABIT"
    const val HABIT_ENTRY = "HABIT_ENTRY"
    const val ROUTINE = "ROUTINE"
    const val ROUTINE_ITEM = "ROUTINE_ITEM"
    const val ROUTINE_CHECK = "ROUTINE_CHECK"
    const val GOAL = "GOAL"
    const val GOAL_PROGRESS = "GOAL_PROGRESS"
}

/**
 * Room rows <-> the API's JSON (Phase 8A).
 *
 * For each table, three things:
 *   key(row)      the row's primary key, as the API names it
 *   fields(row)   the fields a PUSH may set, as JSON, with the API's names.
 *                 Mutations are built by comparing fields(before) with
 *                 fields(after) (core/sync/Mutations.kt), so these must be
 *                 EXACTLY what the server compares: never a version or a timestamp.
 *   fromRecord()  a record from the change feed or a push answer -> a Room row
 *
 * Kotlin analogy: one Retrofit converter per type, written out by hand,
 * because one sync message can carry any of the 8 types.
 */
object SyncCodecs {

    // ------------------------------------------------------------- keys

    fun habitKey(id: String) = mapOf("id" to id)

    fun entryKey(habitId: String, localDate: String) = mapOf("habitId" to habitId, "localDate" to localDate)

    fun routineKey(id: String) = mapOf("id" to id)

    fun itemKey(id: String) = mapOf("id" to id)

    fun checkKey(itemId: String, localDate: String) = mapOf("itemId" to itemId, "localDate" to localDate)

    fun goalKey(id: String) = mapOf("id" to id)

    fun progressKey(goalId: String, periodStart: String) = mapOf("goalId" to goalId, "periodStart" to periodStart)

    /** A key as text with sorted names, so two keys can be compared in SQL (pending_mutations.keyJson). */
    fun keyJson(key: Map<String, String>): String =
        JsonObject(key.toSortedMap().mapValues { JsonPrimitive(it.value) }).toString()

    // ------------------------------------------------------------- fields

    fun habitFields(habit: HabitEntity): JsonObject = JsonObject(
        mapOf(
            "title" to JsonPrimitive(habit.title),
            "description" to JsonPrimitive(habit.description),
            "category" to JsonPrimitive(habit.category),
            // ONE field on the server: two devices' schedules never mix into an invalid one.
            "schedule" to scheduleJson(habit),
            "targetPerDay" to JsonPrimitive(habit.targetPerDay),
            "color" to nullable(habit.colorHex),
            "icon" to nullable(habit.iconName),
            "reminderEnabled" to JsonPrimitive(habit.reminderEnabled),
            "reminderTime" to nullable(habit.reminderTime),
            "startDate" to JsonPrimitive(habit.startDate),
            "isArchived" to JsonPrimitive(habit.isArchived),
        ),
    )

    /** Only the keys of THAT kind: the server rejects e.g. `weekdays` on a DAILY schedule. */
    private fun scheduleJson(habit: HabitEntity): JsonObject = when (habit.scheduleKind) {
        "WEEKDAYS" -> JsonObject(
            mapOf(
                "kind" to JsonPrimitive("WEEKDAYS"),
                "weekdays" to JsonArray(csvToInts(habit.weekdaysCsv).map { JsonPrimitive(it) }),
            ),
        )
        "WEEKLY_TARGET" -> JsonObject(
            mapOf("kind" to JsonPrimitive("WEEKLY_TARGET"), "timesPerWeek" to JsonPrimitive(habit.timesPerWeek)),
        )
        else -> JsonObject(mapOf("kind" to JsonPrimitive("DAILY")))
    }

    fun entryFields(entry: HabitEntryEntity): JsonObject = JsonObject(
        mapOf(
            "status" to JsonPrimitive(entry.status),
            "count" to JsonPrimitive(entry.count),
            "note" to JsonPrimitive(entry.note),
        ),
    )

    fun routineFields(routine: RoutineEntity): JsonObject = JsonObject(
        mapOf(
            "title" to JsonPrimitive(routine.title),
            "description" to JsonPrimitive(routine.description),
            "period" to JsonPrimitive(routine.period),
        ),
    )

    fun itemFields(item: RoutineItemEntity): JsonObject = JsonObject(
        mapOf(
            "routineId" to JsonPrimitive(item.routineId),
            "title" to JsonPrimitive(item.title),
            "rank" to JsonPrimitive(item.rank),
            "linkedHabitId" to nullable(item.linkedHabitId),
        ),
    )

    /** A tick has no fields: it exists or it doesn't. */
    @Suppress("UNUSED_PARAMETER")
    fun checkFields(check: RoutineCheckEntity): JsonObject = JsonObject(emptyMap())

    fun goalFields(goal: GoalEntity): JsonObject = JsonObject(
        mapOf(
            "title" to JsonPrimitive(goal.title),
            "description" to JsonPrimitive(goal.description),
            "period" to JsonPrimitive(goal.period),
            "targetCount" to JsonPrimitive(goal.targetCount),
            "mode" to JsonPrimitive(goal.mode),
            "habitId" to nullable(goal.habitId),
        ),
    )

    fun progressFields(progress: GoalProgressEntity): JsonObject =
        JsonObject(mapOf("count" to JsonPrimitive(progress.count)))

    // ------------------------------------------------------------- records -> rows

    fun habitFromRecord(record: JsonObject, json: Json): HabitEntity {
        val dto = json.decodeFromJsonElement(HabitRecordDto.serializer(), record)
        return HabitEntity(
            id = dto.id,
            title = dto.title,
            description = dto.description,
            category = dto.category,
            scheduleKind = dto.schedule.kind,
            weekdaysCsv = dto.schedule.weekdays.orEmpty().joinToString(","),
            timesPerWeek = dto.schedule.timesPerWeek ?: 1,
            targetPerDay = dto.targetPerDay,
            colorHex = dto.color,
            iconName = dto.icon,
            reminderEnabled = dto.reminderEnabled,
            reminderTime = dto.reminderTime,
            startDate = dto.startDate,
            isArchived = dto.isArchived,
            version = dto.version,
        )
    }

    fun entryFromRecord(record: JsonObject, json: Json): HabitEntryEntity {
        val dto = json.decodeFromJsonElement(EntryRecordDto.serializer(), record)
        return HabitEntryEntity(dto.habitId, dto.localDate, dto.status, dto.count, dto.note, dto.version)
    }

    fun routineFromRecord(record: JsonObject, json: Json): RoutineEntity {
        val dto = json.decodeFromJsonElement(RoutineRecordDto.serializer(), record)
        return RoutineEntity(dto.id, dto.title, dto.description, dto.period, dto.version)
    }

    fun itemFromRecord(record: JsonObject, json: Json): RoutineItemEntity {
        val dto = json.decodeFromJsonElement(RoutineItemRecordDto.serializer(), record)
        return RoutineItemEntity(dto.id, dto.routineId, dto.title, dto.rank, dto.linkedHabitId, dto.version)
    }

    fun checkFromRecord(record: JsonObject, json: Json): RoutineCheckEntity {
        val dto = json.decodeFromJsonElement(RoutineCheckRecordDto.serializer(), record)
        return RoutineCheckEntity(dto.itemId, dto.localDate, dto.version)
    }

    fun goalFromRecord(record: JsonObject, json: Json): GoalEntity {
        val dto = json.decodeFromJsonElement(GoalRecordDto.serializer(), record)
        return GoalEntity(dto.id, dto.title, dto.description, dto.period, dto.targetCount, dto.mode, dto.habitId, dto.version)
    }

    fun progressFromRecord(record: JsonObject, json: Json): GoalProgressEntity {
        val dto = json.decodeFromJsonElement(GoalProgressRecordDto.serializer(), record)
        return GoalProgressEntity(dto.goalId, dto.periodStart, dto.count, dto.version)
    }

    fun settingsFromRecord(record: JsonObject, json: Json): AccountSettingsEntity {
        val dto = json.decodeFromJsonElement(SettingsRecordDto.serializer(), record)
        return AccountSettingsEntity(
            timeZone = dto.timeZone,
            weekStart = dto.weekStart,
            notificationsEnabled = dto.notificationsEnabled,
            dailySummaryEnabled = dto.dailySummaryEnabled,
            dailySummaryTime = dto.dailySummaryTime,
            version = dto.version,
        )
    }

    // ------------------------------------------------------------- helpers

    private fun nullable(value: String?): JsonElement = if (value == null) JsonNull else JsonPrimitive(value)

    fun csvToInts(csv: String): List<Int> = csv.split(",").mapNotNull { it.trim().toIntOrNull() }
}
