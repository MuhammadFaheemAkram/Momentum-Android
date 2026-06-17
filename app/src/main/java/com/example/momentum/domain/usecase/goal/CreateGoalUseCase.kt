package com.example.momentum.domain.usecase.goal

import com.example.momentum.core.common.AppClock
import com.example.momentum.domain.model.Goal
import com.example.momentum.domain.repository.GoalRepository
import java.util.UUID
import javax.inject.Inject

class CreateGoalUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(input: GoalFormInput): Result<String> {
        val validation = validate(input)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.firstError()))
        }

        val id = "goal_${UUID.randomUUID()}"
        goalRepository.upsertGoal(
            Goal(
                id = id,
                title = input.title.trim(),
                description = input.description.trim(),
                period = input.period,
                targetCount = input.targetCount,
                currentCount = 0,
                dueDateEpochDay = clock.todayEpochDay() + input.period.defaultDurationDays(),
                completed = false,
            ),
        )
        return Result.success(id)
    }

    fun validate(input: GoalFormInput): GoalValidationResult =
        GoalValidationResult(
            titleError = when {
                input.title.trim().isBlank() -> "Title is required."
                input.title.trim().length > 56 -> "Keep goal titles under 56 characters."
                else -> null
            },
            targetCountError = when {
                input.targetCount < 1 -> "Target must be at least 1."
                input.targetCount > 999 -> "Target must be 999 or less."
                else -> null
            },
        )

    private fun GoalValidationResult.firstError(): String =
        titleError ?: targetCountError ?: "Invalid goal."
}

private fun com.example.momentum.domain.model.GoalPeriod.defaultDurationDays(): Long =
    when (this) {
        com.example.momentum.domain.model.GoalPeriod.DAILY -> 1
        com.example.momentum.domain.model.GoalPeriod.WEEKLY -> 7
        com.example.momentum.domain.model.GoalPeriod.MONTHLY -> 30
    }
