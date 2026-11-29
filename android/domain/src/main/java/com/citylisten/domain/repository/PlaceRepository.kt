package com.citylisten.domain.repository

import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place

/**
 * Находит объекты интереса и дополняет их фактами.
 */
interface PlaceRepository {
    /**
     * Находит места в радиусе [radiusMeters] от [point] с названиями для языка [language]
     * (например, "ru" или "en").
     */
    suspend fun findNearby(
        point: GeoPoint,
        radiusMeters: Int,
        language: String = "ru"
    ): List<Place>

    /**
     * Возвращает [place], дополненный фактами и метаданными для языка [language],
     * или исходное место, если дополнительных данных нет.
     */
    suspend fun enrich(place: Place, language: String = "ru"): Place
}