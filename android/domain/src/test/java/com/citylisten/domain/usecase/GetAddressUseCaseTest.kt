package com.citylisten.domain.usecase

import com.citylisten.domain.model.Address
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.repository.AddressRepository
import com.citylisten.domain.result.DomainError
import com.citylisten.domain.result.DomainErrorType
import com.citylisten.domain.result.DomainResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetAddressUseCaseTest {

    private val repository = mockk<AddressRepository>()
    private val useCase = GetAddressUseCase(repository)
    private val point = GeoPoint(56.3108606, 43.9334479)
    private val address = Address(
        displayName = "Парк имени 1 Мая, Нижний Новгород",
        road = "улица Ленина",
        houseNumber = "1",
        city = "Нижний Новгород"
    )

    @Test
    fun `returns the repository address for the requested language`() = runTest {
        coEvery { repository.reverseGeocode(point, "en") } returns
            DomainResult.Success(address)

        val result = useCase(point, "en")

        assertEquals(DomainResult.Success(address), result)
        coVerify(exactly = 1) { repository.reverseGeocode(point, "en") }
    }

    @Test
    fun `propagates a reverse geocoding failure`() = runTest {
        val error = DomainError(DomainErrorType.NETWORK, "Нет сети")
        coEvery { repository.reverseGeocode(point, "ru") } returns
            DomainResult.Failure(error)

        val result = useCase(point, "ru")

        assertEquals(DomainResult.Failure(error), result)
    }
}
