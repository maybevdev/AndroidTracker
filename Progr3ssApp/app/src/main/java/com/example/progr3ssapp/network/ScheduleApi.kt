package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.CreateCustomScheduleRequest
import com.example.progr3ssapp.network.models.CreateRecurringScheduleRequest
import com.example.progr3ssapp.network.models.ScheduleDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ScheduleApi {
    // One schedule on one date ("Once")
    @POST("schedule/custom")
    suspend fun createCustom(@Body body: CreateCustomScheduleRequest): Response<ScheduleDto>

    // Daily / weekdays / weekends: the backend creates the next 30 days and returns them all
    @POST("schedule/recurring")
    suspend fun createRecurring(@Body body: CreateRecurringScheduleRequest): Response<List<ScheduleDto>>

    // Schedules of one day, date = "YYYY-MM-DD" (used by Home in the next step)
    @GET("schedule/day")
    suspend fun getSchedulesForDay(@Query("date") date: String): Response<List<ScheduleDto>>
}
