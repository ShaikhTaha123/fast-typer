package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WordPackKind {
    WORDS,
    CODE;

    companion object {
        fun fromRaw(raw: String?): WordPackKind =
            entries.firstOrNull { it.name == raw } ?: WORDS
    }
}

@Keep
@IgnoreExtraProperties
data class WordPack(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val kind: String = WordPackKind.WORDS.name,
    val items: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedKind(): WordPackKind = WordPackKind.fromRaw(kind)
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val mode: String = "NORMAL",
    val letters: Long = 0L,
    val wpm: Long = 0L,
    val accuracy: Long = 0L,
    val grade: String = "F",
    val language: String = "en",
    val custom: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "NORMAL",
    val wpm: Long = 0L,
    val accuracy: Long = 0L,
    val letters: Long = 0L,
    val seconds: Long = 0L,
    val grade: String = "F",
    val language: String = "en",
    val custom: Boolean = false,
    val customPack: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserStatsSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val totalGames: Long = 0L,
    val totalLetters: Long = 0L,
    val bestWpm: Long = 0L,
    val bestAccuracy: Long = 0L,
    val bestLetters: Long = 0L,
    val sumWpm: Long = 0L,
    val sumAccuracy: Long = 0L,
    val normalGames: Long = 0L,
    val veryFastGames: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyChallengeProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val totalCompleted: Long = 0L,
    val totalRewardPoints: Long = 0L,
    val lastCompletedDate: String = "",
    val lastThemeTitle: String = "",
    val lastRewardEarned: Long = 0L,
    val unlockedBadges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyChallengeRun(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val themeTitle: String = "",
    val letters: Long = 0L,
    val wpm: Long = 0L,
    val accuracy: Long = 0L,
    val grade: String = "F",
    val streakCountHit: Long = 0L,
    val streakBonusPoints: Long = 0L,
    val streakMultiplierBonus: Long = 0L,
    val totalRewardPoints: Long = 0L,
    val completedAllWords: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyPerformanceStat(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val games: Long = 0L,
    val sumWpm: Long = 0L,
    val bestWpm: Long = 0L,
    val sumAccuracy: Long = 0L,
    val bestAccuracy: Long = 0L,
    val totalLetters: Long = 0L,
    val bestLetters: Long = 0L,
    val normalGames: Long = 0L,
    val normalSumWpm: Long = 0L,
    val normalBestWpm: Long = 0L,
    val normalSumAccuracy: Long = 0L,
    val veryFastGames: Long = 0L,
    val veryFastSumWpm: Long = 0L,
    val veryFastBestWpm: Long = 0L,
    val veryFastSumAccuracy: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun avgWpm(): Int = roundedAvg(sumWpm, games)
    fun avgAccuracy(): Int = roundedAvg(sumAccuracy, games)
    fun normalAvgWpm(): Int = roundedAvg(normalSumWpm, normalGames)
    fun normalAvgAccuracy(): Int = roundedAvg(normalSumAccuracy, normalGames)
    fun veryFastAvgWpm(): Int = roundedAvg(veryFastSumWpm, veryFastGames)
    fun veryFastAvgAccuracy(): Int = roundedAvg(veryFastSumAccuracy, veryFastGames)

    private fun roundedAvg(sum: Long, count: Long): Int =
        if (count > 0L) ((sum + count / 2L) / count).toInt() else 0
}

@Keep
@IgnoreExtraProperties
data class UserThemeConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val backgroundImageUrl: String = "",
    val backgroundPresetId: String = com.example.game.BackgroundPreset.ANIMATED.id,
    val backgroundDim: Long = 24L,
    val backgroundBlur: Long = 0L,
    val primaryButtonHex: String = com.example.game.CustomizationValidator.DEFAULT_PRIMARY_HEX,
    val secondaryButtonHex: String = com.example.game.CustomizationValidator.DEFAULT_SECONDARY_HEX,
    val buttonColorOverrides: Map<String, String> = emptyMap(),
    val globalFontId: String = com.example.game.AppFont.FREDOKA.id,
    val pageFontOverrides: Map<String, String> = emptyMap(),
    val buttonCornerId: String = com.example.game.ButtonCornerStyle.ROUNDED.id,
    val cardOpacity: Long = 100L,
    val typingAccentHex: String = com.example.game.CustomizationValidator.DEFAULT_TYPING_ACCENT_HEX,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toAppCustomization(): com.example.game.AppCustomization = com.example.game.AppCustomization(
        backgroundImageUrl = backgroundImageUrl,
        backgroundPresetId = backgroundPresetId,
        backgroundDim = backgroundDim.toInt(),
        backgroundBlur = backgroundBlur.toInt(),
        primaryButtonHex = primaryButtonHex,
        secondaryButtonHex = secondaryButtonHex,
        buttonColorOverrides = buttonColorOverrides,
        globalFontId = globalFontId,
        pageFontOverrides = pageFontOverrides,
        buttonCornerId = buttonCornerId,
        cardOpacity = cardOpacity.toInt(),
        typingAccentHex = typingAccentHex,
        clientUpdatedAtMs = updatedAt?.toDate()?.time ?: 0L
    ).sanitized()
}



