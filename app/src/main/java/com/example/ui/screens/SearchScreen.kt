package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SearchFilter
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.ui.components.TaskRowCard
import com.example.ui.components.resolveOriginListName

@Composable
fun SearchScreen(
    query: String,
    filter: SearchFilter,
    selectedLabel: String?,
    lists: List<TodoList>,
    allTasks: List<TodoTask>,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onLabelChange: (String?) -> Unit,
    onBack: () -> Unit,
    onToggleComplete: (TodoTask) -> Unit,
    onToggleImportant: (TodoTask) -> Unit,
    onOpenTaskDetail: (TodoTask) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val allLabels = remember(allTasks) {
        allTasks.flatMap { it.labels }.distinct().sorted()
    }

    val results = remember(allTasks, query, filter, selectedLabel) {
        val q = query.trim().lowercase()
        allTasks.filter { task ->
            val matchesFilter = when (filter) {
                SearchFilter.ALL -> true
                SearchFilter.ACTIVE -> !task.archived && !task.completed
                SearchFilter.IMPORTANT -> !task.archived && task.important
                SearchFilter.PINNED -> !task.archived && task.pinned
                SearchFilter.COMPLETED -> !task.archived && task.completed
                SearchFilter.ARCHIVED -> task.archived
            }
            val matchesLabel = selectedLabel == null || task.labels.contains(selectedLabel)
            val matchesQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.note.lowercase().contains(q) ||
                task.labels.any { it.lowercase().contains(q) } ||
                task.steps.any { it.title.lowercase().contains(q) }
            matchesFilter && matchesLabel && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("search_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "بازگشت",
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("جست‌وجو در عنوان، یادداشت، برچسب یا زیرکار…") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .testTag("search_input"),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SearchFilter.entries) { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { onFilterChange(option) },
                    label = { Text(option.labelFa) },
                )
            }
        }

        if (allLabels.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(allLabels) { label ->
                    val selected = selectedLabel == label
                    FilterChip(
                        selected = selected,
                        onClick = { onLabelChange(if (selected) null else label) },
                        label = { Text("#$label") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Label,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        },
                    )
                }
            }
        }

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (query.isBlank() && selectedLabel == null) {
                        "عبارتی برای جست‌وجو وارد کنید یا برچسبی را انتخاب کنید"
                    } else {
                        "نتیجه‌ای پیدا نشد"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = results, key = { it.id }) { task ->
                    TaskRowCard(
                        task = task,
                        accentColor = MaterialTheme.colorScheme.primary,
                        originListName = resolveOriginListName(task.listId, lists),
                        showMyDayBadge = true,
                        onToggleComplete = { onToggleComplete(task) },
                        onToggleImportant = { onToggleImportant(task) },
                        onClick = { onOpenTaskDetail(task) },
                    )
                }
            }
        }
    }
}
