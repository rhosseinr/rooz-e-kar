package com.example.data.local

import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.ListColorOption
import com.example.data.ListIconOption
import com.example.data.MAX_LABEL_LENGTH
import com.example.data.MAX_LIST_GROUP_NAME_LENGTH
import com.example.data.MAX_LIST_NAME_LENGTH
import com.example.data.MAX_NOTE_LENGTH
import com.example.data.MAX_TASK_LABELS
import com.example.data.MAX_TASK_STEPS
import com.example.data.MAX_TITLE_LENGTH
import com.example.data.RepeatRule
import com.example.data.TaskCardColor
import com.example.data.TaskStep
import com.example.data.TodoDataSource
import com.example.data.TodoList
import com.example.data.TodoTask
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Date
import java.util.UUID

const val GUEST_USER_ID = "local_guest"

class LocalTodoRepository(
    private val dao: LocalTodoDao,
) : TodoDataSource {

    override fun observeLists(userId: String): Flow<List<TodoList>> =
        dao.observeLists().map { entities ->
            entities.map { entity ->
                TodoList(
                    id = entity.id,
                    userId = GUEST_USER_ID,
                    name = entity.name,
                    colorKey = ListColorOption.fromKey(entity.colorKey).key,
                    iconKey = ListIconOption.fromKey(entity.iconKey).key,
                    groupName = entity.groupName,
                    pinned = entity.pinned,
                    sortOrder = entity.sortOrder,
                    createdAt = Timestamp(Date(entity.createdAtMs)),
                    updatedAt = Timestamp(Date(entity.updatedAtMs)),
                )
            }
        }

    override fun observeTasks(userId: String): Flow<List<TodoTask>> =
        dao.observeTasks().map { entities ->
            entities.map { entity ->
                TodoTask(
                    id = entity.id,
                    userId = GUEST_USER_ID,
                    listId = entity.listId,
                    title = entity.title,
                    note = entity.note,
                    completed = entity.completed,
                    important = entity.important,
                    myDay = entity.myDay,
                    pinned = entity.pinned,
                    archived = entity.archived,
                    cardColorKey = TaskCardColor.fromKey(entity.cardColorKey).key,
                    labels = decodeLabels(entity.labelsJson),
                    dueDateEpochMs = entity.dueDateEpochMs,
                    reminderAtEpochMs = entity.reminderAtEpochMs,
                    repeatRule = RepeatRule.fromKey(entity.repeatRule).key,
                    steps = decodeSteps(entity.stepsJson),
                    completedAtEpochMs = entity.completedAtEpochMs,
                    createdAt = Timestamp(Date(entity.createdAtMs)),
                    updatedAt = Timestamp(Date(entity.updatedAtMs)),
                )
            }
        }

    override suspend fun addList(
        userId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        sortOrder: Long,
        groupName: String,
        pinned: Boolean,
    ): Result<String> = try {
        val cleanName = name.trim().take(MAX_LIST_NAME_LENGTH)
        val cleanGroup = groupName.trim().take(MAX_LIST_GROUP_NAME_LENGTH)
        require(cleanName.isNotEmpty()) { "نام لیست نمی‌تواند خالی باشد." }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsertList(
            LocalTodoListEntity(
                id = id,
                name = cleanName,
                colorKey = colorOption.key,
                iconKey = iconOption.key,
                groupName = cleanGroup,
                pinned = pinned,
                sortOrder = sortOrder,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateList(
        userId: String,
        listId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        groupName: String,
        pinned: Boolean,
    ): Result<Unit> = try {
        val existing = dao.getAllListsOnce().firstOrNull { it.id == listId }
            ?: error("لیست یافت نشد.")
        val cleanName = name.trim().take(MAX_LIST_NAME_LENGTH)
        val cleanGroup = groupName.trim().take(MAX_LIST_GROUP_NAME_LENGTH)
        require(cleanName.isNotEmpty()) { "نام لیست نمی‌تواند خالی باشد." }
        dao.upsertList(
            existing.copy(
                name = cleanName,
                colorKey = colorOption.key,
                iconKey = iconOption.key,
                groupName = cleanGroup,
                pinned = pinned,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateListMeta(
        userId: String,
        listId: String,
        updates: Map<String, Any>,
    ): Result<Unit> = try {
        val existing = dao.getAllListsOnce().firstOrNull { it.id == listId }
            ?: error("لیست یافت نشد.")
        var groupName = existing.groupName
        var pinned = existing.pinned
        var name = existing.name
        updates.forEach { (key, value) ->
            when (key) {
                "groupName" -> if (value is String) groupName = value.trim().take(MAX_LIST_GROUP_NAME_LENGTH)
                "pinned" -> if (value is Boolean) pinned = value
                "name" -> if (value is String && value.isNotBlank()) name = value.trim().take(MAX_LIST_NAME_LENGTH)
            }
        }
        dao.upsertList(
            existing.copy(
                name = name,
                groupName = groupName,
                pinned = pinned,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteList(
        userId: String,
        listId: String,
        taskIdsInList: List<String>,
    ): Result<Unit> = try {
        dao.reassignTasks(listId, DEFAULT_TASKS_LIST_ID, System.currentTimeMillis())
        dao.deleteListById(listId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun addTask(
        userId: String,
        title: String,
        listId: String,
        myDay: Boolean,
        important: Boolean,
        dueDateEpochMs: Long?,
        reminderAtEpochMs: Long?,
        repeatRule: RepeatRule,
        note: String,
        steps: List<TaskStep>,
        pinned: Boolean,
        archived: Boolean,
        cardColor: TaskCardColor,
        labels: List<String>,
    ): Result<String> = try {
        val cleanTitle = title.trim().take(MAX_TITLE_LENGTH)
        require(cleanTitle.isNotEmpty()) { "عنوان کار نمی‌تواند خالی باشد." }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsertTask(
            LocalTodoTaskEntity(
                id = id,
                listId = listId.ifBlank { DEFAULT_TASKS_LIST_ID },
                title = cleanTitle,
                note = note.take(MAX_NOTE_LENGTH),
                completed = false,
                important = important,
                myDay = myDay,
                pinned = pinned,
                archived = archived,
                cardColorKey = cardColor.key,
                labelsJson = encodeLabels(labels),
                dueDateEpochMs = dueDateEpochMs,
                reminderAtEpochMs = reminderAtEpochMs,
                repeatRule = repeatRule.key,
                stepsJson = encodeSteps(steps),
                completedAtEpochMs = null,
                createdAtMs = now,
                updatedAtMs = now,
            ),
        )
        Result.success(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateTaskFields(
        userId: String,
        taskId: String,
        updates: Map<String, Any>,
    ): Result<Unit> = try {
        val existing = dao.getTaskById(taskId) ?: error("کار یافت نشد.")
        var title = existing.title
        var note = existing.note
        var listId = existing.listId
        var important = existing.important
        var myDay = existing.myDay
        var pinned = existing.pinned
        var archived = existing.archived
        var cardColorKey = existing.cardColorKey
        var labelsJson = existing.labelsJson
        var completed = existing.completed
        var dueDate = existing.dueDateEpochMs
        var reminderAt = existing.reminderAtEpochMs
        var completedAt = existing.completedAtEpochMs
        var repeatRule = existing.repeatRule
        var stepsJson = existing.stepsJson

        updates.forEach { (key, value) ->
            when (key) {
                "title" -> if (value is String) title = value.take(MAX_TITLE_LENGTH)
                "note" -> if (value is String) note = value.take(MAX_NOTE_LENGTH)
                "listId" -> if (value is String) listId = value.ifBlank { DEFAULT_TASKS_LIST_ID }
                "important" -> if (value is Boolean) important = value
                "myDay" -> if (value is Boolean) myDay = value
                "pinned" -> if (value is Boolean) pinned = value
                "archived" -> if (value is Boolean) archived = value
                "cardColorKey" -> if (value is String) cardColorKey = TaskCardColor.fromKey(value).key
                "labels" -> if (value is List<*>) {
                    labelsJson = encodeLabels(value.filterIsInstance<String>())
                }
                "completed" -> if (value is Boolean) completed = value
                "dueDateEpochMs" -> dueDate = when (value) {
                    is Long -> value
                    is Number -> value.toLong()
                    is FieldValue -> null
                    else -> dueDate
                }
                "reminderAtEpochMs" -> reminderAt = when (value) {
                    is Long -> value
                    is Number -> value.toLong()
                    is FieldValue -> null
                    else -> reminderAt
                }
                "completedAtEpochMs" -> completedAt = when (value) {
                    is Long -> value
                    is Number -> value.toLong()
                    is FieldValue -> null
                    else -> completedAt
                }
                "repeatRule" -> if (value is String) repeatRule = RepeatRule.fromKey(value).key
                "steps" -> if (value is List<*>) {
                    val parsed = value.mapNotNull { entry ->
                        val m = entry as? Map<*, *> ?: return@mapNotNull null
                        val sId = m["id"] as? String ?: return@mapNotNull null
                        val sTitle = m["title"] as? String ?: return@mapNotNull null
                        val sDone = m["done"] as? Boolean ?: false
                        TaskStep(sId, sTitle, sDone)
                    }
                    stepsJson = encodeSteps(parsed)
                }
            }
        }

        dao.upsertTask(
            existing.copy(
                title = title,
                note = note,
                listId = listId,
                important = important,
                myDay = myDay,
                pinned = pinned,
                archived = archived,
                cardColorKey = cardColorKey,
                labelsJson = labelsJson,
                completed = completed,
                dueDateEpochMs = dueDate,
                reminderAtEpochMs = reminderAt,
                completedAtEpochMs = completedAt,
                repeatRule = repeatRule,
                stepsJson = stepsJson,
                updatedAtMs = System.currentTimeMillis(),
            ),
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleTaskCompleted(
        userId: String,
        task: TodoTask,
    ): Result<Boolean> = try {
        val existing = dao.getTaskById(task.id) ?: error("کار یافت نشد.")
        val newCompleted = !existing.completed
        val now = System.currentTimeMillis()
        dao.upsertTask(
            existing.copy(
                completed = newCompleted,
                completedAtEpochMs = if (newCompleted) now else null,
                updatedAtMs = now,
            ),
        )
        var spawnedNext = false
        val rule = RepeatRule.fromKey(existing.repeatRule)
        if (newCompleted && rule != RepeatRule.NONE) {
            val nextDue = computeNextDueDate(existing.dueDateEpochMs, rule)
            val resetSteps = decodeSteps(existing.stepsJson).map { it.copy(done = false) }
            addTask(
                userId = GUEST_USER_ID,
                title = existing.title,
                listId = existing.listId,
                myDay = rule == RepeatRule.DAILY || existing.myDay,
                important = existing.important,
                dueDateEpochMs = nextDue,
                reminderAtEpochMs = shiftReminderForRepeat(existing.reminderAtEpochMs, rule),
                repeatRule = rule,
                note = existing.note,
                steps = resetSteps,
                pinned = existing.pinned,
                archived = false,
                cardColor = TaskCardColor.fromKey(existing.cardColorKey),
                labels = decodeLabels(existing.labelsJson),
            )
            spawnedNext = true
        }
        Result.success(spawnedNext)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteTask(userId: String, taskId: String): Result<Unit> = try {
        dao.deleteTaskById(taskId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun restoreTask(userId: String, task: TodoTask): Result<String> =
        addTask(
            userId = GUEST_USER_ID,
            title = task.title,
            listId = task.listId,
            myDay = task.myDay,
            important = task.important,
            dueDateEpochMs = task.dueDateEpochMs,
            reminderAtEpochMs = task.reminderAtEpochMs,
            repeatRule = RepeatRule.fromKey(task.repeatRule),
            note = task.note,
            steps = task.steps,
            pinned = task.pinned,
            archived = task.archived,
            cardColor = TaskCardColor.fromKey(task.cardColorKey),
            labels = task.labels,
        )

    override fun serializeSteps(steps: List<TaskStep>): List<Map<String, Any>> =
        steps
            .filter { it.title.trim().isNotEmpty() }
            .take(MAX_TASK_STEPS)
            .map { step ->
                mapOf(
                    "id" to step.id.ifBlank { UUID.randomUUID().toString() }.take(64),
                    "title" to step.title.trim().take(MAX_TITLE_LENGTH),
                    "done" to step.done,
                )
            }

    /**
     * One-time migration when a guest user signs in with Google.
     * Copies local lists and tasks into the cloud repository, then clears the local cache.
     */
    suspend fun migrateToCloud(targetUserId: String, cloudRepo: TodoDataSource): Int {
        val localLists = dao.getAllListsOnce()
        val localTasks = dao.getAllTasksOnce()
        if (localLists.isEmpty() && localTasks.isEmpty()) return 0

        val idMap = mutableMapOf<String, String>()
        localLists.forEach { localList ->
            val created = cloudRepo.addList(
                userId = targetUserId,
                name = localList.name,
                colorOption = ListColorOption.fromKey(localList.colorKey),
                iconOption = ListIconOption.fromKey(localList.iconKey),
                sortOrder = localList.sortOrder,
                groupName = localList.groupName,
                pinned = localList.pinned,
            )
            created.getOrNull()?.let { newId -> idMap[localList.id] = newId }
        }

        var migratedCount = 0
        localTasks.forEach { localTask ->
            val mappedListId = idMap[localTask.listId] ?: DEFAULT_TASKS_LIST_ID
            val res = cloudRepo.addTask(
                userId = targetUserId,
                title = localTask.title,
                listId = mappedListId,
                myDay = localTask.myDay,
                important = localTask.important,
                dueDateEpochMs = localTask.dueDateEpochMs,
                reminderAtEpochMs = localTask.reminderAtEpochMs,
                repeatRule = RepeatRule.fromKey(localTask.repeatRule),
                note = localTask.note,
                steps = decodeSteps(localTask.stepsJson),
                pinned = localTask.pinned,
                archived = localTask.archived,
                cardColor = TaskCardColor.fromKey(localTask.cardColorKey),
                labels = decodeLabels(localTask.labelsJson),
            )
            if (res.isSuccess) migratedCount++
        }

        dao.clearAllTasks()
        dao.clearAllLists()
        return migratedCount
    }

    private fun encodeSteps(steps: List<TaskStep>): String {
        val array = JSONArray()
        steps.take(MAX_TASK_STEPS).forEach { step ->
            array.put(
                JSONObject().apply {
                    put("id", step.id.ifBlank { UUID.randomUUID().toString() })
                    put("title", step.title.trim().take(MAX_TITLE_LENGTH))
                    put("done", step.done)
                },
            )
        }
        return array.toString()
    }

    private fun decodeSteps(json: String): List<TaskStep> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val title = obj.optString("title")
                    if (id.isNotBlank() && title.isNotBlank()) {
                        add(TaskStep(id = id, title = title, done = obj.optBoolean("done", false)))
                    }
                }
            }.take(MAX_TASK_STEPS)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeLabels(labels: List<String>): String {
        val array = JSONArray()
        labels.map { it.trim().take(MAX_LABEL_LENGTH) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_TASK_LABELS)
            .forEach { array.put(it) }
        return array.toString()
    }

    private fun decodeLabels(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optString(i).trim()
                    if (item.isNotEmpty()) add(item.take(MAX_LABEL_LENGTH))
                }
            }.distinct().take(MAX_TASK_LABELS)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun computeNextDueDate(baseEpochMs: Long?, rule: RepeatRule): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = baseEpochMs ?: System.currentTimeMillis()
        when (rule) {
            RepeatRule.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RepeatRule.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RepeatRule.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RepeatRule.NONE -> Unit
        }
        return cal.timeInMillis
    }

    private fun shiftReminderForRepeat(reminderEpochMs: Long?, rule: RepeatRule): Long? {
        if (reminderEpochMs == null || rule == RepeatRule.NONE) return null
        val cal = Calendar.getInstance()
        cal.timeInMillis = reminderEpochMs
        when (rule) {
            RepeatRule.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RepeatRule.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            RepeatRule.MONTHLY -> cal.add(Calendar.MONTH, 1)
            RepeatRule.NONE -> Unit
        }
        return cal.timeInMillis
    }
}
