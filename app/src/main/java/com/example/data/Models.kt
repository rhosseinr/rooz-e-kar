package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val DEFAULT_TASKS_LIST_ID = "tasks"
const val MAX_TASK_STEPS = 30
const val MAX_TITLE_LENGTH = 200
const val MAX_NOTE_LENGTH = 2000
const val MAX_LIST_NAME_LENGTH = 60
const val MAX_LIST_GROUP_NAME_LENGTH = 40

enum class ListColorOption(val key: String, val labelFa: String) {
    BLUE("BLUE", "آبی"),
    ROSE("ROSE", "سرخ"),
    TEAL("TEAL", "فیروزه‌ای"),
    AMBER("AMBER", "کهربایی"),
    VIOLET("VIOLET", "بنفش"),
    EMERALD("EMERALD", "زمردی");

    companion object {
        fun fromKey(raw: String?): ListColorOption =
            entries.firstOrNull { it.key == raw } ?: BLUE
    }
}

enum class ListIconOption(val key: String, val labelFa: String) {
    LIST("LIST", "فهرست"),
    WORK("WORK", "کار"),
    HOME("HOME", "خانه"),
    SHOPPING("SHOPPING", "خرید"),
    FITNESS("FITNESS", "ورزش"),
    STUDY("STUDY", "مطالعه"),
    TRAVEL("TRAVEL", "سفر"),
    IDEA("IDEA", "ایده");

    companion object {
        fun fromKey(raw: String?): ListIconOption =
            entries.firstOrNull { it.key == raw } ?: LIST
    }
}

enum class RepeatRule(val key: String, val labelFa: String) {
    NONE("NONE", "بدون تکرار"),
    DAILY("DAILY", "روزانه"),
    WEEKLY("WEEKLY", "هفتگی"),
    MONTHLY("MONTHLY", "ماهانه");

    companion object {
        fun fromKey(raw: String?): RepeatRule =
            entries.firstOrNull { it.key == raw } ?: NONE
    }
}

enum class SmartListType(val routeKey: String, val titleFa: String) {
    MY_DAY("my_day", "روز من"),
    IMPORTANT("important", "مهم"),
    PLANNED("planned", "برنامه‌ریزی‌شده"),
    ALL("all", "همه کارها"),
    COMPLETED("completed", "انجام‌شده"),
    ARCHIVE("archive", "آرشیو"),
    TASKS("tasks", "کارها"),
}

sealed interface ListDestination {
    data class Smart(val type: SmartListType) : ListDestination
    data class Custom(val listId: String) : ListDestination
    data class Shared(val sharedListId: String) : ListDestination
}

enum class TaskSortOption(val labelFa: String) {
    IMPORTANCE("اهمیت"),
    DUE_DATE("تاریخ سررسید"),
    NEWEST("جدیدترین"),
    TITLE("الفبا"),
}

enum class SearchFilter(val labelFa: String) {
    ALL("همه"),
    ACTIVE("ناتمام"),
    IMPORTANT("مهم"),
    PINNED("سنجاق‌شده"),
    COMPLETED("انجام‌شده"),
    ARCHIVED("آرشیو"),
}

enum class TaskCardColor(val key: String, val labelFa: String) {
    DEFAULT("DEFAULT", "پیش‌فرض"),
    BLUE("BLUE", "آبی آسمانی"),
    MINT("MINT", "نعنایی"),
    AMBER("AMBER", "کهربایی"),
    CORAL("CORAL", "مرجانی"),
    LAVENDER("LAVENDER", "اسطوخودوسی"),
    SAGE("SAGE", "خاکی");

    companion object {
        fun fromKey(raw: String?): TaskCardColor =
            entries.firstOrNull { it.key == raw } ?: DEFAULT
    }
}

enum class AppThemeMode(val key: String, val labelFa: String) {
    SYSTEM("system", "سیستم"),
    LIGHT("light", "روشن"),
    DARK("dark", "تاریک");

    companion object {
        fun fromKey(raw: String?): AppThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

enum class AppColorPalette(val key: String, val labelFa: String) {
    COBALT("cobalt", "آبی کبالتی"),
    EMERALD("emerald", "زمردی"),
    VIOLET("violet", "بنفش"),
    ROSE("rose", "سرخ"),
    AMBER("amber", "کهربایی"),
    TEAL("teal", "فیروزه‌ای");

    companion object {
        fun fromKey(raw: String?): AppColorPalette =
            entries.firstOrNull { it.key == raw } ?: COBALT
    }
}

enum class AppFontFamily(val key: String, val labelFa: String, val subtitleFa: String) {
    VAZIRMATN("vazirmatn", "وزیرمتن", "خوانا و استاندارد برای زبان فارسی"),
    SYSTEM("system", "پیش‌فرض سیستم", "فونت اصلی دستگاه");

    companion object {
        fun fromKey(raw: String?): AppFontFamily =
            entries.firstOrNull { it.key == raw } ?: VAZIRMATN
    }
}

data class ThemeSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val palette: AppColorPalette = AppColorPalette.COBALT,
    val amoledDark: Boolean = false,
    val fontFamily: AppFontFamily = AppFontFamily.VAZIRMATN,
    val isGridView: Boolean = false,
    val hiddenSmartListKeys: Set<String> = emptySet(),
) {
    fun isSmartListVisible(type: SmartListType): Boolean = type.routeKey !in hiddenSmartListKeys
}

const val MAX_TASK_LABELS = 10
const val MAX_LABEL_LENGTH = 30

@Keep
@IgnoreExtraProperties
data class TaskStep(
    val id: String = "",
    val title: String = "",
    val done: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class TodoList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorKey: String = ListColorOption.BLUE.key,
    val iconKey: String = ListIconOption.LIST.key,
    val groupName: String = "",
    val pinned: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TodoTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listId: String = DEFAULT_TASKS_LIST_ID,
    val title: String = "",
    val note: String = "",
    val completed: Boolean = false,
    val important: Boolean = false,
    val myDay: Boolean = false,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val cardColorKey: String = TaskCardColor.DEFAULT.key,
    val labels: List<String> = emptyList(),
    val dueDateEpochMs: Long? = null,
    val reminderAtEpochMs: Long? = null,
    val repeatRule: String = RepeatRule.NONE.key,
    val steps: List<TaskStep> = emptyList(),
    val completedAtEpochMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
