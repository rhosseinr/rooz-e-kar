package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppColorPalette
import com.example.data.AppFontFamily
import com.example.data.AppThemeMode
import com.example.data.DEFAULT_TASKS_LIST_ID
import com.example.data.GitHubReleaseRepository
import com.example.data.GitHubReleaseUiState
import com.example.data.ListColorOption
import com.example.data.ListDestination
import com.example.data.ListIconOption
import com.example.data.MAX_LABEL_LENGTH
import com.example.data.MAX_NOTE_LENGTH
import com.example.data.MAX_TASK_LABELS
import com.example.data.MAX_TASK_STEPS
import com.example.data.MAX_TITLE_LENGTH
import com.example.data.RepeatRule
import com.example.data.SearchFilter
import com.example.data.SharedListRepository
import com.example.data.SharedTaskItem
import com.example.data.SharedTodoList
import com.example.data.SmartListType
import com.example.data.TaskCardColor
import com.example.data.TaskSortOption
import com.example.data.TaskStep
import com.example.data.ThemePreferences
import com.example.data.ThemeSettings
import com.example.data.TodoDataSource
import com.example.data.TodoList
import com.example.data.TodoTask
import com.example.data.UiState
import com.example.ui.components.dayStartEpochMs
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SnackbarEvent {
    data class Message(val text: String) : SnackbarEvent
    data class UndoDeleteTask(val text: String, val deletedTask: TodoTask) : SnackbarEvent
}

data class ActiveSharedTaskRef(
    val sharedListId: String,
    val taskId: String,
)

