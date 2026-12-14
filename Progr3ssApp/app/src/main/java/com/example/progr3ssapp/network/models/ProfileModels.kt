package com.example.progr3ssapp.network.models

import kotlinx.serialization.Serializable

// PATCH /profile: change my username
@Serializable
data class UpdateProfileRequest(
    val username: String
)
