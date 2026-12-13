package com.brbeamah.mynotes.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.brbeamah.mynotes.data.local.MyNotesDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

sealed class SyncStatus {
    data object LocalOnly : SyncStatus()
    data object Idle : SyncStatus()
    data object Syncing : SyncStatus()
    data class Synced(val timestampMillis: Long) : SyncStatus()
    data object Offline : SyncStatus()
    data object NeedsAuth : SyncStatus()
    data class Error(val message: String) : SyncStatus()
}

class DriveSyncManager(
    private val context: Context,
    private val dao: MyNotesDao,
    private val preferences: SyncPreferences,
    private val driveApi: DriveApiClient,
    private val authManager: DriveAuthManager,
    private val mediaStorage: MediaStorageManager,
    private val onSyncCompleted: () -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private var debouncedSyncJob: Job? = null

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.LocalOnly)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    companion object {
        const val DB_FILE_NAME = "mynotes_db.json"
        const val MEDIA_SUBFOLDER_NAME = "media"
        private const val DEFERRED_WORK_NAME = "mynotes_drive_sync"
    }

    init {
        scope.launch {
            preferences.settingsFlow.collect { settings ->
                if (settings.localOnlyMode) {
                    _syncStatus.value = SyncStatus.LocalOnly
                } else if (_syncStatus.value is SyncStatus.LocalOnly) {
                    _syncStatus.value = settings.lastSyncTimeMillis?.let { SyncStatus.Synced(it) } ?: SyncStatus.Idle
                }
            }
        }
    }

    fun scheduleDebouncedSync() {
        debouncedSyncJob?.cancel()
        debouncedSyncJob = scope.launch {
            delay(3_000)
            val settings = preferences.currentSettings()
            if (!settings.localOnlyMode) {
                if (isOnline()) {
                    syncNow()
                } else {
                    _syncStatus.value = SyncStatus.Offline
                    enqueueDeferredWork()
                }
            }
        }
    }

    fun enqueueDeferredWork() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setInitialDelay(5, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(DEFERRED_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun syncNow(explicitToken: String? = null): Boolean = syncMutex.withLock {
        val settings = preferences.currentSettings()
        if (settings.localOnlyMode) {
            _syncStatus.value = SyncStatus.LocalOnly
            return false
        }
        if (!isOnline()) {
            _syncStatus.value = SyncStatus.Offline
            enqueueDeferredWork()
            return false
        }

        _syncStatus.value = SyncStatus.Syncing

        val accessToken = explicitToken ?: when (val auth = authManager.requestAccessToken()) {
            is DriveAuthResult.Authorized -> auth.accessToken
            is DriveAuthResult.NeedsConsent -> {
                _syncStatus.value = SyncStatus.NeedsAuth
                return false
            }
            is DriveAuthResult.Error -> {
                preferences.recordSyncError(auth.message)
                _syncStatus.value = SyncStatus.Error(auth.message)
                return false
            }
        }

        return try {
            val folderId = resolveOrCreateRootFolder(accessToken, settings)
            val mediaFolder = driveApi.findFolderByName(accessToken, MEDIA_SUBFOLDER_NAME, folderId)
                ?: driveApi.createFolder(accessToken, MEDIA_SUBFOLDER_NAME, folderId)

            val localSnapshot = readLocalSnapshot()
            val remoteDbMeta = driveApi.findFileInFolder(accessToken, folderId, DB_FILE_NAME)

            val remoteSnapshot = if (remoteDbMeta != null) {
                val bytes = driveApi.downloadFileBytes(accessToken, remoteDbMeta.id)
                val text = bytes.decodeToString()
                if (text.isNotBlank()) json.decodeFromString<SyncSnapshot>(text) else SyncSnapshot()
            } else {
                SyncSnapshot()
            }

            // Merge local and remote snapshots at the record level
            val merged = SyncMergeEngine.merge(localSnapshot, remoteSnapshot)

            // Sync media attachments (upload local-only files, download missing remote files)
            val updatedMedia = merged.mediaAttachments.map { item ->
                if (item.deletedAt != null) {
                    item
                } else {
                    val localFile = mediaStorage.getLocalFile(item.fileName)
                    when {
                        item.driveFileId == null && localFile.exists() -> {
                            val uploaded = driveApi.uploadOrUpdateFile(
                                accessToken = accessToken,
                                folderId = mediaFolder.id,
                                existingFileId = null,
                                fileName = item.fileName,
                                mimeType = "image/jpeg",
                                content = localFile.readBytes()
                            )
                            item.copy(driveFileId = uploaded.id, updatedAt = System.currentTimeMillis())
                        }
                        item.driveFileId != null && !localFile.exists() -> {
                            runCatching {
                                val bytes = driveApi.downloadFileBytes(accessToken, item.driveFileId)
                                mediaStorage.writeBytes(item.fileName, bytes)
                            }
                            item
                        }
                        else -> item
                    }
                }
            }

            val finalSnapshot = merged.copy(
                exportedAt = System.currentTimeMillis(),
                mediaAttachments = updatedMedia
            )

            // Persist merged snapshot to Room
            dao.applyMergedSnapshot(
                tagGroups = finalSnapshot.tagGroups,
                tags = finalSnapshot.tags,
                tasks = finalSnapshot.tasks,
                taskTags = finalSnapshot.taskTags,
                specs = finalSnapshot.referenceSpecs,
                logs = finalSnapshot.maintenanceLogs,
                notes = finalSnapshot.notes,
                noteTags = finalSnapshot.noteTags,
                media = finalSnapshot.mediaAttachments
            )

            // Upload merged JSON back to Google Drive
            val encodedBytes = json.encodeToString(finalSnapshot).encodeToByteArray()
            driveApi.uploadOrUpdateFile(
                accessToken = accessToken,
                folderId = folderId,
                existingFileId = remoteDbMeta?.id,
                fileName = DB_FILE_NAME,
                mimeType = "application/json",
                content = encodedBytes
            )

            val ts = System.currentTimeMillis()
            preferences.recordSyncSuccess(ts)
            _syncStatus.value = SyncStatus.Synced(ts)
            onSyncCompleted()
            true
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Sync failed"
            preferences.recordSyncError(msg)
            _syncStatus.value = SyncStatus.Error(msg)
            false
        }
    }

    private suspend fun resolveOrCreateRootFolder(accessToken: String, settings: SyncSettings): String {
        if (!settings.driveFolderId.isNullOrBlank()) {
            return settings.driveFolderId
        }
        val existing = driveApi.findFolderByName(accessToken, settings.driveFolderName)
        val folder = existing ?: driveApi.createFolder(accessToken, settings.driveFolderName)
        preferences.setDriveFolder(folder.id, folder.name)
        return folder.id
    }

    private suspend fun readLocalSnapshot(): SyncSnapshot {
        return SyncSnapshot(
            schemaVersion = 1,
            exportedAt = System.currentTimeMillis(),
            tagGroups = dao.getAllTagGroupsRaw(),
            tags = dao.getAllTagsRaw(),
            tasks = dao.getAllTasksRaw(),
            taskTags = dao.getAllTaskTagsRaw(),
            referenceSpecs = dao.getAllReferenceSpecsRaw(),
            maintenanceLogs = dao.getAllMaintenanceLogsRaw(),
            notes = dao.getAllNotesRaw(),
            noteTags = dao.getAllNoteTagsRaw(),
            mediaAttachments = dao.getAllMediaAttachmentsRaw()
        )
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
