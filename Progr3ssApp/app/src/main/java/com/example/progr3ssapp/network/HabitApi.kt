package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.CreateHabitRequest
import com.example.progr3ssapp.network.models.HabitCategoryDto
import com.example.progr3ssapp.network.models.HabitDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface HabitApi {
    @GET("habit/categories")
    suspend fun getCategories(): Response<List<HabitCategoryDto>>

    @GET("habit")
    suspend fun getHabits(): Response<List<HabitDto>>

    @POST("habit")
    suspend fun createHabit(@Body body: CreateHabitRequest): Response<HabitDto>
}