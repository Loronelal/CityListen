package com.citylisten.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class OverpassResponseDto(
    val elements: List<OverpassElementDto> = emptyList()
)

@Serializable
data class OverpassElementDto(
    val type: String? = null,
    val id: Long = 0,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenterDto? = null,
    val tags: Map<String, String> = emptyMap()
)

@Serializable
data class OverpassCenterDto(
    val lat: Double,
    val lon: Double
)
