package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import com.example.ui.components.QuickAddOptions
import com.example.ui.components.TaskGridCard
import com.example.ui.components.TaskQuickAddBar
import com.example.ui.components.TaskRowCard
import com.example.ui.components.dayStartEpochMs
import com.example.ui.components.destinationAccent
import com.example.ui.components.destinationTitle
import com.example.ui.components.formatPersianWeekdayAndDate
import com.example.ui.components.resolveOriginListName
import com.example.ui.components.toPersianDigits
import com.google.firebase.Timestamp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskListScreen(
    destination: ListDestination,
    lists: List<TodoList>,
    allTasks: List<TodoTask>,
    sortOption: TaskSortOption,
    showCompleted: Boolean,
    isGridView: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onChangeSort: (TaskSortOption) -> Unit,
    onToggleGridView: () -> Unit,
    onToggleShowCompleted: () -> Unit,
    onAddTask: (String, QuickAddOptions) -> Unit,
    onToggleComplete: (TodoTask) -> Unit,
    onToggleImportant: (TodoTask) -> Unit,
    onToggleArchive: (TodoTask) -> Unit,
    onAddToMyDay: (TodoTask) -> Unit,
    onOpenTaskDetail: (TodoTask) -> Unit,
    onEditCurrentList: (TodoList) -> Unit,
    onDeleteCurrentList: (TodoList) -> Unit,
    onShareCurrentList: (TodoList) -> Unit,
    onArchiveCompletedTasks: (List<TodoTask>) -> Unit,
    onDeleteCompletedTasks: (List<TodoTask>) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val title = destinationTitle(destination, lists)
    val accent = destinationAccent(destination, lists)
    val isMyDay = destination == ListDestination.Smart(SmartListType.MY_DAY)
    val isPlanned = destination == ListDestination.Smart(SmartListType.PLANNED)
    val isCompletedView = destination == ListDestination.Smart(SmartListType.COMPLETED)
    val isArchiveView = destination == ListDestination.Smart(SmartListType.ARCHIVE)
    val customList = (destination as? ListDestination.Custom)?.let { custom ->
        lists.firstOrNull { it.id == custom.listId }
    }

    val matchingTasks = remember(allTasks, destination) {
        allTasks.filter { task ->
            when (destination) {
                is ListDestination.Smart -> when (destination.type) {
                    SmartListType.MY_DAY -> !task.archived && task.myDay
                    SmartListType.IMPORTANT -> !task.archived && task.important
                    SmartListType.PLANNED -> !task.archived && task.dueDateEpochMs != null
                    SmartListType.ALL -> !task.archived
                    SmartListType.COMPLETED -> !task.archived && task.completed
                    SmartListType.ARCHIVE -> task.archived
                    SmartListType.TASKS -> !task.archived && task.listId == DEFAULT_TASKS_LIST_ID
                }
                is ListDestination.Custom -> !task.archived && task.listId == destination.listId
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

    val activeTasks = remember(matchingTasks, comparator, isCompletedView, isArchiveView) {
        when {
            isCompletedView -> emptyList()
            isArchiveView -> matchingTasks.sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            else -> matchingTasks.filter { !it.completed }.sortedWith(comparator)
        }
    }

    val pinnedActive = remember(activeTasks, isPlanned, isArchiveView) {
        if (isPlanned || isArchiveView) emptyList() else activeTasks.filter { it.pinned }
    }
    val regularActive = remember(activeTasks, isPlanned, isArchiveView) {
        if (isPlanned || isArchiveView) activeTasks else activeTasks.filterNot { it.pinned }
    }

    val completedTasks = remember(matchingTasks, isCompletedView, isArchiveView) {
        if (isArchiveView) emptyList()
        else matchingTasks.filter { it.completed }.sortedByDescending { it.completedAtEpochMs ?: 0L }
    }

    val suggestionTasks = remember(allTasks, isMyDay) {
        if (!isMyDay) emptyList()
        else allTasks.filter { !it.archived && !it.completed && !it.myDay }
            .sortedWith(
                compareByDescending<TodoTask> { it.important }
                    .thenBy { it.dueDateEpochMs ?: Long.MAX_VALUE },
            )
            .take(15)
    }

    val plannedGroups = remember(activeTasks, isPlanned) {
        if (!isPlanned) emptyList()
        else groupTasksByDueBucket(activeTasks)
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var listMenuExpanded by remember { mutableStateOf(false) }
    var completedMenuExpanded by remember { mutableStateOf(false) }
    var showDeleteCompletedConfirm by remember { mutableStateOf(false) }
    var suggestionsOpen by remember { mutableStateOf(false) }

    val originFor: (TodoTask) -> String? = { task ->
        if (destination is ListDestination.Smart && destination.type != SmartListType.TASKS) {
            resolveOriginListName(task.listId, lists)
        } else {
            null
        }
    }

    val isImeVisible = WindowInsets.isImeVisible
    val headerCountText = if (isCompletedView) {
        "${completedTasks.size.toPersianDigits()} کار"
    } else if (isMyDay) {
        "${activeTasks.size.toPersianDigits()} کار مانده"
    } else {
        "${activeTasks.size.toPersianDigits()} کار"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header — Serene Dawn Banner for My Day (collapses to single row while typing), unified single-row header for others
        if (isMyDay) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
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
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = if (isImeVisible) {
                                    listOf(
                                        Color.Black.copy(alpha = 0.45f),
                                        Color.Black.copy(alpha = 0.55f),
                                    )
                                } else {
                                    listOf(
                                        Color.Black.copy(alpha = 0.28f),
                                        Color.Black.copy(alpha = 0.12f),
                                        Color.Black.copy(alpha = 0.62f),
                                    )
                                },
                            ),
                        ),
                )

                if (isImeVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .heightIn(min = 60.dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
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
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = headerCountText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = onToggleGridView,
                            modifier = Modifier.testTag("toggle_grid_view_button"),
                        ) {
                            Icon(
                                imageVector = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (isGridView) "نمایش فهرستی" else "نمایش شبکه‌ای",
                                tint = Color.White,
                            )
                        }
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
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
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
                                onClick = onToggleGridView,
                                modifier = Modifier.testTag("toggle_grid_view_button"),
                            ) {
                                Icon(
                                    imageVector = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                    contentDescription = if (isGridView) "نمایش فهرستی" else "نمایش شبکه‌ای",
                                    tint = Color.White,
                                )
                            }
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
                                    text = headerCountText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                color = accent.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .heightIn(min = 60.dp)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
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
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = headerCountText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent.copy(alpha = 0.85f),
                            maxLines = 1,
                        )
                    }
                    if (!isPlanned) {
                        IconButton(
                            onClick = onToggleGridView,
                            modifier = Modifier.testTag("toggle_grid_view_button"),
                        ) {
                            Icon(
                                imageVector = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (isGridView) "نمایش فهرستی" else "نمایش شبکه‌ای",
                                tint = accent,
                            )
                        }
                    }
                    if (!isCompletedView && !isArchiveView) {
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
                                imageVector = Icons.Rounded.Share,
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
            }
        }

        // Empty state check
        val showEmpty = when {
            isCompletedView -> completedTasks.isEmpty()
            isArchiveView -> activeTasks.isEmpty()
            else -> activeTasks.isEmpty() && completedTasks.isEmpty()
        }

        val listBottomPadding = if (isCompletedView || isArchiveView) {
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 14.dp
        } else {
            10.dp
        }

        if (showEmpty) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 32.dp, vertical = if (isImeVisible) 16.dp else 0.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!isImeVisible) {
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
                    }
                    Text(
                        text = when {
                            isMyDay -> "روزت هنوز خالیه!"
                            isCompletedView -> "هنوز کاری انجام نشده"
                            isArchiveView -> "آرشیو خالی است"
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
                            isArchiveView -> "برای مرتب نگه داشتن لیست‌ها، کارها رو به چپ بکش تا آرشیو بشن."
                            else -> "از کادر پایین اولین کار رو سریع اضافه کن."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else if (isGridView && !isPlanned) {
            // Keep-inspired 2-column staggered card grid
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = 12.dp,
                    bottom = listBottomPadding,
                ),
                verticalItemSpacing = 10.dp,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isCompletedView) {
                    if (pinnedActive.isNotEmpty()) {
                        item(key = "grid_pin_header", span = StaggeredGridItemSpan.FullLine) {
                            SectionHeaderRow(
                                label = "سنجاق‌شده",
                                count = pinnedActive.size,
                                icon = Icons.Rounded.PushPin,
                                tint = accent,
                            )
                        }
                        staggeredItems(items = pinnedActive, key = { "gp_${it.id}" }) { task ->
                            TaskGridCard(
                                task = task,
                                accentColor = accent,
                                originListName = originFor(task),
                                onToggleComplete = { onToggleComplete(task) },
                                onToggleImportant = { onToggleImportant(task) },
                                onClick = { onOpenTaskDetail(task) },
                            )
                        }
                        if (regularActive.isNotEmpty()) {
                            item(key = "grid_other_header", span = StaggeredGridItemSpan.FullLine) {
                                SectionHeaderRow(
                                    label = "سایر موارد",
                                    count = regularActive.size,
                                    icon = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    staggeredItems(items = regularActive, key = { "g_${it.id}" }) { task ->
                        TaskGridCard(
                            task = task,
                            accentColor = accent,
                            originListName = originFor(task),
                            onToggleComplete = { onToggleComplete(task) },
                            onToggleImportant = { onToggleImportant(task) },
                            onClick = { onOpenTaskDetail(task) },
                        )
                    }
                }

                if (completedTasks.isNotEmpty()) {
                    if (!isCompletedView) {
                        item(key = "grid_completed_header", span = StaggeredGridItemSpan.FullLine) {
                            CompletedSectionHeader(
                                count = completedTasks.size,
                                accent = accent,
                                showCompleted = showCompleted,
                                menuExpanded = completedMenuExpanded,
                                onToggle = onToggleShowCompleted,
                                onOpenMenu = { completedMenuExpanded = true },
                                onDismissMenu = { completedMenuExpanded = false },
                                onArchiveAll = {
                                    completedMenuExpanded = false
                                    onArchiveCompletedTasks(completedTasks)
                                },
                                onDeleteAll = {
                                    completedMenuExpanded = false
                                    showDeleteCompletedConfirm = true
                                },
                            )
                        }
                    }
                    if (isCompletedView || showCompleted) {
                        staggeredItems(items = completedTasks, key = { "gdone_${it.id}" }) { task ->
                            TaskGridCard(
                                task = task,
                                accentColor = accent,
                                originListName = resolveOriginListName(task.listId, lists),
                                onToggleComplete = { onToggleComplete(task) },
                                onToggleImportant = { onToggleImportant(task) },
                                onClick = { onOpenTaskDetail(task) },
                            )
                        }
                    }
                }
            }
        } else {
            // Classic List View with Pinning, Date Grouping (Planned), and Swipe Actions
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = listBottomPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isPlanned) {
                    plannedGroups.forEach { group ->
                        item(key = "bucket_${group.label}") {
                            SectionHeaderRow(
                                label = group.label,
                                count = group.tasks.size,
                                icon = null,
                                tint = if (group.isOverdue) MaterialTheme.colorScheme.error else accent,
                            )
                        }
                        items(items = group.tasks, key = { it.id }) { task ->
                            SwipeableTaskRow(
                                task = task,
                                accent = accent,
                                originListName = originFor(task),
                                showMyDayBadge = true,
                                isArchiveView = false,
                                onToggleComplete = { onToggleComplete(task) },
                                onToggleImportant = { onToggleImportant(task) },
                                onToggleArchive = { onToggleArchive(task) },
                                onClick = { onOpenTaskDetail(task) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                } else if (!isCompletedView) {
                    if (pinnedActive.isNotEmpty()) {
                        item(key = "pin_header") {
                            SectionHeaderRow(
                                label = "سنجاق‌شده",
                                count = pinnedActive.size,
                                icon = Icons.Rounded.PushPin,
                                tint = accent,
                            )
                        }
                        items(items = pinnedActive, key = { "pin_${it.id}" }) { task ->
                            SwipeableTaskRow(
                                task = task,
                                accent = accent,
                                originListName = originFor(task),
                                showMyDayBadge = !isMyDay,
                                isArchiveView = isArchiveView,
                                onToggleComplete = { onToggleComplete(task) },
                                onToggleImportant = { onToggleImportant(task) },
                                onToggleArchive = { onToggleArchive(task) },
                                onClick = { onOpenTaskDetail(task) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                        if (regularActive.isNotEmpty()) {
                            item(key = "other_header") {
                                SectionHeaderRow(
                                    label = "سایر موارد",
                                    count = regularActive.size,
                                    icon = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    items(items = regularActive, key = { it.id }) { task ->
                        SwipeableTaskRow(
                            task = task,
                            accent = accent,
                            originListName = originFor(task),
                            showMyDayBadge = !isMyDay,
                            isArchiveView = isArchiveView,
                            onToggleComplete = { onToggleComplete(task) },
                            onToggleImportant = { onToggleImportant(task) },
                            onToggleArchive = { onToggleArchive(task) },
                            onClick = { onOpenTaskDetail(task) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                if (completedTasks.isNotEmpty()) {
                    if (!isCompletedView) {
                        item(key = "completed_header") {
                            CompletedSectionHeader(
                                count = completedTasks.size,
                                accent = accent,
                                showCompleted = showCompleted,
                                menuExpanded = completedMenuExpanded,
                                onToggle = onToggleShowCompleted,
                                onOpenMenu = { completedMenuExpanded = true },
                                onDismissMenu = { completedMenuExpanded = false },
                                onArchiveAll = {
                                    completedMenuExpanded = false
                                    onArchiveCompletedTasks(completedTasks)
                                },
                                onDeleteAll = {
                                    completedMenuExpanded = false
                                    showDeleteCompletedConfirm = true
                                },
                            )
                        }
                    }

                    if (isCompletedView || showCompleted) {
                        items(items = completedTasks, key = { "done_${it.id}" }) { task ->
                            AnimatedVisibility(visible = true) {
                                SwipeableTaskRow(
                                    task = task,
                                    accent = accent,
                                    originListName = resolveOriginListName(task.listId, lists),
                                    showMyDayBadge = false,
                                    isArchiveView = false,
                                    onToggleComplete = { onToggleComplete(task) },
                                    onToggleImportant = { onToggleImportant(task) },
                                    onToggleArchive = { onToggleArchive(task) },
                                    onClick = { onOpenTaskDetail(task) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick-add bar docked directly above the keyboard / navigation bar without double insets
        if (!isCompletedView && !isArchiveView) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 14.dp,
                            vertical = if (isImeVisible) 6.dp else 10.dp,
                        ),
                ) {
                    TaskQuickAddBar(
                        accentColor = accent,
                        placeholder = if (isMyDay) "افزودن کار برای امروز…" else "افزودن کار جدید…",
                        showExtraOptions = true,
                        onAddTask = { onAddTask(it, QuickAddOptions()) },
                        onAddTaskWithOptions = onAddTask,
                    )
                }
            }
        }
    }

    if (showDeleteCompletedConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCompletedConfirm = false },
            title = { Text("حذف همه انجام‌شده‌ها؟") },
            text = {
                Text("${completedTasks.size.toPersianDigits()} کار انجام‌شده در این لیست برای همیشه حذف می‌شوند.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteCompletedConfirm = false
                        onDeleteCompletedTasks(completedTasks)
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("حذف همه")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCompletedConfirm = false }) {
                    Text("انصراف")
                }
            },
        )
    }

    if (suggestionsOpen) {
        ModalBottomSheet(
            onDismissRequest = { suggestionsOpen = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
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
                                color = MaterialTheme.colorScheme.surfaceContainer,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskRow(
    task: TodoTask,
    accent: Color,
    originListName: String?,
    showMyDayBadge: Boolean,
    isArchiveView: Boolean,
    onToggleComplete: () -> Unit,
    onToggleImportant: () -> Unit,
    onToggleArchive: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleComplete()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onToggleArchive()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> accent.copy(alpha = 0.22f)
                    SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.tertiaryContainer
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipeBg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
            ) {
                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "تغییر وضعیت انجام",
                            tint = accent,
                        )
                        Text(
                            text = if (task.completed) "ناتمام" else "انجام شد",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                        )
                    }
                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isArchiveView) "بازگردانی" else "آرشیو",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Icon(
                            imageVector = if (isArchiveView) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                            contentDescription = if (isArchiveView) "بازگردانی از آرشیو" else "آرشیو",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        },
    ) {
        TaskRowCard(
            task = task,
            accentColor = accent,
            originListName = originListName,
            showMyDayBadge = showMyDayBadge,
            onToggleComplete = onToggleComplete,
            onToggleImportant = onToggleImportant,
            onClick = onClick,
        )
    }
}

@Composable
private fun SectionHeaderRow(
    label: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    tint: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = tint,
        )
        Text(
            text = count.toPersianDigits(),
            style = MaterialTheme.typography.labelMedium,
            color = tint.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun CompletedSectionHeader(
    count: Int,
    accent: Color,
    showCompleted: Boolean,
    menuExpanded: Boolean,
    onToggle: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onArchiveAll: () -> Unit,
    onDeleteAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.1f),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle)
                .testTag("toggle_completed_section"),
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
                    text = "انجام‌شده (${count.toPersianDigits()})",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
            }
        }

        Box {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("completed_actions_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "گزینه‌های انجام‌شده‌ها",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = onDismissMenu) {
                DropdownMenuItem(
                    text = { Text("آرشیو همه انجام‌شده‌ها") },
                    leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                    onClick = onArchiveAll,
                )
                DropdownMenuItem(
                    text = { Text("حذف همه انجام‌شده‌ها", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = onDeleteAll,
                )
            }
        }
    }
}

private data class DueBucketGroup(
    val label: String,
    val tasks: List<TodoTask>,
    val isOverdue: Boolean = false,
)

private fun groupTasksByDueBucket(tasks: List<TodoTask>): List<DueBucketGroup> {
    val todayStart = dayStartEpochMs(0)
    val tomorrowStart = dayStartEpochMs(1)
    val afterTomorrowStart = dayStartEpochMs(2)
    val nextWeekStart = dayStartEpochMs(7)

    val overdue = mutableListOf<TodoTask>()
    val today = mutableListOf<TodoTask>()
    val tomorrow = mutableListOf<TodoTask>()
    val thisWeek = mutableListOf<TodoTask>()
    val later = mutableListOf<TodoTask>()

    tasks.sortedBy { it.dueDateEpochMs ?: Long.MAX_VALUE }.forEach { task ->
        val due = task.dueDateEpochMs ?: return@forEach
        when {
            due < todayStart -> overdue.add(task)
            due < tomorrowStart -> today.add(task)
            due < afterTomorrowStart -> tomorrow.add(task)
            due < nextWeekStart -> thisWeek.add(task)
            else -> later.add(task)
        }
    }

    return buildList {
        if (overdue.isNotEmpty()) add(DueBucketGroup("عقب‌افتاده", overdue, isOverdue = true))
        if (today.isNotEmpty()) add(DueBucketGroup("امروز", today))
        if (tomorrow.isNotEmpty()) add(DueBucketGroup("فردا", tomorrow))
        if (thisWeek.isNotEmpty()) add(DueBucketGroup("این هفته", thisWeek))
        if (later.isNotEmpty()) add(DueBucketGroup("بعداً", later))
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
