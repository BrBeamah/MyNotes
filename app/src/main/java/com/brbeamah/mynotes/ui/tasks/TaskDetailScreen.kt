package com.brbeamah.mynotes.ui.tasks

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.brbeamah.mynotes.data.local.MaintenanceLogEntity
import com.brbeamah.mynotes.data.local.MediaAttachmentEntity
import com.brbeamah.mynotes.data.local.ReferenceSpecEntity
import com.brbeamah.mynotes.data.model.ScheduleCalculator
import com.brbeamah.mynotes.data.model.TaskWithDetails
import com.brbeamah.mynotes.data.sync.MediaStorageManager
import com.brbeamah.mynotes.ui.components.DueStatusBadge
import com.brbeamah.mynotes.ui.components.MarkdownFormattingToolbar
import com.brbeamah.mynotes.ui.components.MarkdownText
import com.brbeamah.mynotes.ui.components.PhotoAttachmentStrip
import com.brbeamah.mynotes.ui.components.TagChipFlowRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    task: TaskWithDetails,
    mediaStorage: MediaStorageManager,
    onBack: () -> Unit,
    onEditTask: () -> Unit,
    onDeleteTask: () -> Unit,
    onLogMaintenance: () -> Unit,
    onSaveSpec: (label: String, value: String) -> Unit,
    onDeleteSpec: (ReferenceSpecEntity) -> Unit,
    onUpdatePermanentNotes: (String) -> Unit,
    onAttachPhotoUri: (Uri) -> Unit,
    onDeleteMedia: (MediaAttachmentEntity) -> Unit,
    onDeleteLog: (MaintenanceLogEntity) -> Unit
) {
    var showAddSpecDialog by remember { mutableStateOf(false) }
    var editingNotes by remember { mutableStateOf(false) }
    var notesDraft by remember(task.task.permanentNotesMd) { mutableStateOf(task.task.permanentNotesMd) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachPhotoUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            pendingCameraUri?.let(onAttachPhotoUri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(task.task.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEditTask) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit task")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Overview Card
            item(key = "overview") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${task.task.taskType.displayName} • ${task.intervalLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (task.task.nextDueDate != null) {
                                DueStatusBadge(task.dueStatus, task.task.nextDueDate)
                            }
                        }

                        TagChipFlowRow(tags = task.tags)

                        Button(
                            onClick = onLogMaintenance,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Log Maintenance Event")
                        }
                    }
                }
            }

            // Structured Reference Specs Card
            item(key = "specs") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reference Specs (Parts, Wrenches, Sizes)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { showAddSpecDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Add")
                            }
                        }

                        if (task.specs.isEmpty()) {
                            Text(
                                text = "No specs yet. Add wrench sizes, part numbers, filter models, etc.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            task.specs.forEachIndexed { idx, spec ->
                                if (idx > 0) HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = spec.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = spec.value,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSpec(spec) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete spec", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Permanent Notes Card
            item(key = "permanent_notes") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Permanent Notes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (editingNotes) {
                                TextButton(
                                    onClick = {
                                        onUpdatePermanentNotes(notesDraft)
                                        editingNotes = false
                                    }
                                ) {
                                    Text("Save")
                                }
                            } else {
                                TextButton(onClick = { editingNotes = true }) {
                                    Text("Edit")
                                }
                            }
                        }

                        if (editingNotes) {
                            MarkdownFormattingToolbar(onInsertSnippet = { notesDraft += it })
                            OutlinedTextField(
                                value = notesDraft,
                                onValueChange = { notesDraft = it },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (task.task.permanentNotesMd.isBlank()) {
                            Text(
                                text = "Tap Edit to add permanent instructions, torque values, or tips.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            MarkdownText(markdown = task.task.permanentNotesMd)
                        }
                    }
                }
            }

            // Reference Photos Card
            item(key = "photos") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Reference Photos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        PhotoAttachmentStrip(
                            media = task.media,
                            mediaStorage = mediaStorage,
                            onPickFromGallery = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onTakePhoto = {
                                val (uri, _) = mediaStorage.createCameraOutputUri()
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            },
                            onDeleteMedia = onDeleteMedia
                        )
                    }
                }
            }

            // Task History Header
            item(key = "history_header") {
                Text(
                    text = "Maintenance History (${task.logs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (task.logs.isEmpty()) {
                item(key = "history_empty") {
                    Text(
                        text = "No maintenance events logged for this task yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(task.logs, key = { it.id }) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ScheduleCalculator.formatDate(log.performedDate),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(onClick = { onDeleteLog(log) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete log", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (log.notesMd.isNotBlank()) {
                                MarkdownText(markdown = log.notesMd)
                            }
                            log.customNextDueDate?.let { customDue ->
                                Text(
                                    text = "Custom next due override: ${ScheduleCalculator.formatDate(customDue)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (log.triggeredFollowUp) {
                                Text(
                                    text = "Triggered follow-up task",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (showAddSpecDialog) {
        var specLabel by remember { mutableStateOf("") }
        var specValue by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSpecDialog = false },
            title = { Text("Add Reference Spec") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = specLabel,
                        onValueChange = { specLabel = it },
                        label = { Text("Label") },
                        placeholder = { Text("e.g., Drain Plug Wrench, Part #") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = specValue,
                        onValueChange = { specValue = it },
                        label = { Text("Value") },
                        placeholder = { Text("e.g., 17mm, 15400-PLM-A02") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSpec(specLabel, specValue)
                        showAddSpecDialog = false
                    },
                    enabled = specLabel.isNotBlank() && specValue.isNotBlank()
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSpecDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Task?") },
            text = { Text("This will soft-delete \"${task.task.title}\" and sync the deletion to Google Drive.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteTask()
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
