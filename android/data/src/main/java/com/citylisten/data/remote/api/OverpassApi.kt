package com.citylisten.data.remote.api

import com.citylisten.data.remote.dto.OverpassResponseDto
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.Url

interface OverpassApi {
    @FormUrlEncoded
    @POST
    suspend fun query(
        @Url url: String,
        @Field("data") data: String
    ): OverpassResponseDto
}
