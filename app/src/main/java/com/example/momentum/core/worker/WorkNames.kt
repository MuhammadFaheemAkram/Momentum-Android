package com.example.momentum.core.worker

object WorkNames {
    const val DAILY_SUMMARY = "daily_summary"
    const val ACHIEVEMENT_CHECK = "achievement_check"
    const val FAKE_CLOUD_SYNC = "fake_cloud_sync"
    const val TAG_REMINDER = "habit_reminder"

    fun habitReminder(reminderId: String): String = "habit_reminder_$reminderId"
}

object WorkInputKeys {
    const val REMINDER_ID = "reminder_id"
    const val REMINDER_TITLE = "reminder_title"
}
