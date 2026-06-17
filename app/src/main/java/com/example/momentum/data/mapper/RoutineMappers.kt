package com.example.momentum.data.mapper

import com.example.momentum.core.database.entity.RoutineEntity
import com.example.momentum.core.database.entity.RoutineItemEntity
import com.example.momentum.core.database.relation.RoutineWithItems
import com.example.momentum.data.routine.RoutineDto
import com.example.momentum.domain.model.Routine
import com.example.momentum.domain.model.RoutineItem
import com.example.momentum.domain.model.RoutinePeriod

fun RoutineDto.toEntity(now: Long): RoutineEntity =
    RoutineEntity(
        id = id,
        title = title,
        description = description,
        period = period,
        createdAt = now,
        updatedAt = now,
    )

fun RoutineDto.toItemEntities(): List<RoutineItemEntity> =
    items.map { item ->
        RoutineItemEntity(
            id = item.id,
            routineId = id,
            title = item.title,
            sortOrder = item.sortOrder,
            linkedHabitId = item.linkedHabitId,
            isCompleted = false,
        )
    }

fun RoutineWithItems.toDomain(): Routine =
    Routine(
        id = routine.id,
        title = routine.title,
        description = routine.description,
        period = RoutinePeriod.fromKey(routine.period),
        items = items
            .sortedBy { it.sortOrder }
            .map { it.toDomain() },
    )

fun Routine.toEntity(now: Long): RoutineEntity =
    RoutineEntity(
        id = id,
        title = title,
        description = description,
        period = period.name,
        createdAt = now,
        updatedAt = now,
    )

fun Routine.toItemEntities(): List<RoutineItemEntity> =
    items.map { item ->
        RoutineItemEntity(
            id = item.id,
            routineId = id,
            title = item.title,
            sortOrder = item.sortOrder,
            linkedHabitId = item.linkedHabitId,
            isCompleted = item.isCompleted,
        )
    }

private fun RoutineItemEntity.toDomain(): RoutineItem =
    RoutineItem(
        id = id,
        routineId = routineId,
        title = title,
        sortOrder = sortOrder,
        linkedHabitId = linkedHabitId,
        isCompleted = isCompleted,
    )
