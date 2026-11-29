package com.citylisten.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Краткое содержание статьи Wikipedia.
 */
@Serializable
data class WikipediaSummaryDto(
    val title: String = "",
    val extract: String = "",
    val description: String? = null,
    val type: String? = null
)

/**
 * Обёртка над результатами запроса к Wikipedia.
 */
@Serializable
data class WikipediaGeoSearchResponseDto(
    val query: WikipediaGeoSearchQueryDto? = null
)

/**
 * Результаты запроса, содержащие элементы геопоиска и полнотекстового поиска.
 */
@Serializable
data class WikipediaGeoSearchQueryDto(
    val geosearch: List<WikipediaGeoSearchItemDto> = emptyList(),
    val search: List<WikipediaSearchItemDto> = emptyList()
)

/**
 * Статья Wikipedia, найденная рядом с координатой.
 */
@Serializable
data class WikipediaGeoSearchItemDto(
    val pageid: Long = 0,
    val title: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val dist: Double = 0.0
)

/**
 * Статья Wikipedia, найденная полнотекстовым поиском.
 */
@Serializable
data class WikipediaSearchItemDto(
    val title: String = "",
    val snippet: String = ""
)

/**
 * Ответ, содержащий сущности Wikidata с ключами по их id.
 */
@Serializable
data class WikidataResponseDto(
    val entities: Map<String, WikidataEntityDto> = emptyMap()
)

/**
 * Сущность Wikidata с её sitelinks и labels.
 */
@Serializable
data class WikidataEntityDto(
    val sitelinks: Map<String, WikidataSiteLinkDto> = emptyMap(),
    val labels: Map<String, WikidataLabelDto> = emptyMap()
)

/**
 * Sitelink, связывающий сущность Wikidata со страницей на определённом сайте.
 */
@Serializable
data class WikidataSiteLinkDto(
    val site: String = "",
    val title: String = ""
)

/**
 * Локализованная метка сущности Wikidata.
 */
@Serializable
data class WikidataLabelDto(
    val language: String = "",
    val value: String = ""
)
