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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.MAX_NOTE_LENGTH
import com.example.data.MAX_TITLE_LENGTH
import com.example.data.RepeatRule
import com.example.data.TaskCardColor
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.notifications.ReminderScheduler
import com.example.ui.components.containerColor
import com.example.ui.components.dayStartEpochMs
import com.example.ui.components.resolveOriginListName
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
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
    var showDatePicker by remember { mutableStateOf(false) }
    var showReminderDatePicker by remember { mutableStateOf(false) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var pendingReminderDateUtcMs by remember { mutableStateOf<Long?>(null) }
    var pendingReminderEpochToSave by remember { mutableStateOf<Long?>(null) }
    var showListPicker by remember { mutableStateOf(false) }
    var showMoreActions by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        pendingReminderEpochToSave?.let { onSetReminder(it) }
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

    val saveDraftsAndDismiss: () -> Unit = {
        val cleanTitle = titleDraft.trim()
        if (cleanTitle.isNotEmpty() && cleanTitle != task.title) {
            onUpdateTitle(cleanTitle)
        }
        if (noteDraft != task.note) {
            onUpdateNote(noteDraft)
        }
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = saveDraftsAndDismiss,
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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Minimal header: completion toggle + wide editable title + star + overflow menu (pin/archive)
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
                        onDone = {
                            val clean = titleDraft.trim()
                            if (clean.isNotEmpty()) onUpdateTitle(clean)
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_title_input"),
                )

                IconButton(
                    onClick = onToggleImportant,
                    modifier = Modifier.testTag("detail_star_toggle"),
                ) {
                    Icon(
                        imageVector = if (task.important) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (task.important) "برداشتن از مهم‌ها" else "مهم کردن",
                        tint = if (task.important) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                if (!isSharedTask) {
                    Box {
                        IconButton(
                            onClick = { showMoreActions = true },
                            modifier = Modifier.testTag("detail_more_actions"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "گزینه‌های بیشتر",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreActions,
                            onDismissRequest = { showMoreActions = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (task.pinned) "برداشتن سنجاق" else "سنجاق کردن") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = if (task.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    showMoreActions = false
                                    onTogglePin()
                                },
                                modifier = Modifier.testTag("detail_pin_toggle"),
                            )
                            DropdownMenuItem(
                                text = { Text(if (task.archived) "بازگردانی از آرشیو" else "آرشیو") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (task.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                        contentDescription = null,
                                        tint = if (task.archived) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    showMoreActions = false
                                    onToggleArchive()
                                },
                                modifier = Modifier.testTag("detail_archive_toggle"),
                            )
                        }
                    }
                }
            }

            // Quiet note input (borderless when unfocused for a lighter Keep-like feel)
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { if (it.length <= MAX_NOTE_LENGTH) noteDraft = it },
                placeholder = {
                    Text(
                        text = "یادداشت یا توضیح اضافی…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                },
                minLines = 1,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    unfocusedBorderColor = Color.Transparent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_note_input"),
            )

            // Collapsible Subtasks (expanded automatically if task already has steps)
            SubtasksSection(
                steps = task.steps,
                onAddStep = onAddStep,
                onToggleStep = onToggleStep,
                onDeleteStep = onDeleteStep,
            )

            // Clean grouped card with progressive disclosure
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!isSharedTask) {
                        CompactOptionRow(
                            icon = Icons.Rounded.WbSunny,
                            iconTint = if (task.myDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            title = "افزودن به روز من",
                            onClick = { onSetMyDay(!task.myDay) },
                            modifier = Modifier.testTag("detail_my_day_toggle"),
                            trailing = {
                                Switch(
                                    checked = task.myDay,
                                    onCheckedChange = onSetMyDay,
                                )
                            },
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }

                    // Due Date Toggle — reveals date chips, reminder & repeat options only when enabled
                    DueDateScheduleSection(
                        dueDateEpochMs = task.dueDateEpochMs,
                        reminderAtEpochMs = task.reminderAtEpochMs,
                        activeRule = activeRule,
                        onSetDueDate = onSetDueDate,
                        onOpenDatePicker = { showDatePicker = true },
                        onScheduleReminder = scheduleReminderWithPermission,
                        onOpenReminderPicker = { showReminderDatePicker = true },
                        onSetRepeatRule = onSetRepeatRule,
                    )

                    if (!isSharedTask) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        // List picker row
                        Box {
                            CompactOptionRow(
                                icon = Icons.Rounded.Folder,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                title = "لیست",
                                valueText = resolveOriginListName(task.listId, lists),
                                expanded = showListPicker,
                                onClick = { showListPicker = true },
                            )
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

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        // Collapsible Card Color picker
                        CardColorPickerSection(
                            activeCardColor = activeCardColor,
                            isDark = isDark,
                            onSetCardColor = onSetCardColor,
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )

                        // Collapsible Labels picker
                        LabelsPickerSection(
                            labels = task.labels,
                            availableLabels = availableLabels,
                            onAddLabel = onAddLabel,
                            onRemoveLabel = onRemoveLabel,
                        )
                    }
                }
            }

            // Bottom action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDeleteTask,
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
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }

                Button(
                    onClick = saveDraftsAndDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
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
