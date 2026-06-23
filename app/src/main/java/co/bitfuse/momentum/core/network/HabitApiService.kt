package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.data.achievement.AchievementDto
import co.bitfuse.momentum.data.goal.GoalDto
import co.bitfuse.momentum.data.habit.HabitDto
import co.bitfuse.momentum.data.reminder.ReminderDto
import co.bitfuse.momentum.data.routine.RoutineDto

interface HabitApiService {
    suspend fun syncHabits(): List<HabitDto>
    suspend fun syncGoals(): List<GoalDto>
    suspend fun syncAchievements(): List<AchievementDto>
    suspend fun syncRoutines(): List<RoutineDto>
    suspend fun syncReminders(): List<ReminderDto>
}
