package com.citylisten.domain.usecase

import com.citylisten.domain.model.Place
import com.citylisten.domain.repository.PlaceRepository

/**
 * Дополняет место фактами, возвращая исходное место при ошибке.
 */
class EnrichPlaceUseCase(
    private val placeRepository: PlaceRepository
) {
    /**
     * Возвращает [place], дополненный для языка [language], или сам [place], если дополнить не удалось.
     */
    suspend operator fun invoke(place: Place, language: String = "ru"): Place =
        runCatching { placeRepository.enrich(place, language) }
            .getOrElse { place }
}