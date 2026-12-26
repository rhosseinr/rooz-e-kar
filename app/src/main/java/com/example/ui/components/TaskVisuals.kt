package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.ListColorOption
import com.example.data.ListDestination
import com.example.data.ListIconOption
import com.example.data.SmartListType
import com.example.data.TaskCardColor
import com.example.data.TodoList
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentTeal
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.KeepAmberBorderDark
import com.example.ui.theme.KeepAmberBorderLight
import com.example.ui.theme.KeepAmberDark
import com.example.ui.theme.KeepAmberLight
import com.example.ui.theme.KeepBlueBorderDark
import com.example.ui.theme.KeepBlueBorderLight
import com.example.ui.theme.KeepBlueDark
import com.example.ui.theme.KeepBlueLight
import com.example.ui.theme.KeepCoralBorderDark
import com.example.ui.theme.KeepCoralBorderLight
import com.example.ui.theme.KeepCoralDark
import com.example.ui.theme.KeepCoralLight
import com.example.ui.theme.KeepLavenderBorderDark
import com.example.ui.theme.KeepLavenderBorderLight
import com.example.ui.theme.KeepLavenderDark
import com.example.ui.theme.KeepLavenderLight
import com.example.ui.theme.KeepMintBorderDark
import com.example.ui.theme.KeepMintBorderLight
import com.example.ui.theme.KeepMintDark
import com.example.ui.theme.KeepMintLight
import com.example.ui.theme.KeepSageBorderDark
import com.example.ui.theme.KeepSageBorderLight
import com.example.ui.theme.KeepSageDark
import com.example.ui.theme.KeepSageLight
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Calendar

fun ListColorOption.toColor(): Color = when (this) {
    ListColorOption.BLUE -> AccentBlue
    ListColorOption.ROSE -> AccentRose
    ListColorOption.TEAL -> AccentTeal
    ListColorOption.AMBER -> AccentAmber
    ListColorOption.VIOLET -> AccentViolet
    ListColorOption.EMERALD -> AccentEmerald
}

fun ListIconOption.toVector(): ImageVector = when (this) {
    ListIconOption.LIST -> Icons.AutoMirrored.Rounded.FormatListBulleted
    ListIconOption.WORK -> Icons.Rounded.Work
    ListIconOption.HOME -> Icons.Rounded.Home
    ListIconOption.SHOPPING -> Icons.Rounded.ShoppingBag
    ListIconOption.FITNESS -> Icons.Rounded.FitnessCenter
    ListIconOption.STUDY -> Icons.Rounded.MenuBook
    ListIconOption.TRAVEL -> Icons.Rounded.Flight
    ListIconOption.IDEA -> Icons.Rounded.Lightbulb
}

fun SmartListType.toColor(): Color = when (this) {
    SmartListType.MY_DAY -> AccentBlue
    SmartListType.IMPORTANT -> AccentRose
    SmartListType.PLANNED -> AccentTeal
    SmartListType.ALL -> AccentIndigo
    SmartListType.COMPLETED -> AccentEmerald
    SmartListType.ARCHIVE -> AccentAmber
    SmartListType.TASKS -> AccentBlue
}

fun SmartListType.toVector(): ImageVector = when (this) {
    SmartListType.MY_DAY -> Icons.Rounded.WbSunny
    SmartListType.IMPORTANT -> Icons.Rounded.Star
    SmartListType.PLANNED -> Icons.Rounded.CalendarMonth
    SmartListType.ALL -> Icons.Rounded.Inbox
    SmartListType.COMPLETED -> Icons.Rounded.TaskAlt
    SmartListType.ARCHIVE -> Icons.Rounded.Archive
    SmartListType.TASKS -> Icons.Rounded.CheckCircle
}

@Composable
fun TaskCardColor.containerColor(): Color {
    val isDark = LocalIsDarkTheme.current
    return when (this) {
        TaskCardColor.DEFAULT -> MaterialTheme.colorScheme.surfaceContainerLow
        TaskCardColor.BLUE -> if (isDark) KeepBlueDark else KeepBlueLight
        TaskCardColor.MINT -> if (isDark) KeepMintDark else KeepMintLight
        TaskCardColor.AMBER -> if (isDark) KeepAmberDark else KeepAmberLight
        TaskCardColor.CORAL -> if (isDark) KeepCoralDark else KeepCoralLight
        TaskCardColor.LAVENDER -> if (isDark) KeepLavenderDark else KeepLavenderLight
        TaskCardColor.SAGE -> if (isDark) KeepSageDark else KeepSageLight
    }
}

@Composable
fun TaskCardColor.borderColor(): Color {
    val isDark = LocalIsDarkTheme.current
    return when (this) {
        TaskCardColor.DEFAULT -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        TaskCardColor.BLUE -> if (isDark) KeepBlueBorderDark else KeepBlueBorderLight
        TaskCardColor.MINT -> if (isDark) KeepMintBorderDark else KeepMintBorderLight
        TaskCardColor.AMBER -> if (isDark) KeepAmberBorderDark else KeepAmberBorderLight
        TaskCardColor.CORAL -> if (isDark) KeepCoralBorderDark else KeepCoralBorderLight
        TaskCardColor.LAVENDER -> if (isDark) KeepLavenderBorderDark else KeepLavenderBorderLight
        TaskCardColor.SAGE -> if (isDark) KeepSageBorderDark else KeepSageBorderLight
    }
}

