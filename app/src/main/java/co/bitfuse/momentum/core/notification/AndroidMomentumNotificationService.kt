package co.bitfuse.momentum.core.notification

import android.annotation.SuppressLint
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import co.bitfuse.momentum.MainActivity
import co.bitfuse.momentum.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidMomentumNotificationService @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : MomentumNotificationService {
    override fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channels = listOf(
            NotificationChannel(
                MomentumNotificationChannels.HABIT_REMINDERS,
                "Habit reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Scheduled nudges for habits you want to complete."
            },
            NotificationChannel(
                MomentumNotificationChannels.DAILY_SUMMARY,
                "Daily summary",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "A daily summary of habit progress and streaks."
            },
            NotificationChannel(
                MomentumNotificationChannels.MISSED_HABITS,
                "Missed habits",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Follow-up reminders for habits that need attention."
            },
            NotificationChannel(
                MomentumNotificationChannels.ACHIEVEMENTS,
                "Badges",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "A badge you unlocked (Phase 8B: unlocked by the server)."
            },
        )
        notificationManager.createNotificationChannels(channels)
    }

    override fun showHabitReminder(
        notificationId: Int,
        title: String,
        message: String,
    ) {
        show(
            notificationId = notificationId,
            channelId = MomentumNotificationChannels.HABIT_REMINDERS,
            title = title,
            message = message,
        )
    }

    override fun showDailySummary(
        notificationId: Int,
        completionRate: Float,
        activeHabits: Int,
        currentStreak: Int,
    ) {
        val percent = (completionRate * 100).toInt()
        show(
            notificationId = notificationId,
            channelId = MomentumNotificationChannels.DAILY_SUMMARY,
            title = "Momentum daily summary",
            message = "$percent% complete across $activeHabits habits. Current streak: ${currentStreak}d.",
        )
    }

    override fun showAchievementUnlocked(
        notificationId: Int,
        title: String,
        message: String,
    ) {
        show(
            notificationId = notificationId,
            channelId = MomentumNotificationChannels.ACHIEVEMENTS,
            title = title,
            message = message,
        )
    }

    override fun showMissedHabit(
        notificationId: Int,
        title: String,
        message: String,
    ) {
        show(
            notificationId = notificationId,
            channelId = MomentumNotificationChannels.MISSED_HABITS,
            title = title,
            message = message,
        )
    }

    private fun show(
        notificationId: Int,
        channelId: String,
        title: String,
        message: String,
    ) {
        if (!canPostNotifications()) return

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(contentIntent())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notify(notificationId, notification)
    }

    @SuppressLint("MissingPermission")
    private fun notify(notificationId: Int, notification: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission can still be revoked between the check and notification dispatch.
        }
    }

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    private fun contentIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
