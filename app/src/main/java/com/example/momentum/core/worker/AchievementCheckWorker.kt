package com.example.momentum.core.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.momentum.domain.repository.AchievementRepository
import com.example.momentum.domain.repository.CompletionRepository
import com.example.momentum.domain.usecase.achievement.EvaluateAchievementRulesUseCase
import com.example.momentum.domain.usecase.analytics.CalculateConsistencyScoreUseCase
import com.example.momentum.domain.usecase.habit.ObserveHabitsUseCase
import kotlinx.coroutines.flow.first

class AchievementCheckWorker(
    appContext: Context,
    params: WorkerParameters,
    private val observeHabits: ObserveHabitsUseCase,
    private val completionRepository: CompletionRepository,
    private val achievementRepository: AchievementRepository,
    private val evaluateAchievementRules: EvaluateAchievementRulesUseCase,
    private val calculateConsistencyScore: CalculateConsistencyScoreUseCase,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val habits = observeHabits().first()
        val completions = completionRepository.observeCompletions().first()
        val achievements = achievementRepository.observeAchievements().first()
        val earned = evaluateAchievementRules(
            habits = habits,
            completions = completions,
            consistencyScore = calculateConsistencyScore(habits),
        )

        achievements
            .filter { achievement -> !achievement.unlocked && achievement.id in earned }
            .forEach { achievement -> achievementRepository.unlockAchievement(achievement.id) }

        return Result.success()
    }
}
