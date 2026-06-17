package com.example.momentum.domain.model

data class UserSettings(
    val darkModeEnabled: Boolean = false,
    val dynamicColorEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val defaultReminderMinutes: Int = 20 * 60,
    val firstLaunchComplete: Boolean = false,
)
