package com.example.momentum.domain.usecase.streak

import javax.inject.Inject

class CalculateLongestStreakUseCase @Inject constructor() {
    operator fun invoke(completedDates: Set<Long>): Int {
        if (completedDates.isEmpty()) return 0
        val sortedDates = completedDates.sorted()
        var current = 1
        var longest = 1
        for (index in 1 until sortedDates.size) {
            current = if (sortedDates[index] == sortedDates[index - 1] + 1) {
                current + 1
            } else {
                1
            }
            longest = maxOf(longest, current)
        }
        return longest
    }
}
