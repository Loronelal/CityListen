package com.citylisten.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Ответ на запрос Overpass, содержащий найденные элементы OpenStreetMap.
 */
@Serializable
data class OverpassResponseDto(
    val elements: List<OverpassElementDto> = emptyList()
)

/**
 * Отдельный элемент OpenStreetMap, возвращённый Overpass, с необязательными координатами и тегами.
 */
@Serializable
data class OverpassElementDto(
    val type: String? = null,
    val id: Long = 0,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenterDto? = null,
    val tags: Map<String, String> = emptyMap()
)

/**
 * Координаты центра элемента way или relation в OpenStreetMap.
 */
@Serializable
data class OverpassCenterDto(
    val lat: Double,
    val lon: Double
)
