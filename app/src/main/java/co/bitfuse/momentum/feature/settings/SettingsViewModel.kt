package co.bitfuse.momentum.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.bitfuse.momentum.domain.model.UserSettings
import co.bitfuse.momentum.domain.usecase.notification.CancelPlatformWorkUseCase
import co.bitfuse.momentum.domain.usecase.notification.ScheduleEnabledRemindersUseCase
import co.bitfuse.momentum.domain.usecase.notification.SchedulePlatformWorkUseCase
import co.bitfuse.momentum.domain.usecase.settings.ObserveSettingsUseCase
import co.bitfuse.momentum.domain.usecase.settings.UpdateDynamicColorUseCase
import co.bitfuse.momentum.domain.usecase.settings.UpdateNotificationUseCase
import co.bitfuse.momentum.domain.usecase.settings.UpdateReminderPreferenceUseCase
import co.bitfuse.momentum.domain.usecase.settings.UpdateThemeUseCase
import co.bitfuse.momentum.domain.repository.SyncStatus
import co.bitfuse.momentum.domain.usecase.auth.LogoutUseCase
import co.bitfuse.momentum.domain.usecase.sync.ObserveSyncStatusUseCase
import co.bitfuse.momentum.domain.usecase.sync.SyncNowUseCase
import co.bitfuse.momentum.domain.model.AccountSettings
import co.bitfuse.momentum.domain.repository.AccountSettingsRepository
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
    /** Phase 8B: the SERVER's account settings (synced); null until the first download. */
    val account: AccountSettings? = null,
    /** Phase 8A: the outbox and the last sync (replaces the "backup simulation"). */
    val sync: SyncStatus = SyncStatus(pendingChanges = 0, lastSyncedAtMillis = null, lastError = null),
    /** Phase 8A: logout with unsynced edits asks first. */
    val confirmLogout: Boolean = false,
    val isLoggingOut: Boolean = false,
    val errorMessage: String? = null,
) {
    val syncLabel: String
        get() = when {
            sync.pendingChanges == 1 -> "1 change waiting to sync"
            sync.pendingChanges > 1 -> "${sync.pendingChanges} changes waiting to sync"
            sync.lastSyncedAtMillis == null -> "Not synced yet"
            else -> "All changes synced. Last sync " +
                java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(sync.lastSyncedAtMillis))
        }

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
    observeSyncStatus: ObserveSyncStatusUseCase,
    private val accountSettings: AccountSettingsRepository,
    private val syncNowUseCase: SyncNowUseCase,
    private val logout: LogoutUseCase,
) : ViewModel() {
    private val controls = MutableStateFlow(SettingsControls())

    val uiState = combine(
        observeSettings(),
        observeSyncStatus(),
        accountSettings.observe(),
        controls,
    ) { settings, sync, account, controls ->
        SettingsUiState(
            isLoading = false,
            settings = settings,
            account = account,
            sync = sync,
            confirmLogout = controls.confirmLogout,
            isLoggingOut = controls.isLoggingOut,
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

    fun syncNow() = syncNowUseCase()

    // ---- Phase 8B: account settings, offline-first (a SETTINGS mutation each) ----

    fun setWeekStartsOnSunday(sunday: Boolean) = updateAccount { it.copy(weekStart = if (sunday) 7 else 1) }

    fun setServerNotifications(enabled: Boolean) = updateAccount { it.copy(notificationsEnabled = enabled) }

    fun setDailySummary(enabled: Boolean) = updateAccount { it.copy(dailySummaryEnabled = enabled) }

    /** The 21:00 summary, moved by [minutes] (wraps around midnight). */
    fun shiftDailySummary(minutes: Int) = updateAccount { current ->
        val (hours, mins) = current.dailySummaryTime.split(":").map { it.toInt() }
        val total = ((hours * 60 + mins + minutes) % MINUTES_PER_DAY + MINUTES_PER_DAY) % MINUTES_PER_DAY
        current.copy(dailySummaryTime = "%02d:%02d".format(total / 60, total % 60))
    }

    private fun updateAccount(change: (AccountSettings) -> AccountSettings) {
        viewModelScope.launch { accountSettings.update(change) }
    }

    private companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }

    /** Unsynced edits would be lost: ask first. Nothing pending: log out right away. */
    fun requestLogout() {
        if (uiState.value.sync.pendingChanges > 0) {
            controls.update { it.copy(confirmLogout = true) }
        } else {
            confirmLogout()
        }
    }

    fun dismissLogout() = controls.update { it.copy(confirmLogout = false) }

    /** The session gate swaps in the login screen when the tokens are cleared. */
    fun confirmLogout() {
        controls.update { it.copy(confirmLogout = false, isLoggingOut = true) }
        viewModelScope.launch { logout() }
    }
}

private data class SettingsControls(
    val confirmLogout: Boolean = false,
    val isLoggingOut: Boolean = false,
    val errorMessage: String? = null,
)
