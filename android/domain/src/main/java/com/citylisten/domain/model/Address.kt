package com.citylisten.domain.model

data class Address(
    val displayName: String,
    val road: String? = null,
    val houseNumber: String? = null,
    val city: String? = null,
    val district: String? = null,
    /** Named OSM feature at the same point, e.g. a monument or a park. */
    val poiName: String? = null,
    /** OSM key the [poiName] came from: historic, tourism, leisure, amenity... */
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
