package com.example.progr3ssapp

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.progr3ssapp.network.models.ScheduleDto
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val homeDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d")
private val homeTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

// The sections of the day, like in the design: Morning, Afternoon, Night
private enum class PartOfDay(val label: String, val emoji: String) {
    MORNING("Morning", "☀️"),
    AFTERNOON("Afternoon", "🌤️"),
    NIGHT("Night", "🌙")
}

private fun partOfDay(time: LocalTime?): PartOfDay = when {
    time == null || time.hour < 12 -> PartOfDay.MORNING
    time.hour < 18 -> PartOfDay.AFTERNOON
    else -> PartOfDay.NIGHT
}

@Composable
fun HomeScreen(
    onCreateSchedule: () -> Unit,
    onOpenSchedule: (Long) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Reload every time Home opens (e.g. after creating a schedule)
    LaunchedEffect(Unit) { viewModel.load() }

    // Errors while the list is visible (e.g. a status change failed) show as a toast
    LaunchedEffect(uiState.error) {
        val message = uiState.error
        if (message != null && uiState.schedules.isNotEmpty()) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !uiState.hasLoaded -> {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }
            uiState.error != null && uiState.schedules.isEmpty() -> {
                ErrorState(
                    message = uiState.error ?: "",
                    onRetry = viewModel::load,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            else -> {
                ScheduleList(
                    uiState = uiState,
                    onToggleCompleted = viewModel::toggleCompleted,
                    onOpenSchedule = onOpenSchedule
                )
            }
        }

        // "+" button in the bottom-right corner opens Create Schedule
        FloatingActionButton(
            onClick = onCreateSchedule,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
        ) {
            Text("+", fontSize = 28.sp)
        }
    }
}

@Composable
private fun ScheduleList(
    uiState: HomeUiState,
    onToggleCompleted: (ScheduleDto) -> Unit,
    onOpenSchedule: (Long) -> Unit
) {
    // The list is already sorted by time, so each section stays in time order
    val sections = uiState.schedules.groupBy { partOfDay(it.localStartTime()) }

    LazyColumn(
        // Extra space at the bottom so the "+" button never covers the last card
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column {
                Text("Today's plan", style = MaterialTheme.typography.headlineMedium)
                Text(
                    uiState.today.format(homeDateFormatter),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        if (uiState.schedules.isEmpty()) {
            item { EmptyState() }
        }

        PartOfDay.entries.forEach { part ->
            val partSchedules = sections[part].orEmpty()
            if (partSchedules.isNotEmpty()) {
                item(key = "header-${part.name}") {
                    Text(
                        "${part.emoji}  ${part.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(partSchedules, key = { it.id }) { schedule ->
                    ScheduleCard(
                        schedule = schedule,
                        isUpdating = schedule.id in uiState.updatingIds,
                        onToggleCompleted = { onToggleCompleted(schedule) },
                        onClick = { onOpenSchedule(schedule.id) }
                    )
                }
            }
        }
    }
}

// One schedule: category icon, habit name, time and the status circle.
// Tapping the card opens its details; tapping the circle marks it done.
@Composable
private fun ScheduleCard(
    schedule: ScheduleDto,
    isUpdating: Boolean,
    onToggleCompleted: () -> Unit,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val completed = schedule.status == STATUS_COMPLETED
    // Someone else's schedule you were added to: only the owner can change it
    val partnerOnly = schedule.isParticipantOnly == true

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceContainerHighest,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(categoryEmoji(schedule.habit?.category?.name), fontSize = 22.sp)
                }
            }
            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    schedule.habit?.name ?: "Habit",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    scheduleSubtitle(schedule),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))

            StatusCircle(
                completed = completed,
                isUpdating = isUpdating,
                enabled = !isUpdating && !partnerOnly,
                onClick = onToggleCompleted
            )
        }
    }
}

// e.g. "08:00 · 30 min", "18:30 · 45 min · Skipped"
private fun scheduleSubtitle(schedule: ScheduleDto): String {
    val parts = mutableListOf<String>()
    schedule.localStartTime()?.let { parts += it.format(homeTimeFormatter) }
    schedule.durationMinutes?.let { parts += "$it min" }
    if (schedule.status == STATUS_SKIPPED) parts += "Skipped"
    if (schedule.isParticipantOnly == true) parts += "Partner"
    return parts.joinToString(" · ")
}

// Filled blue circle with a check when completed, empty outlined circle otherwise
@Composable
private fun StatusCircle(
    completed: Boolean,
    isUpdating: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (completed) colors.secondary else Color.Transparent,
        contentColor = if (completed) colors.onSecondary else colors.onSurfaceVariant,
        border = if (completed) null else BorderStroke(2.dp, colors.outline),
        modifier = Modifier.size(32.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                isUpdating -> CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                completed -> Text("✓", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🌱", fontSize = 40.sp)
        Spacer(Modifier.height(8.dp))
        Text("Nothing planned for today", style = MaterialTheme.typography.titleMedium)
        Text(
            "Tap + to create a schedule.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onRetry) { Text("Try again") }
    }
}
