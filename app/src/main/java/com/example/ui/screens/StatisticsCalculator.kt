package com.example.ui.screens

import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.ListColorOption
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.ui.components.dayStartEpochMs
import com.example.ui.components.gregorianToJalali
import com.example.ui.components.toPersianDigits
import java.util.Calendar

data class DailyTaskStat(
    val dayIndex: Int, // 0 = Saturday .. 6 = Friday
    val dayStartMs: Long,
    val dayEndMs: Long,
    val shortLabelFa: String,
    val fullLabelFa: String,
    val jalaliDateFa: String,
    val completedTasks: List<TodoTask>,
    val pendingTasks: List<TodoTask>,
    val isToday: Boolean,
    val isFuture: Boolean,
) {
    val completedCount: Int get() = completedTasks.size
    val pendingCount: Int get() = pendingTasks.size
    val totalCount: Int get() = completedCount + pendingCount
}

data class ListStatBreakdown(
    val listId: String,
    val name: String,
    val colorOption: ListColorOption,
    val completedCount: Int,
    val pendingCount: Int,
) {
    val totalCount: Int get() = completedCount + pendingCount
    val ratio: Float get() = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
}

data class WeeklyStatistics(
    val weekOffset: Int, // 0 = current week, -1 = previous week, etc.
    val rangeLabelFa: String,
    val titleLabelFa: String,
    val days: List<DailyTaskStat>,
    val totalCompleted: Int,
    val totalPending: Int,
    val overdueCount: Int,
    val allActivePendingCount: Int,
    val importantPendingCount: Int,
    val streakDays: Int,
    val bestDay: DailyTaskStat?,
    val listBreakdowns: List<ListStatBreakdown>,
    val todayDayIndex: Int, // 0..6 if current week, else -1
) {
    val totalWeekTasks: Int get() = totalCompleted + totalPending
    val completionRate: Float
        get() = if (totalWeekTasks == 0) 0f else totalCompleted.toFloat() / totalWeekTasks.toFloat()
}

private val PERSIAN_SHORT_DAYS = arrayOf("ش", "ی", "د", "س", "چ", "پ", "ج")
private val PERSIAN_FULL_DAYS = arrayOf(
    "شنبه",
    "یکشنبه",
    "دوشنبه",
    "سه‌شنبه",
    "چهارشنبه",
    "پنجشنبه",
    "جمعه",
)
private val JALALI_MONTH_NAMES = arrayOf(
    "فروردین",
    "اردیبهشت",
    "خرداد",
    "تیر",
    "مرداد",
    "شهریور",
    "مهر",
    "آبان",
    "آذر",
    "دی",
    "بهمن",
    "اسفند",
)

private fun Calendar.persianDayIndex(): Int = when (get(Calendar.DAY_OF_WEEK)) {
    Calendar.SATURDAY -> 0
    Calendar.SUNDAY -> 1
    Calendar.MONDAY -> 2
    Calendar.TUESDAY -> 3
    Calendar.WEDNESDAY -> 4
    Calendar.THURSDAY -> 5
    Calendar.FRIDAY -> 6
    else -> 0
}

private fun formatShortJalaliDate(epochMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    val j = gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
    val monthName = JALALI_MONTH_NAMES.getOrElse(j.month - 1) { "" }
    return "${j.day.toPersianDigits()} $monthName"
}

private fun completedTimestampMs(task: TodoTask): Long? {
    if (!task.completed) return null
    return task.completedAtEpochMs
        ?: task.updatedAt?.toDate()?.time
        ?: task.createdAt?.toDate()?.time
}

private fun pendingBucketTimestampMs(task: TodoTask): Long? {
    if (task.completed || task.archived) return null
    return task.dueDateEpochMs ?: task.createdAt?.toDate()?.time
}

