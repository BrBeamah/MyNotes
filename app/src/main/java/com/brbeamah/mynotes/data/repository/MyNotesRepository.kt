package com.brbeamah.mynotes.data.repository

import com.brbeamah.mynotes.data.local.MaintenanceLogEntity
import com.brbeamah.mynotes.data.local.MediaAttachmentEntity
import com.brbeamah.mynotes.data.local.MyNotesDao
import com.brbeamah.mynotes.data.local.NoteEntity
import com.brbeamah.mynotes.data.local.NoteTagCrossRef
import com.brbeamah.mynotes.data.local.ReferenceSpecEntity
import com.brbeamah.mynotes.data.local.TagEntity
import com.brbeamah.mynotes.data.local.TagGroupEntity
import com.brbeamah.mynotes.data.local.TaskEntity
import com.brbeamah.mynotes.data.local.TaskTagCrossRef
import com.brbeamah.mynotes.data.model.GlobalSearchResults
import com.brbeamah.mynotes.data.model.IntervalUnit
import com.brbeamah.mynotes.data.model.MaintenanceLogWithDetails
import com.brbeamah.mynotes.data.model.MediaOwnerType
import com.brbeamah.mynotes.data.model.NoteWithDetails
import com.brbeamah.mynotes.data.model.ScheduleCalculator
import com.brbeamah.mynotes.data.model.TagGroupWithTags
import com.brbeamah.mynotes.data.model.TagWithGroup
import com.brbeamah.mynotes.data.model.TaskType
import com.brbeamah.mynotes.data.model.TaskWithDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID

