package com.citylisten.data.remote.api

import com.citylisten.data.remote.dto.WikidataResponseDto
import com.citylisten.data.remote.dto.WikipediaGeoSearchResponseDto
import com.citylisten.data.remote.dto.WikipediaSummaryDto
import retrofit2.http.GET
import retrofit2.http.Url

interface WikipediaApi {
    @GET
    suspend fun summary(@Url url: String): WikipediaSummaryDto

    @GET
    suspend fun geoSearch(@Url url: String): WikipediaGeoSearchResponseDto

    @GET
    suspend fun search(@Url url: String): WikipediaGeoSearchResponseDto

    @GET
    suspend fun wikidataEntity(@Url url: String): WikidataResponseDto
}
