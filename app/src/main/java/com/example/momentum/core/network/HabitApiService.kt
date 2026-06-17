package com.example.momentum.core.network

import com.example.momentum.data.achievement.AchievementDto
import com.example.momentum.data.goal.GoalDto
import com.example.momentum.data.habit.HabitDto
import com.example.momentum.data.reminder.ReminderDto
import com.example.momentum.data.routine.RoutineDto

interface HabitApiService {
    suspend fun syncHabits(): List<HabitDto>
    suspend fun syncGoals(): List<GoalDto>
    suspend fun syncAchievements(): List<AchievementDto>
    suspend fun syncRoutines(): List<RoutineDto>
    suspend fun syncReminders(): List<ReminderDto>
}
