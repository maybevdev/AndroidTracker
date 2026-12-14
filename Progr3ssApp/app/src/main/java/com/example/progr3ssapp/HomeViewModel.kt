package com.example.progr3ssapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.progr3ssapp.network.ScheduleRepository
import com.example.progr3ssapp.network.models.ScheduleDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

// The status values the backend uses
const val STATUS_PLANNED = "Planned"
const val STATUS_COMPLETED = "Completed"
const val STATUS_SKIPPED = "Skipped"

data class HomeUiState(
    val today: LocalDate = LocalDate.now(),
    val schedules: List<ScheduleDto> = emptyList(),  // sorted by start time
    val hasLoaded: Boolean = false,
    val error: String? = null,
    val updatingIds: Set<Long> = emptySet()          // schedules whose status is being saved
)

class HomeViewModel : ViewModel() {

    private val repository = ScheduleRepository()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Called every time Home opens, so a schedule you just created shows up
    fun load() {
        val today = LocalDate.now()
        _uiState.update { it.copy(today = today, error = null) }
        viewModelScope.launch {
            repository.getSchedulesForDay(today)
                .onSuccess { schedules ->
                    _uiState.update {
                        it.copy(
                            schedules = schedules.sortedBy { schedule -> schedule.startInstant() },
                            hasLoaded = true
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            hasLoaded = true,
                            error = throwable.message ?: "Could not load your schedules"
                        )
                    }
                }
        }
    }

    // Tapping the circle: Planned/Skipped -> Completed, Completed -> Planned
    fun toggleCompleted(schedule: ScheduleDto) {
        if (schedule.id in _uiState.value.updatingIds) return
        val newStatus = if (schedule.status == STATUS_COMPLETED) STATUS_PLANNED else STATUS_COMPLETED

        _uiState.update { it.copy(updatingIds = it.updatingIds + schedule.id, error = null) }
        viewModelScope.launch {
            repository.updateStatus(schedule.id, newStatus)
                .onSuccess { updated ->
                    _uiState.update { state ->
                        state.copy(
                            schedules = state.schedules.map {
                                if (it.id == schedule.id) it.copy(status = updated.status ?: newStatus) else it
                            },
                            updatingIds = state.updatingIds - schedule.id
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            updatingIds = it.updatingIds - schedule.id,
                            error = throwable.message ?: "Could not update the schedule"
                        )
                    }
                }
        }
    }
}

// "2026-12-10T06:00:00.000Z" -> Instant (null if missing or malformed)
fun ScheduleDto.startInstant(): Instant? =
    startTime?.let { runCatching { Instant.parse(it) }.getOrNull() }

// The start time in the phone's time zone, e.g. 08:00
fun ScheduleDto.localStartTime(): LocalTime? =
    startInstant()?.atZone(ZoneId.systemDefault())?.toLocalTime()
