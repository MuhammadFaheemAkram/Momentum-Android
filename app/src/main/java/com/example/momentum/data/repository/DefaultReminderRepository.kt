package com.example.momentum.data.repository

import com.example.momentum.core.common.IoDispatcher
import com.example.momentum.core.database.dao.ReminderDao
import com.example.momentum.core.network.HabitApiService
import com.example.momentum.data.mapper.toDomain
import com.example.momentum.data.mapper.toEntity
import com.example.momentum.domain.model.Reminder
import com.example.momentum.domain.repository.ReminderRepository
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
