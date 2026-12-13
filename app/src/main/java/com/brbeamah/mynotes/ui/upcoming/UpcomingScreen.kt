package com.brbeamah.mynotes.ui.upcoming

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.brbeamah.mynotes.data.model.DueStatus
import com.brbeamah.mynotes.data.model.ScheduleCalculator
import com.brbeamah.mynotes.data.model.TaskWithDetails
import com.brbeamah.mynotes.ui.components.DueStatusBadge
import com.brbeamah.mynotes.ui.components.TagChipFlowRow
import com.brbeamah.mynotes.ui.theme.LocalStatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpcomingScreen(
    tasks: List<TaskWithDetails>,
    isSyncing: Boolean,
    onRefresh: () -> Unit,
    onTaskClick: (String) -> Unit,
    onQuickLogClick: (TaskWithDetails) -> Unit,
    onTagClick: (String) -> Unit,
    onCreateTaskClick: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    val scheduledTasks = remember(tasks) {
        tasks.filter { it.task.nextDueDate != null }
            .sortedBy { it.task.nextDueDate }
    }

    val overdue = remember(scheduledTasks) {
        scheduledTasks.filter { (ScheduleCalculator.daysUntilDue(it.task.nextDueDate) ?: 0L) < 0L }
    }
    val thisWeek = remember(scheduledTasks) {
        scheduledTasks.filter {
            val d = ScheduleCalculator.daysUntilDue(it.task.nextDueDate) ?: return@filter false
            d in 0L..7L
        }
    }
    val thisMonth = remember(scheduledTasks) {
        scheduledTasks.filter {
            val d = ScheduleCalculator.daysUntilDue(it.task.nextDueDate) ?: return@filter false
            d in 8L..30L
        }
    }
    val later = remember(scheduledTasks) {
        scheduledTasks.filter {
            val d = ScheduleCalculator.daysUntilDue(it.task.nextDueDate) ?: return@filter false
            d > 30L
        }
    }

    PullToRefreshBox(
        isRefreshing = isSyncing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        if (tasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "Welcome to MyNotes",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Track home & vehicle maintenance, inspections, permanent reference specs, and Markdown notes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = onCreateTaskClick) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text("Add Your First Task")
                    }
                    OutlinedButton(onClick = onLoadSampleData) {
                        Text("Load Starter Examples")
                    }
                }
            }
        } else if (scheduledTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircleOutline,
                        contentDescription = null,
                        tint = LocalStatusColors.current.onTrack,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "All caught up!",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "No scheduled tasks have an upcoming due date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (overdue.isNotEmpty()) {
                    item(key = "header_overdue") {
                        SectionHeader("Overdue (${overdue.size})", isAlert = true)
                    }
                    items(overdue, key = { it.task.id }) { item ->
                        UpcomingTaskCard(
                            item = item,
                            onClick = { onTaskClick(item.task.id) },
                            onQuickLog = { onQuickLogClick(item) },
                            onTagClick = onTagClick
                        )
                    }
                }
                if (thisWeek.isNotEmpty()) {
                    item(key = "header_week") {
                        SectionHeader("Due This Week (${thisWeek.size})")
                    }
                    items(thisWeek, key = { it.task.id }) { item ->
                        UpcomingTaskCard(
                            item = item,
                            onClick = { onTaskClick(item.task.id) },
                            onQuickLog = { onQuickLogClick(item) },
                            onTagClick = onTagClick
                        )
                    }
                }
                if (thisMonth.isNotEmpty()) {
                    item(key = "header_month") {
                        SectionHeader("Due This Month (${thisMonth.size})")
                    }
                    items(thisMonth, key = { it.task.id }) { item ->
                        UpcomingTaskCard(
                            item = item,
                            onClick = { onTaskClick(item.task.id) },
                            onQuickLog = { onQuickLogClick(item) },
                            onTagClick = onTagClick
                        )
                    }
                }
                if (later.isNotEmpty()) {
                    item(key = "header_later") {
                        SectionHeader("Later (${later.size})")
                    }
                    items(later, key = { it.task.id }) { item ->
                        UpcomingTaskCard(
                            item = item,
                            onClick = { onTaskClick(item.task.id) },
                            onQuickLog = { onQuickLogClick(item) },
                            onTagClick = onTagClick
                        )
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, isAlert: Boolean = false) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = if (isAlert) LocalStatusColors.current.overdue else MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun UpcomingTaskCard(
    item: TaskWithDetails,
    onClick: () -> Unit,
    onQuickLog: () -> Unit,
    onTagClick: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (item.dueStatus == DueStatus.OVERDUE) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                Spacer(Modifier.padding(horizontal = 4.dp))
                DueStatusBadge(
                    dueStatus = item.dueStatus,
                    nextDueDateMillis = item.task.nextDueDate
                )
            }

            if (item.tags.isNotEmpty()) {
                TagChipFlowRow(tags = item.tags, onTagClick = onTagClick)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val lastText = item.lastPerformedDate?.let {
                    "Last done ${ScheduleCalculator.formatDate(it)}"
                } ?: "Never logged"
                Text(
                    text = lastText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onQuickLog,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Log Done", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
