package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.ListDestination
import com.example.data.SmartListType
import com.example.data.TaskSortOption
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.ui.components.TaskQuickAddBar
import com.example.ui.components.TaskRowCard
import com.example.ui.components.destinationAccent
import com.example.ui.components.destinationTitle
import com.example.ui.components.formatPersianWeekdayAndDate
import com.example.ui.components.resolveOriginListName
import com.example.ui.components.toPersianDigits
import com.google.firebase.Timestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    destination: ListDestination,
    lists: List<TodoList>,
    allTasks: List<TodoTask>,
    sortOption: TaskSortOption,
    showCompleted: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onChangeSort: (TaskSortOption) -> Unit,
    onToggleShowCompleted: () -> Unit,
    onAddTask: (String) -> Unit,
    onToggleComplete: (TodoTask) -> Unit,
    onToggleImportant: (TodoTask) -> Unit,
    onAddToMyDay: (TodoTask) -> Unit,
    onOpenTaskDetail: (TodoTask) -> Unit,
    onEditCurrentList: (TodoList) -> Unit,
    onDeleteCurrentList: (TodoList) -> Unit,
    onShareCurrentList: (TodoList) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val title = destinationTitle(destination, lists)
    val accent = destinationAccent(destination, lists)
    val isMyDay = destination == ListDestination.Smart(SmartListType.MY_DAY)
    val isCompletedView = destination == ListDestination.Smart(SmartListType.COMPLETED)
    val customList = (destination as? ListDestination.Custom)?.let { custom ->
        lists.firstOrNull { it.id == custom.listId }
    }

    val matchingTasks = remember(allTasks, destination) {
        allTasks.filter { task ->
            when (destination) {
                is ListDestination.Smart -> when (destination.type) {
                    SmartListType.MY_DAY -> task.myDay
                    SmartListType.IMPORTANT -> task.important
                    SmartListType.PLANNED -> task.dueDateEpochMs != null
                    SmartListType.ALL -> true
                    SmartListType.COMPLETED -> task.completed
                    SmartListType.TASKS -> task.listId == DEFAULT_TASKS_LIST_ID
                }
                is ListDestination.Custom -> task.listId == destination.listId
                is ListDestination.Shared -> false
            }
        }
    }

    val comparator = remember(sortOption) {
        when (sortOption) {
            TaskSortOption.IMPORTANCE -> compareByDescending<TodoTask> { it.important }
                .thenBy { it.dueDateEpochMs ?: Long.MAX_VALUE }
                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            TaskSortOption.DUE_DATE -> compareBy<TodoTask> { it.dueDateEpochMs ?: Long.MAX_VALUE }
                .thenByDescending { it.important }
            TaskSortOption.NEWEST -> compareByDescending { it.createdAt ?: Timestamp(0, 0) }
            TaskSortOption.TITLE -> compareBy { it.title }
        }
    }

    val activeTasks = remember(matchingTasks, comparator, isCompletedView) {
        if (isCompletedView) emptyList()
        else matchingTasks.filter { !it.completed }.sortedWith(comparator)
    }
    val completedTasks = remember(matchingTasks, isCompletedView) {
        matchingTasks.filter { it.completed }
            .sortedByDescending { it.completedAtEpochMs ?: 0L }
    }

    val suggestionTasks = remember(allTasks, isMyDay) {
        if (!isMyDay) emptyList()
        else allTasks.filter { !it.completed && !it.myDay }
            .sortedWith(
                compareByDescending<TodoTask> { it.important }
                    .thenBy { it.dueDateEpochMs ?: Long.MAX_VALUE },
            )
            .take(15)
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var listMenuExpanded by remember { mutableStateOf(false) }
    var suggestionsOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // Header — Serene Dawn Banner for My Day, crisp tinted header for others
        if (isMyDay) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_my_day_banner)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_my_day_banner,
                    contentDescription = "بنر روز من",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.62f),
                                ),
                            ),
                        ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (showBackButton) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("list_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "بازگشت",
                                    tint = Color.White,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { suggestionsOpen = true },
                            modifier = Modifier.testTag("suggestions_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = "پیشنهادها",
                                tint = Color.White,
                            )
                        }
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "مرتب‌سازی",
                                    tint = Color.White,
                                )
                            }
                            SortDropdown(
                                expanded = sortMenuExpanded,
                                current = sortOption,
                                onDismiss = { sortMenuExpanded = false },
                                onSelect = {
                                    sortMenuExpanded = false
                                    onChangeSort(it)
                                },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = formatPersianWeekdayAndDate(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f),
                        ) {
                            Text(
                                text = "${activeTasks.size.toPersianDigits()} کار مانده",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                color = accent.copy(alpha = 0.12f),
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
                                modifier = Modifier.testTag("list_back_button"),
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
                        if (!isCompletedView) {
                            Box {
                                IconButton(onClick = { sortMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = "مرتب‌سازی",
                                        tint = accent,
                                    )
                                }
                                SortDropdown(
                                    expanded = sortMenuExpanded,
                                    current = sortOption,
                                    onDismiss = { sortMenuExpanded = false },
                                    onSelect = {
                                        sortMenuExpanded = false
                                        onChangeSort(it)
                                    },
                                )
                            }
                        }
                        if (customList != null) {
                            IconButton(
                                onClick = { onShareCurrentList(customList) },
                                modifier = Modifier.testTag("custom_list_share_button"),
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.Share,
                                    contentDescription = "اشتراک‌گذاری لیست",
                                    tint = accent,
                                )
                            }
                            Box {
                                IconButton(onClick = { listMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "گزینه‌های لیست",
                                        tint = accent,
                                    )
                                }
                                DropdownMenu(
                                    expanded = listMenuExpanded,
                                    onDismissRequest = { listMenuExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("ویرایش لیست") },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                        onClick = {
                                            listMenuExpanded = false
                                            onEditCurrentList(customList)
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
                                            listMenuExpanded = false
                                            onDeleteCurrentList(customList)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (isCompletedView) {
                                "${completedTasks.size.toPersianDigits()} کار"
                            } else {
                                "${activeTasks.size.toPersianDigits()} کار"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = accent.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Task items list
        val showEmpty = (isCompletedView && completedTasks.isEmpty()) ||
            (!isCompletedView && activeTasks.isEmpty() && completedTasks.isEmpty())

        if (showEmpty) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_empty_tasks)
                    } else {
                        null
                    }
                    AsyncImage(
                        model = R.drawable.img_empty_tasks,
                        contentDescription = "تصویر لیست خالی",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(170.dp)
                            .clip(RoundedCornerShape(28.dp)),
                    )
                    Text(
                        text = when {
                            isMyDay -> "روزت هنوز خالیه!"
                            isCompletedView -> "هنوز کاری انجام نشده"
                            else -> "این لیست خالیه"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            isMyDay -> "کارهایی که می‌خوای امروز انجام بدی رو اضافه کن یا از آیکون لامپ بالا پیشنهاد ببین."
                            isCompletedView -> "هر کاری که تیک بزنی این‌جا ثبت می‌شه."
                            else -> "از کادر پایین اولین کار رو سریع اضافه کن."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isCompletedView) {
                    items(items = activeTasks, key = { it.id }) { task ->
                        val originName = if (destination is ListDestination.Smart &&
                            destination.type != SmartListType.TASKS
                        ) {
                            resolveOriginListName(task.listId, lists)
                        } else {
                            null
                        }
                        TaskRowCard(
                            task = task,
                            accentColor = accent,
                            originListName = originName,
                            showMyDayBadge = !isMyDay,
                            onToggleComplete = { onToggleComplete(task) },
                            onToggleImportant = { onToggleImportant(task) },
                            onClick = { onOpenTaskDetail(task) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                if (completedTasks.isNotEmpty()) {
                    if (!isCompletedView) {
                        item(key = "completed_header") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accent.copy(alpha = 0.1f),
                                modifier = Modifier
                                    .padding(top = 8.dp, bottom = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onToggleShowCompleted)
                                    .testTag("toggle_completed_section"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (showCompleted) {
                                            Icons.Rounded.ExpandLess
                                        } else {
                                            Icons.Rounded.ExpandMore
                                        },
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
                    }

                    if (isCompletedView || showCompleted) {
                        items(items = completedTasks, key = { "done_${it.id}" }) { task ->
                            AnimatedVisibility(visible = true) {
                                TaskRowCard(
                                    task = task,
                                    accentColor = accent,
                                    originListName = resolveOriginListName(task.listId, lists),
                                    showMyDayBadge = false,
                                    onToggleComplete = { onToggleComplete(task) },
                                    onToggleImportant = { onToggleImportant(task) },
                                    onClick = { onOpenTaskDetail(task) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick-add bar anchored cleanly above bottom insets
        if (!isCompletedView) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                TaskQuickAddBar(
                    accentColor = accent,
                    placeholder = if (isMyDay) "افزودن کار برای امروز…" else "افزودن کار جدید…",
                    onAddTask = onAddTask,
                )
            }
        }
    }

    if (suggestionsOpen) {
        ModalBottomSheet(onDismissRequest = { suggestionsOpen = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "پیشنهادها برای امروز",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (suggestionTasks.isEmpty()) {
                    Text(
                        text = "همه کارهای فعال یا در «روز من» هستند یا کار جدیدی وجود ندارد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(320.dp),
                    ) {
                        items(items = suggestionTasks, key = { it.id }) { task ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = resolveOriginListName(task.listId, lists),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onAddToMyDay(task) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "افزودن به روز من",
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
    }
}

@Composable
private fun SortDropdown(
    expanded: Boolean,
    current: TaskSortOption,
    onDismiss: () -> Unit,
    onSelect: (TaskSortOption) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        TaskSortOption.entries.forEach { option ->
            DropdownMenuItem(
                text = {
                    Text(
                        text = option.labelFa,
                        fontWeight = if (option == current) FontWeight.Bold else FontWeight.Normal,
                        color = if (option == current) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                },
                onClick = { onSelect(option) },
            )
        }
    }
}
