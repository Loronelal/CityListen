package com.citylisten.data.remote.interceptor

import com.citylisten.data.remote.auth.TokenProvider
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * Перехватчик OkHttp, добавляющий анонимный bearer-токен к запросам к бэкенду.
 */
class AuthInterceptor @Inject constructor(
    private val tokenProvider: TokenProvider
) : Interceptor {
    /**
     * Добавляет заголовок Authorization, если запрос не направлен на эндпоинт аутентификации.
     */
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        if (request.url.encodedPath.contains("auth")) {
            return chain.proceed(request)
        }

        val token = tokenProvider.getTokenBlocking()

        val newRequest = if (token != null) {
            request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            request
        }

        return chain.proceed(newRequest)
    }
}