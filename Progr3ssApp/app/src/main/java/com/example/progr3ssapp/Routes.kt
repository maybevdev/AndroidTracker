package com.example.progr3ssapp

import kotlinx.serialization.Serializable

@Serializable
object Login

@Serializable
object Register

@Serializable
object MainGraph   // groups the screens that show the bottom bar

@Serializable
object Home

@Serializable
object Profile     // shows the logged-in user, so no arguments needed

@Serializable
object AddHabit

@Serializable
object CreateSchedule

@Serializable
data class ScheduleDetails(val scheduleId: Long)   // which schedule to show

@Serializable
data class EditSchedule(val scheduleId: Long)

@Serializable
object EditProfile
