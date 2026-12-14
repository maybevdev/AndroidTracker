package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.CreateProgressRequest
import com.example.progr3ssapp.network.models.ProgressDto
import java.time.Instant

class ProgressRepository(
    private val api: ProgressApi = RetrofitClient.progressApi
) {
    suspend fun logProgress(
        scheduleId: Long,
        loggedMinutes: Int?,
        notes: String?,
        completed: Boolean
    ): Result<ProgressDto> =
        apiCall("Could not save your progress") {
            api.createProgress(
                CreateProgressRequest(
                    scheduleId = scheduleId,
                    date = Instant.now().toString(),   // now, in UTC
                    loggedTime = loggedMinutes,
                    notes = notes,
                    isCompleted = completed
                )
            )
        }
}
