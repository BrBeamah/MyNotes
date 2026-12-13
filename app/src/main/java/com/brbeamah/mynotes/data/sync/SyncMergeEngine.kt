package com.brbeamah.mynotes.data.sync

import com.brbeamah.mynotes.data.local.MaintenanceLogEntity
import com.brbeamah.mynotes.data.local.MediaAttachmentEntity
import com.brbeamah.mynotes.data.local.NoteEntity
import com.brbeamah.mynotes.data.local.NoteTagCrossRef
import com.brbeamah.mynotes.data.local.ReferenceSpecEntity
import com.brbeamah.mynotes.data.local.TagEntity
import com.brbeamah.mynotes.data.local.TagGroupEntity
import com.brbeamah.mynotes.data.local.TaskEntity
import com.brbeamah.mynotes.data.local.TaskTagCrossRef
import kotlinx.serialization.Serializable

@Serializable
data class SyncSnapshot(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val tagGroups: List<TagGroupEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val taskTags: List<TaskTagCrossRef> = emptyList(),
    val referenceSpecs: List<ReferenceSpecEntity> = emptyList(),
    val maintenanceLogs: List<MaintenanceLogEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val noteTags: List<NoteTagCrossRef> = emptyList(),
    val mediaAttachments: List<MediaAttachmentEntity> = emptyList()
)

object SyncMergeEngine {

    /**
     * Merges two [SyncSnapshot]s at the individual record level using [updatedAt] timestamps.
     * Newer records win; soft-delete tombstones (`deletedAt != null`) propagate cleanly without
     * clobbering concurrent edits to other records by other users.
     */
    fun merge(local: SyncSnapshot, remote: SyncSnapshot, nowMillis: Long = System.currentTimeMillis()): SyncSnapshot {
        return SyncSnapshot(
            schemaVersion = maxOf(local.schemaVersion, remote.schemaVersion),
            exportedAt = nowMillis,
            tagGroups = mergeByKey(local.tagGroups, remote.tagGroups, { it.id }, { it.updatedAt }, { it.deletedAt }),
            tags = mergeByKey(local.tags, remote.tags, { it.id }, { it.updatedAt }, { it.deletedAt }),
            tasks = mergeByKey(local.tasks, remote.tasks, { it.id }, { it.updatedAt }, { it.deletedAt }),
            taskTags = mergeByKey(
                local.taskTags,
                remote.taskTags,
                { "${it.taskId}|${it.tagId}" },
                { it.updatedAt },
                { it.deletedAt }
            ),
            referenceSpecs = mergeByKey(
                local.referenceSpecs,
                remote.referenceSpecs,
                { it.id },
                { it.updatedAt },
                { it.deletedAt }
            ),
            maintenanceLogs = mergeByKey(
                local.maintenanceLogs,
                remote.maintenanceLogs,
                { it.id },
                { it.updatedAt },
                { it.deletedAt }
            ),
            notes = mergeByKey(local.notes, remote.notes, { it.id }, { it.updatedAt }, { it.deletedAt }),
            noteTags = mergeByKey(
                local.noteTags,
                remote.noteTags,
                { "${it.noteId}|${it.tagId}" },
                { it.updatedAt },
                { it.deletedAt }
            ),
            mediaAttachments = mergeMedia(local.mediaAttachments, remote.mediaAttachments)
        )
    }

    private fun <T> mergeByKey(
        local: List<T>,
        remote: List<T>,
        keySelector: (T) -> String,
        updatedAtSelector: (T) -> Long,
        deletedAtSelector: (T) -> Long?
    ): List<T> {
        val merged = LinkedHashMap<String, T>()
        local.forEach { merged[keySelector(it)] = it }
        remote.forEach { remoteItem ->
            val key = keySelector(remoteItem)
            val localItem = merged[key]
            if (localItem == null) {
                merged[key] = remoteItem
            } else {
                val localTs = updatedAtSelector(localItem)
                val remoteTs = updatedAtSelector(remoteItem)
                val winner = when {
                    remoteTs > localTs -> remoteItem
                    localTs > remoteTs -> localItem
                    deletedAtSelector(remoteItem) != null && deletedAtSelector(localItem) == null -> remoteItem
                    else -> localItem
                }
                merged[key] = winner
            }
        }
        return merged.values.toList()
    }

    private fun mergeMedia(
        local: List<MediaAttachmentEntity>,
        remote: List<MediaAttachmentEntity>
    ): List<MediaAttachmentEntity> {
        val merged = LinkedHashMap<String, MediaAttachmentEntity>()
        local.forEach { merged[it.id] = it }
        remote.forEach { remoteItem ->
            val localItem = merged[remoteItem.id]
            if (localItem == null) {
                merged[remoteItem.id] = remoteItem
            } else {
                val winner = when {
                    remoteItem.updatedAt > localItem.updatedAt -> remoteItem
                    localItem.updatedAt > remoteItem.updatedAt -> localItem
                    remoteItem.deletedAt != null && localItem.deletedAt == null -> remoteItem
                    else -> localItem
                }
                // Preserve driveFileId if either copy already has it uploaded
                val resolvedDriveId = winner.driveFileId ?: localItem.driveFileId ?: remoteItem.driveFileId
                merged[remoteItem.id] = winner.copy(driveFileId = resolvedDriveId)
            }
        }
        return merged.values.toList()
    }
}