fun calculateWeeklyStatistics(
    tasks: List<TodoTask>,
    lists: List<TodoList>,
    weekOffset: Int = 0,
): WeeklyStatistics {
    val todayStart = dayStartEpochMs(0)
    val tomorrowStart = dayStartEpochMs(1)

    val todayCal = Calendar.getInstance().apply { timeInMillis = todayStart }
    val todayIndexInPersianWeek = todayCal.persianDayIndex()

    // Start of current Persian week (Saturday 00:00) shifted by weekOffset
    val weekStartCal = Calendar.getInstance().apply {
        timeInMillis = todayStart
        add(Calendar.DAY_OF_YEAR, -todayIndexInPersianWeek + (weekOffset * 7))
    }

    val days = (0..6).map { idx ->
        val startCal = Calendar.getInstance().apply {
            timeInMillis = weekStartCal.timeInMillis
            add(Calendar.DAY_OF_YEAR, idx)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startCal.timeInMillis
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val dayStart = startCal.timeInMillis
        val dayEnd = endCal.timeInMillis

        val completedForDay = tasks.filter { task ->
            val ts = completedTimestampMs(task)
            ts != null && ts in dayStart until dayEnd
        }
        val pendingForDay = tasks.filter { task ->
            val ts = pendingBucketTimestampMs(task)
            ts != null && ts in dayStart until dayEnd
        }

        DailyTaskStat(
            dayIndex = idx,
            dayStartMs = dayStart,
            dayEndMs = dayEnd,
            shortLabelFa = PERSIAN_SHORT_DAYS[idx],
            fullLabelFa = PERSIAN_FULL_DAYS[idx],
            jalaliDateFa = formatShortJalaliDate(dayStart),
            completedTasks = completedForDay,
            pendingTasks = pendingForDay,
            isToday = dayStart in todayStart until tomorrowStart,
            isFuture = dayStart >= tomorrowStart,
        )
    }

    val totalCompleted = days.sumOf { it.completedCount }
    val totalPending = days.sumOf { it.pendingCount }
    val overdueCount = tasks.count { !it.archived && !it.completed && it.dueDateEpochMs != null && it.dueDateEpochMs < todayStart }
    val allActivePendingCount = tasks.count { !it.archived && !it.completed }
    val importantPendingCount = tasks.count { !it.archived && !it.completed && it.important }
    val bestDay = days.filter { it.completedCount > 0 }.maxByOrNull { it.completedCount }

    val weekStartMs = days.first().dayStartMs
    val weekEndMs = days.last().dayEndMs

    // Calculate consecutive completion streak ending today (or yesterday if none completed today yet)
    val completedDayStarts = tasks.mapNotNull { task ->
        val ts = completedTimestampMs(task) ?: return@mapNotNull null
        val cal = Calendar.getInstance().apply {
            timeInMillis = ts
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        cal.timeInMillis
    }.toSet()

    var streak = 0
    val cursor = Calendar.getInstance().apply { timeInMillis = todayStart }
    if (!completedDayStarts.contains(cursor.timeInMillis)) {
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }
    while (completedDayStarts.contains(cursor.timeInMillis)) {
        streak++
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }

    // Per-list progress breakdown across the selected week
    val listById = lists.associateBy { it.id }
    val taskListIds = (lists.map { it.id } + DEFAULT_TASKS_LIST_ID + tasks.map { it.listId }).distinct()
    val listBreakdowns = taskListIds.mapNotNull { listId ->
        val weekCompletedInList = tasks.count { task ->
            val ts = completedTimestampMs(task)
            task.listId == listId && ts != null && ts in weekStartMs until weekEndMs
        }
        val activePendingInList = tasks.count { task ->
            task.listId == listId && !task.archived && !task.completed
        }
        if (weekCompletedInList == 0 && activePendingInList == 0) return@mapNotNull null
        val customList = listById[listId]
        ListStatBreakdown(
            listId = listId,
            name = customList?.name ?: "کارها",
            colorOption = ListColorOption.fromKey(customList?.colorKey),
            completedCount = weekCompletedInList,
            pendingCount = activePendingInList,
        )
    }.sortedByDescending { it.totalCount }

    val titleLabel = when (weekOffset) {
        0 -> "این هفته"
        -1 -> "هفته قبل"
        else -> "${(-weekOffset).toPersianDigits()} هفته پیش"
    }
    val rangeLabel = "${days.first().jalaliDateFa} تا ${days.last().jalaliDateFa}"

    return WeeklyStatistics(
        weekOffset = weekOffset,
        rangeLabelFa = rangeLabel,
        titleLabelFa = titleLabel,
        days = days,
        totalCompleted = totalCompleted,
        totalPending = totalPending,
        overdueCount = overdueCount,
        allActivePendingCount = allActivePendingCount,
        importantPendingCount = importantPendingCount,
        streakDays = streak,
        bestDay = bestDay,
        listBreakdowns = listBreakdowns,
        todayDayIndex = if (weekOffset == 0) todayIndexInPersianWeek else -1,
    )
}
