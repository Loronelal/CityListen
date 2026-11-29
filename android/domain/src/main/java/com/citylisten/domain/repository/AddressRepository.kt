package com.citylisten.domain.repository

import com.citylisten.domain.model.Address
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.result.DomainResult

/**
 * Преобразует географические координаты в почтовые адреса.
 */
interface AddressRepository {
    /**
     * Выполняет обратное геокодирование [point] в [Address], предпочитая названия
     * для языка [language] (например, "ru" или "en"); возвращает ошибку, если поиск не удалось завершить.
     */
    suspend fun reverseGeocode(point: GeoPoint, language: String): DomainResult<Address>
}
