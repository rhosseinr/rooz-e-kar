package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val MAX_SHARED_TASKS = 200
const val MAX_SHARED_MEMBERS = 25

@Keep
@IgnoreExtraProperties
data class ListMember(
    val uid: String = "",
    val name: String = "",
)

@Keep
@IgnoreExtraProperties
data class SharedTaskItem(
    val id: String = "",
    val title: String = "",
    val note: String = "",
    val completed: Boolean = false,
    val important: Boolean = false,
    val dueDateEpochMs: Long? = null,
    val reminderAtEpochMs: Long? = null,
    val repeatRule: String = RepeatRule.NONE.key,
    val steps: List<TaskStep> = emptyList(),
    val completedAtEpochMs: Long? = null,
    val createdByUid: String = "",
    val createdAtEpochMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class SharedTodoList(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val colorKey: String = ListColorOption.BLUE.key,
    val iconKey: String = ListIconOption.LIST.key,
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val members: List<ListMember> = emptyList(),
    val tasks: List<SharedTaskItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
