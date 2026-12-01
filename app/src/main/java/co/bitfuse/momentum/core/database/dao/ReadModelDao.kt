package co.bitfuse.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import co.bitfuse.momentum.core.database.entity.ReadModelEntity
import kotlinx.coroutines.flow.Flow

/** The cached server read models (Phase 8B). */
@Dao
interface ReadModelDao {
    @Query("SELECT * FROM read_models WHERE `key` = :key")
    fun observe(key: String): Flow<ReadModelEntity?>

    @Query("SELECT * FROM read_models WHERE `key` = :key")
    suspend fun get(key: String): ReadModelEntity?

    @Query("SELECT `key` FROM read_models WHERE `key` LIKE :prefix || '%'")
    suspend fun keysStartingWith(prefix: String): List<String>

    @Upsert
    suspend fun upsert(model: ReadModelEntity)

    /** A 304: the body is still right; only the time it was confirmed changes. */
    @Query("UPDATE read_models SET fetchedAtMillis = :at WHERE `key` = :key")
    suspend fun touch(key: String, at: Long)
}
