package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.CreateCustomScheduleRequest
import com.example.progr3ssapp.network.models.CreateRecurringScheduleRequest
import com.example.progr3ssapp.network.models.ScheduleDto
import com.example.progr3ssapp.network.models.UpdateScheduleRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ScheduleApi {
    // One schedule on one date ("Once")
    @POST("schedule/custom")
    suspend fun createCustom(@Body body: CreateCustomScheduleRequest): Response<ScheduleDto>

    // Daily / weekdays / weekends: the backend creates the next 30 days and returns them all
    @POST("schedule/recurring")
    suspend fun createRecurring(@Body body: CreateRecurringScheduleRequest): Response<List<ScheduleDto>>

    // Schedules of one day, date = "YYYY-MM-DD" (used by Home)
    @GET("schedule/day")
    suspend fun getSchedulesForDay(@Query("date") date: String): Response<List<ScheduleDto>>

    // All my schedules (and the ones I'm a partner in), used for the habit progress on Profile
    @GET("schedule")
    suspend fun getAllSchedules(): Response<List<ScheduleDto>>

    // One schedule with its habit, notes, partners and progress history
    @GET("schedule/{id}")
    suspend fun getSchedule(@Path("id") id: Long): Response<ScheduleDto>

    @DELETE("schedule/{id}")
    suspend fun deleteSchedule(@Path("id") id: Long): Response<Unit>

    // Change some fields of one schedule (status, notes, times...)
    @PATCH("schedule/{id}")
    suspend fun updateSchedule(
        @Path("id") id: Long,
        @Body body: UpdateScheduleRequest
    ): Response<ScheduleDto>
}
