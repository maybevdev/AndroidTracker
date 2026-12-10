package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.CreateHabitRequest
import com.example.progr3ssapp.network.models.HabitCategoryDto
import com.example.progr3ssapp.network.models.HabitDto

class HabitRepository(
    private val api: HabitApi = RetrofitClient.habitApi
) {
    suspend fun getCategories(): Result<List<HabitCategoryDto>> =
        apiCall("Could not load categories") { api.getCategories() }

    suspend fun getHabits(): Result<List<HabitDto>> =
        apiCall("Could not load habits") { api.getHabits() }

    suspend fun createHabit(
        name: String,
        description: String?,
        categoryId: Long,
        goal: String
    ): Result<HabitDto> =
        apiCall("Could not create habit") {
            api.createHabit(
                CreateHabitRequest(
                    name = name,
                    description = description,
                    categoryId = categoryId,
                    goal = goal
                )
            )
        }
}