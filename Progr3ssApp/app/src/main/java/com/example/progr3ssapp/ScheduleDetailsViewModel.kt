package com.example.progr3ssapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.progr3ssapp.network.ProgressRepository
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
    val message: String? = null,         // short feedback, e.g. "Notes saved"
    // "Log progress" dialog
    val isLogProgressOpen: Boolean = false,
    val progressMinutes: String = "",
    val progressNotes: String = "",
    val progressCompleted: Boolean = false,
    val isSavingProgress: Boolean = false,
    val progressError: String? = null
)

class ScheduleDetailsViewModel : ViewModel() {

    private val repository = ScheduleRepository()
    private val progressRepository = ProgressRepository()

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

    // --- Log progress: the dialog opened by the "Log progress" button ---

    fun openLogProgress() {
        val schedule = _uiState.value.schedule ?: return
        // Suggest the minutes still missing, e.g. 30 planned - 10 logged = 20
        val remaining = schedule.durationMinutes?.let { planned ->
            (planned - schedule.loggedMinutes()).coerceAtLeast(0)
        }
        _uiState.update {
            it.copy(
                isLogProgressOpen = true,
                progressMinutes = if (remaining != null && remaining > 0) remaining.toString() else "",
                progressNotes = "",
                progressCompleted = false,
                progressError = null
            )
        }
    }

    fun closeLogProgress() {
        if (_uiState.value.isSavingProgress) return
        _uiState.update { it.copy(isLogProgressOpen = false) }
    }

    fun onProgressMinutesChange(value: String) {
        if (value.length <= 3 && value.all { it.isDigit() }) {
            _uiState.update { it.copy(progressMinutes = value, progressError = null) }
        }
    }

    fun onProgressNotesChange(value: String) {
        // The backend accepts at most 255 characters
        _uiState.update { it.copy(progressNotes = value.take(255), progressError = null) }
    }

    fun onProgressCompletedChange(value: Boolean) {
        _uiState.update { it.copy(progressCompleted = value, progressError = null) }
    }

    fun saveProgress() {
        val state = _uiState.value
        val schedule = state.schedule ?: return
        if (state.isSavingProgress) return

        val minutes = state.progressMinutes.toIntOrNull()
        if ((minutes == null || minutes == 0) && !state.progressCompleted) {
            _uiState.update {
                it.copy(progressError = "Enter the minutes you spent, or mark it as completed")
            }
            return
        }

        _uiState.update { it.copy(isSavingProgress = true, progressError = null) }
        viewModelScope.launch {
            progressRepository.logProgress(
                scheduleId = schedule.id,
                loggedMinutes = minutes,
                notes = state.progressNotes.trim().ifEmpty { null },
                completed = state.progressCompleted
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSavingProgress = false,
                            isLogProgressOpen = false,
                            message = "Progress logged"
                        )
                    }
                    load(schedule.id) // refresh the bar, status and recent activity
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSavingProgress = false,
                            progressError = throwable.message ?: "Could not save your progress"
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
    if (status == STATUS_COMPLETED) return 1f
    val planned = durationMinutes ?: return 0f
    if (planned <= 0) return 0f
    return (loggedMinutes().toFloat() / planned).coerceIn(0f, 1f)
}
