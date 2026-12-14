package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.ProfileDto
import com.example.progr3ssapp.network.models.UpdateProfileRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class ProfileRepository(
    private val api: ProfileApi = RetrofitClient.profileApi
) {
    suspend fun getMyProfile(): Result<ProfileDto> =
        apiCall("Could not load your profile") { api.getMyProfile() }

    suspend fun updateUsername(username: String): Result<Unit> =
        apiCallNoBody("Could not save your username") {
            api.updateMyProfile(UpdateProfileRequest(username = username))
        }

    // jpegBytes: the (already shrunk) photo
    suspend fun uploadProfileImage(jpegBytes: ByteArray): Result<ProfileDto> =
        apiCall("Could not upload the photo") {
            val body = jpegBytes.toRequestBody("image/jpeg".toMediaType())
            val part = MultipartBody.Part.createFormData("profileImage", "profile.jpg", body)
            api.uploadProfileImage(part)
        }
}
