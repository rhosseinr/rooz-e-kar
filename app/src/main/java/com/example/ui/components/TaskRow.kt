package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.RepeatRule
import com.example.data.TaskCardColor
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
        targetValue = if (task.important) 1.12f else 1.0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 450f),
        label = "starScale",
    )

    val cardColor = TaskCardColor.fromKey(task.cardColorKey)
    val bgColor by animateColorAsState(
        targetValue = cardColor.containerColor(),
        label = "cardBg",
    )
    val border = if (cardColor != TaskCardColor.DEFAULT || task.pinned) {
        BorderStroke(1.dp, if (task.pinned && cardColor == TaskCardColor.DEFAULT) accentColor.copy(alpha = 0.35f) else cardColor.borderColor())
    } else {
        null
    }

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
        task.labels.isNotEmpty() ||
        task.pinned ||
        RepeatRule.fromKey(task.repeatRule) != RepeatRule.NONE

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = border,
        tonalElevation = if (task.completed || cardColor != TaskCardColor.DEFAULT) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("task_item_${task.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                                color = if (task.completed) accentColor else MaterialTheme.colorScheme.outline,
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

                // Title, note preview, labels & metadata
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (task.pinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "سنجاق‌شده",
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (task.pinned && !task.completed) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (task.completed) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }

                    if (task.note.isNotBlank() && !task.completed) {
                        Text(
                            text = task.note.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (hasMeta) {
                        Spacer(modifier = Modifier.height(1.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            task.labels.take(3).forEach { label ->
                                LabelMiniChip(label = label)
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

            if (task.steps.isNotEmpty() && !task.completed) {
                LinearProgressIndicator(
                    progress = { doneSteps.toFloat() / task.steps.size.toFloat() },
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp)
                        .height(3.dp),
                )
            }
        }
    }
}

/**
 * Google Keep-inspired card for 2-column staggered grid layout.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskGridCard(
    task: TodoTask,
    accentColor: Color,
    originListName: String?,
    onToggleComplete: () -> Unit,
    onToggleImportant: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardColor = TaskCardColor.fromKey(task.cardColorKey)
    val bgColor by animateColorAsState(
        targetValue = cardColor.containerColor(),
        label = "gridCardBg",
    )
    val doneSteps = task.steps.count { it.done }
    val overdue = !task.completed && isOverdue(task.dueDateEpochMs)
    val dueColor = when {
        overdue -> MaterialTheme.colorScheme.error
        isToday(task.dueDateEpochMs) -> accentColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (task.pinned && cardColor == TaskCardColor.DEFAULT) {
                accentColor.copy(alpha = 0.4f)
            } else {
                cardColor.borderColor()
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("task_grid_item_${task.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header row: Check + Pin + Star
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleComplete)
                        .testTag("task_grid_check_${task.id}"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .size(21.dp)
                            .clip(CircleShape)
                            .background(if (task.completed) accentColor else Color.Transparent)
                            .border(
                                width = 1.8.dp,
                                color = if (task.completed) accentColor else MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (task.completed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "انجام‌شده",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.pinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "سنجاق‌شده",
                            tint = accentColor,
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .size(15.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleImportant,
                        modifier = Modifier.testTag("task_grid_star_${task.id}"),
                    ) {
                        Icon(
                            imageVector = if (task.important) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (task.important) "برداشتن از مهم‌ها" else "مهم کردن",
                            tint = if (task.important) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Title
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )

            // Note preview (Keep-style)
            if (task.note.isNotBlank()) {
                Text(
                    text = task.note.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Mini checklist preview (up to 3 steps)
            if (task.steps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    task.steps.take(3).forEach { step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (step.done) accentColor.copy(alpha = 0.7f) else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (step.done) accentColor else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(3.dp),
                                    ),
                            )
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (task.steps.size > 3) {
                        Text(
                            text = "+ ${(task.steps.size - 3).toPersianDigits()} مورد دیگر (${doneSteps.toPersianDigits()}/${task.steps.size.toPersianDigits()})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Footer badges & labels
            if (task.dueDateEpochMs != null || task.labels.isNotEmpty() || originListName != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    task.dueDateEpochMs?.let { dueMs ->
                        MetaBadge(
                            icon = Icons.Rounded.CalendarToday,
                            label = formatDueDateFa(dueMs),
                            tint = dueColor,
                        )
                    }
                    task.labels.take(2).forEach { label ->
                        LabelMiniChip(label = label)
                    }
                    if (originListName != null && task.labels.isEmpty()) {
                        Text(
                            text = originListName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabelMiniChip(label: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    ) {
        Text(
            text = "#$label",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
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
