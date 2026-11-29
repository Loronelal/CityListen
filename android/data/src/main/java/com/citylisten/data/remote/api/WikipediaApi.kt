package com.citylisten.data.remote.api

import com.citylisten.data.remote.dto.WikidataResponseDto
import com.citylisten.data.remote.dto.WikipediaGeoSearchResponseDto
import com.citylisten.data.remote.dto.WikipediaSummaryDto
import retrofit2.http.GET
import retrofit2.http.Url

/**
 * Retrofit API для запросов к Wikipedia и Wikidata по полным URL.
 */
interface WikipediaApi {
    /**
     * Загружает краткое содержание страницы по указанному URL.
     */
    @GET
    suspend fun summary(@Url url: String): WikipediaSummaryDto

    /**
     * Возвращает результаты геопоиска по указанному URL.
     */
    @GET
    suspend fun geoSearch(@Url url: String): WikipediaGeoSearchResponseDto

    /**
     * Возвращает результаты полнотекстового поиска по указанному URL.
     */
    @GET
    suspend fun search(@Url url: String): WikipediaGeoSearchResponseDto

    /**
     * Загружает сущность Wikidata, включая её sitelinks и labels, по указанному URL.
     */
    @GET
    suspend fun wikidataEntity(@Url url: String): WikidataResponseDto
}
