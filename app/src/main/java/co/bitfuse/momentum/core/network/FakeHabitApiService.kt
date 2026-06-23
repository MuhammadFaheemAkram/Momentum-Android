package co.bitfuse.momentum.core.network

import co.bitfuse.momentum.data.achievement.AchievementDto
import co.bitfuse.momentum.data.goal.GoalDto
import co.bitfuse.momentum.data.habit.HabitDto
import co.bitfuse.momentum.data.reminder.ReminderDto
import co.bitfuse.momentum.data.routine.RoutineDto
import javax.inject.Inject
import kotlinx.coroutines.delay

class FakeHabitApiService @Inject constructor() : HabitApiService {
    private val simulateErrors = false

    override suspend fun syncHabits(): List<HabitDto> = respondWith(DemoNetworkData.habits)

    override suspend fun syncGoals(): List<GoalDto> = respondWith(DemoNetworkData.goals)

    override suspend fun syncAchievements(): List<AchievementDto> =
        respondWith(DemoNetworkData.achievements)

    override suspend fun syncRoutines(): List<RoutineDto> = respondWith(DemoNetworkData.routines)

    override suspend fun syncReminders(): List<ReminderDto> = respondWith(DemoNetworkData.reminders)

    private suspend fun <T> respondWith(value: T): T {
        delay(350)
        check(!simulateErrors) { "Simulated Momentum API failure" }
        return value
    }
}