fun TaskCardColor.swatchColor(isDark: Boolean): Color = when (this) {
    TaskCardColor.DEFAULT -> if (isDark) Color(0xFF2B3242) else Color(0xFFF1F4FA)
    TaskCardColor.BLUE -> if (isDark) KeepBlueDark else KeepBlueLight
    TaskCardColor.MINT -> if (isDark) KeepMintDark else KeepMintLight
    TaskCardColor.AMBER -> if (isDark) KeepAmberDark else KeepAmberLight
    TaskCardColor.CORAL -> if (isDark) KeepCoralDark else KeepCoralLight
    TaskCardColor.LAVENDER -> if (isDark) KeepLavenderDark else KeepLavenderLight
    TaskCardColor.SAGE -> if (isDark) KeepSageDark else KeepSageLight
}

@Composable
fun destinationTitle(dest: ListDestination, lists: List<TodoList>): String = when (dest) {
    is ListDestination.Smart -> dest.type.titleFa
    is ListDestination.Custom -> lists.firstOrNull { it.id == dest.listId }?.name ?: "لیست"
    is ListDestination.Shared -> "لیست اشتراکی"
}

fun destinationAccent(dest: ListDestination, lists: List<TodoList>): Color = when (dest) {
    is ListDestination.Smart -> dest.type.toColor()
    is ListDestination.Custom -> {
        val list = lists.firstOrNull { it.id == dest.listId }
        ListColorOption.fromKey(list?.colorKey).toColor()
    }
    is ListDestination.Shared -> AccentTeal
}

fun destinationIcon(dest: ListDestination, lists: List<TodoList>): ImageVector = when (dest) {
    is ListDestination.Smart -> dest.type.toVector()
    is ListDestination.Custom -> {
        val list = lists.firstOrNull { it.id == dest.listId }
        ListIconOption.fromKey(list?.iconKey).toVector()
    }
    is ListDestination.Shared -> Icons.AutoMirrored.Rounded.FormatListBulleted
}

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

fun Int.toPersianDigits(): String = toString().toPersianDigits()

fun String.toPersianDigits(): String {
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(PERSIAN_DIGITS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

private val JALALI_MONTHS = arrayOf(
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

data class JalaliDate(val year: Int, val month: Int, val day: Int)

fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
        jm = 1 + (days / 31)
        jd = 1 + (days % 31)
    } else {
        jm = 7 + ((days - 186) / 30)
        jd = 1 + ((days - 186) % 30)
    }
    return JalaliDate(jy, jm, jd)
}

fun formatPersianWeekdayAndDate(epochMs: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    val weekday = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> "شنبه"
        Calendar.SUNDAY -> "یکشنبه"
        Calendar.MONDAY -> "دوشنبه"
        Calendar.TUESDAY -> "سه‌شنبه"
        Calendar.WEDNESDAY -> "چهارشنبه"
        Calendar.THURSDAY -> "پنجشنبه"
        Calendar.FRIDAY -> "جمعه"
        else -> ""
    }
    val jalali = gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
    )
    val monthName = JALALI_MONTHS.getOrElse(jalali.month - 1) { "" }
    return "$weekday ${jalali.day.toPersianDigits()} $monthName"
}

fun dayStartEpochMs(offsetDays: Int = 0): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.add(Calendar.DAY_OF_YEAR, offsetDays)
    return cal.timeInMillis
}

fun isOverdue(dueDateEpochMs: Long?): Boolean {
    if (dueDateEpochMs == null) return false
    return dueDateEpochMs < dayStartEpochMs(0)
}

fun isToday(dueDateEpochMs: Long?): Boolean {
    if (dueDateEpochMs == null) return false
    val todayStart = dayStartEpochMs(0)
    val tomorrowStart = dayStartEpochMs(1)
    return dueDateEpochMs in todayStart until tomorrowStart
}

fun formatDueDateFa(dueDateEpochMs: Long): String {
    val todayStart = dayStartEpochMs(0)
    val tomorrowStart = dayStartEpochMs(1)
    val yesterdayStart = dayStartEpochMs(-1)
    val afterTomorrowStart = dayStartEpochMs(2)
    return when (dueDateEpochMs) {
        in todayStart until tomorrowStart -> "امروز"
        in tomorrowStart until afterTomorrowStart -> "فردا"
        in yesterdayStart until todayStart -> "دیروز"
        else -> formatPersianWeekdayAndDate(dueDateEpochMs)
    }
}

fun isReminderPastDue(reminderAtEpochMs: Long?): Boolean {
    if (reminderAtEpochMs == null) return false
    return reminderAtEpochMs < System.currentTimeMillis()
}

fun formatReminderTimeFa(reminderAtEpochMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = reminderAtEpochMs }
    val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0').toPersianDigits()
    val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0').toPersianDigits()
    val dayLabel = formatDueDateFa(reminderAtEpochMs)
    return "$dayLabel، $hour:$minute"
}

