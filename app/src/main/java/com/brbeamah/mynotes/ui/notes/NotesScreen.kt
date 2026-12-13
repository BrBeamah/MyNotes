package com.brbeamah.mynotes.ui.notes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.brbeamah.mynotes.data.local.MediaAttachmentEntity
import com.brbeamah.mynotes.data.local.NoteEntity
import com.brbeamah.mynotes.data.model.NoteWithDetails
import com.brbeamah.mynotes.data.model.TagGroupWithTags
import com.brbeamah.mynotes.data.sync.MediaStorageManager
import com.brbeamah.mynotes.ui.components.MarkdownFormattingToolbar
import com.brbeamah.mynotes.ui.components.MarkdownText
import com.brbeamah.mynotes.ui.components.PhotoAttachmentStrip
import com.brbeamah.mynotes.ui.components.TagChipFlowRow

@Composable
fun NotesScreen(
    notes: List<NoteWithDetails>,
    tagGroups: List<TagGroupWithTags>,
    onNoteClick: (String) -> Unit,
    onTogglePin: (NoteEntity) -> Unit
) {
    var selectedTagId by remember { mutableStateOf<String?>(null) }
    val allTags = remember(tagGroups) { tagGroups.flatMap { it.tags } }

    val filteredNotes = remember(notes, selectedTagId) {
        if (selectedTagId == null) notes
        else notes.filter { n -> n.tags.any { it.tag.id == selectedTagId } }
    }
    val pinned = remember(filteredNotes) { filteredNotes.filter { it.note.isPinned } }
    val others = remember(filteredNotes) { filteredNotes.filterNot { it.note.isPinned } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (allTags.isNotEmpty()) {
            item(key = "note_tag_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedTagId == null,
                        onClick = { selectedTagId = null },
                        label = { Text("All Notes") }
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

        if (filteredNotes.isEmpty()) {
            item(key = "empty_notes") {
                Text(
                    text = "No notes yet. Tap + to write a Markdown note.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            if (pinned.isNotEmpty()) {
                item(key = "pinned_header") {
                    Text(
                        text = "Pinned",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(pinned, key = { it.note.id }) { item ->
                    NoteCard(
                        item = item,
                        onClick = { onNoteClick(item.note.id) },
                        onTogglePin = { onTogglePin(item.note) }
                    )
                }
            }
            if (others.isNotEmpty()) {
                if (pinned.isNotEmpty()) {
                    item(key = "other_header") {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
                items(others, key = { it.note.id }) { item ->
                    NoteCard(
                        item = item,
                        onClick = { onNoteClick(item.note.id) },
                        onTogglePin = { onTogglePin(item.note) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun NoteCard(
    item: NoteWithDetails,
    onClick: () -> Unit,
    onTogglePin: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onTogglePin, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (item.note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (item.note.isPinned) "Unpin" else "Pin",
                        tint = if (item.note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (item.note.contentMd.isNotBlank()) {
                MarkdownText(markdown = item.note.contentMd, maxLines = 4)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagChipFlowRow(tags = item.tags, modifier = Modifier.weight(1f))
                if (item.media.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${item.media.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    existing: NoteWithDetails?,
    tagGroups: List<TagGroupWithTags>,
    mediaStorage: MediaStorageManager,
    onBack: () -> Unit,
    onSave: (title: String, contentMd: String, isPinned: Boolean, tagIds: Set<String>) -> Unit,
    onDelete: (() -> Unit)?,
    onAttachPhotoUri: ((Uri) -> Unit)?,
    onDeleteMedia: (MediaAttachmentEntity) -> Unit
) {
    var title by remember(existing?.note?.id) { mutableStateOf(existing?.note?.title ?: "") }
    var contentMd by remember(existing?.note?.id) { mutableStateOf(existing?.note?.contentMd ?: "") }
    var isPinned by remember(existing?.note?.id) { mutableStateOf(existing?.note?.isPinned ?: false) }
    var selectedTagIds by remember(existing?.note?.id) {
        mutableStateOf(existing?.tags?.map { it.tag.id }?.toSet() ?: emptySet())
    }
    var previewMode by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onAttachPhotoUri?.invoke(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) pendingCameraUri?.let { onAttachPhotoUri?.invoke(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "New Note" else "Edit Note") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin note",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { previewMode = !previewMode }) {
                        Icon(
                            imageVector = if (previewMode) Icons.Outlined.Edit else Icons.Default.Visibility,
                            contentDescription = if (previewMode) "Edit" else "Preview Markdown"
                        )
                    }
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete note")
                        }
                    }
                    IconButton(
                        onClick = { onSave(title, contentMd, isPinned, selectedTagIds) }
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Save note")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Note Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!previewMode) {
                MarkdownFormattingToolbar(onInsertSnippet = { contentMd += it })
                OutlinedTextField(
                    value = contentMd,
                    onValueChange = { contentMd = it },
                    label = { Text("Markdown Content") },
                    minLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Markdown Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        MarkdownText(markdown = contentMd.ifBlank { "_Nothing written yet_" })
                    }
                }
            }

            if (existing != null && onAttachPhotoUri != null) {
                HorizontalDivider()
                Text("Photos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                PhotoAttachmentStrip(
                    media = existing.media,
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
            } else {
                Text(
                    text = "Tip: Save the note first to attach camera or gallery photos.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (tagGroups.isNotEmpty()) {
                HorizontalDivider()
                Text("Tags", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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

            Spacer(Modifier.height(32.dp))
        }
    }
}
