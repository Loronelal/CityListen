package com.citylisten.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class WikipediaSummaryDto(
    val title: String = "",
    val extract: String = "",
    val description: String? = null,
    val type: String? = null
)

@Serializable
data class WikipediaGeoSearchResponseDto(
    val query: WikipediaGeoSearchQueryDto? = null
)

@Serializable
data class WikipediaGeoSearchQueryDto(
    val geosearch: List<WikipediaGeoSearchItemDto> = emptyList(),
    val search: List<WikipediaSearchItemDto> = emptyList()
)

@Serializable
data class WikipediaGeoSearchItemDto(
    val pageid: Long = 0,
    val title: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val dist: Double = 0.0
)

@Serializable
data class WikipediaSearchItemDto(
    val title: String = "",
    val snippet: String = ""
)

@Serializable
data class WikidataResponseDto(
    val entities: Map<String, WikidataEntityDto> = emptyMap()
)

@Serializable
data class WikidataEntityDto(
    val sitelinks: Map<String, WikidataSiteLinkDto> = emptyMap(),
    val labels: Map<String, WikidataLabelDto> = emptyMap()
)

@Serializable
data class WikidataSiteLinkDto(
    val site: String = "",
    val title: String = ""
)

@Serializable
data class WikidataLabelDto(
    val language: String = "",
    val value: String = ""
)
