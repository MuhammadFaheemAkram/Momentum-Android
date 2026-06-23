package co.bitfuse.momentum.core.database.relation

import androidx.room.Embedded
import androidx.room.Relation
import co.bitfuse.momentum.core.database.entity.RoutineEntity
import co.bitfuse.momentum.core.database.entity.RoutineItemEntity

data class RoutineWithItems(
    @Embedded val routine: RoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routineId",
    )
    val items: List<RoutineItemEntity>,
)
