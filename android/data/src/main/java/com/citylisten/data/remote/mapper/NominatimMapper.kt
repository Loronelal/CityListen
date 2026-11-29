package com.citylisten.data.remote.mapper

import com.citylisten.data.remote.dto.NominatimResponseDto
import com.citylisten.domain.model.Address

private val GENERIC_POI_VALUES = setOf(
    "yes", "no", "museum", "attraction", "hotel", "hostel", "apartments",
    "house", "residential", "commercial", "public", "church", "cathedral",
    "school", "university", "hospital", "station", "train", "bus_station",
    "park", "garden", "memorial", "monument", "artwork", "viewpoint",
    "theatre", "library", "townhall", "marketplace", "supermarket", "convenience"
)

/**
 * Преобразует ответ Nominatim в доменную модель [Address], возвращая null, если отображаемое имя отсутствует.
 * Обобщённые значения POI пропускаются в пользу осмысленного имени из отображаемого имени.
 */
fun NominatimResponseDto.toDomain(): Address? {
    val name = displayName.trim()
    if (name.isEmpty()) return null

    val dto = address
    val road = dto?.road?.trim()?.takeIf { it.isNotEmpty() }
        ?: dto?.pedestrian?.trim()?.takeIf { it.isNotEmpty() }
    val city = listOfNotNull(dto?.city, dto?.town, dto?.village, dto?.municipality)
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() }
    val district = dto?.cityDistrict?.trim()?.takeIf { it.isNotEmpty() }
        ?: dto?.suburb?.trim()?.takeIf { it.isNotEmpty() }

    val poi = listOf(
        "historic" to dto?.historic,
        "tourism" to dto?.tourism,
        "leisure" to dto?.leisure,
        "amenity" to dto?.amenity,
        "shop" to dto?.shop,
        "office" to dto?.office
    ).mapNotNull { (kind, value) ->
        val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        if (text.lowercase() in GENERIC_POI_VALUES) return@mapNotNull null
        kind to text
    }.firstOrNull() ?: displayPoi(name, road, city)

    return Address(
        displayName = name,
        road = road,
        houseNumber = dto?.houseNumber?.trim()?.takeIf { it.isNotEmpty() },
        city = city,
        district = district,
        poiName = poi?.second,
        poiKind = poi?.first
    )
}

private val GENERIC_POI_NAMES = setOf(
    "мемориал", "памятник", "монумент", "бюст", "музей", "парк", "сквер",
    "сад", "attraction", "memorial", "monument", "museum", "park", "garden"
)

private fun displayPoi(
    displayName: String,
    road: String?,
    city: String?
): Pair<String, String>? {
    val first = displayName.substringBefore(',').trim()
    if (first.length < 3) return null
    if (first.any { it.isDigit() }) return null
    if (first.lowercase() in GENERIC_POI_NAMES) return null
    if (first.equals(road, ignoreCase = true)) return null
    if (first.equals(city, ignoreCase = true)) return null
    return "display" to first
}
