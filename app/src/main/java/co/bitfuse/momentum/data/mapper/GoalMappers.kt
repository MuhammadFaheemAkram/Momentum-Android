package co.bitfuse.momentum.data.mapper

import co.bitfuse.momentum.core.database.entity.GoalEntity
import co.bitfuse.momentum.data.goal.GoalDto
import co.bitfuse.momentum.domain.model.Goal
import co.bitfuse.momentum.domain.model.GoalPeriod

fun GoalDto.toEntity(now: Long): GoalEntity =
    GoalEntity(
        id = id,
        title = title,
        description = description,
        period = period,
        targetCount = targetCount,
        currentCount = currentCount,
        dueDateEpochDay = dueDateEpochDay,
        completed = completed,
        isArchived = false,
        createdAt = now,
        updatedAt = now,
    )

fun GoalEntity.toDomain(): Goal =
    Goal(
        id = id,
        title = title,
        description = description,
        period = GoalPeriod.fromKey(period),
        targetCount = targetCount,
        currentCount = currentCount,
        dueDateEpochDay = dueDateEpochDay,
        completed = completed,
    )

fun Goal.toEntity(now: Long): GoalEntity =
    GoalEntity(
        id = id,
        title = title,
        description = description,
        period = period.name,
        targetCount = targetCount,
        currentCount = currentCount,
        dueDateEpochDay = dueDateEpochDay,
        completed = completed,
        isArchived = false,
        createdAt = now,
        updatedAt = now,
    )
