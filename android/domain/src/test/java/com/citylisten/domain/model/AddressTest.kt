package com.citylisten.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AddressTest {

    @Test
    fun `short name joins street house and city`() {
        val address = Address(
            displayName = "улица Ленина, 1, Нижний Новгород",
            road = "улица Ленина",
            houseNumber = "1",
            city = "Нижний Новгород"
        )

        assertEquals("улица Ленина, 1, Нижний Новгород", address.shortName)
    }

    @Test
    fun `short name omits a missing house number`() {
        val address = Address(
            displayName = "улица Ленина, Нижний Новгород",
            road = "улица Ленина",
            city = "Нижний Новгород"
        )

        assertEquals("улица Ленина, Нижний Новгород", address.shortName)
    }

    @Test
    fun `short name falls back to the display name`() {
        val address = Address(displayName = "Нижний Новгород")

        assertEquals("Нижний Новгород", address.shortName)
    }

    @Test
    fun `short name works without a city`() {
        val address = Address(
            displayName = "улица Ленина, 1",
            road = "улица Ленина",
            houseNumber = "1"
        )

        assertEquals("улица Ленина, 1", address.shortName)
    }
}
