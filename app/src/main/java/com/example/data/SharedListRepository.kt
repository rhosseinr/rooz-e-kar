package com.example.data

import com.google.firebase.Firebase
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
import java.security.SecureRandom
import java.util.Calendar
import java.util.UUID

class SharedListRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val sharedListsCol get() = db.collection("shared_lists")
    private val invitesCol get() = db.collection("list_invites")

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("برای اشتراک‌گذاری باید با حساب گوگل وارد شوید.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("حساب کاربری تغییر کرده است.")
        }
        return uid
    }

    fun observeSharedLists(userId: String): Flow<List<SharedTodoList>> = flow {
        val uid = requireUserId(userId)
        val path = "shared_lists"
        emitAll(
            sharedListsCol
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents
                        .mapNotNull { doc -> doc.toSafeSharedList() }
                        .sortedByDescending { it.updatedAt ?: it.createdAt }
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

    suspend fun createSharedListFromExisting(
        userId: String,
        ownerDisplayName: String,
        sourceName: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        initialTasks: List<TodoTask>,
    ): Result<String> {
        var path = "shared_lists"
        return try {
            val uid = requireUserId(userId)
            val cleanName = sourceName.trim().take(MAX_LIST_NAME_LENGTH)
            require(cleanName.isNotEmpty()) { "نام لیست نمی‌تواند خالی باشد." }
            val cleanOwnerName = ownerDisplayName.trim().ifBlank { "مالک لیست" }.take(80)
            val inviteCode = generateInviteCode()
            val docRef = sharedListsCol.document()
            path = docRef.path

            val sharedTasks = initialTasks.take(MAX_SHARED_TASKS).map { task ->
                serializeSharedTask(
                    SharedTaskItem(
                        id = task.id.ifBlank { UUID.randomUUID().toString() }.replace("-", "").take(32),
                        title = task.title,
                        note = task.note,
                        completed = task.completed,
                        important = task.important,
                        dueDateEpochMs = task.dueDateEpochMs,
                        reminderAtEpochMs = task.reminderAtEpochMs,
                        repeatRule = task.repeatRule,
                        steps = task.steps,
                        completedAtEpochMs = task.completedAtEpochMs,
                        createdByUid = uid,
                        createdAtEpochMs = task.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    ),
                )
            }

            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "colorKey" to colorOption.key,
                    "iconKey" to iconOption.key,
                    "inviteCode" to inviteCode,
                    "memberUids" to listOf(uid),
                    "members" to listOf(mapOf("uid" to uid, "name" to cleanOwnerName)),
                    "tasks" to sharedTasks,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                invitesCol.document(inviteCode),
                mapOf(
                    "ownerId" to uid,
                    "listId" to docRef.id,
                    "listName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinByInviteCode(
        userId: String,
        displayName: String,
        rawCode: String,
    ): Result<String> {
        val code = rawCode.trim().uppercase()
        var path = "list_invites/$code"
        return try {
            val uid = requireUserId(userId)
            require(code.matches(Regex("^[A-Z0-9]{6}$"))) {
                "کد دعوت باید دقیقاً ۶ حرف یا عدد انگلیسی باشد."
            }
            val inviteSnap = invitesCol.document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("این کد دعوت پیدا نشد یا منقضی شده است."))
            }
            val listId = inviteSnap.getString("listId")
                ?: return Result.failure(IllegalStateException("اطلاعات دعوت نامعتبر است."))
            path = "shared_lists/$listId"
            val cleanName = displayName.trim().ifBlank { "همکار" }.take(80)

            db.runTransaction { transaction ->
                val listRef = sharedListsCol.document(listId)
                val snap = transaction.get(listRef)
                if (!snap.exists()) {
                    throw IllegalStateException("این لیست دیگر وجود ندارد.")
                }
                val currentUids = (snap.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                if (uid in currentUids) return@runTransaction
                if (currentUids.size >= MAX_SHARED_MEMBERS) {
                    throw IllegalStateException("ظرفیت اعضای این لیست تکمیل شده است.")
                }
                val currentMembers = parseMembers(snap.get("members"))
                    .map { mapOf("uid" to it.uid, "name" to it.name) }
                transaction.update(
                    listRef,
                    mapOf(
                        "memberUids" to (currentUids + uid),
                        "members" to (currentMembers + mapOf("uid" to uid, "name" to cleanName)),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()

            Result.success(listId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSharedListMeta(
        userId: String,
        listId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
    ): Result<Unit> {
        val path = "shared_lists/$listId"
        return try {
            requireUserId(userId)
            val cleanName = name.trim().take(MAX_LIST_NAME_LENGTH)
            require(cleanName.isNotEmpty()) { "نام لیست نمی‌تواند خالی باشد." }
            sharedListsCol.document(listId).update(
                mapOf(
                    "name" to cleanName,
                    "colorKey" to colorOption.key,
                    "iconKey" to iconOption.key,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun mutateTasks(
        userId: String,
        listId: String,
        transform: (List<SharedTaskItem>, String) -> List<SharedTaskItem>,
    ): Result<Unit> {
        val path = "shared_lists/$listId"
        return try {
            val uid = requireUserId(userId)
            db.runTransaction { transaction ->
                val listRef = sharedListsCol.document(listId)
                val snap = transaction.get(listRef)
                if (!snap.exists()) {
                    throw IllegalStateException("این لیست اشتراکی دیگر وجود ندارد.")
                }
                val currentTasks = parseTasks(snap.get("tasks"))
                val nextTasks = transform(currentTasks, uid).take(MAX_SHARED_TASKS)
                transaction.update(
                    listRef,
                    mapOf(
                        "tasks" to nextTasks.map { serializeSharedTask(it) },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSharedTask(
        userId: String,
        listId: String,
        title: String,
    ): Result<Unit> = mutateTasks(userId, listId) { current, uid ->
        val cleanTitle = title.trim().take(MAX_TITLE_LENGTH)
        require(cleanTitle.isNotEmpty()) { "عنوان کار نمی‌تواند خالی باشد." }
        if (current.size >= MAX_SHARED_TASKS) {
            throw IllegalStateException("سقف کارهای این لیست اشتراکی پر شده است.")
        }
        val newTask = SharedTaskItem(
            id = UUID.randomUUID().toString().replace("-", "").take(24),
            title = cleanTitle,
            note = "",
            completed = false,
            important = false,
            dueDateEpochMs = null,
            repeatRule = RepeatRule.NONE.key,
            steps = emptyList(),
            completedAtEpochMs = null,
            createdByUid = uid,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        listOf(newTask) + current
    }

    suspend fun toggleSharedTaskCompleted(
        userId: String,
        listId: String,
        taskId: String,
    ): Result<Unit> = mutateTasks(userId, listId) { current, uid ->
        val target = current.firstOrNull { it.id == taskId } ?: return@mutateTasks current
        val newCompleted = !target.completed
        val updated = current.map { item ->
            if (item.id == taskId) {
                item.copy(
                    completed = newCompleted,
                    completedAtEpochMs = if (newCompleted) System.currentTimeMillis() else null,
                )
            } else {
                item
            }
        }
        val rule = RepeatRule.fromKey(target.repeatRule)
        if (newCompleted && rule != RepeatRule.NONE && updated.size < MAX_SHARED_TASKS) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = target.dueDateEpochMs ?: System.currentTimeMillis()
                when (rule) {
                    RepeatRule.DAILY -> add(Calendar.DAY_OF_YEAR, 1)
                    RepeatRule.WEEKLY -> add(Calendar.WEEK_OF_YEAR, 1)
                    RepeatRule.MONTHLY -> add(Calendar.MONTH, 1)
                    RepeatRule.NONE -> Unit
                }
            }
            val nextReminder = target.reminderAtEpochMs?.let { remMs ->
                Calendar.getInstance().apply {
                    timeInMillis = remMs
                    when (rule) {
                        RepeatRule.DAILY -> add(Calendar.DAY_OF_YEAR, 1)
                        RepeatRule.WEEKLY -> add(Calendar.WEEK_OF_YEAR, 1)
                        RepeatRule.MONTHLY -> add(Calendar.MONTH, 1)
                        RepeatRule.NONE -> Unit
                    }
                }.timeInMillis
            }
            val nextItem = target.copy(
                id = UUID.randomUUID().toString().replace("-", "").take(24),
                completed = false,
                completedAtEpochMs = null,
                dueDateEpochMs = cal.timeInMillis,
                reminderAtEpochMs = nextReminder,
                steps = target.steps.map { it.copy(done = false) },
                createdByUid = uid,
                createdAtEpochMs = System.currentTimeMillis(),
            )
            listOf(nextItem) + updated
        } else {
            updated
        }
    }

    suspend fun removeMember(
        userId: String,
        listId: String,
        targetMemberUid: String,
    ): Result<Unit> {
        val path = "shared_lists/$listId"
        return try {
            requireUserId(userId)
            db.runTransaction { transaction ->
                val ref = sharedListsCol.document(listId)
                val snap = transaction.get(ref)
                if (!snap.exists()) return@runTransaction
                val currentUids = (snap.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                val currentMembers = parseMembers(snap.get("members"))
                transaction.update(
                    ref,
                    mapOf(
                        "memberUids" to currentUids.filterNot { it == targetMemberUid },
                        "members" to currentMembers
                            .filterNot { it.uid == targetMemberUid }
                            .map { mapOf("uid" to it.uid, "name" to it.name) },
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedList(
        userId: String,
        list: SharedTodoList,
    ): Result<Unit> {
        val path = "shared_lists/${list.id}"
        return try {
            requireUserId(userId)
            val batch = db.batch()
            batch.delete(sharedListsCol.document(list.id))
            if (list.inviteCode.matches(Regex("^[A-Z0-9]{6}$"))) {
                batch.delete(invitesCol.document(list.inviteCode))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toSafeSharedList(): SharedTodoList? {
        val data = data ?: return null
        val uids = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return SharedTodoList(
            id = id,
            ownerId = data["ownerId"] as? String ?: "",
            name = data["name"] as? String ?: "",
            colorKey = ListColorOption.fromKey(data["colorKey"] as? String).key,
            iconKey = ListIconOption.fromKey(data["iconKey"] as? String).key,
            inviteCode = data["inviteCode"] as? String ?: "",
            memberUids = uids,
            members = parseMembers(data["members"]),
            tasks = parseTasks(data["tasks"]),
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        )
    }

    private fun parseMembers(raw: Any?): List<ListMember> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val uid = map["uid"] as? String ?: return@mapNotNull null
            val name = map["name"] as? String ?: "کاربر"
            ListMember(uid = uid, name = name)
        }
    }

    private fun parseTasks(raw: Any?): List<SharedTaskItem> {
        val list = raw as? List<*> ?: return emptyList()
        return list.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val title = m["title"] as? String ?: return@mapNotNull null
            val rawSteps = m["steps"] as? List<*> ?: emptyList<Any>()
            val steps = rawSteps.mapNotNull { sEntry ->
                val sm = sEntry as? Map<*, *> ?: return@mapNotNull null
                val sid = sm["id"] as? String ?: return@mapNotNull null
                val stitle = sm["title"] as? String ?: return@mapNotNull null
                val sdone = sm["done"] as? Boolean ?: false
                TaskStep(sid, stitle, sdone)
            }.take(MAX_TASK_STEPS)
            SharedTaskItem(
                id = id,
                title = title,
                note = m["note"] as? String ?: "",
                completed = m["completed"] as? Boolean ?: false,
                important = m["important"] as? Boolean ?: false,
                dueDateEpochMs = (m["dueDateEpochMs"] as? Number)?.toLong(),
                reminderAtEpochMs = (m["reminderAtEpochMs"] as? Number)?.toLong(),
                repeatRule = RepeatRule.fromKey(m["repeatRule"] as? String).key,
                steps = steps,
                completedAtEpochMs = (m["completedAtEpochMs"] as? Number)?.toLong(),
                createdByUid = m["createdByUid"] as? String ?: "",
                createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
            )
        }
    }

    private fun serializeSharedTask(t: SharedTaskItem): Map<String, Any> {
        val safeSteps = t.steps
            .filter { it.title.trim().isNotEmpty() }
            .take(MAX_TASK_STEPS)
            .map { s ->
                mapOf(
                    "id" to s.id.ifBlank { UUID.randomUUID().toString() }.take(64),
                    "title" to s.title.trim().take(MAX_TITLE_LENGTH),
                    "done" to s.done,
                )
            }
        return mutableMapOf<String, Any?>(
            "id" to t.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "").ifBlank { UUID.randomUUID().toString().replace("-", "") }.take(64),
            "title" to t.title.trim().take(MAX_TITLE_LENGTH),
            "note" to t.note.take(MAX_NOTE_LENGTH),
            "completed" to t.completed,
            "important" to t.important,
            "dueDateEpochMs" to t.dueDateEpochMs?.coerceAtLeast(0L),
            "reminderAtEpochMs" to t.reminderAtEpochMs?.coerceAtLeast(0L),
            "repeatRule" to RepeatRule.fromKey(t.repeatRule).key,
            "steps" to safeSteps,
            "completedAtEpochMs" to t.completedAtEpochMs?.coerceAtLeast(0L),
            "createdByUid" to t.createdByUid.ifBlank { "unknown" }.take(128),
            "createdAtEpochMs" to t.createdAtEpochMs.coerceAtLeast(0L),
        ).filterValues { it != null } as Map<String, Any>
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }
}