class MyNotesRepository(
    private val dao: MyNotesDao,
    private val onLocalChange: () -> Unit = {}
) {
    private fun now(): Long = System.currentTimeMillis()
    private fun newId(): String = UUID.randomUUID().toString()

    val tagGroupsWithTags: Flow<List<TagGroupWithTags>> = combine(
        dao.observeTagGroups(),
        dao.observeTags()
    ) { groups, tags ->
        val tagsByGroup = tags.groupBy { it.groupId }
        groups.map { group ->
            TagGroupWithTags(
                group = group,
                tags = tagsByGroup[group.id].orEmpty()
            )
        }
    }

    private val allTagsWithGroup: Flow<Map<String, TagWithGroup>> = combine(
        dao.observeTagGroups(),
        dao.observeTags()
    ) { groups, tags ->
        val groupMap = groups.associateBy { it.id }
        tags.associate { tag ->
            tag.id to TagWithGroup(
                tag = tag,
                groupName = groupMap[tag.groupId]?.name ?: "General"
            )
        }
    }

    val tasksWithDetails: Flow<List<TaskWithDetails>> = combine(
        dao.observeTasks(),
        dao.observeTaskTags(),
        allTagsWithGroup,
        dao.observeReferenceSpecs(),
        dao.observeMaintenanceLogs(),
        dao.observeMediaAttachments()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val tasks = values[0] as List<TaskEntity>
        @Suppress("UNCHECKED_CAST")
        val taskTags = values[1] as List<TaskTagCrossRef>
        @Suppress("UNCHECKED_CAST")
        val tagMap = values[2] as Map<String, TagWithGroup>
        @Suppress("UNCHECKED_CAST")
        val specs = values[3] as List<ReferenceSpecEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[4] as List<MaintenanceLogEntity>
        @Suppress("UNCHECKED_CAST")
        val media = values[5] as List<MediaAttachmentEntity>

        val tagsByTask = taskTags.groupBy { it.taskId }
        val specsByTask = specs.groupBy { it.taskId }
        val logsByTask = logs.groupBy { it.taskId }
        val mediaByTask = media.filter { it.ownerType == MediaOwnerType.TASK }.groupBy { it.ownerId }

        tasks.map { task ->
            TaskWithDetails(
                task = task,
                tags = tagsByTask[task.id].orEmpty().mapNotNull { tagMap[it.tagId] }
                    .sortedWith(compareBy({ it.groupName }, { it.tag.name })),
                specs = specsByTask[task.id].orEmpty(),
                media = mediaByTask[task.id].orEmpty(),
                logs = logsByTask[task.id].orEmpty()
            )
        }
    }

    val notesWithDetails: Flow<List<NoteWithDetails>> = combine(
        dao.observeNotes(),
        dao.observeNoteTags(),
        allTagsWithGroup,
        dao.observeMediaAttachments()
    ) { notes, noteTags, tagMap, media ->
        val tagsByNote = noteTags.groupBy { it.noteId }
        val mediaByNote = media.filter { it.ownerType == MediaOwnerType.NOTE }.groupBy { it.ownerId }
        notes.map { note ->
            NoteWithDetails(
                note = note,
                tags = tagsByNote[note.id].orEmpty().mapNotNull { tagMap[it.tagId] }
                    .sortedWith(compareBy({ it.groupName }, { it.tag.name })),
                media = mediaByNote[note.id].orEmpty()
            )
        }
    }

    val historyLogsWithDetails: Flow<List<MaintenanceLogWithDetails>> = combine(
        dao.observeMaintenanceLogs(),
        dao.observeTasks(),
        dao.observeTaskTags(),
        allTagsWithGroup,
        dao.observeMediaAttachments()
    ) { logs, tasks, taskTags, tagMap, media ->
        val taskMap = tasks.associateBy { it.id }
        val tagsByTask = taskTags.groupBy { it.taskId }
        val mediaByLog = media.filter { it.ownerType == MediaOwnerType.LOG }.groupBy { it.ownerId }
        logs.map { log ->
            MaintenanceLogWithDetails(
                log = log,
                task = taskMap[log.taskId],
                taskTags = tagsByTask[log.taskId].orEmpty().mapNotNull { tagMap[it.tagId] },
                media = mediaByLog[log.id].orEmpty(),
                followUpTaskTitle = log.followUpTaskId?.let { taskMap[it]?.title }
            )
        }
    }

    fun searchAll(query: String): Flow<GlobalSearchResults> = combine(
        tasksWithDetails,
        notesWithDetails,
        historyLogsWithDetails
    ) { tasks, notes, logs ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            GlobalSearchResults(query, emptyList(), emptyList(), emptyList())
        } else {
            val matchedTasks = tasks.filter { t ->
                t.task.title.lowercase().contains(q) ||
                    t.task.permanentNotesMd.lowercase().contains(q) ||
                    t.specs.any { it.label.lowercase().contains(q) || it.value.lowercase().contains(q) } ||
                    t.tags.any { it.tag.name.lowercase().contains(q) || it.groupName.lowercase().contains(q) }
            }
            val matchedNotes = notes.filter { n ->
                n.note.title.lowercase().contains(q) ||
                    n.note.contentMd.lowercase().contains(q) ||
                    n.tags.any { it.tag.name.lowercase().contains(q) || it.groupName.lowercase().contains(q) }
            }
            val matchedLogs = logs.filter { l ->
                l.log.notesMd.lowercase().contains(q) ||
                    (l.task?.title?.lowercase()?.contains(q) == true) ||
                    l.taskTags.any { it.tag.name.lowercase().contains(q) }
            }
            GlobalSearchResults(query, matchedTasks, matchedNotes, matchedLogs)
        }
    }

    // --- Tag Group & Tag CRUD ---

    suspend fun createTagGroup(name: String, sortOrder: Int = 0): TagGroupEntity {
        val entity = TagGroupEntity(
            id = newId(),
            name = name.trim(),
            sortOrder = sortOrder,
            updatedAt = now()
        )
        dao.upsertTagGroup(entity)
        onLocalChange()
        return entity
    }

    suspend fun createTag(groupId: String, name: String, colorHex: String? = null): TagEntity {
        val entity = TagEntity(
            id = newId(),
            groupId = groupId,
            name = name.trim(),
            colorHex = colorHex,
            updatedAt = now()
        )
        dao.upsertTag(entity)
        onLocalChange()
        return entity
    }

    suspend fun deleteTag(tag: TagEntity) {
        val ts = now()
        dao.upsertTag(tag.copy(updatedAt = ts, deletedAt = ts))
        onLocalChange()
    }

    suspend fun deleteTagGroup(group: TagGroupEntity) {
        val ts = now()
        dao.upsertTagGroup(group.copy(updatedAt = ts, deletedAt = ts))
        onLocalChange()
    }

    // --- Task CRUD ---

    suspend fun saveTask(
        existingId: String? = null,
        title: String,
        taskType: TaskType,
        intervalValue: Int?,
        intervalUnit: IntervalUnit?,
        nextDueDate: Long?,
        permanentNotesMd: String,
        tagIds: Set<String>,
        defaultFollowUpTaskId: String? = null
    ): String {
        val ts = now()
        val id = existingId ?: newId()
        val task = TaskEntity(
            id = id,
            title = title.trim(),
            taskType = taskType,
            intervalValue = if (taskType == TaskType.AS_NEEDED) null else intervalValue,
            intervalUnit = if (taskType == TaskType.AS_NEEDED) null else intervalUnit,
            nextDueDate = nextDueDate,
            permanentNotesMd = permanentNotesMd,
            defaultFollowUpTaskId = defaultFollowUpTaskId,
            updatedAt = ts,
            deletedAt = null
        )
        dao.upsertTask(task)
        syncTaskTags(id, tagIds, ts)
        onLocalChange()
        return id
    }

    suspend fun updateTaskPermanentNotes(taskId: String, notesMd: String) {
        val existing = dao.getTaskById(taskId) ?: return
        dao.upsertTask(existing.copy(permanentNotesMd = notesMd, updatedAt = now()))
        onLocalChange()
    }

    suspend fun deleteTask(taskId: String) {
        val existing = dao.getTaskById(taskId) ?: return
        val ts = now()
        dao.upsertTask(existing.copy(updatedAt = ts, deletedAt = ts))
        onLocalChange()
    }

    private suspend fun syncTaskTags(taskId: String, desiredTagIds: Set<String>, ts: Long) {
        val currentRefs = dao.getTaskTagRefs(taskId).associateBy { it.tagId }
        val toUpsert = mutableListOf<TaskTagCrossRef>()

        desiredTagIds.forEach { tagId ->
            val existing = currentRefs[tagId]
            if (existing == null || existing.deletedAt != null) {
                toUpsert += TaskTagCrossRef(taskId = taskId, tagId = tagId, updatedAt = ts, deletedAt = null)
            }
        }
        currentRefs.values.forEach { ref ->
            if (ref.tagId !in desiredTagIds && ref.deletedAt == null) {
                toUpsert += ref.copy(updatedAt = ts, deletedAt = ts)
            }
        }
        if (toUpsert.isNotEmpty()) {
            dao.upsertTaskTags(toUpsert)
        }
    }

    // --- Reference Specs ---

    suspend fun saveReferenceSpec(
        taskId: String,
        label: String,
        value: String,
        existingId: String? = null,
        sortOrder: Int = 0
    ) {
        val spec = ReferenceSpecEntity(
            id = existingId ?: newId(),
            taskId = taskId,
            label = label.trim(),
            value = value.trim(),
            sortOrder = sortOrder,
            updatedAt = now(),
            deletedAt = null
        )
        dao.upsertReferenceSpec(spec)
        onLocalChange()
    }

    suspend fun deleteReferenceSpec(spec: ReferenceSpecEntity) {
        val ts = now()
        dao.upsertReferenceSpec(spec.copy(updatedAt = ts, deletedAt = ts))
        onLocalChange()
    }

    // --- Logging Maintenance Events + Inspection-to-Action Trigger ---

    suspend fun logMaintenanceEvent(
        taskId: String,
        performedDateMillis: Long,
        notesMd: String,
        customNextDueDateMillis: Long?,
        triggerFollowUp: Boolean = false,
        followUpTaskTitle: String? = null,
        existingFollowUpTaskId: String? = null,
        followUpDueDateMillis: Long? = null,
        attachedMediaIds: List<String> = emptyList()
    ): String {
        val task = dao.getTaskById(taskId) ?: error("Task $taskId not found")
        val ts = now()

        var createdOrLinkedFollowUpId: String? = null
        if (triggerFollowUp) {
            val targetDue = followUpDueDateMillis ?: ScheduleCalculator.localDateToEpochMillis(
                LocalDate.now().plusDays(3)
            )
            if (!existingFollowUpTaskId.isNullOrBlank()) {
                val existingFollowUp = dao.getTaskById(existingFollowUpTaskId)
                if (existingFollowUp != null) {
                    dao.upsertTask(existingFollowUp.copy(nextDueDate = targetDue, updatedAt = ts))
                    createdOrLinkedFollowUpId = existingFollowUp.id
                }
            } else if (!followUpTaskTitle.isNullOrBlank()) {
                val parentTagIds = dao.getTaskTagRefs(taskId)
                    .filter { it.deletedAt == null }
                    .map { it.tagId }
                    .toSet()
                createdOrLinkedFollowUpId = saveTask(
                    title = followUpTaskTitle,
                    taskType = TaskType.AS_NEEDED,
                    intervalValue = null,
                    intervalUnit = null,
                    nextDueDate = targetDue,
                    permanentNotesMd = "Triggered by inspection: **${task.title}**",
                    tagIds = parentTagIds
                )
            }
        }

        val logId = newId()
        val log = MaintenanceLogEntity(
            id = logId,
            taskId = taskId,
            performedDate = performedDateMillis,
            customNextDueDate = customNextDueDateMillis,
            notesMd = notesMd.trim(),
            triggeredFollowUp = triggerFollowUp,
            followUpTaskId = createdOrLinkedFollowUpId,
            updatedAt = ts,
            deletedAt = null
        )
        dao.upsertMaintenanceLog(log)

        val resolvedNextDueDate = when {
            customNextDueDateMillis != null -> customNextDueDateMillis
            task.taskType == TaskType.AS_NEEDED -> null
            else -> ScheduleCalculator.calculateNextDueDate(
                performedDateMillis = performedDateMillis,
                intervalValue = task.intervalValue,
                intervalUnit = task.intervalUnit
            )
        }

        dao.upsertTask(
            task.copy(
                nextDueDate = resolvedNextDueDate,
                defaultFollowUpTaskId = createdOrLinkedFollowUpId ?: task.defaultFollowUpTaskId,
                updatedAt = ts
            )
        )

        onLocalChange()
        return logId
    }

    suspend fun deleteMaintenanceLog(log: MaintenanceLogEntity) {
        val ts = now()
        dao.upsertMaintenanceLog(log.copy(updatedAt = ts, deletedAt = ts))
        onLocalChange()
    }

    // --- Standalone Notes CRUD ---

    suspend fun saveNote(
        existingId: String? = null,
        title: String,
        contentMd: String,
        isPinned: Boolean,
        tagIds: Set<String>
    ): String {
        val ts = now()
        val id = existingId ?: newId()
        val note = NoteEntity(
            id = id,
            title = title.trim(),
            contentMd = contentMd,
            isPinned = isPinned,
            updatedAt = ts,
            deletedAt = null
        )
        dao.upsertNote(note)
        syncNoteTags(id, tagIds, ts)
        onLocalChange()
        return id
    }

    suspend fun toggleNotePinned(note: NoteEntity) {
        dao.upsertNote(note.copy(isPinned = !note.isPinned, updatedAt = now()))
        onLocalChange()
    }

    suspend fun deleteNote(noteId: String) {
        val existing = dao.getNoteById(noteId) ?: return
        val ts = now()
        dao.upsertNote(existing.copy(updatedAt = ts, deletedAt = ts))
        onLocalChange()
    }

    private suspend fun syncNoteTags(noteId: String, desiredTagIds: Set<String>, ts: Long) {
        val currentRefs = dao.getNoteTagRefs(noteId).associateBy { it.tagId }
        val toUpsert = mutableListOf<NoteTagCrossRef>()

        desiredTagIds.forEach { tagId ->
            val existing = currentRefs[tagId]
            if (existing == null || existing.deletedAt != null) {
                toUpsert += NoteTagCrossRef(noteId = noteId, tagId = tagId, updatedAt = ts, deletedAt = null)
            }
        }
        currentRefs.values.forEach { ref ->
            if (ref.tagId !in desiredTagIds && ref.deletedAt == null) {
                toUpsert += ref.copy(updatedAt = ts, deletedAt = ts)
            }
        }
        if (toUpsert.isNotEmpty()) {
            dao.upsertNoteTags(toUpsert)
        }
    }

    // --- Media Attachments ---

    suspend fun addMediaAttachment(
        ownerType: MediaOwnerType,
        ownerId: String,
        fileName: String,
        caption: String = ""
    ): MediaAttachmentEntity {
        val media = MediaAttachmentEntity(
            id = newId(),
            ownerType = ownerType,
            ownerId = ownerId,
            fileName = fileName,
            driveFileId = null,
            caption = caption,
            updatedAt = now(),
            deletedAt = null
        )
        dao.upsertMediaAttachment(media)
        onLocalChange()
        return media
    }

    suspend fun deleteMediaAttachment(media: MediaAttachmentEntity) {
        val ts = now()
        dao.upsertMediaAttachment(media.copy(updatedAt = ts, deletedAt = ts))
        onLocalChange()
    }

    // --- Starter Sample Data ---

    suspend fun seedSampleDataIfEmpty() {
        if (dao.getAllTasksRaw().isNotEmpty() || dao.getAllTagGroupsRaw().isNotEmpty()) return

        val vehiclesGroup = createTagGroup("Vehicles", sortOrder = 0)
        val roomsGroup = createTagGroup("Rooms", sortOrder = 1)
        val systemsGroup = createTagGroup("Systems", sortOrder = 2)

        val carTag = createTag(vehiclesGroup.id, "Honda Civic", "#1E88E5")
        val kitchenTag = createTag(roomsGroup.id, "Kitchen", "#43A047")
        val laundryTag = createTag(roomsGroup.id, "Laundry", "#8E24AA")
        val exteriorTag = createTag(roomsGroup.id, "Exterior", "#FB8C00")
        val plumbingTag = createTag(systemsGroup.id, "Plumbing", "#00897B")

        val today = LocalDate.now()

        val oilTaskId = saveTask(
            title = "Oil Change",
            taskType = TaskType.REPETITIVE,
            intervalValue = 6,
            intervalUnit = IntervalUnit.MONTHS,
            nextDueDate = ScheduleCalculator.localDateToEpochMillis(today.plusDays(5)),
            permanentNotesMd = "Warm up engine for 5 minutes before draining.\n- Replace crush washer every time\n- Torque drain plug to **29 ft-lbs**",
            tagIds = setOf(carTag.id)
        )
        saveReferenceSpec(oilTaskId, "Drain Plug Wrench", "17mm", sortOrder = 0)
        saveReferenceSpec(oilTaskId, "Oil Filter Part #", "15400-PLM-A02", sortOrder = 1)
        saveReferenceSpec(oilTaskId, "Oil Type & Capacity", "0W-20 Synthetic (4.4 qt)", sortOrder = 2)

        val tiresTaskId = saveTask(
            title = "Replace Tires",
            taskType = TaskType.AS_NEEDED,
            intervalValue = null,
            intervalUnit = null,
            nextDueDate = null,
            permanentNotesMd = "Target tread depth replacement at 3/32\". Rotate every other oil change.",
            tagIds = setOf(carTag.id)
        )
        saveReferenceSpec(tiresTaskId, "Tire Size", "215/50R17", sortOrder = 0)
        saveReferenceSpec(tiresTaskId, "Lug Nut Torque", "80 ft-lbs (19mm)", sortOrder = 1)

        val refillSaltTaskId = saveTask(
            title = "Refill Water Softener Salt",
            taskType = TaskType.AS_NEEDED,
            intervalValue = null,
            intervalUnit = null,
            nextDueDate = null,
            permanentNotesMd = "Use **40 lb solar salt crystals** (blue bag). Keep level above water line.",
            tagIds = setOf(laundryTag.id, plumbingTag.id)
        )

        saveTask(
            title = "Check Water Softener Salt Level",
            taskType = TaskType.INSPECTION,
            intervalValue = 2,
            intervalUnit = IntervalUnit.WEEKS,
            nextDueDate = ScheduleCalculator.localDateToEpochMillis(today.minusDays(1)),
            permanentNotesMd = "Open brine tank lid in laundry room. If salt is below 1/3 full, trigger **Refill Water Softener Salt**.",
            tagIds = setOf(laundryTag.id, plumbingTag.id),
            defaultFollowUpTaskId = refillSaltTaskId
        )

        val filterTaskId = saveTask(
            title = "Change Fridge Water Filter",
            taskType = TaskType.REPETITIVE,
            intervalValue = 6,
            intervalUnit = IntervalUnit.MONTHS,
            nextDueDate = ScheduleCalculator.localDateToEpochMillis(today.plusDays(18)),
            permanentNotesMd = "Flush 2 gallons of water after installing new filter and reset filter indicator.",
            tagIds = setOf(kitchenTag.id, plumbingTag.id)
        )
        saveReferenceSpec(filterTaskId, "Filter Model", "MWF / XWFE", sortOrder = 0)

        saveTask(
            title = "Clean Exterior Gutters",
            taskType = TaskType.REPETITIVE,
            intervalValue = 6,
            intervalUnit = IntervalUnit.MONTHS,
            nextDueDate = ScheduleCalculator.localDateToEpochMillis(today.plusDays(40)),
            permanentNotesMd = "Check downspout elbows on north side after fall leaves.",
            tagIds = setOf(exteriorTag.id)
        )

        saveNote(
            title = "House Paint Colors & Finishes",
            contentMd = "# Interior Paint\n- **Kitchen Walls**: Sherwin-Williams Alabaster (Satin)\n- **Trim**: Pure White (Semi-Gloss)\n- **Exterior Shutters**: Tricorn Black",
            isPinned = true,
            tagIds = setOf(kitchenTag.id, exteriorTag.id)
        )
    }
}
