package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MAX_LABEL_LENGTH
import com.example.data.MAX_TASK_LABELS
import com.example.data.MAX_TASK_STEPS
import com.example.data.MAX_TITLE_LENGTH
import com.example.data.RepeatRule
import com.example.data.TaskCardColor
import com.example.data.TaskStep
import com.example.ui.components.dayStartEpochMs
import com.example.ui.components.formatDueDateFa
import com.example.ui.components.formatReminderTimeFa
import com.example.ui.components.swatchColor
import com.example.ui.components.toPersianDigits
import java.util.Calendar

@Composable
internal fun CompactOptionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    valueText: String? = null,
    expanded: Boolean? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
        } else {
            if (!valueText.isNullOrBlank()) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
            if (expanded != null) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "بستن" else "باز کردن",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun SubtasksSection(
    steps: List<TaskStep>,
    onAddStep: (String) -> Unit,
    onToggleStep: (String) -> Unit,
    onDeleteStep: (String) -> Unit,
) {
    var expanded by remember(steps.isNotEmpty()) { mutableStateOf(steps.isNotEmpty()) }
    var newStepDraft by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            CompactOptionRow(
                icon = Icons.Rounded.Add,
                iconTint = MaterialTheme.colorScheme.primary,
                title = if (steps.isEmpty()) {
                    "افزودن زیرکار"
                } else {
                    "زیرکارها (${steps.count { it.done }.toPersianDigits()}/${steps.size.toPersianDigits()})"
                },
                expanded = expanded,
                onClick = { expanded = !expanded },
                modifier = Modifier.testTag("detail_subtasks_toggle"),
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    steps.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleStep(step.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (step.done) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        )
                                        .border(
                                            1.8.dp,
                                            if (step.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (step.done) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "انجام‌شده",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (step.done) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDeleteStep(step.id) }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "حذف زیرکار",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    if (steps.size < MAX_TASK_STEPS) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            OutlinedTextField(
                                value = newStepDraft,
                                onValueChange = { if (it.length <= MAX_TITLE_LENGTH) newStepDraft = it },
                                placeholder = { Text("مرحله جدید…") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (newStepDraft.trim().isNotEmpty()) {
                                            onAddStep(newStepDraft.trim())
                                            newStepDraft = ""
                                        }
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_step_input"),
                            )
                            IconButton(
                                onClick = {
                                    if (newStepDraft.trim().isNotEmpty()) {
                                        onAddStep(newStepDraft.trim())
                                        newStepDraft = ""
                                    }
                                },
                                enabled = newStepDraft.trim().isNotEmpty(),
                                modifier = Modifier.testTag("add_step_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "افزودن زیرکار",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DueDateScheduleSection(
    dueDateEpochMs: Long?,
    reminderAtEpochMs: Long?,
    activeRule: RepeatRule,
    onSetDueDate: (Long?) -> Unit,
    onOpenDatePicker: () -> Unit,
    onScheduleReminder: (Long?) -> Unit,
    onOpenReminderPicker: () -> Unit,
    onSetRepeatRule: (RepeatRule) -> Unit,
) {
    val hasDueDate = dueDateEpochMs != null || reminderAtEpochMs != null || activeRule != RepeatRule.NONE
    var showReminderOptions by remember { mutableStateOf(reminderAtEpochMs != null) }
    var showRepeatOptions by remember { mutableStateOf(activeRule != RepeatRule.NONE) }

    val toggleDueDate: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            onSetDueDate(dayStartEpochMs(0))
        } else {
            showReminderOptions = false
            showRepeatOptions = false
            if (reminderAtEpochMs != null) onScheduleReminder(null)
            if (activeRule != RepeatRule.NONE) onSetRepeatRule(RepeatRule.NONE)
            onSetDueDate(null)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable { toggleDueDate(!hasDueDate) }
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("detail_due_date_toggle"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = if (hasDueDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "سررسید دارد",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (dueDateEpochMs != null) {
                    Text(
                        text = formatDueDateFa(dueDateEpochMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Switch(
                checked = hasDueDate,
                onCheckedChange = toggleDueDate,
            )
        }

        AnimatedVisibility(
            visible = hasDueDate,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Quick due date chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val todayMs = dayStartEpochMs(0)
                    val tomorrowMs = dayStartEpochMs(1)
                    val nextWeekMs = dayStartEpochMs(7)
                    val isCustomDate = dueDateEpochMs != null &&
                        dueDateEpochMs != todayMs &&
                        dueDateEpochMs != tomorrowMs &&
                        dueDateEpochMs != nextWeekMs

                    FilterChip(
                        selected = dueDateEpochMs == todayMs,
                        onClick = { onSetDueDate(todayMs) },
                        label = { Text("امروز") },
                    )
                    FilterChip(
                        selected = dueDateEpochMs == tomorrowMs,
                        onClick = { onSetDueDate(tomorrowMs) },
                        label = { Text("فردا") },
                    )
                    FilterChip(
                        selected = dueDateEpochMs == nextWeekMs,
                        onClick = { onSetDueDate(nextWeekMs) },
                        label = { Text("هفته بعد") },
                    )
                    FilterChip(
                        selected = isCustomDate,
                        onClick = onOpenDatePicker,
                        label = { Text(if (isCustomDate && dueDateEpochMs != null) formatDueDateFa(dueDateEpochMs) else "انتخاب تاریخ") },
                    )
                }

                // Nested Reminder expandable row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showReminderOptions = !showReminderOptions }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("detail_reminder_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (reminderAtEpochMs != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "یادآور",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = reminderAtEpochMs?.let { formatReminderTimeFa(it) } ?: "تنظیم نشده",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reminderAtEpochMs != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(end = 4.dp),
                            )
                            Icon(
                                imageVector = if (showReminderOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        AnimatedVisibility(
                            visible = showReminderOptions,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val cal = Calendar.getInstance().apply {
                                            add(Calendar.HOUR_OF_DAY, 1)
                                            set(Calendar.SECOND, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        onScheduleReminder(cal.timeInMillis)
                                    },
                                    label = { Text("۱ ساعت دیگر") },
                                    modifier = Modifier.testTag("reminder_chip_1h"),
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val now = Calendar.getInstance()
                                        val tonight = Calendar.getInstance().apply {
                                            set(Calendar.HOUR_OF_DAY, 20)
                                            set(Calendar.MINUTE, 0)
                                            set(Calendar.SECOND, 0)
                                            set(Calendar.MILLISECOND, 0)
                                            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
                                        }
                                        onScheduleReminder(tonight.timeInMillis)
                                    },
                                    label = { Text("امشب ۲۰:۰۰") },
                                    modifier = Modifier.testTag("reminder_chip_tonight"),
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val tomorrow9 = Calendar.getInstance().apply {
                                            add(Calendar.DAY_OF_YEAR, 1)
                                            set(Calendar.HOUR_OF_DAY, 9)
                                            set(Calendar.MINUTE, 0)
                                            set(Calendar.SECOND, 0)
                                            set(Calendar.MILLISECOND, 0)
                                        }
                                        onScheduleReminder(tomorrow9.timeInMillis)
                                    },
                                    label = { Text("فردا ۰۹:۰۰") },
                                    modifier = Modifier.testTag("reminder_chip_tomorrow"),
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenReminderPicker,
                                    label = { Text("انتخاب زمان") },
                                    modifier = Modifier.testTag("reminder_chip_custom"),
                                )
                                if (reminderAtEpochMs != null) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onScheduleReminder(null) },
                                        label = { Text("حذف") },
                                        modifier = Modifier.testTag("reminder_chip_clear"),
                                    )
                                }
                            }
                        }
                    }
                }

                // Nested Repeat expandable row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { showRepeatOptions = !showRepeatOptions }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("detail_repeat_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Repeat,
                                contentDescription = null,
                                tint = if (activeRule != RepeatRule.NONE) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "تکرار",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = activeRule.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeRule != RepeatRule.NONE) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(end = 4.dp),
                            )
                            Icon(
                                imageVector = if (showRepeatOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        AnimatedVisibility(
                            visible = showRepeatOptions,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                RepeatRule.entries.forEach { rule ->
                                    FilterChip(
                                        selected = activeRule == rule,
                                        onClick = { onSetRepeatRule(rule) },
                                        label = { Text(rule.labelFa) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardColorPickerSection(
    activeCardColor: TaskCardColor,
    isDark: Boolean,
    onSetCardColor: (TaskCardColor) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        CompactOptionRow(
            icon = Icons.Rounded.Palette,
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
            title = "رنگ کارت",
            onClick = { expanded = !expanded },
            modifier = Modifier.testTag("detail_color_toggle"),
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(activeCardColor.swatchColor(isDark))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                    Text(
                        text = activeCardColor.labelFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "بستن" else "باز کردن",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            },
        )

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TaskCardColor.entries.forEach { option ->
                    val selected = activeCardColor == option
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onSetCardColor(option) }
                            .testTag("card_color_${option.key}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(option.swatchColor(isDark))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = option.labelFa,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LabelsPickerSection(
    labels: List<String>,
    availableLabels: List<String>,
    onAddLabel: (String) -> Unit,
    onRemoveLabel: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var newLabelDraft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth()) {
        CompactOptionRow(
            icon = Icons.Rounded.Label,
            iconTint = if (labels.isNotEmpty()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            title = "برچسب‌ها",
            valueText = if (labels.isEmpty()) "افزودن" else labels.joinToString("، ") { "#$it" },
            expanded = expanded,
            onClick = { expanded = !expanded },
            modifier = Modifier.testTag("detail_labels_toggle"),
        )

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (labels.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        labels.forEach { label ->
                            FilterChip(
                                selected = true,
                                onClick = { onRemoveLabel(label) },
                                label = { Text("#$label") },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "حذف برچسب",
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                            )
                        }
                    }
                }

                val suggestions = availableLabels
                    .filterNot { labels.contains(it) }
                    .take(6)
                if (suggestions.isNotEmpty() && labels.size < MAX_TASK_LABELS) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        suggestions.forEach { s ->
                            FilterChip(
                                selected = false,
                                onClick = { onAddLabel(s) },
                                label = { Text("+ $s") },
                            )
                        }
                    }
                }

                if (labels.size < MAX_TASK_LABELS) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = newLabelDraft,
                            onValueChange = { if (it.length <= MAX_LABEL_LENGTH) newLabelDraft = it },
                            placeholder = { Text("برچسب جدید…") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (newLabelDraft.trim().isNotEmpty()) {
                                        onAddLabel(newLabelDraft.trim())
                                        newLabelDraft = ""
                                    }
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_label_input"),
                        )
                        IconButton(
                            onClick = {
                                if (newLabelDraft.trim().isNotEmpty()) {
                                    onAddLabel(newLabelDraft.trim())
                                    newLabelDraft = ""
                                }
                            },
                            enabled = newLabelDraft.trim().isNotEmpty(),
                            modifier = Modifier.testTag("add_label_button"),
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "افزودن برچسب",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
