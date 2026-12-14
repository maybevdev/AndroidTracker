package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.CreateProgressRequest
import com.example.progr3ssapp.network.models.ProgressDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ProgressApi {
    // Log progress for a schedule. With is_completed = true the backend
    // also marks the schedule itself as "Completed".
    @POST("progress")
    suspend fun createProgress(@Body body: CreateProgressRequest): Response<ProgressDto>
}
