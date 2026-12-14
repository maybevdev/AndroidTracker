package com.example.progr3ssapp

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.progr3ssapp.network.models.UserDto
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val editDateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
private val editTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

private val statusOptions = listOf(STATUS_PLANNED, STATUS_COMPLETED, STATUS_SKIPPED)

@Composable
fun EditScheduleScreen(
    scheduleId: Long,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditScheduleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(scheduleId) { viewModel.load(scheduleId) }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            Toast.makeText(context, "Schedule updated", Toast.LENGTH_SHORT).show()
            onSaved()
        }
    }

    when {
        uiState.isLoading -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        uiState.loadError != null -> {
            Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(uiState.loadError ?: "", color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onCancel) { Text("Back") }
            }
            return
        }
    }

    val enabled = !uiState.isSaving

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            "Edit schedule",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            uiState.habitName,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        // 1. When: start, end and duration (kept in sync by the ViewModel)
        SectionTitle("When")
        Text(
            "Date: ${uiState.date.format(editDateFormatter)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(1f)) {
                PickerField(
                    label = "Start time",
                    value = uiState.startTime.format(editTimeFormatter),
                    onClick = { showTimePicker(context, uiState.startTime, viewModel::onStartTimeSelected) },
                    enabled = enabled
                )
            }
            Box(Modifier.weight(1f)) {
                PickerField(
                    label = "End time",
                    value = uiState.endTime.format(editTimeFormatter),
                    onClick = { showTimePicker(context, uiState.endTime, viewModel::onEndTimeSelected) },
                    enabled = enabled
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = uiState.durationMinutes,
            onValueChange = viewModel::onDurationChange,
            label = { Text("Duration (minutes)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = enabled,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        // 2. Status
        SectionTitle("Status")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            statusOptions.forEach { status ->
                SelectableTile(
                    selected = uiState.status == status,
                    onClick = { viewModel.onStatusSelected(status) },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(status, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Spacer(Modifier.height(24.dp))

        // 3. Partners
        SectionTitle("Partners")
        if (uiState.users.isEmpty()) {
            Text(
                "No other users yet. Register a second account to add a partner.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            uiState.users.forEach { user ->
                PartnerRow(
                    user = user,
                    checked = user.id?.let { it in uiState.selectedPartnerIds } == true,
                    onToggle = { user.id?.let(viewModel::onPartnerToggled) },
                    enabled = enabled
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        // 4. Notes
        SectionTitle("Notes")
        OutlinedTextField(
            value = uiState.notes,
            onValueChange = viewModel::onNotesChange,
            placeholder = { Text("Write something about this schedule") },
            enabled = enabled,
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        uiState.error?.let { message ->
            Spacer(Modifier.height(16.dp))
            Text(message, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = enabled,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = viewModel::save,
                enabled = enabled,
                modifier = Modifier.weight(1f)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Save")
                }
            }
        }
    }
}

// One user with a checkbox; tapping anywhere on the row toggles it
@Composable
private fun PartnerRow(
    user: UserDto,
    checked: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
        Column {
            Text(
                user.profile?.username ?: user.email ?: "User ${user.id}",
                style = MaterialTheme.typography.bodyLarge
            )
            user.email?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
