package com.example.momentum.domain.model

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val unlockedAt: Long?,
    val sortOrder: Int,
)
