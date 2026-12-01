package co.bitfuse.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One step of a routine (Room v2, Phase 8A).
 *
 * v1 had `sortOrder` 0, 1, 2 (moving an item renumbered every item in
 * between, so two phones' moves conflicted) and `isCompleted` (ticked
 * forever, never reset). v2 has:
 *   - `rank`: a fractional index; a move changes ONE row (core/sync/Ranks.kt)
 *   - ticks per DAY in routine_checks
 */
@Entity(
    tableName = "routine_items",
    indices = [Index(value = ["routineId"])],
)
data class RoutineItemEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val title: String,
    val rank: String,
    val linkedHabitId: String?,
    val version: Long,
)
