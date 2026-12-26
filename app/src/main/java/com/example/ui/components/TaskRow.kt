package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.RepeatRule
import com.example.data.TodoTask

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskRowCard(
    task: TodoTask,
    accentColor: Color,
    originListName: String?,
    showMyDayBadge: Boolean,
    onToggleComplete: () -> Unit,
    onToggleImportant: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val checkScale by animateFloatAsState(
        targetValue = if (task.completed) 1.0f else 0.94f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "checkScale",
    )
    val checkBg by animateColorAsState(
        targetValue = if (task.completed) accentColor else Color.Transparent,
        label = "checkBg",
    )
    val starScale by animateFloatAsState(
        targetValue = if (task.important) 1.1f else 1.0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 450f),
        label = "starScale",
    )

    val overdue = !task.completed && isOverdue(task.dueDateEpochMs)
    val dueColor = when {
        overdue -> MaterialTheme.colorScheme.error
        isToday(task.dueDateEpochMs) -> accentColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val doneSteps = task.steps.count { it.done }
    val hasMeta = originListName != null ||
        (showMyDayBadge && task.myDay) ||
        task.dueDateEpochMs != null ||
        task.reminderAtEpochMs != null ||
        task.steps.isNotEmpty() ||
        task.note.isNotBlank() ||
        RepeatRule.fromKey(task.repeatRule) != RepeatRule.NONE

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (task.completed) 0.dp else 1.dp,
        shadowElevation = if (task.completed) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("task_item_${task.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Circular completion toggle (48dp touch target)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleComplete)
                    .testTag("task_check_${task.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(23.dp)
                        .scale(checkScale)
                        .clip(CircleShape)
                        .background(checkBg)
                        .border(
                            width = 2.dp,
                            color = if (task.completed) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.outline
                            },
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (task.completed) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "انجام‌شده",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            // Title & metadata
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (hasMeta) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (originListName != null) {
                            Text(
                                text = originListName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (showMyDayBadge && task.myDay) {
                            MetaBadge(
                                icon = Icons.Rounded.WbSunny,
                                label = "روز من",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (task.steps.isNotEmpty()) {
                            MetaBadge(
                                icon = Icons.Rounded.Checklist,
                                label = "${doneSteps.toPersianDigits()} از ${task.steps.size.toPersianDigits()}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        task.dueDateEpochMs?.let { dueMs ->
                            MetaBadge(
                                icon = Icons.Rounded.CalendarToday,
                                label = formatDueDateFa(dueMs),
                                tint = dueColor,
                            )
                        }
                        task.reminderAtEpochMs?.let { remMs ->
                            val remPast = !task.completed && isReminderPastDue(remMs)
                            MetaBadge(
                                icon = Icons.Rounded.NotificationsActive,
                                label = formatReminderTimeFa(remMs),
                                tint = if (remPast) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                            )
                        }
                        if (RepeatRule.fromKey(task.repeatRule) != RepeatRule.NONE) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "تکرارشونده",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        if (task.note.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = "دارای یادداشت",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }

            // Star / important toggle (48dp touch target)
            IconButton(
                onClick = onToggleImportant,
                modifier = Modifier.testTag("task_star_${task.id}"),
            ) {
                Icon(
                    imageVector = if (task.important) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (task.important) "برداشتن از مهم‌ها" else "مهم کردن",
                    tint = if (task.important) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(23.dp)
                        .scale(starScale),
                )
            }
        }
    }
}

@Composable
private fun MetaBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = tint,
        )
    }
}

fun resolveOriginListName(taskListId: String, lists: List<com.example.data.TodoList>): String {
    if (taskListId == DEFAULT_TASKS_LIST_ID) return "کارها"
    return lists.firstOrNull { it.id == taskListId }?.name ?: "کارها"
}
