package com.brbeamah.mynotes.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.brbeamah.mynotes.data.model.MaintenanceLogWithDetails
import com.brbeamah.mynotes.data.model.ScheduleCalculator
import com.brbeamah.mynotes.data.model.TagGroupWithTags
import com.brbeamah.mynotes.data.model.TaskType
import com.brbeamah.mynotes.ui.components.MarkdownText
import com.brbeamah.mynotes.ui.components.TagChipFlowRow

@Composable
fun HistoryScreen(
    logs: List<MaintenanceLogWithDetails>,
    tagGroups: List<TagGroupWithTags>,
    onTaskClick: (String) -> Unit
) {
    var selectedTagId by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<TaskType?>(null) }

    val allTags = remember(tagGroups) { tagGroups.flatMap { it.tags } }

    val filteredLogs = remember(logs, selectedTagId, selectedType) {
        logs.filter { entry ->
            val matchesTag = selectedTagId == null || entry.taskTags.any { it.tag.id == selectedTagId }
            val matchesType = selectedType == null || entry.task?.taskType == selectedType
            matchesTag && matchesType
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Filter by Task Type (Repetitive vs As-Needed vs Inspection)
        item(key = "history_type_filter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("All Events") }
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

        // Filter by Tag (e.g., Specific Vehicle or Room)
        if (allTags.isNotEmpty()) {
            item(key = "history_tag_filter") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedTagId == null,
                        onClick = { selectedTagId = null },
                        label = { Text("All Tags") }
                    )
                    allTags.forEach { tag ->
                        FilterChip(
                            selected = selectedTagId == tag.id,
                            onClick = { selectedTagId = if (selectedTagId == tag.id) null else tag.id },
                            label = { Text(tag.name) }
                        )
                    }
                }
            }
        }

        item(key = "history_divider") { HorizontalDivider() }

        if (filteredLogs.isEmpty()) {
            item(key = "empty_history") {
                Text(
                    text = "No maintenance history matches your filters yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(filteredLogs, key = { it.log.id }) { entry ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = entry.task != null) {
                            entry.task?.id?.let(onTaskClick)
                        },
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
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.task?.title ?: "Deleted Task",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ScheduleCalculator.formatDate(entry.log.performedDate),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        entry.task?.let {
                            Text(
                                text = it.taskType.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (entry.log.notesMd.isNotBlank()) {
                            MarkdownText(markdown = entry.log.notesMd)
                        }

                        entry.log.customNextDueDate?.let { customDue ->
                            Text(
                                text = "1-time custom next due: ${ScheduleCalculator.formatDate(customDue)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (entry.log.triggeredFollowUp) {
                            Text(
                                text = "Triggered follow-up: ${entry.followUpTaskTitle ?: "Linked task"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        TagChipFlowRow(
                            tags = entry.taskTags,
                            onTagClick = { selectedTagId = it }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
