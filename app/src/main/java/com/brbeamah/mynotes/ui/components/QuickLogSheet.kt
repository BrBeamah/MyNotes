package com.brbeamah.mynotes.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.brbeamah.mynotes.data.model.ScheduleCalculator
import com.brbeamah.mynotes.data.model.TaskType
import com.brbeamah.mynotes.data.model.TaskWithDetails
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogMaintenanceSheet(
    task: TaskWithDetails,
    allTasks: List<TaskWithDetails>,
    onDismiss: () -> Unit,
    onSaveLog: (
        performedDateMillis: Long,
        notesMd: String,
        customNextDueDateMillis: Long?,
        triggerFollowUp: Boolean,
        followUpTaskTitle: String?,
        existingFollowUpTaskId: String?,
        followUpDueDateMillis: Long?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var performedDate by remember { mutableStateOf(ScheduleCalculator.todayEpochMillis()) }
    var notesMd by remember { mutableStateOf("") }
    var useCustomNextDue by remember { mutableStateOf(false) }

    val defaultNextDue = remember(performedDate, task.task) {
        if (task.task.taskType == TaskType.AS_NEEDED) null
        else ScheduleCalculator.calculateNextDueDate(
            performedDateMillis = performedDate,
            intervalValue = task.task.intervalValue,
            intervalUnit = task.task.intervalUnit
        )
    }

    var customNextDueDate by remember(defaultNextDue) {
        mutableStateOf(defaultNextDue ?: ScheduleCalculator.localDateToEpochMillis(LocalDate.now().plusMonths(1)))
    }

    // Inspection-to-action follow-up state
    var triggerFollowUp by remember { mutableStateOf(false) }
    val candidateFollowUps = remember(allTasks, task.task.id) {
        allTasks.filter { it.task.id != task.task.id }
    }
    var selectedExistingFollowUpId by remember { mutableStateOf(task.task.defaultFollowUpTaskId) }
    var newFollowUpTitle by remember { mutableStateOf("") }
    var followUpDueDate by remember {
        mutableStateOf(ScheduleCalculator.localDateToEpochMillis(LocalDate.now().plusDays(3)))
    }
    var followUpDropdownExpanded by remember { mutableStateOf(false) }

    var showPerformedPicker by remember { mutableStateOf(false) }
    var showCustomNextPicker by remember { mutableStateOf(false) }
    var showFollowUpDuePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Log: ${task.task.title}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Date performed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Date Performed", style = MaterialTheme.typography.labelLarge)
                    Text(
                        ScheduleCalculator.formatDate(performedDate),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
                OutlinedButton(onClick = { showPerformedPicker = true }) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text("Change Date")
                }
            }

            // Event notes
            OutlinedTextField(
                value = notesMd,
                onValueChange = { notesMd = it },
                label = { Text("Maintenance Notes (optional)") },
                placeholder = { Text("e.g., Used Mobil 1 0W-20, replaced crush washer...") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()

            // Next Due Date section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Next Due Date", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val defaultLabel = if (defaultNextDue != null) {
                            "Default: ${ScheduleCalculator.formatDate(defaultNextDue)} (${task.intervalLabel})"
                        } else {
                            "As-needed task (no automatic next due date)"
                        }
                        Text(
                            text = defaultLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = useCustomNextDue,
                        onCheckedChange = { useCustomNextDue = it }
                    )
                }

                if (useCustomNextDue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1-Time Custom Due: ${ScheduleCalculator.formatDate(customNextDueDate)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        TextButton(onClick = { showCustomNextPicker = true }) {
                            Text("Pick Date")
                        }
                    }
                }
            }

            HorizontalDivider()

            // Inspection-to-Action follow-up trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (task.task.taskType == TaskType.INSPECTION) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Column {
                        Text(
                            text = "Needs Action / Trigger Follow-Up",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Schedule a linked task or create a new one",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = triggerFollowUp,
                    onCheckedChange = { triggerFollowUp = it }
                )
            }

            if (triggerFollowUp) {
                val selectedTaskTitle = candidateFollowUps
                    .firstOrNull { it.task.id == selectedExistingFollowUpId }
                    ?.task?.title ?: "Create New Follow-Up Task"

                ExposedDropdownMenuBox(
                    expanded = followUpDropdownExpanded,
                    onExpandedChange = { followUpDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedTaskTitle,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Follow-Up Task") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = followUpDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = followUpDropdownExpanded,
                        onDismissRequest = { followUpDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("+ Create New Follow-Up Task") },
                            onClick = {
                                selectedExistingFollowUpId = null
                                followUpDropdownExpanded = false
                            }
                        )
                        candidateFollowUps.forEach { candidate ->
                            DropdownMenuItem(
                                text = { Text(candidate.task.title) },
                                onClick = {
                                    selectedExistingFollowUpId = candidate.task.id
                                    followUpDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedExistingFollowUpId == null) {
                    OutlinedTextField(
                        value = newFollowUpTitle,
                        onValueChange = { newFollowUpTitle = it },
                        label = { Text("New Follow-Up Task Title") },
                        placeholder = { Text("e.g., Refill Water Softener Salt") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Follow-Up Due: ${ScheduleCalculator.formatDate(followUpDueDate)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = { showFollowUpDuePicker = true }) {
                        Text("Pick Date")
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            val canSubmitFollowUp = !triggerFollowUp ||
                selectedExistingFollowUpId != null ||
                newFollowUpTitle.isNotBlank()

            Button(
                onClick = {
                    onSaveLog(
                        performedDate,
                        notesMd,
                        if (useCustomNextDue) customNextDueDate else null,
                        triggerFollowUp,
                        if (triggerFollowUp && selectedExistingFollowUpId == null) newFollowUpTitle else null,
                        if (triggerFollowUp) selectedExistingFollowUpId else null,
                        if (triggerFollowUp) followUpDueDate else null
                    )
                },
                enabled = canSubmitFollowUp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("Save Maintenance Log")
            }
        }
    }

    if (showPerformedPicker) {
        MyNotesDatePickerDialog(
            initialDateMillis = performedDate,
            onDateSelected = { performedDate = it },
            onDismiss = { showPerformedPicker = false }
        )
    }
    if (showCustomNextPicker) {
        MyNotesDatePickerDialog(
            initialDateMillis = customNextDueDate,
            onDateSelected = { customNextDueDate = it },
            onDismiss = { showCustomNextPicker = false }
        )
    }
    if (showFollowUpDuePicker) {
        MyNotesDatePickerDialog(
            initialDateMillis = followUpDueDate,
            onDateSelected = { followUpDueDate = it },
            onDismiss = { showFollowUpDuePicker = false }
        )
    }
}
