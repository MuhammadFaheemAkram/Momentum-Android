package com.example.momentum.domain.usecase.routine

import com.example.momentum.domain.model.Routine
import com.example.momentum.domain.model.RoutineItem
import com.example.momentum.domain.repository.RoutineRepository
import javax.inject.Inject

class MoveRoutineItemUseCase @Inject constructor(
    private val routineRepository: RoutineRepository,
) {
    suspend operator fun invoke(
        routine: Routine,
        itemId: String,
        direction: MoveDirection,
    ) {
        routineRepository.upsertRoutine(
            routine.copy(items = reorder(routine.items, itemId, direction)),
        )
    }

    fun reorder(
        items: List<RoutineItem>,
        itemId: String,
        direction: MoveDirection,
    ): List<RoutineItem> {
        val currentIndex = items.indexOfFirst { it.id == itemId }
        if (currentIndex == -1) return items

        val targetIndex = when (direction) {
            MoveDirection.UP -> currentIndex - 1
            MoveDirection.DOWN -> currentIndex + 1
        }
        if (targetIndex !in items.indices) return items

        val mutable = items.toMutableList()
        val moved = mutable.removeAt(currentIndex)
        mutable.add(targetIndex, moved)
        return mutable.mapIndexed { index, item -> item.copy(sortOrder = index) }
    }
}

enum class MoveDirection {
    UP,
    DOWN,
}
