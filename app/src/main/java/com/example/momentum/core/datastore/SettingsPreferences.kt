package com.example.momentum.core.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey

object SettingsPreferences {
    const val DATASTORE_NAME = "momentum_settings.preferences_pb"

    val DarkModeEnabled = booleanPreferencesKey("dark_mode_enabled")
    val DynamicColorEnabled = booleanPreferencesKey("dynamic_color_enabled")
    val NotificationsEnabled = booleanPreferencesKey("notifications_enabled")
    val DefaultReminderMinutes = intPreferencesKey("default_reminder_minutes")
    val FirstLaunchComplete = booleanPreferencesKey("first_launch_complete")
}
