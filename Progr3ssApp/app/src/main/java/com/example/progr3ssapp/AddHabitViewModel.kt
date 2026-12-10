package com.example.progr3ssapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.progr3ssapp.network.HabitRepository
import com.example.progr3ssapp.network.models.HabitCategoryDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddHabitUiState(
    val name: String = "",
    val description: String = "",
    val goal: String = "",
    val categories: List<HabitCategoryDto> = emptyList(),
    val selectedCategoryId: Long? = null,
    val isLoadingCategories: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val isSaved: Boolean = false
)

class AddHabitViewModel : ViewModel() {

    private val repository = HabitRepository()

    private val _uiState = MutableStateFlow(AddHabitUiState())
    val uiState: StateFlow<AddHabitUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
    }

    fun loadCategories() {
        _uiState.update { it.copy(isLoadingCategories = true, error = null) }
        viewModelScope.launch {
            repository.getCategories()
                .onSuccess { categories ->
                    _uiState.update { it.copy(categories = categories, isLoadingCategories = false) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoadingCategories = false,
                            error = throwable.message ?: "Could not load categories"
                        )
                    }
                }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, error = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value, error = null) }
    }

    fun onGoalChange(value: String) {
        _uiState.update { it.copy(goal = value, error = null) }
    }

    fun onCategorySelected(categoryId: Long) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, error = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val name = state.name.trim()
        val goal = state.goal.trim()
        val description = state.description.trim().ifEmpty { null } // optional
        val categoryId = state.selectedCategoryId

        if (name.isEmpty()) return showError("Habit name is required")
        if (goal.isEmpty()) return showError("Goal is required")
        if (categoryId == null) return showError("Choose a category")

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            repository.createHabit(name, description, categoryId, goal)
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            error = throwable.message ?: "Could not create habit"
                        )
                    }
                }
        }
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(error = message) }
    }
}