package com.citylisten.domain.model

/**
 * Почтовый адрес, определённый для географической точки.
 * [shortName] возвращает компактное представление, подходящее для UI-подписей.
 */
data class Address(
    val displayName: String,
    val road: String? = null,
    val houseNumber: String? = null,
    val city: String? = null,
    val district: String? = null,
    /** Именованный объект OSM в той же точке, например памятник или парк. */
    val poiName: String? = null,
    /** Ключ OSM, из которого получен [poiName]: historic, tourism, leisure, amenity... */
    val poiKind: String? = null
) {
    val shortName: String
        get() {
            val street = listOfNotNull(road, houseNumber)
                .joinToString(", ")
                .takeIf { it.isNotBlank() }
            return listOfNotNull(street, city)
                .joinToString(", ")
                .ifBlank { displayName }
        }
}
