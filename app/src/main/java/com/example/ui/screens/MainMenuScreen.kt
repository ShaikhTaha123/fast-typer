package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AppLanguage
import com.example.game.BestScore
import com.example.game.ButtonTarget
import com.example.game.CustomizationValidator
import com.example.game.Mode
import com.example.game.UiStrings
import com.example.ui.components.PrimaryGameButton
import com.example.ui.components.SecondaryGameButton
import com.example.ui.components.StudioCustomizeButton
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.components.rememberBounceOffsetYState
import com.example.ui.theme.CardWhite
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.LocalPageFontFamily
import com.example.ui.theme.LockedDarkGrey
import com.example.ui.theme.LockedGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.TitleShadowBlue
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.toComposeColor

private val DevChipShape = RoundedCornerShape(999.dp)
private val DevChipBgBrush = Brush.horizontalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.24f),
        Color(0xFF0F172A).copy(alpha = 0.36f)
    )
)
private val DevChipBorderBrush = Brush.horizontalGradient(
    colors = listOf(
        PrimaryYellow.copy(alpha = 0.90f),
        Color.White.copy(alpha = 0.55f)
    )
)
private val PlaqueShape20 = RoundedCornerShape(20.dp)
private val PlaqueBgBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.18f),
        Color(0xFF0A192F).copy(alpha = 0.24f)
    )
)
private val PlaqueShimmerColors = listOf(
    Color.Transparent,
    Color.White.copy(alpha = 0.10f),
    Color.White.copy(alpha = 0.28f),
    Color.White.copy(alpha = 0.10f),
    Color.Transparent
)

