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
    COMPLETED("انجام‌شده"),
}

enum class AppThemeMode(val key: String, val labelFa: String) {
    SYSTEM("system", "هماهنگ با سیستم"),
    LIGHT("light", "روشن"),
    DARK("dark", "تاریک");

    companion object {
        fun fromKey(raw: String?): AppThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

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
