package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.DailyPerformanceStat
import com.example.cloud.GameSession
import com.example.game.UiStrings
import com.example.ui.screens.StatsFilter
import com.example.ui.theme.BlueGradientTop
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.TextDark
import com.example.ui.theme.WrongRed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

enum class WpmChartRange {
    TODAY,
    DAYS_7,
    DAYS_30,
    ALL
}

enum class WpmChartMetric {
    AVG,
    BEST
}

data class WpmChartPoint(
    val axisLabel: String,
    val detailLabel: String,
    val primaryWpm: Int,
    val secondaryWpm: Int?,
    val accuracy: Int,
    val gamesCount: Int
)

private val PeakAmber = Color(0xFFF59E0B)
private val GridLineColor = Color(0xFFE3E7EE)
private val ControlTrackBg = Color(0xFFF1F4F8)
private val InspectorBg = Color(0xFFF6F8FC)

@Composable
fun HistoricalWpmChartCard(
    strings: UiStrings,
    mergedDailyStats: List<DailyPerformanceStat>,
    todaySessionsChrono: List<GameSession>,
    selectedFilter: StatsFilter,
    activeDateKey: String,
    onButtonTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var userPickedRange by remember { mutableStateOf(false) }
    var selectedRange by remember {
        mutableStateOf(
            if (mergedDailyStats.size >= 2 || (todaySessionsChrono.isEmpty() && mergedDailyStats.isNotEmpty())) {
                WpmChartRange.DAYS_30
            } else {
                WpmChartRange.TODAY
            }
        )
    }
    var selectedMetric by remember { mutableStateOf(WpmChartMetric.AVG) }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(mergedDailyStats.size, todaySessionsChrono.size) {
        if (!userPickedRange) {
            selectedRange = if (mergedDailyStats.size >= 2 || (todaySessionsChrono.isEmpty() && mergedDailyStats.isNotEmpty())) {
                WpmChartRange.DAYS_30
            } else {
                WpmChartRange.TODAY
            }
        }
    }

    val points = remember(mergedDailyStats, todaySessionsChrono, selectedRange, selectedMetric, selectedFilter, activeDateKey) {
        buildWpmChartPoints(
            dailyStats = mergedDailyStats,
            todaySessionsChrono = todaySessionsChrono,
            range = selectedRange,
            metric = selectedMetric,
            filter = selectedFilter,
            activeDateKey = activeDateKey
        )
    }

    LaunchedEffect(selectedRange, selectedMetric, selectedFilter, points.size) {
        inspectedIndex = null
    }

    val peakWpm = remember(points) { points.maxOfOrNull { it.primaryWpm } ?: 0 }
    val avgWpm = remember(points) {
        if (points.isEmpty()) 0 else points.map { it.primaryWpm }.average().roundToInt()
    }
    val trendDelta = remember(points) { computeWpmDelta(points) }
    val deltaText = when {
        points.size < 2 -> "—"
        trendDelta > 0 -> "+$trendDelta ${strings.wpmPrefix}"
        else -> "$trendDelta ${strings.wpmPrefix}"
    }
    val deltaColor = when {
        points.size < 2 -> PendingGrey
        trendDelta >= 0 -> CorrectGreen
        else -> WrongRed
    }
    val lineColor = if (selectedRange != WpmChartRange.TODAY && selectedMetric == WpmChartMetric.BEST) {
        PeakAmber
    } else {
        BlueGradientTop
    }

    val countUnit = if (selectedRange == WpmChartRange.TODAY) strings.gamesUnit else strings.daysUnit
    val subtitleText = if (points.isEmpty()) {
        strings.noTrendDataHint
    } else {
        "${points.size} $countUnit · ${strings.peakLabel} $peakWpm · ${strings.avgLabel} $avgWpm"
    }

    GameCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wpm_history_card"),
        contentPadding = 16.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Title + trend delta badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = strings.wpmProgressTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = PendingGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                        color = deltaColor,
                        maxLines = 1
                    )
                }
            }

            // Range switcher (Today / 7D / 30D / All) — full width so 48dp targets fit on 360dp screens
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ControlTrackBg)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartSegmentChip(
                    label = strings.rangeToday,
                    selected = selectedRange == WpmChartRange.TODAY,
                    onClick = {
                        onButtonTap()
                        userPickedRange = true
                        selectedRange = WpmChartRange.TODAY
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wpm_range_today")
                )
                ChartSegmentChip(
                    label = "7D",
                    selected = selectedRange == WpmChartRange.DAYS_7,
                    onClick = {
                        onButtonTap()
                        userPickedRange = true
                        selectedRange = WpmChartRange.DAYS_7
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wpm_range_7d")
                )
                ChartSegmentChip(
                    label = "30D",
                    selected = selectedRange == WpmChartRange.DAYS_30,
                    onClick = {
                        onButtonTap()
                        userPickedRange = true
                        selectedRange = WpmChartRange.DAYS_30
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wpm_range_30d")
                )
                ChartSegmentChip(
                    label = strings.rangeAll,
                    selected = selectedRange == WpmChartRange.ALL,
                    onClick = {
                        onButtonTap()
                        userPickedRange = true
                        selectedRange = WpmChartRange.ALL
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wpm_range_all")
                )
            }

            if (selectedRange != WpmChartRange.TODAY && points.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Canvas(modifier = Modifier.size(width = 18.dp, height = 4.dp)) {
                            drawLine(
                                color = PrimaryYellow,
                                start = Offset(0f, size.height / 2f),
                                end = Offset(size.width, size.height / 2f),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                        Text(
                            text = "${strings.avgLabel}: $avgWpm ${strings.wpmPrefix}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PendingGrey,
                            maxLines = 1
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ControlTrackBg)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChartSegmentChip(
                            label = strings.avgLabel,
                            selected = selectedMetric == WpmChartMetric.AVG,
                            activeBg = BlueGradientTop,
                            activeText = Color.White,
                            horizontalPadDp = 10,
                            onClick = {
                                onButtonTap()
                                selectedMetric = WpmChartMetric.AVG
                            },
                            modifier = Modifier.testTag("wpm_metric_avg")
                        )
                        ChartSegmentChip(
                            label = strings.peakLabel,
                            selected = selectedMetric == WpmChartMetric.BEST,
                            activeBg = PeakAmber,
                            activeText = Color.White,
                            horizontalPadDp = 10,
                            onClick = {
                                onButtonTap()
                                selectedMetric = WpmChartMetric.BEST
                            },
                            modifier = Modifier.testTag("wpm_metric_best")
                        )
                    }
                }
            }

            if (points.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(InspectorBg)
                        .padding(horizontal = 14.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                        contentDescription = null,
                        tint = PendingGrey,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedRange == WpmChartRange.TODAY) {
                            strings.noGamesTodayTitle
                        } else {
                            strings.noTrendDataHint
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = PendingGrey
                    )
                }
            } else {
                // Active / latest point inspection readout strip
                val activeIdx = inspectedIndex?.coerceIn(0, points.lastIndex) ?: points.lastIndex
                val activePoint = points[activeIdx]
                val secondaryLabel = if (selectedRange == WpmChartRange.TODAY || activePoint.secondaryWpm == null) {
                    ""
                } else if (selectedMetric == WpmChartMetric.AVG) {
                    " · ${strings.peakLabel} ${activePoint.secondaryWpm}"
                } else {
                    " · ${strings.avgLabel} ${activePoint.secondaryWpm}"
                }
                val gamesSuffix = if (selectedRange == WpmChartRange.TODAY) {
                    ""
                } else {
                    " · ${activePoint.gamesCount} ${strings.gamesUnit}"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(InspectorBg)
                        .border(1.dp, GridLineColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(lineColor)
                        )
                        Text(
                            text = "${activePoint.detailLabel}: ${activePoint.primaryWpm} ${strings.wpmPrefix}$secondaryLabel · ${activePoint.accuracy}%$gamesSuffix",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (points.size >= 2 && inspectedIndex == null) {
                        Text(
                            text = strings.tapInspectHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = PendingGrey,
                            fontSize = 10.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }

                // Native Canvas smooth cubic-bezier line & area chart
                val (minTick, maxTick) = remember(points) { computeYAxisBounds(points) }
                val span = (maxTick - minTick).coerceAtLeast(20).toFloat()
                val peakIdx = remember(points) {
                    if (points.size < 2) -1 else points.indices.maxByOrNull { points[it].primaryWpm } ?: -1
                }
                val tickLabels = remember(minTick, maxTick) {
                    val step = (maxTick - minTick) / 3f
                    listOf(
                        maxTick.toString(),
                        (minTick + step * 2f).roundToInt().toString(),
                        (minTick + step).roundToInt().toString(),
                        minTick.toString()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .height(154.dp)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        tickLabels.forEach { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = PendingGrey,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(154.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .pointerInput(points) {
                                detectTapGestures { offset ->
                                    val hit = nearestPointIndex(offset.x, size.width.toFloat(), points.size)
                                    inspectedIndex = if (inspectedIndex == hit) null else hit
                                }
                            }
                            .pointerInput(points) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    inspectedIndex = nearestPointIndex(change.position.x, size.width.toFloat(), points.size)
                                }
                            }
                            .testTag("wpm_history_canvas")
                    ) {
                        val padX = 8.dp.toPx()
                        val padY = 8.dp.toPx()
                        val plotW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val plotH = (size.height - padY * 2f).coerceAtLeast(1f)
                        val dashGrid = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        val dashAvg = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

                        // Horizontal dashed gridlines
                        for (i in 0..3) {
                            val y = padY + (i / 3f) * plotH
                            drawLine(
                                color = GridLineColor,
                                start = Offset(padX, y),
                                end = Offset(padX + plotW, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = dashGrid
                            )
                        }

                        // Compute point coordinates
                        val coords = points.mapIndexed { idx, pt ->
                            val x = if (points.size == 1) {
                                padX + plotW / 2f
                            } else {
                                padX + (idx.toFloat() / (points.size - 1)) * plotW
                            }
                            val norm = ((pt.primaryWpm - minTick) / span).coerceIn(0f, 1f)
                            val y = padY + plotH - norm * plotH
                            Offset(x, y)
                        }

                        // Dashed average WPM reference line
                        val avgNorm = ((avgWpm - minTick) / span).coerceIn(0f, 1f)
                        val avgY = padY + plotH - avgNorm * plotH
                        drawLine(
                            color = PrimaryYellow.copy(alpha = 0.85f),
                            start = Offset(padX, avgY),
                            end = Offset(padX + plotW, avgY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dashAvg
                        )

                        if (coords.size >= 2) {
                            val linePath = Path()
                            val areaPath = Path()
                            linePath.moveTo(coords[0].x, coords[0].y)
                            areaPath.moveTo(coords[0].x, padY + plotH)
                            areaPath.lineTo(coords[0].x, coords[0].y)

                            for (i in 1 until coords.size) {
                                val prev = coords[i - 1]
                                val curr = coords[i]
                                val midX = (prev.x + curr.x) / 2f
                                linePath.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                                areaPath.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                            areaPath.lineTo(coords.last().x, padY + plotH)
                            areaPath.close()

                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        lineColor.copy(alpha = 0.30f),
                                        lineColor.copy(alpha = 0.02f)
                                    ),
                                    startY = padY,
                                    endY = padY + plotH
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = lineColor,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        // Vertical guide line for inspected point
                        val guidePoint = coords[activeIdx]
                        if (inspectedIndex != null || coords.size == 1) {
                            drawLine(
                                color = lineColor.copy(alpha = 0.35f),
                                start = Offset(guidePoint.x, padY),
                                end = Offset(guidePoint.x, padY + plotH),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = dashGrid
                            )
                        }

                        // Dots (thin out if dense)
                        val showAllDots = coords.size <= 24
                        coords.forEachIndexed { idx, p ->
                            val isSelected = idx == activeIdx
                            val isPeak = idx == peakIdx
                            val isEdge = idx == 0 || idx == coords.lastIndex
                            if (!showAllDots && !isSelected && !isPeak && !isEdge) return@forEachIndexed

                            if (isPeak && !isSelected) {
                                drawCircle(
                                    color = PrimaryYellow.copy(alpha = 0.38f),
                                    radius = 7.dp.toPx(),
                                    center = p
                                )
                            }
                            if (isSelected) {
                                drawCircle(
                                    color = lineColor.copy(alpha = 0.22f),
                                    radius = 10.dp.toPx(),
                                    center = p
                                )
                                drawCircle(color = lineColor, radius = 6.dp.toPx(), center = p)
                                drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = p)
                            } else {
                                val dotColor = if (isPeak) PeakAmber else lineColor
                                drawCircle(color = dotColor, radius = 3.8.dp.toPx(), center = p)
                                drawCircle(color = Color.White, radius = 1.7.dp.toPx(), center = p)
                            }
                        }
                    }
                }

                // Evenly spaced X-axis labels
                val axisLabels = remember(points) { pickAxisLabels(points, maxLabels = 4) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 26.dp, end = 4.dp),
                    horizontalArrangement = if (axisLabels.size == 1) {
                        Arrangement.Center
                    } else {
                        Arrangement.SpaceBetween
                    }
                ) {
                    axisLabels.forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = PendingGrey,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartSegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeBg: Color = PrimaryYellow,
    activeText: Color = TextDark,
    horizontalPadDp: Int = 6
) {
    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        animationSpec = tween(durationMillis = 160),
        label = "chart_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeText else PendingGrey,
        animationSpec = tween(durationMillis = 160),
        label = "chart_chip_fg"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f, onClick = onClick)
            .background(bg)
            .padding(horizontal = horizontalPadDp.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun buildWpmChartPoints(
    dailyStats: List<DailyPerformanceStat>,
    todaySessionsChrono: List<GameSession>,
    range: WpmChartRange,
    metric: WpmChartMetric,
    filter: StatsFilter,
    activeDateKey: String
): List<WpmChartPoint> {
    if (range == WpmChartRange.TODAY) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val recent = todaySessionsChrono.takeLast(40)
        return recent.mapIndexed { idx, session ->
            val timeStr = session.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "#${idx + 1}"
            WpmChartPoint(
                axisLabel = timeStr,
                detailLabel = "#${idx + 1} · $timeStr",
                primaryWpm = session.wpm.toInt(),
                secondaryWpm = null,
                accuracy = session.accuracy.toInt(),
                gamesCount = 1
            )
        }
    }

    val cutoff = when (range) {
        WpmChartRange.DAYS_7 -> shiftDateKey(activeDateKey, -6)
        WpmChartRange.DAYS_30 -> shiftDateKey(activeDateKey, -29)
        WpmChartRange.ALL -> ""
        WpmChartRange.TODAY -> activeDateKey
    }

    val filtered = dailyStats
        .asSequence()
        .filter { cutoff.isEmpty() || it.dateKey >= cutoff }
        .sortedBy { it.dateKey }
        .mapNotNull { stat ->
            val games: Int
            val avg: Int
            val best: Int
            val acc: Int
            when (filter) {
                StatsFilter.ALL -> {
                    games = stat.games.toInt()
                    avg = stat.avgWpm()
                    best = stat.bestWpm.toInt()
                    acc = stat.avgAccuracy()
                }
                StatsFilter.NORMAL -> {
                    games = stat.normalGames.toInt()
                    avg = stat.normalAvgWpm()
                    best = stat.normalBestWpm.toInt()
                    acc = stat.normalAvgAccuracy()
                }
                StatsFilter.VERY_FAST -> {
                    games = stat.veryFastGames.toInt()
                    avg = stat.veryFastAvgWpm()
                    best = stat.veryFastBestWpm.toInt()
                    acc = stat.veryFastAvgAccuracy()
                }
            }
            if (games <= 0) {
                null
            } else {
                val shortDate = formatShortDateKey(stat.dateKey)
                val primary = if (metric == WpmChartMetric.AVG) avg else best
                val secondary = if (metric == WpmChartMetric.AVG) best else avg
                WpmChartPoint(
                    axisLabel = shortDate,
                    detailLabel = shortDate,
                    primaryWpm = primary,
                    secondaryWpm = secondary,
                    accuracy = acc,
                    gamesCount = games
                )
            }
        }
        .toList()

    return filtered
}

internal fun computeWpmDelta(points: List<WpmChartPoint>): Int {
    if (points.size < 2) return 0
    val mid = points.size / 2
    val firstAvg = points.subList(0, mid).map { it.primaryWpm }.average()
    val secondAvg = points.subList(mid, points.size).map { it.primaryWpm }.average()
    return (secondAvg - firstAvg).roundToInt()
}

private fun computeYAxisBounds(points: List<WpmChartPoint>): Pair<Int, Int> {
    val rawMin = points.minOfOrNull { it.primaryWpm } ?: 0
    val rawMax = points.maxOfOrNull { it.primaryWpm } ?: 60
    val rawSpan = (rawMax - rawMin).coerceAtLeast(15)
    val pad = (rawSpan * 0.20f).roundToInt().coerceAtLeast(5)
    val step = if (rawMax >= 120) 10 else 5
    val minTick = (floor((rawMin - pad).toDouble() / step) * step).toInt().coerceAtLeast(0)
    var maxTick = (ceil((rawMax + pad).toDouble() / step) * step).toInt().coerceAtLeast(minTick + 20)
    // Make divisible by 3 or keep clean integer spacing
    val remainder = (maxTick - minTick) % 3
    if (remainder != 0) maxTick += (3 - remainder)
    return minTick to maxTick
}

private fun nearestPointIndex(x: Float, width: Float, count: Int): Int {
    if (count <= 1 || width <= 0f) return 0
    val frac = (x / width).coerceIn(0f, 1f)
    return (frac * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private fun pickAxisLabels(points: List<WpmChartPoint>, maxLabels: Int): List<String> {
    if (points.isEmpty()) return emptyList()
    if (points.size <= maxLabels) return points.map { it.axisLabel }
    val step = (points.lastIndex).toFloat() / (maxLabels - 1)
    return List(maxLabels) { i ->
        val idx = (i * step).roundToInt().coerceIn(0, points.lastIndex)
        points[idx].axisLabel
    }
}

internal fun shiftDateKey(dateKey: String, deltaDays: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return try {
        val parsed = fmt.parse(dateKey) ?: return ""
        val cal = Calendar.getInstance(Locale.US).apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        fmt.format(cal.time)
    } catch (_: Throwable) {
        ""
    }
}

internal fun formatShortDateKey(dateKey: String): String {
    val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val outFmt = SimpleDateFormat("MMM d", Locale.getDefault())
    return try {
        val parsed = inFmt.parse(dateKey) ?: Date()
        outFmt.format(parsed)
    } catch (_: Throwable) {
        dateKey
    }
}
