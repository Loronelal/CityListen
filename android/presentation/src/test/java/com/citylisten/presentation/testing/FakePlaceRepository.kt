package com.citylisten.presentation.testing

import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.repository.PlaceRepository

class FakePlaceRepository(
    var nearbyPlaces: List<Place> = emptyList(),
    var nearbyPlacesByRadius: Map<Int, List<Place>> = emptyMap(),
    var failure: Throwable? = null
) : PlaceRepository {

    override suspend fun findNearby(
        point: GeoPoint,
        radiusMeters: Int,
        language: String
    ): List<Place> {
        failure?.let { throw it }
        return nearbyPlacesByRadius[radiusMeters] ?: nearbyPlaces
    }

    override suspend fun enrich(place: Place, language: String): Place = place
}
