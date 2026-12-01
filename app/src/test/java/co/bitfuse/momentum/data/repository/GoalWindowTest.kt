package co.bitfuse.momentum.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** The phone and the API must agree on a goal's window (its periodStart is part of the row's key). */
class GoalWindowTest {
    private val thursday = LocalDate.of(2026, 12, 3)

    @Test
    fun theServersExamples() {
        // From the API's app/domain/periods.py docstring.
        assertEquals(thursday to thursday, DefaultGoalRepository.window("DAILY", thursday, weekStart = 1))
        assertEquals(LocalDate.of(2026, 11, 30) to LocalDate.of(2026, 12, 6), DefaultGoalRepository.window("WEEKLY", thursday, weekStart = 1))
        assertEquals(LocalDate.of(2026, 11, 29) to LocalDate.of(2026, 12, 5), DefaultGoalRepository.window("WEEKLY", thursday, weekStart = 7))
        assertEquals(LocalDate.of(2026, 12, 1) to LocalDate.of(2026, 12, 31), DefaultGoalRepository.window("MONTHLY", thursday, weekStart = 1))
    }

    @Test
    fun theWeekStartDayItselfStartsTheWindow() {
        val monday = LocalDate.of(2026, 11, 30)
        assertEquals(monday, DefaultGoalRepository.window("WEEKLY", monday, weekStart = 1).first)
    }
}
