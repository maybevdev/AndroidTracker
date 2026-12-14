package com.example.progr3ssapp.network

import com.example.progr3ssapp.network.models.ApiError
import retrofit2.Response

// Runs one backend call and turns the answer into a Result:
// success -> the response body, failure -> a readable error message.
suspend fun <T> apiCall(fallback: String, call: suspend () -> Response<T>): Result<T> =
    runCatching {
        val response = call()
        if (!response.isSuccessful) {
            error(readErrorMessage(response, fallback))
        }
        response.body() ?: error("Empty response from server")
    }

// For calls whose answer has no body we need (e.g. DELETE): success or a readable error
suspend fun apiCallNoBody(fallback: String, call: suspend () -> Response<*>): Result<Unit> =
    runCatching {
        val response = call()
        if (!response.isSuccessful) {
            error(readErrorMessage(response, fallback))
        }
    }

// Reads {"statusCode": 403, "message": "..."} from the backend,
// or falls back to a generic message
fun readErrorMessage(response: Response<*>, fallback: String): String {
    if (response.code() == 401) return "Your session expired. Please log in again."

    val raw = response.errorBody()?.string()
    if (!raw.isNullOrBlank()) {
        val parsed = try {
            RetrofitClient.json.decodeFromString(ApiError.serializer(), raw)
        } catch (e: Exception) {
            null
        }
        if (parsed?.message != null) return parsed.message
    }

    val message = response.message()
    return if (message.isNullOrBlank()) "$fallback (${response.code()})" else message
}