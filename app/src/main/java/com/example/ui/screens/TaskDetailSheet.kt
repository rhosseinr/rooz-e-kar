package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.MAX_LABEL_LENGTH
import com.example.data.MAX_NOTE_LENGTH
import com.example.data.MAX_TASK_LABELS
import com.example.data.MAX_TASK_STEPS
import com.example.data.MAX_TITLE_LENGTH
import com.example.data.RepeatRule
import com.example.data.TaskCardColor
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.notifications.ReminderScheduler
import com.example.ui.components.containerColor
import com.example.ui.components.dayStartEpochMs
import com.example.ui.components.formatDueDateFa
import com.example.ui.components.formatReminderTimeFa
import com.example.ui.components.resolveOriginListName
import com.example.ui.components.swatchColor
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailSheet(
    task: TodoTask,
    lists: List<TodoList>,
    availableLabels: List<String> = emptyList(),
    isSharedTask: Boolean = false,
    onDismiss: () -> Unit,
    onToggleComplete: () -> Unit,
    onToggleImportant: () -> Unit,
    onTogglePin: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onSetCardColor: (TaskCardColor) -> Unit = {},
    onAddLabel: (String) -> Unit = {},
    onRemoveLabel: (String) -> Unit = {},
    onSetMyDay: (Boolean) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateNote: (String) -> Unit,
    onSetDueDate: (Long?) -> Unit,
    onSetReminder: (Long?) -> Unit,
    onSetRepeatRule: (RepeatRule) -> Unit,
    onMoveToList: (String) -> Unit,
    onAddStep: (String) -> Unit,
    onToggleStep: (String) -> Unit,
    onDeleteStep: (String) -> Unit,
    onDeleteTask: () -> Unit,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var titleDraft by remember(task.id, task.title) { mutableStateOf(task.title) }
    var noteDraft by remember(task.id, task.note) { mutableStateOf(task.note) }
    var newStepDraft by remember { mutableStateOf("") }
    var newLabelDraft by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showReminderDatePicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var pendingReminderDateUtcMs by remember { mutableStateOf<Long?>(null) }
    var pendingReminderEpochToSave by remember { mutableStateOf<Long?>(null) }
    var showListPicker by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingReminderEpochToSave?.let { onSetReminder(it) }
        } else {
            // Still persist the reminder time so it shows on task row and works once enabled
            pendingReminderEpochToSave?.let { onSetReminder(it) }
        }
        pendingReminderEpochToSave = null
    }

    val scheduleReminderWithPermission: (Long?) -> Unit = { epochMs ->
        if (epochMs == null) {
            onSetReminder(null)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingReminderEpochToSave = epochMs
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onSetReminder(epochMs)
        }
    }

    val activeRule = RepeatRule.fromKey(task.repeatRule)
    val activeCardColor = TaskCardColor.fromKey(task.cardColorKey)

    ModalBottomSheet(
        onDismissRequest = {
            if (titleDraft.trim().isNotEmpty() && titleDraft.trim() != task.title) {
                onUpdateTitle(titleDraft.trim())
            }
            if (noteDraft != task.note) {
                onUpdateNote(noteDraft)
            }
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = if (activeCardColor == TaskCardColor.DEFAULT) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            activeCardColor.containerColor()
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar: completion + editable title + star
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleComplete)
                        .testTag("detail_complete_toggle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (task.completed) MaterialTheme.colorScheme.primary else Color.Transparent,
                            )
                            .border(
                                2.dp,
                                if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (task.completed) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "انجام‌شده",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { if (it.length <= MAX_TITLE_LENGTH) titleDraft = it },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { onUpdateTitle(titleDraft) },
                    ),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_title_input"),
                )

                if (!isSharedTask) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.testTag("detail_pin_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (task.pinned) "برداشتن سنجاق" else "سنجاق کردن",
                            tint = if (task.pinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    IconButton(
                        onClick = onToggleArchive,
                        modifier = Modifier.testTag("detail_archive_toggle"),
                    ) {
                        Icon(
                            imageVector = if (task.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (task.archived) "بازگردانی از آرشیو" else "آرشیو",
                            tint = if (task.archived) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }

                IconButton(
                    onClick = onToggleImportant,
                    modifier = Modifier.testTag("detail_star_toggle"),
                ) {
                    Icon(
                        imageVector = if (task.important) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "اهمیت",
                        tint = if (task.important) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            // Steps / Subtasks Section
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "زیرکارها (${task.steps.count { it.done }.toPersianDigits()}/${task.steps.size.toPersianDigits()})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    task.steps.forEach { step ->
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
                                            contentDescription = null,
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
                    if (task.steps.size < MAX_TASK_STEPS) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = newStepDraft,
                                onValueChange = { if (it.length <= MAX_TITLE_LENGTH) newStepDraft = it },
                                placeholder = { Text("افزودن مرحله جدید…") },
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

            // Add to My Day Toggle (personal tasks only)
            if (!isSharedTask) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (task.myDay) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetMyDay(!task.myDay) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("detail_my_day_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = if (task.myDay) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "افزودن به روز من",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = task.myDay,
                            onCheckedChange = onSetMyDay,
                        )
                    }
                }
            }

            // Due Date Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = task.dueDateEpochMs?.let { "سررسید: ${formatDueDateFa(it)}" } ?: "تاریخ سررسید",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = task.dueDateEpochMs == dayStartEpochMs(0),
                        onClick = { onSetDueDate(dayStartEpochMs(0)) },
                        label = { Text("امروز") },
                    )
                    FilterChip(
                        selected = task.dueDateEpochMs == dayStartEpochMs(1),
                        onClick = { onSetDueDate(dayStartEpochMs(1)) },
                        label = { Text("فردا") },
                    )
                    FilterChip(
                        selected = task.dueDateEpochMs == dayStartEpochMs(7),
                        onClick = { onSetDueDate(dayStartEpochMs(7)) },
                        label = { Text("هفته آینده") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showDatePicker = true },
                        label = { Text("انتخاب تاریخ") },
                    )
                    if (task.dueDateEpochMs != null) {
                        FilterChip(
                            selected = false,
                            onClick = { onSetDueDate(null) },
                            label = { Text("حذف تاریخ") },
                        )
                    }
                }
            }

            // Reminder / Notification Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = task.reminderAtEpochMs?.let { "یادآور: ${formatReminderTimeFa(it)}" }
                            ?: "یادآور (ساعت سررسید)",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                FlowRow(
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
                            scheduleReminderWithPermission(cal.timeInMillis)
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
                            scheduleReminderWithPermission(tonight.timeInMillis)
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
                            scheduleReminderWithPermission(tomorrow9.timeInMillis)
                        },
                        label = { Text("فردا ۰۹:۰۰") },
                        modifier = Modifier.testTag("reminder_chip_tomorrow"),
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showReminderDatePicker = true },
                        label = { Text("انتخاب ساعت و تاریخ") },
                        modifier = Modifier.testTag("reminder_chip_custom"),
                    )
                    if (task.reminderAtEpochMs != null) {
                        FilterChip(
                            selected = false,
                            onClick = { scheduleReminderWithPermission(null) },
                            label = { Text("حذف یادآور") },
                            modifier = Modifier.testTag("reminder_chip_clear"),
                        )
                    }
                }
            }

            // Repeat Rule Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text("تکرار", style = MaterialTheme.typography.titleSmall)
                }
                FlowRow(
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

            // Move to List Picker (personal tasks only)
            if (!isSharedTask) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showListPicker = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "لیست: ${resolveOriginListName(task.listId, lists)}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showListPicker,
                        onDismissRequest = { showListPicker = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("کارها (پیش‌فرض)") },
                            onClick = {
                                showListPicker = false
                                onMoveToList(DEFAULT_TASKS_LIST_ID)
                            },
                        )
                        lists.forEach { customList ->
                            DropdownMenuItem(
                                text = { Text(customList.name) },
                                onClick = {
                                    showListPicker = false
                                    onMoveToList(customList.id)
                                },
                            )
                        }
                    }
                }
            }

            // Card Color Picker (Google Keep style, personal tasks)
            if (!isSharedTask) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "رنگ کارت (کیپ)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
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
                                        .size(32.dp)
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

                // Labels Manager (Google Keep style)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Label,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "برچسب‌ها (${task.labels.size.toPersianDigits()}/${MAX_TASK_LABELS.toPersianDigits()})",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    if (task.labels.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            task.labels.forEach { label ->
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
                        .filterNot { task.labels.contains(it) }
                        .take(6)
                    if (suggestions.isNotEmpty() && task.labels.size < MAX_TASK_LABELS) {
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
                    if (task.labels.size < MAX_TASK_LABELS) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = newLabelDraft,
                                onValueChange = { if (it.length <= MAX_LABEL_LENGTH) newLabelDraft = it },
                                placeholder = { Text("برچسب جدید (مثلاً فوری، خرید)…") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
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

            // Note field
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { if (it.length <= MAX_NOTE_LENGTH) noteDraft = it },
                label = { Text("یادداشت") },
                placeholder = { Text("جزئیات، لینک یا توضیح اضافی…") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_note_input"),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onDeleteTask()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_delete_button"),
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حذف کار", color = MaterialTheme.colorScheme.error)
                }

                androidx.compose.material3.Button(
                    onClick = {
                        if (titleDraft.trim().isNotEmpty() && titleDraft.trim() != task.title) {
                            onUpdateTitle(titleDraft.trim())
                        }
                        if (noteDraft != task.note) {
                            onUpdateNote(noteDraft)
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_save_button"),
                ) {
                    Text("ذخیره و بستن")
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = task.dueDateEpochMs ?: dayStartEpochMs(0),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onSetDueDate(it) }
                        showDatePicker = false
                    },
                ) {
                    Text("تأیید")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("انصراف")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showReminderDatePicker) {
        val baseMs = task.reminderAtEpochMs ?: task.dueDateEpochMs ?: System.currentTimeMillis()
        val remDateState = rememberDatePickerState(initialSelectedDateMillis = baseMs)
        DatePickerDialog(
            onDismissRequest = { showReminderDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingReminderDateUtcMs = remDateState.selectedDateMillis ?: baseMs
                        showReminderDatePicker = false
                        showReminderTimePicker = true
                    },
                ) {
                    Text("انتخاب ساعت")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDatePicker = false }) {
                    Text("انصراف")
                }
            },
        ) {
            DatePicker(state = remDateState)
        }
    }

    if (showReminderTimePicker) {
        val existingCal = Calendar.getInstance().apply {
            timeInMillis = task.reminderAtEpochMs ?: (System.currentTimeMillis() + 3_600_000L)
        }
        val timeState = rememberTimePickerState(
            initialHour = existingCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = existingCal.get(Calendar.MINUTE),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showReminderTimePicker = false },
            title = { Text("انتخاب ساعت یادآور") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pendingReminderDateUtcMs ?: System.currentTimeMillis()
                        }
                        val localCal = Calendar.getInstance().apply {
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            set(Calendar.HOUR_OF_DAY, timeState.hour)
                            set(Calendar.MINUTE, timeState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        showReminderTimePicker = false
                        scheduleReminderWithPermission(localCal.timeInMillis)
                    },
                ) {
                    Text("تنظیم یادآور")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimePicker = false }) {
                    Text("انصراف")
                }
            },
        )
    }
}
