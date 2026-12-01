package co.bitfuse.momentum.domain.usecase.goal

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.domain.model.Goal
import co.bitfuse.momentum.domain.model.GoalPeriod
import co.bitfuse.momentum.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalUseCaseTest {
    @Test
    fun createGoalRejectsInvalidTarget() {
        val useCase = CreateGoalUseCase(FakeGoalRepository(), FixedGoalClock)

        val result = useCase.validate(validGoalInput().copy(targetCount = 0))

        assertFalse(result.isValid)
        assertEquals("Target must be at least 1.", result.targetCountError)
    }

    @Test
    fun createGoalSavesGoalWithDueDate() = runBlocking {
        val repository = FakeGoalRepository()
        val useCase = CreateGoalUseCase(repository, FixedGoalClock)

        val result = useCase(validGoalInput())

        assertTrue(result.isSuccess)
        assertEquals(1, repository.goals.value.size)
        assertEquals(107L, repository.goals.value.single().dueDateEpochDay)
    }

    @Test
    fun updateGoalProgressClampsToTarget() = runBlocking {
        val repository = FakeGoalRepository()
        val useCase = UpdateGoalProgressUseCase(repository)

        useCase(goalId = "goal_1", currentCount = 14, targetCount = 10)

        assertEquals(10, repository.lastProgress)
    }

    private fun validGoalInput(): GoalFormInput =
        GoalFormInput(
            title = "Complete 20 habits",
            description = "Build weekly consistency.",
            period = GoalPeriod.WEEKLY,
            targetCount = 20,
        )
}

private object FixedGoalClock : AppClock {
    override fun currentTimeMillis(): Long = 100L * 86_400_000L
    // Phase 8A: "today" now depends on the zone; pin it so the test doesn't depend on the Mac's.
    override fun zone(): java.time.ZoneId = java.time.ZoneOffset.UTC
}

private class FakeGoalRepository : GoalRepository {
    val goals = MutableStateFlow<List<Goal>>(emptyList())
    var lastProgress: Int? = null

    override fun observeGoals(): Flow<List<Goal>> = goals

    override suspend fun upsertGoal(goal: Goal) {
        goals.value = goals.value.filterNot { it.id == goal.id } + goal
    }

    override suspend fun updateGoalProgress(
        id: String,
        currentCount: Int,
    ) {
        lastProgress = currentCount
    }

    override suspend fun deleteGoal(id: String) = Unit

}
