package com.citylisten.domain.usecase

import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import com.citylisten.domain.repository.PlaceRepository
import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainResult

/**
 * Находит объекты интереса рядом с местоположением и оставляет самые релевантные.
 */
class DetectNearbyPlaceUseCase(
    private val placeRepository: PlaceRepository
) {
    /**
     * Возвращает до [MAX_PLACES] известных мест в радиусе [radiusMeters] от [point]
     * с названиями для языка [language]; при неудачном поиске возвращает сетевую ошибку.
     */
    suspend operator fun invoke(
        point: GeoPoint,
        language: String = "ru",
        radiusMeters: Int = RADIUS_METERS
    ): DomainResult<List<Place>> {
        val places = try {
            placeRepository.findNearby(point, radiusMeters, language)
        } catch (e: Exception) {
            return DomainResult.Failure(
                DomainError(DomainErrorType.NETWORK, "Не удалось найти объекты рядом", e)
            )
        }
        val filtered = places
            .filter { it.type != PlaceType.UNKNOWN }
            .take(MAX_PLACES)
        return DomainResult.Success(filtered)
    }

    companion object {
        const val RADIUS_METERS = 200
        const val MAX_PLACES = 5
    }
}
