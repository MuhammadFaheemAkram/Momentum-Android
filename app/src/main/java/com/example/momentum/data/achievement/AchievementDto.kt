package com.example.momentum.data.achievement

data class AchievementDto(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val unlockedAt: Long?,
    val sortOrder: Int,
)
