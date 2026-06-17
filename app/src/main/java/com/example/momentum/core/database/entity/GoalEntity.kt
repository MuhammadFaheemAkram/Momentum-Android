package com.example.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "goals",
    indices = [
        Index(value = ["period"]),
        Index(value = ["completed"]),
    ],
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val period: String,
    val targetCount: Int,
    val currentCount: Int,
    val dueDateEpochDay: Long?,
    val completed: Boolean,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)
