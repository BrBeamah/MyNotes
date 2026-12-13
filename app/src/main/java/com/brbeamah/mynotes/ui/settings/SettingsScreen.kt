package com.brbeamah.mynotes.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.brbeamah.mynotes.data.sync.DriveAuthManager
import com.brbeamah.mynotes.data.sync.DriveAuthResult
import com.brbeamah.mynotes.data.sync.SyncSettings
import com.brbeamah.mynotes.data.sync.SyncStatus
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SyncSettings,
    syncStatus: SyncStatus,
    driveAuthManager: DriveAuthManager,
    onBack: () -> Unit,
    onSetLocalOnly: (Boolean) -> Unit,
    onUpdateDriveFolder: (folderId: String?, folderName: String) -> Unit,
    onConnectedWithToken: (String) -> Unit,
    onSyncNow: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var folderNameDraft by remember(settings.driveFolderName) { mutableStateOf(settings.driveFolderName) }
    var folderIdDraft by remember(settings.driveFolderId) { mutableStateOf(settings.driveFolderId.orEmpty()) }
    var authFeedback by remember { mutableStateOf<String?>(null) }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            when (val res = driveAuthManager.extractTokenFromConsentResult(activityResult.data)) {
                is DriveAuthResult.Authorized -> {
                    authFeedback = "Google Drive connected!"
                    onConnectedWithToken(res.accessToken)
                }
                is DriveAuthResult.Error -> authFeedback = res.message
                is DriveAuthResult.NeedsConsent -> authFeedback = "Additional consent required."
            }
        } else {
            authFeedback = "Google Drive authorization canceled."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sync & Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode & Status Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Google Drive Live Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local-Only Offline Mode", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Use the app locally without Google Drive until you configure OAuth.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.localOnlyMode,
                            onCheckedChange = onSetLocalOnly
                        )
                    }

                    HorizontalDivider()

                    val statusText = when (syncStatus) {
                        is SyncStatus.LocalOnly -> "Local-only mode active (data saved on device)"
                        is SyncStatus.Idle -> "Ready to sync with Google Drive"
                        is SyncStatus.Syncing -> "Syncing with Google Drive..."
                        is SyncStatus.Synced -> {
                            val formatted = DateFormat.getDateTimeInstance().format(Date(syncStatus.timestampMillis))
                            "Last synced: $formatted"
                        }
                        is SyncStatus.Offline -> "Offline — edits queued for automatic upload"
                        is SyncStatus.NeedsAuth -> "Google Drive sign-in required"
                        is SyncStatus.Error -> "Sync error: ${syncStatus.message}"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (syncStatus is SyncStatus.Error) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )

                    authFeedback?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    when (val res = driveAuthManager.requestAccessToken()) {
                                        is DriveAuthResult.Authorized -> {
                                            authFeedback = "Google Drive connected!"
                                            onConnectedWithToken(res.accessToken)
                                        }
                                        is DriveAuthResult.NeedsConsent -> {
                                            consentLauncher.launch(
                                                IntentSenderRequest.Builder(res.pendingIntent.intentSender).build()
                                            )
                                        }
                                        is DriveAuthResult.Error -> {
                                            authFeedback = res.message
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CloudSync, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Connect Drive")
                        }

                        OutlinedButton(
                            onClick = onSyncNow,
                            enabled = !settings.localOnlyMode
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 4.dp))
                            Text("Sync Now")
                        }
                    }
                }
            }

            // Shared Folder Settings
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Shared Drive Folder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "The app looks for a folder named \"App_MyNotes\" (including Shared With Me folders), or you can paste an exact Google Drive Folder ID below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = folderNameDraft,
                        onValueChange = { folderNameDraft = it },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = folderIdDraft,
                        onValueChange = { folderIdDraft = it },
                        label = { Text("Optional Exact Folder ID") },
                        placeholder = { Text("Leave blank to auto-discover App_MyNotes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onUpdateDriveFolder(folderIdDraft.ifBlank { null }, folderNameDraft) }
                    ) {
                        Text("Save Folder Settings")
                    }
                }
            }

            // Starter Data Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Starter Examples", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "If your database is empty, load sample vehicles, rooms, oil change specs, water softener inspection, and notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onLoadSampleData) {
                        Text("Load Sample Data (If Empty)")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
