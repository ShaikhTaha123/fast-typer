package com.example.game

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val storage = GameStorage(appContext)
        val strings = I18n.stringsFor(storage.getLanguage())

        val nowMs = System.currentTimeMillis()
        val todayKey = DailyChallengeProvider.todayDateKey(nowMs)
        val yesterdayKey = DailyChallengeProvider.yesterdayDateKey(todayKey)

        val streakDate = storage.getDailyStreakDateSnapshot()
        val streakCount = storage.getDailyStreakCountSnapshot()
        val lastStreakNotified = storage.getLastStreakNotifiedDate()

        if (NotificationEvaluator.hasMissedDailyStreak(
                lastDailyStreakDate = streakDate,
                lastDailyStreakCount = streakCount,
                todayKey = todayKey,
                yesterdayKey = yesterdayKey,
                lastStreakNotifiedDate = lastStreakNotified
            )
        ) {
            NotificationHelper.showMissedStreakNotification(
                context = appContext,
                missedStreakCount = streakCount,
                isDailyStreak = true,
                strings = strings
            )
            storage.setLastStreakNotifiedDate(todayKey)
            return
        }

        val lastActiveMs = storage.getLastActiveMs()
        val lastPlayedDate = storage.getLastPlayedDateKey()
        val lastInactivityNotified = storage.getLastInactivityNotifiedDate()

        if (NotificationEvaluator.shouldTriggerDailyInactivity(
                lastActiveMs = lastActiveMs,
                lastPlayedDateKey = lastPlayedDate,
                todayKey = todayKey,
                nowMs = nowMs,
                lastInactivityNotifiedDate = lastInactivityNotified
            )
        ) {
            NotificationHelper.showDailyInactivityNotification(
                context = appContext,
                strings = strings
            )
            storage.setLastInactivityNotifiedDate(todayKey)
        }
    }
}
