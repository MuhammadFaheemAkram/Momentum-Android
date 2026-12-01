package co.bitfuse.momentum.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import co.bitfuse.momentum.core.database.entity.AccountSettingsEntity
import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.core.database.entity.GoalProgressEntity
import kotlinx.coroutines.flow.Flow

/** Goals, their per-window progress, and the account settings row (Room v2, Phase 8A). */
@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY title ASC")
    fun observeGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goal_progress")
    fun observeProgress(): Flow<List<GoalProgressEntity>>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getGoal(id: String): GoalEntity?

    @Query("SELECT * FROM goal_progress WHERE goalId = :goalId AND periodStart = :periodStart LIMIT 1")
    suspend fun getProgress(goalId: String, periodStart: String): GoalProgressEntity?

    @Upsert
    suspend fun upsertGoal(goal: GoalEntity)

    @Upsert
    suspend fun upsertProgress(progress: GoalProgressEntity)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("DELETE FROM goal_progress WHERE goalId = :goalId AND periodStart = :periodStart")
    suspend fun deleteProgress(goalId: String, periodStart: String)

    // ------------------------------------------------- account settings (server's)

    @Query("SELECT * FROM account_settings WHERE id = 1")
    fun observeAccountSettings(): Flow<AccountSettingsEntity?>

    @Upsert
    suspend fun upsertAccountSettings(settings: AccountSettingsEntity)
}
