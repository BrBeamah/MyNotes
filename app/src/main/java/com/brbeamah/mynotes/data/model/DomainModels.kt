package com.brbeamah.mynotes.data.model

import com.brbeamah.mynotes.data.local.MaintenanceLogEntity
import com.brbeamah.mynotes.data.local.MediaAttachmentEntity
import com.brbeamah.mynotes.data.local.NoteEntity
import com.brbeamah.mynotes.data.local.ReferenceSpecEntity
import com.brbeamah.mynotes.data.local.TagEntity
import com.brbeamah.mynotes.data.local.TagGroupEntity
import com.brbeamah.mynotes.data.local.TaskEntity

data class TagWithGroup(
    val tag: TagEntity,
    val groupName: String
)

data class TagGroupWithTags(
    val group: TagGroupEntity,
    val tags: List<TagEntity>
)

data class TaskWithDetails(
    val task: TaskEntity,
    val tags: List<TagWithGroup>,
    val specs: List<ReferenceSpecEntity>,
    val media: List<MediaAttachmentEntity>,
    val logs: List<MaintenanceLogEntity>,
    val lastPerformedDate: Long? = logs.firstOrNull()?.performedDate
) {
    val dueStatus: DueStatus
        get() = ScheduleCalculator.dueStatus(task.nextDueDate)

    val intervalLabel: String
        get() = when {
            task.taskType == TaskType.AS_NEEDED -> "As-Needed"
            task.intervalValue != null && task.intervalUnit != null ->
                task.intervalUnit.format(task.intervalValue)
            else -> task.taskType.displayName
        }
}

data class MaintenanceLogWithDetails(
    val log: MaintenanceLogEntity,
    val task: TaskEntity?,
    val taskTags: List<TagWithGroup>,
    val media: List<MediaAttachmentEntity>,
    val followUpTaskTitle: String?
)

data class NoteWithDetails(
    val note: NoteEntity,
    val tags: List<TagWithGroup>,
    val media: List<MediaAttachmentEntity>
)

data class GlobalSearchResults(
    val query: String,
    val tasks: List<TaskWithDetails>,
    val notes: List<NoteWithDetails>,
    val logs: List<MaintenanceLogWithDetails>
) {
    val isEmpty: Boolean get() = tasks.isEmpty() && notes.isEmpty() && logs.isEmpty()
}
