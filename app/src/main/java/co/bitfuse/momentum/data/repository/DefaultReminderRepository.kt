package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.core.common.IoDispatcher
import co.bitfuse.momentum.core.database.dao.ReminderDao
import co.bitfuse.momentum.core.network.HabitApiService
import co.bitfuse.momentum.data.mapper.toDomain
import co.bitfuse.momentum.data.mapper.toEntity
import co.bitfuse.momentum.domain.model.Reminder
import co.bitfuse.momentum.domain.repository.ReminderRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DefaultReminderRepository @Inject constructor(
    private val reminderDao: ReminderDao,
    private val apiService: HabitApiService,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReminderRepository {
    override fun observeReminders(enabledOnly: Boolean): Flow<List<Reminder>> {
        val source = if (enabledOnly) {
            reminderDao.observeEnabledReminders()
        } else {
            reminderDao.observeReminders()
        }
        return source.map { reminders -> reminders.map { it.toDomain() } }
    }

    override suspend fun upsertReminder(reminder: Reminder) {
        withContext(ioDispatcher) {
            reminderDao.upsertReminder(reminder.toEntity())
        }
    }

    override suspend fun setReminderEnabled(
        id: String,
        enabled: Boolean,
    ) {
        withContext(ioDispatcher) {
            reminderDao.setReminderEnabled(id, enabled)
        }
    }

    override suspend fun deleteReminder(id: String) {
        withContext(ioDispatcher) {
            reminderDao.deleteReminder(id)
        }
    }

    override suspend fun syncReminders() {
        withContext(ioDispatcher) {
            reminderDao.upsertReminders(apiService.syncReminders().map { it.toEntity() })
        }
    }
}
