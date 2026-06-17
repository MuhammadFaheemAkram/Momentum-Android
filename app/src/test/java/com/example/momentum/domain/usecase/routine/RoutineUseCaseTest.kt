package com.example.momentum.domain.usecase.routine

import com.example.momentum.domain.model.Routine
import com.example.momentum.domain.model.RoutineItem
import com.example.momentum.domain.model.RoutinePeriod
import com.example.momentum.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineUseCaseTest {
    @Test
    fun createRoutineRejectsEmptyItems() {
        val useCase = CreateRoutineUseCase(FakeRoutineRepository())

        val result = useCase.validate(validRoutineInput().copy(items = listOf("", " ")))

        assertFalse(result.isValid)
        assertEquals("Add at least one routine item.", result.itemsError)
    }

    @Test
    fun moveRoutineItemMovesItemUpAndReassignsSortOrder() {
        val useCase = MoveRoutineItemUseCase(FakeRoutineRepository())

        val result = useCase.reorder(sampleRoutine.items, itemId = "item_3", direction = MoveDirection.UP)

        assertEquals(listOf("item_1", "item_3", "item_2"), result.map { it.id })
        assertEquals(listOf(0, 1, 2), result.map { it.sortOrder })
    }

    @Test
    fun toggleRoutineItemUpdatesCompletionState() = runBlocking {
        val repository = FakeRoutineRepository()
        val useCase = ToggleRoutineItemUseCase(repository)

        useCase(sampleRoutine, "item_2")

        assertTrue(repository.savedRoutine!!.items.first { it.id == "item_2" }.isCompleted)
    }

    private fun validRoutineInput(): RoutineFormInput =
        RoutineFormInput(
            title = "Morning routine",
            description = "Start deliberately.",
            period = RoutinePeriod.MORNING,
            items = listOf("Wake up", "Stretch"),
        )
}

private val sampleRoutine = Routine(
    id = "routine_1",
    title = "Morning routine",
    description = "Start deliberately.",
    period = RoutinePeriod.MORNING,
    items = listOf(
        RoutineItem("item_1", "routine_1", "Wake up", 0, null, false),
        RoutineItem("item_2", "routine_1", "Stretch", 1, null, false),
        RoutineItem("item_3", "routine_1", "Plan", 2, null, false),
    ),
)

private class FakeRoutineRepository : RoutineRepository {
    private val routines = MutableStateFlow<List<Routine>>(emptyList())
    var savedRoutine: Routine? = null

    override fun observeRoutines(): Flow<List<Routine>> = routines

    override suspend fun upsertRoutine(routine: Routine) {
        savedRoutine = routine
        routines.value = routines.value.filterNot { it.id == routine.id } + routine
    }

    override suspend fun deleteRoutine(id: String) = Unit

    override suspend fun syncRoutines() = Unit
}
