package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode
import com.example.notifications.ReminderScheduler
import com.example.data.ListColorOption
import com.example.data.ListIconOption
import com.example.data.MAX_LIST_GROUP_NAME_LENGTH
import com.example.data.MAX_LIST_NAME_LENGTH
import com.example.data.MAX_TITLE_LENGTH
import com.example.data.TaskCardColor
import com.example.ui.theme.LocalIsDarkTheme

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreateOrEditListDialog(
    initialName: String = "",
    initialColor: ListColorOption = ListColorOption.BLUE,
    initialIcon: ListIconOption = ListIconOption.LIST,
    initialGroupName: String = "",
    initialPinned: Boolean = false,
    existingGroups: List<String> = emptyList(),
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        color: ListColorOption,
        icon: ListIconOption,
        groupName: String,
        pinned: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initialName) }
    var groupName by remember { mutableStateOf(initialGroupName) }
    var pinned by remember { mutableStateOf(initialPinned) }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var selectedIcon by remember { mutableStateOf(initialIcon) }
    val accent = selectedColor.toColor()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header with live icon + color preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = selectedIcon.toVector(),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = if (isEditing) "ویرایش لیست" else "لیست جدید",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= MAX_LIST_NAME_LENGTH) name = it },
                label = { Text("نام لیست") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("list_name_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { if (it.length <= MAX_LIST_GROUP_NAME_LENGTH) groupName = it },
                    label = { Text("نام گروه (اختیاری)") },
                    placeholder = { Text("مثلاً: کار، خانه، سفر") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("list_group_input"),
                )

                if (existingGroups.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        existingGroups.forEach { group ->
                            FilterChip(
                                selected = groupName.trim() == group,
                                onClick = {
                                    groupName = if (groupName.trim() == group) "" else group
                                },
                                label = { Text(group, maxLines = 1) },
                            )
                        }
                    }
                }
            }

            FilterChip(
                selected = pinned,
                onClick = { pinned = !pinned },
                label = { Text(if (pinned) "پین شده در بالای صفحه" else "پین کردن در بالای صفحه") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                modifier = Modifier.testTag("list_pinned_chip"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "رنگ",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    ListColorOption.entries.forEach { option ->
                        val selected = option == selectedColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColor = option },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(option.toColor())
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 3.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = option.labelFa,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "نماد",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    ListIconOption.entries.forEach { iconOption ->
                        val selected = iconOption == selectedIcon
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIcon = iconOption },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    accent.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                            ) {
                                Icon(
                                    imageVector = iconOption.toVector(),
                                    contentDescription = iconOption.labelFa,
                                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(22.dp),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("انصراف")
                }

                Button(
                    onClick = {
                        onConfirm(name.trim(), selectedColor, selectedIcon, groupName.trim(), pinned)
                    },
                    enabled = name.trim().isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("confirm_list_button"),
                ) {
                    Text(if (isEditing) "ذخیره" else "ساخت لیست")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignListGroupDialog(
    listName: String,
    initialGroup: String,
    existingGroups: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (groupName: String) -> Unit,
) {
    var groupName by remember { mutableStateOf(initialGroup) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "گروه‌بندی «$listName»",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { if (it.length <= MAX_LIST_GROUP_NAME_LENGTH) groupName = it },
                    label = { Text("نام گروه") },
                    placeholder = { Text("خالی بگذارید تا از گروه خارج شود") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("assign_group_input"),
                )
                if (existingGroups.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        existingGroups.forEach { g ->
                            FilterChip(
                                selected = groupName.trim() == g,
                                onClick = { groupName = if (groupName.trim() == g) "" else g },
                                label = { Text(g, maxLines = 1) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(groupName.trim()) },
                modifier = Modifier.testTag("confirm_assign_group_button"),
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            Row {
                if (initialGroup.isNotBlank()) {
                    TextButton(onClick = { onConfirm("") }) {
                        Text("بدون گروه")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("انصراف")
                }
            }
        },
    )
}

@Composable
fun DeleteConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("confirm_delete_button"),
            ) {
                Text("حذف")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsSheet(
    displayName: String,
    email: String,
    isGuest: Boolean,
    themeMode: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    onOpenThemeSettings: () -> Unit,
    onSignInClick: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var hasNotifPermission by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isGuest) "م" else (displayName.firstOrNull()?.toString() ?: "ر"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column {
                    Text(
                        text = if (isGuest) "حالت بدون حساب (آفلاین)" else displayName.ifBlank { "کاربر روزکار" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (isGuest) {
                            "اطلاعات فقط روی این دستگاه ذخیره می‌شوند"
                        } else {
                            email
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ظاهر برنامه",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AppThemeMode.entries.forEachIndexed { index, mode ->
                        val icon = when (mode) {
                            AppThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                            AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                            AppThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AppThemeMode.entries.size,
                            ),
                            icon = {
                                SegmentedButtonDefaults.Icon(active = themeMode == mode) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            },
                            label = { Text(mode.labelFa, maxLines = 1) },
                        )
                    }
                }

                // Full Material 3 Theme Settings entry row
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenThemeSettings)
                        .testTag("open_full_theme_settings_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تنظیمات پیشرفته تم و چیدمان",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "رنگ پویا، پالت رنگی، AMOLED و نمای شبکه‌ای",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Notification permission status row
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (hasNotifPermission) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsOff
                        },
                        contentDescription = null,
                        tint = if (hasNotifPermission) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "اعلان‌های یادآور",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (hasNotifPermission) {
                                "فعال — یادآورها سر ساعت نمایش داده می‌شوند"
                            } else {
                                "غیرفعال — برای دریافت هشدار سررسید فعال کنید"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        TextButton(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.testTag("enable_notifications_button"),
                        ) {
                            Text("فعال‌سازی")
                        }
                    } else if (!hasNotifPermission) {
                        TextButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.testTag("enable_notifications_button"),
                        ) {
                            Text("تنظیمات")
                        }
                    }
                }
            }

            if (isGuest) {
                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_upgrade_sign_in_button"),
                ) {
                    Text("ورود با حساب گوگل و همگام‌سازی")
                }
            } else {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("خروج از حساب")
                }
            }
        }
    }
}

