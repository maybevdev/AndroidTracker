package com.example.progr3ssapp.network

import android.content.Context
import com.example.progr3ssapp.utils.SessionManager
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // Emulator: 10.0.2.2 is the emulator's name for your PC
    private const val BASE_URL = "http://10.0.2.2:8080/"

    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    // Set once from MainActivity, so the interceptor can read the saved token
    private lateinit var sessionManager: SessionManager

    fun init(context: Context) {
        sessionManager = SessionManager.getInstance(context)
    }

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager)) // 1. adds the token
            .addInterceptor(
                HttpLoggingInterceptor().apply {             // 2. logs the request, token included
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    val habitApi: HabitApi by lazy { retrofit.create(HabitApi::class.java) }
    val scheduleApi: ScheduleApi by lazy { retrofit.create(ScheduleApi::class.java) }
    val progressApi: ProgressApi by lazy { retrofit.create(ProgressApi::class.java) }
    val userApi: UserApi by lazy { retrofit.create(UserApi::class.java) }
    val profileApi: ProfileApi by lazy { retrofit.create(ProfileApi::class.java) }
}
