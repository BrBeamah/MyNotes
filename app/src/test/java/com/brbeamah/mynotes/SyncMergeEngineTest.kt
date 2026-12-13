package com.brbeamah.mynotes

import com.brbeamah.mynotes.data.local.MediaAttachmentEntity
import com.brbeamah.mynotes.data.local.NoteEntity
import com.brbeamah.mynotes.data.local.TaskEntity
import com.brbeamah.mynotes.data.local.TaskTagCrossRef
import com.brbeamah.mynotes.data.model.MediaOwnerType
import com.brbeamah.mynotes.data.model.TaskType
import com.brbeamah.mynotes.data.sync.SyncMergeEngine
import com.brbeamah.mynotes.data.sync.SyncSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SyncMergeEngineTest {

    @Test
    fun merge_combinesConcurrentEditsFromTwoUsersWithoutDataLoss() {
        val local = SyncSnapshot(
            tasks = listOf(
                TaskEntity(id = "t1", title = "Oil Change (Local Update)", taskType = TaskType.REPETITIVE, updatedAt = 200L),
                TaskEntity(id = "t2", title = "Local New Task", taskType = TaskType.AS_NEEDED, updatedAt = 150L)
            )
        )
        val remote = SyncSnapshot(
            tasks = listOf(
                TaskEntity(id = "t1", title = "Oil Change (Older)", taskType = TaskType.REPETITIVE, updatedAt = 100L),
                TaskEntity(id = "t3", title = "Remote New Task", taskType = TaskType.INSPECTION, updatedAt = 180L)
            )
        )

        val merged = SyncMergeEngine.merge(local, remote, nowMillis = 300L)
        val byId = merged.tasks.associateBy { it.id }

        assertEquals(3, byId.size)
        assertEquals("Oil Change (Local Update)", byId["t1"]?.title)
        assertEquals("Local New Task", byId["t2"]?.title)
        assertEquals("Remote New Task", byId["t3"]?.title)
    }

    @Test
    fun merge_propagatesNewerSoftDeleteTombstone() {
        val local = SyncSnapshot(
            notes = listOf(
                NoteEntity(id = "n1", title = "Old Note", contentMd = "Hello", updatedAt = 100L, deletedAt = null)
            )
        )
        val remote = SyncSnapshot(
            notes = listOf(
                NoteEntity(id = "n1", title = "Old Note", contentMd = "Hello", updatedAt = 250L, deletedAt = 250L)
            )
        )

        val merged = SyncMergeEngine.merge(local, remote)
        assertEquals(1, merged.notes.size)
        assertNotNull(merged.notes.first().deletedAt)
        assertEquals(250L, merged.notes.first().deletedAt)
    }

    @Test
    fun merge_preservesDriveFileIdOnMediaAttachment() {
        val local = SyncSnapshot(
            mediaAttachments = listOf(
                MediaAttachmentEntity(
                    id = "m1",
                    ownerType = MediaOwnerType.TASK,
                    ownerId = "t1",
                    fileName = "photo.jpg",
                    driveFileId = null,
                    caption = "Updated caption",
                    updatedAt = 200L
                )
            )
        )
        val remote = SyncSnapshot(
            mediaAttachments = listOf(
                MediaAttachmentEntity(
                    id = "m1",
                    ownerType = MediaOwnerType.TASK,
                    ownerId = "t1",
                    fileName = "photo.jpg",
                    driveFileId = "drive_abc_123",
                    caption = "Old caption",
                    updatedAt = 150L
                )
            )
        )

        val merged = SyncMergeEngine.merge(local, remote)
        val item = merged.mediaAttachments.first()
        assertEquals("Updated caption", item.caption)
        assertEquals("drive_abc_123", item.driveFileId)
    }

    @Test
    fun merge_mergesTaskTagCrossRefsByCompositeKey() {
        val local = SyncSnapshot(
            taskTags = listOf(
                TaskTagCrossRef(taskId = "t1", tagId = "tag_car", updatedAt = 100L, deletedAt = null),
                TaskTagCrossRef(taskId = "t1", tagId = "tag_old", updatedAt = 300L, deletedAt = 300L)
            )
        )
        val remote = SyncSnapshot(
            taskTags = listOf(
                TaskTagCrossRef(taskId = "t1", tagId = "tag_old", updatedAt = 100L, deletedAt = null),
                TaskTagCrossRef(taskId = "t1", tagId = "tag_kitchen", updatedAt = 200L, deletedAt = null)
            )
        )

        val merged = SyncMergeEngine.merge(local, remote)
        val byKey = merged.taskTags.associateBy { "${it.taskId}|${it.tagId}" }
        assertEquals(3, byKey.size)
        assertEquals(300L, byKey["t1|tag_old"]?.deletedAt)
        assertEquals(null, byKey["t1|tag_kitchen"]?.deletedAt)
    }
}
