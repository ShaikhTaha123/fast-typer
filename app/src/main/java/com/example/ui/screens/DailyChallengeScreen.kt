package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.DailyChallengeProgress
import com.example.cloud.DailyChallengeRun
import com.example.cloud.UiState
import com.example.game.DailyChallengePreset
import com.example.game.DailyChallengeProvider
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.GameCard
import com.example.ui.components.PrimaryGameButton
import com.example.ui.theme.BlueGradientTop
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.LocalPageFontFamily
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.SecondaryBorder
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.WrongRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyChallengeScreen(
    strings: UiStrings,
    preset: DailyChallengePreset,
    progressState: UiState<DailyChallengeProgress?>,
    todayRunState: UiState<DailyChallengeRun?>,
    onButtonTap: () -> Unit,
    onStartDaily: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val progress = (progressState as? UiState.Success)?.data
    val todayRun = (todayRunState as? UiState.Success)?.data
    val isLoading = progressState is UiState.Loading || todayRunState is UiState.Loading
    val errorMsg = (progressState as? UiState.Error)?.message ?: (todayRunState as? UiState.Error)?.message

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedIconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("daily_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backDesc,
                    tint = TextOnBlue,
                    modifier = Modifier.size(28.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = strings.dailyChallengeTitle,
                    tint = PrimaryYellow,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = strings.dailyChallengeTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextOnBlue
                )
            }

            AnimatedIconButton(
                onClick = {
                    onButtonTap()
                    onSignOut()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("daily_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = strings.signOut,
                    tint = TextOnBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryYellow)
                }
            } else if (errorMsg != null) {
                GameCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyLarge,
                        color = WrongRed
                    )
                }
            } else {
                // Hero Streak & Cloud Rewards Card
                GameCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_progress_card"),
                    contentPadding = 18.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.dateKey,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BlueGradientTop
                            )
                            if (todayRun != null) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(CorrectGreen.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("completed_today_badge"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = strings.completedTodayBadge,
                                        tint = CorrectGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.completedTodayBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CorrectGreen
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DailyStatTile(
                                label = strings.dailyStreakLabel,
                                value = "${progress?.currentStreak ?: 0L}",
                                unit = strings.daysUnit,
                                icon = Icons.Rounded.LocalFireDepartment,
                                accent = Color(0xFFFF7043),
                                modifier = Modifier.weight(1f)
                            )
                            DailyStatTile(
                                label = strings.bestDailyStreakLabel,
                                value = "${progress?.bestStreak ?: 0L}",
                                unit = strings.daysUnit,
                                icon = Icons.Rounded.EmojiEvents,
                                accent = BlueGradientTop,
                                modifier = Modifier.weight(1f)
                            )
                            DailyStatTile(
                                label = strings.totalRewardsLabel,
                                value = "${progress?.totalRewardPoints ?: 0L}",
                                unit = strings.ptsUnit,
                                icon = Icons.Rounded.Stars,
                                accent = PrimaryYellow,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        val unlocked = progress?.unlockedBadges?.toSet().orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.streakBadgesTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PendingGrey
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val badgeDefs = listOf(
                                    DailyChallengeProvider.BADGE_FIRST_SPARK to "1d Spark",
                                    DailyChallengeProvider.BADGE_STREAK_3 to "3d Streak",
                                    DailyChallengeProvider.BADGE_STREAK_7 to "7d Streak",
                                    DailyChallengeProvider.BADGE_STREAK_14 to "14d Streak",
                                    DailyChallengeProvider.BADGE_STREAK_30 to "30d Legend",
                                    DailyChallengeProvider.BADGE_PACK_FINISHER to "Full Clear"
                                )
                                badgeDefs.forEach { (badgeId, badgeName) ->
                                    val isEarned = unlocked.contains(badgeId)
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isEarned) PrimaryYellow.copy(alpha = 0.24f) else Color(0xFFF3F4F6)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isEarned) PrimaryYellow else SecondaryBorder,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isEarned) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                                            contentDescription = badgeName,
                                            tint = if (isEarned) TextDark else PendingGrey,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = badgeName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isEarned) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isEarned) TextDark else PendingGrey
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's Theme & Unique Preset Texts Card
            GameCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_preset_card"),
                contentPadding = 18.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontFamily = LocalPageFontFamily.current,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PendingGrey
                        )
                    }

                    // Extra Streak Rewards Callout
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PrimaryYellow.copy(alpha = 0.16f))
                            .border(1.dp, PrimaryYellow.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stars,
                                contentDescription = strings.streakRuleTitle,
                                tint = TextDark,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.streakRuleTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }
                        Text(
                            text = strings.streakRuleDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextDark.copy(alpha = 0.85f)
                        )
                    }

                    if (todayRun != null) {
                        HorizontalDivider(color = SecondaryBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${todayRun.wpm} ${strings.wpmPrefix} · ${todayRun.accuracy}% · ${todayRun.letters} ${strings.lettersUnit}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            Text(
                                text = "${todayRun.grade} · +${todayRun.totalRewardPoints}★",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CorrectGreen
                            )
                        }
                    }

                    HorizontalDivider(color = SecondaryBorder)

                    Text(
                        text = "${strings.todaysPresetWords} (${preset.items.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PendingGrey
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        preset.items.forEach { word ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF3F6FA))
                                    .border(1.dp, SecondaryBorder, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = word,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        PrimaryGameButton(
            onClick = onStartDaily,
            minHeight = 58.dp,
            modifier = Modifier.testTag("start_daily_challenge_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = strings.startDailyChallenge,
                tint = LocalContentColor.current,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (todayRun != null) strings.replayDailyChallenge else strings.startDailyChallenge,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = LocalContentColor.current
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun DailyStatTile(
    label: String,
    value: String,
    unit: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF7F9FC))
            .border(1.dp, SecondaryBorder, RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontFamily = LocalPageFontFamily.current,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelSmall,
            color = PendingGrey
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = PendingGrey,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
