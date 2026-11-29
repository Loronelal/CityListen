package com.citylisten.data.repository

import com.citylisten.data.remote.api.OverpassApi
import com.citylisten.data.remote.api.WikipediaApi
import com.citylisten.data.remote.dto.OverpassCenterDto
import com.citylisten.data.remote.dto.OverpassElementDto
import com.citylisten.data.remote.dto.OverpassResponseDto
import com.citylisten.data.remote.dto.WikipediaGeoSearchItemDto
import com.citylisten.data.remote.dto.WikipediaGeoSearchQueryDto
import com.citylisten.data.remote.dto.WikipediaGeoSearchResponseDto
import com.citylisten.data.remote.dto.WikipediaSearchItemDto
import com.citylisten.data.remote.dto.WikipediaSummaryDto
import com.citylisten.domain.model.FactSource
import com.citylisten.domain.model.GeoPoint
import com.citylisten.domain.model.Place
import com.citylisten.domain.model.PlaceType
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class PlaceRepositoryImplTest {

    private val overpass: OverpassApi = mockk()
    private val wikipedia: WikipediaApi = mockk()
    private val repository = PlaceRepositoryImpl(overpass, wikipedia)
    private val point = GeoPoint(56.3280567, 43.8553248)

    @Test
    fun `returns overpass places when the first mirror responds`() = runTest {
        coEvery { overpass.query(any(), any()) } returns OverpassResponseDto(
            elements = listOf(
                OverpassElementDto(
                    type = "node",
                    id = 1808680334,
                    lat = point.latitude,
                    lon = point.longitude,
                    tags = mapOf(
                        "historic" to "memorial",
                        "memorial" to "bust",
                        "name" to "Ю. А. Гагарину"
                    )
                )
            )
        )

        val places = repository.findNearby(point, 200, "ru")

        assertEquals(1, places.size)
        assertEquals("osm:node/1808680334", places.first().id)
        assertEquals(PlaceType.MONUMENT, places.first().type)
    }

    @Test
    fun `sorts a nearby park before a farther monument`() = runTest {
        coEvery { overpass.query(any(), any()) } returns OverpassResponseDto(
            elements = listOf(
                OverpassElementDto(
                    type = "node",
                    id = 2,
                    lat = point.latitude + 0.001,
                    lon = point.longitude,
                    tags = mapOf(
                        "historic" to "memorial",
                        "name" to "Памятник"
                    )
                ),
                OverpassElementDto(
                    type = "way",
                    id = 1,
                    center = OverpassCenterDto(point.latitude, point.longitude),
                    tags = mapOf(
                        "leisure" to "park",
                        "name" to "Парк"
                    )
                )
            )
        )

        val places = repository.findNearby(point, 200, "ru")

        assertEquals("osm:way/1", places.first().id)
    }

    @Test
    fun `falls back to wikipedia geosearch when overpass mirrors fail`() = runTest {        coEvery { overpass.query(any(), any()) } throws IOException("overpass down")
        coEvery { wikipedia.geoSearch(any()) } returns WikipediaGeoSearchResponseDto(
            query = WikipediaGeoSearchQueryDto(
                geosearch = listOf(
                    WikipediaGeoSearchItemDto(
                        pageid = 123,
                        title = "Памятник Гагарину",
                        lat = point.latitude,
                        lon = point.longitude,
                        dist = 12.0
                    )
                )
            )
        )

        val places = repository.findNearby(point, 200, "ru")

        assertEquals(1, places.size)
        assertEquals("wiki:123", places.first().id)
        assertEquals(PlaceType.MONUMENT, places.first().type)
        assertEquals("ru:Памятник Гагарину", places.first().tags["wikipedia"])
    }

    @Test
    fun `returns an empty list when overpass has no named places`() = runTest {
        coEvery { overpass.query(any(), any()) } returns OverpassResponseDto(
            elements = emptyList()
        )
        coEvery { wikipedia.geoSearch(any()) } returns WikipediaGeoSearchResponseDto(
            query = WikipediaGeoSearchQueryDto(geosearch = emptyList())
        )

        val places = repository.findNearby(point, 200, "ru")

        assertTrue(places.isEmpty())
    }

    @Test
    fun `enriches a memorial with the matching wikipedia article`() = runTest {
        val place = Place(
            id = "osm:node/1808680334",
            name = "Ю. А. Гагарину",
            type = PlaceType.MONUMENT,
            location = point,
            tags = mapOf("historic" to "memorial")
        )
        coEvery { wikipedia.search(any()) } returns WikipediaGeoSearchResponseDto(
            query = WikipediaGeoSearchQueryDto(
                search = listOf(
                    WikipediaSearchItemDto(title = "Гагарин, Юрий Алексеевич")
                )
            )
        )
        coEvery { wikipedia.summary(any()) } returns WikipediaSummaryDto(
            title = "Гагарин, Юрий Алексеевич",
            extract = "Юрий Алексеевич Гагарин — первый человек, " +
                "совершивший полёт в космос 12 апреля 1961 года."
        )

        val enriched = repository.enrich(place, "ru")

        assertTrue(
            enriched.facts.any {
                it.source == FactSource.WIKIPEDIA && it.text.contains("первый человек")
            }
        )
    }

    @Test
    fun `adds city context when an address has no street article`() = runTest {
        val place = Place(
            id = "address:улица Ярошенко, Нижний Новгород",
            name = "улица Ярошенко, Нижний Новгород",
            type = PlaceType.BUILDING,
            location = point,
            tags = mapOf(
                "addr:street" to "улица Ярошенко",
                "addr:city" to "Нижний Новгород"
            )
        )
        coEvery { wikipedia.search(any()) } returns WikipediaGeoSearchResponseDto(
            query = WikipediaGeoSearchQueryDto(search = emptyList())
        )
        coEvery { wikipedia.summary(any()) } returns WikipediaSummaryDto(
            title = "Нижний Новгород",
            extract = "Нижний Новгород — город в России, административный центр " +
                "Нижегородской области."
        )

        val enriched = repository.enrich(place, "ru")

        assertTrue(enriched.facts.any { it.text.startsWith("Город:") })
    }
}
