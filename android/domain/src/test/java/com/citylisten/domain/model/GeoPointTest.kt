package com.citylisten.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoPointTest {

    @Test
    fun `distance to the same point is zero`() {
        val point = GeoPoint(56.3108606, 43.9334479)

        assertEquals(0.0, point.distanceTo(point), 0.0001)
    }

    @Test
    fun `one thousandth of a latitude degree is about 111 metres`() {
        val point = GeoPoint(56.3108606, 43.9334479)
        val north = GeoPoint(56.3118606, 43.9334479)

        assertEquals(111.2, point.distanceTo(north), 1.5)
    }

    @Test
    fun `distance is symmetric`() {
        val first = GeoPoint(56.3108606, 43.9334479)
        val second = GeoPoint(56.3287, 44.0020)

        assertEquals(
            first.distanceTo(second),
            second.distanceTo(first),
            0.0001
        )
    }

    @Test
    fun `distance grows with a longitude difference at the equator`() {
        val origin = GeoPoint(0.0, 0.0)
        val east = GeoPoint(0.0, 0.001)

        assertTrue(origin.distanceTo(east) > 100.0)
        assertTrue(origin.distanceTo(east) < 120.0)
    }
}
