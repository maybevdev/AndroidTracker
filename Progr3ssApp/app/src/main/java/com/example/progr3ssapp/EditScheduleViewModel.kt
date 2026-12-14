package com.example.progr3ssapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.progr3ssapp.network.ScheduleRepository
import com.example.progr3ssapp.network.UserRepository
import com.example.progr3ssapp.network.models.UpdateScheduleRequest
import com.example.progr3ssapp.network.models.UserDto
import com.example.progr3ssapp.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class EditScheduleUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val habitName: String = "",
    val date: LocalDate = LocalDate.now(),
    val startTime: LocalTime = LocalTime.of(8, 0),
    val endTime: LocalTime = LocalTime.of(8, 30),
    val durationMinutes: String = "30",
    val status: String = STATUS_PLANNED,
    val notes: String = "",
    val users: List<UserDto> = emptyList(),          // everyone who can be a partner (not me)
    val selectedPartnerIds: Set<Long> = emptySet(),
    val originalPartnerIds: Set<Long> = emptySet(),
    val isSaving: Boolean = false,
    val error: String? = null,
    val isSaved: Boolean = false
)

class EditScheduleViewModel(application: Application) : AndroidViewModel(application) {

    private val scheduleRepository = ScheduleRepository()
    private val userRepository = UserRepository()
    private val myUserId = SessionManager.getInstance(application).userId

    private val _uiState = MutableStateFlow(EditScheduleUiState())
    val uiState: StateFlow<EditScheduleUiState> = _uiState.asStateFlow()

    private var loadedId: Long? = null

    // Fills the form with the schedule's current values (only once, so rotating
    // the phone doesn't throw away what you already changed)
    fun load(scheduleId: Long) {
        if (loadedId == scheduleId) return
        loadedId = scheduleId

        viewModelScope.launch {
            scheduleRepository.getSchedule(scheduleId)
                .onSuccess { schedule ->
                    val zone = ZoneId.systemDefault()
                    val start = schedule.startInstant()?.atZone(zone)
                    val end = schedule.endTime
                        ?.let { runCatching { Instant.parse(it) }.getOrNull() }
                        ?.atZone(zone)
                    val startTime = start?.toLocalTime()?.withSecond(0)?.withNano(0) ?: LocalTime.of(8, 0)
                    val duration = schedule.durationMinutes
                        ?: if (start != null && end != null) Duration.between(start, end).toMinutes().toInt() else 30
                    val partnerIds = schedule.participants.map { it.id }.toSet()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            habitName = schedule.habit?.name ?: "Habit",
                            date = start?.toLocalDate() ?: LocalDate.now(),
                            startTime = startTime,
                            endTime = startTime.plusMinutes(duration.toLong()),
                            durationMinutes = duration.toString(),
                            status = schedule.status ?: STATUS_PLANNED,
                            notes = schedule.notes.orEmpty(),
                            selectedPartnerIds = partnerIds,
                            originalPartnerIds = partnerIds
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isLoading = false, loadError = throwable.message ?: "Could not load the schedule")
                    }
                }

            // The partner list is a bonus: if it fails, the rest of the form still works
            userRepository.getUsers().onSuccess { users ->
                _uiState.update { state ->
                    state.copy(users = users.filter { it.id != null && it.id != myUserId })
                }
            }
        }
    }

    // Start, end and duration stay in sync:
    // new start keeps the duration (end moves), new end or duration changes the other one.

    fun onStartTimeSelected(time: LocalTime) {
        val duration = _uiState.value.durationMinutes.toIntOrNull()?.takeIf { it > 0 } ?: 30
        _uiState.update {
            it.copy(startTime = time, endTime = time.plusMinutes(duration.toLong()), error = null)
        }
    }

    fun onEndTimeSelected(time: LocalTime) {
        var minutes = Duration.between(_uiState.value.startTime, time).toMinutes()
        if (minutes <= 0) minutes += 24 * 60 // ends after midnight
        _uiState.update {
            it.copy(endTime = time, durationMinutes = minutes.toString(), error = null)
        }
    }

    fun onDurationChange(value: String) {
        if (value.length > 4 || !value.all { it.isDigit() }) return
        _uiState.update { state ->
            val minutes = value.toIntOrNull()?.takeIf { it > 0 }
            state.copy(
                durationMinutes = value,
                endTime = minutes?.let { state.startTime.plusMinutes(it.toLong()) } ?: state.endTime,
                error = null
            )
        }
    }

    fun onStatusSelected(status: String) {
        _uiState.update { it.copy(status = status, error = null) }
    }

    fun onPartnerToggled(userId: Long) {
        _uiState.update { state ->
            val selected = state.selectedPartnerIds
            state.copy(
                selectedPartnerIds = if (userId in selected) selected - userId else selected + userId,
                error = null
            )
        }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value, error = null) }
    }

    fun save() {
        val state = _uiState.value
        val scheduleId = loadedId ?: return
        if (state.isSaving || state.isLoading) return

        val duration = state.durationMinutes.toIntOrNull()
        if (duration == null || duration <= 0) return showError("Enter a duration in minutes")

        // The backend treats an empty partner list as "don't change", so it can't remove the last partner
        if (state.selectedPartnerIds.isEmpty() && state.originalPartnerIds.isNotEmpty()) {
            return showError("The backend can't remove every partner. Keep at least one, or delete the schedule and create it again.")
        }

        // Send times in UTC ("...Z"), like when creating schedules
        val start = state.startTime.atDate(state.date).atZone(ZoneId.systemDefault()).toInstant()
        val end = start.plusSeconds(duration * 60L)

        val request = UpdateScheduleRequest(
            status = state.status,
            notes = state.notes.trim(),
            startTime = start.toString(),
            endTime = end.toString(),
            durationMinutes = duration,
            participantIds = state.selectedPartnerIds.toList().takeIf { it.isNotEmpty() }
        )

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            scheduleRepository.updateSchedule(scheduleId, request)
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isSaving = false, error = throwable.message ?: "Could not save the schedule")
                    }
                }
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(error = message) }
    }
}
