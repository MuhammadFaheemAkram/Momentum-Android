package co.bitfuse.momentum.data.mapper

import co.bitfuse.momentum.core.database.entity.AchievementEntity
import co.bitfuse.momentum.domain.model.Achievement

fun AchievementEntity.toDomain(): Achievement =
    Achievement(
        id = id,
        title = title,
        description = description,
        unlocked = unlocked,
        unlockedAt = unlockedAt,
        sortOrder = sortOrder,
    )

fun Achievement.toEntity(): AchievementEntity =
    AchievementEntity(
        id = id,
        title = title,
        description = description,
        unlocked = unlocked,
        unlockedAt = unlockedAt,
        sortOrder = sortOrder,
    )
