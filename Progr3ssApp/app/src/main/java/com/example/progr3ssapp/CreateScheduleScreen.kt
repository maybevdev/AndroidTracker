package com.example.progr3ssapp

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.progr3ssapp.network.RepeatOption
import com.example.progr3ssapp.network.models.HabitDto
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

@Composable
fun CreateScheduleScreen(
    onScheduleCreated: () -> Unit,
    onCancel: () -> Unit,
    onNewHabit: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CreateScheduleViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Reload habits every time the screen opens (e.g. after creating one in Add Habit)
    LaunchedEffect(Unit) { viewModel.loadHabits() }

    LaunchedEffect(uiState.createdCount) {
        val count = uiState.createdCount ?: return@LaunchedEffect
        val message = if (count == 1) "Schedule created!" else "$count schedules created!"
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        onScheduleCreated()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            "New schedule",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))

        // 1. Habit
        SectionTitle("Habit")
        when {
            !uiState.habitsLoaded -> {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            }
            uiState.habits.isEmpty() -> {
                Text(
                    "You don't have any habits yet. Create one first.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                HabitPicker(
                    habits = uiState.habits,
                    selectedId = uiState.selectedHabitId,
                    onSelect = viewModel::onHabitSelected,
                    enabled = !uiState.isSaving
                )
            }
        }
        TextButton(onClick = onNewHabit, enabled = !uiState.isSaving) {
            Text("+ New habit")
        }
        Spacer(Modifier.height(16.dp))

        // 2. Repeat
        SectionTitle("Repeat")
        RepeatPicker(
            selected = uiState.repeat,
            onSelect = viewModel::onRepeatSelected,
            enabled = !uiState.isSaving
        )
        if (uiState.repeat != RepeatOption.ONCE) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Creates a schedule for each matching day in the next 30 days.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(24.dp))

        // 3. When: date (only for "Once") and start time
        SectionTitle("When")
        if (uiState.repeat == RepeatOption.ONCE) {
            PickerField(
                label = "Date",
                value = uiState.date.format(dateFormatter),
                onClick = { showDatePicker(context, uiState.date, viewModel::onDateSelected) },
                enabled = !uiState.isSaving
            )
            Spacer(Modifier.height(12.dp))
        }
        PickerField(
            label = "Start time",
            value = uiState.startTime.format(timeFormatter),
            onClick = { showTimePicker(context, uiState.startTime, viewModel::onTimeSelected) },
            enabled = !uiState.isSaving
        )
        Spacer(Modifier.height(12.dp))

        // 4. Duration
        OutlinedTextField(
            value = uiState.durationMinutes,
            onValueChange = viewModel::onDurationChange,
            label = { Text("Duration (minutes)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = !uiState.isSaving,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        // 5. Notes
        OutlinedTextField(
            value = uiState.notes,
            onValueChange = viewModel::onNotesChange,
            label = { Text("Notes (optional)") },
            placeholder = { Text("e.g. Morning run at the park") },
            enabled = !uiState.isSaving,
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        // Errors (e.g. "Choose a habit") show here, above the buttons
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
                enabled = !uiState.isSaving,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = viewModel::save,
                enabled = !uiState.isSaving,
                modifier = Modifier.weight(1f)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Create")
                }
            }
        }
    }
}

// The helpers below are "internal" so Edit Schedule can reuse them
@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
}

// One tile per habit: category emoji, name and goal
@Composable
private fun HabitPicker(
    habits: List<HabitDto>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        habits.forEach { habit ->
            SelectableTile(
                selected = habit.id == selectedId,
                onClick = { onSelect(habit.id) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(categoryEmoji(habit.category?.name), fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(habit.name, style = MaterialTheme.typography.bodyLarge)
                        habit.goal?.takeIf { it.isNotBlank() }?.let { goal ->
                            Text(
                                goal,
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalContentColor.current.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Once / Daily / Weekdays / Weekends, two per row
@Composable
private fun RepeatPicker(
    selected: RepeatOption,
    onSelect: (RepeatOption) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RepeatOption.entries.chunked(2).forEach { rowOptions ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowOptions.forEach { option ->
                    SelectableTile(
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(option.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

// A tappable tile that turns light blue when selected (same look as the category tiles)
@Composable
internal fun SelectableTile(
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.secondary) else null,
        modifier = modifier
    ) {
        Box(Modifier.padding(12.dp)) {
            content()
        }
    }
}

// Looks like a text field, but opens a date/time dialog when tapped
@Composable
internal fun PickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    enabled: Boolean
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

// Android's built-in calendar dialog. Past days can't be picked.
internal fun showDatePicker(context: Context, current: LocalDate, onPicked: (LocalDate) -> Unit) {
    val dialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            onPicked(LocalDate.of(year, month + 1, dayOfMonth)) // month is 0-based here
        },
        current.year,
        current.monthValue - 1,
        current.dayOfMonth
    )
    dialog.datePicker.minDate = System.currentTimeMillis() - 1000
    dialog.show()
}

// Android's built-in clock dialog, in 12h or 24h depending on the phone's setting
internal fun showTimePicker(context: Context, current: LocalTime, onPicked: (LocalTime) -> Unit) {
    TimePickerDialog(
        context,
        { _, hourOfDay, minute -> onPicked(LocalTime.of(hourOfDay, minute)) },
        current.hour,
        current.minute,
        DateFormat.is24HourFormat(context)
    ).show()
}
