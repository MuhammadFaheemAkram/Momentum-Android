package com.example.momentum.domain.repository

import com.example.momentum.domain.model.Reminder
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun observeReminders(enabledOnly: Boolean = false): Flow<List<Reminder>>
    suspend fun upsertReminder(reminder: Reminder)
    suspend fun setReminderEnabled(id: String, enabled: Boolean)
    suspend fun deleteReminder(id: String)
    suspend fun syncReminders()
}
