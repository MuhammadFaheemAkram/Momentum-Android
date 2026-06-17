package com.example.momentum.domain.usecase.routine

import com.example.momentum.domain.model.Routine
import com.example.momentum.domain.model.RoutineItem
import com.example.momentum.domain.repository.RoutineRepository
import java.util.UUID
import javax.inject.Inject

class CreateRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend operator fun invoke(input: RoutineFormInput): Result<String> {
        val validation = validate(input)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.firstError()))
        }

        val id = "routine_${UUID.randomUUID()}"
        routineRepository.upsertRoutine(
            Routine(
                id = id,
                title = input.title.trim(),
                description = input.description.trim(),
                period = input.period,
                items = input.items
                    .map(String::trim)
                    .filter(String::isNotBlank)
                    .mapIndexed { index, title ->
                        RoutineItem(
                            id = "${id}_item_$index",
                            routineId = id,
                            title = title,
                            sortOrder = index,
                            linkedHabitId = null,
                            isCompleted = false,
                        )
                    },
            ),
        )
        return Result.success(id)
    }

    fun validate(input: RoutineFormInput): RoutineValidationResult =
        RoutineValidationResult(
            titleError = when {
                input.title.trim().isBlank() -> "Title is required."
                input.title.trim().length > 56 -> "Keep routine titles under 56 characters."
                else -> null
            },
            itemsError = if (input.items.none { it.trim().isNotBlank() }) {
                "Add at least one routine item."
            } else {
                null
            },
        )

    private fun RoutineValidationResult.firstError(): String =
        titleError ?: itemsError ?: "Invalid routine."
}
