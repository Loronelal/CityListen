package com.citylisten.data.remote.api

import com.citylisten.data.remote.dto.NominatimResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit API для обратного геокодирования через OpenStreetMap Nominatim.
 */
interface NominatimApi {
    /**
     * Преобразует координаты в адрес на указанном языке.
     */
    @GET("reverse?format=jsonv2&zoom=18&addressdetails=1")
    suspend fun reverse(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("accept-language") language: String
    ): NominatimResponseDto
}
