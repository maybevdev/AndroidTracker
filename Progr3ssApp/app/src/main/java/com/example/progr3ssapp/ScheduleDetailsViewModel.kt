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

data class ScheduleDetailsUiState(
    val schedule: ScheduleDto? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val isEditingNotes: Boolean = false,
    val notesDraft: String = "",
    val isSavingNotes: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val message: String? = null          // short feedback, e.g. "Notes saved"
)

class ScheduleDetailsViewModel : ViewModel() {

    private val repository = ScheduleRepository()

    private val _uiState = MutableStateFlow(ScheduleDetailsUiState())
    val uiState: StateFlow<ScheduleDetailsUiState> = _uiState.asStateFlow()

    private var scheduleId: Long? = null

    fun load(id: Long) {
        scheduleId = id
        // Only show the big spinner the first time; later reloads keep the old data visible
        _uiState.update { it.copy(isLoading = it.schedule == null, error = null) }
        viewModelScope.launch {
            repository.getSchedule(id)
                .onSuccess { schedule ->
                    _uiState.update { it.copy(schedule = schedule, isLoading = false) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Could not load the schedule"
                        )
                    }
                }
        }
    }

    fun retry() {
        scheduleId?.let { load(it) }
    }

    // --- Edit notes: Edit -> change the text -> Save (or Cancel) ---

    fun startEditingNotes() {
        _uiState.update {
            it.copy(isEditingNotes = true, notesDraft = it.schedule?.notes.orEmpty(), error = null)
        }
    }

    fun onNotesDraftChange(value: String) {
        _uiState.update { it.copy(notesDraft = value) }
    }

    fun cancelEditingNotes() {
        _uiState.update { it.copy(isEditingNotes = false, notesDraft = "") }
    }

    fun saveNotes() {
        val state = _uiState.value
        val schedule = state.schedule ?: return
        if (state.isSavingNotes) return

        _uiState.update { it.copy(isSavingNotes = true, error = null) }
        viewModelScope.launch {
            repository.updateNotes(schedule.id, state.notesDraft.trim())
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            schedule = it.schedule?.copy(notes = updated.notes),
                            isSavingNotes = false,
                            isEditingNotes = false,
                            message = "Notes saved"
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSavingNotes = false,
                            error = throwable.message ?: "Could not save the notes"
                        )
                    }
                }
        }
    }

    // --- Delete (after the "Are you sure?" dialog) ---

    fun delete() {
        val state = _uiState.value
        val schedule = state.schedule ?: return
        if (state.isDeleting) return

        _uiState.update { it.copy(isDeleting = true, error = null) }
        viewModelScope.launch {
            repository.deleteSchedule(schedule.id)
                .onSuccess {
                    _uiState.update { it.copy(isDeleting = false, isDeleted = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            error = throwable.message ?: "Could not delete the schedule"
                        )
                    }
                }
        }
    }

    fun messageShown() {
        _uiState.update { it.copy(message = null) }
    }
}

// Minutes logged in all progress entries of this schedule
fun ScheduleDto.loggedMinutes(): Int = progress.sumOf { it.loggedTime ?: 0 }

// How far along the schedule is, from 0.0 to 1.0.
// A completed schedule counts as full; otherwise logged minutes / planned minutes.
fun ScheduleDto.progressFraction(): Float {
    if (status == STATUS_COMPLETED || progress.any { it.isCompleted == true }) return 1f
    val planned = durationMinutes ?: return 0f
    if (planned <= 0) return 0f
    return (loggedMinutes().toFloat() / planned).coerceIn(0f, 1f)
}
