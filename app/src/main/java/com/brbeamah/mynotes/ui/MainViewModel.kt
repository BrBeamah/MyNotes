package com.brbeamah.mynotes.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.brbeamah.mynotes.AppContainer
import com.brbeamah.mynotes.data.local.MaintenanceLogEntity
import com.brbeamah.mynotes.data.local.MediaAttachmentEntity
import com.brbeamah.mynotes.data.local.NoteEntity
import com.brbeamah.mynotes.data.local.ReferenceSpecEntity
import com.brbeamah.mynotes.data.local.TagEntity
import com.brbeamah.mynotes.data.local.TagGroupEntity
import com.brbeamah.mynotes.data.model.GlobalSearchResults
import com.brbeamah.mynotes.data.model.IntervalUnit
import com.brbeamah.mynotes.data.model.MaintenanceLogWithDetails
import com.brbeamah.mynotes.data.model.MediaOwnerType
import com.brbeamah.mynotes.data.model.NoteWithDetails
import com.brbeamah.mynotes.data.model.TagGroupWithTags
import com.brbeamah.mynotes.data.model.TaskType
import com.brbeamah.mynotes.data.model.TaskWithDetails
import com.brbeamah.mynotes.data.sync.DriveAuthResult
import com.brbeamah.mynotes.data.sync.SyncSettings
import com.brbeamah.mynotes.data.sync.SyncStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(val container: AppContainer) : ViewModel() {

    private val repo = container.repository

    val tagGroups: StateFlow<List<TagGroupWithTags>> = repo.tagGroupsWithTags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks: StateFlow<List<TaskWithDetails>> = repo.tasksWithDetails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<NoteWithDetails>> = repo.notesWithDetails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val historyLogs: StateFlow<List<MaintenanceLogWithDetails>> = repo.historyLogsWithDetails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val syncStatus: StateFlow<SyncStatus> = container.syncManager.syncStatus
    val syncSettings: StateFlow<SyncSettings> = container.syncPreferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncSettings())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<GlobalSearchResults> = _searchQuery
        .flatMapLatest { repo.searchAll(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            GlobalSearchResults("", emptyList(), emptyList(), emptyList())
        )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun triggerSync(explicitToken: String? = null) {
        viewModelScope.launch {
            container.syncManager.syncNow(explicitToken)
        }
    }

    suspend fun requestDriveAuth(): DriveAuthResult = container.driveAuth.requestAccessToken()

    fun setLocalOnlyMode(localOnly: Boolean) {
        viewModelScope.launch {
            container.syncPreferences.setLocalOnlyMode(localOnly)
            if (!localOnly) {
                container.syncManager.syncNow()
            }
        }
    }

    fun updateDriveFolder(folderId: String?, folderName: String) {
        viewModelScope.launch {
            container.syncPreferences.setDriveFolder(folderId, folderName)
        }
    }

    fun connectDriveWithToken(accessToken: String) {
        viewModelScope.launch {
            container.syncPreferences.setLocalOnlyMode(false)
            container.syncManager.syncNow(explicitToken = accessToken)
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repo.seedSampleDataIfEmpty()
        }
    }

    // --- Tags ---

    fun createTagGroup(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createTagGroup(name, sortOrder = tagGroups.value.size)
        }
    }

    fun createTag(groupId: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createTag(groupId, name)
        }
    }

    fun deleteTag(tag: TagEntity) {
        viewModelScope.launch { repo.deleteTag(tag) }
    }

    fun deleteTagGroup(group: TagGroupEntity) {
        viewModelScope.launch { repo.deleteTagGroup(group) }
    }

    // --- Tasks & Specs ---

    fun saveTask(
        existingId: String? = null,
        title: String,
        taskType: TaskType,
        intervalValue: Int?,
        intervalUnit: IntervalUnit?,
        nextDueDate: Long?,
        permanentNotesMd: String,
        tagIds: Set<String>,
        defaultFollowUpTaskId: String? = null,
        onSaved: (String) -> Unit = {}
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repo.saveTask(
                existingId = existingId,
                title = title,
                taskType = taskType,
                intervalValue = intervalValue,
                intervalUnit = intervalUnit,
                nextDueDate = nextDueDate,
                permanentNotesMd = permanentNotesMd,
                tagIds = tagIds,
                defaultFollowUpTaskId = defaultFollowUpTaskId
            )
            onSaved(id)
        }
    }

    fun updateTaskPermanentNotes(taskId: String, notesMd: String) {
        viewModelScope.launch { repo.updateTaskPermanentNotes(taskId, notesMd) }
    }

    fun deleteTask(taskId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteTask(taskId)
            onDeleted()
        }
    }

    fun saveReferenceSpec(taskId: String, label: String, value: String, existingId: String? = null) {
        if (label.isBlank() || value.isBlank()) return
        viewModelScope.launch {
            repo.saveReferenceSpec(taskId = taskId, label = label, value = value, existingId = existingId)
        }
    }

    fun deleteReferenceSpec(spec: ReferenceSpecEntity) {
        viewModelScope.launch { repo.deleteReferenceSpec(spec) }
    }

    // --- Maintenance Logging ---

    fun logMaintenanceEvent(
        taskId: String,
        performedDateMillis: Long,
        notesMd: String,
        customNextDueDateMillis: Long?,
        triggerFollowUp: Boolean,
        followUpTaskTitle: String?,
        existingFollowUpTaskId: String?,
        followUpDueDateMillis: Long?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.logMaintenanceEvent(
                taskId = taskId,
                performedDateMillis = performedDateMillis,
                notesMd = notesMd,
                customNextDueDateMillis = customNextDueDateMillis,
                triggerFollowUp = triggerFollowUp,
                followUpTaskTitle = followUpTaskTitle,
                existingFollowUpTaskId = existingFollowUpTaskId,
                followUpDueDateMillis = followUpDueDateMillis
            )
            onDone()
        }
    }

    fun deleteMaintenanceLog(log: MaintenanceLogEntity) {
        viewModelScope.launch { repo.deleteMaintenanceLog(log) }
    }

    // --- Notes ---

    fun saveNote(
        existingId: String? = null,
        title: String,
        contentMd: String,
        isPinned: Boolean,
        tagIds: Set<String>,
        onSaved: (String) -> Unit = {}
    ) {
        if (title.isBlank() && contentMd.isBlank()) return
        viewModelScope.launch {
            val id = repo.saveNote(
                existingId = existingId,
                title = title.ifBlank { "Untitled Note" },
                contentMd = contentMd,
                isPinned = isPinned,
                tagIds = tagIds
            )
            onSaved(id)
        }
    }

    fun toggleNotePinned(note: NoteEntity) {
        viewModelScope.launch { repo.toggleNotePinned(note) }
    }

    fun deleteNote(noteId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteNote(noteId)
            onDeleted()
        }
    }

    // --- Media ---

    fun attachImageFromUri(ownerType: MediaOwnerType, ownerId: String, uri: Uri, caption: String = "") {
        viewModelScope.launch {
            runCatching {
                val fileName = container.mediaStorage.importAndCompressImage(uri)
                repo.addMediaAttachment(ownerType, ownerId, fileName, caption)
            }
        }
    }

    fun deleteMedia(media: MediaAttachmentEntity) {
        viewModelScope.launch { repo.deleteMediaAttachment(media) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
