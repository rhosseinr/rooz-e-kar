package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import java.util.UUID

class TodoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : TodoDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("ابتدا با حساب گوگل وارد شوید.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("حساب کاربری تغییر کرده است؛ لطفاً دوباره تلاش کنید.")
        }
        return uid
    }

    private fun listsCollection(uid: String) =
        db.collection("users").document(uid).collection("lists")

    private fun tasksCollection(uid: String) =
        db.collection("users").document(uid).collection("tasks")

    override fun observeLists(userId: String): Flow<List<TodoList>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/lists"
        emitAll(
            listsCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> doc.toSafeTodoList() }
                        .sortedWith(compareBy<TodoList> { it.sortOrder }.thenBy { it.createdAt ?: Timestamp(0, 0) })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    override fun observeTasks(userId: String): Flow<List<TodoTask>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tasks"
        emitAll(
            tasksCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> doc.toSafeTodoTask() }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    private fun DocumentSnapshot.toSafeTodoList(): TodoList? {
        val data = data ?: return null
        return TodoList(
            id = id,
            userId = data["userId"] as? String ?: "",
            name = data["name"] as? String ?: "",
            colorKey = ListColorOption.fromKey(data["colorKey"] as? String).key,
            iconKey = ListIconOption.fromKey(data["iconKey"] as? String).key,
            groupName = (data["groupName"] as? String).orEmpty().trim().take(MAX_LIST_GROUP_NAME_LENGTH),
            pinned = data["pinned"] as? Boolean ?: false,
            sortOrder = (data["sortOrder"] as? Number)?.toLong() ?: 0L,
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        )
    }

    private fun DocumentSnapshot.toSafeTodoTask(): TodoTask? {
        val data = data ?: return null
        val rawSteps = data["steps"] as? List<*> ?: emptyList<Any>()
        val steps = rawSteps.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val stepId = map["id"] as? String ?: return@mapNotNull null
            val stepTitle = map["title"] as? String ?: return@mapNotNull null
            val stepDone = map["done"] as? Boolean ?: false
            TaskStep(id = stepId, title = stepTitle, done = stepDone)
        }.take(MAX_TASK_STEPS)

        val rawLabels = data["labels"] as? List<*> ?: emptyList<Any>()
        val labels = rawLabels.mapNotNull { (it as? String)?.trim()?.take(MAX_LABEL_LENGTH) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_TASK_LABELS)

        return TodoTask(
            id = id,
            userId = data["userId"] as? String ?: "",
            listId = data["listId"] as? String ?: DEFAULT_TASKS_LIST_ID,
            title = data["title"] as? String ?: "",
            note = data["note"] as? String ?: "",
            completed = data["completed"] as? Boolean ?: false,
            important = data["important"] as? Boolean ?: false,
            myDay = data["myDay"] as? Boolean ?: false,
            pinned = data["pinned"] as? Boolean ?: false,
            archived = data["archived"] as? Boolean ?: false,
            cardColorKey = TaskCardColor.fromKey(data["cardColorKey"] as? String).key,
            labels = labels,
            dueDateEpochMs = (data["dueDateEpochMs"] as? Number)?.toLong(),
            reminderAtEpochMs = (data["reminderAtEpochMs"] as? Number)?.toLong(),
            repeatRule = RepeatRule.fromKey(data["repeatRule"] as? String).key,
            steps = steps,
            completedAtEpochMs = (data["completedAtEpochMs"] as? Number)?.toLong(),
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        )
    }

    override suspend fun addList(
        userId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        sortOrder: Long,
        groupName: String,
        pinned: Boolean,
    ): Result<String> {
        var docPath = "users/$userId/lists"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(MAX_LIST_NAME_LENGTH)
            val cleanGroup = groupName.trim().take(MAX_LIST_GROUP_NAME_LENGTH)
            require(cleanName.isNotEmpty()) { "نام لیست نمی‌تواند خالی باشد." }
            val safeSortOrder = sortOrder.coerceIn(0L, 1_000_000L)
            val docRef = listsCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "colorKey" to colorOption.key,
                "iconKey" to iconOption.key,
                "groupName" to cleanGroup,
                "pinned" to pinned,
                "sortOrder" to safeSortOrder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateList(
        userId: String,
        listId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        groupName: String,
        pinned: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId/lists/$listId"
        return try {
            val uid = requireUserId(userId)
            require(listId.isNotBlank()) { "شناسه لیست نامعتبر است." }
            val cleanName = name.trim().take(MAX_LIST_NAME_LENGTH)
            val cleanGroup = groupName.trim().take(MAX_LIST_GROUP_NAME_LENGTH)
            require(cleanName.isNotEmpty()) { "نام لیست نمی‌تواند خالی باشد." }
            listsCollection(uid).document(listId).update(
                mapOf(
                    "name" to cleanName,
                    "colorKey" to colorOption.key,
                    "iconKey" to iconOption.key,
                    "groupName" to cleanGroup,
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateListMeta(
        userId: String,
        listId: String,
        updates: Map<String, Any>,
    ): Result<Unit> {
        val docPath = "users/$userId/lists/$listId"
        return try {
            val uid = requireUserId(userId)
            require(listId.isNotBlank()) { "شناسه لیست نامعتبر است." }
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            listsCollection(uid).document(listId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteList(
        userId: String,
        listId: String,
        taskIdsInList: List<String>,
    ): Result<Unit> {
        val docPath = "users/$userId/lists/$listId"
        return try {
            val uid = requireUserId(userId)
            require(listId.isNotBlank() && listId != DEFAULT_TASKS_LIST_ID) {
                "لیست پیش‌فرض قابل حذف نیست."
            }
            val batch = db.batch()
            // Move orphaned tasks back to default Tasks list cleanly
            taskIdsInList.forEach { taskId ->
                if (taskId.isNotBlank()) {
                    batch.update(
                        tasksCollection(uid).document(taskId),
                        mapOf(
                            "listId" to DEFAULT_TASKS_LIST_ID,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            batch.delete(listsCollection(uid).document(listId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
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
    ): Result<String> {
        var docPath = "users/$userId/tasks"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(MAX_TITLE_LENGTH)
            require(cleanTitle.isNotEmpty()) { "عنوان کار نمی‌تواند خالی باشد." }
            val cleanListId = listId.ifBlank { DEFAULT_TASKS_LIST_ID }
            val cleanNote = note.take(MAX_NOTE_LENGTH)
            val cleanLabels = labels.map { it.trim().take(MAX_LABEL_LENGTH) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(MAX_TASK_LABELS)
            val docRef = tasksCollection(uid).document()
            docPath = docRef.path
            val basePayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "listId" to cleanListId,
                "title" to cleanTitle,
                "note" to cleanNote,
                "completed" to false,
                "important" to important,
                "myDay" to myDay,
                "pinned" to pinned,
                "archived" to archived,
                "cardColorKey" to cardColor.key,
                "labels" to cleanLabels,
                "dueDateEpochMs" to dueDateEpochMs?.coerceAtLeast(0L),
                "reminderAtEpochMs" to reminderAtEpochMs?.coerceAtLeast(0L),
                "repeatRule" to repeatRule.key,
                "steps" to serializeSteps(steps),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanPayload = basePayload.filterValues { it != null }
            docRef.set(cleanPayload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateTaskFields(
        userId: String,
        taskId: String,
        updates: Map<String, Any>,
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "شناسه کار نامعتبر است." }
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            tasksCollection(uid).document(taskId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleTaskCompleted(
        userId: String,
        task: TodoTask,
    ): Result<Boolean> {
        val docPath = "users/$userId/tasks/${task.id}"
        return try {
            val uid = requireUserId(userId)
            val newCompleted = !task.completed
            val updates = mutableMapOf<String, Any>(
                "completed" to newCompleted,
                "completedAtEpochMs" to if (newCompleted) System.currentTimeMillis() else FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            tasksCollection(uid).document(task.id).update(updates).await()

            // Auto-create next occurrence for repeating tasks when completed
            var spawnedNext = false
            val rule = RepeatRule.fromKey(task.repeatRule)
            if (newCompleted && rule != RepeatRule.NONE) {
                val nextDueMs = computeNextDueDate(task.dueDateEpochMs, rule)
                val resetSteps = task.steps.map { it.copy(done = false) }
                addTask(
                    userId = uid,
                    title = task.title,
                    listId = task.listId,
                    myDay = rule == RepeatRule.DAILY || task.myDay,
                    important = task.important,
                    dueDateEpochMs = nextDueMs,
                    reminderAtEpochMs = shiftReminderForRepeat(task.reminderAtEpochMs, rule),
                    repeatRule = rule,
                    note = task.note,
                    steps = resetSteps,
                    pinned = task.pinned,
                    archived = false,
                    cardColor = TaskCardColor.fromKey(task.cardColorKey),
                    labels = task.labels,
                )
                spawnedNext = true
            }
            Result.success(spawnedNext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUserId(userId)
            require(taskId.isNotBlank()) { "شناسه کار نامعتبر است." }
            tasksCollection(uid).document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun restoreTask(userId: String, task: TodoTask): Result<String> {
        return addTask(
            userId = userId,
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
    }

    override fun serializeSteps(steps: List<TaskStep>): List<Map<String, Any>> {
        return steps
            .filter { it.title.trim().isNotEmpty() }
            .take(MAX_TASK_STEPS)
            .map { step ->
                mapOf(
                    "id" to step.id.ifBlank { UUID.randomUUID().toString() }.take(64),
                    "title" to step.title.trim().take(MAX_TITLE_LENGTH),
                    "done" to step.done,
                )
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
