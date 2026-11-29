package com.citylisten.data.remote.api

import com.citylisten.data.remote.dto.AuthResponseDto
import retrofit2.http.POST

/**
 * Retrofit API для получения анонимного токена аутентификации.
 */
interface AuthApi {
    /**
     * Запрашивает у бэкенда новый анонимный токен.
     */
    @POST("v1/auth/anonymous")
    suspend fun getAnonymousToken(): AuthResponseDto
}