package com.example

import com.example.game.AppLanguage
import com.example.game.ClickSoundProfile
import com.example.game.Cutoffs
import com.example.game.DailyChallengeProvider
import com.example.game.GameConfigDefaults
import com.example.game.GradeLetter
import com.example.game.I18n
import com.example.game.Mode
import com.example.game.NotificationEvaluator
import com.example.game.ShareImageFormat
import com.example.game.words.WordBank
import com.example.ui.screens.DeveloperIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun gradeFor_handlesCutoffsAndLowAccuracyPenalty() {
        val cutoffs = GameConfigDefaults.DEFAULT_CONFIG.grades.normal
        assertEquals(GradeLetter.S, GameConfigDefaults.gradeFor(400, 95, cutoffs))
        assertEquals(GradeLetter.A, GameConfigDefaults.gradeFor(400, 79, cutoffs))
        assertEquals(GradeLetter.A, GameConfigDefaults.gradeFor(250, 80, cutoffs))
        assertEquals(GradeLetter.B, GameConfigDefaults.gradeFor(250, 70, cutoffs))
        assertEquals(GradeLetter.F, GameConfigDefaults.gradeFor(10, 50, cutoffs))
    }

    @Test
    fun cutoffsValid_validatesDescendingPositiveOrder() {
        assertTrue(GameConfigDefaults.cutoffsValid(GameConfigDefaults.DEFAULT_CONFIG.grades.normal))
        assertFalse(GameConfigDefaults.cutoffsValid(Cutoffs(100, 100, 50, 20, 10)))
        assertFalse(GameConfigDefaults.cutoffsValid(Cutoffs(400, 250, 150, 80, 0)))
    }

    @Test
    fun lengthRange_andWpm_matchFormulas() {
        assertEquals(3..4, GameConfigDefaults.lengthRange(Mode.NORMAL, 0))
        assertEquals(4..5, GameConfigDefaults.lengthRange(Mode.NORMAL, 6))
        assertEquals(6..7, GameConfigDefaults.lengthRange(Mode.VERY_FAST, 0))
        assertEquals(12..15, GameConfigDefaults.lengthRange(Mode.NORMAL, 72))
        assertEquals(0, GameConfigDefaults.wpm(100, 0))
        assertEquals(60, GameConfigDefaults.wpm(150, 30))
    }

    @Test
    fun wordBanks_have30ExactLengthWordsPerBucketAcrossAllLanguages() {
        for (lang in AppLanguage.entries) {
            val bank = WordBank.wordsFor(lang)
            for (len in 3..15) {
                val list = bank[len].orEmpty()
                assertEquals("${lang.code} len $len count", 30, list.size)
                assertEquals("${lang.code} len $len unique", 30, list.toSet().size)
                assertTrue(
                    "${lang.code} len $len exact chars",
                    list.all { it.length == len && it == it.lowercase() }
                )
            }
            assertTrue(I18n.stringsFor(lang).play.isNotBlank())
        }
    }

    @Test
    fun wordBank_matchesAccentsAndEnforcesSharpS() {
        assertTrue(WordBank.matchesChar('é', 'e'))
        assertTrue(WordBank.matchesChar('ñ', 'n'))
        assertTrue(WordBank.matchesChar('ç', 'C'))
        assertTrue(WordBank.matchesChar('ß', 'ß'))
        assertFalse(WordBank.matchesChar('ß', 's'))
    }

    @Test
    fun pickCustomItem_neverRepeatsAndReturnsNullWhenExhausted() {
        val items = listOf("alpha", "beta", "gamma")
        val used = mutableSetOf<String>()
        val picked = mutableListOf<String>()
        repeat(items.size) {
            val next = WordBank.pickCustomItem(items, used)
            assertTrue(next != null)
            picked.add(next!!)
        }
        assertEquals(items.toSet(), picked.toSet())
        assertEquals(null, WordBank.pickCustomItem(items, used))
        assertEquals(null, WordBank.pickCustomItem(emptyList(), mutableSetOf()))
    }

    @Test
    fun clickSoundProfile_fromNameFallsBackGracefully() {
        assertEquals(ClickSoundProfile.DUAL_CHIME, ClickSoundProfile.fromName("DUAL_CHIME"))
        assertEquals(ClickSoundProfile.HI_PULSE, ClickSoundProfile.fromName("HI_PULSE"))
        assertEquals(ClickSoundProfile.CRISP_ACK, ClickSoundProfile.fromName("UNKNOWN_PROFILE"))
        assertEquals(ClickSoundProfile.CRISP_ACK, ClickSoundProfile.fromName(null))
        assertEquals(5, ClickSoundProfile.entries.size)
    }

    @Test
    fun dailyChallengeProvider_presetsAreDeterministicAndStreakRewardsScale() {
        val presetA = DailyChallengeProvider.presetForDate("2026-12-16", AppLanguage.EN)
        val presetB = DailyChallengeProvider.presetForDate("2026-12-16", AppLanguage.FR)
        assertEquals(presetA.themeId, presetB.themeId)
        assertEquals(presetA.items, presetB.items)
        assertEquals(12, presetA.items.size)
        assertEquals(12, presetA.items.toSet().size)
        assertEquals("2026-12-15", DailyChallengeProvider.yesterdayDateKey("2026-12-16"))
        assertEquals(25, DailyChallengeProvider.streakPointsForTrigger(1))
        assertEquals(75, DailyChallengeProvider.streakPointsForTrigger(3))
        assertEquals(220L, DailyChallengeProvider.dailyMultiplierBonus(3L, completedAllWords = true))
    }

    @Test
    fun shareImageFormat_definesStandardStoryAndSquareDimensions() {
        assertEquals(1080, ShareImageFormat.STORY_9_16.widthPx)
        assertEquals(1920, ShareImageFormat.STORY_9_16.heightPx)
        assertEquals(1080, ShareImageFormat.SQUARE_1_1.widthPx)
        assertEquals(1080, ShareImageFormat.SQUARE_1_1.heightPx)
    }

    @Test
    fun notificationEvaluator_detectsMissedDailyStreakAndThrottlesPerDay() {
        assertTrue(
            NotificationEvaluator.hasMissedDailyStreak(
                lastDailyStreakDate = "2026-12-14",
                lastDailyStreakCount = 4L,
                todayKey = "2026-12-16",
                yesterdayKey = "2026-12-15",
                lastStreakNotifiedDate = ""
            )
        )
        assertFalse(
            NotificationEvaluator.hasMissedDailyStreak(
                lastDailyStreakDate = "2026-12-15",
                lastDailyStreakCount = 4L,
                todayKey = "2026-12-16",
                yesterdayKey = "2026-12-15",
                lastStreakNotifiedDate = ""
            )
        )
        assertFalse(
            NotificationEvaluator.hasMissedDailyStreak(
                lastDailyStreakDate = "2026-12-14",
                lastDailyStreakCount = 4L,
                todayKey = "2026-12-16",
                yesterdayKey = "2026-12-15",
                lastStreakNotifiedDate = "2026-12-16"
            )
        )
        assertFalse(
            NotificationEvaluator.hasMissedDailyStreak(
                lastDailyStreakDate = "2026-12-10",
                lastDailyStreakCount = 0L,
                todayKey = "2026-12-16",
                yesterdayKey = "2026-12-15",
                lastStreakNotifiedDate = ""
            )
        )
    }

    @Test
    fun notificationEvaluator_detectsDailyInactivityProperly() {
        val hour = NotificationEvaluator.HOUR_MS
        val now = 1_765_000_000_000L
        // Active recently and played today -> false
        assertFalse(
            NotificationEvaluator.shouldTriggerDailyInactivity(
                lastActiveMs = now - 2 * hour,
                lastPlayedDateKey = "2026-12-16",
                todayKey = "2026-12-16",
                nowMs = now,
                lastInactivityNotifiedDate = ""
            )
        )
        // 14 hours idle and has not played today -> true
        assertTrue(
            NotificationEvaluator.shouldTriggerDailyInactivity(
                lastActiveMs = now - 14 * hour,
                lastPlayedDateKey = "2026-12-15",
                todayKey = "2026-12-16",
                nowMs = now,
                lastInactivityNotifiedDate = ""
            )
        )
        // Already notified today -> false
        assertFalse(
            NotificationEvaluator.shouldTriggerDailyInactivity(
                lastActiveMs = now - 24 * hour,
                lastPlayedDateKey = "2026-12-15",
                todayKey = "2026-12-16",
                nowMs = now,
                lastInactivityNotifiedDate = "2026-12-16"
            )
        )
        // All languages define non-blank notification strings
        for (lang in AppLanguage.entries) {
            val s = I18n.stringsFor(lang)
            assertTrue(s.welcomeBackTitle.isNotBlank())
            assertTrue(s.missedStreakNotifTitle.isNotBlank())
            assertTrue(s.dailyReminderNotifTitle.isNotBlank())
            assertTrue(s.devButtonLabel.isNotBlank())
            assertTrue(s.devBioText.contains("Vibe Coding", ignoreCase = true))
        }
    }

    @Test
    fun developerIdentity_containsExactProvidedLinks() {
        assertEquals("https://liberal-red-6j6lswjm.edgeone.dev/", DeveloperIdentity.PHOTO_URL)
        assertEquals("https://github.com/ShaikhTaha123", DeveloperIdentity.GITHUB_URL)
        assertEquals("https://www.instagram.com/imtaha.0/", DeveloperIdentity.INSTAGRAM_URL)
        assertEquals("https://www.linkedin.com/in/imshaikhtaha/", DeveloperIdentity.LINKEDIN_URL)
    }
}
