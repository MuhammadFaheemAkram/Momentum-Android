package com.example.momentum.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.momentum.core.worker.ReminderScheduler
import com.example.momentum.domain.model.UserSettings
import com.example.momentum.domain.usecase.notification.CancelPlatformWorkUseCase
import com.example.momentum.domain.usecase.notification.ScheduleEnabledRemindersUseCase
import com.example.momentum.domain.usecase.notification.SchedulePlatformWorkUseCase
import com.example.momentum.domain.usecase.settings.ObserveSettingsUseCase
import com.example.momentum.domain.usecase.settings.UpdateDynamicColorUseCase
import com.example.momentum.domain.usecase.settings.UpdateNotificationUseCase
import com.example.momentum.domain.usecase.settings.UpdateReminderPreferenceUseCase
import com.example.momentum.domain.usecase.settings.UpdateThemeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val settings: UserSettings = UserSettings(),
    val backupStatus: String = "Idle",
    val errorMessage: String? = null,
) {
    val reminderTimeLabel: String
        get() = "%02d:%02d".format(
            settings.defaultReminderMinutes / 60,
            settings.defaultReminderMinutes % 60,
        )
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val updateTheme: UpdateThemeUseCase,
    private val updateDynamicColor: UpdateDynamicColorUseCase,
    private val updateNotification: UpdateNotificationUseCase,
    private val updateReminderPreference: UpdateReminderPreferenceUseCase,
    private val scheduleEnabledReminders: ScheduleEnabledRemindersUseCase,
    private val schedulePlatformWork: SchedulePlatformWorkUseCase,
    private val cancelPlatformWork: CancelPlatformWorkUseCase,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    private val controls = MutableStateFlow(SettingsControls())

    val uiState = combine(
        observeSettings(),
        controls,
    ) { settings, controls ->
        SettingsUiState(
            isLoading = false,
            settings = settings,
            backupStatus = controls.backupStatus,
            errorMessage = controls.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { updateTheme(enabled) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { updateDynamicColor(enabled) }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch {
            updateNotification(enabled)
            if (enabled) {
                schedulePlatformWork()
                scheduleEnabledReminders()
            } else {
                cancelPlatformWork()
            }
        }
    }

    fun shiftReminder(minutes: Int) {
        viewModelScope.launch {
            val next = uiState.value.settings.defaultReminderMinutes + minutes
            updateReminderPreference(next)
        }
    }

    fun runBackupSimulation() {
        viewModelScope.launch {
            controls.update { it.copy(backupStatus = "Scheduled") }
            reminderScheduler.scheduleFakeCloudSync()
        }
    }
}

private data class SettingsControls(
    val backupStatus: String = "Idle",
    val errorMessage: String? = null,
)
