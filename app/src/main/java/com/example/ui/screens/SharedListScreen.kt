package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ListColorOption
import com.example.data.SharedTaskItem
import com.example.data.SharedTodoList
import com.example.data.TodoTask
import com.example.ui.components.TaskQuickAddBar
import com.example.ui.components.TaskRowCard
import com.example.ui.components.toColor
import com.example.ui.components.toPersianDigits

@Composable
fun SharedListScreen(
    sharedList: SharedTodoList,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenShareSheet: () -> Unit,
    onAddTask: (String) -> Unit,
    onToggleComplete: (SharedTaskItem) -> Unit,
    onToggleImportant: (SharedTaskItem) -> Unit,
    onOpenTaskDetail: (SharedTaskItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val accent = ListColorOption.fromKey(sharedList.colorKey).toColor()
    var showCompleted by remember { mutableStateOf(false) }

    val activeTasks = remember(sharedList.tasks) {
        sharedList.tasks.filter { !it.completed }
            .sortedWith(compareByDescending<SharedTaskItem> { it.important }.thenByDescending { it.createdAtEpochMs })
    }
    val completedTasks = remember(sharedList.tasks) {
        sharedList.tasks.filter { it.completed }
            .sortedByDescending { it.completedAtEpochMs ?: 0L }
    }
    val membersByUid = remember(sharedList.members) {
        sharedList.members.associate { it.uid to it.name }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        Surface(
            color = accent.copy(alpha = 0.13f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("shared_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = accent,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.18f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenShareSheet)
                            .testTag("shared_members_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Group,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${sharedList.members.size.toPersianDigits()} عضو",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenShareSheet,
                        modifier = Modifier.testTag("shared_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "اشتراک‌گذاری و کد دعوت",
                            tint = accent,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sharedList.name,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "کد دعوت: ${sharedList.inviteCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent.copy(alpha = 0.85f),
                        )
                    }
                    Text(
                        text = "${activeTasks.size.toPersianDigits()} کار",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.copy(alpha = 0.85f),
                    )
                }
            }
        }

        if (activeTasks.isEmpty() && completedTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "این لیست اشتراکی هنوز خالیه. اولین کار رو اضافه کن تا بقیه اعضا هم ببینند!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = activeTasks, key = { it.id }) { item ->
                    val creatorLabel = membersByUid[item.createdByUid]?.let { "توسط $it" }
                    TaskRowCard(
                        task = item.toDisplayTask(sharedList.id),
                        accentColor = accent,
                        originListName = creatorLabel,
                        showMyDayBadge = false,
                        onToggleComplete = { onToggleComplete(item) },
                        onToggleImportant = { onToggleImportant(item) },
                        onClick = { onOpenTaskDetail(item) },
                        modifier = Modifier.animateItem(),
                    )
                }

                if (completedTasks.isNotEmpty()) {
                    item(key = "shared_completed_header") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.1f),
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCompleted = !showCompleted },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (showCompleted) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "انجام‌شده (${completedTasks.size.toPersianDigits()})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                )
                            }
                        }
                    }

                    if (showCompleted) {
                        items(items = completedTasks, key = { "sdone_${it.id}" }) { item ->
                            TaskRowCard(
                                task = item.toDisplayTask(sharedList.id),
                                accentColor = accent,
                                originListName = membersByUid[item.createdByUid],
                                showMyDayBadge = false,
                                onToggleComplete = { onToggleComplete(item) },
                                onToggleImportant = { onToggleImportant(item) },
                                onClick = { onOpenTaskDetail(item) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            TaskQuickAddBar(
                accentColor = accent,
                placeholder = "افزودن کار مشترک…",
                onAddTask = onAddTask,
            )
        }
    }
}

fun SharedTaskItem.toDisplayTask(sharedListId: String): TodoTask = TodoTask(
    id = id,
    userId = createdByUid,
    listId = sharedListId,
    title = title,
    note = note,
    completed = completed,
    important = important,
    myDay = false,
    dueDateEpochMs = dueDateEpochMs,
    reminderAtEpochMs = reminderAtEpochMs,
    repeatRule = repeatRule,
    steps = steps,
    completedAtEpochMs = completedAtEpochMs,
)
