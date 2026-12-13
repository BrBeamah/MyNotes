package com.brbeamah.mynotes.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.brbeamah.mynotes.data.model.IntervalUnit
import com.brbeamah.mynotes.data.model.MediaOwnerType
import com.brbeamah.mynotes.data.model.TaskType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "tag_groups")
data class TagGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val name: String,
    val colorHex: String? = null,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val taskType: TaskType = TaskType.REPETITIVE,
    val intervalValue: Int? = null,
    val intervalUnit: IntervalUnit? = null,
    val nextDueDate: Long? = null,
    val permanentNotesMd: String = "",
    val defaultFollowUpTaskId: String? = null,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "task_tags", primaryKeys = ["taskId", "tagId"])
data class TaskTagCrossRef(
    val taskId: String,
    val tagId: String,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "reference_specs")
data class ReferenceSpecEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val label: String,
    val value: String,
    val sortOrder: Int = 0,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "maintenance_logs")
data class MaintenanceLogEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val performedDate: Long,
    val customNextDueDate: Long? = null,
    val notesMd: String = "",
    val triggeredFollowUp: Boolean = false,
    val followUpTaskId: String? = null,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val contentMd: String = "",
    val isPinned: Boolean = false,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "note_tags", primaryKeys = ["noteId", "tagId"])
data class NoteTagCrossRef(
    val noteId: String,
    val tagId: String,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
@Entity(tableName = "media_attachments")
data class MediaAttachmentEntity(
    @PrimaryKey val id: String,
    val ownerType: MediaOwnerType,
    val ownerId: String,
    val fileName: String,
    val driveFileId: String? = null,
    val caption: String = "",
    val updatedAt: Long,
    val deletedAt: Long? = null
)