data class QuickAddOptions(
    val dueDateEpochMs: Long? = null,
    val important: Boolean = false,
    val myDay: Boolean = false,
    val pinned: Boolean = false,
    val cardColor: TaskCardColor = TaskCardColor.DEFAULT,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskQuickAddBar(
    accentColor: Color,
    placeholder: String,
    showExtraOptions: Boolean = false,
    onAddTask: (String) -> Unit,
    onAddTaskWithOptions: ((String, QuickAddOptions) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var dueDateMs by remember { mutableStateOf<Long?>(null) }
    var important by remember { mutableStateOf(false) }
    var myDay by remember { mutableStateOf(false) }
    var pinned by remember { mutableStateOf(false) }
    var cardColor by remember { mutableStateOf(TaskCardColor.DEFAULT) }
    var showColorRow by remember { mutableStateOf(false) }
    val isDark = LocalIsDarkTheme.current

    val submit: () -> Unit = {
        val trimmed = draft.trim()
        if (trimmed.isNotEmpty()) {
            if (onAddTaskWithOptions != null) {
                onAddTaskWithOptions(
                    trimmed,
                    QuickAddOptions(
                        dueDateEpochMs = dueDateMs,
                        important = important,
                        myDay = myDay,
                        pinned = pinned,
                        cardColor = cardColor,
                    ),
                )
            } else {
                onAddTask(trimmed)
            }
            draft = ""
            dueDateMs = null
            important = false
            myDay = false
            pinned = false
            cardColor = TaskCardColor.DEFAULT
            expanded = false
            showColorRow = false
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (cardColor == TaskCardColor.DEFAULT) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            cardColor.containerColor()
        },
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showExtraOptions) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.testTag("quick_add_options_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "گزینه‌های سریع",
                            tint = if (expanded || important || pinned || dueDateMs != null || myDay || cardColor != TaskCardColor.DEFAULT) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= MAX_TITLE_LENGTH) draft = it },
                    placeholder = {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_input"),
                )

                IconButton(
                    onClick = submit,
                    enabled = draft.trim().isNotEmpty(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = accentColor,
                        contentColor = Color.White,
                        disabledContainerColor = accentColor.copy(alpha = 0.25f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier.testTag("quick_add_submit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "افزودن کار",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            AnimatedVisibility(visible = showExtraOptions && expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val todayMs = dayStartEpochMs(0)
                        val tomorrowMs = dayStartEpochMs(1)
                        FilterChip(
                            selected = dueDateMs == todayMs,
                            onClick = { dueDateMs = if (dueDateMs == todayMs) null else todayMs },
                            label = { Text("امروز") },
                            leadingIcon = {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                        )
                        FilterChip(
                            selected = dueDateMs == tomorrowMs,
                            onClick = { dueDateMs = if (dueDateMs == tomorrowMs) null else tomorrowMs },
                            label = { Text("فردا") },
                        )
                        FilterChip(
                            selected = myDay,
                            onClick = { myDay = !myDay },
                            label = { Text("روز من") },
                            leadingIcon = {
                                Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                        )
                        FilterChip(
                            selected = important,
                            onClick = { important = !important },
                            label = { Text("مهم") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (important) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                        )
                        FilterChip(
                            selected = pinned,
                            onClick = { pinned = !pinned },
                            label = { Text("سنجاق") },
                            leadingIcon = {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                        )
                        FilterChip(
                            selected = showColorRow || cardColor != TaskCardColor.DEFAULT,
                            onClick = { showColorRow = !showColorRow },
                            label = { Text("رنگ") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                        )
                    }

                    AnimatedVisibility(visible = showColorRow) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            TaskCardColor.entries.forEach { option ->
                                val isSelected = option == cardColor
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { cardColor = option },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(option.swatchColor(isDark))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                },
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = option.labelFa,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(14.dp),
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
    }
}
