package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.UserDto
import retrofit2.Response
import retrofit2.http.GET

interface UserApi {
    // Every user with their profile (used to pick partners for a schedule)
    @GET("users")
    suspend fun getUsers(): Response<List<UserDto>>
}
