package com.example.momentum.domain.usecase.habit

import com.example.momentum.domain.model.HabitCompletion
import com.example.momentum.domain.repository.CompletionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CompleteHabitUseCaseTest {
    @Test
    fun invokeDelegatesToCompletionRepository() = runBlocking {
        val repository = FakeCompletionRepository()
        val useCase = CompleteHabitUseCase(repository)

        useCase("habit_read")

        assertEquals("habit_read", repository.completedHabitId)
    }
}

private class FakeCompletionRepository : CompletionRepository {
    var completedHabitId: String? = null

    override fun observeCompletions(): Flow<List<HabitCompletion>> = emptyFlow()

    override fun observeCompletions(habitId: String): Flow<List<HabitCompletion>> = emptyFlow()

    override suspend fun completeHabit(
        habitId: String,
        dateEpochDay: Long?,
    ) {
        completedHabitId = habitId
    }

    override suspend fun skipHabit(
        habitId: String,
        dateEpochDay: Long?,
    ) = Unit
}
