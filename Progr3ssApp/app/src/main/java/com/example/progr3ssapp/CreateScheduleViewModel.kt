package com.example.progr3ssapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.progr3ssapp.network.HabitRepository
import com.example.progr3ssapp.network.RepeatOption
import com.example.progr3ssapp.network.ScheduleRepository
import com.example.progr3ssapp.network.models.HabitDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class CreateScheduleUiState(
    val habits: List<HabitDto> = emptyList(),
    val habitsLoaded: Boolean = false,
    val selectedHabitId: Long? = null,
    val repeat: RepeatOption = RepeatOption.ONCE,
    val date: LocalDate = LocalDate.now(),          // only used for "Once"
    // Default start: the next full hour, e.g. 17:40 -> 18:00
    val startTime: LocalTime = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0),
    val durationMinutes: String = "30",
    val notes: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    val createdCount: Int? = null                   // set after saving, then the screen closes
)

class CreateScheduleViewModel : ViewModel() {

    private val habitRepository = HabitRepository()
    private val scheduleRepository = ScheduleRepository()

    private val _uiState = MutableStateFlow(CreateScheduleUiState())
    val uiState: StateFlow<CreateScheduleUiState> = _uiState.asStateFlow()

    // Called every time the screen opens, so a habit just made in Add Habit shows up
    fun loadHabits() {
        viewModelScope.launch {
            habitRepository.getHabits()
                .onSuccess { habits ->
                    _uiState.update { state ->
                        // A habit that wasn't there last time was just created: select it
                        val newHabit = habits
                            .filter { habit -> state.habits.none { it.id == habit.id } }
                            .maxByOrNull { it.id }
                        state.copy(
                            habits = habits,
                            habitsLoaded = true,
                            selectedHabitId = if (state.habitsLoaded && newHabit != null) {
                                newHabit.id
                            } else {
                                state.selectedHabitId
                            }
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            habitsLoaded = true,
                            error = throwable.message ?: "Could not load habits"
                        )
                    }
                }
        }
    }

    fun onHabitSelected(habitId: Long) {
        _uiState.update { it.copy(selectedHabitId = habitId, error = null) }
    }

    fun onRepeatSelected(option: RepeatOption) {
        _uiState.update { it.copy(repeat = option, error = null) }
    }

    fun onDateSelected(date: LocalDate) {
        _uiState.update { it.copy(date = date, error = null) }
    }

    fun onTimeSelected(time: LocalTime) {
        _uiState.update { it.copy(startTime = time, error = null) }
    }

    fun onDurationChange(value: String) {
        // Digits only, at most 3 (up to 999 minutes)
        if (value.length <= 3 && value.all { it.isDigit() }) {
            _uiState.update { it.copy(durationMinutes = value, error = null) }
        }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value, error = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val habitId = state.selectedHabitId ?: return showError("Choose a habit")
        val duration = state.durationMinutes.toIntOrNull()
        if (duration == null || duration <= 0) return showError("Enter a duration in minutes")

        // "Once" uses the chosen date. Repeating schedules start today:
        // the backend then creates them for the next 30 days.
        val day = if (state.repeat == RepeatOption.ONCE) state.date else LocalDate.now()
        val start = state.startTime.atDate(day).atZone(ZoneId.systemDefault()).toInstant()
        val notes = state.notes.trim().ifEmpty { null }

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            scheduleRepository.createSchedule(habitId, start, duration, state.repeat, notes)
                .onSuccess { count ->
                    _uiState.update { it.copy(isSaving = false, createdCount = count) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = throwable.message ?: "Could not create schedule"
                        )
                    }
                }
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(error = message) }
    }
}
