package co.bitfuse.momentum.domain.model

/**
 * The five badges the app knows (Phase 8A). v1 received them from the fake
 * API, already unlocked; now they start LOCKED and the app's own rules
 * (EvaluateAchievementRulesUseCase) unlock them. Phase 8B switches to the
 * API's achievements, unlocked by the server right after each check-in.
 */
object AchievementCatalog {
    val all = listOf(
        Achievement("achievement_first_completion", "First Habit Completed", "Complete any habit for the first time.", false, null, 0),
        Achievement("achievement_7_day_streak", "7 Day Streak", "Keep one habit alive for seven days.", false, null, 1),
        Achievement("achievement_100_completions", "100 Completions", "Reach 100 total habit completions.", false, null, 2),
        Achievement("achievement_30_day_streak", "30 Day Streak", "Build a month-long streak.", false, null, 3),
        Achievement("achievement_productivity_master", "Productivity Master", "Reach a 90+ consistency score.", false, null, 4),
    )
}
