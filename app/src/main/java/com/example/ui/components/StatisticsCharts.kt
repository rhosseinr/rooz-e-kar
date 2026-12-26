package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.screens.DailyTaskStat
import com.example.ui.screens.ListStatBreakdown
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CompletionDonutChart(
    completed: Int,
    pending: Int,
    completedColor: Color,
    pendingColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    strokeWidth: Dp = 14.dp,
) {
    val total = completed + pending
    val targetCompletedFraction = if (total == 0) 0f else completed.toFloat() / total.toFloat()
    val targetPendingFraction = if (total == 0) 0f else pending.toFloat() / total.toFloat()

    var reveal by remember { mutableStateOf(false) }
    LaunchedEffect(completed, pending) { reveal = true }

    val animatedCompleted by animateFloatAsState(
        targetValue = if (reveal) targetCompletedFraction else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "donutCompletedSweep",
    )
    val animatedPending by animateFloatAsState(
        targetValue = if (reveal) targetPendingFraction else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "donutPendingSweep",
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val percentText = "${(targetCompletedFraction * 100f).roundToInt().toPersianDigits()}٪"

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "نرخ انجام کارها $percentText"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Base track ring
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            if (total > 0) {
                val gapDegrees = if (completed > 0 && pending > 0) 5f else 0f
                val completedSweep = (animatedCompleted * 360f - gapDegrees).coerceAtLeast(0f)
                val pendingSweep = (animatedPending * 360f - gapDegrees).coerceAtLeast(0f)

                if (animatedPending > 0f && pendingSweep > 0f) {
                    drawArc(
                        color = pendingColor,
                        startAngle = -90f + animatedCompleted * 360f + gapDegrees / 2f,
                        sweepAngle = pendingSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
                if (animatedCompleted > 0f && completedSweep > 0f) {
                    drawArc(
                        color = completedColor,
                        startAngle = -90f + gapDegrees / 2f,
                        sweepAngle = completedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = percentText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "نرخ انجام",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun WeeklyGroupedBarChart(
    days: List<DailyTaskStat>,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    completedColor: Color,
    pendingColor: Color,
    modifier: Modifier = Modifier,
) {
    val rawMax = remember(days) {
        max(1, days.maxOfOrNull { max(it.completedCount, it.pendingCount) } ?: 1)
    }
    val yMax = remember(rawMax) {
        when {
            rawMax <= 2 -> 2
            rawMax <= 4 -> 4
            rawMax % 2 == 0 -> rawMax
            else -> rawMax + 1
        }
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val selectedBgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    val todayHighlightColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)

    var reveal by remember(days) { mutableStateOf(false) }
    LaunchedEffect(days) { reveal = true }

    val animProgress by animateFloatAsState(
        targetValue = if (reveal) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "barChartProgress",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            // Y-axis ticks on start side (right side in RTL)
            Column(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .padding(top = 6.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = yMax.toPersianDigits(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = (yMax / 2).toPersianDigits(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "۰",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Chart area with dashed grid + clickable day columns
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp),
                ) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    val levels = listOf(0f, 0.5f, 1f)
                    levels.forEach { frac ->
                        val y = size.height * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = if (frac == 1f) 1.5.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (frac == 1f) null else dash,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    days.forEach { day ->
                        val isSelected = day.dayIndex == selectedDayIndex
                        val completedFrac = (day.completedCount.toFloat() / yMax.toFloat()) * animProgress
                        val pendingFrac = (day.pendingCount.toFloat() / yMax.toFloat()) * animProgress

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> selectedBgColor
                                        day.isToday -> todayHighlightColor
                                        else -> Color.Transparent
                                    },
                                )
                                .semantics {
                                    selected = isSelected
                                    contentDescription = "${day.fullLabelFa}: ${day.completedCount.toPersianDigits()} انجام‌شده و ${day.pendingCount.toPersianDigits()} در انتظار"
                                }
                                .clickable(
                                    role = Role.Tab,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onSelectDay(day.dayIndex) }
                                .testTag("stats_bar_day_${day.dayIndex}"),
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                            ) {
                                val barWidth = (size.width * 0.30f).coerceIn(6.dp.toPx(), 14.dp.toPx())
                                val gap = 3.dp.toPx()
                                val totalPairWidth = barWidth * 2 + gap
                                val startX = (size.width - totalPairWidth) / 2f
                                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                                // Completed bar
                                val completedH = (size.height * completedFrac)
                                    .let { if (day.completedCount > 0) max(it, 6.dp.toPx()) else 0f }
                                if (completedH > 0f) {
                                    drawRoundRect(
                                        color = completedColor,
                                        topLeft = Offset(startX, size.height - completedH),
                                        size = Size(barWidth, completedH),
                                        cornerRadius = corner,
                                    )
                                }

                                // Pending bar
                                val pendingH = (size.height * pendingFrac)
                                    .let { if (day.pendingCount > 0) max(it, 6.dp.toPx()) else 0f }
                                if (pendingH > 0f) {
                                    drawRoundRect(
                                        color = pendingColor,
                                        topLeft = Offset(startX + barWidth + gap, size.height - pendingH),
                                        size = Size(barWidth, pendingH),
                                        cornerRadius = corner,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // X-axis weekday labels aligned with columns
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp),
        ) {
            days.forEach { day ->
                val isSelected = day.dayIndex == selectedDayIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDay(day.dayIndex) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = day.shortLabelFa,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            day.isToday -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    day.isToday -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                    else -> Color.Transparent
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyTrendAreaChart(
    days: List<DailyTaskStat>,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    completedColor: Color,
    pendingColor: Color,
    modifier: Modifier = Modifier,
) {
    val rawMax = remember(days) {
        max(1, days.maxOfOrNull { max(it.completedCount, it.pendingCount) } ?: 1)
    }
    val yMax = remember(rawMax) {
        when {
            rawMax <= 2 -> 2
            rawMax <= 4 -> 4
            rawMax % 2 == 0 -> rawMax
            else -> rawMax + 1
        }
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val surfaceHole = MaterialTheme.colorScheme.surfaceContainerLow

    var reveal by remember(days) { mutableStateOf(false) }
    LaunchedEffect(days) { reveal = true }
    val animProgress by animateFloatAsState(
        targetValue = if (reveal) 1f else 0f,
        animationSpec = tween(durationMillis = 520),
        label = "trendReveal",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .padding(top = 6.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(yMax.toPersianDigits(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text((yMax / 2).toPersianDigits(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("۰", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 12.dp),
                ) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = size.height * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = if (frac == 1f) 1.5.dp.toPx() else 1.dp.toPx(),
                            pathEffect = if (frac == 1f) null else dash,
                        )
                    }

                    if (days.size < 2) return@Canvas
                    val stepX = size.width / days.size.toFloat()

                    fun buildPoints(selector: (DailyTaskStat) -> Int): List<Offset> =
                        days.mapIndexed { i, day ->
                            // Order matches RTL columns visually: index 0 on the right
                            val x = size.width - (stepX * i + stepX / 2f)
                            val frac = (selector(day).toFloat() / yMax.toFloat()) * animProgress
                            val y = size.height * (1f - frac)
                            Offset(x, y)
                        }

                    fun drawSmoothSeries(points: List<Offset>, color: Color) {
                        val linePath = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.lastIndex) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(points.last().x, size.height)
                            lineTo(points.first().x, size.height)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(color.copy(alpha = 0.24f), Color.Transparent),
                                startY = 0f,
                                endY = size.height,
                            ),
                        )
                        drawPath(
                            path = linePath,
                            color = color,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        points.forEachIndexed { idx, pt ->
                            val isSel = idx == selectedDayIndex
                            val outerRadius = if (isSel) 6.5.dp.toPx() else 4.dp.toPx()
                            drawCircle(color = surfaceHole, radius = outerRadius + 1.5.dp.toPx(), center = pt)
                            drawCircle(color = color, radius = outerRadius, center = pt)
                        }
                    }

                    val pendingPoints = buildPoints { it.pendingCount }
                    val completedPoints = buildPoints { it.completedCount }

                    if (selectedDayIndex in days.indices) {
                        val guideX = completedPoints[selectedDayIndex].x
                        drawLine(
                            color = completedColor.copy(alpha = 0.35f),
                            start = Offset(guideX, 0f),
                            end = Offset(guideX, size.height),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dash,
                        )
                    }

                    drawSmoothSeries(pendingPoints, pendingColor)
                    drawSmoothSeries(completedPoints, completedColor)
                }

                // Transparent clickable overlay columns matching RTL order
                Row(modifier = Modifier.fillMaxSize()) {
                    days.forEach { day ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    role = Role.Tab,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onSelectDay(day.dayIndex) },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp),
        ) {
            days.forEach { day ->
                val isSelected = day.dayIndex == selectedDayIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDay(day.dayIndex) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = day.shortLabelFa,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            day.isToday -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    day.isToday -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
                                    else -> Color.Transparent
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
fun ListProgressRow(
    breakdown: ListStatBreakdown,
    modifier: Modifier = Modifier,
) {
    val accent = breakdown.colorOption.toColor()
    var reveal by remember(breakdown) { mutableStateOf(false) }
    LaunchedEffect(breakdown) { reveal = true }
    val progress by animateFloatAsState(
        targetValue = if (reveal) breakdown.ratio else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "listProgress_${breakdown.listId}",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = breakdown.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${breakdown.completedCount.toPersianDigits()} انجام / ${breakdown.pendingCount.toPersianDigits()} باقی",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(accent),
            )
        }
    }
}
