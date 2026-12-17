package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.LeaderboardEntry
import com.example.cloud.UiState
import com.example.game.AppLanguage
import com.example.game.GradeLetter
import com.example.game.Mode
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.GameCard
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.BlueGradientTop
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.GradeGrey
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.resolvedPrimaryColor

@Composable
fun LeaderboardScreen(
    strings: UiStrings,
    currentUserId: String,
    selectedMode: Mode,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onButtonTap: () -> Unit,
    onSelectMode: (Mode) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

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
                    .testTag("leaderboard_back_button")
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
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = strings.leaderboard,
                    tint = PrimaryYellow,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = strings.leaderboard,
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
                    .testTag("sign_out_button")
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

        // Mode switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LeaderboardModeTab(
                label = strings.normalMode,
                selected = selectedMode == Mode.NORMAL,
                onClick = {
                    onButtonTap()
                    onSelectMode(Mode.NORMAL)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("leaderboard_tab_normal")
            )
            LeaderboardModeTab(
                label = strings.veryFastMode,
                selected = selectedMode == Mode.VERY_FAST,
                onClick = {
                    onButtonTap()
                    onSelectMode(Mode.VERY_FAST)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("leaderboard_tab_veryfast")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (leaderboardState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = PrimaryYellow)
                }
            }
            is UiState.Error -> {
                GameCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                    Text(
                        text = leaderboardState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = WrongRed
                    )
                }
            }
            is UiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    GameCard(modifier = Modifier.fillMaxWidth(), contentPadding = 22.dp) {
                        Text(
                            text = strings.leaderboardEmpty,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PendingGrey
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(entries, key = { _, item -> item.id }) { idx, entry ->
                            val rank = idx + 1
                            val isMe = entry.userId == currentUserId
                            val flag = AppLanguage.fromCode(entry.language).flag
                            val gradeEnum = GradeLetter.entries.firstOrNull { it.name == entry.grade } ?: GradeLetter.F
                            val gradeColor = when (gradeEnum) {
                                GradeLetter.S -> PrimaryYellow
                                GradeLetter.A -> CorrectGreen
                                GradeLetter.B -> BlueGradientTop
                                GradeLetter.C, GradeLetter.D -> GradeGrey
                                GradeLetter.F -> WrongRed
                            }
                            val rankColor = when (rank) {
                                1 -> PrimaryYellow
                                2 -> Color(0xFFB0BEC5)
                                3 -> Color(0xFFFFB74D)
                                else -> Color(0xFFECEFF1)
                            }

                            GameCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("leaderboard_row_$rank"),
                                contentPadding = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(rankColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$rank",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "$flag ${entry.displayName}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isMe) {
                                                Text(
                                                    text = strings.youTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BlueGradientTop
                                                )
                                            }
                                        }
                                        val customTag = if (entry.custom) " · ${strings.customSettingsTag}" else ""
                                        Text(
                                            text = "${entry.letters} ${strings.lettersUnit} · ${entry.wpm} ${strings.wpmPrefix} · ${entry.accuracy}%$customTag",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PendingGrey
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    Text(
                                        text = gradeEnum.name,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 30.sp,
                                        color = gradeColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppCustomization.current.resolvedPrimaryColor()
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "lb_tab_bg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) accent.autoContrastContentColor() else TextOnBlue,
        animationSpec = tween(durationMillis = 180),
        label = "lb_tab_text"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f, onClick = onClick)
            .background(bgColor)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = labelColor
        )
    }
}
