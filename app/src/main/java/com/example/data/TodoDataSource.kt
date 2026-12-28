package com.example.data

import kotlinx.coroutines.flow.Flow

/**
 * Common persistence contract implemented by both Firestore (signed-in cloud sync)
 * and Room (offline no-account guest mode).
 */
interface TodoDataSource {
    fun observeLists(userId: String): Flow<List<TodoList>>
    fun observeTasks(userId: String): Flow<List<TodoTask>>

    suspend fun addList(
        userId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        sortOrder: Long,
        groupName: String = "",
        pinned: Boolean = false,
    ): Result<String>

    suspend fun updateList(
        userId: String,
        listId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        groupName: String = "",
        pinned: Boolean = false,
    ): Result<Unit>

    suspend fun updateListMeta(
        userId: String,
        listId: String,
        updates: Map<String, Any>,
    ): Result<Unit>

    suspend fun deleteList(
        userId: String,
        listId: String,
        taskIdsInList: List<String>,
    ): Result<Unit>

    suspend fun addTask(
        userId: String,
        title: String,
        listId: String = DEFAULT_TASKS_LIST_ID,
        myDay: Boolean = false,
        important: Boolean = false,
        dueDateEpochMs: Long? = null,
        reminderAtEpochMs: Long? = null,
        repeatRule: RepeatRule = RepeatRule.NONE,
        note: String = "",
        steps: List<TaskStep> = emptyList(),
        pinned: Boolean = false,
        archived: Boolean = false,
        cardColor: TaskCardColor = TaskCardColor.DEFAULT,
        labels: List<String> = emptyList(),
    ): Result<String>

    suspend fun updateTaskFields(
        userId: String,
        taskId: String,
        updates: Map<String, Any>,
    ): Result<Unit>

    suspend fun toggleTaskCompleted(
        userId: String,
        task: TodoTask,
    ): Result<Boolean>

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit>

    suspend fun restoreTask(userId: String, task: TodoTask): Result<String>

    fun serializeSteps(steps: List<TaskStep>): List<Map<String, Any>>
}
