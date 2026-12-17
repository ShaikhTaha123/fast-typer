package com.example

import com.example.cloud.CloudRepository
import com.example.cloud.DailyPerformanceStat
import com.example.cloud.GameSession
import com.example.game.AppCustomization
import com.example.game.AppFont
import com.example.game.AppLanguage
import com.example.game.AppPage
import com.example.game.ButtonCornerStyle
import com.example.game.ButtonTarget
import com.example.game.ClickSoundProfile
import com.example.game.CustomizationValidator
import com.example.game.Cutoffs
import com.example.game.UrlValidationResult
import com.example.game.DailyChallengeProvider
import com.example.game.GameConfigDefaults
import com.example.game.GradeLetter
import com.example.game.I18n
import com.example.game.Mode
import com.example.game.NotificationEvaluator
import com.example.game.ResultShareImageGenerator
import com.example.game.ShareImageFormat
import com.example.game.words.WordBank
import com.example.ui.components.WpmChartMetric
import com.example.ui.components.WpmChartRange
import com.example.ui.components.buildWpmChartPoints
import com.example.ui.components.computeWpmDelta
import com.example.ui.screens.DeveloperIdentity
import com.example.ui.screens.StatsFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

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

    @Test
    fun gradeStickerUrls_coverAllSixGradesWithExactLinks() {
        assertEquals(6, ResultShareImageGenerator.GRADE_STICKER_URLS.size)
        assertEquals("https://individual-copper-f5spzy7d.edgeone.dev/", ResultShareImageGenerator.GRADE_STICKER_URLS[GradeLetter.S])
        assertEquals("https://alternative-peach-eekcbtbn.edgeone.dev/", ResultShareImageGenerator.GRADE_STICKER_URLS[GradeLetter.A])
        assertEquals("https://favourite-turquoise-apymvi9b.edgeone.dev/", ResultShareImageGenerator.GRADE_STICKER_URLS[GradeLetter.B])
        assertEquals("https://bewildered-aqua-hxvkqone.edgeone.dev/", ResultShareImageGenerator.GRADE_STICKER_URLS[GradeLetter.C])
        assertEquals("https://fascinating-chocolate-kz2xotnw.edgeone.dev/", ResultShareImageGenerator.GRADE_STICKER_URLS[GradeLetter.D])
        assertEquals("https://stiff-blush-vc6ayeav.edgeone.dev/", ResultShareImageGenerator.GRADE_STICKER_URLS[GradeLetter.F])
    }

    @Test
    fun dailyBoundaryHelpers_detectMidnightRolloverCorrectly() {
        val lateNight = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.DECEMBER, 16, 23, 59, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val earlyMorning = Calendar.getInstance(Locale.US).apply {
            set(2026, Calendar.DECEMBER, 17, 0, 0, 5)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertTrue(DailyChallengeProvider.isBeforeLocalDay(lateNight, "2026-12-17"))
        assertFalse(DailyChallengeProvider.isSameLocalDay(lateNight, "2026-12-17"))
        assertTrue(DailyChallengeProvider.isSameLocalDay(earlyMorning, "2026-12-17"))
        assertFalse(DailyChallengeProvider.isBeforeLocalDay(earlyMorning, "2026-12-17"))
        assertEquals(60_000L, DailyChallengeProvider.millisUntilNextMidnight(lateNight))
    }

    @Test
    fun dailyPerformanceStat_aggregatesAndChartsMultiDayWpmProgress() {
        val sessions = listOf(
            GameSession(id = "1", mode = Mode.NORMAL.name, wpm = 70, accuracy = 92, letters = 180),
            GameSession(id = "2", mode = Mode.VERY_FAST.name, wpm = 90, accuracy = 98, letters = 240)
        )
        val agg = CloudRepository.aggregateDailyStat("uid_1", "2026-12-16", sessions)
        assertEquals(2L, agg.games)
        assertEquals(80, agg.avgWpm())
        assertEquals(90L, agg.bestWpm)
        assertEquals(95, agg.avgAccuracy())
        assertEquals(1L, agg.normalGames)
        assertEquals(1L, agg.veryFastGames)
        assertEquals(70, agg.normalAvgWpm())
        assertEquals(90, agg.veryFastAvgWpm())

        val day2 = DailyPerformanceStat(
            dateKey = "2026-12-17",
            games = 2,
            sumWpm = 200,
            bestWpm = 110,
            sumAccuracy = 196,
            normalGames = 2,
            normalSumWpm = 200,
            normalBestWpm = 110,
            normalSumAccuracy = 196
        )
        val points = buildWpmChartPoints(
            dailyStats = listOf(agg, day2),
            todaySessionsChrono = emptyList(),
            range = WpmChartRange.DAYS_7,
            metric = WpmChartMetric.AVG,
            filter = StatsFilter.ALL,
            activeDateKey = "2026-12-17"
        )
        assertEquals(2, points.size)
        assertEquals(80, points[0].primaryWpm)
        assertEquals(100, points[1].primaryWpm)
        assertEquals(20, computeWpmDelta(points))
    }

    @Test
    fun appCustomization_has25FontsAndValidatesUrlsAndSanitizes() {
        assertEquals(25, AppFont.entries.size)
        assertEquals(25, AppFont.validIds.size)
        for (lang in AppLanguage.entries) {
            val s = I18n.stringsFor(lang)
            assertTrue(s.customizeStudioTitle.isNotBlank())
            assertTrue(s.customizeStudioDesc.isNotBlank())
        }

        // URL validator accepts empty and public HTTPS links
        assertTrue(CustomizationValidator.validateBackgroundImageUrl("   ") is UrlValidationResult.Empty)
        val valid = CustomizationValidator.validateBackgroundImageUrl("https://images.example.com/bg/night.png?w=1080")
        assertTrue(valid is UrlValidationResult.Valid)

        // Rejects insecure, local, private, credentialed, malformed, and overly long URLs
        val badUrls = listOf(
            "http://example.com/a.png",
            "javascript:alert(1)",
            "file:///etc/passwd",
            "data:image/png;base64,AAAA",
            "https://localhost/a.png",
            "https://127.0.0.1/a.png",
            "https://192.168.1.1/a.png",
            "https://10.0.0.1/a.png",
            "https://169.254.169.254/latest",
            "https://172.16.0.1/a.png",
            "https://user:pass@example.com/a.png",
            "https://example.com/has space.png",
            "https://example.com/" + "a".repeat(1000)
        )
        badUrls.forEach { bad ->
            assertTrue("Expected invalid: $bad", CustomizationValidator.validateBackgroundImageUrl(bad) is UrlValidationResult.Invalid)
        }

        // Hex normalizer
        assertEquals("#FF00AA", CustomizationValidator.normalizeHex("f0a"))
        assertEquals("#123456", CustomizationValidator.normalizeHex("#123456"))
        assertEquals(null, CustomizationValidator.normalizeHex("not-a-hex"))

        // Sanitization clamps sliders, drops invalid keys/values, and normalizes hex
        val dirty = AppCustomization(
            backgroundImageUrl = "http://bad.example.com/x.png",
            backgroundDim = 200,
            backgroundBlur = -10,
            primaryButtonHex = "abc",
            secondaryButtonHex = "zzz",
            buttonColorOverrides = mapOf("play" to "#f00", "unknown_btn" to "#111111", "settings" to "nope"),
            globalFontId = "nonexistent_font",
            pageFontOverrides = mapOf("menu" to "poppins", "all" to "inter", "fake" to "inter"),
            buttonCornerId = "triangle",
            cardOpacity = 10,
            typingAccentHex = "nothex",
            clientUpdatedAtMs = -5L
        ).sanitized()

        assertEquals("", dirty.backgroundImageUrl)
        assertEquals(CustomizationValidator.MAX_DIM, dirty.backgroundDim)
        assertEquals(0, dirty.backgroundBlur)
        assertEquals("#AABBCC", dirty.primaryButtonHex)
        assertEquals(CustomizationValidator.DEFAULT_SECONDARY_HEX, dirty.secondaryButtonHex)
        assertEquals(mapOf("play" to "#FF0000"), dirty.buttonColorOverrides)
        assertEquals(AppFont.FREDOKA.id, dirty.globalFontId)
        assertEquals(mapOf("menu" to "poppins"), dirty.pageFontOverrides)
        assertEquals(ButtonCornerStyle.ROUNDED.id, dirty.buttonCornerId)
        assertEquals(CustomizationValidator.MIN_CARD_OPACITY, dirty.cardOpacity)
        assertEquals(CustomizationValidator.DEFAULT_TYPING_ACCENT_HEX, dirty.typingAccentHex)
        assertEquals(0L, dirty.clientUpdatedAtMs)

        // Override resolution
        assertEquals("poppins", dirty.fontIdForPage(AppPage.MENU))
        assertEquals(AppFont.FREDOKA.id, dirty.fontIdForPage(AppPage.GAME))
        assertEquals("#FF0000", dirty.buttonHexFor(ButtonTarget.PLAY))
        assertEquals("#AABBCC", dirty.buttonHexFor(ButtonTarget.RESTART))
        assertEquals("#FFFFFF", dirty.buttonHexFor(ButtonTarget.SETTINGS))
    }
}
