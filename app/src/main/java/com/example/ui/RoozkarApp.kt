package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AppThemeMode
import com.example.data.ListColorOption
import com.example.data.ListDestination
import com.example.data.ListIconOption
import com.example.data.MAX_NOTE_LENGTH
import com.example.data.MAX_TASK_STEPS
import com.example.data.MAX_TITLE_LENGTH
import com.example.data.SharedListRepository
import com.example.data.SmartListType
import com.example.data.TaskStep
import com.example.data.ThemePreferences
import com.example.data.TodoList
import com.example.data.TodoRepository
import com.example.data.UiState
import com.example.data.local.GUEST_USER_ID
import com.example.data.local.LocalAppDatabase
import com.example.data.local.LocalTodoRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.isFirebaseConfigured
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.components.AssignListGroupDialog
import com.example.ui.components.CreateOrEditListDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.RoozkarDrawerSheet
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.JoinSharedListDialog
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareListSheet
import com.example.ui.screens.SharedListScreen
import com.example.ui.screens.SignInPromptDialog
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TaskDetailSheet
import com.example.ui.screens.TaskListScreen
import com.example.ui.screens.toDisplayTask
import com.example.ui.theme.RoozkarTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun RoozkarApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val themePreferences = remember(context) { ThemePreferences(context) }
    val themeSettings by themePreferences.themeSettings.collectAsStateWithLifecycle(
        initialValue = com.example.data.ThemeSettings(),
    )
    val isGuestMode by themePreferences.isGuestMode.collectAsStateWithLifecycle(initialValue = false)

    val darkTheme = when (themeSettings.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    RoozkarTheme(settings = themeSettings, darkTheme = darkTheme) {
        val firebaseReady = remember(context) { isFirebaseConfigured(context) }
        var currentUser by remember {
            mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
        }
        DisposableEffect(firebaseReady) {
            if (!firebaseReady) return@DisposableEffect onDispose {}
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }

        val user = currentUser
        when {
            user != null -> {
                // Migrate any local guest tasks to the user's cloud account seamlessly on sign-in
                LaunchedEffect(user.uid) {
                    val databaseId = context.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    val localRepo = LocalTodoRepository(LocalAppDatabase.getInstance(context).localTodoDao())
                    try {
                        localRepo.migrateToCloud(user.uid, TodoRepository(db))
                    } catch (_: Exception) {
                        // Ignore migration failures without blocking signed-in session
                    }
                    themePreferences.setGuestMode(false)
                }
                key(user.uid) {
                    MainWorkspace(
                        user = user,
                        isGuest = false,
                        themePreferences = themePreferences,
                    )
                }
            }
            isGuestMode -> {
                key(GUEST_USER_ID) {
                    MainWorkspace(
                        user = null,
                        isGuest = true,
                        themePreferences = themePreferences,
                    )
                }
            }
            else -> {
                AuthScreen(
                    onAuthSuccess = {
                        currentUser = if (firebaseReady) Firebase.auth.currentUser else null
                    },
                    onContinueAsGuest = {
                        scope.launch {
                            themePreferences.setGuestMode(true)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MainWorkspace(
    user: FirebaseUser?,
    isGuest: Boolean,
    themePreferences: ThemePreferences,
) {
    val uid = user?.uid ?: GUEST_USER_ID
    val displayName = user?.displayName.orEmpty()
    val email = user?.email.orEmpty()

    val mainViewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                if (isGuest) {
                    val localDao = LocalAppDatabase.getInstance(app).localTodoDao()
                    MainViewModel(
                        repository = LocalTodoRepository(localDao),
                        sharedRepository = null,
                        currentUserId = GUEST_USER_ID,
                        displayName = "کاربر مهمان",
                        isGuest = true,
                        themePreferences = themePreferences,
                    )
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    MainViewModel(
                        repository = TodoRepository(db),
                        sharedRepository = SharedListRepository(db),
                        currentUserId = uid,
                        displayName = displayName,
                        isGuest = false,
                        themePreferences = themePreferences,
                    )
                }
            }
        },
    )

    val listsUiState by mainViewModel.listsState.collectAsStateWithLifecycle()
    val tasksUiState by mainViewModel.tasksState.collectAsStateWithLifecycle()
    val sharedLists by mainViewModel.sharedListsState.collectAsStateWithLifecycle()
    val themeSettings by mainViewModel.themeSettings.collectAsStateWithLifecycle()
    val selectedDestination by mainViewModel.selectedDestination.collectAsStateWithLifecycle()
    val isSearchOpen by mainViewModel.isSearchOpen.collectAsStateWithLifecycle()
    val isSettingsOpen by mainViewModel.isSettingsOpen.collectAsStateWithLifecycle()
    val isStatisticsOpen by mainViewModel.isStatisticsOpen.collectAsStateWithLifecycle()
    val searchQuery by mainViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by mainViewModel.searchFilter.collectAsStateWithLifecycle()
    val searchSelectedLabel by mainViewModel.searchSelectedLabel.collectAsStateWithLifecycle()
    val sortOption by mainViewModel.sortOption.collectAsStateWithLifecycle()
    val showCompleted by mainViewModel.showCompleted.collectAsStateWithLifecycle()
    val activeTaskDetailId by mainViewModel.activeTaskDetailId.collectAsStateWithLifecycle()
    val activeSharedTaskRef by mainViewModel.activeSharedTaskRef.collectAsStateWithLifecycle()
    val openShareSheetListId by mainViewModel.openShareSheetListId.collectAsStateWithLifecycle()
    val githubRepoSlug by mainViewModel.githubRepoSlug.collectAsStateWithLifecycle()
    val githubReleaseState by mainViewModel.githubReleaseState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showCreateListDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<TodoList?>(null) }
    var deletingList by remember { mutableStateOf<TodoList?>(null) }
    var groupingList by remember { mutableStateOf<TodoList?>(null) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showSignInForShareDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val triggerGoogleSignIn: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                mainViewModel.emitMessage("ورود موفق! لیست‌ها همگام‌سازی می‌شوند.")
            },
            onAuthError = { msg ->
                mainViewModel.emitMessage(msg)
            },
            scope = scope,
        )
    }

    LaunchedEffect(mainViewModel) {
        mainViewModel.snackbarEvents.collect { event ->
            when (event) {
                is SnackbarEvent.Message -> {
                    snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Short)
                }
                is SnackbarEvent.UndoDeleteTask -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "بازگردانی",
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        mainViewModel.undoDeleteTask(event.deletedTask)
                    }
                }
            }
        }
    }

    val lists = (listsUiState as? UiState.Success)?.data ?: emptyList()
    val tasks = (tasksUiState as? UiState.Success)?.data ?: emptyList()
    val allLabels = remember(tasks) { tasks.flatMap { it.labels }.distinct().sorted() }
    val existingGroups = remember(lists) {
        lists.map { it.groupName.trim() }.filter { it.isNotEmpty() }.distinct().sorted()
    }
    val activeTask = activeTaskDetailId?.let { id -> tasks.firstOrNull { it.id == id } }
    val activeSharedList = openShareSheetListId?.let { sid -> sharedLists.firstOrNull { it.id == sid } }

    LaunchedEffect(tasks, sharedLists, isGuest) {
        ReminderScheduler.ensureNotificationChannel(context)
        ReminderScheduler.syncTaskReminders(
            context = context,
            personalTasks = tasks,
            sharedLists = sharedLists,
            isGuest = isGuest,
        )
    }

    val activeSharedPair = activeSharedTaskRef?.let { ref ->
        val sList = sharedLists.firstOrNull { it.id == ref.sharedListId } ?: return@let null
        val sTask = sList.tasks.firstOrNull { it.id == ref.taskId } ?: return@let null
        sList to sTask
    }

    val handleShareCustomList: (TodoList) -> Unit = { list ->
        if (isGuest) {
            showSignInForShareDialog = true
        } else {
            val tasksInList = tasks.filter { it.listId == list.id }
            mainViewModel.shareCustomList(list, tasksInList)
        }
    }

    val handleOpenJoinDialog: () -> Unit = {
        if (isGuest) {
            showSignInForShareDialog = true
        } else {
            showJoinDialog = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isSettingsOpen &&
            !isSearchOpen &&
            !isStatisticsOpen &&
            listsUiState is UiState.Success &&
            tasksUiState is UiState.Success,
        drawerContent = {
            RoozkarDrawerSheet(
                displayName = displayName,
                email = email,
                isGuest = isGuest,
                onJoinSharedList = {
                    scope.launch { drawerState.close() }
                    handleOpenJoinDialog()
                },
                onOpenStatistics = {
                    scope.launch { drawerState.close() }
                    mainViewModel.openStatistics()
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    mainViewModel.openSettings()
                },
                onSignInClick = {
                    scope.launch { drawerState.close() }
                    triggerGoogleSignIn()
                },
                onSignOutClick = {
                    scope.launch { drawerState.close() }
                    signOutUser(credentialManager, scope)
                },
            )
        },
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.ime),
                    ),
                )
            },
        ) { _ ->
            when {
            listsUiState is UiState.Loading || tasksUiState is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isGuest) "در حال بارگذاری کارهای محلی…" else "در حال همگام‌سازی کارها…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            listsUiState is UiState.Error || tasksUiState is UiState.Error -> {
                val msg = (listsUiState as? UiState.Error)?.message
                    ?: (tasksUiState as? UiState.Error)?.message
                    ?: "خطا در ارتباط با سرور"
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideLayout = maxWidth >= 840.dp
                    val defaultSmartType = remember(themeSettings.hiddenSmartListKeys) {
                        SmartListType.entries.firstOrNull { themeSettings.isSmartListVisible(it) }
                            ?: SmartListType.MY_DAY
                    }
                    val effectiveDest = selectedDestination ?: ListDestination.Smart(defaultSmartType)

                    val renderDetailPane: @Composable (ListDestination, Boolean, Modifier) -> Unit =
                        { dest, showBack, mod ->
                            when (dest) {
                                is ListDestination.Shared -> {
                                    val sList = sharedLists.firstOrNull { it.id == dest.sharedListId }
                                    if (sList != null) {
                                        SharedListScreen(
                                            sharedList = sList,
                                            showBackButton = showBack,
                                            onBack = mainViewModel::closeDestination,
                                            onOpenShareSheet = { mainViewModel.openShareSheet(sList.id) },
                                            onAddTask = { title -> mainViewModel.addSharedTask(sList.id, title) },
                                            onToggleComplete = { item ->
                                                mainViewModel.toggleSharedTaskCompleted(sList.id, item.id)
                                            },
                                            onToggleImportant = { item ->
                                                mainViewModel.updateSharedTask(sList.id, item.id) {
                                                    it.copy(important = !it.important)
                                                }
                                            },
                                            onOpenTaskDetail = { item ->
                                                mainViewModel.openSharedTaskDetail(sList.id, item.id)
                                            },
                                            modifier = mod,
                                        )
                                    } else {
                                        TaskListScreen(
                                            destination = ListDestination.Smart(SmartListType.MY_DAY),
                                            lists = lists,
                                            allTasks = tasks,
                                            sortOption = sortOption,
                                            showCompleted = showCompleted,
                                            isGridView = themeSettings.isGridView,
                                            showBackButton = showBack,
                                            onBack = mainViewModel::closeDestination,
                                            onChangeSort = mainViewModel::updateSortOption,
                                            onToggleGridView = mainViewModel::toggleGridView,
                                            onToggleShowCompleted = mainViewModel::toggleShowCompleted,
                                            onAddTask = { title, opts ->
                                                mainViewModel.addTaskForDestination(
                                                    title = title,
                                                    destination = ListDestination.Smart(SmartListType.MY_DAY),
                                                    overrideDueDateMs = opts.dueDateEpochMs,
                                                    overrideImportant = opts.important,
                                                    overrideMyDay = opts.myDay,
                                                    overridePinned = opts.pinned,
                                                    overrideCardColor = opts.cardColor,
                                                )
                                            },
                                            onToggleComplete = mainViewModel::toggleTaskCompleted,
                                            onToggleImportant = mainViewModel::toggleTaskImportant,
                                            onToggleArchive = mainViewModel::toggleTaskArchived,
                                            onAddToMyDay = { mainViewModel.setTaskMyDay(it, true) },
                                            onOpenTaskDetail = { mainViewModel.openTaskDetail(it.id) },
                                            onEditCurrentList = { editingList = it },
                                            onDeleteCurrentList = { deletingList = it },
                                            onShareCurrentList = handleShareCustomList,
                                            onArchiveCompletedTasks = mainViewModel::archiveCompletedTasks,
                                            onDeleteCompletedTasks = mainViewModel::deleteCompletedTasks,
                                            modifier = mod,
                                        )
                                    }
                                }
                                else -> {
                                    TaskListScreen(
                                        destination = dest,
                                        lists = lists,
                                        allTasks = tasks,
                                        sortOption = sortOption,
                                        showCompleted = showCompleted,
                                        isGridView = themeSettings.isGridView,
                                        showBackButton = showBack,
                                        onBack = mainViewModel::closeDestination,
                                        onChangeSort = mainViewModel::updateSortOption,
                                        onToggleGridView = mainViewModel::toggleGridView,
                                        onToggleShowCompleted = mainViewModel::toggleShowCompleted,
                                        onAddTask = { title, opts ->
                                            mainViewModel.addTaskForDestination(
                                                title = title,
                                                destination = dest,
                                                overrideDueDateMs = opts.dueDateEpochMs,
                                                overrideImportant = opts.important,
                                                overrideMyDay = opts.myDay,
                                                overridePinned = opts.pinned,
                                                overrideCardColor = opts.cardColor,
                                            )
                                        },
                                        onToggleComplete = mainViewModel::toggleTaskCompleted,
                                        onToggleImportant = mainViewModel::toggleTaskImportant,
                                        onToggleArchive = mainViewModel::toggleTaskArchived,
                                        onAddToMyDay = { mainViewModel.setTaskMyDay(it, true) },
                                        onOpenTaskDetail = { mainViewModel.openTaskDetail(it.id) },
                                        onEditCurrentList = { editingList = it },
                                        onDeleteCurrentList = { deletingList = it },
                                        onShareCurrentList = handleShareCustomList,
                                        onArchiveCompletedTasks = mainViewModel::archiveCompletedTasks,
                                        onDeleteCompletedTasks = mainViewModel::deleteCompletedTasks,
                                        modifier = mod,
                                    )
                                }
                            }
                        }

                    if (isWideLayout) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            HomeDashboardScreen(
                                displayName = displayName,
                                email = email,
                                isGuest = isGuest,
                                lists = lists,
                                sharedLists = sharedLists,
                                tasks = tasks,
                                selectedDestination = effectiveDest,
                                isWideLayout = true,
                                hiddenSmartListKeys = themeSettings.hiddenSmartListKeys,
                                onSelectDestination = { mainViewModel.openDestination(it) },
                                onOpenSearch = { mainViewModel.openSearch() },
                                onOpenStatistics = { mainViewModel.openStatistics() },
                                onOpenThemeSettings = { mainViewModel.openSettings() },
                                onOpenAccount = { scope.launch { drawerState.open() } },
                                onCreateListClick = { showCreateListDialog = true },
                                onEditListClick = { editingList = it },
                                onDeleteListClick = { deletingList = it },
                                onShareListClick = handleShareCustomList,
                                onTogglePinListClick = mainViewModel::toggleListPinned,
                                onAssignGroupListClick = { groupingList = it },
                                onJoinSharedListClick = handleOpenJoinDialog,
                                modifier = Modifier.width(340.dp).fillMaxHeight(),
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            when {
                                isStatisticsOpen -> {
                                    StatisticsScreen(
                                        tasks = tasks,
                                        lists = lists,
                                        onBack = mainViewModel::closeStatistics,
                                        onOpenTaskDetail = { mainViewModel.openTaskDetail(it.id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                isSettingsOpen -> {
                                    SettingsScreen(
                                        displayName = displayName,
                                        email = email,
                                        isGuest = isGuest,
                                        settings = themeSettings,
                                        onBack = mainViewModel::closeSettings,
                                        onSelectThemeMode = mainViewModel::setThemeMode,
                                        onToggleDynamicColor = mainViewModel::setDynamicColor,
                                        onSelectPalette = mainViewModel::setColorPalette,
                                        onToggleAmoledDark = mainViewModel::setAmoledDark,
                                        onSelectFontFamily = mainViewModel::setFontFamily,
                                        onToggleGridView = mainViewModel::setGridView,
                                        onToggleSmartListVisible = mainViewModel::setSmartListVisible,
                                        onResetSmartLists = mainViewModel::resetSmartListVisibility,
                                        githubRepoSlug = githubRepoSlug,
                                        githubReleaseState = githubReleaseState,
                                        onSaveAndCheckGitHubRepo = mainViewModel::saveAndCheckGitHubRepo,
                                        onCheckGitHubUpdates = { mainViewModel.checkGitHubUpdates() },
                                        onClearGitHubRepo = mainViewModel::clearGitHubRepo,
                                        onSignInClick = triggerGoogleSignIn,
                                        onSignOutClick = { signOutUser(credentialManager, scope) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                isSearchOpen -> {
                                    SearchScreen(
                                        query = searchQuery,
                                        filter = searchFilter,
                                        selectedLabel = searchSelectedLabel,
                                        lists = lists,
                                        allTasks = tasks,
                                        onQueryChange = mainViewModel::updateSearchQuery,
                                        onFilterChange = mainViewModel::updateSearchFilter,
                                        onLabelChange = mainViewModel::updateSearchLabel,
                                        onBack = mainViewModel::closeSearch,
                                        onToggleComplete = mainViewModel::toggleTaskCompleted,
                                        onToggleImportant = mainViewModel::toggleTaskImportant,
                                        onOpenTaskDetail = { mainViewModel.openTaskDetail(it.id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                else -> {
                                    renderDetailPane(effectiveDest, false, Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        when {
                            isStatisticsOpen -> {
                                StatisticsScreen(
                                    tasks = tasks,
                                    lists = lists,
                                    onBack = mainViewModel::closeStatistics,
                                    onOpenTaskDetail = { mainViewModel.openTaskDetail(it.id) },
                                )
                            }
                            isSettingsOpen -> {
                                SettingsScreen(
                                    displayName = displayName,
                                    email = email,
                                    isGuest = isGuest,
                                    settings = themeSettings,
                                    onBack = mainViewModel::closeSettings,
                                    onSelectThemeMode = mainViewModel::setThemeMode,
                                    onToggleDynamicColor = mainViewModel::setDynamicColor,
                                    onSelectPalette = mainViewModel::setColorPalette,
                                    onToggleAmoledDark = mainViewModel::setAmoledDark,
                                    onSelectFontFamily = mainViewModel::setFontFamily,
                                    onToggleGridView = mainViewModel::setGridView,
                                    onToggleSmartListVisible = mainViewModel::setSmartListVisible,
                                    onResetSmartLists = mainViewModel::resetSmartListVisibility,
                                    githubRepoSlug = githubRepoSlug,
                                    githubReleaseState = githubReleaseState,
                                    onSaveAndCheckGitHubRepo = mainViewModel::saveAndCheckGitHubRepo,
                                    onCheckGitHubUpdates = { mainViewModel.checkGitHubUpdates() },
                                    onClearGitHubRepo = mainViewModel::clearGitHubRepo,
                                    onSignInClick = triggerGoogleSignIn,
                                    onSignOutClick = { signOutUser(credentialManager, scope) },
                                )
                            }
                            isSearchOpen -> {
                                SearchScreen(
                                    query = searchQuery,
                                    filter = searchFilter,
                                    selectedLabel = searchSelectedLabel,
                                    lists = lists,
                                    allTasks = tasks,
                                    onQueryChange = mainViewModel::updateSearchQuery,
                                    onFilterChange = mainViewModel::updateSearchFilter,
                                    onLabelChange = mainViewModel::updateSearchLabel,
                                    onBack = mainViewModel::closeSearch,
                                    onToggleComplete = mainViewModel::toggleTaskCompleted,
                                    onToggleImportant = mainViewModel::toggleTaskImportant,
                                    onOpenTaskDetail = { mainViewModel.openTaskDetail(it.id) },
                                )
                            }
                            selectedDestination != null -> {
                                renderDetailPane(selectedDestination!!, true, Modifier.fillMaxSize())
                            }
                            else -> {
                                HomeDashboardScreen(
                                    displayName = displayName,
                                    email = email,
                                    isGuest = isGuest,
                                    lists = lists,
                                    sharedLists = sharedLists,
                                    tasks = tasks,
                                    selectedDestination = null,
                                    isWideLayout = false,
                                    hiddenSmartListKeys = themeSettings.hiddenSmartListKeys,
                                    onSelectDestination = { mainViewModel.openDestination(it) },
                                    onOpenSearch = { mainViewModel.openSearch() },
                                    onOpenStatistics = { mainViewModel.openStatistics() },
                                    onOpenThemeSettings = { mainViewModel.openSettings() },
                                    onOpenAccount = { scope.launch { drawerState.open() } },
                                    onCreateListClick = { showCreateListDialog = true },
                                    onEditListClick = { editingList = it },
                                    onDeleteListClick = { deletingList = it },
                                    onShareListClick = handleShareCustomList,
                                    onTogglePinListClick = mainViewModel::toggleListPinned,
                                    onAssignGroupListClick = { groupingList = it },
                                    onJoinSharedListClick = handleOpenJoinDialog,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showCreateListDialog) {
        CreateOrEditListDialog(
            existingGroups = existingGroups,
            onDismiss = { showCreateListDialog = false },
            onConfirm = { name, color, icon, groupName, pinned ->
                showCreateListDialog = false
                mainViewModel.addList(
                    name = name,
                    colorOption = color,
                    iconOption = icon,
                    currentListCount = lists.size,
                    groupName = groupName,
                    pinned = pinned,
                )
            },
        )
    }

    editingList?.let { target ->
        CreateOrEditListDialog(
            initialName = target.name,
            initialColor = ListColorOption.fromKey(target.colorKey),
            initialIcon = ListIconOption.fromKey(target.iconKey),
            initialGroupName = target.groupName,
            initialPinned = target.pinned,
            existingGroups = existingGroups,
            isEditing = true,
            onDismiss = { editingList = null },
            onConfirm = { name, color, icon, groupName, pinned ->
                editingList = null
                mainViewModel.updateList(
                    listId = target.id,
                    name = name,
                    colorOption = color,
                    iconOption = icon,
                    groupName = groupName,
                    pinned = pinned,
                )
            },
        )
    }

    groupingList?.let { target ->
        AssignListGroupDialog(
            listName = target.name,
            initialGroup = target.groupName,
            existingGroups = existingGroups,
            onDismiss = { groupingList = null },
            onConfirm = { newGroup ->
                groupingList = null
                mainViewModel.setListGroup(target, newGroup)
            },
        )
    }

    deletingList?.let { target ->
        DeleteConfirmDialog(
            title = "حذف لیست «${target.name}»؟",
            message = "کارهای داخل این لیست پاک نمی‌شوند و به لیست «کارها» منتقل می‌شوند.",
            onDismiss = { deletingList = null },
            onConfirm = {
                deletingList = null
                mainViewModel.deleteList(target, tasks)
            },
        )
    }



    if (showJoinDialog) {
        JoinSharedListDialog(
            onDismiss = { showJoinDialog = false },
            onJoin = { code ->
                showJoinDialog = false
                mainViewModel.joinSharedList(code)
            },
        )
    }

    if (showSignInForShareDialog) {
        SignInPromptDialog(
            title = "نیاز به حساب گوگل",
            message = "برای اشتراک‌گذاری و مدیریت مشترک لیست‌ها با دیگران، ابتدا با حساب گوگل وارد شو. تمام کارهای فعلی‌ت هم خودکار به حسابت منتقل می‌شوند.",
            onSignInClick = {
                showSignInForShareDialog = false
                triggerGoogleSignIn()
            },
            onDismiss = { showSignInForShareDialog = false },
        )
    }

    activeSharedList?.let { sList ->
        ShareListSheet(
            sharedList = sList,
            currentUserId = uid,
            onCopiedCode = { mainViewModel.emitMessage("کد دعوت «${sList.inviteCode}» کپی شد") },
            onRemoveMember = { member -> mainViewModel.removeSharedMember(sList.id, member.uid) },
            onLeaveList = { mainViewModel.leaveSharedList(sList.id) },
            onDeleteSharedList = { mainViewModel.deleteSharedList(sList) },
            onDismiss = mainViewModel::closeShareSheet,
        )
    }

    activeTask?.let { task ->
        TaskDetailSheet(
            task = task,
            lists = lists,
            availableLabels = allLabels,
            onDismiss = mainViewModel::closeTaskDetail,
            onToggleComplete = { mainViewModel.toggleTaskCompleted(task) },
            onToggleImportant = { mainViewModel.toggleTaskImportant(task) },
            onTogglePin = { mainViewModel.toggleTaskPinned(task) },
            onToggleArchive = { mainViewModel.toggleTaskArchived(task) },
            onSetCardColor = { mainViewModel.setTaskCardColor(task, it) },
            onAddLabel = { mainViewModel.addTaskLabel(task, it) },
            onRemoveLabel = { mainViewModel.removeTaskLabel(task, it) },
            onSetMyDay = { mainViewModel.setTaskMyDay(task, it) },
            onUpdateTitle = { mainViewModel.updateTaskTitle(task, it) },
            onUpdateNote = { mainViewModel.updateTaskNote(task, it) },
            onSetDueDate = { mainViewModel.setTaskDueDate(task, it) },
            onSetReminder = { mainViewModel.setTaskReminder(task, it) },
            onSetRepeatRule = { mainViewModel.setTaskRepeatRule(task, it) },
            onMoveToList = { mainViewModel.moveTaskToList(task, it) },
            onAddStep = { mainViewModel.addStep(task, it) },
            onToggleStep = { mainViewModel.toggleStep(task, it) },
            onDeleteStep = { mainViewModel.deleteStep(task, it) },
            onDeleteTask = { mainViewModel.deleteTask(task) },
        )
    }

    activeSharedPair?.let { (sList, sTask) ->
        TaskDetailSheet(
            task = sTask.toDisplayTask(sList.id),
            lists = emptyList(),
            isSharedTask = true,
            onDismiss = mainViewModel::closeTaskDetail,
            onToggleComplete = { mainViewModel.toggleSharedTaskCompleted(sList.id, sTask.id) },
            onToggleImportant = {
                mainViewModel.updateSharedTask(sList.id, sTask.id) { it.copy(important = !it.important) }
            },
            onSetMyDay = {},
            onUpdateTitle = { title ->
                val clean = title.trim().take(MAX_TITLE_LENGTH)
                if (clean.isNotEmpty()) {
                    mainViewModel.updateSharedTask(sList.id, sTask.id) { it.copy(title = clean) }
                }
            },
            onUpdateNote = { note ->
                mainViewModel.updateSharedTask(sList.id, sTask.id) { it.copy(note = note.take(MAX_NOTE_LENGTH)) }
            },
            onSetDueDate = { due ->
                mainViewModel.updateSharedTask(sList.id, sTask.id) { it.copy(dueDateEpochMs = due) }
            },
            onSetReminder = { remMs ->
                mainViewModel.updateSharedTask(sList.id, sTask.id) { it.copy(reminderAtEpochMs = remMs) }
                mainViewModel.emitMessage(if (remMs != null) "یادآور تنظیم شد" else "یادآور حذف شد")
            },
            onSetRepeatRule = { rule ->
                mainViewModel.updateSharedTask(sList.id, sTask.id) { it.copy(repeatRule = rule.key) }
            },
            onMoveToList = {},
            onAddStep = { stepTitle ->
                val clean = stepTitle.trim().take(MAX_TITLE_LENGTH)
                if (clean.isNotEmpty() && sTask.steps.size < MAX_TASK_STEPS) {
                    mainViewModel.updateSharedTask(sList.id, sTask.id) {
                        it.copy(steps = it.steps + TaskStep(UUID.randomUUID().toString(), clean, false))
                    }
                }
            },
            onToggleStep = { stepId ->
                mainViewModel.updateSharedTask(sList.id, sTask.id) { item ->
                    item.copy(steps = item.steps.map { s -> if (s.id == stepId) s.copy(done = !s.done) else s })
                }
            },
            onDeleteStep = { stepId ->
                mainViewModel.updateSharedTask(sList.id, sTask.id) { item ->
                    item.copy(steps = item.steps.filterNot { s -> s.id == stepId })
                }
            },
            onDeleteTask = { mainViewModel.deleteSharedTask(sList.id, sTask.id) },
        )
    }
}