class MainViewModel(
    private val repository: TodoDataSource,
    private val sharedRepository: SharedListRepository?,
    private val currentUserId: String,
    private val displayName: String,
    val isGuest: Boolean,
    private val themePreferences: ThemePreferences,
) : ViewModel() {

    val listsState: StateFlow<UiState<List<TodoList>>> = repository.observeLists(currentUserId)
        .map<List<TodoList>, UiState<List<TodoList>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing lists", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "خطا در دریافت لیست‌ها"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val tasksState: StateFlow<UiState<List<TodoTask>>> = repository.observeTasks(currentUserId)
        .map<List<TodoTask>, UiState<List<TodoTask>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tasks", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "خطا در دریافت کارها"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val sharedListsState: StateFlow<List<SharedTodoList>> =
        (sharedRepository?.observeSharedLists(currentUserId) ?: flowOf(emptyList()))
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing shared lists", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    val themeMode: StateFlow<AppThemeMode> = themePreferences.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AppThemeMode.SYSTEM,
        )

    val themeSettings: StateFlow<ThemeSettings> = themePreferences.themeSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ThemeSettings(),
        )

    private val githubReleaseRepository = GitHubReleaseRepository()

    val githubRepoSlug: StateFlow<String> = themePreferences.githubRepoSlug
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = GitHubReleaseRepository.DEFAULT_REPO_SLUG,
        )

    private val _githubReleaseState = MutableStateFlow<GitHubReleaseUiState>(GitHubReleaseUiState.Idle)
    val githubReleaseState: StateFlow<GitHubReleaseUiState> = _githubReleaseState.asStateFlow()

    private val _selectedDestination = MutableStateFlow<ListDestination?>(null)
    val selectedDestination: StateFlow<ListDestination?> = _selectedDestination.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _isStatisticsOpen = MutableStateFlow(false)
    val isStatisticsOpen: StateFlow<Boolean> = _isStatisticsOpen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _searchSelectedLabel = MutableStateFlow<String?>(null)
    val searchSelectedLabel: StateFlow<String?> = _searchSelectedLabel.asStateFlow()

    private val _sortOption = MutableStateFlow(TaskSortOption.IMPORTANCE)
    val sortOption: StateFlow<TaskSortOption> = _sortOption.asStateFlow()

    private val _showCompleted = MutableStateFlow(false)
    val showCompleted: StateFlow<Boolean> = _showCompleted.asStateFlow()

    private val _activeTaskDetailId = MutableStateFlow<String?>(null)
    val activeTaskDetailId: StateFlow<String?> = _activeTaskDetailId.asStateFlow()

    private val _activeSharedTaskRef = MutableStateFlow<ActiveSharedTaskRef?>(null)
    val activeSharedTaskRef: StateFlow<ActiveSharedTaskRef?> = _activeSharedTaskRef.asStateFlow()

    private val _openShareSheetListId = MutableStateFlow<String?>(null)
    val openShareSheetListId: StateFlow<String?> = _openShareSheetListId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    fun openDestination(destination: ListDestination) {
        _isSearchOpen.value = false
        _isSettingsOpen.value = false
        _isStatisticsOpen.value = false
        _selectedDestination.value = destination
    }

    fun closeDestination() {
        _selectedDestination.value = null
    }

    fun openSearch() {
        _isSettingsOpen.value = false
        _isStatisticsOpen.value = false
        _isSearchOpen.value = true
    }

    fun closeSearch() {
        _isSearchOpen.value = false
        _searchQuery.value = ""
        _searchSelectedLabel.value = null
    }

    fun openSettings() {
        _isSearchOpen.value = false
        _isStatisticsOpen.value = false
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun openStatistics() {
        _isSearchOpen.value = false
        _isSettingsOpen.value = false
        _isStatisticsOpen.value = true
    }

    fun closeStatistics() {
        _isStatisticsOpen.value = false
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun updateSearchLabel(label: String?) {
        _searchSelectedLabel.value = label
    }

    fun updateSortOption(option: TaskSortOption) {
        _sortOption.value = option
    }

    fun toggleShowCompleted() {
        _showCompleted.value = !_showCompleted.value
    }

    fun openTaskDetail(taskId: String) {
        _activeSharedTaskRef.value = null
        _activeTaskDetailId.value = taskId
    }

    fun openSharedTaskDetail(sharedListId: String, taskId: String) {
        _activeTaskDetailId.value = null
        _activeSharedTaskRef.value = ActiveSharedTaskRef(sharedListId, taskId)
    }

    fun closeTaskDetail() {
        _activeTaskDetailId.value = null
        _activeSharedTaskRef.value = null
    }

    fun openShareSheet(sharedListId: String) {
        _openShareSheetListId.value = sharedListId
    }

    fun closeShareSheet() {
        _openShareSheetListId.value = null
    }

    fun emitMessage(text: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(SnackbarEvent.Message(text))
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDynamicColor(enabled)
        }
    }

    fun setColorPalette(palette: AppColorPalette) {
        viewModelScope.launch {
            themePreferences.setColorPalette(palette)
        }
    }

    fun setAmoledDark(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setAmoledDark(enabled)
        }
    }

    fun setFontFamily(fontFamily: AppFontFamily) {
        viewModelScope.launch {
            themePreferences.setFontFamily(fontFamily)
        }
    }

    fun setGridView(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setGridView(enabled)
        }
    }

    fun toggleGridView() {
        val next = !themeSettings.value.isGridView
        setGridView(next)
    }

    fun setSmartListVisible(type: SmartListType, visible: Boolean) {
        viewModelScope.launch {
            themePreferences.setSmartListVisible(type, visible)
        }
    }

    fun resetSmartListVisibility() {
        viewModelScope.launch {
            themePreferences.resetSmartListVisibility()
        }
    }

    // ---- GitHub Releases Updates ----

    fun saveAndCheckGitHubRepo(rawSlug: String) {
        val normalized = GitHubReleaseRepository.normalizeRepoSlug(rawSlug)
        if (normalized == null) {
            _githubReleaseState.value = GitHubReleaseUiState.Error(
                "فرمت نام مخزن درست نیست. نمونه: username/roozkar یا لینک کامل مخزن گیت‌هاب.",
            )
            return
        }
        viewModelScope.launch {
            themePreferences.setGitHubRepoSlug(normalized)
            fetchReleasesForSlug(normalized)
        }
    }

    fun checkGitHubUpdates(repoOverride: String? = null) {
        val slug = (repoOverride ?: githubRepoSlug.value).trim()
        if (slug.isEmpty()) {
            _githubReleaseState.value = GitHubReleaseUiState.NotConfigured
            return
        }
        viewModelScope.launch {
            fetchReleasesForSlug(slug)
        }
    }

    fun clearGitHubRepo() {
        viewModelScope.launch {
            themePreferences.setGitHubRepoSlug("")
            fetchReleasesForSlug(GitHubReleaseRepository.DEFAULT_REPO_SLUG)
        }
    }

    private suspend fun fetchReleasesForSlug(repoSlug: String) {
        _githubReleaseState.value = GitHubReleaseUiState.Loading
        githubReleaseRepository.fetchReleases(repoSlug)
            .onSuccess { releases ->
                val latestStable = releases.firstOrNull { !it.isPrerelease } ?: releases.firstOrNull()
                val hasUpdate = latestStable != null &&
                    GitHubReleaseRepository.isNewerVersion(latestStable.tagName, BuildConfig.VERSION_NAME)
                _githubReleaseState.value = GitHubReleaseUiState.Success(
                    releases = releases,
                    latestRelease = latestStable,
                    hasUpdate = hasUpdate,
                    currentVersion = BuildConfig.VERSION_NAME,
                    checkedAtEpochMs = System.currentTimeMillis(),
                )
            }
            .onFailure { err ->
                _githubReleaseState.value = GitHubReleaseUiState.Error(
                    err.localizedMessage ?: "خطا در بررسی نسخه‌های گیت‌هاب.",
                )
            }
    }

    // ---- Personal Lists & Tasks ----

    fun addList(
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        currentListCount: Int,
        groupName: String = "",
        pinned: Boolean = false,
        openAfterCreate: Boolean = true,
    ) {
        viewModelScope.launch {
            repository.addList(
                userId = currentUserId,
                name = name,
                colorOption = colorOption,
                iconOption = iconOption,
                sortOrder = currentListCount.toLong(),
                groupName = groupName,
                pinned = pinned,
            ).onSuccess { newListId ->
                if (openAfterCreate) {
                    _selectedDestination.value = ListDestination.Custom(newListId)
                }
                _snackbarEvents.emit(SnackbarEvent.Message("لیست «$name» ساخته شد"))
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ساخت لیست"))
            }
        }
    }

    fun updateList(
        listId: String,
        name: String,
        colorOption: ListColorOption,
        iconOption: ListIconOption,
        groupName: String = "",
        pinned: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.updateList(currentUserId, listId, name, colorOption, iconOption, groupName, pinned)
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ویرایش لیست"))
                }
        }
    }

    fun toggleListPinned(list: TodoList) {
        val next = !list.pinned
        viewModelScope.launch {
            repository.updateListMeta(currentUserId, list.id, mapOf("pinned" to next))
                .onSuccess {
                    _snackbarEvents.emit(
                        SnackbarEvent.Message(if (next) "لیست «${list.name}» پین شد" else "پین لیست «${list.name}» برداشته شد"),
                    )
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در تغییر وضعیت پین"))
                }
        }
    }

    fun setListGroup(list: TodoList, rawGroupName: String) {
        val cleanGroup = rawGroupName.trim().take(com.example.data.MAX_LIST_GROUP_NAME_LENGTH)
        viewModelScope.launch {
            repository.updateListMeta(currentUserId, list.id, mapOf("groupName" to cleanGroup))
                .onSuccess {
                    val msg = if (cleanGroup.isBlank()) {
                        "لیست «${list.name}» از گروه خارج شد"
                    } else {
                        "لیست «${list.name}» به گروه «$cleanGroup» منتقل شد"
                    }
                    _snackbarEvents.emit(SnackbarEvent.Message(msg))
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در گروه‌بندی لیست"))
                }
        }
    }

    fun deleteList(list: TodoList, allTasks: List<TodoTask>) {
        viewModelScope.launch {
            val taskIds = allTasks.filter { it.listId == list.id }.map { it.id }
            repository.deleteList(currentUserId, list.id, taskIds)
                .onSuccess {
                    if (_selectedDestination.value == ListDestination.Custom(list.id)) {
                        _selectedDestination.value = null
                    }
                    _snackbarEvents.emit(SnackbarEvent.Message("لیست «${list.name}» حذف شد"))
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در حذف لیست"))
                }
        }
    }

    fun addTaskForDestination(
        title: String,
        destination: ListDestination,
        overrideDueDateMs: Long? = null,
        overrideImportant: Boolean = false,
        overrideMyDay: Boolean = false,
        overridePinned: Boolean = false,
        overrideCardColor: TaskCardColor = TaskCardColor.DEFAULT,
    ) {
        val myDay = overrideMyDay || destination == ListDestination.Smart(SmartListType.MY_DAY)
        val important = overrideImportant || destination == ListDestination.Smart(SmartListType.IMPORTANT)
        val dueDateMs = overrideDueDateMs ?: if (destination == ListDestination.Smart(SmartListType.PLANNED)) {
            dayStartEpochMs(0)
        } else {
            null
        }
        val listId = when (destination) {
            is ListDestination.Custom -> destination.listId
            is ListDestination.Smart -> DEFAULT_TASKS_LIST_ID
            is ListDestination.Shared -> return
        }
        viewModelScope.launch {
            repository.addTask(
                userId = currentUserId,
                title = title,
                listId = listId,
                myDay = myDay,
                important = important,
                dueDateEpochMs = dueDateMs,
                pinned = overridePinned,
                cardColor = overrideCardColor,
            ).onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در افزودن کار"))
            }
        }
    }

    fun toggleTaskCompleted(task: TodoTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(currentUserId, task)
                .onSuccess { spawnedNext ->
                    if (spawnedNext) {
                        _snackbarEvents.emit(SnackbarEvent.Message("نوبت بعدی این کار تکراری ثبت شد"))
                    }
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در تغییر وضعیت کار"))
                }
        }
    }

    fun toggleTaskImportant(task: TodoTask) {
        viewModelScope.launch {
            repository.updateTaskFields(
                currentUserId,
                task.id,
                mapOf("important" to !task.important),
            ).onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در به‌روزرسانی"))
            }
        }
    }

    fun setTaskMyDay(task: TodoTask, myDay: Boolean) {
        viewModelScope.launch {
            repository.updateTaskFields(
                currentUserId,
                task.id,
                mapOf("myDay" to myDay),
            ).onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در به‌روزرسانی"))
            }
        }
    }

    fun toggleTaskPinned(task: TodoTask) {
        val next = !task.pinned
        viewModelScope.launch {
            repository.updateTaskFields(
                currentUserId,
                task.id,
                mapOf("pinned" to next),
            ).onSuccess {
                _snackbarEvents.emit(
                    SnackbarEvent.Message(if (next) "سنجاق شد" else "از حالت سنجاق خارج شد"),
                )
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در سنجاق کردن"))
            }
        }
    }

    fun toggleTaskArchived(task: TodoTask) {
        val next = !task.archived
        viewModelScope.launch {
            repository.updateTaskFields(
                currentUserId,
                task.id,
                mapOf("archived" to next),
            ).onSuccess {
                if (next && _activeTaskDetailId.value == task.id) _activeTaskDetailId.value = null
                _snackbarEvents.emit(
                    SnackbarEvent.Message(if (next) "به آرشیو منتقل شد" else "از آرشیو بازگردانی شد"),
                )
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در آرشیو کردن"))
            }
        }
    }

    fun setTaskCardColor(task: TodoTask, color: TaskCardColor) {
        viewModelScope.launch {
            repository.updateTaskFields(
                currentUserId,
                task.id,
                mapOf("cardColorKey" to color.key),
            ).onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در تغییر رنگ کارت"))
            }
        }
    }

    fun addTaskLabel(task: TodoTask, rawLabel: String) {
        val clean = rawLabel.trim().take(MAX_LABEL_LENGTH)
        if (clean.isEmpty() || task.labels.size >= MAX_TASK_LABELS || task.labels.contains(clean)) return
        val updated = task.labels + clean
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("labels" to updated))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در افزودن برچسب"))
                }
        }
    }

    fun removeTaskLabel(task: TodoTask, label: String) {
        val updated = task.labels.filterNot { it == label }
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("labels" to updated))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در حذف برچسب"))
                }
        }
    }

    fun archiveCompletedTasks(tasksToArchive: List<TodoTask>) {
        if (tasksToArchive.isEmpty()) return
        viewModelScope.launch {
            tasksToArchive.forEach { task ->
                repository.updateTaskFields(currentUserId, task.id, mapOf("archived" to true))
            }
            _snackbarEvents.emit(SnackbarEvent.Message("${tasksToArchive.size} کار انجام‌شده آرشیو شد"))
        }
    }

    fun deleteCompletedTasks(tasksToDelete: List<TodoTask>) {
        if (tasksToDelete.isEmpty()) return
        viewModelScope.launch {
            tasksToDelete.forEach { task ->
                repository.deleteTask(currentUserId, task.id)
            }
            _snackbarEvents.emit(SnackbarEvent.Message("${tasksToDelete.size} کار انجام‌شده حذف شد"))
        }
    }

    fun updateTaskTitle(task: TodoTask, newTitle: String) {
        val clean = newTitle.trim().take(MAX_TITLE_LENGTH)
        if (clean.isEmpty() || clean == task.title) return
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("title" to clean))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ذخیره عنوان"))
                }
        }
    }

    fun updateTaskNote(task: TodoTask, newNote: String) {
        val clean = newNote.take(MAX_NOTE_LENGTH)
        if (clean == task.note) return
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("note" to clean))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ذخیره یادداشت"))
                }
        }
    }

    fun setTaskDueDate(task: TodoTask, dueDateEpochMs: Long?) {
        val value: Any = dueDateEpochMs?.coerceAtLeast(0L) ?: FieldValue.delete()
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("dueDateEpochMs" to value))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ذخیره تاریخ"))
                }
        }
    }

    fun setTaskReminder(task: TodoTask, reminderAtEpochMs: Long?) {
        val value: Any = reminderAtEpochMs?.coerceAtLeast(0L) ?: FieldValue.delete()
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("reminderAtEpochMs" to value))
                .onSuccess {
                    val msg = if (reminderAtEpochMs != null) "یادآور تنظیم شد" else "یادآور حذف شد"
                    _snackbarEvents.emit(SnackbarEvent.Message(msg))
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ذخیره یادآور"))
                }
        }
    }

    fun setTaskRepeatRule(task: TodoTask, rule: RepeatRule) {
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("repeatRule" to rule.key))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ذخیره تکرار"))
                }
        }
    }

    fun moveTaskToList(task: TodoTask, targetListId: String) {
        if (targetListId == task.listId) return
        viewModelScope.launch {
            repository.updateTaskFields(
                currentUserId,
                task.id,
                mapOf("listId" to targetListId.ifBlank { DEFAULT_TASKS_LIST_ID }),
            ).onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در انتقال کار"))
            }
        }
    }

    fun addStep(task: TodoTask, stepTitle: String) {
        val clean = stepTitle.trim().take(MAX_TITLE_LENGTH)
        if (clean.isEmpty() || task.steps.size >= MAX_TASK_STEPS) return
        val newSteps = task.steps + TaskStep(id = UUID.randomUUID().toString(), title = clean, done = false)
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("steps" to repository.serializeSteps(newSteps)))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در افزودن زیرکار"))
                }
        }
    }

    fun toggleStep(task: TodoTask, stepId: String) {
        val newSteps = task.steps.map { step ->
            if (step.id == stepId) step.copy(done = !step.done) else step
        }
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("steps" to repository.serializeSteps(newSteps)))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در به‌روزرسانی زیرکار"))
                }
        }
    }

    fun deleteStep(task: TodoTask, stepId: String) {
        val newSteps = task.steps.filterNot { it.id == stepId }
        viewModelScope.launch {
            repository.updateTaskFields(currentUserId, task.id, mapOf("steps" to repository.serializeSteps(newSteps)))
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در حذف زیرکار"))
                }
        }
    }

    fun deleteTask(task: TodoTask) {
        viewModelScope.launch {
            repository.deleteTask(currentUserId, task.id)
                .onSuccess {
                    if (_activeTaskDetailId.value == task.id) _activeTaskDetailId.value = null
                    _snackbarEvents.emit(SnackbarEvent.UndoDeleteTask("کار «${task.title}» حذف شد", task))
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در حذف کار"))
                }
        }
    }

    fun undoDeleteTask(task: TodoTask) {
        viewModelScope.launch {
            repository.restoreTask(currentUserId, task)
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در بازگردانی کار"))
                }
        }
    }

    // ---- Collaborative Shared Lists ----

    fun shareCustomList(list: TodoList, tasksInList: List<TodoTask>) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.createSharedListFromExisting(
                userId = currentUserId,
                ownerDisplayName = displayName.ifBlank { "مالک لیست" },
                sourceName = list.name,
                colorOption = ListColorOption.fromKey(list.colorKey),
                iconOption = ListIconOption.fromKey(list.iconKey),
                initialTasks = tasksInList,
            ).onSuccess { newSharedId ->
                _selectedDestination.value = ListDestination.Shared(newSharedId)
                _openShareSheetListId.value = newSharedId
                _snackbarEvents.emit(SnackbarEvent.Message("کپی اشتراکی از «${list.name}» ساخته شد"))
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در اشتراک‌گذاری لیست"))
            }
        }
    }

    fun joinSharedList(inviteCode: String) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.joinByInviteCode(
                userId = currentUserId,
                displayName = displayName.ifBlank { "همکار" },
                rawCode = inviteCode,
            ).onSuccess { listId ->
                _selectedDestination.value = ListDestination.Shared(listId)
                _snackbarEvents.emit(SnackbarEvent.Message("با موفقیت به لیست اشتراکی پیوستی"))
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "کد دعوت نامعتبر است"))
            }
        }
    }

    fun addSharedTask(sharedListId: String, title: String) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.addSharedTask(currentUserId, sharedListId, title)
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در افزودن کار مشترک"))
                }
        }
    }

    fun toggleSharedTaskCompleted(sharedListId: String, taskId: String) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.toggleSharedTaskCompleted(currentUserId, sharedListId, taskId)
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در تغییر وضعیت کار"))
                }
        }
    }

    fun updateSharedTask(
        sharedListId: String,
        taskId: String,
        transform: (SharedTaskItem) -> SharedTaskItem,
    ) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.mutateTasks(currentUserId, sharedListId) { current, _ ->
                current.map { if (it.id == taskId) transform(it) else it }
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در ذخیره تغییر"))
            }
        }
    }

    fun deleteSharedTask(sharedListId: String, taskId: String) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.mutateTasks(currentUserId, sharedListId) { current, _ ->
                current.filterNot { it.id == taskId }
            }.onSuccess {
                if (_activeSharedTaskRef.value?.taskId == taskId) _activeSharedTaskRef.value = null
                _snackbarEvents.emit(SnackbarEvent.Message("کار از لیست مشترک حذف شد"))
            }.onFailure { err ->
                _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در حذف کار"))
            }
        }
    }

    fun removeSharedMember(sharedListId: String, targetUid: String) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.removeMember(currentUserId, sharedListId, targetUid)
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در حذف عضو"))
                }
        }
    }

    fun leaveSharedList(sharedListId: String) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.removeMember(currentUserId, sharedListId, currentUserId)
                .onSuccess {
                    _openShareSheetListId.value = null
                    if (_selectedDestination.value == ListDestination.Shared(sharedListId)) {
                        _selectedDestination.value = null
                    }
                    _snackbarEvents.emit(SnackbarEvent.Message("از لیست اشتراکی خارج شدی"))
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در خروج از لیست"))
                }
        }
    }

    fun deleteSharedList(list: SharedTodoList) {
        val repo = sharedRepository ?: return
        viewModelScope.launch {
            repo.deleteSharedList(currentUserId, list)
                .onSuccess {
                    _openShareSheetListId.value = null
                    if (_selectedDestination.value == ListDestination.Shared(list.id)) {
                        _selectedDestination.value = null
                    }
                    _snackbarEvents.emit(SnackbarEvent.Message("لیست اشتراکی «${list.name}» حذف شد"))
                }
                .onFailure { err ->
                    _snackbarEvents.emit(SnackbarEvent.Message(err.localizedMessage ?: "خطا در حذف لیست"))
                }
        }
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
