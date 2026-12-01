package co.bitfuse.momentum.domain.usecase.habit

import co.bitfuse.momentum.core.common.AppClock
import co.bitfuse.momentum.domain.model.Habit
import co.bitfuse.momentum.domain.model.HabitFrequency
import co.bitfuse.momentum.domain.repository.HabitRepository
import java.util.UUID
import javax.inject.Inject

class CreateHabitUseCase @Inject constructor(
    private val habitRepository: HabitRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(input: HabitFormInput): Result<String> {
        val validation = validate(input)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.firstError()))
        }

        val id = UUID.randomUUID().toString() // Phase 8A: a plain UUID, made offline (the API needs UUIDs)
        habitRepository.upsertHabit(
            Habit(
                id = id,
                title = input.title.trim(),
                description = input.description.trim(),
                category = input.category,
                frequency = input.frequency,
                currentStreak = 0,
                longestStreak = 0,
                completionRate = 0f,
                reminderEnabled = input.reminderEnabled,
                reminderTimeMinutes = input.reminderTimeMinutes,
                startDateEpochDay = clock.todayEpochDay(),
                goalCount = input.goalCount,
                colorHex = input.colorHex,
                iconName = input.iconName,
                isArchived = false,
            ),
        )
        return Result.success(id)
    }

    fun validate(input: HabitFormInput): HabitValidationResult {
        val title = input.title.trim()
        return HabitValidationResult(
            titleError = when {
                title.isBlank() -> "Title is required."
                title.length > 48 -> "Keep habit titles under 48 characters."
                else -> null
            },
            frequencyError = when (val frequency = input.frequency) {
                is HabitFrequency.CustomDays -> if (frequency.daysOfWeek.isEmpty()) {
                    "Choose at least one custom day."
                } else {
                    null
                }

                else -> null
            },
            goalCountError = if (input.goalCount < 1) {
                "Goal count must be at least 1."
            } else {
                null
            },
        )
    }

    private fun HabitValidationResult.firstError(): String =
        titleError ?: frequencyError ?: goalCountError ?: "Invalid habit."
}
