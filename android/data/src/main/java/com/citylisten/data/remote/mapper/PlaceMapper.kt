package com.citylisten.data.remote.mapper

import com.citylisten.data.remote.dto.OverpassElementDto
import com.citylisten.data.text.transliterateCyrillic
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

/**
 * Преобразует элемент Overpass в доменную модель [Place], выбирая локализованное имя и
 * факты, а также отфильтровывая повседневные объекты.
 * Возвращает null, если у элемента нет пригодного имени или координат.
 */
fun OverpassElementDto.toPlace(language: String = "ru"): Place? {
    val tags = tags
    if (tags.isEmpty()) return null
    val english = language.startsWith("en")

    val selectedName = if (english) {
        tags["name:en"]?.takeIf { it.isNotBlank() }
            ?: tags["int_name"]?.takeIf { it.isNotBlank() }
            ?: tags["name"]?.takeIf { it.isNotBlank() }
            ?: tags["name:ru"]?.takeIf { it.isNotBlank() }
    } else {
        tags["name:ru"]?.takeIf { it.isNotBlank() }
            ?: tags["name"]?.takeIf { it.isNotBlank() }
            ?: tags["name:en"]?.takeIf { it.isNotBlank() }
    } ?: return null
    val name = if (english) selectedName.transliterateCyrillic() else selectedName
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
        facts = tags.toFacts(english),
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

private fun Map<String, String>.toFacts(english: Boolean): List<Fact> = buildList {
    fun label(ru: String, en: String) = if (english) en else ru
    val source = this@toFacts

    fun localized(key: String): String? {
        val preferred = if (english) "$key:en" else "$key:ru"
        return source[preferred]?.takeIf { it.isNotBlank() }
            ?: source[key]?.takeIf {
                it.isNotBlank() && (!english || !it.hasCyrillic())
            }
    }

    val street = source["addr:street"]?.takeIf { it.isNotBlank() }
        ?.let { if (english) it.transliterateCyrillic() else it }
    val house = source["addr:housenumber"]?.takeIf { it.isNotBlank() }
        ?.let { if (english) it.transliterateCyrillic() else it }
    val city = source["addr:city"]?.takeIf { it.isNotBlank() }
        ?.let { if (english) it.transliterateCyrillic() else it }
    val address = listOfNotNull(street, house).joinToString(", ")
    if (address.isNotBlank()) {
        add(Fact("${label("Адрес", "Address")}: $address", FactSource.OSM))
    }
    if (city != null && city != street) {
        add(Fact("${label("Город", "City")}: $city", FactSource.OSM))
    }
    localized("description")?.let { add(Fact(it, FactSource.OSM)) }
    source["amenity"]?.takeIf { it in INSTITUTION_AMENITIES }?.let {
        add(
            Fact(
                "${label("Тип", "Type")}: ${it.toInstitutionWord(english)}",
                FactSource.OSM
            )
        )
    }
    localized("opening_hours")?.let {
        add(Fact("${label("Часы работы", "Opening hours")}: $it", FactSource.OSM))
    }
    localized("building:levels")?.let {
        add(Fact("${label("Этажей", "Floors")}: $it", FactSource.OSM))
    }
    localized("official_name")?.let {
        add(Fact("${label("Полное название", "Full name")}: $it", FactSource.OSM))
    }
    localized("operator")?.let {
        add(Fact("${label("Организация", "Operator")}: $it", FactSource.OSM))
    }
    localized("memorial")?.let {
        add(
            Fact(
                "${label("Вид памятника", "Memorial type")}: ${it.toMemorialWord(english)}",
                FactSource.OSM
            )
        )
    }
    localized("memorial:subject")?.let {
        add(Fact("${label("Кому посвящён", "Dedicated to")}: $it", FactSource.OSM))
    }
    localized("inscription")?.let {
        add(Fact("${label("Надпись", "Inscription")}: $it", FactSource.OSM))
    }
    localized("architect")?.let {
        add(Fact("${label("Архитектор", "Architect")}: $it", FactSource.OSM))
    }
    localized("artist_name")?.let {
        add(Fact("${label("Автор", "Artist")}: $it", FactSource.OSM))
    }
    localized("start_date")?.let {
        add(Fact("${label("Год постройки", "Year built")}: $it", FactSource.OSM))
    }
    localized("material")?.let {
        add(
            Fact(
                "${label("Материал", "Material")}: ${it.toMaterialWord(english)}",
                FactSource.OSM
            )
        )
    }
    localized("height")?.let {
        add(Fact("${label("Высота", "Height")}: $it ${label("м", "m")}", FactSource.OSM))
    }
    source["heritage"]?.takeIf { it.isNotBlank() }?.let {
        add(Fact(label("Объект культурного наследия", "Cultural heritage site"), FactSource.OSM))
    }
}

private fun String.hasCyrillic(): Boolean = any { it in '\u0400'..'\u04FF' }

private val INSTITUTION_AMENITIES = setOf(
    "college", "school", "university", "hospital", "clinic", "doctors",
    "kindergarten", "library", "theatre", "townhall", "marketplace",
    "community_centre", "police", "fire_station", "post_office", "courthouse"
)

private fun String.toInstitutionWord(english: Boolean): String = when (lowercase()) {
    "college" -> if (english) "college" else "колледж"
    "school" -> if (english) "school" else "школа"
    "university" -> if (english) "university" else "университет"
    "hospital" -> if (english) "hospital" else "больница"
    "clinic" -> if (english) "clinic" else "поликлиника"
    "doctors" -> if (english) "doctors' practice" else "врачебная практика"
    "kindergarten" -> if (english) "kindergarten" else "детский сад"
    "library" -> if (english) "library" else "библиотека"
    "theatre" -> if (english) "theatre" else "театр"
    "townhall" -> if (english) "town hall" else "мэрия"
    "marketplace" -> if (english) "market" else "рынок"
    "community_centre" -> if (english) "community centre" else "общественный центр"
    "police" -> if (english) "police station" else "полиция"
    "fire_station" -> if (english) "fire station" else "пожарная часть"
    "post_office" -> if (english) "post office" else "почта"
    "courthouse" -> if (english) "courthouse" else "суд"
    else -> this
}

private fun String.toMemorialWord(english: Boolean): String = when (lowercase()) {
    "bust" -> if (english) "bust" else "бюст"
    "statue" -> if (english) "statue" else "статуя"
    "stele" -> if (english) "stele" else "стела"
    "obelisk" -> if (english) "obelisk" else "обелиск"
    "plaque" -> if (english) "memorial plaque" else "мемориальная доска"
    "memorial" -> if (english) "memorial" else "мемориал"
    else -> this
}

private fun String.toMaterialWord(english: Boolean): String = when (lowercase()) {
    "bronze" -> if (english) "bronze" else "бронза"
    "stone" -> if (english) "stone" else "камень"
    "granite" -> if (english) "granite" else "гранит"
    "marble" -> if (english) "marble" else "мрамор"
    "concrete" -> if (english) "concrete" else "бетон"
    "iron" -> if (english) "iron" else "железо"
    "steel" -> if (english) "steel" else "сталь"
    else -> this
}

/**
 * Возвращает приоритет места по его типу и тегам: меньшие значения означают большую значимость.
 */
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
 * Ранг для места, рядом с которым стоит гуляющий.
 *
 * Расстояние важнее: парк в 20 м должен выигрывать у памятника в 100 м, даже
 * если памятник — более «важный» объект. Приоритет даёт небольшую бонусную
 * величину в метрах, поэтому памятник прямо перед гуляющим всё равно побеждает.
 */
fun Place.rankScore(origin: GeoPoint): Double =
    origin.distanceTo(location) - priorityBonusMeters()

/**
 * Возвращает бонус в метрах на основе [priority] и дополнительный бонус для мест со статьёй Wikipedia.
 */
fun Place.priorityBonusMeters(): Double {
    val base = when (priority()) {
        0 -> 40.0
        1 -> 35.0
        2 -> 30.0
        3, 4 -> 20.0
        5, 6, 7 -> 15.0
        8 -> 5.0
        else -> 0.0
    }
    // An article means concrete, verifiable facts and a much better story.
    // The bonus is deliberately small: it breaks ties between a plain object
    // and a slightly farther place with real content, but a distant landmark
    // still loses to the park the walker is standing in.
    val articleBonus = if (tags["wikipedia"] != null) 25.0 else 0.0
    return base + articleBonus
}