@Composable
fun MainMenuScreen(
    strings: UiStrings,
    language: AppLanguage,
    badgeUnlocked: Boolean,
    bestNormal: BestScore?,
    bestVeryFast: BestScore?,
    activePackName: String?,
    lockedShakeCounter: Int,
    onOpenCustomizeStudio: () -> Unit,
    onOpenDeveloperProfile: () -> Unit,
    onStartMode: (Mode) -> Unit,
    onLockedTap: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWordPacks: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenDailyChallenge: () -> Unit,
    onClearActivePack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customization = LocalAppCustomization.current
    val pageFont = LocalPageFontFamily.current
    val bounceYState = rememberBounceOffsetYState()
    val lockedShake = remember { Animatable(0f) }

    LaunchedEffect(lockedShakeCounter) {
        if (lockedShakeCounter > 0) {
            lockedShake.snapTo(0f)
            lockedShake.animateTo(8f, tween(40))
            lockedShake.animateTo(-8f, tween(40))
            lockedShake.animateTo(6f, tween(40))
            lockedShake.animateTo(-6f, tween(40))
            lockedShake.animateTo(0f, tween(40))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioCustomizeButton(
                onClick = onOpenCustomizeStudio,
                contentDescription = strings.customizeStudioDesc
            )
            val devOverrideColor = customization.buttonColorOverrides[ButtonTarget.DEV.id]
                ?.toComposeColor(PrimaryYellow)
            val devContentColor = devOverrideColor?.autoContrastContentColor() ?: TextOnBlue
            val devIconTint = devOverrideColor?.autoContrastContentColor() ?: PrimaryYellow
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .interactiveBounceClickable(
                        hoverScale = 1.06f,
                        pressScale = 0.91f,
                        onClick = onOpenDeveloperProfile
                    )
                    .testTag("dev_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(DevChipShape)
                        .then(
                            if (devOverrideColor != null) {
                                Modifier
                                    .background(devOverrideColor)
                                    .border(
                                        width = 1.25.dp,
                                        color = devContentColor.copy(alpha = 0.35f),
                                        shape = DevChipShape
                                    )
                            } else {
                                Modifier
                                    .background(brush = DevChipBgBrush)
                                    .border(
                                        width = 1.25.dp,
                                        brush = DevChipBorderBrush,
                                        shape = DevChipShape
                                    )
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = strings.devButtonLabel,
                        tint = devIconTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.devButtonLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = devContentColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Bouncing keyboard icon
        Box(
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer { translationY = bounceYState.value.dp.toPx() },
            contentAlignment = Alignment.Center
        ) {
            MenuKeyboardIcon(modifier = Modifier.size(64.dp))
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Title with crisp dark-blue shadow
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = strings.title,
                style = TextStyle(
                    fontFamily = pageFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 44.sp,
                    letterSpacing = 1.sp,
                    color = TitleShadowBlue
                ),
                modifier = Modifier.graphicsLayer { translationY = 4.dp.toPx() },
                textAlign = TextAlign.Center
            )
            Text(
                text = strings.title,
                style = TextStyle(
                    fontFamily = pageFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 44.sp,
                    letterSpacing = 1.sp,
                    color = TextOnBlue
                ),
                textAlign = TextAlign.Center
            )
        }

        if (activePackName != null) {
            Spacer(modifier = Modifier.height(10.dp))
            SecondaryGameButton(
                onClick = onClearActivePack,
                minHeight = 48.dp,
                modifier = Modifier.testTag("active_pack_chip")
            ) {
                Text(
                    text = "${strings.activePackPrefix}: $activePackName ✕",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = LocalContentColor.current
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        val isDailyCustomColor = customization.buttonHexFor(ButtonTarget.DAILY) !=
            CustomizationValidator.DEFAULT_SECONDARY_HEX

        // Buttons stack, 12dp gap
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryGameButton(
                onClick = { onStartMode(Mode.NORMAL) },
                minHeight = 64.dp,
                buttonTarget = ButtonTarget.PLAY,
                modifier = Modifier.testTag("play_button")
            ) {
                Text(
                    text = strings.play,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = LocalContentColor.current
                )
            }

            PrimaryGameButton(
                onClick = {
                    if (badgeUnlocked) onStartMode(Mode.VERY_FAST) else onLockedTap()
                },
                minHeight = 56.dp,
                buttonTarget = ButtonTarget.VERY_FAST,
                containerColor = if (badgeUnlocked) null else LockedGrey,
                contentColor = if (badgeUnlocked) null else LockedDarkGrey,
                modifier = Modifier
                    .graphicsLayer { translationX = lockedShake.value.dp.toPx() }
                    .testTag("very_fast_button")
            ) {
                if (!badgeUnlocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = strings.veryFastTyper,
                        tint = LockedDarkGrey,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = strings.veryFastTyper,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = if (badgeUnlocked) LocalContentColor.current else LockedDarkGrey
                )
            }

            SecondaryGameButton(
                onClick = onOpenDailyChallenge,
                minHeight = 56.dp,
                buttonTarget = ButtonTarget.DAILY,
                modifier = Modifier.testTag("daily_challenge_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = strings.dailyChallenge,
                    tint = if (isDailyCustomColor) LocalContentColor.current else Color(0xFFFF7043),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.dailyChallenge,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = LocalContentColor.current
                )
            }

            SecondaryGameButton(
                onClick = onOpenLanguage,
                minHeight = 56.dp,
                buttonTarget = ButtonTarget.LANGUAGE,
                modifier = Modifier.testTag("language_button")
            ) {
                Text(
                    text = "${strings.language} · ${language.flag} ${language.displayName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = LocalContentColor.current
                )
            }

            SecondaryGameButton(
                onClick = onOpenSettings,
                minHeight = 56.dp,
                buttonTarget = ButtonTarget.SETTINGS,
                modifier = Modifier.testTag("settings_button")
            ) {
                Text(
                    text = strings.settings,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = LocalContentColor.current
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryGameButton(
                    onClick = onOpenWordPacks,
                    minHeight = 56.dp,
                    buttonTarget = ButtonTarget.WORD_PACKS,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("word_packs_button")
                ) {
                    Text(
                        text = strings.wordPacks,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current,
                        maxLines = 1
                    )
                }

                SecondaryGameButton(
                    onClick = onOpenLeaderboard,
                    minHeight = 56.dp,
                    buttonTarget = ButtonTarget.LEADERBOARD,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("leaderboard_button")
                ) {
                    Text(
                        text = strings.leaderboard,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current,
                        maxLines = 1
                    )
                }
            }

            SecondaryGameButton(
                onClick = onOpenStatistics,
                minHeight = 56.dp,
                buttonTarget = ButtonTarget.STATISTICS,
                modifier = Modifier.testTag("statistics_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Insights,
                    contentDescription = strings.statistics,
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.statistics,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = LocalContentColor.current
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Translucent non-button Personal Best glass plaque with infinite 2s shimmer wave
        PersonalBestGlassPlaque(
            strings = strings,
            badgeUnlocked = badgeUnlocked,
            bestNormal = bestNormal,
            bestVeryFast = bestVeryFast,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("best_scores_card")
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PersonalBestGlassPlaque(
    strings: UiStrings,
    badgeUnlocked: Boolean,
    bestNormal: BestScore?,
    bestVeryFast: BestScore?,
    modifier: Modifier = Modifier
) {
    val shimmerTransition = rememberInfiniteTransition(label = "best_score_shimmer")
    val shimmerProgressState = shimmerTransition.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2000
                -0.45f at 0 using FastOutSlowInEasing
                1.45f at 1050
                1.45f at 2000
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep"
    )
    val borderGlowAlphaState = shimmerTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_glow"
    )

    Box(
        modifier = modifier
            .clip(PlaqueShape20)
            .background(brush = PlaqueBgBrush)
            .drawWithContent {
                drawContent()
                val p = shimmerProgressState.value
                if (p in -0.44f..1.44f) {
                    val bandWidth = size.width * 0.34f
                    val centerX = p * size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = PlaqueShimmerColors,
                            start = Offset(centerX - bandWidth, 0f),
                            end = Offset(centerX + bandWidth, size.height)
                        )
                    )
                }
                val glowAlpha = borderGlowAlphaState.value
                val strokePx = 1.25.dp.toPx()
                val halfStroke = strokePx / 2f
                val cornerPx = (20.dp.toPx() - halfStroke).coerceAtLeast(0f)
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = glowAlpha),
                            PrimaryYellow.copy(alpha = glowAlpha * 0.85f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    topLeft = Offset(halfStroke, halfStroke),
                    size = Size(
                        (size.width - strokePx).coerceAtLeast(0f),
                        (size.height - strokePx).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = strokePx)
                )
            }
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = strings.personalBestBannerTitle,
                    tint = PrimaryYellow,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.personalBestBannerTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = PrimaryYellow
                )
            }

            BestScoreLine(
                modeLabel = if (badgeUnlocked) "${strings.normalMode} ${strings.bestLabel}" else strings.bestLabel,
                best = bestNormal,
                strings = strings
            )
            if (badgeUnlocked) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                BestScoreLine(
                    modeLabel = "${strings.veryFastMode} ${strings.bestLabel}",
                    best = bestVeryFast,
                    strings = strings
                )
            }
        }
    }
}

@Composable
private fun BestScoreLine(
    modeLabel: String,
    best: BestScore?,
    strings: UiStrings
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$modeLabel:",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = TextOnBlue.copy(alpha = 0.86f)
        )
        if (best == null) {
            Text(
                text = strings.noBestYet,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = TextOnBlue.copy(alpha = 0.55f)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${best.grade.name} · ${best.letters} ${strings.lettersUnit}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextOnBlue
                )
                if (best.custom) {
                    Text(
                        text = strings.customSettingsTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryYellow.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuKeyboardIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height * 0.72f
        val top = (size.height - h) / 2f
        drawRoundRect(
            color = CardWhite,
            topLeft = Offset(0f, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        )
        val keyColor = Color(0xFF1565C0)
        val keyW = w * 0.13f
        val keyH = h * 0.19f
        val gapX = w * 0.045f
        val startX = w * 0.11f
        for (row in 0..1) {
            val ky = top + h * (0.18f + row * 0.27f)
            for (col in 0..4) {
                val kx = startX + col * (keyW + gapX)
                drawRoundRect(
                    color = keyColor,
                    topLeft = Offset(kx, ky),
                    size = Size(keyW, keyH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
        // Spacebar
        drawRoundRect(
            color = keyColor,
            topLeft = Offset(w * 0.22f, top + h * 0.72f),
            size = Size(w * 0.56f, keyH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
    }
}
