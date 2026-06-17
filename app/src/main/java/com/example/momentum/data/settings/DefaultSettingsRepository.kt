package com.example.momentum.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.example.momentum.core.datastore.SettingsPreferences
import com.example.momentum.domain.model.UserSettings
import com.example.momentum.domain.repository.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class DefaultSettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {
    override fun observeSettings(): Flow<UserSettings> =
        dataStore.data
            .catch { throwable ->
                if (throwable is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw throwable
                }
            }
            .map { preferences ->
                UserSettings(
                    darkModeEnabled = preferences[SettingsPreferences.DarkModeEnabled] ?: false,
                    dynamicColorEnabled = preferences[SettingsPreferences.DynamicColorEnabled] ?: true,
                    notificationsEnabled = preferences[SettingsPreferences.NotificationsEnabled] ?: true,
                    defaultReminderMinutes = preferences[SettingsPreferences.DefaultReminderMinutes] ?: 20 * 60,
                    firstLaunchComplete = preferences[SettingsPreferences.FirstLaunchComplete] ?: false,
                )
            }

    override suspend fun updateDarkMode(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SettingsPreferences.DarkModeEnabled] = enabled
        }
    }

    override suspend fun updateDynamicColor(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SettingsPreferences.DynamicColorEnabled] = enabled
        }
    }

    override suspend fun updateNotifications(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SettingsPreferences.NotificationsEnabled] = enabled
        }
    }

    override suspend fun updateDefaultReminderMinutes(minutes: Int) {
        dataStore.edit { preferences ->
            preferences[SettingsPreferences.DefaultReminderMinutes] = minutes.coerceIn(0, 23 * 60 + 59)
        }
    }

    override suspend fun markFirstLaunchComplete() {
        dataStore.edit { preferences ->
            preferences[SettingsPreferences.FirstLaunchComplete] = true
        }
    }
}
