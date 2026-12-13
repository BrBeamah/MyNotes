package com.brbeamah.mynotes.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MyNotesDao {

    // --- Active Flows for UI ---

    @Query("SELECT * FROM tag_groups WHERE deletedAt IS NULL ORDER BY sortOrder ASC, name ASC")
    fun observeTagGroups(): Flow<List<TagGroupEntity>>

    @Query("SELECT * FROM tags WHERE deletedAt IS NULL ORDER BY name ASC")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY nextDueDate IS NULL ASC, nextDueDate ASC, title ASC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_tags WHERE deletedAt IS NULL")
    fun observeTaskTags(): Flow<List<TaskTagCrossRef>>

    @Query("SELECT * FROM reference_specs WHERE deletedAt IS NULL ORDER BY sortOrder ASC, label ASC")
    fun observeReferenceSpecs(): Flow<List<ReferenceSpecEntity>>

    @Query("SELECT * FROM maintenance_logs WHERE deletedAt IS NULL ORDER BY performedDate DESC, updatedAt DESC")
    fun observeMaintenanceLogs(): Flow<List<MaintenanceLogEntity>>

    @Query("SELECT * FROM notes WHERE deletedAt IS NULL ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM note_tags WHERE deletedAt IS NULL")
    fun observeNoteTags(): Flow<List<NoteTagCrossRef>>

    @Query("SELECT * FROM media_attachments WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeMediaAttachments(): Flow<List<MediaAttachmentEntity>>

    // --- Point queries for Widget / Sync / Detail ---

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL AND nextDueDate IS NOT NULL ORDER BY nextDueDate ASC LIMIT :limit")
    suspend fun getUpcomingTasksSnapshot(limit: Int = 10): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): TaskEntity?

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: String): NoteEntity?

    @Query("SELECT * FROM task_tags WHERE taskId = :taskId")
    suspend fun getTaskTagRefs(taskId: String): List<TaskTagCrossRef>

    @Query("SELECT * FROM note_tags WHERE noteId = :noteId")
    suspend fun getNoteTagRefs(noteId: String): List<NoteTagCrossRef>

    @Query("SELECT * FROM media_attachments WHERE deletedAt IS NULL AND driveFileId IS NULL")
    suspend fun getMediaPendingUpload(): List<MediaAttachmentEntity>

    // --- Full Snapshot Queries (including tombstones) for Sync ---

    @Query("SELECT * FROM tag_groups")
    suspend fun getAllTagGroupsRaw(): List<TagGroupEntity>

    @Query("SELECT * FROM tags")
    suspend fun getAllTagsRaw(): List<TagEntity>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksRaw(): List<TaskEntity>

    @Query("SELECT * FROM task_tags")
    suspend fun getAllTaskTagsRaw(): List<TaskTagCrossRef>

    @Query("SELECT * FROM reference_specs")
    suspend fun getAllReferenceSpecsRaw(): List<ReferenceSpecEntity>

    @Query("SELECT * FROM maintenance_logs")
    suspend fun getAllMaintenanceLogsRaw(): List<MaintenanceLogEntity>

    @Query("SELECT * FROM notes")
    suspend fun getAllNotesRaw(): List<NoteEntity>

    @Query("SELECT * FROM note_tags")
    suspend fun getAllNoteTagsRaw(): List<NoteTagCrossRef>

    @Query("SELECT * FROM media_attachments")
    suspend fun getAllMediaAttachmentsRaw(): List<MediaAttachmentEntity>

    // --- Upserts ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTagGroups(items: List<TagGroupEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTagGroup(item: TagGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTags(items: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(item: TagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(items: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(item: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaskTags(items: List<TaskTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReferenceSpecs(items: List<ReferenceSpecEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReferenceSpec(item: ReferenceSpecEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaintenanceLogs(items: List<MaintenanceLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaintenanceLog(item: MaintenanceLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(items: List<NoteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(item: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNoteTags(items: List<NoteTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaAttachments(items: List<MediaAttachmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaAttachment(item: MediaAttachmentEntity)

    @Query("DELETE FROM tag_groups")
    suspend fun deleteAllTagGroups()

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Query("DELETE FROM task_tags")
    suspend fun deleteAllTaskTags()

    @Query("DELETE FROM reference_specs")
    suspend fun deleteAllReferenceSpecs()

    @Query("DELETE FROM maintenance_logs")
    suspend fun deleteAllMaintenanceLogs()

    @Query("DELETE FROM notes")
    suspend fun deleteAllNotes()

    @Query("DELETE FROM note_tags")
    suspend fun deleteAllNoteTags()

    @Query("DELETE FROM media_attachments")
    suspend fun deleteAllMediaAttachments()

    @Transaction
    suspend fun applyMergedSnapshot(
        tagGroups: List<TagGroupEntity>,
        tags: List<TagEntity>,
        tasks: List<TaskEntity>,
        taskTags: List<TaskTagCrossRef>,
        specs: List<ReferenceSpecEntity>,
        logs: List<MaintenanceLogEntity>,
        notes: List<NoteEntity>,
        noteTags: List<NoteTagCrossRef>,
        media: List<MediaAttachmentEntity>
    ) {
        if (tagGroups.isNotEmpty()) upsertTagGroups(tagGroups)
        if (tags.isNotEmpty()) upsertTags(tags)
        if (tasks.isNotEmpty()) upsertTasks(tasks)
        if (taskTags.isNotEmpty()) upsertTaskTags(taskTags)
        if (specs.isNotEmpty()) upsertReferenceSpecs(specs)
        if (logs.isNotEmpty()) upsertMaintenanceLogs(logs)
        if (notes.isNotEmpty()) upsertNotes(notes)
        if (noteTags.isNotEmpty()) upsertNoteTags(noteTags)
        if (media.isNotEmpty()) upsertMediaAttachments(media)
    }

    @Transaction
    suspend fun replaceAllWithSnapshot(
        tagGroups: List<TagGroupEntity>,
        tags: List<TagEntity>,
        tasks: List<TaskEntity>,
        taskTags: List<TaskTagCrossRef>,
        specs: List<ReferenceSpecEntity>,
        logs: List<MaintenanceLogEntity>,
        notes: List<NoteEntity>,
        noteTags: List<NoteTagCrossRef>,
        media: List<MediaAttachmentEntity>
    ) {
        deleteAllTagGroups()
        deleteAllTags()
        deleteAllTasks()
        deleteAllTaskTags()
        deleteAllReferenceSpecs()
        deleteAllMaintenanceLogs()
        deleteAllNotes()
        deleteAllNoteTags()
        deleteAllMediaAttachments()
        applyMergedSnapshot(tagGroups, tags, tasks, taskTags, specs, logs, notes, noteTags, media)
    }
}
