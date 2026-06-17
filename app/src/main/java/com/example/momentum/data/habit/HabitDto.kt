package com.example.momentum.data.habit

data class HabitDto(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val frequencyType: String,
    val customDays: List<Int>,
    val currentStreak: Int,
    val longestStreak: Int,
    val completionRate: Float,
    val reminderEnabled: Boolean,
    val reminderTimeMinutes: Int?,
    val startDateEpochDay: Long,
    val goalCount: Int,
    val colorHex: String,
    val iconName: String,
)
