package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.CreateCustomScheduleRequest
import com.example.progr3ssapp.network.models.CreateRecurringScheduleRequest
import com.example.progr3ssapp.network.models.ScheduleDto
import com.example.progr3ssapp.network.models.UpdateScheduleRequest
import java.time.Instant
import java.time.LocalDate

// How often a schedule repeats. apiValue is what POST /schedule/recurring expects;
// "Once" has none because it uses POST /schedule/custom instead.
// (Never send "none" to /schedule/recurring: the backend then creates one for EVERY day.)
enum class RepeatOption(val label: String, val apiValue: String?) {
    ONCE("Once", null),
    DAILY("Daily", "daily"),
    WEEKDAYS("Weekdays", "weekdays"),
    WEEKENDS("Weekends", "weekends")
}

class ScheduleRepository(
    private val api: ScheduleApi = RetrofitClient.scheduleApi
) {
    // Creates the schedule(s) and returns how many the backend created
    suspend fun createSchedule(
        habitId: Long,
        start: Instant,
        durationMinutes: Int,
        repeat: RepeatOption,
        notes: String?
    ): Result<Int> {
        // Send times in UTC ("...Z"). The backend stores them without a time zone,
        // so an offset like "+02:00" would be silently dropped.
        val startUtc = start.toString()

        return when (val pattern = repeat.apiValue) {
            null -> apiCall("Could not create schedule") {
                api.createCustom(
                    CreateCustomScheduleRequest(
                        habitId = habitId,
                        date = startUtc,
                        startTime = startUtc,
                        durationMinutes = durationMinutes,
                        notes = notes
                    )
                )
            }.map { 1 }

            else -> apiCall("Could not create schedules") {
                api.createRecurring(
                    CreateRecurringScheduleRequest(
                        habitId = habitId,
                        startTime = startUtc,
                        durationMinutes = durationMinutes,
                        repeatPattern = pattern,
                        notes = notes
                    )
                )
            }.map { created -> created.size }
        }
    }

    suspend fun getSchedulesForDay(day: LocalDate): Result<List<ScheduleDto>> =
        apiCall("Could not load schedules") { api.getSchedulesForDay(day.toString()) }

    suspend fun getAllSchedules(): Result<List<ScheduleDto>> =
        apiCall("Could not load your schedules") { api.getAllSchedules() }

    suspend fun getSchedule(scheduleId: Long): Result<ScheduleDto> =
        apiCall("Could not load the schedule") { api.getSchedule(scheduleId) }

    suspend fun updateNotes(scheduleId: Long, notes: String): Result<ScheduleDto> =
        apiCall("Could not save the notes") {
            api.updateSchedule(scheduleId, UpdateScheduleRequest(notes = notes))
        }

    suspend fun deleteSchedule(scheduleId: Long): Result<Unit> =
        apiCallNoBody("Could not delete the schedule") { api.deleteSchedule(scheduleId) }

    // Edit Schedule: send only the fields that are set in the request
    suspend fun updateSchedule(scheduleId: Long, request: UpdateScheduleRequest): Result<ScheduleDto> =
        apiCall("Could not save the schedule") { api.updateSchedule(scheduleId, request) }

    // status: "Planned", "Completed" or "Skipped"
    suspend fun updateStatus(scheduleId: Long, status: String): Result<ScheduleDto> =
        apiCall("Could not update the schedule") {
            api.updateSchedule(scheduleId, UpdateScheduleRequest(status = status))
        }
}
