package com.example.momentum.domain.repository

import com.example.momentum.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeSettings(): Flow<UserSettings>
    suspend fun updateDarkMode(enabled: Boolean)
    suspend fun updateDynamicColor(enabled: Boolean)
    suspend fun updateNotifications(enabled: Boolean)
    suspend fun updateDefaultReminderMinutes(minutes: Int)
    suspend fun markFirstLaunchComplete()
}
