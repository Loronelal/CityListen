package com.citylisten.domain.model

/**
 * Объект интереса, найденный поблизости, с необязательными фактами и тегами источника.
 */
data class Place(
    val id: String,
    val name: String?,
    val type: PlaceType,
    val location: GeoPoint,
    val facts: List<Fact> = emptyList(),
    val source: DataSource = DataSource.OSM,
    val tags: Map<String, String> = emptyMap()
)

/**
 * Категория [Place], используемая для фильтрации ближайших результатов.
 */
enum class PlaceType {
    MONUMENT, BUILDING, PARK, SHOP, CAFE, STREET, UNKNOWN
}

/**
 * Отдельный факт о месте и источник, из которого он получен.
 */
data class Fact(
    val text: String,
    val source: FactSource
)

/**
 * Источник [Fact].
 */
enum class FactSource { OSM, WIKIDATA, WIKIPEDIA }

/**
 * Источник, из которого получен [Place].
 */
enum class DataSource { OSM, WIKIDATA, WIKIPEDIA }