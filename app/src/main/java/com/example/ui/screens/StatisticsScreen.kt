package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.CloudRepository
import com.example.cloud.DailyPerformanceStat
import com.example.cloud.GameSession
import com.example.cloud.UiState
import com.example.cloud.UserStatsSummary
import com.example.game.AppLanguage
import com.example.game.GradeLetter
import com.example.game.Mode
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.GameCard
import com.example.ui.components.HistoricalWpmChartCard
import com.example.ui.components.formatShortDateKey
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.BlueGradientTop
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.GradeGrey
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.LocalPageFontFamily
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.resolvedPrimaryColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class StatsFilter {
    ALL,
    NORMAL,
    VERY_FAST
}

private data class AccuracyTrendPoint(
    val label: String,
    val accuracy: Int
)

private data class ComputedStatsOverview(
    val bestWpm: Int,
    val avgWpm: Int,
    val totalGames: Int,
    val avgAccuracy: Int,
    val bestAccuracy: Int,
    val totalLetters: Long,
    val bestLetters: Int,
    val normalGames: Int,
    val veryFastGames: Int
)

@Composable
fun StatisticsScreen(
    strings: UiStrings,
    summaryState: UiState<UserStatsSummary?>,
    sessionsState: UiState<List<GameSession>>,
    dailyStatsState: UiState<List<DailyPerformanceStat>>,
    activeDateKey: String,
    onButtonTap: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedFilter by remember { mutableStateOf(StatsFilter.ALL) }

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
                    .testTag("stats_back_button")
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
                    imageVector = Icons.Rounded.Insights,
                    contentDescription = strings.statistics,
                    tint = PrimaryYellow,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = strings.statistics,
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
                    .testTag("stats_sign_out_button")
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

        // Filter switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StatsFilterTab(
                label = strings.allModes,
                selected = selectedFilter == StatsFilter.ALL,
                onClick = {
                    onButtonTap()
                    selectedFilter = StatsFilter.ALL
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("stats_tab_all")
            )
            StatsFilterTab(
                label = strings.normalMode,
                selected = selectedFilter == StatsFilter.NORMAL,
                onClick = {
                    onButtonTap()
                    selectedFilter = StatsFilter.NORMAL
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("stats_tab_normal")
            )
            StatsFilterTab(
                label = strings.veryFastMode,
                selected = selectedFilter == StatsFilter.VERY_FAST,
                onClick = {
                    onButtonTap()
                    selectedFilter = StatsFilter.VERY_FAST
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("stats_tab_veryfast")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (summaryState is UiState.Loading || sessionsState is UiState.Loading || dailyStatsState is UiState.Loading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryYellow)
            }
        } else if (summaryState is UiState.Error || sessionsState is UiState.Error || dailyStatsState is UiState.Error) {
            val errMsg = (summaryState as? UiState.Error)?.message
                ?: (sessionsState as? UiState.Error)?.message
                ?: (dailyStatsState as? UiState.Error)?.message
                ?: "Failed to load statistics"
            GameCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp) {
                Text(
                    text = errMsg,
                    style = MaterialTheme.typography.bodyLarge,
                    color = WrongRed
                )
            }
        } else {
            val summary = (summaryState as? UiState.Success)?.data
            val allSessionsDesc = (sessionsState as? UiState.Success)?.data.orEmpty()
            val dailyStats = (dailyStatsState as? UiState.Success)?.data.orEmpty()
            val mergedDailyStats = remember(dailyStats, allSessionsDesc, activeDateKey) {
                if (allSessionsDesc.isEmpty() || dailyStats.any { it.dateKey == activeDateKey }) {
                    dailyStats
                } else {
                    (dailyStats + CloudRepository.aggregateDailyStat("", activeDateKey, allSessionsDesc))
                        .sortedBy { it.dateKey }
                }
            }
            val filteredSessionsDesc = remember(allSessionsDesc, selectedFilter) {
                when (selectedFilter) {
                    StatsFilter.ALL -> allSessionsDesc
                    StatsFilter.NORMAL -> allSessionsDesc.filter { it.mode == Mode.NORMAL.name }
                    StatsFilter.VERY_FAST -> allSessionsDesc.filter { it.mode == Mode.VERY_FAST.name }
                }
            }
            val chronologicalSessions = remember(filteredSessionsDesc) {
                filteredSessionsDesc.reversed()
            }
            val accuracyPointsAndUnit = remember(mergedDailyStats, chronologicalSessions, selectedFilter) {
                val dailyPoints = mergedDailyStats.mapNotNull { stat ->
                    when (selectedFilter) {
                        StatsFilter.ALL -> if (stat.games > 0L) AccuracyTrendPoint(formatShortDateKey(stat.dateKey), stat.avgAccuracy()) else null
                        StatsFilter.NORMAL -> if (stat.normalGames > 0L) AccuracyTrendPoint(formatShortDateKey(stat.dateKey), stat.normalAvgAccuracy()) else null
                        StatsFilter.VERY_FAST -> if (stat.veryFastGames > 0L) AccuracyTrendPoint(formatShortDateKey(stat.dateKey), stat.veryFastAvgAccuracy()) else null
                    }
                }
                if (dailyPoints.size >= 2) {
                    dailyPoints to true
                } else {
                    chronologicalSessions.map {
                        AccuracyTrendPoint(formatSessionTime(it.createdAt?.toDate()), it.accuracy.toInt())
                    } to false
                }
            }

            val overview = remember(summary, mergedDailyStats, filteredSessionsDesc, selectedFilter) {
                if (selectedFilter == StatsFilter.ALL && summary != null && summary.totalGames > 0L) {
                    val gamesInt = summary.totalGames.toInt().coerceAtLeast(1)
                    ComputedStatsOverview(
                        bestWpm = summary.bestWpm.toInt(),
                        avgWpm = (summary.sumWpm.toDouble() / gamesInt).roundToInt(),
                        totalGames = summary.totalGames.toInt(),
                        avgAccuracy = (summary.sumAccuracy.toDouble() / gamesInt).roundToInt(),
                        bestAccuracy = summary.bestAccuracy.toInt(),
                        totalLetters = summary.totalLetters,
                        bestLetters = summary.bestLetters.toInt(),
                        normalGames = summary.normalGames.toInt(),
                        veryFastGames = summary.veryFastGames.toInt()
                    )
                } else if (selectedFilter == StatsFilter.NORMAL && mergedDailyStats.any { it.normalGames > 0L }) {
                    val games = mergedDailyStats.sumOf { it.normalGames }.toInt().coerceAtLeast(1)
                    val sumWpm = mergedDailyStats.sumOf { it.normalSumWpm }
                    val sumAcc = mergedDailyStats.sumOf { it.normalSumAccuracy }
                    val bestAcc = maxOf(
                        mergedDailyStats.filter { it.normalGames > 0L }.maxOfOrNull { it.normalAvgAccuracy() } ?: 0,
                        filteredSessionsDesc.maxOfOrNull { it.accuracy.toInt() } ?: 0
                    )
                    ComputedStatsOverview(
                        bestWpm = mergedDailyStats.maxOfOrNull { it.normalBestWpm.toInt() } ?: 0,
                        avgWpm = (sumWpm.toDouble() / games).roundToInt(),
                        totalGames = maxOf(games, summary?.normalGames?.toInt() ?: 0),
                        avgAccuracy = (sumAcc.toDouble() / games).roundToInt(),
                        bestAccuracy = bestAcc,
                        totalLetters = filteredSessionsDesc.sumOf { it.letters },
                        bestLetters = filteredSessionsDesc.maxOfOrNull { it.letters.toInt() } ?: 0,
                        normalGames = maxOf(games, summary?.normalGames?.toInt() ?: 0),
                        veryFastGames = 0
                    )
                } else if (selectedFilter == StatsFilter.VERY_FAST && mergedDailyStats.any { it.veryFastGames > 0L }) {
                    val games = mergedDailyStats.sumOf { it.veryFastGames }.toInt().coerceAtLeast(1)
                    val sumWpm = mergedDailyStats.sumOf { it.veryFastSumWpm }
                    val sumAcc = mergedDailyStats.sumOf { it.veryFastSumAccuracy }
                    val bestAcc = maxOf(
                        mergedDailyStats.filter { it.veryFastGames > 0L }.maxOfOrNull { it.veryFastAvgAccuracy() } ?: 0,
                        filteredSessionsDesc.maxOfOrNull { it.accuracy.toInt() } ?: 0
                    )
                    ComputedStatsOverview(
                        bestWpm = mergedDailyStats.maxOfOrNull { it.veryFastBestWpm.toInt() } ?: 0,
                        avgWpm = (sumWpm.toDouble() / games).roundToInt(),
                        totalGames = maxOf(games, summary?.veryFastGames?.toInt() ?: 0),
                        avgAccuracy = (sumAcc.toDouble() / games).roundToInt(),
                        bestAccuracy = bestAcc,
                        totalLetters = filteredSessionsDesc.sumOf { it.letters },
                        bestLetters = filteredSessionsDesc.maxOfOrNull { it.letters.toInt() } ?: 0,
                        normalGames = 0,
                        veryFastGames = maxOf(games, summary?.veryFastGames?.toInt() ?: 0)
                    )
                } else {
                    val count = filteredSessionsDesc.size
                    val fallbackGames = when (selectedFilter) {
                        StatsFilter.NORMAL -> maxOf(count, summary?.normalGames?.toInt() ?: 0)
                        StatsFilter.VERY_FAST -> maxOf(count, summary?.veryFastGames?.toInt() ?: 0)
                        StatsFilter.ALL -> count
                    }
                    ComputedStatsOverview(
                        bestWpm = filteredSessionsDesc.maxOfOrNull { it.wpm.toInt() } ?: 0,
                        avgWpm = if (count == 0) 0 else filteredSessionsDesc.map { it.wpm }.average().roundToInt(),
                        totalGames = fallbackGames,
                        avgAccuracy = if (count == 0) 0 else filteredSessionsDesc.map { it.accuracy }.average().roundToInt(),
                        bestAccuracy = filteredSessionsDesc.maxOfOrNull { it.accuracy.toInt() } ?: 0,
                        totalLetters = filteredSessionsDesc.sumOf { it.letters },
                        bestLetters = filteredSessionsDesc.maxOfOrNull { it.letters.toInt() } ?: 0,
                        normalGames = if (selectedFilter == StatsFilter.NORMAL) fallbackGames else filteredSessionsDesc.count { it.mode == Mode.NORMAL.name },
                        veryFastGames = if (selectedFilter == StatsFilter.VERY_FAST) fallbackGames else filteredSessionsDesc.count { it.mode == Mode.VERY_FAST.name }
                    )
                }
            }

            if (overview.totalGames == 0 && filteredSessionsDesc.isEmpty()) {
                GameCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_empty_card"),
                    contentPadding = 24.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                            contentDescription = strings.statistics,
                            tint = PrimaryYellow,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = strings.statsEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = strings.statsEmptyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PendingGrey
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // KPI Row 1: Historical Best WPM + Total Games Played
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatKpiCard(
                                title = strings.bestWpmLabel,
                                value = "${overview.bestWpm}",
                                subtitle = "${strings.avgWpmLabel}: ${overview.avgWpm}",
                                icon = Icons.Rounded.Bolt,
                                accentColor = PrimaryYellow,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_best_wpm")
                            )
                            StatKpiCard(
                                title = strings.totalGamesLabel,
                                value = "${overview.totalGames}",
                                subtitle = "${overview.normalGames} ${strings.normalMode} · ${overview.veryFastGames} ${strings.veryFastMode}",
                                icon = Icons.Rounded.SportsScore,
                                accentColor = BlueGradientTop,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_total_games")
                            )
                        }
                    }

                    // KPI Row 2: Average Accuracy + Total Letters
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatKpiCard(
                                title = strings.avgAccuracyLabel,
                                value = "${overview.avgAccuracy}%",
                                subtitle = "${strings.bestAccuracyLabel}: ${overview.bestAccuracy}%",
                                icon = Icons.Rounded.CheckCircle,
                                accentColor = CorrectGreen,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_avg_accuracy")
                            )
                            StatKpiCard(
                                title = strings.totalLettersLabel,
                                value = formatCompactCount(overview.totalLetters),
                                subtitle = "${strings.bestLettersLabel}: ${overview.bestLetters}",
                                icon = Icons.Rounded.Keyboard,
                                accentColor = Color(0xFF7E57C2),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kpi_total_letters")
                            )
                        }
                    }

                    // Historical WPM Progress Over Time (Native Canvas)
                    item {
                        HistoricalWpmChartCard(
                            strings = strings,
                            mergedDailyStats = mergedDailyStats,
                            todaySessionsChrono = chronologicalSessions,
                            selectedFilter = selectedFilter,
                            activeDateKey = activeDateKey,
                            onButtonTap = onButtonTap
                        )
                    }

                    // Accuracy Trend Over Time Chart (backed by persistent daily_stats across days)
                    item {
                        AccuracyTrendCard(
                            strings = strings,
                            points = accuracyPointsAndUnit.first,
                            isDailySeries = accuracyPointsAndUnit.second
                        )
                    }

                    // Recent Runs Header + daily midnight reset badge
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.recentRunsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextOnBlue
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = PrimaryYellow,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.resetsAtMidnightTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextOnBlue,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Today's Recent Runs List (automatically purged daily at midnight 12:00 AM)
                    if (filteredSessionsDesc.isEmpty()) {
                        item {
                            GameCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recent_games_empty_today_card"),
                                contentPadding = 18.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(BlueGradientTop.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = BlueGradientTop,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = strings.noGamesTodayTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                        Text(
                                            text = strings.noGamesTodayBody,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PendingGrey
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredSessionsDesc.take(30), key = { it.id }) { session ->
                            RecentSessionRow(session = session, strings = strings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    GameCard(
        modifier = modifier,
        contentPadding = 14.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = PendingGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = LocalPageFontFamily.current,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = TextDark
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = PendingGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AccuracyTrendCard(
    strings: UiStrings,
    points: List<AccuracyTrendPoint>,
    isDailySeries: Boolean
) {
    val latestAcc = points.lastOrNull()?.accuracy ?: 0
    val trendDelta = remember(points) {
        if (points.size < 2) {
            0
        } else {
            val mid = points.size / 2
            val firstHalf = points.subList(0, mid).map { it.accuracy }.average()
            val secondHalf = points.subList(mid, points.size).map { it.accuracy }.average()
            (secondHalf - firstHalf).roundToInt()
        }
    }
    val deltaText = when {
        points.size < 2 -> "—"
        trendDelta > 0 -> "+$trendDelta%"
        else -> "$trendDelta%"
    }
    val deltaColor = when {
        points.size < 2 -> PendingGrey
        trendDelta >= 0 -> CorrectGreen
        else -> WrongRed
    }
    val unitLabel = if (isDailySeries) strings.daysUnit else strings.gamesUnit

    GameCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("accuracy_trend_card"),
        contentPadding = 16.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.accuracyTrendTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    if (points.isNotEmpty()) {
                        Text(
                            text = "${points.size} $unitLabel · $latestAcc%",
                            style = MaterialTheme.typography.labelSmall,
                            color = PendingGrey
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(deltaColor.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = deltaColor
                    )
                }
            }

            if (points.size < 2) {
                Text(
                    text = strings.noTrendDataHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PendingGrey,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val values = points.map { it.accuracy.toFloat().coerceIn(0f, 100f) }
                val minVal = (values.minOrNull()?.minus(10f) ?: 0f).coerceIn(0f, 80f)
                val maxVal = 100f
                val span = (maxVal - minVal).coerceAtLeast(20f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .height(140.dp)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("100%", style = MaterialTheme.typography.labelSmall, color = PendingGrey, fontSize = 10.sp)
                        Text("${((minVal + maxVal) / 2f).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = PendingGrey, fontSize = 10.sp)
                        Text("${minVal.roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = PendingGrey, fontSize = 10.sp)
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(140.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = frac * h
                            drawLine(
                                color = Color(0xFFE0E0E0),
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        }

                        val pts = values.mapIndexed { i, v ->
                            val x = if (values.size == 1) w / 2f else (i.toFloat() / (values.size - 1)) * w
                            val norm = ((v - minVal) / span).coerceIn(0f, 1f)
                            val y = h - norm * h
                            Offset(x, y)
                        }

                        val linePath = Path()
                        val areaPath = Path()
                        pts.forEachIndexed { idx, p ->
                            if (idx == 0) {
                                linePath.moveTo(p.x, p.y)
                                areaPath.moveTo(p.x, h)
                                areaPath.lineTo(p.x, p.y)
                            } else {
                                linePath.lineTo(p.x, p.y)
                                areaPath.lineTo(p.x, p.y)
                            }
                        }
                        areaPath.lineTo(pts.last().x, h)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    CorrectGreen.copy(alpha = 0.28f),
                                    CorrectGreen.copy(alpha = 0.02f)
                                )
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = CorrectGreen,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        pts.forEachIndexed { idx, p ->
                            val isLast = idx == pts.lastIndex
                            val outerRadius = if (isLast) 5.5.dp.toPx() else 3.5.dp.toPx()
                            drawCircle(color = CorrectGreen, radius = outerRadius, center = p)
                            drawCircle(color = Color.White, radius = outerRadius * 0.45f, center = p)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = points.first().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = PendingGrey
                    )
                    Text(
                        text = points.last().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = PendingGrey
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentSessionRow(
    session: GameSession,
    strings: UiStrings
) {
    val gradeEnum = GradeLetter.entries.firstOrNull { it.name == session.grade } ?: GradeLetter.F
    val gradeColor = when (gradeEnum) {
        GradeLetter.S -> PrimaryYellow
        GradeLetter.A -> CorrectGreen
        GradeLetter.B -> BlueGradientTop
        GradeLetter.C, GradeLetter.D -> GradeGrey
        GradeLetter.F -> WrongRed
    }
    val modeLabel = when (session.mode) {
        Mode.VERY_FAST.name -> strings.veryFastMode
        Mode.DAILY_CHALLENGE.name -> strings.dailyMode
        else -> strings.normalMode
    }
    val flag = AppLanguage.fromCode(session.language).flag
    val dateLabel = formatSessionTime(session.createdAt?.toDate())

    GameCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$flag $modeLabel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    if (session.customPack) {
                        Text(
                            text = strings.activePackPrefix,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BlueGradientTop
                        )
                    } else if (session.custom) {
                        Text(
                            text = strings.customSettingsTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = PendingGrey
                        )
                    }
                }
                Text(
                    text = "${session.wpm} ${strings.wpmPrefix} · ${session.accuracy}% · ${session.letters} ${strings.lettersUnit} · $dateLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PendingGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = gradeEnum.name,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = LocalPageFontFamily.current,
                fontWeight = FontWeight.Bold,
                color = gradeColor,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

@Composable
private fun StatsFilterTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppCustomization.current.resolvedPrimaryColor()
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "stats_tab_bg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) accent.autoContrastContentColor() else TextOnBlue,
        animationSpec = tween(durationMillis = 180),
        label = "stats_tab_text"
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
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatSessionTime(date: Date?): String {
    if (date == null) return "—"
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}

private fun formatCompactCount(value: Long): String {
    return when {
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 10_000L -> String.format(Locale.US, "%.1fk", value / 1_000.0)
        else -> value.toString()
    }
}
