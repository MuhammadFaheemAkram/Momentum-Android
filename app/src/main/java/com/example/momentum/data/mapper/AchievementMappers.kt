package com.example.momentum.data.mapper

import com.example.momentum.core.database.entity.AchievementEntity
import com.example.momentum.data.achievement.AchievementDto
import com.example.momentum.domain.model.Achievement

fun AchievementDto.toEntity(): AchievementEntity =
    AchievementEntity(
        id = id,
        title = title,
        description = description,
        unlocked = unlocked,
        unlockedAt = unlockedAt,
        sortOrder = sortOrder,
    )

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
