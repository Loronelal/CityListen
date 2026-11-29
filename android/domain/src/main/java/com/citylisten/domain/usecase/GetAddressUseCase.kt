package com.citylisten.domain.usecase

import com.citylisten.domain.model.Address
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.repository.AddressRepository
import com.citylisten.domain.result.DomainResult
import javax.inject.Inject

/**
 * Преобразует географическую точку в почтовый адрес.
 */
class GetAddressUseCase @Inject constructor(
    private val addressRepository: AddressRepository
) {
    /**
     * Выполняет обратное геокодирование [point] в [Address] с названиями для языка [language].
     */
    suspend operator fun invoke(point: GeoPoint, language: String): DomainResult<Address> =
        addressRepository.reverseGeocode(point, language)
}
