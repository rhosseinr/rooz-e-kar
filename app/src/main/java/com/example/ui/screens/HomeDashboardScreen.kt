package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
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
import com.example.ui.theme.LocalIsDarkTheme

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
    onTogglePinListClick: (TodoList) -> Unit = {},
    onAssignGroupListClick: (TodoList) -> Unit = {},
    onJoinSharedListClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val listState = rememberLazyListState()
    val expandedBottomActions by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 80
        }
    }

    val collapsedGroups = remember { mutableStateMapOf<String, Boolean>() }

    val myDayCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.myDay } }
    val importantCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.important } }
    val plannedCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.dueDateEpochMs != null } }
    val allActiveCount = remember(tasks) { tasks.count { !it.archived && !it.completed } }
    val completedCount = remember(tasks) { tasks.count { !it.archived && it.completed } }
    val archiveCount = remember(tasks) { tasks.count { it.archived } }
    val defaultTasksCount = remember(tasks) { tasks.count { !it.archived && !it.completed && it.listId == DEFAULT_TASKS_LIST_ID } }

    val pinnedLists = remember(lists) { lists.filter { it.pinned } }
    val unpinnedLists = remember(lists) { lists.filterNot { it.pinned } }
    val groupedMap = remember(unpinnedLists) {
        unpinnedLists
            .filter { it.groupName.isNotBlank() }
            .groupBy { it.groupName.trim() }
            .toSortedMap()
    }
    val ungroupedLists = remember(unpinnedLists) {
        unpinnedLists.filter { it.groupName.isBlank() }
    }

    val rootBackground = if (isDark) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(rootBackground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // Google Messages–style Top Bar: App name on right (start in RTL), user avatar on left (end in RTL)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(20.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenAccount)
                        .testTag("profile_settings_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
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
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Pinned Lists Section (Google Messages elevated circular avatars)
                if (pinnedLists.isNotEmpty()) {
                    item(key = "pinned_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "لیست‌های پین‌شده",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isDark) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(items = pinnedLists, key = { "pin_${it.id}" }) { customList ->
                                        val dest = ListDestination.Custom(customList.id)
                                        val count = remember(tasks, customList.id) {
                                            tasks.count { !it.archived && !it.completed && it.listId == customList.id }
                                        }
                                        val color = ListColorOption.fromKey(customList.colorKey).toColor()
                                        val icon = ListIconOption.fromKey(customList.iconKey).toVector()
                                        PinnedListCircleTile(
                                            customList = customList,
                                            icon = icon,
                                            color = color,
                                            count = count,
                                            isSelected = isWideLayout && selectedDestination == dest,
                                            onClick = { onSelectDestination(dest) },
                                            onTogglePin = { onTogglePinListClick(customList) },
                                            onAssignGroup = { onAssignGroupListClick(customList) },
                                            onShare = { onShareListClick(customList) },
                                            onEdit = { onEditListClick(customList) },
                                            onDelete = { onDeleteListClick(customList) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Smart Lists — M3 Expressive grouped card stack
                val smartEntries = listOf(
                    SmartListType.MY_DAY to myDayCount,
                    SmartListType.IMPORTANT to importantCount,
                    SmartListType.PLANNED to plannedCount,
                    SmartListType.ALL to allActiveCount,
                    SmartListType.COMPLETED to completedCount,
                    SmartListType.ARCHIVE to archiveCount,
                    SmartListType.TASKS to defaultTasksCount,
                ).filter { it.first.routeKey !in hiddenSmartListKeys }

                if (smartEntries.isNotEmpty()) {
                    item(key = "smart_group") {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            smartEntries.forEachIndexed { index, (type, count) ->
                                val dest = ListDestination.Smart(type)
                                MessagesSmartRowItem(
                                    icon = type.toVector(),
                                    iconTint = type.toColor(),
                                    title = type.titleFa,
                                    count = count,
                                    isSelected = isWideLayout && selectedDestination == dest,
                                    shape = expressiveGroupShape(index, smartEntries.size),
                                    onClick = { onSelectDestination(dest) },
                                    modifier = Modifier.testTag("smart_list_${type.routeKey}"),
                                )
                            }
                        }
                    }
                }

                // Named Groups (collapsible M3 Expressive grouped card stacks)
                groupedMap.forEach { (groupName, groupLists) ->
                    item(key = "group_$groupName") {
                        val isCollapsed = collapsedGroups[groupName] == true
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (isCollapsed) 90f else 0f,
                            label = "group_chevron_$groupName",
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { collapsedGroups[groupName] = !isCollapsed }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("group_header_$groupName"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = groupLists.size.toPersianDigits(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = if (isCollapsed) "باز کردن گروه" else "بستن گروه",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(chevronRotation),
                                )
                            }

                            AnimatedVisibility(
                                visible = !isCollapsed,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    groupLists.forEachIndexed { index, customList ->
                                        val dest = ListDestination.Custom(customList.id)
                                        val count = remember(tasks, customList.id) {
                                            tasks.count { !it.archived && !it.completed && it.listId == customList.id }
                                        }
                                        val color = ListColorOption.fromKey(customList.colorKey).toColor()
                                        val icon = ListIconOption.fromKey(customList.iconKey).toVector()
                                        MessagesCustomListRow(
                                            customList = customList,
                                            icon = icon,
                                            color = color,
                                            count = count,
                                            subtitle = null,
                                            isSelected = isWideLayout && selectedDestination == dest,
                                            shape = expressiveGroupShape(index, groupLists.size),
                                            onClick = { onSelectDestination(dest) },
                                            onTogglePin = { onTogglePinListClick(customList) },
                                            onAssignGroup = { onAssignGroupListClick(customList) },
                                            onShare = { onShareListClick(customList) },
                                            onEdit = { onEditListClick(customList) },
                                            onDelete = { onDeleteListClick(customList) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Ungrouped Personal Lists (or empty state)
                if (lists.isEmpty()) {
                    item(key = "empty_custom_lists") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (isDark) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(onClick = onCreateListClick),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Text(
                                    text = "اولین لیست شخصی‌ت رو بساز (مثل خرید، کار یا سفر)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else if (ungroupedLists.isNotEmpty()) {
                    item(key = "ungrouped_custom_lists") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (groupedMap.isEmpty()) "لیست‌های من" else "سایر لیست‌ها",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = ungroupedLists.size.toPersianDigits(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                ungroupedLists.forEachIndexed { index, customList ->
                                    val dest = ListDestination.Custom(customList.id)
                                    val count = remember(tasks, customList.id) {
                                        tasks.count { !it.archived && !it.completed && it.listId == customList.id }
                                    }
                                    val color = ListColorOption.fromKey(customList.colorKey).toColor()
                                    val icon = ListIconOption.fromKey(customList.iconKey).toVector()
                                    MessagesCustomListRow(
                                        customList = customList,
                                        icon = icon,
                                        color = color,
                                        count = count,
                                        subtitle = null,
                                        isSelected = isWideLayout && selectedDestination == dest,
                                        shape = expressiveGroupShape(index, ungroupedLists.size),
                                        onClick = { onSelectDestination(dest) },
                                        onTogglePin = { onTogglePinListClick(customList) },
                                        onAssignGroup = { onAssignGroupListClick(customList) },
                                        onShare = { onShareListClick(customList) },
                                        onEdit = { onEditListClick(customList) },
                                        onDelete = { onDeleteListClick(customList) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Shared Lists Section
                item(key = "shared_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "لیست‌های اشتراکی",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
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

                        if (sharedLists.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (isDark) {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable(onClick = onJoinSharedListClick),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Group,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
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
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                sharedLists.forEachIndexed { index, sList ->
                                    val dest = ListDestination.Shared(sList.id)
                                    val color = ListColorOption.fromKey(sList.colorKey).toColor()
                                    val activeCount = remember(sList.tasks) { sList.tasks.count { !it.completed } }
                                    val shape = expressiveGroupShape(index, sharedLists.size)
                                    Surface(
                                        shape = shape,
                                        color = expressiveCardContainerColor(
                                            isSelected = isWideLayout && selectedDestination == dest,
                                            accentColor = color,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .clickable { onSelectDestination(dest) }
                                            .testTag("shared_list_${sList.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(color.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Group,
                                                    contentDescription = null,
                                                    tint = color,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sList.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = if (activeCount > 0) FontWeight.SemiBold else FontWeight.Medium,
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
                                            MessageCountBadge(
                                                count = activeCount,
                                                accentColor = color,
                                                emphasized = activeCount > 0,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .height(104.dp),
                    )
                }
            }
        }

        // Google Messages Material 3 Expressive Floating Bottom Search + New List Bar
        FloatingMessagesBottomActions(
            expanded = expandedBottomActions,
            onSearchClick = onOpenSearch,
            onNewListClick = onCreateListClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        )
    }
}
