package com.example.progr3ssapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.progr3ssapp.network.AuthRepository
import com.example.progr3ssapp.network.HabitRepository
import com.example.progr3ssapp.network.ProfileRepository
import com.example.progr3ssapp.network.ScheduleRepository
import com.example.progr3ssapp.network.models.HabitDto
import com.example.progr3ssapp.utils.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// One habit on the Profile screen, with how it's going
data class HabitProgress(
    val habit: HabitDto,
    val completed: Int,   // schedules marked Completed
    val due: Int,         // schedules up to today (the ones you could have done already)
    val upcoming: Int     // schedules after today
)

data class ProfileUiState(
    val userId: Long = -1,
    val username: String? = null,
    val email: String? = null,
    val photoBase64: String? = null,
    val habits: List<HabitProgress> = emptyList(),
    val habitsLoaded: Boolean = false,
    val error: String? = null,
    val isLoggingOut: Boolean = false,
    val isLoggedOut: Boolean = false
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()
    private val profileRepository = ProfileRepository()
    private val habitRepository = HabitRepository()
    private val scheduleRepository = ScheduleRepository()
    private val sessionManager = SessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(loadSession())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    // Called each time the screen opens: show the saved name right away,
    // then load the real profile, photo and habits from the backend
    fun refresh() {
        _uiState.update {
            it.copy(
                userId = sessionManager.userId,
                username = sessionManager.username ?: it.username,
                email = sessionManager.email ?: it.email,
                error = null
            )
        }

        viewModelScope.launch {
            profileRepository.getMyProfile()
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            username = profile.username ?: it.username,
                            email = profile.email ?: it.email,
                            photoBase64 = profile.profileImageBase64
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update { it.copy(error = throwable.message) }
                }

            val habits = habitRepository.getHabits().getOrElse { emptyList() }
            val schedules = scheduleRepository.getAllSchedules().getOrElse { emptyList() }
            val endOfToday = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()

            val progress = habits.map { habit ->
                val forHabit = schedules.filter { it.habit?.id == habit.id }
                val (past, future) = forHabit.partition { schedule ->
                    val start = schedule.startInstant() ?: Instant.MIN
                    start.isBefore(endOfToday)
                }
                HabitProgress(
                    habit = habit,
                    completed = forHabit.count { it.status == STATUS_COMPLETED },
                    due = past.size,
                    upcoming = future.size
                )
            }
            _uiState.update { it.copy(habits = progress, habitsLoaded = true) }
        }
    }

    fun logout() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLoggingOut = true) }

        viewModelScope.launch {
            authRepository.logout(sessionManager.accessToken) // tell the backend
            sessionManager.clear()                            // forget the tokens on the phone
            _uiState.update { it.copy(isLoggingOut = false, isLoggedOut = true) }
        }
    }

    private fun loadSession() = ProfileUiState(
        userId = sessionManager.userId,
        username = sessionManager.username,
        email = sessionManager.email
    )
}
