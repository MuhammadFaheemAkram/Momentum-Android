package co.bitfuse.momentum.domain.usecase.habit

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitCategory
import co.bitfuse.momentum.domain.model.HabitFrequency
import co.bitfuse.momentum.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateHabitUseCaseTest {
    private val repository = FakeHabitRepository()
    private val useCase = CreateHabitUseCase(
        habitRepository = repository,
        clock = FixedClock,
    )

    @Test
    fun validateRejectsBlankTitle() {
        val result = useCase.validate(validInput().copy(title = "   "))

        assertFalse(result.isValid)
        assertEquals("Title is required.", result.titleError)
    }

    @Test
    fun validateRejectsEmptyCustomDays() {
        val result = useCase.validate(
            validInput().copy(frequency = HabitFrequency.CustomDays(emptySet())),
        )

        assertFalse(result.isValid)
        assertEquals("Choose at least one custom day.", result.frequencyError)
    }

    @Test
    fun invokeSavesValidatedHabit() = runBlocking {
        val result = useCase(validInput())

        assertTrue(result.isSuccess)
        assertEquals(1, repository.savedHabits.size)
        assertEquals("Read 20 pages", repository.savedHabits.single().title)
        assertEquals(42L, repository.savedHabits.single().startDateEpochDay)
    }

    private fun validInput(): HabitFormInput =
        HabitFormInput(
            title = "Read 20 pages",
            description = "Wind down with a book.",
            category = HabitCategory.READING,
            frequency = HabitFrequency.Daily,
            reminderEnabled = true,
            reminderTimeMinutes = 20 * 60,
            goalCount = 1,
            colorHex = "#FFB84D",
            iconName = "menu_book",
        )
}

private object FixedClock : AppClock {
    override fun currentTimeMillis(): Long = 42L * 86_400_000L
    // Phase 8A: "today" now depends on the zone; pin it so the test doesn't depend on the Mac's.
    override fun zone(): java.time.ZoneId = java.time.ZoneOffset.UTC
}

private class FakeHabitRepository : HabitRepository {
    override fun observeCalendar(habitId: String): Flow<co.bitfuse.momentum.domain.model.HabitCalendar?> = MutableStateFlow(null)

    override suspend fun refreshCalendar(habitId: String) = false

    private val habits = MutableStateFlow<List<Habit>>(emptyList())
    val savedHabits: List<Habit>
        get() = habits.value

    override fun observeHabits(includeArchived: Boolean): Flow<List<Habit>> = habits

    override fun observeHabit(id: String): Flow<Habit?> =
        habits.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun upsertHabit(habit: Habit) {
        habits.value = habits.value.filterNot { it.id == habit.id } + habit
    }

    override suspend fun archiveHabit(id: String) = Unit

    override suspend fun restoreHabit(id: String) = Unit

    override suspend fun deleteHabit(id: String) {
        habits.value = habits.value.filterNot { it.id == id }
    }

}
