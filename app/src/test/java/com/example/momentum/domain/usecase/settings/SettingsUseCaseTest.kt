package com.example.momentum.domain.usecase.settings

import com.example.momentum.domain.model.UserSettings
import com.example.momentum.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsUseCaseTest {
    @Test
    fun reminderPreferenceIsClampedToEndOfDay() = runBlocking {
        val repository = FakeSettingsRepository()
        val useCase = UpdateReminderPreferenceUseCase(repository)

        useCase(2_000)

        assertEquals(23 * 60 + 59, repository.settings.value.defaultReminderMinutes)
    }

    @Test
    fun notificationUseCasePersistsToggle() = runBlocking {
        val repository = FakeSettingsRepository()
        val useCase = UpdateNotificationUseCase(repository)

        useCase(false)

        assertEquals(false, repository.settings.value.notificationsEnabled)
    }
}

private class FakeSettingsRepository : SettingsRepository {
    val settings = MutableStateFlow(UserSettings())

    override fun observeSettings(): Flow<UserSettings> = settings

    override suspend fun updateDarkMode(enabled: Boolean) {
        settings.value = settings.value.copy(darkModeEnabled = enabled)
    }

    override suspend fun updateDynamicColor(enabled: Boolean) {
        settings.value = settings.value.copy(dynamicColorEnabled = enabled)
    }

    override suspend fun updateNotifications(enabled: Boolean) {
        settings.value = settings.value.copy(notificationsEnabled = enabled)
    }

    override suspend fun updateDefaultReminderMinutes(minutes: Int) {
        settings.value = settings.value.copy(defaultReminderMinutes = minutes)
    }

    override suspend fun markFirstLaunchComplete() {
        settings.value = settings.value.copy(firstLaunchComplete = true)
    }
}
