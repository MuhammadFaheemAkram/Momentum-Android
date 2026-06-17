package com.example.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.momentum.core.database.entity.RoutineEntity
import com.example.momentum.core.database.entity.RoutineItemEntity
import com.example.momentum.core.database.relation.RoutineWithItems
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines ORDER BY period ASC, title ASC")
    abstract fun observeRoutinesWithItems(): Flow<List<RoutineWithItems>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertRoutineItems(items: List<RoutineItemEntity>)

    @Query("DELETE FROM routine_items WHERE routineId = :routineId")
    abstract suspend fun deleteItemsForRoutine(routineId: String)

    @Query("DELETE FROM routines WHERE id = :routineId")
    abstract suspend fun deleteRoutine(routineId: String)

    @Transaction
    open suspend fun upsertRoutineWithItems(
        routine: RoutineEntity,
        items: List<RoutineItemEntity>,
    ) {
        upsertRoutine(routine)
        deleteItemsForRoutine(routine.id)
        if (items.isNotEmpty()) {
            upsertRoutineItems(items)
        }
    }
}
