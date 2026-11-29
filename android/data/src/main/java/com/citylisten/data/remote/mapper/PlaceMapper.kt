package com.citylisten.data.remote.mapper

import com.citylisten.data.remote.dto.OverpassElementDto
import com.citylisten.domain.model.Fact
import com.citylisten.domain.model.FactSource
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType

private val EXCLUDED_AMENITIES = setOf(
    "atm", "bench", "bicycle_parking", "bicycle_repair_station", "clock",
    "drinking_water", "fountain", "parking", "parking_space", "shelter",
    "toilets", "vending_machine", "waste_basket", "waste_disposal"
)

private val EXCLUDED_TOURISM = setOf(
    "apartment", "camp_site", "caravan_site", "chalet", "guest_house",
    "hostel", "hotel", "information", "motel", "picnic_site"
)

private val EXCLUDED_LEISURE = setOf(
    "fitness_station", "pitch", "playground", "sports_centre", "track"
)

private val EXCLUDED_BUILDINGS = setOf(
    "construction", "garage", "garages", "roof", "shed"
)

fun OverpassElementDto.toPlace(): Place? {
    val tags = tags
    if (tags.isEmpty()) return null

    val name = tags["name:ru"]?.takeIf { it.isNotBlank() }
        ?: tags["name"]?.takeIf { it.isNotBlank() }
        ?: tags["name:en"]?.takeIf { it.isNotBlank() }
        ?: return null
    if (name.length < 2) return null

    if (tags["amenity"] in EXCLUDED_AMENITIES) return null
    if (tags["tourism"] in EXCLUDED_TOURISM) return null
    if (tags["leisure"] in EXCLUDED_LEISURE) return null
    if (tags["shop"] != null || tags["craft"] != null) return null
    if (tags["building"] in EXCLUDED_BUILDINGS && tags["wikidata"] == null) return null

    val latitude = lat ?: center?.lat ?: return null
    val longitude = lon ?: center?.lon ?: return null
    val location = GeoPoint(latitude, longitude)

    return Place(
        id = "osm:${type ?: "element"}/$id",
        name = name,
        type = tags.toPlaceType(),
        location = location,
        facts = tags.toFacts(),
        tags = tags
    )
}

private fun Map<String, String>.toPlaceType(): PlaceType = when {
    this["leisure"] in setOf("park", "garden", "nature_reserve") -> PlaceType.PARK
    this["tourism"] == "monument" || this["historic"] != null -> PlaceType.MONUMENT
    this["amenity"] == "marketplace" -> PlaceType.STREET
    this["amenity"] in setOf("cafe", "restaurant", "bar", "fast_food") -> PlaceType.CAFE
    this["shop"] != null -> PlaceType.SHOP
    else -> PlaceType.BUILDING
}

private fun Map<String, String>.toFacts(): List<Fact> = buildList {
    val street = this@toFacts["addr:street"]?.takeIf { it.isNotBlank() }
    val house = this@toFacts["addr:housenumber"]?.takeIf { it.isNotBlank() }
    val city = this@toFacts["addr:city"]?.takeIf { it.isNotBlank() }
    val address = listOfNotNull(street, house).joinToString(", ")
    if (address.isNotBlank()) {
        add(Fact("Адрес: $address", FactSource.OSM))
    }
    if (city != null && city != street) {
        add(Fact("Город: $city", FactSource.OSM))
    }
    this@toFacts["description:ru"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact(it, FactSource.OSM))
    }
    this@toFacts["description"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact(it, FactSource.OSM))
    }
    this@toFacts["amenity"]?.takeIf { it in EDUCATIONAL_AMENITIES }?.let {
        add(Fact("Тип: ${it.toAmenityWord()}", FactSource.OSM))
    }
    this@toFacts["official_name"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Полное название: $it", FactSource.OSM))
    }
    this@toFacts["operator"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Организация: $it", FactSource.OSM))
    }
    this@toFacts["memorial"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Вид памятника: ${it.toMemorialWord()}", FactSource.OSM))
    }
    this@toFacts["memorial:subject"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Кому посвящён: $it", FactSource.OSM))
    }
    this@toFacts["inscription:ru"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Надпись: $it", FactSource.OSM))
    }
    this@toFacts["inscription"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Надпись: $it", FactSource.OSM))
    }
    this@toFacts["architect"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Архитектор: $it", FactSource.OSM))
    }
    this@toFacts["artist_name"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Автор: $it", FactSource.OSM))
    }
    this@toFacts["start_date"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Год постройки: $it", FactSource.OSM))
    }
    this@toFacts["material"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Материал: ${it.toMaterialWord()}", FactSource.OSM))
    }
    this@toFacts["height"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Высота: $it м", FactSource.OSM))
    }
    this@toFacts["heritage"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact("Объект культурного наследия", FactSource.OSM))
    }
}

private val EDUCATIONAL_AMENITIES = setOf("college", "school", "university")

private fun String.toAmenityWord(): String = when (lowercase()) {
    "college" -> "колледж"
    "school" -> "школа"
    "university" -> "университет"
    else -> this
}

private fun String.toMemorialWord(): String = when (lowercase()) {
    "bust" -> "бюст"
    "statue" -> "статуя"
    "stele" -> "стела"
    "obelisk" -> "обелиск"
    "plaque" -> "мемориальная доска"
    "memorial" -> "мемориал"
    else -> this
}

private fun String.toMaterialWord(): String = when (lowercase()) {
    "bronze" -> "бронза"
    "stone" -> "камень"
    "granite" -> "гранит"
    "marble" -> "мрамор"
    "concrete" -> "бетон"
    "iron" -> "железо"
    "steel" -> "сталь"
    else -> this
}

fun Place.priority(): Int = when {
    type == PlaceType.MONUMENT -> 0
    type == PlaceType.PARK -> 1
    tags["tourism"] == "museum" -> 2
    tags["tourism"] == "attraction" -> 3
    tags["amenity"] == "place_of_worship" -> 4
    tags["amenity"] == "theatre" -> 5
    tags["amenity"] == "library" -> 6
    tags["amenity"] == "townhall" -> 7
    tags["amenity"] in setOf("college", "school", "university") -> 7
    tags["wikidata"] != null -> 8
    else -> 10
}

/**
 * Rank for the place the walker is standing next to.
 *
 * Distance leads: a park 20 m away must win over a monument 100 m away, even
 * though a monument is a more "important" object. Priority gives a small bonus
 * measured in metres, so a monument right in front of the walker still wins.
 */
fun Place.rankScore(origin: GeoPoint): Double =
    origin.distanceTo(location) - priorityBonusMeters()

fun Place.priorityBonusMeters(): Double = when (priority()) {
    0 -> 40.0
    1 -> 35.0
    2 -> 30.0
    3, 4 -> 20.0
    5, 6, 7 -> 15.0
    8 -> 5.0
    else -> 0.0
}
