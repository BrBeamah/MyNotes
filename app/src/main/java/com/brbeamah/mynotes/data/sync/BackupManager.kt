package com.brbeamah.mynotes.data.sync

import android.content.Context
import android.net.Uri
import com.brbeamah.mynotes.data.local.MyNotesDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val taskCount: Int,
    val noteCount: Int,
    val logCount: Int,
    val photoCount: Int
) {
    fun format(): String = "$taskCount tasks, $noteCount notes, $logCount logs, $photoCount photos"
}

class BackupManager(
    private val context: Context,
    private val dao: MyNotesDao,
    private val mediaStorage: MediaStorageManager,
    private val preferences: SyncPreferences,
    private val onRestoreCompleted: () -> Unit = {}
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        const val DB_ENTRY_NAME = "mynotes_db.json"
        const val MEDIA_PREFIX = "media/"

        fun suggestedBackupFileName(): String {
            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm"))
            return "MyNotes_backup_$stamp.zip"
        }
    }

    suspend fun exportBackupToUri(destUri: Uri): BackupSummary = withContext(Dispatchers.IO) {
        val snapshot = readLocalSnapshot()
        val activeMedia = snapshot.mediaAttachments.filter { it.deletedAt == null }
        var exportedPhotos = 0

        val outputStream = context.contentResolver.openOutputStream(destUri)
            ?: error("Unable to open destination file for writing")

        outputStream.use { rawOut ->
            ZipOutputStream(rawOut).use { zip ->
                // 1. Write database JSON
                zip.putNextEntry(ZipEntry(DB_ENTRY_NAME))
                zip.write(json.encodeToString(snapshot).encodeToByteArray())
                zip.closeEntry()

                // 2. Write every local photo file referenced by active attachments
                val writtenNames = mutableSetOf<String>()
                activeMedia.forEach { attachment ->
                    val safeName = File(attachment.fileName).name
                    if (writtenNames.add(safeName)) {
                        val file = mediaStorage.getLocalFile(safeName)
                        if (file.exists() && file.isFile) {
                            zip.putNextEntry(ZipEntry("$MEDIA_PREFIX$safeName"))
                            file.inputStream().use { input -> input.copyTo(zip) }
                            zip.closeEntry()
                            exportedPhotos++
                        }
                    }
                }
            }
        }

        val summary = BackupSummary(
            taskCount = snapshot.tasks.count { it.deletedAt == null },
            noteCount = snapshot.notes.count { it.deletedAt == null },
            logCount = snapshot.maintenanceLogs.count { it.deletedAt == null },
            photoCount = exportedPhotos
        )
        preferences.recordBackupSuccess(System.currentTimeMillis(), summary.format())
        summary
    }

    suspend fun restoreBackupFromUri(
        sourceUri: Uri,
        replaceExisting: Boolean
    ): BackupSummary = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(sourceUri)
            ?: error("Unable to open backup file")

        var restoredSnapshot: SyncSnapshot? = null
        var restoredPhotos = 0

        inputStream.use { rawIn ->
            ZipInputStream(rawIn).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name
                        when {
                            name == DB_ENTRY_NAME || name.endsWith("/$DB_ENTRY_NAME") -> {
                                val text = zip.readBytes().decodeToString()
                                restoredSnapshot = json.decodeFromString<SyncSnapshot>(text)
                            }
                            name.startsWith(MEDIA_PREFIX) -> {
                                val safeName = File(name).name
                                if (safeName.isNotBlank()) {
                                    mediaStorage.writeBytes(safeName, zip.readBytes())
                                    restoredPhotos++
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }

        val backup = restoredSnapshot
            ?: error("Invalid backup file: missing $DB_ENTRY_NAME inside archive")

        if (replaceExisting) {
            dao.replaceAllWithSnapshot(
                tagGroups = backup.tagGroups,
                tags = backup.tags,
                tasks = backup.tasks,
                taskTags = backup.taskTags,
                specs = backup.referenceSpecs,
                logs = backup.maintenanceLogs,
                notes = backup.notes,
                noteTags = backup.noteTags,
                media = backup.mediaAttachments
            )
        } else {
            val local = readLocalSnapshot()
            val merged = SyncMergeEngine.merge(local, backup)
            dao.applyMergedSnapshot(
                tagGroups = merged.tagGroups,
                tags = merged.tags,
                tasks = merged.tasks,
                taskTags = merged.taskTags,
                specs = merged.referenceSpecs,
                logs = merged.maintenanceLogs,
                notes = merged.notes,
                noteTags = merged.noteTags,
                media = merged.mediaAttachments
            )
        }

        onRestoreCompleted()

        BackupSummary(
            taskCount = backup.tasks.count { it.deletedAt == null },
            noteCount = backup.notes.count { it.deletedAt == null },
            logCount = backup.maintenanceLogs.count { it.deletedAt == null },
            photoCount = restoredPhotos
        )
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
}
