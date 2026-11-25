package com.citylisten.domain.repository

import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place

interface PlaceRepository {
    suspend fun findNearby(
        point: GeoPoint,
        radiusMeters: Int,
        language: String = "ru"
    ): List<Place>

    suspend fun enrich(place: Place, language: String = "ru"): Place
}