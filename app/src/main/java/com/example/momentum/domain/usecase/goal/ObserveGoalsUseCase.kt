package com.example.momentum.domain.usecase.goal

import com.example.momentum.domain.model.Goal
import com.example.momentum.domain.repository.GoalRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveGoalsUseCase @Inject constructor(
    private val goalRepository: GoalRepository,
) {
    operator fun invoke(): Flow<List<Goal>> = goalRepository.observeGoals()
}
