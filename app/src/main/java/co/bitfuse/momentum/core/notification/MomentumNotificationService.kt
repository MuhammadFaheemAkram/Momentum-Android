package co.bitfuse.momentum.core.notification

interface MomentumNotificationService {
    fun createNotificationChannels()
    fun showHabitReminder(
        notificationId: Int,
        title: String,
        message: String,
    )

    fun showDailySummary(
        notificationId: Int,
        completionRate: Float,
        activeHabits: Int,
        currentStreak: Int,
    )

    fun showMissedHabit(
        notificationId: Int,
        title: String,
        message: String,
    )

    /** Phase 8B: a badge the SERVER unlocked, seen when the read models refresh. */
    fun showAchievementUnlocked(
        notificationId: Int,
        title: String,
        message: String,
    )
}
