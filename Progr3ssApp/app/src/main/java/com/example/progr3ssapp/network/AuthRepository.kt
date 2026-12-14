package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.ApiError
import com.example.progr3ssapp.network.models.LoginRequest
import com.example.progr3ssapp.network.models.LoginResponse
import com.example.progr3ssapp.network.models.TokensDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.File

// What happened when we tried to renew the login on startup
sealed interface RefreshResult {
    data class Success(val tokens: TokensDto) : RefreshResult
    data object Rejected : RefreshResult   // the backend said no (expired / logged out): log in again
    data object Failed : RefreshResult     // no answer (backend down, no internet): keep the saved login
}

class AuthRepository(
    private val api: AuthApi = RetrofitClient.authApi
) {
    suspend fun login(email: String, password: String): Result<LoginResponse> = runCatching {
        val response = api.signIn(LoginRequest(email = email, password = password))
        // The backend answers 403 "Access denied" for a wrong email or password
        if (response.code() == 403) error("Wrong email or password")
        response.requireBody("Login failed")
    }

    suspend fun register(
        username: String,
        email: String,
        password: String,
        profileImage: File? = null
    ): Result<LoginResponse> = runCatching {
        val textType = "text/plain".toMediaType()

        val imagePart = profileImage?.let {
            MultipartBody.Part.createFormData(
                "profileImage",
                it.name,
                it.asRequestBody("image/*".toMediaType())
            )
        }

        val response = api.signUp(
            username = username.toRequestBody(textType),
            email = email.toRequestBody(textType),
            password = password.toRequestBody(textType),
            profileImage = imagePart
        )
        response.requireBody("Registration failed")
    }

    // Splash screen auto-login: trade the refresh token for a fresh pair of tokens
    suspend fun refreshTokens(refreshToken: String): RefreshResult =
        try {
            val response = api.refresh("Bearer $refreshToken")
            val tokens = response.body()
            when {
                response.isSuccessful && !tokens?.accessToken.isNullOrEmpty() && tokens != null ->
                    RefreshResult.Success(tokens)
                response.code() == 401 || response.code() == 403 -> RefreshResult.Rejected
                else -> RefreshResult.Failed
            }
        } catch (e: Exception) {
            RefreshResult.Failed
        }

    // Tells the backend we logged out. If it fails (no internet, expired token),
    // we ignore it: the app still logs out locally.
    suspend fun logout(accessToken: String?) {
        if (accessToken.isNullOrEmpty()) return
        runCatching { api.logout("Bearer $accessToken") }
    }

    private fun Response<LoginResponse>.requireBody(fallback: String): LoginResponse {
        if (isSuccessful) {
            return body() ?: error("Empty response from server")
        }
        error(parseErrorMessage(this, fallback))
    }

    private fun parseErrorMessage(response: Response<*>, fallback: String): String {
        val raw = response.errorBody()?.string()

        if (!raw.isNullOrBlank()) {
            val parsed = try {
                RetrofitClient.json.decodeFromString(ApiError.serializer(), raw)
            } catch (e: Exception) {
                null
            }
            if (parsed?.message != null) {
                return parsed.message
            }
        }

        val message = response.message()
        if (message.isNullOrBlank()) {
            return "$fallback (${response.code()})"
        }
        return message
    }
}