package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.ui.components.CompletionDonutChart
import com.example.ui.components.ListProgressRow
import com.example.ui.components.WeeklyGroupedBarChart
import com.example.ui.components.WeeklyTrendAreaChart
import com.example.ui.components.toPersianDigits

private enum class StatsChartMode(val labelFa: String) {
    BAR("ستونی"),
    TREND("روند"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    tasks: List<TodoTask>,
    lists: List<TodoList>,
    onBack: () -> Unit,
    onOpenTaskDetail: (TodoTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    var chartMode by rememberSaveable { mutableStateOf(StatsChartMode.BAR) }

    val stats = remember(tasks, lists, weekOffset) {
        calculateWeeklyStatistics(tasks = tasks, lists = lists, weekOffset = weekOffset)
    }

    var selectedDayIndex by rememberSaveable(weekOffset) {
        mutableIntStateOf(
            if (stats.todayDayIndex in 0..6) {
                stats.todayDayIndex
            } else {
                stats.bestDay?.dayIndex ?: 0
            },
        )
    }
    val safeSelectedIndex = selectedDayIndex.coerceIn(0, 6)
    val selectedDay = stats.days[safeSelectedIndex]

    val completedColor = MaterialTheme.colorScheme.primary
    val pendingColor = MaterialTheme.colorScheme.tertiary
    val overdueColor = MaterialTheme.colorScheme.error

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "آمار و نمودار",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("statistics_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت",
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
            windowInsets = WindowInsets.statusBars,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Week Navigator Pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = { weekOffset -= 1 },
                            modifier = Modifier.testTag("stats_prev_week_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                                contentDescription = "هفته قبل",
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stats.titleLabelFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stats.rangeLabelFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        IconButton(
                            onClick = { if (weekOffset < 0) weekOffset += 1 },
                            enabled = weekOffset < 0,
                            modifier = Modifier.testTag("stats_next_week_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                                contentDescription = "هفته بعد",
                            )
                        }
                    }
                }

                // Hero Card: Donut Completion Ring + Weekly Totals
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ),
                                ),
                            )
                            .padding(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            CompletionDonutChart(
                                completed = stats.totalCompleted,
                                pending = stats.totalPending,
                                completedColor = completedColor,
                                pendingColor = pendingColor,
                                size = 126.dp,
                                strokeWidth = 14.dp,
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "عملکرد هفتگی",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                HeroMetricRow(
                                    dotColor = completedColor,
                                    label = "انجام‌شده",
                                    value = stats.totalCompleted.toPersianDigits(),
                                )
                                HeroMetricRow(
                                    dotColor = pendingColor,
                                    label = "در انتظار",
                                    value = stats.totalPending.toPersianDigits(),
                                )
                                HeroMetricRow(
                                    dotColor = if (stats.overdueCount > 0) overdueColor else MaterialTheme.colorScheme.outlineVariant,
                                    label = "معوق",
                                    value = stats.overdueCount.toPersianDigits(),
                                    emphasize = stats.overdueCount > 0,
                                    emphasizeColor = overdueColor,
                                )
                            }
                        }
                    }
                }

                // Weekly Chart Card (Completed vs Pending)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "مقایسه روزانه هفته",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "برای مشاهده جزئیات، روی هر روز بزن",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Chart Mode Toggle + Legend
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            StatsChartMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = chartMode == mode,
                                    onClick = { chartMode = mode },
                                    shape = SegmentedButtonDefaults.itemShape(idx, StatsChartMode.entries.size),
                                    icon = {
                                        Icon(
                                            imageVector = when (mode) {
                                                StatsChartMode.BAR -> Icons.Rounded.BarChart
                                                StatsChartMode.TREND -> Icons.AutoMirrored.Rounded.ShowChart
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    label = { Text(mode.labelFa) },
                                    modifier = Modifier.testTag("stats_mode_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LegendPill(color = completedColor, label = "انجام‌شده")
                            LegendPill(color = pendingColor, label = "در انتظار")
                        }

                        if (stats.totalWeekTasks == 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(14.dp)
                                            .size(28.dp),
                                    )
                                }
                                Text(
                                    text = "هنوز کاری در این هفته ثبت نشده",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "با افزودن کار یا تاریخ سررسید، نمودار به‌صورت زنده کامل می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = chartMode,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "chartModeSwitch",
                            ) { mode ->
                                when (mode) {
                                    StatsChartMode.BAR -> WeeklyGroupedBarChart(
                                        days = stats.days,
                                        selectedDayIndex = safeSelectedIndex,
                                        onSelectDay = { selectedDayIndex = it },
                                        completedColor = completedColor,
                                        pendingColor = pendingColor,
                                    )
                                    StatsChartMode.TREND -> WeeklyTrendAreaChart(
                                        days = stats.days,
                                        selectedDayIndex = safeSelectedIndex,
                                        onSelectDay = { selectedDayIndex = it },
                                        completedColor = completedColor,
                                        pendingColor = pendingColor,
                                    )
                                }
                            }
                        }

                        // Selected Day Breakdown
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        AnimatedContent(
                            targetState = selectedDay,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "selectedDayDetail",
                        ) { day ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = buildString {
                                            append(day.fullLabelFa)
                                            append(" ")
                                            append(day.jalaliDateFa)
                                            if (day.isToday) append(" • امروز")
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${day.completedCount.toPersianDigits()} انجام / ${day.pendingCount.toPersianDigits()} انتظار",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                val previewItems = remember(day) {
                                    (day.pendingTasks.map { it to false } + day.completedTasks.map { it to true }).take(4)
                                }
                                if (previewItems.isEmpty()) {
                                    Text(
                                        text = "کاری برای این روز ثبت نشده است.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    previewItems.forEach { (task, isDone) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                                .clickable { onOpenTaskDetail(task) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (isDone) completedColor else pendingColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                    val hiddenCount = day.totalCount - previewItems.size
                                    if (hiddenCount > 0) {
                                        Text(
                                            text = "و ${hiddenCount.toPersianDigits()} مورد دیگر",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2x2 Insight Cards Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InsightMiniCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        title = "زنجیره تداوم",
                        value = "${stats.streakDays.toPersianDigits()} روز",
                        subtitle = if (stats.streakDays > 0) "پشت سر هم موفق!" else "امروز شروع کن",
                        modifier = Modifier.weight(1f),
                    )
                    InsightMiniCard(
                        icon = Icons.Rounded.EmojiEvents,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "بهترین روز",
                        value = stats.bestDay?.fullLabelFa ?: "—",
                        subtitle = stats.bestDay?.let { "${it.completedCount.toPersianDigits()} کار انجام‌شده" } ?: "هنوز ثبت نشده",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InsightMiniCard(
                        icon = Icons.Rounded.Star,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        title = "مهم‌های فعال",
                        value = stats.importantPendingCount.toPersianDigits(),
                        subtitle = "منتظر انجام",
                        modifier = Modifier.weight(1f),
                    )
                    InsightMiniCard(
                        icon = if (stats.overdueCount > 0) Icons.Rounded.Schedule else Icons.Rounded.TaskAlt,
                        iconTint = if (stats.overdueCount > 0) overdueColor else completedColor,
                        title = "کل کارهای فعال",
                        value = stats.allActivePendingCount.toPersianDigits(),
                        subtitle = if (stats.overdueCount > 0) "${stats.overdueCount.toPersianDigits()} مورد عقب‌افتاده" else "همه سر وقت",
                        modifier = Modifier.weight(1f),
                    )
                }

                // Breakdown by List
                if (stats.listBreakdowns.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = "پیشرفت بر اساس لیست",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            stats.listBreakdowns.forEach { breakdown ->
                                ListProgressRow(breakdown = breakdown)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricRow(
    dotColor: Color,
    label: String,
    value: String,
    emphasize: Boolean = false,
    emphasizeColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (emphasize) emphasizeColor else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun LegendPill(
    color: Color,
    label: String,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun InsightMiniCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
