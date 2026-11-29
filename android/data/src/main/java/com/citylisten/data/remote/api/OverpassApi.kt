package com.citylisten.data.remote.api

import com.citylisten.data.remote.dto.OverpassResponseDto
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.Url

/**
 * Retrofit API для запросов к данным OpenStreetMap через Overpass.
 */
interface OverpassApi {
    /**
     * Выполняет запрос Overpass QL к указанному эндпоинту.
     */
    @FormUrlEncoded
    @POST
    suspend fun query(
        @Url url: String,
        @Field("data") data: String
    ): OverpassResponseDto
}
