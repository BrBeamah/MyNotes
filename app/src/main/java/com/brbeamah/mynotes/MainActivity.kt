package com.brbeamah.mynotes

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.brbeamah.mynotes.data.model.MediaOwnerType
import com.brbeamah.mynotes.data.model.TaskWithDetails
import com.brbeamah.mynotes.data.sync.SyncStatus
import com.brbeamah.mynotes.ui.MainViewModel
import com.brbeamah.mynotes.ui.components.QuickLogMaintenanceSheet
import com.brbeamah.mynotes.ui.components.SyncStatusChip
import com.brbeamah.mynotes.ui.history.HistoryScreen
import com.brbeamah.mynotes.ui.notes.NoteEditorScreen
import com.brbeamah.mynotes.ui.notes.NotesScreen
import com.brbeamah.mynotes.ui.search.SearchScreen
import com.brbeamah.mynotes.ui.settings.SettingsScreen
import com.brbeamah.mynotes.ui.tasks.TagManagerDialog
import com.brbeamah.mynotes.ui.tasks.TaskDetailScreen
import com.brbeamah.mynotes.ui.tasks.TaskEditorDialog
import com.brbeamah.mynotes.ui.tasks.TasksScreen
import com.brbeamah.mynotes.ui.theme.MyNotesTheme
import com.brbeamah.mynotes.ui.upcoming.UpcomingScreen

enum class BottomTab(val label: String, val icon: ImageVector) {
    UPCOMING("Upcoming", Icons.Default.EventAvailable),
    TASKS("Tasks", Icons.Default.Build),
    NOTES("Notes", Icons.Default.Description),
    HISTORY("History", Icons.Default.History)
}

