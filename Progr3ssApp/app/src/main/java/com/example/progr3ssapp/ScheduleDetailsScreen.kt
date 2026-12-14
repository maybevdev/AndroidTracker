package com.example.progr3ssapp

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.progr3ssapp.network.models.ProgressDto
import com.example.progr3ssapp.network.models.ScheduleDto
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val detailsDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
private val detailsTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val activityDateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

@Composable
fun ScheduleDetailsScreen(
    scheduleId: Long,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleDetailsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(scheduleId) { viewModel.load(scheduleId) }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            Toast.makeText(context, "Schedule deleted", Toast.LENGTH_SHORT).show()
            onDeleted()
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.messageShown()
        }
    }

    // Errors while the schedule is on screen (saving notes, deleting) show as a toast
    LaunchedEffect(uiState.error) {
        val message = uiState.error
        if (message != null && uiState.schedule != null) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val schedule = uiState.schedule
    // Only the owner can edit or delete. Partners added to someone else's schedule only see it.
    val isOwner = schedule?.isParticipantOnly != true

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        // Top bar: back on the left, options menu (⋮) on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("← Back") }
            Spacer(Modifier.weight(1f))
            if (schedule != null && isOwner) {
                Box {
                    TextButton(onClick = { menuOpen = true }, enabled = !uiState.isDeleting) {
                        Text("⋮", fontSize = 22.sp)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit schedule") },
                            onClick = {
                                menuOpen = false
                                onEdit(schedule.id)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete schedule", color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuOpen = false
                                showDeleteDialog = true
                            }
                        )
                    }
                }
            }
        }

        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            schedule == null -> {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        uiState.error ?: "Schedule not found",
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = viewModel::retry) { Text("Try again") }
                }
            }
            else -> {
                ScheduleDetailsContent(
                    schedule = schedule,
                    uiState = uiState,
                    isOwner = isOwner,
                    onStartEditingNotes = viewModel::startEditingNotes,
                    onNotesDraftChange = viewModel::onNotesDraftChange,
                    onCancelEditingNotes = viewModel::cancelEditingNotes,
                    onSaveNotes = viewModel::saveNotes,
                    onLogProgress = viewModel::openLogProgress,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (uiState.isLogProgressOpen) {
        LogProgressDialog(
            uiState = uiState,
            onMinutesChange = viewModel::onProgressMinutesChange,
            onNotesChange = viewModel::onProgressNotesChange,
            onCompletedChange = viewModel::onProgressCompletedChange,
            onSave = viewModel::saveProgress,
            onDismiss = viewModel::closeLogProgress
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete this schedule?") },
            text = { Text("Are you sure? This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ScheduleDetailsContent(
    schedule: ScheduleDto,
    uiState: ScheduleDetailsUiState,
    isOwner: Boolean,
    onStartEditingNotes: () -> Unit,
    onNotesDraftChange: (String) -> Unit,
    onCancelEditingNotes: () -> Unit,
    onSaveNotes: () -> Unit,
    onLogProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val habit = schedule.habit

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        // Header: category icon, habit name, category
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHighest,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(categoryEmoji(habit?.category?.name), fontSize = 28.sp)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    habit?.name ?: "Habit",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.primary
                )
                habit?.category?.name?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        // When
        InfoCard {
            InfoRow("Date", scheduleDate(schedule))
            InfoRow("Time", scheduleTimeRange(schedule))
            schedule.durationMinutes?.let { InfoRow("Duration", "$it min") }
            InfoRow("Repeats", if (schedule.type == "recurring") "Yes" else "Once")
            InfoRow("Status", schedule.status ?: STATUS_PLANNED)
        }
        Spacer(Modifier.height(24.dp))

        // Progress bar
        DetailsSectionTitle("Progress")
        val fraction = schedule.progressFraction()
        LinearProgressIndicator(
            progress = { fraction },
            color = colors.secondary,
            trackColor = colors.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            progressText(schedule, fraction),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        if (isOwner) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = onLogProgress, modifier = Modifier.fillMaxWidth()) {
                Text("Log progress")
            }
        }
        Spacer(Modifier.height(24.dp))

        // About the habit: description and goal
        val description = habit?.description?.takeIf { it.isNotBlank() }
        val goal = habit?.goal?.takeIf { it.isNotBlank() }
        if (description != null || goal != null) {
            DetailsSectionTitle("About this habit")
            description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            goal?.let {
                Spacer(Modifier.height(4.dp))
                Text("Goal: $it", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Spacer(Modifier.height(24.dp))
        }

        // Notes, with an edit mode
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Notes", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            if (isOwner && !uiState.isEditingNotes) {
                TextButton(onClick = onStartEditingNotes) { Text("Edit") }
            }
        }
        if (uiState.isEditingNotes) {
            OutlinedTextField(
                value = uiState.notesDraft,
                onValueChange = onNotesDraftChange,
                placeholder = { Text("Write something about this schedule") },
                enabled = !uiState.isSavingNotes,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancelEditingNotes,
                    enabled = !uiState.isSavingNotes,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onSaveNotes,
                    enabled = !uiState.isSavingNotes,
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isSavingNotes) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colors.onPrimary
                        )
                    } else {
                        Text("Save")
                    }
                }
            }
        } else {
            Text(
                schedule.notes?.takeIf { it.isNotBlank() } ?: "No notes yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (schedule.notes.isNullOrBlank()) colors.onSurfaceVariant else colors.onSurface
            )
        }
        Spacer(Modifier.height(24.dp))

        // Partners, if anyone joined this schedule
        if (schedule.participants.isNotEmpty()) {
            DetailsSectionTitle("Partners")
            schedule.participants.forEach { partner ->
                Text(
                    "• ${partner.name ?: partner.email ?: "Partner"}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        // Recent activity: the progress history, newest first
        DetailsSectionTitle("Recent activity")
        val entries = schedule.progress.sortedByDescending { it.date }
        if (entries.isEmpty()) {
            Text(
                "No activity yet. Logged progress will show up here.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        } else {
            entries.forEach { ActivityRow(it) }
        }
        Spacer(Modifier.height(32.dp))
    }
}

// "Log progress" popup: minutes spent, notes, and "Mark as completed"
@Composable
private fun LogProgressDialog(
    uiState: ScheduleDetailsUiState,
    onMinutesChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val saving = uiState.isSavingProgress
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log progress") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = uiState.progressMinutes,
                    onValueChange = onMinutesChange,
                    label = { Text("Minutes spent") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !saving,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.progressNotes,
                    onValueChange = onNotesChange,
                    label = { Text("Notes (optional)") },
                    placeholder = { Text("How did it go?") },
                    enabled = !saving,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Mark as completed",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = uiState.progressCompleted,
                        onCheckedChange = onCompletedChange,
                        enabled = !saving
                    )
                }
                uiState.progressError?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !saving) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") }
        }
    )
}

