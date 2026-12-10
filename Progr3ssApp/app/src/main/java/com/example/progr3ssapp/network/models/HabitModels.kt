package com.example.progr3ssapp.network.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// GET /habit/categories returns a list of these:
// { "id": 1, "name": "Exercise", "iconUrl": "/icons/gym.svg" }
@Serializable
data class HabitCategoryDto(
    val id: Long = 0,
    val name: String = "",
    val iconUrl: String? = null
)

// GET /habit and POST /habit return habits in this shape
@Serializable
data class HabitDto(
    val id: Long = 0,
    val name: String = "",
    val description: String? = null,
    val category: HabitCategoryDto? = null,
    val goal: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

// What we send to POST /habit to create a habit
@Serializable
data class CreateHabitRequest(
    val name: String,
    val description: String? = null,
    val categoryId: Long,
    val goal: String
)