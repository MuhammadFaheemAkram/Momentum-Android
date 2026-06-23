package co.bitfuse.momentum.data.repository

import co.bitfuse.momentum.domain.repository.AchievementRepository
import co.bitfuse.momentum.domain.repository.GoalRepository
import co.bitfuse.momentum.domain.repository.HabitRepository
import co.bitfuse.momentum.domain.repository.ReminderRepository
import co.bitfuse.momentum.domain.repository.RoutineRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class DemoDataSeeder @Inject constructor(
    private val habitRepository: HabitRepository,
    private val goalRepository: GoalRepository,
    private val achievementRepository: AchievementRepository,
    private val routineRepository: RoutineRepository,
    private val reminderRepository: ReminderRepository,
) {
    private val mutex = Mutex()
    private var seeded = false

    suspend fun seedAll() {
        mutex.withLock {
            if (seeded) return
            habitRepository.syncHabits()
            goalRepository.syncGoals()
            achievementRepository.syncAchievements()
            routineRepository.syncRoutines()
            reminderRepository.syncReminders()
            seeded = true
        }
    }
}
