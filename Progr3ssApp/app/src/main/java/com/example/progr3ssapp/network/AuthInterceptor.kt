package com.example.progr3ssapp.network

import com.example.progr3ssapp.utils.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

// Runs before every request and adds "Authorization: Bearer <token>" if we're logged in
class AuthInterceptor(private val sessionManager: SessionManager) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = sessionManager.accessToken

        // Not logged in, or the header was already set by hand: send the request unchanged
        if (token.isNullOrEmpty() || original.header("Authorization") != null) {
            return chain.proceed(original)
        }

        val withToken = original.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(withToken)
    }
}