package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.DailyRewardOutcome
import com.example.cloud.GoogleSignInButton
import com.example.game.ButtonRole
import com.example.game.ButtonTarget
import com.example.game.CustomizationValidator
import com.example.game.GameResult
import com.example.game.GradeLetter
import com.example.game.UiStrings
import com.example.ui.components.GameCard
import com.example.ui.components.PrimaryGameButton
import com.example.ui.components.SecondaryGameButton
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.BlueGradientTop
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.GradeGrey
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.LocalPageFontFamily
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.SecondaryBorder
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.TitleShadowBlue
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.resolvedButtonColor
import com.example.ui.theme.resolvedCornerRadiusDp

@Composable
fun ResultsScreen(
    result: GameResult,
    strings: UiStrings,
    isSignedIn: Boolean,
    isSubmittingScore: Boolean,
    scoreSubmitted: Boolean,
    submissionMessage: String?,
    dailyRewardOutcome: DailyRewardOutcome? = null,
    onButtonTap: () -> Unit,
    onSubmitScore: () -> Unit,
    onSignedInFromResults: () -> Unit,
    onShareImage: () -> Unit = {},
    onRestart: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onMenu() }

    val customization = LocalAppCustomization.current
    val pageFont = LocalPageFontFamily.current

    val dropY = remember { Animatable(-40f) }
    val dropAlpha = remember { Animatable(0f) }
    LaunchedEffect(result) {
        dropY.snapTo(-40f)
        dropAlpha.snapTo(0f)
        dropY.animateTo(0f, tween(300))
    }
    LaunchedEffect(result) {
        dropAlpha.animateTo(1f, tween(300))
    }

    val gradeColor = when (result.grade) {
        GradeLetter.S -> PrimaryYellow
        GradeLetter.A -> CorrectGreen
        GradeLetter.B -> BlueGradientTop
        GradeLetter.C, GradeLetter.D -> GradeGrey
        GradeLetter.F -> WrongRed
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // TIME'S UP!, PACK COMPLETE!, or DAILY COMPLETE! with drop-in 300ms
        val headerTitle = when {
            result.isDailyChallenge && result.packCompleted -> strings.dailyComplete
            result.packCompleted -> strings.packComplete
            else -> strings.timesUp
        }
        val headerSize = if (result.packCompleted) 32.sp else 40.sp
        Box(
            modifier = Modifier.graphicsLayer {
                translationY = dropY.value.dp.toPx()
                alpha = dropAlpha.value
            },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = headerTitle,
                style = TextStyle(
                    fontFamily = pageFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = headerSize,
                    lineHeight = 38.sp,
                    color = TitleShadowBlue
                ),
                modifier = Modifier.graphicsLayer { translationY = 3.dp.toPx() },
                textAlign = TextAlign.Center
            )
            Text(
                text = headerTitle,
                style = TextStyle(
                    fontFamily = pageFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = headerSize,
                    lineHeight = 38.sp,
                    color = TextOnBlue
                ),
                textAlign = TextAlign.Center
            )
        }

        if (result.isNewBest) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .graphicsLayer { rotationZ = -6f }
                    .clip(RoundedCornerShape(10.dp))
                    .background(PrimaryYellow)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("new_best_ribbon")
            ) {
                Text(
                    text = strings.newBest,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // White card with exactly 4 rows
        GameCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("results_card"),
            contentPadding = 20.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ResultStatRow(label = strings.lettersLabel, value = result.letters.toString())
                HorizontalDivider(color = SecondaryBorder)
                ResultStatRow(label = strings.accuracyLabel, value = "${result.accuracy}%")
                HorizontalDivider(color = SecondaryBorder)
                ResultStatRow(label = strings.timeLabel, value = "${result.seconds}${strings.secondsSuffix}")
                HorizontalDivider(color = SecondaryBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.gradeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PendingGrey
                    )
                    Text(
                        text = result.grade.name,
                        style = TextStyle(
                            fontFamily = pageFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 64.sp,
                            color = gradeColor
                        ),
                        modifier = Modifier.testTag("result_grade")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "${strings.wpmPrefix} ${result.wpm}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextOnBlue.copy(alpha = 0.85f),
            modifier = Modifier.testTag("result_wpm")
        )

        if (result.isDailyChallenge) {
            Spacer(modifier = Modifier.height(14.dp))
            GameCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_rewards_result_card"),
                contentPadding = 16.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.rewardBreakdownTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    DailyRewardLine(
                        label = "${strings.inRunStreakBonusLabel} (${result.dailyStreakTriggers}×)",
                        value = "+${result.dailyStreakPoints} ${strings.ptsUnit}",
                        highlight = false
                    )
                    if (dailyRewardOutcome != null) {
                        DailyRewardLine(
                            label = strings.dailyMultiplierLabel,
                            value = "+${dailyRewardOutcome.dailyMultiplierBonus} ${strings.ptsUnit}",
                            highlight = false
                        )
                        HorizontalDivider(color = SecondaryBorder)
                        DailyRewardLine(
                            label = strings.totalRewardEarnedLabel,
                            value = "+${dailyRewardOutcome.runTotalReward} ${strings.ptsUnit}",
                            highlight = true
                        )
                        DailyRewardLine(
                            label = strings.dailyStreakLabel,
                            value = "${dailyRewardOutcome.currentStreak} ${strings.daysUnit}",
                            highlight = false
                        )
                    } else if (isSubmittingScore) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = PrimaryYellow,
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                }
            }
        }

        if (submissionMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = submissionMessage,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryYellow,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!result.isCustomPackRun && !result.isDailyChallenge) {
                if (isSignedIn) {
                    SecondaryGameButton(
                        onClick = {
                            if (!scoreSubmitted && !isSubmittingScore) {
                                onButtonTap()
                                onSubmitScore()
                            }
                        },
                        enabled = !scoreSubmitted && !isSubmittingScore,
                        minHeight = 56.dp,
                        modifier = Modifier.testTag("submit_score_button")
                    ) {
                        if (isSubmittingScore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = LocalContentColor.current,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            val isDefaultSecondary = customization.secondaryButtonHex ==
                                CustomizationValidator.DEFAULT_SECONDARY_HEX
                            Text(
                                text = if (scoreSubmitted) strings.scoreSubmitted else strings.submitToLeaderboard,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (scoreSubmitted && isDefaultSecondary) CorrectGreen else LocalContentColor.current
                            )
                        }
                    }
                } else {
                    GoogleSignInButton(
                        label = strings.signInToSubmit,
                        onButtonTap = onButtonTap,
                        onAuthSuccess = onSignedInFromResults,
                        onAuthError = {}
                    )
                }
            }

            PrimaryGameButton(
                onClick = onRestart,
                minHeight = 56.dp,
                buttonTarget = ButtonTarget.RESTART,
                modifier = Modifier.testTag("restart_button")
            ) {
                Text(
                    text = strings.restart,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = LocalContentColor.current
                )
            }

            SecondaryGameButton(
                onClick = onMenu,
                minHeight = 56.dp,
                buttonTarget = ButtonTarget.MENU_BACK,
                modifier = Modifier.testTag("results_menu_button")
            ) {
                Text(
                    text = strings.menu,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = LocalContentColor.current
                )
            }

            // Bottom Image Share Logo Pill
            val hasShareOverride = customization.buttonColorOverrides.containsKey(ButtonTarget.SHARE.id)
            val shareAccent = customization.resolvedButtonColor(ButtonTarget.SHARE, ButtonRole.PRIMARY)
            val shareAccentContent = shareAccent.autoContrastContentColor()
            val shareShape = RoundedCornerShape(customization.resolvedCornerRadiusDp().coerceAtMost(28.dp))
            val sharePillBg = if (hasShareOverride) shareAccent else Color.White.copy(alpha = 0.16f)
            val sharePillBorder = if (hasShareOverride) {
                shareAccentContent.copy(alpha = 0.28f)
            } else {
                Color.White.copy(alpha = 0.34f)
            }
            val shareTitleColor = if (hasShareOverride) shareAccentContent else TextOnBlue
            val shareSubtitleColor = if (hasShareOverride) {
                shareAccentContent.copy(alpha = 0.78f)
            } else {
                TextOnBlue.copy(alpha = 0.78f)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .minimumInteractiveComponentSize()
                    .clip(shareShape)
                    .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                        onButtonTap()
                        onShareImage()
                    }
                    .background(sharePillBg)
                    .border(
                        width = 1.5.dp,
                        color = sharePillBorder,
                        shape = shareShape
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("share_result_image_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (hasShareOverride) shareAccentContent.copy(alpha = 0.16f) else shareAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = strings.shareResultImage,
                        tint = shareAccentContent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.shareResultImage,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = shareTitleColor
                    )
                    Text(
                        text = "Instagram · Snapchat · WhatsApp · Telegram",
                        style = MaterialTheme.typography.labelSmall,
                        color = shareSubtitleColor,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = strings.shareNow,
                    tint = if (hasShareOverride) shareAccentContent else shareAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun ResultStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = PendingGrey
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}

@Composable
private fun DailyRewardLine(
    label: String,
    value: String,
    highlight: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) TextDark else PendingGrey,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) CorrectGreen else TextDark
        )
    }
}
