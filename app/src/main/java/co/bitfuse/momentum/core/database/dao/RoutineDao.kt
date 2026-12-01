package co.bitfuse.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import co.bitfuse.momentum.core.database.entity.RoutineCheckEntity
import co.bitfuse.momentum.core.database.entity.RoutineEntity
import co.bitfuse.momentum.core.database.entity.RoutineItemEntity
import kotlinx.coroutines.flow.Flow

/** Routines, their items and the per-day ticks (Room v2, Phase 8A). */
@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY period ASC, title ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    /**
     * Ordered by rank with BINARY collation (byte order, SQLite's default for
     * `=`/`ORDER BY` on TEXT), the same order as the server's COLLATE "C".
     */
    @Query("SELECT * FROM routine_items ORDER BY routineId ASC, rank ASC")
    fun observeItems(): Flow<List<RoutineItemEntity>>

    @Query("SELECT * FROM routine_checks WHERE localDate = :localDate")
    fun observeChecksOn(localDate: String): Flow<List<RoutineCheckEntity>>

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getRoutine(id: String): RoutineEntity?

    @Query("SELECT * FROM routine_items WHERE routineId = :routineId ORDER BY rank ASC")
    suspend fun getItems(routineId: String): List<RoutineItemEntity>

    @Query("SELECT * FROM routine_checks WHERE itemId = :itemId AND localDate = :localDate LIMIT 1")
    suspend fun getCheck(itemId: String, localDate: String): RoutineCheckEntity?

    @Upsert
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Upsert
    suspend fun upsertItem(item: RoutineItemEntity)

    @Upsert
    suspend fun upsertCheck(check: RoutineCheckEntity)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: String)

    @Query("DELETE FROM routine_items WHERE id = :id")
    suspend fun deleteItem(id: String)

    @Query("DELETE FROM routine_checks WHERE itemId = :itemId AND localDate = :localDate")
    suspend fun deleteCheck(itemId: String, localDate: String)
}
