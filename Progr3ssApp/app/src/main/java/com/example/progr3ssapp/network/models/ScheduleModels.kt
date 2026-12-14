package com.example.progr3ssapp.network.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// One schedule as the backend returns it (create, list by day, details)
@Serializable
data class ScheduleDto(
    val id: Long = 0,
    @SerialName("start_time") val startTime: String? = null,   // e.g. "2026-12-10T06:00:00.000Z" (UTC)
    @SerialName("end_time") val endTime: String? = null,
    val status: String? = null,                                // "Planned", "Completed" or "Skipped"
    val date: String? = null,
    @SerialName("is_custom") val isCustom: Boolean? = null,
    val type: String? = null,                                  // "custom" or "recurring"
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    val notes: String? = null,
    val habit: HabitDto? = null,
    val progress: List<ProgressDto> = emptyList(),
    val participants: List<ParticipantDto> = emptyList(),
    @SerialName("is_participant_only") val isParticipantOnly: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

// One progress entry of a schedule (used later on the Details screen)
@Serializable
data class ProgressDto(
    val id: Long = 0,
    val scheduleId: Long? = null,
    val date: String? = null,
    @SerialName("logged_time") val loggedTime: Int? = null,
    val notes: String? = null,
    @SerialName("is_completed") val isCompleted: Boolean? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

// A partner who joins a schedule
@Serializable
data class ParticipantDto(
    val id: Long = 0,
    val name: String? = null,
    val email: String? = null,
    @SerialName("profile_image") val profileImage: String? = null
)

// POST /schedule/custom: a single schedule on one date ("Once")
@Serializable
data class CreateCustomScheduleRequest(
    val habitId: Long,
    val date: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    val notes: String? = null
)

// POST /schedule/recurring: "daily", "weekdays" or "weekends" for the next 30 days
@Serializable
data class CreateRecurringScheduleRequest(
    val habitId: Long,
    @SerialName("start_time") val startTime: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    val repeatPattern: String,
    val notes: String? = null
)

// PATCH /schedule/{id}: only the fields that are set get changed
// (null fields are left out of the JSON, so the backend keeps their old values)
@Serializable
data class UpdateScheduleRequest(
    val status: String? = null,                                // "Planned", "Completed" or "Skipped"
    val notes: String? = null,
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("end_time") val endTime: String? = null,
    @SerialName("duration_minutes") val durationMinutes: Int? = null,
    val participantIds: List<Long>? = null                     // partners' user ids
)

// POST /progress: log progress for one schedule
@Serializable
data class CreateProgressRequest(
    val scheduleId: Long,
    val date: String,                                          // when, in UTC ("...Z")
    @SerialName("logged_time") val loggedTime: Int? = null,    // minutes spent
    val notes: String? = null,                                 // at most 255 characters
    @SerialName("is_completed") val isCompleted: Boolean = false
)
