package com.example.momentum.core.notification

interface MomentumNotificationService {
    fun createNotificationChannels()
    fun showHabitReminder(
        notificationId: Int,
        title: String,
        message: String,
    )

    fun showDailySummary(
        notificationId: Int,
        completionRate: Float,
        activeHabits: Int,
        currentStreak: Int,
    )

    fun showMissedHabit(
        notificationId: Int,
        title: String,
        message: String,
    )
}
