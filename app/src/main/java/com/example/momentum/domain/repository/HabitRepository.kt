package com.example.momentum.domain.repository

import com.example.momentum.domain.model.Habit
import kotlinx.coroutines.flow.Flow

interface HabitRepository {
    fun observeHabits(includeArchived: Boolean = false): Flow<List<Habit>>
    fun observeHabit(id: String): Flow<Habit?>
    suspend fun upsertHabit(habit: Habit)
    suspend fun archiveHabit(id: String)
    suspend fun restoreHabit(id: String)
    suspend fun deleteHabit(id: String)
    suspend fun syncHabits()
}