@Composable
private fun DetailsSectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

// One progress entry: date, minutes, notes, and a check if it was completed
@Composable
private fun ActivityRow(entry: ProgressDto) {
    val colors = MaterialTheme.colorScheme
    val completed = entry.isCompleted == true
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(
            if (completed) "✓" else "•",
            color = if (completed) colors.secondary else colors.onSurfaceVariant,
            modifier = Modifier.width(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            val headline = listOfNotNull(
                parseInstant(entry.date)?.atZone(ZoneId.systemDefault())?.toLocalDate()
                    ?.format(activityDateFormatter),
                entry.loggedTime?.let { "$it min" },
                if (completed) "Completed" else null
            ).joinToString(" · ")
            Text(headline.ifEmpty { "Progress" }, style = MaterialTheme.typography.bodyMedium)
            entry.notes?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

private fun parseInstant(text: String?): Instant? =
    text?.let { runCatching { Instant.parse(it) }.getOrNull() }

// e.g. "Mon, Dec 14, 2026"
private fun scheduleDate(schedule: ScheduleDto): String =
    schedule.startInstant()?.atZone(ZoneId.systemDefault())?.toLocalDate()
        ?.format(detailsDateFormatter) ?: "-"

// e.g. "08:00 – 08:30"
private fun scheduleTimeRange(schedule: ScheduleDto): String {
    val start = schedule.localStartTime()?.format(detailsTimeFormatter) ?: return "-"
    val end = parseInstant(schedule.endTime)?.atZone(ZoneId.systemDefault())?.toLocalTime()
        ?.format(detailsTimeFormatter)
    return if (end != null) "$start – $end" else start
}

// e.g. "Completed", "20 of 30 min logged (67%)"
private fun progressText(schedule: ScheduleDto, fraction: Float): String {
    if (fraction >= 1f && schedule.status == STATUS_COMPLETED) return "Completed"
    val logged = schedule.loggedMinutes()
    val planned = schedule.durationMinutes
    return if (planned != null && planned > 0) {
        "$logged of $planned min logged (${(fraction * 100).toInt()}%)"
    } else {
        "$logged min logged"
    }
}
