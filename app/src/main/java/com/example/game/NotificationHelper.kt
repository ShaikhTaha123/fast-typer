package com.example.game

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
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
import com.example.MainActivity
import com.example.R

object NotificationEvaluator {
    const val HOUR_MS: Long = 60L * 60L * 1000L
    const val INACTIVITY_NO_OPEN_HOURS: Long = 20L
    const val INACTIVITY_UNPLAYED_HOURS: Long = 12L

    /**
     * Returns true when a user had an active Daily Challenge streak on an earlier day
     * (`lastDailyStreakDate` is neither today nor yesterday) and hasn't been notified today.
     */
    fun hasMissedDailyStreak(
        lastDailyStreakDate: String,
        lastDailyStreakCount: Long,
        todayKey: String,
        yesterdayKey: String,
        lastStreakNotifiedDate: String
    ): Boolean {
        if (lastDailyStreakCount <= 0L) return false
        if (lastDailyStreakDate.isBlank()) return false
        if (lastDailyStreakDate == todayKey || lastDailyStreakDate == yesterdayKey) return false
        if (lastStreakNotifiedDate == todayKey) return false
        return true
    }

    /**
     * Returns true when the user has not opened/used the app properly today:
     * - Either no app activity at all for >= 20 hours, or
     * - Last activity was >= 12 hours ago and no completed round has been played today.
     */
    fun shouldTriggerDailyInactivity(
        lastActiveMs: Long,
        lastPlayedDateKey: String,
        todayKey: String,
        nowMs: Long,
        lastInactivityNotifiedDate: String
    ): Boolean {
        if (lastActiveMs <= 0L) return false
        if (lastInactivityNotifiedDate == todayKey) return false
        val elapsedMs = (nowMs - lastActiveMs).coerceAtLeast(0L)
        if (elapsedMs >= INACTIVITY_NO_OPEN_HOURS * HOUR_MS) return true
        return lastPlayedDateKey != todayKey && elapsedMs >= INACTIVITY_UNPLAYED_HOURS * HOUR_MS
    }
}

object NotificationHelper {
    const val CHANNEL_STREAK = "fast_typer_streak_alerts"
    const val CHANNEL_DAILY = "fast_typer_daily_reminders"
    const val CHANNEL_ACCOUNT = "fast_typer_account_welcome"

    private const val NOTIF_ID_SIGN_IN = 1001
    private const val NOTIF_ID_MISSED_STREAK = 1002
    private const val NOTIF_ID_DAILY_REMINDER = 1003
    private const val DAILY_CHECK_REQUEST_CODE = 4201

    private const val BRAND_ACCENT_COLOR = 0xFFFFC107.toInt()
    private const val STREAK_ACCENT_COLOR = 0xFFFF7043.toInt()
    private const val DAILY_ACCENT_COLOR = 0xFF2196F3.toInt()

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val streakChannel = NotificationChannel(
            CHANNEL_STREAK,
            "Streak Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a typing streak or Daily Challenge streak is missed"
        }

        val dailyChannel = NotificationChannel(
            CHANNEL_DAILY,
            "Daily Practice Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders when you haven't practiced typing today"
        }

        val accountChannel = NotificationChannel(
            CHANNEL_ACCOUNT,
            "Account & Cloud Sync",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Welcome notifications when signing into your account"
        }

        manager.createNotificationChannels(listOf(streakChannel, dailyChannel, accountChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val osGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return osGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    fun showSignInWelcomeNotification(
        context: Context,
        displayName: String,
        email: String?,
        strings: UiStrings
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val safeName = displayName.ifBlank { "Player" }
        val title = runCatching { String.format(strings.welcomeBackTitle, safeName) }
            .getOrDefault("Welcome, $safeName!")
        val body = strings.welcomeSignInBody

        val builder = NotificationCompat.Builder(context, CHANNEL_ACCOUNT)
            .setSmallIcon(R.drawable.ic_notification_keyboard)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(BRAND_ACCENT_COLOR)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(launchAppPendingIntent(context, requestCode = NOTIF_ID_SIGN_IN))
            .setAutoCancel(true)
            .apply {
                if (!email.isNullOrBlank()) {
                    setSubText(email)
                }
            }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_SIGN_IN, builder.build())
        }
    }

    @SuppressLint("MissingPermission")
    fun showMissedStreakNotification(
        context: Context,
        missedStreakCount: Long,
        isDailyStreak: Boolean,
        strings: UiStrings
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val safeCount = missedStreakCount.coerceAtLeast(1L)
        val template = if (isDailyStreak) {
            strings.missedDailyStreakNotifBody
        } else {
            strings.missedRunStreakNotifBody
        }
        val body = runCatching { String.format(template, safeCount) }
            .getOrDefault(template)

        val builder = NotificationCompat.Builder(context, CHANNEL_STREAK)
            .setSmallIcon(R.drawable.ic_notification_keyboard)
            .setContentTitle(strings.missedStreakNotifTitle)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setColor(STREAK_ACCENT_COLOR)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(launchAppPendingIntent(context, requestCode = NOTIF_ID_MISSED_STREAK))
            .setAutoCancel(true)

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_MISSED_STREAK, builder.build())
        }
    }

    @SuppressLint("MissingPermission")
    fun showDailyInactivityNotification(
        context: Context,
        strings: UiStrings
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val builder = NotificationCompat.Builder(context, CHANNEL_DAILY)
            .setSmallIcon(R.drawable.ic_notification_keyboard)
            .setContentTitle(strings.dailyReminderNotifTitle)
            .setContentText(strings.dailyReminderNotifBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(strings.dailyReminderNotifBody))
            .setColor(DAILY_ACCENT_COLOR)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(launchAppPendingIntent(context, requestCode = NOTIF_ID_DAILY_REMINDER))
            .setAutoCancel(true)

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DAILY_REMINDER, builder.build())
        }
    }

    /**
     * Schedules a Play-Policy compliant repeating check (no SCHEDULE_EXACT_ALARM)
     * every half day so missed daily streaks and daily app inactivity are caught promptly.
     */
    fun scheduleDailyInactivityAndStreakCheck(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context.applicationContext, DailyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context.applicationContext,
            DAILY_CHECK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val firstTriggerAtMillis =
            System.currentTimeMillis() + NotificationEvaluator.INACTIVITY_UNPLAYED_HOURS * NotificationEvaluator.HOUR_MS
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            firstTriggerAtMillis,
            AlarmManager.INTERVAL_HALF_DAY,
            pendingIntent
        )
    }

    private fun launchAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val launchIntent = Intent(context.applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context.applicationContext,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
