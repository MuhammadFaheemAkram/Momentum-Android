package com.example.momentum.domain.model

data class AnalyticsReport(
    val completionRate: Float,
    val consistencyScore: Float,
    val currentStreak: Int,
    val monthlyCompletions: Int,
    val mostSuccessfulHabitTitle: String?,
    val weeklyProgress: List<WeeklyProgress>,
    val unlockedAchievements: Int,
    val totalAchievements: Int,
)

data class WeeklyProgress(
    val label: String,
    val completionCount: Int,
    val scheduledCount: Int,
    val completionRate: Float,
)
