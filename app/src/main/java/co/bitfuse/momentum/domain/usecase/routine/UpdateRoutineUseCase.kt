package co.bitfuse.momentum.domain.usecase.routine

import co.bitfuse.momentum.domain.model.Routine
import co.bitfuse.momentum.domain.model.RoutineItem
import co.bitfuse.momentum.domain.repository.RoutineRepository
import javax.inject.Inject

class UpdateRoutineUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend operator fun invoke(
        existing: Routine,
        input: RoutineFormInput,
    ): Result<String> {
        val validation = validate(input)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.firstError()))
        }

        val itemTitles = input.items
            .map(String::trim)
            .filter(String::isNotBlank)
        val items = itemTitles.mapIndexed { index, title ->
            val existingItem = existing.items.getOrNull(index)
            RoutineItem(
                id = existingItem?.id ?: java.util.UUID.randomUUID().toString(),
                routineId = existing.id,
                title = title,
                sortOrder = index,
                linkedHabitId = existingItem?.linkedHabitId,
                isCompleted = existingItem?.isCompleted ?: false,
            )
        }

        routineRepository.upsertRoutine(
            existing.copy(
                title = input.title.trim(),
                description = input.description.trim(),
                period = input.period,
                items = items,
            ),
        )
        return Result.success(existing.id)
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
