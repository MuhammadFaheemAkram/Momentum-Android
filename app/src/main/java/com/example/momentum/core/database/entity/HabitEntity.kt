package com.example.momentum.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habits",
    indices = [
        Index(value = ["category"]),
        Index(value = ["isArchived"]),
    ],
)
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val frequencyType: String,
    val customDaysCsv: String,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate: Float,
    val reminderEnabled: Boolean,
    val reminderTimeMinutes: Int?,
    val startDateEpochDay: Long,
    val goalCount: Int,
    val colorHex: String,
    val iconName: String,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)
