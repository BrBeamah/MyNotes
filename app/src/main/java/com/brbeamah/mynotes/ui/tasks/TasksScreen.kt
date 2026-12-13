package com.brbeamah.mynotes.ui.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.brbeamah.mynotes.data.local.TagEntity
import com.brbeamah.mynotes.data.local.TagGroupEntity
import com.brbeamah.mynotes.data.model.IntervalUnit
import com.brbeamah.mynotes.data.model.ScheduleCalculator
import com.brbeamah.mynotes.data.model.TagGroupWithTags
import com.brbeamah.mynotes.data.model.TaskType
import com.brbeamah.mynotes.data.model.TaskWithDetails
import com.brbeamah.mynotes.ui.components.DueStatusBadge
import com.brbeamah.mynotes.ui.components.MyNotesDatePickerDialog
import com.brbeamah.mynotes.ui.components.TagChipFlowRow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    tasks: List<TaskWithDetails>,
    tagGroups: List<TagGroupWithTags>,
    selectedTagId: String?,
    onSelectTagId: (String?) -> Unit,
    onTaskClick: (String) -> Unit,
    onQuickLogClick: (TaskWithDetails) -> Unit,
    onManageTagsClick: () -> Unit
) {
    var selectedType by remember { mutableStateOf<TaskType?>(null) }

    val filteredTasks = remember(tasks, selectedTagId, selectedType) {
        tasks.filter { item ->
            val matchesTag = selectedTagId == null || item.tags.any { it.tag.id == selectedTagId }
            val matchesType = selectedType == null || item.task.taskType == selectedType
            matchesTag && matchesType
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Task Type Filter Row
        item(key = "type_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("All Types") }
                )
                TaskType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = if (selectedType == type) null else type },
                        label = { Text(type.displayName) }
                    )
                }
            }
        }

        // Grouped Tags Browser
        item(key = "tag_groups_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Browse by Tag Group",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = onManageTagsClick) {
                    Icon(Icons.Default.Label, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text("Manage Tags")
                }
            }
        }

        if (tagGroups.isNotEmpty()) {
            item(key = "tag_groups_chips") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (selectedTagId != null) {
                        TextButton(
                            onClick = { onSelectTagId(null) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Clear Tag Filter")
                        }
                    }
                    tagGroups.forEach { groupWithTags ->
                        if (groupWithTags.tags.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = groupWithTags.group.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    groupWithTags.tags.forEach { tag ->
                                        FilterChip(
                                            selected = selectedTagId == tag.id,
                                            onClick = {
                                                onSelectTagId(if (selectedTagId == tag.id) null else tag.id)
                                            },
                                            label = { Text(tag.name) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "divider") { HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp)) }

        if (filteredTasks.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = "No tasks match the current filter. Tap + to create a task.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(filteredTasks, key = { it.task.id }) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTaskClick(item.task.id) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${item.task.taskType.displayName} • ${item.intervalLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (item.task.nextDueDate != null) {
                                DueStatusBadge(item.dueStatus, item.task.nextDueDate)
                            }
                        }

                        if (item.specs.isNotEmpty()) {
                            Text(
                                text = item.specs.take(2).joinToString(" • ") { "${it.label}: ${it.value}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        TagChipFlowRow(tags = item.tags, onTagClick = { onSelectTagId(it) })

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.logs.size} log(s) • ${item.media.size} photo(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { onQuickLogClick(item) }) {
                                Text("Log Event")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    existing: TaskWithDetails?,
    tagGroups: List<TagGroupWithTags>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        taskType: TaskType,
        intervalValue: Int?,
        intervalUnit: IntervalUnit?,
        nextDueDate: Long?,
        permanentNotesMd: String,
        tagIds: Set<String>
    ) -> Unit
) {
    var title by remember { mutableStateOf(existing?.task?.title ?: "") }
    var taskType by remember { mutableStateOf(existing?.task?.taskType ?: TaskType.REPETITIVE) }
    var intervalValueText by remember { mutableStateOf((existing?.task?.intervalValue ?: 6).toString()) }
    var intervalUnit by remember { mutableStateOf(existing?.task?.intervalUnit ?: IntervalUnit.MONTHS) }
    var nextDueDate by remember {
        mutableStateOf(
            existing?.task?.nextDueDate ?: if (existing == null) ScheduleCalculator.todayEpochMillis() else null
        )
    }
    var permanentNotesMd by remember { mutableStateOf(existing?.task?.permanentNotesMd ?: "") }
    var selectedTagIds by remember {
        mutableStateOf(existing?.tags?.map { it.tag.id }?.toSet() ?: emptySet())
    }
    var unitExpanded by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Maintenance Task" else "Edit Task") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Name") },
                    placeholder = { Text("e.g., Oil Change, Check Salt Level") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Task Type", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskType.entries.forEach { type ->
                        FilterChip(
                            selected = taskType == type,
                            onClick = {
                                taskType = type
                                if (type == TaskType.AS_NEEDED) nextDueDate = null
                            },
                            label = { Text(type.displayName) }
                        )
                    }
                }

                if (taskType != TaskType.AS_NEEDED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = intervalValueText,
                            onValueChange = { intervalValueText = it.filter(Char::isDigit) },
                            label = { Text("Every") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.4f)
                        )
                        ExposedDropdownMenuBox(
                            expanded = unitExpanded,
                            onExpandedChange = { unitExpanded = it },
                            modifier = Modifier.weight(0.6f)
                        ) {
                            OutlinedTextField(
                                value = intervalUnit.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unit") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(unitExpanded) },
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = unitExpanded,
                                onDismissRequest = { unitExpanded = false }
                            ) {
                                IntervalUnit.entries.forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit.displayName) },
                                        onClick = {
                                            intervalUnit = unit
                                            unitExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Next Due Date", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = nextDueDate?.let { ScheduleCalculator.formatDate(it) } ?: "None",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (nextDueDate != null) {
                            TextButton(onClick = { nextDueDate = null }) { Text("Clear") }
                        }
                        OutlinedButton(onClick = { showDueDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.padding(horizontal = 2.dp))
                            Text("Pick")
                        }
                    }
                }

                if (tagGroups.isNotEmpty()) {
                    Text("Tags", style = MaterialTheme.typography.labelLarge)
                    tagGroups.forEach { group ->
                        if (group.tags.isNotEmpty()) {
                            Text(
                                text = group.group.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                group.tags.forEach { tag ->
                                    val selected = tag.id in selectedTagIds
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedTagIds = if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                                        },
                                        label = { Text(tag.name) }
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = permanentNotesMd,
                    onValueChange = { permanentNotesMd = it },
                    label = { Text("Permanent Reference Notes (Markdown)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedInterval = intervalValueText.toIntOrNull()?.coerceAtLeast(1)
                    onSave(
                        title,
                        taskType,
                        if (taskType == TaskType.AS_NEEDED) null else parsedInterval,
                        if (taskType == TaskType.AS_NEEDED) null else intervalUnit,
                        nextDueDate,
                        permanentNotesMd,
                        selectedTagIds
                    )
                },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDueDatePicker) {
        MyNotesDatePickerDialog(
            initialDateMillis = nextDueDate,
            onDateSelected = { nextDueDate = it },
            onDismiss = { showDueDatePicker = false }
        )
    }
}

@Composable
fun TagManagerDialog(
    tagGroups: List<TagGroupWithTags>,
    onCreateGroup: (String) -> Unit,
    onCreateTag: (groupId: String, name: String) -> Unit,
    onDeleteTag: (TagEntity) -> Unit,
    onDeleteGroup: (TagGroupEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var newGroupName by remember { mutableStateOf("") }
    var newTagNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Tag Groups & Tags") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newGroupName,
                        onValueChange = { newGroupName = it },
                        label = { Text("New Group (e.g. Vehicles)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newGroupName.isNotBlank()) {
                                onCreateGroup(newGroupName)
                                newGroupName = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add group")
                    }
                }

                HorizontalDivider()

                tagGroups.forEach { groupWithTags ->
                    val groupId = groupWithTags.group.id
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = groupWithTags.group.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onDeleteGroup(groupWithTags.group) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete group", modifier = Modifier.size(18.dp))
                            }
                        }

                        groupWithTags.tags.forEach { tag ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tag.name, style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { onDeleteTag(tag) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete tag", modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        val draftTag = newTagNames[groupId].orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = draftTag,
                                onValueChange = { newTagNames = newTagNames + (groupId to it) },
                                placeholder = { Text("Add tag to ${groupWithTags.group.name}") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (draftTag.isNotBlank()) {
                                        onCreateTag(groupId, draftTag)
                                        newTagNames = newTagNames + (groupId to "")
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add tag")
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
