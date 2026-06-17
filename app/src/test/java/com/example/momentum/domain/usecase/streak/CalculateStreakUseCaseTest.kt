package com.example.momentum.domain.usecase.streak

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculateStreakUseCaseTest {
    private val currentStreak = CalculateCurrentStreakUseCase()
    private val longestStreak = CalculateLongestStreakUseCase()

    @Test
    fun currentStreakCountsBackwardFromToday() {
        val completions = setOf(97L, 98L, 99L, 100L, 90L)

        val result = currentStreak(completions, todayEpochDay = 100L)

        assertEquals(4, result)
    }

    @Test
    fun currentStreakStopsWhenTodayIsMissing() {
        val completions = setOf(97L, 98L, 99L)

        val result = currentStreak(completions, todayEpochDay = 100L)

        assertEquals(0, result)
    }

    @Test
    fun longestStreakReturnsLargestContiguousRun() {
        val completions = setOf(2L, 3L, 10L, 11L, 12L, 21L)

        val result = longestStreak(completions)

        assertEquals(3, result)
    }
}
