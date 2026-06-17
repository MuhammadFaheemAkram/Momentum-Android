package com.example.momentum.core.network

import com.example.momentum.data.achievement.AchievementDto
import com.example.momentum.data.goal.GoalDto
import com.example.momentum.data.habit.HabitDto
import com.example.momentum.data.reminder.ReminderDto
import com.example.momentum.data.routine.RoutineDto
import com.example.momentum.data.routine.RoutineItemDto

object DemoNetworkData {
    private const val TODAY = 20_620L

    val habits = listOf(
        HabitDto(
            id = "habit_morning_walk",
            title = "Morning walk",
            description = "Walk outside before checking messages.",
            category = "HEALTH",
            frequencyType = "DAILY",
            customDays = emptyList(),
            currentStreak = 12,
            longestStreak = 21,
            completionRate = 0.88f,
            reminderEnabled = true,
            reminderTimeMinutes = 7 * 60,
            startDateEpochDay = TODAY - 30,
            goalCount = 1,
            colorHex = "#047C7A",
            iconName = "directions_walk",
        ),
        HabitDto(
            id = "habit_strength_training",
            title = "Strength training",
            description = "Three focused lifting sessions per week.",
            category = "FITNESS",
            frequencyType = "CUSTOM",
            customDays = listOf(1, 3, 5),
            currentStreak = 5,
            longestStreak = 10,
            completionRate = 0.72f,
            reminderEnabled = true,
            reminderTimeMinutes = 18 * 60,
            startDateEpochDay = TODAY - 45,
            goalCount = 1,
            colorHex = "#B94E48",
            iconName = "fitness_center",
        ),
        HabitDto(
            id = "habit_read_pages",
            title = "Read 20 pages",
            description = "Read a book instead of scrolling at night.",
            category = "READING",
            frequencyType = "DAILY",
            customDays = emptyList(),
            currentStreak = 18,
            longestStreak = 18,
            completionRate = 0.93f,
            reminderEnabled = true,
            reminderTimeMinutes = 20 * 60 + 30,
            startDateEpochDay = TODAY - 24,
            goalCount = 1,
            colorHex = "#FFB84D",
            iconName = "menu_book",
        ),
        HabitDto(
            id = "habit_budget_review",
            title = "Budget review",
            description = "Review subscriptions, expenses, and savings goals.",
            category = "FINANCE",
            frequencyType = "WEEKLY",
            customDays = emptyList(),
            currentStreak = 3,
            longestStreak = 7,
            completionRate = 0.64f,
            reminderEnabled = false,
            reminderTimeMinutes = null,
            startDateEpochDay = TODAY - 60,
            goalCount = 1,
            colorHex = "#33658A",
            iconName = "account_balance_wallet",
        ),
    )

    val goals = listOf(
        GoalDto(
            id = "goal_weekly_20_habits",
            title = "Complete 20 habits",
            description = "Finish 20 scheduled habits this week.",
            period = "WEEKLY",
            targetCount = 20,
            currentCount = 15,
            dueDateEpochDay = TODAY + 4,
            completed = false,
        ),
        GoalDto(
            id = "goal_monthly_pages",
            title = "Read 600 pages",
            description = "Make reading visible across the month.",
            period = "MONTHLY",
            targetCount = 600,
            currentCount = 340,
            dueDateEpochDay = TODAY + 18,
            completed = false,
        ),
        GoalDto(
            id = "goal_training_sessions",
            title = "Train 12 sessions",
            description = "Build strength with consistent weekly volume.",
            period = "MONTHLY",
            targetCount = 12,
            currentCount = 8,
            dueDateEpochDay = TODAY + 18,
            completed = false,
        ),
    )

    val achievements = listOf(
        AchievementDto(
            id = "achievement_first_completion",
            title = "First Habit Completed",
            description = "Complete any habit for the first time.",
            unlocked = true,
            unlockedAt = 1_780_200_000_000,
            sortOrder = 0,
        ),
        AchievementDto(
            id = "achievement_7_day_streak",
            title = "7 Day Streak",
            description = "Keep one habit alive for seven days.",
            unlocked = true,
            unlockedAt = 1_780_800_000_000,
            sortOrder = 1,
        ),
        AchievementDto(
            id = "achievement_100_completions",
            title = "100 Completions",
            description = "Reach 100 total habit completions.",
            unlocked = true,
            unlockedAt = 1_781_400_000_000,
            sortOrder = 2,
        ),
        AchievementDto(
            id = "achievement_30_day_streak",
            title = "30 Day Streak",
            description = "Build a month-long streak.",
            unlocked = false,
            unlockedAt = null,
            sortOrder = 3,
        ),
        AchievementDto(
            id = "achievement_productivity_master",
            title = "Productivity Master",
            description = "Reach a 90+ consistency score.",
            unlocked = false,
            unlockedAt = null,
            sortOrder = 4,
        ),
    )

    val routines = listOf(
        RoutineDto(
            id = "routine_morning",
            title = "Morning routine",
            description = "Wake up, exercise, read, and plan the day.",
            period = "MORNING",
            items = listOf(
                RoutineItemDto("routine_morning_wake", "Wake up", 0, null),
                RoutineItemDto("routine_morning_walk", "Exercise", 1, "habit_morning_walk"),
                RoutineItemDto("routine_morning_read", "Read", 2, "habit_read_pages"),
                RoutineItemDto("routine_morning_plan", "Plan day", 3, null),
            ),
        ),
        RoutineDto(
            id = "routine_evening",
            title = "Evening routine",
            description = "Journal, read, and prepare for sleep tracking.",
            period = "EVENING",
            items = listOf(
                RoutineItemDto("routine_evening_journal", "Journal", 0, null),
                RoutineItemDto("routine_evening_read", "Read", 1, "habit_read_pages"),
                RoutineItemDto("routine_evening_sleep", "Sleep tracking", 2, null),
            ),
        ),
    )

    val reminders = listOf(
        ReminderDto(
            id = "reminder_morning_walk",
            habitId = "habit_morning_walk",
            title = "Morning walk",
            hour = 7,
            minute = 0,
            enabled = true,
            daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7).toList(),
        ),
        ReminderDto(
            id = "reminder_read_pages",
            habitId = "habit_read_pages",
            title = "Read 20 pages",
            hour = 20,
            minute = 30,
            enabled = true,
            daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7).toList(),
        ),
    )
}
