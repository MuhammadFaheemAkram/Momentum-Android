package co.bitfuse.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A routine (Room v2, Phase 8A). Its items are separate rows, synced one by one. */
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    /** MORNING, EVENING or CUSTOM. */
    val period: String,
    val version: Long,
)

/** A ROUTINE_CHECK: this item was ticked on this local day. No row = not ticked. */
@Entity(
    tableName = "routine_checks",
    primaryKeys = ["itemId", "localDate"],
)
data class RoutineCheckEntity(
    val itemId: String,
    val localDate: String,
    val version: Long,
)
