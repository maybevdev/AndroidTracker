package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.UserDto

class UserRepository(
    private val api: UserApi = RetrofitClient.userApi
) {
    suspend fun getUsers(): Result<List<UserDto>> =
        apiCall("Could not load users") { api.getUsers() }
}