private sealed class AppOverlay {
    data object None : AppOverlay()
    data class TaskDetail(val taskId: String) : AppOverlay()
    data class NoteEditor(val noteId: String?) : AppOverlay()
    data object Search : AppOverlay()
    data object Settings : AppOverlay()
}

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
    }

    private var deepLinkTaskId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkTaskId = intent?.getStringExtra(EXTRA_TASK_ID)

        val app = application as MyNotesApplication

        setContent {
            MyNotesTheme {
                val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container))
                MyNotesAppRoot(
                    viewModel = viewModel,
                    initialTaskId = deepLinkTaskId,
                    onConsumeDeepLink = { deepLinkTaskId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deepLinkTaskId = intent.getStringExtra(EXTRA_TASK_ID)
    }

    override fun onResume() {
        super.onResume()
        val app = application as MyNotesApplication
        app.container.syncManager.scheduleDebouncedSync()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyNotesAppRoot(
    viewModel: MainViewModel,
    initialTaskId: String?,
    onConsumeDeepLink: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsState()
    val tagGroups by viewModel.tagGroups.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val historyLogs by viewModel.historyLogs.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val syncSettings by viewModel.syncSettings.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    var currentTab by remember { mutableStateOf(BottomTab.UPCOMING) }
    var overlay by remember { mutableStateOf<AppOverlay>(AppOverlay.None) }
    var selectedTaskTagFilter by remember { mutableStateOf<String?>(null) }

    var quickLogTask by remember { mutableStateOf<TaskWithDetails?>(null) }
    var editingTask by remember { mutableStateOf<TaskWithDetails?>(null) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var showTagManager by remember { mutableStateOf(false) }

    LaunchedEffect(initialTaskId) {
        if (!initialTaskId.isNullOrBlank()) {
            overlay = AppOverlay.TaskDetail(initialTaskId)
            onConsumeDeepLink()
        }
    }

    when (val currentOverlay = overlay) {
        is AppOverlay.TaskDetail -> {
            val detailTask = tasks.firstOrNull { it.task.id == currentOverlay.taskId }
            if (detailTask == null) {
                overlay = AppOverlay.None
            } else {
                TaskDetailScreen(
                    task = detailTask,
                    mediaStorage = viewModel.container.mediaStorage,
                    onBack = { overlay = AppOverlay.None },
                    onEditTask = { editingTask = detailTask },
                    onDeleteTask = {
                        viewModel.deleteTask(detailTask.task.id) { overlay = AppOverlay.None }
                    },
                    onLogMaintenance = { quickLogTask = detailTask },
                    onSaveSpec = { label, value ->
                        viewModel.saveReferenceSpec(detailTask.task.id, label, value)
                    },
                    onDeleteSpec = { viewModel.deleteReferenceSpec(it) },
                    onUpdatePermanentNotes = { viewModel.updateTaskPermanentNotes(detailTask.task.id, it) },
                    onAttachPhotoUri = { uri ->
                        viewModel.attachImageFromUri(MediaOwnerType.TASK, detailTask.task.id, uri)
                    },
                    onDeleteMedia = { viewModel.deleteMedia(it) },
                    onDeleteLog = { viewModel.deleteMaintenanceLog(it) }
                )
            }
        }

        is AppOverlay.NoteEditor -> {
            val existingNote = currentOverlay.noteId?.let { id -> notes.firstOrNull { it.note.id == id } }
            NoteEditorScreen(
                existing = existingNote,
                tagGroups = tagGroups,
                mediaStorage = viewModel.container.mediaStorage,
                onBack = { overlay = AppOverlay.None },
                onSave = { title, contentMd, isPinned, tagIds ->
                    viewModel.saveNote(
                        existingId = existingNote?.note?.id,
                        title = title,
                        contentMd = contentMd,
                        isPinned = isPinned,
                        tagIds = tagIds
                    ) { savedId ->
                        if (existingNote == null) {
                            overlay = AppOverlay.NoteEditor(savedId)
                        } else {
                            overlay = AppOverlay.None
                        }
                    }
                },
                onDelete = existingNote?.let {
                    { viewModel.deleteNote(it.note.id) { overlay = AppOverlay.None } }
                },
                onAttachPhotoUri = existingNote?.let {
                    { uri -> viewModel.attachImageFromUri(MediaOwnerType.NOTE, it.note.id, uri) }
                },
                onDeleteMedia = { viewModel.deleteMedia(it) }
            )
        }

        is AppOverlay.Search -> {
            SearchScreen(
                query = searchQuery,
                results = searchResults,
                onQueryChange = { viewModel.setSearchQuery(it) },
                onBack = { overlay = AppOverlay.None },
                onTaskClick = { overlay = AppOverlay.TaskDetail(it) },
                onNoteClick = { overlay = AppOverlay.NoteEditor(it) }
            )
        }

        is AppOverlay.Settings -> {
            SettingsScreen(
                settings = syncSettings,
                syncStatus = syncStatus,
                driveAuthManager = viewModel.container.driveAuth,
                onBack = { overlay = AppOverlay.None },
                onSetLocalOnly = { viewModel.setLocalOnlyMode(it) },
                onUpdateDriveFolder = { id, name -> viewModel.updateDriveFolder(id, name) },
                onConnectedWithToken = { viewModel.connectDriveWithToken(it) },
                onSyncNow = { viewModel.triggerSync() },
                onLoadSampleData = { viewModel.loadSampleData() }
            )
        }

        is AppOverlay.None -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(currentTab.label) },
                        actions = {
                            SyncStatusChip(
                                syncStatus = syncStatus,
                                onClick = {
                                    if (syncStatus is SyncStatus.LocalOnly || syncStatus is SyncStatus.NeedsAuth || syncStatus is SyncStatus.Error) {
                                        overlay = AppOverlay.Settings
                                    } else {
                                        viewModel.triggerSync()
                                    }
                                }
                            )
                            IconButton(onClick = { overlay = AppOverlay.Search }) {
                                Icon(Icons.Default.Search, contentDescription = "Search")
                            }
                            IconButton(onClick = { overlay = AppOverlay.Settings }) {
                                Icon(Icons.Default.Settings, contentDescription = "Settings")
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        BottomTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                },
                floatingActionButton = {
                    when (currentTab) {
                        BottomTab.UPCOMING, BottomTab.TASKS -> {
                            FloatingActionButton(onClick = { showCreateTaskDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = "Add task")
                            }
                        }
                        BottomTab.NOTES -> {
                            FloatingActionButton(onClick = { overlay = AppOverlay.NoteEditor(null) }) {
                                Icon(Icons.Default.Add, contentDescription = "Add note")
                            }
                        }
                        BottomTab.HISTORY -> Unit
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (currentTab) {
                        BottomTab.UPCOMING -> {
                            UpcomingScreen(
                                tasks = tasks,
                                isSyncing = syncStatus is SyncStatus.Syncing,
                                onRefresh = { viewModel.triggerSync() },
                                onTaskClick = { overlay = AppOverlay.TaskDetail(it) },
                                onQuickLogClick = { quickLogTask = it },
                                onTagClick = { tagId ->
                                    selectedTaskTagFilter = tagId
                                    currentTab = BottomTab.TASKS
                                },
                                onCreateTaskClick = { showCreateTaskDialog = true },
                                onLoadSampleData = { viewModel.loadSampleData() }
                            )
                        }
                        BottomTab.TASKS -> {
                            TasksScreen(
                                tasks = tasks,
                                tagGroups = tagGroups,
                                selectedTagId = selectedTaskTagFilter,
                                onSelectTagId = { selectedTaskTagFilter = it },
                                onTaskClick = { overlay = AppOverlay.TaskDetail(it) },
                                onQuickLogClick = { quickLogTask = it },
                                onManageTagsClick = { showTagManager = true }
                            )
                        }
                        BottomTab.NOTES -> {
                            NotesScreen(
                                notes = notes,
                                tagGroups = tagGroups,
                                onNoteClick = { overlay = AppOverlay.NoteEditor(it) },
                                onTogglePin = { viewModel.toggleNotePinned(it) }
                            )
                        }
                        BottomTab.HISTORY -> {
                            HistoryScreen(
                                logs = historyLogs,
                                tagGroups = tagGroups,
                                onTaskClick = { overlay = AppOverlay.TaskDetail(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Global Modals
    quickLogTask?.let { target ->
        QuickLogMaintenanceSheet(
            task = target,
            allTasks = tasks,
            onDismiss = { quickLogTask = null },
            onSaveLog = { performedDate, notesMd, customNextDue, triggerFollowUp, followUpTitle, existingFollowUpId, followUpDue ->
                viewModel.logMaintenanceEvent(
                    taskId = target.task.id,
                    performedDateMillis = performedDate,
                    notesMd = notesMd,
                    customNextDueDateMillis = customNextDue,
                    triggerFollowUp = triggerFollowUp,
                    followUpTaskTitle = followUpTitle,
                    existingFollowUpTaskId = existingFollowUpId,
                    followUpDueDateMillis = followUpDue
                ) {
                    quickLogTask = null
                }
            }
        )
    }

    if (showCreateTaskDialog || editingTask != null) {
        val currentEdit = editingTask
        TaskEditorDialog(
            existing = currentEdit,
            tagGroups = tagGroups,
            onDismiss = {
                showCreateTaskDialog = false
                editingTask = null
            },
            onSave = { title, type, intervalVal, intervalUnit, nextDue, permanentNotes, tagIds ->
                viewModel.saveTask(
                    existingId = currentEdit?.task?.id,
                    title = title,
                    taskType = type,
                    intervalValue = intervalVal,
                    intervalUnit = intervalUnit,
                    nextDueDate = nextDue,
                    permanentNotesMd = permanentNotes,
                    tagIds = tagIds,
                    defaultFollowUpTaskId = currentEdit?.task?.defaultFollowUpTaskId
                ) {
                    showCreateTaskDialog = false
                    editingTask = null
                }
            }
        )
    }

    if (showTagManager) {
        TagManagerDialog(
            tagGroups = tagGroups,
            onCreateGroup = { viewModel.createTagGroup(it) },
            onCreateTag = { groupId, name -> viewModel.createTag(groupId, name) },
            onDeleteTag = { viewModel.deleteTag(it) },
            onDeleteGroup = { viewModel.deleteTagGroup(it) },
            onDismiss = { showTagManager = false }
        )
    }
}
