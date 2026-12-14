package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.ProfileDto
import com.example.progr3ssapp.network.models.UpdateProfileRequest
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part

interface ProfileApi {
    // My profile: username, email and the photo as base64 text (profileImageBase64)
    @GET("profile")
    suspend fun getMyProfile(): Response<ProfileDto>

    // The answer has a different shape than GET, so we ignore it and reload instead
    @PATCH("profile")
    suspend fun updateMyProfile(@Body body: UpdateProfileRequest): Response<Unit>

    // Upload a new photo (form field name: "profileImage")
    @Multipart
    @POST("profile/upload-profile-image")
    suspend fun uploadProfileImage(@Part profileImage: MultipartBody.Part): Response<ProfileDto>
}
