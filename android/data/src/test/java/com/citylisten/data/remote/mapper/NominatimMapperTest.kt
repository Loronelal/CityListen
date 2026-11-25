package com.citylisten.data.remote.mapper

import com.citylisten.data.remote.dto.NominatimAddressDto
import com.citylisten.data.remote.dto.NominatimResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NominatimMapperTest {

    @Test
    fun `keeps a named memorial as the point of interest`() {
        val response = NominatimResponseDto(
            displayName = "Ю. А. Гагарину, улица Чаадаева, Московский район, " +
                "Нижний Новгород, Россия",
            address = NominatimAddressDto(
                road = "улица Чаадаева",
                cityDistrict = "Московский район",
                city = "Нижний Новгород",
                historic = "Ю. А. Гагарину"
            )
        )

        val address = response.toDomain()

        assertNotNull(address)
        assertEquals("улица Чаадаева, Нижний Новгород", address!!.shortName)
        assertEquals("Московский район", address.district)
        assertEquals("Ю. А. Гагарину", address.poiName)
        assertEquals("historic", address.poiKind)
    }

    @Test
    fun `does not turn a generic historic type into a place name`() {
        val response = NominatimResponseDto(
            displayName = "Мемориал, улица Чаадаева, Нижний Новгород",
            address = NominatimAddressDto(
                road = "улица Чаадаева",
                city = "Нижний Новгород",
                historic = "memorial"
            )
        )

        val address = response.toDomain()

        assertNotNull(address)
        assertNull(address!!.poiName)
        assertNull(address.poiKind)
    }

    @Test
    fun `returns null for an empty display name`() {
        assertNull(NominatimResponseDto(displayName = "  ").toDomain())
    }
}
