package com.example.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "routine_items",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["routineId"]),
        Index(value = ["linkedHabitId"]),
    ],
)
data class RoutineItemEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val title: String,
    val sortOrder: Int,
    val linkedHabitId: String?,
    val isCompleted: Boolean,
)
