package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.ListColorOption
import com.example.data.ListDestination
import com.example.data.ListIconOption
import com.example.data.SharedTodoList
import com.example.data.SmartListType
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.ui.components.toColor
import com.example.ui.components.toPersianDigits
import com.example.ui.components.toVector
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.TextButton

@Composable
fun HomeDashboardScreen(
    displayName: String,
    email: String,
    isGuest: Boolean,
    lists: List<TodoList>,
    sharedLists: List<SharedTodoList>,
    tasks: List<TodoTask>,
    selectedDestination: ListDestination?,
    isWideLayout: Boolean,
    hiddenSmartListKeys: Set<String> = emptySet(),
    onSelectDestination: (ListDestination) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    onOpenThemeSettings: () -> Unit,
    onOpenAccount: () -> Unit,
    onCreateListClick: () -> Unit,
    onEditListClick: (TodoList) -> Unit,
    onDeleteListClick: (TodoList) -> Unit,
    onShareListClick: (TodoList) -> Unit,
    onJoinSharedListClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val myDayCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.myDay } }
    val importantCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.important } }
    val plannedCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.dueDateEpochMs != null } }
    val allActiveCount = remember(tasks) { tasks.count { !it.archived && !it.completed } }
    val completedCount = remember(tasks) { tasks.count { !it.archived && it.completed } }
    val archiveCount = remember(tasks) { tasks.count { it.archived } }
    val defaultTasksCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.listId == DEFAULT_TASKS_LIST_ID } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
        // Profile Header + Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenAccount)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("profile_settings_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isGuest) "م" else (displayName.firstOrNull()?.toString() ?: "ر"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isGuest) "حالت بدون حساب" else displayName.ifBlank { "روزکار" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isGuest) "ذخیره محلی • برای همگام‌سازی ضربه بزن" else email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("open_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "جست‌وجو",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Scrollable Smart + Custom Lists
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "smart_group") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        val smartEntries = remember(
                            myDayCount,
                            importantCount,
                            plannedCount,
                            allActiveCount,
                            completedCount,
                            archiveCount,
                            defaultTasksCount,
                            hiddenSmartListKeys,
                        ) {
                            listOf(
                                SmartListType.MY_DAY to myDayCount,
                                SmartListType.IMPORTANT to importantCount,
                                SmartListType.PLANNED to plannedCount,
                                SmartListType.ALL to allActiveCount,
                                SmartListType.COMPLETED to completedCount,
                                SmartListType.ARCHIVE to archiveCount,
                                SmartListType.TASKS to defaultTasksCount,
                            ).filter { it.first.routeKey !in hiddenSmartListKeys }
                        }
                        smartEntries.forEachIndexed { idx, (type, count) ->
                            val dest = ListDestination.Smart(type)
                            if (type == SmartListType.TASKS && idx > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                            DashboardRowItem(
                                icon = type.toVector(),
                                iconTint = type.toColor(),
                                title = type.titleFa,
                                count = count,
                                isSelected = isWideLayout && selectedDestination == dest,
                                onClick = { onSelectDestination(dest) },
                                modifier = Modifier.testTag("smart_list_${type.routeKey}"),
                            )
                        }
                    }
                }
            }

            item(key = "custom_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 18.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "لیست‌های من",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lists.size.toPersianDigits(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }

            if (lists.isEmpty()) {
                item(key = "empty_custom_lists") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onCreateListClick),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "اولین لیست شخصی‌ت رو بساز (مثل خرید، کار یا سفر)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(items = lists, key = { it.id }) { customList ->
                    val dest = ListDestination.Custom(customList.id)
                    val count = remember(tasks, customList.id) {
                        tasks.count { !it.archived && !it.completed && it.listId == customList.id }
                    }
                    val color = ListColorOption.fromKey(customList.colorKey).toColor()
                    val icon = ListIconOption.fromKey(customList.iconKey).toVector()
                    var menuOpen by remember { mutableStateOf(false) }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isWideLayout && selectedDestination == dest) {
                            color.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectDestination(dest) }
                            .testTag("custom_list_${customList.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = customList.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (count > 0) {
                                Text(
                                    text = count.toPersianDigits(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "گزینه‌های لیست",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("اشتراک‌گذاری لیست") },
                                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            onShareListClick(customList)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("ویرایش لیست") },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = {
                                            menuOpen = false
                                            onEditListClick(customList)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "حذف لیست",
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        },
                                        onClick = {
                                            menuOpen = false
                                            onDeleteListClick(customList)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Shared Lists Section
            item(key = "shared_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 4.dp, top = 20.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "لیست‌های اشتراکی",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onJoinSharedListClick,
                        modifier = Modifier.testTag("join_shared_list_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("عضویت با کد")
                    }
                }
            }

            if (sharedLists.isEmpty()) {
                item(key = "empty_shared_lists") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onJoinSharedListClick),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = if (isGuest) {
                                    "برای اشتراک‌گذاری و مدیریت مشترک لیست‌ها، با گوگل وارد شو."
                                } else {
                                    "از منوی سه‌نقطه هر لیست آن را به اشتراک بگذار یا با کد دعوت عضو شو."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(items = sharedLists, key = { "shared_${it.id}" }) { sList ->
                    val dest = ListDestination.Shared(sList.id)
                    val color = ListColorOption.fromKey(sList.colorKey).toColor()
                    val activeCount = remember(sList.tasks) { sList.tasks.count { !it.completed } }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isWideLayout && selectedDestination == dest) {
                            color.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectDestination(dest) }
                            .testTag("shared_list_${sList.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sList.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "مشترک • ${sList.members.size.toPersianDigits()} عضو",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (activeCount > 0) {
                                Text(
                                    text = activeCount.toPersianDigits(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(92.dp),
                )
            }
        }
        }

        ExtendedFloatingActionButton(
            onClick = onCreateListClick,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                )
            },
            text = {
                Text(
                    text = "لیست جدید",
                    fontWeight = FontWeight.SemiBold,
                )
            },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 3.dp,
                pressedElevation = 6.dp,
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .testTag("new_list_button"),
        )
    }
}

@Composable
private fun DashboardRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) iconTint.copy(alpha = 0.14f) else Color.Transparent,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (count > 0) {
            Text(
                text = count.toPersianDigits(),
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) iconTint else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
